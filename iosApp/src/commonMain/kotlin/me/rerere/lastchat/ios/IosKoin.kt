package me.rerere.lastchat.ios

import me.rerere.ai.generation.PortableConversationStore
import org.koin.core.context.loadKoinModules
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

/**
 * Registers the iOS conversation store. The store is the JSON file store:
 * Room's Android adapter cannot be constructed without the Room database.
 */
internal fun installIosConversationStore(store: PortableConversationStore) {
    val conversationModule = module {
        single<PortableConversationStore> { store }
    }
    if (KoinPlatformTools.defaultContext().getOrNull() == null) {
        startKoin { modules(conversationModule) }
    } else {
        loadKoinModules(conversationModule)
    }
}
