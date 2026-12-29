package me.rerere.rikkahub.ui.pages.chat

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import me.rerere.asr.ASRController
import me.rerere.asr.ASRState
import me.rerere.asr.wake.JuliWakeController
import me.rerere.asr.wake.JuliWakePack
import me.rerere.asr.ASRStatus
import me.rerere.asr.local.SherpaModelStore
import me.rerere.asr.local.SherpaCatalog
import me.rerere.asr.local.SherpaDownloadManager
import me.rerere.asr.local.SherpaDownload
import me.rerere.asr.local.SherpaModelMetadata
import me.rerere.asr.local.SherpaSttRuntime
import me.rerere.asr.providers.DeviceOfflineASRController
import me.rerere.asr.providers.SherpaASRController
import me.rerere.common.inference.LocalInferenceManager
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.getEffectiveTTSProvider
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.ui.context.LocalTTSState
import me.rerere.tts.model.PlaybackStatus
import me.rerere.tts.provider.TTSProviderSetting
import me.rerere.tts.provider.android.LocalTtsVoice
import me.rerere.tts.provider.android.discoverLocalTtsVoices
import org.koin.compose.koinInject
import java.util.Locale

/** One visible, conversation-owned session. Microphone audio never goes to a remote STT service.
 * Chat generation still uses the user's selected model and normal approval pipeline. */
@Composable
internal fun LiveVoiceDialog(
    settings: Settings, assistant: Assistant, conversation: Conversation, loadingJob: Job?,
    onSend: (String) -> Boolean, onInterrupt: () -> Unit, onManageModels: () -> Unit, onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val tts = LocalTTSState.current
    val playback by tts.playbackState.collectAsStateWithLifecycle()
    val speaking by tts.isSpeaking.collectAsStateWithLifecycle()
    val ttsError by tts.error.collectAsStateWithLifecycle()
    val latestSend by rememberUpdatedState(onSend)
    val latestDismiss by rememberUpdatedState(onDismiss)
    val latestBusy by rememberUpdatedState(loadingJob != null)
    val prefs = remember(app) { app.getSharedPreferences("live_voice_preferences", Context.MODE_PRIVATE) }
    var tag by remember { mutableStateOf(prefs.getString("language", Locale.getDefault().toLanguageTag()) ?: "en-IN") }
    val locale = remember(tag) { Locale.forLanguageTag(tag) }
    val store = koinInject<SherpaModelStore>()
    val runtime = koinInject<SherpaSttRuntime>()
    val inference = koinInject<LocalInferenceManager>()
    val installed by store.models.collectAsStateWithLifecycle(initialValue = emptyList())
    val preferredId = remember(settings.sttModelId, settings.providers) {
        settings.providers.asSequence().flatMap { it.models.asSequence() }
            .firstOrNull { it.id == settings.sttModelId }?.modelId
    }
    val catalog = koinInject<SherpaCatalog>()
    val downloads = koinInject<SherpaDownloadManager>()
    val downloadStates by downloads.downloads.collectAsStateWithLifecycle()
    var availablePacks by remember { mutableStateOf<List<SherpaModelMetadata>>(emptyList()) }
    LaunchedEffect(catalog) {
        availablePacks = try { catalog.catalog().models }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { emptyList() }
    }
    var sessionPackId by remember(tag) { mutableStateOf<String?>(null) }
    val recommendedId = recommendedLivePack(locale.language)
    val recommendation = availablePacks.firstOrNull { it.id == recommendedId }
    val pack = remember(installed, locale, preferredId, sessionPackId, recommendedId) {
        val matches = installed.filter { liveInputSupports(it.languages, locale) }
        matches.firstOrNull { it.id == sessionPackId } ?:
            matches.firstOrNull { it.id == preferredId } ?:
            matches.firstOrNull { it.id == recommendedId } ?:
            matches.sortedWith(compareByDescending<me.rerere.asr.local.InstalledSherpaModel> { it.streaming }
                .thenBy { it.sizeInBytes }).firstOrNull()
    }
    val nativeAvailable = remember(app) {
        Build.VERSION.SDK_INT >= 31 && runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(app) }.getOrDefault(false)
    }
    val configured = settings.getEffectiveTTSProvider(assistant) as? TTSProviderSetting.SystemTTS
    var voicesChecked by remember(configured?.enginePackageName) { mutableStateOf(false) }
    var voices by remember(configured?.enginePackageName) { mutableStateOf<List<LocalTtsVoice>>(emptyList()) }
    LaunchedEffect(configured?.enginePackageName) {
        voices = try {
            withTimeoutOrNull(8000L) { discoverLocalTtsVoices(app, configured?.enginePackageName) }.orEmpty()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) { emptyList() }
        voicesChecked = true
    }
    val choices = remember(voices, locale) { installedLiveVoices(voices, locale) }
    var preset by remember {
        mutableStateOf(LiveVoicePreset.entries.firstOrNull { it.name == prefs.getString("preset", null) } ?: LiveVoicePreset.Auto)
    }
    val presetKey = "${configured?.enginePackageName.orEmpty()}:${tag}:${preset.name}"
    var saved by remember(presetKey) { mutableStateOf(prefs.getString(presetKey, null)) }
    val voice = selectLiveVoice(choices, saved, preset)
    val localProvider = remember(voice, configured) {
        voice?.let { (configured ?: TTSProviderSetting.SystemTTS()).copy(voiceName = it.name, requireInstalledOfflineVoice = true) }
    }

    val uiScope = rememberCoroutineScope()
    var wakeReady by remember { mutableStateOf(false) }
    var wakeDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var wakeAfterCleanup by remember { mutableStateOf(false) }
    var requestWakePermission by remember { mutableStateOf(false) }
    var permissionGrantedPending by remember { mutableStateOf(false) }
    LaunchedEffect(app) {
        wakeReady = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { JuliWakePack.ready(app) }
    }
    var capture by remember { mutableStateOf<ASRController?>(null) }
    val captureState = capture?.state?.collectAsStateWithLifecycle()?.value ?: ASRState()
    var error by remember { mutableStateOf<String?>(null) }
    var transcript by remember { mutableStateOf("") }
    var muteReply by remember { mutableStateOf(false) }
    var handsFree by remember { mutableStateOf(true) }
    var pendingFollowup by remember { mutableStateOf(false) }
    var pendingInterrupt by remember { mutableStateOf(false) }
    var consecutive by remember { mutableIntStateOf(0) }
    var keepQueued by remember { mutableStateOf(prefs.getBoolean("finish_queued", false)) }
    val alive = remember { booleanArrayOf(true) }
    val keepAudioOnExit = remember { booleanArrayOf(false) }
    val manager = remember(app) { app.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var focus by remember { mutableStateOf<AudioFocusRequest?>(null) }
    val audioBusy = speaking || playback.status == PlaybackStatus.Buffering || playback.status == PlaybackStatus.Playing ||
        playback.status == PlaybackStatus.Paused
    var awaitingStart by remember { mutableStateOf(false) }
    LaunchedEffect(loadingJob, awaitingStart) {
        if (loadingJob != null) awaitingStart = false
        else if (awaitingStart) { delay(4500); awaitingStart = false }
    }
    val canStart = capture == null && !awaitingStart && loadingJob == null && !audioBusy && (pack != null || nativeAvailable)
    fun releaseFocus() { focus?.let { manager.abandonAudioFocusRequest(it) }; focus = null }
    fun close(background: Boolean) {
        if (!alive[0]) return
        alive[0] = false
        keepAudioOnExit[0] = background && keepQueued
        capture?.dispose()
        capture = null
        pendingFollowup = false
        pendingInterrupt = false
        releaseFocus()
        latestDismiss()
    }

    DisposableEffect(tts) {
        tts.stop() // prior chat or voice preview must never feed the microphone.
        onDispose {
            alive[0] = false
            capture?.dispose()
            releaseFocus()
            if (!keepAudioOnExit[0]) tts.stop()
        }
    }
    val latestClose by rememberUpdatedState<(Boolean) -> Unit> { close(it) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (shouldCloseLiveVoiceForVisibility(event == Lifecycle.Event.ON_STOP,
                    event == Lifecycle.Event.ON_PAUSE, capture != null)) latestClose(true)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    ChatTtsAutoplayEffect(settings, assistant, conversation, loadingJob,
        liveProvider = if (muteReply) null else localProvider, inLiveVoice = true)

    fun startTurn(wake: Boolean = false) {
        if (!canStart || !alive[0] || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) ||
            ContextCompat.checkSelfPermission(app, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return
        val controller = when {
            wake && wakeReady -> JuliWakeController(app)
            wake -> return
            pack != null -> SherpaASRController(app, pack.id, store, runtime, inference, conversationMode = true, languageHint = locale.language)
            nativeAvailable && Build.VERSION.SDK_INT >= 31 -> DeviceOfflineASRController(app, locale)
            else -> return
        }
        tts.stop()
        pendingFollowup = false
        pendingInterrupt = false
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setOnAudioFocusChangeListener { change ->
                if (change < 0 && capture === controller) {
                    capture = null // prevents final transcript dispatch from an interrupted turn
                    controller.dispose()
                    releaseFocus()
                    pendingFollowup = false
                    pendingInterrupt = false
                    error = context.getString(R.string.live_voice_focus)
                }
            }.build()
        if (runCatching { manager.requestAudioFocus(request) }.getOrNull() != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            controller.dispose()
            error = context.getString(R.string.live_voice_focus)
            return
        }
        focus = request
        transcript = ""
        error = null
        muteReply = false
        capture = controller
        try { controller.start {} } catch (_: Exception) {
            capture = null
            controller.dispose()
            releaseFocus()
            error = context.getString(R.string.live_voice_input_failed)
        }
    }
    val latestStart by rememberUpdatedState { startTurn() }
    val latestArmWake by rememberUpdatedState { startTurn(wake = true) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) permissionGrantedPending = true
        else { requestWakePermission = false; error = context.getString(R.string.live_voice_mic_denied) }
    }
    val appState by me.rerere.rikkahub.ui.hooks.rememberAppLifecycleState()
    LaunchedEffect(permissionGrantedPending, appState) {
        if (permissionGrantedPending && appState.isAtLeast(Lifecycle.State.RESUMED) && alive[0]) {
            permissionGrantedPending = false
            if (requestWakePermission) latestArmWake() else latestStart()
            requestWakePermission = false
        }
    }

    LaunchedEffect(capture) {
        val controller = capture ?: return@LaunchedEffect
        val cap = launch { delay(45_000); controller.stop() }
        try {
            val final = withTimeoutOrNull(75_000) { controller.state.first { !it.isRecording } }
            if (!alive[0] || capture !== controller || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return@LaunchedEffect
            error = when {
                final == null -> context.getString(R.string.live_voice_input_failed)
                final.status == ASRStatus.Error -> final.errorMessage ?: context.getString(R.string.live_voice_input_failed)
                else -> null
            }
            if (controller is JuliWakeController) {
                // A wake phrase alone is never sent as a chat message or phone-control command.
                wakeAfterCleanup = final?.transcript == JuliWakePack.expectedLabel && error == null
                if (!wakeAfterCleanup && error == null) error = context.getString(R.string.live_voice_wake_timeout)
                return@LaunchedEffect
            }
            if (final != null && error == null) {
                val text = liveFinalTranscript(final.transcript, !alive[0], lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
                if (text == null) error = context.getString(R.string.live_voice_no_speech)
                else {
                    transcript = text
                    if (!latestBusy && latestSend(text)) {
                        awaitingStart = true
                        pendingFollowup = handsFree && controller is SherpaASRController && localProvider != null
                        if (pendingFollowup) consecutive++
                    } else error = context.getString(R.string.live_voice_not_sent)
                }
            }
        } finally {
            cap.cancel()
            if (capture === controller) { capture = null; releaseFocus() }
            controller.dispose()
        }
    }
    LaunchedEffect(wakeAfterCleanup, capture) {
        if (wakeAfterCleanup && capture == null) {
            wakeAfterCleanup = false
            if (alive[0] && !latestBusy) latestStart()
        }
    }
    LaunchedEffect(pendingFollowup, playback.status, playback.currentChunkIndex, playback.totalChunks,
        speaking, loadingJob, handsFree, canStart, muteReply, ttsError) {
        if (shouldResumeLiveCapture(pendingFollowup, handsFree, pack != null, muteReply, ttsError != null,
                canStart, audioBusy, playback.status == PlaybackStatus.Ended,
                playback.currentChunkIndex, playback.totalChunks, consecutive)) {
            delay(550) // canceled if synthesis or playback restarts
            if (alive[0] && !latestBusy) latestStart()
        }
    }

    LaunchedEffect(pendingInterrupt, canStart, audioBusy, loadingJob) {
        if (pendingInterrupt && canStart && !audioBusy) {
            delay(550)
            if (alive[0] && !latestBusy) { consecutive = 0; latestStart() }
        }
    }

    var options by remember { mutableStateOf(false) }
    var languages by remember { mutableStateOf(false) }
    var profiles by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(false) }
    var packPicker by remember { mutableStateOf(false) }
    val controlsEnabled = !audioBusy && capture == null && !awaitingStart && loadingJob == null
    AlertDialog(onDismissRequest = { close(false) },
        title = { Text(stringResource(R.string.live_voice_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.live_voice_privacy), style = MaterialTheme.typography.bodySmall)
                Text(when {
                    capture is JuliWakeController -> stringResource(R.string.live_voice_wake_listening)
                    capture != null -> stringResource(if (captureState.status == ASRStatus.Stopping) R.string.live_voice_transcribing else R.string.live_voice_listening)
                    audioBusy -> stringResource(R.string.live_voice_speaking)
                    loadingJob != null || awaitingStart -> stringResource(R.string.live_voice_thinking)
                    else -> stringResource(R.string.live_voice_ready)
                }, style = MaterialTheme.typography.titleMedium)
                val shown = if (capture != null) captureState.transcript else transcript
                if (pendingFollowup && consecutive >= 12 && canStart) {
                    Text(stringResource(R.string.live_voice_pause_cap), style = MaterialTheme.typography.bodySmall)
                }
                if (shown.isNotBlank()) Text(shown.takeLast(320), maxLines = 4)
                (error ?: ttsError)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (pack == null && !nativeAvailable) Text(stringResource(R.string.live_voice_no_asr))
                if (pack == null && nativeAvailable) Text(stringResource(R.string.live_voice_native_manual), style = MaterialTheme.typography.bodySmall)
                if (voicesChecked && localProvider == null) {
                    Text(stringResource(R.string.live_voice_no_tts))
                    TextButton(onClick = {
                        runCatching { context.startActivity(Intent("com.android.settings.TTS_SETTINGS")) }
                            .onFailure { error = context.getString(R.string.live_voice_no_tts) }
                    }) { Text(stringResource(R.string.live_voice_android_tts_settings)) }
                }
                Column {
                    TextButton(enabled = controlsEnabled, onClick = { languages = true }) {
                        Text(stringResource(R.string.live_voice_language, locale.getDisplayLanguage(locale)))
                    }
                    DropdownMenu(expanded = languages, onDismissRequest = { languages = false }) {
                        listOf(Locale.getDefault().toLanguageTag(), "hi-IN", "en-IN").distinct().forEach { option ->
                            val optionLocale = Locale.forLanguageTag(option)
                            DropdownMenuItem(text = { Text(optionLocale.getDisplayLanguage(optionLocale)) }, onClick = {
                                tag = option; prefs.edit().putString("language", option).apply(); languages = false
                                pendingFollowup = false
                            })
                        }
                    }
                }
                Text(pack?.displayName ?: stringResource(R.string.live_voice_android_asr), style = MaterialTheme.typography.bodySmall)
                recommendation?.takeIf { model -> installed.none { it.id == model.id } }?.let { model ->
                    val state = downloadStates[model.id]
                    TextButton(enabled = controlsEnabled && state !is SherpaDownload.Running, onClick = {
                        sessionPackId = model.id
                        downloads.download(model)
                    }) { Text(if (state is SherpaDownload.Running) stringResource(R.string.live_voice_pack_downloading, state.progress.percent)
                        else stringResource(R.string.live_voice_download_pack, (model.downloadSizeBytes + 999999L) / 1000000L)) }
                    if (state is SherpaDownload.Failed) {
                        Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Column {
                    TextButton(enabled = controlsEnabled && installed.any { liveInputSupports(it.languages, locale) },
                        onClick = { packPicker = true }) { Text(stringResource(R.string.live_voice_choose_pack)) }
                    DropdownMenu(expanded = packPicker, onDismissRequest = { packPicker = false }) {
                        installed.filter { liveInputSupports(it.languages, locale) }.forEach { model ->
                            DropdownMenuItem(text = { Text(model.displayName) }, onClick = {
                                sessionPackId = model.id; packPicker = false
                            })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = handsFree && pack != null, enabled = pack != null && controlsEnabled,
                        onCheckedChange = { handsFree = it; pendingFollowup = false; consecutive = 0 })
                    Text(stringResource(R.string.live_voice_handsfree))
                }
                TextButton(onClick = { options = !options }) { Text(stringResource(R.string.live_voice_options)) }
                if (options) {
                    Column {
                        TextButton(enabled = controlsEnabled, onClick = { profiles = true }) {
                            Text(stringResource(preset.label))
                        }
                        DropdownMenu(expanded = profiles, onDismissRequest = { profiles = false }) {
                            LiveVoicePreset.entries.forEach { item ->
                                DropdownMenuItem(text = { Text(stringResource(item.label)) }, onClick = {
                                    preset = item; prefs.edit().putString("preset", item.name).apply(); profiles = false
                                })
                            }
                        }
                    }
                    if (preset != LiveVoicePreset.Auto) {
                        Text(stringResource(R.string.live_voice_preset_help), style = MaterialTheme.typography.bodySmall)
                        Column {
                            TextButton(enabled = choices.isNotEmpty() && controlsEnabled, onClick = { picker = true }) {
                                Text(voice?.name ?: stringResource(R.string.live_voice_select_voice))
                            }
                            DropdownMenu(expanded = picker, onDismissRequest = { picker = false }) {
                                choices.forEach { choice ->
                                    DropdownMenuItem(text = { Text(choice.name) }, onClick = {
                                        saved = choice.name; prefs.edit().putString(presetKey, choice.name).apply(); picker = false
                                    })
                                }
                            }
                        }
                    }
                    TextButton(enabled = localProvider != null && controlsEnabled, onClick = {
                        localProvider?.let { tts.speak(if (locale.language == "hi") "नमस्ते। मेरी आवाज़ ऐसी है।" else "Hello. This is my voice.", true, it) }
                    }) { Text(stringResource(R.string.live_voice_preview)) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = keepQueued, onCheckedChange = {
                            keepQueued = it; prefs.edit().putBoolean("finish_queued", it).apply()
                        })
                        Text(stringResource(R.string.live_voice_finish_audio))
                    }
                    Text(stringResource(R.string.live_voice_wake_help), style = MaterialTheme.typography.bodySmall)
                    TextButton(enabled = controlsEnabled && !wakeDownloading && (!wakeReady || canStart), onClick = {
                        if (!wakeReady) {
                            wakeDownloading = true; downloadProgress = 0; error = null
                            uiScope.launch {
                                try {
                                    JuliWakePack.install(app) { percent -> uiScope.launch { downloadProgress = percent } }
                                    wakeReady = true
                                } catch (cancelled: CancellationException) { throw cancelled }
                                catch (ex: Exception) { error = ex.message ?: context.getString(R.string.live_voice_wake_failed) }
                                finally { wakeDownloading = false }
                            }
                        } else if (ContextCompat.checkSelfPermission(app, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                            requestWakePermission = true
                            permission.launch(Manifest.permission.RECORD_AUDIO)
                        } else startTurn(wake = true)
                    }) { Text(when {
                        wakeDownloading -> "${downloadProgress}%"
                        wakeReady -> stringResource(R.string.live_voice_wake_arm)
                        else -> stringResource(R.string.live_voice_wake_download)
                    }) }
                    TextButton(enabled = controlsEnabled, onClick = { close(false); onManageModels() }) {
                        Text(stringResource(R.string.live_voice_models))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = capture != null || audioBusy || canStart || (loadingJob != null && !muteReply),
                onClick = {
                    when {
                        capture != null -> capture?.stop()
                        audioBusy || loadingJob != null -> {
                            pendingFollowup = false
                            pendingInterrupt = true
                            muteReply = true
                            tts.stop()
                            onInterrupt()
                            awaitingStart = false
                        }
                        ContextCompat.checkSelfPermission(app, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED ->
                            { requestWakePermission = false; permission.launch(Manifest.permission.RECORD_AUDIO) }
                        else -> { consecutive = 0; startTurn() }
                    }
                }) {
                Text(stringResource(when {
                    capture is JuliWakeController -> R.string.live_voice_wake_stop
                    capture != null -> R.string.live_voice_finish_turn
                    audioBusy || loadingJob != null -> R.string.live_voice_interrupt
                    else -> R.string.live_voice_start
                }))
            }
        },
        dismissButton = { TextButton(onClick = { close(false) }) { Text(stringResource(R.string.live_voice_end)) } })
}

private val LiveVoicePreset.label: Int get() = when (this) {
    LiveVoicePreset.Auto -> R.string.live_voice_auto
    LiveVoicePreset.Masculine -> R.string.live_voice_masculine
    LiveVoicePreset.Feminine -> R.string.live_voice_feminine
}
