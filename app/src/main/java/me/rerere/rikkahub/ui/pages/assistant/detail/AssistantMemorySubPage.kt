package me.rerere.rikkahub.ui.pages.assistant.detail

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import org.koin.compose.koinInject
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import me.rerere.rikkahub.ui.components.ui.HapticSwitch
import me.rerere.rikkahub.ui.components.settings.CollapseSpacingColumn
import me.rerere.rikkahub.ui.motion.ExpandableContent
import me.rerere.rikkahub.ui.components.ui.SummarizerModelTipBanner
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.data.memory.MemorySummaryCadence
import me.rerere.rikkahub.data.memory.parseMemorySummaryJson
import me.rerere.rikkahub.data.db.entity.MemorySummaryEntity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.AssistantMemory
import me.rerere.rikkahub.ui.components.ui.Select
import me.rerere.rikkahub.ui.hooks.EditStateContent
import me.rerere.rikkahub.ui.hooks.useEditState
import me.rerere.rikkahub.ui.theme.AppShapes
import me.rerere.rikkahub.ui.theme.LocalDarkMode
import me.rerere.rikkahub.utils.toLocalString
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics

/**
 * Memory mode based on current settings
 */
private fun getMemoryMode(assistant: Assistant): MemoryMode {
    return when {
        !assistant.enableMemory -> MemoryMode.OFF
        assistant.enableMemoryConsolidation -> MemoryMode.ADVANCED
        assistant.useRagMemoryRetrieval -> MemoryMode.BASIC_RAG
        assistant.enableRecentChatsReference -> MemoryMode.BASIC_RECENT
        else -> MemoryMode.BASIC
    }
}

private enum class MemoryMode(
    @StringRes val displayNameRes: Int,
    @StringRes val descriptionRes: Int
) {
    OFF(R.string.assistant_memory_mode_off, R.string.assistant_memory_mode_off_desc),
    BASIC(R.string.assistant_memory_mode_basic, R.string.assistant_memory_mode_basic_desc),
    BASIC_RECENT(R.string.assistant_memory_mode_basic_recent, R.string.assistant_memory_mode_basic_recent_desc),
    BASIC_RAG(R.string.assistant_memory_mode_basic_rag, R.string.assistant_memory_mode_basic_rag_desc),
    ADVANCED(R.string.assistant_memory_mode_advanced, R.string.assistant_memory_mode_advanced_desc)
}

private enum class MemorySortOrder(@StringRes val displayNameRes: Int) {
    NEWEST_FIRST(R.string.assistant_memory_sort_newest),
    OLDEST_FIRST(R.string.assistant_memory_sort_oldest),
    ALPHABETICAL(R.string.assistant_memory_sort_alpha)
}

@Composable
fun AssistantMemorySettings(
    assistant: Assistant,
    hasSummarizerModelConfigured: Boolean,
    memories: List<AssistantMemory>,
    onUpdateAssistant: (Assistant) -> Unit,
    onAddMemory: (AssistantMemory) -> Unit,
    onUpdateMemory: (AssistantMemory) -> Unit,
    onDeleteMemory: (AssistantMemory) -> Unit,
    onRegenerateEmbeddings: (() -> Unit)? = null,
    embeddingProgress: EmbeddingProgress? = null,
    onTestRetrieval: ((String) -> Unit)? = null,
    retrievalDebugState: MemoryRetrievalDebugState = MemoryRetrievalDebugState(),
    assistantDetailVM: AssistantDetailVM,
    estimatedMemoryCapacity: Int,
    needsEmbeddingRegeneration: Boolean = false,
    embeddingStatus: String? = null,
    initialMemoryTab: Int? = null,  // 0 = Core, 1 = Episodic
    scrollToMemoryId: Int? = null,
    onNavigateToSummarizerSettings: () -> Unit = {},
    onNavigateToMemorySummary: () -> Unit = {},
    onNavigateToAssistantMedia: () -> Unit = {},
    onJumpToSource: (convId: String, msgId: String) -> Unit = { _, _ -> },
) {
    var showReembedConfirmation by remember { mutableStateOf(false) }
    val requestEmbeddingRegeneration = onRegenerateEmbeddings?.let {
        { showReembedConfirmation = true }
    }
    val memoryDialogState = useEditState<AssistantMemory> {
        if (it.id == 0) {
            onAddMemory(it)
        } else {
            onUpdateMemory(it)
        }
    }

    if (showReembedConfirmation) {
        AlertDialog(
            onDismissRequest = { showReembedConfirmation = false },
            title = { Text("Re-embed all memories?") },
            text = {
                Text(
                    "This will regenerate and replace embeddings for every Core and Episodic " +
                        "memory using the currently selected embedding model. Your memory text " +
                        "will not be deleted."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReembedConfirmation = false
                        onRegenerateEmbeddings?.invoke()
                    }
                ) {
                    Text("Re-embed all")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReembedConfirmation = false }) {
                    Text(stringResource(R.string.assistant_page_cancel))
                }
            },
        )
    }

    // Embedding progress dialog
    if (embeddingProgress != null && embeddingProgress.isRunning) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text(stringResource(R.string.assistant_memory_generating_embeddings)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(
                            R.string.assistant_memory_embedding_progress,
                            embeddingProgress.current,
                            embeddingProgress.total
                        )
                    )
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { embeddingProgress.current.toFloat() / embeddingProgress.total.coerceAtLeast(1) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = { }
        )
    }

    val summaryUiState by assistantDetailVM.summaryUiState.collectAsStateWithLifecycle()

    // Memory edit dialog
    memoryDialogState.EditStateContent { memory, update ->
        if (memory.id > 0) {
            LaunchedEffect(memory.id) {
                assistantDetailVM.inspectMemoryReceipt(assistant.id.toString(), memory.id)
            }
        }
        val isMatchingReceipt = summaryUiState.inspectedMemoryId == memory.id
        val isLoadingSource = memory.id > 0 && (!isMatchingReceipt || summaryUiState.isLoadingReceipt)
        val provenanceStatus = if (isMatchingReceipt) summaryUiState.inspectedProvenanceStatus else null
        val sourceConvId = if (isMatchingReceipt) summaryUiState.inspectedSourceConvId else null
        val sourceMsgId = if (isMatchingReceipt) summaryUiState.inspectedSourceMsgId else null
        val canJumpToSource = memory.id > 0 &&
            !isLoadingSource &&
            provenanceStatus == null &&
            sourceConvId != null &&
            sourceMsgId != null

        AlertDialog(
            onDismissRequest = {
                assistantDetailVM.dismissReceiptSheet()
                memoryDialogState.dismiss()
            },
            title = { Text(stringResource(R.string.assistant_page_manage_memory_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextField(
                        value = memory.content,
                        onValueChange = { update(memory.copy(content = it)) },
                        label = { Text(stringResource(R.string.assistant_page_manage_memory_title)) },
                        minLines = 1,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (memory.id > 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilledTonalButton(
                                enabled = canJumpToSource,
                                onClick = {
                                    val targetConvId = sourceConvId ?: return@FilledTonalButton
                                    val targetMsgId = sourceMsgId ?: return@FilledTonalButton
                                    assistantDetailVM.dismissReceiptSheet()
                                    memoryDialogState.dismiss()
                                    onJumpToSource(targetConvId, targetMsgId)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Jump to source")
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            if (isLoadingSource) {
                                Text(
                                    text = "Checking source...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else if (!canJumpToSource && !provenanceStatus.isNullOrBlank()) {
                                Text(
                                    text = provenanceStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        assistantDetailVM.dismissReceiptSheet()
                        memoryDialogState.confirm()
                    }
                ) {
                    Text(stringResource(R.string.assistant_page_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        assistantDetailVM.dismissReceiptSheet()
                        memoryDialogState.dismiss()
                    }
                ) {
                    Text(stringResource(R.string.assistant_page_cancel))
                }
            }
        )
    }

    val memorySearchQuery by assistantDetailVM.memorySearchQuery.collectAsState()
    val currentEmbeddingModelId by assistantDetailVM.currentEmbeddingModelId.collectAsState()
    val memorySummary by assistantDetailVM.memorySummary.collectAsStateWithLifecycle(null)
    val provenanceCounts by assistantDetailVM.provenanceCounts.collectAsStateWithLifecycle()
    val provenanceBackfillState by assistantDetailVM.provenanceBackfillState.collectAsStateWithLifecycle()
    val provenanceAuditState by assistantDetailVM.provenanceAuditState.collectAsStateWithLifecycle()
    var showProvenanceAuditDialog by remember { mutableStateOf(false) }
    var showClearProvenanceConfirmation by remember { mutableStateOf(false) }

    if (showProvenanceAuditDialog) {
        LaunchedEffect(Unit) {
            assistantDetailVM.loadProvenanceAudit()
        }
        ProvenanceAuditDialog(
            provenanceCounts = provenanceCounts,
            auditState = provenanceAuditState,
            isClearing = provenanceBackfillState.isClearing,
            onDismiss = { showProvenanceAuditDialog = false },
            onRequestClearBackfill = { showClearProvenanceConfirmation = true },
        )
    }

    if (showClearProvenanceConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearProvenanceConfirmation = false },
            title = { Text("Clear backfill provenance?") },
            text = {
                Text(
                    "This sets conversation_id and message_id back to NULL for all ${provenanceCounts.totalCoreCount} memories of this assistant. Memory text is untouched, and you can run Preview → Apply again."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearProvenanceConfirmation = false
                        showProvenanceAuditDialog = false
                        assistantDetailVM.clearProvenanceBackfill()
                    }
                ) {
                    Text("Clear backfill")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearProvenanceConfirmation = false }) {
                    Text(stringResource(R.string.assistant_page_cancel))
                }
            },
        )
    }
    val currentMode = getMemoryMode(assistant)

    CollapseSpacingColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
            .imePadding(),
        spacing = 16.dp,
    ) {
        // Mode Indicator
        MemoryModeIndicator(mode = currentMode)

        // Memory Summary Hero Card (when memory enabled)
        ExpandableContent(visible = assistant.enableMemory) {
            MemorySummaryHeroCard(
                assistant = assistant,
                memorySummary = memorySummary,
                onClick = onNavigateToMemorySummary,
            )
        }

        // Assistant Media Watchlist Card
        AssistantMediaHeroCard(
            assistant = assistant,
            onClick = onNavigateToAssistantMedia,
        )

        // ═══════════════════════════════════════════════════════════════════
        // SETTINGS GROUP
        // ═══════════════════════════════════════════════════════════════════
        SettingsGroupHeader(title = stringResource(R.string.assistant_memory_settings_title))

        CollapseSpacingColumn(
            modifier = Modifier.clip(RoundedCornerShape(24.dp)),
            spacing = 4.dp,
        ) {
            // Master Toggle - Enable Memory (always visible)
            MemorySettingsItem(
                title = stringResource(R.string.assistant_page_memory),
                subtitle = stringResource(R.string.assistant_page_memory_desc),
                position = if (!assistant.enableMemory) "ONLY" else "FIRST",
                trailing = {
                    HapticSwitch(
                        checked = assistant.enableMemory,
                        onCheckedChange = { enabled ->
                            onUpdateAssistant(assistant.copy(
                                enableMemory = enabled,
                                enableMemoryConsolidation = enabled && assistant.enableMemoryConsolidation,
                            ))
                        }
                    )
                }
            )

            // Recent Chats Toggle (when memory enabled)
            ExpandableContent(visible = assistant.enableMemory) {
                val isLockedByConsolidation = assistant.enableMemoryConsolidation

                MemorySettingsItem(
                    title = stringResource(R.string.assistant_page_recent_chats),
                    subtitle = stringResource(R.string.assistant_page_recent_chats_desc),
                    // RAG toggle is always visible below when memory is on, so this is always MIDDLE
                    position = "MIDDLE",
                    trailing = {
                        // Use 0.75f alpha for disabled state - subtle but visible
                        val toggleAlpha by animateFloatAsState(
                            targetValue = if (isLockedByConsolidation) 0.75f else 1f,
                            animationSpec = spring(stiffness = 300f),
                            label = "toggle_alpha"
                        )
                        Box(modifier = Modifier.graphicsLayer { alpha = toggleAlpha }) {
                            HapticSwitch(
                                checked = assistant.enableRecentChatsReference || isLockedByConsolidation,
                                onCheckedChange = {
                                    if (!isLockedByConsolidation) {
                                        onUpdateAssistant(assistant.copy(enableRecentChatsReference = it))
                                    }
                                },
                                enabled = !isLockedByConsolidation
                            )
                        }
                    }
                )
            }

            // Memory Search Tool Toggle (when memory enabled)
            ExpandableContent(visible = assistant.enableMemory) {
                MemorySettingsItem(
                    title = stringResource(R.string.assistant_memory_search_tool),
                    subtitle = stringResource(R.string.assistant_memory_search_tool_desc),
                    position = "MIDDLE",
                    trailing = {
                        HapticSwitch(
                            checked = assistant.enableMemorySearchTool,
                            onCheckedChange = { enabled ->
                                onUpdateAssistant(assistant.copy(enableMemorySearchTool = enabled))
                            }
                        )
                    }
                )
            }

            // Memory Baseline Summary Toggle (when memory enabled)
            ExpandableContent(visible = assistant.enableMemory) {
                MemorySettingsItem(
                    title = "Memory Baseline Summary",
                    subtitle = "Inject a compact memory summary into every request as persistent baseline context",
                    position = "MIDDLE",
                    trailing = {
                        HapticSwitch(
                            checked = assistant.enableMemorySummary,
                            onCheckedChange = { enabled ->
                                onUpdateAssistant(assistant.copy(enableMemorySummary = enabled))
                            }
                        )
                    }
                )
            }

            // Core Memory Injection Mode Toggle (HOOKS default vs FULL ~12k tokens/turn)
            ExpandableContent(visible = assistant.enableMemory) {
                val isFullMode = assistant.coreMemoryInjectionMode == me.rerere.rikkahub.data.model.CoreMemoryInjectionMode.FULL
                MemorySettingsItem(
                    title = "Full-Text Core Memories",
                    subtitle = if (isFullMode) {
                        "Full text injected (~12,000 tokens per turn). Turn off for compact 1-line hooks (~800 tokens for 40 memories)."
                    } else {
                        "Off (default): injects 1-line hooks + [#ID] pointers (~800 tokens for 40 memories). Full mode costs ~12,000 tokens per turn."
                    },
                    position = "MIDDLE",
                    trailing = {
                        HapticSwitch(
                            checked = isFullMode,
                            onCheckedChange = { enabled ->
                                onUpdateAssistant(
                                    assistant.copy(
                                        coreMemoryInjectionMode = if (enabled) {
                                            me.rerere.rikkahub.data.model.CoreMemoryInjectionMode.FULL
                                        } else {
                                            me.rerere.rikkahub.data.model.CoreMemoryInjectionMode.HOOKS
                                        }
                                    )
                                )
                            }
                        )
                    }
                )
            }

            // RAG Toggle (when memory enabled)
            ExpandableContent(visible = assistant.enableMemory) {
                MemorySettingsItem(
                    title = stringResource(R.string.assistant_memory_rag_retrieval),
                    subtitle = stringResource(R.string.assistant_memory_rag_retrieval_desc),
                    position = if (!assistant.useRagMemoryRetrieval) "LAST" else "MIDDLE",
                    trailing = {
                        HapticSwitch(
                            checked = assistant.useRagMemoryRetrieval,
                            onCheckedChange = { enabled ->
                                if (!enabled) {
                                    onUpdateAssistant(assistant.copy(
                                        useRagMemoryRetrieval = false,
                                        enableMemoryConsolidation = false
                                    ))
                                } else {
                                    onUpdateAssistant(assistant.copy(useRagMemoryRetrieval = true))
                                }
                            }
                        )
                    }
                )
            }

            // Memory Consolidation Toggle (requires RAG)
            ExpandableContent(visible = assistant.enableMemory && assistant.useRagMemoryRetrieval) {
                MemorySettingsItem(
                    title = stringResource(R.string.assistant_memory_advanced_title),
                    subtitle = stringResource(R.string.assistant_memory_advanced_desc),
                    position = "LAST",
                    trailing = {
                        HapticSwitch(
                            checked = assistant.enableMemoryConsolidation,
                            onCheckedChange = { enabled ->
                                if (!enabled) {
                                    onUpdateAssistant(assistant.copy(
                                        enableMemoryConsolidation = false
                                    ))
                                } else {
                                    onUpdateAssistant(assistant.copy(
                                        enableMemory = true,
                                        enableMemoryConsolidation = true,
                                        enableRecentChatsReference = true,
                                        useRagMemoryRetrieval = true,
                                        ragIncludeCore = true,
                                        ragIncludeEpisodes = true,
                                        ragLimit = assistant.ragLimit.coerceAtLeast(1),
                                    ))
                                }
                            }
                        )
                    }
                )
            }
        }

        // ═══════════════════════════════════════════════════════════════════
        // MEMORY SUMMARY SETTINGS (when memory summary is enabled)
        // ═══════════════════════════════════════════════════════════════════
        ExpandableContent(visible = assistant.enableMemory && assistant.enableMemorySummary) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SettingsGroupHeader(title = "Summary Configuration")
                MemorySummarySettingsCard(
                    assistant = assistant,
                    onUpdateAssistant = onUpdateAssistant,
                )
            }
        }

        // ═══════════════════════════════════════════════════════════════════
        // RAG SETTINGS (when RAG is enabled)
        // ═══════════════════════════════════════════════════════════════════
        ExpandableContent(visible = assistant.enableMemory && assistant.useRagMemoryRetrieval) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SettingsGroupHeader(title = stringResource(R.string.assistant_memory_rag_settings))
                RagSettingsCard(assistant = assistant, onUpdateAssistant = onUpdateAssistant)

                if (embeddingStatus != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = AppShapes.ListItem,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = embeddingStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }

                // Regenerate embeddings button (visible when embeddings are missing or outdated)
                ExpandableContent(visible = needsEmbeddingRegeneration && requestEmbeddingRegeneration != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.assistant_memory_regenerate_embeddings),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Some memories are missing embeddings or were embedded with a different model.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { requestEmbeddingRegeneration?.invoke() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.assistant_memory_regenerate_embeddings))
                            }
                        }
                    }
                }
            }
        }

        // ═══════════════════════════════════════════════════════════════════
        // CONSOLIDATION SETTINGS (when consolidation is enabled)
        // ═══════════════════════════════════════════════════════════════════
        ExpandableContent(visible = assistant.enableMemory && assistant.enableMemoryConsolidation) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SettingsGroupHeader(title = stringResource(R.string.assistant_memory_advanced_settings))

                ConsolidationSettingsCard(
                    assistant = assistant,
                    onUpdateAssistant = onUpdateAssistant,
                    showSummarizerWarning = !hasSummarizerModelConfigured,
                    onNavigateToSummarizerSettings = onNavigateToSummarizerSettings
                )
            }
        }


        // ═══════════════════════════════════════════════════════════════════
        // MEMORY STATISTICS (when memory is enabled)
        // ═══════════════════════════════════════════════════════════════════
        ExpandableContent(visible = assistant.enableMemory) {
            MemoryStatisticsCard(
                assistant = assistant,
                memories = memories,
                estimatedMemoryCapacity = estimatedMemoryCapacity,
                provenanceCounts = provenanceCounts,
                onOpenProvenanceAudit = { showProvenanceAuditDialog = true },
            )
        }

        // ═══════════════════════════════════════════════════════════════════
        // PROVENANCE BACKFILL (auto-hides when missingSourceCount == 0)
        // ═══════════════════════════════════════════════════════════════════
        if (assistant.enableMemory && provenanceCounts.missingSourceCount > 0) {
            ProvenanceBackfillCard(
                state = provenanceBackfillState,
                hasExistingSources = provenanceCounts.withSourceCount > 0,
                onPreview = { assistantDetailVM.previewProvenanceBackfill() },
                onApply = { assistantDetailVM.applyProvenanceBackfill() },
                onRequestClearBackfill = { showClearProvenanceConfirmation = true },
            )
        }

        // ═══════════════════════════════════════════════════════════════════
        // MANAGE MEMORIES (when memory is enabled)
        // ═══════════════════════════════════════════════════════════════════
        ExpandableContent(visible = assistant.enableMemory) {
            ManageMemoriesSection(
                memories = memories,
                assistant = assistant,
                onAddMemory = { memoryDialogState.open(AssistantMemory(0, "")) },
                onEditMemory = { memoryDialogState.open(it) },
                onDeleteMemory = onDeleteMemory,
                memorySearchQuery = memorySearchQuery,
                onSearchQueryChange = { assistantDetailVM.updateMemorySearchQuery(it) },
                currentEmbeddingModelId = currentEmbeddingModelId,
                showMemoryTypes = assistant.enableMemoryConsolidation,
                initialMemoryTab = initialMemoryTab,
                scrollToMemoryId = scrollToMemoryId,
                onRegenerateEmbeddings = requestEmbeddingRegeneration,
                embeddingProgress = embeddingProgress,
                needsEmbeddingRegeneration = needsEmbeddingRegeneration
            )
        }

        // ═══════════════════════════════════════════════════════════════════
        // MEMORY DEBUGGER (RAG only)
        // ═══════════════════════════════════════════════════════════════════
        ExpandableContent(visible = assistant.enableMemory && assistant.useRagMemoryRetrieval && onTestRetrieval != null) {
            if (onTestRetrieval != null) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SettingsGroupHeader(title = stringResource(R.string.assistant_memory_debugger))
                    MemoryDebugger(
                        onTestRetrieval = onTestRetrieval,
                        state = retrievalDebugState,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
    )
}

@Composable
private fun MemorySettingsItem(
    title: String,
    subtitle: String? = null,
    position: String = "MIDDLE", // ONLY, FIRST, MIDDLE, LAST
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val haptics = rememberPremiumHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
        label = "scale"
    )

    val topCorner by animateDpAsState(
        targetValue = when (position) {
            "ONLY", "FIRST" -> 24.dp
            else -> 10.dp
        },
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
        label = "topCorner"
    )
    val bottomCorner by animateDpAsState(
        targetValue = when (position) {
            "ONLY", "LAST" -> 24.dp
            else -> 10.dp
        },
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
        label = "bottomCorner"
    )

    Surface(
        onClick = {
            if (onClick != null) {
                haptics.perform(HapticPattern.Pop)
                onClick()
            }
        },
        enabled = onClick != null,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(
            topStart = topCorner,
            topEnd = topCorner,
            bottomStart = bottomCorner,
            bottomEnd = bottomCorner
        ),
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}

@Composable
private fun MemoryModeIndicator(mode: MemoryMode) {
    val backgroundColor by animateColorAsState(
        targetValue = if (mode == MemoryMode.OFF)
            MaterialTheme.colorScheme.surfaceContainerLow
        else
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
        animationSpec = spring(),
        label = "modeColor"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = backgroundColor,
        modifier = Modifier.animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Psychology,
                contentDescription = null,
                tint = if (mode == MemoryMode.OFF)
                    MaterialTheme.colorScheme.onSurfaceVariant
                else
                    MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Column {
                AnimatedContent(
                    targetState = mode.displayNameRes,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "modeName"
                ) { nameRes ->
                    Text(
                        text = stringResource(R.string.assistant_memory_mode_label, stringResource(nameRes)),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                AnimatedContent(
                    targetState = mode.descriptionRes,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "modeDesc"
                ) { descRes ->
                    Text(
                        text = stringResource(descRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RagSettingsCard(
    assistant: Assistant,
    onUpdateAssistant: (Assistant) -> Unit
) {
    Column(
        modifier = Modifier.clip(RoundedCornerShape(24.dp)),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Similarity Threshold
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                var threshold by remember(assistant.ragSimilarityThreshold) {
                    mutableFloatStateOf(assistant.ragSimilarityThreshold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        stringResource(R.string.assistant_memory_similarity_threshold),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = String.format("%.2f", threshold),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = threshold,
                    onValueChange = { newValue ->
                        threshold = newValue
                        onUpdateAssistant(assistant.copy(ragSimilarityThreshold = newValue))
                    },
                    valueRange = 0f..1f,
                    steps = 19,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        stringResource(R.string.assistant_memory_similarity_all),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        stringResource(R.string.assistant_memory_similarity_exact),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsolidationSettingsCard(
    assistant: Assistant,
    onUpdateAssistant: (Assistant) -> Unit,
    showSummarizerWarning: Boolean = false,
    onNavigateToSummarizerSettings: () -> Unit = {}
) {
    CollapseSpacingColumn(
        modifier = Modifier.clip(RoundedCornerShape(24.dp)),
        spacing = 4.dp,
    ) {
        ExpandableContent(visible = showSummarizerWarning) {
            SummarizerModelTipBanner(onClick = onNavigateToSummarizerSettings)
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        stringResource(R.string.assistant_memory_consolidation_delay_label),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(
                            R.string.assistant_memory_consolidation_delay_value,
                            assistant.consolidationDelayMinutes
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = stringResource(R.string.assistant_memory_consolidation_delay_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = assistant.consolidationDelayMinutes.toFloat(),
                    onValueChange = { onUpdateAssistant(assistant.copy(consolidationDelayMinutes = it.toInt())) },
                    valueRange = 0f..240f,
                    steps = 23,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        if (assistant.lastConsolidationTime > 0) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = AppShapes.ListItemLast,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val time = java.time.Instant.ofEpochMilli(assistant.lastConsolidationTime)
                        .atZone(java.time.ZoneId.systemDefault())
                        .toLocalDateTime()
                        .toLocalString()
                    Text(
                        text = stringResource(R.string.assistant_memory_last_run, time),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (assistant.lastConsolidationResult.isNotBlank()) {
                        Text(
                            text = assistant.lastConsolidationResult,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryStatisticsCard(
    assistant: Assistant,
    memories: List<AssistantMemory>,
    estimatedMemoryCapacity: Int,
    provenanceCounts: me.rerere.rikkahub.data.repository.ProvenanceCounts,
    onOpenProvenanceAudit: () -> Unit,
) {
    val coreMemories = memories.count { it.type == 0 }
    val episodicMemories = memories.count { it.type == 1 }
    val withEmbeddings = memories.count { it.hasEmbedding }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp)
    ) {
        CollapseSpacingColumn(
            modifier = Modifier.padding(16.dp),
            spacing = 12.dp,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.assistant_memory_statistics),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Only show Core/Episodic split when consolidation is enabled
                if (assistant.enableMemoryConsolidation) {
                    StatItem(
                        value = coreMemories.toString(),
                        label = stringResource(R.string.assistant_memory_core_memories),
                        color = MaterialTheme.colorScheme.primary
                    )
                    StatItem(
                        value = episodicMemories.toString(),
                        label = stringResource(R.string.assistant_memory_episodic_memories),
                        color = MaterialTheme.colorScheme.secondary
                    )
                } else {
                    StatItem(
                        value = memories.size.toString(),
                        label = stringResource(R.string.assistant_memory_total),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Show embeddings when RAG is enabled
                ExpandableContent(visible = assistant.useRagMemoryRetrieval) {
                    StatItem(
                        value = withEmbeddings.toString(),
                        label = stringResource(R.string.assistant_memory_embedded),
                        color = if (withEmbeddings < memories.size)
                            MaterialTheme.colorScheme.error
                        else
                            MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            ExpandableContent(visible = assistant.useRagMemoryRetrieval) {
                Text(
                    text = stringResource(
                        R.string.assistant_memory_estimated_capacity,
                        estimatedMemoryCapacity
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Surface(
                onClick = onOpenProvenanceAudit,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${provenanceCounts.withSourceCount} of ${provenanceCounts.totalCoreCount} memories have a source",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Audit memory provenance",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatItem(
    value: String,
    label: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ManageMemoriesSection(
    memories: List<AssistantMemory>,
    assistant: Assistant,
    onAddMemory: () -> Unit,
    onEditMemory: (AssistantMemory) -> Unit,
    onDeleteMemory: (AssistantMemory) -> Unit,
    memorySearchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    currentEmbeddingModelId: String,
    showMemoryTypes: Boolean,
    initialMemoryTab: Int? = null,
    scrollToMemoryId: Int? = null,
    onRegenerateEmbeddings: (() -> Unit)? = null,
    embeddingProgress: EmbeddingProgress? = null,
    needsEmbeddingRegeneration: Boolean = false
) {
    // Use initialMemoryTab if provided, otherwise default to 0
    var selectedTab by remember { mutableIntStateOf(initialMemoryTab ?: 0) }
    var sortOrder by remember { mutableStateOf(MemorySortOrder.NEWEST_FIRST) }
    var showSortMenu by remember { mutableStateOf(false) }
    val pageSize = 10
    var currentPage by remember { mutableIntStateOf(0) }
    var showJumpDialog by remember { mutableStateOf(false) }

    // Reset to first page when filtering or sorting changes
    LaunchedEffect(selectedTab, memorySearchQuery, sortOrder) {
        currentPage = 0
    }
    // Auto-select tab when navigating from context sources
    LaunchedEffect(initialMemoryTab) {
        if (initialMemoryTab != null) {
            selectedTab = initialMemoryTab
        }
    }

    // Auto-open memory editor when navigating from context sources
    LaunchedEffect(scrollToMemoryId, memories) {
        if (scrollToMemoryId != null && memories.isNotEmpty()) {
            val targetMemory = memories.find { it.id == scrollToMemoryId }
            if (targetMemory != null) {
                onEditMemory(targetMemory)
            }
        }
    }

    val coreMemories = memories.filter { it.type == 0 }
    val episodicMemories = memories.filter { it.type == 1 }

    // Filter and sort based on current settings
    val displayMemories = if (showMemoryTypes) {
        when (selectedTab) {
            0 -> coreMemories
            else -> episodicMemories
        }
    } else {
        memories
    }.filter { memory ->
        memorySearchQuery.isBlank() || memory.content.contains(memorySearchQuery, ignoreCase = true)
    }.let { list ->
        when (sortOrder) {
            MemorySortOrder.NEWEST_FIRST -> list.sortedByDescending { it.timestamp }
            MemorySortOrder.OLDEST_FIRST -> list.sortedBy { it.timestamp }
            MemorySortOrder.ALPHABETICAL -> list.sortedBy { it.content.lowercase() }
        }
    }

    // Auto-open memory editor and jump to page when navigating from context sources
    LaunchedEffect(scrollToMemoryId, displayMemories) {
        if (scrollToMemoryId != null && displayMemories.isNotEmpty()) {
            val targetIndex = displayMemories.indexOfFirst { it.id == scrollToMemoryId }
            if (targetIndex >= 0) {
                currentPage = targetIndex / pageSize
                val targetMemory = displayMemories[targetIndex]
                onEditMemory(targetMemory)
            }
        }
    }

    val totalItems = displayMemories.size
    val totalPages = (totalItems + pageSize - 1) / pageSize.coerceAtLeast(1)
    val validPage = if (totalPages > 0) currentPage.coerceIn(0, totalPages - 1) else 0
    val pageStart = validPage * pageSize
    val pageEnd = (pageStart + pageSize).coerceAtMost(totalItems)
    val pagedMemories = if (totalItems > 0 && pageStart < totalItems) {
        displayMemories.subList(pageStart, pageEnd)
    } else {
        emptyList()
    }

    CollapseSpacingColumn(spacing = 12.dp) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.assistant_page_manage_memory_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // Regenerate button
                if (onRegenerateEmbeddings != null && assistant.useRagMemoryRetrieval) {
                    IconButton(
                        onClick = { onRegenerateEmbeddings() },
                        enabled = embeddingProgress?.isRunning != true
                    ) {
                        if (embeddingProgress?.isRunning == true) {
                            val progress = embeddingProgress.current.toFloat() / embeddingProgress.total.coerceAtLeast(1)
                            CircularProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = if (needsEmbeddingRegeneration) MaterialTheme.colorScheme.primary else LocalContentColor.current
                            )
                        }
                    }
                }

                // Sort button
                Box {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(
                            Icons.Rounded.Sort,
                            contentDescription = stringResource(R.string.assistant_memory_sort)
                        )
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        MemorySortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = { Text(stringResource(order.displayNameRes)) },
                                onClick = {
                                    sortOrder = order
                                    showSortMenu = false
                                },
                                leadingIcon = {
                                    if (sortOrder == order) {
                                        Icon(Icons.Rounded.Checklist, null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            )
                        }
                    }
                }


                IconButton(onClick = onAddMemory) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.assistant_memory_add_memory)
                    )
                }
            }
        }

        // Category Tabs (only when consolidation is enabled)
        ExpandableContent(visible = showMemoryTypes) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                modifier = Modifier.clip(RoundedCornerShape(10.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(R.string.assistant_memory_tab_core, coreMemories.size)) },
                    icon = { Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringResource(R.string.assistant_memory_tab_episodic, episodicMemories.size)) },
                    icon = { Icon(Icons.Rounded.History, null, modifier = Modifier.size(18.dp)) }
                )
            }
        }

        // Search
        TextField(
            value = memorySearchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.assistant_memory_search_placeholder)) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = me.rerere.rikkahub.ui.theme.AppShapes.SearchField,
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )

        // Memory list with animation
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            pagedMemories.forEachIndexed { index, memory ->
                key(memory.id) {
                    val position = when {
                        pagedMemories.size == 1 -> "ONLY"
                        index == 0 -> "FIRST"
                        index == pagedMemories.size - 1 -> "LAST"
                        else -> "MIDDLE"
                    }
                    MemoryItem(
                        memory = memory,
                        onEditMemory = onEditMemory,
                        onDeleteMemory = onDeleteMemory,
                        useRagMemoryRetrieval = assistant.useRagMemoryRetrieval,
                        currentEmbeddingModelId = currentEmbeddingModelId,
                        showType = showMemoryTypes,
                        position = position
                    )
                }
            }

            if (displayMemories.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (memorySearchQuery.isBlank()) {
                            stringResource(R.string.assistant_memory_empty)
                        } else {
                            stringResource(R.string.assistant_memory_empty_search)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        }

        // Pagination controls
        if (totalPages > 1) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (validPage > 0) currentPage = validPage - 1
                        },
                        enabled = validPage > 0
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Previous Page"
                        )
                    }

                    Surface(
                        onClick = { showJumpDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Page ${validPage + 1} of $totalPages",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "(${pageStart + 1}–$pageEnd of $totalItems)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (validPage < totalPages - 1) currentPage = validPage + 1
                        },
                        enabled = validPage < totalPages - 1
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Next Page"
                        )
                    }
                }
            }
        }
    }

    if (showJumpDialog && totalPages > 1) {
        var targetPageText by remember { mutableStateOf((validPage + 1).toString()) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("Jump to Page") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter page (1–$totalPages):",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextField(
                        value = targetPageText,
                        onValueChange = { input ->
                            targetPageText = input.filter { it.isDigit() }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = targetPageText.toIntOrNull()
                        if (target != null && target in 1..totalPages) {
                            currentPage = target - 1
                        }
                        showJumpDialog = false
                    }
                ) {
                    Text("Go")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text(stringResource(R.string.assistant_page_cancel))
                }
            }
        )
    }
}

@Composable
private fun MemoryItem(
    memory: AssistantMemory,
    onEditMemory: (AssistantMemory) -> Unit,
    onDeleteMemory: (AssistantMemory) -> Unit,
    useRagMemoryRetrieval: Boolean = false,
    currentEmbeddingModelId: String = "",
    showType: Boolean = false,
    position: String = "MIDDLE"
) {
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val haptics = rememberPremiumHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
        label = "scale"
    )

    val topCorner by animateDpAsState(
        targetValue = when (position) {
            "ONLY", "FIRST" -> 24.dp
            else -> 10.dp
        },
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
        label = "topCorner"
    )
    val bottomCorner by animateDpAsState(
        targetValue = when (position) {
            "ONLY", "LAST" -> 24.dp
            else -> 10.dp
        },
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
        label = "bottomCorner"
    )

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(stringResource(R.string.assistant_page_delete)) },
            text = {
                Text(
                    text = stringResource(R.string.delete_memory_confirmation) + "\n\n\"${memory.content.take(100)}${if (memory.content.length > 100) "..." else ""}\""
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmation = false
                        onDeleteMemory(memory)
                    }
                ) {
                    Text(stringResource(R.string.assistant_page_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text(stringResource(R.string.assistant_page_cancel))
                }
            }
        )
    }

    Surface(
        onClick = { onEditMemory(memory) },
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(
            topStart = topCorner,
            topEnd = topCorner,
            bottomStart = bottomCorner,
            bottomEnd = bottomCorner
        ),
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Always show ID badge, plus type/embedding badges when needed
                val isModelMismatch = useRagMemoryRetrieval && memory.hasEmbedding &&
                    memory.embeddingModelId != null && memory.embeddingModelId != currentEmbeddingModelId
                val isMissingEmbedding = useRagMemoryRetrieval && !memory.hasEmbedding
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.extraSmall,
                    ) {
                        Text(
                            text = "#${memory.id}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (showType) {
                        Surface(
                            color = if (memory.type == 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = if (memory.type == 0) {
                                    stringResource(R.string.assistant_memory_type_core)
                                } else {
                                    stringResource(R.string.assistant_memory_type_episodic)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                color = if (memory.type == 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    
                    if (isMissingEmbedding) {
                        Surface(
                            color = MaterialTheme.colorScheme.error,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = stringResource(R.string.assistant_memory_no_embedding),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                color = MaterialTheme.colorScheme.onError
                            )
                        }
                    } else if (isModelMismatch) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiary,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = stringResource(R.string.assistant_memory_outdated_embedding),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                color = MaterialTheme.colorScheme.onTertiary
                            )
                        }
                    }
                }

                Text(
                    text = memory.content,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Only show delete for core memories (user-created)
            if (memory.type == 0) {
                IconButton(onClick = {
                    haptics.perform(HapticPattern.Pop)
                    showDeleteConfirmation = true
                }) {
                    Icon(Icons.Rounded.Delete, stringResource(R.string.assistant_page_delete))
                }
            }
        }
    }
}

@Composable
private fun MemoryDebugger(
    onTestRetrieval: (String) -> Unit,
    state: MemoryRetrievalDebugState,
) {
    val (query, setQuery) = remember { mutableStateOf("") }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp)
    ) {
        CollapseSpacingColumn(
            modifier = Modifier.padding(16.dp),
            spacing = 12.dp,
        ) {
            Text(
                text = stringResource(R.string.assistant_memory_test_retrieval_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = query,
                    onValueChange = setQuery,
                    placeholder = { Text(stringResource(R.string.assistant_memory_test_query_placeholder)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
                Button(
                    onClick = { onTestRetrieval(query) },
                    enabled = query.isNotBlank() && !state.isRunning,
                ) {
                    if (state.isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text(stringResource(R.string.assistant_memory_test))
                    }
                }
            }

            ExpandableContent(visible = state.hasRun) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.error?.let { error ->
                        Text(
                            text = "Retrieval failed: $error",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (!state.includesCore || !state.includesEpisodes) {
                        Text(
                            text = buildString {
                                append("This assistant excludes ")
                                append(
                                    when {
                                        !state.includesCore && !state.includesEpisodes -> "Core and Episodic memories"
                                        !state.includesCore -> "Core memories"
                                        else -> "Episodic memories"
                                    }
                                )
                                append(" from automatic recall.")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(
                        text = if (state.results.isEmpty()) {
                            "No candidates returned. ${state.currentEmbeddings}/${state.totalMemories} memories " +
                                "embedded with the selected model"
                        } else {
                            "${state.results.size} candidates before the live " +
                                "${String.format("%.2f", state.configuredThreshold)} cutoff"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    state.results.forEachIndexed { index, (memory, score) ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("#${index + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        stringResource(
                                            R.string.assistant_memory_score,
                                            String.format("%.4f", score)
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (score >= state.configuredThreshold) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        }
                                    )
                                }
                                Text(
                                    text = if (score >= state.configuredThreshold) {
                                        "Score meets live cutoff"
                                    } else {
                                        "Score below live cutoff"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (score >= state.configuredThreshold) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    },
                                )
                                Text(
                                    text = memory.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(vertical = 4.dp)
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
private fun MemorySummaryHeroCard(
    assistant: Assistant,
    memorySummary: MemorySummaryEntity?,
    onClick: () -> Unit,
) {
    val isDark = LocalDarkMode.current
    val parsedData = remember(memorySummary) {
        memorySummary?.summaryJson?.let { parseMemorySummaryJson(it) }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = if (isDark) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Memory Summary",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                val subtitle = when {
                    parsedData != null -> {
                        val sectionCount = parsedData.sections.size
                        val tokens = memorySummary?.tokenCount ?: 0
                        "$sectionCount sections • ~$tokens tokens"
                    }
                    assistant.enableMemorySummary -> "Tap to view and edit summary"
                    else -> "Compact baseline understanding of your profile"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun AssistantMediaHeroCard(
    assistant: Assistant,
    onClick: () -> Unit,
) {
    val isDark = LocalDarkMode.current
    val mediaRepo = koinInject<me.rerere.rikkahub.data.repository.AssistantMediaRepository>()
    val mediaFlow = remember(assistant.id) { mediaRepo.getMediaFlow(assistant.id.toString()) }
    val mediaList by mediaFlow.collectAsStateWithLifecycle()
    val countsSummary = remember(mediaList) {
        mediaRepo.getCountsSummary(assistant.id.toString())
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = if (isDark) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Movie,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Media & Watchlist",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = countsSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun MemorySummarySettingsCard(
    assistant: Assistant,
    onUpdateAssistant: (Assistant) -> Unit,
) {
    val isDark = LocalDarkMode.current
    Surface(
        color = if (isDark) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Token Budget Slider
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Token Budget",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${assistant.memorySummaryTokenBudget} tokens",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "Target token allocation for the synthesized baseline summary (200 - 10,000 tokens).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = assistant.memorySummaryTokenBudget.toFloat(),
                    onValueChange = {
                        onUpdateAssistant(
                            assistant.copy(memorySummaryTokenBudget = it.toInt().coerceIn(200, 10000))
                        )
                    },
                    valueRange = 200f..10000f,
                    steps = 48,
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 0.5.dp,
            )

            // Update Cadence Dropdown
            var cadenceMenuExpanded by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sync Frequency",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = when (assistant.memorySummaryCadence) {
                            MemorySummaryCadence.IMMEDIATE -> "Updates immediately when memory changes"
                            MemorySummaryCadence.DEBOUNCE_10M -> "Debounced 10 min after changes"
                            MemorySummaryCadence.HOURLY -> "Updated hourly"
                            MemorySummaryCadence.DAILY -> "Updated once daily"
                            MemorySummaryCadence.MANUAL -> "Only updated on demand"
                            else -> "Updates immediately when memory changes"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    Button(
                        onClick = { cadenceMenuExpanded = true },
                    ) {
                        Text(
                            when (assistant.memorySummaryCadence) {
                                MemorySummaryCadence.IMMEDIATE -> "Immediate"
                                MemorySummaryCadence.DEBOUNCE_10M -> "10 Minutes"
                                MemorySummaryCadence.HOURLY -> "Hourly"
                                MemorySummaryCadence.DAILY -> "Daily"
                                MemorySummaryCadence.MANUAL -> "Manual"
                                else -> "Immediate"
                            }
                        )
                    }
                    DropdownMenu(
                        expanded = cadenceMenuExpanded,
                        onDismissRequest = { cadenceMenuExpanded = false },
                    ) {
                        MemorySummaryCadence.entries.forEach { cadence ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when (cadence) {
                                            MemorySummaryCadence.IMMEDIATE -> "Immediate"
                                            MemorySummaryCadence.DEBOUNCE_10M -> "10 Minutes"
                                            MemorySummaryCadence.HOURLY -> "Hourly"
                                            MemorySummaryCadence.DAILY -> "Daily"
                                            MemorySummaryCadence.MANUAL -> "Manual only"
                                        }
                                    )
                                },
                                onClick = {
                                    cadenceMenuExpanded = false
                                    onUpdateAssistant(assistant.copy(memorySummaryCadence = cadence))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatEpochMsLocal(epochMs: Long): String {
    return java.time.Instant.ofEpochMilli(epochMs)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDateTime()
        .toLocalString()
}

private fun formatGapDuration(gapMs: Long): String {
    val totalHours = gapMs / (60L * 60L * 1000L)
    val days = totalHours / 24L
    val hours = totalHours % 24L
    return if (days > 0L) "${days}d ${hours}h" else "${hours}h"
}

private fun formatBucketCount(count: Int, total: Int): String {
    if (total <= 0) return count.toString()
    val pct = (count * 100.0 / total).toInt()
    return "$count ($pct%)"
}

@Composable
private fun ProvenanceBackfillCard(
    state: ProvenanceBackfillUiState,
    hasExistingSources: Boolean,
    onPreview: () -> Unit,
    onApply: () -> Unit,
    onRequestClearBackfill: () -> Unit,
) {
    val isDark = LocalDarkMode.current
    Surface(
        color = if (isDark) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Provenance Backfill",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Link memories missing a source to the nearest preceding message in this assistant's active conversations. Runs only when tapped.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onPreview,
                    enabled = !state.isBusy,
                    modifier = Modifier.weight(1f),
                ) {
                    if (state.isPreviewRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Preview")
                }
                Button(
                    onClick = onApply,
                    enabled = state.canApply,
                    modifier = Modifier.weight(1f),
                ) {
                    if (state.isApplying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Apply")
                }
            }

            if (hasExistingSources) {
                TextButton(
                    onClick = onRequestClearBackfill,
                    enabled = !state.isBusy,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("Clear backfill")
                }
            }

            state.clearedCount?.let { cleared ->
                Text(
                    text = "Cleared source links for $cleared memories. Tap Preview to audit before re-applying.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            state.error?.let { errorMsg ->
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            state.preview?.let { plan ->
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    thickness = 0.5.dp,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProvenanceMetricRow(
                        label = "A. Missing source (conversation_id IS NULL)",
                        value = plan.nullProvenanceCount.toString(),
                    )
                    ProvenanceMetricRow(
                        label = "B. Message timestamp range",
                        value = if (plan.oldestMessageMs != null && plan.newestMessageMs != null) {
                            "${formatEpochMsLocal(plan.oldestMessageMs)} — ${formatEpochMsLocal(plan.newestMessageMs)}"
                        } else {
                            "No messages"
                        },
                    )
                    ProvenanceMetricRow(
                        label = "C. Older than oldest message (would orphan)",
                        value = plan.olderThanOldestMessageCount.toString(),
                    )
                    ProvenanceMetricRow(
                        label = "D. Matches in shared-create_at import batch",
                        value = plan.sharedCreateAtMatchCount.toString(),
                    )
                    ProvenanceMetricRow(
                        label = "Would match / would orphan",
                        value = "${plan.matchedCount} matched • ${plan.orphanedCount} orphaned",
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    thickness = 0.5.dp,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val h = plan.gapHistogram
                    val totalMatched = plan.matchedCount
                    Text(
                        text = "Match gap histogram (memory created_at − message time)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    ProvenanceMetricRow("Within 1 minute", formatBucketCount(h.within1Minute, totalMatched))
                    ProvenanceMetricRow("Within 1 hour", formatBucketCount(h.within1Hour, totalMatched))
                    ProvenanceMetricRow("Within 6 hours", formatBucketCount(h.within6Hours, totalMatched))
                    ProvenanceMetricRow("Within 24 hours", formatBucketCount(h.within24Hours, totalMatched))
                    ProvenanceMetricRow("Over 24 hours", formatBucketCount(h.over24Hours, totalMatched))
                    val hoursOutCount = h.within6Hours + h.within24Hours + h.over24Hours
                    if (totalMatched > 0 && hoursOutCount * 5 >= totalMatched) {
                        Text(
                            text = "Warning: $hoursOutCount of $totalMatched matches land >1h before memory creation. Review before applying or clear a prior run.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                if (plan.staleMatches.isNotEmpty()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        thickness = 0.5.dp,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Matches >24h before memory creation (${plan.staleMatches.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            plan.staleMatches.forEach { match ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "#${match.memoryId} • ${formatGapDuration(match.gapMs)} gap • ${match.conversationTitle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Memory: ${formatEpochMsLocal(match.memoryCreatedAtMs)} → Msg: ${formatEpochMsLocal(match.messageTimestampMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (match.memoryPreview.isNotBlank()) {
                                            Text(
                                                text = match.memoryPreview,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Matches >24h before memory creation: 0",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            state.applyResult?.let { result ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Backfill applied: ${result.updatedCount} matched, ${result.orphanedCount} orphaned (${result.staleMatchCount} >24h gap, ${result.sharedCreateAtMatchCount} in shared-create_at batch).",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "Safe to re-run: only memories where conversation_id IS NULL are updated.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProvenanceMetricRow(
    label: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ProvenanceAuditDialog(
    provenanceCounts: me.rerere.rikkahub.data.repository.ProvenanceCounts,
    auditState: ProvenanceAuditUiState,
    isClearing: Boolean,
    onDismiss: () -> Unit,
    onRequestClearBackfill: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Provenance Audit") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "${provenanceCounts.withSourceCount} of ${provenanceCounts.totalCoreCount} memories have a recorded source.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                when {
                    auditState.isLoading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = "Auditing stored provenance...",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    auditState.error != null -> {
                        Text(
                            text = auditState.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    auditState.result != null -> {
                        val res = auditState.result
                        val h = res.gapHistogram
                        val bucketedTotal = h.within1Minute + h.within1Hour + h.within6Hours + h.within24Hours + h.over24Hours
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            thickness = 0.5.dp,
                        )
                        ProvenanceMetricRow(
                            label = "Status",
                            value = buildString {
                                append("${res.resolvedCount} live")
                                if (res.deletedSourceCount > 0) append(" • ${res.deletedSourceCount} deleted")
                                if (res.unresolvedCount > 0) append(" • ${res.unresolvedCount} unresolved")
                            },
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            thickness = 0.5.dp,
                        )
                        Text(
                            text = "Match gap histogram (memory created_at − message time)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (bucketedTotal == 0) {
                            Text(
                                text = "No resolved source timestamps to audit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            ProvenanceMetricRow("Within 1 minute", formatBucketCount(h.within1Minute, bucketedTotal))
                            ProvenanceMetricRow("Within 1 hour", formatBucketCount(h.within1Hour, bucketedTotal))
                            ProvenanceMetricRow("Within 6 hours", formatBucketCount(h.within6Hours, bucketedTotal))
                            ProvenanceMetricRow("Within 24 hours", formatBucketCount(h.within24Hours, bucketedTotal))
                            ProvenanceMetricRow("Over 24 hours", formatBucketCount(h.over24Hours, bucketedTotal))
                            val hoursOutCount = h.within6Hours + h.within24Hours + h.over24Hours
                            if (hoursOutCount * 5 >= bucketedTotal) {
                                Text(
                                    text = "Warning: $hoursOutCount of $bucketedTotal matches land >1h before memory creation. Consider clearing and re-running.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        if (res.staleMatches.isNotEmpty()) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                thickness = 0.5.dp,
                            )
                            Text(
                                text = "Matches >24h before memory creation (${res.staleMatches.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            res.staleMatches.forEach { match ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "#${match.memoryId} • ${formatGapDuration(match.gapMs)} gap • ${match.conversationTitle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Memory: ${formatEpochMsLocal(match.memoryCreatedAtMs)} → Msg: ${formatEpochMsLocal(match.messageTimestampMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (match.memoryPreview.isNotBlank()) {
                                            Text(
                                                text = match.memoryPreview,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        dismissButton = if (provenanceCounts.withSourceCount > 0) {
            {
                TextButton(
                    onClick = onRequestClearBackfill,
                    enabled = !isClearing,
                ) {
                    Text(
                        text = "Clear backfill",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        } else null,
    )
}
