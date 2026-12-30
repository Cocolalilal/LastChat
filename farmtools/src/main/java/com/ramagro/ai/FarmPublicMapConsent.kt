package com.ramagro.ai

import android.content.Context

/** Separate explicit opt-in, not inferred from weather consent or OS location grants. */
object FarmPublicMapConsent {
    private const val PREFS = "ramagro_public_map"
    private const val ENABLED = "osm_public_viewport_enabled_v1"
    private fun store(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun enabled(context: Context): Boolean = store(context).getBoolean(ENABLED, false)
    fun setEnabled(context: Context, enabled: Boolean) {
        store(context).edit().putBoolean(ENABLED, enabled).apply()
    }
}
