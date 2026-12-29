package me.rerere.rikkahub.ui.pages.onboarding

import me.rerere.rikkahub.phoneuse.PhonePermissionStatus
import org.junit.Assert.*
import org.junit.Test

class DevicePermissionSetupStateTest {
    @Test fun `reviews ungranted optional permissions in a deterministic order`() {
        assertEquals(DeviceSetupPermission.NOTIFICATIONS,
            nextDeviceSetupPermission(false, false, PhonePermissionStatus.OFF))
        assertEquals(DeviceSetupPermission.MICROPHONE,
            nextDeviceSetupPermission(true, false, PhonePermissionStatus.OFF))
        assertEquals(DeviceSetupPermission.PHONE_CONTROL,
            nextDeviceSetupPermission(true, true, PhonePermissionStatus.OFF))
    }

    @Test fun `skip or denial advances review without manufacturing a grant`() {
        val reviewed = setOf(DeviceSetupPermission.NOTIFICATIONS)
        assertEquals(DeviceSetupPermission.MICROPHONE,
            nextDeviceSetupPermission(false, false, PhonePermissionStatus.OFF, reviewed))
        // Starting a new review still shows the denied notification permission.
        assertEquals(DeviceSetupPermission.NOTIFICATIONS,
            nextDeviceSetupPermission(false, false, PhonePermissionStatus.OFF))
    }

    @Test fun `declining all three leaves review complete but all remain optional and off`() {
        assertNull(nextDeviceSetupPermission(false, false, PhonePermissionStatus.OFF,
            DeviceSetupPermission.entries.toSet()))
        assertNotNull(nextDeviceSetupPermission(false, false, PhonePermissionStatus.OFF))
    }

    @Test fun `service waiting for connection is not asked to grant again`() {
        assertNull(nextDeviceSetupPermission(true, true, PhonePermissionStatus.WAITING))
        assertNull(nextDeviceSetupPermission(true, true, PhonePermissionStatus.CONNECTED))
    }

    @Test fun `unsupported accessibility is never requested`() {
        assertNull(nextDeviceSetupPermission(true, true, PhonePermissionStatus.UNSUPPORTED))
    }

    @Test fun `runtime dialog only on a supported ungranted untouched permission`() {
        assertTrue(shouldRequestDevicePermission(true, false, false))
        assertFalse(shouldRequestDevicePermission(false, false, false))
        assertFalse(shouldRequestDevicePermission(true, true, false))
        assertFalse(shouldRequestDevicePermission(true, false, true))
    }

    @Test fun `refresh after returning from Android settings uses actual new state`() {
        assertEquals(DeviceSetupPermission.PHONE_CONTROL,
            nextDeviceSetupPermission(true, true, PhonePermissionStatus.OFF))
        assertNull(nextDeviceSetupPermission(true, true, PhonePermissionStatus.CONNECTED))
        assertEquals(DeviceSetupPermission.MICROPHONE,
            nextDeviceSetupPermission(true, false, PhonePermissionStatus.CONNECTED))
    }
}
