package me.rerere.rikkahub.data.ai.a2ui

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

data class McpUiExtractionResult(
    val llmContent: JsonElement,
    val surface: A2uiSurfaceState?,
)

/**
 * Extracts A2UI-over-MCP (`application/a2ui+json`, `a2ui://`) and MCP Apps (`ui://`,
 * `text/html;profile=mcp-app`) payloads from serialized MCP tool results before text truncation,
 * while returning a clean, concise LLM-readable summary.
 */
object McpUiPayloadExtractor {

    suspend fun extract(
        serverId: String,
        toolName: String,
        rawContent: JsonElement,
        toolUiResourceUri: String? = null,
        readResource: suspend (uri: String) -> Pair<String?, String?>? = { null },
    ): McpUiExtractionResult {
        var detectedSurface: A2uiSurfaceState? = null
        val llmItems = mutableListOf<JsonElement>()

        val contentItems: List<JsonElement> = when (rawContent) {
            is JsonArray -> rawContent.toList()
            else -> listOf(rawContent)
        }

        for (item in contentItems) {
            val obj = item as? JsonObject
            if (obj == null) {
                llmItems += item
                continue
            }

            // 1. EmbeddedResource: { type: "resource", resource: { uri, mimeType, text } }
            val embedded = (obj["resource"] as? JsonObject)
                ?: if (obj.containsKey("uri") && (obj.containsKey("text") || obj.containsKey("mimeType"))) obj else null
            if (embedded != null) {
                val uri = embedded.stringOrNull("uri").orEmpty()
                val mime = embedded.stringOrNull("mimeType").orEmpty().lowercase()
                val text = embedded.stringOrNull("text")

                when {
                    isA2uiResource(uri, mime) -> {
                        val payloadText = text ?: if (uri.isNotBlank()) readResource(uri)?.second else null
                        if (!payloadText.isNullOrBlank()) {
                            val parsed = A2uiPayloadParser.parseRawText(
                                raw = payloadText,
                                source = A2uiSurfaceSource.McpA2ui(
                                    serverId = serverId,
                                    toolName = toolName,
                                    resourceUri = uri.takeIf { it.isNotBlank() },
                                ),
                                fallbackTitle = formatToolTitle(toolName),
                            )
                            if (parsed != null) {
                                detectedSurface = parsed
                                llmItems += buildJsonObject {
                                    put("type", "text")
                                    put("text", "[Rendered native A2UI surface from MCP tool '$toolName': ${parsed.title ?: parsed.surfaceId}]")
                                }
                                continue
                            }
                        }
                    }

                    isMcpAppResource(uri, mime) -> {
                        val html = text ?: if (uri.isNotBlank()) readResource(uri)?.second else null
                        if (!html.isNullOrBlank()) {
                            detectedSurface = buildMcpAppSurface(
                                serverId = serverId,
                                toolName = toolName,
                                resourceUri = uri.ifBlank { "ui://$toolName" },
                                html = html,
                                initialData = rawContent,
                            )
                            llmItems += buildJsonObject {
                                put("type", "text")
                                put("text", "[Rendered interactive MCP App '$uri' from '$toolName']")
                            }
                            continue
                        }
                    }
                }
            }

            // 2. ResourceLink: { type: "resource_link", uri: "ui://..." | "a2ui://...", mimeType? }
            val linkUri = obj.stringOrNull("uri").orEmpty()
            val linkMime = obj.stringOrNull("mimeType").orEmpty().lowercase()
            if (linkUri.isNotBlank() && (isA2uiResource(linkUri, linkMime) || isMcpAppResource(linkUri, linkMime))) {
                val fetched = readResource(linkUri)
                val fetchedMime = fetched?.first?.lowercase().orEmpty().ifBlank { linkMime }
                val fetchedText = fetched?.second
                if (!fetchedText.isNullOrBlank()) {
                    if (isA2uiResource(linkUri, fetchedMime)) {
                        val parsed = A2uiPayloadParser.parseRawText(
                            raw = fetchedText,
                            source = A2uiSurfaceSource.McpA2ui(serverId, toolName, linkUri),
                            fallbackTitle = formatToolTitle(toolName),
                        )
                        if (parsed != null) {
                            detectedSurface = parsed
                            llmItems += buildJsonObject {
                                put("type", "text")
                                put("text", "[Rendered native A2UI surface from MCP resource '$linkUri']")
                            }
                            continue
                        }
                    } else if (isMcpAppResource(linkUri, fetchedMime)) {
                        detectedSurface = buildMcpAppSurface(
                            serverId = serverId,
                            toolName = toolName,
                            resourceUri = linkUri,
                            html = fetchedText,
                            initialData = rawContent,
                        )
                        llmItems += buildJsonObject {
                            put("type", "text")
                            put("text", "[Rendered interactive MCP App from '$linkUri']")
                        }
                        continue
                    }
                }
            }

            // 3. TextContent carrying an explicit A2UI protocol envelope
            val textVal = obj.stringOrNull("text")
            if (detectedSurface == null && !textVal.isNullOrBlank() && looksLikeA2uiEnvelope(textVal)) {
                val parsed = A2uiPayloadParser.parseRawText(
                    raw = textVal,
                    source = A2uiSurfaceSource.McpA2ui(serverId, toolName),
                    fallbackTitle = formatToolTitle(toolName),
                )
                if (parsed != null) {
                    detectedSurface = parsed
                    llmItems += buildJsonObject {
                        put("type", "text")
                        put("text", "[Rendered native A2UI surface from MCP tool '$toolName': ${parsed.title ?: parsed.surfaceId}]")
                    }
                    continue
                }
            }

            llmItems += item
        }

        // 4. Tool-level `_meta.ui.resourceUri` (SEP-1865 MCP Apps declaration on the tool definition)
        if (detectedSurface == null && !toolUiResourceUri.isNullOrBlank()) {
            val fetched = readResource(toolUiResourceUri)
            val fetchedMime = fetched?.first?.lowercase().orEmpty()
            val fetchedText = fetched?.second
            if (!fetchedText.isNullOrBlank()) {
                detectedSurface = if (isA2uiResource(toolUiResourceUri, fetchedMime)) {
                    A2uiPayloadParser.parseRawText(
                        raw = fetchedText,
                        source = A2uiSurfaceSource.McpA2ui(serverId, toolName, toolUiResourceUri),
                        fallbackTitle = formatToolTitle(toolName),
                    )
                } else {
                    buildMcpAppSurface(
                        serverId = serverId,
                        toolName = toolName,
                        resourceUri = toolUiResourceUri,
                        html = fetchedText,
                        initialData = rawContent,
                    )
                }
            }
        }

        val cleanContent: JsonElement = if (rawContent is JsonArray) {
            JsonArray(llmItems)
        } else {
            llmItems.firstOrNull() ?: rawContent
        }

        return McpUiExtractionResult(
            llmContent = cleanContent,
            surface = detectedSurface,
        )
    }

    fun attachSurfaceToToolOutput(
        truncatedContent: JsonElement,
        surface: A2uiSurfaceState?,
    ): JsonElement {
        if (surface == null) return truncatedContent
        return buildJsonObject {
            put("result", truncatedContent)
            put(TOOL_RESULT_A2UI_SURFACE_KEY, surface.toJsonElement())
        }
    }

    private fun isA2uiResource(uri: String, mime: String): Boolean {
        return uri.startsWith("a2ui://", ignoreCase = true) ||
            mime.contains("application/a2ui+json") ||
            mime.contains("a2ui")
    }

    private fun isMcpAppResource(uri: String, mime: String): Boolean {
        return uri.startsWith("ui://", ignoreCase = true) ||
            mime.contains("profile=mcp-app") ||
            mime == "text/html"
    }

    private fun looksLikeA2uiEnvelope(text: String): Boolean {
        val trimmed = text.trim()
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) return false
        return trimmed.contains("\"createSurface\"") ||
            trimmed.contains("\"updateComponents\"") ||
            trimmed.contains("\"surfaceUpdate\"") ||
            trimmed.contains("\"beginRendering\"")
    }

    private fun buildMcpAppSurface(
        serverId: String,
        toolName: String,
        resourceUri: String,
        html: String,
        initialData: JsonElement,
    ): A2uiSurfaceState {
        val title = formatToolTitle(toolName)
        return A2uiSurfaceState(
            surfaceId = "mcp_app_${toolName}_${resourceUri.hashCode().toUInt()}",
            title = title,
            subtitle = "MCP App",
            catalogId = LASTCHAT_EXPRESSIVE_CATALOG_ID,
            rootId = "root",
            components = mapOf(
                "root" to A2uiComponentNode(
                    id = "root",
                    type = "McpApp",
                    props = buildJsonObject {
                        put("html", JsonPrimitive(html))
                        put("serverId", JsonPrimitive(serverId))
                        put("toolName", JsonPrimitive(toolName))
                        put("resourceUri", JsonPrimitive(resourceUri))
                        put("initialToolResult", initialData)
                    },
                )
            ),
            source = A2uiSurfaceSource.McpApp(
                serverId = serverId,
                toolName = toolName,
                resourceUri = resourceUri,
            ),
        )
    }

    private fun formatToolTitle(toolName: String): String =
        toolName.replace('_', ' ').replace('-', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
}
