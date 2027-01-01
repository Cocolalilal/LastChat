package me.rerere.rikkahub.data.browser

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

/**
 * Coordinates in-flight `env_request` tool calls with the masked on-device input modal.
 * The raw secret value is written directly from the UI modal into [BrowserSecretsStore]
 * and never passes through this gate, tool return payloads, transcripts, or logs.
 */
object EnvSecretRequestGate {
    const val DEFAULT_TIMEOUT_MS = 120_000L

    data class PendingRequest(
        val id: String = UUID.randomUUID().toString(),
        val key: String,
        val label: String? = null,
        val hint: String? = null,
        val domain: String? = null,
        val note: String? = null,
        val alreadyExists: Boolean = false,
    )

    sealed interface Outcome {
        data class Saved(val key: String) : Outcome
        data object Cancelled : Outcome
        data object Timeout : Outcome
    }

    private val _pending = MutableStateFlow<PendingRequest?>(null)
    val pending: StateFlow<PendingRequest?> = _pending.asStateFlow()

    private val mutex = Mutex()
    private val waiters = HashMap<String, CompletableDeferred<Outcome>>()

    suspend fun requestSecret(
        key: String,
        label: String? = null,
        hint: String? = null,
        domain: String? = null,
        note: String? = null,
        alreadyExists: Boolean = false,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS,
    ): Outcome {
        val req = PendingRequest(
            key = key,
            label = label?.trim()?.takeIf { it.isNotEmpty() },
            hint = hint?.trim()?.takeIf { it.isNotEmpty() },
            domain = domain?.trim()?.takeIf { it.isNotEmpty() },
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            alreadyExists = alreadyExists,
        )
        val deferred = CompletableDeferred<Outcome>()
        mutex.withLock {
            waiters[req.id] = deferred
            if (_pending.value == null) {
                _pending.value = req
            }
        }
        return try {
            withTimeoutOrNull(timeoutMs) { deferred.await() } ?: Outcome.Timeout
        } finally {
            mutex.withLock {
                waiters.remove(req.id)
                if (_pending.value?.id == req.id) {
                    _pending.value = null
                }
            }
        }
    }

    fun completeSaved(id: String, key: String) {
        val d = waiters[id]
        if (_pending.value?.id == id) {
            _pending.value = null
        }
        d?.complete(Outcome.Saved(key))
    }

    fun cancel(id: String) {
        val d = waiters[id]
        if (_pending.value?.id == id) {
            _pending.value = null
        }
        d?.complete(Outcome.Cancelled)
    }
}
