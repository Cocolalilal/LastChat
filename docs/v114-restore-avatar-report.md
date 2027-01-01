# v114 — Backup Restore Owned-File URL Rebase Report

## Confirmed Root Cause

When LastChat imports an avatar, assistant background, lorebook cover/attachment, custom icon, or custom font, it persists an **absolute** path or `file://` URI pointing inside the creating package's private `context.filesDir`:

- `app/src/main/java/me/rerere/rikkahub/utils/OwnedFileStorage.kt:23-40` (`Context.importOwnedFile`): copies media into `filesDir.resolve(directory.folderName)` (`avatars`, `assistant_backgrounds`, `lorebook_covers`, `lorebook_attachments`) and returns `targetFile.toUri()`, e.g. `file:///data/user/0/lastchat.rikkafork.cocolal/files/avatars/avatar_1789408928660.png`.
- `app/src/main/java/me/rerere/rikkahub/utils/AssistantExportImport.kt:196, 1182`: sets `Avatar.Image(url = Uri.fromFile(file).toString())` inside `context.filesDir`.
- `app/src/main/java/me/rerere/rikkahub/utils/ImageUtils.kt:211-235` (`copyImageToInternalStorage`): saves custom provider/model icons to `File(context.filesDir, "custom_icons")` and returns `Uri.fromFile(destFile)`.
- `app/src/main/java/me/rerere/rikkahub/utils/FontFileManager.kt:25, 65, 199`: saves custom fonts to `context.filesDir.resolve("custom_fonts")` and persists `destFile.absolutePath` (consumed via `java.io.File(path)` in `app/src/main/java/me/rerere/rikkahub/ui/theme/Type.kt:276-278`).

During backup and restore:

- `app/src/main/java/me/rerere/rikkahub/data/sync/WebdavSync.kt:219-286` (`prepareBackupFile`): writes `Settings` to `settings.json` verbatim with those absolute URIs/paths and packs files from `BackupArchiveFormat.MANAGED_FILE_DIRS` under relative archive paths (`avatars/...`, `assistant_backgrounds/...`, etc.).
- `app/src/main/java/me/rerere/rikkahub/data/sync/WebdavSync.kt:471-522` (`restoreFromBackupFile`): decodes `settings.json`, calls `parsedSettings.sanitize()` (`PreferencesModels.kt:823-888`), saves `cleanedSettings` to `SettingsStore`, and extracts the archived managed directories into the **current** app's `context.filesDir` via `restoreManagedFileDirectories(...)` (`WebdavSync.kt:517-522`).

Neither `restoreFromBackupFile` nor `Settings.sanitize()` rewrote the stored absolute URIs/paths to match the restoring app's `context.filesDir`. Restoring a backup across different package IDs (e.g., stable `lastchat.rikkafork.cocolal` ↔ dev `lastchat.rikkafork.cocolal.dev`, configured in `app/build.gradle.kts:88, 109`) or across Android user profiles (`/data/user/0/...` ↔ `/data/user/10/...`) left every `Avatar.Image.url` (and other owned-file references) pointing at the source package's private directory, which Android's app sandbox prevents the restoring app from reading. Coil fails to load those URIs (rendering blank avatar circles), while procedural `Avatar.Animated` avatars (which do not reference a file) survive.

## Fix Implementation

Added pure, JVM-testable rebasing helpers in `app/src/main/java/me/rerere/rikkahub/data/sync/OwnedFileUrlRebase.kt` and wired them into `WebdavSync.restoreFromBackupFile` right before `settingsStore.update(...)` (`app/src/main/java/me/rerere/rikkahub/data/sync/WebdavSync.kt:501-508`):

1. **`rebaseOwnedFileUrl(url: String, filesDir: File): String`**:
   - **`file://` URIs** (empty/local authority only; supports percent-encoded paths and legacy unencoded spaces): scans from the left for `/files/<managedDir>/<rest>` where `<managedDir>` is in `BackupArchiveFormat.MANAGED_FILE_DIRS` (`upload`, `avatars`, `assistant_backgrounds`, `custom_icons`, `custom_fonts`, `images`, `chat_files`, `lorebook_covers`, `lorebook_attachments`, `skills`, `tool_outputs`, `workspaces`). Left-to-right scanning preserves workspace paths containing inner `/files/` segments (e.g., `workspaces/<id>/files/...`).
   - **`content://<pkg>.fileprovider/upload/<managedDir>/<rest>` URIs**: matches `<files-path name="upload" path="." />` in `app/src/main/res/xml/file_paths.xml:9-11` (and `ContextUtil.kt:229-258`), decodes `%2F`-encoded relative paths, and rewrites managed-dir targets to `file://<filesDir>/<managedDir>/<rest>`.
   - **Safety & no-op guarantees**: rejects `.` / `..` path segments and verifies canonical containment strictly inside `File(filesDir, managedDir)`. Leaves `http(s)://`, `data:`, `lobehub:`, catalog `icons/...`, non-fileprovider `content://`, fileprovider `cache`/`external_files`, paths outside `/files/<managedDir>/`, and URLs already targeting `filesDir` untouched.
2. **`rebaseOwnedFilePath(path: String, filesDir: File): String`**:
   - Rebases raw absolute filesystem paths under `/files/<managedDir>/<rest>` to `File(filesDir, "$managedDir/$rest").path` (preserving raw path format required by `FontConfig.customFontPath` and `java.io.File(path)`).
3. **`Settings.rebaseOwnedFileUrls(filesDir: File): Settings`**:
   - Explicitly and losslessly rebases all owned-file references in `Settings` (returning the original `Settings` instance unchanged when no field changes):
     - `displaySetting.userAvatar` (`Avatar.Image.url`)
     - `displaySetting.fontSettings.{headerFont, contentFont, codeFont}.customFontPath`
     - `assistants[].avatar` (`Avatar.Image.url`), `assistants[].background`, and `assistants[].presetMessages[].parts[]` (`Image`/`Video`/`Audio`/`Document` URLs)
     - `lorebooks[].cover` (`Avatar.Image.url`), `lorebooks[].entries[].attachments[].url`, and legacy `lorebooks[].entries[].imageContent`
     - `modes[].attachments[].url`, `skills[].attachments[].url`, `additionalContexts[].attachments[].url`
     - `providers[].customIconUri`, `providers[].models[].{customIconUri, iconUrl, providerOverwrite}`
     - `ttsProviders[].customIconUri`

## Note on Database-Stored Owned Paths (Out of Scope / Follow-up)

Checked Room entities during investigation and deliberately left the database untouched to avoid a risky restore-time DB migration:

- `GenMediaEntity.path` (`ImgGenVM.kt:297`, `AndroidLocalToolPlatform.kt:224`): already stores a relative path (`"images/<filename>"`), so it is portable across builds.
- `ChatAttachmentEntity.filePath` (`ChatAttachmentRepository.kt:606, 667, 711, 854`): stores an absolute raw filesystem path (`file.absolutePath` inside `files/upload/...`).
- `ConversationEntity.nodes`: stores serialized `UIMessagePart.{Image,Video,Audio,Document}.url` values (`file:///data/user/0/<pkg>/files/upload/...`, `images/...`, `chat_files/...`) and generated-image markdown links (`AndroidLocalToolPlatform.kt:230`).

Cross-package restores of in-chat attachments/images in SQLite should be handled in a dedicated follow-up with full DB migration/test coverage.

## Files Changed

- `app/src/main/java/me/rerere/rikkahub/data/sync/OwnedFileUrlRebase.kt` (new)
- `app/src/main/java/me/rerere/rikkahub/data/sync/WebdavSync.kt` (modified — calls `cleanedSettings.rebaseOwnedFileUrls(context.filesDir)` in `restoreFromBackupFile` before `settingsStore.update`)
- `app/src/test/java/me/rerere/rikkahub/data/sync/OwnedFileUrlRebaseTest.kt` (new)
- `docs/v114-restore-avatar-report.md` (new)

## Test Results

Command (variant task is `:app:testDevDebugUnitTest` because `:app:testDebugUnitTest` is ambiguous across `dev`/`stable` flavors):

```bash
cd ~/.hermes/profiles/clara/workspace/lastchat-grok && \
  JAVA_HOME=~/.hermes/profiles/clara/cache/scratch/lct/amazon-corretto-17.jdk/Contents/Home \
  ANDROID_HOME=~/.hermes/profiles/clara/cache/scratch/ag-sdk \
  ./gradlew :app:testDevDebugUnitTest --offline -x :app:buildWebUi \
  --tests '*OwnedFileUrl*' --tests '*BackupArchiveFormatTest*' --tests '*ManagedFileRestoreTest*' \
  --console=plain
```

Result: **BUILD SUCCESSFUL** (17 tests run, 0 failed, 0 skipped):
- `me.rerere.rikkahub.data.sync.OwnedFileUrlRebaseTest`: **8 / 8 passed**
  - `rebasesStableAvatarFileUrlToDevFilesDir`
  - `rebasesAllManagedDirsAndNestedSubpaths`
  - `rebasesWorkspacePathContainingNestedFilesSegment`
  - `preservesPercentEncodedAndSpecialCharactersInFilenames`
  - `rebasesLegacyFileProviderContentUrlsForFilesDir`
  - `leavesExternalCurrentAndUnmanagedUrlsUntouched`
  - `rebasesRawManagedFilePathsForCustomFonts`
  - `settingsRebaseUpdatesAllOwnedFileFieldsAndPreservesOthers`
- `me.rerere.rikkahub.data.sync.BackupArchiveFormatTest`: **4 / 4 passed**
- `me.rerere.rikkahub.data.sync.ManagedFileRestoreTest`: **5 / 5 passed**
