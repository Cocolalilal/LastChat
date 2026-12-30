package me.rerere.locallm
import android.content.Context

/** No catalog refresh, download, or network requests. Legacy install records remain separate. */
class LiteRtCatalog(@Suppress("unused") private val context: Context) {
    suspend fun catalog(): LocalModelCatalog = LocalModelCatalog()
    suspend fun refresh(): LocalModelCatalog = LocalModelCatalog()
    suspend fun updateFor(installed: InstalledLocalModel): LocalModelMetadata? = null
    fun metadataFor(id: String): LocalModelMetadata? = null
    companion object {
        const val ALLOWLIST_URL = "https://raw.githubusercontent.com/google-ai-edge/gallery/main/model_allowlists/1_0_19.json"
    }
}

internal fun mergeCachedLocalCatalog(
    bundled: LocalModelCatalog,
    cached: LocalModelCatalog?,
): LocalModelCatalog {
    val cachedById = cached?.models.orEmpty().associateBy { it.id }
    return bundled.copy(models = bundled.models.map { meta ->
        cachedById[meta.id]?.takeIf {
            it.hfRepo == meta.hfRepo && it.modelFile == meta.modelFile && it.kind == meta.kind
        } ?: meta
    })
}
