package me.rerere.rikkahub.data.ai

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import me.rerere.rikkahub.data.db.dao.MemoryDAO
import me.rerere.rikkahub.data.ai.tools.buildFetchRangeTool
import me.rerere.rikkahub.data.ai.tools.buildFetchTurnTool
import me.rerere.rikkahub.data.ai.tools.buildListConversationsTool
import me.rerere.rikkahub.data.ai.tools.buildSearchConversationsTool
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.Tool
import me.rerere.ai.core.ToolApprovalMode
import me.rerere.ai.core.merge
import me.rerere.ai.context.ContextMapCategory
import me.rerere.ai.context.ContextMapEntry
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
import me.rerere.ai.ui.canonicalTurnNo
import me.rerere.ai.ui.currentVersionMessagesIncludingDeleted
import me.rerere.ai.ui.UIMessageAnnotation
import me.rerere.ai.ui.ToolApprovalState
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.handleMessageChunk
import me.rerere.ai.ui.limitContext
import me.rerere.ai.ui.toTurnGroups
import me.rerere.ai.ui.truncate
import me.rerere.ai.ui.stripEphemeralToolImagePayloads
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_IN_WORLD_ARTIFACTS_PROMPT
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
import me.rerere.rikkahub.data.model.hasManualSkillSelectionOverride
import me.rerere.rikkahub.data.model.withoutSkillSelectionOverride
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
import me.rerere.rikkahub.data.repository.resolveMemoryProvenance
import me.rerere.rikkahub.utils.applyPlaceholders
import me.rerere.rikkahub.utils.SkillExportImport
import java.io.File
import java.util.Locale
import kotlin.uuid.Uuid

private const val TAG = "GenerationHandler"
private const val SKILL_MANAGEMENT_TOOL_NAME = "manage_skills"
internal const val MEMORY_SEARCH_TOOL_NAME = "search_memory"
private const val MAX_POINTER_BATCH_SIZE = 25
private const val MAX_POINTER_RESPONSE_CHARS = 16_000
private const val POINTER_ENVELOPE_RESERVE_CHARS = 400
private const val MAX_IGNORED_INVALID_INPUTS = 10
private const val MAX_INVALID_INPUT_CHARS = 40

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
private const val SKILL_REASON_ALWAYS = "Always enabled"
private const val SKILL_REASON_ASSISTANT = "Assistant default"
private const val SKILL_REASON_CONVERSATION = "Conversation override"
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

internal fun resolveManualSkillIds(
    assistantDefaultSkillIds: Set<Uuid>,
    conversationSkillIds: Set<Uuid>,
    allSkillIds: Set<Uuid>,
): Set<Uuid> {
    val baseSkillIds = if (conversationSkillIds.hasManualSkillSelectionOverride() || conversationSkillIds.isNotEmpty()) {
        conversationSkillIds.withoutSkillSelectionOverride()
    } else {
        assistantDefaultSkillIds
    }
    return baseSkillIds.intersect(allSkillIds)
}

internal fun resolveActiveSkillIds(
    assistantDefaultSkillIds: Set<Uuid>,
    conversationSkillIds: Set<Uuid>,
    turnScopedSkillIds: Set<Uuid>,
    allSkillIds: Set<Uuid>,
    alwaysEnabledSkillIds: Set<Uuid> = emptySet(),
): Set<Uuid> {
    val defaultEnabledSkillIds = if (conversationSkillIds.hasManualSkillSelectionOverride()) {
        emptySet()
    } else {
        alwaysEnabledSkillIds
    }
    return (
        resolveManualSkillIds(
            assistantDefaultSkillIds = assistantDefaultSkillIds,
            conversationSkillIds = conversationSkillIds,
            allSkillIds = allSkillIds,
        ) + turnScopedSkillIds + defaultEnabledSkillIds
        ).intersect(allSkillIds)
}

internal fun buildSkillToolState(
    skills: List<me.rerere.rikkahub.data.model.Skill>,
    assistantId: Uuid,
    assistantDefaultSkillIds: Set<Uuid>,
    conversationSkillIds: Set<Uuid>,
    turnScopedSkillIds: Set<Uuid>,
): SkillToolState {
    val usableSkills = skills.filter { skill ->
        skill.instructions.isNotBlank() && skill.isAvailableForAssistant(assistantId)
    }
    val allSkillIds = usableSkills.map { it.id }.toSet()
    val alwaysEnabledSkillIds = usableSkills.filter { it.alwaysEnabled }.map { it.id }.toSet()
    val activeSkillIds = resolveActiveSkillIds(
        assistantDefaultSkillIds = assistantDefaultSkillIds,
        conversationSkillIds = conversationSkillIds,
        turnScopedSkillIds = turnScopedSkillIds,
        allSkillIds = allSkillIds,
        alwaysEnabledSkillIds = alwaysEnabledSkillIds,
    )
    val toggleableSkills = usableSkills.filterNot { it.disableModelInvocation }
    val autonomousSkills = toggleableSkills.filter { skill ->
        skill.canActivateAutonomously(assistantId)
    }

    return SkillToolState(
        activeSkills = autonomousSkills.filter { skill -> activeSkillIds.contains(skill.id) },
        availableSkills = autonomousSkills.filterNot { skill -> activeSkillIds.contains(skill.id) },
        blockedSkills = toggleableSkills.filterNot { skill -> skill.canActivateAutonomously(assistantId) },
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
    assistantDefaultSkillIds: Set<Uuid>,
    conversationSkillIds: Set<Uuid>,
    turnScopedSkillIds: Set<Uuid>,
    alwaysEnabledSkillIds: Set<Uuid> = availableSkills.filter { it.alwaysEnabled }.map { it.id }.toSet(),
): List<me.rerere.ai.ui.UsedMode> {
    val allSkillIds = availableSkills.map { it.id }.toSet()
    val activeSkillIds = resolveActiveSkillIds(
        assistantDefaultSkillIds = assistantDefaultSkillIds,
        conversationSkillIds = conversationSkillIds,
        turnScopedSkillIds = turnScopedSkillIds,
        allSkillIds = allSkillIds,
        alwaysEnabledSkillIds = alwaysEnabledSkillIds,
    )
    val enabledSkills = availableSkills.filter { skill ->
        activeSkillIds.contains(skill.id)
    }

    return enabledSkills.mapIndexed { index, skill ->
        val reason = when {
            skill.alwaysEnabled -> SKILL_REASON_ALWAYS
            turnScopedSkillIds.contains(skill.id) -> SKILL_REASON_TURN
            conversationSkillIds.contains(skill.id) -> SKILL_REASON_CONVERSATION
            else -> SKILL_REASON_ASSISTANT
        }
        me.rerere.ai.ui.UsedMode(
            modeId = skill.id.toString(),
            modeName = skill.name,
            modeIcon = skill.icon,
            priority = enabledSkills.size - index,
            activationReason = reason,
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

data class QuickAskIsolationOptions(
    val allowMemoryTools: Boolean = true,
    val allowMemoryWriteTools: Boolean = true,
    val allowSkillTool: Boolean = true,
    val allowGlobalPromptInjections: Boolean = true,
)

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
    private val memoryDAO: MemoryDAO? = null,
    private val memorySummaryService: MemorySummaryService? = null,
    private val studioHubRepository: me.rerere.rikkahub.data.repository.StudioHubRepository? = null,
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
        enabledInstructionIds: Set<Uuid>? = null,
        enabledAdditionalContextIds: Set<Uuid>? = null,
        activeConversationId: Uuid? = null,
        contextSummary: String? = null,
        contextSummaryUpToIndex: Int = -1,
        toolCallRetentionEnabled: Boolean? = null,
        toolCallRetentionMessages: Int? = null,
        onContextUsage: suspend (ContextUsageBreakdown) -> Unit = {},
        contextUsageSourceKey: Int? = null,
        contextBudgetScale: Double = 1.0,
        quickAskIsolation: QuickAskIsolationOptions? = null,
    ): Flow<GenerationChunk> = channelFlow {
        // Older app-created skills predate package storage. Materialize their
        // canonical SKILL.md before a workspace starts so resource paths in the
        // prompt always point to a real package.
        settings.skills.forEach { skill ->
            runCatching { SkillExportImport.ensureManagedSkillPackage(context, skill) }
                .onFailure { Log.w(TAG, "Could not sync skill package ${skill.name}", it) }
        }
        val provider = secretKeyManager.populateProviderSecrets(
            model.findProvider(settings.providers) ?: error("Provider not found")
        )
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
                Log.i(TAG, "generateInternal: build tools($assistant)")
                // Add memory tools if memory is enabled for this assistant
                if (assistant.enableMemory && quickAskIsolation?.allowMemoryTools != false) {
                    val enableSummaryTools = assistant.enableMemorySummary && memoryDAO != null && memorySummaryService != null
                    buildMemoryTools(
                        assistantId = assistant.id.toString(),
                        enableSummaryTools = enableSummaryTools,
                        allowWriteTools = quickAskIsolation?.allowMemoryWriteTools != false,
                        memoryDAO = memoryDAO,
                        memorySummaryService = memorySummaryService,
                        onCreation = { content ->
                            val sourceConversationId = activeConversationId?.toString()
                            val sourceMessageId = messages.lastOrNull { it.role == MessageRole.USER }?.id?.toString()
                                ?: messages.lastOrNull()?.id?.toString()
                            memoryRepo.addMemory(
                                assistantId = assistant.id.toString(),
                                content = content,
                                conversationId = sourceConversationId,
                                messageId = sourceMessageId,
                            )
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
                if (quickAskIsolation?.allowSkillTool != false) {
                    val assistantDefaultSkillIds = assistant.enabledSkillIds.intersect(allSkillIds)
                    val conversationSkillIds = enabledModeIds
                    createSkillManagementTool(
                        state = buildSkillToolState(
                            skills = settings.skills,
                            assistantId = assistant.id,
                            assistantDefaultSkillIds = assistantDefaultSkillIds,
                            conversationSkillIds = conversationSkillIds,
                            turnScopedSkillIds = currentTurnScopedSkillIds,
                        ),
                        currentTurnScopedSkillIds = currentTurnScopedSkillIds,
                        automaticInvocationEnabled = assistant.enableAutomaticSkillInvocation &&
                            model.abilities.contains(ModelAbility.TOOL),
                        onUpdateTurnScopedSkillIds = { updatedIds ->
                            currentTurnScopedSkillIds = updatedIds.intersect(allSkillIds)
                        },
                    )?.let(this::add)
                }
                addAll(tools.map { tool ->
                    if (tool.name == "phone_use" && phoneUseRecoveryRequested) tool.copy(
                        systemPrompt = { model, history ->
                            tool.systemPrompt(model, history) + "\n" + PHONE_USE_CONTINUATION_PROMPT
                        },
                    ) else tool
                })
            }

            generateInternal(
                assistant = assistant,
                settings = settings,
                messages = messages,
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
                transformers = inputTransformers,
                model = model,
                providerImpl = providerImpl,
                provider = provider,
                tools = toolsInternal,
                memories = memories ?: emptyList(),
                truncateIndex = truncateIndex,
                stream = assistant.streamOutput,
                conversationEnabledModeIds = enabledModeIds,
                turnScopedEnabledModeIds = currentTurnScopedSkillIds,
                conversationEnabledLorebookIds = enabledLorebookIds,
                conversationEnabledInstructionIds = enabledInstructionIds,
                conversationEnabledAdditionalContextIds = enabledAdditionalContextIds,
                activeConversationId = activeConversationId,
                contextSummary = contextSummary,
                contextSummaryUpToIndex = contextSummaryUpToIndex,
                toolCallRetentionEnabled = toolCallRetentionEnabled,
                toolCallRetentionMessages = toolCallRetentionMessages,
                onContextUsage = onContextUsage,
                contextUsageSourceKey = contextUsageSourceKey,
                contextBudgetScale = contextBudgetScale,
                quickAskIsolation = quickAskIsolation,
            )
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
            send(GenerationChunk.Messages(messages))

            val toolCalls = messages.last().getToolCalls()
            if (toolCalls.isEmpty()) {
                if (!phoneUseRecoveryUsed && phoneUseNeedsCompletion(messages)) {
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
                        pendingToolCallIds += toolCall.toolCallId
                        return@runCatching
                    }
                    Log.i(TAG, "generateText: executing tool ${tool.name} with args: $args")
                    val result = tool.execute(args)
                    currentCoroutineContext().ensureActive()
                    results += UIMessagePart.ToolResult(
                        toolName = toolCall.toolName,
                        toolCallId = toolCall.toolCallId,
                        content = result,
                        arguments = args,
                        metadata = toolCall.metadata
                    )
                }.onFailure {
                    if (it is CancellationException) throw it
                    Log.e(TAG, "Tool execution failed: ${toolCall.toolName}", it)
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
                    messages = appendToolResultsAndInjectedImages(
                        messages,
                        results,
                        model,
                        maxBrowserScreenshots = settings.browserSettings.maxScreenshotsInContext,
                    )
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
            messages = appendToolResultsAndInjectedImages(
                messages,
                results,
                model,
                maxBrowserScreenshots = settings.browserSettings.maxScreenshotsInContext,
            )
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
        maxBrowserScreenshots: Int = 4,
    ): List<UIMessage> {
        val supportsVision = model.inputModalities.contains(Modality.IMAGE)
        val withA2uiMetadata = me.rerere.rikkahub.data.ai.a2ui.extractA2uiSurfacePayloads(results)
        val sanitizedResults = extractInjectedImagePayloads(withA2uiMetadata, supportsVision = supportsVision)
        return me.rerere.rikkahub.data.browser.ScreenshotBudget.apply(
            messages + UIMessage(
                role = MessageRole.TOOL,
                parts = sanitizedResults
            ),
            maxScreenshots = maxBrowserScreenshots,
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
        conversationEnabledInstructionIds: Set<Uuid>? = null,
        toolCallRetentionEnabled: Boolean? = null,
        toolCallRetentionMessages: Int? = null,
        conversationEnabledAdditionalContextIds: Set<Uuid>? = null,
        activeConversationId: Uuid? = null,
        contextSummary: String? = null,
        contextSummaryUpToIndex: Int = -1,
        contextUsageSourceKey: Int? = null,
        contextBudgetScale: Double = 1.0,
        quickAskIsolation: QuickAskIsolationOptions? = null,
    ): BuildMessagesResult {
        val resolvePrompt = promptPlaceholderResolver(context, settings, assistant, model)
        val resolvedSystemPrompt = resolvePrompt(assistant.systemPrompt)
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
                                Log.w(TAG, "Invalid regex in lorebook entry: $keyword", e)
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
                        Log.d(TAG, "RAG entry '${entry.name}' has no embedding, skipping")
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
                            Log.d(TAG, "RAG entry '${entry.name}' activated with similarity $similarity")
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
        val alwaysEnabledSkillIds = availableSkills.filter { it.alwaysEnabled }.map { it.id }.toSet()
        val assistantDefaultSkillIds = assistant.enabledSkillIds.intersect(allSkillIds)
        val activeSkillIds = resolveActiveSkillIds(
            assistantDefaultSkillIds = assistantDefaultSkillIds,
            conversationSkillIds = conversationEnabledModeIds,
            turnScopedSkillIds = turnScopedEnabledModeIds,
            allSkillIds = allSkillIds,
            alwaysEnabledSkillIds = alwaysEnabledSkillIds,
        )
        val enabledSkills = availableSkills.filter { activeSkillIds.contains(it.id) }
            .map { it.copy(instructions = resolvePrompt(it.instructions)) }
        val usedModes = buildUsedModes(
            availableSkills = availableSkills,
            assistantDefaultSkillIds = assistantDefaultSkillIds,
            conversationSkillIds = conversationEnabledModeIds,
            turnScopedSkillIds = turnScopedEnabledModeIds,
            alwaysEnabledSkillIds = alwaysEnabledSkillIds,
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
            emptyList(), assistant.id, conversationEnabledAdditionalContextIds)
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

        // 1. Base System Prompt (BEFORE_SYSTEM skills/entries + System + Learning + AFTER_SYSTEM skills/entries + Tools + Feature Prompts + Custom Instructions)
        val allowGlobalPromptInjections = quickAskIsolation?.allowGlobalPromptInjections != false
        val allowMemoryWritePrompt =
            quickAskIsolation?.allowMemoryTools != false &&
                quickAskIsolation?.allowMemoryWriteTools != false
        val skillsRoot = File(context.filesDir, "skills")
        val baseSystemPromptBuilder = StringBuilder()

        fun appendSkillPrompt(skill: me.rerere.rikkahub.data.model.Skill) {
            baseSystemPromptBuilder.append(formatSkillPromptText(skillsRoot, skill))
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
        
        // Original system prompt  
        if (resolvedSystemPrompt.isNotBlank()) {
            baseSystemPromptBuilder.append(resolvedSystemPrompt)
        }
        
        // Learning mode (legacy - still supported)
        if (allowGlobalPromptInjections && assistant.learningMode) {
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

        val hasVisualTool = effectiveTools.any { it.name in VISUAL_TOOL_NAMES }
        val hasVisualToolResults = messages.any { msg ->
            msg.role == MessageRole.TOOL && msg.parts.any { it is UIMessagePart.ToolResult && it.inspectedImages.isNotEmpty() }
        }
        val prePromptBundle = buildPromptInjectionBundle(
            assistant = assistant,
            settings = settings,
            model = model,
            rawMessages = messages,
            retainedMessages = messages,
            hasVisualTool = hasVisualTool,
            hasVisualToolResults = hasVisualToolResults,
            conversationEnabledInstructionIds = conversationEnabledInstructionIds,
            allowGlobalPromptInjections = allowGlobalPromptInjections,
            studioItems = studioHubRepository?.itemsFlow?.value.orEmpty(),
        )

        prePromptBundle.artifactsPromptText?.let {
            baseSystemPromptBuilder.appendLine()
            baseSystemPromptBuilder.append(it)
        }
        prePromptBundle.voiceMemosPromptText?.let {
            baseSystemPromptBuilder.appendLine()
            baseSystemPromptBuilder.append(it)
        }
        prePromptBundle.tmdbPromptText?.let {
            baseSystemPromptBuilder.appendLine()
            baseSystemPromptBuilder.append(it)
        }
        prePromptBundle.studioHubPromptText?.let {
            baseSystemPromptBuilder.appendLine()
            baseSystemPromptBuilder.append(it)
        }
        prePromptBundle.visualPrivacyPromptText?.let {
            baseSystemPromptBuilder.appendLine()
            baseSystemPromptBuilder.append(it)
        }
        if (prePromptBundle.customInstructionsText.isNotBlank()) {
            baseSystemPromptBuilder.appendLine()
            baseSystemPromptBuilder.append(prePromptBundle.customInstructionsText)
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
        val effectiveToolRetentionEnabled = toolCallRetentionEnabled ?: assistant.toolCallRetentionEnabled
        val effectiveToolRetentionMessages = (toolCallRetentionMessages ?: assistant.toolCallRetentionMessages).coerceAtLeast(0)
        val toolCallPrunedMessages = if (!effectiveToolRetentionEnabled) {
            searchPrunedMessages.map { msg ->
                val hasToolResult = msg.parts.any { it is UIMessagePart.ToolResult }
                if (hasToolResult) {
                    msg.copy(parts = msg.parts.map { part ->
                        if (part is UIMessagePart.ToolResult) {
                            part.copy(
                                content = kotlinx.serialization.json.buildJsonObject {
                                    put("note", kotlinx.serialization.json.JsonPrimitive("Tool output dropped to save context"))
                                },
                                inspectedImages = part.inspectedImages.map { it.copy(url = "") },
                            )
                        } else part
                    })
                } else msg
            }
        } else if (effectiveToolRetentionMessages > 0) {
            val cutoffIndex = (searchPrunedMessages.size - effectiveToolRetentionMessages).coerceAtLeast(0)
            searchPrunedMessages.mapIndexed { index, msg ->
                if (index < cutoffIndex && msg.parts.any { it is UIMessagePart.ToolResult }) {
                    msg.copy(parts = msg.parts.map { part ->
                        if (part is UIMessagePart.ToolResult) {
                            part.copy(
                                content = kotlinx.serialization.json.buildJsonObject {
                                    put("note", kotlinx.serialization.json.JsonPrimitive("Earlier tool output pruned to save context"))
                                },
                                inspectedImages = part.inspectedImages.map { it.copy(url = "") },
                            )
                        } else part
                    })
                } else msg
            }
        } else {
            searchPrunedMessages
        }
        val imageArchivedMessages = if (smartEnabled) {
            me.rerere.rikkahub.data.browser.ScreenshotBudget.apply(
                toolCallPrunedMessages,
                maxScreenshots = settings.browserSettings.maxScreenshotsInContext,
            )
        } else {
            me.rerere.rikkahub.data.browser.ScreenshotBudget.apply(
                archiveOldImageMessages(
                    messages = toolCallPrunedMessages,
                    assistant = assistant,
                ),
                maxScreenshots = settings.browserSettings.maxScreenshotsInContext,
            ).limitImagesForModel(model)
        }
        
        // Chat History (reverse order to prioritize recent)
        val chatHistoryCandidates = imageArchivedMessages.reversed()
        
        // Memories (Prepare effective memories including recent chats if enabled)
        val effectiveMemoriesCandidates = if (assistant.enableMemory) {
            val recentChatMemories = if (assistant.enableRecentChatsReference && messages.size <= 2) {
                val recentConversations = conversationRepo.getRecentConversations(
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
                    val compactTitle = conversation.title.trim().take(60)
                    AssistantMemory(
                        id = -1,
                        content = "Recent chat (${conversation.id}): $compactTitle",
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
        var activeMemorySummary: String? = null
        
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
                val memorySummary = if (assistant.enableMemorySummary) {
                    memoryRepo.getMemorySummary(assistant.id.toString())
                        ?.let { MemoryContextPlanner.buildHierarchicalSummarySystemBlock(it, null, assistant.memorySummaryTokenBudget) }
                        ?.takeIf { it.isNotBlank() }
                } else null
                activeMemorySummary = memorySummary

                val memorySelection = selectSmartMemoryContext(
                    candidates = effectiveMemoriesCandidates,
                    model = model,
                    inputBudgetTokens = maxTokens,
                    requiredContextTokens = currentTokens,
                    historyMessages = imageArchivedMessages,
                    contextPriority = assistant.contextPriority,
                    episodeGroup = runtimeInfo::episodicMemoryGroup,
                    memorySummary = memorySummary,
                    includeWriteTools = allowMemoryWritePrompt,
                    coreMemoryInjectionMode = assistant.coreMemoryInjectionMode,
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
            val memorySummary = if (assistant.enableMemorySummary) {
                memoryRepo.getMemorySummary(assistant.id.toString())
                    ?.let { MemoryContextPlanner.buildHierarchicalSummarySystemBlock(it, null, assistant.memorySummaryTokenBudget) }
                    ?.takeIf { it.isNotBlank() }
            } else null
            activeMemorySummary = memorySummary

            if (selectedMemories.isNotEmpty() || (allowMemoryWritePrompt && ModelAbility.TOOL in model.abilities) || !memorySummary.isNullOrBlank()) {
                selectedMemoryPromptText = renderMemoryContextPrompt(
                    model = model,
                    memories = selectedMemories,
                    episodeGroup = runtimeInfo::episodicMemoryGroup,
                    memorySummary = memorySummary,
                    includeWriteTools = allowMemoryWritePrompt,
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
        val promptBundle = buildPromptInjectionBundle(
            assistant = assistant,
            settings = settings,
            model = model,
            rawMessages = messages,
            retainedMessages = orderedSelectedMessages,
            hasVisualTool = hasVisualTool,
            hasVisualToolResults = hasVisualToolResults,
            conversationEnabledInstructionIds = conversationEnabledInstructionIds,
            allowGlobalPromptInjections = allowGlobalPromptInjections,
            studioItems = studioHubRepository?.itemsFlow?.value.orEmpty(),
        )
        val timeAwarenessPrompt = promptBundle.timeAwarenessPromptText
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
        }
        val rawBuiltMessagesApplied = me.rerere.rikkahub.data.browser.ScreenshotBudget.apply(
            rawBuiltMessages,
            maxScreenshots = settings.browserSettings.maxScreenshotsInContext,
        ).limitImagesForModel(model)
        val smartMessageBudget = if (smartEnabled) {
            (maxTokens - toolDefinitionTokens).coerceAtLeast(1)
        } else {
            null
        }
        val builtMessages = if (smartMessageBudget != null) {
            smartFitContext(
                messages = rawBuiltMessagesApplied,
                model = model,
                messageBudgetTokens = smartMessageBudget,
                policy = assistant.contextCompressionPolicy,
            )
        } else {
            rawBuiltMessagesApplied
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
                val skillText = formatSkillsAccountingText(skillsRoot, enabledSkills)
                val lorebookText = activatedEntries.joinToString("\n") { entry -> entry.prompt }
                val memorySummaryText = if (assistant.enableMemory && selectedMemoryPromptText.isNotBlank()) {
                    activeMemorySummary.orEmpty()
                } else {
                    ""
                }
                val memoryOnlyText = if (assistant.enableMemory && selectedMemoryPromptText.isNotBlank()) {
                    renderMemoryRecordsAndToolPrompt(
                        model = model,
                        memories = selectedMemories,
                        episodeGroup = runtimeInfo::episodicMemoryGroup,
                        includeWriteTools = allowMemoryWritePrompt,
                    )
                } else {
                    ""
                }

                val workspaceToolNames = setOf(
                    "workspace_read_file",
                    "workspace_write_file",
                    "workspace_edit_file",
                    "workspace_shell",
                    "python_server_start",
                    "python_server_stop",
                    "python_server_list",
                    "mcp_add_local_connection",
                    "python_extension_manage",
                )
                val mcpToolNames = settings.mcpServers
                    .filter { server -> server.commonOptions.enable && server.id in assistant.mcpServers }
                    .flatMap { server -> server.commonOptions.tools.filter { tool -> tool.enable }.map { tool -> tool.name } }
                    .toSet()

                var localSearchTokens = 0
                var localSearchCount = 0
                var mcpTokens = 0
                var mcpCount = 0
                var workspaceTokens = 0
                var workspaceCount = 0
                effectiveTools.forEach { tool ->
                    val tokens = ContextTokenEstimator.toolDefinitionTokens(tool, model) +
                        ContextTokenEstimator.textTokens(tool.systemPrompt(model, messages), model)
                    when (tool.name) {
                        in workspaceToolNames -> {
                            workspaceTokens += tokens
                            workspaceCount++
                        }
                        in mcpToolNames -> {
                            mcpTokens += tokens
                            mcpCount++
                        }
                        else -> {
                            localSearchTokens += tokens
                            localSearchCount++
                        }

                    }
                }
                val toolMapEntries = buildList {
                    if (localSearchTokens > 0) {
                        add(
                            ContextMapEntry(
                                category = ContextMapCategory.TOOL_DEFINITIONS,
                                id = "tools:local",
                                label = "Local Tools & Search",
                                subtitle = "$localSearchCount active ${if (localSearchCount == 1) "tool" else "tools"}",
                                tokens = localSearchTokens,
                                itemCount = localSearchCount,
                            )
                        )
                    }
                    if (mcpTokens > 0) {
                        add(
                            ContextMapEntry(
                                category = ContextMapCategory.TOOL_DEFINITIONS,
                                id = "tools:mcp",
                                label = "MCP & Extensions",
                                subtitle = "$mcpCount active MCP ${if (mcpCount == 1) "tool" else "tools"}",
                                tokens = mcpTokens,
                                itemCount = mcpCount,
                            )
                        )
                    }
                    if (workspaceTokens > 0) {
                        add(
                            ContextMapEntry(
                                category = ContextMapCategory.TOOL_DEFINITIONS,
                                id = "tools:workspace",
                                label = "Workspace Tools",
                                subtitle = "$workspaceCount active workspace ${if (workspaceCount == 1) "tool" else "tools"}",
                                tokens = workspaceTokens,
                                itemCount = workspaceCount,
                            )
                        )
                    }
                }

                val preBreakdown = ContextTokenEstimator.breakdown(
                    messages = builtMessages,
                    model = model,
                    systemPromptText = promptBundle.systemPromptText,
                    customInstructionsText = promptBundle.customInstructionsText,
                    memorySummaryText = memorySummaryText,
                    summaryText = contextSummary.orEmpty(),
                    memoryText = memoryOnlyText,
                    skillText = skillText,
                    lorebookText = lorebookText,
                    featurePromptsText = promptBundle.featurePromptsText,
                    toolDefinitionText = toolDefinitionText,
                    toolDefinitionTokensOverride = toolDefinitionTokens,
                    embeddedToolText = toolSystemPromptText,
                    namedContextEmbeddedInMessages = true,
                    usableInputTokens = if (smartEnabled) maxTokens else null,
                    sourceKey = contextUsageSourceKey,
                )
                val mapEntries = buildContextMapEntries(
                    model = model,
                    assistant = assistant,
                    bundle = promptBundle,
                    memorySummaryTokens = preBreakdown.memorySummaryTokens,
                    memoryTokens = preBreakdown.memoryTokens,
                    memoryCount = selectedMemories.size,
                    summaryTokens = preBreakdown.summaryTokens,
                    enabledSkills = enabledSkills,
                    skillsRoot = skillsRoot,
                    activatedLorebookEntries = activatedEntriesWithLorebook.map { it.lorebook to it.entry },
                    toolEntries = toolMapEntries,
                    toolCallTokens = preBreakdown.toolCallTokens,
                    conversationTokens = preBreakdown.conversationTokens,
                    conversationMessageCount = orderedSelectedMessages.size,
                    mediaTokens = preBreakdown.mediaTokens,
                    imageCount = preBreakdown.imageCount,
                )
                preBreakdown.copy(mapEntries = mapEntries)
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
        conversationEnabledInstructionIds: Set<Uuid>? = null,
        toolCallRetentionEnabled: Boolean? = null,
        toolCallRetentionMessages: Int? = null,
        conversationEnabledAdditionalContextIds: Set<Uuid>? = null,
        activeConversationId: Uuid? = null,
        contextSummary: String? = null,
        contextSummaryUpToIndex: Int = -1,
        onContextUsage: suspend (ContextUsageBreakdown) -> Unit = {},
        contextUsageSourceKey: Int? = null,
        contextBudgetScale: Double = 1.0,
        quickAskIsolation: QuickAskIsolationOptions? = null,
    ) {
        val buildResult = buildMessages(
            assistant = assistant,
            settings = settings,
            messages = messages,
            model = model,
            tools = tools,
            memories = memories,
            truncateIndex = truncateIndex,
            conversationEnabledModeIds = conversationEnabledModeIds,
            turnScopedEnabledModeIds = turnScopedEnabledModeIds,
            conversationEnabledLorebookIds = conversationEnabledLorebookIds,
            conversationEnabledInstructionIds = conversationEnabledInstructionIds,
            toolCallRetentionEnabled = toolCallRetentionEnabled,
            toolCallRetentionMessages = toolCallRetentionMessages,
            conversationEnabledAdditionalContextIds = conversationEnabledAdditionalContextIds,
            activeConversationId = activeConversationId,
            contextSummary = contextSummary,
            contextSummaryUpToIndex = contextSummaryUpToIndex,
            contextUsageSourceKey = contextUsageSourceKey,
            contextBudgetScale = contextBudgetScale,
            quickAskIsolation = quickAskIsolation,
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
        val transformedMessages = me.rerere.rikkahub.data.browser.ScreenshotBudget.apply(
            transformedInput.messages,
            maxScreenshots = settings.browserSettings.maxScreenshotsInContext,
        ).limitImagesForModel(model)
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
            val nextConversationTokens = (usage.conversationTokens + delta).coerceAtLeast(0)
            usage.copy(
                conversationTokens = nextConversationTokens,
                usedTokens = (usage.usedTokens + delta).coerceAtLeast(0),
                imageCount = internalMessages.sumOf { message ->
                    message.parts.count { it is UIMessagePart.Image }
                },
                mapEntries = usage.mapEntries.map { entry ->
                    if (entry.category == ContextMapCategory.CONVERSATION) {
                        entry.copy(tokens = nextConversationTokens)
                    } else {
                        entry
                    }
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
            builtInTools = resolveActiveBuiltInTools(model, assistant),
            thinkingBudget = assistant.thinkingBudget,
            sessionId = activeConversationId?.toString(),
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
        assistantId: String,
        enableSummaryTools: Boolean,
        allowWriteTools: Boolean = true,
        memoryDAO: MemoryDAO?,
        memorySummaryService: MemorySummaryService?,
        onCreation: suspend (String) -> AssistantMemory,
        onUpdate: suspend (Int, String) -> AssistantMemory,
        onDelete: suspend (Int) -> Unit,
        onSearch: (suspend (String, Int, String?) -> JsonElement)? = null,
    ) = buildList {
        if (allowWriteTools) {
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
        }
        if (enableSummaryTools && memoryDAO != null && memorySummaryService != null) {
            add(buildGetMemoriesTool(assistantId, memoryDAO))
            if (allowWriteTools) {
                add(buildManageMemorySummaryTool(assistantId, memorySummaryService))
            }
        }
        add(buildFetchTurnTool(assistantId, conversationRepo))
        add(buildFetchRangeTool(assistantId, conversationRepo))
        add(buildListConversationsTool(assistantId, conversationRepo))
        add(buildSearchConversationsTool(assistantId, conversationRepo))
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
                systemPrompt = { _, _ -> MEMORY_SEARCH_TOOL_SYSTEM_PROMPT },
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

    private fun parseFlexibleMemoryIds(rawElement: JsonElement?): Pair<List<Int>, List<String>> {
        val array = rawElement as? JsonArray ?: return emptyList<Int>() to listOf("ids must be a JSON array")
        val validIds = LinkedHashSet<Int>()
        val invalidTokens = mutableListOf<String>()

        for (item in array) {
            val primitive = item as? JsonPrimitive
            val parsed = primitive?.intOrNull
                ?: primitive?.contentOrNull?.trim()?.removePrefix("#")?.toIntOrNull()
            if (parsed != null && parsed > 0) {
                validIds.add(parsed)
            } else {
                invalidTokens.add(item.toString())
            }
        }
        return validIds.toList() to invalidTokens
    }

    private fun formatIsoTimestamp(epochMs: Long): String {
        if (epochMs <= 0L) return ""
        return java.time.Instant.ofEpochMilli(epochMs).toString()
    }

    private fun toolError(message: String): JsonObject = buildJsonObject {
        put("ok", false)
        put("error", message)
    }

    private fun buildGetMemoriesTool(
        assistantId: String,
        memoryDAO: MemoryDAO,
    ): Tool = Tool(
        name = "get_memories",
        description = "Fetch exact verbatim raw memory records by their numeric [#ID] pointers from the Memory Summary index. Use this when exact wording, timestamps, or full details are needed. Batch multiple IDs into one call.",
        parameters = {
            InputSchema.Obj(
                properties = buildJsonObject {
                    putJsonObject("ids") {
                        put("type", "array")
                        put("description", "List of positive integer memory IDs (max $MAX_POINTER_BATCH_SIZE), e.g., [79, 182].")
                        putJsonObject("items") {
                            put("type", "integer")
                        }
                    }
                },
                required = listOf("ids"),
            )
        },
        execute = { args ->
            val obj = args as? JsonObject ?: return@Tool buildJsonObject {
                put("ok", false)
                put("error", "Invalid arguments: expected JSON object with 'ids' array.")
            }

            val (parsedIds, invalidTokens) = parseFlexibleMemoryIds(obj["ids"])
            if (parsedIds.isEmpty()) {
                return@Tool buildJsonObject {
                    put("ok", false)
                    put("error", "No valid positive integer memory IDs provided.")
                    if (invalidTokens.isNotEmpty()) {
                        val keptInvalid = invalidTokens.take(MAX_IGNORED_INVALID_INPUTS)
                        putJsonArray("invalid_inputs") {
                            keptInvalid.forEach { token ->
                                val unquoted = token.removePrefix("\"").removeSuffix("\"")
                                add(
                                    JsonPrimitive(
                                        if (unquoted.length > MAX_INVALID_INPUT_CHARS) {
                                            unquoted.take(MAX_INVALID_INPUT_CHARS)
                                        } else {
                                            unquoted
                                        }
                                    )
                                )
                            }
                        }
                        val droppedInvalid = invalidTokens.size - keptInvalid.size
                        if (droppedInvalid > 0) {
                            put("invalid_inputs_truncated", droppedInvalid)
                        }
                    }
                }
            }

            val truncated = parsedIds.size > MAX_POINTER_BATCH_SIZE
            val boundedIds = if (truncated) parsedIds.take(MAX_POINTER_BATCH_SIZE) else parsedIds

            val rows = try {
                withContext(Dispatchers.IO) {
                    memoryDAO.getMemoriesByIds(assistantId = assistantId, ids = boundedIds)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return@Tool buildJsonObject {
                    put("ok", false)
                    put("error", "Database query failed: ${e.message ?: "unknown error"}")
                }
            }

            val byId = rows.associateBy { it.id }
            val missingIds = boundedIds.filter { it !in byId }

            val needsConversationLookup = rows.any { !it.conversationId.isNullOrBlank() }
            val assistantConversations = if (needsConversationLookup) {
                try {
                    withContext(Dispatchers.IO) {
                        runCatching { Uuid.parse(assistantId) }.getOrNull()
                            ?.let { conversationRepo.getConversationsOfAssistant(it).first() }
                            .orEmpty()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }
            val conversationIndexById = assistantConversations
                .withIndex()
                .associate { (idx, conv) -> conv.id.toString() to (idx to conv) }

            val fallbackConvCache = HashMap<Uuid, me.rerere.rikkahub.data.model.Conversation?>()
            val resolvedProvenanceById = HashMap<Int, me.rerere.rikkahub.data.repository.ResolvedMemoryProvenance>(rows.size)
            for (id in boundedIds) {
                val entity = byId[id] ?: continue
                val rawConvId = entity.conversationId?.takeIf { it.isNotBlank() }
                val rawMsgId = entity.messageId?.takeIf { it.isNotBlank() }
                resolvedProvenanceById[id] = resolveMemoryProvenance(
                    assistantId = assistantId,
                    rawConvId = rawConvId,
                    rawMsgId = rawMsgId,
                    loadConversationById = { uuid ->
                        conversationIndexById[uuid.toString()]?.second
                            ?: fallbackConvCache.getOrPut(uuid) {
                                withContext(Dispatchers.IO) {
                                    conversationRepo.getConversationById(uuid)
                                }
                            }
                    },
                )
            }
            val recordBudget = (MAX_POINTER_RESPONSE_CHARS - POINTER_ENVELOPE_RESERVE_CHARS).coerceAtLeast(1)
            var budgetUsed = 0
            var responseTrimmed = false
            var firstRecordExceedsBudget = false
            var firstRecordChars = 0

            buildJsonObject {
                put("ok", true)
                put("requested_count", boundedIds.size)
                put("found_count", rows.size)
                if (truncated) {
                    put("batch_truncated", true)
                    put("max_batch_size", MAX_POINTER_BATCH_SIZE)
                }
                putJsonArray("memories") {
                    for (id in boundedIds) {
                        val entity = byId[id] ?: continue
                        val content = entity.content
                        val rawConvId = entity.conversationId?.takeIf { it.isNotBlank() }
                        val rawMsgId = entity.messageId?.takeIf { it.isNotBlank() }
                        val resolvedConvPair = rawConvId?.let { conversationIndexById[it] }
                        val resolvedConvIndex = resolvedConvPair?.first
                        val resolved = resolvedProvenanceById[id]
                        val resolvedConvName = resolvedConvPair?.second?.title?.trim()?.takeIf { it.isNotBlank() }
                        val resolvedMsgIndex = resolved?.messageIndex
                        val provenanceStatus = resolved?.status
                        val recordObj = buildJsonObject {
                            put("id", entity.id)
                            put("content", content)
                            put("type", entity.type)
                            put("created_at_ms", entity.createdAt)
                            put("created_at_iso", formatIsoTimestamp(entity.createdAt))
                            if (rawConvId != null) put("conv_id", rawConvId) else put("conv_id", JsonNull)
                            if (resolvedConvIndex != null) put("conv_index", resolvedConvIndex) else put("conv_index", JsonNull)
                            if (resolvedConvName != null) put("conv_name", resolvedConvName) else put("conv_name", JsonNull)
                            if (rawMsgId != null) put("msg_id", rawMsgId) else put("msg_id", JsonNull)
                            if (resolvedMsgIndex != null) put("msg_index", resolvedMsgIndex) else put("msg_index", JsonNull)
                            if (provenanceStatus != null) {
                                put("provenance", provenanceStatus)
                            }
                        }
                        val recordChars = recordObj.toString().length + if (budgetUsed > 0) 1 else 0
                        if (budgetUsed == 0 && recordChars > recordBudget) {
                            firstRecordExceedsBudget = true
                            firstRecordChars = recordChars
                        } else if (budgetUsed + recordChars > recordBudget && budgetUsed > 0) {
                            responseTrimmed = true
                            break
                        }
                        budgetUsed += recordChars
                        add(recordObj)
                    }
                }
                if (missingIds.isNotEmpty()) {
                    putJsonArray("missing_ids") { missingIds.forEach { add(JsonPrimitive(it)) } }
                    put(
                        "missing_note",
                        "Missing IDs were deleted or do not belong to this assistant. Do not fabricate details for them."
                    )
                }
                if (invalidTokens.isNotEmpty()) {
                    val keptInvalid = invalidTokens.take(MAX_IGNORED_INVALID_INPUTS)
                    putJsonArray("ignored_invalid_inputs") {
                        keptInvalid.forEach { token ->
                            val unquoted = token.removePrefix("\"").removeSuffix("\"")
                            add(
                                JsonPrimitive(
                                    if (unquoted.length > MAX_INVALID_INPUT_CHARS) {
                                        unquoted.take(MAX_INVALID_INPUT_CHARS)
                                    } else {
                                        unquoted
                                    }
                                )
                            )
                        }
                    }
                    val droppedInvalid = invalidTokens.size - keptInvalid.size
                    if (droppedInvalid > 0) {
                        put("ignored_invalid_inputs_truncated", droppedInvalid)
                    }
                }
                if (firstRecordExceedsBudget) {
                    put("first_record_exceeds_budget", true)
                    put("first_record_chars", firstRecordChars)
                }
                if (responseTrimmed) {
                    put("response_trimmed_for_budget", true)
                }
            }
        }
    )

    private fun buildManageMemorySummaryTool(
        assistantId: String,
        memorySummaryService: MemorySummaryService,
    ): Tool = Tool(
        name = "manage_memory_summary",
        description = "Inspect or surgically update the user's structured Memory Summary. Prefer 'update_section' with find_text/replace_text or targeted content over 'replace_summary'.",
        parameters = {
            InputSchema.Obj(
                properties = buildJsonObject {
                    putJsonObject("action") {
                        put("type", "string")
                        putJsonArray("enum") {
                            add(JsonPrimitive("read"))
                            add(JsonPrimitive("list_sections"))
                            add(JsonPrimitive("update_section"))
                            add(JsonPrimitive("add_section"))
                            add(JsonPrimitive("delete_section"))
                            add(JsonPrimitive("replace_summary"))
                        }
                        put("description", "Operation to execute: 'read' (full or by section_title), 'list_sections' (overview index), 'update_section', 'add_section', 'delete_section', or 'replace_summary'.")
                    }
                    putJsonObject("section_title") {
                        put("type", "string")
                        put("description", "Target section title for read (to fetch one section only), update_section, add_section, or delete_section.")
                    }
                    putJsonObject("new_title") {
                        put("type", "string")
                        put("description", "Optional renamed title when using update_section.")
                    }
                    putJsonObject("icon") {
                        put("type", "string")
                        put("description", "Optional icon name: star, heart, code, target, devices, sparkles, profile, book, music.")
                    }
                    putJsonObject("find_text") {
                        put("type", "string")
                        put("description", "Exact substring or bullet line inside section_title to replace (surgical block patch).")
                    }
                    putJsonObject("replace_text") {
                        put("type", "string")
                        put("description", "Replacement text for find_text (or appended line if find_text is omitted and append_line is true).")
                    }
                    putJsonObject("append_line") {
                        put("type", "boolean")
                        put("description", "If true with replace_text, appends a new bullet to section_title without rewriting existing lines.")
                    }
                    putJsonObject("content") {
                        put("type", "string")
                        put("description", "Full section markdown content (preserve existing [#ID] pointers) for update_section or add_section.")
                    }
                    putJsonObject("full_summary_markdown") {
                        put("type", "string")
                        put("description", "Complete replacement markdown (with ## Section headings and [#ID] citations). Only used for replace_summary.")
                    }
                    putJsonObject("confirm_full_replace") {
                        put("type", "boolean")
                        put("description", "Must be true when action is replace_summary.")
                    }
                },
                required = listOf("action"),
            )
        },
        execute = { args ->
            val obj = args as? JsonObject ?: return@Tool buildJsonObject {
                put("ok", false)
                put("error", "Expected JSON object arguments.")
            }

            val action = obj["action"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase()
                ?: return@Tool buildJsonObject {
                    put("ok", false)
                    put("error", "Missing required parameter 'action'.")
                }

            try {
                when (action) {
                    "read" -> {
                        val sectionFilter = obj["section_title"]?.jsonPrimitive?.contentOrNull?.trim()
                        val snapshot = memorySummaryService.readSummarySnapshot(assistantId)
                        if (!sectionFilter.isNullOrBlank()) {
                            val matched = snapshot.data.sections.find {
                                it.title.equals(sectionFilter, ignoreCase = true) ||
                                it.title.contains(sectionFilter, ignoreCase = true)
                            }
                            if (matched != null) {
                                buildJsonObject {
                                    put("ok", true)
                                    put("revision", snapshot.revision)
                                    put("title", snapshot.data.title)
                                    put("matched_section", buildJsonObject {
                                        put("title", matched.title)
                                        put("icon", matched.icon)
                                        put("content", matched.content)
                                        putJsonArray("cited_memory_ids") {
                                            matched.citedMemoryIds.forEach { add(JsonPrimitive(it)) }
                                        }
                                    })
                                }
                            } else {
                                buildJsonObject {
                                    put("ok", false)
                                    put("error", "Section '$sectionFilter' not found in memory summary.")
                                    putJsonArray("available_sections") {
                                        snapshot.data.sections.forEach { add(JsonPrimitive(it.title)) }
                                    }
                                }
                            }
                        } else {
                            buildJsonObject {
                                put("ok", true)
                                put("revision", snapshot.revision)
                                put("token_count", snapshot.tokenCount)
                                put("title", snapshot.data.title)
                                put("subtitle", snapshot.data.subtitle)
                                putJsonArray("sections") {
                                    snapshot.data.sections.forEach { sec ->
                                        add(
                                            buildJsonObject {
                                                put("title", sec.title)
                                                put("icon", sec.icon)
                                                put("content", sec.content)
                                                putJsonArray("cited_memory_ids") {
                                                    sec.citedMemoryIds.forEach { add(JsonPrimitive(it)) }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "list_sections" -> {
                        val snapshot = memorySummaryService.readSummarySnapshot(assistantId)
                        buildJsonObject {
                            put("ok", true)
                            put("revision", snapshot.revision)
                            put("section_count", snapshot.data.sections.size)
                            putJsonArray("sections") {
                                snapshot.data.sections.forEach { sec ->
                                    add(
                                        buildJsonObject {
                                            put("title", sec.title)
                                            put("icon", sec.icon)
                                            put("cited_count", sec.citedMemoryIds.size)
                                            putJsonArray("cited_memory_ids") {
                                                sec.citedMemoryIds.forEach { add(JsonPrimitive(it)) }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    "update_section" -> {
                        val sectionTitle = obj["section_title"]?.jsonPrimitive?.contentOrNull?.trim()
                            ?: return@Tool toolError("Missing 'section_title' for update_section.")
                        val result = memorySummaryService.agentUpdateSection(
                            assistantId = assistantId,
                            sectionTitle = sectionTitle,
                            newTitle = obj["new_title"]?.jsonPrimitive?.contentOrNull,
                            icon = obj["icon"]?.jsonPrimitive?.contentOrNull,
                            findText = obj["find_text"]?.jsonPrimitive?.contentOrNull,
                            replaceText = obj["replace_text"]?.jsonPrimitive?.contentOrNull,
                            appendLine = obj["append_line"]?.jsonPrimitive?.booleanOrNull == true,
                            fullSectionContent = obj["content"]?.jsonPrimitive?.contentOrNull,
                        )
                        result.toJsonObject()
                    }

                    "add_section" -> {
                        val sectionTitle = obj["section_title"]?.jsonPrimitive?.contentOrNull?.trim()
                            ?: return@Tool toolError("Missing 'section_title' for add_section.")
                        val content = obj["content"]?.jsonPrimitive?.contentOrNull?.trim()
                            ?: return@Tool toolError("Missing 'content' for add_section.")
                        val icon = obj["icon"]?.jsonPrimitive?.contentOrNull ?: "star"
                        memorySummaryService.agentAddSection(assistantId, sectionTitle, icon, content)
                            .toJsonObject()
                    }

                    "delete_section" -> {
                        val sectionTitle = obj["section_title"]?.jsonPrimitive?.contentOrNull?.trim()
                            ?: return@Tool toolError("Missing 'section_title' for delete_section.")
                        memorySummaryService.agentDeleteSection(assistantId, sectionTitle)
                            .toJsonObject()
                    }

                    "replace_summary" -> {
                        val confirmed = obj["confirm_full_replace"]?.jsonPrimitive?.booleanOrNull == true
                        val markdown = obj["full_summary_markdown"]?.jsonPrimitive?.contentOrNull?.trim()
                        if (!confirmed) {
                            return@Tool toolError(
                                "replace_summary rejected: set confirm_full_replace=true only when a full rewrite is strictly necessary; prefer update_section."
                            )
                        }
                        if (markdown.isNullOrBlank()) {
                            return@Tool toolError("Missing 'full_summary_markdown' for replace_summary.")
                        }
                        memorySummaryService.agentReplaceSummary(assistantId, markdown).toJsonObject()
                    }

                    else -> toolError("Unsupported action '$action'.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toolError("manage_memory_summary failed: ${e.message ?: "unknown error"}")
            }
        }
    )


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
            Log.w(TAG, "Failed to parse tool arguments after recovery: ${arguments.take(200)}")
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
