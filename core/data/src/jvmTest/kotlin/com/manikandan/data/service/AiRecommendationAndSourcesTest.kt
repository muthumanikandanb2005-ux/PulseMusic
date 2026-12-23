package com.manikandan.data.service

import com.manikandan.domain.data.model.ai.RecommendedTrack
import com.manikandan.domain.data.model.browse.album.Track
import com.manikandan.domain.manager.DataStoreManager
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.pulsemusic.aiservice.AIHost
import org.pulsemusic.aiservice.AiClient
import org.pulsemusic.aiservice.AiRecommendationResponse

class AiRecommendationAndSourcesTest {
    @Test
    fun `ai client defaults to groq with valid built in key`() {
        val client = AiClient()
        assertEquals(AIHost.GROQ, client.host)
        assertTrue(client.hasUsableKey())
        assertTrue(AiClient.DEFAULT_GROQ_API_KEY.startsWith("gsk_"))
    }

    @Test
    fun `ai recommendation response parses picks cleanly`() {
        val json = Json { ignoreUnknownKeys = true }
        val payload = """{"picks":[{"title":"Midnight","artist":"FM-84","reason":"Matches your synthwave plays"}]}"""
        val parsed = json.decodeFromString<AiRecommendationResponse>(payload)
        assertEquals(1, parsed.picks.size)
        assertEquals("Midnight", parsed.picks[0].title)
        assertEquals("FM-84", parsed.picks[0].artist)
        assertEquals("Matches your synthwave plays", parsed.picks[0].reason)
    }

    @Test
    fun `jiosaavn source and recommended track constants are exposed`() {
        assertEquals("jiosaavn", DataStoreManager.MUSIC_SOURCE_JIOSAAVN)
        assertEquals("groq", DataStoreManager.AI_PROVIDER_GROQ)
        val rec =
            RecommendedTrack(
                track =
                    Track(
                        album = null,
                        artists = null,
                        duration = "3:45",
                        durationSeconds = 225,
                        isAvailable = true,
                        isExplicit = false,
                        likeStatus = null,
                        thumbnails = null,
                        title = "Test Song",
                        videoId = "saavn:123",
                        videoType = "Song",
                        category = "SONG",
                        feedbackTokens = null,
                        resultType = "Song",
                    ),
                reason = "Because you play synthwave",
                source = "AI Mix · JioSaavn",
            )
        assertEquals("saavn:123", rec.track.videoId)
    }
}
