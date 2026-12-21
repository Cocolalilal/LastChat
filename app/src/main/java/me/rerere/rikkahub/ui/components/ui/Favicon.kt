package me.rerere.rikkahub.ui.components.ui

import android.content.Context
import android.os.SystemClock
import android.util.LruCache
import java.util.concurrent.ConcurrentHashMap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlin.math.roundToInt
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
internal const val SEARCH_FAVICON_DISC_EXIT_MS = 180
internal const val SEARCH_FAVICON_BATCH_STAGGER_MS = 55
internal const val SEARCH_FAVICON_SWAP_COALESCE_MS = 180L
private const val FAVICON_FAILURE_CACHE_TTL_MS = 60_000L

// Lively subtle bounce strictly for the small circular favicon discs and fallback globe.
private val FAVICON_ICON_SPRING = spring<Float>(
    dampingRatio = 0.66f,
    stiffness = 360f,
)
// Critically damped slot glide when a kept website slides between stack positions.
private val FAVICON_SLOT_SPRING = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 320f,
)
// Critically damped badge width: the pill container never bounces when icon counts change.
private val FAVICON_WIDTH_SPRING = spring<Dp>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 240f,
)

internal fun normalizedFaviconHost(url: String): String? {
    val host = url.urlPartsOrNull()
        ?.host
        ?.lowercase()
        ?.removePrefix("www.")
        ?.takeIf { it.isNotBlank() }
        ?: return null
    if (host.startsWith('.') || host.endsWith('.') || !host.contains('.')) return null
    val tld = host.substringAfterLast('.')
    if (tld.length < 2 || !tld.all(Char::isLetterOrDigit)) return null
    return host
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
 * Per-disc 3D exit transform driven from [presence] (1f at rest -> 0f hidden).
 * When [tuckBehind] is true, trailing discs glide leftward behind their left neighbor inside
 * the shrinking badge boundary instead of colliding with adjacent text.
 */
internal fun searchFaviconDiscExit(
    presence: Float,
    tuckBehind: Boolean,
): FaviconRippleFrame {
    val e = 1f - presence.coerceIn(0f, 1f)
    return if (tuckBehind) {
        FaviconRippleFrame(
            alpha = 1f - rippleSmoothstep(0.05f, 0.90f, e),
            translationXFraction = -0.64f * e,
            translationYFraction = -0.10f * e,
            scale = 1f - 0.28f * e,
        )
    } else {
        FaviconRippleFrame(
            alpha = 1f - rippleSmoothstep(0f, 0.88f, e),
            translationXFraction = -0.14f * e,
            translationYFraction = -0.28f * e,
            scale = 1f - 0.24f * e,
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

private enum class DiscExitStyle {
    LiftRecede,
    TuckBehind,
}

private data class BadgeDisc(
    val id: Long,
    val host: String,
    val painter: Painter,
    val slotIndex: Int,
    val initialSlotIndex: Int,
    val animateEnter: Boolean,
    val enterDelayMs: Int,
    val isExiting: Boolean = false,
    val exitDelayMs: Int = 0,
    val exitStyle: DiscExitStyle = DiscExitStyle.LiftRecede,
)

@Composable
private fun AnimatedBadgeDiscItem(
    disc: BadgeDisc,
    outerSize: Dp,
    stepPx: Int,
    ringColor: Color,
    ringWidth: Dp,
    allowMotion: Boolean,
    testTagPrefix: String?,
    onExitFinished: (Long) -> Unit,
) {
    val presence = remember { Animatable(if (disc.animateEnter) 0f else 1f) }
    val slotPosition = remember { Animatable(disc.initialSlotIndex.toFloat()) }

    LaunchedEffect(disc.slotIndex, allowMotion) {
        if (!allowMotion) {
            slotPosition.snapTo(disc.slotIndex.toFloat())
            return@LaunchedEffect
        }
        val target = disc.slotIndex.toFloat()
        if (!disc.isExiting && slotPosition.targetValue != target) {
            slotPosition.animateTo(targetValue = target, animationSpec = FAVICON_SLOT_SPRING)
        }
    }

    LaunchedEffect(disc.isExiting, disc.animateEnter, allowMotion) {
        if (disc.isExiting) {
            if (!allowMotion) {
                presence.snapTo(0f)
                onExitFinished(disc.id)
                return@LaunchedEffect
            }
            if (disc.exitDelayMs > 0) {
                delay(disc.exitDelayMs.toLong())
            }
            presence.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = SEARCH_FAVICON_DISC_EXIT_MS,
                    easing = FastOutSlowInEasing,
                ),
            )
            onExitFinished(disc.id)
        } else {
            if (!disc.animateEnter || !allowMotion) {
                presence.snapTo(1f)
                return@LaunchedEffect
            }
            if (presence.value < 1f) {
                if (disc.enterDelayMs > 0) {
                    delay(disc.enterDelayMs.toLong())
                }
                presence.animateTo(
                    targetValue = 1f,
                    animationSpec = FAVICON_ICON_SPRING,
                )
            }
        }
    }

    val frame = if (disc.isExiting) {
        searchFaviconDiscExit(
            presence = presence.value,
            tuckBehind = disc.exitStyle == DiscExitStyle.TuckBehind,
        )
    } else {
        searchFaviconLoadReveal(
            progress = presence.value,
            index = disc.slotIndex,
        )
    }
    val discZ = if (disc.isExiting) {
        (MAX_SEARCH_FAVICON_COUNT - disc.slotIndex).toFloat()
    } else {
        20f + (MAX_SEARCH_FAVICON_COUNT - disc.slotIndex).toFloat()
    }

    CircularFaviconCircle(
        painter = disc.painter,
        outerSize = outerSize,
        ringColor = ringColor,
        ringWidth = ringWidth,
        modifier = Modifier
            .zIndex(discZ)
            .offset { IntOffset(x = (slotPosition.value * stepPx).roundToInt(), y = 0) }
            .then(
                if (!disc.isExiting && testTagPrefix != null) {
                    Modifier.testTag("${testTagPrefix}_item_${disc.slotIndex}")
                } else {
                    Modifier
                }
            )
            .graphicsLayer {
                alpha = frame.alpha
                translationX = frame.translationXFraction * size.width
                translationY = frame.translationYFraction * size.height
                scaleX = frame.scale
                scaleY = frame.scale
            },
    )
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
 * Every disc owns its own continuous presence and slot position inside a single Z-ordered space:
 * incoming discs peel diagonally out in front with a subtle spring pop, kept hosts glide cleanly
 * to their new slot, shrinking discs tuck leftward back behind their neighbors, and the badge
 * width glides on a critically damped spring so the pill container never bounces.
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

    val initialDiscs = remember {
        var idx = 0
        candidateHosts.mapNotNull { host ->
            loader.peekCached(host)?.let { painter ->
                val currentIdx = idx++
                BadgeDisc(
                    id = currentIdx.toLong() + 1L,
                    host = host,
                    painter = painter,
                    slotIndex = currentIdx,
                    initialSlotIndex = currentIdx,
                    animateEnter = effectiveStepAnimate,
                    enterDelayMs = if (effectiveStepAnimate) currentIdx * SEARCH_FAVICON_BATCH_STAGGER_MS else 0,
                )
            }
        }
    }

    var nextDiscId by remember { mutableLongStateOf(initialDiscs.size.toLong() + 1L) }
    var discs by remember { mutableStateOf(initialDiscs) }
    var lastRevealStartMs by remember { mutableLongStateOf(0L) }

    val hasActiveDiscs = discs.any { !it.isExiting }
    val fallbackPresence = remember { Animatable(if (initialDiscs.isEmpty()) 1f else 0f) }

    LaunchedEffect(hasActiveDiscs, allowMotion) {
        if (!allowMotion) {
            fallbackPresence.snapTo(if (hasActiveDiscs) 0f else 1f)
            return@LaunchedEffect
        }
        if (hasActiveDiscs) {
            fallbackPresence.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
            )
        } else {
            if (discs.any { it.isExiting }) {
                delay(50)
            }
            fallbackPresence.animateTo(
                targetValue = 1f,
                animationSpec = FAVICON_ICON_SPRING,
            )
        }
    }

    LaunchedEffect(candidateHosts, loader, loadSizePx) {
        fun nextMonotonicEnterDelayMs(requestedBaseMs: Int): Int {
            val nowMs = SystemClock.uptimeMillis()
            val candidateStart = maxOf(
                nowMs + requestedBaseMs,
                lastRevealStartMs + SEARCH_FAVICON_BATCH_STAGGER_MS,
            )
            lastRevealStartMs = candidateStart
            return (candidateStart - nowMs).toInt().coerceIn(0, SEARCH_FAVICON_BATCH_STAGGER_MS * MAX_SEARCH_FAVICON_COUNT)
        }

        fun applyTargetBatch(resolvedBatch: List<Pair<String, Painter>>, shouldAnimate: Boolean) {
            val alreadyExiting = discs.filter { it.isExiting }
            val currentActive = discs.filterNot { it.isExiting }
            val incoming = resolvedBatch.take(MAX_SEARCH_FAVICON_COUNT)

            if (incoming.isEmpty()) {
                if (currentActive.isEmpty()) {
                    if (!shouldAnimate) discs = emptyList()
                    return
                }
                if (!shouldAnimate) {
                    discs = emptyList()
                    return
                }
                val tuckBehind = currentActive.size > 1
                val newlyExiting = currentActive.mapIndexed { idx, disc ->
                    disc.copy(
                        isExiting = true,
                        exitStyle = if (tuckBehind) DiscExitStyle.TuckBehind else DiscExitStyle.LiftRecede,
                        exitDelayMs = (currentActive.lastIndex - idx) * 35,
                    )
                }
                discs = alreadyExiting + newlyExiting
                return
            }

            val incomingHosts = incoming.map { it.first }.toSet()
            val keptByHost = currentActive.filter { it.host in incomingHosts }.associateBy { it.host }
            val removed = currentActive.filter { it.host !in incomingHosts }
            if (removed.isEmpty() && currentActive.map { it.host } == incoming.map { it.first }) {
                return
            }

            val tuckExiting = incoming.size < currentActive.size || keptByHost.isNotEmpty()
            val newlyExiting = if (!shouldAnimate) {
                emptyList()
            } else {
                removed.mapIndexed { idx, disc ->
                    disc.copy(
                        isExiting = true,
                        exitStyle = if (tuckExiting) DiscExitStyle.TuckBehind else DiscExitStyle.LiftRecede,
                        exitDelayMs = if (tuckExiting) (removed.lastIndex - idx) * 35 else idx * 30,
                    )
                }
            }

            val baseDelay = when {
                !shouldAnimate -> 0
                removed.isNotEmpty() && keptByHost.isEmpty() -> 40
                currentActive.isEmpty() -> 30
                else -> 0
            }
            var newOrder = 0
            val nowMs = SystemClock.uptimeMillis()
            val nextActive = incoming.mapIndexed { idx, (host, painter) ->
                val kept = keptByHost[host]
                if (kept != null) {
                    kept.copy(
                        painter = painter,
                        slotIndex = idx,
                        isExiting = false,
                    )
                } else {
                    val delayMs = if (shouldAnimate) {
                        baseDelay + newOrder * SEARCH_FAVICON_BATCH_STAGGER_MS
                    } else {
                        0
                    }
                    if (shouldAnimate) {
                        lastRevealStartMs = maxOf(lastRevealStartMs, nowMs + delayMs)
                    }
                    newOrder += 1
                    BadgeDisc(
                        id = nextDiscId++,
                        host = host,
                        painter = painter,
                        slotIndex = idx,
                        initialSlotIndex = idx,
                        animateEnter = shouldAnimate,
                        enterDelayMs = delayMs,
                    )
                }
            }

            discs = (if (shouldAnimate) alreadyExiting + newlyExiting else emptyList()) + nextActive
        }

        fun appendSingleDisc(host: String, painter: Painter) {
            val currentActive = discs.filterNot { it.isExiting }
            if (currentActive.size >= MAX_SEARCH_FAVICON_COUNT ||
                currentActive.any { it.host == host }
            ) {
                return
            }
            val slotIndex = currentActive.size
            val delayMs = if (allowMotion) nextMonotonicEnterDelayMs(0) else 0
            val added = BadgeDisc(
                id = nextDiscId++,
                host = host,
                painter = painter,
                slotIndex = slotIndex,
                initialSlotIndex = slotIndex,
                animateEnter = allowMotion,
                enterDelayMs = delayMs,
            )
            discs = discs + added
        }

        if (candidateHosts.isEmpty()) {
            applyTargetBatch(emptyList(), shouldAnimate = effectiveStepAnimate)
            return@LaunchedEffect
        }

        val cachedMap = linkedMapOf<String, Painter>()
        val uncachedHosts = mutableListOf<String>()
        candidateHosts.forEach { host ->
            val cached = loader.peekCached(host)
            if (cached != null) {
                cachedMap[host] = cached
            } else {
                uncachedHosts.add(host)
            }
        }

        if (uncachedHosts.isEmpty()) {
            val ordered = candidateHosts.mapNotNull { h -> cachedMap[h]?.let { h to it } }
            applyTargetBatch(ordered, shouldAnimate = effectiveStepAnimate)
            return@LaunchedEffect
        }

        val currentActiveHosts = discs.filterNot { it.isExiting }.map { it.host }
        if (isAdditiveFaviconUpdate(displayedHosts = currentActiveHosts, targetHosts = candidateHosts)) {
            val orderedCached = candidateHosts.mapNotNull { h -> cachedMap[h]?.let { h to it } }
            if (orderedCached.size > currentActiveHosts.size) {
                applyTargetBatch(orderedCached, shouldAnimate = allowMotion)
            }
            val stillMissing = candidateHosts.filter { h -> h !in cachedMap && h !in currentActiveHosts }
            if (stillMissing.isEmpty()) return@LaunchedEffect
            coroutineScope {
                stillMissing.forEach { host ->
                    launch {
                        val painter = loader.load(context, host, loadSizePx) ?: return@launch
                        appendSingleDisc(host, painter)
                    }
                }
            }
            return@LaunchedEffect
        }

        // When replacing an existing stack (hadNoActiveOnEntry == false), coalesce mixed/uncached
        // bursts briefly so width doesn't whiplash 3 -> 1 -> 2 -> 3. When emerging from 0 icons
        // (hadNoActiveOnEntry == true), reveal the first loaded icon immediately and add siblings
        // progressively as each finishes loading.
        val hadNoActiveOnEntry = discs.none { !it.isExiting }
        val resolvedByHost = linkedMapOf<String, Painter>()
        resolvedByHost.putAll(cachedMap)
        var committedFirstBatch = false
        var remainingLoads = uncachedHosts.size
        var coalesceJob: Job? = null

        fun flushStaged() {
            if (committedFirstBatch || resolvedByHost.isEmpty()) return
            committedFirstBatch = true
            coalesceJob?.cancel()
            coalesceJob = null
            val ordered = candidateHosts.mapNotNull { h -> resolvedByHost[h]?.let { h to it } }
            val hadNoActive = discs.none { !it.isExiting }
            applyTargetBatch(
                resolvedBatch = ordered,
                shouldAnimate = if (hadNoActive) allowMotion else effectiveStepAnimate,
            )
        }

        coroutineScope {
            if (resolvedByHost.isNotEmpty()) {
                if (!allowMotion || hadNoActiveOnEntry) {
                    flushStaged()
                } else {
                    coalesceJob = launch {
                        delay(SEARCH_FAVICON_SWAP_COALESCE_MS)
                        flushStaged()
                    }
                }
            }
            uncachedHosts.forEach { host ->
                launch {
                    val painter = loader.load(context, host, loadSizePx)
                    remainingLoads -= 1
                    if (painter != null) {
                        resolvedByHost[host] = painter
                        if (!committedFirstBatch) {
                            if (!allowMotion ||
                                hadNoActiveOnEntry ||
                                remainingLoads <= 0 ||
                                resolvedByHost.size >= MAX_SEARCH_FAVICON_COUNT
                            ) {
                                flushStaged()
                            } else if (coalesceJob == null) {
                                coalesceJob = launch {
                                    delay(SEARCH_FAVICON_SWAP_COALESCE_MS)
                                    flushStaged()
                                }
                            }
                        } else {
                            appendSingleDisc(host, painter)
                        }
                    } else if (!committedFirstBatch && remainingLoads <= 0 && resolvedByHost.isNotEmpty()) {
                        flushStaged()
                    }
                }
            }
        }
        flushStaged()
        if (!committedFirstBatch) {
            applyTargetBatch(emptyList(), shouldAnimate = effectiveStepAnimate)
        }
    }

    val fallbackSlotWidth = maxOf(minBadgeWidth, fallbackIconSize)
    val stepWidth = (iconSize - overlap).coerceAtLeast(1.dp)
    val stepPx = remember(stepWidth, density) { with(density) { stepWidth.roundToPx() } }
    fun widthForIconCount(count: Int): Dp {
        if (count <= 0) return fallbackSlotWidth
        return maxOf(minBadgeWidth, iconSize + stepWidth * (count - 1))
    }

    val activeCount = discs.count { !it.isExiting }
    val targetWidth = widthForIconCount(activeCount)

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
        if (hasActiveDiscs && testTagPrefix != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("${testTagPrefix}_stack"),
            )
        }

        val fallbackP = fallbackPresence.value
        if (!hasActiveDiscs || fallbackP > 0.001f) {
            val fallbackFrame = if (hasActiveDiscs) {
                searchFaviconDiscExit(presence = fallbackP, tuckBehind = false)
            } else if (fallbackP < 1f) {
                searchFaviconLoadReveal(progress = fallbackP, index = 0)
            } else {
                null
            }
            Box(
                modifier = Modifier
                    .zIndex(if (hasActiveDiscs) 0f else 10f)
                    .width(fallbackSlotWidth)
                    .height(containerHeight)
                    .then(
                        if (!hasActiveDiscs && testTagPrefix != null) {
                            Modifier.testTag("${testTagPrefix}_fallback")
                        } else {
                            Modifier
                        }
                    )
                    .then(
                        if (fallbackFrame != null) {
                            Modifier.graphicsLayer {
                                alpha = fallbackFrame.alpha
                                translationX = fallbackFrame.translationXFraction * size.width
                                translationY = fallbackFrame.translationYFraction * size.height
                                scaleX = fallbackFrame.scale
                                scaleY = fallbackFrame.scale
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
        }

        discs.forEach { disc ->
            key(disc.id) {
                AnimatedBadgeDiscItem(
                    disc = disc,
                    outerSize = iconSize,
                    stepPx = stepPx,
                    ringColor = ringColor,
                    ringWidth = ringWidth,
                    allowMotion = allowMotion,
                    testTagPrefix = testTagPrefix,
                    onExitFinished = { finishedId ->
                        discs = discs.filterNot { it.id == finishedId && it.isExiting }
                    },
                )
            }
        }
    }
}


