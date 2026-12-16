package me.rerere.lastchat.ios

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import me.rerere.common.platform.ios.iosNsLog
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.writeToFile

internal actual fun logStartupFailure(failure: Throwable) {
    val text = failure.stackTraceToString()
    iosNsLog("LASTCHAT_STARTUP_FAILURE $text")
    writeDiagnosticFile("screenshot-crash", text)
}

@OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
internal fun writeDiagnosticFile(name: String, text: String) {
    val root = NSSearchPathForDirectoriesInDomains(
        directory = NSApplicationSupportDirectory,
        domainMask = NSUserDomainMask,
        expandTilde = true,
    ).firstOrNull() as? String ?: return
    val dir = "$root/LastChat"
    NSFileManager.defaultManager.createDirectoryAtPath(
        path = dir,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    val payload = text.take(6000)
    val bytes = payload.encodeToByteArray()
    if (bytes.isEmpty()) return
    val data = bytes.usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
    }
    data.writeToFile("$dir/$name", atomically = true)
}

@OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
internal actual fun markScreenshotReady(screen: String) {
    val name = screen.ifBlank { "chat" }
    iosNsLog("LASTCHAT_SCREEN_READY $name")
    val root = NSSearchPathForDirectoriesInDomains(
        directory = NSApplicationSupportDirectory,
        domainMask = NSUserDomainMask,
        expandTilde = true,
    ).firstOrNull() as? String ?: return
    val dir = "$root/LastChat"
    NSFileManager.defaultManager.createDirectoryAtPath(
        path = dir,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    val file = "$dir/screenshot-ready"
    val bytes = "$name\n".encodeToByteArray()
    val data = bytes.usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
    }
    val wrote = data.writeToFile(file, atomically = true)
    iosNsLog("LASTCHAT_SCREEN_READY_FILE wrote=$wrote path=$file")
}
