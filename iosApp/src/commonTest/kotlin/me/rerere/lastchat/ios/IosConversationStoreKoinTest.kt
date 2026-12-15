package me.rerere.lastchat.ios

import kotlin.test.Test
import kotlin.test.assertSame
import kotlinx.serialization.json.Json
import me.rerere.ai.generation.JsonFilePortableConversationStore
import me.rerere.ai.generation.PortableConversationStore
import org.koin.core.context.stopKoin
import org.koin.mp.KoinPlatformTools

class IosConversationStoreKoinTest {
    @Test
    fun koinResolvesTheJsonConversationStore() {
        if (KoinPlatformTools.defaultContext().getOrNull() != null) stopKoin()
        val saved = mutableListOf<ByteArray>()
        val store = JsonFilePortableConversationStore(
            loadBytes = { saved.lastOrNull() },
            saveBytes = { bytes -> saved += bytes },
            json = Json { ignoreUnknownKeys = true },
        )
        installIosConversationStore(store)
        val resolved = KoinPlatformTools.defaultContext().get().get<PortableConversationStore>()
        assertSame(store, resolved)
        stopKoin()
    }
}
