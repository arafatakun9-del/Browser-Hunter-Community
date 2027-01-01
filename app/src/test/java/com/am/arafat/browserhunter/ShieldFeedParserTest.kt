package com.am.arafat.browserhunter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShieldFeedParserTest {
    @Test fun parsesAdblockRulesWithModifiersAndIgnoresExceptions() {
        val content = listOf(
            "! comment",
            "[Adblock Plus 2.0]",
            "||ads.example^",
            "||track.example^\$third-party",
            "@@||allowed.example^",
            "||bad host.example^"
        ).joinToString("\n")
        val parsed = ShieldFeedParser.parse(content)
        assertEquals(setOf("ads.example", "track.example"), parsed)
    }

    @Test fun parsesHostsEntriesAndAllAliases() {
        val content = listOf(
            "0.0.0.0 ads.example alias.example # local block",
            "127.0.0.1 tracker.example",
            "::1 ipv6-local.example"
        ).joinToString("\n")
        val parsed = ShieldFeedParser.parse(content)
        assertEquals(setOf("ads.example", "alias.example", "tracker.example", "ipv6-local.example"), parsed)
    }

    @Test fun parsesDomainsOnlyFeedsAndNormalizesInternationalNames() {
        val content = listOf(
            "# domain list",
            "Example.COM",
            "bücher.example",
            "localhost",
            "invalid_domain.example"
        ).joinToString("\n")
        val parsed = ShieldFeedParser.parse(content)
        assertTrue(parsed.contains("example.com"))
        assertTrue(parsed.contains("xn--bcher-kva.example"))
        assertEquals(2, parsed.size)
    }

    @Test fun rejectsUrlsWildcardsIpAddressesAndMalformedDomains() {
        val content = listOf(
            "https://bad.example/path",
            "*.wild.example",
            "192.0.2.1",
            "-bad.example",
            "good.example"
        ).joinToString("\n")
        val parsed = ShieldFeedParser.parse(content)
        assertEquals(setOf("good.example"), parsed)
    }
}
