package me.rerere.rikkahub.data.ai.media

import org.junit.Assert.*
import org.junit.Test

class MediaCreationIntentTest {
    private fun direct(text: String, type: CreationType, prompt: String) {
        assertEquals(text, MediaCreationRequest(type, prompt, false), MediaCreationIntent.parse(text))
    }

    @Test fun actualSubjectlessRequestsAreRecognizedButAskForADescription() {
        direct("photo bna kar do", CreationType.IMAGE, "")
        direct("video bana kar do", CreationType.VIDEO, "")
        direct("Muje photo bna kar do!", CreationType.IMAGE, "")
        direct("video bna ke do mujhe", CreationType.VIDEO, "")
        direct("मुझे फ़ोटो बना कर दो।", CreationType.IMAGE, "")
        direct("मुझे एक वीडियो बना दीजिए", CreationType.VIDEO, "")
    }

    @Test fun tightlyAnchoredFormsKeepTheSubjectAndOutputKind() {
        direct("peacock ka photo bna kar do", CreationType.IMAGE, "peacock")
        direct("mor ka video bana ke do", CreationType.VIDEO, "mor")
        direct("गाँव की तस्वीर बना कर दीजिए", CreationType.IMAGE, "गाँव")
        direct("मोर का वीडियो बना दो", CreationType.VIDEO, "मोर")
        direct("photo bnake do: a village in rain", CreationType.IMAGE, "a village in rain")
        direct("video bana kar do: a moving kite", CreationType.VIDEO, "a moving kite")
        direct("photo bnao: a peacock", CreationType.IMAGE, "a peacock")
        direct("Generate an image of a snowy village", CreationType.IMAGE, "a snowy village")
        direct("make a video of rain", CreationType.VIDEO, "rain")
    }

    @Test fun noImplicitMediaCreationForAnalysisNegationUploadStatementsOrQuotedRequests() {
        for (text in listOf(
            "Explain this video", "analyze this photo", "caption this photo", "upload photo",
            "video bna kar do aur upload karo", "photo download karo", "photo bna kar do mat",
            "photo bna kar do and send it", "photo bnao @github app features",
            "photo bna kar do nahi", "मोर का फोटो मत बनाओ", "video banana hai", "photo bna na hai",
            "How to generate a photo?", "video bna kar do kaise", "make a video prompt for a car",
            "photo bna kar do ke liye tool", "do not make a photo", "make a photo generator",
            "My email says photo bna kar do", "उसने कहा मोर का वीडियो बनाओ",
            "My friend wrote: photo bna kar do", "“photo bna kar do”",
            "Someone said 'photo bna kar do'", "my email says: /image a rose",
            "private notes\nphoto bna kar do", "private notes\rphoto bna kar do",
            "private notes\u2028photo bna kar do", "photo bna kar do\nprivate notes",
        )) assertNull(text, MediaCreationIntent.parse(text))
    }

    @Test fun explicitSlashCommandsAloneAcceptMultilineDescriptions() {
        val image = "/image A village of trees\n9:16\nNo text on screen"
        val video = "/video\nA kite moves across a blue sky\n5 seconds"
        assertEquals(MediaCreationRequest(CreationType.IMAGE, "A village of trees\n9:16\nNo text on screen", true),
            MediaCreationIntent.parse(image))
        assertEquals(MediaCreationRequest(CreationType.VIDEO, "A kite moves across a blue sky\n5 seconds", true),
            MediaCreationIntent.parse(video))
        assertEquals(MediaCreationRequest(CreationType.VIDEO, "", true), MediaCreationIntent.parse("/video"))
        assertNull(MediaCreationIntent.parse("notes: /video a kite"))
        assertNull(MediaCreationIntent.parse("/images a kite"))
    }
}
