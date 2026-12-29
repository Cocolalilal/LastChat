package me.rerere.rikkahub.phoneuse

import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.uuid.Uuid

/**
 * Run-local evidence, never persisted or inferred from model prose. A completed coroutine
 * alone is NOT evidence: generation handles some failures internally. Only the exact run's
 * explicit verified phone completion, persisted final reply and normal job exit qualify.
 */
internal class PhoneGenerationProof(val queued: Boolean = false) : AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<PhoneGenerationProof>
    val id: Uuid = Uuid.random()
    private var failed = false
    private var observed = false
    private var finished = false
    private var reply: Uuid? = null

    @Synchronized fun fail() { failed = true }

    @Synchronized fun actionSucceeded(action: String, completionStatus: String? = null) {
        if (action == "finish") {
            if (completionStatus == "completed" && observed && !finished) finished = true
            else failed = true
            return
        }
        // After finish, another action means the previous completion was not final.
        if (finished) failed = true
        observed = action == "observe" || action == "screenshot"
    }

    @Synchronized fun persistedFinalReply(messageId: Uuid) { reply = messageId }

    @Synchronized fun canAdvance(normalExit: Boolean, finalReplyId: Uuid?): Boolean =
        normalExit && !failed && finished && reply != null && reply == finalReplyId
}
