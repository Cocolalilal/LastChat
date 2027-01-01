package me.rerere.memory.provider

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
enum class MemoryScope {
    @SerialName("conversation")
    CONVERSATION,

    @SerialName("character")
    CHARACTER,

    @SerialName("persona")
    PERSONA,

    @SerialName("relationship")
    RELATIONSHIP,

    @SerialName("world")
    WORLD,

    @SerialName("user")
    USER,
}

@Serializable
enum class InspectorViewKind {
    @SerialName("list")
    LIST,

    @SerialName("timeline")
    TIMELINE,

    @SerialName("blocks")
    BLOCKS,

    @SerialName("docs")
    DOCS,

    @SerialName("graph")
    GRAPH,

    @SerialName("tree")
    TREE,
}

@Serializable
enum class MemoryStorageKind {
    @SerialName("legacy_room")
    LEGACY_ROOM,

    @SerialName("plugin_store")
    PLUGIN_STORE,

    @SerialName("remote")
    REMOTE,
}

@Serializable
data class IntRangeSpec(
    val min: Int,
    val max: Int,
)

/**
 * Declared latency, token, and AI call profile rendered on Review Cards and preset rows (§4.7).
 */
@Serializable
data class MemoryProfile(
    val sendPathLlmCalls: Int = 0,
    val sendPathNetwork: Boolean = false,
    val sendPathExpectedMs: IntRangeSpec? = null,
    val afterTurnLlmCalls: Int = 0,
    val afterTurnExpectedMs: IntRangeSpec? = null,
    val backgroundSummary: String = "",
    val promptTokens: IntRangeSpec? = null,
    val extraAiCallsSummary: String = "No extra AI calls",
)

@Serializable
data class MemoryPermissions(
    val chatReadScope: String = "same_assistant",
    val memoryScopes: Set<MemoryScope> = setOf(MemoryScope.CHARACTER),
    val opFamilies: Set<String> = emptySet(),
    val networkHosts: Set<String> = emptySet(),
    val backgroundClosedApp: Boolean = false,
    val toolsExposed: List<String> = emptyList(),
    val agents: List<String> = emptyList(),
)

@Serializable
data class MemoryToolSpec(
    val name: String,
    val description: String,
    val parametersSchema: JsonObject,
    val systemPrompt: String? = null,
)

/**
 * Static metadata describing a memory system provider or preset (§4.2).
 */
@Serializable
data class MemoryProviderDescriptor(
    val id: String,
    val name: String,
    val version: SemVer = SemVer.V1_0_0,
    val summary: String,
    val description: String,
    val isBuiltInPreset: Boolean = false,
    val verifiedAuthor: String? = null,
    val storageKind: MemoryStorageKind = MemoryStorageKind.PLUGIN_STORE,
    val scopes: Set<MemoryScope> = setOf(MemoryScope.CHARACTER),
    val permissions: MemoryPermissions = MemoryPermissions(),
    val profile: MemoryProfile = MemoryProfile(),
    val inspectorViewKinds: List<InspectorViewKind> = emptyList(),
)
