package com.am.arafat.browserhunter

import android.net.Uri

/**
 * File-picker results are untrusted. Only external content-provider URIs are
 * passed back to WebView; file paths and this app's own private provider are rejected.
 */
internal object WebFileChooserPolicy {
    fun filterSafeContentUris(uris: Array<Uri>?, appPackageName: String): Array<Uri>? {
        if (uris.isNullOrEmpty() || appPackageName.isBlank()) return null
        val distinct = uris.distinct()
        if (distinct.isEmpty()) return null
        val safe = distinct.all { uri ->
            val authority = uri.authority.orEmpty()
            uri.scheme.equals("content", ignoreCase = true) &&
                authority.isNotBlank() &&
                authority != appPackageName &&
                !authority.startsWith("$appPackageName.")
        }
        return if (safe) distinct.toTypedArray() else null
    }
}
