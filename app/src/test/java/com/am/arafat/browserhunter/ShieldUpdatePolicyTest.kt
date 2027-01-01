package com.am.arafat.browserhunter

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShieldUpdatePolicyTest {
    @Test fun offlineLaunchNeverStartsAnUpdate() {
        assertFalse(ShieldUpdatePolicy.shouldCheck(lastSuccessfulDay = 10L, today = 11L, connected = false))
    }

    @Test fun successfulCheckIsNotRepeatedOnTheSameDay() {
        assertFalse(ShieldUpdatePolicy.shouldCheck(lastSuccessfulDay = 11L, today = 11L, connected = true))
    }

    @Test fun nextLocalDayBecomesEligibleForOneCheck() {
        assertTrue(ShieldUpdatePolicy.shouldCheck(lastSuccessfulDay = 11L, today = 12L, connected = true))
    }

    @Test fun failedCheckCanRetryBecauseOnlySuccessfulDayIsPersisted() {
        val lastSuccessfulDay = 11L
        val attemptedDay = 12L
        // A failed network/feed check must not advance lastSuccessfulDay.
        assertTrue(ShieldUpdatePolicy.shouldCheck(lastSuccessfulDay, attemptedDay, connected = true))
        assertTrue(ShieldUpdatePolicy.shouldCheck(lastSuccessfulDay, attemptedDay, connected = true))
    }
}
