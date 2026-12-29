package me.rerere.ai.provider

import me.rerere.ai.core.ReasoningLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AiPowerEffortTest {
    @Test fun exactProviderCapabilities() {
        val config = ReasoningConfig(type = ReasoningModeType.EFFORT,
            supportedLevels = listOf("low", "medium", "high", "xhigh"))
        assertEquals("low", config.explicitEffortOrNull(ReasoningLevel.LOW))
        assertEquals("medium", config.explicitEffortOrNull(ReasoningLevel.MEDIUM))
        assertEquals("high", config.explicitEffortOrNull(ReasoningLevel.HIGH))
        assertEquals("xhigh", config.explicitEffortOrNull(ReasoningLevel.MAX))
        assertNull(config.copy(supportedLevels = listOf("low")).explicitEffortOrNull(ReasoningLevel.MAX))
        assertNull(config.explicitEffortOrNull(ReasoningLevel.AUTO))
        assertNull(config.explicitEffortOrNull(ReasoningLevel.OFF))
    }
    @Test fun binaryAndBudgetDoNotSendGenericEffort() {
        assertNull(ReasoningConfig(type = ReasoningModeType.BINARY).explicitEffortOrNull(ReasoningLevel.HIGH))
        assertNull(ReasoningConfig(type = ReasoningModeType.BUDGET).explicitEffortOrNull(ReasoningLevel.MEDIUM))
        assertEquals("high", (null as ReasoningConfig?).explicitEffortOrNull(ReasoningLevel.HIGH))
        assertNull((null as ReasoningConfig?).explicitEffortOrNull(ReasoningLevel.MAX))
        assertNull(ReasoningConfig().explicitEffortOrNull(ReasoningLevel.MAX))
    }
}
