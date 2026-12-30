package me.rerere.ai.provider

import me.rerere.ai.provider.providers.ClaudeProvider
import me.rerere.ai.provider.providers.ComfyUIProvider
import me.rerere.ai.provider.providers.GoogleProvider
import me.rerere.ai.provider.providers.opencode.OpenCodeProvider
import me.rerere.ai.provider.providers.opencode.OpenCodeEndpoint
import me.rerere.ai.provider.providers.venice.VeniceEndpoint
import me.rerere.ai.provider.providers.venice.VeniceProvider
import me.rerere.ai.provider.providers.OpenAIProvider
import me.rerere.common.platform.PlatformHttpClient
import me.rerere.common.platform.PlatformJwtSigner
import me.rerere.common.platform.PlatformMediaEncoder

/**
 * Provider管理器，负责注册和获取Provider实例
 */
class ProviderManager(
    platformHttpClient: PlatformHttpClient,
    platformMediaEncoder: PlatformMediaEncoder,
    platformJwtSigner: PlatformJwtSigner,
    private val nvidiaOnly: Boolean = false,
) {
    // 存储已注册的Provider实例
    private val providers = mutableMapOf<String, Provider<*>>()

    init {
        // 注册默认Provider
        registerProvider("openai", OpenAIProvider(platformHttpClient, platformMediaEncoder))
        if (!nvidiaOnly) {
        registerProvider("opencode", OpenCodeProvider(platformHttpClient, platformMediaEncoder, platformJwtSigner))
        registerProvider("venice", VeniceProvider(platformHttpClient, platformMediaEncoder))
        registerProvider("google", GoogleProvider(platformHttpClient, platformMediaEncoder, platformJwtSigner))
        registerProvider("claude", ClaudeProvider(platformHttpClient, platformMediaEncoder))
        registerProvider("comfyui", ComfyUIProvider(platformHttpClient))
        }
    }

    /**
     * 注册Provider实例
     *
     * @param name Provider名称
     * @param provider Provider实例
     */
    fun registerProvider(name: String, provider: Provider<*>) {
        if (!nvidiaOnly || name == "openai") providers[name] = provider
    }

    /**
     * 获取Provider实例
     *
     * @param name Provider名称
     * @return Provider实例，如果不存在则返回null
     */
    fun getProvider(name: String): Provider<*> {
        return providers[name] ?: throw IllegalArgumentException("Provider not found: $name")
    }

    /**
     * 根据ProviderSetting获取对应的Provider实例
     *
     * @param setting Provider设置
     * @return Provider实例，如果不存在则返回null
     */
    fun <T : ProviderSetting> getProviderByType(setting: T): Provider<T> {
        if (nvidiaOnly) {
            require(setting is ProviderSetting.OpenAI && setting.isNvidiaNim() && setting.subscriptionAccount == null && setting.enabled) {
                "LastChat Lite supports only the configured NVIDIA NIM provider."
            }
            @Suppress("UNCHECKED_CAST")
            return getProvider("openai") as Provider<T>
        }
        @Suppress("UNCHECKED_CAST")
        return when (setting) {
            is ProviderSetting.OpenAI -> getProvider(when {
                setting.subscriptionAccount != null -> "subscription"
                OpenCodeEndpoint.from(setting.baseUrl) != null -> "opencode"
                VeniceEndpoint.matches(setting.baseUrl) -> "venice"
                else -> "openai"
            })
            is ProviderSetting.Google -> getProvider("google")
            is ProviderSetting.Claude -> getProvider("claude")
            is ProviderSetting.ComfyUI -> getProvider("comfyui")
            // The on-device provider lives in :local-llm (which depends on :ai), so it can't be
            // constructed here. The app registers it at startup via registerProvider("litert_local", ...).
            is ProviderSetting.LiteRtLocal -> getProvider("litert_local")
        } as Provider<T>
    }
}
