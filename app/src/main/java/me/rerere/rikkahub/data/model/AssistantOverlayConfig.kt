package me.rerere.rikkahub.data.model

import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

/**
 * Configuration for the system "digital assistant" overlay.
 *
 * When LastChat is set as the device default assistant (or opened from the Android
 * Assistant launcher shortcut), triggering it launches a floating overlay backed by
 * these preferences.
 */
@Serializable
data class AssistantOverlayConfig(
    /** Assistant used by the overlay. null = use the app's default assistant. */
    val assistantId: Uuid? = null,
    /** Model override picked from the overlay's model picker. null = the assistant's chat model. */
    val modelId: Uuid? = null,
    /** Reasoning budget override (tokens, -1 = auto, 0 = off). null = the assistant's thinkingBudget. */
    val reasoningBudget: Int? = null,
    /** Automatically send the message once STT finishes transcribing. */
    val autoSendOnSttFinish: Boolean = false,
    /** Read the assistant's reply aloud with the selected TTS voice. */
    val autoReadReply: Boolean = true,
    /** Attach a screenshot of the screen present when the assistant was summoned. */
    val attachScreenshot: Boolean = true,
    /**
     * Where the glow "wave" radiates from, as fractions of the screen (0..1). The picker
     * constrains this to a screen edge. Default = bottom-middle.
     */
    val waveOriginX: Float = 0.5f,
    val waveOriginY: Float = 1.0f,

    // ---- Context & isolation (ported from the Ask LastChat config) --------------------
    /** Include the selected assistant's persona/system prompt. */
    val inheritAssistantSystemPrompt: Boolean = true,
    /** Extra instructions injected alongside the rest of the context. */
    val customInstructions: String = "",
    /** Inject stored memories and the memory summary before answering. */
    val enableMemoryRead: Boolean = true,
    /** Allow Search, MCP, Workspace and other tool calls from the overlay. */
    val enableTools: Boolean = true,
    /** Let the overlay create, edit, or delete assistant memories (requires enableTools). */
    val enableMemoryWrite: Boolean = true,
    /** Include Custom Instructions, Skills, Lorebooks, Artifacts, TMDB, and Time Awareness. */
    val enableExtraPromptInjections: Boolean = true,
)
