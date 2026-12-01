package me.rerere.rikkahub.ui.components.a2ui

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import me.rerere.rikkahub.data.ai.a2ui.A2uiJson
import me.rerere.rikkahub.data.ai.a2ui.isSafeA2uiUrl
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.modifier.lastChatSheetContainerColor
import me.rerere.rikkahub.ui.theme.AppShapes

/**
 * Tier 3 sandboxed WebView escape-hatch component inside A2UI surfaces.
 *
 * Powers both:
 * 1. `WebCanvas` — bespoke LLM-authored HTML/CSS/SVG/Canvas/JS visuals styled with injected
 *    LastChat Material You 3 CSS variables (`--lc-*`) and the `window.lastchat` tactile bridge.
 * 2. `McpApp` — third-party MCP Apps (`ui://` SEP-1865) with `postMessage` JSON-RPC bridge.
 */
@Composable
internal fun A2uiSandboxedWebCanvas(
    rawHtml: String,
    title: String?,
    isMcpApp: Boolean,
    mcpServerId: String? = null,
    initialData: JsonElement? = null,
    requestedHeightDp: Int? = null,
    onAction: (name: String, payload: JsonObject) -> Unit,
    onStateChange: (path: String, value: JsonElement) -> Unit,
    onMcpToolCall: (suspend (serverId: String, toolName: String, args: JsonObject) -> Result<JsonElement>)? = null,
    onCopy: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()
    val cardRadius = concentricChildRadius(fallback = 16.dp)
    val cssVars = rememberLastChatWebCssVars(outerRadiusDp = cardRadius.value)

    var measuredHeightDp by remember(rawHtml, requestedHeightDp) {
        mutableStateOf((requestedHeightDp ?: 260).coerceIn(120, 540).dp)
    }
    var fullscreenOpen by remember { mutableStateOf(false) }

    val fullHtml = remember(rawHtml, cssVars, isMcpApp, initialData) {
        buildSandboxedLastChatHtml(
            rawHtml = rawHtml,
            cssVars = cssVars,
            isMcpApp = isMcpApp,
            initialData = initialData,
        )
    }

    val expandInteraction = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(cardRadius),
        color = scheme.surfaceContainerHigh,
        border = lastChatSoftBorder(scheme, alpha = 0.55f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle LastChat header band matching HighlightCodeBlock / Mermaid
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.surfaceContainerHighest)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (isMcpApp) Icons.Rounded.Extension else Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = title?.takeIf { it.isNotBlank() } ?: if (isMcpApp) "MCP App" else "Interactive Canvas",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .lastChatBouncyPressScale(expandInteraction, pressedScale = 0.85f)
                        .clip(CircleShape)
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
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = "Expand",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // Sandboxed WebView body
            SandboxedWebViewHost(
                html = fullHtml,
                mcpServerId = mcpServerId,
                onMeasuredHeightDp = { h ->
                    val clamped = h.coerceIn(110, 560).dp
                    if (clamped != measuredHeightDp) {
                        measuredHeightDp = clamped
                    }
                },
                onAction = onAction,
                onStateChange = onStateChange,
                onMcpToolCall = onMcpToolCall,
                onCopy = onCopy,
                onToast = onToast,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(measuredHeightDp),
            )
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
                    .fillMaxHeight(0.88f)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = title?.takeIf { it.isNotBlank() } ?: if (isMcpApp) "MCP App" else "Interactive Canvas",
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
                    html = fullHtml,
                    mcpServerId = mcpServerId,
                    onMeasuredHeightDp = {},
                    onAction = onAction,
                    onStateChange = onStateChange,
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxedWebViewHost(
    html: String,
    mcpServerId: String?,
    onMeasuredHeightDp: (Int) -> Unit,
    onAction: (name: String, payload: JsonObject) -> Unit,
    onStateChange: (path: String, value: JsonElement) -> Unit,
    onMcpToolCall: (suspend (serverId: String, toolName: String, args: JsonObject) -> Result<JsonElement>)?,
    onCopy: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberPremiumHaptics()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val currentOnHeight by rememberUpdatedState(onMeasuredHeightDp)
    val currentOnAction by rememberUpdatedState(onAction)
    val currentOnStateChange by rememberUpdatedState(onStateChange)
    val currentOnCopy by rememberUpdatedState(onCopy)
    val currentOnToast by rememberUpdatedState(onToast)
    val currentOnMcpCall by rememberUpdatedState(onMcpToolCall)
    val currentMcpServerId by rememberUpdatedState(mcpServerId)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var lastLoadedHtml by remember { mutableStateOf<String?>(null) }

    val bridge = remember(haptics, scope) {
        LastChatWebCanvasBridge(
            mainHandler = mainHandler,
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
            onMcpRpc = { reqId, toolName, argsJson ->
                val server = currentMcpServerId
                val caller = currentOnMcpCall
                if (!server.isNullOrBlank() && caller != null) {
                    val argsObj = runCatching {
                        A2uiJson.parseToJsonElement(argsJson) as? JsonObject
                    }.getOrNull() ?: JsonObject(emptyMap())
                    launchMcpRpc(
                        scope = scope,
                        webViewProvider = { webViewRef },
                        requestId = reqId,
                        call = { caller(server, toolName, argsObj) },
                    )
                }
            },
        )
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
            if (lastLoadedHtml != html) {
                view.loadDataWithBaseURL("https://lastchat.local/", html, "text/html", "UTF-8", null)
                lastLoadedHtml = html
            }
        },
        modifier = modifier,
    )
}

private fun launchMcpRpc(
    scope: kotlinx.coroutines.CoroutineScope,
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
                        put("message", JsonPrimitive(err.message ?: "MCP call failed"))
                    })
                }.toString()
            },
        )
        Handler(Looper.getMainLooper()).post {
            val escaped = payload
                .replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\n", "\\n")
            webViewProvider()?.evaluateJavascript(
                "window.dispatchEvent(new MessageEvent('message', { data: JSON.parse('$escaped') }));",
                null,
            )
        }
    }
}

private class LastChatWebCanvasBridge(
    private val mainHandler: Handler,
    private val onHeight: (Int) -> Unit,
    private val onHaptic: (String) -> Unit,
    private val onAction: (String, String) -> Unit,
    private val onStateChange: (String, String) -> Unit,
    private val onCopy: (String) -> Unit,
    private val onToast: (String) -> Unit,
    private val onOpenUrl: (String) -> Unit,
    private val onMcpRpc: (String, String, String) -> Unit,
) {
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
    fun callMcpTool(requestId: String, toolName: String, argsJson: String) {
        onMcpRpc(requestId, toolName, argsJson)
    }
}

/**
 * Wraps LLM HTML or MCP App HTML with LastChat's live Material You 3 CSS variables,
 * strict CSP, auto-height ResizeObserver, `window.lastchat` tactile bridge, and
 * MCP Apps `postMessage` JSON-RPC compatibility.
 */
internal fun buildSandboxedLastChatHtml(
    rawHtml: String,
    cssVars: String,
    isMcpApp: Boolean,
    initialData: JsonElement? = null,
): String {
    val csp = if (isMcpApp) {
        "default-src 'none'; script-src 'unsafe-inline' 'unsafe-eval'; style-src 'unsafe-inline'; img-src data: https: blob:; font-src data: https:; connect-src 'none';"
    } else {
        "default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data: https:; font-src data:; connect-src 'none';"
    }
    val initialDataJson = initialData?.toString() ?: "null"
    val injectedHead = """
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
          body { padding: 14px; }
          button, input, select, textarea {
            font: inherit;
            color: var(--lc-text);
          }
          button {
            background: var(--lc-surface-high);
            border: 1px solid var(--lc-border);
            border-radius: var(--lc-radius-inner);
            padding: 8px 14px;
            cursor: pointer;
            transition: transform 140ms ease, background 140ms ease;
          }
          button:active { transform: scale(0.95); }
          a { color: var(--lc-primary); }
        </style>
        <script>
          (function() {
            const nativeBridge = window.LastChatNative || null;
            window.__LASTCHAT_INITIAL_DATA__ = $initialDataJson;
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
              callMcpTool: function(toolName, args) {
                return new Promise(function(resolve, reject) {
                  if (!nativeBridge) return reject(new Error('No native bridge'));
                  var id = 'lc_' + Math.random().toString(36).slice(2);
                  function onMsg(ev) {
                    if (ev && ev.data && ev.data.id === id) {
                      window.removeEventListener('message', onMsg);
                      if (ev.data.error) reject(new Error(ev.data.error.message || 'MCP error'));
                      else resolve(ev.data.result);
                    }
                  }
                  window.addEventListener('message', onMsg);
                  nativeBridge.callMcpTool(id, String(toolName), JSON.stringify(args || {}));
                });
              }
            };
            // MCP Apps (SEP-1865) postMessage shim -> LastChatNative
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
            function reportHeight() {
              if (!nativeBridge) return;
              var h = Math.ceil(Math.max(document.documentElement.scrollHeight || 0, document.body ? document.body.scrollHeight : 0));
              if (h > 40) nativeBridge.updateHeight(h);
            }
            window.addEventListener('load', function() {
              reportHeight();
              if (typeof ResizeObserver !== 'undefined' && document.body) {
                new ResizeObserver(reportHeight).observe(document.body);
              }
              setTimeout(reportHeight, 120);
              setTimeout(reportHeight, 400);
            });
          })();
        </script>
    """.trimIndent()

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
