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
  current backfill SQL. Android Koin binds it for statistics. Chat paging
  still uses the SQL repository, not the in-memory page helper.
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
| Local LLM (`SettingLocalLlmPage`) | section only | missing | Android uses LiteRT-LM 0.18. Google ships an iOS Swift package, `LiteRTLM` 0.20.1 (`Engine` / `CLiteRTLM.xcframework`, iOS 15+). It is not linked: there is no Mac here to compile the Xcode project. iOS still binds `UnavailableOnDeviceLlmRuntime`. |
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
| Avatar mark and eyes | partial | The engine lives in `:ui-core`. Android still draws with `android.graphics` (`PathMeasure`, `Region`, `Paint.getFillPath`). iOS uses a Skiko actual (sampled stroke, because Skiko `Paint` has no `getFillPath`). Android rendered the frozen blob, heart, and star board. iOS has not rendered it. |
| Model catalog | partial | Parser, merge, and resolver are in `:ai`. Android still loads `assets/lastchat_catalog.json`. |
| Backup round-trip | partial | Import tests cover the archive reader. A real Android export was not imported on iOS here. |
| Haptics | partial | Twelve semantic patterns map to UIKit feedback. Timing is not measured. |
| Motion | partial | Shared springs live in `:ui-core` for the controls that have moved. Full route transitions are not all shared. |
| Themes | partial | Six palettes, AMOLED transform, Google Sans Flex resource in `:ui-core`. Variable-font rendering is not screenshot-checked. |

## Screenshots

GitHub-hosted macOS jobs were requested on `macos-latest` and `macos-14`.
`macos-14` is rejected (`macos-14-arm64-us-default` is not a supported
configuration). `macos-latest` stayed queued and GitHub then reported
`The job was not acquired by Runner of type hosted even after multiple attempts`.
The account's Actions budget is blocked at $0, so this branch no longer
requests a GitHub macOS runner.

`.cirrus.yml` is the unsigned simulator build (`CODE_SIGNING_ALLOWED=NO`,
no compute credits, no keystore). Cirrus CI's cloud allows one free macOS VM
for a public repository, on `ghcr.io/cirruslabs/macos-runner:sonoma`. The
task does not start until the Cirrus CI GitHub App is installed on this
repo. This agent cannot install that app. Codemagic's 500-minute Mac tier
and Bitrise's hobby tier need an owner account; Bitrise also asks for card
verification, which was not used. No self-hosted Mac worker is connected.

`.github/workflows/ios-build.yml` still builds the Android debug APK on
Ubuntu and captures `chat`, `menu`, `settings`, `statistics`, `image`,
`about`, `avatar`, `avatarmotion`, `streaming`, `assistants`, `providers`,
`models`, `attachments`, `search`, `backup`, and `avatareditor`. Those
Android PNGs, plus `android-avatarmotion.mp4`, are in
`docs/ios-parity-shots/` from the Pixel 6 API 34 job. Crash logs for that
run were empty. The motion clip shows the star mark blink (eyes close, then
open). There is no matching iOS PNG, so none of those screens are marked
done.

## Persistence

`RoomPortableConversationStore` stays on Android and is registered in Koin
there. It needs Room and `ConversationRepository`, so it cannot be
constructed on iOS. iOS registers `JsonFilePortableConversationStore` as
`PortableConversationStore` from `installIosConversationStore`. Chat paging
on Android still uses the existing SQL path.
`JsonFilePortableConversationStoreTest` (save/list/delete, assistant
paging, daily activity after delete) passed on the JVM host. iOS import of an Android backup
reads `settings.json` and the `rikka_hub` SQLite database through
`IosSqliteFile`; the fixture tests compile, and they have not been executed
on a device. iOS export writes its own settings document, not an Android
Room database, so a full Android import of an iOS export is not done.

## Next steps

1. Install the free Cirrus CI GitHub App on this public repo, then let
   `.cirrus.yml` produce the unsigned simulator zip and `ios-*.png`.
2. Compare those PNGs with `android-*.png` and fix spacing, type, color,
   icons, and motion from the images.
3. Link the `LiteRTLM` Swift package only after a Mac can compile it.
4. Keep the PRoot workspace terminal as not possible on iOS.
