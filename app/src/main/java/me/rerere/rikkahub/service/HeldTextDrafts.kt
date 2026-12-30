package me.rerere.rikkahub.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.uuid.Uuid

/** Session-only unsent text. No execution, retry, provider, tool or file path exists in this class. */
internal class HeldTextDrafts {
    private val lock = Any()
    private val state = MutableStateFlow<Map<Uuid, List<String>>>(emptyMap())
    val drafts = state.asStateFlow()

    fun offer(id: Uuid, text: String): Boolean = synchronized(lock) {
        if (text.isBlank() || text.length > MAX_TEXT_LENGTH) return@synchronized false
        val current = state.value[id].orEmpty()
        if (current.size >= MAX_PER_CHAT || state.value.values.sumOf { it.size } >= MAX_TOTAL) return@synchronized false
        state.value = state.value + (id to (current + text))
        true
    }

    fun takeOldest(id: Uuid): String? = synchronized(lock) {
        val current = state.value[id].orEmpty()
        val first = current.firstOrNull() ?: return@synchronized null
        val rest = current.drop(1)
        state.value = if (rest.isEmpty()) state.value - id else state.value + (id to rest)
        first
    }

    fun clear(id: Uuid) = synchronized(lock) { state.value = state.value - id }

    companion object {
        const val MAX_PER_CHAT = 5
        const val MAX_TOTAL = 50
        const val MAX_TEXT_LENGTH = 4_000
    }
}
