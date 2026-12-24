package me.rerere.rikkahub.ui.pages.security

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Manages the live in-memory unlocked state for the four independent lock layers:
 * 1. Primary app lock ([appUnlocked])
 * 2. Per-assistant chat lock ([unlockedAssistantIds])
 * 3. Per-assistant settings lock ([unlockedAssistantSettingsIds])
 * 4. Data import/export backup lock ([dataBackupUnlocked])
 *
 * Unlocking one layer never unlocks another layer.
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

    @Volatile
    private var lastBackgroundTimestampMs: Long = 0L

    @Volatile
    private var hasLeftAppOnce: Boolean = false

    fun unlockApp() {
        _appUnlocked.value = true
    }

    fun lockApp() {
        _appUnlocked.value = false
    }

    fun unlockAssistant(assistantId: String) {
        _unlockedAssistantIds.update { it + assistantId }
    }

    fun lockAssistant(assistantId: String) {
        _unlockedAssistantIds.update { it - assistantId }
    }

    fun unlockAssistantSettings(assistantId: String) {
        _unlockedAssistantSettingsIds.update { it + assistantId }
    }

    fun lockAssistantSettings(assistantId: String) {
        _unlockedAssistantSettingsIds.update { it - assistantId }
    }

    fun unlockDataBackup() {
        _dataBackupUnlocked.value = true
    }

    fun lockDataBackup() {
        _dataBackupUnlocked.value = false
    }

    fun lockAll() {
        _appUnlocked.value = false
        _unlockedAssistantIds.value = emptySet()
        _unlockedAssistantSettingsIds.value = emptySet()
        _dataBackupUnlocked.value = false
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
        val timeoutMinutes = securitySettings.unlockTimeoutMinutes
        if (timeoutMinutes == Int.MAX_VALUE) return
        val elapsedMs = System.currentTimeMillis() - lastBackgroundTimestampMs
        val timeoutMs = timeoutMinutes * 60_000L
        if (elapsedMs >= timeoutMs) {
            lockAll()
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
