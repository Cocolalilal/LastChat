package me.rerere.rikkahub.di

import me.rerere.rikkahub.ui.activity.TextSelectionVM
import me.rerere.rikkahub.ui.pages.assistant.AssistantVM
import me.rerere.rikkahub.ui.pages.assistant.detail.AssistantDetailVM
import me.rerere.rikkahub.ui.pages.backup.BackupVM
import me.rerere.rikkahub.ui.pages.chat.ChatVM
import me.rerere.rikkahub.ui.pages.developer.DeveloperVM
import me.rerere.rikkahub.ui.pages.imggen.ImgGenVM
import me.rerere.rikkahub.ui.pages.setting.SettingVM
import me.rerere.rikkahub.data.ai.MemorySummaryService

import me.rerere.rikkahub.ui.pages.share.handler.ShareHandlerVM
import me.rerere.rikkahub.ui.pages.menu.MenuVM
import me.rerere.rikkahub.ui.pages.onboarding.OnboardingVM
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val viewModelModule = module {
    viewModel<ChatVM> { params ->
        ChatVM(
            id = params[0],
            context = get(),
            settingsStore = get(),
            conversationRepo = get(),
            chatAttachmentRepository = get(),
            memoryRepository = get(),
            chatService = get(),
            updateChecker = get(),
            appScope = get(),
            appStorageRepository = get(),
            modelMetadataResolver = get(),
            workspaceRepository = get(),
            pythonPluginManager = get(),
            studioHubRepository = getOrNull(),
        )
    }
    viewModel<SettingVM> {
        SettingVM(
            settingsStore = get(),
            appScope = get(),
            mcpManager = get(),
            context = get(),
            platformHttpClient = get(),
            appStorageRepository = get(),
            modelCatalogService = get(),
            modelMetadataResolver = get(),
            memoryRepository = get(),
            localModelStore = get(),
            localModelInstall = get(),
            liteRtRuntime = get(),
            liteRtEmbedder = get(),
            sherpaModelStore = get(),
            sherpaModelInstall = get(),
            sherpaSttRuntime = get(),
        )
    }

    viewModel { me.rerere.rikkahub.ui.pages.setting.SubscriptionAccountVM(get(), get()) }
    viewModelOf(::AssistantVM)
    viewModel<AssistantDetailVM> {
        AssistantDetailVM(
            id = it[0],
            settingsStore = get(),
            appScope = get(),
            memoryRepository = get(),
            conversationRepository = get(),
            chatEpisodeDAO = get(),
            providerManager = get(),
            appStorageRepository = get(),
            embeddingService = get(),
            memorySummaryService = get<MemorySummaryService>(),
            memorySummaryScheduler = get(),
            memoryDAO = get(),
        )
    }
    viewModel<ShareHandlerVM> {
        ShareHandlerVM(
            text = it[0],
            settingsStore = get(),
        )
    }
    viewModelOf(::BackupVM)
    viewModelOf(::ImgGenVM)
    viewModelOf(::DeveloperVM)
    viewModelOf(::MenuVM)
    viewModel<OnboardingVM> {
        OnboardingVM(
            settingsStore = get(),
            providerManager = get(),
            modelCatalogService = get(),
            modelMetadataResolver = get(),
        )
    }
    viewModel<TextSelectionVM> {
        TextSelectionVM(
            settingsStore = get(),
            generationHandler = get(),
            memoryRepository = get(),
            templateTransformer = get(),
            chatService = get(),
            studioHubRepository = getOrNull(),
        )
    }
    viewModel<me.rerere.rikkahub.ui.activity.AssistantOverlayVM> {
        me.rerere.rikkahub.ui.activity.AssistantOverlayVM(
            phoneUseManager = get(),
            settingsStore = get(),
            chatService = get(),
        )
    }
    viewModel {
        me.rerere.rikkahub.ui.pages.setting.locallm.SettingLocalLlmViewModel(
            context = get(),
            store = get(),
            catalog = get(),
            downloadManager = get(),
            runtime = get(),
            install = get(),
            embedder = get(),
            inferenceManager = get(),
            settingsStore = get(),
            appScope = get(),
            modelCatalogService = get(),
            secretKeyManager = get(),
        )
    }
    viewModel {
        me.rerere.rikkahub.ui.pages.setting.localstt.SettingLocalSttViewModel(
            store = get(),
            catalog = get(),
            downloadManager = get(),
            install = get(),
            runtime = get(),
            settingsStore = get(),
            appScope = get(),
        )
    }
    viewModel { me.rerere.rikkahub.ui.pages.extensions.workspace.WorkspaceVM(get()) }
    viewModel<me.rerere.rikkahub.ui.pages.extensions.workspace.WorkspaceDetailVM> { params ->
        me.rerere.rikkahub.ui.pages.extensions.workspace.WorkspaceDetailVM(
            id = params[0],
            repository = get(),
            environmentManager = get(),
        )
    }
}

