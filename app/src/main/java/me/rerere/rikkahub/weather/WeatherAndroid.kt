package me.rerere.rikkahub.weather

import android.content.Context
import android.content.SharedPreferences
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** Deliberately not the AI client: it has no provider/auth/interceptor, cookies, or query logging. */
internal object WeatherAndroid {
    private val http by lazy {
        OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
            .connectTimeout(6, TimeUnit.SECONDS).readTimeout(9, TimeUnit.SECONDS).callTimeout(15, TimeUnit.SECONDS).build()
    }
    fun repository(context: Context): WeatherRepository = WeatherRepository(
        OpenWeatherTransport(http),
        DeviceWeatherStore(context.applicationContext.getSharedPreferences("lastchat_weather_v1", Context.MODE_PRIVATE)),
    )
}

private class DeviceWeatherStore(private val prefs: SharedPreferences) : WeatherStore {
    override fun selected() = prefs.getString("selected", null)?.let { runCatching { WeatherJson.decodePlace(it) }.getOrNull() }
    override fun select(place: WeatherPlace) = synchronized(lock) {
        if (selected() != place) prefs.edit().clear().putString("selected", WeatherJson.encodePlace(place)).apply()
    }
    override fun read(): StoredWeather? = synchronized(lock) {
        val p = selected() ?: return@synchronized null
        val raw = prefs.getString("forecast", null) ?: return@synchronized null
        StoredWeather(p, prefs.getLong("received", 0), raw)
    }
    override fun write(value: StoredWeather) = synchronized(lock) {
        if (selected() == value.place) prefs.edit().putString("forecast", value.body).putLong("received", value.receivedAt).apply()
    }
    override fun clear() = synchronized(lock) { prefs.edit().clear().apply() }
    companion object { private val lock = Any() }
}
