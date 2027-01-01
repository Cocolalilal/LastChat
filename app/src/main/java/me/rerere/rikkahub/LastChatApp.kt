package me.rerere.rikkahub

import android.app.Application
import android.util.Log
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.crashlytics.FirebaseCrashlytics
import me.rerere.rikkahub.data.config.AppRemoteConfig
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.common.android.appTempFolder
import me.rerere.rikkahub.di.appModule
import me.rerere.rikkahub.di.dataSourceModule
import me.rerere.rikkahub.di.repositoryModule
import me.rerere.rikkahub.di.viewModelModule
import me.rerere.rikkahub.utils.DatabaseUtil
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filter
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.syncInstalledLocalModelsToSettings
import me.rerere.rikkahub.data.datastore.collectInstalledSherpaModelsToSettings
import me.rerere.rikkahub.data.datastore.mergeSettingsEdit
import me.rerere.rikkahub.data.datastore.withRecoveredAssistantsFromConversations
import me.rerere.rikkahub.data.ai.models.ModelMetadataResolver
import me.rerere.rikkahub.data.ai.models.ModelCatalogService
import me.rerere.rikkahub.data.ai.models.mergeCatalogIntoSettings
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import me.rerere.rikkahub.service.CHAT_STORAGE_MAINTENANCE_WORK_NAME
import me.rerere.rikkahub.service.ChatStorageMaintenanceWorker
import me.rerere.rikkahub.service.MemoryConsolidationWorker
import me.rerere.rikkahub.service.SPONTANEOUS_NOTIFICATION_CHANNEL_ID
import me.rerere.rikkahub.service.SPONTANEOUS_WORK_INTERVAL_MINUTES
import me.rerere.rikkahub.service.SPONTANEOUS_WORK_NAME
import me.rerere.rikkahub.service.SpontaneousWorker
import me.rerere.rikkahub.service.WebServerService
import me.rerere.rikkahub.service.initializeLastChatWorkManager
import me.rerere.rikkahub.data.search.AndroidBingSearchClient
import java.util.concurrent.TimeUnit
import org.koin.core.context.startKoin
import me.rerere.common.platform.PlatformHttpClient
import me.rerere.common.inference.LocalInferenceManager
import me.rerere.rikkahub.di.SEARCH_PLATFORM_HTTP_CLIENT
import me.rerere.rikkahub.utils.acceptLanguageHeader
import me.rerere.search.SearchService
import org.koin.core.qualifier.named

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import me.rerere.rikkahub.ui.image.AppImageLoaderFactory
import me.rerere.rikkahub.ui.modifier.isHazeDetachedCoordinateCrash

private const val TAG = "LastChatApp"
private const val MEMORY_MAINTENANCE_WORK_NAME = "memory_consolidation_automatic"

const val CHAT_COMPLETED_NOTIFICATION_CHANNEL_ID = "chat_completed"
const val WEB_SERVER_NOTIFICATION_CHANNEL_ID = "web_server"
const val LOCAL_MODEL_DOWNLOAD_NOTIFICATION_CHANNEL_ID = "local_model_download"
const val WORKSPACE_ENVIRONMENT_NOTIFICATION_CHANNEL_ID = "workspace_environment"
const val PYTHON_SERVER_NOTIFICATION_CHANNEL_ID = "python_server"

class LastChatApp : Application(), SingletonImageLoader.Factory {
    companion object {
        lateinit var instance: LastChatApp
            private set
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return get<AppImageLoaderFactory>().create(context)
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        startKoin {
            androidLogger()
            androidContext(this@LastChatApp)
            modules(appModule, viewModelModule, dataSourceModule, repositoryModule)
        }
        registerActivityLifecycleCallbacks(me.rerere.rikkahub.phoneuse.PhoneUseVisibilityTracker(get()))
        SingletonImageLoader.setSafe(this)
        installHazeDetachedCoordinateCrashGuard()
        val searchHttpClient = get<PlatformHttpClient>(named(SEARCH_PLATFORM_HTTP_CLIENT))
        SearchService.installPlatformHttpClient(searchHttpClient)
        SearchService.installBingSearchClient(AndroidBingSearchClient(searchHttpClient))
        SearchService.installAcceptLanguageProvider { acceptLanguageHeader() }
        this.createNotificationChannel()

        // set cursor window size (4MB avoids native virtual memory exhaustion)
        DatabaseUtil.setCursorWindowSize(4 * 1024 * 1024)

        // delete temp files
        deleteTempFiles()

        // Bundled defaults also support releases without Firebase configuration.
        get<AppRemoteConfig>().initialize()

        val workManager = initializeLastChatWorkManager()
        workManager?.enqueueUniquePeriodicWork(
            SPONTANEOUS_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<SpontaneousWorker>(
                SPONTANEOUS_WORK_INTERVAL_MINUTES,
                TimeUnit.MINUTES
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
        )

        workManager?.enqueueUniquePeriodicWork(
            CHAT_STORAGE_MAINTENANCE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<ChatStorageMaintenanceWorker>(
                1,
                TimeUnit.DAYS
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
        )

        // Post-reply jobs do the normal Core + Episodic consolidation. This periodic scan is the
        // durable safety net for process death, provider failures, and restored data.
        workManager?.apply {
            cancelUniqueWork("memory_consolidation")
            cancelUniqueWork("memory_maintenance_v3")
            enqueueUniquePeriodicWork(
                MEMORY_MAINTENANCE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<MemoryConsolidationWorker>(6, TimeUnit.HOURS).build(),
            )
        }
        
        // Update app shortcuts when recently used assistants change
        val appShortcutManager = me.rerere.rikkahub.utils.AppShortcutManager(this)
        get<AppScope>().launch {
            get<SettingsStore>().settingsFlow
                .map { Triple(it.recentlyUsedAssistants, it.assistants, it.init) }
                .distinctUntilChanged()
                .collect { (recentlyUsed, assistants, isInit) ->
                    if (!isInit) {
                        withContext(Dispatchers.IO) {
                            appShortcutManager.updateAssistantShortcuts(recentlyUsed, assistants)
                        }
                    }
                }
        }

        // Restricted FGS types cannot start from BOOT_COMPLETED / WorkManager process starts.
        // Defer until the app is in the foreground (Activity), which is a permitted start path.
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                get<AppScope>().launch {
                    val settings = get<SettingsStore>().settingsFlowRaw.first()
                    if (settings.webServerEnabled) {
                        WebServerService.start(this@LastChatApp, settings.webServerPort)
                    }
                }
            }

            // App went to the background: make sure settings edits queued just before reach disk,
            // so killing the app right after a change doesn't lose it.
            override fun onStop(owner: LifecycleOwner) {
                runCatching { get<SettingsStore>().flushBlocking() }
            }
        })
        
        get<AppScope>().launch(Dispatchers.IO) {
            runCatching {
                val settingsStore = get<SettingsStore>()
                val conversationRepo = get<me.rerere.rikkahub.data.repository.ConversationRepository>()
                val settings = settingsStore.settingsFlow.first { !it.init }
                val recovered = settings.withRecoveredAssistantsFromConversations(
                    conversationRepo.getDistinctAssistantIds(),
                )
                if (recovered != settings) {
                    Log.i(TAG, "Restored ${recovered.assistants.size - settings.assistants.size} assistants from existing chats")
                    settingsStore.update { latest -> mergeSettingsEdit(settings, recovered, latest) }
                }
            }.onFailure {
                Log.w(TAG, "Conversation assistant recovery failed", it)
            }
            runCatching {
                val catalogService = get<ModelCatalogService>()
                catalogService.warmUp()
                val snapshot = catalogService.snapshotOrNull() ?: return@runCatching
                val settingsStore = get<SettingsStore>()
                val settings = settingsStore.settingsFlow.first { !it.init }
                val merged = mergeCatalogIntoSettings(
                    settings = settings,
                    snapshot = snapshot,
                    resolver = get<ModelMetadataResolver>(),
                )
                if (merged != settings) {
                    settingsStore.update { latest -> mergeSettingsEdit(settings, merged, latest) }
                }
            }.onFailure {
                Log.w(TAG, "Model catalog warm-up failed", it)
            }
            runCatching {
                syncInstalledLocalModelsToSettings(
                    installed = get<me.rerere.locallm.LocalModelStore>().current(),
                    totalRamGb = me.rerere.locallm.MemoryGuard.deviceTotalRamGb(this@LastChatApp),
                    settingsStore = get<SettingsStore>(),
                    catalogSnapshot = get<ModelCatalogService>().snapshotFlow.value,
                )
            }.onFailure {
                Log.w(TAG, "Local model metadata sync failed", it)
            }
            runCatching {
                val settings = get<SettingsStore>().settingsFlow.first { !it.init }
                val summaryScheduler = get<me.rerere.rikkahub.data.worker.MemorySummaryScheduler>()
                settings.assistants.forEach { assistant ->
                    summaryScheduler.syncCadenceSchedule(
                        assistantId = assistant.id.toString(),
                        enabled = assistant.enableMemory && assistant.enableMemorySummary,
                        cadence = assistant.memorySummaryCadence,
                    )
                }
            }.onFailure {
                Log.w(TAG, "Memory summary cadence reconciliation failed", it)
            }
        }

        // Installed on-device models -> chat-selectable models. Lives for the whole app (not a
        // settings-screen ViewModel), so an install that finishes, or a rename/config/context
        // change made just before leaving the screen, reaches the chat without reopening settings.
        get<AppScope>().launch(Dispatchers.IO) {
            val localStore = get<me.rerere.locallm.LocalModelStore>()
            val settingsStore = get<SettingsStore>()
            kotlinx.coroutines.flow.combine(
                localStore.models,
                settingsStore.settingsFlow.filter { !it.init },
            ) { installed, _ -> installed }
                .conflate()
                .collect { installed ->
                    runCatching {
                        syncInstalledLocalModelsToSettings(
                            installed = installed,
                            totalRamGb = me.rerere.locallm.MemoryGuard.deviceTotalRamGb(this@LastChatApp),
                            settingsStore = settingsStore,
                            catalogSnapshot = get<ModelCatalogService>().snapshotFlow.value,
                        )
                    }.onFailure { Log.w(TAG, "Local model live sync failed", it) }
                }
        }
        // Speech downloads also outlive their settings screen. Recompute against the latest
        // settings under the store lock, preserving concurrent LLM/provider edits and selection.
        get<AppScope>().launch(Dispatchers.IO) {
            val speechStore = get<me.rerere.asr.local.SherpaModelStore>()
            val settingsStore = get<SettingsStore>()
            try {
                speechStore.reconcileWithCatalog(get<me.rerere.asr.local.SherpaCatalog>().catalog())
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w(TAG, "Local speech model recovery failed", error)
            }
            collectInstalledSherpaModelsToSettings(speechStore.models, settingsStore) {
                Log.w(TAG, "Local speech model live sync failed", it)
            }
        }
    }

    private fun installHazeDetachedCoordinateCrashGuard() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            if (isHazeDetachedCoordinateCrash(throwable)) {
                Log.w(TAG, "Suppressed Haze LayoutCoordinate crash after detach", throwable)
                runCatching { get<FirebaseCrashlytics>().recordException(throwable) }
                return@setDefaultUncaughtExceptionHandler
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    private fun deleteTempFiles() {
        get<AppScope>().launch(Dispatchers.IO) {
            val dir = appTempFolder
            if (dir.exists()) {
                dir.deleteRecursively()
            }
        }
    }

    private fun createNotificationChannel() {
        val notificationManager = NotificationManagerCompat.from(this)
        val chatCompletedChannel = NotificationChannelCompat
            .Builder(
                CHAT_COMPLETED_NOTIFICATION_CHANNEL_ID,
                NotificationManagerCompat.IMPORTANCE_HIGH
            )
            .setName(getString(R.string.notification_channel_chat_completed))
            .setVibrationEnabled(true)
            .build()
        val webServerChannel = NotificationChannelCompat
            .Builder(
                WEB_SERVER_NOTIFICATION_CHANNEL_ID,
                NotificationManagerCompat.IMPORTANCE_LOW
            )
            .setName(getString(R.string.notification_channel_web_server))
            .setVibrationEnabled(false)
            .build()
        val spontaneousChannel = NotificationChannelCompat
            .Builder(
                SPONTANEOUS_NOTIFICATION_CHANNEL_ID,
                NotificationManagerCompat.IMPORTANCE_DEFAULT
            )
            .setName(getString(R.string.notification_channel_spontaneous))
            .setVibrationEnabled(true)
            .build()
        val localModelDownloadChannel = NotificationChannelCompat
            .Builder(
                LOCAL_MODEL_DOWNLOAD_NOTIFICATION_CHANNEL_ID,
                NotificationManagerCompat.IMPORTANCE_LOW
            )
            .setName(getString(R.string.notification_channel_local_model_downloads))
            .setVibrationEnabled(false)
            .build()
        val workspaceEnvironmentChannel = NotificationChannelCompat
            .Builder(
                WORKSPACE_ENVIRONMENT_NOTIFICATION_CHANNEL_ID,
                NotificationManagerCompat.IMPORTANCE_LOW
            )
            .setName(getString(R.string.notification_channel_workspace_environment))
            .setVibrationEnabled(false)
            .build()
        val pythonServerChannel = NotificationChannelCompat
            .Builder(
                PYTHON_SERVER_NOTIFICATION_CHANNEL_ID,
                NotificationManagerCompat.IMPORTANCE_LOW
            )
            .setName("Python Background Servers")
            .setVibrationEnabled(false)
            .build()
        notificationManager.createNotificationChannel(chatCompletedChannel)
        notificationManager.createNotificationChannel(webServerChannel)
        notificationManager.createNotificationChannel(spontaneousChannel)
        notificationManager.createNotificationChannel(localModelDownloadChannel)
        notificationManager.createNotificationChannel(workspaceEnvironmentChannel)
        notificationManager.createNotificationChannel(pythonServerChannel)
    }

    override fun onTerminate() {
        super.onTerminate()
        get<AppScope>().cancel()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        ) {
            runCatching { get<LocalInferenceManager>().requestEviction() }
            runCatching { coil3.SingletonImageLoader.get(this).memoryCache?.clear() }
            runCatching { get<me.rerere.rikkahub.service.ChatService>().checkAllConversationsReferences() }
            runCatching { me.rerere.rikkahub.data.model.clearCompiledRegexCache() }
            runCatching { me.rerere.rikkahub.service.assist.AssistScreenHolder.clear() }
        }
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) {
            runCatching { get<me.rerere.rikkahub.data.ai.AILoggingManager>().clearLogs() }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        runCatching { get<LocalInferenceManager>().requestEviction() }
        runCatching { coil3.SingletonImageLoader.get(this).memoryCache?.clear() }
        runCatching { get<me.rerere.rikkahub.service.ChatService>().checkAllConversationsReferences() }
        runCatching { me.rerere.rikkahub.data.model.clearCompiledRegexCache() }
        runCatching { get<me.rerere.rikkahub.data.ai.AILoggingManager>().clearLogs() }
        runCatching { me.rerere.rikkahub.service.assist.AssistScreenHolder.clear() }
    }
}

class AppScope : CoroutineScope by CoroutineScope(
    SupervisorJob()
        + Dispatchers.Default
        + CoroutineName("AppScope")
        + CoroutineExceptionHandler { _, e ->
            Log.e(TAG, "AppScope exception", e)
        }
)
