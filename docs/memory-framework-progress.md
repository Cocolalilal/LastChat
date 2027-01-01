# LastChat Pluggable Memory Framework — P0 Progress Report

**Branch:** `feature/memory-framework` (worktree `/Users/cocolalilal/.hermes/profiles/clara/workspace/lc-memory-framework`, based on HEAD `1801d128` / LastChat 1.5.0)
**Spec reference:** `docs/pluggable-memory-framework-spec.md` (v0.3), Rollout Plan §13
**Scope completed:** **P0 complete and verified** (stopped cleanly before P1 per continuation instructions; no git commits or pushes made).

---

## 1. P0 Checklist

| P0 Deliverable | Status | Notes |
|---|---|---|
| New Gradle module `:memory-core` (pure Kotlin/JVM, zero `android.*` imports) | **Done** | Wired in `settings.gradle.kts`, `gradle/libs.versions.toml` (`kotlin-jvm`), `build.gradle.kts`, `app/build.gradle.kts`. |
| New Gradle module `:memory-android` (Android library depending on `:memory-core`) | **Done** | Separate WAL-mode SQLite database `memory_plugins.db` (`journal`, `blk`, `kv` tables), completely independent of Room `AppDatabase`. |
| `MemoryProvider<S : MemoryProviderSetting>` interface + descriptor/preset registry (§4.2) | **Done** | Mirrors `Provider<T : ProviderSetting>` / `ProviderManager` in `:ai`; polymorphic `@Serializable sealed class MemoryProviderSetting` (`Packaged`, `Remote`), `UserLimits` (all off by default), `MemoryProfile`, `PromptContribution` + `ContributionPacker`, `PresetRegistry` (all 4 spec presets defined; P0 presets marked implemented), `MemoryProviderManager`. |
| Presets 1 & 2 (`lastchat.basic`, `lastchat.advanced`) as `legacy.*` wrappers over today's Room tables | **Done** | `BaseLegacyMemoryProvider`, `LegacyBasicMemoryProvider`, `LegacyAdvancedMemoryProvider`, `LegacyMemoryBridge`, `LegacyMemoryPromptRenderer`, and Android/Room concrete adapter `RoomLegacyMemoryBridge`. Reproduces existing Basic / Basic + Recent Chats / Basic + RAG / Advanced behavior identically (including the 50-Core cap under "All memories", `ragLimit > 50 -> 9999`, ≤2-message recent chat boost, verbatim `## Memories` / `## Memory Tool` prompt, `edit_memory` returning `before_content`, and `MemoryConsolidationWorker` scheduling). |
| Flag → preset mapping from existing Assistant memory settings | **Done** | `LegacyMemoryPresetMapper` in `:memory-core` + `Assistant` extensions in `AssistantMemoryPresetMapping.kt` + backward-compatible optional `Assistant.memorySystemId: String? = null` (null derives dynamically from existing flags). Switching presets keeps all legacy flags consistent with `Settings.normalizeMemorySettings()`. |
| Memory journal + Undo for memory edits | **Done** | `MemoryWriteJournal`, `InMemoryWriteJournal`, `UndoLog`, `LegacyUndoApplier` in `:memory-core`; persistent WAL `SqliteMemoryWriteJournal` in `:memory-android`; `MemoryRepository.restoreCoreMemory` / `restoreEpisode` in `:app`; manual edits in `AssistantDetailVM` AND AI tool edits in `GenerationHandler` are journaled and reversible with LIFO Undo. |
| "Memory system" row + Undo UI on Assistant → Memory page | **Done** | Added "Memory system" row + `MemorySystemPickerDialog` (showing preset name, summary, and extra AI calls profile) and Undo icon button + inline Undo bar in `AssistantMemorySubPage.kt` / `AssistantDetailPage.kt`. Localized strings added across `values/`, `values-b+zh+Hans/`, and `values-ar/`. |
| Crash-safety fix for unbounded `eval_javascript` in `LocalTools.kt` | **Done** | Added `evaluateJavascriptSafely(...)` enforcing `setMemoryLimit(16 MiB)`, `setMaxStackSize(512 KiB)`, 5 s wall-clock timeout on a dedicated daemon worker thread, 64 KiB code-length cap, 64 KiB output truncation, safe JSON extraction, and structured error JSON instead of crashing/hanging. |

---

## 2. Files Created & Modified

### New `:memory-core` module (pure JVM)
- `memory-core/build.gradle.kts`
- `memory-core/src/main/kotlin/me/rerere/memory/provider/MemoryProviderSetting.kt`
- `memory-core/src/main/kotlin/me/rerere/memory/provider/MemoryProviderDescriptor.kt`
- `memory-core/src/main/kotlin/me/rerere/memory/provider/MemoryProvider.kt`
- `memory-core/src/main/kotlin/me/rerere/memory/provider/PresetRegistry.kt`
- `memory-core/src/main/kotlin/me/rerere/memory/provider/MemoryProviderManager.kt`
- `memory-core/src/main/kotlin/me/rerere/memory/budget/PromptContribution.kt`
- `memory-core/src/main/kotlin/me/rerere/memory/store/MemoryWriteJournal.kt`
- `memory-core/src/main/kotlin/me/rerere/memory/store/UndoLog.kt`
- `memory-core/src/main/kotlin/me/rerere/memory/legacy/LegacyMemoryModels.kt`
- `memory-core/src/main/kotlin/me/rerere/memory/legacy/LegacyMemoryPresetMapper.kt`
- `memory-core/src/main/kotlin/me/rerere/memory/legacy/LegacyMemoryBridge.kt`
- `memory-core/src/main/kotlin/me/rerere/memory/legacy/LegacyMemoryProviders.kt`

### New `:memory-android` module
- `memory-android/build.gradle.kts`
- `memory-android/consumer-rules.pro`
- `memory-android/src/main/AndroidManifest.xml`
- `memory-android/src/main/java/me/rerere/memory/android/db/MemoryPluginsDbHelper.kt`
- `memory-android/src/main/java/me/rerere/memory/android/db/SqliteMemoryWriteJournal.kt`
- `memory-android/src/main/java/me/rerere/memory/android/legacy/LegacyMemoryProviderRegistrar.kt`

### `:app` & Root Wiring
- `gradle/libs.versions.toml` — added `kotlin-jvm` plugin alias
- `build.gradle.kts` — registered `kotlin-jvm` plugin (`apply false`)
- `settings.gradle.kts` — included `:memory-core` and `:memory-android`
- `app/build.gradle.kts` — added dependencies on `:memory-core` and `:memory-android`
- `app/src/main/java/me/rerere/rikkahub/data/model/Assistant.kt` — added optional `memorySystemId: String? = null`
- `app/src/main/java/me/rerere/rikkahub/data/ai/memory/AssistantMemoryPresetMapping.kt` — flag ↔ preset extensions on `Assistant`
- `app/src/main/java/me/rerere/rikkahub/data/ai/memory/RoomLegacyMemoryBridge.kt` — Room/MemoryRepository/WorkManager bridge implementing `LegacyMemoryBridge`
- `app/src/main/java/me/rerere/rikkahub/data/repository/MemoryRepository.kt` — added `getEpisodeById`, `restoreCoreMemory`, `restoreEpisode` for Undo
- `app/src/main/java/me/rerere/rikkahub/data/ai/GenerationHandler.kt` — optional `memoryWriteJournal` constructor arg; journals AI `create_memory`/`edit_memory`/`delete_memory` tool writes
- `app/src/main/java/me/rerere/rikkahub/data/ai/tools/LocalTools.kt` — bounded `evaluateJavascriptSafely(...)` crash-safety wrapper for `eval_javascript`
- `app/src/main/java/me/rerere/rikkahub/di/RepositoryModule.kt` — Koin singletons for `MemoryPluginsDbHelper`, `MemoryWriteJournal`, `UndoLog`, `LegacyMemoryBridge`, `LegacyUndoApplier`, `MemoryProviderManager`
- `app/src/main/java/me/rerere/rikkahub/di/DataSourceModule.kt` — passes `memoryWriteJournal` into `GenerationHandler`
- `app/src/main/java/me/rerere/rikkahub/di/ViewModelModule.kt` — injects memory framework dependencies into `AssistantDetailVM`
- `app/src/main/java/me/rerere/rikkahub/ui/pages/assistant/detail/AssistantDetailVM.kt` — journals manual Core/Episodic add/edit/delete, exposes `availableMemoryPresets`, `canUndoMemoryEdit`, `lastUndoSummary`, and `undoLastMemoryEdit()`
- `app/src/main/java/me/rerere/rikkahub/ui/pages/assistant/detail/AssistantDetailPage.kt` — passes preset & Undo state/callbacks to `AssistantMemorySettings`
- `app/src/main/java/me/rerere/rikkahub/ui/pages/assistant/detail/AssistantMemorySubPage.kt` — added "Memory system" row, `MemorySystemPickerDialog`, Undo button + Undo banner, and kept `memorySystemId` synchronized with legacy switches
- `app/src/main/res/values/strings_ui_locale.xml`, `app/src/main/res/values-b+zh+Hans/strings.xml`, `app/src/main/res/values-ar/strings_ui_locale.xml` — localized strings for the new UI controls

### Unit Tests Added / Extended
- `memory-core/src/test/kotlin/me/rerere/memory/provider/PresetRegistryAndMappingTest.kt` (5 tests)
- `memory-core/src/test/kotlin/me/rerere/memory/provider/MemoryProviderSettingSerializationTest.kt` (3 tests)
- `memory-core/src/test/kotlin/me/rerere/memory/legacy/LegacyMemoryProvidersTest.kt` (4 tests)
- `memory-core/src/test/kotlin/me/rerere/memory/store/JournalUndoTest.kt` (3 tests)
- `memory-android/src/test/java/me/rerere/memory/android/legacy/LegacyMemoryProviderRegistrarTest.kt` (1 test)
- `app/src/test/java/me/rerere/rikkahub/data/ai/memory/AssistantMemoryPresetMappingTest.kt` (2 tests)
- `app/src/test/java/me/rerere/rikkahub/data/ai/tools/LocalToolsHelperTest.kt` (+2 new tests for `eval_javascript` bounds/timeout/truncation)

---

## 3. Build & Tests Run

Environment used:
- `JAVA_HOME=$HOME/.hermes/profiles/clara/cache/scratch/lct/amazon-corretto-17.jdk/Contents/Home` (Corretto JDK 17.0.21)
- `ANDROID_HOME=/Users/cocolalilal/.hermes/profiles/clara/cache/scratch/ag-sdk` (`android-36`, `build-tools/35.0.0`)
- `-x :app:buildWebUi` required because `web-ui/node_modules` is not installed in this worktree (`react-router: command not found`).

Commands & results:
1. `./gradlew :memory-core:test :memory-android:testDebugUnitTest --offline --max-workers=2`
   - **PASS** — 16/16 tests passed (`:memory-core:test`: 15/15; `:memory-android:testDebugUnitTest`: 1/1).
2. `./gradlew :app:compileStableDebugKotlin -x :app:buildWebUi --offline --max-workers=2`
   - **PASS** — full `:app` StableDebug compilation succeeded cleanly.
3. `./gradlew :app:testStableDebugUnitTest -x :app:buildWebUi --offline --max-workers=2 --tests "me.rerere.rikkahub.data.ai.memory.*" --tests "me.rerere.rikkahub.data.ai.tools.LocalToolsHelperTest" --tests "me.rerere.rikkahub.data.ai.MemoryContextPlannerTest"`
   - **PASS** — 11/11 tests passed:
     - `AssistantMemoryPresetMappingTest`: 2/2 passed
     - `MemoryContextPlannerTest`: 5/5 passed
     - `LocalToolsHelperTest`: 4/4 passed
4. Note on `LocalizationAuditTest`: also ran during an earlier invocation; confirmed **zero** of the 4 newly added string keys were reported missing in `zh-Hans` or `ar` (all reported missing keys are pre-existing untranslated strings on HEAD).

---

## 4. Deviations & Implementation Notes

1. **Android SQLite driver in P0:** The spec mentions `androidx.sqlite:sqlite-bundled` (`BundledSQLiteDriver`) for FTS5 uniformity in later phases. Because `:app` did not yet include `sqlite-bundled` in `libs.versions.toml` and P0 runs offline against existing cached dependencies, `MemoryPluginsDbHelper` uses Android's built-in `SQLiteOpenHelper` in WAL mode (`memory_plugins.db`, schema matching §8.1's `journal`, `blk`, `kv` tables). Upgrading the driver to `BundledSQLiteDriver` when FTS5 (`rec_fts`) lands in P1/P2 is a drop-in change inside `:memory-android/db/`.
2. **Legacy runtime path untouched for zero regression risk:** Today's `ChatService` and `GenerationHandler` hot paths continue executing their existing Room queries directly for users on `lastchat.basic` / `lastchat.advanced` (with `GenerationHandler` additionally journaling AI tool edits to `MemoryWriteJournal`), while `LegacyBasicMemoryProvider` and `LegacyAdvancedMemoryProvider` wrap the exact same `RoomLegacyMemoryBridge` operations behind the `MemoryProvider` contract. Switching `ChatService` to dispatch dynamically through `MemoryProviderManager` happens cleanly in P1 when non-legacy providers (starting with Preset 3 `lastchat.hermes`) become selectable.
3. **`eval_javascript` isolation scope:** P0 enforces QuickJS heap limit (16 MiB), max stack (512 KiB), 5 s timeout on a dedicated daemon worker thread, code-size cap, and output truncation via `wang.harlon.quickjs:wrapper-android:3.2.3`. Moving JS execution into a separate `android:isolatedProcess="true"` (`:memscript`) with `quickjs-kt` remains scheduled for P3 per §5.9 / §13.
4. **Restored ID on Undo of Delete:** Undoing a deleted Core or Episodic memory re-inserts the row via Room auto-increment (`restoreCoreMemory` / `restoreEpisode`), preserving content, type, significance, conversation link, and original timestamp (a new SQLite row id is assigned on re-insert).

---

## 5. What Remains for P1

Per §13 of `docs/pluggable-memory-framework-spec.md`:
1. **Preset 3: Hermes Notes (`lastchat.hermes`)** (§4.8.3):
   - Block store implementation over `memory_plugins.db`'s `blk` table (`MEMORY.md` per-assistant 2,200 chars, `USER.md` global user scope 1,375 chars, `§`-separated entries, optional `extra_blocks`).
   - Frozen per-session snapshot rendering (`FROZEN_PER_SESSION` with 46-char `═` headers and usage meter).
   - Single `memory` tool (`add` / `patch` / `remove` / batch `operations`, rejecting `replace` and over-limit writes without truncation, terminal success messages) + `session_search` tool over past chat history.
   - Dynamic send-path & tool dispatch in `ChatService` / `GenerationHandler` via `MemoryProviderManager` when an assistant selects a non-legacy provider.
2. **Review Card** (§7.2): factual card displaying declared permissions, scopes, tools, and `profile` latency/cost before enabling or importing a memory system.
3. **Inspector Views** (§6): modular Memory page view renderers (`list`, `timeline`, `blocks`, `docs`) driven by `MemoryProvider.onInspect(...)`.
4. **Declarative `.lcmem` package loader & validator** (§5.3–§5.5): `LcmemLoader`, `ManifestValidator`, `CapabilityInference`, LCEL + pipeline interpreter.
5. **Limits & safety screen** (§2.3, §1.1 F): optional user toggles (all off by default) wired to `UserLimits`.
