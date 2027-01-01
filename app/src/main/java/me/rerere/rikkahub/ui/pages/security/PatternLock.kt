package me.rerere.rikkahub.ui.pages.security

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.time.Duration.Companion.milliseconds

/**
 * Represents a single dot in the pattern grid.
 */
data class PatternDot(
    val id: Int,
    val offset: Offset,
    val size: Animatable<Float, AnimationVector1D>,
)

interface PatternLockCallback {
    fun onStart(dot: PatternDot)
    fun onDotConnected(dot: PatternDot)
    fun onResult(result: List<PatternDot>)
}

/**
 * Pixel-accurate port of AppLock's PatternLock composable with collinear intermediate dot snapping
 * and dot pulse animations.
 */
@Composable
fun PatternLock(
    modifier: Modifier = Modifier,
    dimension: Int = 3,
    sensitivity: Float = 50f,
    dotsColor: Color = Color.Gray,
    dotsSize: Float = 20f,
    linesColor: Color = Color.Black,
    linesStroke: Float = 8f,
    animationDuration: Int = 200,
    animationDelay: Long = 100,
    callback: PatternLockCallback,
) {
    val scope = rememberCoroutineScope()
    val connectedDots = remember { mutableStateListOf<PatternDot>() }
    val currentDotState = remember { mutableStateOf<PatternDot?>(null) }
    val previewEnd = remember { mutableStateOf(Offset.Unspecified) }
    var canvasSize by remember { mutableStateOf(Size.Zero) }

    val dots = remember(dimension, dotsSize, canvasSize) {
        if (canvasSize == Size.Zero) emptyList() else buildList {
            val cellW = canvasSize.width / (dimension + 1)
            val cellH = canvasSize.height / (dimension + 1)
            for (c in 0 until dimension) {
                for (r in 0 until dimension) {
                    add(
                        PatternDot(
                            id = this.size + 1,
                            offset = Offset((c + 1) * cellW, (r + 1) * cellH),
                            size = Animatable(dotsSize),
                        )
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { canvasSize = it.toSize() }
            .pointerInput(dots) {
                awaitPointerEventScope {
                    var currentDot: PatternDot? = null
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.isEmpty()) continue
                        val change = event.changes.first()
                        val pos = change.position

                        if (change.pressed) {
                            val hitDot = dots.find { dot ->
                                (dot.offset - pos).getDistance() <= sensitivity
                            }

                            if (hitDot != null && !connectedDots.any { it.id == hitDot.id }) {
                                if (currentDot == null) {
                                    connectedDots.add(hitDot)
                                    callback.onStart(hitDot)
                                } else {
                                    val intermediates = findIntermediateDots(
                                        from = currentDot,
                                        to = hitDot,
                                        allDots = dots,
                                        selectedIds = connectedDots.map { it.id }.toSet(),
                                    )
                                    intermediates.forEach { interDot ->
                                        connectedDots.add(interDot)
                                        callback.onDotConnected(interDot)
                                        animateDot(
                                            scope = scope,
                                            dot = interDot,
                                            baseSize = dotsSize,
                                            duration = animationDuration,
                                            delayTime = animationDelay,
                                        )
                                    }
                                    connectedDots.add(hitDot)
                                    callback.onDotConnected(hitDot)
                                }
                                animateDot(
                                    scope = scope,
                                    dot = hitDot,
                                    baseSize = dotsSize,
                                    duration = animationDuration,
                                    delayTime = animationDelay,
                                )
                                currentDot = hitDot
                            }
                            currentDotState.value = currentDot
                            previewEnd.value = pos
                        } else if (currentDot != null) {
                            callback.onResult(connectedDots.toList())
                            connectedDots.clear()
                            currentDotState.value = null
                            currentDot = null
                            previewEnd.value = Offset.Unspecified
                        }
                        change.consume()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val connectedList = connectedDots.toList()

            // Draw established lines between consecutively selected dots
            for (i in 0 until connectedList.size - 1) {
                drawLine(
                    color = linesColor,
                    start = connectedList[i].offset,
                    end = connectedList[i + 1].offset,
                    strokeWidth = linesStroke,
                    cap = StrokeCap.Round,
                )
            }

            // Draw active preview line
            val lastConnected = currentDotState.value
            if (lastConnected != null && previewEnd.value != Offset.Unspecified) {
                drawLine(
                    color = linesColor,
                    start = lastConnected.offset,
                    end = previewEnd.value,
                    strokeWidth = linesStroke,
                    cap = StrokeCap.Round,
                )
            }

            // Draw all dots
            dots.forEach { dot ->
                drawCircle(
                    color = dotsColor,
                    radius = dot.size.value,
                    center = dot.offset,
                )
            }
        }
    }
}

private fun animateDot(
    scope: CoroutineScope,
    dot: PatternDot,
    baseSize: Float,
    duration: Int,
    delayTime: Long,
) {
    scope.launch {
        dot.size.animateTo(baseSize * 1.8f, tween(duration))
        delay(delayTime.milliseconds)
        dot.size.animateTo(baseSize, tween(duration))
    }
}

private fun findIntermediateDots(
    from: PatternDot,
    to: PatternDot,
    allDots: List<PatternDot>,
    selectedIds: Set<Int>,
): List<PatternDot> {
    val intermediates = mutableListOf<PatternDot>()
    val dx = to.offset.x - from.offset.x
    val dy = to.offset.y - from.offset.y

    for (candidate in allDots) {
        if (candidate.id in selectedIds || candidate.id == from.id || candidate.id == to.id) continue

        val cross = (candidate.offset.x - from.offset.x) * dy - dx * (candidate.offset.y - from.offset.y)
        if (abs(cross) > 1.0f) continue

        val inX = candidate.offset.x in min(from.offset.x, to.offset.x)..max(from.offset.x, to.offset.x)
        val inY = candidate.offset.y in min(from.offset.y, to.offset.y)..max(from.offset.y, to.offset.y)

        if (inX && inY) {
            intermediates.add(candidate)
        }
    }
    return intermediates.sortedBy { (it.offset - from.offset).getDistance() }
}
