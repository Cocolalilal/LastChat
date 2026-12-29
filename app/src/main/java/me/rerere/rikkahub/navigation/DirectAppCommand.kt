package me.rerere.rikkahub.navigation

import java.util.Locale

/**
 * Only known app names are accepted: do not guess packages, run actions inside another app, or
 * treat an arbitrary installed app's display label as authority to launch it. Unknown/complex
 * prompts stay in chat. Neither model output nor a background job calls this router.
 */
internal enum class DirectAppTarget(val title: String, val packages: List<String>, vararg val aliases: String) {
    YOUTUBE("YouTube", listOf("com.google.android.youtube"),
        "youtube", "youtub", "you tube", "yt", "यूट्यूब", "युट्यूब", "यूटूब"),
    PHOTOS("Photos", listOf("com.google.android.apps.photos", "com.samsung.android.gallery3d",
        "com.coloros.gallery3d", "com.oplus.gallery", "com.miui.gallery", "com.android.gallery3d", "com.google.android.apps.photosgo"),
        "photo", "photos", "google photos", "फोटो", "फ़ोटो", "फोटोज", "फ़ोटोज़", "तस्वीरें"),
    GALLERY("Gallery", listOf("com.samsung.android.gallery3d", "com.coloros.gallery3d", "com.oplus.gallery",
        "com.miui.gallery", "com.android.gallery3d", "com.google.android.apps.photosgo", "com.google.android.apps.photos"),
        "gallery", "गैलरी", "गेलरी"),
    MAPS("Google Maps", listOf("com.google.android.apps.maps"), "maps", "google maps", "गूगल मैप्स"),
    GMAIL("Gmail", listOf("com.google.android.gm"), "gmail", "g mail", "जीमेल"),
    WHATSAPP("WhatsApp", listOf("com.whatsapp"), "whatsapp", "whats app", "वॉट्सऐप", "व्हाट्सएप"),
    CHROME("Chrome", listOf("com.android.chrome"), "chrome", "google chrome", "क्रोम"),
    INSTAGRAM("Instagram", listOf("com.instagram.android"), "instagram", "insta", "इंस्टाग्राम"),
    CALCULATOR("Calculator", listOf("com.google.android.calculator", "com.android.calculator2",
        "com.sec.android.app.popupcalculator", "com.coloros.calculator"), "calculator", "कैलकुलेटर"),
    CLOCK("Clock", listOf("com.google.android.deskclock", "com.android.deskclock", "com.sec.android.app.clockpackage"),
        "clock", "घड़ी"),
    CALENDAR("Calendar", listOf("com.google.android.calendar", "com.android.calendar", "com.samsung.android.calendar"),
        "calendar", "google calendar", "कैलेंडर"),
    FILES("Files", listOf("com.google.android.apps.nbu.files", "com.google.android.documentsui", "com.android.documentsui",
        "com.sec.android.app.myfiles"), "files", "files by google", "my files", "file manager", "फाइल मैनेजर"),
    ANDROID_SETTINGS("Android Settings", listOf("com.android.settings"), "android settings", "system settings",
        "phone settings", "फ़ोन की सेटिंग", "फोन की सेटिंग");
    val isGallery: Boolean get() = this == PHOTOS || this == GALLERY
}

internal object DirectAppCommand {
    private val names = DirectAppTarget.entries.flatMap { target -> target.aliases.map { it to target } }.toMap()
    private val prefix = Regex("""(?:open|launch|start|खोलो|खोलें|चलाओ) (.+)""")
    private val suffix = Regex("""(.+) (?:open (?:karo|kar do|kardo|kijiye|karein|करो)|kholo|khol do|kholna|kholiye|chalao|chlao|chala do|खोलो|खोलें|खोल दो|खोल दीजिए|चलाओ|चला दो|चालू करो)""")
    private val spaces = Regex(" +")

    fun parse(raw: String): DirectAppTarget? {
        if (raw.length !in 3..96 || raw.any { it.isISOControl() }) return null
        val command = raw.trim().lowercase(Locale.ROOT).replace(spaces, " ")
            .trimEnd('!', '.', '।').trimEnd().removePrefix("please ").removePrefix("कृपया ").removeSuffix(" please")
        val name = (prefix.matchEntire(command) ?: suffix.matchEntire(command))?.groupValues?.get(1) ?: return null
        return names[name] ?: names[name.removeSuffix(" app").removeSuffix(" ऐप")]
    }
}
