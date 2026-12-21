param(
    [string]$CatImage = "serost.jpg",
    [string]$NotePaths = "note_paths.json",
    [string]$Out = "icon.png"
)
# Рисует иконку: серая нотка TikTok (векторные контуры из APK) на тёмном фоне,
# в кружке нотки - морда кота из $CatImage.
Add-Type -AssemblyName System.Drawing

$size = 432
$scale = $size / 108.0
$bg = [System.Drawing.Color]::FromArgb(255, 75, 75, 85)
$note = [System.Drawing.Color]::FromArgb(255, 199, 205, 214)

$bmp = New-Object System.Drawing.Bitmap $size, $size
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
$g.Clear($bg)

$paths = Get-Content $NotePaths -Raw | ConvertFrom-Json
$brush = New-Object System.Drawing.SolidBrush $note
foreach ($cmdList in $paths) {
    $gp = New-Object System.Drawing.Drawing2D.GraphicsPath
    $last = $null
    foreach ($cmd in $cmdList) {
        $c = $cmd[0]
        if ($c -eq 'M') {
            $gp.StartFigure()
            $last = New-Object System.Drawing.PointF ([float]($cmd[1] * $scale)), ([float]($cmd[2] * $scale))
        } elseif ($c -eq 'L') {
            $x = if ($null -ne $cmd[1]) { [float]($cmd[1] * $scale) } else { $last.X }
            $y = if ($null -ne $cmd[2]) { [float]($cmd[2] * $scale) } else { $last.Y }
            $gp.AddLine($last.X, $last.Y, $x, $y)
            $last = New-Object System.Drawing.PointF $x, $y
        } elseif ($c -eq 'C') {
            $c1 = New-Object System.Drawing.PointF ([float]($cmd[1] * $scale)), ([float]($cmd[2] * $scale))
            $c2 = New-Object System.Drawing.PointF ([float]($cmd[3] * $scale)), ([float]($cmd[4] * $scale))
            $end = New-Object System.Drawing.PointF ([float]($cmd[5] * $scale)), ([float]($cmd[6] * $scale))
            $gp.AddBezier($last, $c1, $c2, $end)
            $last = $end
        } elseif ($c -eq 'Z') {
            $gp.CloseFigure()
        }
    }
    $g.FillPath($brush, $gp)
    $gp.Dispose()
}

# Центр кружка нотки (46.78, 61.27) и радиус отверстия ~12.2 в системе 108x108.
$cx = 46.78 * $scale
$cy = 61.27 * $scale
$r = 12.2 * $scale
$clipRect = New-Object System.Drawing.RectangleF ($cx - $r), ($cy - $r), (2 * $r), (2 * $r)

$cat = [System.Drawing.Image]::FromFile($CatImage)
$srcRect = New-Object System.Drawing.Rectangle 260, 310, 520, 520  # квадрат вокруг морды

$state = $g.Save()
$clip = New-Object System.Drawing.Drawing2D.GraphicsPath
$clip.AddEllipse($clipRect)
$g.SetClip($clip)
$g.DrawImage($cat, $clipRect, $srcRect, [System.Drawing.GraphicsUnit]::Pixel)
$g.Restore($state)
$clip.Dispose()
$cat.Dispose()

$g.Dispose()
$bmp.Save($Out, [System.Drawing.Imaging.ImageFormat]::Png)
$bmp.Dispose()
Write-Output "written $Out"
