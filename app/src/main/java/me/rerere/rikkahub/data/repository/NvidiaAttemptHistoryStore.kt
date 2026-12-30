package me.rerere.rikkahub.data.repository

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import me.rerere.ai.provider.NvidiaAttemptEntry
import me.rerere.ai.provider.NvidiaAttemptHistory

/** Private application-only preferences. Excluded from Android backup and device transfer. */
internal fun installNvidiaAttemptHistory(context: Context) {
    val prefs = context.getSharedPreferences("nvidia_attempt_history", Context.MODE_PRIVATE)
    val codec = Json { ignoreUnknownKeys = true }
    val initial = runCatching {
        prefs.getString("entries", null)?.takeIf { it.length <= 160_000 }
            ?.let { codec.decodeFromString<List<NvidiaAttemptEntry>>(it) }.orEmpty()
    }.getOrDefault(emptyList())
    NvidiaAttemptHistory.ledger.install(initial) { entries ->
        prefs.edit().putString("entries", codec.encodeToString(entries)).apply()
    }
}
