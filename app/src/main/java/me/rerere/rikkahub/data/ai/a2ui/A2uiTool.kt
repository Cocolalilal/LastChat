package me.rerere.rikkahub.data.ai.a2ui

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.core.ToolApprovalMode
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.utils.JsonInstant

/**
 * Builds the built-in `render_ui` Generative UI tool for characters with `enableGenerativeUi = true`.
 *
 * Uses LastChat's 3-tier A2UI v1.0 architecture:
 * - Tier 1: A2UI v1.0 Basic Catalog (18 native Compose components styled with LastChat M3 Expressive + haptics)
 * - Tier 2: LastChat Expressive Catalog (BentoGrid, MetricCard, interactive Canvas Charts, ProgressRing,
 *           Timeline, Accordion, DataTable, SegmentedToggle, Stepper, Rating, Carousel, Callout, Markdown, CodeBlock)
 * - Tier 3: Sandboxed WebCanvas escape hatch (HTML/CSS/SVG/JS with injected LastChat theme tokens & haptics bridge)
 */
fun createGenerativeUiTool(): Tool {
    return Tool(
        name = RENDER_UI_TOOL_NAME,
        description = "Render a native, interactive LastChat A2UI interface directly inside the conversation (dashboards, charts, calculators, comparisons, itineraries, forms, timelines, quizzes, or custom WebCanvas visuals).",
        parameters = { generativeUiInputSchema() },
        approvalMode = ToolApprovalMode.Auto,
        systemPrompt = { _, _ -> GENERATIVE_UI_SYSTEM_PROMPT },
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
                            "Could not parse a valid A2UI component tree. Provide either `root` (a component object with `type` and nested `children`), `components` (A2UI flat list with `id`/`type`/`children`), or `html` for a WebCanvas."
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
                    put(
                        "note",
                        JsonPrimitive("The interactive UI surface is now visible inline to the user. Keep any accompanying text concise and complementary rather than repeating every number shown in the UI.")
                    )
                    // Lifted into ToolResult.metadata by GenerationHandler.extractA2uiSurfacePayloads()
                    put(TOOL_RESULT_A2UI_SURFACE_KEY, surface.toJsonElement())
                }
            }
        },
    )
}

private fun generativeUiInputSchema(): InputSchema = InputSchema.Obj(
    properties = buildJsonObject {
        put("title", buildJsonObject {
            put("type", "string")
            put("description", "Optional concise header title for the UI card.")
        })
        put("subtitle", buildJsonObject {
            put("type", "string")
            put("description", "Optional short subtitle or context line under the title.")
        })
        put("surfaceId", buildJsonObject {
            put("type", "string")
            put("description", "Optional stable identifier for this UI surface.")
        })
        put("themeHint", buildJsonObject {
            put("type", "string")
            put("description", "Optional subtle accent preference: primary, secondary, tertiary, or neutral.")
        })
        put("dataModel", buildJsonObject {
            put("type", "object")
            put("description", "Initial reactive state object bound to inputs and expressions via JSON Pointer paths like `/amount` or `\${/amount}`.")
        })
        put("root", buildJsonObject {
            put("type", "object")
            put("description", "Root component node (e.g. `{ type: \"Column\", children: [...] }`). Nested component objects inside `children` are automatically flattened into A2UI format.")
        })
        put("components", buildJsonObject {
            put("type", "array")
            put("description", "Optional A2UI v1.0 flat component array (`[{ id, type, props, children }]`) paired with `rootId`.")
            put("items", buildJsonObject { put("type", "object") })
        })
        put("rootId", buildJsonObject {
            put("type", "string")
            put("description", "Root component ID when supplying a flat `components` array (defaults to `root` or first component).")
        })
        put("messages", buildJsonObject {
            put("type", "array")
            put("description", "Optional raw A2UI v1.0 / v0.9 protocol message envelopes (`createSurface`, `updateComponents`, `updateDataModel`).")
            put("items", buildJsonObject { put("type", "object") })
        })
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

/**
 * Reads a persisted [A2uiSurfaceState] from a [UIMessagePart.ToolResult]'s metadata.
 */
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

/**
 * Extracts a live or persisted [A2uiSurfaceState] from a `render_ui` [UIMessagePart.ToolCall]
 * if its result hasn't been attached yet (e.g., immediately on completion or legacy replay).
 */
fun extractA2uiSurfaceFromToolCall(toolCall: UIMessagePart.ToolCall): A2uiSurfaceState? {
    if (toolCall.toolName != RENDER_UI_TOOL_NAME) return null
    val metaElement = toolCall.metadata?.get(A2UI_SURFACE_METADATA_KEY)
    if (metaElement != null) {
        A2uiPayloadParser.parseJsonElement(metaElement)?.let { return it }
    }
    return A2uiPayloadParser.parseRawText(toolCall.arguments)
}

private val GENERATIVE_UI_SYSTEM_PROMPT = """
## Generative UI (`$RENDER_UI_TOOL_NAME`)
You have access to `$RENDER_UI_TOOL_NAME`, which renders native, interactive LastChat A2UI surfaces directly inline in the chat with Material You 3 Expressive styling, concentric optical roundness, spring physics, and tactile haptics.

### When to use `$RENDER_UI_TOOL_NAME`
Use it whenever an interactive or visual layout communicates better than plain prose:
- Dashboards, KPI summaries, budgets, nutrition/fitness breakdowns, pros/cons comparisons
- Interactive calculators, sliders, planners, step-by-step checklists, flashcards, quizzes
- Charts (bar, line, area, pie/donut, sparkline), gauges/progress rings, timelines, structured tables
- Bespoke visual simulations or custom SVG/Canvas diagrams (via Tier 3 `WebCanvas`)
Do NOT use it for simple 1–2 sentence answers where normal text is cleaner.

### 3-Tier Component Catalog (Prefer Tier 1 + Tier 2 for native look & haptics)

**Tier 1 — A2UI v1.0 Native Primitives**
- Layout: `Column` (`gap`, `padding`, `alignment`), `Row` (`gap`, `alignment`, `wrap`), `List` (`children` or `template: { dataBinding: "/items", componentId }`, `direction`: `vertical`|`horizontal`), `Card` (`variant`: `filled`|`elevated`|`outlined`|`tonal`|`accent`, `padding`, `action`), `Tabs` (`tabs`: `[{ title, icon?, child }]`), `Modal` (`title`, `triggerLabel` or `entryPointChild`, `contentChild`), `Divider` (`label?`)
- Content: `Text` (`text`, `usageHint`: `h1`|`h2`|`h3`|`h4`|`body`|`caption`|`label`|`mono`, `tone`: `default`|`muted`|`primary`|`secondary`|`success`|`warning`|`error`), `Image` (`url`, `caption?`, `aspectRatio?`), `Icon` (`name`, `tone?`, `badged?`), `AudioPlayer` (`url`, `title?`), `Video` (`url`, `title?`)
- Inputs (bind via `value: { path: "/key" }` or `bind: "/key"`):
  - `Button` (`label`, `icon?`, `variant`: `primary`|`tonal`|`outlined`|`text`|`destructive`, `action`)
  - `TextField` (`label`, `placeholder?`, `bind`, `multiline?`, `checks?`)
  - `CheckBox` / `Switch` (`label`, `subtitle?`, `bind`)
  - `ChoicePicker` (`label?`, `bind`, `multiple?`, `layout`: `list`|`chips`, `options`: `[{ value, label, description?, icon? }]`)
  - `Slider` (`label`, `bind`, `min`, `max`, `step?`, `unit?`, `prefix?`)
  - `DateTimeInput` (`label`, `bind`, `mode`: `date`|`time`)

**Tier 2 — LastChat Expressive Visual Components**
- `BentoGrid`: responsive 2-column dashboard grid (`columns`: 2, `gap`, `children` — set `span: 2` on a child for full-width hero tiles!)
- `MetricCard`: KPI tile (`label`, `value`, `delta?`, `deltaTone`: `positive`|`negative`|`neutral`, `icon?`, `subtitle?`, `sparkline?`: `[numbers]`, `tone?`)
- `Chart`: native interactive Canvas chart with touch scrubbing (`chartType`: `bar`|`line`|`area`|`pie`|`donut`|`sparkline`, `title?`, `subtitle?`, `unit?`, `prefix?`, `data`: `[{ label, value, color? }]` or `series`: `[{ name, values: [numbers], color? }]` + `labels`: `[strings]`, `height?`)
- `ProgressRing`: circular progress/gauge (`value`, `max`, `label`, `centerText?`, `subtitle?`, `tone?`, `semiCircle?`)
- `ProgressBar`: linear progress bar (`value`, `max`, `label`, `valueLabel?`, `tone?`)
- `Timeline`: connected vertical timeline (`items`: `[{ title, subtitle?, time?, status?: "done"|"active"|"upcoming"|"warning", icon? }]`)
- `Badge`: semantic pill (`label`, `tone`: `default`|`primary`|`success`|`warning`|`error`|`info`, `icon?`)
- `ChipGroup`: filter/selection chips (`bind?`, `multiple?`, `options`: `[{ value, label, icon? }]`)
- `Accordion`: collapsible sections (`items`: `[{ title, subtitle?, icon?, expanded?, content?, child? }]`)
- `DataTable`: sortable native table (`columns`: `[{ key, label, align?: "left"|"right" }]`, `rows`: `[{ ... }]`)
- `Markdown` (`content`) & `CodeBlock` (`code`, `language`)
- `Carousel`: swipeable horizontal pages (`children`)
- `Callout`: semantic banner (`title`, `body`, `tone`: `info`|`tip`|`success`|`warning`|`error`, `icon?`, `action?`)
- `SegmentedToggle`: pill switcher (`bind`, `options`: `[{ value, label, icon? }]`)
- `Rating`: interactive star/score picker (`label?`, `bind`, `max`: 5)
- `Stepper`: `-` / value / `+` numeric control (`label`, `bind`, `min`, `max`, `step`, `unit?`)

**Tier 3 — Sandboxed `WebCanvas` Escape Hatch**
- `WebCanvas`: `{ type: "WebCanvas", title?: "...", height?: 300, html: "<!doctype html>..." }`
- Use ONLY when native Tier 1+2 cannot express what you need (bespoke animated SVG illustrations, interactive physics/math Canvas simulations, custom visual diagrams/games).
- LastChat automatically injects Material You 3 CSS variables into `:root`:
  `--lc-bg`, `--lc-surface`, `--lc-surface-high`, `--lc-surface-highest`, `--lc-primary`, `--lc-on-primary`, `--lc-primary-container`, `--lc-secondary`, `--lc-tertiary`, `--lc-text`, `--lc-text-muted`, `--lc-border`, `--lc-radius`, `--lc-radius-inner`, `--lc-success`, `--lc-warning`, `--lc-error`.
- Always style `WebCanvas` with those CSS variables so it matches the user's exact LastChat theme (light & dark!).
- Interactive JS bridge available: `window.lastchat.haptic("pop"|"tick"|"success"|"send")`, `window.lastchat.sendAction(name, payload)`, `window.lastchat.setState(path, value)`, `window.lastchat.copy(text)`, `window.lastchat.toast(msg)`.

### Reactive Bindings, Expressions & Actions
- Initialize values in `dataModel`, read them in strings with `${'$'}{/path}` or `{ "path": "/path" }`, or compute live values with `{ "call": "formatCurrency", "args": { "value": { "call": "mul", "args": { "a": { "path": "/qty" }, "b": 12.5 } }, "currency": "USD" } }`.
- Conditional visibility on any component: `visibleIf: { "call": "eq", "args": { "a": { "path": "/mode" }, "b": "advanced" } }`.
- Actions on `Button` / `Card` / `Callout`:
  - Send follow-up to chat: `{ "type": "send_message", "prompt": "Apply selected plan", "context": { "plan": { "path": "/plan" } } }`
  - Instant local state update: `{ "type": "update_data", "path": "/step", "value": 2 }`
  - Copy text: `{ "type": "copy", "value": { "path": "/summary" } }`
  - Open safe URL: `{ "type": "open_url", "url": "https://..." }`
  - Call MCP tool directly (when referencing an active MCP server): `{ "type": "mcp_tool", "serverId": "...", "toolName": "...", "arguments": { ... } }`

### Design Craft Rules
1. Design mobile-first (~360dp width): never cram >3 columns side-by-side; use `BentoGrid` (2 columns) and vertical rhythm.
2. Lead with visual hierarchy: pair a crisp `MetricCard` / `BentoGrid` / `ProgressRing` or `Chart` at the top with interactive controls (`SegmentedToggle`, `Slider`, `Tabs`, `Accordion`) below.
3. Make controls genuinely interactive using `dataModel` + `visibleIf` + math/format functions so users can explore numbers immediately with tactile haptic feedback.
4. Keep text inside cards crisp and scannable—save long explanations for your short prose reply outside the UI card.
""".trimIndent()
