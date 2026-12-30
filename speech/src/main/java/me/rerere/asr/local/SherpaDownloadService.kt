package me.rerere.asr.local

import android.app.Service
import android.content.Intent
import android.os.IBinder

/** No manifest registration. A stale internal start still stops without any work. */
class SherpaDownloadService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        stopSelf(startId)
        return START_NOT_STICKY
    }
    companion object { const val CHANNEL_ID = "local_model_download" }
}
