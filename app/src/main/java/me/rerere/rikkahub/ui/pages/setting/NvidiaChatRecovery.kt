package me.rerere.rikkahub.ui.pages.setting

import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelType
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.isNvidiaAuto
import me.rerere.ai.provider.isNvidiaNim
import me.rerere.ai.provider.isNvidiaTextCandidate
import me.rerere.ai.provider.nvidiaAutoModel
import me.rerere.rikkahub.data.datastore.Settings
import kotlin.uuid.Uuid

/** Choose the model actually used in chats before falling back to the provider's first chat model. */
internal fun ProviderSetting.connectionTestSelection(activeModelId: Uuid?): Model? {
    fun eligible(model: Model) = model.type == ModelType.CHAT &&
        (!isNvidiaNim() || model.isNvidiaAuto() || model.isNvidiaTextCandidate())
    return models.firstOrNull { it.id == activeModelId && eligible(it) } ?: models.firstOrNull(::eligible)
}

/** Single ordered settings transaction. Other assistants, explicit saved models and keys stay intact. */
internal fun Settings.activateNvidiaAuto(providerId: Uuid, forAssistant: Uuid): Settings {
    val provider = providers.filterIsInstance<ProviderSetting.OpenAI>().firstOrNull { it.id == providerId }
    require(provider != null && provider.isNvidiaNim() && assistants.any { it.id == forAssistant }) {
        "Provider or assistant is no longer available."
    }
    val existing = provider.models.firstOrNull { it.isNvidiaAuto() }
    val automatic = existing ?: nvidiaAutoModel()
    val enabled = if (provider.enabled && existing != null) provider else provider.copy(
        enabled = true, models = if (existing == null) provider.models + automatic else provider.models,
    ).also { it.resolvedApiKeyPool = provider.resolvedApiKeyPool }
    return copy(
        providers = providers.map { if (it.id == providerId) enabled else it },
        assistants = assistants.map { if (it.id == forAssistant) it.copy(chatModelId = automatic.id) else it },
    )
}
