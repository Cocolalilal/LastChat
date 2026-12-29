package me.rerere.rikkahub.data.ai.media

import java.net.URI
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.buildEffectiveApiKeyPool
import me.rerere.ai.provider.isNvidiaNim
import me.rerere.rikkahub.data.datastore.Settings

internal fun isManagedMediaAccount(owner: ProviderSetting.OpenAI): Boolean {
    if (!owner.enabled || owner.subscriptionAccount != null || !owner.isNvidiaNim()) return false
    val u = runCatching { URI(owner.baseUrl.trim()) }.getOrNull() ?: return false
    return u.scheme.equals("https", true) && u.host.equals("integrate.api.nvidia.com", true) &&
        u.port in setOf(-1, 443) && u.userInfo == null && u.query == null && u.fragment == null &&
        (owner.apiKey.isNotBlank() || owner.buildEffectiveApiKeyPool().isNotEmpty())
}

internal fun cosmosImageModelId(accountId: kotlin.uuid.Uuid): kotlin.uuid.Uuid = kotlin.uuid.Uuid.parse(
    java.util.UUID.nameUUIDFromBytes("lastchat:cosmos-media:$accountId".toByteArray(Charsets.UTF_8)).toString())

/** Consent is bound to one provider account; never infer it from a provider name or vision-input flag. */
internal fun authorizedHostedMediaAccount(s: Settings): ProviderSetting.OpenAI? =
    s.providers.filterIsInstance<ProviderSetting.OpenAI>().singleOrNull { it.id == s.nvidiaMediaAccountId && isManagedMediaAccount(it) }
