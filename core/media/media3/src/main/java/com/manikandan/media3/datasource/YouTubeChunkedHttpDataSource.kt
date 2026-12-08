package com.manikandan.media3.datasource

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import com.manikandan.logger.Logger
import java.io.IOException
import java.io.InterruptedIOException

private const val TAG = "YouTubeChunkDataSource"

/**
 * Pure range-planning and URL classification logic for [YouTubeChunkedHttpDataSource].
 * Kept independent of Android framework classes so every edge case can be JVM-unit-tested.
 */
internal object YouTubeChunkPlanner {
    /** 512 KB per HTTP Range request prevents YouTube unchunked throttling and long idle TCP drops. */
    const val DEFAULT_CHUNK_SIZE_BYTES = 512L * 1024L
    const val MAX_IN_PLACE_CHUNK_RETRIES = 2

    private val CONTENT_RANGE_REGEX = Regex("""bytes\s+(\d+)-(\d+)/(\d+|\*)""", RegexOption.IGNORE_CASE)

    data class ContentRangeInfo(
        val start: Long,
        val endInclusive: Long,
        val totalLength: Long?,
    )

    fun isYouTubeMediaHost(
        host: String?,
        pathAndQuery: String?,
    ): Boolean {
        if (host.isNullOrBlank()) return false
        val normalizedHost = host.lowercase()
        val isGoogleVideo = normalizedHost == "googlevideo.com" || normalizedHost.endsWith(".googlevideo.com")
        if (!isGoogleVideo) return false

        val normalizedPath = pathAndQuery.orEmpty().lowercase()
        if (normalizedPath.contains(".m3u8") ||
            normalizedPath.contains(".mpd") ||
            normalizedPath.contains("/api/manifest/")
        ) {
            return false
        }
        return true
    }

    fun shouldChunkRequest(
        host: String?,
        pathAndQuery: String?,
        dataSpecLength: Long,
        hasExplicitRangeHeader: Boolean,
        hasRangeQueryParam: Boolean,
        chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES,
    ): Boolean {
        if (hasExplicitRangeHeader || hasRangeQueryParam) return false
        if (!isYouTubeMediaHost(host, pathAndQuery)) return false
        return dataSpecLength == C.LENGTH_UNSET.toLong() || dataSpecLength > chunkSizeBytes
    }

    fun computeChunkLength(
        position: Long,
        requestedLength: Long,
        streamEndExclusive: Long,
        chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES,
    ): Long {
        if (streamEndExclusive > 0L) {
            val remaining = (streamEndExclusive - position).coerceAtLeast(0L)
            return minOf(remaining, chunkSizeBytes)
        }
        if (requestedLength > 0L) {
            return minOf(requestedLength, chunkSizeBytes)
        }
        return chunkSizeBytes
    }

    fun parseContentRangeHeader(headerValue: String?): ContentRangeInfo? {
        if (headerValue.isNullOrBlank()) return null
        val match = CONTENT_RANGE_REGEX.find(headerValue.trim()) ?: return null
        val start = match.groupValues[1].toLongOrNull() ?: return null
        val end = match.groupValues[2].toLongOrNull() ?: return null
        if (end < start) return null
        val totalRaw = match.groupValues[3]
        val total = if (totalRaw == "*") null else totalRaw.toLongOrNull()
        if (total != null && total <= 0L) return null
        return ContentRangeInfo(start = start, endInclusive = end, totalLength = total)
    }

    fun isAuthOrGoneResponse(responseCode: Int): Boolean =
        responseCode == 403 || responseCode == 410

    fun computeRetryDelayMs(
        defaultDelayMs: Long,
        httpResponseCode: Int?,
        errorCount: Int,
        unsetTimeValue: Long,
    ): Long {
        if (defaultDelayMs != unsetTimeValue) return defaultDelayMs
        if (httpResponseCode != null &&
            (httpResponseCode == 403 || httpResponseCode == 410 || httpResponseCode == 429) &&
            errorCount <= 3
        ) {
            return (errorCount * 600L).coerceAtMost(2_000L)
        }
        return unsetTimeValue
    }
}

/**
 * Wraps an [HttpDataSource] so `googlevideo.com` progressive streams are fetched in bounded 512 KB
 * HTTP Range chunks instead of a single long-lived unbounded GET.
 *
 * Benefits:
 * - Avoids YouTube's single-GET bandwidth throttling and carrier/router NAT drops after 3-4 min.
 * - Preserves full resource total size (`Content-Range` total) for `SimpleCache` and extractors.
 * - Retries transient mid-chunk socket errors/truncations in-place at exact byte offsets.
 * - Never masks premature EOF as `C.RESULT_END_OF_INPUT` (throws [IOException] after invalidating
 *   the stale stream URL so ExoPlayer cleanly re-resolves a fresh URL mid-playback).
 */
@UnstableApi
internal class YouTubeChunkedHttpDataSource(
    private val upstream: HttpDataSource,
    private val chunkSizeBytes: Long = YouTubeChunkPlanner.DEFAULT_CHUNK_SIZE_BYTES,
    private val onStreamBroken: (mediaKey: String) -> Unit = {},
) : BaseDataSource(/* isNetwork= */ true) {
    private var activeDataSpec: DataSpec? = null
    private var opened = false
    private var upstreamOpened = false
    private var chunkMode = false

    private var currentPos = 0L
    private var requestedLength = C.LENGTH_UNSET.toLong()
    private var streamEndExclusive = C.LENGTH_UNSET.toLong()
    private var bytesRemaining = C.LENGTH_UNSET.toLong()
    private var currentChunkRemaining = C.LENGTH_UNSET.toLong()
    private var currentChunkPlannedLen = 0L
    private var currentChunkTotalRead = 0L
    private var inPlaceRetries = 0

    override fun open(dataSpec: DataSpec): Long {
        activeDataSpec = dataSpec
        currentPos = dataSpec.position
        requestedLength = dataSpec.length
        streamEndExclusive =
            if (requestedLength != C.LENGTH_UNSET.toLong()) currentPos + requestedLength else C.LENGTH_UNSET.toLong()
        bytesRemaining = requestedLength
        currentChunkRemaining = C.LENGTH_UNSET.toLong()
        currentChunkPlannedLen = 0L
        currentChunkTotalRead = 0L
        inPlaceRetries = 0

        val pathAndQuery =
            buildString {
                append(dataSpec.uri.path.orEmpty())
                dataSpec.uri.encodedQuery?.let { query ->
                    append('?')
                    append(query)
                }
            }
        val hasExplicitRangeHeader = dataSpec.httpRequestHeaders.keys.any { it.equals("Range", ignoreCase = true) }
        val hasRangeQueryParam = dataSpec.uri.getQueryParameter("range") != null

        val shouldChunk =
            YouTubeChunkPlanner.shouldChunkRequest(
                host = dataSpec.uri.host,
                pathAndQuery = pathAndQuery,
                dataSpecLength = requestedLength,
                hasExplicitRangeHeader = hasExplicitRangeHeader,
                hasRangeQueryParam = hasRangeQueryParam,
                chunkSizeBytes = chunkSizeBytes,
            )

        transferInitializing(dataSpec)

        if (!shouldChunk) {
            chunkMode = false
            val openedLength = openUpstreamSpec(dataSpec, dataSpec.key)
            bytesRemaining = openedLength
            if (openedLength != C.LENGTH_UNSET.toLong() && streamEndExclusive == C.LENGTH_UNSET.toLong()) {
                streamEndExclusive = currentPos + openedLength
            }
            opened = true
            transferStarted(dataSpec)
            return bytesRemaining
        }

        openNextChunkLocked(dataSpec = dataSpec, isInitialOpen = true)
        opened = true
        transferStarted(dataSpec)
        return bytesRemaining
    }

    override fun read(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
        val origSpec = activeDataSpec ?: return C.RESULT_END_OF_INPUT

        while (true) {
            if (bytesRemaining == 0L) {
                return C.RESULT_END_OF_INPUT
            }
            if (chunkMode && currentChunkRemaining == 0L) {
                if (streamEndExclusive > 0L && currentPos >= streamEndExclusive) {
                    bytesRemaining = 0L
                    return C.RESULT_END_OF_INPUT
                }
                closeUpstreamQuietly()
                val hasMore = openNextChunkOrHandleEof(origSpec)
                if (!hasMore) {
                    bytesRemaining = 0L
                    return C.RESULT_END_OF_INPUT
                }
            }

            val maxToRead =
                when {
                    !chunkMode && bytesRemaining > 0L -> minOf(length.toLong(), bytesRemaining).toInt()
                    chunkMode && currentChunkRemaining > 0L -> minOf(length.toLong(), currentChunkRemaining).toInt()
                    chunkMode && bytesRemaining > 0L -> minOf(length.toLong(), bytesRemaining).toInt()
                    else -> length
                }

            val readResult =
                try {
                    upstream.read(buffer, offset, maxToRead)
                } catch (e: IOException) {
                    if (!handleMidStreamException(origSpec, e)) {
                        bytesRemaining = 0L
                        return C.RESULT_END_OF_INPUT
                    }
                    continue
                }

            if (readResult > 0) {
                currentPos += readResult
                currentChunkTotalRead += readResult
                if (bytesRemaining > 0L) {
                    bytesRemaining = (bytesRemaining - readResult).coerceAtLeast(0L)
                }
                if (currentChunkRemaining > 0L) {
                    currentChunkRemaining = (currentChunkRemaining - readResult).coerceAtLeast(0L)
                }
                inPlaceRetries = 0
                bytesTransferred(readResult)
                return readResult
            }

            if (readResult == C.RESULT_END_OF_INPUT) {
                if (streamEndExclusive > 0L && currentPos >= streamEndExclusive) {
                    bytesRemaining = 0L
                    return C.RESULT_END_OF_INPUT
                }
                if (chunkMode && currentChunkTotalRead >= currentChunkPlannedLen && currentChunkPlannedLen > 0L) {
                    closeUpstreamQuietly()
                    val hasMore = openNextChunkOrHandleEof(origSpec)
                    if (!hasMore) {
                        bytesRemaining = 0L
                        return C.RESULT_END_OF_INPUT
                    }
                    continue
                }
                val expectedKnownEnd = streamEndExclusive > 0L && currentPos < streamEndExclusive
                val truncatedChunk = chunkMode && currentChunkPlannedLen > 0L && currentChunkTotalRead < currentChunkPlannedLen
                if (expectedKnownEnd || truncatedChunk) {
                    if (!handlePrematureEof(origSpec)) {
                        bytesRemaining = 0L
                        return C.RESULT_END_OF_INPUT
                    }
                    continue
                }
                bytesRemaining = 0L
                return C.RESULT_END_OF_INPUT
            }
        }
    }

    override fun getUri(): Uri? = if (upstreamOpened) upstream.uri else activeDataSpec?.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        activeDataSpec = null
        try {
            closeUpstreamQuietly()
        } finally {
            if (opened) {
                opened = false
                transferEnded()
            }
        }
    }

    private fun openUpstreamSpec(
        spec: DataSpec,
        mediaKey: String?,
    ): Long =
        try {
            val length = upstream.open(spec)
            upstreamOpened = true
            length
        } catch (e: HttpDataSource.InvalidResponseCodeException) {
            if (YouTubeChunkPlanner.isAuthOrGoneResponse(e.responseCode)) {
                notifyStreamBroken(mediaKey)
            }
            throw e
        } catch (e: IOException) {
            if (spec.position > 0L) {
                notifyStreamBroken(mediaKey)
            }
            throw e
        }

    private fun openNextChunkLocked(
        dataSpec: DataSpec,
        isInitialOpen: Boolean,
    ): Boolean {
        val nextChunkLen =
            YouTubeChunkPlanner.computeChunkLength(
                position = currentPos,
                requestedLength = requestedLength,
                streamEndExclusive = streamEndExclusive,
                chunkSizeBytes = chunkSizeBytes,
            )
        if (nextChunkLen <= 0L) {
            bytesRemaining = 0L
            return false
        }

        val chunkSpec =
            dataSpec
                .buildUpon()
                .setPosition(currentPos)
                .setLength(nextChunkLen)
                .build()

        val openedLen =
            try {
                upstream.open(chunkSpec).also { upstreamOpened = true }
            } catch (e: HttpDataSource.InvalidResponseCodeException) {
                // HTTP 416 after completing a prior full chunk with unknown total length means clean EOF.
                if (!isInitialOpen && e.responseCode == 416 && streamEndExclusive == C.LENGTH_UNSET.toLong()) {
                    return false
                }
                if (YouTubeChunkPlanner.isAuthOrGoneResponse(e.responseCode)) {
                    notifyStreamBroken(dataSpec.key)
                }
                throw e
            }

        val contentRangeHeader =
            upstream.responseHeaders.entries
                .firstOrNull { it.key.equals("Content-Range", ignoreCase = true) }
                ?.value
                ?.firstOrNull()
        val rangeInfo = YouTubeChunkPlanner.parseContentRangeHeader(contentRangeHeader)

        if (rangeInfo != null) {
            chunkMode = true
            currentChunkPlannedLen = nextChunkLen
            currentChunkTotalRead = 0L
            currentChunkRemaining =
                if (openedLen != C.LENGTH_UNSET.toLong()) minOf(openedLen, nextChunkLen) else nextChunkLen

            val totalLen = rangeInfo.totalLength
            if (totalLen != null) {
                val boundedEnd =
                    if (requestedLength != C.LENGTH_UNSET.toLong()) {
                        minOf(totalLen, dataSpec.position + requestedLength)
                    } else {
                        totalLen
                    }
                streamEndExclusive = boundedEnd
                bytesRemaining = (boundedEnd - currentPos).coerceAtLeast(0L)
            } else if (requestedLength != C.LENGTH_UNSET.toLong()) {
                streamEndExclusive = dataSpec.position + requestedLength
                bytesRemaining = (streamEndExclusive - currentPos).coerceAtLeast(0L)
            } else if (openedLen != C.LENGTH_UNSET.toLong() && openedLen < nextChunkLen) {
                // Server returned fewer bytes than requested on the final tail slice.
                streamEndExclusive = currentPos + openedLen
                bytesRemaining = openedLen
            } else {
                bytesRemaining = C.LENGTH_UNSET.toLong()
            }
        } else {
            // Upstream ignored Range and returned 200 OK full stream.
            chunkMode = false
            currentChunkPlannedLen = 0L
            currentChunkTotalRead = 0L
            currentChunkRemaining = openedLen
            bytesRemaining = openedLen
            if (openedLen != C.LENGTH_UNSET.toLong() && streamEndExclusive == C.LENGTH_UNSET.toLong()) {
                streamEndExclusive = currentPos + openedLen
            }
        }
        return true
    }

    private fun openNextChunkOrHandleEof(origSpec: DataSpec): Boolean =
        try {
            openNextChunkLocked(dataSpec = origSpec, isInitialOpen = false)
        } catch (e: IOException) {
            handleMidStreamRecovery(origSpec, e, reason = "chunk open error")
        }

    private fun handleMidStreamException(
        origSpec: DataSpec,
        cause: IOException,
    ): Boolean = handleMidStreamRecovery(origSpec, cause, reason = cause.javaClass.simpleName)

    private fun handlePrematureEof(origSpec: DataSpec): Boolean =
        handleMidStreamRecovery(
            origSpec,
            IOException("Premature EOF at byte $currentPos of $streamEndExclusive"),
            reason = "premature EOF",
        )

    private fun handleMidStreamRecovery(
        origSpec: DataSpec,
        initialCause: IOException,
        reason: String,
    ): Boolean {
        closeUpstreamQuietly()
        if (initialCause is HttpDataSource.InvalidResponseCodeException &&
            YouTubeChunkPlanner.isAuthOrGoneResponse(initialCause.responseCode)
        ) {
            notifyStreamBroken(origSpec.key)
            throw initialCause
        }
        var lastError: IOException = initialCause
        while (inPlaceRetries < YouTubeChunkPlanner.MAX_IN_PLACE_CHUNK_RETRIES) {
            inPlaceRetries++
            Logger.w(
                TAG,
                "Recovering stream ($reason) at pos=$currentPos/$streamEndExclusive, retry $inPlaceRetries/${YouTubeChunkPlanner.MAX_IN_PLACE_CHUNK_RETRIES}",
            )
            sleepBackoff(inPlaceRetries)
            try {
                return reopenAtCurrentPosition(origSpec)
            } catch (e: HttpDataSource.InvalidResponseCodeException) {
                if (YouTubeChunkPlanner.isAuthOrGoneResponse(e.responseCode)) {
                    notifyStreamBroken(origSpec.key)
                    throw e
                }
                lastError = e
            } catch (e: IOException) {
                closeUpstreamQuietly()
                lastError = e
            }
        }
        notifyStreamBroken(origSpec.key)
        throw lastError
    }

    private fun reopenAtCurrentPosition(origSpec: DataSpec): Boolean {
        if (chunkMode) {
            return openNextChunkLocked(dataSpec = origSpec, isInitialOpen = false)
        }
        val remainingToRequest =
            if (streamEndExclusive > 0L) (streamEndExclusive - currentPos).coerceAtLeast(1L) else C.LENGTH_UNSET.toLong()
        val resumeSpec =
            origSpec
                .buildUpon()
                .setPosition(currentPos)
                .setLength(remainingToRequest)
                .build()
        val openedLen = openUpstreamSpec(resumeSpec, origSpec.key)
        currentChunkRemaining = openedLen
        bytesRemaining =
            if (streamEndExclusive > 0L) {
                (streamEndExclusive - currentPos).coerceAtLeast(0L)
            } else {
                openedLen
            }
        return true
    }

    private fun sleepBackoff(attempt: Int) {
        try {
            Thread.sleep(150L * attempt)
        } catch (ie: InterruptedException) {
            Thread.currentThread().interrupt()
            throw InterruptedIOException("Interrupted during mid-stream recovery")
        }
    }

    private fun notifyStreamBroken(mediaKey: String?) {
        if (!mediaKey.isNullOrBlank()) {
            onStreamBroken(mediaKey)
        }
    }

    private fun closeUpstreamQuietly() {
        if (upstreamOpened) {
            upstreamOpened = false
            try {
                upstream.close()
            } catch (e: IOException) {
                Logger.w(TAG, "Ignoring upstream close error: ${e.message}")
            }
        }
    }

    class Factory(
        private val upstreamFactory: HttpDataSource.Factory,
        private val chunkSizeBytes: Long = YouTubeChunkPlanner.DEFAULT_CHUNK_SIZE_BYTES,
        private val onStreamBroken: (mediaKey: String) -> Unit = {},
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            YouTubeChunkedHttpDataSource(
                upstream = upstreamFactory.createDataSource(),
                chunkSizeBytes = chunkSizeBytes,
                onStreamBroken = onStreamBroken,
            )
    }
}
