package me.rerere.rikkahub.ui.components.chat

import android.animation.ValueAnimator
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.widget.ImageView
import android.view.View
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import me.rerere.rikkahub.ui.pages.weather.WeatherUseLocationDialog
import me.rerere.rikkahub.ui.pages.weather.displayWeatherPlace
import me.rerere.rikkahub.weather.WeatherOrigin
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.ConfigurationCompat
import com.ramagro.ai.FarmEntry
import java.util.Locale
import java.text.SimpleDateFormat
import me.rerere.rikkahub.ui.pages.weather.DaylightArc
import me.rerere.rikkahub.ui.pages.weather.timeLabel
import me.rerere.rikkahub.ui.pages.weather.number
import android.text.format.DateFormat
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.NewChatHeaderStyle
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.ui.components.ui.Greeting
import me.rerere.rikkahub.ui.context.LocalChatAnimationsEnabled
import me.rerere.rikkahub.ui.pages.weather.WeatherGlyph
import me.rerere.rikkahub.ui.pages.weather.label
import me.rerere.rikkahub.weather.WeatherAndroid
import me.rerere.rikkahub.weather.AndroidWeatherLocation
import me.rerere.rikkahub.weather.DeviceLocationResult
import me.rerere.rikkahub.weather.DeviceLocationIssue
import me.rerere.rikkahub.weather.locateForWeather
import me.rerere.rikkahub.weather.WeatherKind
import me.rerere.rikkahub.weather.WeatherSnapshot
import me.rerere.rikkahub.weather.WeatherPlace
import android.os.SystemClock
import me.rerere.rikkahub.weather.homeDaylight
import java.util.Date
import kotlin.math.roundToInt

@Composable
internal fun FarmerHomeDashboard(
    assistant: Assistant, headerStyle: NewChatHeaderStyle,
    onWeather: () -> Unit, onFarmEntry: (FarmEntry) -> Unit, onCropAdvice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var weather by remember { mutableStateOf<WeatherSnapshot?>(null) }
    var hasPlace by remember(context) { mutableStateOf(WeatherAndroid.repository(context).selectedPlace() != null) }
    var showLocationConsent by rememberSaveable { mutableStateOf(false) }
    var resumed by remember { mutableStateOf(false) }
    var initialLocating by remember { mutableStateOf(false) }
    var initialLocationIssue by remember { mutableStateOf<DeviceLocationIssue?>(null) }
    val areaLabel = stringResource(R.string.wx_current_area)
    // The place picker disclosed foreground forecasts for the chosen area. No new GPS reads,
    // location tracking or background transport. Retry failed refreshes at most once per 5 minutes.
    var previousPlace by remember { mutableStateOf<WeatherPlace?>(null) }
    var lastAttemptAt by remember { mutableLongStateOf(-1L) }
    LaunchedEffect(lifecycle, context) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            resumed = true
            try {
                val source = AndroidWeatherLocation(context.applicationContext)
                while (true) {
                    val claimed = withContext(Dispatchers.IO) {
                        WeatherAndroid.claimInitialLocation(context, source.hasPermission())
                    }
                    if (claimed) {
                        initialLocating = true
                        try {
                            val result = locateForWeather(source, areaLabel)
                            when (result) {
                                is DeviceLocationResult.Area -> if (
                                    lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && source.hasPermission()
                                ) withContext(Dispatchers.IO) { WeatherAndroid.chooseInitialLocation(context, result.place) }
                                is DeviceLocationResult.Failed -> initialLocationIssue = result.issue
                            }
                        } finally { initialLocating = false }
                    }
                    now = System.currentTimeMillis()
                    val repository = WeatherAndroid.repository(context)
                    val place = withContext(Dispatchers.IO) { repository.selectedPlace() }
                    if (place != previousPlace) { previousPlace = place; lastAttemptAt = -1L; weather = null }
                    hasPlace = place != null
                    if (hasPlace) initialLocationIssue = null
                    val cached = withContext(Dispatchers.IO) { repository.cachedHomeSnapshot() }
                    val tick = SystemClock.elapsedRealtime()
                    weather = cached
                    if (place != null && (cached == null || cached.origin == WeatherOrigin.OfflineCache) && (lastAttemptAt < 0L || tick - lastAttemptAt >= 300_000L)) {
                        lastAttemptAt = tick
                        weather = withContext(Dispatchers.IO) { repository.refreshSelectedHome() } ?: cached
                    }
                    delay((60_000L - System.currentTimeMillis() % 60_000L).coerceAtLeast(100L))
                }
            } finally { resumed = false }
        }
    }
    val animationEnabled = LocalChatAnimationsEnabled.current && resumed && ValueAnimator.areAnimatorsEnabled() &&
        !me.rerere.rikkahub.ui.motion.LocalMotionPolicy.current.reduceMotion

    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (initialLocating) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(stringResource(R.string.wx_locating), style = MaterialTheme.typography.bodySmall)
        }
        if (!hasPlace) initialLocationIssue?.let { issue ->
            Text(stringResource(when (issue) {
                DeviceLocationIssue.Permission -> R.string.wx_permission_missing
                DeviceLocationIssue.Disabled -> R.string.wx_location_off
                DeviceLocationIssue.Timeout -> R.string.wx_location_timeout
                DeviceLocationIssue.Unavailable -> R.string.wx_location_unavailable
            }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = {
                val target = if (issue == DeviceLocationIssue.Permission)
                    android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.fromParts("package", context.packageName, null))
                else android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                runCatching { context.startActivity(target) }
            }) { Text(stringResource(if (issue == DeviceLocationIssue.Permission) R.string.wx_app_settings else R.string.wx_location_settings)) }
        }
        HomeWeatherCard(
            assistant, headerStyle, weather, hasPlace, now, animationEnabled, onWeather,
            onUseLocation = { showLocationConsent = true }
        )
        val scanColor = if (MaterialTheme.colorScheme.surface.luminance() < .5f) Color(0xFF99E77F) else Color(0xFF357638)
        val scanInteraction = remember { MutableInteractionSource() }
        val scanPressed by scanInteraction.collectIsPressedAsState()
        val scanScale by animateFloatAsState(if (animationEnabled && scanPressed) .975f else 1f,
            animationSpec = tween(if (animationEnabled) 130 else 0), label = "scan-touch")
        Surface(onClick = { onFarmEntry(FarmEntry.CropObservation) },
            interactionSource = scanInteraction,
            modifier = Modifier.fillMaxWidth().graphicsLayer { scaleX = scanScale; scaleY = scanScale },
            shape = RoundedCornerShape(18.dp), color = scanColor.copy(alpha = .08f),
            border = BorderStroke(1.dp, scanColor.copy(alpha = .7f))) {
            Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.CenterFocusStrong, null, tint = scanColor, modifier = Modifier.size(42.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.fh_crop), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.fh_crop_sub), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = scanColor)
            }
        }
        Text(stringResource(R.string.fh_farm_heading), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        HomeTileGrid(listOf(
            HomeTile(Icons.Rounded.Map, R.string.fh_map, R.string.fh_map_sub, Color(0xFF8FBCFB)) { onFarmEntry(FarmEntry.FieldMap) },
            HomeTile(Icons.Rounded.DateRange, R.string.fh_calendar, R.string.fh_calendar_sub, Color(0xFF91D7A0)) { onFarmEntry(FarmEntry.CropCalendar) },
            HomeTile(Icons.Rounded.WaterDrop, R.string.fh_irrigation, R.string.fh_irrigation_sub, Color(0xFF80C6E7)) { onFarmEntry(FarmEntry.RainIrrigation) },
            HomeTile(Icons.Rounded.Calculate, R.string.fh_fertilizer, R.string.fh_fertilizer_sub, Color(0xFFECD777)) { onFarmEntry(FarmEntry.Fertilizer) },
            HomeTile(Icons.Rounded.Grass, R.string.fh_seed, R.string.fh_seed_sub, Color(0xFFD9B770)) { onFarmEntry(FarmEntry.SeedWater) },
            HomeTile(Icons.Rounded.BugReport, R.string.fh_pest, R.string.fh_pest_sub, Color(0xFFF0A3AC)) { onFarmEntry(FarmEntry.PestObservation) },
            HomeTile(Icons.Rounded.EditNote, R.string.fh_diary, R.string.fh_diary_sub, Color(0xFFD5B8F5)) { onFarmEntry(FarmEntry.FarmDiary) },
            HomeTile(Icons.Rounded.AccountBalance, R.string.fh_schemes, R.string.fh_schemes_sub, Color(0xFF8FBCFB)) { onFarmEntry(FarmEntry.GovtSchemes) },
            HomeTile(Icons.Rounded.Eco, R.string.fh_advice, R.string.fh_advice_sub, Color(0xFF92D78D), onCropAdvice),
            HomeTile(Icons.Rounded.Folder, R.string.fh_records, R.string.fh_records_sub, Color(0xFFD1AEFF)) { onFarmEntry(FarmEntry.SavedRecords) },
        ), animationEnabled)
    }
    if (showLocationConsent && !hasPlace) {
        WeatherUseLocationDialog(
            startOnEntry = true,
            onBack = { showLocationConsent = false; onWeather() },
            onDismiss = { showLocationConsent = false },
            onChoose = { place ->
                // The consent dialog rounds the one-shot device fix before saving or networking.
                WeatherAndroid.repository(context).choose(place)
                showLocationConsent = false
                hasPlace = true
                onWeather()
            }
        )
    }
}

/** Actual 3-second same-face animation; plays once on entry or tap, stops when paused/disposed. */
@Composable private fun GreetingMascot(enabled: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var replay by remember { mutableIntStateOf(0) }
    val drawable = remember(context, enabled, replay) {
        if (enabled) runCatching {
            ImageDecoder.decodeDrawable(ImageDecoder.createSource(context.resources, R.drawable.farmer_greeting))
        }.getOrNull() else null
    }
    val label = stringResource(R.string.fh_mascot)
    if (drawable is AnimatedImageDrawable) {
        DisposableEffect(drawable) {
            drawable.repeatCount = 0
            onDispose { drawable.stop() }
        }
        Box(modifier) {
            AndroidView(factory = { ImageView(it).apply {
                scaleType = ImageView.ScaleType.FIT_END
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                imageTintList = null
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                isClickable = false
            } }, modifier = Modifier.matchParentSize(),
                update = { view ->
                    if (view.drawable !== drawable) {
                        (view.drawable as? AnimatedImageDrawable)?.stop()
                        view.setImageDrawable(drawable)
                        drawable.repeatCount = 0
                        drawable.start()
                    }
                })
            // The Compose overlay owns the tap (not the embedded native View) and announces replay.
            Box(Modifier.matchParentSize().testTag("home_farmer_replay")
                .semantics { contentDescription = label }
                .clickable(role = Role.Button, onClickLabel = label) { replay++ })
        }
    } else {
        Image(painterResource(R.drawable.farmer_greeting_still), label, modifier,
            alignment = Alignment.BottomEnd, contentScale = androidx.compose.ui.layout.ContentScale.Fit)
    }
}

/** One framed hero: greeting/mascot and the weather panel share one surface, not nested cards. */
@Composable private fun HomeWeatherCard(
    assistant: Assistant, headerStyle: NewChatHeaderStyle, snapshot: WeatherSnapshot?, hasPlace: Boolean,
    now: Long, animationEnabled: Boolean, onWeather: () -> Unit, onUseLocation: () -> Unit
) {
    val context = LocalContext.current
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val use24 = DateFormat.is24HourFormat(context)
    val daylight = homeDaylight(snapshot?.report, now)
    Surface(modifier = Modifier.fillMaxWidth().testTag("home_weather_hero"),
        shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth()) {
            if (headerStyle != NewChatHeaderStyle.NONE) {
                Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(
                    listOf(MaterialTheme.colorScheme.surfaceContainer, Color(0xFF6DAB57).copy(alpha = .12f))
                )).padding(start = 16.dp, top = 8.dp, end = 8.dp),
                    verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f).padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        key(now / 60_000L) {
                            Greeting(style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                assistant = assistant)
                        }
                        Text(SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "EEE MMM d"), locale).format(Date(now)) +
                            "  •  " + DateFormat.getTimeFormat(context).format(Date(now)),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium)
                    }
                    GreetingMascot(animationEnabled, Modifier.width(130.dp).aspectRatio(344f / 280f))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            // Weather has a distinct accessible tap target; tapping the mascot only replays its greeting.
            Column(Modifier.fillMaxWidth().testTag("home_weather_open")
                .clickable(role = Role.Button, onClick = onWeather).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (snapshot != null) {
                        val condition = snapshot.report.now.condition
                        val offset = if (animationEnabled && condition != WeatherKind.Unknown) {
                            val transition = rememberInfiniteTransition(label = "weather-glyph")
                            val value by transition.animateFloat(-1.5f, 1.5f,
                                infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "weather-drift")
                            value
                        } else 0f
                        WeatherGlyph(condition, snapshot.report.now.isDay, Modifier.size(48.dp).graphicsLayer {
                            translationY = offset.dp.toPx()
                        })
                        Column(Modifier.weight(1f)) {
                            Text("${snapshot.report.now.temperatureC.roundToInt()}°C · ${stringResource(condition.label())}",
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(displayWeatherPlace(snapshot.place, locale.language), maxLines = 2, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(if (snapshot.origin == WeatherOrigin.OfflineCache) R.string.wx_saved_weather_time else R.string.fh_weather_updated, DateFormat.getTimeFormat(context).format(Date(snapshot.fetchedAtMs))),
                                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                        }
                    } else {
                        Icon(Icons.Rounded.CloudQueue, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(42.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.fh_weather), style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold)
                            Text(stringResource(if (hasPlace) R.string.fh_weather_refresh else R.string.fh_weather_set_location),
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (snapshot != null) {
                    val metrics = snapshot.report.now
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.fh_humidity), style = MaterialTheme.typography.labelSmall)
                            Text(metrics.humidityPercent?.let { "$it%" } ?: "—", style = MaterialTheme.typography.labelLarge)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.fh_wind), style = MaterialTheme.typography.labelSmall)
                            Text(metrics.windKmh?.let { "${number(it, locale)} km/h" } ?: "—", style = MaterialTheme.typography.labelLarge)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.fh_rain), style = MaterialTheme.typography.labelSmall)
                            Text(metrics.precipitationMm?.let { "${number(it, locale)} mm" } ?: "—", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column {
                        Text(stringResource(R.string.wx_rise), style = MaterialTheme.typography.labelSmall)
                        Text(timeLabel(daylight.sunrise, locale, use24), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    DaylightArc(daylight.position, Modifier.weight(1f).height(32.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(stringResource(R.string.wx_set), style = MaterialTheme.typography.labelSmall)
                        Text(timeLabel(daylight.sunset, locale, use24), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            if (!hasPlace) {
                Text(stringResource(R.string.wx_short_consent), Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onUseLocation, modifier = Modifier.weight(1f).testTag("home_weather_use_location")) {
                        Icon(Icons.Rounded.MyLocation, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(stringResource(R.string.wx_use_location))
                    }
                    TextButton(onClick = onWeather, modifier = Modifier.weight(1f).testTag("home_weather_manual_location")) {
                        Text(stringResource(R.string.wx_enter_city))
                    }
                }
            }
        }
    }
}

private data class HomeTile(val icon: ImageVector, val title: Int, val subtitle: Int, val color: Color, val action: () -> Unit)

@Composable private fun HomeTileGrid(tiles: List<HomeTile>, animationEnabled: Boolean) {
    tiles.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEach { tile ->
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(if (animationEnabled && pressed) .97f else 1f,
                    animationSpec = tween(if (animationEnabled) 130 else 0), label = "farm-tool-touch")
                Surface(
                    onClick = tile.action, interactionSource = interaction, shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f).heightIn(min = 76.dp).graphicsLayer { scaleX = scale; scaleY = scale }
                ) {
                    Row(Modifier.padding(9.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(tile.color.copy(alpha = .17f)),
                            contentAlignment = Alignment.Center) {
                            Icon(tile.icon, null, tint = tile.color, modifier = Modifier.size(23.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(stringResource(tile.title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(stringResource(tile.subtitle), style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}
