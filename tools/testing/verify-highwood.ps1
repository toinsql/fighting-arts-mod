$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
Add-Type -AssemblyName System.Drawing
$root = (Resolve-Path "$PSScriptRoot/../..").Path
$version = (Get-Content "$root/gradle.properties" | Where-Object { $_ -match '^mod_version=' }).Split('=')[1].Trim()
$jar = [IO.Compression.ZipFile]::OpenRead("$root/build/libs/fighting-arts-$version.jar")
$sha = [Security.Cryptography.SHA256]::Create()
$art = @{
    'gui/highwood_panel' = @(1024,4096,'06A66551B5807C66EEEA2671A53514F7A81ADBBC38BE7200F54EE85CD6CA69A6')
    'gui/highwood_wing' = @(4096,1024,'D5FAEFF49DB8E1783C4410DF0AAE28629ED1F6281749DA5C29AB35852E6FD152')
    'gui/highwood_flow' = @(2048,2048,'01A66C241D087C24BC03E55B7B0DE782350D5896A7950B93830172926136A69D')
    'gui/highwood_materials' = @(64,64)
    'gui/highwood' = @(64,64)
    'item/highwood_quiver' = @(16,16)
}
try {
    $assets = 'assets/fightingarts'
    $files = @('animations/arco.json','styles/arco_rig.json','styles/arco_timing.json',
               'lang/en_us.json','lang/pt_br.json','models/item/highwood_quiver.json')
    $files += @($art.Keys | ForEach-Object { "textures/$_.png" })
    $paths = @($files | ForEach-Object { "$assets/$_" }) + @('data/fightingarts/recipe/highwood_quiver.json')
    foreach ($name in $paths) {
        $entry = $jar.GetEntry($name)
        if (!$entry) { throw "Absent from JAR $name" }
        $stream = $entry.Open()
        try { $hash = [BitConverter]::ToString($sha.ComputeHash($stream)).Replace('-','') }
        finally { $stream.Dispose() }
        if ($hash -ne (Get-FileHash -LiteralPath "$root/src/main/resources/$name").Hash) { throw "Stale $name" }
    }
    foreach ($key in $art.Keys) {
        $file = "$root/src/main/resources/$assets/textures/$key.png"
        $spec = $art[$key]
        if ($spec.Count -eq 3 -and (Get-FileHash -LiteralPath $file).Hash -ne $spec[2]) { throw "Changed Flow output $key" }
        $image = [Drawing.Bitmap]::FromFile($file)
        try {
            if ($image.Width -ne $spec[0] -or $image.Height -ne $spec[1]) { throw "Size $key" }
            $opaque = 0
            $clear = 0
            $colors = [Collections.Generic.HashSet[int]]::new()
            $step = [Math]::Max(1,[int]($image.Width / 256))
            for ($y=0; $y -lt $image.Height; $y+=$step) {
                for ($x=0; $x -lt $image.Width; $x+=$step) {
                    $pixel = $image.GetPixel($x,$y)
                    if ($pixel.A -eq 0) { $clear++ }
                    if ($pixel.A -eq 255) { $opaque++; [void]$colors.Add($pixel.ToArgb()) }
                }
            }
            if (!$clear -or !$opaque -or $colors.Count -lt 4) { throw "Alpha or color range $key" }
            Write-Output "$key $($image.Width)x$($image.Height) sampled opaque $opaque transparent $clear colors $($colors.Count)"
        } finally { $image.Dispose() }
    }
    foreach ($lang in 'en_us','pt_br') {
        $text = Get-Content -Raw -Encoding UTF8 "$root/src/main/resources/$assets/lang/$lang.json" | ConvertFrom-Json
        $keys = @($text.PSObject.Properties.Name | Where-Object { $_ -match 'highwood' } | Sort-Object)
        if ($lang -eq 'en_us') { $reference = $keys }
        elseif (Compare-Object $reference $keys) { throw "Translation parity $lang" }
        $deaths = @($keys | Where-Object { $_ -like 'death.*' })
        if ($deaths.Count -ne 16) { throw "Death count $lang" }
        foreach ($key in $deaths) {
            $line = $text.$key.Replace('%1$s','Victim').Replace('%2$s','Archer')
            if ($line -notmatch '^Victim.*Archer' -or $line.Contains('%')) { throw "$lang $key" }
        }
        Write-Output "$lang $($keys.Count) entries including $($deaths.Count) ordered death messages"
    }
    Write-Output "PASS Highwood $($paths.Count) packaged assets"
} finally { $sha.Dispose(); $jar.Dispose() }
