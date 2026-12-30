package me.rerere.rikkahub.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings as AndroidSettings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.rerere.rikkahub.R
import me.rerere.rikkahub.RouteActivity
import org.koin.android.ext.android.inject
import kotlin.uuid.Uuid

/**
 * Gives already-running, user-started chat replies bounded process protection while minimized.
 * No recording, no wake lock, no extra model calls, and no automatic restart or action replay.
 */
class ChatReplyForegroundService : Service() {
    private val chatService: ChatService by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observing: Job? = null
    private var timeout: Job? = null
    private var lastStartId = 0
    private var displayed = emptyMap<Uuid, Job>()
    private var stopNonce = Uuid.random().toString()
    private var stopAction: PendingIntent? = null

    companion object {
        private const val CHANNEL = "active_chat_replies"
        private const val NOTIFICATION = 2050
        private const val STOP = "lastchat.chat.reply.STOP"
        private const val NONCE = "stop_nonce"

        /** Refuse protection without a visible user-controlled system notification. */
        internal fun notificationsVisible(context: Context): Boolean = try {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(
                CHANNEL, context.getString(R.string.background_reply_channel), NotificationManager.IMPORTANCE_LOW
            ))
            NotificationManagerCompat.from(context).areNotificationsEnabled() &&
                (manager.getNotificationChannel(CHANNEL)?.importance ?: NotificationManager.IMPORTANCE_NONE) != NotificationManager.IMPORTANCE_NONE
        } catch (_: Exception) { false }

        /** Only navigate to this app's notification controls after an explicit user tap. */
        internal fun openNotificationSettings(context: Context): Boolean {
            val appSettings = Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            // Global app permission must be granted before changing an individual channel.
            val channelSettings = Intent(AndroidSettings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                .putExtra(AndroidSettings.EXTRA_CHANNEL_ID, CHANNEL)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (NotificationManagerCompat.from(context).areNotificationsEnabled() &&
                runCatching { context.startActivity(channelSettings) }.isSuccess
            ) return true
            return runCatching { context.startActivity(appSettings) }.isSuccess
        }

        internal fun keepRunning(context: Context): Boolean = try {
            ContextCompat.startForegroundService(context, Intent(context, ChatReplyForegroundService::class.java))
            true
        } catch (_: Exception) { false } // App-owned stream still has its regular checkpoints.
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        if (intent?.action == STOP) {
            // No stale intent may cancel another run.
            if (intent.getStringExtra(NONCE) == stopNonce) {
                chatService.backgroundReplies.cancelDisplayed(displayed)
            }
            if (observing == null || chatService.backgroundReplies.active.value.isEmpty()) stopSelf(startId)
            return START_NOT_STICKY
        }

        // Start foreground promptly even when the reply completed before service dispatch.
        try {
            ServiceCompat.startForeground(
                this, NOTIFICATION, notification(chatService.backgroundReplies.active.value),
                if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0,
            )
        } catch (_: Exception) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (!notificationsVisible(this) || chatService.backgroundReplies.active.value.isEmpty()) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (observing == null) {
            val manager = getSystemService(NotificationManager::class.java)
            observing = scope.launch {
                chatService.backgroundReplies.active.collect { active ->
                    if (active.isEmpty() || !notificationsVisible(this@ChatReplyForegroundService)) {
                        stopSelf(lastStartId)
                    } else {
                        // Notification content contains no prompt, private reply, model key or tool data.
                        runCatching { manager.notify(NOTIFICATION, notification(active)) }
                    }
                }
            }
            timeout = scope.launch {
                delay(MAX_REPLY_PROTECTION_MS)
                stopSelf() // Leave the existing app-owned stream alone; never restart protection silently.
            }
        }
        return START_NOT_STICKY
    }

    private fun notification(active: Map<Uuid, Job>): Notification {
        if (displayed != active || stopAction == null) {
            stopAction?.cancel()
            displayed = active.toMap()
            stopNonce = Uuid.random().toString()
            stopAction = PendingIntent.getService(
                this, 0, Intent(this, ChatReplyForegroundService::class.java)
                    .setAction(STOP).setData(Uri.parse("lastchat:reply-stop/$stopNonce"))
                    .putExtra(NONCE, stopNonce),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }
        val stop = stopAction
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, RouteActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                active.keys.lastOrNull()?.let {
                    putExtra("conversationId", it.toString())
                    data = Uri.parse("lastchat:reply-open/$it")
                }
            }, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.background_reply_title))
            .setContentText(getString(R.string.background_reply_count, active.size))
            .setContentIntent(open)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setProgress(0, 0, true)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .addAction(0, getString(R.string.background_reply_stop), stop)
            .build()
    }

    override fun onTimeout(startId: Int, fgsType: Int) { stopSelf() }

    override fun onDestroy() {
        stopAction?.cancel()
        stopAction = null
        timeout?.cancel()
        scope.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
