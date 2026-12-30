package me.rerere.rikkahub.service.scheduling

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.R
import me.rerere.rikkahub.RouteActivity
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.repository.ConversationRepository
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.uuid.Uuid

/** Text-only work. There is intentionally no accessibility, projection, tool, or upload runner here. */
class UserTaskWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params), KoinComponent {
    private val settings: SettingsStore by inject()
    private val providers: ProviderManager by inject()
    private val conversations: ConversationRepository by inject()

    override suspend fun doWork(): Result {
        val id = inputData.getString("id") ?: return Result.failure()
        val store = TaskScheduler.get(applicationContext)
        val task = store.find(id) ?: return Result.success()
        // Older installed work uses generation zero. An edited, paused, or resumed job invalidates it.
        val revision = inputData.getLong("revision", 0L)
        if (!TaskRules.currentGeneration(task.revision, revision)) {
            // A process may have died after committing the next date but before
            // WorkManager accepted it. Repair only the current queued revision.
            return try { store.reconcileTask(id); Result.success() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { if (runAttemptCount < 2) Result.retry() else Result.failure() }
        }
        when (task.phase) {
            TaskPhase.RUNNING -> {
                // Process died during an in-flight provider call. Don't charge the user twice.
                store.move(id, TaskPhase.RUNNING, TaskPhase.FAILED,
                    "The run was interrupted. It was not sent to the model again.", revision)
                return Result.failure()
            }
            TaskPhase.QUEUED -> Unit
            else -> return Result.success() // Already cancelled, completed, or handed off.
        }
        if (System.currentTimeMillis() < task.due) return Result.retry()
        val conversationId = runCatching { Uuid.parse(task.conversationId) }.getOrNull()
        if (conversationId == null || !conversations.hasSavedTaskConversation(conversationId)) {
            store.move(id, TaskPhase.QUEUED, TaskPhase.CANCELLED, revision = revision)
            return Result.success()
        }
        if (task.kind == TaskKind.PHONE_OR_SCREEN) {
            if (store.move(id, TaskPhase.QUEUED, TaskPhase.AWAITING_USER, revision = revision)) notifyQuietly(task)
            return Result.success()
        }
        if (!store.move(id, TaskPhase.QUEUED, TaskPhase.RUNNING, revision = revision)) return Result.success()
        return try {
            val answer = withTimeout(120_000) {
                val snapshot = settings.settingsFlow.first()
                val model = task.modelId?.let { snapshot.findModelById(Uuid.parse(it)) }
                    ?: error("Model no longer configured")
                val source = model.findProvider(snapshot.providers) ?: error("Provider unavailable")
                val provider = providers.getProviderByType(source)
                // Only the prompt explicitly entered is sent. Never attach chat history,
                // camera, files, tools, hidden prompts or credentials from another provider.
                val response = provider.generateText(
                    providerSetting = source,
                    messages = listOf(UIMessage.user(task.prompt)),
                    params = TextGenerationParams(model = model),
                )
                response.choices.firstOrNull()?.message?.toContentText()?.trim()
                    ?.takeIf { it.isNotBlank() } ?: error("Empty model reply")
            }
            if (store.complete(task, answer)) notifyQuietly(task)
            Result.success()
        } catch (_: TimeoutCancellationException) {
            store.move(id, TaskPhase.RUNNING, TaskPhase.FAILED, "The model did not finish in time. No automatic retry.", revision)
            Result.failure()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Network/provider errors may contain sensitive details. Do not write them to notifications or logs.
            store.move(id, TaskPhase.RUNNING, TaskPhase.FAILED,
                "Could not get an answer. Check your model, connection, and provider quota before retrying.", revision)
            Result.failure()
        }
    }

    private fun notifyQuietly(task: UserTask) {
        // The durable in-app result exists even when notification permission/channel is denied.
        try {
            val context = applicationContext
            val manager = context.getSystemService(NotificationManager::class.java)
            val channelId = "user_scheduled_tasks"
            manager.createNotificationChannel(NotificationChannel(
                channelId, context.getString(R.string.task_scheduler_title), NotificationManager.IMPORTANCE_DEFAULT))
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled() ||
                manager.getNotificationChannel(channelId)?.importance == NotificationManager.IMPORTANCE_NONE) return
            val intent = Intent(context, RouteActivity::class.java)
                .setAction("me.rerere.rikkahub.SCHEDULED_TASK." + task.id)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra("conversationId", task.conversationId)
            val pending = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val notice = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(context.getString(R.string.task_scheduler_title))
                .setContentText(context.getString(if (task.kind == TaskKind.CHAT)
                    R.string.task_scheduler_notification_ready else R.string.task_scheduler_notification_review))
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setAutoCancel(true).setContentIntent(pending).build()
            manager.notify(task.id, 0, notice)
        } catch (_: SecurityException) {
            // Notifications are optional. Do not run the model again just to retry showing an alert.
        }
    }
}
