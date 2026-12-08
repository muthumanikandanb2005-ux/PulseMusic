package com.manikandan.common

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaybackRecoveryHeuristicsTest {
    @Test
    fun `5 minute song truncated at 3 to 4 minutes is flagged premature`() {
        val fiveMinMs = 300_000L
        assertTrue(
            PlaybackRecoveryHeuristics.isPrematureTrackEnd(
                positionMs = 195_000L, // 3m 15s
                expectedDurationMs = fiveMinMs,
                isCrossfading = false,
                playWhenReady = true,
            ),
        )
        assertTrue(
            PlaybackRecoveryHeuristics.isPrematureTrackEnd(
                positionMs = 240_000L, // 4m 00s
                expectedDurationMs = fiveMinMs,
                isCrossfading = false,
                playWhenReady = true,
            ),
        )
    }

    @Test
    fun `track ending within normal tail margin or crossfading is not flagged premature`() {
        val fiveMinMs = 300_000L
        // Last 5 seconds (< 12s remaining & > 96% complete)
        assertFalse(
            PlaybackRecoveryHeuristics.isPrematureTrackEnd(
                positionMs = 295_000L,
                expectedDurationMs = fiveMinMs,
                isCrossfading = false,
                playWhenReady = true,
            ),
        )
        // Within 12s margin even if ratio < 96% on a shorter 60s track (50s / 60s -> 10s left)
        assertFalse(
            PlaybackRecoveryHeuristics.isPrematureTrackEnd(
                positionMs = 50_000L,
                expectedDurationMs = 60_000L,
                isCrossfading = false,
                playWhenReady = true,
            ),
        )
        // Crossfading or paused should never recover on EOF
        assertFalse(
            PlaybackRecoveryHeuristics.isPrematureTrackEnd(
                positionMs = 210_000L,
                expectedDurationMs = fiveMinMs,
                isCrossfading = true,
                playWhenReady = true,
            ),
        )
        assertFalse(
            PlaybackRecoveryHeuristics.isPrematureTrackEnd(
                positionMs = 210_000L,
                expectedDurationMs = fiveMinMs,
                isCrossfading = false,
                playWhenReady = false,
            ),
        )
    }

    @Test
    fun `short clips under threshold do not trigger premature EOF recovery`() {
        assertFalse(
            PlaybackRecoveryHeuristics.isPrematureTrackEnd(
                positionMs = 10_000L,
                expectedDurationMs = 30_000L,
                isCrossfading = false,
                playWhenReady = true,
            ),
        )
    }

    @Test
    fun `silent stall triggers only after timeout away from track end`() {
        val fiveMinMs = 300_000L
        assertFalse(
            PlaybackRecoveryHeuristics.isPositionStalledSilently(
                positionMs = 200_000L,
                durationMs = fiveMinMs,
                stalledDurationMs = 5_000L,
                isPlayingIntended = true,
                isCrossfading = false,
            ),
        )
        assertTrue(
            PlaybackRecoveryHeuristics.isPositionStalledSilently(
                positionMs = 200_000L,
                durationMs = fiveMinMs,
                stalledDurationMs = PlaybackRecoveryHeuristics.SILENT_STALL_TIMEOUT_MS,
                isPlayingIntended = true,
                isCrossfading = false,
            ),
        )
        // Near very end of track (last 1.5s) does not force a stall reload
        assertFalse(
            PlaybackRecoveryHeuristics.isPositionStalledSilently(
                positionMs = 298_500L,
                durationMs = fiveMinMs,
                stalledDurationMs = PlaybackRecoveryHeuristics.SILENT_STALL_TIMEOUT_MS,
                isPlayingIntended = true,
                isCrossfading = false,
            ),
        )
        // Paused or crossfading does not trigger stall reload
        assertFalse(
            PlaybackRecoveryHeuristics.isPositionStalledSilently(
                positionMs = 200_000L,
                durationMs = fiveMinMs,
                stalledDurationMs = PlaybackRecoveryHeuristics.SILENT_STALL_TIMEOUT_MS,
                isPlayingIntended = false,
                isCrossfading = false,
            ),
        )
    }
}
