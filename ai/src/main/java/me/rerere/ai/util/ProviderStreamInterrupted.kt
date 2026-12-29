package me.rerere.ai.util

import java.io.IOException

/** Not an HTTP rejection. The connection stopped carrying response events, possibly
 * after an HTTP 2xx handshake. Do not retain a server body/cause or request headers. */
internal class ProviderStreamInterrupted(val hasUsableOutput: Boolean) : IOException(
    if (hasUsableOutput)
        "The connection was interrupted mid-reply. Received output was kept. Before retrying, check whether any actions already ran."
    else "The connection was interrupted before the model replied. Check your internet connection and try again.",
)
