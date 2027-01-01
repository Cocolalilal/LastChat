package me.rerere.memory.provider

import kotlinx.serialization.json.JsonObject

/**
 * Canonical identifiers for the built-in memory system presets (§4.8).
 */
object PresetIds {
    const val LASTCHAT_BASIC = "lastchat.basic"
    const val LASTCHAT_ADVANCED = "lastchat.advanced"
    const val LASTCHAT_HERMES = "lastchat.hermes"
    const val RIKKAHUB_MEMORY = "rikkahub.memory"
}

data class PresetEntry(
    val descriptor: MemoryProviderDescriptor,
    val implemented: Boolean,
    val defaultSetting: () -> MemoryProviderSetting.Packaged,
)

/**
 * Registry of LastChat's built-in memory presets (§4.8).
 */
object PresetRegistry {
    val lastChatBasicDescriptor = MemoryProviderDescriptor(
        id = PresetIds.LASTCHAT_BASIC,
        name = "LastChat Basic",
        version = SemVer.V1_0_0,
        summary = "Notes the model saves, sent with every chat (or via RAG)",
        description = "Today's Core memory system. Covers Basic, Basic + Recent Chats, and Basic + RAG modes using LastChat's existing memory store.",
        isBuiltInPreset = true,
        verifiedAuthor = "LastChat",
        storageKind = MemoryStorageKind.LEGACY_ROOM,
        scopes = setOf(MemoryScope.CHARACTER),
        permissions = MemoryPermissions(
            chatReadScope = "same_assistant",
            memoryScopes = setOf(MemoryScope.CHARACTER),
            opFamilies = setOf("legacy"),
            networkHosts = emptySet(),
            backgroundClosedApp = false,
            toolsExposed = listOf("create_memory", "edit_memory", "delete_memory", "search_memory"),
            agents = emptyList(),
        ),
        profile = MemoryProfile(
            sendPathLlmCalls = 0,
            sendPathNetwork = false,
            sendPathExpectedMs = IntRangeSpec(5, 40),
            afterTurnLlmCalls = 0,
            backgroundSummary = "None",
            promptTokens = IntRangeSpec(100, 1200),
            extraAiCallsSummary = "0 extra AI calls (optional search_memory subagent)",
        ),
        inspectorViewKinds = listOf(InspectorViewKind.LIST, InspectorViewKind.TIMELINE),
    )

    val lastChatAdvancedDescriptor = MemoryProviderDescriptor(
        id = PresetIds.LASTCHAT_ADVANCED,
        name = "LastChat Advanced",
        version = SemVer.V1_0_0,
        summary = "Also remembers past chats as episodic summaries with hybrid RAG",
        description = "Today's Advanced mode: Core memories plus episodic summaries generated automatically after conversations go quiet, retrieved with hybrid RAG.",
        isBuiltInPreset = true,
        verifiedAuthor = "LastChat",
        storageKind = MemoryStorageKind.LEGACY_ROOM,
        scopes = setOf(MemoryScope.CHARACTER),
        permissions = MemoryPermissions(
            chatReadScope = "same_assistant",
            memoryScopes = setOf(MemoryScope.CHARACTER),
            opFamilies = setOf("legacy"),
            networkHosts = emptySet(),
            backgroundClosedApp = true,
            toolsExposed = listOf("create_memory", "edit_memory", "delete_memory", "search_memory"),
            agents = emptyList(),
        ),
        profile = MemoryProfile(
            sendPathLlmCalls = 0,
            sendPathNetwork = false,
            sendPathExpectedMs = IntRangeSpec(10, 60),
            afterTurnLlmCalls = 1,
            afterTurnExpectedMs = IntRangeSpec(1500, 5000),
            backgroundSummary = "1 AI call per finished conversation on your summarizer model",
            promptTokens = IntRangeSpec(200, 1800),
            extraAiCallsSummary = "1 AI call per finished conversation",
        ),
        inspectorViewKinds = listOf(InspectorViewKind.LIST, InspectorViewKind.TIMELINE),
    )

    val hermesNotesDescriptor = MemoryProviderDescriptor(
        id = PresetIds.LASTCHAT_HERMES,
        name = "Hermes Notes",
        version = SemVer.V1_0_0,
        summary = "Two small notebooks (MEMORY.md & USER.md) the model edits itself",
        description = "Faithful to Nous Research Hermes Agent v1.0.6: character-limited MEMORY.md (per assistant) and USER.md (shared user profile) with §-separated entries, one memory tool, and a frozen per-session snapshot.",
        isBuiltInPreset = true,
        verifiedAuthor = "LastChat",
        storageKind = MemoryStorageKind.PLUGIN_STORE,
        scopes = setOf(MemoryScope.CHARACTER, MemoryScope.USER),
        permissions = MemoryPermissions(
            chatReadScope = "same_assistant",
            memoryScopes = setOf(MemoryScope.CHARACTER, MemoryScope.USER),
            opFamilies = setOf("block", "chat"),
            networkHosts = emptySet(),
            backgroundClosedApp = false,
            toolsExposed = listOf("memory", "session_search"),
            agents = emptyList(),
        ),
        profile = MemoryProfile(
            sendPathLlmCalls = 0,
            sendPathNetwork = false,
            sendPathExpectedMs = IntRangeSpec(1, 10),
            afterTurnLlmCalls = 0,
            backgroundSummary = "None",
            promptTokens = IntRangeSpec(0, 1400),
            extraAiCallsSummary = "0 extra AI calls",
        ),
        inspectorViewKinds = listOf(InspectorViewKind.BLOCKS),
    )

    val rikkaHubMemoryDescriptor = MemoryProviderDescriptor(
        id = PresetIds.RIKKAHUB_MEMORY,
        name = "RikkaHub Memory",
        version = SemVer.V1_0_0,
        summary = "A library of Markdown files, tidied while you're away",
        description = "1:1 port of upstream RikkaHub's Markdown file memory (/profile.md, /preferences.md, /topics, /areas, /people) with versioned file tools and background Dreaming agent.",
        isBuiltInPreset = true,
        verifiedAuthor = "LastChat",
        storageKind = MemoryStorageKind.PLUGIN_STORE,
        scopes = setOf(MemoryScope.CHARACTER, MemoryScope.USER),
        permissions = MemoryPermissions(
            chatReadScope = "same_assistant",
            memoryScopes = setOf(MemoryScope.CHARACTER, MemoryScope.USER),
            opFamilies = setOf("doc", "chat", "agent"),
            networkHosts = emptySet(),
            backgroundClosedApp = true,
            toolsExposed = listOf(
                "memory_read",
                "memory_write",
                "memory_str_replace",
                "memory_append",
                "memory_delete",
                "memory_list",
            ),
            agents = listOf("dreamer"),
        ),
        profile = MemoryProfile(
            sendPathLlmCalls = 0,
            sendPathNetwork = false,
            sendPathExpectedMs = IntRangeSpec(5, 25),
            afterTurnLlmCalls = 0,
            backgroundSummary = "1 Dreaming agent run (up to 32 steps) per idle pause",
            promptTokens = IntRangeSpec(300, 1800),
            extraAiCallsSummary = "1 Dreaming agent run per idle pause",
        ),
        inspectorViewKinds = listOf(InspectorViewKind.DOCS),
    )

    private val entries: LinkedHashMap<String, PresetEntry> = linkedMapOf(
        PresetIds.LASTCHAT_BASIC to PresetEntry(
            descriptor = lastChatBasicDescriptor,
            implemented = true,
            defaultSetting = {
                MemoryProviderSetting.Packaged(
                    packageId = PresetIds.LASTCHAT_BASIC,
                    version = lastChatBasicDescriptor.version,
                    grantedPermissions = lastChatBasicDescriptor.permissions.opFamilies,
                    userConfig = JsonObject(emptyMap()),
                )
            },
        ),
        PresetIds.LASTCHAT_ADVANCED to PresetEntry(
            descriptor = lastChatAdvancedDescriptor,
            implemented = true,
            defaultSetting = {
                MemoryProviderSetting.Packaged(
                    packageId = PresetIds.LASTCHAT_ADVANCED,
                    version = lastChatAdvancedDescriptor.version,
                    grantedPermissions = lastChatAdvancedDescriptor.permissions.opFamilies,
                    userConfig = JsonObject(emptyMap()),
                )
            },
        ),
        PresetIds.LASTCHAT_HERMES to PresetEntry(
            descriptor = hermesNotesDescriptor,
            implemented = false,
            defaultSetting = {
                MemoryProviderSetting.Packaged(
                    packageId = PresetIds.LASTCHAT_HERMES,
                    version = hermesNotesDescriptor.version,
                    grantedPermissions = hermesNotesDescriptor.permissions.opFamilies,
                    userConfig = JsonObject(emptyMap()),
                )
            },
        ),
        PresetIds.RIKKAHUB_MEMORY to PresetEntry(
            descriptor = rikkaHubMemoryDescriptor,
            implemented = false,
            defaultSetting = {
                MemoryProviderSetting.Packaged(
                    packageId = PresetIds.RIKKAHUB_MEMORY,
                    version = rikkaHubMemoryDescriptor.version,
                    grantedPermissions = rikkaHubMemoryDescriptor.permissions.opFamilies,
                    userConfig = JsonObject(emptyMap()),
                )
            },
        ),
    )

    /** All 4 spec-defined built-in presets in canonical order. */
    fun allPresets(): List<PresetEntry> = entries.values.toList()

    /** Presets that are currently executable by the host runtime. */
    fun availablePresets(registeredProviderIds: Set<String>? = null): List<PresetEntry> {
        if (registeredProviderIds == null) {
            return entries.values.filter { it.implemented }
        }
        return entries.values.filter { it.descriptor.id in registeredProviderIds }
    }

    fun findPreset(id: String): PresetEntry? = entries[id]

    fun defaultSettingFor(id: String): MemoryProviderSetting.Packaged {
        val entry = entries[id] ?: throw IllegalArgumentException("Unknown memory preset: $id")
        return entry.defaultSetting()
    }
}
