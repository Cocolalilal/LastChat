package me.rerere.rikkahub.data.ai

import org.junit.Assert.*
import org.junit.Test

class FarmPublicReferenceTest {
    @Test fun onlyExactStaticPublicBinomialAndNoPrivateTextLeavesDevice() {
        assertEquals("Agave americana", FarmPublicReference.publicNameInAnswer("Possible Agave americana; private GPS 27.1234"))
        assertNull(FarmPublicReference.publicNameInAnswer("I see Agave americana or Aloe vera"))
        assertNull(FarmPublicReference.publicNameInAnswer("GPS private-word"))
        assertNull(FarmPublicReference.endpoint("Agave americana private GPS"))
        val url = checkNotNull(FarmPublicReference.endpoint("Agave americana"))
        assertEquals("https://api.gbif.org/v2/species/match?scientificName=Agave+americana&kingdom=Plantae", url)
        val rendered = checkNotNull(FarmPublicReference.render("Agave americana", null, false))
        assertTrue(rendered.contains("could not be verified")); assertTrue(rendered.contains("google.com/search"))
        assertFalse(rendered.contains("private"))
    }
    @Test fun liveTaxonomyResponseMustBeExactPlantMatchAndDoesNotClaimPhotoIdentity() {
        val sample = """{"usage":{"key":"2767031","canonicalName":"Agave americana"},"classification":[{"rank":"KINGDOM","name":"Plantae"}],"diagnostics":{"matchType":"EXACT"}}"""
        assertEquals("2767031", FarmPublicReference.exactTaxonKey("Agave americana", sample))
        assertNull(FarmPublicReference.exactTaxonKey("Agave americana", sample.replace("EXACT", "FUZZY")))
        assertNull(FarmPublicReference.exactTaxonKey("Agave americana", sample.replace("Plantae", "Animalia")))
        val text = checkNotNull(FarmPublicReference.render("Agave americana", "2767031", false))
        assertTrue(text.contains("https://www.gbif.org/species/2767031"))
        assertTrue(text.contains("does not confirm"))
    }
}
