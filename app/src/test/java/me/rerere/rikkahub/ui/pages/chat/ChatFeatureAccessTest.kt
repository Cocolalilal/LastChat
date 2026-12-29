package me.rerere.rikkahub.ui.pages.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatFeatureAccessTest {
    @Test fun freshChatShowsBothRequirementsButDoesNotUnlockActions() {
        val access = chatFeatureAccess(true, false, false, true, false)
        assertEquals(ChatFeatureBlock.NeedsSavedChat, access.scheduleBlock)
        assertEquals(ChatFeatureBlock.NeedsModel, access.voiceBlock)
    }

    @Test fun configuredFreshChatCanStartVoiceWithoutSendingTextFirst() {
        val access = chatFeatureAccess(true, false, true, true, false)
        assertEquals(ChatFeatureBlock.NeedsSavedChat, access.scheduleBlock)
        assertNull(access.voiceBlock)
    }

    @Test fun normalSavedChatAllowsBoth() {
        val access = chatFeatureAccess(true, true, true, true, false)
        assertNull(access.scheduleBlock)
        assertNull(access.voiceBlock)
    }

    @Test fun temporaryChatNeverAllowsSchedule() {
        val access = chatFeatureAccess(false, true, true, true, false)
        assertEquals(ChatFeatureBlock.NeedsNormalChat, access.scheduleBlock)
        assertNull(access.voiceBlock)
    }

    @Test fun uninitializedChatDoesNotStartActions() {
        val access = chatFeatureAccess(true, true, true, false, false)
        assertEquals(ChatFeatureBlock.NeedsSavedChat, access.scheduleBlock)
        assertEquals(ChatFeatureBlock.Busy, access.voiceBlock)
    }

    @Test fun voiceDoesNotOpenWhileBusy() {
        val access = chatFeatureAccess(true, true, true, true, true)
        assertNull(access.scheduleBlock)
        assertEquals(ChatFeatureBlock.Busy, access.voiceBlock)
    }
}
