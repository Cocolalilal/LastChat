package me.rerere.rikkahub.ui.pages.security

import kotlinx.serialization.Serializable

@Serializable
enum class LockType {
    PIN,
    PATTERN,
    PASSWORD,
}

@Serializable
data class LockCredential(
    val lockType: LockType = LockType.PIN,
    val credentialHash: String = "",
) {
    val hasCredential: Boolean
        get() = credentialHash.isNotBlank()

    fun validate(input: String): Boolean {
        if (!hasCredential) return false
        return SecurityUtils.verifySecret(input, credentialHash)
    }
}

@Serializable
data class LockScreenCustomization(
    /** Show the locked assistant's profile picture or animated avatar on the lock screen. */
    val showAssistantAvatar: Boolean = true,
    /** Show the lock icon above the title. */
    val showLockIcon: Boolean = true,
    /** Show descriptive subtitle text below the title. */
    val showSubtitle: Boolean = true,
    /** Show the "Use another assistant" button on locked assistant screens. */
    val showAssistantSwitcher: Boolean = true,
    /** Show the "Forgot Lock?" recovery link when a security question is configured. */
    val showForgotButton: Boolean = true,
    /** Slightly smaller keypad buttons and tighter vertical spacing. */
    val compactKeypad: Boolean = false,
)

@Serializable
data class SecuritySettings(
    /** Master lock type & hash (used as fallback when a layer/assistant has no custom lock). */
    val lockType: LockType = LockType.PIN,
    val credentialHash: String = "",

    /** Layer 1: Locks the entire LastChat application. */
    val appLockEnabled: Boolean = false,
    val appLockCredential: LockCredential? = null,
    val appLockTimeoutMinutes: Int? = null,

    /** Layer 2: Assistant IDs (UUID strings) that require unlocking before opening chat. */
    val lockedAssistantIds: Set<String> = emptySet(),
    /** Optional unique lock credential per assistant ID. */
    val assistantCredentials: Map<String, LockCredential> = emptyMap(),
    /** Optional unique auto-lock timeout per assistant ID (0 = immediate, Int.MAX_VALUE = until screen off). */
    val assistantTimeouts: Map<String, Int> = emptyMap(),

    /** Layer 3: Global toggle locking assistant settings pages for all assistants. */
    val lockAllAssistantSettings: Boolean = false,
    /** Layer 3: Individual assistant IDs whose settings page requires unlocking. */
    val lockedAssistantSettingsIds: Set<String> = emptySet(),
    /** Optional unique lock credential for global assistant settings. */
    val assistantSettingsCredential: LockCredential? = null,
    /** Optional unique timeout for global assistant settings. */
    val assistantSettingsGlobalTimeoutMinutes: Int? = null,
    /** Optional unique lock credential per assistant settings page. */
    val assistantSettingsCredentials: Map<String, LockCredential> = emptyMap(),
    /** Optional unique auto-lock timeout per assistant settings page. */
    val assistantSettingsTimeouts: Map<String, Int> = emptyMap(),

    /** Layer 4: Locks the Data Backup / Import & Export page. */
    val dataBackupLockEnabled: Boolean = false,
    val dataBackupCredential: LockCredential? = null,
    val dataBackupTimeoutMinutes: Int? = null,

    /** Layer 4: Per-assistant Creative Studio, Media & Library lock (independent of chat and settings locks). */
    val lockedAssistantMediaIds: Set<String> = emptySet(),
    val assistantMediaCredentials: Map<String, LockCredential> = emptyMap(),
    val assistantMediaTimeouts: Map<String, Int> = emptyMap(),
    /** When enabled for an assistant, its Studio & Library stay unlocked until app close or switching assistants. */
    val mediaLockOnlyOnSwitchOrCloseIds: Set<String> = emptySet(),
    /** Assistant IDs granted access to the Environmental Variables vault (previously Browser Secrets). */
    val envVaultAssistantIds: Set<String> = emptySet(),

    /** Default global timeout duration in minutes (0 = immediate, Int.MAX_VALUE = until screen off). */
    val unlockTimeoutMinutes: Int = 0,
    /** Automatically unlock as soon as the entered PIN matches the stored credential. */
    val autoUnlockEnabled: Boolean = true,
    /** Disable tactile vibration feedback on keypad / pattern dots. */
    val disableHaptics: Boolean = false,
    /** Security recovery question shown in "Forgot Lock?" dialog. */
    val securityQuestion: String = "",
    /** Salted SHA-256 hash of the normalized recovery answer. */
    val securityAnswerHash: String = "",
    /** Whether the recovery answer match is case-sensitive. */
    val securityAnswerCaseSensitive: Boolean = false,
    /** Visual customization tweaks for lock screens. */
    val customization: LockScreenCustomization = LockScreenCustomization(),
) {
    val masterCredential: LockCredential
        get() = LockCredential(lockType = lockType, credentialHash = credentialHash)

    val hasCredential: Boolean
        get() = credentialHash.isNotBlank()

    val hasAnyCredential: Boolean
        get() = hasCredential ||
            (appLockCredential?.hasCredential == true) ||
            assistantCredentials.values.any { it.hasCredential } ||
            (assistantSettingsCredential?.hasCredential == true) ||
            assistantSettingsCredentials.values.any { it.hasCredential } ||
            (dataBackupCredential?.hasCredential == true) ||
            assistantMediaCredentials.values.any { it.hasCredential }

    val hasRecoveryQuestion: Boolean
        get() = securityQuestion.isNotBlank() && securityAnswerHash.isNotBlank()

    fun effectiveAppCredential(): LockCredential {
        return appLockCredential?.takeIf { it.hasCredential } ?: masterCredential
    }

    fun effectiveAssistantCredential(assistantId: String): LockCredential {
        return assistantCredentials[assistantId]?.takeIf { it.hasCredential } ?: masterCredential
    }

    fun effectiveAssistantSettingsCredential(assistantId: String): LockCredential {
        return assistantSettingsCredentials[assistantId]?.takeIf { it.hasCredential }
            ?: assistantSettingsCredential?.takeIf { it.hasCredential }
            ?: masterCredential
    }

    fun effectiveDataBackupCredential(): LockCredential {
        return dataBackupCredential?.takeIf { it.hasCredential } ?: masterCredential
    }

    fun effectiveAssistantMediaCredential(assistantId: String): LockCredential {
        return assistantMediaCredentials[assistantId]?.takeIf { it.hasCredential } ?: masterCredential
    }

    fun effectiveAppTimeoutMinutes(): Int {
        return appLockTimeoutMinutes ?: unlockTimeoutMinutes
    }

    fun effectiveAssistantTimeoutMinutes(assistantId: String): Int {
        return assistantTimeouts[assistantId] ?: unlockTimeoutMinutes
    }

    fun effectiveAssistantSettingsTimeoutMinutes(assistantId: String): Int {
        return assistantSettingsTimeouts[assistantId]
            ?: assistantSettingsGlobalTimeoutMinutes
            ?: unlockTimeoutMinutes
    }

    fun effectiveDataBackupTimeoutMinutes(): Int {
        return dataBackupTimeoutMinutes ?: unlockTimeoutMinutes
    }

    fun effectiveAssistantMediaTimeoutMinutes(assistantId: String): Int {
        return assistantMediaTimeouts[assistantId] ?: unlockTimeoutMinutes
    }

    fun isAppLockActive(): Boolean {
        return appLockEnabled && effectiveAppCredential().hasCredential
    }

    fun isAssistantLocked(assistantId: String): Boolean {
        return assistantId in lockedAssistantIds && effectiveAssistantCredential(assistantId).hasCredential
    }

    fun isAssistantSettingsLocked(assistantId: String): Boolean {
        val enabled = lockAllAssistantSettings || assistantId in lockedAssistantSettingsIds
        return enabled && effectiveAssistantSettingsCredential(assistantId).hasCredential
    }

    fun isDataBackupLocked(): Boolean {
        return dataBackupLockEnabled && effectiveDataBackupCredential().hasCredential
    }

    fun isAssistantMediaLocked(assistantId: String): Boolean {
        return assistantId in lockedAssistantMediaIds && effectiveAssistantMediaCredential(assistantId).hasCredential
    }

    fun validateCredential(input: String): Boolean {
        return masterCredential.validate(input)
    }

    fun validateRecoveryAnswer(answer: String): Boolean {
        if (!hasRecoveryQuestion) return false
        return SecurityUtils.verifyAnswer(answer, securityAnswerHash, securityAnswerCaseSensitive)
    }
}

val LOCK_TIMEOUT_OPTIONS: List<Int> = listOf(0, 1, 5, 15, 30, 60, Int.MAX_VALUE)

fun formatTimeoutDuration(minutes: Int): String = when (minutes) {
    0 -> "Immediately"
    1 -> "1 minute"
    60 -> "1 hour"
    Int.MAX_VALUE -> "Until screen off"
    else -> "$minutes minutes"
}

val PRESET_SECURITY_QUESTIONS: List<String> = listOf(
    "What was the name of your first pet?",
    "What city were you born in?",
    "What is your favorite book or movie?",
    "What was the name of your elementary school?",
    "What is a memorable word only you know?",
)
