package me.rerere.rikkahub.service

import kotlin.uuid.Uuid
import org.junit.Assert.*
import org.junit.Test

class HeldTextDraftsTest {
    @Test fun preservesExactTextAndRestoresOldestFirstWithoutDispatch() {
        val drafts = HeldTextDrafts()
        val chat = Uuid.random()
        assertTrue(drafts.offer(chat, " पहला सवाल "))
        assertTrue(drafts.offer(chat, "second"))
        assertEquals(listOf(" पहला सवाल ", "second"), drafts.drafts.value[chat])
        assertEquals(" पहला सवाल ", drafts.takeOldest(chat))
        assertEquals("second", drafts.takeOldest(chat))
        assertNull(drafts.takeOldest(chat))
    }

    @Test fun rejectsOverCapacityWithoutChangingExistingDrafts() {
        val drafts = HeldTextDrafts()
        val chat = Uuid.random()
        repeat(5) { assertTrue(drafts.offer(chat, "draft $it")) }
        assertFalse(drafts.offer(chat, "sixth"))
        assertFalse(drafts.offer(chat, " "))
        assertFalse(drafts.offer(chat, "x".repeat(4001)))
        assertEquals((0..4).map { "draft $it" }, drafts.drafts.value[chat])
    }

    @Test fun clearingOneChatDoesNotAffectOthersAndNothingAutomaticallyDrains() {
        val drafts = HeldTextDrafts()
        val first = Uuid.random()
        val second = Uuid.random()
        drafts.offer(first, "first")
        drafts.offer(second, "second")
        drafts.clear(first)
        assertNull(drafts.takeOldest(first))
        assertEquals(listOf("second"), drafts.drafts.value[second])
    }

    @Test fun globallyBoundedSessionRetainsAllAcceptedDrafts() {
        val drafts = HeldTextDrafts()
        repeat(50) { assertTrue(drafts.offer(Uuid.random(), "draft")) }
        assertFalse(drafts.offer(Uuid.random(), "over limit"))
        assertEquals(50, drafts.drafts.value.values.sumOf { it.size })
    }
}
