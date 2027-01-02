package me.rerere.rikkahub

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.adaptive.currentWindowDpSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute

import me.rerere.rikkahub.ui.components.ui.AppToasterHost
import me.rerere.rikkahub.ui.components.ui.ToastAction
import me.rerere.rikkahub.ui.components.ui.ToastType
import me.rerere.rikkahub.ui.components.ui.rememberAppToasterState
import me.rerere.ai.util.KeyRoulette
import kotlinx.serialization.Serializable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.filterNotNull
import me.rerere.highlight.Highlighter
import me.rerere.highlight.LocalHighlighter
import me.rerere.rikkahub.data.datastore.SpontaneousMessagingStateStore
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.ui.components.ui.TTSController
import me.rerere.rikkahub.ui.context.LocalAnimatedVisibilityScope
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.context.LocalSharedTransitionScope
import me.rerere.rikkahub.ui.context.LocalTTSState
import me.rerere.rikkahub.ui.context.LocalSTTState
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.hooks.readBooleanPreference
import me.rerere.rikkahub.ui.hooks.readStringPreference
import me.rerere.rikkahub.ui.hooks.rememberCustomTtsState
import me.rerere.rikkahub.ui.hooks.rememberCustomSttState
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy
import me.rerere.rikkahub.ui.motion.rootEnterTransition
import me.rerere.rikkahub.ui.motion.rootExitTransition
import me.rerere.rikkahub.ui.motion.rootPopEnterTransition
import me.rerere.rikkahub.ui.motion.rootPopExitTransition
import me.rerere.rikkahub.ui.motion.lateralEnterTransition
import me.rerere.rikkahub.ui.motion.lateralExitTransition
import me.rerere.rikkahub.navigation.CHAT_ROUTE_TARGET_KEY
import me.rerere.rikkahub.navigation.toChatRouteTarget
import me.rerere.rikkahub.ui.pages.chat.ChatSessionDraftStore
import me.rerere.rikkahub.ui.pages.assistant.AssistantPage
import me.rerere.rikkahub.ui.pages.assistant.detail.AssistantDetailPage
import me.rerere.rikkahub.ui.pages.backup.BackupPage
import me.rerere.rikkahub.ui.pages.chat.ChatPage
import me.rerere.rikkahub.ui.pages.developer.DeveloperPage
import me.rerere.rikkahub.ui.pages.imggen.ImageGenPage
import me.rerere.rikkahub.ui.pages.studio.StudioPage
import me.rerere.rikkahub.ui.pages.studio.StoryStudioPage
import me.rerere.rikkahub.ui.pages.studio.VoiceMemosPage
import me.rerere.rikkahub.ui.pages.library.LibraryPage
import me.rerere.rikkahub.ui.pages.menu.MenuPage
import me.rerere.rikkahub.ui.pages.onboarding.OnboardingPage
import me.rerere.rikkahub.ui.pages.setting.SettingAboutPage
import me.rerere.rikkahub.ui.pages.security.AppLockManager
import me.rerere.rikkahub.ui.pages.security.AppLockOverlayGate
import me.rerere.rikkahub.ui.pages.security.SettingSecurityPage
import me.rerere.rikkahub.ui.pages.setting.SettingChatStoragePage
import me.rerere.rikkahub.ui.pages.setting.SettingDisplayPage

import me.rerere.rikkahub.ui.pages.setting.SettingMcpPage
// import me.rerere.rikkahub.ui.pages.setting.locallm.SettingLocalLlmPage
import me.rerere.rikkahub.ui.pages.extensions.workspace.WorkspacePage
import me.rerere.rikkahub.ui.pages.extensions.workspace.WorkspaceDetailPage
import me.rerere.rikkahub.ui.pages.extensions.workspace.WorkspaceTerminalPage
import me.rerere.rikkahub.ui.pages.setting.SettingModelPage
import me.rerere.rikkahub.ui.pages.setting.SettingPage
import me.rerere.rikkahub.ui.pages.setting.SettingProviderDetailPage
import me.rerere.rikkahub.ui.pages.setting.SettingProviderPage
import me.rerere.rikkahub.ui.pages.setting.SettingSearchPage
import me.rerere.rikkahub.ui.pages.setting.SettingTTSProviderDetailPage
import me.rerere.rikkahub.ui.pages.setting.SettingTTSPage
import me.rerere.rikkahub.ui.pages.setting.SettingWebPage
import me.rerere.rikkahub.ui.pages.setting.SettingRpOptimizationsPage
import me.rerere.rikkahub.ui.pages.setting.SettingArtifactsPage
import me.rerere.rikkahub.ui.pages.setting.SettingTmdbPage
import me.rerere.rikkahub.ui.pages.setting.SettingPromptInjectionsPage
import me.rerere.rikkahub.ui.pages.setting.SettingLorebooksPage
import me.rerere.rikkahub.ui.pages.setting.SettingAdditionalContextDetailPage
import me.rerere.rikkahub.ui.pages.setting.SettingLorebookSettingsPage
import me.rerere.rikkahub.ui.pages.setting.SettingLorebookDetailPage
import me.rerere.rikkahub.ui.pages.setting.SettingSkillDetailPage
import me.rerere.rikkahub.ui.pages.setting.SettingSkillsPage
import me.rerere.rikkahub.ui.pages.setting.SettingInstructionsPage
import me.rerere.rikkahub.ui.pages.assistant.media.AssistantMediaPage
import me.rerere.rikkahub.ui.pages.assistant.media.AssistantMediaDetailPage
import me.rerere.rikkahub.ui.pages.share.handler.ShareHandlerPage
import me.rerere.rikkahub.ui.pages.webview.WebViewPage
import me.rerere.rikkahub.ui.pages.setting.SettingAndroidIntegrationPage
import me.rerere.rikkahub.ui.pages.setting.SettingUICustomizationPage
import me.rerere.rikkahub.ui.pages.setting.SettingFontsPage
import me.rerere.rikkahub.ui.pages.setting.AdaptiveSettingsScaffold
import me.rerere.rikkahub.ui.pages.setting.SettingsDestination
import me.rerere.rikkahub.share.ResolvedSharePayload
import me.rerere.rikkahub.share.readResolvedSharePayload
import me.rerere.rikkahub.ui.theme.LocalDarkMode
import me.rerere.rikkahub.ui.theme.RikkahubTheme
import me.rerere.rikkahub.service.EXTRA_IS_SPONTANEOUS_NOTIFICATION
import me.rerere.rikkahub.service.EXTRA_SPONTANEOUS_EVENT_ID
import me.rerere.rikkahub.service.EXTRA_SPONTANEOUS_MESSAGE
import me.rerere.rikkahub.service.EXTRA_SPONTANEOUS_RELATION
import me.rerere.rikkahub.service.ChatPersistenceMode
import me.rerere.rikkahub.data.ai.transformers.promptPlaceholderResolver
import me.rerere.rikkahub.data.model.getInitialMessageNodes
import me.rerere.rikkahub.ui.activity.QuickAskContinuationData
import me.rerere.rikkahub.ui.activity.readQuickAskContinuationData
import me.rerere.rikkahub.ui.activity.seedQuickAskChat
import me.rerere.rikkahub.utils.navigateToChatPage
import org.koin.android.ext.android.inject
import me.rerere.rikkahub.utils.fileSizeToString
import kotlin.uuid.Uuid

private const val TAG = "RouteActivity"

private fun String?.toUuidOrNull(): Uuid? =
    this?.let { raw -> runCatching { Uuid.parse(raw) }.getOrNull() }

internal data class SpontaneousNotificationData(
    val assistantId: String,
    val conversationId: String?,
    val eventId: String,
    val message: String,
    val relation: me.rerere.rikkahub.service.SpontaneousMessageRelation,
)

internal data class ResolvedSpontaneousChatTarget(
    val conversationId: Uuid,
    val persistenceMode: ChatPersistenceMode,
    val assistantId: Uuid,
    val focusLatestMessageKey: String? = null,
)

internal fun resolveSpontaneousNotificationRelation(
    relationExtra: String?,
    conversationId: String?,
): me.rerere.rikkahub.service.SpontaneousMessageRelation {
    return me.rerere.rikkahub.service.SpontaneousMessageRelation.fromWireValue(relationExtra)
        ?: if (conversationId.isNullOrBlank()) {
            me.rerere.rikkahub.service.SpontaneousMessageRelation.UNRELATED
        } else {
            me.rerere.rikkahub.service.SpontaneousMessageRelation.RECENT_CHAT
        }
}

internal suspend fun resolveSpontaneousNotificationTarget(
    data: SpontaneousNotificationData,
    isEventConsumed: (String) -> Boolean,
    getConsumedTarget: (String) -> ResolvedSpontaneousChatTarget?,
    updateAssistantSelection: suspend (Uuid) -> Unit,
    hasConversation: suspend (Uuid) -> Boolean,
    appendToConversation: suspend (Uuid, String, Uuid) -> Uuid?,
    seedDraftConversation: suspend (Uuid, String, Uuid?) -> Uuid?,
    markEventConsumed: (String, ResolvedSpontaneousChatTarget) -> Unit,
): ResolvedSpontaneousChatTarget? {
    val assistantId = runCatching { Uuid.parse(data.assistantId) }.getOrNull() ?: return null
    val message = data.message.trim()
    if (message.isBlank()) return null

    getConsumedTarget(data.eventId)?.let { consumedTarget ->
        updateAssistantSelection(consumedTarget.assistantId)
        val conversationExists = hasConversation(consumedTarget.conversationId)
        if (conversationExists) {
            val resolvedTarget = consumedTarget.copy(
                persistenceMode = ChatPersistenceMode.NORMAL,
                focusLatestMessageKey = data.eventId,
            )
            markEventConsumed(data.eventId, resolvedTarget)
            return resolvedTarget
        }
        if (consumedTarget.persistenceMode != ChatPersistenceMode.NORMAL) {
            seedDraftConversation(
                consumedTarget.assistantId,
                message,
                consumedTarget.conversationId,
            ) ?: return null
            return consumedTarget.copy(focusLatestMessageKey = data.eventId)
        } else {
            return null
        }
    }

    if (isEventConsumed(data.eventId)) {
        val conversationId = data.conversationId
            ?.let { raw -> runCatching { Uuid.parse(raw) }.getOrNull() }
            ?.takeIf { data.relation == me.rerere.rikkahub.service.SpontaneousMessageRelation.RECENT_CHAT }
            ?.takeIf { hasConversation(it) }
            ?: return null
        updateAssistantSelection(assistantId)
        return ResolvedSpontaneousChatTarget(
            conversationId = conversationId,
            persistenceMode = ChatPersistenceMode.NORMAL,
            assistantId = assistantId,
            focusLatestMessageKey = data.eventId,
        )
    }

    updateAssistantSelection(assistantId)

    val originalConversationId = data.conversationId?.let { raw ->
        runCatching { Uuid.parse(raw) }.getOrNull()
    }

    val target = when (data.relation) {
        me.rerere.rikkahub.service.SpontaneousMessageRelation.RECENT_CHAT -> {
            val existingConversationId = if (
                originalConversationId != null &&
                hasConversation(originalConversationId)
            ) {
                appendToConversation(assistantId, message, originalConversationId)
            } else {
                null
            }
            val conversationId = existingConversationId
                ?: seedDraftConversation(assistantId, message, null)
                ?: return null
            ResolvedSpontaneousChatTarget(
                conversationId = conversationId,
                persistenceMode = if (existingConversationId != null) {
                    ChatPersistenceMode.NORMAL
                } else {
                    ChatPersistenceMode.PERSIST_ON_REPLY
                },
                assistantId = assistantId,
                focusLatestMessageKey = data.eventId,
            )
        }

        me.rerere.rikkahub.service.SpontaneousMessageRelation.UNRELATED -> {
            val conversationId = seedDraftConversation(assistantId, message, null) ?: return null
            ResolvedSpontaneousChatTarget(
                conversationId = conversationId,
                persistenceMode = ChatPersistenceMode.PERSIST_ON_REPLY,
                assistantId = assistantId,
                focusLatestMessageKey = data.eventId,
            )
        }
    }

    markEventConsumed(data.eventId, target)
    return target
}

internal fun determineInitialChatScreen(
    defaultScreen: Screen.Chat,
    deepLinkedConversationId: String?,
    spontaneousTarget: ResolvedSpontaneousChatTarget?,
): Screen.Chat {
    return when {
        spontaneousTarget != null -> spontaneousTarget.toScreen()
        !deepLinkedConversationId.isNullOrBlank() -> Screen.Chat(id = deepLinkedConversationId)
        else -> defaultScreen
    }
}

private fun isSettingsPaneRoute(route: String?): Boolean {
    return route != null && (
        route.contains("Setting") ||
            route.contains("Assistant") ||
            route.contains("Backup") ||
            route.contains("Workspace")
        )
}

private fun ResolvedSpontaneousChatTarget.toScreen(): Screen.Chat {
    return Screen.Chat(
        id = conversationId.toString(),
        persistenceMode = persistenceMode.routeValue.takeIf { persistenceMode != ChatPersistenceMode.NORMAL },
        focusLatestMessageKey = focusLatestMessageKey,
    )
}

private fun me.rerere.rikkahub.data.datastore.ConsumedSpontaneousEventRecord.toResolvedSpontaneousTarget(): ResolvedSpontaneousChatTarget? {
    val conversationId = conversationId
        ?.let { raw -> runCatching { Uuid.parse(raw) }.getOrNull() }
        ?: return null
    val assistantId = assistantId
        ?.let { raw -> runCatching { Uuid.parse(raw) }.getOrNull() }
        ?: return null
    val persistenceMode = ChatPersistenceMode.fromRouteValue(persistenceMode)
        ?: ChatPersistenceMode.NORMAL
    return ResolvedSpontaneousChatTarget(
        conversationId = conversationId,
        persistenceMode = persistenceMode,
        assistantId = assistantId,
    )
}

class RouteActivity : ComponentActivity() {
    private val highlighter by inject<Highlighter>()
    private val settingsStore by inject<SettingsStore>()
    private val spontaneousMessagingStateStore by inject<SpontaneousMessagingStateStore>()
    private val chatService by inject<me.rerere.rikkahub.service.ChatService>()
    private val conversationRepo by inject<me.rerere.rikkahub.data.repository.ConversationRepository>()
    private val memoryRepo by inject<me.rerere.rikkahub.data.repository.MemoryRepository>()
    private var navStack by mutableStateOf<NavHostController?>(null)
    private var pendingTextSelection by mutableStateOf<QuickAskContinuationData?>(null)
    private var pendingConversationId by mutableStateOf<String?>(null)
    private var pendingResolvedSpontaneousTarget by mutableStateOf<ResolvedSpontaneousChatTarget?>(null)
    private var pendingShareIntent by mutableStateOf<ResolvedSharePayload?>(null)
    private var pendingOpenStudio by mutableStateOf(false)
    private var pendingStudioItemId by mutableStateOf<String?>(null)
    private var pendingOpenLibrary by mutableStateOf(false)
    private var pendingNewChat by mutableStateOf(false)
    private var initialChatScreen by mutableStateOf<Screen.Chat?>(null)
    private var hasSuccessfulReplyBeforeSetup by mutableStateOf<Boolean?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            enableEdgeToEdge()
            androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
            disableNavigationBarContrast()
            super.onCreate(savedInstanceState)
            lifecycleScope.launch {
                hasSuccessfulReplyBeforeSetup = withContext(Dispatchers.IO) {
                    conversationRepo.hasSuccessfulAssistantReply()
                }
            }
            
            // Track app launch and initialize usage stats
            lifecycleScope.launch(Dispatchers.IO) {
                kotlinx.coroutines.delay(1500)
                runCatching { conversationRepo.initUsageStats() }
                    .onFailure { android.util.Log.e(TAG, "initUsageStats failed", it) }
                runCatching { conversationRepo.backfillDailyActivityFromConversationHistoryIfNeeded() }
                    .onFailure { android.util.Log.e(TAG, "daily activity backfill failed", it) }
                runCatching { conversationRepo.backfillUsageStatsFromHistoryIfNeeded() }
                    .onFailure { android.util.Log.e(TAG, "usage stats backfill failed", it) }
                runCatching { memoryRepo.backfillLegacyMemoriesToClaimsIfNeeded() }
                    .onFailure { android.util.Log.e(TAG, "memory_claim Stage B backfill failed", it) }
                runCatching { conversationRepo.incrementAppLaunches() }
                    .onFailure { android.util.Log.e(TAG, "increment app launches failed", it) }
            }
            
            val spontaneousNotification = intent.toSpontaneousNotificationData()
            val intentAssistantId = if (spontaneousNotification == null) {
                intent?.getStringExtra(EXTRA_ASSISTANT_ID)
            } else {
                null
            }
            val intentConversationId = if (spontaneousNotification == null) {
                intent?.getStringExtra(EXTRA_CONVERSATION_ID)
            } else {
                null
            }
            val intentWebServerSettings = intent?.getBooleanExtra("webServerSettings", false) == true
            if (intent?.getBooleanExtra(EXTRA_OPEN_STUDIO, false) == true) {
                pendingOpenStudio = true
                pendingStudioItemId = intent?.getStringExtra(EXTRA_STUDIO_ITEM_ID)
            }
            if (intent?.getBooleanExtra(EXTRA_OPEN_LIBRARY, false) == true) {
                pendingOpenLibrary = true
            }
            if (intent?.getBooleanExtra(EXTRA_NEW_CHAT, false) == true) {
                pendingNewChat = true
            }
            pendingTextSelection = intent?.readQuickAskContinuationData()
            pendingShareIntent = intent?.readResolvedSharePayload()
            lifecycleScope.launch {
                // A conversation hand-off from the assistant overlay must select its
                // character before ChatVM initializes. This also covers the short window
                // where the in-memory conversation is released while the app task resumes.
                if (!intentConversationId.isNullOrBlank()) {
                    intentAssistantId.toUuidOrNull()?.let { assistantId ->
                        settingsStore.updateAssistant(assistantId)
                        settingsStore.markAssistantUsed(assistantId)
                    }
                }
                initialChatScreen = determineInitialChatScreen(
                    defaultScreen = defaultStartScreen(),
                    deepLinkedConversationId = intentConversationId,
                    spontaneousTarget = spontaneousNotification?.let { resolveSpontaneousChatTarget(it) },
                )
            }

            setContent {
                val navStack = rememberNavController()
                this.navStack = navStack
                RikkahubTheme {
                    val startScreen = initialChatScreen
                    if (startScreen == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        )
                    } else {
                        val context = LocalContext.current
                        ShareHandler(navStack)
                        TextSelectionHandler(navStack)
                        NotificationHandler(navStack)
                        AppRoutes(navStack, startScreen)
                        
                        LaunchedEffect(intentWebServerSettings) {
                            if (intentWebServerSettings) {
                                navStack.navigate(Screen.SettingWeb)
                            }
                        }
                        LaunchedEffect(pendingOpenStudio, pendingStudioItemId) {
                            if (pendingOpenStudio) {
                                val targetItemId = pendingStudioItemId
                                pendingOpenStudio = false
                                pendingStudioItemId = null
                                navStack.navigate(Screen.Studio(itemId = targetItemId)) {
                                    launchSingleTop = true
                                }
                            }
                        }
                        LaunchedEffect(pendingOpenLibrary) {
                            if (pendingOpenLibrary) {
                                pendingOpenLibrary = false
                                navStack.navigate(Screen.Library) {
                                    launchSingleTop = true
                                }
                            }
                        }
                        LaunchedEffect(pendingNewChat) {
                            if (pendingNewChat) {
                                pendingNewChat = false
                                navigateToChatPage(navStack, chatId = Uuid.random())
                            }
                        }
                    }
                }
            }
            
            // Handle assistant shortcut - navigate directly by waiting for navStack to be ready
            if (intentAssistantId != null && intentConversationId.isNullOrBlank()) {
                lifecycleScope.launch {
                    // Wait for navStack to be ready (set in composition)
                    while (navStack == null) {
                        kotlinx.coroutines.delay(50)
                    }
                    try {
                        val assistantId = Uuid.parse(intentAssistantId)
                        // Update the selected assistant
                        settingsStore.updateAssistant(assistantId)
                        // Mark as recently used
                        settingsStore.markAssistantUsed(assistantId)
                        // Navigate to a new chat
                        navStack?.let { navigateToChatPage(it, chatId = Uuid.random()) }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Fatal error in RouteActivity.onCreate", e)
        }
    }

    private var screenOffReceiver: android.content.BroadcastReceiver? = null

    override fun onStart() {
        super.onStart()
        if (screenOffReceiver == null) {
            screenOffReceiver = object : android.content.BroadcastReceiver() {
                override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
                    if (intent?.action == android.content.Intent.ACTION_SCREEN_OFF) {
                        AppLockManager.onScreenOff()
                    }
                }
            }
            registerReceiver(screenOffReceiver, android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_OFF))
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            AppLockManager.onAppBackgrounded()
        }
    }

    override fun onResume() {
        super.onResume()
        AppLockManager.onAppForegrounded(settingsStore.settingsFlow.value.securitySettings)
        // Republish dynamic shortcuts on every foreground visit. ShortcutManagerCompat
        // rate-limits background callers, so the foreground is the one place a rejected
        // (or launcher-dropped) publish can be retried safely - and when nothing changed
        // AppShortcutManager skips the work in a cheap signature check.
        lifecycleScope.launch {
            val settings = settingsStore.settingsFlow.value
            runCatching {
                withContext(Dispatchers.IO) {
                    me.rerere.rikkahub.utils.AppShortcutManager(applicationContext)
                        .updateAssistantShortcuts(settings.recentlyUsedAssistants, settings.assistants)
                }
            }.onFailure { android.util.Log.w(TAG, "Shortcut republish failed", it) }
        }
    }

    override fun onDestroy() {
        screenOffReceiver?.let {
            runCatching { unregisterReceiver(it) }
            screenOffReceiver = null
        }
        if (!isChangingConfigurations) {
            ChatSessionDraftStore.clear()
        }
        super.onDestroy()
    }

    private fun disableNavigationBarContrast() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
    }

    private fun defaultStartScreen(): Screen.Chat {
        return Screen.Chat(
            id = if (readBooleanPreference("create_new_conversation_on_start", true)) {
                Uuid.random().toString()
            } else {
                readStringPreference(
                    "lastConversationId",
                    Uuid.random().toString()
                ) ?: Uuid.random().toString()
            }
        )
    }

    private fun navigateToIncomingConversation(conversationIdText: String) {
        conversationIdText.toUuidOrNull()?.let { conversationId ->
            val controller = navStack
            if (controller == null || initialChatScreen == null) {
                // A NavHostController is created before AppRoutes installs its graph. An
                // incoming intent in that window would make navigate() throw, so defer it
                // until NotificationHandler is composed with the real chat NavHost.
                pendingConversationId = conversationId.toString()
            } else {
                navigateToChatPage(controller, chatId = conversationId)
            }
        }
    }

    private fun Intent?.toSpontaneousNotificationData(): SpontaneousNotificationData? {
        if (this == null || !getBooleanExtra(EXTRA_IS_SPONTANEOUS_NOTIFICATION, false)) {
            return null
        }

        val assistantId = getStringExtra("assistantId") ?: return null
        val eventId = getStringExtra(EXTRA_SPONTANEOUS_EVENT_ID) ?: return null
        val message = getStringExtra(EXTRA_SPONTANEOUS_MESSAGE) ?: return null
        val conversationId = getStringExtra("conversationId")
        val relation = resolveSpontaneousNotificationRelation(
            relationExtra = getStringExtra(EXTRA_SPONTANEOUS_RELATION),
            conversationId = conversationId,
        )

        return SpontaneousNotificationData(
            assistantId = assistantId,
            conversationId = conversationId,
            eventId = eventId,
            message = message,
            relation = relation,
        )
    }

    @Composable
    private fun ShareHandler(navBackStack: NavHostController) {
        val shareData = pendingShareIntent
        LaunchedEffect(navBackStack, shareData) {
            val currentShareData = shareData ?: return@LaunchedEffect
            pendingShareIntent = null
            runCatching {
                navBackStack.navigate(
                    Screen.ShareHandler(
                        text = currentShareData.text,
                        files = currentShareData.attachmentUris()
                    )
                )
            }.onFailure { throwable ->
                android.util.Log.e(TAG, "Share navigation failed", throwable)
                navBackStack.navigate(
                    Screen.ShareHandler(
                        text = currentShareData.text,
                        files = currentShareData.attachmentUris()
                    )
                )
            }
        }
    }

    @Composable
    private fun NotificationHandler(navBackStack: NavHostController) {
        val spontaneousTarget = pendingResolvedSpontaneousTarget
        val conversationIdStr = pendingConversationId
        LaunchedEffect(spontaneousTarget, conversationIdStr) {
            if (spontaneousTarget != null) {
                pendingResolvedSpontaneousTarget = null
                navigateToChatPage(
                    navController = navBackStack,
                    chatId = spontaneousTarget.conversationId,
                    persistenceMode = spontaneousTarget.persistenceMode.routeValue
                        .takeIf { spontaneousTarget.persistenceMode != ChatPersistenceMode.NORMAL },
                    focusLatestMessageKey = spontaneousTarget.focusLatestMessageKey,
                )
            } else if (conversationIdStr != null) {
                pendingConversationId = null
                runCatching { Uuid.parse(conversationIdStr) }
                    .getOrNull()
                    ?.let { conversationId ->
                        navigateToChatPage(navBackStack, chatId = conversationId)
                    }
            }
        }
    }

    private suspend fun resolveSpontaneousChatTarget(
        data: SpontaneousNotificationData,
    ): ResolvedSpontaneousChatTarget? {
        return resolveSpontaneousNotificationTarget(
            data = data,
            isEventConsumed = spontaneousMessagingStateStore::isEventConsumed,
            getConsumedTarget = { eventId ->
                spontaneousMessagingStateStore.getConsumedEventRecord(eventId)
                    ?.toResolvedSpontaneousTarget()
            },
            updateAssistantSelection = { assistantId ->
                settingsStore.updateAssistant(assistantId)
                settingsStore.markAssistantUsed(assistantId)
            },
            hasConversation = { conversationId ->
                conversationRepo.getConversationById(conversationId) != null
            },
            appendToConversation = { assistantId, message, conversationId ->
                chatService.persistSpontaneousAssistantMessage(
                    assistantId = assistantId,
                    content = message,
                    conversationId = conversationId,
                ).id
            },
            seedDraftConversation = { assistantId, message, conversationId ->
                chatService.seedSpontaneousDraftConversation(
                    assistantId = assistantId,
                    content = message,
                    conversationId = conversationId ?: Uuid.random(),
                ).id
            },
            markEventConsumed = { eventId, target ->
                spontaneousMessagingStateStore.markEventConsumed(
                    eventId = eventId,
                    conversationId = target.conversationId,
                    assistantId = target.assistantId,
                    persistenceMode = target.persistenceMode.routeValue,
                )
            },
        )
    }

    @Composable
    private fun TextSelectionHandler(navBackStack: NavHostController) {
        val data = pendingTextSelection
        val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle()

        LaunchedEffect(data) {
            if (data != null) {
                try {
                    val assistantId = data.assistantId?.takeIf { it.isNotBlank() }?.let {
                        runCatching { Uuid.parse(it) }.getOrNull()
                    } ?: settings.assistantId

                    // Select the right assistant and mark it as used
                    settingsStore.updateAssistant(assistantId)
                    settingsStore.markAssistantUsed(assistantId)

                    val conversationId = Uuid.random()
                    val persisted = me.rerere.rikkahub.ui.activity.buildQuickAskPersistedConversation(
                        conversationId = conversationId,
                        assistantId = assistantId,
                        data = data,
                    )
                    if (persisted != null) {
                        chatService.saveConversation(conversationId, persisted)
                    }
                    pendingTextSelection = null
                    navigateToChatPage(navBackStack, chatId = conversationId)
                } catch (e: Exception) {
                    pendingTextSelection = null
                    e.printStackTrace()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        android.util.Log.d(TAG, "onNewIntent called")
        val conversationIdText = intent.getStringExtra(EXTRA_CONVERSATION_ID)
        val assistantIdText = intent.getStringExtra(EXTRA_ASSISTANT_ID)
        android.util.Log.d(TAG, "Intent extras: conversationId=$conversationIdText, assistantId=$assistantIdText")
        pendingShareIntent = intent.readResolvedSharePayload()
        pendingTextSelection = intent.readQuickAskContinuationData() ?: pendingTextSelection

        if (intent.getBooleanExtra("webServerSettings", false)) {
            navStack?.navigate(Screen.SettingWeb)
            return
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_STUDIO, false)) {
            pendingStudioItemId = intent.getStringExtra(EXTRA_STUDIO_ITEM_ID)
            pendingOpenStudio = true
            return
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_LIBRARY, false)) {
            pendingOpenLibrary = true
            return
        }
        if (intent.getBooleanExtra(EXTRA_NEW_CHAT, false)) {
            pendingNewChat = true
            return
        }
        intent.toSpontaneousNotificationData()?.let { notification ->
            lifecycleScope.launch {
                resolveSpontaneousChatTarget(notification)?.let { target ->
                    if (navStack == null) {
                        initialChatScreen = target.toScreen()
                    } else {
                        pendingResolvedSpontaneousTarget = target
                    }
                }
            }
            return
        }
        
        // Overlay hand-offs include both IDs. Select the character first, then navigate so a
        // cold/recreated ChatService state cannot fall back to the previous character.
        if (!conversationIdText.isNullOrBlank() && !assistantIdText.isNullOrBlank()) {
            lifecycleScope.launch {
                assistantIdText.toUuidOrNull()?.let { assistantId ->
                    settingsStore.updateAssistant(assistantId)
                    settingsStore.markAssistantUsed(assistantId)
                }
                navigateToIncomingConversation(conversationIdText)
            }
            return
        }

        // Navigate to the chat screen if a conversation ID is provided.
        conversationIdText?.let { text ->
            android.util.Log.d(TAG, "Navigating to conversation: $text")
            navigateToIncomingConversation(text)
        }
        
        // Handle assistant shortcut - navigate directly instead of using state
        assistantIdText?.let { assistantIdStr ->
            android.util.Log.d(TAG, "Handling assistant shortcut directly: $assistantIdStr")
            lifecycleScope.launch {
                try {
                    val assistantId = Uuid.parse(assistantIdStr)
                    android.util.Log.d(TAG, "Updating to assistant: $assistantId")
                    // Update the selected assistant
                    settingsStore.updateAssistant(assistantId)
                    // Mark as recently used
                    settingsStore.markAssistantUsed(assistantId)
                    // Navigate to a new chat
                    val newChatId = Uuid.random()
                    android.util.Log.d(TAG, "Navigating to new chat: $newChatId")
                    navStack?.let { navigateToChatPage(it, chatId = newChatId) }
                    android.util.Log.d(TAG, "Navigation complete")
                } catch (e: Exception) {
                    android.util.Log.e(TAG, "Error handling assistant shortcut", e)
                    e.printStackTrace()
                }
            }
        }
    }

    companion object {
        const val EXTRA_CONVERSATION_ID = "conversationId"
        const val EXTRA_ASSISTANT_ID = "assistantId"
        const val EXTRA_OPEN_STUDIO = "openStudio"
        const val EXTRA_STUDIO_ITEM_ID = "studioItemId"
        const val EXTRA_OPEN_LIBRARY = "openLibrary"
        const val EXTRA_NEW_CHAT = "newChat"
    }

    @Composable
    fun AppRoutes(navBackStack: NavHostController, startDestination: Screen.Chat) {
        val toastState = rememberAppToasterState()
        val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle()
        val tts = rememberCustomTtsState()
        val stt = rememberCustomSttState()
        val motionPolicy = LocalMotionPolicy.current
        SharedTransitionLayout {
            CompositionLocalProvider(
                LocalNavController provides navBackStack,
                LocalSharedTransitionScope provides this,
                LocalSettings provides settings,
                LocalHighlighter provides highlighter,
                LocalToaster provides toastState,
                LocalTTSState provides tts,
                LocalSTTState provides stt,
            ) {
                // Listen for API key authentication / quota errors and notify user
                LaunchedEffect(Unit) {
                    KeyRoulette.default().authErrorEvents.collect { event ->
                        val keyLabel = event.keyName.ifBlank { "API Key" }
                        toastState.show(
                            message = this@RouteActivity.getString(R.string.api_key_auth_error_toast, keyLabel),
                            type = ToastType.Error,
                            action = ToastAction(
                                label = this@RouteActivity.getString(R.string.api_key_auth_error_action),
                                onClick = {
                                    if (event.providerId != kotlin.uuid.Uuid.NIL) {
                                        navBackStack.navigate(Screen.SettingProviderDetail(event.providerId.toString()))
                                    } else {
                                        navBackStack.navigate(Screen.SettingProvider)
                                    }
                                }
                            )
                        )
                    }
                }

                // Check for backup cleanup results and show toast
                LaunchedEffect(Unit) {
                    val prefs = this@RouteActivity.getSharedPreferences("backup_cleanup", MODE_PRIVATE)
                    val unsupportedBytes = prefs.getLong("unsupported_bytes", 0)
                    val issuesFixed = prefs.getInt("issues_fixed", 0)
                    val skippedRows = prefs.getInt("db_skipped_rows", 0)
                    
                    if (unsupportedBytes > 0 || issuesFixed > 0 || skippedRows > 0) {
                        // Clear the stored values
                        prefs.edit().clear().apply()
                        
                        // Build cleanup message
                        val parts = mutableListOf<String>()
                        if (unsupportedBytes > 0) {
                            parts.add(
                                this@RouteActivity.getString(
                                    R.string.backup_restore_import_cleanup_unsupported,
                                    unsupportedBytes.fileSizeToString()
                                )
                            )
                        }
                        if (issuesFixed > 0) {
                            parts.add(
                                this@RouteActivity.getString(
                                    R.string.backup_restore_import_cleanup_invalid_references,
                                    issuesFixed
                                )
                            )
                        }
                        if (skippedRows > 0) {
                            parts.add(
                                this@RouteActivity.getString(
                                    R.string.backup_restore_import_cleanup_corrupt_removed,
                                    skippedRows
                                )
                            )
                        }
                        
                        val message = this@RouteActivity.getString(
                            R.string.backup_restore_import_cleanup_summary,
                            parts.joinToString(", ")
                        )
                        toastState.show(message, type = me.rerere.rikkahub.ui.components.ui.ToastType.Info)
                    }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                TTSController()
                val shouldShowSetup = !settings.init &&
                    !settings.setupCompleted &&
                    hasSuccessfulReplyBeforeSetup == false
                LaunchedEffect(shouldShowSetup) {
                    if (shouldShowSetup) {
                        navBackStack.navigate(Screen.Setup) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
                val actualStartDestination: Screen = if (shouldShowSetup) {
                    Screen.Setup
                } else {
                    startDestination
                }
                val windowSize = currentWindowDpSize()
                val useWideSettingsLayout = windowSize.width >= 840.dp && windowSize.height >= 600.dp
                NavHost(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    startDestination = actualStartDestination,
                    navController = navBackStack,
                    enterTransition = {
                        if (
                            useWideSettingsLayout &&
                            isSettingsPaneRoute(initialState.destination.route) &&
                            isSettingsPaneRoute(targetState.destination.route)
                        ) {
                            EnterTransition.None
                        } else {
                            rootEnterTransition(motionPolicy)
                        }
                    },
                    exitTransition = {
                        if (
                            useWideSettingsLayout &&
                            isSettingsPaneRoute(initialState.destination.route) &&
                            isSettingsPaneRoute(targetState.destination.route)
                        ) {
                            ExitTransition.None
                        } else {
                            rootExitTransition(motionPolicy)
                        }
                    },
                    popEnterTransition = {
                        if (
                            useWideSettingsLayout &&
                            isSettingsPaneRoute(initialState.destination.route) &&
                            isSettingsPaneRoute(targetState.destination.route)
                        ) {
                            EnterTransition.None
                        } else {
                            rootPopEnterTransition(motionPolicy)
                        }
                    },
                    popExitTransition = {
                        if (
                            useWideSettingsLayout &&
                            isSettingsPaneRoute(initialState.destination.route) &&
                            isSettingsPaneRoute(targetState.destination.route)
                        ) {
                            ExitTransition.None
                        } else {
                            rootPopExitTransition(motionPolicy)
                        }
                    }
                ) {
                    composable<Screen.Chat> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.Chat>()
                        val initialChatTarget = route.toChatRouteTarget()
                        val activeChatTarget by backStackEntry.savedStateHandle
                            .getStateFlow(CHAT_ROUTE_TARGET_KEY, initialChatTarget)
                            .collectAsStateWithLifecycle()
                        ChatPage(
                            target = activeChatTarget,
                        )
                    }

                    composable<Screen.ShareHandler> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.ShareHandler>()
                        ShareHandlerPage(
                            text = route.text,
                            files = route.files
                        )
                    }

                    composable<Screen.Setup> {
                        OnboardingPage()
                    }



                    // All assistant-related routes share the same AnimatedVisibilityScope
                    // for seamless hero animations across all screens
                    composable<Screen.Assistant> {
                        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@composable) {
                            AdaptiveSettingsScaffold(selected = SettingsDestination.Assistants) {
                                AssistantPage()
                            }
                        }
                    }

                    composable<Screen.AssistantDetail> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.AssistantDetail>()
                        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@composable) {
                            AdaptiveSettingsScaffold(selected = SettingsDestination.Assistants) {
                                AssistantDetailPage(
                                    id = route.id,
                                    startRoute = route.startRoute,
                                    initialMemoryTab = route.initialMemoryTab,
                                    scrollToMemoryId = route.scrollToMemoryId
                                )
                            }
                        }
                    }

                    composable<Screen.MemorySummary> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.MemorySummary>()
                        me.rerere.rikkahub.ui.pages.assistant.detail.MemorySummaryPage(
                            assistantId = route.assistantId,
                            navBackStack = navBackStack,
                        )
                    }

                    composable<Screen.Menu> {
                        MenuPage()
                    }

                    composable<Screen.Setting> {
                        AdaptiveSettingsScaffold(
                            selected = SettingsDestination.Display,
                            compactContent = { SettingPage() },
                        ) {
                            SettingDisplayPage()
                        }
                    }

                    composable<Screen.Backup> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.Backup>()
                        val initialTab = me.rerere.rikkahub.ui.pages.backup.BackupTab.fromRoute(route.tab)
                        AdaptiveSettingsScaffold(
                            selected = when (initialTab) {
                                me.rerere.rikkahub.ui.pages.backup.BackupTab.WebDav -> SettingsDestination.BackupWebDav
                                me.rerere.rikkahub.ui.pages.backup.BackupTab.Local -> SettingsDestination.BackupLocal
                            }
                        ) {
                            BackupPage(initialTab = initialTab)
                        }
                    }

                    composable<Screen.BackupWebDav> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.BackupWebDav) {
                            BackupPage(initialTab = me.rerere.rikkahub.ui.pages.backup.BackupTab.WebDav)
                        }
                    }

                    composable<Screen.BackupLocal> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.BackupLocal) {
                            BackupPage(initialTab = me.rerere.rikkahub.ui.pages.backup.BackupTab.Local)
                        }
                    }

                    composable<Screen.SettingLocalLlm> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Providers) {
                            me.rerere.rikkahub.ui.pages.setting.locallm.SettingLocalLlmPage()
                        }
                    }

                    composable<Screen.ImageGen> {
                        ImageGenPage()
                    }

                    composable<Screen.Studio> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.Studio>()
                        StudioPage(initialItemId = route.itemId)
                    }

                    composable<Screen.StoryStudio> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.StoryStudio>()
                        StoryStudioPage(initialStoryId = route.storyId)
                    }

                    composable<Screen.Library> {
                        LibraryPage()
                    }

                    composable<Screen.VoiceMemos> {
                        VoiceMemosPage()
                    }

                    composable<Screen.WebView> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.WebView>()
                        WebViewPage(route.url, route.content)
                    }

                    composable<Screen.SettingDisplay> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Display) {
                            SettingDisplayPage()
                        }
                    }

                    composable<Screen.SettingProvider>(
                        enterTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (
                                initialState.destination.route?.contains("SettingSearch") == true ||
                                initialState.destination.route?.contains("SettingTTS") == true
                            ) {
                                lateralEnterTransition(offset = { -it }, motionPolicy = motionPolicy)
                            } else {
                                null
                            }
                        },
                        exitTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (
                                targetState.destination.route?.contains("SettingSearch") == true ||
                                targetState.destination.route?.contains("SettingTTS") == true
                            ) {
                                lateralExitTransition(offset = { -it }, motionPolicy = motionPolicy)
                            } else {
                                null
                            }
                        },
                        popEnterTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (
                                initialState.destination.route?.contains("SettingSearch") == true ||
                                initialState.destination.route?.contains("SettingTTS") == true
                            ) {
                                lateralEnterTransition(offset = { -it }, motionPolicy = motionPolicy)
                            } else {
                                null
                            }
                        },
                        popExitTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (
                                targetState.destination.route?.contains("SettingSearch") == true ||
                                targetState.destination.route?.contains("SettingTTS") == true
                            ) {
                                lateralExitTransition(offset = { -it }, motionPolicy = motionPolicy)
                            } else {
                                null
                            }
                        }
                    ) {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.ProviderModels) {
                            SettingProviderPage()
                        }
                    }

                    composable<Screen.SettingProviderDetail> {
                        val route = it.toRoute<Screen.SettingProviderDetail>()
                        val id = Uuid.parse(route.providerId)
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Providers) {
                            SettingProviderDetailPage(id = id)
                        }
                    }

                    composable<Screen.SettingTTSProviderDetail> {
                        val route = it.toRoute<Screen.SettingTTSProviderDetail>()
                        val id = Uuid.parse(route.providerId)
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Tts) {
                            SettingTTSProviderDetailPage(id = id)
                        }
                    }

                    composable<Screen.SettingModels> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Models) {
                            SettingModelPage()
                        }
                    }

                    composable<Screen.SettingSecurity> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Security) {
                            SettingSecurityPage()
                        }
                    }

                    composable<Screen.SettingAbout> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Security) {
                            SettingAboutPage()
                        }
                    }

                    composable<Screen.SettingChatStorage> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.ChatStorage) {
                            SettingChatStoragePage()
                        }
                    }

                    composable<Screen.SettingSearch>(
                        enterTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (initialState.destination.route?.contains("SettingProvider") == true) {
                                lateralEnterTransition(offset = { it }, motionPolicy = motionPolicy)
                            } else if (initialState.destination.route?.contains("SettingTTS") == true) {
                                lateralEnterTransition(offset = { -it }, motionPolicy = motionPolicy)
                            } else {
                                null
                            }
                        },
                        exitTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (targetState.destination.route?.contains("SettingProvider") == true) {
                                lateralExitTransition(offset = { it }, motionPolicy = motionPolicy)
                            } else if (targetState.destination.route?.contains("SettingTTS") == true) {
                                lateralExitTransition(offset = { -it }, motionPolicy = motionPolicy)
                            } else {
                                null
                            }
                        },
                        popEnterTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (initialState.destination.route?.contains("SettingProvider") == true) {
                                lateralEnterTransition(offset = { it }, motionPolicy = motionPolicy)
                            } else if (initialState.destination.route?.contains("SettingTTS") == true) {
                                lateralEnterTransition(offset = { -it }, motionPolicy = motionPolicy)
                            } else {
                                null
                            }
                        },
                        popExitTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (targetState.destination.route?.contains("SettingProvider") == true) {
                                lateralExitTransition(offset = { it }, motionPolicy = motionPolicy)
                            } else if (targetState.destination.route?.contains("SettingTTS") == true) {
                                lateralExitTransition(offset = { -it }, motionPolicy = motionPolicy)
                            } else {
                                null
                            }
                        }
                    ) {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Search) {
                            SettingProviderPage(initialTab = me.rerere.rikkahub.ui.pages.setting.ProvidersTab.Search)
                        }
                    }

                    composable<Screen.SettingTTS>(
                        enterTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (
                                initialState.destination.route?.contains("SettingProvider") == true ||
                                initialState.destination.route?.contains("SettingSearch") == true
                            ) {
                                lateralEnterTransition(offset = { it }, motionPolicy = motionPolicy)
                            } else {
                                null
                            }
                        },
                        exitTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (
                                targetState.destination.route?.contains("SettingProvider") == true ||
                                targetState.destination.route?.contains("SettingSearch") == true
                            ) {
                                lateralExitTransition(offset = { it }, motionPolicy = motionPolicy)
                            } else {
                                null
                            }
                        },
                        popEnterTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (
                                initialState.destination.route?.contains("SettingProvider") == true ||
                                initialState.destination.route?.contains("SettingSearch") == true
                            ) {
                                lateralEnterTransition(offset = { it }, motionPolicy = motionPolicy)
                            } else {
                                null
                            }
                        },
                        popExitTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (
                                targetState.destination.route?.contains("SettingProvider") == true ||
                                targetState.destination.route?.contains("SettingSearch") == true
                            ) {
                                lateralExitTransition(offset = { it }, motionPolicy = motionPolicy)
                            } else {
                                null
                            }
                        }
                    ) {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Tts) {
                            SettingProviderPage(initialTab = me.rerere.rikkahub.ui.pages.setting.ProvidersTab.Tts)
                        }
                    }

                    composable<Screen.SettingWeb> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Web) {
                            SettingWebPage()
                        }
                    }

                    composable<Screen.SettingBrowser> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Browser) {
                            me.rerere.rikkahub.ui.pages.setting.SettingBrowserPage()
                        }
                    }

                    composable<Screen.BrowserSecrets> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.BrowserSecrets) {
                            me.rerere.rikkahub.ui.browser.BrowserSecretsScreen()
                        }
                    }

                    composable<Screen.SettingMcp> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Mcp) {
                            SettingMcpPage()
                        }
                    }

                    composable<Screen.SettingRpOptimizations> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.RpOptimizations) {
                            SettingRpOptimizationsPage()
                        }
                    }

                    composable<Screen.SettingArtifacts> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.RpOptimizations) {
                            SettingArtifactsPage()
                        }
                    }

                    composable<Screen.SettingTmdb> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Mcp) {
                            SettingTmdbPage()
                        }
                    }

                    composable<Screen.SettingPromptInjections> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.PromptInjections) {
                            SettingPromptInjectionsPage()
                        }
                    }

                    composable<Screen.SettingAdditionalContext> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.AdditionalContext) {
                            SettingPromptInjectionsPage(initialPage = 1)
                        }
                    }

                    composable<Screen.SettingLorebooks>(
                        enterTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (initialState.destination.route?.contains("SettingSkills") == true) {
                                lateralEnterTransition(
                                    offset = { it },
                                    motionPolicy = motionPolicy
                                )
                            } else {
                                null
                            }
                        },
                        exitTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (targetState.destination.route?.contains("SettingSkills") == true) {
                                lateralExitTransition(
                                    offset = { it },
                                    motionPolicy = motionPolicy
                                )
                            } else {
                                null
                            }
                        },
                        popEnterTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (initialState.destination.route?.contains("SettingSkills") == true) {
                                lateralEnterTransition(
                                    offset = { it },
                                    motionPolicy = motionPolicy
                                )
                            } else {
                                null
                            }
                        },
                        popExitTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (targetState.destination.route?.contains("SettingSkills") == true) {
                                lateralExitTransition(
                                    offset = { it },
                                    motionPolicy = motionPolicy
                                )
                            } else {
                                null
                            }
                        }
                    ) {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Lorebooks) {
                            SettingLorebooksPage()
                        }
                    }

                    composable<Screen.SettingSkillDetail> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.SettingSkillDetail>()
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Skills) {
                            SettingSkillDetailPage(id = route.id)
                        }
                    }

                    composable<Screen.SettingAdditionalContextCreate> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.AdditionalContext) {
                            SettingAdditionalContextDetailPage()
                        }
                    }

                    composable<Screen.SettingAdditionalContextDetail> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.SettingAdditionalContextDetail>()
                        AdaptiveSettingsScaffold(selected = SettingsDestination.AdditionalContext) {
                            SettingAdditionalContextDetailPage(id = route.id)
                        }
                    }

                    composable<Screen.SettingLorebookSettings> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.SettingLorebookSettings>()
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Lorebooks) {
                            SettingLorebookSettingsPage(id = route.id)
                        }
                    }

                    composable<Screen.SettingLorebookDetail> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.SettingLorebookDetail>()
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Lorebooks) {
                            SettingLorebookDetailPage(id = route.id, scrollToEntryId = route.scrollToEntryId)
                        }
                    }

                    composable<Screen.SettingSkills>(
                        enterTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (initialState.destination.route?.contains("SettingLorebooks") == true) {
                                lateralEnterTransition(
                                    offset = { -it },
                                    motionPolicy = motionPolicy
                                )
                            } else {
                                null
                            }
                        },
                        exitTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (targetState.destination.route?.contains("SettingLorebooks") == true) {
                                lateralExitTransition(
                                    offset = { -it },
                                    motionPolicy = motionPolicy
                                )
                            } else {
                                null
                            }
                        },
                        popEnterTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (initialState.destination.route?.contains("SettingLorebooks") == true) {
                                lateralEnterTransition(
                                    offset = { -it },
                                    motionPolicy = motionPolicy
                                )
                            } else {
                                null
                            }
                        },
                        popExitTransition = {
                            if (useWideSettingsLayout) {
                                null
                            } else if (targetState.destination.route?.contains("SettingLorebooks") == true) {
                                lateralExitTransition(
                                    offset = { -it },
                                    motionPolicy = motionPolicy
                                )
                            } else {
                                null
                            }
                        }
                    ) { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.SettingSkills>()
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Skills) {
                            SettingSkillsPage(scrollToSkillId = route.scrollToSkillId)
                        }
                    }

                    composable<Screen.SettingInstructions> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Skills) {
                            SettingInstructionsPage()
                        }
                    }

                    composable<Screen.AssistantMedia> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.AssistantMedia>()
                        AssistantMediaPage(assistantId = route.assistantId)
                    }

                    composable<Screen.AssistantMediaDetail> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.AssistantMediaDetail>()
                        AssistantMediaDetailPage(
                            assistantId = route.assistantId,
                            mediaId = route.mediaId,
                            mediaType = route.mediaType
                        )
                    }

                    composable<Screen.Developer> {
                        DeveloperPage()
                    }

                    composable<Screen.SettingAndroidIntegration> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.AndroidIntegration) {
                            SettingAndroidIntegrationPage()
                        }
                    }

                    composable<Screen.SettingUICustomization> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.UiCustomization) {
                            SettingUICustomizationPage()
                        }
                    }

                    composable<Screen.SettingFonts> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Fonts) {
                            SettingFontsPage()
                        }
                    }

                    composable<Screen.Workspaces> {
                        AdaptiveSettingsScaffold(selected = SettingsDestination.Workspaces) {
                            WorkspacePage()
                        }
                    }

                    composable<Screen.WorkspaceDetail> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.WorkspaceDetail>()
                        WorkspaceDetailPage(route.id)
                    }

                    composable<Screen.WorkspaceTerminal> { backStackEntry ->
                        val route = backStackEntry.toRoute<Screen.WorkspaceTerminal>()
                        WorkspaceTerminalPage(route.id)
                    }
                }
                // Layer 1: Primary App Lock Overlay
                val appUnlocked by AppLockManager.appUnlocked.collectAsStateWithLifecycle()
                val securitySettings = settings.securitySettings
                if (securitySettings.isAppLockActive() && !appUnlocked) {
                    AppLockOverlayGate(
                        securitySettings = securitySettings,
                        credential = securitySettings.effectiveAppCredential(),
                        title = "Unlock LastChat",
                        subtitle = "Enter your lock credential to continue",
                        onUnlocked = { AppLockManager.unlockApp() },
                        onRecovered = { AppLockManager.unlockApp() },
                    )
                }
                // Toast host must be last so it renders on top of all content
                AppToasterHost(state = toastState)
                }
            }
        }
    }
}

sealed interface Screen {
    @Serializable
    data class Chat(
        val id: String,
        val text: String? = null,
        val files: List<String> = emptyList(),
        val searchQuery: String? = null,
        val persistenceMode: String? = null,
        val focusLatestMessageKey: String? = null,
        val scrollToMessageId: String? = null,
        val scrollRequestId: Long = 0L,
    ) : Screen

    @Serializable
    data class ShareHandler(val text: String, val files: List<String> = emptyList()) : Screen

    @Serializable
    data object Setup : Screen


    @Serializable
    data object Assistant : Screen

    @Serializable
    data class AssistantDetail(
        val id: String,
        val startRoute: String? = null,  // Navigate directly to a sub-route (e.g., "memory")
        val initialMemoryTab: Int? = null,  // 0 = Core, 1 = Episodic
        val scrollToMemoryId: Int? = null  // Memory ID to scroll to
    ) : Screen

    @Serializable
    data class MemorySummary(val assistantId: String) : Screen

    @Serializable
    data object Menu : Screen

    @Serializable
    data object Setting : Screen

    @Serializable
    data class Backup(val tab: String = "webdav") : Screen

    @Serializable
    data object BackupWebDav : Screen

    @Serializable
    data object BackupLocal : Screen

    @Serializable
    data object ImageGen : Screen

    @Serializable
    data class Studio(val itemId: String? = null) : Screen

    @Serializable
    data class StoryStudio(val storyId: String? = null) : Screen

    @Serializable
    data object Library : Screen

    @Serializable
    data object VoiceMemos : Screen

    @Serializable
    data class WebView(val url: String = "", val content: String = "") : Screen

    @Serializable
    data object SettingDisplay : Screen

    @Serializable
    data object SettingProvider : Screen

    @Serializable
    data class SettingProviderDetail(val providerId: String) : Screen

    @Serializable
    data object SettingLocalLlm : Screen

    @Serializable
    data class SettingTTSProviderDetail(val providerId: String) : Screen

    @Serializable
    data object SettingModels : Screen

    @Serializable
    data object SettingAbout : Screen

    @Serializable
    data object SettingSecurity : Screen

    @Serializable
    data object SettingChatStorage : Screen

    @Serializable
    data object SettingSearch : Screen

    @Serializable
    data object SettingTTS : Screen

    @Serializable
    data object SettingWeb : Screen

    @Serializable
    data object SettingBrowser : Screen

    @Serializable
    data object BrowserSecrets : Screen

    @Serializable
    data object SettingMcp : Screen

    @Serializable
    data object SettingRpOptimizations : Screen

    @Serializable
    data object SettingArtifacts : Screen

    @Serializable
    data object SettingTmdb : Screen

    @Serializable
    data object SettingPromptInjections : Screen

    @Serializable
    data object SettingAdditionalContext : Screen

    @Serializable
    data class SettingAdditionalContextDetail(val id: String) : Screen

    @Serializable
    data object SettingAdditionalContextCreate : Screen

    @Serializable
    data object SettingLorebooks : Screen

    @Serializable
    data class SettingLorebookDetail(val id: String, val scrollToEntryId: String? = null) : Screen

    @Serializable
    data class SettingLorebookSettings(val id: String? = null) : Screen

    @Serializable
    data object Developer : Screen

    @Serializable
    data class SettingSkills(val scrollToSkillId: String? = null) : Screen

    @Serializable
    data object SettingInstructions : Screen

    @Serializable
    data class AssistantMedia(val assistantId: String) : Screen

    @Serializable
    data class AssistantMediaDetail(val assistantId: String, val mediaId: Long, val mediaType: String) : Screen

    @Serializable
    data class SettingSkillDetail(val id: String? = null) : Screen

    @Serializable
    data object SettingAndroidIntegration : Screen

    @Serializable
    data object SettingUICustomization : Screen

    @Serializable
    data object SettingFonts : Screen

    @Serializable
    data object Workspaces : Screen

    @Serializable
    data class WorkspaceDetail(val id: String) : Screen

    @Serializable
    data class WorkspaceTerminal(val id: String) : Screen
}
