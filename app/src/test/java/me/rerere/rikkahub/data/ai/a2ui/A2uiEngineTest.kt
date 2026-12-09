package me.rerere.rikkahub.data.ai.a2ui

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.ui.UIMessagePart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class A2uiEngineTest {

    @Test
    fun parseA2uiV1JsonlEnvelopes() {
        val jsonl = """
            {"createSurface":{"surfaceId":"trip_plan","title":"Tokyo Weekend","catalogId":"lastchat.expressive.v1"}}
            {"updateComponents":{"surfaceId":"trip_plan","rootId":"root","components":[{"id":"root","type":"Column","children":["kpi_1","btn_1"]},{"id":"kpi_1","type":"MetricCard","label":"Budget","value":"${'$'}{/budget}"},{"id":"btn_1","type":"Button","label":"Confirm","action":{"type":"send_message","prompt":"Book trip"}}]}}
            {"updateDataModel":{"surfaceId":"trip_plan","path":"/budget","value":"$1,250"}}
        """.trimIndent()

        val surface = A2uiPayloadParser.parseRawText(jsonl)
        assertNotNull(surface)
        assertEquals("trip_plan", surface!!.surfaceId)
        assertEquals("Tokyo Weekend", surface.title)
        assertEquals("root", surface.effectiveRootId())
        assertEquals(3, surface.components.size)
        val resolvedBudget = A2uiDataModel.resolveString(
            surface.components["kpi_1"]?.props?.get("value"),
            surface.dataModel,
        )
        assertEquals("$1,250", resolvedBudget)
    }

    @Test
    fun parseA2uiV09WrappedComponentsAndContentsArray() {
        val raw = """
            [
              {"surfaceUpdate":{"surfaceId":"s1","components":[
                {"id":"root","component":{"Card":{"child":"txt"}}},
                {"id":"txt","component":{"Text":{"text":{"path":"/greeting"}}}}
              ]}},
              {"dataModelUpdate":{"surfaceId":"s1","contents":[{"key":"greeting","valueString":"Hello LastChat"}]}},
              {"beginRendering":{"surfaceId":"s1","root":"root"}}
            ]
        """.trimIndent()

        val surface = A2uiPayloadParser.parseRawText(raw)
        assertNotNull(surface)
        assertEquals("Card", surface!!.components["root"]?.type)
        assertEquals(listOf("txt"), surface.components["root"]?.children)
        assertEquals(
            "Hello LastChat",
            A2uiDataModel.resolveString(surface.components["txt"]?.props?.get("text"), surface.dataModel),
        )
    }

    @Test
    fun parseCompactNestedTreeAndInferChartAlias() {
        val compact = """
            {
              "title": "Monthly Spend",
              "dataModel": { "qty": 3, "unitPrice": 25 },
              "root": {
                "type": "Column",
                "children": [
                  {
                    "type": "BarChart",
                    "title": "Categories",
                    "data": [
                      {"label": "Food", "value": 420},
                      {"label": "Travel", "value": 280}
                    ]
                  },
                  {
                    "type": "MetricCard",
                    "label": "Total",
                    "value": { "call": "mul", "args": { "a": { "path": "/qty" }, "b": { "path": "/unitPrice" } } }
                  }
                ]
              }
            }
        """.trimIndent()

        val surface = A2uiPayloadParser.parseRawText(compact)
        assertNotNull(surface)
        assertEquals("Monthly Spend", surface!!.title)
        val rootNode = surface.components[surface.effectiveRootId()]
        assertNotNull(rootNode)
        assertEquals(2, rootNode!!.children.size)

        val chartNode = surface.components[rootNode.children[0]]
        assertEquals("Chart", chartNode?.type)
        assertEquals("bar", chartNode?.props?.stringOrNull("chartType"))

        val metricNode = surface.components[rootNode.children[1]]
        assertEquals(75.0, A2uiDataModel.resolveDouble(metricNode?.props?.get("value"), surface.dataModel)!!, 0.001)
    }

    @Test
    fun dataModelPointerWriteExpressionsAndValidation() {
        val initial = buildJsonObject {
            put("items", buildJsonArray {
                add(buildJsonObject { put("name", "Espresso") })
                add(buildJsonObject { put("name", "Matcha") })
            })
        }
        val updated = A2uiDataModel.setAtPointer(initial, "/user/email", JsonPrimitive("dev@lastchat.app"))
        assertEquals(
            "dev@lastchat.app",
            A2uiDataModel.resolveString(buildJsonObject { put("path", "/user/email") }, updated),
        )

        // Template scope + @index
        val scope = A2uiBindScope(itemBasePath = "/items/1", itemIndex = 1)
        assertEquals(
            "Matcha",
            A2uiDataModel.resolveString(buildJsonObject { put("path", "name") }, updated, scope),
        )
        assertEquals(1, A2uiDataModel.resolveInt(JsonPrimitive("@index"), updated, scope))

        // Validation check
        val checks = buildJsonArray {
            add(buildJsonObject {
                put("call", "email")
                put("message", "Enter a valid email")
            })
        }
        assertNull(A2uiDataModel.evaluateValidationChecks(checks, JsonPrimitive("ok@example.com"), updated))
        assertEquals(
            "Enter a valid email",
            A2uiDataModel.evaluateValidationChecks(checks, JsonPrimitive("not-an-email"), updated),
        )
    }

    @Test
    fun renderUiToolLiftsSurfaceIntoToolResultMetadata() = runBlocking {
        val tool = createGenerativeUiTool()
        val args = buildJsonObject {
            put("title", "Quick Counter")
            put("dataModel", buildJsonObject { put("count", 2) })
            put("root", buildJsonObject {
                put("type", "Stepper")
                put("label", "Servings")
                put("bind", "/count")
            })
        }
        val rawResult = tool.execute(args)
        val rawPart = UIMessagePart.ToolResult(
            toolCallId = "call_1",
            toolName = RENDER_UI_TOOL_NAME,
            content = rawResult,
            arguments = args,
        )

        val extracted = extractA2uiSurfacePayloads(listOf(rawPart)).single()
        val contentObj = extracted.content as? JsonObject
        assertNotNull(contentObj)
        assertFalse(contentObj!!.containsKey(TOOL_RESULT_A2UI_SURFACE_KEY))
        assertEquals(true, contentObj.booleanOrNull("rendered"))

        val surface = extractA2uiSurface(extracted)
        assertNotNull(surface)
        assertEquals("Quick Counter", surface!!.title)
        assertEquals("Stepper", surface.components[surface.effectiveRootId()]?.type)
    }

    @Test
    fun mcpExtractorHandlesA2uiOverMcpAndMcpAppsSafely() = runBlocking {
        // 1. A2UI-over-MCP embedded resource
        val a2uiResourceResult = buildJsonArray {
            add(buildJsonObject {
                put("type", "resource")
                put("resource", buildJsonObject {
                    put("uri", "a2ui://weather/card")
                    put("mimeType", A2UI_MIME_TYPE)
                    put("text", """{"title":"Weather","root":{"type":"MetricCard","label":"Temp","value":"22°C"}}""")
                })
            })
        }
        val a2uiExtracted = McpUiPayloadExtractor.extract(
            serverId = "srv-1",
            toolName = "get_weather",
            rawContent = a2uiResourceResult,
        )
        assertNotNull(a2uiExtracted.surface)
        assertTrue(a2uiExtracted.surface!!.source is A2uiSurfaceSource.McpA2ui)
        assertEquals("Weather", a2uiExtracted.surface.title)

        // 2. MCP App via tool-level _meta.ui.resourceUri
        val mcpAppExtracted = McpUiPayloadExtractor.extract(
            serverId = "srv-2",
            toolName = "seat_picker",
            rawContent = buildJsonArray {
                add(buildJsonObject {
                    put("type", "text")
                    put("text", "Found 12 open seats")
                })
            },
            toolUiResourceUri = "ui://airline/seats",
            readResource = { uri ->
                if (uri == "ui://airline/seats") MCP_APP_MIME_TYPE to "<div>Seat Map</div>" else null
            },
        )
        assertNotNull(mcpAppExtracted.surface)
        assertTrue(mcpAppExtracted.surface!!.source is A2uiSurfaceSource.McpApp)
        assertEquals("McpApp", mcpAppExtracted.surface.components["root"]?.type)

        // Attach survives truncation wrapper
        val attached = McpUiPayloadExtractor.attachSurfaceToToolOutput(
            truncatedContent = JsonPrimitive("short summary"),
            surface = mcpAppExtracted.surface,
        ) as JsonObject
        assertTrue(attached.containsKey(TOOL_RESULT_A2UI_SURFACE_KEY))
    }

    @Test
    fun streamingHeaderAndUrlSafetyChecks() {
        val (title, subtitle) = A2uiPayloadParser.extractStreamingHeader(
            """{"title":"Habit Tracker","subtitle":"7-day overview","root":{"type":"Col"""
        )
        assertEquals("Habit Tracker", title)
        assertEquals("7-day overview", subtitle)

        assertTrue(isSafeA2uiUrl("https://lastchat.app"))
        assertTrue(isSafeA2uiUrl("data:image/png;base64,AAA", allowDataImage = true))
        assertFalse(isSafeA2uiUrl("javascript:alert(1)"))
        assertFalse(isSafeA2uiUrl("file:///etc/passwd"))
        assertFalse(isSafeA2uiUrl("content://media/external/images/1"))
    }

    @Test
    fun inlineFenceLanguagesAndEditorialEnvelopeAndNewComponents() {
        assertTrue(isInlineA2uiFenceLanguage("lastchat-ui"))
        assertTrue(isInlineA2uiFenceLanguage("LASTCHAT_UI"))
        assertTrue(isInlineA2uiFenceLanguage("a2ui"))
        assertTrue(isInlineA2uiFenceLanguage("genui"))
        assertFalse(isInlineA2uiFenceLanguage("json"))
        assertFalse(isInlineA2uiFenceLanguage("mermaid"))
        assertFalse(isInlineA2uiFenceLanguage(null))

        val payload = """
            ```lastchat-ui
            {
              "title": "System Monitor",
              "badge": "System online",
              "badgeTone": "success",
              "footnote": "Move sliders to simulate load.",
              "chrome": "hairline",
              "expandable": true,
              "dataModel": {
                "tasks": [
                  { "id": "t1", "label": "Buy SSD", "checked": true, "amount": 450 }
                ]
              },
              "root": {
                "type": "Column",
                "children": [
                  { "type": "TaskList", "bind": "/tasks", "allowAdd": true, "allowDelete": true },
                  { "type": "ImageGrid", "images": ["https://example.com/a.jpg"] },
                  { "type": "ProductCard", "title": "RTX 5070", "price": "$599" }
                ]
              }
            }
            ```
        """.trimIndent()

        val surface = A2uiPayloadParser.parseRawText(payload)
        assertNotNull(surface)
        assertEquals("System Monitor", surface!!.title)
        assertEquals("System online", surface.badge)
        assertEquals("success", surface.badgeTone)
        assertEquals("Move sliders to simulate load.", surface.footnote)
        assertEquals("hairline", surface.chrome)
        assertTrue(surface.expandable)

        val rootChildren = surface.components[surface.effectiveRootId()]?.children.orEmpty()
        assertEquals(3, rootChildren.size)
        assertEquals("Checklist", surface.components[rootChildren[0]]?.type)
        assertEquals("PhotoCollage", surface.components[rootChildren[1]]?.type)
        assertEquals("ShowcaseCard", surface.components[rootChildren[2]]?.type)
    }

    @Test
    fun arrayAppendAndRemoveDataModelHelpers() {
        val base = buildJsonObject {
            put("tasks", buildJsonArray {
                add(buildJsonObject { put("label", "One") })
                add(buildJsonObject { put("label", "Two") })
            })
        }
        val appended = A2uiDataModel.appendToArrayAtPointer(
            base,
            "/tasks",
            buildJsonObject { put("label", "Three") },
        )
        val afterAppend = A2uiDataModel.getAtPointer(appended, "/tasks") as? JsonArray
        assertNotNull(afterAppend)
        assertEquals(3, afterAppend!!.size)

        val removed = A2uiDataModel.removeFromArrayAtPointer(appended, "/tasks", 1)
        val afterRemove = A2uiDataModel.getAtPointer(removed, "/tasks") as? JsonArray
        assertNotNull(afterRemove)
        assertEquals(2, afterRemove!!.size)
        assertEquals(
            "Three",
            A2uiDataModel.resolveString(buildJsonObject { put("path", "/tasks/1/label") }, removed),
        )
    }

    @Test
    fun resolveActionContextPreservesArraysOfObjectsAndChecklists() {
        val dataModel = buildJsonObject {
            put("parts", buildJsonArray {
                add(buildJsonObject {
                    put("id", "p1")
                    put("label", "16 GB DDR4")
                    put("checked", true)
                    put("amount", 185)
                })
                add(buildJsonObject {
                    put("id", "p2")
                    put("label", "Monitor Light Bar")
                    put("checked", false)
                    put("amount", 160)
                })
            })
            put("tags", buildJsonArray {
                add(JsonPrimitive("desk"))
                add(JsonPrimitive("minimal"))
            })
            put("custom", buildJsonArray {
                add(buildJsonObject {
                    put("sku", "KB-75")
                    put("qty", 2)
                })
            })
            put("emptyList", buildJsonArray {})
        }

        val rawCtx = buildJsonObject {
            put("parts", buildJsonObject { put("path", "/parts") })
            put("tags", buildJsonObject { put("path", "/tags") })
            put("custom", buildJsonObject { put("path", "/custom") })
            put("emptyList", buildJsonObject { put("path", "/emptyList") })
        }

        val resolved = A2uiDataModel.resolveActionContext(rawCtx, dataModel)
        assertEquals(
            "- [x] 16 GB DDR4 (185)\n- [ ] Monitor Light Bar (160)",
            resolved["parts"],
        )
        assertEquals("desk, minimal", resolved["tags"])
        assertEquals("""[{"sku":"KB-75","qty":2}]""", resolved["custom"])
        assertEquals("[]", resolved["emptyList"])

        // String interpolation with array of objects should also preserve data
        val interpolated = A2uiDataModel.interpolateString("Items:\n\${/parts}", dataModel)
        assertTrue(interpolated.contains("[x] 16 GB DDR4 (185)"))
        assertTrue(interpolated.contains("[ ] Monitor Light Bar (160)"))
    }

    @Test
    fun genericalHasGenerativeUiEnabledByDefaultAndEditorialTreesAreAutoBorderless() {
        val generical = me.rerere.rikkahub.data.datastore.DEFAULT_ASSISTANTS.first { it.name == "Generical" }
        assertTrue(generical.enableGenerativeUi)

        // Side-by-side ShowcaseCards in a Row -> auto-borderless
        val sideBySide = A2uiPayloadParser.parseRawText(
            """
            {
              "root": {
                "type": "Row",
                "children": [
                  { "type": "ShowcaseCard", "title": "Petit Planet", "subtitle": "HoYoverse" },
                  { "type": "ShowcaseCard", "title": "Animal Crossing", "subtitle": "Nintendo" }
                ]
              }
            }
            """.trimIndent()
        )
        assertNotNull(sideBySide)
        assertTrue(me.rerere.rikkahub.ui.components.a2ui.isEditorialBorderlessTree(sideBySide!!))

        // Standalone DataTable -> auto-borderless
        val table = A2uiPayloadParser.parseRawText(
            """
            {
              "root": {
                "type": "DataTable",
                "columns": [{"key": "a", "label": "A"}],
                "rows": [{"a": "1"}]
              }
            }
            """.trimIndent()
        )
        assertNotNull(table)
        assertTrue(me.rerere.rikkahub.ui.components.a2ui.isEditorialBorderlessTree(table!!))

        // Self-framed MetricCard BentoGrid -> auto-borderless (no box-inside-box)
        val metricGrid = A2uiPayloadParser.parseRawText(
            """
            {
              "root": {
                "type": "BentoGrid",
                "children": [
                  { "type": "MetricCard", "label": "CPU", "value": "34%" }
                ]
              }
            }
            """.trimIndent()
        )
        assertNotNull(metricGrid)
        assertTrue(me.rerere.rikkahub.ui.components.a2ui.isEditorialBorderlessTree(metricGrid!!))

        // Interactive widget with form controls -> stays hairline card (not borderless)
        val interactiveWidget = A2uiPayloadParser.parseRawText(
            """
            {
              "root": {
                "type": "Column",
                "children": [
                  { "type": "MetricCard", "label": "Monthly", "value": "$1,200" },
                  { "type": "Slider", "label": "Rate", "min": 1, "max": 10, "bind": "/rate" }
                ]
              }
            }
            """.trimIndent()
        )
        assertNotNull(interactiveWidget)
        assertFalse(me.rerere.rikkahub.ui.components.a2ui.isEditorialBorderlessTree(interactiveWidget!!))
    }

    @Test
    fun streamingParserRepairsPartialJsonAndDropsIncompleteUrls() {
        // 1. Mid-string display value streams character-by-character
        val midText = """{"root":{"type":"MetricCard","label":"Avg Wait","value":"47 da"""
        val s1 = A2uiPayloadParser.parseStreamingText(midText)
        assertNotNull(s1)
        val root1 = s1!!.components[s1.effectiveRootId()]!!
        assertEquals("MetricCard", root1.type)
        assertEquals("Avg Wait", (root1.props["label"] as JsonPrimitive).content)
        assertEquals("47 da", (root1.props["value"] as JsonPrimitive).content)

        // 2. Unclosed image URL is dropped until closing quote arrives, while title still streams
        val midUrl = """{"root":{"type":"ShowcaseCard","title":"Petit Planet","image":"https://cdn.example.com/im"""
        val s2 = A2uiPayloadParser.parseStreamingText(midUrl)
        assertNotNull(s2)
        val root2 = s2!!.components[s2.effectiveRootId()]!!
        assertEquals("Petit Planet", (root2.props["title"] as JsonPrimitive).content)
        assertNull(root2.props["image"])

        // 3. Unclosed object key, dangling colon, and incomplete number/boolean literals repair cleanly
        val midKey = """{"root":{"type":"MetricCard","label":"Wait","value":"47 days","del"""
        assertNotNull(A2uiPayloadParser.parseStreamingText(midKey))
        val danglingColon = """{"root":{"type":"MetricCard","label":"Wait","value": """
        assertNotNull(A2uiPayloadParser.parseStreamingText(danglingColon))
        val midLiteral = """{"root":{"type":"Chart","data":[{"label":"Jan","value":42},{"label":"Feb","value":12."""
        val s3 = A2uiPayloadParser.parseStreamingText(midLiteral)
        assertNotNull(s3)

        // 4. Half-typed second child type is pruned while first child renders live
        val midSecondChild = """{"root":{"type":"Row","children":[{"type":"MetricCard","label":"Queue","value":"47d"},{"type":"Metr"""
        val s4 = A2uiPayloadParser.parseStreamingText(midSecondChild)
        assertNotNull(s4)
        assertEquals(1, s4!!.components[s4.effectiveRootId()]!!.children.size)

        // 5. Partial WebCanvas HTML streams live into the persistent DOM-morphing shell
        val midWeb = """{"root":{"type":"WebCanvas","title":"Chess","html":"<style>.b{color:red}</style><svg><rect width=\"10\" height=\"10\"/>"""
        val s5 = A2uiPayloadParser.parseStreamingText(midWeb)
        assertNotNull(s5)
        val root5 = s5!!.components[s5.effectiveRootId()]!!
        assertEquals("WebCanvas", root5.type)
        assertTrue((root5.props["html"] as JsonPrimitive).content.contains("<rect"))
    }

    @Test
    fun analyzeStreamingHtmlHandlesStylesScriptsAndPartialTags() {
        // 1. Unclosed <style> holds back live reveal (zero FOUC) and never leaks CSS into bodyHtml
        val midStyle = me.rerere.rikkahub.ui.components.a2ui.analyzeStreamingHtml(
            "<style>.board { display: grid; grid-template"
        )
        assertTrue(midStyle.hasUnclosedStyle)
        assertFalse(midStyle.readyToRevealLive)
        assertEquals("", midStyle.bodyHtml)

        // 2. Closed <style> + visible markup strips incomplete trailing tag and reveals live
        val midDom = me.rerere.rikkahub.ui.components.a2ui.analyzeStreamingHtml(
            "<style>.card{padding:8px}</style><div class=\"card\"><h3>Chess</h3><button class=\"bt"
        )
        assertFalse(midDom.hasUnclosedStyle)
        assertTrue(midDom.hasVisibleDom)
        assertTrue(midDom.readyToRevealLive)
        assertEquals(".card{padding:8px}", midDom.stylesCss)
        assertTrue(midDom.bodyHtml.contains("<h3>Chess</h3>"))
        assertFalse(midDom.bodyHtml.contains("<button class=\"bt"))

        // 3. Unclosed <script> is stripped from bodyHtml and never leaks raw JS
        val midScript = me.rerere.rikkahub.ui.components.a2ui.analyzeStreamingHtml(
            "<style>.c{}</style><div>Score: 10</div><script>const x = 1; draw("
        )
        assertTrue(midScript.hasUnclosedScript)
        assertTrue(midScript.readyToRevealLive)
        assertFalse(midScript.bodyHtml.contains("const x"))

        // 4. Pure empty <canvas> with no visible DOM yet stays in calm shimmer until finalized
        val emptyCanvas = me.rerere.rikkahub.ui.components.a2ui.analyzeStreamingHtml(
            "<style>canvas{width:100%}</style><canvas id=\"sim\"></canvas><script>requestAnimationFrame("
        )
        assertFalse(emptyCanvas.hasVisibleDom)
        assertFalse(emptyCanvas.readyToRevealLive)

        // 5. Completed HTML extracts styles, body, body class/style, and scripts cleanly in order
        val complete = me.rerere.rikkahub.ui.components.a2ui.analyzeStreamingHtml(
            "<style>body{margin:0}</style><body class=\"game-root\" style=\"display:flex\"><div>Ready</div><script>init();</script></body>"
        )
        assertEquals("body{margin:0}", complete.stylesCss)
        assertEquals("<div>Ready</div>", complete.bodyHtml)
        assertEquals("game-root", complete.bodyClass)
        assertEquals("display:flex", complete.bodyStyle)
        assertEquals(listOf("init();"), complete.scripts)
        assertTrue(complete.readyToRevealLive)
    }
}

