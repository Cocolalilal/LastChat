package me.rerere.rikkahub.data.ai

import kotlinx.coroutines.runBlocking
import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.MessageNode
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.groupSenderId
import me.rerere.ai.ui.withGroupSender
import me.rerere.rikkahub.data.ai.transformers.formatGroupHistoryMessages
import me.rerere.rikkahub.data.ai.transformers.formatGroupTranscript
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.getEffectiveTTSVoice
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.service.mergeGroupMemberReplyNodes
import me.rerere.rikkahub.service.mergeRegeneratedGroupMemberTurn
import me.rerere.rikkahub.ui.components.chat.groupIntoTurns
import me.rerere.tts.provider.TTSProviderSetting
import me.rerere.tts.provider.TTSVoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.uuid.Uuid

class GroupChatTest {
    private val programmerId = Uuid.parse("11111111-1111-1111-1111-111111111111")
    private val converterId = Uuid.parse("22222222-2222-2222-2222-222222222222")
    private val reviewerId = Uuid.parse("33333333-3333-3333-3333-333333333333")
    private val missingId = Uuid.parse("44444444-4444-4444-4444-444444444444")

    private val programmer = Assistant(
        id = programmerId,
        name = "Programmer",
        systemPrompt = "Write clean Kotlin code.",
    )
    private val converter = Assistant(
        id = converterId,
        name = "JSON Converter",
        systemPrompt = "Convert code snippets to structured JSON.",
    )
    private val reviewer = Assistant(
        id = reviewerId,
        name = "Reviewer",
        systemPrompt = "Review code for edge cases.",
    )

    private val nameLookup: (Uuid) -> String? = { id ->
        when (id) {
            programmerId -> programmer.name
            converterId -> converter.name
            reviewerId -> reviewer.name
            else -> null
        }
    }

    @Test
    fun groupPromptRenderingFormatsUserAndAnnotatedAssistantMessagesAsNameColonMessage() {
        val history = listOf(
            UIMessage(
                role = MessageRole.USER,
                parts = listOf(
                    UIMessagePart.Text("Write a sort function and convert it to JSON"),
                    UIMessagePart.Image(url = "file:///tmp/diagram.png"),
                ),
            ),
            UIMessage.assistant("fun sort(xs: List<Int>) = xs.sorted()").withGroupSender(programmerId),
            UIMessage.assistant("Legacy message with no sender annotation"),
            UIMessage.assistant("{\"lang\":\"kotlin\"}").withGroupSender(converterId),
        )

        val formatted = formatGroupHistoryMessages(history, senderNameLookup = nameLookup)

        assertEquals(
            "User: Write a sort function and convert it to JSON",
            (formatted[0].parts.first() as UIMessagePart.Text).text,
        )
        // Attachments must remain intact and visible to all members
        assertEquals(1, formatted[0].parts.filterIsInstance<UIMessagePart.Image>().size)
        assertEquals(
            "Programmer: fun sort(xs: List<Int>) = xs.sorted()",
            formatted[1].toText(),
        )
        // Legacy pre-group assistant messages pass through untouched
        assertEquals(
            "Legacy message with no sender annotation",
            formatted[2].toText(),
        )
        assertEquals(
            "JSON Converter: {\"lang\":\"kotlin\"}",
            formatted[3].toText(),
        )

        // Running twice must not double-prefix
        val formattedTwice = formatGroupHistoryMessages(formatted, senderNameLookup = nameLookup)
        assertEquals(formatted.map { it.toText() }, formattedTwice.map { it.toText() })

        val transcript = formatGroupTranscript(history, senderNameLookup = nameLookup)
        assertTrue(transcript.contains("User: Write a sort function and convert it to JSON"))
        assertTrue(transcript.contains("Programmer: fun sort(xs: List<Int>) = xs.sorted()"))
        assertTrue(transcript.contains("JSON Converter: {\"lang\":\"kotlin\"}"))
    }

    @Test
    fun buildGroupMemberAssistantPrependsHostInstructionsWhilePreservingMemberConfig() {
        val memberModelId = Uuid.parse("aaaa1111-1111-1111-1111-111111111111")
        val memberWithConfig = programmer.copy(chatModelId = memberModelId, temperature = 0.3f)
        val group = Assistant(
            name = "Code Squad",
            isGroup = true,
            memberIds = listOf(programmerId, converterId),
            hostInstructions = "Keep answers under 5 lines.",
        )

        val effective = buildGroupMemberAssistant(
            member = memberWithConfig,
            group = group,
            allMembers = listOf(memberWithConfig, converter),
        )

        assertEquals(memberModelId, effective.chatModelId)
        assertEquals(0.3f, effective.temperature)
        assertTrue(effective.systemPrompt.contains("Code Squad"))
        assertTrue(effective.systemPrompt.contains("JSON Converter"))
        assertTrue(effective.systemPrompt.contains("Keep answers under 5 lines."))
        assertTrue(effective.systemPrompt.endsWith("Write clean Kotlin code."))
    }

    @Test
    fun parseMemberSelectionHandlesToolCallJsonFallbackAndNone() {
        val members = listOf(programmer, converter, reviewer)

        // 1. Valid tool call
        val toolCallMsg = UIMessage(
            role = MessageRole.ASSISTANT,
            parts = listOf(
                UIMessagePart.ToolCall(
                    toolCallId = "call_1",
                    toolName = SELECT_MEMBER_TOOL_NAME,
                    arguments = """{"memberId":"$converterId"}""",
                )
            ),
        )
        val toolResult = parseMemberSelection(toolCallMsg, members)
        assertEquals(MemberSelectionResult.Selected(converter), toolResult)
        assertEquals(converter, resolveSpeakerOrFallback(toolResult, members))

        // 2. Tool call returning "none"
        val noneToolCallMsg = UIMessage(
            role = MessageRole.ASSISTANT,
            parts = listOf(
                UIMessagePart.ToolCall(
                    toolCallId = "call_2",
                    toolName = SELECT_MEMBER_TOOL_NAME,
                    arguments = """{"memberId":"none"}""",
                )
            ),
        )
        val noneToolResult = parseMemberSelection(noneToolCallMsg, members)
        assertEquals(MemberSelectionResult.None, noneToolResult)
        assertNull(resolveSpeakerOrFallback(noneToolResult, members))

        // 3. JSON fallback when host model lacks tool support (including fenced markdown)
        val fencedJsonMsg = UIMessage.assistant("```json\n{\"memberId\": \"$reviewerId\"}\n```")
        val jsonResult = parseMemberSelection(fencedJsonMsg, members)
        assertEquals(MemberSelectionResult.Selected(reviewer), jsonResult)

        // 4. JSON fallback returning "none"
        val jsonNoneMsg = UIMessage.assistant("""{"memberId": "none"}""")
        assertEquals(MemberSelectionResult.None, parseMemberSelection(jsonNoneMsg, members))

        // 5. Invalid memberId falls back to first member
        val invalidToolCall = UIMessage(
            role = MessageRole.ASSISTANT,
            parts = listOf(
                UIMessagePart.ToolCall(
                    toolCallId = "call_3",
                    toolName = SELECT_MEMBER_TOOL_NAME,
                    arguments = """{"memberId":"does-not-exist"}""",
                )
            ),
        )
        val invalidResult = parseMemberSelection(invalidToolCall, members)
        assertTrue(invalidResult is MemberSelectionResult.Invalid)
        assertEquals(programmer, resolveSpeakerOrFallback(invalidResult, members))
    }

    @Test
    fun autoModeChainEnforcesMaxChainCapAndStopsOnNone() = runBlocking {
        // Always picks a speaker -> must stop at maxChain (3)
        val capped = runAutoModeChain(
            maxChain = 3,
            selectNextSpeaker = { step, _ -> if (step % 2 == 0) programmer else converter },
            onSpeakerTurn = { _, _ -> true },
        )
        assertEquals(listOf(programmer, converter, programmer), capped)

        // Stops early when host returns null ("none") after 2 speakers
        val earlyStop = runAutoModeChain(
            maxChain = 5,
            selectNextSpeaker = { step, _ ->
                when (step) {
                    0 -> programmer
                    1 -> programmer // repeats allowed
                    else -> null
                }
            },
            onSpeakerTurn = { _, _ -> true },
        )
        assertEquals(listOf(programmer, programmer), earlyStop)
    }

    @Test
    fun orphanMemberFilteringSkipsMissingAndNestedGroupsAndReportsMissingIds() {
        val nestedGroupId = Uuid.parse("55555555-5555-5555-5555-555555555555")
        val nestedGroup = Assistant(id = nestedGroupId, name = "Nested", isGroup = true)
        val group = Assistant(
            name = "Team",
            isGroup = true,
            memberIds = listOf(programmerId, missingId, converterId, nestedGroupId),
        )

        val missingReported = mutableListOf<Uuid>()
        val resolved = resolveValidGroupMembers(
            group = group,
            allAssistants = listOf(programmer, converter, nestedGroup, group),
            onMissingMember = { missingReported.add(it) },
        )

        assertEquals(listOf(programmer, converter), resolved)
        assertEquals(listOf(missingId, nestedGroupId), missingReported)
    }

    @Test
    fun groupTurnsStaySeparateAndPerMemberRegenerationPreservesOtherMembers() {
        val userNode = MessageNode.of(UIMessage.user("Help me"))
        val baseConv = Conversation.ofId(Uuid.random()).copy(messageNodes = listOf(userNode))

        // Member 1 replies
        val afterFirst = mergeGroupMemberReplyNodes(
            conversation = baseConv,
            baseNodeCount = 1,
            speakerId = programmerId,
            versionTag = "v1",
            generatedMessages = listOf(UIMessage.assistant("Here is the code.")),
        )
        // Member 2 replies right after Member 1
        val afterSecond = mergeGroupMemberReplyNodes(
            conversation = afterFirst,
            baseNodeCount = 2,
            speakerId = converterId,
            versionTag = "v2",
            generatedMessages = listOf(UIMessage.assistant("{\"code\": true}")),
        )

        // Two distinct assistant turn groups in UI
        val turns = afterSecond.messageNodes.groupIntoTurns()
        assertEquals(3, turns.size)
        assertEquals(MessageRole.USER, turns[0].role)
        assertEquals(programmerId, turns[1].firstNode.currentMessage.groupSenderId())
        assertEquals(converterId, turns[2].firstNode.currentMessage.groupSenderId())

        // Regenerate ONLY Member 2 (index 2); Member 1 (index 1) must be untouched
        val afterRegenSecond = mergeRegeneratedGroupMemberTurn(
            conversation = afterSecond,
            turnStartIndex = 2,
            speakerId = converterId,
            versionTag = "v2-regen",
            generatedMessages = listOf(UIMessage.assistant("{\"code\": \"regenerated\"}")),
        )

        assertEquals(3, afterRegenSecond.messageNodes.size)
        assertEquals("Here is the code.", afterRegenSecond.messageNodes[1].currentMessage.toText())
        assertEquals(1, afterRegenSecond.messageNodes[1].messages.size)
        assertEquals("{\"code\": \"regenerated\"}", afterRegenSecond.messageNodes[2].currentMessage.toText())
        assertEquals(converterId, afterRegenSecond.messageNodes[2].currentMessage.groupSenderId())
        assertEquals(2, afterRegenSecond.messageNodes[2].messages.size)
    }

    @Test
    fun ttsVoiceResolutionPrefersMemberThenGroupThenGlobalDefault() {
        val globalVoiceId = Uuid.parse("70000000-0000-0000-0000-000000000001")
        val groupVoiceId = Uuid.parse("70000000-0000-0000-0000-000000000002")
        val memberVoiceId = Uuid.parse("70000000-0000-0000-0000-000000000003")

        val provider = TTSProviderSetting.SystemTTS(
            voices = listOf(
                TTSVoice(id = globalVoiceId, name = "Global", providerVoiceId = "global"),
                TTSVoice(id = groupVoiceId, name = "Group", providerVoiceId = "group"),
                TTSVoice(id = memberVoiceId, name = "Member", providerVoiceId = "member"),
            )
        )
        val settings = Settings(
            ttsProviders = listOf(provider),
            selectedTTSProviderId = provider.id,
            selectedTTSVoiceId = globalVoiceId,
        )
        val group = Assistant(isGroup = true, ttsVoiceId = groupVoiceId)
        val memberWithVoice = programmer.copy(ttsVoiceId = memberVoiceId)
        val memberWithoutVoice = converter.copy(ttsVoiceId = null)

        val resolvedForMemberWithVoice = settings.getEffectiveTTSVoice(memberWithVoice, group)
        assertNotNull(resolvedForMemberWithVoice)
        assertEquals(memberVoiceId, resolvedForMemberWithVoice?.second?.id)

        val resolvedForMemberWithoutVoice = settings.getEffectiveTTSVoice(memberWithoutVoice, group)
        assertEquals(groupVoiceId, resolvedForMemberWithoutVoice?.second?.id)

        val resolvedFallbackGlobal = settings.getEffectiveTTSVoice(memberWithoutVoice, group.copy(ttsVoiceId = null))
        assertEquals(globalVoiceId, resolvedFallbackGlobal?.second?.id)
    }
}
