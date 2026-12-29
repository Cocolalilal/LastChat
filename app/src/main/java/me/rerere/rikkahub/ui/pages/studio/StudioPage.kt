package me.rerere.rikkahub.ui.pages.studio

import android.content.Context
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.SecretKeyManager
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.datastore.getAssistantById
import me.rerere.rikkahub.data.db.entity.GenMediaEntity
import me.rerere.rikkahub.data.repository.BeatStatus
import me.rerere.rikkahub.data.repository.GenMediaRepository
import me.rerere.rikkahub.data.repository.StoryStudioRepository
import me.rerere.rikkahub.data.repository.StudioChecklistEntry
import me.rerere.rikkahub.data.repository.StudioFeedEntry
import me.rerere.rikkahub.data.repository.StudioHubItem
import me.rerere.rikkahub.data.repository.StudioHubRepository
import me.rerere.rikkahub.data.repository.StudioItemType
import me.rerere.rikkahub.data.repository.VoiceMemoItem
import me.rerere.rikkahub.data.repository.VoiceMemoRepository
import me.rerere.rikkahub.data.repository.VoicePlaybackManager
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.ImagePreviewDialog
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.pages.security.AppLockManager
import me.rerere.rikkahub.ui.pages.security.isOnStudioFamilyRoute
import me.rerere.rikkahub.ui.pages.security.AppLockOverlayGate
import me.rerere.rikkahub.ui.components.ui.LastChatDestructiveConfirmDialog
import me.rerere.rikkahub.ui.components.ui.ToastAction
import me.rerere.rikkahub.ui.components.ui.ToastType
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberAmoledDarkMode
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.modifier.lastChatBlurEffect
import me.rerere.rikkahub.ui.modifier.lastChatSoftEdgeBorder
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy
import me.rerere.rikkahub.ui.motion.rememberControlPressValue
import me.rerere.rikkahub.ui.theme.AppShapes
import me.rerere.rikkahub.ui.theme.LocalDarkMode
import me.rerere.rikkahub.utils.base64Encode
import me.rerere.rikkahub.utils.navigateToChatPage
import me.rerere.rikkahub.utils.writeClipboardText
import org.koin.compose.koinInject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class PendingStudioAction {
    SWITCH_ASSISTANT,
    MOVE_SELECTED,
    MOVE_ALL_UNASSIGNED,
}

private enum class StudioFilter(val label: String) {
    ALL("All"),
    NOTES("Notes"),
    TASKS("Tasks"),
    REMINDERS("Reminders"),
    VOICE_MEMOS("Voice Memos"),
    STORIES("Stories"),
    IMAGES("Images"),
    ARCHIVED("Archived"),
}

private fun resolveGenMediaFile(context: Context, rawPath: String): File {
    val direct = File(rawPath)
    return if (direct.isAbsolute && direct.exists()) direct else File(context.filesDir, rawPath)
}

private fun studioGreetingForHour(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Late night studio"
}

private fun buildStudioAskAiPrompt(item: StudioHubItem): String = buildString {
    val kind = item.type.name.lowercase().replace('_', ' ')
    appendLine("Let's talk about my Studio $kind:")
    if (item.title.isNotBlank()) {
        appendLine("Title: ${item.title}")
    }
    if (item.body.isNotBlank()) {
        appendLine()
        appendLine(item.body.trim())
    }
    if (item.checklist.isNotEmpty()) {
        appendLine()
        appendLine("Checklist:")
        item.checklist.forEach { entry ->
            appendLine("- [${if (entry.isChecked) "x" else " "}] ${entry.text}")
        }
    }
    if (item.tags.isNotEmpty()) {
        appendLine()
        appendLine("Tags: ${item.tags.joinToString(", ") { "#$it" }}")
    }
    if (item.reminderAtMillis != null) {
        val fmt = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault())
        appendLine("Reminder: ${fmt.format(Date(item.reminderAtMillis))}")
    }
    if (!item.sourceUrl.isNullOrBlank()) {
        appendLine("Source: ${item.sourceUrl}")
    }
}.trim()

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun StudioPage(
    initialItemId: String? = null,
) {
    val navController = LocalNavController.current
    val haptics = rememberPremiumHaptics()
    val toaster = LocalToaster.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalMotionPolicy.current.reduceMotion

    val studioRepo = koinInject<StudioHubRepository>()
    val storyRepo = koinInject<StoryStudioRepository>()
    val voiceRepo = koinInject<VoiceMemoRepository>()
    val genMediaRepo = koinInject<GenMediaRepository>()
    val playbackManager = koinInject<VoicePlaybackManager>()
    val settingsStore = koinInject<SettingsStore>()
    val providerManager = koinInject<ProviderManager>()
    val secretKeyManager = koinInject<SecretKeyManager>()

    val hubItems by studioRepo.itemsFlow.collectAsStateWithLifecycle()
    val stories by storyRepo.projectsFlow.collectAsStateWithLifecycle()
    val voiceMemos by voiceRepo.recordingsFlow.collectAsStateWithLifecycle()
    val isPlayingVoice by playbackManager.isPlaying.collectAsStateWithLifecycle()
    val currentVoiceFile by playbackManager.currentFile.collectAsStateWithLifecycle()
    val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle()

    val unlockedAssistantIds by AppLockManager.unlockedAssistantMediaIds.collectAsStateWithLifecycle()
    val securitySettings = settings.securitySettings
    var studioAssistantId by rememberSaveable {
        mutableStateOf(settings.assistantId.toString())
    }
    var viewingUnassigned by rememberSaveable { mutableStateOf(false) }
    var showAssistantSwitcher by remember { mutableStateOf(false) }
    var showMovePicker by remember { mutableStateOf(false) }
    var moveAllUnassignedMode by remember { mutableStateOf(false) }
    var singleMoveEntry by remember { mutableStateOf<StudioFeedEntry?>(null) }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMultiDeleteConfirm by remember { mutableStateOf(false) }
    var pendingLockTarget by remember { mutableStateOf<Pair<String, PendingStudioAction>?>(null) }
    val isSelectionMode = selectedKeys.isNotEmpty()

    LaunchedEffect(settings.assistants) {
        if (settings.assistants.isNotEmpty() && settings.assistants.none { it.id.toString() == studioAssistantId }) {
            studioAssistantId = (settings.getAssistantById(settings.assistantId) ?: settings.assistants.first()).id.toString()
        }
    }

    val activeAssistant = remember(settings.assistants, studioAssistantId) {
        settings.getAssistantById(studioAssistantId)
            ?: settings.getAssistantById(settings.assistantId)
            ?: settings.assistants.firstOrNull()
    }
    val activeAssistantId = activeAssistant?.id?.toString() ?: studioAssistantId
    val activeAssistantName = activeAssistant?.name?.trim()?.takeIf { it.isNotBlank() } ?: "Assistant"

    val resolvedEnhanceModel = remember(settings.studioEnhanceModelId, activeAssistant?.chatModelId, settings.chatModelId, settings.providers) {
        val targetId = settings.studioEnhanceModelId ?: activeAssistant?.chatModelId ?: settings.chatModelId
        settings.findModelById(targetId)
    }
    val enhanceModelName = remember(resolvedEnhanceModel, settings.studioEnhanceModelId) {
        val base = resolvedEnhanceModel?.displayName?.ifBlank { resolvedEnhanceModel.modelId }
            ?: "Default Chat Model"
        if (settings.studioEnhanceModelId == null) "$base (Chat default)" else base
    }

    var generatedImages by remember { mutableStateOf<List<GenMediaEntity>>(emptyList()) }
    var mediaRefreshTick by remember { mutableStateOf(0) }
    LaunchedEffect(mediaRefreshTick) {
        generatedImages = withContext(Dispatchers.IO) {
            runCatching { genMediaRepo.getAllMediaList() }.getOrDefault(emptyList())
        }
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(StudioFilter.ALL) }
    var isGridLayout by rememberSaveable { mutableStateOf(true) }
    var isFabMenuOpen by remember { mutableStateOf(false) }

    var editingItem by remember { mutableStateOf<StudioHubItem?>(null) }
    var quickActionItem by remember { mutableStateOf<StudioHubItem?>(null) }
    var quickActionImage by remember { mutableStateOf<GenMediaEntity?>(null) }
    var quickActionVoiceMemo by remember { mutableStateOf<VoiceMemoItem?>(null) }
    var quickActionStory by remember { mutableStateOf<me.rerere.rikkahub.data.repository.StoryProject?>(null) }
    var colorThemeItem by remember { mutableStateOf<StudioHubItem?>(null) }
    var itemToDelete by remember { mutableStateOf<StudioHubItem?>(null) }
    var genMediaToDelete by remember { mutableStateOf<GenMediaEntity?>(null) }
    var showAppearanceSettings by remember { mutableStateOf(false) }
    var zoomImages by remember { mutableStateOf<Pair<List<String>, String?>?>(null) }
    var handledInitialItem by remember(initialItemId) { mutableStateOf(false) }

    LaunchedEffect(initialItemId, hubItems) {
        if (!initialItemId.isNullOrBlank() && !handledInitialItem) {
            val found = hubItems.firstOrNull { it.id == initialItemId } ?: studioRepo.getItem(initialItemId)
            if (found != null) {
                editingItem = found
                handledInitialItem = true
            }
        }
    }

    val pickImageForNewNoteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val created = studioRepo.createItem(
                    type = StudioItemType.IMAGE_NOTE,
                    title = "",
                    body = "",
                    attachmentSources = listOf(uri.toString()),
                    colorToken = settings.studioAppearance.defaultNoteColorToken,
                    themeId = settings.studioAppearance.defaultNoteThemeId,
                    createdBy = "user",
                    assistantId = activeAssistantId,
                )
                editingItem = created
            }
        }
    }

    val studioAssistantIds = remember(settings.assistants) {
        settings.assistants.map { it.id.toString() }.toSet()
    }

    val assistantItemCounts = remember(hubItems, stories, voiceMemos, generatedImages, settings.assistants) {
        val counts = mutableMapOf<String, Int>()
        hubItems.filter { !it.isArchived }.forEach { item ->
            val owner = item.resolvedAssistantId(settings.assistants)
            if (owner != null) counts[owner] = (counts[owner] ?: 0) + 1
        }
        stories.forEach { s ->
            val owner = s.assistantId?.takeIf { it.isNotBlank() }
            if (owner != null) counts[owner] = (counts[owner] ?: 0) + 1
        }
        voiceMemos.forEach { m ->
            val owner = m.assistantId?.takeIf { it.isNotBlank() }
            if (owner != null) counts[owner] = (counts[owner] ?: 0) + 1
        }
        generatedImages.forEach { img ->
            val owner = img.assistantId?.takeIf { it.isNotBlank() }
            if (owner != null) counts[owner] = (counts[owner] ?: 0) + 1
        }
        counts
    }

    val unassignedHubItems = remember(hubItems, settings.assistants, studioAssistantIds) {
        hubItems.filter {
            val owner = it.resolvedAssistantId(settings.assistants)
            owner == null || owner !in studioAssistantIds
        }
    }
    val unassignedStories = remember(stories, studioAssistantIds) {
        stories.filter { it.assistantId.isNullOrBlank() || it.assistantId !in studioAssistantIds }
    }
    val unassignedVoiceMemos = remember(voiceMemos, studioAssistantIds) {
        voiceMemos.filter { it.assistantId.isNullOrBlank() || it.assistantId !in studioAssistantIds }
    }
    val unassignedImages = remember(generatedImages, studioAssistantIds) {
        generatedImages.filter { it.assistantId.isNullOrBlank() || it.assistantId !in studioAssistantIds }
    }
    val totalUnassignedCount = unassignedHubItems.size + unassignedStories.size + unassignedVoiceMemos.size + unassignedImages.size

    fun executeMoveEntries(keys: Set<String>, targetAssistantId: String, targetName: String) {
        if (keys.isEmpty()) return
        val hubIds = keys.filter { it.startsWith("hub:") }.map { it.removePrefix("hub:") }.toSet()
        val storyIds = keys.filter { it.startsWith("story:") }.map { it.removePrefix("story:") }.toSet()
        val voiceIds = keys.filter { it.startsWith("voice:") }.map { it.removePrefix("voice:") }.toSet()
        val imageIds = keys.filter { it.startsWith("image:") }.mapNotNull { it.removePrefix("image:").toIntOrNull() }
        scope.launch {
            var total = 0
            if (hubIds.isNotEmpty()) total += studioRepo.moveItemsToAssistant(hubIds, targetAssistantId)
            if (storyIds.isNotEmpty()) total += storyRepo.moveProjectsToAssistant(storyIds, targetAssistantId)
            if (voiceIds.isNotEmpty()) total += voiceRepo.moveRecordingsToAssistant(voiceIds, targetAssistantId)
            if (imageIds.isNotEmpty()) {
                genMediaRepo.moveMediaToAssistant(imageIds, targetAssistantId)
                mediaRefreshTick++
                total += imageIds.size
            }
            selectedKeys = emptySet()
            singleMoveEntry = null
            moveAllUnassignedMode = false
            showMovePicker = false
            if (viewingUnassigned && totalUnassignedCount - total <= 0) {
                viewingUnassigned = false
            }
            toaster.show(
                if (total == 1) "Moved 1 item to $targetName" else "Moved $total items to $targetName",
                type = ToastType.Success,
            )
        }
    }

    fun executeDeleteEntries(keys: Set<String>) {
        if (keys.isEmpty()) return
        val hubIds = keys.filter { it.startsWith("hub:") }.map { it.removePrefix("hub:") }.toSet()
        val storyIds = keys.filter { it.startsWith("story:") }.map { it.removePrefix("story:") }.toSet()
        val voiceIds = keys.filter { it.startsWith("voice:") }.map { it.removePrefix("voice:") }.toSet()
        val imageIds = keys.filter { it.startsWith("image:") }.mapNotNull { it.removePrefix("image:").toIntOrNull() }
        scope.launch {
            var total = 0
            hubIds.forEach { id ->
                runCatching { studioRepo.deleteItem(id) }
                total++
            }
            storyIds.forEach { id ->
                runCatching { storyRepo.deleteProject(id) }
                total++
            }
            if (voiceIds.isNotEmpty()) {
                voiceMemos.filter { it.id in voiceIds }.forEach { memo ->
                    runCatching { voiceRepo.deleteRecording(memo) }
                    total++
                }
            }
            if (imageIds.isNotEmpty()) {
                imageIds.forEach { id ->
                    runCatching { genMediaRepo.deleteMedia(id) }
                    total++
                }
                mediaRefreshTick++
            }
            selectedKeys = emptySet()
            showMultiDeleteConfirm = false
            toaster.show(
                if (total == 1) "Deleted 1 item" else "Deleted $total items",
                type = ToastType.Success,
            )
        }
    }

    fun executeMoveAllUnassigned(targetAssistantId: String, targetName: String) {
        val keys = buildSet {
            unassignedHubItems.forEach { add("hub:${it.id}") }
            unassignedStories.forEach { add("story:${it.id}") }
            unassignedVoiceMemos.forEach { add("voice:${it.id}") }
            unassignedImages.forEach { add("image:${it.id}") }
        }
        executeMoveEntries(keys, targetAssistantId, targetName)
    }

    fun requestMoveToAssistant(targetAssistantId: String, isBulkUnassigned: Boolean) {
        val target = settings.getAssistantById(targetAssistantId) ?: return
        val targetName = target.name.ifBlank { "Assistant" }
        val isLocked = securitySettings.isAssistantMediaLocked(targetAssistantId) &&
            targetAssistantId !in unlockedAssistantIds
        if (isLocked) {
            showMovePicker = false
            pendingLockTarget = targetAssistantId to if (isBulkUnassigned) {
                PendingStudioAction.MOVE_ALL_UNASSIGNED
            } else {
                PendingStudioAction.MOVE_SELECTED
            }
        } else {
            if (isBulkUnassigned) {
                executeMoveAllUnassigned(targetAssistantId, targetName)
            } else {
                val keys = singleMoveEntry?.let { setOf(it.stableKey) } ?: selectedKeys
                executeMoveEntries(keys, targetAssistantId, targetName)
            }
        }
    }

    fun requestSwitchToAssistant(targetAssistantId: String) {
        showAssistantSwitcher = false
        val isLocked = securitySettings.isAssistantMediaLocked(targetAssistantId) &&
            targetAssistantId !in unlockedAssistantIds
        if (isLocked) {
            if (studioAssistantId != targetAssistantId && securitySettings.isAssistantMediaLocked(studioAssistantId)) {
                AppLockManager.lockAssistantMedia(studioAssistantId)
            }
            pendingLockTarget = targetAssistantId to PendingStudioAction.SWITCH_ASSISTANT
        } else {
            if (studioAssistantId != targetAssistantId && securitySettings.isAssistantMediaLocked(studioAssistantId)) {
                AppLockManager.lockAssistantMedia(studioAssistantId)
            }
            viewingUnassigned = false
            selectedKeys = emptySet()
            studioAssistantId = targetAssistantId
        }
    }

    val scopedHubItems = remember(hubItems, activeAssistantId, viewingUnassigned, settings.assistants, studioAssistantIds) {
        if (viewingUnassigned) {
            unassignedHubItems
        } else {
            hubItems.filter { it.resolvedAssistantId(settings.assistants) == activeAssistantId }
        }
    }
    val scopedStories = remember(stories, activeAssistantId, viewingUnassigned, studioAssistantIds) {
        if (viewingUnassigned) {
            unassignedStories
        } else {
            stories.filter { it.assistantId == activeAssistantId }
        }
    }
    val scopedVoiceMemos = remember(voiceMemos, activeAssistantId, viewingUnassigned, studioAssistantIds) {
        if (viewingUnassigned) {
            unassignedVoiceMemos
        } else {
            voiceMemos.filter { it.assistantId == activeAssistantId }
        }
    }
    val scopedImages = remember(generatedImages, activeAssistantId, viewingUnassigned, studioAssistantIds) {
        if (viewingUnassigned) {
            unassignedImages
        } else {
            generatedImages.filter { it.assistantId == activeAssistantId }
        }
    }

    val showVoiceMemos = settings.studioAppearance.showVoiceMemosInHub
    val showStories = settings.studioAppearance.showStoriesInHub
    val showGeneratedImages = settings.studioAppearance.showGeneratedImagesInHub

    val visibleFilters = remember(showVoiceMemos, showStories, showGeneratedImages, scopedHubItems) {
        val hasImageNotes = scopedHubItems.any { !it.isArchived && it.attachmentPaths.isNotEmpty() }
        StudioFilter.entries.filter { filter ->
            when (filter) {
                StudioFilter.VOICE_MEMOS -> showVoiceMemos
                StudioFilter.STORIES -> showStories
                StudioFilter.IMAGES -> showGeneratedImages || hasImageNotes
                else -> true
            }
        }
    }
    LaunchedEffect(visibleFilters) {
        if (selectedFilter !in visibleFilters) {
            selectedFilter = StudioFilter.ALL
        }
    }

    val allEntries = remember(
        scopedHubItems,
        scopedStories,
        scopedVoiceMemos,
        scopedImages,
        showVoiceMemos,
        showStories,
        showGeneratedImages,
    ) {
        buildList<StudioFeedEntry> {
            scopedHubItems.forEach { add(StudioFeedEntry.HubItem(it)) }
            if (showVoiceMemos) {
                scopedVoiceMemos.forEach { add(StudioFeedEntry.VoiceMemo(it)) }
            }
            if (showStories) {
                scopedStories.forEach { add(StudioFeedEntry.Story(it)) }
            }
            if (showGeneratedImages) {
                scopedImages.forEach { add(StudioFeedEntry.GeneratedImage(it)) }
            }
        }
    }

    val filterCounts = remember(allEntries) {
        mapOf(
            StudioFilter.ALL to allEntries.count { it !is StudioFeedEntry.HubItem || !it.item.isArchived },
            StudioFilter.NOTES to allEntries.count {
                it is StudioFeedEntry.HubItem && !it.item.isArchived &&
                    (it.item.type == StudioItemType.NOTE || it.item.type == StudioItemType.IMAGE_NOTE)
            },
            StudioFilter.TASKS to allEntries.count {
                it is StudioFeedEntry.HubItem && !it.item.isArchived && it.item.type == StudioItemType.TASK_LIST
            },
            StudioFilter.REMINDERS to allEntries.count {
                it is StudioFeedEntry.HubItem && !it.item.isArchived &&
                    (it.item.type == StudioItemType.REMINDER || it.item.reminderAtMillis != null)
            },
            StudioFilter.VOICE_MEMOS to allEntries.count { it is StudioFeedEntry.VoiceMemo },
            StudioFilter.STORIES to allEntries.count { it is StudioFeedEntry.Story },
            StudioFilter.IMAGES to allEntries.count {
                it is StudioFeedEntry.GeneratedImage ||
                    (it is StudioFeedEntry.HubItem && !it.item.isArchived && it.item.attachmentPaths.isNotEmpty())
            },
            StudioFilter.ARCHIVED to allEntries.count { it is StudioFeedEntry.HubItem && it.item.isArchived },
        )
    }

    val filteredEntries = remember(allEntries, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allEntries.filter { entry ->
            val matchesFilter = when (selectedFilter) {
                StudioFilter.ALL -> entry !is StudioFeedEntry.HubItem || !entry.item.isArchived
                StudioFilter.NOTES -> entry is StudioFeedEntry.HubItem && !entry.item.isArchived &&
                    (entry.item.type == StudioItemType.NOTE || entry.item.type == StudioItemType.IMAGE_NOTE)
                StudioFilter.TASKS -> entry is StudioFeedEntry.HubItem && !entry.item.isArchived &&
                    entry.item.type == StudioItemType.TASK_LIST
                StudioFilter.REMINDERS -> entry is StudioFeedEntry.HubItem && !entry.item.isArchived &&
                    (entry.item.type == StudioItemType.REMINDER || entry.item.reminderAtMillis != null)
                StudioFilter.VOICE_MEMOS -> entry is StudioFeedEntry.VoiceMemo
                StudioFilter.STORIES -> entry is StudioFeedEntry.Story
                StudioFilter.IMAGES -> entry is StudioFeedEntry.GeneratedImage ||
                    (entry is StudioFeedEntry.HubItem && !entry.item.isArchived && entry.item.attachmentPaths.isNotEmpty())
                StudioFilter.ARCHIVED -> entry is StudioFeedEntry.HubItem && entry.item.isArchived
            }
            if (!matchesFilter) return@filter false
            if (q.isBlank()) return@filter true

            when (entry) {
                is StudioFeedEntry.HubItem -> {
                    val i = entry.item
                    i.title.lowercase().contains(q) ||
                        i.body.lowercase().contains(q) ||
                        i.briefSummary.lowercase().contains(q) ||
                        i.tags.any { it.lowercase().contains(q) } ||
                        i.checklist.any { it.text.lowercase().contains(q) } ||
                        i.createdByAssistantName?.lowercase()?.contains(q) == true
                }
                is StudioFeedEntry.VoiceMemo -> {
                    val m = entry.memo
                    m.title.lowercase().contains(q) ||
                        m.summary?.lowercase()?.contains(q) == true ||
                        m.transcript?.lowercase()?.contains(q) == true
                }
                is StudioFeedEntry.Story -> {
                    val p = entry.project
                    p.title.lowercase().contains(q) ||
                        p.premise.lowercase().contains(q) ||
                        p.genre.lowercase().contains(q) ||
                        p.tone.lowercase().contains(q)
                }
                is StudioFeedEntry.GeneratedImage -> {
                    entry.media.prompt.lowercase().contains(q)
                }
            }
        }.sortedWith(
            compareByDescending<StudioFeedEntry> { it.isPinned }
                .thenByDescending { it.updatedAt }
        )
    }

    val pinnedEntries = remember(filteredEntries) { filteredEntries.filter { it.isPinned } }
    val otherEntries = remember(filteredEntries) { filteredEntries.filterNot { it.isPinned } }

    val generatingStory = stories.firstOrNull { storyRepo.isProjectGenerating(it.id) }
    val activePlayingMemo = if (isPlayingVoice && currentVoiceFile != null) {
        voiceMemos.firstOrNull { it.audioFile == currentVoiceFile }
    } else null

    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = remember(currentHour) { studioGreetingForHour(currentHour) }
    val totalActiveCount = filterCounts[StudioFilter.ALL] ?: 0
    val pinnedTotalCount = remember(scopedHubItems) { scopedHubItems.count { !it.isArchived && it.isPinned } }

    fun launchAskAiForItem(item: StudioHubItem) {
        val promptText = buildStudioAskAiPrompt(item)
        val encodedPrompt = promptText.base64Encode()
        val fileUris = item.attachmentPaths.mapNotNull { path ->
            val file = File(path)
            if (file.exists()) runCatching { Uri.fromFile(file) }.getOrNull() else null
        }
        navigateToChatPage(
            navController = navController,
            initText = encodedPrompt,
            initFiles = fileUris,
        )
    }

    BackHandler(enabled = isSelectionMode && editingItem == null) {
        selectedKeys = emptySet()
    }
    BackHandler(enabled = isFabMenuOpen && editingItem == null) {
        isFabMenuOpen = false
    }

    val fabRotation by if (reduceMotion) {
        rememberUpdatedState(if (isFabMenuOpen) 45f else 0f)
    } else {
        animateFloatAsState(
            targetValue = if (isFabMenuOpen) 45f else 0f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "fab_rotation",
        )
    }

    DisposableEffect(activeAssistantId, securitySettings) {
        AppLockManager.onAssistantMediaEntered(activeAssistantId, securitySettings)
        onDispose {
            if (securitySettings.isAssistantMediaLocked(activeAssistantId) && !navController.isOnStudioFamilyRoute()) {
                val keepUntilSwitchOrClose = activeAssistantId in securitySettings.mediaLockOnlyOnSwitchOrCloseIds
                val force = !keepUntilSwitchOrClose && securitySettings.effectiveAssistantMediaTimeoutMinutes(activeAssistantId) <= 0
                AppLockManager.onAssistantMediaExited(activeAssistantId, securitySettings, forceRelock = force)
            }
        }
    }

    // Always render Assistant Switcher sheet BEFORE any lock overlay early-return
    if (showAssistantSwitcher) {
        StudioAssistantPickerSheet(
            title = "Switch Creative Studio",
            subtitle = "Each assistant has its own private studio",
            assistants = settings.assistants,
            selectedAssistantId = activeAssistantId,
            securitySettings = securitySettings,
            unlockedAssistantIds = unlockedAssistantIds,
            itemCounts = assistantItemCounts,
            includeUnassignedOption = true,
            unassignedCount = totalUnassignedCount,
            isUnassignedSelected = viewingUnassigned,
            onSelectUnassigned = {
                showAssistantSwitcher = false
                selectedKeys = emptySet()
                viewingUnassigned = true
            },
            onSelectAssistant = { assistant ->
                requestSwitchToAssistant(assistant.id.toString())
            },
            onDismiss = { showAssistantSwitcher = false },
        )
    }

    val pendingTarget = pendingLockTarget
    if (pendingTarget != null) {
        val (targetId, action) = pendingTarget
        val targetAssistant = settings.getAssistantById(targetId)
        val targetName = targetAssistant?.name?.ifBlank { "Assistant" } ?: "Assistant"
        val subtitleText = when (action) {
            PendingStudioAction.SWITCH_ASSISTANT -> "Unlock to open $targetName's Creative Studio"
            PendingStudioAction.MOVE_SELECTED -> "Unlock $targetName to move selected items here"
            PendingStudioAction.MOVE_ALL_UNASSIGNED -> "Unlock $targetName to move unassigned items here"
        }
        AppLockOverlayGate(
            securitySettings = securitySettings,
            credential = securitySettings.effectiveAssistantMediaCredential(targetId),
            title = targetName,
            subtitle = subtitleText,
            showCloseButton = true,
            onClose = { pendingLockTarget = null },
            onUnlocked = {
                AppLockManager.unlockAssistantMedia(targetId)
                pendingLockTarget = null
                when (action) {
                    PendingStudioAction.SWITCH_ASSISTANT -> {
                        if (studioAssistantId != targetId && securitySettings.isAssistantMediaLocked(studioAssistantId)) {
                            AppLockManager.onAssistantMediaExited(studioAssistantId, securitySettings, forceRelock = true)
                        }
                        viewingUnassigned = false
                        selectedKeys = emptySet()
                        studioAssistantId = targetId
                    }
                    PendingStudioAction.MOVE_SELECTED -> {
                        val keys = singleMoveEntry?.let { setOf(it.stableKey) } ?: selectedKeys
                        executeMoveEntries(keys, targetId, targetName)
                    }
                    PendingStudioAction.MOVE_ALL_UNASSIGNED -> {
                        executeMoveAllUnassigned(targetId, targetName)
                    }
                }
            },
            avatarContent = {
                UIAvatar(
                    name = targetName,
                    value = targetAssistant?.avatar ?: me.rerere.rikkahub.data.model.Avatar.Dummy,
                    modifier = Modifier.size(72.dp),
                )
            },
            bottomContent = {
                TextButton(onClick = {
                    pendingLockTarget = null
                    showAssistantSwitcher = true
                }) {
                    Text("Use another assistant")
                }
            },
        )
        return
    }

    if (!viewingUnassigned && securitySettings.isAssistantMediaLocked(activeAssistantId) && activeAssistantId !in unlockedAssistantIds) {
        AppLockOverlayGate(
            securitySettings = securitySettings,
            credential = securitySettings.effectiveAssistantMediaCredential(activeAssistantId),
            title = activeAssistantName,
            subtitle = "Unlock to open $activeAssistantName's Creative Studio",
            showCloseButton = true,
            onClose = { navController.popBackStack() },
            onUnlocked = { AppLockManager.unlockAssistantMedia(activeAssistantId) },
            avatarContent = {
                UIAvatar(
                    name = activeAssistantName,
                    value = activeAssistant?.avatar ?: me.rerere.rikkahub.data.model.Avatar.Dummy,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape),
                    onClick = if (settings.assistants.size > 1) {
                        { showAssistantSwitcher = true }
                    } else null,
                )
            },
            bottomContent = if (settings.assistants.size > 1) {
                {
                    TextButton(onClick = { showAssistantSwitcher = true }) {
                        Text("Use another assistant")
                    }
                }
            } else null,
        )
        return
    }

    val hubPalette = rememberStudioPalette(settings.studioAppearance.hubBackgroundColorToken)
    val animatedHubBg by animateColorAsState(
        targetValue = if (hubPalette.isCustomColored) hubPalette.container else MaterialTheme.colorScheme.background,
        animationSpec = tween(if (reduceMotion) 0 else 240),
        label = "studio_hub_bg",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(animatedHubBg),
    ) {
        StudioCanvasThemeBackdrop(
            themeId = settings.studioAppearance.hubThemeId,
            inkColor = hubPalette.onContainer,
            accentColor = hubPalette.accent,
            isCardPreview = false,
            modifier = Modifier.matchParentSize(),
        )
        Scaffold(
            containerColor = Color.Transparent,
        ) { _ ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Compact, warm editorial top bar (transforms into action bar during multi-select)
                    if (isSelectionMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            IconButton(
                                onClick = {
                                    haptics.perform(HapticPattern.Tick)
                                    selectedKeys = emptySet()
                                }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel selection")
                            }
                            Text(
                                text = "${selectedKeys.size} selected",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (hubPalette.isCustomColored) hubPalette.onContainer else MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    haptics.perform(HapticPattern.Selection)
                                    val allVisibleKeys = filteredEntries.map { it.stableKey }.toSet()
                                    selectedKeys = if (selectedKeys.size == allVisibleKeys.size && allVisibleKeys.isNotEmpty()) {
                                        emptySet()
                                    } else {
                                        allVisibleKeys
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.SelectAll, contentDescription = "Select all")
                            }
                            FilledTonalIconButton(
                                onClick = {
                                    haptics.perform(HapticPattern.Pop)
                                    showMultiDeleteConfirm = true
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.error,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete selected items",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Button(
                                onClick = {
                                    haptics.perform(HapticPattern.Pop)
                                    moveAllUnassignedMode = false
                                    singleMoveEntry = null
                                    showMovePicker = true
                                },
                                shape = StudioShapes.Pill,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DriveFileMove,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Move")
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            BackButton()

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                Text(
                                    text = if (viewingUnassigned) {
                                        "Unassigned items"
                                    } else if (settings.studioAppearance.showGreetingHeader) {
                                        greeting
                                    } else {
                                        "Studio"
                                    },
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.3).sp,
                                    ),
                                    color = if (hubPalette.isCustomColored) hubPalette.onContainer else MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val subtitle = buildString {
                                    if (!viewingUnassigned) {
                                        append(activeAssistantName)
                                        append(" · ")
                                    }
                                    append(if (totalActiveCount == 1) "1 item" else "$totalActiveCount items")
                                    if (pinnedTotalCount > 0) append(" · $pinnedTotalCount pinned")
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (hubPalette.isCustomColored) hubPalette.onContainerMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        haptics.perform(HapticPattern.Selection)
                                        showAssistantSwitcher = true
                                    },
                            ) {
                                UIAvatar(
                                    name = activeAssistantName,
                                    value = activeAssistant?.avatar ?: me.rerere.rikkahub.data.model.Avatar.Dummy,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    onClick = null,
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                onClick = {
                                    haptics.perform(HapticPattern.Selection)
                                    showAppearanceSettings = true
                                },
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Studio customization",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                onClick = {
                                    haptics.perform(HapticPattern.Selection)
                                    navController.navigate(Screen.Library)
                                },
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Collections,
                                        contentDescription = "Creations Library",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Keep-inspired search bar + grid/list toggle
                    val searchSurface = MaterialTheme.colorScheme.surfaceContainerHigh
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = searchSurface,
                        border = lastChatSoftEdgeBorder(searchSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search notes, tasks, memos, stories...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        haptics.perform(HapticPattern.Tick)
                                        searchQuery = ""
                                    },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    haptics.perform(HapticPattern.Selection)
                                    isGridLayout = !isGridLayout
                                },
                                modifier = Modifier.size(36.dp),
                            ) {
                                AnimatedContent(
                                    targetState = isGridLayout,
                                    transitionSpec = {
                                        fadeIn(tween(if (reduceMotion) 0 else 140)) togetherWith
                                            fadeOut(tween(if (reduceMotion) 0 else 120))
                                    },
                                    label = "layout_toggle_icon",
                                ) { grid ->
                                    Icon(
                                        imageVector = if (grid) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                        contentDescription = if (grid) "Switch to list view" else "Switch to grid view",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Horizontal Filter Rail
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(visibleFilters, key = { it.name }) { filter ->
                            val count = filterCounts[filter] ?: 0
                            val selected = selectedFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptics.perform(HapticPattern.Selection)
                                    selectedFilter = filter
                                },
                                label = {
                                    Text(
                                        text = if (count > 0) "${filter.label} · $count" else filter.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                            )
                        }
                    }

                    // Unassigned / Legacy items migration banner
                    AnimatedVisibility(
                        visible = totalUnassignedCount > 0 && !isSelectionMode,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DriveFileMove,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (totalUnassignedCount == 1) {
                                        "1 unassigned item"
                                    } else {
                                        "$totalUnassignedCount unassigned items"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                if (!viewingUnassigned) {
                                    TextButton(
                                        onClick = {
                                            haptics.perform(HapticPattern.Selection)
                                            viewingUnassigned = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    ) {
                                        Text("View")
                                    }
                                } else {
                                    TextButton(
                                        onClick = {
                                            haptics.perform(HapticPattern.Selection)
                                            viewingUnassigned = false
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    ) {
                                        Text("Back")
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        haptics.perform(HapticPattern.Pop)
                                        moveAllUnassignedMode = true
                                        singleMoveEntry = null
                                        showMovePicker = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                ) {
                                    Text("Move all")
                                }
                            }
                        }
                    }

                    // Conditional Live Active Banner
                    AnimatedVisibility(
                        visible = generatingStory != null || activePlayingMemo != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            generatingStory?.let { story ->
                                LiveActiveStudioBanner(
                                    title = "Writing: ${story.title}",
                                    subtitle = "Beat ${story.currentBeatIndex + 1} · ${story.totalWords} words",
                                    actionLabel = "View",
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    onClick = {
                                        haptics.perform(HapticPattern.Tick)
                                        navController.navigate(Screen.StoryStudio(storyId = story.id))
                                    },
                                )
                            }
                            activePlayingMemo?.let { memo ->
                                LiveActiveStudioBanner(
                                    title = "Playing: ${memo.title}",
                                    subtitle = formatDuration(memo.durationMs),
                                    actionLabel = "Pause",
                                    icon = Icons.Rounded.Pause,
                                    onClick = {
                                        haptics.perform(HapticPattern.Tick)
                                        playbackManager.pause()
                                    },
                                )
                            }
                        }
                    }

                    // Feed body
                    if (filteredEntries.isEmpty()) {
                        StudioEmptyState(
                            filter = selectedFilter,
                            hasQuery = searchQuery.isNotBlank(),
                            onCreateNote = {
                                haptics.perform(HapticPattern.Pop)
                                editingItem = StudioHubItem(
                                    type = StudioItemType.NOTE,
                                    colorToken = settings.studioAppearance.defaultNoteColorToken,
                                    themeId = settings.studioAppearance.defaultNoteThemeId,
                                    assistantId = activeAssistantId,
                                )
                            },
                            onCreateChecklist = {
                                haptics.perform(HapticPattern.Pop)
                                editingItem = StudioHubItem(
                                    type = StudioItemType.TASK_LIST,
                                    checklist = listOf(StudioChecklistEntry(text = "")),
                                    colorToken = settings.studioAppearance.defaultNoteColorToken,
                                    themeId = settings.studioAppearance.defaultNoteThemeId,
                                    assistantId = activeAssistantId,
                                )
                            },
                        )
                    } else {
                        AnimatedContent(
                            targetState = isGridLayout,
                            transitionSpec = {
                                fadeIn(tween(if (reduceMotion) 0 else 180)) togetherWith
                                    fadeOut(tween(if (reduceMotion) 0 else 140))
                            },
                            label = "feed_layout_mode",
                            modifier = Modifier.weight(1f),
                        ) { grid ->
                            if (grid) {
                                LazyVerticalStaggeredGrid(
                                    columns = StaggeredGridCells.Fixed(2),
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                                    verticalItemSpacing = 12.dp,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    if (pinnedEntries.isNotEmpty()) {
                                        item(span = StaggeredGridItemSpan.FullLine, key = "header_pinned") {
                                            FeedSectionHeader("Pinned")
                                        }
                                        staggeredItems(pinnedEntries, key = { it.stableKey }) { entry ->
                                            val isSelectedEntry = entry.stableKey in selectedKeys
                                            Box(
                                                modifier = (if (reduceMotion) Modifier else Modifier.animateItem())
                                                    .fillMaxWidth()
                                                    .then(
                                                        if (isSelectedEntry) {
                                                            Modifier.border(2.dp, MaterialTheme.colorScheme.primary, AppShapes.CardSmall)
                                                        } else Modifier
                                                    ),
                                            ) {
                                                StudioFeedCard(
                                                    entry = entry,
                                                    settings = settings,
                                                    isPlayingVoice = isPlayingVoice,
                                                    currentVoiceFile = currentVoiceFile,
                                                    onOpenHubItem = {
                                                        if (isSelectionMode) {
                                                            haptics.perform(HapticPattern.Selection)
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else editingItem = it
                                                    },
                                                    onLongPressHubItem = {
                                                        if (isSelectionMode) {
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else quickActionItem = it
                                                    },
                                                    onToggleChecklist = { itemId, entryId ->
                                                        haptics.perform(HapticPattern.Tick)
                                                        scope.launch { studioRepo.toggleChecklistEntry(itemId, entryId) }
                                                    },
                                                    onToggleComplete = { itemId ->
                                                        haptics.perform(HapticPattern.Tick)
                                                        scope.launch { studioRepo.toggleCompleted(itemId) }
                                                    },
                                                    onPlayPauseVoice = { memo ->
                                                        haptics.perform(HapticPattern.Tick)
                                                        if (isPlayingVoice && currentVoiceFile == memo.audioFile) {
                                                            playbackManager.pause()
                                                        } else {
                                                            playbackManager.play(memo.audioFile)
                                                        }
                                                    },
                                                    onOpenVoiceMemos = {
                                                        if (isSelectionMode) {
                                                            haptics.perform(HapticPattern.Selection)
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else navController.navigate(Screen.VoiceMemos)
                                                    },
                                                    onLongPressVoiceMemo = { memo ->
                                                        if (isSelectionMode) {
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else quickActionVoiceMemo = memo
                                                    },
                                                    onOpenStory = { storyId ->
                                                        if (isSelectionMode) {
                                                            haptics.perform(HapticPattern.Selection)
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else navController.navigate(Screen.StoryStudio(storyId = storyId))
                                                    },
                                                    onLongPressStory = { story ->
                                                        if (isSelectionMode) {
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else quickActionStory = story
                                                    },
                                                    onZoomImages = { urls, caption -> zoomImages = urls to caption },
                                                    onLongPressGeneratedImage = { media ->
                                                        if (isSelectionMode) {
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else {
                                                            quickActionImage = media
                                                        }
                                                    },
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                                if (isSelectionMode) {
                                                    Box(
                                                        modifier = Modifier
                                                            .matchParentSize()
                                                            .clip(AppShapes.CardSmall)
                                                            .background(
                                                                if (isSelectedEntry) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent
                                                            )
                                                            .clickable {
                                                                haptics.perform(HapticPattern.Selection)
                                                                selectedKeys = if (isSelectedEntry) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                            },
                                                    ) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = if (isSelectedEntry) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f),
                                                            border = BorderStroke(1.5.dp, if (isSelectedEntry) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .padding(8.dp)
                                                                .size(24.dp),
                                                        ) {
                                                            if (isSelectedEntry) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = "Selected",
                                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                                    modifier = Modifier.padding(4.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (otherEntries.isNotEmpty()) {
                                            item(span = StaggeredGridItemSpan.FullLine, key = "header_others") {
                                                FeedSectionHeader("Others")
                                            }
                                        }
                                    }
                                    staggeredItems(otherEntries, key = { it.stableKey }) { entry ->
                                        val isSelectedEntry = entry.stableKey in selectedKeys
                                        Box(
                                            modifier = (if (reduceMotion) Modifier else Modifier.animateItem())
                                                .fillMaxWidth()
                                                .then(
                                                    if (isSelectedEntry) {
                                                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, AppShapes.CardSmall)
                                                    } else Modifier
                                                ),
                                        ) {
                                            StudioFeedCard(
                                                entry = entry,
                                                settings = settings,
                                                isPlayingVoice = isPlayingVoice,
                                                currentVoiceFile = currentVoiceFile,
                                                onOpenHubItem = {
                                                    if (isSelectionMode) {
                                                        haptics.perform(HapticPattern.Selection)
                                                        selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                    } else editingItem = it
                                                },
                                                onLongPressHubItem = {
                                                    if (isSelectionMode) {
                                                        selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                    } else quickActionItem = it
                                                },
                                                onToggleChecklist = { itemId, entryId ->
                                                    haptics.perform(HapticPattern.Tick)
                                                    scope.launch { studioRepo.toggleChecklistEntry(itemId, entryId) }
                                                },
                                                onToggleComplete = { itemId ->
                                                    haptics.perform(HapticPattern.Tick)
                                                    scope.launch { studioRepo.toggleCompleted(itemId) }
                                                },
                                                onPlayPauseVoice = { memo ->
                                                    haptics.perform(HapticPattern.Tick)
                                                    if (isPlayingVoice && currentVoiceFile == memo.audioFile) {
                                                        playbackManager.pause()
                                                    } else {
                                                        playbackManager.play(memo.audioFile)
                                                    }
                                                },
                                                onOpenVoiceMemos = {
                                                        if (isSelectionMode) {
                                                            haptics.perform(HapticPattern.Selection)
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else navController.navigate(Screen.VoiceMemos)
                                                    },
                                                    onLongPressVoiceMemo = { memo ->
                                                        if (isSelectionMode) {
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else quickActionVoiceMemo = memo
                                                    },
                                                onOpenStory = { storyId ->
                                                        if (isSelectionMode) {
                                                            haptics.perform(HapticPattern.Selection)
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else navController.navigate(Screen.StoryStudio(storyId = storyId))
                                                    },
                                                    onLongPressStory = { story ->
                                                        if (isSelectionMode) {
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else quickActionStory = story
                                                    },
                                                onZoomImages = { urls, caption -> zoomImages = urls to caption },
                                                onLongPressGeneratedImage = { media ->
                                                        if (isSelectionMode) {
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else {
                                                            quickActionImage = media
                                                        }
                                                    },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            if (isSelectionMode) {
                                                Box(
                                                    modifier = Modifier
                                                        .matchParentSize()
                                                        .clip(AppShapes.CardSmall)
                                                        .background(
                                                            if (isSelectedEntry) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent
                                                        )
                                                        .clickable {
                                                            haptics.perform(HapticPattern.Selection)
                                                            selectedKeys = if (isSelectedEntry) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        },
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (isSelectedEntry) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f),
                                                        border = BorderStroke(1.5.dp, if (isSelectedEntry) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(8.dp)
                                                            .size(24.dp),
                                                    ) {
                                                        if (isSelectedEntry) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = "Selected",
                                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                                modifier = Modifier.padding(4.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    if (pinnedEntries.isNotEmpty()) {
                                        item(key = "list_header_pinned") { FeedSectionHeader("Pinned") }
                                        items(pinnedEntries, key = { it.stableKey }) { entry ->
                                            val isSelectedEntry = entry.stableKey in selectedKeys
                                            Box(
                                                modifier = (if (reduceMotion) Modifier else Modifier.animateItem())
                                                    .fillMaxWidth()
                                                    .then(
                                                        if (isSelectedEntry) {
                                                            Modifier.border(2.dp, MaterialTheme.colorScheme.primary, AppShapes.CardSmall)
                                                        } else Modifier
                                                    ),
                                            ) {
                                                StudioFeedCard(
                                                    entry = entry,
                                                    settings = settings,
                                                    isPlayingVoice = isPlayingVoice,
                                                    currentVoiceFile = currentVoiceFile,
                                                    onOpenHubItem = {
                                                        if (isSelectionMode) {
                                                            haptics.perform(HapticPattern.Selection)
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else editingItem = it
                                                    },
                                                    onLongPressHubItem = {
                                                        if (isSelectionMode) {
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else quickActionItem = it
                                                    },
                                                    onToggleChecklist = { itemId, entryId ->
                                                        haptics.perform(HapticPattern.Tick)
                                                        scope.launch { studioRepo.toggleChecklistEntry(itemId, entryId) }
                                                    },
                                                    onToggleComplete = { itemId ->
                                                        haptics.perform(HapticPattern.Tick)
                                                        scope.launch { studioRepo.toggleCompleted(itemId) }
                                                    },
                                                    onPlayPauseVoice = { memo ->
                                                        haptics.perform(HapticPattern.Tick)
                                                        if (isPlayingVoice && currentVoiceFile == memo.audioFile) {
                                                            playbackManager.pause()
                                                        } else {
                                                            playbackManager.play(memo.audioFile)
                                                        }
                                                    },
                                                    onOpenVoiceMemos = {
                                                        if (isSelectionMode) {
                                                            haptics.perform(HapticPattern.Selection)
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else navController.navigate(Screen.VoiceMemos)
                                                    },
                                                    onLongPressVoiceMemo = { memo ->
                                                        if (isSelectionMode) {
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else quickActionVoiceMemo = memo
                                                    },
                                                    onOpenStory = { storyId ->
                                                        if (isSelectionMode) {
                                                            haptics.perform(HapticPattern.Selection)
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else navController.navigate(Screen.StoryStudio(storyId = storyId))
                                                    },
                                                    onLongPressStory = { story ->
                                                        if (isSelectionMode) {
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else quickActionStory = story
                                                    },
                                                    onZoomImages = { urls, caption -> zoomImages = urls to caption },
                                                    onLongPressGeneratedImage = { media ->
                                                        if (isSelectionMode) {
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else {
                                                            quickActionImage = media
                                                        }
                                                    },
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                                if (isSelectionMode) {
                                                    Box(
                                                        modifier = Modifier
                                                            .matchParentSize()
                                                            .clip(AppShapes.CardSmall)
                                                            .background(
                                                                if (isSelectedEntry) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent
                                                            )
                                                            .clickable {
                                                                haptics.perform(HapticPattern.Selection)
                                                                selectedKeys = if (isSelectedEntry) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                            },
                                                    ) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = if (isSelectedEntry) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f),
                                                            border = BorderStroke(1.5.dp, if (isSelectedEntry) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .padding(8.dp)
                                                                .size(24.dp),
                                                        ) {
                                                            if (isSelectedEntry) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = "Selected",
                                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                                    modifier = Modifier.padding(4.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (otherEntries.isNotEmpty()) {
                                            item(key = "list_header_others") { FeedSectionHeader("Others") }
                                        }
                                    }
                                    items(otherEntries, key = { it.stableKey }) { entry ->
                                        val isSelectedEntry = entry.stableKey in selectedKeys
                                        Box(
                                            modifier = (if (reduceMotion) Modifier else Modifier.animateItem())
                                                .fillMaxWidth()
                                                .then(
                                                    if (isSelectedEntry) {
                                                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, AppShapes.CardSmall)
                                                    } else Modifier
                                                ),
                                        ) {
                                            StudioFeedCard(
                                                entry = entry,
                                                settings = settings,
                                                isPlayingVoice = isPlayingVoice,
                                                currentVoiceFile = currentVoiceFile,
                                                onOpenHubItem = {
                                                    if (isSelectionMode) {
                                                        haptics.perform(HapticPattern.Selection)
                                                        selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                    } else editingItem = it
                                                },
                                                onLongPressHubItem = {
                                                    if (isSelectionMode) {
                                                        selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                    } else quickActionItem = it
                                                },
                                                onToggleChecklist = { itemId, entryId ->
                                                    haptics.perform(HapticPattern.Tick)
                                                    scope.launch { studioRepo.toggleChecklistEntry(itemId, entryId) }
                                                },
                                                onToggleComplete = { itemId ->
                                                    haptics.perform(HapticPattern.Tick)
                                                    scope.launch { studioRepo.toggleCompleted(itemId) }
                                                },
                                                onPlayPauseVoice = { memo ->
                                                    haptics.perform(HapticPattern.Tick)
                                                    if (isPlayingVoice && currentVoiceFile == memo.audioFile) {
                                                        playbackManager.pause()
                                                    } else {
                                                        playbackManager.play(memo.audioFile)
                                                    }
                                                },
                                                onOpenVoiceMemos = {
                                                        if (isSelectionMode) {
                                                            haptics.perform(HapticPattern.Selection)
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else navController.navigate(Screen.VoiceMemos)
                                                    },
                                                    onLongPressVoiceMemo = { memo ->
                                                        if (isSelectionMode) {
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else quickActionVoiceMemo = memo
                                                    },
                                                onOpenStory = { storyId ->
                                                        if (isSelectionMode) {
                                                            haptics.perform(HapticPattern.Selection)
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else navController.navigate(Screen.StoryStudio(storyId = storyId))
                                                    },
                                                    onLongPressStory = { story ->
                                                        if (isSelectionMode) {
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else quickActionStory = story
                                                    },
                                                onZoomImages = { urls, caption -> zoomImages = urls to caption },
                                                onLongPressGeneratedImage = { media ->
                                                        if (isSelectionMode) {
                                                            selectedKeys = if (entry.stableKey in selectedKeys) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        } else {
                                                            quickActionImage = media
                                                        }
                                                    },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            if (isSelectionMode) {
                                                Box(
                                                    modifier = Modifier
                                                        .matchParentSize()
                                                        .clip(AppShapes.CardSmall)
                                                        .background(
                                                            if (isSelectedEntry) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent
                                                        )
                                                        .clickable {
                                                            haptics.perform(HapticPattern.Selection)
                                                            selectedKeys = if (isSelectedEntry) selectedKeys - entry.stableKey else selectedKeys + entry.stableKey
                                                        },
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (isSelectedEntry) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f),
                                                        border = BorderStroke(1.5.dp, if (isSelectedEntry) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(8.dp)
                                                            .size(24.dp),
                                                    ) {
                                                        if (isSelectedEntry) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = "Selected",
                                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                                modifier = Modifier.padding(4.dp),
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

                // Translucent scrim when Morphing FAB Menu is open
                AnimatedVisibility(
                    visible = isFabMenuOpen,
                    enter = fadeIn(tween(if (reduceMotion) 60 else 180)),
                    exit = fadeOut(tween(if (reduceMotion) 60 else 140)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.36f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { isFabMenuOpen = false },
                            )
                    )
                }

                // Floating Morphing FAB + Creation Menu Card
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 18.dp, bottom = 18.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AnimatedVisibility(
                        visible = isFabMenuOpen,
                        enter = if (reduceMotion) {
                            fadeIn(tween(80))
                        } else {
                            scaleIn(
                                initialScale = 0.88f,
                                transformOrigin = TransformOrigin(1f, 1f),
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                            ) + fadeIn(tween(160))
                        },
                        exit = if (reduceMotion) {
                            fadeOut(tween(70))
                        } else {
                            scaleOut(
                                targetScale = 0.90f,
                                transformOrigin = TransformOrigin(1f, 1f),
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
                            ) + fadeOut(tween(120))
                        },
                    ) {
                        val menuBg = MaterialTheme.colorScheme.surfaceContainerHigh
                        Surface(
                            shape = AppShapes.CardLarge,
                            color = menuBg,
                            border = lastChatSoftEdgeBorder(menuBg),
                            tonalElevation = 8.dp,
                            modifier = Modifier
                                .widthIn(min = 232.dp, max = 272.dp)
                                .lastChatBlurEffect(menuBg, AppShapes.CardLarge),
                        ) {
                            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                FabMenuActionRow(
                                    icon = Icons.Rounded.EditNote,
                                    label = "Note",
                                    onClick = {
                                        haptics.perform(HapticPattern.Pop)
                                        isFabMenuOpen = false
                                        editingItem = StudioHubItem(
                                            type = StudioItemType.NOTE,
                                            colorToken = settings.studioAppearance.defaultNoteColorToken,
                                            themeId = settings.studioAppearance.defaultNoteThemeId,
                                            assistantId = activeAssistantId,
                                        )
                                    },
                                )
                                FabMenuActionRow(
                                    icon = Icons.Rounded.Checklist,
                                    label = "Checklist",
                                    onClick = {
                                        haptics.perform(HapticPattern.Pop)
                                        isFabMenuOpen = false
                                        editingItem = StudioHubItem(
                                            type = StudioItemType.TASK_LIST,
                                            checklist = listOf(StudioChecklistEntry(text = "")),
                                            colorToken = settings.studioAppearance.defaultNoteColorToken,
                                            themeId = settings.studioAppearance.defaultNoteThemeId,
                                            assistantId = activeAssistantId,
                                        )
                                    },
                                )
                                FabMenuActionRow(
                                    icon = Icons.Rounded.AlarmAdd,
                                    label = "Reminder",
                                    onClick = {
                                        haptics.perform(HapticPattern.Pop)
                                        isFabMenuOpen = false
                                        editingItem = StudioHubItem(
                                            type = StudioItemType.REMINDER,
                                            reminderAtMillis = System.currentTimeMillis() + 3_600_000L,
                                            colorToken = settings.studioAppearance.defaultNoteColorToken,
                                            themeId = settings.studioAppearance.defaultNoteThemeId,
                                            assistantId = activeAssistantId,
                                        )
                                    },
                                )
                                FabMenuActionRow(
                                    icon = Icons.Rounded.AddPhotoAlternate,
                                    label = "Image Note",
                                    onClick = {
                                        haptics.perform(HapticPattern.Pop)
                                        isFabMenuOpen = false
                                        pickImageForNewNoteLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                )
                                FabMenuActionRow(
                                    icon = Icons.Rounded.Mic,
                                    label = "Voice Memo",
                                    onClick = {
                                        haptics.perform(HapticPattern.Pop)
                                        isFabMenuOpen = false
                                        navController.navigate(Screen.VoiceMemos)
                                    },
                                )
                                FabMenuActionRow(
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    label = "New Story",
                                    onClick = {
                                        haptics.perform(HapticPattern.Pop)
                                        isFabMenuOpen = false
                                        navController.navigate(Screen.StoryStudio())
                                    },
                                )
                                FabMenuActionRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    label = "Generate Image",
                                    onClick = {
                                        haptics.perform(HapticPattern.Pop)
                                        isFabMenuOpen = false
                                        navController.navigate(Screen.ImageGen)
                                    },
                                )
                            }
                        }
                    }

                    FloatingActionButton(
                        onClick = {
                            haptics.perform(HapticPattern.Pop)
                            isFabMenuOpen = !isFabMenuOpen
                        },
                        shape = if (isFabMenuOpen) CircleShape else AppShapes.CardMedium,
                        containerColor = if (isFabMenuOpen) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        contentColor = if (isFabMenuOpen) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = if (isFabMenuOpen) "Close creation menu" else "Create Studio item",
                            modifier = Modifier.graphicsLayer { rotationZ = fabRotation },
                        )
                    }
                }
            }
        }

        // Full-Screen Google Keep-Style Note / Task / Photo / Reminder Editor
        AnimatedVisibility(
            visible = editingItem != null,
            enter = if (reduceMotion) {
                fadeIn(tween(80))
            } else {
                scaleIn(
                    initialScale = 0.96f,
                    animationSpec = tween(220),
                ) + fadeIn(tween(180))
            },
            exit = if (reduceMotion) {
                fadeOut(tween(80))
            } else {
                scaleOut(
                    targetScale = 0.96f,
                    animationSpec = tween(160),
                ) + fadeOut(tween(150))
            },
        ) {
            editingItem?.let { targetItem ->
                StudioItemEditorScreen(
                    initialItem = targetItem,
                    settings = settings,
                    activeAssistantName = activeAssistantName,
                    enhanceModelName = enhanceModelName,
                    onCloseAndSave = { draft, shouldPersist ->
                        editingItem = null
                        if (shouldPersist) {
                            scope.launch {
                                studioRepo.upsertItem(draft)
                            }
                        }
                    },
                    onDelete = { item ->
                        editingItem = null
                        itemToDelete = item
                    },
                    onDuplicate = { draft ->
                        scope.launch {
                            val copy = studioRepo.createItem(
                                type = draft.type,
                                title = if (draft.title.isNotBlank()) "${draft.title} (Copy)" else "",
                                body = draft.body,
                                checklist = draft.checklist.map { StudioChecklistEntry(text = it.text, isChecked = it.isChecked) },
                                attachmentSources = draft.attachmentPaths,
                                tags = draft.tags,
                                colorToken = draft.colorToken,
                                themeId = draft.themeId,
                                isPinned = false,
                                reminderAtMillis = draft.reminderAtMillis,
                                sourceUrl = draft.sourceUrl,
                                createdBy = "user",
                                assistantId = activeAssistantId,
                            )
                            editingItem = copy
                            toaster.show("Duplicated note", type = ToastType.Success)
                        }
                    },
                    onAskAiToEnhance = { draft ->
                        withContext(Dispatchers.IO) {
                            val modelId = settings.studioEnhanceModelId
                                ?: activeAssistant?.chatModelId
                                ?: settings.chatModelId
                            val model = settings.findModelById(modelId)
                                ?: error("No enhance or chat model configured")
                            val rawProv = model.findProvider(settings.providers)
                                ?: error("Provider not found for ${model.displayName}")
                            val provider = secretKeyManager.populateProviderSecrets(rawProv)
                            val handler = providerManager.getProviderByType(provider)
                            val prompt = buildString {
                                appendLine("Polish and clarify this Studio note cleanly, keeping the user's meaning and tone.")
                                appendLine("If the title is empty, suggest a crisp short title on the first line as: TITLE: <title>")
                                appendLine("Then output the cleaned body text.")
                                appendLine()
                                if (draft.title.isNotBlank()) appendLine("Current title: ${draft.title}")
                                if (draft.body.isNotBlank()) appendLine("Body:\n${draft.body}")
                                if (draft.checklist.isNotEmpty()) {
                                    appendLine("Checklist:")
                                    draft.checklist.forEach { appendLine("- ${it.text}") }
                                }
                            }
                            val resp = handler.generateText(
                                providerSetting = provider,
                                messages = listOf(UIMessage.user(prompt)),
                                params = TextGenerationParams(model = model, temperature = 0.4f, maxTokens = 1200),
                            )
                            resp.choices.firstOrNull()?.message?.toContentText().orEmpty().trim()
                        }
                    },
                    onAskAiAboutItem = { draft ->
                        scope.launch {
                            val saved = if (
                                draft.title.isNotBlank() ||
                                draft.body.isNotBlank() ||
                                draft.checklist.isNotEmpty() ||
                                draft.attachmentPaths.isNotEmpty()
                            ) {
                                studioRepo.upsertItem(draft)
                            } else {
                                draft
                            }
                            editingItem = null
                            launchAskAiForItem(saved)
                        }
                    },
                    onImportAttachments = { itemId, uris, startIdx ->
                        studioRepo.importAttachments(
                            id = itemId,
                            sources = uris.map { it.toString() },
                            startIndex = startIdx,
                        )
                    },
                    onZoomImages = { urls, caption -> zoomImages = urls to caption },
                )
            }
        }
    }

    // Long-press Quick Actions Sheet (Notes / Tasks / Reminders / Image Notes)
    quickActionItem?.let { item ->
        val isDark = LocalDarkMode.current
        val amoled by rememberAmoledDarkMode()
        val normalizedSelected = normalizeColorToken(item.colorToken)
        ModalBottomSheet(
            onDismissRequest = { quickActionItem = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = { StudioExpressiveSheetHandle() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StudioExpressiveSheetHeader(
                    title = item.title.ifBlank { item.type.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() } },
                    subtitle = item.tags.takeIf { it.isNotEmpty() }?.joinToString(" ") { "#$it" }
                        ?: item.type.name.lowercase().replace('_', ' '),
                    icon = when (item.type) {
                        StudioItemType.TASK_LIST -> Icons.Rounded.Checklist
                        StudioItemType.REMINDER -> Icons.Rounded.NotificationsActive
                        StudioItemType.IMAGE_NOTE -> Icons.Rounded.AddPhotoAlternate
                        else -> Icons.Rounded.EditNote
                    },
                    onClose = { quickActionItem = null },
                )

                // Hero 2-column Relay Action Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StudioExpressiveHeroActionTile(
                        icon = Icons.Rounded.PushPin,
                        label = if (item.isPinned) "Unpin" else "Pin to top",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.perform(HapticPattern.Tick)
                            scope.launch { studioRepo.togglePin(item.id) }
                            quickActionItem = null
                        },
                    )
                    val ownerAssistant = remember(item.assistantId, settings.assistants, activeAssistant) {
                        val resolvedId = item.resolvedAssistantId(settings.assistants)
                        resolvedId?.let { settings.getAssistantById(it) } ?: activeAssistant
                    }
                    val ownerName = ownerAssistant?.name?.ifBlank { "Assistant" } ?: activeAssistantName
                    StudioExpressiveHeroActionTile(
                        icon = Icons.Rounded.SmartToy,
                        label = "Ask $ownerName",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        leadingContent = {
                            UIAvatar(
                                name = ownerName,
                                value = ownerAssistant?.avatar ?: me.rerere.rikkahub.data.model.Avatar.Dummy,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape),
                            )
                        },
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.perform(HapticPattern.Pop)
                            quickActionItem = null
                            launchAskAiForItem(item)
                        },
                    )
                }

                // Quick color swatch rail
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(STUDIO_NOTE_COLORS, key = { it.token ?: "default" }) { spec ->
                        val isSelected = normalizedSelected == spec.token
                        val swatchColor = if (spec.token == null) {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        } else when {
                            amoled && isDark -> spec.amoledBg
                            isDark -> spec.darkBg
                            else -> spec.lightBg
                        }
                        val checkTint = if (spec.token == null) {
                            MaterialTheme.colorScheme.primary
                        } else if (isDark) spec.darkInk else spec.lightInk
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    } else Modifier
                                )
                                .clickable {
                                    haptics.perform(HapticPattern.Selection)
                                    scope.launch {
                                        studioRepo.updateColor(item.id, spec.token)
                                        quickActionItem = null
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = spec.label,
                                    modifier = Modifier.size(16.dp),
                                    tint = checkTint,
                                )
                            }
                        }
                    }
                }

                // Grouped tonal action rows (3.dp gaps, 22.dp outer, 6.dp inner)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    StudioExpressiveSheetRow(
                        icon = Icons.Rounded.Palette,
                        title = "Color & background theme",
                        topCorner = 22.dp,
                        bottomCorner = 6.dp,
                        onClick = {
                            haptics.perform(HapticPattern.Selection)
                            quickActionItem = null
                            colorThemeItem = item
                        },
                    )
                    StudioExpressiveSheetRow(
                        icon = if (item.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                        title = if (item.isArchived) "Unarchive" else "Archive",
                        topCorner = 6.dp,
                        bottomCorner = 6.dp,
                        onClick = {
                            haptics.perform(HapticPattern.Tick)
                            scope.launch {
                                studioRepo.toggleArchive(item.id)
                                toaster.show(
                                    message = if (item.isArchived) "Restored from archive" else "Archived",
                                    action = ToastAction(
                                        label = "Undo",
                                        onClick = { scope.launch { studioRepo.toggleArchive(item.id) } },
                                    ),
                                )
                            }
                            quickActionItem = null
                        },
                    )
                    StudioExpressiveSheetRow(
                        icon = Icons.Rounded.ContentCopy,
                        title = "Copy text",
                        topCorner = 6.dp,
                        bottomCorner = 6.dp,
                        onClick = {
                            haptics.perform(HapticPattern.Tick)
                            val copied = buildString {
                                if (item.title.isNotBlank()) appendLine(item.title)
                                if (item.body.isNotBlank()) appendLine(item.body)
                                item.checklist.forEach { appendLine("- [${if (it.isChecked) "x" else " "}] ${it.text}") }
                            }.trim()
                            context.writeClipboardText(copied)
                            toaster.show("Copied to clipboard")
                            quickActionItem = null
                        },
                    )
                    StudioExpressiveSheetRow(
                        icon = Icons.Rounded.DriveFileMove,
                        title = "Move to another assistant",
                        topCorner = 6.dp,
                        bottomCorner = 6.dp,
                        onClick = {
                            haptics.perform(HapticPattern.Selection)
                            quickActionItem = null
                            singleMoveEntry = StudioFeedEntry.HubItem(item)
                            moveAllUnassignedMode = false
                            showMovePicker = true
                        },
                    )
                    StudioExpressiveSheetRow(
                        icon = Icons.Rounded.SelectAll,
                        title = "Select multiple items",
                        topCorner = 6.dp,
                        bottomCorner = 6.dp,
                        onClick = {
                            haptics.perform(HapticPattern.Selection)
                            quickActionItem = null
                            selectedKeys = setOf("hub:${item.id}")
                        },
                    )
                    StudioExpressiveSheetRow(
                        icon = Icons.Rounded.Delete,
                        title = "Delete",
                        isDestructive = true,
                        topCorner = 6.dp,
                        bottomCorner = 22.dp,
                        onClick = {
                            haptics.perform(HapticPattern.Pop)
                            quickActionItem = null
                            itemToDelete = item
                        },
                    )
                }
            }
        }
    }

    // Long-press Quick Actions Sheet (Generated Images)
    quickActionImage?.let { media ->
        val imageFile = remember(media.path) { resolveGenMediaFile(context, media.path) }
        ModalBottomSheet(
            onDismissRequest = { quickActionImage = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = { StudioExpressiveSheetHandle() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = imageFile,
                        contentDescription = media.prompt.ifBlank { "Generated image" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = media.prompt.ifBlank { "Generated image" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (media.modelId.isNotBlank()) {
                            Text(
                                text = media.modelId,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    StudioExpressiveSheetCloseButton(onClick = { quickActionImage = null })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StudioExpressiveHeroActionTile(
                        icon = Icons.Rounded.ZoomIn,
                        label = "View full size",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.perform(HapticPattern.Selection)
                            quickActionImage = null
                            zoomImages = listOf(imageFile.absolutePath) to media.prompt.ifBlank { null }
                        },
                    )
                    val ownerAssistant = remember(media.assistantId, settings.assistants, activeAssistant) {
                        media.assistantId?.let { settings.getAssistantById(it) } ?: activeAssistant
                    }
                    val ownerName = ownerAssistant?.name?.ifBlank { "Assistant" } ?: activeAssistantName
                    StudioExpressiveHeroActionTile(
                        icon = Icons.Rounded.SmartToy,
                        label = "Ask $ownerName",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        leadingContent = {
                            UIAvatar(
                                name = ownerName,
                                value = ownerAssistant?.avatar ?: me.rerere.rikkahub.data.model.Avatar.Dummy,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape),
                            )
                        },
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.perform(HapticPattern.Pop)
                            quickActionImage = null
                            val promptText = buildString {
                                appendLine("Let's talk about this image from Creative Studio:")
                                if (media.prompt.isNotBlank()) {
                                    appendLine()
                                    appendLine("Prompt: ${media.prompt.trim()}")
                                }
                            }.trim()
                            val fileUris = if (imageFile.exists()) {
                                listOfNotNull(runCatching { Uri.fromFile(imageFile) }.getOrNull())
                            } else emptyList()
                            navigateToChatPage(
                                navController = navController,
                                initText = promptText.base64Encode(),
                                initFiles = fileUris,
                            )
                        },
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (media.prompt.isNotBlank()) {
                        StudioExpressiveSheetRow(
                            icon = Icons.Rounded.ContentCopy,
                            title = "Copy prompt",
                            topCorner = 22.dp,
                            bottomCorner = 6.dp,
                            onClick = {
                                haptics.perform(HapticPattern.Tick)
                                context.writeClipboardText(media.prompt)
                                toaster.show("Copied prompt")
                                quickActionImage = null
                            },
                        )
                    }
                    StudioExpressiveSheetRow(
                        icon = Icons.Rounded.EditNote,
                        title = "Create image note",
                        topCorner = if (media.prompt.isNotBlank()) 6.dp else 22.dp,
                        bottomCorner = 6.dp,
                        onClick = {
                            haptics.perform(HapticPattern.Pop)
                            quickActionImage = null
                            scope.launch {
                                val created = studioRepo.createItem(
                                    type = StudioItemType.IMAGE_NOTE,
                                    title = "",
                                    body = media.prompt,
                                    attachmentSources = listOf(imageFile.absolutePath),
                                    colorToken = settings.studioAppearance.defaultNoteColorToken,
                                    themeId = settings.studioAppearance.defaultNoteThemeId,
                                    createdBy = "user",
                                    assistantId = activeAssistantId,
                                )
                                editingItem = created
                            }
                        },
                    )
                    StudioExpressiveSheetRow(
                        icon = Icons.Rounded.DriveFileMove,
                        title = "Move to another assistant",
                        topCorner = 6.dp,
                        bottomCorner = 6.dp,
                        onClick = {
                            haptics.perform(HapticPattern.Selection)
                            quickActionImage = null
                            singleMoveEntry = StudioFeedEntry.GeneratedImage(media)
                            moveAllUnassignedMode = false
                            showMovePicker = true
                        },
                    )
                    StudioExpressiveSheetRow(
                        icon = Icons.Rounded.SelectAll,
                        title = "Select multiple items",
                        topCorner = 6.dp,
                        bottomCorner = 6.dp,
                        onClick = {
                            haptics.perform(HapticPattern.Selection)
                            quickActionImage = null
                            selectedKeys = setOf("image:${media.id}")
                        },
                    )
                    StudioExpressiveSheetRow(
                        icon = Icons.Rounded.Delete,
                        title = "Delete",
                        isDestructive = true,
                        topCorner = 6.dp,
                        bottomCorner = 22.dp,
                        onClick = {
                            haptics.perform(HapticPattern.Pop)
                            quickActionImage = null
                            genMediaToDelete = media
                        },
                    )
                }
            }
        }
    }

    // Long-press Quick Actions Sheet (Voice Memos)
    quickActionVoiceMemo?.let { memo ->
        val playingThis = isPlayingVoice && currentVoiceFile == memo.audioFile
        val copyText = memo.summary?.takeIf { it.isNotBlank() } ?: memo.transcript?.takeIf { it.isNotBlank() }
        ModalBottomSheet(
            onDismissRequest = { quickActionVoiceMemo = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = { StudioExpressiveSheetHandle() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StudioExpressiveSheetHeader(
                    title = memo.title,
                    subtitle = "Voice memo · ${formatDuration(memo.durationMs)}",
                    icon = Icons.Rounded.Mic,
                    onClose = { quickActionVoiceMemo = null },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StudioExpressiveHeroActionTile(
                        icon = if (playingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        label = if (playingThis) "Pause" else "Play memo",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.perform(HapticPattern.Tick)
                            if (playingThis) playbackManager.pause() else playbackManager.play(memo.audioFile)
                            quickActionVoiceMemo = null
                        },
                    )
                    StudioExpressiveHeroActionTile(
                        icon = Icons.Rounded.Collections,
                        label = "Open memos",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.perform(HapticPattern.Selection)
                            quickActionVoiceMemo = null
                            navController.navigate(Screen.VoiceMemos)
                        },
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (!copyText.isNullOrBlank()) {
                        StudioExpressiveSheetRow(
                            icon = Icons.Rounded.ContentCopy,
                            title = if (!memo.summary.isNullOrBlank()) "Copy summary" else "Copy transcript",
                            topCorner = 22.dp,
                            bottomCorner = 6.dp,
                            onClick = {
                                haptics.perform(HapticPattern.Tick)
                                context.writeClipboardText(copyText)
                                toaster.show("Copied to clipboard")
                                quickActionVoiceMemo = null
                            },
                        )
                    }
                    StudioExpressiveSheetRow(
                        icon = Icons.Rounded.DriveFileMove,
                        title = "Move to another assistant",
                        topCorner = if (!copyText.isNullOrBlank()) 6.dp else 22.dp,
                        bottomCorner = 6.dp,
                        onClick = {
                            haptics.perform(HapticPattern.Selection)
                            quickActionVoiceMemo = null
                            singleMoveEntry = StudioFeedEntry.VoiceMemo(memo)
                            moveAllUnassignedMode = false
                            showMovePicker = true
                        },
                    )
                    StudioExpressiveSheetRow(
                        icon = Icons.Rounded.SelectAll,
                        title = "Select multiple items",
                        topCorner = 6.dp,
                        bottomCorner = 22.dp,
                        onClick = {
                            haptics.perform(HapticPattern.Selection)
                            quickActionVoiceMemo = null
                            selectedKeys = setOf("voice:${memo.id}")
                        },
                    )
                }
            }
        }
    }

    // Long-press Quick Actions Sheet (Stories)
    quickActionStory?.let { story ->
        ModalBottomSheet(
            onDismissRequest = { quickActionStory = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = { StudioExpressiveSheetHandle() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StudioExpressiveSheetHeader(
                    title = story.title,
                    subtitle = "${story.genre.ifBlank { "Story" }} · ${story.totalWords} words · ${story.status.name}",
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    onClose = { quickActionStory = null },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StudioExpressiveHeroActionTile(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        label = "Open story",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.perform(HapticPattern.Selection)
                            quickActionStory = null
                            navController.navigate(Screen.StoryStudio(storyId = story.id))
                        },
                    )
                    StudioExpressiveHeroActionTile(
                        icon = Icons.Rounded.ContentCopy,
                        label = "Copy premise",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.perform(HapticPattern.Tick)
                            context.writeClipboardText("${story.title}\n\n${story.premise}".trim())
                            toaster.show("Copied premise")
                            quickActionStory = null
                        },
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    StudioExpressiveSheetRow(
                        icon = Icons.Rounded.DriveFileMove,
                        title = "Move to another assistant",
                        topCorner = 22.dp,
                        bottomCorner = 6.dp,
                        onClick = {
                            haptics.perform(HapticPattern.Selection)
                            quickActionStory = null
                            singleMoveEntry = StudioFeedEntry.Story(story)
                            moveAllUnassignedMode = false
                            showMovePicker = true
                        },
                    )
                    StudioExpressiveSheetRow(
                        icon = Icons.Rounded.SelectAll,
                        title = "Select multiple items",
                        topCorner = 6.dp,
                        bottomCorner = 22.dp,
                        onClick = {
                            haptics.perform(HapticPattern.Selection)
                            quickActionStory = null
                            selectedKeys = setOf("story:${story.id}")
                        },
                    )
                }
            }
        }
    }

    // Color & Background Theme Picker Sheet (from long-press)
    colorThemeItem?.let { item ->
        StudioColorAndThemePickerSheet(
            selectedColorToken = item.colorToken,
            selectedThemeId = item.themeId,
            onSelectColor = { newColor ->
                val updated = item.copy(colorToken = newColor)
                colorThemeItem = updated
                scope.launch { studioRepo.updateAppearance(item.id, newColor, updated.themeId) }
            },
            onSelectTheme = { newTheme ->
                val updated = item.copy(themeId = newTheme)
                colorThemeItem = updated
                scope.launch { studioRepo.updateAppearance(item.id, updated.colorToken, newTheme) }
            },
            onDismiss = { colorThemeItem = null },
        )
    }

    // Move Items to Assistant Sheet (multi-select, single item, or bulk unassigned)
    if (showMovePicker) {
        val count = when {
            moveAllUnassignedMode -> totalUnassignedCount
            singleMoveEntry != null -> 1
            else -> selectedKeys.size
        }
        StudioAssistantPickerSheet(
            title = if (count == 1) "Move 1 item to..." else "Move $count items to...",
            subtitle = "Locked assistants require their lock to move items in",
            assistants = settings.assistants,
            selectedAssistantId = null,
            securitySettings = securitySettings,
            unlockedAssistantIds = unlockedAssistantIds,
            itemCounts = assistantItemCounts,
            onSelectAssistant = { assistant ->
                requestMoveToAssistant(assistant.id.toString(), isBulkUnassigned = moveAllUnassignedMode)
            },
            onDismiss = {
                showMovePicker = false
                singleMoveEntry = null
                moveAllUnassignedMode = false
            },
        )
    }

    if (showMultiDeleteConfirm && selectedKeys.isNotEmpty()) {
        val count = selectedKeys.size
        LastChatDestructiveConfirmDialog(
            title = if (count == 1) "Delete 1 item?" else "Delete $count items?",
            consequence = if (count == 1) {
                "This item will be permanently removed from Creative Studio."
            } else {
                "All $count selected items will be permanently removed from Creative Studio."
            },
            confirmLabel = "Delete",
            cancelLabel = "Cancel",
            onDismiss = { showMultiDeleteConfirm = false },
            onConfirm = { executeDeleteEntries(selectedKeys) },
        )
    }

    // Studio Customization Sheet (attribution style, wording, default models link)
    if (showAppearanceSettings) {
        StudioAppearanceSettingsSheet(
            settings = settings,
            activeAssistantName = activeAssistantName,
            enhanceModelName = enhanceModelName,
            onUpdateAppearance = { updated ->
                scope.launch {
                    settingsStore.update { current ->
                        current.copy(studioAppearance = updated)
                    }
                }
            },
            onOpenDefaultModelsSettings = {
                navController.navigate(Screen.SettingModels)
            },
            onDismiss = { showAppearanceSettings = false },
        )
    }

    itemToDelete?.let { target ->
        LastChatDestructiveConfirmDialog(
            title = "Delete Studio Item",
            consequence = "This will permanently remove \"${target.title.ifBlank { "this item" }}\" and its attachments.",
            onConfirm = {
                scope.launch {
                    studioRepo.deleteItem(target.id)
                    itemToDelete = null
                    toaster.show("Deleted from Studio")
                }
            },
            onDismiss = { itemToDelete = null },
        )
    }

    genMediaToDelete?.let { target ->
        LastChatDestructiveConfirmDialog(
            title = "Delete Generated Image",
            consequence = "This will permanently remove this image from Image Studio and your Library.",
            onConfirm = {
                scope.launch {
                    withContext(Dispatchers.IO) {
                        runCatching { genMediaRepo.deleteMedia(target.id) }
                        runCatching {
                            val file = resolveGenMediaFile(context, target.path)
                            if (file.exists()) file.delete()
                        }
                    }
                    generatedImages = generatedImages.filterNot { it.id == target.id }
                    genMediaToDelete = null
                    toaster.show("Deleted image")
                }
            },
            onDismiss = { genMediaToDelete = null },
        )
    }

    zoomImages?.let { (urls, promptCaption) ->
        ImagePreviewDialog(
            images = urls,
            prompt = promptCaption,
            onDismissRequest = { zoomImages = null },
        )
    }
}

@Composable
private fun FeedSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 0.8.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
}

@Composable
private fun LiveActiveStudioBanner(
    title: String,
    subtitle: String,
    actionLabel: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val pulseAlpha = if (reduceMotion) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "live_banner_pulse")
        transition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "dot_alpha",
        ).value
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        border = lastChatSoftEdgeBorder(MaterialTheme.colorScheme.primaryContainer),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha)),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun FabMenuActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StudioFeedCard(
    entry: StudioFeedEntry,
    settings: Settings,
    isPlayingVoice: Boolean,
    currentVoiceFile: File?,
    onOpenHubItem: (StudioHubItem) -> Unit,
    onLongPressHubItem: (StudioHubItem) -> Unit,
    onToggleChecklist: (itemId: String, entryId: String) -> Unit,
    onToggleComplete: (itemId: String) -> Unit,
    onPlayPauseVoice: (VoiceMemoItem) -> Unit,
    onOpenVoiceMemos: () -> Unit,
    onLongPressVoiceMemo: (VoiceMemoItem) -> Unit,
    onOpenStory: (String) -> Unit,
    onLongPressStory: (me.rerere.rikkahub.data.repository.StoryProject) -> Unit,
    onZoomImages: (List<String>, String?) -> Unit,
    onLongPressGeneratedImage: (GenMediaEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by rememberControlPressValue(isPressed, 0.975f, "studio_card_scale")

    when (entry) {
        is StudioFeedEntry.HubItem -> {
            val item = entry.item
            val palette = rememberStudioPalette(item.colorToken)
            Surface(
                shape = AppShapes.CardSmall,
                color = palette.container,
                border = BorderStroke(1.dp, palette.border),
                modifier = modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .clip(AppShapes.CardSmall)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onOpenHubItem(item) },
                        onLongClick = { onLongPressHubItem(item) },
                    ),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    StudioCanvasThemeBackdrop(
                        themeId = item.themeId,
                        inkColor = palette.onContainer,
                        accentColor = palette.accent,
                        isCardPreview = true,
                        modifier = Modifier.matchParentSize(),
                    )
                    HubItemCardContent(
                        item = item,
                        settings = settings,
                        palette = palette,
                        onToggleChecklist = onToggleChecklist,
                        onToggleComplete = onToggleComplete,
                        onZoomImages = onZoomImages,
                    )
                }
            }
        }

        is StudioFeedEntry.VoiceMemo -> {
            val memo = entry.memo
            val bg = MaterialTheme.colorScheme.surfaceContainerLow
            val playingThis = isPlayingVoice && currentVoiceFile == memo.audioFile
            Surface(
                shape = AppShapes.CardSmall,
                color = bg,
                border = lastChatSoftEdgeBorder(bg),
                modifier = modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .clip(AppShapes.CardSmall)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onOpenVoiceMemos,
                        onLongClick = { onLongPressVoiceMemo(memo) },
                    ),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Text(
                                    text = formatDuration(memo.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (playingThis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                            onClick = { onPlayPauseVoice(memo) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playingThis) "Pause" else "Play",
                                    tint = if (playingThis) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = memo.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    val preview = memo.summary?.takeIf { it.isNotBlank() }
                        ?: memo.transcript?.takeIf { it.isNotBlank() }
                        ?: "Tap to transcribe & summarize"
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        is StudioFeedEntry.Story -> {
            val project = entry.project
            val bg = MaterialTheme.colorScheme.surfaceContainerLow
            val beatsCount = project.bible?.beats?.size ?: 0
            val completedBeats = project.bible?.beats?.count { it.status == BeatStatus.Done } ?: 0
            val fraction = if (beatsCount > 0) (completedBeats.toFloat() / beatsCount).coerceIn(0f, 1f) else 0f

            Surface(
                shape = AppShapes.CardSmall,
                color = bg,
                border = lastChatSoftEdgeBorder(bg),
                modifier = modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .clip(AppShapes.CardSmall)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onOpenStory(project.id) },
                        onLongClick = { onLongPressStory(project) },
                    ),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = project.genre.ifBlank { "Story" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Text(
                            text = "${project.totalWords}w",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = project.premise,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (beatsCount > 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                            Text(
                                text = "Beat $completedBeats/$beatsCount · ${project.status.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        is StudioFeedEntry.GeneratedImage -> {
            val media = entry.media
            val context = LocalContext.current
            val imageFile = remember(media.path) { resolveGenMediaFile(context, media.path) }
            val bg = MaterialTheme.colorScheme.surfaceContainerLow
            Surface(
                shape = AppShapes.CardSmall,
                color = bg,
                border = lastChatSoftEdgeBorder(bg),
                modifier = modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .clip(AppShapes.CardSmall)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onZoomImages(listOf(imageFile.absolutePath), media.prompt) },
                        onLongClick = { onLongPressGeneratedImage(media) },
                    ),
            ) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = imageFile,
                            contentDescription = media.prompt,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f),
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.52f),
                            onClick = { onLongPressGeneratedImage(media) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(28.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Image options",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                    if (media.prompt.isNotBlank()) {
                        Text(
                            text = media.prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HubItemCardContent(
    item: StudioHubItem,
    settings: Settings,
    palette: StudioResolvedPalette,
    onToggleChecklist: (itemId: String, entryId: String) -> Unit,
    onToggleComplete: (itemId: String) -> Unit,
    onZoomImages: (List<String>, String?) -> Unit,
) {
    val creatorName = remember(item, settings.assistants, settings.assistantId) {
        resolveStudioCreatorName(item, settings)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Optional edge-to-edge top image thumbnail
        if (item.attachmentPaths.isNotEmpty()) {
            val firstPath = item.attachmentPaths.first()
            Box(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = firstPath,
                    contentDescription = item.title.ifBlank { "Image attachment" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 110.dp, max = 165.dp)
                        .clickable {
                            onZoomImages(item.attachmentPaths, item.title.ifBlank { null })
                        },
                )
                if (item.attachmentPaths.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.64f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                    ) {
                        Text(
                            text = "+${item.attachmentPaths.size - 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (item.title.isNotBlank() || item.isPinned) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    if (item.title.isNotBlank()) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 20.sp,
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (item.isCompleted) {
                                palette.onContainer.copy(alpha = 0.55f)
                            } else {
                                palette.onContainer
                            },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    if (item.isPinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pinned",
                            tint = palette.accent,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(14.dp),
                        )
                    }
                }
            }

            if (item.body.isNotBlank()) {
                val formattedPreview = remember(item.body, palette.chipContainer) {
                    buildCleanMarkdownAnnotatedString(
                        raw = item.body,
                        codeBackground = palette.chipContainer,
                    )
                }
                Text(
                    text = formattedPreview,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = palette.onContainerMuted,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (item.checklist.isNotEmpty()) {
                val unchecked = item.checklist.filterNot { it.isChecked }
                val checkedCount = item.checklist.size - unchecked.size
                val visibleEntries = (unchecked.take(5) + if (unchecked.size < 5) item.checklist.filter { it.isChecked }.take(5 - unchecked.size) else emptyList())

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    visibleEntries.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onToggleChecklist(item.id, entry.id) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (entry.isChecked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (entry.isChecked) palette.accent else palette.onContainerMuted,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = entry.text.ifBlank { "Untitled task" },
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = if (entry.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (entry.isChecked) {
                                    palette.onContainerMuted.copy(alpha = 0.6f)
                                } else {
                                    palette.onContainer
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    val hiddenCount = item.checklist.size - visibleEntries.size
                    if (hiddenCount > 0) {
                        Text(
                            text = if (checkedCount > 0) "+$hiddenCount more ($checkedCount checked)" else "+$hiddenCount more",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                        )
                    }
                }
            }

            if (item.reminderAtMillis != null) {
                val isOverdue = !item.isCompleted && item.reminderAtMillis < System.currentTimeMillis()
                val fmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when {
                        item.isCompleted -> palette.chipContainer
                        isOverdue -> MaterialTheme.colorScheme.errorContainer
                        else -> palette.accent.copy(alpha = 0.16f)
                    },
                    onClick = { onToggleComplete(item.id) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (item.isCompleted) Icons.Rounded.Check else Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = when {
                                item.isCompleted -> palette.onContainerMuted
                                isOverdue -> MaterialTheme.colorScheme.onErrorContainer
                                else -> palette.accent
                            },
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = fmt.format(Date(item.reminderAtMillis)),
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                item.isCompleted -> palette.onContainerMuted
                                isOverdue -> MaterialTheme.colorScheme.onErrorContainer
                                else -> palette.onContainer
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (item.tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    item.tags.take(3).forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = palette.chipContainer,
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.chipContent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                    if (item.tags.size > 3) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = palette.chipContainer,
                        ) {
                            Text(
                                text = "+${item.tags.size - 3}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.chipContent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            // Tasteful, customizable Assistant attribution footer (never "Added by AI")
            if (creatorName != null) {
                StudioAttributionBadge(
                    creatorName = creatorName,
                    appearance = settings.studioAppearance,
                    palette = palette,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun StudioEmptyState(
    filter: StudioFilter,
    hasQuery: Boolean,
    onCreateNote: () -> Unit,
    onCreateChecklist: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.size(68.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            Text(
                text = if (hasQuery) "No matching items" else "Your ${filter.label.lowercase()} space is ready",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (hasQuery) {
                    "Try a different keyword or switch filters above."
                } else {
                    "Capture quick notes, checklists, reminders, voice memos, or stories in one calm place."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (!hasQuery && (filter == StudioFilter.ALL || filter == StudioFilter.NOTES || filter == StudioFilter.TASKS)) {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onCreateNote,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Note")
                    }
                    OutlinedButton(
                        onClick = onCreateChecklist,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Checklist")
                    }
                }
            }
        }
    }
}

private fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

@Composable
private fun StudioExpressiveSheetHandle() {
    Box(
        modifier = Modifier
            .padding(top = 12.dp, bottom = 6.dp)
            .size(width = 48.dp, height = 5.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)),
    )
}

@Composable
private fun StudioExpressiveSheetCloseButton(
    onClick: () -> Unit,
) {
    val haptics = rememberPremiumHaptics()
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (pressed) 17.dp else 11.dp,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else spring(0.62f, 780f),
        label = "sheet_close_corner",
    )
    val rot by animateFloatAsState(
        targetValue = if (pressed) 90f else 0f,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else spring(0.62f, 780f),
        label = "sheet_close_rot",
    )
    val bg by animateColorAsState(
        targetValue = if (pressed) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else spring(1.0f, 1600f),
        label = "sheet_close_bg",
    )
    Surface(
        onClick = {
            haptics.perform(HapticPattern.Tick)
            onClick()
        },
        shape = RoundedCornerShape(corner),
        color = bg,
        interactionSource = interaction,
        modifier = Modifier
            .size(34.dp)
            .graphicsLayer { rotationZ = rot },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = if (pressed) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun StudioExpressiveSheetHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        StudioExpressiveSheetCloseButton(onClick = onClose)
    }
}

@Composable
private fun StudioExpressiveHeroActionTile(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else spring(0.62f, 780f),
        label = "hero_tile_scale",
    )
    val radius by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (pressed) 32.dp else 24.dp,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else spring(0.62f, 780f),
        label = "hero_tile_radius",
    )
    val badgeRot by animateFloatAsState(
        targetValue = if (pressed) 18f else 0f,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else spring(0.62f, 780f),
        label = "hero_tile_rot",
    )
    Surface(
        onClick = onClick,
        shape = StudioSquircleShape(radius),
        color = containerColor,
        interactionSource = interaction,
        modifier = modifier
            .height(92.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (leadingContent != null) {
                Box(modifier = Modifier.graphicsLayer { rotationZ = badgeRot * 0.4f }) {
                    leadingContent()
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .graphicsLayer { rotationZ = badgeRot }
                        .clip(CircleShape)
                        .background(contentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StudioExpressiveSheetRow(
    icon: ImageVector,
    title: String,
    topCorner: androidx.compose.ui.unit.Dp,
    bottomCorner: androidx.compose.ui.unit.Dp,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
) {
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else spring(0.62f, 780f),
        label = "sheet_row_scale",
    )
    val bg by animateColorAsState(
        targetValue = when {
            isDestructive && pressed -> MaterialTheme.colorScheme.errorContainer
            pressed -> MaterialTheme.colorScheme.surfaceContainerHighest
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else spring(1.0f, 1600f),
        label = "sheet_row_bg",
    )
    val badgeBg = if (isDestructive) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val iconTint = if (isDestructive) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val labelColor = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(
            topStart = topCorner,
            topEnd = topCorner,
            bottomStart = bottomCorner,
            bottomEnd = bottomCorner,
        ),
        color = bg,
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = labelColor,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
