package com.ramagro.ai

import android.content.Context
import com.ramagro.ai.data.local.RamAgroDatabase
import com.ramagro.ai.data.local.UserPrefsStore
import com.ramagro.ai.data.remote.ZeroCostApiService
import com.ramagro.ai.data.repository.AgriRepository

/** Initialized on first entry. LastChat keeps its own Application, DB, DI, and credentials. */
internal object FarmServices {
    @Volatile private var instance: AgriRepository? = null
    fun get(context: Context): AgriRepository = instance ?: synchronized(this) {
        instance ?: run {
            val app = context.applicationContext
            val db = RamAgroDatabase.getInstance(app)
            AgriRepository(db, UserPrefsStore(app), ZeroCostApiService(db.weatherCacheDao()))
        }.also { instance = it }
    }
}
