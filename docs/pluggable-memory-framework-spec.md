# LastChat Pluggable Memory Framework: architecture spec (v0.3, Android-first, for Julian's review)

*Author: Critically · Systems & research, for Julian via Clara Nightingale · 2026-12-17 · spec/design only, no code written.*
*v0.2 is backed up at `pluggable-src/spec-v0.2-backup.md`. The full change list is in Appendix A.*

---

## 0. TL;DR (one screen)

- **What it is:** memory systems are swappable like Model Providers. Each assistant picks one from a preset list or imports a custom `.lcmem` package. One engine runs all of them.
- **Exactly 4 built-in presets** (all four checked against real code on 2026-12-17, details in §4.8):
  1. **LastChat Basic** (`lastchat.basic`): today's Core-memory system. Its config covers the *Basic*, *Basic + Recent Chats* and *Basic + RAG* modes exactly as `AssistantMemorySubPage.kt` defines them today.
  2. **LastChat Advanced** (`lastchat.advanced`): today's *Advanced* mode. Core memories, plus episodic memories that `MemoryConsolidationWorker` writes after chats go quiet, plus hybrid RAG.
  3. **Hermes Notes** (`lastchat.hermes`): Nous Research Hermes Agent's memory, matching v1.0.6. Character-limited `MEMORY.md` and `USER.md` with `§`-separated entries, one `memory` tool (add / patch / remove / batch), a frozen per-session snapshot, and `session_search`. Extra custom named blocks are optional.
  4. **RikkaHub Memory** (`rikkahub.memory`): a literal 1:1 port of upstream RikkaHub's *current* memory, at master `52c54de` (2026-12-15) and release 3.4.0. It's a Markdown file library (`/profile.md`, `/preferences.md`, `/topics`, `/areas`, `/people`) with versioned file tools and a background "Dreaming" agent. Upstream replaced its old record-based memory with this in PR #2130 (2026-10-11). **LastChat never merged that change**, so this preset is new to LastChat.
- **No nanny rules.** v0.2 forced caps on agents, required quoted evidence, locked edits, banned LLM calls on send, capped composition and forced staging. **All of that is gone.** The framework now rests on **4 principles**:
  1. **Transparency:** the Review Card and the live run history show everything a system asks for and does.
  2. **User Control:** every limit and every confirmation is an optional toggle, off by default or chosen by the user.
  3. **Crash & Process Isolation:** a buggy system can never freeze or crash the chat.
  4. **Reversibility:** Undo, run history, a trash bin, and a source that is never touched by an import or switch.
- **Custom systems stay fully open:** knowledge graphs (Graphiti), Mem0, summary trees, autonomous `agent_loop` memory agents, QuickJS scripts, remote HTTP/MCP servers. The worked examples in §5.7 are **example custom packages**, clearly separate from the 4 presets.
- **Kept from v0.2:**
  - Closed-app background execution on Android: WorkManager, an optional `dataSync` foreground service for long jobs, step-level SQLite checkpoints, and Pause / Resume / Cancel.
  - The universal **Memory Pack** (`.lcmempack`), with a direct structured importer and chunked agent ingestion.
  - The separate crash-safety fix for the existing unbounded `eval_javascript` tool in `LocalTools.kt`.
- **Biggest real risks** (§11):
  1. With no default caps, a badly written agent can burn money. The answer is honest transparency: live cost, run history, a one-tap pause and an optional cap. We don't use a silent ceiling.
  2. Presets 1 and 2 are adapters over today's Room tables. That keeps fidelity perfect, but it's the one place where data doesn't live in the generic plugin store.
  3. Today's Basic mode silently stops injecting Core memories after the first 50, even though the UI says "All memories sent to model". This is a pre-existing bug that the 1:1 preset reproduces, flagged in §4.8.1.

---

## 1. How it works, in plain language

A memory system answers three questions: **what to remember, where to keep it, and what to put back into the prompt.** Today LastChat answers them one way, hard-coded. With this framework, an assistant's memory becomes a **package**. You pick it the way you pick a model provider. LastChat provides the engine: database, search, AI calls, background jobs and the Memory page. The package provides the recipe.

**The deal with authors is simple:** you can build anything. LastChat doesn't tell you how many AI calls you may make, whether you may call a model before each reply, or how many systems may write at once. **In exchange, everything you do is visible to the user, and they can stop, cap or undo it.** A crashing package is contained, never fatal.

### 1.1 Day-to-day examples

**A. Picking a preset.** *Assistant → Memory → Memory system* shows four rows plus *Import…*:
> **LastChat Basic**: notes the model saves, sent with every chat · **LastChat Advanced**: also remembers past chats as episodes · **Hermes Notes**: two small notebooks the model edits itself · **RikkaHub Memory**: a library of Markdown files, tidied while you're away.

You pick *Hermes Notes*. The card shows: *"Adds ~1,400 tokens to every chat · 1 tool (`memory`) · no extra AI calls · no network."* You tap *Use*. Nothing else asks you anything.

**B. A custom system that calls an AI before every reply.** You import `deep-recall.lcmem`. Its card says:
> ⏱ **Before each reply:** 1 AI call on your memory model · author's estimate 0.8–1.6 s · ≈ €0.0003 per message
> 🔁 **After each reply:** 1 AI call · 🧠 **Reads:** this assistant's chats · 🌐 **Network:** none

Under v0.2 the validator would have rejected this package (no LLM calls on send). Now it installs. While a reply is being prepared, the send bubble shows a small "Recalling…" chip with a **Skip** button. If you get annoyed, open *Memory → Limits* and set *"Max wait before reply: 1 s"*. That's your choice, not the author's.

**C. An autonomous memory agent with no built-in caps.** A community "Librarian" agent tidies memory overnight. Its card shows: *"Runs an autonomous agent · no step or cost limit set by the author · author's estimate 6–15 AI calls per run · runs after long chats and at night while charging."* A notification shows the live count while it runs: *"Librarian · step 9 · 7 calls · €0.004 · Pause · Stop."* The next morning, the run history shows every change with before/after and **Undo this run**. If you want a ceiling, *Memory → Limits → "Daily AI spend for memory"* takes a number. It's off by default.

**D. A broken package.** A script loops forever during the reply-building step. The chat doesn't freeze. The chip shows "Recalling…" for the package's own declared estimate, then "Taking longer than usual · Send without memory". The isolated script process gets killed by a watchdog (crash protection, §5.6), and the reply goes out without that system's contribution. The Memory page shows a red badge: *"Deep Recall crashed 2× today · View error · Disable"*.

**E. Switching systems.** You switch Mira from *LastChat Advanced* to *RikkaHub Memory*. The switch card shows: *"Direct copy: 212 core memories → /profile.md lines · 48 episodes → AI re-filing, about 60–90 AI calls ≈ €0.02 · your old memory stays exactly as it is."* You tap *Switch*. The new system goes live **right away**, and the old data stays untouched. The Memory page keeps an *"Undo switch"* button and the old system's history. If you'd rather review first, the card has a *"Preview before going live"* toggle (off by default).

**F. You want guard rails for yourself.** *Memory → Limits & safety* offers: daily spend cap · max calls per agent run · max wait before reply · "Ask me before a memory system deletes anything" · "Protect memories I edited myself" · "Block (not just flag) suspected prompt injection in memory" · "Encrypt Memory Pack exports by default". **All off by default.** Each is one tap, per assistant or global.

---

## 2. Ground truth: what exists today (checked on the box and upstream, 2026-12-17)

### 2.1 LastChat repo facts (`/workspace/repos/LastChat`, HEAD `72dc8bd7`, fork of RikkaHub)
- **Provider pattern to mirror:** `ai/.../provider/Provider.kt` (`Provider<T : ProviderSetting>`), `ProviderSetting.kt` (serializable sealed class), `ProviderManager.kt`.
- **Memory today = one store with two systems on top** (verified in detail in §4.8.1 and §4.8.2):
  - Tables `memoryentity` (`MemoryEntity.kt`: Core, `type = 0`) and `chatepisodeentity` (`ChatEpisodeEntity.kt`: Episodic summaries with `significance`), plus an embedding cache.
  - Mode is derived by `getMemoryMode()` in `ui/pages/assistant/detail/AssistantMemorySubPage.kt`: `OFF / BASIC / BASIC_RECENT / BASIC_RAG / ADVANCED`.
  - Prompt text is built by `renderMemoryContextPrompt()` in `data/ai/MemoryContextPlanner.kt`.
  - Tools come from `buildMemoryTools()` (`create_memory / edit_memory / delete_memory`) and `search_memory` in `data/ai/GenerationHandler.kt`.
  - Retrieval is `MemoryRepository.retrieveRelevantMemories()`.
  - Episodes come from `service/MemoryConsolidationWorker.kt` and `MemoryConsolidationPolicy.kt`.
- **Not shipping (so not presets):**
  - The v39 bi-temporal claim tables (`TemporalMemoryEntities.kt`, `TemporalMemoryDao`) are referenced only by `AppDatabase.kt` and `TemporalMemoryDao.kt` itself. Nothing reads or writes them at runtime.
  - The v4 "Mind" / Smart Core pipeline from the research folder is a design, not shipped code.
  - v0.2's "LastChat Native" preset was built on those two and is dropped.
- **Background:**
  - `LastChatApp.kt` enqueues a 6-hour periodic `MemoryConsolidationWorker` as a safety net.
  - `ChatService.emitGenerationDone()` enqueues per-conversation consolidation.
  - The manifest declares `SystemForegroundService` with type `dataSync`.
- **QuickJS:** `wang.harlon.quickjs:wrapper-android:3.2.3` (`gradle/libs.versions.toml`).
- **Crash bug, kept as its own item:** the `eval_javascript` local tool in `LocalTools.kt` runs with no memory limit, stack limit or timeout. A runaway script can hang or kill the app process. That's a real crash bug, not a policy question. The fix is to move it onto the isolated, limited script runtime of §5.9, or at least add interrupt + memory caps.

### 2.2 Upstream RikkaHub facts (github.com/rikkahub/rikkahub, master `52c54de`, 2026-12-15 17:52 UTC+8 = 11:52 Bucharest; latest release 3.4.0, 2026-12-12)
- Shallow clone at `pluggable-src/rikkahub-upstream/`. Files read: `data/model/MemoryFile.kt`, `data/db/entity/MemoryFileEntity.kt`, `MemoryConsolidationEntity.kt`, `data/db/dao/MemoryDAO.kt`, `MemoryConsolidationDAO.kt`, `data/repository/MemoryRepository.kt`, `data/ai/tools/MemoryTools.kt`, `MemoryContentGuard.kt`, `ConversationTools.kt`, `data/ai/prompts/MemoryPrompts.kt`, `data/ai/MemoryConsolidator.kt`, `MemoryConsolidationScheduler.kt`, `ChatRequestFactory.kt`, `tools/ChatToolFactory.kt`, `service/MemoryDreamForegroundService.kt`, `db/migrations/Migration_27_28.kt`, `data/model/Assistant.kt`, `data/datastore/Settings.kt`, `RikkaHubApp.kt`, `ChatService.kt`, `res/values/strings.xml`.
- The memory system was rebuilt in **PR #2130** (commit `c9a159a5`, 2026-10-11): *"记忆改为按文件组织的 Markdown 记忆库，对话后自动整理"* ("memory reorganized as a file-based Markdown library, tidied automatically after chats"). Migration 27→28 folds every old `MemoryEntity` row into `/profile.md` and **drops** the `MemoryEntity` table.
- **So LastChat's current memory is a fork of upstream's *old* record-based memory** (plus LastChat's own Episodic/RAG/consolidation layer), and upstream's *current* memory is a completely different design. Preset 4 ports the current one (§4.8.4).

### 2.3 The four principles (they replace every v0.2 rule)

| Principle | What the framework guarantees | What it never does |
|---|---|---|
| **1. Transparency** | The Review Card lists every data scope, network domain, model slot, AI call on the send path vs in the background, autonomous loop, script, tool exposed or used, and the author's expected latency and cost. A live notification shows background runs, and the run history shows every change. Any undeclared access is simply impossible. That's how "declared" can mean "shown". | Judge whether the design is "too expensive" or "too slow" |
| **2. User Control** | Optional limits: daily spend, calls per run, max wait before reply, ask before deletes, protect my edits, preview imports, block suspected injection, encrypt exports, Wi-Fi/charging-only background. Pause / Resume / Cancel per job and a global stop. **Off by default** unless the user turns them on. | Force a limit or a confirmation on authors or users |
| **3. Crash & Process Isolation** | Scripts run in an `isolatedProcess`. Every hook runs off the UI thread. A watchdog kills hung work. Chat always continues without the failing system. Errors show up as badges with a "View error" action. Parsers are hardened against hostile files (zip bombs, broken JSON). | Treat slowness as a crash. The watchdog fires only on *no progress*, never on "this took a while" |
| **4. Reversibility** | Every write is journaled with before/after. There is **Undo per change, per agent run, per import and per switch**. Deletes go to a 30-day trash. Imports and switches never touch the source. Package updates snapshot storage first. | Make the user approve things up front "just in case". Reversibility is what lets us skip that |

**What was stripped, line by line:**

| v0.2 rule (gone) | v0.3 replacement |
|---|---|
| Agent caps: 24 steps, 12 calls, 60k tokens, 15 min wall clock, ≤ 2 runs/day, €0.25/day, hard stop at estimate +15% | None by default. Authors may declare their own `stop_when` / limits as design choices. Users may set optional caps. Live counters and the run history are always on |
| Mandatory quote evidence on every agent edit (`requires_evidence: quote`, `E_EVIDENCE`) | An **optional op feature** authors may turn on. The skill recommends it as a pattern |
| 2-hop derived-depth cap, forced "💭 inferred" tags | Gone. `derived` / `depth` are optional metadata. The Memory page can filter on them if a package sets them |
| 30% rewrite cap (`max_rewrite_ratio`), every-5th-run audit, mass-change (> 20%) forced staging, `destructive_writes: staged` | Gone. Every rewrite is journaled with **Undo this run**. "Ask before deletes / large changes" is a user toggle (off) |
| Read-only lock on user-edited memories, forced confirmation on deletes or edits | Gone. Per-item "Protect" (pin) and a global "Protect memories I edited" toggle exist, both off |
| No LLM on the send path, 50 ms soft / 120 ms hard deadline, last-good fallback | Packages may do anything on send. They **declare** expected latency and cost, which the card shows. The UI never blocks: there's a *Skip* chip, plus an optional user "max wait" |
| ≤ 8 memory tool calls per turn, 2 s tool deadline | Gone. Only the no-progress watchdog remains |
| One writer + ≤ 2 read-only helpers | **Any number of systems, all may write.** Execution order is explicit and user-reorderable. Overlaps are shown on the card |
| "v2 / v4 lock" sequencing, `native.*` ops for LastChat-signed packages only, signature-gated capabilities | Gone. Signatures only drive a "Verified author" label. Any package may *request* any op family, including access to today's memory tables. The card shows it |
| Imports always land in staging, nothing goes live until you commit | Imports go **live immediately with Undo**. The source is untouched. "Preview before going live" is a toggle (off) |
| Forced injection-scan reject/quarantine, forced excerpt stripping, approval for web-tool calls carrying ≥ 64 chars of memory text | The scanner **flags** by default (transparency) and **blocks** only if the user opts in. Excerpt export and encryption are toggles on the export screen |
| No network in agents; `net` only for remote packages | Any package may use `net` for the domains it declares. The card lists every domain |
| No regex in LCEL; `foreach` capped at 32; LCEL fuel limits | A linear-time regex engine (RE2/J semantics: no catastrophic backtracking), no iteration caps. The watchdog handles true hangs |
| Seeded `Date.now` / `Math.random` in scripts | Only in `lcmem test` replay mode, for reproducible tests. Real runs get real time and randomness |
| "No hook may trigger another hook" | Packages may emit `memory_changed` events and chain work. The run history shows the chain. A loop *notice* ("Librarian ran 40× this hour · Pause?") informs but never blocks |
| Fiction-frame writes into the real-user scope rejected unless `frame_crossing: ask` | The host stamps `frame` on every item. Packages decide what to do with it. The "Remember this about the real you?" chip is an optional user toggle |

**Kept, because they protect the user's device or the user's own choices rather than policing authors:**
- Temporary chats write nothing. The user chose a temporary chat, so that's their control.
- The watchdog, isolated scripts and hostile-file parsing (crash isolation).
- Declared-only access to data and domains (transparency needs it).
- The 30-day trash (reversibility).
- Android's own rules: `dataSync` budgets, no background foreground-service starts, Play policy.

### 2.4 Relationship to the earlier research folder
The v2/v4 research docs in `/workspace/lastchat-memory-research/` stay useful as ideas for future packages: Smart Core gates, the bi-temporal claims and the "Mind" page could each become an example or a future preset. **The framework no longer depends on them, waits for them, or locks around them.** Nothing in v0.3 has to ship after anything else in those docs.

---
## 3. Research digest: the real mechanics we must be able to express

### 3.1 Letta / MemGPT
- **Core memory = named blocks** (`label`, `description`, `value`, `limit` in chars, `read_only`). They are compiled into the system prompt as XML-ish `<memory_blocks>` entries with current/limit metadata. Any block change triggers system-prompt recompilation. Validation **rejects** writes over the limit (`block_manager.validate_block_limit_constraint`). Letta's guidance is blocks of 2k–5k chars, with total core under 80% of context.
- **Tools:** `memory_replace(label, old_str, new_str)` is an exact, unique substring replace (an empty new string deletes). `memory_insert(label, new_str, insert_line)`. `memory_rethink(label, new_memory)` is a full rewrite. Legacy: `core_memory_append/replace`.
- **Archival memory:** `archival_memory_insert(content, tags)` / `archival_memory_search(query, tags, top_k, start/end datetime)`, vector + text.
- **Recall memory:** `conversation_search(query, roles, limit, dates)` over the raw message log.
- **Sleep-time agents:** a background agent shares blocks with the primary and rewrites/consolidates them between turns. Letta's own forum advice: keep archival insert/search on the primary, and let sleep-time rewrite a shared "archival_context" block.
- *What we need:* char-limited blocks, a frozen vs live prompt render, exact-substring ops with clear error returns, a record collection with hybrid search, message-log search, and a background "sleep" hook that can call an LLM and apply block edits.

### 3.2 Hermes Agent (Nous Research), re-checked 2026-12-17 against `tools/memory_tool.py` + `tools/memory_tool_store.py` at tag v1.0.6 (released 2026-12-16 23:03 UTC = 2026-12-17 01:03 Bucharest)
- **Two stores:** `MEMORY.md` ("MEMORY (your personal notes)", default **2,200 chars**) and `USER.md` ("USER PROFILE (who the user is)", default **1,375 chars**), in `~/.hermes/memories/`. The limits are configurable with `memory_char_limit` / `user_char_limit`.
- **Entries** are separated by `ENTRY_DELIMITER = "\n§\n"`.
- **System-prompt block** (`_render_block`): a line of 46 `═`, then `<TITLE> [<pct>% — <current>/<limit> chars]`, another `═` line, then the entries joined by `§`. An empty store renders nothing.
- **One `memory` tool:** `action` ∈ **add / patch / remove** (plus `operations` for a batch), `target` ∈ `memory` / `user`, `content`, `old_text`.
  - The old whole-entry `replace` was removed. Calling it returns *"'replace' is not available; use 'patch'…"*.
  - `patch` replaces one unique span inside the entry that contains `old_text`. The rest of that entry is kept verbatim.
  - `remove` deletes the whole entry.
  - An exact duplicate `add` returns "Entry already exists (no duplicate added)".
  - Writes over the limit **error and are never truncated**. The model has to consolidate.
  - Success responses are terminal and deliberately leave out the entry list ("Write saved. This update is complete — do not repeat it."), so the model doesn't loop "fixing" more.
- **Frozen snapshot:** `format_for_system_prompt` returns the load-time snapshot. Mid-session writes persist immediately but appear in the prompt only next session, which keeps the prefix cache stable.
- **Optional safety:** content scanning (`_scan_memory_content`), plus an optional `write_approval` queue that pins the exact entry a staged patch or remove targets. Hermes itself treats these as options, which matches v0.3's principles.
- `session_search` = SQLite FTS5 over past messages.
- **External memory providers** run *alongside* the built-in memory through a `MemoryProvider` ABC (`prefetch`, `sync_turn`, `on_session_end`, `on_pre_compress`…). That's the closest precedent for this spec's hook set.

### 3.3 Mem0 / Mem0g (arXiv 2504.19413)
- **Extraction:** the input is the new message pair plus a rolling conversation summary plus the last *m* messages, and the LLM outputs candidate facts.
- **Update:** for each fact, fetch the top-*s* similar memories by vector, then ask the LLM to choose **ADD / UPDATE / DELETE / NOOP** via tool-call. The open-source implementation remaps UUIDs to small integers in the prompt so the LLM can't hallucinate ids. It keeps a history table.
- **Mem0g:** entity extraction plus relation triplets. Conflicting relations are **marked invalid / soft-deleted** instead of being physically removed (the soft-delete PR #4188).
- **OpenMemory MCP** (local): `add_memories(text, infer)`, `search_memory(query)`, `list_memories`, `delete_all_memories`.

### 3.4 Zep / Graphiti (arXiv 2501.13956)
- **Three subgraphs:** episodic (raw episodes with a reference time), semantic entities (nodes plus fact edges), and communities (label propagation; new nodes join their neighbours' majority community, with periodic full refresh).
- **Bi-temporal edges:** `valid_at`/`invalid_at` (world time) and `created_at`/`expired_at` (system time). On contradiction, set the **old edge's `invalid_at` = the new edge's `valid_at`** and `expired_at` = now. Relative dates are resolved against the episode reference time.
- **Pipeline per episode:** extract entities (with the previous ~4 messages as context) → resolve/dedupe against existing nodes (hybrid search + LLM) → extract fact edges → dedupe edges → detect contradictions and invalidate → update summaries.
- **Retrieval:** cosine + BM25 + BFS from origin nodes, reranked by **RRF**, **MMR** (λ), **node_distance** (from a center node), or a cross-encoder.
- *Cost reality:* that is about 4–8 LLM calls per ingested episode. On a phone with cloud models it is slow and costs real money. The framework must allow batching (every N turns) and show the cost on the card.

### 3.5 Summaries, decay, and graph retrieval
- **ConversationSummaryBuffer:** keep raw recent turns up to a token limit and fold the overflow into a running summary.
- **Recursive / hierarchical summaries** (Wang et al. 2023): summarize chunks, then summarize summaries.
- **MemWalker** (arXiv 2310.05029): build a summary tree up to a root. At query time the LLM *navigates* down (or back up) to a leaf. That needs a model-callable drill-down tool.
- **Generative Agents** (arXiv 2304.03442): score = recency + importance + relevance, each min-max normalized, weights 1. Recency decays **0.995 per hour since last access**. Importance is 1–10 and LLM-rated. Reflection triggers when the summed importance of recent events crosses a threshold (150 in the paper).
- **Ebbinghaus / ACT-R:** retention ≈ e^(−t/S), where strength S grows with each retrieval. ACT-R base-level activation is ln Σ t_j^(−d), with d ≈ 0.5.
- **HippoRAG** (arXiv 2405.14831): OpenIE graph → link query entities to nodes → Personalized PageRank from those seeds → aggregate node mass per passage.

### 3.6 Android runtimes and stores (versions checked 2026-12-17 against GitHub releases)

| Option | Status | Notes for LastChat Android |
|---|---|---|
| **quickjs-kt** (dokar3) | v1.1.3, 2026-12-07; active | Kotlin API with suspend `evaluate`. `asyncFunction` bridges JS `await` to Kotlin suspend functions. It has `memoryLimit`, `maxStackSize`, `evaluationTimeoutMillis` and `interruptEvaluation()`, and coroutine cancellation interrupts infinite loops. Embeds **upstream QuickJS** (a QuickJS-NG migration was requested and is not planned). **Recommended.** |
| `wang.harlon.quickjs` wrapper 3.2.3 | already in the APK | Zero added size, but I could not verify interrupt or memory-limit APIs, and it has no coroutine bridge. Fine for the highlighter. Not good enough for untrusted plugin code unless its limits check out. |
| QuickJS-NG | v0.18.0, 2026-11-01 | Better-maintained engine with `JS_SetMemoryLimit`, `JS_SetInterruptHandler` and `JS_SetMaxStackSize`. Needs our own JNI binding (~1–2k LOC). Plan B if quickjs-kt stalls. |
| Zipline (Cash App) | 1.28.0, 2026-09-29 | QuickJS plus a signed Kotlin/JS code-loading system. Too heavy and Kotlin/JS-centric for AI-written plugins. |
| Chicory (WASM, pure JVM) | 1.7.5, 2026-03-24 | Works on Android with build-time AOT. The runtime interpreter is slow, and authoring needs a compiler toolchain. Out for v1. |
| WAMR / Wasm3 / Extism | 2.4.6 / minimal maintenance / Chicory-backed on Android | Same authoring burden as WASM. Out. |
| Luau | 0.750, 2026-12-11 | Excellent sandbox, but no maintained Android binding (we'd own the JNI), and agents write JS better. Out. |
| CEL | cel-java v0.16.0 (JVM) | Would run on Android, but it is heavy (protobuf/Guava-era deps) for our needs. **We implement a small CEL subset (LCEL) in `:memory-core`** (~2–3k LOC, total and fuel-bounded). |
| SQLite | `androidx.sqlite:sqlite-bundled` (BundledSQLiteDriver) | The same SQLite on every device, **FTS5 included**, no dependence on OEM SQLite builds. |
| sqlite-vec | v0.1.10-alpha.4 | Brute-force `vec0` with binary quantization. Phase 2 for >50k vectors. **v1 = Kotlin int8 flat scan** (the existing `app/.../rag/VectorEngine.kt` pattern). |

### 3.7 Android platform and Play policy facts that shape the design
- **Google Play, Device and Network Abuse:** no downloading of DEX/JAR/.so from outside Play. Code in a VM or interpreter with only *indirect* Android API access (JS) is allowed, provided it doesn't enable a policy violation. Our scripts run in QuickJS with no Android API access at all, inside an isolated process.
- **WorkManager:** a `CoroutineWorker` is limited to **10 minutes** per execution. `setForeground(ForegroundInfo(...))` promotes it to a foreground service and lifts that limit. `setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)` starts promptly when quota allows, else falls back to normal work.
- **Foreground service types (Android 14+):** declare the type, hold `FOREGROUND_SERVICE_DATA_SYNC`, and call `startForeground(..., FOREGROUND_SERVICE_TYPE_DATA_SYNC)`. Play Console needs a **`dataSync` declaration** with a description and a **video showing the user starting** the transfer (import/export/backup counts).
- **Android 15 `dataSync` timeout (we target SDK 36, so it applies):** all `dataSync` foreground services **share a rolling 6 h per 24 h budget**. When it runs out, `Service.onTimeout(startId, fgsType)` fires and the service must stop within seconds or **the process crashes**. The budget **resets when the user brings the app to the foreground**.
- **Starting foreground services from the background is restricted** (Android 12+). Long jobs must be started while LastChat is visible, as a direct result of a tap. That fits "user-initiated" import, rebuild and ingest.
- **OEM battery managers** (Xiaomi Autostart/Battery saver, Samsung "sleeping apps", OnePlus deep optimization) can defer or kill WorkManager jobs, and apps can't override them silently. The user has to change settings (dontkillmyapp.com documents the steps per brand). Play restricts `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` to narrow use cases, so **we deep-link to settings instead of requesting it**.

---
## 4. Architecture: memory systems as first-class providers

### 4.1 Module layout (Android-only)

~~~
:memory-core      pure Kotlin/JVM library (no android.* imports → the lcmem CLI + tests run on desktop JVM)
  provider/       MemoryProvider, MemoryProviderSetting, MemoryProviderManager, PresetRegistry
  store/          PluginStore API (blocks, docs, records, graph, kv, sumtree), MemoryWriteJournal, UndoLog, PreviewArea
  search/         Fts5Search, VectorIndex (int8 flat scan), HybridRanker (RRF/MMR/decay), GraphAlgos (BFS, PPR, label-prop)
  pipeline/       Lcel (CEL subset), PipelineInterpreter, OpCatalog
  agent/          AgentLoopRunner, StepCheckpointer, UserLimits (optional), LoopNotice, EvidenceOp (optional)
  jobs/           JobEngine (queue, leases, slices, idempotency), CostLedger, Estimator
  pack/           MemoryPack (.lcmempack) writer/reader, CanonicalRecords, ChunkRenderer, DirectImporter, IngestPlanner, PackCrypto
  packages/       LcmemLoader, ManifestValidator, CapabilityInference, PermissionDiff, Signature (ed25519, label only)
  budget/         PromptContribution, ContributionPacker (wraps MemoryContextPlanner logic)
  script/         ScriptRuntime interface (host-op RPC protocol)
:memory-android   Android adapters
  db/             BundledSQLiteDriver-backed PluginStore (memory_plugins.db, WAL)
  work/           MemoryJobWorker (CoroutineWorker), ForegroundJobNotifier, constraints, OEM-killer detector
  script/         MemoryScriptService (android:isolatedProcess="true", android:process=":memscript") + quickjs-kt + AIDL bridge
  legacy/         lastchat.legacy op family → today's MemoryRepository / MemoryConsolidationWorker / MemorySearchService (presets 1 & 2)
:app              UI: preset picker, Review Card, Memory page inspectors, Background screen, Memory Pack flows
~~~

Why `:memory-core` stays free of Android imports even though there's no iOS: the `lcmem` CLI (§12), golden tests and CI replay run on a plain JVM in seconds, without an emulator. That is the single biggest lever for coding-agent authoring quality.

### 4.2 The interface (mirrors `Provider<T : ProviderSetting>`)

~~~kotlin
// :memory-core. Stateless like Provider; all state lives in PluginStore (or, for presets 1–2, today's Room tables) via ctx.
interface MemoryProvider<S : MemoryProviderSetting> {
    val descriptor: MemoryProviderDescriptor     // id, version, permissions, declared profile (latency/cost), views, tools, agents, pack mappings

    // SEND PATH: may do anything it declared (search, embed, LLM, network). The host never blocks the UI on it,
    // shows a "Recalling…" chip with Skip, and applies only the user's optional max-wait.
    suspend fun onPromptBuild(s: S, ctx: PromptBuildContext): List<PromptContribution>

    fun onToolSchema(s: S, ctx: ToolSchemaContext): List<MemoryToolSpec>
    suspend fun onToolCall(s: S, ctx: ToolCallContext, name: String, args: JsonElement): ToolResult

    // BACKGROUND: journaled jobs on the JobEngine.
    suspend fun onTurnComplete(s: S, ctx: JobContext, turn: TurnRef): JobOutcome
    suspend fun onSessionStart(s: S, ctx: JobContext, session: SessionRef): JobOutcome = JobOutcome.Noop
    suspend fun onSessionEnd(s: S, ctx: JobContext, session: SessionRef): JobOutcome = JobOutcome.Noop
    suspend fun onCompaction(s: S, ctx: JobContext, dropped: MessageRange): JobOutcome = JobOutcome.Noop   // = Hermes on_pre_compress
    suspend fun onSleep(s: S, ctx: JobContext, window: SleepWindow): JobOutcome = JobOutcome.Noop
    suspend fun onSourceRetracted(s: S, ctx: JobContext, msgs: Set<MessageId>, reason: RetractReason): JobOutcome
    suspend fun onAppEvent(s: S, ctx: JobContext, e: AppEvent): JobOutcome = JobOutcome.Noop  // app_hidden, app_start, conversation_left (needed for RikkaHub 1:1)
    // Agents are declared data (descriptor.agents); AgentLoopRunner drives them on their triggers.

    // USER-FACING
    fun onInspect(s: S, ctx: InspectContext): List<InspectorView>
    suspend fun onManualEdit(s: S, ctx: JobContext, edit: ManualEdit): EditResult

    // PORTABILITY (§9)
    suspend fun onPackExport(s: S, ctx: ExportContext): PackExport
    suspend fun onPackImportDirect(s: S, ctx: JobContext, pack: PackReader, plan: ImportPlan): ImportReport
    suspend fun onMigrate(s: S, ctx: JobContext, from: SemVer, to: SemVer): MigrationReport
}
~~~

- **One implementation path for everything.** `PackagedMemoryProvider` serves every package, including all 4 presets. It interprets pipelines, runs agents, and forwards `script.call` to the isolated script service. `RemoteMemoryProvider` serves MCP/HTTP packages.
- Presets 1 and 2 are ordinary packages whose ops happen to be the `legacy.*` family (§4.8.1). Any other package may request that family too, and the card shows it.
- `MemoryProviderSetting` is a `@Serializable sealed class`: `Packaged(packageId, version, hash, grantedPermissions, userConfig, overlay, userLimits)` | `Remote(...)`.

### 4.3 Hook contract table (defaults, not deadlines)

| Hook | When | Path | What the host guarantees | On failure |
|---|---|---|---|---|
| `onPromptBuild` | each send | send path, **off the UI thread** | Runs everything the package declared (LLM calls included). "Recalling…" chip with **Skip**. Waits as long as the package needs, unless the user set *max wait* | Throw / crash / watchdog → this system contributes nothing this turn. Badge + "View error". Reply still sends |
| `onToolSchema` | each send | send path | — | No tools from this system this turn |
| `onToolCall` | model calls a memory tool | in-turn | Journaled writes with Undo | Structured error to the model. Never thrown into generation |
| `onTurnComplete` | after a turn is **settled** (§8.3) | background job | Resumable, checkpointed | Retry with backoff (package-configurable, default ×3), then badge |
| `onSessionStart/End` | new chat / idle / closed | background | same | same |
| `onAppEvent` | `app_hidden`, `app_start`, `conversation_left` | background | Delivered at most once per event | same |
| `onCompaction` | host trims history | background; compaction waits for it (watchdog-bounded) | The dropped range stays readable until the hook finishes | Compaction proceeds; `onSourceRetracted` later |
| `onSleep` | maintenance window (the user's constraints: charging / Wi-Fi / idle, if set) | background | — | Skip; catch up on app open |
| `onSourceRetracted` | edit / regenerate / branch / delete | background, high priority | Host default hides fully-retracted items if unhandled | same |
| `onInspect` / `onManualEdit` | Memory page | UI → job | Generic raw view if it fails | Edit saved raw, flagged "needs reprocess" |
| **agent run** | its triggers (§5.8) | background | Step checkpoints, live notification, run history, Undo run | Stop with the reason shown; committed steps kept (and undoable) |
| **pack import** | user confirms | background (Long job) | Resumable chunk cursor, source untouched, Undo import | Pause at the failing chunk; report |

**The only host timer is the watchdog** (§5.6). It fires on *no progress*, never on "slow". Everything else is a default the package can change in its manifest or the user can change in *Limits*.

### 4.4 Scopes and isolation

Scope keys (the same six scopes as the earlier research, now a plain convention, not a lock):

| Scope | Key | Example |
|---|---|---|
| `conversation` | conversationId | rolling summary of this chat |
| `character` | assistantId | Letta "persona" block |
| `persona` | userPersonaId | "who I am when I roleplay as Rowan" |
| `relationship` | assistantId × personaId | Letta "human" block for this pair |
| `world` | worldId / lorebookId | Graphiti world graph shared by several characters |
| `user` | the single real user | Hermes USER.md (global profile) |

- Every collection, block and graph declares **which scopes it lives in**. Every host query is compiled with `WHERE plugin_id = ? AND scope_key IN (:granted)`. There is no code path a plugin can use to omit it.
- **Cross-chat access** is a declared scope (shown on the card). `chat.history: same_assistant` lets `conversation_search` see this assistant's other chats. `all_assistants` sees everything (orange tier).
- **👻 Temporary chat:** no plugin hooks run except `onPromptBuild` (read-only). Nothing is written.
- **Fiction/real frame:** every item carries a host-stamped `frame` (`real` / `fiction:<worldId>`) from the chat's mode. Packages decide how to use it. The optional user toggle "Ask before saving fiction-chat facts about the real me" adds a chip. It's off by default.
### 4.5 Composition: as many systems as you want, in an explicit order
- An assistant can run **any number of memory systems**, and **all of them may write**. Example: LastChat Advanced for episodes, plus a custom Graphiti package for a fantasy world, plus a remote Mem0.
- **Order is explicit.** *Memory → Systems* lists them top to bottom, and you drag to reorder. On send, `onPromptBuild` runs in parallel, and contributions are **packed in list order** (top = higher priority when the context is tight). After a turn, background hooks run in list order per scope, so later systems see earlier systems' writes. Tools from all systems are offered. If two systems expose the same tool name, the host prefixes the lower one (`graph__search_memory`) and shows that on the card.
- **Overlaps are shown, not forbidden.** If two systems both write after every turn, the card says *"Mira already has LastChat Advanced writing after each turn; adding Mem0 means ~2 extra AI calls per turn and possible duplicate facts."* You decide.
- The "one writer" rule from v0.2 is gone. Duplicates are the user's trade-off to make, and Undo plus the per-system Memory page sections make them fixable.

### 4.6 Token budget (the context window is physics, not a rule)
- The host packs every contribution into the model's real context window, using LastChat's existing planner logic (`selectSmartMemoryContext`: the last 4 messages are protected, and the memory share follows `ContextPriority`: 0.20 / 0.40 / 0.65). Order follows §4.5.
- A package may declare `maxTokens` per contribution as **its own** choice. The user may set an optional per-system token cap. There's no host cap beyond "it has to fit."
- Contributions declare `cache: FROZEN_PER_SESSION | PER_TURN`. Frozen ones go into the stable system prefix so prompt caching keeps working (Hermes-style). Per-turn ones go into a late context message.
- When something doesn't fit, the Memory meter in the context-usage sheet shows *what was dropped and why*. That's transparency, not a silent cut.

### 4.7 Declared cost and latency profile (transparency instead of bans)
Every manifest has a `profile:` block that the card renders verbatim. The host measures reality and shows *"declared vs measured"* after a week:
~~~yaml
profile:
  send_path:   { llm_calls: 1, network: false, expected_ms: [800, 1600] }    # shown as "⏱ Before each reply"
  after_turn:  { llm_calls: 1, expected_ms: [2000, 6000] }
  background:  { agent_runs_per_day: "1–3", llm_calls_per_run: "6–15" }
  prompt_tokens: [600, 1800]
~~~
- If the measured numbers drift above the declared ones by more than 2×, the card gets a ⚠ *"uses more than its author says"* line. Nothing is blocked.
- Euro estimates use the user's own provider pricing when known, and show "price unknown" otherwise.

### 4.8 Built-in Memory System Presets (exactly 4)

| # | Preset (id) | What it is | Source of truth | Extra AI calls |
|---|---|---|---|---|
| 1 | **LastChat Basic** (`lastchat.basic`) | Core memories the model saves with tools; all of them (or RAG-retrieved ones) in every chat | LastChat `72dc8bd7` | 0 (optional `search_memory` subagent) |
| 2 | **LastChat Advanced** (`lastchat.advanced`) | Basic + episodic summaries per conversation + hybrid RAG + recent chats | LastChat `72dc8bd7` | 1 per finished conversation |
| 3 | **Hermes Notes** (`lastchat.hermes`) | `MEMORY.md` + `USER.md` char-limited entry blocks, one `memory` tool, frozen snapshot | Hermes Agent v1.0.6 | 0 |
| 4 | **RikkaHub Memory** (`rikkahub.memory`) | Markdown file library, versioned file tools, background "Dreaming" agent | RikkaHub master `52c54de` / 3.4.0 | 1 agent run (≤ 32 steps, upstream's own constant) per idle pause |

**How presets ship:** each is a bundled `.lcmem` in the APK, LastChat-signed (which only drives the "Verified · LastChat" label). It goes through the same loader, Review Card, Memory page and Memory Pack code as any community package. Picking, *Customize* (a config overlay that survives preset updates) and *Duplicate & Customize* (a fork into your own package with `based_on` set) work as in v0.2. The constants below (50, 30, 0.45, 2 minutes, 32 steps…) are **the presets' own faithful defaults**, exposed as config. They are not framework limits, and the user may change any of them.

**Default for existing users:** the app reads today's assistant flags and selects the matching preset and config, so **nothing changes on upgrade**. `enableMemoryConsolidation` maps to Advanced. Everything else with `enableMemory` on maps to Basic, with `retrieval`, `recent_chats` and `search_tool` taken from the flags.

> **Interpretation note (please confirm, §14 #1).** LastChat's UI shows five modes (*Off, Basic, Basic + Recent Chats, Basic + RAG, Advanced*). In code they are one store (Core) with config switches, plus one real second system (episodic consolidation). So "the 2 memory systems" = **Basic** (3 UI modes as config) and **Advanced**. An alternative reading is "Core memory" vs "Episodic memory" (the two tabs on the Memory page). That would give the same two presets under different names.

#### 4.8.1 Preset 1: LastChat Basic (`lastchat.basic`), verified against LastChat HEAD `72dc8bd7`

**Data (today's Room tables, used in place, no migration):**
- `memoryentity` (`data/db/entity/MemoryEntity.kt`) has columns `id` (autoinc), `assistant_id`, `content`, `embedding` (legacy JSON floats), `embedding_blob`, `embedding_model_id`, `type` (`MemoryType.CORE = 0`), `last_accessed_at`, `created_at`.
- Embeddings are built on write (`MemoryRepository.addMemory / updateContent`) and cached in the embedding cache. `embedMissingMemories` / `regenerateEmbeddings` back-fill them.

**Settings it exposes** (today's `Assistant` fields in `data/model/Assistant.kt`, now preset config):

| Config | Today's field | Default today | UI label (`strings_ui_locale.xml`) |
|---|---|---|---|
| on/off | `enableMemory` | false | "Memory" |
| `retrieval: all / rag` | `useRagMemoryRetrieval` | **true** (so a freshly enabled assistant is in *Basic + RAG*) | "RAG Memory Retrieval: Smart context-based memory retrieval" |
| `rag.threshold` | `ragSimilarityThreshold` | 0.45 | — |
| `rag.limit` | `ragLimit` (> 50 means unlimited, 9999) | 10 | — |
| `rag.include_core / include_episodes` | `ragIncludeCore` / `ragIncludeEpisodes` | true / true | — |
| `recent_chats` | `enableRecentChatsReference` | false | "Reference Recent Chats" |
| `search_tool` | `enableMemorySearchTool` | false | "Memory search tool" |
| `context_priority` | `contextPriority` | — | CHAT_HISTORY / BALANCED / MEMORIES |

Mode labels (`getMemoryMode()` in `AssistantMemorySubPage.kt`):
- *Basic*: "All memories sent to model in every conversation"
- *Basic + Recent Chats*: "Adds titles and timestamps of recent conversations"
- *Basic + RAG*: "Smart memory retrieval based on conversation context"

**Send path** (`service/ChatService.kt` ≈ L1620–1665, then `GenerationHandler.buildMessages` ≈ L1284):
1. **`retrieval: all`:** `memorySnapshot.filter { it.type == 0 }.take(50)`. These are Core memories only, in DAO order. `getMemoriesOfAssistantFlow` has **no `ORDER BY`**, so in practice that's insertion order. ⚠ **Pre-existing bug, reproduced 1:1 and flagged:** after 50 Core memories, the newer ones are silently never injected, even though the UI says "All memories". The preset reproduces it by default for fidelity. The config `all.limit` / `all.order` lets users fix it (§14 #2).
2. **`retrieval: rag`:** the query is the **last user message text**. `MemoryRepository.retrieveRelevantMemories(limit = ragLimit, threshold, includeCore, includeEpisodes)`:
   - **Candidates:** up to `clamp(limit×50, 500, 1000)` Core rows (ordered `last_accessed_at DESC, created_at DESC`), plus episodes.
   - **Core score:** `((cos×0.8 + kw×0.2) × 1.05) + 0.05`, or `0.1 + kw×0.9` when no compatible vector exists (lexical fallback).
   - **Episode score:** `(cos×0.8 + kw×0.2)×0.7 + recency×0.3`, with `recency = 1 / (1 + ageDays/7)`.
   - **Filter, sort and touch:** `MemoryVectorMath.passesRecallThreshold` filters, the top `limit` are kept, and `last_accessed_at` is updated in one transaction.
   - Episodes come back as negative ids.
   - With a blank query it falls back to the first 50 Core memories.
3. **`recent_chats`:** only when the conversation has ≤ 2 messages, it takes up to **3** of this assistant's other conversations **updated today** with non-blank titles. Each becomes a synthetic episodic line `"Participated in conversation: <title>"` (id −1, "Recent episode boost").
4. **Budget:** `selectSmartMemoryContext()` (`MemoryContextPlanner.kt`). It protects the last 4 history messages, gives memory a share of the discretionary pool by `ContextPriority` (0.20 / 0.40 / 0.65) plus any history surplus, and greedily adds candidates while the rendered text fits. The non-smart path guarantees at least 2 memories.
5. **Render** (`renderMemoryContextPrompt()`, verbatim structure):
~~~text
## Memories
These are memories that you can reference in future conversations.
### Core Memories
- [ID: 12] User's name is Julian
### Episodic Memories
#### Today | Yesterday | This Week | Older        (episodicMemoryGroupForDate)
- <episode summary>

## Memory Tool
You are a stateless large language model; you **cannot store memories** internally. To remember information, you must use **memory tools**.
… You can use the `create_memory`, `edit_memory`, and `delete_memory` tools …
**Note:** You can only edit or delete **Core Memories** (which have an ID). Episodic Memories are read-only context.
**Do not store sensitive information.** … act like a personal secretary and **proactively** record user-related information … Name/Nickname · Age/Gender/Hobbies · Plans/To-do items
~~~
   The "Memory Tool" section is emitted only when the model has `ModelAbility.TOOL`. With no memories and no tool ability, nothing is emitted. Each reply is stamped with `UsedMemory` reasons: "Always included" / "Contextually relevant" / "Recent episode boost".

**Tools** (`GenerationHandler.buildMemoryTools()`):
- `create_memory(content)` and `edit_memory(id, content)`. `edit_memory` returns the updated row plus `before_content`.
- `delete_memory(id)`. All three act on Core only.
- **Optional `search_memory(query, limit = 5, time_range?)`** (`MEMORY_SEARCH_TOOL_NAME`, `data/ai/MemorySearchService.kt`). It expands the query into deterministic variants plus "memory subagent" variants on `settings.subagentModelId`, searches stored memories and "actually used" past-chat spans, and synthesizes a compact recall note with fuzzy age labels. Its system snippet tells the model to use it for genuine recall, not every turn.

**UI:** *Assistant → Memory*. It has Core / Episodic tabs, sort (Newest / Oldest / A–Z), add / edit / delete, "Re-embed all memories?", test retrieval, and embedding status.

**As a package:**
- Storage is `external: lastchat.room`.
- `prompt_build` = `legacy.select(mode)` → `legacy.render` → `emit.contribution(slot: MEMORY_SECTION, cache: PER_TURN)`.
- The tools map to `legacy.core.create/edit/delete` and `legacy.search_memory`.
- Views are `list` (Core) and `timeline` (Episodic).
- Pack export maps Core → `fact` (statement = content) and episodes → `episode`.

#### 4.8.2 Preset 2: LastChat Advanced (`lastchat.advanced`), verified against LastChat HEAD `72dc8bd7`
Everything in Preset 1, plus:
- **Activation, exactly as today:** turning on "Advanced Memory: Form episodic memories from conversations" sets `enableMemory = enableMemoryConsolidation = enableRecentChatsReference = useRagMemoryRetrieval = true`. While it's on, the Recent Chats switch is locked on. Turning RAG off turns Advanced off. The preset's config keeps these couplings by default.
- **Data:** `chatepisodeentity` (`ChatEpisodeEntity.kt`) has `id, assistant_id, content (summary), embedding, embedding_blob, embedding_model_id, start_time, end_time, last_accessed_at, significance (default 5), conversation_id` and indices `(assistant_id, end_time)`, `(conversation_id)`. There is **one episode per conversation**: re-consolidation overwrites the same row and invalidates its cached embedding.
- **Trigger** (`ChatService.emitGenerationDone → enqueueAutomaticMemoryConsolidation`, normal-persistence chats only):
  - `MemoryConsolidationWorker.enqueueForConversation` is called with a delay from `decideMemoryConsolidation()` (`MemoryConsolidationPolicy.kt`): **< 4 meaningful messages** → not worthwhile (marked reviewed); **≥ 8** → immediately; otherwise after `consolidationDelayMinutes` of idle (default **30**, clamped to 0–1440).
  - There's also a **6-hour periodic** catch-up worker (`LastChatApp.kt`) and a catch-up enqueue in `ChatService`.
- **Model:** `settings.summarizerModelId ?: assistant.backgroundModelId ?: settings.chatModelId`, with the summarizer generation params.
- **Input:** the messages after `contextSummaryUpToIndex` (the context summary is prepended when present), user/assistant text only, last **30** (`MAX_MESSAGES_PER_EPISODE`).
- **Prompt (verbatim):**
~~~text
Analyze this conversation and create one episodic memory.

**Context Summary (from earlier messages):** …   **New messages:**     (only when a summary exists)
1. **Summary**: Concisely describe what happened in under 100 words.
2. **Significance**: Rate its emotional impact or long-term importance from 1 to 10.

Conversation:
user: … / assistant: …

Output JSON only:
{ "summary": "...", "significance": 5 }
~~~
- **Write:**
  - It parses `{summary, significance}` (default significance 5) and embeds the summary.
  - Inside one transaction, it re-reads the conversation and **aborts if it changed** (`sameMemorySnapshotAs`), then upserts the episode.
  - It updates the assistant's `lastConsolidationTime / lastConsolidationResult` and retries up to 3×.
- **Pruning:** episodes older than **30 days** that haven't been accessed for **7 days** are deleted (`pruneOldEpisodes`, `EPISODE_RETENTION_DAYS = 30`).
- **Retrieval:** episodes reach the prompt only through RAG (recency-weighted score above) or `search_memory`. They're read-only to the model. **Core memories are still never auto-extracted.** They come only from model tool calls or the user.
- **As a package:**
  - Preset 1 plus `hooks/turn_complete.yaml` = `legacy.consolidation.schedule(policy)` and an `on_sleep` hook that runs the 6-hour catch-up.
  - The worker logic is wrapped as-is through `legacy.*` ops.
  - Card: *"1 AI call per finished conversation on your summarizer model."*

#### 4.8.3 Preset 3: Hermes Notes (`lastchat.hermes`), faithful to Hermes Agent v1.0.6
- **Stores:**
  - `USER.md` (target `user`, 1,375 chars, title "USER PROFILE (who the user is)"), scope `user`, shared by all assistants by default.
  - `MEMORY.md` (target `memory`, 2,200 chars, title "MEMORY (your personal notes)"), scope `character` (per assistant).
  - Both limits are config. A `scope` config can make `MEMORY.md` global, Hermes' single-agent behavior. Per-assistant is the default because LastChat has many characters, and a shared notebook would mix them. That's a deliberate, visible deviation (§14 #3).
- **Custom named blocks (optional LastChat extension, off by default so the default is pure Hermes):** `extra_blocks: [{ target: world, title: "WORLD (setting notes)", limit: 3000, scope: world }]`. Each extra block adds its value to the `target` enum and renders as its own `═` block.
- **Prompt:** at session start, each non-empty store renders exactly like `_render_block`:
~~~text
══════════════════════════════════════════════
USER PROFILE (who the user is) [62% — 853/1,375 chars]
══════════════════════════════════════════════
Name: Julian. Lives in Oradea.
§
Prefers short answers in English.
~~~
  `cache: FROZEN_PER_SESSION`. A session is a LastChat conversation, so the snapshot is taken when the conversation opens. Writes persist immediately but show up in the prompt from the next conversation on, like Hermes.
- **Tool:** one `memory` tool.
  - `action: add | patch | remove`, or `operations: [...]` for a batch. `target`, `content`, `old_text`.
  - `patch` needs a unique `old_text` span, keeps the rest of the entry, and rejects an empty `content` with the `PATCH_DROP_HINT`.
  - `remove` deletes the whole entry that contains `old_text`.
  - `replace` returns Hermes' "not available; use 'patch'" error.
  - An exact duplicate `add` returns "no duplicate added".
  - Over-limit writes **error** with the current usage and entries. Success is terminal ("Write saved. This update is complete — do not repeat it.").
- **`session_search(query)`:** `chat.search` (FTS) over this assistant's past chats.
- **Hermes' optional safety, as user toggles:**
  - `write_approval` = "Ask me before memory changes" (off).
  - Content scan = flag by default, block if the user opts in (§2.3).
- **Ops:** `block.*` with `entry_separator: "\n§\n"`, `style: hermes`, `on_limit: error`.
- **View:** `blocks` with the usage meter and `§` entries as editable rows.
- **Pack:** `block` kind with `entries[]`.

#### 4.8.4 Preset 4: RikkaHub Memory (`rikkahub.memory`), literal 1:1 port of upstream master `52c54de` (2026-12-15), release 3.4.0

**Storage** (`MemoryFileEntity`, table `memory_file`, PK `(assistant_id, path)`, plus `content` and `updated_at`):
- **Memory id:** `assistant.memoryId` = the assistant id, or `"__global__"` when **Global Memory** (`useGlobalMemory`) is on.
- **Versioning:** a file's `version` = first 12 hex characters of SHA-256(content). Every write takes `if_version` for optimistic locking: `"new"` to create, `null` for unchecked UI edits. A repository-wide `Mutex` serializes read-check-write.
- **Path rules** (`MemoryFile.normalizePath`):
  - Absolute, ends in `.md`, ≤ 128 chars.
  - No control characters or `\`, and no blank, padded or dot-prefixed segments.
- **Size:** `MAX_BYTES = 48 KiB` per file. Only writes that would *grow* an oversized file are rejected, so migrated files can shrink.
- **File format:** YAML frontmatter with `name` (follows the path), `title`, `description` (< 150 chars, one line), `aliases`, then Markdown lines `- [stated] …`. The UI hides the `[stated]` marker (`displayBody`).
- **Layout:** `/profile.md` (< 300 words) · `/preferences.md` · `/topics/<domain>.md` · `/areas/<name>.md` · `/people/<name>.md`. `[[name]]` links between files.
- **Progress table:** `memory_consolidation(conversation_id PK → conversationentity ON DELETE CASCADE, consolidated_at)`. Upstream keeps it as a separate table because a conversation's own row is rewritten on every save.

**Prompt** (`ChatRequestFactory`: appended to the system prompt right after the assistant's own prompt when `enableMemory`; `buildMemoryPrompt(files)`):
~~~text
<memory_system>
You have a memory store that persists across conversations, made up of Markdown files. It is written for your future self: …
## Current memory
<profile version="3f9a…">…full /profile.md…</profile>
<preferences version="new">(empty)</preferences>
<memory_listing>
/topics/food.md | Food the user likes and avoids | aliases: diet | updated: 2026-12-10
</memory_listing>
…MEMORY_SYSTEM_RULES: when to read · how to apply · when to write (by default don't; only on explicit "remember/forget") · never store …
</memory_system>
<memory_format> … file structure · layout · the [stated] test · calibration · sensitive information · editing rules … </memory_format>
~~~
The preset bundles `MEMORY_FORMAT_PROMPT`, `MEMORY_SYSTEM_INTRO`, `MEMORY_SYSTEM_RULES`, `MEMORY_CONSOLIDATION_INTRO`, `MEMORY_CONSOLIDATION_WORKFLOW` and `MEMORY_FULL_REVIEW_PROMPT` **verbatim** as `prompts/*.md`, with upstream's commit hash in the package README so drift is detectable.

**Tools** (`MemoryTools.kt`; the same set goes to the chat model and the Dreaming agent, `ChatToolFactory` adds them when `enableMemory`):

| Tool | Params | Behavior |
|---|---|---|
| `memory_read` | `path: string[]` (≤ 20; a bare string is accepted) | `files[{path, version, content}]`, `not_found[]` |
| `memory_write` | path, content, if_version | Create (`"new"`) or overwrite whole file |
| `memory_str_replace` | path, old_str, new_str, if_version | `old_str` must match exactly once; empty `new_str` deletes (whole line incl. newline) |
| `memory_append` | path, content, if_version | Append one line |
| `memory_delete` | path, if_version | Whole file ("only when the user explicitly asks to forget a whole topic") |
| `memory_list` | path_prefix? | `files[{path, size, updated_at}]` |

- **Conflicts** return `current_version` + `current_content`, so the model can merge and retry in the same turn.
- **`MemoryContentGuard`** rejects any write containing a checksum-valid Chinese ID number, a US SSN pattern, or a Luhn-valid 15–19 digit card number. The rejection message tells the model to explain this to the user in one sentence.
- **Port note:** the guard is upstream behavior, so the 1:1 preset keeps it on. In LastChat it's a *preset config* (`content_guard: true`), not a framework rule. Forks can turn it off.

**Dreaming: background consolidation** (`MemoryConsolidationScheduler` + `MemoryConsolidator`), which maps onto `agent_loop`:
- **Trigger:** `onTurnFinished` marks the conversation pending. The agent runs after **2 min idle** (`idleDelay`), or immediately at **≥ 6 pending turns** (`maxPendingTurns`), on **app hidden** (`ON_STOP`), on **conversation left**, and on **app start** (`resumePending`). There's also manual **"Dream now"** (`organize` = all pending + a **full review** of the whole store).
- **Failure:** no automatic retry until the next turn finishes or the user taps Retry.
- **Forks:** forked conversations are marked consolidated so copied turns aren't processed twice.
- **Agent:** the system prompt is `buildMemoryConsolidationPrompt(fullReview)`, and the input is `buildMemoryConsolidationInput`: pinned files, the listing, then per conversation `<conversation id title><recent_context>…</recent_context><new_turns>…</new_turns></conversation>`.
- **Agent tools:** the six memory tools, plus `conversation_search` and `conversation_read`, scoped to the assistants that share this memory.
- **Upstream constants, kept as preset config defaults:**
  - `MAX_STEPS = 32`; ≤ **8** conversations per run, scanning ≤ 50.
  - ≤ **12** turns per conversation; transcript ≤ **60,000** chars.
  - Recent context: **6** messages × 500 chars. User messages up to 8,000 chars, assistant messages up to 2,000.
  - A **7-day** pending window: older chats are never back-filled.
  - Progress is advanced per conversation in `memory_consolidation`.
- **Model:** `settings.memoryModelId` (must support tools) → `fastModelId` → the conversation's chat model. One session id is used across steps, for provider-side caching.
- **Keep-alive:** when the app isn't visible at turn end, it acquires `MemoryDreamForegroundService` (`foregroundServiceType="dataSync"`, notification "Dreaming · Turning your chats into memories"). It's started while the chat-generation FGS is still alive. If Android refuses, it just runs without keep-alive.
- **Settings and UI:**
  - **Settings:** `Assistant.enableMemory` ("Memory"), `useGlobalMemory` ("Global Memory"), `autoConsolidateMemory` ("Auto dream", default **true**), `Settings.memoryModelId`.
  - **Memory page:** sections *You / Topics / Areas / People*, file editor (title, description, aliases, body), "Dream now", "New turns waiting: %d", "Dreaming failed: %s", "Nothing new to remember", "Memory updated: %s".
- **"Reference Recent Chats" upstream** is now **tools** (`recent_chats(limit ≤ 30)`, `conversation_search`), not prompt injection, so prompt caching keeps working.

**Framework additions this 1:1 port needed** (they make the framework more expressive for everyone):
- A `doc` storage family: path-addressed Markdown docs with content-hash versions and `if_version` CAS.
- `doc.frontmatter` parsing.
- `chat.read(conversation_id, from, n)` and `chat.recent_conversations`.
- The agent triggers `idle_after_turn(2m)`, `pending_turns >= N`, `app_hidden`, `conversation_left`, `app_start`.
- An agent option `keepalive: foreground_when_backgrounded` (uses the Long-job FGS path, §8.4).
- A per-conversation `cursor` table helper.

**Differences vs LastChat's fork** (why this is *not* what LastChat has today):

| Aspect | LastChat (fork, presets 1–2) | Upstream RikkaHub now (preset 4) |
|---|---|---|
| Unit of memory | Rows (`memoryentity`, `chatepisodeentity`) | Markdown files with frontmatter (`memory_file`) |
| Tools | `create_memory / edit_memory / delete_memory` (+ `search_memory`) | `memory_read/write/str_replace/append/delete/list` with versions |
| What's injected | Core list (or RAG hits) + episodes, `## Memories` | `/profile.md` + `/preferences.md` in full + a file listing; the model reads the rest on demand |
| Retrieval | Embeddings + hybrid RAG | **No embeddings**. The listing + `memory_read`, plus `conversation_search` (FTS) for the agent |
| Who writes | The chat model proactively ("act like a personal secretary") + episode worker | Chat model **only on explicit request**; a tool-using Dreaming agent does the rest, under the "[stated]" test |
| Background | WorkManager worker, 30-min idle default, 6-h periodic | In-process scheduler, 2-min idle / 6 turns / app hidden, dataSync keep-alive |
| Sharing | Per assistant | Per assistant or **Global Memory** |
| Sensitive data | Prompt says "do not store" | Prompt rules + hard `MemoryContentGuard` |
| Migration | — | 27→28 folded old rows into `/profile.md` as `- [stated] …` and **dropped** `MemoryEntity` (the preset's importer does the same mapping **without** dropping LastChat's tables) |

## 5. Importable package format and runtime

### 5.1 Execution models (all first-class on Android)
| Model | Use it for | Cost |
|---|---|---|
| **Declarative** (YAML pipelines over Kotlin host ops) | 90% of designs: all 4 presets, Letta, Mem0, Graphiti, summary trees, agents | Fastest. The card can be inferred statically, and coding agents write it most reliably |
| **QuickJS scripts** (`scripts/*.js`, isolated process) | Logic the ops can't express: custom scoring, parsers, odd formats | ~0.1–0.3 ms per host call over AIDL. Crash-contained |
| **Remote** (MCP / HTTP) | Mem0 cloud, Zep, Letta server, your own server | Network latency, shown on the card |
| **Mixed** | Any of the above in one package | — |

### 5.2 Recommendation
Declarative first, because it's *faster and easier to show on the card*, not because scripts are second-class. Scripts and remote servers are equally supported and get exactly the same capabilities. The only difference is that a script's access can't always be inferred statically, so its declared permissions are shown as declared, with a "⚙️ Runs custom code · View" link.

### 5.3 The `.lcmem` package
~~~
my-memory.lcmem            (zip; or single-file "my-memory.lcmem.json")
├── manifest.yaml           identity, kind, engine range, permissions, profile (expected latency/cost), storage version
├── storage.yaml            blocks / docs / collections / graph / sumtree declarations + indexes
├── hooks/*.yaml            prompt_build, turn_complete, session_end, app_event, sleep, source_retracted, manual_edit
├── agents/*.yaml           OPTIONAL agent_loop definitions
├── tools.yaml              model-callable tools → ops or pipelines
├── prompts/*.md            prompt templates ({{var}})
├── views.yaml              inspector views
├── pack.yaml               Memory Pack export/import mappings + ingest agent binding
├── migrations/*.yaml       storage version steps
├── scripts/*.js            OPTIONAL ES2023 modules (import "lastchat:host")
├── tests/                  conversations/*.jsonl, golden/*.yaml, packs/*.lcmempack
├── README.md
└── SIGNATURE               optional ed25519 → "Verified author" label only; never gates a capability
~~~

**Manifest:**
~~~yaml
lcmem: 1
id: community.deep-recall
name: Deep Recall
version: 1.0.0
engine: ">=1.0 <2.0"
kind: local                     # local | remote
based_on: lastchat.basic@1.0.0  # set by "Duplicate & Customize" / lcmem fork
description: Re-ranks memories with an AI call before each reply.
author: { name: "…", url: "…" }
storage: { version: 1 }
permissions: { … §7.1 … }
profile:                        # rendered verbatim on the card (§4.7); measured values shown next to it later
  send_path:  { llm_calls: 1, expected_ms: [800, 1600] }
  after_turn: { llm_calls: 0 }
  prompt_tokens: [400, 1500]
config:
  top_k: { type: int, default: 12 }
~~~

**Validation (in-app and in the CLI, same `:memory-core` code)** checks *correctness*, not *taste*:
- JSON Schema for every file.
- Reference checker.
- **Capability inference:** used vs declared. Anything used but undeclared is an error, because the card would lie. Anything declared but unused is a warning.
- A profile sanity check: a send-path LLM call with `send_path.llm_calls: 0` declared is an error, again because the card would lie.
- Tests for the "Tested" badge.

There is **no** rule about how many calls, steps, writers or tokens a design may use.

**Integrity:** the content hash is SHA-256 over canonical sorted entries. Installed packages are immutable. Unsigned packages show "Unverified author", which is a label, not a gate.

### 5.4 The pipeline DSL (LCEL + steps)

**Expressions (LCEL)** are a **CEL subset implemented by us in `:memory-core`** (~2–3k LOC). It covers literals, field access, arithmetic, comparison, `&& || !`, ternary, `in`, list/map literals, the macros `map / filter / exists / all` (bounded by input size, so total), and a whitelisted function set: `size lower upper trim contains startsWith endsWith substr join split min max abs exp log pow sqrt now() hours_since(t) days_since(t) duration() norm(list) clamp`. Regex is included (`matches`, `find`, `replace_re`) on a **linear-time engine** (RE2/J semantics, so there's no catastrophic backtracking, which is crash safety, not policy). There are no iteration caps. A genuinely hung evaluation is caught by the watchdog (§5.6).

**Steps:**
~~~yaml
- id: facts                   # result bound as steps.facts
  op: llm.json                # from the op catalog
  with: { prompt: prompts/extract.md, vars: { turn: "= input.turn", summary: "= steps.sum.text" },
          schema: { type: array, items: { $ref: "#/defs/fact" }, maxItems: 10 }, model: memory_slot }
  when: "= size(input.turn.user_text) > 12"      # optional guard
- id: each
  foreach: "= steps.facts"    # no host cap; add `max: n` if YOUR design wants one
  as: fact
  do: [ … nested steps … ]
- id: route
  switch: "= steps.decide.op"
  cases: { ADD: [...], UPDATE: [...], DELETE: [...], NOOP: [] }
~~~

### 5.5 Host op catalog (v1). This is the real API surface

| Family | Ops (all async; each family the package uses must be declared, so the card can show it) |
|---|---|
| `chat` | `chat.window(n)`, `chat.since(cursor)`, `chat.turn()`, `chat.search(query, scope, k, roles, dateRange)` (FTS5 over messages, the Hermes `session_search` / Letta `conversation_search`) |
| `block` | `block.get/list`, `block.append`, `block.replace(label, old, new)` (exact unique match, else `E_NOT_FOUND`/`E_AMBIGUOUS`), `block.insert(label, text, line)`, `block.rewrite(label, text)`, `block.entries(label, sep="§")`, `block.render(labels, style=letta/hermes/plain)`. **Limit enforced on every write → `E_LIMIT` with the current/limit counts** |
| `rec` | `rec.put/get/update/delete(soft)`, `rec.query(filter, order, limit)`, `rec.search(mode=fts/vector/hybrid, query, k, filter, minScore)`, `rec.touch(ids)` (access stats for decay), `rec.history(id)` |
| `graph` | `graph.upsert_node(type, name, attrs, embedName)`, `graph.resolve(name, type, k)` (hybrid candidate search for dedupe), `graph.upsert_edge(src, rel, dst, fact, valid_at, invalid_at)`, `graph.invalidate_edge(id, invalid_at)` (sets `expired_at = now`), `graph.search_edges(hybrid, filter: current/all)`, `graph.neighbors(seeds, depth≤3, fanout)`, `graph.ppr(seeds, damping, iters≤50, maxNodes≤5000)`, `graph.communities(method=label_propagation)` (background only) |
| `sumtree` | `sumtree.leaves_pending(tokenThreshold)`, `sumtree.add(level, span, text, children)`, `sumtree.frontier()` (highest-level cover + recent leaves), `sumtree.children(id)` |
| `llm` | usable from **any** hook, including `prompt_build`, as long as the manifest's `profile` declares it · `llm.text(prompt, vars, model)`, `llm.json(prompt, vars, schema, model)` (validates, 1 repair retry, then `E_SCHEMA`), `embed(texts, source)`. `model` ∈ {`memory_slot` (existing memory-model setting), `chat_model`, `on_device`}. Ids in prompts are auto-remapped to small ints (the Mem0 trick) by `idmap: true` |
| `rank` | `rank.rrf(lists, k=60)`, `rank.mmr(items, lambda)`, `rank.score(items, expr)`, `rank.decay(items, kind=exp/ebbinghaus/actr, params)`, `rank.node_distance(items, center)`, `rank.topk(items, k)`, `rank.dedupe(items, cosine≥t)` |
| `cortex` | `cortex.decide(gate, text)` → a cheap on-device decision (remember? sensitive? importance). Today it's heuristics; a future Smart Core/MemHead can plug in. Lets packages gate expensive LLM extraction for free, *if they want to*. |
| `text / time` | `text.chunk`, `text.tokens`, `text.template`, `time.now` (fixed per invocation), `time.resolve_relative(text, ref)` |
| `emit` | `emit.contribution(slot, priority, items, maxTokens, truncation, cache)` |
| `net` | `net.request(host, method, path, body, sends:[labels])` for **any** package kind, limited to the domains it declares (all listed on the card) |
| `rec+` | `rec.merge(ids, into, text)` (keeps both histories), `rec.tag(ids, tags)`, `rec.link(a, b, rel)` (A-MEM-style links) |
| `agent` | `agent.run(name, input)` (host-scheduled, can also be awaited from a hook if the author wants), `agent.finish(summary)`; inside agents: `review.flag(item, reason)` (optional "ask the user" helper), `review.summarize_run()` |
| `preview` | `preview.open(import_id)`, `preview.commit(mode=replace/merge)`, `preview.discard()`: used when the user turns on "Preview before going live", or when a package wants its own review step |
| `pack` | `pack.chunks(cursor, n)`, `pack.items(kind, cursor, n)`, `pack.lossiness(target)` (import contexts only) |
| `legacy` | `legacy.select`, `legacy.render`, `legacy.core.create/edit/delete`, `legacy.search_memory`, `legacy.consolidation.schedule/run`, `legacy.export`: today's LastChat memory (presets 1–2). **Any package may request it.** The card shows "Reads/writes LastChat's built-in memory" |
| `doc` | `doc.read(paths[])`, `doc.list(prefix)`, `doc.write(path, content, if_version)`, `doc.str_replace(path, old, new, if_version)`, `doc.append(path, line, if_version)`, `doc.delete(path, if_version)`, `doc.frontmatter(path)`: path-addressed Markdown docs with content-hash versions (needed for RikkaHub 1:1) |
| `chat+` | `chat.read(conversation_id, from, n)`, `chat.recent_conversations(limit, scope)` |
| `evidence` | `evidence.require(quote, sources)`: **optional**. A package that wants quote-checked writes calls it; nothing forces it |
| `script` | `script.call(module, fn, args)`: runs in the isolated `:memscript` process (§5.9), on every Android build |

**JS host API** (every Android build; runs in the isolated `:memscript` process, §5.9): `import { block, rec, graph, llm, rank, chat, emit } from "lastchat:host"`. These are the same ops as promises, bridged with quickjs-kt `asyncFunction`. Network goes through `net` (declared domains only); there's no raw socket access from the isolated process. In `lcmem test` replay mode, `Date.now` / `Math.random` are seeded for reproducibility. A module is loaded once per invocation into a fresh runtime (QuickJS runtime creation is about 1 ms).

### 5.6 Crash isolation backstops (host) and optional limits (user)
These are the **only** host-side mechanisms. All of them protect the app from crashing or hanging. None of them caps a design.

| Backstop | What it does | Why it isn't a nanny rule |
|---|---|---|
| **Watchdog** | If a hook, tool or script makes **no progress** (no op call, no stream token, no step) for 30 s, it's cancelled. Scripts get their isolated process killed. Packages may raise this per hook (`watchdog_s`), and so may the user | It catches hangs, not slowness. A 5-minute agent step that keeps streaming is fine |
| **Isolated script process** | `:memscript`, `isolatedProcess` (§5.9) | A segfault or OOM kills only that process |
| **Per-invocation memory ceiling for scripts** | QuickJS `memoryLimit` default 256 MB, raisable by the manifest | Stops one script from OOM-killing the phone's foreground app |
| **Never on the UI thread** | Every hook runs on IO dispatchers. The send button and streaming never wait on the main thread | — |
| **Hostile-file parsing** | Streaming zip/JSON parsers with decompression-ratio and nesting checks | Zip bombs crash apps. This blocks crashing input, not big input (large packs stream fine) |

**Optional user limits** (*Memory → Limits & safety*; per assistant or global; **all off by default**):

| Limit | Effect when on |
|---|---|
| Daily AI spend for memory (€ or calls) | When it's reached, background memory work pauses with a notification ("Resume today / Raise limit"). Send-path calls are skipped with a chip |
| Max calls / steps per agent run | The run stops cleanly with a "limit you set" reason and stays resumable |
| Max wait before reply | After N ms, the reply sends without the slow system's contribution, which is cached for next turn |
| Ask before deletes / large changes | Matching writes wait in the review queue (the Hermes `write_approval` idea) |
| Protect memories I edited | Systems get `E_PROTECTED` on those items. The run history notes it |
| Block suspected prompt injection | The scanner rejects instead of flagging |
| Background only on Wi-Fi / while charging / overnight | WorkManager constraints |

### 5.7 Example custom `.lcmem` packages (NOT built-in presets)

These are **examples of what users and AI agents can build**, to prove the framework is expressive. They are not shipped as presets (the 4 presets are in §4.8). Each sketch is trimmed but structurally complete, and every op is in §5.5. None needs `scripts/`, though any could use them.

#### 5.7.1 Example custom package: Letta-style editable blocks

~~~yaml
# storage.yaml
blocks:
  - { label: persona, scope: character,    limit: "= config.persona_limit", description: "Who you are. Edit when your self-understanding changes." }
  - { label: human,   scope: relationship, limit: 2000, description: "Facts about the user in this relationship." }
  - { label: notes,   scope: character,    limit: 2200, entry_separator: "§", style: hermes }   # Hermes MEMORY.md mode
collections:
  archival:
    scope: character
    fields: { text: { type: text, required: true }, tags: { type: "list<string>" } }
    index: { fts: [text], vector: [text] }

# hooks/prompt_build.yaml
steps:
  - id: core
    op: block.render
    with: { labels: [persona, human, notes], style: letta }   # <memory_blocks> with chars_current/limit
  - op: emit.contribution
    with: { slot: SYSTEM_PINNED, priority: REQUIRED, items: "= [steps.core]", maxTokens: 2500,
            truncation: TAIL_TRIM_ITEM, cache: "= config.frozen_snapshot ? 'FROZEN_PER_SESSION' : 'PER_TURN'" }

# tools.yaml  (names/params match Letta for 1:1 model behaviour)
- name: memory_replace
  description: "Replace an exact, unique substring in a memory block. Empty new_str deletes."
  params: { label: string, old_str: string, new_str: string }
  op: block.replace          # E_NOT_FOUND / E_AMBIGUOUS / E_LIMIT returned to the model verbatim
- name: memory_insert
  params: { label: string, new_str: string, insert_line: { type: integer, default: -1 } }
  op: block.insert
- name: memory_rethink
  params: { label: string, new_memory: string }
  op: block.rewrite
- name: archival_memory_insert
  params: { content: string, tags: { type: array, items: string } }
  op: rec.put
  with: { collection: archival, value: { text: "= args.content", tags: "= args.tags" } }
- name: archival_memory_search
  params: { query: string, top_k: { type: integer, default: 5, maximum: 20 } }
  op: rec.search
  with: { collection: archival, mode: hybrid, query: "= args.query", k: "= args.top_k" }
- name: conversation_search            # requires chat.history: same_assistant
  params: { query: string, limit: { type: integer, default: 5 } }
  op: chat.search

# hooks/sleep.yaml  (Letta sleep-time agent; needs llm.aux + background.sleep)
steps:
  - { id: recent, op: chat.since, with: { cursor: "= state.sleep_cursor", max_messages: 80 } }
  - id: plan
    op: llm.json
    with: { prompt: prompts/sleep_rethink.md, vars: { blocks: "= block.list()", recent: "= steps.recent" },
            schema: { type: array, maxItems: 6, items: { type: object, properties: {
              label: { enum: [persona, human, notes] }, op: { enum: [replace, insert, rewrite] },
              old_str: { type: string }, new_str: { type: string } } } } }
  - foreach: "= steps.plan"
    as: e
    do:
      - switch: "= e.op"
        cases:
          replace: [ { op: block.replace, with: { label: "= e.label", old: "= e.old_str", new: "= e.new_str" }, on_error: skip } ]
          insert:  [ { op: block.insert,  with: { label: "= e.label", text: "= e.new_str" }, on_error: skip } ]
          rewrite: [ { op: block.rewrite, with: { label: "= e.label", text: "= e.new_str" }, on_error: skip } ]
  - { op: state.set, with: { sleep_cursor: "= steps.recent.cursor" } }
~~~
*Fidelity check:* hard limits ✔ (host-enforced, error not truncation, as in Letta and Hermes) · exact-substring semantics ✔ · frozen snapshot ✔ (Hermes) or live recompile ✔ (Letta) · archival ✔ · recall ✔ · sleep-time ✔ · `read_only` blocks ✔ (an author choice via `editable_by: [user]`). (Pure Hermes behavior is Preset 3, §4.8.3.)

#### 5.7.2 Example custom package: Rolling + hierarchical summaries (SummaryBuffer + recursive + MemWalker)

~~~yaml
storage: { sumtree: { scope: conversation, fanout: 6, leaf_tokens: 2500 } }
# turn_complete
steps:
  - { id: pend, op: sumtree.leaves_pending, with: { tokenThreshold: 2500 } }    # unsummarized raw tokens since last leaf
  - when: "= steps.pend.ready"
    do:
      - { id: l0, op: llm.text, with: { prompt: prompts/leaf.md, vars: { msgs: "= steps.pend.messages" }, model: memory_slot } }
      - { op: sumtree.add, with: { level: 0, span: "= steps.pend.span", text: "= steps.l0" } }
  - { id: full, op: sumtree.full_groups, with: { fanout: 6 } }                   # any level with ≥6 uncovered nodes
  - foreach: "= steps.full"
    as: g
    max: 3
    do:
      - { id: up, op: llm.text, with: { prompt: prompts/merge.md, vars: { parts: "= g.nodes" } } }
      - { op: sumtree.add, with: { level: "= g.level + 1", span: "= g.span", text: "= steps.up", children: "= g.ids" } }
# prompt_build: frontier = the highest-level summaries covering all history except the raw window
  - { id: f, op: sumtree.frontier }
  - { op: emit.contribution, with: { slot: MEMORY_SECTION, priority: HIGH, items: "= steps.f", maxTokens: 1800, truncation: DROP_OLDEST } }
# tools (MemWalker navigation)
- { name: summary_open, params: { node_id: integer }, op: sumtree.children }     # descend; leaves return raw messages via chat.window(span)
# compaction: hook on_compaction guarantees dropped messages are covered by a leaf before the host trims them
~~~

#### 5.7.3 Example custom package: Mem0 (extract → retrieve → ADD/UPDATE/DELETE/NOOP), optional Mem0g graph

~~~yaml
collections:
  memories: { scope: relationship, fields: { text: text, category: text }, index: { fts: [text], vector: [text] },
              history: true, provenance: required }
permissions: { llm: { aux: true, when: [turn_complete], max_calls_per_turn: 2, model: memory_slot } }
# turn_complete
steps:
  - { id: gate, op: cortex.decide, with: { gate: remember, text: "= input.turn.user_text" } }   # LastChat addition: skip chit-chat for free
  - when: "= steps.gate.remember"
    do:
      - { id: ctx, op: chat.window, with: { n: 10 } }                                     # Mem0: last m messages
      - { id: sum, op: rec.get, with: { collection: _state, key: conv_summary } }        # Mem0: rolling summary
      - id: facts
        op: llm.json
        with: { prompt: prompts/mem0_extract.md, vars: { pair: "= input.turn", recent: "= steps.ctx", summary: "= steps.sum" },
                schema: { type: object, properties: { facts: { type: array, maxItems: 8, items: { type: string } } } } }
      - id: cands                                                                          # Mem0: top-s similar per fact (s=10)
        foreach: "= steps.facts.facts"
        as: f
        do: [ { op: rec.search, with: { collection: memories, mode: vector, query: "= f", k: 10 } } ]
      - id: decide                                                                         # ONE batched call (fidelity knob: per_fact)
        op: llm.json
        with: { prompt: prompts/mem0_update.md, idmap: true,
                vars: { facts: "= steps.facts.facts", existing: "= steps.cands.flatten().dedupe()" },
                schema: { $ref: "#/defs/mem0_ops" } }           # [{event: ADD|UPDATE|DELETE|NOOP, id?, text?, old_text?}]
      - foreach: "= steps.decide.memory"
        as: m
        do:
          - switch: "= m.event"
            cases:
              ADD:    [ { op: rec.put,    with: { collection: memories, value: { text: "= m.text" } } } ]
              UPDATE: [ { op: rec.update, with: { collection: memories, id: "= m.id", value: { text: "= m.text" } } } ]
              DELETE: [ { op: rec.delete, with: { collection: memories, id: "= m.id", soft: true } } ]   # soft: history kept, undoable
              NOOP:   []
# prompt_build: rec.search vector k=8 minScore 0.35 → emit CONTEXT_MESSAGE
# tools: search_memory / add_memory / update_memory / delete_memory (OpenMemory names), optional
# Mem0g add-on: graph.resolve + graph.upsert_edge per triplet; conflicting relation → graph.invalidate_edge (soft, as in mem0 PR #4188)
~~~
*Cost:* with the cortex gate, about 0.3–0.6 extra calls per message in a typical chat (most turns are gated out). Without the gate it is 2 per message. Both numbers are printed on the card from the manifest `profile`.

#### 5.7.4 Example custom package: Zep / Graphiti bi-temporal graph + hybrid vector / graph / decay

~~~yaml
storage:
  graph:
    scope: world                        # shared across characters in the same world
    node_types: [Person, Place, Faction, Object, Event]
    edge_fields: { fact: text, valid_at: time?, invalid_at: time?, confidence: float }   # created_at/expired_at are host-managed
    index: { node_name: [fts, vector], edge_fact: [fts, vector] }
  collections:
    episodes: { scope: world, fields: { content: text, ref_time: time }, provenance: required }
permissions: { llm: { aux: true, max_calls_per_turn: 6, batch_every_turns: "= config.batch", model: memory_slot } }
# turn_complete (runs every config.batch turns over the buffered turns)
steps:
  - { id: ep, op: rec.put, with: { collection: episodes, value: { content: "= input.turns_text", ref_time: "= time.now()" } } }
  - id: ents
    op: llm.json
    with: { prompt: prompts/g_entities.md, vars: { episode: "= steps.ep", prev: "= chat.window(4)" }, schema: { $ref: "#/defs/entities" } }
  - id: resolved
    foreach: "= steps.ents.entities"
    as: e
    max: 12
    do:
      - { id: c, op: graph.resolve, with: { name: "= e.name", type: "= e.type", k: 5 } }   # hybrid name search
      - when: "= size(steps.c) > 0 && steps.c[0].score < 0.92"                              # ambiguous → LLM dedupe; exact → reuse
        do: [ { id: d, op: llm.json, with: { prompt: prompts/g_dedupe.md, vars: { e: "= e", cands: "= steps.c" }, idmap: true, schema: { $ref: "#/defs/dedupe" } } } ]
      - { op: graph.upsert_node, with: { type: "= e.type", name: "= e.name", merge_into: "= steps.d.match_id ?? steps.c[0].id_if_exact" } }
  - id: facts
    op: llm.json
    with: { prompt: prompts/g_edges.md, vars: { episode: "= steps.ep", nodes: "= steps.resolved", ref_time: "= steps.ep.ref_time" },
            schema: { $ref: "#/defs/edges" } }   # each edge: src, rel, dst, fact, valid_at?, invalid_at? (relative dates resolved vs ref_time)
  - foreach: "= steps.facts.edges"
    as: f
    max: 16
    do:
      - { id: old, op: graph.search_edges, with: { between: ["= f.src", "= f.dst"], similar_to: "= f.fact", filter: current, k: 5 } }
      - { id: chk, op: llm.json, when: "= size(steps.old) > 0",
          with: { prompt: prompts/g_contradict.md, vars: { new: "= f", old: "= steps.old" }, idmap: true, schema: { $ref: "#/defs/contradict" } } }
      - foreach: "= steps.chk.invalidated ?? []"
        as: oid
        do: [ { op: graph.invalidate_edge, with: { id: "= oid", invalid_at: "= f.valid_at ?? time.now()" } } ]  # Graphiti rule
      - { op: graph.upsert_edge, with: "= f" }

# prompt_build: hybrid retrieval, all on-device, no LLM
  - { id: q, op: chat.turn }
  - { id: v, op: graph.search_edges, with: { query: "= steps.q.user_text", mode: vector, filter: current, k: 30 } }
  - { id: b, op: graph.search_edges, with: { query: "= steps.q.user_text", mode: fts, filter: current, k: 30 } }
  - { id: seeds, op: graph.resolve, with: { name_in_text: "= steps.q.user_text", k: 3 } }
  - { id: n, op: graph.neighbors, with: { seeds: "= steps.seeds", depth: 2, fanout: 25, edges_only: true, filter: current } }
  - { id: fused, op: rank.rrf, with: { lists: ["= steps.v", "= steps.b", "= steps.n"], k: 60 } }
  - { id: scored, op: rank.score, with: { items: "= steps.fused",       # Generative-Agents-style blend
        expr: "norm(item.rrf) + 0.5*item.confidence + pow(0.995, hours_since(item.last_access))" } }
  - { id: top, op: rank.mmr, with: { items: "= steps.scored", lambda: 0.7, k: 10 } }
  - { op: emit.contribution, with: { slot: CONTEXT_MESSAGE, priority: NORMAL, items: "= steps.top", maxTokens: 1200,
        render: "= item.fact + ' (' + time.label(item.valid_at, item.invalid_at) + ')'" } }  # reuses MemoryTimeLabels verbalization

# sleep: graph.communities(label_propagation) + llm.text community summaries (as many calls as the author chooses; the card shows the estimate)
# tool: graph_query(entity, include_history: bool) → neighbors incl. invalidated edges (for "wasn't Kael loyal before?")
# HippoRAG variant: replace steps.n with graph.ppr(seeds, damping: 0.5, iters: 30, maxNodes: 5000) — BACKGROUND-precomputed per seed set
#   or run PPR on the send path directly; declare expected_ms (large graphs get slow, and the card + measured latency show it)
~~~
*Fidelity check:* four time fields ✔ (two plugin-set, two host-set) · invalidate-not-delete ✔ · entity resolution ✔ · RRF/MMR/node distance ✔ · BFS ✔ · communities ✔ (background) · decay blend ✔ · PPR ✔ (size-guarded). *Honest gap:* Graphiti's cross-encoder reranker isn't in v1 (no on-device cross-encoder). MMR + RRF stand in, and a `rank.cross_encoder` op could later use the LiteRT runtime already planned for MemHead.

#### 5.7.5 Example custom package: Remote provider (Mem0 cloud / Zep Cloud / Letta server / OpenMemory MCP)

~~~yaml
kind: remote
transport: mcp            # reuses McpManager; or: http
mcp: { url: "http://192.168.1.20:8765/mcp/lastchat/sse/julian" }    # OpenMemory
mapping:
  prompt_build: { tool: search_memory, args: { query: "= input.turn.user_text" }, take: "= result.results.map(r, r.memory)", timeout_ms: 800 }
  turn_complete: { tool: add_memories, args: { text: "= input.turn.user_text + '\n' + input.turn.assistant_text" } }
  tools_passthrough: [search_memory, list_memories]            # author's choice; the card lists every passthrough tool
permissions:
  network: { hosts: ["192.168.1.20:8765"], methods: [POST, GET], sends: [chat.current] }
~~~
Remote send-path calls take as long as the server takes. The card shows the declared `expected_ms`, the measured p50/p90 after use, and "Network: 192.168.1.20". The user's optional *max wait* applies, and late results are cached for the next turn. Secrets live in `SecureSettingsStore` and are never visible to the package.

#### 5.7.6 Example custom package: Independent Memory Agent ("Librarian")

~~~yaml
# storage.yaml
collections:
  facts:    { scope: relationship, fields: { text: text, category: text, confidence: float }, index: { fts: [text], vector: [text] }, history: true, provenance: required }
  episodes: { scope: relationship, fields: { title: text, summary: text, start: time, end: time, importance: int }, index: { fts: [title, summary], vector: [summary] } }
blocks:
  - { label: profile, scope: relationship, limit: 1800 }

# hooks/prompt_build.yaml: this author chose a deterministic send path; another author could await agent.run here
steps:
  - { id: p, op: block.render, with: { labels: [profile], style: plain } }
  - { id: f, op: rec.search, with: { collection: facts, mode: hybrid, query: "= chat.turn().user_text", k: 8 } }
  - { op: emit.contribution, with: { slot: SYSTEM_PINNED, items: "= [steps.p]", cache: FROZEN_PER_SESSION } }
  - { op: emit.contribution, with: { slot: CONTEXT_MESSAGE, items: "= steps.f", truncation: DROP_LOWEST_SCORE } }

# agents/librarian.yaml
agent: librarian
model: { slot: memory_agent, fallback: memory_slot }
system_prompt: prompts/librarian.md
triggers:
  - { on: session_end, min_new_messages: 30 }
  - { on: sleep }
  - { on: manual }                                  # "Tidy now"
inputs:
  - { op: chat.since, with: { cursor: "= state.cursor" } }
  - { op: block.get, with: { label: profile } }
  - { op: rec.query, with: { collection: facts, order: "-updated_at" } }
tools:
  - { name: search_facts, op: rec.search, with: { collection: facts, mode: hybrid } }
  - { name: search_chat,  op: chat.search }
  - { name: add_fact,     op: rec.put,    with: { collection: facts } }
  - { name: update_fact,  op: rec.update, with: { collection: facts } }
  - { name: merge_facts,  op: rec.merge,  with: { collection: facts } }
  - { name: delete_fact,  op: rec.delete, with: { collection: facts } }
  - { name: add_episode,  op: rec.put,    with: { collection: episodes } }
  - { name: edit_profile, op: block.replace }
  - { name: ask_user,     op: review.flag }        # optional helper this author likes
  - { name: done,         op: agent.finish }
stop_when: "= agent.called('done')"                 # the author's own stop condition; no host step/cost caps
# OPTIONAL author choices (none are required by the framework):
# evidence: { add_fact: quote }                      # → evidence.require before the write
# limits:   { max_steps: 40 }                        # if the author wants their own ceiling
on_finish:
  - { op: state.set, with: { cursor: "= inputs[0].cursor" } }
  - { op: review.summarize_run }
~~~
The card renders this as: *"Runs an autonomous agent · triggers: after long chats, overnight, on demand · can add, edit, merge and delete facts and edit the profile · no step or cost limit set by the author · author's estimate 6–15 calls per run."* The run history (§6.1 `agent_runs`) shows every change with **Undo this run**.

### 5.8 `agent_loop`: the autonomous memory-agent primitive

An agent is a model with a system prompt, a set of memory tools and triggers. The host runs it as a loop: **ask the model → run the tool calls it makes → feed results back → repeat until the package's `stop_when` is true or the model stops calling tools.**

- **Triggers:**
  - `turn_complete`, `session_end` (min new messages), `idle_after_turn(duration)`, `pending_turns >= N`.
  - `app_hidden`, `app_start`, `conversation_left`.
  - `sleep` (the user's background constraints), `schedule(cron)`, `manual`, `pack_ingest`, `memory_changed` (an opt-in chain).
- **Model slots:** `memory_agent` (a new setting, falling back to the memory/summarizer model), `memory_slot`, `chat_model`, `on_device`, or a named model. The card always names the model.
- **Tools:** any op, pipeline or script function, exposed with JSON schemas. Agents can call `net` for declared domains. Nothing is forbidden that the package declared and the user installed.
- **What the host always provides (the principles, not limits):**
  - **Transparency:** a live notification while running in the background ("Dreaming · step 9 · 7 calls · €0.004 · Pause · Stop") and an in-app chip when foregrounded. Every step, call, token and € goes into the ledger, and every change appears in `agent_runs`.
  - **Control:** Pause / Resume / Stop per run, a global stop, and the user's optional limits (§5.6).
  - **Isolation:** step-level checkpoints (§8.4.3), a lease so two copies of the same agent never run on the same scope at once (correctness, not a cap), CAS writes (`rev` / `if_version`), and the watchdog.
  - **Reversibility:** every write is journaled. *Undo this run* reverts in reverse order, and items changed later by someone else are reported as conflicts instead of being overwritten.
- **Loop notice (informs, never blocks):** if the same agent fires more than 20× in an hour, or repeats an identical tool call 5× in a row, the user gets a notice: *"Librarian seems stuck (same call 5×) · Pause · Keep going · View."* The run continues unless the user acts or set a limit.
- **Concurrency with chat:** agent writes use CAS. If the chat model edits an item mid-run, the agent gets `E_CONFLICT` with the fresh value. There's no lock-out in either direction.
- **Recommended, not required** (taught in the authoring skill): quote-checked evidence for facts (`evidence.require`), `derived` / `depth` metadata for reflections, small batches, an explicit `done` tool, and the author's own step ceiling.

### 5.9 JavaScript escape hatch (first-class, Android-wide)

- **Engine:** `quickjs-kt` (v1.1.3) with `memoryLimit`, `maxStackSize`, `evaluationTimeoutMillis`, and cancellation-driven interrupts. Plan B: QuickJS-NG with our own JNI. We also **move the `eval_javascript` tool onto this runtime**, which fixes its missing limits. Whether to drop the old `wang.harlon` wrapper (and its duplicate ~1.2 MiB per ABI) depends on porting the highlighter. That's left as a cleanup.
- **Process isolation (v1, not deferred):** scripts run in `MemoryScriptService`, declared `android:isolatedProcess="true"` `android:process=":memscript"`. That process has its own throwaway uid, **no permissions, no network, no app files**. A QuickJS segfault kills only that process; the host restarts it and the step fails with `E_SCRIPT_CRASH`.
- **Host calls:** `import { block, rec, graph, llm, rank, chat, emit, state } from "lastchat:host"`. Each call is an AIDL round trip (~0.1–0.3 ms) to the main process, where the **capability check runs**. The script process never holds a DB handle or an API key.
- **Capabilities:** scripts get everything the package declared, through host ops (including `net` for declared domains and `llm`). There's no `quickjs-libc` (`std`/`os`), because the isolated process has no files or sockets anyway. Timers and promises work. `Date.now` / `Math.random` are real, and seeded only in `lcmem test` replay.
- **Viewability:** the card's "⚙️ Runs custom code" pill opens a read-only viewer of `scripts/*.js` with syntax highlighting (the existing `:highlight` module).
- **Play hygiene:** scripts are interpreted with no Android API access, which is explicitly allowed. We never load native libraries or DEX from packages, and the validator rejects packages containing `.so`, `.dex`, `.jar` or `.apk` files.

---

## 6. Inspector Views: every memory system on one Memory page

Plugins don't draw UI. They declare views, and LastChat renders them natively (Material You), so the user can **see, fix and delete** memory whatever system is running.

### 6.1 View types (v1)
| Type | Renders | Edit actions | Used by |
|---|---|---|---|
| `blocks` | text cards with a "1,412 / 2,000" meter; Hermes `§` entries as sub-rows | edit (limit-checked live), clear, pin/protect (user option) | Hermes preset, Letta example |
| `list` | rows from a collection with chosen fields, search box, filters | edit fields (schema-validated), delete (→ trash 30 days), pin, "not relevant" | Mem0, core |
| `timeline` | episodes grouped by day/week (reuses `MemoryTimeLabels`) | edit summary, delete, merge | episodic, summaries |
| `connections` | entity list → entity sheet with current facts and a "history" toggle showing invalidated facts with dates. list-first (a canvas can come later) | correct a fact (= invalidate + new edge), forget entity (cascade soft-delete), merge duplicates | Graphiti, Mem0g |
| `tree` | summary levels, expandable to raw messages | regenerate node (LLM, costs shown), edit | rolling summaries |
| `kv` | key/value settings-style rows | edit | small plugin state |
| `agent_runs` | run log: time, trigger, steps, calls/€, every change with before/after, stop reason | **Undo this run**, undo a single change, "Tidy now", Pause/Stop | any package with agents (RikkaHub Dreaming, Librarian) |
| `preview` | an import or switch the user chose to preview: New / Merged / Conflict, side by side with live | Go live (all/selected), Discard | Memory Pack imports with "Preview" on |
| `docs` | file tree grouped by folder (You / Topics / Areas / People for RikkaHub), Markdown editor with frontmatter fields | edit, rename, delete, "Dream now" | RikkaHub preset |

~~~yaml
# views.yaml
- { id: core, type: blocks, title: "Core notes", source: { blocks: [persona, human] } }
- { id: archive, type: list, title: "Archive", source: { collection: archival }, fields: [text, tags, created_at],
    search: hybrid, actions: [edit, delete, pin] }
~~~
### 6.2 Universal guarantees (host-provided)
- **Delete always works.** It's a soft delete to a 30-day trash, and *Forget permanently* hard-deletes, including vectors and FTS rows.
- **Undo is everywhere:** per change, per agent run, per import, per switch, and per package update (pre-update snapshot).
- **"Why did it say that?"** Today's `UsedMemory` stamp becomes `MemoryCitation(pluginId, itemRef, view)`, and tapping one opens the item.
- **Edits** go through `onManualEdit` when declared. Otherwise the host updates, re-indexes and journals.
- **One search box** covers every FTS-indexed field.

### 6.3 Fallback
If `onInspect` fails or `views.yaml` is broken, the host shows a generic raw view (every block, doc and collection as rows with edit/delete). **The user is never locked out of their own data.**

---

## 7. Permissions and the Review Card (Transparency + User Control)

### 7.1 Permission schema
~~~yaml
permissions:
  data:
    chat:    { read: current_turn | conversation | same_assistant | all_assistants }   # what it can read
    memory:  { scopes: [conversation, character, persona, relationship, world, user] }
    legacy:  read | read_write          # today's LastChat memory tables (presets 1–2 use read_write)
    lorebooks: read                     # optional
  llm:
    send_path:  { calls: 1, model: memory_slot }         # mirrors profile; shown as "⏱ Before each reply"
    background: { model: memory_agent }
  agents: [librarian]                   # autonomous loops (listed with triggers + tools)
  network: { hosts: ["api.mem0.ai"], sends: [chat.current, memory.facts] }
  background: { closed_app: true, long_jobs: [pack_ingest, rebuild], keepalive: foreground_when_backgrounded }
  script: true                          # ⚙️ Runs custom code
  tools_exposed: [memory, session_search]          # to the chat model
  tools_used: [web_search]              # host tools it calls itself, if any
~~~
**Enforcement = honesty.** Every host op checks the declared + user-granted set, so the card can never under-state what a system does. The user can switch individual items off at install or later, for example *network off* or *agent off*. The package then degrades as its manifest describes, or shows "needs X" on its Memory page section.

### 7.2 The card (layout)
~~~
┌─ Deep Recall · v1.0.0 · Unverified author ───────────────┐
│ Re-ranks memories with an AI call before each reply.      │
│                                                           │
│ ⏱ Before each reply   1 AI call · ~0.8–1.6 s · ~€0.0003   │
│ 🔁 After each reply    nothing                            │
│ 🤖 Autonomous agents   none                               │
│ 🌙 While app closed    no                                 │
│ 🧠 Reads               this chat · this assistant's memory│
│ ✍️ Writes              its own memory only                │
│ 🌐 Network             none                               │
│ 🛠 Gives the model     rerank_memories                    │
│ ⚙️ Custom code         no                                 │
│ 📏 Your limits         none set · Set limits…             │
│                                                           │
│ [ Customize… ]                    [ Cancel ]  [ Install ] │
└───────────────────────────────────────────────────────────┘
~~~
- **No risk tiers, no scary banners.** Each line is a fact. Lines that commonly surprise people (send-path AI calls, agents, closed-app work, network, custom code, writing to LastChat's built-in memory) are listed first and in bold. That's ordering for clarity, not a warning level.
- **Updates:** a permission or profile diff re-shows only the changed lines ("Now also: 🌐 api.mem0.ai"), and nothing changes until the user accepts. Version notes come from the package.
- **After a week:** "Declared vs measured" appears under ⏱ and 🔁 (§4.7).

### 7.3 Threats, and what we do about them without nanny rules
| Threat | Response |
|---|---|
| Prompt injection stored in memory ("ignore previous instructions…") | Memory contributions are wrapped as `<memory source="…">` data with a preamble. The scanner **flags** suspicious items with a chip on the Memory page. **Blocking** is a user toggle |
| A package exfiltrates chat data | It can only reach the domains on its card, and only the data kinds it declared. The user saw both at install. Network can be switched off per package |
| An agent wipes or rewrites memory | Undo this run, the 30-day trash, and the "Ask before deletes" toggle for people who want it |
| Runaway cost | Live notification + ledger, the loop notice, an optional daily cap, and the global stop. A one-tap pause is always one notification away |
| Malicious Memory Pack | Hostile-file parsing, data-only packs (they never contain code), chunk wrapping and flagging, an estimate shown before any AI ingestion, and Undo import |
| Malicious script | Isolated process: no files, no network except through declared host ops, no Android APIs |
| Supply chain (package update turns bad) | Hash-pinned installs, diff re-approval, a pre-update storage snapshot, and one-tap rollback |

---
## 8. Storage: one host engine, full power, no raw SQL

### 8.1 Physical layout
A **separate database file** `memory_plugins.db` (BundledSQLiteDriver, WAL). It is kept apart from the Room app DB, so a plugin bug or migration can never block a Room migration, and so backup/export can treat it as a unit. The tables are **fixed and generic**. Plugins declare *logical* schemas, and the host maps them. **No per-plugin DDL ever.**

~~~sql
pkg(id, version, hash, manifest_json, granted_json, state, installed_at)
blk(plugin_id, scope_key, label, value, limit_chars, read_only, rev, updated_at,             PK(plugin_id, scope_key, label))
doc(plugin_id, scope_key, path, content, version, updated_at, rev,                         PK(plugin_id, scope_key, path))   -- RikkaHub-style Markdown files; version = sha256(content)[:12]
cursor(plugin_id, scope_key, conversation_id, position, updated_at)  -- per-conversation progress (RikkaHub memory_consolidation)
rec(plugin_id, scope_key, coll, id, fields_json, f1, f2, f3, f4,   -- up to 4 promoted, indexed fields per collection
    frame, created_at, updated_at, last_access, access_count, deleted_at, rev)
rec_fts USING fts5(text, content='', tokenize='unicode61 remove_diacritics 2')  -- contentless; rowid ↔ rec rowid
vec(rowid → rec|node|edge, plugin_id, scope_key, model_id, dim, q8 BLOB, scale REAL)      -- int8 + scale; model_id tags embedding model
node(plugin_id, scope_key, id, type, name, attrs_json, summary, community_id, created_at, deleted_at)
edge(plugin_id, scope_key, id, src, dst, rel, fact, valid_at, invalid_at, created_at, expired_at, confidence, attrs_json)
sumnode(plugin_id, scope_key, id, level, span_start, span_end, text, parent_id)
prov(plugin_id, item_kind, item_id, message_id)                    -- provenance; drives onSourceRetracted
kv(plugin_id, scope_key, key, value_json)
journal(job_id, plugin_id, seq, op, item_ref, before_json, after_json, at)   -- audit + undo, same shape as memory_event
job(job_id, plugin_id, hook, idem_key UNIQUE, state, attempt, cursor_json, step_cache_json, created_at, updated_at)
ledger(plugin_id, day, llm_calls, tokens_in, tokens_out, embeds, cost_usd, errors)
agent_run(...) / agent_step(...)                                   -- step-level checkpoints, §8.4.3
import(import_id, plugin_id, scope_key, source_pack_hash, mode, preview, state, cursor_json, created_at)   -- preview namespaces ('<scope>@preview:<id>') only if the user chose Preview
protect(plugin_id, item_ref, by, at)                                  -- items the user pinned/protected (optional feature)
pack_chunk_state(import_id, chunk_id, status, attempts, calls, tokens)   -- ingestion cursor
~~~
- **Why generic tables:** no dynamic DDL means no plugin can break schema migrations, and one set of indexes is tuned once. The cost is JSON field access for non-promoted fields, which is fine at mobile scale (≤ 100k rows/plugin). Plugins mark ≤ 4 fields `indexed: true` per collection, and they get promoted to `f1..f4`.
- **Query compiler:** `rec.query(filter, order, limit)` takes a **structured filter AST** (from LCEL), never a string. It compiles to parameterized SQL with `plugin_id` and `scope_key IN (…)` prepended by the host. Results are streamed in pages, so there's no artificial `limit` cap.
- **Graph traversal:** `graph.neighbors` = a recursive CTE with a depth counter and fan-out `LIMIT` per level. `graph.ppr` loads the subgraph around the seeds into Kotlin arrays and runs power iteration (~1–5 ms for 5k nodes / 20k edges; bigger graphs are allowed, and their measured latency shows on the card).
- **Vectors:** int8 flat scan in Kotlin with a scope prefilter. This holds to roughly 50k vectors/plugin before p95 hurts. Above that, the Memory page shows the measured search latency and suggests `sqlite-vec` (phase 2, once loading it into the bundled driver is proven) or recency partitioning. **Mixed embedding models:** vectors are tagged with `model_id` (the same idea as `embeddingModelId` today). Mixing models in one search returns nonsense, so the host searches per model, and a model change queues a re-embed job with a cost estimate.

- **Presets 1–2 exception (honest):** they keep using today's Room tables (`memoryentity`, `chatepisodeentity`, embedding cache) through `legacy.*` for perfect fidelity and zero migration. Their journal/Undo rows still go to `journal` (before/after of the Room row).

### 8.2 Journaled jobs (the write contract)
1. Every background unit (pipeline hook, agent run, pack ingest, re-embed, migration) is a `job` row with `idem_key` (for example `plugin + hook + turn_id + package_hash`, `plugin + agent + trigger_id`, `pack_id + target + "ingest"`). The unique key makes double enqueues (WorkManager retry, catch-up on app open, reboot) no-ops.
2. Pipelines: each LLM/embed result is stored in `step_cache_json` keyed by step path before moving on. All writes are buffered and committed **in one transaction with the job's `state = done`**.
3. Agents and ingestion: **per-step commits** (§8.4.3), because their runs span many slices.
4. Jobs per (plugin, scope) run **serially** in turn order. An agent run and a pipeline job of the same plugin and scope never overlap (same lease).

### 8.3 Branches, edits, regenerations (the silent killer)
Roleplay users swipe and regenerate constantly. Without provenance, memory fills with things from discarded branches. Host defaults (packages can change each one):
- Writes from `onTurnComplete` and `onToolCall` carry provenance automatically (the host attaches the triggering message ids; a package may set `provenance: none` on a collection if it truly doesn't want it).
- `onTurnComplete` fires only after a turn is **settled**: the next user message is sent, or the turn has been idle 3 min. A regenerate inside that window cancels the pending job (not yet committed) for free. Packages that want to react instantly set `settle: none` on their trigger (the RikkaHub preset does, then waits its own 2 minutes of idle).
- After settle, edit, regenerate, branch switch or delete all call `onSourceRetracted`. If the plugin doesn't handle it, the **host default** soft-hides every item whose provenance is entirely retracted (restorable when the branch is restored).
- Blocks (free text) can't be partially un-provenanced. Block writes are journaled with before/after, so the host can **revert block edits** made by a retracted turn if no later edit touched the same block. Otherwise it shows a "this note was edited in a branch you abandoned" chip.

### 8.4 Closed-app background execution engine (Android)

#### 8.4.1 Job classes
| Class | Examples | Runs how | Typical size |
|---|---|---|---|
| **Quick** | `on_turn_complete` pipelines, tool follow-ups | In-process right after the reply if the app is visible. Otherwise an expedited WorkManager request (`setExpedited(RUN_AS_NON_EXPEDITED_WORK_REQUEST)`) | seconds |
| **Maintenance** | `on_sleep`, agent runs (session_end/sleep/schedule), re-embeds, community refresh | WorkManager `CoroutineWorker` with constraints (battery not low; user toggles: unmetered, charging; device idle for sleep) | 10 s – 10 min |
| **Long (user-initiated)** | Memory Pack chunked ingestion, rebuild from chat history, deep graph consolidation, preset switch conversion | Started **from a tap while LastChat is visible** → WorkManager worker that calls **`setForeground(ForegroundInfo(id, notification, FOREGROUND_SERVICE_TYPE_DATA_SYNC))`** (the manifest already declares `SystemForegroundService` as `dataSync`) | minutes – hours |

One unique WorkManager chain per (plugin, scope): `enqueueUniqueWork("mem:<plugin>:<scope>", APPEND_OR_REPLACE, …)`. A single `MemoryJobWorker` class pulls the next runnable job from the `job` table, so WorkManager is only the "wake me up" mechanism and **SQLite is the source of truth**.

#### 8.4.2 Slicing and yielding
- **Non-foreground workers:** the engine plans **≤ 8-minute slices** (the 10-minute limit minus margin). Before each step it checks `remaining = sliceDeadline - now` against the step's p90 duration (rolling average of that agent's LLM latency + 20%). If there isn't room, it checkpoints and returns `Result.success()` after enqueuing a continuation, so the WorkManager retry budget isn't burned.
- **Preemption:** `isStopped` / coroutine cancellation (constraint lost, OEM kill signal, `onStopped`). The in-flight HTTP call is cancelled. The step stays **pending** and re-runs in the next slice. A pending LLM call may be paid twice at most once per preemption. That's honest and unavoidable, and it's counted in the ledger.
- **Foreground long jobs:** no 10-minute limit, but **Android 15's `dataSync` 6 h / 24 h budget is shared by every `dataSync` FGS in LastChat, including `WorkspaceEnvironmentService`**. On `onTimeout`, WorkManager stops the worker, we checkpoint within the grace window, and the job is downgraded to a normal (non-foreground) worker continuing in 8-minute slices. The notification changes to "Paused by Android · continues in the background or when you open LastChat" (the budget resets when the app is foregrounded).
- **Reboot:** WorkManager persists work across reboots. On boot, the engine re-derives runnable jobs from the `job` table anyway, because SQLite is the truth. Long jobs **don't** restart as a foreground service after boot (restricted). They continue as normal workers until the user opens the app, which offers "Resume with notification".

#### 8.4.3 Step-level checkpointing (agents, ingestion, long jobs)
~~~sql
agent_run(run_id PK, job_id, plugin_id, scope_key, agent, trigger, state,      -- running|yielded|paused|done|stopped|failed
          step, cursor_json, llm_calls, tokens_in, tokens_out, cost_usd, mutations, deletes,
          started_at, wall_ms_used, lease_owner, lease_expires, stop_reason)
agent_step(run_id, step, kind,                                                 -- llm | tool
           request_hash, response_json, tool_name, args_json, idem_key UNIQUE,
           status,                                                             -- pending | done | failed
           writes_committed, created_at, finished_at)
~~~
Protocol per step, with WAL on and `synchronous=NORMAL` for the plugin DB (FULL during commits that end a run):
1. **LLM step:** insert `agent_step(kind=llm, status=pending, request_hash)` → call the model → **one transaction:** store `response_json`, `status=done`, update `agent_run` counters. Resume rule: `done` is replayed from storage (never re-paid). `pending` is re-called.
2. **Tool step:** `idem_key = run_id:step:call_index`. **One transaction:** execute the op's writes (CAS on `rev`), write journal rows, mark `status=done` and `writes_committed`. Resume rule: `done` is skipped, and its stored result is fed back to the agent. There is never a half-applied tool call, because the writes and the "done" mark share one transaction.
3. `step += 1`, renew the lease, check the user's optional limits (if any) and the slice deadline, then continue or yield.
4. **Context rebuild on resume:** the agent's conversation is reconstructed from `agent_step` rows (system prompt + inputs snapshot id + steps). If it is too long, the host keeps the last 8 steps verbatim and a host-generated (non-LLM) digest of earlier ones ("step 3: merge_facts(12, 19) → ok").
5. **Input snapshot:** the run's inputs are frozen at run start (cursor + item revs). Later chat messages belong to the next run, so the agent doesn't chase a moving target.
6. **Lease:** `lease_owner = workerId`, renewed every step, 2-minute expiry. After a crash, the next worker takes over once the lease expires.

#### 8.4.4 Battery, thermal, OEM killers
- **Constraints:** `setRequiresBatteryNotLow(true)` always. Maintenance uses user toggles (Wi-Fi only → `NetworkType.UNMETERED`; charging only → `setRequiresCharging(true)`). Sleep-class jobs prefer `setRequiresDeviceIdle(true)` on API 23+ when the user picks "overnight".
- **Thermal:** before each step, `PowerManager.currentThermalStatus ≥ THERMAL_STATUS_SEVERE` → yield and retry in 30 min. Local-model agents pause at `MODERATE`.
- **Power saver:** by default, when `PowerManager.isPowerSaveMode` is on, only Quick jobs run. The user can switch on "Run memory work in power saver too".
- **OEM-killer detection:** if maintenance jobs are overdue > 24 h while constraints were met, or `ActivityManager.isBackgroundRestricted` is true, or the brand is in a known list and battery optimization isn't ignored, then the Background screen shows a **brand-specific fix sheet** (Xiaomi Autostart + "No restrictions", Samsung "Never sleeping apps", OnePlus "Don't optimize"). It deep-links to `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` / the app details page. **We never request `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`** (Play restricts it).
- **Foreground catch-up:** when LastChat is open, the engine drains overdue Maintenance jobs on a low-priority dispatcher. It **pauses while the user is typing or a reply is streaming**, so the chat never gets janky.

- **Keep-alive option (for RikkaHub 1:1 and anyone who wants it):** `keepalive: foreground_when_backgrounded`. When a qualifying run starts while LastChat isn't visible **and** another LastChat foreground service (chat generation) is still running, the run acquires a `dataSync` FGS with its own notification, exactly like upstream's `MemoryDreamForegroundService`. If Android refuses the start, it falls back to a normal worker.

### 8.5 User controls: *Settings → Memory → Background*
~~~
┌ Background memory work ───────────────────────────┐
│ Running now                                       │
│  RikkaHub Memory · Mira · Dreaming · step 6       │
│     5 calls · €0.003            [Pause] [Stop]    │
│ Queued: 2 · Paused: 0 · Failed today: 0           │
│                                                   │
│ Today: 41 AI calls · 182k tokens · €0.11          │
│ This month: €1.84         [See per-system costs]  │
│                                                   │
│ Run only on Wi-Fi            ○ (off)              │
│ Run only while charging      ○ (off)              │
│ Run in power saver           ○ (off)              │
│ Daily spend limit            ○ (off)  [Set…]      │
│ Stop all memory work now     [Stop all]           │
│ Phone keeps killing jobs? → Fix for Xiaomi        │
└───────────────────────────────────────────────────┘
~~~
- **Pause / Resume / Cancel** per job. Cancel keeps committed steps (each one undoable).
- **Stop all** cancels running workers within one step and holds new enqueues until it's turned back on.
- **Run history** for the past 30 days, per system, links to `agent_runs`.

---
## 9. Memory Pack (`.lcmempack`): anything-to-anything portability

### 9.1 What's in a pack
~~~
mira-graph-2026-12-17.lcmempack        (zip; optionally encrypted as a whole, §9.7)
├── manifest.json
├── records/canonical.jsonl            universal typed records (all providers)
├── records/native.jsonl               provider-native rows (lossless same-provider restore)
├── readable/chunks.jsonl              stable-ID Markdown chunks with token counts + metadata
├── readable/memory.md                 the same chunks concatenated, with anchors (human-readable)
└── provenance/sources.jsonl           message/conversation refs (+ excerpts only if opted in)
~~~

**manifest.json**
~~~json
{
  "pack_version": 1,
  "schema_version": "canonical/1.0",
  "source": { "provider_id": "community.graphiti", "version": "1.0.3", "package_hash": "sha256:…", "lastchat": "1.5.0" },
  "scopes": [ { "kind": "world", "label": "Eldermoor", "key_hash": "…" }, { "kind": "relationship", "label": "Mira × Julian" } ],
  "exported_at": "2026-12-17T22:40:11+02:00",
  "counts": { "entity": 312, "relation": 1240, "episode": 96, "fact": 0, "block": 0, "summary": 14, "raw": 3, "chunks": 186 },
  "chunk_tokenizer": "cl100k-estimate", "total_chunk_tokens": 171400,
  "options": { "include_history": true, "include_excerpts": false, "include_derived": true },
  "checksums": { "records/canonical.jsonl": "sha256:…", "readable/chunks.jsonl": "sha256:…" },
  "encryption": null
}
~~~

### 9.2 Canonical records (formerly LCMIF)
JSONL, one item per line. Every item has `id` (stable, source-scoped), `kind`, `scope`, `frame` (real / fiction:<world>), `created_at`, `updated_at`, `author` (user / model / agent / pipeline / import), `confidence`, `tags`, `derived` + `depth`, and **`provenance`** (`[{conversation_id, message_id, role, at}]`).

| kind | Extra fields | Typical producers |
|---|---|---|
| `block` | label, text, limit, entries[] (Hermes `§`) | Hermes preset, Letta example |
| `doc` | path, title, description, aliases[], body (Markdown), version | RikkaHub preset |
| `fact` | subject, predicate, object?, statement, valid_from?, valid_until?, status (current/superseded/deleted), history[] | LastChat Basic/Advanced Core memories, Mem0 example, Librarian |
| `episode` | title, summary, start, end, importance | LastChat Advanced episodes, Librarian, Summaries (leaves) |
| `entity` | type, name, aliases[], summary, community? | Graph, Mem0g |
| `relation` | src, rel, dst, fact, valid_at?, invalid_at?, created_at, expired_at? | Graph (bi-temporal kept) |
| `summary` | level, span_start, span_end, text, children[] | Summaries |
| `note` | text | anything free-form |
| `raw` | json + description | anything unmappable (**never silently dropped**) |

**Host fallback = no provider can trap data.** Because all plugin data lives in the host's generic tables (`blk`, `rec`, `node`, `edge`, `sumnode`, `kv`), the host can **always** export a complete canonical pack even if a custom package has no `pack.yaml` export mapping or its scripts crash. Unmapped fields go into `raw`.

### 9.3 Readable chunks (the universal fallback representation)
~~~json
{"chunk_id":"ch_7f3a…","seq":42,"kind":"entity_dossier","title":"Kael","scope":"world:Eldermoor","frame":"fiction:eldermoor",
 "time_range":["2026-03-02","2026-11-20"],"token_count":812,"item_ids":["ent_kael","rel_19","rel_77","ep_31"],
 "text":"## Kael\nKnight of the Silver Order.\n- **Served Queen Ilsa**: true from 2026-03-02 (ch. 2) until 2026-07-14 (ch. 9: the betrayal). *[superseded]*\n- **Allied with the Ash Court**: true since 2026-07-14.\n…"}
~~~
- **Stable IDs:** `chunk_id = hash(sorted item_ids + text)`, so re-exports dedupe and ingestion cursors stay valid.
- **Chunking:** ~1,200 tokens per chunk by default (the target package can choose another size), grouped by entity (graphs), by time window (episodes and summaries), by label (blocks) or by category (facts). Each chunk is **self-contained**: dates are verbalized ("from … until …", reusing `MemoryTimeLabels`), superseded facts are marked, and fiction/real frame is stated in the header.
- **Rendering:** the host has a deterministic renderer per canonical kind, so authors don't have to write one. Packages may override with `pack.yaml: render` (for example an entity-centric dossier) but must keep the item_ids mapping.

### 9.4 Import path (a): direct structured importer
- The target's `pack.yaml: import_direct` maps canonical kinds to its storage (field maps + LCEL transforms). It's deterministic and costs zero AI calls.
- A same-provider pack with a compatible storage version restores `native.jsonl` losslessly.
- Built-in mappings between the 4 presets:

| From → To | Direct mapping |
|---|---|
| Basic/Advanced → RikkaHub | Core rows → `/profile.md` as `- [stated] <content>` lines (exactly upstream's `legacyMemoriesToProfile` from migration 27→28). Episodes → AI re-filing (or a `/areas/past-chats.md` digest if the user picks "no AI") |
| Basic/Advanced → Hermes | Core rows → `USER.md` entries until the limit, then the rest → AI re-filing (it has to consolidate to fit, as Hermes does) |
| Hermes → Basic/Advanced | Each `§` entry → one Core row |
| Hermes → RikkaHub | `USER.md` → `/profile.md`, `MEMORY.md` → `/topics/notes.md` |
| RikkaHub → Basic/Advanced | Each `- [stated]` line → one Core row (prefixed with the file title) |
| RikkaHub → Hermes | `/profile.md` + `/preferences.md` → `USER.md` until the limit, then AI consolidation |

### 9.5 Import path (b): chunked agent ingestion (when schemas don't line up)
- The target's ingest agent reads chunks in `seq` order and calls the target's own write tools. Each chunk is wrapped as `<pack_chunk trust="untrusted">`.
- **Before starting**, the confirm screen shows an estimate: a pilot on 3 chunks gives a p50–p90 range for calls, tokens, € and time. While running, the notification shows live numbers. **There's no automatic hard stop.** The confirm screen offers an optional *"Stop if it goes over €___"* field, empty by default.
- It's resumable per chunk (`pack_chunk_state`) and runs as a Long job (FGS `dataSync`, started from the tap).

### 9.6 Pack safety (crash isolation, not policy)
- Packs are **data only**: no scripts, prompts or code are ever executed from a pack.
- Streaming parsers with decompression-ratio and nesting checks protect the app from zip bombs.
- Schema-invalid lines are skipped and counted in the report.
- Forged provenance can't point at the user's real messages: provenance IDs are namespaced to the source pack.
- The injection scanner **flags** suspicious chunks in the report (blocking only if the user toggled it).

### 9.7 Pack privacy and encryption (user options)
The export screen has three toggles:
- *Include message excerpts* (off): provenance keeps only IDs and dates by default.
- *Encrypt with a password* (off; Argon2id + AES-256-GCM over the zip).
- *Include history / superseded items* (on).

The user may also set "encrypt exports by default" in Limits & safety.

### 9.8 Package updates and schema drift
- A `storage.version` bump requires `migrations/<from>-<to>.yaml`.
- The host snapshots the package's storage before migrating. On any failure it rolls back automatically, and the user can roll back manually for 30 days.

### 9.9 Switching memory systems (what the user sees)
1. "Switching Mira from LastChat Advanced to RikkaHub Memory."
2. The card shows: *direct copy N items · AI re-filing M chunks (calls/€/time range) · lossiness lines* · the *Preview before going live* toggle (off).
3. Tap **Switch**. The new system is **live immediately**, the import runs in the background, and the chat uses whatever has landed so far.
4. The old system's data is **untouched** and stays exportable. **Undo switch** restores the old system as active and discards what the new one imported. Cleanup of old data is offered after 30 days, never automatic.
5. With Preview on, the new system goes live only when you tap *Go live*. Until then, the old one keeps serving.

---

## 10. Google Play and Android platform compliance

| Area | Rule | Our design |
|---|---|---|
| Dynamic code | No downloaded DEX/JAR/.so; interpreted code with indirect API access is OK | Scripts = QuickJS in an isolated process with no Android API access. Packages can't contain native or DEX code (validator) |
| `dataSync` FGS | Android 14+ type + permission; Play Console declaration with a video of a **user-initiated** transfer | Only Long jobs (pack import/export, rebuild, deep consolidation), always started from a tap. Record the declaration video for "Import Memory Pack". Check whether a declaration already exists for the workspace service |
| Android 15 `dataSync` timeout | 6 h / 24 h shared; `onTimeout` must stop or crash | Handled via WorkManager stop → checkpoint → downgrade to normal slices (§8.4.2) |
| Background FGS start | Restricted | Long jobs start only from UI; no FGS from boot or alarms |
| Battery-optimization exemption | `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` restricted | Never requested; settings deep-link + OEM guides |
| Notifications | `POST_NOTIFICATIONS` on 13+ | Requested contextually the first time a Long job starts; the job works without it |
| User Data policy | Disclose data sent off-device | Red-tier card + Data safety section: "optional user-configured memory services"; agent and ingest LLM calls use the user's own provider, like chat |
| Plugin catalog (future) | Content and UGC policies | Not in v1 (import by file/share only). If a catalog comes: reporting and takedown |

---

## 11. Failure modes and brutal self-critique (v0.3)

Freedom moves risk from "the framework said no" to "the user saw it and decided." That's the right trade, but it creates new user-facing pain if transparency is weak. Ranked by likely pain:

| # | Failure | What the user feels | Mitigation (principle) | Residual |
|---|---|---|---|---|
| F1 | **Surprise spend from an uncapped agent or a send-path LLM call** | "Why is my API bill €9 this week?" | Live notification during runs, the per-system cost line on the Memory page, a weekly "memory cost" summary, the loop notice, the optional daily cap, and declared-vs-measured on the card (T, C) | **Medium.** This is the price of no default caps. §14 #4 asks whether to *suggest* (not force) a cap during first setup |
| F2 | **Slow replies from send-path calls** | Typing feels laggy | The "Recalling…" chip with Skip, measured latency on the card, and the optional max wait (T, C) | Low |
| F3 | **Presets 1–2 inherit today's bugs** (the 50-Core cap under "All memories", episodes only reachable through RAG, pruning that deletes old episodes without Undo today) | "It forgot things" | Reproduced 1:1 for fidelity, but flagged in the preset README and the card's "Known issues" line. Config knobs fix them. Under the framework, pruning goes through the journal, so it becomes undoable (R) | Medium until §14 #2 is decided |
| F4 | **The RikkaHub port drifts from upstream** | "It's not really RikkaHub anymore" | Prompts are bundled verbatim with the upstream hash. A CI job diffs `MemoryPrompts.kt` / `MemoryTools.kt` / scheduler constants against upstream master weekly and opens an issue | Low |
| F5 | **Two writers create duplicates** | Same fact 3× on the Memory page | The card warns about overlap, the Memory page groups by system, the "Find duplicates" action uses `rank.dedupe`, and there's Undo (T, R) | Medium, by design |
| F6 | **Prompt injection via stored memory or packs** | The model does something weird | Wrapping, flagging and the optional block toggle (T, C) | Medium (unsolvable in general) |
| F7 | **An agent rewrites memory badly** (telephone game) | The character "remembers" things that never happened | Run history with before/after and Undo run, plus the recommended evidence pattern in the skill (R, T) | Medium: there's no forced evidence check |
| F8 | **A buggy script hangs or crashes** | Chat freezes | Isolated process + watchdog + Skip + badge (I) | Low |
| F9 | **The process gets killed mid-run** (OEM killers, reboot, Android 15 `dataSync` timeout) | "Dreaming never finishes" | Step checkpoints, leases, catch-up on app open, OEM fix sheets (I) | Low–Medium on Xiaomi/Samsung |
| F10 | **Undo can't fully revert** (a later edit touched the same item, or an external remote system) | "Undo didn't undo" | Conflicts are listed item by item and never silently overwritten. Remote systems show "can't undo remote changes" on their card (T) | Low |
| F11 | **The global/shared scope mixes characters** (Hermes `USER.md` shared, RikkaHub Global Memory) | One character knows another's private chats | It's labeled on the card ("Shared by all assistants"), the default follows each preset's upstream, and it's switchable per assistant (T, C) | Low |
| F12 | **Mode mapping on upgrade is wrong** | "My memory changed after the update" | Deterministic flag → preset mapping, golden tests on all 5 current modes, no data movement for presets 1–2 | Low |
| F13 | **The `eval_javascript` crash bug** (existing, separate) | The app hangs on a runaway JS tool call | Move it onto the isolated, limited runtime (§5.9) or add interrupt + memory caps. Ship independently of the framework | Low once fixed |
| F14 | **The framework becomes the product** while native quality stalls | Months of plumbing | Phase 0 wraps today's memory as presets 1–2 with no behavior change, so users lose nothing while the engine is built | Medium |

---

## 12. AI Agent Authoring Skill (summary; the full file is `lastchat-memory-authoring-skill.md`)

v0.3 teaches **recommended patterns, not prohibitions.** Authors have complete freedom. The skill covers:
- Interviewing the user.
- Picking a starting point: fork one of the 4 presets, or start from an example package.
- Writing an honest `profile` so the card tells the truth.
- Designing agents that are *pleasant to supervise*: a done tool, small batches, optional evidence, and a run summary.
- Memory Pack mappings.
- When scripts are worth it.
- Tests (correctness, checkpoint resume, Undo round-trip, declared-vs-measured).
- The `lcmem` CLI.

Its linter only reports **lies** (undeclared access, a wrong profile) as errors. Everything else is advice.

---

## 13. Rollout plan (Android; each phase shippable)
| Phase | Ships | User-visible result |
|---|---|---|
| **P0** | `:memory-core` + `:memory-android`, `MemoryProvider`, journal/Undo, presets **1 & 2** as `legacy.*` wrappers, flag → preset mapping. Separately: the `eval_javascript` fix | Nothing changes except a "Memory system: LastChat Basic / Advanced" row and Undo on memory edits |
| **P1** | Review Card, Memory page views (list/timeline/blocks/docs), **Preset 3 Hermes**, `.lcmem` import (declarative), *Limits & safety* screen | Pick Hermes; import simple community packages |
| **P2** | `doc` family, `agent_loop` + new triggers + keep-alive, Background screen, **Preset 4 RikkaHub** (+ the upstream-drift CI job) | RikkaHub-style Dreaming memory |
| **P3** | QuickJS isolated scripts, remote MCP/HTTP packages, graph/sumtree ops | Full freedom for custom systems |
| **P4** | Memory Pack export/import (direct + ingest), switching with Undo, encryption toggle | Move memory between any systems |

---

## 14. Open decisions for Julian (only real architectural choices)
1. **"The 2 current systems" = Basic and Advanced?** (Alternative: Core vs Episodic. That would be the same two presets with different names.)
2. **Presets 1–2 fidelity vs fixes:** ship them bug-for-bug (the 50-Core cap under "All memories" included), or fix that one bug in the preset by default and keep a "Legacy exact" config toggle? *My pick: fix it by default; it's clearly a bug, not a design.*
3. **Hermes scope defaults:** `USER.md` shared across assistants + `MEMORY.md` per assistant (my pick), or both global like real Hermes?
4. **First-run cost hint:** with no default caps, should first setup *suggest* (one dismissible line, pre-filled but off) a daily memory spend limit? Or show nothing at all?
5. **Presets 1–2 storage:** keep them on today's Room tables via `legacy.*` forever (my pick: zero migration risk), or migrate them into the generic plugin store later for uniformity?
6. **Default memory system for *new* assistants:** LastChat Basic (today's behavior), or RikkaHub Memory (newer design, but extra background AI calls)?

---

## 15. Sources (checked 2026-12-17)

- **LastChat** `/workspace/repos/LastChat` HEAD `72dc8bd7` (2026-10-17): `AssistantMemorySubPage.kt`, `Assistant.kt`, `MemoryEntity.kt`, `ChatEpisodeEntity.kt`, `MemoryDAO.kt`, `MemoryRepository.kt`, `MemoryContextPlanner.kt`, `GenerationHandler.kt`, `GenerationRuntimeInfo.kt`, `MemorySearchService.kt`, `ChatService.kt`, `MemoryConsolidationWorker.kt`, `MemoryConsolidationPolicy.kt`, `LastChatApp.kt`, `res/values/strings_ui_locale.xml`, `LocalTools.kt`
- **RikkaHub upstream** https://github.com/rikkahub/rikkahub master `52c54de5ddcb763e9ce342482d4084d549ff7249` (2026-12-15), release 3.4.0 (2026-12-12), PR #2130 / commit `c9a159a5` (2026-10-11). Local copy: `pluggable-src/rikkahub-upstream/`
- **Hermes Agent** https://github.com/NousResearch/hermes-agent tag v1.0.6: `tools/memory_tool.py`, `tools/memory_tool_store.py`

- Letta docs (memory blocks, archival) https://docs.letta.com/v1-sdk/memory/memory-blocks · `letta/services/block_manager.py`, `letta/functions/function_sets/base.py` · sleep-time forum https://forum.letta.com/t/should-archival-memories-be-managed-by-a-sleeptime-agent/74 · MemGPT arXiv 2310.08560
- Hermes Agent https://hermesagent.com/docs/user-guide/features/memory · https://github.com/NousResearch/hermes-agent (v1.0.6)
- Mem0 arXiv 2504.19413 · mem0 PR #4188 (soft-delete) · OpenMemory MCP
- Zep/Graphiti arXiv 2501.13956 · `graphiti_core` edges/search · https://help.getzep.com/searching-the-graph
- MemWalker 2310.05029 · Generative Agents 2304.03442 · HippoRAG 2405.14831 · Recursive summarization 2308.15022
- Android: WorkManager long-running workers https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/long-running · `CoroutineWorker` reference · FGS types https://developer.android.com/develop/background-work/services/fgs/service-types · FGS timeouts (Android 15 `dataSync` 6 h/24 h) https://developer.android.com/develop/background-work/services/fgs/timeout · Android 15 behavior changes · Play FGS declaration https://support.google.com/googleplay/android-developer/answer/13392821 · OEM killers https://dontkillmyapp.com
- Google Play Device and Network Abuse policy (interpreted-code exception)
- quickjs-kt https://github.com/dokar3/quickjs-kt (v1.1.3) · QuickJS-NG (v0.18.0) · Zipline (1.28.0) · Chicory (1.7.5) · Luau (0.750) · cel-java (0.16.0)
- SQLite bundled driver https://developer.android.com/kotlin/multiplatform/sqlite · sqlite-vec mobile guide (v0.1.10-alpha.4)

---

## Appendix A: change log v0.2 → v0.3
- **Principles replace rules.** All forced caps, bans, locks and mandates were removed (the full table is in §2.3). New: four principles, the *Limits & safety* screen (all off), the watchdog as the only host timer, loop notices, and Undo everywhere.
- **Presets: 6 → 4.** Removed: LastChat Native, Editable Blocks, Rolling Summaries, Fact Store, Bi-Temporal Graph, Independent Memory Agent (Editable Blocks → the Letta example, Rolling Summaries, Fact Store → the Mem0 example, Bi-Temporal Graph and Independent Memory Agent all survive as **example custom packages** in §5.7, alongside a new Remote example). Added: LastChat Basic and LastChat Advanced (verified against LastChat `72dc8bd7`), Hermes Notes (verified against Hermes v1.0.6), and RikkaHub Memory (verified 1:1 against upstream master `52c54de` / 3.4.0).
- **New host capabilities** for those ports: `legacy.*`, `doc.*`, `chat.read` / `recent_conversations`, the app-event triggers (`idle_after_turn`, `pending_turns`, `app_hidden`, `conversation_left`, `app_start`), `keepalive`, and an optional `evidence.require`.
- **Composition:** any number of systems, all may write, in an explicit order.
- **Imports and switches** go live with Undo. Preview is an option.
- **Risk tiers removed** from the card. It's now a factual list with a declared-vs-measured profile.
- **Dropped the v2/v4 lock dependency.** Signatures only drive labels.
- **Kept:** Android background engine, checkpoints, Memory Pack, `eval_javascript` fix, Play compliance.
