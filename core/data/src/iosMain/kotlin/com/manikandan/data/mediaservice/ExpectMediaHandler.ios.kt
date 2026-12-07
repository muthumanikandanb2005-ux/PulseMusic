package com.manikandan.data.mediaservice

import com.manikandan.common.Config.ALBUM_CLICK
import com.manikandan.common.Config.PLAYLIST_CLICK
import com.manikandan.common.Config.RADIO_CLICK
import com.manikandan.common.Config.RECOVER_TRACK_QUEUE
import com.manikandan.common.Config.SHARE
import com.manikandan.common.Config.SONG_CLICK
import com.manikandan.common.Config.VIDEO_CLICK
import com.manikandan.common.LOCAL_PLAYLIST_ID
import com.manikandan.common.SPONSOR_BLOCK_MIN_SEGMENT_SECONDS
import com.manikandan.common.SPONSOR_BLOCK_SKIP_MARGIN_MS
import com.manikandan.data.service.SpotifyTrackCache
import com.manikandan.domain.data.entities.NewFormatEntity
import com.manikandan.domain.data.entities.SongEntity
import com.manikandan.domain.data.model.browse.album.Track
import com.manikandan.domain.data.model.mediaService.SponsorSkipSegments
import com.manikandan.domain.data.player.GenericCastState
import com.manikandan.domain.data.player.GenericCommandButton
import com.manikandan.domain.data.player.GenericMediaItem
import com.manikandan.domain.data.player.PlayerConstants
import com.manikandan.domain.data.player.PlayerError
import com.manikandan.domain.extension.toGenericMediaItem
import com.manikandan.domain.extension.toSongEntity
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.manager.DataStoreManager.Values.TRUE
import com.manikandan.domain.mediaservice.handler.ControlState
import com.manikandan.domain.mediaservice.handler.HearingSafetyStatus
import com.manikandan.domain.mediaservice.handler.ListeningHealthState
import com.manikandan.domain.mediaservice.handler.MediaPlayerHandler
import com.manikandan.domain.mediaservice.handler.NowPlayingTrackState
import com.manikandan.domain.mediaservice.handler.PlayerEvent
import com.manikandan.domain.mediaservice.handler.QueueData
import com.manikandan.domain.mediaservice.handler.RepeatState
import com.manikandan.domain.mediaservice.handler.SimpleMediaState
import com.manikandan.domain.mediaservice.handler.SleepTimerState
import com.manikandan.domain.mediaservice.handler.ToastType
import com.manikandan.domain.mediaservice.player.MediaPlayerInterface
import com.manikandan.domain.mediaservice.player.MediaPlayerListener
import com.manikandan.domain.repository.AnalyticsRepository
import com.manikandan.domain.repository.LocalPlaylistRepository
import com.manikandan.domain.repository.SongRepository
import com.manikandan.domain.repository.StreamRepository
import com.manikandan.domain.utils.Resource
import com.manikandan.domain.utils.connectArtists
import com.manikandan.domain.utils.toListName
import com.manikandan.domain.utils.toSongEntity
import com.manikandan.domain.utils.toTrack
import com.manikandan.logger.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970

private const val TAG = "IosMediaPlayerHandler"

internal class IosMediaPlayerHandler(
    private val dataStoreManager: DataStoreManager,
    private val songRepository: SongRepository,
    private val streamRepository: StreamRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val coroutineScope: CoroutineScope,
) : MediaPlayerHandler,
    MediaPlayerListener {
    private val iosPlayer = IosAudioPlayer(coroutineScope, dataStoreManager, streamRepository)
    override val player: MediaPlayerInterface = iosPlayer

    private val _simpleMediaState = MutableStateFlow<SimpleMediaState>(SimpleMediaState.Initial)
    override val simpleMediaState: StateFlow<SimpleMediaState> = _simpleMediaState.asStateFlow()

    private val _nowPlaying = MutableStateFlow<GenericMediaItem?>(null)
    override val nowPlaying: StateFlow<GenericMediaItem?> = _nowPlaying.asStateFlow()

    private val _queueData = MutableStateFlow<QueueData?>(null)
    override val queueData: StateFlow<QueueData?> = _queueData.asStateFlow()

    private val _controlState =
        MutableStateFlow(
            ControlState(
                isPlaying = false,
                isShuffle = false,
                repeatState = RepeatState.None,
                isLiked = false,
                isNextAvailable = false,
                isPreviousAvailable = false,
                isCrossfading = false,
                volume = 1f,
            ),
        )
    override val controlState: StateFlow<ControlState> = _controlState.asStateFlow()

    private val _nowPlayingState = MutableStateFlow(NowPlayingTrackState.initial())
    override val nowPlayingState: StateFlow<NowPlayingTrackState> = _nowPlayingState.asStateFlow()

    private val _sleepTimerState = MutableStateFlow(SleepTimerState(isDone = true, timeRemaining = 0))
    override val sleepTimerState: StateFlow<SleepTimerState> = _sleepTimerState.asStateFlow()

    private val _skipSegments = MutableStateFlow<List<SponsorSkipSegments>?>(null)
    override val skipSegments: StateFlow<List<SponsorSkipSegments>?> = _skipSegments.asStateFlow()

    private val _format = MutableStateFlow<NewFormatEntity?>(null)
    override val format: StateFlow<NewFormatEntity?> = _format.asStateFlow()

    private val _currentSongIndex = MutableStateFlow(0)
    override val currentSongIndex: StateFlow<Int> = _currentSongIndex.asStateFlow()

    private val _castState = MutableStateFlow(GenericCastState.NOT_CASTING)
    override val castState: StateFlow<GenericCastState> = _castState.asStateFlow()

    private val _discoveryRatio = MutableStateFlow(0.20f)
    override val discoveryRatio: StateFlow<Float> = _discoveryRatio.asStateFlow()

    private val _listeningHealthState =
        MutableStateFlow(
            ListeningHealthState(
                sessionMinutes = 0,
                todayMinutes = 0,
                isHeadphonesActive = false,
                currentVolumeRatio = 0.5f,
                hearingSafetyStatus = HearingSafetyStatus.SAFE,
            ),
        )
    override val listeningHealthState: StateFlow<ListeningHealthState> = _listeningHealthState.asStateFlow()

    override var onUpdateNotification: (List<GenericCommandButton>) -> Unit = {}
    override var pushPlayerError: (PlayerError) -> Unit = {}
    override var showToast: (ToastType) -> Unit = {}

    private var progressJob: Job? = null
    private var bufferedJob: Job? = null
    private var sleepJob: Job? = null
    private var loadQueueJob: Job? = null
    private var loadMoreJob: Job? = null
    private var sponsorJob: Job? = null
    private var lastLoadedTrackId: String? = null
    private var isExplicitAllowedCached: Boolean = true
    private var lastSkippedSegmentEndMs: Long = -1L

    private val nowPlayingCenter =
        IosNowPlayingCenter(
            scope = coroutineScope,
            onPlay = { coroutineScope.launch { if (!player.isPlaying) onPlayerEvent(PlayerEvent.PlayPause) } },
            onPause = { coroutineScope.launch { if (player.isPlaying) onPlayerEvent(PlayerEvent.PlayPause) } },
            onTogglePlayPause = { coroutineScope.launch { onPlayerEvent(PlayerEvent.PlayPause) } },
            onNext = { coroutineScope.launch { onPlayerEvent(PlayerEvent.Next) } },
            onPrevious = { coroutineScope.launch { onPlayerEvent(PlayerEvent.Previous) } },
            onSeekTo = { posMs ->
                player.seekTo(posMs)
                updateLockScreenPlayback()
            },
            onSeekBack = { coroutineScope.launch { onPlayerEvent(PlayerEvent.Backward) } },
            onSeekForward = { coroutineScope.launch { onPlayerEvent(PlayerEvent.Forward) } },
        )

    init {
        iosPlayer.addListener(this)
        iosPlayer.onTrackMetadataChanged = { item, index, count ->
            syncNowPlayingMetadata(item, index, count)
        }
        nowPlayingCenter.registerCommands()

        coroutineScope.launch(Dispatchers.IO) {
            runCatching {
                isExplicitAllowedCached = dataStoreManager.explicitContentEnabled.first() == TRUE
                _discoveryRatio.value = dataStoreManager.discoveryRatio.first()
                player.volume = dataStoreManager.playerVolume.first()
                if (dataStoreManager.saveStateOfPlayback.first() == TRUE) {
                    val shuffled = dataStoreManager.shuffleKey.first() == TRUE
                    val repeatMode =
                        when (dataStoreManager.repeatKey.first()) {
                            DataStoreManager.REPEAT_ONE -> PlayerConstants.REPEAT_MODE_ONE
                            DataStoreManager.REPEAT_ALL -> PlayerConstants.REPEAT_MODE_ALL
                            else -> PlayerConstants.REPEAT_MODE_OFF
                        }
                    player.shuffleModeEnabled = shuffled
                    player.repeatMode = repeatMode
                    _controlState.update {
                        it.copy(
                            isShuffle = shuffled,
                            repeatState = repeatMode.toRepeatState(),
                        )
                    }
                }
                mayBeRestoreQueue()
            }.onFailure { Logger.w(TAG, "iOS state restore error: ${it.message}") }
        }
    }

    override suspend fun onPlayerEvent(playerEvent: PlayerEvent) {
        when (playerEvent) {
            PlayerEvent.PlayPause -> {
                if (player.isPlaying) player.pause() else player.play()
                updateLockScreenPlayback()
            }
            PlayerEvent.Backward -> {
                player.seekBack()
                updateLockScreenPlayback()
            }
            PlayerEvent.Forward -> {
                player.seekForward()
                updateLockScreenPlayback()
            }
            PlayerEvent.Stop -> {
                player.stop()
                nowPlayingCenter.clear()
            }
            PlayerEvent.Next -> {
                player.seekToNext()
                mayBeLoadMoreNearEnd()
            }
            PlayerEvent.Previous -> player.seekToPrevious()
            PlayerEvent.SkipToPrevious -> player.seekToPreviousMediaItem()
            PlayerEvent.Shuffle -> {
                val next = !player.shuffleModeEnabled
                player.shuffleModeEnabled = next
                _controlState.update { it.copy(isShuffle = next) }
                dataStoreManager.recoverShuffleAndRepeatKey(next, player.repeatMode)
            }
            PlayerEvent.Repeat -> {
                val nextRepeat =
                    when (player.repeatMode) {
                        PlayerConstants.REPEAT_MODE_OFF -> PlayerConstants.REPEAT_MODE_ALL
                        PlayerConstants.REPEAT_MODE_ALL -> PlayerConstants.REPEAT_MODE_ONE
                        else -> PlayerConstants.REPEAT_MODE_OFF
                    }
                player.repeatMode = nextRepeat
                _controlState.update { it.copy(repeatState = nextRepeat.toRepeatState()) }
                dataStoreManager.recoverShuffleAndRepeatKey(player.shuffleModeEnabled, nextRepeat)
            }
            is PlayerEvent.UpdateProgress -> {
                val dur = player.duration
                if (dur > 0) {
                    val posMs = ((playerEvent.newProgress.coerceIn(0f, 100f) / 100f) * dur).toLong()
                    player.seekTo(posMs)
                    _simpleMediaState.value = SimpleMediaState.Progress(posMs)
                    updateLockScreenPlayback()
                }
            }
            PlayerEvent.ToggleLike -> toggleLike()
            is PlayerEvent.UpdateVolume -> {
                val clamped = playerEvent.newVolume.coerceIn(0f, 1f)
                player.volume = clamped
                _controlState.update { it.copy(volume = clamped) }
                dataStoreManager.setPlayerVolume(clamped)
            }
        }
    }

    override fun toggleRadio() {
        val current = _nowPlayingState.value.track ?: return
        getRelated(current.videoId)
    }

    override fun toggleLike() {
        like(!_controlState.value.isLiked)
    }

    override fun like(liked: Boolean) {
        val id = _nowPlayingState.value.mediaItem.mediaId
        if (id.isBlank()) return
        _controlState.update { it.copy(isLiked = liked) }
        coroutineScope.launch(Dispatchers.IO) {
            songRepository.updateLikeStatus(id, if (liked) 1 else 0)
            if (liked) {
                songRepository.addToYouTubeLiked(id).firstOrNull()
            } else {
                songRepository.removeFromYouTubeLiked(id).firstOrNull()
            }
        }
    }

    override fun resetSongAndQueue() {
        player.clearMediaItems()
        _queueData.value = QueueData()
        _nowPlaying.value = null
        _nowPlayingState.value = NowPlayingTrackState.initial()
        _skipSegments.value = null
        nowPlayingCenter.clear()
    }

    override fun sleepStart(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            sleepStop()
            return
        }
        val totalSeconds = minutes * 60
        _sleepTimerState.value = SleepTimerState(isDone = false, timeRemaining = totalSeconds)
        sleepJob =
            coroutineScope.launch {
                var remaining = totalSeconds
                while (remaining > 0) {
                    delay(1000L)
                    remaining--
                    _sleepTimerState.value = SleepTimerState(isDone = false, timeRemaining = remaining)
                    player.sleepFadeFactor = if (remaining < 10) (remaining / 10f).coerceIn(0.05f, 1f) else 1f
                }
                player.pause()
                player.sleepFadeFactor = 1f
                _sleepTimerState.value = SleepTimerState(isDone = true, timeRemaining = 0)
            }
    }

    override fun sleepStop() {
        sleepJob?.cancel()
        player.sleepFadeFactor = 1f
        _sleepTimerState.value = SleepTimerState(isDone = true, timeRemaining = 0)
    }

    override fun removeMediaItem(position: Int) {
        player.removeMediaItem(position)
        _queueData.update { current ->
            val list = current?.data?.listTracks?.toMutableList() ?: return@update current
            if (position in list.indices) {
                list.removeAt(position)
            }
            current.copy(data = current.data.copy(listTracks = list))
        }
        refreshAvailability()
    }

    override fun addMediaItem(mediaItem: GenericMediaItem, playWhenReady: Boolean) {
        player.playWhenReady = playWhenReady
        player.setMediaItem(mediaItem)
    }

    override fun clearMediaItems() {
        player.clearMediaItems()
    }

    override fun addMediaItemList(mediaItemList: List<GenericMediaItem>) {
        mediaItemList.forEach { player.addMediaItem(it) }
        refreshAvailability()
    }

    override fun playMediaItemInMediaSource(index: Int) {
        val target = if (player.shuffleModeEnabled) player.getUnshuffledIndex(index) else index
        player.playWhenReady = true
        player.seekTo(target, 0L)
    }

    override fun currentSongIndex(): Int = player.currentMediaItemIndex

    override fun currentOrderIndex(): Int {
        val currentId = player.currentMediaItem?.mediaId ?: return currentSongIndex()
        val tracks = _queueData.value?.data?.listTracks.orEmpty()
        val idx = tracks.indexOfFirst { it.videoId == currentId }
        return if (idx >= 0) idx else currentSongIndex()
    }

    override suspend fun swap(from: Int, to: Int) {
        if (from == to) return
        val list = _queueData.value?.data?.listTracks?.toMutableList() ?: return
        if (from !in list.indices || to !in list.indices) return
        player.moveMediaItem(from, to)
        val moved = list.removeAt(from)
        list.add(to, moved)
        _queueData.update { it?.copy(data = it.data.copy(listTracks = list)) }
    }

    override fun resetCrossfade() {
        _controlState.update { it.copy(isCrossfading = false) }
    }

    override fun shufflePlaylist(randomTrackIndex: Int) {
        loadPlaylistOrAlbum(index = randomTrackIndex)
    }

    override fun loadMore() {
        if (loadMoreJob?.isActive == true) return
        val currentQueue = _queueData.value ?: return
        val playlistId = currentQueue.data.playlistId ?: return
        val continuation = currentQueue.data.continuation ?: return
        if (playlistId.startsWith(LOCAL_PLAYLIST_ID)) return

        loadMoreJob =
            coroutineScope.launch(Dispatchers.IO) {
                val res = songRepository.getContinueTrack(playlistId, continuation).firstOrNull()
                val nextTracks = res?.first
                if (!nextTracks.isNullOrEmpty()) {
                    _queueData.update { q ->
                        q?.copy(
                            data = q.data.copy(continuation = res.second),
                        )
                    }
                    loadMoreCatalog(nextTracks)
                }
            }
    }

    override fun getRelated(videoId: String) {
        loadQueueJob?.cancel()
        loadQueueJob =
            coroutineScope.launch(Dispatchers.IO) {
                _queueData.update { (it ?: QueueData()).copy(queueState = QueueData.StateSource.STATE_INITIALIZING) }
                songRepository.getRelatedData(videoId).collect { resource ->
                    when (resource) {
                        is Resource.Success -> {
                            val tracks = resource.data?.first.orEmpty()
                            val continuation = resource.data?.second
                            val filtered = tracks.filter { it.videoId != videoId }
                            _queueData.update { current ->
                                val base = (current ?: QueueData())
                                val seed = base.data.listTracks.take(1)
                                base.copy(
                                    queueState = QueueData.StateSource.STATE_INITIALIZED,
                                    data =
                                        base.data.copy(
                                            listTracks = seed + filtered,
                                            continuation = continuation,
                                        ),
                                )
                            }
                            filtered.forEach { player.addMediaItem(it.toGenericMediaItem()) }
                            refreshAvailability()
                        }
                        is Resource.Error -> {
                            _queueData.update { (it ?: QueueData()).copy(queueState = QueueData.StateSource.STATE_ERROR) }
                        }
                    }
                }
            }
    }

    override fun setQueueData(queueData: QueueData.Data) {
        _queueData.value = QueueData(queueState = QueueData.StateSource.STATE_CREATED, data = queueData)
    }

    override fun getCurrentMediaItem(): GenericMediaItem? = player.currentMediaItem

    override suspend fun moveItemUp(position: Int) {
        if (position > 0) swap(position, position - 1)
    }

    override suspend fun moveItemDown(position: Int) {
        val size = _queueData.value?.data?.listTracks?.size ?: 0
        if (position + 1 < size) swap(position, position + 1)
    }

    override fun addFirstMediaItemToIndex(mediaItem: GenericMediaItem?, index: Int) {
        mediaItem ?: return
        player.addMediaItem(index, mediaItem)
        refreshAvailability()
    }

    override fun reset() {
        resetSongAndQueue()
    }

    override suspend fun load(downloaded: Int, index: Int?) {
        val currentTracks = _queueData.value?.data?.listTracks.orEmpty()
        if (currentTracks.isEmpty()) return
        val existingFirstId = player.currentMediaItem?.mediaId
        currentTracks.forEach { track ->
            if (track.videoId != existingFirstId) {
                player.addMediaItem(track.toGenericMediaItem())
            }
        }
        _queueData.update { it?.copy(queueState = QueueData.StateSource.STATE_INITIALIZED) }
        refreshAvailability()
    }

    override suspend fun loadMoreCatalog(listTrack: ArrayList<Track>, isAddToQueue: Boolean) {
        val currentIds = _queueData.value?.data?.listTracks?.map { it.videoId }?.toHashSet() ?: hashSetOf()
        val unique = listTrack.filter { currentIds.add(it.videoId) }
        if (unique.isEmpty()) return
        _queueData.update { q ->
            q?.copy(
                queueState = QueueData.StateSource.STATE_INITIALIZED,
                data = q.data.copy(listTracks = q.data.listTracks + unique),
            )
        }
        unique.forEach { player.addMediaItem(it.toGenericMediaItem()) }
        refreshAvailability()
    }

    override suspend fun updateCatalog(downloaded: Int, index: Int?): Boolean {
        load(downloaded = downloaded, index = index)
        return true
    }

    override fun addQueueToPlayer() {
        loadQueueJob?.cancel()
        loadQueueJob = coroutineScope.launch { load() }
    }

    override fun loadPlaylistOrAlbum(index: Int?) {
        loadQueueJob?.cancel()
        loadQueueJob = coroutineScope.launch { load(index = index) }
    }

    override fun setCurrentSongIndex(index: Int) {
        _currentSongIndex.value = index
    }

    override suspend fun playNext(track: Track) {
        val targetIndex = (player.currentMediaItemIndex + 1).coerceAtLeast(0)
        player.addMediaItem(targetIndex, track.toGenericMediaItem())
        _queueData.update { q ->
            val current = q ?: QueueData()
            val list = current.data.listTracks.toMutableList()
            val safeIdx = targetIndex.coerceIn(0, list.size)
            list.add(safeIdx, track)
            current.copy(data = current.data.copy(listTracks = list))
        }
        refreshAvailability()
    }

    override suspend fun <T> loadMediaItem(anyTrack: T, type: String, index: Int?) {
        val track =
            when (anyTrack) {
                is Track -> anyTrack
                is SongEntity -> anyTrack.toTrack()
                else -> return
            }
        if (track.isExplicit && !isExplicitAllowedCached) {
            showToast(ToastType.ExplicitContent)
            return
        }
        if (track.videoId.startsWith("sp_track:")) {
            SpotifyTrackCache.putAll(listOf(track))
        }
        coroutineScope.launch(Dispatchers.IO) {
            songRepository.insertSong(track.toSongEntity()).firstOrNull()
            track.durationSeconds?.let { songRepository.updateDurationSeconds(it, track.videoId) }
        }
        clearMediaItems()
        val mediaItem = track.toGenericMediaItem()
        _queueData.update { q ->
            val base = q ?: QueueData()
            base.copy(
                data =
                    base.data.copy(
                        firstPlayedTrack = track,
                        listTracks = if (type in listOf(PLAYLIST_CLICK, ALBUM_CLICK, RADIO_CLICK)) base.data.listTracks else listOf(track),
                    ),
            )
        }
        addMediaItem(mediaItem, playWhenReady = type != RECOVER_TRACK_QUEUE)
        when (type) {
            SONG_CLICK, VIDEO_CLICK, SHARE -> getRelated(track.videoId)
            PLAYLIST_CLICK, ALBUM_CLICK, RADIO_CLICK -> loadPlaylistOrAlbum(index)
        }
    }

    override fun getPlayerDuration(): Long = player.duration

    override fun getProgress(): Long = player.currentPosition

    override fun startProgressUpdate() {
        progressJob?.cancel()
        progressJob =
            coroutineScope.launch {
                var saveElapsedMs = 0L
                val tickMs = 33L
                while (true) {
                    delay(tickMs)
                    val pos = player.currentPosition
                    _simpleMediaState.value = SimpleMediaState.Progress(pos)
                    checkSponsorSkipSegments(pos)
                    saveElapsedMs += tickMs
                    if (saveElapsedMs >= 5000L) {
                        saveElapsedMs = 0L
                        mayBeSavePlaybackState()
                    }
                }
            }
    }

    override fun stopProgressUpdate() {
        progressJob?.cancel()
    }

    override fun startBufferedUpdate() {
        bufferedJob?.cancel()
        bufferedJob =
            coroutineScope.launch {
                while (true) {
                    delay(500L)
                    _simpleMediaState.value = SimpleMediaState.Loading(player.bufferedPercentage, player.duration)
                }
            }
    }

    override fun stopBufferedUpdate() {
        bufferedJob?.cancel()
    }

    override fun mayBeNormalizeVolume() {
        // AVPlayer output respects control volume directly on iOS
    }

    override fun mayBeSaveRecentSong(runBlocking: Boolean) {
        val currentId = _nowPlayingState.value.songEntity?.videoId ?: return
        val pos = player.currentPosition
        val playlistName = _queueData.value?.data?.playlistName ?: ""
        val tracks = _queueData.value?.data?.listTracks.orEmpty()
        val block: suspend () -> Unit = {
            runCatching {
                dataStoreManager.saveRecentSong(currentId, pos)
                dataStoreManager.setPlaylistFromSaved(playlistName)
                if (tracks.isNotEmpty()) {
                    songRepository.recoverQueue(tracks)
                }
            }
        }
        if (runBlocking) {
            runBlocking { block() }
        } else {
            coroutineScope.launch(Dispatchers.IO) { block() }
        }
    }

    override fun mayBeSavePlaybackState() {
        mayBeSaveRecentSong(runBlocking = false)
    }

    override fun mayBeRestoreQueue() {
        coroutineScope.launch(Dispatchers.IO) {
            if (dataStoreManager.saveRecentSongAndQueue.first() != TRUE) return@launch
            val savedId = dataStoreManager.recentMediaId.first()
            if (savedId.isBlank()) return@launch
            val savedPos = dataStoreManager.recentPosition.first().toLongOrNull() ?: 0L
            val savedQueue = songRepository.getSavedQueue().firstOrNull().orEmpty().flatMap { it.listTrack }
            if (savedQueue.isEmpty()) return@launch
            val targetIdx = savedQueue.indexOfFirst { it.videoId == savedId }.coerceAtLeast(0)
            _queueData.value =
                QueueData(
                    queueState = QueueData.StateSource.STATE_INITIALIZED,
                    data =
                        QueueData.Data(
                            listTracks = savedQueue,
                            playlistName = dataStoreManager.playlistFromSaved.first(),
                        ),
                )
            player.playWhenReady = false
            savedQueue.forEach { player.addMediaItem(it.toGenericMediaItem()) }
            if (targetIdx > 0 || savedPos > 0L) {
                player.seekTo(targetIdx, savedPos)
            }
            refreshAvailability()
        }
    }

    override suspend fun restoreQueueAndPlay(): Boolean {
        val savedQueue = songRepository.getSavedQueue().firstOrNull().orEmpty().flatMap { it.listTrack }
        if (savedQueue.isEmpty()) return false
        val savedId = dataStoreManager.recentMediaId.first()
        val savedPos = dataStoreManager.recentPosition.first().toLongOrNull() ?: 0L
        val targetIdx = savedQueue.indexOfFirst { it.videoId == savedId }.coerceAtLeast(0)
        clearMediaItems()
        _queueData.value =
            QueueData(
                queueState = QueueData.StateSource.STATE_INITIALIZED,
                data = QueueData.Data(listTracks = savedQueue),
            )
        player.playWhenReady = true
        savedQueue.forEach { player.addMediaItem(it.toGenericMediaItem()) }
        player.seekTo(targetIdx, savedPos)
        refreshAvailability()
        return true
    }

    override fun shouldReleaseOnTaskRemoved(): Boolean = false

    override fun release() {
        progressJob?.cancel()
        bufferedJob?.cancel()
        sleepJob?.cancel()
        loadQueueJob?.cancel()
        loadMoreJob?.cancel()
        sponsorJob?.cancel()
        nowPlayingCenter.release()
        iosPlayer.release()
    }

    override fun setDiscoveryRatio(ratio: Float) {
        val clamped = ratio.coerceIn(0f, 1f)
        _discoveryRatio.value = clamped
        coroutineScope.launch(Dispatchers.IO) {
            dataStoreManager.setDiscoveryRatio(clamped)
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        when (playbackState) {
            PlayerConstants.STATE_READY -> {
                _simpleMediaState.value = SimpleMediaState.Ready(player.duration)
                updateLockScreenPlayback()
            }
            PlayerConstants.STATE_BUFFERING -> {
                _simpleMediaState.value = SimpleMediaState.Buffering(player.currentPosition)
            }
            PlayerConstants.STATE_ENDED -> {
                stopProgressUpdate()
                _simpleMediaState.value = SimpleMediaState.Ended
                updateLockScreenPlayback()
            }
            else -> _simpleMediaState.value = SimpleMediaState.Initial
        }
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        _controlState.update { it.copy(isPlaying = isPlaying) }
        if (isPlaying) {
            startProgressUpdate()
        } else {
            stopProgressUpdate()
            mayBeSaveRecentSong(runBlocking = false)
        }
        updateLockScreenPlayback()
    }

    override fun onMediaItemTransition(mediaItem: GenericMediaItem?, reason: Int) {
        val idx = player.currentMediaItemIndex
        _currentSongIndex.value = idx
        refreshAvailability()
        mayBeLoadMoreNearEnd()
        lastSkippedSegmentEndMs = -1L
        mediaItem?.mediaId?.let { id ->
            if (id != lastLoadedTrackId) {
                lastLoadedTrackId = id
                fetchSponsorSegments(id)
                coroutineScope.launch(Dispatchers.IO) {
                    val song = songRepository.getSongById(id).firstOrNull()
                    if (song != null) {
                        _controlState.update { it.copy(isLiked = song.liked) }
                    }
                    songRepository.updateListenCount(id)
                }
            }
        }
    }

    override fun onPlayerError(error: PlayerError) {
        pushPlayerError(error)
        showToast(ToastType.PlayerError(error.message ?: error.errorCodeName))
    }

    private fun syncNowPlayingMetadata(item: GenericMediaItem?, index: Int, count: Int) {
        _nowPlaying.value = item
        if (item == null) {
            _nowPlayingState.value = NowPlayingTrackState.initial()
            nowPlayingCenter.clear()
            return
        }
        val track = _queueData.value?.data?.listTracks?.firstOrNull { it.videoId == item.mediaId }
        val songEntity = track?.toSongEntity() ?: item.toSongEntity()
        _nowPlayingState.value = NowPlayingTrackState(mediaItem = item, track = track, songEntity = songEntity)
        nowPlayingCenter.updateMetadata(
            title = item.metadata.title ?: track?.title ?: "",
            artist = item.metadata.artist ?: track?.artists?.toListName()?.connectArtists() ?: "",
            album = item.metadata.albumTitle ?: track?.album?.name ?: "",
            durationMs = player.duration,
            elapsedMs = player.currentPosition,
            isPlaying = player.isPlaying,
            artworkUrl = item.metadata.artworkUri ?: songEntity.thumbnails,
            queueIndex = index,
            queueCount = count.coerceAtLeast(1),
        )
        nowPlayingCenter.updateCommandAvailability(player.hasNextMediaItem(), player.hasPreviousMediaItem())
    }

    private fun updateLockScreenPlayback() {
        nowPlayingCenter.updatePlaybackState(
            isPlaying = player.isPlaying,
            elapsedMs = player.currentPosition,
            durationMs = player.duration,
        )
    }

    private fun refreshAvailability() {
        val next = player.hasNextMediaItem()
        val prev = player.hasPreviousMediaItem()
        _controlState.update { it.copy(isNextAvailable = next, isPreviousAvailable = prev) }
        nowPlayingCenter.updateCommandAvailability(next, prev)
    }

    private fun mayBeLoadMoreNearEnd() {
        val total = player.mediaItemCount
        if (total > 0 && player.currentMediaItemIndex >= total - 2) {
            loadMore()
        }
    }

    private fun fetchSponsorSegments(videoId: String) {
        sponsorJob?.cancel()
        sponsorJob =
            coroutineScope.launch(Dispatchers.IO) {
                if (dataStoreManager.sponsorBlockEnabled.first() != TRUE) {
                    _skipSegments.value = null
                    return@launch
                }
                val categories = dataStoreManager.getSponsorBlockCategories()
                streamRepository.getSkipSegments(videoId).collect { res ->
                    when (res) {
                        is Resource.Success -> {
                            _skipSegments.value =
                                res.data?.filter { seg ->
                                    categories.isEmpty() || seg.category in categories
                                }
                        }
                        else -> Unit
                    }
                }
            }
    }

    private fun checkSponsorSkipSegments(positionMs: Long) {
        val segments = _skipSegments.value.orEmpty()
        for (seg in segments) {
            val startSec = seg.segment.firstOrNull() ?: continue
            val endSec = seg.segment.getOrNull(1) ?: continue
            if (endSec - startSec < SPONSOR_BLOCK_MIN_SEGMENT_SECONDS) continue
            val startMs = (startSec * 1000.0).toLong()
            val endMs = (endSec * 1000.0).toLong()
            if (positionMs in startMs until (endMs - SPONSOR_BLOCK_SKIP_MARGIN_MS) && endMs != lastSkippedSegmentEndMs) {
                lastSkippedSegmentEndMs = endMs
                player.seekTo(endMs)
                break
            }
        }
    }

    private fun Int.toRepeatState(): RepeatState =
        when (this) {
            PlayerConstants.REPEAT_MODE_ONE -> RepeatState.One
            PlayerConstants.REPEAT_MODE_ALL -> RepeatState.All
            else -> RepeatState.None
        }
}

actual fun createMediaServiceHandler(
    dataStoreManager: DataStoreManager,
    songRepository: SongRepository,
    streamRepository: StreamRepository,
    localPlaylistRepository: LocalPlaylistRepository,
    analyticsRepository: AnalyticsRepository,
    coroutineScope: CoroutineScope,
): MediaPlayerHandler =
    IosMediaPlayerHandler(
        dataStoreManager = dataStoreManager,
        songRepository = songRepository,
        streamRepository = streamRepository,
        localPlaylistRepository = localPlaylistRepository,
        analyticsRepository = analyticsRepository,
        coroutineScope = coroutineScope,
    )
