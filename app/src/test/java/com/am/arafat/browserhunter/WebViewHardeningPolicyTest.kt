package com.am.arafat.browserhunter

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebViewHardeningPolicyTest {
    @Test fun allowsPermissionsOnlyForValidHttpsOrigins() {
        assertTrue(WebViewHardeningPolicy.isSecureOrigin("https://example.com"))
        assertTrue(WebViewHardeningPolicy.isSecureOrigin("https://sub.example.com:8443/path"))
    }

    @Test fun rejectsHttpOriginsForSensitiveWebsitePermissions() {
        assertFalse(WebViewHardeningPolicy.isSecureOrigin("http://example.com"))
        assertFalse(WebViewHardeningPolicy.isSecureOrigin("http://example.com:8080"))
    }

    @Test fun rejectsMalformedAndNonWebOrigins() {
        assertFalse(WebViewHardeningPolicy.isSecureOrigin(null))
        assertFalse(WebViewHardeningPolicy.isSecureOrigin("file:///data/local/page.html"))
        assertFalse(WebViewHardeningPolicy.isSecureOrigin("javascript:alert(1)"))
        assertFalse(WebViewHardeningPolicy.isSecureOrigin("not a URL"))
    }
}
