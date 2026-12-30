package me.rerere.rikkahub.navigation

import android.content.Context
import android.content.Intent
import com.ramagro.ai.FarmChatDestination
import com.ramagro.ai.FarmToolsActivity
import com.ramagro.ai.FarmHostSetup
import androidx.compose.ui.platform.LocalContext
import android.net.Uri
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.navigation.NavHostController
import me.rerere.ai.provider.isNvidiaNim
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.Settings

/** Set only by the main app navigation host. Previews/overlays never dispatch these as external links. */
internal val LocalOpenChatSetting = staticCompositionLocalOf<((SettingsShortcut) -> Unit)?> { null }

@Composable
internal fun rememberChatSettingsUriHandler(): UriHandler {
    val delegate = LocalUriHandler.current
    val open = LocalOpenChatSetting.current
    val context = LocalContext.current
    return remember(delegate, open, context) {
        object : UriHandler {
            override fun openUri(uri: String) {
                val farm = FarmChatDestination.fromUrl(uri)
                if (farm != null) {
                    // User tap only; no preview/overlay dispatch and no automatic operation.
                    if (open != null) context.startActivity(Intent(context, FarmToolsActivity::class.java)
                        .putExtra(FarmChatDestination.EXTRA_ROUTE, farm.route)
                        .putExtra(FarmHostSetup.EMBEDDED_EXTRA, true))
                    return
                }
                if (!SettingsShortcuts.consume(uri, open)) delegate.openUri(uri)
            }
        }
    }
}

internal fun SettingsShortcut.openFromTap(context: Context, nav: NavHostController, settings: Settings) {
    if (this in setOf(SettingsShortcut.PLUGINS, SettingsShortcut.WEB, SettingsShortcut.BACKUP, SettingsShortcut.CHARACTERS)) {
        Toast.makeText(context, "Not available in Agriculture Lite", Toast.LENGTH_SHORT).show()
        return
    }
    if (this == SettingsShortcut.VOICE) {
        Toast.makeText(context, R.string.lite_voice_unavailable, Toast.LENGTH_SHORT).show()
        return
    }
    val panel = when (this) {
        SettingsShortcut.WIFI -> Intent(AndroidSettings.ACTION_WIFI_SETTINGS)
        SettingsShortcut.BLUETOOTH -> Intent(AndroidSettings.ACTION_BLUETOOTH_SETTINGS)
        SettingsShortcut.NOTIFICATIONS -> Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
        SettingsShortcut.APP_INFO -> Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null))
        else -> null
    }
    if (panel != null) {
        runCatching { context.startActivity(panel) }.onFailure {
            Toast.makeText(context, R.string.phone_settings_unavailable, Toast.LENGTH_SHORT).show()
        }
        return
    }
    val route = screen(settings) ?: return
    nav.navigate(route) { launchSingleTop = true }
}

private fun SettingsShortcut.screen(settings: Settings): Screen? = when (this) {
    SettingsShortcut.WIFI, SettingsShortcut.BLUETOOTH, SettingsShortcut.NOTIFICATIONS, SettingsShortcut.APP_INFO -> null
    SettingsShortcut.HOME -> Screen.Setting
    SettingsShortcut.ACCESSIBILITY, SettingsShortcut.INTEGRATION -> Screen.SettingAndroidIntegration
    SettingsShortcut.NVIDIA -> settings.providers.filter { it.isNvidiaNim() }.singleOrNull()?.let {
        Screen.SettingProviderDetail(it.id.toString())
    } ?: Screen.SettingProvider // ambiguous or not yet configured: let the user choose
    SettingsShortcut.PROVIDERS -> Screen.SettingProvider
    SettingsShortcut.MODELS -> Screen.SettingModels
    SettingsShortcut.VOICE -> null
    SettingsShortcut.ADVANCED -> Screen.SettingDisplay
    SettingsShortcut.APPEARANCE -> Screen.SettingUICustomization
    SettingsShortcut.STORAGE -> Screen.SettingChatStorage
    // Opening Backup directly can query a configured remote WebDAV server.
    // Navigate to local Settings; the user can choose Data Management there.
    SettingsShortcut.BACKUP -> null
    SettingsShortcut.SEARCH -> Screen.SettingSearch
    SettingsShortcut.PLUGINS -> null
    SettingsShortcut.CHARACTERS -> null
    SettingsShortcut.FONTS -> Screen.SettingFonts
    SettingsShortcut.WEB -> null
    SettingsShortcut.ABOUT -> Screen.SettingAbout
}

@get:StringRes
internal val SettingsShortcut.label: Int get() = when (this) {
    SettingsShortcut.WIFI -> R.string.phone_settings_wifi
    SettingsShortcut.BLUETOOTH -> R.string.phone_settings_bluetooth
    SettingsShortcut.NOTIFICATIONS -> R.string.phone_settings_notifications
    SettingsShortcut.APP_INFO -> R.string.phone_settings_app_info
    SettingsShortcut.HOME -> R.string.settings
    SettingsShortcut.ACCESSIBILITY -> R.string.phone_permission_title
    SettingsShortcut.NVIDIA -> R.string.phone_settings_nvidia
    SettingsShortcut.PROVIDERS -> R.string.setting_page_providers
    SettingsShortcut.MODELS -> R.string.setting_page_default_model
    SettingsShortcut.VOICE -> R.string.setting_page_tts_service
    SettingsShortcut.ADVANCED -> R.string.setting_page_display_setting
    SettingsShortcut.APPEARANCE -> R.string.setting_ui_customization_title
    SettingsShortcut.STORAGE -> R.string.setting_page_chat_storage
    SettingsShortcut.BACKUP -> R.string.phone_settings_backup_entry
    SettingsShortcut.SEARCH -> R.string.setting_page_search_service
    SettingsShortcut.PLUGINS -> R.string.setting_page_mcp
    SettingsShortcut.CHARACTERS -> R.string.setting_page_assistant
    SettingsShortcut.FONTS -> R.string.setting_fonts_title
    SettingsShortcut.INTEGRATION -> R.string.setting_android_integration
    SettingsShortcut.WEB -> R.string.setting_page_web_server
    SettingsShortcut.ABOUT -> R.string.setting_page_about
}
