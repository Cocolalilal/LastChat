package me.rerere.rikkahub.data.ai.memory

import me.rerere.memory.legacy.LegacyMemoryFlags
import me.rerere.memory.legacy.LegacyMemoryPresetMapper
import me.rerere.memory.provider.MemoryProviderSetting
import me.rerere.rikkahub.data.model.Assistant

fun Assistant.toLegacyMemoryFlags(): LegacyMemoryFlags = LegacyMemoryFlags(
    enableMemory = enableMemory,
    useRagMemoryRetrieval = useRagMemoryRetrieval,
    ragSimilarityThreshold = ragSimilarityThreshold,
    ragLimit = ragLimit,
    ragIncludeCore = ragIncludeCore,
    ragIncludeEpisodes = ragIncludeEpisodes,
    enableRecentChatsReference = enableRecentChatsReference,
    enableMemorySearchTool = enableMemorySearchTool,
    enableMemoryConsolidation = enableMemoryConsolidation,
    consolidationDelayMinutes = consolidationDelayMinutes,
)

fun Assistant.resolvedMemorySystemId(): String =
    LegacyMemoryPresetMapper.resolvePresetId(
        flags = toLegacyMemoryFlags(),
        explicitSystemId = memorySystemId,
    )

fun Assistant.resolvedMemoryProviderSetting(): MemoryProviderSetting.Packaged =
    LegacyMemoryPresetMapper.toProviderSetting(
        flags = toLegacyMemoryFlags(),
        explicitSystemId = memorySystemId,
    )

fun Assistant.withMemoryPreset(presetId: String): Assistant {
    val updatedFlags = LegacyMemoryPresetMapper.applyPresetSelection(
        current = toLegacyMemoryFlags(),
        presetId = presetId,
    )
    return copy(
        memorySystemId = presetId,
        enableMemory = updatedFlags.enableMemory,
        useRagMemoryRetrieval = updatedFlags.useRagMemoryRetrieval,
        ragSimilarityThreshold = updatedFlags.ragSimilarityThreshold,
        ragLimit = updatedFlags.ragLimit,
        ragIncludeCore = updatedFlags.ragIncludeCore,
        ragIncludeEpisodes = updatedFlags.ragIncludeEpisodes,
        enableRecentChatsReference = updatedFlags.enableRecentChatsReference,
        enableMemorySearchTool = updatedFlags.enableMemorySearchTool,
        enableMemoryConsolidation = updatedFlags.enableMemoryConsolidation,
        consolidationDelayMinutes = updatedFlags.consolidationDelayMinutes,
    )
}
