package me.rerere.rikkahub.utils

import me.rerere.ai.util.KeyRequestException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NvidiaReplyErrorsTest {
    @Test fun recognizedProviderErrorsDoNotExposeTechnicalDetails() {
        assertEquals(NvidiaReplyIssue.AUTH, KeyRequestException(401, "private-model").nvidiaReplyIssue())
        assertEquals(NvidiaReplyIssue.LIMIT, KeyRequestException(429, "private-model").nvidiaReplyIssue())
        assertEquals(NvidiaReplyIssue.UNAVAILABLE, KeyRequestException(503, "private-model").nvidiaReplyIssue())
        assertEquals(NvidiaReplyIssue.UNAVAILABLE, IllegalStateException("No compatible NVIDIA model for this request").nvidiaReplyIssue())
        assertEquals(NvidiaReplyIssue.TIMEOUT, IllegalStateException("The connection was interrupted before the model replied. Check your internet connection and try again.").nvidiaReplyIssue())
        assertEquals(NvidiaReplyIssue.TIMEOUT, java.net.UnknownHostException("internal-hostname").nvidiaReplyIssue())
    }
    @Test fun partialAndUncertainActionAreNotPresentedAsSafeReplays() {
        assertEquals(NvidiaReplyIssue.INTERRUPTED, IllegalStateException("NVIDIA stopped responding mid-reply").nvidiaReplyIssue())
        assertEquals(NvidiaReplyIssue.INTERRUPTED, IllegalStateException("The connection was interrupted mid-reply. Received output was kept.").nvidiaReplyIssue())
        assertNull(IllegalStateException("The image submission may have completed. Do not repeat it automatically.").nvidiaReplyIssue())
    }
}
