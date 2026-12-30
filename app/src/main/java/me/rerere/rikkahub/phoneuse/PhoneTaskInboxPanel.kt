package me.rerere.rikkahub.phoneuse

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.R

/** Both native overlays share this view. A queued turn stays local until its owner taps
 * Send next or explicitly enables Auto-next. A tool output / captured screenshot can never inject an inbox item. */
@Composable
internal fun PhoneTaskInboxPanel(
    task: PhoneUseTask, manager: PhoneUseManager, request: String, latestReply: String,
    sendIfIdle: (String) -> Boolean, cancelCurrent: () -> Unit, modifier: Modifier = Modifier,
) {
    var draft by remember(task.conversationId) { mutableStateOf(manager.taskInboxDraft(task.conversationId)) }
    var statusRes by remember(task.conversationId) { mutableIntStateOf(0) }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val entries = task.followUps.entries
    fun releaseFocus() { focus.clearFocus(); keyboard?.hide() }
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().heightIn(max = 288.dp).verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.phone_inbox_title), Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = {
                    releaseFocus()
                    manager.showTaskInbox(task.conversationId, false)
                }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.phone_inbox_close))
                }
            }
            if (request.isNotBlank()) Text(
                stringResource(R.string.phone_inbox_current, request.take(400)), maxLines = 2,
                overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium,
            )
            if (latestReply.isNotBlank()) Text(latestReply.take(600), maxLines = 3, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(if (task.deviceActionInFlight) R.string.phone_inbox_finishing
                else if (task.awaitingReply) R.string.phone_inbox_approval
                else if (task.running) R.string.phone_inbox_yield else R.string.phone_inbox_ready),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.phone_inbox_auto_next), style = MaterialTheme.typography.labelLarge)
                    Text(stringResource(R.string.phone_inbox_auto_next_desc), style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = task.autoNext, enabled = !task.deviceActionInFlight,
                    onCheckedChange = { manager.setAutoNext(task.conversationId, it) })
            }
            entries.forEachIndexed { index, entry ->
                key(entry.id) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${index + 1}. ${entry.text}", Modifier.weight(1f), maxLines = 2,
                            overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { manager.removeFollowUp(task.conversationId, entry.id) },
                            modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.Close, stringResource(R.string.phone_inbox_remove, index + 1))
                        }
                    }
                }
            }
            OutlinedTextField(value = draft, onValueChange = {
                if (manager.editTaskInboxDraft(task.conversationId, it)) draft = it
            }, enabled = !task.deviceActionInFlight && entries.size < PhoneFollowUpQueue.MAX_ITEMS,
                label = { Text(stringResource(R.string.phone_inbox_field)) }, maxLines = 3,
                modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(enabled = !task.deviceActionInFlight && draft.isNotBlank() &&
                    entries.size < PhoneFollowUpQueue.MAX_ITEMS, onClick = {
                    if (manager.addFollowUp(task.conversationId, draft)) { draft = ""; statusRes = 0; releaseFocus() }
                }) { Text(stringResource(R.string.phone_inbox_add)) }
                val first = entries.firstOrNull()
                if (first != null && !task.running && !task.awaitingReply) {
                    FilledTonalButton(onClick = {
                        releaseFocus()
                        if (!manager.runNextFollowUp(task.conversationId, first.id, cancelCurrent, sendIfIdle))
                            statusRes = R.string.phone_inbox_still_busy
                    }) { Text(stringResource(R.string.phone_inbox_send)) }
                }
            }
            if (statusRes != 0) Text(stringResource(statusRes), style = MaterialTheme.typography.bodySmall)
        }
    }
}
