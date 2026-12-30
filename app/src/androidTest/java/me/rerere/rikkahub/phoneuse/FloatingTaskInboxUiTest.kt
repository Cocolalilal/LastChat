package me.rerere.rikkahub.phoneuse

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.*
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.ui.context.LocalSettings
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.uuid.Uuid

/** Drives the production floating card, not a duplicate screen or an external app.
 * Device input/capture permissions and gestures are explicitly outside this test. */
class FloatingTaskInboxUiTest {
    @get:Rule val ui = createComposeRule()

    @Test fun expandBubbleQueueAndSendWithoutReplacingTheActiveTurn() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = PhoneUseManager()
        val assistant = Assistant(name = "Test helper", avatar = Avatar.Animated.defaultGenerical())
        val id = Uuid.random()
        manager.attach(object : PhoneController {
            override fun visiblePackages() = emptySet<String>()
            override suspend fun captureScreen(): PhoneScreen = error("No real device input")
            override suspend fun screenshot(maxSide: Int): ByteArray = error("No real device input")
            override suspend fun gesture(fromX: Float, fromY: Float, toX: Float, toY: Float, durationMs: Long) = false
            override suspend fun setText(elementIndex: Int?, text: String) = false
            override suspend fun pressKey(key: PhoneKey) = false
            override fun listApps() = emptyList<PhoneApp>()
            override fun openApp(packageName: String) = false
        })
        runBlocking {
            val open = async(start = CoroutineStart.UNDISPATCHED) { manager.runAction(id, assistant.id, "observe", {}) {} }
            manager.controlsReady.value = id
            withTimeout(5_000) { open.await() }
        }
        var sent = ""
        ui.setContent {
            val task by manager.session.collectAsState()
            CompositionLocalProvider(LocalSettings provides Settings()) {
                MaterialTheme {
                    task?.let { current ->
                        PhoneUseControls(current, assistant, manager, floating = true,
                            taskTitle = "Open YouTube", onRunQueued = { message -> sent = message; true })
                    }
                }
            }
        }
        ui.onNodeWithContentDescription("Test helper, phone use controls").performClick()
        ui.onNodeWithText(context.getString(R.string.phone_inbox_count, 0)).performClick()
        ui.onNodeWithText(context.getString(R.string.phone_inbox_current, "Open YouTube")).assertExists()
        ui.onNode(isToggleable()).assertIsOff()
        ui.onNode(isToggleable()).performClick().assertIsOn()
        ui.onNode(isToggleable()).performClick().assertIsOff()

        ui.onNode(hasSetTextAction()).performTextInput("Find a landscape")
        ui.onNodeWithContentDescription(context.getString(R.string.phone_inbox_close)).performClick()
        ui.onNodeWithText(context.getString(R.string.phone_inbox_count, 0)).performClick()
        ui.onNode(hasSetTextAction()).assertTextContains("Find a landscape")
        ui.onNodeWithText(context.getString(R.string.phone_inbox_add)).performScrollTo().performClick()
        ui.onNodeWithText("1. Find a landscape").assertExists()
        ui.onNodeWithText(context.getString(R.string.phone_inbox_send)).assertDoesNotExist()
        ui.runOnIdle {
            assertTrue(sent.isEmpty())
            manager.generationSettled(id, awaitingReply = false, reply = "YouTube is open")
        }
        ui.onNodeWithText(context.getString(R.string.phone_inbox_send)).performScrollTo().performClick()
        ui.runOnIdle {
            assertEquals("Find a landscape", sent)
            assertTrue(manager.session.value!!.followUps.entries.isEmpty())
        }
    }
}
