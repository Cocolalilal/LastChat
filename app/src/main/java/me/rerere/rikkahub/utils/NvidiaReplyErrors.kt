package me.rerere.rikkahub.utils

import android.content.Context
import me.rerere.ai.provider.NvidiaHealth
import me.rerere.ai.provider.nvidiaHealthFor
import me.rerere.ai.util.KeyRequestException
import me.rerere.rikkahub.R

internal enum class NvidiaReplyIssue { TIMEOUT, AUTH, LIMIT, UNAVAILABLE, INTERRUPTED }

/** Known NVIDIA text errors only. Preserve other meaningful application/action errors. */
internal fun Throwable.nvidiaReplyIssue(): NvidiaReplyIssue? {
    val detail = message.orEmpty()
    // A partial response or uncertain action must not be phrased as a safe replay.
    if (detail == "NVIDIA stopped responding mid-reply" ||
        detail.startsWith("The connection was interrupted mid-reply.")) return NvidiaReplyIssue.INTERRUPTED
    return when (nvidiaHealthFor(this)) {
        NvidiaHealth.TIMEOUT -> NvidiaReplyIssue.TIMEOUT
        NvidiaHealth.AUTH_ERROR -> NvidiaReplyIssue.AUTH
        NvidiaHealth.RATE_LIMITED -> NvidiaReplyIssue.LIMIT
        NvidiaHealth.UNAVAILABLE -> NvidiaReplyIssue.UNAVAILABLE
        else -> when {
            detail.startsWith("No compatible NVIDIA model") || detail.startsWith("NVIDIA Automatic: no compatible model") || detail.startsWith("No compatible NVIDIA chat model") || detail.startsWith("NVIDIA model listing could not be confirmed") ||
                detail == "Model returned no usable response" || detail == "No NVIDIA model replied" -> NvidiaReplyIssue.UNAVAILABLE
            detail.startsWith("The connection was interrupted before the model replied.") ||
                this is java.net.SocketTimeoutException || this is java.net.UnknownHostException ||
                this is java.net.ConnectException -> NvidiaReplyIssue.TIMEOUT
            this is KeyRequestException && statusCode in 500..599 -> NvidiaReplyIssue.UNAVAILABLE
            else -> null
        }
    }
}

internal fun Throwable.toNvidiaReplyMessage(context: Context): String? = nvidiaReplyIssue()?.let { issue ->
    context.getString(when (issue) {
        NvidiaReplyIssue.TIMEOUT -> R.string.nvidia_reply_timeout_friendly
        NvidiaReplyIssue.AUTH -> R.string.nvidia_reply_auth_friendly
        NvidiaReplyIssue.LIMIT -> R.string.nvidia_reply_limit_friendly
        NvidiaReplyIssue.UNAVAILABLE -> R.string.nvidia_reply_unavailable_friendly
        NvidiaReplyIssue.INTERRUPTED -> R.string.nvidia_reply_interrupted_friendly
    })
}
