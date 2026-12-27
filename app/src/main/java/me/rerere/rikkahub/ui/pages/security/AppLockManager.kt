package me.rerere.rikkahub.ui.pages.security

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import kotlinx.coroutines.flow.MutableStateFlow
import me.rerere.rikkahub.Screen
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages the live in-memory unlocked state and per-target timeouts for the four independent lock layers:
 * 1. Primary app lock ([appUnlocked])
 * 2. Per-assistant chat lock ([unlockedAssistantIds])
 * 3. Per-assistant settings lock ([unlockedAssistantSettingsIds])
 * 4. Data import/export backup lock ([dataBackupUnlocked])
 *
 * Unlocking one layer never unlocks another layer, and leaving a locked screen re-locks it
 * immediately when its effective timeout is 0 (or after its configured timer expires).
 */
object AppLockManager {
    private val _appUnlocked = MutableStateFlow(false)
    val appUnlocked: StateFlow<Boolean> = _appUnlocked.asStateFlow()

    private val _unlockedAssistantIds = MutableStateFlow<Set<String>>(emptySet())
    val unlockedAssistantIds: StateFlow<Set<String>> = _unlockedAssistantIds.asStateFlow()

    private val _unlockedAssistantSettingsIds = MutableStateFlow<Set<String>>(emptySet())
    val unlockedAssistantSettingsIds: StateFlow<Set<String>> = _unlockedAssistantSettingsIds.asStateFlow()

    private val _dataBackupUnlocked = MutableStateFlow(false)
    val dataBackupUnlocked: StateFlow<Boolean> = _dataBackupUnlocked.asStateFlow()

    private val _unlockedAssistantMediaIds = MutableStateFlow<Set<String>>(emptySet())
    val unlockedAssistantMediaIds: StateFlow<Set<String>> = _unlockedAssistantMediaIds.asStateFlow()

    @Volatile
    private var lastBackgroundTimestampMs: Long = 0L

    @Volatile
    private var hasLeftAppOnce: Boolean = false

    @Volatile
    private var lastLeftDataBackupAtMs: Long = 0L

    @Volatile
    private var activeAssistantId: String? = null

    private val lastLeftAssistantAtMs = ConcurrentHashMap<String, Long>()
    private val lastLeftAssistantSettingsAtMs = ConcurrentHashMap<String, Long>()
    private val lastLeftAssistantMediaAtMs = ConcurrentHashMap<String, Long>()

    fun unlockApp() {
        _appUnlocked.value = true
    }

    fun lockApp() {
        _appUnlocked.value = false
    }

    fun unlockAssistant(assistantId: String) {
        lastLeftAssistantAtMs.remove(assistantId)
        _unlockedAssistantIds.update { it + assistantId }
    }

    fun lockAssistant(assistantId: String) {
        lastLeftAssistantAtMs.remove(assistantId)
        _unlockedAssistantIds.update { it - assistantId }
    }

    fun unlockAssistantSettings(assistantId: String) {
        lastLeftAssistantSettingsAtMs.remove(assistantId)
        _unlockedAssistantSettingsIds.update { it + assistantId }
    }

    fun lockAssistantSettings(assistantId: String) {
        lastLeftAssistantSettingsAtMs.remove(assistantId)
        _unlockedAssistantSettingsIds.update { it - assistantId }
    }

    fun unlockAssistantMedia(assistantId: String) {
        lastLeftAssistantMediaAtMs.remove(assistantId)
        _unlockedAssistantMediaIds.update { it + assistantId }
    }

    fun lockAssistantMedia(assistantId: String) {
        lastLeftAssistantMediaAtMs.remove(assistantId)
        _unlockedAssistantMediaIds.update { it - assistantId }
    }

    fun unlockDataBackup() {
        lastLeftDataBackupAtMs = 0L
        _dataBackupUnlocked.value = true
    }

    fun lockDataBackup() {
        lastLeftDataBackupAtMs = 0L
        _dataBackupUnlocked.value = false
    }

    fun lockAll() {
        _appUnlocked.value = false
        _unlockedAssistantIds.value = emptySet()
        _unlockedAssistantSettingsIds.value = emptySet()
        _unlockedAssistantMediaIds.value = emptySet()
        _dataBackupUnlocked.value = false
        lastLeftAssistantAtMs.clear()
        lastLeftAssistantSettingsAtMs.clear()
        lastLeftAssistantMediaAtMs.clear()
        lastLeftDataBackupAtMs = 0L
        activeAssistantId = null
    }

    private fun isExpired(leftAtMs: Long, timeoutMinutes: Int): Boolean {
        if (timeoutMinutes == Int.MAX_VALUE) return false
        if (timeoutMinutes <= 0) return true
        if (leftAtMs == 0L) return false
        return (System.currentTimeMillis() - leftAtMs) >= timeoutMinutes * 60_000L
    }

    /**
     * Marks [assistantId] as the currently active assistant in chat.
     * Re-locks the *previous* assistant only when switching between assistants—
     * visiting Settings, Assistant Settings, or other in-app pages keeps the active assistant unlocked.
     */
    fun onAssistantActive(assistantId: String, securitySettings: SecuritySettings) {
        val previous = activeAssistantId
        if (previous != null && previous != assistantId) {
            onAssistantExited(previous, securitySettings)
            onAssistantMediaExited(previous, securitySettings, forceRelock = true)
        }
        activeAssistantId = assistantId
        onAssistantEntered(assistantId, securitySettings)
    }

    fun onAssistantEntered(assistantId: String, securitySettings: SecuritySettings) {
        val leftAt = lastLeftAssistantAtMs.remove(assistantId) ?: return
        if (isExpired(leftAt, securitySettings.effectiveAssistantTimeoutMinutes(assistantId))) {
            _unlockedAssistantIds.update { it - assistantId }
        }
    }

    fun onAssistantExited(assistantId: String, securitySettings: SecuritySettings) {
        val timeout = securitySettings.effectiveAssistantTimeoutMinutes(assistantId)
        if (timeout <= 0) {
            _unlockedAssistantIds.update { it - assistantId }
            lastLeftAssistantAtMs.remove(assistantId)
        } else {
            lastLeftAssistantAtMs[assistantId] = System.currentTimeMillis()
        }
    }

    fun onAssistantSettingsEntered(assistantId: String, securitySettings: SecuritySettings) {
        val leftAt = lastLeftAssistantSettingsAtMs.remove(assistantId) ?: return
        if (isExpired(leftAt, securitySettings.effectiveAssistantSettingsTimeoutMinutes(assistantId))) {
            _unlockedAssistantSettingsIds.update { it - assistantId }
        }
    }

    fun onAssistantSettingsExited(assistantId: String, securitySettings: SecuritySettings) {
        val timeout = securitySettings.effectiveAssistantSettingsTimeoutMinutes(assistantId)
        if (timeout <= 0) {
            _unlockedAssistantSettingsIds.update { it - assistantId }
            lastLeftAssistantSettingsAtMs.remove(assistantId)
        } else {
            lastLeftAssistantSettingsAtMs[assistantId] = System.currentTimeMillis()
        }
    }

    fun onAssistantMediaEntered(assistantId: String, securitySettings: SecuritySettings) {
        val leftAt = lastLeftAssistantMediaAtMs.remove(assistantId) ?: return
        if (assistantId in securitySettings.mediaLockOnlyOnSwitchOrCloseIds) return
        if (isExpired(leftAt, securitySettings.effectiveAssistantMediaTimeoutMinutes(assistantId))) {
            _unlockedAssistantMediaIds.update { it - assistantId }
        }
    }

    fun onAssistantMediaExited(
        assistantId: String,
        securitySettings: SecuritySettings,
        forceRelock: Boolean = false,
    ) {
        if (!forceRelock && assistantId in securitySettings.mediaLockOnlyOnSwitchOrCloseIds) {
            return
        }
        val timeout = securitySettings.effectiveAssistantMediaTimeoutMinutes(assistantId)
        if (forceRelock || timeout <= 0) {
            _unlockedAssistantMediaIds.update { it - assistantId }
            lastLeftAssistantMediaAtMs.remove(assistantId)
        } else {
            lastLeftAssistantMediaAtMs[assistantId] = System.currentTimeMillis()
        }
    }

    fun onDataBackupEntered(securitySettings: SecuritySettings) {
        val leftAt = lastLeftDataBackupAtMs
        lastLeftDataBackupAtMs = 0L
        if (isExpired(leftAt, securitySettings.effectiveDataBackupTimeoutMinutes())) {
            _dataBackupUnlocked.value = false
        }
    }

    fun onDataBackupExited(securitySettings: SecuritySettings) {
        val timeout = securitySettings.effectiveDataBackupTimeoutMinutes()
        if (timeout <= 0) {
            _dataBackupUnlocked.value = false
            lastLeftDataBackupAtMs = 0L
        } else {
            lastLeftDataBackupAtMs = System.currentTimeMillis()
        }
    }

    fun onAppBackgrounded() {
        lastBackgroundTimestampMs = System.currentTimeMillis()
        hasLeftAppOnce = true
    }

    fun onScreenOff() {
        lockAll()
        lastBackgroundTimestampMs = 0L
    }

    fun onAppForegrounded(securitySettings: SecuritySettings) {
        if (!hasLeftAppOnce || lastBackgroundTimestampMs == 0L) return
        val bgAt = lastBackgroundTimestampMs

        if (isExpired(bgAt, securitySettings.effectiveAppTimeoutMinutes())) {
            _appUnlocked.value = false
        }

        val currentAssistants = _unlockedAssistantIds.value
        val remainingAssistants = currentAssistants.filterNot { id ->
            isExpired(bgAt, securitySettings.effectiveAssistantTimeoutMinutes(id))
        }.toSet()
        if (remainingAssistants.size != currentAssistants.size) {
            _unlockedAssistantIds.value = remainingAssistants
        }

        val currentSettings = _unlockedAssistantSettingsIds.value
        val remainingSettings = currentSettings.filterNot { id ->
            isExpired(bgAt, securitySettings.effectiveAssistantSettingsTimeoutMinutes(id))
        }.toSet()
        if (remainingSettings.size != currentSettings.size) {
            _unlockedAssistantSettingsIds.value = remainingSettings
        }

        val currentMedia = _unlockedAssistantMediaIds.value
        val remainingMedia = currentMedia.filterNot { id ->
            isExpired(bgAt, securitySettings.effectiveAssistantMediaTimeoutMinutes(id))
        }.toSet()
        if (remainingMedia.size != currentMedia.size) {
            _unlockedAssistantMediaIds.value = remainingMedia
        }

        if (_dataBackupUnlocked.value && isExpired(bgAt, securitySettings.effectiveDataBackupTimeoutMinutes())) {
            _dataBackupUnlocked.value = false
        }
    }
}

fun vibrateLockFeedback(context: Context, durationMs: Long) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs)
        }
    } catch (_: Exception) {
        // Ignore missing vibrator hardware
    }
}

/**
 * Returns true when the navigation controller is currently on Creative Studio or any
 * sub-page launched as part of a Creative Studio session (Story Studio, Voice Memos,
 * Image Gen, Creations Library, or Default Models settings).
 * Used to avoid triggering Layer 4's "Immediately" re-lock during in-Studio navigation.
 */
fun NavController.isOnStudioFamilyRoute(): Boolean {
    val dest = currentBackStackEntry?.destination ?: return false
    return dest.hasRoute<Screen.Studio>() ||
        dest.hasRoute<Screen.StoryStudio>() ||
        dest.hasRoute<Screen.VoiceMemos>() ||
        dest.hasRoute<Screen.ImageGen>() ||
        dest.hasRoute<Screen.Library>() ||
        dest.hasRoute<Screen.SettingModels>()
}
