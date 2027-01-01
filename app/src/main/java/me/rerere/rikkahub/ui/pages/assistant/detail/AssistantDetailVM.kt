package me.rerere.rikkahub.ui.pages.assistant.detail

import android.util.Log
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.CancellationException
import me.rerere.rikkahub.data.ai.rag.EmbeddingAvailability
import me.rerere.rikkahub.data.ai.rag.EmbeddingService
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.data.datastore.withLorebookAssignment
import me.rerere.rikkahub.data.db.dao.ChatEpisodeDAO
import me.rerere.rikkahub.data.db.dao.MemoryDAO
import me.rerere.rikkahub.data.db.entity.ChatEpisodeEntity
import me.rerere.rikkahub.data.db.entity.MemoryEntity
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.ai.ui.currentVersionMessagesIncludingDeleted
import me.rerere.rikkahub.data.model.AssistantMemory
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.data.model.Tag
import me.rerere.rikkahub.data.repository.AppStorageRepository
import me.rerere.rikkahub.data.repository.MemoryRepository
import me.rerere.rikkahub.data.repository.ProvenanceAuditResult
import me.rerere.rikkahub.data.repository.ProvenanceBackfillApplyResult
import me.rerere.rikkahub.data.repository.ProvenanceBackfillPlan
import me.rerere.rikkahub.data.repository.ProvenanceCounts
import me.rerere.rikkahub.data.ai.MemorySummaryService
import me.rerere.rikkahub.data.db.entity.MemorySummaryEntity
import me.rerere.rikkahub.data.memory.MemoryChangeType
import me.rerere.rikkahub.data.memory.MemorySummaryCadence
import me.rerere.rikkahub.data.memory.MemorySummaryData
import me.rerere.rikkahub.data.worker.MemorySummaryScheduler
import kotlin.uuid.Uuid

private const val TAG = "AssistantDetailVM"

data class MemoryRetrievalDebugState(
    val query: String = "",
    val hasRun: Boolean = false,
    val isRunning: Boolean = false,
    val results: List<Pair<AssistantMemory, Float>> = emptyList(),
    val configuredThreshold: Float = 0f,
    val totalMemories: Int = 0,
    val currentEmbeddings: Int = 0,
    val includesCore: Boolean = true,
    val includesEpisodes: Boolean = true,
    val error: String? = null,
)

@Immutable
data class MemorySummaryAgentState(
    val isWorking: Boolean = false,
    val stage: String = "",
    val reasoning: String = "",
    val liveDelta: String = "",
    val answer: String? = null,
    val error: String? = null,
)

@Immutable
data class MemorySummaryUiState(
    val summaryData: MemorySummaryData = MemorySummaryData(),
    val validMemoryIds: Set<Int> = emptySet(),
    val revision: Long = 0L,
    val lastSyncedAt: Long = 0L,
    val lastManualEditAt: Long = 0L,
    val tokenCount: Int = 0,
    val isGenerating: Boolean = false,
    val statusMessage: String? = null,
    val error: String? = null,
    val agentState: MemorySummaryAgentState = MemorySummaryAgentState(),
    val inspectedMemoryId: Int? = null,
    val inspectedMemory: MemoryEntity? = null,
    val isLoadingReceipt: Boolean = false,
    val inspectedSourceConvId: String? = null,
    val inspectedSourceMsgId: String? = null,
    val inspectedProvenanceStatus: String? = null,
)

@Immutable
data class ProvenanceBackfillUiState(
    val isPreviewRunning: Boolean = false,
    val isApplying: Boolean = false,
    val isClearing: Boolean = false,
    val preview: ProvenanceBackfillPlan? = null,
    val applyResult: ProvenanceBackfillApplyResult? = null,
    val clearedCount: Int? = null,
    val error: String? = null,
) {
    val isBusy: Boolean
        get() = isPreviewRunning || isApplying || isClearing

    val canApply: Boolean
        get() = !isBusy && preview != null && preview.matchedCount > 0 && applyResult == null
}

@Immutable
data class ProvenanceAuditUiState(
    val isLoading: Boolean = false,
    val result: ProvenanceAuditResult? = null,
    val error: String? = null,
)

class AssistantDetailVM(
    private val id: String,
    private val settingsStore: SettingsStore,
    private val appScope: me.rerere.rikkahub.AppScope,
    private val memoryRepository: MemoryRepository,
    private val conversationRepository: me.rerere.rikkahub.data.repository.ConversationRepository,
    private val chatEpisodeDAO: ChatEpisodeDAO,
    private val providerManager: me.rerere.ai.provider.ProviderManager,
    private val appStorageRepository: AppStorageRepository,
    private val embeddingService: EmbeddingService,
    private val memorySummaryService: MemorySummaryService,
    private val memorySummaryScheduler: MemorySummaryScheduler,
    private val memoryDAO: MemoryDAO? = null,
) : ViewModel() {
    private val assistantId = runCatching { Uuid.parse(id) }
        .onFailure { Log.w(TAG, "Invalid assistant id route parameter: $id", it) }
        .getOrElse { me.rerere.rikkahub.data.datastore.DEFAULT_ASSISTANT_ID }

    val settings: StateFlow<Settings> =
        settingsStore.settingsFlow

    val mcpServerConfigs = settingsStore
        .settingsFlow.map { settings ->
            settings.mcpServers
        }.stateIn(
            scope = viewModelScope, started = SharingStarted.Lazily, initialValue = emptyList()
        )

    val memorySummary: StateFlow<MemorySummaryEntity?> =
        memoryRepository.getMemorySummaryFlow(assistantId.toString())
            .stateIn(viewModelScope, SharingStarted.Lazily, null)

    private val _isSummaryGenerating = MutableStateFlow(false)
    val isSummaryGenerating: StateFlow<Boolean> = _isSummaryGenerating.asStateFlow()

    private val _summaryError = MutableStateFlow<String?>(null)
    val summaryError: StateFlow<String?> = _summaryError.asStateFlow()

    private val _agentState = MutableStateFlow(MemorySummaryAgentState())
    val agentState: StateFlow<MemorySummaryAgentState> = _agentState.asStateFlow()

    fun clearAgentState() {
        _agentState.value = MemorySummaryAgentState()
    }

    fun regenerateMemorySummary() {
        viewModelScope.launch {
            _isSummaryGenerating.value = true
            _summaryError.value = null
            _agentState.value = MemorySummaryAgentState(
                isWorking = true,
                stage = "Analyzing memories and preparing synthesis...",
            )
            memorySummaryService.fullRegenerate(
                assistantId = assistantId.toString(),
                onProgress = { stage, reasoning, delta ->
                    _agentState.value = MemorySummaryAgentState(
                        isWorking = true,
                        stage = stage,
                        reasoning = reasoning,
                        liveDelta = delta,
                    )
                }
            ).onSuccess {
                _agentState.value = MemorySummaryAgentState(
                    isWorking = false,
                    stage = "Summary synthesized successfully",
                )
            }.onFailure { e ->
                val errorMsg = e.message ?: "Failed to generate summary"
                _summaryError.value = errorMsg
                _agentState.value = MemorySummaryAgentState(
                    isWorking = false,
                    error = errorMsg,
                )
            }
            _isSummaryGenerating.value = false
        }
    }

    fun askOrUpdateMemorySummary(instruction: String) {
        if (instruction.isBlank()) return
        viewModelScope.launch {
            _isSummaryGenerating.value = true
            _summaryError.value = null
            _agentState.value = MemorySummaryAgentState(
                isWorking = true,
                stage = "Processing instruction...",
            )
            memorySummaryService.askOrUpdate(
                assistantId = assistantId.toString(),
                userInstruction = instruction,
                onProgress = { stage, reasoning, delta ->
                    _agentState.value = MemorySummaryAgentState(
                        isWorking = true,
                        stage = stage,
                        reasoning = reasoning,
                        liveDelta = delta,
                    )
                }
            ).onSuccess { (reply, wasUpdated) ->
                _agentState.value = MemorySummaryAgentState(
                    isWorking = false,
                    stage = if (wasUpdated) "Summary updated" else "Response ready",
                    answer = reply,
                )
            }.onFailure { e ->
                val errorMsg = e.message ?: "Failed to update summary"
                _summaryError.value = errorMsg
                _agentState.value = MemorySummaryAgentState(
                    isWorking = false,
                    error = errorMsg,
                )
            }
            _isSummaryGenerating.value = false
        }
    }

    private data class ReceiptProvenanceState(
        val convId: String? = null,
        val msgId: String? = null,
        val status: String? = null,
    )

    private val _inspectedMemoryId = MutableStateFlow<Int?>(null)
    private val _inspectedMemory = MutableStateFlow<MemoryEntity?>(null)
    private val _isLoadingReceipt = MutableStateFlow(false)
    private val _inspectedProvenance = MutableStateFlow(ReceiptProvenanceState())

    val summaryUiState: StateFlow<MemorySummaryUiState> = combine(
        memoryRepository.getMemorySummaryFlow(assistantId.toString()),
        memoryDAO?.getMemoryIdsFlow(assistantId.toString()) ?: flowOf(emptyList<Int>()),
        _isSummaryGenerating,
        _summaryError,
        _agentState,
        _inspectedMemoryId,
        _inspectedMemory,
        _isLoadingReceipt,
        _inspectedProvenance,
    ) { args: Array<Any?> ->
        val summaryEntity = args[0] as? MemorySummaryEntity
        @Suppress("UNCHECKED_CAST")
        val memoryIds = args[1] as? List<Int> ?: emptyList()
        val isGenerating = args[2] as Boolean
        val summaryError = args[3] as? String
        val curAgentState = args[4] as? MemorySummaryAgentState ?: MemorySummaryAgentState()
        val inspectedId = args[5] as? Int
        val inspectedRow = args[6] as? MemoryEntity
        val loadingReceipt = args[7] as Boolean
        val provenance = args[8] as? ReceiptProvenanceState ?: ReceiptProvenanceState()

        val parsedData = summaryEntity?.let { memorySummaryService.decodeSummaryEntity(it) } ?: MemorySummaryData()
        MemorySummaryUiState(
            summaryData = parsedData,
            validMemoryIds = memoryIds.toSet(),
            revision = summaryEntity?.revision ?: 0L,
            lastSyncedAt = summaryEntity?.lastSyncedAt ?: 0L,
            lastManualEditAt = summaryEntity?.lastManualEditAt ?: 0L,
            tokenCount = summaryEntity?.tokenCount ?: 0,
            isGenerating = isGenerating,
            statusMessage = summaryError,
            error = summaryError ?: curAgentState.error,
            agentState = curAgentState,
            inspectedMemoryId = inspectedId,
            inspectedMemory = inspectedRow,
            isLoadingReceipt = loadingReceipt,
            inspectedSourceConvId = provenance.convId,
            inspectedSourceMsgId = provenance.msgId,
            inspectedProvenanceStatus = provenance.status,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Lazily,
        initialValue = MemorySummaryUiState(),
    )

    fun saveManualSummaryEdit(
        assistantId: String,
        editedTitle: String,
        editedSubtitle: String,
        editedSectionsMarkdown: String,
    ) {
        viewModelScope.launch {
            try {
                memorySummaryService.saveManualEdit(
                    assistantId = assistantId,
                    editedMarkdown = editedSectionsMarkdown,
                    editedTitle = editedTitle,
                    editedSubtitle = editedSubtitle,
                )
                emitSnackbar("Summary saved.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitSnackbar("Failed to save summary: ${e.message ?: "unknown error"}")
            }
        }
    }

    fun inspectMemoryReceipt(assistantId: String, memoryId: Int) {
        _inspectedMemoryId.value = memoryId
        _inspectedMemory.value = null
        _inspectedProvenance.value = ReceiptProvenanceState()
        _isLoadingReceipt.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val row = memoryDAO?.getMemoriesByIds(assistantId, listOf(memoryId))?.firstOrNull()
            val provenanceState = if (row == null) {
                ReceiptProvenanceState(status = "no source recorded")
            } else {
                val rawConvId = row.conversationId?.takeIf { it.isNotBlank() }
                val rawMsgId = row.messageId?.takeIf { it.isNotBlank() }
                if (rawConvId == null || rawMsgId == null) {
                    ReceiptProvenanceState(status = "no source recorded")
                } else {
                    val convUuid = runCatching { Uuid.parse(rawConvId) }.getOrNull()
                    val conv = convUuid?.let { conversationRepository.getConversationById(it) }
                    when {
                        conv == null || conv.assistantId.toString() != assistantId ->
                            ReceiptProvenanceState(convId = rawConvId, msgId = rawMsgId, status = "source unresolved")
                        conv.deletedAt != null ->
                            ReceiptProvenanceState(convId = rawConvId, msgId = rawMsgId, status = "source deleted")
                        else -> {
                            val matchedMsg = conv.messageNodes
                                .currentVersionMessagesIncludingDeleted()
                                .firstOrNull { it.id.toString() == rawMsgId }
                            when {
                                matchedMsg == null ->
                                    ReceiptProvenanceState(convId = rawConvId, msgId = rawMsgId, status = "source unresolved")
                                matchedMsg.deleted ->
                                    ReceiptProvenanceState(convId = rawConvId, msgId = rawMsgId, status = "source deleted")
                                else ->
                                    ReceiptProvenanceState(convId = rawConvId, msgId = rawMsgId, status = null)
                            }
                        }
                    }
                }
            }
            if (_inspectedMemoryId.value == memoryId) {
                _inspectedMemory.value = row
                _inspectedProvenance.value = provenanceState
                _isLoadingReceipt.value = false
            }
        }
    }

    fun dismissReceiptSheet() {
        _inspectedMemoryId.value = null
        _inspectedMemory.value = null
        _inspectedProvenance.value = ReceiptProvenanceState()
        _isLoadingReceipt.value = false
    }

    val provenanceCounts: StateFlow<ProvenanceCounts> =
        memoryRepository.getProvenanceCountsFlow(assistantId.toString())
            .stateIn(viewModelScope, SharingStarted.Lazily, ProvenanceCounts())

    private val _provenanceBackfillState = MutableStateFlow(ProvenanceBackfillUiState())
    val provenanceBackfillState: StateFlow<ProvenanceBackfillUiState> = _provenanceBackfillState.asStateFlow()

    private val _provenanceAuditState = MutableStateFlow(ProvenanceAuditUiState())
    val provenanceAuditState: StateFlow<ProvenanceAuditUiState> = _provenanceAuditState.asStateFlow()

    fun loadProvenanceAudit() {
        if (_provenanceAuditState.value.isLoading) return
        _provenanceAuditState.value = ProvenanceAuditUiState(isLoading = true)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = memoryRepository.auditStoredProvenance(assistantId.toString())
                _provenanceAuditState.value = ProvenanceAuditUiState(
                    isLoading = false,
                    result = result,
                    error = null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _provenanceAuditState.value = ProvenanceAuditUiState(
                    isLoading = false,
                    result = null,
                    error = e.message ?: "Failed to audit stored provenance",
                )
            }
        }
    }

    fun previewProvenanceBackfill() {
        val current = _provenanceBackfillState.value
        if (current.isBusy) return
        _provenanceBackfillState.value = current.copy(
            isPreviewRunning = true,
            applyResult = null,
            clearedCount = null,
            error = null,
        )
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val plan = memoryRepository.previewProvenanceBackfill(assistantId.toString())
                _provenanceBackfillState.value = ProvenanceBackfillUiState(
                    isPreviewRunning = false,
                    isApplying = false,
                    isClearing = false,
                    preview = plan,
                    applyResult = null,
                    clearedCount = null,
                    error = null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _provenanceBackfillState.value = _provenanceBackfillState.value.copy(
                    isPreviewRunning = false,
                    error = e.message ?: "Failed to preview provenance backfill",
                )
            }
        }
    }

    fun applyProvenanceBackfill() {
        val current = _provenanceBackfillState.value
        val plan = current.preview ?: return
        if (!current.canApply) return
        _provenanceBackfillState.value = current.copy(
            isApplying = true,
            error = null,
        )
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = memoryRepository.applyProvenanceBackfill(assistantId.toString(), plan)
                _provenanceBackfillState.value = _provenanceBackfillState.value.copy(
                    isApplying = false,
                    applyResult = result,
                    clearedCount = null,
                    error = null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _provenanceBackfillState.value = _provenanceBackfillState.value.copy(
                    isApplying = false,
                    error = e.message ?: "Failed to apply provenance backfill",
                )
            }
        }
    }

    fun clearProvenanceBackfill() {
        val current = _provenanceBackfillState.value
        if (current.isBusy) return
        _provenanceBackfillState.value = current.copy(
            isClearing = true,
            error = null,
        )
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val cleared = memoryRepository.clearProvenanceOfAssistant(assistantId.toString())
                _provenanceAuditState.value = ProvenanceAuditUiState()
                _provenanceBackfillState.value = ProvenanceBackfillUiState(
                    isClearing = false,
                    preview = null,
                    applyResult = null,
                    clearedCount = cleared,
                    error = null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _provenanceBackfillState.value = _provenanceBackfillState.value.copy(
                    isClearing = false,
                    error = e.message ?: "Failed to clear provenance backfill",
                )
            }
        }
    }

    fun updateRawMemoryFromReceipt(assistantId: String, memoryId: Int, newContent: String) {
        viewModelScope.launch(Dispatchers.IO) {
            memoryDAO?.updateContentById(assistantId, memoryId, newContent)
            memorySummaryService.onMemoryChanged(assistantId, MemoryChangeType.UPDATED, newContent)
            val updated = memoryDAO?.getMemoriesByIds(assistantId, listOf(memoryId))?.firstOrNull()
            if (_inspectedMemoryId.value == memoryId) {
                _inspectedMemory.value = updated
            }
            emitSnackbar("Memory #$memoryId updated.")
        }
    }

    fun deleteRawMemoryFromReceipt(assistantId: String, memoryId: Int, pruneCitation: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            memoryDAO?.deleteById(assistantId, memoryId)
            if (pruneCitation) {
                memorySummaryService.removeStaleCitation(assistantId, memoryId)
            } else {
                memorySummaryService.onMemoryChanged(assistantId, MemoryChangeType.DELETED, "Deleted #$memoryId")
            }
            emitSnackbar("Memory #$memoryId deleted.")
        }
    }

    fun removeStaleCitation(assistantId: String, memoryId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            memorySummaryService.removeStaleCitation(assistantId, memoryId)
            emitSnackbar("Removed stale reference #$memoryId.")
        }
    }

    private fun emitSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    fun switchToAssistant(id: String) {
        val uuid = runCatching { Uuid.parse(id) }.getOrNull() ?: return
        viewModelScope.launch {
            settingsStore.updateAssistant(uuid)
        }
    }

    val assistant: StateFlow<Assistant> = settingsStore
        .settingsFlow
        .map { settings ->
            settings.assistants.find { it.id == assistantId } ?: settings.getCurrentAssistant()
        }.stateIn(
            scope = viewModelScope, started = SharingStarted.Lazily, initialValue = settings.value.assistants.firstOrNull { it.id == assistantId } ?: settings.value.getCurrentAssistant()
        )

    private val _memorySearchQuery = MutableStateFlow("")
    val memorySearchQuery = _memorySearchQuery.asStateFlow()

    fun updateMemorySearchQuery(query: String) {
        _memorySearchQuery.value = query
    }

    val memories = combine(
        memoryRepository.getMemoriesOfAssistantFlow(assistantId.toString()),
        chatEpisodeDAO.getEpisodesOfAssistantFlow(assistantId.toString()),
        _memorySearchQuery
    ) { coreMemories, episodes, query ->
        val core = coreMemories
        val episodic = episodes.map { 
            AssistantMemory(
                id = -it.id, // Negative ID to distinguish from core memories
                content = it.content, 
                type = 1, // EPISODIC
                hasEmbedding = !it.embedding.isNullOrBlank() || it.embeddingBlob != null,
                embeddingModelId = it.embeddingModelId,
                timestamp = it.startTime,
                significance = it.significance
            ) 
        }
        val allMemories = core + episodic
        if (query.isBlank()) {
            allMemories
        } else {
            allMemories.filter { it.content.contains(query, ignoreCase = true) }
        }
    }.stateIn(
        scope = viewModelScope, started = SharingStarted.Lazily, initialValue = emptyList()
    )

    // Current embedding model ID for this assistant (for detecting model mismatch)
    val currentEmbeddingModelId: StateFlow<String> = combine(
        assistant,
        settings
    ) { assistant, settings ->
        (assistant.embeddingModelId ?: settings.embeddingModelId).toString()
    }.stateIn(
        scope = viewModelScope, started = SharingStarted.Lazily, initialValue = ""
    )

    val embeddingStatus: StateFlow<String?> = combine(assistant, settings) { currentAssistant, _ ->
        when (val availability = embeddingService.getAvailability(currentAssistant.id.toString())) {
            is EmbeddingAvailability.Available -> null
            is EmbeddingAvailability.Unavailable -> availability.reason
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    val episodes = chatEpisodeDAO.getEpisodesOfAssistantFlow(assistantId.toString())
        .stateIn(
            scope = viewModelScope, started = SharingStarted.Lazily, initialValue = emptyList()
        )

    val episodeStats = combine(episodes, memories) { episodeList, memoryList ->
        val totalEpisodes = episodeList.size
        val avgSig = if (totalEpisodes > 0) {
            episodeList.sumOf { it.significance }.toDouble() / totalEpisodes
        } else {
            0.0
        }
        val coreCount = memoryList.count { it.type == 0 } // 0 is CORE
        EpisodeStats(totalEpisodes, avgSig, coreCount)
    }.stateIn(viewModelScope, SharingStarted.Lazily, EpisodeStats(0, 0.0, 0))

    val providers = settingsStore
        .settingsFlow
        .map { settings ->
            settings.providers
        }.stateIn(
            scope = viewModelScope, started = SharingStarted.Lazily, initialValue = emptyList()
        )

    val tags = settingsStore
        .settingsFlow
        .map { settings ->
            settings.assistantTags
        }.stateIn(
            scope = viewModelScope, started = SharingStarted.Lazily, initialValue = emptyList()
        )

    fun setSkillAccess(skillId: Uuid, enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.update { latest ->
                latest.copy(skills = latest.skills.map { skill ->
                    if (skill.id != skillId) skill else if (skill.availableForAllAssistants) {
                        skill.copy(availableExcludedAssistantIds = if (enabled) {
                            skill.availableExcludedAssistantIds - assistantId
                        } else skill.availableExcludedAssistantIds + assistantId)
                    } else {
                        skill.copy(availableAssistantIds = if (enabled) {
                            skill.availableAssistantIds + assistantId
                        } else skill.availableAssistantIds - assistantId)
                    }
                })
            }
        }
    }

    fun setAdditionalContextAccess(contextId: Uuid, enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.update { latest ->
                latest.copy(additionalContexts = latest.additionalContexts.map { snippet ->
                    if (snippet.id != contextId) snippet else if (snippet.allAssistants) {
                        snippet.copy(excludedAssistantIds = if (enabled) {
                            snippet.excludedAssistantIds - assistantId
                        } else snippet.excludedAssistantIds + assistantId)
                    } else {
                        snippet.copy(assistantIds = if (enabled) {
                            snippet.assistantIds + assistantId
                        } else snippet.assistantIds - assistantId)
                    }
                })
            }
        }
    }

    fun updateTags(tagIds: List<Uuid>, tags: List<Tag>) {
        viewModelScope.launch {
            // First, update the global tags list
            val currentSettings = settingsStore.settingsFlow.value
            settingsStore.update { currentSettings -> currentSettings.copy(
                    assistantTags = tags
                ) }
            
            // Then, update this assistant's tags
            val updatedAssistant = assistant.value.copy(tags = tagIds.toList())
            val latestSettings = settingsStore.settingsFlow.value
            settingsStore.update { latestSettings -> latestSettings.copy(
                    assistants = latestSettings.assistants.map {
                        if (it.id == updatedAssistant.id) updatedAssistant else it
                    }
                ) }
            
            Log.d(TAG, "updateTags: ${tagIds.joinToString(",")}")
            
            // Now cleanup unused tags using the fresh state
            cleanupUnusedTagsInternal()
        }
    }

    private suspend fun cleanupUnusedTagsInternal() {
        // Use fresh settings after all updates
        val settings = settingsStore.settingsFlow.value
        val validTagIds = settings.assistantTags.map { it.id }.toSet()

        // 清理 assistant 中的无效 tag id
        val cleanedAssistants = settings.assistants.map { assistant ->
            val validTags = assistant.tags.filter { tagId ->
                validTagIds.contains(tagId)
            }
            if (validTags.size != assistant.tags.size) {
                assistant.copy(tags = validTags)
            } else {
                assistant
            }
        }

        // 获取清理后的 assistant 中使用的 tag id
        val usedTagIds = cleanedAssistants.flatMap { it.tags }.toSet()

        // 清理未使用的 tags
        val cleanedTags = settings.assistantTags.filter { tag ->
            usedTagIds.contains(tag.id)
        }

        // 检查是否需要更新
        val needUpdateAssistants = cleanedAssistants != settings.assistants
        val needUpdateTags = cleanedTags.size != settings.assistantTags.size

        if (needUpdateAssistants || needUpdateTags) {
            settingsStore.update { settings -> settings.copy(
                    assistants = cleanedAssistants,
                    assistantTags = cleanedTags
                ) }
            Log.d(TAG, "cleanupUnusedTags: removed ${settings.assistantTags.size - cleanedTags.size} unused tags")
        }
    }

    fun cleanupUnusedTags() {
        viewModelScope.launch {
            cleanupUnusedTagsInternal()
        }
    }

    fun update(assistant: Assistant) {
        val base = this.assistant.value.takeIf { it.id == assistant.id }
            ?: settingsStore.settingsFlow.value.assistants.firstOrNull { it.id == assistant.id }
            ?: return
        // Queue each edit as a delta. Dropping an older whole snapshot could lose an edit to
        // another field/list, while saving it later could restore the old ordering.
        val write = settingsStore.enqueueUpdate { current -> current.copy(
            assistants = current.assistants.map {
                if (it.id == assistant.id) me.rerere.rikkahub.data.datastore.mergeAssistantEdit(base, assistant, it) else it
            },
        ) }
        appScope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) {
            val (before, after) = runCatching { write.await() }.getOrNull() ?: return@launch
            val old = before.assistants.firstOrNull { it.id == assistant.id } ?: return@launch
            val saved = after.assistants.firstOrNull { it.id == assistant.id } ?: return@launch
            checkAvatarDelete(old = old, new = saved)
            checkBackgroundDelete(old = old, new = saved)
            appStorageRepository.deleteFilesIfUnreferenced(old.collectRemovedMediaRefs(new = saved))
            if (
                old.enableMemory != saved.enableMemory ||
                old.enableMemorySummary != saved.enableMemorySummary ||
                old.memorySummaryCadence != saved.memorySummaryCadence
            ) {
                memorySummaryScheduler.syncCadenceSchedule(
                    assistantId = saved.id.toString(),
                    enabled = saved.enableMemory && saved.enableMemorySummary,
                    cadence = saved.memorySummaryCadence,
                )
            }
        }
    }

    fun updateSummaryCadence(cadence: MemorySummaryCadence) {
        val current = assistant.value
        if (current.memorySummaryCadence != cadence) {
            update(current.copy(memorySummaryCadence = cadence))
        }
    }

    fun updateSummaryThinkingBudget(thinkingBudget: Int?) {
        val current = assistant.value
        if (current.memorySummaryThinkingBudget != thinkingBudget) {
            update(current.copy(memorySummaryThinkingBudget = thinkingBudget))
        }
    }

    /** Apply a per-character lorebook exception against the current default, without stale snapshots. */
    fun setLorebookAssignment(lorebookId: Uuid, enabled: Boolean) {
        settingsStore.enqueueUpdate { it.withLorebookAssignment(lorebookId, assistantId, enabled) }
    }

    fun addMemory(memory: AssistantMemory) {
        viewModelScope.launch {
            memoryRepository.addMemory(
                assistantId = assistantId.toString(),
                content = memory.content
            )
        }
    }

    fun updateMemory(memory: AssistantMemory) {
        viewModelScope.launch {
            if (memory.id < 0) {
                memoryRepository.updateEpisodeContent(id = -memory.id, content = memory.content)
            } else {
                memoryRepository.updateContent(id = memory.id, content = memory.content)
            }
        }
    }

    fun deleteMemory(memory: AssistantMemory) {
        viewModelScope.launch {
            if (memory.id < 0) {
                memoryRepository.deleteEpisode(id = -memory.id)
            } else if (memory.id > 0) {
                memoryRepository.deleteMemory(id = memory.id)
            }
        }
    }

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage = _snackbarMessage.asStateFlow()

    fun clearSnackbarMessage() {
        _snackbarMessage.value = null
    }

    private val _embeddingProgress = MutableStateFlow<EmbeddingProgress?>(null)
    val embeddingProgress = _embeddingProgress.asStateFlow()

    // Check if any memories need embedding or have stale embeddings from a different model
    val needsEmbeddingRegeneration: StateFlow<Boolean> = combine(
        memories, currentEmbeddingModelId, embeddingStatus
    ) { memories, currentModelId, status ->
        status == null && memories.any { memory ->
            !memory.hasEmbedding ||
            (memory.embeddingModelId != null && memory.embeddingModelId != currentModelId)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Lazily,
        initialValue = false
    )

    private val _retrievalDebugState = MutableStateFlow(MemoryRetrievalDebugState())
    val retrievalDebugState = _retrievalDebugState.asStateFlow()

    fun testRetrieval(query: String) {
        viewModelScope.launch {
            val currentAssistant = assistant.value
            _retrievalDebugState.value = MemoryRetrievalDebugState(
                query = query,
                isRunning = true,
                configuredThreshold = currentAssistant.ragSimilarityThreshold,
                includesCore = currentAssistant.ragIncludeCore,
                includesEpisodes = currentAssistant.ragIncludeEpisodes,
            )
            try {
                val limit = if (currentAssistant.ragLimit > 50) {
                    9999
                } else if (currentAssistant.ragLimit > 0) {
                    currentAssistant.ragLimit
                } else {
                    10 // Default for debugging
                }.coerceAtMost(200)
                
                val memorySnapshot = memoryRepository.getCombinedMemoriesOfAssistant(assistantId.toString())
                val results = memoryRepository.retrieveRelevantMemoriesWithScores(
                    assistantId = assistantId.toString(),
                    query = query,
                    limit = limit.coerceAtLeast(50),
                    // A debugger must expose candidates below the live cutoff. Applying the
                    // production threshold here made a healthy zero-match result look like a dead button.
                    similarityThreshold = 0f,
                    includeCore = currentAssistant.ragIncludeCore,
                    includeEpisodes = currentAssistant.ragIncludeEpisodes
                )
                val currentModelId = runCatching {
                    embeddingService.getEmbeddingModelId(assistantId.toString())
                }.getOrNull()
                _retrievalDebugState.value = MemoryRetrievalDebugState(
                    query = query,
                    hasRun = true,
                    results = results,
                    configuredThreshold = currentAssistant.ragSimilarityThreshold,
                    totalMemories = memorySnapshot.size,
                    currentEmbeddings = memorySnapshot.count { memory ->
                        currentModelId != null && memory.hasEmbedding &&
                            memory.embeddingModelId == currentModelId
                    },
                    includesCore = currentAssistant.ragIncludeCore,
                    includesEpisodes = currentAssistant.ragIncludeEpisodes,
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to test retrieval", e)
                _snackbarMessage.value = "Retrieval failed: ${e.message}"
                _retrievalDebugState.value = _retrievalDebugState.value.copy(
                    hasRun = true,
                    isRunning = false,
                    error = e.message ?: e::class.simpleName ?: "Unknown retrieval error",
                )
            }
        }
    }

    fun clearRetrievalResults() {
        _retrievalDebugState.value = MemoryRetrievalDebugState()
    }

    fun regenerateEmbeddings() {
        viewModelScope.launch {
            try {
                _embeddingProgress.value = EmbeddingProgress(0, 1, true)
                
                val (success, failure) = memoryRepository.regenerateEmbeddings(
                    assistantId = assistantId.toString(),
                    onProgress = { current, total ->
                        _embeddingProgress.value = EmbeddingProgress(current, total, true)
                    }
                )
                
                _embeddingProgress.value = null
                if (failure > 0) {
                    _snackbarMessage.value = "Completed: $success success, $failure failed. Check your API key or Model settings."
                } else if (success > 0) {
                    _snackbarMessage.value = "Successfully generated $success embeddings."
                } else {
                    _snackbarMessage.value = "No embeddings needed regeneration."
                }
                Log.i(TAG, "Regenerated embeddings: $success success, $failure failed")
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _embeddingProgress.value = null
                _snackbarMessage.value = "Error: ${e.message}"
                Log.e(TAG, "Failed to regenerate embeddings", e)
            }
        }
    }

    suspend fun checkAvatarDelete(old: Assistant, new: Assistant) {
        // Cleanup now happens after the settings update through orphan-aware storage checks.
    }

    suspend fun checkBackgroundDelete(old: Assistant, new: Assistant) {
        // Cleanup now happens after the settings update through orphan-aware storage checks.
    }

    // Token Estimation Logic
    fun estimateTokens(text: String): Int = text.length / 4

    val averageMessageLength = conversationRepository.getAverageMessageLength(assistantId)
        .stateIn(viewModelScope, SharingStarted.Lazily, 100)

    val averageMemoryLength = memoryRepository.getAverageMemoryLength(assistantId.toString())
        .stateIn(viewModelScope, SharingStarted.Lazily, 150)

    val systemPromptTokenCount = assistant.map {
        estimateTokens(it.systemPrompt)
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val smartMinTokenUsage = combine(
        assistant,
        averageMessageLength,
        averageMemoryLength
    ) { assistant, avgMsgLen, avgMemLen ->
        val sysPrompt = estimateTokens(assistant.systemPrompt)
        
        // Dynamic estimates based on history
        val avgMsgTokens = (avgMsgLen / 4).coerceAtLeast(10)
        val avgMemTokens = (avgMemLen / 4).coerceAtLeast(10)

        val minHistory = avgMsgTokens * 2 // At least 2 messages
        val minMemory = if (assistant.enableMemory) avgMemTokens * 2 else 0 // At least 2 memories
        val buffer = 200
        sysPrompt + minHistory + minMemory + buffer
    }.stateIn(viewModelScope, SharingStarted.Lazily, 1000)

    val estimatedMemoryCapacity = combine(
        assistant,
        smartMinTokenUsage,
        averageMemoryLength
    ) { assistant, minUsage, avgMemLen ->
        val total = assistant.maxTokenUsage
        val available = (total - minUsage).coerceAtLeast(0)
        val avgMemTokens = (avgMemLen / 4).coerceAtLeast(10)
        
        // If RAG is enabled, how many memories can we fit in the remaining space?
        // This is a rough upper bound for the slider
        (available / avgMemTokens).coerceAtLeast(5) // Minimum 5
    }.stateIn(viewModelScope, SharingStarted.Lazily, 10)

    val estimatedAllocation = combine(
        assistant,
        averageMessageLength,
        averageMemoryLength
    ) { assistant, avgMsgLen, avgMemLen ->
        val total = assistant.maxTokenUsage
        val sysPrompt = estimateTokens(assistant.systemPrompt)
        val remaining = total - sysPrompt

        if (remaining <= 0) {
            "System prompt consumes all tokens!"
        } else {
            val avgMsgTokens = (avgMsgLen / 4).coerceAtLeast(10)
            val avgMemTokens = (avgMemLen / 4).coerceAtLeast(10)

            // Calculate how many messages OR memories can fit in the remaining space
            val estHistoryMsgs = remaining / avgMsgTokens
            val estMemories = remaining / avgMemTokens

            "Est. History: ~$estHistoryMsgs msgs or Memories: ~$estMemories"
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, "Calculating...")

    // Validation for Export UI
    val hasMemories = combine(memories, episodes) { m, e ->
        m.isNotEmpty() || e.isNotEmpty()
    }.stateIn(viewModelScope, SharingStarted.Lazily, false)

    val hasLorebooks = assistant.map { 
        it.enabledLorebookIds.isNotEmpty()
    }.stateIn(viewModelScope, SharingStarted.Lazily, false)
}

data class EmbeddingProgress(
    val current: Int,
    val total: Int,
    val isRunning: Boolean
)

private fun Assistant.collectRemovedMediaRefs(
    new: Assistant,
): List<String> {
    return buildList {
        val oldAvatarUrl = (avatar as? Avatar.Image)?.url
        val newAvatarUrl = (new.avatar as? Avatar.Image)?.url
        if (oldAvatarUrl != null && oldAvatarUrl != newAvatarUrl) {
            add(oldAvatarUrl)
        }
        if (background != null && background != new.background) {
            add(background)
        }
    }
}

data class EpisodeStats(
    val totalEpisodes: Int,
    val averageSignificance: Double,
    val coreMemoryCount: Int
)
