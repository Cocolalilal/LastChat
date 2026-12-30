package me.rerere.rikkahub.data.ai

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import me.rerere.rikkahub.utils.nvidiaReplyIssue
import me.rerere.rikkahub.utils.NvidiaReplyIssue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import com.ramagro.ai.FarmVisionContract
import com.ramagro.ai.FarmAskDraftContract
import me.rerere.ai.provider.isNvidiaAuto
import me.rerere.ai.provider.isNvidiaNim
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.Tool
import me.rerere.ai.core.ToolApprovalMode
import me.rerere.ai.core.merge
import me.rerere.ai.context.ContextTokenEstimator
import me.rerere.ai.context.ContextUsageBreakdown
import me.rerere.ai.context.adaptiveImageLimit
import me.rerere.ai.context.compactToTokenBudget
import me.rerere.ai.context.limitImagesForModel
import me.rerere.ai.context.smartInputBudget
import me.rerere.ai.context.smartOutputTokenBudget
import me.rerere.ai.context.smartFitContext
import me.rerere.ai.context.smartPrepareHistory
import me.rerere.ai.context.effectiveHistoryForContext
import me.rerere.ai.provider.CustomBody
import me.rerere.ai.provider.Modality
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.contextCapacityTokens
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.provider.Provider
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.registry.ModelRegistry
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessageAnnotation
import me.rerere.ai.ui.ToolApprovalState
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.handleMessageChunk
import me.rerere.ai.ui.limitContext
import me.rerere.ai.ui.toTurnGroups
import me.rerere.ai.ui.truncate
import me.rerere.ai.ui.stripEphemeralToolImagePayloads
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_LEARNING_MODE_PROMPT
import me.rerere.rikkahub.data.ai.tools.parseJsonElementWithRecovery
import me.rerere.rikkahub.data.ai.tools.recoverInlineAskUserToolCall
import me.rerere.rikkahub.data.ai.transformers.promptPlaceholderResolver
import me.rerere.rikkahub.data.ai.transformers.InputMessageTransformer
import me.rerere.rikkahub.data.ai.transformers.MessageTransformer
import me.rerere.rikkahub.data.ai.transformers.OutputMessageTransformer
import me.rerere.rikkahub.data.ai.transformers.onGenerationFinish
import me.rerere.rikkahub.data.ai.transformers.transformInput
import me.rerere.rikkahub.data.ai.transformers.transforms
import me.rerere.rikkahub.data.ai.transformers.visualTransforms
import me.rerere.rikkahub.data.datastore.SecretKeyManager
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.contextCompressionPolicy
import me.rerere.rikkahub.data.model.AssistantMemory
import me.rerere.rikkahub.data.model.InjectionPosition
import me.rerere.rikkahub.data.model.Lorebook
import me.rerere.rikkahub.data.model.LorebookActivationType
import me.rerere.rikkahub.data.model.LorebookEntry
import me.rerere.rikkahub.data.model.ModeAttachmentType
import me.rerere.rikkahub.data.repository.ChatAttachmentRepository
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.data.repository.MemoryRepository
import me.rerere.rikkahub.utils.applyPlaceholders
import me.rerere.rikkahub.utils.SkillExportImport
import java.io.File
import java.util.Locale
import kotlin.uuid.Uuid

private const val TAG = "GenerationHandler"
private const val SKILL_MANAGEMENT_TOOL_NAME = "manage_skills"
internal const val MEMORY_SEARCH_TOOL_NAME = "search_memory"

private val SMART_CONTEXT_PROTECTED_BODY_KEYS = setOf(
    "messages",
    "input",
    "contents",
    "system",
    "system_instruction",
    "systemInstruction",
    "tools",
    "max_tokens",
    "max_completion_tokens",
    "max_output_tokens",
)

/** Prevent advanced body overrides from silently bypassing the smart manager's hard contract. */
internal fun smartContextSafeCustomBodies(bodies: List<CustomBody>): List<CustomBody> =
    bodies.mapNotNull { body ->
        if (body.key in SMART_CONTEXT_PROTECTED_BODY_KEYS) return@mapNotNull null
        if (body.key == "generationConfig" || body.key == "generation_config") {
            val value = body.value as? JsonObject ?: return@mapNotNull body
            val safeValue = JsonObject(
                value.filterKeys { key ->
                    key !in setOf("maxOutputTokens", "max_output_tokens", "maxTokens", "max_tokens")
                }
            )
            if (safeValue.isEmpty()) null else body.copy(value = safeValue)
        } else {
            body
        }
    }

/**
 * Reserved key a tool may put in its (JSON object) result to hand the model one or more
 * images that providers can't carry inside a tool result. The value is a JSON array of
 * image URLs / data-URLs. [extractInjectedImageParts] strips the key from the tool result
 * (so the raw base64 never reaches the provider — which would 400) and re-delivers the
 * images as a synthetic USER message right after the tool results, where every provider
 * accepts them. Used by the assistant-overlay `look_at_screen` tool.
 */
internal const val TOOL_RESULT_INJECT_USER_IMAGE_PARTS_KEY = "__inject_user_image_parts"
internal const val TOOL_RESULT_INJECT_USER_IMAGE_PROMPT_KEY = "__inject_user_image_prompt"

/**
 * Pull any [TOOL_RESULT_INJECT_USER_IMAGE_PARTS_KEY] and [TOOL_RESULT_INJECT_USER_IMAGE_PROMPT_KEY]
 * payloads out of [results], returning the sanitized tool results with `inspected_images` metadata
 * in `content` and structured [me.rerere.ai.ui.ToolResultImage] attached directly to `ToolResult.inspectedImages`
 * when [supportsVision] is true.
 */
internal fun extractInjectedImagePayloads(
    results: List<UIMessagePart.ToolResult>,
    supportsVision: Boolean = true,
): List<UIMessagePart.ToolResult> {
    return results.map { result ->
        val content = result.content
        if (content is JsonObject && (content.containsKey(TOOL_RESULT_INJECT_USER_IMAGE_PARTS_KEY) || content.containsKey(TOOL_RESULT_INJECT_USER_IMAGE_PROMPT_KEY))) {
            val rawArray = content[TOOL_RESULT_INJECT_USER_IMAGE_PARTS_KEY] as? JsonArray
            val toolResultImages = mutableListOf<me.rerere.ai.ui.ToolResultImage>()
            val inspectedMetadata = mutableListOf<JsonObject>()

            rawArray?.forEachIndexed { index, element ->
                when (element) {
                    is JsonObject -> {
                        val dataUrl = element["data_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        val mimeType = element["mime_type"]?.jsonPrimitive?.contentOrNull
                            ?: me.rerere.ai.ui.extractMimeTypeFromDataUrl(dataUrl, "image/jpeg")
                        val title = element["title"]?.jsonPrimitive?.contentOrNull
                        val sourceUrl = element["source_url"]?.jsonPrimitive?.contentOrNull
                        val markdownImage = element["markdown_image"]?.jsonPrimitive?.contentOrNull
                        val originTool = element["origin_tool"]?.jsonPrimitive?.contentOrNull ?: result.toolName
                        if (dataUrl.isNotBlank()) {
                            toolResultImages.add(
                                me.rerere.ai.ui.ToolResultImage(
                                    url = dataUrl,
                                    mimeType = mimeType,
                                    title = title,
                                    sourceUrl = sourceUrl,
                                    markdownImage = markdownImage,
                                    originTool = originTool,
                                )
                            )
                        }
                        inspectedMetadata.add(
                            buildJsonObject {
                                put("index", JsonPrimitive(index + 1))
                                title?.let { put("title", JsonPrimitive(it)) }
                                sourceUrl?.let { put("source_url", JsonPrimitive(it)) }
                                markdownImage?.let { put("markdown_image", JsonPrimitive(it)) }
                                originTool?.let { put("origin_tool", JsonPrimitive(it)) }
                            }
                        )
                    }
                    is JsonPrimitive -> {
                        val dataUrl = element.contentOrNull.orEmpty()
                        if (dataUrl.isNotBlank()) {
                            val mimeType = me.rerere.ai.ui.extractMimeTypeFromDataUrl(dataUrl, "image/jpeg")
                            val originTool = result.toolName.ifBlank { "look_at_screen" }
                            toolResultImages.add(
                                me.rerere.ai.ui.ToolResultImage(
                                    url = dataUrl,
                                    mimeType = mimeType,
                                    originTool = originTool,
                                )
                            )
                            inspectedMetadata.add(
                                buildJsonObject {
                                    put("index", JsonPrimitive(index + 1))
                                    put("origin_tool", JsonPrimitive(originTool))
                                }
                            )
                        }
                    }
                    else -> {}
                }
            }

            val sanitizedMap = content.toMutableMap()
            sanitizedMap.remove(TOOL_RESULT_INJECT_USER_IMAGE_PARTS_KEY)
            sanitizedMap.remove(TOOL_RESULT_INJECT_USER_IMAGE_PROMPT_KEY)
            if (inspectedMetadata.isNotEmpty()) {
                sanitizedMap["inspected_images"] = JsonArray(inspectedMetadata)
                sanitizedMap["_notice_to_assistant"] = JsonPrimitive(
                    "These images were fetched by tool execution for your private visual inspection only. The user CANNOT see them. The user DID NOT upload them. If the user should see an image, you MUST output its markdown syntax (e.g. ![title](url)) in your reply."
                )
            }
            result.copy(
                content = JsonObject(sanitizedMap),
                inspectedImages = if (supportsVision) toolResultImages else emptyList(),
            )
        } else {
            result
        }
    }
}

internal fun extractInjectedImageParts(
    results: List<UIMessagePart.ToolResult>,
    supportsVision: Boolean = true,
): Pair<List<UIMessagePart.ToolResult>, List<UIMessagePart.Image>> {
    val sanitized = extractInjectedImagePayloads(results, supportsVision = supportsVision)
    val images = sanitized.flatMap { result ->
        result.inspectedImages.filter { it.url.isNotBlank() }.map { UIMessagePart.Image(url = it.url) }
    }
    return sanitized to images
}

internal fun shouldRegisterMemorySearchTool(assistant: Assistant): Boolean {
    return assistant.enableMemory && assistant.enableMemorySearchTool
}
private const val SKILL_REASON_TURN = "Activated for this turn"

/**
 * Result of building messages, includes both the messages and info about activated context sources.
 */
data class BuildMessagesResult(
    val messages: List<UIMessage>,
    val activatedLorebookEntries: List<me.rerere.ai.ui.UsedLorebookEntry>,
    val usedModes: List<me.rerere.ai.ui.UsedMode> = emptyList(),
    val usedMemories: List<me.rerere.ai.ui.UsedMemory> = emptyList(),
    val contextUsage: ContextUsageBreakdown? = null,
    val effectiveTools: List<Tool> = emptyList(),
    val messageBudgetTokens: Int? = null,
    /** Inclusive prompt budget before tool definitions are allocated out of message history. */
    val effectiveInputBudgetTokens: Int? = null,
)

internal data class SkillToolState(
    val activeSkills: List<me.rerere.rikkahub.data.model.Skill>,
    val availableSkills: List<me.rerere.rikkahub.data.model.Skill>,
    val blockedSkills: List<me.rerere.rikkahub.data.model.Skill>,
    val activeSkillIds: Set<Uuid>,
)

internal fun selectSmartTools(
    tools: List<Tool>,
    messages: List<UIMessage>,
    model: Model,
    inputBudgetTokens: Int,
): List<Tool> {
    if (tools.isEmpty()) return tools
    val recentMessages = messages.takeLast(12)
    val recentlyUsedNames = recentMessages.flatMap { message ->
        message.getToolCalls().map { it.toolName }
    }.toSet()
    val queryTerms = recentMessages.lastOrNull { it.role == MessageRole.USER }
        ?.toText()
        .orEmpty()
        .lowercase()
        .split(Regex("[^a-z0-9_]+"))
        .filter { it.length >= 3 }
        .toSet()
    data class RankedTool(val index: Int, val tool: Tool, val tokens: Int, val score: Int)
    val ranked = tools.mapIndexed { index, tool ->
        val systemPromptTokens = runCatching { tool.systemPrompt(model, messages) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?.let { ContextTokenEstimator.textTokens(it, model) }
            ?: 0
        val searchable = "${tool.name} ${tool.description}".lowercase()
        val semanticHits = queryTerms.count { term -> searchable.contains(term) }
        val score = when {
            tool.name in recentlyUsedNames -> 10_000
            tool.name == "look_at_screen" -> 8_000
            tool.name == SKILL_MANAGEMENT_TOOL_NAME ||
                tool.name == "ask_user" ||
                tool.name == me.rerere.rikkahub.data.ai.a2ui.RENDER_UI_TOOL_NAME -> 2_000
            else -> semanticHits * 100 - index
        }
        RankedTool(
            index = index,
            tool = tool,
            tokens = (ContextTokenEstimator.toolDefinitionTokens(tool, model).toLong() + systemPromptTokens)
                .coerceAtMost(Int.MAX_VALUE.toLong())
                .toInt(),
            score = score,
        )
    }
    val total = ranked.sumOf { it.tokens }
    val allocation = (inputBudgetTokens * 0.22).toInt()
        .coerceAtLeast(128)
        .coerceAtMost((inputBudgetTokens - 128).coerceAtLeast(0))
    if (total <= allocation) return tools

    var remaining = allocation
    val selected = mutableSetOf<Int>()
    ranked.sortedByDescending { it.score }.forEach { candidate ->
        if (candidate.tokens <= remaining) {
            selected += candidate.index
            remaining = (remaining - candidate.tokens).coerceAtLeast(0)
        }
    }
    return ranked.filter { it.index in selected }.map { it.tool }
}

internal data class SkillActivationOutcome(
    val activatedSkills: List<me.rerere.rikkahub.data.model.Skill>,
    val alreadyActiveSkills: List<me.rerere.rikkahub.data.model.Skill>,
    val blockedSkills: List<me.rerere.rikkahub.data.model.Skill>,
    val unmatchedTargets: List<String>,
    val updatedTurnScopedSkillIds: Set<Uuid>,
    val activeSkillIds: Set<Uuid>,
)

internal fun resolveActiveSkillIds(turnScopedSkillIds: Set<Uuid>, allSkillIds: Set<Uuid>): Set<Uuid> =
    turnScopedSkillIds.intersect(allSkillIds)

internal fun buildSkillToolState(
    skills: List<me.rerere.rikkahub.data.model.Skill>,
    assistantId: Uuid,
    turnScopedSkillIds: Set<Uuid>,
): SkillToolState {
    val usableSkills = skills.filter { skill ->
        skill.isAvailableForAssistant(assistantId)
    }
    val allSkillIds = usableSkills.map { it.id }.toSet()
    val activeSkillIds = resolveActiveSkillIds(
        turnScopedSkillIds = turnScopedSkillIds,
        allSkillIds = allSkillIds,
    )
    // Character assignments control discovery; user-invoked skills remain active for the turn.
    val autonomousSkills = usableSkills.filter { it.canActivateAutonomously(assistantId) }

    return SkillToolState(
        activeSkills = usableSkills.filter { skill -> activeSkillIds.contains(skill.id) },
        availableSkills = autonomousSkills.filterNot { skill -> activeSkillIds.contains(skill.id) },
        blockedSkills = emptyList(),
        activeSkillIds = activeSkillIds,
    )
}

private fun normalizeSkillKey(value: String): String {
    return value.trim().lowercase(Locale.ROOT)
}

private fun buildSkillLookup(
    skills: List<me.rerere.rikkahub.data.model.Skill>,
): Map<String, me.rerere.rikkahub.data.model.Skill> {
    return buildMap {
        skills.forEach { skill ->
            put(skill.id.toString().lowercase(Locale.ROOT), skill)
            val normalizedName = skill.name.trim().lowercase(Locale.ROOT)
            if (normalizedName.isNotBlank()) {
                put(normalizedName, skill)
            }
        }
    }
}

internal fun activateSkillsForTurn(
    targets: List<String>,
    availableSkills: List<me.rerere.rikkahub.data.model.Skill>,
    activeSkills: List<me.rerere.rikkahub.data.model.Skill>,
    blockedSkills: List<me.rerere.rikkahub.data.model.Skill>,
    currentTurnScopedSkillIds: Set<Uuid>,
): SkillActivationOutcome {
    val availableByKey = buildSkillLookup(availableSkills)
    val activeByKey = buildSkillLookup(activeSkills)
    val blockedByKey = buildSkillLookup(blockedSkills)

    val activated = linkedSetOf<me.rerere.rikkahub.data.model.Skill>()
    val alreadyActive = linkedSetOf<me.rerere.rikkahub.data.model.Skill>()
    val blocked = linkedSetOf<me.rerere.rikkahub.data.model.Skill>()
    val unmatched = mutableListOf<String>()

    targets.forEach { rawTarget ->
        val targetKey = normalizeSkillKey(rawTarget)
        when {
            availableByKey.containsKey(targetKey) -> activated += availableByKey.getValue(targetKey)
            activeByKey.containsKey(targetKey) -> alreadyActive += activeByKey.getValue(targetKey)
            blockedByKey.containsKey(targetKey) -> blocked += blockedByKey.getValue(targetKey)
            else -> unmatched += rawTarget
        }
    }

    return SkillActivationOutcome(
        activatedSkills = activated.toList(),
        alreadyActiveSkills = alreadyActive.toList(),
        blockedSkills = blocked.toList(),
        unmatchedTargets = unmatched,
        updatedTurnScopedSkillIds = currentTurnScopedSkillIds + activated.map { it.id },
        activeSkillIds = activeSkills.map { it.id }.toSet() + activated.map { it.id },
    )
}

internal fun buildUsedModes(
    availableSkills: List<me.rerere.rikkahub.data.model.Skill>,
    turnScopedSkillIds: Set<Uuid>,
): List<me.rerere.ai.ui.UsedMode> {
    val allSkillIds = availableSkills.map { it.id }.toSet()
    val activeSkillIds = resolveActiveSkillIds(
        turnScopedSkillIds = turnScopedSkillIds,
        allSkillIds = allSkillIds,
    )
    val enabledSkills = availableSkills.filter { skill ->
        activeSkillIds.contains(skill.id)
    }

    return enabledSkills.mapIndexed { index, skill ->
        me.rerere.ai.ui.UsedMode(
            modeId = skill.id.toString(),
            modeName = skill.name,
            modeIcon = skill.icon,
            priority = enabledSkills.size - index,
            activationReason = SKILL_REASON_TURN,
        )
    }
}

internal fun createSkillManagementTool(
    state: SkillToolState,
    currentTurnScopedSkillIds: Set<Uuid>,
    automaticInvocationEnabled: Boolean = true,
    onUpdateTurnScopedSkillIds: suspend (Set<Uuid>) -> Unit,
): Tool? {
    if (!automaticInvocationEnabled || state.availableSkills.isEmpty()) {
        return null
    }

    fun parseTargets(args: kotlinx.serialization.json.JsonElement): List<String> {
        val params = args.jsonObject
        val targetsFromList = (params["skills"] as? JsonArray)
            ?.mapNotNull { item ->
                (item as? JsonPrimitive)?.contentOrNull
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
            }
            ?: emptyList()
        val targetFromSingle = (params["skill"] as? JsonPrimitive)
            ?.contentOrNull
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        return (targetsFromList + listOfNotNull(targetFromSingle))
            .flatMap { raw ->
                raw.split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
            }
            .distinct()
    }

    fun summarizeSkill(skill: me.rerere.rikkahub.data.model.Skill): String {
        val description = skill.description
            .ifBlank { "No description provided." }
            .replace('\n', ' ')
            .trim()
            .take(120)
        return skill.compatibility
            ?.takeIf { it.isNotBlank() }
            ?.let { "$description (Requires: ${it.replace('\n', ' ').take(64)})" }
            ?: description
    }

    val availableSkillSummary = state.availableSkills.joinToString("; ") { skill ->
        val label = skill.name.ifBlank { skill.id.toString() }
        "$label: ${summarizeSkill(skill)}"
    }

    return Tool(
        name = SKILL_MANAGEMENT_TOOL_NAME,
        description = "Activate relevant skills for this turn; their full instructions load on the next step. Available: $availableSkillSummary",
        parameters = {
            InputSchema.Obj(
                properties = buildJsonObject {
                    put("skills", buildJsonObject {
                        put("type", "array")
                        put("description", "Skills to activate for this turn, referenced by exact id or exact skill name.")
                        put("items", buildJsonObject {
                            put("type", "string")
                        })
                    })
                },
                required = listOf("skills"),
            )
        },
        execute = { args ->
            val targets = parseTargets(args)
            if (targets.isEmpty()) {
                error("Provide at least one skill target in `skills` or `skill`.")
            }

            val outcome = activateSkillsForTurn(
                targets = targets,
                availableSkills = state.availableSkills,
                activeSkills = state.activeSkills,
                blockedSkills = state.blockedSkills,
                currentTurnScopedSkillIds = currentTurnScopedSkillIds,
            )

            if (outcome.updatedTurnScopedSkillIds != currentTurnScopedSkillIds) {
                onUpdateTurnScopedSkillIds(outcome.updatedTurnScopedSkillIds)
            }

            buildJsonObject {
                put("updated", JsonPrimitive(outcome.updatedTurnScopedSkillIds != currentTurnScopedSkillIds))
                put(
                    "activated",
                    JsonArray(
                        outcome.activatedSkills.map { skill ->
                            buildJsonObject {
                                put("id", JsonPrimitive(skill.id.toString()))
                                put("name", JsonPrimitive(skill.name))
                            }
                        }
                    )
                )
                put(
                    "already_active",
                    JsonArray(
                        outcome.alreadyActiveSkills.map { skill ->
                            buildJsonObject {
                                put("id", JsonPrimitive(skill.id.toString()))
                                put("name", JsonPrimitive(skill.name))
                            }
                        }
                    )
                )
                put(
                    "blocked",
                    JsonArray(
                        outcome.blockedSkills.map { skill ->
                            buildJsonObject {
                                put("id", JsonPrimitive(skill.id.toString()))
                                put("name", JsonPrimitive(skill.name))
                            }
                        }
                    )
                )
                put(
                    "unmatched",
                    JsonArray(outcome.unmatchedTargets.map { JsonPrimitive(it) })
                )
                put(
                    "enabled_skill_ids",
                    JsonArray(outcome.activeSkillIds.map { JsonPrimitive(it.toString()) })
                )
            }
        }
    )
}

@Serializable
sealed interface GenerationChunk {
    data class Messages(
        val messages: List<UIMessage>
    ) : GenerationChunk
}

class GenerationHandler(
    private val context: Context,
    private val providerManager: ProviderManager,
    private val json: Json,
    private val memoryRepo: MemoryRepository,
    private val chatAttachmentRepository: ChatAttachmentRepository,
    private val conversationRepo: ConversationRepository,
    private val aiLoggingManager: AILoggingManager,
    private val embeddingService: me.rerere.rikkahub.data.ai.rag.EmbeddingService,
    private val memorySearchService: MemorySearchService,
    private val secretKeyManager: SecretKeyManager,
    private val runtimeInfo: GenerationRuntimeInfo = AndroidGenerationRuntimeInfo(),
) {
    fun generateText(
        settings: Settings,
        model: Model,
        messages: List<UIMessage>,
        inputTransformers: List<InputMessageTransformer> = emptyList(),
        outputTransformers: List<OutputMessageTransformer> = emptyList(),
        assistant: Assistant,
        memories: List<AssistantMemory>? = null,
        tools: List<Tool> = emptyList(),
        truncateIndex: Int = -1,
        maxSteps: Int = 256,
        enabledModeIds: Set<Uuid> = emptySet(),
        enabledLorebookIds: Set<Uuid>? = null,
        enabledAdditionalContextIds: Set<Uuid>? = null,
        activeConversationId: Uuid? = null,
        contextSummary: String? = null,
        contextSummaryUpToIndex: Int = -1,
        onContextUsage: suspend (ContextUsageBreakdown) -> Unit = {},
        contextUsageSourceKey: Int? = null,
        contextBudgetScale: Double = 1.0,
    ): Flow<GenerationChunk> = channelFlow {
        // Older app-created skills predate package storage. Materialize their
        // canonical SKILL.md before a workspace starts so resource paths in the
        // prompt always point to a real package.
        settings.skills.forEach { skill ->
            runCatching { SkillExportImport.ensureManagedSkillPackage(context, skill) }
                .onFailure { Log.w(TAG, "Could not sync skill package") }
        }
        val provider = secretKeyManager.populateProviderSecrets(
            model.findProvider(settings.providers) ?: error("Provider not found")
        )
        val latestUser = messages.lastOrNull { it.role == MessageRole.USER }
        val reviewedPhotoPrompt = latestUser?.parts?.any { part ->
            when (part) {
                is UIMessagePart.Text -> FarmVisionContract.requiresDirectVision(part.text)
                is UIMessagePart.Image -> FarmVisionOrigin.isReviewed(context, part.url)
                else -> false
            }
        } == true
        if (reviewedPhotoPrompt) {
            // Block before any OCR, context tools or provider calls; no diagnosis from a text-only substitute.
            FarmVisionContract.requireDirectVisionRoute(
                hasPhoto = latestUser?.parts?.any { it is UIMessagePart.Image } == true,
                automatic = model.isNvidiaAuto(), nvidia = provider.isNvidiaNim(),
            )
        }
        val reviewedFarmSummary = latestUser?.parts?.filterIsInstance<UIMessagePart.Text>()
            ?.any { FarmAskDraftContract.containsReviewedLocalSummary(it.text) } == true
        val implicitPhotoPrompt = model.isNvidiaAuto() && provider.isNvidiaNim() && latestUser?.parts?.let {
            me.rerere.ai.provider.isNvidiaImplicitImageTurn(it)
        } == true
        val restrictedReview = reviewedPhotoPrompt || reviewedFarmSummary || implicitPhotoPrompt
        val providerImpl = providerManager.getProviderByType(provider)

        var messages: List<UIMessage> = messages
        val allSkillIds = settings.skills
            .filter { it.instructions.isNotBlank() }
            .map { it.id }
            .toSet()
        var currentTurnScopedSkillIds = resolveTurnScopedSkillIds(messages, settings.skills, assistant)

        var phoneUseRecoveryRequested = false
        var phoneUseRecoveryUsed = false
        for (stepIndex in 0 until maxSteps) {
            currentCoroutineContext().ensureActive()
            Log.i(TAG, "streamText: start step #$stepIndex (${model.id})")

            val toolsInternal = buildList {
                Log.i(TAG, "generateInternal: prepare tools")
                // Add memory tools if memory is enabled for this assistant
                if (assistant.enableMemory) {
                    buildMemoryTools(
                        onCreation = { content ->
                            memoryRepo.addMemory(assistant.id.toString(), content)
                        },
                        onUpdate = { id, content ->
                            memoryRepo.updateContent(id, content)
                        },
                        onDelete = { id ->
                            memoryRepo.deleteMemory(id)
                        },
                        onSearch = if (shouldRegisterMemorySearchTool(assistant)) {
                            { query, limit, timeRange ->
                                memorySearchService.searchMemory(
                                    assistant = assistant,
                                    activeConversationId = activeConversationId,
                                    query = query,
                                    limit = limit,
                                    timeRange = timeRange,
                                )
                            }
                        } else {
                            null
                        }
                    ).let(this::addAll)
                }
                createSkillManagementTool(
                    state = buildSkillToolState(
                        skills = settings.skills,
                        assistantId = assistant.id,
                        turnScopedSkillIds = currentTurnScopedSkillIds,
                    ),
                    currentTurnScopedSkillIds = currentTurnScopedSkillIds,
                    automaticInvocationEnabled = model.abilities.contains(ModelAbility.TOOL),
                    onUpdateTurnScopedSkillIds = { updatedIds ->
                        currentTurnScopedSkillIds = updatedIds.intersect(allSkillIds)
                    },
                )?.let(this::add)
                addAll(tools.map { tool ->
                    if (tool.name == "phone_use" && phoneUseRecoveryRequested) tool.copy(
                        systemPrompt = { model, history ->
                            tool.systemPrompt(model, history) + "\n" + PHONE_USE_CONTINUATION_PROMPT
                        },
                    ) else tool
                })
            }

            try {
            generateInternal(
                assistant = if (restrictedReview) assistant.copy(
                    systemPrompt = "", customHeaders = emptyList(), customBodies = emptyList(),
                    presetMessages = emptyList(), enableMemory = false, enableMemorySearchTool = false,
                    enableMemoryConsolidation = false, enabledLorebookIds = emptySet(),
                    enabledSkillIds = emptySet(), enableAutomaticSkillInvocation = false,
                    workspaceId = null, localTools = emptyList(), mcpServers = emptySet(),
                    learningMode = false, enableTimeAwareness = false, replyStyle = me.rerere.rikkahub.data.model.ReplyStyle.MODEL_DEFAULT,
                ) else assistant,
                settings = if (restrictedReview) settings.copy(skills = emptyList(), lorebooks = emptyList(),
                    additionalContexts = emptyList(), modes = emptyList()) else settings,
                messages = messages,
                reviewedContextOnly = restrictedReview,
                onUpdateMessages = {
                    messages = it
                    send(
                        GenerationChunk.Messages(
                            messages.visualTransforms(
                                transformers = outputTransformers,
                                context = context,
                                model = model,
                                assistant = assistant,
                                onlyLatest = true
                            )
                        )
                    )
                },
                transformers = if (restrictedReview) inputTransformers.filterNot {
                    it is me.rerere.rikkahub.data.ai.transformers.WorkspaceReminderTransformer ||
                        it is me.rerere.rikkahub.data.ai.transformers.TemplateTransformer
                } else inputTransformers,
                model = if (restrictedReview) model.copy(customHeaders = emptyList(), customBodies = emptyList()) else model,
                providerImpl = providerImpl,
                provider = provider,
                tools = if (restrictedReview) emptyList() else toolsInternal,
                memories = if (restrictedReview) emptyList() else memories ?: emptyList(),
                truncateIndex = truncateIndex,
                stream = assistant.streamOutput,
                conversationEnabledModeIds = enabledModeIds,
                turnScopedEnabledModeIds = currentTurnScopedSkillIds,
                conversationEnabledLorebookIds = enabledLorebookIds,
                conversationEnabledAdditionalContextIds = enabledAdditionalContextIds,
                activeConversationId = activeConversationId,
                contextSummary = contextSummary,
                contextSummaryUpToIndex = contextSummaryUpToIndex,
                onContextUsage = onContextUsage,
                contextUsageSourceKey = contextUsageSourceKey,
                contextBudgetScale = contextBudgetScale,
            )
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) {
                val issue = failure.nvidiaReplyIssue()
                val userIndex = messages.indexOfLast { it.role == MessageRole.USER }
                val partial = messages.drop(userIndex + 1).any { it.role == MessageRole.ASSISTANT && it.toContentText().isNotBlank() }
                // Never hide a real partial answer or replay a tool/action. A text-only model must not claim it saw the photo.
                if (stepIndex != 0 || !model.isNvidiaAuto() || !provider.isNvidiaNim() || partial ||
                    latestUser?.parts?.any { it is UIMessagePart.Image } != true || issue == null || issue == NvidiaReplyIssue.INTERRUPTED) throw failure
                val typed = latestUser.parts.filterIsInstance<UIMessagePart.Text>().joinToString(" ") { it.text }.trim()
                val hindi = typed.any { it in '\u0900'..'\u097f' }
                val explanation = when (issue) {
                    NvidiaReplyIssue.AUTH -> if (hindi) "NVIDIA API की अनुमति नहीं मिली।" else "NVIDIA API access was denied."
                    NvidiaReplyIssue.LIMIT -> if (hindi) "NVIDIA सीमा पूरी हो गई।" else "The NVIDIA request limit was reached."
                    else -> if (hindi) "फ़ोटो देखने वाला NVIDIA मॉडल समय पर उपलब्ध नहीं हुआ।" else "A compatible NVIDIA photo model could not reply."
                }
                val note = explanation + if (hindi) " मैंने फ़ोटो नहीं समझी है; पौधे का नाम, पत्ती का आकार, रंग और लक्षण लिखें, या फिर कोशिश करें।" else " I have not identified the photo. Tell me the plant name, leaf shape, colour and symptoms, or retry."
                messages = messages.take(userIndex + 1) + UIMessage.assistant(note)
                send(GenerationChunk.Messages(messages))
                // Only explicitly typed descriptive text, never pixels/OCR/private history, may reach a text model.
                if (!reviewedPhotoPrompt && typed.length in 20..1000 && issue != NvidiaReplyIssue.AUTH && issue != NvidiaReplyIssue.LIMIT) {
                    val textOnly = withTimeoutOrNull(6_000L) {
                        try {
                            providerImpl.generateText(provider, listOf(UIMessage.user("No image is available. Answer only from the following user-provided text; state the uncertainty, never invent visual observations or diagnosis.\n" + typed)),
                                TextGenerationParams(model = model, maxTokens = 256, tools = emptyList(), thinkingBudget = 0))
                                .choices.flatMap { (it.message?.parts.orEmpty() + it.delta?.parts.orEmpty()) }.filterIsInstance<UIMessagePart.Text>().joinToString("\n") { it.text }
                        } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { null }
                    }
                    if (!textOnly.isNullOrBlank()) {
                        val last = messages.last()
                        messages = messages.dropLast(1) + last.copy(parts = last.parts + UIMessagePart.Text("\n\n" + textOnly))
                        send(GenerationChunk.Messages(messages))
                    }
                }
                break
            }
            currentCoroutineContext().ensureActive()
            messages = messages.visualTransforms(
                transformers = outputTransformers,
                context = context,
                model = model,
                assistant = assistant
            )
            messages = messages.onGenerationFinish(
                transformers = outputTransformers,
                context = context,
                model = model,
                assistant = assistant
            )
            messages = messages.recoverInlineAskUserToolCall(json)
            val toolCalls = messages.last().getToolCalls()
            // A model must not be able to invoke undeclared tools after reviewed photo/OCR.
            if (reviewedPhotoPrompt) FarmVisionContract.requireNoToolCalls(toolCalls.size)
            else if (implicitPhotoPrompt) require(toolCalls.isEmpty()) {
                "The image review returned an unsupported tool request. No external tool was used."
            }
            else if (reviewedFarmSummary) require(toolCalls.isEmpty()) {
                "The reviewed farm context returned an unsupported tool request. No external tool was used."
            }
            send(GenerationChunk.Messages(messages))

            if (toolCalls.isEmpty()) {
                if (!restrictedReview && !phoneUseRecoveryUsed && phoneUseNeedsCompletion(messages)) {
                    phoneUseRecoveryUsed = true
                    phoneUseRecoveryRequested = true
                    // Retry an empty or premature final response once, without inventing a user message.
                    if (messages.lastOrNull()?.role == MessageRole.ASSISTANT &&
                        messages.last().toContentText().isBlank()) messages = messages.dropLast(1)
                    continue
                }
                if (phoneUseRecoveryUsed && messages.lastOrNull()?.toContentText().isNullOrBlank()) {
                    error("The model stopped without a reply after phone use. Open the conversation to continue.")
                }
                val stripped = messages.stripEphemeralToolImagePayloads()
                if (stripped !== messages) {
                    messages = stripped
                    send(GenerationChunk.Messages(messages))
                }
                // The visual answer is already emitted. Only an explicitly disclosed new direct scan
                // can trigger a bounded public-name reference; OCR and old attachments never do.
                if (reviewedPhotoPrompt && latestUser?.parts?.filterIsInstance<UIMessagePart.Text>()
                        ?.any { FarmVisionContract.wantsPublicReference(it.text) } == true &&
                    latestUser.parts.filterIsInstance<UIMessagePart.Image>().any { FarmVisionOrigin.allowsPublicReference(context, it.url) }) {
                    val last = messages.lastOrNull()
                    val answer = last?.takeIf { it.role == MessageRole.ASSISTANT }?.toContentText().orEmpty()
                    val hindi = latestUser.parts.filterIsInstance<UIMessagePart.Text>().any { part -> part.text.any { it in '\u0900'..'\u097f' } }
                    val reference = FarmPublicReference.fromAnswer(answer, hindi)
                    if (last != null && reference != null) {
                        messages = messages.dropLast(1) + last.copy(parts = last.parts + UIMessagePart.Text(reference))
                        send(GenerationChunk.Messages(messages))
                    }
                }
                // no tool calls, break
                break
            }
            // handle tool calls
            val results = arrayListOf<UIMessagePart.ToolResult>()
            val pendingToolCallIds = mutableSetOf<String>()
            toolCalls.forEach { toolCall ->
                currentCoroutineContext().ensureActive()
                runCatching {
                    val tool = toolsInternal.find { tool -> tool.name == toolCall.toolName }
                        ?: error("Tool ${toolCall.toolName} not found")
                    val args = parseToolCallArguments(toolCall.arguments)
                    if (tool.approvalMode == ToolApprovalMode.RequiresApproval) {
                        currentCoroutineContext()[me.rerere.rikkahub.phoneuse.PhoneGenerationProof]?.fail()
                        pendingToolCallIds += toolCall.toolCallId
                        return@runCatching
                    }
                    Log.i(TAG, "generateText: executing a selected tool")
                    val result = TechnicalToolHistory.track(tool.name) { tool.execute(args) }
                    currentCoroutineContext().ensureActive()
                    if (result is JsonObject) {
                        val failure = result["error"]?.let { it != kotlinx.serialization.json.JsonNull } == true ||
                            (result["isError"] as? JsonPrimitive)?.contentOrNull == "true" ||
                            (result["success"] as? JsonPrimitive)?.contentOrNull == "false"
                        if (failure) currentCoroutineContext()[me.rerere.rikkahub.phoneuse.PhoneGenerationProof]?.fail()
                    }
                    results += UIMessagePart.ToolResult(
                        toolName = toolCall.toolName,
                        toolCallId = toolCall.toolCallId,
                        content = result,
                        arguments = args,
                        metadata = toolCall.metadata
                    )
                }.onFailure {
                    currentCoroutineContext()[me.rerere.rikkahub.phoneuse.PhoneGenerationProof]?.fail()
                    if (it is CancellationException) throw it
                    Log.e(TAG, "Tool execution failed")
                    results += UIMessagePart.ToolResult(
                        toolName = toolCall.toolName,
                        toolCallId = toolCall.toolCallId,
                        metadata = toolCall.metadata,
                        content = buildJsonObject {
                            put(
                                "error",
                                JsonPrimitive(formatToolExecutionError(it))
                            )
                        },
                        arguments = runCatching {
                            parseToolCallArguments(toolCall.arguments)
                        }.getOrElse { JsonObject(emptyMap()) }
                    )
                }
            }
            if (pendingToolCallIds.isNotEmpty()) {
                messages = messages.markPendingToolCalls(pendingToolCallIds)
                send(GenerationChunk.Messages(messages))
                if (results.isNotEmpty()) {
                    messages = appendToolResultsAndInjectedImages(messages, results, model)
                    send(
                        GenerationChunk.Messages(
                            messages.transforms(
                                transformers = outputTransformers,
                                context = context,
                                model = model,
                                assistant = assistant
                            )
                        )
                    )
                }
                break
            }
            messages = appendToolResultsAndInjectedImages(messages, results, model)
            send(
                GenerationChunk.Messages(
                    messages.transforms(
                        transformers = outputTransformers,
                        context = context,
                        model = model,
                        assistant = assistant
                    )
                )
            )
        }
        val stripped = messages.stripEphemeralToolImagePayloads()
        if (stripped !== messages) {
            messages = stripped
            send(GenerationChunk.Messages(messages))
        }
    }.flowOn(Dispatchers.IO)

    private fun appendToolResultsAndInjectedImages(
        messages: List<UIMessage>,
        results: List<UIMessagePart.ToolResult>,
        model: Model,
    ): List<UIMessage> {
        val supportsVision = model.inputModalities.contains(Modality.IMAGE)
        val withA2uiMetadata = me.rerere.rikkahub.data.ai.a2ui.extractA2uiSurfacePayloads(results)
        val sanitizedResults = extractInjectedImagePayloads(withA2uiMetadata, supportsVision = supportsVision)
        return messages + UIMessage(
            role = MessageRole.TOOL,
            parts = sanitizedResults
        )
    }

    suspend fun buildMessages(
        assistant: Assistant,
        settings: Settings,
        messages: List<UIMessage>,
        model: Model,
        tools: List<Tool>,
        memories: List<AssistantMemory>,
        truncateIndex: Int,
        conversationEnabledModeIds: Set<Uuid> = emptySet(),
        turnScopedEnabledModeIds: Set<Uuid> = emptySet(),
        conversationEnabledLorebookIds: Set<Uuid>? = null,
        conversationEnabledAdditionalContextIds: Set<Uuid>? = null,
        activeConversationId: Uuid? = null,
        contextSummary: String? = null,
        contextSummaryUpToIndex: Int = -1,
        contextUsageSourceKey: Int? = null,
        contextBudgetScale: Double = 1.0,
    ): BuildMessagesResult {
        val resolvePrompt = promptPlaceholderResolver(context, settings, assistant, model)
        val resolvedSystemPrompt = assistant.replyStyle.applyTo(resolvePrompt(assistant.systemPrompt))
        val resolvedLearningPrompt = if (assistant.learningMode) {
            resolvePrompt(settings.learningModePrompt.ifEmpty { DEFAULT_LEARNING_MODE_PROMPT })
        } else ""
        fun estimateTokens(text: String) = ContextTokenEstimator.textTokens(text, model)
        fun estimateTokens(message: UIMessage) = ContextTokenEstimator.messageTokens(message, model)

        val smartEnabled = model.contextCapacityTokens?.let { it > 0 } == true
        val maxTokens = if (smartEnabled) {
            smartInputBudget(model, assistant.maxTokens) ?: assistant.maxTokenUsage
        } else {
            assistant.maxTokenUsage
        }.let { budget ->
            if (smartEnabled) {
                (budget * contextBudgetScale.coerceIn(0.08, 1.0)).toInt().coerceAtLeast(1)
            } else budget
        }
        val smartPlan = if (smartEnabled) {
            me.rerere.ai.context.ContextPlanner.plan(
                messages = messages,
                model = model,
                customBudgetTokens = maxTokens,
                systemPromptTokens = estimateTokens(resolvedSystemPrompt),
                toolDefinitionTokens = tools.sumOf { ContextTokenEstimator.toolDefinitionTokens(it, model) },
            )
        } else null

        val effectiveTools = when {
            ModelAbility.TOOL !in model.abilities -> emptyList()
            smartEnabled && smartPlan?.allowToolDistillation == true -> selectSmartTools(tools, messages, model, maxTokens)
            else -> tools
        }
        var currentTokens = 0

        // Cosine similarity for RAG matching
        fun cosineSimilarity(a: List<Float>, b: List<Float>): Float {
            if (a.size != b.size) return 0f
            var dotProduct = 0f
            var normA = 0f
            var normB = 0f
            for (i in a.indices) {
                dotProduct += a[i] * b[i]
                normA += a[i] * a[i]
                normB += b[i] * b[i]
            }
            val denominator = kotlin.math.sqrt(normA) * kotlin.math.sqrt(normB)
            return if (denominator == 0f) 0f else dotProduct / denominator
        }
        
        // Helper to check if and why lorebook entry activated
        fun getLorebookEntryActivationReason(entry: LorebookEntry, recentMessages: List<String>, queryEmbedding: List<Float>? = null): String? {
            if (!entry.enabled) return null
            return when (entry.activationType) {
                LorebookActivationType.ALWAYS -> "Always Active"
                LorebookActivationType.KEYWORDS -> {
                    val searchText = recentMessages.joinToString(" ")
                    val matchingKeyword = entry.keywords.firstOrNull { keyword ->
                        if (entry.useRegex) {
                            try {
                                val regex = if (entry.caseSensitive) {
                                    Regex(keyword)
                                } else {
                                    Regex(keyword, RegexOption.IGNORE_CASE)
                                }
                                regex.containsMatchIn(searchText)
                            } catch (e: Exception) {
                                Log.w(TAG, "Invalid regex in lorebook entry")
                                false
                            }
                        } else {
                            if (entry.caseSensitive) {
                                searchText.contains(keyword)
                            } else {
                                searchText.contains(keyword, ignoreCase = true)
                            }
                        }
                    }
                    if (matchingKeyword != null) "Keyword: $matchingKeyword" else null
                }
                LorebookActivationType.RAG -> {
                    // RAG activation uses embedding similarity
                    if (entry.embedding == null || entry.embedding.isEmpty()) {
                        Log.d(TAG, "RAG entry has no embedding, skipping")
                        null
                    } else if (queryEmbedding == null) {
                        Log.d(TAG, "No query embedding available for RAG matching")
                        null
                    } else {
                        // Compute cosine similarity
                        val similarity = cosineSimilarity(entry.embedding, queryEmbedding)
                        val threshold = 0.7f // Similarity threshold for activation
                        val activated = similarity >= threshold
                        if (activated) {
                            val scoreStr = try {
                                "%.2f".format(similarity)
                            } catch (e: Exception) {
                                similarity.toString().take(4)
                            }
                            Log.d(TAG, "RAG entry matched")
                            "RAG Match ($scoreStr)"
                        } else null
                    }
                }
            }
        }

        // Get recent message text for lorebook keyword scanning
        val recentMessagesForScan = messages.takeLast(10).map { it.toText() }

        val availableSkills = settings.skills.filter { skill ->
            skill.isAvailableForAssistant(assistant.id) && skill.instructions.isNotBlank()
        }
        val allSkillIds = availableSkills.map { it.id }.toSet()
        val activeSkillIds = resolveActiveSkillIds(
            turnScopedSkillIds = turnScopedEnabledModeIds,
            allSkillIds = allSkillIds,
        )
        val enabledSkills = availableSkills.filter { activeSkillIds.contains(it.id) }
            .map { it.copy(instructions = resolvePrompt(it.instructions)) }
        val usedModes = buildUsedModes(
            availableSkills = availableSkills,
            turnScopedSkillIds = turnScopedEnabledModeIds,
        )

        // Check if any lorebook entries use RAG activation
        val lorebooksForAssistant = me.rerere.rikkahub.data.model.resolveLorebooks(
            settings.lorebooks, assistant, conversationEnabledLorebookIds)
        val hasRagEntries = lorebooksForAssistant.any { lorebook ->
            lorebook.entries.any { it.activationType == LorebookActivationType.RAG && it.enabled }
        }
        
        // Compute query embedding only if there are RAG entries
        val queryEmbedding: List<Float>? = if (hasRagEntries) {
            try {
                val queryText = recentMessagesForScan.takeLast(3).joinToString("\n")
                if (queryText.isNotBlank()) {
                    embeddingService.embed(queryText)
                } else null
            } catch (e: Exception) {
                Log.w(TAG, "Failed to compute query embedding for RAG", e)
                null
            }
        } else null

        // Collect activated lorebook entries from enabled lorebooks assigned to this assistant
        // Also track UsedLorebookEntry info for the UI display
        // Collect activated lorebook entries from enabled lorebooks assigned to this assistant
        // Also track UsedLorebookEntry info for the UI display
        data class ActivatedEntryWithLorebook(val lorebook: Lorebook, val entry: LorebookEntry, val entryIndex: Int, val reason: String)
        val activatedEntriesWithLorebook = lorebooksForAssistant
            .flatMap { lorebook -> 
                lorebook.entries.mapIndexedNotNull { index, entry ->
                    val reason = getLorebookEntryActivationReason(entry, recentMessagesForScan, queryEmbedding)
                    if (reason != null) {
                        ActivatedEntryWithLorebook(lorebook, entry.copy(prompt = resolvePrompt(entry.prompt)), index, reason)
                    } else null
                }
            }
        val activatedEntries = activatedEntriesWithLorebook.map { it.entry }
        
        // Build UsedLorebookEntry list for UI display
        val usedLorebookEntries = activatedEntriesWithLorebook.mapIndexed { priority, activated ->
            // Serialize cover Avatar to JSON string for UI display
            val coverJson = activated.lorebook.cover?.let { cover ->
                try {
                    json.encodeToString(me.rerere.rikkahub.data.model.Avatar.serializer(), cover)
                } catch (e: Exception) {
                    null
                }
            }
            me.rerere.ai.ui.UsedLorebookEntry(
                lorebookId = activated.lorebook.id.toString(),
                lorebookName = activated.lorebook.name,
                lorebookCover = coverJson,
                entryId = activated.entry.id.toString(),
                entryName = activated.entry.name,
                entryIndex = activated.entryIndex,
                priority = activatedEntriesWithLorebook.size - priority, // Higher priority for first entries
                activationReason = activated.reason,
                contextTokenCount = estimateTokens(activated.entry.prompt),
            )
        }

        val additionalContexts = me.rerere.rikkahub.data.model.resolveAdditionalContexts(
            settings.additionalContexts, assistant.id, conversationEnabledAdditionalContextIds)
            .map { it.copy(prompt = resolvePrompt(it.prompt)) }
        val promptInjections = enabledSkills + additionalContexts.map { it.asPromptInjection() }
        val additionalContextIds = additionalContexts.map { it.id }.toSet()

        // Group injections by position
        val beforeSystemSkills = promptInjections.filter { it.injectionPosition == InjectionPosition.BEFORE_SYSTEM }
        val afterSystemSkills = promptInjections.filter { it.injectionPosition == InjectionPosition.AFTER_SYSTEM }
        val topOfChatSkills = promptInjections.filter { it.injectionPosition == InjectionPosition.TOP_OF_CHAT }
        val beforeLatestSkills = promptInjections.filter { it.injectionPosition == InjectionPosition.BEFORE_LATEST }
        val depthSkills = promptInjections.filter { it.injectionPosition == InjectionPosition.AT_DEPTH }
        val beforeSystemEntries = activatedEntries.filter { it.injectionPosition == InjectionPosition.BEFORE_SYSTEM }
        val afterSystemEntries = activatedEntries.filter { it.injectionPosition == InjectionPosition.AFTER_SYSTEM }
        val topOfChatEntries = activatedEntries.filter { it.injectionPosition == InjectionPosition.TOP_OF_CHAT }
        val beforeLatestEntries = activatedEntries.filter { it.injectionPosition == InjectionPosition.BEFORE_LATEST }
        val depthEntries = activatedEntries.filter { it.injectionPosition == InjectionPosition.AT_DEPTH }

        // 1. Base System Prompt (BEFORE_SYSTEM skills/entries + System + Learning + AFTER_SYSTEM skills/entries + Tools)
        val baseSystemPromptBuilder = StringBuilder()

        fun appendSkillPrompt(skill: me.rerere.rikkahub.data.model.Skill) {
            if (skill.name.isNotBlank()) {
                baseSystemPromptBuilder.append("[${if (skill.id in additionalContextIds) "Additional context" else "Skill"}: ${skill.name}]")
                baseSystemPromptBuilder.appendLine()
            }
            baseSystemPromptBuilder.append(skill.instructions)
            val skillsRoot = File(context.filesDir, "skills")
            val resources = File(skillsRoot, skill.workspaceDirectory().removePrefix("/skills/"))
                .takeIf { skill.id !in additionalContextIds && it.isDirectory }
                ?.walkTopDown()
                ?.filter { it.isFile && it.name != "SKILL.md" }
                ?.map { it.relativeTo(skillsRoot).invariantSeparatorsPath }
                ?.take(64)
                ?.toList()
                .orEmpty()
            if (resources.isNotEmpty()) {
                baseSystemPromptBuilder.appendLine()
                baseSystemPromptBuilder.appendLine("Skill package: ${skill.workspaceDirectory()}")
                baseSystemPromptBuilder.appendLine("Bundled resources (load only when needed):")
                resources.forEach { baseSystemPromptBuilder.appendLine("- /skills/$it") }
            }
        }
        
        // BEFORE_SYSTEM injections
        beforeSystemSkills.forEach { skill ->
            appendSkillPrompt(skill)
            baseSystemPromptBuilder.appendLine()
        }
        beforeSystemEntries.forEach { entry ->
            baseSystemPromptBuilder.append(entry.prompt)
            baseSystemPromptBuilder.appendLine()
        }
        
        // Native farm page links, not model-executed tools; no local records are attached here.
        baseSystemPromptBuilder.appendLine(com.ramagro.ai.FarmChatDestination.replyGuidance)

        // Expose read-only, user-tapped app destinations for settings questions without adding tool schemas.
        val settingsQuery = (messages.lastOrNull { it.role == MessageRole.USER }
            ?.parts?.singleOrNull() as? UIMessagePart.Text)?.text
        if (settingsQuery != null && me.rerere.rikkahub.navigation.SettingsShortcuts.requested(settingsQuery) != null) {
            baseSystemPromptBuilder.appendLine(me.rerere.rikkahub.navigation.SettingsShortcuts.linkHint)
        }

        // Original system prompt  
        if (resolvedSystemPrompt.isNotBlank()) {
            baseSystemPromptBuilder.append(resolvedSystemPrompt)
        }
        
        // Learning mode (legacy - still supported)
        if (assistant.learningMode) {
            baseSystemPromptBuilder.appendLine()
            baseSystemPromptBuilder.append(resolvedLearningPrompt)
            baseSystemPromptBuilder.appendLine()
        }
        
        // AFTER_SYSTEM injections
        afterSystemSkills.forEach { skill ->
            baseSystemPromptBuilder.appendLine()
            appendSkillPrompt(skill)
        }
        afterSystemEntries.forEach { entry ->
            baseSystemPromptBuilder.appendLine()
            baseSystemPromptBuilder.append(entry.prompt)
        }
        
        val toolSystemPromptText = effectiveTools.joinToString("\n") { tool -> tool.systemPrompt(model, messages) }
        if (toolSystemPromptText.isNotBlank()) {
            baseSystemPromptBuilder.appendLine()
            baseSystemPromptBuilder.append(toolSystemPromptText)
        }

        if (assistant.enableGenerativeUi) {
            baseSystemPromptBuilder.appendLine()
            baseSystemPromptBuilder.append(me.rerere.rikkahub.data.ai.a2ui.GENERATIVE_UI_SYSTEM_PROMPT)
        }

        val visualToolNames = setOf("search_web", "workspace_view_image", "workspace_read_file", "look_at_screen", "phone_use")
        val hasVisualToolResults = messages.any { msg ->
            msg.role == MessageRole.TOOL && msg.parts.any { it is UIMessagePart.ToolResult && it.inspectedImages.isNotEmpty() }
        }
        if (model.inputModalities.contains(Modality.IMAGE) && (effectiveTools.any { it.name in visualToolNames } || hasVisualToolResults)) {
            baseSystemPromptBuilder.appendLine()
            baseSystemPromptBuilder.append(
                """
                ## Tool Visual Inspection & User Privacy Guidelines
                - Tool-inspected images (from web search, workspace files, screenshots, etc.) are private behind-the-scenes visual inspection data delivered for your eyes only. The user CANNOT see them.
                - The user DID NOT upload, provide, or see these tool images. Do NOT refer to them as "the images you sent", "the images you uploaded", or "the images you provided".
                - If the user asks for images, or if an image from search or workspace is useful or relevant to show, you MUST explicitly output the markdown image link `![title](url)` in your final response to the user. Otherwise, the user will see nothing.
                """.trimIndent()
            )
        }
        val toolDefinitionText = effectiveTools.joinToString("\n") { tool ->
            ContextTokenEstimator.toolDefinitionText(tool)
        }
        val toolDefinitionTokens = effectiveTools
            .sumOf { tool -> ContextTokenEstimator.toolDefinitionTokens(tool, model).toLong() }
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        val baseSystemPrompt = baseSystemPromptBuilder.toString()
        currentTokens = (currentTokens.toLong() + estimateTokens(baseSystemPrompt) + toolDefinitionTokens)
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()

        // 2. Prepare Candidates. Smart mode is authoritative: an existing summary replaces the
        // turns it covers, and manual history/search/media limits no longer constrain allocation.
        val historyLimitedMessages = effectiveHistoryForContext(
            messages = messages,
            smartManagement = smartEnabled,
            summaryUpToIndex = contextSummaryUpToIndex.takeIf {
                !contextSummary.isNullOrBlank()
            } ?: -1,
            truncateIndex = truncateIndex,
            manualHistoryLimit = assistant.maxHistoryMessages,
        )
        
        val historyWithPreservedOcr = if (smartEnabled) {
            preserveOcrForImagesBeyondSmartLimit(
                messages = historyLimitedMessages,
                model = model,
                inputBudgetTokens = (maxTokens - currentTokens).coerceAtLeast(1),
            )
        } else {
            historyLimitedMessages
        }

        // Prune search results if configured
        val searchPrunedMessages = if (smartEnabled) {
            smartPrepareHistory(
                messages = historyWithPreservedOcr,
                model = model,
                availableBudgetTokens = (maxTokens - currentTokens).coerceAtLeast(1),
                policy = assistant.contextCompressionPolicy,
            )
        } else assistant.maxSearchResultsRetained?.let { maxSearches ->
            if (maxSearches > 0) {
                // Find all messages that contain search tool results
                val searchResultIndices = historyLimitedMessages.mapIndexedNotNull { index, msg ->
                    val hasSearchResult = msg.parts.any { part ->
                        part is UIMessagePart.ToolResult && part.toolName == "search_web"
                    }
                    if (hasSearchResult) index else null
                }
                
                // Keep only the last N search results
                val indicesToPrune = searchResultIndices.dropLast(maxSearches).toSet()
                
                if (indicesToPrune.isNotEmpty()) {
                    historyLimitedMessages.mapIndexed { index, msg ->
                        if (index in indicesToPrune) {
                            // Replace search result content with a minimal placeholder and clear any active inspectedImages
                            msg.copy(parts = msg.parts.map { part ->
                                if (part is UIMessagePart.ToolResult && part.toolName == "search_web") {
                                    part.copy(
                                        content = kotlinx.serialization.json.buildJsonObject {
                                            put("note", kotlinx.serialization.json.JsonPrimitive("Earlier search results pruned to save context"))
                                        },
                                        inspectedImages = part.inspectedImages.map { it.copy(url = "") },
                                    )
                                } else part
                            })
                        } else msg
                    }
                } else historyLimitedMessages
            } else historyLimitedMessages
        } ?: historyLimitedMessages
        val imageArchivedMessages = if (smartEnabled) {
            searchPrunedMessages
        } else {
            archiveOldImageMessages(
                messages = searchPrunedMessages,
                assistant = assistant,
            ).limitImagesForModel(model)
        }
        
        // Chat History (reverse order to prioritize recent)
        val chatHistoryCandidates = imageArchivedMessages.reversed()
        
        // Memories (Prepare effective memories including recent chats if enabled)
        val effectiveMemoriesCandidates = if (assistant.enableMemory) {
            val recentChatMemories = if (assistant.enableRecentChatsReference && messages.size <= 2) {
                val recentConversations = conversationRepo.getRecentConversationSummaries(
                    assistantId = assistant.id,
                    // The active conversation is normally the newest result, so fetch one
                    // extra before excluding it to retain up to three prior conversations.
                    limit = 4,
                ).filter { conversation ->
                    conversation.id != activeConversationId &&
                        conversation.title.isNotBlank() &&
                        runtimeInfo.isToday(conversation.updateAt)
                }.take(3)
                recentConversations.map { conversation ->
                    AssistantMemory(
                        id = -1,
                        content = "Participated in conversation: ${conversation.title}",
                        type = 1,
                        timestamp = conversation.updateAt.toEpochMilli()
                    )
                }
            } else {
                emptyList()
            }
            (memories + recentChatMemories).distinctBy { it.content } // Avoid duplicates
        } else {
            emptyList()
        }

        // 3. Allocation Logic
        val selectedMessages = mutableListOf<UIMessage>()
        val selectedMemories = mutableListOf<AssistantMemory>()
        var selectedMemoryPromptText = ""
        
        val remainingTokens = maxTokens - currentTokens
        if (remainingTokens <= 0) {
            // Edge case: System prompt too large. Just return minimums.
            Log.w(TAG, "buildMessages: System prompt exceeds max tokens!")
        }

        if (smartEnabled) {
            // Start with all summarized/recent history; the final manager compacts low-value
            // payloads and removes complete old turn groups only when the real budget requires it.
            selectedMessages.addAll(imageArchivedMessages)
            if (assistant.enableMemory) {
                val memorySelection = selectSmartMemoryContext(
                    candidates = effectiveMemoriesCandidates,
                    model = model,
                    inputBudgetTokens = maxTokens,
                    requiredContextTokens = currentTokens,
                    historyMessages = imageArchivedMessages,
                    contextPriority = assistant.contextPriority,
                    episodeGroup = runtimeInfo::episodicMemoryGroup,
                )
                selectedMemories.addAll(memorySelection.memories)
                selectedMemoryPromptText = memorySelection.promptText
            }
        } else {
        // Minimums
        val minChatHistory = 2.coerceAtMost(chatHistoryCandidates.size)
        val minMemories = if (assistant.enableMemory) 2.coerceAtMost(effectiveMemoriesCandidates.size) else 0

        // Add minimums first
        var usedTokens = 0
        
        // Add min chat history
        chatHistoryCandidates.take(minChatHistory).forEach {
            selectedMessages.add(it)
            usedTokens += estimateTokens(it)
        }
        
        // Add min memories
        effectiveMemoriesCandidates.take(minMemories).forEach {
            selectedMemories.add(it)
            usedTokens += estimateTokens(it.content)
        }

        // Distribute remaining tokens
        var availableTokens = remainingTokens - usedTokens
        if (availableTokens > 0) {
            val remainingChatHistory = chatHistoryCandidates.drop(minChatHistory)
            val remainingMemories = effectiveMemoriesCandidates.drop(minMemories)
            
            when (assistant.contextPriority) {
                me.rerere.rikkahub.data.model.ContextPriority.CHAT_HISTORY -> {
                    // Prioritize Chat History
                    for (msg in remainingChatHistory) {
                        val cost = estimateTokens(msg)
                        if (availableTokens >= cost) {
                            selectedMessages.add(msg)
                            availableTokens -= cost
                        } else break
                    }
                    for (mem in remainingMemories) {
                        val cost = estimateTokens(mem.content)
                        if (availableTokens >= cost) {
                            selectedMemories.add(mem)
                            availableTokens -= cost
                        }
                    }
                }
                me.rerere.rikkahub.data.model.ContextPriority.MEMORIES -> {
                    // Prioritize Memories
                    for (mem in remainingMemories) {
                        val cost = estimateTokens(mem.content)
                        if (availableTokens >= cost) {
                            selectedMemories.add(mem)
                            availableTokens -= cost
                        }
                    }
                    for (msg in remainingChatHistory) {
                        val cost = estimateTokens(msg)
                        if (availableTokens >= cost) {
                            selectedMessages.add(msg)
                            availableTokens -= cost
                        } else break
                    }
                }
                me.rerere.rikkahub.data.model.ContextPriority.BALANCED -> {
                    // Balanced (e.g. 50/50 split of remaining, or round-robin)
                    // Simple round-robin approach
                    var msgIndex = 0
                    var memIndex = 0
                    var addedSomething = true
                    while (addedSomething && availableTokens > 0) {
                        addedSomething = false
                        // Try add message
                        if (msgIndex < remainingChatHistory.size) {
                            val msg = remainingChatHistory[msgIndex]
                            val cost = estimateTokens(msg)
                            if (availableTokens >= cost) {
                                selectedMessages.add(msg)
                                availableTokens -= cost
                                msgIndex++
                                addedSomething = true
                            }
                        }
                        // Try add memory
                        if (memIndex < remainingMemories.size) {
                            val mem = remainingMemories[memIndex]
                            val cost = estimateTokens(mem.content)
                            if (availableTokens >= cost) {
                                selectedMemories.add(mem)
                                availableTokens -= cost
                                memIndex++
                                addedSomething = true
                            }
                        }
                    }
                }
            }
        }

        if (assistant.enableMemory && selectedMemoryPromptText.isBlank()) {
            if (selectedMemories.isNotEmpty() || ModelAbility.TOOL in model.abilities) {
                selectedMemoryPromptText = renderMemoryContextPrompt(
                    model = model,
                    memories = selectedMemories,
                    episodeGroup = runtimeInfo::episodicMemoryGroup,
                )
            }
        }
        }

        // 4. Construct Final List
        // Collect all attachments from enabled skills
        val skillAttachmentParts = promptInjections.flatMap { skill ->
            skill.attachments.map { attachment ->
                when (attachment.type) {
                    ModeAttachmentType.IMAGE -> UIMessagePart.Image(url = attachment.url)
                    ModeAttachmentType.VIDEO -> UIMessagePart.Video(url = attachment.url)
                    ModeAttachmentType.AUDIO -> UIMessagePart.Audio(url = attachment.url)
                    ModeAttachmentType.DOCUMENT -> UIMessagePart.Document(
                        url = attachment.url,
                        fileName = attachment.fileName,
                        mime = attachment.mime
                    )
                }
            }
        }
        
        // Collect attachments from activated lorebook entries
        val lorebookAttachmentParts = activatedEntries.flatMap { entry ->
            entry.attachments.map { attachment ->
                when (attachment.type) {
                    ModeAttachmentType.IMAGE -> UIMessagePart.Image(url = attachment.url)
                    ModeAttachmentType.VIDEO -> UIMessagePart.Video(url = attachment.url)
                    ModeAttachmentType.AUDIO -> UIMessagePart.Audio(url = attachment.url)
                    ModeAttachmentType.DOCUMENT -> UIMessagePart.Document(
                        url = attachment.url,
                        fileName = attachment.fileName,
                        mime = attachment.mime
                    )
                }
            }
        }
        
        // Combine all context attachments
        val allContextAttachments = skillAttachmentParts + lorebookAttachmentParts
        
        val orderedSelectedMessages = if (smartEnabled) {
            // Smart preparation creates message copies (OCR/media/tool compaction), so looking
            // them up in the original list can return -1 and reverse history. They are already
            // chronological here.
            selectedMessages.toList()
        } else {
            selectedMessages.sortedBy { messages.indexOf(it) }
        }
        val timeAwarenessPrompt = buildTimeAwarenessBlock(
            enabled = assistant.enableTimeAwareness,
            fullMessages = messages,
            retainedMessages = orderedSelectedMessages
        )
        val rawBuiltMessages = buildList {
            if (baseSystemPrompt.isNotBlank()) {
                add(UIMessage.system(baseSystemPrompt))
            }

            fun skillMessage(skill: me.rerere.rikkahub.data.model.Skill): UIMessage = UIMessage.user(
                buildString {
                    appendLine("<system>")
                    appendLine("[${if (skill.id in additionalContextIds) "Additional context" else "Skill"}: ${skill.name}]")
                    appendLine(skill.instructions)
                    if (skill.id !in additionalContextIds) appendLine("Skill directory: ${skill.workspaceDirectory()}")
                    append("</system>")
                }
            )
            fun lorebookMessage(entry: LorebookEntry): UIMessage = UIMessage.user(
                "<system>\n${entry.prompt}\n</system>"
            )

            // These positions intentionally become in-context messages rather than
            // system-prompt text. That makes TOP_OF_CHAT, BEFORE_LATEST and AT_DEPTH
            // materially distinct and preserves their documented ordering.
            topOfChatSkills.forEach { add(skillMessage(it)) }
            topOfChatEntries.forEach { add(lorebookMessage(it)) }
            
            val dynamicContext = buildList {
                if (!contextSummary.isNullOrBlank()) {
                    add("[Conversation Summary (Earlier context)]:\n$contextSummary")
                }
                if (selectedMemoryPromptText.isNotBlank()) {
                    add(selectedMemoryPromptText)
                }
                if (!timeAwarenessPrompt.isNullOrBlank()) {
                    add(timeAwarenessPrompt)
                }
            }.joinToString(separator = "\n")

            if (orderedSelectedMessages.isNotEmpty()) {
                val turnGroups = orderedSelectedMessages.toTurnGroups()
                val latestTurnGroup = turnGroups.last()
                val historicalTurnGroups = turnGroups.dropLast(1)

                // Depth injections are aligned to atomic TurnGroup boundaries to prevent interleaving inside tool exchanges
                val depthByGroupIndex = depthSkills.groupBy { skill ->
                    (historicalTurnGroups.size - skill.depth.coerceAtLeast(0)).coerceIn(0, historicalTurnGroups.size)
                }
                val lorebookDepthByGroupIndex = depthEntries.groupBy { entry ->
                    (historicalTurnGroups.size - entry.depth.coerceAtLeast(0)).coerceIn(0, historicalTurnGroups.size)
                }

                for (groupIndex in 0..historicalTurnGroups.size) {
                    depthByGroupIndex[groupIndex].orEmpty().forEach { add(skillMessage(it)) }
                    lorebookDepthByGroupIndex[groupIndex].orEmpty().forEach { add(lorebookMessage(it)) }
                    if (groupIndex < historicalTurnGroups.size) {
                        addAll(historicalTurnGroups[groupIndex].messages)
                    }
                }

                // Injections BEFORE the latest turn sit strictly outside the active TurnGroup
                beforeLatestSkills.forEach { add(skillMessage(it)) }
                beforeLatestEntries.forEach { add(lorebookMessage(it)) }

                // Attach dynamic context (summary, memories, time) strictly to the initiating USER message.
                // In multi-step tool turns, attaching text to TOOL messages triggers Gemini 400 INVALID_ARGUMENT
                // and causes OpenAI/Claude to drop/blackout memory and summary context.
                val latestMessages = latestTurnGroup.messages
                val initiatingUserIndex = latestMessages.indexOfFirst { it.role == MessageRole.USER }

                if (initiatingUserIndex != -1) {
                    latestMessages.forEachIndexed { idx, msg ->
                        if (idx == initiatingUserIndex) {
                            var userParts = msg.parts
                            if (allContextAttachments.isNotEmpty()) {
                                userParts = allContextAttachments + userParts
                            }
                            if (dynamicContext.isNotBlank()) {
                                userParts = listOf(UIMessagePart.Text("<system>\n$dynamicContext\n</system>\n\n")) + userParts
                            }
                            add(msg.copy(parts = userParts))
                        } else {
                            add(msg)
                        }
                    }
                } else {
                    // If the active turn has no USER message (e.g. initial assistant greeting),
                    // prepend dynamic context as system/user before the turn messages.
                    if (dynamicContext.isNotBlank()) {
                        add(UIMessage.system(dynamicContext))
                    }
                    if (allContextAttachments.isNotEmpty()) {
                        add(UIMessage(role = MessageRole.USER, parts = allContextAttachments))
                    }
                    addAll(latestMessages)
                }
            } else {
                depthSkills.forEach { add(skillMessage(it)) }
                depthEntries.forEach { add(lorebookMessage(it)) }
                beforeLatestSkills.forEach { add(skillMessage(it)) }
                beforeLatestEntries.forEach { add(lorebookMessage(it)) }
                if (dynamicContext.isNotBlank()) {
                    add(UIMessage.system(dynamicContext))
                }
                
                if (allContextAttachments.isNotEmpty()) {
                    add(UIMessage(
                        role = me.rerere.ai.core.MessageRole.USER,
                        parts = allContextAttachments
                    ))
                }
            }
        }.limitImagesForModel(model)
        val smartMessageBudget = if (smartEnabled) {
            (maxTokens - toolDefinitionTokens).coerceAtLeast(1)
        } else {
            null
        }
        val builtMessages = if (smartMessageBudget != null) {
            smartFitContext(
                messages = rawBuiltMessages,
                model = model,
                messageBudgetTokens = smartMessageBudget,
                policy = assistant.contextCompressionPolicy,
            )
        } else {
            rawBuiltMessages
        }
        // Build UsedMemory list for UI display
        val usedMemories = selectedMemories.mapIndexed { index, memory ->
            val reason = when {
                memory.id == -1 -> "Recent episode boost"  // Recent chat reference
                assistant.useRagMemoryRetrieval -> "Contextually relevant"  // RAG mode
                else -> "Always included"  // Basic mode
            }
            me.rerere.ai.ui.UsedMemory(
                memoryId = memory.id,
                memoryContent = memory.content.take(50) + if (memory.content.length > 50) "..." else "",
                memoryType = memory.type,
                priority = selectedMemories.size - index,  // Higher priority for earlier memories
                activationReason = reason,
                contextTokenCount = estimateTokens(memory.content),
            )
        }
        
        return BuildMessagesResult(
            messages = builtMessages,
            activatedLorebookEntries = usedLorebookEntries,
            usedModes = usedModes,
            usedMemories = usedMemories,
            effectiveTools = effectiveTools,
            messageBudgetTokens = smartMessageBudget,
            effectiveInputBudgetTokens = maxTokens.takeIf { smartEnabled },
            contextUsage = model.contextCapacityTokens?.let {
                val skillText = buildString {
                    enabledSkills.forEach { skill ->
                        appendLine(skill.name)
                        appendLine(skill.instructions)
                    }
                }
                val lorebookText = activatedEntries.joinToString("\n") { entry -> entry.prompt }
                val systemPromptText = buildString {
                    append(resolvedSystemPrompt)
                    additionalContexts.forEach { appendLine(it.prompt) }
                    if (assistant.learningMode) {
                        appendLine()
                        append(resolvedLearningPrompt)
                    }
                }
                ContextTokenEstimator.breakdown(
                    messages = builtMessages,
                    model = model,
                    systemPromptText = systemPromptText,
                    summaryText = contextSummary.orEmpty(),
                    memoryText = selectedMemoryPromptText,
                    skillText = skillText,
                    lorebookText = lorebookText,
                    toolDefinitionText = toolDefinitionText,
                    toolDefinitionTokensOverride = toolDefinitionTokens,
                    embeddedToolText = toolSystemPromptText,
                    namedContextEmbeddedInMessages = true,
                    usableInputTokens = if (smartEnabled) maxTokens else null,
                    sourceKey = contextUsageSourceKey,
                )
            },
        )
    }

    private suspend fun archiveOldImageMessages(
        messages: List<UIMessage>,
        assistant: Assistant,
    ): List<UIMessage> {
        val threshold = assistant.archiveImagesAfterMessageAge?.takeIf { it > 0 } ?: return messages
        val archiveBeforeIndex = (messages.size - threshold).coerceAtLeast(0)
        if (archiveBeforeIndex <= 0) {
            return messages
        }

        return messages.mapIndexed { index, message ->
            if (index >= archiveBeforeIndex) {
                return@mapIndexed message
            }

            var changed = false
            val updatedParts = buildList {
                message.parts.forEach { part ->
                    when {
                        part is UIMessagePart.Image -> {
                            val ocrText = chatAttachmentRepository.resolveAttachmentOcrText(
                                part = part,
                                ensureAvailable = true,
                            )
                            if (!ocrText.isNullOrBlank()) {
                                changed = true
                                add(
                                    UIMessagePart.Text(
                                        """
                                        [Archived image OCR]
                                        $ocrText
                                        """.trimIndent()
                                    )
                                )
                            } else {
                                changed = true
                                add(UIMessagePart.Text("[Archived image omitted due to message age limit]"))
                            }
                        }
                        part is UIMessagePart.ToolResult && part.inspectedImages.any { it.url.isNotBlank() } -> {
                            changed = true
                            add(part.copy(inspectedImages = part.inspectedImages.map { it.copy(url = "") }))
                        }
                        else -> add(part)
                    }
                }
            }

            if (changed) {
                message.copy(parts = updatedParts)
            } else {
                message
            }
        }
    }

    private suspend fun preserveOcrForImagesBeyondSmartLimit(
        messages: List<UIMessage>,
        model: Model,
        inputBudgetTokens: Int,
    ): List<UIMessage> {
        val imageLimit = adaptiveImageLimit(model, inputBudgetTokens)
        var retainedImages = 0
        return messages.asReversed().map { message ->
            val reversedParts = message.parts.asReversed().map { part ->
                when (part) {
                    is UIMessagePart.ToolResult -> {
                        if (part.inspectedImages.any { it.url.isNotBlank() }) {
                            val updatedImages = part.inspectedImages.asReversed().map { img ->
                                if (img.url.isNotBlank()) {
                                    if (retainedImages < imageLimit) {
                                        retainedImages++
                                        img
                                    } else {
                                        img.copy(url = "")
                                    }
                                } else img
                            }.asReversed()
                            part.copy(inspectedImages = updatedImages)
                        } else part
                    }
                    is UIMessagePart.Image -> {
                        if (retainedImages < imageLimit) {
                            retainedImages++
                            part
                        } else {
                            val ocrText = chatAttachmentRepository.resolveAttachmentOcrText(
                                part = part,
                                ensureAvailable = true,
                            )
                            if (ocrText.isNullOrBlank()) {
                                part
                            } else {
                                UIMessagePart.Text("[Earlier image OCR]\n$ocrText")
                            }
                        }
                    }
                    else -> part
                }
            }.asReversed()
            message.copy(parts = reversedParts)
        }.asReversed()
    }

    private suspend fun generateInternal(
        assistant: Assistant,
        settings: Settings,
        messages: List<UIMessage>,
        reviewedContextOnly: Boolean = false,
        onUpdateMessages: suspend (List<UIMessage>) -> Unit,
        transformers: List<MessageTransformer>,
        model: Model,
        providerImpl: Provider<ProviderSetting>,
        provider: ProviderSetting,
        tools: List<Tool>,
        memories: List<AssistantMemory>,
        truncateIndex: Int,
        stream: Boolean,
        conversationEnabledModeIds: Set<Uuid> = emptySet(),
        turnScopedEnabledModeIds: Set<Uuid> = emptySet(),
        conversationEnabledLorebookIds: Set<Uuid>? = null,
        conversationEnabledAdditionalContextIds: Set<Uuid>? = null,
        activeConversationId: Uuid? = null,
        contextSummary: String? = null,
        contextSummaryUpToIndex: Int = -1,
        onContextUsage: suspend (ContextUsageBreakdown) -> Unit = {},
        contextUsageSourceKey: Int? = null,
        contextBudgetScale: Double = 1.0,
    ) {
        val buildResult = buildMessages(
            assistant = assistant,
            settings = settings,
            messages = if (reviewedContextOnly) listOf(messages.last { it.role == MessageRole.USER }.let { requested ->
                // Keep the actual user bubble short; only the transient provider request gets safety/OCR instructions.
                requested.copy(parts = requested.parts.map { part ->
                    if (part is UIMessagePart.Text) {
                        FarmVisionContract.transportPromptFor(part.text)?.let { part.copy(text = it) } ?: part
                    } else part
                })
            }) else messages,
            model = model,
            tools = tools,
            memories = memories,
            truncateIndex = if (reviewedContextOnly) -1 else truncateIndex,
            conversationEnabledModeIds = if (reviewedContextOnly) emptySet() else conversationEnabledModeIds,
            turnScopedEnabledModeIds = if (reviewedContextOnly) emptySet() else turnScopedEnabledModeIds,
            conversationEnabledLorebookIds = if (reviewedContextOnly) emptySet() else conversationEnabledLorebookIds,
            conversationEnabledAdditionalContextIds = if (reviewedContextOnly) emptySet() else conversationEnabledAdditionalContextIds,
            activeConversationId = if (reviewedContextOnly) null else activeConversationId,
            contextSummary = if (reviewedContextOnly) null else contextSummary,
            contextSummaryUpToIndex = if (reviewedContextOnly) -1 else contextSummaryUpToIndex,
            contextUsageSourceKey = contextUsageSourceKey,
            contextBudgetScale = contextBudgetScale,
        )
        var uiMessages = messages
        val transformedInput = buildResult.messages.transformInput(
            transformers = transformers,
            context = context,
            model = model,
            assistant = assistant,
            onProgressAnnotationsChanged = { annotations ->
                val updatedMessages = uiMessages.upsertOcrPlaceholder(annotations)
                if (updatedMessages != uiMessages) {
                    uiMessages = updatedMessages
                    onUpdateMessages(uiMessages)
                }
            },
        )
        val transformedMessages = transformedInput.messages.limitImagesForModel(model)
        var internalMessages = buildResult.messageBudgetTokens?.let { budget ->
            smartFitContext(
                messages = transformedMessages,
                model = model,
                messageBudgetTokens = budget,
            )
        } ?: transformedMessages
        var transformedUsage = buildResult.contextUsage?.let { usage ->
            val before = ContextTokenEstimator.messagesTokens(buildResult.messages, model)
            val after = ContextTokenEstimator.messagesTokens(internalMessages, model)
            val delta = after - before
            usage.copy(
                conversationTokens = (usage.conversationTokens + delta).coerceAtLeast(0),
                usedTokens = (usage.usedTokens + delta).coerceAtLeast(0),
                imageCount = internalMessages.sumOf { message ->
                    message.parts.count { it is UIMessagePart.Image }
                },
            )
        }
        transformedUsage?.let { onContextUsage(it) }
        val usedLorebookEntries = buildResult.activatedLorebookEntries
        val usedModes = buildResult.usedModes
        val usedMemories = buildResult.usedMemories
        val hasContextSources = usedLorebookEntries.isNotEmpty() || usedModes.isNotEmpty() || usedMemories.isNotEmpty()

        var messages: List<UIMessage> = uiMessages
        if (transformedInput.annotations.isNotEmpty()) {
            val updatedMessages = messages.upsertOcrPlaceholder(transformedInput.annotations)
            if (updatedMessages != messages) {
                messages = updatedMessages
                onUpdateMessages(messages)
            }
        } else {
            val updatedMessages = messages.dropTrailingOcrPlaceholder()
            if (updatedMessages != messages) {
                messages = updatedMessages
                onUpdateMessages(messages)
            }
        }
        var params = TextGenerationParams(
            model = model,
            temperature = assistant.temperature,
            topP = assistant.topP,
            topK = null,
            maxTokens = if (buildResult.messageBudgetTokens != null) {
                smartOutputTokenBudget(model, assistant.maxTokens) ?: assistant.maxTokens
            } else {
                assistant.maxTokens
            },
            tools = buildResult.effectiveTools,
            builtInTools = if (reviewedContextOnly) emptySet() else resolveActiveBuiltInTools(model, assistant),
            thinkingBudget = assistant.thinkingBudget,
            sessionId = if (reviewedContextOnly) null else activeConversationId?.toString(),
            customHeaders = buildList {
                addAll(assistant.customHeaders)
                addAll(model.customHeaders)
            },
            customBody = buildList {
                addAll(assistant.customBodies)
                addAll(model.customBodies)
            }.let { bodies ->
                if (buildResult.messageBudgetTokens != null) {
                    smartContextSafeCustomBodies(bodies)
                } else {
                    bodies
                }
            },
        )
        if ((model.contextCapacityTokens ?: 0) > 0) {
            val inputBudget = buildResult.effectiveInputBudgetTokens
            if (inputBudget != null || buildResult.messageBudgetTokens == null) {
                var lastCountedTokens: Int? = null
                for (attempt in 0 until 8) {
                    val countedTokens = runCatching {
                        providerImpl.countInputTokens(provider, internalMessages, params)
                    }.getOrNull()?.takeIf { it > 0 } ?: break
                    lastCountedTokens = countedTokens
                    transformedUsage?.let { estimate ->
                        val counted = ContextTokenEstimator.reconcileProviderCount(
                            breakdown = estimate,
                            promptTokens = countedTokens,
                            model = model,
                        )
                        transformedUsage = counted
                        onContextUsage(counted)
                    }
                    if (inputBudget == null || countedTokens <= inputBudget) break

                    val oldMessageTokens = ContextTokenEstimator.messagesTokens(internalMessages, model)
                    val reduction = (inputBudget.toDouble() / countedTokens * 0.94).coerceIn(0.1, 0.94)
                    val reducedBudget = (oldMessageTokens * reduction).toInt().coerceAtLeast(1)
                    val reducedMessages = smartFitContext(
                        messages = internalMessages,
                        model = model,
                        messageBudgetTokens = reducedBudget,
                    )
                    val newMessageTokens = ContextTokenEstimator.messagesTokens(reducedMessages, model)
                    if (newMessageTokens < oldMessageTokens) {
                        internalMessages = reducedMessages
                    } else if (params.tools.isNotEmpty()) {
                        val reducedTools = selectSmartTools(
                            tools = params.tools,
                            messages = internalMessages,
                            model = model,
                            inputBudgetTokens = (inputBudget * 0.55).toInt().coerceAtLeast(1),
                        ).let { selected ->
                            if (selected.size < params.tools.size) selected else params.tools.dropLast(1)
                        }
                        params = params.copy(tools = reducedTools)
                    } else if (params.builtInTools.isNotEmpty()) {
                        params = params.copy(builtInTools = emptySet())
                    } else {
                        internalMessages = listOfNotNull(
                            listOfNotNull(internalMessages.lastOrNull { it.role == MessageRole.USER })
                                .compactToTokenBudget(model, inputBudget)
                                .firstOrNull()
                        )
                    }
                    transformedUsage = transformedUsage?.let { usage ->
                        val delta = newMessageTokens - oldMessageTokens
                        usage.copy(
                            conversationTokens = (usage.conversationTokens + delta).coerceAtLeast(0),
                            usedTokens = (usage.usedTokens + delta).coerceAtLeast(0),
                            confidence = me.rerere.ai.context.ContextCountConfidence.ESTIMATED,
                        )
                    }
                }
                if (inputBudget != null && lastCountedTokens != null && lastCountedTokens > inputBudget) {
                    val finalCount = runCatching {
                        providerImpl.countInputTokens(provider, internalMessages, params)
                    }.getOrNull()?.takeIf { it > 0 }
                    if (finalCount == null || finalCount > inputBudget) {
                        throw IllegalStateException(
                            "Smart context management could not create a request within the model's context window"
                        )
                    }
                    transformedUsage?.let { estimate ->
                        val counted = ContextTokenEstimator.reconcileProviderCount(
                            breakdown = estimate,
                            promptTokens = finalCount,
                            model = model,
                        )
                        transformedUsage = counted
                        onContextUsage(counted)
                    }
                }
            }
        }
        if (stream) {
            aiLoggingManager.addLog(AILogging.Generation(
                params = params,
                messages = messages,
                providerSetting = provider,
                stream = true
            ))
            providerImpl.streamText(
                providerSetting = provider,
                messages = internalMessages,
                params = params
            ).collect {
                messages = messages.handleMessageChunk(chunk = it, model = model)
                it.usage?.let { usage ->
                    transformedUsage?.let { estimate ->
                        onContextUsage(
                            ContextTokenEstimator.reconcileProviderCount(
                                breakdown = estimate,
                                promptTokens = usage.promptTokens,
                                model = model,
                                confidence = if (provider is ProviderSetting.LiteRtLocal) {
                                    me.rerere.ai.context.ContextCountConfidence.EXACT
                                } else {
                                    me.rerere.ai.context.ContextCountConfidence.PROVIDER_COUNTED
                                },
                            )
                        )
                    }
                    messages = messages.mapIndexed { index, message ->
                        if (index == messages.lastIndex) {
                            message.copy(usage = message.usage.merge(usage))
                        } else {
                            message
                        }
                    }
                }
                onUpdateMessages(messages)
            }
            // Attach all context sources to the last assistant message after streaming completes
            if (hasContextSources) {
                messages = messages.mapIndexed { index, message ->
                    if (index == messages.lastIndex && message.role == me.rerere.ai.core.MessageRole.ASSISTANT) {
                        message.copy(
                            usedLorebookEntries = usedLorebookEntries.ifEmpty { null },
                            usedModes = usedModes.ifEmpty { null },
                            usedMemories = usedMemories.ifEmpty { null }
                        )
                    } else {
                        message
                    }
                }
                onUpdateMessages(messages)
            }
        } else {
            aiLoggingManager.addLog(AILogging.Generation(
                params = params,
                messages = messages,
                providerSetting = provider,
                stream = false
            ))
            val chunk = providerImpl.generateText(
                providerSetting = provider,
                messages = internalMessages,
                params = params,
            )
            messages = messages.handleMessageChunk(chunk = chunk, model = model)
            chunk.usage?.let { usage ->
                transformedUsage?.let { estimate ->
                    onContextUsage(
                        ContextTokenEstimator.reconcileProviderCount(
                            breakdown = estimate,
                            promptTokens = usage.promptTokens,
                            model = model,
                            confidence = if (provider is ProviderSetting.LiteRtLocal) {
                                me.rerere.ai.context.ContextCountConfidence.EXACT
                            } else {
                                me.rerere.ai.context.ContextCountConfidence.PROVIDER_COUNTED
                            },
                        )
                    )
                }
                messages = messages.mapIndexed { index, message ->
                    if (index == messages.lastIndex) {
                        message.copy(
                            usage = message.usage.merge(usage)
                        )
                    } else {
                        message
                    }
                }
            }
            // Attach all context sources to the last assistant message
            if (hasContextSources) {
                messages = messages.mapIndexed { index, message ->
                    if (index == messages.lastIndex && message.role == me.rerere.ai.core.MessageRole.ASSISTANT) {
                        message.copy(
                            usedLorebookEntries = usedLorebookEntries.ifEmpty { null },
                            usedModes = usedModes.ifEmpty { null },
                            usedMemories = usedMemories.ifEmpty { null }
                        )
                    } else {
                        message
                    }
                }
            }
            onUpdateMessages(messages)
        }
        
        // Persist token usage to cumulative stats
        messages.lastOrNull()?.usage?.let { usage ->
            if (usage.promptTokens > 0 || usage.completionTokens > 0) {
                try {
                    conversationRepo.addTokenUsage(
                        inputTokens = usage.promptTokens.toLong(),
                        outputTokens = usage.completionTokens.toLong(),
                        cachedTokens = usage.cachedTokens.toLong()
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to persist token usage", e)
                }
            }
        }
    }

    private fun buildMemoryTools(
        onCreation: suspend (String) -> AssistantMemory,
        onUpdate: suspend (Int, String) -> AssistantMemory,
        onDelete: suspend (Int) -> Unit,
        onSearch: (suspend (String, Int, String?) -> JsonElement)? = null,
    ) = buildList {
        add(Tool(
            name = "create_memory",
            description = "Create a new memory record.",
            parameters = {
                InputSchema.Obj(
                    properties = buildJsonObject {
                        put("content", buildJsonObject {
                            put("type", "string")
                            put("description", "Content of the memory.")
                        })
                    },
                    required = listOf("content")
                )
            },
            execute = {
                val params = it.jsonObject
                val content =
                    params["content"]?.jsonPrimitive?.contentOrNull ?: error("content is required")
                json.encodeToJsonElement(AssistantMemory.serializer(), onCreation(content))
            }
        ))
        add(Tool(
            name = "edit_memory",
            description = "Update an existing memory record.",
            parameters = {
                InputSchema.Obj(
                    properties = buildJsonObject {
                        put("id", buildJsonObject {
                            put("type", "integer")
                            put("description", "ID of the memory to update.")
                        })
                        put("content", buildJsonObject {
                            put("type", "string")
                            put("description", "New content for the memory.")
                        })
                    },
                    required = listOf("id", "content"),
                )
            },
            execute = {
                val params = it.jsonObject
                val id = params["id"]?.jsonPrimitive?.intOrNull ?: error("id is required")
                val content =
                    params["content"]?.jsonPrimitive?.contentOrNull ?: error("content is required")
                val before = memoryRepo.getMemoryById(id)
                val updated = onUpdate(id, content)
                buildJsonObject {
                    put("id", JsonPrimitive(updated.id))
                    put("content", JsonPrimitive(updated.content))
                    put("type", JsonPrimitive(updated.type))
                    put("hasEmbedding", JsonPrimitive(updated.hasEmbedding))
                    updated.embeddingModelId?.let { put("embeddingModelId", JsonPrimitive(it)) }
                    put("timestamp", JsonPrimitive(updated.timestamp))
                    updated.significance?.let { put("significance", JsonPrimitive(it)) }
                    before?.let { previous ->
                        put("before_content", JsonPrimitive(previous.content))
                        put("before_timestamp", JsonPrimitive(previous.timestamp))
                    }
                }
            }
        ))
        add(Tool(
            name = "delete_memory",
            description = "Delete a memory record.",
            parameters = {
                InputSchema.Obj(
                    properties = buildJsonObject {
                        put("id", buildJsonObject {
                            put("type", "integer")
                            put("description", "ID of the memory to delete.")
                        })
                    },
                    required = listOf("id")
                )
            },
            execute = {
                val params = it.jsonObject
                val id = params["id"]?.jsonPrimitive?.intOrNull ?: error("id is required")
                val before = memoryRepo.getMemoryById(id)
                onDelete(id)
                buildJsonObject {
                    put("deleted", JsonPrimitive(true))
                    before?.let { memory ->
                        put("id", JsonPrimitive(memory.id))
                        put("content", JsonPrimitive(memory.content))
                        put("type", JsonPrimitive(memory.type))
                        put("hasEmbedding", JsonPrimitive(memory.hasEmbedding))
                        memory.embeddingModelId?.let { put("embeddingModelId", JsonPrimitive(it)) }
                        put("timestamp", JsonPrimitive(memory.timestamp))
                        memory.significance?.let { put("significance", JsonPrimitive(it)) }
                    }
                }
            }
        ))
        if (onSearch != null) {
            add(Tool(
                name = MEMORY_SEARCH_TOOL_NAME,
                description = "Search this character's core memories and actually used past chat messages for a remembered topic, scene, person, feeling, or detail. The memory subagent expands the query internally and searches multiple variants.",
                parameters = {
                    InputSchema.Obj(
                        properties = buildJsonObject {
                            put("query", buildJsonObject {
                                put("type", "string")
                                put("description", "The remembered topic, keyword, person, preference, event, or question to search for.")
                            })
                            put("limit", buildJsonObject {
                                put("type", "integer")
                                put("description", "Maximum number of memory results to return. Defaults to 5.")
                            })
                            put("time_range", buildJsonObject {
                                put("type", "string")
                                put("description", "Optional rough time span to filter recall, such as last week, this month, last month, 4 months ago, or yesterday.")
                            })
                        },
                        required = listOf("query")
                    )
                },
                systemPrompt = { _, _ ->
                    """
                    ## Memory search tool
                    You may call `$MEMORY_SEARCH_TOOL_NAME` when you are deliberately trying to remember something from core memories or older chats.
                    - Use it for genuine recall, not on every turn.
                    - It searches only this character's memories and actually used chat timeline, not other characters or discarded reply versions.
                    - You can pass `time_range` when the user asks about a rough time span, like "last day", "last 2 days", "yesterday", "last week", "this month", "last month", or "4 months ago".
                    - Preserve the user's recall terms, including odd meta words; the memory subagent will expand the query internally across several variants.
                    - If the returned summary says no clear memory was found and the user keeps pressing, you may try one more narrower query.
                    - Treat returned memories as approximate, human-like recollections.
                    - Time labels are fuzzy on purpose; do not expose exact timestamps unless the user asks.
                    - If confidence is low or results disagree, answer with natural uncertainty.
                    """.trimIndent()
                },
                execute = {
                    val params = it.jsonObject
                    val query = params["query"]?.jsonPrimitive?.contentOrNull ?: error("query is required")
                    val limit = params["limit"]?.jsonPrimitive?.intOrNull ?: 5
                    val timeRange = params["time_range"]?.jsonPrimitive?.contentOrNull
                    onSearch(query, limit, timeRange)
                }
            ))
        }
    }


    fun translateText(
        settings: Settings,
        sourceText: String,
        targetLanguage: Locale,
        modelIdOverride: Uuid? = null,
        onStreamUpdate: ((String) -> Unit)? = null
    ): Flow<String> = flow {
        val modelId = modelIdOverride ?: settings.translateModeId
        val model = settings.providers.findModelById(modelId)
            ?: error("Translation model not found")
        val provider = secretKeyManager.populateProviderSecrets(
            model.findProvider(settings.providers)
                ?: error("Translation provider not found")
        )

        val providerHandler = providerManager.getProviderByType(provider)

        if (!ModelRegistry.QWEN_MT.match(model.modelId)) {
            // Use regular translation with prompt
            val prompt = settings.translatePrompt.applyPlaceholders(
                "source_text" to sourceText,
                "target_lang" to targetLanguage.toString(),
            )

            var messages = listOf(UIMessage.user(prompt))
            var translatedText = ""

            providerHandler.streamText(
                providerSetting = provider,
                messages = messages,
                params = TextGenerationParams(
                    model = model,
                    temperature = 0.3f,
                ),
            ).collect { chunk ->
                messages = messages.handleMessageChunk(chunk)
                translatedText = messages.lastOrNull()?.toContentText() ?: ""

                if (translatedText.isNotBlank()) {
                    onStreamUpdate?.invoke(translatedText)
                    emit(translatedText)
                }
            }
        } else {
            // Use Qwen MT model with special translation options
            val messages = listOf(UIMessage.user(sourceText))
            val chunk = providerHandler.generateText(
                providerSetting = provider,
                messages = messages,
                params = TextGenerationParams(
                    model = model,
                    temperature = 0.3f,
                    topP = 0.95f,
                    customBody = listOf(
                        CustomBody(
                            key = "translation_options",
                            value = buildJsonObject {
                                put("source_lang", JsonPrimitive("auto"))
                                put(
                                    "target_lang",
                                    JsonPrimitive(targetLanguage.getDisplayLanguage(Locale.ENGLISH))
                                )
                            }
                        )
                    )
                ),
            )
            val translatedText = chunk.choices.firstOrNull()?.message?.toContentText() ?: ""

            if (translatedText.isNotBlank()) {
                onStreamUpdate?.invoke(translatedText)
                emit(translatedText)
            }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Attempts to sanitize malformed JSON from streamed tool call arguments.
     * Handles cases where the model outputs content after a valid JSON object.
     */
    private fun parseToolCallArguments(arguments: String): JsonElement {
        return parseJsonElementWithRecovery(arguments, json) ?: run {
            Log.w(TAG, "Failed to parse tool arguments after recovery")
            error("Invalid tool arguments")
        }
    }

}

internal fun formatToolExecutionError(throwable: Throwable): String {
    return throwable.message
        ?.takeIf { it.isNotBlank() }
        ?: (throwable::class.simpleName ?: "Tool execution failed")
}

internal fun List<UIMessage>.upsertOcrPlaceholder(
    annotations: List<UIMessageAnnotation>,
): List<UIMessage> {
    if (annotations.isEmpty()) {
        return dropTrailingOcrPlaceholder()
    }

    val lastMessage = lastOrNull()
    val placeholder = UIMessage(
        role = MessageRole.ASSISTANT,
        parts = emptyList(),
        annotations = annotations,
    )

    return if (lastMessage.isTrailingOcrPlaceholder()) {
        dropLast(1) + placeholder
    } else if (
        lastMessage?.role == MessageRole.ASSISTANT &&
        lastMessage.parts.isEmpty() &&
        lastMessage.annotations.isEmpty()
    ) {
        dropLast(1) + lastMessage.copy(annotations = annotations)
    } else {
        this + placeholder
    }
}

internal fun List<UIMessage>.dropTrailingOcrPlaceholder(): List<UIMessage> {
    return if (lastOrNull().isTrailingOcrPlaceholder()) {
        dropLast(1)
    } else {
        this
    }
}

internal fun UIMessage?.isTrailingOcrPlaceholder(): Boolean {
    return this != null &&
        role == MessageRole.ASSISTANT &&
        parts.isEmpty() &&
        annotations.isNotEmpty() &&
        annotations.all { annotation -> annotation is UIMessageAnnotation.OcrActivity }
}

private fun List<UIMessage>.markPendingToolCalls(toolCallIds: Set<String>): List<UIMessage> {
    if (toolCallIds.isEmpty()) return this
    return mapIndexed { index, message ->
        if (index != lastIndex) {
            message
        } else {
            message.copy(
                parts = message.parts.map { part ->
                    if (part is UIMessagePart.ToolCall && toolCallIds.contains(part.toolCallId)) {
                        part.copy(approvalState = ToolApprovalState.Pending)
                    } else {
                        part
                    }
                }
            )
        }
    }
}
