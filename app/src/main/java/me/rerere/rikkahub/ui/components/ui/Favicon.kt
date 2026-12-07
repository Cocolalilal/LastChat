package me.rerere.rikkahub.ui.components.ui

import android.content.Context
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.rerere.common.http.urlPartsOrNull
import me.rerere.rikkahub.ui.context.LocalChatAnimationsEnabled
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy

internal const val MAX_SEARCH_FAVICON_COUNT = 3
internal const val SEARCH_FAVICON_RIPPLE_DURATION_MS = 440
internal const val SEARCH_FAVICON_EXIT_DURATION_MS = 210
internal const val SEARCH_FAVICON_SINGLE_REVEAL_DURATION_MS = 260
internal const val SEARCH_FAVICON_BATCH_STAGGER_MS = 65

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

internal fun isAdditiveFaviconUpdate(
    displayedHosts: List<String>,
    targetHosts: List<String>,
): Boolean {
    if (displayedHosts.isEmpty() || targetHosts.isEmpty()) return false
    return displayedHosts.all { it in targetHosts }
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

/**
 * Entrance transform for an individual website favicon as it finishes loading and joins the stack.
 * Smoothly fades in, scales up, and glides out from behind its predecessor.
 */
internal fun searchFaviconLoadReveal(progress: Float): FaviconRippleFrame {
    val p = progress.coerceIn(0f, 1f)
    val motion = rippleEaseOutCubic(p)
    val alpha = rippleSmoothstep(0f, 0.72f, p)
    return FaviconRippleFrame(
        alpha = alpha,
        translationXFraction = -(1f - motion) * 0.42f,
        translationYFraction = (1f - motion) * 0.24f,
        scale = 0.72f + 0.28f * motion,
    )
}

internal interface SearchFaviconLoader {
    fun peekCached(host: String): Painter?
    suspend fun load(context: Context, host: String, sizePx: Int): Painter?
}

internal object CoilSearchFaviconLoader : SearchFaviconLoader {
    private val bitmapCache = LruCache<String, ImageBitmap>(128)

    override fun peekCached(host: String): Painter? {
        return bitmapCache.get(host)?.let(::BitmapPainter)
    }

    override suspend fun load(context: Context, host: String, sizePx: Int): Painter? {
        bitmapCache.get(host)?.let { return BitmapPainter(it) }
        val targetPx = sizePx.coerceAtLeast(64)
        val imageLoader = SingletonImageLoader.get(context)
        val candidates = listOf(
            "https://favicone.com/$host",
            "https://www.google.com/s2/favicons?domain=$host&sz=64",
        )
        for (candidateUrl in candidates) {
            val loaded = runCatching {
                val request = ImageRequest.Builder(context)
                    .data(candidateUrl)
                    .size(targetPx, targetPx)
                    .allowHardware(false)
                    .build()
                val result = imageLoader.execute(request)
                if (result is SuccessResult && result.image.width > 1 && result.image.height > 1) {
                    result.image.toBitmap(targetPx, targetPx).asImageBitmap()
                } else {
                    null
                }
            }.getOrNull()
            if (loaded != null) {
                bitmapCache.put(host, loaded)
                return BitmapPainter(loaded)
            }
        }
        return null
    }
}

internal val LocalSearchFaviconLoader = staticCompositionLocalOf<SearchFaviconLoader> {
    CoilSearchFaviconLoader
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
private fun CircularFaviconCircle(
    painter: Painter,
    outerSize: Dp,
    ringColor: Color,
    ringWidth: Dp,
    modifier: Modifier = Modifier,
) {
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
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private data class SearchFaviconSlot(
    val host: String,
    val painter: Painter,
    val animateIn: Boolean,
    val enterDelayMs: Int,
)

private sealed interface OutgoingFaviconGroup {
    data object Fallback : OutgoingFaviconGroup
    data class Icons(val painters: List<Painter>) : OutgoingFaviconGroup
}

@Composable
private fun RevealingCircularFavicon(
    painter: Painter,
    outerSize: Dp,
    ringColor: Color,
    ringWidth: Dp,
    animateIn: Boolean,
    enterDelayMs: Int,
    modifier: Modifier = Modifier,
) {
    val reveal = remember { Animatable(if (animateIn) 0f else 1f) }
    LaunchedEffect(animateIn) {
        if (!animateIn) {
            reveal.snapTo(1f)
            return@LaunchedEffect
        }
        if (reveal.value < 1f) {
            if (enterDelayMs > 0) {
                delay(enterDelayMs.toLong())
            }
            reveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = SEARCH_FAVICON_SINGLE_REVEAL_DURATION_MS,
                    easing = LinearEasing,
                ),
            )
        }
    }
    val frame = searchFaviconLoadReveal(reveal.value)
    CircularFaviconCircle(
        painter = painter,
        outerSize = outerSize,
        ringColor = ringColor,
        ringWidth = ringWidth,
        modifier = modifier.graphicsLayer {
            alpha = frame.alpha
            translationX = frame.translationXFraction * size.width
            translationY = frame.translationYFraction * size.height
            scaleX = frame.scale
            scaleY = frame.scale
        },
    )
}

@Composable
private fun OverlappingFaviconLayout(
    iconSize: Dp,
    overlap: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = content,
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
 * Overlapping circular website favicons tucked slightly under each other (leftmost on top)
 * with a crisp background-colored ring separating each circle. Icons appear progressively
 * as they finish loading and fall back to [fallbackIcon] until the first favicon loads.
 */
@Composable
internal fun StackedFavicons(
    urls: List<String>,
    ringColor: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp,
    ringWidth: Dp = 1.5.dp,
    overlap: Dp = 6.dp,
    fallbackIcon: ImageVector = Icons.Rounded.Public,
    fallbackIconSize: Dp = 18.dp,
    fallbackTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    minBadgeWidth: Dp = fallbackIconSize,
    testTagPrefix: String? = "search_favicon",
    fallbackContent: (@Composable () -> Unit)? = null,
) {
    AnimatedSearchFaviconBadge(
        urls = urls,
        ringColor = ringColor,
        modifier = modifier,
        fallbackIcon = fallbackIcon,
        fallbackIconSize = fallbackIconSize,
        fallbackTint = fallbackTint,
        iconSize = iconSize,
        ringWidth = ringWidth,
        overlap = overlap,
        minBadgeWidth = minBadgeWidth,
        animate = false,
        testTagPrefix = testTagPrefix,
        fallbackContent = fallbackContent,
    )
}

/**
 * Search activity leading badge that displays up to 3 overlapping circular website favicons
 * (falling back to [fallbackIcon] until favicons finish loading or when no URLs are available).
 * Each favicon smoothly fades and slides out from beneath its predecessor as it finishes loading,
 * and step-to-step website changes transition with a smooth staggered ripple.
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
    minBadgeWidth: Dp = fallbackIconSize,
    animate: Boolean = true,
    testTagPrefix: String? = "search_favicon",
    fallbackContent: (@Composable () -> Unit)? = null,
) {
    val candidateHosts = remember(urls) { faviconHostSignature(urls) }
    val loader = LocalSearchFaviconLoader.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val loadSizePx = remember(iconSize, density) {
        with(density) { iconSize.roundToPx() }.coerceAtLeast(64)
    }
    val chatAnimationsEnabled = LocalChatAnimationsEnabled.current
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val allowMotion = chatAnimationsEnabled && !reduceMotion
    val effectiveStepAnimate = animate && allowMotion

    val initialLoaded = remember {
        candidateHosts.mapNotNull { host ->
            loader.peekCached(host)?.let { painter ->
                SearchFaviconSlot(
                    host = host,
                    painter = painter,
                    animateIn = false,
                    enterDelayMs = 0,
                )
            }
        }
    }

    var displayedGroupId by remember { mutableIntStateOf(0) }
    var displayedSlots by remember { mutableStateOf(initialLoaded) }
    var outgoingGroup by remember { mutableStateOf<OutgoingFaviconGroup?>(null) }
    var outgoingGeneration by remember { mutableIntStateOf(0) }
    val exitProgress = remember { Animatable(1f) }
    val fallbackEnterProgress = remember { Animatable(1f) }

    LaunchedEffect(outgoingGeneration) {
        if (outgoingGroup == null) {
            exitProgress.snapTo(1f)
            return@LaunchedEffect
        }
        exitProgress.snapTo(0f)
        exitProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = SEARCH_FAVICON_EXIT_DURATION_MS,
                easing = LinearEasing,
            ),
        )
        outgoingGroup = null
    }

    LaunchedEffect(candidateHosts, loader, loadSizePx) {
        if (candidateHosts.isEmpty()) {
            if (displayedSlots.isNotEmpty()) {
                val leaving = displayedSlots.map { it.painter }
                displayedSlots = emptyList()
                if (effectiveStepAnimate) {
                    outgoingGroup = OutgoingFaviconGroup.Icons(leaving)
                    outgoingGeneration += 1
                    fallbackEnterProgress.snapTo(0f)
                    fallbackEnterProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = SEARCH_FAVICON_SINGLE_REVEAL_DURATION_MS,
                            easing = LinearEasing,
                        ),
                    )
                } else {
                    outgoingGroup = null
                    fallbackEnterProgress.snapTo(1f)
                }
            }
            return@LaunchedEffect
        }

        val isSameOrAdditive = isAdditiveFaviconUpdate(
            displayedHosts = displayedSlots.map { it.host },
            targetHosts = candidateHosts,
        )

        if (isSameOrAdditive) {
            val existingHosts = displayedSlots.map { it.host }.toSet()
            val missingHosts = candidateHosts.filterNot { it in existingHosts }
            if (missingHosts.isEmpty()) return@LaunchedEffect

            val cachedAdditions = missingHosts.mapNotNull { host ->
                loader.peekCached(host)?.let { host to it }
            }
            if (cachedAdditions.isNotEmpty()) {
                val remainingCapacity = (MAX_SEARCH_FAVICON_COUNT - displayedSlots.size).coerceAtLeast(0)
                val toAdd = cachedAdditions.take(remainingCapacity).mapIndexed { idx, (host, painter) ->
                    SearchFaviconSlot(
                        host = host,
                        painter = painter,
                        animateIn = allowMotion,
                        enterDelayMs = if (allowMotion) idx * SEARCH_FAVICON_BATCH_STAGGER_MS else 0,
                    )
                }
                if (toAdd.isNotEmpty()) {
                    displayedSlots = displayedSlots + toAdd
                }
            }

            val uncachedHosts = missingHosts.filter { host -> cachedAdditions.none { it.first == host } }
            if (uncachedHosts.isEmpty()) return@LaunchedEffect

            coroutineScope {
                uncachedHosts.forEach { host ->
                    launch {
                        val painter = loader.load(context, host, loadSizePx) ?: return@launch
                        if (displayedSlots.size < MAX_SEARCH_FAVICON_COUNT &&
                            displayedSlots.none { it.host == host }
                        ) {
                            displayedSlots = displayedSlots + SearchFaviconSlot(
                                host = host,
                                painter = painter,
                                animateIn = allowMotion,
                                enterDelayMs = 0,
                            )
                        }
                    }
                }
            }
            return@LaunchedEffect
        }

        val cachedNow = candidateHosts.mapNotNull { host ->
            loader.peekCached(host)?.let { host to it }
        }
        val uncachedHosts = candidateHosts.filter { host -> cachedNow.none { it.first == host } }

        fun commitFirstBatch(batch: List<Pair<String, Painter>>, triggeredAsynchronously: Boolean) {
            val previousSlots = displayedSlots
            val shouldAnimateSwap = if (previousSlots.isEmpty()) {
                if (triggeredAsynchronously) allowMotion else effectiveStepAnimate
            } else {
                effectiveStepAnimate
            }
            val baseDelay = if (!shouldAnimateSwap) {
                0
            } else if (previousSlots.isEmpty()) {
                40
            } else {
                55
            }
            displayedGroupId += 1
            displayedSlots = batch.take(MAX_SEARCH_FAVICON_COUNT).mapIndexed { idx, (host, painter) ->
                SearchFaviconSlot(
                    host = host,
                    painter = painter,
                    animateIn = shouldAnimateSwap,
                    enterDelayMs = if (shouldAnimateSwap) baseDelay + idx * SEARCH_FAVICON_BATCH_STAGGER_MS else 0,
                )
            }
            if (shouldAnimateSwap) {
                outgoingGroup = if (previousSlots.isEmpty()) {
                    OutgoingFaviconGroup.Fallback
                } else {
                    OutgoingFaviconGroup.Icons(previousSlots.map { it.painter })
                }
                outgoingGeneration += 1
            } else {
                outgoingGroup = null
            }
        }

        if (cachedNow.isNotEmpty()) {
            commitFirstBatch(cachedNow, triggeredAsynchronously = false)
            if (uncachedHosts.isEmpty()) return@LaunchedEffect
            coroutineScope {
                uncachedHosts.forEach { host ->
                    launch {
                        val painter = loader.load(context, host, loadSizePx) ?: return@launch
                        if (displayedSlots.size < MAX_SEARCH_FAVICON_COUNT &&
                            displayedSlots.none { it.host == host }
                        ) {
                            displayedSlots = displayedSlots + SearchFaviconSlot(
                                host = host,
                                painter = painter,
                                animateIn = allowMotion,
                                enterDelayMs = 0,
                            )
                        }
                    }
                }
            }
        } else {
            var switchedToNewStep = false
            coroutineScope {
                uncachedHosts.forEach { host ->
                    launch {
                        val painter = loader.load(context, host, loadSizePx) ?: return@launch
                        if (!switchedToNewStep) {
                            switchedToNewStep = true
                            commitFirstBatch(listOf(host to painter), triggeredAsynchronously = true)
                        } else if (displayedSlots.size < MAX_SEARCH_FAVICON_COUNT &&
                            displayedSlots.none { it.host == host }
                        ) {
                            displayedSlots = displayedSlots + SearchFaviconSlot(
                                host = host,
                                painter = painter,
                                animateIn = allowMotion,
                                enterDelayMs = 0,
                            )
                        }
                    }
                }
            }
            if (!switchedToNewStep && displayedSlots.isNotEmpty()) {
                val leaving = displayedSlots.map { it.painter }
                displayedSlots = emptyList()
                if (effectiveStepAnimate) {
                    outgoingGroup = OutgoingFaviconGroup.Icons(leaving)
                    outgoingGeneration += 1
                    fallbackEnterProgress.snapTo(0f)
                    fallbackEnterProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = SEARCH_FAVICON_SINGLE_REVEAL_DURATION_MS,
                            easing = LinearEasing,
                        ),
                    )
                } else {
                    outgoingGroup = null
                    fallbackEnterProgress.snapTo(1f)
                }
            }
        }
    }

    val fallbackSlotWidth = maxOf(minBadgeWidth, fallbackIconSize)
    val targetWidth = remember(displayedSlots.size, iconSize, overlap, fallbackSlotWidth) {
        if (displayedSlots.isEmpty()) {
            fallbackSlotWidth
        } else {
            val step = (iconSize - overlap).coerceAtLeast(1.dp)
            val stackWidth = iconSize + step * (displayedSlots.size - 1)
            maxOf(minBadgeWidth, stackWidth)
        }
    }
    val animatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = if (allowMotion) {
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
    val exitP = exitProgress.value

    Box(
        modifier = modifier
            .width(animatedWidth)
            .height(containerHeight),
        contentAlignment = Alignment.CenterStart,
    ) {
        val leaving = outgoingGroup
        if (leaving != null && exitP < 0.999f) {
            val rippleExitProgress = exitP * 0.48f
            when (leaving) {
                OutgoingFaviconGroup.Fallback -> {
                    val frame = searchFaviconRippleExit(rippleExitProgress, index = 0, count = 1)
                    if (frame.alpha > 0.001f) {
                        Box(
                            modifier = Modifier
                                .width(fallbackSlotWidth)
                                .height(containerHeight)
                                .graphicsLayer {
                                    alpha = frame.alpha
                                    translationX = frame.translationXFraction * size.width
                                    translationY = frame.translationYFraction * size.height
                                    scaleX = frame.scale
                                    scaleY = frame.scale
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (fallbackContent != null) {
                                fallbackContent()
                            } else {
                                Icon(
                                    imageVector = fallbackIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(fallbackIconSize),
                                    tint = fallbackTint,
                                )
                            }
                        }
                    }
                }
                is OutgoingFaviconGroup.Icons -> {
                    OverlappingFaviconLayout(
                        iconSize = iconSize,
                        overlap = overlap,
                    ) {
                        leaving.painters.forEachIndexed { index, painter ->
                            val frame = searchFaviconRippleExit(
                                progress = rippleExitProgress,
                                index = index,
                                count = leaving.painters.size,
                            )
                            CircularFaviconCircle(
                                painter = painter,
                                outerSize = iconSize,
                                ringColor = ringColor,
                                ringWidth = ringWidth,
                                modifier = Modifier
                                    .zIndex((leaving.painters.size - index).toFloat())
                                    .graphicsLayer {
                                        alpha = frame.alpha
                                        translationX = frame.translationXFraction * size.width
                                        translationY = frame.translationYFraction * size.height
                                        scaleX = frame.scale
                                        scaleY = frame.scale
                                    },
                            )
                        }
                    }
                }
            }
        }

        if (displayedSlots.isEmpty()) {
            val frame = if (fallbackEnterProgress.value < 1f) {
                searchFaviconLoadReveal(fallbackEnterProgress.value)
            } else {
                null
            }
            Box(
                modifier = Modifier
                    .width(fallbackSlotWidth)
                    .height(containerHeight)
                    .then(
                        if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_fallback")
                        else Modifier
                    )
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
                contentAlignment = Alignment.Center,
            ) {
                if (fallbackContent != null) {
                    fallbackContent()
                } else {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        modifier = Modifier.size(fallbackIconSize),
                        tint = fallbackTint,
                    )
                }
            }
        } else {
            val groupId = displayedGroupId
            OverlappingFaviconLayout(
                iconSize = iconSize,
                overlap = overlap,
                modifier = if (testTagPrefix != null) {
                    Modifier.testTag("${testTagPrefix}_stack")
                } else {
                    Modifier
                },
            ) {
                displayedSlots.forEachIndexed { index, slot ->
                    key(groupId, slot.host) {
                        RevealingCircularFavicon(
                            painter = slot.painter,
                            outerSize = iconSize,
                            ringColor = ringColor,
                            ringWidth = ringWidth,
                            animateIn = slot.animateIn,
                            enterDelayMs = slot.enterDelayMs,
                            modifier = Modifier
                                .zIndex((displayedSlots.size - index).toFloat())
                                .then(
                                    if (testTagPrefix != null) {
                                        Modifier.testTag("${testTagPrefix}_item_$index")
                                    } else {
                                        Modifier
                                    }
                                ),
                        )
                    }
                }
            }
        }
    }
}


