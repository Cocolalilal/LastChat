package me.rerere.locallm

import android.app.Service
import android.content.Intent
import android.os.IBinder

/** Legacy class name only; service is not declared in the Lite manifest. */
class LocalModelDownloadService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
