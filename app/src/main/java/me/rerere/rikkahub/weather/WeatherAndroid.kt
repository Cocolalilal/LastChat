package me.rerere.rikkahub.weather

import android.content.Context
import android.content.SharedPreferences
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** Deliberately not the AI client: it has no provider/auth/interceptor, cookies, or query logging. */
internal object WeatherAndroid {
    private const val WEATHER_PREFS = "lastchat_weather_v1"
    private const val INITIAL_CONSENT = "initial_weather_consent_at"
    private const val INITIAL_ATTEMPT_LIMIT = "initial_weather_attempt_limit_v2"
    private const val INITIAL_ATTEMPT_COUNT = "initial_weather_attempt_count_v2"
    private const val INITIAL_LAST_ATTEMPT = "initial_weather_last_attempt_v2"
    internal val lock = Any()
    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(WEATHER_PREFS, Context.MODE_PRIVATE)

    /** Only called after the disclosed onboarding button AND actual coarse permission grant. */
    fun allowInitialLocation(context: Context, now: Long = System.currentTimeMillis()): Unit = synchronized(lock) {
        val store = prefs(context)
        if (store.getString("selected", null) == null) {
            store.edit().putLong(INITIAL_CONSENT, now)
                .putInt(INITIAL_ATTEMPT_LIMIT, 3).remove(INITIAL_ATTEMPT_COUNT)
                .remove(INITIAL_LAST_ATTEMPT).commit()
        }
        Unit
    }

    /** Durable bounded retry under the one area-selection opt-in, never background tracking.
     * Legacy one-shot consent without a v2 marker cannot silently expand to multiple reads. */
    fun claimInitialLocation(context: Context, hasPermission: Boolean, now: Long = System.currentTimeMillis()): Boolean = synchronized(lock) {
        val store = prefs(context)
        val timestamp = store.getLong(INITIAL_CONSENT, -1L)
        if (timestamp < 0L) return@synchronized false
        fun clearPending() = store.edit().remove(INITIAL_CONSENT).remove(INITIAL_ATTEMPT_LIMIT)
            .remove(INITIAL_ATTEMPT_COUNT).remove(INITIAL_LAST_ATTEMPT).commit()
        if (!isInitialWeatherLocationAllowed(timestamp, now, hasPermission, store.getString("selected", null) != null)) {
            clearPending()
            return@synchronized false
        }
        val limit = store.getInt(INITIAL_ATTEMPT_LIMIT, 1).coerceIn(1, 3)
        val count = store.getInt(INITIAL_ATTEMPT_COUNT, 0)
        val last = store.getLong(INITIAL_LAST_ATTEMPT, -1L)
        if (count >= limit || last > now) {
            clearPending()
            return@synchronized false
        }
        if (last >= 0 && now - last < 60_000L) return@synchronized false
        // Reserve before acquisition so cancellation/process death cannot replay the same attempt.
        if (count + 1 >= limit) clearPending()
        else store.edit().putInt(INITIAL_ATTEMPT_COUNT, count + 1).putLong(INITIAL_LAST_ATTEMPT, now).commit()
    }

    /** Do not overwrite a manual place chosen while the foreground fix was in flight. */
    fun chooseInitialLocation(context: Context, place: WeatherPlace): Boolean = synchronized(lock) {
        val store = prefs(context)
        if (store.getString("selected", null) != null) return@synchronized false
        // Commit the rounded area before reporting success; choosing manually/forgetting clears pending consent.
        store.edit().clear().putString("selected", WeatherJson.encodePlace(place)).commit()
    }

    private val http by lazy {
        OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
            .connectTimeout(6, TimeUnit.SECONDS).readTimeout(9, TimeUnit.SECONDS).callTimeout(15, TimeUnit.SECONDS).build()
    }
    fun repository(context: Context): WeatherRepository = WeatherRepository(
        OpenWeatherTransport(http),
        DeviceWeatherStore(prefs(context)),
    )
}

private class DeviceWeatherStore(private val prefs: SharedPreferences) : WeatherStore {
    override fun selected() = prefs.getString("selected", null)?.let { runCatching { WeatherJson.decodePlace(it) }.getOrNull() }
    override fun select(place: WeatherPlace) = synchronized(WeatherAndroid.lock) {
        val prior = selected()
        if (prior != place) {
            val writer = prefs.edit()
            if (!sameWeatherArea(prior, place)) writer.clear()
            writer.putString("selected", WeatherJson.encodePlace(place)).apply()
        }
    }
    override fun read(): StoredWeather? = synchronized(WeatherAndroid.lock) {
        val p = selected() ?: return@synchronized null
        val raw = prefs.getString("forecast", null) ?: return@synchronized null
        StoredWeather(p, prefs.getLong("received", 0), raw)
    }
    override fun write(value: StoredWeather) = synchronized(WeatherAndroid.lock) {
        if (selected() == value.place) prefs.edit().putString("forecast", value.body).putLong("received", value.receivedAt).apply()
    }
    override fun clear() = synchronized(WeatherAndroid.lock) { prefs.edit().clear().apply() }
}
