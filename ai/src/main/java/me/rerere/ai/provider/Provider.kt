package me.rerere.ai.provider

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.ImageAspectRatio
import me.rerere.ai.ui.ImageGenerationResult
import me.rerere.ai.ui.MessageChunk
import me.rerere.ai.ui.UIMessage

// 提供商实现
// 采用无状态设计，使用时除了需要传入需要的参数外，还需要传入provider setting作为参数
interface Provider<T : ProviderSetting> {
    /** True only when [createEmbedding] is implemented by this provider. */
    val supportsEmbeddings: Boolean
        get() = false

    suspend fun listModels(providerSetting: T): List<Model>

    suspend fun getUsage(providerSetting: T): ProviderUsage? = null

    suspend fun getBalance(providerSetting: T): String {
        return "TODO"
    }

    suspend fun generateText(
        providerSetting: T,
        messages: List<UIMessage>,
        params: TextGenerationParams,
    ): MessageChunk

    suspend fun streamText(
        providerSetting: T,
        messages: List<UIMessage>,
        params: TextGenerationParams,
    ): Flow<MessageChunk>

    suspend fun generateImage(
        providerSetting: ProviderSetting,
        params: ImageGenerationParams,
    ): ImageGenerationResult

    suspend fun createEmbedding(
        providerSetting: T,
        input: List<String>,
        model: Model,
    ): List<List<Float>> {
        return emptyList()
    }

    /**
     * Runs the provider's tokenizer against the same request shape used for generation when the
     * provider exposes a count endpoint. Null means counting is unsupported or unavailable.
     */
    suspend fun countInputTokens(
        providerSetting: T,
        messages: List<UIMessage>,
        params: TextGenerationParams,
    ): Int? = null
}

@Serializable
data class TextGenerationParams(
    val model: Model,
    val temperature: Float? = null,
    val topP: Float? = null,
    val topK: Int? = null,
    val maxTokens: Int? = null,
    val tools: List<Tool> = emptyList(),
    val builtInTools: Set<BuiltInTools> = emptySet(),
    val thinkingBudget: Int? = null,
    val sessionId: String? = null,
    val customHeaders: List<CustomHeader> = emptyList(),
    val customBody: List<CustomBody> = emptyList(),
)

@Serializable
data class ImageGenerationInput(
    val data: String,
    val mimeType: String = "image/png",
    val fileName: String = "input.png",
)

@Serializable
data class ImageGenerationParams(
    val model: Model,
    val prompt: String,
    val numOfImages: Int = 1,
    val aspectRatio: ImageAspectRatio = ImageAspectRatio.SQUARE,
    val customHeaders: List<CustomHeader> = emptyList(),
    val customBody: List<CustomBody> = emptyList(),
    val inputImages: List<ImageGenerationInput> = emptyList(),
)
