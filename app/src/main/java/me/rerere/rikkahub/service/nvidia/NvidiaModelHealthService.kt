package me.rerere.rikkahub.service.nvidia

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.provider.NvidiaHealth
import me.rerere.ai.provider.NvidiaModelHealth
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.provider.isNvidiaNim
import me.rerere.ai.provider.isNvidiaTextCandidate
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.util.KeyRequestException
import me.rerere.rikkahub.AppScope
import me.rerere.rikkahub.data.ai.models.ModelMetadataResolver

internal class NvidiaModelHealthService(
    appScope: AppScope,
    private val manager: ProviderManager,
    private val resolver: ModelMetadataResolver,
) {
    private val runner = NvidiaProbeRunner<Model>(
        scope = appScope, authoritativeDiscovery = true, key = { it.modelId }, classify = { error -> classifyProbeFailure(error, (error as? KeyRequestException)?.statusCode) },
        timeoutMs = { model, attempt ->
            val reasoning = ModelAbility.REASONING in model.abilities ||
                model.reasoningConfig != null || model.modelId.contains("reason", ignoreCase = true)
            if (reasoning) { if (attempt == 1) 90_000L else 150_000L }
            else { if (attempt == 1) 45_000L else 75_000L }
        },
    )
    val scans = runner.scans
    val foreground = MutableStateFlow<Pair<String, Long>?>(null)
    private val lock = Any()
    private val scannedRevisions = mutableMapOf<String, NvidiaModelHealth.Revision>()

    init {
        // Covers settings writes outside the provider editor (e.g. backup
        // restoration), without exposing credentials or initializing other tests.
        appScope.launch {
            NvidiaModelHealth.connectionChanges.collect { discardChangedScans() }
        }
    }

    private fun discardChangedScans() = synchronized(lock) {
        val stale = scannedRevisions.filterValues { !NvidiaModelHealth.isCurrent(it) }.keys
        stale.forEach { id ->
            scannedRevisions.remove(id)
            runner.discard(id)
        }
    }

    fun connectionEdited(before: ProviderSetting?, after: ProviderSetting?) {
        NvidiaModelHealth.connectionChanged(before, after)
        discardChangedScans()
    }

    fun cancel(id: String, runId: Long) = runner.cancel(id, runId)
    fun cancel(provider: ProviderSetting.OpenAI) = runner.cancel(provider.id.toString())

    fun start(provider: ProviderSetting.OpenAI): Boolean = synchronized(lock) {
        if (!provider.isNvidiaNim()) return@synchronized false
        // Snapshot the settings; no key or file is persisted by the scan.
        val snapshot = snapshotNvidiaHealthProvider(provider)
        val revision = NvidiaModelHealth.capture(snapshot) ?: return@synchronized false
        fun checkCurrent() {
            if (!NvidiaModelHealth.isCurrent(revision)) throw CancellationException("NVIDIA connection changed")
        }
        val instance = manager.getProviderByType(snapshot)
        val saved = (snapshot.models + snapshot.nvidiaAutoCandidates)
            .filter { it.isNvidiaTextCandidate() }
        val started = runner.start(
            id = snapshot.id.toString(), saved = saved,
            discover = {
                withContext(revision) {
                    checkCurrent()
                    resolver.applyToModels(instance.listModels(snapshot), providerHint = snapshot)
                        .filter { it.isNvidiaTextCandidate() }.also { checkCurrent() }
                }
            },
            test = { model, timeout ->
                checkCurrent()
                var sawReasoning = false
                // A real streamed answer proves text inference. Stop before generating unnecessary tokens.
                // Leave the provider's native reasoning defaults intact instead of sending unsupported fields.
                val result = withTimeoutOrNull((timeout - 500L).coerceAtLeast(1L)) {
                    val reply = withContext(revision) { instance.streamText(
                        snapshot, listOf(UIMessage.user("Reply with the word OK.")),
                        TextGenerationParams(
                            model = model,
                            maxTokens = minOf(model.maxOutputTokens?.coerceAtLeast(1) ?: 1024,
                                if (ModelAbility.REASONING in model.abilities) 1024 else 512),
                            customHeaders = model.customHeaders,
                            // Only reasoning controls relevant to model-specific protocols, not arbitrary overrides.
                            customBody = model.customBodies.filter { it.key in setOf(
                                "reasoning_effort", "thinking", "thinking_budget", "chat_template_kwargs"
                            ) },
                        ),
                    ).firstOrNull { chunk ->
                        val parts = chunk.choices.flatMap { it.delta?.parts.orEmpty() + it.message?.parts.orEmpty() }
                        if (parts.any {
                            (it is UIMessagePart.Reasoning && it.reasoning.isNotBlank()) ||
                                (it is UIMessagePart.Thinking && it.thinking.isNotBlank())
                        }) sawReasoning = true
                        parts.filterIsInstance<UIMessagePart.Text>().any { it.text.isNotBlank() }
                    } }
                    when {
                        reply != null -> ProbeStatus.WORKING
                        sawReasoning -> ProbeStatus.REASONING_ONLY
                        else -> ProbeStatus.EMPTY_RESPONSE
                    }
                }
                result ?: if (sawReasoning) ProbeStatus.REASONING_ONLY else ProbeStatus.TIMEOUT
            },
            onResult = { model, status ->
                val health = when (status) {
                    ProbeStatus.WORKING -> NvidiaHealth.WORKING
                    ProbeStatus.UNAVAILABLE -> NvidiaHealth.UNAVAILABLE
                    ProbeStatus.AUTH_ERROR -> NvidiaHealth.AUTH_ERROR
                    ProbeStatus.RATE_LIMITED -> NvidiaHealth.RATE_LIMITED
                    ProbeStatus.TIMEOUT -> NvidiaHealth.TIMEOUT
                    else -> NvidiaHealth.INCONCLUSIVE
                }
                NvidiaModelHealth.update(revision, model.modelId, health)
            },
        )
        if (started) {
            scannedRevisions[snapshot.id.toString()] = revision
            // A concurrent store update can occur between ticket capture and
            // runner start; discard even if the observer already woke.
            discardChangedScans()
        }
        started && NvidiaModelHealth.isCurrent(revision)
    }
}

/** Provider copy() drops transient secure-store keys; retain them only in memory for the probe. */
internal fun snapshotNvidiaHealthProvider(provider: ProviderSetting.OpenAI): ProviderSetting.OpenAI =
    provider.copy().also { it.resolvedApiKeyPool = provider.resolvedApiKeyPool.toList() }
