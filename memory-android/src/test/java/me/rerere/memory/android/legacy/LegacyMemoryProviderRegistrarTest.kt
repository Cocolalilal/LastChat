package me.rerere.memory.android.legacy

import me.rerere.memory.legacy.LegacyMemoryBridge
import me.rerere.memory.legacy.LegacyMemoryRecord
import me.rerere.memory.provider.MemoryProviderManager
import me.rerere.memory.provider.PresetIds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyMemoryProviderRegistrarTest {

    private val stubBridge = object : LegacyMemoryBridge {
        override suspend fun getCombinedMemories(assistantId: String): List<LegacyMemoryRecord> = emptyList()
        override suspend fun retrieveRelevantMemories(
            assistantId: String,
            query: String,
            limit: Int,
            similarityThreshold: Float,
            includeCore: Boolean,
            includeEpisodes: Boolean,
        ): List<LegacyMemoryRecord> = emptyList()
        override suspend fun getCoreMemoryById(id: Int): LegacyMemoryRecord? = null
        override suspend fun createCoreMemory(assistantId: String, content: String): LegacyMemoryRecord =
            LegacyMemoryRecord(id = 1, content = content)
        override suspend fun updateCoreMemory(id: Int, content: String): LegacyMemoryRecord =
            LegacyMemoryRecord(id = id, content = content)
        override suspend fun deleteCoreMemory(id: Int) = Unit
        override suspend fun updateEpisodeContent(episodeId: Int, content: String): LegacyMemoryRecord =
            LegacyMemoryRecord(id = -episodeId, content = content, type = 1)
        override suspend fun deleteEpisode(episodeId: Int) = Unit
        override suspend fun restoreEpisode(assistantId: String, snapshot: LegacyMemoryRecord): LegacyMemoryRecord =
            snapshot
    }

    @Test
    fun `registerLegacyPresets registers both Basic and Advanced presets on MemoryProviderManager`() {
        val manager = LegacyMemoryProviderRegistrar.registerLegacyPresets(
            manager = MemoryProviderManager(),
            bridge = stubBridge,
        )

        assertTrue(manager.hasProvider(PresetIds.LASTCHAT_BASIC))
        assertTrue(manager.hasProvider(PresetIds.LASTCHAT_ADVANCED))
        assertEquals(
            setOf(PresetIds.LASTCHAT_BASIC, PresetIds.LASTCHAT_ADVANCED),
            manager.registeredProviderIds(),
        )
        assertEquals(
            listOf(PresetIds.LASTCHAT_BASIC, PresetIds.LASTCHAT_ADVANCED),
            manager.availablePresets().map { it.descriptor.id },
        )
    }
}
