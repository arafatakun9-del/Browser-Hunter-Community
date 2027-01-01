package com.am.arafat.browserhunter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.HttpURLConnection

class ShieldFeedCachePolicyTest {
    @Test fun notModifiedResponseReusesCachedSourceDomains() {
        val cached = setOf("cached.example")
        assertEquals(cached, ShieldFeedCachePolicy.resolve(HttpURLConnection.HTTP_NOT_MODIFIED, emptySet(), cached))
    }

    @Test fun notModifiedWithoutCacheFailsClosed() {
        assertNull(ShieldFeedCachePolicy.resolve(HttpURLConnection.HTTP_NOT_MODIFIED, emptySet(), emptySet()))
    }

    @Test fun successfulChangedResponseUsesNewParsedDomains() {
        val downloaded = setOf("new.example")
        assertEquals(downloaded, ShieldFeedCachePolicy.resolve(HttpURLConnection.HTTP_OK, downloaded, setOf("old.example")))
    }

    @Test fun emptyOrErrorResponseDoesNotReplaceCachedData() {
        assertNull(ShieldFeedCachePolicy.resolve(HttpURLConnection.HTTP_OK, emptySet(), setOf("old.example")))
        assertNull(ShieldFeedCachePolicy.resolve(503, setOf("new.example"), setOf("old.example")))
    }
}
