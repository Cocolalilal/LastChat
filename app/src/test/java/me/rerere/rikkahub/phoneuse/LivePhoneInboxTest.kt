package me.rerere.rikkahub.phoneuse

import kotlinx.coroutines.*
import me.rerere.rikkahub.service.ConversationGenerationJobs
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class LivePhoneInboxTest {
    private val id = Uuid.random()
    private val assistant = Uuid.random()
    private val manager = PhoneUseManager()
    private val controller = object : PhoneController {
        override fun visiblePackages() = emptySet<String>()
        override suspend fun captureScreen(): PhoneScreen = error("Unexpected")
        override suspend fun screenshot(maxSide: Int): ByteArray = error("Unexpected")
        override suspend fun gesture(fromX: Float, fromY: Float, toX: Float, toY: Float, durationMs: Long) = error("Unexpected")
        override suspend fun setText(elementIndex: Int?, text: String) = error("Unexpected")
        override suspend fun pressKey(key: PhoneKey) = error("Unexpected")
        override fun listApps() = emptyList<PhoneApp>()
        override fun openApp(packageName: String) = error("Unexpected")
    }

    private suspend fun start(system: Boolean = false, open: Boolean = true, cancel: () -> Unit = {}) = coroutineScope {
        manager.attach(controller)
        if (system) manager.registerAssistantConversation(id)
        val action = async(start = CoroutineStart.UNDISPATCHED) {
            manager.runAction(id, assistant, "observe", cancel) {}
        }
        manager.controlsReady.value = id
        action.await()
        if (open) manager.showTaskInbox(id, true)
    }

    @Test fun fifoIsBoundedAndDoesNotTruncateOrMutateSource() {
        val empty = PhoneFollowUpQueue()
        assertNull(empty.enqueue("  "))
        assertNull(empty.enqueue("a".repeat(PhoneFollowUpQueue.MAX_LENGTH + 1)))
        var q = empty.enqueue("  Next clip  ")!!
        assertEquals("Next clip", q.entries.single().text)
        val first = q.entries.first().id
        repeat(PhoneFollowUpQueue.MAX_ITEMS - 1) { q = q.enqueue("Item $it")!! }
        assertNull(q.enqueue("one too many"))
        assertTrue(empty.entries.isEmpty())
        assertEquals("Item 0", q.remove(first).entries.first().text)
    }

    @Test fun messagesBelongToExplicitlyOpenedConversation() = runBlocking {
        start()
        val foreign = Uuid.random()
        assertFalse(manager.addFollowUp(foreign, "Don't send"))
        manager.showTaskInbox(id, false)
        assertFalse(manager.addFollowUp(id, "closed"))
        manager.showTaskInbox(id, true)
        assertTrue(manager.addFollowUp(id, "actual"))
        val entry = manager.session.value!!.followUps.entries.single()
        manager.removeFollowUp(foreign, entry.id)
        assertEquals(1, manager.session.value!!.followUps.entries.size)
        manager.removeFollowUp(id, entry.id)
        assertTrue(manager.session.value!!.followUps.entries.isEmpty())
    }

    @Test fun typingGatesGesturesAndRespectsExistingManualPause() = runBlocking {
        start()
        var touched = false
        val action = async(start = CoroutineStart.UNDISPATCHED) {
            runCatching { manager.runAction(id, assistant, "tap", {}) { touched = true } }
        }
        assertFalse(touched)
        manager.togglePause()
        manager.showTaskInbox(id, false)
        yield()
        assertFalse(touched)
        manager.togglePause()
        assertTrue(withTimeout(3_000) { action.await() }.isFailure)
        assertFalse(touched)
        manager.runAction(id, assistant, "observe", {}) {}
        manager.runAction(id, assistant, "tap", {}) { touched = true }
        assertTrue(touched)
    }

    @Test fun openingInboxDuringAGestureDoesNotAllowPrematureTyping() = runBlocking {
        start(open = false)
        val finish = CompletableDeferred<Unit>()
        val began = CompletableDeferred<Unit>()
        val active = async(start = CoroutineStart.UNDISPATCHED) {
            manager.runAction(id, assistant, "scroll", {}) { began.complete(Unit); finish.await() }
        }
        withTimeout(3_000) { began.await() }
        manager.showTaskInbox(id, true)
        assertFalse(manager.addFollowUp(id, "not while gesture in flight"))
        assertTrue(manager.session.value!!.deviceActionInFlight)
        finish.complete(Unit); active.await()
        assertTrue(manager.session.value!!.inboxOpen)
        assertFalse(manager.session.value!!.deviceActionInFlight)
    }

    @Test fun pendingApprovalsAndActiveGenerationCannotStartANewTask() = runBlocking {
        start()
        manager.addFollowUp(id, "Upload the file")
        val entry = manager.session.value!!.followUps.entries.single().id
        assertFalse(manager.runNextFollowUp(id, entry, {}) { error("must not dispatch") })
        manager.generationSettled(id, true, "Needs approval")
        assertFalse(manager.runNextFollowUp(id, entry, {}) { error("must not dispatch") })
        assertEquals(1, manager.session.value!!.followUps.entries.size)
    }

    @Test fun failedDispatchPreservesQueueAndSuccessfulDispatchHappensOnlyOnce() = runBlocking {
        start(); manager.addFollowUp(id, "First"); manager.addFollowUp(id, "Second")
        manager.generationSettled(id, false, "Finished")
        val (first, second) = manager.session.value!!.followUps.entries
        assertFalse(manager.runNextFollowUp(id, second.id, {}) { error("not the FIFO head") })
        assertFalse(manager.runNextFollowUp(id, first.id, {}) { false })
        assertFalse(manager.session.value!!.running)
        assertEquals(2, manager.session.value!!.followUps.entries.size)
        var sent = ""
        assertTrue(manager.runNextFollowUp(id, first.id, {}) { sent = it; true })
        assertEquals("First", sent)
        assertEquals("Second", manager.session.value!!.followUps.entries.single().text)
        assertFalse(manager.runNextFollowUp(id, first.id, {}) { error("duplicate") })
    }

    @Test fun stoppingClearsAllDraftTasksForBothOwners() = runBlocking {
        start(system = true)
        manager.addFollowUp(id, "never send")
        manager.cancelAndReturn()
        assertTrue(manager.session.value!!.followUps.entries.isEmpty())
        assertFalse(manager.session.value!!.inboxOpen)
        manager.stop()
        assertNull(manager.session.value)
    }

    @Test fun detachClearsQueueAndNeverReexecutesAnything() = runBlocking {
        var cancelled = false
        start { cancelled = true }
        manager.addFollowUp(id, "never send")
        manager.detach(controller)
        assertTrue(cancelled)
        assertNull(manager.session.value)
    }

    @Test fun foldingAndTaskCompletionKeepOnlyThisOwnersBoundedDraft() = runBlocking {
        start()
        assertTrue(manager.editTaskInboxDraft(id, "Half written"))
        assertTrue(manager.session.value!!.hasInboxDraft)
        assertFalse(manager.editTaskInboxDraft(id, "x".repeat(PhoneFollowUpQueue.MAX_LENGTH + 1)))
        manager.showTaskInbox(id, false)
        assertEquals("Half written", manager.taskInboxDraft(id))
        assertEquals("", manager.taskInboxDraft(Uuid.random()))
        manager.generationSettled(id, false, "Done")
        manager.setMainAppResumed(true)
        assertTrue(manager.session.value!!.hasInboxDraft)
        manager.showTaskInbox(id, true)
        assertEquals("Half written", manager.taskInboxDraft(id))
        assertTrue(manager.addFollowUp(id, manager.taskInboxDraft(id)))
        assertEquals("", manager.taskInboxDraft(id))
        assertFalse(manager.session.value!!.hasInboxDraft)
    }

    @Test fun staleInputAfterStopOrDetachCannotBringBackAnUnsentDraft() = runBlocking {
        start(system = true)
        manager.editTaskInboxDraft(id, "Private unsent message")
        manager.cancelAndReturn()
        assertEquals("", manager.taskInboxDraft(id))
        assertFalse(manager.editTaskInboxDraft(id, "late write"))
        assertFalse(manager.session.value!!.hasInboxDraft)
        manager.detach(controller)
        assertFalse(manager.editTaskInboxDraft(id, "after disconnect"))
    }

    @Test fun newChatTurnDoesNotCancelAnExistingStreamOrItsFinalFlush() = runBlocking {
        val jobs = ConversationGenerationJobs(this)
        val release = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        val old = jobs.launch(id) { started.complete(Unit); release.await() }
        started.await()
        assertFalse(jobs.launchIfIdle(id) { error("must not replace") })
        assertSame(old, jobs.get(id))
        assertFalse(old.isCancelled)
        release.complete(Unit); old.join()
        val done = CompletableDeferred<Unit>()
        assertTrue(jobs.launchIfIdle(id) { done.complete(Unit) })
        withTimeout(3_000) { done.await() }
    }
}
