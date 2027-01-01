package me.rerere.memory.android.db

import android.content.ContentValues
import android.database.Cursor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.rerere.memory.store.JournalEntry
import me.rerere.memory.store.JournalOperation
import me.rerere.memory.store.MemoryWriteJournal

/**
 * Durable WAL-backed [MemoryWriteJournal] storing before/after snapshots in `memory_plugins.db` (§8.1).
 */
class SqliteMemoryWriteJournal(
    private val dbHelper: MemoryPluginsDbHelper,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : MemoryWriteJournal {

    override suspend fun append(entry: JournalEntry): JournalEntry = withContext(ioDispatcher) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("job_id", entry.jobId)
            put("plugin_id", entry.pluginId)
            put("scope_key", entry.scopeKey)
            put("seq", entry.seq)
            put("op", entry.op.name)
            put("item_ref", entry.itemRef)
            if (entry.beforeJson != null) put("before_json", entry.beforeJson) else putNull("before_json")
            if (entry.afterJson != null) put("after_json", entry.afterJson) else putNull("after_json")
            put("summary", entry.summary)
            put("at", entry.createdAtMillis)
            if (entry.undoneAtMillis != null) put("undone_at", entry.undoneAtMillis) else putNull("undone_at")
        }
        val rowId = db.insertOrThrow("journal", null, values)
        entry.copy(id = rowId)
    }

    override suspend fun latestUndoable(scopeKey: String, pluginId: String?): JournalEntry? =
        withContext(ioDispatcher) {
            val db = dbHelper.readableDatabase
            val selection = if (pluginId != null) {
                "scope_key = ? AND plugin_id = ? AND undone_at IS NULL"
            } else {
                "scope_key = ? AND undone_at IS NULL"
            }
            val args = if (pluginId != null) arrayOf(scopeKey, pluginId) else arrayOf(scopeKey)
            db.query(
                "journal",
                COLUMNS,
                selection,
                args,
                null,
                null,
                "id DESC",
                "1",
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.toJournalEntry() else null
            }
        }

    override suspend fun listEntries(
        scopeKey: String,
        pluginId: String?,
        limit: Int,
        includeUndone: Boolean,
    ): List<JournalEntry> = withContext(ioDispatcher) {
        val safeLimit = limit.coerceAtLeast(0)
        if (safeLimit == 0) return@withContext emptyList()
        val db = dbHelper.readableDatabase
        val predicates = mutableListOf("scope_key = ?")
        val args = mutableListOf(scopeKey)
        if (pluginId != null) {
            predicates += "plugin_id = ?"
            args += pluginId
        }
        if (!includeUndone) {
            predicates += "undone_at IS NULL"
        }
        db.query(
            "journal",
            COLUMNS,
            predicates.joinToString(" AND "),
            args.toTypedArray(),
            null,
            null,
            "id DESC",
            safeLimit.toString(),
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.toJournalEntry())
                }
            }
        }
    }

    override suspend fun listJobEntries(jobId: String, scopeKey: String): List<JournalEntry> =
        withContext(ioDispatcher) {
            val db = dbHelper.readableDatabase
            db.query(
                "journal",
                COLUMNS,
                "job_id = ? AND scope_key = ? AND undone_at IS NULL",
                arrayOf(jobId, scopeKey),
                null,
                null,
                "seq DESC, id DESC",
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(cursor.toJournalEntry())
                    }
                }
            }
        }

    override suspend fun markUndone(entryId: Long, undoneAtMillis: Long): Boolean =
        withContext(ioDispatcher) {
            val db = dbHelper.writableDatabase
            val values = ContentValues().apply {
                put("undone_at", undoneAtMillis)
            }
            val updated = db.update(
                "journal",
                values,
                "id = ? AND undone_at IS NULL",
                arrayOf(entryId.toString()),
            )
            updated > 0
        }

    override suspend fun clearScope(scopeKey: String, pluginId: String?) {
        withContext(ioDispatcher) {
            val db = dbHelper.writableDatabase
            if (pluginId != null) {
                db.delete("journal", "scope_key = ? AND plugin_id = ?", arrayOf(scopeKey, pluginId))
            } else {
                db.delete("journal", "scope_key = ?", arrayOf(scopeKey))
            }
        }
    }

    private fun Cursor.toJournalEntry(): JournalEntry {
        val opRaw = getString(5)
        val op = runCatching { JournalOperation.valueOf(opRaw) }.getOrElse { JournalOperation.UPDATE }
        return JournalEntry(
            id = getLong(0),
            jobId = getString(1),
            pluginId = getString(2),
            scopeKey = getString(3),
            seq = getInt(4),
            op = op,
            itemRef = getString(6),
            beforeJson = if (isNull(7)) null else getString(7),
            afterJson = if (isNull(8)) null else getString(8),
            summary = getString(9),
            createdAtMillis = getLong(10),
            undoneAtMillis = if (isNull(11)) null else getLong(11),
        )
    }

    private companion object {
        val COLUMNS = arrayOf(
            "id",
            "job_id",
            "plugin_id",
            "scope_key",
            "seq",
            "op",
            "item_ref",
            "before_json",
            "after_json",
            "summary",
            "at",
            "undone_at",
        )
    }
}
