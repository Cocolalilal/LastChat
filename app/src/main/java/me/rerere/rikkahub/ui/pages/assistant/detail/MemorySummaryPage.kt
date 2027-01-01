package me.rerere.rikkahub.ui.pages.assistant.detail

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.memory.DiveDeeperAction
import me.rerere.rikkahub.data.memory.MemoryPointerParser
import me.rerere.rikkahub.data.memory.MemorySummaryCadence
import me.rerere.rikkahub.data.memory.MemorySummaryMarkdownCodec
import me.rerere.rikkahub.data.memory.MemorySummarySection
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.utils.base64Encode
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.util.UUID

private data class SummaryBulletLine(
    val index: Int,
    val rawLine: String,
    val cleanText: String,
    val pointerIds: List<Int>,
    val isBullet: Boolean,
)

private fun parseSummaryLines(content: String): List<SummaryBulletLine> {
    if (content.isBlank()) return emptyList()
    return content.lines().mapIndexedNotNull { idx, rawLine ->
        val trimmedStart = rawLine.trimStart()
        if (trimmedStart.isBlank()) return@mapIndexedNotNull null
        val isBullet = trimmedStart.startsWith("- ") ||
            trimmedStart.startsWith("* ") ||
            trimmedStart.startsWith("• ")
        val pointerIds = MemoryPointerParser.extractIds(rawLine)
        val cleanText = MemoryPointerParser.stripPointers(rawLine)
            .removePrefix("- ")
            .removePrefix("* ")
            .removePrefix("• ")
            .trim()
        if (cleanText.isBlank() && pointerIds.isEmpty()) {
            null
        } else {
            SummaryBulletLine(
                index = idx,
                rawLine = rawLine,
                cleanText = cleanText.ifBlank { rawLine.trim() },
                pointerIds = pointerIds,
                isBullet = isBullet,
            )
        }
    }
}

@Composable
fun MemorySummaryPage(
    assistantId: String,
    navBackStack: NavHostController,
    vm: AssistantDetailVM = koinViewModel(parameters = { parametersOf(assistantId) }),
) {
    val uiState by vm.summaryUiState.collectAsStateWithLifecycle()
    val snackbarMsg by vm.snackbarMessage.collectAsStateWithLifecycle()
    val assistant by vm.assistant.collectAsStateWithLifecycle()

    MemorySummaryPage(
        assistantId = assistantId,
        uiState = uiState,
        currentCadence = assistant.memorySummaryCadence,
        currentThinkingBudget = assistant.memorySummaryThinkingBudget,
        isAutoSyncEnabled = assistant.enableMemory && assistant.enableMemorySummary,
        snackbarMessage = snackbarMsg,
        onClearSnackbarMessage = { vm.clearSnackbarMessage() },
        onBack = { navBackStack.popBackStack() },
        onRegenerate = { vm.regenerateMemorySummary() },
        onAskOrUpdate = { prompt -> vm.askOrUpdateMemorySummary(prompt) },
        onClearAgentState = { vm.clearAgentState() },
        onUpdateCadence = { cadence -> vm.updateSummaryCadence(cadence) },
        onUpdateThinkingBudget = { budget -> vm.updateSummaryThinkingBudget(budget) },
        onDiveDeeperClick = { action ->
            val prompt = action.prompt.ifBlank { action.displayTitle() }.trim()
            if (prompt.isNotEmpty()) {
                vm.switchToAssistant(assistantId)
                navBackStack.navigate(
                    Screen.Chat(
                        id = UUID.randomUUID().toString(),
                        text = prompt.base64Encode(),
                    )
                )
            }
        },
        onSaveManualEdit = { title, subtitle, markdown ->
            vm.saveManualSummaryEdit(assistantId, title, subtitle, markdown)
        },
        onInspectReceipt = { memoryId -> vm.inspectMemoryReceipt(assistantId, memoryId) },
        onDismissReceipt = { vm.dismissReceiptSheet() },
        onSaveRawMemory = { id, content -> vm.updateRawMemoryFromReceipt(assistantId, id, content) },
        onDeleteRawMemory = { id, prune -> vm.deleteRawMemoryFromReceipt(assistantId, id, prune) },
        onRemoveStaleCitation = { id -> vm.removeStaleCitation(assistantId, id) },
        onJumpToSource = { convId, msgId ->
            vm.dismissReceiptSheet()
            vm.switchToAssistant(assistantId)
            navBackStack.navigate(
                Screen.Chat(
                    id = convId,
                    scrollToMessageId = msgId,
                    scrollRequestId = System.currentTimeMillis(),
                )
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemorySummaryPage(
    assistantId: String,
    uiState: MemorySummaryUiState,
    currentCadence: MemorySummaryCadence = MemorySummaryCadence.IMMEDIATE,
    currentThinkingBudget: Int? = null,
    isAutoSyncEnabled: Boolean = true,
    snackbarMessage: String? = null,
    onClearSnackbarMessage: () -> Unit = {},
    onBack: () -> Unit,
    onRegenerate: () -> Unit = {},
    onAskOrUpdate: (String) -> Unit,
    onClearAgentState: () -> Unit = {},
    onUpdateCadence: (MemorySummaryCadence) -> Unit = {},
    onUpdateThinkingBudget: (Int?) -> Unit = {},
    onDiveDeeperClick: (DiveDeeperAction) -> Unit = {},
    onSaveManualEdit: (title: String, subtitle: String, sectionsMarkdown: String) -> Unit,
    onInspectReceipt: (Int) -> Unit,
    onDismissReceipt: () -> Unit,
    onSaveRawMemory: (Int, String) -> Unit,
    onDeleteRawMemory: (Int, Boolean) -> Unit,
    onRemoveStaleCitation: (Int) -> Unit,
    onJumpToSource: (convId: String, msgId: String) -> Unit = { _, _ -> },
) {
    var isEditMode by rememberSaveable { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showAgentInspector by remember { mutableStateOf(false) }
    var showCadenceSheet by remember { mutableStateOf(false) }
    var showThinkingEffortSheet by remember { mutableStateOf(false) }
    var expandedLineKey by rememberSaveable { mutableStateOf<String?>(null) }

    // Manual editor local draft state (preserved across configuration changes and tablet rotation)
    var editTitle by rememberSaveable { mutableStateOf("") }
    var editSubtitle by rememberSaveable { mutableStateOf("") }
    var editMarkdown by rememberSaveable { mutableStateOf("") }
    var initialMarkdown by rememberSaveable { mutableStateOf("") }

    // Bottom ask bar state preserved across configuration changes and tablet rotation
    var askInput by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    val askFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val haptics = rememberPremiumHaptics()

    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage)
            onClearSnackbarMessage()
        }
    }

    val hasUnsavedEdits = isEditMode && (
        editMarkdown != initialMarkdown ||
            editTitle != uiState.summaryData.title ||
            editSubtitle != uiState.summaryData.subtitle
        )

    fun enterEditMode() {
        val encoded = MemorySummaryMarkdownCodec.encodeSectionsToMarkdown(uiState.summaryData)
        editTitle = uiState.summaryData.title
        editSubtitle = uiState.summaryData.subtitle
        editMarkdown = encoded
        initialMarkdown = encoded
        isEditMode = true
    }

    fun quoteIntoAskBar(cleanQuote: String) {
        val prefix = if (askInput.text.isNotEmpty() && !askInput.text.endsWith("\n")) "\n" else ""
        val compactQuote = cleanQuote.replace(Regex("\\s+"), " ").trim()
        val next = "${askInput.text}$prefix> \"$compactQuote\"\n"
        askInput = TextFieldValue(next, TextRange(next.length))
        askFocusRequester.requestFocus()
        keyboardController?.show()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TopAppBar(
                    navigationIcon = {
                        if (isEditMode) {
                            IconButton(
                                onClick = {
                                    if (hasUnsavedEdits) showDiscardDialog = true else isEditMode = false
                                }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel editing")
                            }
                        } else {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    title = {
                        Text(
                            text = if (isEditMode) {
                                "Edit Summary"
                            } else {
                                uiState.summaryData.title.ifBlank { "Your Summary" }
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    actions = {
                        if (isEditMode) {
                            TextButton(
                                enabled = hasUnsavedEdits && editMarkdown.isNotBlank(),
                                onClick = {
                                    onSaveManualEdit(editTitle, editSubtitle, editMarkdown)
                                    isEditMode = false
                                }
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save")
                            }
                        } else {
                            IconButton(
                                onClick = { showAgentInspector = true },
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Icon(
                                        imageVector = Icons.Rounded.Psychology,
                                        contentDescription = "Agent reasoning and live activity",
                                        tint = if (uiState.agentState.isWorking) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                    if (uiState.agentState.isWorking || uiState.agentState.error != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (uiState.agentState.error != null) {
                                                        MaterialTheme.colorScheme.error
                                                    } else {
                                                        MaterialTheme.colorScheme.primary
                                                    }
                                                ),
                                        )
                                    }
                                }
                            }
                            IconButton(
                                enabled = !uiState.isGenerating,
                                onClick = ::enterEditMode,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit summary manually",
                                )
                            }
                            Box {
                                IconButton(onClick = { showOptionsMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "More options",
                                    )
                                }
                                DropdownMenu(
                                    expanded = showOptionsMenu,
                                    onDismissRequest = { showOptionsMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Regenerate Summary") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                                        },
                                        enabled = !uiState.isGenerating,
                                        onClick = {
                                            showOptionsMenu = false
                                            onRegenerate()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Sync Frequency...") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Sync, contentDescription = null)
                                        },
                                        onClick = {
                                            showOptionsMenu = false
                                            showCadenceSheet = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Thinking Effort...") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Psychology, contentDescription = null)
                                        },
                                        onClick = {
                                            showOptionsMenu = false
                                            showThinkingEffortSheet = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Live Agent Stream") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Psychology, contentDescription = null)
                                        },
                                        onClick = {
                                            showOptionsMenu = false
                                            showAgentInspector = true
                                        },
                                    )
                                }
                            }
                        }
                    },
                )
                // Single morphing shape indicator is shown inside the status banner below
            }
        },
        bottomBar = {
            if (!isEditMode) {
                MemorySummaryAskBar(
                    inputValue = askInput,
                    onValueChange = { askInput = it },
                    isGenerating = uiState.isGenerating,
                    enabled = true,
                    focusRequester = askFocusRequester,
                    onSubmit = {
                        val prompt = askInput.text.trim()
                        if (prompt.isNotEmpty() && !uiState.isGenerating) {
                            haptics.perform(HapticPattern.Send)
                            askInput = TextFieldValue("")
                            onAskOrUpdate(prompt)
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        AnimatedContent(
            targetState = isEditMode,
            label = "summary_mode_transition",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { editing ->
            if (editing) {
                MemorySummaryManualEditor(
                    title = editTitle,
                    onTitleChange = { editTitle = it },
                    subtitle = editSubtitle,
                    onSubtitleChange = { editSubtitle = it },
                    markdown = editMarkdown,
                    onMarkdownChange = { editMarkdown = it },
                    onInsertSectionTemplate = {
                        val suffix = if (editMarkdown.endsWith("\n") || editMarkdown.isEmpty()) "" else "\n\n"
                        editMarkdown += "${suffix}## New Section\n- "
                    },
                )
            } else {
                if (uiState.summaryData.sections.isEmpty() && !uiState.isGenerating) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (uiState.agentState.error != null || uiState.agentState.stage.isNotBlank()) {
                                AgentActivityBannerCard(
                                    agentState = uiState.agentState,
                                    onDismiss = onClearAgentState,
                                    onRetry = onRegenerate,
                                    onOpenInspector = { showAgentInspector = true },
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.size(64.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(30.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            Text(
                                text = "No summary generated yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Synthesize a baseline understanding of your profile and memories, or write one manually.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onRegenerate) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Synthesize")
                                }
                                TextButton(onClick = ::enterEditMode) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Edit Manually")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // 1. Live Agent Activity Banner
                        if (uiState.agentState.isWorking || uiState.agentState.error != null || uiState.agentState.answer != null) {
                            item(key = "_summary_agent_activity") {
                                AgentActivityBannerCard(
                                    agentState = uiState.agentState,
                                    onDismiss = onClearAgentState,
                                    onRetry = onRegenerate,
                                    onOpenInspector = { showAgentInspector = true },
                                )
                            }
                        }

                        // 2. Editorial Hero & Metadata Card
                        item(key = "_summary_hero_card") {
                            SummaryHeroMetadataCard(
                                title = uiState.summaryData.title.ifBlank { "Your Summary" },
                                subtitle = uiState.summaryData.subtitle,
                                lastUpdatedMs = maxOf(uiState.lastSyncedAt, uiState.lastManualEditAt),
                                revision = uiState.revision,
                                tokenCount = uiState.tokenCount,
                                currentCadence = currentCadence,
                                currentThinkingBudget = currentThinkingBudget,
                                isAutoSyncEnabled = isAutoSyncEnabled,
                                onCadenceClick = { showCadenceSheet = true },
                                onThinkingEffortClick = { showThinkingEffortSheet = true },
                            )
                        }

                        // 3. Section Cards (Clean Lines + Tap-to-Reveal Reference Tray)
                        itemsIndexed(
                            items = uiState.summaryData.sections,
                            key = { idx, section -> "${section.normalizedKey()}_$idx" },
                        ) { _, section ->
                            MemorySummarySectionCard(
                                section = section,
                                validMemoryIds = uiState.validMemoryIds,
                                expandedLineKey = expandedLineKey,
                                onToggleLine = { key ->
                                    haptics.perform(HapticPattern.Tick)
                                    expandedLineKey = if (expandedLineKey == key) null else key
                                },
                                onPointerClick = onInspectReceipt,
                                onQuoteText = ::quoteIntoAskBar,
                                onNoReceiptFound = {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("No memory pointer found for the selected text.")
                                    }
                                },
                            )
                        }

                        // 4. Restored Dive Deeper Quick-Prompt Cards
                        if (uiState.summaryData.diveDeeper.isNotEmpty()) {
                            item(key = "_dive_deeper_header") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "Dive Deeper",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Jump into chat to explore or update these areas.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            itemsIndexed(
                                items = uiState.summaryData.diveDeeper,
                                key = { idx, action -> "dive_${idx}_${action.displayTitle().hashCode()}" },
                            ) { _, action ->
                                DiveDeeperActionCard(
                                    action = action,
                                    onClick = {
                                        haptics.perform(HapticPattern.Pop)
                                        onDiveDeeperClick(action)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAgentInspector) {
        MemoryAgentActivitySheet(
            agentState = uiState.agentState,
            onDismiss = { showAgentInspector = false },
            onRetry = onRegenerate,
        )
    }

    if (showCadenceSheet) {
        SyncCadencePickerSheet(
            currentCadence = currentCadence,
            isAutoSyncEnabled = isAutoSyncEnabled,
            onSelectCadence = { cadence ->
                haptics.perform(HapticPattern.Pop)
                onUpdateCadence(cadence)
                showCadenceSheet = false
            },
            onDismiss = { showCadenceSheet = false },
        )
    }

    if (showThinkingEffortSheet) {
        SummaryThinkingEffortPickerSheet(
            currentThinkingBudget = currentThinkingBudget,
            onSelectThinkingBudget = { budget ->
                haptics.perform(HapticPattern.Pop)
                onUpdateThinkingBudget(budget)
                showThinkingEffortSheet = false
            },
            onDismiss = { showThinkingEffortSheet = false },
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard unsaved edits?") },
            text = { Text("Your manual changes to the memory summary have not been saved.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        isEditMode = false
                    }
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep Editing")
                }
            },
        )
    }

    uiState.inspectedMemoryId?.let { inspectedId ->
        val sourceConvId = uiState.inspectedSourceConvId
        val sourceMsgId = uiState.inspectedSourceMsgId
        MemoryReceiptBottomSheet(
            memoryId = inspectedId,
            memory = uiState.inspectedMemory,
            isLoading = uiState.isLoadingReceipt,
            onDismiss = onDismissReceipt,
            onSaveEdit = onSaveRawMemory,
            onDeleteMemory = onDeleteRawMemory,
            onRemoveStaleCitation = onRemoveStaleCitation,
            provenanceStatus = uiState.inspectedProvenanceStatus,
            onJumpToSource = if (uiState.inspectedProvenanceStatus == null && sourceConvId != null && sourceMsgId != null) {
                { onJumpToSource(sourceConvId, sourceMsgId) }
            } else {
                null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryHeroMetadataCard(
    title: String,
    subtitle: String,
    lastUpdatedMs: Long,
    revision: Long,
    tokenCount: Int,
    currentCadence: MemorySummaryCadence,
    currentThinkingBudget: Int?,
    isAutoSyncEnabled: Boolean,
    onCadenceClick: () -> Unit,
    onThinkingEffortClick: () -> Unit,
) {
    val relativeTime = remember(lastUpdatedMs) {
        if (lastUpdatedMs > 0L) {
            DateUtils.getRelativeTimeSpanString(
                lastUpdatedMs,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE,
            ).toString()
        } else {
            null
        }
    }

    val cadencePillLabel = if (!isAutoSyncEnabled) {
        "Auto: Off"
    } else {
        when (currentCadence) {
            MemorySummaryCadence.IMMEDIATE -> "Auto: Immediate"
            MemorySummaryCadence.DEBOUNCE_10M -> "Auto: 10m"
            MemorySummaryCadence.HOURLY -> "Auto: Hourly"
            MemorySummaryCadence.DAILY -> "Auto: Daily"
            MemorySummaryCadence.MANUAL -> "Manual"
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                MetadataPill(
                    icon = Icons.Rounded.Schedule,
                    label = if (relativeTime != null) "Updated $relativeTime" else "Not synced yet",
                )
                if (revision > 0L) {
                    MetadataPill(
                        label = if (tokenCount > 0) "Rev $revision • ~$tokenCount tokens" else "Rev $revision",
                    )
                }
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                    Surface(
                        onClick = onCadenceClick,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = cadencePillLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                    val hasOverride = currentThinkingBudget != null && currentThinkingBudget != 0
                    Surface(
                        onClick = onThinkingEffortClick,
                        shape = RoundedCornerShape(50),
                        color = if (hasOverride) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                        },
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (hasOverride) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                            )
                            Text(
                                text = formatSummaryThinkingEffortLabel(currentThinkingBudget),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (hasOverride) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetadataPill(
    label: String,
    icon: ImageVector? = null,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun resolveSectionIconStyle(iconName: String): Triple<ImageVector, Color, Color> {
    return when (iconName.lowercase().trim()) {
        "heart" -> Triple(Icons.Rounded.Favorite, MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.errorContainer)
        "star" -> Triple(Icons.Rounded.Star, Color(0xFFE6A23C), Color(0xFFE6A23C).copy(alpha = 0.18f))
        "code" -> Triple(Icons.Rounded.Code, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer)
        "target" -> Triple(Icons.Rounded.TrackChanges, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
        "devices" -> Triple(Icons.Rounded.Devices, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer)
        "sparkles" -> Triple(Icons.Rounded.AutoAwesome, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
        "profile" -> Triple(Icons.Rounded.Person, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer)
        "book" -> Triple(Icons.Rounded.MenuBook, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer)
        "music" -> Triple(Icons.Rounded.MusicNote, Color(0xFF9C27B0), Color(0xFF9C27B0).copy(alpha = 0.18f))
        else -> Triple(Icons.Rounded.AutoAwesome, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
    }
}

@Composable
private fun SectionIconBox(
    iconName: String,
    modifier: Modifier = Modifier,
    boxSize: Dp = 40.dp,
    cornerRadius: Dp = 12.dp,
    iconSize: Dp = 20.dp,
) {
    val (vector, tint, bg) = resolveSectionIconStyle(iconName)

    Box(
        modifier = modifier
            .size(boxSize)
            .clip(RoundedCornerShape(cornerRadius))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = vector,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemorySummarySectionCard(
    section: MemorySummarySection,
    validMemoryIds: Set<Int>,
    expandedLineKey: String?,
    onToggleLine: (String) -> Unit,
    onPointerClick: (Int) -> Unit,
    onQuoteText: (String) -> Unit,
    onNoReceiptFound: () -> Unit,
) {
    val lines = remember(section.content) { parseSummaryLines(section.content) }
    val (_, accentTint, _) = resolveSectionIconStyle(section.icon)
    val sectionKey = section.normalizedKey()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SectionIconBox(
                    iconName = section.icon,
                    boxSize = 40.dp,
                    cornerRadius = 12.dp,
                    iconSize = 20.dp,
                )
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (lines.isNotEmpty()) {
                    val countLabel = if (lines.size == 1) "1 fact" else "${lines.size} facts"
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            ProvideMemorySelectionToolbar(
                sectionContent = section.content,
                sectionHasCitations = section.citedMemoryIds.isNotEmpty(),
                onQuoteText = onQuoteText,
                onInspectReceipt = onPointerClick,
                onNoReceiptFound = onNoReceiptFound,
            ) {
                SelectionContainer {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .memorySelectionContextMenuComponents(
                                hasSectionCitations = section.citedMemoryIds.isNotEmpty(),
                            ),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        lines.forEach { line ->
                            val lineKey = "$sectionKey:${line.index}"
                            val hasPointers = line.pointerIds.isNotEmpty()
                            val isExpanded = hasPointers && expandedLineKey == lineKey

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isExpanded) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .then(
                                        if (hasPointers) {
                                            Modifier.pointerInput(lineKey) {
                                                detectTapGestures(
                                                    onTap = { onToggleLine(lineKey) },
                                                )
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    if (line.isBullet) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 8.dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(accentTint.copy(alpha = 0.7f)),
                                        )
                                    }
                                    Text(
                                        text = line.cleanText,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            lineHeight = 22.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                DisableSelection {
                                    AnimatedVisibility(
                                        visible = isExpanded,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut(),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(
                                                0.5.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 8.dp, bottom = 2.dp),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Link,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(
                                                        text = "References",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Surface(
                                                        onClick = { onQuoteText(line.cleanText) },
                                                        shape = RoundedCornerShape(50),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.AutoAwesome,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(12.dp),
                                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            )
                                                            Text(
                                                                text = "Ask",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            )
                                                        }
                                                    }
                                                }

                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    line.pointerIds.forEach { memId ->
                                                        val isValid = validMemoryIds.isEmpty() || memId in validMemoryIds
                                                        Surface(
                                                            onClick = { onPointerClick(memId) },
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = if (isValid) {
                                                                MaterialTheme.colorScheme.secondaryContainer
                                                            } else {
                                                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                                                            },
                                                            border = BorderStroke(
                                                                0.5.dp,
                                                                if (isValid) {
                                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                                                } else {
                                                                    MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                                                },
                                                            ),
                                                        ) {
                                                            Text(
                                                                text = "#$memId",
                                                                style = if (isValid) {
                                                                    MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
                                                                } else {
                                                                    MaterialTheme.typography.labelSmall.copy(
                                                                        fontWeight = FontWeight.Medium,
                                                                        textDecoration = TextDecoration.LineThrough,
                                                                    )
                                                                },
                                                                color = if (isValid) {
                                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                                } else {
                                                                    MaterialTheme.colorScheme.onErrorContainer
                                                                },
                                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiveDeeperActionCard(
    action: DiveDeeperAction,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "dive_deeper_scale",
    )

    val title = action.displayTitle()
    val preview = action.displaySubtitle().ifBlank {
        if (action.prompt != title) action.prompt else ""
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionIconBox(
                iconName = action.icon,
                boxSize = 36.dp,
                cornerRadius = 10.dp,
                iconSize = 18.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (preview.isNotBlank()) {
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun RelayExpressiveSheetHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(5.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f)),
        )
    }
}

@Composable
private fun RelayExpressiveSheetHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeShape: androidx.graphics.shapes.RoundedPolygon,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    activeBadgeText: String? = null,
    onClose: () -> Unit,
) {
    val closeInteraction = remember { MutableInteractionSource() }
    val closePressed by closeInteraction.collectIsPressedAsState()
    val closeScale by animateFloatAsState(
        targetValue = if (closePressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "relay_sheet_close_scale",
    )
    val closeRotation by animateFloatAsState(
        targetValue = if (closePressed) 90f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "relay_sheet_close_rotation",
    )
    val closeCorner by animateDpAsState(
        targetValue = if (closePressed) 18.dp else 12.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "relay_sheet_close_corner",
    )
    val closeContainer by animateColorAsState(
        targetValue = if (closePressed) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = spring(dampingRatio = 1f, stiffness = 1600f),
        label = "relay_sheet_close_container",
    )
    val closeTint by animateColorAsState(
        targetValue = if (closePressed) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(dampingRatio = 1f, stiffness = 1600f),
        label = "relay_sheet_close_tint",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(badgeShape.toShape())
                    .background(badgeContainerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeContentColor,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .graphicsLayer {
                        scaleX = closeScale
                        scaleY = closeScale
                        rotationZ = closeRotation
                    }
                    .clip(RoundedCornerShape(closeCorner))
                    .background(closeContainer)
                    .clickable(
                        interactionSource = closeInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onClose,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = closeTint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        if (!activeBadgeText.isNullOrBlank()) {
            Surface(
                shape = CircleShape,
                color = badgeContainerColor.copy(alpha = 0.65f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(badgeContentColor),
                    )
                    Text(
                        text = activeBadgeText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeContentColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun RelayExpressivePickerRow(
    index: Int,
    totalCount: Int,
    label: String,
    description: String,
    icon: ImageVector,
    badgeShape: androidx.graphics.shapes.RoundedPolygon,
    pillTag: String,
    selected: Boolean,
    accentContainerColor: Color,
    accentContentColor: Color,
    onClick: () -> Unit,
) {
    val haptics = rememberPremiumHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val isFirst = index == 0
    val isLast = index == totalCount - 1
    val restTop = if (isFirst) 28.dp else 8.dp
    val restBottom = if (isLast) 28.dp else 8.dp

    val topRadius by animateDpAsState(
        targetValue = when {
            selected -> 24.dp
            pressed -> (restTop + 8.dp).coerceAtMost(28.dp)
            else -> restTop
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "relay_row_top_radius",
    )
    val bottomRadius by animateDpAsState(
        targetValue = when {
            selected -> 24.dp
            pressed -> (restBottom + 8.dp).coerceAtMost(28.dp)
            else -> restBottom
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "relay_row_bottom_radius",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "relay_row_scale",
    )
    val badgeTwist by animateFloatAsState(
        targetValue = when {
            pressed -> 22f
            selected -> 12f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "relay_row_badge_twist",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) accentContainerColor else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1600f),
        label = "relay_row_container",
    )
    val badgeBg by animateColorAsState(
        targetValue = if (selected) accentContentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1600f),
        label = "relay_row_badge_bg",
    )
    val badgeTint by animateColorAsState(
        targetValue = if (selected) accentContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1600f),
        label = "relay_row_badge_tint",
    )
    val titleColor by animateColorAsState(
        targetValue = if (selected) accentContentColor else MaterialTheme.colorScheme.onSurface,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1600f),
        label = "relay_row_title",
    )
    val descColor by animateColorAsState(
        targetValue = if (selected) accentContentColor.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(dampingRatio = 1f, stiffness = 1600f),
        label = "relay_row_desc",
    )

    val rowShape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius,
    )

    Surface(
        shape = rowShape,
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(rowShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = {
                    haptics.perform(HapticPattern.Selection)
                    onClick()
                },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .graphicsLayer { rotationZ = badgeTwist }
                    .clip(badgeShape.toShape())
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(19.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = descColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            AnimatedContent(
                targetState = selected,
                label = "relay_row_trailing",
            ) { isSelected ->
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Text(
                            text = pillTag,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

private data class SyncCadenceMeta(
    val cadence: MemorySummaryCadence,
    val label: String,
    val description: String,
    val pillTag: String,
    val icon: ImageVector,
    val shape: androidx.graphics.shapes.RoundedPolygon,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SyncCadencePickerSheet(
    currentCadence: MemorySummaryCadence,
    isAutoSyncEnabled: Boolean,
    onSelectCadence: (MemorySummaryCadence) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val options = remember {
        listOf(
            SyncCadenceMeta(
                cadence = MemorySummaryCadence.IMMEDIATE,
                label = "Immediate",
                description = "Coalesces changes and updates within seconds",
                pillTag = "Live",
                icon = Icons.Rounded.Bolt,
                shape = MaterialShapes.Cookie9Sided,
            ),
            SyncCadenceMeta(
                cadence = MemorySummaryCadence.DEBOUNCE_10M,
                label = "10 Minutes",
                description = "Waits 10 minutes after your last memory edit",
                pillTag = "10m",
                icon = Icons.Rounded.Timer,
                shape = MaterialShapes.Cookie6Sided,
            ),
            SyncCadenceMeta(
                cadence = MemorySummaryCadence.HOURLY,
                label = "Hourly",
                description = "Periodic background refresh every hour",
                pillTag = "1h",
                icon = Icons.Rounded.Schedule,
                shape = MaterialShapes.Cookie4Sided,
            ),
            SyncCadenceMeta(
                cadence = MemorySummaryCadence.DAILY,
                label = "Daily",
                description = "Periodic background refresh once a day",
                pillTag = "24h",
                icon = Icons.Rounded.CalendarMonth,
                shape = MaterialShapes.Pentagon,
            ),
            SyncCadenceMeta(
                cadence = MemorySummaryCadence.MANUAL,
                label = "Manual only",
                description = "Only updates when you regenerate or ask",
                pillTag = "Manual",
                icon = Icons.Rounded.Edit,
                shape = MaterialShapes.Circle,
            ),
        )
    }
    val activeLabel = options.firstOrNull { it.cadence == currentCadence }?.label ?: currentCadence.name

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { RelayExpressiveSheetHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RelayExpressiveSheetHeader(
                title = "Summary Sync Frequency",
                subtitle = if (isAutoSyncEnabled) {
                    "Choose how quickly memory changes update your summary."
                } else {
                    "Enable Memory Summary in Assistant Memory settings for background updates."
                },
                icon = Icons.Rounded.Sync,
                badgeShape = MaterialShapes.Cookie9Sided,
                badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                activeBadgeText = if (isAutoSyncEnabled) "Active: $activeLabel" else "Auto-sync paused · $activeLabel",
                onClose = onDismiss,
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                options.forEachIndexed { index, option ->
                    RelayExpressivePickerRow(
                        index = index,
                        totalCount = options.size,
                        label = option.label,
                        description = option.description,
                        icon = option.icon,
                        badgeShape = option.shape,
                        pillTag = option.pillTag,
                        selected = option.cadence == currentCadence,
                        accentContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        accentContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onSelectCadence(option.cadence) },
                    )
                }
            }
        }
    }
}

private fun formatSummaryThinkingEffortLabel(thinkingBudget: Int?): String = when {
    thinkingBudget == null -> "Thinking: Default"
    thinkingBudget == 0 -> "Thinking: Off"
    thinkingBudget < 0 -> "Thinking: Auto"
    thinkingBudget <= 1_024 -> "Thinking: Low"
    thinkingBudget <= 4_096 -> "Thinking: Medium"
    thinkingBudget <= 16_384 -> "Thinking: High"
    thinkingBudget <= 32_768 -> "Thinking: Max"
    else -> "Thinking: ${thinkingBudget}t"
}

private data class SummaryThinkingPreset(
    val budget: Int?,
    val label: String,
    val description: String,
    val pillTag: String,
    val icon: ImageVector,
    val shape: androidx.graphics.shapes.RoundedPolygon,
)

private val SUMMARY_THINKING_PRESETS = listOf(
    SummaryThinkingPreset(
        budget = null,
        label = "Default",
        description = "Follow the global summarizer thinking setting",
        pillTag = "Global",
        icon = Icons.Rounded.Tune,
        shape = MaterialShapes.Circle,
    ),
    SummaryThinkingPreset(
        budget = 0,
        label = "Off",
        description = "Fastest updates with reasoning disabled",
        pillTag = "0t",
        icon = Icons.Rounded.Speed,
        shape = MaterialShapes.Pentagon,
    ),
    SummaryThinkingPreset(
        budget = -1,
        label = "Auto",
        description = "Let the provider choose how much to think",
        pillTag = "Auto",
        icon = Icons.Rounded.AutoAwesome,
        shape = MaterialShapes.Cookie4Sided,
    ),
    SummaryThinkingPreset(
        budget = 1_024,
        label = "Low (1K tokens)",
        description = "Light reasoning for quick memory diffs",
        pillTag = "1K",
        icon = Icons.Rounded.Lightbulb,
        shape = MaterialShapes.Cookie6Sided,
    ),
    SummaryThinkingPreset(
        budget = 4_096,
        label = "Medium (4K tokens)",
        description = "Balanced synthesis across memory sections",
        pillTag = "4K",
        icon = Icons.Rounded.Hub,
        shape = MaterialShapes.Gem,
    ),
    SummaryThinkingPreset(
        budget = 16_384,
        label = "High (16K tokens)",
        description = "Deeper organization and conflict resolution",
        pillTag = "16K",
        icon = Icons.Rounded.Psychology,
        shape = MaterialShapes.Cookie9Sided,
    ),
    SummaryThinkingPreset(
        budget = 32_768,
        label = "Max (32K tokens)",
        description = "Maximum reasoning budget for full regenerations",
        pillTag = "32K",
        icon = Icons.Rounded.RocketLaunch,
        shape = MaterialShapes.Heart,
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SummaryThinkingEffortPickerSheet(
    currentThinkingBudget: Int?,
    onSelectThinkingBudget: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeLabel = SUMMARY_THINKING_PRESETS.firstOrNull { it.budget == currentThinkingBudget }?.label
        ?: formatSummaryThinkingEffortLabel(currentThinkingBudget).removePrefix("Thinking: ")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { RelayExpressiveSheetHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RelayExpressiveSheetHeader(
                title = "Thinking Effort",
                subtitle = "Reasoning budget used when regenerating or updating this summary.",
                icon = Icons.Rounded.Psychology,
                badgeShape = MaterialShapes.Cookie6Sided,
                badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                activeBadgeText = "Active: $activeLabel",
                onClose = onDismiss,
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                SUMMARY_THINKING_PRESETS.forEachIndexed { index, preset ->
                    RelayExpressivePickerRow(
                        index = index,
                        totalCount = SUMMARY_THINKING_PRESETS.size,
                        label = preset.label,
                        description = preset.description,
                        icon = preset.icon,
                        badgeShape = preset.shape,
                        pillTag = preset.pillTag,
                        selected = currentThinkingBudget == preset.budget,
                        accentContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        accentContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onSelectThinkingBudget(preset.budget) },
                    )
                }
            }
        }
    }
}

private enum class AgentPipelineStage(val label: String, val icon: ImageVector) {
    READ("Read", Icons.Rounded.MenuBook),
    THINK("Think", Icons.Rounded.Psychology),
    WRITE("Write", Icons.Rounded.Edit),
    DONE("Done", Icons.Rounded.CheckCircle),
}

private fun resolveActivePipelineStage(agentState: MemorySummaryAgentState): Int = when {
    agentState.error != null -> when {
        agentState.liveDelta.isNotBlank() -> 2
        agentState.reasoning.isNotBlank() -> 1
        else -> 0
    }
    !agentState.isWorking && (
        agentState.answer != null ||
            agentState.stage.contains("successfully", ignoreCase = true) ||
            agentState.stage.contains("complete", ignoreCase = true) ||
            agentState.stage.contains("finished", ignoreCase = true) ||
            agentState.stage.contains("done", ignoreCase = true)
        ) -> 3
    agentState.liveDelta.isNotBlank() -> 2
    agentState.reasoning.isNotBlank() -> 1
    agentState.stage.contains("writ", ignoreCase = true) ||
        agentState.stage.contains("sav", ignoreCase = true) ||
        agentState.stage.contains("updat", ignoreCase = true) ||
        agentState.stage.contains("synth", ignoreCase = true) -> 2
    agentState.stage.contains("think", ignoreCase = true) ||
        agentState.stage.contains("reason", ignoreCase = true) ||
        agentState.stage.contains("plan", ignoreCase = true) -> 1
    else -> 0
}

private sealed class LiveDeltaBlock {
    data class Heading(val text: String) : LiveDeltaBlock()
    data class Bullet(val text: String) : LiveDeltaBlock()
    data class Field(val label: String, val value: String) : LiveDeltaBlock()
    data class Paragraph(val text: String) : LiveDeltaBlock()
}

private fun parseLiveDeltaBlocks(raw: String): List<LiveDeltaBlock> {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return emptyList()
    val fieldRegex = Regex("^\"([a-zA-Z_][a-zA-Z0-9_]*)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)(?:\")?,?$")
    val blocks = mutableListOf<LiveDeltaBlock>()
    trimmed.lines().forEach { rawLine ->
        val line = rawLine.trim()
        if (line.isEmpty() || line in setOf("{", "}", "[", "]", "},", "],")) return@forEach
        if (line.startsWith("```")) return@forEach
        val fieldMatch = fieldRegex.matchEntire(line)
        if (fieldMatch != null) {
            val key = fieldMatch.groupValues[1]
            val value = fieldMatch.groupValues[2]
                .replace("\\n", "\n")
                .replace("\\\"", "\"")
                .trim()
            if (value.isNotEmpty()) {
                when (key) {
                    "title", "heading" -> blocks += LiveDeltaBlock.Heading(value)
                    "content", "markdown", "summary" -> {
                        value.lines().forEach { sub ->
                            val clean = sub.trim()
                            when {
                                clean.startsWith("#") -> blocks += LiveDeltaBlock.Heading(clean.trimStart('#').trim())
                                clean.startsWith("- ") || clean.startsWith("* ") ->
                                    blocks += LiveDeltaBlock.Bullet(clean.drop(2).trim())
                                clean.isNotEmpty() -> blocks += LiveDeltaBlock.Paragraph(clean)
                            }
                        }
                    }
                    else -> {
                        val prettyKey = key.replace('_', ' ').replaceFirstChar { it.uppercaseChar() }
                        blocks += LiveDeltaBlock.Field(prettyKey, value)
                    }
                }
            }
            return@forEach
        }
        when {
            line.startsWith("#") -> blocks += LiveDeltaBlock.Heading(line.trimStart('#').trim())
            line.startsWith("- ") || line.startsWith("* ") -> blocks += LiveDeltaBlock.Bullet(line.drop(2).trim())
            else -> blocks += LiveDeltaBlock.Paragraph(line)
        }
    }
    return blocks
}

private fun countWords(text: String): Int =
    text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }

@Composable
private fun AgentActivityBannerCard(
    agentState: MemorySummaryAgentState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onOpenInspector: () -> Unit,
) {
    val haptics = rememberPremiumHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "agent_banner_press_scale",
    )
    val morphShapes = remember { listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Circle) }
    val isError = agentState.error != null
    val isDone = !agentState.isWorking && !isError && agentState.answer != null

    val containerColor by animateColorAsState(
        targetValue = when {
            isError -> MaterialTheme.colorScheme.errorContainer
            isDone -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.primaryContainer
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1600f),
        label = "agent_banner_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isError -> MaterialTheme.colorScheme.onErrorContainer
            isDone -> MaterialTheme.colorScheme.onTertiaryContainer
            else -> MaterialTheme.colorScheme.onPrimaryContainer
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1600f),
        label = "agent_banner_fg",
    )
    val badgeBg = when {
        isError -> MaterialTheme.colorScheme.error
        isDone -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    val badgeFg = when {
        isError -> MaterialTheme.colorScheme.onError
        isDone -> MaterialTheme.colorScheme.onTertiary
        else -> MaterialTheme.colorScheme.onPrimary
    }

    val bannerShape = RoundedCornerShape(
        topStart = 28.dp,
        topEnd = 28.dp,
        bottomEnd = 28.dp,
        bottomStart = if (isPressed) 20.dp else 12.dp,
    )

    Surface(
        onClick = {
            haptics.perform(HapticPattern.Tick)
            onOpenInspector()
        },
        interactionSource = interactionSource,
        shape = bannerShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(spring(dampingRatio = 0.8f, stiffness = 380f))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(if (isDone) CircleShape else RoundedCornerShape(14.dp))
                        .background(
                            if (agentState.isWorking) {
                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f)
                            } else {
                                badgeBg
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        agentState.isWorking -> LoadingIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.primary,
                            polygons = morphShapes,
                        )
                        isError -> Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(20.dp),
                        )
                        isDone -> Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(20.dp),
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = when {
                            isError -> "Memory update paused"
                            isDone -> "Memory updated"
                            else -> agentState.stage.ifBlank { "Agent working" }
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            isError -> "Tap to inspect details or retry"
                            agentState.isWorking && agentState.liveDelta.isNotBlank() ->
                                "Writing · ${countWords(agentState.liveDelta)} words"
                            agentState.isWorking && agentState.reasoning.isNotBlank() ->
                                "Thinking · ${countWords(agentState.reasoning)} words"
                            isDone -> "Tap to view agent activity"
                            else -> "Tap to inspect live activity"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.6f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Inspect",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }

            // Morphing shape indicator in header row above serves as the single live indicator

            if (isError) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = agentState.error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Dismiss", color = contentColor)
                    }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = onRetry,
                        shape = CircleShape,
                    ) {
                        Text("Retry")
                    }
                }
            } else if (agentState.answer != null) {
                Text(
                    text = agentState.answer,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (agentState.reasoning.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.52f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = null,
                            tint = contentColor.copy(alpha = 0.72f),
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(15.dp),
                        )
                        Text(
                            text = agentState.reasoning.trim().takeLast(220),
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.88f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentPipelineStepper(
    activeStageIndex: Int,
    isWorking: Boolean,
    hasError: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AgentPipelineStage.entries.forEachIndexed { index, step ->
            val isCompleted = index < activeStageIndex || (index == 3 && activeStageIndex == 3 && !isWorking && !hasError)
            val isCurrent = index == activeStageIndex && !isCompleted
            val isFailed = hasError && index == activeStageIndex

            val bgColor by animateColorAsState(
                targetValue = when {
                    isFailed -> MaterialTheme.colorScheme.errorContainer
                    isCurrent -> MaterialTheme.colorScheme.primaryContainer
                    isCompleted -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1600f),
                label = "pipeline_step_bg_$index",
            )
            val fgColor by animateColorAsState(
                targetValue = when {
                    isFailed -> MaterialTheme.colorScheme.onErrorContainer
                    isCurrent -> MaterialTheme.colorScheme.onPrimaryContainer
                    isCompleted -> MaterialTheme.colorScheme.onTertiaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1600f),
                label = "pipeline_step_fg_$index",
            )
            val shape = when (index) {
                0 -> RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                AgentPipelineStage.entries.lastIndex ->
                    RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp)
                else -> RoundedCornerShape(6.dp)
            }

            Surface(
                shape = shape,
                color = bgColor,
                modifier = Modifier.weight(if (isCurrent) 1.25f else 1f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Rounded.Check else step.icon,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = step.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isCurrent || isCompleted) FontWeight.Bold else FontWeight.Medium,
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun InspectorTelemetryChip(
    icon: ImageVector,
    label: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ViewModeTogglePill(
    showRaw: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(false to "Pretty", true to "Raw").forEach { (isRawOption, label) ->
                val selected = showRaw == isRawOption
                Surface(
                    onClick = { onToggle(isRawOption) },
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamingPulseDot(color: Color) {
    val transition = rememberInfiniteTransition(label = "stream_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "stream_pulse_alpha",
    )
    Box(
        modifier = Modifier
            .size(8.dp)
            .graphicsLayer { this.alpha = alpha }
            .clip(CircleShape)
            .background(color),
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MemoryAgentActivitySheet(
    agentState: MemorySummaryAgentState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberPremiumHaptics()
    val clipboardManager = LocalClipboardManager.current
    var reasoningExpanded by rememberSaveable { mutableStateOf(true) }
    var showRawReasoning by rememberSaveable { mutableStateOf(false) }
    var showRawDraft by rememberSaveable { mutableStateOf(false) }

    val reasoningScrollState = rememberScrollState()
    val draftScrollState = rememberScrollState()

    val activeStageIndex = remember(
        agentState.isWorking,
        agentState.stage,
        agentState.reasoning.isNotBlank(),
        agentState.liveDelta.isNotBlank(),
        agentState.answer != null,
        agentState.error != null,
    ) { resolveActivePipelineStage(agentState) }
    val parsedDeltaBlocks = remember(agentState.liveDelta) { parseLiveDeltaBlocks(agentState.liveDelta) }
    val reasoningWords = remember(agentState.reasoning) { countWords(agentState.reasoning) }
    val draftWords = remember(agentState.liveDelta) { countWords(agentState.liveDelta) }
    val reasoningParagraphs = remember(agentState.reasoning) {
        agentState.reasoning.trim().split(Regex("\\n{2,}")).filter { it.isNotBlank() }
    }
    val isError = agentState.error != null
    val isDone = !agentState.isWorking && !isError && agentState.answer != null

    LaunchedEffect(agentState.reasoning.length, reasoningExpanded) {
        if (agentState.isWorking && reasoningExpanded && reasoningScrollState.value >= reasoningScrollState.maxValue - 160) {
            reasoningScrollState.animateScrollTo(reasoningScrollState.maxValue)
        }
    }
    LaunchedEffect(agentState.liveDelta.length) {
        if (agentState.isWorking && draftScrollState.value >= draftScrollState.maxValue - 160) {
            draftScrollState.animateScrollTo(draftScrollState.maxValue)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(48.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Expressive hero header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(if (isDone) CircleShape else RoundedCornerShape(18.dp))
                        .background(
                            when {
                                isError -> MaterialTheme.colorScheme.errorContainer
                                isDone -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.primaryContainer
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        agentState.isWorking -> ContainedLoadingIndicator(
                            modifier = Modifier.size(44.dp),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            indicatorColor = MaterialTheme.colorScheme.primary,
                        )
                        isError -> Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(26.dp),
                        )
                        isDone -> Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(26.dp),
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "Memory Agent",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = when {
                            isError -> "Run stopped — review details below"
                            agentState.isWorking -> agentState.stage.ifBlank { "Working on your memory summary" }
                            isDone -> "Finished updating summary"
                            else -> "Idle and ready"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Single morphing shape indicator above represents active progress

            // Function pipeline stepper (Read -> Think -> Write -> Done)
            AgentPipelineStepper(
                activeStageIndex = activeStageIndex,
                isWorking = agentState.isWorking,
                hasError = isError,
            )

            // Compact telemetry chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (agentState.stage.isNotBlank()) {
                    InspectorTelemetryChip(
                        icon = Icons.Rounded.Sync,
                        label = agentState.stage,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (agentState.reasoning.isNotBlank()) {
                    InspectorTelemetryChip(
                        icon = Icons.Rounded.Psychology,
                        label = "$reasoningWords thought words",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                if (agentState.liveDelta.isNotBlank()) {
                    InspectorTelemetryChip(
                        icon = Icons.Rounded.Description,
                        label = "$draftWords draft words",
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            // Error recovery card
            if (isError) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Error Details",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        SelectionContainer {
                            Text(
                                text = agentState.error.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        Button(
                            onClick = {
                                haptics.perform(HapticPattern.Tick)
                                onDismiss()
                                onRetry()
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Retry Operation")
                        }
                    }
                }
            }

            // Grouped Thinking & Writing cards (24dp outer / 8dp inner, 3dp gap)
            if (agentState.reasoning.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Surface(
                        onClick = {
                            haptics.perform(HapticPattern.Tick)
                            reasoningExpanded = !reasoningExpanded
                        },
                        shape = RoundedCornerShape(
                            topStart = 24.dp,
                            topEnd = 24.dp,
                            bottomStart = if (reasoningExpanded) 8.dp else 24.dp,
                            bottomEnd = if (reasoningExpanded) 8.dp else 24.dp,
                        ),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Psychology,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (agentState.isWorking && agentState.liveDelta.isBlank()) "Thinking live" else "Thought process",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${agentState.reasoning.length} chars",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (reasoningExpanded) {
                                IconButton(
                                    onClick = {
                                        haptics.perform(HapticPattern.Tick)
                                        clipboardManager.setText(AnnotatedString(agentState.reasoning))
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy thought process",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                ViewModeTogglePill(
                                    showRaw = showRawReasoning,
                                    onToggle = {
                                        haptics.perform(HapticPattern.Tick)
                                        showRawReasoning = it
                                    },
                                )
                            }
                            Icon(
                                imageVector = if (reasoningExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = reasoningExpanded,
                        enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 320f)) + fadeIn(),
                        exit = shrinkVertically(spring(dampingRatio = 0.85f, stiffness = 320f)) + fadeOut(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 8.dp,
                                topEnd = 8.dp,
                                bottomStart = 24.dp,
                                bottomEnd = 24.dp,
                            ),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SelectionContainer {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 260.dp)
                                        .verticalScroll(reasoningScrollState)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (showRawReasoning) {
                                        Text(
                                            text = agentState.reasoning,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 19.sp,
                                        )
                                    } else {
                                        reasoningParagraphs.forEach { paragraph ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .padding(top = 8.dp)
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)),
                                                )
                                                Text(
                                                    text = paragraph.trim(),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                                    lineHeight = 22.sp,
                                                )
                                            }
                                        }
                                    }
                                    if (agentState.isWorking && agentState.liveDelta.isBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(top = 4.dp),
                                        ) {
                                            StreamingPulseDot(MaterialTheme.colorScheme.secondary)
                                            Text(
                                                text = "Streaming thought…",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Structured Live Writing card
            if (agentState.liveDelta.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (showRawDraft) Icons.Rounded.Terminal else Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (agentState.isWorking) "Writing draft" else "Draft output",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${parsedDeltaBlocks.size} structured blocks",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptics.perform(HapticPattern.Tick)
                                    clipboardManager.setText(AnnotatedString(agentState.liveDelta))
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy draft output",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            ViewModeTogglePill(
                                showRaw = showRawDraft,
                                onToggle = {
                                    haptics.perform(HapticPattern.Tick)
                                    showRawDraft = it
                                },
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SelectionContainer {
                            if (showRawDraft || parsedDeltaBlocks.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 320.dp)
                                        .verticalScroll(draftScrollState)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = agentState.liveDelta,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        lineHeight = 19.sp,
                                    )
                                    if (agentState.isWorking) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(top = 4.dp),
                                        ) {
                                            StreamingPulseDot(MaterialTheme.colorScheme.primary)
                                            Text(
                                                text = "Writing…",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 320.dp)
                                        .verticalScroll(draftScrollState)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    parsedDeltaBlocks.forEach { block ->
                                        when (block) {
                                            is LiveDeltaBlock.Heading -> Text(
                                                text = block.text,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            is LiveDeltaBlock.Bullet -> Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .padding(top = 7.dp)
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary),
                                                )
                                                Text(
                                                    text = block.text,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                            is LiveDeltaBlock.Field -> Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.Top,
                                                ) {
                                                    Text(
                                                        text = block.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                    Text(
                                                        text = block.value,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                            }
                                            is LiveDeltaBlock.Paragraph -> Text(
                                                text = block.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Arrival answer card
            if (agentState.answer != null) {
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomEnd = 28.dp, bottomStart = 12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = "Agent Response",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                        SelectionContainer {
                            Text(
                                text = agentState.answer,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                lineHeight = 22.sp,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun MemorySummaryManualEditor(
    title: String,
    onTitleChange: (String) -> Unit,
    subtitle: String,
    onSubtitleChange: (String) -> Unit,
    markdown: String,
    onMarkdownChange: (String) -> Unit,
    onInsertSectionTemplate: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            label = { Text("Summary Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = subtitle,
            onValueChange = onSubtitleChange,
            label = { Text("Subtitle") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Sections (Markdown with ## Headings and [#ID] tags)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onInsertSectionTemplate) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Section")
            }
        }
        OutlinedTextField(
            value = markdown,
            onValueChange = onMarkdownChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 320.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            placeholder = { Text("## Hardware & Workflow\n- Uses Lenovo Tab M9 [#79]") },
        )
    }
}

@Composable
private fun MemorySummaryAskBar(
    inputValue: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    isGenerating: Boolean,
    enabled: Boolean,
    focusRequester: FocusRequester,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canSend = enabled && !isGenerating && inputValue.text.isNotBlank()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            shadowElevation = 4.dp,
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)
                    .animateContentSize(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextField(
                    value = inputValue,
                    onValueChange = onValueChange,
                    enabled = enabled && !isGenerating,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    placeholder = {
                        Text(
                            text = "Ask or instruct your assistant about memories...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    singleLine = false,
                    minLines = 1,
                    maxLines = 5,
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Default,
                    ),
                )

                FilledIconButton(
                    onClick = onSubmit,
                    enabled = canSend,
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .size(42.dp),
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Send update request",
                        )
                    }
                }
            }
        }
    }
}
