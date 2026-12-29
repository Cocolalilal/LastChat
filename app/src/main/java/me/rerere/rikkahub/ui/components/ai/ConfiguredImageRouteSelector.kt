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
    modifier: Modifier = Modifier,
) {
    val configured = configuredImageRoutes(settings)
    // Match the existing model picker visual language; expose image-output CHAT models as
    // selectable image entries here only. Never change their stored provider metadata.
    val allowed = configured.map { it.model.id }.toSet()
    val providers = settings.providers.mapNotNull { provider ->
        val routes = provider.models.filter { it.id in allowed }.map { it.copy(type = ModelType.IMAGE) }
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
        Text("Automatic uses one already configured generator, selected before sending. Services may consume credits or charge. The app does not switch generators after a failed request. NVIDIA hosted photo/video analysis is not media generation. Video generation is not implemented.",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
