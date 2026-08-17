# 生成应用图标：使用仓库内图标原图 icon/lcon.png，原封不动（等比缩放、不裁剪）
Add-Type -AssemblyName System.Drawing

$srcFile = "D:\Deepseek Harness\记账KeepAccounts\icon\lcon.png"
$outDir = "D:\Deepseek Harness\记账KeepAccounts\res"
$sizes = @(@("mipmap-mdpi",48), @("mipmap-hdpi",72), @("mipmap-xhdpi",96), @("mipmap-xxhdpi",144), @("mipmap-xxxhdpi",192))

$src = [System.Drawing.Image]::FromFile($srcFile)
Write-Output "原图: $($src.Width)x$($src.Height)"

function New-Icon([int]$size, [string]$path) {
    $bmp = New-Object System.Drawing.Bitmap($size, $size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.Clear([System.Drawing.Color]::Transparent)
    # 等比缩放，不裁剪（留透明边）
    $scale = [Math]::Min($size / $src.Width, $size / $src.Height)
    $w = [int]($src.Width * $scale)
    $h = [int]($src.Height * $scale)
    $x = [int](($size - $w) / 2)
    $y = [int](($size - $h) / 2)
    $g.DrawImage($src, $x, $y, $w, $h)
    $g.Dispose()
    $bmp.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
    Write-Output "icon: $path"
}

foreach ($s in $sizes) {
    $dir = Join-Path $outDir $s[0]
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
    New-Icon $s[1] (Join-Path $dir "ic_launcher.png")
    Copy-Item (Join-Path $dir "ic_launcher.png") (Join-Path $dir "ic_launcher_round.png") -Force
}
$src.Dispose()
Write-Output "icons done"
