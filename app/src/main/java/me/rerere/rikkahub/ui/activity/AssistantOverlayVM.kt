package me.rerere.rikkahub.ui.activity

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.resolveAssistantOverlayAssistant
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.AssistantOverlayConfig
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.service.ChatService
import kotlin.uuid.Uuid

/**
 * Drives the digital-assistant overlay as a REAL [ChatService] conversation — the same
 * pipeline the chat page uses — so the overlay gets full multi-turn back-and-forth, tools,
 * MCP, search, tool-approval and streaming for free.
 *
 * One fresh conversation is created per summon (per VM instance). "Open in app" simply
 * deep-links to that same [conversationId]; a ChatService reference keeps it alive across
 * the hand-off, and it's already persisted to the DB.
 *
 * STT/TTS remain owned by the Compose layer (rememberCustomSttState/…TtsState).
 */
class AssistantOverlayVM(
    private val settingsStore: SettingsStore,
    private val chatService: ChatService,
    private val phoneUseManager: me.rerere.rikkahub.phoneuse.PhoneUseManager,
) : ViewModel() {

    var overlayAssistantId: Uuid by mutableStateOf(
        settingsStore.settingsFlow.value.resolveAssistantOverlayAssistant().id)

    private val _conversationId = MutableStateFlow<Uuid?>(null)
    val conversationId: StateFlow<Uuid?> = _conversationId

    val errorFlow: SharedFlow<Throwable> get() = chatService.errorFlow

    private var initializationJob: Job? = null

    fun initialize(existingId: Uuid? = null) {
        val previousId = _conversationId.value
        if (previousId != null && (existingId == null || existingId == previousId)) return
        initializationJob?.cancel()
        initializationJob = viewModelScope.launch {
            // Reading the quick cache here chooses the app character before the saved
            // system-assistant preference has loaded. Resolve only from ready settings.
            val configured = settingsStore.settingsFlow.awaitAssistantOverlayAssistant()
            if (existingId == null) overlayAssistantId = configured.id
            val conversation = existingId?.let { chatService.ensureConversationLoaded(it) }
                ?: chatService.createConversation(overlayAssistantId)
            previousId?.let {
                phoneUseManager.unregisterAssistantConversation(it)
                chatService.removeConversationReference(it)
            }
            overlayAssistantId = conversation.assistantId
            phoneUseManager.registerAssistantConversation(conversation.id)
            chatService.addConversationReference(conversation.id)
            // While registered, ChatService applies the AssistantOverlayConfig policy
            // (model/reasoning/system prompt/memory/tools/isolation) to this conversation.
            chatService.registerOverlayConversation(conversation.id)
            _conversationId.value = conversation.id
        }
    }

    fun conversationFlow(id: Uuid): StateFlow<Conversation> = chatService.getConversationFlow(id)

    fun generationJobFlow(id: Uuid): Flow<Job?> = chatService.getGenerationJobStateFlow(id)

    fun send(parts: List<UIMessagePart>) {
        val id = _conversationId.value ?: return
        chatService.sendMessage(conversationId = id, content = parts)
    }

    fun stopGeneration() {
        val id = _conversationId.value ?: return
        chatService.stopGeneration(id)
    }

    /** Regenerate the assistant reply for [message] (re-runs that turn). */
    fun regenerate(message: UIMessage) {
        val id = _conversationId.value ?: return
        chatService.regenerateAtMessage(
            conversationId = id,
            message = message,
            regenerateAssistantMsg = true,
            suppressCompletionNotification = false,
        )
    }

    fun handleToolApproval(
        toolCallId: String,
        approved: Boolean,
        reason: String,
        answer: String?,
    ) {
        val id = _conversationId.value ?: return
        viewModelScope.launch {
            chatService.handleToolApproval(
                conversationId = id,
                toolCallId = toolCallId,
                approved = approved,
                reason = reason,
                answer = answer,
            )
        }
    }

    /** Update the overlay's assistant (model, search mode, …) in settings. */
    fun updateOverlayAssistant(transform: (Assistant) -> Assistant) {
        viewModelScope.launch {
            settingsStore.update { s ->
                s.copy(
                    assistants = s.assistants.map { a ->
                        if (a.id == overlayAssistantId) transform(a) else a
                    }
                )
            }
        }
    }

    /** Update the digital-assistant overlay configuration (model, reasoning, isolation, …). */
    fun updateOverlayConfig(transform: (AssistantOverlayConfig) -> AssistantOverlayConfig) {
        viewModelScope.launch {
            settingsStore.update { s ->
                s.copy(assistantOverlayConfig = transform(s.assistantOverlayConfig))
            }
        }
    }

    fun saveConversation(conversation: Conversation) {
        viewModelScope.launch {
            chatService.saveConversation(conversation.id, conversation)
        }
    }

    override fun onCleared() {
        super.onCleared()
        _conversationId.value?.let {
            chatService.unregisterOverlayConversation(it)
            phoneUseManager.unregisterAssistantConversation(it)
            chatService.removeConversationReference(it)
        }
    }
}
