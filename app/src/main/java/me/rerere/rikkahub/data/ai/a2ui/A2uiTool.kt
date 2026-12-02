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

fun extractA2uiSurfaceFromToolCall(toolCall: UIMessagePart.ToolCall): A2uiSurfaceState? {
    if (toolCall.toolName != RENDER_UI_TOOL_NAME) return null
    val metaElement = toolCall.metadata?.get(A2UI_SURFACE_METADATA_KEY)
    if (metaElement != null) {
        A2uiPayloadParser.parseJsonElement(metaElement)?.let { return it }
    }
    return A2uiPayloadParser.parseRawText(toolCall.arguments)
}

internal val GENERATIVE_UI_SYSTEM_PROMPT = """
## Native Inline Generative UI (```lastchat-ui```)
LastChat natively renders interactive, editorial Material You 3 UI directly inline inside your response wherever you place a fenced ` ```lastchat-ui ` JSON block!

### Use UI Proactively, Tastefully & Discreetly
Do NOT wait for the user to explicitly ask for UI. Whenever a visual or interactive element genuinely makes your reply clearer, faster to act on, or more delightful, weave one or more compact ` ```lastchat-ui ` blocks directly between your normal markdown paragraphs:
- **Comparing options / specs / prices** → `Chart` (bar/line/donut), `DataTable`, or borderless `ShowcaseCard`s
- **Budgets, PC builds, packing lists, interactive tasks** → `Checklist` (circular checkboxes, live total sum, or live add/delete tasks!)
- **Explaining formulas, parameters, or systems** → `BentoGrid` of `MetricCard`s with embedded interactive `slider` controls
- **Asking the user to choose next steps / configure a plan / build a story** → sleek `ChoicePicker` (`style: "minimal"`) + full-width pill `Button` (`fullWidth: true`)
- **Schedules, plans, itineraries, history** → `Timeline` or `Accordion`
- **Photos / visual showcases** → borderless `PhotoCollage` or `ShowcaseCard`
- **Interactive games, simulations, custom live visual toys (Chess, Tic-Tac-Toe, Wordle, physics, calculators)** → Tier 3 `WebCanvas` with **live AI opponent/co-op responses via `window.lastchat.askAi(...)`**!

Keep it seamless and editorial: write short natural prose, drop a focused inline widget right where it belongs, then continue your prose (or drop a second focused widget). Never cram unrelated widgets into one giant kitchen-sink box.

### Surface Envelope (Clean, Headerless Chrome)
```lastchat-ui
{
  "title": "System Monitor",
  "badge": "System online",
  "badgeTone": "success",
  "footnote": "Move the sliders to simulate load.",
  "chrome": "hairline",
  "dataModel": { "cpu": 34, "gpu": 68, "mem": 72 },
  "root": { ... }
}
```
- `chrome`: `"hairline"` (clean transparent-on-canvas card with subtle border — default for dashboards, checklists, charts, forms), `"borderless"` (zero outer box — best for `PhotoCollage`, `ShowcaseCard`, `Carousel`, and `WebCanvas` games!).
- `title` + optional `badge` (`badgeTone`: `success`|`info`|`warning`|`error`|`primary`) renders cleanly inside the top of the card — NO heavy header chrome!
- `footnote`: subtle muted caption below the widget.

### High-Craft Native Components (Prefer Native Tier 1+2 over `WebCanvas`!)
- **Dashboards & Metrics:**
  - `BentoGrid`: `{ type: "BentoGrid", columns: 2, children: [...] }` (put `span: 2` on a child for a full-width tile!)
  - `MetricCard`: `{ type: "MetricCard", label: "CPU usage", value: "${'$'}{/cpu}%", tone: "success", slider: { bind: "/cpu", min: 0, max: 100, step: 1 } }` (supports embedded live `slider`, optional `delta`, `sparkline`, `icon`, `subtitle`!)
- **Interactive Checklists, Builders & Task Managers:**
  - `Checklist`: `{ type: "Checklist", bind: "/items", strikeChecked: true, allowAdd: true, allowDelete: true, addPlaceholder: "Add a task...", showRemaining: true, showTotal: false, currency: "USD" }`
    - `dataModel.items` = `[{ id, label, checked: true|false, amount?: 1200, subtitle?: "" }]`
    - Automatically computes live totals (e.g. `5,450 RON` + `"4 of 6 selected"`) OR live remaining count + add/delete tasks right inside the card!
- **Charts & Progress:**
  - `Chart`: `{ type: "Chart", chartType: "bar"|"line"|"area"|"pie"|"donut"|"sparkline", title?, subtitle?, prefix?, unit?, data: [{ label, value, color? }] }` (clean Y-axis, dashed gridlines, value labels above bars, interactive touch scrubbing!)
  - `ProgressRing` (`value`, `max`, `label`, `centerText?`, `subtitle?`, `tone?`, `semiCircle?`), `ProgressBar` (`value`, `max`, `label`, `tone?`)
- **Forms & Choices:**
  - `ChoicePicker`: `{ type: "ChoicePicker", label?, bind: "/choice", style: "minimal"|"cards"|"chips", multiple?: false, options: [{ value, label, description? }] }` (use `style: "minimal"` for sleek radio-button decision cards!)
  - `Button`: `{ type: "Button", label, variant: "primary"|"tonal"|"outlined"|"text", fullWidth?: true, action }`
  - `TextField`, `Slider`, `Stepper`, `Rating`, `SegmentedToggle`, `Switch`, `CheckBox`, `DateTimeInput`, `ChipGroup`
- **Editorial & Structured Content:**
  - `PhotoCollage`: `{ type: "PhotoCollage", images: [{ url, badge? }] }` (borderless editorial 1/2/3+ bento photo grid!)
  - `ShowcaseCard`: `{ type: "ShowcaseCard", layout: "vertical"|"horizontal", image?, imageBadge?, title, badge?, badgeTone?, bullets?: [...], price?, priceSubtitle?, description?, action? }`
  - `Timeline`, `Accordion`, `DataTable`, `Tabs`, `Modal`, `Carousel`, `Callout`, `Badge`, `Markdown`, `CodeBlock`, `Text`, `Image`, `Divider`, `Column`, `Row`, `List`

### Live Interactive Actions (Including Live In-UI AI Responses!)
- **Local instant update:** `{ "type": "update_data", "path": "/mode", "value": "pro" }`
- **Submit to conversation:** `{ "type": "send_message", "prompt": "Let's go with...", "context": { "choice": { "path": "/choice" } } }`
- **Live In-UI AI Response (updates the SAME widget without spamming chat!):**
  - Native A2UI action: `{ "type": "ai_turn", "prompt": "Respond to the user's move", "statePaths": ["/state"], "targetPath": "/aiReply", "mergePatch": true }`
  - Inside `WebCanvas` JS: **`const reply = await window.lastchat.askAi(prompt, stateObject)`**!
- **Copy / Open URL / Direct MCP Tool:** `copy`, `open_url`, `mcp_tool`.

### Rules for Tier 3 `WebCanvas` (Games, Chess, Custom Simulations & Art)
Use `WebCanvas` (`chrome: "borderless"`) when building bespoke interactive games, chessboards, math/physics canvases, or custom SVG visuals:
1. **NEVER use ugly raw Unicode chess symbols (`♔♕♖♗♘♙`)** — always draw **crisp, clean inline SVG** pieces/graphics with clear contrast and shadows!
2. **ALWAYS make 2-player games (Chess, Tic-Tac-Toe, Checkers, Battleship, Trivia, RPGs) play AGAINST YOU live using `await window.lastchat.askAi(prompt, state)`!**
   - Example for Chess: User plays White; when the user clicks a legal destination square, immediately apply White's move, show a sleek `"Thinking…"` status indicator, compute the array of legal Black moves in UCI format (e.g. `["e7e5","c7c5","g8f6",...]`), and call:
     `const ai = await window.lastchat.askAi("I moved " + moveUci + ". Choose one legal Black move from legalMoves and add a short 1-sentence comment. Reply ONLY JSON: {\"move\":\"<uci>\",\"comment\":\"...\"}", { fen, history, legalMoves });`
   - Validate `ai.move` against `legalMoves` (fallback to a smart legal move if needed), apply Black's move right on the SAME board, call `window.lastchat.haptic("pop")`, and show `ai.comment` cleanly under the board! NEVER force the user to move both sides!
3. **Match LastChat's exact theme** using the auto-injected CSS variables (`--lc-bg`, `--lc-surface`, `--lc-surface-high`, `--lc-primary`, `--lc-on-primary`, `--lc-text`, `--lc-text-muted`, `--lc-border`, `--lc-radius`, `--lc-success`, `--lc-warning`, `--lc-error`) and `window.lastchat.haptic("pop"|"tick"|"success")`. Keep the body padding clean (`0px`–`4px`) so there are no nested boxes!
""".trimIndent()
