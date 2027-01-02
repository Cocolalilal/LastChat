package me.rerere.rikkahub.ui.components.a2ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.JsonElement
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy
import me.rerere.rikkahub.ui.motion.rememberControlPressValue
import me.rerere.rikkahub.ui.theme.AppShapes
import me.rerere.rikkahub.ui.theme.AppSurface
import me.rerere.rikkahub.ui.theme.ExtendColors
import me.rerere.rikkahub.ui.theme.LocalDarkMode
import me.rerere.rikkahub.ui.theme.LocalExtendColors
import me.rerere.rikkahub.ui.theme.LocalOpticalFrame
import me.rerere.rikkahub.ui.theme.OpticalFrame

/**
 * Ambient chat context provided to every inline A2UI surface (whether rendered from a
 * Markdown ```lastchat-ui``` block or from a tool / MCP result).
 *
 * Allows surfaces to adapt seamlessly:
 * - No custom wallpaper & non-bubble mode -> transparent/AMOLED canvas-integrated hairline or borderless UI
 * - Custom character background image or bubble mode -> legible frosted/charcoal LastChat surface
 */
@Immutable
data class A2uiEnvironment(
    val hasCustomBackground: Boolean = false,
    val insideBubble: Boolean = false,
    val workspaceId: String? = null,
    val onSendMessage: (String) -> Unit = {},
    val onRequestAiTurn: (suspend (surfaceId: String, prompt: String, stateJson: JsonElement?) -> Result<JsonElement>)? = null,
    val onNavigateChat: (suspend (convId: String, msgId: String?) -> Result<Unit>)? = null,
)

val LocalA2uiEnvironment = compositionLocalOf { A2uiEnvironment() }

@Immutable
internal data class A2uiToneColors(
    val container: Color,
    val content: Color,
    val accent: Color,
    val border: Color,
)

/**
 * Resolves a semantic A2UI tone (`primary`, `secondary`, `tertiary`, `success`, `warning`,
 * `error`, `info`, `muted`, `default`) strictly onto LastChat's normalized Material You 3
 * color scheme + [ExtendColors] palette.
 */
@Composable
internal fun rememberA2uiToneColors(tone: String?): A2uiToneColors {
    val scheme = MaterialTheme.colorScheme
    val extend = LocalExtendColors.current
    val normalized = tone?.trim()?.lowercase().orEmpty()
    return remember(normalized, scheme, extend) {
        when (normalized) {
            "primary", "accent" -> A2uiToneColors(
                container = scheme.primary.copy(alpha = 0.14f),
                content = scheme.primary,
                accent = scheme.primary,
                border = scheme.primary.copy(alpha = 0.35f),
            )
            "secondary" -> A2uiToneColors(
                container = scheme.secondaryContainer,
                content = scheme.onSecondaryContainer,
                accent = scheme.secondary,
                border = scheme.secondary.copy(alpha = 0.28f),
            )
            "tertiary", "purple", "violet" -> A2uiToneColors(
                container = scheme.tertiaryContainer,
                content = scheme.onTertiaryContainer,
                accent = scheme.tertiary,
                border = scheme.tertiary.copy(alpha = 0.28f),
            )
            "success", "positive", "green" -> A2uiToneColors(
                container = extend.green2,
                content = extend.green9,
                accent = extend.green6,
                border = extend.green6.copy(alpha = 0.30f),
            )
            "warning", "orange", "amber" -> A2uiToneColors(
                container = extend.orange2,
                content = extend.orange8,
                accent = extend.orange6,
                border = extend.orange6.copy(alpha = 0.30f),
            )
            "error", "negative", "danger", "red" -> A2uiToneColors(
                container = extend.red2,
                content = extend.red8,
                accent = extend.red6,
                border = extend.red6.copy(alpha = 0.30f),
            )
            "info", "tip", "blue" -> A2uiToneColors(
                container = extend.blue2,
                content = extend.blue8,
                accent = extend.blue6,
                border = extend.blue6.copy(alpha = 0.30f),
            )
            "muted", "neutral" -> A2uiToneColors(
                container = scheme.surfaceContainerHigh,
                content = scheme.onSurfaceVariant,
                accent = scheme.onSurfaceVariant,
                border = scheme.outlineVariant.copy(alpha = 0.35f),
            )
            else -> A2uiToneColors(
                container = scheme.surfaceContainer,
                content = scheme.onSurface,
                accent = scheme.primary,
                border = scheme.outlineVariant.copy(alpha = 0.34f),
            )
        }
    }
}

/**
 * Computes the optically concentric corner radius for a child container placed inside the
 * current [LocalOpticalFrame], falling back to [fallback] when unnested.
 */
@Composable
internal fun concentricChildRadius(
    fallback: Dp = 16.dp,
    minRadius: Dp = 10.dp,
): Dp {
    val frame = LocalOpticalFrame.current
    return if (frame.nested) {
        frame.inner.coerceAtLeast(minRadius)
    } else {
        fallback
    }
}

internal fun opticalChildFrame(outerRadius: Dp, innerPadding: Dp): OpticalFrame =
    OpticalFrame(outer = outerRadius, inset = innerPadding)

internal fun lastChatHairlineBorder(scheme: ColorScheme, alpha: Float = 0.34f): BorderStroke =
    BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = alpha))

internal fun lastChatWhisperBorder(scheme: ColorScheme): BorderStroke =
    BorderStroke(0.5.dp, scheme.outlineVariant.copy(alpha = 0.22f))

internal fun lastChatSoftBorder(scheme: ColorScheme, alpha: Float = AppSurface.SoftEdgeAlpha): BorderStroke =
    BorderStroke(AppSurface.SoftEdgeWidth, scheme.outlineVariant.copy(alpha = alpha))

internal fun lastChatSelectedBorder(scheme: ColorScheme): BorderStroke =
    BorderStroke(AppSurface.SoftEdgeWidth, scheme.primary.copy(alpha = 0.42f))

/**
 * Harmonious chart palette derived from the active Material You 3 + LastChat [ExtendColors] theme.
 */
@Composable
internal fun rememberA2uiChartPalette(): List<Color> {
    val scheme = MaterialTheme.colorScheme
    val extend = LocalExtendColors.current
    return remember(scheme, extend) {
        listOf(
            scheme.primary,
            extend.green6,
            extend.blue6,
            scheme.tertiary,
            extend.orange6,
            scheme.secondary,
            extend.red6,
        )
    }
}

internal fun resolveNamedChartColor(name: String?, palette: List<Color>, index: Int, scheme: ColorScheme, extend: ExtendColors): Color {
    return when (name?.trim()?.lowercase()) {
        "primary" -> scheme.primary
        "secondary" -> scheme.secondary
        "tertiary", "purple" -> scheme.tertiary
        "green", "success", "positive" -> extend.green6
        "blue", "info" -> extend.blue6
        "orange", "warning" -> extend.orange6
        "red", "error", "negative" -> extend.red6
        else -> {
            if (!name.isNullOrBlank() && name.startsWith("#")) {
                parseHexColorOrNull(name) ?: palette[index % palette.size]
            } else {
                palette[index % palette.size]
            }
        }
    }
}

internal fun parseHexColorOrNull(hex: String): Color? {
    val cleaned = hex.trim().removePrefix("#")
    val value = cleaned.toLongOrNull(16) ?: return null
    return when (cleaned.length) {
        6 -> Color(0xFF000000L or value)
        8 -> Color(value)
        else -> null
    }
}

internal fun Modifier.lastChatPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f,
    label: String = "a2ui_press",
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by rememberControlPressValue(
        pressed = pressed,
        pressedValue = pressedScale,
        label = label,
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

internal fun Modifier.lastChatBouncyPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.86f,
    label: String = "a2ui_bouncy_press",
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 300f),
        label = label,
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Generates CSS custom properties for Tier 3 [A2uiSandboxedWebCanvas] matching LastChat's live
 * Material You 3 palette, dark/light contrast, canvas transparency, and optical corner radii.
 */
@Composable
internal fun rememberLastChatWebCssVars(
    outerRadiusDp: Float = 20f,
    transparentCanvas: Boolean = true,
): String {
    val scheme = MaterialTheme.colorScheme
    val extend = LocalExtendColors.current
    val dark = LocalDarkMode.current
    return remember(scheme, extend, dark, outerRadiusDp, transparentCanvas) {
        val innerRadius = (outerRadiusDp - 8f).coerceAtLeast(8f)
        val bgValue = if (transparentCanvas) "transparent" else scheme.surfaceContainerLow.toCssHex()
        """
        :root {
          color-scheme: ${if (dark) "dark" else "light"};
          --lc-bg: $bgValue;
          --lc-canvas: ${scheme.background.toCssHex()};
          --lc-surface: ${scheme.surfaceContainer.toCssHex()};
          --lc-surface-high: ${scheme.surfaceContainerHigh.toCssHex()};
          --lc-surface-highest: ${scheme.surfaceContainerHighest.toCssHex()};
          --lc-primary: ${scheme.primary.toCssHex()};
          --lc-on-primary: ${scheme.onPrimary.toCssHex()};
          --lc-primary-container: ${scheme.primaryContainer.toCssHex()};
          --lc-on-primary-container: ${scheme.onPrimaryContainer.toCssHex()};
          --lc-secondary: ${scheme.secondary.toCssHex()};
          --lc-secondary-container: ${scheme.secondaryContainer.toCssHex()};
          --lc-tertiary: ${scheme.tertiary.toCssHex()};
          --lc-tertiary-container: ${scheme.tertiaryContainer.toCssHex()};
          --lc-text: ${scheme.onSurface.toCssHex()};
          --lc-text-muted: ${scheme.onSurfaceVariant.toCssHex()};
          --lc-border: ${scheme.outlineVariant.toCssRgba(0.36f)};
          --lc-radius: ${outerRadiusDp.toInt()}px;
          --lc-radius-inner: ${innerRadius.toInt()}px;
          --lc-success: ${extend.green6.toCssHex()};
          --lc-success-bg: ${extend.green2.toCssHex()};
          --lc-warning: ${extend.orange6.toCssHex()};
          --lc-warning-bg: ${extend.orange2.toCssHex()};
          --lc-error: ${extend.red6.toCssHex()};
          --lc-error-bg: ${extend.red2.toCssHex()};
          --lc-info: ${extend.blue6.toCssHex()};
          --lc-info-bg: ${extend.blue2.toCssHex()};
        }
        """.trimIndent()
    }
}

internal fun Color.toCssHex(): String {
    val argb = toArgb()
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    return String.format("#%02X%02X%02X", r, g, b)
}

internal fun Color.toCssRgba(alphaOverride: Float = alpha): String {
    val argb = toArgb()
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    return String.format("rgba(%d,%d,%d,%.2f)", r, g, b, alphaOverride.coerceIn(0f, 1f))
}

internal val A2uiChipShape = AppShapes.Chip
internal val A2uiPillShape = AppShapes.ButtonPill
internal val A2uiCardInnerShape = RoundedCornerShape(14.dp)
