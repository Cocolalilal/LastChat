package me.rerere.lastchat.ios

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.flow.MutableStateFlow
import platform.Foundation.NSBundle
import platform.Foundation.NSNotification
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSValue
import platform.Foundation.NSURL
import platform.UIKit.CGRectValue
import platform.UIKit.UIApplication
import platform.UIKit.UIDevice
import platform.UIKit.UIKeyboardFrameEndUserInfoKey
import platform.UIKit.UIKeyboardWillChangeFrameNotification
import platform.UIKit.UIKeyboardWillHideNotification
import platform.UIKit.UIScreen

internal val IosKeyboardOverlapPoints = MutableStateFlow(0f)

private var keyboardObserverInstalled = false
private val keyboardObserverTokens = mutableListOf<Any>()

@OptIn(ExperimentalForeignApi::class)
internal fun installIosKeyboardOverlapObserver() {
    if (keyboardObserverInstalled) return
    keyboardObserverInstalled = true
    val center = NSNotificationCenter.defaultCenter
    val queue = NSOperationQueue.mainQueue
    keyboardObserverTokens += center.addObserverForName(
        UIKeyboardWillChangeFrameNotification,
        null,
        queue,
    ) { notification ->
        IosKeyboardOverlapPoints.value = keyboardOverlapPoints(notification)
    } ?: Unit
    keyboardObserverTokens += center.addObserverForName(
        UIKeyboardWillHideNotification,
        null,
        queue,
    ) {
        IosKeyboardOverlapPoints.value = 0f
    } ?: Unit
}

internal actual fun hideIosKeyboardOverlap() {
    IosKeyboardOverlapPoints.value = 0f
}

@OptIn(ExperimentalForeignApi::class)
private fun keyboardOverlapPoints(notification: NSNotification?): Float {
    val value = notification?.userInfo?.get(UIKeyboardFrameEndUserInfoKey) as? NSValue ?: return 0f
    val keyboardTop = value.CGRectValue.useContents { origin.y }
    val screenHeight = UIScreen.mainScreen.bounds.useContents { size.height }
    return (screenHeight - keyboardTop).toFloat().coerceAtLeast(0f)
}

@Composable
internal actual fun rememberIosKeyboardOverlap(): androidx.compose.ui.unit.Dp {
    val points by IosKeyboardOverlapPoints.collectAsState()
    return points.dp
}

internal actual fun currentIosAppVersion(): String {
    val raw = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString")
    val version = when (raw) {
        is String -> raw
        null -> null
        else -> raw.toString()
    }
    return resolveIosAppVersion(version)
}

@OptIn(ExperimentalNativeApi::class)
internal actual fun currentIosPlatformInfo(): IosPlatformInfo = IosPlatformInfo(
    systemVersion = UIDevice.currentDevice.systemVersion,
    device = UIDevice.currentDevice.model,
    architecture = Platform.cpuArchitecture.name,
)

internal actual fun openIosExternalUrl(url: String) {
    NSURL.URLWithString(url)?.let { UIApplication.sharedApplication.openURL(it) }
}
