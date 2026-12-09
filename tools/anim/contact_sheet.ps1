param([string]$dir, [string]$prefix, [string]$out, [int]$cols = 4, [int]$cropX = 170, [int]$cropY = 60, [int]$cropW = 520, [int]$cropH = 400)
Add-Type -AssemblyName System.Drawing
$files = Get-ChildItem $dir -Filter "anim_$prefix*.png" | Sort-Object Name
if ($files.Count -eq 0) { "no files"; exit }
$scale = 0.6
$cw = [int]($cropW * $scale); $ch = [int]($cropH * $scale)
$rows = [Math]::Ceiling($files.Count / $cols)
$bmp = New-Object System.Drawing.Bitmap ($cw * $cols), (($ch + 16) * $rows)
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.Clear([System.Drawing.Color]::Black)
$font = New-Object System.Drawing.Font "Arial", 9
$i = 0
foreach ($f in $files) {
  $img = [System.Drawing.Image]::FromFile($f.FullName)
  $x = ($i % $cols) * $cw; $y = [Math]::Floor($i / $cols) * ($ch + 16)
  $src = New-Object System.Drawing.Rectangle $cropX, $cropY, $cropW, $cropH
  $dst = New-Object System.Drawing.Rectangle $x, ($y + 16), $cw, $ch
  $g.DrawImage($img, $dst, $src, [System.Drawing.GraphicsUnit]::Pixel)
  $g.DrawString($f.BaseName.Replace("anim_", ""), $font, [System.Drawing.Brushes]::White, $x + 2, $y + 1)
  $img.Dispose(); $i++
}
$bmp.Save($out, [System.Drawing.Imaging.ImageFormat]::Png)
$g.Dispose(); $bmp.Dispose()
"sheet $out $($files.Count)"
