package me.rerere.rikkahub.ui.components.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import me.rerere.rikkahub.ui.theme.AppShapes
import kotlin.math.abs
import kotlin.math.absoluteValue

enum class LastChatItemPosition { ONLY, FIRST, MIDDLE, LAST }

fun LastChatItemPosition.listItemShape(): RoundedCornerShape = when (this) {
    LastChatItemPosition.ONLY -> AppShapes.ListItem
    LastChatItemPosition.FIRST -> AppShapes.ListItemFirst
    LastChatItemPosition.MIDDLE -> AppShapes.ListItemMiddle
    LastChatItemPosition.LAST -> AppShapes.ListItemLast
}

@Stable
private class SwipeOffsetState {
    var value by mutableFloatStateOf(0f)
        private set
    private var animation: Job? = null

    fun dragTo(value: Float) {
        animation?.cancel()
        animation = null
        this.value = value
    }

    fun settle(scope: CoroutineScope, target: Float, damping: Float = 0.85f, stiffness: Float = 400f) {
        animation?.cancel()
        val start = value
        animation = scope.launch {
            Animatable(start).animateTo(target, spring(dampingRatio = damping, stiffness = stiffness)) {
                this@SwipeOffsetState.value = value
            }
        }
    }
}

/** Android `PhysicsSwipeToDelete`: circular cancel and trash behind a grouped card. */
@Composable
fun LastChatSwipeToDelete(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    deleteEnabled: Boolean = true,
    position: LastChatItemPosition = LastChatItemPosition.ONLY,
    groupCornerRadius: Dp = 24.dp,
    itemCornerRadius: Dp = 10.dp,
    neighborOffset: Float = 0f,
    onDragProgress: ((offset: Float, isUnlocked: Boolean) -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null,
    startRevealed: Boolean = false,
    onHaptic: () -> Unit = {},
    content: @Composable (shape: Shape) -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dragFriction = if (deleteEnabled) 0.6f else 0.15f
    val revealDistancePx = with(density) { 140.dp.toPx() }
    val unlockThresholdPx = revealDistancePx * 0.25f
    val magneticPullStrength = 0.3f
    val offsetX = remember { SwipeOffsetState() }
    var isUnlocked by remember { mutableStateOf(false) }
    val animatedNeighborOffset = remember { Animatable(0f) }
    var wasNeighborInfluenced by remember { mutableStateOf(false) }
    LaunchedEffect(startRevealed, revealDistancePx) {
        if (startRevealed) {
            offsetX.dragTo(-revealDistancePx)
            isUnlocked = true
        }
    }
    LaunchedEffect(neighborOffset) {
        if (neighborOffset != 0f) {
            animatedNeighborOffset.snapTo(neighborOffset)
            wasNeighborInfluenced = true
        } else if (wasNeighborInfluenced) {
            wasNeighborInfluenced = false
            animatedNeighborOffset.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 1000f))
        }
    }
    val unlockProgress by remember(unlockThresholdPx) {
        derivedStateOf { (offsetX.value.absoluteValue / unlockThresholdPx).coerceIn(0f, 1f) }
    }
    val groupRadiusPx = with(density) { groupCornerRadius.toPx() }
    val itemRadiusPx = with(density) { itemCornerRadius.toPx() }
    val targetTopRadius = when (position) {
        LastChatItemPosition.ONLY, LastChatItemPosition.FIRST -> groupRadiusPx
        LastChatItemPosition.MIDDLE, LastChatItemPosition.LAST -> itemRadiusPx
    }
    val targetBottomRadius = when (position) {
        LastChatItemPosition.ONLY, LastChatItemPosition.LAST -> groupRadiusPx
        LastChatItemPosition.MIDDLE, LastChatItemPosition.FIRST -> itemRadiusPx
    }
    val animatedTopRadius by animateFloatAsState(targetTopRadius, spring(0.6f, 400f), label = "topRadius")
    val animatedBottomRadius by animateFloatAsState(targetBottomRadius, spring(0.6f, 400f), label = "bottomRadius")
    val shape by remember(density, groupRadiusPx) {
        derivedStateOf {
            val top = animatedTopRadius + (groupRadiusPx - animatedTopRadius) * unlockProgress
            val bottom = animatedBottomRadius + (groupRadiusPx - animatedBottomRadius) * unlockProgress
            RoundedCornerShape(
                topStart = with(density) { top.toDp() },
                topEnd = with(density) { top.toDp() },
                bottomEnd = with(density) { bottom.toDp() },
                bottomStart = with(density) { bottom.toDp() },
            )
        }
    }
    val fadeColor = MaterialTheme.colorScheme.surfaceContainerLow
    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.matchParentSize().padding(end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (deleteEnabled) {
                SwipeActionButton(
                    onClick = {
                        onHaptic()
                        isUnlocked = false
                        offsetX.settle(scope, 0f)
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    alpha = { (offsetX.value.absoluteValue / unlockThresholdPx).coerceIn(0f, 1f) },
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel", modifier = Modifier.size(22.dp))
                }
                SwipeActionButton(
                    onClick = {
                        onHaptic()
                        onDelete()
                    },
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    alpha = { (offsetX.value.absoluteValue / unlockThresholdPx).coerceIn(0f, 1f) },
                ) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = offsetX.value + animatedNeighborOffset.value }
                .clip(shape)
                .background(fadeColor)
                .pointerInput(deleteEnabled, revealDistancePx, dragFriction) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            offsetX.dragTo(offsetX.value)
                        },
                        onDragEnd = {
                            onDragEnd?.invoke()
                            if (deleteEnabled && offsetX.value.absoluteValue > unlockThresholdPx) {
                                if (!isUnlocked) onHaptic()
                                isUnlocked = true
                                offsetX.settle(scope, -revealDistancePx)
                            } else {
                                isUnlocked = false
                                offsetX.settle(scope, 0f)
                            }
                        },
                        onDragCancel = {
                            offsetX.settle(scope, if (isUnlocked) -revealDistancePx else 0f)
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val currentOffset = offsetX.value
                            if (dragAmount < 0 || currentOffset < 0) {
                                val friction = if (currentOffset.absoluteValue < unlockThresholdPx && !isUnlocked) {
                                    dragFriction * (1f - magneticPullStrength * (currentOffset.absoluteValue / unlockThresholdPx))
                                } else {
                                    dragFriction
                                }
                                offsetX.dragTo(
                                    (currentOffset + dragAmount * friction).coerceIn(-revealDistancePx * 1.2f, 0f),
                                )
                                onDragProgress?.invoke(offsetX.value, isUnlocked)
                            }
                        },
                    )
                },
        ) {
            content(shape)
        }
    }
}

@Composable
private fun SwipeActionButton(
    onClick: () -> Unit,
    containerColor: Color,
    alpha: () -> Float,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.85f else 1f, spring(0.6f, 300f), label = "button_scale")
    val pressAlpha by animateFloatAsState(if (isPressed) 0.7f else 1f, spring(0.6f, 300f), label = "button_alpha")
    val latestAlpha = rememberUpdatedState(alpha)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        tonalElevation = 4.dp,
        interactionSource = interactionSource,
        modifier = Modifier.size(44.dp).graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = latestAlpha.value() * pressAlpha
        },
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}

/** Neighbor drag from Android `SwipeNeighborState`. Adjacent rows follow at 35% and 12%. */
@Stable
class LastChatSwipeNeighborState(private val detachThreshold: Float) {
    private var activeKey by mutableStateOf<Any?>(null)
    private var offset by mutableFloatStateOf(0f)
    private var detached by mutableStateOf(false)

    fun update(key: Any, value: Float, unlocked: Boolean) {
        if (key != activeKey) detached = false
        activeKey = key
        offset = value
        if (unlocked || abs(value) >= detachThreshold) detached = true
    }

    fun end(key: Any) {
        if (activeKey == key) {
            activeKey = null
            offset = 0f
            detached = false
        }
    }

    fun <T> offsetFor(index: Int, items: List<T>, key: (T) -> Any): Float {
        val active = activeKey ?: return 0f
        if (detached) return 0f
        val anchorIndex = items.indexOfFirst { key(it) == active }
        if (anchorIndex < 0) return 0f
        return when (abs(index - anchorIndex)) {
            1 -> offset * 0.35f
            2 -> offset * 0.12f
            else -> 0f
        }
    }
}

@Composable
fun rememberLastChatSwipeNeighborState(): LastChatSwipeNeighborState {
    val threshold = with(LocalDensity.current) { 35.dp.toPx() }
    return remember(threshold) { LastChatSwipeNeighborState(threshold) }
}
