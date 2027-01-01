package me.rerere.rikkahub.ui.pages.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.toPath
import kotlinx.coroutines.delay

/**
 * Shared Relay Expressive motion specs for Creative Studio pages.
 * Follows the two-family spring rule:
 * - Spatial springs allow slight bounce for physicality (position, size, shape, weight).
 * - Effects springs stay critically damped (color, opacity).
 */
internal object StudioMotion {
    fun <T> spatialFast() = spring<T>(dampingRatio = 0.6f, stiffness = 800f)
    fun <T> spatial() = spring<T>(dampingRatio = 0.78f, stiffness = 380f)
    fun <T> spatialSlow() = spring<T>(dampingRatio = 0.8f, stiffness = 200f)
    fun <T> effectsFast() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 3800f)
    fun <T> effects() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1600f)
    fun <T> effectsSlow() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 800f)
}

/**
 * Continuous-curvature squircle using RoundedPolygon.rectangle(smoothing = 0.6f).
 */
@Immutable
internal class StudioSquircleShape(
    private val topStart: Dp,
    private val topEnd: Dp,
    private val bottomEnd: Dp,
    private val bottomStart: Dp,
    private val smoothing: Float = 0.6f,
) : Shape {
    constructor(all: Dp, smoothing: Float = 0.6f) : this(all, all, all, all, smoothing)

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        if (size.width <= 0f || size.height <= 0f) {
            return Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        }
        val maxRadius = minOf(size.width, size.height) / 2f
        fun rounding(corner: Dp) = with(density) {
            CornerRounding(corner.toPx().coerceAtMost(maxRadius), smoothing)
        }
        val (tl, tr) = if (layoutDirection == LayoutDirection.Ltr) {
            topStart to topEnd
        } else {
            topEnd to topStart
        }
        val (bl, br) = if (layoutDirection == LayoutDirection.Ltr) {
            bottomStart to bottomEnd
        } else {
            bottomEnd to bottomStart
        }
        // Vertex order: bottom-right, bottom-left, top-left, top-right
        val polygon = RoundedPolygon.rectangle(
            width = size.width,
            height = size.height,
            perVertexRounding = listOf(rounding(br), rounding(bl), rounding(tl), rounding(tr)),
            centerX = size.width / 2f,
            centerY = size.height / 2f,
        )
        return Outline.Generic(polygon.toPath().asComposePath())
    }
}

internal object StudioShapes {
    val Hero = StudioSquircleShape(topStart = 40.dp, topEnd = 40.dp, bottomEnd = 40.dp, bottomStart = 18.dp)
    val CardLarge = StudioSquircleShape(30.dp)
    val CardMedium = StudioSquircleShape(24.dp)
    val CardSmall = StudioSquircleShape(18.dp)
    val Sheet = StudioSquircleShape(topStart = 36.dp, topEnd = 36.dp, bottomEnd = 0.dp, bottomStart = 0.dp)
    val Dock = StudioSquircleShape(32.dp)
    val Pill = RoundedCornerShape(percent = 50)
}

/**
 * Returns grouped tonal list item shape (large outer corners, tight inner corners).
 */
internal fun studioGroupedItemShape(
    index: Int,
    count: Int,
    outer: Dp = 24.dp,
    inner: Dp = 6.dp,
): Shape {
    if (count <= 1) return StudioSquircleShape(outer)
    return when (index) {
        0 -> StudioSquircleShape(topStart = outer, topEnd = outer, bottomEnd = inner, bottomStart = inner)
        count - 1 -> StudioSquircleShape(topStart = inner, topEnd = inner, bottomEnd = outer, bottomStart = outer)
        else -> StudioSquircleShape(inner)
    }
}

/**
 * Organic MaterialShapes polygon badge with optional slow spin for active states.
 */
@Composable
internal fun StudioShapeBadge(
    polygon: RoundedPolygon,
    containerColor: Color,
    size: Dp = 42.dp,
    spinning: Boolean = false,
    spinDurationMs: Int = 8000,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = polygon.toShape()
    val rotation = if (spinning) {
        val infinite = rememberInfiniteTransition(label = "badge_spin")
        val deg by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = spinDurationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "badge_spin_deg",
        )
        deg
    } else {
        0f
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { rotationZ = rotation }
                .clip(shape)
                .background(containerColor),
        )
        content()
    }
}

/**
 * Compact status pill with optional pulsing indicator dot.
 */
@Composable
internal fun StudioStatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    dotColor: Color? = null,
    pulsing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val alpha = if (pulsing) {
        val infinite = rememberInfiniteTransition(label = "status_pulse")
        val a by infinite.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 750, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "status_pulse_alpha",
        )
        a
    } else {
        1f
    }

    Surface(
        modifier = modifier,
        shape = StudioShapes.Pill,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor.copy(alpha = alpha)),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Expressive floating pill tab switcher with neighbor-tab horizontal flinch (+/-12px)
 * and selected tab scale pop, synthesized from Rhythm TabAnimation.kt.
 */
@Composable
internal fun StudioPillTabBar(
    tabs: List<Pair<String, ImageVector?>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    var pulseTrigger by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(selectedIndex) {
        pulseTrigger = 1f
        delay(220L)
        pulseTrigger = 0f
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = StudioShapes.Pill,
        color = containerColor,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, (label, icon) ->
                val selected = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val flinchDirection = when {
                    index == selectedIndex - 1 -> -1f
                    index == selectedIndex + 1 -> 1f
                    else -> 0f
                }
                val translationX by animateFloatAsState(
                    targetValue = if (pulseTrigger > 0f && flinchDirection != 0f) flinchDirection * 12f else 0f,
                    animationSpec = StudioMotion.spatialFast(),
                    label = "tab_flinch_$index",
                )
                val scale by animateFloatAsState(
                    targetValue = when {
                        isPressed -> 0.94f
                        selected && pulseTrigger > 0f -> 1.045f
                        else -> 1f
                    },
                    animationSpec = StudioMotion.spatialFast(),
                    label = "tab_scale_$index",
                )
                val bg by animateColorAsState(
                    targetValue = if (selected) selectedContainerColor else Color.Transparent,
                    animationSpec = StudioMotion.effects(),
                    label = "tab_bg_$index",
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) selectedContentColor else unselectedContentColor,
                    animationSpec = StudioMotion.effects(),
                    label = "tab_fg_$index",
                )

                Surface(
                    shape = StudioShapes.Pill,
                    color = bg,
                    modifier = Modifier
                        .weight(if (selected) 1.15f else 1f)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.translationX = translationX
                        }
                        .clip(StudioShapes.Pill)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelect(index) },
                        ),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Convenience tonal press-squish surface for cards and rows.
 */
@Composable
internal fun StudioSquishSurface(
    onClick: () -> Unit,
    shape: Shape,
    color: Color,
    pressScale: Float = 0.97f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressScale else 1f,
        animationSpec = StudioMotion.spatialFast(),
        label = "squish_scale",
    )
    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        shape = shape,
        color = color,
        content = content,
    )
}
