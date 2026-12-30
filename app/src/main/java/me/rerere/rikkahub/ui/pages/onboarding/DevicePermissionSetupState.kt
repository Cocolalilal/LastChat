package me.rerere.rikkahub.ui.pages.onboarding

import me.rerere.rikkahub.phoneuse.PhonePermissionStatus

/** Review, not a grant. Declining a step never prevents ordinary chat or later manual setup. */
internal enum class DeviceSetupPermission {
    NOTIFICATIONS, PHONE_CONTROL, CAMERA, LOCATION, NOTIFICATION_ACCESS,
}

internal fun nextDeviceSetupPermission(
    notificationsEnabled: Boolean,
    phoneStatus: PhonePermissionStatus,
    reviewed: Set<DeviceSetupPermission> = emptySet(),
    cameraGranted: Boolean = true,
    locationGranted: Boolean = true,
    notificationAccessGranted: Boolean = true,
    includeAdvanced: Boolean = true,
): DeviceSetupPermission? = DeviceSetupPermission.entries.firstOrNull { step ->
    step !in reviewed && (includeAdvanced || step !in setOf(DeviceSetupPermission.PHONE_CONTROL,
        DeviceSetupPermission.NOTIFICATION_ACCESS)) && when (step) {
        DeviceSetupPermission.NOTIFICATIONS -> !notificationsEnabled
        // WAITING is an Android grant, not a connected controller; the card still says waiting.
        DeviceSetupPermission.PHONE_CONTROL -> phoneStatus == PhonePermissionStatus.OFF
        DeviceSetupPermission.CAMERA -> !cameraGranted
        DeviceSetupPermission.LOCATION -> !locationGranted
        DeviceSetupPermission.NOTIFICATION_ACCESS -> !notificationAccessGranted
    }
}

/** The main page shows all supported options, never an implicit permission grant. */
internal fun firstLaunchPermissionOptions(phoneSupported: Boolean, notificationReaderSupported: Boolean): Set<DeviceSetupPermission> =
    DeviceSetupPermission.entries.filter { step ->
        when (step) {
            DeviceSetupPermission.PHONE_CONTROL -> phoneSupported
            DeviceSetupPermission.NOTIFICATION_ACCESS -> notificationReaderSupported
            else -> true
        }
    }.toSet()

/** After an explicit request, offer Settings instead of repeating a possibly denied prompt. */
internal fun shouldRequestDevicePermission(
    runtimeSupported: Boolean,
    granted: Boolean,
    attemptedThisReview: Boolean,
): Boolean = runtimeSupported && !granted && !attemptedThisReview
