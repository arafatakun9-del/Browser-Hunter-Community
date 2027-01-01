package com.am.arafat.browserhunter

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TabNavigationStoreTest {
    @Test fun keepsIndependentHistoryForEachTab() {
        var state = TabNavigationStore.restore(null, listOf("https://a.test", "https://x.test"))
        state = TabNavigationStore.record(state, 0, "https://b.test", false)
        state = TabNavigationStore.record(state, 1, "https://y.test", false)
        assertEquals("tab 0 entries", listOf("https://a.test", "https://b.test"), state.entries[0])
        assertEquals("tab 1 entries", listOf("https://x.test", "https://y.test"), state.entries[1])
        assertEquals("tab 0 index", 1, state.indices[0])
        assertEquals("tab 1 index", 1, state.indices[1])
        assertEquals("tab 0 Back", "https://a.test", TabNavigationStore.move(state, 0, -1))
        assertEquals("tab 1 Back", "https://x.test", TabNavigationStore.move(state, 1, -1))
        assertNull("tab 0 has no Forward entry at its latest page", TabNavigationStore.move(state, 0, 1))
        assertNull("tab 1 has no Forward entry at its latest page", TabNavigationStore.move(state, 1, 1))

        // Move each tab back independently, then verify Forward uses that tab's own history.
        val tab0AfterBack = TabNavigationStore.record(state, 0, "https://a.test", true)
        val tab1AfterBack = TabNavigationStore.record(state, 1, "https://x.test", true)
        assertEquals("tab 0 Forward after Back", "https://b.test", TabNavigationStore.move(tab0AfterBack, 0, 1))
        assertEquals("tab 1 Forward after Back", "https://y.test", TabNavigationStore.move(tab1AfterBack, 1, 1))
    }

    @Test fun newNavigationTruncatesForwardEntries() {
        var state = TabNavigationStore.restore(null, listOf("https://a.test"))
        state = TabNavigationStore.record(state, 0, "https://b.test", false)
        state = TabNavigationStore.record(state, 0, "https://c.test", false)
        state = TabNavigationStore.record(state, 0, "https://b.test", true)
        state = TabNavigationStore.record(state, 0, "https://d.test", false)
        assertNull(TabNavigationStore.move(state, 0, 1))
        assertEquals("https://b.test", TabNavigationStore.move(state, 0, -1))
    }

    @Test fun persistsAndRestoresBoundedHistory() {
        var state = TabNavigationStore.restore(null, listOf("https://one.test"))
        for (i in 2..40) state = TabNavigationStore.record(state, 0, "https://$i.test", false)
        val restored = TabNavigationStore.restore(TabNavigationStore.encode(state), listOf("https://40.test"))
        assertEquals(TabNavigationStore.MAX_ENTRIES_PER_TAB, restored.entries[0].size)
        assertEquals("https://40.test", restored.entries[0].last())
        assertNull(TabNavigationStore.move(restored, 0, 1))
    }

    @Test fun rejectsUnsafeSchemesAndMalformedHistory() {
        val raw = """{"tabs":[{"urls":["javascript:alert(1)","file:///private","https://safe.test"],"index":2}]}"""
        val restored = TabNavigationStore.restore(raw, listOf("https://safe.test"))
        assertEquals(listOf("https://safe.test"), restored.entries[0])
        assertNull(TabNavigationStore.move(restored, 0, 1))
    }

    @Test fun enforcesFourTabsAndGlobalEntryBudget() {
        var state = TabNavigationStore.restore(null, (1..6).map { "https://tab$it.test" })
        assertEquals(4, state.entries.size)
        for (tab in 0..3) for (i in 1..30) {
            state = TabNavigationStore.record(state, tab, "https://t$tab-$i.test", false)
        }
        assertTrue(state.entries.sumOf { it.size } <= TabNavigationStore.MAX_TOTAL_ENTRIES)
    }

    @Test fun resetAndCloseTabKeepRemainingTabHistory() {
        var state = TabNavigationStore.restore(null, listOf("https://a.test", "https://b.test"))
        state = TabNavigationStore.record(state, 1, "https://c.test", false)
        state = TabNavigationStore.resetTab(state, 0)
        state = TabNavigationStore.removeTab(state, 0)
        assertEquals(listOf("https://b.test", "https://c.test"), state.entries.single())
        assertEquals("https://b.test", TabNavigationStore.move(state, 0, -1))
    }

    @Test fun appendedTabReceivesItsOwnHistorySlotBeforeFirstNavigation() {
        var state = TabNavigationStore.restore(null, listOf("https://existing.test"))
        state = TabNavigationStore.ensureTabCount(state, 2)
        state = TabNavigationStore.record(state, 1, "https://recently-closed.test", false)

        assertEquals(2, state.entries.size)
        assertEquals(listOf("https://existing.test"), state.entries[0])
        assertEquals(listOf("https://recently-closed.test"), state.entries[1])
        assertEquals(0, state.indices[1])
        assertNull("A new tab has no previous page", TabNavigationStore.move(state, 1, -1))
        assertNull("A new tab has no forward page", TabNavigationStore.move(state, 1, 1))

        val restored = TabNavigationStore.restore(
            TabNavigationStore.encode(state),
            listOf("https://existing.test", "https://recently-closed.test")
        )
        assertEquals(state.entries, restored.entries)
        assertEquals(state.indices, restored.indices)
    }
}
