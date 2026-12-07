package com.manikandan.data.mediaservice

import com.manikandan.data.service.SpotifyTrackCache
import com.manikandan.domain.data.player.GenericMediaItem
import com.manikandan.domain.data.player.GenericPlaybackParameters
import com.manikandan.domain.data.player.PlayerConstants
import com.manikandan.domain.data.player.PlayerError
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.manager.DataStoreManager.Values.TRUE
import com.manikandan.domain.mediaservice.player.MediaPlayerInterface
import com.manikandan.domain.mediaservice.player.MediaPlayerListener
import com.manikandan.domain.repository.StreamRepository
import com.manikandan.logger.Logger
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.AVFAudio.*
import platform.AVFoundation.*
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.NSDate
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.Foundation.timeIntervalSince1970

private const val TAG = "IosAudioPlayer"

/**
 * Exposes the active iOS [AVPlayer] so Compose UI (`MediaPlayerView`) can attach
 * an `AVPlayerLayer` directly without spawning duplicate streams.
 */
object IosSharedVideoPlayer {
    private val _currentPlayer = MutableStateFlow<AVPlayer?>(null)
    val currentPlayer: StateFlow<AVPlayer?> = _currentPlayer.asStateFlow()

    internal fun setPlayer(player: AVPlayer?) {
        _currentPlayer.value = player
    }
}

@OptIn(ExperimentalForeignApi::class)
internal class IosAudioPlayer(
    private val scope: CoroutineScope,
    private val dataStoreManager: DataStoreManager,
    private val streamRepository: StreamRepository,
) : MediaPlayerInterface {
    private val avPlayer: AVPlayer =
        AVPlayer().apply {
            automaticallyWaitsToMinimizeStalling = true
        }
    private val listeners = mutableListOf<MediaPlayerListener>()
    private val items = mutableListOf<GenericMediaItem>()
    private val shuffledIndices = mutableListOf<Int>()
    private val resolvedUrlCache = LinkedHashMap<String, Pair<String, Long>>()
    private val notificationObservers = mutableListOf<Any>()

    private var currentIndex: Int = 0
    private var loadedMediaKey: String? = null
    private var loadTrackJob: Job? = null
    private var prefetchJob: Job? = null
    private var resumeAfterInterruption: Boolean = false

    private var _playbackState: Int = PlayerConstants.STATE_IDLE
    private var _isPlaying: Boolean = false
    private var _shuffleModeEnabled: Boolean = false
    private var _repeatMode: Int = PlayerConstants.REPEAT_MODE_OFF
    private var _playWhenReady: Boolean = true
    private var _playbackParameters: GenericPlaybackParameters = GenericPlaybackParameters.DEFAULT
    private var _volume: Float = 1.0f
    private var _sleepFadeFactor: Float = 1.0f
    private var _crossfadeSuppressed: Boolean = false
    private var _albumTrackIds: Set<String> = emptySet()
    private var _skipSilenceEnabled: Boolean = false

    var onTrackMetadataChanged: ((GenericMediaItem?, Int, Int) -> Unit)? = null

    init {
        configureAudioSession()
        registerNotifications()
        IosSharedVideoPlayer.setPlayer(avPlayer)
    }

    private fun configureAudioSession() {
        runCatching {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryPlayback, mode = AVAudioSessionModeDefault, options = 0u, error = null)
            session.setActive(true, error = null)
        }.onFailure { e ->
            Logger.w(TAG, "AVAudioSession configuration failed: ${e.message}")
        }
    }

    private fun registerNotifications() {
        val center = NSNotificationCenter.defaultCenter
        val mainQueue = NSOperationQueue.mainQueue

        notificationObservers +=
            center.addObserverForName(
                name = AVPlayerItemDidPlayToEndTimeNotification,
                `object` = null,
                queue = mainQueue,
            ) { notification ->
                val endedItem = notification?.`object` as? AVPlayerItem
                if (endedItem != null && endedItem === avPlayer.currentItem) {
                    handleTrackEnded()
                }
            }

        notificationObservers +=
            center.addObserverForName(
                name = AVPlayerItemFailedToPlayToEndTimeNotification,
                `object` = null,
                queue = mainQueue,
            ) { notification ->
                val failedItem = notification?.`object` as? AVPlayerItem
                if (failedItem != null && failedItem === avPlayer.currentItem) {
                    loadedMediaKey?.let { resolvedUrlCache.remove(it) }
                    emitError(
                        PlayerError(
                            errorCode = -1,
                            errorCodeName = "AVPLAYER_FAILED",
                            message = "iOS AVPlayer failed to finish playing item",
                        ),
                    )
                }
            }

        notificationObservers +=
            center.addObserverForName(
                name = AVAudioSessionInterruptionNotification,
                `object` = null,
                queue = mainQueue,
            ) { notification ->
                val info = notification?.userInfo
                val type = (info?.get(AVAudioSessionInterruptionTypeKey) as? NSNumber)?.unsignedLongValue
                if (type == AVAudioSessionInterruptionTypeBegan) {
                    resumeAfterInterruption = _isPlaying
                    if (_isPlaying) pause()
                } else if (type == AVAudioSessionInterruptionTypeEnded) {
                    val opts = (info?.get(AVAudioSessionInterruptionOptionKey) as? NSNumber)?.unsignedLongValue ?: 0uL
                    if (resumeAfterInterruption && (opts and AVAudioSessionInterruptionOptionShouldResume) != 0uL) {
                        configureAudioSession()
                        play()
                    }
                    resumeAfterInterruption = false
                }
            }

        notificationObservers +=
            center.addObserverForName(
                name = AVAudioSessionRouteChangeNotification,
                `object` = null,
                queue = mainQueue,
            ) { notification ->
                val reason = (notification?.userInfo?.get(AVAudioSessionRouteChangeReasonKey) as? NSNumber)?.unsignedLongValue
                if (reason == AVAudioSessionRouteChangeReasonOldDeviceUnavailable && _isPlaying) {
                    pause()
                }
            }
    }

    private fun handleTrackEnded() {
        if (_repeatMode == PlayerConstants.REPEAT_MODE_ONE) {
            seekTo(0L)
            play()
            return
        }
        if (hasNextMediaItem()) {
            seekToNext()
        } else {
            setPlayingFlag(false)
            setPlaybackState(PlayerConstants.STATE_ENDED)
        }
    }

    override fun play() {
        configureAudioSession()
        _playWhenReady = true
        applyEffectiveVolume()
        avPlayer.play()
        if (_playbackParameters.speed != 1.0f) {
            avPlayer.rate = _playbackParameters.speed
        }
        setPlayingFlag(true)
    }

    override fun pause() {
        _playWhenReady = false
        avPlayer.pause()
        setPlayingFlag(false)
    }

    override fun stop() {
        _playWhenReady = false
        loadTrackJob?.cancel()
        prefetchJob?.cancel()
        avPlayer.pause()
        avPlayer.replaceCurrentItemWithPlayerItem(null)
        loadedMediaKey = null
        setPlayingFlag(false)
        setPlaybackState(PlayerConstants.STATE_IDLE)
    }

    override fun seekTo(positionMs: Long) {
        val clampedSec = (positionMs.coerceAtLeast(0L)) / 1000.0
        avPlayer.seekToTime(CMTimeMakeWithSeconds(clampedSec, 1000))
        val snapshot = listeners.toList()
        snapshot.forEach { it.onSeeked(positionMs.coerceAtLeast(0L)) }
    }

    override fun seekTo(mediaItemIndex: Int, positionMs: Long) {
        if (mediaItemIndex !in items.indices) return
        val changed = currentIndex != mediaItemIndex || loadedMediaKey != items[mediaItemIndex].mediaId
        currentIndex = mediaItemIndex
        val current = items.getOrNull(currentIndex)
        if (changed) {
            listeners.toList().forEach {
                it.onMediaItemTransition(current, PlayerConstants.MEDIA_ITEM_TRANSITION_REASON_SEEK)
            }
            onTrackMetadataChanged?.invoke(current, currentIndex, items.size)
            loadIndex(currentIndex, initialSeekMs = positionMs)
        } else {
            seekTo(positionMs)
            if (_playWhenReady) play()
        }
    }

    override fun seekBack() {
        seekTo((currentPosition - 5000L).coerceAtLeast(0L))
    }

    override fun seekForward() {
        val dur = duration
        val target = currentPosition + 5000L
        seekTo(if (dur > 0) target.coerceAtMost(dur) else target)
    }

    override fun seekToNext() {
        val next = nextOrderIndex() ?: return
        currentIndex = next
        val item = items.getOrNull(currentIndex)
        listeners.toList().forEach {
            it.onMediaItemTransition(item, PlayerConstants.MEDIA_ITEM_TRANSITION_REASON_AUTO)
        }
        onTrackMetadataChanged?.invoke(item, currentIndex, items.size)
        _playWhenReady = true
        loadIndex(currentIndex)
    }

    override fun seekToPrevious() {
        if (currentPosition > 3000L || !hasPreviousMediaItem()) {
            seekTo(0L)
            return
        }
        seekToPreviousMediaItem()
    }

    override fun seekToPreviousMediaItem() {
        val prev = previousOrderIndex() ?: run {
            seekTo(0L)
            return
        }
        currentIndex = prev
        val item = items.getOrNull(currentIndex)
        listeners.toList().forEach {
            it.onMediaItemTransition(item, PlayerConstants.MEDIA_ITEM_TRANSITION_REASON_SEEK)
        }
        onTrackMetadataChanged?.invoke(item, currentIndex, items.size)
        _playWhenReady = true
        loadIndex(currentIndex)
    }

    override fun prepare() {
        if (items.isEmpty()) return
        if (loadedMediaKey == null) {
            loadIndex(currentIndex)
        }
    }

    override fun setMediaItem(mediaItem: GenericMediaItem) {
        items.clear()
        items.add(mediaItem)
        currentIndex = 0
        rebuildShuffleOrder(anchorIndex = 0)
        emitTimelineChanged("setMediaItem")
        listeners.toList().forEach {
            it.onMediaItemTransition(mediaItem, PlayerConstants.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        }
        onTrackMetadataChanged?.invoke(mediaItem, currentIndex, items.size)
        loadIndex(0)
    }

    override fun addMediaItem(mediaItem: GenericMediaItem) {
        val wasEmpty = items.isEmpty()
        items.add(mediaItem)
        rebuildShuffleOrder(anchorIndex = currentIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)))
        emitTimelineChanged("addMediaItem")
        if (wasEmpty) {
            currentIndex = 0
            listeners.toList().forEach {
                it.onMediaItemTransition(mediaItem, PlayerConstants.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
            }
            onTrackMetadataChanged?.invoke(mediaItem, 0, items.size)
            loadIndex(0)
        } else if (items.size == currentIndex + 2) {
            scheduleNextPrefetch()
        }
    }

    override fun addMediaItem(index: Int, mediaItem: GenericMediaItem) {
        val safeIdx = index.coerceIn(0, items.size)
        items.add(safeIdx, mediaItem)
        if (safeIdx <= currentIndex && items.size > 1) {
            currentIndex++
        }
        rebuildShuffleOrder(anchorIndex = currentIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)))
        emitTimelineChanged("addMediaItemAt")
    }

    override fun removeMediaItem(index: Int) {
        if (index !in items.indices) return
        val removingCurrent = index == currentIndex
        items.removeAt(index)
        if (items.isEmpty()) {
            stop()
            currentIndex = 0
            shuffledIndices.clear()
            emitTimelineChanged("removeMediaItem")
            onTrackMetadataChanged?.invoke(null, 0, 0)
            return
        }
        if (index < currentIndex) {
            currentIndex--
        } else if (currentIndex >= items.size) {
            currentIndex = items.size - 1
        }
        rebuildShuffleOrder(anchorIndex = currentIndex)
        emitTimelineChanged("removeMediaItem")
        if (removingCurrent) {
            val nextItem = items.getOrNull(currentIndex)
            listeners.toList().forEach {
                it.onMediaItemTransition(nextItem, PlayerConstants.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
            }
            onTrackMetadataChanged?.invoke(nextItem, currentIndex, items.size)
            loadIndex(currentIndex)
        }
    }

    override fun moveMediaItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) return
        val currentId = items.getOrNull(currentIndex)?.mediaId
        val moved = items.removeAt(fromIndex)
        items.add(toIndex, moved)
        if (currentId != null) {
            val newIdx = items.indexOfFirst { it.mediaId == currentId }
            if (newIdx >= 0) currentIndex = newIdx
        }
        rebuildShuffleOrder(anchorIndex = currentIndex)
        emitTimelineChanged("moveMediaItem")
    }

    override fun clearMediaItems() {
        stop()
        items.clear()
        shuffledIndices.clear()
        currentIndex = 0
        emitTimelineChanged("clearMediaItems")
        onTrackMetadataChanged?.invoke(null, 0, 0)
    }

    override fun replaceMediaItem(index: Int, mediaItem: GenericMediaItem) {
        if (index !in items.indices) return
        items[index] = mediaItem
        emitTimelineChanged("replaceMediaItem")
        if (index == currentIndex) {
            onTrackMetadataChanged?.invoke(mediaItem, currentIndex, items.size)
            loadIndex(currentIndex)
        }
    }

    override fun getMediaItemAt(index: Int): GenericMediaItem? = items.getOrNull(index)

    override fun getCurrentMediaTimeLine(): List<GenericMediaItem> = items.toList()

    override fun getUnshuffledIndex(shuffledIndex: Int): Int {
        if (!_shuffleModeEnabled || shuffledIndices.isEmpty()) return shuffledIndex
        return shuffledIndices.getOrElse(shuffledIndex) { shuffledIndex }
    }

    override val isPlaying: Boolean
        get() = _isPlaying || avPlayer.timeControlStatus == AVPlayerTimeControlStatusPlaying

    override val currentPosition: Long
        get() {
            val sec = CMTimeGetSeconds(avPlayer.currentTime())
            return if (sec.isFinite() && sec >= 0.0) (sec * 1000.0).toLong() else 0L
        }

    override val duration: Long
        get() {
            val itemDur = avPlayer.currentItem?.duration ?: avPlayer.currentItem?.asset?.duration ?: return 0L
            val sec = CMTimeGetSeconds(itemDur)
            return if (sec.isFinite() && sec > 0.0) (sec * 1000.0).toLong() else 0L
        }

    override val bufferedPosition: Long
        get() {
            val dur = duration
            val pos = currentPosition
            return if (avPlayer.currentItem?.playbackLikelyToKeepUp == true) {
                (pos + 15_000L).coerceAtMost(if (dur > 0) dur else pos + 15_000L)
            } else {
                pos
            }
        }

    override val bufferedPercentage: Int
        get() {
            val dur = duration
            if (dur <= 0L) return if (avPlayer.currentItem?.playbackLikelyToKeepUp == true) 100 else 0
            return ((bufferedPosition.toDouble() / dur.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        }

    override val currentMediaItem: GenericMediaItem?
        get() = items.getOrNull(currentIndex)

    override val currentMediaItemIndex: Int
        get() = currentIndex

    override val mediaItemCount: Int
        get() = items.size

    override val contentPosition: Long
        get() = currentPosition

    override val playbackState: Int
        get() = _playbackState

    override fun hasNextMediaItem(): Boolean = nextOrderIndex() != null

    override fun hasPreviousMediaItem(): Boolean = previousOrderIndex() != null

    override var shuffleModeEnabled: Boolean
        get() = _shuffleModeEnabled
        set(value) {
            if (_shuffleModeEnabled != value) {
                _shuffleModeEnabled = value
                rebuildShuffleOrder(anchorIndex = currentIndex)
                val snapshot = getOrderedTimeline()
                listeners.toList().forEach { it.onShuffleModeEnabledChanged(value, snapshot) }
            }
        }

    override var repeatMode: Int
        get() = _repeatMode
        set(value) {
            if (_repeatMode != value) {
                _repeatMode = value
                listeners.toList().forEach { it.onRepeatModeChanged(value) }
            }
        }

    override var playWhenReady: Boolean
        get() = _playWhenReady
        set(value) {
            if (_playWhenReady != value) {
                _playWhenReady = value
                if (value) play() else pause()
            }
        }

    override var playbackParameters: GenericPlaybackParameters
        get() = _playbackParameters
        set(value) {
            _playbackParameters = value
            if (_isPlaying) {
                avPlayer.rate = value.speed
            }
        }

    override val audioSessionId: Int
        get() = 0

    override var volume: Float
        get() = _volume
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (_volume != clamped) {
                _volume = clamped
                applyEffectiveVolume()
                listeners.toList().forEach { it.onVolumeChanged(clamped) }
            }
        }

    override var sleepFadeFactor: Float
        get() = _sleepFadeFactor
        set(value) {
            _sleepFadeFactor = value.coerceIn(0f, 1f)
            applyEffectiveVolume()
        }

    override var crossfadeSuppressed: Boolean
        get() = _crossfadeSuppressed
        set(value) {
            _crossfadeSuppressed = value
        }

    override var albumTrackIds: Set<String>
        get() = _albumTrackIds
        set(value) {
            _albumTrackIds = value
        }

    override var skipSilenceEnabled: Boolean
        get() = _skipSilenceEnabled
        set(value) {
            _skipSilenceEnabled = value
        }

    override fun addListener(listener: MediaPlayerListener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener)
        }
    }

    override fun removeListener(listener: MediaPlayerListener) {
        listeners.remove(listener)
    }

    override fun release() {
        stop()
        notificationObservers.forEach { NSNotificationCenter.defaultCenter.removeObserver(it) }
        notificationObservers.clear()
        IosSharedVideoPlayer.setPlayer(null)
        listeners.clear()
        resolvedUrlCache.clear()
    }

    private fun loadIndex(index: Int, initialSeekMs: Long = 0L) {
        val item = items.getOrNull(index) ?: return
        loadedMediaKey = item.mediaId
        loadTrackJob?.cancel()
        setPlaybackState(PlayerConstants.STATE_BUFFERING)
        setLoadingFlag(true)

        loadTrackJob =
            scope.launch(Dispatchers.IO) {
                val streamUrl = resolveStreamUrl(item)
                if (streamUrl.isNullOrBlank()) {
                    withContext(Dispatchers.Main) {
                        setLoadingFlag(false)
                        emitError(
                            PlayerError(
                                errorCode = -2,
                                errorCodeName = "STREAM_UNAVAILABLE",
                                message = "Unable to resolve playback stream for ${item.metadata.title ?: item.mediaId}",
                            ),
                        )
                    }
                    return@launch
                }

                withContext(Dispatchers.Main) {
                    if (items.getOrNull(currentIndex)?.mediaId != item.mediaId) return@withContext
                    val nsUrl =
                        if (streamUrl.startsWith("/")) {
                            NSURL.fileURLWithPath(streamUrl)
                        } else {
                            NSURL.URLWithString(streamUrl)
                        }
                    if (nsUrl == null) {
                        setLoadingFlag(false)
                        emitError(PlayerError(-3, "INVALID_URL", "Invalid URL for ${item.mediaId}"))
                        return@withContext
                    }
                    val playerItem =
                        AVPlayerItem(uRL = nsUrl).apply {
                            preferredForwardBufferDuration = 15.0
                        }
                    avPlayer.replaceCurrentItemWithPlayerItem(playerItem)
                    applyEffectiveVolume()
                    if (initialSeekMs > 0L) {
                        avPlayer.seekToTime(CMTimeMakeWithSeconds(initialSeekMs / 1000.0, 1000))
                    }
                    setLoadingFlag(false)
                    setPlaybackState(PlayerConstants.STATE_READY)
                    if (_playWhenReady) {
                        play()
                    } else {
                        pause()
                    }
                    scheduleNextPrefetch()
                }
            }
    }

    private fun scheduleNextPrefetch() {
        val nextIdx = nextOrderIndex() ?: return
        val nextItem = items.getOrNull(nextIdx) ?: return
        prefetchJob?.cancel()
        prefetchJob =
            scope.launch(Dispatchers.IO) {
                resolveStreamUrl(nextItem)
            }
    }

    private suspend fun resolveStreamUrl(item: GenericMediaItem): String? {
        val rawUri = item.uri
        if (!rawUri.isNullOrBlank() &&
            (rawUri.startsWith("http://") || rawUri.startsWith("https://") || rawUri.startsWith("file://") || rawUri.startsWith("/"))
        ) {
            return rawUri
        }
        val mediaId = item.mediaId
        val nowMs = currentEpochMs()
        val cached = resolvedUrlCache[mediaId]
        if (cached != null && nowMs < cached.second) {
            return cached.first
        }

        if (mediaId.startsWith("sp_track:")) {
            SpotifyTrackCache.get(mediaId)
        }

        val isVideo = dataStoreManager.watchVideoInsteadOfPlayingAudio.first() == TRUE
        val resolved = streamRepository.getStream(dataStoreManager, mediaId, isDownloading = false, isVideo = isVideo).firstOrNull()
        if (!resolved.isNullOrBlank()) {
            if (resolvedUrlCache.size >= 30) {
                val oldest = resolvedUrlCache.keys.firstOrNull()
                if (oldest != null) resolvedUrlCache.remove(oldest)
            }
            resolvedUrlCache[mediaId] = resolved to (nowMs + 3 * 60 * 60 * 1000L)
        }
        return resolved
    }

    private fun currentEpochMs(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

    private fun applyEffectiveVolume() {
        avPlayer.volume = (_volume * _sleepFadeFactor).coerceIn(0f, 1f)
    }

    private fun setPlayingFlag(value: Boolean) {
        if (_isPlaying != value) {
            _isPlaying = value
            listeners.toList().forEach { it.onIsPlayingChanged(value) }
        }
    }

    private fun setPlaybackState(state: Int) {
        if (_playbackState != state) {
            _playbackState = state
            listeners.toList().forEach { it.onPlaybackStateChanged(state) }
        }
    }

    private fun setLoadingFlag(loading: Boolean) {
        listeners.toList().forEach { it.onIsLoadingChanged(loading) }
    }

    private fun emitTimelineChanged(reason: String) {
        val snapshot = items.toList()
        listeners.toList().forEach { it.onTimelineChanged(snapshot, reason) }
    }

    private fun emitError(error: PlayerError) {
        setPlayingFlag(false)
        setPlaybackState(PlayerConstants.STATE_IDLE)
        listeners.toList().forEach { it.onPlayerError(error) }
    }

    private fun rebuildShuffleOrder(anchorIndex: Int) {
        shuffledIndices.clear()
        if (items.isEmpty()) return
        val rest = items.indices.filter { it != anchorIndex }.toMutableList()
        if (_shuffleModeEnabled) {
            rest.shuffle()
        }
        if (anchorIndex in items.indices) {
            shuffledIndices.add(anchorIndex)
        }
        shuffledIndices.addAll(rest)
    }

    private fun getOrderedTimeline(): List<GenericMediaItem> =
        if (!_shuffleModeEnabled || shuffledIndices.size != items.size) {
            items.toList()
        } else {
            shuffledIndices.mapNotNull { items.getOrNull(it) }
        }

    private fun nextOrderIndex(): Int? {
        if (items.isEmpty()) return null
        if (_shuffleModeEnabled && shuffledIndices.size == items.size) {
            val pos = shuffledIndices.indexOf(currentIndex)
            return when {
                pos >= 0 && pos + 1 < shuffledIndices.size -> shuffledIndices[pos + 1]
                _repeatMode == PlayerConstants.REPEAT_MODE_ALL -> shuffledIndices.firstOrNull()
                else -> null
            }
        }
        return when {
            currentIndex + 1 < items.size -> currentIndex + 1
            _repeatMode == PlayerConstants.REPEAT_MODE_ALL -> 0
            else -> null
        }
    }

    private fun previousOrderIndex(): Int? {
        if (items.isEmpty()) return null
        if (_shuffleModeEnabled && shuffledIndices.size == items.size) {
            val pos = shuffledIndices.indexOf(currentIndex)
            return when {
                pos > 0 -> shuffledIndices[pos - 1]
                _repeatMode == PlayerConstants.REPEAT_MODE_ALL -> shuffledIndices.lastOrNull()
                else -> null
            }
        }
        return when {
            currentIndex - 1 >= 0 -> currentIndex - 1
            _repeatMode == PlayerConstants.REPEAT_MODE_ALL -> items.lastIndex
            else -> null
        }
    }
}
