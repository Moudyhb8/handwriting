# Recreate both Play images from the launcher's vector geometry.
Add-Type -AssemblyName System.Drawing
$target = Join-Path $PSScriptRoot '..\release\rc1\play'
function Draw-HandwritingMark([System.Drawing.Graphics]$canvas, [float]$x, [float]$y, [float]$scale, [System.Drawing.Color]$ink) {
    $state=$canvas.Save()
    $canvas.TranslateTransform($x,$y)
    $canvas.ScaleTransform($scale,$scale)
    $stroke=New-Object System.Drawing.Pen($ink,4.3)
    $stroke.StartCap=$stroke.EndCap=[Drawing.Drawing2D.LineCap]::Round
    $stroke.LineJoin=[Drawing.Drawing2D.LineJoin]::Round
    $curve=New-Object Drawing.Drawing2D.GraphicsPath
    $curve.AddBezier(26,60,43,57,61,34,52,31)
    $curve.AddBezier(52,31,44,28,35,57,35,69)
    $curve.AddBezier(35,69,40,58,55,42,50,57)
    $curve.AddBezier(50,57,41,80,59,53,61,53)
    $curve.AddBezier(61,53,62,54,55,67,61,65)
    $curve.AddBezier(61,65,70,62,76,54,81,54)
    $canvas.DrawPath($stroke,$curve)
    $fill=New-Object Drawing.SolidBrush($ink)
    $canvas.FillEllipse($fill,63.85,37.6,6.4,6.4)
    $canvas.Restore($state)
    $fill.Dispose()
    $curve.Dispose()
    $stroke.Dispose()
}
$blue=[Drawing.ColorTranslator]::FromHtml('#4E55DA')
$icon=[Drawing.Bitmap]::new(512,512,[Drawing.Imaging.PixelFormat]::Format32bppArgb)
$draw=[Drawing.Graphics]::FromImage($icon)
$draw.SmoothingMode='AntiAlias'
$draw.Clear($blue)
Draw-HandwritingMark $draw -85 -65 6.35 ([Drawing.Color]::White)
$icon.Save((Join-Path $target 'icon.png'),[Drawing.Imaging.ImageFormat]::Png)
$draw.Dispose()
$icon.Dispose()
$feature=[Drawing.Bitmap]::new(1024,500,[Drawing.Imaging.PixelFormat]::Format24bppRgb)
$draw=[Drawing.Graphics]::FromImage($feature)
$draw.SmoothingMode='AntiAlias'
$draw.TextRenderingHint='AntiAliasGridFit'
$bg=[Drawing.Drawing2D.LinearGradientBrush]::new([Drawing.Rectangle]::new(0,0,1024,500),[Drawing.ColorTranslator]::FromHtml('#29286E'),$blue,18)
$draw.FillRectangle($bg,0,0,1024,500)
$font=[Drawing.Font]::new("Segoe UI",58,[Drawing.FontStyle]::Bold,[Drawing.GraphicsUnit]::Pixel)
$draw.DrawString("Handwriting",$font,[Drawing.Brushes]::White,102,206)
$draw.TranslateTransform(732,250)
$draw.RotateTransform(-9)
$draw.FillRectangle([Drawing.Brushes]::Lavender,-109,-144,241,318)
$draw.FillRectangle([Drawing.Brushes]::White,-128,-160,241,318)
$line=[Drawing.Pen]::new([Drawing.ColorTranslator]::FromHtml('#D5DCFB'),1.8)
foreach($i in -2..2){$draw.DrawLine($line,-105,39+46*$i,90,39+46*$i)}
Draw-HandwritingMark $draw -162 -154 2.85 $blue
$feature.Save((Join-Path $target 'feature.png'),[Drawing.Imaging.ImageFormat]::Png)
$draw.Dispose()
$feature.Dispose()
$bg.Dispose()
$font.Dispose()
$line.Dispose()
