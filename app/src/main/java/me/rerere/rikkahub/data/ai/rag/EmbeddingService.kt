package me.rerere.rikkahub.data.ai.rag

import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.ModelType
import me.rerere.rikkahub.data.datastore.DISABLED_MODEL_ID
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.data.datastore.findProvider
import kotlin.uuid.Uuid

data class EmbeddingResult(
    val embeddings: List<List<Float>>,
    val modelId: String
)

sealed interface EmbeddingAvailability {
    data class Available(val modelId: String, val modelName: String) : EmbeddingAvailability
    data class Unavailable(val reason: String) : EmbeddingAvailability
}

class EmbeddingUnavailableException(message: String, cause: Throwable? = null) :
    IllegalStateException(message, cause)

class EmbeddingService(
    private val providerManager: ProviderManager,
    private val settingsStore: SettingsStore
) {
    // Deliberately never send memory or text to a remote embedding provider in Lite.
    fun getAvailability(assistantId: String? = null): EmbeddingAvailability =
        EmbeddingAvailability.Unavailable("Semantic embeddings are unavailable in LastChat Lite. Basic memory remains available.")

    fun getEmbeddingModelId(assistantId: String? = null): String = DISABLED_MODEL_ID.toString()

    suspend fun embed(text: String, assistantId: String? = null): List<Float> =
        throw EmbeddingUnavailableException("Semantic embeddings are unavailable in LastChat Lite.")

    suspend fun embedWithModelId(text: String, assistantId: String? = null): EmbeddingResult =
        embedBatch(listOf(text), assistantId)

    suspend fun embedBatch(texts: List<String>, assistantId: String? = null): EmbeddingResult {
        if (texts.isEmpty()) return EmbeddingResult(emptyList(), getEmbeddingModelId(assistantId))
        throw EmbeddingUnavailableException("Semantic embeddings are unavailable in LastChat Lite.")
    }
}
