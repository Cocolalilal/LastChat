package me.rerere.ai.provider

import kotlinx.coroutines.CancellationException

/** Auto's brief in-memory catalogue cache. Only an actual successful /models response
 * may populate it; connection revisions contain no credentials. A failed/late refresh
 * cannot resurrect an invalidated snapshot. Multi-account pools deliberately use GET. */
internal class NvidiaCatalogCache(
    private val nowMs: () -> Long = { System.nanoTime() / 1_000_000 },
    private val ttlMs: Long = 60_000L,
) {
    private data class Entry(val checkedAt: Long, val models: List<Model>)
    private val entries = linkedMapOf<NvidiaModelHealth.Revision, Entry>()
    private val pending = linkedMapOf<NvidiaModelHealth.Revision, Long>()
    private var generation = 0L

    private fun prune() {
        val now = nowMs()
        entries.entries.removeAll { (revision, entry) ->
            !NvidiaModelHealth.isCurrent(revision) || now - entry.checkedAt !in 0L until ttlMs
        }
        pending.keys.removeAll { !NvidiaModelHealth.isCurrent(it) }
    }

    @Synchronized fun get(revision: NvidiaModelHealth.Revision?): List<Model>? {
        prune()
        return revision?.let { entries[it]?.models }
    }

    /** Invalidate on explicit refresh or a known deployment/account failure. */
    @Synchronized fun invalidate(revision: NvidiaModelHealth.Revision?) {
        if (revision != null) {
            entries.remove(revision)
            pending.remove(revision)
        }
    }

    /** Newest refresh wins; a racing failure or refresh cannot bless an older response. */
    @Synchronized fun beginRefresh(revision: NvidiaModelHealth.Revision?): Long? {
        prune()
        if (revision == null || !NvidiaModelHealth.isCurrent(revision)) return null
        entries.remove(revision)
        pending.remove(revision)
        while (pending.size >= 16) pending.remove(pending.keys.first())
        return (++generation).also { pending[revision] = it }
    }

    @Synchronized fun remember(revision: NvidiaModelHealth.Revision?, refresh: Long?, models: List<Model>) {
        prune()
        if (revision == null || refresh == null || pending[revision] != refresh ||
            !NvidiaModelHealth.isCurrent(revision)) return
        pending.remove(revision)
        if (models.none { it.isNvidiaTextCandidate() }) return
        while (entries.size >= 16) entries.remove(entries.keys.first())
        entries[revision] = Entry(nowMs(), models.toList())
    }
}

/** The catalog is tied to the one actual account; multiple pooled or legacy keys can
 * address different entitlements even with one provider UUID and routing revision. */
internal fun ProviderSetting.OpenAI.canReuseNvidiaCatalog(): Boolean {
    val pool = buildEffectiveApiKeyPool()
    return if (pool.isNotEmpty()) pool.size == 1
    else runCatching { nvidiaLegacyKeys(apiKey).size == 1 }.getOrDefault(false)
}

internal fun requireCurrentNvidiaConnection(revision: NvidiaModelHealth.Revision?, provider: ProviderSetting.OpenAI) {
    if (!NvidiaModelHealth.isCurrent(revision) || NvidiaModelHealth.capture(provider) !== revision)
        throw CancellationException("NVIDIA connection changed. Retry with the current settings.")
}

internal fun NvidiaHealth.invalidatesNvidiaCatalog(): Boolean =
    this == NvidiaHealth.UNAVAILABLE || this == NvidiaHealth.AUTH_ERROR || this == NvidiaHealth.RATE_LIMITED
