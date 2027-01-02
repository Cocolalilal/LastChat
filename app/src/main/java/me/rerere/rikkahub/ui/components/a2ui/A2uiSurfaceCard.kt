package me.rerere.rikkahub.ui.components.a2ui

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import me.rerere.rikkahub.data.ai.a2ui.A2uiBindScope
import me.rerere.rikkahub.data.ai.a2ui.A2uiDataModel
import me.rerere.rikkahub.data.ai.a2ui.A2uiPayloadParser
import me.rerere.rikkahub.data.ai.a2ui.A2uiSurfaceSource
import me.rerere.rikkahub.data.ai.a2ui.A2uiSurfaceState
import me.rerere.rikkahub.data.ai.a2ui.booleanOrNull
import me.rerere.rikkahub.data.ai.a2ui.isSafeA2uiUrl
import me.rerere.rikkahub.data.ai.a2ui.stringOrNull
import me.rerere.rikkahub.data.ai.mcp.McpManager
import me.rerere.rikkahub.ui.components.chat.LocalMessageBubbleShape
import me.rerere.rikkahub.ui.components.ui.ToastType
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.modifier.lastChatSheetContainerColor
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy
import me.rerere.rikkahub.ui.theme.AppShapes
import me.rerere.rikkahub.ui.theme.LocalOpticalFrame
import me.rerere.rikkahub.ui.theme.OpticalFrame
import org.koin.compose.koinInject

internal data class A2uiModalRequest(
    val title: String?,
    val contentChildId: String,
    val scope: A2uiBindScope,
)

internal data class A2uiRenderContext(
    val surface: A2uiSurfaceState,
    val dataModel: JsonObject,
    val workspaceId: String?,
    val busyActionKey: String?,
    val isStreaming: Boolean = false,
    val onUpdateData: (path: String, value: JsonElement) -> Unit,
    val onAppendArray: (path: String, item: JsonElement) -> Unit,
    val onRemoveArray: (path: String, index: Int) -> Unit,
    val onAction: (action: JsonElement, scope: A2uiBindScope) -> Unit,
    val onWebAction: (name: String, payload: JsonObject) -> Unit,
    val onRequestAiTurn: (suspend (surfaceId: String, prompt: String, stateJson: JsonElement?) -> Result<JsonElement>)?,
    val onOpenModal: (A2uiModalRequest) -> Unit,
    val onCopy: (String) -> Unit,
    val onToast: (String) -> Unit,
    val onMcpToolCall: (suspend (serverId: String, toolName: String, args: JsonObject) -> Result<JsonElement>)?,
)

private val AutoBorderlessRootTypes = setOf(
    "PhotoCollage",
    "ShowcaseCard",
    "SourceCard",
    "Carousel",
    "Image",
    "DataTable",
    "WebCanvas",
    "McpApp",
)

private val EditorialPassiveTypes = setOf(
    "PhotoCollage",
    "ShowcaseCard",
    "Carousel",
    "Image",
    "DataTable",
    "MetricCard",
    "ProgressRing",
    "Divider",
    "Text",
    "Markdown",
    "Badge",
    "Row",
    "Column",
    "BentoGrid",
    "List",
)

private val EditorialVisualAnchorTypes = setOf(
    "PhotoCollage",
    "ShowcaseCard",
    "Carousel",
    "Image",
    "DataTable",
    "MetricCard",
    "ProgressRing",
)

internal fun isEditorialBorderlessTree(surface: A2uiSurfaceState): Boolean {
    val rootId = surface.effectiveRootId()
    val root = surface.components[rootId] ?: return false
    if (root.type in AutoBorderlessRootTypes) return true
    if (root.type !in setOf("Row", "Column", "BentoGrid", "List")) return false
    if (surface.components.isEmpty()) return false
    var hasVisualAnchor = false
    val queue = ArrayDeque<String>()
    val seen = hashSetOf<String>()
    queue.add(rootId)
    while (queue.isNotEmpty()) {
        val id = queue.removeFirst()
        if (!seen.add(id)) continue
        val node = surface.components[id] ?: continue
        if (node.type !in EditorialPassiveTypes) return false
        if (node.type in EditorialVisualAnchorTypes) hasVisualAnchor = true
        node.children.forEach { queue.add(it) }
        node.template?.componentId?.let { queue.add(it) }
    }
    return hasVisualAnchor
}

/**
 * Editorial, canvas-integrated LastChat A2UI surface rendered seamlessly inline inside assistant turns
 * (both from inline ```lastchat-ui``` Markdown blocks and from `render_ui` / MCP tool results).
 *
 * Adapts automatically to the active chat surface:
 * - Clean AMOLED / light canvas (no custom wallpaper, non-bubble mode): transparent hairline frame or
 *   completely borderless for editorial media/showcase/game surfaces — zero heavy outer box or header bar.
 * - Custom character background image: legible translucent frosted `surfaceContainerLow` card.
 * - Bubble mode (`GroupedMessageBubble`): blends directly into the parent bubble with zero double-boxing.
 */
@Composable
fun A2uiSurfaceCard(
    initialSurface: A2uiSurfaceState,
    workspaceId: String? = null,
    onSendMessage: ((String) -> Unit)? = null,
    isStreaming: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val env = LocalA2uiEnvironment.current
    val effectiveWorkspaceId = workspaceId ?: env.workspaceId
    val effectiveSendMessage = onSendMessage ?: env.onSendMessage
    val effectiveAiTurn = env.onRequestAiTurn
    val reduceMotion = LocalMotionPolicy.current.reduceMotion

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val toaster = LocalToaster.current
    val haptics = rememberPremiumHaptics()
    val scope = rememberCoroutineScope()
    val mcpManager = koinInject<McpManager>()

    // Derive active surface synchronously so streaming -> finalized transitions never lag by a frame
    var localPatchedSurface by remember(initialSurface) { mutableStateOf<A2uiSurfaceState?>(null) }
    val surface = localPatchedSurface ?: initialSurface
    var dataModel by remember(initialSurface.surfaceId) { mutableStateOf(initialSurface.dataModel) }
    var lastInitialDataModel by remember(initialSurface.surfaceId) { mutableStateOf(initialSurface.dataModel) }
    if (initialSurface.dataModel != lastInitialDataModel) {
        lastInitialDataModel = initialSurface.dataModel
        dataModel = initialSurface.dataModel
    }
    var busyActionKey by remember { mutableStateOf<String?>(null) }
    var activeModal by remember { mutableStateOf<A2uiModalRequest?>(null) }
    var fullscreenOpen by remember { mutableStateOf(false) }
    var inlineActionError by remember(surface.surfaceId) { mutableStateOf<String?>(null) }

    fun copyText(text: String) {
        if (text.isBlank()) return
        scope.launch {
            runCatching {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("LastChat UI", text)))
            }
            haptics.perform(HapticPattern.Pop)
            toaster.show("Copied", type = ToastType.Success)
        }
    }

    fun showToast(msg: String, type: ToastType = ToastType.Info) {
        if (msg.isNotBlank()) toaster.show(msg, type = type)
    }

    fun resolveActionContext(rawContext: JsonElement?, bindScope: A2uiBindScope): Map<String, String> =
        A2uiDataModel.resolveActionContext(rawContext, dataModel, bindScope)

    fun handleAction(actionEl: JsonElement, bindScope: A2uiBindScope) {
        val obj = actionEl as? JsonObject ?: run {
            val text = (actionEl as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            if (text.isNotBlank()) {
                haptics.perform(HapticPattern.Send)
                effectiveSendMessage(text)
            }
            return
        }

        val actionType = obj.stringOrNull("type")?.trim()?.lowercase().orEmpty()
        val actionName = obj.stringOrNull("name")?.trim().orEmpty()

        when (actionType) {
            "update_data", "set_state", "update" -> {
                val path = obj.stringOrNull("path") ?: obj.stringOrNull("bind") ?: return
                val rawVal = obj["value"]
                val resolvedVal = A2uiDataModel.resolveElement(rawVal, dataModel, bindScope) ?: rawVal ?: JsonPrimitive("")
                haptics.perform(HapticPattern.Pop)
                dataModel = A2uiDataModel.setAtPointer(dataModel, path, resolvedVal, bindScope)
            }

            "copy" -> {
                val text = A2uiDataModel.resolveString(obj["value"] ?: obj["text"], dataModel, bindScope)
                copyText(text)
            }

            "toast" -> {
                val msg = A2uiDataModel.resolveString(obj["message"] ?: obj["text"], dataModel, bindScope)
                haptics.perform(HapticPattern.Pop)
                showToast(msg)
            }

            "open_url" -> {
                val url = A2uiDataModel.resolveString(obj["url"], dataModel, bindScope)
                if (isSafeA2uiUrl(url)) {
                    haptics.perform(HapticPattern.Pop)
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                } else {
                    haptics.perform(HapticPattern.Error)
                    showToast("Blocked unsafe URL", ToastType.Warning)
                }
            }

            "navigate_chat" -> {
                val convId = A2uiDataModel.resolveString(
                    obj["conv_id"] ?: obj["convId"],
                    dataModel,
                    bindScope,
                ).trim()
                val msgId = A2uiDataModel.resolveString(
                    obj["msg_id"] ?: obj["msgId"],
                    dataModel,
                    bindScope,
                ).trim().takeIf { it.isNotBlank() }
                if (convId.isBlank()) {
                    haptics.perform(HapticPattern.Error)
                    inlineActionError = "Missing conversation ID"
                    return
                }
                val navigateChat = env.onNavigateChat
                if (navigateChat == null) {
                    haptics.perform(HapticPattern.Error)
                    inlineActionError = "Source navigation is unavailable here"
                    return
                }
                scope.launch {
                    val result = navigateChat(convId, msgId)
                    result.onSuccess {
                        inlineActionError = null
                        haptics.perform(HapticPattern.Pop)
                    }.onFailure { err ->
                        haptics.perform(HapticPattern.Error)
                        inlineActionError = err.message ?: "Source conversation is unavailable"
                    }
                }
            }

            "ai_turn", "ask_ai" -> {
                val callback = effectiveAiTurn
                if (callback == null) {
                    // Graceful fallback to sending a regular follow-up message
                    val fallbackPrompt = A2uiDataModel.resolveString(
                        obj["prompt"] ?: obj["message"],
                        dataModel,
                        bindScope,
                    ).trim()
                    if (fallbackPrompt.isNotBlank()) {
                        haptics.perform(HapticPattern.Send)
                        effectiveSendMessage(fallbackPrompt)
                    }
                    return
                }

                val prompt = A2uiDataModel.resolveString(
                    obj["prompt"] ?: obj["message"],
                    dataModel,
                    bindScope,
                ).trim().ifBlank { "Respond to the user's latest interaction in this widget." }

                val statePaths = (obj["statePaths"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                    .orEmpty()
                val stateSnapshot: JsonElement = if (statePaths.isNotEmpty()) {
                    buildJsonObject {
                        statePaths.forEach { p ->
                            val value = A2uiDataModel.getAtPointer(dataModel, p, bindScope)
                            if (value != null) put(p.removePrefix("/"), value)
                        }
                    }
                } else {
                    dataModel
                }

                val targetPath = obj.stringOrNull("targetPath")
                val mergePatch = obj.booleanOrNull("mergePatch") ?: (targetPath == null)
                val key = "ai_turn:${actionName.ifBlank { targetPath ?: "default" }}"
                if (busyActionKey == key) return
                busyActionKey = key
                haptics.perform(HapticPattern.Pop)

                scope.launch(Dispatchers.IO) {
                    val result = callback(surface.surfaceId, prompt, stateSnapshot)
                    launch(Dispatchers.Main) {
                        busyActionKey = null
                        result.onSuccess { responseEl ->
                            var nextSurface = surface.copy(dataModel = dataModel)
                            var nextData = dataModel
                            if (responseEl is JsonObject) {
                                val hasSurfacePatch = responseEl.containsKey("components") ||
                                    responseEl.containsKey("root") ||
                                    responseEl.containsKey("dataModel")
                                if (hasSurfacePatch) {
                                    nextSurface = A2uiPayloadParser.applyPatch(nextSurface, responseEl)
                                    nextData = nextSurface.dataModel
                                } else if (mergePatch) {
                                    nextData = A2uiDataModel.mergeDataModel(nextData, responseEl)
                                }
                            }
                            if (!targetPath.isNullOrBlank()) {
                                val valueToWrite = (responseEl as? JsonObject)
                                    ?.takeIf { it.size == 1 }
                                    ?.get("text")
                                    ?: responseEl
                                nextData = A2uiDataModel.setAtPointer(nextData, targetPath, valueToWrite, bindScope)
                            }
                            localPatchedSurface = nextSurface
                            dataModel = nextData
                            haptics.perform(HapticPattern.Success)
                        }.onFailure { err ->
                            haptics.perform(HapticPattern.Error)
                            showToast(err.message ?: "Live update failed", ToastType.Error)
                        }
                    }
                }
            }

            "mcp_tool" -> {
                val defaultServerId = when (val src = surface.source) {
                    is A2uiSurfaceSource.McpA2ui -> src.serverId
                    is A2uiSurfaceSource.McpApp -> src.serverId
                    else -> null
                }
                val serverId = obj.stringOrNull("serverId") ?: defaultServerId
                val toolName = obj.stringOrNull("toolName") ?: actionName
                if (serverId.isNullOrBlank() || toolName.isBlank()) {
                    showToast("Missing MCP server or tool name", ToastType.Warning)
                    return
                }
                val rawArgs = (obj["arguments"] as? JsonObject) ?: (obj["args"] as? JsonObject) ?: JsonObject(emptyMap())
                val resolvedArgs = buildJsonObject {
                    rawArgs.forEach { (k, v) ->
                        val rv = A2uiDataModel.resolveElement(v, dataModel, bindScope) ?: v
                        put(k, rv)
                    }
                }
                val key = "$serverId:$toolName"
                if (busyActionKey == key) return
                busyActionKey = key
                haptics.perform(HapticPattern.Pop)
                scope.launch(Dispatchers.IO) {
                    val callResult = mcpManager.callToolForUi(serverId, toolName, resolvedArgs)
                    launch(Dispatchers.Main) {
                        busyActionKey = null
                        callResult.onSuccess { responseEl ->
                            val patched = A2uiPayloadParser.applyPatch(surface.copy(dataModel = dataModel), responseEl)
                            localPatchedSurface = patched
                            dataModel = patched.dataModel
                            haptics.perform(HapticPattern.Success)
                        }.onFailure { err ->
                            haptics.perform(HapticPattern.Error)
                            showToast(err.message ?: "MCP tool call failed", ToastType.Error)
                        }
                    }
                }
            }

            else -> {
                val prompt = A2uiDataModel.resolveString(
                    obj["prompt"] ?: obj["message"],
                    dataModel,
                    bindScope,
                ).trim()
                val ctx = resolveActionContext(obj["context"], bindScope)
                val outgoing = buildString {
                    if (prompt.isNotBlank()) {
                        append(prompt)
                    } else if (actionName.isNotBlank()) {
                        append(actionName.replace('_', ' ').replaceFirstChar { it.uppercase() })
                    }
                    if (ctx.isNotEmpty()) {
                        if (isNotEmpty()) append("\n")
                        ctx.entries.joinTo(this, separator = "\n") { (k, v) ->
                            if (v.contains('\n')) {
                                "- $k:\n${v.lines().joinToString("\n") { line -> "  $line" }}"
                            } else {
                                "- $k: $v"
                            }
                        }
                    }
                }.trim()
                if (outgoing.isNotBlank()) {
                    haptics.perform(HapticPattern.Send)
                    effectiveSendMessage(outgoing)
                }
            }
        }
    }

    val renderContext = A2uiRenderContext(
        surface = surface,
        dataModel = dataModel,
        workspaceId = effectiveWorkspaceId,
        busyActionKey = busyActionKey,
        isStreaming = isStreaming,
        onUpdateData = { path, value ->
            dataModel = A2uiDataModel.setAtPointer(dataModel, path, value)
        },
        onAppendArray = { path, item ->
            dataModel = A2uiDataModel.appendToArrayAtPointer(dataModel, path, item)
        },
        onRemoveArray = { path, index ->
            dataModel = A2uiDataModel.removeFromArrayAtPointer(dataModel, path, index)
        },
        onAction = { actionEl, bindScope -> handleAction(actionEl, bindScope) },
        onWebAction = { name, payload ->
            val prompt = payload.stringOrNull("prompt") ?: payload.stringOrNull("text")
            val message = buildString {
                if (!prompt.isNullOrBlank()) {
                    append(prompt)
                } else {
                    append(name.replace('_', ' ').replaceFirstChar { it.uppercase() })
                    if (payload.isNotEmpty()) {
                        append(": ")
                        append(payload.toString())
                    }
                }
            }
            if (message.isNotBlank()) {
                haptics.perform(HapticPattern.Send)
                effectiveSendMessage(message)
            }
        },
        onRequestAiTurn = effectiveAiTurn,
        onOpenModal = { req ->
            haptics.perform(HapticPattern.Pop)
            activeModal = req
        },
        onCopy = { copyText(it) },
        onToast = { showToast(it) },
        onMcpToolCall = { serverId, toolName, args ->
            mcpManager.callToolForUi(serverId, toolName, args)
        },
    )

    val rootId = surface.effectiveRootId()
    val rootType = surface.components[rootId]?.type
    val isWebRoot = rootType == "WebCanvas" || rootType == "McpApp"
    val chromeMode = surface.chrome?.trim()?.lowercase()
    val isBorderless = chromeMode == "borderless" ||
        ((chromeMode == null || chromeMode == "auto") && isEditorialBorderlessTree(surface))
    val isMcpSource = surface.source is A2uiSurfaceSource.McpA2ui || surface.source is A2uiSurfaceSource.McpApp

    val showEditorialHeader = !isWebRoot && (
        !surface.title.isNullOrBlank() ||
            !surface.subtitle.isNullOrBlank() ||
            !surface.badge.isNullOrBlank() ||
            isMcpSource ||
            surface.expandable
        )
    val showExpandAction = surface.expandable && !isWebRoot
    val morphMod = if (reduceMotion) {
        Modifier
    } else {
        Modifier.animateContentSize(
            animationSpec = spring(dampingRatio = 0.80f, stiffness = 340f),
        )
    }

    val surfaceBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(morphMod),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (showEditorialHeader) {
                A2uiEditorialTitleRow(
                    title = surface.title,
                    subtitle = surface.subtitle,
                    badge = surface.badge ?: if (isMcpSource) "MCP" else null,
                    badgeTone = surface.badgeTone ?: if (isMcpSource) "secondary" else "primary",
                    showExpand = showExpandAction,
                    onExpand = {
                        haptics.perform(HapticPattern.Pop)
                        fullscreenOpen = true
                    },
                )
            }

            if (rootId.isNotBlank()) {
                A2uiNodeRenderer(
                    nodeId = rootId,
                    ctx = renderContext,
                    bindScope = A2uiBindScope(),
                    depth = 0,
                    visited = emptySet(),
                )
            }

            if (!inlineActionError.isNullOrBlank()) {
                Text(
                    text = inlineActionError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.error,
                )
            }

            if (!surface.footnote.isNullOrBlank()) {
                Text(
                    text = surface.footnote.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }

    val bubbleShape = LocalMessageBubbleShape.current
    val outerShape = bubbleShape ?: AppShapes.CardMedium

    when {
        // 1. Inside a GroupedMessageBubble (bubble mode already supplies the bubble fill & shape)
        env.insideBubble -> {
            val innerPad = if (isBorderless && !showEditorialHeader) 0.dp else 14.dp
            CompositionLocalProvider(
                LocalOpticalFrame provides OpticalFrame(outer = 20.dp, inset = innerPad),
            ) {
                Box(
                    modifier = modifier
                        .fillMaxWidth()
                        .then(morphMod)
                        .padding(innerPad),
                ) {
                    surfaceBody()
                }
            }
        }

        // 2. Borderless editorial surface on clean AMOLED / light canvas (zero outer card/box!)
        isBorderless && !env.hasCustomBackground -> {
            CompositionLocalProvider(
                LocalOpticalFrame provides OpticalFrame(outer = 20.dp, inset = 0.dp),
            ) {
                Box(
                    modifier = modifier
                        .fillMaxWidth()
                        .then(morphMod),
                ) {
                    surfaceBody()
                }
            }
        }

        // 3. Borderless media/web surface over a custom wallpaper (crisp frosted container only if needed)
        isBorderless && env.hasCustomBackground -> {
            val pad = if (showEditorialHeader || !surface.footnote.isNullOrBlank()) 12.dp else 0.dp
            Surface(
                shape = outerShape,
                color = scheme.surfaceContainerLow.copy(alpha = 0.88f),
                border = lastChatHairlineBorder(scheme, alpha = 0.42f),
                modifier = modifier
                    .fillMaxWidth()
                    .then(morphMod),
            ) {
                CompositionLocalProvider(
                    LocalOpticalFrame provides OpticalFrame(outer = 24.dp, inset = pad),
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(pad)) {
                        surfaceBody()
                    }
                }
            }
        }

        // 4. Hairline card on clean canvas OR frosted card over custom character background
        else -> {
            val targetContainerColor = when {
                env.hasCustomBackground -> scheme.surfaceContainerLow.copy(alpha = 0.90f)
                chromeMode == "card" -> scheme.surfaceContainerLow
                else -> Color.Transparent
            }
            val animatedContainerColor by animateColorAsState(
                targetValue = targetContainerColor,
                animationSpec = tween(220),
                label = "a2ui_outer_bg",
            )
            val borderStroke = if (env.hasCustomBackground) {
                lastChatHairlineBorder(scheme, alpha = 0.45f)
            } else {
                lastChatHairlineBorder(scheme, alpha = 0.34f)
            }
            val pad = 16.dp
            Surface(
                shape = outerShape,
                color = animatedContainerColor,
                border = borderStroke,
                modifier = modifier
                    .fillMaxWidth()
                    .then(morphMod),
            ) {
                CompositionLocalProvider(
                    LocalOpticalFrame provides OpticalFrame(outer = 24.dp, inset = 12.dp),
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(pad)) {
                        surfaceBody()
                    }
                }
            }
        }
    }

    // In-surface A2UI Modal component sheet
    activeModal?.let { modal ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeModal = null },
            sheetState = sheetState,
            shape = AppShapes.BottomSheet,
            containerColor = lastChatSheetContainerColor(),
        ) {
            CompositionLocalProvider(
                LocalOpticalFrame provides OpticalFrame(outer = 28.dp, inset = 16.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!modal.title.isNullOrBlank()) {
                        Text(
                            text = modal.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = scheme.onSurface,
                        )
                    }
                    A2uiNodeRenderer(
                        nodeId = modal.contentChildId,
                        ctx = renderContext,
                        bindScope = modal.scope,
                        depth = 0,
                        visited = emptySet(),
                    )
                }
            }
        }
    }

    // Fullscreen expanded sheet (only when surface.expandable == true; shares live dataModel!)
    if (fullscreenOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { fullscreenOpen = false },
            sheetState = sheetState,
            shape = AppShapes.BottomSheet,
            containerColor = lastChatSheetContainerColor(),
            dragHandle = {},
        ) {
            CompositionLocalProvider(
                LocalOpticalFrame provides OpticalFrame(outer = 28.dp, inset = 16.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.88f)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = surface.title ?: "Interactive View",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!surface.subtitle.isNullOrBlank()) {
                                Text(
                                    text = surface.subtitle.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (rootId.isNotBlank()) {
                            A2uiNodeRenderer(
                                nodeId = rootId,
                                ctx = renderContext,
                                bindScope = A2uiBindScope(),
                                depth = 0,
                                visited = emptySet(),
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun A2uiEditorialTitleRow(
    title: String?,
    subtitle: String?,
    badge: String?,
    badgeTone: String?,
    showExpand: Boolean,
    onExpand: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val toneColors = rememberA2uiToneColors(badgeTone ?: "primary")
    val expandInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (!badge.isNullOrBlank()) {
            Surface(
                shape = AppShapes.ButtonPill,
                color = toneColors.container,
                border = BorderStroke(0.5.dp, toneColors.border),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = toneColors.content,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        if (showExpand) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .lastChatBouncyPressScale(expandInteraction, pressedScale = 0.85f)
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHigh.copy(alpha = 0.72f))
                    .border(0.5.dp, scheme.outlineVariant.copy(alpha = 0.35f), CircleShape)
                    .clickable(interactionSource = expandInteraction, indication = null, onClick = onExpand),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInFull,
                    contentDescription = "Expand",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/**
 * Discreet, calm inline breathing indicator shown while a ```lastchat-ui``` block or `render_ui`
 * tool call is still streaming in — replaces chunky multi-box skeletons.
 */
@Composable
fun A2uiStreamingPlaceholderCard(
    title: String?,
    subtitle: String?,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val env = LocalA2uiEnvironment.current
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val pulseAlpha = if (reduceMotion) {
        0.7f
    } else {
        val transition = rememberInfiniteTransition(label = "a2ui_stream_dot")
        transition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
            label = "a2ui_stream_dot_alpha",
        ).value
    }

    val containerColor = when {
        env.insideBubble -> Color.Transparent
        env.hasCustomBackground -> scheme.surfaceContainerLow.copy(alpha = 0.88f)
        else -> Color.Transparent
    }
    val border = if (env.insideBubble) null else lastChatHairlineBorder(scheme, alpha = 0.32f)
    val labelText = title?.takeIf { it.isNotBlank() }
        ?: subtitle?.takeIf { it.isNotBlank() }

    Surface(
        shape = AppShapes.CardSmall,
        color = containerColor,
        border = border,
        modifier = modifier.fillMaxWidth(),
    ) {
        if (labelText != null) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(scheme.primary),
                )
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.42f)
                        .height(10.dp)
                        .alpha(pulseAlpha * 0.55f)
                        .clip(RoundedCornerShape(5.dp))
                        .background(scheme.onSurfaceVariant.copy(alpha = 0.28f)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(10.dp)
                        .alpha(pulseAlpha * 0.38f)
                        .clip(RoundedCornerShape(5.dp))
                        .background(scheme.onSurfaceVariant.copy(alpha = 0.22f)),
                )
            }
        }
    }
}
