package me.rerere.rikkahub.ui.components.ai

import me.rerere.ai.provider.ReasoningConfig
import me.rerere.ai.provider.ReasoningModeType
import me.rerere.rikkahub.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiPowerBudgetPresetsTest {
    @Test fun fourDistinctBoundedPresets() {
        val options = aiPowerBudgetPresets(ReasoningConfig(
            type = ReasoningModeType.BUDGET, minTokens = 1024, maxTokens = 32000,
            presetTokens = listOf(64000, 32000, 16000, 4096, 1024, 0, 1024)))
        assertEquals(listOf(R.string.ai_power_low, R.string.ai_power_standard, R.string.ai_power_pro, R.string.ai_power_max), options.map { it.labelRes })
        assertEquals(listOf(1024, 4096, 16000, 32000), options.map { it.tokens })
    }
    @Test fun noDuplicateOrUnsupportedPower() {
        val options = aiPowerBudgetPresets(ReasoningConfig(
            type = ReasoningModeType.BUDGET, minTokens = 4096, maxTokens = 4096,
            presetTokens = listOf(0, 1024, 4096, 32000, 4096)))
        assertEquals(listOf(AiPowerBudgetPreset(R.string.ai_power_max, 4096)), options)
        assertTrue(aiPowerBudgetPresets(ReasoningConfig(type = ReasoningModeType.BINARY)).isEmpty())
        assertTrue(aiPowerBudgetPresets(ReasoningConfig(type = ReasoningModeType.BUDGET, minTokens = 10, maxTokens = 5)).isEmpty())
    }
}
