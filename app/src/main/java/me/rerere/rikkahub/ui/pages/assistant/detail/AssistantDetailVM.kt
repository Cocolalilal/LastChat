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
import me.rerere.memory.legacy.BaseLegacyMemoryProvider
import me.rerere.memory.legacy.LegacyMemoryRecord
import me.rerere.memory.legacy.LegacyMemoryRecordType
import me.rerere.memory.legacy.LegacyUndoApplier
import me.rerere.memory.provider.MemoryProviderManager
import me.rerere.memory.provider.PresetEntry
import me.rerere.memory.provider.PresetRegistry
import me.rerere.memory.store.JournalEntry
import me.rerere.memory.store.JournalOperation
import me.rerere.memory.store.MemoryWriteJournal
import me.rerere.memory.store.UndoLog
import me.rerere.memory.store.UndoResult
import me.rerere.rikkahub.data.ai.memory.resolvedMemorySystemId
import me.rerere.rikkahub.data.ai.rag.EmbeddingAvailability
import me.rerere.rikkahub.utils.JsonInstant
import me.rerere.rikkahub.data.ai.rag.EmbeddingService
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.data.datastore.withLorebookAssignment
import me.rerere.rikkahub.data.db.dao.ChatEpisodeDAO
import me.rerere.rikkahub.data.db.entity.ChatEpisodeEntity
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.AssistantMemory
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.data.model.Tag
import me.rerere.rikkahub.data.repository.AppStorageRepository
import me.rerere.rikkahub.data.repository.MemoryRepository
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
    private val memoryProviderManager: MemoryProviderManager? = null,
    private val memoryWriteJournal: MemoryWriteJournal? = null,
    private val undoLog: UndoLog? = null,
    private val legacyUndoApplier: LegacyUndoApplier? = null,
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
        }
    }

    /** Apply a per-character lorebook exception against the current default, without stale snapshots. */
    fun setLorebookAssignment(lorebookId: Uuid, enabled: Boolean) {
        settingsStore.enqueueUpdate { it.withLorebookAssignment(lorebookId, assistantId, enabled) }
    }

    val availableMemoryPresets: List<PresetEntry>
        get() = memoryProviderManager?.availablePresets() ?: PresetRegistry.availablePresets()

    private val _lastUndoableEdit = MutableStateFlow<JournalEntry?>(null)
    val canUndoMemoryEdit: StateFlow<Boolean> = _lastUndoableEdit
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)
    val lastUndoSummary: StateFlow<String?> = _lastUndoableEdit
        .map { it?.summary?.takeIf(String::isNotBlank) }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    init {
        refreshUndoState()
    }

    private fun refreshUndoState() {
        val journal = memoryWriteJournal ?: return
        viewModelScope.launch {
            _lastUndoableEdit.value = runCatching {
                journal.latestUndoable(scopeKey = assistantId.toString())
            }.getOrNull()
        }
    }

    fun addMemory(memory: AssistantMemory) {
        viewModelScope.launch {
            val created = memoryRepository.addMemory(
                assistantId = assistantId.toString(),
                content = memory.content
            )
            recordMemoryEdit(
                op = JournalOperation.CREATE,
                itemRef = BaseLegacyMemoryProvider.coreItemRef(created.id),
                before = null,
                after = created.toLegacyRecord(),
                summary = "Added memory",
            )
        }
    }

    fun updateMemory(memory: AssistantMemory) {
        viewModelScope.launch {
            if (memory.id < 0) {
                val episodeId = -memory.id
                val before = memoryRepository.getEpisodeById(episodeId)?.let { ep ->
                    LegacyMemoryRecord(
                        id = -ep.id,
                        content = ep.content,
                        type = LegacyMemoryRecordType.EPISODIC,
                        hasEmbedding = !ep.embedding.isNullOrBlank() || ep.embeddingBlob != null,
                        embeddingModelId = ep.embeddingModelId,
                        timestampMillis = ep.startTime,
                        significance = ep.significance,
                        conversationId = ep.conversationId,
                    )
                }
                val updated = memoryRepository.updateEpisodeContent(id = episodeId, content = memory.content)
                recordMemoryEdit(
                    op = JournalOperation.UPDATE,
                    itemRef = BaseLegacyMemoryProvider.episodeItemRef(episodeId),
                    before = before,
                    after = updated.toLegacyRecord(),
                    summary = "Edited episodic memory",
                )
            } else {
                val before = memoryRepository.getMemoryById(memory.id)?.toLegacyRecord()
                val updated = memoryRepository.updateContent(id = memory.id, content = memory.content)
                recordMemoryEdit(
                    op = JournalOperation.UPDATE,
                    itemRef = BaseLegacyMemoryProvider.coreItemRef(memory.id),
                    before = before,
                    after = updated.toLegacyRecord(),
                    summary = "Edited memory",
                )
            }
        }
    }

    fun deleteMemory(memory: AssistantMemory) {
        viewModelScope.launch {
            if (memory.id < 0) {
                val episodeId = -memory.id
                val before = memoryRepository.getEpisodeById(episodeId)?.let { ep ->
                    LegacyMemoryRecord(
                        id = -ep.id,
                        content = ep.content,
                        type = LegacyMemoryRecordType.EPISODIC,
                        hasEmbedding = !ep.embedding.isNullOrBlank() || ep.embeddingBlob != null,
                        embeddingModelId = ep.embeddingModelId,
                        timestampMillis = ep.startTime,
                        significance = ep.significance,
                        conversationId = ep.conversationId,
                    )
                }
                memoryRepository.deleteEpisode(id = episodeId)
                recordMemoryEdit(
                    op = JournalOperation.DELETE,
                    itemRef = BaseLegacyMemoryProvider.episodeItemRef(episodeId),
                    before = before,
                    after = null,
                    summary = "Deleted episodic memory",
                )
            } else if (memory.id > 0) {
                val before = memoryRepository.getMemoryById(memory.id)?.toLegacyRecord()
                memoryRepository.deleteMemory(id = memory.id)
                recordMemoryEdit(
                    op = JournalOperation.DELETE,
                    itemRef = BaseLegacyMemoryProvider.coreItemRef(memory.id),
                    before = before,
                    after = null,
                    summary = "Deleted memory",
                )
            }
        }
    }

    fun undoLastMemoryEdit() {
        val log = undoLog ?: return
        val applier = legacyUndoApplier ?: return
        viewModelScope.launch {
            when (val result = log.undoLatest(scopeKey = assistantId.toString(), applier = applier)) {
                is UndoResult.Applied -> {
                    _snackbarMessage.value = "Undone: ${result.message}"
                }
                is UndoResult.BatchApplied -> {
                    _snackbarMessage.value = result.message
                }
                UndoResult.NothingToUndo -> {
                    _snackbarMessage.value = "Nothing to undo"
                }
                is UndoResult.Failed -> {
                    _snackbarMessage.value = "Undo failed: ${result.reason}"
                }
            }
            refreshUndoState()
        }
    }

    private suspend fun recordMemoryEdit(
        op: JournalOperation,
        itemRef: String,
        before: LegacyMemoryRecord?,
        after: LegacyMemoryRecord?,
        summary: String,
    ) {
        val journal = memoryWriteJournal ?: return
        val now = System.currentTimeMillis()
        runCatching {
            val appended = journal.append(
                JournalEntry(
                    jobId = "manual:$assistantId:$now",
                    pluginId = assistant.value.resolvedMemorySystemId(),
                    scopeKey = assistantId.toString(),
                    op = op,
                    itemRef = itemRef,
                    beforeJson = before?.let { JsonInstant.encodeToString(LegacyMemoryRecord.serializer(), it) },
                    afterJson = after?.let { JsonInstant.encodeToString(LegacyMemoryRecord.serializer(), it) },
                    summary = summary,
                    createdAtMillis = now,
                )
            )
            _lastUndoableEdit.value = appended
        }.onFailure { throwable ->
            if (throwable is CancellationException) throw throwable
            Log.w(TAG, "Failed to record memory journal entry", throwable)
        }
    }

    private fun AssistantMemory.toLegacyRecord(): LegacyMemoryRecord = LegacyMemoryRecord(
        id = id,
        content = content,
        type = type,
        hasEmbedding = hasEmbedding,
        embeddingModelId = embeddingModelId,
        timestampMillis = timestamp,
        significance = significance,
    )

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
