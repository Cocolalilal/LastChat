package me.rerere.memory.provider

/**
 * Registry and lookup for active [MemoryProvider] instances.
 * Mirrors `ProviderManager` in `:ai`.
 */
class MemoryProviderManager {
    private val providers = linkedMapOf<String, MemoryProvider<*>>()

    fun registerProvider(provider: MemoryProvider<*>) {
        providers[provider.descriptor.id] = provider
    }

    fun registerProvider(id: String, provider: MemoryProvider<*>) {
        providers[id] = provider
    }

    fun hasProvider(id: String): Boolean = id in providers

    fun getProvider(id: String): MemoryProvider<*> =
        providers[id] ?: throw IllegalArgumentException("MemoryProvider not found: $id")

    fun findProvider(id: String): MemoryProvider<*>? = providers[id]

    @Suppress("UNCHECKED_CAST")
    fun <S : MemoryProviderSetting> getProviderForSetting(setting: S): MemoryProvider<S> {
        return getProvider(setting.packageId) as MemoryProvider<S>
    }

    fun registeredProviderIds(): Set<String> = providers.keys.toSet()

    fun registeredDescriptors(): List<MemoryProviderDescriptor> =
        providers.values.map { it.descriptor }

    fun availablePresets(): List<PresetEntry> =
        PresetRegistry.availablePresets(providers.keys)
}
