package me.rerere.search

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Serializable
data class SearchCommonOptions(
    val resultSize: Int = 5
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SearchResult(
    val answer: String? = null,
    val items: List<SearchResultItem>,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val images: List<SearchResultImage> = emptyList(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val intent: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val usedBackends: List<String> = emptyList(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val note: String? = null,
) {
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    data class SearchResultItem(
        val title: String,
        val url: String,
        val text: String,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val source: String? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val publishedAt: String? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    data class SearchResultImage(
        val url: String,
        val title: String = "",
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val thumbnailUrl: String? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val sourcePageUrl: String? = null,
        @SerialName("markdown_image")
        val markdownImage: String = "",
    )
}

@Serializable
data class ScrapedResult(
    val urls: List<ScrapedResultUrl>,
)

@Serializable
data class ScrapedResultUrl(
    val url: String,
    val content: String,
    val metadata: ScrapedResultMetadata? = null,
)

@Serializable
data class ScrapedResultMetadata(
    val title: String? = null,
    val description: String? = null,
    val language: String? = null,
)

@Serializable
sealed class SearchServiceOptions {
    abstract val id: Uuid

    companion object {
        val DEFAULT = KeylessOptions()

        val TYPES = mapOf(
            KeylessOptions::class to "Keyless",
            BingLocalOptions::class to "Bing",
            ZhipuOptions::class to "智谱",
            TavilyOptions::class to "Tavily",
            ExaOptions::class to "Exa",
            SearXNGOptions::class to "SearXNG",
            LinkUpOptions::class to "LinkUp",
            BraveOptions::class to "Brave",
            MetasoOptions::class to "秘塔",
            OllamaOptions::class to "Ollama",
            PerplexityOptions::class to "Perplexity",
            FirecrawlOptions::class to "Firecrawl",
            JinaOptions::class to "Jina",
            BochaOptions::class to "博查",
            NanoGPTOptions::class to "NanoGPT",
            GrokOptions::class to "Grok",
            VeniceOptions::class to "Venice",
        )
    }

    @Serializable
    @SerialName("keyless")
    class KeylessOptions(
        override val id: Uuid = Uuid.random()
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("bing_local")
    class BingLocalOptions(
        override val id: Uuid = Uuid.random()
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("zhipu")
    data class ZhipuOptions(
        override val id: Uuid = Uuid.random(),
        val apiKey: String = "",
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("tavily")
    data class TavilyOptions(
        override val id: Uuid = Uuid.random(),
        val apiKey: String = "",
        val depth: String = "advanced",
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("exa")
    data class ExaOptions(
        override val id: Uuid = Uuid.random(),
        val apiKey: String = ""
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("searxng")
    data class SearXNGOptions(
        override val id: Uuid = Uuid.random(),
        val url: String = "",
        val engines: String = "",
        val language: String = "",
        val username: String = "",
        val password: String = "",
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("linkup")
    data class LinkUpOptions(
        override val id: Uuid = Uuid.random(),
        val apiKey: String = "",
        val depth: String = "standard",
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("brave")
    data class BraveOptions(
        override val id: Uuid = Uuid.random(),
        val apiKey: String = "",
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("metaso")
    data class MetasoOptions(
        override val id: Uuid = Uuid.random(),
        val apiKey: String = "",
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("ollama")
    data class OllamaOptions(
        override val id: Uuid = Uuid.random(),
        val apiKey: String = "",
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("perplexity")
    data class PerplexityOptions(
        override val id: Uuid = Uuid.random(),
        val apiKey: String = "",
        val maxTokensPerPage: Int? = 1024,
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("firecrawl")
    data class FirecrawlOptions(
        override val id: Uuid = Uuid.random(),
        val apiKey: String = "",
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("jina")
    data class JinaOptions(
        override val id: Uuid = Uuid.random(),
        val apiKey: String = "",
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("bocha")
    data class BochaOptions(
        override val id: Uuid = Uuid.random(),
        val apiKey: String = "",
        val summary: Boolean = true,
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("nanogpt")
    data class NanoGPTOptions(
        override val id: Uuid = Uuid.random(),
        val apiKey: String = "",
        val depth: String = "standard",
        val outputType: String = "searchResults",
        val includeImages: Boolean = false,
        val stealthMode: Boolean = false,
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("grok")
    data class GrokOptions(
        override val id: Uuid = Uuid.random(),
        val apiKey: String = "",
        val model: String = "grok-4-1212"
    ) : SearchServiceOptions()

    @Serializable
    @SerialName("venice")
    data class VeniceOptions(
        override val id: Uuid = Uuid.random(),
        val apiKey: String = "",
        val searchProvider: String = "brave",
    ) : SearchServiceOptions()
}
