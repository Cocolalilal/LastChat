package com.ramagro.ai

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.io.File

/** No network image models. A legacy or imported URL is ignored even if the host's Coil supports HTTP. */
internal fun resolveLocalFarmPhoto(ctx: Context, raw: String): Any? = runCatching {
    val uri = Uri.parse(raw)
    when (uri.scheme) {
        "content" -> uri.takeIf {
            ctx.checkUriPermission(it, Process.myPid(), Process.myUid(), Intent.FLAG_GRANT_READ_URI_PERMISSION) == PackageManager.PERMISSION_GRANTED ||
                ctx.contentResolver.persistedUriPermissions.any { permission -> permission.isReadPermission && permission.uri == it }
        }
        "file" -> {
            if (!uri.authority.isNullOrEmpty()) return@runCatching null
            val f = File(uri.path ?: return@runCatching null).canonicalFile
            val parents = listOf(File(ctx.filesDir, "farm-scans"), File(ctx.cacheDir, "farm-scan-staging"), File(ctx.cacheDir, "scans"))
            f.takeIf { it.isFile && parents.any { parent -> parent.canonicalFile == it.parentFile } }
        }
        else -> null
    }
}.getOrNull()

@Composable internal fun localFarmPhoto(raw: String): Any? {
    val ctx = LocalContext.current
    return remember(raw, ctx) { resolveLocalFarmPhoto(ctx, raw) }
}
