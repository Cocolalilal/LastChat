package me.rerere.rikkahub.ui.activity

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.ramagro.ai.FarmAskDraftContract
import com.ramagro.ai.FarmVisionContract
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.rerere.rikkahub.RouteActivity
import me.rerere.rikkahub.data.repository.ChatAttachmentManager
import me.rerere.rikkahub.share.ResolvedSharePayload
import me.rerere.rikkahub.share.ShareAttachment
import me.rerere.rikkahub.share.putResolvedSharePayload
import java.io.File

/** Non-exported, same-app reviewed handoff. Both paths create an unsent, editable ordinary chat draft. */
class FarmAskHostActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getStringExtra(FarmAskDraftContract.EXTRA_TEXT)
        if (savedInstanceState != null || !FarmAskDraftContract.validDraft(text)) {
            finish()
            return
        }
        when (intent.action) {
            FarmAskDraftContract.ACTION -> {
                openDraft(ResolvedSharePayload(text = text!!, mimeType = "text/plain", attachments = emptyList()))
                finish()
            }
            FarmVisionContract.ACTION -> {
                val dir = File(cacheDir, FarmVisionContract.STAGING_DIR).canonicalFile
                val staged = runCatching {
                    val uri = Uri.parse(intent.getStringExtra(FarmVisionContract.EXTRA_PHOTO) ?: error("Missing photo"))
                    require(uri.scheme == "file" && uri.authority.isNullOrEmpty())
                    File(requireNotNull(uri.path)).canonicalFile.takeIf {
                        it.parentFile == dir && it.name.startsWith("review-") && it.extension == "jpg" &&
                            it.isFile && it.length() in 1..FarmVisionContract.MAX_PHOTO_BYTES
                    } ?: error("Not a reviewed photo")
                }.getOrNull()
                if (staged == null) {
                    showFailure()
                    finish()
                    return
                }
                lifecycleScope.launch {
                    try {
                        val imported = ChatAttachmentManager.importChatFile(Uri.fromFile(staged), "crop-photo.jpg", "image/jpeg")
                            ?: error("Could not attach the reviewed photo")
                        me.rerere.rikkahub.data.ai.FarmVisionOrigin.remember(this@FarmAskHostActivity, imported.uri)
                        openDraft(ResolvedSharePayload(text = text!!, mimeType = "image/jpeg", requiresFarmVision = true,
                            attachments = listOf(ShareAttachment(imported.uri.toString(), "crop-photo.jpg", "image/jpeg"))))
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        showFailure()
                    } finally {
                        staged.delete()
                        finish()
                    }
                }
            }
            else -> finish()
        }
    }
    private fun openDraft(payload: ResolvedSharePayload) {
        startActivity(Intent(this, RouteActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putResolvedSharePayload(payload)
        })
    }
    private fun showFailure() {
        Toast.makeText(this, "Could not prepare AI photo draft / AI फ़ोटो ड्राफ्ट नहीं बन सका", Toast.LENGTH_LONG).show()
    }
}
