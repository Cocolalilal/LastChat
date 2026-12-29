package me.rerere.rikkahub.data.ai.tools

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import me.rerere.ai.core.ToolApprovalMode
import me.rerere.rikkahub.service.scheduling.TaskKind
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class UserTaskToolTest {
    private val now = Instant.parse("2026-12-29T10:00:00Z").toEpochMilli()
    private fun args(kind: String, future: String = "2026-12-29T20:00:00+05:30", prompt: String = "Make a plan") =
        buildJsonObject { put("kind", kind); put("due_at", future); put("prompt", prompt) }

    @Test fun toolCannotRunWithoutConfirmation() {
        assertEquals(ToolApprovalMode.RequiresApproval, UserTaskTool.make({ now }) { _,_,_ -> }.approvalMode)
    }
    @Test fun actualToolQueuesChatAgainstCorrectOffset() = runBlocking {
        var calls = 0
        val tool = UserTaskTool.make({ now }) { kind, msg, due ->
            assertEquals(TaskKind.CHAT, kind); assertEquals("Make a plan", msg)
            assertEquals(Instant.parse("2026-12-29T14:30:00Z").toEpochMilli(), due); calls++
        }
        val out = tool.execute(args("chat")).jsonObject
        assertEquals(1, calls); assertEquals("scheduled", out["status"]?.jsonPrimitive?.content)
        assertEquals(false, out["requires_foreground_at_due_time"]?.jsonPrimitive?.boolean)
    }
    @Test fun phoneRequestIsOnlyAReviewReminder() = runBlocking {
        val result = UserTaskTool.make({ now }) { kind, _, _ -> assertEquals(TaskKind.PHONE_OR_SCREEN, kind) }
            .execute(args("phone_or_screen")).jsonObject
        assertEquals(true, result["requires_foreground_at_due_time"]?.jsonPrimitive?.boolean)
    }
    @Test fun badKindsMissingOrPastTimeAndOversizeNeverEnqueue() = runBlocking {
        val invalid = listOf(args("unknown"), args("chat", "2026-12-29T20:00:00"), args("chat", "2021-01-01T01:00:00Z"),
            args("chat", prompt = "a".repeat(4200)), args("chat", prompt = " "), JsonNull)
        val tool = UserTaskTool.make({ now }) { _,_,_ -> fail("must not enqueue") }
        for (input in invalid) assertEquals("invalid", tool.execute(input).jsonObject["status"]?.jsonPrimitive?.content)
    }
    @Test fun queueFailureIsNotReportedAsSuccess() = runBlocking {
        val tool = UserTaskTool.make({ now }) { _,_,_ -> error("private database detail") }
        val result = tool.execute(args("chat")).jsonObject
        assertEquals("not_scheduled", result["status"]?.jsonPrimitive?.content)
        assertFalse(result.toString().contains("private database detail"))
    }
    @Test fun cancellationPropagates() {
        val tool = UserTaskTool.make({ now }) { _,_,_ -> throw CancellationException("cancel") }
        assertThrows(CancellationException::class.java) { runBlocking { tool.execute(args("chat")) } }
    }
}
