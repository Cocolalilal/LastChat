package me.rerere.rikkahub.ui.activity

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import me.rerere.rikkahub.RouteActivity
import me.rerere.rikkahub.service.assist.AssistScreenHolder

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
     * Opens the full Android assistant overlay directly. A launcher shortcut has no
     * trigger-time screenshot, so any leftover frame from a previous assist gesture is
     * cleared first - the overlay must not show or attach a stale screen.
     */
    private fun openAndroidAssistant() {
        AssistScreenHolder.clear()
        startActivity(
            Intent(this, AssistantOverlayActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
            }
        )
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
