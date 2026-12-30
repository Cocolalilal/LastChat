package me.rerere.rikkahub.navigation

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import me.rerere.rikkahub.R

/** Local-only action result; never includes the chosen photo, account data or an app intent. */
internal enum class DirectAppLaunchResult {
    DISPATCHED, PICKER, UNAVAILABLE, DENIED, NOT_FOREGROUND;

    fun message(context: Context, target: DirectAppTarget): String = when (this) {
        DISPATCHED -> context.getString(R.string.direct_app_opening, target.title)
        PICKER -> context.getString(R.string.direct_app_photo_picker)
        UNAVAILABLE -> if (target == DirectAppTarget.YOUTUBE) context.getString(R.string.direct_app_no_youtube)
            else context.getString(R.string.direct_app_unavailable, target.title)
        DENIED -> context.getString(R.string.direct_app_denied, target.title)
        NOT_FOREGROUND -> context.getString(R.string.direct_app_foreground_required)
    }
}

internal object ForegroundAppLauncher {
    /** Invoked synchronously, only from the foreground composer's explicit Send gesture. */
    fun open(activity: Activity?, target: DirectAppTarget, openPhotoPicker: () -> Unit): DirectAppLaunchResult {
        if (activity == null || activity.isFinishing || activity.isDestroyed ||
            (activity as? LifecycleOwner)?.lifecycle?.currentState != Lifecycle.State.RESUMED
        ) return DirectAppLaunchResult.NOT_FOREGROUND

        val manager = activity.packageManager
        try {
            for (pkg in target.packages) {
                // Launcher entry only. No views of private data, recipient, URL, flags or arbitrary extras.
                val intent = manager.getLaunchIntentForPackage(pkg) ?: continue
                if (intent.component?.packageName != pkg) continue
                try {
                    activity.startActivity(intent)
                    return DirectAppLaunchResult.DISPATCHED
                } catch (_: ActivityNotFoundException) {
                    // It may have been disabled/uninstalled since the lookup.
                }
            }
            if (target.isGallery) {
                // OEM galleries need not use one of the package names above.
                try {
                    activity.startActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY))
                    return DirectAppLaunchResult.DISPATCHED
                } catch (_: ActivityNotFoundException) { /* Use Android's local, user-controlled picker. */ }
                openPhotoPicker()
                return DirectAppLaunchResult.PICKER
            }
            return DirectAppLaunchResult.UNAVAILABLE
        } catch (_: SecurityException) {
            return DirectAppLaunchResult.DENIED
        } catch (_: ActivityNotFoundException) {
            return DirectAppLaunchResult.UNAVAILABLE
        } catch (_: IllegalStateException) {
            return DirectAppLaunchResult.NOT_FOREGROUND
        }
    }
}
