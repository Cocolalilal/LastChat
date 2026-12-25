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
import me.rerere.rikkahub.data.model.InstructionItem

/**
 * Tools allowing an assistant to manage Additional Context entries,
 * backed directly by the single unified Instructions store (`settings.instructions`).
 */
internal fun buildAdditionalContextTools(
    settingsStore: SettingsStore,
    assistantId: String? = null,
): List<Tool> {
    val listTool = Tool(
        name = "additional_context_list",
        description = "List Additional Context entries configured in the app (id, name, enabled, content).",
        parameters = { InputSchema.Obj(properties = buildJsonObject {}, required = emptyList()) },
        execute = {
            val items = settingsStore.settingsFlow.value.instructions
            buildJsonObject {
                putJsonArray("items") {
                    items.forEach { ctx ->
                        add(buildJsonObject {
                            put("id", ctx.id.toString())
                            put("name", ctx.name)
                            put("enabled", ctx.enabled)
                            put("content", ctx.content)
                        })
                    }
                }
                put("count", items.size)
            }
        },
    )

    val addTool = Tool(
        name = "additional_context_add",
        description = "Create a new Additional Context entry in the unified Instructions store.",
        parameters = {
            InputSchema.Obj(
                properties = buildJsonObject {
                    put("name", buildJsonObject {
                        put("type", "string")
                        put("description", "Short label for this Additional Context entry.")
                    })
                    put("prompt", buildJsonObject {
                        put("type", "string")
                        put("description", "Content text injected when enabled.")
                    })
                    put("enabled", buildJsonObject {
                        put("type", "boolean")
                        put("description", "Whether enabled immediately (default true).")
                    })
                },
                required = listOf("name", "prompt"),
            )
        },
        execute = { args ->
            val p = args.jsonObject
            val name = p["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val content = (p["prompt"]?.jsonPrimitive?.contentOrNull
                ?: p["content"]?.jsonPrimitive?.contentOrNull)?.trim().orEmpty()
            if (name.isBlank() || content.isBlank()) {
                return@Tool buildJsonObject { put("error", "name and prompt are required") }
            }
            val enabled = p["enabled"]?.jsonPrimitive?.booleanOrNull ?: true
            val newItem = InstructionItem(
                name = name,
                content = content,
                enabled = enabled,
            )
            settingsStore.update { cur -> cur.copy(instructions = cur.instructions + newItem) }
            buildJsonObject {
                put("ok", true)
                put("id", newItem.id.toString())
                put("name", newItem.name)
            }
        },
    )

    val setEnabledTool = Tool(
        name = "additional_context_set_enabled",
        description = "Enable or disable an Additional Context entry by id.",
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
                    instructions = cur.instructions.map { ctx ->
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
        description = "Update the name, content, or enabled state of an Additional Context entry by id.",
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
            val newContent = (p["prompt"]?.jsonPrimitive?.contentOrNull
                ?: p["content"]?.jsonPrimitive?.contentOrNull)?.trim()
            val newEnabled = p["enabled"]?.jsonPrimitive?.booleanOrNull
            var found = false
            settingsStore.update { cur ->
                cur.copy(
                    instructions = cur.instructions.map { ctx ->
                        if (ctx.id.toString() == id) {
                            found = true
                            ctx.copy(
                                name = newName?.takeIf { it.isNotBlank() } ?: ctx.name,
                                content = newContent?.takeIf { it.isNotBlank() } ?: ctx.content,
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
                val filtered = cur.instructions.filterNot { it.id.toString() == id }
                removed = filtered.size != cur.instructions.size
                cur.copy(instructions = filtered)
            }
            buildJsonObject { put("ok", removed); put("id", id) }
        },
    )

    return listOf(listTool, addTool, setEnabledTool, updateTool, deleteTool)
}
