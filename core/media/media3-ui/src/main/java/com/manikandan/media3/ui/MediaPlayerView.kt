package com.manikandan.media3.ui

import android.app.PictureInPictureParams
import android.content.Context
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.FileDataSource
import androidx.media3.datasource.cache.CacheDataSink
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import androidx.media3.ui.compose.modifiers.resizeWithContentScale
import androidx.media3.ui.compose.state.rememberPresentationState
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.manikandan.common.Config
import com.manikandan.domain.data.model.metadata.Lyrics
import com.manikandan.domain.data.model.streams.TimeLine
import com.manikandan.domain.data.model.ui.ScreenSizeInfo
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.logger.Logger
import com.manikandan.media3.ui.extension.KeepScreenOn
import org.koin.compose.koinInject
import org.koin.core.qualifier.named
import kotlin.math.roundToInt

private val RICH_SYNC_TIMESTAMP_REGEX = Regex("""<\d{2}:\d{2}\.\d{2,3}>\s*""")

@androidx.annotation.OptIn(UnstableApi::class)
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
fun MediaPlayerView(
    modifier: Modifier = Modifier,
    context: Context,
    density: Density,
    url: String,
    screenSize: ScreenSizeInfo,
    cropToBounds: Boolean = false,
) {
    val canvasCache: SimpleCache = koinInject<SimpleCache>(named(Config.CANVAS_CACHE))

    var widthPx by rememberSaveable {
        mutableIntStateOf(screenSize.wPX)
    }

    var keepScreenOn by rememberSaveable {
        mutableStateOf(false)
    }

    val httpDataSourceFactory =
        remember {
            DefaultHttpDataSource.Factory()
                .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .setAllowCrossProtocolRedirects(true)
                .setKeepPostFor302Redirects(true)
                .setConnectTimeoutMs(10000)
                .setReadTimeoutMs(10000)
        }
    val upstreamFactory = remember { DefaultDataSource.Factory(context, httpDataSourceFactory) }

    val directSourceFactory =
        remember(upstreamFactory) {
            DefaultMediaSourceFactory(upstreamFactory)
        }
    val cachedSourceFactory =
        remember(canvasCache, upstreamFactory) {
            val cacheSink =
                CacheDataSink
                    .Factory()
                    .setCache(canvasCache)
            val downStreamFactory = FileDataSource.Factory()
            val cacheDataSourceFactory =
                CacheDataSource
                    .Factory()
                    .setCache(canvasCache)
                    .setCacheWriteDataSinkFactory(cacheSink)
                    .setCacheReadDataSourceFactory(downStreamFactory)
                    .setUpstreamDataSourceFactory(upstreamFactory)
                    .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
            DefaultMediaSourceFactory(cacheDataSourceFactory)
        }
    val hlsSourceFactory =
        remember(upstreamFactory) {
            HlsMediaSource.Factory(upstreamFactory).setAllowChunklessPreparation(true)
        }

    // Create MediaItem + explicit MediaSource so HLS (.m3u8) and ephemeral YouTube googlevideo
    // streams bypass SimpleCache cleanly while permanent canvas assets benefit from caching.
    val isHlsUrl = url.contains(".m3u8", ignoreCase = true)
    val bypassCache = isHlsUrl || url.contains("googlevideo.com", ignoreCase = true)
    val mediaItem =
        remember(url) {
            val builder = MediaItem.Builder().setUri(url)
            if (isHlsUrl) {
                builder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_M3U8)
            } else if (
                url.contains(".mp4", ignoreCase = true) ||
                url.contains("mime=video%2Fmp4", ignoreCase = true) ||
                url.contains("mime=video/mp4", ignoreCase = true)
            ) {
                builder.setMimeType(androidx.media3.common.MimeTypes.VIDEO_MP4)
            }
            builder.build()
        }
    val latestMediaItem by rememberUpdatedState(mediaItem)
    val latestUrl by rememberUpdatedState(url)

    // Initialize ExoPlayer ONCE for the lifetime of this MediaPlayerView slot.
    // Audio focus & audio track decoding are explicitly disabled so silent background canvas
    // playback never competes with MAIN_PLAYER's audio pipeline or stalls on muxed audio tracks.
    val exoPlayer =
        remember {
            ExoPlayer
                .Builder(context)
                .setAudioAttributes(
                    AudioAttributes
                        .Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    false,
                ).setHandleAudioBecomingNoisy(false)
                .setLoadControl(
                    DefaultLoadControl
                        .Builder()
                        .setBufferDurationsMs(2_500, 15_000, 250, 500)
                        .setPrioritizeTimeOverSizeThresholds(true)
                        .build(),
                ).setMediaSourceFactory(cachedSourceFactory)
                .build()
                .apply {
                    volume = 0f // Canvas video is a silent looping visual background
                    videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
                    trackSelectionParameters =
                        trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                            .build()
                }
        }

    val playerListener =
        remember(exoPlayer, directSourceFactory, hlsSourceFactory) {
            object : Player.Listener {
                private var lastRetriedUrl: String? = null

                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    super.onVideoSizeChanged(videoSize)
                    Logger.w("MediaPlayerView", "Video size changed: ${videoSize.width} / ${videoSize.height}")
                    if (videoSize.width != 0 && videoSize.height != 0) {
                        val h = (videoSize.width.toFloat() / videoSize.height) * screenSize.hPX
                        widthPx = h.roundToInt()
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    super.onIsPlayingChanged(isPlaying)
                    keepScreenOn = isPlaying
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    super.onPlaybackStateChanged(playbackState)
                    if (playbackState == Player.STATE_ENDED) {
                        exoPlayer.seekTo(0L)
                        exoPlayer.playWhenReady = true
                        exoPlayer.play()
                    }
                }

                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    super.onPlayerError(error)
                    val curUrl = latestUrl
                    Logger.e("MediaPlayerView", "Canvas ExoPlayer error for $curUrl: ${error.message}", error)
                    if (lastRetriedUrl != curUrl) {
                        lastRetriedUrl = curUrl
                        try {
                            val item = latestMediaItem
                            val fallbackSource: MediaSource =
                                if (curUrl.contains(".m3u8", ignoreCase = true)) {
                                    hlsSourceFactory.createMediaSource(item)
                                } else {
                                    directSourceFactory.createMediaSource(item)
                                }
                            exoPlayer.setMediaSource(fallbackSource, true)
                            exoPlayer.repeatMode = Player.REPEAT_MODE_ONE
                            exoPlayer.playWhenReady = true
                            exoPlayer.prepare()
                            exoPlayer.play()
                        } catch (e: Exception) {
                            Logger.e("MediaPlayerView", "Direct stream retry failed: ${e.message}")
                        }
                    }
                }
            }
        }

    // Attach listener BEFORE launching media preparation; release ONLY when leaving composition.
    DisposableEffect(exoPlayer) {
        exoPlayer.addListener(playerListener)
        onDispose {
            exoPlayer.removeListener(playerListener)
            exoPlayer.release()
        }
    }

    // Switch media cleanly via setMediaSource(resetPosition=true) without stop() teardown.
    LaunchedEffect(mediaItem) {
        val source: MediaSource =
            when {
                isHlsUrl -> hlsSourceFactory.createMediaSource(mediaItem)
                bypassCache -> directSourceFactory.createMediaSource(mediaItem)
                else -> cachedSourceFactory.createMediaSource(mediaItem)
            }
        exoPlayer.setMediaSource(source, true)
        exoPlayer.repeatMode = Player.REPEAT_MODE_ONE
        exoPlayer.playWhenReady = true
        exoPlayer.prepare()
        exoPlayer.play()
    }

    if (keepScreenOn) {
        KeepScreenOn()
    }

    val presentationState = rememberPresentationState(exoPlayer)
    val videoSizeDp = presentationState.videoSizeDp
    val hasValidVideoSize =
        videoSizeDp != null &&
            !videoSizeDp.width.isNaN() &&
            !videoSizeDp.height.isNaN() &&
            videoSizeDp.width > 0f &&
            videoSizeDp.height > 0f

    if (cropToBounds) {
        // Center scale-to-cover (ContentScale.Crop) into whatever frame the caller gives us.
        // Guard resizeWithContentScale until videoSizeDp is resolved so TextureView stays
        // non-zero on frame 0 and attaches reliably to MediaCodec.
        Box(
            modifier = modifier.graphicsLayer { clip = true },
            contentAlignment = Alignment.Center,
        ) {
            PlayerSurface(
                player = exoPlayer,
                surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (hasValidVideoSize) {
                                Modifier.resizeWithContentScale(
                                    contentScale = ContentScale.Crop,
                                    sourceSizeDp = videoSizeDp,
                                )
                            } else {
                                Modifier
                            },
                        ),
            )
        }
    } else {
        Box(
            modifier = modifier.graphicsLayer { clip = true },
            contentAlignment = Alignment.Center,
        ) {
            PlayerSurface(
                player = exoPlayer,
                surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                modifier =
                    Modifier
                        .fillMaxHeight()
                        .width(with(density) { widthPx.toDp() })
                        .align(Alignment.Center),
            )
        }
    }
}

@Composable
@androidx.annotation.OptIn(UnstableApi::class)
fun MediaPlayerViewWithSubtitle(
    modifier: Modifier = Modifier,
    context: Context,
    activity: ComponentActivity,
    playerName: String,
    shouldPip: Boolean = false,
    shouldShowSubtitle: Boolean,
    shouldScaleDownSubtitle: Boolean = false,
    isInPipMode: Boolean,
    timelineState: TimeLine,
    lyricsData: Lyrics? = null,
    translatedLyricsData: Lyrics? = null,
    mainTextStyle: TextStyle,
    translatedTextStyle: TextStyle,
) {
    val player: Player = koinInject(named(playerName))

    // Subtitles over the video are lyrics like any other, so they take the same audio-delay
    // correction the lyrics sheet does. timelineState is used for nothing else in this composable,
    // but it is subtracted at each read rather than up front so the parameter keeps meaning "where
    // the player is".
    val lyricsOffsetMs by koinInject<DataStoreManager>().lyricsOffsetMs.collectAsState(0)

    var shouldEnterPipMode by rememberSaveable {
        mutableStateOf(false)
    }

    var videoRatio by rememberSaveable {
        mutableFloatStateOf(16f / 9)
    }

    var showArtwork by rememberSaveable {
        mutableStateOf(false)
    }

    var artworkUri by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var currentLineIndex by rememberSaveable {
        mutableIntStateOf(-1)
    }
    var currentTranslatedLineIndex by rememberSaveable {
        mutableIntStateOf(-1)
    }

    LaunchedEffect(key1 = timelineState, key2 = lyricsOffsetMs) {
        val lines = lyricsData?.lines ?: return@LaunchedEffect
        val translatedLines = translatedLyricsData?.lines
        // What the ear is hearing right now, rather than where the player is.
        val nowMs = timelineState.current - lyricsOffsetMs
        if (nowMs > 0L) {
            lines.indices.forEach { i ->
                val sentence = lines[i]
                val startTimeMs = sentence.startTimeMs.toLong()

                // estimate the end time of the current sentence based on the start time of the next sentence
                val endTimeMs =
                    if (i < lines.size - 1) {
                        lines[i + 1].startTimeMs.toLong()
                    } else {
                        // if this is the last sentence, set the end time to be some default value (e.g., 1 minute after the start time)
                        startTimeMs + 60000
                    }
                if (nowMs in startTimeMs..endTimeMs) {
                    currentLineIndex = i
                }
            }
            translatedLines?.indices?.forEach { i ->
                val sentence = translatedLines[i]
                val startTimeMs = sentence.startTimeMs.toLong()

                // estimate the end time of the current sentence based on the start time of the next sentence
                val endTimeMs =
                    if (i < translatedLines.size - 1) {
                        translatedLines[i + 1].startTimeMs.toLong()
                    } else {
                        // if this is the last sentence, set the end time to be some default value (e.g., 1 minute after the start time)
                        startTimeMs + 60000
                    }
                if (nowMs in startTimeMs..endTimeMs) {
                    currentTranslatedLineIndex = i
                }
            }
            if (lines.isNotEmpty() &&
                (
                    nowMs in (
                        0..(
                            lines.getOrNull(0)?.startTimeMs
                                ?: "0"
                        ).toLong()
                    )
                )
            ) {
                currentLineIndex = -1
                currentTranslatedLineIndex = -1
            }
        } else {
            currentLineIndex = -1
            currentTranslatedLineIndex = -1
        }
    }

    val playerListener =
        remember {
            object : Player.Listener {
                override fun onMediaItemTransition(
                    mediaItem: MediaItem?,
                    reason: Int,
                ) {
                    super.onMediaItemTransition(mediaItem, reason)
                    artworkUri = mediaItem?.mediaMetadata?.artworkUri?.toString()
                }

                override fun onTracksChanged(tracks: Tracks) {
                    super.onTracksChanged(tracks)
                    if (!tracks.groups.isEmpty()) {
                        for (arrayIndex in 0 until tracks.groups.size) {
                            var done = false
                            for (groupIndex in 0 until tracks.groups[arrayIndex].length) {
                                val sampleMimeType = tracks.groups[arrayIndex].getTrackFormat(groupIndex).sampleMimeType
                                if (sampleMimeType != null && sampleMimeType.contains("video")) {
                                    showArtwork = false
                                    done = true
                                    break
                                } else {
                                    showArtwork = true
                                }
                            }
                            if (done) {
                                break
                            }
                        }
                    }
                }

                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    super.onVideoSizeChanged(videoSize)
                    videoRatio =
                        if (videoSize.width != 0 && videoSize.height != 0) {
                            videoSize.width.toFloat() / videoSize.height
                        } else {
                            16f / 9 // Default ratio if video size is not available
                        }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    super.onIsPlayingChanged(isPlaying)
                    shouldEnterPipMode = isPlaying && shouldPip
                }
            }
        }

    DisposableEffect(Unit) {
        shouldEnterPipMode = shouldPip
        onDispose {
            shouldEnterPipMode = false
            player.removeListener(playerListener)
            Logger.w("MediaPlayerView", "Disposing ExoPlayer")
            if (shouldPip && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val builder = PictureInPictureParams.Builder()

                // Add autoEnterEnabled for versions S and up
                builder.setAutoEnterEnabled(false)
                activity.setPictureInPictureParams(builder.build())
            }
        }
    }
    LaunchedEffect(player) {
        player.addListener(playerListener)
        (player as? ExoPlayer)?.videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
    }

    val presentationState = rememberPresentationState(player)

    LaunchedEffect(shouldEnterPipMode) {
        Logger.w("MediaPlayerView", "shouldEnterPipMode: $shouldEnterPipMode")
    }

    if (shouldPip && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        val currentShouldEnterPipMode by rememberUpdatedState(newValue = shouldEnterPipMode)
        DisposableEffect(context) {
            val onUserLeaveBehavior =
                Runnable {
                    if (currentShouldEnterPipMode) {
                        activity.enterPictureInPictureMode(PictureInPictureParams.Builder().build())
                    }
                }
            activity.addOnUserLeaveHintListener(
                onUserLeaveBehavior,
            )
            onDispose {
                activity.removeOnUserLeaveHintListener(
                    onUserLeaveBehavior,
                )
            }
        }
    }

    Box(
        modifier =
            modifier
                .then(
                    if (shouldPip && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.onGloballyPositioned { layoutCoordinates ->
                            val builder = PictureInPictureParams.Builder()

                            // Add autoEnterEnabled for versions S and up
                            builder.setAutoEnterEnabled(shouldEnterPipMode)
                            activity?.setPictureInPictureParams(builder.build())
                        }
                    } else {
                        Modifier
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        KeepScreenOn()
        Crossfade(showArtwork) {
            if (it) {
                AsyncImage(
                    model =
                        ImageRequest
                            .Builder(LocalContext.current)
                            .data(
                                artworkUri,
                            ).diskCachePolicy(CachePolicy.ENABLED)
                            .diskCacheKey(
                                artworkUri,
                            ).crossfade(550)
                            .build(),
                    contentDescription = null,
                    contentScale = ContentScale.FillHeight,
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .align(Alignment.Center),
                )
            } else {
                PlayerSurface(
                    player = player,
                    surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                    modifier =
                        Modifier
                            .wrapContentSize()
                            .aspectRatio(if (videoRatio > 0f) videoRatio else 16f / 9)
                            .align(Alignment.Center),
                )

                if (presentationState.coverSurface) {
                    // Cover the surface that is being prepared with a shutter
                    Box(Modifier.background(Color.Black))
                }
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
                            .padding(bottom = if (isInPipMode || shouldScaleDownSubtitle) 10.dp else 40.dp)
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
                                        mainTextStyle
                                            .let {
                                                if (isInPipMode || shouldScaleDownSubtitle) {
                                                    it.copy(fontSize = it.fontSize * 0.8f)
                                                } else {
                                                    it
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
                                            text =
                                                translateLines.getOrNull(currentTranslatedLineIndex)?.words?.let { sanitizeLyricsLine(it) } ?: return@Crossfade,
                                            style =
                                                translatedTextStyle.let {
                                                    if (isInPipMode || shouldScaleDownSubtitle) {
                                                        it.copy(fontSize = it.fontSize * 0.8f)
                                                    } else {
                                                        it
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