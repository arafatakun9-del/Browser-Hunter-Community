package com.am.arafat.browserhunter

/** Pure mode resolution; callers refresh this only at navigation/settings boundaries. */
internal object ShieldModePolicy {
    fun resolve(enabled: Boolean, autoMode: Boolean, manualMode: String, unmetered: Boolean): String {
        if (!enabled) return "off"
        if (!autoMode) return manualMode.takeIf { it == "normal" || it == "strict" || it == "off" } ?: "normal"
        return if (unmetered) "strict" else "normal"
    }
}

/**
 * Publishes a page-origin exception snapshot for WebView request threads.
 * Exceptions are exact-origin only; null/unsupported origins never inherit one.
 */
internal object CompatibilityExceptionPolicy {
    fun activeOrigin(navigationOrigin: String?, exceptions: Set<String>): String? =
        navigationOrigin?.takeIf { it in exceptions }
}
