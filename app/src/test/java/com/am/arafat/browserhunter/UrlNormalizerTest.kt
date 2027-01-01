package com.am.arafat.browserhunter

import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.URLEncoder

class UrlNormalizerTest {
    private fun normalize(raw: String): String {
        val value = raw.trim()
        if (value.isEmpty()) return ""
        if (value.contains(" ") || (!value.contains(".") && !value.startsWith("http"))) {
            return "https://www.google.com/search?q=" + URLEncoder.encode(value, "UTF-8")
        }
        return if (value.startsWith("http://") || value.startsWith("https://")) value else "https://$value"
    }

    @Test fun domainGetsHttps() = assertEquals("https://example.com", normalize("example.com"))
    @Test fun searchTextBecomesSearchUrl() = assertEquals("https://www.google.com/search?q=hello+world", normalize("hello world"))
    @Test fun explicitHttpIsPreserved() = assertEquals("http://example.com", normalize("http://example.com"))
    @Test fun blankInputStaysBlank() = assertEquals("", normalize("  "))
}
