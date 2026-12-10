param(
    [Parameter(Mandatory=$true)][string]$WorldPath,
    [Parameter(Mandatory=$true)][string]$MCTestJar,
    [string]$OutputRoot = $env:TEMP
)
$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$world = (Resolve-Path -LiteralPath $WorldPath).Path
$jar = (Resolve-Path -LiteralPath $MCTestJar).Path
if (!(Test-Path -LiteralPath (Join-Path $world 'level.dat') -PathType Leaf)) { throw 'Mundo sem level.dat.' }
if (!(Test-Path -LiteralPath $jar -PathType Leaf) -or [IO.Path]::GetExtension($jar) -ne '.jar') { throw 'Informe o JAR do MCTest.' }
$directory = Join-Path (Resolve-Path -LiteralPath $OutputRoot).Path ('fightingarts-mctest-' + [guid]::NewGuid().ToString('N'))
if ($directory.StartsWith($world.TrimEnd('\') + '\', [StringComparison]::OrdinalIgnoreCase)) {
    throw 'Escolha uma pasta de resultados fora do mundo original.'
}
New-Item -ItemType Directory -Path $directory,"$directory/saves","$directory/mods","$directory/config" | Out-Null
Copy-Item -LiteralPath $world -Destination "$directory/saves/FA MCTest" -Recurse
Copy-Item -LiteralPath $jar -Destination "$directory/mods/mctest.jar"
'earlyWindowControl = false' | Set-Content -LiteralPath "$directory/config/fml.toml"
'pauseOnLostFocus:false' | Set-Content -LiteralPath "$directory/options.txt"

$reservation = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, 0)
$reservation.Start()
try { $port = $reservation.LocalEndpoint.Port } finally { $reservation.Stop() }
$groovyRoot = $directory.Replace('\', '/').Replace("'", "\'")
$init = Join-Path $directory 'mctest.init.gradle'
@"
import java.time.Duration
gradle.projectsEvaluated {
    def p = gradle.rootProject
    def run = p.neoForge.runs.client
    run.gameDirectory = p.file('$groovyRoot')
    run.systemProperty('mctest.port', '$port')
    p.tasks.named('runClient').configure { timeout.set(Duration.ofMinutes(10)) }
}
"@ | Set-Content -LiteralPath $init
$properties = Get-Content -LiteralPath "$projectRoot/gradle.properties" -Raw | ConvertFrom-StringData
$log = Join-Path $directory 'check-output.log'
Write-Host "MCTest em $directory"
$job = Start-Job -ArgumentList $projectRoot,$init,$log -ScriptBlock {
    param($root, $initFile, $logFile)
    Set-Location -LiteralPath $root
    $ErrorActionPreference = 'Continue'
    $PSNativeCommandUseErrorActionPreference = $false
    & ./gradlew.bat -I $initFile :runClient --offline --console=plain *> $logFile
    $LASTEXITCODE
}
try {
    $ErrorActionPreference = 'Continue'
    & node "$PSScriptRoot/mctest-check.mjs" $port $directory $properties.minecraft_version $properties.neo_version
    $probeExit = $LASTEXITCODE
    $ErrorActionPreference = 'Stop'
    if (!(Wait-Job -Job $job -Timeout 90)) { throw "O cliente não encerrou. Log em $log" }
    $gameExit = Receive-Job -Job $job
    if ($probeExit -ne 0 -or $gameExit -ne 0) { throw "MCTest falhou. Relatório em $directory/report.json, log em $log" }
} finally {
    if ($job.State -eq 'Running') { Stop-Job -Job $job }
    Remove-Job -Job $job
}
