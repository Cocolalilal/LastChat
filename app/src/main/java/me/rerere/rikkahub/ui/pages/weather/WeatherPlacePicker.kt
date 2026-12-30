package me.rerere.rikkahub.ui.pages.weather

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.rerere.rikkahub.R
import me.rerere.rikkahub.weather.*

/**
 * Shared panel presentation contract. Production uses an Android Dialog; an embedded host can
 * present exactly the same content and actions without creating a second Window.
 */
internal interface WeatherPickerHost {
    @Composable fun Render(onDismiss: () -> Unit, title: @Composable () -> Unit,
        text: @Composable () -> Unit, confirm: @Composable () -> Unit,
        dismiss: @Composable () -> Unit, icon: (@Composable () -> Unit)? = null)
}

private object AndroidWeatherPickerHost : WeatherPickerHost {
    @Composable override fun Render(onDismiss: () -> Unit, title: @Composable () -> Unit,
        text: @Composable () -> Unit, confirm: @Composable () -> Unit,
        dismiss: @Composable () -> Unit, icon: (@Composable () -> Unit)?) {
        AlertDialog(onDismissRequest = onDismiss, title = title, text = text,
            confirmButton = confirm, dismissButton = dismiss, icon = icon)
    }
}

@Composable internal fun WeatherPlacePicker(
    results: PlaceSearchUi, language: String,
    search: (String, String) -> Unit, reset: () -> Unit, onDismiss: () -> Unit,
    onChoose: (WeatherPlace) -> Unit, device: WeatherLocationSource? = null,
    host: WeatherPickerHost = AndroidWeatherPickerHost,
) {
    var deviceMode by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    if (deviceMode) {
        WeatherUseLocationDialog(onBack = { deviceMode = false }, onChoose = onChoose, device = device, host = host, startOnEntry = true)
        return
    }
    val submit: () -> Unit = {
        if (query.trim().length >= 2 && !results.searching) {
            keyboard?.hide()
            search(query, language)
        }
    }
    host.Render(onDismiss = onDismiss, title = { Text(stringResource(R.string.wx_choose)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.wx_short_consent), style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { keyboard?.hide(); reset(); deviceMode = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.MyLocation, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.wx_use_location))
                }
                Text(stringResource(R.string.wx_privacy), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(query, { query = it.take(100); reset() }, singleLine = true,
                    label = { Text(stringResource(R.string.wx_search_hint)) }, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { submit() }))
                if (results.searching) LinearProgressIndicator(Modifier.fillMaxWidth())
                results.issue?.let { Text(stringResource(it.label()), color = MaterialTheme.colorScheme.error) }
                if (results.searched && results.places.isEmpty() && results.issue == null) Text(stringResource(R.string.wx_no_places))
                results.places.forEach { p ->
                    Surface(modifier = Modifier.fillMaxWidth(), shape = round, tonalElevation = 2.dp,
                        onClick = { keyboard?.hide(); onChoose(p) }) {
                        Text(p.label, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }, confirm = { TextButton(onClick = submit, enabled = query.trim().length >= 2 && !results.searching) { Text(stringResource(R.string.wx_search)) } },
        dismiss = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.wx_cancel)) } })
}

@Composable internal fun WeatherUseLocationDialog(
    onBack: () -> Unit, onChoose: (WeatherPlace) -> Unit,
    device: WeatherLocationSource? = null, host: WeatherPickerHost = AndroidWeatherPickerHost,
    onDismiss: () -> Unit = onBack,
    startOnEntry: Boolean = false,
) {
    val context = LocalContext.current
    val source = device ?: remember(context) { AndroidWeatherLocation(context.applicationContext) }
    val label = stringResource(R.string.wx_current_area)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val chosen by rememberUpdatedState(onChoose)
    var job by remember { mutableStateOf<Job?>(null) }
    var locating by remember { mutableStateOf(false) }
    var requesting by rememberSaveable { mutableStateOf(false) }
    var autoStarted by rememberSaveable { mutableStateOf(false) }
    var issue by rememberSaveable { mutableStateOf<DeviceLocationIssue?>(null) }
    val start: () -> Unit = {
        if (job?.isActive != true && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            issue = null
            locating = true
            job = scope.launch {
                try {
                    when (val result = locateForWeather(source, label)) {
                        is DeviceLocationResult.Area -> if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) chosen(result.place)
                        is DeviceLocationResult.Failed -> issue = result.issue
                    }
                } finally { locating = false }
            }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (requesting) {
            requesting = false
            if (granted) start() else issue = DeviceLocationIssue.Permission
        }
    }
    val begin: () -> Unit = {
        if (source.hasPermission()) start() else {
            issue = null
            requesting = true
            permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }
    LaunchedEffect(startOnEntry, lifecycle) {
        if (startOnEntry && !autoStarted && !requesting) {
            // The dialog may compose during activity startup. Do not consume the explicit
            // one-tap request before STARTED; disposal cancels the wait.
            lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.STARTED) }
            if (!autoStarted && !requesting) {
                autoStarted = true
                begin()
            }
        }
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) job?.cancel()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); job?.cancel() }
    }

    host.Render(onDismiss = onDismiss, icon = { Icon(Icons.Rounded.MyLocation, null) },
        title = { Text(stringResource(R.string.wx_use_location)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(if (startOnEntry) R.string.wx_short_consent else R.string.wx_device_consent))
                if (locating) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(stringResource(R.string.wx_locating))
                }
                issue?.let { fault ->
                    Text(stringResource(when (fault) {
                        DeviceLocationIssue.Permission -> R.string.wx_permission_missing
                        DeviceLocationIssue.Disabled -> R.string.wx_location_off
                        DeviceLocationIssue.Timeout -> R.string.wx_location_timeout
                        DeviceLocationIssue.Unavailable -> R.string.wx_location_unavailable
                    }), color = MaterialTheme.colorScheme.error)
                    // Timeout or unavailable often means network/fused location is off or
                    // Android location accuracy services need attention. Offer real settings
                    // for every failure and leave the manual town action visible.
                    run {
                        TextButton(onClick = {
                            val intent = if (fault != DeviceLocationIssue.Permission) Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                            try { context.applicationContext.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: ActivityNotFoundException) { /* Manual search remains available. */ }
                            catch (_: SecurityException) { /* Device policy may restrict Settings. */ }
                        }) { Text(stringResource(if (fault != DeviceLocationIssue.Permission) R.string.wx_location_settings else R.string.wx_app_settings)) }
                    }
                }
            }
        },
        confirm = {
            if (!startOnEntry || (autoStarted && !locating && !requesting)) {
                TextButton(enabled = !locating && !requesting, onClick = begin) {
                    Text(stringResource(if (issue == null && !startOnEntry) R.string.wx_use_once else R.string.wx_retry))
                }
            }
        },
        dismiss = { TextButton(onClick = onBack) { Text(stringResource(R.string.wx_enter_city)) } })
}
