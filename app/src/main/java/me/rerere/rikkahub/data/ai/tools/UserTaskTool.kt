package me.rerere.rikkahub.data.ai.tools

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.core.ToolApprovalMode
import me.rerere.rikkahub.service.scheduling.TaskKind
import me.rerere.rikkahub.service.scheduling.TaskRules
import me.rerere.rikkahub.service.scheduling.RepeatInterval
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId

internal object UserTaskTool {
    const val NAME = "schedule_task"
    const val DESCRIPTION = "With the user's approval, schedule a one-time, daily or weekly text answer or a reminder to resume a phone/screen task. Use only when the user explicitly asks for a future task. Set a repeat interval only when requested. Android delivery may be delayed. Phone/screen work waits for the user; it never taps, records or uploads in the background."
    val schema = InputSchema.Obj(properties = buildJsonObject {
        put("prompt", buildJsonObject {
            put("type", "string"); put("description", "The exact self-contained task the user asked to schedule.")
        })
        put("kind", buildJsonObject {
            put("type", "string"); put("enum", JsonArray(listOf(JsonPrimitive("chat"), JsonPrimitive("phone_or_screen"))))
        })
        put("due_at", buildJsonObject {
            put("type", "string"); put("description", "Future ISO 8601 date and time including the device's UTC offset, e.g. 2027-01-01T18:30:00+05:30. Ask first if the user's time is ambiguous.")
        })
        put("repeat", buildJsonObject {
            put("type", "string"); put("enum", JsonArray(listOf(JsonPrimitive("once"), JsonPrimitive("daily"), JsonPrimitive("weekly"))))
            put("description", "Optional. Default once; repeat only by explicit user request.")
        })
        put("time_zone", buildJsonObject {
            put("type", "string"); put("description", "Required for daily/weekly tasks: actual IANA time zone (e.g. Asia/Kolkata), consistent with due_at. Ask if unknown.")
        })
    }, required = listOf("prompt", "kind", "due_at"))

    fun make(
        now: () -> Long = System::currentTimeMillis,
        enqueue: suspend (TaskKind, String, Long, RepeatInterval, ZoneId) -> Unit,
    ) = Tool(name = NAME, description = DESCRIPTION, parameters = { schema },
        approvalMode = ToolApprovalMode.RequiresApproval,
        execute = { args ->
            val data = args as? JsonObject
            val prompt = (data?.get("prompt") as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val kind = when ((data?.get("kind") as? JsonPrimitive)?.contentOrNull) {
                "chat" -> TaskKind.CHAT
                "phone_or_screen" -> TaskKind.PHONE_OR_SCREEN
                else -> null
            }
            val dueText = (data?.get("due_at") as? JsonPrimitive)?.contentOrNull
            val due = TaskRules.parseExplicitInstant(dueText, now())
            val interval = when ((data?.get("repeat") as? JsonPrimitive)?.contentOrNull ?: if (data?.containsKey("repeat") == true) "invalid" else "once") {
                "once" -> RepeatInterval.ONCE
                "daily" -> RepeatInterval.DAILY
                "weekly" -> RepeatInterval.WEEKLY
                else -> null
            }
            val zoneText = (data?.get("time_zone") as? JsonPrimitive)?.contentOrNull
            val zone = if (zoneText == null) ZoneId.systemDefault().takeIf { interval == RepeatInterval.ONCE && data?.containsKey("time_zone") != true }
                else runCatching { ZoneId.of(zoneText) }.getOrNull()?.takeIf { parsed ->
                    zoneText in ZoneId.getAvailableZoneIds() && due != null && dueText != null &&
                        parsed.rules.getOffset(Instant.ofEpochMilli(due)) == OffsetDateTime.parse(dueText).offset
                }
            when {
                !TaskRules.validPrompt(prompt) || due == null || kind == null || interval == null || zone == null ->
                    buildJsonObject { put("status", "invalid"); put("message", "Specify a task kind, an explicit prompt, and a future date and time with UTC offset. Repeating tasks require a matching IANA time zone.") }
                else -> try {
                    enqueue(kind, prompt, due, interval, zone)
                    buildJsonObject {
                        put("status", "scheduled")
                        put("due_at", Instant.ofEpochMilli(due).toString())
                        put("repeat", interval.name.lowercase())
                        put("time_zone", zone.id)
                        put("requires_foreground_at_due_time", kind == TaskKind.PHONE_OR_SCREEN)
                    }
                } catch (e: CancellationException) { throw e }
                  catch (_: Exception) {
                    buildJsonObject { put("status", "not_scheduled"); put("message", "A saved conversation, available queue and configured chat model are required for chat work.") }
                }
            }
        })
}
