package me.rerere.rikkahub.data.ai

import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.nvidiaAutoModel
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.ui.activity.resolveConfirmedFarmPhotoAssistant
import org.junit.Assert.*
import org.junit.Test

/** ART executes the host's actual pre-import/pre-send guard. No Activity, key storage, or HTTP call. */
class FarmConfirmedPhotoDispatchTest {
    @Test fun missingKeyAndWrongProviderCannotDispatchConfirmedPhoto() {
        val automatic = nvidiaAutoModel()
        val assistant = Assistant(name = "Fixture", chatModelId = automatic.id)
        val provider = ProviderSetting.OpenAI(
            baseUrl = "https://integrate.api.nvidia.com/v1", apiKey = "",
            models = listOf(automatic)
        )
        val settings = Settings(init = false, providers = listOf(provider),
            assistants = listOf(assistant), assistantId = assistant.id, chatModelId = automatic.id)
        assertNull(resolveConfirmedFarmPhotoAssistant(settings))
        // Synthetic string for the positive gate only. It is never saved, used by an API, or logged.
        val configured = provider.copy(apiKey = "fixture-only-not-a-real-key")
        assertEquals(assistant.id, resolveConfirmedFarmPhotoAssistant(settings.copy(providers = listOf(configured)))?.id)
        assertNull(resolveConfirmedFarmPhotoAssistant(settings.copy(providers = listOf(
            configured.copy(baseUrl = "https://integrate.api.nvidia.com.invalid/v1")))))
        assertNull(resolveConfirmedFarmPhotoAssistant(settings.copy(providers = listOf(configured.copy(enabled = false)))))
    }
}
