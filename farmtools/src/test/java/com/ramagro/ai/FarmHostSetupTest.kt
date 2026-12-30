package com.ramagro.ai

import org.junit.Assert.*
import org.junit.Test

class FarmHostSetupTest {
    @Test fun embeddedHostNeverRepeatsFarmOnboarding() {
        assertFalse(FarmHostSetup.shouldShowFarmOnboarding(true, false))
        assertFalse(FarmHostSetup.shouldShowFarmOnboarding(true, true))
        assertTrue(FarmHostSetup.shouldShowFarmOnboarding(false, false))
        assertFalse(FarmHostSetup.shouldShowFarmOnboarding(false, true))
    }
    @Test fun hostLanguageOnlySeedsNewEmbeddedFarmProfiles() {
        assertEquals("en", FarmHostSetup.initialFarmLanguage(true, false, "en", "hi"))
        assertEquals("hi", FarmHostSetup.initialFarmLanguage(true, true, "en", "hi"))
        assertEquals("hi", FarmHostSetup.initialFarmLanguage(true, false, "invalid", "hi"))
        assertEquals("hi", FarmHostSetup.initialFarmLanguage(false, false, "en", "hi"))
        assertNull(FarmHostSetup.validLanguage("invalid"))
    }
}
