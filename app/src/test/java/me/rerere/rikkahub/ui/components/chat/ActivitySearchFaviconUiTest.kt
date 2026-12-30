package me.rerere.rikkahub.ui.components.chat

import android.app.Application
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.rikkahub.AppScope
import me.rerere.rikkahub.data.datastore.QuickSettingsCache
import me.rerere.rikkahub.data.datastore.SecretKeyManager
import me.rerere.rikkahub.data.datastore.testSecureStore
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.ui.components.ui.LocalSearchFaviconLoader
import me.rerere.rikkahub.ui.components.ui.SearchFaviconLoader
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    private class ImmediateFaviconLoader : SearchFaviconLoader {
        private val palette = listOf(Color.Red, Color.Blue, Color.Green, Color.Magenta, Color.Cyan)
        override fun peekCached(host: String): Painter =
            ColorPainter(palette[(host.hashCode() and Int.MAX_VALUE) % palette.size])

        override suspend fun load(context: Context, host: String, sizePx: Int): Painter =
            peekCached(host)
    }

    private class DeferredFaviconLoader(
        private val deferreds: Map<String, CompletableDeferred<Painter?>>,
    ) : SearchFaviconLoader {
        override fun peekCached(host: String): Painter? = null
        override suspend fun load(context: Context, host: String, sizePx: Int): Painter? =
            deferreds[host]?.await()
    }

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
            secretKeyManager = SecretKeyManager(testSecureStore()),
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
        val loader = ImmediateFaviconLoader()
        var pillState by mutableStateOf<ActivityState>(
            ActivityState.ToolUse(
                toolName = "search_web",
                displayName = "Searching web",
                searchUrls = emptyList(),
            )
        )

        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalSearchFaviconLoader provides loader) {
                    ActivityPillRow(
                        state = pillState,
                        onClick = {},
                        maxBubbleWidth = 320.dp,
                    )
                }
            }
        }

        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("search_favicon_fallback", useUnmergedTree = true).assertIsDisplayed()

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
    fun completedSingleAndMultipleSearchPillsRenderStackedFaviconsWithConsistentOpticalPadding() {
        val loader = ImmediateFaviconLoader()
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
                CompositionLocalProvider(LocalSearchFaviconLoader provides loader) {
                    ActivityPillRow(
                        state = pillState,
                        onClick = {},
                        maxBubbleWidth = 320.dp,
                    )
                }
            }
        }

        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertIsDisplayed()

        // Expanded single search pill: leftmost circle has equal inset on left, top, and bottom
        val singlePillBounds = compose.onNodeWithTag("activity_pill_search").getUnclippedBoundsInRoot()
        val singleFirstIconBounds = compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val singleLeft = (singleFirstIconBounds.left - singlePillBounds.left).value
        val singleTop = (singleFirstIconBounds.top - singlePillBounds.top).value
        val singleBottom = (singlePillBounds.bottom - singleFirstIconBounds.bottom).value
        assertEquals(PILL_FAVICON_OUTER_INSET.value, singleLeft, 0.75f)
        assertEquals(singleLeft, singleTop, 0.75f)
        assertEquals(singleTop, singleBottom, 0.75f)

        // Compact icon-only search pill: consistent inset on ALL 4 sides (left, top, bottom, right)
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

        val compactPillBounds = compose.onNodeWithTag("activity_pill_search").getUnclippedBoundsInRoot()
        val compactFirstBounds = compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val compactLastBounds = compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val compactLeft = (compactFirstBounds.left - compactPillBounds.left).value
        val compactRight = (compactPillBounds.right - compactLastBounds.right).value
        val compactTop = (compactFirstBounds.top - compactPillBounds.top).value
        val compactBottom = (compactPillBounds.bottom - compactFirstBounds.bottom).value
        assertEquals(PILL_FAVICON_OUTER_INSET.value, compactLeft, 0.75f)
        assertEquals(compactLeft, compactRight, 0.75f)
        assertEquals(compactLeft, compactTop, 0.75f)
        assertEquals(compactTop, compactBottom, 0.75f)
    }

    @Test
    fun searchFaviconsAppearProgressivelyOneByOneAsEachLoads() {
        val d1 = CompletableDeferred<Painter?>()
        val d2 = CompletableDeferred<Painter?>()
        val d3 = CompletableDeferred<Painter?>()
        val loader = DeferredFaviconLoader(
            mapOf(
                "pcgamer.com" to d1,
                "theverge.com" to d2,
                "ign.com" to d3,
            )
        )

        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalSearchFaviconLoader provides loader) {
                    ActivityPillRow(
                        state = ActivityState.ToolUse(
                            toolName = "search_web",
                            displayName = "Searching web",
                            searchUrls = step1Urls,
                        ),
                        onClick = {},
                        maxBubbleWidth = 320.dp,
                    )
                }
            }
        }

        // Before any icon finishes loading: fallback globe is shown, no empty placeholder circles
        compose.onNodeWithTag("search_favicon_fallback", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertDoesNotExist()

        // First icon finishes loading (out-of-order: theverge.com)
        d2.complete(ColorPainter(Color.Blue))
        compose.waitForIdle()
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertDoesNotExist()
        val widthAfterOne = compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).getUnclippedBoundsInRoot().let {
            (it.right - it.left).value
        }

        // Second icon finishes loading (pcgamer.com)
        d1.complete(ColorPainter(Color.Red))
        compose.waitForIdle()
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertDoesNotExist()
        val widthAfterTwo = compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).getUnclippedBoundsInRoot().let {
            (it.right - it.left).value
        }
        assertTrue(widthAfterTwo > widthAfterOne)

        // Third icon finishes loading (ign.com)
        d3.complete(ColorPainter(Color.Green))
        compose.waitForIdle()
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertIsDisplayed()
        val widthAfterThree = compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).getUnclippedBoundsInRoot().let {
            (it.right - it.left).value
        }
        assertTrue(widthAfterThree > widthAfterTwo)
    }

    @Test
    fun searchPillKeepsFallbackGlobeWhenAllFaviconsFailToLoad() {
        val loader = DeferredFaviconLoader(
            mapOf(
                "pcgamer.com" to CompletableDeferred<Painter?>(null),
                "theverge.com" to CompletableDeferred<Painter?>(null),
                "ign.com" to CompletableDeferred<Painter?>(null),
            )
        )

        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalSearchFaviconLoader provides loader) {
                    ActivityPillRow(
                        state = ActivityState.CompletedSingle(
                            type = ActivityType.SEARCH,
                            toolName = "search_web",
                            displayName = "Searching web",
                            searchUrls = step1Urls,
                        ),
                        onClick = {},
                        maxBubbleWidth = 320.dp,
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_fallback", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun timelinePanelSingleAndAccordionSearchTitlesRenderStackedFavicons() {
        val loader = ImmediateFaviconLoader()
        var entries by mutableStateOf<List<TimelineEntry>>(listOf(searchEntry("single-search")))

        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(
                    LocalSearchFaviconLoader provides loader,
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
        val loader = ImmediateFaviconLoader()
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
                CompositionLocalProvider(
                    LocalSearchFaviconLoader provides loader,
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

    @Test
    fun dynamicIslandLifecycleTransitionsSmoothlyAcrossAllStatesAndTucksOnHidden() {
        val loader = ImmediateFaviconLoader()
        var pillState by mutableStateOf<ActivityState>(ActivityState.Hidden)

        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalSearchFaviconLoader provides loader) {
                    ActivityPillRow(
                        state = pillState,
                        onClick = {},
                        maxBubbleWidth = 320.dp,
                    )
                }
            }
        }

        // Hidden initially -> no pill rendered
        compose.onNodeWithTag("activity_pill_reasoning").assertDoesNotExist()
        compose.onNodeWithTag("activity_pill_search").assertDoesNotExist()

        // Hidden -> Waiting -> Reasoning (with live title update)
        pillState = ActivityState.Waiting
        compose.waitForIdle()

        pillState = ActivityState.Reasoning(title = "Thinking")
        compose.waitForIdle()
        compose.onNodeWithTag("activity_pill_reasoning").assertHeightIsEqualTo(36.dp)

        pillState = ActivityState.Reasoning(title = "Analyzing benchmark comparisons")
        compose.waitForIdle()
        compose.onNodeWithTag("activity_pill_reasoning").assertHeightIsEqualTo(36.dp)

        // Reasoning -> ToolUse(search_web) -> CompletedSingle(SEARCH)
        pillState = ActivityState.ToolUse(
            toolName = "search_web",
            displayName = "Searching web",
            searchUrls = step1Urls,
        )
        compose.waitForIdle()
        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertIsDisplayed()

        pillState = ActivityState.CompletedSingle(
            type = ActivityType.SEARCH,
            toolName = "search_web",
            displayName = "Searching web",
            searchUrls = step1Urls,
        )
        compose.waitForIdle()
        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertIsDisplayed()

        // Split into CompletedMultiple (Reasoning + Search)
        pillState = ActivityState.CompletedMultiple(
            reasoningDurationMs = 2400L,
            activityTypes = listOf(ActivityType.SEARCH),
            searchUrls = step2Urls,
        )
        compose.waitForIdle()
        compose.onNodeWithTag("activity_pill_reasoning").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertIsDisplayed()

        // Tuck away to Hidden cleanly
        pillState = ActivityState.Hidden
        compose.waitForIdle()
        compose.onNodeWithTag("activity_pill_reasoning").assertDoesNotExist()
        compose.onNodeWithTag("activity_pill_search").assertDoesNotExist()
    }

    @Test
    fun pillNeverDisappearsOnKeySwapAfterReasoningAndSuppressesBriefWaitingGap() {
        val loader = ImmediateFaviconLoader()
        var pillKey by mutableStateOf<Any>("phantom-node-id")
        var pillState by mutableStateOf<ActivityState>(
            ActivityState.Reasoning(title = "Working through the problem")
        )

        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalSearchFaviconLoader provides loader) {
                    ActivityPillRow(
                        state = pillState,
                        onClick = {},
                        maxBubbleWidth = 320.dp,
                        key = pillKey,
                    )
                }
            }
        }

        compose.onNodeWithTag("activity_pill_reasoning").assertIsDisplayed().assertHeightIsEqualTo(36.dp)

        // Simulate phantom -> real node UUID swap + brief post-reasoning Waiting gap
        compose.mainClock.autoAdvance = false
        pillKey = "real-node-id"
        pillState = ActivityState.Waiting
        compose.mainClock.advanceTimeBy(120L)
        compose.waitForIdle()

        // Pill must remain visible (no disappearance on key swap, no premature flash to Waiting dots)
        compose.onNodeWithTag("activity_pill_reasoning").assertIsDisplayed().assertHeightIsEqualTo(36.dp)

        // Real next step arrives within the 380ms debounce window -> transitions directly to search
        pillState = ActivityState.ToolUse(
            toolName = "search_web",
            displayName = "Searching web",
            searchUrls = step1Urls,
        )
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()

        compose.onNodeWithTag("activity_pill_search").assertIsDisplayed().assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun multiSearchTransitionsAcrossVaryingIconCountsAndNoIconsStaySmooth() {
        val step2a = CompletableDeferred<Painter?>()
        val step2b = CompletableDeferred<Painter?>()
        val hybridLoader = object : SearchFaviconLoader {
            private val cached = mapOf(
                "pcgamer.com" to ColorPainter(Color.Red),
                "theverge.com" to ColorPainter(Color.Blue),
                "ign.com" to ColorPainter(Color.Green),
            )
            override fun peekCached(host: String): Painter? = cached[host]
            override suspend fun load(context: Context, host: String, sizePx: Int): Painter? =
                cached[host] ?: when (host) {
                    "anandtech.com" -> step2a.await()
                    "techpowerup.com" -> step2b.await()
                    else -> null
                }
        }

        var pillState by mutableStateOf<ActivityState>(
            ActivityState.ToolUse(
                toolName = "search_web",
                displayName = "Searching web",
                searchUrls = step1Urls, // 3 icons
            )
        )

        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalSearchFaviconLoader provides hybridLoader) {
                    ActivityPillRow(
                        state = pillState,
                        onClick = {},
                        maxBubbleWidth = 320.dp,
                    )
                }
            }
        }

        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertIsDisplayed()

        // Step 2 has 2 uncached icons -> Step 1 stays calmly visible while Step 2 loads, then swaps to 2 icons
        pillState = ActivityState.ToolUse(
            toolName = "search_web",
            displayName = "Searching web",
            searchUrls = listOf("https://anandtech.com/1", "https://techpowerup.com/2"),
        )
        compose.waitForIdle()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertIsDisplayed()

        step2a.complete(ColorPainter(Color.Cyan))
        step2b.complete(ColorPainter(Color.Magenta))
        compose.waitForIdle()
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertDoesNotExist()

        // Step 3 has no URLs -> transitions cleanly to fallback globe
        pillState = ActivityState.ToolUse(
            toolName = "search_web",
            displayName = "Searching web",
            searchUrls = emptyList(),
        )
        compose.waitForIdle()
        compose.onNodeWithTag("search_favicon_fallback", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertDoesNotExist()

        // Step 4 returns to 3 icons -> renders cleanly at 36dp
        pillState = ActivityState.ToolUse(
            toolName = "search_web",
            displayName = "Searching web",
            searchUrls = step1Urls,
        )
        compose.waitForIdle()
        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertIsDisplayed()

        // Step 5 prefix-shrinks 3 -> 1 (scraping top result): foreground disc stays anchored while
        // trailing discs tuck behind it and pill width narrows smoothly without bouncing
        pillState = ActivityState.ToolUse(
            toolName = "scrape_web",
            displayName = "Reading page",
            searchUrls = listOf(step1Urls.first()),
        )
        compose.waitForIdle()
        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun midStackShrinkMixedCacheCoalescingAndRapidPillLifecycleRenderCleanly() {
        val uncachedB = CompletableDeferred<Painter?>()
        val uncachedC = CompletableDeferred<Painter?>()
        val loader = object : SearchFaviconLoader {
            private val cached = mutableMapOf<String, Painter>(
                "pcgamer.com" to ColorPainter(Color.Red),
                "theverge.com" to ColorPainter(Color.Blue),
                "ign.com" to ColorPainter(Color.Green),
                "anandtech.com" to ColorPainter(Color.Cyan),
                "techpowerup.com" to ColorPainter(Color.Magenta),
            )
            override fun peekCached(host: String): Painter? = cached[host]
            override suspend fun load(context: Context, host: String, sizePx: Int): Painter? =
                cached[host] ?: when (host) {
                    "notebookcheck.net" -> uncachedB.await()
                    "arstechnica.com" -> uncachedC.await()
                    else -> null
                }
        }

        var pillState by mutableStateOf<ActivityState>(ActivityState.Waiting)

        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalSearchFaviconLoader provides loader) {
                    ActivityPillRow(
                        state = pillState,
                        onClick = {},
                        maxBubbleWidth = 320.dp,
                    )
                }
            }
        }

        // Waiting -> Reasoning -> Search(3 cached) -> mid-stack shrink [A, B, C] -> [B] -> new [D] -> empty []
        compose.waitForIdle()

        pillState = ActivityState.Reasoning(title = "Planning search queries")
        compose.waitForIdle()
        compose.onNodeWithTag("activity_pill_reasoning").assertIsDisplayed().assertHeightIsEqualTo(36.dp)

        pillState = ActivityState.ToolUse(
            toolName = "search_web",
            displayName = "Searching web",
            searchUrls = step1Urls, // [pcgamer.com, theverge.com, ign.com]
        )
        compose.waitForIdle()
        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertIsDisplayed()

        // Mid-stack shrink [A, B, C] -> [B]: kept host slides smoothly to slot 0 while A and C exit
        pillState = ActivityState.ToolUse(
            toolName = "scrape_web",
            displayName = "Reading page",
            searchUrls = listOf("https://theverge.com/article-2"),
        )
        compose.waitForIdle()
        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertDoesNotExist()

        // Mixed-cache 3-icon batch (1 cached anandtech + 2 uncached notebookcheck, arstechnica) coalesces cleanly
        pillState = ActivityState.ToolUse(
            toolName = "search_web",
            displayName = "Searching benchmarks",
            searchUrls = listOf(
                "https://anandtech.com/1",
                "https://notebookcheck.net/2",
                "https://arstechnica.com/3",
            ),
        )
        compose.waitForIdle()
        uncachedB.complete(ColorPainter(Color.Yellow))
        uncachedC.complete(ColorPainter(Color.Gray))
        compose.waitForIdle()
        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertIsDisplayed()

        // Brand-new single host shrink [3] -> [techpowerup]
        pillState = ActivityState.ToolUse(
            toolName = "scrape_web",
            displayName = "Reading review",
            searchUrls = listOf("https://techpowerup.com/bench-2"),
        )
        compose.waitForIdle()
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_1", useUnmergedTree = true).assertDoesNotExist()

        // Shrink to fallback globe [] -> Waiting dots -> Replying -> CompletedMultiple
        pillState = ActivityState.ToolUse(
            toolName = "search_web",
            displayName = "Searching web",
            searchUrls = emptyList(),
        )
        compose.waitForIdle()
        compose.onNodeWithTag("search_favicon_fallback", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_stack", useUnmergedTree = true).assertDoesNotExist()

        pillState = ActivityState.Waiting
        compose.waitForIdle()

        pillState = ActivityState.Replying
        compose.waitForIdle()

        pillState = ActivityState.CompletedMultiple(
            reasoningDurationMs = 1800L,
            activityTypes = listOf(ActivityType.SEARCH),
            searchUrls = step1Urls,
        )
        compose.waitForIdle()
        compose.onNodeWithTag("activity_pill_reasoning").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("activity_pill_search").assertHeightIsEqualTo(36.dp)
        compose.onNodeWithTag("search_favicon_item_0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("search_favicon_item_2", useUnmergedTree = true).assertIsDisplayed()
    }
}
