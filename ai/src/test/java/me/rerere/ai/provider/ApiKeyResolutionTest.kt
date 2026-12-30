package me.rerere.ai.provider

import me.rerere.ai.util.KeyRoulette
import me.rerere.ai.util.PooledKey
import me.rerere.ai.util.SmartKeyRoulette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.uuid.Uuid

class ApiKeyResolutionTest {
    private val roulette: KeyRoulette = SmartKeyRoulette()

    @Test
    fun selectProviderKey_prefersResolvedPoolWithValues() {
        val entryId = Uuid.random()
        val provider = ProviderSetting.OpenAI(
            apiKey = "",
            apiKeyPool = listOf(ApiKeyEntry(id = entryId, name = "Primary", key = "")),
        ).also {
            it.resolvedApiKeyPool = listOf(
                PooledKey(entryId, "Primary", "sk-resolved", 0, it.id, it.name)
            )
        }

        val selected = roulette.selectProviderKey(provider)
        assertEquals("sk-resolved", selected.value)
        assertEquals("Primary", selected.name)
    }

    @Test
    fun selectProviderKey_fallsBackToInlinePoolWhenResolvedLost() {
        // Simulates ProviderSetting.copy() dropping the transient resolvedApiKeyPool
        // while in-memory entry.key still holds the secret (populateSecrets path).
        val entryId = Uuid.random()
        val original = ProviderSetting.OpenAI(
            apiKey = "",
            apiKeyPool = listOf(ApiKeyEntry(id = entryId, name = "Primary", key = "sk-inline")),
        ).also {
            it.resolvedApiKeyPool = listOf(
                PooledKey(entryId, "Primary", "sk-inline", 0, it.id, it.name)
            )
        }
        val copied = original.copy(baseUrl = original.baseUrl) // drops resolvedApiKeyPool
        assertTrue(copied.resolvedApiKeyPool.isEmpty())

        val selected = roulette.selectProviderKey(copied)
        assertEquals("sk-inline", selected.value)
        assertEquals("Primary", selected.name)
    }

    @Test
    fun selectProviderKey_ignoresBlankResolvedEntries() {
        val entryId = Uuid.random()
        val provider = ProviderSetting.OpenAI(
            apiKey = "sk-legacy",
            apiKeyPool = listOf(ApiKeyEntry(id = entryId, name = "Primary", key = "")),
        ).also {
            // Non-empty resolved list but blank values (SecureStore miss) must not
            // block the legacy apiKey fallback.
            it.resolvedApiKeyPool = listOf(
                PooledKey(entryId, "Primary", "", 0, it.id, it.name)
            )
        }

        val selected = roulette.selectProviderKey(provider)
        assertEquals("sk-legacy", selected.value)
        assertEquals("default", selected.name)
    }

    @Test
    fun selectProviderKey_emptyEverythingUsesDefaultEmpty() {
        val provider = ProviderSetting.OpenAI(apiKey = "", apiKeyPool = emptyList())
        val selected = roulette.selectProviderKey(provider)
        assertEquals("", selected.value)
        assertEquals("default", selected.name)
    }

    @Test
    fun withInheritedCredentials_mergesParentSecretsIntoEmptyOverwrite() {
        val entryId = Uuid.random()
        val parent = ProviderSetting.OpenAI(
            name = "OpenRouter",
            apiKey = "",
            apiKeyPool = listOf(ApiKeyEntry(id = entryId, name = "Primary", key = "sk-parent")),
        ).also {
            it.resolvedApiKeyPool = listOf(
                PooledKey(entryId, "Primary", "sk-parent", 0, it.id, it.name)
            )
        }
        val overwrite = parent.copyProvider(id = Uuid.random(), models = emptyList()).let {
            // Simulate persisted overwrite after pool migration: empty credentials
            when (it) {
                is ProviderSetting.OpenAI -> it.copy(apiKey = "", apiKeyPool = emptyList())
                else -> it
            }
        }
        assertTrue(overwrite.buildEffectiveApiKeyPool().isEmpty())
        assertEquals("", overwrite.legacyApiKey())

        val merged = overwrite.withInheritedCredentials(parent)
        val selected = roulette.selectProviderKey(merged)
        assertEquals("sk-parent", selected.value)
    }

    @Test
    fun inheritanceAllowsOnlyVerifiedOriginAndUsesTransportDefaults() {
        val parent = ProviderSetting.OpenAI(baseUrl = "https://Api.Example.Test/v1", apiKey = "dummy-parent")
        for (safe in listOf("https://api.example.test", "https://api.example.test:443/v2", "api.example.test/v1")) {
            val dest = ProviderSetting.OpenAI(baseUrl = safe)
            assertTrue(dest.hasSameCredentialOrigin(parent))
            assertEquals("dummy-parent", dest.withInheritedCredentials(parent).legacyApiKey())
        }
        for (unsafe in listOf("http://api.example.test/v1", "https://api.example.test:8443/v1",
            "https://api.example.test.evil.test/v1", "https://not.example.test/v1",
            "https://userinfo@api.example.test/v1", "ftp://api.example.test/v1",
            "https://api.example.test:0/v1", "https://")) {
            val dest = ProviderSetting.OpenAI(baseUrl = unsafe)
            assertTrue(!dest.hasSameCredentialOrigin(parent))
            assertEquals("", dest.withInheritedCredentials(parent).legacyApiKey())
        }
    }

    @Test
    fun crossOriginDoesNotCopyAnyParentKeySourceAndExplicitDestinationKeyWins() {
        val entry = Uuid.random()
        val parent = ProviderSetting.OpenAI(baseUrl = "https://parent.test/v1",
            apiKey = "dummy-legacy", apiKeyPool = listOf(ApiKeyEntry(id = entry, key = "dummy-inline")))
        parent.resolvedApiKeyPool = listOf(PooledKey(entry, "dummy", "dummy-resolved", 0, parent.id, parent.name))
        val dest = ProviderSetting.OpenAI(baseUrl = "https://destination.test/v1")
        val blocked = dest.withInheritedCredentials(parent)
        assertEquals("", blocked.legacyApiKey())
        assertTrue(blocked.apiKeyPool.isEmpty())
        assertTrue(blocked.resolvedApiKeyPool.isEmpty())
        val explicit = dest.copy(apiKey = "dummy-destination")
        assertEquals("dummy-destination", explicit.withInheritedCredentials(parent).legacyApiKey())
        val destPool = dest.copy().also { it.resolvedApiKeyPool = listOf(
            PooledKey(Uuid.random(), "destination", "dummy-destination-resolved", 0, it.id, it.name)) }
        assertEquals("dummy-destination-resolved",
            roulette.selectProviderKey(destPool.withInheritedCredentials(parent)).value)
    }

    @Test
    fun canonicalNvidiaEndpointKeepsValidInheritanceWithoutAllowingLookalike() {
        val parent = ProviderSetting.OpenAI(baseUrl = "https://integrate.api.nvidia.com/v1", apiKey = "dummy-nim")
        val valid = ProviderSetting.OpenAI(baseUrl = "INTEGRATE.API.NVIDIA.COM/v1/chat/completions")
        assertTrue(valid.isNvidiaNim())
        assertTrue(valid.hasSameCredentialOrigin(parent))
        assertEquals("dummy-nim", valid.withInheritedCredentials(parent).legacyApiKey())
        val wrong = ProviderSetting.OpenAI(baseUrl = "https://integrate.api.nvidia.com.attacker.test/v1")
        assertEquals("", wrong.withInheritedCredentials(parent).legacyApiKey())
        val wrongPort = ProviderSetting.OpenAI(baseUrl = "https://integrate.api.nvidia.com:8443/v1")
        assertEquals("", wrongPort.withInheritedCredentials(parent).legacyApiKey())
        val insecure = ProviderSetting.OpenAI(baseUrl = "http://integrate.api.nvidia.com/v1")
        assertTrue(insecure.isNvidiaNim()) // chat route still upgrades to canonical HTTPS
        assertEquals("", insecure.withInheritedCredentials(parent).legacyApiKey())
    }

    @Test
    fun unknownEffectiveDestinationDoesNotInheritAmbientKeys() {
        val parent = ProviderSetting.Google(apiKey = "dummy-google")
        val vertex = parent.copy(apiKey = "", vertexAI = true)
        assertEquals("", vertex.withInheritedCredentials(parent).legacyApiKey())
        assertTrue(!vertex.hasSameCredentialOrigin(parent))
        val openAi = ProviderSetting.OpenAI(baseUrl = "https://bridge.test/v1", apiKey = "dummy-openai")
        val claude = ProviderSetting.Claude(baseUrl = "https://bridge.test/anthropic")
        assertEquals("", claude.withInheritedCredentials(openAi).legacyApiKey())
        val openCode = ProviderSetting.OpenAI(baseUrl = "https://opencode.ai/zen/v1", apiKey = "dummy-opencode")
        val openCodeOverride = openCode.copy(baseUrl = "https://opencode.ai/inference/openai/v1", apiKey = "")
        assertEquals("", openCodeOverride.withInheritedCredentials(openCode).legacyApiKey())
        assertEquals("dummy-destination", openCodeOverride.copy(apiKey = "dummy-destination")
            .withInheritedCredentials(openCode).legacyApiKey())
    }

    @Test
    fun googleSelectKey_usesInlinePoolAfterCopy() {
        val entryId = Uuid.random()
        val original = ProviderSetting.Google(
            apiKey = "",
            apiKeyPool = listOf(ApiKeyEntry(id = entryId, name = "Primary", key = "AIza-test")),
        ).also {
            it.resolvedApiKeyPool = listOf(
                PooledKey(entryId, "Primary", "AIza-test", 0, it.id, it.name)
            )
        }
        val copied = original.copy(name = original.name)
        assertTrue(copied.resolvedApiKeyPool.isEmpty())
        assertEquals("AIza-test", roulette.selectProviderKey(copied).value)
    }
}
