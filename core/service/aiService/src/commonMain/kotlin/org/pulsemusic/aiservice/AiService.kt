package org.pulsemusic.aiservice

import com.aallam.openai.api.chat.ChatCompletion
import com.aallam.openai.api.chat.ChatResponseFormat
import com.aallam.openai.api.chat.JsonSchema
import com.aallam.openai.api.chat.chatCompletionRequest
import com.aallam.openai.api.model.ModelId
import com.aallam.openai.client.OpenAI
import com.aallam.openai.client.OpenAIConfig
import com.aallam.openai.client.OpenAIHost
import com.aallam.openai.client.OpenAIHost.Companion.Gemini
import com.manikandan.domain.data.model.metadata.Line
import com.manikandan.domain.data.model.metadata.Lyrics
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

class AiService(
    private val aiHost: AIHost = AIHost.GROQ,
    private val apiKey: String,
    private val customModelId: String? = null,
    private val customBaseUrl: String? = null,
    private val customHeaders: Map<String, String>? = null,
) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            explicitNulls = false
        }
    private val openAI: OpenAI by lazy {
        when (aiHost) {
            AIHost.GEMINI -> {
                OpenAI(host = Gemini, token = apiKey)
            }

            AIHost.OPENAI -> {
                OpenAI(token = apiKey)
            }

            AIHost.GROQ -> {
                val baseUrl = customBaseUrl?.takeIf { it.isNotBlank() } ?: "https://api.groq.com/openai/v1/"
                val config =
                    OpenAIConfig(
                        token = apiKey,
                        host = OpenAIHost(baseUrl = baseUrl),
                        headers = customHeaders ?: emptyMap(),
                    )
                OpenAI(config)
            }

            AIHost.CUSTOM_OPENAI -> {
                val baseUrl = customBaseUrl ?: "https://api.openai.com/v1/"
                val config =
                    OpenAIConfig(
                        token = apiKey,
                        host = OpenAIHost(baseUrl = baseUrl),
                        headers = customHeaders ?: emptyMap(),
                    )
                OpenAI(config)
            }
        }
    }

    private val model by lazy {
        if (!customModelId.isNullOrEmpty()) {
            ModelId(customModelId)
        } else {
            when (aiHost) {
                AIHost.GEMINI -> ModelId("gemini-2.0-flash")
                AIHost.OPENAI -> ModelId("gpt-4o")
                AIHost.GROQ -> ModelId("openai/gpt-oss-20b")
                AIHost.CUSTOM_OPENAI -> ModelId("gpt-4o")
            }
        }
    }

    suspend fun translateLyrics(
        inputLyrics: Lyrics,
        targetLanguage: String,
    ): Lyrics {
        val lines = inputLyrics.lines ?: throw IllegalStateException("No lyrics lines to translate")

        // Build key-value map: index -> words (only non-empty lines)
        val indexToWords = mutableMapOf<String, String>()
        lines.forEachIndexed { index, line ->
            val words = line.words.trim()
            if (words.isNotEmpty() && words != "♫") {
                indexToWords[index.toString()] = words
            }
        }

        if (indexToWords.isEmpty()) {
            throw IllegalStateException("No translatable lyrics lines found")
        }

        val inputJson = json.encodeToString(MapSerializer(String.serializer(), String.serializer()), indexToWords)

        suspend fun executeTranslation(chosenModel: ModelId): Map<String, String> {
            val request =
                chatCompletionRequest {
                    this.model = chosenModel
                    responseFormat =
                        if (aiHost == AIHost.GROQ || aiHost == AIHost.CUSTOM_OPENAI) {
                            ChatResponseFormat.JsonObject
                        } else {
                            ChatResponseFormat.jsonSchema(aiResponseJsonSchema)
                        }
                    messages {
                        system {
                            content =
                                "You are a song lyrics translation assistant.\n" +
                                "\n" +
                                "TASK:\n" +
                                "- You will receive a JSON object where keys are line indices and values are lyrics text.\n" +
                                "- If target language is \"en\" (English), translate EVERY non-English line — including native scripts (Hindi, Tamil, Telugu, Korean, Japanese, Arabic, Spanish, etc.) AND romanized/transliterated non-English text (e.g. Tanglish, Hinglish, Romaji) — into natural, clear English.\n" +
                                "- If the ENTIRE song is already idiomatic natural English (and target language is \"en\"), return an EMPTY \"translations\" object.\n" +
                                "- For any other target language, if the input is already in that language return an EMPTY \"translations\" object.\n" +
                                "- Otherwise, translate the lines cleanly, keeping ALL non-empty keys present, matching the exact key indices, without merging/splitting/removing lines, preserving song meaning, tone, and emotion.\n" +
                                "\n" +
                                "OUTPUT:\n" +
                                "- A JSON object with the \"translations\" field mapping line index keys to translated strings."
                        }
                        user {
                            content {
                                text("Target language: $targetLanguage")
                            }
                            content {
                                text("Input lyrics: $inputJson")
                            }
                        }
                    }
                }
            val completion: ChatCompletion = openAI.chatCompletion(request)
            val jsonContent =
                completion.choices
                    .firstOrNull()
                    ?.message
                    ?.content ?: throw IllegalStateException("No response from AI")
            val jsonData =
                Regex("```json\\s*([\\s\\S]*?)```")
                    .find(jsonContent)
                    ?.groups
                    ?.firstOrNull()
                    ?.value ?: jsonContent
            val cleanedJson = jsonData.replace("```json", "").replace("```", "").trim()
            return json.decodeFromString<TranslationResponse>(cleanedJson).translations
        }

        val translatedMap =
            runCatching { executeTranslation(this@AiService.model) }
                .recoverCatching { primaryErr ->
                    if (aiHost == AIHost.GROQ && customModelId.isNullOrEmpty()) {
                        executeTranslation(ModelId("llama-3.3-70b-versatile"))
                    } else {
                        throw primaryErr
                    }
                }.getOrThrow()
        if (translatedMap.isEmpty()) {
            throw IllegalStateException(
                "Input lyrics are already in the target language ($targetLanguage). Translation aborted.",
            )
        }

        // Map translated text back to original lines, preserving all timestamps
        val translatedLines = lines.mapIndexed { index, originalLine ->
            val translatedWords = translatedMap[index.toString()]
            if (translatedWords != null) {
                Line(
                    startTimeMs = originalLine.startTimeMs,
                    endTimeMs = originalLine.endTimeMs,
                    words = translatedWords,
                    syllables = null,
                )
            } else {
                // Non-translatable line (empty or ♫): keep original
                Line(
                    startTimeMs = originalLine.startTimeMs,
                    endTimeMs = originalLine.endTimeMs,
                    words = originalLine.words,
                    syllables = originalLine.syllables,
                )
            }
        }

        return Lyrics(
            error = false,
            lines = translatedLines,
            syncType = inputLyrics.syncType,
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
    ): List<AiSongRecommendation> {
        val prompt =
            buildString {
                appendLine("Recommend $count real, full-length studio songs tailored to this listener.")
                if (!vibeHint.isNullOrBlank()) {
                    appendLine("TARGET VIBE / ACTIVITY / MOOD: \"$vibeHint\" — every track must fit this mood/activity strongly while respecting the listener's taste.")
                }
                if (topArtists.isNotEmpty()) appendLine("Top artists: ${topArtists.take(12).joinToString(", ")}")
                if (likedTracks.isNotEmpty()) appendLine("Liked tracks: ${likedTracks.take(15).joinToString("; ")}")
                if (recentTracks.isNotEmpty()) appendLine("Recently played: ${recentTracks.take(15).joinToString("; ")}")
                if (preferredLanguage.isNotBlank() && preferredLanguage != "auto") {
                    appendLine("Preferred music language/region: $preferredLanguage")
                }
                if (excludeTracks.isNotEmpty()) {
                    appendLine("Do NOT repeat these exact songs: ${excludeTracks.take(25).joinToString("; ")}")
                }
                appendLine(
                    "Rules: Only return real, well-known or authentic artist tracks (no YouTube shorts, no trailers, no made-up song names). Match the listener's vibe, language balance, and genre.",
                )
            }

        val request =
            chatCompletionRequest {
                this.model = this@AiService.model
                this.temperature = 0.45
                responseFormat = ChatResponseFormat.JsonObject
                messages {
                    system {
                        content =
                            "You are Pulse Music's personalized music curator.\n" +
                            "Respond ONLY with valid JSON matching: " +
                            "{\"picks\":[{\"title\":\"Song Title\",\"artist\":\"Primary Artist\",\"reason\":\"Short 4-7 word reason\"}]}.\n" +
                            "Recommend real, playable full-length studio tracks."
                    }
                    user {
                        content {
                            text(prompt)
                        }
                    }
                }
            }

        val completion: ChatCompletion = openAI.chatCompletion(request)
        val raw = completion.choices.firstOrNull()?.message?.content.orEmpty()
        val jsonBlock =
            Regex("```json\\s*([\\s\\S]*?)```").find(raw)?.groupValues?.getOrNull(1)
                ?: raw
        val cleaned = jsonBlock.replace("```json", "").replace("```", "").trim()
        val parsed = json.decodeFromString<AiRecommendationResponse>(cleaned)
        return parsed.picks
            .filter { it.title.isNotBlank() && it.artist.isNotBlank() }
            .distinctBy { "${it.title.trim().lowercase()}_${it.artist.trim().lowercase()}" }
            .take(count)
    }

    companion object {
        private val translationJsonSchema: JsonObject =
            buildJsonObject {
                put("type", "object")
                putJsonObject("properties") {
                    putJsonObject("translations") {
                        put("type", "object")
                        putJsonObject("additionalProperties") {
                            put("type", "string")
                        }
                    }
                }
                putJsonArray("required") {
                    add("translations")
                }
            }
        private val aiResponseJsonSchema =
            JsonSchema(
                name = "ai_translation_schema",
                schema = translationJsonSchema,
                strict = false,
            )
    }
}

@kotlinx.serialization.Serializable
data class TranslationResponse(
    val translations: Map<String, String> = emptyMap(),
)

@kotlinx.serialization.Serializable
data class AiSongRecommendation(
    val title: String = "",
    val artist: String = "",
    val reason: String = "",
)

@kotlinx.serialization.Serializable
data class AiRecommendationResponse(
    val picks: List<AiSongRecommendation> = emptyList(),
)

enum class AIHost {
    GEMINI,
    OPENAI,
    GROQ,
    CUSTOM_OPENAI,
}