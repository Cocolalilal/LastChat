package me.rerere.rikkahub.ui.pages.chat

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.rerere.rikkahub.R
import me.rerere.rikkahub.service.scheduling.*
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScheduledTasksSheet(
    conversationId: String, modelId: String?, modelName: String?, needsNetwork: Boolean,
    canPrepare: Boolean, onPrepare: (String) -> Unit, onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val store = remember(context) { TaskScheduler.get(context) }
    val jobs by remember(store, conversationId) { store.tasks(conversationId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val zone = ZoneId.systemDefault()
    val timeFormatter = remember(Locale.getDefault()) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(Locale.getDefault())
    }
    fun formatEpoch(epoch: Long) = timeFormatter.format(Instant.ofEpochMilli(epoch).atZone(zone))
    var prompt by rememberSaveable(conversationId) { mutableStateOf("") }
    var phone by rememberSaveable(conversationId) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    // Store the user's wall-clock choice, not a silently normalized DST time.
    var localStamp by rememberSaveable(conversationId) {
        mutableStateOf(LocalDateTime.now().plusMinutes(15).withSecond(0).withNano(0).toString())
    }
    val local = LocalDateTime.parse(localStamp)
    val now = System.currentTimeMillis()
    val due = TaskRules.resolveLocal(local, zone, now)
    LaunchedEffect(store, conversationId) {
        try { store.reconcile(conversationId) }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { notice = context.getString(R.string.task_scheduler_queue_error) }
    }
    ModalBottomSheet(onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyColumn(modifier = Modifier.fillMaxWidth().imePadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(stringResource(R.string.task_scheduler_title), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.task_scheduler_timing), style = MaterialTheme.typography.bodySmall)
                if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                    Text(stringResource(R.string.task_scheduler_no_notifications),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !phone, onClick = { phone = false },
                        label = { Text(stringResource(R.string.task_scheduler_chat)) })
                    FilterChip(selected = phone, onClick = { phone = true },
                        label = { Text(stringResource(R.string.task_scheduler_phone)) })
                }
                Text(if (phone) stringResource(R.string.task_scheduler_consent) else
                    stringResource(R.string.task_scheduler_prompt_scope,
                        modelName ?: stringResource(R.string.task_scheduler_missing_model)),
                    style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = prompt, onValueChange = { if (it.length <= TaskRules.MAX_PROMPT) prompt = it },
                    label = { Text(stringResource(R.string.task_scheduler_prompt)) },
                    modifier = Modifier.fillMaxWidth(), maxLines = 5)
            }
            item {
                Text(timeFormatter.format(local) + " · " + zone.id, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = {
                        DatePickerDialog(context, { _, year, month, day ->
                            localStamp = local.withDayOfMonth(1).withYear(year).withMonth(month+1)
                                .withDayOfMonth(day).toString()
                        }, local.year, local.monthValue - 1, local.dayOfMonth).apply {
                            datePicker.minDate = System.currentTimeMillis()
                        }.show()
                    }) { Text(stringResource(R.string.task_scheduler_date)) }
                    OutlinedButton(onClick = {
                        TimePickerDialog(context, { _, hour, minute ->
                            localStamp = local.withHour(hour).withMinute(minute).toString()
                        }, local.hour, local.minute, DateFormat.is24HourFormat(context)).show()
                    }) { Text(stringResource(R.string.task_scheduler_time)) }
                }
                if (due == null) Text(stringResource(R.string.task_scheduler_invalid_time),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                Button(enabled = !busy && due != null && (phone || modelId != null) && TaskRules.validPrompt(prompt),
                    onClick = {
                        val epoch = TaskRules.resolveLocal(local, zone, System.currentTimeMillis())
                        if (epoch == null) { notice = context.getString(R.string.task_scheduler_invalid_time) }
                        else if (!busy) {
                            busy = true
                            scope.launch {
                                try {
                                    store.schedule(conversationId, modelId,
                                        if (phone) TaskKind.PHONE_OR_SCREEN else TaskKind.CHAT, prompt, epoch, needsNetwork)
                                    prompt = ""
                                    notice = context.getString(R.string.task_scheduler_queued)
                                } catch (e: CancellationException) { throw e }
                                  catch (_: Exception) { notice = context.getString(R.string.task_scheduler_queue_error) }
                                finally { busy = false }
                            }
                        }
                    }) { Text(stringResource(R.string.task_scheduler_schedule)) }
                if (notice.isNotBlank()) Text(notice, style = MaterialTheme.typography.bodySmall)
            }
            if (jobs.isNotEmpty()) item {
                HorizontalDivider()
                Text(stringResource(R.string.task_scheduler_this_chat), style = MaterialTheme.typography.titleMedium)
            }
            items(jobs, key = { it.id }) { job ->
                var expanded by rememberSaveable(job.id) { mutableStateOf(false) }
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(formatEpoch(job.due) + " · " + stringResource(statusString(job.phase)),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(job.prompt, maxLines = if (expanded) Int.MAX_VALUE else 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        if (expanded && job.result.isNotBlank()) SelectionContainer { Text(job.result) }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { expanded = !expanded }) {
                                Text(stringResource(if (expanded) R.string.task_scheduler_less else R.string.task_scheduler_details))
                            }
                            if (job.phase == TaskPhase.AWAITING_USER) {
                                TextButton(enabled = canPrepare, onClick = {
                                    scope.launch {
                                        if (store.move(job.id, TaskPhase.AWAITING_USER, TaskPhase.OPENED)) onPrepare(job.prompt)
                                    }
                                }) { Text(stringResource(R.string.task_scheduler_prepare)) }
                            }
                            TextButton(onClick = {
                                scope.launch {
                                    try { if (TaskRules.cancellable(job.phase)) store.cancel(job.id) else store.forget(job.id) }
                                    catch (e: CancellationException) { throw e }
                                    catch (_: Exception) { notice = context.getString(R.string.task_scheduler_queue_error) }
                                }
                            }) { Text(stringResource(if (TaskRules.cancellable(job.phase))
                                R.string.task_scheduler_cancel else R.string.task_scheduler_remove)) }
                        }
                        if (job.phase == TaskPhase.AWAITING_USER && !canPrepare) {
                            Text(stringResource(R.string.task_scheduler_draft_busy), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

private fun statusString(phase: TaskPhase): Int = when (phase) {
    TaskPhase.QUEUED -> R.string.task_scheduler_status_queued
    TaskPhase.RUNNING -> R.string.task_scheduler_status_running
    TaskPhase.READY -> R.string.task_scheduler_status_ready
    TaskPhase.AWAITING_USER -> R.string.task_scheduler_status_waiting
    TaskPhase.OPENED -> R.string.task_scheduler_status_opened
    TaskPhase.FAILED -> R.string.task_scheduler_status_failed
    TaskPhase.CANCELLED -> R.string.task_scheduler_status_cancelled
}
