package me.rerere.rikkahub.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import me.rerere.ai.core.MessageRole
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.R
import me.rerere.rikkahub.RouteActivity
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.datastore.getAssistantById
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.data.repository.MemoryRepository
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.uuid.Uuid

class ScheduledMessageWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {
    companion object {
        private const val TAG = "ScheduledMessageWorker"
    }

    private val settingsStore: SettingsStore by inject()
    private val conversationRepository: ConversationRepository by inject()
    private val memoryRepository: MemoryRepository by inject()
    private val providerManager: me.rerere.ai.provider.ProviderManager by inject()

    override suspend fun doWork(): Result {
        return try {
            val assistantIdStr = inputData.getString(ScheduledMessageWorkSpec.KEY_ASSISTANT_ID)
                ?: return Result.failure()
            val conversationIdStr = inputData.getString(ScheduledMessageWorkSpec.KEY_CONVERSATION_ID)
                ?: return Result.failure()
            val reason = inputData.getString(ScheduledMessageWorkSpec.KEY_REASON) ?: "No reason provided"
            val createdAtMillis = inputData.getLong(ScheduledMessageWorkSpec.KEY_CREATED_AT, 0L)
            val scheduledAtMillis = inputData.getLong(ScheduledMessageWorkSpec.KEY_SCHEDULED_AT, 0L)

            val assistantId = runCatching { Uuid.parse(assistantIdStr) }.getOrElse {
                me.rerere.common.android.Logging.log(TAG, "Invalid assistantId in scheduled work: $assistantIdStr")
                return Result.failure()
            }
            val conversationId = runCatching { Uuid.parse(conversationIdStr) }.getOrElse {
                me.rerere.common.android.Logging.log(TAG, "Invalid conversationId in scheduled work: $conversationIdStr")
                return Result.failure()
            }

            val latenessMillis = if (scheduledAtMillis > 0L) {
                (System.currentTimeMillis() - scheduledAtMillis).coerceAtLeast(0L)
            } else {
                0L
            }
            me.rerere.common.android.Logging.log(
                TAG,
                "Processing scheduled message attempt=${runAttemptCount + 1} createdAt=$createdAtMillis scheduledAt=$scheduledAtMillis latenessMs=$latenessMillis"
            )

            if (!canPost()) {
                me.rerere.common.android.Logging.log(TAG, "Notification permission or channel unavailable; no model call")
                return Result.failure()
            }
            val settings = settingsStore.settingsFlow.first()
            val assistant = settings.getAssistantById(assistantId) ?: return Result.failure()
            val conversation = conversationRepository.getConversationById(conversationId) ?: return Result.failure()

            // Prepare context
            val history = conversation.currentMessages.takeLast(10).joinToString("\n") { "${it.role}: ${it.toText()}" }
            
            // RAG Retrieval
            val lastUserMessage = conversation.currentMessages.lastOrNull { it.role == MessageRole.USER }?.toText() ?: ""
            val memories = if (assistant.enableMemory && lastUserMessage.isNotBlank() && assistant.ragLimit > 0) {
                val searchLimit = assistant.ragLimit.coerceIn(0, 50)
                memoryRepository.retrieveRelevantMemories(
                    assistantId = assistant.id.toString(),
                    query = lastUserMessage,
                    limit = searchLimit
                )
            } else {
                emptyList()
            }
            val memoryContext = memories.joinToString("\n") { "- ${it.content}" }

            val prompt = """
                You are ${assistant.name}.
                You scheduled a message to be sent to the user now.
                
                Reason for scheduling: "$reason"
                
                Recent Chat History:
                $history
                
                Relevant Memories:
                $memoryContext
                
                Generate the content of the notification message now.
                - Be natural and conversational.
                - Directly address the reason.
                - Keep it concise (under 2 sentences if possible) as it is a notification.
                - Do NOT include quotes or prefixes like "Notification:". Just the content.
            """.trimIndent()

            val modelId = assistant.chatModelId ?: settings.chatModelId
            val model = settings.findModelById(modelId) ?: return Result.failure()
            val provider = model.findProvider(settings.providers) ?: return Result.failure()
            val providerHandler = providerManager.getProviderByType(provider)

            val content = try {
                val result = providerHandler.generateText(
                    providerSetting = provider,
                    messages = listOf(UIMessage.user(prompt)),
                    params = TextGenerationParams(
                        model = model,
                        temperature = 0.7f,
                        thinkingBudget = settings.titleThinkingBudget
                    )
                )
                result.choices.firstOrNull()?.message?.toContentText()?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: run {
                        me.rerere.common.android.Logging.log(TAG, "Scheduled message produced no text")
                        return Result.failure()
                    }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                me.rerere.common.android.Logging.log(TAG, "Legacy scheduled model call failed; not issuing a duplicate request")
                return Result.failure()
            }

            if (sendNotification(assistant.name, content, conversationId)) Result.success() else Result.failure()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            me.rerere.common.android.Logging.log(TAG, "Legacy scheduled notification did not complete")
            Result.failure()
        }
    }

    private fun canPost(): Boolean {
        val manager = applicationContext.getSystemService(android.app.NotificationManager::class.java)
        manager.createNotificationChannel(android.app.NotificationChannel(
            "assistant_scheduled", "Scheduled Messages", android.app.NotificationManager.IMPORTANCE_DEFAULT))
        return androidx.core.app.NotificationManagerCompat.from(applicationContext).areNotificationsEnabled() &&
            manager.getNotificationChannel("assistant_scheduled")?.importance != android.app.NotificationManager.IMPORTANCE_NONE
    }

    private fun sendNotification(title: String, content: String, conversationId: Uuid): Boolean {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val channelId = "assistant_scheduled"
        val channel = android.app.NotificationChannel(
            channelId,
            "Scheduled Messages",
            android.app.NotificationManager.IMPORTANCE_DEFAULT
        )
        notificationManager.createNotificationChannel(channel)

        val intent = Intent(applicationContext, RouteActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("conversationId", conversationId.toString())
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            conversationId.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = androidx.core.app.NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(androidx.core.app.NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        if (canPost()) {
            notificationManager.notify(System.currentTimeMillis().toInt(), notification)
            return true
        }
        me.rerere.common.android.Logging.log(TAG, "POST_NOTIFICATIONS permission missing when posting scheduled message")
        return false
    }
}
