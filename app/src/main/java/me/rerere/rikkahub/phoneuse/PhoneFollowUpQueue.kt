package me.rerere.rikkahub.phoneuse

import kotlin.uuid.Uuid

/** A short-lived, conversation-owned FIFO; intentionally never logged, saved to disk or
 * resumed after a process restart. Entries become real chat messages only on "Send next". */
data class PhoneFollowUp(val id: Uuid, val text: String)

data class PhoneFollowUpQueue(val entries: List<PhoneFollowUp> = emptyList()) {
    companion object {
        const val MAX_ITEMS = 5
        const val MAX_LENGTH = 2048
    }

    internal fun enqueue(raw: String): PhoneFollowUpQueue? {
        val text = raw.trim()
        if (entries.size >= MAX_ITEMS || text.isEmpty() || text.length > MAX_LENGTH) return null
        return copy(entries = entries + PhoneFollowUp(Uuid.random(), text))
    }

    internal fun remove(id: Uuid): PhoneFollowUpQueue = copy(entries = entries.filterNot { it.id == id })
}
