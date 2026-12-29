package me.rerere.rikkahub.service.scheduling

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.time.ZoneId

/** No model key, screen permission, external site, network, or real user conversation needed. */
@RunWith(AndroidJUnit4::class)
class UserTaskPersistenceInstrumentedTest {
    @Test fun queuesCancelsAndPurgesInRealAndroidStores() = runBlocking {
        val ctx: Context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = TaskScheduler.get(ctx)
        val conv = UUID.randomUUID().toString()
        try {
            store.schedule(conv, null, TaskKind.PHONE_OR_SCREEN, "Synthetic UI reminder",
                System.currentTimeMillis() + TimeUnit.HOURS.toMillis(2), false)
            val task = store.tasks(conv).first().single()
            val wm = WorkManager.getInstance(ctx)
            val name = "lastchat.user-task." + task.id
            val queued = withTimeout(10_000) {
                wm.getWorkInfosForUniqueWorkFlow(name).first { it.isNotEmpty() }.single()
            }
            assertEquals(TaskPhase.QUEUED, task.phase)
            assertEquals(WorkInfo.State.ENQUEUED, queued.state)
            assertTrue(queued.tags.none { it.contains(task.prompt) })
            store.reconcile(conv)
            assertEquals(queued.id, withTimeout(10_000) {
                wm.getWorkInfosForUniqueWorkFlow(name).first { it.isNotEmpty() }.single().id
            })
            store.cancel(task.id)
            assertEquals(TaskPhase.CANCELLED, store.find(task.id)?.phase)
            assertEquals(WorkInfo.State.CANCELLED, withTimeout(10_000) {
                wm.getWorkInfoByIdFlow(queued.id).first { it?.state == WorkInfo.State.CANCELLED }?.state
            })
            assertFalse(store.move(task.id, TaskPhase.CANCELLED, TaskPhase.AWAITING_USER))
        } finally { store.purgeConversation(conv) }
        assertTrue(store.tasks(conv).first().isEmpty())
    }

    @Test fun recurringGenerationEditPauseResumeRejectsOldWork() = runBlocking {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val store = TaskScheduler.get(ctx)
        val conv = UUID.randomUUID().toString()
        val due = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(2)
        try {
            store.schedule(conv, UUID.randomUUID().toString(), TaskKind.CHAT, "Synthetic repeating chat", due, false,
                RepeatInterval.DAILY, ZoneId.of("Asia/Kolkata"))
            val first = store.tasks(conv).first().single()
            assertTrue(store.move(first.id, TaskPhase.QUEUED, TaskPhase.RUNNING, revision = first.revision))
            assertTrue(store.complete(first, "Synthetic first answer"))
            var current = store.find(first.id)!!
            assertEquals(1L, current.revision)
            assertEquals(due + TimeUnit.DAYS.toMillis(1), current.due)
            assertEquals("Synthetic first answer", current.lastAnswer)
            assertFalse(store.complete(first, "Stale answer"))
            assertFalse(store.move(first.id, TaskPhase.QUEUED, TaskPhase.RUNNING, revision = first.revision))
            assertTrue(store.pause(current))
            val paused = store.find(first.id)!!
            assertEquals(TaskPhase.PAUSED, paused.phase)
            assertFalse(store.complete(current, "Stale paused answer"))
            assertTrue(store.resume(paused))
            current = store.find(first.id)!!
            assertEquals(TaskPhase.QUEUED, current.phase)
            val newDue = due + TimeUnit.HOURS.toMillis(2)
            assertTrue(store.update(current, "Edited task", newDue, RepeatInterval.WEEKLY, ZoneId.of("Asia/Kolkata")))
            val edited = store.find(first.id)!!
            assertEquals(newDue, edited.due)
            assertEquals(RepeatInterval.WEEKLY, edited.interval)
            assertEquals("Edited task", edited.prompt)
            assertFalse(store.pause(current))
            // The actual currently scheduled item is uniquely named by the new generation.
            val wm = WorkManager.getInstance(ctx)
            val req = withTimeout(10_000) {
                wm.getWorkInfosForUniqueWorkFlow(TaskScheduler.workName(edited.id, edited.revision))
                    .first { it.isNotEmpty() }.single()
            }
            assertEquals(WorkInfo.State.ENQUEUED, req.state)
        } finally { store.purgeConversation(conv) }
        assertTrue(store.tasks(conv).first().isEmpty())
    }

    @Test fun recurringPhoneTaskRequiresForegroundClaimBeforeAdvancing() = runBlocking {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val store = TaskScheduler.get(ctx)
        val conv = UUID.randomUUID().toString()
        val due = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(2)
        try {
            store.schedule(conv, null, TaskKind.PHONE_OR_SCREEN, "Synthetic phone reminder", due, false,
                RepeatInterval.WEEKLY, ZoneId.of("Asia/Kolkata"))
            val first = store.tasks(conv).first().single()
            assertFalse(store.complete(first))
            assertTrue(store.move(first.id, TaskPhase.QUEUED, TaskPhase.AWAITING_USER, revision = first.revision))
            assertEquals(due, store.find(first.id)!!.due)
            assertEquals(TaskPhase.AWAITING_USER, store.find(first.id)!!.phase)
            // This call simulates the user's review button; it does not start or access any screen.
            assertTrue(store.complete(first))
            val next = store.find(first.id)!!
            assertEquals(due + TimeUnit.DAYS.toMillis(7), next.due)
            assertEquals(TaskPhase.QUEUED, next.phase)
            assertFalse(store.complete(first))
        } finally { store.purgeConversation(conv) }
    }
}
