package com.am.arafat.browserhunter

/** Security decisions shared by WebView permission gates and covered by unit tests. */
internal object WebViewHardeningPolicy {
    fun isSecureOrigin(origin: String?): Boolean {
        val normalized = origin?.let { WebsiteSecurityPolicy.normalizeOrigin(it) } ?: return false
        return normalized.startsWith("https://")
    }
}
