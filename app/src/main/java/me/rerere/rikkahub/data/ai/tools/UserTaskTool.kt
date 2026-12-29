package me.rerere.rikkahub.data.ai.tools

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.core.ToolApprovalMode
import me.rerere.rikkahub.service.scheduling.TaskKind
import me.rerere.rikkahub.service.scheduling.TaskRules
import java.time.Instant

internal object UserTaskTool {
    const val NAME = "schedule_task"
    const val DESCRIPTION = "With the user's approval, schedule a text answer or a reminder to resume a phone/screen task. Use only when the user explicitly asks for a future task. Android delivery may be delayed. Phone/screen work waits for the user; it never taps, records or uploads in the background."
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
    }, required = listOf("prompt", "kind", "due_at"))

    fun make(
        now: () -> Long = System::currentTimeMillis,
        enqueue: suspend (TaskKind, String, Long) -> Unit,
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
            val due = TaskRules.parseExplicitInstant((data?.get("due_at") as? JsonPrimitive)?.contentOrNull, now())
            when {
                !TaskRules.validPrompt(prompt) || due == null || kind == null ->
                    buildJsonObject { put("status", "invalid"); put("message", "Specify a task kind, an explicit prompt and a future date and time with UTC offset.") }
                else -> try {
                    enqueue(kind, prompt, due)
                    buildJsonObject {
                        put("status", "scheduled")
                        put("due_at", Instant.ofEpochMilli(due).toString())
                        put("requires_foreground_at_due_time", kind == TaskKind.PHONE_OR_SCREEN)
                    }
                } catch (e: CancellationException) { throw e }
                  catch (_: Exception) {
                    buildJsonObject { put("status", "not_scheduled"); put("message", "A saved conversation, available queue and configured chat model are required for chat work.") }
                }
            }
        })
}
