package me.rerere.ai.provider.providers.venice

import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelPrivacyTier
import me.rerere.common.http.urlHostOrNull

object VeniceEndpoint {
    const val BASE_URL = "https://api.venice.ai/api/v1"
    const val PROVIDER_ID = "e7a4f3b2-9c81-4d5e-a623-8f19c4d7e201"
    const val DEFAULT_BALANCE_API_PATH = "/api_keys/rate_limits"
    const val DEFAULT_BALANCE_RESULT_PATH = "data.balances.USD"

    fun matches(baseUrl: String): Boolean {
        val host = baseUrl.urlHostOrNull()?.lowercase() ?: return false
        return host == "api.venice.ai" || host.endsWith(".venice.ai")
    }

    fun isE2EEModel(model: Model): Boolean {
        return model.privacyTier == ModelPrivacyTier.E2EE ||
            model.modelId.startsWith("e2ee-", ignoreCase = true)
    }
}
