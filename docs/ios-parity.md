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
| Launcher icon | `AppIcon` asset catalog | partial | Composited from the Android adaptive icon: white `#ffffff` background plus `mipmap-xxxhdpi/ic_launcher_lastchat_foreground.png`. iPhone, iPad, and the 1024 marketing slot are filled. The marketing PNG is RGB with no alpha channel. Build 6b229c67 showed the placeholder grid because the catalog was missing. Not confirmed on a simulator home screen yet. |
| Chat (`ChatPage`) | Compose chat in `LastChatIosApp` | partial | Shared composer, bubbles, attachment strip, and drawer button live in `:ui-core`. The `+` button opens Camera / Photos / Files. Keyboard overlap is measured from `UIKeyboard` frame changes, and opening the drawer clears focus. Streaming uses `ProviderManager` (OpenAI, Google, Claude). Not screenshot-compared on a device yet. |
| Menu / drawer (`MenuPage`) | Modal drawer | partial | Android also has a full `Screen.Menu` route. iOS opens the shared modal sheet. Statistics on Android are inside the menu; iOS also has a separate statistics route. |
| Setup (`OnboardingPage`) | none | missing | Fresh Android installs can show setup. Screenshot launches skip it via `lastchat_screenshot`. iOS starts in chat. |
| Assistant list and detail | Characters list, detail cards, profile editor | partial | List uses the shared One UI header, Android search/list padding (16.dp), grouped swipe corners, and a top undo toast. Detail cards are still the iOS shell. Not screenshot-compared yet. |
| Image generation (`ImageGenPage`) | `IosImageGenerationPage` | partial | OpenAI, Google, and ComfyUI workflow fields, gallery, image-to-image input. Not rendered here. |
| Share handler | Share extension | partial | Extension target is in the Xcode project. Not run on a device. |
| Web view | local web server + SPA bundle | partial | Ktor host and `web-ui` copy task exist. In-app WebView route is not ported. |
| Display, fonts, UI customization, roleplay style | Advanced Settings hub | partial | The hub uses Android's large title, `Select` dropdown pills, Material You copy, and circular preset swatches. Fonts and UI customization sub-screens are still iOS forms. Not screenshot-compared yet. |
| Default model | Model picker | partial | Searchable picker over persisted providers. Full catalog favorites UI is thinner than Android. |
| Providers and provider detail | Provider list and editor | partial | The list is a large Model Providers title, search, an empty-state card, and import / add buttons on the bottom pill. Model rows use the shared `LastChatModelCard` and the 126 catalog SVGs in `ui-core` compose resources (`LastChatBrandIcon`). The editor still does not include Android's Edit Model, usage, or reload-models sheets. Not screenshot-compared yet. |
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
| Themes | partial | Six palettes and the AMOLED transform. iOS uses the platform font family so the variable font is not registered with Skia. Android still uses Google Sans Flex. |

## Screenshots

Earlier GitHub-hosted macOS jobs on `macos-latest` and `macos-14` were not
acquired (`macos-14-arm64-us-default` is not a supported configuration, and
`macos-latest` stayed queued until GitHub reported that no hosted runner
acquired the job). Codemagic's free personal Mac minutes are now spent, so
`.github/workflows/ios-build.yml` runs the unsigned iOS job on `macos-latest`
(ARM64) for pushes to `ios-port` and for `workflow_dispatch`. A newer push
cancels the in-progress run. The job uploads `ios-parity-screenshots` and
`ios-unsigned-ipa` (`LastChat-ios-unsigned.ipa`). It does not publish a
GitHub Release, and the `.ipa` is not committed.

Cirrus CI shut down, so `.cirrus.yml` is gone. `codemagic.yaml` remains for
the free `mac_mini_m2` pool with signing off, but that quota no longer
starts a build.

Build [6b229c671877e7c1ad83c8ab](https://codemagic.io/app/6b225bc9f80636c8af9b1948/build/6b229c671877e7c1ad83c8ab)
on `f8b290d6` succeeded and published six PNGs. They are the simulator home
screen. `LastChatIOS` pid 3334 launched, the scene went foreground, Metal
started, and about eight seconds later the process exited. The unified log
at the default level had no crash line. Nothing from that build is a
parity match.

The exit matches two startup aborts that do not print to the unified log.
`IosSecureSettingsStore.readString` threw on any Keychain status other than
success or "not found". An unsigned simulator returns
`errSecMissingEntitlement` (-34018). That throw ran inside `initialize()`
on a `Dispatchers.Default` coroutine with no exception handler, and
Kotlin/Native terminates the process. The first frame also loaded Google
Sans Flex six times through `Font(resource, weight)`, one Skia identity for
a variable font, which aborts after `MTLCompilerService` starts. Reads now
return null and log `LASTCHAT_KEYCHAIN`. `initialize()` catches failures,
logs `LASTCHAT_STARTUP_FAILURE`, and leaves the UI up. An uncaught hook
logs `LASTCHAT_UNCAUGHT`.

Build [6b22c8691877e7c1ad854f3a](https://codemagic.io/app/6b225bc9f80636c8af9b1948/build/6b22c8691877e7c1ad854f3a)
on `82764e62` compiled the simulator app and the unsigned device `.ipa`.
The screenshot gate then exited 1. The check text does not include the
report, so those PNGs were not compared and no row moved. iOS draws with
the platform font family. Registering Google Sans Flex stays off. The
themes row stays partial.

Build [6b22d3ff73c3501846f65d6b](https://codemagic.io/app/6b225bc9f80636c8af9b1948/build/6b22d3ff73c3501846f65d6b)
on `833f0de0` still failed the gate. The status line was
`chat:r1a0 menu:r0a0 settings:r0a0 statistics:r0a0 image:r0a0 about:r0a0`:
chat wrote `screenshot-ready` and the pid was gone before the capture
check; the other five never became ready. No screen is marked done.

Build `3c135115` logged the two exits. Compose throws
`IllegalStateException` unless `CADisableMinimumFrameDurationOnPhone` is
true, and that exception was uncaught, so the process quit. Before that,
`IosSecureSettingsStore` built the Keychain query as a Kotlin `Map` and
cast it to `CFDictionaryRef`. On Kotlin/Native that cast throws
`ClassCastException` (`HashMap` to `CPointer`). The plist key is now true.
The query is built with `CFDictionaryCreate`.

Build [6b2303121877e7c1ad872f23](https://codemagic.io/app/6b225bc9f80636c8af9b1948/build/6b2303121877e7c1ad872f23)
on `5f86b9a4` kept all six screens in front:
`chat:r1a1 menu:r1a1 settings:r1a1 statistics:r1a1 image:r1a1 about:r1a1`,
each 1206×2622, mean absolute difference from the home screen about 79–86.
The unsigned Keychain read returned -34018 and was logged, not thrown.
The device ipa step then exited 141 because `unzip -l | head` tripped
`pipefail` after the archive listing grew. The listing now runs with
`pipefail` off, and the step still requires a non-empty `.ipa`. The PNGs
were not copied into this repo, so no screen is marked done from a
side-by-side comparison.

The owner compared those shots with current LastChat light and dark
references. The iOS host was letterboxed by a root safe-area inset, and
every shot had the system "Open in LastChat?" dialog because the capture
script also called `simctl openurl`. The script now launches with
`--screen=` only. Chat, the drawer, image generation, and settings follow
the current LastChat structure: floating chat chrome, a flat drawer
header, "Image Generation", and the renamed settings groups. Rows that
are Android-only (Android integration, web server, workspaces) are not on
the iOS settings home. Screens stay partial until a new simulator run is
compared side by side.

The GitHub Actions capture launches with `--screen=<name>` only (no
`simctl openurl`), for light and dark, and waits until the app writes
`screenshot-ready` and the pid is still alive. It fails the job when a PNG
still matches the home screen captured after a settle launch. The unsigned
device archive is `Payload/LastChatIOS.app` inside
`LastChat-ios-unsigned.ipa`, built with `CODE_SIGNING_ALLOWED=NO`. No
screen is marked done until those artifacts are compared side by side.
The iOS capture also launches `assistants-swipe`, `display`, `display-on`,
`provider-detail`, and `attachments-full`. Those shots are not compared yet.
`provider-detail` seeds generic OpenCode Go models so the shared catalog
icons can be checked. Android `ModelCard` and the iOS provider rows both
call `LastChatModelCardChrome` from `ui-core` commonMain. Android still
supplies its Coil `ModelIcon` and tag composables. The rest of each
settings page is still its own file.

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

1. Download `ios-parity-screenshots` from the GitHub Actions run, compare
   the light and dark `ios-*.png` files with `android-*.png`, and only then
   mark a row done.
2. Link the `LiteRTLM` Swift package only after a Mac can compile it.
3. Keep the PRoot workspace terminal as not possible on iOS.
