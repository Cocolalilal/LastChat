package me.rerere.rikkahub.service.scheduling

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class RecurringTaskRulesTest {
    private fun millis(value: String) = Instant.parse(value).toEpochMilli()
    private fun next(anchor: String, zone: String, interval: RepeatInterval, now: String, prior: String? = null) =
        TaskRules.nextOccurrence(LocalDateTime.parse(anchor), ZoneId.of(zone), interval, millis(now), prior?.let(::millis))

    @Test fun sameLocalTimeAfterSlowRun() {
        assertEquals(millis("2027-01-01T12:30:00Z"), next("2026-12-31T18:00", "Asia/Kolkata", RepeatInterval.DAILY,
            "2026-12-31T12:37:00Z", "2026-12-31T12:30:00Z"))
    }
    @Test fun skipMissedDaysWithoutBurst() {
        assertEquals(millis("2027-01-06T12:30:00Z"), next("2026-12-31T18:00", "Asia/Kolkata", RepeatInterval.DAILY,
            "2027-01-06T10:00:00Z", "2026-12-31T12:30:00Z"))
    }
    @Test fun weeklyAnchorsOriginalWeekdayAndTime() {
        assertEquals(millis("2027-01-21T12:30:00Z"), next("2026-12-31T18:00", "Asia/Kolkata", RepeatInterval.WEEKLY,
            "2027-01-18T12:50:00Z", "2026-12-31T12:30:00Z"))
    }
    @Test fun dailySkipsNonexistentSpringTime() {
        assertEquals(millis("2026-03-09T06:30:00Z"), next("2026-03-07T02:30", "America/New_York", RepeatInterval.DAILY,
            "2026-03-07T08:00:00Z", "2026-03-07T07:30:00Z"))
    }
    @Test fun weeklyLocalClockTracksDaylightSaving() {
        assertEquals(millis("2026-03-13T13:00:00Z"), next("2026-03-06T09:00", "America/New_York", RepeatInterval.WEEKLY,
            "2026-03-06T15:00:00Z", "2026-03-06T14:00:00Z"))
    }
    @Test fun autumnOverlapNotRunTwice() {
        assertEquals(millis("2026-11-02T06:30:00Z"), next("2026-10-31T01:30", "America/New_York", RepeatInterval.DAILY,
            "2026-11-01T05:45:00Z", "2026-11-01T05:30:00Z"))
    }
    @Test fun resumeBeforeNextOccurrenceKeepsOriginalDate() {
        assertEquals(millis("2026-12-31T12:30:00Z"), next("2026-12-31T18:00", "Asia/Kolkata", RepeatInterval.DAILY,
            "2026-12-30T20:00:00Z"))
    }
    @Test fun oneTimeNeverRepeats() {
        assertNull(next("2026-12-31T18:00", "Asia/Kolkata", RepeatInterval.ONCE, "2027-01-01T00:00:00Z"))
    }
    @Test fun staleGenerationCannotClaimNewOccurrence() {
        assertTrue(TaskRules.currentGeneration(0, 0))
        assertFalse(TaskRules.currentGeneration(1, 0))
        assertFalse(TaskRules.currentGeneration(2, 1))
    }
    @Test fun onlyEditableOrPausableStatesCanBeChanged() {
        assertTrue(TaskRules.editable(TaskPhase.PAUSED)); assertTrue(TaskRules.editable(TaskPhase.QUEUED))
        assertFalse(TaskRules.editable(TaskPhase.RUNNING)); assertFalse(TaskRules.editable(TaskPhase.AWAITING_USER))
        assertTrue(TaskRules.pausable(TaskPhase.RUNNING)); assertTrue(TaskRules.pausable(TaskPhase.AWAITING_USER))
        assertFalse(TaskRules.pausable(TaskPhase.READY)); assertFalse(TaskRules.pausable(TaskPhase.CANCELLED))
        assertTrue(TaskRules.cancellable(TaskPhase.PAUSED))
    }
}
