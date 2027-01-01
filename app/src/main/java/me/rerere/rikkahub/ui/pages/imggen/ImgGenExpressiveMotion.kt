package me.rerere.rikkahub.ui.pages.imggen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.toPath
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import me.rerere.ai.ui.ImageAspectRatio
import me.rerere.rikkahub.R
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

internal object ImgGenMotion {
    fun <T> spatialFast() = spring<T>(dampingRatio = 0.6f, stiffness = 800f)
    fun <T> spatial() = spring<T>(dampingRatio = 0.78f, stiffness = 360f)
    fun <T> spatialSlow() = spring<T>(dampingRatio = 0.82f, stiffness = 200f)
    fun <T> effects() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1200f)
}

@Immutable
internal class SmoothSquircleShape(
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
        density: Density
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
        // Vertex order of RoundedPolygon.rectangle: bottom-right, bottom-left, top-left, top-right.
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

internal fun ImageAspectRatio.ratioFloat(): Float = when (this) {
    ImageAspectRatio.SQUARE -> 1f
    ImageAspectRatio.LANDSCAPE -> 16f / 9f
    ImageAspectRatio.PORTRAIT -> 9f / 16f
}

/**
 * Centerpiece morphing generation card combining a shimmering blue dot-matrix wave,
 * soft organic ambient mesh, smooth aspect-ratio morphing, phase status captions,
 * percentage pill badge, and inline cancel control.
 */
@Composable
internal fun MorphingDotMatrixCard(
    prompt: String,
    aspectRatio: ImageAspectRatio,
    count: Int,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val animatedRatio by animateFloatAsState(
        targetValue = aspectRatio.ratioFloat(),
        animationSpec = ImgGenMotion.spatialSlow(),
        label = "morph_card_aspect_ratio"
    )

    val phaseResIds = remember {
        listOf(
            R.string.imggen_phase_sketching,
            R.string.imggen_phase_composing,
            R.string.imggen_phase_refining,
            R.string.imggen_phase_finishing,
        )
    }
    var phaseIndex by remember { mutableIntStateOf(0) }
    var progressPercent by remember { mutableFloatStateOf(4f) }

    LaunchedEffect(Unit) {
        val startMs = System.currentTimeMillis()
        while (true) {
            val elapsedSec = (System.currentTimeMillis() - startMs) / 1000f
            // Smooth asymptotic progress that approaches 96% without jumping backward.
            progressPercent = (96f * (1f - (0.86f).pow(elapsedSec * 1.4f))).coerceIn(4f, 96f)
            phaseIndex = when {
                progressPercent < 28f -> 0
                progressPercent < 55f -> 1
                progressPercent < 82f -> 2
                else -> 3
            }
            delay(180L)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "dot_matrix_wave")
    val waveTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mesh_drift"
    )

    val cardShape = remember { SmoothSquircleShape(32.dp) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(animatedRatio.coerceIn(0.6f, 1.9f)),
        shape = cardShape,
        color = Color(0xFF05070C),
        tonalElevation = 2.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Soft morphing dot-matrix + ambient blue mesh glow
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Two drifting ambient blue lobes for a subtle ChatGPT-style soft morphing haze
                val lobe1Center = Offset(
                    x = w * (0.28f + 0.44f * drift),
                    y = h * (0.32f + 0.25f * sin(waveTime))
                )
                val lobe2Center = Offset(
                    x = w * (0.72f - 0.36f * drift),
                    y = h * (0.68f - 0.24f * cos(waveTime))
                )
                val lobeRadius = maxOf(w, h) * 0.62f

                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.20f),
                            accent.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = lobe1Center,
                        radius = lobeRadius
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = lobe2Center,
                        radius = lobeRadius * 0.88f
                    )
                )

                // Travelling halftone dot-matrix wave
                val spacing = (minOf(w, h) / 17f).coerceIn(13.dp.toPx(), 24.dp.toPx())
                val cols = (w / spacing).toInt().coerceAtLeast(6)
                val rows = (h / spacing).toInt().coerceAtLeast(6)
                val offsetX = (w - (cols - 1) * spacing) / 2f
                val offsetY = (h - (rows - 1) * spacing) / 2f
                val maxDotRadius = spacing * 0.24f
                val centerX = w / 2f
                val centerY = h / 2f
                val maxDist = hypot(centerX, centerY).coerceAtLeast(1f)

                for (row in 0 until rows) {
                    val y = offsetY + row * spacing
                    for (col in 0 until cols) {
                        val x = offsetX + col * spacing
                        val normDist = hypot(x - centerX, y - centerY) / maxDist

                        // Radial falloff keeps the silhouette softly rounded like a lens
                        val edgeFade = (1f - normDist * 1.12f).coerceIn(0f, 1f)
                        if (edgeFade <= 0.03f) continue

                        val nx = x / w
                        val ny = y / h
                        val waveA = sin(normDist * 7.5f - waveTime * 2f) * 0.5f + 0.5f
                        val waveB = sin((nx + ny) * 5.2f + waveTime) * 0.5f + 0.5f
                        val energy = (waveA * 0.65f + waveB * 0.35f)

                        val radius = maxDotRadius * (0.28f + 0.72f * energy) * (0.45f + 0.55f * edgeFade)
                        val alpha = (0.10f + 0.72f * energy) * edgeFade

                        val dotColor = if (energy > 0.86f && edgeFade > 0.45f) {
                            // Subtle bright crest sparkle using same hue family
                            accent.copy(alpha = (alpha * 1.15f).coerceAtMost(0.95f))
                        } else {
                            accent.copy(alpha = alpha)
                        }

                        drawCircle(
                            color = dotColor,
                            radius = radius,
                            center = Offset(x, y)
                        )
                    }
                }
            }

            // Top header: morphing phase caption + batch count badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = phaseResIds[phaseIndex],
                    transitionSpec = {
                        fadeIn(ImgGenMotion.effects()) togetherWith fadeOut(ImgGenMotion.effects())
                    },
                    label = "phase_caption"
                ) { resId ->
                    Text(
                        text = stringResource(resId),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }

                if (count > 1) {
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "${count}×",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Bottom bar: prompt snippet, progress percentage pill, and inline cancel button
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "${progressPercent.toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.size(32.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.imggen_page_cancel),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Displays a batch of 1–4 generated images in a playfully tilted collage/fan layout.
 * Pressing a tile straightens and squishes it; tapping opens it in the full-screen preview.
 */
@Composable
internal fun TiltedBatchStack(
    batch: GenerationBatch,
    onImageClick: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val images = batch.images
    if (images.isEmpty()) return

    val animatedRatio by animateFloatAsState(
        targetValue = batch.aspectRatio.ratioFloat(),
        animationSpec = ImgGenMotion.spatial(),
        label = "batch_ratio"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (images.size) {
            1 -> {
                TiltedImageTile(
                    image = images[0],
                    targetRotation = remember(batch.id) {
                        if (batch.id.hashCode() % 2 == 0) -1.6f else 1.6f
                    },
                    aspectRatio = animatedRatio,
                    cornerRadius = 28.dp,
                    onClick = { onImageClick(0) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                )
            }

            2 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TiltedImageTile(
                        image = images[0],
                        targetRotation = -3.2f,
                        aspectRatio = animatedRatio.coerceIn(0.65f, 1.35f),
                        cornerRadius = 24.dp,
                        onClick = { onImageClick(0) },
                        modifier = Modifier
                            .weight(1f)
                            .zIndex(1f)
                    )
                    TiltedImageTile(
                        image = images[1],
                        targetRotation = 3.0f,
                        aspectRatio = animatedRatio.coerceIn(0.65f, 1.35f),
                        cornerRadius = 24.dp,
                        onClick = { onImageClick(1) },
                        modifier = Modifier
                            .weight(1f)
                            .zIndex(0f)
                    )
                }
            }

            3 -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TiltedImageTile(
                        image = images[0],
                        targetRotation = -1.4f,
                        aspectRatio = animatedRatio.coerceIn(1.0f, 1.8f),
                        cornerRadius = 26.dp,
                        onClick = { onImageClick(0) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(1f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TiltedImageTile(
                            image = images[1],
                            targetRotation = -3.6f,
                            aspectRatio = animatedRatio.coerceIn(0.7f, 1.4f),
                            cornerRadius = 22.dp,
                            onClick = { onImageClick(1) },
                            modifier = Modifier.weight(1f)
                        )
                        TiltedImageTile(
                            image = images[2],
                            targetRotation = 3.4f,
                            aspectRatio = animatedRatio.coerceIn(0.7f, 1.4f),
                            cornerRadius = 22.dp,
                            onClick = { onImageClick(2) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            else -> {
                val tilts = remember { listOf(-3.8f, 3.2f, 2.8f, -3.5f) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TiltedImageTile(
                            image = images[0],
                            targetRotation = tilts[0],
                            aspectRatio = animatedRatio.coerceIn(0.72f, 1.45f),
                            cornerRadius = 22.dp,
                            onClick = { onImageClick(0) },
                            modifier = Modifier.weight(1f)
                        )
                        TiltedImageTile(
                            image = images[1],
                            targetRotation = tilts[1],
                            aspectRatio = animatedRatio.coerceIn(0.72f, 1.45f),
                            cornerRadius = 22.dp,
                            onClick = { onImageClick(1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TiltedImageTile(
                            image = images[2],
                            targetRotation = tilts[2],
                            aspectRatio = animatedRatio.coerceIn(0.72f, 1.45f),
                            cornerRadius = 22.dp,
                            onClick = { onImageClick(2) },
                            modifier = Modifier.weight(1f)
                        )
                        TiltedImageTile(
                            image = images[3],
                            targetRotation = tilts[3],
                            aspectRatio = animatedRatio.coerceIn(0.72f, 1.45f),
                            cornerRadius = 22.dp,
                            onClick = { onImageClick(3) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Subtle tonal caption row below the batch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = batch.prompt,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            if (images.size > 1) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${images.size}×",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TiltedImageTile(
    image: GeneratedImage,
    targetRotation: Float,
    aspectRatio: Float,
    cornerRadius: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = ImgGenMotion.spatialFast(),
        label = "tile_scale"
    )
    val rotation by animateFloatAsState(
        targetValue = if (isPressed) 0f else targetRotation,
        animationSpec = ImgGenMotion.spatial(),
        label = "tile_rotation"
    )
    val shape = remember(cornerRadius) { SmoothSquircleShape(cornerRadius) }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rotation
            }
            .aspectRatio(aspectRatio)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 4.dp
    ) {
        AsyncImage(
            model = File(image.filePath),
            contentDescription = image.prompt,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
internal fun FailedBatchCard(
    batch: GenerationBatch,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SmoothSquircleShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = batch.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = batch.error ?: stringResource(R.string.imggen_batch_failed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onRetry) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.imggen_batch_retry),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.imggen_page_cancel),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun ActiveBatchPill(
    activeCount: Int,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val infinite = rememberInfiniteTransition(label = "active_pill_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(percent = 50),
        color = accent.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = pulse))
            )
            Text(
                text = stringResource(R.string.imggen_active_batches, activeCount),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
        }
    }
}
