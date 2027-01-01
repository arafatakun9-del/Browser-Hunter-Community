package com.am.arafat.browserhunter

import java.util.Locale

/** Small, deterministic presentation helpers for Download Manager rows. */
internal object DownloadDisplayPolicy {
    fun progressPercent(downloadedBytes: Long, totalBytes: Long): Int? {
        if (totalBytes <= 0L) return null
        val safeDownloaded = downloadedBytes.coerceAtLeast(0L)
        return ((safeDownloaded.toDouble() / totalBytes.toDouble()) * 100.0)
            .toInt()
            .coerceIn(0, 100)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 0L) return "Unknown size"
        if (bytes < 1024L) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var unit = -1
        while (value >= 1024.0 && unit < units.lastIndex) {
            value /= 1024.0
            unit++
        }
        return String.format(Locale.ROOT, "%.1f %s", value, units[unit])
    }

    fun progressText(downloadedBytes: Long, totalBytes: Long): String {
        return if (totalBytes > 0L) {
            "${formatBytes(downloadedBytes)} / ${formatBytes(totalBytes)}"
        } else {
            "${formatBytes(downloadedBytes)} downloaded • total size unknown"
        }
    }
}
