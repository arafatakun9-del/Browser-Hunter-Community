package com.am.arafat.browserhunter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BrowserTabSessionStoreTest {
    @Test fun missingOrCorruptSessionStartsWithOneHomepageTab() {
        assertEquals(listOf(""), BrowserTabSessionStore.restore(null, 0).urls)
        assertEquals(listOf(""), BrowserTabSessionStore.restore("not-json", 0).urls)
    }

    @Test fun restoresHttpAndHttpsTabsAndActiveIndex() {
        val raw = """["https://example.com","http://example.org",""]"""
        val restored = BrowserTabSessionStore.restore(raw, 1)
        assertEquals(listOf("https://example.com", "http://example.org", ""), restored.urls)
        assertEquals(1, restored.activeIndex)
    }

    @Test fun clampsSessionToFourTabsAndKeepsActiveIndexValid() {
        val raw = """["https://one.test","https://two.test","https://three.test","https://four.test","https://five.test"]"""
        val restored = BrowserTabSessionStore.restore(raw, 99)
        assertEquals(4, restored.urls.size)
        assertEquals(3, restored.activeIndex)
    }

    @Test fun refusesCustomSchemesAndUntrustedLocalFiles() {
        val raw = """["javascript:alert(1)","file:///data/user/0/app/private.mhtml","https://safe.example"]"""
        val restored = BrowserTabSessionStore.restore(raw, 2)
        assertEquals(listOf("", "", "https://safe.example"), restored.urls)
        assertEquals(2, restored.activeIndex)
    }

    @Test fun encodingDoesNotPersistUnsafeDestinations() {
        val session = BrowserTabSessionStore.sanitize(
            listOf("https://safe.example", "intent://open", "file:///private/page.mhtml"),
            2
        )
        val encoded = BrowserTabSessionStore.encode(session)
        val restored = BrowserTabSessionStore.restore(encoded, session.activeIndex)
        assertEquals(listOf("https://safe.example", "", ""), restored.urls)
        assertTrue(restored.activeIndex in restored.urls.indices)
    }

    @Test fun malformedAndWhitespaceTabEntriesAreSanitizedWithoutChangingOtherTabs() {
        val restored = BrowserTabSessionStore.sanitize(
            listOf(" https://valid.example/path ", "https://", "   ", "javascript:alert(1)"),
            0
        )
        assertEquals(
            listOf("https://valid.example/path", "", "", ""),
            restored.urls
        )
        assertEquals(0, restored.activeIndex)
    }

    @Test fun activeIndexIsClampedForNegativeValues() {
        val restored = BrowserTabSessionStore.sanitize(
            listOf("https://one.example", "https://two.example"),
            -5
        )
        assertEquals(0, restored.activeIndex)
    }
}
