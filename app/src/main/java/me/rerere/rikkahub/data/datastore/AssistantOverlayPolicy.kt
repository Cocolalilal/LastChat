package me.rerere.rikkahub.data.datastore

import me.rerere.rikkahub.data.ai.QuickAskIsolationOptions
import me.rerere.rikkahub.data.model.AssistantOverlayConfig
import me.rerere.rikkahub.data.model.AssistantSearchMode
import me.rerere.rikkahub.data.model.Conversation

/**
 * Applies the digital-assistant overlay configuration to a conversation context.
 *
 * The overlay exposes the same Context & Isolation controls as Ask LastChat: its own
 * model / reasoning effort, an optional assistant system prompt, extra instructions,
 * memory read/write and tool execution. The transform mirrors TextSelectionVM's
 * `generationAssistant`, but works on the ChatService conversation context so the
 * overlay keeps the full chat pipeline (tool approval, MCP, workspace, ...).
 */
fun Settings.resolveOverlayConversationContext(
    conversation: Conversation,
    config: AssistantOverlayConfig = assistantOverlayConfig,
): ConversationContext {
    val base = resolveConversationContext(conversation)
    val assistant = base.assistant
    val effectiveTools = config.enableTools
    val effectiveMemoryRead = config.enableMemoryRead
    val effectiveExtraPrompts = config.enableExtraPromptInjections

    val overlaySystemPrompt = buildList {
        if (config.inheritAssistantSystemPrompt) add(assistant.systemPrompt)
        if (config.customInstructions.isNotBlank()) add(config.customInstructions.trim())
    }.filter { it.isNotBlank() }.joinToString("\n\n")

    val overlayAssistant = assistant.copy(
        chatModelId = config.modelId ?: assistant.chatModelId,
        systemPrompt = overlaySystemPrompt,
        enableMemory = effectiveMemoryRead,
        enableMemorySummary = effectiveMemoryRead && assistant.enableMemorySummary,
        enableRecentChatsReference = effectiveMemoryRead && assistant.enableRecentChatsReference,
        enableMemorySearchTool = effectiveMemoryRead && effectiveTools,
        enableAutomaticSkillInvocation = effectiveTools,
        enableTimeAwareness = effectiveExtraPrompts && assistant.enableTimeAwareness,
        learningMode = effectiveExtraPrompts && assistant.learningMode,
        localTools = if (effectiveTools) assistant.localTools else emptyList(),
        mcpServers = if (effectiveTools) assistant.mcpServers else emptySet(),
        enabledSkillIds = if (effectiveExtraPrompts) assistant.enabledSkillIds else emptySet(),
        enabledLorebookIds = if (effectiveExtraPrompts) assistant.enabledLorebookIds else emptySet(),
        enabledInstructionIds = if (effectiveExtraPrompts) assistant.enabledInstructionIds else emptySet(),
        searchMode = if (effectiveTools) assistant.searchMode else AssistantSearchMode.Off,
        workspaceId = if (effectiveTools) assistant.workspaceId else null,
        thinkingBudget = config.reasoningBudget ?: assistant.thinkingBudget,
    )

    val overlayModel = findModelById(overlayAssistant.chatModelId ?: chatModelId) ?: base.chatModel
    return base.copy(
        assistant = overlayAssistant,
        chatModel = overlayModel,
        searchMode = overlayAssistant.searchMode,
    )
}

fun Settings.resolveOverlayQuickAskIsolation(
    config: AssistantOverlayConfig = assistantOverlayConfig,
): QuickAskIsolationOptions {
    val effectiveTools = config.enableTools
    return QuickAskIsolationOptions(
        allowMemoryTools = effectiveTools && config.enableMemoryRead,
        allowMemoryWriteTools = effectiveTools && config.enableMemoryWrite,
        allowSkillTool = effectiveTools,
        allowGlobalPromptInjections = config.enableExtraPromptInjections,
    )
}
