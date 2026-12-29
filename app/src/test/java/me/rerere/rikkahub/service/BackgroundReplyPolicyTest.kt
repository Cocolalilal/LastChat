package me.rerere.rikkahub.service

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class BackgroundReplyPolicyTest {
    @Test
    fun readinessDoesNotMislabelBlockedNotificationProtectionAsReady() {
        assertEquals(BackgroundReplyAvailability.DISABLED, backgroundReplyAvailability(false, false))
        assertEquals(BackgroundReplyAvailability.DISABLED, backgroundReplyAvailability(false, true))
        assertEquals(BackgroundReplyAvailability.NOTIFICATIONS_BLOCKED, backgroundReplyAvailability(true, false))
        assertEquals(BackgroundReplyAvailability.READY, backgroundReplyAvailability(true, true))
        assertFalse(shouldProtectReply(true, true, true, false))
    }

    @Test
    fun startRequiresUserVisiblePermissionAndForeground() {
        for (user in listOf(false, true)) for (foreground in listOf(false, true)) {
            for (enabled in listOf(false, true)) for (visible in listOf(false, true)) {
                assertEquals(user && foreground && enabled && visible,
                    shouldProtectReply(user, foreground, enabled, visible))
            }
        }
        assertEquals(600_000L, MAX_REPLY_PROTECTION_MS)
    }

    @Test
    fun staleCompletionAndStopCannotCancelReplacement() {
        val id = Uuid.random()
        val registry = BackgroundReplyRegistry()
        val first = Job()
        val next = Job()
        registry.track(id, first)
        val oldNotice = registry.active.value
        registry.track(id, next)
        first.cancel()
        assertSame(next, registry.active.value[id])
        registry.cancelDisplayed(oldNotice)
        assertTrue(next.isActive)
        registry.cancelDisplayed(registry.active.value)
        assertTrue(next.isCancelled)
        assertTrue(registry.active.value.isEmpty())
    }

    @Test
    fun oldNoticeDoesNotCancelNewChat() {
        val registry = BackgroundReplyRegistry()
        val firstId = Uuid.random()
        val anotherId = Uuid.random()
        val first = Job()
        val another = Job()
        registry.track(firstId, first)
        val old = registry.active.value
        registry.track(anotherId, another)
        registry.cancelDisplayed(old)
        assertTrue(first.isCancelled)
        assertTrue(another.isActive)
        another.cancel()
        assertTrue(registry.active.value.isEmpty())
    }

    @Test
    fun completedOrCancelledJobNeverReplacesCurrent() {
        val registry = BackgroundReplyRegistry()
        val id = Uuid.random()
        val current = Job()
        registry.track(id, current)
        registry.track(id, Job().apply { cancel() })
        registry.track(id, Job().apply { complete() })
        assertSame(current, registry.active.value[id])
        current.complete()
        assertTrue(registry.active.value.isEmpty())
    }

    @Test
    fun protectingAnAppOwnedJobDoesNotCreateAnotherGeneration() = runBlocking {
        withTimeout(5_000) {
            val manager = ConversationGenerationJobs(this)
            val registry = BackgroundReplyRegistry()
            val id = Uuid.random()
            val entered = CompletableDeferred<Unit>()
            var invocations = 0
            val job = manager.launch(id, onStarted = { registry.track(id, it) }) {
                invocations++
                entered.complete(Unit)
                awaitCancellation()
            }
            entered.await()
            assertSame(job, registry.active.value[id])
            assertEquals(1, invocations)
            // A second pending background request doesn't replace this active user job.
            assertFalse(manager.launchIfIdle(id, onStarted = { fail("Skipped job was registered") }) {
                fail("Skipped job executed")
            })
            registry.cancelDisplayed(registry.active.value)
            job.join()
            assertEquals(1, invocations)
            assertTrue(manager.jobs.value.isEmpty())
            assertTrue(registry.active.value.isEmpty())
        }
    }

    @Test
    fun processRestartRestoresOnlyAnUncertainMarkerNeverAnAction() {
        val id = Uuid.random()
        var disk = emptySet<Uuid>()
        val before = InterruptedReplyLedger(disk) { disk = it; true }
        val run = Uuid.random()
        assertTrue(before.begin(id, run))
        assertEquals(setOf(id), disk)
        assertTrue(before.interrupted.value.isEmpty())
        // New process has no runnable jobs, only the warning for the same chat.
        val after = InterruptedReplyLedger(disk) { disk = it; true }
        assertEquals(setOf(id), after.interrupted.value)
        after.dismiss(id)
        assertTrue(after.interrupted.value.isEmpty())
        assertTrue(disk.isEmpty())
    }

    @Test
    fun finishOrCancelRemovesOnlyOwnMarker() {
        val id = Uuid.random()
        val other = Uuid.random()
        val earlier = Uuid.random()
        val newer = Uuid.random()
        var disk = setOf(other)
        val ledger = InterruptedReplyLedger(disk) { disk = it; true }
        ledger.begin(id, earlier)
        ledger.begin(id, newer)
        ledger.finish(id, earlier)
        assertEquals(setOf(id, other), disk)
        ledger.finish(id, newer)
        assertEquals(setOf(other), disk)
        assertEquals(setOf(other), ledger.interrupted.value)
    }

    @Test
    fun previouslyInterruptedMarkerClearsOnExplicitNewRun() {
        val id = Uuid.random()
        var disk = setOf(id)
        val ledger = InterruptedReplyLedger(disk) { disk = it; true }
        val run = Uuid.random()
        ledger.begin(id, run)
        assertTrue(ledger.interrupted.value.isEmpty())
        assertEquals(setOf(id), disk) // new run may be interrupted too
        ledger.finish(id, run)
        assertTrue(disk.isEmpty())
    }

    @Test
    fun durableMarkerWriteFailureIsReportedWithoutPretendingPersistence() {
        val id = Uuid.random()
        val ledger = InterruptedReplyLedger(emptySet()) { false }
        assertFalse(ledger.begin(id, Uuid.random()))
    }

    @Test
    fun knownFailureKeepsOnlyItsOwnWarningAfterCompletion() {
        val id = Uuid.random()
        val another = Uuid.random()
        val run = Uuid.random()
        var disk = emptySet<Uuid>()
        val ledger = InterruptedReplyLedger(disk) { disk = it; true }
        assertFalse(ledger.interruptIfActive(another))
        ledger.begin(id, run)
        assertTrue(ledger.interruptIfActive(id))
        ledger.finish(id, run)
        assertEquals(setOf(id), ledger.interrupted.value)
        assertEquals(setOf(id), disk)
        ledger.dismiss(id)
        assertTrue(disk.isEmpty())
    }

    @Test
    fun markerHistoryIsBounded() {
        val restored = (1..200).map { Uuid.random() }.toSet()
        val ledger = InterruptedReplyLedger(restored) { true }
        assertEquals(128, ledger.interrupted.value.size)
    }
}
