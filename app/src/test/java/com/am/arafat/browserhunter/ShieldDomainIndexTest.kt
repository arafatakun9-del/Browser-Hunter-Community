package com.am.arafat.browserhunter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShieldDomainIndexTest {
    @Test fun matchesThreatAndAdDomainsFromOneSnapshot() {
        val index = ShieldDomainIndex(
            threatDomains = setOf("phishing.example", "malware.test"),
            adDomains = setOf("ads.example", "tracker.test"),
            version = 7L
        )
        assertTrue(index.isThreat("login.phishing.example"))
        assertTrue(index.isThreat("malware.test"))
        assertTrue(index.isAd("cdn.ads.example"))
        assertTrue(index.isAd("tracker.test"))
        assertFalse(index.isThreat("safe.example"))
        assertFalse(index.isAd("notads.example"))
    }

    @Test fun enforcesDnsLabelBoundariesAndNormalization() {
        val index = ShieldDomainIndex(setOf("bad.example"), emptySet(), 1L)
        assertTrue(index.isThreat("CDN.BAD.EXAMPLE."))
        assertFalse(index.isThreat("notbad.example"))
        assertFalse(index.isThreat("bad.example.attacker.test"))
        assertFalse(index.isThreat(""))
    }

    @Test fun snapshotDefensivelyCopiesMutableInputSets() {
        val threats = mutableSetOf("bad.example")
        val ads = mutableSetOf("ads.example")
        val index = ShieldDomainIndex(threats, ads, 2L)

        threats.clear()
        threats.add("new-bad.example")
        ads.clear()

        assertTrue(index.isThreat("sub.bad.example"))
        assertFalse(index.isThreat("new-bad.example"))
        assertTrue(index.isAd("ads.example"))
    }

    @Test fun matcherUsesLabelBoundariesForSmallAndLargeRuleSets() {
        val rules = setOf("ads.example", "tracker.test", "metrics.sample")
        assertTrue(ShieldDomainMatcher.matches("cdn.ads.example", rules))
        assertTrue(ShieldDomainMatcher.matches("tracker.test.", rules))
        assertFalse(ShieldDomainMatcher.matches("notads.example", rules))
        assertFalse(ShieldDomainMatcher.matches("ads.example.attacker.test", rules))
    }

    @Test fun exposesSnapshotGenerationAndDomainCounts() {
        val index = ShieldDomainIndex(setOf("one.example", "two.example"), setOf("ads.example"), 12L)
        assertEquals(12L, index.version)
        assertEquals(2, index.threatCount)
        assertEquals(1, index.adCount)
    }

    @Test fun cachesCombinedThreatAndAdVerdictsForRepeatedHosts() {
        val index = ShieldDomainIndex(setOf("bad.example"), setOf("ads.example"), 13L)
        assertTrue(index.isThreat("sub.bad.example"))
        assertFalse(index.isAd("sub.bad.example"))
        assertEquals(1, index.cachedHostCount)

        assertTrue(index.isAd("cdn.ads.example"))
        assertEquals(2, index.cachedHostCount)
        assertTrue(index.isAd("CDN.ADS.EXAMPLE."))
        assertEquals("Case and trailing-dot variants should share a cache entry", 2, index.cachedHostCount)
    }

    @Test fun rejectsMalformedAndOversizedHostsWithoutCachingThem() {
        val index = ShieldDomainIndex(setOf("bad.example"), emptySet(), 16L)
        assertFalse(index.isThreat("x".repeat(254)))
        assertFalse(index.isThreat("bad..example"))
        assertFalse(index.isThreat(".bad.example"))
        assertEquals(0, index.cachedHostCount)
    }

    @Test fun verdictCacheHasAFixedMemoryBound() {
        val index = ShieldDomainIndex(setOf("bad.example"), emptySet(), 14L)
        repeat(5000) { index.isThreat("host-$it.safe.example") }
        assertTrue(index.cachedHostCount <= ShieldDomainIndex.MAX_CACHE_ENTRIES)
    }

    @Test fun verdictCacheRemainsBoundedUnderConcurrentRequestThreads() {
        val index = ShieldDomainIndex(
            threatDomains = setOf("malware.example"),
            adDomains = setOf("ads.example"),
            version = 15L
        )
        val workers = java.util.concurrent.Executors.newFixedThreadPool(8)
        try {
            val tasks = (0 until 8).map { worker ->
                workers.submit {
                    repeat(1200) { item ->
                        val host = "host-$worker-$item.safe.example"
                        assertFalse(index.isThreat(host))
                        assertFalse(index.isAd(host))
                    }
                    assertTrue(index.isThreat("cdn.malware.example"))
                    assertTrue(index.isAd("img.ads.example"))
                }
            }
            tasks.forEach { it.get(20, java.util.concurrent.TimeUnit.SECONDS) }
            assertTrue(
                "Concurrent request traffic must not grow the verdict cache without a bound",
                index.cachedHostCount <= ShieldDomainIndex.MAX_CACHE_ENTRIES
            )
        } finally {
            workers.shutdownNow()
        }
    }
}
