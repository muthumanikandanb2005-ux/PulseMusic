package com.manikandan.data.mediaservice

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import platform.Foundation.*
import platform.MediaPlayer.MPChangePlaybackPositionCommandEvent
import platform.MediaPlayer.MPMediaItemArtwork
import platform.MediaPlayer.MPMediaItemPropertyAlbumTitle
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyArtwork
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyDefaultPlaybackRate
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackQueueCount
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackQueueIndex
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPNowPlayingPlaybackStatePaused
import platform.MediaPlayer.MPNowPlayingPlaybackStatePlaying
import platform.MediaPlayer.MPNowPlayingPlaybackStateStopped
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusCommandFailed
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess
import platform.UIKit.UIImage
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@OptIn(ExperimentalForeignApi::class)
internal class IosNowPlayingCenter(
    private val scope: CoroutineScope,
    private val onPlay: () -> Unit,
    private val onPause: () -> Unit,
    private val onTogglePlayPause: () -> Unit,
    private val onNext: () -> Unit,
    private val onPrevious: () -> Unit,
    private val onSeekTo: (Long) -> Unit,
    private val onSeekBack: () -> Unit,
    private val onSeekForward: () -> Unit,
) {
    private val artworkCache = LinkedHashMap<String, MPMediaItemArtwork>()
    private val commandTargets = mutableListOf<Pair<Any, Any>>()
    private var artworkJob: Job? = null
    private var lastTitle: String = ""
    private var lastArtist: String = ""
    private var lastAlbum: String = ""
    private var lastDurationSec: Double = 0.0
    private var lastArtworkUrl: String? = null
    private var lastQueueIndex: Int = 0
    private var lastQueueCount: Int = 1
    private var initialized = false

    fun registerCommands() {
        if (initialized) return
        initialized = true
        val center = MPRemoteCommandCenter.sharedCommandCenter()

        center.playCommand.enabled = true
        commandTargets +=
            center.playCommand to
                center.playCommand.addTargetWithHandler { _ ->
                    onPlay()
                    MPRemoteCommandHandlerStatusSuccess
                }

        center.pauseCommand.enabled = true
        commandTargets +=
            center.pauseCommand to
                center.pauseCommand.addTargetWithHandler { _ ->
                    onPause()
                    MPRemoteCommandHandlerStatusSuccess
                }

        center.togglePlayPauseCommand.enabled = true
        commandTargets +=
            center.togglePlayPauseCommand to
                center.togglePlayPauseCommand.addTargetWithHandler { _ ->
                    onTogglePlayPause()
                    MPRemoteCommandHandlerStatusSuccess
                }

        center.nextTrackCommand.enabled = true
        commandTargets +=
            center.nextTrackCommand to
                center.nextTrackCommand.addTargetWithHandler { _ ->
                    onNext()
                    MPRemoteCommandHandlerStatusSuccess
                }

        center.previousTrackCommand.enabled = true
        commandTargets +=
            center.previousTrackCommand to
                center.previousTrackCommand.addTargetWithHandler { _ ->
                    onPrevious()
                    MPRemoteCommandHandlerStatusSuccess
                }

        center.skipForwardCommand.enabled = true
        commandTargets +=
            center.skipForwardCommand to
                center.skipForwardCommand.addTargetWithHandler { _ ->
                    onSeekForward()
                    MPRemoteCommandHandlerStatusSuccess
                }

        center.skipBackwardCommand.enabled = true
        commandTargets +=
            center.skipBackwardCommand to
                center.skipBackwardCommand.addTargetWithHandler { _ ->
                    onSeekBack()
                    MPRemoteCommandHandlerStatusSuccess
                }

        center.changePlaybackPositionCommand.enabled = true
        commandTargets +=
            center.changePlaybackPositionCommand to
                center.changePlaybackPositionCommand.addTargetWithHandler { event ->
                    val seekEvent = event as? MPChangePlaybackPositionCommandEvent
                        ?: return@addTargetWithHandler MPRemoteCommandHandlerStatusCommandFailed
                    onSeekTo((seekEvent.positionTime * 1000.0).toLong().coerceAtLeast(0L))
                    MPRemoteCommandHandlerStatusSuccess
                }
    }

    fun updateMetadata(
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        elapsedMs: Long,
        isPlaying: Boolean,
        artworkUrl: String?,
        queueIndex: Int,
        queueCount: Int,
    ) {
        lastTitle = title
        lastArtist = artist
        lastAlbum = album
        lastDurationSec = (durationMs.coerceAtLeast(0L)) / 1000.0
        lastArtworkUrl = artworkUrl
        lastQueueIndex = queueIndex.coerceAtLeast(0)
        lastQueueCount = queueCount.coerceAtLeast(1)

        publishNowPlayingDictionary(
            elapsedSec = (elapsedMs.coerceAtLeast(0L)) / 1000.0,
            playbackRate = if (isPlaying) 1.0 else 0.0,
            artwork = artworkUrl?.let { artworkCache[it] },
        )

        val center = MPNowPlayingInfoCenter.defaultCenter()
        center.playbackState =
            if (isPlaying) MPNowPlayingPlaybackStatePlaying else MPNowPlayingPlaybackStatePaused

        if (!artworkUrl.isNullOrBlank() && artworkCache[artworkUrl] == null) {
            artworkJob?.cancel()
            artworkJob =
                scope.launch(Dispatchers.Main) {
                    val loaded = fetchArtwork(artworkUrl) ?: return@launch
                    if (artworkCache.size >= 10) {
                        val oldestKey = artworkCache.keys.firstOrNull()
                        if (oldestKey != null) artworkCache.remove(oldestKey)
                    }
                    artworkCache[artworkUrl] = loaded
                    if (lastArtworkUrl == artworkUrl) {
                        publishNowPlayingDictionary(
                            elapsedSec = (elapsedMs.coerceAtLeast(0L)) / 1000.0,
                            playbackRate = if (isPlaying) 1.0 else 0.0,
                            artwork = loaded,
                        )
                    }
                }
        }
    }

    fun updatePlaybackState(
        isPlaying: Boolean,
        elapsedMs: Long,
        durationMs: Long,
    ) {
        if (durationMs > 0) {
            lastDurationSec = durationMs / 1000.0
        }
        publishNowPlayingDictionary(
            elapsedSec = (elapsedMs.coerceAtLeast(0L)) / 1000.0,
            playbackRate = if (isPlaying) 1.0 else 0.0,
            artwork = lastArtworkUrl?.let { artworkCache[it] },
        )
        MPNowPlayingInfoCenter.defaultCenter().playbackState =
            if (isPlaying) MPNowPlayingPlaybackStatePlaying else MPNowPlayingPlaybackStatePaused
    }

    fun updateCommandAvailability(
        hasNext: Boolean,
        hasPrevious: Boolean,
    ) {
        val center = MPRemoteCommandCenter.sharedCommandCenter()
        center.nextTrackCommand.enabled = hasNext
        center.previousTrackCommand.enabled = hasPrevious
    }

    fun clear() {
        artworkJob?.cancel()
        val center = MPNowPlayingInfoCenter.defaultCenter()
        center.nowPlayingInfo = null
        center.playbackState = MPNowPlayingPlaybackStateStopped
    }

    fun release() {
        clear()
        val center = MPRemoteCommandCenter.sharedCommandCenter()
        center.playCommand.removeTarget(null)
        center.pauseCommand.removeTarget(null)
        center.togglePlayPauseCommand.removeTarget(null)
        center.nextTrackCommand.removeTarget(null)
        center.previousTrackCommand.removeTarget(null)
        center.skipForwardCommand.removeTarget(null)
        center.skipBackwardCommand.removeTarget(null)
        center.changePlaybackPositionCommand.removeTarget(null)
        commandTargets.clear()
        artworkCache.clear()
        initialized = false
    }

    private fun publishNowPlayingDictionary(
        elapsedSec: Double,
        playbackRate: Double,
        artwork: MPMediaItemArtwork?,
    ) {
        val info = mutableMapOf<Any?, Any?>()
        info[MPMediaItemPropertyTitle] = lastTitle
        info[MPMediaItemPropertyArtist] = lastArtist
        if (lastAlbum.isNotBlank()) {
            info[MPMediaItemPropertyAlbumTitle] = lastAlbum
        }
        info[MPMediaItemPropertyPlaybackDuration] = lastDurationSec
        info[MPNowPlayingInfoPropertyElapsedPlaybackTime] = elapsedSec
        info[MPNowPlayingInfoPropertyPlaybackRate] = playbackRate
        info[MPNowPlayingInfoPropertyDefaultPlaybackRate] = 1.0
        info[MPNowPlayingInfoPropertyPlaybackQueueIndex] = lastQueueIndex
        info[MPNowPlayingInfoPropertyPlaybackQueueCount] = lastQueueCount
        if (artwork != null) {
            info[MPMediaItemPropertyArtwork] = artwork
        }
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = info
    }

    private suspend fun fetchArtwork(urlString: String): MPMediaItemArtwork? =
        suspendCoroutine { cont ->
            val url = NSURL.URLWithString(urlString)
            if (url == null) {
                cont.resume(null)
                return@suspendCoroutine
            }
            val task =
                NSURLSession.sharedSession.dataTaskWithURL(url) { data: NSData?, _, error ->
                    if (error != null || data == null) {
                        cont.resume(null)
                        return@dataTaskWithURL
                    }
                    val image = UIImage(data = data)
                    val artwork =
                        MPMediaItemArtwork(boundsSize = image.size) { _ ->
                            image
                        }
                    cont.resume(artwork)
                }
            task.resume()
        }
}
