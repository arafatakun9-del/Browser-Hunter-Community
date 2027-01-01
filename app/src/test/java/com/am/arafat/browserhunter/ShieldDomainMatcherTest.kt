package com.am.arafat.browserhunter

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShieldDomainMatcherTest {
    private val rules = setOf("ads.example", "tracker.test")

    @Test fun matchesExactHost() {
        assertTrue(ShieldDomainMatcher.matches("ads.example", rules))
    }

    @Test fun matchesSubdomains() {
        assertTrue(ShieldDomainMatcher.matches("cdn.ads.example", rules))
        assertTrue(ShieldDomainMatcher.matches("a.b.tracker.test", rules))
    }

    @Test fun rejectsLookalikeSuffixes() {
        assertFalse(ShieldDomainMatcher.matches("notads.example", rules))
        assertFalse(ShieldDomainMatcher.matches("ads.example.attacker.test", rules))
    }

    @Test fun normalizesCaseAndTrailingDot() {
        assertTrue(ShieldDomainMatcher.matches("CDN.ADS.EXAMPLE.", rules))
    }
}
