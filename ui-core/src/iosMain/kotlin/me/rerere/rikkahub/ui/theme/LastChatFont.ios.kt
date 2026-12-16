package me.rerere.rikkahub.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import me.rerere.common.platform.ios.iosNsLog
import me.rerere.rikkahub.ui.core.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * Google Sans Flex is a variable font. Registering `Font(resource, weight)` six
 * times uses one Skia identity and aborts the process during the first frame.
 * Unique identities match [fontFamilyFromBytes]. A missing compose-resources
 * bundle falls back to the system family so the process stays up.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
actual fun rememberLastChatFontFamily(): FontFamily {
    var family by remember { mutableStateOf(FontFamily.Default) }
    LaunchedEffect(Unit) {
        val loaded = runCatching {
            fontFamilyFromBytes("google-sans-flex", Res.readBytes("font/google_sans_flex.ttf"))
        }.getOrNull()
        if (loaded != null) {
            family = loaded
        } else {
            iosNsLog("LASTCHAT_FONT_FALLBACK system")
        }
    }
    return family
}
