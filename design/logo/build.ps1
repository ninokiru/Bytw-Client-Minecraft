# Bytw Client — logo asset builder
#
# Source of truth: design/logo/bytw-logo.png (operator's artwork, 1024x1024, white bg).
# Emits: transparent mark at 1024 (web/mockup), mod icon 128, chat head 64,
# menu texture 1024 — all keyed off the white background with a smooth alpha ramp.
#
# run:  powershell -ExecutionPolicy Bypass -File design/logo/build.ps1

Add-Type -AssemblyName System.Drawing

$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$srcPath = Join-Path $PSScriptRoot 'bytw-logo.png'

$src = [System.Drawing.Bitmap]::FromFile($srcPath)
$argb = New-Object System.Drawing.Bitmap($src.Width, $src.Height, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$g = [System.Drawing.Graphics]::FromImage($argb)
$g.DrawImage($src, 0, 0, $src.Width, $src.Height)
$g.Dispose(); $src.Dispose()

$rect = New-Object System.Drawing.Rectangle(0, 0, $argb.Width, $argb.Height)
$data = $argb.LockBits($rect, [System.Drawing.Imaging.ImageLockMode]::ReadWrite, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$bytes = New-Object byte[] ($data.Stride * $argb.Height)
[System.Runtime.InteropServices.Marshal]::Copy($data.Scan0, $bytes, 0, $bytes.Length)

$HI = 244.0   # at/above this luminance -> fully transparent (paper)
$LO = 200.0   # at/below this luminance -> fully opaque (ink)
for ($i = 0; $i -lt $bytes.Length; $i += 4) {
    $b = $bytes[$i]; $gch = $bytes[$i + 1]; $r = $bytes[$i + 2]
    $lum = (0.2126 * $r + 0.7152 * $gch + 0.0722 * $b)
    if ($lum -ge $HI) { $a = 0.0 }
    elseif ($lum -le $LO) { $a = 1.0 }
    else { $a = ($HI - $lum) / ($HI - $LO) }
    if ($a -gt 0.0 -and $a -lt 1.0) {
        # un-premultiply against the white paper so edges keep their true ink colour
        $r = [Math]::Min(255, [Math]::Max(0, [int](($r - 255.0 * (1.0 - $a)) / $a)))
        $gch = [Math]::Min(255, [Math]::Max(0, [int](($gch - 255.0 * (1.0 - $a)) / $a)))
        $b = [Math]::Min(255, [Math]::Max(0, [int](($b - 255.0 * (1.0 - $a)) / $a)))
    }
    $bytes[$i] = [byte]$b; $bytes[$i + 1] = [byte]$gch; $bytes[$i + 2] = [byte]$r
    $bytes[$i + 3] = [byte][Math]::Round($a * 255)
}
[System.Runtime.InteropServices.Marshal]::Copy($bytes, 0, $data.Scan0, $bytes.Length)
$rows = $argb.Width; $cols = $argb.Height; $stride = $data.Stride
$argb.UnlockBits($data)

function Save-Resized([System.Drawing.Bitmap]$source, [int]$size, [string]$path) {
    $dir = Split-Path -Parent $path
    if (-not (Test-Path -LiteralPath $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    $dest = New-Object System.Drawing.Bitmap($size, $size, [System.Drawing.Imaging.PixelFormat]::Format32bppPArgb)
    $gs = [System.Drawing.Graphics]::FromImage($dest)
    $gs.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceCopy
    $gs.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $gs.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $gs.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $dstRect = New-Object System.Drawing.Rectangle(0, 0, $size, $size)
    $srcRect = New-Object System.Drawing.Rectangle(0, 0, $source.Width, $source.Height)
    $gs.DrawImage($source, $dstRect, $srcRect, [System.Drawing.GraphicsUnit]::Pixel)
    $gs.Dispose()
    $dest.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
    $dest.Dispose()
    $len = (Get-Item -LiteralPath $path).Length
    Write-Host ("{0,4}x{1,-4} {2}b  {3}" -f $size, $size, $len, $path.Substring($root.Length + 1))
}

# tight square crop around the artwork (bbox of ink, padded 4%) — better at small sizes
$minX = $argb.Width; $minY = $argb.Height; $maxX = -1; $maxY = -1
for ($y = 0; $y -lt $argb.Height; $y++) {
    $row = $y * $stride
    for ($x = 0; $x -lt $argb.Width; $x++) {
        if ($bytes[$row + $x * 4 + 3] -gt 8) {
            if ($x -lt $minX) { $minX = $x }
            if ($x -gt $maxX) { $maxX = $x }
            if ($y -lt $minY) { $minY = $y }
            if ($y -gt $maxY) { $maxY = $y }
        }
    }
}
$bw = $maxX - $minX + 1; $bh = $maxY - $minY + 1
$side = [int]([Math]::Max($bw, $bh) * 1.08)
$cx = [int](($minX + $maxX) / 2); $cy = [int](($minY + $maxY) / 2)
$cropX = [Math]::Max(0, $cx - [int]($side / 2)); $cropY = [Math]::Max(0, $cy - [int]($side / 2))
if ($cropX + $side -gt $argb.Width) { $cropX = $argb.Width - $side }
if ($cropY + $side -gt $argb.Height) { $cropY = $argb.Height - $side }
$tight = $argb.Clone((New-Object System.Drawing.Rectangle($cropX, $cropY, $side, $side)), [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
Write-Host ("tight crop: bbox {0}x{1} -> square {2} at ({3},{4})" -f $bw, $bh, $side, $cropX, $cropY)

Save-Resized $argb 1024 (Join-Path $PSScriptRoot 'bytw-mark.png')
Save-Resized $tight 512 (Join-Path $PSScriptRoot 'bytw-mark-tight.png')
Save-Resized $argb 1024 (Join-Path $root 'src\main\resources\assets\bytw-client\textures\bytw.png')
Save-Resized $tight 128 (Join-Path $root 'src\main\resources\assets\bytw-client\icon.png')
Save-Resized $tight 64  (Join-Path $root 'src\main\resources\assets\bytw-client\textures\icons\chat\bytw.png')

$tight.Dispose()
$argb.Dispose()
