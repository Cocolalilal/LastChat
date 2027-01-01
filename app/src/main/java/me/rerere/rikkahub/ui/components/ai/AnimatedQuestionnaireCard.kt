package me.rerere.rikkahub.ui.components.ai

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.phoneuse.PHONE_MOTION_DAMPING
import me.rerere.rikkahub.phoneuse.PHONE_MOTION_STIFFNESS
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.motion.rememberSystemMotionPolicy
import kotlin.math.roundToInt

// Relay Expressive two-family spring tokens
private fun <T> expressiveSpatialFast() = spring<T>(dampingRatio = 0.62f, stiffness = 780f)
private fun <T> expressiveSpatial() = spring<T>(dampingRatio = 0.78f, stiffness = 380f)
private fun <T> expressiveEffects() = spring<T>(dampingRatio = 1.0f, stiffness = 1600f)

/** Shared in-composer Relay Expressive tonal popup geometry, motion, and outgoing-content policy. */
@Composable
internal fun <T> AnimatedComposerPopup(
    state: T?,
    keyFor: (T) -> Any,
    modifier: Modifier = Modifier,
    content: @Composable (T, () -> Boolean) -> Unit,
) {
    val reduced = rememberSystemMotionPolicy().reduceMotion
    val target by rememberUpdatedState(state)
    val transition = updateTransition(state, label = "composerExpressivePopup")
    val opacity by transition.animateFloat(
        transitionSpec = { if (reduced) snap() else tween(180) },
        label = "popupSurfaceOpacity",
    ) { if (it == null) 0f else 1f }
    val gap by transition.animateDp(
        transitionSpec = { if (reduced) snap() else expressiveSpatial() },
        label = "popupComposerGap",
    ) { if (it == null) 0.dp else 10.dp }

    Column(modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = opacity),
            tonalElevation = if (opacity > 0.01f) 2.dp else 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            transition.AnimatedContent(
                transitionSpec = {
                    (fadeIn(if (reduced) snap() else tween(200)) togetherWith
                        fadeOut(if (reduced) snap() else tween(140))).using(
                        SizeTransform(clip = false) { _, _ ->
                            if (reduced) snap() else spring(
                                dampingRatio = 0.78f,
                                stiffness = 380f,
                                visibilityThreshold = IntSize(1, 1),
                            )
                        },
                    )
                },
                contentAlignment = Alignment.TopStart,
                contentKey = { it?.let(keyFor) },
            ) { displayed ->
                if (displayed == null) {
                    Spacer(Modifier.fillMaxWidth().height(0.dp))
                } else {
                    content(displayed) { target?.let(keyFor) == keyFor(displayed) }
                }
            }
        }
        Spacer(Modifier.height(gap))
    }
}

@Composable
internal fun ComposerOptionRow(
    label: String,
    description: String?,
    selected: Boolean,
    enabled: Boolean,
    outlined: Boolean = true,
    topCorner: Dp = 20.dp,
    bottomCorner: Dp = 20.dp,
    badgeLabel: String? = null,
    onClick: () -> Unit,
) {
    val haptics = rememberPremiumHaptics(enabled = LocalSettings.current.displaySetting.enableUIHaptics)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduced = rememberSystemMotionPolicy().reduceMotion

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.965f else 1f,
        animationSpec = if (reduced) snap() else expressiveSpatialFast(),
        label = "questionOptionScale",
    )
    val animTopCorner by animateDpAsState(
        targetValue = if (isPressed || selected) 22.dp else topCorner,
        animationSpec = if (reduced) snap() else expressiveSpatialFast(),
        label = "optionTopCorner",
    )
    val animBottomCorner by animateDpAsState(
        targetValue = if (isPressed || selected) 22.dp else bottomCorner,
        animationSpec = if (reduced) snap() else expressiveSpatialFast(),
        label = "optionBottomCorner",
    )
    val containerColor by animateColorAsState(
        targetValue = when {
            !outlined -> Color.Transparent
            selected -> MaterialTheme.colorScheme.primaryContainer
            isPressed -> MaterialTheme.colorScheme.surfaceContainerHighest
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = if (reduced) snap() else expressiveEffects(),
        label = "optionContainerColor",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = if (reduced) snap() else expressiveEffects(),
        label = "optionLabelColor",
    )
    val badgeBg by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = if (reduced) snap() else expressiveEffects(),
        label = "optionBadgeBg",
    )
    val badgeFg by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = if (reduced) snap() else expressiveEffects(),
        label = "optionBadgeFg",
    )

    Surface(
        onClick = {
            haptics.perform(HapticPattern.Pop)
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(
            topStart = animTopCorner,
            topEnd = animTopCorner,
            bottomStart = animBottomCorner,
            bottomEnd = animBottomCorner,
        ),
        color = containerColor,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (badgeLabel != null || selected) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(16.dp),
                        )
                    } else if (badgeLabel != null) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = badgeFg,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = labelColor,
                )
                description?.takeIf { it.isNotBlank() }?.let { desc ->
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** The add pill and its row spacing use one fraction, including their final pixel. */
@Composable
internal fun rememberComposerLeadingProgress(visible: Boolean): Float {
    val reduced = rememberSystemMotionPolicy().reduceMotion
    val progress by animateFloatAsState(
        if (visible) 1f else 0f,
        if (reduced) snap() else spring(
            PHONE_MOTION_DAMPING,
            PHONE_MOTION_STIFFNESS,
            visibilityThreshold = 0.0005f,
        ),
        label = "composerLeadingPill",
    )
    return progress.coerceIn(0f, 1f)
}

private const val MIN_LEADING_REVEAL_SCALE = 0.0001f

@Composable
internal fun ComposerLeadingReveal(
    progress: Float,
    interactive: Boolean,
    content: @Composable () -> Unit,
) {
    if (progress <= 0f) return
    val direction = LocalLayoutDirection.current
    // Avoid zero-scale layers and detach the transform layer once settled at 1f:
    // Compose 1.9's GraphicsLayerOwnerLayer caches NaN in inverseMatrixCache on singular
    // transforms (scale == 0f) and skips clearing it when returning to identity, breaking hit-testing.
    val transformModifier = if (progress < 1f) {
        Modifier.graphicsLayer {
            val scale = progress.coerceAtLeast(MIN_LEADING_REVEAL_SCALE)
            alpha = progress
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(if (direction == LayoutDirection.Ltr) 0f else 1f, 0.5f)
        }
    } else {
        Modifier
    }
    Box(
        Modifier.layout { measurable, constraints ->
            val child = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
            layout((child.width * progress).roundToInt(), child.height) { child.placeRelative(0, 0) }
        }
            .then(transformModifier)
            .then(if (interactive) Modifier else Modifier.clearAndSetSemantics {}),
    ) { content() }
}
