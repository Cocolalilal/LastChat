package me.rerere.rikkahub.service.scheduling

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class UserTaskRulesTest {
    @Test fun rejectsBlank() = assertFalse(TaskRules.validPrompt(" \t\n"))
    @Test fun acceptsHindi() = assertTrue(TaskRules.validPrompt("मुझे एक योजना बताओ"))
    @Test fun acceptsMaxPrompt() = assertTrue(TaskRules.validPrompt("a".repeat(TaskRules.MAX_PROMPT)))
    @Test fun rejectsOversizePrompt() = assertFalse(TaskRules.validPrompt("a".repeat(TaskRules.MAX_PROMPT + 1)))
    @Test fun dueMustBeFuture() {
        assertFalse(TaskRules.validTime(99, 100)); assertFalse(TaskRules.validTime(100, 100))
        assertTrue(TaskRules.validTime(101, 100))
    }
    @Test fun indiaLocalTimeMapsToCorrectInstant() {
        assertEquals(Instant.parse("2026-12-29T14:30:00Z").toEpochMilli(),
            TaskRules.resolveLocal(LocalDateTime.parse("2026-12-29T20:00"), ZoneId.of("Asia/Kolkata"), 0))
    }
    @Test fun springGapNeverSilentlyChangesTime() {
        assertNull(TaskRules.resolveLocal(LocalDateTime.parse("2026-03-08T02:30"), ZoneId.of("America/New_York"), 0))
    }
    @Test fun repeatedHourSelectsFirstRemainingFutureInstant() {
        val local = LocalDateTime.parse("2026-11-01T01:30")
        val zone = ZoneId.of("America/New_York")
        assertEquals(Instant.parse("2026-11-01T05:30:00Z").toEpochMilli(), TaskRules.resolveLocal(local, zone, 0))
        assertEquals(Instant.parse("2026-11-01T06:30:00Z").toEpochMilli(), TaskRules.resolveLocal(local, zone,
            Instant.parse("2026-11-01T05:45:00Z").toEpochMilli()))
    }
    @Test fun textRequestsCanRun() {
        assertTrue(TaskRules.canMove(TaskKind.CHAT, TaskPhase.QUEUED, TaskPhase.RUNNING))
        assertTrue(TaskRules.canMove(TaskKind.CHAT, TaskPhase.RUNNING, TaskPhase.READY))
    }
    @Test fun phoneJobsNeverRunUnattended() {
        for (phase in TaskPhase.entries) {
            assertFalse(TaskRules.canMove(TaskKind.PHONE_OR_SCREEN, phase, TaskPhase.RUNNING))
            assertFalse(TaskRules.canMove(TaskKind.PHONE_OR_SCREEN, phase, TaskPhase.READY))
        }
    }
    @Test fun foregroundHandoffRequiresDueState() {
        assertFalse(TaskRules.canMove(TaskKind.PHONE_OR_SCREEN, TaskPhase.QUEUED, TaskPhase.OPENED))
        assertTrue(TaskRules.canMove(TaskKind.PHONE_OR_SCREEN, TaskPhase.QUEUED, TaskPhase.AWAITING_USER))
        assertTrue(TaskRules.canMove(TaskKind.PHONE_OR_SCREEN, TaskPhase.AWAITING_USER, TaskPhase.OPENED))
    }
    @Test fun cancellationsCanWinAgainstCompletedNetworkCalls() {
        assertTrue(TaskRules.canMove(TaskKind.CHAT, TaskPhase.RUNNING, TaskPhase.CANCELLED))
        assertFalse(TaskRules.canMove(TaskKind.CHAT, TaskPhase.CANCELLED, TaskPhase.READY))
    }
    @Test fun terminalTasksCannotRestartOrAutoRetry() {
        for (terminal in listOf(TaskPhase.READY, TaskPhase.FAILED, TaskPhase.CANCELLED, TaskPhase.OPENED)) {
            for (next in TaskPhase.entries) for (kind in TaskKind.entries)
                assertFalse(TaskRules.canMove(kind, terminal, next))
        }
    }
    @Test fun visibleCancellationsMatchThePhase() {
        assertTrue(TaskRules.cancellable(TaskPhase.AWAITING_USER))
        assertTrue(TaskRules.cancellable(TaskPhase.QUEUED))
        assertFalse(TaskRules.cancellable(TaskPhase.READY))
    }
}
