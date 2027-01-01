package com.am.arafat.browserhunter

import java.net.URLEncoder
import java.util.Locale

/**
 * Converts address-bar input into either an explicit HTTP(S) URL or a search URL.
 * Kept free of Android dependencies so every routing edge case is unit-testable.
 */
object SearchUrlPolicy {
    private val hostnamePattern = Regex(
        "^(?:(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)\\.)+[A-Za-z]{2,63}(?::[0-9]{1,5})?(?:/[^\\s]*)?$"
    )
    private val ipv4Pattern = Regex(
        "^(?:[0-9]{1,3}\\.){3}[0-9]{1,3}(?::[0-9]{1,5})?(?:/[^\\s]*)?$"
    )

    fun normalize(raw: String, engine: String): String {
        val value = raw.trim()
        if (value.isEmpty()) return ""

        // URI schemes are case-insensitive. Canonicalize only the scheme while
        // preserving the user's host, path, query, fragment and explicit HTTP choice.
        if (value.startsWith("https://", ignoreCase = true)) {
            return "https://" + value.substring("https://".length)
        }
        if (value.startsWith("http://", ignoreCase = true)) {
            return "http://" + value.substring("http://".length)
        }

        if (!value.any { it.isWhitespace() } && isAddressLike(value)) {
            return "https://$value"
        }

        val query = URLEncoder.encode(value, "UTF-8")
        val base = when (engine.trim().lowercase(Locale.ROOT)) {
            "bing" -> "https://www.bing.com/search?q="
            "duckduckgo" -> "https://duckduckgo.com/?q="
            else -> "https://www.google.com/search?q="
        }
        return base + query
    }

    private fun isAddressLike(value: String): Boolean {
        if (!hasValidPort(value)) return false
        if (hostnamePattern.matches(value)) return true
        if (!ipv4Pattern.matches(value)) return false
        val host = value.substringBefore('/').substringBefore(':')
        return host.split('.').all { part -> part.toIntOrNull()?.let { it in 0..255 } == true }
    }

    private fun hasValidPort(value: String): Boolean {
        val authority = value.substringBefore('/')
        val port = authority.substringAfterLast(':', missingDelimiterValue = "")
        if (port.isEmpty()) return true
        return port.toIntOrNull()?.let { it in 1..65535 } == true
    }
}
