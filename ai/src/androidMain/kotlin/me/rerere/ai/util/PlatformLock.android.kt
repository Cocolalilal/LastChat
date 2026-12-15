package me.rerere.ai.util

internal actual class PlatformLock actual constructor() {
    actual fun <T> withLock(action: () -> T): T = kotlin.synchronized(this, action)
}
