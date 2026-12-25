package com.manikandan.media_jvm_ui.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.Image
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.manikandan.domain.data.model.metadata.Lyrics
import com.manikandan.domain.data.model.streams.TimeLine
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.mediaservice.handler.MediaPlayerHandler
import com.pulsemusic.media_jvm.mpv.MpvPlayer
import com.pulsemusic.media_jvm.mpv.MpvPlayerAdapter
import com.pulsemusic.media_jvm.mpv.MpvVideoFrameSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

private val mpvCleanupScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

@Composable
fun MediaPlayerViewWithUrl(
    url: String,
    modifier: Modifier,
    cropToBounds: Boolean = false,
) {
    var frameSource by remember { mutableStateOf<MpvVideoFrameSource?>(null) }
    var mpvPlayer by remember { mutableStateOf<MpvPlayer?>(null) }

    // Create ONE libmpv handle per MediaPlayerView slot and dispose cleanly off-thread with a
    // cancellation guard so rapid track switches never orphan or release handles mid-creation.
    DisposableEffect(Unit) {
        var disposed = false
        var createdPlayer: MpvPlayer? = null
        val job =
            mpvCleanupScope.launch {
                val player = MpvPlayer.create(audioOnly = false, muteAudio = true)
                if (player != null) {
                    if (disposed) {
                        player.release()
                        return@launch
                    }
                    createdPlayer = player
                    player.setLooping(true)
                    withContext(Dispatchers.Main) {
                        if (disposed) {
                            mpvCleanupScope.launch { player.release() }
                        } else {
                            mpvPlayer = player
                            frameSource = player.videoFrames
                        }
                    }
                }
            }
        onDispose {
            disposed = true
            job.cancel()
            val toRelease = mpvPlayer ?: createdPlayer
            frameSource = null
            mpvPlayer = null
            if (toRelease != null) {
                mpvCleanupScope.launch {
                    runCatching { toRelease.release() }
                }
            }
        }
    }

    // Reload URL on the existing idle-kept MpvPlayer instance cleanly on Dispatchers.IO.
    LaunchedEffect(mpvPlayer, url) {
        val player = mpvPlayer ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            player.loadFile(url, startPaused = false)
        }
    }

    // Kept out of the DisposableEffect above so flipping the flag re-scales the running video
    // instead of tearing down and re-creating the mpv handle.
    LaunchedEffect(mpvPlayer, cropToBounds) {
        mpvPlayer?.setPanscan(if (cropToBounds) 1.0 else 0.0)
    }

    Box(
        modifier
            .then(
                Modifier
                    .graphicsLayer { clip = true },
            ),
    ) {
        frameSource?.let { source ->
            MpvVideoFrames(
                source = source,
                cropToBounds = cropToBounds,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .align(Alignment.Center),
            )
        }
    }
}

/**
 * Draws the frames published by an [MpvVideoFrameSource] as a plain Compose [Image].
 */
@Composable
private fun MpvVideoFrames(
    source: MpvVideoFrameSource,
    cropToBounds: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var frame by remember(source) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(source) {
        withContext(Dispatchers.Default) {
            // The conversion copies the pixels, so keep it off the UI thread. Every emission is
            // an immutable snapshot — see [MpvVideoFrameSource.frames].
            source.frames.collect { image ->
                frame = image?.toComposeImageBitmap()
            }
        }
    }
    Box(
        modifier
            .onSizeChanged { source.setTargetSize(it.width, it.height) },
        contentAlignment = Alignment.Center,
    ) {
        frame?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = if (cropToBounds) ContentScale.Crop else ContentScale.Fit,
            )
        }
    }
}

private val RICH_SYNC_TIMESTAMP_REGEX = Regex("""<\d{2}:\d{2}\.\d{2,3}>\s*""")

/** Binary-searches sorted subtitle start timestamps for the active lyric line in O(log N) without allocating. */
private fun findActiveSubtitleIndex(
    startsMs: LongArray,
    nowMs: Long,
): Int {
    if (startsMs.isEmpty() || nowMs <= 0L || nowMs <= startsMs[0]) return -1
    var lo = 0
    var hi = startsMs.lastIndex
    var match = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (startsMs[mid] <= nowMs) {
            match = mid
            lo = mid + 1
        } else {
            hi = mid - 1
        }
    }
    if (match < 0) return -1
    val endMs = if (match < startsMs.lastIndex) startsMs[match + 1] else startsMs[match] + 60_000L
    return if (nowMs <= endMs) match else -1
}

private fun sanitizeLyricsLine(raw: String): String {
    return raw
        .replace(RICH_SYNC_TIMESTAMP_REGEX, "")
        .replace("\u25A1", "")
        .replace("\u25A0", "")
        .replace("\uFFFD", "")
        .replace("\uFEFF", "")
        .trim()
}

@Composable
fun MediaPlayerViewWithSubtitleJvm(
    modifier: Modifier,
    playerName: String,
    shouldShowSubtitle: Boolean,
    shouldScaleDownSubtitle: Boolean,
    timelineState: TimeLine,
    lyricsData: Lyrics?,
    translatedLyricsData: Lyrics?,
    mainTextStyle: TextStyle,
    translatedTextStyle: TextStyle,
    mediaPlayerHandler: MediaPlayerHandler = koinInject(),
) {
    val player: MpvPlayerAdapter = koinInject<MpvPlayerAdapter>()

    // Subtitles over the video are lyrics like any other, so they take the same audio-delay
    // correction the lyrics sheet does.
    val lyricsOffsetMs by koinInject<DataStoreManager>().lyricsOffsetMs.collectAsState(0)

    val state by mediaPlayerHandler.nowPlayingState.collectAsState()
    val videoFrames by player.currentVideoFrames.collectAsState()

    val showArtwork = videoFrames == null

    val artworkUri = state.songEntity?.thumbnails

    var currentLineIndex by rememberSaveable { mutableIntStateOf(-1) }
    var currentTranslatedLineIndex by rememberSaveable { mutableIntStateOf(-1) }

    val lineStartsMs =
        remember(lyricsData) {
            lyricsData?.lines?.map { it.startTimeMs.toLongOrNull() ?: 0L }?.toLongArray()
        }
    val translatedStartsMs =
        remember(translatedLyricsData) {
            translatedLyricsData?.lines?.map { it.startTimeMs.toLongOrNull() ?: 0L }?.toLongArray()
        }

    LaunchedEffect(key1 = timelineState, key2 = lyricsOffsetMs, key3 = lineStartsMs) {
        val starts = lineStartsMs ?: return@LaunchedEffect
        // What the ear is hearing right now, rather than where the player is.
        val nowMs = timelineState.current - lyricsOffsetMs
        if (nowMs > 0L) {
            if (starts.isNotEmpty() && nowMs <= starts[0]) {
                currentLineIndex = -1
                currentTranslatedLineIndex = -1
            } else {
                findActiveSubtitleIndex(starts, nowMs).let { idx ->
                    if (idx >= 0) currentLineIndex = idx
                }
                translatedStartsMs?.let { trStarts ->
                    findActiveSubtitleIndex(trStarts, nowMs).let { idx ->
                        if (idx >= 0) currentTranslatedLineIndex = idx
                    }
                }
            }
        } else {
            currentLineIndex = -1
            currentTranslatedLineIndex = -1
        }
    }

    Box(
        modifier =
            modifier
                .graphicsLayer { clip = true },
        contentAlignment = Alignment.Center,
    ) {
        if (showArtwork) {
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(artworkUri)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(artworkUri)
                        .crossfade(550)
                        .build(),
                contentDescription = null,
                contentScale = ContentScale.FillHeight,
                modifier =
                    Modifier
                        .fillMaxHeight()
                        .align(Alignment.Center),
            )
        } else {
            videoFrames?.let { source ->
                MpvVideoFrames(
                    source = source,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        if (lyricsData != null && shouldShowSubtitle) {
            Crossfade(
                currentLineIndex != -1,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxSize(),
            ) {
                val lines = lyricsData.lines ?: return@Crossfade
                if (it) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .padding(bottom = if (shouldScaleDownSubtitle) 10.dp else 40.dp)
                            .align(Alignment.BottomCenter),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(Modifier.fillMaxWidth(0.7f)) {
                            Column(
                                Modifier.align(Alignment.BottomCenter),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text =
                                        lines.getOrNull(currentLineIndex)?.words?.let { sanitizeLyricsLine(it) } ?: return@Crossfade,
                                    style =
                                        mainTextStyle.let { style ->
                                            if (shouldScaleDownSubtitle) {
                                                style.copy(fontSize = style.fontSize * 0.8f)
                                            } else {
                                                style
                                            }
                                        },
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier =
                                        Modifier
                                            .padding(4.dp)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                            .wrapContentWidth(),
                                )
                                Crossfade(translatedLyricsData?.lines != null, label = "") { translate ->
                                    val translateLines = translatedLyricsData?.lines ?: return@Crossfade
                                    if (translate) {
                                        Text(
                                            text = translateLines.getOrNull(currentTranslatedLineIndex)?.words?.let { sanitizeLyricsLine(it) } ?: return@Crossfade,
                                            style =
                                                translatedTextStyle.let { style ->
                                                    if (shouldScaleDownSubtitle) {
                                                        style.copy(fontSize = style.fontSize * 0.8f)
                                                    } else {
                                                        style
                                                    }
                                                },
                                            color = Color.Yellow,
                                            textAlign = TextAlign.Center,
                                            modifier =
                                                Modifier
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                                    .wrapContentWidth(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}