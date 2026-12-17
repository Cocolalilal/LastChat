package me.rerere.lastchat.ios

internal const val IOS_APP_VERSION_FALLBACK = "1.4.9"

/** About, update checks, and the user agent share one version string. */
internal fun resolveIosAppVersion(bundleShortVersion: String?): String {
    val version = bundleShortVersion?.trim().orEmpty()
    if (version.isEmpty() || version.startsWith("\$(")) return IOS_APP_VERSION_FALLBACK
    return version
}

internal expect fun currentIosAppVersion(): String

internal data class IosPlatformInfo(
    val systemVersion: String,
    val device: String,
    val architecture: String,
)

internal expect fun currentIosPlatformInfo(): IosPlatformInfo

@androidx.compose.runtime.Composable
internal expect fun rememberIosKeyboardOverlap(): androidx.compose.ui.unit.Dp

internal expect fun hideIosKeyboardOverlap()

internal expect fun openIosExternalUrl(url: String)
