package org.pulsemusic.lyrics

import org.pulsemusic.lyrics.parser.parseRichSyncLyrics
import org.pulsemusic.lyrics.parser.parseSyncedLyrics
import org.pulsemusic.lyrics.parser.parseUnsyncedLyrics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LyricsMatchingAndParsingTest {

    private val client = PulseMusicLyricsClient()

    @Test
    fun testParseUnsyncedLyricsEmptyAndWhitespace() {
        val empty = parseUnsyncedLyrics("")
        assertTrue(empty.lyrics?.lines.orEmpty().isEmpty(), "Empty string should return empty lines")

        val whitespace = parseUnsyncedLyrics("   \n\t\r\n  ")
        assertTrue(whitespace.lyrics?.lines.orEmpty().isEmpty(), "Whitespace should return empty lines")
    }

    @Test
    fun testParseUnsyncedLyricsMetadataOnly() {
        val metadata = """
            [ti:Song Title]
            [ar:Artist Name]
            [al:Album Name]
            [by:LrcMaker]
            [length: 03:45]
        """.trimIndent()
        val res = parseUnsyncedLyrics(metadata)
        assertTrue(res.lyrics?.lines.orEmpty().isEmpty(), "Metadata tags only should result in empty lines")
    }

    @Test
    fun testParseSyncedLyricsMetadataOnly() {
        val metadata = """
            [ti:Song Title]
            [ar:Artist Name]
            [al:Album Name]
        """.trimIndent()
        val res = parseSyncedLyrics(metadata)
        assertTrue(res.lyrics?.lines.orEmpty().isEmpty(), "LRC with only metadata tags should produce empty lines")
    }

    @Test
    fun testParseUnsyncedLyricsValidLines() {
        val lyrics = """
            First line of the song
            Second line of the song
        """.trimIndent()
        val res = parseUnsyncedLyrics(lyrics)
        val lines = res.lyrics?.lines.orEmpty()
        assertEquals(2, lines.size)
        assertEquals("First line of the song", lines[0].words)
        assertEquals("Second line of the song", lines[1].words)
    }

    @Test
    fun testTrackMatchingPreciseRules() {
        // Single-word titles must match exactly, never as substring of unrelated words
        assertFalse(client.isTrackMatch("One", "Someone"), "One should not match Someone")
        assertFalse(client.isTrackMatch("One", "Money"), "One should not match Money")
        assertFalse(client.isTrackMatch("Run", "Hit and Run"), "Run should not match Hit and Run")
        assertFalse(client.isTrackMatch("Stay", "Stay with me"), "Stay should not match Stay with me")
        assertFalse(client.isTrackMatch("All", "Falling"), "All should not match Falling")

        // Exact cleaned titles must match
        assertTrue(client.isTrackMatch("Run", "Run"), "Exact title should match")
        assertTrue(client.isTrackMatch("Blinding Lights (Official Music Video)", "Blinding Lights"), "Cleaned video title should match")
        assertTrue(client.isTrackMatch("Bohemian Rhapsody - Remastered 2011", "Bohemian Rhapsody"), "Remastered suffix should match")
        assertTrue(client.isTrackMatch("Shape of You [Lyric Video]", "Shape of You"), "Lyric video tag should match")
    }

    @Test
    fun testArtistMatchingRules() {
        assertTrue(client.isArtistMatch("The Weeknd", "Weeknd"), "Should match artist substring/tokens")
        assertTrue(client.isArtistMatch("Taylor Swift feat. Post Malone", "Taylor Swift"), "Featured artist should match")
        assertFalse(client.isArtistMatch("The Kid LAROI", "Rihanna"), "Unrelated artists should not match")
        assertFalse(client.isArtistMatch("Coldplay", "Radiohead"), "Unrelated artists should not match")
    }

    @Test
    fun testLrcOffsetAppliedToSyncedAndRichSyncLyrics() {
        val synced =
            """
            [offset:+500]
            [00:10.50]Earlier line
            [00:12.00]Second line
            """.trimIndent()
        val syncedResult = parseSyncedLyrics(synced).lyrics?.lines.orEmpty()
        assertEquals(2, syncedResult.size)
        assertEquals("10000", syncedResult[0].startTimeMs)
        assertEquals("11500", syncedResult[1].startTimeMs)

        val rich =
            """
            [offset:-300]
            [00:10.20]<00:10.20>Hello <00:10.70>world
            """.trimIndent()
        val richResult = parseRichSyncLyrics(rich).lyrics?.lines.orEmpty()
        assertEquals(1, richResult.size)
        assertEquals("10500", richResult[0].startTimeMs)
        assertTrue(richResult[0].words?.contains("<00:10.50>Hello") == true, "Word timestamp should shift +300ms")
        assertTrue(richResult[0].words?.contains("<00:11.00>world") == true, "Second word timestamp should shift +300ms")
    }

    @Test
    fun testLyricaEndpointCandidatesPrioritizeHealthyMirrorAndSupportCustomUrl() {
        val lyricsApi = PulseMusicLyrics()
        val defaults = lyricsApi.lyricaEndpointCandidates()
        assertEquals(
            listOf(
                "https://pulsemusic-landing.vercel.app/api/lyrica",
                "https://pulsemusic-75581-main.netlify.app/api/lyrica",
            ),
            defaults,
        )
        assertEquals(
            listOf("https://custom.example.com/lyrica"),
            lyricsApi.lyricaEndpointCandidates(" https://custom.example.com/lyrica/ "),
        )
    }
}
