package com.am.arafat.browserhunter

import org.junit.Assert.assertEquals
import org.junit.Test

class SafeBrowsingResponsePolicyTest {
    @Test fun prefersBackToSafetyWhenBothResponsesAreSupported() {
        assertEquals(
            listOf(
                SafeBrowsingResponsePolicy.Action.BACK_TO_SAFETY,
                SafeBrowsingResponsePolicy.Action.SHOW_INTERSTITIAL
            ),
            SafeBrowsingResponsePolicy.responseOrder(true, true)
        )
    }

    @Test fun usesInterstitialFirstWhenOnlyItIsReportedSupported() {
        assertEquals(
            listOf(
                SafeBrowsingResponsePolicy.Action.SHOW_INTERSTITIAL,
                SafeBrowsingResponsePolicy.Action.BACK_TO_SAFETY
            ),
            SafeBrowsingResponsePolicy.responseOrder(false, true)
        )
    }

    @Test fun keepsBackToSafetyFirstWhenOnlyItIsSupported() {
        assertEquals(
            listOf(
                SafeBrowsingResponsePolicy.Action.BACK_TO_SAFETY,
                SafeBrowsingResponsePolicy.Action.SHOW_INTERSTITIAL
            ),
            SafeBrowsingResponsePolicy.responseOrder(true, false)
        )
    }

    @Test fun stillProvidesFallbackOrderWhenProviderReportsNeitherFeature() {
        assertEquals(
            listOf(
                SafeBrowsingResponsePolicy.Action.BACK_TO_SAFETY,
                SafeBrowsingResponsePolicy.Action.SHOW_INTERSTITIAL
            ),
            SafeBrowsingResponsePolicy.responseOrder(false, false)
        )
    }
}
