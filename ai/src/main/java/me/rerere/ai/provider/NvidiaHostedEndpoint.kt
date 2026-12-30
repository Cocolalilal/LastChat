package me.rerere.ai.provider

import java.net.URI

private const val NVIDIA_HOSTED_BASE_URL = "https://integrate.api.nvidia.com/v1"

/** Managed NVIDIA inference has a documented public base path. Never rewrite another host
 * or a custom port. Repair common pasted full endpoint, missing version and duplicate path
 * settings at request time, without copying away the SecureStore-resolved credentials. */
internal fun ProviderSetting.OpenAI.nvidiaHostedBaseUrl(): String? {
    val raw = baseUrl.trim()
    val absolute = if (raw.contains("://")) raw else "https://$raw"
    val uri = runCatching { URI(absolute) }.getOrNull() ?: return null
    if (!uri.host.equals("integrate.api.nvidia.com", ignoreCase = true) ||
        uri.userInfo != null || uri.port !in setOf(-1, 443) ||
        uri.scheme.lowercase() !in setOf("http", "https")
    ) return null
    return NVIDIA_HOSTED_BASE_URL
}

internal fun ProviderSetting.OpenAI.openAiModelsUrl(): String =
    "${nvidiaHostedBaseUrl() ?: baseUrl}/models"

internal fun ProviderSetting.OpenAI.openAiChatCompletionsUrl(): String =
    nvidiaHostedBaseUrl()?.let { "$it/chat/completions" } ?: "$baseUrl$chatCompletionsPath"

/** Hosted NIM documents Chat Completions, not OpenAI's Responses endpoint. */
internal fun ProviderSetting.OpenAI.openAiUsesResponsesForText(): Boolean =
    useResponseApi && nvidiaHostedBaseUrl() == null

/**
 * A successful hosted listing is authoritative for the exact current model IDs.
 * Preserve known capabilities, preferences and IDs only by exact/case-insensitive match,
 * using the server spelling for the inference payload; stale aliases are not retried.
 */
internal fun ProviderSetting.OpenAI.withCurrentNvidiaModels(
    fresh: List<Model>,
): ProviderSetting.OpenAI {
    val known = (models + nvidiaAutoCandidates)
        .distinctBy { it.modelId.lowercase() }
        .associateBy { it.modelId.lowercase() }
    val current = fresh.filter { it.modelId.isNotBlank() && it.isNvidiaTextCandidate() }
        .mapNotNull { discovered ->
            val saved = known[discovered.modelId.lowercase()]
            if (saved == null) discovered.copy(customHeaders = emptyList(), customBodies = emptyList())
            else if (saved.isNvidiaTextCandidate()) saved.copy(
                modelId = discovered.modelId,
                // The compact NVIDIA listing defaults to TOOL when no flag is available.
                // An explicit no-tools result is authoritative, even for an older saved model.
                abilities = if (ModelAbility.TOOL !in discovered.abilities) saved.abilities - ModelAbility.TOOL
                    else saved.abilities,
                // Current discovery, including exact known VLM metadata, is authoritative. A saved
                // or manually edited capability must not broaden where crop photos are sent.
                inputModalities = discovered.inputModalities,
                // Saved metadata may help selection, but never restore custom request overrides
                // into Automatic hosted inference. The original provider records remain untouched.
                customHeaders = emptyList(),
                customBodies = emptyList(),
            )
            else null
        }.distinctBy { it.modelId }
    return copy(models = current, nvidiaAutoCandidates = current)
}

/** Recovery actions navigate using this local provider ID, never URLs from a remote error. */
class NvidiaDeploymentNotFound(val providerId: kotlin.uuid.Uuid, code: Int, modelId: String) :
    me.rerere.ai.util.KeyRequestException(code,
        "NVIDIA model '${safeNvidiaHistoryId(modelId)}' returned HTTP $code at /v1/chat/completions. " +
            "This deployment is unavailable for this request. Open NVIDIA settings to try Automatic.")
