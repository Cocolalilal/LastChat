package me.rerere.rikkahub.ui.pages.setting

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.ai.provider.NvidiaAttemptHistory
import me.rerere.ai.provider.NvidiaAttemptEntry
import me.rerere.ai.provider.NvidiaAttemptOrigin
import me.rerere.ai.provider.NvidiaAttemptOutcome
import me.rerere.ai.provider.NvidiaAttemptError
import me.rerere.rikkahub.R
import kotlin.uuid.Uuid
import java.text.DateFormat
import java.util.Date

@Composable
internal fun NvidiaHistorySettings(providerId: Uuid) {
    val entries by NvidiaAttemptHistory.ledger.entries.collectAsStateWithLifecycle()
    val own = remember(entries, providerId) { entries.filter { it.providerId == providerId.toString() } }
    var show by remember(providerId) { mutableStateOf(false) }
    var clear by remember(providerId) { mutableStateOf(false) }
    Card(shape = me.rerere.rikkahub.ui.theme.AppShapes.CardLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.nvidia_attempt_history), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.nvidia_attempt_history_desc), style = MaterialTheme.typography.bodySmall)
            own.firstOrNull { it.selected }?.let {
                Text(stringResource(R.string.nvidia_attempt_last_selected, it.modelId),
                    style = MaterialTheme.typography.bodyMedium)
            }
            TextButton(onClick = { show = true }) {
                Text(stringResource(R.string.nvidia_attempt_open, own.size))
            }
        }
    }
    if (show) AlertDialog(
        onDismissRequest = { show = false },
        title = { Text(stringResource(R.string.nvidia_attempt_history)) },
        text = {
            if (own.isEmpty()) Text(stringResource(R.string.nvidia_attempt_empty))
            else LazyColumn(Modifier.fillMaxWidth().heightIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(own, key = { it.id }) { entry -> NvidiaAttemptRow(entry) }
            }
        },
        confirmButton = { TextButton(onClick = { show = false }) { Text(stringResource(R.string.cancel)) } },
        dismissButton = {
            TextButton(onClick = { clear = true }, enabled = own.isNotEmpty()) {
                Text(stringResource(R.string.nvidia_attempt_clear))
            }
        },
    )
    if (clear) AlertDialog(
        title = { Text(stringResource(R.string.nvidia_attempt_clear)) },
        text = { Text(stringResource(R.string.nvidia_attempt_clear_confirm)) },
        onDismissRequest = { clear = false },
        confirmButton = {
            TextButton(onClick = { NvidiaAttemptHistory.ledger.clear(providerId); clear = false }) {
                Text(stringResource(R.string.nvidia_attempt_clear))
            }
        },
        dismissButton = { TextButton(onClick = { clear = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun NvidiaAttemptRow(entry: NvidiaAttemptEntry) {
    val date = remember(entry.finishedAt) { DateFormat.getDateTimeInstance().format(Date(entry.finishedAt)) }
    val outcome = stringResource(when (entry.outcome) {
        NvidiaAttemptOutcome.SUCCEEDED -> R.string.nvidia_attempt_success
        NvidiaAttemptOutcome.FAILED -> R.string.nvidia_attempt_failed
        NvidiaAttemptOutcome.CANCELLED -> R.string.nvidia_attempt_cancelled
    })
    val unknown = stringResource(R.string.nvidia_attempt_unknown)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(entry.modelId, style = MaterialTheme.typography.labelLarge)
        Text(
            "$date · $outcome · " + stringResource(
                if (entry.origin == NvidiaAttemptOrigin.AUTOMATIC) R.string.nvidia_attempt_auto
                else R.string.nvidia_attempt_direct
            ) + (if (entry.selected) " · " + stringResource(R.string.nvidia_attempt_selected) else ""),
            style = MaterialTheme.typography.bodySmall,
            color = if (entry.outcome == NvidiaAttemptOutcome.FAILED)
                MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(stringResource(R.string.nvidia_attempt_elapsed, (entry.finishedAt - entry.startedAt).coerceAtLeast(0L) / 1000.0), style = MaterialTheme.typography.bodySmall)
        entry.error?.let {
            Text(stringResource(when (it) {
                NvidiaAttemptError.AUTHORIZATION -> R.string.nvidia_attempt_auth
                NvidiaAttemptError.RATE_LIMIT -> R.string.nvidia_attempt_rate
                NvidiaAttemptError.TIMEOUT -> R.string.nvidia_attempt_timeout
                NvidiaAttemptError.NOT_FOUND -> R.string.nvidia_attempt_404
                NvidiaAttemptError.UNAVAILABLE -> R.string.nvidia_attempt_unavailable
            }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        Text(stringResource(R.string.nvidia_attempt_tokens,
            entry.usage?.input?.toString() ?: unknown, entry.usage?.output?.toString() ?: unknown,
            entry.usage?.total?.toString() ?: unknown), style = MaterialTheme.typography.bodySmall)
        HorizontalDivider()
    }
}
