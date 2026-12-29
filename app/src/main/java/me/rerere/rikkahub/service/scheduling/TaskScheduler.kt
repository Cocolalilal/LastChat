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
)

internal class TaskScheduler private constructor(private val app: Context) {
    companion object {
        @Volatile private var instance: TaskScheduler? = null
        fun get(context: Context): TaskScheduler = instance ?: synchronized(this) {
            instance ?: TaskScheduler(context.applicationContext).also { instance = it }
        }
        private fun workName(id: String) = "lastchat.user-task.$id"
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
                         prompt: String, due: Long, needsNetwork: Boolean) {
        require(TaskRules.validPrompt(prompt) && TaskRules.validTime(due, System.currentTimeMillis()))
        require(kind != TaskKind.CHAT || modelId != null)
        val task = UserTask(UUID.randomUUID().toString(), conversationId, modelId, kind, prompt.trim(), due, needsNetwork)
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
        try {
            enqueue(task)
        } catch (e: CancellationException) { throw e }
          catch (e: Exception) {
            move(task.id, TaskPhase.QUEUED, TaskPhase.FAILED, "Android could not queue this task.")
            throw e
        }
    }

    // Recover a process death in the short interval between saving the job and
    // enqueueing it. KEEP means ordinary re-entry never resets its timer.
    suspend fun reconcile(conversationId: String? = null) {
        all.first().filter { conversationId == null || it.conversationId == conversationId }.filter { it.phase == TaskPhase.QUEUED }.forEach { enqueue(it) }
    }

    private suspend fun enqueue(task: UserTask) {
        val wm = checkNotNull(app.workManagerOrNull()) { "Android scheduling is unavailable." }
        val request = OneTimeWorkRequestBuilder<UserTaskWorker>()
            .setInputData(workDataOf("id" to task.id))
            .setInitialDelay((task.due - System.currentTimeMillis()).coerceAtLeast(0L), TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().apply {
                if (task.kind == TaskKind.CHAT && task.needsNetwork) setRequiredNetworkType(NetworkType.CONNECTED)
            }.build()).build()
        wm.enqueueUniqueWork(workName(task.id), ExistingWorkPolicy.KEEP, request).await()
    }

    // All claims, results, foreground hand-offs and cancellations use a persisted
    // compare-and-set, so a late network response cannot revive a cancelled run.
    suspend fun move(id: String, expected: TaskPhase, to: TaskPhase, result: String = ""): Boolean {
        var changed = false
        store.edit { prefs ->
            val before = read(prefs[key])
            val old = before.firstOrNull { it.id == id } ?: return@edit
            if (old.phase != expected || !TaskRules.canMove(old.kind, old.phase, to)) return@edit
            prefs[key] = json.encodeToString(before.map {
                if (it.id == id) it.copy(phase = to, result = result.take(TaskRules.MAX_RESULT)) else it
            })
            changed = true
        }
        return changed
    }

    suspend fun cancel(id: String) {
        // The task might transition QUEUED -> RUNNING between peek and edit.
        while (true) {
            val phase = find(id)?.phase ?: return
            if (!TaskRules.cancellable(phase)) return
            if (move(id, phase, TaskPhase.CANCELLED)) break
        }
        app.workManagerOrNull()?.cancelUniqueWork(workName(id))?.await()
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
            if (TaskRules.cancellable(it.phase)) wm?.cancelUniqueWork(workName(it.id))?.await()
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
