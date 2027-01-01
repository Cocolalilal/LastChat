package me.rerere.memory.android.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Separate SQLite database (`memory_plugins.db`) for the pluggable memory framework (§8.1).
 * Kept completely apart from Room's `AppDatabase` so plugin storage or journal writes
 * can never block or break Room schema migrations.
 */
class MemoryPluginsDbHelper(
    context: Context,
    dbName: String = DEFAULT_DB_NAME,
) : SQLiteOpenHelper(context.applicationContext, dbName, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.enableWriteAheadLogging()
        db.rawQuery("PRAGMA busy_timeout = 5000", null).close()
        db.rawQuery("PRAGMA synchronous = NORMAL", null).close()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS journal (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                job_id TEXT NOT NULL,
                plugin_id TEXT NOT NULL,
                scope_key TEXT NOT NULL,
                seq INTEGER NOT NULL DEFAULT 0,
                op TEXT NOT NULL,
                item_ref TEXT NOT NULL,
                before_json TEXT,
                after_json TEXT,
                summary TEXT NOT NULL DEFAULT '',
                at INTEGER NOT NULL,
                undone_at INTEGER
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_journal_scope_active ON journal(scope_key, undone_at, id DESC)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_journal_job ON journal(job_id, scope_key, seq DESC)"
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS blk (
                plugin_id TEXT NOT NULL,
                scope_key TEXT NOT NULL,
                label TEXT NOT NULL,
                value TEXT NOT NULL DEFAULT '',
                limit_chars INTEGER NOT NULL DEFAULT 0,
                read_only INTEGER NOT NULL DEFAULT 0,
                rev INTEGER NOT NULL DEFAULT 1,
                updated_at INTEGER NOT NULL,
                PRIMARY KEY (plugin_id, scope_key, label)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS kv (
                plugin_id TEXT NOT NULL,
                scope_key TEXT NOT NULL,
                key TEXT NOT NULL,
                value_json TEXT NOT NULL,
                PRIMARY KEY (plugin_id, scope_key, key)
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Initial P0 schema v1. Future phases add additive migrations here.
    }

    companion object {
        const val DEFAULT_DB_NAME = "memory_plugins.db"
        const val DB_VERSION = 1
    }
}
