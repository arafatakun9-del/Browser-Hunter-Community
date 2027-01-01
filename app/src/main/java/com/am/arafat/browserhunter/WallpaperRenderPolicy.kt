package com.am.arafat.browserhunter

/**
 * Bounds wallpaper decode size before allocation and keys processed images by URI and blur.
 */
internal object WallpaperRenderPolicy {
    fun sampleSize(width: Int, height: Int, maxDimension: Int = 1024): Int {
        if (width <= 0 || height <= 0 || maxDimension <= 0) return 1
        var sample = 1
        while (maxOf(width, height) / sample > maxDimension) sample *= 2
        return sample
    }

    fun cacheKey(uri: String, blurPercent: Int): String =
        uri + "|" + blurPercent.coerceIn(0, 100)
}
