package me.rerere.rikkahub.navigation

import java.util.Locale

/** Navigation identifiers, not Android intents or arbitrary routes. No target toggles anything. */
internal enum class SettingsShortcut(val slug: String, vararg val words: String) {
    ACCESSIBILITY("accessibility", "accessibility", "accessiblity", "accesibility", "phone control", "फोन कंट्रोल", "फ़ोन कंट्रोल", "सुलभता", "एक्सेसिबिलिटी", "असेसब्लिटी"),
    NVIDIA("nvidia", "nvidia", "nvidea", "nim", "एनवीडिया", "एनविडिया"),
    PROVIDERS("providers", "api key", "api keys", "provider", "providers", "एपीआई", "प्रोवाइडर"),
    MODELS("models", "model", "models", "modal", "मॉडल"),
    VOICE("voice", "voice", "tts", "speech", "आवाज़", "आवाज", "वॉइस"),
    APPEARANCE("appearance", "appearance", "theme", "colour", "color", "थीम", "रंग"),
    ADVANCED("advanced", "advanced", "background replies", "एडवांस"),
    STORAGE("storage", "storage", "स्टोरेज"),
    BACKUP("backup", "backup", "restore", "बैकअप"),
    SEARCH("search", "search provider", "search providers", "search", "खोज"),
    PLUGINS("plugins", "plugin", "plugins", "mcp", "प्लगइन"),
    CHARACTERS("characters", "character", "characters", "assistant", "कैरेक्टर"),
    FONTS("fonts", "fonts", "font", "फ़ॉन्ट", "फॉन्ट"),
    INTEGRATION("android-integration", "android integration", "एंड्रॉइड इंटीग्रेशन"),
    WEB("web-access", "web access", "web server", "वेब सर्वर"),
    ABOUT("about", "version", "about", "वर्जन", "संस्करण"),
    WIFI("wifi", "wi fi", "wifi", "वाई फाई"),
    BLUETOOTH("bluetooth", "bluetooth", "ब्लूटूथ"),
    NOTIFICATIONS("notifications", "notification", "notifications", "नोटिफिकेशन"),
    APP_INFO("app-info", "app info", "app permissions", "ऐप की अनुमति", "ऐप जानकारी"),
    HOME("home", "setting", "settings", "seting", "सेटिंग", "सेटिंग्स"),
    ;

    val url: String get() = "lastchat://settings/$slug"
}

internal object SettingsShortcuts {
    private val targets = SettingsShortcut.entries.associateBy { it.url }
    private val tokenBreak = Regex("[^\\p{L}\\p{M}\\p{N}]+")
    private val open = listOf("open", "show", "link", "where", "kholo", "khol", "dikhao", "btao", "kahan", "kaha", "बताओ", "where is",
        "खोलो", "खोलें", "खोल", "दिखाओ", "दिखाएँ", "दिखाएं", "लिंक", "कहाँ", "कहां")
    private val refuse = listOf("do not", "don t", "never", "mat", "मत", "नहीं")
    private val scope = listOf("settings", "setting", "seting", "सेटिंग्स", "सेटिंग", "permission", "permissions", "parmison", "permisson", "परमिशन", "अनुमति")

    /** All reserved URIs are consumed locally, even if malformed. Never send them to another app. */
    fun reserved(raw: String): Boolean = raw.trim().startsWith("lastchat:", ignoreCase = true)
    fun fromUrl(raw: String): SettingsShortcut? = targets[raw]
    /** Return true for all private-scheme strings, so invalid targets never reach an external handler. */
    fun consume(raw: String, onOpen: ((SettingsShortcut) -> Unit)?): Boolean {
        if (!reserved(raw)) return false
        fromUrl(raw)?.let { onOpen?.invoke(it) }
        return true
    }
    val linkHint: String = "When asked for a LastChat settings page, give a tappable Markdown link, " +
        "e.g. [Accessibility](lastchat://settings/accessibility). Only these exact settings paths exist: " +
        SettingsShortcut.entries.filterNot { it in setOf(SettingsShortcut.VOICE, SettingsShortcut.PLUGINS, SettingsShortcut.WEB, SettingsShortcut.BACKUP, SettingsShortcut.CHARACTERS) }.joinToString(", ") { it.slug } +
        ". Legacy unavailable settings links remain on-device and do not open services. " +
        "The user opens the page by tapping. Never claim that this grants permission or changes a setting."

    /** Local, no-inference shortcut, including on a chat where the provider is not working. */
    fun requested(text: String): SettingsShortcut? {
        if (text.length > 220 || text.isBlank() || "://" in text || '`' in text) return null
        val normalized = " " + text.lowercase(Locale.ROOT).replace(tokenBreak, " ").trim() + " "
        fun has(t: String) = " $t " in normalized
        if (refuse.any(::has)) return null
        val command = text.trim().substringBefore(' ').equals("/settings", ignoreCase = true)
        if (!command) {
            if (open.none(::has)) return null
            if (scope.none(::has) && listOf(SettingsShortcut.ACCESSIBILITY, SettingsShortcut.WIFI,
                    SettingsShortcut.BLUETOOTH, SettingsShortcut.APP_INFO).none { it.words.any(::has) }) return null
        }
        if (SettingsShortcut.ACCESSIBILITY.words.any(::has)) return SettingsShortcut.ACCESSIBILITY
        if (SettingsShortcut.NVIDIA.words.any(::has)) return SettingsShortcut.NVIDIA
        // A compound name ("search provider") is more specific than the word "provider".
        return SettingsShortcut.entries.flatMap { target ->
            target.words.filter(::has).map { target to it.length }
        }.sortedWith(compareByDescending<Pair<SettingsShortcut, Int>> {
            if (it.first == SettingsShortcut.HOME) 0 else it.second
        }).firstOrNull()?.first ?: SettingsShortcut.HOME
    }
}
