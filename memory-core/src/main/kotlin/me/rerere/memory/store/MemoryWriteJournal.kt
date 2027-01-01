package me.rerere.memory.store

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class JournalOperation {
    @SerialName("create")
    CREATE,

    @SerialName("update")
    UPDATE,

    @SerialName("delete")
    DELETE,

    @SerialName("reorder")
    REORDER,

    @SerialName("switch")
    SWITCH,
}

/**
 * Audit and undo log entry for a single memory write (§8.1 `journal` table).
 */
@Serializable
data class JournalEntry(
    val id: Long = 0L,
    val jobId: String,
    val pluginId: String,
    val scopeKey: String,
    val seq: Int = 0,
    val op: JournalOperation,
    val itemRef: String,
    val beforeJson: String? = null,
    val afterJson: String? = null,
    val summary: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val undoneAtMillis: Long? = null,
) {
    val isUndone: Boolean
        get() = undoneAtMillis != null
}

/**
 * Append-only write journal supporting per-edit and per-job Undo (§8.1, §8.2).
 */
interface MemoryWriteJournal {
    suspend fun append(entry: JournalEntry): JournalEntry

    suspend fun latestUndoable(scopeKey: String, pluginId: String? = null): JournalEntry?

    suspend fun listEntries(
        scopeKey: String,
        pluginId: String? = null,
        limit: Int = 50,
        includeUndone: Boolean = false,
    ): List<JournalEntry>

    suspend fun listJobEntries(jobId: String, scopeKey: String): List<JournalEntry>

    suspend fun markUndone(entryId: Long, undoneAtMillis: Long = System.currentTimeMillis()): Boolean

    suspend fun clearScope(scopeKey: String, pluginId: String? = null)
}

/**
 * Thread-safe in-memory journal implementation (used by JVM tests and fallback runtimes).
 */
class InMemoryWriteJournal : MemoryWriteJournal {
    private val mutex = Mutex()
    private val entries = mutableListOf<JournalEntry>()
    private var nextId = 1L

    override suspend fun append(entry: JournalEntry): JournalEntry = mutex.withLock {
        val assigned = if (entry.id > 0L) entry else entry.copy(id = nextId++)
        entries += assigned
        assigned
    }

    override suspend fun latestUndoable(scopeKey: String, pluginId: String?): JournalEntry? =
        mutex.withLock {
            entries.asReversed().firstOrNull { entry ->
                entry.scopeKey == scopeKey &&
                    (pluginId == null || entry.pluginId == pluginId) &&
                    !entry.isUndone
            }
        }

    override suspend fun listEntries(
        scopeKey: String,
        pluginId: String?,
        limit: Int,
        includeUndone: Boolean,
    ): List<JournalEntry> = mutex.withLock {
        entries.asReversed()
            .asSequence()
            .filter { entry ->
                entry.scopeKey == scopeKey &&
                    (pluginId == null || entry.pluginId == pluginId) &&
                    (includeUndone || !entry.isUndone)
            }
            .take(limit.coerceAtLeast(0))
            .toList()
    }

    override suspend fun listJobEntries(jobId: String, scopeKey: String): List<JournalEntry> =
        mutex.withLock {
            entries.filter { it.jobId == jobId && it.scopeKey == scopeKey && !it.isUndone }
                .sortedWith(compareByDescending<JournalEntry> { it.seq }.thenByDescending { it.id })
        }

    override suspend fun markUndone(entryId: Long, undoneAtMillis: Long): Boolean = mutex.withLock {
        val index = entries.indexOfFirst { it.id == entryId }
        if (index < 0) return@withLock false
        val existing = entries[index]
        if (existing.isUndone) return@withLock false
        entries[index] = existing.copy(undoneAtMillis = undoneAtMillis)
        true
    }

    override suspend fun clearScope(scopeKey: String, pluginId: String?) {
        mutex.withLock {
            entries.removeAll { entry ->
                entry.scopeKey == scopeKey && (pluginId == null || entry.pluginId == pluginId)
            }
        }
    }
}
