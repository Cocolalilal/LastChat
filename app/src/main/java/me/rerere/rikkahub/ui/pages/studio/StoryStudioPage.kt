package me.rerere.rikkahub.ui.pages.studio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import java.io.File
import me.rerere.ai.core.ReasoningLevel
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.data.repository.StoryCharacter
import me.rerere.rikkahub.data.repository.StoryDirectorSettings
import me.rerere.rikkahub.ui.components.ai.ReasoningPicker
import me.rerere.rikkahub.ui.components.richtext.MarkdownBlock
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import me.rerere.ai.provider.ModelType
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.getAssistantById
import me.rerere.rikkahub.data.repository.BeatStatus
import me.rerere.rikkahub.data.repository.StoryBeat
import me.rerere.rikkahub.data.repository.StoryProject
import me.rerere.rikkahub.data.repository.StoryStatus
import me.rerere.rikkahub.data.repository.StoryStudioRepository
import me.rerere.rikkahub.ui.components.ai.ModelSelector
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.nav.OneUITopAppBar
import me.rerere.rikkahub.ui.components.ui.LastChatDestructiveConfirmDialog
import me.rerere.rikkahub.ui.components.ui.ToastType
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.motion.ExpandableContent
import me.rerere.rikkahub.utils.writeClipboardText
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StoryStudioPage(
    initialStoryId: String? = null,
) {
    val haptics = rememberPremiumHaptics()
    val toaster = LocalToaster.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val lazyListState = rememberLazyListState()
    val directorChatListState = rememberLazyListState()

    val storyRepo = koinInject<StoryStudioRepository>()
    val settingsStore = koinInject<SettingsStore>()

    val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle()
    val projects by storyRepo.projectsFlow.collectAsStateWithLifecycle()

    val activeAssistant = remember(settings.assistantId, settings.assistants) {
        settings.getAssistantById(settings.assistantId) ?: settings.assistants.firstOrNull()
    }

    var selectedProjectId by remember(initialStoryId) { mutableStateOf(initialStoryId) }
    val currentProject = projects.firstOrNull { it.id == selectedProjectId }
    val storyAssistant = remember(currentProject?.assistantId, activeAssistant, settings.assistants) {
        currentProject?.assistantId?.let { settings.getAssistantById(it) } ?: activeAssistant
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var isGenerating by remember { mutableStateOf(false) }
    var isGeneratingBible by remember { mutableStateOf(false) }
    var activeProseChunk by remember { mutableStateOf("") }
    var activeProseReasoning by remember { mutableStateOf("") }
    var steerText by remember { mutableStateOf("") }
    var isSteerDrawerOpen by remember { mutableStateOf(false) }

    // Story Bible collapsible sections & character avatar generation
    var charactersExpanded by remember { mutableStateOf(true) }
    var rulesExpanded by remember { mutableStateOf(true) }
    var beatsExpanded by remember { mutableStateOf(true) }
    var isGeneratingAvatars by remember { mutableStateOf(false) }
    var avatarProgressText by remember { mutableStateOf("") }
    var previewCharacter by remember { mutableStateOf<StoryCharacter?>(null) }

    // Director chat state
    var directorInputText by remember { mutableStateOf("") }
    var directorAttachments by remember { mutableStateOf<List<String>>(emptyList()) }
    var isDirectorStreaming by remember { mutableStateOf(false) }
    var activeDirectorChunk by remember { mutableStateOf("") }
    var activeDirectorReasoning by remember { mutableStateOf("") }
    var bibleUpdatedBannerVisible by remember { mutableStateOf(false) }
    var showDirectorSettingsSheet by remember { mutableStateOf(false) }
    var showDirectorReasoningPicker by remember { mutableStateOf(false) }
    var expandedReasoningIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val directorImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            directorAttachments = (directorAttachments + uris.map { it.toString() }).distinct().take(4)
        }
    }

    // New story bottom sheet state (remembers last selected models instead of resetting)
    var showNewStorySheet by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newPremise by remember { mutableStateOf("") }
    var newGenre by remember { mutableStateOf("") }
    var newTone by remember { mutableStateOf("") }
    var newArchitectModelId by remember { mutableStateOf<Uuid?>(storyRepo.getLastArchitectModelId()) }
    var newProseModelId by remember { mutableStateOf<Uuid?>(storyRepo.getLastProseModelId()) }

    var projectToDelete by remember { mutableStateOf<StoryProject?>(null) }

    fun triggerBeatWrite(project: StoryProject, beatIndex: Int) {
        if (project.bible == null) {
            toaster.show("Story Bible not generated yet!")
            return
        }
        if (beatIndex !in project.bible.beats.indices) {
            toaster.show("All beats already completed!")
            return
        }
        if (isGenerating || isGeneratingBible) return
        isGenerating = true
        activeProseChunk = ""
        activeProseReasoning = ""
        scope.launch {
            storyRepo.generateBeatProse(
                projectId = project.id,
                beatIndex = beatIndex,
                steerNote = steerText.takeIf { it.isNotBlank() },
                onChunk = { delta -> activeProseChunk += delta },
                onReasoningChunk = { delta -> activeProseReasoning += delta },
            ).onSuccess {
                toaster.show("Beat ${beatIndex + 1} finished & saved!", type = ToastType.Success)
                activeProseChunk = ""
                activeProseReasoning = ""
                steerText = ""
                isSteerDrawerOpen = false
            }.onFailure {
                toaster.show("Generation error: ${it.message}", type = ToastType.Error)
            }
            isGenerating = false
        }
    }

    LaunchedEffect(currentProject?.directorChat?.size, activeDirectorChunk, activeDirectorReasoning) {
        if (selectedTabIndex == 2 && currentProject != null && currentProject.directorChat.isNotEmpty()) {
            directorChatListState.animateScrollToItem(currentProject.directorChat.size)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            OneUITopAppBar(
                title = currentProject?.title ?: stringResource(R.string.studio_story_title),
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    if (currentProject != null) {
                        IconButton(
                            onClick = {
                                haptics.perform(HapticPattern.Tick)
                                selectedProjectId = null
                            },
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Stories")
                        }
                    } else {
                        BackButton()
                    }
                },
                actions = {
                    if (currentProject != null) {
                        IconButton(
                            onClick = {
                                haptics.perform(HapticPattern.Pop)
                                projectToDelete = currentProject
                            },
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete Story",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    } else {
                        FilledTonalIconButton(
                            onClick = {
                                haptics.perform(HapticPattern.Tick)
                                newTitle = ""
                                newPremise = ""
                                newGenre = ""
                                newTone = ""
                                newArchitectModelId = storyRepo.getLastArchitectModelId() ?: activeAssistant?.chatModelId ?: settings.chatModelId
                                newProseModelId = storyRepo.getLastProseModelId() ?: activeAssistant?.chatModelId ?: settings.chatModelId
                                showNewStorySheet = true
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "New Story")
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (currentProject != null && selectedTabIndex == 0) {
                StoryStudioFloatingDock(
                    project = currentProject,
                    isGenerating = isGenerating,
                    isGeneratingBible = isGeneratingBible,
                    steerText = steerText,
                    isSteerDrawerOpen = isSteerDrawerOpen,
                    onSteerTextChange = { steerText = it },
                    onToggleSteer = {
                        haptics.perform(HapticPattern.Selection)
                        isSteerDrawerOpen = !isSteerDrawerOpen
                    },
                    onQueueSteer = {
                        if (steerText.isNotBlank()) {
                            haptics.perform(HapticPattern.Tick)
                            toaster.show("Director steer note queued!")
                            isSteerDrawerOpen = false
                        }
                    },
                    onCancel = {
                        haptics.perform(HapticPattern.Pop)
                        storyRepo.cancelGeneration(currentProject.id)
                        isGenerating = false
                        isGeneratingBible = false
                        toaster.show("Generation cancelled")
                    },
                    onPlayBeat = {
                        haptics.perform(HapticPattern.Tick)
                        triggerBeatWrite(currentProject, currentProject.currentBeatIndex)
                    },
                    onAdvanceBeat = {
                        haptics.perform(HapticPattern.Pop)
                        val maxIdx = currentProject.bible?.beats?.size ?: 0
                        val nextIdx = (currentProject.currentBeatIndex + 1).coerceAtMost(maxIdx)
                        scope.launch {
                            storyRepo.saveProject(currentProject.copy(currentBeatIndex = nextIdx))
                            toaster.show("Advanced to Beat ${nextIdx + 1}")
                        }
                    },
                )
            }
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding()),
        ) {
            if (currentProject == null) {
                // ========================================================
                // EDITORIAL STORY LIBRARY VIEW
                // ========================================================
                StoryLibraryShelf(
                    projects = projects,
                    listState = lazyListState,
                    onCreateStory = {
                        haptics.perform(HapticPattern.Tick)
                        newTitle = ""
                        newPremise = ""
                        newGenre = ""
                        newTone = ""
                        newArchitectModelId = storyRepo.getLastArchitectModelId() ?: activeAssistant?.chatModelId ?: settings.chatModelId
                        newProseModelId = storyRepo.getLastProseModelId() ?: activeAssistant?.chatModelId ?: settings.chatModelId
                        showNewStorySheet = true
                    },
                    onOpenProject = { project ->
                        haptics.perform(HapticPattern.Tick)
                        selectedProjectId = project.id
                    },
                    onDeleteProject = { project ->
                        haptics.perform(HapticPattern.Pop)
                        projectToDelete = project
                    },
                )
            } else {
                // ========================================================
                // EXPRESSIVE PILL TAB BAR (WITH NEIGHBOR FLINCH)
                // ========================================================
                StudioPillTabBar(
                    tabs = listOf(
                        "Manuscript" to Icons.AutoMirrored.Rounded.MenuBook,
                        "Bible" to Icons.Rounded.AutoAwesome,
                        "Director" to Icons.Rounded.Chat,
                    ),
                    selectedIndex = selectedTabIndex,
                    onSelect = {
                        haptics.perform(HapticPattern.Selection)
                        selectedTabIndex = it
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )

                AnimatedContent(
                    targetState = selectedTabIndex,
                    transitionSpec = {
                        fadeIn(StudioMotion.effects()) togetherWith fadeOut(StudioMotion.effects())
                    },
                    label = "story_workspace_tab",
                    modifier = Modifier.weight(1f),
                ) { tab ->
                    when (tab) {
                        0 -> {
                            // ========================================================
                            // TAB 0: DISTRACTION-FREE MANUSCRIPT READER & WRITER
                            // ========================================================
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                state = lazyListState,
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 148.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                item(key = "manuscript_card") {
                                    Surface(
                                        shape = StudioShapes.CardLarge,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        SelectionContainer {
                                            Column(
                                                modifier = Modifier.padding(22.dp),
                                                verticalArrangement = Arrangement.spacedBy(18.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.Top,
                                                ) {
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Text(
                                                            text = currentProject.title,
                                                            style = MaterialTheme.typography.headlineMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            fontFamily = FontFamily.Serif,
                                                        )
                                                        FlowRow(
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                                        ) {
                                                            if (currentProject.genre.isNotBlank()) EditorialPill(currentProject.genre)
                                                            if (currentProject.tone.isNotBlank()) EditorialPill(currentProject.tone)
                                                            StudioStatusPill(
                                                                text = "${currentProject.totalWords} words",
                                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            )
                                                        }
                                                    }

                                                    val beats = currentProject.bible?.beats ?: emptyList()
                                                    if (beats.any { it.content.isNotBlank() }) {
                                                        FilledTonalIconButton(
                                                            onClick = {
                                                                haptics.perform(HapticPattern.Tick)
                                                                val manuscriptText = buildString {
                                                                    appendLine("# ${currentProject.title}")
                                                                    appendLine("Genre: ${currentProject.genre} • Tone: ${currentProject.tone}")
                                                                    appendLine()
                                                                    beats.forEach { beat ->
                                                                        if (beat.content.isNotBlank()) {
                                                                            appendLine("## Beat ${beat.index + 1}: ${beat.title}")
                                                                            appendLine()
                                                                            appendLine(beat.content)
                                                                            appendLine()
                                                                        }
                                                                    }
                                                                }.trim()
                                                                context.writeClipboardText(manuscriptText)
                                                                toaster.show("Manuscript copied to clipboard")
                                                            },
                                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                                contentColor = MaterialTheme.colorScheme.primary,
                                                            ),
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.ContentCopy,
                                                                contentDescription = "Copy manuscript",
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                        }
                                                    }
                                                }

                                                val beats = currentProject.bible?.beats ?: emptyList()
                                                if (beats.isEmpty()) {
                                                    Column(
                                                        modifier = Modifier.padding(vertical = 8.dp),
                                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                                    ) {
                                                        Text(
                                                            text = currentProject.premise,
                                                            style = MaterialTheme.typography.bodyLarge,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            lineHeight = 24.sp,
                                                        )

                                                        if (!currentProject.lastError.isNullOrBlank()) {
                                                            StoryErrorBanner(currentProject.lastError.orEmpty())
                                                        }

                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Button(
                                                                onClick = {
                                                                    haptics.perform(HapticPattern.Pop)
                                                                    scope.launch {
                                                                        isGeneratingBible = true
                                                                        toaster.show("Architect model building Story Bible & Beats…")
                                                                        storyRepo.generateStoryBible(currentProject.id).onSuccess {
                                                                            toaster.show("Story Bible generated successfully!", type = ToastType.Success)
                                                                        }.onFailure {
                                                                            toaster.show("Error: ${it.message}", type = ToastType.Error)
                                                                        }
                                                                        isGeneratingBible = false
                                                                    }
                                                                },
                                                                enabled = !isGeneratingBible,
                                                                shapes = ButtonDefaults.shapes(
                                                                    shape = StudioShapes.Pill,
                                                                    pressedShape = StudioSquircleShape(14.dp),
                                                                ),
                                                            ) {
                                                                if (isGeneratingBible) {
                                                                    LoadingIndicator(
                                                                        modifier = Modifier.size(18.dp),
                                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                                    )
                                                                    Spacer(Modifier.width(8.dp))
                                                                    Text("Building Bible…")
                                                                } else {
                                                                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                                                    Spacer(Modifier.width(6.dp))
                                                                    Text(
                                                                        if (currentProject.lastError != null) "Retry Story Bible"
                                                                        else "Generate Story Bible",
                                                                    )
                                                                }
                                                            }

                                                            if (isGeneratingBible) {
                                                                Button(
                                                                    onClick = {
                                                                        haptics.perform(HapticPattern.Pop)
                                                                        storyRepo.cancelGeneration(currentProject.id)
                                                                        isGeneratingBible = false
                                                                        toaster.show("Generation cancelled")
                                                                    },
                                                                    colors = ButtonDefaults.buttonColors(
                                                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                                                    ),
                                                                    shape = StudioShapes.Pill,
                                                                ) {
                                                                    Text("Cancel")
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                                                        beats.forEach { beat ->
                                                            if (beat.content.isNotBlank()) {
                                                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                                    Row(
                                                                        modifier = Modifier.fillMaxWidth(),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                    ) {
                                                                        HorizontalDivider(
                                                                            modifier = Modifier.weight(1f),
                                                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                                                        )
                                                                        Surface(
                                                                            shape = StudioShapes.Pill,
                                                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                                        ) {
                                                                            Row(
                                                                                verticalAlignment = Alignment.CenterVertically,
                                                                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                                                                            ) {
                                                                                Text(
                                                                                    text = "Beat ${beat.index + 1}: ${beat.title} • ${beat.wordsWritten}w",
                                                                                    style = MaterialTheme.typography.labelSmall,
                                                                                    fontWeight = FontWeight.Bold,
                                                                                    color = MaterialTheme.colorScheme.primary,
                                                                                    maxLines = 1,
                                                                                    overflow = TextOverflow.Ellipsis,
                                                                                )
                                                                                IconButton(
                                                                                    onClick = {
                                                                                        haptics.perform(HapticPattern.Tick)
                                                                                        context.writeClipboardText(beat.content)
                                                                                        toaster.show("Beat ${beat.index + 1} copied")
                                                                                    },
                                                                                    modifier = Modifier.size(24.dp),
                                                                                ) {
                                                                                    Icon(
                                                                                        Icons.Rounded.ContentCopy,
                                                                                        contentDescription = "Copy beat",
                                                                                        modifier = Modifier.size(13.dp),
                                                                                        tint = MaterialTheme.colorScheme.primary,
                                                                                    )
                                                                                }
                                                                                IconButton(
                                                                                    onClick = {
                                                                                        haptics.perform(HapticPattern.Pop)
                                                                                        triggerBeatWrite(currentProject, beat.index)
                                                                                    },
                                                                                    enabled = !isGenerating && !isGeneratingBible,
                                                                                    modifier = Modifier.size(24.dp),
                                                                                ) {
                                                                                    Icon(
                                                                                        Icons.Rounded.Refresh,
                                                                                        contentDescription = "Regenerate beat",
                                                                                        modifier = Modifier.size(14.dp),
                                                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                                    )
                                                                                }
                                                                            }
                                                                        }
                                                                        HorizontalDivider(
                                                                            modifier = Modifier.weight(1f),
                                                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                                                        )
                                                                    }

                                                                    if (!beat.reasoningContent.isNullOrBlank()) {
                                                                        val rKey = "beat_${beat.index}"
                                                                        StoryReasoningCard(
                                                                            reasoning = beat.reasoningContent,
                                                                            isStreaming = false,
                                                                            expanded = rKey in expandedReasoningIds,
                                                                            onToggle = {
                                                                                haptics.perform(HapticPattern.Selection)
                                                                                expandedReasoningIds = if (rKey in expandedReasoningIds) {
                                                                                    expandedReasoningIds - rKey
                                                                                } else expandedReasoningIds + rKey
                                                                            },
                                                                        )
                                                                    }
                                                                    MarkdownBlock(
                                                                        content = beat.content,
                                                                        style = MaterialTheme.typography.bodyLarge.copy(
                                                                            lineHeight = 27.sp,
                                                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                                                                        ),
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        if (isGenerating && activeProseReasoning.isNotBlank()) {
                                                            StoryReasoningCard(
                                                                reasoning = activeProseReasoning,
                                                                isStreaming = true,
                                                                expanded = true,
                                                                onToggle = {},
                                                            )
                                                        }
                                                        if (isGenerating && activeProseChunk.isNotBlank()) {
                                                            MarkdownBlock(
                                                                content = activeProseChunk,
                                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                                    lineHeight = 27.sp,
                                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.95f),
                                                                ),
                                                                streamingTextReveal = true,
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

                        1 -> {
                            // ========================================================
                            // TAB 1: STRUCTURED STORY BIBLE VIEW
                            // ========================================================
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                state = lazyListState,
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                val bible = currentProject.bible
                                if (bible == null) {
                                    item(key = "bible_empty") {
                                        Surface(
                                            shape = StudioShapes.Hero,
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(24.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                            ) {
                                                if (isGeneratingBible) {
                                                    LoadingIndicator(
                                                        modifier = Modifier.size(56.dp),
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                } else {
                                                    StudioShapeBadge(
                                                        polygon = MaterialShapes.Cookie6Sided,
                                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                        size = 58.dp,
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.AutoAwesome,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.size(26.dp),
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = if (isGeneratingBible) "Architect Drafting Story Bible…" else "Story Bible Not Built Yet",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Text(
                                                    text = currentProject.premise,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                if (!currentProject.lastError.isNullOrBlank()) {
                                                    StoryErrorBanner(currentProject.lastError.orEmpty())
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = {
                                                            haptics.perform(HapticPattern.Pop)
                                                            scope.launch {
                                                                isGeneratingBible = true
                                                                toaster.show("Architect model building Story Bible & Beats…")
                                                                storyRepo.generateStoryBible(currentProject.id).onSuccess {
                                                                    toaster.show("Story Bible generated successfully!", type = ToastType.Success)
                                                                }.onFailure {
                                                                    toaster.show("Error: ${it.message}", type = ToastType.Error)
                                                                }
                                                                isGeneratingBible = false
                                                            }
                                                        },
                                                        enabled = !isGeneratingBible,
                                                        shape = StudioShapes.Pill,
                                                    ) {
                                                        Text(
                                                            if (currentProject.lastError != null) "Retry Generating Story Bible"
                                                            else "Generate Story Bible & Beats",
                                                        )
                                                    }
                                                    if (isGeneratingBible) {
                                                        Button(
                                                            onClick = {
                                                                haptics.perform(HapticPattern.Pop)
                                                                storyRepo.cancelGeneration(currentProject.id)
                                                                isGeneratingBible = false
                                                                toaster.show("Generation cancelled")
                                                            },
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                                            ),
                                                            shape = StudioShapes.Pill,
                                                        ) {
                                                            Text("Cancel")
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    // Tucked-Corner Premise Hero Card
                                    item(key = "bible_hero") {
                                        Surface(
                                            shape = StudioShapes.Hero,
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            SelectionContainer {
                                                Column(
                                                    modifier = Modifier.padding(22.dp),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.Top,
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = bible.title,
                                                                style = MaterialTheme.typography.headlineSmall,
                                                                fontFamily = FontFamily.Serif,
                                                                fontWeight = FontWeight.Bold,
                                                            )
                                                            FlowRow(
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                modifier = Modifier.padding(top = 6.dp),
                                                            ) {
                                                                if (bible.genre.isNotBlank()) EditorialPill(bible.genre)
                                                                if (bible.tone.isNotBlank()) EditorialPill(bible.tone)
                                                            }
                                                        }

                                                        FilledTonalIconButton(
                                                            onClick = {
                                                                haptics.perform(HapticPattern.Tick)
                                                                val bibleText = buildString {
                                                                    appendLine("# ${currentProject.title} — Story Bible")
                                                                    appendLine("Premise: ${currentProject.premise}")
                                                                    appendLine("Genre: ${currentProject.genre} • Tone: ${currentProject.tone}")
                                                                    appendLine("Style Guidelines: ${bible.styleGuidelines}")
                                                                    appendLine()
                                                                    appendLine("## Characters")
                                                                    bible.characters.forEach {
                                                                        appendLine("- ${it.name} (${it.role}): ${it.description} Motive: ${it.motive}")
                                                                    }
                                                                    if (bible.worldRules.isNotEmpty()) {
                                                                        appendLine()
                                                                        appendLine("## Setting & Narrative Rules")
                                                                        bible.worldRules.forEach { appendLine("- $it") }
                                                                    }
                                                                    if (bible.beats.isNotEmpty()) {
                                                                        appendLine()
                                                                        appendLine("## Beats Outline")
                                                                        bible.beats.forEach { beat ->
                                                                            appendLine("${beat.index + 1}. ${beat.title} [${beat.status}] (~${beat.targetWords} words)")
                                                                            appendLine("   Objective: ${beat.objective}")
                                                                        }
                                                                    }
                                                                }.trim()
                                                                context.writeClipboardText(bibleText)
                                                                toaster.show("Story Bible copied to clipboard")
                                                            },
                                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f),
                                                                contentColor = MaterialTheme.colorScheme.primary,
                                                            ),
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.ContentCopy,
                                                                contentDescription = "Copy Story Bible",
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                        }
                                                    }

                                                    Text(
                                                        text = bible.premise,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        lineHeight = 22.sp,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Grouped Collapsible Characters Roster
                                    item(key = "bible_chars") {
                                        CollapsibleBibleCard(
                                            title = "Character Roster (${bible.characters.size})",
                                            expanded = charactersExpanded,
                                            onToggle = {
                                                haptics.perform(HapticPattern.Selection)
                                                charactersExpanded = !charactersExpanded
                                            },
                                        ) {
                                            SelectionContainer {
                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.End,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Button(
                                                            onClick = {
                                                                if (!isGeneratingAvatars) {
                                                                    haptics.perform(HapticPattern.Pop)
                                                                    isGeneratingAvatars = true
                                                                    avatarProgressText = "0/${bible.characters.size}"
                                                                    scope.launch {
                                                                        storyRepo.generateCharacterAvatars(
                                                                            projectId = currentProject.id,
                                                                            onProgress = { done, total -> avatarProgressText = "$done/$total" },
                                                                        ).onSuccess {
                                                                            toaster.show("Character profiles generated!", type = ToastType.Success)
                                                                        }.onFailure { err ->
                                                                            toaster.show("Avatar error: ${err.message}", type = ToastType.Error)
                                                                        }
                                                                        isGeneratingAvatars = false
                                                                        avatarProgressText = ""
                                                                    }
                                                                }
                                                            },
                                                            enabled = !isGeneratingAvatars && bible.characters.isNotEmpty(),
                                                            shape = StudioShapes.Pill,
                                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                                            modifier = Modifier.height(36.dp),
                                                        ) {
                                                            if (isGeneratingAvatars) {
                                                                LoadingIndicator(
                                                                    modifier = Modifier.size(16.dp),
                                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                                )
                                                                Spacer(Modifier.width(6.dp))
                                                                Text("Generating $avatarProgressText…", style = MaterialTheme.typography.labelMedium)
                                                            } else {
                                                                Icon(Icons.Rounded.Image, null, modifier = Modifier.size(15.dp))
                                                                Spacer(Modifier.width(6.dp))
                                                                Text("Generate Profiles", style = MaterialTheme.typography.labelMedium)
                                                            }
                                                        }
                                                    }
                                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    bible.characters.forEachIndexed { idx, char ->
                                                        Surface(
                                                            shape = studioGroupedItemShape(idx, bible.characters.size, outer = 20.dp, inner = 6.dp),
                                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                                            modifier = Modifier.fillMaxWidth(),
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(14.dp),
                                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                                verticalAlignment = Alignment.Top,
                                                            ) {
                                                                if (!char.avatarPath.isNullOrBlank() && File(char.avatarPath).exists()) {
                                                                    AsyncImage(
                                                                        model = File(char.avatarPath),
                                                                        contentDescription = "${char.name} portrait",
                                                                        contentScale = ContentScale.Crop,
                                                                        modifier = Modifier
                                                                            .size(48.dp)
                                                                            .clip(CircleShape)
                                                                            .clickable {
                                                                                haptics.perform(HapticPattern.Tick)
                                                                                previewCharacter = char
                                                                            },
                                                                    )
                                                                } else {
                                                                    StudioShapeBadge(
                                                                        polygon = if (idx % 2 == 0) MaterialShapes.Cookie6Sided else MaterialShapes.Clover4Leaf,
                                                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                                        size = 44.dp,
                                                                    ) {
                                                                        Text(
                                                                            text = (char.name.firstOrNull() ?: '?').uppercase(),
                                                                            style = MaterialTheme.typography.labelLarge,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                        )
                                                                    }
                                                                }
                                                                Column(
                                                                    modifier = Modifier.weight(1f),
                                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                                ) {
                                                                    Row(
                                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                    ) {
                                                                        Text(
                                                                            text = char.name,
                                                                            style = MaterialTheme.typography.titleSmall,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = MaterialTheme.colorScheme.primary,
                                                                        )
                                                                        if (char.role.isNotBlank()) EditorialPill(char.role)
                                                                    }
                                                                    if (char.description.isNotBlank()) {
                                                                        Text(
                                                                            text = char.description,
                                                                            style = MaterialTheme.typography.bodySmall,
                                                                        )
                                                                    }
                                                                    if (char.motive.isNotBlank()) {
                                                                        Text(
                                                                            text = "Motive: ${char.motive}",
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
                                        }
                                    }

                                    // Collapsible World Rules & Style Guidelines
                                    item(key = "bible_rules") {
                                        CollapsibleBibleCard(
                                            title = "World Rules & Voice",
                                            expanded = rulesExpanded,
                                            onToggle = {
                                                haptics.perform(HapticPattern.Selection)
                                                rulesExpanded = !rulesExpanded
                                            },
                                        ) {
                                            SelectionContainer {
                                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Text(
                                                        text = bible.styleGuidelines,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        lineHeight = 20.sp,
                                                    )
                                                    if (bible.worldRules.isNotEmpty()) {
                                                        FlowRow(
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                                        ) {
                                                            bible.worldRules.forEach { rule ->
                                                                Surface(
                                                                    shape = StudioShapes.CardSmall,
                                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                                ) {
                                                                    Text(
                                                                        text = rule,
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Collapsible Interactive Beat Timeline
                                    item(key = "bible_beats") {
                                        CollapsibleBibleCard(
                                            title = "Beat Timeline (${bible.beats.size})",
                                            expanded = beatsExpanded,
                                            onToggle = {
                                                haptics.perform(HapticPattern.Selection)
                                                beatsExpanded = !beatsExpanded
                                            },
                                        ) {
                                            SelectionContainer {
                                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    bible.beats.forEachIndexed { idx, beat ->
                                                        BeatTimelineRow(
                                                            beat = beat,
                                                            index = idx,
                                                            total = bible.beats.size,
                                                            isCurrent = beat.index == currentProject.currentBeatIndex,
                                                            isGenerating = isGenerating || isGeneratingBible,
                                                            onWriteOrJump = {
                                                                haptics.perform(HapticPattern.Pop)
                                                                scope.launch {
                                                                    storyRepo.saveProject(currentProject.copy(currentBeatIndex = beat.index))
                                                                }
                                                                selectedTabIndex = 0
                                                                triggerBeatWrite(currentProject, beat.index)
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            // ========================================================
                            // TAB 2: EXPRESSIVE DIRECTOR CHAT (RELAY M3E)
                            // ========================================================
                            val ds = currentProject.directorSettings
                            val effectiveDirectorModelId = ds.modelId ?: storyAssistant?.chatModelId ?: settings.chatModelId
                            val effectiveDirectorModel = remember(effectiveDirectorModelId, settings.providers) {
                                settings.findModelById(effectiveDirectorModelId)
                            }
                            val directorReasoningTokens = ds.directorThinkingBudget ?: 0
                            val directorReasoningLevel = ReasoningLevel.fromBudgetTokens(directorReasoningTokens)

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .navigationBarsPadding()
                                    .imePadding(),
                            ) {
                                // Expressive Header with REAL Assistant Avatar, Dynamic Name & Corner Settings Button
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = StudioShapes.CardMedium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            UIAvatar(
                                                name = storyAssistant?.name ?: "Assistant",
                                                value = storyAssistant?.avatar ?: me.rerere.rikkahub.data.model.Avatar.Dummy,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = storyAssistant?.name ?: "Assistant",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                val statusParts = buildList {
                                                    add("Story Director")
                                                    if (ds.enableMemory) add(if (ds.enableMemoryEdit) "Memory R/W" else "Memory")
                                                    effectiveDirectorModel?.displayName?.let { add(it) }
                                                }
                                                Text(
                                                    text = statusParts.joinToString(" • "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isDirectorStreaming) {
                                                LoadingIndicator(
                                                    modifier = Modifier.size(22.dp),
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            FilledTonalIconButton(
                                                onClick = {
                                                    haptics.perform(HapticPattern.Selection)
                                                    showDirectorSettingsSheet = true
                                                },
                                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                                ),
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Tune,
                                                    contentDescription = "Director & Story Settings",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = bibleUpdatedBannerVisible) {
                                    Surface(
                                        shape = StudioShapes.Pill,
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "Story Bible synced from Director Chat!",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.weight(1f),
                                            )
                                            TextButton(
                                                onClick = {
                                                    bibleUpdatedBannerVisible = false
                                                    selectedTabIndex = 1
                                                },
                                            ) {
                                                Text("View Bible")
                                            }
                                        }
                                    }
                                }

                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    state = directorChatListState,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (currentProject.directorChat.isEmpty()) {
                                        item {
                                            Surface(
                                                shape = StudioShapes.Hero,
                                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(24.dp),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                    ) {
                                                        UIAvatar(
                                                            name = storyAssistant?.name ?: "Assistant",
                                                            value = storyAssistant?.avatar ?: me.rerere.rikkahub.data.model.Avatar.Dummy,
                                                            modifier = Modifier
                                                                .size(44.dp)
                                                                .clip(CircleShape),
                                                        )
                                                        Text(
                                                            text = "Talk to ${storyAssistant?.name ?: "your assistant"}",
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                    }
                                                    Text(
                                                        text = "Brainstorm characters, change world rules, suggest plot twists, attach reference images, or steer future beats. Requested Story Bible changes apply automatically!",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        lineHeight = 20.sp,
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        items(currentProject.directorChat, key = { it.id }) { msg ->
                                            val isUser = msg.role == "user"
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                if (!isUser) {
                                                    UIAvatar(
                                                        name = storyAssistant?.name ?: "Assistant",
                                                        value = storyAssistant?.avatar ?: me.rerere.rikkahub.data.model.Avatar.Dummy,
                                                        modifier = Modifier
                                                            .padding(top = 4.dp, end = 8.dp)
                                                            .size(30.dp)
                                                            .clip(CircleShape),
                                                    )
                                                }
                                                Surface(
                                                    shape = if (isUser) {
                                                        StudioSquircleShape(22.dp, 22.dp, 6.dp, 22.dp)
                                                    } else {
                                                        StudioSquircleShape(22.dp, 22.dp, 22.dp, 6.dp)
                                                    },
                                                    color = if (isUser) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerLow
                                                    },
                                                    modifier = Modifier.fillMaxWidth(if (isUser) 0.84f else 0.88f),
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(14.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text(
                                                                text = if (isUser) "You" else buildString {
                                                                    append(storyAssistant?.name ?: "Director")
                                                                    if (!msg.modelName.isNullOrBlank()) append(" • ${msg.modelName}")
                                                                },
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f),
                                                            )
                                                            IconButton(
                                                                onClick = {
                                                                    haptics.perform(HapticPattern.Tick)
                                                                    context.writeClipboardText(msg.content)
                                                                    toaster.show("Message copied to clipboard")
                                                                },
                                                                modifier = Modifier.size(24.dp),
                                                            ) {
                                                                Icon(
                                                                    Icons.Rounded.ContentCopy,
                                                                    contentDescription = "Copy message",
                                                                    modifier = Modifier.size(14.dp),
                                                                    tint = if (isUser) {
                                                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                                                    } else {
                                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                                                    },
                                                                )
                                                            }
                                                        }

                                                        if (msg.attachmentPaths.isNotEmpty()) {
                                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                items(msg.attachmentPaths) { uriStr ->
                                                                    AsyncImage(
                                                                        model = Uri.parse(uriStr),
                                                                        contentDescription = "Attachment",
                                                                        contentScale = ContentScale.Crop,
                                                                        modifier = Modifier
                                                                            .size(72.dp)
                                                                            .clip(StudioShapes.CardSmall),
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        if (!isUser && !msg.reasoning.isNullOrBlank()) {
                                                            StoryReasoningCard(
                                                                reasoning = msg.reasoning,
                                                                isStreaming = false,
                                                                expanded = msg.id in expandedReasoningIds,
                                                                onToggle = {
                                                                    haptics.perform(HapticPattern.Selection)
                                                                    expandedReasoningIds = if (msg.id in expandedReasoningIds) {
                                                                        expandedReasoningIds - msg.id
                                                                    } else expandedReasoningIds + msg.id
                                                                },
                                                            )
                                                        }

                                                        SelectionContainer {
                                                            MarkdownBlock(
                                                                content = msg.content,
                                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                                    color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                                    lineHeight = 22.sp,
                                                                ),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (isDirectorStreaming && (activeDirectorChunk.isNotBlank() || activeDirectorReasoning.isNotBlank())) {
                                        item(key = "director_streaming") {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.Start,
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                UIAvatar(
                                                    name = storyAssistant?.name ?: "Assistant",
                                                    value = storyAssistant?.avatar ?: me.rerere.rikkahub.data.model.Avatar.Dummy,
                                                    modifier = Modifier
                                                        .padding(top = 4.dp, end = 8.dp)
                                                        .size(30.dp)
                                                        .clip(CircleShape),
                                                )
                                                Surface(
                                                    shape = StudioSquircleShape(22.dp, 22.dp, 22.dp, 6.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                    modifier = Modifier.fillMaxWidth(0.88f),
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(14.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Text(
                                                            text = storyAssistant?.name ?: "Director",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                        )
                                                        if (activeDirectorReasoning.isNotBlank()) {
                                                            StoryReasoningCard(
                                                                reasoning = activeDirectorReasoning,
                                                                isStreaming = true,
                                                                expanded = true,
                                                                onToggle = {},
                                                            )
                                                        }
                                                        if (activeDirectorChunk.isNotBlank()) {
                                                            MarkdownBlock(
                                                                content = activeDirectorChunk,
                                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                                    color = MaterialTheme.colorScheme.onSurface,
                                                                    lineHeight = 22.sp,
                                                                ),
                                                                streamingTextReveal = true,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Ported Expressive Floating Composer (Attach, Thinking, Model, Input, Send)
                                Surface(
                                    shape = StudioShapes.Dock,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shadowElevation = 6.dp,
                                    tonalElevation = 4.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (directorAttachments.isNotEmpty()) {
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                contentPadding = PaddingValues(horizontal = 4.dp),
                                            ) {
                                                items(directorAttachments) { uriStr ->
                                                    Box(modifier = Modifier.size(56.dp)) {
                                                        AsyncImage(
                                                            model = Uri.parse(uriStr),
                                                            contentDescription = "Pending attachment",
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .clip(StudioShapes.CardSmall),
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .padding(2.dp)
                                                                .size(18.dp)
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.72f))
                                                                .clickable {
                                                                    directorAttachments = directorAttachments - uriStr
                                                                },
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.Close,
                                                                contentDescription = "Remove image",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(12.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            OutlinedTextField(
                                                value = directorInputText,
                                                onValueChange = { directorInputText = it },
                                                placeholder = {
                                                    Text(
                                                        text = "Talk to ${storyAssistant?.name ?: "assistant"} about the story…",
                                                        style = MaterialTheme.typography.bodySmall,
                                                    )
                                                },
                                                shape = StudioShapes.Pill,
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    unfocusedBorderColor = Color.Transparent,
                                                    focusedBorderColor = Color.Transparent,
                                                ),
                                                modifier = Modifier.weight(1f),
                                                maxLines = 4,
                                            )

                                            val canSend = (directorInputText.isNotBlank() || directorAttachments.isNotEmpty()) && !isDirectorStreaming
                                            IconButton(
                                                onClick = {
                                                    val text = directorInputText.trim()
                                                    val atts = directorAttachments
                                                    if ((text.isNotBlank() || atts.isNotEmpty()) && !isDirectorStreaming) {
                                                        haptics.perform(HapticPattern.Pop)
                                                        directorInputText = ""
                                                        directorAttachments = emptyList()
                                                        isDirectorStreaming = true
                                                        activeDirectorChunk = ""
                                                        activeDirectorReasoning = ""
                                                        bibleUpdatedBannerVisible = false
                                                        scope.launch {
                                                            storyRepo.sendDirectorMessage(
                                                                projectId = currentProject.id,
                                                                userMessage = text,
                                                                attachmentUris = atts,
                                                                onChunk = { delta -> activeDirectorChunk += delta },
                                                                onReasoningChunk = { delta -> activeDirectorReasoning += delta },
                                                            ).onSuccess { msg ->
                                                                activeDirectorChunk = ""
                                                                activeDirectorReasoning = ""
                                                                if (msg.content.contains("updated_bible", ignoreCase = true) ||
                                                                    msg.content.contains("\"beats\"")
                                                                ) {
                                                                    bibleUpdatedBannerVisible = true
                                                                    toaster.show("Story Bible updated from Director Chat!", type = ToastType.Success)
                                                                }
                                                            }.onFailure { err ->
                                                                toaster.show("Director Chat error: ${err.message}", type = ToastType.Error)
                                                            }
                                                            isDirectorStreaming = false
                                                        }
                                                    }
                                                },
                                                enabled = canSend,
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (canSend) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    ),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                                    contentDescription = "Send",
                                                    tint = if (canSend) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }

                                        // Bottom Composer Toolbar: + Attach, Thinking Effort, Quick Model Switcher
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            FilledTonalIconButton(
                                                onClick = {
                                                    haptics.perform(HapticPattern.Selection)
                                                    directorImagePicker.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                                    )
                                                },
                                                modifier = Modifier.size(32.dp),
                                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                                ),
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Add,
                                                    contentDescription = "Attach image",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }

                                            Surface(
                                                onClick = {
                                                    haptics.perform(HapticPattern.Selection)
                                                    showDirectorReasoningPicker = true
                                                },
                                                shape = StudioShapes.Pill,
                                                color = if (directorReasoningLevel.isEnabled) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Psychology,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp),
                                                        tint = if (directorReasoningLevel.isEnabled) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                    )
                                                    Text(
                                                        text = if (directorReasoningLevel.isEnabled) directorReasoningLevel.name.lowercase().replaceFirstChar { it.uppercase() } else "Think",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (directorReasoningLevel.isEnabled) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                    )
                                                }
                                            }

                                            Spacer(Modifier.weight(1f))

                                            ModelSelector(
                                                modelId = effectiveDirectorModelId,
                                                type = ModelType.CHAT,
                                                onSelect = { model ->
                                                    scope.launch {
                                                        storyRepo.updateDirectorSettings(
                                                            currentProject.id,
                                                            ds.copy(modelId = model.id),
                                                        )
                                                    }
                                                },
                                                providers = settings.providers,
                                            )
                                        }
                                    }
                                }
                            }

                            if (showDirectorReasoningPicker) {
                                ReasoningPicker(
                                    model = effectiveDirectorModel,
                                    reasoningTokens = directorReasoningTokens,
                                    onDismissRequest = { showDirectorReasoningPicker = false },
                                    onUpdateReasoningTokens = { tokens ->
                                        scope.launch {
                                            storyRepo.updateDirectorSettings(
                                                currentProject.id,
                                                ds.copy(directorThinkingBudget = tokens),
                                            )
                                        }
                                        showDirectorReasoningPicker = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ========================================================
    // NEW STORY EXPRESSIVE MODAL SHEET
    // ========================================================
    if (showNewStorySheet) {
        ModalBottomSheet(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = StudioShapes.Sheet,
            onDismissRequest = { showNewStorySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            dragHandle = { BottomSheetDefaults.DragHandle() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Create New Story",
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                // Group 1: Story details
                Surface(
                    shape = StudioShapes.CardMedium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            label = { Text("Story Title") },
                            shape = StudioShapes.CardSmall,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = newPremise,
                            onValueChange = { newPremise = it },
                            label = { Text("Premise / Core Idea") },
                            shape = StudioShapes.CardSmall,
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            maxLines = 5,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = newGenre,
                                onValueChange = { newGenre = it },
                                label = { Text("Genre") },
                                placeholder = { Text("Fantasy, Sci-Fi…") },
                                shape = StudioShapes.CardSmall,
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = newTone,
                                onValueChange = { newTone = it },
                                label = { Text("Tone") },
                                placeholder = { Text("Gritty, Playful…") },
                                shape = StudioShapes.CardSmall,
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                        }
                    }
                }

                // Group 2: Model selection
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Surface(
                        shape = studioGroupedItemShape(0, 2, outer = 20.dp, inner = 6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Architect Model", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                            ModelSelector(
                                modelId = newArchitectModelId ?: settings.chatModelId,
                                type = ModelType.CHAT,
                                onSelect = { newArchitectModelId = it.id },
                                providers = settings.providers,
                            )
                        }
                    }
                    Surface(
                        shape = studioGroupedItemShape(1, 2, outer = 20.dp, inner = 6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Prose Model", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                            ModelSelector(
                                modelId = newProseModelId ?: settings.chatModelId,
                                type = ModelType.CHAT,
                                onSelect = { newProseModelId = it.id },
                                providers = settings.providers,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { showNewStorySheet = false },
                        shape = StudioShapes.Pill,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (newPremise.isNotBlank()) {
                                haptics.perform(HapticPattern.Pop)
                                scope.launch {
                                    val p = storyRepo.createProject(
                                        title = newTitle.ifBlank { "Untitled Story" },
                                        premise = newPremise,
                                        genre = newGenre.ifBlank { "Fiction" },
                                        tone = newTone.ifBlank { "Engaging" },
                                        architectModelId = newArchitectModelId ?: settings.chatModelId,
                                        proseModelId = newProseModelId ?: settings.chatModelId,
                                        assistantId = settings.assistantId.toString(),
                                    )
                                    selectedProjectId = p.id
                                    showNewStorySheet = false
                                    toaster.show("Story created! Building Story Bible…")
                                    isGeneratingBible = true
                                    storyRepo.generateStoryBible(p.id).onSuccess {
                                        toaster.show("Story Bible generated successfully!", type = ToastType.Success)
                                    }.onFailure { err ->
                                        toaster.show("Story Bible generation failed: ${err.message}", type = ToastType.Error)
                                    }
                                    isGeneratingBible = false
                                }
                            }
                        },
                        enabled = newPremise.isNotBlank(),
                        shapes = ButtonDefaults.shapes(
                            shape = StudioShapes.Pill,
                            pressedShape = StudioSquircleShape(14.dp),
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Build Story Bible", fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(14.dp))
            }
        }
    }

    // Character Avatar Full-Size Preview Dialog
    previewCharacter?.let { char ->
        if (!char.avatarPath.isNullOrBlank()) {
            Dialog(
                onDismissRequest = { previewCharacter = null },
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.92f))
                        .clickable { previewCharacter = null },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp),
                    ) {
                        AsyncImage(
                            model = File(char.avatarPath),
                            contentDescription = char.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(StudioShapes.CardLarge),
                        )
                        Text(
                            text = char.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        if (char.role.isNotBlank()) {
                            Text(
                                text = char.role,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.78f),
                            )
                        }
                    }
                }
            }
        }
    }

    // Director & Story Settings Modal Bottom Sheet
    if (showDirectorSettingsSheet && currentProject != null) {
        val ds = currentProject.directorSettings
        val updateDs: (StoryDirectorSettings) -> Unit = { updated ->
            scope.launch { storyRepo.updateDirectorSettings(currentProject.id, updated) }
        }
        ModalBottomSheet(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = StudioShapes.Sheet,
            onDismissRequest = { showDirectorSettingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            dragHandle = { BottomSheetDefaults.DragHandle() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Director & Story Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                // Director Model
                Surface(
                    shape = StudioShapes.CardMedium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Director Model", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                        ModelSelector(
                            modelId = ds.modelId ?: storyAssistant?.chatModelId ?: settings.chatModelId,
                            type = ModelType.CHAT,
                            onSelect = { updateDs(ds.copy(modelId = it.id)) },
                            providers = settings.providers,
                        )
                    }
                }

                // Thinking Effort for Architect, Writer, and Director
                Surface(
                    shape = StudioShapes.CardMedium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Thinking Effort", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        ThinkingEffortChipRow(
                            label = "Architect (Story Bible)",
                            currentBudget = ds.architectThinkingBudget,
                            onSelect = { updateDs(ds.copy(architectThinkingBudget = it)) },
                        )
                        ThinkingEffortChipRow(
                            label = "Writer (Manuscript Prose)",
                            currentBudget = ds.proseThinkingBudget,
                            onSelect = { updateDs(ds.copy(proseThinkingBudget = it)) },
                        )
                        ThinkingEffortChipRow(
                            label = "Director (Chat)",
                            currentBudget = ds.directorThinkingBudget,
                            onSelect = { updateDs(ds.copy(directorThinkingBudget = it)) },
                        )
                    }
                }

                // Memory (ON by default) + collapsible Edit/Save memory (OFF by default)
                Surface(
                    shape = StudioShapes.CardMedium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val next = !ds.enableMemory
                                    updateDs(ds.copy(enableMemory = next, enableMemoryEdit = if (next) ds.enableMemoryEdit else false))
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Memory, null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Memory", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                                    Text(
                                        "Read ${storyAssistant?.name ?: "assistant"}'s memories",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(
                                checked = ds.enableMemory,
                                onCheckedChange = { next ->
                                    updateDs(ds.copy(enableMemory = next, enableMemoryEdit = if (next) ds.enableMemoryEdit else false))
                                },
                            )
                        }

                        AnimatedVisibility(visible = ds.enableMemory) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { updateDs(ds.copy(enableMemoryEdit = !ds.enableMemoryEdit)) }
                                    .padding(start = 42.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Edit / Save memory", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        "Allow creating & saving new memories",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = ds.enableMemoryEdit,
                                    onCheckedChange = { updateDs(ds.copy(enableMemoryEdit = it)) },
                                )
                            }
                        }
                    }
                }

                // Tools (all OFF by default)
                Surface(
                    shape = StudioShapes.CardMedium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Tools (off by default)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { updateDs(ds.copy(enableGenerativeUiTool = !ds.enableGenerativeUiTool)) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Dashboard, null, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("Generative UI", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("Structured cards & tables in chat", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = ds.enableGenerativeUiTool,
                                onCheckedChange = { updateDs(ds.copy(enableGenerativeUiTool = it)) },
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { updateDs(ds.copy(enableImageGenTool = !ds.enableImageGenTool)) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Image, null, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("Image Generation", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("Generate portraits & scenes in chat", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = ds.enableImageGenTool,
                                onCheckedChange = { updateDs(ds.copy(enableImageGenTool = it)) },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    projectToDelete?.let { proj ->
        LastChatDestructiveConfirmDialog(
            title = "Delete Story",
            consequence = "Are you sure you want to permanently delete \"${proj.title}\"? The entire manuscript, Story Bible, and director chat will be removed.",
            confirmLabel = "Delete",
            cancelLabel = "Cancel",
            onDismiss = { projectToDelete = null },
            onConfirm = {
                scope.launch {
                    storyRepo.deleteProject(proj.id)
                    if (selectedProjectId == proj.id) {
                        selectedProjectId = null
                    }
                    toaster.show("Story deleted")
                    projectToDelete = null
                }
            },
        )
    }
}

@Composable
private fun StoryLibraryShelf(
    projects: List<StoryProject>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onCreateStory: () -> Unit,
    onOpenProject: (StoryProject) -> Unit,
    onDeleteProject: (StoryProject) -> Unit,
) {
    val dateFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Tucked-corner Hero Story Creation Card
        item(key = "create_story_hero") {
            Surface(
                shape = StudioShapes.Hero,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Story Studio",
                                style = MaterialTheme.typography.headlineLarge,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "Draft multi-beat novels with an AI Story Bible, calm reader, and live director chat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                lineHeight = 19.sp,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        StudioShapeBadge(
                            polygon = MaterialShapes.Cookie6Sided,
                            containerColor = MaterialTheme.colorScheme.primary,
                            size = 54.dp,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    Button(
                        onClick = onCreateStory,
                        shapes = ButtonDefaults.shapes(
                            shape = StudioShapes.Pill,
                            pressedShape = StudioSquircleShape(14.dp),
                        ),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create Story", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item(key = "shelf_header") {
            Text(
                text = "Your Shelf (${projects.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }

        if (projects.isEmpty()) {
            item(key = "shelf_empty") {
                Surface(
                    shape = StudioShapes.CardLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .padding(32.dp)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No stories created yet. Tap Create Story above to begin.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            item(key = "shelf_grouped_list") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    projects.forEachIndexed { index, project ->
                        val beatsCount = project.bible?.beats?.size ?: 0
                        val completed = project.bible?.beats?.count { it.status == BeatStatus.Done } ?: 0
                        val progress = if (beatsCount > 0) (completed.toFloat() / beatsCount).coerceIn(0f, 1f) else 0f
                        val isWriting = project.status == StoryStatus.Writing

                        StudioSquishSurface(
                            onClick = { onOpenProject(project) },
                            shape = studioGroupedItemShape(index, projects.size, outer = 26.dp, inner = 8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            pressScale = 0.98f,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = project.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    StudioStatusPill(
                                        text = project.status.name,
                                        containerColor = when (project.status) {
                                            StoryStatus.Completed -> MaterialTheme.colorScheme.tertiaryContainer
                                            StoryStatus.Writing -> MaterialTheme.colorScheme.primaryContainer
                                            StoryStatus.Outlining -> MaterialTheme.colorScheme.secondaryContainer
                                            StoryStatus.Paused -> MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                        contentColor = when (project.status) {
                                            StoryStatus.Completed -> MaterialTheme.colorScheme.onTertiaryContainer
                                            StoryStatus.Writing -> MaterialTheme.colorScheme.onPrimaryContainer
                                            StoryStatus.Outlining -> MaterialTheme.colorScheme.onSecondaryContainer
                                            StoryStatus.Paused -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        pulsing = isWriting,
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (project.genre.isNotBlank()) EditorialPill(project.genre)
                                    if (project.tone.isNotBlank()) EditorialPill(project.tone)
                                }

                                Text(
                                    text = project.premise,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                if (beatsCount > 0) {
                                    LinearWavyProgressIndicator(
                                        progress = { progress },
                                        amplitude = { if (isWriting) 0.7f else 0f },
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = buildString {
                                            if (beatsCount > 0) append("Beat $completed/$beatsCount • ")
                                            append("${project.totalWords} words • ")
                                            append(dateFmt.format(Date(project.updatedAt)))
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { onDeleteProject(project) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Delete Story",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp),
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

@Composable
private fun StoryStudioFloatingDock(
    project: StoryProject,
    isGenerating: Boolean,
    isGeneratingBible: Boolean,
    steerText: String,
    isSteerDrawerOpen: Boolean,
    onSteerTextChange: (String) -> Unit,
    onToggleSteer: () -> Unit,
    onQueueSteer: () -> Unit,
    onCancel: () -> Unit,
    onPlayBeat: () -> Unit,
    onAdvanceBeat: () -> Unit,
) {
    val currentBeat = project.bible?.beats?.getOrNull(project.currentBeatIndex)
    val isAllDone = project.bible?.let { b ->
        b.beats.isNotEmpty() && project.currentBeatIndex >= b.beats.size
    } ?: false
    val isBusy = isGenerating || isGeneratingBible

    val statusTitle = when {
        isGeneratingBible -> "Building Story Bible…"
        project.bible == null -> "Story Bible Not Built"
        isAllDone -> "Novel Completed"
        currentBeat != null -> "Beat ${currentBeat.index + 1}: ${currentBeat.title}"
        else -> "Outlining"
    }

    val statusSubtitle = when {
        isGeneratingBible -> "Architect drafting characters & outline…"
        isGenerating -> "Writing prose • ${project.totalWords} words total"
        !project.lastError.isNullOrBlank() -> "Error: ${project.lastError}"
        isAllDone -> "All beats written • ${project.totalWords} words total"
        else -> "Ready • ${project.totalWords} words total"
    }

    val targetWords = currentBeat?.targetWords ?: 1000
    val progressFraction = if (targetWords > 0) {
        ((currentBeat?.wordsWritten ?: 0).toFloat() / targetWords).coerceIn(0f, 1f)
    } else 0f
    val waveAmp by animateFloatAsState(
        targetValue = if (isBusy) 1f else 0f,
        animationSpec = StudioMotion.effectsSlow(),
        label = "dock_wave_amp",
    )

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 6.dp,
        tonalElevation = 4.dp,
        shape = StudioShapes.Dock,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isBusy) {
                        LoadingIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        !project.lastError.isNullOrBlank() -> MaterialTheme.colorScheme.error
                                        isAllDone -> MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                ),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (!project.lastError.isNullOrBlank() && !isBusy) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Text(
                            text = statusSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (!project.lastError.isNullOrBlank() && !isBusy) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(onClick = onToggleSteer) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Steer note",
                            tint = if (isSteerDrawerOpen || steerText.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }

                    if (isBusy) {
                        FilledTonalIconButton(
                            onClick = onCancel,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ),
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Cancel Generation")
                        }
                    } else {
                        FilledTonalIconButton(
                            onClick = onPlayBeat,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Start Beat")
                        }

                        IconButton(onClick = onAdvanceBeat) {
                            Icon(
                                imageVector = Icons.Rounded.FastForward,
                                contentDescription = "Advance Beat",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            LinearWavyProgressIndicator(
                progress = { if (isGeneratingBible) 0.5f else progressFraction },
                amplitude = { waveAmp },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
            )

            ExpandableContent(visible = isSteerDrawerOpen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = steerText,
                        onValueChange = onSteerTextChange,
                        placeholder = {
                            Text(
                                text = "Steer next beat: e.g. 'Focus on dialogue'…",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                        shape = StudioShapes.Pill,
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    Button(
                        onClick = onQueueSteer,
                        shape = StudioShapes.Pill,
                    ) {
                        Text("Queue", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialPill(text: String) {
    Surface(
        shape = StudioShapes.Pill,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun StoryErrorBanner(error: String) {
    Surface(
        shape = StudioShapes.CardSmall,
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Generation Error",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error,
            )
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun CollapsibleBibleCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = StudioShapes.CardLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ExpandableContent(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun BeatTimelineRow(
    beat: StoryBeat,
    index: Int,
    total: Int,
    isCurrent: Boolean,
    isGenerating: Boolean,
    onWriteOrJump: () -> Unit,
) {
    Surface(
        shape = studioGroupedItemShape(index, total, outer = 20.dp, inner = 6.dp),
        color = if (isCurrent) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val badgePolygon = when (beat.status) {
                BeatStatus.Done -> MaterialShapes.Cookie9Sided
                BeatStatus.Writing -> MaterialShapes.SoftBurst
                BeatStatus.Failed -> MaterialShapes.Square
                BeatStatus.Queued -> MaterialShapes.Circle
            }
            val badgeColor = when (beat.status) {
                BeatStatus.Done -> MaterialTheme.colorScheme.tertiary
                BeatStatus.Writing -> MaterialTheme.colorScheme.primary
                BeatStatus.Failed -> MaterialTheme.colorScheme.error
                BeatStatus.Queued -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            StudioShapeBadge(
                polygon = badgePolygon,
                containerColor = badgeColor,
                size = 32.dp,
                spinning = beat.status == BeatStatus.Writing,
                spinDurationMs = 8_000,
            ) {
                when (beat.status) {
                    BeatStatus.Done -> Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiary,
                        modifier = Modifier.size(16.dp),
                    )
                    BeatStatus.Failed -> Icon(
                        Icons.Rounded.PriorityHigh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onError,
                        modifier = Modifier.size(16.dp),
                    )
                    else -> Text(
                        text = "${beat.index + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (beat.status == BeatStatus.Writing) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = beat.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = StudioShapes.Pill,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = beat.status.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    text = beat.objective,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            FilledTonalIconButton(
                onClick = onWriteOrJump,
                enabled = !isGenerating,
                modifier = Modifier.size(34.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Icon(
                    imageVector = if (beat.status == BeatStatus.Done) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                    contentDescription = if (beat.status == BeatStatus.Done) "Rewrite beat" else "Write beat",
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}


@Composable
private fun StoryReasoningCard(
    reasoning: String,
    isStreaming: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        shape = StudioShapes.CardSmall,
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !isStreaming, onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Psychology,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (isStreaming) "Thinking…" else "Thought process",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                if (!isStreaming) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            ExpandableContent(visible = expanded || isStreaming) {
                Text(
                    text = reasoning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun ThinkingEffortChipRow(
    label: String,
    currentBudget: Int?,
    onSelect: (Int?) -> Unit,
) {
    val options = listOf(
        "Off" to 0,
        "Auto" to -1,
        "Low" to 1024,
        "Med" to 4096,
        "High" to 12288,
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(options) { (name, budget) ->
                val selected = (currentBudget ?: 0) == budget
                FilterChip(
                    selected = selected,
                    onClick = { onSelect(budget) },
                    label = { Text(name, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }
    }
}
