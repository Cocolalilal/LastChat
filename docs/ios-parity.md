# iOS parity

Android on `LastChat` is the acceptance reference. This branch is `ios-port`.
Nothing in the matrix is marked **done** until the same screen has been built
and rendered on both platforms and compared. Source that compiles on Android
and is wired into the iOS Compose host is **partial**.

The iOS UI follows the `cursor/ios-1-1-port-deb3` approach: Kotlin Multiplatform
for shared logic, Compose Multiplatform in `:ui-core` and `iosApp` for the
screens, and a thin SwiftUI host (`LastChatIOSApp`) that embeds the Compose
view, WidgetKit, the share extension, and background tasks. SwiftUI is the
application shell, not a second layout system. That is the deb3 design, and it
is the one that can keep spacing, type, shape, and motion on the same Compose
code Android already runs.

## What was salvaged from deb3

Deb3 tip `b146aa8` was 63 commits ahead of merge-base `c475a596`, while
`LastChat` had moved 271 commits past that base. 178 files that `LastChat` had
not touched were brought forward. 28 files both sides had edited (generation,
chat service, DI, provider manager, preferences) stayed on the current
`LastChat` implementation so Android behavior was not replaced by the older
branch.

Brought forward and kept:

- Portable chat store, generation helpers, task scheduler, spontaneous-message
  helpers, message templates, and the JSON conversation store, with tests.
- Portable zip, skill packages, character cards, assistant regexes, OpenType
  font tables, log ring, WebDAV, MCP client, web API router, document text,
  tar.bz2 extract, update checker, and multipart form bodies.
- iOS app controller and Compose shell from deb3 (chat, drawer, settings,
  statistics, image generation, backup import, skills, lorebooks, MCP, web
  server, STT, WebDAV, share extension, widget).
- iOS platform adapters: Darwin HTTP, Keychain, files, haptics, OCR, speech
  recorder, share sheet, widget store, system TTS, JavaScriptCore.

Adjusted while landing on current `LastChat`:

- `ModelCatalog` and `ModelMetadataResolver` live in `:ai` so iOS can use them,
  but Venice metadata handling and the chat-model tool-ability default stay as
  on Android. Android still reads the bundled catalog from assets.
- `AILoggingManager` uses the shared log ring. The public add/clear/get API is
  unchanged.
- TTS text filtering uses Android's paragraph-bounded algorithm. The shared
  types stay in `me.rerere.rikkahub.utils` for the iOS preferences file.
  Android's own `prepareTtsText` in the app module is unchanged.
- `ImageGenerationParams.inputImages` was added with a default empty list.
  ComfyUI image upload no longer calls a suspending function from `mapIndexed`.
- `RoomPortableConversationStore` pages through the existing repository instead
  of DAO methods that only existed on deb3. Daily-activity import uses the
  current backfill SQL. It is not on the Android UI path.
- iOS marketing version matches the current Android app, 1.4.9 (42). Android
  `versionName` / `versionCode` were not bumped.

Not taken from deb3, because those edits rewrote Android files that have since
changed: `GenerationHandler`, `ChatService`, `ProviderManager`, preference
models, and the DI graph. iOS calls the shared provider stack directly instead.

## Screens

| Android surface | iOS | Status | Notes |
|---|---|---|---|
| Chat (`ChatPage`) | Compose chat in `LastChatIosApp` | partial | Shared composer, bubbles, attachment strip, and drawer button live in `:ui-core`. Streaming uses `ProviderManager` (OpenAI, Google, Claude). Not screenshot-compared. |
| Menu / drawer (`MenuPage`) | Modal drawer | partial | Android also has a full `Screen.Menu` route. iOS opens the shared modal sheet. Statistics on Android are inside the menu; iOS also has a separate statistics route. |
| Setup (`OnboardingPage`) | none | missing | Fresh Android installs can show setup. Screenshot launches skip it via `lastchat_screenshot`. iOS starts in chat. |
| Assistant list and detail | Assistant settings sections | partial | Name, prompt, memory, tools, multiple assistants. The full Android sub-page set (profile, UI, advanced, context, per-assistant skills) is not a separate navigation tree. |
| Image generation (`ImageGenPage`) | `IosImageGenerationPage` | partial | OpenAI, Google, and ComfyUI workflow fields, gallery, image-to-image input. Not rendered here. |
| Share handler | Share extension | partial | Extension target is in the Xcode project. Not run on a device. |
| Web view | local web server + SPA bundle | partial | Ktor host and `web-ui` copy task exist. In-app WebView route is not ported. |
| Display, fonts, UI customization, roleplay style | Appearance sections | partial | Shared theme tokens and six palettes. Custom TTF loading is in the iOS controller. |
| Default model | Model picker | partial | Searchable picker over persisted providers. Full catalog favorites UI is thinner than Android. |
| Providers and provider detail | Provider editor | partial | OpenAI, Google, Claude, plus ComfyUI for images. Keychain secrets. Shared `KeyRoulette` applies when a secret contains several keys separated by whitespace or commas; the iOS field is one string, not Android's key router UI. |
| Search | Search settings | partial | Portable search services compile for iOS. SearXNG advanced auth is still thin. |
| Text-to-speech | TTS settings + AVFoundation player | partial | Eight cloud providers. Android system TTS maps to `AVSpeechSynthesizer`. |
| Speech-to-text | Speech section + recorder adapter | partial | Cloud STT contract is shared. On-device Sherpa is Android-only. |
| MCP | MCP section | partial | Portable MCP models and SSE/HTTP client code. Not exercised against a live server here. |
| Web server | Web section | partial | Preferences and local server hooks. NSD/mDNS behavior is not verified. |
| Android integration | Explicit iOS section | partial | Shows the integration settings that have an iOS stand-in (share, widget, overlay intent). Notification-listener access is not possible for an App Store app. |
| Backup local import/export | Backup section | partial | Zip import aimed at Android backup archives, with tests in `iosApp` common tests. Round-trip was not executed on a device. |
| WebDAV backup | WebDAV section | partial | Portable WebDAV client. Not run against a server. |
| Chat storage | Data section | partial | Maintenance hooks exist. Room vacuum/behavior stays on Android. |
| Lorebooks and skills | Editors + skill zip import | partial | `PortableSkillPackage` and lorebook models are shared. |
| Additional context | Prompt injection editors | partial | Portable prompt models. Detail screens are not a 1:1 copy of every Android field. |
| About | Shared about body | partial | Same launcher asset and grouped rows in `:ui-core`. Version string is 1.4.9. |
| Developer | Developer section | partial | AI log ring. Not the full Android developer page. |
| Workspaces | Workspaces section | missing | PRoot Linux sandbox cannot run as on Android. The iOS controller binds `UnavailableOnDeviceWorkspaceRuntime`. |
| Workspace terminal | none | not possible | Depends on the on-device PRoot session. |
| Local LLM (`SettingLocalLlmPage`) | section only | missing | LiteRT-LM is Android. iOS binds `UnavailableOnDeviceLlmRuntime`. Model download orchestration was salvaged as portable code and is not a working on-device runtime. |
| Assistant overlay activity | App intent deep link | partial | Swift registers a deep link into the controller. The overlay UI is not the Android `AssistantOverlayActivity`. |
| Widgets | WidgetKit extension | partial | Snapshot contract is shared. Glance layout is not reproduced pixel for pixel. |
| Text selection / quick ask activities | none | missing | Android trampoline activities. Share extension is the closest inbound path. |

## Features

| Feature | Status | Notes |
|---|---|---|
| Streaming chat | partial | OpenAI-compatible, Google, and Claude through `PlatformHttpClient`. Cancellation and checkpoint persistence exist in the iOS controller. Not watched against a live provider. |
| Tool loop | partial | Search, notifications, TTS, questionnaires, image generation, and JavaScriptCore `eval_javascript` are wired. 256-step ceiling matches Android. QuickJS stays on Android. |
| Memory | partial | Core memories, basic and searchable recall, adaptive extraction models. iOS background refresh is `BGAppRefreshTask`, which is best-effort rather than WorkManager. |
| Attachments | partial | Document picker, sandbox copy, shared tiles. PDF/DOCX prompt parsing is portable text extraction, not MuPDF rendering. |
| Avatar mark and eyes | missing | Draw math stays in the Android module. It calls `android.graphics.Path`, `PathMeasure`, `Region`, `Matrix`, and `Paint.getFillPath`. iOS avatars are emoji, image, or a letter. Moving the engine without an Android-identical path actual would change the pixels Android draws. |
| Model catalog | partial | Parser, merge, and resolver are in `:ai`. Android still loads `assets/lastchat_catalog.json`. |
| Backup round-trip | partial | Import tests cover the archive reader. A real Android export was not imported on iOS here. |
| Haptics | partial | Twelve semantic patterns map to UIKit feedback. Timing is not measured. |
| Motion | partial | Shared springs live in `:ui-core` for the controls that have moved. Full route transitions are not all shared. |
| Themes | partial | Six palettes, AMOLED transform, Google Sans Flex resource in `:ui-core`. Variable-font rendering is not screenshot-checked. |

## Screenshots

`.github/workflows/ios-build.yml` runs on pushes to `ios-port` and on
`workflow_dispatch`.

- macOS builds an unsigned iOS Simulator app (`CODE_SIGNING_ALLOWED=NO`),
  boots an available iPhone simulator, and launches with
  `LASTCHAT_SCREENSHOT` set to `chat`, `menu`, `settings`, `statistics`,
  `image`, and `about`.
- Ubuntu builds `:app:assembleStableDebug` and launches the same screen names
  with the `lastchat_screenshot` intent extra, which is ignored unless that
  extra is present. Setup is skipped only in that case.
- Artifacts: `LastChatIOS-simulator-unsigned`, `ios-parity-shots`,
  `android-parity-shots`.

This Linux VM has no Xcode and no `/dev/kvm`, so those renders were not
produced in the agent environment. Drop the workflow PNGs into
`docs/ios-parity-shots/` next to this note when the run finishes. Do not treat
a missing PNG as a match.

## Next steps

1. Let the workflow finish, then compare `ios-*.png` with `android-*.png` and
   fix spacing, type, and color from the images.
2. Keep Android path operations as the `android` actuals and add Skia/Compose
   actuals for `PathMeasure`, region hit-testing, and stroke expansion so the
   avatar engine can move to `:ui-core` without changing Android output.
3. Point Android chat paging at `RoomPortableConversationStore` only after the
   in-memory page helper is replaced with the existing SQL paging source.
4. Fill onboarding, assistant sub-pages, and provider key-router UI from the
   Android composables, still in `:ui-core`, so iOS does not keep a parallel
   layout.
5. Run one backup export from Android and import it on the simulator.
