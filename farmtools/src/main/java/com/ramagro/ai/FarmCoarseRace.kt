package com.ramagro.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.CoroutineStart

/** At most two foreground providers under one deadline. Cancellation never leaves a location listener running. */
internal suspend fun <T : Any> raceFarmCoarseProviders(providers: List<String>, timeoutMs: Long = 25_000L,
    read: suspend (String) -> T?): T? = withTimeoutOrNull(timeoutMs.coerceIn(1, 25_000)) {
    coroutineScope {
        val candidates = providers.distinct().take(2)
        val replies = Channel<T?>(candidates.size.coerceAtLeast(1))
        val jobs = mutableListOf<kotlinx.coroutines.Job>()
        try {
            var received = 0
            for (provider in candidates) {
                jobs += launch(start = CoroutineStart.UNDISPATCHED) {
                    val value = try { read(provider) } catch (e: CancellationException) { throw e }
                        catch (_: RuntimeException) { null }
                    replies.trySend(value)
                }
                while (true) {
                    val next = replies.tryReceive()
                    if (!next.isSuccess) break
                    received++
                    next.getOrNull()?.let { return@coroutineScope it }
                }
            }
            repeat(candidates.size - received) { replies.receive()?.let { return@coroutineScope it } }
            null
        } finally { jobs.forEach { it.cancel() }; replies.cancel() }
    }
}
