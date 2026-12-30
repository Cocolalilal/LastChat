package com.ramagro.ai.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ramagro.ai.data.model.ThemeMode
import com.ramagro.ai.data.model.UserPrefs
import com.ramagro.ai.data.model.CommunityPost
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "ram_agro_prefs")

class UserPrefsStore(private val context: Context) {
    private object Keys {
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val LANG = stringPreferencesKey("lang")
        val FARMER_NAME = stringPreferencesKey("farmer_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WEATHER_ALERT = booleanPreferencesKey("weather_alert")
        val DISEASE_ALERT = booleanPreferencesKey("disease_alert")
        val BIGHA_TYPE = stringPreferencesKey("bigha_type")
        val CUSTOM_BIGHA_SQM = doublePreferencesKey("custom_bigha_sqm")
        val FAVORITES = stringSetPreferencesKey("favorites")
        val SAVED_SCHEMES = stringSetPreferencesKey("saved_schemes")
        val POST_LIKES = stringSetPreferencesKey("post_likes")
        val SAVED_LOCATIONS_JSON = stringPreferencesKey("saved_locations_json")
        val SELECTED_FORECAST_TOWN = stringPreferencesKey("selected_forecast_public_town_v2")
        val LOCAL_POSTS = stringPreferencesKey("local_discussions_v1")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { p ->
        val themeStr = p[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.DARK)
        UserPrefs(
            onboarded = p[Keys.ONBOARDED] ?: false,
            lang = p[Keys.LANG] ?: "hi",
            farmerName = p[Keys.FARMER_NAME] ?: "",
            themeMode = theme,
            weatherAlert = p[Keys.WEATHER_ALERT] ?: false,
            diseaseAlert = p[Keys.DISEASE_ALERT] ?: false,
            bighaType = p[Keys.BIGHA_TYPE] ?: "pucca",
            customBighaSqm = p[Keys.CUSTOM_BIGHA_SQM] ?: 2529.285,
            favorites = p[Keys.FAVORITES] ?: emptySet(),
            savedSchemes = p[Keys.SAVED_SCHEMES] ?: emptySet(),
            postLikes = p[Keys.POST_LIKES] ?: emptySet(),
            savedLocationsJson = p[Keys.SAVED_LOCATIONS_JSON] ?: "",
            selectedForecastTownId = p[Keys.SELECTED_FORECAST_TOWN] ?: "",
        )
    }

    /**
     * Embedded launch has already passed host onboarding. Set the initial language
     * and completion together without changing an existing farmer profile or consent.
     */
    suspend fun completeEmbeddedSetup(hostLanguage: String?) {
        context.dataStore.edit { prefs ->
            if (prefs[Keys.ONBOARDED] != true) {
                if (hostLanguage == "en" || hostLanguage == "hi") prefs[Keys.LANG] = hostLanguage
                prefs[Keys.ONBOARDED] = true
            }
        }
    }

    suspend fun setOnboarded(value: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDED] = value }
    }

    suspend fun setLang(value: String) {
        context.dataStore.edit { it[Keys.LANG] = value }
    }

    suspend fun setFarmerName(value: String) {
        context.dataStore.edit { it[Keys.FARMER_NAME] = value }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setWeatherAlert(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WEATHER_ALERT] = enabled }
    }

    suspend fun setDiseaseAlert(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DISEASE_ALERT] = enabled }
    }

    suspend fun setBighaConfig(type: String, customSqm: Double) {
        context.dataStore.edit {
            it[Keys.BIGHA_TYPE] = type
            it[Keys.CUSTOM_BIGHA_SQM] = customSqm.takeIf { it.isFinite() }?.coerceIn(500.0, 10000.0) ?: 2529.285
        }
    }

    suspend fun setSelectedForecastTown(publicId: String) {
        context.dataStore.edit { it[Keys.SELECTED_FORECAST_TOWN] = publicId }
    }

    suspend fun setSavedLocationsJson(jsonStr: String) {
        context.dataStore.edit { it[Keys.SAVED_LOCATIONS_JSON] = jsonStr }
    }

    suspend fun toggleFavorite(key: String) {
        context.dataStore.edit { p ->
            val current = (p[Keys.FAVORITES] ?: emptySet()).toMutableSet()
            if (!current.add(key)) current.remove(key)
            p[Keys.FAVORITES] = current
        }
    }

    suspend fun toggleSavedScheme(id: String): Boolean {
        var added = false
        context.dataStore.edit { p ->
            val current = (p[Keys.SAVED_SCHEMES] ?: emptySet()).toMutableSet()
            if (current.contains(id)) {
                current.remove(id)
                added = false
            } else {
                current.add(id)
                added = true
            }
            p[Keys.SAVED_SCHEMES] = current
        }
        return added
    }

    suspend fun togglePostLike(id: String) {
        context.dataStore.edit { p ->
            val current = (p[Keys.POST_LIKES] ?: emptySet()).toMutableSet()
            if (!current.add(id)) current.remove(id)
            p[Keys.POST_LIKES] = current
        }
    }

    private val json = Json { ignoreUnknownKeys = true }
    private fun decodePosts(value: String?) = if (value.isNullOrBlank()) emptyList()
        else json.decodeFromString<List<CommunityPost>>(value)
    val postsFlow: Flow<List<CommunityPost>> = context.dataStore.data.map { decodePosts(it[Keys.LOCAL_POSTS]) }

    /** Atomic read-modify-write also serializes concurrent replies. Never discard an older note to make space. */
    suspend fun editPosts(edit: (List<CommunityPost>) -> List<CommunityPost>) {
        context.dataStore.edit { p -> p[Keys.LOCAL_POSTS] = json.encodeToString(edit(decodePosts(p[Keys.LOCAL_POSTS]))) }
    }
}
