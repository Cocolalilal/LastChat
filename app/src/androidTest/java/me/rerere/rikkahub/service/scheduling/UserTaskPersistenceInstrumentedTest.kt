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
}
