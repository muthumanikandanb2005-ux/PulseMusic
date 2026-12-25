package com.pulse.music.viewModel

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.viewModelScope
import com.manikandan.common.Config.ALBUM_CLICK
import com.manikandan.common.Config.DOWNLOAD_CACHE
import com.manikandan.common.Config.PLAYLIST_CLICK
import com.manikandan.common.Config.RECOVER_TRACK_QUEUE
import com.manikandan.common.Config.SHARE
import com.manikandan.common.Config.SONG_CLICK
import com.manikandan.common.Config.VIDEO_CLICK
import com.manikandan.common.SELECTED_LANGUAGE
import com.manikandan.common.STATUS_DONE
import com.manikandan.common.MERGING_DATA_TYPE
import com.manikandan.domain.data.entities.AlbumEntity
import com.manikandan.domain.data.entities.DownloadState
import com.manikandan.domain.data.entities.LocalPlaylistEntity
import com.manikandan.domain.data.entities.LyricsEntity
import com.manikandan.domain.data.entities.NewFormatEntity
import com.manikandan.domain.data.entities.PlaylistEntity
import com.manikandan.domain.data.entities.NotificationEntity
import com.manikandan.domain.data.entities.SongEntity
import com.manikandan.domain.data.entities.SongInfoEntity
import com.manikandan.domain.data.entities.TranslatedLyricsEntity
import com.manikandan.domain.data.model.browse.album.Track
import com.manikandan.domain.data.model.canvas.CanvasResult
import com.manikandan.domain.data.model.download.DownloadProgress
import com.manikandan.domain.data.model.intent.GenericIntent
import com.manikandan.domain.data.model.metadata.Lyrics
import com.manikandan.domain.data.model.streams.TimeLine
import com.manikandan.domain.data.model.update.UpdateData
import com.manikandan.domain.data.player.GenericCastState
import com.manikandan.domain.extension.decodeHtmlEntities
import com.manikandan.domain.extension.isSong
import com.manikandan.domain.extension.isVideo
import com.manikandan.domain.extension.toGenericMediaItem
import com.manikandan.domain.extension.toSongEntity
import com.manikandan.domain.extension.upgradeArtworkUrl
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.data.model.lyrics.RomanizationLanguage
import com.manikandan.domain.manager.DataStoreManager.Values.FALSE
import com.manikandan.domain.manager.DataStoreManager.Values.TRUE
import com.manikandan.domain.mediaservice.handler.ControlState
import com.manikandan.domain.mediaservice.handler.DownloadHandler
import com.manikandan.domain.mediaservice.handler.NowPlayingTrackState
import com.manikandan.domain.mediaservice.handler.PlayerEvent
import com.manikandan.domain.mediaservice.handler.PlaylistType
import com.manikandan.domain.mediaservice.handler.QueueData
import com.manikandan.domain.mediaservice.handler.RepeatState
import com.manikandan.domain.mediaservice.handler.SimpleMediaState
import com.manikandan.domain.mediaservice.handler.SleepTimerState
import com.manikandan.domain.repository.AlbumRepository
import com.manikandan.domain.repository.CacheRepository
import com.manikandan.domain.repository.CommonRepository
import com.manikandan.domain.repository.LocalPlaylistRepository
import com.manikandan.domain.repository.LyricsCanvasRepository
import com.manikandan.domain.repository.PlaylistRepository
import com.manikandan.domain.repository.SongRepository
import com.manikandan.domain.repository.StreamRepository
import com.manikandan.domain.repository.UpdateRepository
import com.manikandan.domain.utils.Resource
import com.manikandan.domain.utils.toListName
import com.manikandan.domain.utils.toLyrics
import com.manikandan.domain.utils.toLyricsEntity
import com.manikandan.domain.utils.toSongEntity
import com.manikandan.domain.utils.toSyncedLyrics
import com.manikandan.domain.utils.toTrack
import com.pulse.music.expect.ui.isCellularNetwork
import com.manikandan.logger.LogLevel
import com.manikandan.logger.Logger
import org.koin.core.component.inject
import com.pulse.music.expect.downloadAndInstallAppUpdate
import com.pulse.music.expect.getDownloadFolderPath
import com.pulse.music.expect.notifyAppUpdateAvailable
import com.pulse.music.expect.ui.toByteArray
import com.pulse.music.getPlatform
import com.pulse.music.utils.VersionManager
import com.pulse.music.viewModel.base.BaseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.cancellable
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.pulsemusic.lastfm.completeLogin
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.added_to_queue
import pulsemusic.composeapp.generated.resources.added_to_youtube_liked
import pulsemusic.composeapp.generated.resources.error
import pulsemusic.composeapp.generated.resources.lastfm_login_failed
import pulsemusic.composeapp.generated.resources.login_success
import pulsemusic.composeapp.generated.resources.play_next
import pulsemusic.composeapp.generated.resources.removed_from_youtube_liked
import pulsemusic.composeapp.generated.resources.shared
import pulsemusic.composeapp.generated.resources.updated
import pulsemusic.composeapp.generated.resources.vote_submitted
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.SYSTEM
import kotlin.math.abs
import kotlin.reflect.KClass

// DataStore key for the kotlin-footguns star prompt. Cleared on every version bump,
// so the ask comes back after an update - same policy as OPEN_APP_TIME.
const val FOOTGUNS_STAR_KEY = "footguns_starred"

@OptIn(ExperimentalCoroutinesApi::class)
class SharedViewModel(
    private val dataStoreManager: DataStoreManager,
    private val streamRepository: StreamRepository,
    private val updateRepository: UpdateRepository,
    private val songRepository: SongRepository,
    private val albumRepository: AlbumRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
    private val playlistRepository: PlaylistRepository,
    private val lyricsCanvasRepository: LyricsCanvasRepository,
    private val cacheRepository: CacheRepository,
) : BaseViewModel() {
    var isFirstLiked: Boolean = false
    var isFirstMiniplayer: Boolean = false
    var isFirstSuggestions: Boolean = false
    var showedUpdateDialog: Boolean = false

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate

    private var _liked: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val liked: SharedFlow<Boolean> = _liked.asSharedFlow()

    var isServiceRunning: Boolean = false

    private var _sleepTimerState = MutableStateFlow(SleepTimerState(false, 0))
    val sleepTimerState: StateFlow<SleepTimerState> = _sleepTimerState

    private var regionCode: String? = null
    private var language: String? = null

    private var _format: MutableStateFlow<NewFormatEntity?> = MutableStateFlow(null)
    val format: SharedFlow<NewFormatEntity?> = _format.asSharedFlow()

    /**
     * Which extractor and cipher decoder produced the current track's URLs, shown in the info sheet.
     *
     * Read alongside the format rather than stored with it: the format row is cached and reused,
     * while this describes the extraction that happened in this run of the app.
     */
    private val _extractSource: MutableStateFlow<String?> = MutableStateFlow(null)
    val extractSource: StateFlow<String?> = _extractSource.asStateFlow()

    private var _canvas: MutableStateFlow<CanvasResult?> = MutableStateFlow(null)
    val canvas: StateFlow<CanvasResult?> = _canvas

    private var canvasJob: Job? = null

    @kotlin.concurrent.Volatile
    private var inFlightCanvasVideoId: String? = null

    private val _intent: MutableStateFlow<GenericIntent?> = MutableStateFlow(null)
    val intent: StateFlow<GenericIntent?> = _intent

    private val _showNotificationPermissionDialog = MutableStateFlow(false)
    val showNotificationPermissionDialog: StateFlow<Boolean> = _showNotificationPermissionDialog

    private var getFormatFlowJob: Job? = null

    var playlistId: MutableStateFlow<String?> = MutableStateFlow(null)

    var isFullScreen: Boolean = false

    private var _nowPlayingState = MutableStateFlow<NowPlayingTrackState?>(null)
    val nowPlayingState: StateFlow<NowPlayingTrackState?> = _nowPlayingState

    fun getQueueDataState() = mediaPlayerHandler.queueData

    val castState: StateFlow<GenericCastState> get() = mediaPlayerHandler.castState

    val discoveryRatio: StateFlow<Float> get() = mediaPlayerHandler.discoveryRatio
    val listeningHealthState: StateFlow<com.manikandan.domain.mediaservice.handler.ListeningHealthState> get() = mediaPlayerHandler.listeningHealthState

    fun setDiscoveryRatio(ratio: Float) {
        mediaPlayerHandler.setDiscoveryRatio(ratio)
    }

    private var _controllerState =
        MutableStateFlow<ControlState>(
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
    val controllerState: StateFlow<ControlState> = _controllerState
    private val _getVideo: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val getVideo: StateFlow<Boolean> = _getVideo

    private var _timeline =
        MutableStateFlow<TimeLine>(
            TimeLine(
                current = -1L,
                total = -1L,
                bufferedPercent = 0,
                loading = false,
            ),
        )
    val timeline: StateFlow<TimeLine> = _timeline

    private val commonRepository: CommonRepository by inject()

    data class AbLoopState(
        val videoId: String = "",
        val startMs: Long? = null,
        val endMs: Long? = null,
    ) {
        val isConfigured: Boolean get() = startMs != null || endMs != null
        val isActive: Boolean get() = startMs != null && endMs != null && endMs > startMs
    }

    private val _abLoopState = MutableStateFlow(AbLoopState())
    val abLoopState: StateFlow<AbLoopState> = _abLoopState.asStateFlow()

    @kotlin.concurrent.Volatile
    private var lastAbLoopSeekMs: Long = 0L

    private val _isQueueingAiSimilar = MutableStateFlow(false)
    val isQueueingAiSimilar: StateFlow<Boolean> = _isQueueingAiSimilar.asStateFlow()

    private var lyricsJob: Job? = null
    private var currentLyricsVideoId: String? = null
    private var lyricsQueriedAccurateDurationForVideoId: String? = null

    private var _nowPlayingScreenData =
        MutableStateFlow<NowPlayingScreenData>(
            NowPlayingScreenData.initial(),
        )
    val nowPlayingScreenData: StateFlow<NowPlayingScreenData> = _nowPlayingScreenData

    private var _likeStatus = MutableStateFlow<Boolean>(false)
    val likeStatus: StateFlow<Boolean> = _likeStatus

    /**
     * Which body of the Apple Music player was open last — held by ENUM NAME so this class stays
     * ignorant of the UI enum, which is internal to the player package.
     *
     * It cannot live in the composable: that player is inside a ModalBottomSheet, so dismissing
     * the sheet disposes the whole tree and takes any rememberSaveable with it — the tab snapped
     * back to the artwork every single time it was reopened. This class is a Koin `single`, so it
     * outlives the sheet while still resetting on app restart, which is the right lifetime for
     * "where I was a moment ago".
     */
    private val _lastPlayerViewTab = MutableStateFlow<String?>(null)
    val lastPlayerViewTab: StateFlow<String?> = _lastPlayerViewTab

    @kotlin.concurrent.Volatile
    private var cachedKillServiceOnExit = false

    @kotlin.concurrent.Volatile
    private var cachedIsLoggedIn = false

    @kotlin.concurrent.Volatile
    private var cachedCombineFavAndLiked = false

    fun setLastPlayerViewTab(tabName: String) {
        _lastPlayerViewTab.value = tabName
    }

    val openAppTime: StateFlow<Int> = dataStoreManager.openAppTime.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)
    private val _shareSavedLyrics: MutableStateFlow<Boolean> = MutableStateFlow(true)
    val shareSavedLyrics: StateFlow<Boolean> get() = _shareSavedLyrics

    private var _downloadState: MutableStateFlow<DownloadHandler.Download?> = MutableStateFlow(null)
    var downloadState: StateFlow<DownloadHandler.Download?> = _downloadState.asStateFlow()

    private var songInfoJob: Job? = null

    private var _updateResponse = MutableStateFlow<UpdateData?>(null)
    val updateResponse: StateFlow<UpdateData?> = _updateResponse

    private var _recreateActivity: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val recreateActivity: StateFlow<Boolean> = _recreateActivity

    private val _reloadDestination: MutableStateFlow<KClass<*>?> = MutableStateFlow(null)
    val reloadDestination: StateFlow<KClass<*>?> = _reloadDestination.asStateFlow()

    sealed class UpdateDownloadState {
        data object Idle : UpdateDownloadState()
        data class Downloading(val progress: Float, val downloadedBytes: Long, val totalBytes: Long) : UpdateDownloadState()
        data object ReadyToInstall : UpdateDownloadState()
        data class Error(val message: String) : UpdateDownloadState()
    }

    private val _availableUpdate = MutableStateFlow<UpdateData?>(null)
    val availableUpdate: StateFlow<UpdateData?> = _availableUpdate.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow<Boolean>(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val _updateDownloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val updateDownloadState: StateFlow<UpdateDownloadState> = _updateDownloadState.asStateFlow()

    private var _downloadFileProgress = MutableStateFlow<DownloadProgress>(DownloadProgress.INIT)
    val downloadFileProgress: StateFlow<DownloadProgress> get() = _downloadFileProgress

    // Vote state for translated lyrics
    private val _translatedVoteState = MutableStateFlow<VoteData?>(null)
    val translatedVoteState: StateFlow<VoteData?> = _translatedVoteState.asStateFlow()

    // Vote state for original lyrics
    private val _lyricsVoteState = MutableStateFlow<VoteData?>(null)
    val lyricsVoteState: StateFlow<VoteData?> = _lyricsVoteState.asStateFlow()

    init {
        viewModelScope.launch {
            log("SharedViewModel init")
            VersionManager.initialize()
            if (dataStoreManager.appVersion.first() != VersionManager.getVersionName()) {
                dataStoreManager.resetOpenAppTime()
                dataStoreManager.putString(FOOTGUNS_STAR_KEY, "false")
                songRepository.clearLegacySpotifyCaches()
                dataStoreManager.setAppVersion(
                    VersionManager.getVersionName(),
                )
            }
            dataStoreManager.openApp()
            launch {
                kotlinx.coroutines.delay(3_000L)
                checkForAppUpdate(silent = true)
            }
            val timeLineJob =
                launch {
                    nowPlayingState
                        .filterNotNull()
                        .flatMapLatest { nowPlayingState ->
                            timeline.map { timeLine ->
                                Pair(timeLine, nowPlayingState)
                            }
                        }.distinctUntilChanged { old, new ->
                            (old.first.total.toString() + old.second.songEntity?.videoId).hashCode() ==
                                (new.first.total.toString() + new.second.songEntity?.videoId).hashCode()
                        }.collectLatest {
                            log("Timeline job ${(it.first.total.toString() + it.second.songEntity?.videoId).hashCode()}")
                            val nowPlaying = it.second
                            val timeline = it.first
                            if (timeline.total > 0) {
                                if (nowPlaying.mediaItem.isSong() && nowPlayingScreenData.value.canvasData == null) {
                                    val accurateDuration = (timeline.total / 1000).toInt()
                                    val targetMediaId = nowPlaying.mediaItem.mediaId.removePrefix(MERGING_DATA_TYPE.VIDEO)
                                    if (inFlightCanvasVideoId != targetMediaId && (canvasJob == null || canvasJob?.isActive != true)) {
                                        Logger.w(tag, "Duration is ${timeline.total}, query canvas for $targetMediaId ($accurateDuration s)")
                                        getCanvas(targetMediaId, accurateDuration)
                                    }
                                }
                                nowPlaying.songEntity?.let { song ->
                                    val vid = song.videoId.removePrefix(MERGING_DATA_TYPE.VIDEO)
                                    if (nowPlayingScreenData.value.lyricsData == null &&
                                        lyricsQueriedAccurateDurationForVideoId != vid &&
                                        (lyricsJob == null || lyricsJob?.isActive == false)
                                    ) {
                                        lyricsQueriedAccurateDurationForVideoId = vid
                                        Logger.w(tag, "Get lyrics from format with accurate duration ${(timeline.total / 1000).toInt()}")
                                        currentLyricsVideoId = vid
                                        lyricsJob = launch {
                                            getLyricsFromFormat(nowPlaying.mediaItem.isVideo(), song, (timeline.total / 1000).toInt())
                                        }
                                    }
                                }
                            }
                        }
                }
            val checkGetVideoJob =
                launch {
                    dataStoreManager.watchVideoInsteadOfPlayingAudio.collectLatest {
                        Logger.w(tag, "GetVideo is $it")
                        _getVideo.value = it == TRUE
                    }
                }
            val lyricsProviderJob =
                launch {
                    dataStoreManager.lyricsProvider.distinctUntilChanged().collectLatest {
                        setLyricsProvider()
                    }
                }
            val shareSavedLyricsJob =
                launch {
                    dataStoreManager.helpBuildLyricsDatabase.distinctUntilChanged().collectLatest {
                        _shareSavedLyrics.value = it == TRUE
                    }
                }
//            val controllerStateJob =
//                launch {
//                    controllerState.map { it.isLiked }.distinctUntilChanged().collectLatest {
//                        if (dataStoreManager.combineLocalAndYouTubeLiked.first() == TRUE) {
//                            nowPlayingState.value?.mediaItem?.mediaId?.let {
//                                getLikeStatus(it)
//                            }
//                        }
//                    }
//                }
            timeLineJob.join()
            checkGetVideoJob.join()
            lyricsProviderJob.join()
            shareSavedLyricsJob.join()
//            controllerStateJob.join()
        }

        viewModelScope.launch(Dispatchers.IO) {
            dataStoreManager.getString("miniplayer_guide").first().let {
                isFirstMiniplayer = it != STATUS_DONE
            }
            dataStoreManager.getString("suggest_guide").first().let {
                isFirstSuggestions = it != STATUS_DONE
            }
            dataStoreManager.getString("liked_guide").first().let {
                isFirstLiked = it != STATUS_DONE
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            launch {
                dataStoreManager.killServiceOnExit.collect { cachedKillServiceOnExit = (it == TRUE) }
            }
            launch {
                dataStoreManager.cookie.collect { cachedIsLoggedIn = it.isNotEmpty() }
            }
            launch {
                dataStoreManager.combineLocalAndYouTubeLiked.collect { cachedCombineFavAndLiked = (it == TRUE) }
            }
        }
        viewModelScope.launch {
            var lastVideoId: String? = null
            mediaPlayerHandler.nowPlayingState
                .collectLatest { state ->
                    val videoId = state.mediaItem.mediaId.removePrefix(MERGING_DATA_TYPE.VIDEO)
                    if (videoId.isEmpty()) return@collectLatest

                    val title = state.songEntity?.title
                        ?: state.track?.title
                        ?: state.mediaItem.metadata.title
                        ?: ""
                    val artist = state.songEntity?.artistName?.joinToString(", ")
                        ?: state.track?.artists?.toListName()?.joinToString(", ")
                        ?: state.mediaItem.metadata.artist
                        ?: ""

                    val resolvedThumb = upgradeArtworkUrl(
                        state.track?.thumbnails?.maxByOrNull { it.width.toLong() * it.height.toLong() }?.url
                            ?: state.songEntity?.thumbnails?.takeIf { !it.contains("/vi/null/") }
                            ?: state.mediaItem.metadata.artworkUri?.takeIf { !it.contains("/vi/null/") }
                            ?: state.track?.thumbnails?.firstOrNull()?.url,
                    )

                    if (videoId == lastVideoId) {
                        _nowPlayingState.value = state
                        state.songEntity?.let { _liked.value = it.liked == true }
                        _nowPlayingScreenData.update { current ->
                            current.copy(
                                nowPlayingTitle = title.ifBlank { current.nowPlayingTitle },
                                artistName = artist.ifBlank { current.artistName },
                                thumbnailURL = resolvedThumb?.takeIf { it.isNotBlank() } ?: current.thumbnailURL,
                                isExplicit = state.songEntity?.isExplicit ?: current.isExplicit,
                            )
                        }
                        return@collectLatest
                    }

                    lastVideoId = videoId
                    Logger.w(tag, "NowPlayingState track changed to $videoId")
                    _abLoopState.value = AbLoopState()
                    inFlightCanvasVideoId = null
                    lyricsJob?.cancel()
                    canvasJob?.cancel()
                    lyricsQueriedAccurateDurationForVideoId = null
                    _nowPlayingState.value = state

                    val metadataDurationMs = (state.songEntity?.durationSeconds ?: state.track?.durationSeconds ?: 0).toLong() * 1000L
                    val seededTotal =
                        metadataDurationMs.takeIf { it > 0L }
                            ?: mediaPlayerHandler.getPlayerDuration().takeIf { it > 0L }
                            ?: -1L
                    _timeline.update { it.copy(total = seededTotal) }

                    _nowPlayingScreenData.value =
                        NowPlayingScreenData(
                            nowPlayingTitle = title,
                            artistName = artist,
                            isVideo = state.mediaItem.isVideo(),
                            thumbnailURL = resolvedThumb,
                            canvasData = null,
                            lyricsData = null, // ALWAYS wipe old lyrics immediately on track change!
                            songInfoData = null,
                            playlistName =
                                mediaPlayerHandler.queueData.value
                                    ?.data
                                    ?.playlistName ?: "",
                        )

                    state.mediaItem.let { now ->
                        _canvas.value = null
                        getLikeStatus(now.mediaId)
                        getSongInfo(now.mediaId)
                        getFormat(now.mediaId)
                    }
                    state.songEntity?.let { song ->
                        _liked.value = song.liked == true
                        _nowPlayingScreenData.update {
                            it.copy(
                                isExplicit = song.isExplicit,
                                thumbnailURL = if (it.thumbnailURL.isNullOrBlank()) upgradeArtworkUrl(song.thumbnails) else it.thumbnailURL,
                            )
                        }
                    }

                    // Directly trigger LRCLIB lyrics for the new song!
                    val songForLyrics = state.songEntity
                        ?: state.track?.toSongEntity()
                        ?: state.mediaItem.toSongEntity()
                    val durationSec = (seededTotal / 1000).toInt().coerceAtLeast(0)
                    currentLyricsVideoId = videoId
                    if (durationSec > 0) {
                        lyricsQueriedAccurateDurationForVideoId = videoId
                    }
                    lyricsJob = launch {
                        getLyricsFromFormat(state.mediaItem.isVideo(), songForLyrics, durationSec)
                    }

                    // Save song entity to DB for canvas and lyrics queries
                    launch(Dispatchers.IO) {
                        try {
                            songRepository.insertSong(songForLyrics).firstOrNull()
                        } catch (e: Exception) {
                            Logger.e(tag, "Failed to cache song entity: ${e.message}")
                        }
                    }

                    // Eagerly trigger canvas fetch for the new song!
                    if (state.mediaItem.isSong()) {
                        getCanvas(videoId, durationSec)
                    }
                }
        }
        viewModelScope.launch {
            val job1 =
                launch {
                    mediaPlayerHandler.simpleMediaState.collect { mediaState ->
                        when (mediaState) {
                            is SimpleMediaState.Buffering -> {
                                _timeline.update {
                                    it.copy(
                                        loading = true,
                                    )
                                }
                            }

                            SimpleMediaState.Initial -> {
                                _timeline.update { it.copy(loading = false) }
                            }

                            SimpleMediaState.Ended -> {
                                // Park at the end of the track rather than at -1. The only formatter
                                // for these fields renders any negative as "NA:NA", and nothing here
                                // is guaranteed to follow: at the end of the queue the player simply
                                // stays ended, so a -1 written here stays on screen. Worse, the
                                // Progress branch below ignores negative values and the Loading
                                // branch restores `total` without touching `current`, which is how
                                // the player ends up showing a correct duration next to "NA:NA".
                                _timeline.update {
                                    it.copy(
                                        current = it.total.coerceAtLeast(0L),
                                        bufferedPercent = 0,
                                        loading = false,
                                    )
                                }
                            }

                            is SimpleMediaState.Progress -> {
                                if (mediaState.progress >= 0L && mediaState.progress != _timeline.value.current) {
                                    if (_timeline.value.total > 0L) {
                                        _timeline.update {
                                            it.copy(
                                                total = mediaPlayerHandler.getPlayerDuration().takeIf { d -> d > 0L } ?: it.total,
                                                current = mediaState.progress,
                                                loading = false,
                                            )
                                        }
                                    } else {
                                        _timeline.update {
                                            it.copy(
                                                current = mediaState.progress,
                                                loading = false,
                                                total = mediaPlayerHandler.getPlayerDuration().takeIf { d -> d > 0L } ?: it.total,
                                            )
                                        }
                                    }
                                }
                                val activeLoop = _abLoopState.value
                                val loopStart = activeLoop.startMs
                                val loopEnd = activeLoop.endMs
                                val activeVid =
                                    _nowPlayingState.value?.track?.videoId
                                        ?: _nowPlayingState.value?.songEntity?.videoId
                                        ?: _nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                                        ?: ""
                                if (loopStart != null &&
                                    loopEnd != null &&
                                    loopEnd > loopStart + 500L &&
                                    activeLoop.videoId == activeVid &&
                                    mediaState.progress >= loopEnd
                                ) {
                                    val wallNow = kotlin.time.Clock.System.now().toEpochMilliseconds()
                                    if (wallNow - lastAbLoopSeekMs > 450L) {
                                        lastAbLoopSeekMs = wallNow
                                        mediaPlayerHandler.player.seekTo(loopStart)
                                    }
                                }
                                // When progress hasn't changed (same value polled again) or is negative,
                                // don't modify loading state. The loading flag is already managed by
                                // Buffering/Ready/Loading state events. Setting loading=true here would
                                // cause rapid flickering whenever the same value arrives twice,
                                // which it can: the handler's ticker and the adapter's position
                                // poll both run at 50ms and are not in step, so a poll is sometimes
                                // read twice. A repeat is not evidence of a stall, and the loading
                                // flag belongs to the Buffering/Ready events rather than to a
                                // guess made here.
                            }

                            is SimpleMediaState.Loading -> {
                                _timeline.update {
                                    it.copy(
                                        bufferedPercent = mediaState.bufferedPercentage,
                                        total = mediaState.duration,
                                        loading = true,
                                    )
                                }
                            }

                            is SimpleMediaState.Ready -> {
                                _timeline.update {
                                    it.copy(
                                        current = mediaPlayerHandler.getProgress(),
                                        loading = false,
                                        // The player's own duration wins, but ONLY when it has one.
                                        // ExoPlayer answers C.TIME_UNSET (a large negative, not
                                        // null) until it has parsed the container, and Ready is
                                        // also published from onIsLoadingChanged — which fires
                                        // before STATE_READY. Writing that would throw away the
                                        // metadata duration seeded on the track change above.
                                        total = mediaState.duration.takeIf { d -> d > 0L } ?: it.total,
                                    )
                                }
                            }
                        }
                    }
                }
            val controllerJob =
                launch {
                    Logger.w(tag, "ControllerJob is running")
                    mediaPlayerHandler.controlState.collectLatest {
                        Logger.w(tag, "ControlState is $it")
                        _controllerState.value = it
                        // Propagate crossfade state to timeline so UI can react
                        _timeline.update { timeline ->
                            timeline.copy(isCrossfading = it.isCrossfading)
                        }
                    }
                }
            val sleepTimerJob =
                launch {
                    mediaPlayerHandler.sleepTimerState.collectLatest {
                        _sleepTimerState.value = it
                    }
                }
            val playlistNameJob =
                launch {
                    mediaPlayerHandler.queueData.collectLatest {
                        _nowPlayingScreenData.update {
                            it.copy(playlistName = it.playlistName)
                        }
                    }
                }
            job1.join()
            controllerJob.join()
            sleepTimerJob.join()
            playlistNameJob.join()
        }
        // Reset downloading songs & playlists to not downloaded
        checkAllDownloadingSongs()
        checkAllDownloadingPlaylists()
        checkAllDownloadingLocalPlaylists()
    }

    fun setIntent(intent: GenericIntent?) {
        _intent.value = intent
    }

    /**
     * Finishes a Last.fm login from the `wordbyword://lastfm-auth` callback.
     *
     * It lands here, and not on the login screen, because the callback arrives at the app rather
     * than at any one screen: the user left for their browser, and the screen they left from may
     * not even exist any more if the process was killed. Routing the token onwards through
     * navigation would push a second copy of the login screen on top of the one already open.
     *
     * The screen learns it succeeded by watching the stored session key, not by being told.
     */
    fun completeLastfmLogin(token: String) {
        if (token.isEmpty()) return
        viewModelScope.launch {
            val session = completeLogin(token)
            if (session != null) {
                dataStoreManager.setLastfmSession(
                    sessionKey = session.sessionKey,
                    username = session.username,
                )
                makeToast(getString(Res.string.login_success))
            } else {
                makeToast(getString(Res.string.lastfm_login_failed))
            }
        }
    }

    fun showNotificationPermissionDialog() {
        _showNotificationPermissionDialog.value = true
    }

    fun dismissNotificationPermissionDialog(doNotShowAgain: Boolean) {
        _showNotificationPermissionDialog.value = false
        if (doNotShowAgain) {
            putString("notification_permission_do_not_ask", "true")
        }
    }

    private fun getLikeStatus(videoId: String?) {
        viewModelScope.launch {
            if (videoId != null) {
                _likeStatus.value = false
                songRepository.getLikeStatus(videoId).collectLatest { status ->
                    _likeStatus.value = status
                }
            }
        }
    }

    private fun getCanvas(
        videoId: String,
        duration: Int,
    ) {
        val cleanVideoId = videoId.removePrefix(MERGING_DATA_TYPE.VIDEO)
        if (inFlightCanvasVideoId == cleanVideoId && canvasJob?.isActive == true) {
            return
        }
        inFlightCanvasVideoId = cleanVideoId
        Logger.w(tag, "Start getCanvas: $cleanVideoId $duration")
        canvasJob?.cancel()
        canvasJob = viewModelScope.launch {
            try {
            val playOverCellular = dataStoreManager.getString(DataStoreManager.PLAY_ANIM_CELLULAR).firstOrNull() != "false"
            if (!playOverCellular && isCellularNetwork()) {
                Logger.d(tag, "Skipping canvas video over cellular (play_anim_cellular is false)")
                return@launch
            }
            val currentSong = nowPlayingState.value?.songEntity
                ?: nowPlayingState.value?.track?.toSongEntity()
                ?: songRepository.getSongById(cleanVideoId).firstOrNull()
            val amEnabled = dataStoreManager.amAnimatedArtwork.first() != FALSE
            val spotifyEnabled = dataStoreManager.spotifyCanvas.first() != FALSE
            if (!amEnabled && !spotifyEnabled) return@launch

            suspend fun collectFirstSuccess(flow: Flow<Resource<CanvasResult>>): CanvasResult? {
                var candidate: CanvasResult? = null
                try {
                    flow.cancellable().collect { response ->
                        if (response is Resource.Success && response.data != null) {
                            candidate = response.data
                        }
                    }
                } catch (e: Exception) {
                    Logger.d(tag, "Canvas source exception: ${e.message}")
                }
                return candidate
            }

            fun publishCanvas(candidate: CanvasResult): Boolean {
                val currentId = nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                if (currentId != cleanVideoId) return false
                _canvas.value = candidate
                _nowPlayingScreenData.update {
                    it.copy(
                        canvasData =
                            NowPlayingScreenData.CanvasData(
                                isVideo = candidate.isVideo,
                                url = candidate.canvasUrl,
                            ),
                    )
                }
                val isEphemeralUrl = candidate.canvasUrl.contains("googlevideo.com", ignoreCase = true)
                if (candidate.isVideo && !isEphemeralUrl) {
                    viewModelScope.launch(Dispatchers.IO) {
                        lyricsCanvasRepository.updateCanvasUrl(cleanVideoId, candidate.canvasUrl)
                    }
                }
                candidate.canvasThumbUrl?.let { thumb ->
                    viewModelScope.launch(Dispatchers.IO) {
                        lyricsCanvasRepository.updateCanvasThumbUrl(cleanVideoId, thumb)
                    }
                }
                return true
            }

            // Try Apple Music editorial canvas & Spotify Canvas (when enabled) concurrently, then
            // always fall back to accountless YouTube video canvas so canvas playback works in
            // all player styles even with zero Spotify login.
            var resolved = false
            try {
                val hasSpdc = runCatching { dataStoreManager.spdc.first().removePrefix("sp_dc=").trim().isNotBlank() }.getOrDefault(false)
                val primarySources =
                    buildList {
                        if (spotifyEnabled && hasSpdc) {
                            add(lyricsCanvasRepository.getCanvas(dataStoreManager, cleanVideoId, duration, currentSong))
                        }
                        if (amEnabled) {
                            add(lyricsCanvasRepository.getAMAnimatedArtwork(cleanVideoId, currentSong))
                        }
                        if (spotifyEnabled && !hasSpdc) {
                            add(lyricsCanvasRepository.getCanvas(dataStoreManager, cleanVideoId, duration, currentSong))
                        }
                    }
                coroutineScope {
                    val deferreds = primarySources.map { source -> async { collectFirstSuccess(source) } }
                    for (deferred in deferreds) {
                        val candidate = deferred.await()
                        if (candidate != null && publishCanvas(candidate)) {
                            resolved = true
                            break
                        }
                    }
                }

                if (!resolved) {
                    val cachedUrl =
                        (nowPlayingState.value?.songEntity?.canvasUrl
                            ?: songRepository.getSongById(cleanVideoId).firstOrNull()?.canvasUrl)
                            ?.takeUnless { it.contains("googlevideo.com", ignoreCase = true) }
                    val currentId = nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                    if (cachedUrl != null && currentId == cleanVideoId) {
                        resolved = true
                        _nowPlayingScreenData.update {
                            it.copy(
                                canvasData =
                                    NowPlayingScreenData.CanvasData(
                                        isVideo = cachedUrl.isCanvasVideoUrl(),
                                        url = cachedUrl,
                                    ),
                            )
                        }
                    }
                }

                if (!resolved) {
                    val ytCandidate = collectFirstSuccess(
                        lyricsCanvasRepository.getYouTubeVideoCanvas(cleanVideoId, currentSong),
                    )
                    if (ytCandidate != null) {
                        resolved = publishCanvas(ytCandidate)
                    }
                }
            } catch (e: Exception) {
                Logger.e(tag, "Canvas fetch error: ${e.message}")
            }

            // Only genuinely available canvas (Spotify Canvas or Apple Music Animated Artwork)
            // will populate canvasData. Songs without real canvas display their album artwork and ambient light.
            } finally {
                if (inFlightCanvasVideoId == cleanVideoId) {
                    inFlightCanvasVideoId = null
                }
            }
        }
    }

    fun getString(key: String): String? = runBlocking(Dispatchers.IO) { dataStoreManager.getString(key).first() }

    fun putString(
        key: String,
        value: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) { dataStoreManager.putString(key, value) }
    }

    fun setSleepTimer(minutes: Int) {
        mediaPlayerHandler.sleepStart(minutes)
    }

    fun stopSleepTimer() {
        mediaPlayerHandler.sleepStop()
    }


    fun checkIsRestoring() {
        viewModelScope.launch {
            val downloadedCacheKeys = cacheRepository.getAllCacheKeys(DOWNLOAD_CACHE)
            songRepository.getDownloadedSongs().first().let { songs ->
                songs?.forEach { song ->
                    if (!downloadedCacheKeys.contains(song.videoId)) {
                        songRepository.updateDownloadState(
                            song.videoId,
                            DownloadState.STATE_NOT_DOWNLOADED,
                        )
                    }
                }
            }
            playlistRepository.getAllDownloadedPlaylist().first().let { list ->
                for (data in list) {
                    when (data) {
                        is AlbumEntity -> {
                            val tracks = data.tracks ?: emptyList()
                            if (tracks.isEmpty() ||
                                (
                                    !downloadedCacheKeys.containsAll(
                                        tracks,
                                    )
                                )
                            ) {
                                albumRepository.updateAlbumDownloadState(
                                    data.browseId,
                                    DownloadState.STATE_NOT_DOWNLOADED,
                                )
                            }
                        }

                        is PlaylistEntity -> {
                            val tracks = data.tracks ?: emptyList()
                            if (tracks.isEmpty() ||
                                (
                                    !downloadedCacheKeys.containsAll(
                                        tracks,
                                    )
                                )
                            ) {
                                playlistRepository.updatePlaylistDownloadState(
                                    data.id,
                                    DownloadState.STATE_NOT_DOWNLOADED,
                                )
                            }
                        }

                        is LocalPlaylistEntity -> {
                            val tracks = data.tracks ?: emptyList()
                            if (tracks.isEmpty() ||
                                (
                                    !downloadedCacheKeys.containsAll(
                                        tracks,
                                    )
                                )
                            ) {
                                localPlaylistRepository.updateLocalPlaylistDownloadState(
                                    DownloadState.STATE_NOT_DOWNLOADED,
                                    data.id,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun insertLyrics(lyrics: LyricsEntity) {
        viewModelScope.launch {
            lyricsCanvasRepository.insertLyrics(lyrics)
        }
    }

    private fun getSavedLyrics(track: Track) {
        viewModelScope.launch {
            lyricsCanvasRepository.getSavedLyrics(track.videoId).cancellable().collectLatest { lyrics ->
                if (lyrics != null) {
                    val lyricsData = lyrics.toLyrics()
                    Logger.d(tag, "Saved Lyrics $lyricsData")
                    updateLyrics(
                        track.videoId,
                        track.durationSeconds ?: 0,
                        lyricsData,
                        false,
                        LyricsProvider.OFFLINE,
                    )
                    getAITranslationLyrics(
                        track.videoId,
                        lyricsData,
                    )
                }
            }
        }
    }

    fun loadSharedMediaItem(videoId: String) {
        viewModelScope.launch {
            val localSong = songRepository.getSongById(videoId).firstOrNull()
            if (localSong != null) {
                val track = localSong.toTrack()
                mediaPlayerHandler.setQueueData(
                    QueueData.Data(
                        listTracks = arrayListOf(track),
                        firstPlayedTrack = track,
                        playlistId = "RDAMVM$videoId",
                        playlistName = getString(Res.string.shared),
                        playlistType = PlaylistType.RADIO,
                        continuation = null,
                    ),
                )
                loadMediaItemFromTrack(track, SONG_CLICK)
            } else {
                streamRepository.getFullMetadata(videoId).collectLatest { response ->
                    val track = response.data
                    when (response) {
                        is Resource.Success if (track != null) -> {
                            mediaPlayerHandler.setQueueData(
                                QueueData.Data(
                                    listTracks = arrayListOf(track),
                                    firstPlayedTrack = track,
                                    playlistId = "RDAMVM$videoId",
                                    playlistName = getString(Res.string.shared),
                                    playlistType = PlaylistType.RADIO,
                                    continuation = null,
                                ),
                            )
                            loadMediaItemFromTrack(track, SONG_CLICK)
                        }

                        else -> {
                            log("Load shared media item error: ${response.message}", LogLevel.WARN)
                            makeToast("${getString(Res.string.error)}: ${response.message}")
                        }
                    }
                }
            }
        }
    }

    fun loadMediaItemFromTrack(
        track: Track,
        type: String,
        index: Int? = null,
    ) {
        viewModelScope.launch {
            mediaPlayerHandler.clearMediaItems()
            withContext(Dispatchers.Main) {
                mediaPlayerHandler.addMediaItem(track.toGenericMediaItem(), playWhenReady = type != RECOVER_TRACK_QUEUE)
            }

            launch(Dispatchers.IO) {
                try {
                    songRepository.insertSong(track.toSongEntity()).firstOrNull()
                    val songEntity = songRepository.getSongById(track.videoId).firstOrNull()
                    if (songEntity != null) {
                        Logger.w("Check like", "loadMediaItemFromTrack ${songEntity.liked}")
                        _liked.value = songEntity.liked
                    }
                    track.durationSeconds?.let {
                        songRepository.updateDurationSeconds(it, track.videoId)
                    }
                } catch (e: Exception) {
                    Logger.e("SharedViewModel", "Error saving track to database: ${e.message}")
                }
            }

            when (type) {
                SONG_CLICK, VIDEO_CLICK, SHARE -> {
                    mediaPlayerHandler.getRelated(track.videoId)
                }

                PLAYLIST_CLICK, ALBUM_CLICK -> {
                    loadPlaylistOrAlbum(index = index ?: 0)
                }
            }
        }
    }

    fun onUIEvent(uiEvent: UIEvent) =
        viewModelScope.launch {
            when (uiEvent) {
                UIEvent.Backward -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.Backward,
                    )
                }

                UIEvent.Forward -> {
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Forward)
                }

                UIEvent.PlayPause -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.PlayPause,
                    )
                }

                UIEvent.Next -> {
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Next)
                }

                UIEvent.Previous -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.Previous,
                    )
                }

                UIEvent.SkipToPrevious -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.SkipToPrevious,
                    )
                }

                UIEvent.Stop -> {
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Stop)
                }

                is UIEvent.UpdateProgress -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.UpdateProgress(
                            uiEvent.newProgress,
                        ),
                    )
                }

                UIEvent.Repeat -> {
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Repeat)
                }

                UIEvent.Shuffle -> {
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Shuffle)
                }

                UIEvent.ToggleLike -> {
                    Logger.w(tag, "ToggleLike")
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.ToggleLike)
                }

                is UIEvent.UpdateVolume -> {
                    val newVolume = uiEvent.newVolume
                    // Apply to the player first: persisting to DataStore is a suspending disk write
                    // and must not sit between the user's gesture and the audible change.
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.UpdateVolume(newVolume))
                    dataStoreManager.setPlayerVolume(newVolume)
                }
            }
        }

    override fun onCleared() {
        Logger.w("Check onCleared", "onCleared")
    }

    fun getLocation() {
        viewModelScope.launch(Dispatchers.IO) {
            regionCode = dataStoreManager.location.first()
            language = dataStoreManager.getString(SELECTED_LANGUAGE).first()
        }
    }

    private fun checkAllDownloadingLocalPlaylists() {
        viewModelScope.launch {
            localPlaylistRepository.getAllDownloadingLocalPlaylists().collectLatest { playlists ->
                playlists.forEach { playlist ->
                    localPlaylistRepository.updateDownloadState(playlist.id, 0, successMessage = getString(Res.string.updated)).lastOrNull()
                }
            }
        }
    }

    private fun checkAllDownloadingPlaylists() {
        viewModelScope.launch {
            playlistRepository.getAllDownloadingPlaylist().collectLatest { list ->
                list.forEach { data ->
                    when (data) {
                        is AlbumEntity -> {
                            albumRepository.updateAlbumDownloadState(data.browseId, 0)
                        }

                        is PlaylistEntity -> {
                            playlistRepository.updatePlaylistDownloadState(data.id, 0)
                        }

                        else -> {
                            // Skip
                        }
                    }
                }
            }
        }
    }

    private fun checkAllDownloadingSongs() {
        viewModelScope.launch {
            songRepository.getDownloadingSongs().collect { songs ->
                songs?.forEach { song ->
                    songRepository.updateDownloadState(
                        song.videoId,
                        DownloadState.STATE_NOT_DOWNLOADED,
                    )
                }
            }
            songRepository.getPreparingSongs().collect { songs ->
                songs.forEach { song ->
                    songRepository.updateDownloadState(
                        song.videoId,
                        DownloadState.STATE_NOT_DOWNLOADED,
                    )
                }
            }
        }
    }

    private fun getFormat(mediaId: String?) {
        if (mediaId != _format.value?.videoId && !mediaId.isNullOrEmpty()) {
            _format.value = null
            _extractSource.value = streamRepository.getExtractSource(mediaId)
            getFormatFlowJob?.cancel()
            getFormatFlowJob =
                viewModelScope.launch {
                    streamRepository.getFormatFlow(mediaId).cancellable().collectLatest { f ->
                        Logger.w(tag, "Get format for $mediaId: $f")
                        if (f != null) {
                            _format.emit(f)
                        } else {
                            _format.emit(null)
                        }
                        // Re-read on every emission: the first one usually lands before the
                        // extractor has finished, so the source is only known on a later pass.
                        _extractSource.value = streamRepository.getExtractSource(mediaId)
                    }
                }
        }
    }


    fun getSongInfo(mediaId: String?) {
        songInfoJob?.cancel()
        songInfoJob =
            viewModelScope.launch {
                if (mediaId != null) {
                    songRepository.getSongInfo(mediaId).collect { song ->
                        _nowPlayingScreenData.update {
                            it.copy(
                                songInfoData = song,
                            )
                        }
                    }
                }
            }
    }


    fun checkForUpdate() {
        viewModelScope.launch(Dispatchers.IO) {
            val enabled = dataStoreManager.autoCheckForUpdates.first() == TRUE
            if (enabled) {
                checkForAppUpdate(silent = true)
            }
        }
    }

    fun stopPlayer() {
        _nowPlayingScreenData.value = NowPlayingScreenData.initial()
        _nowPlayingState.value = null
        mediaPlayerHandler.resetSongAndQueue()
        onUIEvent(UIEvent.Stop)
    }

    private fun loadPlaylistOrAlbum(index: Int? = null) {
        mediaPlayerHandler.loadPlaylistOrAlbum(index)
    }

    private fun updateLyrics(
        videoId: String,
        duration: Int, // 0 if translated lyrics
        inputLyrics: Lyrics?,
        isTranslatedLyrics: Boolean,
        lyricsProvider: LyricsProvider = LyricsProvider.LRCLIB,
    ) {
        val cleanVideoId = videoId.removePrefix(MERGING_DATA_TYPE.VIDEO)
        val currentVideoId = nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
            ?: nowPlayingState.value?.songEntity?.videoId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
        if (currentVideoId != null && currentVideoId.isNotEmpty() && cleanVideoId != currentVideoId) {
            Logger.w(tag, "updateLyrics: discarding lyrics for $cleanVideoId as current song is $currentVideoId")
            return
        }

        val hasNonBlankLines = inputLyrics?.lines?.any { !it.words.isNullOrBlank() } == true
        if (inputLyrics == null || (!isTranslatedLyrics && !hasNonBlankLines)) {
            if (!isTranslatedLyrics) {
                _nowPlayingScreenData.update {
                    it.copy(
                        lyricsData = null,
                    )
                }
            }
            return
        }

        val lyrics =
            inputLyrics.copy(
                lines =
                    inputLyrics.lines?.map { line ->
                        line.copy(
                            words = decodeHtmlEntities(line.words),
                        )
                    },
            )

        if (isTranslatedLyrics && lyricsProvider != LyricsProvider.AI && lyricsProvider != LyricsProvider.LYRICA) {
            // Skip sync validation for AI translations — timestamps are copied programmatically
            val originalLyrics = _nowPlayingScreenData.value.lyricsData?.lyrics
            val originalLines = originalLyrics?.lines
            val lyricsLines = lyrics.lines
            if (originalLyrics != null && originalLines != null && lyricsLines != null) {
                var timeSyncErrorCount = 0
                val totalLines = originalLines.size

                if (originalLines.size == lyricsLines.size) {
                    // Line counts match: compare by index (1:1 mapping)
                    originalLines.forEachIndexed { index, originalLine ->
                        val originalTime = originalLine.startTimeMs.toLongOrNull() ?: 0L
                        val translatedLine = lyricsLines[index]
                        val translatedTime = translatedLine.startTimeMs.toLongOrNull() ?: 0L
                        val timeDiff = abs(originalTime - translatedTime)

                        if (timeDiff > 1000L) {
                            timeSyncErrorCount++
                        }
                    }
                } else {
                    // Line count mismatch: use timestamp-based matching with used-line tracking
                    val usedIndices = mutableSetOf<Int>()
                    originalLines.forEach { originalLine ->
                        val originalTime = originalLine.startTimeMs.toLongOrNull() ?: 0L
                        var bestIndex = -1
                        var bestDiff = Long.MAX_VALUE
                        lyricsLines.forEachIndexed { index, line ->
                            if (index !in usedIndices) {
                                val diff = abs((line.startTimeMs.toLongOrNull() ?: 0L) - originalTime)
                                if (diff < bestDiff) {
                                    bestDiff = diff
                                    bestIndex = index
                                }
                            }
                        }
                        if (bestIndex >= 0) {
                            usedIndices.add(bestIndex)
                            if (bestDiff > 1000L) {
                                timeSyncErrorCount++
                            }
                        } else {
                            timeSyncErrorCount++
                        }
                    }
                }

                // Use percentage-based threshold: reject if >25% of lines are out of sync
                val syncErrorRatio = if (totalLines > 0) timeSyncErrorCount.toFloat() / totalLines else 0f
                if (syncErrorRatio > 0.25f || (totalLines > 0 && timeSyncErrorCount > totalLines / 2)) {
                    Logger.w(
                        tag,
                        "Translated lyrics out of sync: $timeSyncErrorCount/$totalLines lines with time diff > 1s (${(syncErrorRatio * 100).toInt()}%)",
                    )

                    _nowPlayingScreenData.update {
                        it.copy(
                            lyricsData =
                                it.lyricsData?.copy(
                                    translatedLyrics = null,
                                ),
                        )
                    }

                    viewModelScope.launch {
                        lyricsCanvasRepository.removeTranslatedLyrics(
                            videoId,
                            dataStoreManager.translationLanguage.first(),
                        )
                        log("Removed out-of-sync translated lyrics for $videoId")
                        val pulseMusicLyricsId = lyrics.pulseMusicLyrics?.id
                        if (lyricsProvider == LyricsProvider.PULSEMUSIC && !pulseMusicLyricsId.isNullOrEmpty()) {
                            viewModelScope.launch {
                                lyricsCanvasRepository
                                    .votePulseMusicTranslatedLyrics(
                                        translatedLyricsId = pulseMusicLyricsId,
                                        false,
                                    ).collectLatest {
                                        when (it) {
                                            is Resource.Error -> {
                                                Logger.w(tag, "Vote PulseMusic Translated Lyrics Error ${it.message}")
                                            }

                                            is Resource.Success -> {
                                                Logger.d(tag, "Vote PulseMusic Translated Lyrics Success")
                                            }
                                        }
                                    }
                            }
                        }
                        nowPlayingScreenData.value.lyricsData?.lyrics?.let {
                            getAITranslationLyrics(
                                videoId,
                                it,
                            )
                        }
                    }
                    return
                }
            }
        }

        val currentSongId = _nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
            ?: _nowPlayingState.value?.songEntity?.videoId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
        if (currentSongId == null || cleanVideoId == currentSongId) {
            val track = _nowPlayingState.value?.track
            when (isTranslatedLyrics) {
                true -> {
                    if (lyricsProvider == LyricsProvider.PULSEMUSIC) {
                        _translatedVoteState.value =
                            VoteData(
                                id = lyrics.pulseMusicLyrics?.id ?: "",
                                vote = lyrics.pulseMusicLyrics?.vote ?: 0,
                                state = VoteState.Idle,
                            )
                    }
                    _nowPlayingScreenData.update {
                        it.copy(
                            lyricsData =
                                it.lyricsData?.copy(
                                    translatedLyrics = lyrics to lyricsProvider,
                                ),
                        )
                    }
                    if (track != null) {
                        viewModelScope.launch {
                            val shouldSendLyricsToPulseMusic =
                                dataStoreManager.helpBuildLyricsDatabase.first() == TRUE &&
                                    lyricsProvider != LyricsProvider.PULSEMUSIC
                            if (shouldSendLyricsToPulseMusic) {
                                lyricsCanvasRepository
                                    .insertPulseMusicTranslatedLyrics(
                                        dataStoreManager,
                                        track,
                                        lyrics,
                                        dataStoreManager.translationLanguage.first(),
                                    ).collect {
                                        when (it) {
                                            is Resource.Error -> {
                                                log("Insert PulseMusic Translated Lyrics Error ${it.message}")
                                            }

                                            is Resource.Success -> {
                                                log("Insert PulseMusic Translated Lyrics Success")
                                            }
                                        }
                                    }
                            }
                        }
                    }
                }

                false -> {
                    if (lyricsProvider == LyricsProvider.PULSEMUSIC) {
                        _lyricsVoteState.value =
                            VoteData(
                                id = lyrics.pulseMusicLyrics?.id ?: "",
                                vote = lyrics.pulseMusicLyrics?.vote ?: 0,
                                state = VoteState.Idle,
                            )
                    }
                    _nowPlayingScreenData.update {
                        it.copy(
                            lyricsData =
                                NowPlayingScreenData.LyricsData(
                                    lyrics = lyrics,
                                    lyricsProvider = lyricsProvider,
                                ),
                        )
                    }
                    // Save lyrics to database
                    viewModelScope.launch {
                        lyricsCanvasRepository.insertLyrics(
                            LyricsEntity(
                                videoId = cleanVideoId,
                                error = false,
                                lines = lyrics.lines,
                                syncType = lyrics.syncType,
                            ),
                        )
                    }
                    if (track != null) {
                        viewModelScope.launch {
                            val shouldSendLyricsToPulseMusic =
                                dataStoreManager.helpBuildLyricsDatabase.first() == TRUE &&
                                    lyricsProvider != LyricsProvider.PULSEMUSIC
                            if (shouldSendLyricsToPulseMusic) {
                                lyricsCanvasRepository
                                    .insertPulseMusicLyrics(
                                        dataStoreManager,
                                        track,
                                        duration,
                                        lyrics,
                                    ).collect {
                                        when (it) {
                                            is Resource.Error -> {
                                                Logger.w(tag, "Insert PulseMusic Lyrics Error ${it.message}")
                                            }

                                            is Resource.Success -> {
                                                Logger.d(tag, "Insert PulseMusic Lyrics Success")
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

    private fun getLyricsFromFormat(
        isVideo: Boolean,
        song: SongEntity,
        duration: Int,
    ) {
        val cleanVideoId = song.videoId.removePrefix(MERGING_DATA_TYPE.VIDEO)
        log("Get Lyrics From Format for $cleanVideoId", LogLevel.WARN)
        val artistName = song.artistName
        val artist =
            if (artistName?.firstOrNull() != null &&
                artistName
                    .firstOrNull()
                    ?.contains("Various Artists") == false
            ) {
                artistName.firstOrNull()
            } else {
                mediaPlayerHandler.nowPlaying.value
                    ?.metadata
                    ?.artist
                    ?: ""
            }
        resetLyricsVoteState()
        // 1. Immediately check local Room database for saved lyrics so lyrics display instantly on song transition!
        viewModelScope.launch(Dispatchers.IO) {
            val localSaved = lyricsCanvasRepository.getSavedLyrics(cleanVideoId).firstOrNull()
            if (localSaved != null && nowPlayingScreenData.value.lyricsData == null) {
                val currentSongId = nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                    ?: nowPlayingState.value?.songEntity?.videoId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                if (currentSongId == cleanVideoId) {
                    val lyricsData = localSaved.toLyrics()
                    updateLyrics(
                        cleanVideoId,
                        duration,
                        lyricsData,
                        false,
                        LyricsProvider.LRCLIB,
                    )
                    getAITranslationLyrics(cleanVideoId, lyricsData)
                }
            }
        }
        // 2. Fetch lyrics using smart cascading with TOP priority for RICH_SYNCED:
        // Tier 3 (highest): Word-by-word RICH_SYNCED (BetterLyrics TTML / BiniLyrics / Lyrica / Spotify)
        // Tier 2: Line-synced LINE_SYNCED (Lyrica / LRCLIB / BiniLyrics / Spotify / YouTube)
        // Tier 1: Plain unsynced lyrics
        fetchSmartLyrics(
            song = song.copy(videoId = cleanVideoId),
            artist = (artist ?: ""),
            duration = duration,
        )
    }

    private fun Lyrics.resolvedSyncTier(): Int {
        val list = lines ?: return 0
        if (list.none { !it.words.isNullOrBlank() }) return 0
        val hasWordTags = list.any { it.words.contains(Regex("<\\d{1,2}:\\d{2}")) }
        return when {
            syncType == "RICH_SYNCED" && hasWordTags -> 3
            syncType == "LINE_SYNCED" || syncType == "RICH_SYNCED" -> 2
            else -> 1
        }
    }

    private fun fetchSmartLyrics(
        song: SongEntity,
        artist: String,
        duration: Int,
    ) {
        val targetVideoId = song.videoId.removePrefix(MERGING_DATA_TYPE.VIDEO)
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            coroutineScope {
                val preferredProvider = dataStoreManager.lyricsProvider.first()
                Logger.d(tag, "fetchSmartLyrics: parallel race for $targetVideoId (${song.title}), preferred=$preferredProvider")

                val applyMutex = kotlinx.coroutines.sync.Mutex()
                // Start online race from 0 so cached DB entries never block fresher/higher-priority
                // Lyrica or rich-synced online lyrics, while cached lyrics remain visible until replaced.
                var bestAppliedTier = 0
                var bestAppliedProvider: LyricsProvider? = null
                var translationJob: Job? = null

                suspend fun tryApplyCandidate(
                    data: Lyrics?,
                    provider: LyricsProvider,
                    requireSynced: Boolean,
                ) {
                    val candidateTier = data?.resolvedSyncTier() ?: 0
                    if (candidateTier == 0) return
                    if (requireSynced && candidateTier < 2) return

                    var shouldApply = false
                    applyMutex.withLock {
                        val isPreferredTieBreak =
                            candidateTier == bestAppliedTier &&
                                candidateTier >= 2 &&
                                ((preferredProvider == DataStoreManager.BETTER_LYRICS && provider == LyricsProvider.BETTER_LYRICS) ||
                                    (preferredProvider == DataStoreManager.BINI_LYRICS && provider == LyricsProvider.BINI_LYRICS) ||
                                    (preferredProvider == DataStoreManager.LYRICA && provider == LyricsProvider.LYRICA)) &&
                                bestAppliedProvider != provider
                        if (candidateTier > bestAppliedTier || isPreferredTieBreak) {
                            bestAppliedTier = candidateTier
                            bestAppliedProvider = provider
                            shouldApply = true
                        }
                    }
                    if (shouldApply && data != null) {
                        val currentSongId = nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                            ?: nowPlayingState.value?.songEntity?.videoId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                        if (currentSongId != null && currentSongId != targetVideoId) return
                        Logger.d(tag, "Instant lyrics hit ($provider, tier=$candidateTier) for ${song.title}")
                        updateLyrics(targetVideoId, duration, data, false, provider)
                        insertLyrics(data.toLyricsEntity(targetVideoId))
                        translationJob?.cancel()
                        translationJob =
                            launch(Dispatchers.IO) {
                                getAITranslationLyrics(targetVideoId, data)
                            }
                    }
                }

                val targetTranslationLang =
                    normalizeTranslationLanguageCode(dataStoreManager.translationLanguage.first())

                // Launch ALL synced & rich-synced providers concurrently!
                // BetterLyrics (TTML word-sync), BiniLyrics (word-sync), Lyrica (word/line + English),
                // LRCLIB (line-sync), and Spotify (if signed in).
                val betterDeferred = async<Lyrics?> {
                    try {
                        val res = lyricsCanvasRepository.getBetterLyrics(
                            artist = artist,
                            track = song.title,
                            duration = duration,
                        ).firstOrNull()?.data
                        tryApplyCandidate(res, LyricsProvider.BETTER_LYRICS, requireSynced = true)
                        res
                    } catch (_: Exception) {
                        null
                    }
                }

                val biniDeferred = async<Lyrics?> {
                    try {
                        val res = lyricsCanvasRepository.getBiniLyrics(
                            artist = artist,
                            track = song.title,
                            duration = duration,
                            isrc = null,
                        ).firstOrNull()?.data
                        tryApplyCandidate(res, LyricsProvider.BINI_LYRICS, requireSynced = true)
                        res
                    } catch (_: Exception) {
                        null
                    }
                }

                val lyricaDeferred = async<Lyrics?> {
                    try {
                        val res = lyricsCanvasRepository.getLyricaLyrics(
                            artist = artist,
                            track = song.title,
                            duration = duration,
                            translateLanguage = targetTranslationLang,
                        ).firstOrNull()?.data
                        tryApplyCandidate(res, LyricsProvider.LYRICA, requireSynced = true)
                        res
                    } catch (_: Exception) {
                        null
                    }
                }

                val lrclibDeferred = async<Lyrics?> {
                    try {
                        val res = lyricsCanvasRepository.getLrclibLyricsData(
                            sartist = artist,
                            strack = song.title,
                            duration = duration,
                        ).firstOrNull()
                        val data = if (res is Resource.Success) res.data else null
                        tryApplyCandidate(data, LyricsProvider.LRCLIB, requireSynced = true)
                        data
                    } catch (_: Exception) {
                        null
                    }
                }

                val spdcPresent = runCatching { dataStoreManager.spdc.first().isNotBlank() }.getOrDefault(false)
                val spotifyLyricsEnabled = runCatching { dataStoreManager.spotifyLyrics.first() == TRUE }.getOrDefault(false)
                val spotifyDeferred =
                    if (spdcPresent || spotifyLyricsEnabled) {
                        async<Lyrics?> {
                            try {
                                val res = lyricsCanvasRepository.getSpotifyLyrics(
                                    dataStoreManager = dataStoreManager,
                                    query = "${song.title} $artist".trim(),
                                    duration = duration,
                                ).firstOrNull()?.data
                                tryApplyCandidate(res, LyricsProvider.SPOTIFY, requireSynced = true)
                                res
                            } catch (_: Exception) {
                                null
                            }
                        }
                    } else {
                        null
                    }

                val betterData = betterDeferred.await()
                val biniData = biniDeferred.await()
                val lyricaData = lyricaDeferred.await()
                val lrclibData = lrclibDeferred.await()
                val spotifyData = spotifyDeferred?.await()

                val currentSongId = nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                    ?: nowPlayingState.value?.songEntity?.videoId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                if (currentSongId != null && currentSongId != targetVideoId) return@coroutineScope

                val hasSyncedWinner = applyMutex.withLock { bestAppliedTier >= 2 }
                if (hasSyncedWinner) return@coroutineScope

                // Fallback to unsynced candidates if no synced result won across Better/Bini/Lyrica/Spotify/LRCLIB
                val fallbackCandidates =
                    listOfNotNull(
                        betterData?.let { it to LyricsProvider.BETTER_LYRICS },
                        biniData?.let { it to LyricsProvider.BINI_LYRICS },
                        lyricaData?.let { it to LyricsProvider.LYRICA },
                        spotifyData?.let { it to LyricsProvider.SPOTIFY },
                        lrclibData?.let { it to LyricsProvider.LRCLIB },
                    ).firstOrNull { !it.first.lines.isNullOrEmpty() }
                if (fallbackCandidates != null) {
                    applyResolvedLyrics(targetVideoId, duration, fallbackCandidates.first, fallbackCandidates.second)
                    return@coroutineScope
                }

                // Fallback to YouTube captions / PulseMusic / Musixmatch
                getYouTubeCaption(targetVideoId, song, artist, duration, fallbackToSaved = true)
            }
        }
    }

    private suspend fun applyResolvedLyrics(
        targetVideoId: String,
        duration: Int,
        data: Lyrics,
        provider: LyricsProvider,
    ) {
        val currentVideoId = nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
            ?: nowPlayingState.value?.songEntity?.videoId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
        if (currentVideoId != null && currentVideoId.isNotEmpty() && targetVideoId != currentVideoId) {
            Logger.w(tag, "applyResolvedLyrics: target $targetVideoId != current $currentVideoId, ignoring")
            return
        }
        updateLyrics(
            targetVideoId,
            duration,
            data,
            false,
            provider,
        )
        insertLyrics(
            data.toLyricsEntity(targetVideoId),
        )
        getAITranslationLyrics(
            targetVideoId,
            data,
        )
    }

    private suspend fun getPulseMusicLyrics(
        videoId: String,
        song: SongEntity,
        artist: String?,
        duration: Int,
    ) {
        lyricsCanvasRepository.getPulseMusicLyrics(videoId).collectLatest {
            Logger.w(tag, "Get PulseMusic Lyrics for $videoId: $it")
            val data = it.data
            if (it is Resource.Success && data != null) {
                Logger.d(tag, "Get PulseMusic Lyrics Success")
                updateLyrics(
                    videoId,
                    duration,
                    data,
                    false,
                    LyricsProvider.PULSEMUSIC,
                )
                insertLyrics(
                    data.toLyricsEntity(videoId),
                )
                getPulseMusicTranslatedLyrics(
                    videoId,
                    data,
                )
            } else if (dataStoreManager.spotifyLyrics.first() == TRUE) {
                getSpotifyLyrics(
                    song.toTrack().copy(durationSeconds = duration),
                    "${song.title} $artist",
                    duration,
                )
            } else {
                getLrclibLyrics(
                    song,
                    (artist ?: ""),
                    duration,
                )
            }
        }
    }

    private suspend fun getYouTubeCaption(
        videoId: String,
        song: SongEntity,
        artist: String?,
        duration: Int,
        fallbackToSaved: Boolean = false,
    ) {
        lyricsCanvasRepository
            .getYouTubeCaption(dataStoreManager.youtubeSubtitleLanguage.first(), videoId)
            .cancellable()
            .collect { response ->
                val data = response.data
                when (response) {
                    is Resource.Success if (data != null) -> {
                        val lyrics = data.first
                        val translatedLyrics = data.second
                        insertLyrics(lyrics.toLyricsEntity(videoId))
                        updateLyrics(
                            videoId,
                            duration,
                            lyrics,
                            false,
                            LyricsProvider.YOUTUBE,
                        )
                        if (translatedLyrics != null) {
                            updateLyrics(
                                videoId,
                                duration,
                                translatedLyrics,
                                true,
                                LyricsProvider.YOUTUBE,
                            )
                        } else {
                            getAITranslationLyrics(
                                videoId,
                                lyrics,
                            )
                        }
                    }

                    else -> {
                        getPulseMusicLyrics(
                            videoId,
                            song,
                            (artist ?: ""),
                            duration,
                        )
                    }
                }
            }
    }

    private fun getLrclibLyrics(
        song: SongEntity,
        artist: String,
        duration: Int,
    ) {
        val targetVideoId = song.videoId.removePrefix(MERGING_DATA_TYPE.VIDEO)
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            lyricsCanvasRepository
                .getLrclibLyricsData(
                    artist,
                    song.title,
                    duration,
                ).collectLatest { res ->
                    val currentVideoId = nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                        ?: nowPlayingState.value?.songEntity?.videoId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                    if (currentVideoId != null && currentVideoId.isNotEmpty() && targetVideoId != currentVideoId) {
                        Logger.w(tag, "LRCLIB lyrics arrived for $targetVideoId but current song is $currentVideoId, ignoring")
                        return@collectLatest
                    }
                    val data = res.data
                    when (res) {
                        is Resource.Success if (data != null && !data.lines.isNullOrEmpty()) -> {
                            Logger.d(tag, "Get LRCLIB Lyrics Success for ${song.title} ($targetVideoId)")
                            updateLyrics(
                                targetVideoId,
                                duration,
                                res.data,
                                false,
                                LyricsProvider.LRCLIB,
                            )
                            insertLyrics(
                                data.toLyricsEntity(
                                    targetVideoId,
                                ),
                            )
                            getAITranslationLyrics(
                                targetVideoId,
                                data,
                            )
                        }

                        else -> {
                            Logger.d(tag, "LRCLIB yielded no lyrics for ${song.title}, falling back to BiniLyrics")
                            getBiniLyrics(
                                song = song,
                                artist = artist,
                                duration = duration,
                                fallbackToLrclib = false,
                            )
                        }
                    }
                }
        }
    }

    private fun getMusixMatchLyrics(
        song: SongEntity,
        artist: String,
        duration: Int,
        fallbackToLrclib: Boolean = true,
    ) {
        viewModelScope.launch {
            lyricsCanvasRepository
                .getMusixMatchLyricsData(
                    artist,
                    song.title,
                    duration,
                ).collectLatest { res ->
                    val data = res.data
                    when (res) {
                        is Resource.Success if (data != null && !data.lines.isNullOrEmpty()) -> {
                            Logger.d(tag, "Get MusixMatch Lyrics Success")
                            updateLyrics(
                                song.videoId,
                                duration,
                                res.data,
                                false,
                                LyricsProvider.MUSIXMATCH,
                            )
                            insertLyrics(
                                res.data?.toLyricsEntity(
                                    song.videoId,
                                ) ?: return@collectLatest,
                            )
                            getAITranslationLyrics(
                                song.videoId,
                                data,
                            )
                        }

                        else -> {
                            if (fallbackToLrclib) {
                                Logger.d(tag, "MusixMatch yielded no lyrics, falling back to LRCLIB online")
                                getLrclibLyrics(
                                    song,
                                    artist,
                                    duration,
                                )
                            } else {
                                Logger.d(tag, "MusixMatch and LRCLIB completed, falling back to YouTube captions")
                                getYouTubeCaption(
                                    song.videoId,
                                    song,
                                    artist,
                                    duration,
                                    fallbackToSaved = false,
                                )
                            }
                        }
                    }
                }
        }
    }

    private fun getBiniLyrics(
        song: SongEntity,
        artist: String,
        duration: Int,
        fallbackToLrclib: Boolean = true,
    ) {
        val targetVideoId = song.videoId.removePrefix(MERGING_DATA_TYPE.VIDEO)
        viewModelScope.launch {
            lyricsCanvasRepository
                .getBiniLyrics(
                    artist = artist,
                    track = song.title,
                    duration = duration,
                    isrc = null,
                ).collectLatest { res ->
                    val currentVideoId = nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                        ?: nowPlayingState.value?.songEntity?.videoId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                    if (currentVideoId != null && currentVideoId.isNotEmpty() && targetVideoId != currentVideoId) {
                        Logger.w(tag, "BiniLyrics arrived for $targetVideoId but current song is $currentVideoId, ignoring")
                        return@collectLatest
                    }
                    val data = res.data
                    when (res) {
                        is Resource.Success if (data != null && !data.lines.isNullOrEmpty()) -> {
                            Logger.d(tag, "Get BiniLyrics Success for ${song.title} ($targetVideoId)")
                            updateLyrics(
                                targetVideoId,
                                duration,
                                data,
                                false,
                                LyricsProvider.BINI_LYRICS,
                            )
                            insertLyrics(
                                data.toLyricsEntity(
                                    targetVideoId,
                                ),
                            )
                            getAITranslationLyrics(
                                targetVideoId,
                                data,
                            )
                        }

                        else -> {
                            Logger.d(tag, "BiniLyrics yielded no lyrics for ${song.title}")
                            if (fallbackToLrclib) {
                                getLrclibLyrics(
                                    song = song,
                                    artist = artist,
                                    duration = duration,
                                )
                            } else {
                                Logger.d(tag, "BiniLyrics yielded no lyrics, falling back to Lyrica aggregator")
                                getLyricaLyrics(
                                    song = song,
                                    artist = artist,
                                    duration = duration,
                                )
                            }
                        }
                    }
                }
        }
    }

    private fun getLyricaLyrics(
        song: SongEntity,
        artist: String,
        duration: Int,
        fallbackToLrclib: Boolean = true,
    ) {
        val targetVideoId = song.videoId.removePrefix(MERGING_DATA_TYPE.VIDEO)
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            lyricsCanvasRepository
                .getLyricaLyrics(
                    artist = artist,
                    track = song.title,
                    duration = duration,
                ).collectLatest { res ->
                    val currentVideoId = nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                        ?: nowPlayingState.value?.songEntity?.videoId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                    if (currentVideoId != null && currentVideoId.isNotEmpty() && targetVideoId != currentVideoId) {
                        Logger.w(tag, "Lyrica lyrics arrived for $targetVideoId but current song is $currentVideoId, ignoring")
                        return@collectLatest
                    }
                    val data = res.data
                    when (res) {
                        is Resource.Success if (data != null && !data.lines.isNullOrEmpty()) -> {
                            Logger.d(tag, "Get Lyrica Lyrics Success for ${song.title} ($targetVideoId)")
                            updateLyrics(
                                targetVideoId,
                                duration,
                                data,
                                false,
                                LyricsProvider.LYRICA,
                            )
                            insertLyrics(
                                data.toLyricsEntity(
                                    targetVideoId,
                                ),
                            )
                            getAITranslationLyrics(
                                targetVideoId,
                                data,
                            )
                        }
                        else -> {
                            if (fallbackToLrclib) {
                                Logger.d(tag, "Lyrica yielded no lyrics for ${song.title}, falling back to LRCLIB")
                                getLrclibLyrics(
                                    song = song,
                                    artist = artist,
                                    duration = duration,
                                )
                            } else {
                                // Check local Room database as offline / network error fallback
                                val localSaved = lyricsCanvasRepository.getSavedLyrics(targetVideoId).firstOrNull()
                                if (localSaved != null) {
                                    val curId = nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                                        ?: nowPlayingState.value?.songEntity?.videoId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                                    if (curId == targetVideoId) {
                                        val lyricsData = localSaved.toLyrics()
                                        updateLyrics(
                                            targetVideoId,
                                            duration,
                                            lyricsData,
                                            false,
                                            LyricsProvider.LRCLIB,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
        }
    }

    private fun getBetterLyrics(
        song: SongEntity,
        artist: String,
        duration: Int,
    ) {
        viewModelScope.launch {
            lyricsCanvasRepository
                .getBetterLyrics(
                    artist,
                    song.title,
                    duration,
                ).collectLatest { res ->
                    val data = res.data
                    when (res) {
                        is Resource.Success if (data != null) -> {
                            Logger.d(tag, "Get BetterLyrics Success")
                            updateLyrics(
                                song.videoId,
                                duration,
                                data,
                                false,
                                LyricsProvider.BETTER_LYRICS,
                            )
                            insertLyrics(
                                data.toLyricsEntity(
                                    song.videoId,
                                ),
                            )
                            getAITranslationLyrics(
                                song.videoId,
                                data,
                            )
                        }

                        else -> {
                            log("Get BetterLyrics Error: ${res.message}")
                            getPulseMusicLyrics(
                                song.videoId,
                                song,
                                artist,
                                duration,
                            )
                        }
                    }
                }
        }
    }

    private suspend fun getPulseMusicTranslatedLyrics(
        videoId: String,
        lyrics: Lyrics,
    ) {
        val translationLanguage =
            dataStoreManager.translationLanguage.first()
        lyricsCanvasRepository.getPulseMusicTranslatedLyrics(videoId, translationLanguage).collectLatest { response ->
            val data = response.data
            when (response) {
                is Resource.Success if (data != null) -> {
                    // If PulseMusic translated lyrics are RICH_SYNCED (word-by-word),
                    // convert to LINE_SYNCED, downvote, and fallback to AI translation
                    if (data.syncType == "RICH_SYNCED") {
                        Logger.w(tag, "PulseMusic translated lyrics are RICH_SYNCED, downvoting and falling back to AI")
                        val pulseMusicLyricsId = data.pulseMusicLyrics?.id
                        if (!pulseMusicLyricsId.isNullOrEmpty()) {
                            viewModelScope.launch {
                                lyricsCanvasRepository
                                    .votePulseMusicTranslatedLyrics(pulseMusicLyricsId, false)
                                    .collectLatest { voteResult ->
                                        when (voteResult) {
                                            is Resource.Error -> Logger.w(tag, "Downvote RICH_SYNCED translated lyrics error: ${voteResult.message}")
                                            is Resource.Success -> Logger.d(tag, "Downvote RICH_SYNCED translated lyrics success")
                                        }
                                    }
                            }
                        }
                        // Fallback to AI translation
                        getAITranslationLyrics(videoId, lyrics)
                    } else {
                        Logger.d(tag, "Get PulseMusic Translated Lyrics Success")
                        updateLyrics(
                            videoId,
                            0,
                            data,
                            true,
                            LyricsProvider.PULSEMUSIC,
                        )
                    }
                }

                else -> {
                    Logger.w(tag, "Get PulseMusic Translated Lyrics Error: ${response.message}")
                    getAITranslationLyrics(
                        videoId,
                        lyrics,
                    )
                }
            }
        }
    }

    private suspend fun getAITranslationLyrics(
        videoId: String,
        lyrics: Lyrics,
    ) {
        Logger.d(tag, "Get AI Translation Lyrics for $videoId")
        val translationEnabled =
            dataStoreManager.useAITranslation.first() == TRUE ||
                dataStoreManager.enableTranslateLyric.first() == TRUE
        if (!translationEnabled) return

        val targetLanguage = normalizeTranslationLanguageCode(dataStoreManager.translationLanguage.first())
        val savedTranslatedLyrics =
            lyricsCanvasRepository
                .getSavedTranslatedLyrics(
                    videoId,
                    targetLanguage,
                ).firstOrNull()
        val origLinesForDiff = lyrics.lines.orEmpty()
        val savedLinesForDiff = savedTranslatedLyrics?.lines.orEmpty()
        val savedChangedRatio =
            if (origLinesForDiff.isNotEmpty() && origLinesForDiff.size == savedLinesForDiff.size) {
                origLinesForDiff.indices.count { i ->
                    origLinesForDiff[i].words.stripRichSyncTimestampsLocal().trim().lowercase() !=
                        savedLinesForDiff[i].words.trim().lowercase()
                }.toFloat() / origLinesForDiff.size.toFloat()
            } else if (savedLinesForDiff.isNotEmpty()) {
                1f
            } else {
                0f
            }
        if (savedTranslatedLyrics != null && !savedTranslatedLyrics.lines.isNullOrEmpty() && savedChangedRatio > 0.10f) {
            Logger.d(tag, "Get Saved Translated Lyrics ($targetLanguage)")
            updateLyrics(
                videoId,
                0,
                savedTranslatedLyrics.toLyrics(),
                true,
                LyricsProvider.LYRICA,
            )
            return
        }

        // First try Lyrica AI translation (live Netlify/Vercel endpoint, synced English/target lines)
        val curSong = nowPlayingState.value?.songEntity
        val artistName = curSong?.artistName?.joinToString(", ").orEmpty().ifBlank {
            _nowPlayingScreenData.value.artistName
        }
        val trackTitle = curSong?.title.orEmpty().ifBlank {
            _nowPlayingScreenData.value.nowPlayingTitle
        }
        var lyricaSuccess = false
        if (artistName.isNotEmpty() && trackTitle.isNotEmpty()) {
            val lyricaRes =
                runCatching {
                    lyricsCanvasRepository
                        .getLyricaTranslatedLyrics(
                            artist = artistName,
                            track = trackTitle,
                            targetLanguage = targetLanguage,
                        ).firstOrNull()
                }.getOrNull()
            val lData = lyricaRes?.data
            if (lyricaRes is Resource.Success && lData != null && !lData.lines.isNullOrEmpty()) {
                val origLines = lyrics.lines.orEmpty()
                val transLines = lData.lines.orEmpty()
                // Ignore "same-language echo" when Lyrica passes through non-English text unchanged
                val changedRatio =
                    if (origLines.isNotEmpty() && origLines.size == transLines.size) {
                        origLines.indices.count { i ->
                            origLines[i].words.stripRichSyncTimestampsLocal().trim().lowercase() !=
                                transLines[i].words.trim().lowercase()
                        }.toFloat() / origLines.size.toFloat()
                    } else {
                        1f
                    }
                if (changedRatio > 0.15f) {
                    lyricaSuccess = true
                    Logger.d(tag, "Get Lyrica Translated Lyrics Success ($targetLanguage)")
                    lyricsCanvasRepository.insertTranslatedLyrics(
                        TranslatedLyricsEntity(
                            videoId = videoId,
                            language = targetLanguage,
                            error = false,
                            lines = lData.lines,
                            syncType = lData.syncType,
                        ),
                    )
                    updateLyrics(
                        videoId,
                        0,
                        lData,
                        true,
                        LyricsProvider.LYRICA,
                    )
                }
            }
        }

        // Fallback to built-in Groq AI (DEFAULT_GROQ_API_KEY in AiClient or user custom key)
        if (!lyricaSuccess) {
            val lyricsForAi = if (lyrics.syncType == "RICH_SYNCED") lyrics.toSyncedLyrics() else lyrics
            lyricsCanvasRepository
                .getAITranslationLyrics(
                    lyricsForAi,
                    targetLanguage,
                ).cancellable()
                .collectLatest { aiRes ->
                    val data = aiRes.data
                    if (aiRes is Resource.Success && data != null && !data.lines.isNullOrEmpty()) {
                        lyricsCanvasRepository.insertTranslatedLyrics(
                            TranslatedLyricsEntity(
                                videoId = videoId,
                                language = targetLanguage,
                                error = false,
                                lines = data.lines,
                                syncType = data.syncType,
                            ),
                        )
                        updateLyrics(
                            videoId,
                            0,
                            data,
                            true,
                            LyricsProvider.AI,
                        )
                    }
                }
        }
    }

    private fun String.stripRichSyncTimestampsLocal(): String =
        replace(Regex("<\\d{1,2}:\\d{2}(?:\\.\\d{1,3})?>"), "").trim()

    private fun normalizeTranslationLanguageCode(raw: String?): String =
        when (raw?.trim()?.lowercase()) {
            null, "", "english" -> "en"
            "spanish" -> "es"
            "french" -> "fr"
            "german" -> "de"
            "hindi" -> "hi"
            "japanese" -> "ja"
            "vietnamese" -> "vi"
            "chinese" -> "zh"
            else -> raw.trim().lowercase().take(2).ifBlank { "en" }
        }

    private fun getSpotifyLyrics(
        track: Track,
        query: String,
        duration: Int? = null,
    ) {
        viewModelScope.launch {
            Logger.d("Check SpotifyLyrics", "SpotifyLyrics $query")
            lyricsCanvasRepository.getSpotifyLyrics(dataStoreManager, query, duration).cancellable().collect { response ->
                Logger.d("Check SpotifyLyrics", response.toString())
                val data = response.data
                when (response) {
                    is Resource.Success -> {
                        if (data != null && !data.lines.isNullOrEmpty()) {
                            insertLyrics(
                                data.toLyricsEntity(
                                    track.videoId,
                                ),
                            )
                            updateLyrics(
                                track.videoId,
                                duration ?: 0,
                                data,
                                false,
                                LyricsProvider.SPOTIFY,
                            )
                            getAITranslationLyrics(
                                track.videoId,
                                data,
                            )
                        } else {
                            getLrclibLyrics(
                                track.toSongEntity(),
                                track.artists.toListName().firstOrNull() ?: "",
                                duration ?: 0,
                            )
                        }
                    }

                    else -> {
                        getLrclibLyrics(
                            track.toSongEntity(),
                            track.artists.toListName().firstOrNull() ?: "",
                            duration ?: 0,
                        )
                    }
                }
            }
        }
    }

    private fun setLyricsProvider() {
        viewModelScope.launch {
            val songEntity = nowPlayingState.value?.songEntity ?: return@launch
            val isVideo = nowPlayingState.value?.mediaItem?.isVideo() ?: false
            getLyricsFromFormat(isVideo, songEntity, timeline.value.total.toInt() / 1000)
        }
    }


    fun activityRecreate() {
        _recreateActivity.value = true
    }

    fun activityRecreateDone() {
        _recreateActivity.value = false
    }

    fun addListToQueue(listTrack: ArrayList<Track>) {
        viewModelScope.launch {
            if (listTrack.size == 1 && dataStoreManager.endlessQueue.first() == TRUE) {
                mediaPlayerHandler.playNext(listTrack.first())
                makeToast(getString(Res.string.play_next))
            } else {
                mediaPlayerHandler.loadMoreCatalog(listTrack)
                makeToast(getString(Res.string.added_to_queue))
            }
        }
    }

    fun addToYouTubeLiked() {
        viewModelScope.launch {
            val videoId = mediaPlayerHandler.nowPlaying.first()?.mediaId
            if (videoId != null) {
                val like = likeStatus.value
                if (!like) {
                    songRepository
                        .addToYouTubeLiked(
                            mediaPlayerHandler.nowPlaying.first()?.mediaId,
                        ).collect { response ->
                            if (response == 200) {
                                makeToast(getString(Res.string.added_to_youtube_liked))
                                getLikeStatus(videoId)
                            } else {
                                makeToast(getString(Res.string.error))
                            }
                        }
                } else {
                    songRepository
                        .removeFromYouTubeLiked(
                            mediaPlayerHandler.nowPlaying.first()?.mediaId,
                        ).collect {
                            if (it == 200) {
                                makeToast(getString(Res.string.removed_from_youtube_liked))
                                getLikeStatus(videoId)
                            } else {
                                makeToast(getString(Res.string.error))
                            }
                        }
                }
            }
        }
    }

    fun setAbLoopStart() {
        val videoId =
            _nowPlayingState.value?.track?.videoId
                ?: _nowPlayingState.value?.songEntity?.videoId
                ?: _nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                ?: return
        val pos = _timeline.value.current.coerceAtLeast(0L)
        _abLoopState.update { current ->
            val keepEnd = current.endMs?.takeIf { current.videoId == videoId && it > pos + 1_000L }
            AbLoopState(videoId = videoId, startMs = pos, endMs = keepEnd)
        }
        makeToast("Loop start A set")
    }

    fun setAbLoopEnd() {
        val videoId =
            _nowPlayingState.value?.track?.videoId
                ?: _nowPlayingState.value?.songEntity?.videoId
                ?: _nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                ?: return
        val total = _timeline.value.total.coerceAtLeast(0L)
        val rawPos = _timeline.value.current.coerceAtLeast(0L)
        val existingStart = _abLoopState.value.startMs?.takeIf { _abLoopState.value.videoId == videoId } ?: (rawPos - 15_000L).coerceAtLeast(0L)
        val validEnd = if (rawPos > existingStart + 1_000L) rawPos else (existingStart + 10_000L).coerceAtMost(if (total > 0L) total else existingStart + 10_000L)
        _abLoopState.value = AbLoopState(videoId = videoId, startMs = existingStart, endMs = validEnd)
        makeToast("Loop A ⇄ B active")
    }

    fun clearAbLoop() {
        _abLoopState.value = AbLoopState()
        makeToast("A ⇄ B Loop cleared")
    }

    fun queueAiSimilarTracks() {
        if (_isQueueingAiSimilar.value) return
        val title = _nowPlayingScreenData.value.nowPlayingTitle
        val artist = _nowPlayingScreenData.value.artistName
        if (title.isBlank()) return
        viewModelScope.launch {
            _isQueueingAiSimilar.value = true
            runCatching {
                val vibeSeed = "Songs musically and emotionally similar to \"$title\" by $artist"
                val picks = commonRepository.getAiRecommendedTracks(forceRefresh = true, limit = 8, vibeHint = vibeSeed)
                val currentVid = _nowPlayingState.value?.track?.videoId ?: _nowPlayingState.value?.songEntity?.videoId
                val toAdd = ArrayList(picks.map { it.track }.filter { it.videoId != currentVid })
                if (toAdd.isNotEmpty()) {
                    mediaPlayerHandler.loadMoreCatalog(toAdd, isAddToQueue = true)
                    makeToast("Groq AI added ${toAdd.size} similar tracks to queue")
                } else {
                    makeToast("No similar studio tracks found right now")
                }
            }.onFailure { err ->
                Logger.w(tag, "queueAiSimilarTracks failed: ${err.message}")
                makeToast("Could not curate similar tracks")
            }
            _isQueueingAiSimilar.value = false
        }
    }

    fun applyPlaybackPreset(
        speed: Float,
        pitch: Int = 0,
        label: String = "",
    ) {
        viewModelScope.launch {
            dataStoreManager.setPlaybackSpeed(speed.coerceIn(0.5f, 2.0f))
            dataStoreManager.setPitch(pitch.coerceIn(-12, 12))
            if (label.isNotBlank()) {
                makeToast("Audio vibe: $label")
            }
        }
    }

    fun getTranslucentBottomBar() = dataStoreManager.translucentBottomBar

    fun getEnableLiquidGlass() = dataStoreManager.enableLiquidGlass

    fun getLocalTrackingEnabled() = dataStoreManager.localTrackingEnabled

    // Drives the Mix for you tab: YouTube hands an anonymous session no mixes at all.
    fun getYouTubeLoggedIn() = dataStoreManager.loggedIn

    fun getThemeMode() = dataStoreManager.themeMode

    fun getThemeColorSource() = dataStoreManager.themeColorSource

    fun getCustomThemeColor() = dataStoreManager.customThemeColor

    fun getNowPlayingStyle() = dataStoreManager.nowPlayingStyle

    fun getAmbientMode() = dataStoreManager.ambientMode

    fun setAmbientMode(enabled: Boolean) {
        viewModelScope.launch {
            dataStoreManager.setAmbientMode(enabled)
        }
    }

    fun getLyricsStyle() = dataStoreManager.lyricsStyle

    fun getLyricsOffsetMs() = dataStoreManager.lyricsOffsetMs

    fun getHideVolumeBar() = dataStoreManager.getString(DataStoreManager.HIDE_VOLUME_BAR)
    fun getHideSongStatus() = dataStoreManager.getString(DataStoreManager.HIDE_SONG_STATUS)
    fun getPlayNextOnSwipe() = dataStoreManager.getString(DataStoreManager.PLAY_NEXT_ON_SWIPE)
    fun getLegacyMesh() = dataStoreManager.getString(DataStoreManager.LEGACY_MESH_GRADIENT)
    fun getHighPerformanceMode() = dataStoreManager.getString(DataStoreManager.HIGH_PERFORMANCE_MODE)
    fun getSkipStartupSplash() = dataStoreManager.getString(DataStoreManager.SKIP_STARTUP_SPLASH)
    fun getMemorySaverMode() = dataStoreManager.getString(DataStoreManager.MEMORY_SAVER_MODE)
    fun getReduceAnimations() = dataStoreManager.getString(DataStoreManager.REDUCE_ANIMATIONS)
    fun getDontRepeatSongsInSession() = dataStoreManager.getString(DataStoreManager.DONT_REPEAT_SONGS_IN_SESSION)
    fun getPlayAnimOverCellular() = dataStoreManager.getString(DataStoreManager.PLAY_ANIM_CELLULAR)

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            dataStoreManager.setThemeMode(mode)
        }
    }

    fun setThemeColorSource(source: String) {
        viewModelScope.launch {
            dataStoreManager.setThemeColorSource(source)
        }
    }

    fun setCustomThemeColor(argbHex: String) {
        viewModelScope.launch {
            dataStoreManager.setCustomThemeColor(argbHex)
        }
    }

    fun setNowPlayingStyle(style: String) {
        viewModelScope.launch {
            dataStoreManager.setNowPlayingStyle(style)
        }
    }

    fun setLyricsStyle(style: String) {
        viewModelScope.launch {
            dataStoreManager.setLyricsStyle(style)
        }
    }

    fun getRomanizationLanguages() = dataStoreManager.romanizationLanguages

    fun setRomanizationLanguages(languages: Set<RomanizationLanguage>) {
        viewModelScope.launch {
            // Sorted by name so the stored string is stable: an unsorted Set writes a different
            // value for the same selection depending on iteration order, which makes the DataStore
            // flow emit on a change that did not happen.
            dataStoreManager.setRomanizationLanguages(languages.map { it.name }.sorted().joinToString(","))
        }
    }


    fun reloadDestination(destination: KClass<*>) {
        _reloadDestination.value = destination
    }

    fun reloadDestinationDone() {
        _reloadDestination.value = null
    }


    fun dismissUpdate() {
        _showUpdateDialog.value = false
        _updateDownloadState.value = UpdateDownloadState.Idle
    }

    fun setShowUpdateDialog(show: Boolean) {
        _showUpdateDialog.value = show
    }

    fun resetUpdateDownloadState() {
        _updateDownloadState.value = UpdateDownloadState.Idle
    }

    fun downloadAndInstallUpdate(update: UpdateData) {
        viewModelScope.launch {
            _updateDownloadState.value = UpdateDownloadState.Downloading(0f, 0L, 0L)
            downloadAndInstallAppUpdate(
                update = update,
                onProgress = { progress, downloaded, total ->
                    _updateDownloadState.value = UpdateDownloadState.Downloading(progress, downloaded, total)
                },
                onReadyToInstall = {
                    _updateDownloadState.value = UpdateDownloadState.ReadyToInstall
                },
                onError = { err ->
                    _updateDownloadState.value = UpdateDownloadState.Error(err)
                },
            )
        }
    }

    private fun isNewerVersion(remote: String, current: String): Boolean {
        if (current.isBlank()) return true
        val cleanRemote = remote.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        val cleanCurrent = current.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        val remoteParts = cleanRemote.split(".").mapNotNull { it.toIntOrNull() }
        val currentParts = cleanCurrent.split(".").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    fun checkForAppUpdate(silent: Boolean = true) {
        viewModelScope.launch {
            try {
                VersionManager.initialize()
                updateRepository.checkForGithubReleaseUpdate().collect { res ->
                    when (res) {
                        is Resource.Success -> {
                            val update = res.data
                            if (update != null && update.tagName.isNotBlank()) {
                                val current = VersionManager.getVersionName().trim().removePrefix("v").removePrefix("V")
                                val remote = update.tagName.trim().removePrefix("v").removePrefix("V")
                                if (remote.isNotEmpty() && isNewerVersion(remote, current)) {
                                    _availableUpdate.value = update
                                    _showUpdateDialog.value = true
                                    notifyAppUpdateAvailable(update)
                                    recordUpdateNotification(update)
                                    if (!silent) {
                                        makeToast("Update available: v$remote")
                                    }
                                } else if (!silent) {
                                    makeToast("Pulse Music is up to date (v$current)")
                                }
                            }
                        }
                        is Resource.Error -> {
                            if (!silent) {
                                makeToast("Unable to check for updates. Please try again later.")
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Logger.e(tag, "checkForAppUpdate error: ${e.message}")
                if (!silent) {
                    makeToast("Unable to check for updates. Please try again later.")
                }
            }
        }
    }

    private suspend fun recordUpdateNotification(update: UpdateData) {
        runCatching {
            val cleanVer = update.cleanVersion()
            if (cleanVer.isBlank()) return
            val releaseLink = update.releaseUrl()
            if (commonRepository.isNotificationExists(releaseLink)) return
            val details =
                buildString {
                    val header = update.title?.trim().orEmpty()
                    if (header.isNotBlank()) {
                        appendLine(header)
                    }
                    append(update.formatNotificationSummary(maxLines = 6))
                }.trim()
            commonRepository.insertNotification(
                NotificationEntity(
                    channelId = "pulse_app_update_$cleanVer",
                    name = "Pulse Music v$cleanVer Update Available",
                    type = NotificationEntity.TYPE_APP_UPDATE,
                    link = releaseLink,
                    description = details,
                ),
            )
        }.onFailure { e ->
            Logger.w(tag, "Failed to record update notification: ${e.message}")
        }
    }

    fun shouldCheckForUpdate(): Boolean = true


    fun downloadFile(bitmap: ImageBitmap) {
        val fileName =
            "${nowPlayingScreenData.value.nowPlayingTitle} - ${nowPlayingScreenData.value.artistName}"
                .replace(Regex("""[|\\?*<":>]"""), "")
                .replace(" ", "_")
        val path =
            "${getDownloadFolderPath()}/$fileName"
        viewModelScope.launch {
            nowPlayingState.value?.track?.let { track ->
                val bytesArray = bitmap.toByteArray()
                try {
                    if (bytesArray != null) {
                        FileSystem.SYSTEM.write("$path.jpg".toPath()) {
                            write(bytesArray)
                        }
                        Logger.d(tag, "Thumbnail saved to $path.jpg")
                    }
                } catch (e: Exception) {
                    throw RuntimeException(e)
                }
                songRepository
                    .downloadToFile(
                        track = track,
                        videoId = track.videoId,
                        path = path,
                        isVideo = nowPlayingScreenData.value.isVideo,
                    ).collectLatest {
                        _downloadFileProgress.value = it
                    }
            }
        }
    }

    fun downloadFileDone() {
        _downloadFileProgress.value = DownloadProgress.INIT
    }

    fun onDoneReview(isDismissOnly: Boolean = true) {
        viewModelScope.launch {
            if (!isDismissOnly) {
                dataStoreManager.doneOpenAppTime()
            } else {
                dataStoreManager.openApp()
            }
        }
    }

    fun onDoneRequestingShareLyrics(contributor: Pair<String, String>? = null) {
        viewModelScope.launch {
            dataStoreManager.setHelpBuildLyricsDatabase(true)
            dataStoreManager.setContributorLyricsDatabase(
                contributor,
            )
        }
    }

    fun setBitmap(bitmap: ImageBitmap?) {
        _nowPlayingScreenData.update {
            it.copy(bitmap = bitmap)
        }
    }



    /**
     * Vote for PulseMusic original lyrics (upvote or downvote)
     * @param upvote true for upvote, false for downvote
     */
    fun voteLyrics(upvote: Boolean) {
        val lyricsData = _nowPlayingScreenData.value.lyricsData
        val lyricsProvider = lyricsData?.lyricsProvider
        val pulseMusicLyricsId = lyricsData?.lyrics?.pulseMusicLyrics?.id ?: return

        if (lyricsProvider != LyricsProvider.PULSEMUSIC || pulseMusicLyricsId.isEmpty()) {
            Logger.w(tag, "Cannot vote: not a PulseMusic lyrics or missing ID")
            return
        }

        viewModelScope.launch {
            _lyricsVoteState.update {
                it?.copy(
                    state = VoteState.Loading,
                )
            }
            lyricsCanvasRepository
                .votePulseMusicLyrics(
                    lyricsId = pulseMusicLyricsId,
                    upvote = upvote,
                ).collectLatest { result ->
                    when (result) {
                        is Resource.Error -> {
                            Logger.w(tag, "Vote PulseMusic Lyrics Error ${result.message}")
                            _lyricsVoteState.update {
                                it?.copy(
                                    state = VoteState.Error(result.message ?: "Unknown error"),
                                )
                            }
                        }

                        is Resource.Success -> {
                            Logger.d(tag, "Vote PulseMusic Lyrics Success")
                            _lyricsVoteState.update {
                                it?.copy(
                                    state = VoteState.Success(upvote),
                                    vote = it.vote + if (upvote) 1 else -1,
                                )
                            }
                            makeToast(getString(Res.string.vote_submitted))
                        }
                    }
                }
        }
    }

    private fun resetLyricsVoteState() {
        runCatching {
            _lyricsVoteState.value = null
            _translatedVoteState.value = null
        }.onFailure {
            Logger.w(tag, "Failed to reset lyrics vote state: ${it.message}")
        }
    }

    /**
     * Vote for PulseMusic translated lyrics (upvote or downvote)
     * @param upvote true for upvote, false for downvote
     */
    fun voteTranslatedLyrics(upvote: Boolean) {
        val translatedLyrics = _nowPlayingScreenData.value.lyricsData?.translatedLyrics
        val lyricsProvider = translatedLyrics?.second
        val pulseMusicLyricsId = translatedLyrics?.first?.pulseMusicLyrics?.id ?: return

        if (lyricsProvider != LyricsProvider.PULSEMUSIC || pulseMusicLyricsId.isEmpty()) {
            Logger.w(tag, "Cannot vote: not a PulseMusic translated lyrics or missing ID")
            return
        }

        viewModelScope.launch {
            _translatedVoteState.update {
                it?.copy(
                    state = VoteState.Loading,
                )
            }
            lyricsCanvasRepository
                .votePulseMusicTranslatedLyrics(
                    translatedLyricsId = pulseMusicLyricsId,
                    upvote = upvote,
                ).collectLatest { result ->
                    when (result) {
                        is Resource.Error -> {
                            Logger.w(tag, "Vote PulseMusic Translated Lyrics Error ${result.message}")
                            _translatedVoteState.update {
                                it?.copy(
                                    state = VoteState.Error(result.message ?: "Unknown error"),
                                )
                            }
                        }

                        is Resource.Success -> {
                            Logger.d(tag, "Vote PulseMusic Translated Lyrics Success")
                            _translatedVoteState.update {
                                it?.copy(
                                    state = VoteState.Success(upvote),
                                    vote = it.vote + if (upvote) 1 else -1,
                                )
                            }
                            makeToast(getString(Res.string.vote_submitted))
                        }
                    }
                }
        }
    }

    fun shouldStopMusicService(): Boolean = cachedKillServiceOnExit

    fun isUserLoggedIn(): Boolean = cachedIsLoggedIn

    // Flow-based variant of [isUserLoggedIn] so composables can collect login state once
    // instead of calling runBlocking inside composition (used by NowPlayingScreenContent).
    fun isUserLoggedInFlow(): Flow<Boolean> = dataStoreManager.cookie.map { it.isNotEmpty() }

    fun isCombineFavoriteAndYTLiked(): Boolean = cachedCombineFavAndLiked
}

sealed class UIEvent {
    data object PlayPause : UIEvent()

    data object Backward : UIEvent()

    data object Forward : UIEvent()

    data object Next : UIEvent()

    data object Previous : UIEvent()

    /**
     * Always advances to the previous track — bypasses the 3-second
     * "seek to start of current track" rule used by [Previous]. Used by the
     * NowPlaying artwork pager swipe.
     */
    data object SkipToPrevious : UIEvent()

    data object Stop : UIEvent()

    data object Shuffle : UIEvent()

    data object Repeat : UIEvent()

    data class UpdateProgress(
        val newProgress: Float,
    ) : UIEvent()

    data class UpdateVolume(
        val newVolume: Float,
    ) : UIEvent()

    data object ToggleLike : UIEvent()
}

enum class LyricsProvider {
    PULSEMUSIC,
    YOUTUBE,
    SPOTIFY,
    LRCLIB,
    BETTER_LYRICS,
    BINI_LYRICS,
    MUSIXMATCH,
    LYRICA,
    AI,
    OFFLINE,
}

data class NowPlayingScreenData(
    val playlistName: String,
    val nowPlayingTitle: String,
    val artistName: String,
    val isVideo: Boolean,
    val isExplicit: Boolean = false,
    val thumbnailURL: String?,
    val canvasData: CanvasData? = null,
    val lyricsData: LyricsData? = null,
    val songInfoData: SongInfoEntity? = null,
    val bitmap: ImageBitmap? = null,
) {
    data class CanvasData(
        val isVideo: Boolean,
        val url: String,
    )

    data class LyricsData(
        val lyrics: Lyrics,
        val translatedLyrics: Pair<Lyrics, LyricsProvider>? = null,
        val lyricsProvider: LyricsProvider,
    )

    companion object {
        fun initial(): NowPlayingScreenData =
            NowPlayingScreenData(
                nowPlayingTitle = "",
                artistName = "",
                isVideo = false,
                thumbnailURL = null,
                canvasData = null,
                lyricsData = null,
                songInfoData = null,
                playlistName = "",
            )
    }
}

data class VoteData(
    val id: String,
    val vote: Int,
    val state: VoteState,
)

sealed class VoteState {
    data object Idle : VoteState()

    data object Loading : VoteState()

    data class Success(
        val upvote: Boolean,
    ) : VoteState()

    data class Error(
        val message: String,
    ) : VoteState()
}

/**
 * Whether a stored canvas url points at something a player should open rather than an image.
 *
 * The column holds whatever the active source wrote: a Spotify canvas is an `.mp4`, while AM
 * animated artwork is an HLS `.m3u8` master playlist. Testing only for `.mp4` — as this did before
 * AM existed — sends every AM artwork down the still-image branch, and because the branch that
 * reads this is the one that restores a *cached* url, the failure only appears from the second play
 * of a track onwards.
 */
internal fun String.isCanvasVideoUrl(): Boolean =
    contains(".mp4", ignoreCase = true) ||
        contains(".m3u8", ignoreCase = true) ||
        contains("mime=video", ignoreCase = true) ||
        contains("googlevideo.com", ignoreCase = true)
