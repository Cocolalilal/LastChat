package me.rerere.rikkahub.service

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.uuid.Uuid

internal const val MAX_REPLY_PROTECTION_MS = 10 * 60 * 1000L

internal enum class BackgroundReplyAvailability { DISABLED, NOTIFICATIONS_BLOCKED, READY }

/** “Ready” describes permission readiness, not a guarantee against OS process death. */
internal fun backgroundReplyAvailability(enabled: Boolean, notificationsVisible: Boolean): BackgroundReplyAvailability =
    when {
        !enabled -> BackgroundReplyAvailability.DISABLED
        !notificationsVisible -> BackgroundReplyAvailability.NOTIFICATIONS_BLOCKED
        else -> BackgroundReplyAvailability.READY
    }

internal fun shouldProtectReply(
    userInitiated: Boolean,
    appForeground: Boolean,
    enabled: Boolean,
    notificationsVisible: Boolean,
): Boolean = userInitiated && appForeground &&
    backgroundReplyAvailability(enabled, notificationsVisible) == BackgroundReplyAvailability.READY

/** Only explicit UI-started reply jobs are registered; no work is created by the service. */
internal class BackgroundReplyRegistry {
    private val lock = Any()
    private val _active = MutableStateFlow<Map<Uuid, Job>>(emptyMap())
    val active = _active.asStateFlow()

    fun track(conversation: Uuid, job: Job) {
        synchronized(lock) {
            if (job.isCancelled || job.isCompleted) return
            _active.value = _active.value + (conversation to job)
        }
        job.invokeOnCompletion {
            synchronized(lock) {
                if (_active.value[conversation] === job) {
                    _active.value = _active.value - conversation
                }
            }
        }
    }

    /** A stop aimed at an earlier notification must not cancel a replacement or a new chat. */
    fun cancelDisplayed(displayed: Map<Uuid, Job>) {
        val matching = synchronized(lock) {
            displayed.filter { (id, job) -> _active.value[id] === job }.values.toList()
        }
        matching.forEach { it.cancel() }
    }
}

/**
 * Persist only local conversation identifiers, never text/audio, credentials or action payloads.
 * Restored entries mean "possibly interrupted", not a queue. They can never launch a job.
 * The caller serializes each chat and commits the marker before generating.
 */
internal class InterruptedReplyLedger(
    initiallyPending: Set<Uuid>,
    private val persist: (Set<Uuid>) -> Boolean,
) {
    private val lock = Any()
    private val active = mutableMapOf<Uuid, Uuid>()
    private val _interrupted = MutableStateFlow(initiallyPending.take(MAX_OLD_RECORDS).toSet())
    val interrupted = _interrupted.asStateFlow()

    fun begin(conversation: Uuid, run: Uuid): Boolean = synchronized(lock) {
        active[conversation] = run
        _interrupted.value = _interrupted.value - conversation
        commit()
    }

    fun finish(conversation: Uuid, run: Uuid): Boolean = synchronized(lock) {
        if (active[conversation] != run) return@synchronized true
        active.remove(conversation)
        commit()
    }

    /** A known failed background request keeps its warning after the job settles. */
    fun interruptIfActive(conversation: Uuid): Boolean = synchronized(lock) {
        if (conversation !in active) return@synchronized false
        _interrupted.value = (_interrupted.value + conversation).takeLastBounded()
        commit()
        true // even if the write failed, the in-process warning is still useful
    }

    fun dismiss(conversation: Uuid): Boolean = synchronized(lock) {
        _interrupted.value = _interrupted.value - conversation
        commit()
    }

    private fun Set<Uuid>.takeLastBounded(): Set<Uuid> = toList().takeLast(MAX_OLD_RECORDS).toSet()

    private fun commit(): Boolean = persist(_interrupted.value + active.keys)

    private companion object {
        const val MAX_OLD_RECORDS = 128
    }
}
