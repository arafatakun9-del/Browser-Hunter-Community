package com.am.arafat.browserhunter

import org.json.JSONArray
import java.net.URI

internal data class BrowserTabSession(
    val urls: List<String>,
    val activeIndex: Int
)

/**
 * Keeps the lightweight browser's open-tab session across process restarts.
 * Only ordinary HTTP(S) destinations are restored; local files and custom
 * schemes must be reopened explicitly through their owning browser feature.
 */
internal object BrowserTabSessionStore {
    const val MAX_TABS = 4

    fun restore(raw: String?, requestedActiveIndex: Int): BrowserTabSession {
        val decoded = try {
            val array = JSONArray(raw ?: "[]")
            buildList {
                for (index in 0 until array.length()) {
                    add(safeTabUrl(array.optString(index, "")))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
        return sanitize(decoded, requestedActiveIndex)
    }

    fun sanitize(urls: List<String>, requestedActiveIndex: Int): BrowserTabSession {
        val bounded = urls.take(MAX_TABS).map(::safeTabUrl).ifEmpty { listOf("") }
        return BrowserTabSession(
            urls = bounded,
            activeIndex = requestedActiveIndex.coerceIn(0, bounded.lastIndex)
        )
    }

    fun encode(session: BrowserTabSession): String =
        JSONArray(session.urls.take(MAX_TABS).map(::safeTabUrl)).toString()

    private fun safeTabUrl(raw: String): String {
        val value = raw.trim()
        if (value.isEmpty()) return ""
        if (value.length > 4096) return ""
        val uri = try { URI(value) } catch (_: Exception) { return "" }
        val scheme = uri.scheme?.lowercase()
        return if (scheme in setOf("http", "https") && !uri.host.isNullOrBlank()) value else ""
    }
}
