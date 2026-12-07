package me.rerere.rikkahub.ui.components.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import me.rerere.common.http.urlPartsOrNull
import me.rerere.rikkahub.ui.context.LocalChatAnimationsEnabled
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy

internal const val MAX_SEARCH_FAVICON_COUNT = 3
internal const val SEARCH_FAVICON_RIPPLE_DURATION_MS = 440

internal fun normalizedFaviconHost(url: String): String? {
    return url.urlPartsOrNull()
        ?.host
        ?.lowercase()
        ?.removePrefix("www.")
        ?.takeIf { it.isNotBlank() }
}

internal fun distinctFaviconUrls(
    urls: Iterable<String>,
    limit: Int = MAX_SEARCH_FAVICON_COUNT,
): List<String> {
    if (limit <= 0) return emptyList()
    val seenHosts = HashSet<String>(limit)
    val result = ArrayList<String>(limit)
    for (url in urls) {
        val host = normalizedFaviconHost(url) ?: continue
        if (seenHosts.add(host)) {
            result.add(url)
            if (result.size >= limit) break
        }
    }
    return result
}

internal fun faviconHostSignature(
    urls: List<String>,
    limit: Int = MAX_SEARCH_FAVICON_COUNT,
): List<String> {
    return distinctFaviconUrls(urls, limit).mapNotNull(::normalizedFaviconHost)
}

internal data class FaviconRippleFrame(
    val alpha: Float,
    val translationXFraction: Float,
    val translationYFraction: Float,
    val scale: Float,
)

private fun rippleSmoothstep(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun rippleEaseOutCubic(t: Float): Float {
    val inv = 1f - t.coerceIn(0f, 1f)
    return 1f - inv * inv * inv
}

/**
 * Outgoing ripple transform for icon [index] of [count] across a normalized 0..1 clock.
 * Runs over the early portion of the transition so incoming icons can overlap smoothly.
 */
internal fun searchFaviconRippleExit(
    progress: Float,
    index: Int,
    count: Int,
): FaviconRippleFrame {
    val p = progress.coerceIn(0f, 1f)
    if (count <= 0 || index < 0 || index >= count) {
        return FaviconRippleFrame(alpha = 0f, translationXFraction = 0f, translationYFraction = -0.35f, scale = 0.8f)
    }
    val stagger = index * 0.06f
    val window = 0.28f
    val raw = ((p - stagger) / window).coerceIn(0f, 1f)
    val smooth = rippleSmoothstep(0f, 1f, raw)
    return FaviconRippleFrame(
        alpha = 1f - smooth,
        translationXFraction = -0.10f * smooth,
        translationYFraction = -0.35f * smooth,
        scale = 1f - 0.20f * smooth,
    )
}

/**
 * Incoming staggered ripple transform for icon [index] of [count] across a normalized 0..1 clock.
 * Icon 0 leads, followed by icon 1 and icon 2 sliding smoothly from under their predecessor while fading in.
 */
internal fun searchFaviconRippleEnter(
    progress: Float,
    index: Int,
    count: Int,
): FaviconRippleFrame {
    val p = progress.coerceIn(0f, 1f)
    if (count <= 0 || index < 0 || index >= count) {
        return FaviconRippleFrame(alpha = 1f, translationXFraction = 0f, translationYFraction = 0f, scale = 1f)
    }
    val enterStart = 0.12f
    val totalSpan = 1f - enterStart
    val (start, end) = if (count == 1) {
        enterStart to (enterStart + 0.60f)
    } else {
        val window = 0.56f
        val step = ((totalSpan - window) / (count - 1)).coerceAtLeast(0f)
        val s = enterStart + index * step
        s to (s + window).coerceAtMost(1f)
    }
    val raw = ((p - start) / (end - start)).coerceIn(0f, 1f)
    val motion = rippleEaseOutCubic(raw)
    val alpha = rippleSmoothstep(0f, 0.72f, raw)
    return FaviconRippleFrame(
        alpha = alpha,
        translationXFraction = -(1f - motion) * 0.42f,
        translationYFraction = (1f - motion) * 0.30f,
        scale = 0.74f + 0.26f * motion,
    )
}

private enum class FaviconLoadStage {
    Primary,
    Fallback,
    Failed,
}

@Composable
fun Favicon(
    url: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(25),
) {
    val faviconUrl = remember(url) {
        url.urlPartsOrNull()?.host?.let { host ->
            "https://favicone.com/$host"
        }
    }
    val fallbackPainter = rememberVectorPainter(Icons.Rounded.Public)
    AsyncImage(
        model = faviconUrl,
        modifier = modifier
            .size(20.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        placeholder = fallbackPainter,
        error = fallbackPainter,
        fallback = fallbackPainter,
    )
}

@Composable
fun FaviconRow(
    urls: List<String>,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    val displayUrls = remember(urls) {
        distinctFaviconUrls(urls)
    }
    Layout(
        modifier = modifier,
        content = {
            displayUrls.forEachIndexed { index, url ->
                Favicon(
                    url = url,
                    modifier = Modifier
                        .shadow(1.dp, CircleShape)
                        .zIndex(index.toFloat())
                        .size(size),
                    shape = CircleShape,
                )
            }
        }
    ) { measurables, constraints ->
        val placeables = measurables.map { measurable ->
            measurable.measure(constraints)
        }
        val faviconSize = size.roundToPx()
        val overlap = 4.dp.roundToPx()
        val step = faviconSize - overlap

        val width = if (placeables.isEmpty()) {
            0
        } else {
            faviconSize + (placeables.size - 1) * step
        }
        val height = if (placeables.isEmpty()) 0 else placeables.maxOfOrNull { it.height } ?: 0

        layout(width, height) {
            var xPosition = 0
            placeables.forEach { placeable ->
                placeable.placeRelative(x = xPosition, y = 0)
                xPosition += step
            }
        }
    }
}

@Composable
private fun CircularWebsiteFavicon(
    url: String,
    outerSize: Dp,
    ringColor: Color,
    ringWidth: Dp,
    fallbackTint: Color,
    modifier: Modifier = Modifier,
) {
    val host = remember(url) { url.urlPartsOrNull()?.host }
    var stage by remember(host) { mutableStateOf(FaviconLoadStage.Primary) }
    var imageLoaded by remember(host) { mutableStateOf(false) }

    val requestUrl = remember(host, stage) {
        when (stage) {
            FaviconLoadStage.Primary -> host?.let { "https://favicone.com/$it" }
            FaviconLoadStage.Fallback -> host?.let { "https://www.google.com/s2/favicons?domain=$it&sz=64" }
            FaviconLoadStage.Failed -> null
        }
    }
    val innerBackground = if (imageLoaded) {
        Color.White
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val innerSize = (outerSize - ringWidth * 2).coerceAtLeast(8.dp)

    Box(
        modifier = modifier
            .size(outerSize)
            .clip(CircleShape)
            .background(ringColor)
            .padding(ringWidth),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(innerBackground),
            contentAlignment = Alignment.Center,
        ) {
            if (!imageLoaded) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    modifier = Modifier.size((innerSize * 0.68f).coerceAtLeast(10.dp)),
                    tint = fallbackTint,
                )
            }
            if (requestUrl != null) {
                val context = LocalContext.current
                val request = remember(context, requestUrl) {
                    ImageRequest.Builder(context)
                        .data(requestUrl)
                        .crossfade(120)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onSuccess = {
                        imageLoaded = true
                    },
                    onError = {
                        imageLoaded = false
                        stage = when (stage) {
                            FaviconLoadStage.Primary -> FaviconLoadStage.Fallback
                            FaviconLoadStage.Fallback, FaviconLoadStage.Failed -> FaviconLoadStage.Failed
                        }
                    },
                )
            }
        }
    }
}

/**
 * Overlapping circular website favicons tucked slightly under each other (leftmost on top)
 * with a crisp background-colored ring separating each circle.
 */
@Composable
internal fun StackedFavicons(
    urls: List<String>,
    ringColor: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp,
    ringWidth: Dp = 1.5.dp,
    overlap: Dp = 6.dp,
    fallbackTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    testTagPrefix: String? = "search_favicon",
    itemModifier: (index: Int, count: Int) -> Modifier = { _, _ -> Modifier },
) {
    val displayUrls = remember(urls) { distinctFaviconUrls(urls) }
    if (displayUrls.isEmpty()) return

    Layout(
        modifier = modifier.then(
            if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_stack") else Modifier
        ),
        content = {
            displayUrls.forEachIndexed { index, url ->
                CircularWebsiteFavicon(
                    url = url,
                    outerSize = iconSize,
                    ringColor = ringColor,
                    ringWidth = ringWidth,
                    fallbackTint = fallbackTint,
                    modifier = Modifier
                        .zIndex((displayUrls.size - index).toFloat())
                        .then(
                            if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_item_$index")
                            else Modifier
                        )
                        .then(itemModifier(index, displayUrls.size)),
                )
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }
        val sizePx = iconSize.roundToPx()
        val stepPx = (iconSize - overlap).coerceAtLeast(1.dp).roundToPx()
        val totalWidth = if (placeables.isEmpty()) 0 else sizePx + (placeables.size - 1) * stepPx
        val totalHeight = if (placeables.isEmpty()) 0 else sizePx

        layout(totalWidth, totalHeight) {
            placeables.forEachIndexed { index, placeable ->
                placeable.placeRelative(x = index * stepPx, y = 0)
            }
        }
    }
}

/**
 * Search activity leading badge that displays up to 3 overlapping circular website favicons
 * (falling back to [fallbackIcon] when no URLs are available) and animates smoothly with a
 * staggered ripple fade/slide/scale transition whenever the visited websites change.
 */
@Composable
internal fun AnimatedSearchFaviconBadge(
    urls: List<String>,
    ringColor: Color,
    modifier: Modifier = Modifier,
    fallbackIcon: ImageVector = Icons.Rounded.Public,
    fallbackIconSize: Dp = 18.dp,
    fallbackTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconSize: Dp = 20.dp,
    ringWidth: Dp = 1.5.dp,
    overlap: Dp = 6.dp,
    animate: Boolean = true,
) {
    val displayUrls = remember(urls) { distinctFaviconUrls(urls) }
    val targetHosts = remember(displayUrls) { faviconHostSignature(displayUrls) }
    val chatAnimationsEnabled = LocalChatAnimationsEnabled.current
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val effectiveAnimate = animate && chatAnimationsEnabled && !reduceMotion

    var currentUrls by remember { mutableStateOf(displayUrls) }
    var currentHosts by remember { mutableStateOf(targetHosts) }
    var outgoingUrls by remember { mutableStateOf<List<String>?>(null) }
    val transitionProgress = remember { Animatable(1f) }

    LaunchedEffect(targetHosts, effectiveAnimate) {
        if (targetHosts == currentHosts) {
            currentUrls = displayUrls
            return@LaunchedEffect
        }
        if (!effectiveAnimate) {
            outgoingUrls = null
            currentUrls = displayUrls
            currentHosts = targetHosts
            transitionProgress.snapTo(1f)
            return@LaunchedEffect
        }
        outgoingUrls = currentUrls
        currentUrls = displayUrls
        currentHosts = targetHosts
        transitionProgress.snapTo(0f)
        transitionProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = SEARCH_FAVICON_RIPPLE_DURATION_MS,
                easing = LinearEasing,
            ),
        )
        outgoingUrls = null
    }

    val targetWidth = remember(displayUrls.size, iconSize, overlap, fallbackIconSize) {
        if (displayUrls.isEmpty()) {
            fallbackIconSize
        } else {
            val step = (iconSize - overlap).coerceAtLeast(1.dp)
            iconSize + step * (displayUrls.size - 1)
        }
    }
    val animatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = if (effectiveAnimate) {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 340f,
            )
        } else {
            snap()
        },
        label = "search_favicon_badge_width",
    )
    val containerHeight = maxOf(iconSize, fallbackIconSize)
    val progress = transitionProgress.value
    val isTransitioning = outgoingUrls != null && progress < 1f

    Box(
        modifier = modifier
            .width(animatedWidth)
            .height(containerHeight),
        contentAlignment = Alignment.CenterStart,
    ) {
        val leaving = outgoingUrls
        if (leaving != null && progress < 0.48f) {
            if (leaving.isEmpty()) {
                val frame = searchFaviconRippleExit(progress, index = 0, count = 1)
                if (frame.alpha > 0.001f) {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        modifier = Modifier
                            .size(fallbackIconSize)
                            .graphicsLayer {
                                alpha = frame.alpha
                                translationX = frame.translationXFraction * size.width
                                translationY = frame.translationYFraction * size.height
                                scaleX = frame.scale
                                scaleY = frame.scale
                            },
                        tint = fallbackTint,
                    )
                }
            } else {
                StackedFavicons(
                    urls = leaving,
                    ringColor = ringColor,
                    iconSize = iconSize,
                    ringWidth = ringWidth,
                    overlap = overlap,
                    fallbackTint = fallbackTint,
                    testTagPrefix = null,
                    itemModifier = { index, count ->
                        val frame = searchFaviconRippleExit(progress, index = index, count = count)
                        Modifier.graphicsLayer {
                            alpha = frame.alpha
                            translationX = frame.translationXFraction * size.width
                            translationY = frame.translationYFraction * size.height
                            scaleX = frame.scale
                            scaleY = frame.scale
                        }
                    },
                )
            }
        }

        if (currentUrls.isEmpty()) {
            val frame = if (isTransitioning) {
                searchFaviconRippleEnter(progress, index = 0, count = 1)
            } else {
                null
            }
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                modifier = Modifier
                    .size(fallbackIconSize)
                    .then(
                        if (frame != null) {
                            Modifier.graphicsLayer {
                                alpha = frame.alpha
                                translationX = frame.translationXFraction * size.width
                                translationY = frame.translationYFraction * size.height
                                scaleX = frame.scale
                                scaleY = frame.scale
                            }
                        } else {
                            Modifier
                        }
                    ),
                tint = fallbackTint,
            )
        } else {
            StackedFavicons(
                urls = currentUrls,
                ringColor = ringColor,
                iconSize = iconSize,
                ringWidth = ringWidth,
                overlap = overlap,
                fallbackTint = fallbackTint,
                itemModifier = { index, count ->
                    if (isTransitioning) {
                        val frame = searchFaviconRippleEnter(progress, index = index, count = count)
                        Modifier.graphicsLayer {
                            alpha = frame.alpha
                            translationX = frame.translationXFraction * size.width
                            translationY = frame.translationYFraction * size.height
                            scaleX = frame.scale
                            scaleY = frame.scale
                        }
                    } else {
                        Modifier
                    }
                },
            )
        }
    }
}

