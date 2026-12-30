package com.ramagro.ai

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.content.res.Configuration
import java.util.Locale

/** Non-sensitive shared language selection; no permission grant or network consent is inferred. */
object FarmHostSetup {
    const val EMBEDDED_EXTRA = "com.ramagro.ai.extra.EMBEDDED_HOST_SETUP"
    private const val PREFS = "lastchat_first_launch"
    private const val LANGUAGE = "language"

    fun validLanguage(value: String?): String? = value?.takeIf { it == "hi" || it == "en" }
    fun shouldShowFarmOnboarding(embedded: Boolean, onboarded: Boolean): Boolean = !embedded && !onboarded
    fun initialFarmLanguage(embedded: Boolean, onboarded: Boolean, selected: String?, saved: String): String =
        if (embedded && !onboarded) validLanguage(selected) ?: saved else saved

    fun language(context: Context): String? =
        validLanguage(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(LANGUAGE, null))

    fun saveLanguage(context: Context, code: String): Boolean {
        require(validLanguage(code) != null)
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(LANGUAGE, code).commit()
    }

    /** Reuse an already-selected local Home weather area in the foreground Farm Weather feature.
     * Resolve to a public catalogue town only. Never read GPS, send data or store the source coordinates in Farm.
     * A selected Home area is required; OS location permission alone never invokes GPS.
     */
    internal fun savedWeatherTownIdOnRequest(context: Context): String? = runCatching {
        val raw = context.getSharedPreferences("lastchat_weather_v1", Context.MODE_PRIVATE)
            .getString("selected", null) ?: return null
        val item = org.json.JSONObject(raw)
        // Only a valid app-selected weather place represents prior weather-purpose consent.
        if (item.optLong("id", -1L) <= 0L || item.optString("name").isBlank()) return null
        val lat = item.getDouble("latitude")
        val lng = item.getDouble("longitude")
        // Resolve an already selected public/coarse area, not raw device GPS from another feature.
        val index = FarmForecastCatalog.nearest(com.ramagro.ai.data.model.GeoPoint(lat, lng))
            ?: return null
        FarmForecastCatalog.at(index)?.publicId
    }.getOrNull()

    // Track only the public catalogue ID used for a host-to-Farm handoff.
    // A manually selected native town is respected until the host weather area changes.
    internal fun lastSharedWeatherTown(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("shared_weather_public_town_v1", null)
    internal fun recordSharedWeatherTown(context: Context, id: String?) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("shared_weather_public_town_v1", id).apply()
    }

    /** Explicit click opens the public Android app permission/status page. Never requests a grant. */
    internal fun openAppPermissionSettings(context: Context): Boolean = runCatching {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

    // The host selects its own resource locale, not the phone's system language.
    fun localizedContext(base: Context): Context {
        val code = language(base) ?: return base
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag(code))
        return base.createConfigurationContext(config)
    }
}
