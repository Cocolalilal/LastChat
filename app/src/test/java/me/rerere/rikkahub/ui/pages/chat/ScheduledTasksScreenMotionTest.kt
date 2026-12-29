package me.rerere.rikkahub.ui.pages.chat

import android.app.Application
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import me.rerere.rikkahub.R
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.util.UUID

/** Exercise the actual chat-menu scheduler and native pickers; no work is scheduled
 * and no model key, phone control, or notification permission is required. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ScheduledTasksScreenMotionTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    private val visible = mutableStateOf(true)
    private fun text(id: Int) = ui.activity.getString(id)
    private val list = SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex)
    private fun titleTop() = ui.onNodeWithText(text(R.string.task_scheduler_title))
        .fetchSemanticsNode().boundsInRoot.top

    private fun mount() {
        val conversation = UUID.randomUUID().toString()
        ui.setContent {
            MaterialTheme {
                if (visible.value) ScheduledTasksSheet(
                    conversation, "synthetic-model", "Test model", false,
                    true, {}, { visible.value = false },
                )
            }
        }
        // DataStore delivers the first actual list asynchronously.
        ui.waitUntil(10_000) { ui.onAllNodes(list).fetchSemanticsNodes().isNotEmpty() }
        ui.waitForIdle()
    }

    @Test fun changingRepeatModeAndDraftHeightDoesNotMoveTheTitle() {
        mount()
        val initial = titleTop()
        val draft = "First line\nSecond line\nThird line\nFourth line"
        ui.onNode(hasSetTextAction()).performTextInput(draft)
        ui.onNodeWithText(text(R.string.task_scheduler_daily)).performScrollTo().performClick()
        ui.onNodeWithText(text(R.string.task_scheduler_repeat_note)).assertExists()
        assertEquals(initial, titleTop(), 1f)
        ui.onNodeWithText(text(R.string.task_scheduler_once)).performScrollTo().performClick()
        ui.onNode(list).performScrollToIndex(0)
        ui.onNode(hasSetTextAction()).assertTextContains(draft)
        assertEquals(initial, titleTop(), 1f)
    }

    @Test fun downwardSwipeAtTopStaysInsideEditorAndExplicitCloseWorks() {
        mount()
        val initial = titleTop()
        ui.onNode(list).performScrollToIndex(0).performTouchInput { swipeDown() }
        ui.waitForIdle()
        assertTrue(visible.value)
        assertEquals(initial, titleTop(), 1f)
        ui.onNodeWithText(text(R.string.task_scheduler_close)).performClick()
        ui.onNodeWithText(text(R.string.task_scheduler_title)).assertDoesNotExist()
    }

    @Test fun dateAndTimePickerDismissalPreservesDraftAndFrame() {
        mount()
        val initial = titleTop()
        ui.onNode(hasSetTextAction()).performTextInput("Keep my draft")
        for ((label, type) in listOf(R.string.task_scheduler_date to DatePickerDialog::class.java,
            R.string.task_scheduler_time to TimePickerDialog::class.java)) {
            ui.onNodeWithText(text(label)).performScrollTo().performClick()
            ui.runOnIdle {
                val dialog = requireNotNull(ShadowDialog.getLatestDialog())
                assertTrue(type.isInstance(dialog) && dialog.isShowing)
                dialog.cancel()
            }
            ui.waitForIdle()
            assertEquals(initial, titleTop(), 1f)
        }
        ui.onNode(list).performScrollToIndex(0)
        ui.onNode(hasSetTextAction()).assertTextContains("Keep my draft")
    }
}
