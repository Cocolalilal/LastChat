package me.rerere.memory.store

/**
 * Callback that applies the inverse of a [JournalEntry] against the underlying memory store.
 */
fun interface UndoApplier {
    /**
     * Reverts [entry]. Returns null on success or a human-readable error message on failure.
     */
    suspend fun revert(entry: JournalEntry): String?
}

sealed interface UndoResult {
    data object NothingToUndo : UndoResult

    data class Applied(
        val entry: JournalEntry,
        val message: String,
    ) : UndoResult

    data class BatchApplied(
        val entries: List<JournalEntry>,
        val message: String,
    ) : UndoResult

    data class Failed(
        val entry: JournalEntry,
        val reason: String,
    ) : UndoResult
}

/**
 * Executes reversible Undo over a [MemoryWriteJournal] (§2.3 Principle 4, §8.1).
 */
class UndoLog(
    private val journal: MemoryWriteJournal,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun peekLatest(scopeKey: String, pluginId: String? = null): JournalEntry? =
        journal.latestUndoable(scopeKey = scopeKey, pluginId = pluginId)

    suspend fun undoLatest(
        scopeKey: String,
        pluginId: String? = null,
        applier: UndoApplier,
    ): UndoResult {
        val entry = journal.latestUndoable(scopeKey = scopeKey, pluginId = pluginId)
            ?: return UndoResult.NothingToUndo
        val failure = runCatching { applier.revert(entry) }
            .getOrElse { throwable -> throwable.message ?: throwable::class.simpleName ?: "Undo failed" }
        if (failure != null) {
            return UndoResult.Failed(entry = entry, reason = failure)
        }
        val undoneAt = clock()
        journal.markUndone(entry.id, undoneAt)
        return UndoResult.Applied(
            entry = entry.copy(undoneAtMillis = undoneAt),
            message = entry.summary.ifBlank { "Undid ${entry.op.name.lowercase()} on ${entry.itemRef}" },
        )
    }

    suspend fun undoJob(
        jobId: String,
        scopeKey: String,
        applier: UndoApplier,
    ): UndoResult {
        val jobEntries = journal.listJobEntries(jobId = jobId, scopeKey = scopeKey)
        if (jobEntries.isEmpty()) return UndoResult.NothingToUndo
        val undone = mutableListOf<JournalEntry>()
        for (entry in jobEntries) {
            val failure = runCatching { applier.revert(entry) }
                .getOrElse { throwable -> throwable.message ?: throwable::class.simpleName ?: "Undo failed" }
            if (failure != null) {
                return UndoResult.Failed(entry = entry, reason = failure)
            }
            val undoneAt = clock()
            journal.markUndone(entry.id, undoneAt)
            undone += entry.copy(undoneAtMillis = undoneAt)
        }
        return UndoResult.BatchApplied(
            entries = undone,
            message = "Undid ${undone.size} memory change(s)",
        )
    }
}
