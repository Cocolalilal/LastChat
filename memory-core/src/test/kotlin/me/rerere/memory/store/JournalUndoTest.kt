package me.rerere.memory.store

import kotlinx.coroutines.runBlocking
import me.rerere.memory.legacy.LegacyBasicMemoryProvider
import me.rerere.memory.legacy.LegacyMemoryBridge
import me.rerere.memory.legacy.LegacyMemoryFlags
import me.rerere.memory.legacy.LegacyMemoryPresetMapper
import me.rerere.memory.legacy.LegacyMemoryRecord
import me.rerere.memory.legacy.LegacyMemoryRecordType
import me.rerere.memory.legacy.LegacyUndoApplier
import me.rerere.memory.provider.JobContext
import me.rerere.memory.provider.ManualEdit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalUndoTest {

    private class InMemoryLegacyBridge : LegacyMemoryBridge {
        val core = mutableListOf<LegacyMemoryRecord>()
        val episodes = mutableListOf<LegacyMemoryRecord>()
        private var nextCoreId = 1
        private var nextEpisodeId = 1

        override suspend fun getCombinedMemories(assistantId: String): List<LegacyMemoryRecord> =
            core + episodes

        override suspend fun retrieveRelevantMemories(
            assistantId: String,
            query: String,
            limit: Int,
            similarityThreshold: Float,
            includeCore: Boolean,
            includeEpisodes: Boolean,
        ): List<LegacyMemoryRecord> = getCombinedMemories(assistantId).take(limit)

        override suspend fun getCoreMemoryById(id: Int): LegacyMemoryRecord? =
            core.firstOrNull { it.id == id }

        override suspend fun getEpisodeById(episodeId: Int): LegacyMemoryRecord? =
            episodes.firstOrNull { it.id == -episodeId }

        override suspend fun createCoreMemory(assistantId: String, content: String): LegacyMemoryRecord {
            val rec = LegacyMemoryRecord(id = nextCoreId++, content = content, type = LegacyMemoryRecordType.CORE, timestampMillis = 1234L)
            core += rec
            return rec
        }

        override suspend fun updateCoreMemory(id: Int, content: String): LegacyMemoryRecord {
            val idx = core.indexOfFirst { it.id == id }
            if (idx < 0) error("Core memory $id not found")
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

        fun seedEpisode(content: String, significance: Int = 7, timestampMillis: Long = 5555L): LegacyMemoryRecord {
            val rec = LegacyMemoryRecord(
                id = -(nextEpisodeId++),
                content = content,
                type = LegacyMemoryRecordType.EPISODIC,
                timestampMillis = timestampMillis,
                significance = significance,
                conversationId = "conv-9",
            )
            episodes += rec
            return rec
        }

        override suspend fun updateEpisodeContent(episodeId: Int, content: String): LegacyMemoryRecord {
            val idx = episodes.indexOfFirst { it.id == -episodeId }
            if (idx < 0) error("Episode $episodeId not found")
            val updated = episodes[idx].copy(content = content)
            episodes[idx] = updated
            return updated
        }

        override suspend fun deleteEpisode(episodeId: Int) {
            episodes.removeAll { it.id == -episodeId }
        }

        override suspend fun restoreEpisode(assistantId: String, snapshot: LegacyMemoryRecord): LegacyMemoryRecord {
            val restored = snapshot.copy(id = -(nextEpisodeId++), type = LegacyMemoryRecordType.EPISODIC)
            episodes += restored
            return restored
        }
    }

    @Test
    fun `undo restores create, update, and delete on core memories in LIFO order`() = runBlocking {
        val bridge = InMemoryLegacyBridge()
        val journal = InMemoryWriteJournal()
        val undoLog = UndoLog(journal)
        val applier = LegacyUndoApplier(bridge)
        val provider = LegacyBasicMemoryProvider(bridge)
        val setting = LegacyMemoryPresetMapper.toProviderSetting(LegacyMemoryFlags(enableMemory = true))
        val ctx = JobContext(jobId = "manual-1", assistantId = "asst-1", journal = journal, nowMillis = 1000L)

        // 1. Create
        provider.onManualEdit(setting, ctx, ManualEdit.Create("core", "Initial note"))
        assertEquals(listOf("Initial note"), bridge.core.map { it.content })
        val id = bridge.core.single().id

        // 2. Edit
        provider.onManualEdit(setting, ctx, ManualEdit.Update(id.toString(), "core", "Updated note"))
        assertEquals(listOf("Updated note"), bridge.core.map { it.content })

        // 3. Delete
        provider.onManualEdit(setting, ctx, ManualEdit.Delete(id.toString(), "core"))
        assertTrue(bridge.core.isEmpty())

        // Undo Delete -> restores "Updated note"
        val undoDelete = undoLog.undoLatest(scopeKey = "asst-1", applier = applier)
        assertTrue(undoDelete is UndoResult.Applied)
        assertEquals(listOf("Updated note"), bridge.core.map { it.content })

        // Also test direct edit undo on existing id
        val currentId = bridge.core.single().id
        provider.onManualEdit(setting, ctx, ManualEdit.Update(currentId.toString(), "core", "Edited again"))
        assertEquals(listOf("Edited again"), bridge.core.map { it.content })
        val undoEdit = undoLog.undoLatest(scopeKey = "asst-1", applier = applier)
        assertTrue(undoEdit is UndoResult.Applied)
        assertEquals(listOf("Updated note"), bridge.core.map { it.content })
    }

    @Test
    fun `undo restores deleted and edited episodic memories`() = runBlocking {
        val bridge = InMemoryLegacyBridge()
        val seeded = bridge.seedEpisode("Discussed travel plans to Japan", significance = 8, timestampMillis = 9999L)
        val journal = InMemoryWriteJournal()
        val undoLog = UndoLog(journal)
        val applier = LegacyUndoApplier(bridge)
        val provider = LegacyBasicMemoryProvider(bridge)
        val setting = LegacyMemoryPresetMapper.toProviderSetting(LegacyMemoryFlags(enableMemory = true))
        val ctx = JobContext(jobId = "manual-ep", assistantId = "asst-1", journal = journal)

        provider.onManualEdit(setting, ctx, ManualEdit.Update(seeded.id.toString(), "episodic", "Edited episode"))
        assertEquals("Edited episode", bridge.episodes.single().content)

        val undoEdit = undoLog.undoLatest(scopeKey = "asst-1", applier = applier)
        assertTrue(undoEdit is UndoResult.Applied)
        assertEquals("Discussed travel plans to Japan", bridge.episodes.single().content)

        provider.onManualEdit(setting, ctx, ManualEdit.Delete(seeded.id.toString(), "episodic"))
        assertTrue(bridge.episodes.isEmpty())

        val undoDelete = undoLog.undoLatest(scopeKey = "asst-1", applier = applier)
        assertTrue(undoDelete is UndoResult.Applied)
        assertEquals(1, bridge.episodes.size)
        assertEquals("Discussed travel plans to Japan", bridge.episodes.single().content)
        assertEquals(8, bridge.episodes.single().significance)
        assertEquals(9999L, bridge.episodes.single().timestampMillis)

        assertEquals(UndoResult.NothingToUndo, undoLog.undoLatest(scopeKey = "asst-1", applier = applier))
    }

    @Test
    fun `failed undo leaves journal entry pending instead of marking it undone`() = runBlocking {
        val journal = InMemoryWriteJournal()
        val undoLog = UndoLog(journal)
        journal.append(
            JournalEntry(
                jobId = "j1",
                pluginId = "lastchat.basic",
                scopeKey = "asst-1",
                op = JournalOperation.UPDATE,
                itemRef = "legacy:core:99",
                beforeJson = null,
                afterJson = null,
                summary = "Broken entry",
            )
        )

        val result = undoLog.undoLatest(scopeKey = "asst-1") { "Simulated storage failure" }
        assertTrue(result is UndoResult.Failed)
        assertNotNull(undoLog.peekLatest("asst-1"))

        val secondAttempt = undoLog.undoLatest(scopeKey = "asst-1") { null }
        assertTrue(secondAttempt is UndoResult.Applied)
        assertNull(undoLog.peekLatest("asst-1"))
    }
}
