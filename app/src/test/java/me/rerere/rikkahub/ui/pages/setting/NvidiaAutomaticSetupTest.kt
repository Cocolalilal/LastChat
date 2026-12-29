package me.rerere.rikkahub.ui.pages.setting

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import me.rerere.ai.provider.ApiKeyEntry
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.NvidiaKeyInputException
import me.rerere.ai.provider.NvidiaModelHealth
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.isNvidiaAuto
import me.rerere.ai.provider.nvidiaAutoModel
import me.rerere.ai.util.KeyRequestException
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.Assistant
import org.junit.Assert.*
import org.junit.Test

class NvidiaAutomaticSetupTest {
    private val chat = Model(modelId = "google/gemma-3-12b-it")
    private val specialist = Model(modelId = "fastino/gliner2-pii")
    private val manual = Model(modelId = "nvidia/nemotron-3-ultra-550b-a55b")
    private val nvidia = ProviderSetting.OpenAI(
        name = "NVIDIA NIM", baseUrl = "https://integrate.api.nvidia.com/v1",
        models = listOf(manual), enabled = true,
    )

    @Test fun firstExplicitKeySaveAddsAutoForOnlyCurrentAssistantAfterRealCatalogueRead() = runBlocking {
        val owner = Assistant()
        val unrelated = Assistant(chatModelId = manual.id)
        val before = Settings(providers = listOf(nvidia), assistants = listOf(owner, unrelated),
            assistantId = owner.id, chatModelId = manual.id)
        val key = ApiKeyEntry(key = "fixture-key")
        val saved = nvidia.copy(apiKeyPool = listOf(key))
        assertTrue(saved.hasNewNvidiaSecretComparedWith(nvidia))
        assertFalse(before.preserveChatDuringNvidiaSetup(owner.id, nvidia.id))
        var calls = 0
        val catalog = fetchNvidiaSetupCatalog(listModels = { calls++; listOf(chat, specialist, chat) })
        assertEquals(1, calls)
        assertEquals(listOf(chat), catalog.models)
        assertNull(catalog.failure)
        val after = before.copy(providers = listOf(saved)).applyNvidiaAutomaticSetup(
            saved, owner.id, manual.id, false, catalog.models, NvidiaModelHealth.capture(saved),
        )
        val ready = after.providers.single() as ProviderSetting.OpenAI
        val auto = ready.models.single { it.isNvidiaAuto() }
        assertEquals(auto.id, after.assistants.first().chatModelId)
        assertEquals(unrelated, after.assistants.last())
        assertEquals(before.chatModelId, after.chatModelId)
        assertEquals(listOf(key), ready.apiKeyPool)
        assertEquals(listOf(chat), ready.nvidiaAutoCandidates)
        assertTrue(manual in ready.models)
        // A second key save refreshes the catalogue without duplicating Auto.
        val second = after.applyNvidiaAutomaticSetup(ready, owner.id, auto.id, false, listOf(chat), NvidiaModelHealth.capture(ready))
        assertEquals(auto, (second.providers.single()).models.single { it.isNvidiaAuto() })
    }

    @Test fun preservesExplicitManualAndConfiguredOtherProviderChoices() {
        val otherModel = Model(modelId = "other-chat")
        val other = ProviderSetting.OpenAI(baseUrl = "https://example.test/v1", apiKey = "other-fixture",
            models = listOf(otherModel))
        val saved = nvidia.copy(apiKey = "fixture-key")
        for (selection in listOf(manual.id, otherModel.id)) {
            val active = Assistant(chatModelId = selection)
            val before = Settings(providers = listOf(saved, other), assistants = listOf(active), assistantId = active.id)
            assertTrue(before.preserveChatDuringNvidiaSetup(active.id, saved.id))
            val after = before.applyNvidiaAutomaticSetup(saved, active.id, selection, true, listOf(chat), NvidiaModelHealth.capture(saved))
            assertEquals(active, after.assistants.single())
            assertEquals(other, after.providers.last())
        }
        val inherited = Assistant()
        val before = Settings(providers = listOf(saved, other), assistants = listOf(inherited),
            assistantId = inherited.id, chatModelId = otherModel.id)
        assertTrue(before.preserveChatDuringNvidiaSetup(inherited.id, saved.id))
    }

    @Test fun existingAutomaticKeepsSameLocalIdAndUpdatesCatalog() {
        val auto = nvidiaAutoModel()
        val saved = nvidia.copy(apiKey = "fixture-key", models = nvidia.models + auto)
        val assistant = Assistant(chatModelId = auto.id)
        val before = Settings(providers = listOf(saved), assistants = listOf(assistant), assistantId = assistant.id)
        assertFalse(before.preserveChatDuringNvidiaSetup(assistant.id, saved.id))
        val after = before.applyNvidiaAutomaticSetup(saved, assistant.id, auto.id, false, listOf(chat), NvidiaModelHealth.capture(saved))
        assertEquals(auto.id, after.setupSelectedModel(assistant.id))
        assertEquals(listOf(chat), (after.providers.single() as ProviderSetting.OpenAI).nvidiaAutoCandidates)
    }

    @Test fun newerSelectionAndProviderKeyEditsAreNeverOverwritten() {
        val saved = nvidia.copy(apiKey = "fixture-key")
        val active = Assistant(chatModelId = manual.id)
        val before = Settings(providers = listOf(saved), assistants = listOf(active), assistantId = active.id)
        val changed = before.applyNvidiaAutomaticSetup(saved, active.id, null, false, listOf(chat), NvidiaModelHealth.capture(saved))
        assertEquals(active, changed.assistants.single())
        val newConnection = before.copy(providers = listOf(saved.copy(apiKey = "fixture-replaced")))
        assertSame(newConnection, newConnection.applyNvidiaAutomaticSetup(saved, active.id, manual.id, false, listOf(chat), NvidiaModelHealth.capture(saved)))
        val removed = before.copy(assistants = emptyList())
        assertSame(removed, removed.applyNvidiaAutomaticSetup(saved, active.id, manual.id, false, listOf(chat), NvidiaModelHealth.capture(saved)))
        assertSame(before, before.applyNvidiaAutomaticSetup(saved, active.id, manual.id, false, listOf(specialist), NvidiaModelHealth.capture(saved)))
    }

    @Test fun catalogAndSetupRejectSameKeyReturnAndPreserveLatestModelEdits() {
        val auto = nvidiaAutoModel()
        val saved = nvidia.copy(apiKey = "fixture-a", models = listOf(auto, manual))
        val owner = Assistant(chatModelId = auto.id)
        val before = Settings(providers = listOf(saved), assistants = listOf(owner), assistantId = owner.id)
        val old = checkNotNull(NvidiaModelHealth.capture(saved))
        val replaced = saved.copy(apiKey = "fixture-b")
        NvidiaModelHealth.connectionChanged(saved, replaced)
        NvidiaModelHealth.connectionChanged(replaced, saved)
        val latest = before.copy(providers = listOf(saved.copy(name = "New name", models = listOf(auto, manual, chat))))
        assertSame(latest, latest.applyNvidiaCatalogRefresh(saved.id, old, listOf(chat)))
        assertSame(latest, latest.applyNvidiaAutomaticSetup(saved, owner.id, auto.id, false, listOf(chat), old))
        val fresh = checkNotNull(NvidiaModelHealth.capture(saved))
        val updated = latest.applyNvidiaCatalogRefresh(saved.id, fresh, listOf(chat))
        val provider = updated.providers.single() as ProviderSetting.OpenAI
        assertEquals("New name", provider.name)
        assertEquals("fixture-a", provider.apiKey)
        assertEquals(listOf(auto.id, manual.id, chat.id), provider.models.map { it.id })
        assertEquals(listOf(chat), provider.nvidiaAutoCandidates)
    }

    @Test fun onlySecretChangesTriggerAutomaticSetupNotReorderOrRename() {
        val key = ApiKeyEntry(key = "fixture-value")
        val other = ApiKeyEntry(key = "fixture-other")
        val before = nvidia.copy(apiKeyPool = listOf(key, other))
        assertFalse(before.copy(apiKeyPool = listOf(other, key)).hasNewNvidiaSecretComparedWith(before))
        assertFalse(before.copy(apiKeyPool = listOf(key.copy(name = "renamed"), other)).hasNewNvidiaSecretComparedWith(before))
        assertFalse(before.copy(apiKeyPool = listOf(key.copy(enabled = false), other)).hasNewNvidiaSecretComparedWith(before))
        assertTrue(before.copy(apiKeyPool = listOf(key.copy(key = "fixture-new"), other)).hasNewNvidiaSecretComparedWith(before))
        assertFalse(before.copy(baseUrl = "https://example.test/v1", apiKeyPool = listOf(key.copy(key = "different")))
            .hasNewNvidiaSecretComparedWith(before))
    }

    @Test fun keyAndProviderErrorsAreExplicitAndNeverRetriedAsChat() = runBlocking {
        for ((status, expected) in listOf(
            401 to NvidiaSetupPhase.AUTH_ERROR, 403 to NvidiaSetupPhase.AUTH_ERROR,
            402 to NvidiaSetupPhase.RATE_LIMIT, 429 to NvidiaSetupPhase.RATE_LIMIT,
            404 to NvidiaSetupPhase.UNAVAILABLE,
        )) {
            var calls = 0
            val result = fetchNvidiaSetupCatalog(listModels = { calls++; throw KeyRequestException(status, "fixture") },
                retryDelayMs = 0)
            assertEquals(expected, result.failure)
            assertEquals(1, calls)
        }
        assertEquals(NvidiaSetupPhase.NEED_KEY, fetchNvidiaSetupCatalog(listModels = { throw NvidiaKeyInputException() }).failure)
        assertEquals(NvidiaSetupPhase.NO_CHAT, fetchNvidiaSetupCatalog(listModels = { listOf(specialist) }).failure)
    }

    @Test fun transientFailuresRetryAtMostOnceAndCancellationPropagates() = runTest {
        var tries = 0
        val recovered = fetchNvidiaSetupCatalog(listModels = {
            if (++tries == 1) throw KeyRequestException(503, "fixture")
            listOf(chat)
        }, retryDelayMs = 0)
        assertEquals(2, tries)
        assertEquals(listOf(chat), recovered.models)
        var timedOut = 0
        val failed = fetchNvidiaSetupCatalog(listModels = { timedOut++; delay(250); listOf(chat) },
            timeoutMs = 10, retryDelayMs = 0)
        assertEquals(NvidiaSetupPhase.UNAVAILABLE, failed.failure)
        assertEquals(2, timedOut)
        val cancel = CancellationException("fixture cancellation")
        var cancellationCalls = 0
        val propagated = runCatching {
            fetchNvidiaSetupCatalog(listModels = { cancellationCalls++; throw cancel })
        }.exceptionOrNull()
        // Coroutine stack-trace recovery may copy CancellationException while preserving its
        // cancellation semantics. Require propagation and make sure no retry was submitted.
        assertTrue(propagated is CancellationException)
        assertEquals(cancel.message, propagated?.message)
        assertEquals(1, cancellationCalls)
    }
}
