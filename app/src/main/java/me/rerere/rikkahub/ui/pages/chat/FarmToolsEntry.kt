package me.rerere.rikkahub.ui.pages.chat

import android.content.Context
import android.content.Intent
import com.ramagro.ai.FarmToolsActivity
import com.ramagro.ai.FarmHostSetup
import com.ramagro.ai.FarmEntry

/** A fresh farm session never inherits chat/Weather coordinates or automatically queries any location service. */
internal fun openFarmTools(context: Context, entry: FarmEntry = FarmEntry.Home) {
    context.startActivity(Intent(context, FarmToolsActivity::class.java).putExtra(FarmEntry.EXTRA, entry.name)
        .putExtra(FarmHostSetup.EMBEDDED_EXTRA, true))
}
