package com.manikandan.common

/**
 * Pure playback stall and premature-EOF heuristics shared by Android (Media3) and Desktop (mpv).
 *
 * Centralizing these thresholds keeps mid-stream truncation recovery and silent-freeze detection
 * consistent across platforms while avoiding infinite retry loops on genuinely finished tracks.
 */
object PlaybackRecoveryHeuristics {
    /** Shortest track duration (45s) eligible for premature-EOF detection. */
    const val MIN_DURATION_FOR_PREMATURE_END_MS = 45_000L

    /** Minimum played position (5s) required before treating an EOF as mid-track truncation. */
    const val MIN_POSITION_FOR_PREMATURE_END_MS = 5_000L

    /** Minimum remaining duration (12s) required to classify an early EOF as premature. */
    const val MIN_REMAINING_FOR_PREMATURE_END_MS = 12_000L

    /** Upper progress threshold (96%) for premature EOF so trailing silence/outros end cleanly. */
    const val MAX_PREMATURE_END_PROGRESS_PERCENT = 96L

    /** Maximum premature-EOF recovery reloads allowed per single track. */
    const val MAX_PREMATURE_END_RECOVERIES = 3

    /** Maximum source/stall error retries permitted per single track. */
    const val MAX_STREAM_ERROR_RETRIES = 4

    /** Elapsed frozen duration while playing before triggering silent-stall recovery. */
    const val SILENT_STALL_TIMEOUT_MS = 12_000L

    /**
     * Returns true when a stream ended noticeably earlier than [expectedDurationMs], indicating
     * an upstream TCP/HTTP truncation rather than genuine track completion.
     */
    fun isPrematureTrackEnd(
        positionMs: Long,
        expectedDurationMs: Long,
        isCrossfading: Boolean,
        playWhenReady: Boolean,
    ): Boolean {
        if (isCrossfading || !playWhenReady) return false
        if (expectedDurationMs < MIN_DURATION_FOR_PREMATURE_END_MS) return false
        if (positionMs < MIN_POSITION_FOR_PREMATURE_END_MS) return false
        val remainingMs = expectedDurationMs - positionMs
        if (remainingMs < MIN_REMAINING_FOR_PREMATURE_END_MS) return false
        return positionMs * 100L < expectedDurationMs * MAX_PREMATURE_END_PROGRESS_PERCENT
    }

    /**
     * Returns true when the playback position has stopped advancing for at least
     * [SILENT_STALL_TIMEOUT_MS] while the track is expected to be playing well before its end.
     */
    fun isPositionStalledSilently(
        positionMs: Long,
        durationMs: Long,
        stalledDurationMs: Long,
        isPlayingIntended: Boolean,
        isCrossfading: Boolean,
    ): Boolean {
        if (isCrossfading || !isPlayingIntended) return false
        if (stalledDurationMs < SILENT_STALL_TIMEOUT_MS) return false
        if (positionMs < 0L) return false
        if (durationMs > 0L && positionMs >= durationMs - 2_000L) return false
        return true
    }
}
