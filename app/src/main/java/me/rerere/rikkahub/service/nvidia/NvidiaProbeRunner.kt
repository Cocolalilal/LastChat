package me.rerere.rikkahub.service.nvidia

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicBoolean

internal enum class ProbeStatus {
    WAITING, TESTING, RETRYING, WORKING, REASONING_ONLY, EMPTY_RESPONSE, TIMEOUT,
    REQUEST_REJECTED, UNAVAILABLE, TEMPORARY_ERROR, UNKNOWN_ERROR, AUTH_ERROR, RATE_LIMITED, STOPPED;

    val isAccountStop get() = this == AUTH_ERROR || this == RATE_LIMITED
    val isTransient get() = this == TIMEOUT || this == TEMPORARY_ERROR
    val isPending get() = this == WAITING || this == TESTING || this == RETRYING
}

internal data class ProbeRow<M>(
    val model: M,
    val status: ProbeStatus = ProbeStatus.WAITING,
    val checkedAt: Long? = null,
    val attempts: Int = 0,
    val latencyMs: Long? = null,
)

internal data class ProbeScan<M>(
    val runId: Long = 0,
    val rows: List<ProbeRow<M>> = emptyList(),
    val running: Boolean = false,
    val discovering: Boolean = false,
    val discoveryFailed: Boolean = false,
    val discoveryStatus: ProbeStatus? = null,
    val stopReason: ProbeStatus? = null,
    val cancelled: Boolean = false,
) {
    val completed get() = rows.count { !it.status.isPending && it.status != ProbeStatus.STOPPED }
}

private class AccountProbeStop(val status: ProbeStatus) : RuntimeException()
private const val WORKERS = 2

/**
 * A single app-owned scan (not a composable Job), with two workers across all accounts.
 * No queued task retries account entitlement errors; the explicit user can retest later.
 */
internal class NvidiaProbeRunner<M>(
    private val scope: CoroutineScope,
    private val key: (M) -> String,
    private val timeoutMs: (M, Int) -> Long,
    private val classify: (Throwable) -> ProbeStatus,
    private val now: () -> Long = System::currentTimeMillis,
    private val retryDelayMs: Long = 1_500L,
    private val discoveryTimeoutMs: Long = 45_000L,
    private val authoritativeDiscovery: Boolean = false,
) {
    private val lock = Any()
    private var current: Pair<String, Job>? = null
    private var nextRun = 0L
    private val mutable = MutableStateFlow<Map<String, ProbeScan<M>>>(emptyMap())
    val scans = mutable.asStateFlow()

    private fun update(id: String, runId: Long, transform: (ProbeScan<M>) -> ProbeScan<M>) {
        mutable.update { states ->
            val scan = states[id]
            if (scan == null || scan.runId != runId) states else states + (id to transform(scan))
        }
    }

    private fun row(id: String, runId: Long, index: Int, transform: (ProbeRow<M>) -> ProbeRow<M>) = update(id, runId) { scan ->
        scan.copy(rows = scan.rows.mapIndexed { i, row -> if (index == i) transform(row) else row })
    }

    fun start(
        id: String, saved: List<M>, discover: suspend () -> List<M>,
        test: suspend (M, Long) -> ProbeStatus,
        onResult: (M, ProbeStatus) -> Unit = { _, _ -> },
    ): Boolean = synchronized(lock) {
        if (current != null) return@synchronized false
        val runId = ++nextRun
        mutable.update { states ->
            states + (id to ProbeScan(runId = runId, rows = saved.distinctBy(key).map { ProbeRow(it) }, running = true, discovering = true))
        }
        val job = scope.launch(start = CoroutineStart.LAZY) {
            var stop: ProbeStatus? = null
            var cancelled = false
            try {
                val discovered = try {
                    withTimeoutOrNull(discoveryTimeoutMs) { discover() } ?: run {
                        update(id, runId) { it.copy(discoveryFailed = true, discoveryStatus = ProbeStatus.TIMEOUT) }; emptyList()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val state = classify(e)
                    update(id, runId) { it.copy(discoveryFailed = true, discoveryStatus = state) }
                    if (state.isAccountStop) throw AccountProbeStop(state)
                    emptyList()
                }
                currentCoroutineContext().ensureActive()
                val list = if (authoritativeDiscovery && scans.value[id]?.discoveryFailed != true) discovered
                    else saved + discovered
                val all = list.distinctBy(key).sortedBy(key)
                update(id, runId) { it.copy(rows = all.map { model -> ProbeRow(model) }, discovering = false) }
                val next = AtomicInteger(0)
                val accountBlocked = AtomicBoolean(false)
                coroutineScope {
                    repeat(minOf(WORKERS, all.size)) {
                        launch {
                            while (!accountBlocked.get()) {
                                val index = next.getAndIncrement()
                                val model = all.getOrNull(index) ?: break
                                var attempt = 1
                                var result: ProbeStatus
                                var elapsed: Long
                                while (true) {
                                    row(id, runId, index) { it.copy(status = if (attempt == 1) ProbeStatus.TESTING else ProbeStatus.RETRYING,
                                        attempts = attempt) }
                                    val started = now()
                                    val deadline = timeoutMs(model, attempt)
                                    result = try {
                                        withTimeoutOrNull(deadline) { test(model, deadline) } ?: ProbeStatus.TIMEOUT
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) { classify(e) }
                                    currentCoroutineContext().ensureActive()
                                    elapsed = (now() - started).coerceAtLeast(0)
                                    if (result.isAccountStop) accountBlocked.set(true)
                                    if (attempt == 1 && result.isTransient) {
                                        attempt++
                                        row(id, runId, index) { it.copy(status = ProbeStatus.RETRYING) }
                                        delay(retryDelayMs)
                                        if (accountBlocked.get()) return@launch
                                        continue
                                    }
                                    break
                                }
                                row(id, runId, index) { it.copy(status = result, checkedAt = now(), attempts = attempt, latencyMs = elapsed) }
                                currentCoroutineContext().ensureActive()
                                onResult(model, result)
                                if (result.isAccountStop) throw AccountProbeStop(result)
                            }
                        }
                    }
                }
            } catch (e: AccountProbeStop) {
                stop = e.status
            } catch (e: CancellationException) {
                cancelled = true
                throw e
            } finally {
                synchronized(lock) {
                    update(id, runId) { scan -> scan.copy(
                        running = false, discovering = false, stopReason = stop,
                        cancelled = cancelled, rows = scan.rows.map {
                            if (it.status.isPending) it.copy(status = ProbeStatus.STOPPED) else it
                        }) }
                    current = null
                }
            }
        }
        current = id to job
        job.start()
        // A canceled parent can prevent the job body from running at all.
        job.invokeOnCompletion {
            synchronized(lock) {
                if (current?.second == job) {
                    current = null
                    update(id, runId) { scan -> if (!scan.running) scan else scan.copy(running = false, discovering = false, cancelled = true,
                        rows = scan.rows.map { row -> if (row.status.isPending) row.copy(status = ProbeStatus.STOPPED) else row }) }
                }
            }
        }
        true
    }

    /** A connection change is different from a manual Stop: old results must
     * disappear and a late non-cooperative test must not recreate the rows. */
    fun discard(id: String) = synchronized(lock) {
        mutable.update { it - id }
        current?.takeIf { it.first == id }?.second?.cancel()
        Unit
    }

    fun cancel(id: String, runId: Long? = null) = synchronized(lock) {
        if (runId == null || mutable.value[id]?.runId == runId) {
            current?.takeIf { it.first == id }?.second?.cancel()
        } else Unit
    }
}
