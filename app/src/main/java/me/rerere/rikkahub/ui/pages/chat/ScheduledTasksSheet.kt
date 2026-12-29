package me.rerere.rikkahub.ui.pages.chat

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun ScheduledTasksSheet(
    conversationId: String, modelId: String?, modelName: String?, needsNetwork: Boolean,
    canPrepare: Boolean, onPrepare: (String) -> Unit, onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val store = remember(context) { TaskScheduler.get(context) }
    val loadedJobs: List<UserTask>? by remember(store, conversationId) { store.tasks(conversationId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val jobs = loadedJobs.orEmpty()
    val scope = rememberCoroutineScope()
    val listState = key(conversationId) { rememberLazyListState() }
    // Preserve only identity and the selected zone, never an entire task. Once the
    // private store reloads after rotation, re-resolve the exact generation. A stale
    // edit stays an edit and cannot silently become a new scheduled task.
    var editingId by rememberSaveable(conversationId) { mutableStateOf<String?>(null) }
    var editingRevision by rememberSaveable(conversationId) { mutableLongStateOf(-1L) }
    var editingZoneId by rememberSaveable(conversationId) { mutableStateOf<String?>(null) }
    val isEditing = editingId != null
    val editing = jobs.firstOrNull { it.id == editingId && it.revision == editingRevision && TaskRules.editable(it.phase) }
    val zone = editingZoneId?.let(ZoneId::of) ?: ZoneId.systemDefault()
    val timeFormatter = remember(Locale.getDefault()) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(Locale.getDefault())
    }
    fun formatEpoch(epoch: Long, targetZone: ZoneId = zone) = timeFormatter.format(Instant.ofEpochMilli(epoch).atZone(targetZone))
    var prompt by rememberSaveable(conversationId) { mutableStateOf("") }
    var phone by rememberSaveable(conversationId) { mutableStateOf(false) }
    var interval by rememberSaveable(conversationId) { mutableStateOf(RepeatInterval.ONCE) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    // Store the user's wall-clock choice, not a silently normalized DST time.
    var localStamp by rememberSaveable(conversationId) {
        mutableStateOf(LocalDateTime.now().plusMinutes(15).withSecond(0).withNano(0).toString())
    }
    var picker by rememberSaveable(conversationId) { mutableStateOf<TaskPicker?>(null) }
    val local = LocalDateTime.parse(localStamp)
    val now = System.currentTimeMillis()
    val due = TaskRules.resolveLocal(local, zone, now)
    LaunchedEffect(store, conversationId) {
        try { store.reconcile(conversationId) }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { notice = context.getString(R.string.task_scheduler_queue_error) }
    }
    // Own the native picker, including rotation/dismissal; a recompose or double tap
    // must not push a second dialog or refocus the text input behind it.
    picker?.let { activePicker ->
        DisposableEffect(activePicker, context) {
            val dialog = when (activePicker) {
                TaskPicker.DATE -> DatePickerDialog(context, { _, year, month, day ->
                    localStamp = local.withDayOfMonth(1).withYear(year).withMonth(month + 1)
                        .withDayOfMonth(day).toString()
                }, local.year, local.monthValue - 1, local.dayOfMonth).apply {
                    datePicker.minDate = System.currentTimeMillis()
                }
                TaskPicker.TIME -> TimePickerDialog(context, { _, hour, minute ->
                    localStamp = local.withHour(hour).withMinute(minute).toString()
                }, local.hour, local.minute, DateFormat.is24HourFormat(context))
            }
            dialog.setOnDismissListener { picker = null }
            dialog.show()
            onDispose {
                dialog.setOnDismissListener(null)
                dialog.dismiss()
            }
        }
    }

    ScheduledTasksFrame(onDismiss) {
        // A transient empty list could clamp a restored scroll position before the
        // real records arrive. Keep the frame, but don't measure the list until then.
        if (loadedJobs == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@ScheduledTasksFrame
        }
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "task:instructions") {
                Text(stringResource(R.string.task_scheduler_timing), style = MaterialTheme.typography.bodySmall)
                if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                    Text(stringResource(R.string.task_scheduler_no_notifications),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                }
            }
            item(key = "task:prompt") {
                if (isEditing) Text(stringResource(R.string.task_scheduler_edit), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !phone, enabled = !isEditing && !busy, onClick = { phone = false },
                        label = { Text(stringResource(R.string.task_scheduler_chat)) })
                    FilterChip(selected = phone, enabled = !isEditing && !busy, onClick = { phone = true },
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
            item(key = "task:when") {
                val focus = LocalFocusManager.current
                val keyboard = LocalSoftwareKeyboardController.current
                fun openPicker(value: TaskPicker) {
                    focus.clearFocus(force = true)
                    keyboard?.hide()
                    picker = value
                }
                Text(stringResource(R.string.task_scheduler_repeat), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RepeatInterval.entries.forEach { value ->
                        FilterChip(selected = interval == value, enabled = !busy, onClick = { interval = value },
                            label = { Text(stringResource(repeatString(value))) })
                    }
                }
                if (interval != RepeatInterval.ONCE) Text(stringResource(R.string.task_scheduler_repeat_note),
                    style = MaterialTheme.typography.bodySmall)
                Text(timeFormatter.format(local) + " · " + zone.id, style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { openPicker(TaskPicker.DATE) }) {
                        Text(stringResource(R.string.task_scheduler_date))
                    }
                    OutlinedButton(onClick = { openPicker(TaskPicker.TIME) }) {
                        Text(stringResource(R.string.task_scheduler_time))
                    }
                }
                if (due == null) Text(stringResource(R.string.task_scheduler_invalid_time),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                if (isEditing && editing == null) Text(stringResource(R.string.task_scheduler_edit_stale),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                Button(enabled = !busy && due != null && (if (isEditing) editing != null else phone || modelId != null) && TaskRules.validPrompt(prompt),
                    onClick = {
                        val epoch = TaskRules.resolveLocal(local, zone, System.currentTimeMillis())
                        if (epoch == null) { notice = context.getString(R.string.task_scheduler_invalid_time) }
                        else if (!busy) {
                            busy = true
                            scope.launch {
                                try {
                                    if (!isEditing) store.schedule(conversationId, modelId,
                                        if (phone) TaskKind.PHONE_OR_SCREEN else TaskKind.CHAT, prompt, epoch, needsNetwork, interval, zone)
                                    else check(store.update(checkNotNull(editing), prompt, epoch, interval, zone))
                                    editingId = null; editingRevision = -1L; editingZoneId = null
                                    prompt = ""
                                    notice = context.getString(R.string.task_scheduler_queued)
                                } catch (e: CancellationException) { throw e }
                                  catch (_: Exception) { notice = context.getString(R.string.task_scheduler_queue_error) }
                                finally { busy = false }
                            }
                        }
                    }) { Text(stringResource(if (!isEditing) R.string.task_scheduler_schedule else R.string.task_scheduler_save)) }
                if (isEditing) TextButton(enabled = !busy, onClick = {
                    editingId = null; editingRevision = -1L; editingZoneId = null
                    prompt = ""; phone = false; interval = RepeatInterval.ONCE
                    localStamp = LocalDateTime.now().plusMinutes(15).withSecond(0).withNano(0).toString()
                }) { Text(stringResource(R.string.task_scheduler_cancel_edit)) }
                if (notice.isNotBlank()) Text(notice, style = MaterialTheme.typography.bodySmall)
            }
            if (jobs.isNotEmpty()) item(key = "task:history") {
                HorizontalDivider()
                Text(stringResource(R.string.task_scheduler_this_chat), style = MaterialTheme.typography.titleMedium)
            }
            items(jobs, key = { it.id }) { job ->
                var expanded by rememberSaveable(job.id) { mutableStateOf(false) }
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val taskZone = job.zoneId?.let(ZoneId::of) ?: ZoneId.systemDefault()
                        Text(formatEpoch(job.due, taskZone) + " · " + stringResource(statusString(job.phase)),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(stringResource(repeatString(job.interval)) + " · " + taskZone.id, style = MaterialTheme.typography.bodySmall)
                        Text(job.prompt, maxLines = if (expanded) Int.MAX_VALUE else 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        if (expanded && job.result.isNotBlank()) SelectionContainer { Text(job.result) }
                        if (expanded && job.lastAnswer.isNotBlank() && job.lastAnswer != job.result) {
                            Text(stringResource(R.string.task_scheduler_last_answer), style = MaterialTheme.typography.labelLarge)
                            SelectionContainer { Text(job.lastAnswer) }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { expanded = !expanded }) {
                                Text(stringResource(if (expanded) R.string.task_scheduler_less else R.string.task_scheduler_details))
                            }
                            if (job.phase == TaskPhase.AWAITING_USER) {
                                TextButton(enabled = canPrepare && !busy, onClick = {
                                    busy = true
                                    scope.launch {
                                        try { if (store.complete(job)) onPrepare(job.prompt) }
                                        catch (e: CancellationException) { throw e }
                                        catch (_: Exception) { notice = context.getString(R.string.task_scheduler_queue_error) }
                                        finally { busy = false }
                                    }
                                }) { Text(stringResource(R.string.task_scheduler_prepare)) }
                            }
                            TextButton(enabled = !busy, onClick = {
                                busy = true
                                scope.launch {
                                    try { if (TaskRules.cancellable(job.phase)) store.cancel(job.id) else store.forget(job.id) }
                                    catch (e: CancellationException) { throw e }
                                    catch (_: Exception) { notice = context.getString(R.string.task_scheduler_queue_error) }
                                    finally { busy = false }
                                }
                            }) { Text(stringResource(if (TaskRules.cancellable(job.phase))
                                R.string.task_scheduler_cancel else R.string.task_scheduler_remove)) }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (TaskRules.editable(job.phase)) TextButton(enabled = !busy, onClick = {
                                editingId = job.id; editingRevision = job.revision; editingZoneId = taskZone.id
                                prompt = job.prompt; phone = job.kind == TaskKind.PHONE_OR_SCREEN
                                interval = job.interval
                                localStamp = Instant.ofEpochMilli(job.due).atZone(taskZone).toLocalDateTime().toString()
                                notice = ""
                                scope.launch { listState.animateScrollToItem(0) }
                            }) { Text(stringResource(R.string.task_scheduler_edit)) }
                            if (TaskRules.pausable(job.phase)) TextButton(enabled = !busy, onClick = {
                                busy = true
                                scope.launch {
                                    try { check(store.pause(job)) }
                                    catch (e: CancellationException) { throw e }
                                    catch (_: Exception) { notice = context.getString(R.string.task_scheduler_queue_error) }
                                    finally { busy = false }
                                }
                            }) { Text(stringResource(R.string.task_scheduler_pause)) }
                            if (job.phase == TaskPhase.PAUSED || job.phase == TaskPhase.FAILED)
                                TextButton(enabled = !busy && (job.due > System.currentTimeMillis() || job.interval != RepeatInterval.ONCE), onClick = {
                                    busy = true
                                    scope.launch {
                                        try { check(store.resume(job)) }
                                        catch (e: CancellationException) { throw e }
                                        catch (_: Exception) { notice = context.getString(R.string.task_scheduler_queue_error) }
                                        finally { busy = false }
                                    }
                                }) { Text(stringResource(R.string.task_scheduler_resume)) }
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

private enum class TaskPicker { DATE, TIME }

/** A scrollable editor, not a draggable peek sheet. Keyboards and data updates
 * can change the space *inside* it, never the anchor of the entire editor. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduledTasksFrame(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxHeight(),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetGesturesEnabled = false,
        dragHandle = null,
        contentWindowInsets = { WindowInsets.safeDrawing },
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.task_scheduler_title), Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.task_scheduler_close)) }
        }
        Box(Modifier.fillMaxWidth().weight(1f)) { content() }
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
    TaskPhase.PAUSED -> R.string.task_scheduler_paused
}

private fun repeatString(value: RepeatInterval): Int = when (value) {
    RepeatInterval.ONCE -> R.string.task_scheduler_once
    RepeatInterval.DAILY -> R.string.task_scheduler_daily
    RepeatInterval.WEEKLY -> R.string.task_scheduler_weekly
}
