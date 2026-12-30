package me.rerere.rikkahub.ui.pages.onboarding

import android.app.Application
import me.rerere.ai.provider.ApiKeyEntry
import me.rerere.ai.provider.buildEffectiveApiKeyPool
import me.rerere.ai.util.SmartKeyRoulette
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
        assertEquals(old.copy(enabled = false), provider.apiKeyPool[1])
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

    @Test fun newDirectKeyReplacesStickySelectionButRetainsExistingPoolRecords() {
        val seed = DEFAULT_PROVIDERS.filterIsInstance<ProviderSetting.OpenAI>().first { it.isNvidiaNim() }
        val old = ApiKeyEntry(name = "Old active entry", key = "synthetic-old", exportable = false)
        val other = ApiKeyEntry(name = "Old secondary entry", key = "synthetic-secondary")
        val before = seed.copy(apiKeyPool = listOf(old, other))
        val router = SmartKeyRoulette()
        // Establish a sticky selected key before the explicit replacement.
        assertEquals(old.id, router.next(before.buildEffectiveApiKeyPool(), before.id, before.keyPoolConfig).id)
        val saved = Settings(providers = listOf(before)).withOnboardingNvidiaKey("synthetic-test")
        val after = saved.providers.single() as ProviderSetting.OpenAI
        assertEquals(listOf(old.copy(enabled = false), other.copy(enabled = false)), after.apiKeyPool.drop(1))
        assertEquals(listOf(old, other), before.apiKeyPool)
        assertEquals(1, after.apiKeyPool.count { it.enabled })
        val candidates = after.buildEffectiveApiKeyPool()
        assertEquals(1, candidates.size)
        assertEquals(after.apiKeyPool.first().id, candidates.single().id)
        repeat(3) {
            assertEquals(after.apiKeyPool.first().id, router.next(candidates, after.id, after.keyPoolConfig).id)
        }
    }

}
