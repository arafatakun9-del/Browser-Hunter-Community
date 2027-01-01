package com.am.arafat.browserhunter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundUpdateSchedulerTest {
    @Test fun backgroundUpdatesAreOptInByDefault() {
        assertFalse(BackgroundUpdateScheduler.isEnabledByDefault())
    }

    @Test fun periodicFeedRefreshUsesDailyCadenceAndBoundedBackoff() {
        assertEquals(24L, BackgroundUpdateScheduler.INTERVAL_HOURS)
        assertEquals(30L, BackgroundUpdateScheduler.INITIAL_BACKOFF_MINUTES)
    }

    @Test fun scheduledWorkRequestCarriesItsStableTagAndIdentity() {
        val request = BackgroundUpdateScheduler.buildRequest()
        assertTrue(request.tags.contains(BackgroundUpdateScheduler.WORK_TAG))
        // WorkRequest.Builder automatically tags the request with its worker class name.
        assertTrue(request.tags.contains(ShieldFeedUpdateWorker::class.java.name))
        assertFalse(BackgroundUpdateScheduler.UNIQUE_WORK_NAME.isBlank())
    }
}
