package com.am.arafat.browserhunter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WebsiteSecurityPolicyTest {
    @Test fun normalizesOriginsAndDropsPathsAndDefaultPorts() {
        assertEquals("https://example.com", WebsiteSecurityPolicy.normalizeOrigin("https://EXAMPLE.com:443/a?q=1"))
        assertEquals("http://example.com:8080", WebsiteSecurityPolicy.normalizeOrigin("http://example.com:8080/path"))
    }
    @Test fun rejectsNonWebAndMalformedOrigins() {
        assertNull(WebsiteSecurityPolicy.normalizeOrigin("javascript:alert(1)"))
        assertNull(WebsiteSecurityPolicy.normalizeOrigin("file:///etc/passwd"))
        assertNull(WebsiteSecurityPolicy.normalizeOrigin("not a url"))
    }
    @Test fun feedMissIsNeverLabeledSafe() {
        assertEquals("KNOWN_THREAT", WebsiteSecurityPolicy.assessment("https://bad.example", true, true))
        assertEquals("INSECURE_CONNECTION", WebsiteSecurityPolicy.assessment("http://example.com", false, true))
        assertEquals("UNKNOWN", WebsiteSecurityPolicy.assessment("https://example.com", false, false))
        assertEquals("NO_FEED_MATCH_NOT_CERTIFIED_SAFE", WebsiteSecurityPolicy.assessment("https://example.com", false, true))
    }
}
