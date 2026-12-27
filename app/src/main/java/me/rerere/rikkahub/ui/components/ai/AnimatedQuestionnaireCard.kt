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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.ai.tools.AskUserOption
import me.rerere.rikkahub.data.ai.tools.AskUserQuestionnaire
import me.rerere.rikkahub.phoneuse.PHONE_MOTION_DAMPING
import me.rerere.rikkahub.phoneuse.PHONE_MOTION_STIFFNESS
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.motion.rememberSystemMotionPolicy
import kotlin.math.roundToInt

internal data class QuestionnaireCardState(
    val toolCallId: String,
    val questionnaire: AskUserQuestionnaire,
    val currentIndex: Int,
    val selectedOptionLabel: String?,
)

// Relay Expressive two-family spring tokens
private fun <T> expressiveSpatialFast() = spring<T>(dampingRatio = 0.62f, stiffness = 780f)
private fun <T> expressiveSpatial() = spring<T>(dampingRatio = 0.78f, stiffness = 380f)
private fun <T> expressiveEffects() = spring<T>(dampingRatio = 1.0f, stiffness = 1600f)

/** One tonal rounded surface owns geometry; outgoing question snapshots survive until their fade ends. */
@Composable
internal fun AnimatedQuestionnaireCard(
    state: QuestionnaireCardState?,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit,
    onSelectOption: (AskUserOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedComposerPopup(state, keyFor = { it.toolCallId to it.currentIndex }, modifier = modifier) { displayed, isCurrent ->
        CharacterQuestionsContent(
            state = displayed,
            enabled = isCurrent(),
            onPrevious = { if (isCurrent()) onPrevious() },
            onNext = { if (isCurrent()) onNext() },
            onDismiss = { if (isCurrent()) onDismiss() },
            onSelectOption = { if (isCurrent()) onSelectOption(it) },
            modifier = if (isCurrent()) Modifier else Modifier.clearAndSetSemantics {},
        )
    }
}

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
private fun CharacterQuestionsContent(
    state: QuestionnaireCardState,
    enabled: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit,
    onSelectOption: (AskUserOption) -> Unit,
    modifier: Modifier,
) {
    val question = state.questionnaire.questions.getOrNull(state.currentIndex) ?: return
    val totalCount = state.questionnaire.questions.size
    val reduced = rememberSystemMotionPolicy().reduceMotion

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header: expressive pill pagination controls + close morph button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ExpressiveMiniIconButton(
                    icon = Icons.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.previous),
                    enabled = enabled && state.currentIndex > 0,
                    onClick = onPrevious,
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.character_questions_progress,
                                state.currentIndex + 1,
                                totalCount,
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        if (totalCount > 1) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                repeat(totalCount) { idx ->
                                    val isActive = idx == state.currentIndex
                                    val dotWidth by animateDpAsState(
                                        targetValue = if (isActive) 14.dp else 5.dp,
                                        animationSpec = if (reduced) snap() else expressiveSpatialFast(),
                                        label = "questionDotWidth",
                                    )
                                    val dotColor by animateColorAsState(
                                        targetValue = if (isActive) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.28f)
                                        },
                                        animationSpec = if (reduced) snap() else expressiveEffects(),
                                        label = "questionDotColor",
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(width = dotWidth, height = 5.dp)
                                            .clip(CircleShape)
                                            .background(dotColor),
                                    )
                                }
                            }
                        }
                    }
                }

                ExpressiveMiniIconButton(
                    icon = Icons.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.next),
                    enabled = enabled && state.currentIndex < state.questionnaire.questions.lastIndex,
                    onClick = onNext,
                )
            }

            ExpressiveCloseButton(
                enabled = enabled,
                contentDescription = stringResource(R.string.banner_dismiss),
                onClick = onDismiss,
            )
        }

        // Oversized question title for clear scale contrast
        Text(
            text = question.question,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )

        // Grouped tonal option stack (22.dp outer, 8.dp inner, 4.dp gaps)
        if (question.options.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                question.options.forEachIndexed { index, option ->
                    val isFirst = index == 0
                    val isLast = index == question.options.lastIndex
                    val topCorner = if (isFirst) 22.dp else 8.dp
                    val bottomCorner = if (isLast) 22.dp else 8.dp
                    val badgeLabel = ('A' + index).toString()

                    ComposerOptionRow(
                        label = option.label,
                        description = option.description,
                        selected = state.selectedOptionLabel == option.label,
                        enabled = enabled,
                        topCorner = topCorner,
                        bottomCorner = bottomCorner,
                        badgeLabel = badgeLabel,
                    ) {
                        onSelectOption(option)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveMiniIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val haptics = rememberPremiumHaptics(enabled = LocalSettings.current.displaySetting.enableUIHaptics)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduced = rememberSystemMotionPolicy().reduceMotion
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.88f else 1f,
        animationSpec = if (reduced) snap() else expressiveSpatialFast(),
        label = "miniIconScale",
    )
    Surface(
        onClick = {
            haptics.perform(HapticPattern.Tick)
            onClick()
        },
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
        },
        interactionSource = interactionSource,
        modifier = Modifier
            .size(34.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                },
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ExpressiveCloseButton(
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val haptics = rememberPremiumHaptics(enabled = LocalSettings.current.displaySetting.enableUIHaptics)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduced = rememberSystemMotionPolicy().reduceMotion
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.90f else 1f,
        animationSpec = if (reduced) snap() else expressiveSpatialFast(),
        label = "closeBtnScale",
    )
    val rotation by animateFloatAsState(
        targetValue = if (isPressed && enabled) 90f else 0f,
        animationSpec = if (reduced) snap() else expressiveSpatialFast(),
        label = "closeBtnRotate",
    )
    val corner by animateDpAsState(
        targetValue = if (isPressed && enabled) 17.dp else 11.dp,
        animationSpec = if (reduced) snap() else expressiveSpatialFast(),
        label = "closeBtnCorner",
    )
    val bgColor by animateColorAsState(
        targetValue = if (isPressed && enabled) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = if (reduced) snap() else expressiveEffects(),
        label = "closeBtnBg",
    )
    val iconColor by animateColorAsState(
        targetValue = if (isPressed && enabled) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = if (reduced) snap() else expressiveEffects(),
        label = "closeBtnTint",
    )
    Surface(
        onClick = {
            haptics.perform(HapticPattern.Tick)
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(corner),
        color = bgColor,
        interactionSource = interactionSource,
        modifier = Modifier
            .size(34.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rotation
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = contentDescription,
                tint = iconColor,
                modifier = Modifier.size(18.dp),
            )
        }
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
