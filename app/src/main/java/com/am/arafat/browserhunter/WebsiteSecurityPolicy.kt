package com.am.arafat.browserhunter

import java.net.URI
import java.util.Locale

/** Conservative origin validation. A threat-feed miss is never proof of safety. */
object WebsiteSecurityPolicy {
    fun normalizeOrigin(raw: String): String? {
        return try {
            val uri = URI(raw.trim())
            val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
            if (scheme != "http" && scheme != "https") return null
            val host = uri.host?.lowercase(Locale.ROOT)?.trimEnd('.') ?: return null
            if (host.isBlank() || host.any { it.isWhitespace() }) return null
            val port = uri.port
            val defaultPort = (scheme == "http" && port == 80) || (scheme == "https" && port == 443)
            "$scheme://$host" + if (port >= 0 && !defaultPort) ":$port" else ""
        } catch (_: Exception) {
            null
        }
    }

    fun assessment(origin: String?, knownThreat: Boolean, databaseAvailable: Boolean): String {
        if (origin.isNullOrBlank()) return "UNKNOWN"
        if (knownThreat) return "KNOWN_THREAT"
        if (origin.startsWith("http://", true)) return "INSECURE_CONNECTION"
        if (!databaseAvailable) return "UNKNOWN"
        return "NO_FEED_MATCH_NOT_CERTIFIED_SAFE"
    }
}
