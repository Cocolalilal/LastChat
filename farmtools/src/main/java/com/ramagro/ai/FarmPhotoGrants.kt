package com.ramagro.ai

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Only the specific image explicitly selected in Android's picker; no media/storage permission. */
internal object FarmPhotoGrants {
    fun retain(context: Context, value: String) {
        if (!value.startsWith("content://")) return
        try {
            context.contentResolver.takePersistableUriPermission(Uri.parse(value), Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) { /* Some picker providers grant only a temporary URI. */ }
    }
}
