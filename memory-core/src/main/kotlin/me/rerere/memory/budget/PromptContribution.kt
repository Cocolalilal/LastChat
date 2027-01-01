package me.rerere.memory.budget

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
enum class PromptSlot {
    @SerialName("SYSTEM_PINNED")
    SYSTEM_PINNED,

    @SerialName("MEMORY_SECTION")
    MEMORY_SECTION,

    @SerialName("CONTEXT_MESSAGE")
    CONTEXT_MESSAGE,

    @SerialName("TOOL_PREAMBLE")
    TOOL_PREAMBLE,
}

@Serializable
enum class ContributionPriority {
    @SerialName("REQUIRED")
    REQUIRED,

    @SerialName("HIGH")
    HIGH,

    @SerialName("NORMAL")
    NORMAL,

    @SerialName("LOW")
    LOW,
}

@Serializable
enum class TruncationStrategy {
    @SerialName("DROP_LOWEST_SCORE")
    DROP_LOWEST_SCORE,

    @SerialName("DROP_OLDEST")
    DROP_OLDEST,

    @SerialName("TAIL_TRIM_ITEM")
    TAIL_TRIM_ITEM,
}

@Serializable
enum class ContributionCacheMode {
    @SerialName("FROZEN_PER_SESSION")
    FROZEN_PER_SESSION,

    @SerialName("PER_TURN")
    PER_TURN,
}

@Serializable
data class PromptContribution(
    val providerId: String,
    val slot: PromptSlot,
    val text: String,
    val priority: ContributionPriority = ContributionPriority.NORMAL,
    val cache: ContributionCacheMode = ContributionCacheMode.PER_TURN,
    val truncation: TruncationStrategy = TruncationStrategy.DROP_LOWEST_SCORE,
    val maxTokens: Int? = null,
    val metadata: JsonObject = JsonObject(emptyMap()),
)

data class DroppedContribution(
    val contribution: PromptContribution,
    val estimatedTokens: Int,
    val reason: String,
)

data class PackedContributions(
    val included: List<PromptContribution>,
    val dropped: List<DroppedContribution>,
    val totalEstimatedTokens: Int,
)

/**
 * Packs prompt contributions in explicit provider order within the available token budget (§4.5, §4.6).
 */
object ContributionPacker {
    fun estimateTokens(text: String): Int {
        if (text.isEmpty()) return 0
        return ((text.length + 3) / 4).coerceAtLeast(1)
    }

    fun pack(
        contributions: List<PromptContribution>,
        budgetTokens: Int?,
        tokenEstimator: (String) -> Int = ::estimateTokens,
    ): PackedContributions {
        val nonBlank = contributions.filter { it.text.isNotBlank() }
        if (budgetTokens == null) {
            val total = nonBlank.sumOf { tokenEstimator(it.text) }
            return PackedContributions(nonBlank, emptyList(), total)
        }
        val effectiveBudget = budgetTokens.coerceAtLeast(0)
        val included = mutableListOf<PromptContribution>()
        val dropped = mutableListOf<DroppedContribution>()
        var used = 0

        for (contribution in nonBlank) {
            val rawTokens = tokenEstimator(contribution.text)
            val perItemCap = contribution.maxTokens
            val cappedText = if (perItemCap != null && rawTokens > perItemCap) {
                trimToApproxTokens(contribution.text, perItemCap)
            } else {
                contribution.text
            }
            val itemTokens = tokenEstimator(cappedText)
            if (used + itemTokens <= effectiveBudget) {
                included += if (cappedText == contribution.text) {
                    contribution
                } else {
                    contribution.copy(text = cappedText)
                }
                used += itemTokens
            } else if (contribution.truncation == TruncationStrategy.TAIL_TRIM_ITEM && effectiveBudget > used) {
                val remaining = effectiveBudget - used
                val trimmed = trimToApproxTokens(cappedText, remaining)
                val trimmedTokens = tokenEstimator(trimmed)
                if (trimmed.isNotBlank() && used + trimmedTokens <= effectiveBudget) {
                    included += contribution.copy(text = trimmed)
                    used += trimmedTokens
                } else {
                    dropped += DroppedContribution(contribution, itemTokens, "Exceeded token budget ($effectiveBudget)")
                }
            } else {
                dropped += DroppedContribution(contribution, itemTokens, "Exceeded token budget ($effectiveBudget)")
            }
        }
        return PackedContributions(included, dropped, used)
    }

    private fun trimToApproxTokens(text: String, maxTokens: Int): String {
        if (maxTokens <= 0) return ""
        val maxChars = maxTokens * 4
        return if (text.length <= maxChars) text else text.take(maxChars).trimEnd()
    }
}
