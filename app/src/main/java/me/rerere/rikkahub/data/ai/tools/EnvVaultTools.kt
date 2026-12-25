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
import me.rerere.rikkahub.data.browser.BrowserSecretsStore

/**
 * Environmental Variables vault tools for assistants granted access via
 * securitySettings.envVaultAssistantIds. Never exposes raw secret values.
 */
internal fun buildEnvVaultTools(
    secretsStore: BrowserSecretsStore,
): List<Tool> {
    val listTool = Tool(
        name = "env_list",
        description = "List available Environmental Variable keys, domains, notes, and safe {{SECRET:KEY}} placeholders (never returns raw secret values).",
        parameters = { InputSchema.Obj(properties = buildJsonObject {}, required = emptyList()) },
        execute = {
            val entries = secretsStore.listMetadata()
            buildJsonObject {
                putJsonArray("variables") {
                    entries.forEach { entry ->
                        add(buildJsonObject {
                            put("key", entry.key)
                            put("placeholder", "{{SECRET:${entry.key}}}")
                            put("domain", entry.domain)
                            put("note", entry.note)
                        })
                    }
                }
                put("count", entries.size)
            }
        },
    )

    val setTool = Tool(
        name = "env_set",
        description = "Save or update an Environmental Variable in the encrypted vault. Returns only metadata and its safe {{SECRET:KEY}} placeholder.",
        parameters = {
            InputSchema.Obj(
                properties = buildJsonObject {
                    put("key", buildJsonObject {
                        put("type", "string")
                        put("description", "Variable name matching [A-Za-z][A-Za-z0-9_]*.")
                    })
                    put("value", buildJsonObject {
                        put("type", "string")
                        put("description", "Variable value to store securely.")
                    })
                    put("domain", buildJsonObject {
                        put("type", "string")
                        put("description", "Optional domain or service name.")
                    })
                    put("note", buildJsonObject {
                        put("type", "string")
                        put("description", "Optional description of what this variable is used for.")
                    })
                    put("overwrite", buildJsonObject {
                        put("type", "boolean")
                        put("description", "Whether to overwrite an existing variable with the same key (default true).")
                    })
                },
                required = listOf("key", "value"),
            )
        },
        execute = { args ->
            val p = args.jsonObject
            val key = p["key"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val value = p["value"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val domain = p["domain"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val note = p["note"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val overwrite = p["overwrite"]?.jsonPrimitive?.booleanOrNull ?: true
            val result = secretsStore.saveSecret(
                key = key,
                value = value,
                domain = domain,
                note = note,
                savedByAgent = true,
                overwrite = overwrite,
            )
            result.fold(
                onSuccess = { meta ->
                    buildJsonObject {
                        put("ok", true)
                        put("key", meta.key)
                        put("placeholder", "{{SECRET:${meta.key}}}")
                    }
                },
                onFailure = { err ->
                    buildJsonObject {
                        put("ok", false)
                        put("error", err.message ?: "Failed to save variable")
                    }
                },
            )
        },
    )

    val placeholderTool = Tool(
        name = "env_placeholder",
        description = "Check whether an Environmental Variable exists and return its safe {{SECRET:KEY}} placeholder without revealing the secret value.",
        parameters = {
            InputSchema.Obj(
                properties = buildJsonObject {
                    put("key", buildJsonObject { put("type", "string") })
                },
                required = listOf("key"),
            )
        },
        execute = { args ->
            val key = args.jsonObject["key"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val exists = secretsStore.hasKey(key)
            buildJsonObject {
                put("key", key)
                put("exists", exists)
                if (exists) put("placeholder", "{{SECRET:$key}}")
            }
        },
    )

    val deleteTool = Tool(
        name = "env_delete",
        description = "Delete an Environmental Variable from the vault by key.",
        parameters = {
            InputSchema.Obj(
                properties = buildJsonObject {
                    put("key", buildJsonObject { put("type", "string") })
                },
                required = listOf("key"),
            )
        },
        execute = { args ->
            val key = args.jsonObject["key"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val deleted = secretsStore.deleteSecret(key)
            buildJsonObject {
                put("ok", deleted)
                put("key", key)
            }
        },
    )

    return listOf(listTool, setTool, placeholderTool, deleteTool)
}
