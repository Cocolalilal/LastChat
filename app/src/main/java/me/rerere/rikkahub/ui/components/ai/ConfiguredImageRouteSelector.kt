package me.rerere.rikkahub.ui.components.ai

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.rerere.ai.provider.ModelType
import me.rerere.rikkahub.data.ai.media.configuredImageRoutes
import me.rerere.rikkahub.data.ai.media.resolveConfiguredImageRoute
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.ui.components.ui.HapticSwitch
import kotlin.uuid.Uuid

@Composable
internal fun ConfiguredImageRouteSelector(
    settings: Settings,
    onSelect: (Uuid) -> Unit,
    onAutomatic: (Boolean) -> Unit,
    onMediaAccount: (Uuid?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val configured = configuredImageRoutes(settings)
    // Match the existing model picker visual language; expose image-output CHAT models as
    // selectable image entries here only. Never change their stored provider metadata.
    val allowed = configured.map { it.model.id }.toSet()
    val providers = settings.providers.mapNotNull { provider ->
        val routes = provider.models.filter { it.id in allowed }.map { it.copy(type = ModelType.IMAGE) } +
            configured.filter { it.provider.id == provider.id && it.kind == me.rerere.rikkahub.data.ai.media.MediaRouteKind.NVIDIA_COSMOS }
                .map { it.model }
        if (routes.isEmpty()) null else provider.copyProvider(models = routes)
    }
    val route = resolveConfiguredImageRoute(settings)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Automatic image model", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            HapticSwitch(checked = settings.imageGenerationAutoRouting, onCheckedChange = onAutomatic)
        }
        ModelSelector(
            modelId = settings.imageGenerationModelId.takeIf { it in allowed },
            providers = providers,
            type = ModelType.IMAGE,
            onlyIcon = false,
            onSelect = { onSelect(it.id) },
        )
        Text(route?.let { "Next text-to-image route: ${it.label}" } ?: "No compatible configured image generator selected.",
            style = MaterialTheme.typography.bodySmall)
        val accounts = settings.providers.filterIsInstance<me.rerere.ai.provider.ProviderSetting.OpenAI>()
            .filter { me.rerere.rikkahub.data.ai.media.isManagedMediaAccount(it) }
        accounts.forEach { account ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Allow NVIDIA media · ${account.name}", modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium)
                HapticSwitch(checked = settings.nvidiaMediaAccountId == account.id,
                    onCheckedChange = { onMediaAccount(if (it) account.id else null) })
            }
        }
        Text("NVIDIA media is optional: enabling it permits this account’s key and your explicit photo/video prompt to be sent to ai.api.nvidia.com (Cosmos3 Nano). NVIDIA may retain prompts; availability and credits depend on your account. No generation runs at setup. In chat use /image or /video followed by your description. Cosmos creates silent 480p/24fps video previews (1–12 seconds; about 2 seconds by default).",
            style = MaterialTheme.typography.bodySmall)
        Text("Automatic selects one configured generator. In chat, only local workflows or explicitly allowed NVIDIA media qualify for automatic creation; other remote models require selection and /image. Services may charge. No automatic repeat or provider switch after submission.",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
