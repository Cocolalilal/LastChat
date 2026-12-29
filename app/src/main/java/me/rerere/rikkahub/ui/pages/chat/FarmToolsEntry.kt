package me.rerere.rikkahub.ui.pages.chat

import android.content.Context
import android.content.Intent
import com.ramagro.ai.FarmToolsActivity

/** A fresh farm session never inherits chat/Weather coordinates or automatically queries any location service. */
internal fun openFarmTools(context: Context) {
    context.startActivity(Intent(context, FarmToolsActivity::class.java))
}
