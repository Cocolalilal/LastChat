package me.rerere.rikkahub.di

import android.content.Context
import me.rerere.rikkahub.data.ai.rag.EmbeddingService
import me.rerere.rikkahub.data.ai.DefaultSummaryLlmExecutor
import me.rerere.rikkahub.data.ai.MemorySearchService
import me.rerere.rikkahub.data.ai.MemorySummaryService
import me.rerere.rikkahub.data.ai.SummaryLlmExecutor
import me.rerere.rikkahub.data.worker.MemorySummaryScheduler
import me.rerere.rikkahub.data.repository.AppStorageRepository
import me.rerere.rikkahub.data.repository.ChatAttachmentRepository
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.data.repository.GenMediaRepository
import me.rerere.rikkahub.data.repository.MemoryRepository
import me.rerere.workspace.ProotShellRunner
import me.rerere.workspace.RootfsInstaller
import me.rerere.workspace.WorkspaceBindMount
import me.rerere.workspace.WorkspaceManager
import org.koin.dsl.module
import java.io.File

val repositoryModule = module {
    single {
        ChatAttachmentRepository(
            context = get(),
            chatAttachmentDao = get(),
            conversationAttachmentRefDao = get(),
            conversationDao = get(),
            settingsStore = get(),
            appScope = get(),
        )
    }

    single {
        AppStorageRepository(
            context = get(),
            settingsStore = get(),
            chatAttachmentRepository = get(),
            appScope = get(),
        )
    }

    single {
        ConversationRepository(get(), get(), get(), get(), get(), get())
    }

    single {
        EmbeddingService(get(), get())
    }

    single {
        MemoryRepository(get(), get(), get(), get(), get())
    }

    single {
        MemorySearchService(get(), get(), get(), get())
    }

    single {
        MemorySummaryScheduler(
            context = get(),
        )
    }

    single<SummaryLlmExecutor> {
        DefaultSummaryLlmExecutor(
            settingsStore = get(),
            providerManager = get(),
            secretKeyManager = get(),
        )
    }

    single(createdAtStart = true) {
        val memoryRepo = get<MemoryRepository>()
        val summaryService = MemorySummaryService(
            database = get(),
            memoryDAO = get(),
            memorySummaryDao = get(),
            settingsStore = get(),
            scheduler = get(),
            llmExecutor = get(),
            memoryRepository = memoryRepo,
        )
        memoryRepo.onMemoryChange = { assistantId, changeType, content ->
            summaryService.onMemoryChanged(assistantId, changeType, content)
        }
        summaryService
    }

    single {
        GenMediaRepository(
            dao = get(),
            context = get(),
            workspaceDao = get(),
        )
    }

    single {
        val context: Context = get()
        WorkspaceManager(
            baseDir = File(context.filesDir, "workspaces"),
            shellRunner = ProotShellRunner(
                nativeLibraryDir = File(context.applicationInfo.nativeLibraryDir),
                extraBindMounts = listOf(
                    WorkspaceBindMount(
                        source = File(context.filesDir, "skills").apply { mkdirs() },
                        target = "/skills",
                    ),
                    WorkspaceBindMount(
                        source = File(context.filesDir, "tool_outputs").apply { mkdirs() },
                        target = "/tool_outputs",
                    ),
                ),
            ),
        )
    }

    single {
        RootfsInstaller(get())
    }

    single {
        me.rerere.rikkahub.data.repository.WorkspaceRepository(
            dao = get(),
            settingsStore = get(),
            manager = get(),
            rootfsInstaller = get(),
        )
    }

    single {
        me.rerere.rikkahub.service.workspace.WorkspaceEnvironmentManager(
            context = get(),
            workspaceRepository = get(),
        )
    }

    single {
        me.rerere.rikkahub.data.repository.PythonPluginManager(
            context = get(),
            workspaceRepository = get(),
            workspaceDao = get(),
            environmentManager = get(),
            settingsStore = get(),
        )
    }

    single {
        me.rerere.rikkahub.data.repository.VoiceRecordingManager(
            context = get(),
        )
    }

    single {
        me.rerere.rikkahub.data.repository.VoicePlaybackManager()
    }

    single {
        me.rerere.rikkahub.data.repository.VoiceMemoRepository(
            context = get(),
            workspaceDao = get(),
        )
    }

    single {
        me.rerere.rikkahub.data.repository.StoryStudioRepository(
            context = get(),
            workspaceDao = get(),
            settingsStore = get(),
            providerManager = get(),
            secretKeyManager = get(),
            memoryRepository = get(),
        )
    }

    single {
        me.rerere.rikkahub.data.repository.StudioHubRepository(
            context = get(),
            workspaceDao = get(),
            storyStudioRepository = get(),
            voiceMemoRepository = get(),
        )
    }

    single {
        me.rerere.rikkahub.data.repository.AssistantMediaRepository(
            context = get(),
            tmdbService = get(),
        )
    }

    single {
        me.rerere.rikkahub.data.browser.BrowserSecretsStore(context = get())
    }

    single {
        me.rerere.rikkahub.data.browser.BrowserTabPool(
            context = get(),
            settingsStore = get(),
            secretsStore = get(),
        )
    }
}
