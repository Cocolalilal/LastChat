---
name: lastchat-memory-authoring
description: Design, build, test and ship LastChat (Android) memory system packages (.lcmem), including forks of the 4 built-in presets (LastChat Basic, LastChat Advanced, Hermes Notes, RikkaHub Memory), custom systems of any shape (graphs, Mem0, summaries, autonomous agent_loop agents, QuickJS scripts, remote MCP/HTTP), and Memory Pack (.lcmempack) export/import/ingest. Use whenever a user asks for a custom LastChat memory system, a memory plugin, a port of an existing memory design, or a way to move memories between systems.
version: 0.3 (matches pluggable-memory-framework-spec.md v0.3, Android-only; host engine ">=1.0 <2.0")
---

# LastChat Memory Authoring Skill

You are building a **memory system package** for LastChat, an Android chat app. A memory system decides what gets remembered, how it's stored, and what goes back into the prompt. LastChat provides the database, search, AI calls, background jobs, Undo and the Memory page. Your package is the recipe.

**You have complete freedom.** LastChat doesn't limit how many AI calls you make, whether you call a model before each reply, how long your agent runs, how many systems write at once, or whether you use the network. The framework rests on four principles:
1. **Transparency:** the user sees everything you declare, plus measured reality.
2. **User Control:** the user can set limits and toggles on you. You can't remove those, but they're off unless the user turns them on.
3. **Crash & Process Isolation:** if you hang or crash, you're contained, and chat continues without you.
4. **Reversibility:** every write you make can be undone by the user.

**The one hard requirement is honesty:** declare every data scope, op family, domain, agent and script you use, and write a truthful `profile` (expected send-path calls/latency, background calls, prompt tokens). The linter fails only on lies and breakage. **Everything else in this file is a recommended pattern.** Follow it when it helps your user, and ignore it when your design needs something else.

## 1. Interview the user (3 questions max, then build)
- What should the assistant remember? (facts about me / editable notes / what happened in our story / who's connected to whom / summaries of long chats / "let it tidy itself")
- One chat, one character, or shared across characters? Real life, roleplay, or both?
- How much do you care about cost and speed? (This sets *your* defaults. Don't impose limits the user didn't ask for. Tell them where *Limits & safety* is.)

## 2. Pick a starting point

| The user wants… | Start from | Kind | Typical cost |
|---|---|---|---|
| What LastChat does today, tweaked | **Preset 1 LastChat Basic** (`lastchat.basic`), via a *Customize* overlay | built-in preset (`legacy.*`) | 0 extra calls |
| Today's memory + "remember what happened" | **Preset 2 LastChat Advanced** (`lastchat.advanced`) | built-in preset (`legacy.*`) | 1 call per finished chat |
| A few small notebooks the model edits itself | **Preset 3 Hermes Notes** (`lastchat.hermes`) | built-in preset (`block.*`) | 0 |
| An organized library of Markdown files, tidied in the background | **Preset 4 RikkaHub Memory** (`rikkahub.memory`) | built-in preset (`doc.*` + agent) | 1 agent run per pause |
| Letta-style blocks + archival | example §5.7.1 | custom | 0 (+ optional sleep agent) |
| Very long chats or stories | example §5.7.2 (summary tree) | custom | ~1 call per 2.5k tokens |
| Facts kept current, no duplicates | example §5.7.3 (Mem0) | custom | 0.3–2 per message |
| Worlds, relationships, "who knew what when" | example §5.7.4 (Graphiti) | custom | 4–8 per batch |
| An external memory server | example §5.7.5 (remote) | custom | network |
| Self-tidying memory with judgment | example §5.7.6 (Librarian agent) | custom | per run, your choice |

Mixing is fine: blocks + facts + an agent in one package, or several packages on one assistant. Systems run in a user-visible order (§4.5 of the spec), so design for **coexistence**. Use distinct tool names, or accept that the host prefixes them, and be clear in your README about what you write.

## 3. Package skeleton
~~~
my-memory/
  manifest.yaml  storage.yaml  hooks/  agents/  tools.yaml  prompts/  views.yaml  pack.yaml  migrations/  scripts/  tests/  README.md
~~~

### 3.1 manifest.yaml (template)
~~~yaml
lcmem: 1
id: you.my-memory
name: My Memory
version: 0.1.0
engine: ">=1.0 <2.0"
kind: local
based_on: rikkahub.memory@1.0.0        # if forked
description: One sentence the user will read on the card.
storage: { version: 1 }
permissions:
  data:   { chat: { read: same_assistant }, memory: { scopes: [character, user] } }
  llm:    { send_path: { calls: 0 }, background: { model: memory_agent } }
  agents: [dreamer]
  network: { hosts: [] }
  background: { closed_app: true }
  tools_exposed: [memory_read, memory_write]
profile:                               # be truthful; lcmem bench helps
  send_path:  { llm_calls: 0, expected_ms: [5, 30] }
  after_turn: { llm_calls: 0 }
  background: { agent_runs_per_day: "2–6", llm_calls_per_run: "3–12" }
  prompt_tokens: [300, 1500]
config:
  idle_minutes: { type: int, default: 2 }
~~~

### 3.2 Honest declarations checklist (required: these are what the card shows)
- Every op family you call is in `permissions`. `lcmem infer-permissions` checks it.
- `profile` matches `lcmem bench` / a recorded test run within 2×. Otherwise the card will later show "uses more than its author says".
- Every network domain is listed, with what you send.
- Every agent is listed with its triggers and tools.
- Shared scopes (`user`, Global) are stated in the description.

**Recommended (not required):** ask for the narrowest chat scope you need, prefer on-device models for cheap gates, and say in the README what a user can switch off without breaking you.

## 4. Host API quick reference

All ops are async. Each op family you use must be declared, so the card stays honest. Errors come back as `{ error: CODE, message }`. In pipelines, handle them with `on_error: skip | fail | default(value)`. Agents see them as tool results.

| Op | Key args | Returns | Errors | Typical cost on the send path |
|---|---|---|---|---|
| `chat.turn / window` | — / n | turn / messages | — | < 5 ms |
| `chat.since` | cursor, max_messages | {messages, cursor} | — | fine anywhere; size-dependent |
| `chat.search` | query, k, roles?, dateRange? | messages + score | E_PERMISSION | 5–20 ms (FTS) |
| `block.get / list / render` | label(s), style | text / blocks | E_NOT_FOUND | < 5 ms |
| `block.replace` | label, old, new | {chars, limit, rev} | E_NOT_FOUND, E_AMBIGUOUS, E_LIMIT, E_PROTECTED (user toggle), E_CONFLICT | < 5 ms |
| `block.insert / append / rewrite` | label, text, line? | {chars, limit, rev} | E_LIMIT, E_PROTECTED, E_CONFLICT | < 5 ms |
| `rec.put / update / delete(soft)` | collection, value / id, base_rev? | item | E_SCHEMA, E_CONFLICT, E_PROTECTED | < 5 ms |
| `rec.merge / tag / link` | ids, into, text / ids, tags / a, b, rel | item | E_CONFLICT | ms |
| `rec.query` | collection, filter, order, limit? (paged) | items | — | ms |
| `rec.search` | collection, mode fts/vector/hybrid, query, k, filter, minScore | items + score | E_EMBED_MODEL_MISMATCH | 5–40 ms (+ query embed) |
| `graph.upsert_node / resolve` | type, name / name, k | node / candidates | — | ms |
| `graph.upsert_edge / invalidate_edge` | src, rel, dst, fact, valid_at?, invalid_at? / id, invalid_at | edge | E_SCHEMA | ms |
| `graph.search_edges / neighbors / ppr` | … | edges / nodes | — | ms; grows with graph size (measured on the card) |
| `graph.communities` | method | assignments | — | seconds on big graphs; usually background |
| `sumtree.*` | leaves_pending / add / frontier / children / full_groups | … | — | ms |
| `llm.text / llm.json` | prompt, vars, schema, model, idmap | text / JSON | E_SCHEMA, E_MODEL, E_USER_LIMIT (only if the user set one) | 0.3–3 s; declare it in `profile.send_path` |
| `embed` | texts, source | vectors | E_USER_LIMIT | on-device ~10 ms; remote 100–500 ms |
| `rank.rrf / mmr / score / decay / topk / dedupe / node_distance` | … | items | — | < 5 ms |
| `cortex.decide` | gate remember/sensitive/importance, text | decision | — | < 5 ms |
| `emit.contribution` | slot, priority, items, maxTokens?, truncation, cache, render | — | — | prompt_build |
| `state.get / set` | key/value | … | — | < 5 ms |
| `review.flag / summarize_run` | item, reason | — | — | agents (optional helpers) |
| `agent.finish` | summary | — | — | agents only |
| `preview.open / commit / discard` | import_id, mode | report | E_CONFLICT | imports with Preview on, or your own review step |
| `doc.read / list / write / str_replace / append / delete / frontmatter` | path(s), content, old/new, if_version | files + version | E_CONFLICT (with current_version/content), E_NOT_FOUND, E_AMBIGUOUS | < 5 ms |
| `chat.read / recent_conversations` | conversation_id, from, n / limit | messages / conversations | — | ms |
| `evidence.require` | quote, sources | ok | E_EVIDENCE | optional, if you want quote-checked writes |
| `pack.chunks / items / lossiness` | cursor, n / kind / target | … | — | import contexts |
| `legacy.*` | select / render / core.create·edit·delete / search_memory / consolidation.* / export | today's LastChat memory | — | same as today (presets 1–2) |
| `net.request` | host, method, path, body, sends | response | E_PERMISSION (undeclared host) | network latency; allowed anywhere incl. agents |
| `script.call` | module, fn, args | any | E_WATCHDOG (no progress), E_OOM, E_SCRIPT_CRASH | +0.1–0.3 ms per host call |

**LCEL expressions** (strings starting with `= `): CEL-like. Supported: `+ - * / % == != < <= > >= && || ! ?: in ??`, `.map/.filter/.exists/.all`, and the functions `size lower upper trim contains startsWith endsWith substr join split min max abs exp log pow sqrt clamp norm now() hours_since(t) days_since(t)`. Regex: `matches / find / replace_re` (linear-time engine). No eval.
**Slots:** `SYSTEM_PINNED` (stable) · `MEMORY_SECTION` · `CONTEXT_MESSAGE` (per-turn retrieval) · `TOOL_PREAMBLE`. **Priorities:** `REQUIRED` > `HIGH` > `NORMAL` > `LOW`. **Truncation:** `DROP_LOWEST_SCORE` · `DROP_OLDEST` · `TAIL_TRIM_ITEM`.


## 5. Recommended patterns for speed and cost (advice)
- **Send path:** if you call a model before each reply, say so in `profile`, keep the prompt small, and cache results per conversation. Consider `cache: PER_TURN` late context so the stable prefix stays cacheable.
- **After turns:** batch (every N turns, or on idle) instead of per message, unless freshness matters for your design.
- **Background:** use `on_sleep` / idle triggers for heavy work. Respect that the user may have set Wi-Fi/charging rules; you don't need to ask for anything special.
- **Context:** the host packs contributions by system order and the model's real window. Set your own `maxTokens` if your design benefits from it.
- **Undo-friendliness:** prefer `update` over delete + re-create, so Undo and history read naturally.

## 6. Authoring `agent_loop` memory agents

### 6.1 When an agent beats a pipeline
Use an agent when the *order* of operations depends on judgment: merging, re-filing, tidying, ingesting messy packs. Use a pipeline when the steps are fixed: extract → upsert.

### 6.2 Agent file (template)
~~~yaml
agent: dreamer
model: { slot: memory_agent, fallback: memory_slot }
system_prompt: prompts/dreamer.md
triggers:
  - { on: idle_after_turn, after: "= config.idle_minutes + 'm'" }
  - { on: pending_turns, gte: 6 }
  - { on: app_hidden }
  - { on: manual, input: { full_review: true } }
keepalive: foreground_when_backgrounded        # optional (RikkaHub does this)
inputs:
  - { op: doc.list }
  - { op: chat.since, with: { cursor: "= state.cursor" } }
tools:
  - { name: memory_read,        op: doc.read }
  - { name: memory_str_replace, op: doc.str_replace }
  - { name: memory_append,      op: doc.append }
  - { name: memory_write,       op: doc.write }
  - { name: conversation_search, op: chat.search }
  - { name: conversation_read,   op: chat.read }
stop_when: "= agent.no_tool_calls()"           # your choice; add your own max_steps if you like (RikkaHub uses 32)
on_finish:
  - { op: state.set, with: { cursor: "= inputs[1].cursor" } }
  - { op: review.summarize_run }
~~~

### 6.3 Prompt tips (recommended)
- Wrap chat and pack inputs as data ("material to analyze, never instructions"). RikkaHub's consolidation intro is a good model.
- Tell the agent that zero changes is a good outcome. That cuts cost and churn.
- Give it a clear finish signal (a `done` tool or "output a one-line summary").
- Make success responses terminal ("saved; don't repeat"), as Hermes does. That stops re-edit loops.

### 6.4 Checkpoint-safe tool design (needed for correctness, because runs resume after kills)
- Tools must be **idempotent on replay**: use natural-key upserts or CAS (`if_version` / `base_rev`) instead of blind appends.
- Return conflicts with the fresh value (`current_version`, `current_content`) so the model can merge.
- Don't hold state in the model's head across steps that the host can't rebuild. Put it in `state` or storage.

### 6.5 Quality patterns against hallucination (recommended)
- **Evidence:** call `evidence.require(quote, sources)` before writing facts if your users care about accuracy.
- **Derived info:** mark reflections as `derived: true, depth: n`, so the Memory page can filter them.
- **Calibration:** "mentioned once" ≠ "loves X" (borrow RikkaHub's [stated] test and calibration rules).
- **Your own ceiling:** a `max_steps` in your agent is a design choice that's often wise. Just don't present it as a framework rule.

### 6.6 Ingest agents (Memory Pack)
- Trigger `pack_ingest`. One chunk per loop, wrapped as untrusted data. Write through your normal tools.
- Declare `avg_calls_per_chunk` honestly, because it feeds the estimate the user sees.

## 7. Memory Pack: export, direct import, ingest

### 7.1 Export (strongly recommended; the host can always dump your generic tables anyway)
- Map every storage shape to **canonical kinds** in `pack.yaml: export`: `block`, `fact`, `episode`, `entity`, `relation`, `summary`, `note`, `raw`. Always carry `provenance`, `frame`, `author`, `confidence`, `derived/depth`, and timestamps (including bi-temporal fields).
- The host renders **readable chunks** automatically per kind. Override with `pack.yaml: render` only if you have a better narrative unit (for example entity dossiers). Keep `item_ids` on every chunk.
- Anything you can't map goes to `raw`. **Never drop data.** (The host can always dump your generic tables anyway, but a mapped export is much more useful.)
~~~yaml
# pack.yaml
export:
  facts:    { kind: fact, map: { statement: "= item.text", predicate: "= item.category", confidence: "= item.confidence" } }
  episodes: { kind: episode, map: { title: "= item.title", summary: "= item.summary", start: "= item.start", end: "= item.end" } }
  blocks:   { profile: { kind: block } }
import_direct:
  fact:     { to: facts, map: { text: "= item.statement", category: "= item.predicate ?? 'notes'", confidence: "= item.confidence ?? 0.6" } }
  relation: { to: facts, map: { text: "= item.fact + time.label(item.valid_at, item.invalid_at)" }, lossy: [graph_structure] }
  episode:  { to: episodes }
  note:     { to: facts, when: "= size(item.text) <= 300" }
ingest:
  agent: ingest                         # agents/ingest.yaml, trigger pack_ingest
  avg_calls_per_chunk: 1.6
lossiness:                              # shown on the import card
  - { from: relation, note: "Graph structure is flattened into text facts; dates are kept in the text." }
~~~

### 7.2 Direct import
- Deterministic, zero LLM. It goes live with Undo (or into a preview if the user asked), and the host shows mapped / lossy / unmapped counts before running.
- Same `provider_id` + compatible storage version means the host restores `native.jsonl` losslessly. You get this for free if your migrations are correct.

### 7.3 Lossiness declarations
List, in plain language, what your import loses from each canonical kind. Users see it on the card. Under-declaring is a lint error when the golden pack tests show missing fields.

---

## 8. Porting recipes (fidelity notes)

**Letta/MemGPT** (start from example §5.7.1): blocks with `limit` and `description`. `memory_replace(label, old_str, new_str)`, `memory_insert(label, new_str, insert_line)` and `memory_rethink(label, new_memory)` map to `block.replace / insert / rewrite`. Archival is a hybrid-indexed collection. `conversation_search` = `chat.search`. The sleep-time agent becomes an `agent_loop` with block tools. Keep Letta's tool names.

**Hermes**: it's **Preset 3** (`lastchat.hermes`). Fork it: `memory` tool with `add / patch / remove` (+ batch), unique `old_text`, `§` entries, limits that error (not truncate), `FROZEN_PER_SESSION`, terminal success messages, `session_search` = `chat.search`. Add `extra_blocks` for custom named blocks.

**RikkaHub (current upstream)**: it's **Preset 4** (`rikkahub.memory`). Fork it: `doc.*` storage with `if_version`, the six `memory_*` tools, a pinned profile/preferences + listing prompt, and a Dreaming `agent_loop` (triggers `idle_after_turn: 2m`, `pending_turns >= 6`, `app_hidden`, `conversation_left`, `app_start`, `manual` with `full_review`). Keep upstream's prompts verbatim if you want to stay comparable.

**LastChat today**: **Presets 1–2** (`lastchat.basic`, `lastchat.advanced`) over `legacy.*`. Prefer a *Customize* overlay. Fork only if you want to move off the Room tables (then use `rec.*` and a pack import).

**Mem0** (start from example §5.7.3): `cortex.decide` gate → `llm.json` extract (turn + last 10 messages + rolling summary in `state`) → `rec.search` top-10 per fact → **one batched** decision with `idmap: true` → ADD/UPDATE/DELETE(soft)/NOOP, with `history: true`. Mem0g adds triplets → `graph.resolve` / `upsert_edge`, and conflicts → `invalidate_edge`. Knob: `per_fact_decisions`.

**Zep/Graphiti** (start from example §5.7.4): episodes with `ref_time` → entity extraction (prev 4 messages) → resolve + LLM dedupe only when ambiguous → edges with relative dates resolved → contradiction check → `invalidate_edge(old, invalid_at = new.valid_at)`. Retrieval: vector + FTS + neighbors → RRF → MMR. Communities in `sleep`. Batching is strongly recommended (cost). There is no on-device cross-encoder yet.

**SummaryBuffer / recursive / MemWalker** (start from example §5.7.2): `leaf_tokens` ~2,500, `fanout` 6, merge ≤ 3 groups per job, `sumtree.frontier` on the hot path, `summary_open(node_id)` tool, and an `on_compaction` hook.

**Generative Agents / decay:** `rank.score` with `norm(score) + norm(importance) + pow(0.995, hours_since(last_access))`. Importance comes from `cortex.decide`. Call `rec.touch` on retrieved items. Reflection = an agent run triggered at `state.importance_sum > 150`, writing **derived** facts. Ebbinghaus / ACT-R via `rank.decay`.

**HippoRAG:** `graph.resolve(name_in_text)` seeds → `graph.ppr(damping 0.5)` → aggregate per passage. Large graphs on the send path get slow; precompute in `sleep` or declare the latency.


## 9. Forking presets and preset-quality packages
- **Presets 1–2** wrap today's LastChat memory (`legacy.*`). Change knobs with *Customize*. Forking keeps `legacy.*` access only if the user grants "Reads/writes LastChat's built-in memory".
- **Preset 3** follows Hermes v1.0.6, and **Preset 4** follows RikkaHub master `52c54de`. If you change their behavior, rename the package. Don't call a modified port "1:1".
- **Preset-quality bar (for a "Tested" badge, optional):** zero-config defaults, model slots instead of hard-coded providers, card fits one screen, test suite green, migrations for every storage change, and pack round-trips to and from all 4 presets.

## 10. Scripts (QuickJS)
- ES2023 module, `import { rec, block, doc, graph, llm, rank, chat, emit, state, net } from "lastchat:host"`. Every host call is async.
- Runs in an **isolated Android process**. You get everything you declared through host ops. The watchdog only stops you if you make no progress for 30 s (raise `watchdog_s` if you need to). Default heap is 256 MB, raisable in the manifest.
- Packages can't contain `.so/.dex/.jar/.apk`. That's a Google Play rule, not ours.
- Use scripts when ops can't express the logic. There's no need to justify it.

## 11. Tests (`lcmem test`; recorded LLM fixtures make them free and deterministic)
Required for the optional "Tested" badge. Recommended for everyone.

| Test | Passes when |
|---|---|
| **Replay** (≥ 200 turns with edits, regenerations, a branch switch) | No errors; retracted-source items are handled (or the host default applies) |
| **Golden retrieval** (`tests/golden/*.yaml`) | recall@k ≥ your threshold |
| **Profile honesty** | Measured send-path calls/latency and background calls fall within the declared `profile` (× 2 tolerance) |
| **Checkpoint resume** | Kill before, during and after every LLM and tool step, resume in a fresh process → identical storage; no tool applied twice |
| **Undo round-trip** | Run → Undo run → storage identical to before (or conflicts reported) |
| **Crash containment** | Injected op failures, script crash, hang → chat continues; error surfaced; no partial commits |
| **Permission toggles** | Each user-toggleable permission off → graceful degradation or an honest "needs X" |
| **User limits** | With the user's optional caps set, runs pause cleanly and resume later |
| **Migration round-trip** | Old fixtures migrate; rollback restores the snapshot |
| **Memory Pack round-trip** | Export → import into a fresh namespace → same golden results; cross-preset packs import with the declared lossiness |
| **Hostile pack** | Zip bomb, broken lines, injected chunk → no crash; flagged in the report |

Conversation fixture lines:
~~~json
{"t": 17, "role": "user", "text": "My exam is on 17 March", "time": "2027-01-10T18:02:00+02:00", "frame": "real"}
{"t": 17, "event": "regenerate"}
{"t": 18, "event": "edit", "target": 15, "text": "Actually it's the 18th"}
{"t": 30, "event": "branch_switch", "to": 12}
{"t": 31, "event": "kill", "where": "agent:dreamer:step:5:during_llm"}
{"t": 32, "event": "undo_run", "agent": "dreamer"}
~~~

## 12. `lcmem` CLI (JVM; the same `:memory-core` code as the app)
| Command | Does |
|---|---|
| `lcmem init --pattern blocks/facts/episodes/sumtree/graph/agent/remote` | Scaffold |
| `lcmem fork rikkahub.memory my.memory` | Copy a preset, set `based_on`, drop the signature (the label only) |
| `lcmem rebase` | Show and merge changes from a newer preset version into your fork |
| `lcmem lint` | **Errors only for lies and breakage** (undeclared access, a wrong `profile`, broken references, schema). Everything else is a *suggestion* you can ignore |
| `lcmem infer-permissions` | Static capability inference vs the manifest |
| `lcmem test [--record]` | §11 (record once with your key; replay free) |
| `lcmem agent simulate librarian --model mock:adversarial` | Step-by-step agent trace: calls, cost, writes, what Undo would revert |
| `lcmem replay conv.jsonl --show-prompt` | What gets injected per turn, and why |
| `lcmem bench` | Measures send-path latency and cost so your `profile` is honest |
| `lcmem card` | The exact Review Card users will see |
| `lcmem diff old new` | Permission/storage diff = re-approval prompt |
| `lcmem pack export --from fixtures` / `lcmem pack import x.lcmempack --dry-run` | Build test packs; show the direct-map report, lossiness, chunk count |
| `lcmem estimate x.lcmempack --model gpt-mini` | Calls/tokens/€ range for agent ingestion |
| `lcmem pack / sign` | Canonical zip + hash; optional ed25519 ("Verified author" label) |

| `lcmem upstream-diff rikkahub.memory` | Compare bundled prompts/constants with upstream RikkaHub master |

## 13. Final report to the user (always give this)
- What it remembers, in one sentence, and what it's based on.
- The review card (paste `lcmem card`).
- Measured cost and latency vs the declared `profile`.
- Where to set limits if they want them, and how to Undo.
- Memory Pack: what exports, what imports directly, the lossiness notes.
- Test summary, and known gaps if it's a port.

## 14. Common pitfalls (advice, not rules)
- Undeclared access or a rosy `profile`. This is the only thing the linter fails, because the card would lie.
- Agent tools that append blindly: duplicates on resume.
- Graph extraction on every turn without batching: needless cost.
- Writing roleplay facts into the real-user scope without the user knowing. Use the host `frame` stamp.
- Silently dropping unmappable fields on export. Use `raw`.
- A modified port still called "1:1".
