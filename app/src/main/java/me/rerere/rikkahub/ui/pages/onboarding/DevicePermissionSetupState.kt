package me.rerere.rikkahub.ui.pages.onboarding

import me.rerere.rikkahub.phoneuse.PhonePermissionStatus

/** Review, not a grant. Declining a step never prevents ordinary chat or later manual setup. */
internal enum class DeviceSetupPermission {
    NOTIFICATIONS, MICROPHONE, PHONE_CONTROL,
}

internal fun nextDeviceSetupPermission(
    notificationsEnabled: Boolean,
    microphoneGranted: Boolean,
    phoneStatus: PhonePermissionStatus,
    reviewed: Set<DeviceSetupPermission> = emptySet(),
): DeviceSetupPermission? = DeviceSetupPermission.entries.firstOrNull { step ->
    step !in reviewed && when (step) {
        DeviceSetupPermission.NOTIFICATIONS -> !notificationsEnabled
        DeviceSetupPermission.MICROPHONE -> !microphoneGranted
        // WAITING is an Android grant, not a connected controller; the card still says waiting.
        DeviceSetupPermission.PHONE_CONTROL -> phoneStatus == PhonePermissionStatus.OFF
    }
}

/** After an explicit request, offer Settings instead of repeating a possibly denied prompt. */
internal fun shouldRequestDevicePermission(
    runtimeSupported: Boolean,
    granted: Boolean,
    attemptedThisReview: Boolean,
): Boolean = runtimeSupported && !granted && !attemptedThisReview
