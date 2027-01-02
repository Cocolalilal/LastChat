package me.rerere.rikkahub.ui.components.a2ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import java.text.NumberFormat
import java.util.Currency
import me.rerere.rikkahub.data.ai.a2ui.A2UI_MAX_DEPTH
import me.rerere.rikkahub.data.ai.a2ui.A2uiBindScope
import me.rerere.rikkahub.data.ai.a2ui.A2uiComponentNode
import me.rerere.rikkahub.data.ai.a2ui.A2uiDataModel
import me.rerere.rikkahub.data.ai.a2ui.A2uiSurfaceSource
import me.rerere.rikkahub.data.ai.a2ui.A2uiSurfaceState
import me.rerere.rikkahub.data.ai.a2ui.booleanOrNull
import me.rerere.rikkahub.data.ai.a2ui.doubleOrNull
import me.rerere.rikkahub.data.ai.a2ui.intOrNull
import me.rerere.rikkahub.data.ai.a2ui.isSafeA2uiUrl
import me.rerere.rikkahub.data.ai.a2ui.stringOrNull
import me.rerere.rikkahub.ui.components.richtext.HighlightCodeBlock
import me.rerere.rikkahub.ui.components.richtext.MarkdownBlock
import me.rerere.rikkahub.ui.components.richtext.ZoomableAsyncImage
import me.rerere.rikkahub.ui.components.ui.HapticSwitch
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.modifier.lastChatDialogContainerColor
import me.rerere.rikkahub.ui.motion.ExpandableContent
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy
import me.rerere.rikkahub.ui.theme.AppShapes
import me.rerere.rikkahub.ui.theme.LocalExtendColors
import me.rerere.rikkahub.ui.theme.LocalOpticalFrame
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val streamingRevealTypes = setOf(
    "Card", "MetricCard", "ShowcaseCard", "PhotoCollage", "Image", "DataTable",
    "Chart", "ProgressRing", "ProgressBar", "Callout", "Timeline", "Accordion",
    "Checklist", "Button", "ChoicePicker", "Slider", "Text", "Markdown", "Badge",
    "CodeBlock", "Divider", "Tabs", "Carousel", "ChipGroup", "SegmentedToggle",
    "Rating", "Stepper", "CheckBox", "Switch", "TextField", "DateTimeInput",
)

/**
 * Smooth GPU-accelerated spring entrance for shapes that first mount while the AI is
 * actively streaming a generative UI block. History messages (`isStreaming == false`)
 * skip animation completely so scrolling stays instant at 120fps.
 */
@Composable
private fun Modifier.a2uiStreamingReveal(isStreaming: Boolean): Modifier {
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val shouldAnimate = remember { isStreaming && !reduceMotion }
    if (!shouldAnimate) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.74f, stiffness = 360f),
        )
    }
    return this.graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        val scale = 0.94f + 0.06f * p
        scaleX = scale
        scaleY = scale
        translationY = (1f - p) * 12.dp.toPx()
    }
}

/**
 * Expressive spring bounds morphing for dynamic containers whose children stream in or
 * respond to live edits (respects system Reduce Motion).
 */
@Composable
private fun Modifier.a2uiMorphSize(): Modifier {
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    if (reduceMotion) return this
    return this.animateContentSize(
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 340f),
    )
}

/**
 * Recursive A2UI v1.0 + LastChat Expressive + Tier 3 WebCanvas component dispatcher.
 */
@Composable
internal fun A2uiNodeRenderer(
    nodeId: String,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    depth: Int,
    visited: Set<String>,
    modifier: Modifier = Modifier,
) {
    if (depth > A2UI_MAX_DEPTH || nodeId in visited) return
    val node = ctx.surface.components[nodeId] ?: return
    if (!A2uiDataModel.isVisible(node.visibleIf, ctx.dataModel, bindScope)) return

    val nextVisited = visited + nodeId
    val nodeMod = if (node.type in streamingRevealTypes) {
        modifier.a2uiStreamingReveal(ctx.isStreaming)
    } else {
        modifier
    }

    when (node.type) {
        // ── Tier 1: A2UI v1.0 Basic Catalog ─────────────────────────────────
        "Column" -> A2uiColumn(node, ctx, bindScope, depth, nextVisited, nodeMod)
        "Row" -> A2uiRow(node, ctx, bindScope, depth, nextVisited, nodeMod)
        "List" -> A2uiList(node, ctx, bindScope, depth, nextVisited, nodeMod)
        "Card" -> A2uiCard(node, ctx, bindScope, depth, nextVisited, nodeMod)
        "Tabs" -> A2uiTabs(node, ctx, bindScope, depth, nextVisited, nodeMod)
        "Modal" -> A2uiModalTrigger(node, ctx, bindScope, depth, nextVisited, nodeMod)
        "Divider" -> A2uiDivider(node, ctx, bindScope, nodeMod)
        "Text" -> A2uiText(node, ctx, bindScope, nodeMod)
        "Image" -> A2uiImage(node, ctx, bindScope, nodeMod)
        "Icon" -> A2uiIcon(node, ctx, bindScope, nodeMod)
        "Video" -> A2uiMediaCard(node, ctx, bindScope, isVideo = true, modifier = nodeMod)
        "AudioPlayer" -> A2uiMediaCard(node, ctx, bindScope, isVideo = false, modifier = nodeMod)
        "Button" -> A2uiButton(node, ctx, bindScope, nodeMod)
        "TextField" -> A2uiTextField(node, ctx, bindScope, nodeMod)
        "CheckBox" -> A2uiCheckBoxRow(node, ctx, bindScope, asSwitch = false, modifier = nodeMod)
        "Switch" -> A2uiCheckBoxRow(node, ctx, bindScope, asSwitch = true, modifier = nodeMod)
        "ChoicePicker" -> A2uiChoicePicker(node, ctx, bindScope, nodeMod)
        "Slider" -> A2uiSlider(node, ctx, bindScope, nodeMod)
        "DateTimeInput" -> A2uiDateTimeInput(node, ctx, bindScope, nodeMod)

        // ── Tier 2: LastChat Expressive Catalog ─────────────────────────────
        "BentoGrid" -> A2uiBentoGrid(node, ctx, bindScope, depth, nextVisited, nodeMod)
        "MetricCard" -> A2uiMetricCard(node, ctx, bindScope, nodeMod)
        "Chart" -> A2uiChartNode(node, ctx, bindScope, nodeMod)
        "ProgressRing" -> A2uiProgressRingNode(node, ctx, bindScope, nodeMod)
        "ProgressBar" -> A2uiProgressBarNode(node, ctx, bindScope, nodeMod)
        "Timeline" -> A2uiTimelineNode(node, ctx, bindScope, nodeMod)
        "Badge" -> A2uiBadgeNode(node, ctx, bindScope, nodeMod)
        "ChipGroup" -> A2uiChipGroupNode(node, ctx, bindScope, nodeMod)
        "Accordion" -> A2uiAccordionNode(node, ctx, bindScope, depth, nextVisited, nodeMod)
        "DataTable" -> A2uiDataTableNode(node, ctx, bindScope, nodeMod)
        "Markdown" -> A2uiMarkdownNode(node, ctx, bindScope, nodeMod)
        "CodeBlock" -> A2uiCodeBlockNode(node, ctx, bindScope, nodeMod)
        "Carousel" -> A2uiCarouselNode(node, ctx, bindScope, depth, nextVisited, nodeMod)
        "Callout" -> A2uiCalloutNode(node, ctx, bindScope, nodeMod)
        "SegmentedToggle" -> A2uiSegmentedToggleNode(node, ctx, bindScope, nodeMod)
        "Rating" -> A2uiRatingNode(node, ctx, bindScope, nodeMod)
        "Stepper" -> A2uiStepperNode(node, ctx, bindScope, nodeMod)
        "Checklist" -> A2uiChecklistNode(node, ctx, bindScope, nodeMod)
        "PhotoCollage" -> A2uiPhotoCollageNode(node, ctx, bindScope, nodeMod)
        "ShowcaseCard" -> A2uiShowcaseCardNode(node, ctx, bindScope, nodeMod)
        "SourceCard" -> A2uiSourceCardNode(node, ctx, bindScope, nodeMod)

        // ── Tier 3: Sandboxed WebCanvas & MCP Apps ──────────────────────────
        "WebCanvas" -> A2uiWebCanvasNode(node, ctx, bindScope, isMcpApp = false, modifier = nodeMod)
        "McpApp" -> A2uiWebCanvasNode(node, ctx, bindScope, isMcpApp = true, modifier = nodeMod)

        // Graceful fallback for unknown component types (renders children if container)
        else -> {
            if (node.children.isNotEmpty()) {
                Column(modifier = nodeMod.fillMaxWidth().a2uiMorphSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    node.children.forEach { childId ->
                        key(childId) {
                            A2uiNodeRenderer(childId, ctx, bindScope, depth + 1, nextVisited)
                        }
                    }
                }
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// TIER 1 — A2UI v1.0 BASIC CATALOG (LASTCHAT STYLED)
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun A2uiColumn(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    depth: Int,
    visited: Set<String>,
    modifier: Modifier,
) {
    val gap = (node.props.intOrNull("gap") ?: node.props.intOrNull("spacing") ?: 10).coerceIn(0, 32).dp
    val pad = (node.props.intOrNull("padding") ?: 0).coerceIn(0, 24).dp
    val alignment = when (node.props.stringOrNull("alignment")?.lowercase()) {
        "center" -> Alignment.CenterHorizontally
        "end" -> Alignment.End
        else -> Alignment.Start
    }
    Column(
        modifier = modifier.fillMaxWidth().a2uiMorphSize().padding(pad),
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalAlignment = alignment,
    ) {
        RenderChildrenOrTemplate(node, ctx, bindScope, depth, visited)
    }
}

/** Indicates a card is being laid out in a narrow 2-up column on a phone screen. */
private val LocalA2uiCompactColumn = compositionLocalOf { false }

private enum class A2uiImageStatus { Loading, Loaded, Failed }

/**
 * Returns true when a node carries dense multi-line prose, spec bullets, or nested structured
 * blocks that become cramped and unreadable if squeezed into a ~160dp half-screen phone column.
 * Compact cards (e.g. photo + title + short subtitle) return false so they stay cleanly 2-up.
 */
private fun isDenseCardNode(
    nodeId: String,
    surface: A2uiSurfaceState,
    dataModel: JsonObject,
    bindScope: A2uiBindScope,
    depth: Int = 0,
): Boolean {
    if (depth > 4) return false
    val node = surface.components[nodeId] ?: return false
    return when (node.type) {
        "ShowcaseCard" -> {
            val layout = node.props.stringOrNull("layout")?.lowercase() ?: "vertical"
            if (layout == "horizontal") return true
            val bullets = A2uiDataModel.resolveStringList(node.props["bullets"] ?: node.props["specs"], dataModel, bindScope)
            val bulletsTitle = A2uiDataModel.resolveString(node.props["bulletsTitle"] ?: node.props["bullets_title"], dataModel, bindScope)
            val description = A2uiDataModel.resolveString(node.props["description"], dataModel, bindScope)
            bullets.isNotEmpty() || bulletsTitle.isNotBlank() || description.length > 72
        }
        "DataTable", "Checklist", "Markdown", "CodeBlock", "Chart", "ComparisonBar", "Timeline", "Accordion" -> true
        "Card", "Column" -> {
            if (node.children.size >= 4) return true
            node.children.any { childId ->
                val child = surface.components[childId] ?: return@any false
                when (child.type) {
                    "Text" -> A2uiDataModel.resolveString(child.props["text"], dataModel, bindScope).length > 85
                    "List", "DataTable", "Checklist", "Markdown", "ShowcaseCard" -> true
                    else -> isDenseCardNode(childId, surface, dataModel, bindScope, depth + 1)
                }
            }
        }
        else -> false
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun A2uiRow(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    depth: Int,
    visited: Set<String>,
    modifier: Modifier,
) {
    val editorialBlockTypes = setOf("Card", "MetricCard", "ProgressRing", "ShowcaseCard", "Column", "Image", "PhotoCollage")
    val hasEditorialBlocks = node.children.any { ctx.surface.components[it]?.type in editorialBlockTypes }
    val defaultGap = if (hasEditorialBlocks && node.children.size in 2..3) 12 else 8
    val gap = (node.props.intOrNull("gap") ?: node.props.intOrNull("spacing") ?: defaultGap).coerceIn(0, 24).dp
    val wrap = node.props.booleanOrNull("wrap") ?: false
    val distribution = node.props.stringOrNull("distribution")?.lowercase()
    val horizontalArrangement = when (distribution) {
        "spacebetween", "space_between" -> Arrangement.SpaceBetween
        "spacearound", "space_around" -> Arrangement.SpaceAround
        "center" -> Arrangement.Center
        "end" -> Arrangement.End
        else -> Arrangement.spacedBy(gap)
    }
    val explicitAlign = node.props.stringOrNull("alignment")?.lowercase()
    val verticalAlignment = when (explicitAlign) {
        "top", "start" -> Alignment.Top
        "bottom", "end" -> Alignment.Bottom
        "center" -> Alignment.CenterVertically
        else -> if (hasEditorialBlocks) Alignment.Top else Alignment.CenterVertically
    }
    val isNarrowScreen = LocalConfiguration.current.screenWidthDp < 560
    val hasDenseCards = remember(node.children, ctx.surface.components, ctx.dataModel, bindScope) {
        node.children.size >= 2 && node.children.any { isDenseCardNode(it, ctx.surface, ctx.dataModel, bindScope) }
    }
    val allMetricTiles = remember(node.children, ctx.surface.components) {
        node.children.size >= 3 && node.children.all {
            ctx.surface.components[it]?.type in setOf("MetricCard", "ProgressRing")
        }
    }
    val allEditorialCards = remember(node.children, ctx.surface.components) {
        node.children.size >= 3 && node.children.all {
            ctx.surface.components[it]?.type in setOf("ShowcaseCard", "Card", "Image", "PhotoCollage")
        }
    }
    val filledTileTypes = setOf("MetricCard", "ProgressRing", "Card")

    if (wrap) {
        FlowRow(
            modifier = modifier.fillMaxWidth().a2uiMorphSize(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            node.children.forEach { childId ->
                key(childId) {
                    A2uiNodeRenderer(childId, ctx, bindScope, depth + 1, visited)
                }
            }
        }
    } else if (isNarrowScreen && hasDenseCards) {
        // Dense comparison cards stack cleanly at full width on phones so prose, titles, and
        // bullet lists never get squeezed into cramped ~160dp slivers.
        val scheme = MaterialTheme.colorScheme
        Column(
            modifier = modifier.fillMaxWidth().a2uiMorphSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            node.children.forEachIndexed { idx, childId ->
                key(childId) {
                    A2uiNodeRenderer(childId, ctx, bindScope, depth + 1, visited)
                    val isBorderlessItem = ctx.surface.components[childId]?.type == "ShowcaseCard"
                    if (isBorderlessItem && idx < node.children.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = scheme.outlineVariant.copy(alpha = 0.24f),
                        )
                    }
                }
            }
        }
    } else if (isNarrowScreen && allMetricTiles) {
        // 3+ metric tiles reflow into a clean 2-column equalized bento grid on phones
        // (e.g. 2 equal-height tiles on row 1 + 1 full-width summary tile on row 2) instead
        // of squeezing 3 metric cards into skinny ~90dp slivers.
        val tileGap = 8.dp
        val tileRows = remember(node.children) { node.children.chunked(2) }
        Column(
            modifier = modifier.fillMaxWidth().a2uiMorphSize(),
            verticalArrangement = Arrangement.spacedBy(tileGap),
        ) {
            tileRows.forEach { rowChildren ->
                if (rowChildren.size == 1) {
                    key(rowChildren[0]) {
                        A2uiNodeRenderer(rowChildren[0], ctx, bindScope, depth + 1, visited)
                    }
                } else {
                    CompositionLocalProvider(LocalA2uiCompactColumn provides true) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(tileGap),
                            verticalAlignment = Alignment.Top,
                        ) {
                            rowChildren.forEach { childId ->
                                key(childId) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    ) {
                                        A2uiNodeRenderer(
                                            childId,
                                            ctx,
                                            bindScope,
                                            depth + 1,
                                            visited,
                                            modifier = Modifier.fillMaxHeight(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else if (isNarrowScreen && allEditorialCards) {
        // 3+ compact editorial cards scroll smoothly at a comfortable card width instead of
        // crushing into 100dp slivers.
        CompositionLocalProvider(LocalA2uiCompactColumn provides true) {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .a2uiMorphSize()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = verticalAlignment,
            ) {
                node.children.forEach { childId ->
                    key(childId) {
                        Box(modifier = Modifier.width(176.dp)) {
                            A2uiNodeRenderer(childId, ctx, bindScope, depth + 1, visited)
                        }
                    }
                }
            }
        }
    } else {
        val equalWeightTypes = editorialBlockTypes + "Button"
        val hasWeights = node.children.any { (ctx.surface.components[it]?.weight ?: 0f) > 0f }
        val isCompactTwoUp = isNarrowScreen && node.children.size >= 2 && hasEditorialBlocks
        val equalizeRowHeight = node.children.size > 1 && node.children.all {
            ctx.surface.components[it]?.type in filledTileTypes
        }
        CompositionLocalProvider(LocalA2uiCompactColumn provides isCompactTwoUp) {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .a2uiMorphSize()
                    .then(if (equalizeRowHeight) Modifier.height(IntrinsicSize.Max) else Modifier),
                horizontalArrangement = horizontalArrangement,
                verticalAlignment = verticalAlignment,
            ) {
                node.children.forEach { childId ->
                    key(childId) {
                        val childWeight = ctx.surface.components[childId]?.weight
                        val childMod = when {
                            childWeight != null && childWeight > 0f -> Modifier.weight(childWeight)
                            !hasWeights && distribution == null && node.children.size in 2..3 &&
                                ctx.surface.components[childId]?.type in equalWeightTypes ->
                                Modifier.weight(1f)
                            else -> Modifier
                        }.then(if (equalizeRowHeight) Modifier.fillMaxHeight() else Modifier)
                        Box(modifier = childMod) {
                            A2uiNodeRenderer(
                                childId,
                                ctx,
                                bindScope,
                                depth + 1,
                                visited,
                                modifier = if (equalizeRowHeight) Modifier.fillMaxHeight() else Modifier,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun A2uiList(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    depth: Int,
    visited: Set<String>,
    modifier: Modifier,
) {
    val direction = node.props.stringOrNull("direction")?.lowercase() ?: "vertical"
    val gap = (node.props.intOrNull("gap") ?: 8).coerceIn(0, 24).dp
    if (direction == "horizontal") {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .a2uiMorphSize()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            RenderChildrenOrTemplate(node, ctx, bindScope, depth, visited, itemModifier = Modifier.widthIn(min = 160.dp, max = 260.dp))
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth().a2uiMorphSize(),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            RenderChildrenOrTemplate(node, ctx, bindScope, depth, visited)
        }
    }
}

@Composable
private fun RenderChildrenOrTemplate(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    depth: Int,
    visited: Set<String>,
    itemModifier: Modifier = Modifier,
) {
    val template = node.template
    if (template != null) {
        val listElement = A2uiDataModel.getAtPointer(ctx.dataModel, template.dataBinding, bindScope)
        when (listElement) {
            is JsonArray -> {
                listElement.forEachIndexed { idx, _ ->
                    val itemPath = "${template.dataBinding.trimEnd('/')}/$idx"
                    key(itemPath) {
                        A2uiNodeRenderer(
                            nodeId = template.componentId,
                            ctx = ctx,
                            bindScope = A2uiBindScope(itemBasePath = itemPath, itemIndex = idx),
                            depth = depth + 1,
                            visited = visited,
                            modifier = itemModifier,
                        )
                    }
                }
            }
            is JsonObject -> {
                listElement.keys.forEachIndexed { idx, key ->
                    val itemPath = "${template.dataBinding.trimEnd('/')}/$key"
                    key(itemPath) {
                        A2uiNodeRenderer(
                            nodeId = template.componentId,
                            ctx = ctx,
                            bindScope = A2uiBindScope(itemBasePath = itemPath, itemIndex = idx),
                            depth = depth + 1,
                            visited = visited,
                            modifier = itemModifier,
                        )
                    }
                }
            }
            else -> Unit
        }
    } else {
        node.children.forEach { childId ->
            key(childId) {
                A2uiNodeRenderer(childId, ctx, bindScope, depth + 1, visited, modifier = itemModifier)
            }
        }
    }
}

@Composable
private fun A2uiCard(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    depth: Int,
    visited: Set<String>,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val variant = node.props.stringOrNull("variant")?.lowercase() ?: "filled"
    val tone = node.props.stringOrNull("tone")
    val toneColors = rememberA2uiToneColors(tone)
    val padding = (node.props.intOrNull("padding") ?: 12).coerceIn(6, 20).dp
    val action = node.props["action"]

    val cardRadius = concentricChildRadius(fallback = 16.dp)
    val containerColor = when {
        tone != null -> toneColors.container
        variant == "accent" -> scheme.primary.copy(alpha = 0.12f)
        variant == "tonal" -> scheme.secondaryContainer.copy(alpha = 0.45f)
        variant == "outlined" -> Color.Transparent
        variant == "elevated" -> scheme.surfaceContainerHigh
        else -> scheme.surfaceContainer
    }
    val border = when {
        tone != null -> BorderStroke(0.5.dp, toneColors.border)
        variant == "accent" -> lastChatSelectedBorder(scheme)
        variant == "outlined" -> lastChatHairlineBorder(scheme, alpha = 0.34f)
        else -> lastChatWhisperBorder(scheme)
    }

    val interaction = remember { MutableInteractionSource() }
    val clickMod = if (action != null) {
        Modifier
            .lastChatPressScale(interaction, pressedScale = 0.97f)
            .clickable(interactionSource = interaction, indication = null) {
                ctx.onAction(action, bindScope)
            }
    } else {
        Modifier
    }

    Surface(
        shape = RoundedCornerShape(cardRadius),
        color = containerColor,
        border = border,
        modifier = modifier.fillMaxWidth().then(clickMod),
    ) {
        CompositionLocalProvider(
            LocalOpticalFrame provides opticalChildFrame(cardRadius, padding),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(padding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val cardTitle = A2uiDataModel.resolveString(node.props["title"], ctx.dataModel, bindScope)
                val cardSubtitle = A2uiDataModel.resolveString(node.props["subtitle"], ctx.dataModel, bindScope)
                if (cardTitle.isNotBlank()) {
                    Text(
                        text = cardTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (tone != null) toneColors.content else scheme.onSurface,
                    )
                }
                if (cardSubtitle.isNotBlank()) {
                    Text(
                        text = cardSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                RenderChildrenOrTemplate(node, ctx, bindScope, depth, visited)
            }
        }
    }
}

@Composable
private fun A2uiTabs(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    depth: Int,
    visited: Set<String>,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val tabsArray = (node.props["tabs"] as? JsonArray) ?: (node.props["tabItems"] as? JsonArray) ?: return
    val tabs = tabsArray.mapNotNull { it as? JsonObject }
    if (tabs.isEmpty()) return

    var selectedIdx by remember(node.id, tabs.size) { mutableIntStateOf(0) }
    val safeIdx = selectedIdx.coerceIn(0, tabs.lastIndex)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Expressive LastChat pill tab bar
        Surface(
            shape = AppShapes.ButtonPill,
            color = scheme.surfaceContainer,
            border = lastChatWhisperBorder(scheme),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tabs.forEachIndexed { idx, tab ->
                    val label = A2uiDataModel.resolveString(tab["title"] ?: tab["label"], ctx.dataModel, bindScope, fallback = "Tab ${idx + 1}")
                    val iconName = tab.stringOrNull("icon")
                    val selected = idx == safeIdx
                    val bg by animateColorAsState(
                        targetValue = if (selected) scheme.primary.copy(alpha = 0.16f) else Color.Transparent,
                        label = "a2ui_tab_bg",
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) scheme.primary else scheme.onSurfaceVariant,
                        label = "a2ui_tab_fg",
                    )
                    val interaction = remember { MutableInteractionSource() }

                    Surface(
                        shape = AppShapes.ButtonPill,
                        color = bg,
                        border = if (selected) lastChatSelectedBorder(scheme) else null,
                        modifier = Modifier
                            .lastChatPressScale(interaction, pressedScale = 0.95f)
                            .clickable(interactionSource = interaction, indication = null) {
                                if (selectedIdx != idx) {
                                    haptics.perform(HapticPattern.Selection)
                                    selectedIdx = idx
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (!iconName.isNullOrBlank()) {
                                Icon(
                                    imageVector = resolveA2uiIcon(iconName),
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = fg,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        val activeTab = tabs[safeIdx]
        val childId = activeTab.stringOrNull("child")
        if (!childId.isNullOrBlank()) {
            AnimatedContent(
                targetState = childId,
                transitionSpec = {
                    if (reduceMotion) fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                    else fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                },
                label = "a2ui_tab_content",
            ) { targetChildId ->
                A2uiNodeRenderer(targetChildId, ctx, bindScope, depth + 1, visited)
            }
        }
    }
}

@Composable
private fun A2uiModalTrigger(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    depth: Int,
    visited: Set<String>,
    modifier: Modifier,
) {
    val contentChildId = node.props.stringOrNull("contentChild") ?: node.children.firstOrNull() ?: return
    val modalTitle = A2uiDataModel.resolveString(node.props["title"], ctx.dataModel, bindScope).takeIf { it.isNotBlank() }
    val entryPointId = node.props.stringOrNull("entryPointChild") ?: node.props.stringOrNull("triggerChild")

    if (!entryPointId.isNullOrBlank()) {
        Box(
            modifier = modifier.clickable {
                ctx.onOpenModal(A2uiModalRequest(modalTitle, contentChildId, bindScope))
            }
        ) {
            A2uiNodeRenderer(entryPointId, ctx, bindScope, depth + 1, visited)
        }
    } else {
        val label = A2uiDataModel.resolveString(
            node.props["triggerLabel"] ?: node.props["label"],
            ctx.dataModel,
            bindScope,
            fallback = modalTitle ?: "View details",
        )
        FilledTonalButton(
            onClick = { ctx.onOpenModal(A2uiModalRequest(modalTitle, contentChildId, bindScope)) },
            shape = AppShapes.ButtonRounded,
            modifier = modifier,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun A2uiDivider(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val label = A2uiDataModel.resolveString(node.props["label"], ctx.dataModel, bindScope)
    if (label.isBlank()) {
        HorizontalDivider(
            modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
            color = scheme.outlineVariant.copy(alpha = 0.55f),
        )
    } else {
        Row(
            modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = scheme.outlineVariant.copy(alpha = 0.5f))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = scheme.outlineVariant.copy(alpha = 0.5f))
        }
    }
}

@Composable
private fun A2uiText(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val text = A2uiDataModel.resolveString(
        node.props["text"] ?: node.props["value"] ?: node.props["label"],
        ctx.dataModel,
        bindScope,
    )
    if (text.isBlank()) return

    val hint = (node.props.stringOrNull("usageHint") ?: node.props.stringOrNull("variant") ?: "body").lowercase()
    val tone = node.props.stringOrNull("tone")
    val toneColors = rememberA2uiToneColors(tone)
    val baseStyle = when (hint) {
        "h1", "display" -> MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
        "h2", "headline" -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
        "h3", "title" -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
        "h4", "subtitle" -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
        "caption" -> MaterialTheme.typography.bodySmall
        "label" -> MaterialTheme.typography.labelMedium
        "mono", "code" -> MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
        else -> MaterialTheme.typography.bodyMedium
    }
    val textColor = when {
        tone != null -> toneColors.content
        hint == "caption" -> scheme.onSurfaceVariant
        else -> scheme.onSurface
    }
    val align = when (node.props.stringOrNull("align")?.lowercase()) {
        "center" -> TextAlign.Center
        "end", "right" -> TextAlign.End
        else -> TextAlign.Start
    }
    val maxLines = node.props.intOrNull("maxLines") ?: Int.MAX_VALUE

    Text(
        text = text,
        style = baseStyle,
        color = textColor,
        textAlign = align,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * Aspect-aware image wrapper for Generative UI cards & thumbnails:
 * - Tall portraits / full-body character renders (`imgRatio < 0.80`) or ultra-wide banners (`> 2.2`)
 *   automatically use [ContentScale.Fit] inside a calm `surfaceContainer` frame so heads/limbs/logos
 *   are never sliced off.
 * - Moderate portrait photos (`0.80..0.98`) crop with [Alignment.TopCenter] to preserve faces.
 * - Square/landscape photos crop edge-to-edge cleanly.
 * - Honors explicit `scaleOverride` (`"fit"` / `"contain"` / `"crop"` / `"cover"`).
 */
@Composable
private fun A2uiSmartImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    scaleOverride: String? = null,
    preferFitWhileLoading: Boolean = false,
    allowFitForPortraits: Boolean = true,
    fitPaddingDp: Int = 4,
    onStatusChange: ((A2uiImageStatus) -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    var resolvedRatio by remember(url) { mutableStateOf<Float?>(null) }
    var status by remember(url) { mutableStateOf(A2uiImageStatus.Loading) }
    val normalizedOverride = scaleOverride?.trim()?.lowercase()

    val useFit = when (normalizedOverride) {
        "fit", "contain", "inside" -> true
        "crop", "cover", "fill" -> false
        else -> {
            val r = resolvedRatio
            when {
                r == null -> preferFitWhileLoading
                allowFitForPortraits && (r < 0.80f || r > 2.2f) -> true
                else -> false
            }
        }
    }
    val alignment = when {
        useFit -> Alignment.Center
        (resolvedRatio ?: 1f) < 0.98f -> Alignment.TopCenter
        else -> Alignment.Center
    }

    val containerBg = when {
        status == A2uiImageStatus.Loading -> scheme.surfaceContainerLow.copy(alpha = 0.6f)
        useFit -> scheme.surfaceContainer.copy(alpha = 0.65f)
        else -> Color.Transparent
    }

    Box(
        modifier = modifier.then(
            if (containerBg != Color.Transparent) Modifier.background(containerBg)
            else Modifier
        ),
        contentAlignment = Alignment.Center,
    ) {
        ZoomableAsyncImage(
            model = url,
            contentDescription = contentDescription,
            alignment = alignment,
            contentScale = if (useFit) ContentScale.Fit else ContentScale.Crop,
            onSizeResolved = { size ->
                if (size.width > 0f && size.height > 0f) {
                    resolvedRatio = size.width / size.height
                }
            },
            onSuccess = {
                status = A2uiImageStatus.Loaded
                onStatusChange?.invoke(A2uiImageStatus.Loaded)
            },
            onError = {
                status = A2uiImageStatus.Failed
                onStatusChange?.invoke(A2uiImageStatus.Failed)
            },
            modifier = Modifier
                .matchParentSize()
                .then(if (useFit && fitPaddingDp > 0) Modifier.padding(fitPaddingDp.dp) else Modifier),
        )
    }
}

/**
 * Clean editorial body text that displays up to [collapsedMaxLines] naturally and only shows a
 * discreet `"Show more"` / `"Show less"` inline toggle when the text genuinely overflows.
 */
@Composable
private fun A2uiExpandableText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    collapsedMaxLines: Int = 4,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    var expanded by remember(text) { mutableStateOf(false) }
    var hasOverflow by remember(text) { mutableStateOf(false) }

    Column(
        modifier = modifier.then(
            if (reduceMotion) Modifier
            else Modifier.animateContentSize(animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f))
        ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = text,
            style = style,
            color = color,
            maxLines = if (expanded) Int.MAX_VALUE else collapsedMaxLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                if (!expanded) {
                    hasOverflow = result.hasVisualOverflow
                }
            },
        )
        if (hasOverflow || expanded) {
            Text(
                text = if (expanded) "Show less" else "Show more",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = scheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        haptics.perform(HapticPattern.Pop)
                        expanded = !expanded
                    }
                    .padding(vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun A2uiImage(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val url = A2uiDataModel.resolveString(node.props["url"] ?: node.props["src"], ctx.dataModel, bindScope)
    if (!isSafeA2uiUrl(url, allowDataImage = true)) return
    var imageStatus by remember(url) { mutableStateOf(A2uiImageStatus.Loading) }
    if (imageStatus == A2uiImageStatus.Failed) return

    val caption = A2uiDataModel.resolveString(node.props["caption"] ?: node.props["alt"], ctx.dataModel, bindScope)
    val aspect = node.props.doubleOrNull("aspectRatio")?.toFloat()?.coerceIn(0.5f, 3f)
    val imageScale = node.props.stringOrNull("imageScale") ?: node.props.stringOrNull("fit")
    val radius = concentricChildRadius(fallback = 14.dp)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        A2uiSmartImage(
            url = url,
            contentDescription = caption.ifBlank { null },
            scaleOverride = imageScale,
            preferFitWhileLoading = false,
            allowFitForPortraits = true,
            fitPaddingDp = 0,
            onStatusChange = { imageStatus = it },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (aspect != null) Modifier.aspectRatio(aspect) else Modifier.height(220.dp))
                .clip(RoundedCornerShape(radius)),
        )
        if (caption.isNotBlank() && imageStatus == A2uiImageStatus.Loaded) {
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun A2uiIcon(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val name = A2uiDataModel.resolveString(node.props["name"] ?: node.props["icon"], ctx.dataModel, bindScope)
    val tone = node.props.stringOrNull("tone") ?: "primary"
    val toneColors = rememberA2uiToneColors(tone)
    val badged = node.props.booleanOrNull("badged") ?: false
    val sizeDp = (node.props.intOrNull("size") ?: 20).coerceIn(14, 40).dp

    if (badged) {
        Box(
            modifier = modifier
                .size(sizeDp + 14.dp)
                .clip(AppShapes.Chip)
                .background(toneColors.container),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = resolveA2uiIcon(name),
                contentDescription = null,
                tint = toneColors.accent,
                modifier = Modifier.size(sizeDp),
            )
        }
    } else {
        Icon(
            imageVector = resolveA2uiIcon(name),
            contentDescription = null,
            tint = toneColors.accent,
            modifier = modifier.size(sizeDp),
        )
    }
}

@Composable
private fun A2uiMediaCard(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    isVideo: Boolean,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()
    val url = A2uiDataModel.resolveString(node.props["url"] ?: node.props["src"], ctx.dataModel, bindScope)
    val title = A2uiDataModel.resolveString(
        node.props["title"] ?: node.props["description"],
        ctx.dataModel,
        bindScope,
        fallback = if (isVideo) "Video" else "Audio Clip",
    )
    val radius = concentricChildRadius(fallback = 16.dp)
    val interaction = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(radius),
        color = scheme.surfaceContainer,
        border = lastChatWhisperBorder(scheme),
        modifier = modifier
            .fillMaxWidth()
            .lastChatPressScale(interaction, pressedScale = 0.97f)
            .clickable(interactionSource = interaction, indication = null) {
                if (isSafeA2uiUrl(url)) {
                    haptics.perform(HapticPattern.Pop)
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            },
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(scheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = scheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (url.isNotBlank()) {
                    Text(
                        text = url,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun A2uiButton(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()
    val childText = node.children.firstOrNull()?.let { cid ->
        ctx.surface.components[cid]?.props?.get("text")
    }
    val label = A2uiDataModel.resolveString(
        node.props["label"] ?: node.props["text"] ?: childText,
        ctx.dataModel,
        bindScope,
        fallback = "Action",
    )
    val iconName = node.props.stringOrNull("icon")
    val variant = (node.props.stringOrNull("variant") ?: if (node.props.booleanOrNull("primary") == true) "primary" else "tonal").lowercase()
    val fullWidth = node.props.booleanOrNull("fullWidth") ?: node.props.booleanOrNull("full_width") ?: false
    val action = node.props["action"]

    val actionObj = action as? JsonObject
    val actionType = actionObj?.stringOrNull("type")?.lowercase()
    val busyKey = when (actionType) {
        "mcp_tool" -> {
            val server = actionObj.stringOrNull("serverId") ?: when (val s = ctx.surface.source) {
                is A2uiSurfaceSource.McpA2ui -> s.serverId
                is A2uiSurfaceSource.McpApp -> s.serverId
                else -> ""
            }
            val tool = actionObj.stringOrNull("toolName") ?: actionObj.stringOrNull("name").orEmpty()
            "$server:$tool"
        }
        "ai_turn", "ask_ai" -> {
            val actionName = actionObj.stringOrNull("name").orEmpty()
            val targetPath = actionObj.stringOrNull("targetPath")
            "ai_turn:${actionName.ifBlank { targetPath ?: "default" }}"
        }
        else -> null
    }
    val isBusy = busyKey != null && ctx.busyActionKey == busyKey

    val interaction = remember { MutableInteractionSource() }
    val btnShape = if (fullWidth || variant == "primary" || variant == "filled") AppShapes.ButtonPill else AppShapes.ButtonRounded
    val btnMod = modifier
        .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
        .lastChatPressScale(interaction, pressedScale = 0.96f)
    val onClick: () -> Unit = {
        if (!isBusy && action != null) {
            ctx.onAction(action, bindScope)
        } else {
            haptics.perform(HapticPattern.Pop)
        }
    }

    val content: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                )
            } else if (!iconName.isNullOrBlank()) {
                Icon(
                    imageVector = resolveA2uiIcon(iconName),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    val pad = if (fullWidth) PaddingValues(horizontal = 20.dp, vertical = 13.dp) else PaddingValues(horizontal = 16.dp, vertical = 10.dp)

    when (variant) {
        "primary", "filled" -> Button(
            onClick = onClick,
            shape = btnShape,
            interactionSource = interaction,
            contentPadding = pad,
            modifier = btnMod,
        ) { content() }

        "destructive", "danger" -> Button(
            onClick = onClick,
            shape = btnShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.errorContainer,
                contentColor = scheme.onErrorContainer,
            ),
            interactionSource = interaction,
            contentPadding = pad,
            modifier = btnMod,
        ) { content() }

        "outlined" -> OutlinedButton(
            onClick = onClick,
            shape = btnShape,
            border = lastChatHairlineBorder(scheme, alpha = 0.42f),
            interactionSource = interaction,
            contentPadding = pad,
            modifier = btnMod,
        ) { content() }

        "text" -> TextButton(
            onClick = onClick,
            shape = btnShape,
            interactionSource = interaction,
            modifier = btnMod,
        ) { content() }

        else -> FilledTonalButton(
            onClick = onClick,
            shape = btnShape,
            interactionSource = interaction,
            contentPadding = pad,
            modifier = btnMod,
        ) { content() }
    }
}

@Composable
private fun A2uiTextField(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val label = A2uiDataModel.resolveString(node.props["label"], ctx.dataModel, bindScope)
    val placeholder = A2uiDataModel.resolveString(node.props["placeholder"], ctx.dataModel, bindScope)
    val multiline = node.props.booleanOrNull("multiline") ?: (node.props.stringOrNull("variant")?.lowercase() == "longtext")
    val bindPath = node.props.stringOrNull("bind")
        ?: A2uiDataModel.extractBindingPath(node.props["value"] ?: node.props["text"], bindScope)
        ?: "/input_${node.id}"

    val boundValue = A2uiDataModel.resolveString(
        node.props["value"] ?: node.props["text"] ?: JsonObject(mapOf("path" to JsonPrimitive(bindPath))),
        ctx.dataModel,
        bindScope,
    )
    var localText by remember(node.id, boundValue) { mutableStateOf(boundValue) }
    val errorMsg = remember(localText, node.props["checks"], ctx.dataModel) {
        A2uiDataModel.evaluateValidationChecks(
            checks = node.props["checks"],
            value = JsonPrimitive(localText),
            dataModel = ctx.dataModel,
            scope = bindScope,
        )
    }

    OutlinedTextField(
        value = localText,
        onValueChange = { updated ->
            localText = updated
            ctx.onUpdateData(bindPath, JsonPrimitive(updated))
        },
        label = if (label.isNotBlank()) ({ Text(label) }) else null,
        placeholder = if (placeholder.isNotBlank()) ({ Text(placeholder) }) else null,
        isError = errorMsg != null,
        supportingText = errorMsg?.let { err -> { Text(err) } },
        singleLine = !multiline,
        minLines = if (multiline) 3 else 1,
        maxLines = if (multiline) 6 else 1,
        shape = AppShapes.InputField,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun A2uiCheckBoxRow(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    asSwitch: Boolean,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()
    val label = A2uiDataModel.resolveString(node.props["label"], ctx.dataModel, bindScope)
    val subtitle = A2uiDataModel.resolveString(node.props["subtitle"] ?: node.props["description"], ctx.dataModel, bindScope)
    val bindPath = node.props.stringOrNull("bind")
        ?: A2uiDataModel.extractBindingPath(node.props["value"], bindScope)
        ?: "/toggle_${node.id}"
    val checked = A2uiDataModel.resolveBoolean(
        node.props["value"] ?: JsonObject(mapOf("path" to JsonPrimitive(bindPath))),
        ctx.dataModel,
        bindScope,
    )

    val rowRadius = concentricChildRadius(fallback = 16.dp)
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (checked) scheme.primary.copy(alpha = 0.10f) else scheme.surfaceContainer,
        label = "a2ui_check_bg",
    )

    Surface(
        shape = RoundedCornerShape(rowRadius),
        color = bg,
        border = if (checked) lastChatSelectedBorder(scheme) else lastChatWhisperBorder(scheme),
        modifier = modifier
            .fillMaxWidth()
            .lastChatPressScale(interaction, pressedScale = 0.98f)
            .clickable(interactionSource = interaction, indication = null) {
                haptics.perform(HapticPattern.Pop)
                ctx.onUpdateData(bindPath, JsonPrimitive(!checked))
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!asSwitch) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { next ->
                        haptics.perform(HapticPattern.Pop)
                        ctx.onUpdateData(bindPath, JsonPrimitive(next))
                    },
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = if (checked) scheme.primary else scheme.onSurface,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            if (asSwitch) {
                HapticSwitch(
                    checked = checked,
                    onCheckedChange = { next -> ctx.onUpdateData(bindPath, JsonPrimitive(next)) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun A2uiChoicePicker(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()
    val label = A2uiDataModel.resolveString(node.props["label"], ctx.dataModel, bindScope)
    val multiple = node.props.booleanOrNull("multiple")
        ?: (node.props.stringOrNull("variant")?.lowercase() == "multipleselection")
    val style = (node.props.stringOrNull("style") ?: node.props.stringOrNull("layout") ?: "minimal").lowercase()
    val bindPath = node.props.stringOrNull("bind")
        ?: A2uiDataModel.extractBindingPath(node.props["value"] ?: node.props["selections"], bindScope)
        ?: "/choice_${node.id}"

    val currentSelected = A2uiDataModel.resolveStringList(
        node.props["value"] ?: node.props["selections"] ?: JsonObject(mapOf("path" to JsonPrimitive(bindPath))),
        ctx.dataModel,
        bindScope,
    ).toSet()

    val rawOptions = (node.props["options"] as? JsonArray).orEmpty()
    val options = rawOptions.mapNotNull { el ->
        when (el) {
            is JsonPrimitive -> el.contentOrNull?.let { Triple(it, it, null as String?) }
            is JsonObject -> {
                val v = A2uiDataModel.resolveString(el["value"] ?: el["id"] ?: el["label"], ctx.dataModel, bindScope)
                val l = A2uiDataModel.resolveString(el["label"] ?: el["value"], ctx.dataModel, bindScope)
                val d = A2uiDataModel.resolveString(el["description"] ?: el["subtitle"], ctx.dataModel, bindScope).takeIf { it.isNotBlank() }
                if (v.isNotBlank()) Triple(v, l.ifBlank { v }, d) else null
            }
            else -> null
        }
    }
    if (options.isEmpty()) return

    fun toggleOption(value: String) {
        haptics.perform(HapticPattern.Pop)
        if (multiple) {
            val next = if (value in currentSelected) currentSelected - value else currentSelected + value
            ctx.onUpdateData(bindPath, JsonArray(next.map { JsonPrimitive(it) }))
        } else {
            ctx.onUpdateData(bindPath, JsonPrimitive(value))
        }
    }

    val rowRadius = concentricChildRadius(fallback = 16.dp)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = scheme.onSurfaceVariant,
            )
        }
        when (style) {
            "chips" -> {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    options.forEach { (value, optLabel, _) ->
                        val selected = value in currentSelected
                        val interaction = remember { MutableInteractionSource() }
                        Surface(
                            shape = AppShapes.ButtonPill,
                            color = if (selected) scheme.primary.copy(alpha = 0.14f) else scheme.surfaceContainer,
                            border = if (selected) lastChatSelectedBorder(scheme) else lastChatWhisperBorder(scheme),
                            modifier = Modifier
                                .lastChatPressScale(interaction, pressedScale = 0.95f)
                                .clickable(interactionSource = interaction, indication = null) { toggleOption(value) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Text(
                                    text = optLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) scheme.primary else scheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            "cards", "list" -> {
                options.forEach { (value, optLabel, desc) ->
                    val selected = value in currentSelected
                    val interaction = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(rowRadius),
                        color = if (selected) scheme.primary.copy(alpha = 0.12f) else scheme.surfaceContainer,
                        border = if (selected) lastChatSelectedBorder(scheme) else lastChatWhisperBorder(scheme),
                        modifier = Modifier
                            .fillMaxWidth()
                            .lastChatPressScale(interaction, pressedScale = 0.98f)
                            .clickable(interactionSource = interaction, indication = null) { toggleOption(value) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = optLabel,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = if (selected) scheme.primary else scheme.onSurface,
                                )
                                if (!desc.isNullOrBlank()) {
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                // Editorial minimal radio / circular check list (zero boxed chrome!)
                Column(modifier = Modifier.fillMaxWidth()) {
                    options.forEachIndexed { idx, (value, optLabel, desc) ->
                        val selected = value in currentSelected
                        val interaction = remember { MutableInteractionSource() }
                        val ringColor by animateColorAsState(
                            targetValue = if (selected) scheme.primary else scheme.outline.copy(alpha = 0.7f),
                            label = "a2ui_radio_ring",
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .lastChatPressScale(interaction, pressedScale = 0.985f)
                                .clickable(interactionSource = interaction, indication = null) { toggleOption(value) }
                                .padding(vertical = 9.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) scheme.primary else Color.Transparent)
                                    .border(1.5.dp, ringColor, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    if (multiple) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = scheme.onPrimary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(scheme.onPrimary),
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = optLabel,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = scheme.onSurface,
                                )
                                if (!desc.isNullOrBlank()) {
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        if (idx < options.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = scheme.outlineVariant.copy(alpha = 0.22f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun A2uiSlider(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()
    val label = A2uiDataModel.resolveString(node.props["label"], ctx.dataModel, bindScope)
    val prefix = node.props.stringOrNull("prefix").orEmpty()
    val unit = node.props.stringOrNull("unit").orEmpty()
    val minVal = (node.props.doubleOrNull("min") ?: node.props.doubleOrNull("minValue") ?: 0.0).toFloat()
    val maxVal = (node.props.doubleOrNull("max") ?: node.props.doubleOrNull("maxValue") ?: 100.0).toFloat()
        .coerceAtLeast(minVal + 1f)
    val step = node.props.doubleOrNull("step")?.toFloat()?.takeIf { it > 0f }

    val bindPath = node.props.stringOrNull("bind")
        ?: A2uiDataModel.extractBindingPath(node.props["value"], bindScope)
        ?: "/slider_${node.id}"

    val boundVal = A2uiDataModel.resolveDouble(
        node.props["value"] ?: JsonObject(mapOf("path" to JsonPrimitive(bindPath))),
        ctx.dataModel,
        bindScope,
    )?.toFloat()?.coerceIn(minVal, maxVal) ?: minVal

    var lastTickBucket by remember(node.id) { mutableIntStateOf(boundVal.roundToInt()) }
    val steps = if (step != null) {
        (((maxVal - minVal) / step).roundToInt() - 1).coerceIn(0, 50)
    } else 0

    val formattedVal = buildString {
        if (prefix.isNotBlank()) append(prefix)
        if (step != null && step < 1f) append(String.format(Locale.US, "%.1f", boundVal))
        else append(boundVal.roundToInt())
        if (unit.isNotBlank()) {
            if (!unit.startsWith("%")) append(" ")
            append(unit)
        }
    }

    val radius = concentricChildRadius(fallback = 16.dp)
    Surface(
        shape = RoundedCornerShape(radius),
        color = scheme.surfaceContainer,
        border = lastChatWhisperBorder(scheme),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label.ifBlank { "Value" },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = scheme.onSurface,
                )
                Surface(
                    shape = AppShapes.ButtonPill,
                    color = scheme.primary.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = formattedVal,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }

            Slider(
                value = boundVal,
                onValueChange = { raw ->
                    val snapped = if (step != null) {
                        val k = ((raw - minVal) / step).roundToInt()
                        (minVal + k * step).coerceIn(minVal, maxVal)
                    } else raw
                    val bucket = if (step != null) {
                        ((snapped - minVal) / step).roundToInt()
                    } else {
                        (((snapped - minVal) / (maxVal - minVal)) * 20f).roundToInt()
                    }
                    if (bucket != lastTickBucket) {
                        haptics.perform(HapticPattern.Tick)
                        lastTickBucket = bucket
                    }
                    val outNum: Number = if (step != null && step < 1f) snapped.toDouble() else snapped.roundToInt()
                    ctx.onUpdateData(bindPath, JsonPrimitive(outNum))
                },
                valueRange = minVal..maxVal,
                steps = steps,
            )
        }
    }
}

@Composable
private fun A2uiDateTimeInput(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()
    val label = A2uiDataModel.resolveString(node.props["label"], ctx.dataModel, bindScope, fallback = "Select date")
    val mode = node.props.stringOrNull("mode")?.lowercase() ?: "date"
    val bindPath = node.props.stringOrNull("bind")
        ?: A2uiDataModel.extractBindingPath(node.props["value"], bindScope)
        ?: "/datetime_${node.id}"

    val currentVal = A2uiDataModel.resolveString(
        node.props["value"] ?: JsonObject(mapOf("path" to JsonPrimitive(bindPath))),
        ctx.dataModel,
        bindScope,
    )

    var showPicker by remember { mutableStateOf(false) }
    val radius = concentricChildRadius(fallback = 16.dp)
    val interaction = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(radius),
        color = scheme.surfaceContainer,
        border = lastChatWhisperBorder(scheme),
        modifier = modifier
            .fillMaxWidth()
            .lastChatPressScale(interaction, pressedScale = 0.98f)
            .clickable(interactionSource = interaction, indication = null) {
                haptics.perform(HapticPattern.Pop)
                showPicker = true
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (mode == "time") Icons.Rounded.Schedule else Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Text(
                    text = currentVal.ifBlank { if (mode == "time") "Select time" else "Select date" },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = scheme.onSurface,
                )
            }
        }
    }

    if (showPicker) {
        if (mode == "time") {
            val timeState = rememberTimePickerState()
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showPicker = false },
                containerColor = lastChatDialogContainerColor(),
                shape = AppShapes.Dialog,
                title = { Text(label) },
                text = { TimePicker(state = timeState) },
                confirmButton = {
                    TextButton(onClick = {
                        haptics.perform(HapticPattern.Pop)
                        val formatted = String.format(Locale.US, "%02d:%02d", timeState.hour, timeState.minute)
                        ctx.onUpdateData(bindPath, JsonPrimitive(formatted))
                        showPicker = false
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showPicker = false }) { Text("Cancel") }
                },
            )
        } else {
            val dateState = rememberDatePickerState()
            DatePickerDialog(
                onDismissRequest = { showPicker = false },
                shape = AppShapes.Dialog,
                confirmButton = {
                    TextButton(onClick = {
                        haptics.perform(HapticPattern.Pop)
                        dateState.selectedDateMillis?.let { millis ->
                            val formatted = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
                            ctx.onUpdateData(bindPath, JsonPrimitive(formatted))
                        }
                        showPicker = false
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showPicker = false }) { Text("Cancel") }
                },
            ) {
                DatePicker(state = dateState)
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// TIER 2 — LASTCHAT EXPRESSIVE CATALOG
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun A2uiBentoGrid(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    depth: Int,
    visited: Set<String>,
    modifier: Modifier,
) {
    val isNarrowScreen = LocalConfiguration.current.screenWidthDp < 560
    val requestedColumns = (node.props.intOrNull("columns") ?: 2).coerceIn(1, 3)
    val hasDenseCards = remember(node.children, ctx.surface.components, ctx.dataModel, bindScope) {
        node.children.size >= 2 && node.children.any { isDenseCardNode(it, ctx.surface, ctx.dataModel, bindScope) }
    }
    val columns = when {
        isNarrowScreen && hasDenseCards -> 1
        isNarrowScreen && requestedColumns > 2 -> 2
        else -> requestedColumns
    }
    val filledTileTypes = setOf("MetricCard", "Card", "ProgressRing")
    val hasFilledTiles = node.children.any { ctx.surface.components[it]?.type in filledTileTypes }
    val defaultGap = when {
        columns == 1 && hasDenseCards -> 16
        hasFilledTiles -> 8
        else -> 12
    }
    val gap = (node.props.intOrNull("gap") ?: defaultGap).coerceIn(4, 20).dp

    // Group children into rows respecting optional `span` prop (e.g. span = 2 for hero tiles)
    val rows = remember(node.children, ctx.surface.components, columns) {
        val out = mutableListOf<List<Pair<String, Int>>>()
        var current = mutableListOf<Pair<String, Int>>()
        var used = 0
        node.children.forEach { childId ->
            val span = (ctx.surface.components[childId]?.props?.intOrNull("span") ?: 1).coerceIn(1, columns)
            if (used + span > columns && current.isNotEmpty()) {
                out += current
                current = mutableListOf()
                used = 0
            }
            current += (childId to span)
            used += span
            if (used >= columns) {
                out += current
                current = mutableListOf()
                used = 0
            }
        }
        if (current.isNotEmpty()) out += current
        out
    }

    val scheme = MaterialTheme.colorScheme
    val isCompactGrid = isNarrowScreen && columns >= 2
    CompositionLocalProvider(LocalA2uiCompactColumn provides isCompactGrid) {
        Column(
            modifier = modifier.fillMaxWidth().a2uiMorphSize(),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            rows.forEachIndexed { rowIdx, rowItems ->
                val equalizeRowHeight = rowItems.size > 1 && rowItems.any { (cid, _) ->
                    ctx.surface.components[cid]?.type in filledTileTypes
                }
                if (rowItems.size == 1) {
                    val childId = rowItems[0].first
                    key(childId) {
                        A2uiNodeRenderer(
                            childId,
                            ctx,
                            bindScope,
                            depth + 1,
                            visited,
                        )
                        if (columns == 1 && ctx.surface.components[childId]?.type == "ShowcaseCard" && rowIdx < rows.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = scheme.outlineVariant.copy(alpha = 0.24f),
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (equalizeRowHeight) Modifier.height(IntrinsicSize.Max) else Modifier),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        verticalAlignment = Alignment.Top,
                    ) {
                        rowItems.forEach { (childId, span) ->
                            key(childId) {
                                Box(
                                    modifier = Modifier
                                        .weight(span.toFloat())
                                        .then(if (equalizeRowHeight) Modifier.fillMaxHeight() else Modifier),
                                ) {
                                    A2uiNodeRenderer(
                                        childId,
                                        ctx,
                                        bindScope,
                                        depth + 1,
                                        visited,
                                        modifier = if (equalizeRowHeight) Modifier.fillMaxHeight() else Modifier,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Auto-fits a Bento/MetricCard headline value cleanly inside any column width without ellipsis:
 * 1. Scales down smoothly from `26.sp` to `15.sp` on a single crisp line (intrinsic-safe for `BentoGrid`).
 * 2. If the value still overflows at `15.sp`, wraps gracefully up to 3 lines at `titleMedium` Bold
 *    instead of chopping off the end with `...`.
 */
@Composable
private fun A2uiAutoFitMetricValue(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    var allowWrap by remember(text) { mutableStateOf(false) }
    val baseStyle = MaterialTheme.typography.headlineMedium.copy(
        fontWeight = FontWeight.Bold,
        color = color,
    )
    if (allowWrap) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                lineHeight = 20.sp,
            ),
            color = color,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier.fillMaxWidth(),
        )
    } else {
        BasicText(
            text = text,
            style = baseStyle,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 15.sp,
                maxFontSize = 26.sp,
                stepSize = 1.sp,
            ),
            onTextLayout = { result ->
                if (result.hasVisualOverflow) {
                    allowWrap = true
                }
            },
            modifier = modifier.fillMaxWidth(),
        )
    }
}

/**
 * Sleek LastChat metric tile with expressive typography, optional semantic-colored value,
 * optional trend delta pill, optional sparkline, and optional embedded interactive `slider`.
 */
@Composable
private fun A2uiMetricCard(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()
    val label = A2uiDataModel.resolveString(node.props["label"] ?: node.props["title"], ctx.dataModel, bindScope)
    val value = A2uiDataModel.resolveString(node.props["value"], ctx.dataModel, bindScope)
    val subtitle = A2uiDataModel.resolveString(node.props["subtitle"], ctx.dataModel, bindScope)
    val delta = A2uiDataModel.resolveString(node.props["delta"] ?: node.props["trend"], ctx.dataModel, bindScope)
    val deltaTone = node.props.stringOrNull("deltaTone") ?: when {
        delta.startsWith("+") -> "positive"
        delta.startsWith("-") -> "negative"
        else -> "neutral"
    }
    val iconName = node.props.stringOrNull("icon")
    val tone = node.props.stringOrNull("tone")
    val toneColors = rememberA2uiToneColors(tone ?: "primary")
    val deltaColors = rememberA2uiToneColors(deltaTone)
    val sparkline = (node.props["sparkline"] as? JsonArray)?.mapNotNull {
        (it as? JsonPrimitive)?.doubleOrNull
    }.orEmpty()
    val sliderObj = node.props["slider"] as? JsonObject
    val action = node.props["action"]

    val cardRadius = concentricChildRadius(fallback = 16.dp)
    val interaction = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(cardRadius),
        color = scheme.surfaceContainer,
        border = lastChatWhisperBorder(scheme),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (action != null) {
                    Modifier
                        .lastChatPressScale(interaction, pressedScale = 0.97f)
                        .clickable(interactionSource = interaction, indication = null) {
                            ctx.onAction(action, bindScope)
                        }
                } else Modifier
            ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!iconName.isNullOrBlank() || label.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    if (!iconName.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(AppShapes.Chip)
                                .background(toneColors.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = resolveA2uiIcon(iconName),
                                contentDescription = null,
                                tint = toneColors.accent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    if (label.isNotBlank()) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                A2uiAutoFitMetricValue(
                    text = value,
                    color = if (tone != null) toneColors.accent else scheme.onSurface,
                )
                if (delta.isNotBlank()) {
                    if (delta.length <= 16) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = deltaColors.container,
                        ) {
                            Text(
                                text = delta,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = deltaColors.content,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    } else {
                        Text(
                            text = delta,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = if (deltaTone == "neutral") scheme.onSurfaceVariant else deltaColors.accent,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (sparkline.size >= 2) {
                A2uiSparklineCanvas(
                    values = sparkline,
                    color = toneColors.accent,
                    modifier = Modifier.fillMaxWidth().height(26.dp),
                )
            }

            if (sliderObj != null) {
                val minVal = (sliderObj.doubleOrNull("min") ?: 0.0).toFloat()
                val maxVal = (sliderObj.doubleOrNull("max") ?: 100.0).toFloat().coerceAtLeast(minVal + 1f)
                val step = sliderObj.doubleOrNull("step")?.toFloat()?.takeIf { it > 0f }
                val sliderBind = sliderObj.stringOrNull("bind")
                    ?: A2uiDataModel.extractBindingPath(sliderObj["value"], bindScope)
                    ?: "/metric_${node.id}"
                val sliderVal = A2uiDataModel.resolveDouble(
                    sliderObj["value"] ?: JsonObject(mapOf("path" to JsonPrimitive(sliderBind))),
                    ctx.dataModel,
                    bindScope,
                )?.toFloat()?.coerceIn(minVal, maxVal) ?: minVal

                var lastBucket by remember(node.id) { mutableIntStateOf(sliderVal.roundToInt()) }
                val accentColor = if (tone != null) toneColors.accent else scheme.primary

                Slider(
                    value = sliderVal,
                    onValueChange = { raw ->
                        val snapped = if (step != null) {
                            val k = ((raw - minVal) / step).roundToInt()
                            (minVal + k * step).coerceIn(minVal, maxVal)
                        } else raw
                        val bucket = if (step != null) {
                            ((snapped - minVal) / step).roundToInt()
                        } else {
                            (((snapped - minVal) / (maxVal - minVal)) * 20f).roundToInt()
                        }
                        if (bucket != lastBucket) {
                            haptics.perform(HapticPattern.Tick)
                            lastBucket = bucket
                        }
                        val outNum: Number = if (step != null && step < 1f) snapped.toDouble() else snapped.roundToInt()
                        ctx.onUpdateData(sliderBind, JsonPrimitive(outNum))
                    },
                    valueRange = minVal..maxVal,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = scheme.surfaceContainerHighest,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun A2uiChartNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val chartType = A2uiDataModel.resolveString(
        node.props["chartType"] ?: node.props["chart_type"],
        ctx.dataModel,
        bindScope,
        fallback = "bar",
    )
    val title = A2uiDataModel.resolveString(node.props["title"], ctx.dataModel, bindScope).takeIf { it.isNotBlank() }
    val subtitle = A2uiDataModel.resolveString(node.props["subtitle"], ctx.dataModel, bindScope).takeIf { it.isNotBlank() }
    val prefix = node.props.stringOrNull("prefix").orEmpty()
    val unit = node.props.stringOrNull("unit").orEmpty()
    val heightDp = (node.props.intOrNull("height") ?: 184).coerceIn(110, 320).dp

    val labels = A2uiDataModel.resolveStringList(node.props["labels"], ctx.dataModel, bindScope)

    val rawData = A2uiDataModel.resolveElement(node.props["data"], ctx.dataModel, bindScope) as? JsonArray
    val data = rawData.orEmpty().mapNotNull { el ->
        val obj = el as? JsonObject ?: return@mapNotNull null
        val lbl = A2uiDataModel.resolveString(obj["label"] ?: obj["name"] ?: obj["x"], ctx.dataModel, bindScope)
        val v = A2uiDataModel.resolveDouble(obj["value"] ?: obj["y"], ctx.dataModel, bindScope) ?: return@mapNotNull null
        val colorName = obj.stringOrNull("color")
        A2uiChartDatum(label = lbl, value = v, colorName = colorName)
    }

    val rawSeries = A2uiDataModel.resolveElement(node.props["series"], ctx.dataModel, bindScope) as? JsonArray
    val series = rawSeries.orEmpty().mapNotNull { el ->
        val obj = el as? JsonObject ?: return@mapNotNull null
        val name = A2uiDataModel.resolveString(obj["name"] ?: obj["label"], ctx.dataModel, bindScope)
        val vals = (A2uiDataModel.resolveElement(obj["values"] ?: obj["data"], ctx.dataModel, bindScope) as? JsonArray)
            .orEmpty()
            .mapNotNull { vEl -> A2uiDataModel.resolveDouble(vEl, ctx.dataModel, bindScope) }
        if (vals.isEmpty()) return@mapNotNull null
        A2uiChartSeries(name = name, values = vals, colorName = obj.stringOrNull("color"))
    }

    A2uiChartView(
        chartType = chartType,
        title = title,
        subtitle = subtitle,
        prefix = prefix,
        unit = unit,
        labels = labels,
        data = data,
        series = series,
        height = heightDp,
        modifier = modifier,
    )
}

@Composable
private fun A2uiProgressRingNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val value = A2uiDataModel.resolveDouble(node.props["value"], ctx.dataModel, bindScope) ?: 0.0
    val maxVal = A2uiDataModel.resolveDouble(node.props["max"] ?: node.props["maxValue"], ctx.dataModel, bindScope) ?: 100.0
    val label = A2uiDataModel.resolveString(node.props["label"] ?: node.props["title"], ctx.dataModel, bindScope).takeIf { it.isNotBlank() }
    val centerText = A2uiDataModel.resolveString(node.props["centerText"], ctx.dataModel, bindScope).takeIf { it.isNotBlank() }
    val subtitle = A2uiDataModel.resolveString(node.props["subtitle"], ctx.dataModel, bindScope).takeIf { it.isNotBlank() }
    val tone = node.props.stringOrNull("tone")
    val semiCircle = node.props.booleanOrNull("semiCircle") ?: false

    A2uiProgressRingView(
        value = value,
        maxValue = maxVal,
        label = label,
        centerText = centerText,
        subtitle = subtitle,
        tone = tone,
        semiCircle = semiCircle,
        modifier = modifier,
    )
}

@Composable
private fun A2uiProgressBarNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val value = A2uiDataModel.resolveDouble(node.props["value"], ctx.dataModel, bindScope) ?: 0.0
    val maxVal = (A2uiDataModel.resolveDouble(node.props["max"], ctx.dataModel, bindScope) ?: 100.0).coerceAtLeast(0.001)
    val fraction = (value / maxVal).toFloat().coerceIn(0f, 1f)
    val label = A2uiDataModel.resolveString(node.props["label"], ctx.dataModel, bindScope)
    val valueLabel = A2uiDataModel.resolveString(node.props["valueLabel"], ctx.dataModel, bindScope)
        .ifBlank { "${(fraction * 100f).roundToInt()}%" }
    val toneColors = rememberA2uiToneColors(node.props.stringOrNull("tone") ?: "primary")

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label.isNotBlank() || valueLabel.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurface,
                )
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = toneColors.accent,
                )
            }
        }
        LinearProgressIndicator(
            progress = { fraction },
            color = toneColors.accent,
            trackColor = scheme.surfaceContainerHighest,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(AppShapes.ButtonPill),
        )
    }
}

@Composable
private fun A2uiTimelineNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val items = (A2uiDataModel.resolveElement(node.props["items"], ctx.dataModel, bindScope) as? JsonArray)
        .orEmpty()
        .mapNotNull { it as? JsonObject }
    if (items.isEmpty()) return

    val cardRadius = concentricChildRadius(fallback = 16.dp)
    Surface(
        shape = RoundedCornerShape(cardRadius),
        color = scheme.surfaceContainer,
        border = lastChatWhisperBorder(scheme),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            items.forEachIndexed { idx, item ->
                val title = A2uiDataModel.resolveString(item["title"], ctx.dataModel, bindScope)
                val subtitle = A2uiDataModel.resolveString(item["subtitle"] ?: item["description"], ctx.dataModel, bindScope)
                val time = A2uiDataModel.resolveString(item["time"] ?: item["date"], ctx.dataModel, bindScope)
                val status = item.stringOrNull("status")?.lowercase() ?: "active"
                val tone = when (status) {
                    "done", "completed", "success" -> "success"
                    "warning", "delayed" -> "warning"
                    "error", "failed" -> "error"
                    "upcoming", "pending" -> "muted"
                    else -> "primary"
                }
                val toneColors = rememberA2uiToneColors(tone)
                val isLast = idx == items.lastIndex

                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(20.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(toneColors.accent.copy(alpha = 0.22f))
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(toneColors.accent)
                        )
                        if (!isLast) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .weight(1f)
                                    .padding(vertical = 3.dp)
                                    .background(scheme.outlineVariant.copy(alpha = 0.6f))
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = if (isLast) 0.dp else 14.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (time.isNotBlank()) {
                                Text(
                                    text = time,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun A2uiBadgeNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val label = A2uiDataModel.resolveString(node.props["label"] ?: node.props["text"], ctx.dataModel, bindScope)
    if (label.isBlank()) return
    val toneColors = rememberA2uiToneColors(node.props.stringOrNull("tone") ?: "primary")
    val iconName = node.props.stringOrNull("icon")

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = toneColors.container,
        border = BorderStroke(1.dp, toneColors.border),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (!iconName.isNullOrBlank()) {
                Icon(
                    imageVector = resolveA2uiIcon(iconName),
                    contentDescription = null,
                    tint = toneColors.content,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = toneColors.content,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun A2uiChipGroupNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()
    val bindPath = node.props.stringOrNull("bind") ?: A2uiDataModel.extractBindingPath(node.props["value"], bindScope)
    val multiple = node.props.booleanOrNull("multiple") ?: false
    val selectedValues = if (bindPath != null) {
        A2uiDataModel.resolveStringList(
            node.props["value"] ?: JsonObject(mapOf("path" to JsonPrimitive(bindPath))),
            ctx.dataModel,
            bindScope,
        ).toSet()
    } else emptySet()

    val rawOptions = (node.props["options"] as? JsonArray) ?: (node.props["chips"] as? JsonArray) ?: return
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rawOptions.forEach { el ->
            val obj = el as? JsonObject
            val value = obj?.let { A2uiDataModel.resolveString(it["value"] ?: it["label"], ctx.dataModel, bindScope) }
                ?: (el as? JsonPrimitive)?.contentOrNull.orEmpty()
            val label = obj?.let { A2uiDataModel.resolveString(it["label"] ?: it["value"], ctx.dataModel, bindScope) }
                ?: value
            val iconName = obj?.stringOrNull("icon")
            val selected = value in selectedValues
            val interaction = remember { MutableInteractionSource() }

            Surface(
                shape = AppShapes.ButtonPill,
                color = if (selected) scheme.primary.copy(alpha = 0.14f) else scheme.surfaceContainer,
                border = if (selected) lastChatSelectedBorder(scheme) else lastChatWhisperBorder(scheme),
                modifier = Modifier
                    .lastChatPressScale(interaction, pressedScale = 0.95f)
                    .clickable(enabled = bindPath != null, interactionSource = interaction, indication = null) {
                        if (bindPath != null) {
                            haptics.perform(HapticPattern.Pop)
                            if (multiple) {
                                val next = if (selected) selectedValues - value else selectedValues + value
                                ctx.onUpdateData(bindPath, JsonArray(next.map { JsonPrimitive(it) }))
                            } else {
                                ctx.onUpdateData(bindPath, JsonPrimitive(value))
                            }
                        }
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!iconName.isNullOrBlank()) {
                        Icon(
                            imageVector = resolveA2uiIcon(iconName),
                            contentDescription = null,
                            tint = if (selected) scheme.primary else scheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (selected) scheme.primary else scheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun A2uiAccordionNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    depth: Int,
    visited: Set<String>,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()
    val items = (node.props["items"] as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
    if (items.isEmpty()) return

    val rowRadius = concentricChildRadius(fallback = 16.dp)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEachIndexed { idx, item ->
            val title = A2uiDataModel.resolveString(item["title"], ctx.dataModel, bindScope)
            val subtitle = A2uiDataModel.resolveString(item["subtitle"], ctx.dataModel, bindScope)
            val contentText = A2uiDataModel.resolveString(item["content"] ?: item["body"], ctx.dataModel, bindScope)
            val childId = item.stringOrNull("child")
            val iconName = item.stringOrNull("icon")
            var expanded by remember(node.id, idx) { mutableStateOf(item.booleanOrNull("expanded") ?: (idx == 0 && items.size == 1)) }
            val chevronAngle by animateFloatAsState(
                targetValue = if (expanded) 180f else 0f,
                animationSpec = spring(dampingRatio = 1f, stiffness = 360f),
                label = "a2ui_accordion_chevron",
            )
            val interaction = remember { MutableInteractionSource() }

            Surface(
                shape = RoundedCornerShape(rowRadius),
                color = if (expanded) scheme.surfaceContainer else Color.Transparent,
                border = lastChatHairlineBorder(scheme, alpha = 0.28f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .lastChatPressScale(interaction, pressedScale = 0.985f)
                            .clickable(interactionSource = interaction, indication = null) {
                                haptics.perform(HapticPattern.Pop)
                                expanded = !expanded
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (!iconName.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = resolveA2uiIcon(iconName),
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface,
                            )
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp).rotate(chevronAngle),
                        )
                    }

                    ExpandableContent(visible = expanded) {
                        CompositionLocalProvider(
                            LocalOpticalFrame provides opticalChildFrame(rowRadius, 12.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (contentText.isNotBlank()) {
                                    Text(
                                        text = contentText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                                if (!childId.isNullOrBlank()) {
                                    A2uiNodeRenderer(childId, ctx, bindScope, depth + 1, visited)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun A2uiDataTableNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val extend = LocalExtendColors.current
    val haptics = rememberPremiumHaptics()
    val colsRaw = (node.props["columns"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
    val rowsRaw = (A2uiDataModel.resolveElement(node.props["rows"], ctx.dataModel, bindScope) as? JsonArray)
        .orEmpty()
        .mapNotNull { it as? JsonObject }
    if (colsRaw.isEmpty() || rowsRaw.isEmpty()) return

    val columns = remember(colsRaw) {
        colsRaw.mapNotNull { col ->
            val key = col.stringOrNull("key") ?: return@mapNotNull null
            Triple(key, col.stringOrNull("label") ?: key, col.stringOrNull("align")?.lowercase() == "right")
        }
    }
    if (columns.isEmpty()) return

    var sortKey by remember(node.id) { mutableStateOf<String?>(null) }
    var sortAsc by remember(node.id) { mutableStateOf(true) }

    val sortedRows = remember(rowsRaw, sortKey, sortAsc) {
        val key = sortKey ?: return@remember rowsRaw
        rowsRaw.sortedWith { a, b ->
            val av = (a[key] as? JsonPrimitive)?.doubleOrNull
            val bv = (b[key] as? JsonPrimitive)?.doubleOrNull
            val cmp = if (av != null && bv != null) {
                av.compareTo(bv)
            } else {
                (a[key] as? JsonPrimitive)?.contentOrNull.orEmpty()
                    .compareTo((b[key] as? JsonPrimitive)?.contentOrNull.orEmpty(), ignoreCase = true)
            }
            if (sortAsc) cmp else -cmp
        }
    }

    // Pre-resolve every cell string so column widths are 100% locked across header + every row!
    val resolvedMatrix = remember(sortedRows, columns, ctx.dataModel, bindScope) {
        sortedRows.map { row ->
            columns.map { (key, _, _) ->
                A2uiDataModel.resolveString(row[key], ctx.dataModel, bindScope)
            }
        }
    }

    val colGap = 14.dp
    val edgePad = 4.dp
    val colWidths = remember(columns, resolvedMatrix) {
        val raw = columns.mapIndexed { colIdx, (_, label, _) ->
            val maxChars = maxOf(
                label.length,
                resolvedMatrix.maxOfOrNull { row -> row.getOrNull(colIdx)?.length ?: 0 } ?: 0,
            )
            val minDp = if (colIdx == 0) 88f else 112f
            val maxDp = if (colIdx == 0) 114f else 148f
            val estimated = if (maxChars > 22) maxDp else (maxChars * 7.4f + 18f)
            estimated.coerceIn(minDp, maxDp).dp
        }
        val gapsWidth = colGap * (raw.size - 1).coerceAtLeast(0)
        val total = raw.fold(0.dp) { acc, w -> acc + w } + gapsWidth + edgePad * 2
        val targetMinTotal = 312.dp
        if (total < targetMinTotal && raw.isNotEmpty()) {
            val extraPerCol = (targetMinTotal - total) / raw.size
            raw.map { it + extraPerCol }
        } else {
            raw
        }
    }
    val totalTableWidth = remember(colWidths) {
        colWidths.fold(0.dp) { acc, w -> acc + w } + colGap * (colWidths.size - 1).coerceAtLeast(0) + edgePad * 2
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .a2uiMorphSize()
            .horizontalScroll(scrollState),
    ) {
        // Clean borderless editorial header row (exact locked column widths!)
        Row(
            modifier = Modifier
                .width(totalTableWidth)
                .padding(horizontal = edgePad, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(colGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            columns.forEachIndexed { colIdx, (key, label, alignRight) ->
                val isSorted = sortKey == key
                Text(
                    text = if (isSorted) "$label ${if (sortAsc) "↑" else "↓"}" else label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isSorted) scheme.primary else scheme.onSurface,
                    textAlign = if (alignRight) TextAlign.End else TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .width(colWidths[colIdx])
                        .clickable {
                            haptics.perform(HapticPattern.Tick)
                            if (sortKey == key) sortAsc = !sortAsc
                            else {
                                sortKey = key
                                sortAsc = true
                            }
                        },
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.width(totalTableWidth),
            thickness = 1.dp,
            color = scheme.outlineVariant.copy(alpha = 0.36f),
        )

        resolvedMatrix.forEachIndexed { rIdx, rowCells ->
            key(rIdx) {
                Row(
                    modifier = Modifier
                        .width(totalTableWidth)
                        .a2uiStreamingReveal(ctx.isStreaming)
                        .padding(horizontal = edgePad, vertical = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(colGap),
                    verticalAlignment = Alignment.Top,
                ) {
                    columns.forEachIndexed { colIdx, (_, _, alignRight) ->
                        val cellText = rowCells.getOrNull(colIdx).orEmpty()
                        val norm = cellText.trim().lowercase()
                        val isPositivePill = colIdx > 0 && norm in setOf("yes", "✓", "free", "included")
                        val isNegativeMuted = colIdx > 0 && norm in setOf("no", "✗", "none", "n/a", "—", "-")

                        Box(
                            modifier = Modifier.width(colWidths[colIdx]),
                            contentAlignment = if (alignRight) Alignment.CenterEnd else Alignment.CenterStart,
                        ) {
                            if (isPositivePill) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = extend.green2,
                                ) {
                                    Text(
                                        text = cellText.trim(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = extend.green9,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                                    )
                                }
                            } else {
                                Text(
                                    text = cellText,
                                    style = if (colIdx == 0) {
                                        MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    } else {
                                        MaterialTheme.typography.bodyMedium
                                    },
                                    color = when {
                                        isNegativeMuted -> scheme.onSurfaceVariant
                                        colIdx == 0 -> scheme.onSurface
                                        else -> scheme.onSurface.copy(alpha = 0.90f)
                                    },
                                    textAlign = if (alignRight) TextAlign.End else TextAlign.Start,
                                )
                            }
                        }
                    }
                }

                if (rIdx < resolvedMatrix.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.width(totalTableWidth),
                        thickness = 0.5.dp,
                        color = scheme.outlineVariant.copy(alpha = 0.22f),
                    )
                }
            }
        }
    }
}

@Composable
private fun A2uiMarkdownNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val content = A2uiDataModel.resolveString(
        node.props["content"] ?: node.props["text"],
        ctx.dataModel,
        bindScope,
    )
    if (content.isBlank()) return
    MarkdownBlock(
        content = content,
        workspaceId = ctx.workspaceId,
        paragraphSpacing = 8.dp,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun A2uiCodeBlockNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val code = A2uiDataModel.resolveString(node.props["code"] ?: node.props["text"], ctx.dataModel, bindScope)
    val language = node.props.stringOrNull("language") ?: "text"
    if (code.isBlank()) return
    HighlightCodeBlock(
        code = code,
        language = language,
        completeCodeBlock = true,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun A2uiCarouselNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    depth: Int,
    visited: Set<String>,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    if (node.children.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { node.children.size })

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            A2uiNodeRenderer(node.children[page], ctx, bindScope, depth + 1, visited)
        }
        if (node.children.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(node.children.size) { idx ->
                    val active = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 18.dp else 6.dp)
                            .clip(AppShapes.ButtonPill)
                            .background(if (active) scheme.primary else scheme.outlineVariant)
                    )
                }
            }
        }
    }
}

@Composable
private fun A2uiCalloutNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val title = A2uiDataModel.resolveString(node.props["title"], ctx.dataModel, bindScope)
    val body = A2uiDataModel.resolveString(node.props["body"] ?: node.props["text"], ctx.dataModel, bindScope)
    val tone = node.props.stringOrNull("tone") ?: "info"
    val toneColors = rememberA2uiToneColors(tone)
    val iconName = node.props.stringOrNull("icon") ?: when (tone.lowercase()) {
        "tip" -> "lightbulb"
        "success" -> "check_circle"
        "warning" -> "warning"
        "error" -> "error"
        else -> "info"
    }
    val action = node.props["action"]
    val radius = concentricChildRadius(fallback = 16.dp)
    val interaction = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(radius),
        color = toneColors.container,
        border = BorderStroke(1.dp, toneColors.border),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (action != null) {
                    Modifier
                        .lastChatPressScale(interaction, pressedScale = 0.97f)
                        .clickable(interactionSource = interaction, indication = null) {
                            ctx.onAction(action, bindScope)
                        }
                } else Modifier
            ),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = resolveA2uiIcon(iconName),
                contentDescription = null,
                tint = toneColors.accent,
                modifier = Modifier.padding(top = 1.dp).size(20.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (title.isNotBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = toneColors.content,
                    )
                }
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = toneColors.content.copy(alpha = 0.88f),
                    )
                }
            }
        }
    }
}

@Composable
private fun A2uiSegmentedToggleNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()
    val bindPath = node.props.stringOrNull("bind")
        ?: A2uiDataModel.extractBindingPath(node.props["value"], bindScope)
        ?: "/segment_${node.id}"
    val currentVal = A2uiDataModel.resolveString(
        node.props["value"] ?: JsonObject(mapOf("path" to JsonPrimitive(bindPath))),
        ctx.dataModel,
        bindScope,
    )
    val options = (node.props["options"] as? JsonArray).orEmpty().mapNotNull { el ->
        when (el) {
            is JsonPrimitive -> el.contentOrNull?.let { Triple(it, it, null as String?) }
            is JsonObject -> {
                val v = A2uiDataModel.resolveString(el["value"] ?: el["label"], ctx.dataModel, bindScope)
                val l = A2uiDataModel.resolveString(el["label"] ?: el["value"], ctx.dataModel, bindScope)
                if (v.isNotBlank()) Triple(v, l.ifBlank { v }, el.stringOrNull("icon")) else null
            }
            else -> null
        }
    }
    if (options.isEmpty()) return
    val activeValue = currentVal.ifBlank { options.first().first }

    Surface(
        shape = AppShapes.ButtonPill,
        color = scheme.surfaceContainer,
        border = lastChatWhisperBorder(scheme),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { (value, label, iconName) ->
                val selected = value == activeValue
                val bg by animateColorAsState(
                    targetValue = if (selected) scheme.primary else Color.Transparent,
                    label = "a2ui_seg_bg",
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                    label = "a2ui_seg_fg",
                )
                val interaction = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .lastChatPressScale(interaction, pressedScale = 0.95f)
                        .clip(AppShapes.ButtonPill)
                        .background(bg)
                        .clickable(interactionSource = interaction, indication = null) {
                            if (!selected) {
                                haptics.perform(HapticPattern.Selection)
                                ctx.onUpdateData(bindPath, JsonPrimitive(value))
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (!iconName.isNullOrBlank()) {
                            Icon(
                                imageVector = resolveA2uiIcon(iconName),
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun A2uiRatingNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val extend = LocalExtendColors.current
    val haptics = rememberPremiumHaptics()
    val label = A2uiDataModel.resolveString(node.props["label"], ctx.dataModel, bindScope)
    val maxStars = (node.props.intOrNull("max") ?: 5).coerceIn(3, 10)
    val bindPath = node.props.stringOrNull("bind")
        ?: A2uiDataModel.extractBindingPath(node.props["value"], bindScope)
        ?: "/rating_${node.id}"
    val current = A2uiDataModel.resolveInt(
        node.props["value"] ?: JsonObject(mapOf("path" to JsonPrimitive(bindPath))),
        ctx.dataModel,
        bindScope,
    ) ?: 0

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = scheme.onSurface,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in 1..maxStars) {
                val filled = i <= current
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .lastChatBouncyPressScale(interaction, pressedScale = 0.82f)
                        .clip(CircleShape)
                        .clickable(interactionSource = interaction, indication = null) {
                            haptics.perform(HapticPattern.Tick)
                            ctx.onUpdateData(bindPath, JsonPrimitive(i))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "$i",
                        tint = if (filled) extend.orange6 else scheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun A2uiStepperNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()
    val label = A2uiDataModel.resolveString(node.props["label"], ctx.dataModel, bindScope, fallback = "Count")
    val unit = node.props.stringOrNull("unit").orEmpty()
    val minVal = node.props.doubleOrNull("min") ?: 0.0
    val maxVal = node.props.doubleOrNull("max") ?: 100.0
    val step = (node.props.doubleOrNull("step") ?: 1.0).coerceAtLeast(0.1)
    val bindPath = node.props.stringOrNull("bind")
        ?: A2uiDataModel.extractBindingPath(node.props["value"], bindScope)
        ?: "/stepper_${node.id}"

    val current = A2uiDataModel.resolveDouble(
        node.props["value"] ?: JsonObject(mapOf("path" to JsonPrimitive(bindPath))),
        ctx.dataModel,
        bindScope,
    ) ?: minVal

    val formatted = buildString {
        if (step % 1.0 == 0.0 && current % 1.0 == 0.0) append(current.toLong())
        else append(String.format(Locale.US, "%.1f", current))
        if (unit.isNotBlank()) append(" $unit")
    }

    val radius = concentricChildRadius(fallback = 16.dp)
    val minusInt = remember { MutableInteractionSource() }
    val plusInt = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(radius),
        color = scheme.surfaceContainer,
        border = lastChatWhisperBorder(scheme),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = scheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .lastChatBouncyPressScale(minusInt, pressedScale = 0.85f)
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHigh)
                        .clickable(enabled = current - step >= minVal - 0.0001, interactionSource = minusInt, indication = null) {
                            haptics.perform(HapticPattern.Tick)
                            val next = (current - step).coerceIn(minVal, maxVal)
                            ctx.onUpdateData(bindPath, JsonPrimitive(if (step % 1.0 == 0.0) next.roundToInt() else next))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = scheme.onSurface, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.primary,
                    modifier = Modifier.widthIn(min = 36.dp),
                    textAlign = TextAlign.Center,
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .lastChatBouncyPressScale(plusInt, pressedScale = 0.85f)
                        .clip(CircleShape)
                        .background(scheme.primaryContainer)
                        .clickable(enabled = current + step <= maxVal + 0.0001, interactionSource = plusInt, indication = null) {
                            haptics.perform(HapticPattern.Tick)
                            val next = (current + step).coerceIn(minVal, maxVal)
                            ctx.onUpdateData(bindPath, JsonPrimitive(if (step % 1.0 == 0.0) next.roundToInt() else next))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = scheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

private fun formatChecklistAmount(amount: Double, currency: String): String {
    val isWhole = amount % 1.0 == 0.0
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = if (isWhole) 0 else 2
        maximumFractionDigits = 2
    }
    val numStr = nf.format(amount)
    val cur = currency.trim()
    return when (cur.uppercase()) {
        "" -> numStr
        "USD", "$" -> "$$numStr"
        "EUR", "€" -> "€$numStr"
        "GBP", "£" -> "£$numStr"
        "JPY", "¥" -> "¥$numStr"
        else -> "$numStr $cur"
    }
}

/**
 * Interactive LastChat editorial checklist supporting:
 * - Budget / PC Builder mode: circular checkboxes, optional strikethrough, right-aligned prices,
 *   and live computed total sum + `"X of Y selected"` footer.
 * - Live Task Manager mode: remaining count pill, animated strikethrough, live add-task pill input,
 *   and discreet per-row delete action.
 */
@Composable
private fun A2uiChecklistNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberPremiumHaptics()

    val bindPath = node.props.stringOrNull("bind")
        ?: A2uiDataModel.extractBindingPath(node.props["items"], bindScope)
        ?: "/checklist_${node.id}"

    val boundArray = A2uiDataModel.getAtPointer(ctx.dataModel, bindPath, bindScope) as? JsonArray
    val fallbackArray = node.props["items"] as? JsonArray
    val rawArray = boundArray ?: fallbackArray ?: JsonArray(emptyList())
    val items = rawArray.mapNotNull { it as? JsonObject }

    val strikeChecked = node.props.booleanOrNull("strikeChecked") ?: true
    val allowAdd = node.props.booleanOrNull("allowAdd") ?: false
    val allowDelete = node.props.booleanOrNull("allowDelete") ?: false
    val showRemaining = node.props.booleanOrNull("showRemaining") ?: false
    val hasAnyAmount = items.any { it.doubleOrNull("amount") != null || it.doubleOrNull("price") != null }
    val showTotal = node.props.booleanOrNull("showTotal") ?: hasAnyAmount
    val currency = node.props.stringOrNull("currency").orEmpty()
    val totalLabel = node.props.stringOrNull("totalLabel") ?: "Total"
    val addPlaceholder = node.props.stringOrNull("addPlaceholder") ?: "Add a task..."
    val addButtonLabel = node.props.stringOrNull("addButtonLabel") ?: "Add"

    var draftText by remember(node.id) { mutableStateOf("") }

    fun ensureArraySeeded(): JsonArray {
        if (boundArray == null && fallbackArray != null) {
            ctx.onUpdateData(bindPath, fallbackArray)
            return fallbackArray
        }
        return rawArray
    }

    fun toggleItem(index: Int, currentChecked: Boolean) {
        val source = ensureArraySeeded()
        val itemObj = source.getOrNull(index) as? JsonObject ?: return
        val updatedObj = JsonObject(itemObj + ("checked" to JsonPrimitive(!currentChecked)))
        val nextList = source.toMutableList().apply { this[index] = updatedObj }
        haptics.perform(HapticPattern.Pop)
        ctx.onUpdateData(bindPath, JsonArray(nextList))
    }

    fun addItem() {
        val text = draftText.trim()
        if (text.isBlank()) return
        ensureArraySeeded()
        haptics.perform(HapticPattern.Pop)
        val newItem = buildJsonObject {
            put("id", JsonPrimitive("item_${System.currentTimeMillis()}"))
            put("label", JsonPrimitive(text))
            put("checked", JsonPrimitive(false))
        }
        ctx.onAppendArray(bindPath, newItem)
        draftText = ""
    }

    fun deleteItem(index: Int) {
        ensureArraySeeded()
        haptics.perform(HapticPattern.Cancel)
        ctx.onRemoveArray(bindPath, index)
    }

    val checkedCount = items.count { it.booleanOrNull("checked") == true }
    val remainingCount = (items.size - checkedCount).coerceAtLeast(0)
    val selectedTotal = items.sumOf { item ->
        if (item.booleanOrNull("checked") == true) {
            item.doubleOrNull("amount") ?: item.doubleOrNull("price") ?: 0.0
        } else 0.0
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showRemaining) {
            val remainingTone = rememberA2uiToneColors(if (remainingCount == 0 && items.isNotEmpty()) "success" else "primary")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = AppShapes.ButtonPill,
                    color = remainingTone.container,
                    border = BorderStroke(0.5.dp, remainingTone.border),
                ) {
                    Text(
                        text = if (remainingCount == 0 && items.isNotEmpty()) "All done" else "$remainingCount remaining",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = remainingTone.content,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { idx, item ->
                val checked = item.booleanOrNull("checked") ?: false
                val itemLabel = A2uiDataModel.resolveString(item["label"] ?: item["title"], ctx.dataModel, bindScope)
                val itemSubtitle = A2uiDataModel.resolveString(item["subtitle"] ?: item["description"], ctx.dataModel, bindScope)
                val itemAmount = item.doubleOrNull("amount") ?: item.doubleOrNull("price")
                val rowInteraction = remember { MutableInteractionSource() }
                val ringColor by animateColorAsState(
                    targetValue = if (checked) scheme.primary else scheme.outline.copy(alpha = 0.65f),
                    label = "a2ui_cl_ring",
                )
                val textColor by animateColorAsState(
                    targetValue = if (checked && strikeChecked) scheme.onSurfaceVariant.copy(alpha = 0.72f) else scheme.onSurface,
                    label = "a2ui_cl_text",
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .lastChatPressScale(rowInteraction, pressedScale = 0.985f)
                        .clickable(interactionSource = rowInteraction, indication = null) {
                            toggleItem(idx, checked)
                        }
                        .padding(vertical = 10.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (checked) scheme.primary else Color.Transparent)
                            .border(1.5.dp, ringColor, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (checked) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = itemLabel,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Medium,
                                textDecoration = if (checked && strikeChecked) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            color = textColor,
                        )
                        if (itemSubtitle.isNotBlank()) {
                            Text(
                                text = itemSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (itemAmount != null || allowDelete) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (itemAmount != null) {
                                Text(
                                    text = formatChecklistAmount(itemAmount, currency),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (checked) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.55f),
                                )
                            }

                            if (allowDelete) {
                                val delInteraction = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .lastChatBouncyPressScale(delInteraction, pressedScale = 0.85f)
                                        .clip(CircleShape)
                                        .clickable(interactionSource = delInteraction, indication = null) {
                                            deleteItem(idx)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete",
                                        tint = scheme.onSurfaceVariant.copy(alpha = 0.72f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (idx < items.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = scheme.outlineVariant.copy(alpha = 0.22f),
                    )
                }
            }
        }

        if (showTotal && items.isNotEmpty()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = scheme.outlineVariant.copy(alpha = 0.34f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = totalLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface,
                    )
                    Text(
                        text = "$checkedCount of ${items.size} selected",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = formatChecklistAmount(selectedTotal, currency),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                )
            }
        }

        if (allowAdd) {
            Spacer(modifier = Modifier.height(2.dp))
            OutlinedTextField(
                value = draftText,
                onValueChange = { draftText = it },
                placeholder = { Text(addPlaceholder, style = MaterialTheme.typography.bodyMedium) },
                singleLine = true,
                shape = AppShapes.InputField,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { addItem() }),
                modifier = Modifier.fillMaxWidth(),
            )
            val addInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = { addItem() },
                enabled = draftText.isNotBlank(),
                shape = AppShapes.ButtonPill,
                interactionSource = addInteraction,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .lastChatPressScale(addInteraction, pressedScale = 0.97f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = addButtonLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
}

/**
 * Borderless editorial photo bento grid (`20.dp` outer clip, `4.dp` gaps, 1 / 2 / 3+ layout
 * with `+N` overflow badge and pinch-to-zoom via `ZoomableAsyncImage`).
 */
@Composable
private fun A2uiPhotoCollageNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val rawImages = (A2uiDataModel.resolveElement(node.props["images"], ctx.dataModel, bindScope) as? JsonArray)
        .orEmpty()
    val photos = rawImages.mapNotNull { el ->
        when (el) {
            is JsonPrimitive -> el.contentOrNull?.takeIf { isSafeA2uiUrl(it, allowDataImage = true) }?.let { Triple(it, null as String?, null as String?) }
            is JsonObject -> {
                val url = A2uiDataModel.resolveString(el["url"] ?: el["src"], ctx.dataModel, bindScope)
                if (!isSafeA2uiUrl(url, allowDataImage = true)) null
                else {
                    val badge = A2uiDataModel.resolveString(el["badge"] ?: el["source"], ctx.dataModel, bindScope).takeIf { it.isNotBlank() }
                    val alt = A2uiDataModel.resolveString(el["caption"] ?: el["alt"], ctx.dataModel, bindScope).takeIf { it.isNotBlank() }
                    Triple(url, badge, alt)
                }
            }
            else -> null
        }
    }
    if (photos.isEmpty()) return

    val failedUrls = remember(photos) { mutableStateListOf<String>() }
    val loadedUrls = remember(photos) { mutableStateMapOf<String, Boolean>() }
    val visiblePhotos = photos.filterNot { it.first in failedUrls }
    if (visiblePhotos.isEmpty()) return

    val outerRadius = concentricChildRadius(fallback = 20.dp, minRadius = 16.dp)
    val gap = 4.dp

    @Composable
    fun PhotoTile(
        url: String,
        badge: String?,
        alt: String?,
        overflowCount: Int = 0,
        allowFitForPortraits: Boolean = false,
        tileModifier: Modifier,
    ) {
        Box(modifier = tileModifier) {
            A2uiSmartImage(
                url = url,
                contentDescription = alt,
                preferFitWhileLoading = false,
                allowFitForPortraits = allowFitForPortraits,
                fitPaddingDp = 0,
                onStatusChange = { status ->
                    when (status) {
                        A2uiImageStatus.Loaded -> loadedUrls[url] = true
                        A2uiImageStatus.Failed -> if (url !in failedUrls) failedUrls.add(url)
                        A2uiImageStatus.Loading -> Unit
                    }
                },
                modifier = Modifier.matchParentSize(),
            )
            if (!badge.isNullOrBlank() && loadedUrls[url] == true) {
                Surface(
                    shape = AppShapes.ButtonPill,
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
            if (overflowCount > 0 && loadedUrls[url] == true) {
                Surface(
                    shape = AppShapes.ButtonPill,
                    color = Color.Black.copy(alpha = 0.68f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                ) {
                    Text(
                        text = "+$overflowCount",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .a2uiMorphSize()
            .clip(RoundedCornerShape(outerRadius)),
    ) {
        when (visiblePhotos.size) {
            1 -> {
                val (url, badge, alt) = visiblePhotos[0]
                PhotoTile(
                    url = url,
                    badge = badge,
                    alt = alt,
                    allowFitForPortraits = true,
                    tileModifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f),
                )
            }
            2 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(188.dp),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    visiblePhotos.forEach { (url, badge, alt) ->
                        PhotoTile(
                            url = url,
                            badge = badge,
                            alt = alt,
                            tileModifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
            else -> {
                val overflow = (visiblePhotos.size - 3).coerceAtLeast(0)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    PhotoTile(
                        url = visiblePhotos[0].first,
                        badge = visiblePhotos[0].second,
                        alt = visiblePhotos[0].third,
                        tileModifier = Modifier
                            .weight(1.35f)
                            .fillMaxHeight(),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        PhotoTile(
                            url = visiblePhotos[1].first,
                            badge = visiblePhotos[1].second,
                            alt = visiblePhotos[1].third,
                            tileModifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                        PhotoTile(
                            url = visiblePhotos[2].first,
                            badge = visiblePhotos[2].second,
                            alt = visiblePhotos[2].third,
                            overflowCount = overflow,
                            tileModifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Borderless editorial product / media / recommendation card (vertical hero or compact horizontal
 * thumbnail row) with aspect-aware image framing, graceful broken-image collapse, full-width
 * non-crushed titles, semantic badge, expandable description, crisp spec bullets, and bold price.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun A2uiShowcaseCardNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isCompactCol = LocalA2uiCompactColumn.current
    val layout = node.props.stringOrNull("layout")?.lowercase() ?: "vertical"
    val imageUrl = A2uiDataModel.resolveString(node.props["image"] ?: node.props["imageUrl"], ctx.dataModel, bindScope)
    val validImage = imageUrl.takeIf { isSafeA2uiUrl(it, allowDataImage = true) }
    var imageStatus by remember(validImage) {
        mutableStateOf(if (validImage != null) A2uiImageStatus.Loading else A2uiImageStatus.Failed)
    }
    val showImage = validImage != null && imageStatus != A2uiImageStatus.Failed

    val imageScale = node.props.stringOrNull("imageScale") ?: node.props.stringOrNull("fit")
    val imageBadge = A2uiDataModel.resolveString(node.props["imageBadge"] ?: node.props["source"], ctx.dataModel, bindScope)
    val title = A2uiDataModel.resolveString(node.props["title"], ctx.dataModel, bindScope)
    val subtitle = A2uiDataModel.resolveString(node.props["subtitle"], ctx.dataModel, bindScope)
    val badge = A2uiDataModel.resolveString(node.props["badge"], ctx.dataModel, bindScope)
    val badgeTone = rememberA2uiToneColors(node.props.stringOrNull("badgeTone") ?: "primary")
    val description = A2uiDataModel.resolveString(node.props["description"], ctx.dataModel, bindScope)
    val effectiveSubtitle = if (description.isNotBlank()) subtitle else ""
    val effectiveDescription = description.ifBlank { if (layout == "horizontal") subtitle else "" }
    val baseVerticalSubtitle = if (description.isBlank()) subtitle else effectiveSubtitle
    val verticalSubtitle = remember(showImage, imageBadge, baseVerticalSubtitle, title) {
        if (!showImage && imageBadge.isNotBlank() &&
            !baseVerticalSubtitle.contains(imageBadge, ignoreCase = true) &&
            !title.contains(imageBadge, ignoreCase = true)
        ) {
            if (baseVerticalSubtitle.isBlank()) imageBadge else "$imageBadge · $baseVerticalSubtitle"
        } else {
            baseVerticalSubtitle
        }
    }
    val bulletsTitle = A2uiDataModel.resolveString(node.props["bulletsTitle"] ?: node.props["bullets_title"], ctx.dataModel, bindScope)
    val bullets = A2uiDataModel.resolveStringList(node.props["bullets"] ?: node.props["specs"], ctx.dataModel, bindScope).take(6)
    val price = A2uiDataModel.resolveString(node.props["price"], ctx.dataModel, bindScope)
    val priceSubtitle = A2uiDataModel.resolveString(node.props["priceSubtitle"], ctx.dataModel, bindScope)
    val verticalAspect = when (node.props.stringOrNull("imageAspect")?.trim()?.lowercase()) {
        "1:1", "square" -> 1f
        "16:9", "wide" -> 16f / 9f
        "16:10" -> 16f / 10f
        "4:3" -> 4f / 3f
        else -> if (isCompactCol) 4f / 3f else 16f / 9f
    }
    val action = node.props["action"]

    val interaction = remember { MutableInteractionSource() }
    val clickMod = if (action != null) {
        Modifier
            .lastChatPressScale(interaction, pressedScale = 0.98f)
            .clickable(interactionSource = interaction, indication = null) {
                ctx.onAction(action, bindScope)
            }
    } else Modifier

    if (layout == "horizontal") {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .a2uiMorphSize()
                .then(clickMod),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (showImage) {
                A2uiSmartImage(
                    url = validImage,
                    contentDescription = title.ifBlank { null },
                    scaleOverride = imageScale,
                    preferFitWhileLoading = true,
                    allowFitForPortraits = true,
                    fitPaddingDp = 4,
                    onStatusChange = { imageStatus = it },
                    modifier = Modifier
                        .width(96.dp)
                        .height(104.dp)
                        .clip(RoundedCornerShape(18.dp)),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (badge.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = badgeTone.container,
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = badgeTone.content,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                if (title.isNotBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (effectiveSubtitle.isNotBlank()) {
                    Text(
                        text = effectiveSubtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (effectiveDescription.isNotBlank()) {
                    A2uiExpandableText(
                        text = effectiveDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface.copy(alpha = 0.88f),
                        collapsedMaxLines = 6,
                    )
                }
                if (bulletsTitle.isNotBlank()) {
                    Text(
                        text = bulletsTitle,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface,
                    )
                }
                if (bullets.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        bullets.forEachIndexed { bIdx, bullet ->
                            key(bIdx) {
                                Row(
                                    modifier = Modifier.a2uiStreamingReveal(ctx.isStreaming),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(
                                        text = "•",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.primary,
                                    )
                                    Text(
                                        text = bullet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSurface.copy(alpha = 0.88f),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
                if (price.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = price,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                        )
                        if (priceSubtitle.isNotBlank()) {
                            Text(
                                text = priceSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .a2uiMorphSize()
                .then(clickMod),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showImage) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(verticalAspect)
                        .clip(RoundedCornerShape(16.dp)),
                ) {
                    A2uiSmartImage(
                        url = validImage,
                        contentDescription = title.ifBlank { null },
                        scaleOverride = imageScale,
                        preferFitWhileLoading = false,
                        allowFitForPortraits = true,
                        fitPaddingDp = 0,
                        onStatusChange = { imageStatus = it },
                        modifier = Modifier.matchParentSize(),
                    )
                    if (imageBadge.isNotBlank() && imageStatus == A2uiImageStatus.Loaded) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.64f),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp),
                        ) {
                            Text(
                                text = imageBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = if (isCompactCol) {
                        MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    } else {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    },
                    color = scheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (badge.isNotBlank() || verticalSubtitle.isNotBlank()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (badge.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = badgeTone.container,
                            border = BorderStroke(0.5.dp, badgeTone.border),
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = badgeTone.content,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (verticalSubtitle.isNotBlank()) {
                        Text(
                            text = verticalSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (description.isNotBlank()) {
                A2uiExpandableText(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface.copy(alpha = 0.88f),
                    collapsedMaxLines = if (isCompactCol) 4 else 6,
                )
            }

            if (bulletsTitle.isNotBlank()) {
                Text(
                    text = bulletsTitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface,
                )
            }

            if (bullets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    bullets.forEachIndexed { bIdx, bullet ->
                        key(bIdx) {
                            Row(
                                modifier = Modifier.a2uiStreamingReveal(ctx.isStreaming),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant,
                                )
                                Text(
                                    text = bullet,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurface.copy(alpha = 0.90f),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            if (price.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = price,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface,
                    )
                    if (priceSubtitle.isNotBlank()) {
                        Text(
                            text = priceSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// TIER 3 — SANDBOXED WEBCANVAS & MCP APPS
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun A2uiWebCanvasNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    isMcpApp: Boolean,
    modifier: Modifier,
) {
    val html = A2uiDataModel.resolveString(node.props["html"], ctx.dataModel, bindScope)
    if (html.isBlank()) return
    val title = A2uiDataModel.resolveString(node.props["title"], ctx.dataModel, bindScope).takeIf { it.isNotBlank() }
    val height = node.props.intOrNull("height")
    val serverId = node.props.stringOrNull("serverId") ?: when (val s = ctx.surface.source) {
        is A2uiSurfaceSource.McpApp -> s.serverId
        is A2uiSurfaceSource.McpA2ui -> s.serverId
        else -> null
    }

    A2uiSandboxedWebCanvas(
        surfaceId = ctx.surface.surfaceId,
        rawHtml = html,
        title = title,
        isMcpApp = isMcpApp,
        mcpServerId = serverId,
        initialData = node.props["initialToolResult"] ?: ctx.dataModel,
        requestedHeightDp = height,
        isStreaming = ctx.isStreaming,
        onAction = ctx.onWebAction,
        onStateChange = ctx.onUpdateData,
        onRequestAiTurn = ctx.onRequestAiTurn,
        onMcpToolCall = ctx.onMcpToolCall,
        onCopy = ctx.onCopy,
        onToast = ctx.onToast,
        modifier = modifier,
    )
}


@Composable
private fun A2uiSourceCardNode(
    node: A2uiComponentNode,
    ctx: A2uiRenderContext,
    bindScope: A2uiBindScope,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val convName = A2uiDataModel.resolveString(
        node.props["conv_name"] ?: node.props["convName"] ?: node.props["title"],
        ctx.dataModel,
        bindScope,
    ).trim().ifBlank { "Conversation" }
    val turnNo = A2uiDataModel.resolveString(
        node.props["turn_no"] ?: node.props["turnNo"],
        ctx.dataModel,
        bindScope,
    ).trim()
    val timestamp = A2uiDataModel.resolveString(
        node.props["timestamp"],
        ctx.dataModel,
        bindScope,
    ).trim()
    val snippet = A2uiDataModel.resolveString(
        node.props["snippet"] ?: node.props["text"],
        ctx.dataModel,
        bindScope,
    ).trim()
    val convId = A2uiDataModel.resolveString(
        node.props["conv_id"] ?: node.props["convId"],
        ctx.dataModel,
        bindScope,
    ).trim()
    val msgId = A2uiDataModel.resolveString(
        node.props["msg_id"] ?: node.props["msgId"],
        ctx.dataModel,
        bindScope,
    ).trim().takeIf { it.isNotBlank() }

    val subtitle = buildString {
        if (turnNo.isNotBlank()) append("Turn $turnNo")
        if (turnNo.isNotBlank() && timestamp.isNotBlank()) append(" · ")
        if (timestamp.isNotBlank()) append(timestamp)
    }
    val canJump = convId.isNotBlank() && !msgId.isNullOrBlank()
    val disabledReason = when {
        convId.isBlank() -> "Conversation ID missing"
        msgId.isNullOrBlank() -> "Message ID missing — cannot jump to turn"
        else -> null
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = convName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (snippet.isNotBlank()) {
                Text(
                    text = snippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (disabledReason != null) {
                    Text(
                        text = disabledReason,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                androidx.compose.material3.FilledTonalButton(
                    enabled = canJump,
                    onClick = {
                        val actionObj = kotlinx.serialization.json.buildJsonObject {
                            put("type", kotlinx.serialization.json.JsonPrimitive("navigate_chat"))
                            put("conv_id", kotlinx.serialization.json.JsonPrimitive(convId))
                            if (msgId != null) {
                                put("msg_id", kotlinx.serialization.json.JsonPrimitive(msgId))
                            }
                        }
                        ctx.onAction(actionObj, bindScope)
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Jump to source",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}
