package me.rerere.ai.provider

import org.junit.Assert.*
import org.junit.Test

class NvidiaCatalogCacheTest {
    private fun provider() = ProviderSetting.OpenAI(
        baseUrl = "https://integrate.api.nvidia.com/v1", apiKey = "synthetic-fixture-only",
    )
    private val models = listOf(Model(modelId = "nvidia/test-nano"))

    @Test fun firstGetRequiredThenSuccessfulSnapshotExpiresAtMonotonicTtl() {
        var t = 100L
        val cache = NvidiaCatalogCache(nowMs = { t }, ttlMs = 60_000)
        val rev = NvidiaModelHealth.capture(provider())
        assertNull(cache.get(rev))
        cache.remember(rev, cache.beginRefresh(rev), models)
        assertEquals(models, cache.get(rev))
        t += 59_999
        assertEquals(models, cache.get(rev))
        t++
        assertNull(cache.get(rev))
    }

    @Test fun invalidationAndNewKeyRejectLateRefreshAndAba() {
        val cache = NvidiaCatalogCache()
        val old = provider()
        val a = NvidiaModelHealth.capture(old)
        val ticket = cache.beginRefresh(a)
        cache.invalidate(a)
        cache.remember(a, ticket, models)
        assertNull(cache.get(a))
        val oldTicket = cache.beginRefresh(a)
        val changed = old.copy(apiKey = "synthetic-replacement")
        NvidiaModelHealth.connectionChanged(old, changed)
        val b = NvidiaModelHealth.capture(changed)
        assertNull(cache.get(b))
        cache.remember(a, oldTicket, models)
        assertNull(cache.get(a))
        NvidiaModelHealth.connectionChanged(changed, old)
        val again = NvidiaModelHealth.capture(old)
        assertNotSame(a, again)
        assertNull(cache.get(again))
        cache.remember(a, oldTicket, models)
        assertNull(cache.get(again))
    }

    @Test fun onlyNewestSuccessfulCompatibleCatalogCanPopulate() {
        val cache = NvidiaCatalogCache()
        val rev = NvidiaModelHealth.capture(provider())
        val old = cache.beginRefresh(rev)
        val newer = cache.beginRefresh(rev)
        cache.remember(rev, old, models)
        assertNull(cache.get(rev))
        cache.remember(rev, newer, listOf(Model(modelId = "test/embed", type = ModelType.EMBEDDING)))
        assertNull(cache.get(rev))
        cache.remember(rev, cache.beginRefresh(rev), models)
        assertEquals(models, cache.get(rev))
    }

    @Test fun providerPoolsWithDifferentAccountsCannotReuseCatalog() {
        val p = provider()
        assertTrue(p.canReuseNvidiaCatalog())
        assertFalse(p.copy(apiKey = "fixture-a,fixture-b").canReuseNvidiaCatalog())
        assertFalse(p.copy(apiKey = "").canReuseNvidiaCatalog())
        assertFalse(p.copy(apiKeyPool = listOf(ApiKeyEntry(key = "fixture-a"), ApiKeyEntry(key = "fixture-b"))).canReuseNvidiaCatalog())
        assertTrue(p.copy(apiKeyPool = listOf(ApiKeyEntry(key = "fixture-a"))).canReuseNvidiaCatalog())
    }
}
