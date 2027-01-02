package me.rerere.rikkahub.data.ai.a2ui

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.core.ToolApprovalMode
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.utils.JsonInstant

/**
 * Builds the `render_ui` tool for tool-calling workflows.
 * Note: [GENERATIVE_UI_SYSTEM_PROMPT] is injected directly in `GenerationHandler.buildMessages`
 * whenever `assistant.enableGenerativeUi == true` so models can emit seamless inline
 * ```lastchat-ui``` blocks interleaved with prose (zero tool-call stall!) OR invoke `render_ui`.
 */
fun createGenerativeUiTool(): Tool {
    return Tool(
        name = RENDER_UI_TOOL_NAME,
        description = "Optional tool fallback to render a LastChat A2UI surface. Prefer emitting inline ```lastchat-ui``` JSON blocks directly inside your reply so prose and visual UI flow seamlessly together.",
        parameters = { generativeUiInputSchema() },
        approvalMode = ToolApprovalMode.Auto,
        systemPrompt = { _, _ -> "" },
        execute = { args ->
            val surface = A2uiPayloadParser.parseJsonElement(
                element = args,
                source = A2uiSurfaceSource.ModelTool,
            )
            if (surface == null || !surface.isRenderable) {
                buildJsonObject {
                    put("rendered", JsonPrimitive(false))
                    put(
                        "error",
                        JsonPrimitive(
                            "Could not parse a valid A2UI component tree. Provide `root` (component with `type` and `children`), `components` (A2UI flat list), or `html` for a WebCanvas."
                        )
                    )
                }
            } else {
                buildJsonObject {
                    put("rendered", JsonPrimitive(true))
                    put("surfaceId", JsonPrimitive(surface.surfaceId))
                    surface.title?.let { put("title", JsonPrimitive(it)) }
                    put("componentCount", JsonPrimitive(surface.components.size))
                    if (surface.validationWarnings.isNotEmpty()) {
                        put(
                            "warnings",
                            JsonArray(surface.validationWarnings.map { JsonPrimitive(it) })
                        )
                    }
                    put(TOOL_RESULT_A2UI_SURFACE_KEY, surface.toJsonElement())
                }
            }
        },
    )
}

private fun generativeUiInputSchema(): InputSchema = InputSchema.Obj(
    properties = buildJsonObject {
        put("title", buildJsonObject { put("type", "string") })
        put("badge", buildJsonObject { put("type", "string") })
        put("badgeTone", buildJsonObject { put("type", "string") })
        put("footnote", buildJsonObject { put("type", "string") })
        put("chrome", buildJsonObject { put("type", "string"); put("description", "auto | hairline | borderless | card") })
        put("expandable", buildJsonObject { put("type", "boolean") })
        put("surfaceId", buildJsonObject { put("type", "string") })
        put("dataModel", buildJsonObject { put("type", "object") })
        put("root", buildJsonObject { put("type", "object") })
        put("components", buildJsonObject {
            put("type", "array")
            put("items", buildJsonObject { put("type", "object") })
        })
        put("rootId", buildJsonObject { put("type", "string") })
    },
    required = emptyList(),
)

/**
 * Extracts any [TOOL_RESULT_A2UI_SURFACE_KEY] payloads from [results] into
 * `ToolResult.metadata[A2UI_SURFACE_METADATA_KEY]` and removes the heavy UI payload
 * from `ToolResult.content` so subsequent LLM turns stay lean and clean.
 */
fun extractA2uiSurfacePayloads(
    results: List<UIMessagePart.ToolResult>,
): List<UIMessagePart.ToolResult> {
    return results.map { result ->
        val content = result.content
        if (content is JsonObject && content.containsKey(TOOL_RESULT_A2UI_SURFACE_KEY)) {
            val surfaceElement = content[TOOL_RESULT_A2UI_SURFACE_KEY]
            val sanitizedContent = JsonObject(content.toMutableMap().apply {
                remove(TOOL_RESULT_A2UI_SURFACE_KEY)
            })
            val mergedMetadata = buildJsonObject {
                result.metadata?.forEach { (k, v) -> put(k, v) }
                if (surfaceElement != null) {
                    put(A2UI_SURFACE_METADATA_KEY, surfaceElement)
                }
            }
            result.copy(
                content = sanitizedContent,
                metadata = mergedMetadata,
            )
        } else {
            result
        }
    }
}

fun extractA2uiSurface(result: UIMessagePart.ToolResult): A2uiSurfaceState? {
    val metaElement = result.metadata?.get(A2UI_SURFACE_METADATA_KEY)
    if (metaElement != null) {
        return runCatching {
            JsonInstant.decodeFromJsonElement(A2uiSurfaceState.serializer(), metaElement)
        }.getOrNull()?.takeIf { it.isRenderable }
            ?: A2uiPayloadParser.parseJsonElement(metaElement)
    }
    return null
}

fun extractA2uiSurfaceFromToolCall(
    toolCall: UIMessagePart.ToolCall,
    allowStreaming: Boolean = false,
): A2uiSurfaceState? {
    if (toolCall.toolName != RENDER_UI_TOOL_NAME) return null
    val metaElement = toolCall.metadata?.get(A2UI_SURFACE_METADATA_KEY)
    if (metaElement != null) {
        A2uiPayloadParser.parseJsonElement(metaElement)?.let { return it }
    }
    return if (allowStreaming) {
        A2uiPayloadParser.parseStreamingText(toolCall.arguments)
    } else {
        A2uiPayloadParser.parseRawText(toolCall.arguments)
    }
}

internal val GENERATIVE_UI_SYSTEM_PROMPT = """
## Native Inline Generative UI (```lastchat-ui```)
LastChat renders native Material You 3 UI wherever you place a fenced ` ```lastchat-ui ` JSON block inside your reply.

### Compositional Design Craft
- **Think like a visual editor, not a chatbot dumping one box.** When a visual layout makes an answer richer, faster to scan, or interactive, weave **multiple compact, focused** ` ```lastchat-ui ` blocks across the sections of your reply right between your markdown headings and paragraphs.
- **Compose primitives freely:** pair `Row` / `BentoGrid` (2–3 equal columns) or `Column` with `ShowcaseCard` (vertical cards with image + title + subtitle/bullets, or horizontal image + copy rows), `PhotoCollage`, `DataTable`, `MetricCard` (with optional live `slider`), `Checklist`, `Chart`, `ChoicePicker`, `Timeline`, `Accordion`, `Callout`, or `WebCanvas`.
- Prefer composed visual blocks (e.g. side-by-side `ShowcaseCard`s or a `PhotoCollage`) over stacking raw markdown image links or long repetitive bullet walls.
- **Chrome:** editorial visual blocks (`ShowcaseCard`, `PhotoCollage`, `DataTable`, `WebCanvas`, and `Row`/`BentoGrid`/`Column` of them) render **borderless** right on the canvas automatically; interactive tools/dashboards (`MetricCard`, `Checklist`, `Chart`, `ChoicePicker`) use a clean `"hairline"` frame. Set `"chrome": "borderless"|"hairline"` only when overriding.

### Envelope & Native Components
```lastchat-ui
{ "title"?: "...", "badge"?: "...", "badgeTone"?: "primary|success|warning|error|info", "footnote"?: "...", "chrome"?: "auto|borderless|hairline", "dataModel"?: {}, "root": { ... } }
```
- **Layout:** `Column`, `Row` (2–3 cards/columns auto-equal-width, top-aligned), `BentoGrid` (`columns: 2|3`, child `span?: 2`), `List`, `Tabs`, `Carousel`, `Modal`, `Divider`, `Card`
- **Visual & Editorial:**
  - `ShowcaseCard`: `{ type: "ShowcaseCard", layout: "vertical"|"horizontal", image?, imageBadge?, title, subtitle?, badge?, badgeTone?, description?, bulletsTitle?, bullets?: [...], price?, priceSubtitle?, action? }`
  - `SourceCard`: `{ type: "SourceCard", conv_name, turn_no, snippet, timestamp, conv_id, msg_id? }` — **when citing a memory or past conversation, render a `SourceCard` instead of a bare text citation.** Its "Jump to source" button dispatches `navigate_chat`.
  - `PhotoCollage`: `{ type: "PhotoCollage", images: [{ url, badge? }] }`
  - `DataTable`: `{ type: "DataTable", columns: [{ key, label, align? }], rows: [...] }` (borderless, sortable, auto-styles `Yes`/`No`)
  - `Timeline`, `Accordion`, `Callout`, `Badge`, `Text`, `Markdown`, `Image`, `CodeBlock`
- **Metrics, Charts & Interactive:**
  - `MetricCard`: `{ type: "MetricCard", label, value: "${'$'}{/v}", tone?, delta?, sparkline?, slider?: { bind, min, max, step } }`
  - `Checklist`: `{ type: "Checklist", bind: "/items", strikeChecked?, allowAdd?, allowDelete?, showRemaining?, showTotal?, currency? }` (`items`: `[{ id, label, checked, amount?, subtitle? }]`)
  - `Chart`: `{ type: "Chart", chartType: "bar|line|area|pie|donut|sparkline", title?, prefix?, unit?, data: [{ label, value, color? }] }`
  - `ChoicePicker` (`bind`, `style: "minimal|cards|chips"`, `multiple?`, `options`), `Button` (`label`, `variant: "primary|tonal|outlined|text"`, `fullWidth?`, `action`), `ProgressRing`, `ProgressBar`, `Slider`, `Stepper`, `Rating`, `SegmentedToggle`, `Switch`, `CheckBox`, `TextField`, `DateTimeInput`, `ChipGroup`

### Actions & Live In-UI AI (`WebCanvas`)
- `update_data` (`path`, `value`), `send_message` (`prompt`, `context`), `copy`, `open_url`, `navigate_chat` (`conv_id`, optional `msg_id` to jump to a message or open at the bottom), `mcp_tool`, or **`ai_turn`** (`prompt`, `statePaths`, `targetPath`, `mergePatch: true`) to update the same widget in-place.
- For bespoke games/simulations (`WebCanvas`, `chrome: "borderless"`): draw crisp **inline SVG** (never raw Unicode chess symbols), match theme CSS vars (`--lc-bg`, `--lc-surface`, `--lc-primary`, `--lc-text`, `--lc-text-muted`, `--lc-border`), call `window.lastchat.haptic("pop"|"tick"|"success")`, and for 2-player games play against the user live via `await window.lastchat.askAi(prompt, stateObject)` so the user never has to move both sides.
""".trimIndent()
