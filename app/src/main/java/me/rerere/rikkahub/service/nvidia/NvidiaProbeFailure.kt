package me.rerere.rikkahub.service.nvidia

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import java.io.IOException
import java.net.SocketTimeoutException

internal fun classifyProbeFailure(error: Throwable, explicitCode: Int? = null): ProbeStatus {
    if (error is SocketTimeoutException || error is TimeoutCancellationException) return ProbeStatus.TIMEOUT
    if (error is CancellationException) throw error
    val code = explicitCode?.takeIf { it in 100..599 }
        ?: Regex("^(?:HTTP |Failed to get models: |Failed to get response: )(\\d{3})(?:\\b|$)")
            .find(error.message.orEmpty())?.groupValues?.get(1)?.toIntOrNull()
    return when (code ?: -1) {
        401, 403 -> ProbeStatus.AUTH_ERROR
        402, 429 -> ProbeStatus.RATE_LIMITED
        404, 410 -> ProbeStatus.UNAVAILABLE
        408 -> ProbeStatus.TIMEOUT
        in 500..599 -> ProbeStatus.TEMPORARY_ERROR
        in 400..499 -> ProbeStatus.REQUEST_REJECTED
        else -> if (error is IOException) ProbeStatus.TEMPORARY_ERROR else ProbeStatus.UNKNOWN_ERROR
    }
}
