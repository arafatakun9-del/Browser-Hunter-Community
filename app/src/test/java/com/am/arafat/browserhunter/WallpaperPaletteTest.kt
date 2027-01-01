package com.am.arafat.browserhunter

import android.graphics.Bitmap
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Bitmap is a framework API. Run these tests with Robolectric rather than
 * the plain Android stub runner, where Bitmap.createBitmap() is intentionally
 * not implemented and throws "Method ... not mocked".
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE)
class WallpaperPaletteTest {
    @Test fun extractsAVisibleAccentAndKeepsChromeSurfaceDark() {
        val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.rgb(20, 90, 210))

            val palette = WallpaperPalette.from(bitmap)

            assertNotEquals(Color.TRANSPARENT, palette.accent)
            assertTrue(Color.alpha(palette.surface) > 0)
            val surfaceLuminance = (Color.red(palette.surface) * 299 +
                Color.green(palette.surface) * 587 + Color.blue(palette.surface) * 114) / 1000
            assertTrue("Chrome surface must remain dark for readable light text", surfaceLuminance < 45)
            assertNotEquals(Color.rgb(20, 90, 210), palette.accent)
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun producesStableFallbackForTinyNeutralWallpaper() {
        val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.GRAY)

            val first = WallpaperPalette.from(bitmap)
            val second = WallpaperPalette.from(bitmap)

            assertEquals(first, second)
            assertTrue(Color.alpha(first.surface) > 0)
        } finally {
            bitmap.recycle()
        }
    }
    @Test fun darkOverlayControlUsesRealPercentAndKeepsLegacyAlphaValuesReadable() {
        assertEquals(0, WallpaperSettings.overlayAlphaFromPercent(0))
        assertEquals(204, WallpaperSettings.overlayAlphaFromPercent(80))
        assertEquals(112, WallpaperSettings.overlayAlphaFromPercent(44))
        assertEquals(0, WallpaperSettings.overlayPercentFromAlpha(0))
        assertEquals(80, WallpaperSettings.overlayPercentFromAlpha(204))
        assertEquals(44, WallpaperSettings.overlayPercentFromAlpha(112))
        assertEquals(80, WallpaperSettings.overlayPercentFromAlpha(255))
        assertEquals(0, WallpaperSettings.overlayAlphaFromPercent(-10))
        assertEquals(204, WallpaperSettings.overlayAlphaFromPercent(100))
    }

}
