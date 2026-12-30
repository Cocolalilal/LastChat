package me.rerere.rikkahub.ui.components.richtext

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.ui.context.LocalSettings
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MarkdownTableResponsiveTest {
    @get:Rule val rule = createComposeRule()

    private val left = "गेहूँ की फसल में सिंचाई के बाद मिट्टी की नमी जाँचें"
    private val right = "Inspect leaves for yellow rust and consult a local agriculture specialist"

    @Test fun longHindiAndLatinCellsWrapWithinNarrowBubble() {
        rule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalSettings provides Settings()) {
                    Box(Modifier.width(280.dp)) {
                        MarkdownBlock("| फसल | सलाह |\n| --- | --- |\n| $left | $right |")
                    }
                }
            }
        }
        rule.waitForIdle()
        val viewport = rule.onNodeWithTag("markdown_table_scroll", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        for ((index, text) in listOf(left, right).withIndex()) {
            val cell = rule.onNode(hasText(text) and hasAnyAncestor(hasTestTag("markdown_table_body_0_$index")),
                useUnmergedTree = true)
            cell.assertIsDisplayed()
            val bounds = cell.fetchSemanticsNode().boundsInRoot
            assertTrue(bounds.left >= viewport.left - 1f && bounds.right <= viewport.right + 1f)
            assertTrue(bounds.height > 20f)
        }
        rule.onNodeWithTag("markdown_table_scroll_hint", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun wideTableShowsHintAndAllowsLastColumnToScrollIntoView() {
        rule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalSettings provides Settings()) {
                    Box(Modifier.width(280.dp)) {
                        MarkdownBlock("| फसल | सलाह | निरीक्षण | संदर्भ |\n| --- | --- | --- | --- |\n| $left | $right | Check healthy leaves before treatment | अंतिम संदर्भ |")
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("markdown_table_scroll_hint", useUnmergedTree = true).assertIsDisplayed()
        val viewport = rule.onNodeWithTag("markdown_table_scroll", useUnmergedTree = true)
        viewport.performSemanticsAction(SemanticsActions.ScrollBy) { it(10000f, 0f) }
        rule.waitForIdle()
        rule.onNode(hasText("अंतिम संदर्भ") and hasAnyAncestor(hasTestTag("markdown_table_body_0_3")),
            useUnmergedTree = true).assertIsDisplayed()
    }
}
