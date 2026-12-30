package me.rerere.rikkahub.service.scheduling

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.await
import androidx.work.workDataOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import me.rerere.rikkahub.service.workManagerOrNull
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
internal data class UserTask(
    val id: String,
    val conversationId: String,
    val modelId: String?,
    val kind: TaskKind,
    val prompt: String,
    val due: Long,
    val needsNetwork: Boolean,
    val phase: TaskPhase = TaskPhase.QUEUED,
    val result: String = "",
    val interval: RepeatInterval = RepeatInterval.ONCE,
    val zoneId: String? = null,
    val anchorLocal: String? = null,
    val revision: Long = 0L,
    val lastCompletedDue: Long? = null,
    val lastAnswer: String = "",
) {
    fun nextDue(now: Long, completed: Boolean): Long? {
        val anchor = anchorLocal?.let(LocalDateTime::parse) ?: return null
        val zone = zoneId?.let(ZoneId::of) ?: return null
        return TaskRules.nextOccurrence(anchor, zone, interval, now, if (completed) due else lastCompletedDue)
    }
}

internal class TaskScheduler private constructor(private val app: Context) {
    companion object {
        @Volatile private var instance: TaskScheduler? = null
        fun get(context: Context): TaskScheduler = instance ?: synchronized(this) {
            instance ?: TaskScheduler(context.applicationContext).also { instance = it }
        }
        internal fun workName(id: String, revision: Long) =
            "lastchat.user-task.$id" + if (revision == 0L) "" else ".$revision"
    }

    // Never put a prompt or response in WorkManager data, tags, logs or lock-screen alerts.
    // noBackupFilesDir also prevents restored jobs from running on a different phone.
    private val store = PreferenceDataStoreFactory.create {
        File(app.noBackupFilesDir, "user_tasks.preferences_pb")
    }
    private val key = stringPreferencesKey("records_v1")
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(raw: String?): List<UserTask> =
        raw?.let { json.decodeFromString<List<UserTask>>(it) } ?: emptyList()
    private val all: Flow<List<UserTask>> = store.data.map { read(it[key]) }
    fun tasks(conversationId: String) = all.map { list ->
        list.filter { it.conversationId == conversationId }.sortedByDescending { it.due }
    }
    suspend fun find(id: String) = all.first().firstOrNull { it.id == id }

    suspend fun schedule(conversationId: String, modelId: String?, kind: TaskKind,
                         prompt: String, due: Long, needsNetwork: Boolean,
                         interval: RepeatInterval = RepeatInterval.ONCE, zone: ZoneId = ZoneId.systemDefault()) {
        require(TaskRules.validPrompt(prompt) && TaskRules.validTime(due, System.currentTimeMillis()))
        require(kind != TaskKind.CHAT || modelId != null)
        val task = UserTask(UUID.randomUUID().toString(), conversationId, modelId, kind, prompt.trim(), due, needsNetwork,
            interval = interval, zoneId = zone.id, anchorLocal = Instant.ofEpochMilli(due).atZone(zone).toLocalDateTime().toString())
        store.edit { prefs ->
            val existing = read(prefs[key])
            // Bound finished answers globally, not just per chat. Never prune an outstanding consent.
            val old = existing.filter { TaskRules.cancellable(it.phase) } +
                existing.filterNot { TaskRules.cancellable(it.phase) }.takeLast(64)
            check(old.count { it.conversationId == conversationId } < TaskRules.MAX_PER_CHAT) {
                "Remove a finished task before scheduling another in this chat."
            }
            check(old.count { TaskRules.cancellable(it.phase) } < TaskRules.MAX_ACTIVE) {
                "There are too many queued tasks. Cancel or finish some first."
            }
            prefs[key] = json.encodeToString(old + task)
        }
        enqueueOrFail(task)
    }

    // Recover a process death in the short interval between saving the job and
    // enqueueing it. KEEP means ordinary re-entry never resets its timer.
    suspend fun reconcile(conversationId: String? = null) {
        all.first().filter { conversationId == null || it.conversationId == conversationId }.filter { it.phase == TaskPhase.QUEUED }.forEach { enqueue(it) }
    }

    suspend fun reconcileTask(id: String) {
        find(id)?.takeIf { it.phase == TaskPhase.QUEUED }?.let { enqueue(it) }
    }

    private suspend fun enqueue(task: UserTask) {
        val wm = checkNotNull(app.workManagerOrNull()) { "Android scheduling is unavailable." }
        val request = OneTimeWorkRequestBuilder<UserTaskWorker>()
            .setInputData(workDataOf("id" to task.id, "revision" to task.revision))
            .setInitialDelay((task.due - System.currentTimeMillis()).coerceAtLeast(0L), TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().apply {
                if (task.kind == TaskKind.CHAT && task.needsNetwork) setRequiredNetworkType(NetworkType.CONNECTED)
            }.build()).build()
        wm.enqueueUniqueWork(workName(task.id, task.revision), ExistingWorkPolicy.KEEP, request).await()
    }

    private suspend fun enqueueOrFail(task: UserTask) {
        try { enqueue(task) }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            move(task.id, TaskPhase.QUEUED, TaskPhase.FAILED, "Android could not queue this task.", task.revision)
            throw e
        }
    }

    // All claims, results, foreground hand-offs and cancellations use a persisted
    // compare-and-set, so a late network response cannot revive a cancelled run.
    suspend fun move(id: String, expected: TaskPhase, to: TaskPhase, result: String = "", revision: Long = 0L): Boolean {
        var changed = false
        store.edit { prefs ->
            val before = read(prefs[key])
            val old = before.firstOrNull { it.id == id } ?: return@edit
            if (!TaskRules.currentGeneration(old.revision, revision) || old.phase != expected || !TaskRules.canMove(old.kind, old.phase, to)) return@edit
            prefs[key] = json.encodeToString(before.map {
                if (it.id == id) it.copy(phase = to, result = result.take(TaskRules.MAX_RESULT)) else it
            })
            changed = true
        }
        return changed
    }

    /** Complete exactly one generation. The result and next date are committed atomically. */
    suspend fun complete(task: UserTask, answer: String = ""): Boolean {
        var changed = false
        var next: UserTask? = null
        store.edit { prefs ->
            val before = read(prefs[key])
            val old = before.firstOrNull { it.id == task.id && TaskRules.currentGeneration(it.revision, task.revision) } ?: return@edit
            val from = if (old.kind == TaskKind.CHAT) TaskPhase.RUNNING else TaskPhase.AWAITING_USER
            val done = if (old.kind == TaskKind.CHAT) TaskPhase.READY else TaskPhase.OPENED
            if (old.phase != from) return@edit
            val completed = old.copy(phase = done, result = answer.take(TaskRules.MAX_RESULT),
                lastCompletedDue = old.due, lastAnswer = answer.take(TaskRules.MAX_RESULT))
            val future = old.nextDue(System.currentTimeMillis(), completed = true)
            val updated = if (future != null) completed.copy(phase = TaskPhase.QUEUED, result = "",
                due = future, revision = old.revision + 1).also { next = it } else completed
            prefs[key] = json.encodeToString(before.map { if (it.id == old.id) updated else it })
            changed = true
        }
        // Unique generation names prevent KEEP from dropping the next run while this one exits.
        // Startup reconciliation recovers a process death between the atomic write and enqueue.
        next?.let {
            try { enqueueOrFail(it) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { /* The saved task reports failure, but its previous answer is retained. */ }
        }
        return changed
    }

    suspend fun pause(task: UserTask): Boolean = replace(task, TaskRules::pausable) {
        it.copy(phase = TaskPhase.PAUSED, revision = it.revision + 1)
    }

    suspend fun resume(task: UserTask): Boolean = replace(task, { it == TaskPhase.PAUSED || it == TaskPhase.FAILED }) {
        val now = System.currentTimeMillis()
        val future = it.due.takeIf { due -> due > now } ?: it.nextDue(now, completed = false)
            ?: error("Choose a new time for this task.")
        it.copy(phase = TaskPhase.QUEUED, due = future, result = "", revision = it.revision + 1)
    }

    suspend fun update(task: UserTask, prompt: String, due: Long, interval: RepeatInterval, zone: ZoneId): Boolean =
        replace(task, TaskRules::editable) {
            require(TaskRules.validPrompt(prompt) && TaskRules.validTime(due, System.currentTimeMillis()))
            it.copy(prompt = prompt.trim(), due = due, interval = interval, zoneId = zone.id,
                anchorLocal = Instant.ofEpochMilli(due).atZone(zone).toLocalDateTime().toString(),
                phase = TaskPhase.QUEUED, result = "", revision = it.revision + 1, lastCompletedDue = null)
        }

    private suspend fun replace(task: UserTask, permitted: (TaskPhase) -> Boolean,
                                transform: (UserTask) -> UserTask): Boolean {
        var updated: UserTask? = null
        store.edit { prefs ->
            val list = read(prefs[key])
            val current = list.firstOrNull { it.id == task.id && TaskRules.currentGeneration(it.revision, task.revision) } ?: return@edit
            if (!permitted(current.phase)) return@edit
            if (!TaskRules.cancellable(current.phase)) {
                check(list.count { TaskRules.cancellable(it.phase) } < TaskRules.MAX_ACTIVE) { "Queue full" }
            }
            updated = transform(current)
            prefs[key] = json.encodeToString(list.map { if (it.id == current.id) checkNotNull(updated) else it })
        }
        val next = updated ?: return false
        // Even if cancellation of the old WorkManager row fails, its generation
        // became obsolete atomically; do not leave the new one stranded.
        try { app.workManagerOrNull()?.cancelUniqueWork(workName(task.id, task.revision))?.await() }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { /* Stale work cannot claim this generation. */ }
        app.getSystemService(android.app.NotificationManager::class.java)?.cancel(task.id, 0)
        if (next.phase == TaskPhase.QUEUED) enqueueOrFail(next)
        return true
    }

    suspend fun cancel(id: String) {
        // The task might transition QUEUED -> RUNNING between peek and edit.
        while (true) {
            val task = find(id) ?: return
            if (!TaskRules.cancellable(task.phase)) return
            if (move(id, task.phase, TaskPhase.CANCELLED, revision = task.revision)) {
                app.workManagerOrNull()?.cancelUniqueWork(workName(id, task.revision))?.await()
                app.getSystemService(android.app.NotificationManager::class.java)?.cancel(id, 0)
                break
            }
        }
    }

    suspend fun purgeConversation(conversationId: String) {
        var removed = emptyList<UserTask>()
        store.edit { prefs ->
            val all = read(prefs[key])
            removed = all.filter { it.conversationId == conversationId }
            if (removed.isNotEmpty()) prefs[key] = json.encodeToString(all - removed.toSet())
        }
        // Deletion already prevents a late worker from saving or reissuing any result.
        val wm = app.workManagerOrNull()
        val nm = app.getSystemService(android.app.NotificationManager::class.java)
        removed.forEach {
            nm.cancel(it.id, 0)
            if (TaskRules.cancellable(it.phase)) wm?.cancelUniqueWork(workName(it.id, it.revision))?.await()
        }
    }

    suspend fun forget(id: String) {
        store.edit { prefs ->
            prefs[key] = json.encodeToString(read(prefs[key]).filterNot {
                it.id == id && !TaskRules.cancellable(it.phase)
            })
        }
    }
}
