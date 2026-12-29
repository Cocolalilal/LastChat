package me.rerere.rikkahub.service.nvidia

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.rerere.rikkahub.R
import org.koin.android.ext.android.inject

/** Keeps only an explicitly started test alive when its dialog or Activity is no longer visible. */
class NvidiaProbeForegroundService : Service() {
    private val health: NvidiaModelHealthService by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var active: Pair<String, Long>? = null
    private var activeLock: PowerManager.WakeLock? = null
    private var observing: kotlinx.coroutines.Job? = null

    companion object {
        private const val CHANNEL = "nvidia_model_tests"
        private const val NOTIFICATION = 2049
        private const val EXTRA_SCAN = "scan_id"
        private const val EXTRA_RUN = "run_id"
        private const val ACTION_STOP = "lastchat.nvidia.health.STOP"

        /** No credentials in intent extras; a blocked start falls back to the app-owned scan. */
        fun keepRunning(context: Context, id: String, runId: Long): Boolean = try {
            ContextCompat.startForegroundService(context, Intent(context, NvidiaProbeForegroundService::class.java)
                .putExtra(EXTRA_SCAN, id).putExtra(EXTRA_RUN, runId))
            true
        } catch (_: Exception) { false }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getStringExtra(EXTRA_SCAN)
        val runId = intent?.getLongExtra(EXTRA_RUN, -1L) ?: -1L
        if (intent?.action == ACTION_STOP) {
            if (id != null && runId > 0) health.cancel(id, runId)
            if (active == (id to runId)) stopSelf(startId)
            return START_NOT_STICKY
        }
        val key = (id ?: "") to runId
        if (active == key && observing?.isActive == true) return START_NOT_STICKY
        // A delayed start command must not replace the notification of a newer run.
        if (active != null && health.scans.value[key.first]?.runId != key.second) return START_NOT_STICKY
        observing?.cancel()
        releaseLock()
        val state = health.scans.value[key.first]
        val notifications = getSystemService(NotificationManager::class.java)
        notifications.createNotificationChannel(NotificationChannel(CHANNEL, "NVIDIA model tests", NotificationManager.IMPORTANCE_LOW))
        try {
            ServiceCompat.startForeground(this, NOTIFICATION, notification(key.first,
                state?.takeIf { it.runId == runId } ?: ProbeScan<Unit>(runId = runId)),
                if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0)
        } catch (_: Exception) {
            active = null
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (id == null || state == null || state.runId != runId || !state.running) {
            active = null
            stopSelf(startId)
            return START_NOT_STICKY
        }
        active = key
        health.foreground.value = key
        try {
            activeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "lastchat:nvidia-probe")
                .apply { setReferenceCounted(false); acquire(60L * 60 * 1000) }
        } catch (_: Exception) { activeLock = null }
        observing = scope.launch {
            health.scans.first { states ->
                val scan = states[id]
                if (scan == null || scan.runId != runId || !scan.running) true
                else {
                    try { notifications.notify(NOTIFICATION, notification(id, scan)) } catch (_: Exception) {}
                    false
                }
            }
            if (active == key) {
                active = null
                if (health.foreground.value == key) health.foreground.value = null
                releaseLock()
            }
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private fun releaseLock() {
        activeLock?.let { if (it.isHeld) it.release() }
        activeLock = null
    }

    private fun notification(id: String, scan: ProbeScan<*>): Notification {
        val stop = PendingIntent.getService(this, 0, Intent(this, NvidiaProbeForegroundService::class.java)
            .setAction(ACTION_STOP).setData(android.net.Uri.parse("lastchat:nvidia-health/${scan.runId}"))
            .putExtra(EXTRA_SCAN, id).putExtra(EXTRA_RUN, scan.runId), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Testing NVIDIA models")
            .setContentText(if (scan.discovering) "Discovering models…" else "${scan.completed} / ${scan.rows.size} tested")
            .setProgress(scan.rows.size, scan.completed, scan.discovering)
            .setOngoing(true).setOnlyAlertOnce(true)
            .addAction(0, "Stop", stop)
            .build()
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        active?.let { health.cancel(it.first, it.second) }
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        val key = active
        if (key != null) health.cancel(key.first, key.second)
        if (health.foreground.value == key) health.foreground.value = null
        active = null
        releaseLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
