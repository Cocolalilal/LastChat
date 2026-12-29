package me.rerere.ai.provider

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import me.rerere.ai.ui.MessageChunk
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import kotlin.time.Clock
import kotlin.uuid.Uuid

const val NVIDIA_AUTO_MODEL_ID = "lastchat/nvidia-auto"

fun ProviderSetting.isNvidiaNim(): Boolean =
    this is ProviderSetting.OpenAI && nvidiaHostedBaseUrl() != null

fun Model.isNvidiaAuto(): Boolean = modelId == NVIDIA_AUTO_MODEL_ID

fun nvidiaAutoModel() = Model(
    modelId = NVIDIA_AUTO_MODEL_ID,
    displayName = "Automatic · NVIDIA",
    inputModalities = listOf(Modality.TEXT, Modality.IMAGE, Modality.AUDIO),
    abilities = listOf(ModelAbility.TOOL, ModelAbility.REASONING),
    customIconUri = "icons/nvidia.svg",
)

fun String.supportsNvidiaVideo(): Boolean = lowercase() in setOf(
    "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning",
    "moonshotai/kimi-k2.6",
)

fun Model.supportsNvidiaVideo(): Boolean = modelId.supportsNvidiaVideo()

fun String.supportsNvidiaOmniAudio(): Boolean =
    equals("nvidia/nemotron-3-nano-omni-30b-a3b-reasoning", ignoreCase = true)

fun Model.isNvidiaTextCandidate(): Boolean =
    modelId.isNotBlank() && !isNvidiaAuto() && type == ModelType.CHAT && Modality.TEXT in outputModalities &&
        providerOverwrite == null

enum class NvidiaHealth { WORKING, UNAVAILABLE, RATE_LIMITED, AUTH_ERROR, TIMEOUT, INCONCLUSIVE }

data class NvidiaHealthResult(
    val status: NvidiaHealth,
    val checkedAt: Long = Clock.System.now().toEpochMilliseconds(),
)

object NvidiaModelHealth {
    private val mutable = MutableStateFlow<Map<Pair<Uuid, String>, NvidiaHealthResult>>(emptyMap())
    val results = mutable.asStateFlow()

    fun update(providerId: Uuid, modelId: String, status: NvidiaHealth) {
        mutable.update { it + ((providerId to modelId) to NvidiaHealthResult(status)) }
    }

    fun status(providerId: Uuid, modelId: String): NvidiaHealth? {
        val result = mutable.value[providerId to modelId] ?: return null
        return result.status.takeIf { Clock.System.now().toEpochMilliseconds() - result.checkedAt < 5 * 60_000 }
    }
}

fun nvidiaHealthFor(error: Throwable): NvidiaHealth {
    val message = error.message.orEmpty()
    val code = (error as? me.rerere.ai.util.KeyRequestException)?.statusCode
        ?: Regex("HTTP (\\d{3})").find(message)?.groupValues?.get(1)?.toIntOrNull()
    if (error is NvidiaStreamTimeout) return NvidiaHealth.TIMEOUT
    return when (code) {
        401, 403 -> NvidiaHealth.AUTH_ERROR
        429, 402 -> NvidiaHealth.RATE_LIMITED
        404, 410 -> NvidiaHealth.UNAVAILABLE
        408 -> NvidiaHealth.TIMEOUT
        else -> NvidiaHealth.INCONCLUSIVE
    }
}

/** Only choose models capable of the actual attachments and output; never forward the virtual ID. */
fun nvidiaCandidates(
    provider: ProviderSetting.OpenAI,
    messages: List<UIMessage>,
    params: TextGenerationParams,
    discovered: List<Model> = provider.nvidiaAutoCandidates,
): List<Model> {
    val parts = messages.flatMap { it.parts }
    val imageCount = parts.count { it is UIMessagePart.Image }
    val hasVideo = parts.any { it is UIMessagePart.Video || it is UIMessagePart.Document && it.mime.startsWith("video/") }
    val audio = parts.any { it is UIMessagePart.Audio }
    // Hosted NIM's media inputs do not establish an implemented image-generation output route.
    if (Modality.IMAGE in params.model.outputModalities) return emptyList()
    val prompt = messages.lastOrNull { it.role == me.rerere.ai.core.MessageRole.USER }
        ?.parts?.filterIsInstance<UIMessagePart.Text>()?.joinToString(" ") { it.text }.orEmpty().lowercase()
    val phoneAgent = params.tools.any { it.name == "phone_use" }
    val requiresTools = phoneAgent || parts.any { it is UIMessagePart.ToolCall || it is UIMessagePart.ToolResult } ||
        (params.tools.isNotEmpty() && listOf("search", "google", "latest", "today", "current", "news", "weather",
            "aaj", "sarch", "खोज", "आज", "समाचार").any { it in prompt })
    val coding = listOf("code", "programming", "kotlin", "python", "javascript", "debug").any { it in prompt }
    fun score(model: Model): Int = buildList {
        val id = model.modelId.lowercase()
        val status = NvidiaModelHealth.status(provider.id, model.modelId)
        add(when (status) {
            NvidiaHealth.WORKING -> 40
            null, NvidiaHealth.INCONCLUSIVE -> 0
            NvidiaHealth.TIMEOUT -> -15
            else -> -100
        })
        if ("nemotron" in id) add(35)
        if (phoneAgent && (Modality.IMAGE in model.inputModalities || model.supportsNvidiaVideo())) add(50)
        if ("super" in id || "ultra" in id) add(12)
        if (coding && "coder" in id) add(45)
        if (ModelAbility.REASONING in model.abilities) add(8)
        if (params.tools.isNotEmpty() && ModelAbility.TOOL in model.abilities) add(12)
    }.sum()

    return (provider.models + discovered).distinctBy { it.modelId }
        .filter { model ->
            model.isNvidiaTextCandidate() &&
                (!hasVideo || model.supportsNvidiaVideo()) &&
                (imageCount == 0 || (Modality.IMAGE in model.inputModalities || model.supportsNvidiaVideo()) &&
                    (model.maxImagesInContext == null || imageCount <= model.maxImagesInContext)) &&
                (!audio || Modality.AUDIO in model.inputModalities || model.modelId.supportsNvidiaOmniAudio()) &&
                (!requiresTools || ModelAbility.TOOL in model.abilities)
        }
        .sortedByDescending(::score)
}

fun MessageChunk.hasNvidiaContent(): Boolean = choices.any { choice ->
    (choice.message?.parts.orEmpty() + choice.delta?.parts.orEmpty()).any {
        when (it) {
            is UIMessagePart.Text -> it.text.isNotBlank()
            is UIMessagePart.Reasoning -> false
            is UIMessagePart.Thinking -> false
            is UIMessagePart.Image, is UIMessagePart.ToolCall -> true
            else -> false
        }
    }
}

/**
 * Race independent inference calls in pairs, cancel the loser, and try the next pair
 * only if both fail. Never combine two models' tool calls or partial responses.
 */
internal suspend fun <T : Any> raceNvidiaModels(
    candidates: List<Model>,
    parallelism: Int = 2,
    onFailure: (Model, NvidiaHealth) -> Unit = { _, _ -> },
    onSuccess: (Model) -> Unit = {},
    trace: (Model) -> NvidiaAttemptHandle? = { null },
    request: suspend (Model) -> T,
): T {
    require(candidates.isNotEmpty()) { "NVIDIA Automatic: no compatible model. Refresh models or check attachment capabilities." }
    for (batch in candidates.take(4).chunked(parallelism.coerceIn(1, 2))) {
        val result = coroutineScope {
            val channel = Channel<Result<Pair<T, NvidiaAttemptHandle?>?>>(batch.size)
            val jobs = batch.map { model ->
                launch {
                    val attempt = trace(model)
                    val value = try {
                        withTimeoutOrNull(75_000L) { request(model) }.also {
                            if (it == null) {
                                attempt?.finish(NvidiaAttemptOutcome.FAILED, NvidiaAttemptError.TIMEOUT)
                                onFailure(model, NvidiaHealth.TIMEOUT)
                            } else {
                                attempt?.observe(it)
                                attempt?.finish(NvidiaAttemptOutcome.SUCCEEDED)
                                onSuccess(model)
                            }
                        }
                    } catch (e: CancellationException) {
                        attempt?.finish(NvidiaAttemptOutcome.CANCELLED)
                        channel.trySend(Result.failure(e))
                        throw e
                    } catch (e: Exception) {
                        attempt?.finish(NvidiaAttemptOutcome.FAILED, nvidiaAttemptError(e))
                        val status = nvidiaHealthFor(e)
                        onFailure(model, status)
                        if (status == NvidiaHealth.RATE_LIMITED || status == NvidiaHealth.AUTH_ERROR) {
                            channel.trySend(Result.failure(e))
                            return@launch
                        }
                        null
                    }
                    channel.send(Result.success(value?.let { it to attempt }))
                }
            }
            try {
                repeat(batch.size) {
                    channel.receive().getOrThrow()?.let { (response, attempt) ->
                        attempt?.selected()
                        return@coroutineScope response
                    }
                }
                null
            } finally {
                jobs.forEach { it.cancel() }
                channel.cancel()
            }
        }
        if (result != null) return result
    }
    error("NVIDIA Automatic: No response from the attempted compatible models. Run Test all text models in provider settings.")
}
