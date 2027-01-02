package me.rerere.rikkahub.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import me.rerere.ai.provider.CustomBody
import me.rerere.ai.provider.CustomHeader
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.ai.tools.LocalToolOption
import me.rerere.rikkahub.data.ai.tools.LocalToolOptionListSerializer
import kotlin.uuid.Uuid
import me.rerere.rikkahub.data.memory.MemorySummaryCadence

import me.rerere.rikkahub.data.datastore.NewChatHeaderStyle
import me.rerere.rikkahub.data.datastore.NewChatContentStyle

/**
 * Per-assistant UI settings. All nullable - null means "use global setting".
 */
@Serializable
data class AssistantUISettings(
    val showUserAvatar: Boolean? = null,
    val showAssistantAvatar: Boolean? = null,
    val showAssistantBubbles: Boolean? = null,
    val showTokenUsage: Boolean? = null,
    val autoCloseThinking: Boolean? = null,
    val showSearchSiteIcons: Boolean? = null,
    val showMessageJumper: Boolean? = null,
    val messageJumperOnLeft: Boolean? = null,
    val fontSizeRatio: Float? = null,
    val codeBlockAutoWrap: Boolean? = null,
    val codeBlockAutoCollapse: Boolean? = null,
    val showContextStacks: Boolean? = null,
    // New chat customization
    val newChatHeaderStyle: NewChatHeaderStyle? = null,
    val newChatContentStyle: NewChatContentStyle? = null,
    val newChatShowAvatar: Boolean? = null, // null = use global, true/false = override
)

@Serializable
data class Assistant(
    val id: Uuid = Uuid.random(),
    val workspaceId: Uuid? = null,
    val chatModelId: Uuid? = null, // 如果为null, 使用全局默认模型
    val ttsVoiceId: Uuid? = null,
    val ttsAutoplayMode: me.rerere.rikkahub.data.datastore.TtsAutoplayMode? = null,
    val backgroundModelId: Uuid? = null, // 用于后台检查的模型
    val enableAdditionalContextTools: Boolean = false, // Opt-in toggle for Additional Context management tools
    val searchMode: AssistantSearchMode = AssistantSearchMode.Off, // Search mode for this assistant
    val preferBuiltInSearch: Boolean = false, // If true, use built-in search when model supports it, otherwise fall back to searchMode
    val embeddingModelId: Uuid? = null, // 用于生成嵌入的模型
    val name: String = "",
    val avatar: Avatar = Avatar.Dummy,
    val useAssistantAvatar: Boolean = false, // 使用助手头像替代模型头像
    val tags: List<Uuid> = emptyList(),
    val systemPrompt: String = "",
    val temperature: Float? = null,
    val topP: Float? = null,
    val maxTokenUsage: Int = 81920, // 80k default
    val contextPriority: ContextPriority = ContextPriority.BALANCED,
    val summarizerModelId: Uuid? = null, // Legacy import field; global summarizer lives in Settings
    val streamOutput: Boolean = true,
    val enableMemory: Boolean = false,
    val enableMemorySearchTool: Boolean = false, // Allow the assistant to deliberately search memories and past chats
    val useRagMemoryRetrieval: Boolean = true, // If true, use vector-based RAG. If false, inject all memories
    val ragSimilarityThreshold: Float = 0.45f, // Similarity threshold for RAG (0.0 = include all, 1.0 = only perfect matches)
    val ragLimit: Int = 10, // Maximum number of memories to retrieve via RAG
    val enableRecentChatsReference: Boolean = false, // Use chat episodes in memory
    val ragIncludeEpisodes: Boolean = true, // Include episodic memories in RAG
    val ragIncludeCore: Boolean = true, // Include core memories in RAG
    val enableRagLogging: Boolean = false, // Enable detailed RAG logging
    val enableMemoryConsolidation: Boolean = false, // Enable episodic memory creation from chats (requires RAG)
    val enableMemorySummary: Boolean = false, // Inject compact baseline summary on every turn
    val memorySummaryTokenBudget: Int = 2048, // 200 - 10000 tokens
    val coreMemoryInjectionMode: CoreMemoryInjectionMode = CoreMemoryInjectionMode.HOOKS,
    val memorySummaryCadence: MemorySummaryCadence = MemorySummaryCadence.IMMEDIATE,
    val customMemorySummaryPrompt: String? = null,
    val memorySummaryThinkingBudget: Int? = null, // Null inherits global summarizerThinkingBudget; 0=Off, -1=Auto, >0=tokens
    val notificationStartHour: Int = 7, // Hour when spontaneous messages can start (0-23)
    val notificationEndHour: Int = 22, // Hour when spontaneous messages must stop (0-23)
    val notificationFrequencyHours: Int = 4, // Minimum hours between spontaneous messages
    val lastNotificationTime: Long = 0L, // Timestamp of last spontaneous notification
    val lastNotificationContent: String = "", // Content of last spontaneous notification to reduce repetition
    val enableSpontaneous: Boolean = false,
    val spontaneousMessageMode: SpontaneousMessageMode = SpontaneousMessageMode.BOTH,
    val spontaneousPrompt: String = "",

    val messageTemplate: String = "{{ message }}",
    val presetMessages: List<UIMessage> = emptyList(),
    val quickMessages: List<QuickMessage> = emptyList(),
    val regexes: List<AssistantRegex> = emptyList(),
    val alternateGreetings: List<String> = emptyList(),
    val cycleIntrosOnNewChat: Boolean = false,
    val thinkingBudget: Int? = -1,
    val maxTokens: Int? = null,
    val customHeaders: List<CustomHeader> = emptyList(),
    val customBodies: List<CustomBody> = emptyList(),
    val mcpServers: Set<Uuid> = emptySet(),
    @Serializable(with = LocalToolOptionListSerializer::class)
    val localTools: List<LocalToolOption> = emptyList(),
    val enableGenerativeUi: Boolean = false,
    val background: String? = null,
    val backgroundDim: Float = 0.6f,
    val useAssistantMaterialYouColors: Boolean = false,
    val materialYouColorIndex: Int = 0, // 0 = auto (default pick), 1-3 = alternative palette colors
    val customMaterialYouColor: String? = null, // Hex seed used when materialYouColorIndex == -1
    val learningMode: Boolean = false,
    val enabledLorebookIds: Set<Uuid> = emptySet(), // Lorebooks enabled for this assistant
    val enabledSkillIds: Set<Uuid> = emptySet(), // Skills enabled for this assistant
    val enabledInstructionIds: Set<Uuid> = emptySet(), // Instructions enabled for this assistant
    val excludedInstructionIds: Set<Uuid> = emptySet(), // Instructions explicitly excluded for this assistant
    val enableAutomaticSkillInvocation: Boolean = true, // Let the model discover and activate otherwise unselected skills

    // Context Management Settings
    val smartContextManagement: Boolean = true,
    val contextManagementMode: ContextManagementMode? = null, // null migrates legacy switches on read
    val contextCompressionStyle: me.rerere.ai.context.ContextCompressionStyle =
        me.rerere.ai.context.ContextCompressionStyle.BALANCED,
    val contextRecentTurns: Int? = null, // null = adapt to the model
    val contextSummaryInstructions: String = "",
    /** Whether previous tool call/result payloads are kept in subsequent context. */
    val toolCallRetentionEnabled: Boolean = true,
    /** Max previous messages whose tool calls are retained (0 = unlimited). */
    val toolCallRetentionMessages: Int = 0,
    val maxHistoryMessages: Int? = null, // null = unlimited (use token budgeting only)
    val enableHistorySummarization: Boolean = false, // Generate summaries of pruned messages
    val maxSearchResultsRetained: Int? = null, // null = keep all, e.g. 2 = keep last 2 search results
    val archiveImagesAfterMessageAge: Int? = null, // null = disabled
    val enableTimeAwareness: Boolean = false, // Inject current time and notable timeline cues into context
    val enableContextRefresh: Boolean = false, // Legacy compatibility field; manual summarization is always available
    val autoRegenerateSummary: Boolean = false, // Automatically summarize when maxHistoryMessages reached

    // Memory System Configuration & Stats
    val consolidationDelayMinutes: Int = 30, // Wait time before consolidating a chat
    val lastConsolidationTime: Long = 0L,
    val lastConsolidationResult: String = "",


    // Per-assistant UI customization (null = use global setting)
    val uiSettings: AssistantUISettings = AssistantUISettings(),
)

private val initialGreetingMetadata = kotlinx.serialization.json.buildJsonObject {
    put("__lastchat_intro", kotlinx.serialization.json.JsonPrimitive(true))
}

internal fun me.rerere.ai.ui.UIMessage.isInitialGreeting(): Boolean =
    role == me.rerere.ai.core.MessageRole.ASSISTANT && parts.any {
        it is me.rerere.ai.ui.UIMessagePart.Text &&
            it.metadata?.get("__lastchat_intro") == kotlinx.serialization.json.JsonPrimitive(true)
    }

fun Assistant.getInitialMessageNodes(resolveTemplate: (String) -> String = { it }): List<me.rerere.ai.ui.MessageNode> {
    val allIntros = mutableListOf<String>()
    
    // Port old preset messages (gather all ASSISTANT ones). Skip blank intros so a new chat
    // never opens with an empty Generical/assistant bubble.
    presetMessages.filter { it.role == me.rerere.ai.core.MessageRole.ASSISTANT }
        .map { it.toText().trim() }
        .filter { it.isNotEmpty() }
        .let { allIntros.addAll(it) }
    allIntros.addAll(alternateGreetings.map { it.trim() }.filter { it.isNotEmpty() })
    
    if (allIntros.isEmpty()) return emptyList()
    
    val originalMsg = me.rerere.ai.ui.UIMessage(
        role = me.rerere.ai.core.MessageRole.ASSISTANT,
        parts = listOf(UIMessagePart.Text(
            text = resolveTemplate(allIntros.first()), metadata = initialGreetingMetadata,
        )),
        versionTag = kotlin.uuid.Uuid.random().toString()
    )
    val alternates = allIntros.drop(1).map { text ->
        originalMsg.copy(
            id = kotlin.uuid.Uuid.random(),
            parts = listOf(UIMessagePart.Text(text = resolveTemplate(text), metadata = initialGreetingMetadata)),
            versionTag = kotlin.uuid.Uuid.random().toString()
        )
    }
    return listOf(me.rerere.ai.ui.MessageNode.of(originalMsg).copy(messages = listOf(originalMsg) + alternates))
}

internal const val DEFAULT_AUTO_SUMMARY_HISTORY_LIMIT = 10

@Serializable
enum class ContextManagementMode { AUTOMATIC, MANUAL }

val Assistant.effectiveContextManagementMode: ContextManagementMode
    get() = contextManagementMode ?: if (smartContextManagement || autoRegenerateSummary) {
        ContextManagementMode.AUTOMATIC
    } else ContextManagementMode.MANUAL

val Assistant.contextCompressionPolicy: me.rerere.ai.context.ContextCompressionPolicy
    get() = me.rerere.ai.context.ContextCompressionPolicy(contextCompressionStyle, contextRecentTurns)

fun Assistant.withContextManagementMode(mode: ContextManagementMode): Assistant = copy(
    contextManagementMode = mode,
    smartContextManagement = true, // Budget protection applies in both modes.
    autoRegenerateSummary = mode == ContextManagementMode.AUTOMATIC,
    enableHistorySummarization = mode == ContextManagementMode.AUTOMATIC,
    maxHistoryMessages = null, // Replaced by token pressure and recent-exchange protection.
    maxSearchResultsRetained = null,
    archiveImagesAfterMessageAge = null,
)

internal fun Assistant.canManuallySummarizeConversation(messageCount: Int): Boolean {
    return messageCount > 2
}

internal fun Assistant.shouldAutoSummarizeMessages(): Boolean {
    return autoRegenerateSummary && maxHistoryMessages != null
}

internal fun Assistant.withAutoSummaryEnabled(enabled: Boolean): Assistant {
    return if (enabled) {
        copy(
            autoRegenerateSummary = true,
            maxHistoryMessages = maxHistoryMessages ?: DEFAULT_AUTO_SUMMARY_HISTORY_LIMIT
        )
    } else {
        copy(autoRegenerateSummary = false)
    }
}

@Serializable
data class QuickMessage(
    val title: String = "",
    val content: String = "",
)

@Serializable
data class AssistantMemory(
    val id: Int,
    val content: String = "",
    val type: Int = 0, // 0: CORE, 1: EPISODIC
    val hasEmbedding: Boolean = false,
    val embeddingModelId: String? = null, // UUID of the embedding model used (for model mismatch detection)
    val timestamp: Long = 0L, // Timestamp of the memory (e.g. creation time or episode start time)
    val significance: Int? = null // Significance score (1-10) for episodic memories, null for core memories
)

@Serializable
enum class AssistantAffectScope {
    USER,
    ASSISTANT,
}

@Serializable
@Serializable
enum class CoreMemoryInjectionMode {
    HOOKS,
    FULL,
}

enum class ContextPriority {
    CHAT_HISTORY,
    BALANCED,
    MEMORIES
}

@Serializable
enum class SpontaneousMessageMode {
    BOTH,
    CONTINUE_ONLY,
    NEW_ONLY,
}

@Serializable
sealed class AssistantSearchMode {
    @Serializable
    @SerialName("off")
    data object Off : AssistantSearchMode()
    
    @Serializable
    @SerialName("builtin")
    data object BuiltIn : AssistantSearchMode()
    
    @Serializable
    @SerialName("provider")
    data class Provider(val index: Int) : AssistantSearchMode()
}

@Serializable
data class AssistantRegex(
    val id: Uuid,
    val name: String = "",
    val enabled: Boolean = true,
    val findRegex: String = "", // 正则表达式
    val replaceString: String = "", // 替换字符串
    val affectingScope: Set<AssistantAffectScope> = setOf(),
    val visualOnly: Boolean = false, // 是否仅在视觉上影响
)

private val regexCacheLock = Any()
private val compiledRegexCache = object : LinkedHashMap<String, Regex>(128, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Regex>?): Boolean = size > 128
}
private val INVALID_REGEX_SENTINEL = Regex("\u0000\u0000\u0000")

internal fun getOrCompileRegex(pattern: String): Regex? {
    if (pattern.isBlank()) return null
    synchronized(regexCacheLock) {
        val cached = compiledRegexCache[pattern]
        if (cached != null) {
            return if (cached === INVALID_REGEX_SENTINEL) null else cached
        }
    }
    val compiled = try {
        Regex(pattern)
    } catch (_: Exception) {
        INVALID_REGEX_SENTINEL
    }
    synchronized(regexCacheLock) {
        compiledRegexCache[pattern] = compiled
    }
    return if (compiled === INVALID_REGEX_SENTINEL) null else compiled
}

fun clearCompiledRegexCache() {
    synchronized(regexCacheLock) {
        compiledRegexCache.clear()
    }
}

fun String.replaceRegexes(
    assistant: Assistant?,
    scope: AssistantAffectScope,
    visual: Boolean = false
): String {
    if (assistant == null) return this
    if (assistant.regexes.isEmpty()) return this
    return assistant.regexes.fold(this) { acc, regex ->
        if (regex.enabled && regex.visualOnly == visual && regex.affectingScope.contains(scope)) {
            val compiled = getOrCompileRegex(regex.findRegex)
            if (compiled != null) {
                try {
                    acc.replace(
                        regex = compiled,
                        replacement = regex.replaceString,
                    )
                } catch (e: Exception) {
                    acc
                }
            } else {
                acc
            }
        } else {
            acc
        }
    }
}

@Serializable
sealed class PromptInjection {
    @Serializable
    @SerialName("mode")
    data class ModeInjection(
        val name: String,
        val priority: Int,
        val prompt: String,
    ) : PromptInjection()

    @Serializable
    @SerialName("regex")
    data class RegexInjection(
        val name: String,
        val regex: String,
    ) : PromptInjection()
}
