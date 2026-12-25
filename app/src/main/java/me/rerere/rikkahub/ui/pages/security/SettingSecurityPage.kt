package me.rerere.rikkahub.ui.pages.security

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Pattern
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.nav.OneUITopAppBar
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.pages.setting.SettingVM
import me.rerere.rikkahub.ui.pages.setting.components.SettingGroupItem
import me.rerere.rikkahub.ui.pages.setting.components.SettingsGroup
import me.rerere.rikkahub.utils.plus
import org.koin.androidx.compose.koinViewModel

private sealed interface TimeoutTarget {
    data object Global : TimeoutTarget
    data object AppLock : TimeoutTarget
    data class AssistantChat(val assistantId: String, val name: String) : TimeoutTarget
    data object GlobalAssistantSettings : TimeoutTarget
    data class AssistantSettings(val assistantId: String, val name: String) : TimeoutTarget
    data object DataBackup : TimeoutTarget
    data class AssistantMedia(val assistantId: String, val name: String) : TimeoutTarget
}

private sealed interface SetupTarget {
    data object Master : SetupTarget
    data object AppLock : SetupTarget
    data class AssistantChat(val assistantId: String, val name: String) : SetupTarget
    data object GlobalAssistantSettings : SetupTarget
    data class AssistantSettings(val assistantId: String, val name: String) : SetupTarget
    data object DataBackup : SetupTarget
    data class AssistantMedia(val assistantId: String, val name: String) : SetupTarget
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingSecurityPage(
    vm: SettingVM = koinViewModel(),
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val security = settings.securitySettings
    val toaster = LocalToaster.current
    val navController = LocalNavController.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var setupTarget by remember { mutableStateOf<SetupTarget?>(null) }
    var setupInitialType by remember { mutableStateOf(security.lockType) }
    var verifyBeforeAction by remember { mutableStateOf<Pair<LockCredential, () -> Unit>?>(null) }
    var timeoutTarget by remember { mutableStateOf<TimeoutTarget?>(null) }
    var showCustomizationDialog by remember { mutableStateOf(false) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var showRemoveConfirmDialog by remember { mutableStateOf(false) }

    fun updateSecurity(transform: (SecuritySettings) -> SecuritySettings) {
        vm.updateSettings { latest -> latest.copy(securitySettings = transform(latest.securitySettings)) }
    }

    fun requireCredentialIfSet(
        credential: LockCredential = security.masterCredential,
        action: () -> Unit,
    ) {
        if (credential.hasCredential) {
            verifyBeforeAction = credential to action
        } else {
            action()
        }
    }

    fun formatTypeLabel(type: LockType): String = when (type) {
        LockType.PIN -> "PIN"
        LockType.PATTERN -> "Pattern"
        LockType.PASSWORD -> "Password"
    }

    fun openSetup(target: SetupTarget, initialType: LockType = security.lockType) {
        setupInitialType = initialType
        setupTarget = target
    }

    val pendingVerify = verifyBeforeAction
    if (pendingVerify != null) {
        AppLockOverlayGate(
            securitySettings = security,
            credential = pendingVerify.first,
            title = "Verify current lock",
            subtitle = "Confirm to update security settings",
            showCloseButton = true,
            onClose = { verifyBeforeAction = null },
            onUnlocked = {
                val action = pendingVerify.second
                verifyBeforeAction = null
                action()
            },
            onRecovered = {
                val action = pendingVerify.second
                verifyBeforeAction = null
                action()
            },
        )
        return
    }

    val activeTarget = setupTarget
    if (activeTarget != null) {
        LockSetupScreen(
            initialType = setupInitialType,
            disableHaptics = security.disableHaptics,
            onCancel = { setupTarget = null },
            onSave = { type, hash ->
                val newCred = LockCredential(lockType = type, credentialHash = hash)
                when (activeTarget) {
                    SetupTarget.Master -> {
                        updateSecurity { it.copy(lockType = type, credentialHash = hash) }
                        AppLockManager.unlockApp()
                        toaster.show("Master lock saved (${formatTypeLabel(type)})")
                    }

                    SetupTarget.AppLock -> {
                        updateSecurity { it.copy(appLockEnabled = true, appLockCredential = newCred) }
                        AppLockManager.unlockApp()
                        toaster.show("Custom App Lock saved (${formatTypeLabel(type)})")
                    }

                    is SetupTarget.AssistantChat -> {
                        updateSecurity {
                            it.copy(
                                lockedAssistantIds = it.lockedAssistantIds + activeTarget.assistantId,
                                assistantCredentials = it.assistantCredentials + (activeTarget.assistantId to newCred),
                            )
                        }
                        AppLockManager.lockAssistant(activeTarget.assistantId)
                        toaster.show("Custom lock saved for ${activeTarget.name}")
                    }

                    SetupTarget.GlobalAssistantSettings -> {
                        updateSecurity {
                            it.copy(
                                lockAllAssistantSettings = true,
                                assistantSettingsCredential = newCred,
                            )
                        }
                        toaster.show("Custom lock saved for Assistant Settings")
                    }

                    is SetupTarget.AssistantSettings -> {
                        updateSecurity {
                            it.copy(
                                lockedAssistantSettingsIds = it.lockedAssistantSettingsIds + activeTarget.assistantId,
                                assistantSettingsCredentials = it.assistantSettingsCredentials + (activeTarget.assistantId to newCred),
                            )
                        }
                        AppLockManager.lockAssistantSettings(activeTarget.assistantId)
                        toaster.show("Custom settings lock saved for ${activeTarget.name}")
                    }

                    SetupTarget.DataBackup -> {
                        updateSecurity {
                            it.copy(
                                dataBackupLockEnabled = true,
                                dataBackupCredential = newCred,
                            )
                        }
                        AppLockManager.unlockDataBackup()
                        toaster.show("Custom Data & Backup lock saved (${formatTypeLabel(type)})")
                    }

                    is SetupTarget.AssistantMedia -> {
                        updateSecurity {
                            it.copy(
                                lockedAssistantMediaIds = it.lockedAssistantMediaIds + activeTarget.assistantId,
                                assistantMediaCredentials = it.assistantMediaCredentials + (activeTarget.assistantId to newCred),
                            )
                        }
                        AppLockManager.lockAssistantMedia(activeTarget.assistantId)
                        toaster.show("Custom Studio & Media lock saved for ${activeTarget.name}")
                    }
                }
                setupTarget = null
            },
        )
        return
    }

    val activeTimeout = timeoutTarget
    if (activeTimeout != null) {
        val (dialogTitle, currentVal, allowInherit) = when (activeTimeout) {
            TimeoutTarget.Global -> Triple("Default auto-lock interval", security.unlockTimeoutMinutes as Int?, false)
            TimeoutTarget.AppLock -> Triple("App Lock interval", security.appLockTimeoutMinutes, true)
            is TimeoutTarget.AssistantChat -> Triple("${activeTimeout.name} interval", security.assistantTimeouts[activeTimeout.assistantId], true)
            TimeoutTarget.GlobalAssistantSettings -> Triple("Assistant Settings interval", security.assistantSettingsGlobalTimeoutMinutes, true)
            is TimeoutTarget.AssistantSettings -> Triple("${activeTimeout.name} settings interval", security.assistantSettingsTimeouts[activeTimeout.assistantId], true)
            TimeoutTarget.DataBackup -> Triple("Data & Backup interval", security.dataBackupTimeoutMinutes, true)
            is TimeoutTarget.AssistantMedia -> Triple("${activeTimeout.name} media interval", security.assistantMediaTimeouts[activeTimeout.assistantId], true)
        }
        UnlockTimeoutDialog(
            title = dialogTitle,
            currentMinutes = currentVal,
            allowInheritGlobal = allowInherit,
            globalDefaultMinutes = security.unlockTimeoutMinutes,
            onDismiss = { timeoutTarget = null },
            onConfirm = { minutes ->
                when (activeTimeout) {
                    TimeoutTarget.Global -> updateSecurity { it.copy(unlockTimeoutMinutes = minutes ?: 0) }
                    TimeoutTarget.AppLock -> updateSecurity { it.copy(appLockTimeoutMinutes = minutes) }
                    is TimeoutTarget.AssistantChat -> updateSecurity {
                        val updated = if (minutes == null) it.assistantTimeouts - activeTimeout.assistantId
                        else it.assistantTimeouts + (activeTimeout.assistantId to minutes)
                        it.copy(assistantTimeouts = updated)
                    }
                    TimeoutTarget.GlobalAssistantSettings -> updateSecurity { it.copy(assistantSettingsGlobalTimeoutMinutes = minutes) }
                    is TimeoutTarget.AssistantSettings -> updateSecurity {
                        val updated = if (minutes == null) it.assistantSettingsTimeouts - activeTimeout.assistantId
                        else it.assistantSettingsTimeouts + (activeTimeout.assistantId to minutes)
                        it.copy(assistantSettingsTimeouts = updated)
                    }
                    TimeoutTarget.DataBackup -> updateSecurity { it.copy(dataBackupTimeoutMinutes = minutes) }
                    is TimeoutTarget.AssistantMedia -> updateSecurity {
                        val updated = if (minutes == null) it.assistantMediaTimeouts - activeTimeout.assistantId
                        else it.assistantMediaTimeouts + (activeTimeout.assistantId to minutes)
                        it.copy(assistantMediaTimeouts = updated)
                    }
                }
                timeoutTarget = null
            },
        )
    }

    if (showCustomizationDialog) {
        LockScreenCustomizationDialog(
            customization = security.customization,
            onDismiss = { showCustomizationDialog = false },
            onChange = { updated ->
                updateSecurity { it.copy(customization = updated) }
            },
        )
    }

    if (showRecoveryDialog) {
        SecurityQuestionDialog(
            currentQuestion = security.securityQuestion,
            currentCaseSensitive = security.securityAnswerCaseSensitive,
            onDismiss = { showRecoveryDialog = false },
            onSave = { question, answerHash, caseSensitive ->
                updateSecurity {
                    it.copy(
                        securityQuestion = question,
                        securityAnswerHash = answerHash,
                        securityAnswerCaseSensitive = caseSensitive,
                    )
                }
                showRecoveryDialog = false
                toaster.show("Recovery question saved")
            },
            onClear = if (security.hasRecoveryQuestion) {
                {
                    updateSecurity {
                        it.copy(
                            securityQuestion = "",
                            securityAnswerHash = "",
                        )
                    }
                    showRecoveryDialog = false
                    toaster.show("Recovery question removed")
                }
            } else null,
        )
    }

    if (showRemoveConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirmDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Remove all locks?") },
            text = {
                Text("This clears your master lock and all custom locks, and disables every lock layer.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        updateSecurity {
                            it.copy(
                                credentialHash = "",
                                appLockEnabled = false,
                                appLockCredential = null,
                                lockedAssistantIds = emptySet(),
                                assistantCredentials = emptyMap(),
                                lockAllAssistantSettings = false,
                                lockedAssistantSettingsIds = emptySet(),
                                assistantSettingsCredential = null,
                                assistantSettingsCredentials = emptyMap(),
                                dataBackupLockEnabled = false,
                                dataBackupCredential = null,
                            )
                        }
                        AppLockManager.lockAll()
                        AppLockManager.unlockApp()
                        showRemoveConfirmDialog = false
                        toaster.show("All locks removed")
                    },
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirmDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            OneUITopAppBar(
                title = "Security & Privacy",
                navigationIcon = { BackButton() },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        val itemPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding + PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Master Lock Method & Behavior
            item {
                SettingsGroup(title = "Master Lock") {
                    val methodIcon = when (security.lockType) {
                        LockType.PIN -> Icons.Rounded.Pin
                        LockType.PATTERN -> Icons.Rounded.Pattern
                        LockType.PASSWORD -> Icons.Rounded.Password
                    }

                    SettingGroupItem(
                        title = if (security.hasCredential) {
                            "Change master lock (${formatTypeLabel(security.lockType)})"
                        } else {
                            "Set up master lock"
                        },
                        subtitle = if (security.hasCredential) {
                            "Used as default for any layer without a custom lock"
                        } else {
                            "Create a PIN, Pattern, or Password (you can override per layer or assistant below)"
                        },
                        icon = { Icon(methodIcon, null, modifier = Modifier.size(20.dp)) },
                        contentPadding = itemPadding,
                        onClick = {
                            requireCredentialIfSet { openSetup(SetupTarget.Master, security.lockType) }
                        },
                    )

                    SettingGroupItem(
                        title = "Auto-lock interval",
                        subtitle = formatTimeoutDuration(security.unlockTimeoutMinutes),
                        icon = { Icon(AppLockTimerIcon, null, modifier = Modifier.size(20.dp)) },
                        contentPadding = itemPadding,
                        onClick = { timeoutTarget = TimeoutTarget.Global },
                    )

                    SettingGroupItem(
                        title = "Auto-unlock on correct PIN",
                        subtitle = "Unlock immediately without tapping proceed",
                        icon = { Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(20.dp)) },
                        contentPadding = itemPadding,
                        trailing = {
                            Switch(
                                checked = security.autoUnlockEnabled,
                                onCheckedChange = { enabled ->
                                    updateSecurity { it.copy(autoUnlockEnabled = enabled) }
                                },
                            )
                        },
                        onClick = {
                            updateSecurity { it.copy(autoUnlockEnabled = !it.autoUnlockEnabled) }
                        },
                    )

                    SettingGroupItem(
                        title = "Disable haptics",
                        subtitle = "Mute vibration feedback on keypad and pattern dots",
                        icon = { Icon(Icons.Rounded.Vibration, null, modifier = Modifier.size(20.dp)) },
                        contentPadding = itemPadding,
                        trailing = {
                            Switch(
                                checked = security.disableHaptics,
                                onCheckedChange = { enabled ->
                                    updateSecurity { it.copy(disableHaptics = enabled) }
                                },
                            )
                        },
                        onClick = {
                            updateSecurity { it.copy(disableHaptics = !it.disableHaptics) }
                        },
                    )

                    SettingGroupItem(
                        title = "Customize lock screen",
                        subtitle = "Avatar, lock icon, subtitle, switcher, forgot link & compact keypad",
                        icon = { Icon(Icons.Rounded.Palette, null, modifier = Modifier.size(20.dp)) },
                        contentPadding = itemPadding,
                        onClick = { showCustomizationDialog = true },
                    )

                    if (security.hasAnyCredential) {
                        SettingGroupItem(
                            title = "Remove all locks",
                            subtitle = "Disable all lock layers and clear all credentials",
                            icon = {
                                Icon(
                                    Icons.Rounded.LockOpen,
                                    null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            contentPadding = itemPadding,
                            onClick = {
                                requireCredentialIfSet { showRemoveConfirmDialog = true }
                            },
                        )
                    }
                }
            }

            // Layer 1: Primary App Lock
            item {
                val customApp = security.appLockCredential?.takeIf { it.hasCredential }
                val active = security.isAppLockActive()
                SettingsGroup(title = "Layer 1 · App Lock") {
                    SettingGroupItem(
                        title = "Lock entire app",
                        subtitle = when {
                            active && customApp != null -> "Custom ${formatTypeLabel(customApp.lockType)}"
                            active -> "Using master lock"
                            else -> "Primary lock screen shown when opening LastChat"
                        },
                        icon = { Icon(Icons.Rounded.Security, null, modifier = Modifier.size(20.dp)) },
                        contentPadding = itemPadding,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        requireCredentialIfSet(security.effectiveAppCredential()) {
                                            openSetup(SetupTarget.AppLock, security.effectiveAppCredential().lockType)
                                        }
                                    },
                                ) {
                                    Icon(
                                        Icons.Rounded.Tune,
                                        contentDescription = "Set custom App Lock",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(onClick = { timeoutTarget = TimeoutTarget.AppLock }) {
                                    Icon(
                                        AppLockTimerIcon,
                                        contentDescription = "Auto-lock interval",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Switch(
                                    checked = active,
                                    onCheckedChange = { enabled ->
                                        if (enabled && !security.effectiveAppCredential().hasCredential) {
                                            openSetup(SetupTarget.AppLock)
                                        } else {
                                            requireCredentialIfSet(security.effectiveAppCredential()) {
                                                updateSecurity { it.copy(appLockEnabled = enabled) }
                                                if (enabled) AppLockManager.unlockApp()
                                            }
                                        }
                                    },
                                )
                            }
                        },
                        onClick = {
                            if (!security.effectiveAppCredential().hasCredential) {
                                openSetup(SetupTarget.AppLock)
                            } else {
                                val next = !active
                                requireCredentialIfSet(security.effectiveAppCredential()) {
                                    updateSecurity { it.copy(appLockEnabled = next) }
                                    if (next) AppLockManager.unlockApp()
                                }
                            }
                        },
                    )

                    if (active) {
                        SettingGroupItem(
                            title = "Lock app now",
                            subtitle = "Immediately engage all enabled lock layers",
                            icon = { Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(20.dp)) },
                            contentPadding = itemPadding,
                            onClick = { AppLockManager.lockAll() },
                        )
                    }
                }
            }

            // Layer 2: Independent Assistant Lock (with per-assistant custom lock!)
            item {
                SettingsGroup(title = "Layer 2 · Assistant Lock") {
                    if (settings.assistants.isEmpty()) {
                        SettingGroupItem(
                            title = "No assistants",
                            subtitle = "Create an assistant to lock it individually",
                            contentPadding = itemPadding,
                            onClick = {},
                        )
                    } else {
                        settings.assistants.forEach { assistant ->
                            val idStr = assistant.id.toString()
                            val displayName = assistant.name.ifBlank { "Unnamed Assistant" }
                            val customCred = security.assistantCredentials[idStr]?.takeIf { it.hasCredential }
                            val isLocked = security.isAssistantLocked(idStr)

                            SettingGroupItem(
                                title = displayName,
                                subtitle = when {
                                    isLocked && customCred != null -> "Locked · Custom ${formatTypeLabel(customCred.lockType)}"
                                    isLocked -> "Locked · Using master lock"
                                    else -> "Unlocked · Tap sliders icon for custom lock"
                                },
                                icon = {
                                    Icon(
                                        if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        null,
                                        modifier = Modifier.size(20.dp),
                                        tint = if (isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                                contentPadding = itemPadding,
                                trailing = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                val eff = security.effectiveAssistantCredential(idStr)
                                                requireCredentialIfSet(eff) {
                                                    openSetup(SetupTarget.AssistantChat(idStr, displayName), eff.lockType)
                                                }
                                            },
                                        ) {
                                            Icon(
                                                Icons.Rounded.Tune,
                                                contentDescription = "Set custom lock for $displayName",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Switch(
                                            checked = isLocked,
                                            onCheckedChange = { enable ->
                                                val eff = security.effectiveAssistantCredential(idStr)
                                                if (enable && !eff.hasCredential) {
                                                    openSetup(SetupTarget.AssistantChat(idStr, displayName))
                                                } else {
                                                    requireCredentialIfSet(eff) {
                                                        updateSecurity { current ->
                                                            val updated = if (enable) {
                                                                current.lockedAssistantIds + idStr
                                                            } else {
                                                                current.lockedAssistantIds - idStr
                                                            }
                                                            current.copy(lockedAssistantIds = updated)
                                                        }
                                                        if (enable) AppLockManager.lockAssistant(idStr)
                                                    }
                                                }
                                            },
                                        )
                                    }
                                },
                                onClick = {
                                    val eff = security.effectiveAssistantCredential(idStr)
                                    if (!eff.hasCredential) {
                                        openSetup(SetupTarget.AssistantChat(idStr, displayName))
                                    } else {
                                        val next = !isLocked
                                        requireCredentialIfSet(eff) {
                                            updateSecurity { current ->
                                                val updated = if (next) {
                                                    current.lockedAssistantIds + idStr
                                                } else {
                                                    current.lockedAssistantIds - idStr
                                                }
                                                current.copy(lockedAssistantIds = updated)
                                            }
                                            if (next) AppLockManager.lockAssistant(idStr)
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // Layer 3: Independent Assistant Settings Lock
            item {
                val customGlobalSettings = security.assistantSettingsCredential?.takeIf { it.hasCredential }
                val globalActive = security.lockAllAssistantSettings &&
                    (customGlobalSettings != null || security.hasCredential)

                SettingsGroup(title = "Layer 3 · Assistant Settings Lock") {
                    SettingGroupItem(
                        title = "Lock all assistant settings",
                        subtitle = when {
                            globalActive && customGlobalSettings != null -> "Custom ${formatTypeLabel(customGlobalSettings.lockType)}"
                            globalActive -> "Using master lock"
                            else -> "Protect system prompts, memory, and tools for every assistant"
                        },
                        icon = { Icon(Icons.Rounded.AdminPanelSettings, null, modifier = Modifier.size(20.dp)) },
                        contentPadding = itemPadding,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val eff = customGlobalSettings ?: security.masterCredential
                                        requireCredentialIfSet(eff) {
                                            openSetup(SetupTarget.GlobalAssistantSettings, eff.lockType)
                                        }
                                    },
                                ) {
                                    Icon(
                                        Icons.Rounded.Tune,
                                        contentDescription = "Set custom lock for Assistant Settings",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(onClick = { timeoutTarget = TimeoutTarget.GlobalAssistantSettings }) {
                                    Icon(
                                        AppLockTimerIcon,
                                        contentDescription = "Auto-lock interval",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Switch(
                                    checked = globalActive,
                                    onCheckedChange = { enabled ->
                                        val eff = customGlobalSettings ?: security.masterCredential
                                        if (enabled && !eff.hasCredential) {
                                            openSetup(SetupTarget.GlobalAssistantSettings)
                                        } else {
                                            requireCredentialIfSet(eff) {
                                                updateSecurity { it.copy(lockAllAssistantSettings = enabled) }
                                            }
                                        }
                                    },
                                )
                            }
                        },
                        onClick = {
                            val eff = customGlobalSettings ?: security.masterCredential
                            if (!eff.hasCredential) {
                                openSetup(SetupTarget.GlobalAssistantSettings)
                            } else {
                                val next = !globalActive
                                requireCredentialIfSet(eff) {
                                    updateSecurity { it.copy(lockAllAssistantSettings = next) }
                                }
                            }
                        },
                    )

                    if (!security.lockAllAssistantSettings) {
                        settings.assistants.forEach { assistant ->
                            val idStr = assistant.id.toString()
                            val displayName = assistant.name.ifBlank { "Unnamed Assistant" }
                            val customCred = security.assistantSettingsCredentials[idStr]?.takeIf { it.hasCredential }
                            val isLocked = security.isAssistantSettingsLocked(idStr)

                            SettingGroupItem(
                                title = displayName,
                                subtitle = when {
                                    isLocked && customCred != null -> "Settings locked · Custom ${formatTypeLabel(customCred.lockType)}"
                                    isLocked -> "Settings locked · Using master lock"
                                    else -> "Settings unlocked"
                                },
                                icon = {
                                    Icon(
                                        if (isLocked) Icons.Rounded.Key else Icons.Rounded.LockOpen,
                                        null,
                                        modifier = Modifier.size(20.dp),
                                        tint = if (isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                                contentPadding = itemPadding,
                                trailing = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                val eff = security.effectiveAssistantSettingsCredential(idStr)
                                                requireCredentialIfSet(eff) {
                                                    openSetup(SetupTarget.AssistantSettings(idStr, displayName), eff.lockType)
                                                }
                                            },
                                        ) {
                                            Icon(
                                                Icons.Rounded.Tune,
                                                contentDescription = "Set custom settings lock for $displayName",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Switch(
                                            checked = isLocked,
                                            onCheckedChange = { enable ->
                                                val eff = security.effectiveAssistantSettingsCredential(idStr)
                                                if (enable && !eff.hasCredential) {
                                                    openSetup(SetupTarget.AssistantSettings(idStr, displayName))
                                                } else {
                                                    requireCredentialIfSet(eff) {
                                                        updateSecurity { current ->
                                                            val updated = if (enable) {
                                                                current.lockedAssistantSettingsIds + idStr
                                                            } else {
                                                                current.lockedAssistantSettingsIds - idStr
                                                            }
                                                            current.copy(lockedAssistantSettingsIds = updated)
                                                        }
                                                        if (enable) AppLockManager.lockAssistantSettings(idStr)
                                                    }
                                                }
                                            },
                                        )
                                    }
                                },
                                onClick = {
                                    val eff = security.effectiveAssistantSettingsCredential(idStr)
                                    if (!eff.hasCredential) {
                                        openSetup(SetupTarget.AssistantSettings(idStr, displayName))
                                    } else {
                                        val next = !isLocked
                                        requireCredentialIfSet(eff) {
                                            updateSecurity { current ->
                                                val updated = if (next) {
                                                    current.lockedAssistantSettingsIds + idStr
                                                } else {
                                                    current.lockedAssistantSettingsIds - idStr
                                                }
                                                current.copy(lockedAssistantSettingsIds = updated)
                                            }
                                            if (next) AppLockManager.lockAssistantSettings(idStr)
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // Layer 4: Per-Assistant Creative Studio, Media & Library Lock
            item {
                SettingsGroup(title = "Layer 4 · Studio, Media & Library Lock") {
                    settings.assistants.forEach { assistant ->
                        val idStr = assistant.id.toString()
                        val displayName = assistant.name.ifBlank { "Unnamed Assistant" }
                        val customCred = security.assistantMediaCredentials[idStr]?.takeIf { it.hasCredential }
                        val directlyLocked = idStr in security.lockedAssistantMediaIds
                        val isLocked = security.isAssistantMediaLocked(idStr)

                        SettingGroupItem(
                            title = displayName,
                            subtitle = when {
                                directlyLocked && customCred != null -> "Studio, Media & Library locked · Custom ${formatTypeLabel(customCred.lockType)}"
                                directlyLocked -> "Studio, Media & Library locked · Using master lock"
                                else -> "Studio, Media & Library unlocked"
                            },
                            icon = {
                                Icon(
                                    imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            contentPadding = itemPadding,
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            val eff = security.effectiveAssistantMediaCredential(idStr)
                                            requireCredentialIfSet(eff) {
                                                openSetup(SetupTarget.AssistantMedia(idStr, displayName), eff.lockType)
                                            }
                                        },
                                    ) {
                                        Icon(
                                            Icons.Rounded.Tune,
                                            contentDescription = "Set custom media lock for $displayName",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            timeoutTarget = TimeoutTarget.AssistantMedia(idStr, displayName)
                                        },
                                    ) {
                                        Icon(
                                            AppLockTimerIcon,
                                            contentDescription = "Auto-lock interval",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Switch(
                                        checked = directlyLocked,
                                        onCheckedChange = { enabled ->
                                            val eff = security.effectiveAssistantMediaCredential(idStr)
                                            if (enabled && !eff.hasCredential) {
                                                openSetup(SetupTarget.AssistantMedia(idStr, displayName))
                                            } else {
                                                requireCredentialIfSet(eff) {
                                                    updateSecurity { current ->
                                                        val updated = if (enabled) {
                                                            current.lockedAssistantMediaIds + idStr
                                                        } else {
                                                            current.lockedAssistantMediaIds - idStr
                                                        }
                                                        current.copy(lockedAssistantMediaIds = updated)
                                                    }
                                                    if (enabled) AppLockManager.lockAssistantMedia(idStr)
                                                }
                                            }
                                        },
                                    )
                                }
                            },
                            onClick = {
                                val eff = security.effectiveAssistantMediaCredential(idStr)
                                if (!eff.hasCredential) {
                                    openSetup(SetupTarget.AssistantMedia(idStr, displayName))
                                } else {
                                    val next = !directlyLocked
                                    requireCredentialIfSet(eff) {
                                        updateSecurity { current ->
                                            val updated = if (next) {
                                                current.lockedAssistantMediaIds + idStr
                                            } else {
                                                current.lockedAssistantMediaIds - idStr
                                            }
                                            current.copy(lockedAssistantMediaIds = updated)
                                        }
                                        if (next) AppLockManager.lockAssistantMedia(idStr)
                                    }
                                }
                            },
                        )
                        if (directlyLocked) {
                            val onlyOnSwitch = idStr in security.mediaLockOnlyOnSwitchOrCloseIds
                            SettingGroupItem(
                                title = "Keep unlocked until switch or close",
                                subtitle = "Stay unlocked while using $displayName; re-lock when switching assistants or closing the app",
                                contentPadding = itemPadding,
                                trailing = {
                                    Switch(
                                        checked = onlyOnSwitch,
                                        onCheckedChange = { enabled ->
                                            updateSecurity { current ->
                                                val updated = if (enabled) {
                                                    current.mediaLockOnlyOnSwitchOrCloseIds + idStr
                                                } else {
                                                    current.mediaLockOnlyOnSwitchOrCloseIds - idStr
                                                }
                                                current.copy(mediaLockOnlyOnSwitchOrCloseIds = updated)
                                            }
                                        },
                                    )
                                },
                                onClick = {
                                    val next = !onlyOnSwitch
                                    updateSecurity { current ->
                                        val updated = if (next) {
                                            current.mediaLockOnlyOnSwitchOrCloseIds + idStr
                                        } else {
                                            current.mediaLockOnlyOnSwitchOrCloseIds - idStr
                                        }
                                        current.copy(mediaLockOnlyOnSwitchOrCloseIds = updated)
                                    }
                                },
                            )
                        }
                    }
                }
            }


            // Layer 5: Data Backup, Import & Export (moved into Security & Privacy!)
            item {
                val customData = security.dataBackupCredential?.takeIf { it.hasCredential }
                val dataLockActive = security.isDataBackupLocked()

                SettingsGroup(title = "Data, Import & Export") {
                    SettingGroupItem(
                        title = "Lock data import & export",
                        subtitle = when {
                            dataLockActive && customData != null -> "Custom ${formatTypeLabel(customData.lockType)}"
                            dataLockActive -> "Using master lock"
                            else -> "Require unlock before backing up or restoring data"
                        },
                        icon = { Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(20.dp)) },
                        contentPadding = itemPadding,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val eff = security.effectiveDataBackupCredential()
                                        requireCredentialIfSet(eff) {
                                            openSetup(SetupTarget.DataBackup, eff.lockType)
                                        }
                                    },
                                ) {
                                    Icon(
                                        Icons.Rounded.Tune,
                                        contentDescription = "Set custom Data & Backup lock",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(onClick = { timeoutTarget = TimeoutTarget.DataBackup }) {
                                    Icon(
                                        AppLockTimerIcon,
                                        contentDescription = "Auto-lock interval",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Switch(
                                    checked = dataLockActive,
                                    onCheckedChange = { enabled ->
                                        val eff = security.effectiveDataBackupCredential()
                                        if (enabled && !eff.hasCredential) {
                                            openSetup(SetupTarget.DataBackup)
                                        } else {
                                            requireCredentialIfSet(eff) {
                                                updateSecurity { it.copy(dataBackupLockEnabled = enabled) }
                                                if (enabled) AppLockManager.lockDataBackup()
                                            }
                                        }
                                    },
                                )
                            }
                        },
                        onClick = {
                            val eff = security.effectiveDataBackupCredential()
                            if (!eff.hasCredential) {
                                openSetup(SetupTarget.DataBackup)
                            } else {
                                val next = !dataLockActive
                                requireCredentialIfSet(eff) {
                                    updateSecurity { it.copy(dataBackupLockEnabled = next) }
                                    if (next) AppLockManager.lockDataBackup()
                                }
                            }
                        },
                    )

                    SettingGroupItem(
                        title = "Backup, import & export",
                        subtitle = "Manage WebDAV & local backups (upstream-compatible; locks travel with settings)",
                        icon = { Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(20.dp)) },
                        contentPadding = itemPadding,
                        onClick = { navController.navigate(Screen.Backup()) },
                    )

                    SettingGroupItem(
                        title = "Environmental Variables",
                        subtitle = "Master-lock protected vault for browser & agent variables ({{SECRET:KEY}})",
                        icon = { Icon(Icons.Rounded.Key, null, modifier = Modifier.size(20.dp)) },
                        contentPadding = itemPadding,
                        onClick = { navController.navigate(Screen.BrowserSecrets) },
                    )
                }
            }


            // Recovery Question & Answer
            item {
                SettingsGroup(title = "Recovery") {
                    SettingGroupItem(
                        title = if (security.hasRecoveryQuestion) "Update recovery question" else "Set recovery question",
                        subtitle = if (security.hasRecoveryQuestion) {
                            security.securityQuestion
                        } else {
                            "Used to unlock if you forget your PIN, pattern, or password"
                        },
                        icon = { Icon(Icons.Rounded.QuestionAnswer, null, modifier = Modifier.size(20.dp)) },
                        contentPadding = itemPadding,
                        onClick = {
                            requireCredentialIfSet { showRecoveryDialog = true }
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun UnlockTimeoutDialog(
    title: String = "Auto-lock interval",
    currentMinutes: Int?,
    allowInheritGlobal: Boolean = false,
    globalDefaultMinutes: Int = 0,
    onDismiss: () -> Unit,
    onConfirm: (Int?) -> Unit,
) {
    var selectedDuration by remember(currentMinutes) { mutableStateOf(currentMinutes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "How long to keep this lock unlocked after leaving it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (allowInheritGlobal) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedDuration = null }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selectedDuration == null,
                            onClick = { selectedDuration = null },
                        )
                        Text(
                            text = "Use default (${formatTimeoutDuration(globalDefaultMinutes)})",
                            modifier = Modifier.padding(start = 8.dp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                LOCK_TIMEOUT_OPTIONS.forEach { duration ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedDuration = duration }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selectedDuration == duration,
                            onClick = { selectedDuration = duration },
                        )
                        Text(
                            text = formatTimeoutDuration(duration),
                            modifier = Modifier.padding(start = 8.dp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedDuration) }) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun LockScreenCustomizationDialog(
    customization: LockScreenCustomization,
    onDismiss: () -> Unit,
    onChange: (LockScreenCustomization) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Customize Lock Screen") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CustomizationToggleRow(
                    title = "Show assistant avatar",
                    subtitle = "Display profile picture or animated avatar on locked assistant screens",
                    checked = customization.showAssistantAvatar,
                    onCheckedChange = { onChange(customization.copy(showAssistantAvatar = it)) },
                )
                CustomizationToggleRow(
                    title = "Show lock icon",
                    subtitle = "Display the lock icon above the title when no avatar is shown",
                    checked = customization.showLockIcon,
                    onCheckedChange = { onChange(customization.copy(showLockIcon = it)) },
                )
                CustomizationToggleRow(
                    title = "Show subtitle text",
                    subtitle = "Show helper text below the lock screen heading",
                    checked = customization.showSubtitle,
                    onCheckedChange = { onChange(customization.copy(showSubtitle = it)) },
                )
                CustomizationToggleRow(
                    title = "Show assistant switcher",
                    subtitle = "Allow switching to another assistant from a locked chat screen",
                    checked = customization.showAssistantSwitcher,
                    onCheckedChange = { onChange(customization.copy(showAssistantSwitcher = it)) },
                )
                CustomizationToggleRow(
                    title = "Show Forgot Lock link",
                    subtitle = "Show recovery question option when configured",
                    checked = customization.showForgotButton,
                    onCheckedChange = { onChange(customization.copy(showForgotButton = it)) },
                )
                CustomizationToggleRow(
                    title = "Compact keypad",
                    subtitle = "Slightly smaller circular buttons on PIN screens",
                    checked = customization.compactKeypad,
                    onCheckedChange = { onChange(customization.copy(compactKeypad = it)) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

@Composable
private fun CustomizationToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SecurityQuestionDialog(
    currentQuestion: String,
    currentCaseSensitive: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (question: String, answerHash: String, caseSensitive: Boolean) -> Unit,
    onClear: (() -> Unit)? = null,
) {
    var question by remember { mutableStateOf(currentQuestion.ifBlank { PRESET_SECURITY_QUESTIONS.first() }) }
    var answer by remember { mutableStateOf("") }
    var caseSensitive by remember(currentCaseSensitive) { mutableStateOf(currentCaseSensitive) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Recovery Question") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Choose a preset or write your own question.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PRESET_SECURITY_QUESTIONS.forEach { preset ->
                    FilterChip(
                        selected = question == preset,
                        onClick = { question = preset },
                        label = { Text(preset, maxLines = 1) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Security question") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = SecurityUtils.sanitizePassword(it) },
                    label = { Text("Answer") },
                    supportingText = { Text(if (caseSensitive) "Case-sensitive" else "Case-insensitive") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { caseSensitive = !caseSensitive }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Case-sensitive answer",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Switch(
                        checked = caseSensitive,
                        onCheckedChange = { caseSensitive = it },
                    )
                }
                if (onClear != null) {
                    TextButton(onClick = onClear) {
                        Text("Remove recovery question", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(question.trim(), SecurityUtils.hashAnswer(answer, caseSensitive), caseSensitive)
                },
                enabled = question.isNotBlank() && answer.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
