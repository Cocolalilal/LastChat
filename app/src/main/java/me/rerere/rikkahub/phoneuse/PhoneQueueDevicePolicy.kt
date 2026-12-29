package me.rerere.rikkahub.phoneuse

import android.app.KeyguardManager
import android.content.Context
import android.os.PowerManager

/** A connected accessibility service alone is not proof the phone is available to its owner. */
internal fun phoneQueueDeviceAttended(context: Context): Boolean = runCatching {
    val power = context.getSystemService(PowerManager::class.java)
    val keyguard = context.getSystemService(KeyguardManager::class.java)
    power?.isInteractive == true && keyguard != null && !keyguard.isDeviceLocked && !keyguard.isKeyguardLocked
}.getOrDefault(false)
