package me.rerere.rikkahub.service.scheduling

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.Instant
import java.time.temporal.ChronoUnit

internal enum class TaskKind { CHAT, PHONE_OR_SCREEN }
internal enum class TaskPhase { QUEUED, RUNNING, READY, AWAITING_USER, OPENED, FAILED, CANCELLED, PAUSED }
internal enum class RepeatInterval { ONCE, DAILY, WEEKLY }

internal object TaskRules {
    const val MAX_PROMPT = 4096
    const val MAX_RESULT = 16384
    const val MAX_PER_CHAT = 40
    const val MAX_ACTIVE = 64

    fun validPrompt(text: String) = text.isNotBlank() && text.length <= MAX_PROMPT
    fun validTime(target: Long, now: Long) = target > now
    fun parseExplicitInstant(value: String?, now: Long): Long? = value?.let {
        try { java.time.OffsetDateTime.parse(it).toInstant().toEpochMilli().takeIf { t -> validTime(t, now) } }
        catch (_: java.time.DateTimeException) { null }
        catch (_: ArithmeticException) { null }
    }
    fun active(phase: TaskPhase) = phase == TaskPhase.QUEUED || phase == TaskPhase.RUNNING
    fun cancellable(phase: TaskPhase) = active(phase) || phase == TaskPhase.AWAITING_USER || phase == TaskPhase.PAUSED
    fun editable(phase: TaskPhase) = phase in listOf(TaskPhase.QUEUED, TaskPhase.PAUSED, TaskPhase.FAILED)
    fun pausable(phase: TaskPhase) = active(phase) || phase == TaskPhase.AWAITING_USER
    fun currentGeneration(actual: Long, expected: Long) = actual == expected

    // Refuse nonexistent spring-forward times. For an ambiguous autumn time choose
    // the first future occurrence rather than silently scheduling one in the past.
    fun resolveLocal(time: LocalDateTime, zone: ZoneId, now: Long): Long? =
        zone.rules.getValidOffsets(time).map { time.toInstant(it).toEpochMilli() }
            .sorted().firstOrNull { validTime(it, now) }

    /** Wall-clock recurrence in a pinned zone. Skip missed periods and spring gaps;
     * choose only the first offset on an autumn overlap (no double execution). */
    fun nextOccurrence(anchor: LocalDateTime, zone: ZoneId, interval: RepeatInterval,
                       now: Long, completedDue: Long? = null): Long? {
        if (interval == RepeatInterval.ONCE) return null
        val step = if (interval == RepeatInterval.WEEKLY) 7L else 1L
        val floor = maxOf(anchor.toLocalDate(), Instant.ofEpochMilli(now).atZone(zone).toLocalDate(),
            completedDue?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate().plusDays(step) }
                ?: anchor.toLocalDate())
        val distance = ChronoUnit.DAYS.between(anchor.toLocalDate(), floor)
        var local = anchor.plusDays(distance / step * step)
        if (local.toLocalDate() < floor) local = local.plusDays(step)
        repeat(370) {
            val first = resolveLocal(local, zone, Long.MIN_VALUE)
            if (first != null && first > now && (completedDue == null || first > completedDue)) return first
            local = local.plusDays(step)
        }
        return null
    }

    fun canMove(kind: TaskKind, from: TaskPhase, to: TaskPhase): Boolean = when (from) {
        TaskPhase.QUEUED -> to == TaskPhase.CANCELLED || to == TaskPhase.FAILED ||
            (kind == TaskKind.CHAT && to == TaskPhase.RUNNING) ||
            (kind == TaskKind.PHONE_OR_SCREEN && to == TaskPhase.AWAITING_USER)
        TaskPhase.RUNNING -> kind == TaskKind.CHAT &&
            (to == TaskPhase.READY || to == TaskPhase.CANCELLED || to == TaskPhase.FAILED)
        TaskPhase.AWAITING_USER -> kind == TaskKind.PHONE_OR_SCREEN &&
            (to == TaskPhase.OPENED || to == TaskPhase.CANCELLED)
        TaskPhase.PAUSED -> to == TaskPhase.CANCELLED
        else -> false
    }
}
