package me.rerere.ai.ui

import me.rerere.ai.util.json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.uuid.Uuid

class GroupSenderAnnotationTest {
    @Test
    fun groupSenderAnnotationSerializesWithExpectedTypeAndRoundTrips() {
        val assistantId = Uuid.parse("11111111-2222-3333-4444-555555555555")
        val annotation: UIMessageAnnotation = UIMessageAnnotation.GroupSender(assistantId.toString())

        val encoded = json.encodeToString(UIMessageAnnotation.serializer(), annotation)
        assertTrue("Expected serial name group_sender in $encoded", encoded.contains("\"group_sender\""))
        assertTrue("Expected assistantId in $encoded", encoded.contains(assistantId.toString()))

        val decoded = json.decodeFromString(UIMessageAnnotation.serializer(), encoded)
        assertEquals(annotation, decoded)
    }

    @Test
    fun uiMessageGroupSenderHelpersAttachReplaceAndPreserveOtherAnnotations() {
        val firstId = Uuid.parse("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee")
        val secondId = Uuid.parse("12345678-1234-1234-1234-1234567890ab")
        val citation = UIMessageAnnotation.UrlCitation(title = "Docs", url = "https://example.com")

        val base = UIMessage.assistant("Hello").copy(annotations = listOf(citation))
        assertNull(base.groupSenderId())

        val withFirst = base.withGroupSender(firstId)
        assertEquals(firstId, withFirst.groupSenderId())
        assertEquals(2, withFirst.annotations.size)
        assertTrue(citation in withFirst.annotations)

        val replaced = withFirst.withGroupSender(secondId)
        assertEquals(secondId, replaced.groupSenderId())
        assertEquals(2, replaced.annotations.size)
        assertEquals(1, replaced.annotations.count { it is UIMessageAnnotation.GroupSender })

        // Full UIMessage JSON round-trip preserves GroupSender annotation
        val encodedMsg = json.encodeToString(UIMessage.serializer(), replaced)
        val decodedMsg = json.decodeFromString(UIMessage.serializer(), encodedMsg)
        assertEquals(secondId, decodedMsg.groupSenderId())
    }

    @Test
    fun invalidUuidInGroupSenderReturnsNullSafely() {
        val malformed = UIMessage.assistant("Hi").copy(
            annotations = listOf(UIMessageAnnotation.GroupSender("not-a-uuid")),
        )
        assertNull(malformed.groupSenderId())
    }
}
