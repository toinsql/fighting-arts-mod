param([string]$Source="$HOME/flow-mcp-out/HighwoodMaterials")
$ErrorActionPreference='Stop'
Add-Type -AssemblyName System.Drawing
$atlas=[Drawing.Bitmap]::new(64,64)
try {
    foreach($n in 1,2) {
        $image=[Drawing.Bitmap]::new((Get-ChildItem $Source -Filter "scene-0$n.*" | Select-Object -First 1).FullName)
        try {
            for($y=0;$y -lt 32;$y++) {
                for($x=0;$x -lt 32;$x++) {
                    $c=$image.GetPixel([Math]::Floor(($x+.5)*$image.Width/32),[Math]::Floor(($y+.5)*$image.Height/32))
                    $pixel=[Drawing.Color]::FromArgb(255,($c.R -band 240),($c.G -band 240),($c.B -band 240))
                    $atlas.SetPixel(($n-1)*32+$x,$y,$pixel)
                }
            }
        } finally { $image.Dispose() }
    }
    $atlas.SetPixel(63,63,[Drawing.Color]::White)
    $atlas.Save("$PSScriptRoot/../src/main/resources/assets/fightingarts/textures/gui/highwood_materials.png",[Drawing.Imaging.ImageFormat]::Png)
} finally { $atlas.Dispose() }
