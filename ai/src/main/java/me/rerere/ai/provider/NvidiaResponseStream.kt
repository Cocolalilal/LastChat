package me.rerere.ai.provider

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withTimeoutOrNull

internal class NvidiaStreamTimeout(message: String) : IllegalStateException(message)

/** A provider reply becomes visible immediately. Never replay through another model after output is visible. */
internal fun <M, T : Any> nvidiaResponseStream(
    candidates: List<M>,
    usable: (T) -> Boolean,
    isTerminal: (Throwable) -> Boolean,
    onFailure: (M, Throwable) -> Unit,
    onSuccess: (M) -> Unit,
    firstResponseMs: Long = 45_000L,
    idleMs: Long = 90_000L,
    trace: (M) -> NvidiaAttemptHandle? = { null },
    request: suspend (M) -> Flow<T>,
): Flow<T> = flow {
    require(candidates.isNotEmpty()) { "No compatible NVIDIA model for this request" }
    var last: Exception? = null
    for (candidate in candidates.take(4)) {
        val attempt = trace(candidate)
        var committed = false
        try {
            supervisorScope {
                // Convert upstream errors to ordered channel values: a last token must arrive
                // before a transport failure, never be lost by channel cancellation.
                val input = request(candidate).map { Result.success(it) }.catch { error ->
                    if (error is CancellationException) throw error
                    emit(Result.failure(error))
                }.buffer(1).produceIn(this)
                try {
                    val preamble = ArrayDeque<T>(8)
                    val first = withTimeoutOrNull(firstResponseMs) {
                        var found: T? = null
                        while (found == null) {
                            val next = input.receiveCatching()
                            next.exceptionOrNull()?.let { throw it }
                            val value = next.getOrNull()?.getOrThrow() ?: error("Model returned no usable response")
                            attempt?.observe(value)
                            if (usable(value)) found = value
                            else if (preamble.size < 8) preamble.addLast(value)
                        }
                        found
                    } ?: throw NvidiaStreamTimeout("NVIDIA did not start a reply in time")
                    committed = true
                    attempt?.selected()
                    for (part in preamble) emit(part)
                    emit(first)
                    while (true) {
                        val next = withTimeoutOrNull(idleMs) { input.receiveCatching() }
                            ?: throw NvidiaStreamTimeout("NVIDIA stopped responding mid-reply")
                        next.exceptionOrNull()?.let { throw it }
                        val value = next.getOrNull()?.getOrThrow() ?: break
                        attempt?.observe(value)
                        emit(value)
                    }
                } finally { input.cancel() }
            }
            onSuccess(candidate)
            attempt?.finish(NvidiaAttemptOutcome.SUCCEEDED)
            return@flow
        } catch (e: CancellationException) {
            attempt?.finish(NvidiaAttemptOutcome.CANCELLED)
            throw e
        } catch (e: Exception) {
            attempt?.finish(NvidiaAttemptOutcome.FAILED, nvidiaAttemptError(e))
            onFailure(candidate, e)
            if (committed || isTerminal(e)) throw e
            last = e
        }
    }
    throw last ?: IllegalStateException("No NVIDIA model replied")
}
