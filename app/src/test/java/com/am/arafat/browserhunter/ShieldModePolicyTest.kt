package com.am.arafat.browserhunter

import org.junit.Assert.assertEquals
import org.junit.Test

class ShieldModePolicyTest {
    @Test fun disabledShieldAlwaysResolvesToOff() {
        assertEquals("off", ShieldModePolicy.resolve(false, true, "strict", true))
    }

    @Test fun manualModeIsPreservedWhenAutoModeIsDisabled() {
        assertEquals("strict", ShieldModePolicy.resolve(true, false, "strict", false))
        assertEquals("normal", ShieldModePolicy.resolve(true, false, "normal", true))
    }

    @Test fun autoModeUsesExistingMeteredNetworkPolicy() {
        assertEquals("strict", ShieldModePolicy.resolve(true, true, "off", true))
        assertEquals("normal", ShieldModePolicy.resolve(true, true, "strict", false))
    }

    @Test fun invalidManualModeFallsBackToNormal() {
        assertEquals("normal", ShieldModePolicy.resolve(true, false, "invalid", false))
    }
    @Test fun compatibilityExceptionSnapshotIsExactOriginAndClearsOnNavigation() {
        val exceptions = setOf("https://example.com")
        assertEquals("https://example.com",
            CompatibilityExceptionPolicy.activeOrigin("https://example.com", exceptions))
        assertEquals(null,
            CompatibilityExceptionPolicy.activeOrigin("https://sub.example.com", exceptions))
        assertEquals(null,
            CompatibilityExceptionPolicy.activeOrigin("http://example.com", exceptions))
        assertEquals(null,
            CompatibilityExceptionPolicy.activeOrigin(null, exceptions))
    }
}
