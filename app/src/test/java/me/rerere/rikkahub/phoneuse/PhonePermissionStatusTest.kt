package me.rerere.rikkahub.phoneuse

import org.junit.Assert.*
import org.junit.Test

class PhonePermissionStatusTest {
    @Test fun unsupportedDeviceNeverPromptsToEnableAMissingService() {
        for (connected in listOf(false, true)) for (listed in listOf(false, true))
            assertEquals(PhonePermissionStatus.UNSUPPORTED, PhonePermissionStatus.resolve(false, connected, listed))
    }
    @Test fun ungrantedCanBeSeenAndSystemGrantIsNotAConnectedSession() {
        assertEquals(PhonePermissionStatus.OFF, PhonePermissionStatus.resolve(true, false, false))
        assertEquals(PhonePermissionStatus.WAITING, PhonePermissionStatus.resolve(true, false, true))
    }
    @Test fun connectedServiceDoesNotRequireAnotherGrant() {
        for (listed in listOf(false, true))
            assertEquals(PhonePermissionStatus.CONNECTED, PhonePermissionStatus.resolve(true, true, listed))
    }
}
