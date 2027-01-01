package me.rerere.rikkahub.data.sync

import me.rerere.ai.core.MessageRole
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.DisplaySetting
import me.rerere.rikkahub.data.datastore.FontConfig
import me.rerere.rikkahub.data.datastore.FontSettings
import me.rerere.rikkahub.data.datastore.FontSource
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.AdditionalContext
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.data.model.Lorebook
import me.rerere.rikkahub.data.model.LorebookEntry
import me.rerere.rikkahub.data.model.Mode
import me.rerere.rikkahub.data.model.ModeAttachment
import me.rerere.rikkahub.data.model.ModeAttachmentType
import me.rerere.rikkahub.data.model.Skill
import me.rerere.tts.provider.TTSProviderSetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.io.File
import java.nio.file.Files

class OwnedFileUrlRebaseTest {

    private inline fun withFakeFilesDir(
        relativeSubdir: String = "lastchat.rikkafork.cocolal.dev/files",
        block: (filesDir: File) -> Unit,
    ) {
        val tempRoot = Files.createTempDirectory("owned-url-rebase-").toFile()
        try {
            val filesDir = File(tempRoot, relativeSubdir).apply { mkdirs() }
            block(filesDir)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun rebasesStableAvatarFileUrlToDevFilesDir() = withFakeFilesDir { devFilesDir ->
        val stableUrl = "file:///data/user/0/lastchat.rikkafork.cocolal/files/avatars/avatar_1.png"

        val rebased = rebaseOwnedFileUrl(stableUrl, devFilesDir)

        assertEquals(
            toFileUriString(File(devFilesDir, "avatars/avatar_1.png")),
            rebased,
        )
    }

    @Test
    fun rebasesAllManagedDirsAndNestedSubpaths() = withFakeFilesDir { devFilesDir ->
        for (dir in BackupArchiveFormat.MANAGED_FILE_DIRS) {
            val input = "file:///data/user/0/lastchat.rikkafork.cocolal/files/$dir/sub/item_1.bin"
            val expected = toFileUriString(File(devFilesDir, "$dir/sub/item_1.bin"))
            assertEquals("Failed to rebase managed dir $dir", expected, rebaseOwnedFileUrl(input, devFilesDir))
        }
    }

    @Test
    fun rebasesWorkspacePathContainingNestedFilesSegment() = withFakeFilesDir { devFilesDir ->
        val input = "file:///data/user/0/lastchat.rikkafork.cocolal/files/workspaces/ws-1/files/avatars/plot.png"

        val rebased = rebaseOwnedFileUrl(input, devFilesDir)

        assertEquals(
            toFileUriString(File(devFilesDir, "workspaces/ws-1/files/avatars/plot.png")),
            rebased,
        )
    }

    @Test
    fun preservesPercentEncodedAndSpecialCharactersInFilenames() = withFakeFilesDir { devFilesDir ->
        val encodedInput =
            "file:///data/user/0/lastchat.rikkafork.cocolal/files/avatars/my%20avatar%20%231.png"
        val rawSpaceInput =
            "file:///data/user/0/lastchat.rikkafork.cocolal/files/avatars/my avatar 2.png"

        assertEquals(
            toFileUriString(File(devFilesDir, "avatars/my avatar #1.png")),
            rebaseOwnedFileUrl(encodedInput, devFilesDir),
        )
        assertEquals(
            toFileUriString(File(devFilesDir, "avatars/my avatar 2.png")),
            rebaseOwnedFileUrl(rawSpaceInput, devFilesDir),
        )
    }

    @Test
    fun rebasesLegacyFileProviderContentUrlsForFilesDir() = withFakeFilesDir { devFilesDir ->
        val plain = "content://lastchat.rikkafork.cocolal.fileprovider/upload/avatars/avatar_1.png"
        val encodedSlash =
            "content://lastchat.rikkafork.cocolal.fileprovider/upload/lorebook_attachments%2Fnote%201.pdf"

        assertEquals(
            toFileUriString(File(devFilesDir, "avatars/avatar_1.png")),
            rebaseOwnedFileUrl(plain, devFilesDir),
        )
        assertEquals(
            toFileUriString(File(devFilesDir, "lorebook_attachments/note 1.pdf")),
            rebaseOwnedFileUrl(encodedSlash, devFilesDir),
        )
    }

    @Test
    fun leavesExternalCurrentAndUnmanagedUrlsUntouched() = withFakeFilesDir { devFilesDir ->
        val alreadyCurrent = toFileUriString(File(devFilesDir, "avatars/avatar_1.png"))
        val unchangedCases = listOf(
            "",
            "https://example.com/files/avatars/avatar_1.png",
            "http://example.com/avatar.png",
            "data:image/png;base64,iVBORw0KGgo=",
            "lobehub:openai",
            "icons/openai.svg",
            "content://com.android.providers.media.documents/document/image%3A42",
            "content://lastchat.rikkafork.cocolal.fileprovider/cache/avatars/temp.png",
            "content://lastchat.rikkafork.cocolal.fileprovider/external_files/avatars/ext.png",
            "content://lastchat.rikkafork.cocolal.fileprovider/upload/unmanaged/file.png",
            alreadyCurrent,
            "file:///storage/emulated/0/Download/avatar_1.png",
            "file:///data/user/0/lastchat.rikkafork.cocolal/cache/avatars/avatar_1.png",
            "file:///data/user/0/lastchat.rikkafork.cocolal/files/unmanaged_dir/avatar_1.png",
            "file:///data/user/0/lastchat.rikkafork.cocolal/files/avatars/",
            "file:///data/user/0/lastchat.rikkafork.cocolal/files/avatars/../../shared_prefs/secret.xml",
            "file://remote-host/data/user/0/lastchat.rikkafork.cocolal/files/avatars/avatar_1.png",
            "content://lastchat.rikkafork.cocolal.fileprovider/upload/avatars/..%2F..%2Fsecret.xml",
        )

        for (url in unchangedCases) {
            assertEquals("URL should remain unchanged: $url", url, rebaseOwnedFileUrl(url, devFilesDir))
        }
    }

    @Test
    fun rebasesRawManagedFilePathsForCustomFonts() = withFakeFilesDir { devFilesDir ->
        val stableFont = "/data/user/0/lastchat.rikkafork.cocolal/files/custom_fonts/123_Inter.ttf"
        val currentFont = File(devFilesDir, "custom_fonts/123_Inter.ttf").path
        val externalFont = "/system/fonts/Roboto-Regular.ttf"

        assertEquals(currentFont, rebaseOwnedFilePath(stableFont, devFilesDir))
        assertEquals(currentFont, rebaseOwnedFilePath(currentFont, devFilesDir))
        assertEquals(externalFont, rebaseOwnedFilePath(externalFont, devFilesDir))
    }

    @Test
    fun settingsRebaseUpdatesAllOwnedFileFieldsAndPreservesOthers() = withFakeFilesDir { devFilesDir ->
        val oldPrefix = "file:///data/user/0/lastchat.rikkafork.cocolal/files"
        val animatedAvatar = Avatar.Animated.defaultGenerical()
        val remoteAvatar = Avatar.Image("https://cdn.example.com/avatar.png")

        val settings = Settings(
            displaySetting = DisplaySetting(
                userAvatar = Avatar.Image("$oldPrefix/avatars/user.png"),
                fontSettings = FontSettings(
                    headerFont = FontConfig(
                        fontSource = FontSource.Custom,
                        customFontPath = "/data/user/0/lastchat.rikkafork.cocolal/files/custom_fonts/header.ttf",
                    ),
                    contentFont = FontConfig(
                        fontSource = FontSource.Custom,
                        customFontPath = "/data/user/0/lastchat.rikkafork.cocolal/files/custom_fonts/content.ttf",
                    ),
                    codeFont = FontConfig(
                        fontSource = FontSource.Custom,
                        customFontPath = "/data/user/0/lastchat.rikkafork.cocolal/files/custom_fonts/code.ttf",
                    ),
                ),
            ),
            assistants = listOf(
                Assistant(
                    name = "Alice",
                    avatar = Avatar.Image("$oldPrefix/avatars/alice.png"),
                    background = "$oldPrefix/assistant_backgrounds/bg.jpg",
                    presetMessages = listOf(
                        UIMessage(
                            role = MessageRole.USER,
                            parts = listOf(
                                UIMessagePart.Text("hi"),
                                UIMessagePart.Image("$oldPrefix/upload/preset.png"),
                                UIMessagePart.Document(
                                    url = "content://lastchat.rikkafork.cocolal.fileprovider/upload/chat_files/spec.pdf",
                                    fileName = "spec.pdf",
                                ),
                            ),
                        ),
                    ),
                ),
                Assistant(
                    name = "Generical",
                    avatar = animatedAvatar,
                    background = "https://example.com/bg.jpg",
                ),
                Assistant(
                    name = "Remote",
                    avatar = remoteAvatar,
                ),
            ),
            lorebooks = listOf(
                Lorebook(
                    name = "World",
                    cover = Avatar.Image("$oldPrefix/lorebook_covers/world.png"),
                    entries = listOf(
                        LorebookEntry(
                            name = "Map",
                            attachments = listOf(
                                ModeAttachment(
                                    url = "$oldPrefix/lorebook_attachments/map.png",
                                    type = ModeAttachmentType.IMAGE,
                                ),
                                ModeAttachment(
                                    url = "https://example.com/external.png",
                                    type = ModeAttachmentType.IMAGE,
                                ),
                            ),
                            imageContent = "$oldPrefix/lorebook_attachments/legacy.png",
                        ),
                    ),
                ),
            ),
            modes = listOf(
                Mode(
                    name = "LegacyMode",
                    attachments = listOf(
                        ModeAttachment(
                            url = "$oldPrefix/upload/mode_doc.txt",
                            type = ModeAttachmentType.DOCUMENT,
                        ),
                    ),
                ),
            ),
            skills = listOf(
                Skill(
                    name = "skill-a",
                    attachments = listOf(
                        ModeAttachment(
                            url = "$oldPrefix/skills/skill-a/ref.png",
                            type = ModeAttachmentType.IMAGE,
                        ),
                    ),
                ),
            ),
            additionalContexts = listOf(
                AdditionalContext(
                    name = "ctx",
                    attachments = listOf(
                        ModeAttachment(
                            url = "$oldPrefix/upload/ctx_note.pdf",
                            type = ModeAttachmentType.DOCUMENT,
                        ),
                    ),
                ),
            ),
            providers = listOf(
                ProviderSetting.OpenAI(
                    name = "Custom OpenAI",
                    customIconUri = "$oldPrefix/custom_icons/provider.png",
                    models = listOf(
                        Model(
                            modelId = "gpt-4o",
                            displayName = "GPT-4o",
                            customIconUri = "$oldPrefix/custom_icons/model.png",
                            iconUrl = "icons/openai.svg",
                        ),
                    ),
                ),
            ),
            ttsProviders = listOf(
                TTSProviderSetting.OpenAI(
                    name = "Custom TTS",
                    customIconUri = "$oldPrefix/custom_icons/tts.png",
                ),
            ),
        )

        val rebased = settings.rebaseOwnedFileUrls(devFilesDir)

        assertEquals(
            Avatar.Image(toFileUriString(File(devFilesDir, "avatars/user.png"))),
            rebased.displaySetting.userAvatar,
        )
        assertEquals(
            File(devFilesDir, "custom_fonts/header.ttf").path,
            rebased.displaySetting.fontSettings.headerFont.customFontPath,
        )
        assertEquals(
            File(devFilesDir, "custom_fonts/content.ttf").path,
            rebased.displaySetting.fontSettings.contentFont.customFontPath,
        )
        assertEquals(
            File(devFilesDir, "custom_fonts/code.ttf").path,
            rebased.displaySetting.fontSettings.codeFont.customFontPath,
        )

        assertEquals(
            Avatar.Image(toFileUriString(File(devFilesDir, "avatars/alice.png"))),
            rebased.assistants[0].avatar,
        )
        assertEquals(
            toFileUriString(File(devFilesDir, "assistant_backgrounds/bg.jpg")),
            rebased.assistants[0].background,
        )
        val presetParts = rebased.assistants[0].presetMessages[0].parts
        assertEquals(
            toFileUriString(File(devFilesDir, "upload/preset.png")),
            (presetParts[1] as UIMessagePart.Image).url,
        )
        assertEquals(
            toFileUriString(File(devFilesDir, "chat_files/spec.pdf")),
            (presetParts[2] as UIMessagePart.Document).url,
        )
        assertEquals(animatedAvatar, rebased.assistants[1].avatar)
        assertEquals("https://example.com/bg.jpg", rebased.assistants[1].background)
        assertEquals(remoteAvatar, rebased.assistants[2].avatar)

        assertEquals(
            Avatar.Image(toFileUriString(File(devFilesDir, "lorebook_covers/world.png"))),
            rebased.lorebooks[0].cover,
        )
        assertEquals(
            toFileUriString(File(devFilesDir, "lorebook_attachments/map.png")),
            rebased.lorebooks[0].entries[0].attachments[0].url,
        )
        assertEquals(
            "https://example.com/external.png",
            rebased.lorebooks[0].entries[0].attachments[1].url,
        )
        assertEquals(
            toFileUriString(File(devFilesDir, "lorebook_attachments/legacy.png")),
            rebased.lorebooks[0].entries[0].imageContent,
        )

        assertEquals(
            toFileUriString(File(devFilesDir, "upload/mode_doc.txt")),
            rebased.modes[0].attachments[0].url,
        )
        assertEquals(
            toFileUriString(File(devFilesDir, "skills/skill-a/ref.png")),
            rebased.skills[0].attachments[0].url,
        )
        assertEquals(
            toFileUriString(File(devFilesDir, "upload/ctx_note.pdf")),
            rebased.additionalContexts[0].attachments[0].url,
        )
        assertEquals(
            toFileUriString(File(devFilesDir, "custom_icons/provider.png")),
            rebased.providers[0].customIconUri,
        )
        assertEquals(
            toFileUriString(File(devFilesDir, "custom_icons/model.png")),
            rebased.providers[0].models[0].customIconUri,
        )
        assertEquals("icons/openai.svg", rebased.providers[0].models[0].iconUrl)
        assertEquals(
            toFileUriString(File(devFilesDir, "custom_icons/tts.png")),
            rebased.ttsProviders[0].customIconUri,
        )

        // Running a second time is an exact no-op (returns same Settings instance).
        assertSame(rebased, rebased.rebaseOwnedFileUrls(devFilesDir))
    }
}
