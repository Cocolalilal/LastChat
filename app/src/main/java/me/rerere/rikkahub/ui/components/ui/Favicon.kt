package me.rerere.rikkahub.ui.components.ui

import android.content.Context
import android.os.SystemClock
import android.util.LruCache
import java.util.concurrent.ConcurrentHashMap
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.rerere.common.http.urlPartsOrNull
import me.rerere.rikkahub.ui.context.LocalChatAnimationsEnabled
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy

internal const val MAX_SEARCH_FAVICON_COUNT = 3
internal const val SEARCH_FAVICON_RIPPLE_DURATION_MS = 440
internal const val SEARCH_FAVICON_EXIT_DURATION_MS = 220
internal const val SEARCH_FAVICON_SINGLE_REVEAL_DURATION_MS = 260
internal const val SEARCH_FAVICON_BATCH_STAGGER_MS = 55
internal const val SEARCH_FAVICON_SWAP_COALESCE_MS = 140L
private const val FAVICON_FAILURE_CACHE_TTL_MS = 60_000L

// Lively subtle bounce strictly for the small circular favicon discs and fallback globe.
private val FAVICON_ICON_SPRING = spring<Float>(
    dampingRatio = 0.66f,
    stiffness = 380f,
)
// Critically damped badge width: the pill container never bounces when icon counts change.
private val FAVICON_WIDTH_SPRING = spring<Dp>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 300f,
)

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

/**
 * True when [targetHosts] is a non-empty strict prefix of [displayedHosts] (e.g. [A, B, C] -> [A]).
 * Lets the kept foreground discs stay anchored in front while only the removed trailing discs
 * tuck smoothly back behind them.
 */
internal fun isPrefixShrinkFaviconUpdate(
    displayedHosts: List<String>,
    targetHosts: List<String>,
): Boolean {
    if (targetHosts.isEmpty() || targetHosts.size >= displayedHosts.size) return false
    return targetHosts.indices.all { idx -> displayedHosts[idx] == targetHosts[idx] }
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
 * Outgoing 3D ripple transform for icon [index] of [count] across a normalized 0..1 clock.
 * Runs over the early portion of the transition so incoming layers can rise in front.
 * When [reverseOrder] is true (shrinking e.g. 3 -> 1 or 3 -> 0), rightmost discs tuck leftward
 * back behind their left neighbors first so the stack folds cleanly like layered cards.
 */
internal fun searchFaviconRippleExit(
    progress: Float,
    index: Int,
    count: Int,
    reverseOrder: Boolean = false,
): FaviconRippleFrame {
    val p = progress.coerceIn(0f, 1f)
    if (count <= 0 || index < 0 || index >= count) {
        return FaviconRippleFrame(alpha = 0f, translationXFraction = 0f, translationYFraction = -0.35f, scale = 0.8f)
    }
    val orderIndex = if (reverseOrder) (count - 1 - index) else index
    val stagger = orderIndex * 0.06f
    val window = 0.28f
    val raw = ((p - stagger) / window).coerceIn(0f, 1f)
    val smooth = rippleSmoothstep(0f, 1f, raw)
    return if (reverseOrder) {
        FaviconRippleFrame(
            alpha = 1f - smooth,
            translationXFraction = -0.38f * smooth,
            translationYFraction = -0.16f * smooth,
            scale = 1f - 0.26f * smooth,
        )
    } else {
        FaviconRippleFrame(
            alpha = 1f - smooth,
            translationXFraction = -0.14f * smooth,
            translationYFraction = -0.32f * smooth,
            scale = 1f - 0.22f * smooth,
        )
    }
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
 * 3D layered entrance transform for an individual website favicon as it joins the stack.
 * Driven by [FAVICON_ICON_SPRING] so each disc peels diagonally out from behind its predecessor
 * with a gentle tactile pop while alpha stays strictly clamped in 0..1.
 */
internal fun searchFaviconLoadReveal(
    progress: Float,
    index: Int = 0,
): FaviconRippleFrame {
    val clamped = progress.coerceIn(0f, 1.12f)
    val unit = clamped.coerceIn(0f, 1f)
    val alpha = rippleSmoothstep(0f, 0.62f, unit)
    val xMag = if (index <= 0) 0.30f else 0.46f
    val yMag = if (index <= 0) 0.28f else 0.24f
    val startScale = if (index <= 0) 0.72f else 0.74f
    return FaviconRippleFrame(
        alpha = alpha,
        translationXFraction = -(1f - clamped) * xMag,
        translationYFraction = (1f - clamped) * yMag,
        scale = startScale + (1f - startScale) * clamped,
    )
}

internal interface SearchFaviconLoader {
    fun peekCached(host: String): Painter?
    suspend fun load(context: Context, host: String, sizePx: Int): Painter?
}

internal object CoilSearchFaviconLoader : SearchFaviconLoader {
    private val bitmapCache = LruCache<String, ImageBitmap>(128)
    private val failedUntilMs = ConcurrentHashMap<String, Long>()

    override fun peekCached(host: String): Painter? {
        return bitmapCache.get(host)?.let(::BitmapPainter)
    }

    override suspend fun load(context: Context, host: String, sizePx: Int): Painter? {
        bitmapCache.get(host)?.let { return BitmapPainter(it) }
        val nowMs = SystemClock.elapsedRealtime()
        val failExpiry = failedUntilMs[host]
        if (failExpiry != null && nowMs < failExpiry) {
            return null
        }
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
                failedUntilMs.remove(host)
                bitmapCache.put(host, loaded)
                return BitmapPainter(loaded)
            }
        }
        failedUntilMs[host] = nowMs + FAVICON_FAILURE_CACHE_TTL_MS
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
    data class Icons(
        val painters: List<Painter>,
        val startIndex: Int = 0,
        val reverseOrder: Boolean = false,
    ) : OutgoingFaviconGroup
}

@Composable
private fun RevealingCircularFavicon(
    painter: Painter,
    slotIndex: Int,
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
                animationSpec = FAVICON_ICON_SPRING,
            )
        }
    }
    val frame = searchFaviconLoadReveal(reveal.value, index = slotIndex)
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
    startIndex: Int = 0,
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
        val totalWidth = if (placeables.isEmpty()) {
            0
        } else {
            sizePx + (startIndex + placeables.size - 1) * stepPx
        }
        val totalHeight = if (placeables.isEmpty()) 0 else sizePx

        layout(totalWidth, totalHeight) {
            placeables.forEachIndexed { index, placeable ->
                placeable.placeRelative(x = (startIndex + index) * stepPx, y = 0)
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
 * Uses layered 3D motion: incoming discs peel diagonally out in front with a subtle spring pop,
 * outgoing stacks recede behind (folding right-to-left when shrinking), and the badge width
 * glides smoothly on a critically damped spring so the pill shape never bounces.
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
        suspend fun transitionToFallback() {
            if (displayedSlots.isEmpty()) return
            val leaving = displayedSlots.map { it.painter }
            displayedSlots = emptyList()
            if (effectiveStepAnimate) {
                outgoingGroup = OutgoingFaviconGroup.Icons(
                    painters = leaving,
                    startIndex = 0,
                    reverseOrder = leaving.size > 1,
                )
                outgoingGeneration += 1
                fallbackEnterProgress.snapTo(0f)
                delay(60)
                fallbackEnterProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = FAVICON_ICON_SPRING,
                )
            } else {
                outgoingGroup = null
                fallbackEnterProgress.snapTo(1f)
            }
        }

        if (candidateHosts.isEmpty()) {
            transitionToFallback()
            return@LaunchedEffect
        }

        val displayedHosts = displayedSlots.map { it.host }
        val isSameOrAdditive = isAdditiveFaviconUpdate(
            displayedHosts = displayedHosts,
            targetHosts = candidateHosts,
        )

        if (isSameOrAdditive) {
            val existingHosts = displayedHosts.toSet()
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

        // Prefix shrink (e.g. [A, B, C] -> [A] when scraping the top result): keep foreground
        // discs anchored in front while only the removed trailing discs tuck smoothly behind.
        if (isPrefixShrinkFaviconUpdate(displayedHosts = displayedHosts, targetHosts = candidateHosts)) {
            val keptCount = candidateHosts.size
            val removed = displayedSlots.drop(keptCount)
            displayedSlots = displayedSlots.take(keptCount)
            if (effectiveStepAnimate && removed.isNotEmpty()) {
                outgoingGroup = OutgoingFaviconGroup.Icons(
                    painters = removed.map { it.painter },
                    startIndex = keptCount,
                    reverseOrder = true,
                )
                outgoingGeneration += 1
            } else {
                outgoingGroup = null
            }
            return@LaunchedEffect
        }

        val cachedNow = candidateHosts.mapNotNull { host ->
            loader.peekCached(host)?.let { host to it }
        }
        val uncachedHosts = candidateHosts.filter { host -> cachedNow.none { it.first == host } }

        fun commitFirstBatch(batch: List<Pair<String, Painter>>, triggeredAsynchronously: Boolean) {
            val previousSlots = displayedSlots
            val incoming = batch.take(MAX_SEARCH_FAVICON_COUNT)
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
            displayedSlots = incoming.mapIndexed { idx, (host, painter) ->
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
                    OutgoingFaviconGroup.Icons(
                        painters = previousSlots.map { it.painter },
                        startIndex = 0,
                        reverseOrder = previousSlots.size > incoming.size,
                    )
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
            val replacingExistingStack = displayedSlots.isNotEmpty()
            var switchedToNewStep = false
            val stagedBatch = mutableListOf<Pair<String, Painter>>()
            var remainingLoads = uncachedHosts.size
            var coalesceJob: Job? = null

            fun flushStagedIfNeeded() {
                if (!switchedToNewStep && stagedBatch.isNotEmpty()) {
                    switchedToNewStep = true
                    coalesceJob?.cancel()
                    coalesceJob = null
                    commitFirstBatch(stagedBatch.toList(), triggeredAsynchronously = true)
                }
            }

            coroutineScope {
                uncachedHosts.forEach { host ->
                    launch {
                        val painter = loader.load(context, host, loadSizePx)
                        remainingLoads -= 1
                        if (painter != null) {
                            if (!switchedToNewStep) {
                                if (!replacingExistingStack || !allowMotion) {
                                    // Coming from fallback globe (0 icons): reveal 1st icon immediately
                                    // so icons appear organically one-by-one as they load.
                                    switchedToNewStep = true
                                    commitFirstBatch(listOf(host to painter), triggeredAsynchronously = true)
                                } else {
                                    // Replacing an existing stack: coalesce siblings arriving in the
                                    // same short network burst so width doesn't whiplash 3 -> 1 -> 2 -> 3.
                                    stagedBatch.add(host to painter)
                                    if (remainingLoads <= 0 || stagedBatch.size >= MAX_SEARCH_FAVICON_COUNT) {
                                        flushStagedIfNeeded()
                                    } else if (coalesceJob == null) {
                                        coalesceJob = launch {
                                            delay(SEARCH_FAVICON_SWAP_COALESCE_MS)
                                            flushStagedIfNeeded()
                                        }
                                    }
                                }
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
                        } else if (!switchedToNewStep && remainingLoads <= 0 && stagedBatch.isNotEmpty()) {
                            flushStagedIfNeeded()
                        }
                    }
                }
            }
            flushStagedIfNeeded()
            if (!switchedToNewStep) {
                transitionToFallback()
            }
        }
    }

    val fallbackSlotWidth = maxOf(minBadgeWidth, fallbackIconSize)
    val stepWidth = (iconSize - overlap).coerceAtLeast(1.dp)
    fun widthForIconCount(count: Int): Dp {
        if (count <= 0) return fallbackSlotWidth
        return maxOf(minBadgeWidth, iconSize + stepWidth * (count - 1))
    }

    val exitP = exitProgress.value
    val leaving = outgoingGroup
    val rippleExitProgress = exitP * 0.48f
    val incomingWidth = widthForIconCount(displayedSlots.size)
    // Track the rightmost outgoing disc still visibly present so the critically damped badge width
    // follows tucking cards (3 -> 2 -> 1 -> globe) seamlessly without colliding with adjacent text.
    val outgoingHoldWidth = if (leaving is OutgoingFaviconGroup.Icons && exitP < 0.999f) {
        var rightmostVisibleSlot = -1
        leaving.painters.indices.forEach { idx ->
            val frame = searchFaviconRippleExit(
                progress = rippleExitProgress,
                index = idx,
                count = leaving.painters.size,
                reverseOrder = leaving.reverseOrder,
            )
            if (frame.alpha > 0.08f) {
                rightmostVisibleSlot = maxOf(rightmostVisibleSlot, leaving.startIndex + idx)
            }
        }
        if (rightmostVisibleSlot >= 0) widthForIconCount(rightmostVisibleSlot + 1) else 0.dp
    } else {
        0.dp
    }
    val targetWidth = maxOf(incomingWidth, outgoingHoldWidth)

    val animatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = if (allowMotion) FAVICON_WIDTH_SPRING else snap(),
        label = "search_favicon_badge_width",
    )
    val containerHeight = maxOf(iconSize, fallbackIconSize)

    Box(
        modifier = modifier
            .width(animatedWidth)
            .height(containerHeight),
        contentAlignment = Alignment.CenterStart,
    ) {
        // Back Z-plane (zIndex 0f): outgoing icons or globe recede behind the foreground layer.
        if (leaving != null && exitP < 0.999f) {
            when (leaving) {
                OutgoingFaviconGroup.Fallback -> {
                    val frame = searchFaviconRippleExit(rippleExitProgress, index = 0, count = 1)
                    if (frame.alpha > 0.001f) {
                        Box(
                            modifier = Modifier
                                .zIndex(0f)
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
                        startIndex = leaving.startIndex,
                        modifier = Modifier.zIndex(0f),
                    ) {
                        leaving.painters.forEachIndexed { index, painter ->
                            val frame = searchFaviconRippleExit(
                                progress = rippleExitProgress,
                                index = index,
                                count = leaving.painters.size,
                                reverseOrder = leaving.reverseOrder,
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

        // Front Z-plane (zIndex 1f): incoming icons or fallback globe emerge cleanly in front.
        if (displayedSlots.isEmpty()) {
            val frame = if (fallbackEnterProgress.value < 1f) {
                searchFaviconLoadReveal(fallbackEnterProgress.value, index = 0)
            } else {
                null
            }
            Box(
                modifier = Modifier
                    .zIndex(1f)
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
                modifier = Modifier
                    .zIndex(1f)
                    .then(
                        if (testTagPrefix != null) {
                            Modifier.testTag("${testTagPrefix}_stack")
                        } else {
                            Modifier
                        }
                    ),
            ) {
                displayedSlots.forEachIndexed { index, slot ->
                    key(groupId, slot.host) {
                        RevealingCircularFavicon(
                            painter = slot.painter,
                            slotIndex = index,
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


