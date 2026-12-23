package com.manikandan.domain.data.model.home

/**
 * Canonical catalog of Indian music languages and search descriptors shared across
 * Spotify, JioSaavn, HomeViewModel, and HomeScreen regional playlist shelves.
 */
data class IndianMusicLanguage(
    val code: String,
    val displayName: String,
    val saavnCookie: String,
    val spotifyQueries: List<String>,
    val saavnQueries: List<String>,
)

object IndianLanguagesCatalog {
    const val ALL_KEY = "All"

    val LANGUAGES: List<IndianMusicLanguage> = listOf(
        IndianMusicLanguage(
            code = "hi",
            displayName = "Hindi",
            saavnCookie = "hindi",
            spotifyQueries = listOf("Hot Hits Hindi", "Bollywood Central"),
            saavnQueries = listOf("Hindi Top Hits", "Latest Hindi Songs"),
        ),
        IndianMusicLanguage(
            code = "ta",
            displayName = "Tamil",
            saavnCookie = "tamil",
            spotifyQueries = listOf("Hot Hits Tamil", "Kollywood Cream"),
            saavnQueries = listOf("Tamil Top Hits", "Kollywood Hits"),
        ),
        IndianMusicLanguage(
            code = "te",
            displayName = "Telugu",
            saavnCookie = "telugu",
            spotifyQueries = listOf("Hot Hits Telugu", "Tollywood Pearls"),
            saavnQueries = listOf("Telugu Top Hits", "Tollywood Hits"),
        ),
        IndianMusicLanguage(
            code = "pa",
            displayName = "Punjabi",
            saavnCookie = "punjabi",
            spotifyQueries = listOf("Hot Hits Punjabi", "Punjabi 101"),
            saavnQueries = listOf("Punjabi Top Hits", "Punjabi Viral Hits"),
        ),
        IndianMusicLanguage(
            code = "ml",
            displayName = "Malayalam",
            saavnCookie = "malayalam",
            spotifyQueries = listOf("Hot Hits Malayalam", "Malayalam Hits"),
            saavnQueries = listOf("Malayalam Hits", "Mollywood Hits"),
        ),
        IndianMusicLanguage(
            code = "kn",
            displayName = "Kannada",
            saavnCookie = "kannada",
            spotifyQueries = listOf("Hot Hits Kannada", "Kannada Hits"),
            saavnQueries = listOf("Kannada Hits", "Sandalwood Hits"),
        ),
        IndianMusicLanguage(
            code = "mr",
            displayName = "Marathi",
            saavnCookie = "marathi",
            spotifyQueries = listOf("Hot Hits Marathi", "Marathi Hits"),
            saavnQueries = listOf("Marathi Hits", "Marathi Superhits"),
        ),
        IndianMusicLanguage(
            code = "bn",
            displayName = "Bengali",
            saavnCookie = "bengali",
            spotifyQueries = listOf("Bengali Hits", "Bangla Trending"),
            saavnQueries = listOf("Bengali Hits", "Bangla Love Songs"),
        ),
        IndianMusicLanguage(
            code = "gu",
            displayName = "Gujarati",
            saavnCookie = "gujarati",
            spotifyQueries = listOf("Gujarati Hits", "Gujarati Garba Hits"),
            saavnQueries = listOf("Gujarati Hits", "Gujarati Superhits"),
        ),
        IndianMusicLanguage(
            code = "bh",
            displayName = "Bhojpuri",
            saavnCookie = "bhojpuri",
            spotifyQueries = listOf("Bhojpuri Hits", "Bhojpuri Viral"),
            saavnQueries = listOf("Bhojpuri Viral Hits", "Bhojpuri Hits"),
        ),
        IndianMusicLanguage(
            code = "bg",
            displayName = "Haryanvi",
            saavnCookie = "haryanvi",
            spotifyQueries = listOf("Haryanvi Hits", "Haryanvi Viral"),
            saavnQueries = listOf("Haryanvi Viral Hits", "Haryanvi Hits"),
        ),
        IndianMusicLanguage(
            code = "rj",
            displayName = "Rajasthani",
            saavnCookie = "rajasthani",
            spotifyQueries = listOf("Rajasthani Hits", "Rajasthani Folk"),
            saavnQueries = listOf("Rajasthani Hits", "Rajasthani Folk Songs"),
        ),
        IndianMusicLanguage(
            code = "or",
            displayName = "Odia",
            saavnCookie = "odia",
            spotifyQueries = listOf("Odia Hits", "Odia Love Songs"),
            saavnQueries = listOf("Odia Love Songs", "Odia Hits"),
        ),
        IndianMusicLanguage(
            code = "as",
            displayName = "Assamese",
            saavnCookie = "assamese",
            spotifyQueries = listOf("Assamese Hits", "Assamese Trending"),
            saavnQueries = listOf("Assamese Viral Hits", "Assamese Hits"),
        ),
        IndianMusicLanguage(
            code = "ur",
            displayName = "Urdu",
            saavnCookie = "urdu",
            spotifyQueries = listOf("Urdu Ghazals Hits", "Coke Studio Hits"),
            saavnQueries = listOf("Urdu Ghazals", "Urdu Love Songs"),
        ),
    )

    fun filterLabels(): List<String> = listOf(ALL_KEY) + LANGUAGES.map { it.displayName }

    fun findByKey(key: String?): IndianMusicLanguage? {
        val clean = key?.trim()?.lowercase().orEmpty()
        if (clean.isEmpty() || clean == ALL_KEY.lowercase() || clean == "auto") return null
        return LANGUAGES.firstOrNull {
            it.displayName.lowercase() == clean ||
                it.code.lowercase() == clean ||
                it.saavnCookie.lowercase() == clean
        }
    }
}
