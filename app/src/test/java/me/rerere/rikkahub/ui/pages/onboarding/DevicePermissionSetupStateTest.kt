package me.rerere.rikkahub.ui.pages.onboarding

import me.rerere.rikkahub.phoneuse.PhonePermissionStatus
import org.junit.Assert.*
import org.junit.Test

class DevicePermissionSetupStateTest {
    @Test fun `reviews ungranted optional permissions in a deterministic order`() {
        assertEquals(DeviceSetupPermission.NOTIFICATIONS,
            nextDeviceSetupPermission(false, PhonePermissionStatus.OFF))
        assertEquals(DeviceSetupPermission.PHONE_CONTROL,
            nextDeviceSetupPermission(true, PhonePermissionStatus.OFF))
    }

    @Test fun `skip or denial advances review without manufacturing a grant`() {
        val reviewed = setOf(DeviceSetupPermission.NOTIFICATIONS)
        assertEquals(DeviceSetupPermission.PHONE_CONTROL,
            nextDeviceSetupPermission(false, PhonePermissionStatus.OFF, reviewed))
        // Starting a new review still shows the denied notification permission.
        assertEquals(DeviceSetupPermission.NOTIFICATIONS,
            nextDeviceSetupPermission(false, PhonePermissionStatus.OFF))
    }

    @Test fun `declining all permissions leaves review complete but all remain optional and off`() {
        assertNull(nextDeviceSetupPermission(false, PhonePermissionStatus.OFF,
            DeviceSetupPermission.entries.toSet()))
        assertNotNull(nextDeviceSetupPermission(false, PhonePermissionStatus.OFF))
    }

    @Test fun `service waiting for connection is not asked to grant again`() {
        assertNull(nextDeviceSetupPermission(true, PhonePermissionStatus.WAITING))
        assertNull(nextDeviceSetupPermission(true, PhonePermissionStatus.CONNECTED))
    }

    @Test fun `unsupported accessibility is never requested`() {
        assertNull(nextDeviceSetupPermission(true, PhonePermissionStatus.UNSUPPORTED))
    }

    @Test fun `runtime dialog only on a supported ungranted untouched permission`() {
        assertTrue(shouldRequestDevicePermission(true, false, false))
        assertFalse(shouldRequestDevicePermission(false, false, false))
        assertFalse(shouldRequestDevicePermission(true, true, false))
        assertFalse(shouldRequestDevicePermission(true, false, true))
    }

    @Test fun `refresh after returning from Android settings uses actual new state`() {
        assertEquals(DeviceSetupPermission.PHONE_CONTROL,
            nextDeviceSetupPermission(true, PhonePermissionStatus.OFF))
        assertNull(nextDeviceSetupPermission(true, PhonePermissionStatus.CONNECTED))
        assertEquals(DeviceSetupPermission.CAMERA,
            nextDeviceSetupPermission(true, PhonePermissionStatus.CONNECTED, cameraGranted = false))
    }

    @Test fun `camera location and notification reading are separately reviewed`() {
        assertEquals(DeviceSetupPermission.CAMERA,
            nextDeviceSetupPermission(true, PhonePermissionStatus.CONNECTED,
                cameraGranted = false, locationGranted = false, notificationAccessGranted = false))
        assertEquals(DeviceSetupPermission.LOCATION,
            nextDeviceSetupPermission(true, PhonePermissionStatus.CONNECTED,
                reviewed = setOf(DeviceSetupPermission.CAMERA),
                cameraGranted = false, locationGranted = false, notificationAccessGranted = false))
        assertEquals(DeviceSetupPermission.NOTIFICATION_ACCESS,
            nextDeviceSetupPermission(true, PhonePermissionStatus.CONNECTED,
                cameraGranted = true, locationGranted = true, notificationAccessGranted = false))
    }

    @Test fun `all optional permissions may be skipped and still remain off`() {
        val all = DeviceSetupPermission.entries.toSet()
        assertNull(nextDeviceSetupPermission(false, PhonePermissionStatus.OFF,
            all, cameraGranted = false, locationGranted = false, notificationAccessGranted = false))
        assertEquals(DeviceSetupPermission.NOTIFICATIONS,
            nextDeviceSetupPermission(false, PhonePermissionStatus.OFF,
                cameraGranted = false, locationGranted = false, notificationAccessGranted = false))
    }
    @Test fun optionalBasicOnlyGuidedReviewExcludesAdvancedAccess() {
        assertEquals(DeviceSetupPermission.CAMERA,
            nextDeviceSetupPermission(true, PhonePermissionStatus.OFF, cameraGranted = false,
                locationGranted = false, notificationAccessGranted = false, includeAdvanced = false))
        assertEquals(DeviceSetupPermission.LOCATION,
            nextDeviceSetupPermission(true, PhonePermissionStatus.OFF, cameraGranted = true,
                locationGranted = false, notificationAccessGranted = false, includeAdvanced = false))
        assertNull(nextDeviceSetupPermission(true, PhonePermissionStatus.OFF, cameraGranted = true,
            locationGranted = true, notificationAccessGranted = false, includeAdvanced = false))
    }

    @Test fun basicOnlyReviewSkipsAlreadyGrantedAndSkippedPermissions() {
        assertNull(nextDeviceSetupPermission(false, PhonePermissionStatus.OFF,
            reviewed = setOf(DeviceSetupPermission.NOTIFICATIONS, DeviceSetupPermission.LOCATION),
            cameraGranted = true, locationGranted = false, notificationAccessGranted = false,
            includeAdvanced = false))
        assertEquals(DeviceSetupPermission.PHONE_CONTROL,
            nextDeviceSetupPermission(true, PhonePermissionStatus.OFF, includeAdvanced = true))
    }

    @Test fun singleFirstLaunchPageListsAllSupportedSeparateOptions() {
        assertEquals(DeviceSetupPermission.entries.toSet(), firstLaunchPermissionOptions(true, true))
        assertEquals(setOf(DeviceSetupPermission.NOTIFICATIONS, DeviceSetupPermission.CAMERA, DeviceSetupPermission.LOCATION),
            firstLaunchPermissionOptions(false, false))
        assertTrue(DeviceSetupPermission.PHONE_CONTROL in firstLaunchPermissionOptions(true, false))
        assertFalse(DeviceSetupPermission.NOTIFICATION_ACCESS in firstLaunchPermissionOptions(true, false))
        assertTrue(DeviceSetupPermission.NOTIFICATION_ACCESS in firstLaunchPermissionOptions(false, true))
    }

    @Test fun preGrantedPermissionsNeverTriggerRuntimeRequest() {
        assertFalse(shouldRequestDevicePermission(true, true, false))
        assertFalse(shouldRequestDevicePermission(true, false, true))
        assertTrue(shouldRequestDevicePermission(true, false, false))
    }

}
