package me.rerere.rikkahub.ui.pages.weather

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.ramagro.ai.FarmWeatherAreaName
import me.rerere.rikkahub.weather.WeatherPlace
import me.rerere.rikkahub.weather.isGenericWeatherArea
import me.rerere.rikkahub.weather.weatherAreaDisplayName

@Composable internal fun displayWeatherPlace(place: WeatherPlace, language: String): String =
    remember(place, language) {
        val nearby = if (place.isGenericWeatherArea()) FarmWeatherAreaName.nearby(place.latitude, place.longitude, language) else null
        weatherAreaDisplayName(place, language, nearby)
    }
