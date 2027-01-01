# Group Chat Implementation Progress (Pass 1)

Branch: `feature/group-chat` (worktree: `lc-group-chat`, uncommitted for review).

## What Is Implemented

### 1. Data Model & Serialization
- **`Assistant`** (`app/src/main/java/me/rerere/rikkahub/data/model/Assistant.kt`):
  - Added backward-compatible group fields with safe defaults: `isGroup = false`, `memberIds = emptyList()`, `hostModelId = null`, `hostInstructions = null`, `groupMaxChain = 5` (plus constants `DEFAULT_GROUP_MAX_CHAIN`, `MIN_GROUP_MEMBERS`, `MAX_GROUP_CHAIN_LIMIT`).
- **`UIMessageAnnotation.GroupSender`** (`ai/src/main/java/me/rerere/ai/ui/MessageUtils.kt`):
  - Added `@Serializable @SerialName("group_sender") data class GroupSender(val assistantId: String) : UIMessageAnnotation()`.
  - Added `UIMessage.groupSenderId()` and `UIMessage.withGroupSender(Uuid)` helpers.
- **`Settings` helpers** (`app/src/main/java/me/rerere/rikkahub/data/datastore/PreferencesModels.kt`):
  - Added `Settings.resolveGroupMembers(group, onMissingMember)` for ordered member resolution with orphan/nested-group filtering.
  - Added `Settings.getEffectiveTTSVoice(sender, fallbackAssistant)` and `Settings.getEffectiveTTSProvider(sender, fallbackAssistant)` for per-member → group → global TTS voice resolution.

### 2. Group Management & Picker UI
- **Stacked Group Avatars** (`app/src/main/java/me/rerere/rikkahub/ui/components/ui/GroupAvatar.kt`):
  - `StackedMemberAvatars` (overlapping circular member avatars with `+N` overflow badge) and `GroupAvatar` (uses custom avatar override when set, otherwise renders a stacked cluster of member avatars).
- **Assistant List Page** (`app/src/main/java/me/rerere/rikkahub/ui/pages/assistant/AssistantPage.kt` & `AssistantVM.kt`):
  - Added a Material 3 `SingleChoiceSegmentedButtonRow` (**Characters** / **Groups**) under the search bar.
  - Characters tab preserves existing list, tag filtering, drag-to-reorder, clone, and swipe-to-delete, plus warns in the delete confirmation dialog when deleting a character referenced by any group (`AssistantVM.groupsReferencing`).
  - Groups tab lists groups with stacked member avatars, member names summary, quick rename dialog (`AssistantVM.renameAssistant`), clone, swipe-to-delete, and empty-state CTA. Top-bar `+` opens `Screen.GroupDetail(id = null)` when on the Groups tab.
- **Create / Edit Group Screen** (`app/src/main/java/me/rerere/rikkahub/ui/pages/assistant/detail/GroupDetailPage.kt`, `GroupDetailVM.kt`, `RouteActivity.kt`, `ViewModelModule.kt`):
  - Registered `Screen.GroupDetail(id: String? = null)` and `GroupDetailVM`.
  - Supports both creating a new group (`id == null`) and editing an existing group (`id != null`): group name, stacked avatar preview with optional custom avatar override + reset button, ordered member list (≥2 required) with move up/down/remove controls and member picker `ModalBottomSheet`, host model picker (`ModelSelector` with clear option), host instructions field, max chain length slider (`1..10`, default `5`), fallback TTS voice selector, and group deletion confirmation.
- **Assistant Picker Sheet & Chat Drawer** (`ui-core/.../LastChatAssistantPickerSheet.kt`, `app/.../AssistantPicker.kt`, `ChatDrawer.kt`):
  - Added Characters / Groups segmented control in `LastChatAssistantPickerSheet` (with backward-compatible defaults so iOS callers remain unaffected).
  - Picker displays `GroupAvatar` and member names for groups, and routes edit icon clicks to `Screen.GroupDetail` for groups vs `Screen.AssistantDetail` for characters.
  - `ChatDrawer` routes avatar clicks to `Screen.GroupDetail` when viewing a group chat.

### 3. Group Chat Screen & Member Bar
- **Group Header** (`ChatPage.kt`, `NewChatContent.kt`):
  - In group conversations, `ChatToolbar` displays a group header pill with `StackedMemberAvatars` + group name (tapping opens the picker).
  - Empty new-chat state (`NewChatContent`) renders `StackedMemberAvatars`, group name, and member names.
- **Per-Message Sender Attribution & Turn Separation** (`ChatMessageV2.kt`):
  - `List<MessageNode>.groupIntoTurns(...)` splits consecutive assistant turns whenever `GroupSender` changes (in addition to `forceTurnBreakBefore`).
  - `ChatMessageTurn` and `AssistantMessageTurn` resolve the replying member from `UIMessageAnnotation.GroupSender` (falling back to the group assistant for legacy/orphaned rows) and always render the sender's avatar and name above every assistant bubble in group chats.
- **Member Bar & Input** (`GroupMemberBar.kt`, `MinimalChatInput.kt`, `ChatPage.kt`, `ChatVM.kt`):
  - Replaces quick-message suggestions above the input in group chats (quick-message suggestions are suppressed).
  - First pill is **Auto** (off by default, `rememberSaveable` per conversation). Toggling Auto ON smoothly fades out member pills; toggling OFF brings them back.
  - Tapping a member pill sends any current draft (text + attachments) and triggers that member's reply, or if the draft is empty triggers that member to respond directly to the ongoing conversation.
  - Pressing Send while Auto is ON triggers host-orchestrated Auto mode; pressing Send while Auto is OFF appends the user message and shows a hint to tap a member pill. Normal stop button cancels generation / stops an active Auto chain immediately.

### 4. Generation & Auto Mode
- **Group Prompt History Formatting** (`app/src/main/java/me/rerere/rikkahub/data/ai/transformers/GroupChatInputTransformer.kt`):
  - Formats `USER` messages as `User: <message>` and `GroupSender`-annotated `ASSISTANT` messages as `<MemberName>: <message>` while leaving legacy unannotated assistant messages unchanged and preserving all attachments (`Image`, `Document`, `Audio`, `Video`) intact for every member.
  - Provides `formatGroupTranscript(...)` for the host model.
- **Host Orchestration & Member Context** (`app/src/main/java/me/rerere/rikkahub/data/ai/GroupChatHandler.kt`):
  - `createSelectMemberTool()` defines `select_member(memberId: String)`.
  - `buildHostSelectionMessages(...)` builds the host prompt with member catalog, `hostInstructions`, chain progress, and tool-call or JSON-only fallback instructions.
  - `parseMemberSelection(...)` parses `select_member` tool calls first, then falls back to JSON (`{"memberId": "..."}`, including fenced markdown or embedded JSON) when the host model lacks tool support; `"none"` terminates the chain, invalid IDs fall back to the first valid member via `resolveSpeakerOrFallback(...)`.
  - `runAutoModeChain(...)` executes speaker chains up to `groupMaxChain` (default `5`), stopping early on `"none"` or cancellation/pending tool approval.
  - `buildGroupMemberAssistant(...)` preserves each member's own settings (model, lorebooks, skills, tools, regexes, memory) while prepending group context and `hostInstructions`.
- **Service Orchestration & Per-Message Regeneration** (`ChatService.kt`, `GenerationHandler.kt`):
  - `ChatService.handleMessageComplete` dispatches group conversations to `handleGroupMessageComplete(...)`.
  - Each member reply streams via `GenerationHandler.generateText(...)` with `allowMemoryMutationTools = false` (members can still read/search their memories for context without mutating individual memory stores), attaches `UIMessageAnnotation.GroupSender(speaker.id.toString())`, and creates a separate `MessageNode` with `forceTurnBreakBefore = true`.
  - `regenerateAtMessage(...)` performs per-member regeneration in group chats: only the clicked member's reply gets a new version branch while all other members' replies before and after it remain untouched.

### 5. Secondary Rules & Background Guards
- **`SpontaneousWorker.kt`**: Skips group assistants (`!it.isGroup`).
- **`MemoryConsolidationWorker.kt`**: Skips group assistants in both catch-up queueing and `consolidateConversation(...)`.
- **`ChatService.kt`**: Skips `generateSuggestion(...)` and `enqueueAutomaticMemoryConsolidation(...)` for groups.
- **Per-member TTS**: Both message action TTS (`ChatMessageV2.kt`) and autoplay TTS (`ChatPage.kt` `ChatTtsAutoplayEffect`) resolve the replying member's `ttsVoiceId`, falling back to the group's `ttsVoiceId`, then global default.
- **Orphaned members**: Filtered at runtime with `Log.w` warning; remaining members continue working normally.
- **Web-UI**: Left out of scope per plan; added TODO marker in `web-ui/app/components/conversation-greeting.tsx`.

---

## Files Added & Modified

### Added
- `app/src/main/java/me/rerere/rikkahub/data/ai/GroupChatHandler.kt`
- `app/src/main/java/me/rerere/rikkahub/data/ai/transformers/GroupChatInputTransformer.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/components/ai/GroupMemberBar.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/components/ui/GroupAvatar.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/pages/assistant/detail/GroupDetailPage.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/pages/assistant/detail/GroupDetailVM.kt`
- `ai/src/test/java/me/rerere/ai/ui/GroupSenderAnnotationTest.kt`
- `app/src/test/java/me/rerere/rikkahub/data/model/AssistantGroupSerializationTest.kt`
- `app/src/test/java/me/rerere/rikkahub/data/ai/GroupChatTest.kt`
- `docs/group-chat-progress.md`

### Modified
- `ai/src/main/java/me/rerere/ai/ui/MessageUtils.kt`
- `app/src/main/java/me/rerere/rikkahub/RouteActivity.kt`
- `app/src/main/java/me/rerere/rikkahub/data/ai/GenerationHandler.kt`
- `app/src/main/java/me/rerere/rikkahub/data/datastore/PreferencesModels.kt`
- `app/src/main/java/me/rerere/rikkahub/data/model/Assistant.kt`
- `app/src/main/java/me/rerere/rikkahub/di/ViewModelModule.kt`
- `app/src/main/java/me/rerere/rikkahub/service/ChatService.kt`
- `app/src/main/java/me/rerere/rikkahub/service/MemoryConsolidationWorker.kt`
- `app/src/main/java/me/rerere/rikkahub/service/SpontaneousWorker.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/components/ai/AssistantPicker.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/components/ai/MinimalChatInput.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/components/chat/ChatMessageV2.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/components/chat/NewChatContent.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/pages/assistant/AssistantPage.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/pages/assistant/AssistantVM.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/pages/chat/ChatDrawer.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/pages/chat/ChatPage.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/pages/chat/ChatVM.kt`
- `app/src/main/res/values/strings.xml`
- `ui-core/src/commonMain/kotlin/me/rerere/rikkahub/ui/components/ai/LastChatAssistantPickerSheet.kt`
- `web-ui/app/components/conversation-greeting.tsx`

---

## Build & Test Results

Environment: Corretto JDK 17 (`amazon-corretto-17.jdk`), Android SDK `ag-sdk` (`android-36`, `build-tools 35.0.0`).

1. **Compile `:app` (`stableDebug`)**:
   - Command: `./gradlew :app:compileStableDebugKotlin -x buildWebUi --offline --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process --console=plain`
   - Result: **PASSED** (`BUILD SUCCESSFUL`, 0 errors). `:ai` and `:ui-core` also compiled cleanly.
2. **Targeted Unit Tests**:
   - Command: `./gradlew :ai:testDebugUnitTest --tests '*GroupSenderAnnotationTest*' :app:testStableDebugUnitTest --tests '*GroupChatTest*' --tests '*AssistantGroupSerializationTest*' --tests '*ChatServiceTest*' --tests '*MessageTurnGroupingTest*' -x buildWebUi --offline --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process --console=plain`
   - Results (**37/37 passed, 0 failures, 0 skipped**):
     - `:ai` `GroupSenderAnnotationTest`: **3/3 passed** (annotation serial name `group_sender`, JSON round-trip, `withGroupSender`/`groupSenderId` helpers, malformed UUID safety)
     - `:app` `AssistantGroupSerializationTest`: **2/2 passed** (legacy JSON defaults, full group round-trip)
     - `:app` `GroupChatTest`: **7/7 passed** (`Name: message` rendering + attachment preservation + legacy pass-through, `buildGroupMemberAssistant`, tool-call + JSON fallback + `"none"` + invalid fallback parsing, Auto chain length cap & early stop, orphan/nested-group filtering, separate turn grouping & per-member regeneration preservation, member → group → global TTS voice resolution)
     - `:app` `ChatServiceTest`: **19/19 passed** (regression)
     - `:app` `MessageTurnGroupingTest`: **6/6 passed** (regression)
   - Note: An earlier full `:ai:testDebugUnitTest` run passed 257/258 tests, with only the unrelated `VeniceE2EETest.secp256k1RandomizedEcdhCommutativityAndPerformanceBenchmark` timing out under heavy host load.

---

## Remaining / Follow-Up Items

- **Manual on-device QA / APK smoke test**: Verify live streaming, Auto mode chaining with tool-capable and non-tool host models, stop-button mid-chain interruption, per-member regeneration, and TTS voice switching on a physical device or emulator.
- **Group appearance extras**: `GroupDetailPage` currently covers profile (name + stacked/custom avatar), ordered members, host model/instructions/max chain, and fallback TTS voice; per-group custom chat wallpaper & `AssistantUISettings` overrides can be added in a follow-up pass if desired.
- **Group drag-to-reorder in `GroupDetailPage`**: Member ordering currently uses Move Up / Move Down buttons (reliable inside a scrollable form); drag-handle reordering can be added later if needed.
- **Group chat in `ChatDrawer` pill**: `ChatDrawer` routes group avatar clicks to `Screen.GroupDetail`, while `DrawerAssistantPill` / `DrawerRailAssistantButton` still render `currentAssistant.avatar` directly (custom override works; rendering `GroupAvatar` stacked cluster inside the drawer pill is a nice follow-up polish).
- **Group chat tool-approval resume**: When a member requests tool approval during an Auto chain, the chain pauses cleanly; resuming after user approval currently routes through the single-assistant approval handler and can be wired to pass the approving message's `GroupSender` back into `handleGroupMessageComplete` in pass 2.
- **Web-UI & iOS**: Deferred out of scope for Pass 1 per plan (`docs/group-chat-plan.md`).
