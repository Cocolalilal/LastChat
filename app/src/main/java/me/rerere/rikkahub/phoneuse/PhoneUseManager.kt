package me.rerere.rikkahub.phoneuse

import android.os.Build
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlin.uuid.Uuid

/** Connected only after the user enables LastChat in Android accessibility settings. */
class PhoneUseManager {
    companion object {
        val isSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
    }

    private val _controller = MutableStateFlow<PhoneController?>(null)
    val controller: StateFlow<PhoneController?> = _controller.asStateFlow()
    private val _acting = MutableStateFlow(false)
    val acting: StateFlow<Boolean> = _acting.asStateFlow()
    private val _session = MutableStateFlow<PhoneUseTask?>(null)
    val session: StateFlow<PhoneUseTask?> = _session.asStateFlow()
    private val _capturing = MutableStateFlow(false)
    val capturing: StateFlow<Boolean> = _capturing.asStateFlow()
    val appUiVisible = MutableStateFlow(false)
    val assistantUiVisible = MutableStateFlow(false)
    // The service can show the full reply even when Android denies the Activity's return.
    internal val assistantReplyVisible = MutableStateFlow<Uuid?>(null)
    internal val assistantOverlayHostReady = MutableStateFlow(false)
    internal val assistantOverlay = MutableStateFlow<me.rerere.rikkahub.ui.activity.AssistantOverlaySession?>(null)
    val otherAppUiVisible = MutableStateFlow(false)
    val assistantReturning = MutableStateFlow(false)
    val controlsReady = MutableStateFlow<Uuid?>(null)
    // The shared panel is already in its compact pose when another window takes over.
    val assistantDocked = MutableStateFlow<Uuid?>(null)
    val overlayBlur = MutableStateFlow(false)
    val overlayCompactReady = MutableStateFlow(false)
    val overlayInputHidden = MutableStateFlow(true)
    private val stateLock = Any()
    private val assistantConversations = mutableSetOf<Uuid>()
    private val gate = Mutex()
    private var cancelTask: (() -> Unit)? = null
    private var lastSpokenReply: Uuid? = null
    private var draftOwner: Uuid? = null
    private var replyDraft = ""
    private var mainAppResumed = false
    private var inboxDraftOwner: Uuid? = null
    private var inboxDraftText = ""

    /** The floating editor may be removed from composition when folded. Unlike saved state,
     * this draft is memory-only and cannot leak to a different character or a new session. */
    internal fun taskInboxDraft(id: Uuid): String = synchronized(stateLock) {
        if (inboxDraftOwner == id && _session.value?.conversationId == id) inboxDraftText else ""
    }

    internal fun editTaskInboxDraft(id: Uuid, text: String): Boolean = synchronized(stateLock) {
        val task = _session.value ?: return@synchronized false
        if (task.conversationId != id || !task.inboxOpen || task.deviceActionInFlight ||
            text.length > PhoneFollowUpQueue.MAX_LENGTH) return@synchronized false
        inboxDraftText = text
        inboxDraftOwner = if (text.isEmpty()) null else id
        // Window geometry and controller state need no per-keystroke updates.
        if (task.hasInboxDraft != text.isNotEmpty()) _session.value = task.copy(hasInboxDraft = text.isNotEmpty())
        true
    }

    private fun clearTaskInboxDraft() { inboxDraftOwner = null; inboxDraftText = "" }

    fun replyDraft(id: Uuid): String = synchronized(stateLock) {
        if (draftOwner == id) replyDraft else ""
    }

    fun updateReplyDraft(id: Uuid, text: String) = synchronized(stateLock) {
        if (_session.value?.conversationId == id) { draftOwner = id; replyDraft = text }
    }

    fun takeReplyDraft(id: Uuid): String = synchronized(stateLock) {
        if (draftOwner != id) return@synchronized ""
        replyDraft.also { replyDraft = ""; draftOwner = null }
    }

    /** The app owns completed replies once the user returns to its foreground UI. */
    fun setMainAppResumed(resumed: Boolean) = synchronized(stateLock) {
        mainAppResumed = resumed
        if (!resumed) return@synchronized
        val current = _session.value ?: return@synchronized
        if (current.running) {
            // A deliberate return to LastChat takes control away from screen automation.
            _session.value = current.copy(paused = true, inboxOpen = false, autoNext = false)
        } else if (!current.hasInboxDraft && current.followUps.entries.isEmpty()) retireCompletedResult(current)
        else _session.value = current.copy(inboxOpen = false, autoNext = false)
    }

    /** A fresh assist gesture interrupts its own work even during the compact handoff. */
    fun pauseForAssistantInvocation(id: Uuid) = synchronized(stateLock) {
        val current = _session.value ?: return@synchronized
        if (current.systemAssistant && current.conversationId == id && current.running) {
            _session.value = current.copy(paused = true, autoNext = false)
        }
    }

    private fun retireCompletedResult(current: PhoneUseTask) {
        clearTaskInboxDraft()
        _session.value = null
        cancelTask = null
        controlsReady.value = null
        assistantDocked.value = null
        assistantReturning.value = false
        if (current.systemAssistant) {
            assistantConversations.remove(current.conversationId)
            assistantOverlay.value?.takeIf { it.viewModel.conversationId.value == current.conversationId }?.let {
                // This is state only; the service collector hides the native views on Main.
                if (it.presentation.value != me.rerere.rikkahub.ui.activity.AssistantPresentation.CLOSED) {
                    it.presentation.value = me.rerere.rikkahub.ui.activity.AssistantPresentation.HIDDEN
                }
            }
        }
    }

    /** Only the existing foreground owner can operate the inbox. No captured-screen text,
     * background receiver or other conversation can submit a follow-up through these APIs. */
    internal fun showTaskInbox(id: Uuid, show: Boolean) = synchronized(stateLock) {
        val task = _session.value ?: return@synchronized
        if (task.conversationId == id && task.inboxOpen != show) _session.value = task.copy(
            inboxOpen = show, inboxRevision = task.inboxRevision + 1,
            needsFreshObservation = task.needsFreshObservation || show,
        )
    }

    internal fun addFollowUp(id: Uuid, raw: String): Boolean = synchronized(stateLock) {
        val task = _session.value ?: return@synchronized false
        if (task.conversationId != id || !task.inboxOpen || task.deviceActionInFlight || controller.value == null)
            return@synchronized false
        val next = task.followUps.enqueue(raw) ?: return@synchronized false
        clearTaskInboxDraft()
        _session.value = task.copy(followUps = next, hasInboxDraft = false)
        true
    }

    internal fun removeFollowUp(id: Uuid, entry: Uuid) = synchronized(stateLock) {
        val task = _session.value ?: return@synchronized
        if (task.conversationId == id && task.inboxOpen) {
            _session.value = task.copy(followUps = task.followUps.remove(entry))
        }
    }

    internal fun setAutoNext(id: Uuid, enabled: Boolean) = synchronized(stateLock) {
        val task = _session.value ?: return@synchronized
        if (task.conversationId == id && task.inboxOpen && controller.value != null) {
            _session.value = task.copy(autoNext = enabled)
        }
    }

    internal fun disarmAutoNext(id: Uuid) = synchronized(stateLock) {
        val task = _session.value ?: return@synchronized
        if (task.conversationId == id && task.autoNext) _session.value = task.copy(autoNext = false)
    }

    /** Every generation binds its own run ID. Ordinary chat replacements disarm Auto-next. */
    internal fun bindGeneration(id: Uuid, generation: Uuid, queued: Boolean) = synchronized(stateLock) {
        val task = _session.value ?: return@synchronized
        if (task.conversationId == id) _session.value = task.copy(
            generationId = generation, autoNext = task.autoNext && queued)
    }

    /** Run exactly the item the user saw, at most once. Dispatch rejects a busy chat atomically. */
    internal fun runNextFollowUp(
        id: Uuid, shown: Uuid, cancel: () -> Unit, sendIfIdle: (String) -> Boolean,
    ): Boolean = synchronized(stateLock) { dispatchFollowUp(id, shown, cancel, sendIfIdle, automatic = false) }

    private fun dispatchFollowUp(
        id: Uuid, shown: Uuid, cancel: () -> Unit, sendIfIdle: (String) -> Boolean, automatic: Boolean,
    ): Boolean {
        val task = _session.value ?: return false
        val next = task.followUps.entries.firstOrNull() ?: return false
        if (task.conversationId != id || next.id != shown || (!automatic && !task.inboxOpen) || task.running ||
            task.awaitingReply || controller.value == null || task.deviceActionInFlight) return false
        val oldCancel = cancelTask
        cancelTask = cancel
        _session.value = task.copy(running = true, paused = false, awaitingReply = false, action = "reply",
            reply = "", error = null, returnRequested = false, returnFailed = false, resultPresented = false,
            inboxOpen = false, followUps = task.followUps.remove(shown),
            needsFreshObservation = task.needsFreshObservation || automatic, generationId = null)
        val accepted = try {
            sendIfIdle(next.text)
        } catch (_: RuntimeException) {
            false // Preserve the request and let the user retry; never log its contents.
        }
        if (!accepted) { cancelTask = oldCancel; _session.value = task }
        return accepted
    }

    fun attach(controller: PhoneController) { _controller.value = controller }
    fun detach(controller: PhoneController) {
        if (_controller.compareAndSet(controller, null)) stop()
    }
    fun setActing(acting: Boolean, capturing: Boolean = false) {
        _capturing.value = acting && capturing
        _acting.value = acting
    }

    fun isAssistantConversation(id: Uuid): Boolean = synchronized(stateLock) {
        id in assistantConversations || _session.value?.let { it.conversationId == id && it.systemAssistant } == true
    }

    fun ownsCompletion(id: Uuid): Boolean =
        (isAssistantConversation(id) && (assistantUiVisible.value || assistantReplyVisible.value == id)) ||
            (_session.value?.let {
                it.conversationId == id && (it.running || !it.resultPresented) &&
                    (it.systemAssistant || controlsReady.value == id)
            } == true)

    fun claimSpokenReply(id: Uuid): Boolean = synchronized(stateLock) {
        if (lastSpokenReply == id) false else { lastSpokenReply = id; true }
    }

    fun claimAssistantReturn(id: Uuid): Boolean = synchronized(stateLock) {
        val current = _session.value ?: return@synchronized false
        if (current.conversationId != id || current.returnRequested) false else {
            _session.value = current.copy(returnRequested = true, returnFailed = false)
            true
        }
    }

    fun prepareAssistantReturn(id: Uuid) = synchronized(stateLock) {
        _session.value = _session.value?.let {
            if (it.conversationId == id) {
                assistantDocked.value = id
                it.copy(returnRequested = true, returnFailed = false)
            } else it
        }
    }

    fun markAssistantPresented(id: Uuid) = synchronized(stateLock) {
        _session.value = _session.value?.let {
            if (it.conversationId == id && !it.running) it.copy(resultPresented = true) else it
        }
    }

    fun markReturnFailed(id: Uuid) = synchronized(stateLock) {
        assistantReturning.value = false
        _session.value = _session.value?.let { if (it.conversationId == id) it.copy(returnFailed = true) else it }
    }

    fun resumeReply(id: Uuid, cancel: () -> Unit) = synchronized(stateLock) {
        val current = _session.value ?: return@synchronized
        if (current.conversationId != id) return@synchronized
        cancelTask = cancel
        _session.value = current.copy(running = true, paused = false, awaitingReply = false,
            action = "reply", reply = "", error = null,
            returnRequested = false, returnFailed = false, resultPresented = false)
    }

    fun setError(id: Uuid, message: String?) = synchronized(stateLock) {
        _session.value = _session.value?.let { if (it.conversationId == id && it.running) it.copy(error = message, autoNext = false) else it }
    }

    fun generationSettled(id: Uuid, awaitingReply: Boolean, reply: String) =
        settleGeneration(id, awaitingReply, reply, null, false, { false }, {}, { false })

    internal fun settleGeneration(id: Uuid, awaitingReply: Boolean, reply: String,
        generationId: Uuid?, verifiedSuccess: Boolean, authorized: () -> Boolean,
        cancel: () -> Unit, sendIfIdle: (String) -> Boolean,
    ) {
        synchronized(stateLock) {
            val current = _session.value ?: return
            if (current.conversationId != id || !current.running ||
                (generationId != null && current.generationId != generationId)) return
            val auto = generationId != null && verifiedSuccess && current.autoNext && !awaitingReply &&
                !current.paused && !current.inboxOpen && !current.hasInboxDraft && current.error == null &&
                !current.deviceActionInFlight && !mainAppResumed && !appUiVisible.value &&
                !capturing.value && !acting.value && controller.value != null && controlsReady.value == id &&
                runCatching { authorized() }.getOrDefault(false)
            _session.value = current.copy(
                running = awaitingReply, awaitingReply = awaitingReply, paused = false,
                reply = reply, returnRequested = false, autoNext = auto,
            )
            if (!awaitingReply) {
                cancelTask = null
                val next = current.followUps.entries.firstOrNull()
                if (auto && next != null) {
                    if (dispatchFollowUp(id, next.id, cancel, sendIfIdle, automatic = true)) return
                    // Another send raced us, or permission was revoked: preserve queue, disarm.
                    _session.value = _session.value?.copy(autoNext = false)
                }
                if (mainAppResumed && !current.hasInboxDraft && current.followUps.entries.isEmpty()) retireCompletedResult(_session.value ?: return)
            }
        }
    }
    fun registerAssistantConversation(id: Uuid) { synchronized(stateLock) { assistantConversations.add(id) } }
    fun unregisterAssistantConversation(id: Uuid) { synchronized(stateLock) { assistantConversations.remove(id) } }

    /** The in-app chat takes over the same work without resurrecting the dismissed assistant. */
    fun releaseAssistantOverlay(id: Uuid) = synchronized(stateLock) {
        assistantConversations.remove(id)
        val current = _session.value
        if (current?.conversationId == id && current.systemAssistant) {
            if (current.running || current.hasInboxDraft || current.followUps.entries.isNotEmpty()) {
                _session.value = current.copy(systemAssistant = false, inboxOpen = false, autoNext = false, returnRequested = false,
                    returnFailed = false, resultPresented = false)
            } else retireCompletedResult(current)
            assistantDocked.value = null
            assistantReturning.value = false
        }
    }

    suspend fun <T> runAction(
        id: Uuid,
        assistantId: Uuid,
        action: String,
        cancel: () -> Unit,
        generationId: Uuid? = null,
        block: suspend () -> T,
    ): T = gate.withLock {
        check(controller.value != null) { "Enable LastChat Phone use in Android accessibility settings first." }
        val starting = synchronized(stateLock) {
            val current = _session.value
            check(current == null || !current.running || current.conversationId == id) {
                "Another conversation is using the phone. Stop that task before starting this one."
            }
            if (current?.conversationId != id || !current.running) {
                cancelTask = cancel
                controlsReady.value = null
                if (draftOwner != id) { replyDraft = ""; draftOwner = null }
                val retained = current?.takeIf { it.conversationId == id && it.assistantId == assistantId }
                if (retained == null) clearTaskInboxDraft()
                _session.value = PhoneUseTask(id, assistantId, id in assistantConversations, action,
                    followUps = retained?.followUps ?: PhoneFollowUpQueue(), hasInboxDraft = retained?.hasInboxDraft == true,
                    generationId = generationId)
                true
            } else {
                check(generationId == null || current.generationId == null || generationId == current.generationId) {
                    "Phone action belongs to a replaced generation."
                }
                _session.value = current.copy(generationId = generationId ?: current.generationId,
                    action = action, awaitingReply = false, returnRequested = false, returnFailed = false, error = null)
                false
            }
        }
        withTimeout(5000) {
            combine(controlsReady, session) { ready, task ->
                ready == id || task?.conversationId != id || !task.running
            }.first { it }
        }
        val wasPaused = _session.value?.paused == true
        session.first { it?.conversationId != id || !it.paused }
        if (_session.value?.systemAssistant == true && (starting || wasPaused || assistantUiVisible.value)) {
            withTimeout(5000) { assistantUiVisible.first { !it } }
            // Wait for the activity-to-dock handoff to finish before acting on the target app.
            delay(40)
        }
        // Acquire the gesture slot and check focus under the same lock. If the editor opens
        // during an in-flight operation, it stays read-only until that operation completes.
        var admittedRevision = -1L
        while (true) {
            session.first { it?.conversationId != id || !it.running || (!it.paused && !it.inboxOpen) }
            val admitted = synchronized(stateLock) {
                val task = _session.value
                check(task != null && task.conversationId == id && task.running) { "Phone use stopped." }
                if (task.paused || task.inboxOpen) false
                else {
                    if (task.needsFreshObservation && action !in setOf("observe", "screenshot", "wait", "finish", "list_apps")) {
                        error("The user opened the floating chat. Observe the current screen again before acting.")
                    }
                    admittedRevision = task.inboxRevision
                    _session.value = task.copy(deviceActionInFlight = true)
                    true
                }
            }
            if (admitted) break
        }
        var fresh = false
        try {
            block().also { fresh = action == "observe" || action == "screenshot" }
        } finally {
            synchronized(stateLock) {
                val task = _session.value
                if (task?.conversationId == id && task.deviceActionInFlight) {
                    val refreshed = fresh && !task.inboxOpen && task.inboxRevision == admittedRevision
                    _session.value = task.copy(deviceActionInFlight = false,
                        needsFreshObservation = task.needsFreshObservation && !refreshed)
                }
            }
        }
    }

    fun togglePause() = synchronized(stateLock) {
        _session.value = _session.value?.let { if (it.running) it.copy(paused = !it.paused, autoNext = false) else it }
    }
    fun finish(id: Uuid) {
        synchronized(stateLock) {
            val current = _session.value ?: return
            if (current.conversationId != id) return
            _session.value = current.copy(running = false, paused = false)
            cancelTask = null
            if (mainAppResumed && !current.hasInboxDraft && current.followUps.entries.isEmpty()) retireCompletedResult(_session.value ?: return)
        }
    }
    /** Cancel the work while retaining the assistant surface and its reply/input ownership. */
    fun cancelAndReturn() {
        val cancel = synchronized(stateLock) {
            val current = _session.value ?: return
            val callback = cancelTask
            cancelTask = null
            clearTaskInboxDraft()
            if (current.systemAssistant) {
                _session.value = current.copy(running = false, paused = false, awaitingReply = false,
                    returnRequested = false, returnFailed = false, resultPresented = false,
                    inboxOpen = false, followUps = PhoneFollowUpQueue(), hasInboxDraft = false, autoNext = false)
            } else {
                _session.value = null
                replyDraft = ""
                draftOwner = null
                controlsReady.value = null
            }
            callback
        }
        cancel?.invoke()
    }

    fun stop() {
        val cancel = synchronized(stateLock) {
            val callback = cancelTask
            cancelTask = null
            _session.value = null
            clearTaskInboxDraft()
            replyDraft = ""; draftOwner = null
            assistantDocked.value = null
            assistantReturning.value = false
            controlsReady.value = null
            callback
        }
        cancel?.invoke()
    }
}

data class PhoneUseTask(
    val conversationId: Uuid,
    val assistantId: Uuid,
    val systemAssistant: Boolean,
    val action: String,
    val running: Boolean = true,
    val paused: Boolean = false,
    val awaitingReply: Boolean = false,
    val reply: String = "",
    val error: String? = null,
    val returnRequested: Boolean = false,
    val returnFailed: Boolean = false,
    val resultPresented: Boolean = false,
    val followUps: PhoneFollowUpQueue = PhoneFollowUpQueue(),
    val inboxOpen: Boolean = false,
    val hasInboxDraft: Boolean = false,
    val deviceActionInFlight: Boolean = false,
    val inboxRevision: Long = 0,
    val needsFreshObservation: Boolean = false,
    val autoNext: Boolean = false,
    val generationId: Uuid? = null,
)
