package me.rerere.rikkahub.ui.pages.setting

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.data.ai.TechnicalToolHistory
import java.text.DateFormat
import java.util.Date

@Composable
internal fun TechnicalToolHistorySettings() {
    val entries by TechnicalToolHistory.entries.collectAsStateWithLifecycle()
    var show by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Search and tool history", style = MaterialTheme.typography.titleMedium)
            Text("This session only. Records status and time, not your searches, text or photos.", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { show = true }) { Text("History (${entries.size})") }
        }
    }
    if (show) AlertDialog(onDismissRequest = { show = false }, title = { Text("Search and tool history") }, text = {
        if (entries.isEmpty()) Text("No completed tool attempts this session.") else LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            items(entries) { event ->
                Text("${event.kind.name} · ${event.outcome.name} · ${event.elapsedMs} ms", style = MaterialTheme.typography.bodyMedium)
                Text(DateFormat.getDateTimeInstance().format(Date(event.finishedAt)), style = MaterialTheme.typography.bodySmall)
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
            }
        }
    }, confirmButton = { TextButton(onClick = { show = false }) { Text("Done") } }, dismissButton = {
        TextButton(onClick = { TechnicalToolHistory.clear() }, enabled = entries.isNotEmpty()) { Text("Clear history") }
    })
}
