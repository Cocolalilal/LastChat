package me.rerere.rikkahub.service

import android.content.Context
import kotlin.uuid.Uuid

internal fun openInterruptedReplyLedger(context: Context): InterruptedReplyLedger {
    val preferences = context.getSharedPreferences("interrupted_chat_replies", Context.MODE_PRIVATE)
    val raw = runCatching { preferences.getStringSet("pending", emptySet()).orEmpty() }.getOrDefault(emptySet())
    val ids = raw.mapNotNull { runCatching { Uuid.parse(it) }.getOrNull() }.toSet()
    return InterruptedReplyLedger(ids) { pending ->
        runCatching {
            preferences.edit().putStringSet("pending", pending.mapTo(mutableSetOf()) { it.toString() }).commit()
        }.getOrDefault(false)
    }
}
