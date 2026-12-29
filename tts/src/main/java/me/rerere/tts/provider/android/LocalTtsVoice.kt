package me.rerere.tts.provider.android

data class LocalTtsVoice(
    val name: String,
    val localeTag: String,
    val quality: Int,
    val latency: Int,
    val requiresNetwork: Boolean,
    val installed: Boolean = true,
)
