package me.rerere.rikkahub.data.ai.a2ui

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import me.rerere.rikkahub.utils.JsonInstant

const val RENDER_UI_TOOL_NAME = "render_ui"
const val A2UI_SURFACE_METADATA_KEY = "lastchat_a2ui_surface"
const val TOOL_RESULT_A2UI_SURFACE_KEY = "__lastchat_a2ui_surface"
const val A2UI_MIME_TYPE = "application/a2ui+json"
const val MCP_APP_MIME_TYPE = "text/html;profile=mcp-app"
const val LASTCHAT_EXPRESSIVE_CATALOG_ID = "lastchat.expressive.v1"
const val A2UI_BASIC_CATALOG_ID = "a2ui.basic.v1"

const val A2UI_MAX_COMPONENTS = 220
const val A2UI_MAX_DEPTH = 16

internal val A2uiJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    coerceInputValues = true
    isLenient = true
}

@Serializable
sealed class A2uiSurfaceSource {
    @Serializable
    @SerialName("model_tool")
    data object ModelTool : A2uiSurfaceSource()

    @Serializable
    @SerialName("mcp_a2ui")
    data class McpA2ui(
        val serverId: String,
        val toolName: String,
        val resourceUri: String? = null,
    ) : A2uiSurfaceSource()

    @Serializable
    @SerialName("mcp_app")
    data class McpApp(
        val serverId: String,
        val toolName: String,
        val resourceUri: String,
    ) : A2uiSurfaceSource()
}

@Serializable
data class A2uiListTemplate(
    val dataBinding: String,
    val componentId: String,
)

@Serializable
data class A2uiComponentNode(
    val id: String,
    val type: String,
    val props: JsonObject = JsonObject(emptyMap()),
    val children: List<String> = emptyList(),
    val template: A2uiListTemplate? = null,
    val weight: Float? = null,
    val visibleIf: JsonElement? = null,
)

fun isInlineA2uiFenceLanguage(language: String?): Boolean {
    return when (language?.trim()?.lowercase()) {
        "lastchat-ui", "lastchat_ui", "a2ui", "genui" -> true
        else -> false
    }
}

@Serializable
data class A2uiSurfaceState(
    val surfaceId: String = "surface_main",
    val title: String? = null,
    val subtitle: String? = null,
    val badge: String? = null,
    val badgeTone: String? = null,
    val footnote: String? = null,
    val chrome: String? = null, // "auto" | "hairline" | "borderless" | "card"
    val expandable: Boolean = false,
    val catalogId: String = LASTCHAT_EXPRESSIVE_CATALOG_ID,
    val rootId: String = "root",
    val components: Map<String, A2uiComponentNode> = emptyMap(),
    val dataModel: JsonObject = JsonObject(emptyMap()),
    val themeHint: String? = null,
    val source: A2uiSurfaceSource = A2uiSurfaceSource.ModelTool,
    val validationWarnings: List<String> = emptyList(),
) {
    val isRenderable: Boolean
        get() = components.isNotEmpty() && (components.containsKey(rootId) || components.isNotEmpty())

    fun effectiveRootId(): String {
        if (components.containsKey(rootId)) return rootId
        if (components.containsKey("root")) return "root"
        return components.keys.firstOrNull().orEmpty()
    }
}

/**
 * Parses A2UI v1.0, A2UI v0.9, compact `render_ui` tool payloads (flat or nested trees),
 * and JSONL streams into a validated, normalized [A2uiSurfaceState].
 */
object A2uiPayloadParser {

    private val reservedNodeKeys = setOf(
        "id",
        "type",
        "component",
        "children",
        "child",
        "props",
        "template",
        "weight",
        "visibleIf",
        "visible_if",
    )

    fun parseJsonElement(
        element: JsonElement,
        source: A2uiSurfaceSource = A2uiSurfaceSource.ModelTool,
        fallbackTitle: String? = null,
    ): A2uiSurfaceState? {
        return when (element) {
            is JsonObject -> parseObject(element, source, fallbackTitle)
            is JsonArray -> parseEnvelopeList(element, source, fallbackTitle)
            is JsonPrimitive -> element.contentOrNull?.let { parseRawText(it, source, fallbackTitle) }
        }
    }

    fun parseRawText(
        raw: String,
        source: A2uiSurfaceSource = A2uiSurfaceSource.ModelTool,
        fallbackTitle: String? = null,
    ): A2uiSurfaceState? {
        val trimmed = stripCodeFences(raw).trim()
        if (trimmed.isBlank()) return null

        // 1. Try single JSON document (object or array)
        runCatching { A2uiJson.parseToJsonElement(trimmed) }
            .getOrNull()
            ?.let { parsed ->
                return parseJsonElement(parsed, source, fallbackTitle)
            }

        // 2. Try JSONL (one A2UI v1.0 / v0.9 message envelope per line)
        val envelopes = trimmed.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("{") && it.endsWith("}") }
            .mapNotNull { line -> runCatching { A2uiJson.parseToJsonElement(line) }.getOrNull() }
            .toList()
        if (envelopes.isNotEmpty()) {
            return parseEnvelopeList(JsonArray(envelopes), source, fallbackTitle)
        }

        return null
    }

    /**
     * Progressive streaming parser for incomplete ```lastchat-ui``` blocks and in-flight
     * `render_ui` tool arguments. Safely auto-closes partial JSON structures and strings so
     * native components, text, rows, cards, and charts stream in live character-by-character,
     * while holding back half-typed URLs, unrecognized half-typed component types, and
     * incomplete `WebCanvas` HTML until ready.
     */
    fun parseStreamingText(
        raw: String,
        source: A2uiSurfaceSource = A2uiSurfaceSource.ModelTool,
        fallbackTitle: String? = null,
    ): A2uiSurfaceState? {
        val stripped = stripLeadingCodeFence(raw).trim()
        if (stripped.isBlank()) return null

        // If already complete JSON or valid JSONL lines, parse directly first.
        val direct = parseRawText(stripped, source, fallbackTitle)
        if (direct != null) {
            return sanitizeForStreaming(direct)
        }

        val repaired = repairPartialJson(stripped) ?: return null
        val element = runCatching { A2uiJson.parseToJsonElement(repaired) }.getOrNull() ?: return null
        val surface = parseJsonElement(element, source, fallbackTitle) ?: return null
        return sanitizeForStreaming(surface)
    }

    /**
     * Best-effort extractor for streaming `render_ui` tool arguments before JSON is closed.
     * Returns title/subtitle if already streamed so the UI can show a live branded preview card.
     */
    fun extractStreamingHeader(partialArguments: String): Pair<String?, String?> {
        if (partialArguments.isBlank()) return null to null
        val title = extractPartialJsonString(partialArguments, "title")
        val subtitle = extractPartialJsonString(partialArguments, "subtitle")
        return title to subtitle
    }

    private val dropIfUnclosedKeys = setOf(
        "url",
        "src",
        "image",
        "imageurl",
        "image_url",
        "html",
        "type",
        "component",
        "charttype",
        "chart_type",
        "layout",
        "chrome",
        "tone",
        "badgetone",
        "badge_tone",
        "deltatone",
        "bind",
        "path",
    )

    private val knownCanonicalTypes = setOf(
        "Column", "Row", "List", "Card", "Tabs", "Modal", "Divider", "Text", "Image",
        "Icon", "Video", "AudioPlayer", "Button", "TextField", "CheckBox", "Switch",
        "ChoicePicker", "Slider", "DateTimeInput", "MetricCard", "BentoGrid", "Chart",
        "Checklist", "PhotoCollage", "ShowcaseCard", "ProgressRing", "ProgressBar",
        "Timeline", "Badge", "ChipGroup", "Accordion", "DataTable", "Markdown",
        "CodeBlock", "Carousel", "Callout", "SegmentedToggle", "Rating", "Stepper",
        "WebCanvas", "McpApp",
    )

    private val containerTypes = setOf("Column", "Row", "List", "BentoGrid", "Card", "Tabs", "Carousel")

    private val jsonNumberRegex = Regex("^-?(?:0|[1-9]\\d*)(?:\\.\\d+)?(?:[eE][+-]?\\d+)?$")

    /**
     * Repairs a truncated JSON object/array prefix into valid JSON in a single linear pass:
     * - Keeps unfinished display strings (title, label, value, description, etc.) streaming live.
     * - Drops unfinished URL/type/enum/HTML strings and unfinished keys/colons/literals cleanly.
     * - Closes all open arrays and objects in reverse nesting order.
     */
    internal fun repairPartialJson(raw: String): String? {
        val startIdx = raw.indexOfFirst { it == '{' || it == '[' }
        if (startIdx < 0) return null
        val input = raw.substring(startIdx)

        val out = StringBuilder(input.length + 32)
        val containerStack = ArrayDeque<Char>() // '{' or '['
        val entryStartStack = ArrayDeque<Int>() // index in `out` before current property/element (incl. leading comma)
        val expectKeyStack = ArrayDeque<Boolean>() // for '{': true after '{' or ',', false after ':'
        val currentKeyStack = ArrayDeque<String?>() // for '{': decoded current key name
        val arrayParentKeyStack = ArrayDeque<String?>() // for '[': key name holding this array

        var inString = false
        var escaped = false
        var currentStringBuf: StringBuilder? = null
        var capturingKey = false

        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (inString) {
                out.append(ch)
                if (escaped) {
                    if (capturingKey) currentStringBuf?.append(ch)
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                    if (capturingKey && currentKeyStack.isNotEmpty()) {
                        currentKeyStack[currentKeyStack.lastIndex] = currentStringBuf?.toString()
                    }
                    capturingKey = false
                    currentStringBuf = null
                } else {
                    if (capturingKey) currentStringBuf?.append(ch)
                }
                i++
                continue
            }

            when (ch) {
                '"' -> {
                    inString = true
                    escaped = false
                    if (containerStack.lastOrNull() == '{' && expectKeyStack.lastOrNull() == true) {
                        capturingKey = true
                        currentStringBuf = StringBuilder()
                    } else {
                        capturingKey = false
                        currentStringBuf = null
                    }
                    out.append(ch)
                }
                '{' -> {
                    out.append(ch)
                    containerStack.addLast('{')
                    entryStartStack.addLast(out.length)
                    expectKeyStack.addLast(true)
                    currentKeyStack.addLast(null)
                    arrayParentKeyStack.addLast(null)
                }
                '[' -> {
                    val parentKey = if (containerStack.lastOrNull() == '{') currentKeyStack.lastOrNull() else null
                    out.append(ch)
                    containerStack.addLast('[')
                    entryStartStack.addLast(out.length)
                    expectKeyStack.addLast(false)
                    currentKeyStack.addLast(null)
                    arrayParentKeyStack.addLast(parentKey)
                }
                '}', ']' -> {
                    val expected = if (ch == '}') '{' else '['
                    if (containerStack.lastOrNull() != expected) return null
                    out.append(ch)
                    containerStack.removeLast()
                    entryStartStack.removeLast()
                    expectKeyStack.removeLast()
                    currentKeyStack.removeLast()
                    arrayParentKeyStack.removeLast()
                    if (containerStack.isEmpty()) {
                        return out.toString()
                    }
                }
                ':' -> {
                    out.append(ch)
                    if (containerStack.lastOrNull() == '{' && expectKeyStack.isNotEmpty()) {
                        expectKeyStack[expectKeyStack.lastIndex] = false
                    }
                }
                ',' -> {
                    val commaPos = out.length
                    out.append(ch)
                    if (entryStartStack.isNotEmpty()) {
                        entryStartStack[entryStartStack.lastIndex] = commaPos
                    }
                    if (containerStack.lastOrNull() == '{') {
                        if (expectKeyStack.isNotEmpty()) expectKeyStack[expectKeyStack.lastIndex] = true
                        if (currentKeyStack.isNotEmpty()) currentKeyStack[currentKeyStack.lastIndex] = null
                    }
                }
                else -> out.append(ch)
            }
            i++
        }

        if (containerStack.isEmpty()) return out.toString()

        // Handle EOF inside a string literal
        if (inString) {
            val topContainer = containerStack.last()
            val topKeyLower = currentKeyStack.lastOrNull()?.lowercase()
            val parentArrKeyLower = arrayParentKeyStack.lastOrNull()?.lowercase()
            val shouldDrop = when {
                topContainer == '{' && expectKeyStack.lastOrNull() == true -> true // unfinished key
                topKeyLower != null && topKeyLower in dropIfUnclosedKeys -> true // unfinished URL/type/enum/HTML
                topContainer == '[' && parentArrKeyLower == "images" -> true // unfinished image URL in collage
                else -> false
            }
            if (shouldDrop) {
                out.setLength(entryStartStack.last().coerceIn(0, out.length))
            } else {
                // Trim dangling escape sequences (`\` or incomplete `\uXXXX`) before closing quote
                var trailingBackslashes = 0
                var k = out.length - 1
                while (k >= 0 && out[k] == '\\') {
                    trailingBackslashes++
                    k--
                }
                if (trailingBackslashes % 2 == 1) {
                    out.setLength(out.length - 1)
                } else {
                    // Check incomplete \u escape near end (e.g. `\u12`)
                    val tail = out.substring((out.length - 5).coerceAtLeast(0))
                    val uIdx = tail.lastIndexOf("\\u")
                    if (uIdx >= 0 && tail.length - uIdx < 6) {
                        out.setLength(out.length - (tail.length - uIdx))
                    }
                }
                out.append('"')
            }
        }

        // Trim trailing whitespace and incomplete tokens outside strings
        while (out.isNotEmpty() && out.last().isWhitespace()) {
            out.setLength(out.length - 1)
        }

        if (out.isNotEmpty() && containerStack.isNotEmpty()) {
            val lastChar = out.last()
            val entryStart = entryStartStack.last().coerceIn(0, out.length)
            when (lastChar) {
                ',' -> out.setLength(out.length - 1)
                ':' -> out.setLength(entryStart)
                '{', '[', '}', ']', '"' -> Unit
                else -> {
                    // Check if the trailing primitive token (number/boolean/null) is complete
                    var tokenStart = out.length - 1
                    while (tokenStart >= 0 && out[tokenStart] !in charArrayOf('{', '[', ',', ':', ' ', '\t', '\n', '\r')) {
                        tokenStart--
                    }
                    val token = out.substring(tokenStart + 1)
                    val isCompleteLiteral = token == "true" ||
                        token == "false" ||
                        token == "null" ||
                        jsonNumberRegex.matches(token)
                    if (!isCompleteLiteral) {
                        out.setLength(entryStart)
                    }
                }
            }
        }

        // Strip any remaining trailing whitespace or comma left by truncation
        while (out.isNotEmpty() && (out.last().isWhitespace() || out.last() == ',')) {
            out.setLength(out.length - 1)
        }

        // Close all open containers in reverse order
        for (idx in containerStack.lastIndex downTo 0) {
            out.append(if (containerStack[idx] == '{') '}' else ']')
        }

        return out.toString()
    }

    private fun sanitizeForStreaming(surface: A2uiSurfaceState): A2uiSurfaceState? {
        val rootId = surface.effectiveRootId()
        if (rootId.isBlank() || rootId !in surface.components) return null

        // Never mount half-streamed WebCanvas/McpApp HTML in a WebView while streaming
        val containsWeb = surface.components.values.any { it.type == "WebCanvas" || it.type == "McpApp" }
        if (containsWeb) return null

        val filteredComponents = linkedMapOf<String, A2uiComponentNode>()
        fun keepNode(nodeId: String, visited: Set<String>): Boolean {
            if (nodeId in visited) return false
            val node = surface.components[nodeId] ?: return false
            if (node.type !in knownCanonicalTypes) return false
            val nextVisited = visited + nodeId

            if (node.type in containerTypes) {
                val keptChildren = node.children.filter { keepNode(it, nextVisited) }
                val hasTemplate = node.template != null && keepNode(node.template.componentId, nextVisited)
                if (keptChildren.isEmpty() && !hasTemplate) return false
                filteredComponents[nodeId] = node.copy(children = keptChildren)
                return true
            }

            if (!hasStreamingContent(node, surface.dataModel)) return false
            filteredComponents[nodeId] = node
            return true
        }

        if (!keepNode(rootId, emptySet())) return null
        val sanitized = surface.copy(components = filteredComponents)
        return sanitized.takeIf { it.isRenderable }
    }

    private fun hasStreamingContent(node: A2uiComponentNode, dataModel: JsonObject): Boolean {
        val p = node.props
        return when (node.type) {
            "Text", "Markdown" -> A2uiDataModel.resolveString(p["text"] ?: p["content"], dataModel).isNotBlank()
            "CodeBlock" -> A2uiDataModel.resolveString(p["code"] ?: p["text"], dataModel).isNotBlank()
            "Badge" -> A2uiDataModel.resolveString(p["label"] ?: p["text"], dataModel).isNotBlank()
            "Button" -> A2uiDataModel.resolveString(p["label"] ?: p["text"], dataModel).isNotBlank()
            "MetricCard" -> A2uiDataModel.resolveString(p["label"] ?: p["title"], dataModel).isNotBlank() ||
                A2uiDataModel.resolveString(p["value"], dataModel).isNotBlank()
            "ShowcaseCard" -> A2uiDataModel.resolveString(p["title"], dataModel).isNotBlank() ||
                isSafeA2uiUrl(A2uiDataModel.resolveString(p["image"] ?: p["imageUrl"], dataModel), allowDataImage = true) ||
                A2uiDataModel.resolveString(p["description"], dataModel).isNotBlank()
            "Image" -> isSafeA2uiUrl(A2uiDataModel.resolveString(p["url"] ?: p["src"], dataModel), allowDataImage = true)
            "PhotoCollage" -> {
                val imgs = A2uiDataModel.resolveElement(p["images"], dataModel) as? JsonArray
                imgs != null && imgs.any { el ->
                    when (el) {
                        is JsonPrimitive -> isSafeA2uiUrl(el.contentOrNull, allowDataImage = true)
                        is JsonObject -> isSafeA2uiUrl(A2uiDataModel.resolveString(el["url"] ?: el["src"], dataModel), allowDataImage = true)
                        else -> false
                    }
                }
            }
            "DataTable" -> (p["columns"] as? JsonArray)?.isNotEmpty() == true
            "Chart" -> {
                val data = (A2uiDataModel.resolveElement(p["data"], dataModel) as? JsonArray)
                val series = (A2uiDataModel.resolveElement(p["series"], dataModel) as? JsonArray)
                (data != null && data.isNotEmpty()) || (series != null && series.isNotEmpty())
            }
            "Callout" -> A2uiDataModel.resolveString(p["title"], dataModel).isNotBlank() ||
                A2uiDataModel.resolveString(p["body"] ?: p["text"] ?: p["message"], dataModel).isNotBlank()
            "Timeline" -> (A2uiDataModel.resolveElement(p["items"] ?: p["events"], dataModel) as? JsonArray)?.isNotEmpty() == true
            "Checklist" -> {
                val items = A2uiDataModel.resolveElement(p["items"], dataModel) as? JsonArray
                val bind = p.stringOrNull("bind")
                val bound = bind?.let { A2uiDataModel.getAtPointer(dataModel, it) as? JsonArray }
                (items != null && items.isNotEmpty()) || (bound != null && bound.isNotEmpty())
            }
            "Divider" -> true
            else -> p.isNotEmpty()
        }
    }

    private fun stripLeadingCodeFence(raw: String): String {
        val trimmed = raw.trim()
        val closed = stripCodeFences(trimmed)
        if (closed != trimmed) return closed
        val openMatch = Regex("^```(?:json|jsonl|a2ui|lastchat-ui|lastchat_ui|genui)?\\s*", RegexOption.IGNORE_CASE)
            .find(trimmed)
        return if (openMatch != null) trimmed.substring(openMatch.range.last + 1) else trimmed
    }

    fun applyPatch(
        current: A2uiSurfaceState,
        patchElement: JsonElement,
    ): A2uiSurfaceState {
        val envelopes = when (patchElement) {
            is JsonArray -> patchElement.toList()
            is JsonObject -> listOf(patchElement)
            is JsonPrimitive -> {
                val raw = patchElement.contentOrNull.orEmpty()
                val parsed = parseRawText(raw, current.source, current.title)
                if (parsed != null) {
                    return current.copy(
                        title = parsed.title ?: current.title,
                        subtitle = parsed.subtitle ?: current.subtitle,
                        rootId = if (parsed.components.isNotEmpty()) parsed.rootId else current.rootId,
                        components = if (parsed.components.isNotEmpty()) {
                            current.components + parsed.components
                        } else {
                            current.components
                        },
                        dataModel = A2uiDataModel.mergeDataModel(current.dataModel, parsed.dataModel),
                    )
                }
                return current
            }
        }
        val builder = SurfaceAccumulator(
            surfaceId = current.surfaceId,
            title = current.title,
            subtitle = current.subtitle,
            catalogId = current.catalogId,
            rootId = current.rootId,
            themeHint = current.themeHint,
            source = current.source,
        )
        builder.components.putAll(current.components)
        builder.dataModel = current.dataModel
        envelopes.forEach { env ->
            if (env is JsonObject) {
                builder.applyEnvelopeOrCompactObject(env)
            }
        }
        return builder.build()
    }

    private fun parseObject(
        obj: JsonObject,
        source: A2uiSurfaceSource,
        fallbackTitle: String?,
    ): A2uiSurfaceState? {
        // Already-normalized A2uiSurfaceState stored in metadata
        if (obj.containsKey("components") && obj["components"] is JsonObject && obj.containsKey("rootId")) {
            runCatching { A2uiJson.decodeFromJsonElement(A2uiSurfaceState.serializer(), obj) }
                .getOrNull()
                ?.takeIf { it.isRenderable }
                ?.let { return it }
        }

        // Array of messages wrapped under `messages` or `operations`
        val wrappedMessages = (obj["messages"] as? JsonArray) ?: (obj["operations"] as? JsonArray)
        if (wrappedMessages != null) {
            val acc = SurfaceAccumulator(
                title = obj.stringOrNull("title") ?: fallbackTitle,
                subtitle = obj.stringOrNull("subtitle"),
                badge = obj.stringOrNull("badge"),
                badgeTone = obj.stringOrNull("badgeTone") ?: obj.stringOrNull("badge_tone"),
                footnote = obj.stringOrNull("footnote"),
                chrome = obj.stringOrNull("chrome"),
                expandable = obj.booleanOrNull("expandable") ?: false,
                surfaceId = obj.stringOrNull("surfaceId") ?: "surface_main",
                themeHint = obj.stringOrNull("themeHint") ?: obj.stringOrNull("theme"),
                source = source,
            )
            wrappedMessages.forEach { item ->
                if (item is JsonObject) acc.applyEnvelopeOrCompactObject(item)
            }
            return acc.build().takeIf { it.isRenderable }
        }

        val acc = SurfaceAccumulator(
            title = obj.stringOrNull("title") ?: fallbackTitle,
            subtitle = obj.stringOrNull("subtitle"),
            badge = obj.stringOrNull("badge"),
            badgeTone = obj.stringOrNull("badgeTone") ?: obj.stringOrNull("badge_tone"),
            footnote = obj.stringOrNull("footnote"),
            chrome = obj.stringOrNull("chrome"),
            expandable = obj.booleanOrNull("expandable") ?: false,
            surfaceId = obj.stringOrNull("surfaceId") ?: "surface_main",
            catalogId = obj.stringOrNull("catalogId") ?: LASTCHAT_EXPRESSIVE_CATALOG_ID,
            rootId = obj.stringOrNull("rootId") ?: obj.stringOrNull("root") ?: "root",
            themeHint = obj.stringOrNull("themeHint") ?: obj.stringOrNull("theme"),
            source = source,
        )
        acc.applyEnvelopeOrCompactObject(obj)
        return acc.build().takeIf { it.isRenderable }
    }

    private fun parseEnvelopeList(
        array: JsonArray,
        source: A2uiSurfaceSource,
        fallbackTitle: String?,
    ): A2uiSurfaceState? {
        val acc = SurfaceAccumulator(
            title = fallbackTitle,
            source = source,
        )
        array.forEach { element ->
            if (element is JsonObject) {
                acc.applyEnvelopeOrCompactObject(element)
            }
        }
        return acc.build().takeIf { it.isRenderable }
    }

    private class SurfaceAccumulator(
        var surfaceId: String = "surface_main",
        var title: String? = null,
        var subtitle: String? = null,
        var badge: String? = null,
        var badgeTone: String? = null,
        var footnote: String? = null,
        var chrome: String? = null,
        var expandable: Boolean = false,
        var catalogId: String = LASTCHAT_EXPRESSIVE_CATALOG_ID,
        var rootId: String = "root",
        var themeHint: String? = null,
        val source: A2uiSurfaceSource = A2uiSurfaceSource.ModelTool,
    ) {
        val components = linkedMapOf<String, A2uiComponentNode>()
        var dataModel: JsonObject = JsonObject(emptyMap())
        val warnings = mutableListOf<String>()
        private var autoIdCounter = 0

        fun applyEnvelopeOrCompactObject(obj: JsonObject) {
            // A2UI v1.0: createSurface
            (obj["createSurface"] as? JsonObject)?.let { create ->
                create.stringOrNull("surfaceId")?.let { surfaceId = it }
                create.stringOrNull("catalogId")?.let { catalogId = it }
                create.stringOrNull("title")?.let { title = it }
                create.stringOrNull("subtitle")?.let { subtitle = it }
                create.stringOrNull("rootId")?.let { rootId = it }
                (create["theme"] as? JsonObject)?.stringOrNull("accent")?.let { themeHint = it }
            }

            // A2UI v1.0: updateComponents
            (obj["updateComponents"] as? JsonObject)?.let { update ->
                update.stringOrNull("surfaceId")?.let { surfaceId = it }
                update.stringOrNull("rootId")?.let { rootId = it }
                (update["components"] as? JsonArray)?.forEach { ingestComponentElement(it) }
            }

            // A2UI v0.9: surfaceUpdate
            (obj["surfaceUpdate"] as? JsonObject)?.let { update ->
                update.stringOrNull("surfaceId")?.let { surfaceId = it }
                (update["components"] as? JsonArray)?.forEach { ingestComponentElement(it) }
            }

            // A2UI v0.9: beginRendering
            (obj["beginRendering"] as? JsonObject)?.let { begin ->
                begin.stringOrNull("surfaceId")?.let { surfaceId = it }
                begin.stringOrNull("root")?.let { rootId = it }
                begin.stringOrNull("catalogId")?.let { catalogId = it }
            }

            // A2UI v1.0: updateDataModel
            (obj["updateDataModel"] as? JsonObject)?.let { update ->
                applyDataModelUpdate(update)
            }

            // A2UI v0.9: dataModelUpdate
            (obj["dataModelUpdate"] as? JsonObject)?.let { update ->
                applyDataModelUpdate(update)
            }

            // Direct dataModel on compact object
            (obj["dataModel"] as? JsonObject)?.let { dm ->
                dataModel = A2uiDataModel.mergeDataModel(dataModel, dm)
            }
            (obj["data"] as? JsonObject)?.let { dm ->
                if (!obj.containsKey("type")) {
                    dataModel = A2uiDataModel.mergeDataModel(dataModel, dm)
                }
            }

            // Direct components array on compact object (`render_ui`)
            (obj["components"] as? JsonArray)?.let { list ->
                list.forEach { ingestComponentElement(it) }
                if (!obj.containsKey("rootId") && !obj.containsKey("root")) {
                    val firstId = components.keys.firstOrNull()
                    if (!components.containsKey(rootId) && firstId != null) {
                        rootId = firstId
                    }
                }
            }

            // Direct single root component tree (`root: { type: "Column", children: [...] }` or `ui: { ... }`)
            val directRoot = (obj["root"] as? JsonObject) ?: (obj["ui"] as? JsonObject)
            if (directRoot != null && (directRoot.containsKey("type") || directRoot.containsKey("component"))) {
                val ingestedId = ingestComponentElement(directRoot, forcedId = "root")
                if (ingestedId != null) rootId = ingestedId
            } else if (
                components.isEmpty() &&
                (obj.containsKey("type") || obj.containsKey("component"))
            ) {
                val ingestedId = ingestComponentElement(obj, forcedId = obj.stringOrNull("id") ?: "root")
                if (ingestedId != null) rootId = ingestedId
            }

            // Direct WebCanvas / HTML shorthand on `render_ui`: { title, html: "..." }
            if (components.isEmpty() && obj.stringOrNull("html") != null) {
                val htmlProps = buildJsonObject {
                    obj.stringOrNull("html")?.let { put("html", JsonPrimitive(it)) }
                    obj.stringOrNull("title")?.let { put("title", JsonPrimitive(it)) }
                    obj["height"]?.let { put("height", it) }
                    obj["allowExternalImages"]?.let { put("allowExternalImages", it) }
                }
                components["root"] = A2uiComponentNode(
                    id = "root",
                    type = "WebCanvas",
                    props = htmlProps,
                )
                rootId = "root"
            }
        }

        private fun applyDataModelUpdate(update: JsonObject) {
            val path = update.stringOrNull("path")?.trim().orEmpty()
            val value = update["value"]
            val contents = update["contents"]

            when {
                value != null -> {
                    dataModel = if (path.isBlank() || path == "/") {
                        (value as? JsonObject)?.let { A2uiDataModel.mergeDataModel(dataModel, it) }
                            ?: dataModel
                    } else {
                        A2uiDataModel.setAtPointer(dataModel, path, value)
                    }
                }
                contents is JsonArray -> {
                    // A2UI v0.9 contents array: [{ key: "foo", valueString: "bar" }, ...]
                    val decoded = decodeV09ContentsArray(contents)
                    dataModel = if (path.isBlank() || path == "/") {
                        A2uiDataModel.mergeDataModel(dataModel, decoded)
                    } else {
                        A2uiDataModel.setAtPointer(dataModel, path, decoded)
                    }
                }
                contents is JsonObject -> {
                    dataModel = if (path.isBlank() || path == "/") {
                        A2uiDataModel.mergeDataModel(dataModel, contents)
                    } else {
                        A2uiDataModel.setAtPointer(dataModel, path, contents)
                    }
                }
            }
        }

        private fun decodeV09ContentsArray(array: JsonArray): JsonObject {
            return buildJsonObject {
                array.forEach { entry ->
                    val obj = entry as? JsonObject ?: return@forEach
                    val key = obj.stringOrNull("key") ?: return@forEach
                    val value: JsonElement = when {
                        obj.containsKey("valueString") -> obj["valueString"] ?: JsonNull
                        obj.containsKey("valueNumber") -> obj["valueNumber"] ?: JsonNull
                        obj.containsKey("valueBoolean") -> obj["valueBoolean"] ?: JsonNull
                        obj["valueMap"] is JsonArray -> decodeV09ContentsArray(obj["valueMap"] as JsonArray)
                        obj.containsKey("value") -> obj["value"] ?: JsonNull
                        else -> JsonNull
                    }
                    put(key, value)
                }
            }
        }

        private fun ingestComponentElement(
            element: JsonElement,
            forcedId: String? = null,
        ): String? {
            if (components.size >= A2UI_MAX_COMPONENTS) {
                warnings += "Component cap ($A2UI_MAX_COMPONENTS) reached; remaining components skipped."
                return null
            }
            val obj = element as? JsonObject ?: return null

            val rawId = forcedId
                ?: obj.stringOrNull("id")?.takeIf { it.isNotBlank() }
                ?: "node_${++autoIdCounter}"

            // Support A2UI v0.9 wrapped form: { id: "x", component: { "Card": { child: "..." } } }
            // AND A2UI v1.0 / compact form: { id: "x", type: "Card", props: {...}, children: [...] }
            // OR flat props on object: { id: "x", type: "Text", text: "Hello", usageHint: "h2" }
            val v09ComponentWrapper = obj["component"] as? JsonObject
            val rawTypeName: String
            val type: String
            val rawPropsObj: JsonObject

            if (v09ComponentWrapper != null && v09ComponentWrapper.size == 1) {
                val (wrappedType, wrappedBody) = v09ComponentWrapper.entries.first()
                rawTypeName = wrappedType
                type = normalizeComponentType(wrappedType)
                rawPropsObj = withInferredChartType(rawTypeName, wrappedBody as? JsonObject ?: JsonObject(emptyMap()))
            } else {
                val explicitType = obj.stringOrNull("type")
                    ?: (obj["component"] as? JsonPrimitive)?.contentOrNull
                if (explicitType.isNullOrBlank()) {
                    warnings += "Component '$rawId' missing 'type'; skipped."
                    return null
                }
                rawTypeName = explicitType
                type = normalizeComponentType(explicitType)
                val nestedProps = obj["props"] as? JsonObject
                val mergedProps = buildJsonObject {
                    obj.forEach { (k, v) ->
                        if (k !in reservedNodeKeys) put(k, v)
                    }
                    nestedProps?.forEach { (k, v) -> put(k, v) }
                }
                rawPropsObj = withInferredChartType(rawTypeName, mergedProps)
            }

            // Extract children from top-level or rawPropsObj
            val childIds = mutableListOf<String>()
            var template: A2uiListTemplate? = null

            fun processChildRef(ref: JsonElement?) {
                when (ref) {
                    is JsonPrimitive -> ref.contentOrNull?.takeIf { it.isNotBlank() }?.let { childIds += it }
                    is JsonObject -> {
                        // A2UI explicitList / template wrapper OR inline nested component
                        val explicitList = ref["explicitList"] as? JsonArray
                        val templateObj = ref["template"] as? JsonObject
                        when {
                            explicitList != null -> explicitList.forEach { processChildRef(it) }
                            templateObj != null -> {
                                val binding = templateObj.stringOrNull("dataBinding")
                                    ?: templateObj.stringOrNull("path")
                                val compId = templateObj.stringOrNull("componentId")
                                    ?: (templateObj["component"] as? JsonObject)?.let { ingestComponentElement(it) }
                                if (!binding.isNullOrBlank() && !compId.isNullOrBlank()) {
                                    template = A2uiListTemplate(dataBinding = binding, componentId = compId)
                                }
                            }
                            ref.containsKey("type") || ref.containsKey("component") -> {
                                ingestComponentElement(ref)?.let { childIds += it }
                            }
                        }
                    }
                    is JsonArray -> ref.forEach { processChildRef(it) }
                    null -> Unit
                }
            }

            processChildRef(obj["children"])
            processChildRef(obj["child"])
            if (childIds.isEmpty() && template == null) {
                processChildRef(rawPropsObj["children"])
                processChildRef(rawPropsObj["child"])
            }

            // Explicit template property on node or props
            val topTemplate = (obj["template"] as? JsonObject) ?: (rawPropsObj["template"] as? JsonObject)
            if (template == null && topTemplate != null) {
                val binding = topTemplate.stringOrNull("dataBinding") ?: topTemplate.stringOrNull("path")
                val compId = topTemplate.stringOrNull("componentId")
                    ?: (topTemplate["component"] as? JsonObject)?.let { ingestComponentElement(it) }
                if (!binding.isNullOrBlank() && !compId.isNullOrBlank()) {
                    template = A2uiListTemplate(dataBinding = binding, componentId = compId)
                }
            }

            // Also ingest inline component objects referenced inside tabs (`tabItems[].child`)
            // or modal (`entryPointChild`, `contentChild`) or accordion (`contentChild`)!
            val sanitizedProps = sanitizePropsAndIngestInlineRefs(rawPropsObj)

            val weight = (obj["weight"] as? JsonPrimitive)?.floatOrNull
                ?: (rawPropsObj["weight"] as? JsonPrimitive)?.floatOrNull
            val visibleIf = obj["visibleIf"] ?: obj["visible_if"] ?: rawPropsObj["visibleIf"]

            components[rawId] = A2uiComponentNode(
                id = rawId,
                type = type,
                props = sanitizedProps,
                children = childIds,
                template = template,
                weight = weight,
                visibleIf = visibleIf,
            )
            return rawId
        }

        private fun sanitizePropsAndIngestInlineRefs(props: JsonObject): JsonObject {
            return buildJsonObject {
                props.forEach { (key, value) ->
                    if (key == "children" || key == "child" || key == "template") return@forEach
                    when {
                        // Ingest inline child objects on known component slots
                        (key == "entryPointChild" || key == "contentChild" || key == "triggerChild") &&
                            value is JsonObject &&
                            (value.containsKey("type") || value.containsKey("component")) -> {
                            ingestComponentElement(value)?.let { put(key, JsonPrimitive(it)) }
                        }
                        // Tabs items: [{ title, child: "id" | { type: ... } }]
                        (key == "tabItems" || key == "tabs") && value is JsonArray -> {
                            val normalizedTabs = JsonArray(
                                value.mapNotNull { tabEl ->
                                    val tabObj = tabEl as? JsonObject ?: return@mapNotNull null
                                    val childEl = tabObj["child"] ?: tabObj["content"]
                                    val resolvedChildId = when (childEl) {
                                        is JsonPrimitive -> childEl.contentOrNull
                                        is JsonObject -> ingestComponentElement(childEl)
                                        else -> null
                                    }
                                    buildJsonObject {
                                        tabObj.forEach { (tk, tv) ->
                                            if (tk != "child" && tk != "content") put(tk, tv)
                                        }
                                        resolvedChildId?.let { put("child", JsonPrimitive(it)) }
                                    }
                                }
                            )
                            put(key, normalizedTabs)
                        }
                        // Accordion items: [{ title, subtitle?, content?, child? }]
                        key == "items" && value is JsonArray -> {
                            val normalizedItems = JsonArray(
                                value.map { itemEl ->
                                    val itemObj = itemEl as? JsonObject ?: return@map itemEl
                                    val childEl = itemObj["child"]
                                    if (childEl is JsonObject && (childEl.containsKey("type") || childEl.containsKey("component"))) {
                                        val childId = ingestComponentElement(childEl)
                                        buildJsonObject {
                                            itemObj.forEach { (ik, iv) ->
                                                if (ik != "child") put(ik, iv)
                                            }
                                            childId?.let { put("child", JsonPrimitive(it)) }
                                        }
                                    } else {
                                        itemEl
                                    }
                                }
                            )
                            put(key, normalizedItems)
                        }
                        else -> put(key, value)
                    }
                }
            }
        }

        fun build(): A2uiSurfaceState {
            val resolvedRoot = when {
                components.containsKey(rootId) -> rootId
                components.containsKey("root") -> "root"
                else -> components.keys.firstOrNull() ?: rootId
            }
            return A2uiSurfaceState(
                surfaceId = surfaceId,
                title = title?.takeIf { it.isNotBlank() },
                subtitle = subtitle?.takeIf { it.isNotBlank() },
                badge = badge?.takeIf { it.isNotBlank() },
                badgeTone = badgeTone?.takeIf { it.isNotBlank() },
                footnote = footnote?.takeIf { it.isNotBlank() },
                chrome = chrome?.takeIf { it.isNotBlank() },
                expandable = expandable,
                catalogId = catalogId,
                rootId = resolvedRoot,
                components = components.toMap(),
                dataModel = dataModel,
                themeHint = themeHint,
                source = source,
                validationWarnings = warnings.distinct(),
            )
        }
    }

    private fun normalizeComponentType(raw: String): String {
        return when (raw.trim().lowercase()) {
            // Tier 1: A2UI v1.0 Basic Catalog
            "column", "vstack" -> "Column"
            "row", "hstack" -> "Row"
            "list", "listview" -> "List"
            "card", "surface", "container", "box" -> "Card"
            "tabs", "tabbar" -> "Tabs"
            "modal", "dialog", "sheet", "bottomsheet" -> "Modal"
            "divider", "separator", "hr" -> "Divider"
            "text", "label", "heading" -> "Text"
            "image", "img" -> "Image"
            "icon" -> "Icon"
            "video" -> "Video"
            "audioplayer", "audio" -> "AudioPlayer"
            "button", "cta" -> "Button"
            "textfield", "input", "textarea" -> "TextField"
            "checkbox" -> "CheckBox"
            "switch", "toggle" -> "Switch"
            "choicepicker", "multiplechoice", "select", "radiogroup" -> "ChoicePicker"
            "slider", "range" -> "Slider"
            "datetimeinput", "datepicker", "timepicker" -> "DateTimeInput"

            // Tier 2: LastChat Expressive & Editorial Catalog
            "metriccard", "statcard", "kpi", "metric" -> "MetricCard"
            "bentogrid", "bento", "grid" -> "BentoGrid"
            "chart", "barchart", "linechart", "areachart", "piechart", "donutchart", "sparkline" -> "Chart"
            "checklist", "tasklist", "tasks", "todolist", "builder" -> "Checklist"
            "photocollage", "mediagrid", "imagegrid", "photogrid", "collage", "gallerygrid" -> "PhotoCollage"
            "showcasecard", "productcard", "itemcard", "itemrow", "featurecard" -> "ShowcaseCard"
            "progressring", "gauge", "radialgauge" -> "ProgressRing"
            "progressbar", "progress", "linearprogress" -> "ProgressBar"
            "timeline" -> "Timeline"
            "badge", "tag", "pill" -> "Badge"
            "chipgroup", "chips" -> "ChipGroup"
            "accordion", "expandable", "expandablecard", "expander" -> "Accordion"
            "datatable", "table" -> "DataTable"
            "markdown", "markdownblock", "richtext" -> "Markdown"
            "codeblock", "code" -> "CodeBlock"
            "carousel", "pager", "gallery" -> "Carousel"
            "callout", "banner", "alert" -> "Callout"
            "segmentedtoggle", "segmentedcontrol", "segmented" -> "SegmentedToggle"
            "rating", "stars" -> "Rating"
            "stepper", "counter" -> "Stepper"

            // Tier 3: Sandboxed Escape Hatch & MCP Apps
            "webcanvas", "htmlcanvas", "html", "customvisual", "canvas" -> "WebCanvas"
            "mcpapp", "mcpappembed", "embed" -> "McpApp"

            else -> raw.trim()
        }
    }

    private fun withInferredChartType(rawType: String, props: JsonObject): JsonObject {
        if (props.containsKey("chartType") || props.containsKey("chart_type")) return props
        val inferred = when (rawType.trim().lowercase()) {
            "barchart" -> "bar"
            "linechart" -> "line"
            "areachart" -> "area"
            "piechart" -> "pie"
            "donutchart" -> "donut"
            "sparkline" -> "sparkline"
            else -> return props
        }
        return buildJsonObject {
            props.forEach { (k, v) -> put(k, v) }
            put("chartType", JsonPrimitive(inferred))
        }
    }

    private fun stripCodeFences(raw: String): String {
        val trimmed = raw.trim()
        val match = Regex("^```(?:json|jsonl|a2ui|lastchat-ui|lastchat_ui|genui)?\\s*([\\s\\S]*?)\\s*```$", RegexOption.IGNORE_CASE)
            .find(trimmed)
        return match?.groupValues?.getOrNull(1) ?: trimmed
    }

    private fun extractPartialJsonString(json: String, field: String): String? {
        val pattern = Regex("\"$field\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)")
        val raw = pattern.find(json)?.groupValues?.getOrNull(1) ?: return null
        return raw
            .replace("\\\"", "\"")
            .replace("\\n", " ")
            .replace("\\\\", "\\")
            .trim()
            .takeIf { it.isNotBlank() }
    }
}

fun isSafeA2uiUrl(url: String?, allowDataImage: Boolean = false): Boolean {
    val trimmed = url?.trim().orEmpty()
    if (trimmed.isBlank()) return false
    val lower = trimmed.lowercase()
    if (lower.startsWith("https://") || lower.startsWith("http://")) return true
    if (allowDataImage && lower.startsWith("data:image/")) return true
    return false
}

internal fun JsonObject.stringOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull

internal fun JsonObject.booleanOrNull(key: String): Boolean? =
    (this[key] as? JsonPrimitive)?.booleanOrNull

internal fun JsonObject.doubleOrNull(key: String): Double? =
    (this[key] as? JsonPrimitive)?.doubleOrNull

internal fun JsonObject.intOrNull(key: String): Int? =
    (this[key] as? JsonPrimitive)?.intOrNull

fun A2uiSurfaceState.toJsonElement(): JsonElement =
    JsonInstant.encodeToJsonElement(A2uiSurfaceState.serializer(), this)
