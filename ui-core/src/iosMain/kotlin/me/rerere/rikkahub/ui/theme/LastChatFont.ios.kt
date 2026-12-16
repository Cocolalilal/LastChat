package me.rerere.rikkahub.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import me.rerere.common.platform.ios.iosNsLog

private var loggedFontSkip = false

/**
 * Google Sans Flex is a variable font. Registering it with Skia aborts the
 * process a few seconds after Metal starts, and a Kotlin `catch` does not
 * stop that abort. The platform family keeps the first frame up. Android
 * still loads the same file.
 */
@Composable
actual fun rememberLastChatFontFamily(): FontFamily {
    if (!loggedFontSkip) {
        loggedFontSkip = true
        iosNsLog("LASTCHAT_FONT_SKIP platform family")
    }
    return FontFamily.Default
}
