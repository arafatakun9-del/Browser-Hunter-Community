package com.am.arafat.browserhunter

import org.junit.Assert.assertEquals
import org.junit.Test

class SavedItemsPolicyTest {
    @Test
    fun blankQueryReturnsAllEntriesInOriginalOrder() {
        val entries = listOf("https://one.example", "https://two.example")
        assertEquals(entries, SavedItemsPolicy.filter(entries, "  "))
    }

    @Test
    fun queryIsTrimmedAndCaseInsensitive() {
        val entries = listOf(
            "https://example.com/News",
            "https://other.example/",
            "https://EXAMPLE.com/help"
        )
        assertEquals(
            listOf("https://example.com/News", "https://EXAMPLE.com/help"),
            SavedItemsPolicy.filter(entries, "  ExAmPlE.CoM ")
        )
    }

    @Test
    fun unmatchedQueryReturnsEmptyList() {
        assertEquals(emptyList<String>(), SavedItemsPolicy.filter(
            listOf("https://example.com"), "missing"
        ))
    }

    @Test
    fun filteringPreservesOriginalOrderAndDoesNotSilentlyDeduplicateEntries() {
        val entries = listOf(
            "https://example.com/page",
            "https://other.example/",
            "https://example.com/page"
        )
        assertEquals(
            listOf("https://example.com/page", "https://example.com/page"),
            SavedItemsPolicy.filter(entries, "example.com")
        )
    }
}
