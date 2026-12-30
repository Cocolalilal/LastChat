package com.ramagro.ai

/** Permissions are reviewed once in embedded host setup and managed by Android.
 * Standalone Farm Tools can still request an untouched optional permission on explicit tap. */
internal enum class FarmPermissionAction { USE_GRANTED, REQUEST_RUNTIME, OPEN_SETTINGS }

internal fun farmPermissionAction(
    androidGranted: Boolean,
    embeddedHost: Boolean,
    attemptedThisVisit: Boolean = false,
): FarmPermissionAction = when {
    androidGranted -> FarmPermissionAction.USE_GRANTED
    embeddedHost || attemptedThisVisit -> FarmPermissionAction.OPEN_SETTINGS
    else -> FarmPermissionAction.REQUEST_RUNTIME
}
