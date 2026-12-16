package me.rerere.rikkahub.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import me.rerere.rikkahub.ui.core.generated.resources.Res
import me.rerere.rikkahub.ui.core.generated.resources.google_sans_flex
import org.jetbrains.compose.resources.Font

@Composable
actual fun rememberLastChatFontFamily(): FontFamily = FontFamily(
    Font(Res.font.google_sans_flex, weight = FontWeight.Light),
    Font(Res.font.google_sans_flex, weight = FontWeight.Normal),
    Font(Res.font.google_sans_flex, weight = FontWeight.Medium),
    Font(Res.font.google_sans_flex, weight = FontWeight.SemiBold),
    Font(Res.font.google_sans_flex, weight = FontWeight.Bold),
    Font(Res.font.google_sans_flex, weight = FontWeight.ExtraBold),
)
