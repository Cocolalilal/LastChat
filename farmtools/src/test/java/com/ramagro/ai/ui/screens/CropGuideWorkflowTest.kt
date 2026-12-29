package com.ramagro.ai.ui.screens

import org.junit.Assert.*
import org.junit.Test

class CropGuideWorkflowTest {
    @Test fun fiveVisibleModesAreDistinctAndStable() {
        val ids = listOf("disease", "pest", "nutrient", "weed", "plant")
        assertEquals(ids, ids.map(::guideMode))
        assertEquals("disease", guideMode("unknown"))
    }

    @Test fun noDiagnosisWithoutHumanConfirmation() {
        assertFalse(canOpenCropGuide("pest", "गेहूँ", "leaf", false, false))
        assertTrue(canOpenCropGuide("pest", "गेहूँ", "leaf", true, false))
    }

    @Test fun invalidInputsAndDoubleSubmitCannotOpen() {
        assertFalse(canOpenCropGuide("weather", "गेहूँ", "leaf", true, false))
        assertFalse(canOpenCropGuide("plant", " ", "leaf", true, false))
        assertFalse(canOpenCropGuide("plant", "गेहूँ", "soil", true, false))
        assertFalse(canOpenCropGuide("plant", "गेहूँ", "fruit", true, true))
    }

    @Test fun everyValidPartCanOpenAPhotoFreeGuide() {
        for (part in listOf("leaf", "fruit", "stem", "root"))
            assertTrue(canOpenCropGuide("plant", "अन्य / पक्का नहीं", part, true, false))
    }

    @Test fun bilingualCropNamesPreserveUnknownIds() {
        assertEquals("Wheat", cropEnglish("गेहूँ"))
        assertEquals("Pearl millet", cropEnglish("बाजरा"))
        assertEquals("Other / unsure", cropEnglish("अन्य / पक्का नहीं"))
        assertEquals("Local cultivar", cropEnglish("Local cultivar"))
    }
}
