package me.rerere.rikkahub.ui.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.data.browser.BrowserSecretKind
import me.rerere.rikkahub.data.browser.BrowserSecretsStore
import me.rerere.rikkahub.data.browser.EnvSecretRequestGate
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.ui.pages.security.AppLockOverlayGate
import org.koin.compose.koinInject

/**
 * Inline status banner rendered while an `env_request` tool call is waiting for user input.
 */
@Composable
fun EnvSecretWaitingCard(
    modifier: Modifier = Modifier,
) {
    val pending by EnvSecretRequestGate.pending.collectAsState()
    val req = pending ?: return
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Waiting for you to enter a secret for ${req.key}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { EnvSecretRequestGate.cancel(req.id) }) {
                    Text("Cancel")
                }
            }
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

/**
 * Master-lock-gated masked modal for `env_request`.
 * Writes the entered value straight to [BrowserSecretsStore] and completes the gate
 * with only the key metadata — never returning or logging the secret value.
 */
@Composable
fun EnvSecretRequestDialogHost() {
    val pending by EnvSecretRequestGate.pending.collectAsState()
    val req = pending ?: return

    val secretsStore = koinInject<BrowserSecretsStore>()
    val settingsStore = koinInject<SettingsStore>()
    val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle()
    val securitySettings = settings.securitySettings

    var unlocked by remember(req.id, securitySettings.hasCredential) {
        mutableStateOf(!securitySettings.hasCredential)
    }

    if (securitySettings.hasCredential && !unlocked) {
        AppLockOverlayGate(
            securitySettings = securitySettings,
            credential = securitySettings.masterCredential,
            title = "Environmental Variables",
            subtitle = "Enter your master lock to save ${req.key}",
            showCloseButton = true,
            onClose = { EnvSecretRequestGate.cancel(req.id) },
            onUnlocked = { unlocked = true },
        )
        return
    }

    var value by remember(req.id) { mutableStateOf("") }
    var reveal by remember(req.id) { mutableStateOf(false) }
    var errorMessage by remember(req.id) { mutableStateOf<String?>(null) }
    var saving by remember(req.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {
            if (!saving) {
                value = ""
                EnvSecretRequestGate.cancel(req.id)
            }
        },
        icon = {
            Icon(
                imageVector = if (req.alreadyExists) Icons.Rounded.WarningAmber else Icons.Rounded.Key,
                contentDescription = null,
            )
        },
        title = {
            Text(if (req.alreadyExists) "Overwrite existing secret?" else "Enter secret")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = req.key,
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }

                if (!req.label.isNullOrBlank()) {
                    Text(
                        text = req.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
                if (!req.hint.isNullOrBlank()) {
                    Text(
                        text = req.hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (req.alreadyExists) {
                    Text(
                        text = "A secret named ${req.key} already exists in the vault. Saving will overwrite it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                OutlinedTextField(
                    value = value,
                    onValueChange = {
                        value = it
                        errorMessage = null
                    },
                    label = { Text("Secret value") },
                    singleLine = true,
                    enabled = !saving,
                    visualTransformation = if (reveal) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { reveal = !reveal }) {
                            Icon(
                                imageVector = if (reveal) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (reveal) "Hide value" else "Show value",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "Saved directly to the encrypted vault. The assistant only receives {{SECRET:${req.key}}}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = value.isNotEmpty() && !saving,
                onClick = {
                    saving = true
                    errorMessage = null
                    val result = secretsStore.saveSecret(
                        key = req.key,
                        value = value,
                        domain = req.domain.orEmpty(),
                        kind = BrowserSecretKind.ENV_SECRET,
                        note = req.note.orEmpty(),
                        savedByAgent = true,
                        overwrite = true,
                    )
                    result.fold(
                        onSuccess = { meta ->
                            value = ""
                            EnvSecretRequestGate.completeSaved(req.id, meta.key)
                        },
                        onFailure = { err ->
                            saving = false
                            errorMessage = err.message ?: "Failed to save secret"
                        },
                    )
                },
            ) {
                Text(if (req.alreadyExists) "Overwrite" else "Save")
            }
        },
        dismissButton = {
            TextButton(
                enabled = !saving,
                onClick = {
                    value = ""
                    EnvSecretRequestGate.cancel(req.id)
                },
            ) {
                Text("Cancel")
            }
        },
    )
}
