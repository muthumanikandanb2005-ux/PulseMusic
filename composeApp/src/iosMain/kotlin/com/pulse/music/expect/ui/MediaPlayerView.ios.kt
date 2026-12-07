package com.pulse.music.expect.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.manikandan.data.mediaservice.IosSharedVideoPlayer
import com.manikandan.domain.data.model.metadata.Lyrics
import com.manikandan.domain.data.model.streams.TimeLine
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.mediaservice.handler.MediaPlayerHandler
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import org.koin.compose.koinInject
import platform.AVFoundation.*
import platform.CoreGraphics.CGRectZero
import platform.CoreMedia.CMTimeMake
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.QuartzCore.CATransaction
import platform.UIKit.UIColor
import platform.UIKit.UIView

@OptIn(ExperimentalForeignApi::class)
private class IosPlayerContainerView : UIView(frame = CGRectZero.readValue()) {
    val playerLayer = AVPlayerLayer()

    init {
        backgroundColor = UIColor.clearColor
        layer.addSublayer(playerLayer)
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        CATransaction.begin()
        CATransaction.setDisableActions(true)
        playerLayer.frame = bounds
        CATransaction.commit()
    }
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun MediaPlayerView(
    url: String,
    modifier: Modifier,
    cropToBounds: Boolean,
) {
    val loopPlayer = remember {
        AVPlayer().apply {
            muted = true
            actionAtItemEnd = AVPlayerActionAtItemEndNone
        }
    }
    var endObserver: Any? = remember { null }

    LaunchedEffect(url) {
        endObserver?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
        endObserver = null
        val nsUrl = url.takeIf { it.isNotBlank() }?.let { NSURL.URLWithString(it) }
        if (nsUrl == null) {
            loopPlayer.pause()
            loopPlayer.replaceCurrentItemWithPlayerItem(null)
            return@LaunchedEffect
        }
        val item = AVPlayerItem.playerItemWithURL(nsUrl)
        loopPlayer.replaceCurrentItemWithPlayerItem(item)
        endObserver =
            NSNotificationCenter.defaultCenter.addObserverForName(
                name = AVPlayerItemDidPlayToEndTimeNotification,
                `object` = item,
                queue = NSOperationQueue.mainQueue,
            ) { _ ->
                loopPlayer.seekToTime(CMTimeMake(value = 0L, timescale = 1))
                loopPlayer.play()
            }
        loopPlayer.play()
    }

    UIKitView(
        factory = {
            IosPlayerContainerView().apply {
                playerLayer.player = loopPlayer
                playerLayer.videoGravity =
                    if (cropToBounds) AVLayerVideoGravityResizeAspectFill else AVLayerVideoGravityResizeAspect
            }
        },
        modifier = modifier,
        update = { view ->
            view.playerLayer.player = loopPlayer
            view.playerLayer.videoGravity =
                if (cropToBounds) AVLayerVideoGravityResizeAspectFill else AVLayerVideoGravityResizeAspect
        },
        onRelease = { view ->
            endObserver?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
            endObserver = null
            loopPlayer.pause()
            loopPlayer.replaceCurrentItemWithPlayerItem(null)
            view.playerLayer.player = null
        },
    )
}

private val RICH_SYNC_TIMESTAMP_REGEX = Regex("""<\d{2}:\d{2}\.\d{2,3}>\s*""")

private fun sanitizeLyricsLine(raw: String): String =
    raw
        .replace(RICH_SYNC_TIMESTAMP_REGEX, "")
        .replace("\u25A1", "")
        .replace("\u25A0", "")
        .replace("\uFFFD", "")
        .replace("\uFEFF", "")
        .trim()

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun MediaPlayerViewWithSubtitle(
    modifier: Modifier,
    playerName: String,
    shouldPip: Boolean,
    shouldShowSubtitle: Boolean,
    shouldScaleDownSubtitle: Boolean,
    isInPipMode: Boolean,
    timelineState: TimeLine,
    lyricsData: Lyrics?,
    translatedLyricsData: Lyrics?,
    mainTextStyle: TextStyle,
    translatedTextStyle: TextStyle,
) {
    val mediaPlayerHandler: MediaPlayerHandler = koinInject()
    val lyricsOffsetMs by koinInject<DataStoreManager>().lyricsOffsetMs.collectAsState(0)
    val nowPlayingState by mediaPlayerHandler.nowPlayingState.collectAsState()
    val sharedPlayer by IosSharedVideoPlayer.currentPlayer.collectAsStateWithLifecycle()

    val hasVideoTrack =
        remember(sharedPlayer, timelineState.current, nowPlayingState.songEntity?.videoId) {
            sharedPlayer?.currentItem?.tracks?.any { track ->
                (track as? AVPlayerItemTrack)?.assetTrack?.mediaType == AVMediaTypeVideo
            } == true
        }

    var currentLineIndex by rememberSaveable { mutableIntStateOf(-1) }
    var currentTranslatedLineIndex by rememberSaveable { mutableIntStateOf(-1) }

    LaunchedEffect(timelineState, lyricsOffsetMs, lyricsData, translatedLyricsData) {
        val lines = lyricsData?.lines ?: return@LaunchedEffect
        val translatedLines = translatedLyricsData?.lines
        val nowMs = timelineState.current - lyricsOffsetMs
        if (nowMs > 0L) {
            lines.indices.forEach { i ->
                val startTimeMs = lines[i].startTimeMs.toLongOrNull() ?: 0L
                val endTimeMs =
                    if (i < lines.size - 1) {
                        lines[i + 1].startTimeMs.toLongOrNull() ?: (startTimeMs + 60_000L)
                    } else {
                        startTimeMs + 60_000L
                    }
                if (nowMs in startTimeMs..endTimeMs) {
                    currentLineIndex = i
                }
            }
            translatedLines?.indices?.forEach { i ->
                val startTimeMs = translatedLines[i].startTimeMs.toLongOrNull() ?: 0L
                val endTimeMs =
                    if (i < translatedLines.size - 1) {
                        translatedLines[i + 1].startTimeMs.toLongOrNull() ?: (startTimeMs + 60_000L)
                    } else {
                        startTimeMs + 60_000L
                    }
                if (nowMs in startTimeMs..endTimeMs) {
                    currentTranslatedLineIndex = i
                }
            }
            val firstStart = lines.firstOrNull()?.startTimeMs?.toLongOrNull() ?: 0L
            if (lines.isNotEmpty() && nowMs in 0L..firstStart) {
                currentLineIndex = -1
                currentTranslatedLineIndex = -1
            }
        } else {
            currentLineIndex = -1
            currentTranslatedLineIndex = -1
        }
    }

    Box(
        modifier = modifier.graphicsLayer { clip = true },
        contentAlignment = Alignment.Center,
    ) {
        if (hasVideoTrack && sharedPlayer != null) {
            UIKitView(
                factory = {
                    IosPlayerContainerView().apply {
                        playerLayer.player = sharedPlayer
                        playerLayer.videoGravity = AVLayerVideoGravityResizeAspect
                    }
                },
                modifier = Modifier.fillMaxSize(),
                update = { view ->
                    view.playerLayer.player = sharedPlayer
                },
                onRelease = { view ->
                    view.playerLayer.player = null
                },
            )
        } else {
            val artworkUri = nowPlayingState.songEntity?.thumbnails
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(artworkUri)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(artworkUri)
                        .crossfade(false)
                        .build(),
                contentDescription = null,
                contentScale = ContentScale.FillHeight,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (shouldShowSubtitle && currentLineIndex >= 0) {
            val mainLine =
                lyricsData
                    ?.lines
                    ?.getOrNull(currentLineIndex)
                    ?.words
                    ?.let(::sanitizeLyricsLine)
                    .orEmpty()
            val translatedLine =
                translatedLyricsData
                    ?.lines
                    ?.getOrNull(currentTranslatedLineIndex)
                    ?.words
                    ?.let(::sanitizeLyricsLine)
                    .orEmpty()
            if (mainLine.isNotEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = mainLine,
                        style = mainTextStyle,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    if (translatedLine.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = translatedLine,
                            style = translatedTextStyle,
                            color = Color.White.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
