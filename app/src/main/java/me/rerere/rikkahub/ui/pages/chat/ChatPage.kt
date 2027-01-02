package me.rerere.rikkahub.ui.pages.chat

import me.rerere.rikkahub.ui.context.LocalChatAnimationsEnabled
import me.rerere.rikkahub.ui.context.LocalChatSendMessage
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import android.net.Uri
import androidx.core.net.toUri
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowDpSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HistoryToggleOff

import me.rerere.rikkahub.data.datastore.getEffectiveDisplaySetting
import me.rerere.rikkahub.ui.components.chat.NewChatContent
import me.rerere.rikkahub.ui.components.nav.LastChatMenuButton

import me.rerere.rikkahub.ui.components.ui.UpdateDialog
import me.rerere.rikkahub.ui.components.ui.ToastType
import me.rerere.rikkahub.ui.components.ui.Tooltip
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import me.rerere.ai.core.MessageRole
import me.rerere.ai.context.ContextCountConfidence
import me.rerere.ai.context.ContextMapCategory
import me.rerere.ai.context.ContextMapEntry
import me.rerere.ai.context.ContextTokenEstimator
import me.rerere.ai.context.ContextUsageBreakdown
import me.rerere.ai.context.calculateMinSafeFloorTokens
import me.rerere.ai.context.effectiveHistoryForContext
import me.rerere.ai.context.probableTemporaryTokenReserve
import me.rerere.ai.context.smartFitContext
import me.rerere.ai.context.smartInputBudget
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.provider.baseCapacityTokens
import me.rerere.ai.provider.contextCapacityTokens
import me.rerere.ai.ui.MessageNode
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.currentVersionMessages
import me.rerere.rikkahub.ui.components.chat.groupIntoTurns
import kotlin.math.roundToInt
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.layout.onGloballyPositioned
import me.rerere.rikkahub.BuildConfig
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.TtsAutoplayMode
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.datastore.getEffectiveTTSProvider
import me.rerere.rikkahub.data.datastore.getEffectiveTtsAutoplayMode
import me.rerere.rikkahub.data.ai.VISUAL_TOOL_NAMES
import me.rerere.rikkahub.data.ai.buildContextMapEntries
import me.rerere.rikkahub.data.ai.PromptInjectionBundle
import me.rerere.rikkahub.data.ai.buildPromptInjectionBundle
import me.rerere.rikkahub.data.ai.computePreRequestToolAccounting
import me.rerere.rikkahub.data.ai.contextUsageSourceKey
import me.rerere.rikkahub.data.repository.StudioHubItem
import me.rerere.rikkahub.data.ai.formatSkillsAccountingText
import me.rerere.rikkahub.data.ai.MemoryContextPlanner
import me.rerere.rikkahub.data.ai.resolveActiveSkillIds
import me.rerere.rikkahub.data.ai.buildTimeAwarenessBlock
import me.rerere.rikkahub.data.ai.tools.toDefinitionPreviews
import me.rerere.rikkahub.data.ai.selectSmartMemoryContext
import me.rerere.rikkahub.data.db.entity.MemorySummaryEntity
import me.rerere.rikkahub.data.db.entity.WorkspaceEntity
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.isInitialGreeting
import me.rerere.rikkahub.data.model.AssistantMemory
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.LorebookActivationType
import me.rerere.rikkahub.data.model.ModeAttachmentType
import me.rerere.rikkahub.navigation.CHAT_ROUTE_TARGET_KEY
import me.rerere.rikkahub.navigation.ChatRouteTarget
import me.rerere.rikkahub.data.repository.ChatAttachmentManager
import me.rerere.rikkahub.ui.components.ai.ContextManagementDialog
import me.rerere.rikkahub.ui.components.ai.ContextMapSheet
import me.rerere.rikkahub.ui.components.ai.ContextOptimizationGlyph
import me.rerere.rikkahub.ui.components.ai.MinimalChatInput
import me.rerere.rikkahub.ui.components.ai.contextCategoryColor
import me.rerere.workspace.WorkspaceShellStatus
import java.io.File
import me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage
import me.rerere.rikkahub.ui.components.avatar.animated.LocalAvatarStage
import me.rerere.rikkahub.ui.components.avatar.animated.avatarTarget
import me.rerere.rikkahub.ui.components.avatar.animated.ProvideAvatarMotionHints
import me.rerere.rikkahub.ui.components.avatar.animated.AvatarMotionHints
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalTTSState
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.hooks.ChatInputState
import me.rerere.rikkahub.ui.hooks.EditStateContent
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberChatInputState
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.hooks.useEditState
import me.rerere.rikkahub.service.ChatPersistenceMode
import me.rerere.rikkahub.ui.components.ai.ContextOptimizationGlyph
import me.rerere.rikkahub.ui.theme.AssistantChatTheme
import me.rerere.rikkahub.utils.base64Decode
import me.rerere.rikkahub.utils.getFileNameFromUri
import me.rerere.rikkahub.utils.getFileMimeType
import me.rerere.rikkahub.utils.navigateToChatPage
import me.rerere.rikkahub.utils.toLocalInferenceUserMessage
import kotlinx.coroutines.Dispatchers
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import kotlin.uuid.Uuid
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.ui.draw.clipToBounds
import me.rerere.rikkahub.ui.modifier.LastChatBlur
import me.rerere.rikkahub.ui.modifier.LocalLastChatBlur
import me.rerere.rikkahub.ui.modifier.lastChatBlurEffect
import me.rerere.rikkahub.ui.modifier.lastChatBlurSource
import me.rerere.rikkahub.ui.modifier.lastChatSoftEdgeBorder
import me.rerere.rikkahub.ui.modifier.blurredContainerColor
import me.rerere.rikkahub.ui.theme.AppShapes
import me.rerere.rikkahub.ui.theme.AppSize
import me.rerere.rikkahub.ui.modifier.blurredContainerColor
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy
import androidx.compose.ui.draw.clip

internal fun hasConversationMessages(conversation: Conversation): Boolean {
    return conversation.messageNodes.isNotEmpty()
}

internal fun hasConversationPresetMessages(conversation: Conversation, assistant: Assistant): Boolean {
    if (conversation.currentMessages.any { it.isInitialGreeting() }) return true
    if (assistant.presetMessages.isEmpty() && assistant.alternateGreetings.isEmpty()) return false
    val presetIds = assistant.presetMessages.map { it.id }.toSet()
    if (conversation.currentMessages.any { it.id in presetIds }) return true
    if (assistant.alternateGreetings.isNotEmpty()) {
        val alternatesSet = assistant.alternateGreetings.toSet()
        if (conversation.currentMessages.any { msg -> msg.role == me.rerere.ai.core.MessageRole.ASSISTANT && msg.toContentText() in alternatesSet }) {
            return true
        }
    }
    return false
}

internal fun shouldOfferMessageRegenerate(
    role: me.rerere.ai.core.MessageRole,
    isLastTurn: Boolean,
    previousGroup: me.rerere.rikkahub.ui.components.chat.MessageTurnGroup?,
): Boolean {
    if (role == me.rerere.ai.core.MessageRole.ASSISTANT && previousGroup == null) return false
    return when (role) {
        me.rerere.ai.core.MessageRole.USER -> true
        else -> isLastTurn
    }
}

internal fun isCharacterIntroMessage(
    messages: List<me.rerere.ai.ui.UIMessage>,
    message: me.rerere.ai.ui.UIMessage,
): Boolean {
    if (message.role != me.rerere.ai.core.MessageRole.ASSISTANT) return false
    val index = messages.indexOfFirst { it.id == message.id }
    if (index < 0) return false
    return messages.take(index).none { it.role == me.rerere.ai.core.MessageRole.USER }
}

internal fun completedGenerationIdsAfterDone(
    currentCompleted: Set<Uuid>,
    finishedConversationId: Uuid,
    viewingConversationId: Uuid,
): Set<Uuid> {
    return if (finishedConversationId == viewingConversationId) {
        currentCompleted - viewingConversationId
    } else {
        currentCompleted + finishedConversationId
    }
}

@Composable
private fun ChatTopFadeOverlay(
    fadeHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val backgroundColor = MaterialTheme.colorScheme.background

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusBarHeight)
                .background(backgroundColor)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(fadeHeight)
                .background(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            backgroundColor.copy(alpha = 0.98f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
private fun ChatWidePanelEdgeFadeOverlay(
    width: Dp,
    placement: ChatToolbarPlacement,
    showBottomFade: Boolean,
    modifier: Modifier = Modifier,
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topFadeHeight = if (placement == ChatToolbarPlacement.Top) {
        chatTopToolbarFadeHeight
    } else {
        chatBottomToolbarTopFadeHeight
    }
    Box(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(statusBarHeight)
                    .background(backgroundColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topFadeHeight)
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                backgroundColor.copy(alpha = 0.98f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(200.dp)
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = showBottomFade,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                        brush = if (placement == ChatToolbarPlacement.Bottom) {
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    backgroundColor.copy(alpha = 0.72f),
                                    backgroundColor.copy(alpha = 0.97f)
                                )
                            )
                        } else {
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    backgroundColor.copy(alpha = 0.92f)
                                )
                            )
                        }
                        )
                )
            }
        }
    }
}

internal data class AssistantSwitchNavigation(
    val initText: String?,
    val initFiles: List<String>,
    val persistenceMode: String?,
)

internal fun buildAssistantSwitchNavigation(
    persistenceMode: ChatPersistenceMode,
): AssistantSwitchNavigation {
    return AssistantSwitchNavigation(
        initText = null,
        initFiles = emptyList(),
        persistenceMode = persistenceMode.takeIf { it != ChatPersistenceMode.NORMAL }?.routeValue,
    )
}

internal fun decodeChatRouteText(text: String?): String {
    return text?.let { encoded ->
        runCatching { encoded.base64Decode() }.getOrDefault("")
    }.orEmpty()
}

internal data class ChatInputDraft(
    val text: String = "",
    val messageContent: List<UIMessagePart> = emptyList(),
    val editingMessage: Uuid? = null,
) {
    val isEmpty: Boolean
        get() = text.isEmpty() && messageContent.isEmpty() && editingMessage == null

    fun forAssistantSwitch(): ChatInputDraft {
        return copy(editingMessage = null)
    }
}

internal object ChatSessionDraftStore {
    private val drafts = mutableMapOf<Uuid, ChatInputDraft>()
    private val consumedRouteSeeds = mutableSetOf<String>()

    fun get(conversationId: Uuid): ChatInputDraft? {
        return drafts[conversationId]
    }

    fun put(conversationId: Uuid, draft: ChatInputDraft) {
        if (draft.isEmpty) {
            drafts.remove(conversationId)
        } else {
            drafts[conversationId] = draft
        }
    }

    fun consumeRouteSeed(conversationId: Uuid, text: String?, files: List<Uri>): Boolean {
        if (text.isNullOrBlank() && files.isEmpty()) return false
        val key = buildString {
            append(conversationId)
            append('|')
            append(text.orEmpty())
            append('|')
            files.forEach { append(it.toString()).append(';') }
        }
        return consumedRouteSeeds.add(key)
    }

    fun moveDraft(fromConversationId: Uuid, toConversationId: Uuid, draft: ChatInputDraft) {
        drafts.remove(fromConversationId)
        put(toConversationId, draft.forAssistantSwitch())
    }

    fun clear() {
        drafts.clear()
        consumedRouteSeeds.clear()
    }
}

internal fun ChatInputState.toDraft(): ChatInputDraft {
    return ChatInputDraft(
        text = textContent.text.toString(),
        messageContent = messageContent,
        editingMessage = editingMessage,
    )
}

internal fun ChatInputState.applyDraft(draft: ChatInputDraft) {
    clearInput()
    if (draft.text.isNotEmpty()) {
        setMessageText(draft.text)
    }
    if (draft.messageContent.isNotEmpty()) {
        messageContent = draft.messageContent
    }
    editingMessage = draft.editingMessage
}

internal fun shouldShowNewChatContent(
    isTemporaryChat: Boolean,
    hasConversationMessages: Boolean,
    hasAnyPresetMessages: Boolean,
    showNewChatContent: Boolean,
    hasTextInput: Boolean,
    isKeyboardOpen: Boolean,
): Boolean {
    return !isTemporaryChat &&
        !hasConversationMessages &&
        !hasAnyPresetMessages &&
        showNewChatContent &&
        !hasTextInput &&
        !isKeyboardOpen
}

internal fun chatTopBarPlacement(settings: Settings): ChatToolbarPlacement {
    return if (settings.displaySetting.chatToolbarAtBottom) {
        ChatToolbarPlacement.Bottom
    } else {
        ChatToolbarPlacement.Top
    }
}

internal fun chatListTopPadding(
    placement: ChatToolbarPlacement,
    statusBarPadding: Dp = 0.dp,
): Dp {
    val fadeHeight = if (placement == ChatToolbarPlacement.Top) {
        chatTopToolbarFadeHeight
    } else {
        chatBottomToolbarTopFadeHeight
    }
    return statusBarPadding + fadeHeight
}

internal fun chatListBottomPadding(placement: ChatToolbarPlacement): androidx.compose.ui.unit.Dp {
    return if (placement == ChatToolbarPlacement.Bottom) 204.dp else 140.dp
}

internal fun chatToolbarPopupTopPadding(placement: ChatToolbarPlacement): androidx.compose.ui.unit.Dp {
    return if (placement == ChatToolbarPlacement.Top) 64.dp else 0.dp
}

internal fun chatToolbarPopupBottomPadding(placement: ChatToolbarPlacement): androidx.compose.ui.unit.Dp {
    return if (placement == ChatToolbarPlacement.Bottom) 72.dp else 0.dp
}

private fun chatToolbarPopupTransformOrigin(placement: ChatToolbarPlacement): TransformOrigin {
    return if (placement == ChatToolbarPlacement.Bottom) {
        TransformOrigin(0.5f, 1f)
    } else {
        TransformOrigin(0.5f, 0f)
    }
}

private val chatTopToolbarFadeHeight = 96.dp
private val chatBottomToolbarTopFadeHeight = 36.dp

internal data class AssistantSpeechIdentity(
    val turnAnchorNodeId: Uuid,
    val versionTag: String?,
    val firstMessageId: Uuid,
)

internal data class AssistantSpeechTarget(
    val identity: AssistantSpeechIdentity,
    val text: String,
)

internal data class TtsAutoplayCommand(
    val text: String,
    val flush: Boolean,
)

internal fun latestAssistantTurnNodes(nodes: List<MessageNode>): List<MessageNode> {
    if (nodes.isEmpty()) return emptyList()
    if (nodes.last().role == MessageRole.USER) return emptyList()

    var startIndex = nodes.lastIndex
    while (startIndex > 0) {
        if (nodes[startIndex].forceTurnBreakBefore) break
        if (nodes[startIndex - 1].role == MessageRole.USER) break
        startIndex--
    }
    return nodes.subList(startIndex, nodes.size)
}

internal fun latestAssistantSpeechTarget(conversation: Conversation): AssistantSpeechTarget? {
    val turnNodes = latestAssistantTurnNodes(conversation.messageNodes)
    if (turnNodes.isEmpty()) return null

    val activeMessages = turnNodes.currentVersionMessages()
    val assistantMessages = activeMessages.filter { it.role == MessageRole.ASSISTANT }
    val firstMessage = assistantMessages.firstOrNull() ?: return null
    val text = assistantMessages
        .map { it.toContentText() }
        .filter { it.isNotBlank() }
        .joinToString(separator = "\n\n")

    return AssistantSpeechTarget(
        identity = AssistantSpeechIdentity(
            turnAnchorNodeId = turnNodes.first().id,
            versionTag = turnNodes.first().currentMessage.versionTag,
            firstMessageId = firstMessage.id,
        ),
        text = text,
    )
}

internal fun speakablePrefixLength(text: String, final: Boolean): Int {
    val trimmedEnd = text.indexOfLast { !it.isWhitespace() }
    if (trimmedEnd < 0) return 0

    val paragraphBreak = text.indexOf("\n\n")
    if (paragraphBreak >= 0) return paragraphBreak + 2

    for (i in text.indices) {
        val c = text[i]
        if (c == '。' || c == '！' || c == '？' || c == '…') {
            return i + 1
        }
        if (c == '!' || c == '?') {
            return i + 1
        }
        if (c == '.') {
            val prevIsDigit = i > 0 && text[i - 1].isDigit()
            val nextIsDigit = i + 1 < text.length && text[i + 1].isDigit()
            if (!prevIsDigit || !nextIsDigit) {
                val nextIsBoundary = i + 1 == text.length || text[i + 1].isWhitespace() || text[i + 1] == '\n' || text[i + 1] == '"' || text[i + 1] == '\''
                if (nextIsBoundary) {
                    return i + 1
                }
            }
        }
    }

    val lineBreak = text.indexOf('\n')
    if (lineBreak >= 0) return lineBreak + 1

    return if (final) trimmedEnd + 1 else 0
}

internal class ChatTtsAutoplayState {
    private var completedIdentity: AssistantSpeechIdentity? = null
    private var streamingIdentity: AssistantSpeechIdentity? = null
    private var generationBaselineIdentity: AssistantSpeechIdentity? = null
    private var generationBaselineText: String = ""
    private var spokenLength: Int = 0
    private var hasSpokenForCurrentTarget: Boolean = false
    private var wasGenerating: Boolean = false

    fun onUpdate(
        mode: TtsAutoplayMode,
        isGenerating: Boolean,
        target: AssistantSpeechTarget?,
    ): List<TtsAutoplayCommand> {
        if (mode == TtsAutoplayMode.OFF) {
            wasGenerating = false
            return emptyList()
        }

        if (!isGenerating) {
            if (!wasGenerating) return emptyList()
            wasGenerating = false

            if (target == null || target.text.isBlank()) return emptyList()
            if (target.identity == generationBaselineIdentity && target.text == generationBaselineText) {
                return emptyList()
            }
            if (completedIdentity == target.identity && spokenLength >= target.text.length) {
                return emptyList()
            }
            if (streamingIdentity != target.identity) {
                streamingIdentity = target.identity
                spokenLength = 0
                hasSpokenForCurrentTarget = false
            } else if (spokenLength > target.text.length) {
                spokenLength = target.text.length
            }

            val remaining = target.text.drop(spokenLength).trim()
            spokenLength = target.text.length
            completedIdentity = target.identity
            if (remaining.isBlank()) return emptyList()

            val shouldFlush = !hasSpokenForCurrentTarget
            hasSpokenForCurrentTarget = true
            return listOf(TtsAutoplayCommand(text = remaining, flush = shouldFlush))
        }

        if (!wasGenerating) {
            generationBaselineIdentity = target?.identity
            generationBaselineText = target?.text.orEmpty()
            wasGenerating = true
        }

        if (mode != TtsAutoplayMode.WHILE_GENERATING) return emptyList()
        if (target == null || target.text.isBlank()) return emptyList()
        if (target.identity == generationBaselineIdentity && target.text == generationBaselineText) {
            return emptyList()
        }

        if (streamingIdentity != target.identity) {
            streamingIdentity = target.identity
            spokenLength = 0
            hasSpokenForCurrentTarget = false
        } else if (spokenLength > target.text.length) {
            spokenLength = target.text.length
        }

        val commands = mutableListOf<TtsAutoplayCommand>()
        var cursor = spokenLength
        while (cursor < target.text.length) {
            val remaining = target.text.drop(cursor)
            val length = speakablePrefixLength(remaining, final = false)
            if (length <= 0) break
            val segment = remaining.take(length).trim()
            cursor += length
            if (segment.isNotBlank()) {
                val shouldFlush = !hasSpokenForCurrentTarget
                hasSpokenForCurrentTarget = true
                commands += TtsAutoplayCommand(text = segment, flush = shouldFlush)
            }
        }
        spokenLength = cursor
        return commands
    }
}

@Composable
private fun ChatTtsAutoplayEffect(
    settings: Settings,
    assistant: Assistant,
    conversation: Conversation,
    loadingJob: Job?,
) {
    val tts = LocalTTSState.current
    val mode = settings.getEffectiveTtsAutoplayMode(assistant)
    val provider = remember(
        settings.ttsProviders,
        settings.selectedTTSVoiceId,
        settings.selectedTTSProviderId,
        assistant.ttsVoiceId,
    ) {
        settings.getEffectiveTTSProvider(assistant)
    }
    val autoplayState = remember(conversation.id) { ChatTtsAutoplayState() }

    // Avoid passing the full conversation.currentMessages list to LaunchedEffect,
    // which triggers a deep O(N) List.equals comparison across 200k tokens on every chunk.
    val activeProvider = provider?.takeIf { mode != TtsAutoplayMode.OFF }
    val isGenerating = loadingJob != null
    val speechTriggerKey = if (activeProvider == null || mode == TtsAutoplayMode.AFTER_GENERATION) {
        null
    } else {
        latestAssistantSpeechTarget(conversation)?.let { it.identity to it.text.length }
    }

    LaunchedEffect(conversation.id, isGenerating, speechTriggerKey, mode, activeProvider) {
        val commands = autoplayState.onUpdate(
            mode = if (activeProvider != null) mode else TtsAutoplayMode.OFF,
            isGenerating = isGenerating,
            target = if (activeProvider != null) latestAssistantSpeechTarget(conversation) else null,
        )
        if (activeProvider == null) return@LaunchedEffect
        commands.forEach { command ->
            tts.speak(
                text = command.text,
                flushCalled = command.flush,
                overrideSetting = activeProvider,
            )
        }
    }
}

internal fun shouldUseWideChatLayout(
    windowWidth: Dp,
    windowHeight: Dp,
): Boolean {
    return windowWidth >= 840.dp && windowHeight >= 600.dp
}

internal enum class ChatToolbarPlacement {
    Top,
    Bottom
}

@Composable
fun ChatPage(
    target: ChatRouteTarget,
) {
    val id = target.uuid
    val text = target.text
    val files = target.fileUris
    val searchQuery = target.searchQuery
    val persistenceMode = target.persistenceMode
    val focusLatestMessageKey = target.focusLatestMessageKey
    val scrollToMessageId = target.scrollToMessageId
    val scrollRequestKey = scrollToMessageId?.takeIf { it.isNotBlank() }?.let { "$it:${target.scrollRequestId}" }
    val vm: ChatVM = koinViewModel(
        key = id.toString(),
        parameters = {
            parametersOf(id.toString())
        }
    )
    val navController = LocalNavController.current
    val toaster = LocalToaster.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val genericErrorMessage = context.getString(R.string.common_error)

    // Handle Error
    LaunchedEffect(vm) {
        vm.errorFlow.collect { error ->
            toaster.show(error.toLocalInferenceUserMessage(context) ?: genericErrorMessage, type = ToastType.Error)
            AvatarStage.Global.emit(AvatarStage.EventKind.Error)
        }
    }

    val setting by vm.settings.collectAsStateWithLifecycle()
    val conversation by vm.conversation.collectAsStateWithLifecycle()
    val conversationInitialized by vm.conversationInitialized.collectAsStateWithLifecycle()
    val conversationAssistant by vm.conversationAssistant.collectAsStateWithLifecycle()
    val loadingJob by vm.conversationJob.collectAsStateWithLifecycle()
    val conversationPersistenceMode by vm.conversationPersistenceMode.collectAsStateWithLifecycle()
    val currentChatModel by vm.currentChatModel.collectAsStateWithLifecycle()
    val enableWebSearch by vm.enableWebSearch.collectAsStateWithLifecycle()
    val currentSearchMode by vm.currentSearchMode.collectAsStateWithLifecycle()
    var manualTemporaryChat by rememberSaveable(id) { mutableStateOf(false) }
    val activePersistenceMode = when {
        manualTemporaryChat || conversationPersistenceMode == ChatPersistenceMode.TEMPORARY -> ChatPersistenceMode.TEMPORARY
        conversationPersistenceMode == ChatPersistenceMode.PERSIST_ON_REPLY -> ChatPersistenceMode.PERSIST_ON_REPLY
        else -> ChatPersistenceMode.NORMAL
    }
    ChatTtsAutoplayEffect(
        settings = setting,
        assistant = conversationAssistant,
        conversation = conversation,
        loadingJob = loadingJob,
    )

    LaunchedEffect(conversation.id) {
        manualTemporaryChat = false
    }

    val browserTabPool = org.koin.compose.koinInject<me.rerere.rikkahub.data.browser.BrowserTabPool>()
    val browserSecretsStore = org.koin.compose.koinInject<me.rerere.rikkahub.data.browser.BrowserSecretsStore>()
    val browserSheetOpen by browserTabPool.browserSheetOpen.collectAsStateWithLifecycle()

    LaunchedEffect(conversation.id) {
        browserTabPool.setSession(conversation.id.toString())
    }

    LaunchedEffect(id, persistenceMode) {
        vm.applyRoutePersistenceMode(ChatPersistenceMode.fromRouteValue(persistenceMode))
    }

    LaunchedEffect(conversationPersistenceMode) {
        if (conversationPersistenceMode == ChatPersistenceMode.NORMAL && target.persistenceMode != null) {
            navController.currentBackStackEntry
                ?.savedStateHandle
                ?.set(CHAT_ROUTE_TARGET_KEY, target.copy(persistenceMode = null))
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val softwareKeyboardController = LocalSoftwareKeyboardController.current

    // Handle back press when drawer is open
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch {
            drawerState.close()
        }
    }

    // Hide keyboard when drawer is open
    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            softwareKeyboardController?.hide()
        }
    }

    val windowSize = currentWindowDpSize()
    val useWideLayout = shouldUseWideChatLayout(windowSize.width, windowSize.height)
    val wideDrawerExpandedWidth = 336.dp
    val chatContentMaxWidth = when {
        useWideLayout && windowSize.width >= 1440.dp -> 980.dp
        useWideLayout -> 900.dp
        else -> Dp.Unspecified
    }
    val inputMaxWidth = when {
        useWideLayout && windowSize.width >= 1440.dp -> 920.dp
        useWideLayout -> 840.dp
        else -> Dp.Unspecified
    }
    var isWidePanelCollapsed by rememberSaveable { mutableStateOf(false) }
    var showWideRailAssistantPicker by remember { mutableStateOf(false) }

    val inputState = rememberChatInputState()
    var inputRestored by remember(id) { mutableStateOf(false) }
    LaunchedEffect(id, text, files) {
        inputRestored = false
        inputState.clearInput()
        val shouldApplyRouteSeed = ChatSessionDraftStore.consumeRouteSeed(id, text, files)
        val routeDraft = if (shouldApplyRouteSeed) {
            val decodedText = decodeChatRouteText(text)
            val importedParts = if (files.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    buildList {
                        files.forEach { sourceFile ->
                            val mimeType = context.getFileMimeType(sourceFile)
                            val fileName = context.getFileNameFromUri(sourceFile) ?: "file"
                            val localFile = ChatAttachmentManager.importChatFile(
                                uri = sourceFile,
                                fileNameHint = fileName,
                                mimeHint = mimeType,
                            )?.uri ?: return@forEach
                            when {
                                mimeType?.startsWith("image/") == true -> add(UIMessagePart.Image(url = localFile.toString()))
                                mimeType?.startsWith("video/") == true -> add(UIMessagePart.Video(url = localFile.toString()))
                                mimeType?.startsWith("audio/") == true -> add(UIMessagePart.Audio(url = localFile.toString()))
                                else -> add(
                                    UIMessagePart.Document(
                                        url = localFile.toString(),
                                        fileName = fileName,
                                        mime = mimeType ?: "application/octet-stream"
                                    )
                                )
                            }
                        }
                    }
                }
            } else {
                emptyList()
            }
            ChatInputDraft(
                text = decodedText,
                messageContent = importedParts,
            )
        } else {
            ChatInputDraft()
        }
        val draft = routeDraft.takeUnless { it.isEmpty }
            ?: ChatSessionDraftStore.get(id)
            ?: ChatInputDraft()
        inputState.applyDraft(draft)
        inputRestored = true
    }

    LaunchedEffect(id, inputState) {
        snapshotFlow {
            if (inputRestored) {
                inputState.toDraft()
            } else {
                null
            }
        }
            .distinctUntilChanged()
            .collect { draft ->
                if (draft != null) {
                    ChatSessionDraftStore.put(id, draft)
                }
            }
    }

    val initialChatListScrollPosition = vm.chatListScrollPosition
    val chatListState = remember(conversation.id) {
        LazyListState(
            firstVisibleItemIndex = initialChatListScrollPosition?.firstVisibleItemIndex ?: 0,
            firstVisibleItemScrollOffset = initialChatListScrollPosition?.firstVisibleItemScrollOffset ?: 0,
        )
    }
    var chatListReady by remember(conversation.id) { mutableStateOf(false) }
    var chatAnimationsEnabled by remember(conversation.id) { mutableStateOf(false) }
    LaunchedEffect(conversation.id) {
        delay(500)
        chatAnimationsEnabled = true
    }
    var consumedFocusLatestMessageKey by remember(conversation.id) { mutableStateOf<String?>(null) }
    var consumedScrollRequestKey by rememberSaveable(conversation.id.toString()) {
        mutableStateOf<String?>(null)
    }
    LaunchedEffect(
        conversation.id,
        conversationInitialized,
        conversation.messageNodes.size,
        chatListState,
        scrollRequestKey,
    ) {
        if (!conversationInitialized) {
            return@LaunchedEffect
        }
        val pendingJumpToMessage = scrollRequestKey != null &&
            consumedScrollRequestKey != scrollRequestKey
        if (chatListReady && !pendingJumpToMessage) {
            return@LaunchedEffect
        }
        val savedPosition = vm.chatListScrollPosition
        when {
            conversation.messageNodes.isEmpty() -> {
                if (!pendingJumpToMessage) {
                    chatListReady = true
                }
            }

            pendingJumpToMessage -> {
                val targetMsgId = scrollToMessageId!!
                fun findTargetTurnIndex(): Int =
                    conversation.messageNodes.groupIntoTurns().indexOfFirst { group ->
                        group.nodes.any { node -> node.messages.any { it.id.toString() == targetMsgId } }
                    }

                var matchIndex = findTargetTurnIndex()
                if (matchIndex < 0) {
                    delay(150)
                    matchIndex = findTargetTurnIndex()
                }
                if (matchIndex >= 0) {
                    chatListState.scrollToItem(matchIndex)
                    consumedScrollRequestKey = scrollRequestKey
                }
                vm.chatListInitialized = true
                chatListReady = true
            }

            savedPosition != null -> {
                chatListState.scrollToItem(
                    index = savedPosition.firstVisibleItemIndex,
                    scrollOffset = savedPosition.firstVisibleItemScrollOffset,
                )
                vm.chatListInitialized = true
                chatListReady = true
            }

            !vm.chatListInitialized -> {
                // Scroll to the last item. The LazyColumn shows turn-groups (not raw nodes),
                // so we cannot use messageNodes.lastIndex as the item index — in a tool-heavy
                // chat there are far fewer groups than nodes. Int.MAX_VALUE is clamped by
                // Compose to the true last item index.
                chatListState.scrollToItem(Int.MAX_VALUE)
                vm.chatListInitialized = true
                chatListReady = true
            }

            else -> {
                chatListReady = true
            }
        }
    }

    LaunchedEffect(focusLatestMessageKey, conversation.id, conversation.messageNodes.isNotEmpty()) {
        if (
            focusLatestMessageKey != null &&
            consumedFocusLatestMessageKey != focusLatestMessageKey &&
            conversation.messageNodes.isNotEmpty()
        ) {
            consumedFocusLatestMessageKey = focusLatestMessageKey
            // Same reasoning: use Int.MAX_VALUE instead of messageNodes.lastIndex because
            // the LazyColumn items are turn-groups, not individual nodes.
            chatListState.animateScrollToItem(Int.MAX_VALUE)
        }
    }

    LaunchedEffect(conversation.id, conversation.messageNodes.isNotEmpty(), chatListReady, chatListState) {
        if (conversation.messageNodes.isEmpty() || !chatListReady) {
            return@LaunchedEffect
        }
        snapshotFlow {
            ChatListScrollPosition(
                firstVisibleItemIndex = chatListState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = chatListState.firstVisibleItemScrollOffset,
            )
        }
            .distinctUntilChanged()
            .collect { position ->
                vm.updateChatListScrollPosition(
                    firstVisibleItemIndex = position.firstVisibleItemIndex,
                    firstVisibleItemScrollOffset = position.firstVisibleItemScrollOffset,
                )
            }
    }

    fun navigateToAssistantConversation(selectedAssistant: Assistant) {
        scope.launch {
            val draft = inputState.toDraft()
            val newConversation = vm.createConversationForAssistant(selectedAssistant.id)
            ChatSessionDraftStore.moveDraft(
                fromConversationId = conversation.id,
                toConversationId = newConversation.id,
                draft = draft,
            )
            val draftNavigation = buildAssistantSwitchNavigation(
                persistenceMode = activePersistenceMode,
            )
            navigateToChatPage(
                navController = navController,
                chatId = newConversation.id,
                initText = draftNavigation.initText,
                initFiles = draftNavigation.initFiles.map(String::toUri),
                persistenceMode = draftNavigation.persistenceMode,
            )
        }
    }

    // Layer 2: Independent Assistant Lock Gate — covers the entire screen (including left chat panel & drawer)
    val topAssistantLockId = conversationAssistant.id.toString()
    val topSecuritySettings = setting.securitySettings
    LaunchedEffect(topAssistantLockId) {
        me.rerere.rikkahub.ui.pages.security.AppLockManager.onAssistantActive(topAssistantLockId, topSecuritySettings)
    }
    val topUnlockedAssistantIds by me.rerere.rikkahub.ui.pages.security.AppLockManager.unlockedAssistantIds.collectAsStateWithLifecycle()
    if (topSecuritySettings.isAssistantLocked(topAssistantLockId) && topAssistantLockId !in topUnlockedAssistantIds) {
        var showSwitchAssistantSheet by remember { mutableStateOf(false) }
        val otherAssistants = setting.assistants.filter { it.id != conversationAssistant.id }
        val showSwitcher = topSecuritySettings.customization.showAssistantSwitcher && otherAssistants.isNotEmpty()

        if (showSwitchAssistantSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSwitchAssistantSheet = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Use another assistant",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    otherAssistants.forEach { candidate ->
                        val candidateLocked = topSecuritySettings.isAssistantLocked(candidate.id.toString()) &&
                            candidate.id.toString() !in topUnlockedAssistantIds
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showSwitchAssistantSheet = false
                                    navigateToAssistantConversation(candidate)
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                me.rerere.rikkahub.ui.components.ui.UIAvatar(
                                    name = candidate.name.ifBlank { "Assistant" },
                                    value = candidate.avatar,
                                    modifier = Modifier.size(44.dp),
                                )
                                Text(
                                    text = candidate.name.ifBlank { "Unnamed Assistant" },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                if (candidateLocked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Locked",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        me.rerere.rikkahub.ui.pages.security.AppLockOverlayGate(
            securitySettings = topSecuritySettings,
            credential = topSecuritySettings.effectiveAssistantCredential(topAssistantLockId),
            title = conversationAssistant.name.ifBlank { "Assistant Locked" },
            subtitle = "Unlock this assistant to view or send messages",
            showCloseButton = false,
            onUnlocked = { me.rerere.rikkahub.ui.pages.security.AppLockManager.unlockAssistant(topAssistantLockId) },
            onRecovered = { me.rerere.rikkahub.ui.pages.security.AppLockManager.unlockAssistant(topAssistantLockId) },
            avatarContent = {
                me.rerere.rikkahub.ui.components.ui.UIAvatar(
                    name = conversationAssistant.name.ifBlank { "Assistant" },
                    value = conversationAssistant.avatar,
                    modifier = Modifier.size(72.dp),
                )
            },
            bottomContent = if (showSwitcher) {
                {
                    TextButton(onClick = { showSwitchAssistantSheet = true }) {
                        Text("Use another assistant")
                    }
                }
            } else null,
        )
        return
    }

    when {
        useWideLayout -> {
            AssistantChatTheme(assistant = conversationAssistant) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) {
                    val wideHazeState = rememberHazeState()
                    val wideBlur = remember(setting.displaySetting.enableBlurEffect, wideHazeState) {
                        LastChatBlur(
                            enabled = setting.displaySetting.enableBlurEffect,
                            hazeState = wideHazeState,
                        )
                    }
                    val widePanelWidth by androidx.compose.animation.core.animateDpAsState(
                        targetValue = if (isWidePanelCollapsed) 80.dp else wideDrawerExpandedWidth,
                        animationSpec = androidx.compose.animation.core.tween(
                            durationMillis = 260,
                            easing = androidx.compose.animation.core.FastOutSlowInEasing
                        ),
                        label = "chat_wide_panel_width"
                    )
                    val widePanelHaptics = rememberPremiumHaptics(enabled = setting.displaySetting.enableUIHaptics)
                    var widePanelDragX by remember { mutableStateOf(0f) }
                    val wideEffectiveDisplaySetting = setting.getEffectiveDisplaySetting(conversationAssistant)
                    val wideShowsNewChatContent =
                        wideEffectiveDisplaySetting.newChatHeaderStyle != me.rerere.rikkahub.data.datastore.NewChatHeaderStyle.NONE ||
                            wideEffectiveDisplaySetting.newChatContentStyle != me.rerere.rikkahub.data.datastore.NewChatContentStyle.NONE
                    val showWideBottomFade =
                        hasConversationMessages(conversation) ||
                            conversationAssistant.presetMessages.isNotEmpty() ||
                            activePersistenceMode == ChatPersistenceMode.TEMPORARY ||
                            !wideShowsNewChatContent
                    CompositionLocalProvider(LocalLastChatBlur provides wideBlur) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AssistantBackground(
                            assistant = conversationAssistant,
                            modifier = Modifier
                                .fillMaxSize()
                                .lastChatBlurSource()
                        )
                        ChatWidePanelEdgeFadeOverlay(
                            width = widePanelWidth,
                            placement = chatTopBarPlacement(setting),
                            showBottomFade = showWideBottomFade,
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                        Row(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(widePanelWidth)
                                    .fillMaxHeight()
                                    .clipToBounds()
                                    .pointerInput(isWidePanelCollapsed) {
                                        detectHorizontalDragGestures(
                                            onDragStart = {
                                                widePanelDragX = 0f
                                            },
                                            onHorizontalDrag = { change, dragAmount ->
                                                widePanelDragX += dragAmount
                                                change.consume()
                                            },
                                            onDragEnd = {
                                                val threshold = 36.dp.toPx()
                                                val shouldCollapse = !isWidePanelCollapsed && widePanelDragX < -threshold
                                                val shouldExpand = isWidePanelCollapsed && widePanelDragX > threshold
                                                when {
                                                    shouldCollapse -> {
                                                        widePanelHaptics.perform(HapticPattern.Pop)
                                                        isWidePanelCollapsed = true
                                                    }

                                                    shouldExpand -> {
                                                        widePanelHaptics.perform(HapticPattern.Pop)
                                                        isWidePanelCollapsed = false
                                                    }
                                                }
                                                widePanelDragX = 0f
                                            },
                                            onDragCancel = {
                                                widePanelDragX = 0f
                                            }
                                        )
                                    }
                            ) {
                                AnimatedContent(
                                    targetState = isWidePanelCollapsed,
                                    transitionSpec = {
                                        (fadeIn(
                                            animationSpec = androidx.compose.animation.core.spring(
                                                dampingRatio = 0.7f,
                                                stiffness = 360f
                                            )
                                        ) + scaleIn(
                                            initialScale = 0.96f,
                                            animationSpec = androidx.compose.animation.core.spring(
                                                dampingRatio = 0.7f,
                                                stiffness = 360f
                                            )
                                        )) togetherWith (fadeOut(
                                            animationSpec = androidx.compose.animation.core.spring(
                                                dampingRatio = 0.85f,
                                                stiffness = 420f
                                            )
                                        ) + scaleOut(
                                            targetScale = 0.96f,
                                            animationSpec = androidx.compose.animation.core.spring(
                                                dampingRatio = 0.85f,
                                                stiffness = 420f
                                            )
                                        )) using SizeTransform(clip = true)
                                    },
                                    label = "chat_side_panel",
                                    modifier = Modifier.fillMaxSize()
                                ) { collapsed ->
                                    if (collapsed) {
                                        CollapsedChatSideRail(
                                            current = conversation,
                                            settings = setting,
                                            onExpand = { isWidePanelCollapsed = false },
                                            onOpenImageGen = { navController.navigate(Screen.Studio()) },
                                            onOpenStatistics = { navController.navigate(Screen.Menu) },
                                            onOpenSettings = { navController.navigate(Screen.Setting) },
                                            onOpenAssistant = {
                                                showWideRailAssistantPicker = true
                                            },
                                            vm = vm
                                        )
                                    } else {
                                        ChatDrawerContent(
                                            navController = navController,
                                            current = conversation,
                                            vm = vm,
                                            settings = setting,
                                            inputState = inputState,
                                            activePersistenceMode = activePersistenceMode,
                                            drawerState = null,
                                            presentation = ChatDrawerPresentation.PermanentPane,
                                            collapsedWidth = wideDrawerExpandedWidth,
                                            expandedWidth = wideDrawerExpandedWidth,
                                            onCollapseRequest = { isWidePanelCollapsed = true },
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                ChatPageContent(
                                    inputState = inputState,
                                    loadingJob = loadingJob,
                                    setting = setting,
                                    currentAssistant = conversationAssistant,
                                    conversationInitialized = conversationInitialized,
                                    conversation = conversation,
                                    drawerState = drawerState,
                                    navController = navController,
                                    vm = vm,
                                    chatListState = chatListState,
                                    chatListReady = chatListReady,
                                    chatAnimationsEnabled = chatAnimationsEnabled,
                                    enableWebSearch = enableWebSearch,
                                    currentSearchMode = currentSearchMode,
                                    currentChatModel = currentChatModel,
                                    conversationPersistenceMode = conversationPersistenceMode,
                                    manualTemporaryChat = manualTemporaryChat,
                                    onManualTemporaryChatChange = { manualTemporaryChat = it },
                                    bigScreen = true,
                                    contentMaxWidth = chatContentMaxWidth,
                                    inputMaxWidth = inputMaxWidth,
                                    initialSearchQuery = searchQuery,
                                    renderBackground = false,
                                    inheritedBlur = wideBlur,
                                )
                            }
                            if (browserSheetOpen && setting.browserSettings.enableTabletSplitPane) {
                                var splitBrowserWidthDp by rememberSaveable { mutableStateOf(420f) }
                                val density = androidx.compose.ui.platform.LocalDensity.current
                                Box(
                                    modifier = Modifier
                                        .width(8.dp)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                        .pointerInput(Unit) {
                                            detectHorizontalDragGestures { change, dragAmount ->
                                                change.consume()
                                                val deltaDp = with(density) { dragAmount.toDp().value }
                                                splitBrowserWidthDp = (splitBrowserWidthDp - deltaDp).coerceIn(300f, 580f)
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .width(splitBrowserWidthDp.dp)
                                        .fillMaxHeight(),
                                ) {
                                    me.rerere.rikkahub.ui.browser.BrowserPaneContent(
                                        tabPool = browserTabPool,
                                        browserSettings = setting.browserSettings,
                                        assistantName = conversationAssistant.name.ifBlank { "Assistant" },
                                        onOpenSettings = { navController.navigate(Screen.SettingBrowser) },
                                        onOpenSecrets = { navController.navigate(Screen.BrowserSecrets) },
                                        onSendPageToChat = { pagePayload ->
                                            val current = inputState.textContent.text.toString()
                                            val merged = if (current.isBlank()) pagePayload else "$current\n\n$pagePayload"
                                            inputState.setMessageTextAndFocus(merged, scope)
                                        },
                                        onDismiss = { browserTabPool.closeBrowserSheet() },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .statusBarsPadding()
                                            .navigationBarsPadding(),
                                    )
                                }
                            }
                        }
                        if (showWideRailAssistantPicker) {
                            me.rerere.rikkahub.ui.components.ai.AssistantPickerSheet(
                                settings = setting,
                                currentAssistant = conversationAssistant,
                                onAssistantSelected = { assistant ->
                                    vm.setSelectedAssistant(assistant.id)
                                },
                                onNavigate = { assistant ->
                                    showWideRailAssistantPicker = false
                                    navigateToAssistantConversation(assistant)
                                },
                                onDismiss = {
                                    showWideRailAssistantPicker = false
                                }
                            )
                        }
                    }
                    }
                }
            }
        }

        else -> {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ChatDrawerContent(
                        navController = navController,
                        current = conversation,
                        vm = vm,
                        settings = setting,
                        inputState = inputState,
                        activePersistenceMode = activePersistenceMode,
                        drawerState = drawerState,
                        presentation = ChatDrawerPresentation.Modal,
                    )
                }
            ) {
                ChatPageContent(
                    inputState = inputState,
                    loadingJob = loadingJob,
                    setting = setting,
                    currentAssistant = conversationAssistant,
                    conversationInitialized = conversationInitialized,
                    conversation = conversation,
                    drawerState = drawerState,
                    navController = navController,
                    vm = vm,
                    chatListState = chatListState,
                    chatListReady = chatListReady,
                    chatAnimationsEnabled = chatAnimationsEnabled,
                    enableWebSearch = enableWebSearch,
                    currentSearchMode = currentSearchMode,
                    currentChatModel = currentChatModel,
                    conversationPersistenceMode = conversationPersistenceMode,
                    manualTemporaryChat = manualTemporaryChat,
                    onManualTemporaryChatChange = { manualTemporaryChat = it },
                    bigScreen = false,
                    contentMaxWidth = chatContentMaxWidth,
                    inputMaxWidth = inputMaxWidth,
                    initialSearchQuery = searchQuery,
                )
            }
            BackHandler(drawerState.isOpen) {
                scope.launch { drawerState.close() }
            }
        }
    }

    if (browserSheetOpen && (!useWideLayout || !setting.browserSettings.enableTabletSplitPane)) {
        me.rerere.rikkahub.ui.browser.BrowserSheet(
            tabPool = browserTabPool,
            browserSettings = setting.browserSettings,
            assistantName = conversationAssistant.name.ifBlank { "Assistant" },
            onOpenSettings = {
                browserTabPool.closeBrowserSheet()
                navController.navigate(Screen.SettingBrowser)
            },
            onOpenSecrets = {
                browserTabPool.closeBrowserSheet()
                navController.navigate(Screen.BrowserSecrets)
            },
            onSendPageToChat = { pagePayload ->
                val current = inputState.textContent.text.toString()
                val merged = if (current.isBlank()) pagePayload else "$current\n\n$pagePayload"
                inputState.setMessageTextAndFocus(merged, scope)
                browserTabPool.closeBrowserSheet()
            },
            onDismiss = { browserTabPool.closeBrowserSheet() },
        )
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ChatPageContent(
    inputState: ChatInputState,
    loadingJob: Job?,
    setting: Settings,
    currentAssistant: Assistant,
    conversationInitialized: Boolean,
    bigScreen: Boolean,
    conversation: Conversation,
    drawerState: DrawerState,
    navController: NavHostController,
    vm: ChatVM,
    chatListState: LazyListState,
    chatListReady: Boolean,
    chatAnimationsEnabled: Boolean,
    enableWebSearch: Boolean,
    currentSearchMode: me.rerere.rikkahub.data.model.AssistantSearchMode,
    currentChatModel: Model?,
    conversationPersistenceMode: ChatPersistenceMode,
    manualTemporaryChat: Boolean,
    onManualTemporaryChatChange: (Boolean) -> Unit,
    contentMaxWidth: Dp = Dp.Unspecified,
    inputMaxWidth: Dp = Dp.Unspecified,
    initialSearchQuery: String? = null,
    renderBackground: Boolean = true,
    inheritedBlur: LastChatBlur? = null,
) {

    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val context = LocalContext.current
    val modelRequiredMessage = context.getString(R.string.chat_model_required)
    var previewMode by rememberSaveable { mutableStateOf(false) }
    val activePersistenceMode = when {
        manualTemporaryChat || conversationPersistenceMode == ChatPersistenceMode.TEMPORARY -> ChatPersistenceMode.TEMPORARY
        conversationPersistenceMode == ChatPersistenceMode.PERSIST_ON_REPLY -> ChatPersistenceMode.PERSIST_ON_REPLY
        else -> ChatPersistenceMode.NORMAL
    }
    val isTemporaryChat = activePersistenceMode == ChatPersistenceMode.TEMPORARY

    // State for user message regeneration confirmation dialog
    var showUserRegenerateConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var pendingUserRegenerateMessage by rememberSaveable { mutableStateOf<me.rerere.ai.ui.UIMessage?>(null) }
    var showToolbarOverflowMenu by remember { mutableStateOf(false) }
    var showContextUsagePopup by remember { mutableStateOf(false) }
    var showContextMapSheet by remember(conversation.id) { mutableStateOf(false) }
    var contextMapFocusCategory by remember { mutableStateOf<ContextMapCategory?>(null) }
    var openUsagePopupInLimitEditMode by remember { mutableStateOf(false) }
    var showContextManagementFromMap by remember(conversation.id) { mutableStateOf(false) }
    var isChatShareSelecting by rememberSaveable { mutableStateOf(false) }
    var selectedChatShareItems by remember(conversation.id) { mutableStateOf<Set<Uuid>>(emptySet()) }
    var showExportSheet by remember { mutableStateOf(false) }
    var chatSearchQuery by rememberSaveable(conversation.id) { mutableStateOf(initialSearchQuery.orEmpty()) }
    var consumedInitialSearchQuery by remember(conversation.id) { mutableStateOf<String?>(null) }
    val toolbarPlacement = chatTopBarPlacement(setting)
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val isGenerating = loadingJob != null
    var inputFocused by remember(conversation.id) { mutableStateOf(false) }
    val isTyping by remember(inputState) {
        derivedStateOf { inputFocused && inputState.textContent.text.isNotBlank() }
    }
    val conversationNodesSig = conversationMeterSignature(conversation)
    val cachedCurrentMessages = remember(conversationNodesSig) {
        conversation.currentMessages
    }
    val latestAssistantMessage = remember(conversationNodesSig) {
        cachedCurrentMessages.lastOrNull { it.role == me.rerere.ai.core.MessageRole.ASSISTANT }
    }
    val hasStreamedTokens = latestAssistantMessage?.toText()?.isNotBlank() == true
    val isUsingTools = latestAssistantMessage?.getToolCalls()?.isNotEmpty() == true
    val avatarMotionHints = remember(
        isGenerating,
        hasStreamedTokens,
        isUsingTools,
        inputFocused,
        isTyping,
    ) {
        AvatarMotionHints(
            isGenerating = isGenerating,
            hasStreamedTokens = hasStreamedTokens,
            isUsingTools = isUsingTools,
            inputFocused = inputFocused,
            isTyping = isTyping,
            hasError = false,
            idleMs = 0L,
        )
    }
    // Tell on-screen avatars what just happened so they can (rarely) glance at it.
    val avatarStage = LocalAvatarStage.current
    val messageCount = conversation.messageNodes.size
    var lastSeenMessageCount by remember(conversation.id) { mutableStateOf(messageCount) }
    val userMessageCount = remember(conversationNodesSig) {
        cachedCurrentMessages.count { it.role == me.rerere.ai.core.MessageRole.USER }
    }
    var lastSeenUserCount by remember(conversation.id) { mutableStateOf(userMessageCount) }
    LaunchedEffect(messageCount) {
        if (messageCount > lastSeenMessageCount) {
            // A send can land together with the reply's first node: count user turns.
            val sentByUser = userMessageCount > lastSeenUserCount
            avatarStage.emit(
                if (sentByUser) AvatarStage.EventKind.MessageSent else AvatarStage.EventKind.MessageArrived
            )
        }
        lastSeenMessageCount = messageCount
        lastSeenUserCount = userMessageCount
    }
    // Keyboard and app foreground changes, for the avatars.
    val imeOpen = WindowInsets.isImeVisible
    LaunchedEffect(imeOpen) {
        avatarStage.emit(if (imeOpen) AvatarStage.EventKind.KeyboardOpened else AvatarStage.EventKind.KeyboardClosed)
    }
    val avatarLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(avatarLifecycleOwner) {
        var wasStopped = false
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> wasStopped = true
                androidx.lifecycle.Lifecycle.Event.ON_START -> if (wasStopped) {
                    wasStopped = false
                    avatarStage.emit(AvatarStage.EventKind.AppResumed)
                }
                else -> Unit
            }
        }
        avatarLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { avatarLifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // What's in the composer (length, current line) — observe via snapshotFlow so typing never recomposes ChatPageContent.
    LaunchedEffect(inputState, avatarStage) {
        snapshotFlow { inputState.textContent.text.toString() }
            .collectLatest { text ->
                delay(150)
                avatarStage.updateComposer(text)
            }
    }
    // Engine21 UI hooks: attachments and the message editor.
    val attachCount = inputState.pendingAttachments.size
    var lastAttachCount by remember(conversation.id) { mutableStateOf(attachCount) }
    LaunchedEffect(attachCount) {
        if (attachCount > lastAttachCount) avatarStage.emit(AvatarStage.EventKind.AttachmentAdded, extra = attachCount - lastAttachCount)
        lastAttachCount = attachCount
    }
    val editingNow = inputState.isEditing()
    LaunchedEffect(editingNow) { if (editingNow) avatarStage.emit(AvatarStage.EventKind.EditorOpened) }
    LaunchedEffect(chatListState) {
        snapshotFlow { chatListState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (!scrolling) return@collect
                val startIndex = chatListState.firstVisibleItemIndex
                val startOffset = chatListState.firstVisibleItemScrollOffset
                delay(160)
                val dIndex = chatListState.firstVisibleItemIndex - startIndex
                val dOffset = chatListState.firstVisibleItemScrollOffset - startOffset
                val direction = when {
                    dIndex != 0 -> dIndex.coerceIn(-1, 1)
                    else -> dOffset.coerceIn(-1, 1)
                }
                if (direction != 0) avatarStage.emit(AvatarStage.EventKind.Scroll, direction = direction)
                // Several turns flew by in 160 ms: a fling (items per second).
                if (kotlin.math.abs(dIndex) >= 3) {
                    avatarStage.emit(AvatarStage.EventKind.Fling, direction = direction, magnitude = kotlin.math.abs(dIndex) / 0.16f)
                }
            }
    }
    val density = LocalDensity.current
    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val hazeState = rememberHazeState()
    val localBlur = remember(setting.displaySetting.enableBlurEffect, hazeState) {
        LastChatBlur(
            enabled = setting.displaySetting.enableBlurEffect,
            hazeState = hazeState,
        )
    }
    val blur = inheritedBlur ?: localBlur
    val requestContextUsage by vm.contextUsage.collectAsStateWithLifecycle()
    val contextCompressionStatus by vm.contextCompressionStatus.collectAsStateWithLifecycle()
    val assistantMemories by vm.assistantMemories.collectAsStateWithLifecycle()
    val assistantMemorySummary by vm.assistantMemorySummary.collectAsStateWithLifecycle()
    val boundWorkspace by vm.boundWorkspace.collectAsStateWithLifecycle()
    val pythonExtensionsRevision by vm.pythonExtensionsRevision.collectAsStateWithLifecycle()
    val studioHubItems by vm.studioHubItems.collectAsStateWithLifecycle()
    val studioHubRevision by vm.studioHubRevision.collectAsStateWithLifecycle()
    val browserTabPool = org.koin.compose.koinInject<me.rerere.rikkahub.data.browser.BrowserTabPool>()
    val browserSecretsStore = org.koin.compose.koinInject<me.rerere.rikkahub.data.browser.BrowserSecretsStore>()
    val browserSecretsRevision by browserSecretsStore.revision.collectAsStateWithLifecycle()
    val browserSteps = remember(conversationNodesSig, isGenerating) {
        me.rerere.rikkahub.ui.browser.collectBrowserSteps(cachedCurrentMessages, isGenerating)
    }
    var inspectedBrowserStepIndex by rememberSaveable(conversation.id) { mutableStateOf<Int?>(null) }
    val contextMeterUsage = rememberContextMeterUsage(
        enabled = setting.displaySetting.showContextTokenSummary,
        model = currentChatModel,
        conversation = conversation,
        conversationSignature = conversationNodesSig,
        assistant = currentAssistant,
        settings = setting,
        memoryCandidates = assistantMemories,
        memorySummary = assistantMemorySummary,
        boundWorkspace = boundWorkspace,
        pythonExtensionsRevision = pythonExtensionsRevision,
        studioHubItems = studioHubItems,
        studioHubRevision = studioHubRevision,
        browserSecretsStore = browserSecretsStore,
        browserSecretsRevision = browserSecretsRevision,
        persistenceMode = activePersistenceMode,
        inputState = inputState,
        requestUsage = requestContextUsage,
        isGenerating = isGenerating,
    )

    LaunchedEffect(contextMeterUsage) {
        if (contextMeterUsage == null) {
            showContextUsagePopup = false
            showContextMapSheet = false
        }
    }

    LaunchedEffect(conversation.id) {
        previewMode = false
        showToolbarOverflowMenu = false
        showUserRegenerateConfirmDialog = false
        pendingUserRegenerateMessage = null
        if (isChatShareSelecting) {
            isChatShareSelecting = false
            selectedChatShareItems = emptySet()
        }
    }
    
    // Auto-scroll to first matching message when opened from search
    LaunchedEffect(initialSearchQuery, conversation.id, conversation.messageNodes.isNotEmpty()) {
        if (
            !initialSearchQuery.isNullOrBlank() &&
            consumedInitialSearchQuery != initialSearchQuery &&
            conversation.messageNodes.isNotEmpty()
        ) {
            consumedInitialSearchQuery = initialSearchQuery
            // Find the first turn group in displayGroups (turnGroups prefix) containing the search query
            val matchIndex = conversation.messageNodes.groupIntoTurns().indexOfFirst { group ->
                group.nodes.any { node ->
                    node.currentMessage.toText().contains(initialSearchQuery, ignoreCase = true)
                }
            }
            if (matchIndex >= 0) {
                // Small delay to let the UI settle
                delay(100)
                chatListState.animateScrollToItem(matchIndex)
            }
        }
    }

    
    // Track the last selected search provider index so we can restore it when toggling on
    var lastProviderIndex by rememberSaveable { mutableStateOf(0) }
    
    // Update lastProviderIndex whenever currentSearchMode is Provider
    LaunchedEffect(currentSearchMode) {
        if (currentSearchMode is me.rerere.rikkahub.data.model.AssistantSearchMode.Provider) {
            lastProviderIndex = currentSearchMode.index
        }
    }


    fun navigateToAssistantConversation(selectedAssistant: Assistant) {
        scope.launch {
            val draft = inputState.toDraft()
            val newConversation = vm.createConversationForAssistant(selectedAssistant.id)
            ChatSessionDraftStore.moveDraft(
                fromConversationId = conversation.id,
                toConversationId = newConversation.id,
                draft = draft,
            )
            val draftNavigation = buildAssistantSwitchNavigation(
                persistenceMode = activePersistenceMode,
            )
            navigateToChatPage(
                navController = navController,
                chatId = newConversation.id,
                initText = draftNavigation.initText,
                initFiles = draftNavigation.initFiles.map(String::toUri),
                persistenceMode = draftNavigation.persistenceMode,
            )
        }
    }

    LaunchedEffect(conversation.id, initialSearchQuery) {
        chatSearchQuery = initialSearchQuery.orEmpty()
    }

    fun startChatShareSelection() {
        showToolbarOverflowMenu = false
        previewMode = false
        selectedChatShareItems = conversation.messageNodes.map { it.id }.toSet()
        isChatShareSelecting = true
    }

    fun cancelChatShareSelection() {
        isChatShareSelecting = false
        selectedChatShareItems = emptySet()
    }

    fun confirmChatShareSelection() {
        isChatShareSelecting = false
        if (selectedChatShareItems.isNotEmpty()) {
            showExportSheet = true
        }
    }


    LaunchedEffect(loadingJob) {
        inputState.loading = loadingJob != null
    }

    val a2uiConversationRepo = org.koin.compose.koinInject<me.rerere.rikkahub.data.repository.ConversationRepository>()
    val a2uiNavigateChatHandler: suspend (String, String?) -> Result<Unit> = remember(
        currentAssistant.id,
        navController,
        a2uiConversationRepo,
    ) {
        { targetConvId, targetMsgId ->
            val convUuid = runCatching { Uuid.parse(targetConvId) }.getOrNull()
            if (convUuid == null) {
                Result.failure(IllegalArgumentException("Invalid conversation ID"))
            } else {
                val targetConv = withContext(Dispatchers.IO) {
                    a2uiConversationRepo.getConversationById(convUuid)
                }
                when {
                    targetConv == null -> Result.failure(IllegalStateException("Source conversation not found"))
                    targetConv.assistantId != currentAssistant.id ->
                        Result.failure(IllegalStateException("Source conversation belongs to another assistant"))
                    targetConv.deletedAt != null ->
                        Result.failure(IllegalStateException("Source conversation was deleted"))
                    else -> {
                        withContext(Dispatchers.Main) {
                            navController.navigate(
                                Screen.Chat(
                                    id = targetConvId,
                                    scrollToMessageId = targetMsgId?.takeIf { it.isNotBlank() },
                                )
                            )
                        }
                        Result.success(Unit)
                    }
                }
            }
        }
    }
    AssistantChatTheme(assistant = currentAssistant) {
        val baseA2uiEnv = me.rerere.rikkahub.ui.components.a2ui.LocalA2uiEnvironment.current
        CompositionLocalProvider(
            me.rerere.rikkahub.ui.components.a2ui.LocalA2uiEnvironment provides baseA2uiEnv.copy(
                onNavigateChat = a2uiNavigateChatHandler,
            )
        ) {
        ProvideAvatarMotionHints(hints = avatarMotionHints) {
            CompositionLocalProvider(LocalLastChatBlur provides blur) {
            Surface(
                color = if (renderBackground) {
                    MaterialTheme.colorScheme.background
                } else {
                    Color.Transparent
                },
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (renderBackground) {
                        AssistantBackground(
                            assistant = currentAssistant,
                            modifier = Modifier.lastChatBlurSource()
                        )
                    }
                    Scaffold(
                topBar = if (toolbarPlacement == ChatToolbarPlacement.Top) {
                    {
                        ChatToolbar(
                            placement = ChatToolbarPlacement.Top,
                            settings = setting,
                            currentAssistant = currentAssistant,
                            conversationInitialized = conversationInitialized,
                            conversation = conversation,
                            bigScreen = bigScreen,
                            drawerState = drawerState,
                            previewMode = previewMode,
                            isTemporaryChat = isTemporaryChat,
                            currentChatModel = currentChatModel,
                            isGenerating = isGenerating,
                            showCloseAction = previewMode || isChatShareSelecting,
                            showTopFade = true,
                            vm = vm,
                            contextUsage = contextMeterUsage,
                            onContextMeterClick = {
                                showToolbarOverflowMenu = false
                                showContextUsagePopup = !showContextUsagePopup
                            },
                            onNewChat = {
                                navigateToChatPage(navController)
                            },
                            onOpenOverflowMenu = {
                                showContextUsagePopup = false
                                showToolbarOverflowMenu = !showToolbarOverflowMenu
                            },
                            onCloseAction = {
                                showToolbarOverflowMenu = false
                                if (previewMode) {
                                    previewMode = false
                                }
                                if (isChatShareSelecting) {
                                    cancelChatShareSelection()
                                }
                            },
                            onUpdateSettings = { newSettings ->
                                vm.updateSettings(newSettings, base = setting)
                            },
                            onSwitchAssistant = { assistant ->
                                navigateToAssistantConversation(assistant)
                            },
                            onToggleTemporaryChat = {
                                onManualTemporaryChatChange(!manualTemporaryChat)
                            }
                        )
                    }
                } else {
                    {
                        ChatTopFadeOverlay(
                            fadeHeight = chatBottomToolbarTopFadeHeight,
                        )
                    }
                },
                // Input is rendered manually at the bottom of the screen
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0.dp)
            ) { _ ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                ) {
                    val recentlyRestoredNodeIds = vm.recentlyRestoredNodeIds.collectAsStateWithLifecycle().value
                    val conversationSnapshots = remember { mutableMapOf<Uuid, Conversation>() }
                    val chatListStateSnapshots = remember { mutableMapOf<Uuid, LazyListState>() }
                    val searchQuerySnapshots = remember { mutableMapOf<Uuid, String?>() }
                    SideEffect {
                        conversationSnapshots[conversation.id] = conversation
                        chatListStateSnapshots[conversation.id] = chatListState
                        searchQuerySnapshots[conversation.id] = initialSearchQuery
                    }
                    AnimatedContent(
                        targetState = conversation.id,
                        transitionSpec = {
                            if (initialState == targetState) {
                                fadeIn(animationSpec = tween(0)) togetherWith fadeOut(animationSpec = tween(0))
                            } else {
                                fadeIn(animationSpec = tween(150)) togetherWith fadeOut(animationSpec = tween(110))
                            }
                        },
                        label = "chat_conversation_content",
                        modifier = Modifier.fillMaxSize(),
                    ) { targetConversationId ->
                        val frameConversation = if (targetConversationId == conversation.id) {
                            conversation
                        } else {
                            conversationSnapshots[targetConversationId] ?: Conversation.ofId(targetConversationId)
                        }
                        val frameListState = if (targetConversationId == conversation.id) {
                            chatListState
                        } else {
                            chatListStateSnapshots.getOrPut(targetConversationId) { LazyListState() }
                        }
                        val frameInitialSearchQuery = if (targetConversationId == conversation.id) {
                            initialSearchQuery
                        } else {
                            searchQuerySnapshots[targetConversationId]
                        }
                        CompositionLocalProvider(
                            LocalChatAnimationsEnabled provides chatAnimationsEnabled,
                            LocalChatSendMessage provides { prompt ->
                                if (currentChatModel != null) {
                                    vm.handleMessageSend(listOf(me.rerere.ai.ui.UIMessagePart.Text(prompt)))
                                } else {
                                    toaster.show("Please select a model first")
                                }
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        alpha = if (targetConversationId != conversation.id || chatListReady) 1f else 0f
                                    }
                            ) {
                                ChatList(
                                    innerPadding = PaddingValues(
                                        top = chatListTopPadding(toolbarPlacement, statusBarTopPadding),
                                        bottom = chatListBottomPadding(toolbarPlacement)
                                    ),
                                    conversation = frameConversation,
                                    state = frameListState,
                                    loading = targetConversationId == conversation.id && loadingJob != null,
                                    previewMode = previewMode,
                                    settings = setting,
                                    recentlyRestoredNodeIds = recentlyRestoredNodeIds,
                                    initialSearchQuery = frameInitialSearchQuery,
                                    searchQuery = chatSearchQuery,
                                    onSearchQueryChange = { chatSearchQuery = it },
                                    shareSelecting = isChatShareSelecting,
                                    selectedShareItems = selectedChatShareItems,
                                    onSelectedShareItemsChange = { selectedChatShareItems = it },
                                    contentMaxWidth = contentMaxWidth,
                                    onJumpToMessage = { index ->
                                        previewMode = false
                                        scope.launch {
                                            // Wait for AnimatedContent transition to complete before scrolling
                                            delay(350)
                                            frameListState.animateScrollToItem(index)
                                        }
                                    },
                                    onRegenerate = { message ->
                                        if (message.role == me.rerere.ai.core.MessageRole.USER) {
                                            // User message regeneration always truncates - show confirmation
                                            pendingUserRegenerateMessage = message
                                            showUserRegenerateConfirmDialog = true
                                        } else {
                                            vm.regenerateAtMessage(message)
                                        }
                                    },
                                    onEdit = {
                                        inputState.editingMessage = it.id
                                        inputState.setContents(it.parts)
                                    },
                                    onGenerativeUiAction = { actionText ->
                                        vm.handleMessageSend(
                                            listOf(me.rerere.ai.ui.UIMessagePart.Text(actionText))
                                        )
                                    },
                                    onRequestGenerativeUiTurn = vm::executeGenerativeUiTurn,
                                    onDelete = { message ->
                                        scope.launch {
                                            val backup = frameConversation
                                            val removedIds = vm.deleteMessage(message)
                                            toaster.show(
                                                message = context.getString(R.string.message_deleted),
                                                action = me.rerere.rikkahub.ui.components.ui.ToastAction(
                                                    label = context.getString(R.string.undo),
                                                    onClick = {
                                                        vm.restoreConversationHistory(backup)
                                                        vm.markNodesAsRestored(removedIds)
                                                    }
                                                )
                                            )
                                        }
                                    },
                                    onUpdateMessage = { newNode ->
                                        val oldNode = frameConversation.messageNodes.find { it.id == newNode.id }
                                        if (oldNode != null) {
                                            if (oldNode.selectIndex != newNode.selectIndex) {
                                                vm.selectMessageNode(newNode.id, newNode.selectIndex)
                                            } else {
                                                vm.restoreConversationHistory(
                                                    frameConversation.copy(
                                                        messageNodes = frameConversation.messageNodes.map { node ->
                                                            if (node.id == newNode.id) {
                                                                newNode
                                                            } else {
                                                                node
                                                            }
                                                        }
                                                    )
                                                )
                                            }
                                        }
                                    },
                                    onForkMessage = {
                                        scope.launch {
                                            val forkConversation = vm.forkMessage(it)
                                            if (forkConversation != null) {
                                                navigateToChatPage(navController, forkConversation.id)
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }

                ChatExportSheet(
                    visible = showExportSheet,
                    onDismissRequest = {
                        showExportSheet = false
                        selectedChatShareItems = emptySet()
                    },
                    conversation = conversation,
                    selectedMessages = conversation.messageNodes
                        .filter { it.id in selectedChatShareItems }
                        .map { it.currentMessage }
                )

                val hasConversationContent = hasConversationMessages(conversation)
                val hasAnyPresetMessages = hasConversationPresetMessages(conversation, currentAssistant)
                val effectiveDisplaySetting = setting.getEffectiveDisplaySetting(currentAssistant)
                val scrollToBottomRevealThresholdPx = with(density) { 72.dp.roundToPx() }
                val showScrollToBottomButton by remember(
                    chatListState,
                    previewMode,
                    hasConversationContent,
                    scrollToBottomRevealThresholdPx,
                ) {
                    derivedStateOf {
                        if (previewMode || !hasConversationContent) {
                            false
                        } else {
                            val layoutInfo = chatListState.layoutInfo
                            val totalItems = layoutInfo.totalItemsCount
                            if (totalItems <= 0) {
                                false
                            } else {
                                val lastContentIndex = (totalItems - 2).coerceAtLeast(0)
                                val lastContentItem = layoutInfo.visibleItemsInfo
                                    .firstOrNull { it.index == lastContentIndex }
                                val lastContentBottom = lastContentItem?.let { it.offset + it.size }
                                val isNearBottom = lastContentBottom != null &&
                                    lastContentBottom <= layoutInfo.viewportEndOffset + scrollToBottomRevealThresholdPx
                                chatListState.canScrollForward && !isNearBottom
                            }
                        }
                    }
                }
                
                // Temporary chat overlay
                androidx.compose.animation.AnimatedVisibility(
                    visible = isTemporaryChat && !hasConversationContent && !hasAnyPresetMessages,
                    enter = androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HistoryToggleOff,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Text(
                            text = stringResource(R.string.temporary_chat_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
                
                val headerStyle = effectiveDisplaySetting.newChatHeaderStyle
                val contentStyle = effectiveDisplaySetting.newChatContentStyle
                val showNewChatContent = headerStyle != me.rerere.rikkahub.data.datastore.NewChatHeaderStyle.NONE || contentStyle != me.rerere.rikkahub.data.datastore.NewChatContentStyle.NONE
                val showModeComposer = previewMode || isChatShareSelecting
                
                // Detect keyboard visibility
                val isKeyboardOpen = WindowInsets.isImeVisible
                
                // Hide new chat content when keyboard is open or text/media is in input.
                // Guarded with derivedStateOf and skipped completely on non-empty chats so typing never recomposes ChatPageContent.
                val canShowNewChatEmptyState = !isTemporaryChat &&
                    !hasConversationContent &&
                    !hasAnyPresetMessages &&
                    showNewChatContent &&
                    !isKeyboardOpen &&
                    !showModeComposer
                val hasTextInput by remember(inputState, canShowNewChatEmptyState) {
                    derivedStateOf {
                        if (!canShowNewChatEmptyState) {
                            false
                        } else {
                            inputState.textContent.text.isNotEmpty() || inputState.messageContent.isNotEmpty()
                        }
                    }
                }
                val shouldShowNewChatContent = canShowNewChatEmptyState && !hasTextInput
                
                // State for assistant picker triggered from header avatar
                var showHeaderAssistantPicker by remember { mutableStateOf(false) }
                
                androidx.compose.animation.AnimatedVisibility(
                    visible = shouldShowNewChatContent,
                    enter = androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.fadeOut(),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = 28.dp)
                ) {
                    val starterContext = androidx.compose.ui.platform.LocalContext.current
                    val starterProviderManager = org.koin.compose.koinInject<me.rerere.ai.provider.ProviderManager>()
                    val starterSecretKeyManager = org.koin.compose.koinInject<me.rerere.rikkahub.data.datastore.SecretKeyManager>()
                    val starterConversationDao = org.koin.compose.koinInject<me.rerere.rikkahub.data.db.dao.ConversationDAO>()
                    val starterMemorySummaryDao = org.koin.compose.koinInject<me.rerere.rikkahub.data.db.dao.MemorySummaryDao>()
                    var dailyStarterPrompts by remember(currentAssistant.id) {
                        mutableStateOf<List<me.rerere.rikkahub.data.repository.StarterPromptPreset>>(emptyList())
                    }
                    LaunchedEffect(currentAssistant.id) {
                        val idStr = currentAssistant.id.toString()
                        val cached = me.rerere.rikkahub.data.repository.DailyStarterPromptsManager
                            .getCachedPrompts(starterContext, idStr)
                        if (cached.isNotEmpty()) {
                            dailyStarterPrompts = cached
                        }
                        if (me.rerere.rikkahub.data.repository.DailyStarterPromptsManager.needsDailyRefresh(starterContext, idStr)) {
                            val refreshed = me.rerere.rikkahub.data.repository.DailyStarterPromptsManager.refreshIfNeeded(
                                context = starterContext,
                                assistant = currentAssistant,
                                settings = setting,
                                providerManager = starterProviderManager,
                                secretKeyManager = starterSecretKeyManager,
                                conversationDao = starterConversationDao,
                                memorySummaryDao = starterMemorySummaryDao,
                            )
                            if (refreshed.isNotEmpty()) {
                                dailyStarterPrompts = refreshed
                            }
                        }
                    }

                    NewChatContent(
                        assistant = currentAssistant,
                        headerStyle = headerStyle,
                        contentStyle = contentStyle,
                        showAvatarInHeader = effectiveDisplaySetting.newChatShowAvatar,
                        hasBackgroundImage = currentAssistant.background != null,
                        dynamicPrompts = dailyStarterPrompts,
                        onTemplateClick = { prompt ->
                            // Set text and focus the input field to show keyboard
                            inputState.setMessageTextAndFocus(prompt, scope)
                        },
                        onNavigateToImageGen = {
                            navController.navigate(Screen.ImageGen)
                        },
                        onAvatarClick = {
                            showHeaderAssistantPicker = true
                        }
                    )
                }
                
                // Assistant picker sheet triggered from header avatar
                if (showHeaderAssistantPicker) {
                    me.rerere.rikkahub.ui.components.ai.AssistantPickerSheet(
                        settings = setting,
                        currentAssistant = currentAssistant,
                        onAssistantSelected = { selectedAssistant ->
                            vm.setSelectedAssistant(selectedAssistant.id)
                        },
                        onNavigate = { selectedAssistant ->
                            showHeaderAssistantPicker = false
                            navigateToAssistantConversation(selectedAssistant)
                        },
                        onDismiss = { showHeaderAssistantPicker = false }
                    )
                }

                // User message regeneration confirmation dialog
                if (showUserRegenerateConfirmDialog && pendingUserRegenerateMessage != null) {
                    AlertDialog(
                        onDismissRequest = {
                            showUserRegenerateConfirmDialog = false
                            pendingUserRegenerateMessage = null
                        },
                        title = { Text(stringResource(R.string.chat_regenerate_user_message_title)) },
                        text = {
                            Text(stringResource(R.string.chat_regenerate_user_message_warning))
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    pendingUserRegenerateMessage?.let { message ->
                                        vm.regenerateAtMessage(message)
                                    }
                                    showUserRegenerateConfirmDialog = false
                                    pendingUserRegenerateMessage = null
                                }
                            ) {
                                Text(stringResource(R.string.regenerate))
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    showUserRegenerateConfirmDialog = false
                                    pendingUserRegenerateMessage = null
                                }
                            ) {
                                Text(stringResource(R.string.cancel))
                            }
                        }
                    )
                }

                // Gradient behind floating toolbar - hidden when showing new chat content
                androidx.compose.animation.AnimatedVisibility(
                    visible = hasConversationContent || hasAnyPresetMessages || isTemporaryChat || !showNewChatContent,
                    enter = androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(
                                brush = if (toolbarPlacement == ChatToolbarPlacement.Bottom) {
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.97f)
                                        )
                                    )
                                } else {
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
                                        )
                                    )
                                }
                            )
                    )
                }

                val bottomToolbarContent: (@Composable () -> Unit)? = if (toolbarPlacement == ChatToolbarPlacement.Bottom) {
                    {
                        ChatToolbar(
                            placement = ChatToolbarPlacement.Bottom,
                            settings = setting,
                            currentAssistant = currentAssistant,
                            conversationInitialized = conversationInitialized,
                            conversation = conversation,
                            bigScreen = bigScreen,
                            drawerState = drawerState,
                            previewMode = previewMode,
                            isTemporaryChat = isTemporaryChat,
                            currentChatModel = currentChatModel,
                            isGenerating = isGenerating,
                            showCloseAction = previewMode || isChatShareSelecting,
                            vm = vm,
                            contextUsage = contextMeterUsage,
                            onContextMeterClick = {
                                showToolbarOverflowMenu = false
                                showContextUsagePopup = !showContextUsagePopup
                            },
                            onNewChat = {
                                navigateToChatPage(navController)
                            },
                            onOpenOverflowMenu = {
                                showContextUsagePopup = false
                                showToolbarOverflowMenu = !showToolbarOverflowMenu
                            },
                            onCloseAction = {
                                showToolbarOverflowMenu = false
                                if (previewMode) {
                                    previewMode = false
                                }
                                if (isChatShareSelecting) {
                                    cancelChatShareSelection()
                                }
                            },
                            onUpdateSettings = { newSettings ->
                                vm.updateSettings(newSettings, base = setting)
                            },
                            onSwitchAssistant = { assistant ->
                                navigateToAssistantConversation(assistant)
                            },
                            onToggleTemporaryChat = {
                                onManualTemporaryChatChange(!manualTemporaryChat)
                            }
                        )
                    }
                } else {
                    null
                }

                if (showModeComposer) {
                    ChatModeBottomControls(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .then(
                                if (inputMaxWidth != Dp.Unspecified) {
                                    Modifier.widthIn(max = inputMaxWidth)
                                } else {
                                    Modifier
                                }
                            ),
                        showSearch = previewMode,
                        searchQuery = chatSearchQuery,
                        onSearchQueryChange = { chatSearchQuery = it },
                        showShareSelection = isChatShareSelecting,
                        selectedCount = selectedChatShareItems.size,
                        allSelected = selectedChatShareItems.isNotEmpty() &&
                            selectedChatShareItems.size == conversation.messageNodes.size,
                        onCancelShareSelection = { cancelChatShareSelection() },
                        onToggleSelectAll = {
                            selectedChatShareItems = if (selectedChatShareItems.isNotEmpty()) {
                                emptySet()
                            } else {
                                conversation.messageNodes.map { it.id }.toSet()
                            }
                        },
                        onConfirmShareSelection = { confirmChatShareSelection() },
                        bottomAccessory = bottomToolbarContent,
                        bottomPadding = if (toolbarPlacement == ChatToolbarPlacement.Bottom) 12.dp else 24.dp,
                    )
                } else {
                    MinimalChatInput(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .avatarTarget(AvatarStage.Target.Composer)
                        .then(
                            if (inputMaxWidth != Dp.Unspecified) {
                                Modifier.widthIn(max = inputMaxWidth)
                            } else {
                                Modifier
                            }
                        ),
                    state = inputState,
                    onInputFocusChanged = { focused -> inputFocused = focused },
                    settings = setting,
                    conversation = conversation,
                    mcpManager = vm.mcpManager,
                    chatSuggestions = conversation.chatSuggestions,
                    onClickSuggestion = { suggestion ->
                        if (currentChatModel != null) {
                            vm.handleMessageSend(
                                listOf(me.rerere.ai.ui.UIMessagePart.Text(suggestion)),
                                persistenceMode = activePersistenceMode
                            )
                        } else {
                            toaster.show(modelRequiredMessage, type = ToastType.Error)
                        }
                    },
                    onCancelClick = {
                        vm.stopGeneration()
                        loadingJob?.cancel()
                    },
                    enableSearch = enableWebSearch,
                    onToggleSearch = {
                        if (enableWebSearch) {
                            vm.updateAssistantSearchMode(me.rerere.rikkahub.data.model.AssistantSearchMode.Off)
                        } else {
                            if (setting.searchServices.isNotEmpty()) {
                                val validIndex = lastProviderIndex.coerceIn(0, setting.searchServices.lastIndex)
                                vm.updateAssistantSearchMode(me.rerere.rikkahub.data.model.AssistantSearchMode.Provider(validIndex))
                            }
                        }
                    },
                    onSendClick = {
                        if (inputState.isEditing()) {
                            vm.handleMessageEdit(
                                parts = inputState.getContents(),
                                messageId = inputState.editingMessage!!,
                            )
                        } else {
                            if (currentChatModel == null) {
                                toaster.show(modelRequiredMessage, type = ToastType.Error)
                                return@MinimalChatInput
                            }
                            vm.handleMessageSend(
                                inputState.getContents(),
                                persistenceMode = activePersistenceMode
                            )
                        }
                        inputState.clearInput()
                    },
                    onLongSendClick = {
                        if (inputState.isEditing()) {
                            vm.handleMessageEdit(
                                parts = inputState.getContents(),
                                messageId = inputState.editingMessage!!,
                            )
                        } else {
                            if (currentChatModel == null) {
                                toaster.show(modelRequiredMessage, type = ToastType.Error)
                                return@MinimalChatInput
                            }
                            vm.handleMessageSend(
                                content = inputState.getContents(),
                                answer = false,
                                persistenceMode = activePersistenceMode
                            )
                        }
                        inputState.clearInput()
                    },
                    onUpdateChatModel = {
                        vm.setChatModel(it)
                    },
                    onUpdateAssistant = {
                        vm.updateConversationAssistant(it)
                    },
                    onUpdateSearchService = { index ->
                        vm.updateAssistantSearchMode(me.rerere.rikkahub.data.model.AssistantSearchMode.Provider(index))
                    },
                    onClearContext = {
                        vm.handleMessageTruncate()
                    },
                    onUpdateConversation = { updatedConversation ->
                        vm.updateConversation(updatedConversation)
                    },
                    onToolApproval = { toolCallId, approved, reason, answer ->
                        vm.handleToolApproval(
                            toolCallId = toolCallId,
                            approved = approved,
                            reason = reason,
                            answer = answer,
                        )
                    },
                    onNavigateToLorebook = { lorebookId ->
                        navController.navigate(Screen.SettingLorebookDetail(lorebookId))
                    },
                    onRefreshContext = vm::optimizeContext,
                    contextCompressionStatus = contextCompressionStatus,
                    contextUsage = contextMeterUsage,
                    onCancelContextCompression = vm::cancelContextOptimization,
                    onDeleteFile = { vm.deleteFile(it) },
                    topAccessory = {
                        me.rerere.rikkahub.ui.browser.BrowserHandOverCard(
                            onOpenBrowser = { url -> browserTabPool.openBrowserSheet(url) },
                        )
                        me.rerere.rikkahub.ui.browser.BrowserRiskApprovalCard()
                        me.rerere.rikkahub.ui.browser.EnvSecretRequestDialogHost()
                        val hasUserMsgAfterBrowser = remember(conversation.currentMessages.size, browserSteps) {
                            me.rerere.rikkahub.ui.browser.hasUserMessageAfterBrowserSteps(
                                conversation.currentMessages,
                                browserSteps,
                            )
                        }
                        me.rerere.rikkahub.ui.browser.BrowserMiniPreviewBar(
                            steps = browserSteps,
                            browserSettings = setting.browserSettings,
                            tabPool = browserTabPool,
                            conversationId = conversation.id.toString(),
                            hasUserMessageAfterSteps = hasUserMsgAfterBrowser,
                            isChatScrolling = chatListState.isScrollInProgress,
                            onInspectStep = { idx -> inspectedBrowserStepIndex = idx },
                        )
                    },
                    bottomAccessory = bottomToolbarContent,
                    showScrollToBottomButton = showScrollToBottomButton,
                    onScrollToBottomClick = {
                        scope.launch {
                            val targetIndex = (chatListState.layoutInfo.totalItemsCount - 1)
                                .coerceAtLeast(0)
                            chatListState.animateScrollToItem(targetIndex)
                        }
                    },
                    bottomPadding = if (toolbarPlacement == ChatToolbarPlacement.Bottom) 12.dp else 24.dp,
                )
                }

                }
            }

            contextMeterUsage?.let { usage ->
                ContextUsageMenu(
                    visible = showContextUsagePopup,
                    usage = usage,
                    model = currentChatModel,
                    placement = toolbarPlacement,
                    initialEditingLimit = openUsagePopupInLimitEditMode,
                    onUpdateModelLimit = { limit ->
                        currentChatModel?.let { vm.updateModelContextLimit(it.id, limit) }
                    },
                    onOpenContextMap = { focusCategory ->
                        openUsagePopupInLimitEditMode = false
                        showContextUsagePopup = false
                        contextMapFocusCategory = focusCategory
                        showContextMapSheet = true
                    },
                    onDismissRequest = {
                        openUsagePopupInLimitEditMode = false
                        showContextUsagePopup = false
                    },
                )
            }

            if (showContextMapSheet && contextMeterUsage != null) {
                ContextMapSheet(
                    usage = contextMeterUsage,
                    assistant = currentAssistant,
                    model = currentChatModel,
                    initialFocusCategory = contextMapFocusCategory,
                    onNavigate = { screen ->
                        showContextMapSheet = false
                        navController.navigate(screen)
                    },
                    onOpenContextManagement = {
                        showContextMapSheet = false
                        showContextManagementFromMap = true
                    },
                    chatToolCallRetentionEnabled = conversation.toolCallRetentionEnabled,
                    chatToolCallRetentionMessages = conversation.toolCallRetentionMessages,
                    onUpdateToolCallRetention = { enabled, maxMessages ->
                        vm.updateConversation(
                            conversation.copy(
                                toolCallRetentionEnabled = enabled,
                                toolCallRetentionMessages = maxMessages?.coerceAtLeast(0),
                            )
                        )
                    },
                    onOpenLimitEditor = {
                        showContextMapSheet = false
                        openUsagePopupInLimitEditMode = true
                        showContextUsagePopup = true
                    },
                    onDismiss = { showContextMapSheet = false },
                )
            }

            if (showContextManagementFromMap) {
                ContextManagementDialog(
                    conversation = conversation,
                    assistant = currentAssistant,
                    model = currentChatModel,
                    usage = contextMeterUsage,
                    status = contextCompressionStatus,
                    onSummarize = vm::optimizeContext,
                    onCancel = vm::cancelContextOptimization,
                    onUpdateConversation = { vm.updateConversation(it) },
                    onDismiss = { showContextManagementFromMap = false },
                )
            }

            inspectedBrowserStepIndex?.let { stepIdx ->
                me.rerere.rikkahub.ui.browser.BrowserStepInspectorSheet(
                    steps = browserSteps,
                    initialIndex = stepIdx,
                    tabPool = browserTabPool,
                    liveSnapshotIntervalMs = setting.browserSettings.liveSnapshotIntervalMs,
                    onOpenLiveBrowser = { url, tabId ->
                        inspectedBrowserStepIndex = null
                        if (tabId != null) browserTabPool.selectTab(tabId)
                        browserTabPool.openBrowserSheet(url)
                    },
                    onDismiss = { inspectedBrowserStepIndex = null },
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showToolbarOverflowMenu,
                enter = fadeIn(
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = 0.75f,
                        stiffness = 360f,
                    )
                ),
                exit = fadeOut(
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = 0.85f,
                        stiffness = 420f,
                    )
                ),
                modifier = Modifier.fillMaxSize(),
            ) {
                val menuScale by transition.animateFloat(
                    transitionSpec = {
                        if (targetState == EnterExitState.Visible) {
                            androidx.compose.animation.core.spring(
                                dampingRatio = 0.75f,
                                stiffness = 360f,
                            )
                        } else {
                            androidx.compose.animation.core.spring(
                                dampingRatio = 0.85f,
                                stiffness = 420f,
                            )
                        }
                    },
                    label = "chat_toolbar_overflow_menu_scale",
                ) { state ->
                    if (state == EnterExitState.Visible) 1f else 0.96f
                }
                ChatToolbarOverflowMenu(
                    placement = toolbarPlacement,
                    menuScale = menuScale,
                    previewMode = previewMode,
                    hasConversationContent = conversation.messageNodes.isNotEmpty(),
                    chatListState = chatListState,
                    onDismissRequest = { showToolbarOverflowMenu = false },
                    onSearchClick = {
                        showToolbarOverflowMenu = false
                        previewMode = !previewMode
                    },
                    onShareClick = { startChatShareSelection() },
                )
            }
            }
        }
        }
    }
        }

}

}

@Composable
private fun ChatToolbarIconButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val haptics = rememberPremiumHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.6f,
            stiffness = 300f
        ),
        label = "chat_toolbar_icon_scale"
    )

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(999.dp))
            .let { modifier ->
                if (enabled) {
                    modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = {
                            haptics.perform(HapticPattern.Pop)
                            onClick()
                        }
                    )
                } else {
                    modifier
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription)
    }
}

@Composable
private fun ChatModeBottomControls(
    showSearch: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    showShareSelection: Boolean,
    selectedCount: Int,
    allSelected: Boolean,
    onCancelShareSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onConfirmShareSelection: () -> Unit,
    bottomAccessory: (@Composable () -> Unit)?,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = bottomPadding, start = 16.dp, end = 16.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
        ) {
            AnimatedContent(
                targetState = when {
                    showSearch -> "search"
                    showShareSelection -> "share"
                    else -> "none"
                },
                transitionSpec = {
                    (fadeIn(animationSpec = tween(120)) + scaleIn(
                        initialScale = 0.98f,
                        animationSpec = tween(120)
                    )) togetherWith (fadeOut(animationSpec = tween(90)) + scaleOut(
                        targetScale = 0.98f,
                        animationSpec = tween(90)
                    ))
                },
                label = "chat_mode_composer"
            ) { mode ->
                when (mode) {
                    "search" -> ChatSearchModeBar(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                    )
                    "share" -> ChatShareSelectionModeBar(
                        selectedCount = selectedCount,
                        allSelected = allSelected,
                        onCancel = onCancelShareSelection,
                        onToggleSelectAll = onToggleSelectAll,
                        onConfirm = onConfirmShareSelection,
                    )
                    else -> Spacer(Modifier.height(56.dp))
                }
            }

            bottomAccessory?.invoke()
        }
    }
}

@Composable
private fun ChatSearchModeBar(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val searchFieldShape = me.rerere.rikkahub.ui.theme.AppShapes.SearchField
    val containerColor = MaterialTheme.colorScheme.surfaceContainer
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppSize.ChromeBar)
            .lastChatBlurEffect(containerColor, searchFieldShape),
        shape = searchFieldShape,
        color = blurredContainerColor(containerColor),
        border = lastChatSoftEdgeBorder()
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search messages") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.clear_search),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = searchFieldShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun ChatShareSelectionModeBar(
    selectedCount: Int,
    allSelected: Boolean,
    onCancel: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onConfirm: () -> Unit,
) {
    val haptics = rememberPremiumHaptics()
    val shape = AppShapes.ButtonPill
    val containerColor = MaterialTheme.colorScheme.surfaceContainer
    Surface(
        shape = shape,
        color = blurredContainerColor(containerColor),
        border = lastChatSoftEdgeBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .height(AppSize.ChromeBar)
            .lastChatBlurEffect(containerColor, shape)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
        ) {
            Tooltip(tooltip = { Text(stringResource(R.string.chat_clear_selection)) }) {
                IconButton(
                    modifier = Modifier.size(AppSize.ChromePill),
                    onClick = {
                        haptics.perform(HapticPattern.Pop)
                        onCancel()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Text(
                text = selectedCount.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(Modifier.weight(1f))

            Tooltip(tooltip = { Text(stringResource(R.string.select_all)) }) {
                IconButton(
                    modifier = Modifier.size(AppSize.ChromePill),
                    onClick = {
                        haptics.perform(HapticPattern.Pop)
                        onToggleSelectAll()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SelectAll,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = if (allSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Tooltip(tooltip = { Text(stringResource(R.string.confirm)) }) {
                FilledIconButton(
                    modifier = Modifier.size(AppSize.ChromePill),
                    enabled = selectedCount > 0,
                    onClick = {
                        haptics.perform(HapticPattern.Success)
                        onConfirm()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatToolbarOverflowMenu(
    placement: ChatToolbarPlacement,
    menuScale: Float,
    previewMode: Boolean,
    hasConversationContent: Boolean,
    chatListState: LazyListState,
    onDismissRequest: () -> Unit,
    onSearchClick: () -> Unit,
    onShareClick: () -> Unit,
) {
    BackHandler(onBack = onDismissRequest)

    var dragDismissInProgress by remember { mutableStateOf(false) }
    val scrimInteractionSource = remember { MutableInteractionSource() }
    val menuShape = AppShapes.CardMedium
    val containerColor = MaterialTheme.colorScheme.surfaceContainer
    val border = lastChatSoftEdgeBorder()
    val menuTopPadding = chatToolbarPopupTopPadding(placement)
    val menuBottomPadding = chatToolbarPopupBottomPadding(placement)
    val scrimAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (dragDismissInProgress) 0f else 0.16f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.85f,
            stiffness = 420f
        ),
        label = "chat_toolbar_menu_scrim_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = scrimInteractionSource,
                indication = null,
                onClick = onDismissRequest
            )
            .pointerInput(chatListState) {
                detectDragGestures(
                    onDragStart = {
                        dragDismissInProgress = true
                    },
                    onDragEnd = {
                        dragDismissInProgress = false
                        onDismissRequest()
                    },
                    onDragCancel = {
                        dragDismissInProgress = false
                        onDismissRequest()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        chatListState.dispatchRawDelta(-dragAmount.y)
                    }
                )
            }
    ) {
        if (!dragDismissInProgress) {
            Surface(
                shape = menuShape,
                color = blurredContainerColor(containerColor),
                border = border,
                modifier = Modifier
                    .align(
                        if (placement == ChatToolbarPlacement.Top) {
                            Alignment.TopEnd
                        } else {
                            Alignment.BottomEnd
                        }
                    )
                    .then(
                        if (placement == ChatToolbarPlacement.Top) {
                            Modifier.statusBarsPadding()
                        } else {
                            Modifier.navigationBarsPadding()
                        }
                    )
                    .padding(top = menuTopPadding, bottom = menuBottomPadding, end = 16.dp)
                    .widthIn(min = 196.dp, max = 260.dp)
                    .graphicsLayer {
                        scaleX = 1f
                        scaleY = menuScale
                        transformOrigin = chatToolbarPopupTransformOrigin(placement)
                    }
                    .lastChatBlurEffect(containerColor, menuShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp)
                ) {
                    ChatToolbarOverflowMenuItem(
                        label = stringResource(R.string.search_ability_search),
                        icon = if (previewMode) Icons.Rounded.Close else Icons.Rounded.Search,
                        onClick = onSearchClick
                    )
                    ChatToolbarOverflowMenuItem(
                        label = stringResource(R.string.share),
                        icon = Icons.Rounded.Share,
                        enabled = hasConversationContent,
                        onClick = onShareClick
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatToolbarOverflowMenuItem(
    label: String,
    icon: ImageVector,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val haptics = rememberPremiumHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.98f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.6f,
            stiffness = 300f
        ),
        label = "chat_toolbar_menu_item_scale"
    )
    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.perform(HapticPattern.Pop)
                    onClick()
                }
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = contentColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private enum class TopBarActionMode {
    CompactNewChat,
    NewChat,
    TemporaryNewChat,
    InChat,
}

private data class TopBarActionState(
    val mode: TopBarActionMode,
    val assistantId: Uuid?,
    val showCloseAction: Boolean,
)

private val DefaultTopBarActionState = TopBarActionState(
    mode = TopBarActionMode.InChat,
    assistantId = null,
    showCloseAction = false,
)

@Composable
private fun ChatToolbarActionPill(
    actionState: TopBarActionState,
    currentAssistant: Assistant,
    topPillSize: Dp,
    buttonShape: RoundedCornerShape,
    containerColor: Color,
    border: BorderStroke,
    isGenerating: Boolean = false,
    onNewChat: () -> Unit,
    onOpenOverflowMenu: () -> Unit,
    onCloseAction: () -> Unit,
    onToggleTemporaryChat: () -> Unit,
    onOpenAssistantPicker: () -> Unit,
) {
    val fullPillWidth = topPillSize * 2f
    val targetWidth = if (actionState.mode == TopBarActionMode.CompactNewChat) {
        topPillSize
    } else {
        fullPillWidth
    }
    val pillWidth by androidx.compose.animation.core.animateDpAsState(
        targetValue = targetWidth,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.6f,
            stiffness = 300f
        ),
        label = "top_pill_width"
    )
    val compactAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (actionState.mode == TopBarActionMode.CompactNewChat) 1f else 0f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.6f,
            stiffness = 300f
        ),
        label = "top_pill_compact_alpha"
    )
    val newChatAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (actionState.mode == TopBarActionMode.NewChat) 1f else 0f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.6f,
            stiffness = 300f
        ),
        label = "top_pill_new_chat_alpha"
    )
    val temporaryAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (actionState.mode == TopBarActionMode.TemporaryNewChat) 1f else 0f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.6f,
            stiffness = 300f
        ),
        label = "top_pill_temporary_alpha"
    )
    val inChatAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (actionState.mode == TopBarActionMode.InChat) 1f else 0f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.6f,
            stiffness = 300f
        ),
        label = "top_pill_in_chat_alpha"
    )

    Surface(
        shape = buttonShape,
        color = blurredContainerColor(containerColor),
        border = border,
        modifier = Modifier
            .size(width = pillWidth, height = topPillSize)
            .clip(buttonShape)
            .lastChatBlurEffect(containerColor, buttonShape)
    ) {
        Box(Modifier.fillMaxSize()) {
            if (compactAlpha > 0f) {
                ChatToolbarCompactLayer(
                    alpha = compactAlpha,
                    enabled = actionState.mode == TopBarActionMode.CompactNewChat,
                    topPillSize = topPillSize,
                    onToggleTemporaryChat = onToggleTemporaryChat
                )
            }
            if (newChatAlpha > 0f) {
                ChatToolbarNewChatLayer(
                    alpha = newChatAlpha,
                    enabled = actionState.mode == TopBarActionMode.NewChat,
                    topPillSize = topPillSize,
                    fullPillWidth = fullPillWidth,
                    currentAssistant = currentAssistant,
                    temporary = false,
                    isGenerating = isGenerating,
                    onToggleTemporaryChat = onToggleTemporaryChat,
                    onOpenAssistantPicker = onOpenAssistantPicker
                )
            }
            if (temporaryAlpha > 0f) {
                ChatToolbarNewChatLayer(
                    alpha = temporaryAlpha,
                    enabled = actionState.mode == TopBarActionMode.TemporaryNewChat,
                    topPillSize = topPillSize,
                    fullPillWidth = fullPillWidth,
                    currentAssistant = currentAssistant,
                    temporary = true,
                    isGenerating = isGenerating,
                    onToggleTemporaryChat = onToggleTemporaryChat,
                    onOpenAssistantPicker = onOpenAssistantPicker
                )
            }
            if (inChatAlpha > 0f) {
                ChatToolbarInChatLayer(
                    alpha = inChatAlpha,
                    enabled = actionState.mode == TopBarActionMode.InChat,
                    topPillSize = topPillSize,
                    fullPillWidth = fullPillWidth,
                    showCloseAction = actionState.showCloseAction,
                    onNewChat = onNewChat,
                    onOpenOverflowMenu = onOpenOverflowMenu,
                    onCloseAction = onCloseAction
                )
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.ChatToolbarCompactLayer(
    alpha: Float,
    enabled: Boolean,
    topPillSize: Dp,
    onToggleTemporaryChat: () -> Unit,
) {
    Box(
        modifier = Modifier
            .align(Alignment.CenterStart)
            .size(topPillSize)
            .graphicsLayer {
                this.alpha = alpha
                val layerScale = 0.92f + alpha * 0.08f
                scaleX = layerScale
                scaleY = layerScale
            },
        contentAlignment = Alignment.Center
    ) {
        ChatToolbarIconButton(
            icon = Icons.Rounded.HistoryToggleOff,
            contentDescription = "Temporary Chat",
            size = topPillSize,
            enabled = enabled,
            onClick = onToggleTemporaryChat
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.ChatToolbarNewChatLayer(
    alpha: Float,
    enabled: Boolean,
    topPillSize: Dp,
    fullPillWidth: Dp,
    currentAssistant: Assistant,
    temporary: Boolean,
    isGenerating: Boolean = false,
    onToggleTemporaryChat: () -> Unit,
    onOpenAssistantPicker: () -> Unit,
) {
    Row(
        modifier = Modifier
            .align(Alignment.CenterStart)
            .size(width = fullPillWidth, height = topPillSize)
            .graphicsLayer {
                this.alpha = alpha
                val layerScale = 0.92f + alpha * 0.08f
                scaleX = layerScale
                scaleY = layerScale
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChatToolbarIconButton(
            icon = if (temporary) Icons.Rounded.History else Icons.Rounded.HistoryToggleOff,
            contentDescription = if (temporary) "Make Normal Chat" else "Temporary Chat",
            size = topPillSize,
            enabled = enabled,
            onClick = onToggleTemporaryChat
        )
        Box(
            modifier = Modifier.size(topPillSize),
            contentAlignment = Alignment.Center
        ) {
            me.rerere.rikkahub.ui.components.ui.UIAvatar(
                name = currentAssistant.name.ifBlank { "Character" },
                value = currentAssistant.avatar,
                modifier = Modifier.size(30.dp),
                loading = isGenerating,
                onClick = if (enabled) onOpenAssistantPicker else null
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.ChatToolbarInChatLayer(
    alpha: Float,
    enabled: Boolean,
    topPillSize: Dp,
    fullPillWidth: Dp,
    showCloseAction: Boolean,
    onNewChat: () -> Unit,
    onOpenOverflowMenu: () -> Unit,
    onCloseAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .align(Alignment.CenterStart)
            .size(width = fullPillWidth, height = topPillSize)
            .graphicsLayer {
                this.alpha = alpha
                val layerScale = 0.92f + alpha * 0.08f
                scaleX = layerScale
                scaleY = layerScale
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChatToolbarIconButton(
            icon = Icons.Rounded.Add,
            contentDescription = "New Message",
            size = topPillSize,
            enabled = enabled,
            onClick = onNewChat
        )
        ChatToolbarIconButton(
            icon = if (showCloseAction) Icons.Rounded.Close else Icons.Rounded.MoreVert,
            contentDescription = if (showCloseAction) {
                stringResource(R.string.banner_dismiss)
            } else {
                stringResource(R.string.more_options)
            },
            size = topPillSize,
            enabled = enabled,
            onClick = if (showCloseAction) onCloseAction else onOpenOverflowMenu
        )
    }
}


@Composable
fun UpdatePill(
    bigScreen: Boolean,
    height: Dp,
    onDismiss: () -> Unit,
    onClick: () -> Unit
) {
    val haptics = me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics()
    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    val pillShape = RoundedCornerShape(999.dp)

    Surface(
        onClick = {
            haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Pop)
            onClick()
        },
        shape = pillShape,
        color = blurredContainerColor(containerColor),
        contentColor = contentColor,
        border = lastChatSoftEdgeBorder(containerColor),
        modifier = Modifier
            .height(height)
            .lastChatBlurEffect(containerColor, pillShape)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (bigScreen) stringResource(R.string.update_available) else "New Update",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
            
            Spacer(Modifier.width(8.dp))
            
            IconButton(
                onClick = {
                    haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Pop)
                    onDismiss()
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Dismiss",
                    modifier = Modifier.size(16.dp),
                    tint = contentColor
                )
            }
        }
    }
}

@Composable
private fun ChatToolbar(
    placement: ChatToolbarPlacement,
    settings: Settings,
    currentAssistant: Assistant,
    conversationInitialized: Boolean,
    conversation: Conversation,
    drawerState: DrawerState,
    bigScreen: Boolean,
    previewMode: Boolean,
    isTemporaryChat: Boolean,
    currentChatModel: Model? = null,
    isGenerating: Boolean = false,
    showCloseAction: Boolean,
    showTopFade: Boolean = true,
    vm: ChatVM,
    contextUsage: ContextUsageBreakdown?,
    onContextMeterClick: () -> Unit,
    onNewChat: () -> Unit,
    onOpenOverflowMenu: () -> Unit,
    onCloseAction: () -> Unit,
    onUpdateSettings: (Settings) -> Unit,
    onSwitchAssistant: (Assistant) -> Unit,
    onToggleTemporaryChat: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val topContainerColor = MaterialTheme.colorScheme.surfaceContainer
    val topContainerBorder = lastChatSoftEdgeBorder()
    val buttonShape = AppShapes.ButtonPill
    val topPillSize = AppSize.ChromePill
    // State for assistant picker - must be at function level for proper recomposition
    var showAssistantPicker by remember { mutableStateOf(false) }
    val isEmpty = !conversation.messageNodes.any { it.role == me.rerere.ai.core.MessageRole.USER }
    val rawActionMode = run {
        val hasPresetMessages = currentAssistant.presetMessages.isNotEmpty() || currentAssistant.alternateGreetings.isNotEmpty()
        val effectiveDisplay = settings.getEffectiveDisplaySetting(currentAssistant)
        val headerShowsAvatar = effectiveDisplay.newChatShowAvatar && (
            effectiveDisplay.newChatHeaderStyle == me.rerere.rikkahub.data.datastore.NewChatHeaderStyle.BIG_ICON ||
                effectiveDisplay.newChatHeaderStyle == me.rerere.rikkahub.data.datastore.NewChatHeaderStyle.GREETING
            )
        val shouldUseCompactTemporaryToggle = !hasPresetMessages && headerShowsAvatar
        when {
            isEmpty && !isTemporaryChat && shouldUseCompactTemporaryToggle -> TopBarActionMode.CompactNewChat
            isEmpty && !isTemporaryChat -> TopBarActionMode.NewChat
            isEmpty && isTemporaryChat -> TopBarActionMode.TemporaryNewChat
            else -> TopBarActionMode.InChat
        }
    }
    val rawActionState = TopBarActionState(
        mode = rawActionMode,
        assistantId = currentAssistant.id.takeUnless { rawActionMode == TopBarActionMode.InChat },
        showCloseAction = showCloseAction && rawActionMode == TopBarActionMode.InChat,
    )
    var displayedActionState by remember {
        mutableStateOf(DefaultTopBarActionState)
    }

    LaunchedEffect(rawActionState, conversationInitialized) {
        if (conversationInitialized) {
            if (displayedActionState != rawActionState) {
                withFrameNanos { }
            }
            displayedActionState = rawActionState
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        if (placement == ChatToolbarPlacement.Top && showTopFade) {
            ChatTopFadeOverlay(
                fadeHeight = chatTopToolbarFadeHeight,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        Row(
            modifier = Modifier
                .then(
                    if (placement == ChatToolbarPlacement.Top) {
                        Modifier.statusBarsPadding()
                    } else {
                        Modifier
                    }
                )
                .fillMaxWidth()
                .padding(
                    vertical = if (placement == ChatToolbarPlacement.Top) 8.dp else 0.dp,
                    horizontal = if (placement == ChatToolbarPlacement.Top) 16.dp else 0.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!bigScreen) {
                LastChatMenuButton(
                    onClick = {
                        scope.launch { drawerState.open() }
                    },
                    contentDescription = "Messages",
                    shape = buttonShape,
                    containerColor = blurredContainerColor(topContainerColor),
                    border = topContainerBorder,
                    modifier = Modifier
                        .size(topPillSize)
                        .zIndex(2f)
                        .lastChatBlurEffect(topContainerColor, buttonShape),
                    size = topPillSize,
                )
            }

            val compressionStatus by vm.contextCompressionStatus.collectAsStateWithLifecycle()
            ContextMeterAnchor(
                usage = contextUsage,
                status = compressionStatus,
                onClick = onContextMeterClick,
                modifier = Modifier.padding(start = if (bigScreen) 0.dp else 8.dp),
            )

            Spacer(Modifier.weight(1f))
            
            val isForcedCheck by vm.isForcedCheck.collectAsStateWithLifecycle()
            val context = LocalContext.current
            var showUpdateDialog by remember { mutableStateOf(false) }
            var dismissedUpdateVersion by remember { mutableStateOf<String?>(null) }
            val currentVersion = remember { me.rerere.rikkahub.utils.Version(BuildConfig.VERSION_NAME) }
            val isNewChat = isEmpty
            val shouldObserveUpdates = (settings.displaySetting.checkForUpdates || isForcedCheck) &&
                isNewChat

            // Always collect update state so AnimatedVisibility can fade out gracefully
            // even when shouldObserveUpdates becomes false mid-session.
            val updateState by vm.updateState.collectAsStateWithLifecycle()
            @Suppress("UNCHECKED_CAST")
            val updateInfo = ((updateState as? me.rerere.rikkahub.utils.UiState.Success<*>)?.data as? me.rerere.rikkahub.utils.UpdateInfo)
            val latestVersion = remember(updateInfo) {
                updateInfo?.let { me.rerere.rikkahub.utils.Version(it.version) }
            }
            val isNewer = latestVersion != null && latestVersion > currentVersion
            val isIgnored = remember(updateInfo, isForcedCheck) {
                if (updateInfo != null)
                    vm.updateChecker.isUpdateIgnored(context, updateInfo.version, forceCheck = isForcedCheck)
                else true
            }
            val showUpdatePill = shouldObserveUpdates &&
                updateInfo != null &&
                (isNewer || isForcedCheck) &&
                !isIgnored &&
                dismissedUpdateVersion != updateInfo?.version

            androidx.compose.animation.AnimatedVisibility(
                visible = showUpdatePill,
                enter = fadeIn(animationSpec = tween(220)),
                exit = fadeOut(animationSpec = tween(200)),
            ) {
                UpdatePill(
                    bigScreen = bigScreen,
                    height = topPillSize,
                    onDismiss = { dismissedUpdateVersion = updateInfo?.version },
                    onClick = { showUpdateDialog = true }
                )
            }

            if (showUpdateDialog && updateInfo != null) {
                UpdateDialog(
                    info = updateInfo,
                    updateChecker = vm.updateChecker,
                    onDismiss = {
                        showUpdateDialog = false
                    },
                    onLater = {
                        showUpdateDialog = false
                        dismissedUpdateVersion = updateInfo.version
                    },
                    onIgnore = {
                        vm.updateChecker.ignoreUpdate(context, updateInfo.version)
                        vm.updateChecker.clearForcedCheck()
                        showUpdateDialog = false
                    }
                )
            }

            Spacer(Modifier.weight(1f))

            ChatToolbarActionPill(
                actionState = displayedActionState,
                currentAssistant = currentAssistant,
                topPillSize = topPillSize,
                buttonShape = buttonShape,
                containerColor = topContainerColor,
                border = topContainerBorder,
                isGenerating = isGenerating,
                onNewChat = onNewChat,
                onOpenOverflowMenu = onOpenOverflowMenu,
                onCloseAction = onCloseAction,
                onToggleTemporaryChat = onToggleTemporaryChat,
                onOpenAssistantPicker = { showAssistantPicker = true }
            )
        }
    }
    
    // Assistant picker sheet - outside TopAppBar for proper state handling
    if (showAssistantPicker) {
        me.rerere.rikkahub.ui.components.ai.AssistantPickerSheet(
            settings = settings,
            currentAssistant = currentAssistant,
            onAssistantSelected = { selectedAssistant ->
                onUpdateSettings(settings.copy(assistantId = selectedAssistant.id))
            },
            onNavigate = { selectedAssistant ->
                showAssistantPicker = false
                onSwitchAssistant(selectedAssistant)
            },
            onDismiss = { showAssistantPicker = false }
        )
    }
}

@Composable
private fun conversationMeterSignature(conversation: Conversation): Long {
    var hash = -3750763034362895579L
    hash = (hash xor conversation.id.hashCode().toLong()) * 1099511628211L
    hash = (hash xor conversation.messageNodes.size.toLong()) * 1099511628211L
    hash = (hash xor conversation.truncateIndex.toLong()) * 1099511628211L
    hash = (hash xor conversation.contextSummaryUpToIndex.toLong()) * 1099511628211L
    hash = (hash xor (conversation.contextSummary?.hashCode()?.toLong() ?: 0L)) * 1099511628211L
    hash = (hash xor conversation.enabledModeIds.hashCode().toLong()) * 1099511628211L
    hash = (hash xor (conversation.enabledLorebookIds?.hashCode()?.toLong() ?: 0L)) * 1099511628211L
    hash = (hash xor (conversation.enabledInstructionIds?.hashCode()?.toLong() ?: 0L)) * 1099511628211L
    for (node in conversation.messageNodes) {
        hash = (hash xor node.id.hashCode().toLong()) * 1099511628211L
        hash = (hash xor node.selectIndex.toLong()) * 1099511628211L
        val msg = node.messages.getOrNull(node.selectIndex) ?: node.messages.firstOrNull()
        if (msg != null) {
            hash = (hash xor msg.id.hashCode().toLong()) * 1099511628211L
            hash = (hash xor (if (msg.deleted) 1L else 0L)) * 1099511628211L
            hash = (hash xor msg.parts.size.toLong()) * 1099511628211L
            for (part in msg.parts) {
                hash = when (part) {
                    is UIMessagePart.Text ->
                        (hash xor 1L xor part.text.length.toLong() xor (part.text.hashCode().toLong() shl 20)) * 1099511628211L
                    is UIMessagePart.ToolCall ->
                        (hash xor 2L xor part.toolCallId.hashCode().toLong() xor part.arguments.length.toLong()) * 1099511628211L
                    is UIMessagePart.ToolResult ->
                        (hash xor 3L xor part.toolCallId.hashCode().toLong() xor part.toolName.hashCode().toLong()) * 1099511628211L
                    is UIMessagePart.Reasoning ->
                        (hash xor 4L xor part.reasoning.length.toLong()) * 1099511628211L
                    else ->
                        (hash xor part::class.hashCode().toLong()) * 1099511628211L
                }
            }
        }
    }
    return hash
}

private data class CachedBaseContextMeter(
    val baseKey: Long,
    val breakdown: ContextUsageBreakdown,
    val messages: List<UIMessage>,
    val promptBundle: PromptInjectionBundle,
    val customInstructionsTokens: Int,
    val memorySummaryText: String,
    val memorySummaryTokens: Int,
    val featurePromptsTokens: Int,
    val fixedMemoryText: String,
    val fixedMemoryTokens: Int,
    val displayedMemoryTokens: Int,
    val displayedMemoryCount: Int,
    val fixedMemorySelectionPresent: Boolean,
    val skillText: String,
    val lorebookText: String,
    val skillTokens: Int,
    val lorebookTokens: Int,
    val toolDefinitionText: String,
    val embeddedToolText: String,
    val toolDefinitionTokens: Int,
    val knownContextAttachments: List<UIMessagePart>,
    val knownContextMediaTokens: Int,
    val effectiveSmartInputBudget: Int?,
    val sourceKey: Int,
    val enabledSkills: List<me.rerere.rikkahub.data.model.Skill>,
    val deterministicLoreEntriesWithBook: List<Pair<me.rerere.rikkahub.data.model.Lorebook, me.rerere.rikkahub.data.model.LorebookEntry>>,
    val toolMapEntries: List<ContextMapEntry>,
)

@Composable
private fun rememberContextMeterUsage(
    enabled: Boolean,
    model: Model?,
    conversation: Conversation,
    conversationSignature: Long,
    assistant: Assistant,
    settings: Settings,
    memoryCandidates: List<AssistantMemory>,
    persistenceMode: ChatPersistenceMode,
    inputState: ChatInputState,
    requestUsage: ContextUsageBreakdown?,
    isGenerating: Boolean = false,
    memorySummary: MemorySummaryEntity? = null,
    boundWorkspace: WorkspaceEntity? = null,
    pythonExtensionsRevision: Int = 0,
    studioHubItems: List<StudioHubItem> = emptyList(),
    studioHubRevision: Int = 0,
    browserSecretsStore: me.rerere.rikkahub.data.browser.BrowserSecretsStore? = null,
    browserSecretsRevision: Int = 0,
): ContextUsageBreakdown? {
    if (!enabled) return null
    val activeModel = model?.takeIf { (it.contextCapacityTokens ?: 0) > 0 } ?: return null
    val context = LocalContext.current
    val skillsRoot = remember(context) { File(context.filesDir, "skills") }

    // Cache eligible memory candidate token totals by (memoryRevision, modelKey) so unchanged memories are never re-tokenized.
    val memoryTokenCache = remember { java.util.concurrent.ConcurrentHashMap<Pair<Int, String>, Int>() }
    val baseMeterCache = remember(conversation.id) {
        object {
            @Volatile
            var cached: CachedBaseContextMeter? = null
        }
    }

    // Observe draft text & attachments inside a coroutine with 300ms debounce so keystrokes never recompose ChatPageContent.
    var debouncedPendingParts by remember(conversation.id, inputState) {
        mutableStateOf<List<UIMessagePart>>(emptyList())
    }
    LaunchedEffect(enabled, activeModel.id, conversation.id, inputState) {
        snapshotFlow { inputState.textContent.text.toString() to inputState.pendingAttachments }
            .collectLatest { (text, attachments) ->
                val parts = if (text.isBlank() && attachments.isEmpty()) {
                    emptyList()
                } else {
                    listOf(UIMessagePart.Text(text)) + attachments.map { it.part }
                }
                if (parts.isNotEmpty()) {
                    delay(300L)
                }
                debouncedPendingParts = parts
            }
    }

    val memoryContextEnabled = assistant.enableMemory && persistenceMode == ChatPersistenceMode.NORMAL
    val memoryCandidatesSig = remember(memoryCandidates.size, memoryCandidates.firstOrNull()?.id, memoryCandidates.lastOrNull()?.id, memoryContextEnabled, assistant.useRagMemoryRetrieval, assistant.ragIncludeCore, assistant.ragIncludeEpisodes) {
        var h = memoryCandidates.size.toLong()
        for (m in memoryCandidates) {
            h = (h xor m.id.toLong() xor m.timestamp xor (m.content.length.toLong() shl 16) xor (m.type.toLong() shl 48)) * 1099511628211L
        }
        h
    }
    val memorySummarySig = remember(memoryContextEnabled, assistant.enableMemorySummary, memorySummary?.updatedAt, memorySummary?.rawMarkdown?.length, assistant.memorySummaryTokenBudget) {
        if (memoryContextEnabled && assistant.enableMemorySummary && memorySummary != null) {
            listOf(memorySummary.updatedAt, memorySummary.rawMarkdown.length, assistant.memorySummaryTokenBudget).hashCode()
        } else {
            0
        }
    }
    val pendingPartsSig = remember(debouncedPendingParts) {
        var h = debouncedPendingParts.size.toLong()
        for (part in debouncedPendingParts) {
            h = when (part) {
                is UIMessagePart.Text -> (h xor part.text.length.toLong() xor (part.text.hashCode().toLong() shl 16)) * 1099511628211L
                else -> (h xor part.hashCode().toLong()) * 1099511628211L
            }
        }
        h
    }
    val workspaceReady = boundWorkspace?.shellStatus == WorkspaceShellStatus.READY.name
    val baseComputeKey = remember(
        conversationSignature,
        activeModel.id,
        activeModel.contextCapacityTokens,
        assistant,
        settings,
        memoryContextEnabled,
        memoryCandidatesSig,
        memorySummarySig,
        workspaceReady,
        pythonExtensionsRevision,
        studioHubRevision,
        browserSecretsRevision,
    ) {
        var h = conversationSignature
        h = (h xor activeModel.id.hashCode().toLong()) * 1099511628211L
        h = (h xor (activeModel.contextCapacityTokens ?: 0).toLong()) * 1099511628211L
        h = (h xor assistant.hashCode().toLong()) * 1099511628211L
        h = (h xor settings.hashCode().toLong()) * 1099511628211L
        h = (h xor memoryCandidatesSig) * 1099511628211L
        h = (h xor memorySummarySig.toLong()) * 1099511628211L
        h = (h xor (if (workspaceReady) 1L else 0L)) * 1099511628211L
        h = (h xor pythonExtensionsRevision.toLong()) * 1099511628211L
        h = (h xor studioHubRevision.toLong()) * 1099511628211L
        h = (h xor browserSecretsRevision.toLong()) * 1099511628211L
        h
    }

    val computedUsage by produceState<ContextUsageBreakdown?>(
        initialValue = requestUsage,
        key1 = baseComputeKey,
        key2 = pendingPartsSig,
        key3 = Triple(isGenerating, requestUsage?.sourceKey, requestUsage?.usedTokens),
    ) {
        val pendingParts = debouncedPendingParts
        val hasPendingInput = pendingParts.any { part ->
            part !is UIMessagePart.Text || part.text.isNotBlank()
        }
        if (isGenerating && !hasPendingInput) {
            if (requestUsage != null) {
                value = requestUsage
            }
            return@produceState
        }

        val computed = withContext(Dispatchers.Default) {
            val smartActive = (activeModel.contextCapacityTokens ?: 0) > 0
            val cachedBase = baseMeterCache.cached?.takeIf { it.baseKey == baseComputeKey }

            val base = if (cachedBase != null) {
                cachedBase
            } else {
                val rawMessages = conversation.currentMessages
                val messages = me.rerere.rikkahub.data.browser.ScreenshotBudget.apply(
                    effectiveHistoryForContext(
                        messages = rawMessages,
                        smartManagement = smartActive,
                        summaryUpToIndex = conversation.contextSummaryUpToIndex.takeIf {
                            !conversation.contextSummary.isNullOrBlank()
                        } ?: -1,
                        truncateIndex = conversation.truncateIndex,
                        manualHistoryLimit = assistant.maxHistoryMessages,
                    ),
                    maxScreenshots = settings.browserSettings.maxScreenshotsInContext,
                )
                val eligibleMemoryCandidates = if (!memoryContextEnabled) {
                    emptyList()
                } else if (!assistant.useRagMemoryRetrieval) {
                    memoryCandidates.filter { memory -> memory.type == 0 }.take(50)
                } else {
                    memoryCandidates.filter { memory ->
                        (memory.type == 0 && assistant.ragIncludeCore) ||
                            (memory.type == 1 && assistant.ragIncludeEpisodes)
                    }.take(1_000)
                }
                val memoryRevision = eligibleMemoryCandidates.fold(17) { acc, memory ->
                    var r = acc * 31 + memory.id
                    r = r * 31 + memory.content.length
                    r = r * 31 + memory.type
                    r = r * 31 + memory.timestamp.hashCode()
                    r
                }
                val memorySummaryRevision = if (memoryContextEnabled && assistant.enableMemorySummary && memorySummary != null) {
                    listOf(memorySummary.rawMarkdown.length, memorySummary.updatedAt).hashCode()
                } else {
                    0
                }
                val sourceKey = contextUsageSourceKey(
                    conversation = conversation,
                    assistant = assistant,
                    model = activeModel,
                    settings = settings,
                    memoryRevision = memoryRevision,
                    memorySummaryRevision = memorySummaryRevision,
                    pythonExtensionsRevision = pythonExtensionsRevision,
                    studioHubRevision = studioHubRevision,
                    browserSecretsRevision = browserSecretsRevision,
                )
                val matchingRequestUsage = requestUsage?.takeIf { usage -> usage.sourceKey == sourceKey }
                if (!hasPendingInput && matchingRequestUsage != null) {
                    return@withContext matchingRequestUsage
                }

                val observedMemoryTokenTotals = rawMessages.asReversed().mapNotNull { message ->
                    message.usedMemories.orEmpty()
                        .sumOf { memory ->
                            memory.contextTokenCount
                                ?: ContextTokenEstimator.textTokens(memory.memoryContent, activeModel)
                        }
                        .takeIf { it > 0 }
                }.take(6)
                val availableSkills = settings.skills.filter { skill ->
                    skill.instructions.isNotBlank()
                }
                val allSkillIds = availableSkills.map { skill -> skill.id }.toSet()
                val assistantAvailableSkillIds = availableSkills
                    .filter { skill -> skill.isAvailableForAssistant(assistant.id) }
                    .map { skill -> skill.id }
                    .toSet()
                val assistantDefaultSkillIds = assistant.enabledSkillIds.intersect(assistantAvailableSkillIds)
                val activeSkillIds = resolveActiveSkillIds(
                    assistantDefaultSkillIds = assistantDefaultSkillIds,
                    conversationSkillIds = conversation.enabledModeIds,
                    turnScopedSkillIds = emptySet(),
                    allSkillIds = allSkillIds,
                    alwaysEnabledSkillIds = availableSkills
                        .filter { skill -> skill.alwaysEnabled && skill.id in assistantAvailableSkillIds }
                        .map { skill -> skill.id }
                        .toSet(),
                )
                val enabledSkills = availableSkills.filter { skill -> skill.id in activeSkillIds }
                val activeLorebookIds = conversation.enabledLorebookIds ?: assistant.enabledLorebookIds
                val activeLorebooks = settings.lorebooks.filter { lorebook ->
                    lorebook.enabled && lorebook.id in activeLorebookIds
                }
                val activeLoreEntries = activeLorebooks.flatMap { lorebook ->
                    lorebook.entries.filter { it.enabled }
                }
                val recentText = rawMessages.takeLast(10).joinToString(" ") { message -> message.toText() }
                val deterministicLoreEntriesWithBook = activeLorebooks.flatMap { lorebook ->
                    lorebook.entries
                        .filter { entry ->
                            entry.enabled && when (entry.activationType) {
                                LorebookActivationType.ALWAYS -> true
                                LorebookActivationType.RAG -> false
                                LorebookActivationType.KEYWORDS -> entry.keywords.any { keyword ->
                                    if (entry.useRegex) {
                                        runCatching {
                                            val options = if (entry.caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
                                            Regex(keyword, options).containsMatchIn(recentText)
                                        }.getOrDefault(false)
                                    } else if (entry.caseSensitive) {
                                        recentText.contains(keyword)
                                    } else {
                                        recentText.contains(keyword, ignoreCase = true)
                                    }
                                }
                            }
                        }
                        .map { entry -> lorebook to entry }
                }
                val deterministicLoreEntries = deterministicLoreEntriesWithBook.map { it.second }
                fun loreEntryTokenCost(entry: me.rerere.rikkahub.data.model.LorebookEntry): Int =
                    ContextTokenEstimator.textTokens(entry.prompt, activeModel) +
                        entry.attachments.sumOf { attachment ->
                            when (attachment.type) {
                                ModeAttachmentType.IMAGE -> 1_024
                                ModeAttachmentType.VIDEO -> 4_096
                                ModeAttachmentType.AUDIO -> 2_000
                                ModeAttachmentType.DOCUMENT -> 512
                            }
                        }
                val loreEntryTokensById = activeLoreEntries.associate { entry ->
                    entry.id.toString() to loreEntryTokenCost(entry)
                }
                val observedConditionalTokenTotals = rawMessages.asReversed().mapNotNull { message ->
                    message.usedLorebookEntries.orEmpty()
                        .filter { it.activationReason?.startsWith("RAG Match") == true }
                        .sumOf { used ->
                            used.contextTokenCount ?: loreEntryTokensById[used.entryId] ?: 0
                        }
                        .takeIf { it > 0 }
                }.take(6)
                val conditionalContextCandidateTokens = activeLoreEntries
                    .filter { it.activationType == LorebookActivationType.RAG }
                    .sumOf { entry -> loreEntryTokensById[entry.id.toString()] ?: 0 }

                // Cached by (memoryRevision, modelKey) so unchanged memories are never re-tokenized.
                val modelKey = activeModel.canonicalModelId ?: activeModel.modelId
                val eligibleMemoryCandidateTokens = memoryTokenCache.getOrPut(memoryRevision to modelKey) {
                    eligibleMemoryCandidates.sumOf { memory ->
                        ContextTokenEstimator.textTokens(memory.content, activeModel).toLong()
                    }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                }
                val probableTemporaryTokens = probableTemporaryTokenReserve(
                    model = activeModel,
                    requestedOutputTokens = assistant.maxTokens,
                    memoryEnabled = memoryContextEnabled,
                    memoryRecallIsConditional = assistant.useRagMemoryRetrieval,
                    memoryCandidateLimit = if (assistant.ragLimit > 50) 1_000 else assistant.ragLimit,
                    memoryCandidateTokens = eligibleMemoryCandidateTokens,
                    memoryBudgetFraction = when (assistant.contextPriority) {
                        me.rerere.rikkahub.data.model.ContextPriority.CHAT_HISTORY -> 0.20
                        me.rerere.rikkahub.data.model.ContextPriority.BALANCED -> 0.40
                        me.rerere.rikkahub.data.model.ContextPriority.MEMORIES -> 0.65
                    },
                    observedMemoryTokenTotals = observedMemoryTokenTotals,
                    conditionalContextCandidateTokens = conditionalContextCandidateTokens,
                    observedConditionalTokenTotals = observedConditionalTokenTotals,
                )
                val skillText = formatSkillsAccountingText(skillsRoot, enabledSkills)
                val lorebookText = deterministicLoreEntries.joinToString("\n") { entry -> entry.prompt }
                val skillTokens = ContextTokenEstimator.textTokens(skillText, activeModel)
                val lorebookTokens = ContextTokenEstimator.textTokens(lorebookText, activeModel)
                fun me.rerere.rikkahub.data.model.ModeAttachment.toContextPart(): UIMessagePart = when (type) {
                    ModeAttachmentType.IMAGE -> UIMessagePart.Image(url)
                    ModeAttachmentType.VIDEO -> UIMessagePart.Video(url)
                    ModeAttachmentType.AUDIO -> UIMessagePart.Audio(url)
                    ModeAttachmentType.DOCUMENT -> UIMessagePart.Document(url, fileName, mime)
                }
                val knownContextAttachments = buildList {
                    enabledSkills.flatMapTo(this) { skill -> skill.attachments.map { it.toContextPart() } }
                    deterministicLoreEntries.flatMapTo(this) { entry -> entry.attachments.map { it.toContextPart() } }
                }
                val knownContextMediaTokens = knownContextAttachments.sumOf { part ->
                    ContextTokenEstimator.partTokens(part, activeModel)
                }
                val toolAccounting = computePreRequestToolAccounting(
                    model = activeModel,
                    assistant = assistant,
                    settings = settings,
                    includeMemoryTools = memoryContextEnabled,
                    availableSkills = availableSkills,
                    assistantDefaultSkillIds = assistantDefaultSkillIds,
                    conversationSkillIds = conversation.enabledModeIds,
                    workspaceReady = workspaceReady,
                    includePythonTools = true,
                    browserSecretsStore = browserSecretsStore,
                )
                val toolDefinitionText = toolAccounting.toolDefinitionText
                val embeddedToolText = if (matchingRequestUsage != null) "" else toolAccounting.embeddedToolText
                val toolDefinitionTokens = matchingRequestUsage?.toolDefinitionTokens ?: toolAccounting.toolDefinitionTokens
                val promptBundle = buildPromptInjectionBundle(
                    assistant = assistant,
                    settings = settings,
                    model = activeModel,
                    rawMessages = rawMessages,
                    retainedMessages = messages,
                    hasVisualTool = toolAccounting.toolNames.any { it in VISUAL_TOOL_NAMES },
                    conversationEnabledInstructionIds = conversation.enabledInstructionIds,
                    allowGlobalPromptInjections = true,
                    studioItems = studioHubItems,
                )
                val memorySummaryText = if (memoryContextEnabled && assistant.enableMemorySummary) {
                    memorySummary?.let { MemoryContextPlanner.buildHierarchicalSummarySystemBlock(it, null, assistant.memorySummaryTokenBudget) }.orEmpty()
                } else {
                    ""
                }
                val customInstructionsTokens = ContextTokenEstimator.textTokens(promptBundle.customInstructionsText, activeModel)
                val memorySummaryTokens = ContextTokenEstimator.textTokens(memorySummaryText, activeModel)
                val featurePromptsTokens = ContextTokenEstimator.textTokens(promptBundle.featurePromptsText, activeModel)
                val baseSmartInputBudget = if (smartActive) {
                    smartInputBudget(activeModel, assistant.maxTokens)
                } else {
                    null
                }
                val deterministicContextTokens = ContextTokenEstimator.textTokens(promptBundle.systemPromptText, activeModel) +
                    customInstructionsTokens +
                    memorySummaryTokens +
                    ContextTokenEstimator.textTokens(conversation.contextSummary.orEmpty(), activeModel) +
                    skillTokens + lorebookTokens + featurePromptsTokens +
                    toolDefinitionTokens + ContextTokenEstimator.textTokens(embeddedToolText, activeModel) +
                    knownContextMediaTokens
                val fixedMemorySelection = if (
                    !smartActive || assistant.useRagMemoryRetrieval ||
                    eligibleMemoryCandidates.isEmpty() || baseSmartInputBudget == null
                ) {
                    null
                } else {
                    selectSmartMemoryContext(
                        candidates = eligibleMemoryCandidates,
                        model = activeModel,
                        inputBudgetTokens = baseSmartInputBudget,
                        requiredContextTokens = deterministicContextTokens,
                        historyMessages = messages,
                        contextPriority = assistant.contextPriority,
                        episodeGroup = { "Older" },
                        coreMemoryInjectionMode = assistant.coreMemoryInjectionMode,
                    )
                }
                val fixedMemoryText = fixedMemorySelection?.promptText.orEmpty()
                val fixedMemoryTokens = fixedMemorySelection?.promptTokens ?: 0
                val ragEstimatedMemories = if (assistant.useRagMemoryRetrieval && fixedMemorySelection == null) {
                    val limit = if (assistant.ragLimit > 50) 1_000 else assistant.ragLimit.coerceAtLeast(0)
                    eligibleMemoryCandidates.take(limit)
                } else {
                    emptyList()
                }
                val ragEstimatedMemoryTokens = if (!assistant.useRagMemoryRetrieval || fixedMemorySelection != null) {
                    0
                } else if (observedMemoryTokenTotals.isNotEmpty()) {
                    observedMemoryTokenTotals.average().toInt().coerceAtLeast(0)
                } else if (ragEstimatedMemories.size == eligibleMemoryCandidates.size) {
                    eligibleMemoryCandidateTokens
                } else {
                    ragEstimatedMemories.sumOf { memory ->
                        ContextTokenEstimator.textTokens(memory.content, activeModel).toLong()
                    }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                }
                val displayedMemoryTokens = if (assistant.useRagMemoryRetrieval && fixedMemorySelection == null) {
                    ragEstimatedMemoryTokens
                } else {
                    fixedMemoryTokens
                }
                val displayedMemoryCount = if (assistant.useRagMemoryRetrieval && fixedMemorySelection == null) {
                    val lastRecalledCount = rawMessages.asReversed()
                        .firstOrNull { !it.usedMemories.isNullOrEmpty() }
                        ?.usedMemories
                        ?.size
                    lastRecalledCount ?: ragEstimatedMemories.size
                } else {
                    fixedMemorySelection?.memories?.size ?: 0
                }
                val effectiveSmartInputBudget = baseSmartInputBudget?.let { budget ->
                    (budget - probableTemporaryTokens).coerceAtLeast(1)
                }
                val toolMapEntries = buildList {
                    if (toolAccounting.localAndSearchTokens > 0) {
                        add(
                            ContextMapEntry(
                                category = ContextMapCategory.TOOL_DEFINITIONS,
                                id = "tools:local",
                                label = "Local Tools & Search",
                                subtitle = "${toolAccounting.localAndSearchCount} active ${if (toolAccounting.localAndSearchCount == 1) "tool" else "tools"}",
                                tokens = toolAccounting.localAndSearchTokens,
                                itemCount = toolAccounting.localAndSearchCount,
                            )
                        )
                    }
                    if (toolAccounting.mcpTokens > 0) {
                        add(
                            ContextMapEntry(
                                category = ContextMapCategory.TOOL_DEFINITIONS,
                                id = "tools:mcp",
                                label = "MCP & Extensions",
                                subtitle = "${toolAccounting.mcpCount} active MCP ${if (toolAccounting.mcpCount == 1) "tool" else "tools"}",
                                tokens = toolAccounting.mcpTokens,
                                itemCount = toolAccounting.mcpCount,
                            )
                        )
                    }
                    if (toolAccounting.workspaceTokens > 0) {
                        add(
                            ContextMapEntry(
                                category = ContextMapCategory.TOOL_DEFINITIONS,
                                id = "tools:workspace",
                                label = "Workspace Tools",
                                subtitle = "${toolAccounting.workspaceCount} active workspace ${if (toolAccounting.workspaceCount == 1) "tool" else "tools"}",
                                tokens = toolAccounting.workspaceTokens,
                                itemCount = toolAccounting.workspaceCount,
                            )
                        )
                    }
                }
                val messagesToCount = if (smartActive) {
                    val namedTokens = ContextTokenEstimator.textTokens(promptBundle.systemPromptText, activeModel) +
                        customInstructionsTokens +
                        memorySummaryTokens +
                        ContextTokenEstimator.textTokens(conversation.contextSummary.orEmpty(), activeModel) +
                        fixedMemoryTokens + skillTokens + lorebookTokens + featurePromptsTokens +
                        toolDefinitionTokens + ContextTokenEstimator.textTokens(embeddedToolText, activeModel) +
                        knownContextMediaTokens
                    val messageBudget = ((effectiveSmartInputBudget ?: Int.MAX_VALUE) - namedTokens)
                        .coerceAtLeast(1)
                    smartFitContext(
                        messages = messages,
                        model = activeModel,
                        messageBudgetTokens = messageBudget,
                    )
                } else {
                    messages
                }
                val raw = ContextTokenEstimator.breakdown(
                    messages = messagesToCount,
                    model = activeModel,
                    systemPromptText = promptBundle.systemPromptText,
                    customInstructionsText = promptBundle.customInstructionsText,
                    customInstructionsTokensOverride = customInstructionsTokens,
                    memorySummaryText = memorySummaryText,
                    memorySummaryTokensOverride = memorySummaryTokens,
                    summaryText = conversation.contextSummary.orEmpty(),
                    memoryText = fixedMemoryText,
                    memoryTokensOverride = displayedMemoryTokens,
                    skillText = skillText,
                    lorebookText = lorebookText,
                    skillTokensOverride = skillTokens,
                    lorebookTokensOverride = lorebookTokens,
                    featurePromptsText = promptBundle.featurePromptsText,
                    featurePromptsTokensOverride = featurePromptsTokens,
                    toolDefinitionText = toolDefinitionText,
                    toolDefinitionTokensOverride = toolDefinitionTokens,
                    embeddedToolText = embeddedToolText,
                    pendingParts = knownContextAttachments,
                    usableInputTokens = effectiveSmartInputBudget,
                    sourceKey = sourceKey,
                )
                val baseBreakdown = raw.copy(
                    mapEntries = buildContextMapEntries(
                        model = activeModel,
                        assistant = assistant,
                        bundle = promptBundle,
                        memorySummaryTokens = raw.memorySummaryTokens,
                        memoryTokens = raw.memoryTokens,
                        memoryCount = displayedMemoryCount,
                        summaryTokens = raw.summaryTokens,
                        enabledSkills = enabledSkills,
                        skillsRoot = skillsRoot,
                        activatedLorebookEntries = deterministicLoreEntriesWithBook,
                        toolEntries = toolMapEntries,
                        toolCallTokens = raw.toolCallTokens,
                        conversationTokens = raw.conversationTokens,
                        conversationMessageCount = messagesToCount.size,
                        mediaTokens = raw.mediaTokens,
                        imageCount = raw.imageCount,
                        isMemoryEstimated = assistant.useRagMemoryRetrieval && fixedMemorySelection == null,
                    )
                )
                CachedBaseContextMeter(
                    baseKey = baseComputeKey,
                    breakdown = baseBreakdown,
                    messages = messages,
                    promptBundle = promptBundle,
                    customInstructionsTokens = customInstructionsTokens,
                    memorySummaryText = memorySummaryText,
                    memorySummaryTokens = memorySummaryTokens,
                    featurePromptsTokens = featurePromptsTokens,
                    fixedMemoryText = fixedMemoryText,
                    fixedMemoryTokens = fixedMemoryTokens,
                    displayedMemoryTokens = displayedMemoryTokens,
                    displayedMemoryCount = displayedMemoryCount,
                    fixedMemorySelectionPresent = fixedMemorySelection != null,
                    skillText = skillText,
                    lorebookText = lorebookText,
                    skillTokens = skillTokens,
                    lorebookTokens = lorebookTokens,
                    toolDefinitionText = toolDefinitionText,
                    embeddedToolText = embeddedToolText,
                    toolDefinitionTokens = toolDefinitionTokens,
                    knownContextAttachments = knownContextAttachments,
                    knownContextMediaTokens = knownContextMediaTokens,
                    effectiveSmartInputBudget = effectiveSmartInputBudget,
                    sourceKey = sourceKey,
                    enabledSkills = enabledSkills,
                    deterministicLoreEntriesWithBook = deterministicLoreEntriesWithBook,
                    toolMapEntries = toolMapEntries,
                ).also { baseMeterCache.cached = it }
            }

            if (!hasPendingInput) {
                base.breakdown
            } else {
                var pendingTextTokens = 0
                var pendingMediaTokens = 0
                var pendingImages = 0
                pendingParts.forEach { part ->
                    when (part) {
                        is UIMessagePart.Image -> {
                            pendingMediaTokens += ContextTokenEstimator.partTokens(part, activeModel)
                            pendingImages++
                        }
                        is UIMessagePart.Video, is UIMessagePart.Audio, is UIMessagePart.Document -> {
                            pendingMediaTokens += ContextTokenEstimator.partTokens(part, activeModel)
                        }
                        else -> {
                            pendingTextTokens += ContextTokenEstimator.partTokens(part, activeModel)
                        }
                    }
                }
                val framingDelta = if (base.messages.isEmpty()) 7 else 4
                val estimatedTotalTokens = base.breakdown.usedTokens + pendingTextTokens + pendingMediaTokens + framingDelta
                val budgetLimit = base.effectiveSmartInputBudget ?: Int.MAX_VALUE

                if (smartActive && estimatedTotalTokens > budgetLimit) {
                    val pendingMessage = UIMessage(role = MessageRole.USER, parts = pendingParts)
                    val namedTokens = ContextTokenEstimator.textTokens(base.promptBundle.systemPromptText, activeModel) +
                        base.customInstructionsTokens +
                        base.memorySummaryTokens +
                        ContextTokenEstimator.textTokens(conversation.contextSummary.orEmpty(), activeModel) +
                        base.fixedMemoryTokens + base.skillTokens + base.lorebookTokens + base.featurePromptsTokens +
                        base.toolDefinitionTokens + ContextTokenEstimator.textTokens(base.embeddedToolText, activeModel) +
                        base.knownContextMediaTokens
                    val messageBudget = (budgetLimit - namedTokens).coerceAtLeast(1)
                    val messagesToCount = smartFitContext(
                        messages = base.messages + listOf(pendingMessage),
                        model = activeModel,
                        messageBudgetTokens = messageBudget,
                    )
                    val raw = ContextTokenEstimator.breakdown(
                        messages = messagesToCount,
                        model = activeModel,
                        systemPromptText = base.promptBundle.systemPromptText,
                        customInstructionsText = base.promptBundle.customInstructionsText,
                        customInstructionsTokensOverride = base.customInstructionsTokens,
                        memorySummaryText = base.memorySummaryText,
                        memorySummaryTokensOverride = base.memorySummaryTokens,
                        summaryText = conversation.contextSummary.orEmpty(),
                        memoryText = base.fixedMemoryText,
                        memoryTokensOverride = base.displayedMemoryTokens,
                        skillText = base.skillText,
                        lorebookText = base.lorebookText,
                        skillTokensOverride = base.skillTokens,
                        lorebookTokensOverride = base.lorebookTokens,
                        featurePromptsText = base.promptBundle.featurePromptsText,
                        featurePromptsTokensOverride = base.featurePromptsTokens,
                        toolDefinitionText = base.toolDefinitionText,
                        toolDefinitionTokensOverride = base.toolDefinitionTokens,
                        embeddedToolText = base.embeddedToolText,
                        pendingParts = base.knownContextAttachments,
                        usableInputTokens = base.effectiveSmartInputBudget,
                        sourceKey = base.sourceKey,
                    )
                    raw.copy(
                        mapEntries = buildContextMapEntries(
                            model = activeModel,
                            assistant = assistant,
                            bundle = base.promptBundle,
                            memorySummaryTokens = raw.memorySummaryTokens,
                            memoryTokens = raw.memoryTokens,
                            memoryCount = base.displayedMemoryCount,
                            summaryTokens = raw.summaryTokens,
                            enabledSkills = base.enabledSkills,
                            skillsRoot = skillsRoot,
                            activatedLorebookEntries = base.deterministicLoreEntriesWithBook,
                            toolEntries = base.toolMapEntries,
                            toolCallTokens = raw.toolCallTokens,
                            conversationTokens = raw.conversationTokens,
                            conversationMessageCount = messagesToCount.size,
                            mediaTokens = raw.mediaTokens,
                            imageCount = raw.imageCount,
                            isMemoryEstimated = assistant.useRagMemoryRetrieval && !base.fixedMemorySelectionPresent,
                        )
                    )
                } else {
                    val nextConversationTokens = base.breakdown.conversationTokens + pendingTextTokens + framingDelta
                    val nextMediaTokens = base.breakdown.mediaTokens + pendingMediaTokens
                    val nextImageCount = base.breakdown.imageCount + pendingImages
                    base.breakdown.copy(
                        conversationTokens = nextConversationTokens,
                        mediaTokens = nextMediaTokens,
                        imageCount = nextImageCount,
                        usedTokens = estimatedTotalTokens,
                        mapEntries = base.breakdown.mapEntries.map { entry ->
                            when (entry.category) {
                                ContextMapCategory.CONVERSATION -> entry.copy(tokens = nextConversationTokens)
                                ContextMapCategory.MEDIA -> entry.copy(tokens = nextMediaTokens, itemCount = nextImageCount)
                                else -> entry
                            }
                        },
                    )
                }
            }
        }
        value = computed
    }
    return computedUsage
}

/** The original token-usage panel, including its context-limit editor. */
@Composable
internal fun ContextUsageMenu(
    visible: Boolean,
    usage: ContextUsageBreakdown,
    model: Model?,
    placement: ChatToolbarPlacement,
    onUpdateModelLimit: (Int?) -> Unit,
    onDismissRequest: () -> Unit,
    haptics: me.rerere.rikkahub.ui.hooks.PremiumHaptics = rememberPremiumHaptics(),
    initialEditingLimit: Boolean = false,
    onOpenContextMap: ((ContextMapCategory?) -> Unit)? = null,
) {
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val visibility = remember {
        androidx.compose.animation.core.MutableTransitionState(false)
    }.apply { targetState = visible }
    androidx.compose.animation.AnimatedVisibility(
        visibleState = visibility,
        enter = if (reduceMotion) fadeIn(tween(90)) else fadeIn(spring(dampingRatio = 0.75f, stiffness = 360f)),
        exit = if (reduceMotion) fadeOut(tween(80)) else fadeOut(spring(dampingRatio = 0.85f, stiffness = 420f)),
        modifier = Modifier.fillMaxSize(),
    ) {
        val popupScale by transition.animateFloat(
            transitionSpec = { spring(dampingRatio = 0.85f, stiffness = 420f) },
            label = "chat_context_usage_popup_scale",
        ) { state -> if (reduceMotion || state == EnterExitState.Visible) 1f else 0.96f }
        ContextUsageOverlay(
            usage = usage,
            placement = placement,
            popupScale = popupScale,
            model = model,
            initialEditingLimit = initialEditingLimit,
            onUpdateModelLimit = onUpdateModelLimit,
            onOpenContextMap = onOpenContextMap,
            onDismissRequest = onDismissRequest,
            haptics = haptics,
        )
    }
}

@Composable
private fun ContextUsageOverlay(
    usage: ContextUsageBreakdown,
    placement: ChatToolbarPlacement,
    popupScale: Float,
    model: Model? = null,
    initialEditingLimit: Boolean = false,
    onUpdateModelLimit: ((Int?) -> Unit)? = null,
    onOpenContextMap: ((ContextMapCategory?) -> Unit)? = null,
    onDismissRequest: () -> Unit,
    haptics: me.rerere.rikkahub.ui.hooks.PremiumHaptics,
) {
    BackHandler(onBack = onDismissRequest)
    val interactionSource = remember { MutableInteractionSource() }
    val shape = AppShapes.CardMedium
    val containerColor = MaterialTheme.colorScheme.surfaceContainer
    val border = lastChatSoftEdgeBorder()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.16f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onDismissRequest,
            )
    ) {
        Surface(
            shape = shape,
            color = blurredContainerColor(containerColor),
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = border,
            modifier = Modifier
                .align(
                    if (placement == ChatToolbarPlacement.Top) Alignment.TopCenter
                    else Alignment.BottomCenter
                )
                .then(
                    if (placement == ChatToolbarPlacement.Top) Modifier.statusBarsPadding()
                    else Modifier.navigationBarsPadding()
                )
                .padding(
                    top = chatToolbarPopupTopPadding(placement),
                    bottom = chatToolbarPopupBottomPadding(placement),
                    start = 16.dp,
                    end = 16.dp,
                )
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = 1f
                    scaleY = popupScale
                    transformOrigin = chatToolbarPopupTransformOrigin(placement)
                }
                .lastChatBlurEffect(containerColor, shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
        ) {
            val maxHeight = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp - 160.dp)
                .coerceAtLeast(160.dp)
            Column(
                modifier = Modifier.heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ContextUsagePopupContent(
                    usage = usage,
                    model = model,
                    initialEditingLimit = initialEditingLimit,
                    onUpdateModelLimit = onUpdateModelLimit,
                    onOpenContextMap = onOpenContextMap,
                    haptics = haptics,
                )

            }
        }
    }
}

@Composable
private fun ContextMeterAnchor(
    usage: ContextUsageBreakdown?,
    status: me.rerere.rikkahub.service.ContextCompressionStatus?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motionPolicy = LocalMotionPolicy.current
    var displayedUsage by remember { mutableStateOf<ContextUsageBreakdown?>(usage) }
    LaunchedEffect(usage) {
        if (usage != null) displayedUsage = usage
    }
    val haptics = rememberPremiumHaptics()
    val enter = if (motionPolicy.reduceMotion) {
        fadeIn(tween(90))
    } else {
        fadeIn(tween(180)) + expandHorizontally(expandFrom = Alignment.Start) +
            slideInHorizontally(animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)) { -it / 2 }
    }
    val exit = if (motionPolicy.reduceMotion) {
        fadeOut(tween(80))
    } else {
        fadeOut(tween(140)) + shrinkHorizontally(shrinkTowards = Alignment.Start) +
            slideOutHorizontally(animationSpec = spring(dampingRatio = 0.82f, stiffness = 500f)) { -it / 2 }
    }

    androidx.compose.animation.AnimatedVisibility(
        visible = usage != null,
        enter = enter,
        exit = exit,
        modifier = modifier.clipToBounds(),
    ) {
        displayedUsage?.let { animatedUsage ->
            ContextMeterButton(
                usage = animatedUsage,
                status = status,
                onClick = {
                    haptics.perform(HapticPattern.Pop)
                    onClick()
                },
            )
        }
    }
}

@Composable
private fun ContextMeterButton(
    usage: ContextUsageBreakdown,
    status: me.rerere.rikkahub.service.ContextCompressionStatus?,
    onClick: () -> Unit,
) {
    val animatedPressure by animateFloatAsState(
        targetValue = usage.fractionUsed,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
        label = "context_meter_pressure",
    )
    val animatedWindowProgress by animateFloatAsState(
        targetValue = usage.fractionOfWindowUsed,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
        label = "context_meter_window_progress",
    )
    val animatedReservedProgress by animateFloatAsState(
        targetValue = usage.fractionOfWindowReserved,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 260f),
        label = "context_meter_reserved_progress",
    )
    val targetProgressColor = when {
        animatedPressure >= 0.95f -> MaterialTheme.colorScheme.error
        animatedPressure >= 0.82f -> if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
            Color(0xFFFFC857)
        } else {
            Color(0xFFB46900)
        }
        else -> MaterialTheme.colorScheme.primary
    }
    val progressColor by animateColorAsState(
        targetValue = targetProgressColor,
        animationSpec = tween(220),
        label = "context_meter_color",
    )
    val containerColor = MaterialTheme.colorScheme.surfaceContainer
    val shape = AppShapes.ButtonPill
    Surface(
        modifier = Modifier
            .size(AppSize.ChromePill)
            .lastChatBlurEffect(containerColor, shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = blurredContainerColor(containerColor),
        border = lastChatSoftEdgeBorder(),
    ) {
        Box(contentAlignment = Alignment.Center) {
            ContextOptimizationGlyph(
                status = status,
                windowFraction = animatedWindowProgress,
                reservedFraction = animatedReservedProgress,
                progressColor = progressColor,
            )
        }
    }
}

@Composable
private fun ContextUsagePopupContent(
    usage: ContextUsageBreakdown,
    model: Model? = null,
    initialEditingLimit: Boolean = false,
    onUpdateModelLimit: ((Int?) -> Unit)? = null,
    onOpenContextMap: ((ContextMapCategory?) -> Unit)? = null,
    haptics: me.rerere.rikkahub.ui.hooks.PremiumHaptics,
) {
    val tokenAnimation = spring<Int>(dampingRatio = 0.82f, stiffness = 260f)
    val animatedUsed by animateIntAsState(usage.usedTokens, tokenAnimation, label = "context_used_tokens")
    val animatedTotal by animateIntAsState(usage.totalTokens, tokenAnimation, label = "context_total_tokens")
    val animatedReserved by animateIntAsState(usage.reservedTokens, tokenAnimation, label = "context_reserved")
    val animatedConversation by animateIntAsState(usage.conversationTokens, tokenAnimation, label = "context_conversation")
    val animatedSystemPrompt by animateIntAsState(usage.systemPromptTokens, tokenAnimation, label = "context_system_prompt")
    val animatedCustomInstructions by animateIntAsState(usage.customInstructionsTokens, tokenAnimation, label = "context_custom_instructions")
    val animatedMemorySummary by animateIntAsState(usage.memorySummaryTokens, tokenAnimation, label = "context_memory_summary")
    val animatedSummary by animateIntAsState(usage.summaryTokens, tokenAnimation, label = "context_summary")
    val animatedMemory by animateIntAsState(usage.memoryTokens, tokenAnimation, label = "context_memory")
    val animatedSkills by animateIntAsState(usage.skillTokens, tokenAnimation, label = "context_skills")
    val animatedLorebook by animateIntAsState(usage.lorebookTokens, tokenAnimation, label = "context_lorebook")
    val animatedFeaturePrompts by animateIntAsState(usage.featurePromptsTokens, tokenAnimation, label = "context_feature_prompts")
    val animatedToolDefinitions by animateIntAsState(usage.toolDefinitionTokens, tokenAnimation, label = "context_tool_definitions")
    val animatedToolCalls by animateIntAsState(usage.toolCallTokens, tokenAnimation, label = "context_tool_calls")
    val animatedMedia by animateIntAsState(usage.mediaTokens, tokenAnimation, label = "context_media")
    val animatedImages by animateIntAsState(usage.imageCount, tokenAnimation, label = "context_images")

    var isEditingLimit by remember(initialEditingLimit) { mutableStateOf(initialEditingLimit) }
    val maxCapacityTokens = model?.baseCapacityTokens ?: maxOf(usage.totalTokens, model?.contextCapacityTokens ?: 0)
    val customLimit = model?.customContextLimitTokens?.takeIf { it > 0 }
    val isCustomLimitActive = customLimit != null && customLimit != model.baseCapacityTokens

    val minSafeFloorTokens = remember(model, usage) {
        if (model != null) {
            calculateMinSafeFloorTokens(
                model = model,
                systemPromptTokens = usage.systemPromptTokens,
                toolDefinitionTokens = usage.toolDefinitionTokens,
            )
        } else {
            1_500
        }
    }
    val safeFloor = minSafeFloorTokens.coerceAtMost(maxCapacityTokens)

    val currentLimit = model?.customContextLimitTokens ?: usage.totalTokens
    var draggedTokens by remember(currentLimit, maxCapacityTokens) {
        mutableStateOf(currentLimit.coerceIn(safeFloor, maxCapacityTokens))
    }
    LaunchedEffect(currentLimit, maxCapacityTokens, isEditingLimit) {
        if (!isEditingLimit) {
            draggedTokens = currentLimit.coerceIn(safeFloor, maxCapacityTokens)
        }
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val segments = listOf(
        Triple(ContextMapCategory.CONVERSATION, stringResource(R.string.context_meter_conversation), animatedConversation),
        Triple(ContextMapCategory.SYSTEM_PROMPT, stringResource(R.string.context_meter_system_prompt), animatedSystemPrompt),
        Triple(ContextMapCategory.CUSTOM_INSTRUCTIONS, stringResource(R.string.context_meter_custom_instructions), animatedCustomInstructions),
        Triple(ContextMapCategory.MEMORY_SUMMARY, stringResource(R.string.context_meter_memory_summary), animatedMemorySummary),
        Triple(ContextMapCategory.CONVERSATION_SUMMARY, stringResource(R.string.context_meter_summary), animatedSummary),
        Triple(ContextMapCategory.MEMORIES, stringResource(R.string.context_meter_memory), animatedMemory),
        Triple(ContextMapCategory.SKILLS_MODES, stringResource(R.string.context_meter_skills_modes), animatedSkills),
        Triple(ContextMapCategory.LOREBOOKS, stringResource(R.string.context_meter_lorebook), animatedLorebook),
        Triple(ContextMapCategory.FEATURE_PROMPTS, stringResource(R.string.context_meter_feature_prompts), animatedFeaturePrompts),
        Triple(ContextMapCategory.TOOL_DEFINITIONS, stringResource(R.string.context_meter_tool_definitions), animatedToolDefinitions),
        Triple(ContextMapCategory.TOOL_CALLS, stringResource(R.string.context_meter_tool_calls), animatedToolCalls),
        Triple(ContextMapCategory.MEDIA, stringResource(R.string.context_meter_media), animatedMedia),
    ).filter { it.third > 0 }.map { (category, label, value) ->
        Triple(category, label, value to contextCategoryColor(category, isDark))
    }
    val reserveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)

    val activeBudgetCeiling = if (isEditingLimit) draggedTokens else animatedTotal
    val liveBudget = if (model != null) {
        smartInputBudget(model, null, customLimitTokens = activeBudgetCeiling) ?: activeBudgetCeiling
    } else {
        activeBudgetCeiling
    }
    val liveReserve = (activeBudgetCeiling - liveBudget).coerceAtLeast(0)
    val effectiveReserved = if (isEditingLimit) liveReserve else (if (animatedReserved > 0) animatedReserved else liveReserve)
    val animatedEffectiveReserved by animateIntAsState(effectiveReserved, tokenAnimation, label = "context_effective_reserved")
    val effectiveAvailable = (activeBudgetCeiling - animatedUsed - animatedEffectiveReserved).coerceAtLeast(0)
    val remainingPercent = if (activeBudgetCeiling <= 0) 100 else
        ((effectiveAvailable.toFloat() / activeBudgetCeiling) * 100).toInt().coerceIn(0, 100)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AnimatedContent(
                targetState = isEditingLimit,
                transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(110)) },
                modifier = Modifier.weight(1f),
                label = "context_meter_header_text",
            ) { editing ->
                if (editing) {
                    Text(
                        text = "Context limit: ${compactTokenCount(draggedTokens)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Text(
                        text = stringResource(
                            R.string.context_meter_used,
                            compactTokenCount(animatedUsed),
                            compactTokenCount(animatedTotal),
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            AnimatedContent(
                targetState = isEditingLimit,
                transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(110)) },
                label = "context_meter_sub_text",
            ) { editing ->
                if (editing) {
                    Text(
                        text = "Minimum: ${compactTokenCount(safeFloor)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.context_meter_remaining, remainingPercent),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            var barWidthPx by remember { mutableFloatStateOf(1f) }
            val zoomFraction by animateFloatAsState(
                targetValue = if (isEditingLimit && maxCapacityTokens > 0) {
                    (draggedTokens.toFloat() / maxCapacityTokens).coerceIn(0.01f, 1f)
                } else 1f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
                label = "context_limit_zoom",
            )

            val canReset = isCustomLimitActive || (isEditingLimit && draggedTokens != maxCapacityTokens)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp)
                    .onGloballyPositioned { coordinates ->
                        barWidthPx = coordinates.size.width.toFloat().coerceAtLeast(1f)
                    }
                    .then(
                        if (isEditingLimit) {
                            Modifier.pointerInput(safeFloor, maxCapacityTokens) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Selection)
                                        val fraction = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                        val computed = (fraction * maxCapacityTokens).roundToInt()
                                        draggedTokens = computed.coerceIn(safeFloor, maxCapacityTokens)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val fraction = (change.position.x / barWidthPx).coerceIn(0f, 1f)
                                        val computed = (fraction * maxCapacityTokens).roundToInt()
                                        val clamped = computed.coerceIn(safeFloor, maxCapacityTokens)
                                        if (clamped != draggedTokens) {
                                            haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Tick)
                                            draggedTokens = clamped
                                        }
                                    },
                                    onDragEnd = {
                                        haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Pop)
                                    },
                                )
                            }
                        } else Modifier
                    ),
                contentAlignment = Alignment.CenterStart,
            ) {
                // Background Track (18dp height centered in 24dp container)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    // Active content segments
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(zoomFraction)
                            .clip(RoundedCornerShape(999.dp)),
                    ) {
                        segments.forEach { (_, _, valueAndColor) ->
                            val (value, color) = valueAndColor
                            Spacer(
                                Modifier
                                    .weight(value.toFloat().coerceAtLeast(1f))
                                    .fillMaxHeight()
                                    .background(color),
                            )
                        }
                        if (effectiveAvailable > 0) {
                            Spacer(Modifier.weight(effectiveAvailable.toFloat()).fillMaxHeight())
                        }
                        if (animatedEffectiveReserved > 0) {
                            Spacer(
                                Modifier
                                    .weight(animatedEffectiveReserved.toFloat())
                                    .fillMaxHeight()
                                    .background(reserveColor),
                            )
                        }
                    }

                    // Ignored / Darkened Region on the right in Edit Mode
                    if (isEditingLimit && zoomFraction < 0.999f) {
                        val ignoredColor = if (isDark) Color(0xFF070709) else Color(0xFF18181E)
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(1f - zoomFraction)
                                .align(Alignment.CenterEnd)
                                .background(ignoredColor)
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(topEnd = 999.dp, bottomEnd = 999.dp),
                                ),
                        )
                    }
                }

                // Tactile Draggable thumb indicator (24dp height, 8dp width, centered over the 18dp track)
                if (isEditingLimit) {
                    val density = LocalDensity.current
                    val thumbWidth = 8.dp
                    val thumbWidthPx = with(density) { thumbWidth.toPx() }
                    val thumbOffset = ((zoomFraction * barWidthPx) - (thumbWidthPx / 2f))
                        .coerceIn(0f, (barWidthPx - thumbWidthPx).coerceAtLeast(0f))
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset { androidx.compose.ui.unit.IntOffset(thumbOffset.roundToInt(), 0) }
                            .width(thumbWidth)
                            .height(24.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(999.dp)),
                    )
                }
            }

            // The Pencil / Close button sized to 24dp to optically balance against the bar height, with long-press reset
            Box(
                modifier = Modifier
                    .semantics { selected = isCustomLimitActive }
                    .size(24.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(
                        color = when {
                            isEditingLimit -> MaterialTheme.colorScheme.surfaceContainerHighest
                            isCustomLimitActive -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)
                        },
                        shape = androidx.compose.foundation.shape.CircleShape,
                    )
                    .combinedClickable(
                        onClick = {
                            haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Pop)
                            if (isEditingLimit) {
                                val newLimit = if (draggedTokens >= maxCapacityTokens) null else draggedTokens
                                onUpdateModelLimit?.invoke(newLimit)
                                isEditingLimit = false
                            } else {
                                isEditingLimit = true
                            }
                        },
                        onLongClick = if (canReset) {
                            {
                                haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Success)
                                draggedTokens = maxCapacityTokens
                                onUpdateModelLimit?.invoke(null)
                                isEditingLimit = false
                            }
                        } else null,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = isEditingLimit,
                    transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(110)) },
                    label = "context_limit_edit_toggle",
                ) { editing ->
                    Icon(
                        imageVector = if (editing) androidx.compose.material.icons.Icons.Rounded.Close else androidx.compose.material.icons.Icons.Rounded.Edit,
                        contentDescription = if (editing) "Commit" else "Edit context limit",
                        modifier = Modifier.size(13.dp),
                        tint = when {
                            editing -> MaterialTheme.colorScheme.onSurface
                            isCustomLimitActive -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
        FlowRow(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        ) {
            segments.forEach { (category, label, valueAndColor) ->
                val (value, color) = valueAndColor
                Row(
                    modifier = if (onOpenContextMap != null) {
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                haptics.perform(HapticPattern.Selection)
                                onOpenContextMap(category)
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    } else {
                        Modifier
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(8.dp).background(color, RoundedCornerShape(999.dp)))
                    Spacer(Modifier.width(5.dp))
                    Text("$label ${compactTokenCount(value)}", style = MaterialTheme.typography.labelMedium)
                }
            }
            if (animatedEffectiveReserved > 0) {
                Row(
                    modifier = if (onOpenContextMap != null) {
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                haptics.perform(HapticPattern.Selection)
                                onOpenContextMap(ContextMapCategory.RESERVED)
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    } else {
                        Modifier
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(8.dp).background(reserveColor, RoundedCornerShape(999.dp)))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "${stringResource(R.string.context_meter_reserved)} ${compactTokenCount(animatedEffectiveReserved)}",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            usage.maxImages?.let { maxImages ->
                Text(
                    stringResource(R.string.context_meter_images, animatedImages, maxImages),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.weight(1f))
            AnimatedContent(
                targetState = usage.confidence,
                transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(110)) },
                label = "context_confidence",
            ) { confidence ->
                Text(
                    text = stringResource(
                        when (confidence) {
                            ContextCountConfidence.EXACT -> R.string.context_meter_exact
                            ContextCountConfidence.PROVIDER_COUNTED -> R.string.context_meter_provider_counted
                            ContextCountConfidence.ESTIMATED -> R.string.context_meter_estimated
                        }
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (onOpenContextMap != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AppShapes.ButtonPill)
                    .clickable {
                        haptics.perform(HapticPattern.Pop)
                        onOpenContextMap(null)
                    },
                shape = AppShapes.ButtonPill,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.context_meter_full_map),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

private fun compactTokenCount(tokens: Int): String = when {
    tokens >= 1_000_000 -> "%.1fM".format(tokens / 1_000_000f)
    tokens >= 1_000 -> "%.1fK".format(tokens / 1_000f)
    else -> tokens.toString()
}
