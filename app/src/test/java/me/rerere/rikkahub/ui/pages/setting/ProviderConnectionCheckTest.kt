package me.rerere.rikkahub.ui.pages.setting

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.isNvidiaAuto
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.Assistant
import org.junit.Assert.*
import org.junit.Test

class ProviderConnectionCheckTest {
    @Test fun freshNvidiaKeyReadsCatalogOnceAndNeverSendsAnInferencePrompt() = runBlocking {
        val calls = mutableListOf<String>()
        val mode = connectionTestMode(hostedNvidia = true, hasKey = true, hasChatModel = false)
        assertEquals(ConnectionTestMode.CATALOG, mode)
        assertEquals(3, runConnectionCheck(mode, { calls.add("list"); 3 }, { calls.add("chat"); Unit }))
        assertEquals(listOf("list"), calls)
    }

    @Test fun chosenChatModelPreservesManualChatTestOnNvidiaAndOtherProviders() = runBlocking {
        for (hosted in listOf(false, true)) {
            var chat = 0
            val mode = connectionTestMode(hosted, hasKey = true, hasChatModel = true)
            assertEquals(ConnectionTestMode.CHAT, mode)
            assertNull(runConnectionCheck(mode, { error("unexpected list") }, { chat++ }))
            assertEquals(1, chat)
        }
    }

    @Test fun missingConfigurationCannotSilentlyAttemptNetwork() = runBlocking {
        val states = listOf(
            connectionTestMode(true, false, false),
            connectionTestMode(true, false, true),
            connectionTestMode(false, true, false),
        )
        assertEquals(listOf(ConnectionTestMode.NEED_KEY, ConnectionTestMode.NEED_KEY,
            ConnectionTestMode.NEED_MODEL), states)
        for (mode in states) {
            var calls = 0
            val error = runCatching { runConnectionCheck(mode, { ++calls }, { calls++ }) }.exceptionOrNull()
            assertTrue(error is IllegalStateException)
            assertEquals(0, calls)
        }
        assertEquals(ConnectionTestMode.CHAT, connectionTestMode(false, false, true))
    }

    @Test fun emptyCatalogAndFailureNeverFallBackToInference() = runBlocking {
        assertEquals(0, runConnectionCheck(ConnectionTestMode.CATALOG, { 0 }, { error("unexpected chat") }))
        val expected = IllegalStateException("fixture-only")
        val actual = runCatching { runConnectionCheck(ConnectionTestMode.CATALOG, { throw expected },
            { error("unexpected chat") }) }.exceptionOrNull()
        assertSame(expected, actual)
    }

    @Test fun cancellationPropagatesWithoutTryingAnotherOperation() = runBlocking {
        val expected = CancellationException()
        val result = runCatching { runConnectionCheck(ConnectionTestMode.CATALOG, { throw expected },
            { error("unexpected chat") }) }.exceptionOrNull()
        assertSame(expected, result)
    }

    @Test fun useAutomaticReallyChangesOnlyTheActiveAssistantAndTestSelection() {
        val ultra = Model(modelId = "nvidia/nemotron-3-ultra-550b-a55b")
        val other = Model(modelId = "google/gemma-3-12b-it")
        val p = ProviderSetting.OpenAI(baseUrl = "https://integrate.api.nvidia.com/v1", apiKey = "fixture",
            models = listOf(Model(modelId = "fastino/gliner2-pii"), ultra, other))
        val active = Assistant(chatModelId = ultra.id)
        val unrelated = Assistant(chatModelId = other.id)
        val initial = Settings(providers = listOf(p), assistants = listOf(active, unrelated), assistantId = active.id)
        assertEquals(ultra.id, p.connectionTestSelection(null)?.id)
        assertEquals(other.id, p.connectionTestSelection(other.id)?.id)
        val changed = initial.activateNvidiaAuto(p.id, active.id)
        val saved = changed.providers.single() as ProviderSetting.OpenAI
        val selection = saved.models.single { it.isNvidiaAuto() }
        assertEquals(selection.id, changed.assistants.first().chatModelId)
        assertEquals(unrelated, changed.assistants.last())
        assertEquals(initial.chatModelId, changed.chatModelId)
        assertEquals("fixture", saved.apiKey)
        assertEquals(selection.id, saved.connectionTestSelection(changed.assistants.first().chatModelId)?.id)
        assertTrue(saved.models.contains(ultra))
        assertEquals(changed, changed.activateNvidiaAuto(p.id, active.id))
    }
}
