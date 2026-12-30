package me.rerere.rikkahub.weather

import android.app.Application
import android.content.Context
import com.ramagro.ai.FarmPublicMapConsent
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class FarmPublicMapConsentTest {
    @Test fun weatherConsentDoesNotEnablePublicMapButExplicitChoicePersists() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("ramagro_public_map", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("lastchat_weather_v1", Context.MODE_PRIVATE).edit()
            .putString("selected", "{\"latitude\":27.65,\"longitude\":75.15}").commit()
        assertFalse(FarmPublicMapConsent.enabled(context))
        FarmPublicMapConsent.setEnabled(context, true)
        assertTrue(FarmPublicMapConsent.enabled(context))
        FarmPublicMapConsent.setEnabled(context, false)
        assertFalse(FarmPublicMapConsent.enabled(context))
    }
}
