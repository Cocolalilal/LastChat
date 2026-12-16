package me.rerere.common.platform.ios

import platform.Foundation.NSLog

/** Unified-log line. `println` never shows up in `log show`, and a raw `%` crashes `NSLog`. */
fun iosNsLog(message: String) {
    NSLog(message.replace("%", "%%"))
}
