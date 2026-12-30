package me.rerere.rikkahub.weather

import android.content.Context
import android.content.SharedPreferences
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** Deliberately not the AI client: it has no provider/auth/interceptor, cookies, or query logging. */
internal object WeatherAndroid {
    private const val WEATHER_PREFS = "lastchat_weather_v1"
    private const val INITIAL_CONSENT = "initial_weather_consent_at"
    internal val lock = Any()
    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(WEATHER_PREFS, Context.MODE_PRIVATE)

    /** Only called after the disclosed onboarding button AND actual coarse permission grant. */
    fun allowInitialLocation(context: Context) = synchronized(lock) {
        val store = prefs(context)
        if (store.getString("selected", null) == null) {
            store.edit().putLong(INITIAL_CONSENT, System.currentTimeMillis()).apply()
        }
    }

    /** Consume before any read; denied/expired consent is discarded, never automatically retried. */
    fun claimInitialLocation(context: Context, hasPermission: Boolean): Boolean = synchronized(lock) {
        val store = prefs(context)
        val timestamp = store.getLong(INITIAL_CONSENT, -1L)
        if (timestamp < 0L) return@synchronized false
        // Fail closed if a durable consume fails, so process restart cannot replay consent.
        if (!store.edit().remove(INITIAL_CONSENT).commit()) return@synchronized false
        isInitialWeatherLocationAllowed(timestamp, System.currentTimeMillis(), hasPermission,
            store.getString("selected", null) != null)
    }

    /** Do not overwrite a manual place chosen while the foreground fix was in flight. */
    fun chooseInitialLocation(context: Context, place: WeatherPlace): Boolean = synchronized(lock) {
        val store = prefs(context)
        if (store.getString("selected", null) != null) return@synchronized false
        DeviceWeatherStore(store).select(place)
        true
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
        if (selected() != place) prefs.edit().clear().putString("selected", WeatherJson.encodePlace(place)).apply()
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
