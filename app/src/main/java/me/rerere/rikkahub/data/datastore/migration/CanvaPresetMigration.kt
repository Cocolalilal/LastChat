package me.rerere.rikkahub.data.datastore.migration

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import me.rerere.rikkahub.data.ai.mcp.CanvaMcp
import me.rerere.rikkahub.data.ai.mcp.McpServerConfig
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.utils.JsonInstant
import kotlin.uuid.Uuid

/** Runs before DataStore publishes servers to the MCP manager; changing domains must not rebind credentials. */
internal class CanvaPresetMigration(private val hasBoundState: (Uuid) -> Boolean) : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        currentData[SettingsStore.MCP_SERVERS]?.contains("mcp.canva.com", ignoreCase = true) == true

    override suspend fun migrate(currentData: Preferences): Preferences {
        val raw = currentData[SettingsStore.MCP_SERVERS] ?: return currentData
        val repaired = migrateCanvaServersJson(raw, hasBoundState) ?: return currentData
        return currentData.toMutablePreferences().also { it[SettingsStore.MCP_SERVERS] = repaired }.toPreferences()
    }

    override suspend fun cleanUp() = Unit
}

/** Preserve unknown plugins/fields and ID-based assistant assignments. Skip pending/signed-in or custom entries. */
internal fun migrateCanvaServersJson(raw: String, hasBoundState: (Uuid) -> Boolean): String? {
    val before = runCatching { JsonInstant.parseToJsonElement(raw) as? JsonArray }.getOrNull() ?: return null
    var changed = false
    val after = before.map { element ->
        val obj = element as? JsonObject ?: return@map element
        val url = (obj["url"] as? JsonPrimitive)?.content ?: return@map element
        if (!CanvaMcp.matches(url, CanvaMcp.LEGACY)) return@map element
        val id = (obj["id"] as? JsonPrimitive)?.content?.let { runCatching { Uuid.parse(it) }.getOrNull() }
            ?: return@map element
        val config = runCatching { JsonInstant.decodeFromJsonElement<McpServerConfig>(obj) }.getOrNull() ?: return@map element
        if (!CanvaMcp.isLegacyPreset(config) || runCatching { hasBoundState(id) }.getOrDefault(true)) return@map element
        val common = obj["commonOptions"] as? JsonObject ?: return@map element
        changed = true
        JsonObject(obj + mapOf("url" to JsonPrimitive(CanvaMcp.ENDPOINT), "commonOptions" to JsonObject(
            common + mapOf("enable" to JsonPrimitive(false), "tools" to JsonArray(emptyList()), "presetId" to JsonPrimitive("canva"))
        )))
    }
    return if (changed) JsonArray(after).toString() else null
}
