package com.manikandan.domain.data.model.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UpdateDataTest {

    @Test
    fun summaryLinesPreferStructuredChangelogAndStripFormatting() {
        val update = UpdateData(
            tagName = "v4.2.13",
            releaseTime = "2026-12-23T15:30:00Z",
            title = "Pulse Music v4.2.13 - Canvas Fixes & Material Expressive",
            body = "- **Ignored Body Line**",
            changelog = listOf(
                "- Canvas Video Fixes: Smooth Android & Desktop switching",
                "**Material 3 Expressive**: Wavy progress bars and morphing loaders",
                "OTA Notification Changelog: Full release notes inside notifications",
            ),
        )

        val lines = update.summaryLines(maxLines = 5)
        assertEquals(3, lines.size)
        assertEquals("Canvas Video Fixes: Smooth Android & Desktop switching", lines[0])
        assertEquals("Material 3 Expressive: Wavy progress bars and morphing loaders", lines[1])

        val summary = update.formatNotificationSummary(maxLines = 3)
        assertTrue(summary.contains("• Canvas Video Fixes"))
        assertTrue(summary.contains("• Material 3 Expressive"))
        assertEquals("Pulse Music v4.2.13 - Canvas Fixes & Material Expressive", update.displayTitle())
    }

    @Test
    fun summaryLinesFallBackToMarkdownBulletsWhenChangelogEmpty() {
        val update = UpdateData(
            tagName = "v4.2.13",
            releaseTime = "2026-12-23T15:30:00Z",
            body = """
                # Pulse Music v4.2.13

                Official multi-platform release and global OTA update for Android and Desktop.

                ---

                - **Canvas Fix**: Removed `alpha = 0f` gate in `MediaPlayerView`
                - **Synced Lyrics**: Added [Lyrica AI](https://example.com) English translation
            """.trimIndent(),
        )

        val lines = update.summaryLines(maxLines = 4)
        assertEquals(
            listOf(
                "Canvas Fix: Removed alpha = 0f gate in MediaPlayerView",
                "Synced Lyrics: Added Lyrica AI English translation",
            ),
            lines,
        )
    }
}
