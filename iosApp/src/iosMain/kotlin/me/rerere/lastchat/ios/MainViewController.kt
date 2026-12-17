package me.rerere.lastchat.ios

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.window.ComposeUIViewController
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.setUnhandledExceptionHook
import kotlinx.coroutines.flow.MutableStateFlow
import me.rerere.ai.provider.ProviderManager
import me.rerere.common.platform.ios.IosPlatformServices
import me.rerere.common.platform.ios.IosPlatformAttachmentOpener
import me.rerere.common.platform.ios.IosPlatformFilePicker
import me.rerere.common.platform.ios.IosPlatformShareSheet
import me.rerere.common.platform.ios.IosPlatformWidgetStore
import me.rerere.common.platform.ios.iosNsLog
import me.rerere.common.runtime.UnavailableOnDeviceLlmRuntime
import me.rerere.common.runtime.UnavailableOnDeviceWorkspaceRuntime
import me.rerere.search.PlatformBingSearchClient
import me.rerere.search.SearchService
import me.rerere.tts.controller.IosTtsAudioPlayer
import me.rerere.tts.controller.TtsController
import me.rerere.tts.provider.CloudTtsManager
import me.rerere.tts.provider.ios.IosPlatformSystemTts
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIViewController
import platform.posix.getenv

@OptIn(ExperimentalNativeApi::class)
private fun installUncaughtHook() {
    setUnhandledExceptionHook { failure ->
        val text = failure.stackTraceToString()
        iosNsLog("LASTCHAT_UNCAUGHT $text")
        writeDiagnosticFile("screenshot-crash", text)
    }
}

private val uncaughtHookInstalled = installUncaughtHook().let { true }

@OptIn(ExperimentalForeignApi::class)
private fun screenshotEnvironment(name: String): String? {
    val value = getenv(name) ?: return null
    return value.toKString().trim().lowercase().takeIf { it.isNotBlank() }
}

private fun commandLineScreen(): String? {
    val arguments = NSProcessInfo.processInfo.arguments
    for (index in 0 until arguments.size) {
        val raw = arguments[index]?.toString() ?: continue
        if (raw.startsWith("--screen=")) {
            return raw.substringAfter("=").trim().lowercase().takeIf { it.isNotBlank() }
        }
    }
    return null
}

private fun initialScreenshotRequest(): String? = commandLineScreen() ?: screenshotEnvironment("LASTCHAT_SCREENSHOT")

private val requestedScreen = MutableStateFlow(initialScreenshotRequest())

fun ApplyIosScreenshotScreen(name: String?) {
    val cleaned = name?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
    requestedScreen.value = cleaned
    iosNsLog("LASTCHAT_SCREEN_REQUEST ${cleaned ?: "chat"}")
}

private val platformServices = IosPlatformServices()
private val systemTts = IosPlatformSystemTts()
private val presentingController = object {
    var value: UIViewController? = null
}
private val controller = run {
    SearchService.installPlatformHttpClient(platformServices.httpClient)
    SearchService.installBingSearchClient(PlatformBingSearchClient(platformServices.httpClient))
    val ttsManager = CloudTtsManager(platformServices.httpClient)
    IosAppController(
        fileStore = platformServices.fileStore,
        secureStore = platformServices.secureSettingsStore,
        httpClient = platformServices.httpClient,
        javaScriptExecutor = IosJavaScriptCoreExecutor(),
        providerManager = ProviderManager(
            platformHttpClient = platformServices.httpClient,
            platformMediaEncoder = platformServices.mediaEncoder,
            platformJwtSigner = platformServices.jwtSigner,
        ),
        ttsController = TtsController(ttsManager, IosTtsAudioPlayer()),
        notificationPlatform = IosUserNotificationPlatform(),
        speechRecorder = platformServices.speechRecorder,
        documentParser = platformServices.documentParser,
        systemTts = systemTts,
        shareSheet = IosPlatformShareSheet { presentingController.value },
        widgetStore = IosPlatformWidgetStore(),
        onDeviceLlm = UnavailableOnDeviceLlmRuntime(),
        onDeviceWorkspace = UnavailableOnDeviceWorkspaceRuntime(),
        imageOcr = platformServices.imageOcr,
    )
}

fun InstallIosAdaptiveMemoryBackgroundScheduler(
    schedule: (Long) -> Unit,
    cancel: () -> Unit,
) {
    controller.installAdaptiveBackgroundScheduler(schedule, cancel)
}

fun RunIosAdaptiveMemoryBackgroundMaintenance(completion: (Boolean) -> Unit) {
    controller.runAdaptiveBackgroundMaintenance(completion)
}

fun InstallIosScheduledMessageBackgroundScheduler(
    schedule: (Long) -> Unit,
    cancel: () -> Unit,
) {
    controller.installScheduledMessageBackgroundScheduler(schedule, cancel)
}

fun RunIosScheduledMessageBackgroundMaintenance(completion: (Boolean) -> Unit) {
    controller.runScheduledMessageBackgroundMaintenance(completion)
}

fun InstallIosSpontaneousBackgroundScheduler(
    schedule: (Long) -> Unit,
    cancel: () -> Unit,
) {
    controller.installSpontaneousBackgroundScheduler(schedule, cancel)
}

fun RunIosSpontaneousBackgroundMaintenance(completion: (Boolean) -> Unit) {
    controller.runSpontaneousBackgroundMaintenance(completion)
}

fun InstallIosStorageBackgroundScheduler(
    schedule: (Long) -> Unit,
    cancel: () -> Unit,
) {
    controller.installStorageBackgroundScheduler(schedule, cancel)
}

fun RunIosStorageBackgroundMaintenance(completion: (Boolean) -> Unit) {
    controller.runStorageBackgroundMaintenance(completion)
}

fun HandleIosAssistantOverlayDeepLink(text: String?) {
    controller.openOverlayFromExternal(text.orEmpty())
}

fun MainViewController(): UIViewController {
    uncaughtHookInstalled.let { }
    installIosKeyboardOverlapObserver()
    lateinit var viewController: UIViewController
    val filePicker = IosPlatformFilePicker(platformServices.fileStore) { viewController }
    val attachmentOpener = IosPlatformAttachmentOpener { viewController }
    viewController = ComposeUIViewController {
        val screen by requestedScreen.collectAsState()
        LastChatIosApp(
            controller = controller,
            platformHaptics = platformServices.haptics,
            filePicker = filePicker,
            onPickChatPhoto = { filePicker.pickImages(controller::handlePickedFile) },
            onPickChatCamera = { filePicker.pickCamera(controller::handlePickedFile) },
            attachmentOpener = attachmentOpener,
            audioPlayer = platformServices.attachmentAudioPlayer,
            screenshotScreen = screen,
        )
    }
    presentingController.value = viewController
    return viewController
}
