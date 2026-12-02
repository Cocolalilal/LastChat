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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.CoroutineScope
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
 * Tier 3 seamless sandboxed WebView host for bespoke interactive visuals (Chess, games,
 * custom SVG/Canvas simulations) and MCP Apps (`ui://`).
 *
 * Design highlights:
 * - Zero heavy header bar! Only a discreet translucent floating expand circle in the top-right corner.
 * - Adapts background seamlessly to AMOLED / light canvas (or frosted surface over character wallpapers).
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
    val cardRadius = concentricChildRadius(fallback = 20.dp)
    val transparentCanvas = !env.hasCustomBackground && !env.insideBubble
    val cssVars = rememberLastChatWebCssVars(
        outerRadiusDp = cardRadius.value,
        transparentCanvas = transparentCanvas,
    )

    var measuredHeightDp by remember(rawHtml, requestedHeightDp) {
        mutableStateOf((requestedHeightDp ?: 300).coerceIn(120, 620).dp)
    }
    var fullscreenOpen by remember { mutableStateOf(false) }

    val fullHtml = remember(rawHtml, cssVars, isMcpApp, initialData, transparentCanvas) {
        buildSandboxedLastChatHtml(
            rawHtml = rawHtml,
            cssVars = cssVars,
            isMcpApp = isMcpApp,
            initialData = initialData,
            transparentCanvas = transparentCanvas,
        )
    }

    val expandInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cardRadius)),
    ) {
        SandboxedWebViewHost(
            surfaceId = surfaceId,
            html = fullHtml,
            mcpServerId = mcpServerId,
            onMeasuredHeightDp = { h ->
                val clamped = h.coerceIn(120, 640).dp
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
            modifier = Modifier
                .fillMaxWidth()
                .height(measuredHeightDp),
        )

        // Discreet floating translucent expand pill in top-right (zero header bar!)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(30.dp)
                .lastChatBouncyPressScale(expandInteraction, pressedScale = 0.85f)
                .clip(CircleShape)
                .background(scheme.surfaceContainerHigh.copy(alpha = 0.72f))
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
                    html = fullHtml,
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxedWebViewHost(
    surfaceId: String,
    html: String,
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

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var lastLoadedHtml by remember { mutableStateOf<String?>(null) }

    val bridge = remember(haptics, scope, surfaceId) {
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
        val escaped = payload
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\n", "\\n")
            .replace("\r", "")
        webViewProvider()?.evaluateJavascript(
            "window.dispatchEvent(new MessageEvent('message', { data: JSON.parse('$escaped') }));",
            null,
        )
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
    private val onAskAi: (String, String, String) -> Unit,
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
    fun askAi(requestId: String, prompt: String, stateJson: String) {
        onAskAi(requestId, prompt, stateJson)
    }

    @JavascriptInterface
    fun callMcpTool(requestId: String, toolName: String, argsJson: String) {
        onMcpRpc(requestId, toolName, argsJson)
    }
}

internal fun buildSandboxedLastChatHtml(
    rawHtml: String,
    cssVars: String,
    isMcpApp: Boolean,
    initialData: JsonElement? = null,
    transparentCanvas: Boolean = true,
): String {
    val csp = if (isMcpApp) {
        "default-src 'none'; script-src 'unsafe-inline' 'unsafe-eval'; style-src 'unsafe-inline'; img-src data: https: blob:; font-src data: https:; connect-src 'none';"
    } else {
        "default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data: https:; font-src data:; connect-src 'none';"
    }
    val initialDataJson = initialData?.toString() ?: "null"
    val bodyPad = if (transparentCanvas) "2px" else "12px"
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
              setTimeout(reportHeight, 450);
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
