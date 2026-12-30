package me.rerere.locallm

import android.content.Context

/** Legacy embedding API, permanently disabled in the NVIDIA-only edition. */
class LiteRtEmbedder(@Suppress("unused") private val context: Context) {
    fun isSupported(model: LocalModelMetadata): Boolean = false
    suspend fun embed(model: InstalledLocalModel, texts: List<String>): List<List<Float>> =
        throw UnsupportedOperationException(LOCAL_MODEL_DISABLED)
    fun currentModelKey(): String? = null
    suspend fun unload() = Unit
}
