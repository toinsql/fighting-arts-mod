param(
    [string]$WorldPath,
    [string]$Style = 'all',
    [string[]]$Fixture,
    [string]$OutputRoot = $env:TEMP,
    [switch]$Full,
    [switch]$StaticOnly,
    [switch]$SkipDedicated,
    [switch]$MutationProof
)
$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$manifest = Get-Content -Raw -LiteralPath "$PSScriptRoot/style-suites.json" | ConvertFrom-Json
$styles = @($manifest.styles.PSObject.Properties.Name)
if ($Style -ne 'all' -and $Style -notin $styles) { throw "Estilo desconhecido: $Style. Opções: $($styles -join ', ')." }
if ($Full -and ($Style -ne 'all' -or $Fixture)) { throw 'Use -Full com todos os estilos e sem -Fixture.' }
if ($StaticOnly -and ($Fixture -or $MutationProof -or $Full)) { throw '-StaticOnly executa apenas build e validação estática.' }
if (!$StaticOnly) {
    if (!$WorldPath) { throw 'Informe -WorldPath para executar o jogo.' }
    $WorldPath = (Resolve-Path -LiteralPath $WorldPath).Path
    if (!(Test-Path -LiteralPath (Join-Path $WorldPath 'level.dat') -PathType Leaf)) { throw 'Mundo sem level.dat.' }
}
$directory = Join-Path (Resolve-Path -LiteralPath $OutputRoot).Path ('fightingarts-suite-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $directory | Out-Null
$report = [ordered]@{
    revision = (git -C $projectRoot rev-parse --short HEAD)
    style = $Style
    results = [System.Collections.Generic.List[object]]::new()
    manual = @('revisão visual das capturas', 'sessão real com dois clientes', 'desempenho representativo')
}
$reportPath = Join-Path $directory 'report.json'
Write-Host "Relatório em $reportPath"

function Invoke-Check($category, $name, [scriptblock]$action) {
    $log = if ($category -in @('dedicated', 'integrated', 'mutation')) {
        Join-Path (Join-Path $directory $name) 'check-output.log'
    } else { Join-Path $directory "$name.log" }
    $clock = [Diagnostics.Stopwatch]::StartNew()
    $status = 'pass'
    $details = $null
    $reason = $null
    try {
        $details = & $action
    } catch {
        $status = 'fail'
        $reason = $_.Exception.Message
    }
    if (!(Test-Path -LiteralPath $log) -and $category -in @('integrated', 'mutation')) {
        $compileLog = Join-Path (Join-Path $directory $name) 'compile.log'
        if (Test-Path -LiteralPath $compileLog) { $log = $compileLog }
    }
    $findings = @()
    $measurements = @()
    if (Test-Path -LiteralPath $log) {
        $pattern = if ($status -eq 'fail') { 'FA-\S+ FAIL|Error:|error:|Execution failed|\[FATAL\]' } else { '^FA-.*PASS|^PASS' }
        $findings = @(Select-String -LiteralPath $log -Pattern $pattern |
            ForEach-Object { $_.Line.Trim() } | Select-Object -Unique -First 10)
        $measurements = @(Select-String -LiteralPath $log -Pattern '^FA-COMBAT (P95|frozen framebuffer reads)' |
            ForEach-Object { $_.Line.Trim() })
    }
    $report.results.Add([ordered]@{
        category = $category; check = $name; status = $status
        seconds = [math]::Round($clock.Elapsed.TotalSeconds, 1)
        reason = $reason; findings = $findings; measurements = $measurements; artifacts = $details; log = $log
    })
    $report | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath $reportPath -Encoding UTF8
    Write-Host "$($status.ToUpperInvariant()) $name"
    if ($reason) { Write-Host "  $reason" }
    return ($status -eq 'pass')
}

function Invoke-LoggedNative($command, [string[]]$arguments, $log) {
    $ErrorActionPreference = 'Continue'
    $PSNativeCommandUseErrorActionPreference = $false
    & $command @arguments *> $log
    if ($LASTEXITCODE -ne 0) { throw "Código de saída $LASTEXITCODE. Log em $log" }
}

Push-Location $projectRoot
try {
    $built = Invoke-Check build build {
        Invoke-LoggedNative './gradlew.bat' @(':build', ':prepareClientRun', '--offline', '--console=plain') $log
    }
    $null = Invoke-Check static assets {
        Invoke-LoggedNative node @('tools/verify-assets.js', '--packaged') $log
    }
    if ($built) {
        $null = Invoke-Check static production-jar {
            Invoke-LoggedNative node @('tools/testing/verify-production-jar.js') $log
        }
    }
    if ($built -and !$StaticOnly) {
        if (!$SkipDedicated) {
            $null = Invoke-Check dedicated startup {
                & "$PSScriptRoot/run-server-check.ps1" -SkipBuild -RunDirectory (Join-Path $directory $name)
            }
        }
        $selected = if ($Fixture) { $Fixture }
            else {
                $manifest.shared
                foreach ($key in $styles) {
                    if ($Style -eq 'all' -or $Style -eq $key) { $manifest.styles.$key }
                }
                if ($Full) { $manifest.extended }
            }
        foreach ($case in ($selected | Select-Object -Unique)) {
            $null = Invoke-Check integrated $case {
                & "$PSScriptRoot/run-client-check.ps1" -WorldPath $WorldPath -Fixture $case -SkipBuild -Structured -RunDirectory (Join-Path $directory $name)
            }
        }
        if ($MutationProof) {
            foreach ($mutation in @('double-hit', 'ignore-wall')) {
                $null = Invoke-Check mutation "NextStyleCheck-$mutation" {
                    $runDirectory = Join-Path $directory $name
                    $arguments = @{
                        WorldPath = $WorldPath; Fixture = 'NextStyleCheck'; SkipBuild = $true
                        RunDirectory = $runDirectory; Structured = $true; SystemProperty = @{ 'fa.fixture.mutation' = $mutation }
                    }
                    try {
                        & "$PSScriptRoot/run-client-check.ps1" @arguments
                    } catch {
                        $marker = "FA-NEXT-STYLE FAIL $mutation"
                        if (!(Test-Path -LiteralPath $log) -or !(Select-String -LiteralPath $log -SimpleMatch $marker)) { throw }
                        [ordered]@{ directory = $runDirectory; rejected = $marker }
                        return
                    }
                    throw "A fixture aprovou a mutação $mutation."
                }
            }
        }
    }
} finally {
    Pop-Location
}
if ($report.results.status -contains 'fail') { throw "A suíte encontrou falhas. Relatório em $reportPath" }
