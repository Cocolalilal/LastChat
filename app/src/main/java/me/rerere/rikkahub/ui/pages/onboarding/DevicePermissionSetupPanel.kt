package me.rerere.rikkahub.ui.pages.onboarding

import android.Manifest
import android.content.Context
import android.content.ComponentName
import me.rerere.rikkahub.service.AssistantNotificationListener
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ramagro.ai.FarmPublicMapConsent
import me.rerere.rikkahub.R
import me.rerere.rikkahub.phoneuse.PhoneAccessibilityPermissionCard
import me.rerere.rikkahub.phoneuse.openPhoneAccessibilitySettings
import me.rerere.rikkahub.phoneuse.rememberPhonePermissionStatus
import me.rerere.rikkahub.ui.theme.AppShapes
import me.rerere.rikkahub.utils.PermissionChecker
import me.rerere.rikkahub.weather.WeatherAndroid

private fun Context.granted(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun openPermissionSettings(context: Context, notifications: Boolean) {
    val appSettings = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    val destination = if (notifications) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else appSettings
    runCatching { context.startActivity(destination.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure {
        runCatching { context.startActivity(appSettings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure {
            Toast.makeText(context, R.string.device_permission_open_failed, Toast.LENGTH_LONG).show()
        }
    }
}

/** No effect here requests a permission. Every request originates in an explicit user click. */
@Composable
internal fun DevicePermissionSetupPanel(modifier: Modifier = Modifier, firstLaunch: Boolean = false) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var revision by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) revision++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notificationRuntimeSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val notificationsGranted = remember(context, revision) {
        !notificationRuntimeSupported || context.granted(Manifest.permission.POST_NOTIFICATIONS)
    }
    val notificationsEnabled = remember(context, revision, notificationsGranted) {
        notificationsGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val phoneStatus = rememberPhonePermissionStatus()
    val publicMapEnabled = remember(context, revision) { FarmPublicMapConsent.enabled(context) }
    val cameraGranted = remember(context, revision) { context.granted(Manifest.permission.CAMERA) }
    val locationGranted = remember(context, revision) {
        context.granted(Manifest.permission.ACCESS_COARSE_LOCATION) || context.granted(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    val notificationAccessGranted = remember(context, revision) { PermissionChecker.hasNotificationListenerAccess(context) }
    val notificationReaderSupported = remember(context) {
        runCatching {
            context.packageManager.getServiceInfo(ComponentName(context, AssistantNotificationListener::class.java), 0).enabled
        }.getOrDefault(false)
    }
    val availableFirstLaunch = firstLaunchPermissionOptions(
        phoneSupported = phoneStatus != me.rerere.rikkahub.phoneuse.PhonePermissionStatus.UNSUPPORTED,
        notificationReaderSupported = notificationReaderSupported || notificationAccessGranted,
    )
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { revision++ }
    // Dedicated coarse result prevents any camera/notification grant from arming weather.
    var weatherRequestPending by rememberSaveable { mutableStateOf(false) }
    var weatherOptedIn by rememberSaveable { mutableStateOf(false) }
    val weatherLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (weatherRequestPending && firstLaunch && granted) {
            WeatherAndroid.allowInitialLocation(context)
            weatherOptedIn = true
        }
        weatherRequestPending = false
        revision++
    }

    var notificationsAttempted by rememberSaveable { mutableStateOf(false) }
    var cameraAttempted by rememberSaveable { mutableStateOf(false) }
    var locationAttempted by rememberSaveable { mutableStateOf(false) }
    var notificationDisclosure by rememberSaveable { mutableStateOf(false) }
    var guiding by rememberSaveable { mutableStateOf(false) }
    var reviewedNames by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var phoneDisclosure by rememberSaveable { mutableStateOf(false) }
    val reviewed = DeviceSetupPermission.entries.filter { it.name in reviewedNames }.toSet()
    val next = nextDeviceSetupPermission(notificationsEnabled, phoneStatus, reviewed, cameraGranted, locationGranted, notificationAccessGranted, includeAdvanced = !firstLaunch)
    val allPending = nextDeviceSetupPermission(notificationsEnabled, phoneStatus, emptySet(), cameraGranted, locationGranted, notificationAccessGranted, includeAdvanced = !firstLaunch)
    fun markReviewed(step: DeviceSetupPermission) {
        if (guiding && step.name !in reviewedNames) reviewedNames = ArrayList(reviewedNames + step.name)
    }

    val requestNotifications = shouldRequestDevicePermission(notificationRuntimeSupported, notificationsGranted, notificationsAttempted)
    fun setupNotifications() {
        if (requestNotifications) {
            notificationsAttempted = true
            runCatching { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }.onFailure {
                openPermissionSettings(context, notifications = true)
            }
        } else openPermissionSettings(context, notifications = true)
        markReviewed(DeviceSetupPermission.NOTIFICATIONS)
    }
    val requestCamera = shouldRequestDevicePermission(true, cameraGranted, cameraAttempted)
    val requestLocation = shouldRequestDevicePermission(true, locationGranted, locationAttempted)
    fun setupCamera() {
        if (requestCamera) {
            cameraAttempted = true
            runCatching { launcher.launch(Manifest.permission.CAMERA) }.onFailure {
                openPermissionSettings(context, notifications = false)
            }
        } else openPermissionSettings(context, notifications = false)
        markReviewed(DeviceSetupPermission.CAMERA)
    }
    fun setupLocation() {
        if (firstLaunch) {
            if (context.granted(Manifest.permission.ACCESS_COARSE_LOCATION)) {
                WeatherAndroid.allowInitialLocation(context)
                weatherOptedIn = true
            } else if (requestLocation) {
                locationAttempted = true
                weatherRequestPending = true
                runCatching { weatherLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }.onFailure {
                    weatherRequestPending = false
                    openPermissionSettings(context, notifications = false)
                }
            } else {
                // Settings grants alone do not imply weather consent: return and tap again.
                openPermissionSettings(context, notifications = false)
            }
        } else if (requestLocation) {
            locationAttempted = true
            runCatching { launcher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }.onFailure {
                openPermissionSettings(context, notifications = false)
            }
        } else openPermissionSettings(context, notifications = false)
        markReviewed(DeviceSetupPermission.LOCATION)
    }

    fun openNotificationAccess() {
        markReviewed(DeviceSetupPermission.NOTIFICATION_ACCESS)
        runCatching {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { Toast.makeText(context, R.string.device_permission_open_failed, Toast.LENGTH_LONG).show() }
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.device_permission_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(if (firstLaunch) R.string.device_permission_first_launch_explanation else R.string.device_permission_explanation), style = MaterialTheme.typography.bodyMedium)
        // All supported permissions appear together; accessibility has its own clear rationale.
        if (!firstLaunch || DeviceSetupPermission.PHONE_CONTROL in availableFirstLaunch)
            PhoneAccessibilityPermissionCard(inlineDisclosure = firstLaunch)
        DevicePermissionCard(
            icon = Icons.Rounded.Notifications,
            title = stringResource(R.string.device_permission_notifications),
            description = stringResource(R.string.device_permission_notifications_use),
            granted = notificationsEnabled,
            request = requestNotifications,
            showGrantedSettings = true,
            onSetup = ::setupNotifications,
        )
        DevicePermissionCard(
            icon = Icons.Rounded.CameraAlt,
            title = stringResource(R.string.device_permission_camera),
            description = stringResource(R.string.device_permission_camera_use),
            granted = cameraGranted,
            request = requestCamera,
            showGrantedSettings = true,
            onSetup = ::setupCamera,
        )
        DevicePermissionCard(
            icon = Icons.Rounded.LocationOn,
            title = stringResource(R.string.device_permission_location),
            description = stringResource(if (firstLaunch) R.string.device_permission_initial_weather_use else R.string.device_permission_location_use),
            granted = locationGranted,
            request = requestLocation,
            showGrantedSettings = !firstLaunch || !weatherOptedIn,
            actionLabel = if (firstLaunch) stringResource(if (locationGranted || requestLocation)
                R.string.device_permission_initial_weather_action else R.string.device_permission_settings) else null,
            onSetup = ::setupLocation,
        )
        if (!firstLaunch || DeviceSetupPermission.NOTIFICATION_ACCESS in availableFirstLaunch) DevicePermissionCard(
            icon = Icons.Rounded.Notifications,
            title = stringResource(R.string.device_permission_notification_access),
            description = stringResource(R.string.device_permission_notification_access_use),
            granted = notificationAccessGranted,
            request = false,
            // Private notification reading remains an individual, explicitly chosen optional access.
            // On first launch the full rationale is already visible on this card.
            onSetup = { if (firstLaunch) openNotificationAccess() else notificationDisclosure = true },
        )
        // Public map network use is distinct from Android location permission or weather consent.
        // It is explicitly opt-in here (or on Farm Map) and stays off until the user enables it.
        Card(modifier = Modifier.fillMaxWidth(), shape = AppShapes.CardMedium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.device_permission_public_map), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.device_permission_public_map_use), style = MaterialTheme.typography.bodyMedium)
                }
                Switch(checked = publicMapEnabled, onCheckedChange = { enabled ->
                    FarmPublicMapConsent.setEnabled(context, enabled)
                    revision++
                }, modifier = Modifier.semantics {
                    contentDescription = context.getString(R.string.device_permission_public_map)
                })
            }
        }
        // First launch is a single scrollable list, not a series of permission-review pages.
        if (!firstLaunch && !guiding) {
            Button(
                enabled = allPending != null,
                onClick = { guiding = true; reviewedNames = arrayListOf() },
                modifier = Modifier.fillMaxWidth(),
                shape = AppShapes.ButtonRounded,
            ) { Text(stringResource(R.string.device_permission_setup_all)) }
        } else if (!firstLaunch) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = AppShapes.CardMedium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.device_permission_guided_title), style = MaterialTheme.typography.titleMedium)
                    if (next != null) {
                        val title = stringResource(when (next) {
                            DeviceSetupPermission.NOTIFICATIONS -> R.string.device_permission_notifications
                            DeviceSetupPermission.PHONE_CONTROL -> R.string.phone_permission_title
                            DeviceSetupPermission.CAMERA -> R.string.device_permission_camera
                            DeviceSetupPermission.LOCATION -> R.string.device_permission_location
                            DeviceSetupPermission.NOTIFICATION_ACCESS -> R.string.device_permission_notification_access
                        })
                        Button(
                            onClick = {
                                when (next) {
                                    DeviceSetupPermission.NOTIFICATIONS -> setupNotifications()
                                    DeviceSetupPermission.PHONE_CONTROL -> phoneDisclosure = true
                                    DeviceSetupPermission.CAMERA -> setupCamera()
                                    DeviceSetupPermission.LOCATION -> setupLocation()
                                    DeviceSetupPermission.NOTIFICATION_ACCESS -> notificationDisclosure = true
                                }
                            },
                            shape = AppShapes.ButtonRounded,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.device_permission_review_next, title)) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { markReviewed(next) }) {
                                Text(stringResource(R.string.device_permission_skip_step))
                            }
                            TextButton(onClick = { guiding = false }) {
                                Text(stringResource(R.string.device_permission_end_review))
                            }
                        }
                    } else {
                        Text(stringResource(R.string.device_permission_review_done), style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = { guiding = false }, shape = AppShapes.ButtonRounded) {
                            Text(stringResource(android.R.string.ok))
                        }
                    }
                }
            }
        }
        if (!firstLaunch) Text(stringResource(R.string.device_permission_email_note), style = MaterialTheme.typography.bodySmall)
    }

    if (notificationDisclosure) AlertDialog(
        onDismissRequest = { notificationDisclosure = false },
        title = { Text(stringResource(R.string.device_permission_notification_access)) },
        text = { Text(stringResource(R.string.device_permission_notification_access_use)) },
        confirmButton = {
            TextButton(onClick = {
                notificationDisclosure = false
                openNotificationAccess()
            }) { Text(stringResource(R.string.device_permission_settings)) }
        },
        dismissButton = {
            TextButton(onClick = {
                notificationDisclosure = false
                markReviewed(DeviceSetupPermission.NOTIFICATION_ACCESS)
            }) { Text(stringResource(R.string.device_permission_skip_step)) }
        },
    )

    // Display the same disclosure as the original card before opening Android Accessibility.
    if (phoneDisclosure) AlertDialog(
        onDismissRequest = { phoneDisclosure = false },
        title = { Text(stringResource(R.string.phone_permission_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.phone_permission_disclosure))
                Text(stringResource(R.string.phone_permission_find_service, stringResource(R.string.phone_use_accessibility_label)))
                Text(stringResource(R.string.phone_permission_character_requirement))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                phoneDisclosure = false
                markReviewed(DeviceSetupPermission.PHONE_CONTROL)
                openPhoneAccessibilitySettings(context)
            }) { Text(stringResource(R.string.phone_permission_open)) }
        },
        dismissButton = {
            TextButton(onClick = {
                phoneDisclosure = false
                markReviewed(DeviceSetupPermission.PHONE_CONTROL)
            }) { Text(stringResource(R.string.device_permission_skip_step)) }
        },
    )
}

@Composable
private fun DevicePermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    request: Boolean,
    showGrantedSettings: Boolean = true,
    actionLabel: String? = null,
    onSetup: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = AppShapes.CardMedium,
        colors = CardDefaults.cardColors(
            containerColor = if (granted) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(if (granted) R.string.device_permission_enabled else R.string.device_permission_off),
                    style = MaterialTheme.typography.labelLarge)
                Text(description, style = MaterialTheme.typography.bodyMedium)
                if (!granted || showGrantedSettings) TextButton(onClick = onSetup, modifier = Modifier.align(Alignment.End)) {
                    Text(actionLabel ?: stringResource(if (granted || !request) R.string.device_permission_settings else R.string.device_permission_request))
                }
            }
        }
    }
}

/** Real status for the tool list; granting remains in the shared permission review. */
@Composable
internal fun rememberNotificationSetupIncomplete(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var revision by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) revision++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return remember(context, revision) {
        !NotificationManagerCompat.from(context).areNotificationsEnabled() ||
            !PermissionChecker.hasNotificationListenerAccess(context)
    }
}
