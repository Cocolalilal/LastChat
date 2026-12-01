package me.rerere.rikkahub.ui.components.a2ui

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Fullscreen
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
import androidx.compose.ui.draw.clip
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
    val onUpdateData: (path: String, value: JsonElement) -> Unit,
    val onAction: (action: JsonElement, scope: A2uiBindScope) -> Unit,
    val onWebAction: (name: String, payload: JsonObject) -> Unit,
    val onOpenModal: (A2uiModalRequest) -> Unit,
    val onCopy: (String) -> Unit,
    val onToast: (String) -> Unit,
    val onMcpToolCall: (suspend (serverId: String, toolName: String, args: JsonObject) -> Result<JsonElement>)?,
)

/**
 * Top-level LastChat A2UI surface card rendered inline inside assistant turns.
 *
 * Integrates seamlessly with LastChat's grouped message bubble stack (`LocalMessageBubbleShape`),
 * propagates concentric optical roundness (`LocalOpticalFrame`), uses LastChat's normalized
 * Material You 3 surface ladder, wires `PremiumHaptics` and `MotionPolicy`, and supports
 * live local `dataModel` reactivity, direct MCP tool callbacks, and fullscreen expansion.
 */
@Composable
fun A2uiSurfaceCard(
    initialSurface: A2uiSurfaceState,
    workspaceId: String? = null,
    onSendMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val toaster = LocalToaster.current
    val haptics = rememberPremiumHaptics()
    val scope = rememberCoroutineScope()
    val mcpManager = koinInject<McpManager>()

    var surface by remember(initialSurface.surfaceId, initialSurface.components.size) {
        mutableStateOf(initialSurface)
    }
    var dataModel by remember(initialSurface.surfaceId, initialSurface.dataModel) {
        mutableStateOf(initialSurface.dataModel)
    }
    var busyActionKey by remember { mutableStateOf<String?>(null) }
    var activeModal by remember { mutableStateOf<A2uiModalRequest?>(null) }
    var fullscreenOpen by remember { mutableStateOf(false) }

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

    fun resolveActionContext(rawContext: JsonElement?, bindScope: A2uiBindScope): Map<String, String> {
        val result = linkedMapOf<String, String>()
        when (rawContext) {
            is JsonObject -> {
                rawContext.forEach { (k, v) ->
                    val resolved = A2uiDataModel.resolveElement(v, dataModel, bindScope)
                    val formatted = when (resolved) {
                        is JsonPrimitive -> resolved.contentOrNull.orEmpty()
                        is JsonArray -> resolved.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.joinToString(", ")
                        else -> resolved?.toString().orEmpty()
                    }
                    if (formatted.isNotBlank()) result[k] = formatted
                }
            }
            is JsonArray -> {
                // A2UI v0.9 context array: [{ key: "foo", value: { path: "/foo" } }]
                rawContext.forEach { item ->
                    val obj = item as? JsonObject ?: return@forEach
                    val k = obj.stringOrNull("key") ?: return@forEach
                    val resolved = A2uiDataModel.resolveElement(obj["value"], dataModel, bindScope)
                    val formatted = (resolved as? JsonPrimitive)?.contentOrNull ?: resolved?.toString().orEmpty()
                    if (formatted.isNotBlank()) result[k] = formatted
                }
            }
            else -> Unit
        }
        return result
    }

    fun handleAction(actionEl: JsonElement, bindScope: A2uiBindScope) {
        val obj = actionEl as? JsonObject ?: run {
            val text = (actionEl as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            if (text.isNotBlank()) {
                haptics.perform(HapticPattern.Send)
                onSendMessage(text)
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
                            surface = patched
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
                // Default A2UI `send_message` / `submit` / custom event -> dispatch clean follow-up to chat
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
                        ctx.entries.joinTo(this, separator = "\n") { (k, v) -> "- $k: $v" }
                    }
                }.trim()
                if (outgoing.isNotBlank()) {
                    haptics.perform(HapticPattern.Send)
                    onSendMessage(outgoing)
                }
            }
        }
    }

    val renderContext = A2uiRenderContext(
        surface = surface,
        dataModel = dataModel,
        workspaceId = workspaceId,
        busyActionKey = busyActionKey,
        onUpdateData = { path, value ->
            dataModel = A2uiDataModel.setAtPointer(dataModel, path, value)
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
                onSendMessage(message)
            }
        },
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

    val bubbleShape = LocalMessageBubbleShape.current
    val outerShape = bubbleShape ?: AppShapes.CardMedium
    val outerPadding = 12.dp
    val isMcpSource = surface.source is A2uiSurfaceSource.McpA2ui || surface.source is A2uiSurfaceSource.McpApp
    val showHeader = !surface.title.isNullOrBlank() || isMcpSource
    val expandInteraction = remember { MutableInteractionSource() }

    Surface(
        shape = outerShape,
        color = scheme.surfaceContainerLow,
        border = lastChatSoftBorder(scheme),
        modifier = modifier.fillMaxWidth(),
    ) {
        CompositionLocalProvider(
            LocalOpticalFrame provides OpticalFrame(outer = 24.dp, inset = outerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(outerPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (showHeader) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // 30.dp tinted icon badge matching LastChat's TimelineAccordionEntry
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(scheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isMcpSource) Icons.Rounded.Extension else Icons.Rounded.DashboardCustomize,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = surface.title ?: "Interactive UI",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!surface.subtitle.isNullOrBlank()) {
                                Text(
                                    text = surface.subtitle.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (isMcpSource) {
                            Surface(
                                shape = AppShapes.Chip,
                                color = scheme.secondaryContainer,
                            ) {
                                Text(
                                    text = "MCP",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = scheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .lastChatBouncyPressScale(expandInteraction, pressedScale = 0.85f)
                                .clip(CircleShape)
                                .background(scheme.surfaceContainerHigh)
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
                }

                val rootId = surface.effectiveRootId()
                if (rootId.isNotBlank()) {
                    A2uiNodeRenderer(
                        nodeId = rootId,
                        ctx = renderContext,
                        bindScope = A2uiBindScope(),
                        depth = 0,
                        visited = emptySet(),
                    )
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

    // Fullscreen expanded surface sheet (shares live dataModel!)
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
                                text = surface.title ?: "Interactive UI",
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
                        val rootId = surface.effectiveRootId()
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

/**
 * Calm, LastChat-native streaming skeleton shown while `render_ui` arguments are streaming in.
 */
@Composable
fun A2uiStreamingPlaceholderCard(
    title: String?,
    subtitle: String?,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val pulseAlpha = if (reduceMotion) {
        0.55f
    } else {
        val transition = rememberInfiniteTransition(label = "a2ui_skeleton")
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "a2ui_skeleton_alpha",
        ).value
    }
    val outerShape = LocalMessageBubbleShape.current ?: AppShapes.CardMedium

    Surface(
        shape = outerShape,
        color = scheme.surfaceContainerLow,
        border = lastChatSoftBorder(scheme),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(scheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title ?: "Crafting interactive UI…",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle ?: "Assembling native LastChat components",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(scheme.surfaceContainerHigh.copy(alpha = pulseAlpha))
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(scheme.surfaceContainerHigh.copy(alpha = pulseAlpha))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(scheme.surfaceContainerHigh.copy(alpha = pulseAlpha * 0.85f))
            )
        }
    }
}
