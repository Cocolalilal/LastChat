package me.rerere.rikkahub.data.ai.tools

import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.AdditionalContext
import kotlin.uuid.Uuid

/**
 * Tools allowing an assistant to list, enable/disable, add, edit, and delete Additional Context entries.
 */
internal fun buildAdditionalContextTools(
    settingsStore: SettingsStore,
    assistantId: String? = null,
): List<Tool> {
    val parsedAssistantId = assistantId?.let { runCatching { Uuid.parse(it) }.getOrNull() }

    val listTool = Tool(
        name = "additional_context_list",
        description = "List Additional Context entries configured in the app (including id, name, enabled state, and prompt).",
        parameters = { InputSchema.Obj(properties = buildJsonObject {}, required = emptyList()) },
        execute = {
            val contexts = settingsStore.settingsFlow.value.additionalContexts
            buildJsonObject {
                putJsonArray("items") {
                    contexts.forEach { ctx ->
                        add(buildJsonObject {
                            put("id", ctx.id.toString())
                            put("name", ctx.name)
                            put("enabled", ctx.enabled)
                            put("allAssistants", ctx.allAssistants)
                            put("prompt", ctx.prompt)
                        })
                    }
                }
                put("count", contexts.size)
            }
        },
    )

    val addTool = Tool(
        name = "additional_context_add",
        description = "Create a new Additional Context prompt snippet.",
        parameters = {
            InputSchema.Obj(
                properties = buildJsonObject {
                    put("name", buildJsonObject {
                        put("type", "string")
                        put("description", "Short label for this additional context.")
                    })
                    put("prompt", buildJsonObject {
                        put("type", "string")
                        put("description", "Prompt text injected when enabled.")
                    })
                    put("enabled", buildJsonObject {
                        put("type", "boolean")
                        put("description", "Whether enabled immediately (default true).")
                    })
                    put("allAssistants", buildJsonObject {
                        put("type", "boolean")
                        put("description", "Apply to all assistants (default false; assigns to current assistant).")
                    })
                },
                required = listOf("name", "prompt"),
            )
        },
        execute = { args ->
            val p = args.jsonObject
            val name = p["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val prompt = p["prompt"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (name.isBlank() || prompt.isBlank()) {
                return@Tool buildJsonObject { put("error", "name and prompt are required") }
            }
            val enabled = p["enabled"]?.jsonPrimitive?.booleanOrNull ?: true
            val allAssistants = p["allAssistants"]?.jsonPrimitive?.booleanOrNull ?: false
            val newItem = AdditionalContext(
                name = name,
                prompt = prompt,
                enabled = enabled,
                allAssistants = allAssistants,
                assistantIds = if (!allAssistants && parsedAssistantId != null) setOf(parsedAssistantId) else emptySet(),
            )
            settingsStore.update { cur -> cur.copy(additionalContexts = cur.additionalContexts + newItem) }
            buildJsonObject {
                put("ok", true)
                put("id", newItem.id.toString())
                put("name", newItem.name)
            }
        },
    )

    val setEnabledTool = Tool(
        name = "additional_context_set_enabled",
        description = "Enable or disable an existing Additional Context entry by id.",
        parameters = {
            InputSchema.Obj(
                properties = buildJsonObject {
                    put("id", buildJsonObject { put("type", "string") })
                    put("enabled", buildJsonObject { put("type", "boolean") })
                },
                required = listOf("id", "enabled"),
            )
        },
        execute = { args ->
            val p = args.jsonObject
            val id = p["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val enabled = p["enabled"]?.jsonPrimitive?.booleanOrNull ?: return@Tool buildJsonObject {
                put("error", "enabled boolean is required")
            }
            var found = false
            settingsStore.update { cur ->
                cur.copy(
                    additionalContexts = cur.additionalContexts.map { ctx ->
                        if (ctx.id.toString() == id) {
                            found = true
                            ctx.copy(enabled = enabled)
                        } else ctx
                    }
                )
            }
            buildJsonObject { put("ok", found); put("id", id); put("enabled", enabled) }
        },
    )

    val updateTool = Tool(
        name = "additional_context_update",
        description = "Update the name, prompt text, or enabled state of an Additional Context entry by id.",
        parameters = {
            InputSchema.Obj(
                properties = buildJsonObject {
                    put("id", buildJsonObject { put("type", "string") })
                    put("name", buildJsonObject { put("type", "string") })
                    put("prompt", buildJsonObject { put("type", "string") })
                    put("enabled", buildJsonObject { put("type", "boolean") })
                },
                required = listOf("id"),
            )
        },
        execute = { args ->
            val p = args.jsonObject
            val id = p["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val newName = p["name"]?.jsonPrimitive?.contentOrNull?.trim()
            val newPrompt = p["prompt"]?.jsonPrimitive?.contentOrNull?.trim()
            val newEnabled = p["enabled"]?.jsonPrimitive?.booleanOrNull
            var found = false
            settingsStore.update { cur ->
                cur.copy(
                    additionalContexts = cur.additionalContexts.map { ctx ->
                        if (ctx.id.toString() == id) {
                            found = true
                            ctx.copy(
                                name = newName?.takeIf { it.isNotBlank() } ?: ctx.name,
                                prompt = newPrompt?.takeIf { it.isNotBlank() } ?: ctx.prompt,
                                enabled = newEnabled ?: ctx.enabled,
                            )
                        } else ctx
                    }
                )
            }
            buildJsonObject { put("ok", found); put("id", id) }
        },
    )

    val deleteTool = Tool(
        name = "additional_context_delete",
        description = "Delete an Additional Context entry by id.",
        parameters = {
            InputSchema.Obj(
                properties = buildJsonObject {
                    put("id", buildJsonObject { put("type", "string") })
                },
                required = listOf("id"),
            )
        },
        execute = { args ->
            val id = args.jsonObject["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            var removed = false
            settingsStore.update { cur ->
                val filtered = cur.additionalContexts.filterNot { it.id.toString() == id }
                removed = filtered.size != cur.additionalContexts.size
                cur.copy(additionalContexts = filtered)
            }
            buildJsonObject { put("ok", removed); put("id", id) }
        },
    )

    return listOf(listTool, addTool, setEnabledTool, updateTool, deleteTool)
}
