package me.rerere.rikkahub.navigation

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.ComponentActivity
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ForegroundAppLauncherTest {
    class Host : ComponentActivity() {
        val started = mutableListOf<Intent>()
        var rejection: RuntimeException? = null
        override fun startActivity(intent: Intent) {
            rejection?.let { throw it }
            started += intent
        }
        fun installLauncher(pkg: String): ComponentName {
            val component = ComponentName(pkg, "$pkg.MainActivity")
            val pm = shadowOf(packageManager)
            pm.addActivityIfNotPresent(component).exported = true
            pm.addIntentFilterForActivity(component, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
            return component
        }
    }

    @Test fun reportedPromptsDispatchOnlyTheInstalledAppLauncher() {
        val controller = Robolectric.buildActivity(Host::class.java).setup()
        val host = controller.get()
        val youtube = host.installLauncher("com.google.android.youtube")
        val photos = host.installLauncher("com.google.android.apps.photos")
        listOf("youtub open karo" to youtube, "photo chalao" to photos).forEach { (prompt, component) ->
            val target = DirectAppCommand.parse(prompt)!!
            assertEquals(DirectAppLaunchResult.DISPATCHED, ForegroundAppLauncher.open(host, target) { fail() })
            val intent = host.started.last()
            assertEquals(Intent.ACTION_MAIN, intent.action)
            assertEquals(component, intent.component)
            assertNull(intent.data)
            assertNull(intent.extras)
        }
        controller.pause().stop().destroy()
    }

    @Test fun absentYouTubeDoesNotSilentlyOpenAWebsiteOrAnotherApp() {
        val controller = Robolectric.buildActivity(Host::class.java).setup()
        val host = controller.get()
        assertEquals(DirectAppLaunchResult.UNAVAILABLE, ForegroundAppLauncher.open(host, DirectAppTarget.YOUTUBE) { fail() })
        assertTrue(host.started.isEmpty())
        controller.pause().stop().destroy()
    }

    @Test fun unavailableGalleryOffersLocalSystemPickerAndHandlesCancelOrDenialHonestly() {
        val controller = Robolectric.buildActivity(Host::class.java).setup()
        val host = controller.get().apply { rejection = ActivityNotFoundException() }
        var picked = 0
        assertEquals(DirectAppLaunchResult.PICKER, ForegroundAppLauncher.open(host, DirectAppTarget.PHOTOS) { picked++ })
        assertEquals(1, picked)
        assertEquals(DirectAppLaunchResult.DENIED, ForegroundAppLauncher.open(host, DirectAppTarget.PHOTOS) { throw SecurityException() })
        assertEquals(DirectAppLaunchResult.UNAVAILABLE, ForegroundAppLauncher.open(host, DirectAppTarget.PHOTOS) { throw ActivityNotFoundException() })
        controller.pause().stop().destroy()
    }

    @Test fun deniedOrBackgroundLaunchNeverReportsSuccess() {
        val controller = Robolectric.buildActivity(Host::class.java).setup()
        val host = controller.get()
        host.installLauncher("com.google.android.youtube")
        host.rejection = SecurityException()
        assertEquals(DirectAppLaunchResult.DENIED, ForegroundAppLauncher.open(host, DirectAppTarget.YOUTUBE) { fail() })
        host.rejection = null
        controller.pause().stop()
        assertEquals(DirectAppLaunchResult.NOT_FOREGROUND, ForegroundAppLauncher.open(host, DirectAppTarget.YOUTUBE) { fail() })
        assertEquals(DirectAppLaunchResult.NOT_FOREGROUND, ForegroundAppLauncher.open(null, DirectAppTarget.YOUTUBE) { fail() })
        assertTrue(host.started.isEmpty())
        controller.destroy()
    }
}
