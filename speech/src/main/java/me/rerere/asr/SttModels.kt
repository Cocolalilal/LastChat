package me.rerere.asr

import okhttp3.OkHttpClient

data class SttModel(
    val id: String,
    val name: String,
    val isEmbedding: Boolean,
    val isImage: Boolean,
    val isAudio: Boolean
)

/** Legacy picker query, deliberately does not make network calls. */
suspend fun fetchSttModels(httpClient: OkHttpClient, baseUrl: String, apiKey: String): List<SttModel> =
    emptyList()
