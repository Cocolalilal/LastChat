package me.rerere.rikkahub.ui.components.chat

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.cancel
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.rikkahub.AppScope
import me.rerere.rikkahub.data.datastore.QuickSettingsCache
import me.rerere.rikkahub.data.datastore.SecretKeyManager
import me.rerere.rikkahub.data.datastore.SecureStore
import me.rerere.rikkahub.data.datastore.SettingsStore
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ActivitySearchFaviconUiTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var appScope: AppScope

    @Before
    fun setUp() {
        if (GlobalContext.getOrNull() != null) {
            stopKoin()
        }
        appScope = AppScope()
        val context = RuntimeEnvironment.getApplication()
        val settingsStore = SettingsStore(
            context = context,
            scope = appScope,
            quickCache = QuickSettingsCache(context),
            secretKeyManager = SecretKeyManager(SecureStore(context)),
        )
        startKoin {
            modules(
                module {
                    single { settingsStore }
                }
            )
        }
    }

    @After
    fun tearDown() {
        stopKoin()
        appScope.cancel()
    }

    private val step1Urls = listOf(
        "https://pcgamer.com/article-1",
        "https://theverge.com/article-2",
        "https://ign.com/article-3",
        "https://kotaku.com/article-4",
    )

    private val step2Urls = listOf(
        "https://anandtech.com/bench-1",
        "https://techpowerup.com/bench-2",
        "https://notebookcheck.net/bench-3",
    )

    private fun searchEntry(id: String = "search-1") = TimelineEntry.ToolCall(
        id = id,
        toolName = "search_web",
        displayName = "Searching web",
        argumentsText = """{"query":"gpu benchmarks"}""",
        resultText = null,
        argumentsJson = buildJsonObject { put("query", "gpu benchmarks") },
        resultJson = buildJsonObject {
            put("items", buildJsonArray {
                step1Urls.forEachIndexed { idx, url ->
                    add(buildJsonObject {
                        put("title", "Source ${idx + 1}")
                        put("url", url)
                        put("text", "Snippet ${idx + 1}")
                    })
                }
            })
        },
    )

    @Test
    fun liveSearchPillTransitionsAcrossStepsAndKeeps36dpHeight() {
        var pillState by mutableStateOf<ActivityState>(
            ActivityState.ToolUse(
                toolName = "search_web",
                displayName = "Searching web",
                searchUrls = emptyList(),
            )
        )

        compose.setContent {
            MaterialTheme {
                ActivityPillRow(
                    state = pillState,
                    onClick = {},
                    maxBubbleWidth = 320.dp,
                )
            }
        }

        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertDoesNotExist()

        // Step 1 results arrive -> 3 overlapping favicons appear
        pillState = ActivityState.ToolUse(
            toolName = "search_web",
            displayName = "Searching web",
            searchUrls = step1Urls,
        )
        compose.waitForIdle()

        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_3", useUnmergedTree = true).assertDoesNotExist()

        // Step 2 results arrive -> transitions cleanly to next 3 websites
        pillState = ActivityState.ToolUse(
            toolName = "search_web",
            displayName = "Searching web",
            searchUrls = step2Urls,
        )
        compose.waitForIdle()

        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun completedSingleAndMultipleSearchPillsRenderStackedFaviconsAt36dp() {
        var pillState by mutableStateOf<ActivityState>(
            ActivityState.CompletedSingle(
                type = ActivityType.SEARCH,
                toolName = "search_web",
                displayName = "Searching web",
                count = 2,
                searchUrls = step1Urls,
            )
        )

        compose.setContent {
            MaterialTheme {
                ActivityPillRow(
                    state = pillState,
                    onClick = {},
                    maxBubbleWidth = 320.dp,
                )
            }
        }

        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertIsDisplayed()

        pillState = ActivityState.CompletedMultiple(
            reasoningDurationMs = 1500L,
            activityTypes = listOf(ActivityType.SEARCH),
            searchUrls = step2Urls,
        )
        compose.waitForIdle()

        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun timelinePanelSingleAndAccordionSearchTitlesRenderStackedFavicons() {
        var entries by mutableStateOf<List<TimelineEntry>>(listOf(searchEntry("single-search")))

        compose.setContent {
            MaterialTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    me.rerere.rikkahub.ui.context.LocalToaster provides androidx.compose.runtime.remember {
                        me.rerere.rikkahub.ui.components.ui.AppToasterState()
                    }
                ) {
                    ActivityTimelinePanel(entries = entries)
                }
            }
        }

        // Single-entry timeline header shows stacked favicons
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertIsDisplayed()

        // Multi-entry accordion layout shows stacked favicons in the search entry title
        entries = listOf(
            TimelineEntry.Reasoning(
                id = "reasoning-1",
                content = "Planning search",
                durationMs = 1200L,
            ),
            searchEntry("accordion-search"),
        )
        compose.waitForIdle()

        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun classicModeHidesStackedFaviconsInPillAndTimeline() {
        var pillState by mutableStateOf<ActivityState>(
            ActivityState.ToolUse(
                toolName = "search_web",
                displayName = "Searching web",
                searchUrls = step1Urls,
            )
        )
        var entries by mutableStateOf<List<TimelineEntry>>(listOf(searchEntry("single-search")))

        compose.setContent {
            MaterialTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    me.rerere.rikkahub.ui.context.LocalToaster provides androidx.compose.runtime.remember {
                        me.rerere.rikkahub.ui.components.ui.AppToasterState()
                    }
                ) {
                    androidx.compose.foundation.layout.Column {
                        ActivityPillRow(
                            state = pillState,
                            onClick = {},
                            showSearchSiteIcons = false,
                            maxBubbleWidth = 320.dp,
                        )
                        ActivityTimelinePanel(
                            entries = entries,
                            showSearchSiteIcons = false,
                        )
                    }
                }
            }
        }

        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertDoesNotExist()

        // Completed single & multi-entry accordion also stay on classic globe icon
        pillState = ActivityState.CompletedMultiple(
            reasoningDurationMs = 1200L,
            activityTypes = listOf(ActivityType.SEARCH),
            searchUrls = step1Urls,
        )
        entries = listOf(
            TimelineEntry.Reasoning(
                id = "reasoning-1",
                content = "Planning search",
                durationMs = 1200L,
            ),
            searchEntry("accordion-search"),
        )
        compose.waitForIdle()

        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertDoesNotExist()
    }
}
