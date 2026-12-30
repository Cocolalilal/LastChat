package me.rerere.rikkahub.data.ai.media

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.*
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.selectProviderKey
import me.rerere.ai.util.KeyRoulette
import me.rerere.ai.ui.ImageAspectRatio
import me.rerere.common.io.MediaMemoryBudget
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Exact public managed-preview contract: https://build.nvidia.com/nvidia/cosmos3-nano/modelcard */
internal object CosmosMediaClient {
    const val MODEL = "nvidia/cosmos3-nano"
    private const val ENDPOINT = "https://ai.api.nvidia.com/v1/cosmos/nvidia/cosmos3-nano"
    // OkHttp may follow a 503/Retry-After:0 even with retryOnConnectionFailure disabled.
    // A job POST is not idempotent. Refuse a second transmission, including redirects/auth follow-ups.
    internal fun singleSubmissionClient() =
        OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
            .retryOnConnectionFailure(false).addNetworkInterceptor { chain ->
                val submitted = chain.request().tag(java.util.concurrent.atomic.AtomicBoolean::class.java)
                if (submitted == null || !submitted.compareAndSet(false, true)) throw IOException("Duplicate generation blocked")
                chain.proceed(chain.request())
            }
    private val http by lazy {
        singleSubmissionClient().connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS).callTimeout(190, TimeUnit.SECONDS).build()
    }

    internal const val VIDEO_LIMIT = "This generator supports silent 480p previews from 1 to 12 seconds, not longer or higher-resolution video. Try /video 5 seconds followed by your scene. No generation was submitted."
    private val duration = Regex("""(?<![\d.])(\d+(?:[.,]\d+)?)\s*[-‐‑–]?\s*(seconds?|secs?|s|सेकंड|सेकण्ड|सेकेंड|सैकंड|minutes?|mins?|मिनट)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
    private val unsupportedVideo = Regex("""(?i)(?<![\p{L}\d])(?:[248]k|720p|1080p|2160p|60\s*fps)(?![\p{L}\d])""")
    internal fun videoFrames(prompt: String): Int {
        require(!unsupportedVideo.containsMatchIn(prompt)) { VIDEO_LIMIT }
        val durations = duration.findAll(prompt).map {
            val value = it.groupValues[1].replace(',', '.').toDoubleOrNull() ?: Double.POSITIVE_INFINITY
            if (it.groupValues[2].lowercase().startsWith("min") || it.groupValues[2] == "मिनट") value * 60 else value
        }.toList()
        require(durations.all { it in 1.0..12.0 } && durations.distinct().size <= 1) { VIDEO_LIMIT }
        return ((durations.firstOrNull() ?: 2.0) * 24).toInt() + 1
    }

    fun requestBody(type: CreationType, prompt: String, ratio: ImageAspectRatio): JsonObject {
        require(prompt.isNotBlank() && prompt.length <= 20_000) { "Use a description between 1 and 20,000 characters." }
        val aspect = when (ratio) {
            ImageAspectRatio.SQUARE -> "1_1"; ImageAspectRatio.LANDSCAPE -> "16_9"; ImageAspectRatio.PORTRAIT -> "9_16"
        }
        return buildJsonObject {
            put("model_mode", if (type == CreationType.VIDEO) "text2video" else "text2image")
            put("prompt", prompt)
            put("resolution", if (type == CreationType.VIDEO) "480_$aspect" else "720_$aspect")
            if (type == CreationType.VIDEO) {
                put("num_frames", videoFrames(prompt)); put("num_inference_steps", 35); put("fps", 24)
            }
        }
    }

    suspend fun generate(owner: ProviderSetting.OpenAI, type: CreationType, prompt: String, ratio: ImageAspectRatio): String {
        check(isManagedMediaAccount(owner)) { "Enable a hosted NVIDIA provider for this media endpoint." }
        val key = KeyRoulette.default().selectProviderKey(owner).value
        require(key.isNotBlank()) { "No NVIDIA API key is available. Open NVIDIA settings." }
        val request = Request.Builder().url(ENDPOINT)
            .tag(java.util.concurrent.atomic.AtomicBoolean::class.java, java.util.concurrent.atomic.AtomicBoolean())
            .header("Authorization", "Bearer $key").header("Accept", "application/json")
            .post(requestBody(type, prompt, ratio).toString().toRequestBody("application/json".toMediaType())).build()
        return execute(http.newCall(request), type)
    }

    internal suspend fun execute(call: Call, type: CreationType): String = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isActive) continuation.resumeWithException(IllegalStateException(
                    "Could not confirm the NVIDIA result. Check your connection and usage before retrying."))
            }
            override fun onResponse(call: Call, response: Response) {
                try {
                    val data = response.use { result ->
                        if (result.code != 200) error(when (result.code) {
                            202 -> "NVIDIA accepted the job but did not return a completed file. No retry was sent; check provider activity before starting another job."
                            401, 403, 404 -> "NVIDIA media access is unavailable for this key or deployment (HTTP ${result.code}). Check Cosmos preview access in NVIDIA settings."
                            402, 429 -> "NVIDIA media quota or rate limit reached (HTTP ${result.code}). No other provider was charged."
                            422 -> "NVIDIA rejected the request or declined the content (HTTP 422). No media was returned."
                            else -> "NVIDIA media returned HTTP ${result.code}; no other provider was contacted."
                        })
                        val body = result.body
                        val limit = (MediaMemoryBudget.inlineBytes(Runtime.getRuntime().maxMemory()) + 2) / 3 * 4 + 4096
                        check(body.contentType()?.subtype?.contains("json", true) == true) { "NVIDIA did not return a media JSON response." }
                        check(body.contentLength() <= limit && !body.source().request(limit + 1)) { "NVIDIA media exceeds this phone's safe response size." }
                        val json = Json.parseToJsonElement(body.source().readUtf8()).jsonObject
                        val field = if (type == CreationType.VIDEO) "b64_video" else "b64_image"
                        json[field]?.jsonPrimitive?.takeIf { it.isString }?.contentOrNull?.takeIf { it.isNotBlank() }
                            ?: error("NVIDIA returned no ${type.name.lowercase()} data.")
                    }
                    if (continuation.isActive) continuation.resume(data)
                } catch (e: Exception) {
                    if (continuation.isActive) continuation.resumeWithException(
                        if (e is IllegalStateException) e else IllegalStateException("NVIDIA returned an incomplete or unreadable media response."))
                }
            }
        })
    }
}
