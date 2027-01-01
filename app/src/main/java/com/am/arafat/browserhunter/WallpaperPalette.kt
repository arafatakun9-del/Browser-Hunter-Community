package com.am.arafat.browserhunter

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min

/**
 * Small, allocation-bounded wallpaper palette extractor.
 *
 * It samples at most a 24x24 grid, ignores nearly-grey pixels when selecting
 * the accent, and keeps the resulting browser chrome dark enough for white text.
 */
internal data class WallpaperPaletteResult(val accent: Int, val surface: Int)

internal object WallpaperPalette {
    fun from(bitmap: Bitmap): WallpaperPaletteResult {
        if (bitmap.width <= 0 || bitmap.height <= 0) {
            return WallpaperPaletteResult(Color.rgb(197, 216, 238), Color.argb(205, 24, 31, 43))
        }

        val sampleWidth = min(24, bitmap.width)
        val sampleHeight = min(24, bitmap.height)
        val stepX = max(1, bitmap.width / sampleWidth)
        val stepY = max(1, bitmap.height / sampleHeight)
        var red = 0L
        var green = 0L
        var blue = 0L
        var count = 0
        var bestScore = -1f
        val hsv = FloatArray(3)
        var accentHue = 210f
        var accentSaturation = 0.42f

        for (y in 0 until sampleHeight) {
            for (x in 0 until sampleWidth) {
                val color = bitmap.getPixel(min(bitmap.width - 1, x * stepX),
                    min(bitmap.height - 1, y * stepY))
                if (Color.alpha(color) < 96) continue
                red += Color.red(color)
                green += Color.green(color)
                blue += Color.blue(color)
                count++

                Color.colorToHSV(color, hsv)
                val score = hsv[1] * (0.35f + hsv[2] * 0.65f)
                if (hsv[1] >= 0.22f && hsv[2] >= 0.18f && score > bestScore) {
                    bestScore = score
                    accentHue = hsv[0]
                    accentSaturation = hsv[1].coerceIn(0.38f, 0.68f)
                }
            }
        }

        val accent = Color.HSVToColor(floatArrayOf(accentHue, accentSaturation, 0.92f))
        val averageRed = if (count == 0) 24 else (red / count).toInt()
        val averageGreen = if (count == 0) 31 else (green / count).toInt()
        val averageBlue = if (count == 0) 43 else (blue / count).toInt()
        // Keep the average hue as a subtle surface tint, with a dark luminance ceiling.
        val surfaceRed = (averageRed * 0.22f + 12f).toInt().coerceIn(12, 38)
        val surfaceGreen = (averageGreen * 0.22f + 15f).toInt().coerceIn(15, 42)
        val surfaceBlue = (averageBlue * 0.22f + 21f).toInt().coerceIn(21, 50)
        return WallpaperPaletteResult(
            accent = accent,
            surface = Color.argb(218, surfaceRed, surfaceGreen, surfaceBlue)
        )
    }
}
