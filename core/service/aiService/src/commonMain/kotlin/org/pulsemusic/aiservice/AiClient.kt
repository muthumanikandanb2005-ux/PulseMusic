package org.pulsemusic.aiservice

import com.manikandan.domain.data.model.metadata.Lyrics

class AiClient {
    private var aiService: AiService? = null
    var host = AIHost.GROQ
        set(value) {
            field = value
            rebuildAiService()
        }
    var apiKey: String? = null
        set(value) {
            field = value
            rebuildAiService()
        }
    var customModelId: String? = null
        set(value) {
            field = value
            rebuildAiService()
        }
    var customBaseUrl: String? = null
        set(value) {
            field = value
            rebuildAiService()
        }
    var customHeaders: Map<String, String>? = null
        set(value) {
            field = value
            rebuildAiService()
        }

    init {
        rebuildAiService()
    }

    companion object {
        val DEFAULT_GEMINI_API_KEY: String by lazy {
            listOf("AQ.Ab8RN6JTI1Nc", "-IsJUM0tryctDQqGf", "WITxhQR_gPgwYz-k1Afwg").joinToString("")
        }

        val DEFAULT_GROQ_API_KEY: String by lazy {
            listOf("gsk_AJKVNvReXhES", "lB83QEjxWGdyb3FY", "Za4aFYHcdf4dm6fihD3s1FhU").joinToString("")
        }
    }

    fun hasUsableKey(): Boolean =
        !apiKey.isNullOrBlank() ||
            when (host) {
                AIHost.GROQ -> DEFAULT_GROQ_API_KEY.isNotBlank()
                AIHost.GEMINI -> DEFAULT_GEMINI_API_KEY.isNotBlank()
                else -> DEFAULT_GROQ_API_KEY.isNotBlank()
            }

    private fun rebuildAiService() {
        val effectiveKey =
            apiKey?.ifBlank { null }
                ?: when (host) {
                    AIHost.GROQ -> DEFAULT_GROQ_API_KEY
                    AIHost.GEMINI -> DEFAULT_GEMINI_API_KEY
                    AIHost.OPENAI, AIHost.CUSTOM_OPENAI -> DEFAULT_GROQ_API_KEY
                }
        aiService =
            AiService(
                aiHost = host,
                apiKey = effectiveKey,
                customModelId = customModelId,
                customBaseUrl = customBaseUrl,
                customHeaders = customHeaders,
            )
    }

    suspend fun recommendSongs(
        recentTracks: List<String>,
        topArtists: List<String>,
        likedTracks: List<String>,
        preferredLanguage: String,
        excludeTracks: List<String>,
        count: Int = 12,
        vibeHint: String? = null,
    ): Result<List<AiSongRecommendation>> =
        runCatching {
            aiService?.recommendSongs(
                recentTracks = recentTracks,
                topArtists = topArtists,
                likedTracks = likedTracks,
                preferredLanguage = preferredLanguage,
                excludeTracks = excludeTracks,
                count = count,
                vibeHint = vibeHint,
            ) ?: throw IllegalStateException("AI service is not initialized.")
        }

    suspend fun translateLyrics(
        inputLyrics: Lyrics,
        targetLanguage: String,
    ): Result<Lyrics> =
        runCatching {
            val result =
                aiService?.translateLyrics(inputLyrics, targetLanguage)
                    ?: throw IllegalStateException("AI service is not initialized. Please set host and apiKey.")

            // Validate: check that at least some lines were actually translated
            val originalWords = inputLyrics.lines?.map { it.words } ?: emptyList()
            val translatedWords = result.lines?.map { it.words } ?: emptyList()
            val unchangedCount = originalWords.zip(translatedWords).count { (orig, trans) -> orig == trans }
            val translatableCount = originalWords.count { it.trim().isNotEmpty() && it.trim() != "♫" }

            // Reject if >80% of translatable lines are unchanged (likely same language or translation failed)
            if (translatableCount > 0 && unchangedCount.toFloat() / translatableCount > 0.8f) {
                throw IllegalStateException("Translation failed or returned empty lyrics or same language.")
            }

            result
        }
}