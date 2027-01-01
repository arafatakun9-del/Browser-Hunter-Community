package com.am.arafat.browserhunter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class WallpaperRenderPolicyTest {
    @Test fun boundsLargeWallpaperDecodeToAbout1024Pixels() {
        assertEquals(4, WallpaperRenderPolicy.sampleSize(4032, 3024))
        assertEquals(1, WallpaperRenderPolicy.sampleSize(1024, 768))
        assertEquals(1, WallpaperRenderPolicy.sampleSize(0, 768))
    }

    @Test fun cacheKeySeparatesBlurLevelsAndClampsInvalidValues() {
        assertEquals("content://wallpaper/1|0", WallpaperRenderPolicy.cacheKey("content://wallpaper/1", -5))
        assertEquals("content://wallpaper/1|100", WallpaperRenderPolicy.cacheKey("content://wallpaper/1", 150))
        assertNotEquals(WallpaperRenderPolicy.cacheKey("content://wallpaper/1", 10),
            WallpaperRenderPolicy.cacheKey("content://wallpaper/1", 20))
    }
}
