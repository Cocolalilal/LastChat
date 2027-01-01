package me.rerere.rikkahub.ui.pages.studio

import android.text.format.Formatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.SecretKeyManager
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.repository.RecordingState
import me.rerere.rikkahub.data.repository.VoiceMemoItem
import me.rerere.rikkahub.data.repository.VoiceMemoRepository
import me.rerere.rikkahub.data.repository.VoicePlaybackManager
import me.rerere.rikkahub.data.repository.VoiceRecordingManager
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.nav.OneUITopAppBar
import me.rerere.rikkahub.ui.components.ui.LastChatDestructiveConfirmDialog
import me.rerere.rikkahub.ui.components.ui.ToastType
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.utils.extractJsonPayload
import me.rerere.rikkahub.utils.plus
import me.rerere.rikkahub.utils.writeClipboardText
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import org.koin.compose.koinInject
import java.io.File
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceMemosPage() {
    val context = LocalContext.current
    val haptics = rememberPremiumHaptics()
    val toaster = LocalToaster.current
    val scope = rememberCoroutineScope()

    val recordingManager = koinInject<VoiceRecordingManager>()
    val playbackManager = koinInject<VoicePlaybackManager>()
    val memoRepository = koinInject<VoiceMemoRepository>()
    val settingsStore = koinInject<SettingsStore>()
    val providerManager = koinInject<ProviderManager>()
    val secretKeyManager = koinInject<SecretKeyManager>()
    val httpClient = koinInject<OkHttpClient>()

    val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle()
    val recordings by memoRepository.recordingsFlow.collectAsStateWithLifecycle()

    val recState by recordingManager.recordingState.collectAsStateWithLifecycle()
    val elapsedTimeMs by recordingManager.elapsedTimeMs.collectAsStateWithLifecycle()
    val currentAmp by recordingManager.currentAmplitude.collectAsStateWithLifecycle()

    val isPlaying by playbackManager.isPlaying.collectAsStateWithLifecycle()
    val playPositionMs by playbackManager.currentPositionMs.collectAsStateWithLifecycle()
    val playDurationMs by playbackManager.durationMs.collectAsStateWithLifecycle()
    val playSpeed by playbackManager.speed.collectAsStateWithLifecycle()
    val currentPlayingFile by playbackManager.currentFile.collectAsStateWithLifecycle()

    var selectedMemo by remember { mutableStateOf<VoiceMemoItem?>(null) }
    var memoToDelete by remember { mutableStateOf<VoiceMemoItem?>(null) }
    var isTranscribing by remember { mutableStateOf(false) }
    var isProcessingAI by remember { mutableStateOf(false) }
    var insightTabIndex by remember { mutableIntStateOf(0) }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val lazyListState = rememberLazyListState()

    DisposableEffect(Unit) {
        onDispose { playbackManager.stop() }
    }

    LaunchedEffect(recordings) {
        if (selectedMemo == null && recordings.isNotEmpty()) {
            selectedMemo = recordings.first()
        } else if (selectedMemo != null) {
            selectedMemo = recordings.firstOrNull { it.id == selectedMemo?.id }
        }
    }

    // Reset insight tab smoothly when switching memos
    LaunchedEffect(selectedMemo?.id) {
        val m = selectedMemo
        insightTabIndex = when {
            m == null -> 0
            !m.summary.isNullOrBlank() || m.bulletPoints.isNotEmpty() -> 0
            m.actionItems.isNotEmpty() -> 1
            !m.transcript.isNullOrBlank() -> 2
            else -> 0
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            OneUITopAppBar(
                title = stringResource(R.string.studio_voice_title),
                scrollBehavior = scrollBehavior,
                navigationIcon = { BackButton() },
                actions = {
                    FilledTonalIconButton(
                        onClick = {
                            haptics.perform(HapticPattern.Tick)
                            memoRepository.refresh()
                            toaster.show("Refreshed recordings from device")
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                    }
                },
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(contentPadding),
            state = lazyListState,
            contentPadding = contentPadding + PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // ================================================================
            // 1. TUCKED-CORNER RECORDER HERO CARD
            // ================================================================
            item(key = "recorder_hero") {
                VoiceRecorderHeroCard(
                    recState = recState,
                    elapsedTimeMs = elapsedTimeMs,
                    currentAmp = currentAmp,
                    onDiscard = {
                        haptics.perform(HapticPattern.Tick)
                        recordingManager.discardRecording()
                        toaster.show("Recording discarded")
                    },
                    onToggleRecord = {
                        haptics.perform(HapticPattern.Pop)
                        if (recState == RecordingState.Idle) {
                            recordingManager.startRecording().onSuccess {
                                toaster.show("Recording saved to /sdcard/Recordings/LastChat/")
                            }.onFailure {
                                toaster.show("Failed to start recording: ${it.message}", type = ToastType.Error)
                            }
                        } else {
                            recordingManager.stopRecording().onSuccess { file ->
                                toaster.show("Audio saved: ${file.name}", type = ToastType.Success)
                                memoRepository.refresh()
                            }.onFailure {
                                toaster.show("Error saving: ${it.message}", type = ToastType.Error)
                            }
                        }
                    },
                    onTogglePause = {
                        haptics.perform(HapticPattern.Tick)
                        if (recState == RecordingState.Recording) {
                            recordingManager.pauseRecording()
                        } else if (recState == RecordingState.Paused) {
                            recordingManager.resumeRecording()
                        }
                    },
                )
            }

            // ================================================================
            // 2. NOW PLAYING, WAVY SCRUBBER & TABBED AI INSIGHTS
            // ================================================================
            val activeMemo = selectedMemo
            if (activeMemo != null) {
                item(key = "active_player_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Now Playing",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = Formatter.formatFileSize(context, activeMemo.sizeBytes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item(key = "active_player_card") {
                    val isThisPlaying = currentPlayingFile == activeMemo.audioFile && isPlaying
                    val effectiveDur = if (playDurationMs > 0L && currentPlayingFile == activeMemo.audioFile) {
                        playDurationMs
                    } else {
                        activeMemo.durationMs
                    }
                    val currentFraction = if (effectiveDur > 0L && currentPlayingFile == activeMemo.audioFile) {
                        (playPositionMs.toFloat() / effectiveDur).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val waveAmplitude by animateFloatAsState(
                        targetValue = if (isThisPlaying) 1f else 0f,
                        animationSpec = StudioMotion.effectsSlow(),
                        label = "playback_wave_amp",
                    )

                    Surface(
                        shape = StudioShapes.CardLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // Title row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StudioShapeBadge(
                                    polygon = if (isThisPlaying) MaterialShapes.Cookie9Sided else MaterialShapes.Circle,
                                    containerColor = if (isThisPlaying) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    size = 44.dp,
                                    spinning = isThisPlaying,
                                    spinDurationMs = 10_000,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = if (isThisPlaying) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                Spacer(Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeMemo.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = activeMemo.audioFile.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                IconButton(
                                    onClick = { memoToDelete = activeMemo },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }

                            // Expressive Wavy Scrubber
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    LinearWavyProgressIndicator(
                                        progress = { currentFraction },
                                        amplitude = { waveAmplitude },
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(14.dp),
                                    )
                                    Slider(
                                        value = currentFraction,
                                        onValueChange = { fraction ->
                                            if (currentPlayingFile == activeMemo.audioFile) {
                                                playbackManager.seekToFraction(fraction)
                                            }
                                        },
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = Color.Transparent,
                                            inactiveTrackColor = Color.Transparent,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    val currentSec = if (currentPlayingFile == activeMemo.audioFile) playPositionMs / 1000 else 0L
                                    val totalSec = effectiveDur / 1000
                                    Text(
                                        text = String.format(Locale.US, "%02d:%02d", currentSec / 60, currentSec % 60),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%02d:%02d", totalSec / 60, totalSec % 60),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            // Transport Row with morphing Play/Pause disc
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilledTonalIconButton(
                                    onClick = { playbackManager.skipBy(-15000L) },
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ),
                                ) {
                                    Icon(Icons.Rounded.FastRewind, contentDescription = "Rewind 15s")
                                }

                                val playInteraction = remember { MutableInteractionSource() }
                                val playPressed by playInteraction.collectIsPressedAsState()
                                val playScale by animateFloatAsState(
                                    targetValue = if (playPressed) 0.90f else 1f,
                                    animationSpec = StudioMotion.spatialFast(),
                                    label = "play_scale",
                                )
                                Box(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = playScale
                                            scaleY = playScale
                                        }
                                        .clickable(
                                            interactionSource = playInteraction,
                                            indication = null,
                                        ) {
                                            haptics.perform(HapticPattern.Tick)
                                            if (isThisPlaying) {
                                                playbackManager.pause()
                                            } else {
                                                playbackManager.play(activeMemo.audioFile)
                                            }
                                        },
                                ) {
                                    StudioShapeBadge(
                                        polygon = if (isThisPlaying) MaterialShapes.Cookie9Sided else MaterialShapes.Circle,
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        size = 58.dp,
                                        spinning = isThisPlaying,
                                        spinDurationMs = 14_000,
                                    ) {
                                        Icon(
                                            imageVector = if (isThisPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isThisPlaying) "Pause" else "Play",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                }

                                FilledTonalIconButton(
                                    onClick = { playbackManager.skipBy(15000L) },
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ),
                                ) {
                                    Icon(Icons.Rounded.FastForward, contentDescription = "Forward 15s")
                                }

                                Surface(
                                    shape = StudioShapes.Pill,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    onClick = {
                                        haptics.perform(HapticPattern.Tick)
                                        val nextSpeed = when (playSpeed) {
                                            1.0f -> 1.25f
                                            1.25f -> 1.5f
                                            1.5f -> 2.0f
                                            else -> 1.0f
                                        }
                                        playbackManager.setSpeed(nextSpeed)
                                    },
                                ) {
                                    Text(
                                        text = "${playSpeed}×",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }

                            // Connected AI Action Group (Transcribe / Analyze / Copy)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                            ) {
                                // Transcribe
                                Button(
                                    onClick = {
                                        if (!isTranscribing) {
                                            isTranscribing = true
                                            haptics.perform(HapticPattern.Pop)
                                            scope.launch {
                                                runCatching {
                                                    val transcript = transcribeAudio(
                                                        file = activeMemo.audioFile,
                                                        settings = settings,
                                                        httpClient = httpClient,
                                                        secretKeyManager = secretKeyManager,
                                                    )
                                                    memoRepository.saveTranscript(
                                                        id = activeMemo.id,
                                                        transcript = transcript,
                                                        assistantId = settings.assistantId.toString(),
                                                    )
                                                    toaster.show("Transcription complete & synced to workspace!", type = ToastType.Success)
                                                }.onFailure {
                                                    toaster.show("Transcription failed: ${it.message}", type = ToastType.Error)
                                                }
                                                isTranscribing = false
                                            }
                                        }
                                    },
                                    shapes = ButtonDefaults.shapes(
                                        shape = StudioSquircleShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                                        pressedShape = StudioSquircleShape(14.dp),
                                    ),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1.1f),
                                ) {
                                    if (isTranscribing) {
                                        LoadingIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    } else {
                                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (activeMemo.isTranscribed) "Re-Sync" else "Transcribe",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                // Summarize & Analyze
                                Button(
                                    onClick = {
                                        if (!isProcessingAI) {
                                            val text = activeMemo.transcript
                                            if (text.isNullOrBlank()) {
                                                toaster.show("Please transcribe the audio first!")
                                                return@Button
                                            }
                                            isProcessingAI = true
                                            haptics.perform(HapticPattern.Pop)
                                            scope.launch {
                                                runCatching {
                                                    val (smartTitle, summary, bullets, actions) = analyzeTranscript(
                                                        transcript = text,
                                                        settings = settings,
                                                        providerManager = providerManager,
                                                        secretKeyManager = secretKeyManager,
                                                    )
                                                    memoRepository.saveAnalysis(
                                                        id = activeMemo.id,
                                                        title = smartTitle,
                                                        summary = summary,
                                                        bulletPoints = bullets,
                                                        actionItems = actions,
                                                        assistantId = settings.assistantId.toString(),
                                                    )
                                                    toaster.show("AI Summary saved & synced to /workspace/transcripts/!", type = ToastType.Success)
                                                }.onFailure {
                                                    toaster.show("AI Analysis failed: ${it.message}", type = ToastType.Error)
                                                }
                                                isProcessingAI = false
                                            }
                                        }
                                    },
                                    shapes = ButtonDefaults.shapes(
                                        shape = StudioSquircleShape(6.dp),
                                        pressedShape = StudioSquircleShape(14.dp),
                                    ),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    if (isProcessingAI) {
                                        LoadingIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    } else {
                                        Icon(Icons.Rounded.FormatListBulleted, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Analyze",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                        )
                                    }
                                }

                                // Copy Full Memo
                                Button(
                                    onClick = {
                                        haptics.perform(HapticPattern.Tick)
                                        val memoContent = buildString {
                                            appendLine("Voice Memo: ${activeMemo.title}")
                                            if (!activeMemo.summary.isNullOrBlank()) {
                                                appendLine()
                                                appendLine("Executive Summary:")
                                                appendLine(activeMemo.summary)
                                            }
                                            if (activeMemo.bulletPoints.isNotEmpty()) {
                                                appendLine()
                                                appendLine("Key Takeaways:")
                                                activeMemo.bulletPoints.forEach { appendLine("• $it") }
                                            }
                                            if (activeMemo.actionItems.isNotEmpty()) {
                                                appendLine()
                                                appendLine("Action Items:")
                                                activeMemo.actionItems.forEach { appendLine("- [ ] $it") }
                                            }
                                            if (!activeMemo.transcript.isNullOrBlank()) {
                                                appendLine()
                                                appendLine("Transcript:")
                                                appendLine(activeMemo.transcript)
                                            }
                                        }.trim()
                                        if (memoContent.isNotBlank()) {
                                            context.writeClipboardText(memoContent)
                                            toaster.show("Voice memo copied to clipboard")
                                        } else {
                                            toaster.show("No content to copy")
                                        }
                                    },
                                    shapes = ButtonDefaults.shapes(
                                        shape = StudioSquircleShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp),
                                        pressedShape = StudioSquircleShape(14.dp),
                                    ),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(0.9f),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Copy",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                }
                            }

                            // Tabbed AI Insights (Summary / Actions / Transcript)
                            val hasSummary = !activeMemo.summary.isNullOrBlank() || activeMemo.bulletPoints.isNotEmpty()
                            val hasActions = activeMemo.actionItems.isNotEmpty()
                            val hasTranscript = !activeMemo.transcript.isNullOrBlank()

                            if (hasSummary || hasActions || hasTranscript) {
                                StudioPillTabBar(
                                    tabs = listOf(
                                        "Summary" to Icons.Rounded.AutoAwesome,
                                        "Actions" to Icons.Rounded.TaskAlt,
                                        "Transcript" to Icons.Rounded.Subtitles,
                                    ),
                                    selectedIndex = insightTabIndex,
                                    onSelect = {
                                        haptics.perform(HapticPattern.Selection)
                                        insightTabIndex = it
                                    },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                )

                                AnimatedContent(
                                    targetState = insightTabIndex,
                                    transitionSpec = {
                                        fadeIn(StudioMotion.effects()) togetherWith fadeOut(StudioMotion.effects())
                                    },
                                    label = "memo_insight_tab",
                                ) { tab ->
                                    when (tab) {
                                        0 -> {
                                            InsightPanel(
                                                title = "Executive Summary",
                                                isEmpty = !hasSummary,
                                                emptyText = "Tap Analyze after transcribing to generate a concise summary and key takeaways.",
                                                onCopy = {
                                                    val textToCopy = buildString {
                                                        if (!activeMemo.summary.isNullOrBlank()) {
                                                            appendLine("Executive Summary:")
                                                            appendLine(activeMemo.summary)
                                                            appendLine()
                                                        }
                                                        if (activeMemo.bulletPoints.isNotEmpty()) {
                                                            appendLine("Key Takeaways:")
                                                            activeMemo.bulletPoints.forEach { appendLine("• $it") }
                                                        }
                                                    }.trim()
                                                    context.writeClipboardText(textToCopy)
                                                    toaster.show("Summary and bullets copied!")
                                                },
                                            ) {
                                                SelectionContainer {
                                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        if (!activeMemo.summary.isNullOrBlank()) {
                                                            Text(
                                                                text = activeMemo.summary,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                lineHeight = 22.sp,
                                                            )
                                                        }
                                                        if (activeMemo.bulletPoints.isNotEmpty()) {
                                                            Text(
                                                                text = "Key Takeaways",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.padding(top = 4.dp),
                                                            )
                                                            activeMemo.bulletPoints.forEach { pt ->
                                                                Text(
                                                                    text = "• $pt",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        1 -> {
                                            InsightPanel(
                                                title = "Action Items (${activeMemo.actionItems.size})",
                                                isEmpty = !hasActions,
                                                emptyText = "No action items extracted yet. Run Analyze to detect tasks from this recording.",
                                                onCopy = {
                                                    val textToCopy = activeMemo.actionItems.joinToString("\n") { "- [ ] $it" }
                                                    context.writeClipboardText(textToCopy)
                                                    toaster.show("Action items copied!")
                                                },
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    activeMemo.actionItems.forEach { item ->
                                                        Row(
                                                            verticalAlignment = Alignment.Top,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.CheckCircle,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier
                                                                    .padding(top = 2.dp)
                                                                    .size(16.dp),
                                                            )
                                                            Text(
                                                                text = item,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        else -> {
                                            InsightPanel(
                                                title = "Full Transcript",
                                                isEmpty = !hasTranscript,
                                                emptyText = "Tap Transcribe to convert this audio memo into searchable text.",
                                                onCopy = {
                                                    context.writeClipboardText(activeMemo.transcript.orEmpty())
                                                    toaster.show("Transcript copied to clipboard!")
                                                },
                                            ) {
                                                SelectionContainer {
                                                    Text(
                                                        text = activeMemo.transcript.orEmpty(),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        lineHeight = 22.sp,
                                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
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

            // ================================================================
            // 3. GROUPED TONAL RECORDINGS LIBRARY
            // ================================================================
            item(key = "library_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 6.dp, top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Recordings (${recordings.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "/Recordings/LastChat",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (recordings.isEmpty()) {
                item(key = "library_empty") {
                    Surface(
                        shape = StudioShapes.CardLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            StudioShapeBadge(
                                polygon = MaterialShapes.Cookie6Sided,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                size = 56.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Text(
                                text = "No voice memos yet. Tap the record button above to capture your first note.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                item(key = "recordings_grouped_list") {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        recordings.forEachIndexed { index, memo ->
                            val isSelected = selectedMemo?.id == memo.id
                            val isMemoPlaying = isSelected && currentPlayingFile == memo.audioFile && isPlaying
                            val itemShape = studioGroupedItemShape(index, recordings.size)
                            val totalSec = memo.durationMs / 1000
                            val timeStr = String.format(Locale.US, "%02d:%02d", totalSec / 60, totalSec % 60)

                            StudioSquishSurface(
                                onClick = {
                                    haptics.perform(HapticPattern.Tick)
                                    selectedMemo = memo
                                    playbackManager.play(memo.audioFile)
                                },
                                shape = itemShape,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                pressScale = 0.98f,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    StudioShapeBadge(
                                        polygon = if (isMemoPlaying) MaterialShapes.Cookie9Sided else MaterialShapes.Circle,
                                        containerColor = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                        size = 42.dp,
                                        spinning = isMemoPlaying,
                                        spinDurationMs = 9_000,
                                    ) {
                                        Icon(
                                            imageVector = if (isMemoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = memo.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "$timeStr • ${Formatter.formatFileSize(context, memo.sizeBytes)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (memo.isTranscribed) {
                                            StudioStatusPill(
                                                text = "Text",
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                        if (memo.isSummarized) {
                                            StudioStatusPill(
                                                text = "AI",
                                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(28.dp)) }
        }
    }

    memoToDelete?.let { memo ->
        LastChatDestructiveConfirmDialog(
            title = "Delete Recording",
            consequence = "Are you sure you want to delete \"${memo.title}\"? The audio file will be permanently removed from your device storage.",
            confirmLabel = "Delete",
            cancelLabel = "Cancel",
            onDismiss = { memoToDelete = null },
            onConfirm = {
                scope.launch {
                    memoRepository.deleteRecording(memo)
                    if (selectedMemo?.id == memo.id) {
                        playbackManager.stop()
                        selectedMemo = null
                    }
                    toaster.show("Recording deleted")
                    memoToDelete = null
                }
            },
        )
    }
}

@Composable
private fun VoiceRecorderHeroCard(
    recState: RecordingState,
    elapsedTimeMs: Long,
    currentAmp: Float,
    onDiscard: () -> Unit,
    onToggleRecord: () -> Unit,
    onTogglePause: () -> Unit,
) {
    val isRecording = recState == RecordingState.Recording
    val isPaused = recState == RecordingState.Paused
    val isActive = recState != RecordingState.Idle

    val containerColor by animateColorAsState(
        targetValue = if (isRecording) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = StudioMotion.effects(),
        label = "hero_bg",
    )

    val seconds = (elapsedTimeMs / 1000) % 60
    val minutes = (elapsedTimeMs / 1000) / 60
    val hours = minutes / 60
    val timeString = if (hours > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes % 60, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    Surface(
        shape = StudioShapes.Hero,
        color = containerColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StudioStatusPill(
                text = when (recState) {
                    RecordingState.Recording -> "Recording Active"
                    RecordingState.Paused -> "Recording Paused"
                    RecordingState.Stopping -> "Finalizing Audio…"
                    RecordingState.Idle -> "Ready to Record"
                },
                containerColor = when (recState) {
                    RecordingState.Recording -> MaterialTheme.colorScheme.errorContainer
                    RecordingState.Paused -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = when (recState) {
                    RecordingState.Recording -> MaterialTheme.colorScheme.onErrorContainer
                    RecordingState.Paused -> MaterialTheme.colorScheme.onTertiaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                dotColor = when (recState) {
                    RecordingState.Recording -> MaterialTheme.colorScheme.error
                    RecordingState.Paused -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.outline
                },
                pulsing = isRecording,
            )

            Text(
                text = if (isActive) timeString else "00:00",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-1.5).sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Mirrored live dynamic amplitude waveform
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val count = 20
                for (i in 0 until count) {
                    val distance = abs(i - (count - 1) / 2f) / (count / 2f)
                    val envelope = (1f - distance * 0.55f).coerceIn(0.2f, 1f)
                    val ripple = if (isRecording) (0.7f + 0.3f * ((i % 3) / 2f)) else 1f
                    val targetHeight = when {
                        isRecording -> (8f + currentAmp * 40f * envelope * ripple).coerceIn(6f, 48f).dp
                        isPaused -> (6f + 6f * envelope).dp
                        else -> 6.dp
                    }
                    val barHeight by animateDpAsState(
                        targetValue = targetHeight,
                        animationSpec = StudioMotion.spatialFast(),
                        label = "wave_bar_$i",
                    )

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.5.dp)
                            .width(4.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(
                                when {
                                    isRecording -> MaterialTheme.colorScheme.primary
                                    isPaused -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                },
                            ),
                    )
                }
            }

            // Expressive Recorder Controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(
                    onClick = onDiscard,
                    enabled = isActive,
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Discard")
                }

                val recordInteraction = remember { MutableInteractionSource() }
                val recordPressed by recordInteraction.collectIsPressedAsState()
                val recordScale by animateFloatAsState(
                    targetValue = if (recordPressed) 0.90f else 1f,
                    animationSpec = StudioMotion.spatialFast(),
                    label = "record_btn_scale",
                )
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = recordScale
                            scaleY = recordScale
                        }
                        .clickable(
                            interactionSource = recordInteraction,
                            indication = null,
                            onClick = onToggleRecord,
                        ),
                ) {
                    StudioShapeBadge(
                        polygon = if (isRecording) MaterialShapes.Cookie9Sided else MaterialShapes.Circle,
                        containerColor = if (isRecording) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                        size = 76.dp,
                        spinning = isRecording,
                        spinDurationMs = 7_500,
                    ) {
                        Icon(
                            imageVector = if (isActive) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (isActive) "Stop" else "Record",
                            tint = if (isRecording) {
                                MaterialTheme.colorScheme.onError
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = onTogglePause,
                    enabled = isRecording || isPaused,
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = "Pause/Resume",
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightPanel(
    title: String,
    isEmpty: Boolean,
    emptyText: String,
    onCopy: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = StudioShapes.CardMedium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (!isEmpty) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Copy",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            if (isEmpty) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                content()
            }
        }
    }
}

/**
 * Transcribes audio file using the configured STT model via OpenAI-compatible endpoint.
 */
private suspend fun transcribeAudio(
    file: File,
    settings: me.rerere.rikkahub.data.datastore.Settings,
    httpClient: OkHttpClient,
    secretKeyManager: SecretKeyManager,
): String = withContext(Dispatchers.IO) {
    val model = settings.findModelById(settings.sttModelId)
        ?: throw IllegalStateException("No STT model selected. Please select an STT model in Settings -> Models.")
    val rawProvider = model.findProvider(settings.providers)
        ?: throw IllegalStateException("Provider not found for STT model ${model.displayName}.")
    val provider = secretKeyManager.populateProviderSecrets(rawProvider)

    val (baseUrl, apiKey) = when (val p = provider) {
        is me.rerere.ai.provider.ProviderSetting.OpenAI -> {
            val key = p.apiKey.ifBlank {
                p.apiKeyPool.firstOrNull { it.enabled && it.key.isNotBlank() }?.key.orEmpty()
            }
            p.baseUrl to key
        }
        is me.rerere.ai.provider.ProviderSetting.Claude -> {
            val key = p.apiKey.ifBlank {
                p.apiKeyPool.firstOrNull { it.enabled && it.key.isNotBlank() }?.key.orEmpty()
            }
            "https://api.anthropic.com" to key
        }
        is me.rerere.ai.provider.ProviderSetting.Google -> {
            val key = p.apiKey.ifBlank {
                p.apiKeyPool.firstOrNull { it.enabled && it.key.isNotBlank() }?.key.orEmpty()
            }
            "https://generativelanguage.googleapis.com" to key
        }
        else -> "" to ""
    }

    if (baseUrl.isBlank() || apiKey.isBlank()) {
        throw IllegalStateException("Provider baseUrl or apiKey is missing for ${model.displayName}.")
    }

    val url = if (baseUrl.endsWith("/audio/transcriptions")) baseUrl else "${baseUrl.trimEnd('/')}/audio/transcriptions"

    val requestBody = MultipartBody.Builder()
        .setType(MultipartBody.FORM)
        .addFormDataPart(
            "file",
            file.name,
            file.asRequestBody("audio/m4a".toMediaType()),
        )
        .addFormDataPart("model", model.modelId)
        .build()

    val request = Request.Builder()
        .url(url)
        .header("Authorization", "Bearer $apiKey")
        .post(requestBody)
        .build()

    val response = httpClient.newCall(request).execute()
    if (!response.isSuccessful) {
        val errBody = response.body?.string().orEmpty()
        throw IllegalStateException("STT API returned HTTP ${response.code}: $errBody")
    }

    val bodyStr = response.body?.string().orEmpty()
    val cleanJson = extractJsonPayload(bodyStr)
    val json = runCatching { JSONObject(cleanJson) }.getOrNull()
    val text = json?.optString("text")?.ifBlank { json.optString("transcript") } ?: bodyStr
    if (text.isBlank()) {
        throw IllegalStateException("STT API returned empty transcription")
    }
    text
}

/**
 * Prompts the LLM to extract a smart title, executive summary, bullet points, and action items.
 */
private suspend fun analyzeTranscript(
    transcript: String,
    settings: me.rerere.rikkahub.data.datastore.Settings,
    providerManager: ProviderManager,
    secretKeyManager: SecretKeyManager,
): Quadruple<String?, String?, List<String>, List<String>> = withContext(Dispatchers.IO) {
    val model = settings.findModelById(settings.summarizerModelId)
        ?: settings.findModelById(settings.chatModelId)
        ?: throw IllegalStateException("No Summarizer or Chat model configured in Settings -> Models.")
    val rawProvider = model.findProvider(settings.providers)
        ?: throw IllegalStateException("Provider not found for model ${model.displayName}.")
    val provider = secretKeyManager.populateProviderSecrets(rawProvider)
    val handler = providerManager.getProviderByType(provider)

    val prompt = """
        You are an intelligent audio notes assistant. Analyze the following speech transcript.
        Respond ONLY with a valid JSON object matching this exact schema:
        {
          "title": "Smart 3-5 word concise title",
          "summary": "2-sentence executive summary of what was spoken",
          "bullet_points": ["Key point 1", "Key point 2", "Key point 3"],
          "action_items": ["Action item 1", "Action item 2"]
        }

        Transcript:
        $transcript
    """.trimIndent()

    val resp = handler.generateText(
        providerSetting = provider,
        messages = listOf(UIMessage.user(prompt)),
        params = TextGenerationParams(
            model = model,
            temperature = 0.2f,
            maxTokens = 800,
        ),
    )

    val text = resp.choices.firstOrNull()?.message?.toContentText().orEmpty()
    val cleanJson = extractJsonPayload(text)
    val json = runCatching { JSONObject(cleanJson) }.getOrNull()

    val title = json?.optString("title")
    val summary = json?.optString("summary") ?: if (json == null && text.isNotBlank()) text.take(300) else null
    val bullets = json?.optJSONArray("bullet_points")?.let { arr ->
        (0 until arr.length()).map { arr.getString(it) }
    } ?: emptyList()
    val actions = json?.optJSONArray("action_items")?.let { arr ->
        (0 until arr.length()).map { arr.getString(it) }
    } ?: emptyList()

    Quadruple(title, summary, bullets, actions)
}

data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
