package me.rerere.rikkahub.ui.components.chat

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as graphicsLerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as dpLerp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import me.rerere.rikkahub.R
import me.rerere.rikkahub.ui.components.richtext.MarkdownBlock
import me.rerere.rikkahub.ui.components.richtext.updatePreviewAutoFollowPaused
import me.rerere.rikkahub.ui.components.ui.AnimatedSearchFaviconBadge
import me.rerere.rikkahub.ui.components.ui.StackedFavicons
import me.rerere.rikkahub.ui.components.ui.faviconHostSignature
import me.rerere.rikkahub.ui.modifier.fadeEdges
import me.rerere.rikkahub.ui.modifier.shimmer
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy
import me.rerere.rikkahub.ui.theme.AppShapes
import me.rerere.rikkahub.ui.theme.LocalOpticalFrame
import me.rerere.rikkahub.ui.theme.OpticalFrame
sealed interface ActivityState {
    /** Waiting for first token - shows typing dots */
    data object Waiting : ActivityState
    
    /** OCR is preprocessing attachments before generation starts */
    data object Ocr : ActivityState

    /** Model is reasoning/thinking - shows timer */
    data class Reasoning(
        val startTimeMs: Long = System.currentTimeMillis(),
        val title: String? = null,
        val reasoningText: String = ""
    ) : ActivityState

    /** Model is using a tool */
    data class ToolUse(
        val toolName: String,
        val displayName: String,
        val startTimeMs: Long = System.currentTimeMillis(),
        val searchUrls: List<String> = emptyList(),
    ) : ActivityState
    
    /** Local model is being loaded into memory */
    data class LoadingModel(
        val modelName: String? = null
    ) : ActivityState
    
    /** Model is generating text reply */
    data object Replying : ActivityState
    
    /** No activities happened - hide the pill */
    data object Hidden : ActivityState
    
    /** Single activity completed - show expanded pill */
    data class CompletedSingle(
        val type: ActivityType,
        val durationMs: Long? = null,
        val toolName: String? = null,
        val displayName: String? = null,
        val count: Int = 1,  // Number of times this activity occurred
        val searchUrls: List<String> = emptyList(),
    ) : ActivityState
    
    /** Multiple activities completed - show compact pills */
    data class CompletedMultiple(
        val reasoningDurationMs: Long? = null,
        val activityTypes: List<ActivityType> = emptyList(),
        val searchUrls: List<String> = emptyList(),
    ) : ActivityState
}

/**
 * Represents a single activity that happened during the turn.
 */
data class ActivityItem(
    val type: ActivityType,
    val durationMs: Long? = null,  // For reasoning
    val count: Int = 1,            // How many times this happened
    val displayName: String? = null, // For tools
    val searchUrls: List<String> = emptyList(),
)

enum class ActivityType {
    REASONING,
    OCR,
    SEARCH,
    MEMORY_RECALL,
    PYTHON,
    WORKSPACE,
    SKILL,
    MCP,
    LOADING_MODEL,
    TOOL_OTHER
}

private fun ActivityType.toTestTag(): String = when (this) {
    ActivityType.REASONING -> "activity_pill_reasoning"
    ActivityType.OCR -> "activity_pill_ocr"
    ActivityType.SEARCH -> "activity_pill_search"
    ActivityType.MEMORY_RECALL -> "activity_pill_memory_recall"
    ActivityType.PYTHON -> "activity_pill_python"
    ActivityType.WORKSPACE -> "activity_pill_workspace"
    ActivityType.SKILL -> "activity_pill_skill"
    ActivityType.MCP -> "activity_pill_mcp"
    ActivityType.LOADING_MODEL -> "activity_pill_loading_model"
    ActivityType.TOOL_OTHER -> "activity_pill_tool_other"
}

/**
 * Get the icon for an activity type.
 */
private fun ActivityType.getIcon(): ImageVector = when (this) {
    ActivityType.REASONING -> Icons.Rounded.Lightbulb
    ActivityType.OCR -> Icons.Rounded.Image
    ActivityType.SEARCH -> Icons.Rounded.Public
    ActivityType.MEMORY_RECALL -> Icons.Rounded.Memory
    ActivityType.PYTHON -> Icons.Rounded.Terminal
    ActivityType.WORKSPACE -> Icons.Rounded.Computer
    ActivityType.SKILL -> Icons.Rounded.Category
    ActivityType.MCP -> Icons.Rounded.Memory
    ActivityType.LOADING_MODEL -> Icons.Rounded.Memory
    ActivityType.TOOL_OTHER -> Icons.Rounded.Build
}

/**
 * Get display text for an activity type (for expanded single pill).
 */
private fun ActivityType.getDisplayText(): String = when (this) {
    ActivityType.REASONING -> "Reasoned"
    ActivityType.OCR -> "OCR"
    ActivityType.SEARCH -> "Searched"
    ActivityType.MEMORY_RECALL -> "Recalled"
    ActivityType.PYTHON -> "Ran Python"
    ActivityType.WORKSPACE -> "Used workspace"
    ActivityType.SKILL -> "Skills"
    ActivityType.MCP -> "MCP"
    ActivityType.LOADING_MODEL -> "Loaded model"
    ActivityType.TOOL_OTHER -> "Used tools"
}

/**
 * Categorize a tool name into activity type.
 */
internal fun categorizeToolName(toolName: String): ActivityType = when (toolName) {
    "search_web", "scrape_web" -> ActivityType.SEARCH
    "search_memory" -> ActivityType.MEMORY_RECALL
    "eval_python", "pip_install", "write_sandbox_file", 
    "read_sandbox_file", "list_sandbox_files", "delete_sandbox_file" -> ActivityType.PYTHON
    "workspace_read_file", "workspace_write_file", "workspace_edit_file", "workspace_shell", "workspace_view_image" -> ActivityType.WORKSPACE
    "manage_skills" -> ActivityType.SKILL
    else -> if (toolName.startsWith("mcp_")) ActivityType.MCP else ActivityType.TOOL_OTHER
}

private val pythonToolNames = setOf(
    "eval_python",
    "pip_install",
    "write_sandbox_file",
    "read_sandbox_file",
    "list_sandbox_files",
    "delete_sandbox_file"
)

private val workspaceToolNames = setOf(
    "workspace_read_file",
    "workspace_write_file",
    "workspace_edit_file",
    "workspace_shell",
    "workspace_view_image",
)

internal fun resolveActivityToolName(toolName: String, arguments: String): String {
    val normalized = toolName.trim()
    if (normalized in pythonToolNames || normalized in workspaceToolNames) {
        return normalized
    }
    if (normalized.length >= 10 && workspaceToolNames.any { it.startsWith(normalized) }) {
        return workspaceToolNames.first { it.startsWith(normalized) }
    }
    if (normalized.length >= 3 && pythonToolNames.any { it.startsWith(normalized) }) {
        return "eval_python"
    }
    if (normalized.isBlank() && arguments.looksLikePythonToolArguments()) {
        return "eval_python"
    }
    return normalized
}

private fun String.looksLikePythonToolArguments(): Boolean {
    if (isBlank()) return false
    return contains("\"code\"") ||
        contains("'code'") ||
        contains("\\\"code\\\"")
}


/**
 * Build activity items from a CompletedMultiple state.
 */
fun buildActivityItemsFromMultiple(state: ActivityState.CompletedMultiple): List<ActivityItem> {
    val items = mutableListOf<ActivityItem>()
    
    // Add reasoning if present
    if (state.reasoningDurationMs != null) {
        items.add(ActivityItem(
            type = ActivityType.REASONING,
            durationMs = state.reasoningDurationMs
        ))
    }
    
    if (state.activityTypes.isNotEmpty()) {
        state.activityTypes.distinct().forEach { type ->
            items.add(
                ActivityItem(
                    type = type,
                    searchUrls = if (type == ActivityType.SEARCH) state.searchUrls else emptyList(),
                )
            )
        }
    }
    
    return items
}

// Compact pills stay optically round capsules (36dp tall -> exact 18dp semicircle endcaps).
// The tuck matches the bubble joint.
internal val PILL_HEIGHT = 36.dp
internal val PILL_CAPSULE_RADIUS = PILL_HEIGHT / 2
private val LARGE_RADIUS = PILL_CAPSULE_RADIUS
private val SMALL_RADIUS = AppShapes.MessageBubbleJoint
// Compact row padding. Text trailing edge keeps 14dp breathing room; leading icons and
// circular website favicons sit concentrically inside the 18dp capsule endcap so visible
// padding matches on top, bottom, and start (and end for icon-only pills).
internal val ACTIVITY_HEADER_HORIZONTAL = 14.dp
internal val PILL_ICON_SIZE = 18.dp
internal val PILL_ICON_INSET = (PILL_HEIGHT - PILL_ICON_SIZE) / 2
internal val PILL_FAVICON_RING_WIDTH = 2.dp
internal val PILL_FAVICON_VISIBLE_INSET = 8.dp
internal val PILL_FAVICON_VISIBLE_SIZE = PILL_HEIGHT - PILL_FAVICON_VISIBLE_INSET * 2
internal val PILL_FAVICON_OUTER_SIZE = PILL_FAVICON_VISIBLE_SIZE + PILL_FAVICON_RING_WIDTH * 2
internal val PILL_FAVICON_OVERLAP = 8.dp
internal val PILL_FAVICON_OUTER_INSET = (PILL_HEIGHT - PILL_FAVICON_OUTER_SIZE) / 2
private val HEADER_CONTENT_GAP = 8.dp
internal val PILL_FAVICON_CONTENT_GAP = (HEADER_CONTENT_GAP - PILL_FAVICON_RING_WIDTH).coerceAtLeast(4.dp)

internal fun usesSearchFaviconPillSlot(
    state: ActivityState,
    showSearchSiteIcons: Boolean,
): Boolean {
    if (!showSearchSiteIcons) return false
    return when (state) {
        is ActivityState.ToolUse -> categorizeToolName(state.toolName) == ActivityType.SEARCH
        is ActivityState.CompletedSingle -> state.type == ActivityType.SEARCH && state.searchUrls.isNotEmpty()
        else -> false
    }
}

internal fun compactPillContentPadding(
    state: ActivityState,
    showSearchSiteIcons: Boolean,
): PaddingValues {
    return when {
        usesSearchFaviconPillSlot(state, showSearchSiteIcons) -> PaddingValues(
            start = PILL_FAVICON_OUTER_INSET,
            end = ACTIVITY_HEADER_HORIZONTAL,
        )
        state is ActivityState.Waiting || state is ActivityState.Replying -> PaddingValues(
            horizontal = ACTIVITY_HEADER_HORIZONTAL,
        )
        else -> PaddingValues(
            start = PILL_ICON_INSET,
            end = ACTIVITY_HEADER_HORIZONTAL,
        )
    }
}

internal fun compactPillContentSpacing(
    state: ActivityState,
    showSearchSiteIcons: Boolean,
): Dp {
    return if (usesSearchFaviconPillSlot(state, showSearchSiteIcons)) {
        PILL_FAVICON_CONTENT_GAP
    } else {
        HEADER_CONTENT_GAP
    }
}

// Pill container & layout springs: critically damped (zero bounce) so resizing is liquid-smooth.
private val DYNAMIC_ISLAND_ENTER_SPEC = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 340f,
)
private val DYNAMIC_ISLAND_EXIT_SPEC = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 400f,
)
private val DYNAMIC_ISLAND_SIZE_SPEC = spring<IntSize>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 320f,
)
private val DYNAMIC_ISLAND_DP_SPEC = spring<Dp>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 320f,
)
// Subtle tactile bounce strictly for the small leading icons inside the pill.
private val PILL_ICON_BOUNCE_SPEC = spring<Float>(
    dampingRatio = 0.68f,
    stiffness = 420f,
)
private val PILL_ICON_SLIDE_SPEC = spring<IntOffset>(
    dampingRatio = 0.72f,
    stiffness = 400f,
)
private val DYNAMIC_ISLAND_PRESS_SPEC = spring<Float>(
    dampingRatio = 0.60f,
    stiffness = 460f,
)

internal data class DynamicIslandPresenceFrame(
    val alpha: Float,
    val scaleX: Float,
    val scaleY: Float,
    val widthFraction: Float,
    val heightFraction: Float,
)

/**
 * Presence transform for the activity pill emerging from / tucking back into its left origin.
 * Allows a soft spring overshoot on scale while keeping layout bounds clamped in 0..1.
 */
internal fun dynamicIslandPresenceFrame(progress: Float): DynamicIslandPresenceFrame {
    val clamped = progress.coerceIn(0f, 1.08f)
    val layoutProgress = clamped.coerceIn(0f, 1f)
    return DynamicIslandPresenceFrame(
        alpha = activitySmoothstep(0f, 0.55f, layoutProgress),
        scaleX = 0.76f + 0.24f * clamped,
        scaleY = 0.82f + 0.18f * clamped,
        widthFraction = layoutProgress,
        heightFraction = activitySmoothstep(0f, 0.65f, layoutProgress),
    )
}

/**
 * Semantic key for the leading visual slot in the single-pill capsule.
 * Matching live and completed states (e.g. ToolUse(search) -> CompletedSingle(SEARCH),
 * Reasoning -> CompletedSingle(REASONING)) share the same key so icons/favicons stay
 * rock-solid in place while only the label and pill width glide smoothly.
 */
internal fun dynamicIslandLeadingKey(
    state: ActivityState,
    showSearchSiteIcons: Boolean,
): String = when (state) {
    is ActivityState.Waiting -> "waiting_dots"
    is ActivityState.Ocr -> "icon_${ActivityType.OCR}"
    is ActivityState.Reasoning -> "icon_${ActivityType.REASONING}"
    is ActivityState.LoadingModel -> "icon_${ActivityType.LOADING_MODEL}"
    is ActivityState.ToolUse -> {
        val type = categorizeToolName(state.toolName)
        if (showSearchSiteIcons && type == ActivityType.SEARCH) {
            "search_favicons"
        } else {
            "icon_$type"
        }
    }
    is ActivityState.CompletedSingle -> {
        if (showSearchSiteIcons && state.type == ActivityType.SEARCH && state.searchUrls.isNotEmpty()) {
            "search_favicons"
        } else {
            "icon_${state.type}"
        }
    }
    is ActivityState.Replying,
    is ActivityState.Hidden,
    is ActivityState.CompletedMultiple -> "none"
}

internal const val PILL_MIN_STEP_DWELL_MS = 340L
internal const val PILL_WAITING_DEBOUNCE_MS = 380L
internal const val PILL_COMPLETION_MIN_DWELL_MS = 160L

/**
 * Identifies the visual phase of an [ActivityState] for transition pacing.
 * Streaming payload updates within the same phase (e.g. reasoningText tokens or searchUrls
 * arriving on the active search step) produce the same key so they apply immediately.
 */
internal fun activityStateTransitionKey(
    state: ActivityState,
    showSearchSiteIcons: Boolean,
): String = when (state) {
    is ActivityState.Hidden -> "hidden"
    is ActivityState.Waiting -> "waiting"
    is ActivityState.Ocr -> "ocr"
    is ActivityState.LoadingModel -> "loading_model:${state.modelName.orEmpty()}"
    is ActivityState.Reasoning -> "reasoning:${state.title?.trim().orEmpty()}"
    is ActivityState.ToolUse -> {
        val type = categorizeToolName(state.toolName)
        "tool:$type:${state.displayName.trim()}:$showSearchSiteIcons"
    }
    is ActivityState.Replying -> "replying"
    is ActivityState.CompletedSingle -> "completed_single:${state.type}:${state.count}:$showSearchSiteIcons"
    is ActivityState.CompletedMultiple -> {
        "completed_multi:${state.reasoningDurationMs != null}:${state.activityTypes}:$showSearchSiteIcons"
    }
}

/**
 * Pure pacing decision for transitioning the activity pill from [displayed] to [incoming].
 * - Same phase updates apply immediately (0ms).
 * - Emerging from Hidden or stepping off initial Waiting dots applies immediately (0ms).
 * - Dropping from a substantive live step back to Waiting dots is debounced so brief pauses
 *   right after Reasoning or between consecutive tool calls never flash dots or cut transitions.
 * - Ultra-fast live steps enforce a minimum dwell (coalescing intermediate flickers).
 */
internal fun pillTransitionDelayMs(
    displayed: ActivityState,
    incoming: ActivityState,
    elapsedSinceLastCommitMs: Long,
    showSearchSiteIcons: Boolean,
): Long {
    if (activityStateTransitionKey(displayed, showSearchSiteIcons) ==
        activityStateTransitionKey(incoming, showSearchSiteIcons)
    ) {
        return 0L
    }
    if (displayed is ActivityState.Hidden) {
        return 0L
    }
    if (displayed is ActivityState.Waiting && incoming !is ActivityState.Hidden) {
        return 0L
    }
    if (incoming is ActivityState.Waiting) {
        return PILL_WAITING_DEBOUNCE_MS
    }
    if (incoming is ActivityState.CompletedSingle ||
        incoming is ActivityState.CompletedMultiple ||
        incoming is ActivityState.Hidden
    ) {
        return (PILL_COMPLETION_MIN_DWELL_MS - elapsedSinceLastCommitMs).coerceAtLeast(0L)
    }
    return (PILL_MIN_STEP_DWELL_MS - elapsedSinceLastCommitMs).coerceAtLeast(0L)
}

@Composable
private fun rememberStabilizedActivityState(
    targetState: ActivityState,
    showSearchSiteIcons: Boolean,
    bypass: Boolean,
): ActivityState {
    if (bypass) return targetState

    var displayedState by remember { mutableStateOf(targetState) }
    var lastCommitFrameMs by remember { mutableLongStateOf(-1L) }
    val latestTargetState by rememberUpdatedState(targetState)

    val targetPhaseKey = activityStateTransitionKey(targetState, showSearchSiteIcons)

    LaunchedEffect(targetState, showSearchSiteIcons) {
        val current = displayedState
        if (activityStateTransitionKey(current, showSearchSiteIcons) ==
            activityStateTransitionKey(targetState, showSearchSiteIcons) &&
            current != targetState
        ) {
            displayedState = targetState
        }
    }

    LaunchedEffect(targetPhaseKey, showSearchSiteIcons) {
        val nowMs = withFrameNanos { it / 1_000_000L }
        if (lastCommitFrameMs < 0L) {
            lastCommitFrameMs = nowMs
        }
        val current = displayedState
        val target = latestTargetState
        val currentKey = activityStateTransitionKey(current, showSearchSiteIcons)
        val nextKey = activityStateTransitionKey(target, showSearchSiteIcons)
        if (currentKey == nextKey) {
            if (current != target) {
                displayedState = target
            }
            return@LaunchedEffect
        }
        val waitMs = pillTransitionDelayMs(
            displayed = current,
            incoming = target,
            elapsedSinceLastCommitMs = (nowMs - lastCommitFrameMs).coerceAtLeast(0L),
            showSearchSiteIcons = showSearchSiteIcons,
        )
        if (waitMs > 0L) {
            delay(waitMs)
        }
        val committedTarget = latestTargetState
        val committedKey = activityStateTransitionKey(committedTarget, showSearchSiteIcons)
        displayedState = committedTarget
        if (committedKey != currentKey) {
            lastCommitFrameMs = withFrameNanos { it / 1_000_000L }
        }
    }

    return displayedState
}

// One critically damped clock. Size, corners, color, and the crossfade all read it,
// so a tap mid-flight reverses from the live value instead of restarting a second spring.
// 320 is a small step up from 240: still no bounce, just a little quicker.
private const val PILL_MORPH_STIFFNESS = 320f
private val PILL_MORPH_SPEC = spring<IntSize>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = PILL_MORPH_STIFFNESS,
)
private val PILL_PROGRESS_SPEC = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = PILL_MORPH_STIFFNESS,
)
// Single-step close only. The spring never quite reaches rest, then the last
// sliver — the gap under the open header — hard-cuts when the visibility
// threshold fires. A tween lands on fully minimized. Multi-step keeps the spring.
private val SINGLE_STEP_CLOSE_SPEC = tween<Float>(
    durationMillis = 280,
    easing = FastOutSlowInEasing,
)
// Sibling fly-out only. Low stiffness so it feels heavy, damping under 1 so it
// eases past the rest pose by a few percent and comes back slowly. Not a snap.
private val PILL_SIBLING_SPEC = spring<Float>(
    dampingRatio = 0.73f,
    stiffness = 170f,
)
/** Start the fly-out once the card is the leftmost pill, while the shrink spring is still finishing. */
internal const val MULTI_STEP_FLY_HANDOFF = 0.12f
/** How far a later sibling trails the one beside the anchor. Collapses at rest. */
internal const val MULTI_STEP_SIBLING_TRAIL = 0.18f

/** Multi-step only: compact icon/label fade out over the early spring range. */
internal const val MULTI_STEP_COMPACT_FADE_END = 0.35f
/** Fraction of each entry window that overlaps the next (ripple, no gap). */
internal const val MULTI_STEP_ENTRY_OVERLAP = 0.45f
/** Soft settle while an entry fades in; reverses with the same progress. */
internal val MULTI_STEP_ENTRY_SETTLE = 6.dp

/** Hermite smoothstep with zero slope at both ends. */
internal fun activitySmoothstep(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 == edge0) return if (x >= edge1) 1f else 0f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** Compact icon/label alpha for multi-step open/close. 1 at rest, 0 by fade-end. */
internal fun multiStepCompactAlpha(progress: Float): Float =
    1f - activitySmoothstep(0f, MULTI_STEP_COMPACT_FADE_END, progress.coerceIn(0f, 1f))

/**
 * Per-entry (or footer) reveal alpha for multi-step timelines.
 * Driven only by [progress] so a mid-flight reverse walks the same curve backward.
 * Entries use the range after [MULTI_STEP_COMPACT_FADE_END], staggered top→bottom with overlap.
 */
internal fun multiStepEntryAlpha(progress: Float, index: Int, count: Int): Float {
    if (count <= 0 || index < 0 || index >= count) return 0f
    val t = ((progress.coerceIn(0f, 1f) - MULTI_STEP_COMPACT_FADE_END) /
        (1f - MULTI_STEP_COMPACT_FADE_END)).coerceIn(0f, 1f)
    if (count == 1) return activitySmoothstep(0f, 1f, t)
    val window = 1f / (1f + (count - 1) * (1f - MULTI_STEP_ENTRY_OVERLAP))
    val step = window * (1f - MULTI_STEP_ENTRY_OVERLAP)
    val start = index * step
    val end = (start + window).coerceAtMost(1f)
    return activitySmoothstep(start, end, t)
}

/**
 * How far sibling [index] (0 = the pill immediately right of the anchor) has flown
 * out from behind the leftmost pill. 0 is tucked behind the anchor, 1 is settled.
 * Above 1 is the soft spring past rest; the same curve runs backward on a reverse.
 * Later siblings trail, but every one moves on the first frame. There is no dead start.
 */
internal fun multiStepSiblingFly(reveal: Float, index: Int, siblingCount: Int): Float {
    if (siblingCount <= 0 || index < 0) return 1f
    if (index >= siblingCount) return 0f
    if (index == 0 || siblingCount == 1) return reveal
    val lag = MULTI_STEP_SIBLING_TRAIL * index / (siblingCount - 1)
    // f(0) = 0, f(1) = 1, and f'(0) = 1 - lag > 0.
    return reveal * (1f - lag * (1f - reveal))
}

/**
 * Shadow while a sibling is still under the leftmost pill. 1 tucked, 0 once it has cleared.
 * It lifts across the first half of the flight, not across the whole bounce.
 */
internal fun multiStepSiblingShade(fly: Float): Float =
    1f - activitySmoothstep(0.04f, 0.48f, fly.coerceIn(0f, 1f))

/**
 * Compact-pill alpha while a multi-step panel is opening or reversing without the one-card tuck.
 * Pills stay readable for as long as they are still out, then yield to the open panel.
 */
internal fun multiStepExpandCompactAlpha(progress: Float, siblingReveal: Float): Float {
    val faded = multiStepCompactAlpha(progress)
    val stillOut = siblingReveal.coerceIn(0f, 1f)
    val hold = stillOut * (1f - activitySmoothstep(0.55f, 1f, progress.coerceIn(0f, 1f)))
    return maxOf(faded, hold)
}

/**
 * Position of a pill in a row of pills.
 */
enum class PillPosition {
    SINGLE,     // Only one pill - fully rounded
    FIRST,      // First in row - rounded left, flat right
    MIDDLE,     // Middle pills - flat both sides
    LAST        // Last in row - flat left, rounded right
}

private sealed interface SinglePillContentState {
    class Compact(val state: ActivityState) : SinglePillContentState {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Compact) return false
            val s1 = this.state
            val s2 = other.state
            if (s1 === s2) return true
            if (s1 is ActivityState.Reasoning && s2 is ActivityState.Reasoning) {
                return s1.startTimeMs == s2.startTimeMs && s1.title == s2.title
            }
            return s1 == s2
        }

        override fun hashCode(): Int {
            return if (state is ActivityState.Reasoning) {
                31 * state.startTimeMs.hashCode() + (state.title?.hashCode() ?: 0)
            } else {
                state.hashCode()
            }
        }
    }
    data class ExpandedReasoning(
        val state: ActivityState.Reasoning,
        val durationMs: Long? = null,
        val isLive: Boolean = true
    ) : SinglePillContentState
    data class ExpandedTimeline(
        val entries: List<TimelineEntry>,
        val initialRequest: TimelineOpenRequest?,
        val assistantId: String?,
        val scrollHandoffMode: TimelineScrollHandoffMode,
        val isLive: Boolean,
    ) : SinglePillContentState
}

/**
 * A row of activity pills with Apple-like smooth animations.
 * 
 * During loading: Shows a single morphing pill (Waiting → Reasoning → Tool → etc.)
 * After completion: If multiple activities, reveals them with staggered fly-out animation
 */
@Composable
internal fun ActivityPillRow(
    state: ActivityState,
    onClick: (ActivityType?) -> Unit,
    modifier: Modifier = Modifier,
    connectsToBubbleBelow: Boolean = true,
    reasoningPreviewEnabled: Boolean = false,
    showSearchSiteIcons: Boolean = true,
    maxBubbleWidth: Dp = Dp.Infinity,
    timelineOpen: Boolean = false,
    timelineEntries: List<TimelineEntry> = emptyList(),
    initialTimelineOpenRequest: TimelineOpenRequest? = null,
    assistantId: String? = null,
    timelineScrollHandoffMode: TimelineScrollHandoffMode = TimelineScrollHandoffMode.EdgeGatedToParent,
    timelineLive: Boolean = false,
    onTimelineDismiss: () -> Unit = { onClick(null) },
    key: Any? = null,
) {
    val chatAnimationsEnabled = me.rerere.rikkahub.ui.context.LocalChatAnimationsEnabled.current
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val allowMotion = chatAnimationsEnabled && !reduceMotion

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && allowMotion) 0.955f else 1f,
        animationSpec = if (allowMotion) DYNAMIC_ISLAND_PRESS_SPEC else snap(),
        label = "pill_scale",
    )

    val wasCompletedInitially = remember {
        state is ActivityState.CompletedMultiple || state is ActivityState.CompletedSingle
    }
    val stabilizedState = rememberStabilizedActivityState(
        targetState = state,
        showSearchSiteIcons = showSearchSiteIcons,
        bypass = wasCompletedInitially || !allowMotion,
    )
    val visible = stabilizedState !is ActivityState.Hidden
    var lastVisibleState by remember {
        mutableStateOf(stabilizedState.takeUnless { it is ActivityState.Hidden })
    }
    if (stabilizedState !is ActivityState.Hidden) {
        lastVisibleState = stabilizedState
    }

    // Only animate emergence from 0f on initial mount when starting Hidden or initial Waiting.
    // Mounting mid-turn already in Reasoning/ToolUse/Replying/Completed starts at 1f so the
    // pill can never blink or vanish mid-turn even if the parent list slot recomposes.
    val presence = remember {
        val initial = when {
            !visible -> 0f
            !allowMotion || wasCompletedInitially -> 1f
            stabilizedState is ActivityState.Waiting -> 0f
            else -> 1f
        }
        Animatable(initial)
    }

    LaunchedEffect(presence, visible, allowMotion) {
        if (!allowMotion) {
            presence.snapTo(if (visible) 1f else 0f)
        } else if (visible) {
            if (presence.value < 1f) {
                presence.animateTo(1f, DYNAMIC_ISLAND_ENTER_SPEC)
            }
        } else {
            presence.animateTo(0f, DYNAMIC_ISLAND_EXIT_SPEC)
        }
    }

    val renderState = if (visible) stabilizedState else lastVisibleState
    if (renderState == null || (!visible && presence.value <= 0.001f)) {
        return
    }

    val presenceFrame = dynamicIslandPresenceFrame(presence.value)

    // Material's 48dp tap target was centering the 36dp pill under the avatar.
    // The drawn pill is already 36dp, same as the avatar, so don't add that inset.
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        Box(
            modifier = modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val w = (placeable.width * presenceFrame.widthFraction)
                    .roundToInt()
                    .coerceIn(0, placeable.width)
                val h = (placeable.height * presenceFrame.heightFraction)
                    .roundToInt()
                    .coerceIn(0, placeable.height)
                layout(w, h) {
                    placeable.placeWithLayer(0, (h - placeable.height) / 2) {
                        alpha = presenceFrame.alpha
                        scaleX = presenceFrame.scaleX * scale
                        scaleY = presenceFrame.scaleY * scale
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                }
            },
        ) {
            AnimatedSinglePill(
                state = renderState,
                onClick = onClick,
                connectsToBubbleBelow = connectsToBubbleBelow,
                reasoningPreviewEnabled = reasoningPreviewEnabled,
                showSearchSiteIcons = showSearchSiteIcons,
                maxBubbleWidth = maxBubbleWidth,
                timelineOpen = timelineOpen,
                timelineEntries = timelineEntries,
                initialTimelineOpenRequest = initialTimelineOpenRequest,
                assistantId = assistantId,
                timelineScrollHandoffMode = timelineScrollHandoffMode,
                timelineLive = timelineLive,
                onTimelineDismiss = onTimelineDismiss,
                wasCompletedInitially = wasCompletedInitially,
                interactionSource = interactionSource,
                key = key,
            )
        }
    }
}

/**
 * Animated single pill that smoothly morphs between states like iOS Dynamic Island:
 * elastic slot-based width/icon/label transitions when compact, smooth split into
 * sibling capsules on multi-step completion, and continuous surface morph on expand.
 */
@Composable
private fun AnimatedSinglePill(
    state: ActivityState,
    onClick: (ActivityType?) -> Unit,
    connectsToBubbleBelow: Boolean,
    reasoningPreviewEnabled: Boolean,
    showSearchSiteIcons: Boolean,
    maxBubbleWidth: Dp,
    timelineOpen: Boolean,
    timelineEntries: List<TimelineEntry>,
    initialTimelineOpenRequest: TimelineOpenRequest?,
    assistantId: String?,
    timelineScrollHandoffMode: TimelineScrollHandoffMode,
    timelineLive: Boolean,
    onTimelineDismiss: () -> Unit,
    wasCompletedInitially: Boolean,
    interactionSource: MutableInteractionSource,
    key: Any? = null,
) {
    val isExpandedReasoning = reasoningPreviewEnabled && state is ActivityState.Reasoning && !timelineOpen
    val requestedContentState = if (timelineOpen && timelineEntries.isNotEmpty()) {
        if (timelineEntries.size == 1 && timelineEntries.first() is TimelineEntry.Reasoning) {
            val reasoningEntry = timelineEntries.first() as TimelineEntry.Reasoning
            val isLive = timelineLive && reasoningEntry.isInProgress
            SinglePillContentState.ExpandedReasoning(
                state = ActivityState.Reasoning(
                    startTimeMs = (state as? ActivityState.Reasoning)?.startTimeMs
                        ?: (System.currentTimeMillis() - reasoningEntry.durationMs),
                    title = reasoningEntry.title,
                    reasoningText = reasoningEntry.content
                ),
                durationMs = reasoningEntry.durationMs,
                isLive = isLive
            )
        } else {
            SinglePillContentState.ExpandedTimeline(
                entries = timelineEntries,
                initialRequest = initialTimelineOpenRequest,
                assistantId = assistantId,
                scrollHandoffMode = timelineScrollHandoffMode,
                isLive = timelineLive,
            )
        }
    } else if (isExpandedReasoning && state is ActivityState.Reasoning) {
        SinglePillContentState.ExpandedReasoning(
            state = state,
            durationMs = null,
            isLive = timelineLive
        )
    } else {
        SinglePillContentState.Compact(state)
    }
    val surfaceExpanded = requestedContentState !is SinglePillContentState.Compact
    // Keep the open panel composed through a collapse so the spring can measure it
    // on the way back. Drop it only after progress has settled on compact.
    var retainedExpanded by remember { mutableStateOf<SinglePillContentState?>(null) }
    SideEffect {
        if (requestedContentState !is SinglePillContentState.Compact &&
            retainedExpanded != requestedContentState
        ) {
            retainedExpanded = requestedContentState
        }
    }
    val visibleExpanded = if (requestedContentState !is SinglePillContentState.Compact) {
        requestedContentState
    } else {
        retainedExpanded
    }

    val chatAnimationsEnabled = me.rerere.rikkahub.ui.context.LocalChatAnimationsEnabled.current
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val allowMotion = chatAnimationsEnabled && !reduceMotion

    val progress = remember { Animatable(if (surfaceExpanded) 1f else 0f) }
    val multiPillCount = if (state is ActivityState.CompletedMultiple) {
        buildActivityItemsFromMultiple(state).size
    } else {
        0
    }
    val isMultiPill = multiPillCount > 1
    // History opens already settled. A live turn starts tucked so the siblings can
    // fly out once, the same way a minimize ends.
    val siblingReveal = remember { Animatable(if (wasCompletedInitially || !allowMotion) 1f else 0f) }
    // Minimize of a multi-step card keeps the timeline in one piece while it shrinks
    // to the leftmost pill. Expand from rest leaves this false so the ripple stays.
    var tuckMinimize by remember { mutableStateOf(false) }
    LaunchedEffect(surfaceExpanded, allowMotion, isMultiPill, wasCompletedInitially) {
        val open = surfaceExpanded
        if (!allowMotion) {
            progress.snapTo(if (open) 1f else 0f)
            if (isMultiPill) siblingReveal.snapTo(1f)
            tuckMinimize = false
            if (!open && progress.value == 0f) retainedExpanded = null
            return@LaunchedEffect
        }
        if (!isMultiPill) {
            // Always retarget. A cancelled flight leaves targetValue stale, and skipping
            // animateTo there would freeze the pill between sizes.
            progress.animateTo(if (open) 1f else 0f, if (open) PILL_PROGRESS_SPEC else SINGLE_STEP_CLOSE_SPEC)
            if (!open && progress.value == 0f) retainedExpanded = null
            return@LaunchedEffect
        }
        if (open) {
            // Reverse of the fly-out, in place: siblings go back behind the leftmost
            // pill while the panel grows. No tuck-then-wait.
            tuckMinimize = false
            coroutineScope {
                launch {
                    if (siblingReveal.value > 0.001f) {
                        siblingReveal.animateTo(0f, PILL_SIBLING_SPEC)
                    }
                }
                launch { progress.animateTo(1f, PILL_PROGRESS_SPEC) }
            }
            return@LaunchedEffect
        }
        if (!wasCompletedInitially && progress.value <= 0.02f && siblingReveal.value < 0.999f) {
            tuckMinimize = false
            // Brief handoff so the anchor pill settles cleanly before siblings split out.
            delay(45)
            siblingReveal.animateTo(1f, PILL_SIBLING_SPEC)
            return@LaunchedEffect
        }
        // Shrink the open card onto the leftmost pill, and start the other segments
        // as soon as that pill is the anchor — overlapping the tail, not after a rest.
        // A tap mid-flight retargets both clocks from their live values.
        val shrinkAsOneCard = progress.value > MULTI_STEP_FLY_HANDOFF && siblingReveal.value <= 0.05f
        tuckMinimize = shrinkAsOneCard
        if (shrinkAsOneCard) siblingReveal.snapTo(0f)
        coroutineScope {
            val shrink = launch { progress.animateTo(0f, PILL_PROGRESS_SPEC) }
            launch {
                if (shrinkAsOneCard) {
                    snapshotFlow { progress.value }.first { it <= MULTI_STEP_FLY_HANDOFF }
                }
                siblingReveal.animateTo(1f, PILL_SIBLING_SPEC)
            }
            shrink.join()
        }
        if (progress.value <= 0.02f) {
            progress.snapTo(0f)
            tuckMinimize = false
            retainedExpanded = null
        }
    }
    val morph = progress.value.coerceIn(0f, 1f)
    val morphRunning = progress.isRunning
    val fullyCollapsed = !surfaceExpanded && !morphRunning && morph == 0f

    val multiStepReveal =
        (visibleExpanded as? SinglePillContentState.ExpandedTimeline)?.entries?.size?.let { it > 1 } == true

    // Every expanded activity surface matches the multi-step ActivityTimelinePanel:
    // InputField (24dp). Compact pills use exact 18dp capsule radius.
    val expandedRadius = AppShapes.MessageBubbleRadius
    val collapsedBottom = if (connectsToBubbleBelow) SMALL_RADIUS else LARGE_RADIUS
    val topStartRadius = dpLerp(LARGE_RADIUS, expandedRadius, morph)
    val topEndRadius = topStartRadius
    val bottomStartRadius = dpLerp(collapsedBottom, expandedRadius, morph)
    val bottomEndRadius = bottomStartRadius

    val surfaceContainerHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val surfaceContainerLow = MaterialTheme.colorScheme.surfaceContainerLow
    val collapsedColor = if (state is ActivityState.CompletedMultiple) {
        Color.Transparent
    } else {
        surfaceContainerHigh
    }
    // Multi-step timeline paints its own opaque surfaceContainerLow from frame 1 while
    // collapsed pills are transparent; single-entry panels fade in over this Surface, so
    // keeping surfaceContainerLow here avoids a mid-morph translucency dip.
    val expandedColor = if (multiStepReveal) {
        Color.Transparent
    } else {
        surfaceContainerLow
    }
    val pillColor = graphicsLerp(collapsedColor, expandedColor, morph)
    val collapsedPillShape = RoundedCornerShape(
        topStart = LARGE_RADIUS,
        topEnd = LARGE_RADIUS,
        bottomStart = collapsedBottom,
        bottomEnd = collapsedBottom,
    )
    val pillShape = RoundedCornerShape(
        topStart = topStartRadius,
        topEnd = topEndRadius,
        bottomStart = bottomStartRadius,
        bottomEnd = bottomEndRadius
    )
    val testTag = when (state) {
        is ActivityState.Ocr -> ActivityType.OCR
        is ActivityState.Reasoning -> ActivityType.REASONING
        is ActivityState.ToolUse -> categorizeToolName(state.toolName)
        is ActivityState.CompletedSingle -> state.type
        else -> null
    }?.toTestTag()

    Surface(
        modifier = Modifier
            .clip(pillShape)
            .then(
                // Streaming growth only after the open/close spring has finished,
                // so it cannot fight the morph or leave a stale width behind.
                if (allowMotion && surfaceExpanded && !morphRunning) {
                    Modifier.animateContentSize(
                        animationSpec = PILL_MORPH_SPEC,
                        alignment = Alignment.TopStart
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (fullyCollapsed) Modifier.height(PILL_HEIGHT) else Modifier
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = pillShape,
        color = pillColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        interactionSource = interactionSource,
        onClick = {
            val clickType = when (state) {
                is ActivityState.Ocr -> ActivityType.OCR
                is ActivityState.Reasoning -> ActivityType.REASONING
                is ActivityState.ToolUse -> categorizeToolName(state.toolName)
                is ActivityState.CompletedSingle -> state.type
                else -> null
            }
            onClick(clickType)
        }
    ) {
        val expandedReasoning = visibleExpanded as? SinglePillContentState.ExpandedReasoning
        val activeReasoningState = expandedReasoning?.state?.let { targetState ->
            val parentState = state as? ActivityState.Reasoning
            if (parentState != null &&
                parentState.startTimeMs == targetState.startTimeMs &&
                parentState.reasoningText.length > targetState.reasoningText.length
            ) {
                parentState
            } else {
                targetState
            }
        }
        // Multi-step keeps the ripple. Single-entry pairs the closed and open headers
        // so one spring can move them instead of crossfading two stacked labels.
        val headerPair = if (multiStepReveal) {
            null
        } else {
            pillHeaderPair(
                state = state,
                expanded = visibleExpanded,
                reasoningState = activeReasoningState,
                showSearchSiteIcons = showSearchSiteIcons,
            )
        }
        val anchorHeader = headerPair != null
        val expandedHeaderAlpha = if (anchorHeader && morph < 1f) 0f else 1f
        Box {
        PillMorphLayout(
            progress = morph,
            maxExpandedWidth = maxBubbleWidth,
            multiStepReveal = multiStepReveal,
            collapseAsOneCard = tuckMinimize,
            anchorHeader = anchorHeader,
            siblingCover = if (multiStepReveal && !tuckMinimize && isMultiPill) siblingReveal.value else -1f,
        ) {
            if (visibleExpanded != null && !fullyCollapsed) {
            PillMorphLayer(id = "expanded") {
                when (val targetContentState = visibleExpanded) {
                    is SinglePillContentState.ExpandedTimeline -> {
                        ActivityTimelinePanel(
                            entries = targetContentState.entries,
                            initialOpenRequest = targetContentState.initialRequest,
                            assistantId = targetContentState.assistantId,
                            scrollHandoffMode = targetContentState.scrollHandoffMode,
                            isLive = targetContentState.isLive,
                            showSearchSiteIcons = showSearchSiteIcons,
                            onTimelineClick = onTimelineDismiss,
                            animateSize = false,
                            pillAnchored = true,
                            revealProgress = if (multiStepReveal && !tuckMinimize) morph else null,
                            singleEntryHeaderAlpha = expandedHeaderAlpha,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is SinglePillContentState.ExpandedReasoning -> {
                        ReasoningPreviewCard(
                            state = activeReasoningState ?: targetContentState.state,
                            active = surfaceExpanded,
                            isLive = targetContentState.isLive,
                            durationMs = targetContentState.durationMs,
                            headerAlpha = expandedHeaderAlpha,
                            onHeaderClick = if (timelineOpen) onTimelineDismiss else null
                        )
                    }
                    else -> Unit
                }
            }
            }
            PillMorphLayer(
                id = "compact",
                modifier = Modifier.height(PILL_HEIGHT),
                // The waiting dots are shorter than the 36dp pill. Top-start left them high.
                contentAlignment = Alignment.CenterStart,
            ) {
                val compactState = if (!surfaceExpanded && !isExpandedReasoning) {
                    state
                } else {
                    (requestedContentState as? SinglePillContentState.Compact)?.state ?: state
                }
                val isCompactMulti = compactState is ActivityState.CompletedMultiple

                AnimatedContent(
                    targetState = compactState,
                    transitionSpec = {
                        if (wasCompletedInitially || !allowMotion) {
                            (EnterTransition.None togetherWith ExitTransition.None)
                                .using(SizeTransform(clip = false) { _, _ -> snap() })
                        } else {
                            (fadeIn(animationSpec = tween(180, delayMillis = 25)) +
                                scaleIn(
                                    initialScale = 0.94f,
                                    transformOrigin = TransformOrigin(0f, 0.5f),
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = 360f,
                                    ),
                                ))
                                .togetherWith(
                                    fadeOut(animationSpec = tween(130)) +
                                        scaleOut(
                                            targetScale = 0.94f,
                                            transformOrigin = TransformOrigin(0f, 0.5f),
                                            animationSpec = tween(130),
                                        )
                                )
                                .using(SizeTransform(clip = false) { _, _ -> DYNAMIC_ISLAND_SIZE_SPEC })
                        }
                    },
                    contentAlignment = Alignment.CenterStart,
                    label = "pill_mode_handoff",
                    contentKey = { it is ActivityState.CompletedMultiple },
                ) { modeState ->
                    if (modeState is ActivityState.CompletedMultiple) {
                        val liveMulti = (compactState as? ActivityState.CompletedMultiple) ?: modeState
                        val items = buildActivityItemsFromMultiple(liveMulti).let { built ->
                            if (showSearchSiteIcons) built else built.map { it.copy(searchUrls = emptyList()) }
                        }
                        val siblingCount = (items.size - 1).coerceAtLeast(0)
                        val reveal = if (siblingCount > 0) siblingReveal.value else 1f
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items.forEachIndexed { index, item ->
                                val position = when {
                                    items.size == 1 -> PillPosition.SINGLE
                                    index == 0 -> PillPosition.FIRST
                                    index == items.lastIndex -> PillPosition.LAST
                                    else -> PillPosition.MIDDLE
                                }
                                val rawFly = if (index == 0 || siblingCount == 0) {
                                    1f
                                } else {
                                    multiStepSiblingFly(reveal, index - 1, siblingCount)
                                }
                                // 0 = a complete pill. The anchor flattens as the first
                                // neighbor comes out; each sibling settles into its own slot.
                                // Radii stop at the settled shape so the soft overshoot
                                // does not fold the corners back.
                                val segment = if (siblingCount == 0) {
                                    1f
                                } else if (index == 0) {
                                    multiStepSiblingFly(reveal, 0, siblingCount).coerceIn(0f, 1f)
                                } else {
                                    rawFly.coerceIn(0f, 1f)
                                }
                                if (items.size == 1) {
                                    ExpandedActivityPill(
                                        item = item,
                                        onClick = { onClick(item.type) },
                                        position = position,
                                        connectsToBubbleBelow = connectsToBubbleBelow
                                    )
                                } else {
                                    CompactActivityPill(
                                        item = item,
                                        onClick = { onClick(item.type) },
                                        position = position,
                                        connectsToBubbleBelow = connectsToBubbleBelow,
                                        cornerSegment = segment,
                                        shade = if (index == 0) 0f else multiStepSiblingShade(rawFly),
                                        modifier = Modifier
                                            .zIndex((items.size - index).toFloat())
                                            .then(
                                                if (index == 0) {
                                                    Modifier
                                                } else {
                                                    Modifier
                                                        .padding(start = 2.dp * rawFly.coerceIn(0f, 1f))
                                                        .siblingFlySlot(rawFly)
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    } else {
                        val liveSingle = if (!isCompactMulti) compactState else modeState
                        // When handing off to CompletedMultiple, outer Surface turns transparent so
                        // individual segments can paint their own pills; keep this outgoing single
                        // pill wrapped in its capsule background so it never floats naked while exiting.
                        val outgoingCapsuleModifier = if (isCompactMulti) {
                            Modifier
                                .clip(collapsedPillShape)
                                .background(surfaceContainerHigh)
                        } else {
                            Modifier
                        }
                        val effectiveRingColor = if (isCompactMulti) surfaceContainerHigh else pillColor
                        DynamicIslandSinglePillContent(
                            state = liveSingle,
                            showSearchSiteIcons = showSearchSiteIcons,
                            ringColor = effectiveRingColor,
                            animateFavicons = !wasCompletedInitially,
                            allowMotion = allowMotion,
                            modifier = outgoingCapsuleModifier,
                        )
                    }
                }
            }
        }
        val ends = headerPair
        if (ends != null && morph > 0f && morph < 1f) {
            SingleEntryMorphHeader(
                progress = morph,
                closed = ends.first,
                open = ends.second,
                ringColor = pillColor,
                modifier = Modifier.matchParentSize(),
            )
        }
        }
    }
}

private data class DynamicIslandLeadingSlot(
    val key: String,
    val icon: ImageVector?,
    val searchUrls: List<String>,
)

private data class DynamicIslandLabelSlot(
    val text: String,
    val shimmer: Boolean,
)

/**
 * Unified Dynamic Island single-pill row.
 * Coordinates animated start inset, shared leading visual (preserving icons/favicons across
 * live -> completed handoffs), vertical-gliding ticker label, and smooth reasoning timer slot
 * so every width and state transition glides elastically with zero hard cuts.
 */
@Composable
private fun DynamicIslandSinglePillContent(
    state: ActivityState,
    showSearchSiteIcons: Boolean,
    ringColor: Color,
    animateFavicons: Boolean,
    allowMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val leadingKey = dynamicIslandLeadingKey(state, showSearchSiteIcons)
    val leadingIcon: ImageVector? = when (state) {
        is ActivityState.Ocr -> Icons.Rounded.Image
        is ActivityState.Reasoning -> Icons.Rounded.Lightbulb
        is ActivityState.LoadingModel -> Icons.Rounded.Memory
        is ActivityState.ToolUse -> categorizeToolName(state.toolName).getIcon()
        is ActivityState.CompletedSingle -> state.type.getIcon()
        else -> null
    }
    val currentSearchUrls = when {
        !showSearchSiteIcons -> emptyList()
        state is ActivityState.ToolUse && categorizeToolName(state.toolName) == ActivityType.SEARCH -> state.searchUrls
        state is ActivityState.CompletedSingle && state.type == ActivityType.SEARCH -> state.searchUrls
        else -> emptyList()
    }
    val currentLeading = DynamicIslandLeadingSlot(
        key = leadingKey,
        icon = leadingIcon,
        searchUrls = currentSearchUrls,
    )

    val labelText: String? = when (state) {
        is ActivityState.Waiting -> null
        is ActivityState.Ocr -> stringResource(R.string.activity_pill_ocr_live)
        is ActivityState.Reasoning -> {
            state.title?.takeIf { it.isNotBlank() }
                ?.replace("\n", " ")
                ?.replace("\r", " ")
                ?: stringResource(R.string.activity_timeline_reasoning)
        }
        is ActivityState.ToolUse -> state.displayName.replace("\n", " ").replace("\r", " ")
        is ActivityState.Replying -> stringResource(R.string.activity_pill_replying)
        is ActivityState.LoadingModel -> {
            (state.modelName?.let { "Loading $it..." } ?: "Loading model...")
                .replace("\n", " ")
                .replace("\r", " ")
        }
        is ActivityState.CompletedSingle -> {
            val item = ActivityItem(
                type = state.type,
                durationMs = state.durationMs,
                count = state.count,
                displayName = state.displayName,
                searchUrls = currentSearchUrls,
            )
            expandedActivityLabel(item).replace("\n", " ").replace("\r", " ")
        }
        else -> null
    }
    val labelShimmer = when (state) {
        is ActivityState.Ocr,
        is ActivityState.Reasoning,
        is ActivityState.ToolUse,
        is ActivityState.Replying,
        is ActivityState.LoadingModel -> true
        else -> false
    }
    val currentLabel = labelText?.let { DynamicIslandLabelSlot(text = it, shimmer = labelShimmer) }

    val targetStartPadding = when {
        usesSearchFaviconPillSlot(state, showSearchSiteIcons) -> PILL_FAVICON_OUTER_INSET
        state is ActivityState.Waiting || state is ActivityState.Replying -> ACTIVITY_HEADER_HORIZONTAL
        else -> PILL_ICON_INSET
    }
    val animatedStartPadding by animateDpAsState(
        targetValue = targetStartPadding,
        animationSpec = if (allowMotion) DYNAMIC_ISLAND_DP_SPEC else snap(),
        label = "pill_start_padding",
    )

    val hasLeading = leadingKey != "none"
    val hasLabel = currentLabel != null
    val targetGap = when {
        !hasLeading || !hasLabel -> 0.dp
        leadingKey == "search_favicons" -> PILL_FAVICON_CONTENT_GAP
        else -> HEADER_CONTENT_GAP
    }
    val animatedGap by animateDpAsState(
        targetValue = targetGap,
        animationSpec = if (allowMotion) DYNAMIC_ISLAND_DP_SPEC else snap(),
        label = "pill_content_gap",
    )

    var lastReasoningStartMs by remember { mutableLongStateOf(0L) }
    if (state is ActivityState.Reasoning) {
        lastReasoningStartMs = state.startTimeMs
    }
    val showReasoningTimer = state is ActivityState.Reasoning

    val labelTransition = updateTransition(
        targetState = currentLabel?.text.orEmpty(),
        label = "pill_label_transition",
    )
    val measuredTextWidths = remember { HashMap<String, Int>() }
    val labelAnimating = allowMotion && labelTransition.isRunning
    val labelFeatherProgress by animateFloatAsState(
        targetValue = if (labelAnimating) 1f else 0f,
        animationSpec = if (labelAnimating) {
            snap()
        } else {
            tween(durationMillis = 120, easing = FastOutSlowInEasing)
        },
        label = "pill_label_feather",
    )
    LaunchedEffect(labelTransition.currentState, labelTransition.targetState) {
        if (labelTransition.currentState == labelTransition.targetState) {
            measuredTextWidths.keys.retainAll(setOf(labelTransition.currentState))
        }
    }

    Row(
        modifier = modifier
            .height(PILL_HEIGHT)
            .padding(start = animatedStartPadding, end = ACTIVITY_HEADER_HORIZONTAL),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = currentLeading,
            transitionSpec = {
                if (!allowMotion) {
                    (EnterTransition.None togetherWith ExitTransition.None)
                        .using(SizeTransform(clip = false) { _, _ -> snap() })
                } else {
                    (fadeIn(tween(190, delayMillis = 35)) +
                        scaleIn(
                            initialScale = 0.68f,
                            transformOrigin = TransformOrigin(0f, 0.5f),
                            animationSpec = PILL_ICON_BOUNCE_SPEC,
                        ) +
                        slideInVertically(
                            animationSpec = PILL_ICON_SLIDE_SPEC,
                        ) { it / 4 })
                        .togetherWith(
                            fadeOut(tween(85)) +
                                scaleOut(
                                    targetScale = 0.72f,
                                    transformOrigin = TransformOrigin(0f, 0.5f),
                                    animationSpec = tween(100),
                                )
                        )
                        .apply { targetContentZIndex = 1f }
                        .using(SizeTransform(clip = false) { _, _ -> DYNAMIC_ISLAND_SIZE_SPEC })
                }
            },
            contentAlignment = Alignment.CenterStart,
            label = "pill_leading_slot",
            contentKey = { it.key },
        ) { targetLeading ->
            when (targetLeading.key) {
                "none" -> Spacer(Modifier.size(0.dp))
                "waiting_dots" -> TypingIndicator(
                    dotSize = 7.dp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                "search_favicons" -> {
                    val liveUrls = if (targetLeading.key == currentLeading.key) {
                        currentLeading.searchUrls
                    } else {
                        targetLeading.searchUrls
                    }
                    AnimatedSearchFaviconBadge(
                        urls = liveUrls,
                        ringColor = ringColor,
                        fallbackIcon = Icons.Rounded.Public,
                        fallbackIconSize = PILL_ICON_SIZE,
                        fallbackTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        iconSize = PILL_FAVICON_OUTER_SIZE,
                        ringWidth = PILL_FAVICON_RING_WIDTH,
                        overlap = PILL_FAVICON_OVERLAP,
                        minBadgeWidth = PILL_FAVICON_OUTER_SIZE,
                        animate = animateFavicons,
                    )
                }
                else -> {
                    val icon = targetLeading.icon ?: Icons.Rounded.Build
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(PILL_ICON_SIZE),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (animatedGap > 0.dp) {
            Spacer(Modifier.width(animatedGap))
        }

        labelTransition.AnimatedContent(
            transitionSpec = {
                if (!allowMotion) {
                    (EnterTransition.None togetherWith ExitTransition.None)
                        .using(SizeTransform(clip = false) { _, _ -> snap() })
                } else {
                    (fadeIn(tween(190, delayMillis = 45)) +
                        slideInVertically(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                        ) { it / 3 } +
                        scaleIn(initialScale = 0.95f, animationSpec = tween(200, delayMillis = 45)))
                        .togetherWith(
                            fadeOut(tween(85)) +
                                slideOutVertically(animationSpec = tween(130)) { -it / 3 } +
                                scaleOut(targetScale = 0.95f, animationSpec = tween(130))
                        )
                        .apply { targetContentZIndex = 1f }
                        .using(SizeTransform(clip = true) { _, _ -> DYNAMIC_ISLAND_SIZE_SPEC })
                }
            },
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .weight(1f, fill = false)
                .height(PILL_HEIGHT)
                .softTrailingFeather(
                    featherColor = ringColor,
                    progress = labelFeatherProgress,
                    widestTextWidthPx = {
                        maxOf(
                            measuredTextWidths[labelTransition.currentState] ?: 0,
                            measuredTextWidths[labelTransition.targetState] ?: 0,
                        )
                    },
                    fadeWidth = 14.dp,
                ),
        ) { targetText ->
            if (targetText.isEmpty()) {
                Spacer(Modifier.size(0.dp))
            } else {
                val rememberedShimmer = remember(targetText) { currentLabel?.shimmer ?: false }
                val activeShimmer = if (targetText == currentLabel?.text) {
                    currentLabel.shimmer
                } else {
                    rememberedShimmer
                }
                // Each label layer owns the full pill height and centers its text, so the
                // glyphs stay optically centered regardless of how AnimatedContent aligns
                // or resizes its container mid-transition.
                Box(
                    modifier = Modifier.height(PILL_HEIGHT),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = targetText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .onSizeChanged { textSize ->
                                measuredTextWidths[targetText] = textSize.width
                            }
                            .then(if (activeShimmer) Modifier.shimmer(true) else Modifier),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showReasoningTimer,
            enter = if (allowMotion) {
                fadeIn(tween(180, delayMillis = 55)) +
                    scaleIn(initialScale = 0.92f, animationSpec = tween(180, delayMillis = 55)) +
                    expandHorizontally(
                        animationSpec = DYNAMIC_ISLAND_SIZE_SPEC,
                        expandFrom = Alignment.Start,
                        clip = false,
                    )
            } else {
                EnterTransition.None
            },
            exit = if (allowMotion) {
                fadeOut(tween(80)) +
                    scaleOut(targetScale = 0.90f, animationSpec = tween(100)) +
                    shrinkHorizontally(
                        animationSpec = DYNAMIC_ISLAND_SIZE_SPEC,
                        shrinkTowards = Alignment.Start,
                        clip = false,
                    )
            } else {
                ExitTransition.None
            },
            label = "pill_reasoning_timer",
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(HEADER_CONTENT_GAP))
                ReasoningElapsedLabel(
                    startTimeMs = lastReasoningStartMs,
                    isLive = showReasoningTimer,
                    shimmer = true,
                )
            }
        }
    }
}

/**
 * Safely feathers the trailing edge of overflowing text into [featherColor] using normal
 * `BlendMode.SrcOver` drawing strictly within bounds—no offscreen layers or `BlendMode.Clear`,
 * so resizing down to zero width can never punch a black hole through the pill background.
 */
private fun Modifier.softTrailingFeather(
    featherColor: Color,
    progress: Float,
    widestTextWidthPx: () -> Int,
    fadeWidth: Dp = 14.dp,
): Modifier {
    val clampedProgress = progress.coerceIn(0f, 1f)
    if (clampedProgress <= 0.001f || featherColor.alpha <= 0.001f) return this
    return drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@drawWithContent
        val fadePx = fadeWidth.toPx().coerceAtMost(w * 0.65f)
        if (fadePx <= 0.5f) return@drawWithContent
        val widestPx = widestTextWidthPx().toFloat()
        val overflowFactor = ((widestPx - w) / fadePx).coerceIn(0f, 1f)
        val maskAlpha = (clampedProgress * overflowFactor).coerceIn(0f, 1f)
        if (maskAlpha <= 0.001f) return@drawWithContent

        val edgeColor = featherColor.copy(alpha = featherColor.alpha * maskAlpha)
        val transparentEdge = featherColor.copy(alpha = 0f)
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val startX = if (isRtl) 0f else (w - fadePx)
        val brush = Brush.horizontalGradient(
            colors = if (isRtl) listOf(edgeColor, transparentEdge) else listOf(transparentEdge, edgeColor),
            startX = startX,
            endX = startX + fadePx,
        )
        drawRect(
            brush = brush,
            topLeft = Offset(startX, 0f),
            size = Size(fadePx, h),
        )
    }
}

@Composable
private fun ReasoningElapsedLabel(
    startTimeMs: Long,
    isLive: Boolean,
    shimmer: Boolean = isLive,
) {
    var elapsedMs by remember(startTimeMs) {
        mutableLongStateOf((System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L))
    }

    LaunchedEffect(startTimeMs, isLive) {
        if (!isLive) return@LaunchedEffect
        while (isActive) {
            elapsedMs = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
            delay(50)
        }
    }

    val formattedDuration = formatDuration(elapsedMs)
    if (formattedDuration.isNotBlank()) {
        Text(
            text = formattedDuration,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = if (shimmer) Modifier.shimmer(true) else Modifier,
        )
    }
}



private data class PillHeaderModel(
    val icon: ImageVector,
    val iconTint: Color,
    val title: String,
    val trailing: String?,
    val shimmer: Boolean,
    val faviconUrls: List<String> = emptyList(),
    val usesSearchFaviconBadge: Boolean = false,
)

/**
 * Vertical swap inside one line. Outgoing leaves upward, incoming arrives from below.
 * Their ranges meet at an edge ([outgoingShift] + 1 == [incomingShift]) so the glyphs
 * never occupy the same pixels. [progress] is the pill spring, so a reverse replays this.
 */
internal data class HeaderTextCrossfade(
    val outgoingAlpha: Float,
    val outgoingShift: Float,
    val incomingAlpha: Float,
    val incomingShift: Float,
)

internal fun headerTextCrossfade(progress: Float): HeaderTextCrossfade {
    val t = progress.coerceIn(0f, 1f)
    return HeaderTextCrossfade(
        outgoingAlpha = 1f - t,
        outgoingShift = -t,
        incomingAlpha = t,
        incomingShift = 1f - t,
    )
}

@Composable
private fun pillHeaderPair(
    state: ActivityState,
    expanded: SinglePillContentState?,
    reasoningState: ActivityState.Reasoning?,
    showSearchSiteIcons: Boolean = true,
): Pair<PillHeaderModel, PillHeaderModel>? {
    if (expanded == null || expanded is SinglePillContentState.Compact) return null
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    val nowMs = System.currentTimeMillis()
    val open = when (expanded) {
        is SinglePillContentState.ExpandedReasoning -> {
            val reasoning = reasoningState ?: expanded.state
            val title = reasoning.title?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.activity_timeline_reasoning)
            val elapsed = if (expanded.isLive) {
                nowMs - reasoning.startTimeMs
            } else {
                expanded.durationMs ?: 0L
            }
            PillHeaderModel(
                icon = Icons.Rounded.Lightbulb,
                iconTint = tint,
                title = title,
                trailing = formatDuration(elapsed),
                shimmer = expanded.isLive,
            )
        }
        is SinglePillContentState.ExpandedTimeline -> {
            val entry = expanded.entries.singleOrNull() ?: return null
            val durationLabel = if (entry is TimelineEntry.Reasoning) {
                formatTimelineDuration(entry.durationMs)?.let { " · $it" }.orEmpty()
            } else {
                ""
            }
            val urls = if (showSearchSiteIcons) entry.searchFaviconUrls() else emptyList()
            PillHeaderModel(
                icon = getTimelineIcon(entry),
                iconTint = getTimelineIconTint(entry, getTimelineAccentColor(entry)),
                title = getTimelineLabel(entry) + durationLabel,
                trailing = null,
                shimmer = false,
                faviconUrls = urls,
                usesSearchFaviconBadge = urls.isNotEmpty(),
            )
        }
    }
    val closed = compactPillHeader(state, nowMs, tint, showSearchSiteIcons = showSearchSiteIcons) ?: return null
    return closed to open
}

@Composable
private fun compactPillHeader(
    state: ActivityState,
    nowMs: Long,
    tint: Color,
    showSearchSiteIcons: Boolean = true,
): PillHeaderModel? {
    return when (state) {
        is ActivityState.Reasoning -> PillHeaderModel(
            icon = Icons.Rounded.Lightbulb,
            iconTint = tint,
            title = state.title?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.activity_timeline_reasoning),
            trailing = formatDuration(nowMs - state.startTimeMs),
            shimmer = true,
        )
        is ActivityState.ToolUse -> PillHeaderModel(
            icon = categorizeToolName(state.toolName).getIcon(),
            iconTint = tint,
            title = state.displayName,
            trailing = null,
            shimmer = true,
            faviconUrls = if (showSearchSiteIcons) state.searchUrls else emptyList(),
            usesSearchFaviconBadge = usesSearchFaviconPillSlot(state, showSearchSiteIcons),
        )
        is ActivityState.Ocr -> PillHeaderModel(
            icon = Icons.Rounded.Image,
            iconTint = tint,
            title = stringResource(R.string.activity_pill_ocr_live),
            trailing = null,
            shimmer = true,
        )
        is ActivityState.CompletedSingle -> {
            val effectiveUrls = if (showSearchSiteIcons) state.searchUrls else emptyList()
            val item = ActivityItem(
                type = state.type,
                durationMs = state.durationMs,
                count = state.count,
                displayName = state.displayName,
                searchUrls = effectiveUrls,
            )
            PillHeaderModel(
                icon = state.type.getIcon(),
                iconTint = tint,
                title = expandedActivityLabel(item),
                trailing = null,
                shimmer = false,
                faviconUrls = effectiveUrls,
                usesSearchFaviconBadge = usesSearchFaviconPillSlot(state, showSearchSiteIcons),
            )
        }
        else -> null
    }
}

@Composable
private fun expandedActivityLabel(item: ActivityItem): String {
    return when (item.type) {
        ActivityType.REASONING -> {
            if (item.durationMs != null) {
                "Reasoned for ${formatDuration(item.durationMs)}"
            } else {
                "Reasoned"
            }
        }
        ActivityType.OCR -> {
            if (item.count > 1) {
                stringResource(R.string.activity_pill_ocr_done_count, item.count)
            } else {
                stringResource(R.string.activity_pill_ocr_done)
            }
        }
        ActivityType.SEARCH -> "Searched the Web"
        ActivityType.MEMORY_RECALL -> stringResource(R.string.activity_pill_memory_recalled)
        ActivityType.PYTHON -> "Ran Python"
        ActivityType.WORKSPACE -> "Used workspace"
        ActivityType.SKILL -> "Managed skills"
        ActivityType.MCP -> "MCP"
        ActivityType.TOOL_OTHER -> "Used tool"
        ActivityType.LOADING_MODEL -> "Loading model"
    }
}

@Composable
private fun SingleEntryMorphHeader(
    progress: Float,
    closed: PillHeaderModel,
    open: PillHeaderModel,
    ringColor: Color,
    modifier: Modifier = Modifier,
) {
    val t = progress.coerceIn(0f, 1f)
    val closedStart = if (closed.usesSearchFaviconBadge) PILL_FAVICON_OUTER_INSET else PILL_ICON_INSET
    val closedTop = if (closed.usesSearchFaviconBadge) PILL_FAVICON_OUTER_INSET else PILL_ICON_INSET
    val closedGap = if (closed.usesSearchFaviconBadge) PILL_FAVICON_CONTENT_GAP else HEADER_CONTENT_GAP
    val startPad = dpLerp(closedStart, TimelineLiveInsetHorizontal, t)
    val endPad = dpLerp(ACTIVITY_HEADER_HORIZONTAL, TimelineLiveInsetHorizontal, t)
    val top = dpLerp(closedTop, TimelineLiveInsetVertical, t)
    val gap = dpLerp(closedGap, HEADER_CONTENT_GAP, t)
    val labelStyle = MaterialTheme.typography.labelMedium
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val shimmer = closed.shimmer || open.shimmer
    Box(modifier) {
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .offset(y = top)
                .padding(start = startPad, end = endPad),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MorphHeaderIcon(closed = closed, open = open, progress = t, ringColor = ringColor)
            Spacer(Modifier.width(gap))
            VerticalCrossfadeText(
                closed = closed.title,
                open = open.title,
                progress = t,
                style = labelStyle,
                color = labelColor,
                shimmer = shimmer,
                modifier = Modifier.weight(1f),
            )
            MorphHeaderTrailing(closed = closed, open = open, progress = t, shimmer = shimmer)
        }
    }
}

@Composable
private fun MorphHeaderIcon(
    closed: PillHeaderModel,
    open: PillHeaderModel,
    progress: Float,
    ringColor: Color,
) {
    val closedHosts = remember(closed.faviconUrls) { faviconHostSignature(closed.faviconUrls) }
    val openHosts = remember(open.faviconUrls) { faviconHostSignature(open.faviconUrls) }
    val morphFaviconSize = dpLerp(PILL_FAVICON_OUTER_SIZE, 20.dp, progress)
    val morphFaviconOverlap = dpLerp(PILL_FAVICON_OVERLAP, 6.dp, progress)
    val morphMinWidth = dpLerp(
        if (closed.usesSearchFaviconBadge) PILL_FAVICON_OUTER_SIZE else PILL_ICON_SIZE,
        PILL_ICON_SIZE,
        progress,
    )
    if (closedHosts.isNotEmpty() || openHosts.isNotEmpty()) {
        if (closedHosts == openHosts && closedHosts.isNotEmpty()) {
            StackedFavicons(
                urls = open.faviconUrls,
                ringColor = ringColor,
                iconSize = morphFaviconSize,
                ringWidth = PILL_FAVICON_RING_WIDTH,
                overlap = morphFaviconOverlap,
                fallbackIcon = open.icon,
                fallbackIconSize = PILL_ICON_SIZE,
                fallbackTint = graphicsLerp(closed.iconTint, open.iconTint, progress),
                minBadgeWidth = morphMinWidth,
                testTagPrefix = null,
            )
            return
        }
        val fade = headerTextCrossfade(progress)
        val outgoingScale = 1f - 0.16f * progress
        val incomingScale = 0.84f + 0.16f * progress
        Box(
            contentAlignment = Alignment.CenterStart,
        ) {
            if (closedHosts.isNotEmpty()) {
                StackedFavicons(
                    urls = closed.faviconUrls,
                    ringColor = ringColor,
                    iconSize = morphFaviconSize,
                    ringWidth = PILL_FAVICON_RING_WIDTH,
                    overlap = morphFaviconOverlap,
                    fallbackIcon = closed.icon,
                    fallbackIconSize = PILL_ICON_SIZE,
                    fallbackTint = closed.iconTint,
                    minBadgeWidth = morphMinWidth,
                    testTagPrefix = null,
                    modifier = Modifier
                        .zIndex(0f)
                        .graphicsLayer {
                            alpha = fade.outgoingAlpha
                            translationY = fade.outgoingShift * size.height * 0.35f
                            scaleX = outgoingScale
                            scaleY = outgoingScale
                        },
                )
            } else {
                Icon(
                    imageVector = closed.icon,
                    contentDescription = null,
                    modifier = Modifier
                        .zIndex(0f)
                        .size(18.dp)
                        .graphicsLayer {
                            alpha = fade.outgoingAlpha
                            translationY = fade.outgoingShift * size.height * 0.35f
                            scaleX = outgoingScale
                            scaleY = outgoingScale
                        },
                    tint = closed.iconTint,
                )
            }
            if (openHosts.isNotEmpty()) {
                StackedFavicons(
                    urls = open.faviconUrls,
                    ringColor = ringColor,
                    iconSize = morphFaviconSize,
                    ringWidth = PILL_FAVICON_RING_WIDTH,
                    overlap = morphFaviconOverlap,
                    fallbackIcon = open.icon,
                    fallbackIconSize = PILL_ICON_SIZE,
                    fallbackTint = open.iconTint,
                    minBadgeWidth = morphMinWidth,
                    testTagPrefix = null,
                    modifier = Modifier
                        .zIndex(1f)
                        .graphicsLayer {
                            alpha = fade.incomingAlpha
                            translationY = fade.incomingShift * size.height * 0.35f
                            scaleX = incomingScale
                            scaleY = incomingScale
                        },
                )
            } else {
                Icon(
                    imageVector = open.icon,
                    contentDescription = null,
                    modifier = Modifier
                        .zIndex(1f)
                        .size(18.dp)
                        .graphicsLayer {
                            alpha = fade.incomingAlpha
                            translationY = fade.incomingShift * size.height * 0.35f
                            scaleX = incomingScale
                            scaleY = incomingScale
                        },
                    tint = open.iconTint,
                )
            }
        }
        return
    }
    if (closed.icon == open.icon) {
        Icon(
            imageVector = closed.icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = graphicsLerp(closed.iconTint, open.iconTint, progress),
        )
    } else {
        val fade = headerTextCrossfade(progress)
        val outgoingScale = 1f - 0.16f * progress
        val incomingScale = 0.84f + 0.16f * progress
        Box(
            modifier = Modifier.size(18.dp)
        ) {
            Icon(
                imageVector = closed.icon,
                contentDescription = null,
                modifier = Modifier
                    .zIndex(0f)
                    .size(18.dp)
                    .graphicsLayer {
                        alpha = fade.outgoingAlpha
                        translationY = fade.outgoingShift * size.height * 0.35f
                        scaleX = outgoingScale
                        scaleY = outgoingScale
                    },
                tint = closed.iconTint,
            )
            Icon(
                imageVector = open.icon,
                contentDescription = null,
                modifier = Modifier
                    .zIndex(1f)
                    .size(18.dp)
                    .graphicsLayer {
                        alpha = fade.incomingAlpha
                        translationY = fade.incomingShift * size.height * 0.35f
                        scaleX = incomingScale
                        scaleY = incomingScale
                    },
                tint = open.iconTint,
            )
        }
    }
}

@Composable
private fun MorphHeaderTrailing(
    closed: PillHeaderModel,
    open: PillHeaderModel,
    progress: Float,
    shimmer: Boolean,
) {
    val closedText = closed.trailing
    val openText = open.trailing
    if (closedText == null && openText == null) return
    val presence = when {
        closedText == null -> progress
        openText == null -> 1f - progress
        else -> 1f
    }
    if (presence <= 0f) return
    val style = MaterialTheme.typography.labelSmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    val softAlpha = if (closedText != null && openText != null) {
        1f
    } else {
        activitySmoothstep(0.25f, 0.95f, presence)
    }
    val softScale = if (closedText != null && openText != null) {
        1f
    } else {
        0.92f + 0.08f * presence
    }
    Box(
        modifier = Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val gap = HEADER_CONTENT_GAP.roundToPx()
                val full = placeable.width + gap
                val width = (full * presence).roundToInt().coerceAtLeast(0)
                layout(width, placeable.height) {
                    placeable.place(width - placeable.width, 0)
                }
            }
            .graphicsLayer {
                alpha = softAlpha
                scaleX = softScale
                scaleY = softScale
            }
    ) {
        if (closedText != null && openText != null) {
            VerticalCrossfadeText(
                closed = closedText,
                open = openText,
                progress = progress,
                style = style,
                color = color,
                shimmer = shimmer,
            )
        } else {
            Text(
                text = openText ?: closedText.orEmpty(),
                style = style,
                color = color,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.shimmer(shimmer),
            )
        }
    }
}

@Composable
private fun VerticalCrossfadeText(
    closed: String,
    open: String,
    progress: Float,
    style: TextStyle,
    color: Color,
    shimmer: Boolean,
    modifier: Modifier = Modifier,
) {
    if (closed == open) {
        Text(
            text = closed,
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier.shimmer(shimmer),
        )
        return
    }
    val fade = headerTextCrossfade(progress)
    val t = progress.coerceIn(0f, 1f)
    val outgoingScale = 1f - 0.05f * t
    val incomingScale = 0.95f + 0.05f * t
    val lineDp = with(LocalDensity.current) {
        val line = style.lineHeight
        if (line.type == androidx.compose.ui.unit.TextUnitType.Sp) line.toDp() else 18.dp
    }
    Box(
        modifier
            .height(lineDp)
            .shimmer(shimmer)
    ) {
        Text(
            text = closed,
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .zIndex(0f)
                .graphicsLayer {
                    alpha = fade.outgoingAlpha
                    translationY = fade.outgoingShift * size.height * 0.40f
                    scaleX = outgoingScale
                    scaleY = outgoingScale
                },
        )
        Text(
            text = open,
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .zIndex(1f)
                .graphicsLayer {
                    alpha = fade.incomingAlpha
                    translationY = fade.incomingShift * size.height * 0.40f
                    scaleX = incomingScale
                    scaleY = incomingScale
                },
        )
    }
}

@Composable
private fun PillMorphLayer(
    id: String,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable () -> Unit,
) {
    Box(modifier.layoutId(id), contentAlignment = contentAlignment) { content() }
}

@Composable
private fun PillMorphLayout(
    progress: Float,
    maxExpandedWidth: Dp,
    multiStepReveal: Boolean = false,
    collapseAsOneCard: Boolean = false,
    anchorHeader: Boolean = false,
    siblingCover: Float = -1f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val compactPlaceable = measurables.first { it.layoutId == "compact" }.measure(loose)
        val expandedMeasurable = measurables.firstOrNull { it.layoutId == "expanded" }
        val expandedCap = if (maxExpandedWidth.value.isFinite()) {
            maxExpandedWidth.roundToPx().coerceAtMost(loose.maxWidth)
        } else {
            loose.maxWidth
        }
        // Always measure the open panel at its full size; the layout clips to the
        // lerped height so per-row fades cannot change the morphing bounds.
        val expandedPlaceable = expandedMeasurable?.measure(
            loose.copy(maxWidth = expandedCap.coerceAtLeast(0))
        )
        val t = progress.coerceIn(0f, 1f)
        val width = if (expandedPlaceable == null) {
            compactPlaceable.width
        } else {
            (compactPlaceable.width + (expandedPlaceable.width - compactPlaceable.width) * t).roundToInt()
        }
        val height = if (expandedPlaceable == null) {
            compactPlaceable.height
        } else {
            (compactPlaceable.height + (expandedPlaceable.height - compactPlaceable.height) * t).roundToInt()
        }
        val layoutWidth = width.coerceIn(constraints.minWidth, constraints.maxWidth)
        val layoutHeight = height.coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(layoutWidth, layoutHeight) {
            if (multiStepReveal && collapseAsOneCard) {
                // Shrink the open card as one piece onto the leftmost pill. Rows do not
                // un-ripple; the whole panel crossfades into that pill at the end.
                val compactAlpha = multiStepCompactAlpha(t)
                val panelAlpha = (1f - compactAlpha).coerceIn(0f, 1f)
                if (expandedPlaceable != null && panelAlpha > 0.001f) {
                    expandedPlaceable.placeWithLayer(0, 0) { alpha = panelAlpha }
                }
                if (compactAlpha > 0.001f) {
                    compactPlaceable.placeWithLayer(0, 0) { alpha = compactAlpha }
                }
            } else if (multiStepReveal) {
                // Panel stays fully opaque; entries ripple in from revealProgress.
                // While sibling segments are still out, keep those pills readable so
                // they can slide back behind the anchor instead of vanishing first.
                val compactAlpha = if (siblingCover >= 0f) {
                    multiStepExpandCompactAlpha(t, siblingCover)
                } else {
                    multiStepCompactAlpha(t)
                }
                if (expandedPlaceable != null && t > 0f) {
                    expandedPlaceable.placeWithLayer(0, 0) { alpha = 1f }
                }
                if (compactAlpha > 0.001f) {
                    compactPlaceable.placeWithLayer(0, 0) { alpha = compactAlpha }
                }
            } else if (anchorHeader) {
                // One moving header is drawn above this layout. Painting the compact
                // label as well would stack the two strings. The open panel fades in
                // under that header; its own header stays invisible until the spring lands.
                if (expandedPlaceable != null && t > 0f) {
                    expandedPlaceable.placeWithLayer(0, 0) { alpha = t }
                }
                if (expandedPlaceable == null || t == 0f) {
                    compactPlaceable.place(0, 0)
                }
            } else {
                // Fallback when the two headers cannot be paired: the old crossfade.
                val expandedOnTop = t >= 0.5f
                if (expandedPlaceable != null && !expandedOnTop && t > 0f) {
                    expandedPlaceable.placeWithLayer(0, 0) { alpha = t }
                }
                if (t < 1f) {
                    compactPlaceable.placeWithLayer(0, 0) { alpha = 1f - t }
                }
                if (expandedPlaceable != null && expandedOnTop) {
                    expandedPlaceable.placeWithLayer(0, 0) { alpha = t }
                }
            }
        }
    }
}

@Composable
private fun ReasoningPreviewCard(
    state: ActivityState.Reasoning,
    active: Boolean,
    isLive: Boolean = true,
    durationMs: Long? = null,
    headerAlpha: Float = 1f,
    onHeaderClick: (() -> Unit)? = null
) {
    val previewScrollLock = remember { timelineLeftoverScrollConnection() }
    var elapsedMs by remember { mutableLongStateOf(durationMs ?: 0L) }
    val scrollState = rememberScrollState()
    var previewAutoFollowPaused by remember(state.startTimeMs) { mutableStateOf(false) }
    var programmaticScrollInProgress by remember { mutableStateOf(false) }
    var previousScrollValue by remember(state.startTimeMs) { mutableIntStateOf(0) }

    if (isLive) {
        LaunchedEffect(state.startTimeMs) {
            while (isActive) {
                elapsedMs = System.currentTimeMillis() - state.startTimeMs
                delay(50)
            }
        }
    } else {
        LaunchedEffect(durationMs) {
            if (durationMs != null) {
                elapsedMs = durationMs
            }
        }
    }

    LaunchedEffect(scrollState, active && isLive) {
        if (!active || !isLive) return@LaunchedEffect
        snapshotFlow {
            Triple(
                scrollState.value,
                scrollState.maxValue,
                scrollState.isScrollInProgress
            )
        }.collect { (scrollValue, maxValue, isScrollInProgress) ->
            val isAtBottom = scrollValue >= maxValue
            previewAutoFollowPaused = updatePreviewAutoFollowPaused(
                currentlyPaused = previewAutoFollowPaused,
                isAtBottom = isAtBottom,
                scrollDelta = scrollValue - previousScrollValue,
                userScrollInProgress = isScrollInProgress,
                programmaticScrollInProgress = programmaticScrollInProgress
            )
            previousScrollValue = scrollValue
        }
    }

    LaunchedEffect(scrollState, previewAutoFollowPaused, active && isLive) {
        if (!active || !isLive) return@LaunchedEffect
        snapshotFlow { scrollState.maxValue }.collect { maxValue ->
            if (!previewAutoFollowPaused) {
                programmaticScrollInProgress = true
                try {
                    scrollState.scrollTo(maxValue)
                } finally {
                    programmaticScrollInProgress = false
                }
            }
        }
    }

    var streamingLayoutTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(streamingLayoutTick, previewAutoFollowPaused, active && isLive) {
        if (!active || !isLive || previewAutoFollowPaused) return@LaunchedEffect
        delay(16)
        programmaticScrollInProgress = true
        try {
            scrollState.scrollTo(scrollState.maxValue)
        } finally {
            programmaticScrollInProgress = false
        }
    }

    val displayTitle = state.title?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.activity_timeline_reasoning)
    val previewText = state.reasoningText.takeIf { it.isNotBlank() } ?: displayTitle

    val horizontal = TimelineLiveInsetHorizontal
    val vertical = TimelineLiveInsetVertical
    val mediaCompensation = AppShapes.MessageBubblePaddingHorizontal - AppShapes.MessageBubblePaddingVertical
    CompositionLocalProvider(
        LocalOpticalFrame provides OpticalFrame(
            outer = AppShapes.MessageBubbleRadius,
            inset = maxOf(horizontal, vertical + mediaCompensation),
        )
    ) {
    Column(
        modifier = Modifier.padding(horizontal = horizontal, vertical = vertical),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = headerAlpha }
                .then(
                    if (onHeaderClick != null) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onHeaderClick
                        )
                    } else Modifier
                ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AnimatedContent(
                targetState = displayTitle,
                transitionSpec = {
                    (fadeIn(tween(180)) togetherWith fadeOut(tween(180)))
                        .using(SizeTransform(clip = false) { _, _ -> snap() })
                },
                contentAlignment = Alignment.CenterStart,
                label = "reasoning_preview_title",
                modifier = Modifier.weight(1f)
            ) { title ->
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (isLive) Modifier.shimmer(true) else Modifier
                )
            }
            val formattedDuration = formatDuration(if (isLive) elapsedMs else (durationMs ?: elapsedMs))
            if (formattedDuration.isNotBlank()) {
                Text(
                    text = formattedDuration,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = if (isLive) Modifier.shimmer(true) else Modifier
                )
            }
        }

        val canScrollBackward by remember { derivedStateOf { scrollState.canScrollBackward } }
        val canScrollForward by remember { derivedStateOf { scrollState.canScrollForward } }
        val topFadeProgress by animateFloatAsState(
            targetValue = if (canScrollBackward) 1f else 0f,
            animationSpec = tween(durationMillis = 180, easing = LinearOutSlowInEasing),
            label = "reasoning_top_fade"
        )
        val bottomFadeProgress by animateFloatAsState(
            targetValue = if (canScrollForward) 1f else 0f,
            animationSpec = tween(durationMillis = 180, easing = LinearOutSlowInEasing),
            label = "reasoning_bottom_fade"
        )

        MarkdownBlock(
            content = previewText,
            modifier = Modifier
                .fillMaxWidth()
                .fadeEdges(
                    topProgress = topFadeProgress,
                    bottomProgress = bottomFadeProgress,
                    fadeHeight = 64f
                )
                .nestedScroll(previewScrollLock)
                .heightIn(max = if (active && isLive && onHeaderClick == null) 120.dp else 280.dp)
                .verticalScroll(scrollState),
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            paragraphSpacing = 8.dp,
            streamingTextReveal = isLive,
            onExpandedStreamingCodeBlockChanged = {
                if (isLive) streamingLayoutTick++
            }
        )
    }
    }
}

/**
 * Get corner radii based on pill position and whether it connects to bubble below.
 */
private data class PillRadii(
    val topStart: Dp,
    val topEnd: Dp,
    val bottomStart: Dp,
    val bottomEnd: Dp,
) {
    fun toShape(): RoundedCornerShape = RoundedCornerShape(
        topStart = topStart,
        topEnd = topEnd,
        bottomStart = bottomStart,
        bottomEnd = bottomEnd,
    )

    fun lerpTo(other: PillRadii, fraction: Float): PillRadii {
        val t = fraction.coerceIn(0f, 1f)
        return PillRadii(
            topStart = dpLerp(topStart, other.topStart, t),
            topEnd = dpLerp(topEnd, other.topEnd, t),
            bottomStart = dpLerp(bottomStart, other.bottomStart, t),
            bottomEnd = dpLerp(bottomEnd, other.bottomEnd, t),
        )
    }
}

/**
 * [segment] 0 draws a complete pill. 1 is the settled [position] in the row.
 * Corners move with the fly-out instead of swapping when a neighbor appears.
 */
private fun pillRadii(
    position: PillPosition,
    connectsToBubbleBelow: Boolean,
    segment: Float = 1f,
): PillRadii {
    val bottomLeft = if (connectsToBubbleBelow) SMALL_RADIUS else LARGE_RADIUS
    val bottomRight = if (connectsToBubbleBelow) SMALL_RADIUS else LARGE_RADIUS
    val complete = PillRadii(
        topStart = LARGE_RADIUS,
        topEnd = LARGE_RADIUS,
        bottomStart = bottomLeft,
        bottomEnd = bottomRight,
    )
    val settled = when (position) {
        PillPosition.SINGLE -> complete
        PillPosition.FIRST -> PillRadii(
            topStart = LARGE_RADIUS,
            topEnd = SMALL_RADIUS,
            bottomStart = bottomLeft,
            bottomEnd = SMALL_RADIUS,
        )
        PillPosition.MIDDLE -> PillRadii(
            topStart = SMALL_RADIUS,
            topEnd = SMALL_RADIUS,
            bottomStart = SMALL_RADIUS,
            bottomEnd = SMALL_RADIUS,
        )
        PillPosition.LAST -> PillRadii(
            topStart = SMALL_RADIUS,
            topEnd = LARGE_RADIUS,
            bottomStart = SMALL_RADIUS,
            bottomEnd = bottomRight,
        )
    }
    return complete.lerpTo(settled, segment)
}

private fun getCornerRadii(
    position: PillPosition,
    connectsToBubbleBelow: Boolean,
    segment: Float = 1f,
): RoundedCornerShape = pillRadii(position, connectsToBubbleBelow, segment).toShape()

/** Reserves a shrinking slot so a sibling can slide out from behind the anchor. */
private fun Modifier.siblingFlySlot(fly: Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    // A little past 1 is the soft spring. Negative (tuck overshoot) stays hidden.
    val travel = fly.coerceIn(0f, 1.12f)
    val shown = (placeable.width * travel).roundToInt().coerceAtLeast(0)
    layout(shown, placeable.height) {
        placeable.placeWithLayer(
            x = (-((1f - travel) * placeable.width)).roundToInt(),
            y = 0,
        ) {
            // Opaque almost immediately. The scrim, not a fade, is the shadow.
            alpha = activitySmoothstep(0f, 0.06f, travel)
        }
    }
}

/**
 * Base single pill component.
 */
@Composable
private fun SinglePill(
    onClick: () -> Unit,
    position: PillPosition,
    connectsToBubbleBelow: Boolean,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    isLoading: Boolean = false,
    cornerSegment: Float = 1f,
    shade: Float = 0f,
    contentPadding: PaddingValues = PaddingValues(
        start = PILL_ICON_INSET,
        end = ACTIVITY_HEADER_HORIZONTAL,
    ),
    horizontalSpacing: Dp = HEADER_CONTENT_GAP,
    content: @Composable RowScope.() -> Unit
) {
    val pillColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val pillShape = getCornerRadii(position, connectsToBubbleBelow, cornerSegment)

    val chatAnimationsEnabled = me.rerere.rikkahub.ui.context.LocalChatAnimationsEnabled.current
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val allowMotion = chatAnimationsEnabled && !reduceMotion

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && allowMotion) 0.955f else 1f,
        animationSpec = if (allowMotion) DYNAMIC_ISLAND_PRESS_SPEC else snap(),
        label = "single_pill_press_scale",
    )

    Surface(
        modifier = modifier
            .height(PILL_HEIGHT)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = pillShape,
        color = pillColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        interactionSource = interactionSource,
        onClick = onClick
    ) {
        Box {
            Row(
                modifier = Modifier
                    .height(PILL_HEIGHT)
                    .padding(contentPadding),
                horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                content()
            }
            if (shade > 0.004f) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.52f * shade.coerceIn(0f, 1f)))
                )
            }
        }
    }
}

/**
 * Reasoning pill - expanded with timer.
 */
@Composable
private fun ReasoningPill(
    startTimeMs: Long,
    onClick: () -> Unit,
    position: PillPosition,
    connectsToBubbleBelow: Boolean,
    isLive: Boolean = false
) {
    var elapsedMs by remember { mutableLongStateOf(0L) }
    
    if (isLive) {
        LaunchedEffect(startTimeMs) {
            while (isActive) {
                elapsedMs = System.currentTimeMillis() - startTimeMs
                delay(50)
            }
        }
    }
    
    SinglePill(
        onClick = onClick,
        position = position,
        connectsToBubbleBelow = connectsToBubbleBelow,
        testTag = ActivityType.REASONING.toTestTag(),
        isLoading = isLive
    ) {
        Icon(
            imageVector = Icons.Rounded.Lightbulb,
            contentDescription = null,
            modifier = Modifier.size(PILL_ICON_SIZE),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.activity_timeline_reasoning),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = if (isLive) Modifier.shimmer(true) else Modifier
        )
        Text(
            text = formatDuration(elapsedMs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = if (isLive) Modifier.shimmer(true) else Modifier
        )
    }
}

/**
 * Tool use pill - expanded with tool name.
 */
@Composable
private fun ToolUsePill(
    toolName: String,
    displayName: String,
    onClick: () -> Unit,
    position: PillPosition,
    connectsToBubbleBelow: Boolean,
    isLive: Boolean = false,
    searchUrls: List<String> = emptyList(),
) {
    val type = categorizeToolName(toolName)
    val usesFaviconSlot = type == ActivityType.SEARCH
    
    SinglePill(
        onClick = onClick,
        position = position,
        connectsToBubbleBelow = connectsToBubbleBelow,
        testTag = type.toTestTag(),
        isLoading = isLive,
        contentPadding = if (usesFaviconSlot) {
            PaddingValues(start = PILL_FAVICON_OUTER_INSET, end = ACTIVITY_HEADER_HORIZONTAL)
        } else {
            PaddingValues(start = PILL_ICON_INSET, end = ACTIVITY_HEADER_HORIZONTAL)
        },
        horizontalSpacing = if (usesFaviconSlot) PILL_FAVICON_CONTENT_GAP else HEADER_CONTENT_GAP,
    ) {
        if (usesFaviconSlot) {
            AnimatedSearchFaviconBadge(
                urls = searchUrls,
                ringColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                fallbackIcon = type.getIcon(),
                fallbackIconSize = PILL_ICON_SIZE,
                fallbackTint = MaterialTheme.colorScheme.onSurfaceVariant,
                iconSize = PILL_FAVICON_OUTER_SIZE,
                ringWidth = PILL_FAVICON_RING_WIDTH,
                overlap = PILL_FAVICON_OVERLAP,
                minBadgeWidth = PILL_FAVICON_OUTER_SIZE,
                animate = isLive,
            )
        } else {
            Icon(
                imageVector = type.getIcon(),
                contentDescription = null,
                modifier = Modifier.size(PILL_ICON_SIZE),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = displayName.replace("\n", " ").replace("\r", " "),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = if (isLive) Modifier.shimmer(true) else Modifier
        )
    }
}

/**
 * Expanded activity pill for completed single activity.
 * Shows text like "Reasoned for 3.2s" or "Searched the Web".
 */
@Composable
private fun ExpandedActivityPill(
    item: ActivityItem,
    onClick: () -> Unit,
    position: PillPosition,
    connectsToBubbleBelow: Boolean
) {
    val usesFaviconSlot = item.type == ActivityType.SEARCH && item.searchUrls.isNotEmpty()
    SinglePill(
        onClick = onClick,
        position = position,
        connectsToBubbleBelow = connectsToBubbleBelow,
        testTag = item.type.toTestTag(),
        contentPadding = if (usesFaviconSlot) {
            PaddingValues(start = PILL_FAVICON_OUTER_INSET, end = ACTIVITY_HEADER_HORIZONTAL)
        } else {
            PaddingValues(start = PILL_ICON_INSET, end = ACTIVITY_HEADER_HORIZONTAL)
        },
        horizontalSpacing = if (usesFaviconSlot) PILL_FAVICON_CONTENT_GAP else HEADER_CONTENT_GAP,
    ) {
        if (usesFaviconSlot) {
            StackedFavicons(
                urls = item.searchUrls,
                ringColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                iconSize = PILL_FAVICON_OUTER_SIZE,
                ringWidth = PILL_FAVICON_RING_WIDTH,
                overlap = PILL_FAVICON_OVERLAP,
                fallbackIcon = item.type.getIcon(),
                fallbackIconSize = PILL_ICON_SIZE,
                fallbackTint = MaterialTheme.colorScheme.onSurfaceVariant,
                minBadgeWidth = PILL_FAVICON_OUTER_SIZE,
            )
        } else {
            Icon(
                imageVector = item.type.getIcon(),
                contentDescription = null,
                modifier = Modifier.size(PILL_ICON_SIZE),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        val text = when (item.type) {
            ActivityType.REASONING -> {
                if (item.durationMs != null) {
                    "Reasoned for ${formatDuration(item.durationMs)}"
                } else {
                    "Reasoned"
                }
            }
            ActivityType.OCR -> {
                if (item.count > 1) {
                    stringResource(R.string.activity_pill_ocr_done_count, item.count)
                } else {
                    stringResource(R.string.activity_pill_ocr_done)
                }
            }
            ActivityType.SEARCH -> {
                if (item.count > 1) "Searched Ã—${item.count}" else "Searched the Web"
            }
            ActivityType.MEMORY_RECALL -> {
                if (item.count > 1) stringResource(R.string.activity_pill_memory_recalled_count, item.count)
                else stringResource(R.string.activity_pill_memory_recalled)
            }
            ActivityType.PYTHON -> {
                if (item.count > 1) "Ran Python Ã—${item.count}" else "Ran Python"
            }
            ActivityType.WORKSPACE -> {
                if (item.count > 1) "Used workspace x${item.count}" else "Used workspace"
            }
            ActivityType.SKILL -> {
                if (item.count > 1) "Managed skills x${item.count}" else "Managed skills"
            }
            ActivityType.MCP -> {
                if (item.count > 1) "MCP calls Ã—${item.count}" else "MCP"
            }
            ActivityType.LOADING_MODEL -> {
                "Loading model..."
            }
            ActivityType.TOOL_OTHER -> {
                if (item.count > 1) "Used tools Ã—${item.count}" else "Used tool"
            }
        }
        
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Compact activity pill for multiple activities.
 * Shows just icon + optional count.
 */
@Composable
private fun CompactActivityPill(
    item: ActivityItem,
    onClick: () -> Unit,
    position: PillPosition,
    connectsToBubbleBelow: Boolean,
    modifier: Modifier = Modifier,
    cornerSegment: Float = 1f,
    shade: Float = 0f,
) {
    val usesFaviconSlot = item.type == ActivityType.SEARCH && item.searchUrls.isNotEmpty()
    // Show duration for reasoning only (no counts for tools)
    val text = when (item.type) {
        ActivityType.REASONING -> {
            item.durationMs?.let { formatDuration(it) }
        }
        ActivityType.OCR -> null
        ActivityType.MEMORY_RECALL -> null
        else -> null
    }
    val contentPadding = when {
        usesFaviconSlot -> PaddingValues(horizontal = PILL_FAVICON_OUTER_INSET)
        text != null -> PaddingValues(start = PILL_ICON_INSET, end = ACTIVITY_HEADER_HORIZONTAL)
        else -> PaddingValues(horizontal = PILL_ICON_INSET)
    }
    SinglePill(
        onClick = onClick,
        position = position,
        connectsToBubbleBelow = connectsToBubbleBelow,
        modifier = modifier,
        testTag = item.type.toTestTag(),
        cornerSegment = cornerSegment,
        shade = shade,
        contentPadding = contentPadding,
        horizontalSpacing = if (usesFaviconSlot) PILL_FAVICON_CONTENT_GAP else HEADER_CONTENT_GAP,
    ) {
        if (usesFaviconSlot) {
            StackedFavicons(
                urls = item.searchUrls,
                ringColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                iconSize = PILL_FAVICON_OUTER_SIZE,
                ringWidth = PILL_FAVICON_RING_WIDTH,
                overlap = PILL_FAVICON_OVERLAP,
                fallbackIcon = item.type.getIcon(),
                fallbackIconSize = PILL_ICON_SIZE,
                fallbackTint = MaterialTheme.colorScheme.onSurfaceVariant,
                minBadgeWidth = PILL_FAVICON_OUTER_SIZE,
            )
        } else {
            Icon(
                imageVector = item.type.getIcon(),
                contentDescription = null,
                modifier = Modifier.size(PILL_ICON_SIZE),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        if (text != null) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Format milliseconds to a readable duration string like "2.3s"
 */
private fun formatDuration(ms: Long): String {
    val seconds = ms / 1000.0
    return if (seconds < 10) {
        String.format("%.1fs", seconds)
    } else {
        String.format("%.0fs", seconds)
    }
}

// Keep old ActivityPill for compatibility, but redirect to new implementation
@Composable
fun ActivityPill(
    state: ActivityState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadii: GroupedCornerRadii = GroupedCornerRadii.Default,
) {
    ActivityPillRow(
        state = state,
        onClick = { onClick() },
        modifier = modifier,
        connectsToBubbleBelow = true
    )
}

/**
 * Corner radii for grouped bubbles/pills.
 * Allows different radii on each corner for the "grouped message" look.
 */
data class GroupedCornerRadii(
    val topStart: Dp,
    val topEnd: Dp,
    val bottomStart: Dp,
    val bottomEnd: Dp,
) {
    companion object {
        val Default = GroupedCornerRadii(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = 20.dp,
            bottomEnd = 20.dp
        )
        
        /** For first item in a group (small bottom-left corner) */
        fun first(largeRadius: Dp = 20.dp, smallRadius: Dp = 6.dp) = GroupedCornerRadii(
            topStart = largeRadius,
            topEnd = largeRadius,
            bottomStart = smallRadius,
            bottomEnd = largeRadius
        )
        
        /** For middle item in a group (small top-left and bottom-left corners) */
        fun middle(largeRadius: Dp = 20.dp, smallRadius: Dp = 6.dp) = GroupedCornerRadii(
            topStart = smallRadius,
            topEnd = largeRadius,
            bottomStart = smallRadius,
            bottomEnd = largeRadius
        )
        
        /** For last item in a group (small top-left corner) */
        fun last(largeRadius: Dp = 20.dp, smallRadius: Dp = 6.dp) = GroupedCornerRadii(
            topStart = smallRadius,
            topEnd = largeRadius,
            bottomStart = largeRadius,
            bottomEnd = largeRadius
        )
        
        /** For single item (not grouped) */
        fun single(radius: Dp = 20.dp) = GroupedCornerRadii(
            topStart = radius,
            topEnd = radius,
            bottomStart = radius,
            bottomEnd = radius
        )
    }
}
