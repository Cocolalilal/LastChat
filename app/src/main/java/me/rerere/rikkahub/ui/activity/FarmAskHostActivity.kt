package me.rerere.rikkahub.ui.activity

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.ramagro.ai.FarmAskDraftContract
import me.rerere.rikkahub.RouteActivity
import me.rerere.rikkahub.share.ResolvedSharePayload
import me.rerere.rikkahub.share.putResolvedSharePayload

/** Non-exported, same-app reviewed text handoff. The existing ShareHandler chooses a character,
 * then populates its normal editable composer. No request or credential is used by this bridge. */
class FarmAskHostActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getStringExtra(FarmAskDraftContract.EXTRA_TEXT)
        if (savedInstanceState == null && intent.action == FarmAskDraftContract.ACTION && FarmAskDraftContract.validDraft(text)) {
            startActivity(Intent(this, RouteActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putResolvedSharePayload(ResolvedSharePayload(text = text!!, mimeType = "text/plain", attachments = emptyList()))
            })
        }
        finish()
    }
}
