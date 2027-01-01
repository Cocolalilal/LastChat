package me.rerere.memory.legacy

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import me.rerere.memory.budget.ContributionCacheMode
import me.rerere.memory.budget.ContributionPriority
import me.rerere.memory.budget.PromptContribution
import me.rerere.memory.budget.PromptSlot
import me.rerere.memory.provider.CanonicalMemoryRecord
import me.rerere.memory.provider.EditResult
import me.rerere.memory.provider.ExportContext
import me.rerere.memory.provider.ImportPlan
import me.rerere.memory.provider.ImportReport
import me.rerere.memory.provider.InspectContext
import me.rerere.memory.provider.InspectorItem
import me.rerere.memory.provider.InspectorView
import me.rerere.memory.provider.JobContext
import me.rerere.memory.provider.JobOutcome
import me.rerere.memory.provider.ManualEdit
import me.rerere.memory.provider.MemoryProvider
import me.rerere.memory.provider.MemoryProviderDescriptor
import me.rerere.memory.provider.MemoryProviderSetting
import me.rerere.memory.provider.MemoryToolSpec
import me.rerere.memory.provider.PackExport
import me.rerere.memory.provider.PackReader
import me.rerere.memory.provider.PresetRegistry
import me.rerere.memory.provider.PromptBuildContext
import me.rerere.memory.provider.SleepWindow
import me.rerere.memory.provider.ToolCallContext
import me.rerere.memory.provider.ToolResult
import me.rerere.memory.provider.ToolSchemaContext
import me.rerere.memory.provider.TurnRef
import me.rerere.memory.store.JournalEntry
import me.rerere.memory.store.JournalOperation
import me.rerere.memory.store.UndoApplier

private val legacyJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

/**
 * Shared implementation for Preset 1 (`lastchat.basic`) and Preset 2 (`lastchat.advanced`)
 * wrapping LastChat's existing Room tables and retrieval/tool/consolidation behavior (§4.8.1, §4.8.2).
 */
abstract class BaseLegacyMemoryProvider(
    protected val bridge: LegacyMemoryBridge,
) : MemoryProvider<MemoryProviderSetting.Packaged> {

    override suspend fun onPromptBuild(
        s: MemoryProviderSetting.Packaged,
        ctx: PromptBuildContext,
    ): List<PromptContribution> {
        if (!s.enabled || ctx.isTemporaryChat) return emptyList()
        val flags = LegacyMemoryPresetMapper.readFlagsFromSetting(s)
        val allLimit = (s.userConfig[LegacyMemoryPresetMapper.KEY_ALL_LIMIT] as? JsonPrimitive)
            ?.intOrNull
            ?.coerceAtLeast(1)
            ?: LegacyMemoryPresetMapper.DEFAULT_LEGACY_ALL_LIMIT

        val selected = selectRequestMemories(flags, ctx, allLimit)
        val rendered = LegacyMemoryPromptRenderer.render(
            memories = selected,
            hasToolAbility = ctx.modelSupportsTools,
            episodeGroup = { ts ->
                LegacyMemoryPromptRenderer.episodicMemoryGroupForDate(ts, nowMillis = ctx.nowMillis)
            },
        )
        if (rendered.isBlank()) return emptyList()

        return listOf(
            PromptContribution(
                providerId = descriptor.id,
                slot = PromptSlot.MEMORY_SECTION,
                text = rendered,
                priority = ContributionPriority.HIGH,
                cache = ContributionCacheMode.PER_TURN,
                metadata = buildJsonObject {
                    put("selected_count", JsonPrimitive(selected.size))
                    put("retrieval", JsonPrimitive(if (flags.useRagMemoryRetrieval) "rag" else "all"))
                },
            )
        )
    }

    internal suspend fun selectRequestMemories(
        flags: LegacyMemoryFlags,
        ctx: PromptBuildContext,
        allLimit: Int = LegacyMemoryPresetMapper.DEFAULT_LEGACY_ALL_LIMIT,
    ): List<LegacyMemoryRecord> {
        val baseMemories = if (flags.useRagMemoryRetrieval && ctx.lastUserMessage.isNotBlank()) {
            val effectiveLimit = if (flags.ragLimit > 50) 9999 else flags.ragLimit
            bridge.retrieveRelevantMemories(
                assistantId = ctx.assistantId,
                query = ctx.lastUserMessage,
                limit = effectiveLimit,
                similarityThreshold = flags.ragSimilarityThreshold,
                includeCore = flags.ragIncludeCore,
                includeEpisodes = flags.ragIncludeEpisodes,
            )
        } else {
            bridge.getCombinedMemories(ctx.assistantId)
                .filter { it.type == LegacyMemoryRecordType.CORE }
                .take(allLimit)
        }

        if (!flags.enableRecentChatsReference || ctx.conversationMessageCount > 2) {
            return baseMemories
        }
        val recent = bridge.getRecentTodayConversations(
            assistantId = ctx.assistantId,
            excludeConversationId = ctx.conversationId,
            limit = 3,
        ).filter { it.title.isNotBlank() }

        if (recent.isEmpty()) return baseMemories
        val syntheticEpisodes = recent.map { conv ->
            LegacyMemoryRecord(
                id = -1,
                content = "Participated in conversation: ${conv.title}",
                type = LegacyMemoryRecordType.EPISODIC,
                timestampMillis = conv.updatedAtMillis,
            )
        }
        return baseMemories + syntheticEpisodes
    }

    override fun onToolSchema(
        s: MemoryProviderSetting.Packaged,
        ctx: ToolSchemaContext,
    ): List<MemoryToolSpec> {
        if (!s.enabled || !ctx.modelSupportsTools || ctx.isTemporaryChat) return emptyList()
        val flags = LegacyMemoryPresetMapper.readFlagsFromSetting(s)
        return buildList {
            add(
                MemoryToolSpec(
                    name = "create_memory",
                    description = "Create a new memory record.",
                    parametersSchema = buildJsonObject {
                        put("type", "object")
                        put("properties", buildJsonObject {
                            put("content", buildJsonObject {
                                put("type", "string")
                                put("description", "Content of the memory.")
                            })
                        })
                        put("required", JsonArray(listOf(JsonPrimitive("content"))))
                    },
                )
            )
            add(
                MemoryToolSpec(
                    name = "edit_memory",
                    description = "Update an existing memory record.",
                    parametersSchema = buildJsonObject {
                        put("type", "object")
                        put("properties", buildJsonObject {
                            put("id", buildJsonObject {
                                put("type", "integer")
                                put("description", "ID of the memory to update.")
                            })
                            put("content", buildJsonObject {
                                put("type", "string")
                                put("description", "New content for the memory.")
                            })
                        })
                        put("required", JsonArray(listOf(JsonPrimitive("id"), JsonPrimitive("content"))))
                    },
                )
            )
            add(
                MemoryToolSpec(
                    name = "delete_memory",
                    description = "Delete a memory record.",
                    parametersSchema = buildJsonObject {
                        put("type", "object")
                        put("properties", buildJsonObject {
                            put("id", buildJsonObject {
                                put("type", "integer")
                                put("description", "ID of the memory to delete.")
                            })
                        })
                        put("required", JsonArray(listOf(JsonPrimitive("id"))))
                    },
                )
            )
            if (flags.enableMemorySearchTool) {
                add(
                    MemoryToolSpec(
                        name = "search_memory",
                        description = "Search this character's core memories and actually used past chat messages for a remembered topic, scene, person, feeling, or detail.",
                        parametersSchema = buildJsonObject {
                            put("type", "object")
                            put("properties", buildJsonObject {
                                put("query", buildJsonObject {
                                    put("type", "string")
                                    put("description", "The remembered topic, keyword, person, preference, event, or question to search for.")
                                })
                                put("limit", buildJsonObject {
                                    put("type", "integer")
                                    put("description", "Maximum number of memory results to return. Defaults to 5.")
                                })
                                put("time_range", buildJsonObject {
                                    put("type", "string")
                                    put("description", "Optional rough time span to filter recall.")
                                })
                            })
                            put("required", JsonArray(listOf(JsonPrimitive("query"))))
                        },
                    )
                )
            }
        }
    }

    override suspend fun onToolCall(
        s: MemoryProviderSetting.Packaged,
        ctx: ToolCallContext,
        name: String,
        args: JsonElement,
    ): ToolResult {
        if (!s.enabled) {
            return ToolResult.error("E_DISABLED", "Memory provider '${descriptor.id}' is disabled")
        }
        val params = args as? JsonObject
            ?: return ToolResult.error("E_INVALID_ARGS", "Tool arguments must be a JSON object")

        if (ctx.isTemporaryChat && name != "search_memory") {
            return ToolResult.error("E_TEMP_CHAT", "Temporary chats do not write memories")
        }

        return when (name) {
            "create_memory" -> {
                val content = (params["content"] as? JsonPrimitive)?.contentOrNull
                    ?: return ToolResult.error("E_INVALID_ARGS", "content is required")
                val created = bridge.createCoreMemory(ctx.assistantId, content)
                ctx.journal?.append(
                    JournalEntry(
                        jobId = "tool:${ctx.conversationId ?: ctx.assistantId}:${ctx.nowMillis}",
                        pluginId = descriptor.id,
                        scopeKey = ctx.assistantId,
                        op = JournalOperation.CREATE,
                        itemRef = coreItemRef(created.id),
                        beforeJson = null,
                        afterJson = legacyJson.encodeToString(LegacyMemoryRecord.serializer(), created),
                        summary = "Created memory: ${created.content.take(48)}",
                        createdAtMillis = ctx.nowMillis,
                    )
                )
                ToolResult.success(encodeRecord(created))
            }

            "edit_memory" -> {
                val id = (params["id"] as? JsonPrimitive)?.intOrNull
                    ?: return ToolResult.error("E_INVALID_ARGS", "id is required")
                val content = (params["content"] as? JsonPrimitive)?.contentOrNull
                    ?: return ToolResult.error("E_INVALID_ARGS", "content is required")
                val before = bridge.getCoreMemoryById(id)
                val updated = runCatching { bridge.updateCoreMemory(id, content) }
                    .getOrElse { return ToolResult.error("E_NOT_FOUND", it.message ?: "Memory not found") }
                ctx.journal?.append(
                    JournalEntry(
                        jobId = "tool:${ctx.conversationId ?: ctx.assistantId}:${ctx.nowMillis}",
                        pluginId = descriptor.id,
                        scopeKey = ctx.assistantId,
                        op = JournalOperation.UPDATE,
                        itemRef = coreItemRef(updated.id),
                        beforeJson = before?.let { legacyJson.encodeToString(LegacyMemoryRecord.serializer(), it) },
                        afterJson = legacyJson.encodeToString(LegacyMemoryRecord.serializer(), updated),
                        summary = "Edited memory #$id",
                        createdAtMillis = ctx.nowMillis,
                    )
                )
                ToolResult.success(
                    buildJsonObject {
                        put("id", JsonPrimitive(updated.id))
                        put("content", JsonPrimitive(updated.content))
                        put("type", JsonPrimitive(updated.type))
                        put("hasEmbedding", JsonPrimitive(updated.hasEmbedding))
                        updated.embeddingModelId?.let { put("embeddingModelId", JsonPrimitive(it)) }
                        put("timestamp", JsonPrimitive(updated.timestampMillis))
                        updated.significance?.let { put("significance", JsonPrimitive(it)) }
                        before?.let { previous ->
                            put("before_content", JsonPrimitive(previous.content))
                            put("before_timestamp", JsonPrimitive(previous.timestampMillis))
                        }
                    }
                )
            }

            "delete_memory" -> {
                val id = (params["id"] as? JsonPrimitive)?.intOrNull
                    ?: return ToolResult.error("E_INVALID_ARGS", "id is required")
                if (id < 0) {
                    return ToolResult.error("E_READ_ONLY", "Cannot delete episodic memories via tool — they are auto-managed")
                }
                val before = bridge.getCoreMemoryById(id)
                bridge.deleteCoreMemory(id)
                ctx.journal?.append(
                    JournalEntry(
                        jobId = "tool:${ctx.conversationId ?: ctx.assistantId}:${ctx.nowMillis}",
                        pluginId = descriptor.id,
                        scopeKey = ctx.assistantId,
                        op = JournalOperation.DELETE,
                        itemRef = coreItemRef(id),
                        beforeJson = before?.let { legacyJson.encodeToString(LegacyMemoryRecord.serializer(), it) },
                        afterJson = null,
                        summary = "Deleted memory #$id",
                        createdAtMillis = ctx.nowMillis,
                    )
                )
                ToolResult.success(
                    buildJsonObject {
                        put("deleted", JsonPrimitive(true))
                        before?.let { memory ->
                            put("id", JsonPrimitive(memory.id))
                            put("content", JsonPrimitive(memory.content))
                            put("type", JsonPrimitive(memory.type))
                            put("hasEmbedding", JsonPrimitive(memory.hasEmbedding))
                            memory.embeddingModelId?.let { put("embeddingModelId", JsonPrimitive(it)) }
                            put("timestamp", JsonPrimitive(memory.timestampMillis))
                            memory.significance?.let { put("significance", JsonPrimitive(it)) }
                        }
                    }
                )
            }

            "search_memory" -> {
                val query = (params["query"] as? JsonPrimitive)?.contentOrNull
                    ?: return ToolResult.error("E_INVALID_ARGS", "query is required")
                val limit = (params["limit"] as? JsonPrimitive)?.intOrNull ?: 5
                val timeRange = (params["time_range"] as? JsonPrimitive)?.contentOrNull
                val result = bridge.searchMemory(
                    assistantId = ctx.assistantId,
                    query = query,
                    limit = limit,
                    timeRange = timeRange,
                ) ?: return ToolResult.error("E_UNAVAILABLE", "Memory search service is not configured")
                ToolResult.success(result)
            }

            else -> ToolResult.error("E_UNKNOWN_TOOL", "Unknown tool: $name")
        }
    }

    override fun onInspect(
        s: MemoryProviderSetting.Packaged,
        ctx: InspectContext,
    ): List<InspectorView> = listOf(
        InspectorView.ListView(
            id = "core",
            title = "Core Memories",
            editable = true,
        ),
        InspectorView.TimelineView(
            id = "episodic",
            title = "Episodic Memories",
            editable = true,
        ),
    )

    override suspend fun onManualEdit(
        s: MemoryProviderSetting.Packaged,
        ctx: JobContext,
        edit: ManualEdit,
    ): EditResult = when (edit) {
        is ManualEdit.Create -> {
            val created = bridge.createCoreMemory(ctx.assistantId, edit.content)
            val entry = ctx.journal?.append(
                JournalEntry(
                    jobId = ctx.jobId,
                    pluginId = descriptor.id,
                    scopeKey = ctx.assistantId,
                    op = JournalOperation.CREATE,
                    itemRef = coreItemRef(created.id),
                    beforeJson = null,
                    afterJson = legacyJson.encodeToString(LegacyMemoryRecord.serializer(), created),
                    summary = "Added memory",
                    createdAtMillis = ctx.nowMillis,
                )
            )
            EditResult.Success(itemId = created.id.toString(), journalEntryId = entry?.id, summary = "Added memory")
        }

        is ManualEdit.Update -> {
            val rawId = edit.itemId.toIntOrNull()
                ?: return EditResult.Error("E_INVALID_ID", "Invalid memory id: ${edit.itemId}")
            if (rawId < 0 || edit.category == "episodic") {
                val episodeId = kotlin.math.abs(rawId)
                val before = bridge.getEpisodeById(episodeId)
                val updated = bridge.updateEpisodeContent(episodeId, edit.content)
                val entry = ctx.journal?.append(
                    JournalEntry(
                        jobId = ctx.jobId,
                        pluginId = descriptor.id,
                        scopeKey = ctx.assistantId,
                        op = JournalOperation.UPDATE,
                        itemRef = episodeItemRef(episodeId),
                        beforeJson = before?.let { legacyJson.encodeToString(LegacyMemoryRecord.serializer(), it) },
                        afterJson = legacyJson.encodeToString(LegacyMemoryRecord.serializer(), updated),
                        summary = "Edited episodic memory",
                        createdAtMillis = ctx.nowMillis,
                    )
                )
                EditResult.Success(itemId = (-episodeId).toString(), journalEntryId = entry?.id, summary = "Edited episodic memory")
            } else {
                val before = bridge.getCoreMemoryById(rawId)
                val updated = bridge.updateCoreMemory(rawId, edit.content)
                val entry = ctx.journal?.append(
                    JournalEntry(
                        jobId = ctx.jobId,
                        pluginId = descriptor.id,
                        scopeKey = ctx.assistantId,
                        op = JournalOperation.UPDATE,
                        itemRef = coreItemRef(rawId),
                        beforeJson = before?.let { legacyJson.encodeToString(LegacyMemoryRecord.serializer(), it) },
                        afterJson = legacyJson.encodeToString(LegacyMemoryRecord.serializer(), updated),
                        summary = "Edited core memory",
                        createdAtMillis = ctx.nowMillis,
                    )
                )
                EditResult.Success(itemId = rawId.toString(), journalEntryId = entry?.id, summary = "Edited core memory")
            }
        }

        is ManualEdit.Delete -> {
            val rawId = edit.itemId.toIntOrNull()
                ?: return EditResult.Error("E_INVALID_ID", "Invalid memory id: ${edit.itemId}")
            if (rawId < 0 || edit.category == "episodic") {
                val episodeId = kotlin.math.abs(rawId)
                val before = bridge.getEpisodeById(episodeId)
                bridge.deleteEpisode(episodeId)
                val entry = ctx.journal?.append(
                    JournalEntry(
                        jobId = ctx.jobId,
                        pluginId = descriptor.id,
                        scopeKey = ctx.assistantId,
                        op = JournalOperation.DELETE,
                        itemRef = episodeItemRef(episodeId),
                        beforeJson = before?.let { legacyJson.encodeToString(LegacyMemoryRecord.serializer(), it) },
                        afterJson = null,
                        summary = "Deleted episodic memory",
                        createdAtMillis = ctx.nowMillis,
                    )
                )
                EditResult.Success(itemId = (-episodeId).toString(), journalEntryId = entry?.id, summary = "Deleted episodic memory")
            } else {
                val before = bridge.getCoreMemoryById(rawId)
                bridge.deleteCoreMemory(rawId)
                val entry = ctx.journal?.append(
                    JournalEntry(
                        jobId = ctx.jobId,
                        pluginId = descriptor.id,
                        scopeKey = ctx.assistantId,
                        op = JournalOperation.DELETE,
                        itemRef = coreItemRef(rawId),
                        beforeJson = before?.let { legacyJson.encodeToString(LegacyMemoryRecord.serializer(), it) },
                        afterJson = null,
                        summary = "Deleted core memory",
                        createdAtMillis = ctx.nowMillis,
                    )
                )
                EditResult.Success(itemId = rawId.toString(), journalEntryId = entry?.id, summary = "Deleted core memory")
            }
        }
    }

    override suspend fun onPackExport(
        s: MemoryProviderSetting.Packaged,
        ctx: ExportContext,
    ): PackExport {
        val records = bridge.getCombinedMemories(ctx.assistantId).map { mem ->
            if (mem.type == LegacyMemoryRecordType.EPISODIC) {
                CanonicalMemoryRecord(
                    kind = "episode",
                    id = episodeItemRef(kotlin.math.abs(mem.id)),
                    content = mem.content,
                    timestampMillis = mem.timestampMillis,
                    metadata = buildJsonObject {
                        mem.significance?.let { put("significance", JsonPrimitive(it)) }
                        mem.conversationId?.let { put("conversation_id", JsonPrimitive(it)) }
                    },
                )
            } else {
                CanonicalMemoryRecord(
                    kind = "fact",
                    id = coreItemRef(mem.id),
                    content = mem.content,
                    timestampMillis = mem.timestampMillis,
                )
            }
        }
        return PackExport(providerId = descriptor.id, records = records)
    }

    override suspend fun onPackImportDirect(
        s: MemoryProviderSetting.Packaged,
        ctx: JobContext,
        pack: PackReader,
        plan: ImportPlan,
    ): ImportReport {
        val records = pack.readRecords()
        var imported = 0
        var skipped = 0
        for (record in records) {
            if (record.content.isBlank()) {
                skipped++
                continue
            }
            if (!plan.previewOnly) {
                bridge.createCoreMemory(ctx.assistantId, record.content)
            }
            imported++
        }
        return ImportReport(importedCount = imported, skippedCount = skipped)
    }

    private fun encodeRecord(record: LegacyMemoryRecord): JsonObject = buildJsonObject {
        put("id", JsonPrimitive(record.id))
        put("content", JsonPrimitive(record.content))
        put("type", JsonPrimitive(record.type))
        put("hasEmbedding", JsonPrimitive(record.hasEmbedding))
        record.embeddingModelId?.let { put("embeddingModelId", JsonPrimitive(it)) }
        put("timestamp", JsonPrimitive(record.timestampMillis))
        record.significance?.let { put("significance", JsonPrimitive(it)) }
    }

    companion object {
        const val CORE_PREFIX = "legacy:core:"
        const val EPISODE_PREFIX = "legacy:episode:"

        fun coreItemRef(id: Int): String = "$CORE_PREFIX$id"
        fun episodeItemRef(id: Int): String = "$EPISODE_PREFIX$id"
    }
}

/**
 * Preset 1: LastChat Basic (`lastchat.basic`), §4.8.1.
 */
class LegacyBasicMemoryProvider(
    bridge: LegacyMemoryBridge,
) : BaseLegacyMemoryProvider(bridge) {
    override val descriptor: MemoryProviderDescriptor = PresetRegistry.lastChatBasicDescriptor

    override suspend fun onTurnComplete(
        s: MemoryProviderSetting.Packaged,
        ctx: JobContext,
        turn: TurnRef,
    ): JobOutcome = JobOutcome.Noop
}

/**
 * Preset 2: LastChat Advanced (`lastchat.advanced`), §4.8.2.
 */
class LegacyAdvancedMemoryProvider(
    bridge: LegacyMemoryBridge,
) : BaseLegacyMemoryProvider(bridge) {
    override val descriptor: MemoryProviderDescriptor = PresetRegistry.lastChatAdvancedDescriptor

    override suspend fun onTurnComplete(
        s: MemoryProviderSetting.Packaged,
        ctx: JobContext,
        turn: TurnRef,
    ): JobOutcome {
        if (!s.enabled || ctx.isTemporaryChat) return JobOutcome.Noop
        val flags = LegacyMemoryPresetMapper.readFlagsFromSetting(s)
        val scheduled = bridge.scheduleConversationConsolidation(
            assistantId = turn.assistantId,
            conversationId = turn.conversationId,
            delayMinutes = flags.consolidationDelayMinutes,
        )
        return if (scheduled) {
            JobOutcome.Scheduled("Scheduled episode consolidation for conversation ${turn.conversationId}")
        } else {
            JobOutcome.Noop
        }
    }

    override suspend fun onSleep(
        s: MemoryProviderSetting.Packaged,
        ctx: JobContext,
        window: SleepWindow,
    ): JobOutcome {
        if (!s.enabled) return JobOutcome.Noop
        val triggered = bridge.runPeriodicConsolidationCatchUp()
        return if (triggered) {
            JobOutcome.Scheduled("Triggered periodic episode consolidation catch-up")
        } else {
            JobOutcome.Noop
        }
    }
}

/**
 * Reverses journaled `legacy:*` edits through [LegacyMemoryBridge] so Undo restores exact prior state.
 */
class LegacyUndoApplier(
    private val bridge: LegacyMemoryBridge,
) : UndoApplier {
    override suspend fun revert(entry: JournalEntry): String? {
        val isEpisode = entry.itemRef.startsWith(BaseLegacyMemoryProvider.EPISODE_PREFIX)
        val isCore = entry.itemRef.startsWith(BaseLegacyMemoryProvider.CORE_PREFIX)
        if (!isCore && !isEpisode) {
            return "Unsupported journal item ref: ${entry.itemRef}"
        }

        return when (entry.op) {
            JournalOperation.CREATE -> {
                val created = entry.afterJson?.let { decodeRecord(it) }
                    ?: return "Missing after snapshot for created memory"
                if (isEpisode) {
                    bridge.deleteEpisode(kotlin.math.abs(created.id))
                } else {
                    bridge.deleteCoreMemory(created.id)
                }
                null
            }

            JournalOperation.UPDATE -> {
                val before = entry.beforeJson?.let { decodeRecord(it) }
                    ?: return "Missing before snapshot for updated memory"
                if (isEpisode) {
                    bridge.updateEpisodeContent(kotlin.math.abs(before.id), before.content)
                } else {
                    bridge.updateCoreMemory(before.id, before.content)
                }
                null
            }

            JournalOperation.DELETE -> {
                val before = entry.beforeJson?.let { decodeRecord(it) }
                    ?: return "Missing before snapshot for deleted memory"
                if (isEpisode) {
                    bridge.restoreEpisode(entry.scopeKey, before)
                } else {
                    bridge.restoreCoreMemory(entry.scopeKey, before)
                }
                null
            }

            JournalOperation.REORDER,
            JournalOperation.SWITCH,
            -> "Undo for ${entry.op.name.lowercase()} is not handled by LegacyUndoApplier"
        }
    }

    private fun decodeRecord(raw: String): LegacyMemoryRecord? =
        runCatching { legacyJson.decodeFromString(LegacyMemoryRecord.serializer(), raw) }.getOrNull()
}
