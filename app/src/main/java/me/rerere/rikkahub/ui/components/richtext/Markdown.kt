package me.rerere.rikkahub.ui.components.richtext

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import android.content.Intent
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.core.net.toUri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.isActive
import me.rerere.rikkahub.data.datastore.RpStyleRule
import me.rerere.rikkahub.data.datastore.getEffectiveDisplaySetting
import me.rerere.rikkahub.ui.components.table.DataTable
import me.rerere.rikkahub.ui.theme.AppShapes
import me.rerere.rikkahub.ui.components.chat.chatImageOutline
import me.rerere.rikkahub.ui.theme.LocalOpticalFrame
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.utils.BidiDirection
import me.rerere.rikkahub.utils.appLocale
import me.rerere.rikkahub.utils.resolveBidiDirection
import me.rerere.rikkahub.utils.toDp
import me.rerere.rikkahub.ui.components.ui.FileActionBottomSheet
import me.rerere.rikkahub.ui.components.ui.LocalRequestFileAction
import me.rerere.rikkahub.utils.looksLikeLocalFileTarget
import me.rerere.rikkahub.utils.resolveLocalFileTarget
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import org.intellij.markdown.IElementType
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.LeafASTNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMTokenTypes
import org.intellij.markdown.parser.MarkdownParser

private val flavour by lazy {
    ChatMarkdownFlavour()
}

private val parser by lazy {
    MarkdownParser(flavour)
}

/**
 * Maximum content length that is still parsed synchronously on the UI thread for complete
 * (non-streaming) messages. Realistic assistant/tool messages are far below this; the cap only
 * exists as a safety valve so a single pathologically huge message (e.g. a large embedded base64
 * blob) can still fall back to background parsing instead of risking a long UI-thread hang.
 */
private const val SYNC_PARSE_MAX_LENGTH = 200_000

private const val MARKDOWN_AST_CACHE_SIZE = 64
// Bound both source and preprocessed strings when expansion creates multiple prefixes.
private const val MARKDOWN_AST_CACHE_CHAR_BUDGET = 512_000
private const val MARKDOWN_AST_CACHE_MAX_ENTRY_LENGTH = 64_000
private var markdownAstCacheChars = 0

/**
 * Process-wide LRU cache of parsed markdown ASTs keyed by the raw (pre-`preProcess`) content.
 *
 * This lets [MarkdownBlock] parse a complete message synchronously on first composition (so the
 * item has its correct height immediately, avoiding a scroll-anchor "jump"). Repeated compositions
 * reuse cached ASTs for bounded message content; very large expanded messages are excluded to keep
 * them from displacing the previews of the rest of the conversation.
 */
private val markdownAstCache = LinkedHashMap<String, Pair<String, ASTNode>>(
    16, 0.75f, /* accessOrder = */ true
)

private fun parseMarkdownCached(content: String): Pair<String, ASTNode> {
    synchronized(markdownAstCache) { markdownAstCache[content] }?.let { return it }
    // Parsing a large edited message must not hold the cache lock while another
    // message animates on the UI thread. Each parse owns its parser state.
    val preprocessed = preProcess(content)
    val astTree = MarkdownParser(ChatMarkdownFlavour())
        .buildMarkdownTreeFromString(preprocessed)
    val result = preprocessed to astTree
    if (content.length > MARKDOWN_AST_CACHE_MAX_ENTRY_LENGTH) return result
    return synchronized(markdownAstCache) {
        markdownAstCache[content] ?: result.also {
            markdownAstCache[content] = it
            markdownAstCacheChars += content.length + preprocessed.length
            val entries = markdownAstCache.entries.iterator()
            while (entries.hasNext() &&
                (markdownAstCache.size > MARKDOWN_AST_CACHE_SIZE ||
                    markdownAstCacheChars > MARKDOWN_AST_CACHE_CHAR_BUDGET)
            ) {
                val entry = entries.next()
                markdownAstCacheChars -= entry.key.length + entry.value.first.length
                entries.remove()
            }
        }
    }
}

private fun isIgnorableMarkdownNode(node: ASTNode): Boolean =
    node.type == MarkdownTokenTypes.EOL || node.type == MarkdownTokenTypes.WHITE_SPACE

/** Code, images, tables, and display math that should read as their own message bubble. */
internal fun isStandaloneRichMarkdownNode(node: ASTNode, content: String = ""): Boolean {
    return when (node.type) {
        MarkdownElementTypes.CODE_BLOCK,
        MarkdownElementTypes.CODE_FENCE,
        GFMElementTypes.TABLE,
        GFMElementTypes.BLOCK_MATH,
        MarkdownElementTypes.IMAGE -> true
        MarkdownElementTypes.HTML_BLOCK -> isHtmlImageBlock(node, content)
        MarkdownElementTypes.PARAGRAPH -> {
            val meaningful = node.children.filterNot(::isIgnorableMarkdownNode)
            meaningful.size == 1 && meaningful[0].type == MarkdownElementTypes.IMAGE
        }
        else -> false
    }
}

/** One draw unit inside a grouped bubble: a whole block, or a prose slice around an image. */
internal sealed interface MarkdownBubblePiece {
    val anchor: ASTNode
    fun isStandalone(content: String): Boolean
}

internal data class MarkdownWholePiece(val node: ASTNode) : MarkdownBubblePiece {
    override val anchor: ASTNode get() = node
    override fun isStandalone(content: String): Boolean = isStandaloneRichMarkdownNode(node, content)
}

/** Inline children of one paragraph, kept together so bold and links still flow. */
internal data class MarkdownInlineSlice(
    val paragraph: ASTNode,
    val children: List<ASTNode>,
) : MarkdownBubblePiece {
    override val anchor: ASTNode get() = paragraph
    override fun isStandalone(content: String): Boolean = false
}

private val HTML_IMAGE_BLOCK = Regex("""(?is)\A\s*(?:<img\b[^>]*>\s*)+\z""")

private fun isHtmlImageBlock(node: ASTNode, content: String): Boolean {
    if (content.isEmpty()) return false
    val end = node.endOffset.coerceAtMost(content.length)
    val start = node.startOffset.coerceIn(0, end)
    if (start >= end) return false
    return HTML_IMAGE_BLOCK.matches(content.substring(start, end))
}

/**
 * A paragraph that mixes text with an image is not a single rich block, so the
 * image used to stay in the prose bubble. Break those images out. Image-only
 * paragraphs stay whole.
 */
private fun expandMarkdownBubblePiece(node: ASTNode, content: String): List<MarkdownBubblePiece> {
    if (node.type != MarkdownElementTypes.PARAGRAPH || isStandaloneRichMarkdownNode(node, content)) {
        return listOf(MarkdownWholePiece(node))
    }
    if (node.children.none { it.type == MarkdownElementTypes.IMAGE }) {
        return listOf(MarkdownWholePiece(node))
    }
    val pieces = mutableListOf<MarkdownBubblePiece>()
    val buffer = mutableListOf<ASTNode>()
    fun flush() {
        val start = buffer.indexOfFirst { !isIgnorableMarkdownNode(it) }
        if (start >= 0) {
            val end = buffer.indexOfLast { !isIgnorableMarkdownNode(it) }
            pieces += MarkdownInlineSlice(node, buffer.subList(start, end + 1).toList())
        }
        buffer.clear()
    }
    node.children.forEach { child ->
        if (child.type == MarkdownElementTypes.IMAGE) {
            flush()
            pieces += MarkdownWholePiece(child)
        } else {
            buffer += child
        }
    }
    flush()
    return pieces
}

/** Consecutive prose stays one bubble. Each rich block is its own bubble, in order. */
internal fun groupMarkdownBubbleRuns(children: List<ASTNode>, content: String): List<List<MarkdownBubblePiece>> {
    val pieces = children.flatMap { child ->
        if (isIgnorableMarkdownNode(child)) emptyList() else expandMarkdownBubblePiece(child, content)
    }
    val runs = mutableListOf<MutableList<MarkdownBubblePiece>>()
    pieces.forEach { piece ->
        if (piece.isStandalone(content) || runs.isEmpty() || runs.last().any { it.isStandalone(content) }) {
            runs.add(mutableListOf(piece))
        } else {
            runs.last().add(piece)
        }
    }
    return runs
}

/**
 * Set while a grouped bubble run is drawing. Padding that looks at the AST
 * sibling must not add a gap when that sibling was moved into the next bubble.
 */
private val LocalBubbleRunAnchor = staticCompositionLocalOf<ASTNode?> { null }
private val LocalBubbleRunFollowed = staticCompositionLocalOf<Boolean?> { null }

@Composable
private fun ASTNode.hasFollowingContentInBubble(): Boolean {
    val anchor = LocalBubbleRunAnchor.current
    val followed = LocalBubbleRunFollowed.current
    if (anchor != null && followed != null && this === anchor) return followed
    return nextRenderableSibling() != null
}

/** How many grouped bubbles [content] becomes. Blank content is zero. */
internal fun markdownBubbleRunCount(content: String): Int {
    if (content.isBlank()) return 0
    val (preprocessed, ast) = parseMarkdownCached(content)
    return groupMarkdownBubbleRuns(ast.children, preprocessed).size.coerceAtLeast(1)
}

/** Intrinsic pixel dimensions of an image, used to reserve its layout box before it decodes. */
private data class ImageDisplayInfo(val widthPx: Int, val heightPx: Int) {
    val aspectRatio: Float get() = widthPx.toFloat() / heightPx.toFloat()
}

/**
 * Cache of known image dimensions, keyed by model string. Populated either synchronously (local
 * files, via a header-only decode) or lazily when a remote image finishes loading.
 */
private val imageDisplayInfoCache = java.util.concurrent.ConcurrentHashMap<String, ImageDisplayInfo>()

/**
 * Best-effort intrinsic dimensions for [model], used to reserve the correct box for an image
 * *before* it decodes. Without this an image renders at its placeholder height and then jumps to
 * full size once loaded, shoving the LazyColumn scroll anchor (a visible "jump" when scrolling up
 * into a message that contains an image).
 *
 * For local `file://`, absolute-path and `content://` sources the size is read synchronously from
 * the image header (only bounds are decoded, not the pixels — cheap). Remote sources return a
 * previously learned size if available, otherwise null (we can't cheaply probe them).
 */
private fun resolveImageDisplayInfo(context: Context, model: String?): ImageDisplayInfo? {
    if (model.isNullOrBlank()) return null
    imageDisplayInfoCache[model]?.let { return it }
    val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    try {
        when {
            model.startsWith("file://") || model.startsWith("/") -> {
                val path = if (model.startsWith("file://")) model.toUri().path else model
                if (path != null) android.graphics.BitmapFactory.decodeFile(path, options)
            }

            model.startsWith("content://") -> {
                context.contentResolver.openInputStream(model.toUri())?.use { stream ->
                    android.graphics.BitmapFactory.decodeStream(stream, null, options)
                }
            }

            else -> return null
        }
    } catch (_: Throwable) {
        return null
    }
    if (options.outWidth <= 0 || options.outHeight <= 0) return null
    val info = ImageDisplayInfo(options.outWidth, options.outHeight)
    imageDisplayInfoCache[model] = info
    return info
}

private val INLINE_LATEX_REGEX = Regex("\\\\\\((.+?)\\\\\\)")
private val BLOCK_LATEX_REGEX = Regex("\\\\\\[(.+?)\\\\\\]", RegexOption.DOT_MATCHES_ALL)
// Matches <think>...</think> or <thinking>...</thinking> with optional closing tag
val THINKING_REGEX = Regex("<think(?:ing)?>([\\s\\S]*?)(?:</think(?:ing)?>|$)", RegexOption.DOT_MATCHES_ALL)
// Matches orphaned closing tags: content followed by </think> or </thinking> without opening tag
private val ORPHAN_CLOSE_TAG_REGEX = Regex("^([\\s\\S]*?)</think(?:ing)?>", RegexOption.DOT_MATCHES_ALL)
private val CODE_BLOCK_REGEX = Regex("```[\\s\\S]*?```|`[^`\n]*`", RegexOption.DOT_MATCHES_ALL)
private val BREAK_LINE_REGEX = Regex("(?i)<br\\s*/?>")
private val MATH_BLOCK_REGEX = Regex("\\$\\$[\\s\\S]*?\\$\\$|\\$[^$\\n]+?\\$")
private val HIGHLIGHT_MARKDOWN_REGEX = Regex("(?<![=\\\\])==(?![=\\s])([^=]+?)(?<![\\s=\\\\])==(?!=)")
private val UNDERLINE_MARKDOWN_REGEX = Regex("(?<![\\+\\\\])\\+\\+(?![\\+\\s])([^\\+]+?)(?<![\\s\\+\\\\])\\+\\+(?!\\+)")
private val HTML_OPEN_TAG_REGEX = Regex("""^<([a-zA-Z0-9]+)(?:\s+([^>]*))?>$""")
private val HTML_CLOSE_TAG_REGEX = Regex("""^</([a-zA-Z0-9]+)\s*>$""")
private val KNOWN_INLINE_TAGS = setOf(
    "u", "ins", "mark", "b", "strong", "i", "em", "s", "del", "strike",
    "sub", "sup", "small", "code", "span", "font"
)

private data class OpenHtmlTag(
    val tagName: String,
    val startOffset: Int,
    val style: SpanStyle,
)

private class InlineHtmlStyleContext {
    val openTags = mutableListOf<OpenHtmlTag>()

    fun open(tagName: String, startOffset: Int, style: SpanStyle) {
        openTags.add(OpenHtmlTag(tagName, startOffset, style))
    }

    fun close(tagName: String): OpenHtmlTag? {
        val index = openTags.indexOfLast { it.tagName.equals(tagName, ignoreCase = true) }
        return if (index >= 0) openTags.removeAt(index) else null
    }

    inline fun closeAllRemaining(endOffset: Int, onClosed: (SpanStyle, Int, Int) -> Unit) {
        for (i in openTags.indices.reversed()) {
            val tag = openTags[i]
            if (endOffset > tag.startOffset) {
                onClosed(tag.style, tag.startOffset, endOffset)
            }
        }
        openTags.clear()
    }
}

private fun parseInlineCssStyles(attrsString: String): Map<String, String> {
    if (attrsString.isBlank()) return emptyMap()
    val styleAttrRegex = Regex("""(?i)\bstyle\s*=\s*["']([^"']*)["']""")
    val styleMatch = styleAttrRegex.find(attrsString) ?: return emptyMap()
    val styleContent = styleMatch.groupValues[1]
    return styleContent.split(';')
        .mapNotNull { prop ->
            val colon = prop.indexOf(':')
            if (colon > 0) {
                val key = prop.substring(0, colon).trim().lowercase()
                val value = prop.substring(colon + 1).trim()
                key to value
            } else null
        }
        .toMap()
}

internal fun parseColorSafe(colorStr: String): Color? {
    val clean = colorStr.trim().removeSurrounding("\"", "").removeSurrounding("'", "")
    val hex = clean.removePrefix("#")
    if (clean.startsWith("#")) {
        when (hex.length) {
            6 -> {
                val rgb = hex.toLongOrNull(16) ?: return null
                return Color(0xFF000000 or rgb)
            }
            8 -> {
                val argb = hex.toLongOrNull(16) ?: return null
                return Color(argb)
            }
            3 -> {
                val r = hex.substring(0, 1).repeat(2)
                val g = hex.substring(1, 2).repeat(2)
                val b = hex.substring(2, 3).repeat(2)
                val rgb = "$r$g$b".toLongOrNull(16) ?: return null
                return Color(0xFF000000 or rgb)
            }
        }
    }
    return when (clean.lowercase()) {
        "red" -> Color.Red
        "green" -> Color.Green
        "blue" -> Color.Blue
        "yellow" -> Color.Yellow
        "cyan" -> Color.Cyan
        "magenta" -> Color.Magenta
        "black" -> Color.Black
        "white" -> Color.White
        "gray", "grey" -> Color.Gray
        else -> runCatching { Color(android.graphics.Color.parseColor(clean)) }.getOrNull()
    }
}

internal fun resolveInlineHtmlStyle(
    tagName: String,
    attrsString: String,
    colorScheme: ColorScheme,
    rpStyleRules: List<RpStyleRule>
): SpanStyle? {
    return when (tagName) {
        "mark" -> {
            val highlightRule = rpStyleRules.find { (it.pattern == "==" || it.pattern == "<mark>") && it.enabled }
            val customColor = highlightRule?.let { parseColorSafe(it.colorHex) }
            if (customColor != null) {
                SpanStyle(
                    background = customColor.copy(alpha = 0.25f),
                    color = customColor,
                    fontWeight = FontWeight.Medium
                )
            } else {
                val css = parseInlineCssStyles(attrsString)
                val cssBg = css["background-color"]?.let { parseColorSafe(it) }
                    ?: css["background"]?.let { parseColorSafe(it) }
                val cssFg = css["color"]?.let { parseColorSafe(it) }

                SpanStyle(
                    background = cssBg ?: colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    color = cssFg ?: colorScheme.onTertiaryContainer,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        "u", "ins" -> {
            val underlineRule = rpStyleRules.find { (it.pattern == "++" || it.pattern == "<u>") && it.enabled }
            val customColor = underlineRule?.let { parseColorSafe(it.colorHex) }
            val css = parseInlineCssStyles(attrsString)
            val cssColor = css["color"]?.let { parseColorSafe(it) }

            SpanStyle(
                textDecoration = TextDecoration.Underline,
                color = customColor ?: cssColor ?: Color.Unspecified
            )
        }

        "b", "strong" -> {
            val strongRule = rpStyleRules.find { it.pattern == "**" && it.enabled }
            val strongColor = strongRule?.let { parseColorSafe(it.colorHex) }
            SpanStyle(fontWeight = FontWeight.Bold, color = strongColor ?: Color.Unspecified)
        }

        "i", "em" -> {
            val emphRule = rpStyleRules.find { it.pattern == "*" && it.enabled }
            val emphColor = emphRule?.let { parseColorSafe(it.colorHex) }
            SpanStyle(fontStyle = FontStyle.Italic, color = emphColor ?: Color.Unspecified)
        }

        "s", "del", "strike" -> {
            val strikeRule = rpStyleRules.find { it.pattern == "~~" && it.enabled }
            val strikeColor = strikeRule?.let { parseColorSafe(it.colorHex) }
            SpanStyle(textDecoration = TextDecoration.LineThrough, color = strikeColor ?: Color.Unspecified)
        }

        "sub" -> {
            SpanStyle(baselineShift = BaselineShift.Subscript, fontSize = 0.8.em)
        }

        "sup" -> {
            SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = 0.8.em)
        }

        "small" -> {
            SpanStyle(fontSize = 0.85.em)
        }

        "code" -> {
            val codeRule = rpStyleRules.find { it.pattern == "`" && it.enabled }
            val codeColor = codeRule?.let { parseColorSafe(it.colorHex) }
            SpanStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 0.95.em,
                background = colorScheme.secondaryContainer.copy(alpha = 0.2f),
                color = codeColor ?: Color.Unspecified
            )
        }

        "span" -> {
            val css = parseInlineCssStyles(attrsString)
            val color = css["color"]?.let { parseColorSafe(it) }
            val bg = css["background-color"]?.let { parseColorSafe(it) } ?: css["background"]?.let { parseColorSafe(it) }
            val fontWeight = when (css["font-weight"]?.lowercase()) {
                "bold", "700", "800", "900" -> FontWeight.Bold
                "600" -> FontWeight.SemiBold
                "500" -> FontWeight.Medium
                else -> null
            }
            val fontStyle = if (css["font-style"]?.lowercase() == "italic") FontStyle.Italic else null
            val textDec = when (css["text-decoration"]?.lowercase()) {
                "underline" -> TextDecoration.Underline
                "line-through" -> TextDecoration.LineThrough
                else -> null
            }

            if (color != null || bg != null || fontWeight != null || fontStyle != null || textDec != null) {
                SpanStyle(
                    color = color ?: Color.Unspecified,
                    background = bg ?: Color.Unspecified,
                    fontWeight = fontWeight,
                    fontStyle = fontStyle,
                    textDecoration = textDec
                )
            } else null
        }

        "font" -> {
            val colorAttrRegex = Regex("""(?i)\bcolor\s*=\s*["']([^"']*)["']""")
            val colorVal = colorAttrRegex.find(attrsString)?.groupValues?.get(1)
            val color = colorVal?.let { parseColorSafe(it) }
            if (color != null) SpanStyle(color = color) else null
        }

        else -> null
    }
}

private const val LTR_ISOLATE = '\u2066'
private const val POP_DIRECTIONAL_ISOLATE = '\u2069'

/**
 * CompositionLocal for RP style rules - enables color customization throughout the markdown tree
 */
val LocalRpStyleRules = compositionLocalOf<List<RpStyleRule>> { emptyList() }

internal data class StreamingTextReveal(
    val ranges: List<StreamingSettleRange>,
    val nowMillis: Long,
    val color: Color,
    val smoothedCharsPerSecond: Float,
    val blurEnabled: Boolean,
)

internal data class StreamingRevealVisuals(
    val alpha: Float,
    val blurRadius: Float,
)

internal data class StreamingSettleRange(
    val startOffset: Int,
    val endOffset: Int,
    /** When the first character of the run was revealed. */
    val revealedAtMillis: Long,
    /**
     * When the last character was revealed. Characters in between are timed
     * linearly, so a run settles as a gradient: the newest end is the most
     * blurred / transparent and it eases toward the older, sharp start.
     */
    val revealedEndMillis: Long = revealedAtMillis,
) {
    /** Reveal time of the character at [offset] (linear across the run). */
    fun revealedAt(offset: Int): Long {
        val len = endOffset - startOffset
        if (len <= 1 || revealedEndMillis <= revealedAtMillis) return revealedEndMillis.coerceAtLeast(revealedAtMillis)
        val f = ((offset - startOffset).toFloat() / (len - 1)).coerceIn(0f, 1f)
        return revealedAtMillis + ((revealedEndMillis - revealedAtMillis) * f).toLong()
    }
}

/** Content offset where a still-streaming code fence's text ends (null outside one). */
internal val LocalCodeRevealAnchor = compositionLocalOf<Int?> { null }
internal val LocalStreamingTextReveal = compositionLocalOf<StreamingTextReveal?> { null }
val LocalMarkdownParagraphSpacing = compositionLocalOf { 4.dp }
val LocalMarkdownWorkspaceId = compositionLocalOf<String?> { null }

/**
 * Optical edge compensation for opaque full-bleed blocks (images, code blocks, tables)
 * nested inside message bubbles. GroupedMessageBubble pads its content 16.dp horizontally
 * but only 12.dp vertically, so a leading/trailing box would sit 4.dp closer to the bubble
 * edge top/bottom than to the sides. Boxes absorb that difference themselves so every
 * nested element keeps an even optical inset on all sides.
 */
private val BubbleEdgeCompensation =
    AppShapes.MessageBubblePaddingHorizontal - AppShapes.MessageBubblePaddingVertical

/**
 * Safely get color from RP style rule for a given pattern.
 * Returns null if pattern not found, not enabled, or color parsing fails.
 */
@Composable
private fun getRpColor(pattern: String): Color? {
    val rules = LocalRpStyleRules.current
    val rule = rules.find { it.pattern == pattern && it.enabled } ?: return null
    return parseColorSafe(rule.colorHex)
}

// Standard markdown patterns that are handled by the AST parser
private val STANDARD_PATTERNS = setOf(
    "*", "**", "~~", "`", "#", "##", "###", "####", "#####", "######", ">",
    "==", "++", "<mark>", "<u>"
)

/**
 * Append text to AnnotatedString.Builder, scanning for custom RP patterns.
 * Custom patterns are those NOT in STANDARD_PATTERNS (which are handled by the markdown AST).
 * For each custom pattern, builds a regex like `pattern(.+?)pattern` and applies the color.
 */
private fun AnnotatedString.Builder.appendTextWithCustomPatterns(
    text: String,
    rpStyleRules: List<RpStyleRule>
) {
    // Get custom patterns only (exclude standard markdown patterns)
    val customRules = rpStyleRules.filter { it.enabled && it.pattern !in STANDARD_PATTERNS }
    
    if (customRules.isEmpty()) {
        append(text)
        return
    }
    
    // Build a combined regex for all custom patterns
    // Each pattern matches: pattern + content + pattern (non-greedy)
    val patternRegexes = customRules.mapNotNull { rule ->
        val escaped = Regex.escape(rule.pattern)
        runCatching {
            val color = Color(android.graphics.Color.parseColor(rule.colorHex))
            Regex("$escaped(.+?)$escaped") to color
        }.getOrNull()
    }
    
    if (patternRegexes.isEmpty()) {
        append(text)
        return
    }
    
    // Find all matches from all patterns
    data class Match(val range: IntRange, val content: String, val color: Color)
    val allMatches = mutableListOf<Match>()
    
    patternRegexes.forEach { (regex, color) ->
        regex.findAll(text).forEach { matchResult ->
            allMatches.add(Match(
                range = matchResult.range,
                content = matchResult.groupValues[1],
                color = color
            ))
        }
    }
    
    // Sort by start position
    allMatches.sortBy { it.range.first }
    
    // Remove overlapping matches (keep earlier ones)
    val nonOverlapping = mutableListOf<Match>()
    var lastEnd = -1
    allMatches.forEach { match ->
        if (match.range.first > lastEnd) {
            nonOverlapping.add(match)
            lastEnd = match.range.last
        }
    }
    
    // Build the annotated string
    var currentIndex = 0
    nonOverlapping.forEach { match ->
        // Append text before this match
        if (match.range.first > currentIndex) {
            append(text.substring(currentIndex, match.range.first))
        }
        // Append the styled content (without the pattern delimiters)
        withStyle(SpanStyle(color = match.color)) {
            append(match.content)
        }
        currentIndex = match.range.last + 1
    }
    
    // Append remaining text
    if (currentIndex < text.length) {
        append(text.substring(currentIndex))
    }
}

// 预处理markdown内容
internal fun preProcess(content: String): String {
    // 先找出所有代码块的位置
    val codeBlocks = mutableListOf<IntRange>()
    CODE_BLOCK_REGEX.findAll(content).forEach { match ->
        codeBlocks.add(match.range)
    }

    // 检查位置是否在代码块内
    fun isInCodeBlock(position: Int): Boolean {
        return codeBlocks.any { range -> position in range }
    }

    // 替换行内公式 \( ... \) 到 $ ... $，但跳过代码块内的内容
    var result = INLINE_LATEX_REGEX.replace(content) { matchResult ->
        if (isInCodeBlock(matchResult.range.first)) {
            matchResult.value // 保持原样
        } else {
            "$" + matchResult.groupValues[1] + "$"
        }
    }

    // 替换块级公式 \[ ... \] 到 $$ ... $$，但跳过代码块内的内容
    result = BLOCK_LATEX_REGEX.replace(result) { matchResult ->
        if (isInCodeBlock(matchResult.range.first)) {
            matchResult.value // 保持原样
        } else {
            "$$" + matchResult.groupValues[1] + "$$"
        }
    }

    // 找出所有受保护的区域（代码块与公式）
    val protectedRanges = mutableListOf<IntRange>()
    CODE_BLOCK_REGEX.findAll(result).forEach { protectedRanges.add(it.range) }
    MATH_BLOCK_REGEX.findAll(result).forEach { protectedRanges.add(it.range) }

    fun isProtected(range: IntRange): Boolean {
        return protectedRanges.any { protected -> range.first in protected || range.last in protected }
    }

    // 替换行内高亮 ==text== 到 <mark>text</mark>，跳过代码块和公式
    result = HIGHLIGHT_MARKDOWN_REGEX.replace(result) { matchResult ->
        if (isProtected(matchResult.range) || matchResult.groupValues[1].contains("\n\n")) {
            matchResult.value
        } else {
            "<mark>" + matchResult.groupValues[1] + "</mark>"
        }
    }

    // 替换行内下划线 ++text++ 到 <u>text</u>，跳过代码块和公式
    result = UNDERLINE_MARKDOWN_REGEX.replace(result) { matchResult ->
        if (isProtected(matchResult.range) || matchResult.groupValues[1].contains("\n\n")) {
            matchResult.value
        } else {
            "<u>" + matchResult.groupValues[1] + "</u>"
        }
    }

    // 替换思考 - handles both <think> and <thinking> tags
    result = result.replace(THINKING_REGEX) { matchResult ->
        matchResult.groupValues[1].lines().filter { it.isNotBlank() }.joinToString("\n") { ">$it" }
    }

    // Handle orphaned closing tags (missing opening tag) - common with some models
    result = result.replace(ORPHAN_CLOSE_TAG_REGEX) { matchResult ->
        matchResult.groupValues[1].lines().filter { it.isNotBlank() }.joinToString("\n") { ">$it" }
    }

    return result
}

@Composable
private fun rememberContentDirection(text: String): BidiDirection {
    val appLocale = LocalContext.current.appLocale()
    return remember(text, appLocale) {
        resolveBidiDirection(text = text, fallbackLocale = appLocale)
    }
}

private fun BidiDirection.toComposeTextDirection(): TextDirection {
    return if (this == BidiDirection.Rtl) TextDirection.ContentOrRtl else TextDirection.ContentOrLtr
}

private fun BidiDirection.toLayoutDirection(): LayoutDirection {
    return if (this == BidiDirection.Rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
}

private fun isolateLtr(text: String): String {
    return buildString(text.length + 2) {
        append(LTR_ISOLATE)
        append(text)
        append(POP_DIRECTIONAL_ISOLATE)
    }
}


@Preview(showBackground = true)
@Composable
private fun MarkdownPreview() {
    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MarkdownBlock(
                content = "Hi there!", modifier = Modifier.background(Color.Red)
            )
            MarkdownBlock(
                content = """
                    ### 🌍 This is Markdown Test This Markdown Test
                    1. How many roads must a man walk down
                        * the slings and arrows of outrageous fortune, Or to take arms against a sea of troubles,
                        * by opposing end them.
                            * How many times must a man look up, Before he can see the sky?
                            * How many times $ f(x) = \sum_{n=0}^{\infty} \frac{f^{(n)}(a)}{n!}(x-a)^n$
                    2. How many times must a man look up, Before he can see the sky?

                    * [ ] Before they're allowed to be free? Yes, 'n' how many times can a man turn his head
                    * [x] Before they're allowed to be free? Yes, 'n' how many times can a man turn his head

                    4. For in that sleep of death what dreams may come [citation](1)

                    This is Markdown Test, This <br/> is Markdown Test.
                    ha<br/>ha

                    ***
                    This is Markdown Test, This is Markdown Test.

                    | Name | Age | Address | Email | Job | Homepage |
                    | ---- | --- | ------- | ----- | --- | -------- |
                    | John | 25  | New York | john@example.com | Software Engineer | john.com |
                    | Jane | 26  | London   | jane@example.com | Data Scientist | jane.com |

                    ## HTML Escaping
                    This is a &gt;  test

                """.trimIndent()
            )
        }
    }
}

@Composable
fun MarkdownBlock(
    content: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    paragraphSpacing: Dp = 4.dp,
    streamingTextReveal: Boolean = false,
    workspaceId: String? = null,
    onExpandedStreamingCodeBlockChanged: (() -> Unit)? = null,
    onClickCitation: (String) -> Unit = {},
    splitIntoMessageBubbles: Boolean = false,
    bubbleLeadingCount: Int = 0,
    bubbleTotalCount: Int = 0,
    onBubbleClick: (() -> Unit)? = null,
) {
    // Read rpStyleRules from settings
    val settings = LocalSettings.current
    val rpStyleRules = settings.displaySetting.rpStyleRules
    val contentColor = style.color.takeOrElse { LocalContentColor.current }
    val streamingPresentation = remember { StreamingTextPresentationState(content) }
    var displayContent by remember { mutableStateOf(content) }
    var settleRanges by remember { mutableStateOf(emptyList<StreamingSettleRange>()) }
    var streamingFrameMillis by remember { mutableStateOf(0L) }
    
    var (data, setData) = remember {
        // Complete (non-streaming) messages MUST parse synchronously so the block reports its
        // correct height on first composition. Deferring to a background parse renders the block
        // at ~0 height and then grows it a frame later; when the user scrolls up into a large
        // tool-usage turn, that growth shoves the LazyColumn scroll anchor and produces the
        // visible "scroll up, snap down, then re-follow" jump. Parsing is memoized in
        // [markdownAstCache], so this UI-thread cost is paid at most once per unique message.
        //
        // Only actively STREAMING content keeps the deferred empty-AST path: there the text
        // changes every frame, so parsing large content on the UI thread would drop frames. Very
        // small content parses synchronously even while streaming (cheap, avoids an initial flash),
        // and pathologically huge content always defers as an ANR safety valve.
        val parseSynchronously = displayContent.length < 4000 ||
            (!streamingTextReveal && displayContent.length <= SYNC_PARSE_MAX_LENGTH)
        if (parseSynchronously) {
            mutableStateOf(
                value = parseMarkdownCached(displayContent),
                policy = referentialEqualityPolicy(),
            )
        } else {
            val astTree = parser.buildMarkdownTreeFromString("")
            mutableStateOf(
                value = "" to astTree,
                policy = referentialEqualityPolicy(),
            )
        }
    }

    // 监听内容变化，重新解析AST树
    // 这里在后台线程解析AST树, 防止频繁更新的时候掉帧
    val updatedDisplayContent by rememberUpdatedState(displayContent)
    LaunchedEffect(Unit) {
        // The synchronous parse above already produced the AST for the initial content.
        // The first snapshotFlow emission mirrors that same content; without this guard
        // it would call setData with a new Pair instance and, due to referentialEqualityPolicy,
        // trigger a full redundant recomposition + re-measure of the whole markdown tree
        // right after the item first appears on screen (a visible stutter, amplified by the
        // multiple text bubbles present in tool-usage turns).
        var lastPreprocessed = data.first
        snapshotFlow { updatedDisplayContent }.distinctUntilChanged().mapLatest {
            parseMarkdownCached(it)
        }.catch { exception -> exception.printStackTrace() }.flowOn(Dispatchers.Default) // 在后台线程解析AST树
            .collect { parsed ->
                if (parsed.first != lastPreprocessed) {
                    lastPreprocessed = parsed.first
                    setData(parsed)
                }
            }
    }

    val (preprocessed, astTree) = data
    val blockDirection = rememberContentDirection(preprocessed)
    val streamingContent by rememberUpdatedState(content)
    val smoothStreamingEnabled = settings.displaySetting.enableSmoothStreamingAnimation
    val streamingActive by rememberUpdatedState(streamingTextReveal && smoothStreamingEnabled)
    val onStreamingLayoutChanged by rememberUpdatedState(onExpandedStreamingCodeBlockChanged)
    LaunchedEffect(smoothStreamingEnabled) {
        if (!smoothStreamingEnabled) {
            displayContent = streamingContent
            settleRanges = emptyList()
            streamingPresentation.snapTo(streamingContent)
        }
        var previousFrameMillis = withFrameMillis { it }
        while (isActive) {
            val now = withFrameMillis { it }
            val elapsed = (now - previousFrameMillis).coerceAtLeast(0L)
            previousFrameMillis = now
            val raw = streamingContent
            val streaming = streamingActive
            if (!smoothStreamingEnabled) {
                if (displayContent != raw) {
                    displayContent = raw
                    streamingPresentation.snapTo(raw)
                    if (streamingTextReveal) onStreamingLayoutChanged?.invoke()
                }
                settleRanges = emptyList()
                snapshotFlow { streamingContent != displayContent }.first { it }
                previousFrameMillis = withFrameMillis { it }
                continue
            }
            val edited = streamingPresentation.updateContent(raw, now, streaming)
            val advanced = streamingPresentation.step(nowMillis = now, elapsedMillis = elapsed)
            if (edited || advanced) {
                displayContent = streamingPresentation.displayContent
                if (streaming) onStreamingLayoutChanged?.invoke()
            }
            settleRanges = streamingPresentation.settleRanges
            // No text is settling during an API pause: don't recompose the entire
            // markdown tree at display refresh rate just to advance an unused clock.
            if (settleRanges.isNotEmpty()) streamingFrameMillis = now
            if (!streaming && streamingPresentation.displayContent == streamingPresentation.rawContent && settleRanges.isEmpty()) {
                snapshotFlow { streamingActive || streamingContent != streamingPresentation.rawContent }.first { it }
                previousFrameMillis = withFrameMillis { it }
            }
        }
    }
    val streamingReveal = if (settleRanges.isNotEmpty()) {
        StreamingTextReveal(
            ranges = settleRanges,
            nowMillis = streamingFrameMillis,
            color = contentColor,
            smoothedCharsPerSecond = streamingPresentation.smoothedCharsPerSecond,
            blurEnabled = settings.displaySetting.enableBlurEffect,
        )
    } else {
        null
    }

    // Host file-action sheet for workspace/local markdown links
    var pendingLocalFile by remember { mutableStateOf<me.rerere.rikkahub.utils.ResolvedLocalFile?>(null) }
    val requestFileAction: (me.rerere.rikkahub.utils.ResolvedLocalFile) -> Unit = remember {
        { pendingLocalFile = it }
    }

    // Provide rpStyleRules to entire tree via CompositionLocal
    CompositionLocalProvider(
        LocalRpStyleRules provides rpStyleRules,
        LocalStreamingTextReveal provides streamingReveal,
        LocalMarkdownParagraphSpacing provides paragraphSpacing,
        LocalMarkdownWorkspaceId provides workspaceId,
        LocalRequestFileAction provides requestFileAction,
        LocalLayoutDirection provides blockDirection.toLayoutDirection(),
    ) {
        ProvideTextStyle(style) {
            val effectiveDisplay = LocalSettings.current.getEffectiveDisplaySetting()
            val inWorldArtifactsEnabled = effectiveDisplay.enableInWorldArtifacts
            val showArtifactBubble = effectiveDisplay.showArtifactBubble
            val showArtifactOrb = effectiveDisplay.showArtifactOrb

            val bubbleRuns = remember(astTree, preprocessed, splitIntoMessageBubbles) {
                if (splitIntoMessageBubbles) groupMarkdownBubbleRuns(astTree.children, preprocessed) else emptyList()
            }
            if (splitIntoMessageBubbles && bubbleRuns.isNotEmpty()) {
                val total = if (bubbleTotalCount > 0) bubbleTotalCount else bubbleRuns.size
                Column(
                    modifier = modifier,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    bubbleRuns.forEachIndexed { index, run ->
                        val rich = run.size == 1 && run.first().isStandalone(preprocessed)
                        val isArtifactBlock = run.size == 1 && run.first().let { piece ->
                            piece is MarkdownWholePiece && piece.node.type == MarkdownElementTypes.CODE_FENCE && run {
                                val lang = piece.node.findChildOfTypeRecursive(MarkdownTokenTypes.FENCE_LANG)?.getTextInNode(preprocessed) ?: ""
                                normalizeCodeBlockLanguage(lang) in listOf("artifact", "visual", "inworld", "media_deck", "showcase", "movie_deck")
                            }
                        }
                        me.rerere.rikkahub.ui.components.chat.GroupedMessageBubble(
                            position = me.rerere.rikkahub.ui.components.chat.getBubblePosition(
                                index = bubbleLeadingCount + index,
                                total = total,
                            ),
                            role = me.rerere.rikkahub.ui.components.chat.BubbleRole.ASSISTANT,
                            containerColor = if (isArtifactBlock && !showArtifactBubble) Color.Transparent else null,
                            onClick = onBubbleClick,
                            contentPaddingHorizontal = if (rich && (!isArtifactBlock || !showArtifactBubble)) 0.dp else me.rerere.rikkahub.ui.theme.AppShapes.MessageBubblePaddingHorizontal,
                            contentPaddingVertical = if (rich && (!isArtifactBlock || !showArtifactBubble)) 0.dp else me.rerere.rikkahub.ui.theme.AppShapes.MessageBubblePaddingVertical,
                            modifier = if (rich) Modifier.fillMaxWidth() else Modifier,
                        ) {
                            run.forEachIndexed { pieceIndex, piece ->
                                CompositionLocalProvider(
                                    LocalBubbleRunAnchor provides piece.anchor,
                                    LocalBubbleRunFollowed provides (pieceIndex < run.lastIndex),
                                ) {
                                    when (piece) {
                                        is MarkdownWholePiece -> MarkdownNode(
                                            node = piece.node,
                                            content = preprocessed,
                                            onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                                            onClickCitation = onClickCitation,
                                        )
                                        is MarkdownInlineSlice -> Paragraph(
                                            node = piece.paragraph,
                                            content = preprocessed,
                                            inlineNodes = piece.children,
                                            onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                                            onClickCitation = onClickCitation,
                                            modifier = Modifier,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
            Column(
                modifier = modifier
                    .then(
                        if (streamingTextReveal) {
                            Modifier.animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = 0.82f,
                                    stiffness = 420f
                                )
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                astTree.children.fastForEach { child ->
                    MarkdownNode(
                        node = child,
                        content = preprocessed,
                        onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                        onClickCitation = onClickCitation
                    )
                }
            }
            }
        }
    }

    pendingLocalFile?.let { localFile ->
        FileActionBottomSheet(
            file = localFile,
            onDismissRequest = { pendingLocalFile = null },
        )
    }

}

internal class StreamingTextPresentationState(
    initialRawContent: String,
    nowMillis: Long = 0L
) {
    var rawContent: String = initialRawContent
        private set
    var displayContent: String = initialRawContent
        private set
    var settleRanges: List<StreamingSettleRange> = emptyList()
        private set

    var smoothedCharsPerSecond = STREAMING_DEFAULT_CHARS_PER_SECOND
        private set
    private var lastRawUpdateMillis = nowMillis
    private var firstPendingSinceMillis = 0L
    private var revealCarry = 0f
    private var lastRevealMillis = nowMillis
    private var currentRevealCharsPerSecond = STREAMING_DEFAULT_CHARS_PER_SECOND

    private var drainingStream = false

    /** User edits are immediate; only a real generation is allowed to leave a draining tail. */
    fun updateContent(content: String, nowMillis: Long, streaming: Boolean): Boolean {
        if (streaming) drainingStream = true
        if (!streaming && !drainingStream) {
            if (content == rawContent) return false
            snapTo(content)
            return true
        }
        val snapped = acceptRawContent(content, nowMillis)
        if (!streaming && displayContent == rawContent && settleRanges.isEmpty()) drainingStream = false
        return snapped
    }

    fun acceptRawContent(nextRawContent: String, nowMillis: Long): Boolean {
        if (nextRawContent == rawContent) {
            settleRanges = settleRanges.pruneStreamingSettleRanges(nowMillis)
            return false
        }

        if (!nextRawContent.startsWith(displayContent)) {
            snapTo(nextRawContent)
            lastRawUpdateMillis = nowMillis
            lastRevealMillis = nowMillis
            currentRevealCharsPerSecond = STREAMING_DEFAULT_CHARS_PER_SECOND
            return true
        }

        val previousRawContent = rawContent
        rawContent = nextRawContent

        if (nextRawContent.length > previousRawContent.length && nextRawContent.startsWith(previousRawContent)) {
            val elapsedMillis = (nowMillis - lastRawUpdateMillis).coerceAtLeast(1L)
            val appendedLength = nextRawContent.length - previousRawContent.length
            val instantCharsPerSecond = appendedLength * 1000f / elapsedMillis
            smoothedCharsPerSecond = smoothStreamingRate(
                previousCharsPerSecond = smoothedCharsPerSecond,
                instantCharsPerSecond = instantCharsPerSecond
            )
            if (firstPendingSinceMillis == 0L && displayContent.length < rawContent.length) {
                firstPendingSinceMillis = nowMillis
            }
        } else if (!nextRawContent.startsWith(previousRawContent)) {
            snapTo(nextRawContent)
            lastRawUpdateMillis = nowMillis
            lastRevealMillis = nowMillis
            currentRevealCharsPerSecond = STREAMING_DEFAULT_CHARS_PER_SECOND
            return true
        }

        lastRawUpdateMillis = nowMillis
        settleRanges = settleRanges.pruneStreamingSettleRanges(nowMillis)
        return false
    }

    fun step(nowMillis: Long, elapsedMillis: Long): Boolean {
        settleRanges = settleRanges.pruneStreamingSettleRanges(nowMillis)
        if (displayContent == rawContent) {
            firstPendingSinceMillis = 0L
            revealCarry = 0f
            currentRevealCharsPerSecond = approachStreamingRate(
                current = currentRevealCharsPerSecond,
                target = 0f,
                elapsedMillis = elapsedMillis,
                timeConstantMillis = STREAMING_DECEL_TIME_CONSTANT_MILLIS
            )
            return false
        }

        val pendingLength = rawContent.length - displayContent.length
        val pendingAgeMillis = if (firstPendingSinceMillis == 0L) 0L else nowMillis - firstPendingSinceMillis
        if (pendingAgeMillis < STREAMING_INITIAL_BUFFER_MILLIS && pendingLength < STREAMING_TINY_PENDING_LENGTH) {
            return false
        }

        // One controller. The reveal rate is the backlog drained over a short
        // horizon, and at least the measured arrival rate, so a steady stream
        // stays with the tokens and a burst ripples through instead of cutting
        // to the finished reply. A pause slows that same rate; it is not a
        // second mode.
        val proportionalCharsPerSecond = pendingLength * 1000f / STREAMING_DRAIN_HORIZON_MILLIS
        val stalledMillis = (nowMillis - lastRawUpdateMillis - STREAMING_STALL_GRACE_MILLIS).coerceAtLeast(0L)
        val stallProgress = (stalledMillis / STREAMING_STALL_DECEL_MILLIS.toFloat()).coerceIn(0f, 1f)
        val stallEase = stallProgress * stallProgress * (3f - 2f * stallProgress)
        val targetRevealChars = max(proportionalCharsPerSecond, smoothedCharsPerSecond)
            .coerceIn(STREAMING_MIN_CHARS_PER_SECOND, STREAMING_MAX_CHARS_PER_SECOND) *
            (1f - (1f - STREAMING_STALL_MIN_MULTIPLIER) * stallEase)
        currentRevealCharsPerSecond = approachStreamingRate(
            current = currentRevealCharsPerSecond,
            target = targetRevealChars,
            elapsedMillis = elapsedMillis,
            timeConstantMillis = if (targetRevealChars > currentRevealCharsPerSecond) {
                STREAMING_ACCEL_TIME_CONSTANT_MILLIS
            } else {
                STREAMING_DECEL_TIME_CONSTANT_MILLIS
            }
        ).coerceIn(STREAMING_MIN_CHARS_PER_SECOND * STREAMING_STALL_MIN_MULTIPLIER, STREAMING_MAX_CHARS_PER_SECOND)

        // A late frame must not spend the whole hitch at once. That jump is
        // the hard cut. The next frames keep draining.
        val budgetMillis = elapsedMillis.coerceIn(1L, STREAMING_MAX_REVEAL_FRAME_MILLIS)
        revealCarry += currentRevealCharsPerSecond * budgetMillis / 1000f
        val revealBudget = floor(revealCarry).toInt().coerceAtMost(pendingLength)
        val starved = nowMillis - lastRevealMillis >= STREAMING_STARVED_REVEAL_MILLIS
        if (revealBudget <= 0 && !starved) {
            return false
        }

        val count = chooseStreamingRevealCount(
            pending = rawContent.substring(displayContent.length),
            budget = revealBudget.coerceAtLeast(if (starved) 1 else 0),
            starved = starved
        )
        if (count <= 0) {
            return false
        }

        val start = displayContent.length
        displayContent = rawContent.substring(0, start + count)
        revealCarry = (revealCarry - count).coerceAtLeast(0f)
        lastRevealMillis = nowMillis
        if (displayContent == rawContent) {
            firstPendingSinceMillis = 0L
        }
        // The characters revealed while this run is still settling join it.
        // They share one clock, so the run fades and focuses as one piece
        // instead of a scatter of glyphs.
        settleRanges = joinStreamingSettleRun(
            ranges = settleRanges,
            revealStart = start,
            revealEnd = displayContent.length,
            nowMillis = nowMillis,
            settleMillis = streamingSettleMillis(currentRevealCharsPerSecond),
        )
            .mergeAdjacentStreamingSettleRanges()
            .pruneStreamingSettleRanges(nowMillis)
            .takeLast(STREAMING_MAX_SETTLE_RANGES)
        return true
    }

    fun snapTo(content: String) {
        rawContent = content
        displayContent = content
        settleRanges = emptyList()
        firstPendingSinceMillis = 0L
        revealCarry = 0f
        currentRevealCharsPerSecond = STREAMING_DEFAULT_CHARS_PER_SECOND
    }
}

private fun approachStreamingRate(
    current: Float,
    target: Float,
    elapsedMillis: Long,
    timeConstantMillis: Long,
): Float {
    if (timeConstantMillis <= 0L) return target
    val progress = (elapsedMillis.coerceAtLeast(1L) / timeConstantMillis.toFloat()).coerceIn(0f, 1f)
    return current + (target - current) * progress
}

internal fun smoothStreamingRate(
    previousCharsPerSecond: Float,
    instantCharsPerSecond: Float
): Float {
    val target = instantCharsPerSecond.coerceIn(STREAMING_MIN_CHARS_PER_SECOND, STREAMING_MAX_CHARS_PER_SECOND)
    return (previousCharsPerSecond * STREAMING_RATE_KEEP_WEIGHT + target * (1f - STREAMING_RATE_KEEP_WEIGHT))
        .coerceIn(STREAMING_MIN_CHARS_PER_SECOND, STREAMING_MAX_CHARS_PER_SECOND)
}

internal fun chooseStreamingRevealCount(
    pending: String,
    budget: Int,
    starved: Boolean
): Int {
    if (pending.isEmpty()) return 0
    if (budget <= 0) return if (starved) 1.coerceAtMost(pending.length) else 0
    if (budget >= pending.length) return pending.length

    // Reveal whatever the smoother has buffered. Holding a whole word and then
    // dropping it in one step is what made tokens pop.
    var count = budget.coerceIn(1, pending.length)
    if (count < pending.length && pending[count - 1].isHighSurrogate()) {
        count -= 1
    }
    if (count <= 0) return 1.coerceAtMost(pending.length)
    return count
}

internal fun streamingSettleRangesForReveal(
    content: String,
    revealStart: Int,
    revealEnd: Int,
    nowMillis: Long
): List<StreamingSettleRange> {
    if (revealEnd <= revealStart) return emptyList()
    val safeStart = revealStart.coerceIn(0, content.length)
    val safeEnd = revealEnd.coerceIn(safeStart, content.length)
    if (safeEnd <= safeStart) return emptyList()
    // One span, one clock. FlowToken's blurAndSharpen fades a whole run
    // (filter + opacity on the same element), not each glyph on its own.
    return listOf(
        StreamingSettleRange(
            startOffset = safeStart,
            endOffset = safeEnd,
            revealedAtMillis = nowMillis,
        )
    )
}

internal fun joinStreamingSettleRun(
    ranges: List<StreamingSettleRange>,
    revealStart: Int,
    revealEnd: Int,
    nowMillis: Long,
    settleMillis: Long,
): List<StreamingSettleRange> {
    if (revealEnd <= revealStart) return ranges
    val previous = ranges.lastOrNull()
    if (
        previous != null &&
        previous.endOffset == revealStart &&
        settleMillis > 0L &&
        nowMillis >= previous.revealedAtMillis &&
        nowMillis - previous.revealedAtMillis < settleMillis
    ) {
        return ranges.dropLast(1) + previous.copy(endOffset = revealEnd, revealedEndMillis = nowMillis)
    }
    return ranges + StreamingSettleRange(
        startOffset = revealStart,
        endOffset = revealEnd,
        revealedAtMillis = nowMillis,
    )
}

private fun List<StreamingSettleRange>.pruneStreamingSettleRanges(nowMillis: Long): List<StreamingSettleRange> {
    // Keep a run until its newest character has settled.
    return filter { range -> nowMillis - range.revealedEndMillis < STREAMING_SETTLE_MAX_MILLIS }
}

private fun List<StreamingSettleRange>.mergeAdjacentStreamingSettleRanges(): List<StreamingSettleRange> {
    if (isEmpty()) return emptyList()
    return sortedWith(compareBy<StreamingSettleRange> { it.revealedAtMillis }.thenBy { it.startOffset })
        .fold(mutableListOf()) { merged, range ->
            val previous = merged.lastOrNull()
            if (previous != null &&
                previous.revealedAtMillis == range.revealedAtMillis &&
                previous.revealedEndMillis == range.revealedEndMillis &&
                previous.endOffset == range.startOffset
            ) {
                merged[merged.lastIndex] = previous.copy(endOffset = range.endOffset)
            } else {
                merged.add(range)
            }
            merged
        }
}

private const val STREAMING_INITIAL_BUFFER_MILLIS = 64L
private const val STREAMING_DRAIN_HORIZON_MILLIS = 200f
private const val STREAMING_MAX_REVEAL_FRAME_MILLIS = 20L
private const val STREAMING_SETTLE_MIN_MILLIS = 170L
private const val STREAMING_SETTLE_MAX_MILLIS = 340L
private const val STREAMING_SETTLE_ALPHA_FAST = 0f
private const val STREAMING_SETTLE_ALPHA_SLOW = 0f
internal const val STREAMING_SETTLE_MAX_BLUR_RADIUS = 18f
private const val STREAMING_SPEED_SLOW_THRESHOLD = 30f
private const val STREAMING_SPEED_FAST_THRESHOLD = 150f
private const val STREAMING_STARVED_REVEAL_MILLIS = 180L
private const val STREAMING_MIN_CHARS_PER_SECOND = 8f
private const val STREAMING_DEFAULT_CHARS_PER_SECOND = 48f
private const val STREAMING_MAX_CHARS_PER_SECOND = 960f
private const val STREAMING_RATE_KEEP_WEIGHT = 0.45f
private const val STREAMING_ACCEL_TIME_CONSTANT_MILLIS = 70L
private const val STREAMING_DECEL_TIME_CONSTANT_MILLIS = 260L
private const val STREAMING_STALL_GRACE_MILLIS = 140L
private const val STREAMING_STALL_DECEL_MILLIS = 900L
private const val STREAMING_STALL_MIN_MULTIPLIER = 0.18f
private const val STREAMING_TINY_PENDING_LENGTH = 4
private const val STREAMING_MAX_SETTLE_RANGES = 96

/**
 * One settle for every speed. Slow tokens play the full fade and focus.
 * Faster tokens compress that same curve, so a burst ripples instead of cutting
 * to the finished reply.
 */
internal fun streamingSettleMillis(charsPerSecond: Float): Long {
    val span = STREAMING_SPEED_FAST_THRESHOLD - STREAMING_SPEED_SLOW_THRESHOLD
    val speedProgress = if (span <= 0f) {
        0f
    } else {
        ((charsPerSecond - STREAMING_SPEED_SLOW_THRESHOLD) / span).coerceIn(0f, 1f)
    }
    return ((STREAMING_SETTLE_MAX_MILLIS +
        (STREAMING_SETTLE_MIN_MILLIS - STREAMING_SETTLE_MAX_MILLIS) * speedProgress) * STREAMING_ALPHA_STRETCH).toLong()
}

/**
 * Opacity settles over this much longer than the blur: the settle time above is the
 * opacity span; the blur clears after 1/STREAMING_ALPHA_STRETCH of it (its old timing),
 * while the glyph is still finishing its fade-in.
 */
internal const val STREAMING_ALPHA_STRETCH = 1.4f
/** > 1 = new glyphs start fainter and stay faint a little longer (stronger fade-in). */
private const val STREAMING_ALPHA_EASE_POWER = 1.6f

internal const val STREAMING_BLUR_ANNOTATION = "lastchat-stream-blur"

// for debug
private fun dumpAst(node: ASTNode, text: String, indent: String = "") {
    println("$indent${node.type} ${if (node.children.isEmpty()) node.getTextInNode(text) else ""} | ${node::class.simpleName}")
    node.children.fastForEach {
        dumpAst(it, text, "$indent  ")
    }
}

object HeaderStyle {
    val H1 = TextStyle(
        fontStyle = FontStyle.Normal, fontWeight = FontWeight.Bold, fontSize = 24.sp
    )

    val H2 = TextStyle(
        fontStyle = FontStyle.Normal, fontWeight = FontWeight.Bold, fontSize = 20.sp
    )

    val H3 = TextStyle(
        fontStyle = FontStyle.Normal, fontWeight = FontWeight.Bold, fontSize = 18.sp
    )

    val H4 = TextStyle(
        fontStyle = FontStyle.Normal, fontWeight = FontWeight.Bold, fontSize = 16.sp
    )

    val H5 = TextStyle(
        fontStyle = FontStyle.Normal, fontWeight = FontWeight.Bold, fontSize = 14.sp
    )

    val H6 = TextStyle(
        fontStyle = FontStyle.Normal, fontWeight = FontWeight.Bold, fontSize = 12.sp
    )
}

@Composable
private fun MarkdownNode(
    node: ASTNode,
    content: String,
    modifier: Modifier = Modifier,
    onExpandedStreamingCodeBlockChanged: (() -> Unit)? = null,
    onClickCitation: (String) -> Unit = {},
    listLevel: Int = 0
) {
    when (node.type) {
        // 文件根节点
        MarkdownElementTypes.MARKDOWN_FILE -> {
            node.children.fastForEach { child ->
                MarkdownNode(
                    node = child,
                    content = content,
                    modifier = modifier,
                    onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                    onClickCitation = onClickCitation
                )
            }
        }

        // 段落
        MarkdownElementTypes.PARAGRAPH -> {
            Paragraph(
                node = node,
                content = content,
                modifier = modifier,
                onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                onClickCitation = onClickCitation
            )
        }

        // 标题
        MarkdownElementTypes.ATX_1, MarkdownElementTypes.ATX_2, MarkdownElementTypes.ATX_3, MarkdownElementTypes.ATX_4, MarkdownElementTypes.ATX_5, MarkdownElementTypes.ATX_6 -> {
            val (baseStyle, pattern) = when (node.type) {
                MarkdownElementTypes.ATX_1 -> HeaderStyle.H1 to "#"
                MarkdownElementTypes.ATX_2 -> HeaderStyle.H2 to "##"
                MarkdownElementTypes.ATX_3 -> HeaderStyle.H3 to "###"
                MarkdownElementTypes.ATX_4 -> HeaderStyle.H4 to "####"
                MarkdownElementTypes.ATX_5 -> HeaderStyle.H5 to "#####"
                MarkdownElementTypes.ATX_6 -> HeaderStyle.H6 to "######"
                else -> throw IllegalArgumentException("Unknown header type")
            }
            // Get RP color for this heading level
            val rpColor = getRpColor(pattern)
            val style = if (rpColor != null) baseStyle.copy(color = rpColor) else baseStyle
            ProvideTextStyle(value = style) {
                node.children.fastForEach { child ->
                    if (child.type == MarkdownTokenTypes.ATX_CONTENT) {
                        Paragraph(
                            node = child,
                            content = content,
                            onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                            onClickCitation = onClickCitation,
                            modifier = modifier.padding(vertical = 16.dp),
                            trim = true,
                        )
                    }
                }
            }
        }

        // 列表
        MarkdownElementTypes.UNORDERED_LIST -> {
            val paragraphSpacing = LocalMarkdownParagraphSpacing.current
            val bottomPadding = if (node.hasFollowingContentInBubble() && paragraphSpacing > 0.dp) paragraphSpacing else 0.dp
            UnorderedListNode(
                node = node,
                content = content,
                modifier = modifier.padding(bottom = bottomPadding),
                onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                onClickCitation = onClickCitation,
                level = listLevel
            )
        }

        MarkdownElementTypes.ORDERED_LIST -> {
            val paragraphSpacing = LocalMarkdownParagraphSpacing.current
            val bottomPadding = if (node.hasFollowingContentInBubble() && paragraphSpacing > 0.dp) paragraphSpacing else 0.dp
            OrderedListNode(
                node = node,
                content = content,
                modifier = modifier.padding(bottom = bottomPadding),
                onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                onClickCitation = onClickCitation,
                level = listLevel
            )
        }

        // Checkbox
        GFMTokenTypes.CHECK_BOX -> {
            val isChecked = node.getTextInNode(content).trim() == "[x]"
            Surface(
                shape = RoundedCornerShape(2.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                modifier = modifier,
            ) {
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .size(LocalTextStyle.current.fontSize.toDp() * 0.8f),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isChecked) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // 引用块
        MarkdownElementTypes.BLOCK_QUOTE -> {
            // Get RP color for blockquotes
            val rpColor = getRpColor(">")
            val quoteDirection = rememberContentDirection(node.getTextInNode(content))
            val quoteLayoutDirection = quoteDirection.toLayoutDirection()
            val textStyle = LocalTextStyle.current.copy(
                fontStyle = FontStyle.Italic,
                color = rpColor ?: Color.Unspecified
            )
            val paragraphSpacing = LocalMarkdownParagraphSpacing.current
            val bottomPadding = if (node.hasFollowingContentInBubble() && paragraphSpacing > 0.dp) paragraphSpacing else 0.dp
            ProvideTextStyle(textStyle) {
                val borderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                val bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                CompositionLocalProvider(LocalLayoutDirection provides quoteLayoutDirection) {
                    val frame = LocalOpticalFrame.current
                    Column(
                        modifier = modifier
                            .padding(bottom = bottomPadding)
                            .then(if (frame.nested) Modifier.clip(frame.innerShape) else Modifier)
                            .drawWithContent {
                                drawRect(color = bgColor, size = size)
                                drawContent()
                                val borderOffset = if (quoteLayoutDirection == LayoutDirection.Rtl) {
                                    Offset(size.width - 10f, 0f)
                                } else {
                                    Offset.Zero
                                }
                                drawRect(
                                    color = borderColor,
                                    topLeft = borderOffset,
                                    size = Size(10f, size.height)
                                )
                            }
                            .padding(8.dp)
                    ) {
                        node.children.fastForEach { child ->
                            MarkdownNode(
                                node = child,
                                content = content,
                                onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                                onClickCitation = onClickCitation
                            )
                        }
                    }
                }
            }
        }

        // 链接
        MarkdownElementTypes.INLINE_LINK -> {
            val linkText = node.findChildOfTypeRecursive(MarkdownElementTypes.LINK_TEXT)
                ?.findChildOfTypeRecursive(GFMTokenTypes.GFM_AUTOLINK, MarkdownTokenTypes.TEXT)?.getTextInNode(content)
                ?: ""
            val linkDest =
                node.findChildOfTypeRecursive(MarkdownElementTypes.LINK_DESTINATION)?.getTextInNode(content) ?: ""
            val context = LocalContext.current
            val workspaceId = LocalMarkdownWorkspaceId.current
            val requestFileAction = LocalRequestFileAction.current
            Text(
                text = linkText,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                textDecoration = TextDecoration.Underline,
                fontWeight = FontWeight.Medium,
                modifier = modifier.clickable {
                    Log.d("Markdown", "Link clicked: text='$linkText', dest='$linkDest'")
                    if (looksLikeLocalFileTarget(linkDest)) {
                        val displayName = if (linkText.isNotEmpty() && !linkText.contains("/")) {
                            linkText
                        } else {
                            null
                        }
                        val resolved = context.resolveLocalFileTarget(
                            target = linkDest,
                            workspaceId = workspaceId,
                            displayNameHint = displayName,
                        )
                        if (resolved != null) {
                            requestFileAction(resolved)
                            return@clickable
                        }
                        Log.w("Markdown", "Local file link could not be resolved: $linkDest")
                        return@clickable
                    }
                    val uri = linkDest.toUri()
                    if (uri.scheme in listOf("http", "https", "mailto")) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        }.onFailure { e ->
                            Log.e("Markdown", "Failed to open link: $linkDest", e)
                        }
                    } else {
                        Log.d("Markdown", "Non-local scheme '${uri.scheme}', trying ACTION_VIEW")
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        }.onFailure { e ->
                            Log.e("Markdown", "Failed to open link: $linkDest", e)
                        }
                    }
                })
        }

        // 加粗和斜体
        MarkdownElementTypes.EMPH -> {
            ProvideTextStyle(TextStyle(fontStyle = FontStyle.Italic)) {
                node.children.fastForEach { child ->
                    MarkdownNode(
                        node = child, content = content, modifier = modifier, onClickCitation = onClickCitation
                    )
                }
            }
        }

        MarkdownElementTypes.STRONG -> {
            ProvideTextStyle(TextStyle(fontWeight = FontWeight.SemiBold)) {
                node.children.fastForEach { child ->
                    MarkdownNode(
                        node = child, content = content, modifier = modifier, onClickCitation = onClickCitation
                    )
                }
            }
        }

        // GFM 特殊元素
        GFMElementTypes.STRIKETHROUGH -> {
            val direction = rememberContentDirection(node.getTextInNode(content))
            CompositionLocalProvider(LocalLayoutDirection provides direction.toLayoutDirection()) {
                Text(
                    text = node.getTextInNode(content),
                    textDecoration = TextDecoration.LineThrough,
                    modifier = modifier,
                    style = LocalTextStyle.current.copy(
                        textDirection = direction.toComposeTextDirection()
                    )
                )
            }
        }

        GFMElementTypes.TABLE -> {
            TableNode(node = node, content = content, modifier = modifier)
        }

        MarkdownTokenTypes.HORIZONTAL_RULE -> {
            val topPadding = if (node.parent?.children?.firstOrNull { it.type != MarkdownTokenTypes.EOL } == node) 0.dp else 12.dp
            val bottomPadding = if (node.hasFollowingContentInBubble()) 12.dp else 0.dp
            HorizontalDivider(
                modifier = modifier.padding(top = topPadding, bottom = bottomPadding),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                thickness = 0.5.dp
            )
        }

        // 图片
        MarkdownElementTypes.IMAGE -> {
            val altText = node.findChildOfTypeRecursive(MarkdownElementTypes.LINK_TEXT)?.getTextInNode(content) ?: ""
            val originalImageUrl = node.findChildOfTypeRecursive(MarkdownElementTypes.LINK_DESTINATION)?.getTextInNode(content) ?: ""
            
            var imageModel: String = originalImageUrl
            val workspaceId = LocalMarkdownWorkspaceId.current
            if (workspaceId != null && originalImageUrl.startsWith("/workspace/")) {
                val context = LocalContext.current
                val localFile = java.io.File(context.filesDir, "workspaces/$workspaceId/files" + originalImageUrl.removePrefix("/workspace"))
                if (localFile.exists()) {
                    imageModel = "file://" + localFile.absolutePath
                }
            }

            val imageContext = LocalContext.current
            val density = LocalDensity.current
            // Reserve the image's real box up front so it doesn't grow from a placeholder height to
            // full size on load and shove the scroll anchor. Recomputed only when the model changes;
            // remote images learn their size via onSizeResolved below. The reserved width is capped
            // to the image's intrinsic width so the displayed size matches the previous behaviour
            // (Coil's ContentScale.Fit never upscales past the natural size).
            var reservedInfo by remember(imageModel) {
                mutableStateOf(resolveImageDisplayInfo(imageContext, imageModel))
            }
            val isRemoteImage = imageModel.startsWith("http://", ignoreCase = true) ||
                imageModel.startsWith("https://", ignoreCase = true)
            var remoteLoadFailed by remember(imageModel) { mutableStateOf(false) }

            if (isRemoteImage && remoteLoadFailed) {
                return
            }

            val paragraphSpacing = LocalMarkdownParagraphSpacing.current
            // Block-level images only: an inline image inside a paragraph must not gain gaps.
            val isBlockImage = node.parent?.type == MarkdownElementTypes.MARKDOWN_FILE

            Column(
                modifier = modifier.mediaEdgePadding(node, paragraphSpacing, blockLevel = isBlockImage),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val frame = LocalOpticalFrame.current
                val bubbleShape = me.rerere.rikkahub.ui.components.chat.LocalMessageBubbleShape.current
                val bubbleColor = me.rerere.rikkahub.ui.components.chat.LocalMessageBubbleColor.current
                val imageShape = bubbleShape ?: if (frame.nested) frame.innerShape else RoundedCornerShape(8.dp)
                val info = reservedInfo
                val reservedModifier = if (bubbleShape != null) {
                    // The photo is the bubble, so it takes the bubble width and the grouped radius.
                    if (info != null && info.widthPx > 0 && info.heightPx > 0) {
                        Modifier.fillMaxWidth().aspectRatio(info.aspectRatio)
                    } else {
                        Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 320.dp)
                    }
                } else if (info != null && info.widthPx > 0 && info.heightPx > 0) {
                    val intrinsicWidthDp = with(density) { info.widthPx.toDp() }
                    Modifier
                        .widthIn(min = 120.dp, max = intrinsicWidthDp)
                        .fillMaxWidth()
                        .aspectRatio(info.aspectRatio)
                } else {
                    // Intrinsic size unknown (typical for remote URLs): still take the full
                    // row width so consecutive images stack vertically — and following text
                    // drops below the image — with the regular paragraph spacing between
                    // them, instead of squeezing side-by-side with only the small
                    // horizontal gap. The real aspect box is applied onSizeResolved below.
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp)
                }
                ZoomableAsyncImage(
                    model = imageModel,
                    contentDescription = altText,
                    modifier = Modifier
                        .then(
                            if (bubbleShape != null && bubbleColor != null) {
                                Modifier.chatImageOutline(imageShape, bubbleColor)
                            } else {
                                Modifier.clip(imageShape)
                            }
                        )
                        .then(reservedModifier),
                    onSizeResolved = { resolved ->
                        if (reservedInfo == null) {
                            val newInfo = ImageDisplayInfo(
                                widthPx = resolved.width.toInt(),
                                heightPx = resolved.height.toInt(),
                            )
                            imageDisplayInfoCache[imageModel] = newInfo
                            reservedInfo = newInfo
                        }
                    },
                    onError = {
                        if (isRemoteImage) {
                            remoteLoadFailed = true
                        }
                    },
                )
            }
        }

        GFMElementTypes.INLINE_MATH -> {
            val formula = node.getTextInNode(content)
            MathInline(
                formula, modifier = modifier.padding(horizontal = 1.dp)
            )
        }

        GFMElementTypes.BLOCK_MATH -> {
            val formula = node.getTextInNode(content)
            val paragraphSpacing = LocalMarkdownParagraphSpacing.current
            val bottomPadding = if (node.hasFollowingContentInBubble() && paragraphSpacing > 0.dp) paragraphSpacing else 0.dp
            MathBlock(
                formula, modifier = modifier
                    .fillMaxWidth()
                    .padding(bottom = bottomPadding)
            )
        }

        MarkdownElementTypes.CODE_SPAN -> {
            val code = node.getTextInNode(content).trim('`')
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = isolateLtr(code),
                    modifier = modifier,
                    style = LocalTextStyle.current.copy(
                        fontFamily = FontFamily.Monospace,
                        textDirection = TextDirection.ContentOrLtr
                    )
                )
            }
        }

        MarkdownElementTypes.CODE_BLOCK -> {
            val code = node.getTextInNode(content)
            val paragraphSpacing = LocalMarkdownParagraphSpacing.current
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                HighlightCodeBlock(
                    code = code,
                    language = "plaintext",
                    modifier = modifier
                        .mediaEdgePadding(node, paragraphSpacing)
                        .fillMaxWidth(),
                    onExpandedStreamingContentChanged = onExpandedStreamingCodeBlockChanged,
                    completeCodeBlock = true
                )
            }
        }

        // 代码块
        MarkdownElementTypes.CODE_FENCE -> {
            val language =
                node.findChildOfTypeRecursive(MarkdownTokenTypes.FENCE_LANG)?.getTextInNode(content) ?: "plaintext"
            val isInlineUiFence = me.rerere.rikkahub.data.ai.a2ui.isInlineA2uiFenceLanguage(language)
            val hasEnd = node.findChildOfTypeRecursive(MarkdownTokenTypes.CODE_FENCE_END) != null
            val paragraphSpacing = LocalMarkdownParagraphSpacing.current

            // 这里不能直接取CODE_FENCE_CONTENT的内容，因为首行indent没有包含在内
            // 因此，需要往上找到最后一个EOL元素，用它来作为代码块的起始offset
            val contentStartIndex = node.children.indexOfFirst { it.type == MarkdownTokenTypes.CODE_FENCE_CONTENT }
            if (contentStartIndex == -1) {
                if (isInlineUiFence && !hasEnd) {
                    me.rerere.rikkahub.ui.components.a2ui.A2uiStreamingPlaceholderCard(
                        title = null,
                        subtitle = null,
                        modifier = modifier
                            .mediaEdgePadding(node, paragraphSpacing)
                            .fillMaxWidth(),
                    )
                }
                return
            }
            val eolElement =
                node.children.subList(0, contentStartIndex).findLast { it.type == MarkdownTokenTypes.EOL } ?: return
            val codeContentStartOffset = eolElement.endOffset
            val codeContentEndOffset =
                node.children.findLast { it.type == MarkdownTokenTypes.CODE_FENCE_CONTENT }?.endOffset ?: return
            val code = content.substring(
                codeContentStartOffset, codeContentEndOffset
            ).trimIndent()

            val normalizedLanguage = normalizeCodeBlockLanguage(language)
            val hasEnd = node.findChildOfTypeRecursive(MarkdownTokenTypes.CODE_FENCE_END) != null
            val paragraphSpacing = LocalMarkdownParagraphSpacing.current
            val inWorldArtifactsEnabled = LocalSettings.current.getEffectiveDisplaySetting().enableInWorldArtifacts
            val isArtifactFence = inWorldArtifactsEnabled && normalizedLanguage in listOf("artifact", "visual", "inworld")
            val tmdbSetting = LocalSettings.current.tmdbSetting
            val isMediaDeckFence = normalizedLanguage in listOf("media_deck", "showcase", "movie_deck")

            // Inline LastChat A2UI blocks, Mermaid diagrams, media decks and in-world artifacts: render directly without HighlightCodeBlock wrapper
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                if (isInlineUiFence) {
                    var lastStreamingSurface by remember {
                        mutableStateOf<me.rerere.rikkahub.data.ai.a2ui.A2uiSurfaceState?>(null)
                    }
                    val parsedNow = remember(code, hasEnd) {
                        if (hasEnd) {
                            me.rerere.rikkahub.data.ai.a2ui.A2uiPayloadParser.parseRawText(code)
                        } else {
                            me.rerere.rikkahub.data.ai.a2ui.A2uiPayloadParser.parseStreamingText(code)
                        }
                    }
                    val activeSurface = if (hasEnd) {
                        parsedNow
                    } else {
                        parsedNow ?: lastStreamingSurface
                    }
                    if (!hasEnd && parsedNow != null && parsedNow.isRenderable) {
                        androidx.compose.runtime.SideEffect {
                            lastStreamingSurface = parsedNow
                        }
                    }

                    if (activeSurface != null && activeSurface.isRenderable) {
                        me.rerere.rikkahub.ui.components.a2ui.A2uiSurfaceCard(
                            initialSurface = activeSurface,
                            isStreaming = !hasEnd,
                            modifier = modifier
                                .mediaEdgePadding(node, paragraphSpacing)
                                .fillMaxWidth(),
                        )
                    } else if (!hasEnd) {
                        val (streamTitle, streamSubtitle) = remember(code) {
                            me.rerere.rikkahub.data.ai.a2ui.A2uiPayloadParser.extractStreamingHeader(code)
                        }
                        me.rerere.rikkahub.ui.components.a2ui.A2uiStreamingPlaceholderCard(
                            title = streamTitle,
                            subtitle = streamSubtitle,
                            modifier = modifier
                                .mediaEdgePadding(node, paragraphSpacing)
                                .fillMaxWidth(),
                        )
                    } else {
                        HighlightCodeBlock(
                            code = code,
                            language = "json",
                            modifier = modifier
                                .mediaEdgePadding(node, paragraphSpacing)
                                .fillMaxWidth(),
                            onExpandedStreamingContentChanged = onExpandedStreamingCodeBlockChanged,
                            completeCodeBlock = true,
                        )
                    }
                } else if (hasEnd && normalizedLanguage == "mermaid") {
                    Mermaid(
                        code = code,
                        modifier = modifier
                            .mediaEdgePadding(node, paragraphSpacing)
                            .fillMaxWidth(),
                    )
                } else if (isMediaDeckFence) {
                    MediaDeckArtifact(
                        code = code,
                        hasEnd = hasEnd,
                        modifier = modifier
                            .mediaEdgePadding(node, paragraphSpacing)
                            .fillMaxWidth(),
                    )
                } else if (isArtifactFence) {
                    val showArtifactOrb = LocalSettings.current.getEffectiveDisplaySetting().showArtifactOrb
                    if (showArtifactOrb) {
                        AnimatedContent(
                            targetState = hasEnd,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(700, delayMillis = 120, easing = LinearOutSlowInEasing)) +
                                 scaleIn(initialScale = 0.95f, animationSpec = tween(700, delayMillis = 120, easing = LinearOutSlowInEasing)))
                                    .togetherWith(
                                        fadeOut(animationSpec = tween(450, easing = FastOutLinearInEasing)) +
                                        scaleOut(targetScale = 1.08f, animationSpec = tween(450, easing = FastOutLinearInEasing))
                                    )
                            },
                            label = "ArtifactPhaseTransition"
                        ) { finished ->
                            if (finished) {
                                InWorldArtifact(
                                    code = code,
                                    modifier = modifier
                                        .mediaEdgePadding(node, paragraphSpacing)
                                        .fillMaxWidth(),
                                )
                            } else {
                                ArtifactOrbGenerating(
                                    modifier = modifier
                                        .mediaEdgePadding(node, paragraphSpacing)
                                        .fillMaxWidth(),
                                )
                            }
                        }
                    } else {
                        if (hasEnd) {
                            InWorldArtifact(
                                code = code,
                                modifier = modifier
                                    .mediaEdgePadding(node, paragraphSpacing)
                                    .fillMaxWidth(),
                            )
                        }
                    }
                } else CompositionLocalProvider(
                    LocalCodeRevealAnchor provides if (hasEnd) null else codeContentEndOffset
                ) {
                    HighlightCodeBlock(
                        code = code,
                        language = normalizedLanguage,
                        modifier = modifier
                            .mediaEdgePadding(node, paragraphSpacing)
                            .fillMaxWidth(),
                        onExpandedStreamingContentChanged = onExpandedStreamingCodeBlockChanged,
                        completeCodeBlock = hasEnd
                    )
                }
            }
        }

        MarkdownTokenTypes.TEXT -> {
            val text = node.getTextInNode(content)
            val direction = rememberContentDirection(text)
            val streamingReveal = LocalStreamingTextReveal.current
            val revealText = remember(text, streamingReveal) {
                buildAnnotatedString {
                    val outputStart = length
                    append(text)
                    applyStreamingRevealStyle(
                        reveal = streamingReveal,
                        sourceStart = node.startOffset,
                        sourceEnd = node.endOffset,
                        outputStart = outputStart,
                        outputEnd = length
                    )
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides direction.toLayoutDirection()) {
                RevealText(
                    text = revealText,
                    modifier = modifier,
                    style = LocalTextStyle.current.copy(
                        textDirection = direction.toComposeTextDirection()
                    ),
                )
            }
        }

        MarkdownElementTypes.HTML_BLOCK -> {
            val text = node.getTextInNode(content)
            val paragraphSpacing = LocalMarkdownParagraphSpacing.current
            val bottomPadding = if (node.hasFollowingContentInBubble() && paragraphSpacing > 0.dp) paragraphSpacing else 0.dp
            SimpleHtmlBlock(
                html = text, modifier = modifier.padding(bottom = bottomPadding)
            )
        }

        // 其他类型的节点，递归处理子节点
        else -> {
            // 递归处理其他节点的子节点
            node.children.fastForEach { child ->
                MarkdownNode(
                    node = child,
                    content = content,
                    modifier = modifier,
                    onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                    onClickCitation = onClickCitation
                )
            }
        }
    }
}

@Composable
private fun UnorderedListNode(
    node: ASTNode,
    content: String,
    modifier: Modifier = Modifier,
    onExpandedStreamingCodeBlockChanged: (() -> Unit)? = null,
    onClickCitation: (String) -> Unit = {},
    level: Int = 0
) {
    val bulletStyle = when (level % 3) {
        0 -> "\u2022"
        1 -> "\u25E6"
        else -> "\u25AA"
    }

    val markerSlotWidth = rememberMarkerSlotWidth(1)

    Column(
        modifier = modifier.padding(start = (level * 8).dp)
    ) {
        node.children.fastForEach { child ->
            if (child.type == MarkdownElementTypes.LIST_ITEM) {
                ListItemNode(
                    node = child,
                    content = content,
                    bulletText = bulletStyle,
                    markerSlotWidth = markerSlotWidth,
                    onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                    onClickCitation = onClickCitation,
                    level = level
                )
            }
        }
    }
}

@Composable
private fun OrderedListNode(
    node: ASTNode,
    content: String,
    modifier: Modifier = Modifier,
    onExpandedStreamingCodeBlockChanged: (() -> Unit)? = null,
    onClickCitation: (String) -> Unit = {},
    level: Int = 0
) {
    val listItems = node.children.filter { it.type == MarkdownElementTypes.LIST_ITEM }
    val markerTexts = remember(listItems, content) {
        listItems.mapIndexed { index, child ->
            child.findChildOfTypeRecursive(MarkdownTokenTypes.LIST_NUMBER)?.getTextInNode(content)
                ?: "${index + 1}."
        }
    }
    val markerSlotWidth = rememberMarkerSlotWidth(
        markerTexts.maxOfOrNull { it.trim().length } ?: 1
    )

    Column(modifier.padding(start = (level * 8).dp)) {
        listItems.forEachIndexed { index, child ->
            ListItemNode(
                node = child,
                content = content,
                bulletText = markerTexts[index],
                markerSlotWidth = markerSlotWidth,
                onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                onClickCitation = onClickCitation,
                level = level
            )
        }
    }
}

@Composable
private fun ListItemNode(
    node: ASTNode,
    content: String,
    bulletText: String,
    markerSlotWidth: androidx.compose.ui.unit.Dp,
    onExpandedStreamingCodeBlockChanged: (() -> Unit)? = null,
    onClickCitation: (String) -> Unit = {},
    level: Int
) {
    Column {
        // 分离列表项的直接内容和嵌套列表
        val (directContent, nestedLists) = separateContentAndLists(node)
        val itemDirection = rememberContentDirection(
            directContent.joinToString(separator = " ") { it.getTextInNode(content) }
                .ifBlank { node.getTextInNode(content) }
        )
        // directContent 渲染处理
        if (directContent.isNotEmpty()) {
            CompositionLocalProvider(LocalLayoutDirection provides itemDirection.toLayoutDirection()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    val contentColumn: @Composable () -> Unit = {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            directContent.fastForEach { contentChild ->
                                MarkdownNode(
                                    node = contentChild,
                                    content = content,
                                    onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                                    onClickCitation = onClickCitation,
                                    listLevel = level,
                                )
                            }
                        }
                    }
                    ListMarker(
                        markerText = bulletText.trim(),
                        markerSlotWidth = markerSlotWidth,
                    )
                    contentColumn()
                }
            }
        }
        // nestedLists 渲染处理
        nestedLists.fastForEach { nestedList ->
            CompositionLocalProvider(LocalLayoutDirection provides itemDirection.toLayoutDirection()) {
                MarkdownNode(
                    node = nestedList,
                    content = content,
                    onClickCitation = onClickCitation,
                    listLevel = level + 1 // 增加层级
                )
            }
        }
    }
}

// 分离列表项的直接内容和嵌套列表
@Composable
private fun rememberMarkerSlotWidth(maxMarkerLength: Int): androidx.compose.ui.unit.Dp {
    val fontSize = LocalTextStyle.current.fontSize.toDp()
    return remember(fontSize, maxMarkerLength) {
        (fontSize * (maxMarkerLength.coerceAtLeast(1) * 0.75f + 0.75f)).coerceAtLeast(20.dp)
    }
}

@Composable
private fun ListMarker(
    markerText: String,
    markerSlotWidth: androidx.compose.ui.unit.Dp,
) {
    Box(
        modifier = Modifier.widthIn(min = markerSlotWidth),
        contentAlignment = Alignment.TopEnd,
    ) {
        Text(
            text = markerText,
            style = LocalTextStyle.current.copy(
                textDirection = TextDirection.ContentOrLtr
            )
        )
    }
}

private fun separateContentAndLists(listItemNode: ASTNode): Pair<List<ASTNode>, List<ASTNode>> {
    val directContent = mutableListOf<ASTNode>()
    val nestedLists = mutableListOf<ASTNode>()
    listItemNode.children.fastForEach { child ->
        when (child.type) {
            MarkdownElementTypes.UNORDERED_LIST, MarkdownElementTypes.ORDERED_LIST -> {
                nestedLists.add(child)
            }

            else -> {
                directContent.add(child)
            }
        }
    }
    return directContent to nestedLists
}

@Composable
private fun Paragraph(
    node: ASTNode,
    content: String,
    trim: Boolean = false,
    inlineNodes: List<ASTNode>? = null,
    onExpandedStreamingCodeBlockChanged: (() -> Unit)? = null,
    onClickCitation: (String) -> Unit = {},
    modifier: Modifier,
) {
    val nodes = inlineNodes ?: node.children
    // dumpAst(node, content)
    val paragraphDirection = rememberContentDirection(node.getTextInNode(content))
    if (nodes.any { it.findChildOfTypeRecursive(MarkdownElementTypes.IMAGE, GFMElementTypes.BLOCK_MATH) != null }) {
        val paragraphSpacing = LocalMarkdownParagraphSpacing.current
        // This row usually holds an opaque image: absorb the bubble edge difference here
        // (see BubbleEdgeCompensation) so a leading/trailing image keeps an even optical
        // inset. The IMAGE branch itself stays untouched to avoid double compensation.
        val edgeModifier = Modifier.mediaEdgePadding(node, paragraphSpacing)
        CompositionLocalProvider(LocalLayoutDirection provides paragraphDirection.toLayoutDirection()) {
            FlowRow(
                modifier = modifier.then(edgeModifier),
                verticalArrangement = Arrangement.spacedBy(paragraphSpacing),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                nodes.fastForEach { child ->
                    if (child.type != MarkdownTokenTypes.EOL) {
                        MarkdownNode(
                            node = child,
                            content = content,
                            onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                            onClickCitation = onClickCitation
                        )
                    }
                }
            }
        }
        return
    }

    val colorScheme = MaterialTheme.colorScheme
    val inlineContents = remember {
        mutableStateMapOf<String, InlineTextContent>()
    }
    val hasInlineMath = remember(node) {
        node.findChildOfTypeRecursive(GFMElementTypes.INLINE_MATH) != null
    }

    val textStyle = LocalTextStyle.current
    val density = LocalDensity.current
    val rpStyleRules = LocalSettings.current.displaySetting.rpStyleRules
    val streamingReveal = LocalStreamingTextReveal.current
    val annotatedString = remember(content, rpStyleRules, streamingReveal) {
        buildAnnotatedString {
            val htmlContext = InlineHtmlStyleContext()
            nodes.fastForEach { child ->
                appendMarkdownNodeContent(
                    node = child,
                    content = content,
                    inlineContents = inlineContents,
                    colorScheme = colorScheme,
                    onClickCitation = onClickCitation,
                    style = textStyle,
                    density = density,
                    trim = trim,
                    rpStyleRules = rpStyleRules,
                    streamingReveal = streamingReveal,
                    htmlContext = htmlContext,
                )
            }
            htmlContext.closeAllRemaining(length) { spanStyle, start, end ->
                addStyle(spanStyle, start, end)
            }
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides paragraphDirection.toLayoutDirection()) {
        val paragraphSpacing = LocalMarkdownParagraphSpacing.current
        RevealText(
            text = annotatedString,
            modifier = modifier.then(
                if (node.hasFollowingContentInBubble() && paragraphSpacing > 0.dp) {
                    Modifier.padding(bottom = paragraphSpacing)
                } else {
                    Modifier
                }
            ),
            inlineContent = inlineContents,
            softWrap = true,
            overflow = TextOverflow.Visible,
            style = textStyle.copy(
                lineHeight = if (hasInlineMath) TextUnit.Unspecified else textStyle.lineHeight,
                textDirection = paragraphDirection.toComposeTextDirection()
            )
        )
    }
}

@Composable
private fun TableNode(node: ASTNode, content: String, modifier: Modifier = Modifier) {
    // 提取表格的标题行和数据行
    val headerNode = node.children.find { it.type == GFMElementTypes.HEADER }
    val rowNodes = node.children.filter { it.type == GFMElementTypes.ROW }

    // 计算列数（从标题行获取）
    val columnCount = headerNode?.children?.count { it.type == GFMTokenTypes.CELL } ?: 0

    // 检查是否有足够的列来显示表格
    if (columnCount == 0) return

    // 提取表头单元格文本
    val headerCells =
        headerNode?.children?.filter { it.type == GFMTokenTypes.CELL }?.map { it.getTextInNode(content).trim() }
            ?: emptyList()

    // 提取所有行的数据
    val rows = rowNodes.map { rowNode ->
        rowNode.children.filter { it.type == GFMTokenTypes.CELL }.map { it.getTextInNode(content).trim() }
    }
    val tableDirection = rememberContentDirection(
        buildString {
            append(headerCells.joinToString(separator = " "))
            if (rows.isNotEmpty()) {
                append(' ')
                append(rows.flatten().joinToString(separator = " "))
            }
        }
    )

    // 创建表头composable列表
    val headers = List(columnCount) { columnIndex ->
        @Composable {
            MarkdownBlock(
                content = if (columnIndex < headerCells.size) headerCells[columnIndex] else "",
            )
        }
    }

    // 创建行数据composable列表
    val rowComposables = rows.map { rowData ->
        List(columnCount) { columnIndex ->
            @Composable {
                MarkdownBlock(
                    content = if (columnIndex < rowData.size) rowData[columnIndex] else "",
                )
            }
        }
    }

    val paragraphSpacing = LocalMarkdownParagraphSpacing.current
    // 渲染表格
    CompositionLocalProvider(LocalLayoutDirection provides tableDirection.toLayoutDirection()) {
        DataTable(
            headers = headers,
            rows = rowComposables,
            modifier = modifier.mediaEdgePadding(node, paragraphSpacing),
            columnMinWidths = List(columnCount) { 80.dp },
            columnMaxWidths = List(columnCount) { 200.dp },
        )
    }
}

private fun AnnotatedString.Builder.appendMarkdownNodeContent(
    node: ASTNode,
    content: String,
    trim: Boolean = false,
    inlineContents: MutableMap<String, InlineTextContent>,
    colorScheme: ColorScheme,
    density: Density,
    style: TextStyle,
    onClickCitation: (String) -> Unit = {},
    rpStyleRules: List<RpStyleRule> = emptyList(),
    streamingReveal: StreamingTextReveal? = null,
    htmlContext: InlineHtmlStyleContext? = null,
) {
    val outputStart = length
    when {
        node.type == MarkdownTokenTypes.BLOCK_QUOTE -> {}

        node.type == GFMTokenTypes.GFM_AUTOLINK -> {
            val link = node.getTextInNode(content)
            withLink(LinkAnnotation.Url(link)) {
                withStyle(
                    SpanStyle(
                        color = colorScheme.primary.copy(alpha = 0.9f),
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline
                    )
                ) {
                    append(link)
                }
            }
        }

        node.type == MarkdownTokenTypes.HTML_TAG -> {
            val rawTag = node.getTextInNode(content).trim()
            when {
                BREAK_LINE_REGEX.matches(rawTag) -> {
                    append("\n")
                }

                rawTag.startsWith("</") -> {
                    val closeMatch = HTML_CLOSE_TAG_REGEX.matchEntire(rawTag)
                    val tagName = closeMatch?.groupValues?.get(1)?.lowercase()
                        ?: rawTag.removePrefix("</").removeSuffix(">").trim().lowercase()
                    val closed = htmlContext?.close(tagName)
                    if (closed != null) {
                        if (length > closed.startOffset) {
                            addStyle(closed.style, closed.startOffset, length)
                        }
                    } else if (!KNOWN_INLINE_TAGS.contains(tagName)) {
                        appendTextWithCustomPatterns(rawTag, rpStyleRules)
                    }
                }

                rawTag.startsWith("<") && !rawTag.endsWith("/>") -> {
                    val tagMatch = HTML_OPEN_TAG_REGEX.matchEntire(rawTag)
                    val tagName = tagMatch?.groupValues?.get(1)?.lowercase()
                    val attrsString = tagMatch?.groupValues?.get(2)?.trim() ?: ""

                    val spanStyle = if (tagName != null) {
                        resolveInlineHtmlStyle(tagName, attrsString, colorScheme, rpStyleRules)
                    } else null

                    if (spanStyle != null && tagName != null) {
                        htmlContext?.open(tagName, length, spanStyle)
                    } else {
                        appendTextWithCustomPatterns(rawTag, rpStyleRules)
                    }
                }

                else -> {
                    appendTextWithCustomPatterns(rawTag, rpStyleRules)
                }
            }
        }

        node is LeafASTNode -> {
            val text = node.getTextInNode(content).let {
                if (trim) {
                    it.trim()
                } else {
                    it
                }.replace(BREAK_LINE_REGEX, "\n")
            }
            // Use custom pattern scanning for plain text
            appendTextWithCustomPatterns(text, rpStyleRules)
        }

        node.type == MarkdownElementTypes.EMPH -> {
            // Check for RP color rule for pattern "*" (single emphasis)
            val emphRule = rpStyleRules.find { it.pattern == "*" && it.enabled }
            val emphColor = emphRule?.let { runCatching { Color(android.graphics.Color.parseColor(it.colorHex)) }.getOrNull() }
            withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = emphColor ?: Color.Unspecified)) {
                node.children.trim(MarkdownTokenTypes.EMPH, 1).fastForEach {
                    appendMarkdownNodeContent(
                        node = it,
                        content = content,
                        inlineContents = inlineContents,
                        colorScheme = colorScheme,
                        density = density,
                        style = style,
                        onClickCitation = onClickCitation,
                        rpStyleRules = rpStyleRules,
                        streamingReveal = streamingReveal,
                        htmlContext = htmlContext,
                    )
                }
            }
        }

        node.type == MarkdownElementTypes.STRONG -> {
            // Check for RP color rule for pattern "**" (strong emphasis)
            val strongRule = rpStyleRules.find { it.pattern == "**" && it.enabled }
            val strongColor = strongRule?.let { runCatching { Color(android.graphics.Color.parseColor(it.colorHex)) }.getOrNull() }
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = strongColor ?: Color.Unspecified)) {
                node.children.trim(MarkdownTokenTypes.EMPH, 2).fastForEach {
                    appendMarkdownNodeContent(
                        node = it,
                        content = content,
                        inlineContents = inlineContents,
                        colorScheme = colorScheme,
                        density = density,
                        style = style,
                        onClickCitation = onClickCitation,
                        rpStyleRules = rpStyleRules,
                        streamingReveal = streamingReveal,
                        htmlContext = htmlContext,
                    )
                }
            }
        }

        node.type == GFMElementTypes.STRIKETHROUGH -> {
            // Check for RP color rule for pattern "~~" (strikethrough)
            val strikeRule = rpStyleRules.find { it.pattern == "~~" && it.enabled }
            val strikeColor = strikeRule?.let { runCatching { Color(android.graphics.Color.parseColor(it.colorHex)) }.getOrNull() }
            withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = strikeColor ?: Color.Unspecified)) {
                node.children.trim(GFMTokenTypes.TILDE, 2).fastForEach {
                    appendMarkdownNodeContent(
                        node = it,
                        content = content,
                        inlineContents = inlineContents,
                        colorScheme = colorScheme,
                        density = density,
                        style = style,
                        onClickCitation = onClickCitation,
                        rpStyleRules = rpStyleRules,
                        streamingReveal = streamingReveal,
                        htmlContext = htmlContext,
                    )
                }
            }
        }

        node.type == MarkdownElementTypes.INLINE_LINK -> {
            val linkDest =
                node.findChildOfTypeRecursive(MarkdownElementTypes.LINK_DESTINATION)?.getTextInNode(content) ?: ""
            val linkText = node.findChildOfTypeRecursive(MarkdownElementTypes.LINK_TEXT)?.getTextInNode(content)
                ?.trim { it == '[' || it == ']' } ?: linkDest
            if (linkText.startsWith("citation,")) {
                // 如果是引用，则特殊处理
                val domain = linkText.substringAfter("citation,")
                val id = linkDest
                if (id.length == 6) {
                    inlineContents.putIfAbsent(
                        "citation:$linkDest", InlineTextContent(
                            placeholder = Placeholder(
                                width = (domain.length * 7).sp,
                                height = 1.em,
                                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                            ), children = {
                                Box(
                                    modifier = Modifier
                                        .clickable {
                                            onClickCitation(id.trim())
                                        }
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center) {
                                    Text(
                                        text = domain,
                                        modifier = Modifier.wrapContentSize(),
                                        style = TextStyle(
                                            fontSize = 10.sp,
                                            lineHeight = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Light
                                        ),
                                    )
                                }
                            })
                    )
                    appendInlineContent("citation:$linkDest")
                }
            } else if (looksLikeLocalFileTarget(linkDest)) {
                // Local / workspace / content URIs → in-app file action sheet
                val displayName = if (linkText.isNotEmpty() && !linkText.contains("/")) {
                    linkText
                } else {
                    linkDest.substringAfterLast('/').ifBlank { linkText }
                }
                val inlineKey = "localfile:$linkDest"
                inlineContents.putIfAbsent(
                    inlineKey, InlineTextContent(
                        placeholder = Placeholder(
                            width = (displayName.length * 12 + 32).sp,
                            height = (style.fontSize.value * 1.3f).sp,
                            placeholderVerticalAlign = PlaceholderVerticalAlign.TextBottom,
                        ), children = {
                            val context = LocalContext.current
                            val workspaceId = LocalMarkdownWorkspaceId.current
                            val requestFileAction = LocalRequestFileAction.current
                            Text(
                                text = displayName,
                                modifier = Modifier.clickable {
                                    Log.d("Markdown", "Local file clicked: $displayName from $linkDest")
                                    val resolved = context.resolveLocalFileTarget(
                                        target = linkDest,
                                        workspaceId = workspaceId,
                                        displayNameHint = displayName,
                                    )
                                    if (resolved != null) {
                                        requestFileAction(resolved)
                                    } else {
                                        Log.w("Markdown", "Local file link could not be resolved: $linkDest")
                                    }
                                },
                                style = TextStyle(
                                    fontSize = style.fontSize,
                                    color = colorScheme.primary.copy(alpha = 0.9f),
                                    textDecoration = TextDecoration.Underline,
                                    fontWeight = FontWeight.Medium
                                ),
                            )
                        })
                )
                appendInlineContent(inlineKey)
            } else {
                withLink(LinkAnnotation.Url(linkDest)) {
                    withStyle(
                        SpanStyle(
                            color = colorScheme.primary.copy(alpha = 0.9f),
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append(linkText)
                    }
                }
            }
        }

        node.type == MarkdownElementTypes.AUTOLINK -> {
            val links = node.children.trim(MarkdownTokenTypes.LT, 1).trim(MarkdownTokenTypes.GT, 1)
            links.fastForEach { link ->
                withLink(LinkAnnotation.Url(link.getTextInNode(content))) {
                    withStyle(
                        SpanStyle(
                            color = colorScheme.primary.copy(alpha = 0.9f),
                            fontWeight = FontWeight.Medium,
                            textDecoration = TextDecoration.Underline
                        )
                    ) {
                        append(link.getTextInNode(content))
                    }
                }
            }
        }

        node.type == MarkdownElementTypes.CODE_SPAN -> {
            val code = node.getTextInNode(content).trim('`')
            // Check for RP color rule for pattern "`" (inline code)
            val codeRule = rpStyleRules.find { it.pattern == "`" && it.enabled }
            val codeColor = codeRule?.let { runCatching { Color(android.graphics.Color.parseColor(it.colorHex)) }.getOrNull() }
            withStyle(
                SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 0.95.em,
                    background = colorScheme.secondaryContainer.copy(alpha = 0.2f),
                    color = codeColor ?: Color.Unspecified,
                )
            ) {
                append(isolateLtr(code))
            }
        }

        node.type == GFMElementTypes.INLINE_MATH -> {
            // formula as id
            val formula = node.getTextInNode(content)
            appendInlineContent(formula, "[Latex]")
            val (width, height) = with(density) {
                assumeLatexSize(
                    latex = formula, fontSize = style.fontSize.toPx()
                ).let {
                    it.width().toSp() to it.height().toSp()
                }
            }
            inlineContents.putIfAbsent(/* key = */ formula,/* value = */ InlineTextContent(
                placeholder = Placeholder(
                    width = width, height = height, placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                ), children = {
                    MathInline(
                        latex = formula, modifier = Modifier
                    )
                })
            )
        }

        // 其他类型继续递归处理
        else -> {
            node.children.fastForEach {
                appendMarkdownNodeContent(
                    node = it,
                    content = content,
                    inlineContents = inlineContents,
                    colorScheme = colorScheme,
                    density = density,
                    style = style,
                    onClickCitation = onClickCitation,
                    rpStyleRules = rpStyleRules,
                    streamingReveal = streamingReveal,
                    htmlContext = htmlContext,
                )
            }
        }
    }
    applyStreamingRevealStyle(
        reveal = streamingReveal,
        sourceStart = node.startOffset,
        sourceEnd = node.endOffset,
        outputStart = outputStart,
        outputEnd = length
    )
}

private fun AnnotatedString.Builder.applyStreamingRevealStyle(
    reveal: StreamingTextReveal?,
    sourceStart: Int,
    sourceEnd: Int,
    outputStart: Int,
    outputEnd: Int
) {
    if (reveal == null || reveal.ranges.isEmpty() || sourceEnd <= sourceStart || outputEnd <= outputStart) return

    val sourceLength = sourceEnd - sourceStart
    val outputLength = outputEnd - outputStart
    
    // Same fade at every speed. A fast burst only shortens it.
    val settleDurationMillis = streamingSettleMillis(reveal.smoothedCharsPerSecond).toFloat()
    val speedProgress = ((reveal.smoothedCharsPerSecond - STREAMING_SPEED_SLOW_THRESHOLD) /
        (STREAMING_SPEED_FAST_THRESHOLD - STREAMING_SPEED_SLOW_THRESHOLD)).coerceIn(0f, 1f)
    val startAlpha = STREAMING_SETTLE_ALPHA_SLOW +
        (STREAMING_SETTLE_ALPHA_FAST - STREAMING_SETTLE_ALPHA_SLOW) * speedProgress

    reveal.ranges.fastForEach { settleRange ->
        // Fully settled already (its newest character is old enough)?
        if (reveal.nowMillis - settleRange.revealedEndMillis >= settleDurationMillis) return@fastForEach
        val overlapStart = maxOf(sourceStart, settleRange.startOffset)
        val overlapEnd = minOf(sourceEnd, settleRange.endOffset)
        if (overlapEnd <= overlapStart) return@fastForEach

        // Age-based gradient across the run: split it into short segments, each
        // with the age of its own characters (newest = most blurred / faint).
        val overlapLength = overlapEnd - overlapStart
        val segment = maxOf(1, (overlapLength + STREAMING_MAX_SEGMENTS_PER_RUN - 1) / STREAMING_MAX_SEGMENTS_PER_RUN)
        var segStart = overlapStart
        while (segStart < overlapEnd) {
            val segEnd = minOf(overlapEnd, segStart + segment)
            val mid = (segStart + segEnd - 1) / 2
            val ageMillis = reveal.nowMillis - settleRange.revealedAt(mid)
            val progress = (ageMillis / settleDurationMillis).coerceIn(0f, 1f)
            val visuals = streamingRevealVisuals(
                progress = progress,
                startAlpha = startAlpha,
                blurEnabled = reveal.blurEnabled,
            )
            if (!(visuals.alpha >= 0.995f && visuals.blurRadius <= 0.01f)) {
                val rangeStart = outputStart + ((segStart - sourceStart) * outputLength / sourceLength)
                val rangeEnd = outputStart + ((segEnd - sourceStart) * outputLength / sourceLength)
                val styleStart = rangeStart.coerceIn(outputStart, outputEnd)
                val styleEnd = rangeEnd.coerceIn(outputStart, outputEnd)
                if (styleEnd > styleStart) {
                    // Blur is drawn per level (a few shared layers), so every
                    // segment gets drawn however many there are; the sharp copy
                    // stays hidden while its blurred level is shown.
                    val level = streamingBlurLevel(visuals.blurRadius)
                    val renderBlur = reveal.blurEnabled &&
                        android.os.Build.VERSION.SDK_INT >= 31 &&
                        level >= 0
                    if (renderBlur) {
                        addStringAnnotation(
                            tag = STREAMING_BLUR_ANNOTATION,
                            annotation = "$level,${visuals.alpha}",
                            start = styleStart,
                            end = styleEnd,
                        )
                    }
                    addStyle(
                        style = SpanStyle(
                            color = reveal.color.copy(alpha = if (renderBlur) 0f else visuals.alpha),
                        ),
                        start = styleStart,
                        end = styleEnd,
                    )
                }
            }
            segStart = segEnd
        }
    }
}

/** Blur radius → shared level index, or −1 when it's sharp enough to draw plainly. */
internal fun streamingBlurLevel(blurRadius: Float): Int {
    if (blurRadius <= STREAMING_BLUR_MIN_RADIUS) return -1
    val f = (blurRadius / STREAMING_SETTLE_MAX_BLUR_RADIUS).coerceIn(0f, 1f)
    return (f * STREAMING_BLUR_LAYER_COUNT).toInt().coerceIn(0, STREAMING_BLUR_LAYER_COUNT - 1)
}

private const val STREAMING_MAX_SEGMENTS_PER_RUN = 32
private const val STREAMING_BLUR_MIN_RADIUS = 1.0f


@Composable
internal fun RevealText(
    text: AnnotatedString,
    modifier: Modifier,
    style: TextStyle,
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
    softWrap: Boolean = true,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val reveal = LocalStreamingTextReveal.current
    val blurModifier = if (reveal?.blurEnabled == true) {
        Modifier.incomingTokenBlur(text = text, layout = layoutResult, color = reveal.color)
    } else {
        Modifier
    }
    Text(
        text = text,
        modifier = modifier.then(blurModifier),
        inlineContent = inlineContent,
        softWrap = softWrap,
        overflow = overflow,
        style = style,
        onTextLayout = { layoutResult = it },
    )
}

@Composable
private fun Modifier.incomingTokenBlur(
    text: AnnotatedString,
    layout: TextLayoutResult?,
    color: Color,
): Modifier {
    val graphicsContext = LocalGraphicsContext.current
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val layers = remember {
        List(STREAMING_BLUR_LAYER_COUNT) { graphicsContext.createGraphicsLayer() }
    }
    val solidCache = remember { StreamingSolidLayoutCache() }
    DisposableEffect(graphicsContext, layers) {
        onDispose {
            layers.forEach { graphicsContext.releaseGraphicsLayer(it) }
        }
    }
    val hasBlurMarks = text.getStringAnnotations(STREAMING_BLUR_ANNOTATION, 0, text.length).isNotEmpty()
    val solidLayout = if (
        layout != null &&
        hasBlurMarks &&
        android.os.Build.VERSION.SDK_INT >= 31 &&
        layout.size.width > 0 &&
        layout.size.height > 0
    ) {
        val solidText = text.withoutStreamingFadeSpans()
        val cached = solidCache.entry
        val input = layout.layoutInput
        if (
            cached != null &&
            cached.first == solidText &&
            cached.second.layoutInput.constraints == input.constraints &&
            cached.second.layoutInput.style == input.style &&
            cached.second.layoutInput.density == input.density &&
            cached.second.layoutInput.layoutDirection == input.layoutDirection &&
            cached.second.layoutInput.fontFamilyResolver == input.fontFamilyResolver &&
            cached.second.layoutInput.maxLines == input.maxLines &&
            cached.second.layoutInput.softWrap == input.softWrap &&
            cached.second.layoutInput.overflow == input.overflow &&
            cached.second.size == layout.size
        ) {
            cached.second
        } else {
            measurer.measure(
                text = solidText,
                style = input.style,
                overflow = input.overflow,
                softWrap = input.softWrap,
                maxLines = input.maxLines,
                constraints = input.constraints,
                layoutDirection = input.layoutDirection,
                density = input.density,
                fontFamilyResolver = input.fontFamilyResolver,
            ).also { solidCache.entry = solidText to it }
        }
    } else {
        null
    }
    if (layout == null || solidLayout == null || android.os.Build.VERSION.SDK_INT < 31) return this
    // FlowToken blurAndSharpen is filter: blur(5px) plus opacity on the whole
    // run. One layer, one radius. Per-glyph copies are what smeared the line.
    val blurMaxPx = with(density) { 6.dp.toPx() }
    return this.graphicsLayer { clip = false }.drawWithContent {
        drawContent()
        val maxLength = solidLayout.layoutInput.text.length
        // Decode annotations and construct selection paths once, rather than once
        // per blur level. Keep the same five blur levels and fade timing.
        val marks = text.getStringAnnotations(STREAMING_BLUR_ANNOTATION, 0, text.length).mapNotNull { mark ->
            val parts = mark.item.split(',')
            val level = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
            val alpha = parts.getOrNull(1)?.toFloatOrNull() ?: return@mapNotNull null
            val start = mark.start.coerceIn(0, maxLength)
            val end = mark.end.coerceIn(start, maxLength)
            if (end <= start || alpha <= 0.01f) return@mapNotNull null
            val path = solidLayout.getPathForRange(start, end)
            if (path.isEmpty) null else StreamingBlurGlyph(level, alpha, path)
        }
        for (level in 0 until STREAMING_BLUR_LAYER_COUNT) {
            val inLevel = marks.filter { it.level == level }
            if (inLevel.isEmpty()) continue
            val bounds = inLevel.map { it.path.getBounds() }
            val left = floor(bounds.minOf { it.left })
            val top = floor(bounds.minOf { it.top })
            val right = ceil(bounds.maxOf { it.right })
            val bottom = ceil(bounds.maxOf { it.bottom })
            val layer = layers[level]
            val fraction = (level + 0.5f) / STREAMING_BLUR_LAYER_COUNT
            val radiusPx = (fraction * blurMaxPx).coerceAtLeast(0.35f)
            val pad = ceil(radiusPx * 2f).toInt() + 2
            layer.alpha = color.alpha.coerceIn(0.02f, 1f)
            layer.renderEffect = BlurEffect(radiusPx, radiusPx, TileMode.Decal)
            // Allocate only the settling glyphs, never five full-height copies of
            // a long paragraph. Padding retains the complete blur at its edges.
            layer.record(density = this, layoutDirection = layoutDirection,
                size = IntSize((right - left).toInt() + pad * 2, (bottom - top).toInt() + pad * 2)) {
                translate(pad - left, pad - top) {
                    inLevel.forEach { glyph ->
                        clipPath(glyph.path) { drawText(textLayoutResult = solidLayout, alpha = glyph.alpha) }
                    }
                }
            }
            translate(left = left - pad, top = top - pad) { drawLayer(layer) }
        }
    }
}

private class StreamingSolidLayoutCache {
    var entry: Pair<AnnotatedString, TextLayoutResult>? = null
}

private data class StreamingBlurGlyph(val level: Int, val alpha: Float, val path: androidx.compose.ui.graphics.Path)

private fun AnnotatedString.withoutStreamingFadeSpans(): AnnotatedString {
    val kept = spanStyles.filterNot { range -> range.item.isStreamingFadeSpan() }
    if (kept.size == spanStyles.size) return this
    return AnnotatedString(
        text = text,
        spanStyles = kept,
        paragraphStyles = paragraphStyles,
    )
}

private fun SpanStyle.isStreamingFadeSpan(): Boolean {
    if (color == Color.Unspecified || color.alpha >= 0.98f) return false
    return copy(color = Color.Unspecified) == SpanStyle()
}

private data class IncomingBlurRun(
    val start: Int,
    val end: Int,
    val radius: Float,
    val alpha: Float,
)

private const val STREAMING_BLUR_LAYER_COUNT = 5

internal fun streamingRevealVisuals(
    progress: Float,
    startAlpha: Float,
    blurEnabled: Boolean,
): StreamingRevealVisuals {
    // Smoothstep, not an ease-out. Ease-out spent the blur while the glyph was
    // still invisible, so the fade showed up and the blur never did. Halfway
    // through, the glyph is half opaque and still half blurred.
    val t = progress.coerceIn(0f, 1f)
    // Blur runs on the first 1/STRETCH of the settle (unchanged timing) …
    val tb = (t * STREAMING_ALPHA_STRETCH).coerceIn(0f, 1f)
    val eased = tb * tb * (3f - 2f * tb)
    // … opacity on all of it, with a stronger ease-in: the newest glyphs are clearly
    // fainter, and the fade is still finishing just after the blur has cleared.
    val ea = t * t * (3f - 2f * t)
    val easedAlpha = Math.pow(ea.toDouble(), STREAMING_ALPHA_EASE_POWER.toDouble()).toFloat()
    val alpha = startAlpha.coerceIn(0f, 1f) +
        (1f - startAlpha.coerceIn(0f, 1f)) * easedAlpha
    return StreamingRevealVisuals(
        alpha = alpha,
        blurRadius = if (blurEnabled) {
            STREAMING_SETTLE_MAX_BLUR_RADIUS * (1f - eased)
        } else {
            0f
        },
    )
}

private fun ASTNode.getTextInNode(text: String): String {
    return text.substring(startOffset, endOffset)
}

private fun ASTNode.getTextInNode(text: String, type: IElementType): String {
    var startOffset = -1
    var endOffset = -1
    children.fastForEach {
        if (it.type == type) {
            if (startOffset == -1) {
                startOffset = it.startOffset
            }
            endOffset = it.endOffset
        }
    }
    if (startOffset == -1 || endOffset == -1) {
        return ""
    }
    return text.substring(startOffset, endOffset)
}

private fun ASTNode.nextRenderableSibling(): ASTNode? {
    val siblings = this.parent?.children ?: return null
    val currentIndex = siblings.indexOf(this).takeIf { it >= 0 } ?: return null
    return siblings
        .drop(currentIndex + 1)
        .firstOrNull { it.type != MarkdownTokenTypes.EOL }
}

private fun ASTNode.previousRenderableSibling(): ASTNode? {
    val siblings = this.parent?.children ?: return null
    val currentIndex = siblings.indexOf(this).takeIf { it >= 0 } ?: return null
    return siblings
        .take(currentIndex)
        .lastOrNull { it.type != MarkdownTokenTypes.EOL }
}

/**
 * Outer gaps for an opaque full-bleed block so it stays optically centered inside
 * rounded containers: regular [paragraphSpacing] toward a following sibling, plus
 * [BubbleEdgeCompensation] at a leading/trailing edge. Inline content
 * ([blockLevel] = false, e.g. an image inside a paragraph) is left untouched.
 */
@Composable
private fun Modifier.mediaEdgePadding(
    node: ASTNode,
    paragraphSpacing: Dp,
    blockLevel: Boolean = true,
): Modifier {
    if (me.rerere.rikkahub.ui.components.chat.LocalMessageBubbleShape.current != null) return this
    if (!blockLevel) return this
    val next = node.nextRenderableSibling()
    // Paragraph spacing belongs between blocks that share a bubble. A sibling
    // that became the next bubble is not a reason to pad the end of this one.
    val followedInBubble = node.hasFollowingContentInBubble()
    val top = if (node.previousRenderableSibling() == null) BubbleEdgeCompensation else 0.dp
    val bottom = (if (followedInBubble && paragraphSpacing > 0.dp) paragraphSpacing else 0.dp) +
        if (next == null) BubbleEdgeCompensation else 0.dp
    return this.padding(top = top, bottom = bottom)
}

private fun ASTNode.findChildOfTypeRecursive(vararg types: IElementType): ASTNode? {
    if (this.type in types) return this
    for (child in children) {
        val result = child.findChildOfTypeRecursive(*types)
        if (result != null) return result
    }
    return null
}

private fun ASTNode.traverseChildren(
    action: (ASTNode) -> Unit
) {
    children.fastForEach { child ->
        action(child)
        child.traverseChildren(action)
    }
}

private fun List<ASTNode>.trim(type: IElementType, size: Int): List<ASTNode> {
    if (this.isEmpty() || size <= 0) return this
    var start = 0
    var end = this.size
    // 从头裁剪
    var trimmed = 0
    while (start < end && trimmed < size && this[start].type == type) {
        start++
        trimmed++
    }
    // 从尾裁剪
    trimmed = 0
    while (end > start && trimmed < size && this[end - 1].type == type) {
        end--
        trimmed++
    }
    return this.subList(start, end)
}

/** Harness hook: one paragraph drawn exactly like streaming text at [nowMillis]. */
@Composable
internal fun StreamingRevealPreview(
    text: String,
    ranges: List<StreamingSettleRange>,
    nowMillis: Long,
    charsPerSecond: Float,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val reveal = StreamingTextReveal(ranges, nowMillis, color, charsPerSecond, blurEnabled = true)
    val annotated = androidx.compose.ui.text.buildAnnotatedString {
        append(text)
        applyStreamingRevealStyle(reveal, 0, text.length, 0, text.length)
    }
    CompositionLocalProvider(LocalStreamingTextReveal provides reveal) {
        RevealText(text = annotated, modifier = modifier, style = style.copy(color = color))
    }
}


/**
 * Streaming reveal for a code block: the same opacity + blur settle as prose, per new
 * chunk, keeping the syntax colours. Offsets are mapped from the end of the fence
 * ([anchorEnd] in content), since new code only ever arrives at the tail.
 */
internal fun AnnotatedString.withCodeStreamingReveal(
    reveal: StreamingTextReveal?,
    anchorEnd: Int,
): AnnotatedString {
    if (reveal == null || reveal.ranges.isEmpty() || isEmpty()) return this
    val base = this
    val codeLen = length
    val settleDurationMillis = streamingSettleMillis(reveal.smoothedCharsPerSecond).toFloat()
    var builder: AnnotatedString.Builder? = null
    fun b() = builder ?: AnnotatedString.Builder(base).also { builder = it }
    val sourceStart = anchorEnd - codeLen
    reveal.ranges.fastForEach { range ->
        if (reveal.nowMillis - range.revealedEndMillis >= settleDurationMillis) return@fastForEach
        val ovStart = maxOf(sourceStart, range.startOffset)
        val ovEnd = minOf(anchorEnd, range.endOffset)
        if (ovEnd <= ovStart) return@fastForEach
        val segment = maxOf(1, (ovEnd - ovStart + STREAMING_MAX_SEGMENTS_PER_RUN - 1) / STREAMING_MAX_SEGMENTS_PER_RUN)
        var seg = ovStart
        while (seg < ovEnd) {
            val segEnd = minOf(ovEnd, seg + segment)
            val mid = (seg + segEnd - 1) / 2
            val progress = ((reveal.nowMillis - range.revealedAt(mid)) / settleDurationMillis).coerceIn(0f, 1f)
            val visuals = streamingRevealVisuals(progress, 0f, reveal.blurEnabled)
            val start = (seg - sourceStart).coerceIn(0, codeLen)
            val end = (segEnd - sourceStart).coerceIn(start, codeLen)
            if (end > start && !(visuals.alpha >= 0.995f && visuals.blurRadius <= 0.01f)) {
                val level = streamingBlurLevel(visuals.blurRadius)
                val renderBlur = reveal.blurEnabled && android.os.Build.VERSION.SDK_INT >= 31 && level >= 0
                if (renderBlur) {
                    b().addStringAnnotation(STREAMING_BLUR_ANNOTATION, "$level,${visuals.alpha}", start, end)
                    b().addStyle(SpanStyle(color = Color.Transparent), start, end)
                } else {
                    // Fade without losing the token colours: plain text first, then each
                    // token colour over its own overlap, all at this segment's opacity.
                    b().addStyle(SpanStyle(color = reveal.color.copy(alpha = reveal.color.alpha * visuals.alpha)), start, end)
                    base.spanStyles.fastForEach { sp ->
                        val c = sp.item.color
                        val s0 = maxOf(start, sp.start); val e0 = minOf(end, sp.end)
                        if (e0 > s0 && c != Color.Unspecified) {
                            b().addStyle(SpanStyle(color = c.copy(alpha = c.alpha * visuals.alpha)), s0, e0)
                        }
                    }
                }
            }
            seg = segEnd
        }
    }
    return builder?.toAnnotatedString() ?: this
}

/** Render-harness entry: a code tail streaming with token colours, as in a live fence. */
@Composable
internal fun CodeStreamingRevealPreview(
    code: AnnotatedString,
    ranges: List<StreamingSettleRange>,
    nowMillis: Long,
    charsPerSecond: Float,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val reveal = StreamingTextReveal(ranges, nowMillis, color, charsPerSecond, blurEnabled = true)
    CompositionLocalProvider(LocalStreamingTextReveal provides reveal) {
        RevealText(
            text = code.withCodeStreamingReveal(reveal, code.length),
            modifier = modifier,
            style = style.copy(color = color),
            softWrap = false,
            overflow = TextOverflow.Visible,
        )
    }
}
