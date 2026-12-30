package me.rerere.rikkahub.phoneuse

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.R
import me.rerere.rikkahub.ui.hooks.rememberAppLifecycleState
import me.rerere.rikkahub.ui.theme.AppShapes
import org.koin.compose.koinInject

/** Only Android's own explicitly opened UI can change this permission. */
internal fun openPhoneAccessibilitySettings(context: Context) {
    // Use the documented public panel, not OEM/private detail intents.
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, R.string.phone_permission_manual_path, Toast.LENGTH_LONG).show()
    }
}

private fun systemServiceEnabled(context: Context): Boolean = runCatching {
    val expected = ComponentName(context, PhoneUseAccessibilityService::class.java)
    context.getSystemService(AccessibilityManager::class.java)
        ?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .orEmpty().any { ComponentName.unflattenFromString(it.id) == expected }
}.getOrDefault(false)

@Composable
internal fun rememberPhonePermissionStatus(): PhonePermissionStatus {
    val context = LocalContext.current
    val manager = koinInject<PhoneUseManager>()
    val controller by manager.controller.collectAsStateWithLifecycle()
    val lifecycle by rememberAppLifecycleState()
    val supported = PhoneUseManager.isSupported
    val connected = controller != null
    val enabled = remember(context, lifecycle, connected) {
        supported && (connected || systemServiceEnabled(context))
    }
    return PhonePermissionStatus.resolve(supported, connected, enabled)
}

/** Visible even before a character has the Phone use tool. No permission is granted by tapping this card. */
@Composable
internal fun PhoneAccessibilityPermissionCard(modifier: Modifier = Modifier, inlineDisclosure: Boolean = false) {
    val context = LocalContext.current
    val permissionStatus = rememberPhonePermissionStatus()
    val supported = permissionStatus != PhonePermissionStatus.UNSUPPORTED
    val connected = permissionStatus == PhonePermissionStatus.CONNECTED
    var disclosure by rememberSaveable { mutableStateOf(false) }
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.35f
    // Maintain contrast even if the user selects the monochrome/AMOLED preset. Text and status
    // communicate exactly the same information as the accent, including for colour-blind readers.
    val container = when {
        !supported -> if (dark) Color(0xFF373044) else Color(0xFFEDE8F4)
        connected -> if (dark) Color(0xFF123F39) else Color(0xFFCCF2E9)
        else -> if (dark) Color(0xFF4D3612) else Color(0xFFFFE9B8)
    }
    val foreground = when {
        !supported -> if (dark) Color(0xFFEDE1F9) else Color(0xFF352D42)
        connected -> if (dark) Color(0xFFB9F3E8) else Color(0xFF063B32)
        else -> if (dark) Color(0xFFFFE4AC) else Color(0xFF422D00)
    }
    val status = stringResource(when (permissionStatus) {
        PhonePermissionStatus.UNSUPPORTED -> R.string.phone_permission_unsupported
        PhonePermissionStatus.CONNECTED -> R.string.phone_permission_connected
        PhonePermissionStatus.WAITING -> R.string.phone_permission_enabled_waiting
        PhonePermissionStatus.OFF -> R.string.phone_permission_off
    })
    Card(
        enabled = supported || !inlineDisclosure,
        onClick = {
            // The first-launch card already displays the full disclosure in place.
            // A user tap opens the real Android panel; no permission is granted here.
            if (inlineDisclosure && supported) openPhoneAccessibilitySettings(context)
            else disclosure = true
        },
        modifier = modifier.fillMaxWidth(),
        shape = AppShapes.CardMedium,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = foreground),
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Accessibility, contentDescription = null, modifier = Modifier.size(26.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(stringResource(R.string.phone_permission_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.phone_permission_service_status,
                    stringResource(R.string.phone_use_accessibility_label), status),
                    style = MaterialTheme.typography.bodyMedium)
                if (inlineDisclosure) {
                    Text(stringResource(if (supported) R.string.phone_permission_disclosure
                        else R.string.phone_permission_older_android), style = MaterialTheme.typography.bodySmall)
                    if (supported) {
                        Text(stringResource(R.string.phone_permission_character_requirement), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.phone_permission_open), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
    if (disclosure) AlertDialog(
        onDismissRequest = { disclosure = false },
        title = { Text(stringResource(R.string.phone_permission_title)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.phone_permission_service_status,
                stringResource(R.string.phone_use_accessibility_label), status))
            if (supported) {
                Text(stringResource(R.string.phone_permission_disclosure))
                Text(stringResource(R.string.phone_permission_find_service,
                    stringResource(R.string.phone_use_accessibility_label)))
                Text(stringResource(R.string.phone_permission_character_requirement))
            } else Text(stringResource(R.string.phone_permission_older_android))
        } },
        confirmButton = { TextButton(onClick = {
            disclosure = false
            if (supported) openPhoneAccessibilitySettings(context)
        }) { Text(stringResource(if (supported) R.string.phone_permission_open else android.R.string.ok)) } },
        dismissButton = {
            if (supported) TextButton(onClick = { disclosure = false }) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}
