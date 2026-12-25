package me.rerere.rikkahub.ui.activity

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import me.rerere.rikkahub.RouteActivity
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.service.assist.AssistScreenHolder
import me.rerere.rikkahub.service.assist.LastChatAccessibilityService
import org.koin.core.context.GlobalContext

/**
 * Invisible trampoline behind every launcher shortcut.
 *
 * Static shortcuts (res/xml/shortcuts.xml) cannot carry extras, so each action is encoded
 * in the intent action string. Dynamic shortcuts (AppShortcutManager) use the exact same
 * action strings, which keeps the manifest set and the dynamic set in sync - a dynamic
 * shortcut with the same ID replaces the manifest one, so launchers show one entry per
 * action while APK-parsing pickers (Sensu) still find the full static list.
 *
 * Translucent + noHistory + excludeFromRecents + taskAffinity="" in the manifest, and
 * finish() runs before any work is dispatched, so the trampoline never paints a window.
 */
class ShortcutActionActivity : Activity() {

    companion object {
        const val ACTION_ASK_LASTCHAT = "me.rerere.rikkahub.action.ASK_LASTCHAT"
        const val ACTION_ANDROID_ASSISTANT = "me.rerere.rikkahub.action.ANDROID_ASSISTANT"
        const val ACTION_NEW_CHAT = "me.rerere.rikkahub.action.NEW_CHAT"
        const val ACTION_OPEN_STUDIO = "me.rerere.rikkahub.action.OPEN_STUDIO"
        const val ACTION_OPEN_LIBRARY = "me.rerere.rikkahub.action.OPEN_LIBRARY"

        // Time for the invisible trampoline window to leave the screen before the shutter
        // fires, and the upper bound the overlay waits for the capture.
        private const val CAPTURE_SETTLE_MS = 200L
        private const val CAPTURE_TIMEOUT_MS = 1800L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)

        val action = intent?.action

        // Get out of the way before dispatching anything: no animation, no dim, no
        // starting-window preview left behind in the task stack.
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)

        when (action) {
            ACTION_ASK_LASTCHAT -> openAskLastChat()
            ACTION_ANDROID_ASSISTANT -> openAndroidAssistant()
            ACTION_NEW_CHAT -> openRoute(
                Intent(this, RouteActivity::class.java)
                    .putExtra(RouteActivity.EXTRA_NEW_CHAT, true)
            )
            ACTION_OPEN_STUDIO -> openRoute(
                Intent(this, RouteActivity::class.java)
                    .putExtra(RouteActivity.EXTRA_OPEN_STUDIO, true)
            )
            ACTION_OPEN_LIBRARY -> openRoute(
                Intent(this, RouteActivity::class.java)
                    .putExtra(RouteActivity.EXTRA_OPEN_LIBRARY, true)
            )
            else -> openRoute(Intent(this, RouteActivity::class.java))
        }
    }

    /**
     * Opens the Ask LastChat quick sheet. TextSelectionActivity reads the clipboard once it
     * has window focus (something this invisible trampoline never gets) and pre-fills the
     * sheet when there is text; otherwise the sheet opens empty for a typed question.
     */
    private fun openAskLastChat() {
        startActivity(
            Intent(this, TextSelectionActivity::class.java).apply {
                action = ACTION_ASK_LASTCHAT
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    /**
     * Opens the full Android assistant overlay directly.
     *
     * When "Attach current screen" is on and the optional accessibility service is
     * connected, the display is captured right here (200ms settle so our invisible
     * window is gone) and stored in [AssistScreenHolder] before the overlay starts -
     * exactly the frame the assist gesture would have handed over. Otherwise any
     * leftover frame from a previous summon is cleared so the overlay never shows or
     * attaches a stale screen.
     */
    private fun openAndroidAssistant() {
        val attachScreenshot = runCatching {
            GlobalContext.get().get<SettingsStore>().settingsFlow.value
                .assistantOverlayConfig.attachScreenshot
        }.getOrDefault(true)
        val service = LastChatAccessibilityService.instance
        if (attachScreenshot && service != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val handler = Handler(Looper.getMainLooper())
            var launched = false
            val launch: (Bitmap?) -> Unit = { bitmap ->
                if (!launched) {
                    launched = true
                    if (bitmap != null) AssistScreenHolder.store(bitmap) else AssistScreenHolder.clear()
                    startOverlayActivity()
                }
            }
            handler.postDelayed({ launch(null) }, CAPTURE_TIMEOUT_MS)
            handler.postDelayed({ service.captureScreen { bitmap -> launch(bitmap) } }, CAPTURE_SETTLE_MS)
        } else {
            AssistScreenHolder.clear()
            startOverlayActivity()
        }
    }

    private fun startOverlayActivity() {
        runCatching {
            applicationContext.startActivity(
                Intent(applicationContext, AssistantOverlayActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
                }
            )
        }
    }

    private fun openRoute(intent: Intent) {
        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        startActivity(intent)
    }
}
