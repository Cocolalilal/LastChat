package me.rerere.rikkahub.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import me.rerere.common.platform.ios.iosNsLog
import me.rerere.rikkahub.ui.core.generated.resources.Res
import me.rerere.rikkahub.ui.core.generated.resources.google_sans_flex
import org.jetbrains.compose.resources.getFontResourceBytes
import org.jetbrains.compose.resources.rememberResourceEnvironment

/**
 * Google Sans Flex is a variable font. Registering `Font(resource, weight)` six
 * times uses one Skia identity and aborts the process during the first frame.
 * Unique identities match [fontFamilyFromBytes]. A missing compose-resources
 * bundle falls back to the system family so the process stays up.
 */
@OptIn(ExperimentalTextApi::class)
@Composable
actual fun rememberLastChatFontFamily(): FontFamily {
    val environment = rememberResourceEnvironment()
    var family by remember { mutableStateOf<FontFamily>(FontFamily.Default) }
    LaunchedEffect(environment) {
        val loaded = runCatching {
            fontFamilyFromBytes(
                "google-sans-flex",
                getFontResourceBytes(environment, Res.font.google_sans_flex),
                FontVariation.Settings(),
            )
        }.onFailure { failure ->
            iosNsLog("LASTCHAT_FONT_FALLBACK ${failure::class.simpleName} ${failure.message}")
        }.getOrNull()
        if (loaded != null) family = loaded
    }
    return family
}
