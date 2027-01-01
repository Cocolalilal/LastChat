package me.rerere.rikkahub.ui.browser

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.data.browser.BrowserSecretKind
import me.rerere.rikkahub.data.browser.BrowserSecretsStore
import me.rerere.rikkahub.data.browser.EnvSecretRequestGate
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.ui.components.ai.AnimatedComposerPopup
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.motion.rememberSystemMotionPolicy
import me.rerere.rikkahub.ui.pages.security.AppLockOverlayGate
import org.koin.compose.koinInject

/**
 * Kept as a no-op so existing callers don't render a redundant banner or progress bar.
 * The quiet inline card is now rendered directly by [EnvSecretRequestDialogHost].
 */
@Composable
fun EnvSecretWaitingCard(
    modifier: Modifier = Modifier,
) {
    // Intentionally empty: env_request now behaves like ask_user with a single inline card.
}

/**
 * Quiet, inline composer card for `env_request` (matching `ask_user` interaction style).
 * Never flashes an AlertDialog popup or countdown progress bar.
 * Still master-lock-gated: if a master lock is configured, shows an inline Unlock button
 * that launches [AppLockOverlayGate] only when tapped. Writes the entered secret directly
 * into [BrowserSecretsStore] and never returns or logs the raw value.
 */
@Composable
fun EnvSecretRequestDialogHost(
    modifier: Modifier = Modifier,
) {
    val pending by EnvSecretRequestGate.pending.collectAsState()
    val secretsStore = koinInject<BrowserSecretsStore>()
    val settingsStore = koinInject<SettingsStore>()
    val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle()
    val securitySettings = settings.securitySettings

    var unlockedRequestId by remember { mutableStateOf<String?>(null) }
    var showUnlockGateForId by remember { mutableStateOf<String?>(null) }

    val activeUnlockReq = pending?.takeIf { it.id == showUnlockGateForId }
    if (activeUnlockReq != null && securitySettings.hasCredential) {
        AppLockOverlayGate(
            securitySettings = securitySettings,
            credential = securitySettings.masterCredential,
            title = "Environmental Variables",
            subtitle = "Enter your master lock to save ${activeUnlockReq.key}",
            showCloseButton = true,
            onClose = { showUnlockGateForId = null },
            onUnlocked = {
                unlockedRequestId = activeUnlockReq.id
                showUnlockGateForId = null
            },
        )
        return
    }

    AnimatedComposerPopup(
        state = pending,
        keyFor = { it.id },
        modifier = modifier.padding(horizontal = 12.dp),
    ) { req, isCurrent ->
        val isUnlocked = !securitySettings.hasCredential || unlockedRequestId == req.id
        EnvSecretInlineCardContent(
            req = req,
            enabled = isCurrent(),
            isUnlocked = isUnlocked,
            onRequestUnlock = {
                if (isCurrent()) showUnlockGateForId = req.id
            },
            onCancel = {
                if (isCurrent()) {
                    showUnlockGateForId = null
                    EnvSecretRequestGate.cancel(req.id)
                }
            },
            onSave = { value, onResult ->
                if (!isCurrent()) return@EnvSecretInlineCardContent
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
                        onResult(null)
                        unlockedRequestId = null
                        EnvSecretRequestGate.completeSaved(req.id, meta.key)
                    },
                    onFailure = { err ->
                        onResult(err.message ?: "Failed to save secret")
                    },
                )
            },
        )
    }
}

@Composable
private fun EnvSecretInlineCardContent(
    req: EnvSecretRequestGate.PendingRequest,
    enabled: Boolean,
    isUnlocked: Boolean,
    onRequestUnlock: () -> Unit,
    onCancel: () -> Unit,
    onSave: (value: String, onError: (String?) -> Unit) -> Unit,
) {
    val haptics = rememberPremiumHaptics(enabled = LocalSettings.current.displaySetting.enableUIHaptics)
    val reduced = rememberSystemMotionPolicy().reduceMotion

    var value by remember(req.id) { mutableStateOf("") }
    var reveal by remember(req.id) { mutableStateOf(false) }
    var errorMessage by remember(req.id) { mutableStateOf<String?>(null) }
    var saving by remember(req.id) { mutableStateOf(false) }

    val closeInteraction = remember { MutableInteractionSource() }
    val closePressed by closeInteraction.collectIsPressedAsState()
    val closeCorner by animateDpAsState(
        targetValue = if (closePressed) 17.dp else 11.dp,
        animationSpec = if (reduced) snap() else spring(0.62f, 780f),
        label = "envCloseCorner",
    )
    val closeRotation by animateFloatAsState(
        targetValue = if (closePressed) 90f else 0f,
        animationSpec = if (reduced) snap() else spring(0.62f, 780f),
        label = "envCloseRot",
    )
    val closeBg by animateColorAsState(
        targetValue = if (closePressed) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = if (reduced) snap() else spring(1.0f, 1600f),
        label = "envCloseBg",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header row matching ask_user Relay Expressive styling
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (req.alreadyExists) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (req.alreadyExists) Icons.Rounded.WarningAmber else Icons.Rounded.Key,
                        contentDescription = null,
                        tint = if (req.alreadyExists) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (req.alreadyExists) "Overwrite existing secret?" else "Add secret to vault",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = req.key,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                onClick = {
                    if (!saving) {
                        haptics.perform(HapticPattern.Tick)
                        value = ""
                        onCancel()
                    }
                },
                enabled = enabled && !saving,
                shape = RoundedCornerShape(closeCorner),
                color = closeBg,
                interactionSource = closeInteraction,
                modifier = Modifier
                    .size(34.dp)
                    .graphicsLayer { rotationZ = closeRotation },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel",
                        tint = if (closePressed) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Optional label / hint / overwrite notice
        if (!req.label.isNullOrBlank() || !req.hint.isNullOrBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (!req.label.isNullOrBlank()) {
                    Text(
                        text = req.label,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (!req.hint.isNullOrBlank()) {
                    Text(
                        text = req.hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (req.alreadyExists) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${req.key} already exists in your vault. Saving will overwrite it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        if (!isUnlocked) {
            // Master-lock gated quietly inline — opens full gate only when tapped
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    enabled = enabled,
                    onClick = {
                        haptics.perform(HapticPattern.Tick)
                        onCancel()
                    },
                ) {
                    Text("Cancel")
                }
                Button(
                    enabled = enabled,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    onClick = {
                        haptics.perform(HapticPattern.Pop)
                        onRequestUnlock()
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Unlock & enter",
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = value,
                onValueChange = {
                    value = it
                    errorMessage = null
                },
                placeholder = { Text("Enter secret value") },
                singleLine = true,
                enabled = enabled && !saving,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                ),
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
                text = "Saved directly to your encrypted vault. Only {{SECRET:${req.key}}} is shared.",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    enabled = enabled && !saving,
                    onClick = {
                        haptics.perform(HapticPattern.Tick)
                        value = ""
                        onCancel()
                    },
                ) {
                    Text("Cancel")
                }
                Button(
                    enabled = enabled && value.isNotEmpty() && !saving,
                    shape = CircleShape,
                    colors = if (req.alreadyExists) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    onClick = {
                        haptics.perform(HapticPattern.Pop)
                        saving = true
                        errorMessage = null
                        val secretToSave = value
                        onSave(secretToSave) { err ->
                            if (err != null) {
                                saving = false
                                errorMessage = err
                            } else {
                                value = ""
                            }
                        }
                    },
                ) {
                    Text(if (req.alreadyExists) "Overwrite" else "Save")
                }
            }
        }
    }
}
