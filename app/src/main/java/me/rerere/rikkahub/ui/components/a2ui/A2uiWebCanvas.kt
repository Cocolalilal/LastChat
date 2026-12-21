package me.rerere.rikkahub.ui.components.a2ui

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import me.rerere.rikkahub.data.ai.a2ui.A2uiJson
import me.rerere.rikkahub.data.ai.a2ui.isSafeA2uiUrl
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.modifier.lastChatSheetContainerColor
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy
import me.rerere.rikkahub.ui.theme.AppShapes

/**
 * Snapshot extracted from an in-flight streaming HTML document for flicker-free DOM morphing.
 */
internal data class StreamingHtmlSnapshot(
    val stylesCss: String,
    val bodyHtml: String,
    val bodyClass: String = "",
    val bodyStyle: String = "",
    val scripts: List<String>,
    val hasUnclosedStyle: Boolean,
    val hasUnclosedScript: Boolean,
    val hasVisibleDom: Boolean,
) {
    /** Reveal live DOM only once initial `<style>` is closed (zero FOUC) and real visible markup exists. */
    val readyToRevealLive: Boolean get() = hasVisibleDom && !hasUnclosedStyle
}

private val styleBlockRegex = Regex("<style\\b[^>]*>([\\s\\S]*?)</style>", RegexOption.IGNORE_CASE)
private val openStyleTailRegex = Regex("<style\\b[^>]*>[\\s\\S]*$", RegexOption.IGNORE_CASE)
private val scriptBlockRegex = Regex("<script\\b[^>]*>([\\s\\S]*?)</script>", RegexOption.IGNORE_CASE)
private val openScriptTailRegex = Regex("<script\\b[^>]*>[\\s\\S]*$", RegexOption.IGNORE_CASE)
private val bodyOpenTagRegex = Regex("<body\\b([^>]*)>", RegexOption.IGNORE_CASE)
private val classAttrRegex = Regex("\\bclass\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')", RegexOption.IGNORE_CASE)
private val styleAttrRegex = Regex("\\bstyle\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')", RegexOption.IGNORE_CASE)
private val htmlCommentRegex = Regex("<!--[\\s\\S]*?-->")
private val visibleMarkupTagRegex = Regex(
    "<(?:svg|path|rect|circle|ellipse|polygon|polyline|line|button|input|select|textarea|table|img|h[1-6]|li|label|meter|progress)\\b",
    RegexOption.IGNORE_CASE,
)

/**
 * Splits partial or complete HTML into closed `<style>` CSS, safe script-free `bodyHtml`
 * (preserving `<body>` class/style and stripping incomplete trailing tags/comments), and
 * closed `<script>` bodies (executed only once finalized).
 */
internal fun analyzeStreamingHtml(rawHtml: String): StreamingHtmlSnapshot {
    if (rawHtml.isBlank()) {
        return StreamingHtmlSnapshot(
            stylesCss = "",
            bodyHtml = "",
            scripts = emptyList(),
            hasUnclosedStyle = false,
            hasUnclosedScript = false,
            hasVisibleDom = false,
        )
    }

    val styles = mutableListOf<String>()
    val scripts = mutableListOf<String>()

    var working = rawHtml

    // 1. Collect closed <style> blocks and strip them from body markup
    working = styleBlockRegex.replace(working) { m ->
        val css = m.groupValues[1].trim()
        if (css.isNotEmpty()) styles += css
        ""
    }
    val hasUnclosedStyle = openStyleTailRegex.containsMatchIn(working)
    if (hasUnclosedStyle) {
        working = openStyleTailRegex.replace(working, "")
    }

    // 2. Collect closed <script> blocks (held until finalize) and strip any open <script> tail
    working = scriptBlockRegex.replace(working) { m ->
        val js = m.groupValues[1].trim()
        if (js.isNotEmpty()) scripts += js
        ""
    }
    val hasUnclosedScript = openScriptTailRegex.containsMatchIn(working)
    if (hasUnclosedScript) {
        working = openScriptTailRegex.replace(working, "")
    }

    // Extract optional class/style from <body> before stripping wrapper tags
    val bodyTagAttrs = bodyOpenTagRegex.find(working)?.groupValues?.getOrNull(1).orEmpty()
    val bodyClass = classAttrRegex.find(bodyTagAttrs)?.let { m ->
        m.groupValues[1].ifEmpty { m.groupValues[2] }
    }.orEmpty().trim()
    val bodyStyle = styleAttrRegex.find(bodyTagAttrs)?.let { m ->
        m.groupValues[1].ifEmpty { m.groupValues[2] }
    }.orEmpty().trim()

    // 3. Strip outer document wrapper tags (keep inner body content cleanly)
    working = working
        .replace(Regex("<!doctype[^>]*>", RegexOption.IGNORE_CASE), "")
        .replace(Regex("<head\\b[^>]*>[\\s\\S]*?</head>", RegexOption.IGNORE_CASE), "")
        .replace(Regex("<head\\b[^>]*>[\\s\\S]*$", RegexOption.IGNORE_CASE), "")
        .replace(Regex("</?(?:html|body)\\b[^>]*>", RegexOption.IGNORE_CASE), "")

    // 4. Trim incomplete trailing HTML comment `<!-- ...`
    val lastCommentOpen = working.lastIndexOf("<!--")
    if (lastCommentOpen >= 0 && working.indexOf("-->", lastCommentOpen + 4) < 0) {
        working = working.substring(0, lastCommentOpen)
    }

    // 5. Trim incomplete trailing tag `<div class="...` or `</di`
    val lastLt = working.lastIndexOf('<')
    val lastGt = working.lastIndexOf('>')
    if (lastLt > lastGt) {
        working = working.substring(0, lastLt)
    }

    val bodyHtml = working.trim()

    // 6. Determine whether real visible UI content exists yet (vs. empty <canvas> / blank wrapper)
    val withoutComments = htmlCommentRegex.replace(bodyHtml, "")
    val plainText = withoutComments
        .replace(Regex("<[^>]+>"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
    val hasVisibleDom = plainText.length >= 2 || visibleMarkupTagRegex.containsMatchIn(withoutComments)

    return StreamingHtmlSnapshot(
        stylesCss = styles.joinToString("\n"),
        bodyHtml = bodyHtml,
        bodyClass = bodyClass,
        bodyStyle = bodyStyle,
        scripts = scripts,
        hasUnclosedStyle = hasUnclosedStyle,
        hasUnclosedScript = hasUnclosedScript,
        hasVisibleDom = hasVisibleDom,
    )
}

/**
 * Tier 3 seamless sandboxed WebView host for bespoke interactive visuals (Chess, games,
 * custom SVG/Canvas simulations) and MCP Apps (`ui://`).
 *
 * Design highlights:
 * - Zero heavy header bar! Only a discreet translucent floating expand circle in the top-right corner.
 * - Adapts background seamlessly to AMOLED / light canvas (or frosted surface over character wallpapers).
 * - Progressive live streaming mode: mounts ONE persistent shell WebView and feeds throttled
 *   in-place DOM morphing patches so styled HTML/SVG elements glide in live without reloads or FOUC,
 *   then executes scripts seamlessly in-place the moment streaming finishes.
 * - Exposes `window.lastchat.askAi(prompt, state)` so games like Chess play against the active
 *   LastChat character live right inside the same board!
 */
@Composable
internal fun A2uiSandboxedWebCanvas(
    surfaceId: String,
    rawHtml: String,
    title: String?,
    isMcpApp: Boolean,
    mcpServerId: String? = null,
    initialData: JsonElement? = null,
    requestedHeightDp: Int? = null,
    isStreaming: Boolean = false,
    onAction: (name: String, payload: JsonObject) -> Unit,
    onStateChange: (path: String, value: JsonElement) -> Unit,
    onRequestAiTurn: (suspend (surfaceId: String, prompt: String, stateJson: JsonElement?) -> Result<JsonElement>)? = null,
    onMcpToolCall: (suspend (serverId: String, toolName: String, args: JsonObject) -> Result<JsonElement>)? = null,
    onCopy: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val env = LocalA2uiEnvironment.current
    val haptics = rememberPremiumHaptics()
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val cardRadius = concentricChildRadius(fallback = 20.dp)
    val transparentCanvas = !env.hasCustomBackground && !env.insideBubble
    val cssVars = rememberLastChatWebCssVars(
        outerRadiusDp = cardRadius.value,
        transparentCanvas = transparentCanvas,
    )

    // Remember whether this WebCanvas entered via live streaming so we keep ONE persistent shell
    // WebView across streaming -> finalized with zero reload or flash.
    val startedStreaming = remember(surfaceId) { isStreaming }
    val streamSnapshot = remember(rawHtml, startedStreaming, isStreaming) {
        if (startedStreaming) analyzeStreamingHtml(rawHtml) else null
    }

    val initialDefaultHeight = when {
        startedStreaming && isStreaming -> (requestedHeightDp ?: 156).coerceIn(112, 760)
        else -> (requestedHeightDp ?: 300).coerceIn(120, 760)
    }
    var measuredHeightDp by remember(surfaceId, requestedHeightDp) {
        mutableStateOf(initialDefaultHeight.dp)
    }
    val animatedHeightDp by animateDpAsState(
        targetValue = measuredHeightDp,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.82f, stiffness = 320f),
        label = "a2ui_web_height",
    )
    var shellReady by remember(surfaceId) { mutableStateOf(!startedStreaming) }
    var fullscreenOpen by remember { mutableStateOf(false) }

    val fullHtml = if (startedStreaming) {
        remember(cssVars, isMcpApp, initialData, transparentCanvas, reduceMotion) {
            buildLiveStreamingShellHtml(
                cssVars = cssVars,
                isMcpApp = isMcpApp,
                initialData = initialData,
                transparentCanvas = transparentCanvas,
                reduceMotion = reduceMotion,
            )
        }
    } else {
        remember(rawHtml, cssVars, isMcpApp, initialData, transparentCanvas) {
            buildSandboxedLastChatHtml(
                rawHtml = rawHtml,
                cssVars = cssVars,
                isMcpApp = isMcpApp,
                initialData = initialData,
                transparentCanvas = transparentCanvas,
            )
        }
    }

    val fullscreenHtml = remember(rawHtml, cssVars, isMcpApp, initialData, transparentCanvas) {
        buildSandboxedLastChatHtml(
            rawHtml = rawHtml,
            cssVars = cssVars,
            isMcpApp = isMcpApp,
            initialData = initialData,
            transparentCanvas = transparentCanvas,
        )
    }

    val showShimmerOverlay = startedStreaming && isStreaming && (
        !shellReady || streamSnapshot?.readyToRevealLive != true
    )

    val expandInteraction = remember { MutableInteractionSource() }
    val streamDotAlpha = if (reduceMotion || !isStreaming) {
        0.7f
    } else {
        val transition = rememberInfiniteTransition(label = "a2ui_web_stream_dot")
        transition.animateFloat(
            initialValue = 0.28f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
            label = "a2ui_web_dot_alpha",
        ).value
    }

    val showInlineTopTitle = remember(title, rawHtml) {
        val t = title?.trim().orEmpty()
        if (t.isBlank()) {
            false
        } else {
            val escaped = Regex.escape(t)
            !Regex(">\\s*$escaped\\s*<", RegexOption.IGNORE_CASE).containsMatchIn(rawHtml)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Non-overlapping top utility strip: never collides with top-right HUD / scores / controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (showInlineTopTitle && !title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Box(modifier = Modifier.weight(1f))
            }

            Box(
                modifier = Modifier.size(30.dp),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = isStreaming && !showShimmerOverlay,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(180)),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(streamDotAlpha)
                            .clip(CircleShape)
                            .background(scheme.primary),
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = !isStreaming,
                    enter = fadeIn(tween(220)) + scaleIn(
                        initialScale = 0.85f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
                    ),
                    exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.85f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .lastChatBouncyPressScale(expandInteraction, pressedScale = 0.85f)
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHigh.copy(alpha = 0.76f))
                            .border(0.5.dp, scheme.outlineVariant.copy(alpha = 0.4f), CircleShape)
                            .clickable(
                                interactionSource = expandInteraction,
                                indication = null,
                            ) {
                                haptics.perform(HapticPattern.Pop)
                                fullscreenOpen = true
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = "Expand",
                            tint = scheme.onSurface.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(animatedHeightDp)
                .clip(RoundedCornerShape(cardRadius)),
        ) {
            key(surfaceId) {
                SandboxedWebViewHost(
                    surfaceId = surfaceId,
                    html = fullHtml,
                    rawHtml = rawHtml,
                    fallbackFullHtml = fullscreenHtml,
                    liveStreamingMode = startedStreaming,
                    isStreaming = isStreaming,
                    streamSnapshot = streamSnapshot,
                    onShellReady = { shellReady = true },
                    mcpServerId = mcpServerId,
                    onMeasuredHeightDp = { h ->
                        val minH = if (isStreaming) 88 else 120
                        val clamped = h.coerceIn(minH, 760).dp
                        if (clamped != measuredHeightDp) {
                            measuredHeightDp = clamped
                        }
                    },
                    onAction = onAction,
                    onStateChange = onStateChange,
                    onRequestAiTurn = onRequestAiTurn,
                    onMcpToolCall = onMcpToolCall,
                    onCopy = onCopy,
                    onToast = onToast,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Calm breathing canvas silhouette while initial <style> or pure-JS <canvas> streams
            androidx.compose.animation.AnimatedVisibility(
                visible = showShimmerOverlay,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(260)),
                modifier = Modifier.fillMaxSize(),
            ) {
                A2uiWebStreamingOverlay(
                    title = title,
                    pulseAlpha = streamDotAlpha,
                    hasCustomBackground = env.hasCustomBackground,
                )
            }
        }
    }

    if (fullscreenOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { fullscreenOpen = false },
            sheetState = sheetState,
            shape = AppShapes.BottomSheet,
            containerColor = lastChatSheetContainerColor(),
            sheetGesturesEnabled = false,
            dragHandle = {},
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.9f)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = title?.takeIf { it.isNotBlank() } ?: if (isMcpApp) "MCP App" else "Interactive View",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        haptics.perform(HapticPattern.Pop)
                        fullscreenOpen = false
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = scheme.onSurfaceVariant,
                        )
                    }
                }
                SandboxedWebViewHost(
                    surfaceId = surfaceId,
                    html = fullscreenHtml,
                    rawHtml = rawHtml,
                    fallbackFullHtml = fullscreenHtml,
                    liveStreamingMode = false,
                    isStreaming = false,
                    streamSnapshot = null,
                    onShellReady = {},
                    mcpServerId = mcpServerId,
                    onMeasuredHeightDp = {},
                    onAction = onAction,
                    onStateChange = onStateChange,
                    onRequestAiTurn = onRequestAiTurn,
                    onMcpToolCall = onMcpToolCall,
                    onCopy = onCopy,
                    onToast = onToast,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(AppShapes.CardSmall),
                )
            }
        }
    }
}

@Composable
private fun A2uiWebStreamingOverlay(
    title: String?,
    pulseAlpha: Float,
    hasCustomBackground: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val bgColor = if (hasCustomBackground) {
        scheme.surfaceContainerLow.copy(alpha = 0.90f)
    } else {
        scheme.surfaceContainerLow.copy(alpha = 0.52f)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .border(0.5.dp, scheme.outlineVariant.copy(alpha = 0.26f), RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!title.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(pulseAlpha)
                            .clip(CircleShape)
                            .background(scheme.primary),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.38f)
                        .height(11.dp)
                        .alpha(pulseAlpha * 0.55f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(scheme.onSurfaceVariant.copy(alpha = 0.28f)),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .alpha(0.35f + pulseAlpha * 0.28f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(scheme.surfaceContainerHigh.copy(alpha = 0.55f)),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(9.dp)
                    .alpha(pulseAlpha * 0.36f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(scheme.onSurfaceVariant.copy(alpha = 0.22f)),
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxedWebViewHost(
    surfaceId: String,
    html: String,
    rawHtml: String,
    fallbackFullHtml: String,
    liveStreamingMode: Boolean,
    isStreaming: Boolean,
    streamSnapshot: StreamingHtmlSnapshot?,
    onShellReady: () -> Unit,
    mcpServerId: String?,
    onMeasuredHeightDp: (Int) -> Unit,
    onAction: (name: String, payload: JsonObject) -> Unit,
    onStateChange: (path: String, value: JsonElement) -> Unit,
    onRequestAiTurn: (suspend (surfaceId: String, prompt: String, stateJson: JsonElement?) -> Result<JsonElement>)?,
    onMcpToolCall: (suspend (serverId: String, toolName: String, args: JsonObject) -> Result<JsonElement>)?,
    onCopy: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberPremiumHaptics()
    val scope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val currentOnHeight by rememberUpdatedState(onMeasuredHeightDp)
    val currentOnAction by rememberUpdatedState(onAction)
    val currentOnStateChange by rememberUpdatedState(onStateChange)
    val currentOnCopy by rememberUpdatedState(onCopy)
    val currentOnToast by rememberUpdatedState(onToast)
    val currentOnAiTurn by rememberUpdatedState(onRequestAiTurn)
    val currentOnMcpCall by rememberUpdatedState(onMcpToolCall)
    val currentMcpServerId by rememberUpdatedState(mcpServerId)
    val currentOnShellReady by rememberUpdatedState(onShellReady)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var lastLoadedHtml by remember { mutableStateOf<String?>(null) }
    var pageLoaded by remember { mutableStateOf(false) }
    var lastFinalizedRawHtml by remember { mutableStateOf<String?>(null) }
    var lastPushTimeMs by remember { mutableLongStateOf(0L) }
    var lastDispatchedKey by remember { mutableStateOf<String?>(null) }

    val bridge = remember(haptics, scope, surfaceId) {
        LastChatWebCanvasBridge(
            mainHandler = mainHandler,
            onShellReady = {
                pageLoaded = true
                currentOnShellReady()
            },
            onHeight = { h -> currentOnHeight(h) },
            onHaptic = { pattern ->
                val resolved = when (pattern.trim().lowercase()) {
                    "tick" -> HapticPattern.Tick
                    "thud" -> HapticPattern.Thud
                    "send" -> HapticPattern.Send
                    "success" -> HapticPattern.Success
                    "error" -> HapticPattern.Error
                    "selection" -> HapticPattern.Selection
                    else -> HapticPattern.Pop
                }
                haptics.perform(resolved)
            },
            onAction = { name, jsonStr ->
                val parsed = runCatching {
                    A2uiJson.parseToJsonElement(jsonStr) as? JsonObject
                }.getOrNull() ?: JsonObject(emptyMap())
                currentOnAction(name, parsed)
            },
            onStateChange = { path, jsonStr ->
                val parsed = runCatching { A2uiJson.parseToJsonElement(jsonStr) }
                    .getOrElse { JsonPrimitive(jsonStr) }
                currentOnStateChange(path, parsed)
            },
            onCopy = { currentOnCopy(it) },
            onToast = { currentOnToast(it) },
            onOpenUrl = { url ->
                if (isSafeA2uiUrl(url)) {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            },
            onAskAi = { reqId, prompt, stateJson ->
                val caller = currentOnAiTurn
                if (caller != null) {
                    val stateEl = stateJson.takeIf { it.isNotBlank() && it != "null" && it != "undefined" }
                        ?.let { runCatching { A2uiJson.parseToJsonElement(it) }.getOrNull() }
                    launchJsonRpcReply(
                        scope = scope,
                        webViewProvider = { webViewRef },
                        requestId = reqId,
                        call = { caller(surfaceId, prompt, stateEl) },
                    )
                } else {
                    deliverJsonRpcError(
                        webViewProvider = { webViewRef },
                        requestId = reqId,
                        message = "Live AI turn unavailable",
                    )
                }
            },
            onMcpRpc = { reqId, toolName, argsJson ->
                val server = currentMcpServerId
                val caller = currentOnMcpCall
                if (!server.isNullOrBlank() && caller != null) {
                    val argsObj = runCatching {
                        A2uiJson.parseToJsonElement(argsJson) as? JsonObject
                    }.getOrNull() ?: JsonObject(emptyMap())
                    launchJsonRpcReply(
                        scope = scope,
                        webViewProvider = { webViewRef },
                        requestId = reqId,
                        call = { caller(server, toolName, argsObj) },
                    )
                }
            },
        )
    }

    // Throttled live DOM morphing + seamless in-place script finalization
    LaunchedEffect(liveStreamingMode, pageLoaded, isStreaming, rawHtml, fallbackFullHtml, streamSnapshot) {
        if (!liveStreamingMode || !pageLoaded || streamSnapshot == null) return@LaunchedEffect
        val view = webViewRef ?: return@LaunchedEffect

        if (isStreaming) {
            if (!streamSnapshot.readyToRevealLive) return@LaunchedEffect
            val patchKey = "${streamSnapshot.stylesCss.length}:${streamSnapshot.bodyClass}:${streamSnapshot.bodyStyle}:${streamSnapshot.bodyHtml}"
            if (patchKey == lastDispatchedKey) return@LaunchedEffect

            val now = System.currentTimeMillis()
            val waitMs = 90L - (now - lastPushTimeMs)
            if (waitMs > 0L) delay(waitMs)

            val payloadJson = buildJsonObject {
                put("css", JsonPrimitive(streamSnapshot.stylesCss))
                put("bodyHtml", JsonPrimitive(streamSnapshot.bodyHtml))
                put("bodyClass", JsonPrimitive(streamSnapshot.bodyClass))
                put("bodyStyle", JsonPrimitive(streamSnapshot.bodyStyle))
            }.toString()
            val b64 = Base64.encodeToString(payloadJson.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            view.evaluateJavascript("window.__lcApplyStreamPatch && window.__lcApplyStreamPatch('$b64');", null)
            lastPushTimeMs = System.currentTimeMillis()
            lastDispatchedKey = patchKey
        } else if (lastFinalizedRawHtml == null) {
            lastFinalizedRawHtml = fallbackFullHtml
            val payloadJson = buildJsonObject {
                put("css", JsonPrimitive(streamSnapshot.stylesCss))
                put("bodyHtml", JsonPrimitive(streamSnapshot.bodyHtml))
                put("bodyClass", JsonPrimitive(streamSnapshot.bodyClass))
                put("bodyStyle", JsonPrimitive(streamSnapshot.bodyStyle))
                put("scripts", JsonArray(streamSnapshot.scripts.map { JsonPrimitive(it) }))
            }.toString()
            val b64 = Base64.encodeToString(payloadJson.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            view.evaluateJavascript("window.__lcFinalizeStream && window.__lcFinalizeStream('$b64');", null)
        } else if (lastFinalizedRawHtml != fallbackFullHtml) {
            // If final HTML or theme CSS vars changed after initial finalize (e.g. late flush or dark/light switch),
            // cleanly reload the full document so all scripts & styles match the latest state.
            lastFinalizedRawHtml = fallbackFullHtml
            view.loadDataWithBaseURL("https://lastchat.local/", fallbackFullHtml, "text/html", "UTF-8", null)
            lastLoadedHtml = fallbackFullHtml
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                removeJavascriptInterface("LastChatNative")
                destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                setBackgroundColor(AndroidColor.TRANSPARENT)
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    @Suppress("DEPRECATION")
                    allowFileAccessFromFileURLs = false
                    @Suppress("DEPRECATION")
                    allowUniversalAccessFromFileURLs = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    setSupportZoom(false)
                    builtInZoomControls = false
                    displayZoomControls = false
                }
                addJavascriptInterface(bridge, "LastChatNative")
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        pageLoaded = true
                        currentOnShellReady()
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val url = request?.url?.toString() ?: return true
                        if (request.hasGesture() && isSafeA2uiUrl(url)) {
                            runCatching {
                                ctx.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                        return true
                    }
                }
                webViewRef = this
                loadDataWithBaseURL("https://lastchat.local/", html, "text/html", "UTF-8", null)
                lastLoadedHtml = html
            }
        },
        update = { view ->
            if (!liveStreamingMode && lastLoadedHtml != html) {
                view.loadDataWithBaseURL("https://lastchat.local/", html, "text/html", "UTF-8", null)
                lastLoadedHtml = html
            }
        },
        modifier = modifier,
    )
}

private fun launchJsonRpcReply(
    scope: CoroutineScope,
    webViewProvider: () -> WebView?,
    requestId: String,
    call: suspend () -> Result<JsonElement>,
) {
    scope.launch(Dispatchers.IO) {
        val res = call()
        val payload = res.fold(
            onSuccess = { el ->
                buildJsonObject {
                    put("jsonrpc", JsonPrimitive("2.0"))
                    put("id", JsonPrimitive(requestId))
                    put("result", el)
                }.toString()
            },
            onFailure = { err ->
                buildJsonObject {
                    put("jsonrpc", JsonPrimitive("2.0"))
                    put("id", JsonPrimitive(requestId))
                    put("error", buildJsonObject {
                        put("code", JsonPrimitive(-32000))
                        put("message", JsonPrimitive(err.message ?: "Request failed"))
                    })
                }.toString()
            },
        )
        postJsonRpcToWebView(webViewProvider, payload)
    }
}

private fun deliverJsonRpcError(
    webViewProvider: () -> WebView?,
    requestId: String,
    message: String,
) {
    val payload = buildJsonObject {
        put("jsonrpc", JsonPrimitive("2.0"))
        put("id", JsonPrimitive(requestId))
        put("error", buildJsonObject {
            put("code", JsonPrimitive(-32000))
            put("message", JsonPrimitive(message))
        })
    }.toString()
    postJsonRpcToWebView(webViewProvider, payload)
}

private fun postJsonRpcToWebView(webViewProvider: () -> WebView?, payload: String) {
    Handler(Looper.getMainLooper()).post {
        val b64 = Base64.encodeToString(payload.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        webViewProvider()?.evaluateJavascript(
            """
            (function(){
              var bytes = Uint8Array.from(atob('$b64'), function(c){ return c.charCodeAt(0); });
              var txt = new TextDecoder().decode(bytes);
              window.dispatchEvent(new MessageEvent('message', { data: JSON.parse(txt) }));
            })();
            """.trimIndent(),
            null,
        )
    }
}

private class LastChatWebCanvasBridge(
    private val mainHandler: Handler,
    private val onShellReady: () -> Unit,
    private val onHeight: (Int) -> Unit,
    private val onHaptic: (String) -> Unit,
    private val onAction: (String, String) -> Unit,
    private val onStateChange: (String, String) -> Unit,
    private val onCopy: (String) -> Unit,
    private val onToast: (String) -> Unit,
    private val onOpenUrl: (String) -> Unit,
    private val onAskAi: (String, String, String) -> Unit,
    private val onMcpRpc: (String, String, String) -> Unit,
) {
    @JavascriptInterface
    fun shellReady() {
        mainHandler.post { onShellReady() }
    }

    @JavascriptInterface
    fun updateHeight(heightCssPx: Int) {
        mainHandler.post { onHeight(heightCssPx) }
    }

    @JavascriptInterface
    fun haptic(pattern: String) {
        mainHandler.post { onHaptic(pattern) }
    }

    @JavascriptInterface
    fun sendAction(name: String, payloadJson: String) {
        mainHandler.post { onAction(name, payloadJson) }
    }

    @JavascriptInterface
    fun setState(path: String, valueJson: String) {
        mainHandler.post { onStateChange(path, valueJson) }
    }

    @JavascriptInterface
    fun copy(text: String) {
        mainHandler.post { onCopy(text) }
    }

    @JavascriptInterface
    fun toast(message: String) {
        mainHandler.post { onToast(message) }
    }

    @JavascriptInterface
    fun openUrl(url: String) {
        mainHandler.post { onOpenUrl(url) }
    }

    @JavascriptInterface
    fun askAi(requestId: String, prompt: String, stateJson: String) {
        onAskAi(requestId, prompt, stateJson)
    }

    @JavascriptInterface
    fun callMcpTool(requestId: String, toolName: String, argsJson: String) {
        onMcpRpc(requestId, toolName, argsJson)
    }
}

private fun buildLastChatBaseHead(
    cssVars: String,
    isMcpApp: Boolean,
    initialData: JsonElement?,
    transparentCanvas: Boolean,
): String {
    val csp = if (isMcpApp) {
        "default-src 'none'; script-src 'unsafe-inline' 'unsafe-eval'; style-src 'unsafe-inline'; img-src data: https: blob:; font-src data: https:; connect-src 'none';"
    } else {
        "default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data: https:; font-src data:; connect-src 'none';"
    }
    val initialDataJson = initialData?.toString() ?: "null"
    val bodyPad = if (transparentCanvas) "2px" else "12px"
    return """
        <meta charset="utf-8" />
        <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no" />
        <meta http-equiv="Content-Security-Policy" content="$csp" />
        <style>
          $cssVars
          *, *::before, *::after { box-sizing: border-box; -webkit-tap-highlight-color: transparent; }
          html, body {
            margin: 0;
            padding: 0;
            background: var(--lc-bg);
            color: var(--lc-text);
            font-family: -apple-system, BlinkMacSystemFont, "Google Sans Flex", "Roboto", system-ui, sans-serif;
            font-size: 14px;
            line-height: 1.45;
            overflow-x: hidden;
          }
          body { padding: $bodyPad; }
          button, input, select, textarea { font: inherit; color: var(--lc-text); }
          button {
            background: var(--lc-surface);
            border: 1px solid var(--lc-border);
            border-radius: 999px;
            padding: 7px 14px;
            cursor: pointer;
            transition: transform 130ms ease, background 130ms ease;
          }
          button:active { transform: scale(0.95); }
          a { color: var(--lc-primary); }
        </style>
        <script>
          (function() {
            const nativeBridge = window.LastChatNative || null;
            window.__LASTCHAT_INITIAL_DATA__ = $initialDataJson;
            function createRpcPromise(invoke) {
              return new Promise(function(resolve, reject) {
                if (!nativeBridge) return reject(new Error('No native bridge'));
                var id = 'lc_' + Math.random().toString(36).slice(2) + '_' + Date.now();
                function onMsg(ev) {
                  if (ev && ev.data && ev.data.id === id) {
                    window.removeEventListener('message', onMsg);
                    if (ev.data.error) reject(new Error(ev.data.error.message || 'RPC error'));
                    else resolve(ev.data.result);
                  }
                }
                window.addEventListener('message', onMsg);
                invoke(id);
              });
            }
            window.lastchat = {
              haptic: function(pattern) {
                if (nativeBridge) nativeBridge.haptic(String(pattern || 'pop'));
              },
              sendAction: function(name, payload) {
                if (nativeBridge) nativeBridge.sendAction(String(name || 'action'), JSON.stringify(payload || {}));
              },
              setState: function(path, value) {
                if (nativeBridge) nativeBridge.setState(String(path || ''), JSON.stringify(value));
              },
              copy: function(text) {
                if (nativeBridge) nativeBridge.copy(String(text || ''));
              },
              toast: function(msg) {
                if (nativeBridge) nativeBridge.toast(String(msg || ''));
              },
              openUrl: function(url) {
                if (nativeBridge) nativeBridge.openUrl(String(url || ''));
              },
              askAi: function(prompt, state) {
                return createRpcPromise(function(id) {
                  nativeBridge.askAi(id, String(prompt || ''), JSON.stringify(state === undefined ? null : state));
                });
              },
              callMcpTool: function(toolName, args) {
                return createRpcPromise(function(id) {
                  nativeBridge.callMcpTool(id, String(toolName), JSON.stringify(args || {}));
                });
              }
            };
            if (window.parent === window && nativeBridge) {
              var origPost = window.postMessage.bind(window);
              window.parent.postMessage = function(msg) {
                if (msg && typeof msg === 'object' && msg.jsonrpc === '2.0') {
                  if (msg.method === 'tools/call' && msg.params) {
                    nativeBridge.callMcpTool(String(msg.id || ''), String(msg.params.name || ''), JSON.stringify(msg.params.arguments || {}));
                    return;
                  }
                  if (msg.method === 'ui/message' && msg.params) {
                    nativeBridge.sendAction('mcp_message', JSON.stringify(msg.params));
                    return;
                  }
                  if (msg.method === 'ui/open-link' && msg.params && msg.params.url) {
                    nativeBridge.openUrl(String(msg.params.url));
                    return;
                  }
                }
                origPost(msg, '*');
              };
            }
            window.__lcReportHeight = function() {
              if (!nativeBridge || !document.body) return;
              var bodyScroll = document.body.scrollHeight || 0;
              var bodyRect = document.body.getBoundingClientRect ? document.body.getBoundingClientRect().height : 0;
              var h = Math.ceil(Math.max(bodyScroll, bodyRect)) + 6;
              if (h > 40) nativeBridge.updateHeight(h);
            };
            window.addEventListener('load', function() {
              if (nativeBridge && nativeBridge.shellReady) nativeBridge.shellReady();
              window.__lcReportHeight();
              if (typeof ResizeObserver !== 'undefined' && document.body) {
                new ResizeObserver(window.__lcReportHeight).observe(document.body);
              }
              if (typeof MutationObserver !== 'undefined' && document.body) {
                new MutationObserver(function() {
                  requestAnimationFrame(window.__lcReportHeight);
                }).observe(document.body, { childList: true, subtree: true });
              }
              setTimeout(window.__lcReportHeight, 120);
              setTimeout(window.__lcReportHeight, 450);
            });
          })();
        </script>
    """.trimIndent()
}

/**
 * Persistent lightweight shell HTML with an in-place DOM morpher (`__lcApplyStreamPatch`) and
 * one-shot script activator (`__lcFinalizeStream`). Keeps a single WebView alive across the
 * entire stream -> finalized transition with zero reloads, zero FOUC, and smooth node reveals.
 */
internal fun buildLiveStreamingShellHtml(
    cssVars: String,
    isMcpApp: Boolean,
    initialData: JsonElement? = null,
    transparentCanvas: Boolean = true,
    reduceMotion: Boolean = false,
): String {
    val baseHead = buildLastChatBaseHead(cssVars, isMcpApp, initialData, transparentCanvas)
    val revealCss = if (reduceMotion) {
        ""
    } else {
        """
        @keyframes lcNodeReveal {
          from { opacity: 0; transform: translateY(6px) scale(0.975); }
          to { opacity: 1; transform: none; }
        }
        @keyframes lcSvgReveal {
          from { opacity: 0; }
          to { opacity: 1; }
        }
        .lc-enter {
          animation: lcNodeReveal 260ms cubic-bezier(0.22, 1, 0.36, 1) both;
        }
        .lc-enter-svg {
          animation: lcSvgReveal 220ms ease-out both;
        }
        @keyframes lcStreamShimmer {
          0% { background-position: 200% 0; }
          100% { background-position: -200% 0; }
        }
        body.lc-streaming canvas {
          background: linear-gradient(
            110deg,
            rgba(128, 128, 128, 0.08) 28%,
            rgba(128, 128, 128, 0.18) 50%,
            rgba(128, 128, 128, 0.08) 72%
          );
          background-size: 220% 100%;
          animation: lcStreamShimmer 1.6s ease-in-out infinite;
          border-radius: 12px;
        }
        """.trimIndent()
    }
    return """
        <!doctype html>
        <html>
        <head>
        $baseHead
        <style id="lc-stream-core-style">
          body.lc-streaming { pointer-events: none; user-select: none; }
          $revealCss
        </style>
        <style id="lc-stream-user-style"></style>
        <script>
          (function() {
            var lastCss = '';
            window.__lcFinalized = false;

            function decodePayload(b64) {
              var bytes = Uint8Array.from(atob(b64), function(c) { return c.charCodeAt(0); });
              return JSON.parse(new TextDecoder().decode(bytes));
            }

            function syncAttributes(target, source) {
              var oldAttrs = target.attributes;
              for (var i = oldAttrs.length - 1; i >= 0; i--) {
                var name = oldAttrs[i].name;
                if (name === 'class') continue;
                if (!source.hasAttribute(name)) target.removeAttribute(name);
              }
              var newAttrs = source.attributes;
              for (var j = 0; j < newAttrs.length; j++) {
                var attr = newAttrs[j];
                if (attr.name === 'class') continue;
                if (target.getAttribute(attr.name) !== attr.value) {
                  target.setAttribute(attr.name, attr.value);
                }
              }
              var activeAnimClass = target.classList && target.classList.contains('lc-enter')
                ? 'lc-enter'
                : (target.classList && target.classList.contains('lc-enter-svg') ? 'lc-enter-svg' : '');
              var nextClass = source.getAttribute('class') || '';
              var targetClass = (target.getAttribute('class') || '').replace(/\blc-enter(?:-svg)?\b/g, '').trim();
              if (targetClass !== nextClass.trim()) {
                var merged = activeAnimClass
                  ? (nextClass ? nextClass + ' ' + activeAnimClass : activeAnimClass)
                  : nextClass;
                target.setAttribute('class', merged);
              }
            }

            function attachReveal(node) {
              if (!node || node.nodeType !== 1 || !node.classList) return;
              var tag = node.nodeName.toLowerCase();
              if (tag === 'br' || tag === 'style' || tag === 'script' || tag === 'defs') return;
              var isSvgChild = node.namespaceURI === 'http://www.w3.org/2000/svg' && tag !== 'svg';
              var cls = isSvgChild ? 'lc-enter-svg' : 'lc-enter';
              node.classList.add(cls);
              var cleanup = function() {
                if (node.classList) node.classList.remove(cls);
              };
              node.addEventListener('animationend', cleanup, { once: true });
              setTimeout(cleanup, 340);
            }

            function morphChildren(targetParent, sourceParent, animateNew) {
              var nextNodes = Array.prototype.slice.call(sourceParent.childNodes);
              var curIdx = 0;

              for (var i = 0; i < nextNodes.length; i++) {
                var nextNode = nextNodes[i];
                var existing = targetParent.childNodes[curIdx];

                if (!existing) {
                  var appended = targetParent.appendChild(nextNode);
                  if (animateNew) attachReveal(appended);
                  curIdx++;
                  continue;
                }

                if (
                  existing.nodeType === nextNode.nodeType &&
                  existing.nodeName === nextNode.nodeName &&
                  existing.namespaceURI === nextNode.namespaceURI
                ) {
                  if (existing.nodeType === 3) {
                    if (existing.nodeValue !== nextNode.nodeValue) {
                      existing.nodeValue = nextNode.nodeValue;
                    }
                  } else if (existing.nodeType === 1) {
                    syncAttributes(existing, nextNode);
                    morphChildren(existing, nextNode, animateNew);
                  }
                  curIdx++;
                } else {
                  var inserted = targetParent.insertBefore(nextNode, existing);
                  if (animateNew) attachReveal(inserted);
                  curIdx++;
                }
              }

              while (targetParent.childNodes.length > curIdx) {
                targetParent.removeChild(targetParent.lastChild);
              }
            }

            function applyStyle(css) {
              var next = css || '';
              if (next !== lastCss) {
                var el = document.getElementById('lc-stream-user-style');
                if (el) el.textContent = next;
                lastCss = next;
              }
            }

            function applyBodyMeta(bodyClass, bodyStyle, streaming) {
              if (!document.body) return;
              var cls = (bodyClass || '').trim();
              if (streaming) {
                cls = cls ? (cls + ' lc-streaming') : 'lc-streaming';
              }
              document.body.className = cls;
              var st = (bodyStyle || '').trim();
              if (st) {
                document.body.setAttribute('style', st);
              } else {
                document.body.removeAttribute('style');
              }
            }

            window.__lcApplyStreamPatch = function(b64) {
              if (window.__lcFinalized) return;
              try {
                var data = decodePayload(b64);
                applyStyle(data.css);
                if (document.body) {
                  applyBodyMeta(data.bodyClass, data.bodyStyle, true);
                  var tpl = document.createElement('template');
                  tpl.innerHTML = data.bodyHtml || '';
                  morphChildren(document.body, tpl.content, true);
                }
                requestAnimationFrame(function() {
                  if (window.__lcReportHeight) window.__lcReportHeight();
                });
              } catch (e) {
                console.error('lcStreamPatch error', e);
              }
            };

            window.__lcFinalizeStream = function(b64) {
              if (window.__lcFinalized) return;
              window.__lcFinalized = true;
              try {
                var data = decodePayload(b64);
                applyStyle(data.css);
                if (document.body) {
                  applyBodyMeta(data.bodyClass, data.bodyStyle, false);
                  var tpl = document.createElement('template');
                  tpl.innerHTML = data.bodyHtml || '';
                  morphChildren(document.body, tpl.content, false);
                  var animNodes = document.body.querySelectorAll('.lc-enter, .lc-enter-svg');
                  for (var k = 0; k < animNodes.length; k++) {
                    animNodes[k].classList.remove('lc-enter', 'lc-enter-svg');
                  }
                }
                var scripts = Array.isArray(data.scripts) ? data.scripts : [];
                for (var i = 0; i < scripts.length; i++) {
                  try {
                    var s = document.createElement('script');
                    s.textContent = scripts[i];
                    (document.body || document.head).appendChild(s);
                  } catch (se) {
                    console.error('lcScript error', se);
                  }
                }
                try {
                  document.dispatchEvent(new Event('DOMContentLoaded'));
                  window.dispatchEvent(new Event('load'));
                } catch (ee) {}
                if (window.__lcReportHeight) {
                  window.__lcReportHeight();
                  setTimeout(window.__lcReportHeight, 80);
                  setTimeout(window.__lcReportHeight, 320);
                }
              } catch (e) {
                console.error('lcFinalize error', e);
              }
            };
          })();
        </script>
        </head>
        <body class="lc-streaming"></body>
        </html>
    """.trimIndent()
}

internal fun buildSandboxedLastChatHtml(
    rawHtml: String,
    cssVars: String,
    isMcpApp: Boolean,
    initialData: JsonElement? = null,
    transparentCanvas: Boolean = true,
): String {
    val injectedHead = buildLastChatBaseHead(cssVars, isMcpApp, initialData, transparentCanvas)

    val trimmed = rawHtml.trim()
    return when {
        trimmed.contains("<head>", ignoreCase = true) -> {
            trimmed.replaceFirst(Regex("<head>", RegexOption.IGNORE_CASE), "<head>\n$injectedHead\n")
        }
        trimmed.contains("<html", ignoreCase = true) -> {
            val match = Regex("<html[^>]*>", RegexOption.IGNORE_CASE).find(trimmed)
            if (match != null) {
                trimmed.replaceRange(match.range, "${match.value}\n<head>\n$injectedHead\n</head>\n")
            } else {
                "$injectedHead\n$trimmed"
            }
        }
        else -> {
            """
            <!doctype html>
            <html>
            <head>
            $injectedHead
            </head>
            <body>
            $trimmed
            </body>
            </html>
            """.trimIndent()
        }
    }
}
