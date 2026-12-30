package me.rerere.rikkahub.ui.pages.chat

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import me.rerere.rikkahub.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class OwnNotice(val title: String, val body: String, val postedAt: Long)

private fun activeOwnNotices(context: Context): List<OwnNotice>? = runCatching {
    // The Android API only returns active notifications posted by this application/UID.
    // Never connect a NotificationListenerService, other applications, or private history.
    val manager = context.getSystemService(NotificationManager::class.java) ?: return null
    manager.activeNotifications.asSequence().filter {
        it.packageName == context.packageName && it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0
    }.sortedByDescending { it.postTime }.take(100).map {
        val extras = it.notification.extras
        OwnNotice(extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().take(200),
            (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
                ?.toString().orEmpty().take(1000), it.postTime)
    }.toList()
}.getOrNull()

@Composable
internal fun AppNoticesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var notifications by remember { mutableStateOf<List<OwnNotice>?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var settingsFailed by remember { mutableStateOf(false) }
    var enabled by remember { mutableStateOf(true) }
    LaunchedEffect(refresh) {
        loaded = false
        notifications = withContext(Dispatchers.IO) { activeOwnNotices(context) }
        enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        loaded = true
    }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_app_notices)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.home_app_notices_explanation), style = MaterialTheme.typography.bodySmall)
                if (!enabled) Text(stringResource(R.string.home_app_notices_disabled))
                when {
                    !loaded -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    notifications == null -> Text(stringResource(R.string.home_app_notices_error))
                    notifications.isNullOrEmpty() -> Text(stringResource(R.string.home_app_notices_empty))
                    else -> notifications.orEmpty().forEach { notice ->
                        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(notice.title.ifBlank { stringResource(R.string.app_name) },
                                    style = MaterialTheme.typography.titleSmall)
                                if (notice.body.isNotBlank()) Text(notice.body, style = MaterialTheme.typography.bodyMedium)
                                Text(android.text.format.DateFormat.getDateFormat(context).format(java.util.Date(notice.postedAt)) +
                                    " · " + android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(notice.postedAt)),
                                    style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                TextButton(onClick = { refresh++ }) { Text(stringResource(R.string.home_app_notices_refresh)) }
                if (settingsFailed) Text(stringResource(R.string.device_permission_open_failed))
            }
        }, confirmButton = {
            TextButton(onClick = {
                settingsFailed = runCatching {
                    context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                }.isFailure
            }) { Text(stringResource(R.string.home_app_notices_settings)) }
        }, dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) } })
}
