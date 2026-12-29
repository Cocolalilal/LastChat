package me.rerere.rikkahub.phoneuse

/** Android's per-device grant and per-character tool selection are deliberately independent. */
internal enum class PhonePermissionStatus {
    UNSUPPORTED, OFF, WAITING, CONNECTED;
    companion object {
        fun resolve(supported: Boolean, connected: Boolean, listedEnabled: Boolean): PhonePermissionStatus = when {
            !supported -> UNSUPPORTED
            connected -> CONNECTED
            listedEnabled -> WAITING
            else -> OFF
        }
    }
}
