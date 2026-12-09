# Makes the faction reset scroll texture: blank scroll tinted crimson (luminance -> ramp).
Add-Type -AssemblyName System.Drawing
$dir = Join-Path $PSScriptRoot '..\..\src\main\resources\assets\kimetsu-eternal-night\textures\item'
$src = [System.Drawing.Bitmap]::FromFile((Resolve-Path (Join-Path $dir 'art_scroll_blank.png')))
$out = New-Object System.Drawing.Bitmap $src.Width, $src.Height
$stops = @(@(0.0, 30, 6, 12), @(0.35, 92, 16, 30), @(0.65, 168, 38, 52), @(0.85, 226, 120, 110), @(1.0, 250, 214, 200))
for ($y = 0; $y -lt $src.Height; $y++) {
  for ($x = 0; $x -lt $src.Width; $x++) {
    $c = $src.GetPixel($x, $y)
    if ($c.A -eq 0) { $out.SetPixel($x, $y, $c); continue }
    $t = (0.299 * $c.R + 0.587 * $c.G + 0.114 * $c.B) / 255.0
    for ($i = 1; $i -lt $stops.Count; $i++) { if ($t -le $stops[$i][0]) { break } }
    if ($i -ge $stops.Count) { $i = $stops.Count - 1 }
    $a = $stops[$i - 1]; $b = $stops[$i]
    $k = [Math]::Min(1, [Math]::Max(0, ($t - $a[0]) / ($b[0] - $a[0])))
    $r = [int]($a[1] + ($b[1] - $a[1]) * $k); $g = [int]($a[2] + ($b[2] - $a[2]) * $k); $bl = [int]($a[3] + ($b[3] - $a[3]) * $k)
    $out.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($c.A, $r, $g, $bl))
  }
}
$src.Dispose()
$out.Save((Join-Path $dir 'faction_reset_scroll.png'), [System.Drawing.Imaging.ImageFormat]::Png)
$out.Dispose()
Write-Output 'wrote faction_reset_scroll.png'
