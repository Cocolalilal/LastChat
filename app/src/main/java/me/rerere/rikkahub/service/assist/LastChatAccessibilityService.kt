package me.rerere.rikkahub.service.assist

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.Display
import android.view.accessibility.AccessibilityEvent

/**
 * Minimal accessibility service used for ONE thing: taking a display screenshot when the
 * Android Assistant launcher shortcut opens the overlay (takeScreenshot API, Android 11+).
 *
 * The assist-gesture path gets its screenshot from the system in
 * [LastChatVoiceInteractionSession.onHandleScreenshot], so this service is only needed for
 * the shortcut path. It is disabled by default; the Digital Assistant settings row
 * deep-links to the system toggle.
 */
class LastChatAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    /**
     * Captures the current display as an ARGB bitmap. The callback runs on the main thread.
     * Returns null on API < 30 or when the capture fails.
     */
    fun captureScreen(onResult: (Bitmap?) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            onResult(null)
            return
        }
        try {
            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(screenshot: ScreenshotResult) {
                        val hardwareBuffer = screenshot.hardwareBuffer
                        val bitmap = runCatching {
                            Bitmap.wrapHardwareBuffer(hardwareBuffer, screenshot.colorSpace)
                                ?.copy(Bitmap.Config.ARGB_8888, false)
                        }.getOrNull()
                        runCatching { hardwareBuffer.close() }
                        onResult(bitmap)
                    }

                    override fun onFailure(errorCode: Int) {
                        Log.w(TAG, "takeScreenshot failed: $errorCode")
                        onResult(null)
                    }
                },
            )
        } catch (t: Throwable) {
            Log.w(TAG, "takeScreenshot threw", t)
            onResult(null)
        }
    }

    companion object {
        private const val TAG = "LastChatA11y"

        @Volatile
        var instance: LastChatAccessibilityService? = null
            private set

        fun componentName(context: Context): ComponentName =
            ComponentName(context.packageName, LastChatAccessibilityService::class.java.name)

        fun isEnabled(context: Context): Boolean {
            if (instance != null) return true
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            val expected = componentName(context)
            return enabled.split(':').any { entry ->
                val cn = ComponentName.unflattenFromString(entry.trim()) ?: return@any false
                cn.packageName == expected.packageName && cn.className == expected.className
            }
        }
    }
}
