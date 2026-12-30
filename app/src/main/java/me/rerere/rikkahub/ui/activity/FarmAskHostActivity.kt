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
import kotlinx.coroutines.flow.first
import me.rerere.ai.provider.isNvidiaAuto
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.datastore.liteAutomaticProvider
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.service.ChatService
import me.rerere.rikkahub.service.ChatPersistenceMode
import me.rerere.rikkahub.ui.pages.setting.hasSetupKey
import org.koin.android.ext.android.inject
import kotlin.uuid.Uuid
import me.rerere.rikkahub.RouteActivity
import me.rerere.rikkahub.data.repository.ChatAttachmentManager
import me.rerere.rikkahub.share.ResolvedSharePayload
import me.rerere.rikkahub.share.ShareAttachment
import me.rerere.rikkahub.share.putResolvedSharePayload
import java.io.File

/** Pure dispatch gate used by the non-exported host before importing or sending a confirmed photo. */
internal fun resolveConfirmedFarmPhotoAssistant(settings: Settings): Assistant? {
    val owner = settings.liteAutomaticProvider() ?: return null
    val auto = owner.models.firstOrNull { it.isNvidiaAuto() } ?: return null
    if (!owner.hasSetupKey()) return null
    val current = settings.getCurrentAssistant()
    return current.takeIf { (it.chatModelId ?: settings.chatModelId) == auto.id }
        ?: settings.assistants.firstOrNull { (it.chatModelId ?: settings.chatModelId) == auto.id }
}

/** Non-exported handoff. Text-only requests stay editable; a confirmed photo may send once directly. */
class FarmAskHostActivity : ComponentActivity() {
    private val settingsStore: SettingsStore by inject()
    private val chatService: ChatService by inject()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getStringExtra(FarmAskDraftContract.EXTRA_TEXT)
        if (savedInstanceState != null || !FarmAskDraftContract.validDraft(text)) {
            finish()
            return
        }
        when (intent.action) {
            FarmAskDraftContract.ACTION -> {
                openDraft(ResolvedSharePayload(text = text!!, mimeType = "text/plain", attachments = emptyList(),
                    reviewedFarmTextDraft = true))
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
                        val direct = intent.getBooleanExtra(FarmVisionContract.EXTRA_CONFIRMED_SEND, false) &&
                            FarmVisionContract.isShortRequest(text!!)
                        if (direct && resolveConfirmedFarmPhotoAssistant(settingsStore.settingsFlow.first { !it.init }) == null) {
                            showMissingNvidia()
                            return@launch
                        }
                        val imported = ChatAttachmentManager.importChatFile(Uri.fromFile(staged), "crop-photo.jpg", "image/jpeg")
                            ?: error("Could not attach the reviewed photo")
                        me.rerere.rikkahub.data.ai.FarmVisionOrigin.remember(this@FarmAskHostActivity, imported.uri)
                        if (direct) {
                            if (FarmVisionContract.wantsPublicReference(text!!)) {
                                me.rerere.rikkahub.data.ai.FarmVisionOrigin.rememberPublicReference(this@FarmAskHostActivity, imported.uri)
                            }
                            openConfirmedPhotoChat(text!!, imported.uri)
                        } else {
                            // Retain older explicit draft behavior; never auto-send a legacy prompt.
                            openDraft(ResolvedSharePayload(text = text!!, mimeType = "image/jpeg", requiresFarmVision = true,
                                attachments = listOf(ShareAttachment(imported.uri.toString(), "crop-photo.jpg", "image/jpeg"))))
                        }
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
    private suspend fun openConfirmedPhotoChat(text: String, photo: Uri) {
        val settings = settingsStore.settingsFlow.first { !it.init }
        val assistant = resolveConfirmedFarmPhotoAssistant(settings)
        if (assistant == null) {
            showMissingNvidia()
            return
        }
        // Do not initialize preset messages, memory, or prior conversations.
        val id = Uuid.random()
        val conversation = Conversation.ofId(id = id, assistantId = assistant.id, messages = emptyList())
        chatService.ensureConversationPersistenceMode(id, ChatPersistenceMode.PERSIST_ON_REPLY)
        chatService.saveConversation(id, conversation, preserveConsolidation = true)
        val content = listOf(UIMessagePart.Text(text), UIMessagePart.Image(photo.toString()))
        chatService.sendMessage(id, content, persistenceMode = ChatPersistenceMode.PERSIST_ON_REPLY,
            userInitiated = true, originalComposerContent = content)
        startActivity(Intent(this, RouteActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(RouteActivity.EXTRA_CONVERSATION_ID, id.toString())
        })
    }

    private fun openDraft(payload: ResolvedSharePayload) {
        startActivity(Intent(this, RouteActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putResolvedSharePayload(payload)
        })
    }
    private fun showMissingNvidia() {
        Toast.makeText(this, "Save your NVIDIA key in Settings → Providers before photo analysis / पहले NVIDIA API key सहेजें", Toast.LENGTH_LONG).show()
    }
    private fun showFailure() {
        Toast.makeText(this, "Could not start photo analysis / AI फ़ोटो जाँच शुरू नहीं हो सकी", Toast.LENGTH_LONG).show()
    }
}
