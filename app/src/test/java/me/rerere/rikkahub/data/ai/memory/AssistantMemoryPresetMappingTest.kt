package me.rerere.rikkahub.data.ai.memory

import me.rerere.memory.provider.PresetIds
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.utils.JsonInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantMemoryPresetMappingTest {

    @Test
    fun `assistant without memorySystemId derives preset from existing flags`() {
        val legacyJson = """
            {
                "name": "Mira",
                "enableMemory": true,
                "enableMemoryConsolidation": true,
                "useRagMemoryRetrieval": true,
                "enableRecentChatsReference": true
            }
        """.trimIndent()

        val decoded = JsonInstant.decodeFromString(Assistant.serializer(), legacyJson)
        assertNull(decoded.memorySystemId)
        assertEquals(PresetIds.LASTCHAT_ADVANCED, decoded.resolvedMemorySystemId())

        val basic = decoded.copy(enableMemoryConsolidation = false)
        assertEquals(PresetIds.LASTCHAT_BASIC, basic.resolvedMemorySystemId())
    }

    @Test
    fun `withMemoryPreset updates assistant flags consistently for Basic and Advanced`() {
        val off = Assistant(name = "Mira", enableMemory = false, useRagMemoryRetrieval = false)
        val advanced = off.withMemoryPreset(PresetIds.LASTCHAT_ADVANCED)
        assertEquals(PresetIds.LASTCHAT_ADVANCED, advanced.memorySystemId)
        assertTrue(advanced.enableMemory)
        assertTrue(advanced.enableMemoryConsolidation)
        assertTrue(advanced.useRagMemoryRetrieval)
        assertTrue(advanced.enableRecentChatsReference)
        assertTrue(advanced.ragIncludeCore)
        assertTrue(advanced.ragIncludeEpisodes)

        val basic = advanced.withMemoryPreset(PresetIds.LASTCHAT_BASIC)
        assertEquals(PresetIds.LASTCHAT_BASIC, basic.memorySystemId)
        assertTrue(basic.enableMemory)
        assertFalse(basic.enableMemoryConsolidation)
        assertEquals(PresetIds.LASTCHAT_BASIC, basic.resolvedMemorySystemId())
    }
}
