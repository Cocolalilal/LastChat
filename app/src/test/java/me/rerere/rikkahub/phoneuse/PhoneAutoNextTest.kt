package me.rerere.rikkahub.phoneuse

import kotlinx.coroutines.*
import me.rerere.rikkahub.service.ConversationGenerationJobs
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class PhoneAutoNextTest {
    private val manager = PhoneUseManager()
    private val id = Uuid.random()
    private val assistant = Uuid.random()
    private val generation = Uuid.random()
    private val controller = object : PhoneController {
        override fun visiblePackages() = emptySet<String>()
        override suspend fun captureScreen(): PhoneScreen = error("No device input")
        override suspend fun screenshot(maxSide: Int): ByteArray = error("No device input")
        override suspend fun gesture(fromX: Float, fromY: Float, toX: Float, toY: Float, durationMs: Long) = false
        override suspend fun setText(elementIndex: Int?, text: String) = false
        override suspend fun pressKey(key: PhoneKey) = false
        override fun listApps() = emptyList<PhoneApp>()
        override fun openApp(packageName: String) = false
    }

    private suspend fun setup(optIn: Boolean = true, close: Boolean = true) = coroutineScope {
        manager.attach(controller)
        val run = async(start = CoroutineStart.UNDISPATCHED) {
            manager.runAction(id, assistant, "observe", {}, generation) {}
        }
        manager.controlsReady.value = id
        withTimeout(3000) { run.await() }
        manager.showTaskInbox(id, true)
        assertFalse(manager.session.value!!.autoNext)
        manager.addFollowUp(id, "Second")
        manager.addFollowUp(id, "Third")
        manager.setAutoNext(id, optIn)
        if (close) manager.showTaskInbox(id, false)
    }

    private fun settle(
        good: Boolean = true, approved: Boolean = true,
        pending: Boolean = false, run: Uuid = generation, send: (String) -> Boolean,
    ) = manager.settleGeneration(id, pending, "Reply", run, good, { approved }, {}, send)

    @Test fun proofNeedsStructuredVerifiedFinishSavedReplyAndNormalExit() {
        val proof = PhoneGenerationProof()
        val reply = Uuid.random()
        proof.actionSucceeded("tap")
        assertFalse(proof.canAdvance(true, reply))
        proof.actionSucceeded("observe")
        proof.actionSucceeded("finish", "completed")
        assertFalse(proof.canAdvance(true, reply))
        proof.persistedFinalReply(reply)
        assertFalse(proof.canAdvance(false, reply))
        assertFalse(proof.canAdvance(true, Uuid.random()))
        assertTrue(proof.canAdvance(true, reply))
        proof.fail()
        assertFalse(proof.canAdvance(true, reply))
    }

    @Test fun missingStatusBlockedOutcomeAndNoFreshObservationNeverAdvance() {
        val reply = Uuid.random()
        for (status in listOf(null, "blocked", "completed")) {
            val proof = PhoneGenerationProof()
            if (status != "completed") proof.actionSucceeded("observe")
            proof.actionSucceeded("finish", status)
            proof.persistedFinalReply(reply)
            assertFalse(proof.canAdvance(true, reply))
        }
    }

    @Test fun afterFinishAnotherActionRevokesProof() {
        val proof = PhoneGenerationProof()
        val reply = Uuid.random()
        proof.actionSucceeded("observe")
        proof.actionSucceeded("finish", "completed")
        proof.actionSucceeded("tap")
        proof.persistedFinalReply(reply)
        assertFalse(proof.canAdvance(true, reply))
    }

    @Test fun defaultOffKeepsBothQueuedTasksForManualSend() = runBlocking {
        setup(optIn = false)
        settle { error("Unexpected automatic task") }
        assertEquals(2, manager.session.value!!.followUps.entries.size)
        manager.showTaskInbox(id, true)
        val entry = manager.session.value!!.followUps.entries.first()
        assertTrue(manager.runNextFollowUp(id, entry.id, {}) { it == "Second" })
    }

    @Test fun optInStartsExactlyOneQueuedTaskAndIgnoresStaleCallback() = runBlocking {
        setup()
        val sent = mutableListOf<String>()
        settle { sent.add(it); true }
        settle { sent.add(it); true }
        assertEquals(listOf("Second"), sent)
        assertEquals("Third", manager.session.value!!.followUps.entries.single().text)
        assertTrue(manager.session.value!!.running)
        assertTrue(manager.session.value!!.needsFreshObservation)
        val nextRun = Uuid.random()
        manager.bindGeneration(id, nextRun, queued = true)
        settle(run = nextRun) { sent.add(it); true }
        assertEquals(listOf("Second", "Third"), sent)
    }

    @Test fun rejectedDispatchPreservesQueueAndDisarmsAuto() = runBlocking {
        setup()
        settle { false }
        assertFalse(manager.session.value!!.running)
        assertFalse(manager.session.value!!.autoNext)
        assertEquals(listOf("Second", "Third"), manager.session.value!!.followUps.entries.map { it.text })
    }

    @Test fun failedPriorGenerationDisarmsAutoAndKeepsManualQueue() = runBlocking {
        setup()
        settle(good = false) { error("Unexpected") }
        assertFalse(manager.session.value!!.autoNext)
        assertEquals(2, manager.session.value!!.followUps.entries.size)
    }

    @Test fun blockedOrLockedPermissionPreventsAutoEvenOnVerifiedSuccess() = runBlocking {
        setup()
        settle(approved = false) { error("Unexpected") }
        assertFalse(manager.session.value!!.autoNext)
        assertEquals(2, manager.session.value!!.followUps.entries.size)
    }

    @Test fun anyPendingApprovalBlocksAutomaticDispatch() = runBlocking {
        setup()
        settle(pending = true) { error("Unexpected") }
        assertTrue(manager.session.value!!.awaitingReply)
        assertFalse(manager.session.value!!.autoNext)
    }

    @Test fun openInboxAndUnsentDraftBlockAuto() = runBlocking {
        setup(close = false)
        manager.editTaskInboxDraft(id, "Draft")
        manager.showTaskInbox(id, false)
        settle { error("Unexpected") }
        assertEquals("Draft", manager.taskInboxDraft(id))
        assertFalse(manager.session.value!!.autoNext)
    }

    @Test fun manualPauseAndStopDisarm() = runBlocking {
        setup()
        manager.togglePause()
        settle { error("Unexpected") }
        assertFalse(manager.session.value!!.autoNext)
        manager.stop()
        settle { error("Unexpected") }
        assertNull(manager.session.value)
    }

    @Test fun disconnectedControllerCannotStartNextAndOldCompletionCannotRestoreQueue() = runBlocking {
        setup()
        manager.detach(controller)
        settle { error("Unexpected") }
        assertNull(manager.session.value)
    }

    @Test fun unrelatedGenerationOrDisabledToggleCannotAutoAdvance() = runBlocking {
        setup()
        manager.bindGeneration(id, Uuid.random(), queued = false)
        settle { error("Unexpected") }
        assertFalse(manager.session.value!!.autoNext)
        assertTrue(manager.session.value!!.running)
    }

    @Test fun pendingConversationMutationIsNotAnIdleLane() = runBlocking {
        val registry = ConversationGenerationJobs(this)
        val editing = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val mutation = launch {
            registry.mutate(id, cancelGeneration = false) {
                editing.complete(Unit)
                release.await()
            }
        }
        editing.await()
        assertFalse(registry.launchIfIdle(id) { error("Must not queue behind an unrelated edit") })
        release.complete(Unit)
        mutation.join()
        assertTrue(registry.launchIfIdle(id) {})
    }

    @Test fun generationRegistryReportsCancellationCauseRatherThanSuccess() = runBlocking {
        val registry = ConversationGenerationJobs(this)
        val began = CompletableDeferred<Unit>()
        val done = CompletableDeferred<Throwable?>()
        val job = registry.launch(id, onSettled = { cause, latest ->
            assertTrue(latest)
            done.complete(cause)
        }) { began.complete(Unit); awaitCancellation() }
        began.await()
        job.cancelAndJoin()
        assertTrue(done.await() is CancellationException)
    }
}
