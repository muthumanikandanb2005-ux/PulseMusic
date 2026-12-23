package com.manikandan.data.repository

import com.manikandan.kotlinytmusicscraper.models.response.PlayerResponse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CanvasSelectionTest {
    private fun fakeFormat(
        itag: Int,
        mimeType: String,
        height: Int?,
        url: String?,
    ) = PlayerResponse.StreamingData.Format(
        itag = itag,
        url = url,
        mimeType = mimeType,
        bitrate = 500_000,
        width = height?.let { it * 16 / 9 },
        height = height,
        contentLength = null,
        quality = height?.let { "${it}p" } ?: "medium",
        fps = 30,
        qualityLabel = height?.let { "${it}p" },
        averageBitrate = null,
        audioQuality = null,
        approxDurationMs = null,
        audioSampleRate = null,
        audioChannels = null,
        loudnessDb = null,
        lastModified = null,
        signatureCipher = null,
    )

    @Test
    fun prefers720pH264Mp4Over4kAv1AndVp9() {
        val streamingData =
            PlayerResponse.StreamingData(
                hlsManifestUrl = "https://example.com/canvas.m3u8",
                formats = emptyList(),
                adaptiveFormats =
                    listOf(
                        fakeFormat(401, "video/mp4; codecs=\"av01.0.12M.08\"", 2160, "https://googlevideo.com/4k-av1"),
                        fakeFormat(247, "video/webm; codecs=\"vp9\"", 720, "https://googlevideo.com/720-vp9"),
                        fakeFormat(135, "video/mp4; codecs=\"avc1.4d401f\"", 480, "https://googlevideo.com/480-h264"),
                        fakeFormat(136, "video/mp4; codecs=\"avc1.64001f\"", 720, "https://googlevideo.com/720-h264"),
                        fakeFormat(137, "video/mp4; codecs=\"avc1.640028\"", 1080, "https://googlevideo.com/1080-h264"),
                        fakeFormat(140, "audio/mp4; codecs=\"mp4a.40.2\"", null, "https://googlevideo.com/audio"),
                    ),
                expiresInSeconds = 21600,
            )

        assertEquals(
            "https://googlevideo.com/720-h264",
            selectBestYouTubeCanvasStreamUrl(streamingData),
        )
    }

    @Test
    fun fallsBackToLowestAbove720pOrHlsWhenNoMidResMp4Exists() {
        val onlyHighRes =
            PlayerResponse.StreamingData(
                hlsManifestUrl = null,
                formats = emptyList(),
                adaptiveFormats =
                    listOf(
                        fakeFormat(137, "video/mp4; codecs=\"avc1.640028\"", 1080, "https://googlevideo.com/1080-h264"),
                        fakeFormat(299, "video/mp4; codecs=\"avc1.64002a\"", 2160, "https://googlevideo.com/2160-h264"),
                    ),
                expiresInSeconds = 21600,
            )
        assertEquals("https://googlevideo.com/1080-h264", selectBestYouTubeCanvasStreamUrl(onlyHighRes))

        val audioOnlyWithHls =
            PlayerResponse.StreamingData(
                hlsManifestUrl = "https://example.com/fallback.m3u8",
                formats = emptyList(),
                adaptiveFormats =
                    listOf(
                        fakeFormat(140, "audio/mp4; codecs=\"mp4a.40.2\"", null, "https://googlevideo.com/audio"),
                    ),
                expiresInSeconds = 21600,
            )
        assertEquals("https://example.com/fallback.m3u8", selectBestYouTubeCanvasStreamUrl(audioOnlyWithHls))
        assertNull(selectBestYouTubeCanvasStreamUrl(null))
    }
}
