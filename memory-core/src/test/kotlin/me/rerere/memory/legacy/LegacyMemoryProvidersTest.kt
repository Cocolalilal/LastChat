package me.rerere.memory.legacy

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import me.rerere.memory.provider.JobContext
import me.rerere.memory.provider.JobOutcome
import me.rerere.memory.provider.MemoryProviderManager
import me.rerere.memory.provider.PresetIds
import me.rerere.memory.provider.PromptBuildContext
import me.rerere.memory.provider.SleepWindow
import me.rerere.memory.provider.ToolCallContext
import me.rerere.memory.provider.ToolSchemaContext
import me.rerere.memory.provider.TurnRef
import me.rerere.memory.store.InMemoryWriteJournal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyMemoryProvidersTest {

    private class FakeLegacyBridge : LegacyMemoryBridge {
        val core = mutableListOf<LegacyMemoryRecord>()
        val episodes = mutableListOf<LegacyMemoryRecord>()
        val recentToday = mutableListOf<LegacyRecentConversation>()
        var nextCoreId = 1
        var nextEpisodeId = 1

        var lastRagQuery: String? = null
        var lastRagLimit: Int? = null
        var scheduledConsolidations = mutableListOf<Triple<String, String, Int>>()
        var periodicCatchUpCalls = 0
        var lastSearchQuery: String? = null

        override suspend fun getCombinedMemories(assistantId: String): List<LegacyMemoryRecord> =
            core.toList() + episodes.toList()

        override suspend fun retrieveRelevantMemories(
            assistantId: String,
            query: String,
            limit: Int,
            similarityThreshold: Float,
            includeCore: Boolean,
            includeEpisodes: Boolean,
        ): List<LegacyMemoryRecord> {
            lastRagQuery = query
            lastRagLimit = limit
            val pool = buildList {
                if (includeCore) addAll(core)
                if (includeEpisodes) addAll(episodes)
            }
            return pool.filter { it.content.contains(query, ignoreCase = true) }.take(limit)
        }

        override suspend fun getRecentTodayConversations(
            assistantId: String,
            excludeConversationId: String,
            limit: Int,
        ): List<LegacyRecentConversation> =
            recentToday.filter { it.conversationId != excludeConversationId }.take(limit)

        override suspend fun getCoreMemoryById(id: Int): LegacyMemoryRecord? =
            core.firstOrNull { it.id == id }

        override suspend fun getEpisodeById(episodeId: Int): LegacyMemoryRecord? =
            episodes.firstOrNull { it.id == -episodeId }

        override suspend fun createCoreMemory(assistantId: String, content: String): LegacyMemoryRecord {
            val rec = LegacyMemoryRecord(id = nextCoreId++, content = content, type = LegacyMemoryRecordType.CORE, timestampMillis = 1000L)
            core += rec
            return rec
        }

        override suspend fun updateCoreMemory(id: Int, content: String): LegacyMemoryRecord {
            val idx = core.indexOfFirst { it.id == id }
            if (idx < 0) error("Memory not found")
            val updated = core[idx].copy(content = content)
            core[idx] = updated
            return updated
        }

        override suspend fun deleteCoreMemory(id: Int) {
            core.removeAll { it.id == id }
        }

        override suspend fun restoreCoreMemory(assistantId: String, snapshot: LegacyMemoryRecord): LegacyMemoryRecord {
            val restored = snapshot.copy(id = nextCoreId++)
            core += restored
            return restored
        }

        override suspend fun updateEpisodeContent(episodeId: Int, content: String): LegacyMemoryRecord {
            val idx = episodes.indexOfFirst { it.id == -episodeId }
            if (idx < 0) error("Episode not found")
            val updated = episodes[idx].copy(content = content)
            episodes[idx] = updated
            return updated
        }

        override suspend fun deleteEpisode(episodeId: Int) {
            episodes.removeAll { it.id == -episodeId }
        }

        override suspend fun restoreEpisode(assistantId: String, snapshot: LegacyMemoryRecord): LegacyMemoryRecord {
            val id = nextEpisodeId++
            val restored = snapshot.copy(id = -id, type = LegacyMemoryRecordType.EPISODIC)
            episodes += restored
            return restored
        }

        override suspend fun searchMemory(
            assistantId: String,
            query: String,
            limit: Int,
            timeRange: String?,
        ): JsonElement {
            lastSearchQuery = query
            return buildJsonObject {
                put("summary", JsonPrimitive("Found recall for $query"))
            }
        }

        override suspend fun scheduleConversationConsolidation(
            assistantId: String,
            conversationId: String,
            delayMinutes: Int,
        ): Boolean {
            scheduledConsolidations += Triple(assistantId, conversationId, delayMinutes)
            return true
        }

        override suspend fun runPeriodicConsolidationCatchUp(): Boolean {
            periodicCatchUpCalls++
            return true
        }
    }

    @Test
    fun `basic provider retrieval all caps at 50 core memories and adds recent chats on short chats`() = runBlocking {
        val bridge = FakeLegacyBridge()
        repeat(60) { index ->
            bridge.createCoreMemory("asst-1", "Fact #$index")
        }
        bridge.recentToday += LegacyRecentConversation("conv-other", "Morning Planning", 1_700_000_000_000L)

        val provider = LegacyBasicMemoryProvider(bridge)
        val setting = LegacyMemoryPresetMapper.toProviderSetting(
            LegacyMemoryFlags(
                enableMemory = true,
                useRagMemoryRetrieval = false,
                enableRecentChatsReference = true,
            )
        )

        val contributions = provider.onPromptBuild(
            setting,
            PromptBuildContext(
                assistantId = "asst-1",
                conversationId = "conv-current",
                lastUserMessage = "hi",
                conversationMessageCount = 1,
                modelSupportsTools = true,
                nowMillis = 1_700_000_000_000L,
            ),
        )
        assertEquals(1, contributions.size)
        val text = contributions.first().text
        assertTrue(text.contains("## Memories"))
        assertTrue(text.contains("- [ID: 1] Fact #0"))
        assertTrue(text.contains("- [ID: 50] Fact #49"))
        assertFalse(text.contains("- [ID: 51] Fact #50"))
        assertTrue(text.contains("Participated in conversation: Morning Planning"))
        assertTrue(text.contains("## Memory Tool"))
    }

    @Test
    fun `rag mode routes to retrieveRelevantMemories with unlimited limit mapping`() = runBlocking {
        val bridge = FakeLegacyBridge()
        bridge.createCoreMemory("asst-1", "User loves espresso")
        bridge.createCoreMemory("asst-1", "User lives in Oradea")

        val provider = LegacyBasicMemoryProvider(bridge)
        val setting = LegacyMemoryPresetMapper.toProviderSetting(
            LegacyMemoryFlags(
                enableMemory = true,
                useRagMemoryRetrieval = true,
                ragLimit = 55, // > 50 means unlimited (9999)
                ragSimilarityThreshold = 0.45f,
            )
        )

        val contributions = provider.onPromptBuild(
            setting,
            PromptBuildContext(
                assistantId = "asst-1",
                conversationId = "conv-1",
                lastUserMessage = "espresso",
                modelSupportsTools = false,
            ),
        )
        assertEquals("espresso", bridge.lastRagQuery)
        assertEquals(9999, bridge.lastRagLimit)
        assertTrue(contributions.single().text.contains("User loves espresso"))
        assertFalse(contributions.single().text.contains("Oradea"))
        assertFalse(contributions.single().text.contains("## Memory Tool"))
    }

    @Test
    fun `tool schema and tool calls route to legacy bridge and record journal entries`() = runBlocking {
        val bridge = FakeLegacyBridge()
        val journal = InMemoryWriteJournal()
        val provider = LegacyBasicMemoryProvider(bridge)
        val setting = LegacyMemoryPresetMapper.toProviderSetting(
            LegacyMemoryFlags(
                enableMemory = true,
                enableMemorySearchTool = true,
            )
        )

        val tools = provider.onToolSchema(setting, ToolSchemaContext(assistantId = "asst-1", modelSupportsTools = true))
        assertEquals(listOf("create_memory", "edit_memory", "delete_memory", "search_memory"), tools.map { it.name })

        val ctx = ToolCallContext(assistantId = "asst-1", conversationId = "conv-1", journal = journal, nowMillis = 2000L)
        val createdRes = provider.onToolCall(
            setting,
            ctx,
            "create_memory",
            buildJsonObject { put("content", JsonPrimitive("Favorite drink is matcha")) },
        )
        assertTrue(createdRes.ok)
        val createdId = (createdRes.payload as JsonObject)["id"]?.let { (it as JsonPrimitive).intOrNull }!!

        val editedRes = provider.onToolCall(
            setting,
            ctx,
            "edit_memory",
            buildJsonObject {
                put("id", JsonPrimitive(createdId))
                put("content", JsonPrimitive("Favorite drink is flat white"))
            },
        )
        assertTrue(editedRes.ok)
        assertEquals(
            "Favorite drink is matcha",
            ((editedRes.payload as JsonObject)["before_content"] as JsonPrimitive).contentOrNull,
        )

        val searchRes = provider.onToolCall(
            setting,
            ctx,
            "search_memory",
            buildJsonObject { put("query", JsonPrimitive("drink")) },
        )
        assertTrue(searchRes.ok)
        assertEquals("drink", bridge.lastSearchQuery)

        val deleteEpisodeRes = provider.onToolCall(
            setting,
            ctx,
            "delete_memory",
            buildJsonObject { put("id", JsonPrimitive(-5)) },
        )
        assertFalse(deleteEpisodeRes.ok)
        assertEquals("E_READ_ONLY", deleteEpisodeRes.errorCode)

        assertEquals(2, journal.listEntries(scopeKey = "asst-1").size)
    }

    @Test
    fun `basic is noop on turn complete while advanced schedules consolidation and sleep catch-up`() = runBlocking {
        val bridge = FakeLegacyBridge()
        val manager = MemoryProviderManager().apply {
            registerProvider(LegacyBasicMemoryProvider(bridge))
            registerProvider(LegacyAdvancedMemoryProvider(bridge))
        }

        val basicSetting = LegacyMemoryPresetMapper.toProviderSetting(
            LegacyMemoryFlags(enableMemory = true, enableMemoryConsolidation = false)
        )
        val advancedSetting = LegacyMemoryPresetMapper.toProviderSetting(
            LegacyMemoryFlags(enableMemory = true, enableMemoryConsolidation = true, consolidationDelayMinutes = 20)
        )

        val basicProvider = manager.getProviderForSetting(basicSetting)
        val advancedProvider = manager.getProviderForSetting(advancedSetting)
        assertEquals(PresetIds.LASTCHAT_BASIC, basicProvider.descriptor.id)
        assertEquals(PresetIds.LASTCHAT_ADVANCED, advancedProvider.descriptor.id)

        val turn = TurnRef(conversationId = "conv-42", assistantId = "asst-1", meaningfulMessageCount = 6)
        val jobCtx = JobContext(jobId = "job-1", assistantId = "asst-1", conversationId = "conv-42")

        assertEquals(JobOutcome.Noop, basicProvider.onTurnComplete(basicSetting, jobCtx, turn))
        assertTrue(bridge.scheduledConsolidations.isEmpty())

        val outcome = advancedProvider.onTurnComplete(advancedSetting, jobCtx, turn)
        assertTrue(outcome is JobOutcome.Scheduled)
        assertEquals(listOf(Triple("asst-1", "conv-42", 20)), bridge.scheduledConsolidations)

        val sleepOutcome = advancedProvider.onSleep(advancedSetting, jobCtx, SleepWindow())
        assertTrue(sleepOutcome is JobOutcome.Scheduled)
        assertEquals(1, bridge.periodicCatchUpCalls)
    }
}
