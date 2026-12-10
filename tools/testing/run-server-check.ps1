param(
    [string]$RunDirectory,
    [switch]$SkipBuild,
    [ValidateRange(1, 60)][int]$TimeoutMinutes = 5
)
$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$testRoot = if ($RunDirectory) { [IO.Path]::GetFullPath($RunDirectory) }
    else { Join-Path $env:TEMP ('fightingarts-server-check-' + [guid]::NewGuid().ToString('N')) }
if (Test-Path -LiteralPath $testRoot) { throw "Use um diretório de execução novo: $testRoot" }
New-Item -ItemType Directory -Path $testRoot,"$testRoot/classes","$testRoot/source","$testRoot/empty" | Out-Null
Push-Location $projectRoot
try {
    if (!$SkipBuild) {
        & ./gradlew.bat :build :prepareClientRun --offline
        if ($LASTEXITCODE -ne 0) { throw 'Build failed.' }
    }
    Copy-Item -Path build/classes/java/main/* -Destination "$testRoot/classes" -Recurse
    $entry = Get-Content src/main/java/fightingarts/FightingArts.java -Raw -Encoding UTF8
    $hook = 'NeoForge.EVENT_BUS.register(StyleWeapons.class);'
    if ([regex]::Matches($entry, [regex]::Escape($hook)).Count -ne 1) { throw 'Ponto de instalação da fixture mudou.' }
    $instrumented = $entry.Replace($hook, $hook +
        ' NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent event)->{var root=event.getServer().getCommands().getDispatcher().getRoot().getChild("fightingarts");if(root!=null&&root.getChild("debug")!=null)throw new AssertionError("FA-DEDICATED FAIL test command present");System.out.println("FA-DEDICATED PASS");event.getServer().halt(false);});')
    [IO.File]::WriteAllText("$testRoot/source/FightingArts.java", $instrumented)
    $artifacts = Get-ChildItem build/moddev/artifacts -Filter '*.jar' | Where-Object Name -NotMatch 'sources|client-extra'
    $classpath = (@("$testRoot/classes") + (Get-Content build/moddev/clientLegacyClasspath.txt) + $artifacts.FullName) -join ';'
    & javac -proc:none -sourcepath "$testRoot/empty" -encoding UTF-8 -cp $classpath -d "$testRoot/classes" "$testRoot/source/FightingArts.java"
    if ($LASTEXITCODE -ne 0) { throw 'Fixture compilation failed.' }
    Set-Content "$testRoot/eula.txt" 'eula=true'
    @'
online-mode=false
server-ip=127.0.0.1
server-port=0
view-distance=2
simulation-distance=2
'@ | Set-Content "$testRoot/server.properties"
    $groovyRoot = $testRoot.Replace('\','/').Replace("'","\'")
    @"
gradle.projectsEvaluated {
    def p=gradle.rootProject
    p.sourceSets.main.output.classesDirs.setFrom(p.files('$groovyRoot/classes'))
    p.neoForge.runs.server.gameDirectory = p.file('$groovyRoot')
    p.tasks.named('runServer').configure { timeout.set(java.time.Duration.ofMinutes($TimeoutMinutes)) }
}
"@ | Set-Content "$testRoot/check.init.gradle"
    $ErrorActionPreference = 'Continue'
    try {
        & ./gradlew.bat -I "$testRoot/check.init.gradle" :runServer --offline *> "$testRoot/check-output.log"
        $runExit = $LASTEXITCODE
    } finally { $ErrorActionPreference = 'Stop' }
    $log = Get-Content "$testRoot/check-output.log" -Raw
    if ($runExit -ne 0 -or $log -notmatch 'FA-DEDICATED PASS' -or $log -match 'FA-DEDICATED FAIL|\[FATAL\]|Failed to create mod instance') {
        throw "Server check failed: $testRoot/check-output.log"
    }
    Write-Output "PASS. Dedicated startup and shutdown: $testRoot"
} finally {
    Pop-Location
}
