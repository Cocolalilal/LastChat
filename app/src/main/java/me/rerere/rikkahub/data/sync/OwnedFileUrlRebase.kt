package me.rerere.rikkahub.data.sync

import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.common.http.urlDecode
import me.rerere.rikkahub.data.datastore.FontConfig
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.data.model.ModeAttachment
import me.rerere.tts.provider.TTSProviderSetting
import java.io.File
import java.net.URI

private val MANAGED_FILE_DIR_SET: Set<String> = BackupArchiveFormat.MANAGED_FILE_DIRS.toSet()

/**
 * Rebases an app-owned `file://` or `<pkg>.fileprovider` `content://` URL onto [filesDir]
 * when its path targets one of [BackupArchiveFormat.MANAGED_FILE_DIRS].
 *
 * External URLs (`http(s)://`, unrelated `content://`, `data:`, catalog/LobeHub identifiers),
 * paths outside `/files/<managedDir>/`, traversal attempts, and URLs already pointing at
 * [filesDir] are returned unchanged.
 */
internal fun rebaseOwnedFileUrl(url: String, filesDir: File): String {
    if (url.isBlank()) return url

    return when {
        url.startsWith("file:", ignoreCase = true) -> rebaseFileSchemeUrl(url, filesDir)
        url.startsWith("content:", ignoreCase = true) -> rebaseFileProviderContentUrl(url, filesDir)
        else -> url
    }
}

/**
 * Rebases a raw absolute filesystem path (such as [FontConfig.customFontPath]) onto [filesDir]
 * when it targets one of [BackupArchiveFormat.MANAGED_FILE_DIRS].
 */
internal fun rebaseOwnedFilePath(path: String, filesDir: File): String {
    if (path.isBlank() || !path.startsWith("/")) return path

    val (managedDir, relativePath) = extractManagedDirAndRelativePath(path) ?: return path
    val targetFile = resolveManagedTargetFile(filesDir, managedDir, relativePath) ?: return path
    if (isSameCanonicalFile(File(path), targetFile)) return path
    return targetFile.path
}

private fun rebaseOwnedFileUrlOrPath(value: String, filesDir: File): String {
    return when {
        value.startsWith("file:", ignoreCase = true) ||
            value.startsWith("content:", ignoreCase = true) -> rebaseOwnedFileUrl(value, filesDir)
        value.startsWith("/") -> rebaseOwnedFilePath(value, filesDir)
        else -> value
    }
}

private fun rebaseFileSchemeUrl(url: String, filesDir: File): String {
    val decodedPath = extractDecodedLocalFilePath(url) ?: return url
    val (managedDir, relativePath) = extractManagedDirAndRelativePath(decodedPath) ?: return url
    val targetFile = resolveManagedTargetFile(filesDir, managedDir, relativePath) ?: return url
    if (isSameCanonicalFile(File(decodedPath), targetFile)) return url
    return toFileUriString(targetFile)
}

private fun rebaseFileProviderContentUrl(url: String, filesDir: File): String {
    val uri = runCatching { URI(url) }.getOrNull() ?: return url
    if (!uri.scheme.equals("content", ignoreCase = true)) return url
    val authority = uri.authority?.takeIf { it.isNotBlank() } ?: return url
    if (!authority.endsWith(".fileprovider", ignoreCase = true)) return url

    val rawPath = uri.rawPath?.takeIf { it.isNotBlank() } ?: return url
    val normalizedPath = rawPath.removePrefix("/")
    val rootSeparator = normalizedPath.indexOf('/')
    if (rootSeparator <= 0) return url

    // Per res/xml/file_paths.xml, `<files-path name="upload" path="." />` maps to context.filesDir.
    val rootName = normalizedPath.substring(0, rootSeparator)
    if (rootName != "upload") return url

    val decodedRelative = normalizedPath
        .substring(rootSeparator + 1)
        .urlDecode(plusAsSpace = false)
        .replace('\\', '/')
        .trimStart('/')
    val dirSeparator = decodedRelative.indexOf('/')
    if (dirSeparator <= 0) return url

    val managedDir = decodedRelative.substring(0, dirSeparator)
    val rest = decodedRelative.substring(dirSeparator + 1)
    if (managedDir !in MANAGED_FILE_DIR_SET || rest.isBlank()) return url

    val targetFile = resolveManagedTargetFile(filesDir, managedDir, rest) ?: return url
    return toFileUriString(targetFile)
}

private fun extractDecodedLocalFilePath(url: String): String? {
    val parsed = runCatching { URI(url) }.getOrNull()
    if (parsed != null) {
        if (!parsed.scheme.equals("file", ignoreCase = true)) return null
        if (!parsed.authority.isNullOrEmpty()) return null
        return parsed.path?.takeIf { it.startsWith("/") }
    }

    // Fallback for legacy unencoded file:// strings (e.g. raw spaces in filename).
    val rawPath = when {
        url.startsWith("file:///", ignoreCase = true) -> url.substring("file://".length)
        url.startsWith("file:/", ignoreCase = true) && !url.startsWith("file://", ignoreCase = true) ->
            url.substring("file:".length)
        else -> return null
    }
    return rawPath.urlDecode(plusAsSpace = false).takeIf { it.startsWith("/") }
}

private fun extractManagedDirAndRelativePath(decodedPath: String): Pair<String, String>? {
    val normalized = decodedPath.replace('\\', '/')
    if (!normalized.startsWith("/")) return null
    val marker = "/files/"
    var searchFrom = 0
    while (true) {
        val markerIndex = normalized.indexOf(marker, startIndex = searchFrom)
        if (markerIndex < 0) return null
        val afterFiles = markerIndex + marker.length
        val nextSlash = normalized.indexOf('/', startIndex = afterFiles)
        if (nextSlash > afterFiles) {
            val candidateDir = normalized.substring(afterFiles, nextSlash)
            val rest = normalized.substring(nextSlash + 1)
            if (candidateDir in MANAGED_FILE_DIR_SET && rest.isNotBlank()) {
                return candidateDir to rest
            }
        }
        searchFrom = markerIndex + 1
    }
}

private fun resolveManagedTargetFile(
    filesDir: File,
    managedDir: String,
    relativePath: String,
): File? {
    val normalizedRelative = relativePath.replace('\\', '/').trimStart('/')
    if (normalizedRelative.isBlank()) return null
    val segments = normalizedRelative.split('/').filter { it.isNotEmpty() }
    if (segments.isEmpty() || segments.any { it == "." || it == ".." }) {
        return null
    }
    val managedRoot = File(filesDir, managedDir)
    val target = segments.fold(managedRoot) { acc, segment -> File(acc, segment) }
    val canonicalRoot = runCatching { managedRoot.canonicalFile }.getOrNull() ?: return null
    val canonicalTarget = runCatching { target.canonicalFile }.getOrNull() ?: return null
    if (!canonicalTarget.path.startsWith(canonicalRoot.path + File.separator)) {
        return null
    }
    return target
}

private fun isSameCanonicalFile(first: File, second: File): Boolean {
    val firstCanonical = runCatching { first.canonicalFile }.getOrNull() ?: return false
    val secondCanonical = runCatching { second.canonicalFile }.getOrNull() ?: return false
    return firstCanonical == secondCanonical
}

internal fun toFileUriString(file: File): String {
    val rawPath = file.absolutePath.replace('\\', '/')
    val absolutePath = if (rawPath.startsWith("/")) rawPath else "/$rawPath"
    return URI("file", "", absolutePath, null, null).toASCIIString()
}

/**
 * Rebases all app-owned file URLs and paths inside [Settings] onto [filesDir].
 * Pure and JVM-testable; returns the original instance unchanged when no field changes.
 */
internal fun Settings.rebaseOwnedFileUrls(filesDir: File): Settings {
    val rebasedDisplaySetting = displaySetting.let { ds ->
        val newUserAvatar = ds.userAvatar.rebaseOwnedFileUrls(filesDir)
        val newFontSettings = ds.fontSettings.let { fs ->
            val newHeader = fs.headerFont.rebaseOwnedFilePaths(filesDir)
            val newContent = fs.contentFont.rebaseOwnedFilePaths(filesDir)
            val newCode = fs.codeFont.rebaseOwnedFilePaths(filesDir)
            if (newHeader == fs.headerFont && newContent == fs.contentFont && newCode == fs.codeFont) {
                fs
            } else {
                fs.copy(headerFont = newHeader, contentFont = newContent, codeFont = newCode)
            }
        }
        if (newUserAvatar == ds.userAvatar && newFontSettings == ds.fontSettings) {
            ds
        } else {
            ds.copy(userAvatar = newUserAvatar, fontSettings = newFontSettings)
        }
    }

    val rebasedAssistants = assistants.map { assistant ->
        val newAvatar = assistant.avatar.rebaseOwnedFileUrls(filesDir)
        val newBackground = assistant.background?.let { rebaseOwnedFileUrl(it, filesDir) }
        val newPresetMessages = assistant.presetMessages.map { it.rebaseOwnedFileUrls(filesDir) }
        if (newAvatar == assistant.avatar &&
            newBackground == assistant.background &&
            newPresetMessages == assistant.presetMessages
        ) {
            assistant
        } else {
            assistant.copy(
                avatar = newAvatar,
                background = newBackground,
                presetMessages = newPresetMessages,
            )
        }
    }

    val rebasedLorebooks = lorebooks.map { lorebook ->
        val newCover = lorebook.cover?.rebaseOwnedFileUrls(filesDir)
        val newEntries = lorebook.entries.map { entry ->
            val newAttachments = entry.attachments.rebaseOwnedFileUrls(filesDir)
            val newImageContent = entry.imageContent?.let { rebaseOwnedFileUrlOrPath(it, filesDir) }
            if (newAttachments == entry.attachments && newImageContent == entry.imageContent) {
                entry
            } else {
                entry.copy(attachments = newAttachments, imageContent = newImageContent)
            }
        }
        if (newCover == lorebook.cover && newEntries == lorebook.entries) {
            lorebook
        } else {
            lorebook.copy(cover = newCover, entries = newEntries)
        }
    }

    val rebasedModes = modes.map { mode ->
        val newAttachments = mode.attachments.rebaseOwnedFileUrls(filesDir)
        if (newAttachments == mode.attachments) mode else mode.copy(attachments = newAttachments)
    }

    val rebasedSkills = skills.map { skill ->
        val newAttachments = skill.attachments.rebaseOwnedFileUrls(filesDir)
        if (newAttachments == skill.attachments) skill else skill.copy(attachments = newAttachments)
    }

    val rebasedAdditionalContexts = additionalContexts.map { ctx ->
        val newAttachments = ctx.attachments.rebaseOwnedFileUrls(filesDir)
        if (newAttachments == ctx.attachments) ctx else ctx.copy(attachments = newAttachments)
    }

    val rebasedProviders = providers.map { it.rebaseOwnedFileUrls(filesDir) }

    val rebasedTtsProviders = ttsProviders.map { it.rebaseOwnedFileUrls(filesDir) }

    if (rebasedDisplaySetting == displaySetting &&
        rebasedAssistants == assistants &&
        rebasedLorebooks == lorebooks &&
        rebasedModes == modes &&
        rebasedSkills == skills &&
        rebasedAdditionalContexts == additionalContexts &&
        rebasedProviders == providers &&
        rebasedTtsProviders == ttsProviders
    ) {
        return this
    }

    return copy(
        displaySetting = rebasedDisplaySetting,
        assistants = rebasedAssistants,
        lorebooks = rebasedLorebooks,
        modes = rebasedModes,
        skills = rebasedSkills,
        additionalContexts = rebasedAdditionalContexts,
        providers = rebasedProviders,
        ttsProviders = rebasedTtsProviders,
    )
}

private fun Avatar.rebaseOwnedFileUrls(filesDir: File): Avatar = when (this) {
    is Avatar.Image -> {
        val rebased = rebaseOwnedFileUrl(url, filesDir)
        if (rebased == url) this else copy(url = rebased)
    }
    else -> this
}

private fun FontConfig.rebaseOwnedFilePaths(filesDir: File): FontConfig {
    val current = customFontPath ?: return this
    val rebased = rebaseOwnedFilePath(current, filesDir)
    return if (rebased == current) this else copy(customFontPath = rebased)
}

private fun List<ModeAttachment>.rebaseOwnedFileUrls(filesDir: File): List<ModeAttachment> {
    if (isEmpty()) return this
    var changed = false
    val result = map { attachment ->
        val rebased = rebaseOwnedFileUrl(attachment.url, filesDir)
        if (rebased == attachment.url) {
            attachment
        } else {
            changed = true
            attachment.copy(url = rebased)
        }
    }
    return if (changed) result else this
}

private fun UIMessage.rebaseOwnedFileUrls(filesDir: File): UIMessage {
    if (parts.isEmpty()) return this
    var changed = false
    val rebasedParts = parts.map { part ->
        val rebased = when (part) {
            is UIMessagePart.Image -> {
                val url = rebaseOwnedFileUrl(part.url, filesDir)
                if (url == part.url) part else part.copy(url = url)
            }
            is UIMessagePart.Video -> {
                val url = rebaseOwnedFileUrl(part.url, filesDir)
                if (url == part.url) part else part.copy(url = url)
            }
            is UIMessagePart.Audio -> {
                val url = rebaseOwnedFileUrl(part.url, filesDir)
                if (url == part.url) part else part.copy(url = url)
            }
            is UIMessagePart.Document -> {
                val url = rebaseOwnedFileUrl(part.url, filesDir)
                if (url == part.url) part else part.copy(url = url)
            }
            else -> part
        }
        if (rebased !== part) changed = true
        rebased
    }
    return if (changed) copy(parts = rebasedParts) else this
}

private fun ProviderSetting.rebaseOwnedFileUrls(filesDir: File): ProviderSetting {
    val newIcon = customIconUri?.let { rebaseOwnedFileUrl(it, filesDir) }
    val newModels = models.map { it.rebaseOwnedFileUrls(filesDir) }
    if (newIcon == customIconUri && newModels == models) return this
    return copyProvider(customIconUri = newIcon, models = newModels)
}

private fun Model.rebaseOwnedFileUrls(filesDir: File): Model {
    val newCustomIcon = customIconUri?.let { rebaseOwnedFileUrl(it, filesDir) }
    val newIconUrl = iconUrl?.let { rebaseOwnedFileUrl(it, filesDir) }
    val newOverwrite = providerOverwrite?.rebaseOwnedFileUrls(filesDir)
    if (newCustomIcon == customIconUri &&
        newIconUrl == iconUrl &&
        newOverwrite == providerOverwrite
    ) {
        return this
    }
    return copy(
        customIconUri = newCustomIcon,
        iconUrl = newIconUrl,
        providerOverwrite = newOverwrite,
    )
}

private fun TTSProviderSetting.rebaseOwnedFileUrls(filesDir: File): TTSProviderSetting {
    val newIcon = customIconUri?.let { rebaseOwnedFileUrl(it, filesDir) }
    return if (newIcon == customIconUri) this else copyProvider(customIconUri = newIcon)
}
