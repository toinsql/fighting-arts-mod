param([Parameter(Mandatory=$true)][string]$Run)
$ErrorActionPreference='Stop'
$folder=Join-Path (Resolve-Path -LiteralPath $Run) 'screenshots'
function New-HighwoodSheet([string]$Name,[System.Collections.Specialized.OrderedDictionary]$Entries) {
    $frames=@()
    $labels=@()
    foreach($key in $Entries.Keys) {
        $file=Get-ChildItem -LiteralPath $folder -Filter "$key-*.png" | Select-Object -First 1
        if(!$file) { Write-Warning "Missed capture $key"; continue }
        $frames+=$file.FullName
        $tick=$file.BaseName.Split('-')[-1]
        $labels+= "T$tick   $($Entries[$key])"
    }
    & "$PSScriptRoot/new-frame-sheet.ps1" -Frame $frames -Label $labels -OutputPath (Join-Path $Run "$Name.png")
}
New-HighwoodSheet 'archery' ([ordered]@{
    t8='F5  /  stowed X'
    t17='F5  /  Simple entry, before handoff'
    t23='F5  /  handoff to right hand'
    t108='Front  /  guard and nock'
    t117='FP  /  idle, GUI 2, equipped bow'
    t150='FP  /  early retrieval'
    t1007='FP  /  fire, ice and wind'
    t1023='F5  /  same three-arrow draw'
    t1033='F5  /  volley in flight'
    t410='FP  /  eight paths, seven skills'
    t541='F5  /  GUI 1, Arrowfall'
    t663='F5  /  rope, simulated second rider'
})
New-HighwoodSheet 'awakening' ([ordered]@{
    t199='Front  /  fan, Awakening entry'
    t208='Front  /  push in'
    t214='Front  /  draw stop'
    t216='Front  /  single launch'
    t228='Front  /  reach into quiver'
    t252='Front  /  six-arrow release'
    t293='Front  /  bird and feathers'
    t310='Front  /  six landings'
    t321='Front  /  wave and elemental effects'
    t340='Front  /  dissipation'
    t357='Front  /  title'
    t398='Restored view  /  Awakened'
})
New-HighwoodSheet 'combat' ([ordered]@{
    t475='FP  /  Supreme preparation'
    signature='FP  /  Supreme release, held frame'
    t485='FP  /  trail bursts beyond wall'
    t810='Observer  /  Supreme trail'
    t610='F5  /  Arrowfall'
    t721='F5  /  elemental wheel'
    t1244='Observer  /  grapple'
    t1252='Observer  /  detached line'
    t1323='Front  /  automatic retrieval'
    t1051='FP  /  ascent'
    t1056='FP  /  airborne'
    t1061='FP  /  return'
})
New-HighwoodSheet 'movement' ([ordered]@{
    t1140='FP  /  walk'
    t1147='F5  /  walk'
    t1156='FP  /  sprint and draw'
    t1163='F5  /  sprint and draw'
    t1176='FP  /  crouch, aim and draw'
    t1188='FP  /  jump'
    t1191='F5  /  jump'
    t1196='F5  /  descent'
    t1212='FP  /  underwater draw'
    t1219='F5  /  underwater draw'
    t1079='Front  /  draw'
    t26='F5  /  Simple'
})
# Preserve each framebuffer pixel for inspection of the alpha edges and small icons.
$native = [ordered]@{t410='GUI 2  /  Awakened draw'; t541='GUI 1  /  Arrowfall'}
$scenes = @()
try {
    foreach($key in $native.Keys) {
        $file=Get-ChildItem -LiteralPath $folder -Filter "$key-*.png" | Select-Object -First 1
        if(!$file) { Write-Warning "Missing $key"; return }
        $scenes += [PSCustomObject]@{ Frame=[Drawing.Image]::FromFile($file.FullName)
            Text="T$($file.BaseName.Split('-')[-1])   $($native[$key])     1:1" }
    }
    $width=$scenes[0].Frame.Width
    $height=$scenes[0].Frame.Height
    $bitmap=[Drawing.Bitmap]::new($width,2*($height+30))
    $graphics=[Drawing.Graphics]::FromImage($bitmap)
    $face=[Drawing.Font]::new('Segoe UI',11)
    try {
        $graphics.Clear([Drawing.Color]::FromArgb(17,34,32))
        for($n=0;$n -lt 2;$n++) {
            $top=$n*($height+30)
            $graphics.DrawString($scenes[$n].Text,$face,[Drawing.Brushes]::Wheat,10,$top+4)
            $graphics.DrawImageUnscaled($scenes[$n].Frame,0,$top+30)
        }
        $result=Join-Path (Resolve-Path -LiteralPath $Run) 'native.png'
        $bitmap.Save($result,[Drawing.Imaging.ImageFormat]::Png)
        Write-Output $result
    } finally { $face.Dispose(); $graphics.Dispose(); $bitmap.Dispose() }
} finally { foreach($scene in $scenes) { $scene.Frame.Dispose() } }
