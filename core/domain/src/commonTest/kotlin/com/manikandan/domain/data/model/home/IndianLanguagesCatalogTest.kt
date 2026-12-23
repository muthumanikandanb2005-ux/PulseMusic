package com.manikandan.domain.data.model.home

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IndianLanguagesCatalogTest {
    @Test
    fun includesAllMajorIndianStreamingLanguagesWithQueries() {
        val names = IndianLanguagesCatalog.LANGUAGES.map { it.displayName }
        listOf(
            "Hindi",
            "Tamil",
            "Telugu",
            "Punjabi",
            "Malayalam",
            "Kannada",
            "Marathi",
            "Bengali",
            "Gujarati",
            "Bhojpuri",
            "Haryanvi",
            "Rajasthani",
            "Odia",
            "Assamese",
            "Urdu",
        ).forEach { expected ->
            assertTrue(expected in names, "Missing Indian language: $expected")
        }

        IndianLanguagesCatalog.LANGUAGES.forEach { lang ->
            assertTrue(lang.spotifyQueries.isNotEmpty(), "${lang.displayName} missing Spotify queries")
            assertTrue(lang.saavnQueries.isNotEmpty(), "${lang.displayName} missing JioSaavn queries")
            assertTrue(lang.saavnCookie.isNotBlank(), "${lang.displayName} missing JioSaavn cookie")
        }
    }

    @Test
    fun resolvesLanguageKeysCaseInsensitivelyAndHandlesAll() {
        assertNull(IndianLanguagesCatalog.findByKey("All"))
        assertNull(IndianLanguagesCatalog.findByKey("auto"))
        assertNull(IndianLanguagesCatalog.findByKey(""))

        val tamil = IndianLanguagesCatalog.findByKey("ta")
        assertNotNull(tamil)
        assertEquals("Tamil", tamil.displayName)

        val bhojpuri = IndianLanguagesCatalog.findByKey("BHOJPURI")
        assertNotNull(bhojpuri)
        assertEquals("bhojpuri", bhojpuri.saavnCookie)
    }
}
