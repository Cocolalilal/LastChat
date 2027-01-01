package me.rerere.memory.provider

import me.rerere.memory.legacy.LegacyMemoryFlags
import me.rerere.memory.legacy.LegacyMemoryMode
import me.rerere.memory.legacy.LegacyMemoryPresetMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetRegistryAndMappingTest {

    @Test
    fun `preset registry exposes all 4 built-in presets and marks P0 presets implemented`() {
        val all = PresetRegistry.allPresets()
        assertEquals(4, all.size)
        assertEquals(
            listOf(
                PresetIds.LASTCHAT_BASIC,
                PresetIds.LASTCHAT_ADVANCED,
                PresetIds.LASTCHAT_HERMES,
                PresetIds.RIKKAHUB_MEMORY,
            ),
            all.map { it.descriptor.id },
        )

        val available = PresetRegistry.availablePresets()
        assertTrue(available.any { it.descriptor.id == PresetIds.LASTCHAT_BASIC })
        assertTrue(available.any { it.descriptor.id == PresetIds.LASTCHAT_ADVANCED })
        assertNotNull(PresetRegistry.findPreset(PresetIds.LASTCHAT_BASIC))
        assertNotNull(PresetRegistry.findPreset(PresetIds.LASTCHAT_ADVANCED))
    }

    @Test
    fun `flag to preset mapping reproduces all 5 legacy memory modes accurately`() {
        val off = LegacyMemoryFlags(enableMemory = false)
        assertEquals(LegacyMemoryMode.OFF, LegacyMemoryPresetMapper.deriveMode(off))
        assertEquals(PresetIds.LASTCHAT_BASIC, LegacyMemoryPresetMapper.resolvePresetId(off))
        assertFalse(LegacyMemoryPresetMapper.toProviderSetting(off).enabled)

        val basicAll = LegacyMemoryFlags(
            enableMemory = true,
            useRagMemoryRetrieval = false,
            enableRecentChatsReference = false,
            enableMemoryConsolidation = false,
        )
        assertEquals(LegacyMemoryMode.BASIC, LegacyMemoryPresetMapper.deriveMode(basicAll))
        assertEquals(PresetIds.LASTCHAT_BASIC, LegacyMemoryPresetMapper.resolvePresetId(basicAll))

        val basicRecent = basicAll.copy(enableRecentChatsReference = true)
        assertEquals(LegacyMemoryMode.BASIC_RECENT, LegacyMemoryPresetMapper.deriveMode(basicRecent))
        assertEquals(PresetIds.LASTCHAT_BASIC, LegacyMemoryPresetMapper.resolvePresetId(basicRecent))

        val basicRag = basicAll.copy(useRagMemoryRetrieval = true)
        assertEquals(LegacyMemoryMode.BASIC_RAG, LegacyMemoryPresetMapper.deriveMode(basicRag))
        assertEquals(PresetIds.LASTCHAT_BASIC, LegacyMemoryPresetMapper.resolvePresetId(basicRag))

        val advanced = basicRag.copy(enableMemoryConsolidation = true, enableRecentChatsReference = true)
        assertEquals(LegacyMemoryMode.ADVANCED, LegacyMemoryPresetMapper.deriveMode(advanced))
        assertEquals(PresetIds.LASTCHAT_ADVANCED, LegacyMemoryPresetMapper.resolvePresetId(advanced))
    }

    @Test
    fun `switching presets keeps existing memory flags consistent`() {
        val initial = LegacyMemoryFlags(
            enableMemory = false,
            useRagMemoryRetrieval = false,
            ragSimilarityThreshold = 0.55f,
            ragLimit = 12,
            ragIncludeCore = false,
            ragIncludeEpisodes = false,
            enableRecentChatsReference = false,
            enableMemorySearchTool = true,
            enableMemoryConsolidation = false,
        )

        val switchedToAdvanced = LegacyMemoryPresetMapper.applyPresetSelection(initial, PresetIds.LASTCHAT_ADVANCED)
        assertTrue(switchedToAdvanced.enableMemory)
        assertTrue(switchedToAdvanced.enableMemoryConsolidation)
        assertTrue(switchedToAdvanced.useRagMemoryRetrieval)
        assertTrue(switchedToAdvanced.enableRecentChatsReference)
        assertTrue(switchedToAdvanced.ragIncludeCore)
        assertTrue(switchedToAdvanced.ragIncludeEpisodes)
        assertEquals(0.55f, switchedToAdvanced.ragSimilarityThreshold)
        assertEquals(12, switchedToAdvanced.ragLimit)
        assertTrue(switchedToAdvanced.enableMemorySearchTool)

        val switchedBackToBasic = LegacyMemoryPresetMapper.applyPresetSelection(switchedToAdvanced, PresetIds.LASTCHAT_BASIC)
        assertTrue(switchedBackToBasic.enableMemory)
        assertFalse(switchedBackToBasic.enableMemoryConsolidation)
        assertTrue(switchedBackToBasic.useRagMemoryRetrieval)
        assertEquals(12, switchedBackToBasic.ragLimit)
    }

    @Test
    fun `toProviderSetting and readFlagsFromSetting round-trip faithfully`() {
        val flags = LegacyMemoryFlags(
            enableMemory = true,
            useRagMemoryRetrieval = false,
            ragSimilarityThreshold = 0.6f,
            ragLimit = 15,
            ragIncludeCore = true,
            ragIncludeEpisodes = false,
            enableRecentChatsReference = true,
            enableMemorySearchTool = true,
            enableMemoryConsolidation = false,
            consolidationDelayMinutes = 45,
        )
        val setting = LegacyMemoryPresetMapper.toProviderSetting(flags)
        val restored = LegacyMemoryPresetMapper.readFlagsFromSetting(setting)
        assertEquals(flags, restored)
    }

    @Test
    fun `explicit non-legacy preset id is preserved by resolver`() {
        val flags = LegacyMemoryFlags(enableMemory = true, enableMemoryConsolidation = false)
        assertEquals(
            PresetIds.LASTCHAT_HERMES,
            LegacyMemoryPresetMapper.resolvePresetId(flags, explicitSystemId = PresetIds.LASTCHAT_HERMES),
        )
    }
}
