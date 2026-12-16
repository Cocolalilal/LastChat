package me.rerere.lastchat.ios

internal expect fun logStartupFailure(failure: Throwable)

/** Writes `screenshot-ready` under Application Support/LastChat and logs LASTCHAT_SCREEN_READY. */
internal expect fun markScreenshotReady(screen: String)
