param(
    [Parameter(Mandatory=$true)][ValidateCount(2,12)][string[]]$Frame,
    [string[]]$Label,
    [Parameter(Mandatory=$true)][string]$OutputPath
)
$ErrorActionPreference = 'Stop'
if ($Label -and $Frame.Count -ne $Label.Count) { throw 'Informe uma legenda por frame.' }
if (Test-Path -LiteralPath $OutputPath) { throw 'Informe um novo arquivo de saída.' }
Add-Type -AssemblyName System.Drawing

$columns = if ($Frame.Count -le 4) { 2 } else { 3 }
$rows = [int][Math]::Ceiling($Frame.Count / $columns)
$width = 400
$height = 250
$image = [Drawing.Bitmap]::new($width * $columns, $height * $rows)
$canvas = [Drawing.Graphics]::FromImage($image)
$font = [Drawing.Font]::new('Segoe UI', 10)
try {
    $canvas.Clear([Drawing.Color]::FromArgb(24, 26, 30))
    $canvas.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    for ($index = 0; $index -lt $Frame.Count; $index++) {
        $sourcePath = (Resolve-Path -LiteralPath $Frame[$index]).Path
        $caption = if ($Label) { $Label[$index] } else { [IO.Path]::GetFileNameWithoutExtension($sourcePath) }
        $source = [Drawing.Image]::FromFile($sourcePath)
        try {
            $scale = [Math]::Min(($width - 12) / $source.Width, ($height - 28) / $source.Height)
            $drawWidth = [int]($scale * $source.Width)
            $drawHeight = [int]($scale * $source.Height)
            $left = ($index % $columns) * $width
            $top = [int][Math]::Floor($index / $columns) * $height
            $canvas.DrawImage($source, $left + [int](($width - $drawWidth) / 2), $top + 4, $drawWidth, $drawHeight)
            $canvas.DrawString($caption, $font, [Drawing.Brushes]::White, [single]($left + 6), [single]($top + $height - 22))
        } finally { $source.Dispose() }
    }
    $file = [IO.Path]::GetFullPath($OutputPath)
    $image.Save($file, [Drawing.Imaging.ImageFormat]::Png)
    Write-Output $file
} finally {
    $font.Dispose()
    $canvas.Dispose()
    $image.Dispose()
}
