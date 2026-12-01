package me.rerere.rikkahub.ui.components.a2ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy
import me.rerere.rikkahub.ui.theme.AppShapes
import me.rerere.rikkahub.ui.theme.LocalExtendColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

internal data class A2uiChartDatum(
    val label: String,
    val value: Double,
    val colorName: String? = null,
)

internal data class A2uiChartSeries(
    val name: String,
    val values: List<Double>,
    val colorName: String? = null,
)

/**
 * Native Jetpack Compose Canvas chart suite for LastChat A2UI:
 * supports `bar`, `line`, `area`, `pie`, `donut`, and `sparkline` with smooth draw-in animation,
 * interactive touch scrubbing, floating value readout pill, and `HapticPattern.Tick` per point.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun A2uiChartView(
    chartType: String,
    title: String?,
    subtitle: String?,
    prefix: String,
    unit: String,
    labels: List<String>,
    data: List<A2uiChartDatum>,
    series: List<A2uiChartSeries>,
    height: Dp = 188.dp,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val extend = LocalExtendColors.current
    val palette = rememberA2uiChartPalette()
    val haptics = rememberPremiumHaptics()
    val reduceMotion = LocalMotionPolicy.current.reduceMotion

    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(chartType, data, series, reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        }
    }

    val normalizedType = chartType.trim().lowercase()
    val effectiveSeries = remember(series, data) {
        if (series.isNotEmpty()) {
            series
        } else if (data.isNotEmpty()) {
            listOf(A2uiChartSeries(name = title.orEmpty(), values = data.map { it.value }))
        } else {
            emptyList()
        }
    }
    val effectiveLabels = remember(labels, data, effectiveSeries) {
        when {
            labels.isNotEmpty() -> labels
            data.isNotEmpty() -> data.map { it.label }
            effectiveSeries.isNotEmpty() -> effectiveSeries.first().values.indices.map { "${it + 1}" }
            else -> emptyList()
        }
    }

    var selectedIndex by remember(chartType, data, series) { mutableIntStateOf(-1) }

    val cardRadius = concentricChildRadius(fallback = 16.dp)
    val innerWellRadius = (cardRadius - 8.dp).coerceAtLeast(8.dp)

    Surface(
        shape = RoundedCornerShape(cardRadius),
        color = scheme.surfaceContainerHigh,
        border = lastChatSoftBorder(scheme, alpha = 0.55f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!title.isNullOrBlank() || !subtitle.isNullOrBlank() || selectedIndex >= 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (!title.isNullOrBlank()) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Active scrubbed readout pill
                    if (selectedIndex >= 0) {
                        val activeLabel = effectiveLabels.getOrNull(selectedIndex).orEmpty()
                        val activeVal = when {
                            normalizedType == "pie" || normalizedType == "donut" ->
                                data.getOrNull(selectedIndex)?.value
                            else -> effectiveSeries.firstOrNull()?.values?.getOrNull(selectedIndex)
                        }
                        if (activeVal != null) {
                            Surface(
                                shape = AppShapes.ButtonPill,
                                color = scheme.primary.copy(alpha = 0.14f),
                                border = lastChatSelectedBorder(scheme),
                            ) {
                                Text(
                                    text = buildString {
                                        if (activeLabel.isNotBlank()) append("$activeLabel · ")
                                        append(formatChartNumber(activeVal, prefix, unit))
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = scheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (normalizedType == "pie" || normalizedType == "donut") {
                val pieItems = if (data.isNotEmpty()) {
                    data
                } else {
                    effectiveLabels.mapIndexed { idx, lbl ->
                        A2uiChartDatum(lbl, effectiveSeries.firstOrNull()?.values?.getOrNull(idx) ?: 0.0)
                    }
                }
                A2uiDonutChartContent(
                    items = pieItems,
                    isDonut = normalizedType != "pie",
                    progress = progress.value,
                    selectedIndex = selectedIndex,
                    onSelect = { idx ->
                        if (idx != selectedIndex) {
                            haptics.perform(HapticPattern.Tick)
                            selectedIndex = idx
                        }
                    },
                    prefix = prefix,
                    unit = unit,
                    palette = palette,
                    wellRadius = innerWellRadius,
                )
            } else if (normalizedType == "sparkline") {
                val values = effectiveSeries.firstOrNull()?.values.orEmpty()
                A2uiSparklineCanvas(
                    values = values,
                    color = resolveNamedChartColor(effectiveSeries.firstOrNull()?.colorName, palette, 0, scheme, extend),
                    progress = progress.value,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                )
            } else {
                val isBar = normalizedType == "bar"
                val isArea = normalizedType == "area"
                val pointCount = max(effectiveLabels.size, effectiveSeries.maxOfOrNull { it.values.size } ?: 0)
                if (pointCount == 0) {
                    Text(
                        text = "No chart data",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(innerWellRadius))
                            .background(scheme.surfaceContainerLow)
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                    ) {
                        val gridColor = scheme.outlineVariant.copy(alpha = 0.35f)
                        val guideColor = scheme.primary.copy(alpha = 0.45f)
                        val seriesColors = effectiveSeries.mapIndexed { sIdx, s ->
                            resolveNamedChartColor(s.colorName, palette, sIdx, scheme, extend)
                        }
                        val barItemColors = data.mapIndexed { idx, d ->
                            if (d.colorName != null) {
                                resolveNamedChartColor(d.colorName, palette, idx, scheme, extend)
                            } else {
                                scheme.primary
                            }
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(height)
                                .pointerInput(pointCount) {
                                    detectTapGestures { offset ->
                                        val idx = ((offset.x / size.width.coerceAtLeast(1)) * pointCount)
                                            .toInt()
                                            .coerceIn(0, pointCount - 1)
                                        haptics.perform(HapticPattern.Tick)
                                        selectedIndex = if (selectedIndex == idx) -1 else idx
                                    }
                                }
                                .pointerInput(pointCount) {
                                    detectHorizontalDragGestures(
                                        onHorizontalDrag = { change, _ ->
                                            val idx = ((change.position.x / size.width.coerceAtLeast(1)) * pointCount)
                                                .toInt()
                                                .coerceIn(0, pointCount - 1)
                                            if (idx != selectedIndex) {
                                                haptics.perform(HapticPattern.Tick)
                                                selectedIndex = idx
                                            }
                                        },
                                    )
                                },
                        ) {
                            val allValues = effectiveSeries.flatMap { it.values }
                            val rawMin = allValues.minOrNull() ?: 0.0
                            val rawMax = allValues.maxOrNull() ?: 1.0
                            val minVal = if (isBar) min(0.0, rawMin) else rawMin
                            val maxVal = if (rawMax == minVal) minVal + 1.0 else rawMax
                            val span = maxVal - minVal

                            val topPad = 10.dp.toPx()
                            val bottomPad = 6.dp.toPx()
                            val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                            // Subtle horizontal gridlines
                            for (step in 0..3) {
                                val y = topPad + plotHeight * (step / 3f)
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx(),
                                )
                            }

                            if (isBar) {
                                val slotW = size.width / pointCount.toFloat()
                                val seriesCount = effectiveSeries.size.coerceAtLeast(1)
                                val groupW = slotW * 0.68f
                                val barW = (groupW / seriesCount).coerceAtLeast(4.dp.toPx())
                                val corner = (barW * 0.35f).coerceAtMost(8.dp.toPx())

                                for (i in 0 until pointCount) {
                                    val groupStart = i * slotW + (slotW - groupW) / 2f
                                    for (sIdx in effectiveSeries.indices) {
                                        val v = effectiveSeries[sIdx].values.getOrNull(i) ?: 0.0
                                        val ratio = ((v - minVal) / span).toFloat().coerceIn(0f, 1f) * progress.value
                                        val barH = (plotHeight * ratio).coerceAtLeast(3.dp.toPx())
                                        val x = groupStart + sIdx * barW + (if (seriesCount > 1) 1.dp.toPx() else 0f)
                                        val y = topPad + (plotHeight - barH)
                                        val baseColor = if (seriesCount == 1 && barItemColors.size == pointCount) {
                                            barItemColors[i]
                                        } else {
                                            seriesColors[sIdx]
                                        }
                                        val drawColor = if (selectedIndex < 0 || selectedIndex == i) {
                                            baseColor
                                        } else {
                                            baseColor.copy(alpha = 0.35f)
                                        }
                                        drawRoundRect(
                                            color = drawColor,
                                            topLeft = Offset(x, y),
                                            size = Size((barW - if (seriesCount > 1) 2.dp.toPx() else 0f).coerceAtLeast(2f), barH),
                                            cornerRadius = CornerRadius(corner, corner),
                                        )
                                    }
                                }
                            } else {
                                val stepX = if (pointCount > 1) size.width / (pointCount - 1).toFloat() else 0f
                                effectiveSeries.forEachIndexed { sIdx, s ->
                                    val color = seriesColors[sIdx]
                                    val pts = s.values.mapIndexed { idx, v ->
                                        val x = if (pointCount == 1) size.width / 2f else idx * stepX
                                        val ratio = ((v - minVal) / span).toFloat().coerceIn(0f, 1f)
                                        val y = topPad + plotHeight * (1f - ratio * progress.value)
                                        Offset(x, y)
                                    }
                                    if (pts.isEmpty()) return@forEachIndexed

                                    val linePath = buildSmoothCurvePath(pts)
                                    if (isArea && pts.size > 1) {
                                        val fillPath = Path().apply {
                                            addPath(linePath)
                                            lineTo(pts.last().x, topPad + plotHeight)
                                            lineTo(pts.first().x, topPad + plotHeight)
                                            close()
                                        }
                                        drawPath(
                                            path = fillPath,
                                            brush = Brush.verticalGradient(
                                                colors = listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0.02f)),
                                                startY = topPad,
                                                endY = topPad + plotHeight,
                                            ),
                                        )
                                    }
                                    drawPath(
                                        path = linePath,
                                        color = color,
                                        style = Stroke(
                                            width = 2.5.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round,
                                        ),
                                    )
                                    pts.forEachIndexed { idx, pt ->
                                        val active = idx == selectedIndex
                                        if (active || pts.size <= 8) {
                                            drawCircle(
                                                color = scheme.surfaceContainerLow,
                                                radius = if (active) 6.dp.toPx() else 3.5.dp.toPx(),
                                                center = pt,
                                            )
                                            drawCircle(
                                                color = color,
                                                radius = if (active) 4.dp.toPx() else 2.2.dp.toPx(),
                                                center = pt,
                                            )
                                        }
                                    }
                                }
                                if (selectedIndex in 0 until pointCount && pointCount > 1) {
                                    val gx = selectedIndex * stepX
                                    drawLine(
                                        color = guideColor,
                                        start = Offset(gx, topPad),
                                        end = Offset(gx, topPad + plotHeight),
                                        strokeWidth = 1.2.dp.toPx(),
                                    )
                                }
                            }
                        }
                    }

                    // X-axis labels (intelligently thinned for mobile width)
                    if (effectiveLabels.isNotEmpty()) {
                        val stride = when {
                            effectiveLabels.size <= 6 -> 1
                            effectiveLabels.size <= 12 -> 2
                            else -> (effectiveLabels.size / 5).coerceAtLeast(2)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            effectiveLabels.forEachIndexed { idx, label ->
                                if (idx % stride == 0 || idx == effectiveLabels.lastIndex) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (idx == selectedIndex) scheme.primary else scheme.onSurfaceVariant,
                                        fontWeight = if (idx == selectedIndex) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // Multi-series legend
                    if (effectiveSeries.size > 1) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            effectiveSeries.forEachIndexed { sIdx, s ->
                                val c = resolveNamedChartColor(s.colorName, palette, sIdx, scheme, extend)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                    )
                                    Text(
                                        text = s.name.ifBlank { "Series ${sIdx + 1}" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun A2uiDonutChartContent(
    items: List<A2uiChartDatum>,
    isDonut: Boolean,
    progress: Float,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    prefix: String,
    unit: String,
    palette: List<Color>,
    wellRadius: Dp,
) {
    val scheme = MaterialTheme.colorScheme
    val extend = LocalExtendColors.current
    val total = items.sumOf { it.value.coerceAtLeast(0.0) }.takeIf { it > 0.0 } ?: 1.0
    val colors = items.mapIndexed { idx, item ->
        resolveNamedChartColor(item.colorName, palette, idx, scheme, extend)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(wellRadius))
            .background(scheme.surfaceContainerLow)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(124.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .size(124.dp)
                    .pointerInput(items) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            if (sqrt(dx * dx + dy * dy) < size.width * 0.15f) return@detectTapGestures
                            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 90.0
                            if (angle < 0) angle += 360.0
                            var accum = 0.0
                            items.forEachIndexed { idx, item ->
                                val sweep = (item.value.coerceAtLeast(0.0) / total) * 360.0
                                if (angle >= accum && angle < accum + sweep) {
                                    onSelect(idx)
                                    return@detectTapGestures
                                }
                                accum += sweep
                            }
                        }
                    },
            ) {
                val strokePx = if (isDonut) 18.dp.toPx() else size.minDimension / 2f
                val inset = if (isDonut) strokePx / 2f + 4.dp.toPx() else 4.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                var startAngle = -90f
                val gapDeg = if (items.size > 1 && isDonut) 3f else 0f

                items.forEachIndexed { idx, item ->
                    val sweep = ((item.value.coerceAtLeast(0.0) / total) * 360.0).toFloat() * progress
                    val adjustedSweep = (sweep - gapDeg).coerceAtLeast(0.5f)
                    val isSelected = selectedIndex == idx
                    val c = if (selectedIndex < 0 || isSelected) colors[idx] else colors[idx].copy(alpha = 0.35f)
                    if (isDonut) {
                        drawArc(
                            color = c,
                            startAngle = startAngle,
                            sweepAngle = adjustedSweep,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(
                                width = if (isSelected) strokePx + 3.dp.toPx() else strokePx,
                                cap = StrokeCap.Round,
                            ),
                        )
                    } else {
                        drawArc(
                            color = c,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                        )
                    }
                    startAngle += sweep
                }
            }

            if (isDonut) {
                val activeItem = items.getOrNull(selectedIndex)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (activeItem != null) {
                            "${((activeItem.value / total) * 100.0).roundToInt()}%"
                        } else {
                            formatChartNumber(total, prefix, unit)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = activeItem?.label ?: "Total",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items.take(6).forEachIndexed { idx, item ->
                val pct = ((item.value.coerceAtLeast(0.0) / total) * 100.0).roundToInt()
                val active = idx == selectedIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) scheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                        .pointerInput(idx) {
                            detectTapGestures { onSelect(idx) }
                        }
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(colors[idx])
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (active) scheme.primary else scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun A2uiSparklineCanvas(
    values: List<Double>,
    color: Color,
    progress: Float = 1f,
    modifier: Modifier = Modifier,
) {
    if (values.size < 2) return
    Canvas(modifier = modifier) {
        val minVal = values.minOrNull() ?: 0.0
        val maxVal = values.maxOrNull() ?: 1.0
        val span = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0
        val pad = 4.dp.toPx()
        val h = (size.height - pad * 2).coerceAtLeast(1f)
        val stepX = size.width / (values.size - 1).toFloat()
        val pts = values.mapIndexed { idx, v ->
            val ratio = ((v - minVal) / span).toFloat().coerceIn(0f, 1f)
            Offset(idx * stepX, pad + h * (1f - ratio * progress))
        }
        val path = buildSmoothCurvePath(pts)
        val fill = Path().apply {
            addPath(path)
            lineTo(pts.last().x, size.height)
            lineTo(pts.first().x, size.height)
            close()
        }
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.24f), Color.Transparent),
            ),
        )
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(color = color, radius = 3.dp.toPx(), center = pts.last())
    }
}

/**
 * Animated LastChat ProgressRing / Semicircular Gauge component.
 */
@Composable
internal fun A2uiProgressRingView(
    value: Double,
    maxValue: Double,
    label: String?,
    centerText: String?,
    subtitle: String?,
    tone: String?,
    semiCircle: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val toneColors = rememberA2uiToneColors(tone ?: "primary")
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val fraction = if (maxValue > 0.0) (value / maxValue).toFloat().coerceIn(0f, 1f) else 0f

    val anim = remember { Animatable(if (reduceMotion) fraction else 0f) }
    LaunchedEffect(fraction, reduceMotion) {
        if (reduceMotion) anim.snapTo(fraction)
        else anim.animateTo(fraction, animationSpec = tween(550, easing = FastOutSlowInEasing))
    }

    val cardRadius = concentricChildRadius(fallback = 16.dp)
    Surface(
        shape = RoundedCornerShape(cardRadius),
        color = scheme.surfaceContainerHigh,
        border = lastChatSoftBorder(scheme, alpha = 0.55f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.size(if (semiCircle) 92.dp else 76.dp, if (semiCircle) 64.dp else 76.dp),
                contentAlignment = if (semiCircle) Alignment.BottomCenter else Alignment.Center,
            ) {
                val trackColor = scheme.surfaceContainerHighest
                Canvas(modifier = Modifier.matchParentSize()) {
                    val stroke = 9.dp.toPx()
                    val inset = stroke / 2f + 2.dp.toPx()
                    val arcSize = if (semiCircle) {
                        Size(size.width - inset * 2, (size.width - inset * 2))
                    } else {
                        Size(size.width - inset * 2, size.height - inset * 2)
                    }
                    val startAngle = if (semiCircle) 180f else -90f
                    val totalSweep = if (semiCircle) 180f else 360f
                    drawArc(
                        color = trackColor,
                        startAngle = startAngle,
                        sweepAngle = totalSweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = toneColors.accent,
                        startAngle = startAngle,
                        sweepAngle = totalSweep * anim.value,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                Text(
                    text = centerText?.takeIf { it.isNotBlank() } ?: "${(fraction * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                    modifier = if (semiCircle) Modifier.padding(bottom = 4.dp) else Modifier,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (!label.isNullOrBlank()) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface,
                    )
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun buildSmoothCurvePath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    if (points.size == 1) return path
    for (i in 0 until points.lastIndex) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val midX = (p0.x + p1.x) / 2f
        path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
    }
    return path
}

private fun formatChartNumber(value: Double, prefix: String, unit: String): String {
    val formatted = if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format("%.1f", value)
    }
    return buildString {
        if (prefix.isNotBlank()) append(prefix)
        append(formatted)
        if (unit.isNotBlank()) {
            if (!unit.startsWith("%")) append(" ")
            append(unit)
        }
    }
}
