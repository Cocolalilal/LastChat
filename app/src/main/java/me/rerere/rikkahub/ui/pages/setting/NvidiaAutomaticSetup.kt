package me.rerere.rikkahub.ui.pages.setting

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelType
import me.rerere.ai.provider.NvidiaKeyInputException
import me.rerere.ai.provider.NvidiaModelHealth
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.buildEffectiveApiKeyPool
import me.rerere.ai.provider.isNvidiaAuto
import me.rerere.ai.provider.isNvidiaNim
import me.rerere.ai.provider.isNvidiaTextCandidate
import me.rerere.ai.provider.legacyApiKey
import me.rerere.ai.util.KeyRequestException
import me.rerere.rikkahub.data.datastore.Settings
import java.io.IOException
import kotlin.uuid.Uuid

internal enum class NvidiaSetupPhase { LOADING, AUTO_SELECTED, MANUAL_PRESERVED, NO_CHAT, NEED_KEY,
    AUTH_ERROR, RATE_LIMIT, UNAVAILABLE, SAVE_FAILED, CHANGED }

internal data class NvidiaSetupState(val phase: NvidiaSetupPhase, val count: Int = 0)

/** No key values leave the existing encrypted settings / NVIDIA request path. */
internal fun ProviderSetting.hasSetupKey(): Boolean =
    buildEffectiveApiKeyPool().isNotEmpty() || legacyApiKey().isNotBlank()

/** Called only from the confirmed Add/Edit key operation. Ignore reorders and renames. */
internal fun ProviderSetting.hasNewNvidiaSecretComparedWith(previous: ProviderSetting): Boolean {
    if (!isNvidiaNim() || !previous.isNvidiaNim()) return false
    val oldValues = previous.apiKeyPool.associate { it.id to it.key }
    return apiKeyPool.any { it.enabled && it.key.isNotBlank() && oldValues[it.id] != it.key }
}

private fun ProviderSetting.effectiveSetupKeys() =
    buildEffectiveApiKeyPool().map { it.id to it.value }

/** If the key, target host, network route or provider enablement changed meanwhile, never apply
 * a result fetched for the old configuration. No remote diagnostic strings are displayed. */
internal fun ProviderSetting.OpenAI.sameNvidiaSetupConnection(other: ProviderSetting.OpenAI): Boolean =
    id == other.id && isNvidiaNim() && other.isNvidiaNim() && baseUrl == other.baseUrl &&
        proxy == other.proxy && enabled == other.enabled && keyPoolConfig == other.keyPoolConfig &&
        apiKey == other.apiKey && effectiveSetupKeys() == other.effectiveSetupKeys()

internal fun Settings.setupSelectedModel(assistantId: Uuid): Uuid? =
    assistants.find { it.id == assistantId }?.let { it.chatModelId ?: chatModelId }

/** Preserve any actual assistant-specific chat choice, and any configured inherited choice.
 * An unconfigured inherited default (such as the first catalogue model before entering a key)
 * is not an explicit choice. Existing NVIDIA Auto stays selected. */
internal fun Settings.preserveChatDuringNvidiaSetup(assistantId: Uuid, providerId: Uuid): Boolean {
    val assistant = assistants.find { it.id == assistantId } ?: return true
    val selectedId = assistant.chatModelId ?: chatModelId
    val owner = providers.firstOrNull { p -> p.models.any { it.id == selectedId } } ?: return false
    val model = owner.models.first { it.id == selectedId }
    if (model.type != ModelType.CHAT) return false
    if (owner.isNvidiaNim() && model.isNvidiaAuto() && owner.id == providerId) return false
    if (owner.isNvidiaNim() && !model.isNvidiaAuto() && !model.isNvidiaTextCandidate()) return false
    if (assistant.chatModelId != null) return true
    return owner.enabled && (owner.hasSetupKey() ||
        owner is ProviderSetting.LiteRtLocal ||
        (owner as? ProviderSetting.OpenAI)?.subscriptionAccount != null)
}

internal data class NvidiaSetupCatalog(val models: List<Model> = emptyList(), val failure: NvidiaSetupPhase? = null)

/** Read the actual catalogue only. At most two GETs for a temporary network/server error;
 * authentication/quota errors and explicit empty catalogues do not trigger another request. */
internal suspend fun fetchNvidiaSetupCatalog(
    listModels: suspend () -> List<Model>,
    timeoutMs: Long = 8_000,
    retryDelayMs: Long = 250,
): NvidiaSetupCatalog {
    for (attempt in 0..1) {
        try {
            val models = withTimeoutOrNull(timeoutMs) {
                listModels().filter { it.isNvidiaTextCandidate() }.distinctBy { it.modelId }
            }
            if (models != null) {
                return if (models.isEmpty()) NvidiaSetupCatalog(failure = NvidiaSetupPhase.NO_CHAT)
                else NvidiaSetupCatalog(models)
            }
            // Only our own deadline, not parent cancellation.
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: NvidiaKeyInputException) {
            return NvidiaSetupCatalog(failure = NvidiaSetupPhase.NEED_KEY)
        } catch (error: KeyRequestException) {
            when (error.statusCode) {
                401, 403 -> return NvidiaSetupCatalog(failure = NvidiaSetupPhase.AUTH_ERROR)
                402, 429 -> return NvidiaSetupCatalog(failure = NvidiaSetupPhase.RATE_LIMIT)
                in 500..599, 408 -> Unit
                else -> return NvidiaSetupCatalog(failure = NvidiaSetupPhase.UNAVAILABLE)
            }
        } catch (_: IOException) {
            Unit
        } catch (_: Exception) {
            return NvidiaSetupCatalog(failure = NvidiaSetupPhase.UNAVAILABLE)
        }
        if (attempt == 0 && retryDelayMs > 0) delay(retryDelayMs)
    }
    return NvidiaSetupCatalog(failure = NvidiaSetupPhase.UNAVAILABLE)
}

/** Pure ordered settings transform, called after the saved-key GET. Save only server chat
 * candidates, not replacements for manually saved models or unrelated settings. */
internal fun Settings.applyNvidiaAutomaticSetup(
    requestedProvider: ProviderSetting.OpenAI,
    assistantId: Uuid,
    expectedSelectedModel: Uuid?,
    preserveSelection: Boolean,
    catalog: List<Model>,
    revision: NvidiaModelHealth.Revision?,
): Settings {
    val provider = providers.filterIsInstance<ProviderSetting.OpenAI>().firstOrNull { it.id == requestedProvider.id }
        ?: return this
    if (!NvidiaModelHealth.matches(revision, provider) ||
        !requestedProvider.sameNvidiaSetupConnection(provider) || !provider.hasSetupKey() ||
        assistants.none { it.id == assistantId }) return this
    val current = catalog.filter { it.isNvidiaTextCandidate() }.distinctBy { it.modelId }
    if (current.isEmpty()) return this
    val updated = provider.copy(nvidiaAutoCandidates = current).also {
        it.resolvedApiKeyPool = provider.resolvedApiKeyPool
    }
    val refreshed = copy(providers = providers.map { if (it.id == provider.id) updated else it })
    return if (preserveSelection || setupSelectedModel(assistantId) != expectedSelectedModel)
        refreshed else refreshed.activateNvidiaAuto(provider.id, assistantId)
}

/** Metadata refresh is applied onto the latest provider, not the captured
 * provider object used for the HTTP request. The ticket rejects A→B→A races. */
internal fun Settings.applyNvidiaCatalogRefresh(
    providerId: Uuid,
    revision: NvidiaModelHealth.Revision,
    catalog: List<Model>,
): Settings {
    val current = providers.filterIsInstance<ProviderSetting.OpenAI>().singleOrNull { it.id == providerId }
        ?: return this
    if (!NvidiaModelHealth.matches(revision, current)) return this
    val synced = syncFreshModelMetadata(catalog, current) as ProviderSetting.OpenAI
    val updated = if (synced.models.any { it.isNvidiaAuto() })
        synced.copy(nvidiaAutoCandidates = catalog.filter { it.isNvidiaTextCandidate() })
    else synced
    updated.resolvedApiKeyPool = current.resolvedApiKeyPool
    return if (updated == current) this
    else copy(providers = providers.map { if (it.id == providerId) updated else it })
}
