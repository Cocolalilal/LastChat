package me.rerere.common.platform

interface PlatformMediaEncoder {
    /** Combined encoded-media budget for one JSON request, not a local attachment or token quota. */
    fun maxInlineRequestChars(): Long = 16L * 1024 * 1024

    fun encodeImage(url: String, withPrefix: Boolean = true): Result<String>

    fun encodeVideo(url: String, withPrefix: Boolean = true): Result<String>

    fun encodeAudio(url: String, withPrefix: Boolean = true): Result<String>
}
