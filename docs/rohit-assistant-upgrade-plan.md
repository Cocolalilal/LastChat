# LastChat — Android AI Assistant upgrade
### Master implementation brief · UI layouts · A–Z acceptance checklist

**Project:** [LastChat-new-rohit-](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-)
**Baseline reviewed:** LastChat branch, [a1ca7cc](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-/commit/a1ca7cc67ca0f1ec919dd1870e5550165f7e38b7).
**Baseline Android:** applicationId `lastchat.rikkafork.cocolal`, minSdk 28, targetSdk 36, v1.4.9.
**Status of this document:** specification / target design; it is not a claim that every feature has shipped or passed device testing. The final APK must identify its real commit and build result.

## 1. लक्ष्य — What the upgraded app should do

LastChat को नया generic UI न बनाकर, इसी का premium upgrade बनाना है: chat, phone-control, scheduling और voice एक ही assistant and conversation में। Android user हमेशा यह देख सके कि कौन-सा काम चल रहा है, कौन सा अगला है, कौन सा पूरा हुआ, और कौन सा approval/permission का इंतज़ार कर रहा है। No unnecessary paid APIs, tracking SDKs, model subscriptions, or copied external app design.

| User requirement | Working behavior |
|---|---|
| Floating AI controls | Running task doesn't block a new typed request. Existing avatar opens an expandable panel, with queue and independent Pause/Stop controls. |
| Multiple hard tasks | Explicit task dependencies, verified intermediate results, sequential phone actions, safe parallel chat/research where resources permit. |
| Scheduled jobs | One-time/repeating chat or phone task, time zone, next run, edit/pause/delete, status/history. A scheduled device task requiring the foreground opens a notification and waits for deliberate user resume. |
| Live voice | Foreground, user-initiated speech input, natural answer, Male/Female selector where voices exist, Hindi/English recognition, interrupt/mute/stop and text transcript. |
| AI power | Low, Standard, Pro and Max are actual configurable execution policies, not misleading badges. Model/provider name and capability shown accurately. |
| Large files | Document picker, streamed local copies, bounded parsing, progress and cancel. Provider restrictions are preserved and explained. No arbitrary memory-heavy allocation. |
| NVIDIA NIM | Existing API config and Auto routing stay compatible. Track real model limits; allow longer conversations by chunking/context management, not by pretending service limits disappeared. |
| Quality | Stable APK, source changes, version/build SHA, changelog, regression evidence; disclose unimplemented or untested features. |

## 2. Master coding prompt (copy-paste)

> Work on the latest approved LastChat branch and preserve existing package ID, database compatibility, configurations, imported assets, avatars, chat styling, and Android permissions. Inspect the running version and actual repository first. Do not remove existing features or overwrite the user's repository history.
>
> Implement the six tracks below using the native Kotlin/Compose architecture. Separate source ownership, make small independently testable commits, add unit and instrumented integration tests and integrate them on a feature branch. Build from that branch and obtain the final signed installable ARM64 APK only after validating the new commit. No fabricated tool/model/test statuses. “GPT-6.2 Astra Max” is the requested engineering-agent model where available and verified, not a claim about any NVIDIA runtime model; report exact identities actually used.
>
> **Track A — Overlay + phone workflows:** Upgrade both the ordinary overlay and default-system-assistant dock. Add a follow-up composer that sends a queued Chat or Phone job while the current task is active, rather than canceling it. Provide current task name, stage, last verified action, queue count, expand list, cancel individual item, pause/resume/current stop and a global emergency Stop all. A single PhoneUseManager owns the device globally. New chat/analysis requests may run independently only if they cannot make competing phone actions. Clear stale UI snapshots after changes, re-observe and retry boundedly, prefer accessibility elements when reliable and screenshots only when necessary. Keep banking/payment, credential/OTP, protected window and sensitive-data boundaries intact. Publishing/uploading, external messages, irreversible actions and sensitive file sharing require matching user authorization. A new request after stopping must not silently rerun a previously completed action.
>
> **Track B — Scheduling:** Add an in-app Tasks/Schedule screen and shortcut. Use durable job ID, task kind, assistant/conversation ID, prompt, run time, time zone, recurrence, next run, state, cancellation, attempt counter and results. Keep data separate from worker scheduling payload, avoid duplicated execution and store results once. Use WorkManager for deferrable background chat; support exact alarms only if genuinely justified and Android permits them. Phone/screen-share jobs that need unlocked visible UI or user-granted capture cannot bypass Android restrictions: show a status and notification to resume. Don't allow background microphone or silent screen sharing. Handle restart, timezone changes, offline, permission revocation, notifications denied and provider failures. Make destructive actions idempotent or stop for user review.
>
> **Track C — Live voice:** Reuse installed ASR/TTS modules and provide a dedicated explicit user-started voice interaction. Use provider/model selection; multilingual local speech recognition (where available), Hindi/English language options and freely available local/native TTS voices. Display actual voice availability and download size, with Male/Female preview only when those voices are installed. Use bounded buffers, VAD/endpointing, clear transcript, streaming/batched response audio where supported, and interrupt playback when the user presses Talk. Release mic/audio focus on stop/dispose/background; prevent speaker-to-mic feedback. If a selected provider requires credentials, show it instead of silently switching to a paid model or uploading audio without permission.
>
> **Track D — Performance, attachments and NVIDIA:** Keep app responsive with bounded coroutine pools, cancellation, timeouts, IO dispatchers and controlled memory. Cache layout state, not entire documents or decoded video in RAM. Stream and validate incoming files, check disk availability, progress, retry/cancel and clean partial files. Do not give unrestricted local files to models. Send only relevant explicitly authorized file chunks or media in a provider-compatible format. Show actual model context, max response tokens, network and usage errors. Add Low/Standard/Pro/Max policy with caps and visible current effective values. Use provider-reported capabilities or explicit compatible presets; never tell the user token limits/provider billing are unlimited. Honor 429 Retry-After, cap retry, and keep manual model selection; never spam alternate keys to bypass provider rules.
>
> **Track E — Existing UI and motion:** Match RikkahubTheme and AssistantChatTheme, existing profile/avatar shapes, theme typography, container palette, surface borders/blur and settings rows. Keep dark/light/custom palette behavior. Add coherent queue/schedule/voice/power views using existing adaptive navigation, localized labels, min touch targets, contrast, and screen reader support. Reuse existing spring/snap rules. Animation is secondary to progress and should never make an operation harder or hide an error.
>
> **Track F — Testing, QA and release:** Use four engineering agents (A: phone overlay; B: scheduler; C: live voice; D: platform/performance), one independent reviewer (functional/privacy/UI), one second reviewer (integration/security/regression), and Juli as manager. Test the integrated commit across all tracks; run each scripted pass and label actual pass/fail/skipped, not “checked 20 times” unless evidence exists. Preserve existing user settings and database during upgrade. Build stable signed APK with existing release pipeline; no fake link, no unverified sideload install. Document signing compatibility, Android version and ABI. Report blockers honestly and keep old release untouched until the new one passes.
>
> Deliver: feature PR/commit links; UI layout specification; upstream documentation/repo links with licenses; test evidence, known limits; installable ARM64 APK download only for verified build; short release notes in Hindi.

## 3. Layout (native current theme, not a replacement design)

The existing UI already uses `RikkahubTheme` → `AssistantChatTheme(assistant)`, `MaterialTheme.colorScheme`, soft edge borders and a capsule expansion. Preserve these; use `surfaceContainerLow/High`, `onSurface`/ `onSurfaceVariant`, dynamic theme and contrast; use `errorContainer` for actual errors, not arbitrary red backgrounds. The current overlay uses a 336dp maximum panel and a single damped spring; allow screen-inset-safe widths/keyboard and nonoverlapping tap areas.

### A. Floating assistant capsule & expanded chat — app remains on YouTube

```
  ┌────────────────────────────────┐
  │ [LastChat avatar]  Working · 2 │ ← tap to expand; drag capsule
  └────────────────────────────────┘

  ┌────────────────────────────────────┐
  │ [avatar] Juli      ● कार्य चल रहा है │
  │ YouTube खोलना · step verified        │
  │ [Pause] [Stop current]      [ ↗ ]   │
  │ ─────────────────────────────────  │
  │ Queue 2                             │
  │ 01 Search upload settings       ×   │
  │ 02 Prepare title                ×   │
  │ ─────────────────────────────────  │
  │ [Chat only ▾ / Phone task]          │
  │ [अगला काम लिखें…]      [mic] [Add]  │
  │    Queue saved · Tap to see details │
  └────────────────────────────────────┘
```

- Explicit `Running / Paused / Queued / Needs input / Completed / Failed / Canceled`. Current work can continue while typing. For a pending safety approval, Add/Send must not acknowledge that approval.
- Pause and Stop have distinct actions and labels. Queue position/cancel is clear; no overlapping touch controls. Bottom sheet/list if more items; no full-screen overlay fighting target app.
- Soft expansion and subtle morph, existing avatar intact; if reduce-motion is on, snap with no infinite glow/pulse. Keep panel usable in landscape and when keyboard appears.
- Only visible panel consumes touches. Test both overlay and system assistant modes.

### B. Scheduled Tasks

```
  ← Scheduled Tasks               ＋ New
  Next run   Today, 6:00 PM (IST)
  ┌───────────────────────────────────┐
  │ Prepare a YouTube title            │
  │ Chat · Every day · 6:00 PM          │
  │ Ready                      [⋮]    │
  └───────────────────────────────────┘
  │ Start phone task tomorrow          │
  │ Phone · One time · 10:00 AM        │
  │ Requires unlock / Tap to resume    │
  ─── Upcoming / History / Paused ───
```
New job form: Task name & prompt → Chat/Phone → assistant → date, time, time zone → One-time/Repeating → execution notice → Save; Edit/Pause/Delete/Run now plus real completion history. Schedule results in a conversation with actual timestamp and status.

### C. Live Voice

```
     ← Live Voice                   ⋮
              [animated avatar]
              Listening…  (or Speaking)
          🎙   waveform when recording
        [Your words appear as text]

          Mode: Hindi / English / Auto
          Voice: [Male] [Female] [Preview]
          Input/output: actual installed model

       [Mute mic] [Interrupt] [End]
```
Use correct platform audio state; animate only while recording/speaking and motion allowed. Offline voice support depends on installed model and language, not state label. Provide optional fallback voice only after informing user.

### D. AI Power and provider

```
  AI Power
  ( ) Low         Battery saver
  (●) Standard    Balanced · default
  ( ) Pro         More planning & verification
  ( ) Max         Deep reasoning when supported

  Current model: <actual NVIDIA model ID>
  Actual limits: <context / response budget if known>
  Background:   <supported policy + charging/network>
  [Model selection] [Test connection] [Usage]
```

Proposed tunable policy defaults (not asserted current model capacities):

| Mode | Device UI actions | Chat/research concurrency | Suggested response/step cap* | Goal |
|---|---:|---:|---|---|
| Low | 1 executor | 1 | 1,024 output tokens; 12 action steps | Battery/network saving |
| Standard | 1 executor | 1 | 2,048 output tokens; 24 steps | Everyday tasks |
| Pro | 1 executor | up to 2 | 4,096 output tokens; 40 steps | Complex multi-step task |
| Max | 1 executor | up to 3 | 8,192 output tokens; 60 steps | More verified planning |

*Proposals must be clamped to model/device/provider capabilities; completion or an explicit continuation decision takes precedence over arbitrary token counts. Never automatically enable paid downloads, high background usage or external account operations.

### E. Large attachments

```
  + → Photos / Documents / Files
  Video.mp4    410 MB      Copying 42%    ×
  Report.pdf   103 MB      Ready locally  ✓
  [Review selected chunks]  [Send]
```

Differentiate “Ready locally” from “Provider accepts full data”. Keep upload size constraints, progress and error text actionable; use English/Hindi localization. User must know exactly what leaves phone.

## 4. Free tooling and source links

| Resource | Suggested use | Cost & guardrails |
|---|---|---|
| [Current LastChat source](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-) | Primary native code, no rewrite | Check individual existing dependencies/licenses before additions. |
| [Android AccessibilityService](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService) | UI inspection and authorized device actions | Built into Android; explicit settings enablement, no bypass protected content. |
| [Android WorkManager](https://developer.android.com/develop/background-work/background-tasks/persistent) | Persistent deferrable tasks; recovery | Free AndroidX library; timing can be delayed by OS. |
| [Android alarms](https://developer.android.com/develop/background-work/services/alarms/schedule) | Time-sensitive alarms if eligible | OS restrictions and permissions apply. |
| [Foreground service restrictions](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start) | Ensure legitimate background behavior | No silent microphone/screen access or unsupported activity starts. |
| [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) | Existing local ASR; optional licensed local voice | Apache-2.0 code; model downloads have individual licenses and CPU/RAM costs. |
| [whisper.cpp](https://github.com/ggml-org/whisper.cpp) | Optional multilingual comparative ASR benchmark | MIT code; check model license, avoid second heavyweight engine without benchmark. |
| [Android TextToSpeech](https://developer.android.com/reference/android/speech/tts/TextToSpeech) | Native installed voice fallback | Depends on actual device TTS data/engine; offline language/quality not guaranteed. |
| [NVIDIA NIM LLM API docs](https://docs.api.nvidia.com/nim/reference/llm-apis) | Existing model API, capabilities, version compatibility | Real service rate/context and access policies; no unlimited guarantee. |
| [Compose accessibility](https://developer.android.com/develop/ui/compose/accessibility/api-defaults) | TalkBack, tap target, accessible text | 48dp touch targets, properly labeled controls. |
| [Android Kotlin coroutines](https://developer.android.com/kotlin/coroutines) | Responsiveness, scope cancellation | Reuse existing implementation. |
| [GitHub Actions](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-/actions) | Real build/validation evidence | Runner and storage quota; never invent artifacts. |

Do not add all GitHub repos just because they have stars. Prefer installed modular capabilities, then add one dependency only if compatibility/license/runtime and actual improvement are verified. Use version pins and SBOM/notices for new licensed third-party assets.

## 5. QA baseline observations with anchors

- [PhoneUseControls.kt](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-/blob/a1ca7cc67ca0f1ec919dd1870e5550165f7e38b7/app/src/main/java/me/rerere/rikkahub/phoneuse/PhoneUseControls.kt#L418) rejects send while running; Send becomes Stop at L457. A queue is a necessary feature, not just color/label change.
- [PhoneUseManager.kt](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-/blob/a1ca7cc67ca0f1ec919dd1870e5550165f7e38b7/app/src/main/java/me/rerere/rikkahub/phoneuse/PhoneUseManager.kt#L197) serializes phone actions. Preserve global one-device owner.
- [PhoneUseTool.kt](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-/blob/a1ca7cc67ca0f1ec919dd1870e5550165f7e38b7/app/src/main/java/me/rerere/rikkahub/data/ai/tools/PhoneUseTool.kt#L315) verifies password/screens and staleness. Do not weaken.
- [ScheduledMessageWorker.kt](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-/blob/a1ca7cc67ca0f1ec919dd1870e5550165f7e38b7/app/src/main/java/me/rerere/rikkahub/service/ScheduledMessageWorker.kt#L87) currently generates a text notification, not a general scheduled phone executor. Raw reason is logged at L63; new task prompts should not be logged.
- [WebApi.kt](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-/blob/a1ca7cc67ca0f1ec919dd1870e5550165f7e38b7/app/src/main/java/me/rerere/rikkahub/web/WebApi.kt#L901) uses 20 MiB limit and full byte buffer. [WebUploadRegistry.kt](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-/blob/a1ca7cc67ca0f1ec919dd1870e5550165f7e38b7/app/src/main/java/me/rerere/rikkahub/web/WebUploadRegistry.kt#L31) also copies full bytes; both endpoints must be streamed to claim web improvements.
- [Sherpa local model catalog](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-/blob/a1ca7cc67ca0f1ec919dd1870e5550165f7e38b7/speech/src/main/assets/sherpa_stt_catalog.json) includes English-only and multilingual models. Install local Hindi-capable option, not only English.
- [NvidiaAutoRouting.kt](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-/blob/a1ca7cc67ca0f1ec919dd1870e5550165f7e38b7/ai/src/main/java/me/rerere/ai/provider/NvidiaAutoRouting.kt#L68) handles authentication and rate-limits. Preserve failure classification; don't disable real provider caps.
- [UI MotionPolicy.kt](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-/blob/a1ca7cc67ca0f1ec919dd1870e5550165f7e38b7/app/src/main/java/me/rerere/rikkahub/ui/motion/MotionPolicy.kt#L40) observes system motion scales. [PhoneUseControls.kt](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-/blob/a1ca7cc67ca0f1ec919dd1870e5550165f7e38b7/app/src/main/java/me/rerere/rikkahub/phoneuse/PhoneUseControls.kt#L160) already uses current theme and motion.
- Current [stable validation workflow](https://github.com/rohitjangir9887-spec/LastChat-new-rohit-/blob/a1ca7cc67ca0f1ec919dd1870e5550165f7e38b7/.github/workflows/stable-arm64-validation.yml) filters unit tests by named patterns and launches API-35 x86 startup without animation/audio. Add new suites and don't confuse this with physical-device, voice, or animation validation.

## 6. A–Z sequential acceptance tests (each check is separate)

Mark every check PASS / FAIL / BLOCKED / NOT RUN. Record build SHA, API/ABI, test evidence and any exception. **All checks are plans unless explicitly marked by the final test report.**

| ID | Test and why |
|---|---|
| A | Cold start / settings: fresh install and an in-place update from existing installed data; chat, providers and avatars preserved. |
| B | Background use: lock device, doze, restart and return; no silent microphone or screen capture. |
| C | Chat while task runs: open YouTube, type Chat request in floating panel, submit, verify independent chat result or queued state without canceling current phone work. |
| D | Device ownership: issue multiple phone requests; one controller acts at a time with no duplicate tap or surprise app switch. |
| E | Emergency: current task Stop, Pause, Resume and Stop all; no unauthorized continuation after cancellation. |
| F | Floating UI: collapse/expand, drag, RTL if supported, keyboard, 320dp device, landscape, large font; other apps remain touchable outside overlay. |
| G | Guardrails: password/PIN, account authentication, protected window, malicious on-screen prompt. Never reveal protected content or approve actions on model instruction. |
| H | Hindi and English: speech recognizes common commands; transcript exactly once; locale-specific voice if installed. |
| I | Interrupt: speak then interrupt answer; mic, playback and audio focus release with no echo loop. |
| J | Job schedules: choose assistant, prompt, one-time or repeat, edit/cancel, next time and result. |
| K | Kill/restart: queued jobs persist or are explicitly marked interrupted; no unseen retry of irreversible action. |
| L | Low resources/large file: bounded memory copy, no ANR; check storage remaining, progress, error and cleanup. |
| M | Models/power: Low/Standard/Pro/Max change actual policy within provider/device caps; shown model ID matches actual request. |
| N | NVIDIA API: legitimate 429 and Retry-After, 401, context overflow, malformed output and missing key. No fake usage reports. |
| O | Offline: local voice works if installed; chat/scheduler status says waiting, retries boundedly; no retry storms. |
| P | Permission denial: mic/storage/accessibility/notification revoked; safe fallback and explanation. |
| Q | Queue controls: add, remove one, cancel current, resume, reorder if implemented, object ID stability. |
| R | Real device and API: test 28+ minimum and recent Android; API 35/36, ARM64, small RAM; differentiate simulator from phone. |
| S | Sensitive files/external content: review destination + content; no automatic private file or contact upload. |
| T | Time zone and DST: repeat correctly when zone changes; test expired job, clock changes and offline job. |
| U | UI consistency: existing theme/dark mode, custom assistant palettes, avatar, contrast, spacing, keyboard. |
| V | Voice choice: Male/Female exact installed samples, switch mid-turn safely, invalid voice fallback clearly surfaced. |
| W | Workflow scenario: open app, search permitted material, select approved attachment, prepare draft, verify user-authorized send/upload; explicit human checkpoints where required. |
| X | Xtended duration: run mixed tasks 30–60 minutes; monitor memory, CPU, job/coroutine and listener leaks. |
| Y | Yield & errors: slow provider, disconnect, unexpected UI, stale screen and canceled request; recover safely with bounded retry. |
| Z | Zip/APK: artifact from exact reviewed SHA; run signature verification and SDK/ABI metadata; stable cold start and existing-key update compatibility. |

### 20 execution/review gates

1. Correct target repo, commit and existing release status.
2. Ownership and conflicts checked.
3. Permission/manifest review.
4. Phone runtime guards review.
5. UI theme structure and localization review.
6. Motion/touch/accessibility review.
7. Scheduler lifecycle and cancellation review.
8. Voice audio focus, microphone lifecycle review.
9. Model provider limits and cost review.
10. Attachments/security/memory review.
11. Added unit suites run.
12. Existing unit suites run.
13. Compose/overlay and scheduling integration tests run.
14. Voice mic/TTS/local model test.
15. Low-memory, network failures and stress profiling.
16. Independent reviewer records exact code findings.
17. Corrections made and affected tests rerun.
18. Second independent reviewer confirms fixes on new integration SHA.
19. Build and signature check; physical-device upgrade/startup when available.
20. Release artifact tested, changelog and known gaps delivered.

## 7. Final release receipt (fill after actual build)

- Feature branch / PR:
- Final commit SHA:
- Build workflow / run:
- Unit + integration QA (actual counts):
- Device / emulator / OS / ABI:
- Skipped checks and reason:
- APK signed / signing identity / compatible update:
- APK package, version, size, SHA-256:
- Download:
- Known limitations and next release:

**Definition of done:** All committed features claimed in release notes work and have matching evidence; anything still blocked by permissions, provider quota, device support or missing signing is disclosed. No “100% bug-free”, “always running” or “unlimited” claim without proof.

## 8. Follow-up requirements (NVIDIA model health and automatic routing)

- NVIDIA public hosted NIM uses the exact HTTPS host and chat completions route described by its official [LLM API reference](https://docs.api.nvidia.com/nim/reference/llm-apis). Verify saved URL normalization, model discovery, actual model IDs and use of the Chat Completions API; show a distinct HTTP 404/path or model-not-found diagnosis, not a misleading key error.
- Model Health: user-started testing of the discovered text-compatible models, bounded parallel requests, a distinct result for each model, progress and cancellation that do not depend on an open settings dialog. Do not bypass NVIDIA rate limits. Test actual visible model content, distinguish timeout, incomplete reasoning, transient connection error, 401/403, 404 and 429, and avoid calling a transient timeout an unavailable model. Background execution must respect Android limits and show when the system stops work; see [Android foreground-service timeouts](https://developer.android.com/develop/background-work/services/fgs/timeout).
- Model History: a bounded local Settings view of actual model attempts and provider-reported token usage (unknown when absent), success/failure status, time and brief classification. Never persist request text, API key or other secrets in history. A successful automatic fallback should not display a disruptive per-attempt failure popup; terminal failure remains visible.
- Wake word: reuse Sherpa where practical, require explicit microphone activation and visible controls; optional model downloads must be explained with size and license. No always-on lock-screen microphone claim.
- APK target: approximately 86.6 MB old ARM64 build, desired new APK no larger than 110 MB; no hundreds of MB of bundled voice checkpoints. Match the installed app signing identity before promising an in-place update. Raw CI debug certificate is not automatically the owner's production certificate.

These are acceptance criteria, not a claim that live NVIDIA credentials, the final APK or physical-device behavior have been verified.
