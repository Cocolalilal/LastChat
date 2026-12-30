package com.ramagro.ai

import android.content.Context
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
        val lat = item.getDouble("latitude")
        val lng = item.getDouble("longitude")
        // Resolve an already selected public/coarse area, not raw device GPS from another feature.
        val index = FarmForecastCatalog.nearest(com.ramagro.ai.data.model.GeoPoint(lat, lng))
            ?: return null
        FarmForecastCatalog.at(index)?.publicId
    }.getOrNull()

    // The host selects its own resource locale, not the phone's system language.
    fun localizedContext(base: Context): Context {
        val code = language(base) ?: return base
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag(code))
        return base.createConfigurationContext(config)
    }
}
