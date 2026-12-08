package me.rerere.rikkahub.ui.components.chat

import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.MessageNode
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.getEffectiveDisplaySetting
import me.rerere.rikkahub.ui.components.ui.distinctFaviconUrls
import me.rerere.rikkahub.ui.components.ui.faviconHostSignature
import me.rerere.rikkahub.ui.components.ui.isAdditiveFaviconUpdate
import me.rerere.rikkahub.ui.components.ui.isPrefixShrinkFaviconUpdate
import me.rerere.rikkahub.ui.components.ui.normalizedFaviconHost
import me.rerere.rikkahub.ui.components.ui.searchFaviconDiscExit
import me.rerere.rikkahub.ui.components.ui.searchFaviconLoadReveal
import me.rerere.rikkahub.ui.components.ui.searchFaviconRippleEnter
import me.rerere.rikkahub.ui.components.ui.searchFaviconRippleExit
import me.rerere.rikkahub.ui.theme.AppShapes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

class ActivitySearchFaviconTest {

    private fun searchResultJson(vararg urls: String) = buildJsonObject {
        put("items", buildJsonArray {
            urls.forEachIndexed { idx, url ->
                add(buildJsonObject {
                    put("title", "Result ${idx + 1}")
                    put("url", url)
                    put("text", "Snippet ${idx + 1}")
                })
            }
        })
    }

    @Test
    fun distinctFaviconUrls_deduplicatesWwwAndCapsAtThree() {
        val urls = distinctFaviconUrls(
            listOf(
                "not-a-url",
                "https://www.pcgamer.com/article-1",
                "https://pcgamer.com/article-2",
                "https://theverge.com/news/1",
                "https://www.theverge.com/news/2",
                "https://arstechnica.com/tech/1",
                "https://tomshardware.com/reviews/1",
            )
        )

        assertEquals(
            listOf(
                "https://www.pcgamer.com/article-1",
                "https://theverge.com/news/1",
                "https://arstechnica.com/tech/1",
            ),
            urls,
        )
        assertEquals(
            listOf("pcgamer.com", "theverge.com", "arstechnica.com"),
            faviconHostSignature(urls),
        )
    }

    @Test
    fun extractSearchUrlsFromJson_supportsSearchItemsAndScrapeArgs() {
        val searchEntry = TimelineEntry.ToolCall(
            id = "search-1",
            toolName = "search_web",
            displayName = "Searching web",
            argumentsText = """{"query":"gpu"}""",
            resultText = null,
            argumentsJson = buildJsonObject { put("query", "gpu") },
            resultJson = searchResultJson(
                "https://pcgamer.com/a",
                "https://www.pcgamer.com/b",
                "https://theverge.com/c",
                "https://ign.com/d",
                "https://polygon.com/e",
            ),
        )
        assertEquals(
            listOf("https://pcgamer.com/a", "https://theverge.com/c", "https://ign.com/d"),
            searchEntry.searchFaviconUrls(),
        )

        val scrapeEntry = TimelineEntry.ToolCall(
            id = "scrape-1",
            toolName = "scrape_web",
            displayName = "Reading page",
            argumentsText = """{"url":"https://developer.android.com/compose"}""",
            resultText = null,
            argumentsJson = null,
            resultJson = null,
            isLoading = true,
        )
        assertEquals(
            listOf("https://developer.android.com/compose"),
            scrapeEntry.searchFaviconUrls(),
        )
    }

    @Test
    fun deriveActivityState_transitionsUrlsAcrossMultiStepLiveSearchAndCompletion() {
        val call1 = UIMessagePart.ToolCall(
            toolCallId = "s1",
            toolName = "search_web",
            arguments = """{"query":"step 1"}""",
        )
        val result1 = UIMessagePart.ToolResult(
            toolCallId = "s1",
            toolName = "search_web",
            arguments = buildJsonObject { put("query", "step 1") },
            content = searchResultJson(
                "https://pcgamer.com/1",
                "https://theverge.com/1",
                "https://ign.com/1",
                "https://kotaku.com/1",
            ),
        )
        val call2 = UIMessagePart.ToolCall(
            toolCallId = "s2",
            toolName = "search_web",
            arguments = """{"query":"step 2"}""",
        )
        val result2 = UIMessagePart.ToolResult(
            toolCallId = "s2",
            toolName = "search_web",
            arguments = buildJsonObject { put("query", "step 2") },
            content = searchResultJson(
                "https://anandtech.com/2",
                "https://techpowerup.com/2",
                "https://notebookcheck.net/2",
            ),
        )
        val scrapeCall = UIMessagePart.ToolCall(
            toolCallId = "sc1",
            toolName = "scrape_web",
            arguments = """{"url":"https://techpowerup.com/review"}""",
        )

        // Step 1a: initial search_web in flight -> no URLs yet
        val state1a = deriveActivityState(parts = listOf(call1), loading = true) as ActivityState.ToolUse
        assertEquals("search_web", state1a.toolName)
        assertTrue(state1a.searchUrls.isEmpty())

        // Step 1b: search_web #1 finishes, model digesting results -> keeps Search pill with step 1 URLs
        val state1b = deriveActivityState(parts = listOf(call1, result1), loading = true) as ActivityState.ToolUse
        assertEquals(
            listOf("https://pcgamer.com/1", "https://theverge.com/1", "https://ign.com/1"),
            state1b.searchUrls,
        )

        // Step 2a: consecutive search_web #2 starts -> holds step 1 URLs smoothly until step 2 returns
        val state2a = deriveActivityState(parts = listOf(call1, result1, call2), loading = true) as ActivityState.ToolUse
        assertEquals(
            listOf("https://pcgamer.com/1", "https://theverge.com/1", "https://ign.com/1"),
            state2a.searchUrls,
        )

        // Step 2b: search_web #2 completes -> transitions to step 2 URLs
        val state2b = deriveActivityState(parts = listOf(call1, result1, call2, result2), loading = true) as ActivityState.ToolUse
        assertEquals(
            listOf("https://anandtech.com/2", "https://techpowerup.com/2", "https://notebookcheck.net/2"),
            state2b.searchUrls,
        )

        // Step 3: active scrape_web immediately exposes URL from arguments
        val state3 = deriveActivityState(
            parts = listOf(call1, result1, call2, result2, scrapeCall),
            loading = true,
        ) as ActivityState.ToolUse
        assertEquals("scrape_web", state3.toolName)
        assertEquals(listOf("https://techpowerup.com/review"), state3.searchUrls)

        // Completed single category (SEARCH): latest-first backfill up to 3 distinct hosts
        val completedSingle = deriveActivityState(
            parts = listOf(call1, result1, call2, result2),
            loading = false,
        ) as ActivityState.CompletedSingle
        assertEquals(ActivityType.SEARCH, completedSingle.type)
        assertEquals(
            listOf("https://anandtech.com/2", "https://techpowerup.com/2", "https://notebookcheck.net/2"),
            completedSingle.searchUrls,
        )

        // Completed multiple categories (Reasoning + Search): propagates searchUrls to SEARCH ActivityItem
        val now = Clock.System.now()
        val completedMultiple = deriveActivityState(
            parts = listOf(
                UIMessagePart.Reasoning(
                    reasoning = "Thinking",
                    createdAt = now - 2.seconds,
                    finishedAt = now,
                ),
                call1,
                result1,
            ),
            loading = false,
        ) as ActivityState.CompletedMultiple
        assertEquals(
            listOf("https://pcgamer.com/1", "https://theverge.com/1", "https://ign.com/1"),
            completedMultiple.searchUrls,
        )
        val items = buildActivityItemsFromMultiple(completedMultiple)
        assertTrue(items.first { it.type == ActivityType.REASONING }.searchUrls.isEmpty())
        assertEquals(
            listOf("https://pcgamer.com/1", "https://theverge.com/1", "https://ign.com/1"),
            items.first { it.type == ActivityType.SEARCH }.searchUrls,
        )
    }

    @Test
    fun deriveActivityState_doesNotCarryStaleSearchUrlsAcrossInterveningReasoning() {
        val now = Clock.System.now()
        val state = deriveActivityState(
            parts = listOf(
                UIMessagePart.ToolCall("s1", "search_web", """{"query":"old"}"""),
                UIMessagePart.ToolResult(
                    toolCallId = "s1",
                    toolName = "search_web",
                    arguments = buildJsonObject { put("query", "old") },
                    content = searchResultJson("https://pcgamer.com/old"),
                ),
                UIMessagePart.Reasoning(
                    reasoning = "Analyzing old results",
                    createdAt = now - 2.seconds,
                    finishedAt = now,
                ),
                UIMessagePart.ToolCall("s2", "search_web", """{"query":"new"}"""),
            ),
            loading = true,
        ) as ActivityState.ToolUse

        assertTrue(state.searchUrls.isEmpty())
    }

    @Test
    fun activityStateSignature_changesWhenSearchToolResultUrlsChange() {
        val nodeId = Uuid.random()
        val messageId = Uuid.random()
        val call = UIMessagePart.ToolCall("s1", "search_web", """{"query":"q"}""")
        val groupA = MessageTurnGroup(
            nodes = listOf(
                MessageNode(
                    id = nodeId,
                    messages = listOf(
                        UIMessage(
                            id = messageId,
                            role = MessageRole.ASSISTANT,
                            parts = listOf(
                                call,
                                UIMessagePart.ToolResult(
                                    toolCallId = "s1",
                                    toolName = "search_web",
                                    arguments = buildJsonObject { put("query", "q") },
                                    content = searchResultJson("https://pcgamer.com/1"),
                                ),
                            ),
                        )
                    ),
                )
            ),
            role = MessageRole.ASSISTANT,
        )
        val groupB = MessageTurnGroup(
            nodes = listOf(
                MessageNode(
                    id = nodeId,
                    messages = listOf(
                        UIMessage(
                            id = messageId,
                            role = MessageRole.ASSISTANT,
                            parts = listOf(
                                call,
                                UIMessagePart.ToolResult(
                                    toolCallId = "s1",
                                    toolName = "search_web",
                                    arguments = buildJsonObject { put("query", "q") },
                                    content = searchResultJson("https://theverge.com/1"),
                                ),
                            ),
                        )
                    ),
                )
            ),
            role = MessageRole.ASSISTANT,
        )

        assertNotEquals(
            groupA.activityStateSignature(loading = true),
            groupB.activityStateSignature(loading = true),
        )
    }

    @Test
    fun rippleEnterAndExitCurves_staggerAndSettleCleanly() {
        // Start of transition: incoming icons hidden, outgoing icons visible
        val enterStart0 = searchFaviconRippleEnter(0f, index = 0, count = 3)
        assertEquals(0f, enterStart0.alpha, 0.0001f)
        assertTrue(enterStart0.translationXFraction < 0f)
        assertTrue(enterStart0.translationYFraction > 0f)
        assertTrue(enterStart0.scale < 1f)

        val exitStart0 = searchFaviconRippleExit(0f, index = 0, count = 3)
        assertEquals(1f, exitStart0.alpha, 0.0001f)
        assertEquals(1f, exitStart0.scale, 0.0001f)

        // Mid-transition ripple ordering: icon 0 leads icon 1 which leads icon 2
        val mid0 = searchFaviconRippleEnter(0.50f, index = 0, count = 3)
        val mid1 = searchFaviconRippleEnter(0.50f, index = 1, count = 3)
        val mid2 = searchFaviconRippleEnter(0.50f, index = 2, count = 3)
        assertTrue(mid0.alpha > mid1.alpha)
        assertTrue(mid1.alpha > mid2.alpha)
        assertTrue(mid0.scale > mid1.scale)
        assertTrue(mid1.scale > mid2.scale)

        // Outgoing icons have completely exited by progress = 0.5f
        for (i in 0 until 3) {
            val exitDone = searchFaviconRippleExit(0.50f, index = i, count = 3)
            assertEquals(0f, exitDone.alpha, 0.0001f)
            assertTrue(exitDone.translationYFraction < 0f)
        }

        // End of transition: all incoming icons settled cleanly at rest
        for (i in 0 until 3) {
            val settled = searchFaviconRippleEnter(1f, index = i, count = 3)
            assertEquals(1f, settled.alpha, 0.0001f)
            assertEquals(0f, settled.translationXFraction, 0.0001f)
            assertEquals(0f, settled.translationYFraction, 0.0001f)
            assertEquals(1f, settled.scale, 0.0001f)
        }
    }

    @Test
    fun deriveActivityState_classicModeDisablesSearchSiteIconsAndPostSearchHold() {
        val call = UIMessagePart.ToolCall(
            toolCallId = "s1",
            toolName = "search_web",
            arguments = """{"query":"step 1"}""",
        )
        val result = UIMessagePart.ToolResult(
            toolCallId = "s1",
            toolName = "search_web",
            arguments = buildJsonObject { put("query", "step 1") },
            content = searchResultJson("https://pcgamer.com/1", "https://theverge.com/1"),
        )
        val scrapeCall = UIMessagePart.ToolCall(
            toolCallId = "sc1",
            toolName = "scrape_web",
            arguments = """{"url":"https://pcgamer.com/1"}""",
        )

        // Post-search live handoff returns Waiting in classic mode
        assertEquals(
            ActivityState.Waiting,
            deriveActivityState(
                parts = listOf(call, result),
                loading = true,
                showSearchSiteIcons = false,
            ),
        )

        // Active scrape_web has empty searchUrls in classic mode
        val liveScrape = deriveActivityState(
            parts = listOf(scrapeCall),
            loading = true,
            showSearchSiteIcons = false,
        ) as ActivityState.ToolUse
        assertTrue(liveScrape.searchUrls.isEmpty())

        // Completed single has empty searchUrls in classic mode
        val completed = deriveActivityState(
            parts = listOf(call, result),
            loading = false,
            showSearchSiteIcons = false,
        ) as ActivityState.CompletedSingle
        assertTrue(completed.searchUrls.isEmpty())
    }

    @Test
    fun effectiveDisplaySetting_respectsGlobalAndAssistantSearchSiteIconsOverride() {
        val globalOff = me.rerere.rikkahub.data.datastore.Settings(
            displaySetting = me.rerere.rikkahub.data.datastore.DisplaySetting(showSearchSiteIcons = false),
        )
        val assistantDefault = me.rerere.rikkahub.data.model.Assistant()
        val assistantForceOn = me.rerere.rikkahub.data.model.Assistant(
            uiSettings = me.rerere.rikkahub.data.model.AssistantUISettings(showSearchSiteIcons = true),
        )

        assertEquals(false, globalOff.getEffectiveDisplaySetting(assistantDefault).showSearchSiteIcons)
        assertEquals(true, globalOff.getEffectiveDisplaySetting(assistantForceOn).showSearchSiteIcons)
    }

    @Test
    fun activityPillFaviconGeometry_isOpticallyConcentricWithCapsuleEndcap() {
        // Capsule radius is exact half of 36dp pill height (18dp)
        assertEquals(36.dp, PILL_HEIGHT)
        assertEquals(18.dp, PILL_CAPSULE_RADIUS)

        // Concentric rule: outerRadius - visibleInset == visibleCircleRadius
        val visibleRadius = PILL_FAVICON_VISIBLE_SIZE / 2
        assertEquals(
            AppShapes.concentric(PILL_CAPSULE_RADIUS, PILL_FAVICON_VISIBLE_INSET),
            visibleRadius,
        )

        // Outer inset + cutout ring equals visible inset on top, bottom, and start
        assertEquals(PILL_FAVICON_VISIBLE_INSET, PILL_FAVICON_OUTER_INSET + PILL_FAVICON_RING_WIDTH)

        // Search pill uses concentric favicon start inset when site icons are enabled, and icon inset in classic mode
        val searchLive = ActivityState.ToolUse(toolName = "search_web", displayName = "Searching web")
        val searchPadding = compactPillContentPadding(searchLive, showSearchSiteIcons = true)
        assertEquals(PILL_FAVICON_OUTER_INSET, searchPadding.calculateStartPadding(LayoutDirection.Ltr))
        assertEquals(ACTIVITY_HEADER_HORIZONTAL, searchPadding.calculateEndPadding(LayoutDirection.Ltr))

        val classicPadding = compactPillContentPadding(searchLive, showSearchSiteIcons = false)
        assertEquals(PILL_ICON_INSET, classicPadding.calculateStartPadding(LayoutDirection.Ltr))
        assertEquals(ACTIVITY_HEADER_HORIZONTAL, classicPadding.calculateEndPadding(LayoutDirection.Ltr))
    }

    @Test
    fun loadRevealCurveAndAdditiveUpdateDetection_behaveSmoothly() {
        val start = searchFaviconLoadReveal(0f)
        assertEquals(0f, start.alpha, 0.0001f)
        assertTrue(start.translationXFraction < 0f)
        assertTrue(start.translationYFraction > 0f)
        assertTrue(start.scale < 1f)

        val mid = searchFaviconLoadReveal(0.5f)
        assertTrue(mid.alpha > 0.5f)
        assertTrue(mid.scale in start.scale..1f)

        val end = searchFaviconLoadReveal(1f)
        assertEquals(1f, end.alpha, 0.0001f)
        assertEquals(0f, end.translationXFraction, 0.0001f)
        assertEquals(0f, end.translationYFraction, 0.0001f)
        assertEquals(1f, end.scale, 0.0001f)

        assertTrue(isAdditiveFaviconUpdate(listOf("pcgamer.com"), listOf("pcgamer.com", "theverge.com")))
        assertFalse(isAdditiveFaviconUpdate(emptyList(), listOf("pcgamer.com")))
        assertFalse(isAdditiveFaviconUpdate(listOf("pcgamer.com"), listOf("anandtech.com")))
    }

    @Test
    fun dynamicIslandPresenceFrame_rampsSmoothlyAndClampsLayoutOnOvershoot() {
        val hidden = dynamicIslandPresenceFrame(0f)
        assertEquals(0f, hidden.alpha, 0.0001f)
        assertEquals(0f, hidden.widthFraction, 0.0001f)
        assertEquals(0f, hidden.heightFraction, 0.0001f)
        assertTrue(hidden.scaleX < 1f)
        assertTrue(hidden.scaleY < 1f)

        val mid = dynamicIslandPresenceFrame(0.5f)
        assertTrue(mid.alpha > 0.7f)
        assertEquals(0.5f, mid.widthFraction, 0.0001f)
        assertTrue(mid.heightFraction > mid.widthFraction)

        val settled = dynamicIslandPresenceFrame(1f)
        assertEquals(1f, settled.alpha, 0.0001f)
        assertEquals(1f, settled.scaleX, 0.0001f)
        assertEquals(1f, settled.scaleY, 0.0001f)
        assertEquals(1f, settled.widthFraction, 0.0001f)
        assertEquals(1f, settled.heightFraction, 0.0001f)

        // Elastic overshoot slightly scales past 1f while layout bounds stay clamped to 1f
        val overshoot = dynamicIslandPresenceFrame(1.04f)
        assertTrue(overshoot.scaleX > 1f)
        assertTrue(overshoot.scaleY > 1f)
        assertEquals(1f, overshoot.widthFraction, 0.0001f)
        assertEquals(1f, overshoot.heightFraction, 0.0001f)
    }

    @Test
    fun dynamicIslandLeadingKey_preservesContinuityAcrossLiveAndCompletedStates() {
        assertEquals("waiting_dots", dynamicIslandLeadingKey(ActivityState.Waiting, showSearchSiteIcons = true))
        assertEquals("none", dynamicIslandLeadingKey(ActivityState.Replying, showSearchSiteIcons = true))

        val liveSearch = ActivityState.ToolUse(toolName = "search_web", displayName = "Searching web")
        val doneSearch = ActivityState.CompletedSingle(
            type = ActivityType.SEARCH,
            searchUrls = listOf("https://pcgamer.com/1"),
        )
        assertEquals(
            dynamicIslandLeadingKey(liveSearch, showSearchSiteIcons = true),
            dynamicIslandLeadingKey(doneSearch, showSearchSiteIcons = true),
        )
        assertEquals(
            dynamicIslandLeadingKey(liveSearch, showSearchSiteIcons = false),
            dynamicIslandLeadingKey(doneSearch, showSearchSiteIcons = false),
        )

        val liveReasoning = ActivityState.Reasoning(title = "Thinking")
        val doneReasoning = ActivityState.CompletedSingle(type = ActivityType.REASONING, durationMs = 2400L)
        assertEquals(
            dynamicIslandLeadingKey(liveReasoning, showSearchSiteIcons = true),
            dynamicIslandLeadingKey(doneReasoning, showSearchSiteIcons = true),
        )

        val liveWorkspace = ActivityState.ToolUse(toolName = "workspace_read_file", displayName = "Reading")
        val doneWorkspace = ActivityState.CompletedSingle(type = ActivityType.WORKSPACE)
        assertEquals(
            dynamicIslandLeadingKey(liveWorkspace, showSearchSiteIcons = true),
            dynamicIslandLeadingKey(doneWorkspace, showSearchSiteIcons = true),
        )
    }

    @Test
    fun pillTransitionDelayMs_debouncesWaitingGapsAndPacesRapidSteps() {
        val searchEmpty = ActivityState.ToolUse(toolName = "search_web", displayName = "Searching web", searchUrls = emptyList())
        val searchWithUrls = searchEmpty.copy(searchUrls = listOf("https://pcgamer.com/1"))
        val reasoning = ActivityState.Reasoning(title = "Thinking")
        val workspace = ActivityState.ToolUse(toolName = "workspace_read_file", displayName = "Reading file")
        val completed = ActivityState.CompletedSingle(type = ActivityType.SEARCH, searchUrls = listOf("https://pcgamer.com/1"))

        // Live URLs arriving on the same search step apply immediately (0ms)
        assertEquals(0L, pillTransitionDelayMs(searchEmpty, searchWithUrls, elapsedSinceLastCommitMs = 10L, showSearchSiteIcons = true))

        // Emerging from Hidden or stepping off initial Waiting applies immediately
        assertEquals(0L, pillTransitionDelayMs(ActivityState.Hidden, ActivityState.Waiting, elapsedSinceLastCommitMs = 0L, showSearchSiteIcons = true))
        assertEquals(0L, pillTransitionDelayMs(ActivityState.Waiting, reasoning, elapsedSinceLastCommitMs = 15L, showSearchSiteIcons = true))

        // Dropping from Reasoning or ToolUse back to Waiting is debounced so brief inter-step pauses never flash dots
        assertEquals(PILL_WAITING_DEBOUNCE_MS, pillTransitionDelayMs(reasoning, ActivityState.Waiting, elapsedSinceLastCommitMs = 1000L, showSearchSiteIcons = true))
        assertEquals(PILL_WAITING_DEBOUNCE_MS, pillTransitionDelayMs(searchWithUrls, ActivityState.Waiting, elapsedSinceLastCommitMs = 1000L, showSearchSiteIcons = true))

        // Ultra-fast step-to-step change enforces remaining minimum dwell; settled step transitions immediately
        assertEquals(PILL_MIN_STEP_DWELL_MS - 60L, pillTransitionDelayMs(reasoning, workspace, elapsedSinceLastCommitMs = 60L, showSearchSiteIcons = true))
        assertEquals(0L, pillTransitionDelayMs(reasoning, workspace, elapsedSinceLastCommitMs = PILL_MIN_STEP_DWELL_MS + 20L, showSearchSiteIcons = true))

        // Terminal completion respects brief grace if brand new, immediate once settled
        assertEquals(PILL_COMPLETION_MIN_DWELL_MS - 40L, pillTransitionDelayMs(searchWithUrls, completed, elapsedSinceLastCommitMs = 40L, showSearchSiteIcons = true))
        assertEquals(0L, pillTransitionDelayMs(searchWithUrls, completed, elapsedSinceLastCommitMs = 200L, showSearchSiteIcons = true))
    }

    @Test
    fun layered3DFaviconRevealAndShrinkTuck_preserveDiagonalWaveAndOvershootClamping() {
        // Every disc (0, 1, 2) emerges along a unified 3D diagonal arc from tucked behind its predecessor,
        // with trailing discs tucked further left so they peel cleanly out from behind their left neighbor.
        val leadStart = searchFaviconLoadReveal(0f, index = 0)
        val trailStart = searchFaviconLoadReveal(0f, index = 1)
        assertEquals(0f, leadStart.alpha, 0.0001f)
        assertEquals(0f, trailStart.alpha, 0.0001f)
        assertTrue(leadStart.translationXFraction < 0f)
        assertTrue(leadStart.translationYFraction > 0f)
        assertTrue(trailStart.translationXFraction < leadStart.translationXFraction)
        assertTrue(trailStart.translationYFraction > 0f)
        assertTrue(trailStart.scale < 1f)

        // Subtle icon spring overshoot slightly pops scale > 1f while keeping alpha strictly clamped at 1f
        for (idx in 0..2) {
            val overshoot = searchFaviconLoadReveal(1.06f, index = idx)
            assertEquals(1f, overshoot.alpha, 0.0001f)
            assertTrue(overshoot.scale > 1f)
            assertTrue(overshoot.scale < 1.05f)
        }

        // Reverse-order shrink tuck: rightmost disc (index 2) tucks leftward behind disc 1 first
        val mid0 = searchFaviconRippleExit(0.20f, index = 0, count = 3, reverseOrder = true)
        val mid1 = searchFaviconRippleExit(0.20f, index = 1, count = 3, reverseOrder = true)
        val mid2 = searchFaviconRippleExit(0.20f, index = 2, count = 3, reverseOrder = true)
        assertTrue(mid2.alpha < mid1.alpha)
        assertTrue(mid1.alpha < mid0.alpha)
        assertTrue(mid2.translationXFraction < mid1.translationXFraction)
        assertTrue(mid2.scale < mid0.scale)

        // All reverse-tucking discs finish cleanly by progress = 0.50f
        for (idx in 0..2) {
            val done = searchFaviconRippleExit(0.50f, index = idx, count = 3, reverseOrder = true)
            assertEquals(0f, done.alpha, 0.0001f)
            assertTrue(done.translationXFraction < -0.3f)
        }

        // Prefix-shrink detection keeps foreground discs anchored when scraping a leading search result
        assertTrue(isPrefixShrinkFaviconUpdate(listOf("a.com", "b.com", "c.com"), listOf("a.com")))
        assertTrue(isPrefixShrinkFaviconUpdate(listOf("a.com", "b.com", "c.com"), listOf("a.com", "b.com")))
        assertFalse(isPrefixShrinkFaviconUpdate(listOf("a.com", "b.com", "c.com"), listOf("b.com")))
        assertFalse(isPrefixShrinkFaviconUpdate(listOf("a.com"), listOf("a.com", "b.com")))
        assertFalse(isPrefixShrinkFaviconUpdate(listOf("a.com", "b.com"), emptyList()))
    }

    @Test
    fun normalizedFaviconHost_rejectsIncompleteAndSingleLabelHosts() {
        assertNull(normalizedFaviconHost("https://the"))
        assertNull(normalizedFaviconHost("https://pcgamer.c"))
        assertNull(normalizedFaviconHost("https://localhost"))
        assertNull(normalizedFaviconHost("https://pcgamer."))
        assertNull(normalizedFaviconHost("https://.pcgamer.com"))
        assertEquals("theverge.com", normalizedFaviconHost("https://www.theverge.com/2026/article"))
    }

    @Test
    fun extractSearchUrlsFromJson_holdsIncompleteStreamingScrapeHostUntilHostEnds() {
        // Unclosed streaming JSON truncated inside hostname -> held back
        val truncatedHost = extractSearchUrlsFromJson(
            toolName = "scrape_web",
            argumentsJson = null,
            resultJson = null,
            argumentsText = """{"url":"https://www.theverge.co""",
        )
        assertTrue(truncatedHost.isEmpty())

        // Complete JSON with incomplete 1-char TLD or single-label host -> rejected
        val partialTld = extractSearchUrlsFromJson(
            toolName = "scrape_web",
            argumentsJson = null,
            resultJson = null,
            argumentsText = """{"url":"https://pcgamer.c"}""",
        )
        assertTrue(partialTld.isEmpty())

        // Complete JSON with closed URL -> accepted cleanly
        val slashAfterHost = extractSearchUrlsFromJson(
            toolName = "scrape_web",
            argumentsJson = null,
            resultJson = null,
            argumentsText = """{"url":"https://www.theverge.com/"}""",
        )
        assertEquals(listOf("https://www.theverge.com/"), slashAfterHost)

        val closedString = extractSearchUrlsFromJson(
            toolName = "scrape_web",
            argumentsJson = null,
            resultJson = null,
            argumentsText = """{"url":"https://www.theverge.com"}""",
        )
        assertEquals(listOf("https://www.theverge.com"), closedString)
    }

    @Test
    fun searchFaviconDiscExit_transitionsContinuouslyInBothStyles() {
        listOf(true, false).forEach { tuckBehind ->
            val atRest = searchFaviconDiscExit(presence = 1f, tuckBehind = tuckBehind)
            assertEquals(1f, atRest.alpha, 0.0001f)
            assertEquals(0f, atRest.translationXFraction, 0.0001f)
            assertEquals(0f, atRest.translationYFraction, 0.0001f)
            assertEquals(1f, atRest.scale, 0.0001f)

            val mid = searchFaviconDiscExit(presence = 0.5f, tuckBehind = tuckBehind)
            assertTrue(mid.alpha in 0.05f..0.95f)
            assertTrue(mid.translationXFraction < 0f)
            assertTrue(mid.scale < 1f)

            val gone = searchFaviconDiscExit(presence = 0f, tuckBehind = tuckBehind)
            assertEquals(0f, gone.alpha, 0.0001f)
            assertTrue(gone.scale < mid.scale)
        }
        val midTuck = searchFaviconDiscExit(presence = 0.5f, tuckBehind = true)
        val midLift = searchFaviconDiscExit(presence = 0.5f, tuckBehind = false)
        assertTrue(midTuck.translationXFraction < midLift.translationXFraction)
    }
}
