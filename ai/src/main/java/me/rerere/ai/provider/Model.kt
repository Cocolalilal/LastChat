package me.rerere.ai.provider

import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Serializable
enum class ContextLimitSource {
    PROVIDER,
    RUNTIME,
    MANUAL,
}

@Serializable
data class Model(
    val modelId: String = "",
    val displayName: String = "",
    val canonicalModelId: String? = null,
    val id: Uuid = Uuid.random(),
    val type: ModelType = ModelType.CHAT,
    val customHeaders: List<CustomHeader> = emptyList(),
    val customBodies: List<CustomBody> = emptyList(),
    val inputModalities: List<Modality> = listOf(Modality.TEXT),
    val outputModalities: List<Modality> = listOf(Modality.TEXT),
    val abilities: List<ModelAbility> = if (type == ModelType.CHAT) listOf(ModelAbility.TOOL) else emptyList(),
    val tools: Set<BuiltInTools> = emptySet(),
    val providerOverwrite: ProviderSetting? = null,
    val iconUrl: String? = null,
    val providerSlug: String? = null,
    val customIconUri: String? = null,
    val imageGenerationMethod: ImageGenerationMethod? = null,
    val reasoningBehavior: ReasoningRequestBehavior? = null,
    val reasoningConfig: ReasoningConfig? = null,
    val sttOptions: SttOptions? = null,
    /** Total input + output context supported by this API model. Null means unknown. */
    val contextWindowTokens: Int? = null,
    /** Provider-reported input ceiling when input and output limits are independent. */
    val maxInputTokens: Int? = null,
    /** Provider-reported maximum response size. */
    val maxOutputTokens: Int? = null,
    /** User-defined custom context limit override from chat UI. Null means no custom cap. */
    val customContextLimitTokens: Int? = null,
    /** Where the active token limits came from. Null means legacy/unknown provenance. */
    val contextLimitSource: ContextLimitSource? = null,
    /** Maximum images accepted in one request. Null means unknown/unlimited. */
    val maxImagesInContext: Int? = null,
    // For CHAT models, when true this model is hidden from user-facing pickers (chat interface,
    // assistant model, etc.) and shown only in backend/background-task pickers (title, summarizer,
    // subagent, suggestions, translate, OCR). Non-chat models are always selected from their
    // feature-specific settings, so this flag is intentionally ignored for them.
    val backend: Boolean = false,
    /** Provider-reported security/privacy tier (e.g., Venice E2EE, TEE, Private, Anonymized). */
    val privacyTier: ModelPrivacyTier? = null,
)

/** Best raw provider/runtime-backed capacity available for context management and display. */
val Model.baseCapacityTokens: Int?
    get() = contextWindowTokens?.takeIf { it > 0 }
        ?: maxInputTokens?.takeIf { it > 0 }

/** Effective capacity considering user-defined manual limit override. */
val Model.contextCapacityTokens: Int?
    get() = customContextLimitTokens?.takeIf { it > 0 }
        ?: baseCapacityTokens

