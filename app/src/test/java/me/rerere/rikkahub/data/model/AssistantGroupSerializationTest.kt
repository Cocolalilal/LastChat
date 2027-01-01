package me.rerere.rikkahub.data.model

import me.rerere.rikkahub.utils.JsonInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.uuid.Uuid

class AssistantGroupSerializationTest {
    @Test
    fun legacyAssistantJsonDeserializesWithSafeGroupDefaults() {
        val legacyJson = """
            {
              "id": "0950e2dc-9bd5-4801-afa3-aa887aa36b4e",
              "name": "Generical",
              "systemPrompt": "You are helpful."
            }
        """.trimIndent()

        val decoded = JsonInstant.decodeFromString(Assistant.serializer(), legacyJson)

        assertEquals("Generical", decoded.name)
        assertFalse(decoded.isGroup)
        assertEquals(emptyList<Uuid>(), decoded.memberIds)
        assertNull(decoded.hostModelId)
        assertNull(decoded.hostInstructions)
        assertEquals(DEFAULT_GROUP_MAX_CHAIN, decoded.groupMaxChain)
    }

    @Test
    fun groupAssistantRoundTripsWithAllGroupFieldsPreserved() {
        val memberA = Uuid.parse("11111111-1111-1111-1111-111111111111")
        val memberB = Uuid.parse("22222222-2222-2222-2222-222222222222")
        val hostModelId = Uuid.parse("99999999-9999-9999-9999-999999999999")

        val group = Assistant(
            id = Uuid.parse("33333333-3333-3333-3333-333333333333"),
            name = "Dev & JSON",
            isGroup = true,
            memberIds = listOf(memberA, memberB),
            hostModelId = hostModelId,
            hostInstructions = "Let Programmer write code first, then Converter formats it.",
            groupMaxChain = 7,
        )

        val encoded = JsonInstant.encodeToString(Assistant.serializer(), group)
        val decoded = JsonInstant.decodeFromString(Assistant.serializer(), encoded)

        assertTrue(decoded.isGroup)
        assertEquals("Dev & JSON", decoded.name)
        assertEquals(listOf(memberA, memberB), decoded.memberIds)
        assertEquals(hostModelId, decoded.hostModelId)
        assertEquals("Let Programmer write code first, then Converter formats it.", decoded.hostInstructions)
        assertEquals(7, decoded.groupMaxChain)
    }
}
