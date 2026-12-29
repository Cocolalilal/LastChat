package me.rerere.ai.provider

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import java.util.UUID
import me.rerere.ai.ui.MessageChunk
import me.rerere.ai.util.KeyRequestException
import kotlin.uuid.Uuid

/** Only counts actually present in the provider payload. No default zero or tokenizer estimates. */
@Serializable
data class NvidiaReportedUsage(
    val input: Int? = null, val output: Int? = null, val total: Int? = null,
) {
    internal fun withLatest(other: NvidiaReportedUsage) =
        NvidiaReportedUsage(other.input ?: input, other.output ?: output, other.total ?: total)
}

internal fun nvidiaReportedUsage(value: JsonObject?): NvidiaReportedUsage? {
    fun count(key: String): Int? = value?.get(key)?.let {
        (it as? kotlinx.serialization.json.JsonPrimitive)?.intOrNull?.takeIf { n -> n >= 0 }
    }
    return NvidiaReportedUsage(
        count("prompt_tokens") ?: count("input_tokens"),
        count("completion_tokens") ?: count("output_tokens"),
        count("total_tokens"),
    ).takeUnless { it.input == null && it.output == null && it.total == null }
}

@Serializable
enum class NvidiaAttemptOrigin { AUTOMATIC, DIRECT }
@Serializable
enum class NvidiaAttemptOutcome { SUCCEEDED, FAILED, CANCELLED }
@Serializable
enum class NvidiaAttemptError { AUTHORIZATION, RATE_LIMIT, TIMEOUT, NOT_FOUND, UNAVAILABLE }

@Serializable
data class NvidiaAttemptEntry(
    val id: String,
    val providerId: String,
    val modelId: String,
    val startedAt: Long,
    val finishedAt: Long,
    val outcome: NvidiaAttemptOutcome,
    val selected: Boolean,
    val error: NvidiaAttemptError? = null,
    val usage: NvidiaReportedUsage? = null,
    val origin: NvidiaAttemptOrigin = NvidiaAttemptOrigin.AUTOMATIC,
)

private val modelIdPattern = Regex("[A-Za-z0-9][A-Za-z0-9_./:-]{0,159}")
// Never persist URLs, keys, free-form errors, headers, messages, or tool input.
internal fun safeNvidiaHistoryId(value: String): String =
    value.takeIf { modelIdPattern.matches(it) && !it.contains("://") &&
        !it.startsWith("nvapi-", true) && !it.startsWith("sk-", true) }
        ?: "(model ID unavailable)"

internal fun nvidiaAttemptError(error: Throwable): NvidiaAttemptError {
    if (error is NvidiaStreamTimeout || error is java.net.SocketTimeoutException)
        return NvidiaAttemptError.TIMEOUT
    val code = (error as? KeyRequestException)?.statusCode
        ?: Regex("HTTP (\\d{3})").find(error.message.orEmpty())?.groupValues?.get(1)?.toIntOrNull()
    return when (code) {
        401, 403 -> NvidiaAttemptError.AUTHORIZATION
        402, 429 -> NvidiaAttemptError.RATE_LIMIT
        404, 410 -> NvidiaAttemptError.NOT_FOUND
        408, 504 -> NvidiaAttemptError.TIMEOUT
        else -> NvidiaAttemptError.UNAVAILABLE
    }
}

/** Local application installs persistence at startup. Bounded store; recording cannot fail a reply. */
class NvidiaAttemptLedger(private val maxEntries: Int = 150) {
    private val lock = Any()
    private val mutable = MutableStateFlow<List<NvidiaAttemptEntry>>(emptyList())
    val entries = mutable.asStateFlow()
    private var save: ((List<NvidiaAttemptEntry>) -> Unit)? = null
    private val deleted = linkedSetOf<String>()

    fun install(initial: List<NvidiaAttemptEntry>, persist: (List<NvidiaAttemptEntry>) -> Unit) = synchronized(lock) {
        mutable.value = initial.filter { it.modelId == safeNvidiaHistoryId(it.modelId) || it.modelId == "(model ID unavailable)" }
            .take(maxEntries)
        save = persist
    }

    internal fun append(entry: NvidiaAttemptEntry) = synchronized(lock) {
        if (entry.providerId in deleted) return@synchronized
        publish((listOf(entry) + mutable.value.filterNot { it.id == entry.id }).take(maxEntries))
    }

    internal fun markSelected(id: String) = synchronized(lock) {
        if (mutable.value.any { it.id == id }) publish(mutable.value.map { if (it.id == id) it.copy(selected = true) else it })
    }

    fun clear(providerId: Uuid) = synchronized(lock) {
        publish(mutable.value.filterNot { it.providerId == providerId.toString() })
    }

    /** Prevent a cancelled/deleted provider's in-flight request from restoring history. */
    fun removeProvider(providerId: Uuid) = synchronized(lock) {
        deleted.add(providerId.toString())
        while (deleted.size > maxEntries) deleted.remove(deleted.first())
        publish(mutable.value.filterNot { it.providerId == providerId.toString() })
    }

    private fun publish(value: List<NvidiaAttemptEntry>) {
        mutable.value = value
        // No provider request should fail just because local storage is unavailable.
        try { save?.invoke(value) } catch (_: Exception) { }
    }

    internal fun begin(providerId: Uuid, model: String, origin: NvidiaAttemptOrigin = NvidiaAttemptOrigin.AUTOMATIC): NvidiaAttemptHandle =
        NvidiaAttemptHandle(this, providerId.toString(), safeNvidiaHistoryId(model), origin)
}

object NvidiaAttemptHistory {
    val ledger = NvidiaAttemptLedger()
}

/** One handle per actual candidate, not the virtual automatic model. */
internal class NvidiaAttemptHandle(
    private val ledger: NvidiaAttemptLedger, private val provider: String, private val model: String,
    private val origin: NvidiaAttemptOrigin,
) {
    private val id = UUID.randomUUID().toString()
    private val started = System.currentTimeMillis()
    private var usage: NvidiaReportedUsage? = null
    private var selected = false
    private var finished = false

    @Synchronized fun observe(value: Any) {
        val reported = (value as? MessageChunk)?.nvidiaReportedUsage ?: return
        usage = usage?.withLatest(reported) ?: reported
    }

    @Synchronized fun selected() {
        selected = true
        if (finished) ledger.markSelected(id)
    }

    @Synchronized fun finish(outcome: NvidiaAttemptOutcome, error: NvidiaAttemptError? = null) {
        if (finished) return
        finished = true
        ledger.append(NvidiaAttemptEntry(id, provider, model, started, System.currentTimeMillis(),
            outcome, selected, error, usage, origin))
    }
}

/** Explicit model selections and direct provider tests share the same non-preemptive history.
 * Automatic routing calls the underlying API directly, so this wrapper never duplicates it. */
internal fun recordNvidiaDirectStream(
    provider: Uuid, model: String, healthRevision: NvidiaModelHealth.Revision?, request: suspend () -> Flow<MessageChunk>,
): Flow<MessageChunk> = flow {
    val attempt = NvidiaAttemptHistory.ledger.begin(provider, model, NvidiaAttemptOrigin.DIRECT)
    attempt.selected()
    var sawAnswer = false
    try {
        request().collect { chunk ->
            sawAnswer = sawAnswer || chunk.hasNvidiaContent()
            attempt.observe(chunk)
            emit(chunk)
        }
        if (sawAnswer) NvidiaModelHealth.update(healthRevision, model, NvidiaHealth.WORKING)
        attempt.finish(NvidiaAttemptOutcome.SUCCEEDED)
    } catch (cancelled: CancellationException) {
        attempt.finish(NvidiaAttemptOutcome.CANCELLED)
        throw cancelled
    } catch (error: Exception) {
        NvidiaModelHealth.update(healthRevision, model, nvidiaHealthFor(error))
        attempt.finish(NvidiaAttemptOutcome.FAILED, nvidiaAttemptError(error))
        throw error
    }
}

internal suspend fun recordNvidiaDirectResponse(
    provider: Uuid, model: String, healthRevision: NvidiaModelHealth.Revision?, request: suspend () -> MessageChunk,
): MessageChunk {
    val attempt = NvidiaAttemptHistory.ledger.begin(provider, model, NvidiaAttemptOrigin.DIRECT)
    attempt.selected()
    try {
        return request().also {
            attempt.observe(it)
            if (it.hasNvidiaContent()) NvidiaModelHealth.update(healthRevision, model, NvidiaHealth.WORKING)
            attempt.finish(NvidiaAttemptOutcome.SUCCEEDED)
        }
    } catch (cancelled: CancellationException) {
        attempt.finish(NvidiaAttemptOutcome.CANCELLED)
        throw cancelled
    } catch (error: Exception) {
        NvidiaModelHealth.update(healthRevision, model, nvidiaHealthFor(error))
        attempt.finish(NvidiaAttemptOutcome.FAILED, nvidiaAttemptError(error))
        throw error
    }
}
