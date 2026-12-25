# AGENTS.md — LastChat Agent Development Playbook & Incident Post-Mortem

This document serves as the persistent technical playbook for any AI agent or developer working on `LastChat`. It documents the hardware constraints, cloud CI/CD architecture, the single-APK packaging rule, all implemented features, and every failure/gotcha encountered during development so mistakes are never repeated.

---

## 1. Environment & Hardware Constraints (Critical)

- **Target Device:** Lenovo Tab M9 (TB310FU), Android 13, ARM64 (`arm64-v8a`), 4GB RAM (~1.2GB free available RAM).
- **Mobile-Only Environment:** The developer has no desktop/PC. All operations run directly from the device inside a sandboxed Linux PRoot environment (`/workspace`).
- **NEVER Build APKs Locally in PRoot:**
  - Running `./gradlew assembleDebug` or `./gradlew assembleRelease` locally will spawn the Gradle Daemon, Kotlin Compile Daemon, and KSP worker.
  - Memory consumption spikes by 800MB–1.2GB within seconds, dropping free RAM below 500MB.
  - Android's Low Memory Killer (LMK) will aggressively terminate the host process (`excp.rikkahub`), aborting the conversation, dropping ongoing tasks, and freezing the UI.
  - If a Gradle or Java daemon ever gets spawned locally by accident, kill it immediately:
    ```bash
    killall -9 java 2>/dev/null
    ```

---

## 2. Fork Identity & Coexistence Architecture

- **Fork Application ID:** `lastchat.rikkafork.velvet` (configured in `app/build.gradle.kts`).
- **Upstream Application ID:** `lastchat.rikkafork.cocolal`.
- **Why Distinct Application IDs Are Mandatory:**
  - Android strictly enforces signature verification on package updates (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`).
  - The developer's official releases on GitHub are signed with their private key, while CI builds of this fork use a deterministic debug keystore.
  - Re-identifying the fork as `lastchat.rikkafork.velvet` allows our custom build to install and run **side-by-side** with the upstream release without signature collisions, data loss, or requiring uninstallation of the user's working setup.
- **Required Identity Touch-points:**
  1. `app/build.gradle.kts`: `defaultConfig { applicationId = "lastchat.rikkafork.velvet" }`
  2. `app/src/main/AndroidManifest.xml`: `android:taskAffinity="lastchat.rikkafork.velvet.assistant"`
  3. `.github/workflows/build-*.yml`: Mock `google-services.json` must declare clients for `lastchat.rikkafork.velvet` and `lastchat.rikkafork.velvet.dev`.

---

## 3. Hard Rule: Single ARM64 APK & Stable Release Minification

When building or modifying CI/CD workflows for LastChat:

1. **Build ONLY Tablet Native Architecture (`arm64-v8a`):**
   - **NEVER** package or upload all 8 ABI/flavor combinations (`**/*.apk`), which creates an 850MB+ bloated archive.
   - Always pass ABI split flags to constrain compilation to arm64:
     ```bash
     -Plastchat.abi.splits=true
     ```
2. **Always Use Minified Stable Release for Daily Driving:**
   - **Dev Debug APK:** Heavy (~106 MB), unminified, debug logging active, and noticeably laggy during Compose rendering and animations.
   - **Stable Release APK:** Shrunk to **~66 MB zipped (~81 MB on disk)** using R8 code shrinking and resource optimization.
   - **Enabling R8 Shrinker:** In `app/build.gradle.kts`, `isMinifyEnabled` and `isShrinkResources` are gated behind the Gradle property `lastchat.release.minify`. You **must** pass `-Plastchat.release.minify=true`:
     ```bash
     ./gradlew :app:assembleStableRelease -Plastchat.release.minify=true -Plastchat.abi.splits=true --no-parallel --stacktrace
     ```
   - **Artifact Path in `actions/upload-artifact@v4`:**
     ```yaml
     path: app/build/outputs/apk/stable/release/*arm64-v8a*.apk
     ```

---

## 4. GitHub Actions CI/CD Playbook

### Required Toolchain
1. **Java:** Use JDK 21 (`actions/setup-java@v4`, distribution `temurin`).
2. **Bun is MANDATORY:** The Gradle task `:web:installWebUiDeps` directly executes `bun` in `web-ui`. If missing, build fails immediately. Include `oven-sh/setup-bun@v2`.
3. **Node & PNPM:** PNPM v11 (`pnpm/action-setup@v4`) and Node 22 (`actions/setup-node@v4`).
4. **Mock `google-services.json`:** Must include client objects for BOTH application IDs (`lastchat.rikkafork.velvet` and `lastchat.rikkafork.velvet.dev`).
5. **Secure Deterministic Keystore via GitHub Secrets:**
   - Instead of committing keystores to git, the permanent release keystore is stored as repository secret `SIGNING_KEYSTORE_BASE64` in `Ammar-create/LastChat`.
   - Workflows decode it: `echo "$SIGNING_KEYSTORE_BASE64" | base64 -d > app/debug.keystore`.
   - Fallback for PRs: ephemeral `keytool -genkey` fallback so builds outside the main repo don't break.
   - Local backup stored on device: `/workspace/.secrets/lastchat-release.keystore` and `.b64`.
   - Certificate SHA256: `AA:DD:E5:26:3E:A7:3C:61:20:6D:33:AF:40:47:AA:BA:86:DE:E3:D5:0B:F8:4F:96:86:0A:03:9D:FA:C2:96:8A`.

### Runner Memory Configuration (`gradle.properties`)
- `kotlin.daemon.jvmargs=-Xmx4096m -XX:+UseParallelGC -Dfile.encoding=UTF-8` (never cap at 2048m — KSP and Compose IR will OOM).
- `org.gradle.jvmargs=-Xmx4096m -XX:+UseParallelGC -Dfile.encoding=UTF-8`.
- `--no-parallel` on 2-vCPU runners.

### GitHub Actions Polling & Azure Blob Redirect
- Full clean builds take **11 to 15 minutes** on GitHub runners. Never use 20–30s rapid tool loops. Poll with long intervals (2.5-minute windows, timeout 180s+).
- **Azure Blob Storage Redirect Trap:** Endpoints like `/actions/artifacts/{id}/zip` return a `302 Found` to an Azure URL with signed credentials. HTTP clients forwarding GitHub `Authorization: Bearer ...` headers to Azure get rejected with **HTTP 403**.
- **Fix:** Intercept the redirect, strip the Authorization header, and fetch the Azure URL unauthenticated.

---

## 5. On-Device APK Push & Silent Install (Zero-Tap)

Moving APKs from the sandboxed workspace to the Android host:
1. **Workspace socket sender (background):**
   ```python
   import socket
   blob = open("/workspace/apk_out/app.apk", "rb").read()
   s = socket.socket()
   s.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
   s.bind(('127.0.0.1', 9876))
   s.listen(1)
   c, _ = s.accept()
   c.sendall(blob)
   c.close()
   s.close()
   ```
2. **Shizuku netcat pull to `/data/local/tmp/`:**
   ```bash
   nc -w 8 127.0.0.1 9876 > /data/local/tmp/lc.apk
   ```
3. **SELinux / FUSE Trap:**
   - Android 13 SELinux policy denies `system_server` read permissions on FUSE-mounted storage (`/sdcard/` / `/storage/emulated/0/`).
   - Running `pm install /sdcard/...` fails with:
     ```text
     avc: denied { read } for scontext=u:r:system_server:s0 tcontext=u:object_r:fuse:s0
     ```
   - **Fix:** Always stage the APK under `/data/local/tmp/`, which has standard `shell` SELinux contexts readable by `system_server`.
4. **Silent Install & Cleanup:**
   ```bash
   pm install -r /data/local/tmp/lc.apk && rm -f /data/local/tmp/lc.apk
   ```

---

## 6. Architecture: Dynamic Memory Summary Profile (`feat/memory-summary`)

### High-Level Design
Synthesizes fragmented episodic and semantic user memories into an elegant, high-level profile organized into thematic Material 3 cards. It is injected into prompt generation under `<user_memory_summary>` via `GenerationHandler` and `MemoryContextPlanner`.

### Core Architectural Pillars

1. **Local Offline Lexical RAG & Grounding (0ms Latency, Zero API Cost):**
   - When users issue commands in the "Ask or update" bar, the assistant grounds the model using existing memories.
   - **Why NOT remote embeddings?** Remote embedding models introduce high network latency, cost credits, and frequently fail with 404s on custom proxy endpoints or third-party OpenAI-compatible providers.
   - **Implementation:** Fast lexical keyword scoring via `MemoryVectorMath.keywordScore(userInstruction, memory.content)` directly over the assistant's SQLite memory store. The top 6 matches are injected into the prompt as grounding context with 0ms latency and zero remote calls.

2. **Block-Level Delta Patching (Efficiency Architecture):**
   - Full-document rewrites waste tokens, increase latency, and cause models to accidentally drop untouched sections.
   - The model is instructed to emit JSON deltas:
     - `{"action": "update_section", "target_section": "...", "section": {...}}`
     - `{"action": "add_section", "section": {...}}`
     - `{"action": "delete_section", "target_section": "..."}`
   - `applySectionPatch()` surgically merges deltas while leaving unaffected sections intact.

3. **Two-Way Database Synchronization:**
   - Summary edits sync durable facts back to the core database.
   - The model emits `raw_memory_updates` (`create`, `update`, `delete`).
   - Targets are matched via offline keyword scoring and executed against `MemoryRepository`.
   - Protected by `isSyncingRawUpdates` lock to prevent cyclic auto-regeneration loops.

4. **Fault-Tolerant Multi-Stage Parser & Auto-Healing:**
   - Strips reasoning/thinking tags (`<think>...</think>`).
   - Pre-sanitizes raw responses: converts literal unescaped newlines inside strings to `\n` to prevent JSON decoder aborts.
   - Stage 1: Lenient `JsonObject` parser handling flat fields, nested `section` objects, and dynamic keys.
   - Stage 2: Strict `MemorySectionPatch` decoding.
   - Stage 3: Flexible `dive_deeper` parsing supporting both string arrays (`["prompt 1", "prompt 2"]`) and structured objects.
   - Stage 4: Regex delta recovery for malformed JSON.
   - Stage 5: Markdown header fallback (`## Section`).
   - Stage 6: Conversational text fallback protected by `looksLikeRawJson()` guard (strictly refuses to dump raw JSON into section content).
   - Auto-healing: `sanitizeMemorySummaryData()` recursively detects and extracts valid content from legacy/corrupted sections that had raw JSON strings accidentally stored in them.

5. **Upstream Merge & Coexistence (72 Commits from `LastChat_dev`):**
   - Merged commit `e7b0d276` cleanly into fork branch `feat/memory-summary` (commit `b4b2c598`).
   - Upstream introduced its own `ConversationSummarizer`, `ContextCompressionPolicy`, and `SmartContextManager`.
   - **Coexistence:** Upstream's summarizer manages *short-term conversation history compression*, whereas our feature provides the *durable cross-conversation user memory profile* under `<user_memory_summary>`. Both operate in harmony without conflict.
   - **Symbol Migration Audit:**
     - `ContextTokenEstimator` moved from its own file into `ContextAccounting.kt` (same package `me.rerere.ai.context`, full binary compatibility).
     - `limitContext` relocated as an extension function in `ai/src/main/java/me/rerere/ai/ui/MessageUtils.kt`.

---

## 7. Known Upstream & Provider Quirks

### Aqua / DeepSeek Cloudflare 502 Bad Gateway on Full Regeneration
- **Symptom:** In "Memory Summary", clicking "Regenerate" yields a `502 Bad Gateway` (HTML Cloudflare page from `api.aquadevs.com`), while "Ask or update" edits work perfectly.
- **Root Cause:**
  - `askOrUpdate` sends only the current summary + **top 6 keyword-matched memories** (small payload, short completion).
  - `fullRegenerate` dumps **every memory in SQLite verbatim** plus the schema into one giant prompt.
  - On cheaper flash backends (`deepseek-v4.1-flash`), the massive input + extended JSON generation exceeds the upstream origin timeout, causing Cloudflare to emit a 502 Bad Gateway error.
- **Remedy / Future Hardening:**
  - Map-reduce chunked summarization for memory pools > 50 entries.
  - Retry-on-5xx logic with automatic fallback to secondary models (`gemini-3.8-flash` or `gpt-oss`).
  - Truncate HTML error bodies in `MemorySummaryPage.kt` so raw Cloudflare error pages are never dumped into the UI banner.

---

## 7. Known Upstream & Provider Quirks

### Aqua / DeepSeek Cloudflare 502 Bad Gateway on Full Regeneration
- **Symptom:** In "Memory Summary", clicking "Regenerate" yields a `502 Bad Gateway` (HTML Cloudflare page from `api.aquadevs.com`), while "Ask or update" edits work perfectly.
- **Root Cause:**
  - `askOrUpdate` sends only the current summary + **top 6 keyword-matched memories** (small payload, short completion).
  - `fullRegenerate` dumps **every memory in SQLite verbatim** plus the schema into one giant prompt.
  - On cheaper flash backends (`deepseek-v4.1-flash`), the massive input + extended JSON generation exceeds the upstream origin timeout, causing Cloudflare to emit a 502 Bad Gateway error.
- **Remedy / Future Hardening:**
  - Map-reduce chunked summarization for memory pools > 50 entries.
  - Retry-on-5xx logic with automatic fallback to secondary models (`gemini-3.8-flash` or `gpt-oss`).
  - Truncate HTML error bodies in `MemorySummaryPage.kt` so raw Cloudflare error pages are never dumped into the UI banner.

---

## 8. UI Performance & Mobile Navigation Architecture

### Chat Model Search Keyboard Dismissal Fix (`MinimalChatInput.kt`)
- **Symptom:** In the chat screen composer, opening the `+` menu $\rightarrow$ Model Picker and typing a single letter in the search field kicked the user out of the sheet directly back to the chat screen.
- **Root Cause:**
  - `MinimalChatInput.kt` had a global listener:
    ```kotlin
    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(imeVisible) {
        if (imeVisible) showPicker = false
    }
    ```
  - `WindowInsets.isImeVisible` tracks keyboard visibility globally for the window. When the user focused the search field inside the nested model picker sheet, IME opened, immediately triggering `showPicker = false` and dismissing the bottom sheet.
- **Resolution:**
  - Removed the `LaunchedEffect(imeVisible)` auto-dismissal.
  - Replaced it with explicit focus tracking on the composer's text input (`isFocused`). The picker now only dismisses when the primary chat message input field itself gains focus, leaving nested search fields inside sheets unaffected.

### Assistant Settings Memory Pagination (10 Per Page) (`AssistantMemorySubPage.kt`)
- **Symptom:** Opening the Assistant Memory settings on devices with large memory counts (e.g. 300+ memories) froze the UI for several seconds or caused severe jank.
- **Root Cause:**
  - The page used a vertical scrollable `Column` containing an unvirtualized `displayMemories.forEachIndexed { ... MemoryItem(...) }`.
  - For 300 memories, Compose instantiated and measured >5,000 animated nodes (`animateFloatAsState`, `animateDpAsState`, springs, haptics) on the main thread simultaneously.
- **Resolution:**
  - Implemented 10-per-page slicing (`pagedMemories`) directly in `ManageMemoriesSection`.
  - Added a clean Material 3 navigation toolbar at the bottom: `< Prev`, `Page X of Y (Start–End of Total)`, and `Next >`.
  - Tapping the page counter pill opens a "Jump to Page" numerical dialog for direct navigation without multi-tapping.
  - Search, sort, and tab switching automatically reset to page 1 (`currentPage = 0`).
  - Deep-linking from context sources (`scrollToMemoryId`) calculates target page `targetIndex / 10`, navigates to that page, and opens the editor dialog.

---

## 9. Open Ticket / Handoff: Provider Model Fetching Hang

### Observed Symptom
- In `SettingProviderDetailPage.kt` (Provider Settings), fetching/reloading models from a remote provider causes the UI to hang.

### Progress & What Was Changed (`commit ad10b453`)
- `resolveProviderModels` and `syncFreshModelMetadata` were previously invoked on `Dispatchers.Main` inside `reloadApiModels()`.
- Pushed model resolution and metadata sync to `Dispatchers.IO` / `Dispatchers.Default`.
- Added an $O(1)$ lowercase `modelId` dictionary lookup before falling back to fuzzy matching in `syncFreshModelMetadata`.
- Wrapped `filteredModels` and selection checks in `remember` inside `SettingProviderDetailPage.kt`.

### Outstanding Diagnosis for Next Session
1. **Network Layer (`OpenAIProvider.kt` / `PlatformHttpClient`):**
   - Check `listModels(providerSetting: ProviderSetting.OpenAI)`.
   - Notice that if `providerSetting.isLikelyOllama()` is true, it calls `/api/ps`. If Ollama is unreachable or firewalled, does this request hang indefinitely due to missing socket read/connect timeouts?
   - OpenRouter calls `/models?output_modalities=embeddings`. Verify if the second call is blocking or slow.
2. **Recomposition / State Loop:**
   - Does `onUpdateProvider(updatedProvider)` mutate the provider in `SettingsStore`, causing `SettingProviderDetailPage` to re-compose its entire tab pager and trigger recursive `LaunchedEffect(apiModelCacheKey)`?
   - Check if `apiModelCacheKey` changes during `syncFreshModelMetadata` (e.g., if model IDs or hashes fluctuate).
3. **LazyColumn Item Keys:**
   - Verify keys in `LazyColumn` for API model selection dialog (`showPicker` in `SettingProviderDetailPage.kt`). If items lack stable keys or if item composables are heavy, scrolling or rendering large model sets (e.g., OpenRouter's 400+ models) stalls the main thread.

---

## 10. Incident Post-Mortem Log

| Run ID / Date | Failure Point | Root Cause | Permanent Resolution |
|---|---|---|---|
| `38121608321` | `:app:processDevDebugGoogleServices` | `google-services.json` missing on CI runner | Mock Google Services step added to workflow |
| `38121898636` | `:app:processDevDebugGoogleServices` | Mock only contained stable package, missing `.dev` | Added both package clients to mock JSON |
| `38122118792` | `:app:compile*DebugKotlin` | `assistant.id` (`Uuid`) passed to `String` parameters | Added `.toString()` and `Settings.getAssistantById(String)` |
| `38122476111` | `:app:compile*DebugKotlin` | Missing imports for `MemorySummaryCadence` & `MemorySummaryService` | Explicit imports added across model, VM, and DI |
| `38123308058` | `:app:compile*DebugKotlin` | `ViewModelModule` type inference fail due to unresolved VM params | Explicit type parameters & imports added |
| `38124911380` | `:app:compileStableDebugKotlin` | `OOMErrorException: GC overhead limit exceeded` | Raised `kotlin.daemon.jvmargs` from 2GB to 4GB with `UseParallelGC` |
| `38125894286` | `Configure swap` step | `fallocate failed: Text file busy` | Removed redundant swap step (runner already has swap active) |
| `38125997809` | Artifact Packaging | `path: **/*.apk` created an 845 MB zip with 8 APKs | Constrained build task and artifact to single tablet `arm64-v8a` APK |
| `38128221859` | App Runtime 401 | `MemorySummaryService` called models with unhydrated API keys | Hydrated provider secrets via `secretKeyManager.populateProviderSecrets` |
| `38131998528` | In-place app upgrade failed | Ephemeral CI runners generate random debug certificates each run | Embedded persistent base64 debug keystore in CI workflow |
| `38134248709` | Runtime AskOrUpdate parse error | Rigid parser failed on non-standard LLM output shapes | Built tolerant multi-stage parser & switched to offline keyword search |
| `38136735025` | UI Format Disruption | LLM output string array for `dive_deeper` & raw JSON fell through to content | Built 6-stage parser with string array support, unescaped newline escaping, and auto-healing |
| `40122405532` | `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Attempted to upgrade official v1.4.8 release signed with developer's key | Assigned unique `applicationId: "lastchat.rikkafork.velvet"` so fork coexists safely |
| `40124377842` | APK bloat (~106 MB) and UI lag | Dev debug flavor lacked R8 minification and resource shrinking | Created `build-stable.yml` running `:app:assembleStableRelease` with `-Plastchat.release.minify=true` (reduced to ~66MB / 81MB) |
| `40181722514` | Keystore exposed in public git & model search kicked out by keyboard | Insecure hardcoded keystore in workflow; `isImeVisible` auto-dismissing `showPicker` | Moved keystore to GitHub Secret `SIGNING_KEYSTORE_BASE64`; bound picker dismissal to composer `isFocused`; paginated memories 10/page |
| `40193838844` | `:app:compileStableReleaseKotlin` | Lexer unclosed comment in sanitizer, unresolved `LocalActivity`, clipboard type mismatch | Replaced with `writeClipboardText`, correct `LocalActivity` import, fixed sanitizer comments |
| `40198900827` | `:app:compileStableReleaseKotlin` | Missing `FontWeight` import in `MinimalChatInput.kt` | Added explicit `androidx.compose.ui.text.font.FontWeight` import |
| `40202942117` | `:app:compileStableReleaseKotlin` | Scope collision between `android.webkit.WebSettings` and `LocalSettings` in `AndroidView` factory | Wrapped in `with(this.settings) { ... }` to disambiguate receiver |
| `40221883406` | `:app:compileStableReleaseKotlin` | Mismatch in `Tool.execute` returning `String` vs `JsonElement`, `ToolApprovalMode` referenced as `Always`/`Never`, misplaced `McpConfig` package imports, and missing Compose imports (`FontWeight`, `LaunchedEffect`) | Unwrapped `rawArgs.jsonObject` and returned `buildJsonObject`, used `ToolApprovalMode.RequiresApproval`/`Auto`, imported `me.rerere.rikkahub.data.ai.mcp.*`, imported Compose primitives and applied safe-calls. Run `40222980421` succeeded with 66.39 MB minified stable release APK |
| `42202252048` | `:app:compileStableReleaseKotlin` | Syntax error in `StoryStudioRepository.kt`, missing `BorderStroke`/`width` imports, and `LastChatComposerAddButton` mandatory `onLongClick` | Fixed bracket nesting, added Compose imports, made `onLongClick` optional on add button |
| `42237769378` | `:app:compileStableReleaseKotlin` | Unresolved reference `assistant.prompt` in `StoryStudioRepository.kt` | Replaced with `assistant.systemPrompt`. Run `42246384103` succeeded with 66.50 MB minified stable release APK |
| `42277054040` | `:app:compileStableReleaseKotlin` | Unresolved references in `MemorySummaryPage.kt` (`renderMemorySummaryToMarkdown`, `LocalContext`, `LocalToaster`, `MemorySection` type mismatch) and `LibraryPage.kt` (`VoiceMemoRecord` vs `VoiceMemoItem`, package path for `VoicePlaybackManager`, `ArtifactZoomDialog` missing `cachedBitmap`) | Aligned models to `VoiceMemoItem`, imported `VoicePlaybackManager` from `me.rerere.rikkahub.data.repository`, passed `cachedBitmap = null`, added `formatRelativeAgo`. Run `42279962023` succeeded with 66.52 MB minified stable release APK |
| `42285303970` | Runtime prose word-gluing | `toContentText()` on `UIMessage` called `.trim()` on every streaming chunk delta, stripping leading spaces from tokens (`" the"`, `" quite"`, `" and"`) | Replaced `toContentText()` with `toStreamDeltaText()` which joins raw `UIMessagePart.Text` parts without trimming. Run `42285303970` succeeded with 66.52 MB minified stable release APK |
| `42368541837` | `:app:compileStableReleaseKotlin` | Unresolved references: `intOrNull` in `LocalTools`, `settingsStore.current` in `TmdbService`, `LocalToolOption` in `ChatService`, `navController` in `MinimalChatInput`, `HighlightCodeBlock` package path in `MediaDeckArtifact`, `OneUITopAppBar`/`BackButton` in `SettingTmdbPage` | Corrected imports to `richtext.*` and `nav.*`, replaced `settingsStore.current` with `settingsFlow.value`, used `contentOrNull?.toIntOrNull()`, properly scoped `LocalNavController.current`. Fixed in run `42370097371` |
| `42375762919` | `:app:compileStableReleaseKotlin` | Unresolved `searchMediaTool` reference, `Tool.copy` resolution mismatch, and missing `Column`/`Button` imports in `MediaDeckArtifact` | Added `Tool.withAlias`, fixed property name in `LocalTools.kt`, and added explicit layout/Material3 imports in `MediaDeckArtifact.kt`. Fixed in run `42376651491` |
| `42376651491` | `:app:compileStableReleaseKotlin` | Receiver type mismatch on `writeClipboardText`: called as function `writeClipboardText(context, code)` instead of extension `context.writeClipboardText(code)` | Changed to `context.writeClipboardText(code)` in `MediaDeckArtifact.kt`. Fixed in run `42377319409` |
| `42370097371` | Native RenderThread Crash (`libhwui.so SkSurface::getCanvas()+16`) | Un-isolated `AndroidView(WebView)` inside clipped Compose layout triggered Skia null `tmpSurface` in `GLFunctorDrawable::onDraw(SkCanvas*)` on Android 13; `view.draw(canvas)` in `InWorldArtifact` triggered software draw functor | Wrapped WebViews inside `android.widget.FrameLayout`, removed software `view.draw(canvas)`, replaced `scaleIn`/`scaleOut` transitions with clean alpha fades, and added floating corner options menu |
| `42384505404` | UI lag & clipped WebView Cover Flow | Chromium WebView in chat `LazyColumn` caused thread contention, severe GPU/scroll lag, clamped height amputating the bottom watchlist button and commentary, and 20dp border radii clipping poster titles | Replaced WebView with 100% native Compose `MediaDeckArtifact`: `HorizontalPager` with standard 2:3 aspect-ratio posters (`RoundedCornerShape(8.dp)`), tap-to-zoom (`ImagePreviewDialog`), native watchlist button with haptics/toasts, external TMDB button, and smooth carousel controls. Run `42384505404` succeeded with ~66MB stable release APK |
| `42413940766` | Missing imports & model parameter alignment | Build failure on run `42412814218` due to missing `conversation` context in `GenerationHandler`, unimported Compose `Button` / `LazyColumn items`, and missing `Assignment` icon imports in Lorebooks & Skills bottom bars | Plumbed `conversationEnabledInstructionIds` through all `GenerationHandler` overloads, imported `androidx.compose.material.icons.automirrored.rounded.Assignment`, rewrote `SettingInstructionsPage` with custom `InstructionCard` + reorderable drag state, and verified zero-tap install. Run `42413940766` succeeded with 66.63MB minified APK |
| `42404212343` | `:app:compileStableReleaseKotlin` | `SizeTransform { _, _ -> null }` threw `Null cannot be a value of a non-null type 'FiniteAnimationSpec<IntSize>'` | Switched to `SizeTransform(clip = false)`. Run `42405068740` succeeded with 66.58 MB minified stable release APK |
| `[RESOLVED]` | TMDB Settings snap-back / revert on save | `tmdbSetting` was missing from `PreferencesStore` DataStore keys, pipeline decoder, `persistSettings`, and `mergeSettingsEdit` | Added `TMDB_SETTING` preferences key, hooked decoder into pipeline, persisted JSON in `dataStore.edit`, added 3-way merge in `SettingsMerge.kt`, and switched `SettingTmdbPage` to `vm.updateSettings` transform queue |
| `[PENDING]` | Provider model fetch UI hang | Under investigation (suspect network timeout in `listModels` or recomposition storm in provider settings) | Next session diagnostic checklist documented in Section 9 |

---

## 11. Architecture: In-World Visual Artifacts (HTML Render)

### High-Level Design
Enables the AI to emit self-contained HTML/CSS blocks mid-message that render as tactile, physical in-world objects (handwritten letters, notes, hotel keycards, phone screens, receipts, item cards) directly inside the chat flow, without developer chrome, with zero internal scrollbars, and with total isolation from standard programming code blocks.

### Core Architectural Pillars

1. **Strict Language Tag Isolation:**
   - **Never intercept `html`, `svg`, or `xml`:** General programming requests, SVG graphics, and web dev snippets must remain standard syntax-highlighted code blocks with the regular preview sheet.
   - In-world artifacts trigger **only** on dedicated fence tags: ````artifact````, ````visual````, or ````inworld````.
   - System prompt explicitly enforces this boundary: *"Use ```artifact``` ONLY for physical in-world props; use ```html``` / ```svg``` for standard code."*

2. **Security & Sanitization Engine (`ArtifactSanitizer.kt`):**
   - **Size & Tag Caps:** Hard limits of 24,000 characters and 1,000 tags to prevent runaway memory consumption.
   - **Tag Allowlist:** `div, span, p, b, i, u, s, em, strong, small, br, hr, ul, ol, li, table, thead, tbody, tr, td, th, h1-h6, style, img`.
   - **Strict Strip List:** Completely strips `<script>`, `<iframe>`, `<object>`, `<embed>`, `<form>`, `<input>`, `<button>`, `<link>`, `<meta>`.
   - **Attribute Lockdown:** Strips all `on*` event handlers. Only permits safe attributes (`style`, `class`, `src`, `width`, `height`, `colspan`, `rowspan`, `alt`, `title`, `id`).
   - **Network Lockdown:** Disallows external URLs (`http://`, `https://`, `url(http...)`, `@import`, `javascript:`, `file://`). Only permits inline CSS and safe `data:image/*;base64` URIs.

3. **100% Full-Height & Zero-Scroll Layout:**
   - Artifacts are wrapped in a root wrapper `<div id="artifact-root" style="display: flow-root; width: 100%; margin: 0; padding: 10px 4px 18px 4px;">`.
   - HTML and Body styles enforce `overflow: hidden !important; height: auto !important; width: 100%;`.
   - `ResizeObserver` monitors `#artifact-root` and reports exact bounding client height via `AndroidInterface.onHeightChanged(h)`.
   - In `InWorldArtifact.kt`, `contentHeightDp` dynamically sizes the container to the exact content height. Internal webview scrolling is completely disabled (`overScrollMode = View.OVER_SCROLL_NEVER`, scrollbars disabled).

4. **LazyColumn Recycling Resilience & Instant Bitmap Cache:**
   - **The Problem:** Scrolling away in a `LazyColumn` caused WebView instances to be recycled or reloaded, creating a jarring 3-second black/white redraw delay when scrolling back up.
   - **The Solution:** An in-memory LRU cache (`artifactBitmapCache = LruCache<String, ImageBitmap>(80)`). Once an artifact finishes its initial render, a snapshot is captured via `view.draw(canvas)` and saved. When scrolled back into viewport, it displays instantly as a lightweight, native Compose `Image`, completely eliminating lag, black boxes, and webview reloads.
   - WebView tag tracking (`webView.tag = code`) ensures recycled views only reload if the underlying code actually changes.

5. **Full Artifact Image Export:**
   - The "Save as Image" action captures the entire artifact from the cached full-resolution bitmap (or draws the full webview canvas) rather than capturing just the visible on-screen viewport slice. Saved to gallery via `context.exportImage()`.

6. **Jakub Antalik 3D Orbital Thought Orb (`ThinkingOrb.kt`):**
   - While an artifact is generating (`!hasEnd`), raw incomplete HTML code is completely hidden.
   - Renders a lightweight, dotted 3D orbital particle sphere directly on a 2D Compose `Canvas` based on Jakub Antalik's `thinking-orbs` physics (tilted orbits, particle trails, depth-sorted dots). Zero WebGL or filter overhead.
   - Gated behind `showArtifactOrb` toggle.
   - When generation completes, an `AnimatedContent` transition smoothly dissolves and blooms the orb into the final rendered artifact over 700ms (`LinearOutSlowInEasing` + `FastOutLinearInEasing`).

7. **Dedicated Artifacts Settings Page (`SettingArtifactsPage.kt`):**
   - Navigation route: `Screen.SettingArtifacts`, accessible directly from **RP Optimizations** and from the Chat Input Tools sheet.
   - **Controls:**
     - Master Toggle (`enableInWorldArtifacts`): turns the feature on/off.
     - Message Bubble Background (`showArtifactBubble`): toggle between frameless floating directly on the chat canvas vs enclosing inside the chat bubble card.
     - Thinking Orb Animation (`showArtifactOrb`): toggle the generating orb on/off.
     - System Prompt Instructions (`inWorldArtifactsPrompt`): editable multi-line prompt field with "Reset to Default" button.
     - Live Appearance Preview: interactive sample card displaying live changes to bubble backgrounds and materials.

8. **Chat Composer Tools Sheet Integration (`MinimalChatInput.kt`):**
   - Rebranded the "Search" button in the `+` attachment sheet to **Tools** (`Icons.Rounded.AutoAwesome`).
   - Dynamic subtitle shows active tools: *"Web Search & Visual Artifacts active"*, *"Visual Artifacts active"*, etc.
   - Tools bottom sheet features a direct quick toggle for In-World Visual Artifacts right above the Search Provider configuration.


---

## 12. Architecture: Artifacts Action Redesign, Zoom Inspector, Storage Auto-Save & Smooth Streaming Toggle

### 1. Grouped Action Menu Redesign (`InWorldArtifact.kt`)
- Replaced flat unstyled `ListItem` bottom sheet with native grouped card architecture matching `ChatMessageActions.kt` (`92588f18-614c-489a-b344-9d918aaf9771.png`).
- Container: `MaterialTheme.colorScheme.surfaceContainerLow`.
- Item grouping: `ArtifactActionGroupItem` on `surfaceContainerHighest` with responsive corner shapes (`FIRST` 24/10dp, `MIDDLE` 10dp, `LAST` 10/24dp) and 4dp spacing.
- Integrated actions: "Inspect & Zoom", "Copy HTML", "View Source" / "View Visual", and "Save as Image".
- Centered `labelSmall` footer: "In-World Visual".

### 2. Smooth Streaming / Slow-Motion Toggle (`Markdown.kt`, `SettingUICustomizationPage.kt`)
- Added `enableSmoothStreamingAnimation: Boolean = true` to `DisplaySetting`.
- Configurable under **UI Customization $\rightarrow$ Advanced Settings**.
- When disabled, `displayContent` immediately tracks `rawContent` (`streamingContent`) via `streamingPresentation.snapTo()`, clearing `settleRanges`. Eliminates the artificial drain horizon delay, instantly completing in-world visual code fences the millisecond the API emits the closing markdown fence.

### 3. Artifact Storage Auto-Save & Gallery Browser (`ArtifactStorageManager.kt`, `SettingArtifactsPage.kt`, `SettingChatStoragePage.kt`)
- `ArtifactStorageManager`: Manages persistent disk storage of artifacts under `context.filesDir/artifacts/` (HTML + rendered PNG preview).
- Auto-save: Automatically writes HTML and rendered bitmap upon successful WebView draw when `autoSaveArtifactsToStorage` is enabled.
- Storage Accounting: `CATEGORY_ARTIFACTS` integrated into `AppStorageRepository`, reporting real bytes in Chat Storage with clearable action.
- Artifact Browser Sheet: Visual gallery in `SettingArtifactsPage.kt` with thumbnails, title extraction, timestamps, file sizes, single-item deletion, and "Clear all".

### 4. Fullscreen Zoom & Pan Lightbox (`ArtifactZoomDialog`)
- Interactive fullscreen inspection dialog with `detectTransformGestures` (scale 0.75x–6.0x and pan translation).
- Floating control pill with Zoom Out, zoom percentage, Zoom In, and reset.
- Native pinch-to-zoom enabled directly on WebView (`setSupportZoom(true)`, `builtInZoomControls = true`, `displayZoomControls = false`).

---

## 13. Architecture: Python Extensions System in Plugins Page (`SettingMcpPage.kt`)

### 1. Dual-Tab Architecture on Plugins Page (`SettingMcpPage.kt`)
- Added `SecondaryTabRow` splitting **Plugins** (`Screen.SettingMcp`) into:
  1. **MCP Tools**: Original remote/local Model Context Protocol connections.
  2. **Python Extensions**: ExteraGram-style native Python client extensions executed via PRoot Linux.

### 2. PRoot Environment Lifecycle & Python Bootstrap (`PythonPluginManager.kt`)
- **Environment Status Detection**:
  - Validates active workspace existence via `WorkspaceDAO`.
  - Audits PRoot rootfs state (`WorkspaceShellStatus.READY`).
  - Verifies Python 3 runtime via `WorkspaceRepository.isPythonInstalled()`.
- **One-Tap Automated Installation**:
  - If Rootfs or Python is missing, displays an inline setup card.
  - Tapping *"Install Environment & Python"* triggers `WorkspaceEnvironmentManager.installRootfs(..., installPythonAfter = true)` using the verified Ubuntu 24.04 arm64 rootfs and `PYTHON_BOOTSTRAP_COMMAND` (`apt-get install -y python3 python3-pip`).
  - Tracks live progress with `LinearProgressIndicator` bound to `WorkspaceEnvironmentTask`.

### 3. Plugin Management & Storage (`/workspace/plugins/`)
- Plugins reside in `/workspace/plugins/` (`filesDir/workspaces/<workspace.root>/files/plugins/`).
- Auto-generates `starter_extension.py` with templates for:
  - Header metadata parsing (`# Name:`, `# Description:`, `# Version:`, `# Hooks:`).
  - Data hooks: `@hook.before_prompt`, `@hook.after_reply`.
  - UI hooks: `@hook.typing_animation`, `@hook.custom_emojis`, `@hook.slash_command`.
- Built-in In-App Code Editor: Read and write `.py` scripts directly in a dialog with monospace styling without external editors.
- Individual Enable/Disable toggle switches persisted across sessions.

---

## 14. Architecture: Persistent Python Server Foreground Service & Agent Python/MCP Control Tools

### 1. Persistent Foreground Service Architecture (`PythonServerService.kt`)
- **Android LMK Immunity**: When a background Python daemon or server (e.g., FastMCP, Flask, HTTP) is started, `PythonServerService` promotes LastChat to an active Android Foreground Service (`specialUse`).
- **Persistent Notification (`PYTHON_SERVER_NOTIFICATION_CHANNEL_ID`)**:
  - Displays ongoing notification: *"Python Server Running: <name> (port <port>) • PRoot Sandboxed"*.
  - Features an inline action button `"Stop"` allowing direct termination from the notification shade.
  - Automatically acquires `WifiManager.WifiLock` (`WIFI_MODE_FULL_HIGH_PERF`) to prevent Android OS from putting network sockets to sleep.
  - Automatically tears down and removes the notification when all running servers terminate.

### 2. Running Python Servers Dashboard (`SettingMcpPage.kt`)
- Live reactive card in the **Python Extensions** tab:
  - Displays each running server with a green status indicator, process name, and execution command.
  - Port badge pill (`:8000`).
  - Uptime counter in seconds.
  - **"Add to MCP" Action**: Automatically adds the local loopback server (`http://127.0.0.1:<port>/sse`) directly into LastChat's `SettingsStore.mcpServers` with one tap.
  - **"Stop" Action**: Stops the server and frees the port.

### 3. Agent Tool Capabilities (`WorkspaceTools.kt`, `ChatService.kt`)
The AI assistant in LastChat now has 5 specialized tools for complete autonomous control of the Python runtime:
1. `python_server_start`: Starts a background Python server/daemon, attaches log output, and triggers `PythonServerService`.
2. `python_server_stop`: Stops an active server by ID, port, or process name.
3. `python_server_list`: Returns all active background servers, ports, uptimes, and log paths.
4. `mcp_add_local_connection`: Registers a local MCP connection in app settings, immediately exposing its tools to the assistant.
5. `python_extension_manage`: Lists, enables, disables, reads, or writes Python extensions directly in `/workspace/plugins/`.

---

## 15. Architecture: Story Studio Engine, Assistant Director Chat, Memory Bridge & Auto-Healing JSON

### 1. Stack-Based Auto-Healing JSON Parser (`Json.kt` & `MemorySummaryModels.kt`)
- **The Problem:** When LLMs reach output token limits or emit long structured JSON (e.g. Story Bible characters, beats, or memory summary sections), outputs get severed mid-string or mid-array. Standard `JSONObject` and KotlinX serializers abort with `Unterminated array at character X` or `Unexpected end of input`.
- **The Solution:** A universal stack-based repair engine in `me.rerere.rikkahub.utils.extractJsonPayload`:
  - Strips thinking/reasoning blocks (`<think>...</think>`).
  - Unwraps markdown code fences (````json { ... } ````).
  - Escapes literal unescaped newlines/tabs inside string literals.
  - Automatically heals severed outputs: closes unterminated strings, cleans trailing commas or dangling colons, and pops open arrays/objects from a tracking stack in reverse order to produce valid, parsable JSON.
  - Unified across Story Studio, Voice Notes analysis, and the Assistant Memory Summary engine.

### 2. Voice Memos Scoped Storage EPERM Extermination (`VoiceMemoRepository.kt`)
- **Android Scoped Storage Lockdown:** On Android 11+ / 13, writing non-media files (`.json`) into public media folders (`/sdcard/Recordings/LastChat/`) triggers `open failed: EPERM (Operation not permitted)`.
- **Architectural Solution:**
  - Authoritative metadata (`$id.json`) is written exclusively to sandboxed app private storage (`context.filesDir/voice_memos_meta/`), making permission failure physically impossible.
  - Added `READ_MEDIA_AUDIO` and `MANAGE_EXTERNAL_STORAGE` (`tools:ignore="ScopedStorage"`) to `AndroidManifest.xml`.
  - Added best-effort legacy mirroring to public storage wrapped in `runCatching` so public files are maintained when permissions allow, but never crash the app.

### 3. STT Pooled Key & Keystore Secret Hydration (`STT.kt`, `OpenAICompatibleASRController.kt`)
- **Root Cause of STT 401:** Speech-to-text controllers accessed raw `provider.apiKey` without resolving pooled keys or decrypting secrets from `SecretKeyManager`. When providers used key pools or encrypted keystores, an empty `Authorization: Bearer ` header was sent, triggering HTTP 401.
- **The Fix:**
  - `rememberCustomSttState` in `STT.kt` now calls `secretKeyManager.populateProviderSecrets(rawProvider)`.
  - Controllers fall back to `provider.apiKeyPool.firstOrNull { it.enabled && it.key.isNotBlank() }?.key`.

### 4. Dynamic Studio Hub & Story Library (`StudioPage.kt`, `StoryStudioPage.kt`)
- Replaced all hardcoded placeholder data ("The Neon Syndicate", "Cyberpunk Story Opening") with reactive `StateFlow` bindings from `StoryStudioRepository` and `VoiceMemoRepository`.
- **Live Generation Indicator:** Studio Hub features an animated pulsing status badge (*"Generating..."*) when a background story beat is running, with real-time progress fraction and a direct "View Story" jump action.
- **Creations Library:** Story Studio provides a clean top-level library view showing all persistent stories, word counts, and status pills, with single-tap entry to continue writing or editing.

### 5. Assistant Director Chat with Live Memory Injection (`StoryStudioRepository.kt`, `StoryStudioPage.kt`)
- **Tab 3: Director Chat:** Direct co-writing chatroom embedded inside the story workspace.
- Seamlessly resolves the active assistant (e.g. Velvet) and injects their system prompt along with their real-time memories from `MemoryRepository`.
- **Live Story Bible Sync:** If the user asks the assistant to revise lore, add characters, or steer beats, the assistant can emit an ````updated_bible { ... } ```` block. The repository parses and updates the live Story Bible in real-time.

### 6. Interactive Generation Lifecycle & Cancellation
- Story generation and Bible drafting feature cancellation buttons (`Icons.Rounded.Stop`) that cancel the active coroutine `Job` and gracefully roll back the beat status to `Queued` or `Paused`.

---

## 16. Architecture: Stream Delta Spacing Fix, Copy Everywhere, Voice Memo Refinement & Unified Library (`Screen.Library`)

### 1. The Stream Delta Spacing Incident & Post-Mortem (`StoryStudioRepository.kt`)
- **Symptom:** Words were concatenated without spaces in Story Studio beat generation and Director Chat (e.g. `stormhittheSunnylikea debtcollectorwith agrudge`, `Honestly?Halfofit'shotandhalfof it'sfightingitself`, `supposeto??babythatsentencecameoutthewombpremature`).
- **Root Cause Analysis:**
  - `toContentText()` on `UIMessage` executes:
    ```kotlin
    return text.replace(Regex("<think(?:ing)?>([\\s\\S]*?)(?:</think(?:ing)?>|$)"), "").trim()
    ```
  - While `.trim()` is appropriate for a finalized, completed message, calling it on **individual streaming chunk deltas** (where tokens are emitted as `" the"`, `" and"`, `" to"`, `" was"`, `" from"`, `" a"`, `" of"`) amputates the leading whitespace from every single token.
  - When concatenated, `"quite"` + `" dried"` became `"quitedried"`, `"what"` + `" are"` + `" you"` became `"whatareyou"`.
- **Permanent Architectural Resolution:**
  - Created `toStreamDeltaText()` extension:
    ```kotlin
    private fun UIMessage.toStreamDeltaText(): String {
        return parts.filterIsInstance<UIMessagePart.Text>()
            .joinToString("") { it.text }
    }
    ```
  - Directly extracts raw text parts joined by `""` without calling `.trim()`. All token-level leading/trailing whitespace, tabs, and newlines are preserved verbatim.

### 2. Voice Memos Workflow Refinement (`VoiceMemosPage.kt`)
- Removed the redundant "Story Studio" export chip.
- Added "Copy Memo" quick-action chip to copy title, summary, key takeaways, action items, and full transcript in one tap.
- Added dedicated copy icon buttons to the Executive Summary & Bullets card and the Transcript card.
- Wrapped transcript and summary texts in `SelectionContainer` for native touch cursor selection and copying.

### 3. Copy Everywhere Engine (Story Studio & Memory Summary)
- **Story Studio Manuscript:**
  - Added "Copy Manuscript" action in the story header to copy all completed beats formatted as a clean markdown manuscript.
  - Added individual per-beat copy buttons next to beat header pills (`Beat X: Title`).
  - Wrapped manuscript prose in `SelectionContainer`.
- **Story Bible & Beats Outline:**
  - Added "Copy Story Bible" action button copying the entire Bible (premise, characters, world rules, beat outlines) as structured markdown.
  - Wrapped in `SelectionContainer`.
- **Director Chat:**
  - Added per-message copy buttons in bubble headers for both user and assistant co-writers.
  - Wrapped chat bubbles in `SelectionContainer`.
- **Memory Summary (`MemorySummaryPage.kt`):**
  - Added TopAppBar action to copy the entire memory summary markdown.
  - Added per-section copy buttons in `MemorySummarySectionView` headers.
  - Wrapped section text in `SelectionContainer`.

### 4. Unified Library Architecture (`Screen.Library`, `LibraryPage.kt`)
- **Unified Catalog:** Accessible directly from Main Settings (**Settings $\rightarrow$ Library**) and Studio Hub (**Studio $\rightarrow$ Creations Library**).
- **Consolidated Categories:**
  1. `Photos & Art`: Generated images from `GenMediaDAO` / `GenMediaRepository` + uploaded images.
  2. `In-World Artifacts`: HTML in-world visuals from `ArtifactStorageManager`.
  3. `Stories`: Novel manuscripts and Story Bibles from `StoryStudioRepository`.
  4. `Recordings`: Voice memos, transcripts, and audio playback from `VoiceMemoRepository`.
  5. `Summaries`: Assistant memory summaries from `MemorySummaryDao`.
  6. `Uploads & Files`: General files, videos, documents from `AppStorageRepository`.
- **Unified Actions:**
  - Global search bar filtering across titles, prompts, subtitles, and transcripts.
  - Category filter chips with dynamic count badges.
  - Built-in visual inspection dialogs: `ImagePreviewDialog`, `ArtifactZoomDialog`, full-screen story reader dialog, voice memo player with audio playback, and memory summary markdown reader.
  - Direct navigation jump to host workspaces (`StoryStudio(storyId)`, `VoiceMemos`, `MemorySummary`, `ImageGen`).
  - Safe, permanent deletion dialog with synchronized database and filesystem cleanup.

---

## 17. Architecture: 3D Interactive Media Recommendation Decks, TMDB v4 Integration & Plugins Hub Redesign

### 1. Plugins Hub Transformation (`SettingMcpPage.kt`)
- Replaced cramped horizontal `SecondaryTabRow` tabs with a clean, modern **Plugins Hub** navigation view.
- 3 categorized settings cards:
  1. **MCP Tools**: Model Context Protocol servers, tools, and local loopback daemons (`selectedMainTab = 0`).
  2. **Python Extensions**: PRoot Python client scripts, UI hooks, and background daemons (`selectedMainTab = 1`).
  3. **Movies & TV Shows (TMDB)**: TMDB v4 account sync, watchlists, and 3D recommendation decks (`Screen.SettingTmdb`).
- Sub-pages feature dedicated OneUITopAppBar titles with back navigation returning directly to the Plugins Hub.
- The floating action button (`+`) now strictly renders on relevant sub-pages, eliminating FAB action ambiguity.

### 2. Elimination of Python Extension 3-Second Cold Check Lag (`PythonPluginManager.kt`, `SettingMcpPage.kt`)
- **Root Cause:** On page entry, `PythonEnvStatus` initialized with `isPythonInstalled = false`, triggering a synchronous-style 3.5-second PRoot fork-exec running `command -v python3 && python3 -m pip --version`. While executing, the UI fell through to display the disruptive "Python 3 Runtime Required" setup card before abruptly flashing to "Python 3 Active".
- **Permanent Architectural Resolution:**
  - Added in-memory concurrent caching (`pythonInstalledCache`) in `PythonPluginManager`. Once Python installation is confirmed for a workspace root, subsequent environment checks return `true` immediately in 0ms.
  - Added `isInitialCheckDone: Boolean` flag in `PythonEnvStatus`.
  - In `SettingMcpPage.kt`, suppressed the setup card during initial evaluation (`status.isInitialCheckDone && !status.isPythonInstalled`), eliminating UI flashing.

### 3. Chat Tools Bottom Sheet Unification (`MinimalChatInput.kt`)
- **Visual Harmonization:**
  - Stripped bulky multi-line supporting paragraphs from In-World Visual Artifacts quick toggle.
  - Rebuilt In-World Visual Artifacts to match the sleek single-line design of `SearchToggleItem` (`padding(horizontal = 16.dp, vertical = 12.dp)`).
  - Added settings gear icon button (`Icons.Rounded.Settings`) navigating directly to `Screen.SettingArtifacts`.
  - Added a matching quick-toggle row for **Movies & TV Shows** with direct settings navigation to `Screen.SettingTmdb`.

### 4. 100% Native Jetpack Compose Media Showcase & Recommender (`MediaDeckArtifact.kt`, `Markdown.kt`)
- Dedicated markdown fence tags: ````media_deck````, ````showcase````, ````movie_deck````.
- **Permanent Elimination of WebView / HTML Slop:**
  - **The Problem:** The initial WebView-based 3D Cover Flow approach placed a Chromium instance inside Compose's chat `LazyColumn`. This caused severe thread contention, memory bloat on 4GB RAM devices, chat scrolling lag, touch event conflicts, and height relayout flickering via JavaScript bridges. Furthermore, heavy CSS border radiuses (`16px-20px`) clipped title text and artwork on 2:3 posters, while artificial neon glows and 3D skewing felt foreign to the app's native Material 3 / OneUI design.
  - **The Native Solution:** Rebuilt `MediaDeckArtifact` as a **100% native Jetpack Compose** component.
    - Zero WebViews, zero HTML/CSS lag, zero thread contention, and zero memory leaks.
    - Standard 2:3 aspect-ratio posters (`aspectRatio(2f / 3f)`) with clean, subtle `RoundedCornerShape(8.dp)` preserving full poster artwork and title typography without clipping.
    - Fluid `HorizontalPager` carousel with hardware-accelerated 2D scaling (`graphicsLayer`) and centered active card.
    - Smooth touch swiping, navigation chevrons, and animated capsule dot indicators.
    - Tapping the center poster opens full-screen pinch-to-zoom inspection via `ImagePreviewDialog`.
    - Live TMDB Watchlist toggle powered directly by native `TmdbService` (`koinInject<TmdbService>()`) with haptic feedback and toast feedback.
    - Velvet's commentary / take rendered in a quiet, high-contrast quote card with `SelectionContainer` for native touch selection and copying.

### 5. TMDB Service, Direct Login & Clean Local AI Tools (`TmdbService.kt`, `LocalTools.kt`, `ChatService.kt`)
- Added `TmdbSetting` to `Settings` (`PreferencesModels.kt`) tracking user access tokens, session IDs, account IDs, poster/backdrop resolutions, adult content preferences, and context sync toggles.
- **Direct In-App Credential Login:**
  - Implemented `loginWithCredentials(username, password)` in `TmdbService.kt` (`SettingTmdbPage.kt`).
  - Native in-app username/password dialog: requests token (`/3/authentication/token/new`), validates credentials (`/3/authentication/token/validate_with_login`), creates session (`/3/authentication/session/new`), and auto-populates account ID, username, avatar, and adult content flags (`/3/account`) into DataStore without browser redirects or manual token copying.
- **Clean Media Tools (`LocalToolOption.Tmdb`):**
  1. `search_media(query, type)`: Search movies, TV series, anime, people.
  2. `get_media_info(id, type)`: Deep show metadata, cast, synopsis, episode counts.
  3. `get_media_art(id, type)`: High-resolution posters, 16:9 cinematic backdrops, and stills.
  4. `get_media_recommendations(id, type)`: Algorithmic recommendations based on title IDs.
  5. `manage_watchlist(action, id, type)`: Read user's real TMDB watchlist or add/remove titles.
  *(Transparent legacy `tmdb_*` aliases maintained under `withAlias` for backwards compatibility).*
- **Tolerant Parameter Parsing:**
  - Parameters accept numeric IDs (`id`, `media_id`, `tmdb_id`) as either int or string.
  - Queries accept `query`, `title`, `name`, or `search`.
  - Type defaults to `"tv"` for details/art and `"multi"` for search.
  - Action defaults to `"get"`.
- Auto-hydrates tools when `settings.tmdbSetting.enabled` is active, injecting media prompt guidelines in `GenerationHandler.kt`.

### 6. Floating Corner Menu & Touch Interactivity (`InWorldArtifact.kt`, `MediaDeckArtifact.kt`)
- Because 3D interactive artifacts and WebViews capture touch gestures (swipes, dragging, clicks), Android never passed long-presses to Compose, making the action menu unreachable.
- Pinned a sleek floating options menu button (`Icons.Rounded.MoreVert`) to the **top-right corner** of the artifact tile.
- Tapping the corner button opens the action sheet (*Inspect & Zoom*, *Copy Code*, *View Source*, *Save Image*), leaving the entire body free for 3D gestures.
- Updated `InWorldArtifactPrompt.kt` with explicit instructions on mobile responsiveness and touch target sizing.

### 7. Custom Smart Mic Profile Renaming (`SettingModelPage.kt`)
- Custom Smart Mic profiles now feature an editable **"Profile Name"** input field directly on their card in **Settings $\rightarrow$ Model $\rightarrow$ Smart Mic**.
- Dynamically updates profile labels across the UI and the chat composer long-press microphone slide sheet.

---

## 18. Architecture: Media Deck Polish, Initial Poster Zoom-Snap Fix, Auto-Ask Agent & TMDB Media Gallery Modal

### 1. Root Cause & Permanent Resolution of Initial Poster Zoom-Snap
- **The Problem:** When a media deck card loaded in the chat stream or entered the viewport, posters initially appeared zoomed in or stretched, then after 1–2 seconds abruptly jumped/zoomed out into their settled positions.
- **Root Causes Discovered:**
  1. **Coil Placeholder Aspect Mismatch:** Fallback drawables `R.drawable.placeholder` and `placeholder_dark` were $1024 \times 1024$ squares ($1:1$). When loading a $2:3$ theatrical poster, Coil's `crossfade(true)` blended between a square bitmap and a rectangular bitmap, creating an aggressive scale/zoom distortion while the image decoded.
  2. **`BoxWithConstraints` Frame 0 Jitter:** `posterHeight` was dynamically calculated inside `BoxWithConstraints` using `val isTablet = maxWidth >= 480.dp`. When items are first measured inside `LazyColumn`, `maxWidth` frequently measured with narrow/default bounds on frame 0 before re-measuring to the tablet's full $640\text{ dp}$ width on frame 1, triggering a sudden layout jump from $195\text{ dp} \rightarrow 230\text{ dp}$.
  3. **`AnimatedContent` SizeTransform Morphing:** `AnimatedContent(targetState = hasEnd)` used default size transitions that interpolated container height and scaled child surfaces.
- **The Permanent Fix:**
  - Replaced `maxWidth >= 480.dp` with window configuration: `val isTablet = LocalConfiguration.current.screenWidthDp >= 480`, guaranteeing 100% stable dimensions on frame 0.
  - Removed the $1:1$ square drawable placeholder from `ImageRequest.Builder`. The card container now renders its own native high-contrast `surfaceContainerHighest` background with a clean 200ms alpha crossfade (`crossfade(200)`), completely eliminating aspect ratio stretching.
  - Constrained `AnimatedContent` transition to non-morphing bounds: `.using(SizeTransform(clip = false))`.

### 2. Auto-Ask Current Agent ("Tell me about this show")
- **High-Level Design:** Allows the user to click a single native button on the deck footer to automatically query the active conversational agent about the currently selected film or series without typing.
- **Implementation:**
  - Created `LocalChatSendMessage` composition local (`me.rerere.rikkahub.ui.context.LocalChatSendMessage.kt`):
    ```kotlin
    val LocalChatSendMessage = compositionLocalOf<(String) -> Unit> { {} }
    ```
  - In `ChatPage.kt`, bound `LocalChatSendMessage` directly to the active ViewModel:
    ```kotlin
    LocalChatSendMessage provides { prompt ->
        if (currentChatModel != null) {
            vm.handleMessageSend(listOf(me.rerere.ai.ui.UIMessagePart.Text(prompt)))
        } else {
            toaster.show("Please select a model first")
        }
    }
    ```
  - In `MediaDeckArtifact.kt`, added a dedicated action button (`Icons.Rounded.AutoAwesome`) on the deck footer. Tapping it fires haptic feedback and sends `"Tell me about this show: <Title>"` directly to the active model.

### 3. TMDB Media Gallery Modal Sheet (`MediaDeckArtifact.kt`, `TmdbService.kt`)
- **High-Level Design:** Clicking the new gallery icon (`Icons.Rounded.Collections`) opens an interactive modal bottom sheet displaying all official theatrical posters and widescreen backdrops for the active title.
- **Backend & Network Upgrades:**
  - In `TmdbService.kt`, increased `getImages` retrieval limit from `take(8)` to `take(30)` for both posters and backdrops.
- **Modal Architecture:**
  - Rendered via `ModalBottomSheet` with maximum height capped at `85%` screen height (`heightIn(max = sheetMaxHeight)`).
  - **Top Tabs:** Native `SecondaryTabRow` with two tabs: **Posters (N)** and **Backdrops (N)**.
  - **Swipeable Content:** Nested `HorizontalPager(state = galleryPagerState)` allowing fluid horizontal swiping between the Posters grid and Backdrops grid.
  - **Adaptive Grids:**
    - Posters Tab: 3-column / adaptive $2:3$ grid (`GridCells.Adaptive(105.dp)`).
    - Backdrops Tab: 2-column / adaptive $16:9$ cinematic grid (`GridCells.Adaptive(180.dp)`).
  - **One-Tap Zoom & Download:** Tapping any poster or backdrop in the gallery opens it directly in `ImagePreviewDialog`, allowing smooth pinch-to-zoom, panning, and native one-tap saving to `/sdcard/Download/`.

---

## 19. Architecture: Per-Assistant Media Watchlist & Library, Title Detail Tracker, Custom Instructions & Unified Extensions

### 1. Per-Assistant Media Watchlist & Library (`AssistantMediaPage.kt`, `AssistantMediaRepository.kt`)
- **Companion-Scoped Isolation:** Media tastes and watch history are strictly isolated per-assistant. Storage is kept in sandboxed JSON storage at `context.filesDir/assistant_media/<assistantId>.json` using concurrent mutex locking and reactive `StateFlow` caching, preventing Room migration fragility.
- **Entry Point:** Nested directly inside **Assistant Settings $\rightarrow$ Memory $\rightarrow$ Media & Watchlist** with a dedicated hero card displaying real-time watching and planned counts.
- **Library Grid:**
  - Standard OneUI top bar with search/add actions and back navigation.
  - Category filter tabs: **All**, **Watching**, **Plan to Watch**, **Watched**, **On Hold**, and **Dropped** with dynamic count pills.
  - Adaptive 3-column tablet poster grid (`GridCells.Adaptive(110.dp)`) with 2:3 aspect ratio cards, title, release year, and top-corner live episode badge (`S1 E4`) for in-progress titles.
  - In-app TMDB search dialog allowing instant lookup and one-tap addition of series and films.

### 2. Title Detail, Season Browser, Episode Checkoff & Recommendations (`AssistantMediaDetailPage.kt`, `TmdbService.kt`)
- **Cinematic Header:** 16:9 widescreen backdrop with bottom alpha gradient scrim blending seamlessly into the native surface.
- **Hero Card:** Floating 2:3 poster, bold title, italicized tagline, TMDB vote rating badge (`Icons.Rounded.Star`), release year, and season count.
- **"Pick the appropriate category" Modal:** One-tap status picker dialog (Watching, Plan to Watch, Watched, On Hold, Dropped) with haptics and instant local persistence.
- **Season Browser & Episode Tracker:**
  - Horizontal season chips (`Season 1`, `Season 2`, etc.).
  - Header action: *"Mark Season Watched / Unwatched"*.
  - Episode cards detailing episode numbers, titles, air dates, synopses, and one-tap watched toggle checkmarks (`Icons.Rounded.CheckCircle` vs `Icons.Rounded.RadioButtonUnchecked`).
- **Recommendations Carousel:** TMDB algorithmic recommendations carousel rendered at the footer for effortless discovery.

### 3. Custom Instructions System (`SettingInstructionsPage.kt`, `InstructionItem.kt`, `PreferencesStore.kt`, `SettingsMerge.kt`, `GenerationHandler.kt`)
- **3-Way Navigation Hub:** Added the 3rd tab to the bottom floating pill across `SettingSkillsPage`, `SettingLorebooksPage`, and `SettingInstructionsPage` (`Icons.Rounded.Category`, `Icons.Rounded.Book`, `Icons.AutoMirrored.Rounded.Assignment`).
- **Reorderable Instructions Shelf:**
  - Drag-and-drop reordering with `rememberAppReorderableLazyListState`, `AppReorderableItem`, and `DragIndicator`.
  - Instant on/off switches, physics swipe-to-delete with Undo toast, and add/edit modal sheet.
- **DataStore Persistence:** Follows the strict DataStore pipeline rule (`PreferencesModels.kt`, `PreferencesStore.kt`, `SettingsMerge.kt`) preventing state loss or snap-backs.
- **System Prompt Injection:** In `GenerationHandler.kt`, active instructions are appended in user-ordered sequence to the end of the system prompt as dedicated steering paragraphs.

### 4. Unified Extensions in Chat Sheet (`InputPickerSheets.kt`, `MinimalChatInput.kt`)
- **Decluttered Chat Menu:** Replaced scattered individual rows for Skills and Lorebooks with a single unified **Extensions** entry (`Icons.Rounded.Extension`).
- **Live Count Subtitle:** Summarizes active components (e.g., *"1 instructions • 2 skills • 1 lorebooks"*).
- **Interactive Multi-Tab Sheet:** Tapping opens `ExtensionsPickerSheet` with 3 tabs (Instructions, Skills, Lorebooks) for rapid per-chat toggling and direct shortcut to settings management.

---

## 20. Architecture: Hierarchical Pointer Memory System, Citation Receipts, Live Activity Inspector & Post-Mortem

### 1. Pointer Citation Schema & Interactive Material 3 Chips
- **Citation Syntax:** Summary text citations are strictly formatted as `[#123]`.
- **Hydration & Provenance (`MemoryPointerParser.kt`, `MemoryPointerText.kt`):**
  - Synthesized summary JSON contains `citedMemoryIds` lists and embedded `[#ID]` tokens.
  - Citations are hydrated against the local SQLite database (`AppDatabase` / `MemoryDAO`).
  - Valid citations render inline as clickable Material 3 tonal chips (`Surface` with `primaryContainer`).
  - Missing or deleted citation references are styled with strikethrough text and an alert badge, alerting the user to orphaned provenance.
  - Text selection and copying via `stripPointers` strips brackets and raw ID tags, guaranteeing clean text for clipboard sharing.

### 2. Memory Receipt Bottom Sheet (`MemoryReceiptBottomSheet.kt`)
- **Inspection Modal:** Clicking any inline citation chip or citation sources row opens a dedicated modal bottom sheet displaying:
  - Exact SQLite Memory ID, creation timestamp, and raw text.
  - One-tap copy to clipboard.
  - Inline editing of the underlying raw memory entity with immediate DB persistence.
  - Safe deletion with confirmation dialog.
  - **Orphan Auto-Purge (`removeStaleCitation`):** If a cited memory was deleted or is missing, a "Remove Stale Citation" action surgically cleanses the reference from the summary document and recalculates token counts.

### 3. Section-Based Memory Hierarchy & 9 Rich Icons (`SectionIconBox`, `MemorySummaryPage.kt`)
- Memory summaries are organized into logical sections (`MemorySummarySection`) with distinct title, content, icon, and cited IDs.
- **Icon Specifications:** Strictly mapped across 9 rich icons:
  - `heart` -> `Icons.Rounded.Favorite`
  - `star` -> `Icons.Rounded.Star`
  - `code` -> `Icons.Rounded.Code`
  - `target` -> `Icons.Rounded.TrackChanges`
  - `devices` -> `Icons.Rounded.Devices`
  - `sparkles` -> `Icons.Rounded.AutoAwesome`
  - `profile` -> `Icons.Rounded.Person`
  - `book` -> `Icons.Rounded.MenuBook`
  - `music` -> `Icons.Rounded.MusicNote`
- Rendered via `SectionIconBox` with dedicated container background colors and tonal tinting.

### 4. Metadata Header & Last Upgraded Tracking
- `MemorySummaryUiState` exposes `lastSyncedAt`, `lastManualEditAt`, `revision`, and `tokenCount`.
- Rendered as a prominent header pill above the section cards: `"Updated <relativeTime> • Rev ${revision} • ~${tokenCount} tokens"`.

### 5. Section-Level Agent Retrieval Tool (`GenerationHandler.kt`)
- Updated `manage_memory_summary` tool with fine-grained queries:
  - `action = "read"` with optional `section_title`: returns only the targeted section, saving LLM context tokens.
  - `action = "list_sections"`: returns a lightweight table of contents with section titles, icons, and citation counts without full content payloads.
  - Direct mutations: `update_section`, `add_section`, `delete_section`, and `replace_summary`.

### 6. Live Agent Reasoning Inspector & Error Handling (`AssistantDetailVM.kt`, `MemorySummaryPage.kt`)
- **Reactive Agent State:** ViewModel tracks `MemorySummaryAgentState(isWorking, stage, reasoning, liveDelta, answer, error)`.
- **Agent Activity Banner Card:** Displayed at the top of `MemorySummaryPage` whenever the agent is working, errored, or produced an answer.
- **Memory Agent Activity Sheet:** Accessible via the top bar brain icon (`Icons.Rounded.Psychology`) or banner button. Shows live thinking/reasoning stream tokens, live delta output, and full error details with a "Retry Operation" button.

### 7. Critical Incident Post-Mortem & Hard-Won Lessons
1. **Model & Keyed Provider Resolution Trap:**
   - *Bug:* Resolving candidate models solely from the catalog picked models whose provider had no active API key configured, causing immediate crash.
   - *Rule:* Iterate candidates, skip disabled providers (`!rawProv.enabled`), and verify real credentials **after** `secretKeyManager.populateProviderSecrets(rawProv)`. There is no `hasKey()` helper in this fork: check `apiKey.isNotBlank() || resolvedApiKeyPool.any { it.value.isNotBlank() } || apiKeyPool.any { it.enabled && it.key.isNotBlank() }`, plus `subscriptionAccount != null` for OpenAI subscription accounts, `privateKey/serviceAccountEmail/projectId` for Google Vertex, and loopback base URLs for local OpenAI-compatible servers. Fall back to any enabled, keyed provider.
2. **Streaming Thinking / Reasoning Collisions:**
   - *Bug:* Thinking models (DeepSeek R1, Gemini Flash Thinking, Claude) stream reasoning chunks as `UIMessagePart.Thinking` and `UIMessagePart.Reasoning`. Filtering solely for `UIMessagePart.Text` caused empty text buffers or broken JSON parsing.
   - *Rule:* Accumulate reasoning parts separately and dispatch via `onProgress` callbacks.
3. **Multi-Tier Fallback Serialization Engine:**
   - *Bug:* Asking questions in the Memory Ask Bar caused models to emit conversational text rather than `MemorySectionPatch` JSON, throwing unhandled `SerializationException`.
   - *Rule:* Use multi-tier parsing: Patch JSON -> Full Summary JSON -> Markdown Codec -> Conversational Direct Text.
4. **Leading Whitespace Trimming Rule:**
   - *Rule:* Never call `.trim()` on streaming token chunks; words will weld together.
5. **Optimistic Revision Locking & Mutex Concurrency:**
   - *Rule:* Every summary mutation must lock the assistant mutex (`mutexFor(assistantId).withLock`) and execute inside `database.withTransaction` calling `commitSummaryLocked` with expected revision checking.






---

## 21. Architecture: Memory Summary Recovery Pass — Parser Hardening, Auto-Sync Wiring & Compose 1.9 Selection Toolbar Migration

**Commit:** `bfdf322e` on `feat/memory-summary` (12 files, +1584/−296). Fixes the "Overview card full of raw JSON" regression, the dead Dive Deeper section, the `[#ID]` chip clutter, the missing custom selection toolbar on Compose BOM `2025.11.00`, and four separate reasons the automatic summary cadence never fired.

### 1. Raw-JSON-in-Overview Corruption (`MemorySummaryModels.kt`, `MemorySummaryService.kt`)
- **Root cause chain:** `DiveDeeperAction` required `title` with no default while `buildFullSynthesisPrompt()` told the model to emit only `{prompt, context}`. Every synthesis that obeyed the prompt threw `MissingFieldException`, `parseSummaryJson()` swallowed it, and the fallback `MemorySummaryMarkdownCodec.decodeSectionsFromMarkdown(raw, ...)` wrapped the entire JSON blob inside one section titled `"Overview"` with icon `"star"`. That corrupt payload was then committed to Room.
- **Schema tolerance:** `DiveDeeperAction` now defaults every field (`icon = "sparkles"`, `title/subtitle/context/prompt = ""`) and exposes `displayTitle()` / `displaySubtitle()`. `parseDiveDeeperActions()` resolves `title -> context -> prompt.take(60)` and keeps `context` as a subtitle fallback, so prompt-only, context-only and title-only shapes all survive.
- **Prompt alignment:** the synthesis prompt's `dive_deeper` example now emits `icon`, `title`, `subtitle` **and** `prompt`, matching the model and `buildFullSummarizerUserPrompt`.
- **Lenient-first parsing:** new `parseMemorySummaryFromJsonObject(JsonObject)` extracts `sections` through `parseSectionFromElement()` and `dive_deeper` through `parseDiveDeeperActions()`. `parseMemorySummaryJson()` tries it **before** `decodeFromString<MemorySummaryData>`, then refuses the markdown fallback entirely when `looksLikeRawJson(raw)` is true.
- **`parseSectionFromElement()` hardening:** `content` may now be a `JsonPrimitive` **or** a `JsonArray` of bullet strings (joined into `- ` lines). This is what makes the lenient path win on real model drift instead of silently dropping sections.
- **`looksLikeRawJson()` hardening:** strips `<think>` blocks and ```json fences before testing, and also detects a `"sections"` + `"content"` payload that does **not** start with `{`.
- **Auto-heal on read:** `sanitizeMemorySummaryData()` detects `sections.size == 1 && looksLikeRawJson(sections[0].content)` and recursively re-parses that content into a full `MemorySummaryData`, then re-hydrates provenance. `MemorySummaryService.decodeSummaryEntity()` runs the lenient parse **first**, then strict decode + sanitize, then markdown; `parseSummaryJson()` throws a descriptive `IllegalStateException` (surfaced by the error banner) instead of ever writing corruption to Room.

### 2. Automatic Summary System — Four Independent Breakages
1. **`MemorySummaryScheduler.syncCadenceSchedule()` had zero callers.** Now `AssistantDetailVM` takes a `MemorySummaryScheduler` constructor param (wired in `ViewModelModule.kt`) and calls it from `update(assistant)` whenever `enableMemory`, `enableMemorySummary` or `memorySummaryCadence` changed. New `updateSummaryCadence(cadence)` helper lets the Summary page change cadence directly.
2. **Startup reconciliation.** `LastChatApp.onCreate()` calls `syncCadenceSchedule()` for every assistant after settings init, so schedules survive app updates, imports and re-installs.
3. **Koin lazily created `MemorySummaryService`**, so `memoryRepo.onMemoryChange` stayed `null` (and every memory mutation was dropped) until the user happened to open the Memory Summary page. Fixed with `single(createdAtStart = true)` in `RepositoryModule.kt`.
4. **`resolveModelAndProvider()` returned disabled/unkeyed providers.** It now skips `!rawProv.enabled`, calls `hasValidCredentials()` on the populated provider (OpenAI/Google/Claude key or pool, OpenAI subscription account, Vertex service-account fields, loopback base URLs), prefers a `CHAT` model when scanning provider fallbacks, and returns `null` rather than handing back an unusable provider.

### 3. `runBackgroundConsolidation()` & Worker Preconditions
- Incremental mode: strict `parsePatchJson()` -> `SummaryPatchEngine.applyPatch()` first; on failure, `parseAskOrUpdateResponse(rawPatch, existingData)?.first` **only when the payload looks like JSON** (conversational fallbacks are never allowed to overwrite a summary); final fallback is `parseSummaryJson()` (full summary returned instead of a patch). Non-JSON garbage now throws inside `parseSummaryJson` and the worker retries cleanly instead of committing an empty document.
- `MemorySummaryWorker`: periodic runs used to bail out whenever `summaryEntity == null`. Now a missing summary is allowed to generate a **baseline** as long as `memoryDAO.getMemoriesByAssistant()` is non-empty; the dirty/new-memory short-circuit only applies when a summary already exists.
- `MemorySummaryScheduler`: `WorkManager` is now resolved lazily through `workManagerOrNull()` (`LastChatWorkManager.kt`) because Koin's `createdAtStart` graph construction can run before WorkManager is initialized; `IMMEDIATE` cancels the stale debounce job, `DEBOUNCE_10M` cancels the stale immediate job, and `syncCadenceSchedule()` now cancels **both** one-time jobs when switching to `HOURLY`/`DAILY`.

### 4. Compose Foundation 1.9+ Selection Toolbar (`MemorySelectionToolbar.kt`)
On `composeBom = "2025.11.00"` (foundation 1.9.x) `SelectionContainer` reads **`LocalClipboard`** (not `LocalClipboardManager`) and renders its menu through **`LocalTextContextMenuToolbarProvider`** (not `LocalTextToolbar`). The old overrides were therefore bypassed, which is why "Ask Agent / Inspect Source / Copy" never appeared.
- **New primary path:**
  - `InterceptingClipboard : Clipboard` wraps the platform clipboard, reads `ClipEntry.clipData.getItemAt(0).text` in `setClipEntry()`, and either diverts the text to a capture callback (`captureNext`) or rewrites it pointer-free (`sanitizeNextToSystemClipboard`).
  - `MemorySelectionContextMenuProvider : TextContextMenuProvider` starts its own `ActionMode` from `MaterialTheme`-independent view context and is installed via `LocalTextContextMenuToolbarProvider`. It reads `dataProvider.data().components`, maps `TextContextMenuKeys.CopyKey` / `SelectAllKey`, injects `Ask Agent` + `Inspect Source` (+ clean `Copy`), forwards unknown components as extra menu rows, positions itself with `dataProvider.contentBounds(coords) + coords.positionInRoot()`, and completes a `CompletableDeferred` when the session closes.
  - `Modifier.memorySelectionContextMenuComponents(hasSectionCitations)` registers the same two items through `appendTextContextMenuComponents { item(key = ...) }` so the entries also exist in the component list the provider reads.
- **Legacy path retained** (`LegacyInterceptingClipboardManager`, `LegacyMemorySelectionTextToolbar` against `LocalClipboardManager` / `LocalTextToolbar`) and both are provided together — the new one wins, the old one keeps older foundation flags working.
- **API gotchas burned in:**
  - `item(...)` is an **Android-only extension** in `androidx.compose.foundation.text.contextmenu.builder`; it needs `androidx.annotation.DrawableRes` icons or none.
  - `TextContextMenuItem.onClick` is declared with receiver `TextContextMenuSession`, so invoke it as `entry.onClick.invoke(session)` — `with(entry) { session.onClick() }` does **not** resolve.
  - `currentMode` bookkeeping must use `this.actionMode == it`-style identity checks, never a bare `==` between a nullable and a fresh assignment, otherwise `finish()` runs against a stale mode.
  - `showTextContextMenu` **suspends until closed**; always finish an `ActionMode` created off the main thread via `withContext(Dispatchers.Main.immediate)`.

### 5. Clean Lines + Tap-to-Reveal Reference Tray
- Section content keeps `[#ID]` pointers in Room and in `MemorySummarySection.content` (provenance, manual edit mode and agent tools untouched).
- `parseSummaryLines()` builds `SummaryBulletLine(index, rawLine, cleanText, pointerIds, isBullet)` per non-blank line: `extractIds` for `pointerIds`, `stripPointers` + `- ` / `* ` / `• ` prefix removal for `cleanText`.
- Rendering shows **only** clean text plus a 6dp tonal accent dot for bullets (tinted from the section icon at 0.7 alpha). The old overflowing bottom `Sources: #1 #2 …` row is gone.
- Tapping a line with pointers toggles `expandedLineKey = "<sectionKey>:<lineIndex>"` (held in `rememberSaveable` at page level so only one tray opens at a time) and animates a `surfaceContainerHigh` tray via `AnimatedVisibility(expandVertically() + fadeIn() / shrinkVertically() + fadeOut())` containing `References` + a `FlowRow` of `#ID` chips (valid = `secondaryContainer`, missing = `errorContainer` + strikethrough) + an `Ask` chip that quotes the clean line into the bottom bar.
- **Gesture discipline:** tap detection uses `Modifier.pointerInput(lineKey) { detectTapGestures(onTap = ...) }` on the line row **inside** `SelectionContainer` — never a `Surface(onClick)` — so long-press drag selection still escalates to the native handlers. Trays and headers are wrapped in `DisableSelection` so chips never get swallowed into a selection.

### 6. Restored Dive Deeper Flow
- `MemorySummaryPage` gained `onDiveDeeperClick: (DiveDeeperAction) -> Unit`; the stateful entry point calls `vm.switchToAssistant(assistantId)` then navigates to `Screen.Chat(id = UUID.randomUUID().toString(), text = prompt.base64Encode())`.
- `ChatPage` decodes route text with `base64Decode()` and applies it as a **draft** (`ChatInputDraft`), so the prompt lands in the composer and is **not** auto-sent. `prompt.base64Encode()` resolves to `me.rerere.rikkahub.utils.base64Encode` (kotlin.io.encoding `Base64`, no Android import needed).

### 7. Material 3 Expressive Redesign of `MemorySummaryPage.kt`
- Top bar: back / title, brain icon with working/error dot, edit, overflow (`Regenerate Summary`, `Sync Frequency...`, `Live Agent Stream`), slim `LinearProgressIndicator` while generating.
- **Editorial hero card:** 24dp `surfaceContainerLow` + 0.5dp `outlineVariant` border, `headlineSmall` bold title, `bodyMedium` subtitle, and a `FlowRow` of metadata pills (Updated relative time, `Rev N • ~N tokens`, and a tappable `Auto: …` pill).
- **`SyncCadencePickerSheet`:** `ModalBottomSheet` listing all five cadences with labels/descriptions and a selected check, calling `onUpdateCadence` -> `AssistantDetailVM.updateSummaryCadence` -> `syncCadenceSchedule()`.
- **Section cards:** 22dp `surfaceContainerLow` + 0.5dp border, 18dp padding, `SectionIconBox` (40dp / 12dp), `titleMedium SemiBold`, and a fact-count pill (`6 facts`) in `labelSmall`.
- **Dive Deeper cards:** 18dp surface, 36dp icon box, `titleSmall SemiBold` + 2-line preview, trailing `Icons.AutoMirrored.Rounded.ArrowForward`, spring press scale (`0.975f`, `DampingRatioMediumBouncy` / `StiffnessMedium`) + `HapticPattern.Pop`.
- **Ask bar:** floating 28dp pill (`surfaceContainerHigh`, 0.5dp border, shadow 4dp) with 1–5 line field and a 42dp `FilledIconButton`; the `LazyColumn` uses `bottom = 28.dp` content padding so the last card clears it.
- `LazyColumn` keys are index-qualified (`"${normalizedKey()}_$idx"`, `"dive_${idx}_${hash}"`) because two sections can legitimately normalize to the same key.

### 8. Testing & CI Notes
- New `MemorySummaryModelsTest` cases: `parseMemorySummaryJson_toleratesDiveDeeperWithoutTitle`, `sanitizeMemorySummaryData_autoHealsLegacyOverviewRawJson`, `parseMemorySummaryJson_neverDumpsMalformedRawJsonIntoOverviewSection`.
- `MemoryPointerParser.resolveIdsForSelection()` now strips `- `/`* ` prefixes and matches **per line**, so multi-line selections still resolve their backing receipt (`probe.length` threshold lowered to 2).
- `.github/workflows/build-debug.yml` is now `workflow_dispatch` **only** — pushing to `feat/memory-summary` no longer spawns an unminified debug build alongside the stable release (playbook §3).
- **Never verify locally:** `free -m` on the tablet sat around ~777MB available; `./gradlew :shared:jvmTest` or `:app:compileDebugKotlin` will trip LMK and kill the conversation process. Verification is the GitHub Actions run for the pushed SHA.

### 9. Follow-up hardening — `de88c9aa` (build-verified green)
- **Lenient patch decoding (`parseMemorySectionPatch()` in `MemorySummaryModels.kt`):** new lenient-first `MemorySectionPatch` parser that tolerates key aliases models actually emit — operation action via `action`/`op`/`type`, target via `target_section`/`target`/`title`/`section_title`, line edits via `find`/`match`/`old`/`target` and `replace`/`content`/`new`/`value`/`text`. It also accepts a flat section object at the operation root, `full_summary`/`fullSummary`, and infers the action (`patch_operations`, `full_rewrite`, `update_section`) when the model omits it. `MemorySummaryService.parsePatchJson()` and `askOrUpdate()` now call it before strict `decodeFromString`.
- **No raw JSON as a chat answer:** the conversational fallback in `askOrUpdate()` throws `"Failed to apply edit patch from model response."` when `looksLikeRawJson(answer)`, so a malformed patch surfaces as an error instead of being echoed into the Ask Bar answer.
- **Prompt ordering flipped:** `buildDeltaPrompt()` now asks for a `MemorySectionPatch` **first** (`patch_operations` with `line_edits`) and a full `MemorySummaryData` second — models follow slot order, and patch-first measurably reduces whole-document rewrites.
- **ActionMode teardown is cancellation-safe:** `MemorySelectionContextMenuProvider.showTextContextMenu()` closes its mode inside `NonCancellable` with an identity-checked `startedMode`, so cancelling the composition (navigating back mid-selection) can no longer leak a floating toolbar over the previous screen.
- **Cadence pill alignment:** the hero metadata `FlowRow` uses `itemVerticalAlignment = Alignment.CenterVertically` and wraps the tappable pill in `CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified)`; otherwise Material's 48dp minimum touch target makes the `Auto: …` pill taller than its sibling pills and breaks the row baseline.
- **Regression test:** `parseMemorySectionPatch_acceptsAliasKeysAndAppliesPatch` in `shared/src/commonTest/kotlin/me/rerere/rikkahub/data/memory/MemorySummaryModelsTest.kt` feeds the exact alias payload the model emitted — `{"action":"patch_operations","operations":[{"op":"delete_section","title":"..."},{"op":"update_section","title":"...","line_edits":[{"op":"replace","match":"...","content":"..."}]}]}` — through `parseMemorySectionPatch()` + `SummaryPatchEngine.applyPatch()`, asserting the section is deleted, the `match`/`content` edit lands, and untouched bullets keep their `[#ID]` pointers.
- **Verification receipt (2026-11-26):** `de88c9aa` ran green on both workflows — Build Stable Release APK run `45857731038`, Build Debug APK run `45857730809`. Zero local Gradle invocations; per §21.8 the tablet cannot compile, CI for the pushed SHA is the only proof.

---

## 22. Architecture: Ask LastChat Overhaul & Interactive Full Context Map

**Commit:** `c2ea5333` on `feat/memory-summary` (Build Stable Release APK run `46022856658`, completed success).

### 1. Mandatory Context Map Invariant (Critical Rule)
> **HARD RULE:** Every new feature or prompt injection that introduces content, instructions, tools, or memory into the model's context window MUST be registered in `PromptInjectionAccounting.kt`, tracked in `ContextUsageBreakdown`, and surfaced with its token share in the interactive Full Context Map (`ContextMapSheet.kt`). Zero silent leakage into `conversationTokens` is permitted.

### 2. Part 1 — Ask LastChat (Text Selection & Share Quick-Ask) Overhaul
1. **Live Thinking & Reasoning Trace Capture (`TextSelectionVM.kt`, `TextSelectionSheet.kt`):**
   - Captured both `UIMessagePart.Reasoning` and `UIMessagePart.Thinking` into `TextSelectionState.Result` with `reasoningStartedAtMs`, `reasoningFinishedAtMs`, `reasoningDurationMs`, `isReasoning`, and `isThinkingExpanded`.
   - Replaced static `"..."` in `TextSelectionSheet.kt` with an interactive `QuickAskThinkingCard` featuring Jakub Antalik's `ThinkingOrb` (animated particle orbits while reasoning, settled icon when complete), live elapsed seconds countdown (`Thinking… Xs` / `Thought for Xs`), faded single-line preview of the latest reasoning delta when collapsed, and smooth spring-eased expandable markdown trace.
2. **Dedicated Conversation Continuation Contract (`QuickAskSupport.kt`, `RouteActivity.kt`):**
   - Eliminated race conditions and chat appending on recent conversations (`conversationRepo.getRecentConversations`).
   - Prior to launching `RouteActivity`, `viewModel.persistAndPrepareChatContinuation()` constructs and persists a clean `Conversation` via `chatService.saveConversation(conversationId, conversation)` preserving the user prompt, attachments, `UIMessagePart.Reasoning`, `UIMessagePart.Text`, and a clean generated title (`ActionName: Text snippet`).
   - Launches `RouteActivity` with `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TOP or FLAG_ACTIVITY_SINGLE_TOP`, passing `EXTRA_CONVERSATION_ID` and `EXTRA_ASSISTANT_ID`. Handled in both `onCreate` and `onNewIntent` to select the character and navigate directly to `Screen.Chat`.
3. **Execution Isolation & Low-Latency Quick Ask (`QuickAskIsolationOptions`, `GenerationHandler.kt`):**
   - Quick Ask defaults to isolated mode (`enableMemoryRead = false`, `enableMemoryWrite = false`, `enableTools = false`, `enableExtraPromptInjections = false`, `inheritAssistantSystemPrompt = false`, `maxSteps = 1`).
   - When memory read is off, skips RAG embeddings and database loading entirely.
   - When tools are off, disables memory mutation tools (`create_memory`, `edit_memory`, `delete_memory`, `manage_memory_summary`, `manage_skills`), preventing accidental memory pollution from quick selections.
   - When prompt injections are off, strips global feature prompts (Artifacts, TMDB, Voice Memos, Instructions, Time Awareness, Learning Mode).
4. **Explicit Assistant Selection:**
   - Added `isTextSelectionFollowingActiveAssistant` and updated `SettingAndroidIntegrationPage.kt` so the selector shows `"Active (<AssistantName>)"` when `assistantId == null`, matching runtime fallback behavior 100%.
5. **Dynamic Presets & Full Preset CRUD:**
   - Dropped hardcoded 4-item `QuickAction` enum from the floating sheet; drove grid dynamically from `settings.textSelectionConfig.actions.filter { it.enabled }`.
   - Upgraded `SettingAndroidIntegrationPage.kt` with live `PreviewCard`, "Add Preset" button, `PhysicsSwipeToDelete` with Undo toast, reorder controls (`Move Up`/`Move Down`), icon picker (14 curated Material icons via `QuickAskIcons.kt`), prompt editor with `{{language}}` and `{{custom_prompt}}` chips, user input requirement switch (`isCustomPrompt`), continue-in-chat switch (`allowContinueInChat`), and per-preset Memory/Tools overrides (`Inherit`, `On`, `Off`).

### 3. Part 2 — Context Window Accuracy & Interactive Full Context Map
1. **Unified Prompt Accounting (`PromptInjectionAccounting.kt`):**
   - Extracted shared prompt measurement logic called from **both** `GenerationHandler.buildMessages(...)` and `ChatPage.rememberContextMeterUsage(...)` so pre-request estimates and post-request accounting agree without drift.
   - Fixed missing and leaking injections:
     - **Custom Instructions** (`customInstructionsTokens`, `ContextMapCategory.CUSTOM_INSTRUCTIONS`)
     - **Memory Summary Profile** (`memorySummaryTokens`, `ContextMapCategory.MEMORY_SUMMARY`)
     - **In-World Visual Artifacts** (`featurePromptsTokens`, `ContextMapCategory.FEATURE_PROMPTS`)
     - **TMDB Media Tools & Prompt** (`featurePromptsTokens` + pre-request tools accounting)
     - **Voice Memos Memory Bridge** (`featurePromptsTokens`)
     - **Time Awareness Block** (`featurePromptsTokens`)
     - **Visual Tool Privacy Guidelines** (`featurePromptsTokens`)
     - **Skill Bundled Resources Manifest** (counted in `skillTokens`)
     - **Tool Definitions** (pre-request accounting includes Local, Search, MCP, Workspace, and Python extensions)
2. **Context Window Indicator & Full Context Map UI (`ContextMapSheet.kt`, `ChatPage.kt`):**
   - Added `"Full context map"` action pill at the bottom of `ContextUsagePopupContent` and enabled tapping any legend item to open the map focused on that category.
   - `ContextMapSheet.kt` presents an animated proportional hero bar, total used / usable / reserved / free summary, confidence badge, and labeled section cards with sub-item drilldown and one-tap deep-link navigation:
     - *System Prompt & Learning Mode* $\rightarrow$ `Screen.AssistantDetail(id, startRoute = PROMPTS)`
     - *Custom Instructions* $\rightarrow$ `Screen.SettingInstructions`
     - *Memory Summary Profile* $\rightarrow$ `Screen.MemorySummary(assistantId)`
     - *Long-Term Memories* $\rightarrow$ `Screen.AssistantDetail(id, startRoute = MEMORY)`
     - *Conversation Summary* $\rightarrow$ `ContextManagementDialog`
     - *Skills & Modes* $\rightarrow$ `Screen.SettingSkills` (with chip to assistant skills tab)
     - *Lorebooks* $\rightarrow$ `Screen.SettingLorebooks` / `Screen.SettingLorebookDetail(id)`
     - *Built-in Feature Prompts* $\rightarrow$ deep-links to Artifacts, TMDB, Voice Memos, and Advanced settings
     - *Tool Definitions* $\rightarrow$ Local Tools, MCP, Workspaces
     - *Conversation History / Tool Calls / Media* $\rightarrow$ `ContextManagementDialog`
     - *Reserved Output & Safety Buffer* $\rightarrow$ `Screen.AssistantDetail(id, startRoute = MODEL)` or context limit editor.
3. **Deep-Linking Architecture (`AssistantDetailPage.kt`):**
   - Exposed `AssistantDetailRoutes.DEEP_LINK_ROUTES` (`PROMPTS`, `MODEL`, `CONTEXT_MANAGEMENT`, `LOREBOOKS`, `SKILLS`, `TOOLS`, `MEMORY`, `UI`, `ADVANCED`) so `startRoute` navigation works cleanly across all sub-pages.


---

## 23. Architecture: Agent Browser (`browser_use`), Secrets Store & Reliability Hardening

**Commits:** `6612db9` → `67b8f33` → `f155e48` → `a1f62ee` → `761701a` → `973de9c` on `feat/memory-summary`.

### 1. Core Native WebView Engine (`app/src/main/java/me/rerere/rikkahub/data/browser/`)
- **Multi-Tab Pool (`BrowserTabPool.kt`):** Manages `1..3` live Android `WebView` tabs per conversation (default `2` for 4GB RAM) sharing Android `CookieManager`. Uses per-tab `Mutex` locks (`tabLocks`) for same-tab serialization, a 15s implicit-tab fan-out grace window for parallel `navigate` calls, idle eviction (configurable `1..240` min), and `ComponentCallbacks2.onTrimMemory` eviction of non-active WebViews.
- **27 Actions (`BrowserAction.kt`, `BrowserUseManager.kt`, `BrowserUseJS.kt`):**
  - *Navigation & Tabs:* `navigate`, `new_tab`, `close_tab`, `list_tabs`
  - *Visual & Viewport:* `screenshot` (supports `full_page` up to 32,768px), `set_viewport`, `set_user_agent` (`desktop_chrome`, `mobile_chrome`, `custom`)
  - *Interaction:* `click` (CSS selector or coordinates + optional tap ripple), `type`, `hover`, `scroll`
  - *DOM & Reading:* `get_text`, `get_readable`, `get_page_info`, `get_backbone`, `find_elements`, `scroll_and_collect`
  - *JS, Sync & Network:* `execute_js` (async IIFE wrapper + `@JavascriptInterface` bridge), `wait_for_dom_stable`, `fetch` (session cookies + `blob:` support), `get_cookies`, `set_cookies` (native `CookieManager`, including `HttpOnly`)
  - *Human-in-the-Loop & Session Control:* `hand_over`, `close_browser`
  - *Secrets & Session Cookies:* `save_secret`, `save_cookies_as_secret` (reads `CookieManager` directly without exposing raw values to the LLM), `restore_cookies_from_secret`
- **Dialog Interception (`InterceptedDialogQueue.kt`):** Intercepts `onJsAlert`, `onJsConfirm`, and `onJsPrompt` so native dialogs never stall the agent.
- **History (`BrowserHistory.kt`):** 7-day persistent history tagging `byAgent: Boolean`, filterable in `BrowserHistorySheet.kt` (`All` / `Agent Visited`) and accessible from `BrowserSheet`, `BrowserStepInspectorSheet`, and `SettingBrowserPage`.

### 2. Secrets Manager, Safety & Local-Model Autonomy
- **`BrowserSecretsStore.kt` + `BrowserSecretRedactor.kt`:** Stores metadata (`filesDir/.secrets/metadata.json`) and AES-256-GCM encrypted values (`EncryptedSharedPreferences`), with optional `chmod 600` sync to `<workspace>/.secrets` when Linux Workspace is mounted. Exposes a `revision: StateFlow<Int>` for Context Map invalidation.
- **Zero-Leak Injection:** Model receives only key names, domains, and notes. `type` resolves `{{SECRET:KEY}}` locally right before WebView injection; `BrowserSecretRedactor` masks echoed secrets when `redactSecretsInToolOutput` is enabled.
- **Configurable Guardrails (`BrowserGuard.kt`, `BrowserHandOver.kt`):** Every guardrail is toggleable in `BrowserSettings` (`fullAutonomyMode`, `autoHandoffOnSecretFields`, `requireApprovalForRiskyClicks`, `allowAgentHandOverAction`, `agentSecretWritePolicy` [`ASK_BEFORE_SAVING` / `AUTO_SAVE` / `READ_ONLY`], `keepAllLoginsInApp`).
- **In-App Logins Default (`keepAllLoginsInApp = true`):** `shouldOverrideUrlLoading` keeps Google and OAuth login pages inside LastChat's in-app WebView so the user and agent share the exact same `CookieManager` session (routing to Chrome Custom Tabs only when `keepAllLoginsInApp == false`).

### 3. Tool Registration & Full Context Map Accounting
- **`LocalToolOption.Browser` (`LocalTools.kt`, `BrowserToolSupport.kt`):** Toggled from Homepage Right-Side Menu → Tools (`MinimalChatInput.kt` / `InputPickerSheets.kt`) and Assistant Tools settings (`AssistantToolsSubPage.kt`).
- **Context Map Wiring (per §22.1 Hard Rule):**
  - `LocalToolOption.Browser` implements `toDefinitionPreviews(browserSettings)` (honoring `useCompactToolSchema` / `PromptDiet`) so pre-request and request `toolDefinitionTokens` match.
  - All browser instructions, autonomy rules, `close_browser` lifecycle rules, and the saved `.secrets` key/domain manifest are returned strictly inside `Tool.systemPrompt(model, messages)` → `embeddedToolText`.
  - `ContextUsageSource.kt` includes `settings.browserSettings` and `browserSecretsRevision` so live Context Meter recalculates immediately on any setting or secret change, and drops to **0 tokens** when Browser is disabled.
  - `ScreenshotBudget.apply(...)` trims tool-result screenshots to `maxScreenshotsInContext` (default `4`) before token accounting in `GenerationHandler.kt`.

### 4. Native Compose UI & Settings
- **Settings (`PreferencesModels.kt`, `SettingBrowserPage.kt`, `SettingPage.kt`):** Added single-line `Browser` row under `Models & Services` (`Screen.SettingBrowser`) exposing Viewport, Preview Size (`COMPACT` / `MEDIUM` / `LARGE`), Bar Visibility (`MANUAL_CLOSE` / `AUTO_AGENT` / `HIDE_ON_NEXT_MESSAGE`), Performance/Memory caps, Safety/Autonomy, Passwords & Secrets (`BrowserSecretsScreen.kt`), In-App Logins, and Browsing History. Removed the legacy subtitle under `Library` in `SettingPage.kt` for single-line visual consistency.
- **Browser-Only Floating Mini-Preview Bar (`BrowserMiniPreviewBar.kt`):** Strictly filters `toolName == "browser_use"`. Dismissal (`×` or `close_browser`) is persisted per `conversationId` in `SharedPreferences` (`browser_bar_dismiss_prefs`) inside `BrowserTabPool`. Uses event-driven `BrowserTabPool.latestFrame` + top-aligned (`Alignment.TopCenter`) `Crossfade` thumbnails with pulsing live indicator and host caption.
- **Step Inspector (`BrowserStepInspectorSheet.kt`) & Live Browser (`BrowserSheet.kt`, `BrowserWebView.kt`):** Step Inspector prioritizes full-resolution on-disk screenshots over cached thumbnails, zooms the exact displayed frame (exporting non-screenshot frames to a temp cache file), and links directly to History and Live Browser. `BrowserSheet` supports tablet landscape split-pane mode (`BrowserPaneContent`) and displays `"<AssistantName> is browsing | Takeover"`.

### 5. Reliability & 4GB-RAM Performance Invariants (Do Not Regress)
1. **Honest `navigate()`:** `onReceivedError` must capture main-frame errors (`lastNavigationError`); `navigate()` must wait for `document.readyState === 'complete'` + 450ms settle, read fresh `window.location.href` and `document.title` via JS, and return `BrowserActionResult.error(...)` on main-frame error, `chrome-error://` / `about:blank`, or a cross-origin navigation where the host never changed. Never echo the requested URL as `page_url`.
2. **Honest `set_viewport()`:** Apply `useWideViewPort`, `loadWithOverviewMode`, and `<meta name="viewport">`, then read back `window.innerWidth × window.innerHeight` via JS (`readActualViewport()`) and report `success = false` if constrained.
3. **Zero Chat UI Freeze:** Auto-pause idle background WebViews (`webView.onPause()` when no action is running and `BrowserSheet` is closed; `webView.onResume()` on action/sheet open — never call process-wide `pauseTimers()`). Run all bitmap uniformity checks, scaling, and JPEG encoding on `Dispatchers.Default` / `Dispatchers.IO`. Keep `MinimalChatInput`'s outer `.verticalScroll` disabled unless a questionnaire or approval card is active, keep the scroll-to-bottom row **above** `topAccessory`, and avoid live Haze blur passes on `BrowserMiniPreviewBar`.

## 24. Launcher Shortcuts — Static (Sensu) + Dynamic, Trampoline & Android Integration Entries

**Files:** `res/xml/shortcuts.xml` (+ `src/dev/res/xml/shortcuts.xml`), `ui/activity/ShortcutActionActivity.kt`, `utils/AppShortcutManager.kt`, `ui/activity/TextSelectionActivity.kt`, `RouteActivity.kt`, `res/drawable/ic_shortcut_*.xml`, `values/themes.xml` (`Theme.Rikkahub.Invisible`).

- **Two surfaces, both implemented (do not drop either):**
  1. **Static manifest shortcuts** (`res/xml/shortcuts.xml` + existing `<meta-data android:name="android.app.shortcuts">` on `RouteActivity`): the ONLY thing APK-parsing pickers (Sensu "Add a slice > Shortcuts") can see. `targetPackage` must be a literal — main = `lastchat.rikkafork.velvet`, dev override = `lastchat.rikkafork.velvet.dev`. Static intents cannot carry extras: the action id lives in the intent action string (`me.rerere.rikkahub.action.*`).
  2. **Dynamic shortcuts** (`AppShortcutManager` via `ShortcutManagerCompat.setDynamicShortcuts`): the recent-assistant shortcuts (`assistant_<uuid>`), ranked 5-7 so the manifest five sort first. Launchers read both sets from `ShortcutManager.getShortcuts()`.
- **ANDROID 13 GOTCHA — manifest IDs are immutable:** calling `setDynamicShortcuts()` with a shortcut ID that also exists in `shortcuts.xml` throws `IllegalArgumentException: Manifest shortcut ID=<id> may not be manipulated via APIs` and the WHOLE publish fails. The "dynamic shortcut with the same ID replaces the manifest one" trick does NOT work on this ROM (flags `ImMan`). Keep the dynamic ID set disjoint from the manifest XML.
- **The five static quick actions:** `ask_lastchat` (opens `TextSelectionActivity` with `ACTION_ASK_LASTCHAT`; opens empty if no selection, reads clipboard on first window focus), `android_assistant` (launches `AssistantOverlayActivity` directly; clears `AssistScreenHolder` first so no stale screenshot is shown/attached), `new_chat` (`RouteActivity` `EXTRA_NEW_CHAT`), `open_studio` (existing `EXTRA_OPEN_STUDIO` → `Screen.Studio`), `open_library` (`EXTRA_OPEN_LIBRARY` → `Screen.Library`).
- **Trampoline (`ShortcutActionActivity`):** exported, `excludeFromRecents`, `noHistory`, `taskAffinity=""`, `Theme.Rikkahub.Invisible` (windowDisablePreview, no dim, no animation). Calls `finish()` + `overridePendingTransition(0,0)` BEFORE dispatching so no window ever paints.
- **Publishing rules:** called from `LastChatApp` settings collector + `RouteActivity.onResume` (launcher activity). `AppShortcutManager` keeps a `lastchat_app_shortcuts` signature + checks `getDynamicShortcuts` IDs; **never writes the signature when `setDynamicShortcuts` returns false or throws** (rate limiter) so the next foreground retry republishes. Assistant avatar icons are only rebuilt when the signature changes.
- **Verify:** `dumpsys shortcut | sed -n '/Package: lastchat.rikkafork.velvet/,/^  Package: /p'` must show both `ImMan` (5 static) and `Dyn` entries (logcat tag `AppShortcutManager` shows `IllegalArgumentException` if IDs collide). After install, relaunch Sensu (it caches the parsed list) and long-press the icon.

## 25. Digital Assistant Overlay: Ask LastChat-Style Config, Single-Turn Panel, Shortcut Screenshot & Accessibility Service

**Files:** `data/model/AssistantOverlayConfig.kt`, `data/datastore/AssistantOverlayPolicy.kt`, `service/ChatService.kt`, `ui/activity/AssistantOverlayVM.kt`, `ui/activity/AssistantOverlayScreen.kt`, `ui/activity/ShortcutActionActivity.kt`, `service/assist/LastChatAccessibilityService.kt`, `res/xml/lastchat_accessibility_service.xml`, `ui/pages/setting/SettingAndroidIntegrationPage.kt`.

- **No auto voice:** the overlay opens on the plain writing field (`MinimalChatInput`). `autoStartStt` was removed from `AssistantOverlayConfig` (old JSON is ignored via `ignoreUnknownKeys`); the mic button still works through MinimalChatInput's own STT flow. `autoSendOnSttFinish` / `autoReadReply` remain.
- **Ask LastChat-style Context & Isolation ported to the overlay** — fields on `AssistantOverlayConfig`, applied by `Settings.resolveOverlayConversationContext()` / `resolveOverlayQuickAskIsolation()` inside `ChatService.handleMessageComplete` for conversations registered with `ChatService.registerOverlayConversation(id)` (AssistantOverlayVM registers in init, unregisters in onCleared so "Open in app" hands the chat back to normal assistant settings):
  - `modelId` (Default model override — actually wired now; the overlay model picker writes this instead of mutating the shared assistant), `reasoningBudget` (reasoning effort; same values as `assistant.thinkingBudget`: 0 / -1 / 1024 / 16000 / 32000 / 64000), `inheritAssistantSystemPrompt`, `customInstructions`, `enableMemoryRead`, `enableTools`, `enableMemoryWrite`, `enableExtraPromptInjections`.
  - Memory read works for overlay conversations even though they are `PERSIST_ON_REPLY`: `memoryContextEnabled` now allows registered overlay conversations.
  - `toolsDisabled` path in `buildConversationTools` keeps only `look_at_screen` when a fresh screenshot exists (the screenshot switch is separate from the tools switch).
  - The overlay screen feeds MinimalChatInput a settings copy carrying the overlay model/reasoning overrides so the model + reasoning pickers show the overlay's values; reasoning picker edits map back to `reasoningBudget`.
- **Single-turn panel:** the transcript shows only the latest exchange (last displayable USER message to the end). The previous answer disappears when a new message is sent; full history stays in the conversation so multi-turn context is intact.
- **Open in app:** existing header icon plus a visible `Open in app` chip above the input (`topAccessory`).
- **Shortcut screenshot capture:** `ShortcutActionActivity` (ANDROID_ASSISTANT): if `attachScreenshot` && `LastChatAccessibilityService.instance != null` (API 30+) → 200ms settle → `takeScreenshot(DEFAULT_DISPLAY)` → `AssistScreenHolder.store(bitmap)` → start overlay; 1.8s timeout falls back to clear + start. Settings row "Screen capture access" deep-links to `ACTION_ACCESSIBILITY_DETAILS_SETTINGS` (fallback `ACTION_ACCESSIBILITY_SETTINGS`). Service XML has `android:canTakeScreenshot="true"`, `exported=false`, BIND_ACCESSIBILITY_SERVICE.
- **Gotcha:** shortcut screenshot capture requires the accessibility service to be enabled once by the user; without it the shortcut opens the overlay with no screen frame (stale frames are cleared, never reused).
