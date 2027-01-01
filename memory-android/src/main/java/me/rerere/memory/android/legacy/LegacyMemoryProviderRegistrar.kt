package me.rerere.memory.android.legacy

import me.rerere.memory.legacy.LegacyAdvancedMemoryProvider
import me.rerere.memory.legacy.LegacyBasicMemoryProvider
import me.rerere.memory.legacy.LegacyMemoryBridge
import me.rerere.memory.provider.MemoryProviderManager

/**
 * Registers the legacy built-in presets (`lastchat.basic` and `lastchat.advanced`)
 * backed by a host [LegacyMemoryBridge] onto [MemoryProviderManager].
 */
object LegacyMemoryProviderRegistrar {
    fun registerLegacyPresets(
        manager: MemoryProviderManager,
        bridge: LegacyMemoryBridge,
    ): MemoryProviderManager = manager.apply {
        registerProvider(LegacyBasicMemoryProvider(bridge))
        registerProvider(LegacyAdvancedMemoryProvider(bridge))
    }
}
