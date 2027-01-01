package com.am.arafat.browserhunter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShieldDatabaseBudgetTest {
    @Test fun allowsAnAggregatePayloadExactlyAtSixMebibytes() {
        val first = "a".repeat(3 * 1024 * 1024)
        val second = "b".repeat(3 * 1024 * 1024)
        assertEquals(6L * 1024L * 1024L, ShieldDatabaseBudget.totalUtf8Bytes(listOf(first, second)))
        assertTrue(ShieldDatabaseBudget.withinLimit(listOf(first, second)))
    }

    @Test fun rejectsAggregatePayloadAboveSixMebibytesEvenWhenEachFileIsSmaller() {
        val each = "x".repeat(2 * 1024 * 1024 + 1)
        assertFalse(ShieldDatabaseBudget.withinLimit(listOf(each, each, each)))
        assertTrue(ShieldDatabaseBudget.totalUtf8Bytes(listOf(each, each, each)) > ShieldDatabaseBudget.MAX_DATABASE_BYTES)
    }

    @Test fun countsUtf8BytesRatherThanUnicodeCharacters() {
        val bengali = "আ".repeat(1024)
        assertEquals(3072L, ShieldDatabaseBudget.totalUtf8Bytes(listOf(bengali)))
    }

    @Test fun emptyDatabaseIsWithinBudget() {
        assertEquals(0L, ShieldDatabaseBudget.totalUtf8Bytes(emptyList()))
        assertTrue(ShieldDatabaseBudget.withinLimit(emptyList()))
    }
}
