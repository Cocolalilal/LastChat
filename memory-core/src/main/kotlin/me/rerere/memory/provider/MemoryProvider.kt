package me.rerere.memory.provider

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import me.rerere.memory.budget.PromptContribution
import me.rerere.memory.store.MemoryWriteJournal

/**
 * Stateless memory provider contract mirroring `Provider<T : ProviderSetting>` in `:ai` (§4.2).
 * All durable state lives in `PluginStore` (or, for presets 1–2, today's Room tables via `legacy.*`).
 */
interface MemoryProvider<S : MemoryProviderSetting> {
    val descriptor: MemoryProviderDescriptor

    // SEND PATH: off the UI thread. May do anything declared in `descriptor`.
    suspend fun onPromptBuild(s: S, ctx: PromptBuildContext): List<PromptContribution>

    fun onToolSchema(s: S, ctx: ToolSchemaContext): List<MemoryToolSpec>

    suspend fun onToolCall(s: S, ctx: ToolCallContext, name: String, args: JsonElement): ToolResult

    // BACKGROUND: journaled jobs on the JobEngine.
    suspend fun onTurnComplete(s: S, ctx: JobContext, turn: TurnRef): JobOutcome

    suspend fun onSessionStart(s: S, ctx: JobContext, session: SessionRef): JobOutcome = JobOutcome.Noop

    suspend fun onSessionEnd(s: S, ctx: JobContext, session: SessionRef): JobOutcome = JobOutcome.Noop

    suspend fun onCompaction(s: S, ctx: JobContext, dropped: MessageRange): JobOutcome = JobOutcome.Noop

    suspend fun onSleep(s: S, ctx: JobContext, window: SleepWindow): JobOutcome = JobOutcome.Noop

    suspend fun onSourceRetracted(s: S, ctx: JobContext, msgs: Set<String>, reason: RetractReason): JobOutcome =
        JobOutcome.Noop

    suspend fun onAppEvent(s: S, ctx: JobContext, e: AppEvent): JobOutcome = JobOutcome.Noop

    // USER-FACING
    fun onInspect(s: S, ctx: InspectContext): List<InspectorView>

    suspend fun onManualEdit(s: S, ctx: JobContext, edit: ManualEdit): EditResult

    // PORTABILITY (§9)
    suspend fun onPackExport(s: S, ctx: ExportContext): PackExport

    suspend fun onPackImportDirect(s: S, ctx: JobContext, pack: PackReader, plan: ImportPlan): ImportReport

    suspend fun onMigrate(s: S, ctx: JobContext, from: SemVer, to: SemVer): MigrationReport =
        MigrationReport(from = from, to = to, migratedItems = 0)
}

data class PromptBuildContext(
    val assistantId: String,
    val conversationId: String,
    val lastUserMessage: String = "",
    val conversationMessageCount: Int = 0,
    val isTemporaryChat: Boolean = false,
    val modelSupportsTools: Boolean = false,
    val nowMillis: Long = System.currentTimeMillis(),
    val extras: Map<String, Any?> = emptyMap(),
)

data class ToolSchemaContext(
    val assistantId: String,
    val conversationId: String? = null,
    val isTemporaryChat: Boolean = false,
    val modelSupportsTools: Boolean = true,
)

data class ToolCallContext(
    val assistantId: String,
    val conversationId: String? = null,
    val turnMessageIds: Set<String> = emptySet(),
    val isTemporaryChat: Boolean = false,
    val journal: MemoryWriteJournal? = null,
    val nowMillis: Long = System.currentTimeMillis(),
)

@Serializable
data class ToolResult(
    val ok: Boolean,
    val payload: JsonElement,
    val errorCode: String? = null,
    val errorMessage: String? = null,
) {
    companion object {
        fun success(payload: JsonElement): ToolResult = ToolResult(ok = true, payload = payload)

        fun error(code: String, message: String, payload: JsonElement = JsonObject(emptyMap())): ToolResult =
            ToolResult(ok = false, payload = payload, errorCode = code, errorMessage = message)
    }
}

data class JobContext(
    val jobId: String,
    val assistantId: String,
    val conversationId: String? = null,
    val isTemporaryChat: Boolean = false,
    val journal: MemoryWriteJournal? = null,
    val nowMillis: Long = System.currentTimeMillis(),
)

sealed interface JobOutcome {
    data object Noop : JobOutcome

    data class Completed(
        val mutations: Int = 0,
        val summary: String = "",
    ) : JobOutcome

    data class Scheduled(
        val detail: String = "",
    ) : JobOutcome

    data class Deferred(
        val reason: String,
    ) : JobOutcome

    data class Failed(
        val error: String,
        val retryable: Boolean = true,
    ) : JobOutcome
}

data class TurnRef(
    val conversationId: String,
    val assistantId: String,
    val userMessageId: String? = null,
    val assistantMessageId: String? = null,
    val meaningfulMessageCount: Int = 0,
    val settledAtMillis: Long = System.currentTimeMillis(),
)

data class SessionRef(
    val conversationId: String,
    val assistantId: String,
    val startedAtMillis: Long = System.currentTimeMillis(),
)

data class MessageRange(
    val conversationId: String,
    val startIndex: Int,
    val endIndexExclusive: Int,
)

data class SleepWindow(
    val startedAtMillis: Long = System.currentTimeMillis(),
    val isCharging: Boolean = false,
    val isUnmeteredNetwork: Boolean = false,
)

enum class RetractReason {
    EDIT,
    REGENERATE,
    BRANCH_SWITCH,
    DELETE,
}

sealed interface AppEvent {
    data object AppStart : AppEvent
    data object AppHidden : AppEvent
    data class ConversationLeft(val conversationId: String) : AppEvent
}

data class InspectContext(
    val assistantId: String,
    val searchQuery: String = "",
)

@Serializable
data class InspectorItem(
    val id: String,
    val title: String = "",
    val content: String,
    val category: String = "",
    val timestampMillis: Long = 0L,
    val readOnly: Boolean = false,
    val metadata: JsonObject = JsonObject(emptyMap()),
)

@Serializable
sealed class InspectorView {
    abstract val id: String
    abstract val title: String

    @Serializable
    data class ListView(
        override val id: String,
        override val title: String,
        val items: List<InspectorItem> = emptyList(),
        val editable: Boolean = true,
    ) : InspectorView()

    @Serializable
    data class TimelineView(
        override val id: String,
        override val title: String,
        val items: List<InspectorItem> = emptyList(),
        val editable: Boolean = false,
    ) : InspectorView()

    @Serializable
    data class BlocksView(
        override val id: String,
        override val title: String,
        val blocks: List<BlockInspectItem> = emptyList(),
    ) : InspectorView()
}

@Serializable
data class BlockInspectItem(
    val label: String,
    val title: String,
    val value: String,
    val charLimit: Int,
    val entries: List<String> = emptyList(),
    val readOnly: Boolean = false,
)

sealed interface ManualEdit {
    data class Create(
        val category: String,
        val content: String,
        val metadata: JsonObject = JsonObject(emptyMap()),
    ) : ManualEdit

    data class Update(
        val itemId: String,
        val category: String,
        val content: String,
        val metadata: JsonObject = JsonObject(emptyMap()),
    ) : ManualEdit

    data class Delete(
        val itemId: String,
        val category: String,
    ) : ManualEdit
}

sealed interface EditResult {
    data class Success(
        val itemId: String,
        val journalEntryId: Long? = null,
        val summary: String = "",
    ) : EditResult

    data class Error(
        val code: String,
        val message: String,
    ) : EditResult
}

data class ExportContext(
    val assistantId: String,
    val nowMillis: Long = System.currentTimeMillis(),
)

@Serializable
data class CanonicalMemoryRecord(
    val kind: String,
    val id: String,
    val content: String,
    val timestampMillis: Long = 0L,
    val metadata: JsonObject = JsonObject(emptyMap()),
)

@Serializable
data class PackExport(
    val providerId: String,
    val records: List<CanonicalMemoryRecord>,
)

interface PackReader {
    val sourceProviderId: String
    suspend fun readRecords(): List<CanonicalMemoryRecord>
}

@Serializable
data class ImportPlan(
    val previewOnly: Boolean = false,
    val preserveSourceIds: Boolean = false,
)

@Serializable
data class ImportReport(
    val importedCount: Int = 0,
    val skippedCount: Int = 0,
    val warnings: List<String> = emptyList(),
)

@Serializable
data class MigrationReport(
    val from: SemVer,
    val to: SemVer,
    val migratedItems: Int = 0,
    val notes: List<String> = emptyList(),
)
