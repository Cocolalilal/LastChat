package me.rerere.memory.provider

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import me.rerere.memory.budget.ContributionCacheMode
import me.rerere.memory.budget.ContributionPacker
import me.rerere.memory.budget.PromptContribution
import me.rerere.memory.budget.PromptSlot
import me.rerere.memory.budget.TruncationStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryProviderSettingSerializationTest {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `packaged and remote MemoryProviderSetting serialize polymorphically`() {
        val packaged: MemoryProviderSetting = MemoryProviderSetting.Packaged(
            packageId = PresetIds.LASTCHAT_ADVANCED,
            version = SemVer(1, 2, 3),
            hash = "sha256:abc123",
            enabled = true,
            grantedPermissions = setOf("legacy", "background"),
            userConfig = buildJsonObject {
                put("retrieval", JsonPrimitive("rag"))
                put("rag_limit", JsonPrimitive(20))
            },
            overlay = buildJsonObject {
                put("all_limit", JsonPrimitive(100))
            },
            userLimits = UserLimits(
                maxWaitBeforeReplyMs = 1500L,
                dailySpendUsd = 0.50,
                askBeforeDeletes = true,
            ),
        )

        val remote: MemoryProviderSetting = MemoryProviderSetting.Remote(
            packageId = "community.mem0-cloud",
            name = "Mem0 Cloud",
            endpointUrl = "https://api.mem0.ai/mcp",
            protocol = RemoteMemoryProtocol.MCP,
            headers = mapOf("X-Client" to "LastChat"),
            enabled = true,
            grantedPermissions = setOf("net"),
        )

        val encoded = json.encodeToString(listOf(packaged, remote))
        assertTrue(encoded.contains("\"type\":\"packaged\""))
        assertTrue(encoded.contains("\"type\":\"remote\""))

        val decoded = json.decodeFromString<List<MemoryProviderSetting>>(encoded)
        assertEquals(2, decoded.size)
        assertEquals(packaged, decoded[0])
        assertEquals(remote, decoded[1])
    }

    @Test
    fun `default UserLimits has every guardrail disabled by default`() {
        val defaults = UserLimits()
        assertNull(defaults.maxWaitBeforeReplyMs)
        assertNull(defaults.dailySpendUsd)
        assertNull(defaults.maxCallsPerAgentRun)
        assertNull(defaults.maxPromptTokens)
        assertFalse(defaults.askBeforeDeletes)
        assertFalse(defaults.protectUserEditedMemories)
        assertFalse(defaults.blockSuspectedInjection)
        assertFalse(defaults.askBeforeFictionToRealWrite)
    }

    @Test
    fun `ContributionPacker preserves provider order and reports dropped contributions`() {
        val first = PromptContribution(
            providerId = "sys.one",
            slot = PromptSlot.SYSTEM_PINNED,
            text = "A".repeat(40), // ~10 tokens
            cache = ContributionCacheMode.FROZEN_PER_SESSION,
        )
        val second = PromptContribution(
            providerId = "sys.two",
            slot = PromptSlot.MEMORY_SECTION,
            text = "B".repeat(80), // ~20 tokens
            truncation = TruncationStrategy.DROP_LOWEST_SCORE,
        )
        val packed = ContributionPacker.pack(listOf(first, second), budgetTokens = 15)
        assertEquals(1, packed.included.size)
        assertEquals("sys.one", packed.included.first().providerId)
        assertEquals(1, packed.dropped.size)
        assertEquals("sys.two", packed.dropped.first().contribution.providerId)
    }
}
