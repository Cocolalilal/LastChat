package me.rerere.ai.provider

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Clock
import kotlin.uuid.Uuid

enum class NvidiaHealth { WORKING, UNAVAILABLE, RATE_LIMITED, AUTH_ERROR, TIMEOUT, INCONCLUSIVE }

data class NvidiaHealthResult(
    val status: NvidiaHealth,
    val checkedAt: Long = Clock.System.now().toEpochMilliseconds(),
)

/**
 * In-memory routing evidence belongs to the exact connection, not a provider UUID alone.
 * A ticket is obtained before network work starts and cannot be refreshed by a late callback.
 */
object NvidiaModelHealth {
    class Revision internal constructor(internal val providerId: Uuid) :
        kotlin.coroutines.AbstractCoroutineContextElement(Key) {
        companion object Key : kotlin.coroutines.CoroutineContext.Key<Revision>
    }
    private data class Connection(val fingerprint: String?, val revision: Revision)
    private val lock = Any()
    private val connections = mutableMapOf<Uuid, Connection>()
    private val mutable = MutableStateFlow<Map<Pair<Uuid, String>, NvidiaHealthResult>>(emptyMap())
    val results = mutable.asStateFlow()
    private val changes = MutableStateFlow(0L)
    val connectionChanges = changes.asStateFlow()

    /** Process-only digest, never logged, saved, or put in a UI/notification. */
    private fun fingerprint(provider: ProviderSetting?): String? {
        val p = (provider as? ProviderSetting.OpenAI)?.takeIf { it.isNvidiaNim() } ?: return null
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        fun add(value: String) {
            val bytes = value.toByteArray(Charsets.UTF_8)
            digest.update(java.nio.ByteBuffer.allocate(4).putInt(bytes.size).array())
            digest.update(bytes)
        }
        add(p.baseUrl); add(p.chatCompletionsPath); add(p.enabled.toString())
        when (val proxy = p.proxy) {
            ProviderProxy.None -> add("none")
            is ProviderProxy.Http -> {
                add("http"); add(proxy.address); add(proxy.port.toString())
                add(proxy.username.orEmpty()); add(proxy.password.orEmpty())
            }
        }
        add(p.keyPoolConfig.strategy.name)
        add(p.apiKey)
        // Hydrated entries expose the same inline secrets to the UI as the resolved
        // pool; effective keys retain compatibility with provider copies and imports.
        val keys = p.buildEffectiveApiKeyPool()
        add(keys.size.toString())
        keys.forEach { add(it.id.toString()); add(it.value) }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun capture(provider: ProviderSetting.OpenAI): Revision? = synchronized(lock) {
        val key = fingerprint(provider) ?: return@synchronized null
        val current = connections[provider.id]
        if (current != null) {
            return@synchronized current.revision.takeIf { current.fingerprint == key }
        }
        Revision(provider.id).also { connections[provider.id] = Connection(key, it) }
    }

    /** A health scan passes its original ticket into nested direct calls. In
     * particular A→B→A cannot turn an old queued probe into a new A result. */
    suspend fun captureForRequest(provider: ProviderSetting.OpenAI): Revision? {
        val inherited = kotlinx.coroutines.currentCoroutineContext()[Revision]
        return if (inherited?.providerId == provider.id) inherited else capture(provider)
    }

    /** Only the actual settings/draft edit may advance the connection. A→B→A
     * gets a new revision, even when the same key is used again. Non-NVIDIA
     * changes are ignored and unrelated NVIDIA providers keep their evidence. */
    fun connectionChanged(before: ProviderSetting?, after: ProviderSetting?) {
        val id = after?.id ?: before?.id ?: return
        val old = fingerprint(before)
        val next = fingerprint(after)
        if (old == next) return
        synchronized(lock) {
            val current = connections[id]
            if (current != null && current.fingerprint == next) return@synchronized
            connections[id] = Connection(next, Revision(id))
            mutable.update { entries -> entries.filterKeys { it.first != id } }
            changes.value++
        }
    }

    /** Only connection changes revoke account-specific saved permissions. */
    fun sameConnection(before: ProviderSetting?, after: ProviderSetting?): Boolean =
        before?.id == after?.id && fingerprint(before) == fingerprint(after)

    /** No raw fingerprint leaves this registry. */
    fun matches(revision: Revision?, provider: ProviderSetting.OpenAI?): Boolean =
        revision != null && provider != null && isCurrent(revision) && capture(provider) === revision

    fun isCurrent(revision: Revision?): Boolean = synchronized(lock) {
        revision != null && connections[revision.providerId]?.revision === revision
    }

    fun update(revision: Revision?, modelId: String, status: NvidiaHealth): Boolean = synchronized(lock) {
        if (revision == null || connections[revision.providerId]?.revision !== revision)
            return@synchronized false
        mutable.update { it + ((revision.providerId to modelId) to NvidiaHealthResult(status)) }
        true
    }

    fun status(providerId: Uuid, modelId: String): NvidiaHealth? {
        val result = mutable.value[providerId to modelId] ?: return null
        return result.status.takeIf { Clock.System.now().toEpochMilliseconds() - result.checkedAt < 5 * 60_000 }
    }

    /** A stale caller must not use the replacement connection's routing evidence. */
    fun status(revision: Revision?, modelId: String): NvidiaHealth? = synchronized(lock) {
        if (revision == null || !isCurrent(revision)) null else status(revision.providerId, modelId)
    }
}
