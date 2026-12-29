package me.rerere.rikkahub.ui.components.ai

import me.rerere.ai.provider.ReasoningConfig
import me.rerere.ai.provider.ReasoningModeType
import me.rerere.rikkahub.R

internal data class AiPowerBudgetPreset(val labelRes: Int, val tokens: Int)

/** Only offer distinct provider-declared positive presets, never request unsupported budgets. */
internal fun aiPowerBudgetPresets(config: ReasoningConfig): List<AiPowerBudgetPreset> {
    if (config.type != ReasoningModeType.BUDGET || config.maxTokens < config.minTokens) return emptyList()
    val budgets = config.presetTokens.filter { it > 0 && it in config.minTokens..config.maxTokens }
        .distinct().sorted()
    if (budgets.isEmpty()) return emptyList()
    val labels = when (budgets.size) {
        1 -> listOf(R.string.ai_power_max)
        2 -> listOf(R.string.ai_power_low, R.string.ai_power_max)
        3 -> listOf(R.string.ai_power_low, R.string.ai_power_standard, R.string.ai_power_max)
        else -> listOf(R.string.ai_power_low, R.string.ai_power_standard, R.string.ai_power_pro, R.string.ai_power_max)
    }
    return labels.mapIndexed { i, label ->
        val budgetIndex = if (labels.size == 1) budgets.lastIndex else
            i * budgets.lastIndex / (labels.lastIndex)
        AiPowerBudgetPreset(label, budgets[budgetIndex])
    }
}
