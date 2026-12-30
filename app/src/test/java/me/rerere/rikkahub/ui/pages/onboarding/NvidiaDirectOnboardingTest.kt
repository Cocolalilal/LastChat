package me.rerere.rikkahub.ui.pages.onboarding

import android.app.Application
import me.rerere.ai.provider.ApiKeyEntry
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.isNvidiaAuto
import me.rerere.ai.provider.isNvidiaNim
import me.rerere.rikkahub.data.datastore.DEFAULT_PROVIDERS
import me.rerere.rikkahub.data.datastore.Settings
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NvidiaDirectOnboardingTest {
    @Test fun savesKeyOnExistingSeedWithoutChangingVirtualModelId() {
        val seed = DEFAULT_PROVIDERS.filterIsInstance<ProviderSetting.OpenAI>().first { it.isNvidiaNim() }
        val old = ApiKeyEntry(name = "Existing", key = "synthetic-old")
        val current = Settings(providers = listOf(seed.copy(apiKeyPool = listOf(old))))
        val saved = current.withOnboardingNvidiaKey("synthetic-test")
        val provider = saved.providers.single() as ProviderSetting.OpenAI
        assertTrue(saved.setupCompleted)
        assertEquals(seed.id, provider.id)
        assertEquals(seed.models.first { it.isNvidiaAuto() }.id, saved.chatModelId)
        assertEquals(old, provider.apiKeyPool[1])
        assertEquals("synthetic-test", provider.apiKeyPool[0].key)
        assertFalse(provider.apiKeyPool[0].exportable)
        assertEquals(saved.chatModelId, saved.titleModelId)
    }

    @Test fun aNewKeyDoesNotDeleteExistingProviderRecords() {
        val legacy = ProviderSetting.OpenAI(name = "Legacy stored record")
        val current = Settings(providers = listOf(legacy))
        val saved = current.withOnboardingNvidiaKey("synthetic-test")
        assertEquals(legacy, saved.providers.first())
        assertTrue(saved.providers.last().isNvidiaNim())
        assertTrue(saved.setupCompleted)
    }
}
