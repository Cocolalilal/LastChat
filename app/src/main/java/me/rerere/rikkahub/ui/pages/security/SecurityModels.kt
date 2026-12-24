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
data class SecuritySettings(
    /** Master lock type & hash (used as fallback when a layer/assistant has no custom lock). */
    val lockType: LockType = LockType.PIN,
    val credentialHash: String = "",

    /** Layer 1: Locks the entire LastChat application. */
    val appLockEnabled: Boolean = false,
    val appLockCredential: LockCredential? = null,

    /** Layer 2: Assistant IDs (UUID strings) that require unlocking before opening chat. */
    val lockedAssistantIds: Set<String> = emptySet(),
    /** Optional unique lock credential per assistant ID. */
    val assistantCredentials: Map<String, LockCredential> = emptyMap(),

    /** Layer 3: Global toggle locking assistant settings pages for all assistants. */
    val lockAllAssistantSettings: Boolean = false,
    /** Layer 3: Individual assistant IDs whose settings page requires unlocking. */
    val lockedAssistantSettingsIds: Set<String> = emptySet(),
    /** Optional unique lock credential for global assistant settings. */
    val assistantSettingsCredential: LockCredential? = null,
    /** Optional unique lock credential per assistant settings page. */
    val assistantSettingsCredentials: Map<String, LockCredential> = emptyMap(),

    /** Layer 4: Locks the Data Backup / Import & Export page. */
    val dataBackupLockEnabled: Boolean = false,
    val dataBackupCredential: LockCredential? = null,

    /** Timeout duration in minutes before re-locking after leaving the app (0 = immediate, Int.MAX_VALUE = until screen off). */
    val unlockTimeoutMinutes: Int = 0,
    /** Automatically unlock as soon as the entered PIN matches the stored credential. */
    val autoUnlockEnabled: Boolean = true,
    /** Disable tactile vibration feedback on keypad / pattern dots. */
    val disableHaptics: Boolean = false,
    /** Security recovery question shown in "Forgot Lock?" dialog. */
    val securityQuestion: String = "",
    /** Salted SHA-256 hash of the normalized recovery answer. */
    val securityAnswerHash: String = "",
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
            (dataBackupCredential?.hasCredential == true)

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

    fun validateCredential(input: String): Boolean {
        return masterCredential.validate(input)
    }

    fun validateRecoveryAnswer(answer: String): Boolean {
        if (!hasRecoveryQuestion) return false
        return SecurityUtils.verifyAnswer(answer, securityAnswerHash)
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
