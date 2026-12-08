package com.manikandan.media3.datasource

import androidx.media3.common.C
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeChunkPlannerTest {
    @Test
    fun `chunks unbounded and large googlevideo playback requests only`() {
        assertTrue(
            YouTubeChunkPlanner.shouldChunkRequest(
                host = "rr3---sn-gwpa-qxal.googlevideo.com",
                pathAndQuery = "/videoplayback?expire=1700000000&itag=251",
                dataSpecLength = C.LENGTH_UNSET.toLong(),
                hasExplicitRangeHeader = false,
                hasRangeQueryParam = false,
            ),
        )
        // Already bounded small span fits in 1 request
        assertFalse(
            YouTubeChunkPlanner.shouldChunkRequest(
                host = "rr3---sn-gwpa-qxal.googlevideo.com",
                pathAndQuery = "/videoplayback?itag=251",
                dataSpecLength = 256L * 1024L,
                hasExplicitRangeHeader = false,
                hasRangeQueryParam = false,
            ),
        )
        // Manifests / playlists and non-YouTube hosts are left unchunked
        assertFalse(
            YouTubeChunkPlanner.shouldChunkRequest(
                host = "manifest.googlevideo.com",
                pathAndQuery = "/api/manifest/hls_variant/playlist.m3u8",
                dataSpecLength = C.LENGTH_UNSET.toLong(),
                hasExplicitRangeHeader = false,
                hasRangeQueryParam = false,
            ),
        )
        assertFalse(
            YouTubeChunkPlanner.shouldChunkRequest(
                host = "aac.saavncdn.com",
                pathAndQuery = "/track_320.mp4",
                dataSpecLength = C.LENGTH_UNSET.toLong(),
                hasExplicitRangeHeader = false,
                hasRangeQueryParam = false,
            ),
        )
        // Existing range header or query param is respected
        assertFalse(
            YouTubeChunkPlanner.shouldChunkRequest(
                host = "rr3---sn-gwpa-qxal.googlevideo.com",
                pathAndQuery = "/videoplayback?itag=251&range=0-1000",
                dataSpecLength = C.LENGTH_UNSET.toLong(),
                hasExplicitRangeHeader = false,
                hasRangeQueryParam = true,
            ),
        )
    }

    @Test
    fun `computes exact bounded chunk sizes up to end of stream`() {
        val chunkSize = 512L * 1024L
        assertEquals(
            chunkSize,
            YouTubeChunkPlanner.computeChunkLength(
                position = 0L,
                requestedLength = C.LENGTH_UNSET.toLong(),
                streamEndExclusive = 5_242_880L,
                chunkSizeBytes = chunkSize,
            ),
        )
        assertEquals(
            100_000L,
            YouTubeChunkPlanner.computeChunkLength(
                position = 5_142_880L,
                requestedLength = C.LENGTH_UNSET.toLong(),
                streamEndExclusive = 5_242_880L,
                chunkSizeBytes = chunkSize,
            ),
        )
        assertEquals(
            0L,
            YouTubeChunkPlanner.computeChunkLength(
                position = 5_242_880L,
                requestedLength = C.LENGTH_UNSET.toLong(),
                streamEndExclusive = 5_242_880L,
                chunkSizeBytes = chunkSize,
            ),
        )
    }

    @Test
    fun `parses valid and wildcard Content-Range headers accurately`() {
        val full = YouTubeChunkPlanner.parseContentRangeHeader("bytes 0-524287/5242880")
        assertNotNull(full)
        assertEquals(0L, full!!.start)
        assertEquals(524287L, full.endInclusive)
        assertEquals(5242880L, full.totalLength)

        val unknownTotal = YouTubeChunkPlanner.parseContentRangeHeader("BYTES 524288-1048575/*")
        assertNotNull(unknownTotal)
        assertEquals(524288L, unknownTotal!!.start)
        assertEquals(1048575L, unknownTotal.endInclusive)
        assertNull(unknownTotal.totalLength)

        assertNull(YouTubeChunkPlanner.parseContentRangeHeader("bytes 100-50/1000"))
        assertNull(YouTubeChunkPlanner.parseContentRangeHeader("invalid"))
        assertNull(YouTubeChunkPlanner.parseContentRangeHeader(null))
    }

    @Test
    fun `allows bounded retries on HTTP 403 and 410 after invalidating broken url`() {
        assertEquals(
            600L,
            YouTubeChunkPlanner.computeRetryDelayMs(
                defaultDelayMs = C.TIME_UNSET,
                httpResponseCode = 403,
                errorCount = 1,
                unsetTimeValue = C.TIME_UNSET,
            ),
        )
        assertEquals(
            1800L,
            YouTubeChunkPlanner.computeRetryDelayMs(
                defaultDelayMs = C.TIME_UNSET,
                httpResponseCode = 410,
                errorCount = 3,
                unsetTimeValue = C.TIME_UNSET,
            ),
        )
        assertEquals(
            C.TIME_UNSET,
            YouTubeChunkPlanner.computeRetryDelayMs(
                defaultDelayMs = C.TIME_UNSET,
                httpResponseCode = 403,
                errorCount = 4,
                unsetTimeValue = C.TIME_UNSET,
            ),
        )
        assertEquals(
            1000L,
            YouTubeChunkPlanner.computeRetryDelayMs(
                defaultDelayMs = 1000L,
                httpResponseCode = 503,
                errorCount = 1,
                unsetTimeValue = C.TIME_UNSET,
            ),
        )
    }
}
