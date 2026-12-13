<#
.SYNOPSIS
    Rebuilds the launcher icon, the adaptive icon layers and the splash artwork
    from app/src/main/assets/icon_final.png.

.DESCRIPTION
    The artwork is a white mark on a green disc, exported on a black square. The
    black surround is not part of the icon: the disc is inscribed in the square and
    the mark is white, so the two can be separated exactly.

    Outputs:
      res/drawable-nodpi/ic_launcher_foreground.png  432px, mark only, transparent.
          The adaptive icon background supplies the green, so the launcher mask is
          what shapes the icon. The mark is drawn at 75% of the 72dp visible circle
          (50% of the 108dp layer), matching its proportion inside the disc.
      res/drawable-nodpi/ic_splash_foreground.png    432px, the disc plus mark.
          Android 12+ fits the splash image into 288dp and masks everything
          outside a centred 192dp circle (2/3 of the image), so the disc is
          drawn at 64% of the canvas to stay inside that circle at all four
          cardinal points instead of being clipped flat.
      res/mipmap-*/ic_launcher.png, ic_launcher_round.png   48..192px, full disc.
          Legacy fallbacks; minSdk is 26, so the adaptive icon is what devices use.

    The mark's antialiasing is rebuilt from the red channel (green is ~7, white is
    ~254), so nothing is resampled from the black surround and no dark fringe is
    carried into the transparent edges.

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File tools/generate-app-icons.ps1
#>
[CmdletBinding()]
param(
    [string]$Source,
    [string]$ResDir
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

if (-not $Source) { $Source = Join-Path $PSScriptRoot "..\app\src\main\assets\icon_final.png" }
if (-not $ResDir) { $ResDir = Join-Path $PSScriptRoot "..\app\src\main\res" }

$sourcePath = (Resolve-Path -LiteralPath $Source).Path
$resPath = (Resolve-Path -LiteralPath $ResDir).Path

if (-not ("Decluttr.Icons.AppIconGenerator" -as [type])) {
    Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @'
using System;
using System.Collections.Generic;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.IO;
using System.Runtime.InteropServices;
using System.Text;

namespace Decluttr.Icons
{
    public static class AppIconGenerator
    {
        private const int MarkAlphaThreshold = 128;

        public static string Run(string sourcePath, string resDir)
        {
            var report = new StringBuilder();

            using (var source = new Bitmap(sourcePath))
            {
                int width = source.Width;
                int height = source.Height;
                var bounds = new Rectangle(0, 0, width, height);

                using (var pixels = new Bitmap(width, height, PixelFormat.Format32bppArgb))
                {
                    using (var g = Graphics.FromImage(pixels))
                    {
                        g.DrawImage(source, bounds);
                    }

                    Color green;
                    double markRadius;
                    var mark = ReadMark(pixels, bounds, report, out green, out markRadius);
                    double markHeight = ReadMarkHeight(mark);
                    report.AppendLine(
                        "mark " + mark.Width + "x" + mark.Height +
                        ", height ratio of the disc = " + markHeight.ToString("0.000"));

                    // The adaptive foreground is 108dp; only the central 66dp circle
                    // is guaranteed to survive every launcher mask. Refuse to write
                    // an icon whose mark reaches past that circle.
                    const int ForegroundCanvas = 432;
                    const double MarkHeightRatio = 0.5;
                    double safeRadius = ForegroundCanvas * (66.0 / 108.0) / 2.0;
                    double scaledRadius = markRadius * ((ForegroundCanvas * MarkHeightRatio) / markHeight);
                    report.AppendLine(
                        "mark radius at " + ForegroundCanvas + "px = " + scaledRadius.ToString("0.0") +
                        " (safe zone " + safeRadius.ToString("0.0") + ")");
                    if (scaledRadius > safeRadius)
                    {
                        throw new InvalidOperationException(
                            "The mark reaches outside the 66dp safe zone; a circular launcher mask " +
                            "would clip it. Reduce MarkHeightRatio or adjust the artwork.");
                    }

                    // Without an icon background the splash image is fitted into
                    // 288dp and only a centred 192dp circle (2/3 of the image) is
                    // visible. The disc must fit inside that circle or its four
                    // cardinal points are clipped flat; 64% leaves a small margin
                    // for OEM mask variance. Refuse to write a disc that reaches
                    // past the mask.
                    const double SplashDiscRatio = 0.64;
                    double splashDiscDiameter = ForegroundCanvas * SplashDiscRatio;
                    double splashMaskDiameter = ForegroundCanvas * (2.0 / 3.0);
                    report.AppendLine(
                        "splash disc diameter at " + ForegroundCanvas + "px = " + splashDiscDiameter.ToString("0.0") +
                        " (mask circle " + splashMaskDiameter.ToString("0.0") + ")");
                    if (splashDiscDiameter > splashMaskDiameter)
                    {
                        throw new InvalidOperationException(
                            "The splash disc reaches outside the 192dp mask circle; the system would clip its edges. Reduce SplashDiscRatio.");
                    }

                    string drawables = Path.Combine(resDir, "drawable-nodpi");
                    DrawMarkOnly(mark, markHeight, ForegroundCanvas, MarkHeightRatio, Path.Combine(drawables, "ic_launcher_foreground.png"));
                    DrawDisc(mark, green, ForegroundCanvas, SplashDiscRatio, Path.Combine(drawables, "ic_splash_foreground.png"));

                    int[] densities = { 48, 72, 96, 144, 192 };
                    string[] buckets = { "mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi" };
                    for (int i = 0; i < densities.Length; i++)
                    {
                        string dir = Path.Combine(resDir, "mipmap-" + buckets[i]);
                        DrawDisc(mark, green, densities[i], 1.0, Path.Combine(dir, "ic_launcher.png"));
                        DrawDisc(mark, green, densities[i], 1.0, Path.Combine(dir, "ic_launcher_round.png"));
                    }

                    report.AppendLine("written to " + resDir);
                }
            }

            return report.ToString();
        }

        /// <summary>
        /// Turns the artwork into a transparent white mark. Coverage comes from the
        /// red channel: the green background has almost no red, the mark has ~254.
        /// </summary>
        private static Bitmap ReadMark(Bitmap pixels, Rectangle bounds, StringBuilder report, out Color green, out double markRadius)
        {
            int width = bounds.Width;
            int height = bounds.Height;
            var data = pixels.LockBits(bounds, ImageLockMode.ReadOnly, PixelFormat.Format32bppArgb);
            int stride = data.Stride;
            var bytes = new byte[stride * height];
            Marshal.Copy(data.Scan0, bytes, 0, bytes.Length);
            pixels.UnlockBits(data);

            var counts = new Dictionary<int, int>();
            for (int y = 0; y < height; y += 4)
            {
                int row = y * stride;
                for (int x = 0; x < width; x += 4)
                {
                    int i = row + x * 4;
                    int b = bytes[i];
                    int g = bytes[i + 1];
                    int r = bytes[i + 2];
                    if (g > 40 && r < 40 && g > b + 10)
                    {
                        int key = (r << 16) | (g << 8) | b;
                        int count;
                        counts.TryGetValue(key, out count);
                        counts[key] = count + 1;
                    }
                }
            }

            int dominant = 0;
            int dominantCount = -1;
            foreach (var entry in counts)
            {
                if (entry.Value > dominantCount)
                {
                    dominantCount = entry.Value;
                    dominant = entry.Key;
                }
            }

            green = Color.FromArgb(255, (dominant >> 16) & 255, (dominant >> 8) & 255, dominant & 255);
            report.AppendLine("artwork green #" + green.R.ToString("X2") + green.G.ToString("X2") + green.B.ToString("X2"));

            var mark = new Bitmap(width, height, PixelFormat.Format32bppArgb);
            var markData = mark.LockBits(bounds, ImageLockMode.WriteOnly, PixelFormat.Format32bppArgb);
            int markStride = markData.Stride;
            var markBytes = new byte[markStride * height];
            double denominator = Math.Max(1, 254 - green.R);

            // The artwork came from a lossy source, so the green/black boundary and
            // the flat green carry faint ringing. Coverage is measured first, then
            // the noise floor and everything outside the mark are dropped.
            var coverageBytes = new byte[width * height];
            double centreX = width / 2.0;
            double centreY = height / 2.0;
            double markedRadiusSquared = 0;

            for (int y = 0; y < height; y++)
            {
                int row = y * stride;
                for (int x = 0; x < width; x++)
                {
                    int i = row + x * 4;
                    double coverage = (bytes[i + 2] - green.R) / denominator;
                    if (coverage < 0) coverage = 0;
                    if (coverage > 1) coverage = 1;

                    byte alpha = (byte)Math.Round(coverage * 255);
                    coverageBytes[y * width + x] = alpha;

                    if (alpha >= 64)
                    {
                        double dx = (x + 0.5) - centreX;
                        double dy = (y + 0.5) - centreY;
                        double radiusSquared = dx * dx + dy * dy;
                        if (radiusSquared > markedRadiusSquared) markedRadiusSquared = radiusSquared;
                    }
                }
            }

            double cutoff = Math.Min(width / 2.0 - 8, Math.Sqrt(markedRadiusSquared) + 24);
            double cutoffSquared = cutoff * cutoff;

            for (int y = 0; y < height; y++)
            {
                int markRow = y * markStride;
                for (int x = 0; x < width; x++)
                {
                    byte alpha = coverageBytes[y * width + x];
                    if (alpha < 16)
                    {
                        alpha = 0;
                    }
                    else
                    {
                        double dx = (x + 0.5) - centreX;
                        double dy = (y + 0.5) - centreY;
                        if (dx * dx + dy * dy > cutoffSquared) alpha = 0;
                    }

                    int j = markRow + x * 4;
                    markBytes[j] = 255;
                    markBytes[j + 1] = 255;
                    markBytes[j + 2] = 255;
                    markBytes[j + 3] = alpha;
                }
            }

            Marshal.Copy(markBytes, 0, markData.Scan0, markBytes.Length);
            mark.UnlockBits(markData);
            markRadius = Math.Sqrt(markedRadiusSquared);
            return mark;
        }

        /// <summary>Height of the opaque mark inside the artwork square.</summary>
        private static double ReadMarkHeight(Bitmap mark)
        {
            var bounds = new Rectangle(0, 0, mark.Width, mark.Height);
            var data = mark.LockBits(bounds, ImageLockMode.ReadOnly, PixelFormat.Format32bppArgb);
            int stride = data.Stride;
            var bytes = new byte[stride * mark.Height];
            Marshal.Copy(data.Scan0, bytes, 0, bytes.Length);
            mark.UnlockBits(data);

            int top = int.MaxValue;
            int bottom = -1;
            for (int y = 0; y < mark.Height; y++)
            {
                int row = y * stride;
                for (int x = 0; x < mark.Width; x++)
                {
                    if (bytes[row + x * 4 + 3] >= MarkAlphaThreshold)
                    {
                        if (y < top) top = y;
                        if (y > bottom) bottom = y;
                        break;
                    }
                }
            }

            return bottom < 0 ? 1 : bottom - top + 1;
        }

        private static Graphics Prepare(Bitmap target)
        {
            var g = Graphics.FromImage(target);
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.InterpolationMode = InterpolationMode.HighQualityBicubic;
            g.PixelOffsetMode = PixelOffsetMode.HighQuality;
            g.CompositingQuality = CompositingQuality.HighQuality;
            return g;
        }

        /// <summary>Transparent canvas with only the white mark, centred.</summary>
        private static void DrawMarkOnly(Bitmap mark, double markHeight, int size, double markHeightRatio, string path)
        {
            using (var target = new Bitmap(size, size, PixelFormat.Format32bppArgb))
            using (var g = Prepare(target))
            {
                double scale = (size * markHeightRatio) / markHeight;
                float side = (float)(mark.Width * scale);
                float offset = (size - side) / 2f;
                g.DrawImage(mark, new RectangleF(offset, offset, side, side));
                Save(target, path);
            }
        }

        /// <summary>Opaque disc with the mark, sized as a fraction of the canvas.</summary>
        private static void DrawDisc(Bitmap mark, Color green, int size, double diameterRatio, string path)
        {
            using (var target = new Bitmap(size, size, PixelFormat.Format32bppArgb))
            using (var g = Prepare(target))
            {
                float diameter = (float)(size * diameterRatio);
                float offset = (float)((size - diameter) / 2.0);
                using (var brush = new SolidBrush(green))
                {
                    g.FillEllipse(brush, new RectangleF(offset, offset, diameter, diameter));
                }
                g.DrawImage(mark, new RectangleF(offset, offset, diameter, diameter));
                Save(target, path);
            }
        }

        private static void Save(Bitmap bitmap, string path)
        {
            Directory.CreateDirectory(Path.GetDirectoryName(path));
            bitmap.Save(path, ImageFormat.Png);
        }
    }
}
'@
}

[Decluttr.Icons.AppIconGenerator]::Run($sourcePath, $resPath)
