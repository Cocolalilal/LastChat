@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.ramagro.ai.ui.theme

import android.os.Build
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.data.model.ThemeMode

@Immutable
data class AgroExtendedColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val text: Color,
    val text2: Color,
    val textMuted: Color,
    val primary: Color,
    val primaryDark: Color,
    val greenTint: Color,
    val sageCard: Color,
    val mintCard: Color,
    val pistachioCard: Color,
    val yellowCard: Color,
    val yellowPale: Color,
    val sand: Color,
    val skyCard: Color,
    val info: Color,
    val peach: Color,
    val btnDark: Color,
    val btnDarkFg: Color,
    val border: Color,
    val divider: Color,
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val error: Color,
    val errorBg: Color,
    val priceUp: Color,
    val priceDown: Color,
    val priceFlat: Color,
    val wxClearBg: Color,
    val wxSunnyBg: Color,
    val wxCloudyBg: Color,
    val wxRainBg: Color,
    val wxNightBg: Color,
    val wxNightFg: Color,
    val isDark: Boolean
)

/**
 * Same neutral ladder as LastChat BlackThemePreset + withLastChatContrast.
 * The host chat canvas is true black, drawer tiles use the highest surface;
 * colors below are the actual rounded L* 10/12/17/22 tones of that scheme.
 * Weather B still owns its original separate forecast palette in the host.
 * Green/blue/orange remain semantic data accents, not navigation or button chrome.
 */
val LightAgroColors = AgroExtendedColors(
    bg = Color(0xFFF9F9F9),
    surface = Color(0xFFEEEEEE),
    surface2 = Color(0xFFE2E2E2),
    text = Color(0xFF252525),
    text2 = Color(0xFF444444),
    textMuted = Color(0xFF575757),
    primary = Color(0xFF505050),
    primaryDark = Color(0xFF343434),
    greenTint = Color(0xFFE8E8E8),
    sageCard = Color(0xFFEEEEEE),
    mintCard = Color(0xFFEEEEEE),
    pistachioCard = Color(0xFFEEEEEE),
    yellowCard = Color(0xFFEEEEEE),
    yellowPale = Color(0xFFF3F3F3),
    sand = Color(0xFFEEEEEE),
    skyCard = Color(0xFFEEEEEE),
    info = Color(0xFF1E5B94),
    peach = Color(0xFFEEEEEE),
    btnDark = Color(0xFF343434),
    btnDarkFg = Color(0xFFFFFFFF),
    border = Color(0xFFB5B5B5).copy(alpha = 0.60f),
    divider = Color(0xFFD0D0D0),
    success = Color(0xFF1E6B38),
    successBg = Color(0xFFE6F4EA),
    warning = Color(0xFF875800),
    warningBg = Color(0xFFFFF3CC),
    error = Color(0xFFB42318),
    errorBg = Color(0xFFFDE8E6),
    priceUp = Color(0xFF166F39),
    priceDown = Color(0xFFBC2F2B),
    priceFlat = Color(0xFF575757),
    wxClearBg = Color(0xFFEEEEEE),
    wxSunnyBg = Color(0xFFEEEEEE),
    wxCloudyBg = Color(0xFFEEEEEE),
    wxRainBg = Color(0xFFEEEEEE),
    wxNightBg = Color(0xFF191919),
    wxNightFg = Color(0xFFFCFCFC),
    isDark = false
)

val DarkAgroColors = AgroExtendedColors(
    bg = Color.Black,
    surface = Color(0xFF1F1F1F),
    surface2 = Color(0xFF353535),
    text = Color(0xFFFCFCFC),
    text2 = Color(0xFFB5B5B5),
    textMuted = Color(0xFFB5B5B5),
    primary = Color(0xFFEBEBEB),
    primaryDark = Color(0xFF343434),
    greenTint = Color(0xFF353535),
    sageCard = Color(0xFF1F1F1F),
    mintCard = Color(0xFF1F1F1F),
    pistachioCard = Color(0xFF1F1F1F),
    yellowCard = Color(0xFF1F1F1F),
    yellowPale = Color(0xFF1B1B1B),
    sand = Color(0xFF1F1F1F),
    skyCard = Color(0xFF1F1F1F),
    info = Color(0xFF8BCCE9),
    peach = Color(0xFF1F1F1F),
    btnDark = Color(0xFFEBEBEB),
    btnDarkFg = Color(0xFF343434),
    border = Color(0xFF444444).copy(alpha = 0.60f),
    divider = Color(0xFF444444),
    success = Color(0xFFA1DC86),
    successBg = Color(0xFF283327),
    warning = Color(0xFFF0C978),
    warningBg = Color(0xFF332F25),
    error = Color(0xFFFFB1A9),
    errorBg = Color(0xFF3A2A29),
    priceUp = Color(0xFFA1DC86),
    priceDown = Color(0xFFFFB1A9),
    priceFlat = Color(0xFFB5B5B5),
    wxClearBg = Color(0xFF242424),
    wxSunnyBg = Color(0xFF242424),
    wxCloudyBg = Color(0xFF242424),
    wxRainBg = Color(0xFF242424),
    wxNightBg = Color(0xFF191919),
    wxNightFg = Color(0xFFFCFCFC),
    isDark = true
)

val LocalAgroColors = staticCompositionLocalOf { DarkAgroColors }

// Platform fallback handles Devanagari without packaging another font.
val AppFontFamily = FontFamily.SansSerif
val DevanagariFontFamily = FontFamily.SansSerif

// The host already packages this font. Look it up once without duplicating a 4 MB asset.
// Standalone builds retain the original local font and Android fallback for Devanagari.
@Composable
private fun farmFont(): FontFamily {
    val context = LocalContext.current
    return remember(context) {
        val id = context.resources.getIdentifier("google_sans_flex", "font", context.packageName)
        if (id == 0) return@remember DevanagariFontFamily
        val weights = listOf(FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold)
        FontFamily(weights.map { weight ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Font(id, weight = weight, variationSettings = FontVariation.Settings(
                    FontVariation.weight(weight.weight), FontVariation.width(100f),
                    FontVariation.Setting("ROND", 100f), FontVariation.Setting("GRAD", 0f)
                ))
            } else Font(id, weight = weight)
        })
    }
}

// Keep the exact host typography metric table, including tracking and medium body weight.
internal fun farmTypography(font: FontFamily): Typography {
    fun style(weight: FontWeight, size: Int, line: Int, tracking: Float = 0f) =
        TextStyle(fontFamily = font, fontSize = size.sp, lineHeight = line.sp,
            fontWeight = weight, letterSpacing = tracking.sp)
    val bold = FontWeight.Bold
    val semi = FontWeight.SemiBold
    val medium = FontWeight.Medium
    return Typography(
        displayLarge = style(bold, 57, 64, -.25f), displayMedium = style(bold, 45, 52),
        displaySmall = style(semi, 36, 44), headlineLarge = style(semi, 32, 40),
        headlineMedium = style(semi, 28, 36), headlineSmall = style(semi, 24, 32),
        titleLarge = style(semi, 22, 28), titleMedium = style(medium, 16, 24, .15f),
        titleSmall = style(medium, 14, 20, .1f), bodyLarge = style(medium, 16, 24, .5f),
        bodyMedium = style(medium, 14, 20, .25f), bodySmall = style(medium, 12, 16, .4f),
        labelLarge = style(medium, 14, 20, .1f), labelMedium = style(medium, 12, 16, .5f),
        labelSmall = style(medium, 11, 16, .5f)
    )
}

private val RamAgroShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RamAgroTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val agro = if (useDark) DarkAgroColors else LightAgroColors
    val font = farmFont()
    val typography = remember(font) { farmTypography(font) }
    val m3Scheme = remember(agro) {
        val base = if (useDark) darkColorScheme() else lightColorScheme()
        base.copy(
            primary = agro.primary, onPrimary = agro.btnDarkFg,
            primaryContainer = agro.greenTint, onPrimaryContainer = agro.text,
            secondary = agro.text2, onSecondary = agro.btnDarkFg,
            secondaryContainer = agro.surface2, onSecondaryContainer = agro.text,
            tertiary = agro.text, onTertiary = agro.btnDarkFg,
            tertiaryContainer = agro.surface2, onTertiaryContainer = agro.text,
            surfaceContainerLowest = if (useDark) Color(0xFF0E0E0E) else Color.White,
            surfaceContainerLow = if (useDark) Color(0xFF1B1B1B) else Color(0xFFF3F3F3),
            surfaceContainer = agro.surface,
            surfaceContainerHigh = if (useDark) Color(0xFF2A2A2A) else Color(0xFFE8E8E8),
            surfaceContainerHighest = agro.surface2,
            surfaceBright = if (useDark) Color(0xFF393939) else agro.bg,
            surfaceDim = if (useDark) agro.bg else Color(0xFFDADADA),
            background = agro.bg, onBackground = agro.text,
            surface = agro.bg, onSurface = agro.text,
            surfaceVariant = agro.surface2, onSurfaceVariant = agro.text2,
            surfaceTint = agro.primary,
            outline = if (useDark) Color(0xFF8E8E8E) else Color(0xFF727272),
            outlineVariant = agro.divider,
            error = agro.error, onError = if (useDark) Color(0xFF381412) else Color.White,
            errorContainer = agro.errorBg, onErrorContainer = agro.error,
            inverseSurface = if (useDark) Color(0xFFFCFCFC) else Color(0xFF343434),
            inverseOnSurface = if (useDark) Color(0xFF343434) else Color(0xFFFCFCFC),
            inversePrimary = if (useDark) Color(0xFF8E8E8E) else Color(0xFFEBEBEB)
        )
    }
    CompositionLocalProvider(LocalAgroColors provides agro) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = typography,
            shapes = RamAgroShapes,
            content = content
        )
    }
}

object AgroTheme {
    val colors: AgroExtendedColors
        @Composable get() = LocalAgroColors.current
}
