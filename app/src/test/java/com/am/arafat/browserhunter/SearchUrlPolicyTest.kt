package com.am.arafat.browserhunter

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchUrlPolicyTest {
    @Test fun blankInputStaysBlank() {
        assertEquals("", SearchUrlPolicy.normalize("  \n", "Google"))
    }

    @Test fun singleWordUsesSelectedEngine() {
        assertEquals("https://www.google.com/search?q=browser", SearchUrlPolicy.normalize("browser", "Google"))
        assertEquals("https://www.bing.com/search?q=browser", SearchUrlPolicy.normalize("browser", "Bing"))
        assertEquals("https://duckduckgo.com/?q=browser", SearchUrlPolicy.normalize("browser", "DuckDuckGo"))
    }

    @Test fun bengaliQueryIsUtf8EncodedForEveryEngine() {
        val expectedQuery = "%E0%A6%AC%E0%A7%8D%E0%A6%B0%E0%A6%BE%E0%A6%89%E0%A6%9C%E0%A6%BE%E0%A6%B0"
        assertEquals("https://www.google.com/search?q=$expectedQuery", SearchUrlPolicy.normalize("ব্রাউজার", "Google"))
        assertEquals("https://www.bing.com/search?q=$expectedQuery", SearchUrlPolicy.normalize("ব্রাউজার", "Bing"))
        assertEquals("https://duckduckgo.com/?q=$expectedQuery", SearchUrlPolicy.normalize("ব্রাউজার", "DuckDuckGo"))
    }

    @Test fun queryWithReservedCharactersIsEncoded() {
        assertEquals(
            "https://www.bing.com/search?q=C%2B%2B+%26+Android%3F",
            SearchUrlPolicy.normalize("C++ & Android?", "Bing")
        )
    }

    @Test fun domainsAndPathsGetHttps() {
        assertEquals("https://example.com", SearchUrlPolicy.normalize("example.com", "Google"))
        assertEquals("https://www.example.com/path?q=1", SearchUrlPolicy.normalize("www.example.com/path?q=1", "Google"))
    }

    @Test fun ipv4AddressIsNotTreatedAsSearchText() {
        assertEquals("https://192.168.1.1:8080", SearchUrlPolicy.normalize("192.168.1.1:8080", "Google"))
    }

    @Test fun invalidIpv4IsSearchText() {
        assertEquals("https://www.google.com/search?q=999.168.1.1", SearchUrlPolicy.normalize("999.168.1.1", "Google"))
    }

    @Test fun outOfRangePortIsNotAcceptedAsAnAddress() {
        assertEquals(
            "https://www.google.com/search?q=example.com%3A65536",
            SearchUrlPolicy.normalize("example.com:65536", "Google")
        )
    }

    @Test fun explicitHttpSchemesArePreservedAndCanonicalized() {
        assertEquals("http://example.com", SearchUrlPolicy.normalize("http://example.com", "Bing"))
        assertEquals("https://example.com/path", SearchUrlPolicy.normalize("HTTPS://example.com/path", "DuckDuckGo"))
        assertEquals("http://Example.com/Path?q=1#part", SearchUrlPolicy.normalize("HTTP://Example.com/Path?q=1#part", "Google"))
    }

    @Test fun unknownEngineSafelyFallsBackToGoogle() {
        assertEquals("https://www.google.com/search?q=hello+world", SearchUrlPolicy.normalize("hello world", "unknown"))
    }

    @Test fun surroundingWhitespaceIsTrimmedAndEngineMatchingIsCaseInsensitive() {
        assertEquals(
            "https://www.bing.com/search?q=two+words",
            SearchUrlPolicy.normalize("  two words  ", "bInG")
        )
    }

    @Test fun hostnameMatchingDoesNotDependOnLetterCase() {
        assertEquals("https://Example.COM/path", SearchUrlPolicy.normalize("Example.COM/path", "Google"))
    }
}
