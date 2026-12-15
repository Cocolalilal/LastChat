package me.rerere.ai.util

/**
 * Mutual exclusion that exists on both the JVM and Kotlin/Native.
 * `kotlin.synchronized` is not part of the Native standard library.
 */
internal expect class PlatformLock() {
    fun <T> withLock(action: () -> T): T
}
