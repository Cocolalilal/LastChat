package com.ramagro.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class FarmPermissionRoutingTest {
    @Test fun actualAndroidGrantAlwaysTakesDirectPath() {
        for (embedded in listOf(false, true)) {
            for (attempted in listOf(false, true)) {
                assertEquals(FarmPermissionAction.USE_GRANTED, farmPermissionAction(true, embedded, attempted))
            }
        }
    }

    @Test fun missingEmbeddedPermissionOpensSettingsWithoutRuntimeReprompt() {
        assertEquals(FarmPermissionAction.OPEN_SETTINGS, farmPermissionAction(false, true, false))
        assertEquals(FarmPermissionAction.OPEN_SETTINGS, farmPermissionAction(false, true, true))
    }

    @Test fun standaloneExplicitFirstRequestRemainsAvailable() {
        assertEquals(FarmPermissionAction.REQUEST_RUNTIME, farmPermissionAction(false, false, false))
        assertEquals(FarmPermissionAction.OPEN_SETTINGS, farmPermissionAction(false, false, true))
    }
}
