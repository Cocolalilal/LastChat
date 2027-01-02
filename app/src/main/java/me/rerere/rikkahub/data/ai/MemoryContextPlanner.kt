package me.rerere.rikkahub.data.ai

import me.rerere.ai.context.ContextTokenEstimator
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.limitContext
import me.rerere.rikkahub.data.db.entity.MemorySummaryEntity
import me.rerere.rikkahub.data.memory.MemorySummaryData
import me.rerere.rikkahub.data.memory.MemorySummaryMarkdownCodec
import me.rerere.rikkahub.data.memory.TokenEstimator
import me.rerere.rikkahub.data.model.AssistantMemory
import me.rerere.rikkahub.data.model.ContextPriority
import me.rerere.rikkahub.data.model.CoreMemoryInjectionMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object MemoryContextPlanner {
    private const val MAX_SUMMARY_CONTEXT_TOKENS = 3_500

    fun buildHierarchicalSummarySystemBlock(
        summaryEntity: MemorySummaryEntity,
        parsedSummary: MemorySummaryData?,
        tokenBudget: Int? = null,
    ): String {
        val rawText = when {
            parsedSummary != null && parsedSummary.sections.isNotEmpty() ->
                MemorySummaryMarkdownCodec.encodeFullDocument(parsedSummary)
            summaryEntity.rawMarkdown.isNotBlank() ->
                summaryEntity.rawMarkdown
            else -> return ""
        }

        val effectiveBudget = tokenBudget?.takeIf { it > 0 } ?: MAX_SUMMARY_CONTEXT_TOKENS
        val boundedSummary = truncateByWholeSections(rawText, effectiveBudget)

        return buildString {
            appendLine("<memory_summary_index>")
            appendLine(boundedSummary)
            appendLine("</memory_summary_index>")
            appendLine()
            appendLine("<memory_pointer_protocol>")
            appendLine("1. The <memory_summary_index> above is a compact overview of the user's persistent memories. Inline tags such as [#79] or [#182, #240] are database pointers to verbatim raw memory records.")
            appendLine("2. Do NOT show raw [#ID] tags in your normal reply to the user unless they explicitly ask for memory IDs or sources.")
            appendLine("3. ON-DEMAND RETRIEVAL: Call `get_memories(ids=[...])` ONLY when you need exact quotes, timestamps, technical details, or full context behind a summarized item to answer accurately. Combine multiple IDs into a single batched call.")
            appendLine("4. ANTI-HALLUCINATION: Never guess details omitted from the summary or fabricate facts for IDs reported in `missing_ids`.")
            appendLine("5. SUMMARY MAINTENANCE: When the user asks to inspect, amend, or reorganize their memory summary during chat, use `manage_memory_summary` (prefer `update_section` over `replace_summary`). When storing a brand-new persistent fact, continue using `create_memory` first so it receives a database ID.")
            appendLine("</memory_pointer_protocol>")
        }.trim()
    }
    internal fun truncateByWholeSections(rawText: String, maxTokens: Int): String {
        if (TokenEstimator.estimate(rawText) <= maxTokens) return rawText

        val lines = rawText.lines()
        val preambleLines = mutableListOf<String>()
        val sections = mutableListOf<String>()
        var currentSection = mutableListOf<String>()
        var seenHeading = false

        for (line in lines) {
            if (line.trimStart().startsWith("## ")) {
                if (seenHeading && currentSection.isNotEmpty()) {
                    sections.add(currentSection.joinToString("\n").trimEnd())
                    currentSection = mutableListOf()
                }
                seenHeading = true
                currentSection.add(line)
            } else if (!seenHeading) {
                preambleLines.add(line)
            } else {
                currentSection.add(line)
            }
        }
        if (seenHeading && currentSection.isNotEmpty()) {
            sections.add(currentSection.joinToString("\n").trimEnd())
        }

        if (sections.isEmpty()) {
            val marker = "[summary truncated to $maxTokens tokens, 0 sections omitted — use manage_memory_summary with action=list_sections to read them]"
            return "$rawText\n$marker"
        }

        val preamble = preambleLines.joinToString("\n").trimEnd()
        val kept = sections.toMutableList()
        var omitted = 0

        fun assemble(keptSections: List<String>, omittedCount: Int): String {
            val body = buildString {
                if (preamble.isNotBlank()) {
                    append(preamble)
                    if (keptSections.isNotEmpty()) append("\n\n")
                }
                append(keptSections.joinToString("\n\n"))
            }.trimEnd()
            val marker = "[summary truncated to $maxTokens tokens, $omittedCount sections omitted — use manage_memory_summary with action=list_sections to read them]"
            return if (body.isNotEmpty()) "$body\n$marker" else marker
        }

        while (kept.isNotEmpty()) {
            val candidate = assemble(kept, omitted)
            if (TokenEstimator.estimate(candidate) <= maxTokens && omitted > 0) {
                return candidate
            }
            kept.removeAt(kept.lastIndex)
            omitted++
        }
        return assemble(emptyList(), omitted)
    }
}

internal data class MemoryContextSelection(
    val memories: List<AssistantMemory>,
    val promptText: String,
    val promptTokens: Int,
    val allocationTokens: Int,
)

/**
 * Allocates deterministic/retrieved memories after protecting the active turn. It lets memories
 * consume otherwise unused history capacity, while context priority controls contention when both
 * history and memory want the same space.
 */
internal const val CORE_MEMORY_HOOK_CAP = 40
private const val CORE_MEMORY_HOOK_MAX_CHARS = 120
private val HOOK_SHORT_DATE_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val HOOK_LEADING_DATE_REGEX = Regex(
    """^(?:(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)\s+\d{1,2}|\d{4}-\d{2}-\d{2}|\d{1,2}/\d{1,2})""",
    RegexOption.IGNORE_CASE,
)

/**
 * Derives a compact 1-line hook from [AssistantMemory.content] without any DB schema change:
 * - First non-blank line of `content`
 * - Strips leading star/emoji/bullet markers while preserving any date prefix
 * - Prepends short date from `timestamp` if no date prefix is present
 * - Caps body at 120 chars
 * Format: `[#689] Dec 31 · The efficiency argument + global conversation search`
 */
internal fun formatCoreMemoryHook(memory: AssistantMemory): String {
    val firstLine = memory.content
        .lineSequence()
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() }
        .orEmpty()

    // Strip leading star/emoji/bullet/symbol markers while preserving letters, digits, and brackets
    var startIdx = 0
    while (startIdx < firstLine.length) {
        val cp = firstLine.codePointAt(startIdx)
        val charCount = Character.charCount(cp)
        val type = Character.getType(cp)
        val isLeadingMarker = Character.isWhitespace(cp) ||
            cp == '*'.code ||
            cp == '-'.code ||
            cp == '•'.code ||
            cp == '#'.code ||
            cp == '★'.code ||
            cp == '☆'.code ||
            cp == '⭐'.code ||
            cp == 0xFE0F || // variation selector
            cp == 0x200D || // ZWJ
            type == Character.OTHER_SYMBOL.toInt() ||
            type == Character.MODIFIER_SYMBOL.toInt()
        if (isLeadingMarker) {
            startIdx += charCount
        } else {
            break
        }
    }
    val cleaned = firstLine.substring(startIdx).trim()
    val withDate = if (cleaned.isNotEmpty() && HOOK_LEADING_DATE_REGEX.containsMatchIn(cleaned)) {
        cleaned
    } else if (memory.timestamp > 0L) {
        val shortDate = runCatching {
            Instant.ofEpochMilli(memory.timestamp)
                .atZone(ZoneId.systemDefault())
                .format(HOOK_SHORT_DATE_FMT)
        }.getOrNull()
        if (!shortDate.isNullOrBlank() && cleaned.isNotEmpty()) {
            "$shortDate · $cleaned"
        } else if (!shortDate.isNullOrBlank()) {
            shortDate
        } else {
            cleaned
        }
    } else {
        cleaned
    }
    val capped = if (withDate.length > CORE_MEMORY_HOOK_MAX_CHARS) {
        withDate.take(CORE_MEMORY_HOOK_MAX_CHARS - 1).trimEnd() + "…"
    } else {
        withDate
    }
    return "[#${memory.id}] $capped"
}

internal fun selectSmartMemoryContext(
    candidates: List<AssistantMemory>,
    model: Model,
    inputBudgetTokens: Int,
    requiredContextTokens: Int,
    historyMessages: List<UIMessage>,
    contextPriority: ContextPriority,
    episodeGroup: (Long) -> String,
    memorySummary: String? = null,
    includeWriteTools: Boolean = true,
    coreMemoryInjectionMode: CoreMemoryInjectionMode = CoreMemoryInjectionMode.HOOKS,
): MemoryContextSelection {
    if (candidates.isEmpty()) {
        val toolPrompt = renderMemoryContextPrompt(
            model = model,
            memories = emptyList(),
            episodeGroup = episodeGroup,
            memorySummary = memorySummary,
            includeWriteTools = includeWriteTools,
            coreMemoryInjectionMode = coreMemoryInjectionMode,
        )
        if (toolPrompt.isBlank()) return MemoryContextSelection(emptyList(), "", 0, 0)
        val toolTokens = ContextTokenEstimator.textTokens(toolPrompt, model)
        val remaining = (inputBudgetTokens - requiredContextTokens).coerceAtLeast(0)
        return if (toolTokens <= remaining) {
            MemoryContextSelection(emptyList(), toolPrompt, toolTokens, 0)
        } else {
            MemoryContextSelection(emptyList(), "", 0, 0)
        }
    }

    val remaining = (inputBudgetTokens - requiredContextTokens).coerceAtLeast(0)
    val protectedHistory = historyMessages.limitContext(minOf(4, historyMessages.size))
    val protectedHistoryTokens = ContextTokenEstimator.messagesTokens(protectedHistory, model)
    val completeHistoryTokens = ContextTokenEstimator.messagesTokens(historyMessages, model)
    val discretionaryPool = (remaining - protectedHistoryTokens).coerceAtLeast(0)
    val optionalHistoryDemand = (completeHistoryTokens - protectedHistoryTokens).coerceAtLeast(0)
    val memoryShare = when (contextPriority) {
        ContextPriority.CHAT_HISTORY -> 0.20
        ContextPriority.BALANCED -> 0.40
        ContextPriority.MEMORIES -> 0.65
    }
    val historySurplus = (discretionaryPool - optionalHistoryDemand).coerceAtLeast(0)
    val allocation = ((discretionaryPool * memoryShare).toInt() + historySurplus)
        .coerceIn(0, remaining)

    val totalCoreCandidates = candidates.count { it.type == 0 }
    val effectiveCandidates = if (coreMemoryInjectionMode == CoreMemoryInjectionMode.HOOKS) {
        var coreSeen = 0
        candidates.filter { candidate ->
            if (candidate.type == 0) {
                coreSeen++
                coreSeen <= CORE_MEMORY_HOOK_CAP
            } else {
                true
            }
        }
    } else {
        candidates
    }

    val selected = mutableListOf<AssistantMemory>()
    var rendered = ""
    var renderedTokens = 0
    for (candidate in effectiveCandidates) {
        val proposed = selected + candidate
        val proposedCoreCount = proposed.count { it.type == 0 }
        val tentativeOmitted = if (coreMemoryInjectionMode == CoreMemoryInjectionMode.HOOKS) {
            (totalCoreCandidates - proposedCoreCount).coerceAtLeast(0)
        } else 0
        val proposedText = renderMemoryContextPrompt(
            model = model,
            memories = proposed,
            episodeGroup = episodeGroup,
            memorySummary = memorySummary,
            includeWriteTools = includeWriteTools,
            coreMemoryInjectionMode = coreMemoryInjectionMode,
            omittedCoreCount = tentativeOmitted,
        )
        val proposedTokens = ContextTokenEstimator.textTokens(proposedText, model)
        if (proposedTokens <= allocation) {
            selected += candidate
            rendered = proposedText
            renderedTokens = proposedTokens
        } else if (coreMemoryInjectionMode == CoreMemoryInjectionMode.HOOKS && candidate.type == 0) {
            // Drop from the bottom when hook list exceeds budget.
            break
        }
    }

    if (rendered.isNotEmpty() && coreMemoryInjectionMode == CoreMemoryInjectionMode.HOOKS) {
        val finalOmitted = (totalCoreCandidates - selected.count { it.type == 0 }).coerceAtLeast(0)
        val finalText = renderMemoryContextPrompt(
            model = model,
            memories = selected,
            episodeGroup = episodeGroup,
            memorySummary = memorySummary,
            includeWriteTools = includeWriteTools,
            coreMemoryInjectionMode = coreMemoryInjectionMode,
            omittedCoreCount = finalOmitted,
        )
        val finalTokens = ContextTokenEstimator.textTokens(finalText, model)
        if (finalTokens <= allocation) {
            rendered = finalText
            renderedTokens = finalTokens
        }
    }

    if (rendered.isEmpty() && ((includeWriteTools && ModelAbility.TOOL in model.abilities) || !memorySummary.isNullOrBlank())) {
        val toolPrompt = renderMemoryContextPrompt(
            model = model,
            memories = emptyList(),
            episodeGroup = episodeGroup,
            memorySummary = memorySummary,
            includeWriteTools = includeWriteTools,
            coreMemoryInjectionMode = coreMemoryInjectionMode,
        )
        val toolTokens = ContextTokenEstimator.textTokens(toolPrompt, model)
        if (toolTokens <= allocation) {
            rendered = toolPrompt
            renderedTokens = toolTokens
        }
    }

    return MemoryContextSelection(selected, rendered, renderedTokens, allocation)
}

internal fun renderMemoryRecordsAndToolPrompt(
    model: Model,
    memories: List<AssistantMemory>,
    episodeGroup: (Long) -> String,
    includeWriteTools: Boolean = true,
    coreMemoryInjectionMode: CoreMemoryInjectionMode = CoreMemoryInjectionMode.HOOKS,
    omittedCoreCount: Int = 0,
): String {
    val hasToolAbility = includeWriteTools && ModelAbility.TOOL in model.abilities
    if (memories.isEmpty() && omittedCoreCount <= 0 && !hasToolAbility) return ""

    val coreMemories = memories.filter { it.type == 0 }
    val episodicMemories = memories.filter { it.type == 1 }
    return buildString {
        if (memories.isNotEmpty() || omittedCoreCount > 0) {
            append("## Memories\n")
            append("These are memories that you can reference in future conversations.\n")
            if (coreMemories.isNotEmpty() || omittedCoreCount > 0) {
                append("### Core Memories\n")
                if (coreMemoryInjectionMode == CoreMemoryInjectionMode.HOOKS) {
                    coreMemories.forEach { memory ->
                        append("- ${formatCoreMemoryHook(memory)}\n")
                    }
                    if (omittedCoreCount > 0) {
                        append("... ($omittedCoreCount more core memories omitted — use get_memories or search_memory to inspect)\n")
                    }
                } else {
                    coreMemories.forEach { memory ->
                        append("- [ID: ${memory.id}] ${memory.content}\n")
                    }
                }
            }
            if (episodicMemories.isNotEmpty()) {
                append("### Episodic Memories\n")
                val grouped = episodicMemories.groupBy { memory -> episodeGroup(memory.timestamp) }
                listOf("Today", "Yesterday", "This Week", "Older").forEach { group ->
                    grouped[group].orEmpty()
                        .sortedByDescending { it.timestamp }
                        .takeIf { it.isNotEmpty() }
                        ?.let { groupMemories ->
                            append("#### $group\n")
                            groupMemories.forEach { memory -> append("- ${memory.content}\n") }
                        }
                }
            }
        }
        if (hasToolAbility) {
            if (memories.isNotEmpty()) {
                append("\n\n")
            }
            append(
                """
                ## Memory Tool
                You are a stateless large language model; you **cannot store memories** internally. To remember information, you must use **memory tools**.
                Memory tools allow you (the assistant) to store multiple pieces of information (records) to recall details across conversations.
                You can use the `create_memory`, `edit_memory`, and `delete_memory` tools to create, update, or delete memories.
                - If there is no relevant information in memory, call `create_memory` to create a new record.
                - If a relevant record already exists, call `edit_memory` to update it.
                - If a memory is outdated or no longer useful, call `delete_memory` to remove it.
                **Note:** You can only edit or delete **Core Memories** (which have an ID). Episodic Memories are read-only context.

                **Do not store sensitive information.** Sensitive information includes: ethnicity, religious beliefs, sexual orientation, political views, sexual life, criminal records, etc.
                During chats, act like a personal secretary and **proactively** record user-related information, including but not limited to:
                - Name/Nickname
                - Age/Gender/Hobbies
                - Plans/To-do items
                """.trimIndent()
            )
        }
    }
}

/** The exact text embedded in the request and attributed to the Memory meter category. */
internal fun renderMemoryContextPrompt(
    model: Model,
    memories: List<AssistantMemory>,
    episodeGroup: (Long) -> String,
    memorySummary: String? = null,
    includeWriteTools: Boolean = true,
    coreMemoryInjectionMode: CoreMemoryInjectionMode = CoreMemoryInjectionMode.HOOKS,
    omittedCoreCount: Int = 0,
): String {
    val summarySection = memorySummary.orEmpty().trim()
    val recordsAndToolSection = renderMemoryRecordsAndToolPrompt(
        model = model,
        memories = memories,
        episodeGroup = episodeGroup,
        includeWriteTools = includeWriteTools,
        coreMemoryInjectionMode = coreMemoryInjectionMode,
        omittedCoreCount = omittedCoreCount,
    )
    if (summarySection.isBlank() && recordsAndToolSection.isBlank()) return ""
    return buildString {
        if (summarySection.isNotBlank()) {
            append(summarySection)
            append("\n\n")
        }
        append(recordsAndToolSection)
    }
}
