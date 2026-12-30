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
): DeviceSetupPermission? = DeviceSetupPermission.entries.firstOrNull { step ->
    step !in reviewed && when (step) {
        DeviceSetupPermission.NOTIFICATIONS -> !notificationsEnabled
        // WAITING is an Android grant, not a connected controller; the card still says waiting.
        DeviceSetupPermission.PHONE_CONTROL -> phoneStatus == PhonePermissionStatus.OFF
        DeviceSetupPermission.CAMERA -> !cameraGranted
        DeviceSetupPermission.LOCATION -> !locationGranted
        DeviceSetupPermission.NOTIFICATION_ACCESS -> !notificationAccessGranted
    }
}

/** After an explicit request, offer Settings instead of repeating a possibly denied prompt. */
internal fun shouldRequestDevicePermission(
    runtimeSupported: Boolean,
    granted: Boolean,
    attemptedThisReview: Boolean,
): Boolean = runtimeSupported && !granted && !attemptedThisReview
