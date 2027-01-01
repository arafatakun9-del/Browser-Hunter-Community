package com.am.arafat.browserhunter

import kotlin.math.roundToInt

/**
 * Converts the user-facing 0–80% dark-overlay control into Android's 0–255
 * alpha channel while remaining compatible with values saved by older builds.
 */
internal object WallpaperSettings {
    fun overlayAlphaFromPercent(percent: Int): Int =
        (percent.coerceIn(0, 80) * 255f / 100f).roundToInt()

    fun overlayPercentFromAlpha(alpha: Int): Int =
        (alpha.coerceIn(0, 255) * 100f / 255f).roundToInt().coerceIn(0, 80)
}
