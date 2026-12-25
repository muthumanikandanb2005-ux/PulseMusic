package com.manikandan.data.mediaservice

import com.manikandan.common.ASC
import com.manikandan.common.CUSTOM_ORDER
import com.manikandan.common.Config.ALBUM_CLICK
import com.manikandan.common.Config.PLAYLIST_CLICK
import com.manikandan.common.Config.RADIO_CLICK
import com.manikandan.common.Config.RECOVER_TRACK_QUEUE
import com.manikandan.common.Config.SHARE
import com.manikandan.common.Config.SONG_CLICK
import com.manikandan.common.Config.VIDEO_CLICK
import com.manikandan.common.DESC
import com.manikandan.common.LOCAL_PLAYLIST_ID
import com.manikandan.common.LOCAL_PLAYLIST_ID_SAVED_QUEUE
import com.manikandan.common.MERGING_DATA_TYPE
import com.manikandan.common.SPONSOR_BLOCK_MIN_SEGMENT_SECONDS
import com.manikandan.common.SPONSOR_BLOCK_SKIP_MARGIN_MS
import com.manikandan.common.TITLE
import com.manikandan.data.db.Converters
import com.manikandan.data.lastfm.LastfmScrobbler
import com.manikandan.data.mediaservice.mac.MacOSMediaIntegration
import com.manikandan.data.mediaservice.mac.MacOSRemoteCommandListener
import com.manikandan.data.mediaservice.mac.NowPlayingInfo
import com.manikandan.data.service.JioSaavnService
import com.manikandan.data.service.SpotifyTrackCache
import com.manikandan.domain.data.entities.NewFormatEntity
import com.manikandan.domain.data.entities.SongEntity
import com.manikandan.domain.data.model.browse.album.Track
import com.manikandan.domain.data.model.mediaService.SponsorSkipSegments
import com.manikandan.domain.data.model.searchResult.songs.Artist
import com.manikandan.domain.data.model.streams.YouTubeWatchEndpoint
import com.manikandan.domain.data.player.AudioEffects
import com.manikandan.domain.data.player.CinematicAudioEffect
import com.manikandan.domain.data.player.DelayEffect
import com.manikandan.domain.data.player.DolbyAtmosEffect
import com.manikandan.domain.data.player.DolbyAtmosProfile
import com.manikandan.domain.data.player.GenericCastState
import com.manikandan.domain.data.player.GenericCommandButton
import com.manikandan.domain.data.player.GenericMediaItem
import com.manikandan.domain.data.player.GenericMediaMetadata
import com.manikandan.domain.data.player.GenericPlaybackParameters
import com.manikandan.domain.data.player.GenericTracks
import com.manikandan.domain.data.player.PlayerConstants
import com.manikandan.domain.data.player.PlayerError
import com.manikandan.domain.data.player.ReverbEffect
import com.manikandan.domain.data.player.ReverbPreset
import com.manikandan.domain.extension.isVideo
import com.manikandan.domain.extension.now
import com.manikandan.domain.extension.toGenericMediaItem
import com.manikandan.domain.extension.toSongEntity
import com.manikandan.domain.extension.upgradeArtworkUrl
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.manager.DataStoreManager.Values.FALSE
import com.manikandan.domain.manager.DataStoreManager.Values.TRUE
import com.manikandan.domain.mediaservice.handler.ControlState
import com.manikandan.domain.mediaservice.handler.MediaPlayerHandler
import com.manikandan.domain.mediaservice.handler.NowPlayingTrackState
import com.manikandan.domain.mediaservice.handler.PlayerEvent
import com.manikandan.domain.mediaservice.handler.PlaylistType
import com.manikandan.domain.mediaservice.handler.QueueData
import com.manikandan.domain.mediaservice.handler.RepeatState
import com.manikandan.domain.mediaservice.handler.SimpleMediaState
import com.manikandan.domain.mediaservice.handler.SleepTimerState
import com.manikandan.domain.mediaservice.handler.HearingSafetyStatus
import com.manikandan.domain.mediaservice.handler.ListeningHealthState
import com.manikandan.domain.mediaservice.handler.ToastType
import com.manikandan.domain.mediaservice.player.MediaPlayerInterface
import com.manikandan.domain.mediaservice.player.MediaPlayerListener
import com.manikandan.domain.repository.AnalyticsRepository
import com.manikandan.domain.repository.LocalPlaylistRepository
import com.manikandan.domain.repository.SongRepository
import com.manikandan.domain.repository.StreamRepository
import com.manikandan.domain.utils.FilterState
import com.manikandan.domain.utils.MusicVideoType
import com.manikandan.domain.utils.Resource
import com.manikandan.domain.utils.connectArtists
import com.manikandan.domain.utils.toArrayListTrack
import com.manikandan.domain.utils.toListName
import com.manikandan.domain.utils.toSongEntity
import com.manikandan.domain.utils.toTrack
import com.manikandan.logger.Logger
import com.my.kizzy.DiscordRPC
import com.pulsemusic.media_jvm.memory.MemoryTrimmer
import com.pulsemusic.media_jvm.mpv.MpvPlayerAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.cancellable
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.flow.singleOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.koin.mp.KoinPlatform.getKoin
import org.simpmusic.nowplayingcenter.NPYC
import org.simpmusic.nowplayingcenter.domain.NowPlayingListener
import org.simpmusic.nowplayingcenter.domain.Platform
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow

private val TAG = "JvmMediaPlayerHandler"

// Ceiling on how far the published position may run ahead of the last real reading from mpv.
// Sized just above the largest staircase step measured on this machine (~520 ms), so an ordinary
// gap is bridged while a genuine stall stops the number rather than letting it drift.
private const val SMOOTH_MAX_LEAD_MS = 600L

// A jump wider than this is a seek or a track change, not the staircase — take the real value
// immediately instead of easing towards it.
private const val SMOOTH_SNAP_MS = 1_000L

class JvmMediaPlayerHandlerImpl(
    private val dataStoreManager: DataStoreManager,
    private val songRepository: SongRepository,
    private val streamRepository: StreamRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val coroutineScope: CoroutineScope,
) : MediaPlayerHandler,
    MediaPlayerListener {
    private val backgroundScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // Smoothing state for the position this handler PUBLISHES. Measured on 2026-09-12: mpv moves
    // `time-pos` only three to four times a second, in steps of 250-500 ms, so the raw number is a
    // staircase and every progress bar and clock in the app inherits it. Upstream cannot do better
    // — mpv#13695 asks for a finer property and is still open, and mpv#4195 shows property
    // observation is coarser still — so the client has to fill the gaps in itself, which is exactly
    // what mpv#15253 tells client authors to do.
    //
    // Only what is PUBLISHED is smoothed. Everything that reads the player to decide something —
    // the crossfade trigger, the sleep timer, the position persist, the scrobbler — still sees
    // mpv's own number.
    private var smoothAnchorMs = -1L
    private var smoothAnchorAtNanos = 0L
    private var smoothLastPublishedMs = -1L

    /**
     * Drops the smoothing so the very next tick publishes mpv's own number.
     *
     * Called wherever the position is MOVED rather than allowed to advance. The numeric guard in
     * [smoothedPosition] cannot stand in for this: the most the published value can ever run ahead
     * is [SMOOTH_MAX_LEAD_MS], so a backwards seek shorter than that is arithmetically
     * indistinguishable from having simply extrapolated too far — and treated as the latter, the
     * bar would sit still instead of following the drag.
     */
    private fun resetPositionSmoothing() {
        smoothAnchorMs = -1L
        smoothLastPublishedMs = -1L
    }

    private fun smoothedPosition(rawMs: Long): Long {
        val playing = _controlState.value.isPlaying
        val nowNanos = System.nanoTime()
        val resync =
            !playing ||
                smoothAnchorMs < 0L ||
                rawMs < 0L ||
                kotlin.math.abs(rawMs - smoothLastPublishedMs) > SMOOTH_SNAP_MS
        if (resync) {
            smoothAnchorMs = rawMs
            smoothAnchorAtNanos = nowNanos
            smoothLastPublishedMs = rawMs
            return rawMs
        }
        if (rawMs != smoothAnchorMs) {
            smoothAnchorMs = rawMs
            smoothAnchorAtNanos = nowNanos
        }
        val speed = player.playbackParameters.speed.takeIf { it > 0f } ?: 1f
        val elapsedMs = ((nowNanos - smoothAnchorAtNanos) / 1_000_000L * speed).toLong()
        val predictedMs = smoothAnchorMs + elapsedMs.coerceAtMost(SMOOTH_MAX_LEAD_MS)
        val publishedMs = maxOf(smoothLastPublishedMs, predictedMs)
        smoothLastPublishedMs = publishedMs
        return publishedMs
    }

    // Linux (MPRIS) and Windows (SMTC) both go through NPYC/JMTC; initialized asynchronously
    // after construction so startup does not block on native COM / D-Bus setup.
    @Volatile
    private var nypc: NPYC? = null

    // macOS Media Integration (Now Playing Center + Remote Command Center)
    private var consecutivePlayerErrors = 0
    private var endlessBatchRetryCount = 0
    private var lastLoadMoreTimeMs = 0L

    @Volatile
    private var isEndlessQueueCached: Boolean = true
    @Volatile
    private var isExplicitContentEnabledCached: Boolean = true

    // Session track history to prevent ever repeating songs
    private val sessionSeenVideoIds = java.util.Collections.synchronizedSet(LinkedHashSet<String>())
    // Used radio seed tracks to continuously rotate recommendations
    private val usedRadioSeedVideoIds = java.util.Collections.synchronizedSet(LinkedHashSet<String>())

    private val macOSMediaIntegration: MacOSMediaIntegration? by lazy {
        if (MacOSMediaIntegration.isSupported()) {
            MacOSMediaIntegration.getInstance()
        } else {
            null
        }
    }

    private fun getPlatform(): Platform {
        val os = System.getProperty("os.name").lowercase()
        return if (os.contains("win")) {
            Platform.Windows
        } else if (os.contains("mac")) {
            Platform.MacOs
        } else {
            Platform.Linux(
                "Pulse Music",
                "com.pulse.music",
            )
        }
    }

    override val player: MediaPlayerInterface = getKoin().get()

    @Volatile
    private var discordRPC: DiscordRPC? = null

    /**
     * Built here rather than injected: it needs nothing this handler does not already hold, and
     * threading it through [createMediaServiceHandler] would mean changing that expect signature
     * and all three actuals for one dependency.
     */
    private val lastfmScrobbler = LastfmScrobbler(dataStoreManager)
    override var onUpdateNotification: (List<GenericCommandButton>) -> Unit = {}
    override var showToast: (ToastType) -> Unit = {}
    override var pushPlayerError: (PlayerError) -> Unit = {}
    private val _simpleMediaState = MutableStateFlow<SimpleMediaState>(SimpleMediaState.Initial)
    override val simpleMediaState: StateFlow<SimpleMediaState> = _simpleMediaState.asStateFlow()

    private val _nowPlaying = MutableStateFlow<GenericMediaItem?>(player.currentMediaItem)
    override val nowPlaying: StateFlow<GenericMediaItem?> = _nowPlaying.asStateFlow()

    private val _queueData =
        MutableStateFlow<QueueData>(
            QueueData(
                queueState = QueueData.StateSource.STATE_CREATED,
                data = QueueData.Data(),
            ),
        )
    override val queueData = _queueData.asStateFlow()

    private val _controlState =
        MutableStateFlow<ControlState>(
            ControlState(
                isPlaying = player.isPlaying,
                isShuffle = player.shuffleModeEnabled,
                repeatState =
                    when (player.repeatMode) {
                        PlayerConstants.REPEAT_MODE_ONE -> {
                            RepeatState.One
                        }

                        PlayerConstants.REPEAT_MODE_ALL -> {
                            RepeatState.All
                        }

                        PlayerConstants.REPEAT_MODE_OFF -> {
                            RepeatState.None
                        }

                        else -> {
                            RepeatState.None
                        }
                    },
                isLiked = false,
                isNextAvailable = player.hasNextMediaItem(),
                isPreviousAvailable = player.hasPreviousMediaItem(),
                isCrossfading = false,
                volume = player.volume,
            ),
        )

    override val controlState: StateFlow<ControlState> = _controlState.asStateFlow()

    private val _nowPlayingState = MutableStateFlow<NowPlayingTrackState>(NowPlayingTrackState.initial())
    override val nowPlayingState: StateFlow<NowPlayingTrackState> = _nowPlayingState.asStateFlow()

    private val _sleepTimerState = MutableStateFlow<SleepTimerState>(SleepTimerState(false, 0))
    override val sleepTimerState: StateFlow<SleepTimerState> = _sleepTimerState.asStateFlow()

    // SponsorBlock skip segments
    private val _skipSegments: MutableStateFlow<List<SponsorSkipSegments>?> = MutableStateFlow<List<SponsorSkipSegments>?>(null)
    override val skipSegments: StateFlow<List<SponsorSkipSegments>?> = _skipSegments.asStateFlow()

    private val _format: MutableStateFlow<NewFormatEntity?> = MutableStateFlow<NewFormatEntity?>(null)
    override val format: StateFlow<NewFormatEntity?> = _format.asStateFlow()

    private val _currentSongIndex: MutableStateFlow<Int> = MutableStateFlow(player.currentMediaItemIndex)
    override val currentSongIndex: StateFlow<Int> = _currentSongIndex.asStateFlow()

    // Desktop never casts; expose a fixed not-casting state to satisfy the interface.
    override val castState: StateFlow<GenericCastState> = MutableStateFlow(GenericCastState.NOT_CASTING).asStateFlow()

    private val _discoveryRatio = MutableStateFlow(1.0f)
    override val discoveryRatio: StateFlow<Float> = _discoveryRatio.asStateFlow()

    override fun setDiscoveryRatio(ratio: Float) {
        _discoveryRatio.value = ratio.coerceIn(0f, 1f)
        coroutineScope.launch {
            dataStoreManager.setDiscoveryRatio(ratio.coerceIn(0f, 1f))
        }
    }

    private val _listeningHealthState = MutableStateFlow(ListeningHealthState())
    override val listeningHealthState: StateFlow<ListeningHealthState> = _listeningHealthState.asStateFlow()

    private var continuousPlaybackSeconds = 0
    private var lastReminderSentAtMinute = 0

    // List of Specific variables

    private var skipSilent = false

    private var normalizeVolume = false

    private var watchTimeList: ArrayList<Float> = arrayListOf()

    private var volumeNormalizationJob: Job? = null

    private var sleepTimerJob: Job? = null

    /** How long the sleep timer spends ramping the volume down before it stops playback. */
    private val sleepFadeDurationMs = 5_000L

    /** Steps in that ramp — 50, matching the crossfade ramp, so 100ms per step at 5 seconds. */
    private val sleepFadeSteps = 50

    /**
     * Silence held after the ramp before playback is actually stopped.
     *
     * On Android the gain sits ahead of the audio sink, which buffers 250–750 ms, so pausing the
     * instant the ramp hits zero still cuts at roughly -12 dBFS. Desktop rides the device mixer and
     * is immediate, but keeps the same tail: it costs nothing during silence and keeps both
     * platforms on one timeline.
     */
    private val sleepFadeTailMs = 800L

    private var getSkipSegmentsJob: Job? = null

    private var getFormatJob: Job? = null

    private var progressJob: Job? = null

    private var bufferedJob: Job? = null

    private var updateNotificationJob: Job? = null

    private var toggleLikeJob: Job? = null

    private var loadJob: Job? = null
    private val restoreQueueMutex = Mutex()

    private var songEntityJob: Job? = null

    private var jobWatchtime: Job? = null

    private var getDataOfNowPlayingTrackStateJob: Job? = null

    // Discord Rich Presence is pushed event-driven (song change, resume, seek, speed) instead of on
    // the 100ms progress tick: the gateway only tolerates a few presence updates per minute, so the
    // old 10Hz spam kept disconnecting the socket and froze presence on the previous song (#2236).
    // Ordering uses a monotonic sequence (rpcEventSeq), NOT wall-clock time, since the wall clock can
    // step backward (NTP/manual) and would otherwise freeze presence. Snapshots are written with a
    // compare-and-keep-newest update (never overwriting a newer `seq` with an older one, regardless of
    // suspend-resume interleaving) and conflated through a single sender (rpcSenderJob), which drops
    // any snapshot older than the last one it handled and drops snapshots while playback isn't active
    // (per controlState.isPlaying) so a stale in-flight send can't resurrect presence after pause/close.
    private val rpcEventSeq = AtomicLong(0L)

    private data class RpcSnapshot(
        val song: SongEntity,
        val progressMs: Long,
        val durationMs: Long,
        val speed: Float,
        val seq: Long,
    )

    private val rpcSnapshotFlow = MutableStateFlow<RpcSnapshot?>(null)

    @Volatile
    private var rpcSenderJob: Job? = null

    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = false
        }

    private fun fromListIntToString(list: List<Int>?): String? = list?.let { json.encodeToString(list) }

    private fun fromStringToListInt(value: String?): List<Int>? =
        try {
            value?.let { json.decodeFromString<List<Int>>(it) }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }

    //
    @Volatile
    private var dontRepeatSessionCached: Boolean = false

    @Volatile
    private var saferVolumeLimitCached: Boolean = false

    init {
        player.addListener(this)
        progressJob = Job()
        bufferedJob = Job()
        sleepTimerJob = Job()
        volumeNormalizationJob = Job()
        updateNotificationJob = Job()
        coroutineScope.launch {
            dataStoreManager.discoveryRatio.collectLatest { ratio ->
                _discoveryRatio.value = ratio
            }
        }
        startListeningHealthTracking()
        toggleLikeJob = Job()
        loadJob = Job()
        songEntityJob = Job()
        getSkipSegmentsJob = Job()
        getFormatJob = Job()
        jobWatchtime = Job()
        backgroundScope.launch {
            skipSilent = dataStoreManager.skipSilent.first() == TRUE
        }
        // Collected rather than read once like the settings around it: the equalizer is adjusted
        // while music is playing, and a curve that only takes effect after a restart is useless
        // for judging what you just changed.
        backgroundScope.launch {
            combine(
                dataStoreManager.equalizerEnabled,
                dataStoreManager.equalizerBands,
                dataStoreManager.equalizerPreamp,
            ) { enabled, bands, preamp -> Triple(enabled == TRUE, bands, preamp) }
                .distinctUntilChanged()
                .collect { (enabled, bands, preamp) ->
                    // Switched off sends a flat curve rather than skipping the call: the filter
                    // chain has to actually come out of mpv, and the stored bands are left alone
                    // so switching back on returns to the user's own shape.
                    player.setEqualizer(
                        bandsDb =
                            if (enabled) bands.split(",").mapNotNull { it.trim().toFloatOrNull() } else emptyList(),
                        preampDb = if (enabled) preamp else 0f,
                    )
                }
        }
        // A collector of its own rather than more legs on the equalizer's: `combine` takes at most
        // five flows with a lambda, and these seven fold into two halves that each stand alone.
        backgroundScope.launch {
            val delayEffects =
                combine(
                    dataStoreManager.delayEnabled,
                    dataStoreManager.delayTimeMs,
                    dataStoreManager.delayFeedback,
                    dataStoreManager.delayMix,
                ) { enabled, timeMs, feedback, mix ->
                    // Off is null rather than a zero mix: the filter has to actually come out of
                    // mpv's chain, and the stored values are left alone so switching back on
                    // returns to the user's own settings.
                    if (enabled == TRUE) DelayEffect(timeMs = timeMs, feedback = feedback, mix = mix) else null
                }
            val reverbEffects =
                combine(
                    dataStoreManager.reverbEnabled,
                    dataStoreManager.reverbPreset,
                    dataStoreManager.reverbMix,
                ) { enabled, presetName, mix ->
                    if (enabled == TRUE) {
                        ReverbEffect(
                            // A room written by a newer build is a name this one has never heard
                            // of; falling back beats letting valueOf take the whole collector down.
                            preset = runCatching { ReverbPreset.valueOf(presetName) }.getOrDefault(ReverbPreset.HALL),
                            mix = mix,
                        )
                    } else {
                        null
                    }
                }
            val dolbyAtmosSupported = isDesktopDolbyAtmosSupported()
            val dolbyAtmosEffects =
                combine(
                    dataStoreManager.dolbyAtmosEnabled,
                    dataStoreManager.dolbyAtmosProfile,
                ) { enabled, profileName ->
                    if (enabled == TRUE && dolbyAtmosSupported) {
                        DolbyAtmosEffect(
                            profile = runCatching { DolbyAtmosProfile.valueOf(profileName) }.getOrDefault(DolbyAtmosProfile.DYNAMIC),
                        )
                    } else {
                        null
                    }
                }
            val cinematicEffects =
                combine(
                    dataStoreManager.cinematicAudioEnabled,
                    dataStoreManager.cinematicAudioSpeed,
                    dataStoreManager.cinematicAudioDepth,
                ) { enabled, speed, depth ->
                    if (enabled == TRUE) CinematicAudioEffect(speedSeconds = speed, depth = depth) else null
                }
            combine(delayEffects, reverbEffects, cinematicEffects, dolbyAtmosEffects) { echo, room, cinematic, dolbyAtmos ->
                AudioEffects(delay = echo, reverb = room, cinematic = cinematic, dolbyAtmos = dolbyAtmos)
            }
                .distinctUntilChanged()
                .collect { effects -> player.setAudioEffects(effects) }
        }
        _nowPlaying.value = player.currentMediaItem
        backgroundScope.launch {
            normalizeVolume = dataStoreManager.normalizeVolume.first() == TRUE
            if (dataStoreManager.saveStateOfPlayback.first() == TRUE) {
                Logger.d(TAG, "SaveStateOfPlayback TRUE")
                val shuffleKey = dataStoreManager.shuffleKey.first()
                val repeatKey = dataStoreManager.repeatKey.first()
            Logger.d(TAG, "Shuffle: $shuffleKey")
            Logger.d(TAG, "Repeat: $repeatKey")
            val restoredShuffle = shuffleKey == TRUE
            val restoredRepeatMode =
                when (repeatKey) {
                    DataStoreManager.REPEAT_ONE -> PlayerConstants.REPEAT_MODE_ONE
                    DataStoreManager.REPEAT_ALL -> PlayerConstants.REPEAT_MODE_ALL
                    else -> PlayerConstants.REPEAT_MODE_OFF
                }
            player.shuffleModeEnabled = restoredShuffle
            player.repeatMode = restoredRepeatMode
            // Ensure controlState is in sync after restore, regardless of listener callbacks
            _controlState.value =
                _controlState.value.copy(
                    isShuffle = restoredShuffle,
                    repeatState =
                        when (restoredRepeatMode) {
                            PlayerConstants.REPEAT_MODE_ONE -> RepeatState.One
                            PlayerConstants.REPEAT_MODE_ALL -> RepeatState.All
                            else -> RepeatState.None
                        },
                )
        }
        player.volume = dataStoreManager.playerVolume.first()
            mayBeRestoreQueue()
        }
        backgroundScope.launch {
            dataStoreManager.getString(DataStoreManager.DONT_REPEAT_SESSION).collect {
                dontRepeatSessionCached = it.equals("true", ignoreCase = true)
            }
        }
        backgroundScope.launch {
            dataStoreManager.saferVolumeLimitEnabled.collect { enabled ->
                saferVolumeLimitCached = enabled
                if (enabled && player.volume > 0.75f) {
                    player.volume = 0.75f
                }
            }
        }
        coroutineScope.launch(Dispatchers.Default) {
            val platform = getPlatform()
            if (platform is Platform.Linux || platform is Platform.Windows) {
                val created = runCatching { NPYC(platform) }.getOrNull()
                if (created != null) {
                    created.setListener(
                        object : NowPlayingListener {
                            override fun onPlayPause() {
                                coroutineScope.launch {
                                    onPlayerEvent(PlayerEvent.PlayPause)
                                }
                            }

                            override fun onNext() {
                                coroutineScope.launch {
                                    onPlayerEvent(PlayerEvent.Next)
                                }
                            }

                            override fun onPrevious() {
                                coroutineScope.launch {
                                    onPlayerEvent(PlayerEvent.Previous)
                                }
                            }

                            override fun onStop() {
                                coroutineScope.launch {
                                    onPlayerEvent(PlayerEvent.Stop)
                                }
                            }
                        },
                    )
                    nypc = created
                    val existingSong = _nowPlayingState.value.songEntity
                    if (existingSong != null) {
                        created.setNowPlaying(
                            existingSong.title,
                            existingSong.artistName?.joinToString(", ") ?: "Pulse Music",
                            existingSong.albumName ?: "",
                            existingSong.thumbnails,
                        )
                    } else {
                        created.setNowPlaying(
                            "Pulse Music",
                            "Ready to play",
                            "Pulse Music",
                            null,
                        )
                    }
                    updateNotification()
                }
            }
            // Initialize macOS media integration off the constructor path
            initializeMacOSMediaIntegration()
        }
        coroutineScope.launch {
            dataStoreManager.endlessQueue.collect {
                isEndlessQueueCached = (it == TRUE)
            }
        }
        coroutineScope.launch {
            dataStoreManager.explicitContentEnabled.collect {
                isExplicitContentEnabledCached = (it != FALSE)
            }
        }
        coroutineScope.launch {
            val controlStateJob =
                launch {
                    controlState.collectLatest {
                        updateNotification()
                    }
                }
            val skipSegmentsJob =
                launch {
                    simpleMediaState
                        .filter { it is SimpleMediaState.Progress }
                        .map {
                            val current = (it as SimpleMediaState.Progress).progress
                            val duration = player.duration
                            if (duration > 0L) {
                                (current.toFloat() / player.duration) * 100
                            } else {
                                -1f
                            }
                        }.filter { it >= 0f }
                        .distinctUntilChanged()
                        .collect { current ->
                            if (dataStoreManager.sponsorBlockEnabled.first() == TRUE) {
                                if (player.duration > 0L) {
                                    val skipSegments = skipSegments.value
                                    val listCategory = dataStoreManager.getSponsorBlockCategories()
                                    if (skipSegments != null) {
                                        for (skip in skipSegments) {
                                            if (listCategory.contains(skip.category)) {
                                                if (skip.segment[1] - skip.segment[0] < SPONSOR_BLOCK_MIN_SEGMENT_SECONDS) {
                                                    continue
                                                }
                                                val firstPart = ((skip.segment[0] / skip.videoDuration) * 100).toFloat()
                                                val secondPart =
                                                    ((skip.segment[1] / skip.videoDuration) * 100).toFloat()
                                                if (current in firstPart..secondPart) {
                                                    Logger.w(TAG, "Seek to $secondPart")
                                                    Logger.d(TAG, "Seek to Cr: $current, First: $firstPart, Second: $secondPart")
                                                    skipSegment(
                                                        (secondPart * player.duration).toLong() / 100 + SPONSOR_BLOCK_SKIP_MARGIN_MS,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                }
            val playbackJob =
                launch {
                    format.collectLatest { formatTemp ->
                        if (dataStoreManager.sendBackToGoogle.first() == TRUE) {
                            if (formatTemp != null) {
                                println("format in viewModel: $formatTemp")
                                Logger.d(TAG, "Collect format ${formatTemp.videoId}")
                                Logger.w(TAG, "Format expire at ${formatTemp.expiredTime}")
                                Logger.i(TAG, "AtrUrl ${formatTemp.playbackTrackingAtrUrl}")
                                initPlayback(
                                    formatTemp.playbackTrackingVideostatsPlaybackUrl,
                                    formatTemp.playbackTrackingAtrUrl,
                                    formatTemp.playbackTrackingVideostatsWatchtimeUrl,
                                    formatTemp.cpn,
                                )
                            }
                        }
                    }
                }
            val playbackSpeedPitchJob =
                launch {
                    combine(dataStoreManager.playbackSpeed, dataStoreManager.pitch) { speed, pitch ->
                        Pair(speed, pitch)
                    }.distinctUntilChanged().collectLatest { pair ->
                        Logger.w(TAG, "Playback speed: ${pair.first}, Pitch: ${pair.second}")
                        player.playbackParameters =
                            GenericPlaybackParameters(
                                pair.first,
                                2f.pow(pair.second.toFloat() / 12),
                            )
                        Logger.w(TAG, "Playback current speed: ${player.playbackParameters.speed}, Pitch: ${player.playbackParameters.pitch}")
                        // A speed change shifts the RPC start/end timestamps (Discord renders the bar
                        // from timestamps client-side), so refresh presence while actively playing.
                        if (player.isPlaying) {
                            nowPlayingState.value.songEntity?.let { updateDiscordRpc(it) }
                        }
                    }
                }
            val discordRPCEnabledJob =
                launch {
                    // Run Rich Presence only when enabled AND logged in (non-blank token); a blank-token
                    // DiscordRPC loops reconnect forever (issue #2157). Combining both flows also tears
                    // the RPC down as soon as the token is cleared on logout.
                    combine(
                        dataStoreManager.richPresenceEnabled,
                        dataStoreManager.discordToken,
                    ) { enabled, token ->
                        enabled == TRUE && token.isNotBlank()
                    }.distinctUntilChanged()
                        .collectLatest { shouldRun ->
                            if (shouldRun) {
                                // Both branches below are independently idempotent: a toggle
                                // on→off→on race must not skip (re)creating whichever of
                                // discordRPC/rpcSenderJob dropped out (#Fix 6).
                                if (discordRPC == null) {
                                    discordRPC = DiscordRPC(dataStoreManager.discordToken.first())
                                }
                                if (rpcSenderJob?.isActive != true) {
                                    // One sender for the whole RPC lifetime: collectLatest cancels an
                                    // in-flight send (socket spin-wait or artwork HTTP) the moment a
                                    // newer snapshot arrives, giving both ordering and latest-wins.
                                    rpcSenderJob =
                                        coroutineScope.launch(Dispatchers.IO) {
                                            var lastHandledSeq = 0L
                                            rpcSnapshotFlow.filterNotNull().collectLatest { snap ->
                                                if (snap.seq < lastHandledSeq) return@collectLatest
                                                lastHandledSeq = snap.seq
                                                // Drop it if playback stopped meanwhile — e.g. a
                                                // seek's updateDiscordRpc() suspends at
                                                // playbackSpeed.first() and its snapshot lands here
                                                // after onIsPlayingChanged(false) already closed the
                                                // RPC (Fix 1). controlState.value is a safe field
                                                // read from Dispatchers.IO, unlike player.isPlaying.
                                                if (!controlState.value.isPlaying) return@collectLatest
                                                discordRPC
                                                    ?.updateSong(snap.progressMs, snap.durationMs, snap.speed, snap.song)
                                                    ?.onFailure { Logger.e(TAG, "Discord RPC update failed: ${it.message}") }
                                            }
                                        }
                                    nowPlayingState.value.songEntity?.let { song ->
                                        updateDiscordRpc(song)
                                    }
                                }
                            } else {
                                // NonCancellable: this cleanup must run to completion even if a newer
                                // upstream emission cancels this collectLatest action mid-flight,
                                // otherwise the next `shouldRun` pass could see a half-torn-down state
                                // (Fix 6).
                                withContext(NonCancellable) {
                                    rpcSenderJob?.cancel()
                                    rpcSenderJob = null
                                    if (discordRPC?.isRpcRunning() == true) {
                                        discordRPC?.closeRPC()
                                    }
                                    discordRPC = null
                                    // Drop any retained snapshot so a relaunched sender (fresh
                                    // lastHandledSeq = 0) can't replay a stale update to the freshly
                                    // created socket on an off→on toggle (Fix B). rpcEventSeq itself is
                                    // NOT reset — it must stay monotonic across toggles.
                                    rpcSnapshotFlow.value = null
                                }
                            }
                        }
                }
            controlStateJob.join()
            skipSegmentsJob.join()
            playbackJob.join()
            playbackSpeedPitchJob.join()
            discordRPCEnabledJob.join()
        }
    }

    private fun getDataOfNowPlayingState(mediaItem: GenericMediaItem) {
        val videoId =
            if (mediaItem.isVideo()) {
                mediaItem.mediaId.removePrefix(MERGING_DATA_TYPE.VIDEO)
            } else {
                mediaItem.mediaId
            }
        val track =
            queueData.value.data.listTracks
                ?.find { it.videoId == videoId }
        val immediateSongEntity = track?.toSongEntity() ?: mediaItem.toSongEntity()
        _nowPlayingState.update {
            it.copy(
                mediaItem = mediaItem,
                track = track,
                songEntity = immediateSongEntity,
            )
        }
        _format.value = null
        _skipSegments.value = null
        getDataOfNowPlayingTrackStateJob?.cancel()
        getDataOfNowPlayingTrackStateJob =
            coroutineScope.launch {
                Logger.w(TAG, "getDataOfNowPlayingState: $videoId")
                songRepository.getSongById(videoId).cancellable().firstOrNull().let { songEntity ->
                    // Both branches resolve to an entity that already carries the up-scaled
                    // thumbnail, so the now-playing state, Discord RPC and the OS media panels
                    // get the high-res URL immediately instead of waiting for the DB flow to
                    // re-emit. The regex matches any "=w<n>" / "-h<n>" size segment, not just
                    // w120, so 60/226/etc. are up-scaled too (parity with Android).
                    val resolvedFallbackUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                    val mediaArtwork = mediaItem.metadata.artworkUri?.takeIf { it.isNotBlank() && !it.contains("/vi/null/") }
                    val bestTrackThumb =
                        track?.thumbnails
                            ?.maxByOrNull { it.width.toLong() * it.height.toLong() }
                            ?.url
                            ?: track?.thumbnails?.lastOrNull()?.url
                    val song: SongEntity =
                        if (songEntity != null) {
                            _controlState.update { it.copy(isLiked = songEntity.liked) }
                            val existingThumb = songEntity.thumbnails?.takeIf { it.isNotBlank() && !it.contains("/vi/null/") }
                            val rawThumb = bestTrackThumb ?: mediaArtwork ?: existingThumb ?: resolvedFallbackUrl
                            val thumbUrl = upgradeArtworkUrl(rawThumb) ?: rawThumb
                            if (songEntity.thumbnails != thumbUrl) {
                                songRepository.updateThumbnailsSongEntity(thumbUrl, songEntity.videoId).firstOrNull()?.let {
                                    Logger.w(TAG, "getDataOfNowPlayingState: Updated thumbs $it")
                                }
                            }
                            // Rows written before the parsers carried YouTube's real MUSIC_VIDEO_TYPE_*
                            // hold an invented label ("Song", "video", a view count). They are corrected
                            // here as the user plays them rather than by a migration. normalize() drops
                            // anything that is not a real type, so an unknown never overwrites a known one.
                            MusicVideoType.normalize(track?.videoType)?.let { freshVideoType ->
                                if (songEntity.videoType != freshVideoType) {
                                    songRepository.updateVideoTypeSongEntity(freshVideoType, songEntity.videoId).firstOrNull()?.let {
                                        Logger.w(TAG, "getDataOfNowPlayingState: Updated videoType $it")
                                    }
                                }
                            }
                            songRepository.updateSongInLibrary(now(), songEntity.videoId).firstOrNull().let {
                                Logger.w(TAG, "getDataOfNowPlayingState: $it")
                            }
                            songRepository.updateListenCount(songEntity.videoId)
                            songEntity.copy(thumbnails = thumbUrl)
                        } else {
                            _controlState.update { it.copy(isLiked = false) }
                            val rawThumb = bestTrackThumb ?: mediaArtwork ?: resolvedFallbackUrl
                            val thumbUrl = upgradeArtworkUrl(rawThumb) ?: rawThumb
                            val newSong =
                                (track?.toSongEntity() ?: mediaItem.toSongEntity()).copy(
                                    thumbnails = thumbUrl,
                                )
                            songRepository
                                .insertSong(newSong)
                                .firstOrNull()
                                ?.let {
                                    Logger.w(TAG, "getDataOfNowPlayingState: $it")
                                }
                            newSong
                        }
                    Logger.w(TAG, "getDataOfNowPlayingState: $songEntity")
                    Logger.w(TAG, "getDataOfNowPlayingState: $track")
                    _nowPlayingState.update {
                        it.copy(
                            songEntity = song,
                        )
                    }
                    updateDiscordRpc(song)
                    // Launched separately: "now playing" is a network round trip, and this job
                    // still has the rest of the track state to publish.
                    coroutineScope.launch { lastfmScrobbler.onTrackStarted(song) }
                    nypc?.setNowPlaying(
                        song.title,
                        song.artistName?.joinToString(", ") ?: "",
                        song.albumName ?: "",
                        song.thumbnails,
                    )
                    updateMacOSNowPlayingInfo(song)
                    Logger.w(TAG, "getDataOfNowPlayingState: ${nowPlayingState.value}")
                }
                songEntityJob?.cancel()
                songEntityJob =
                    coroutineScope.launch {
                        songRepository.getSongAsFlow(videoId).cancellable().filterNotNull().collectLatest { songEntity ->
                            if (dataStoreManager.explicitContentEnabled.first() == FALSE && songEntity.isExplicit) {
                                showToast(ToastType.ExplicitContent)
                                if (player.hasNextMediaItem()) {
                                    player.seekToNext()
                                } else if (player.hasPreviousMediaItem()) {
                                    player.seekToPrevious()
                                } else {
                                    player.stop()
                                }
                                return@collectLatest
                            }
                            _nowPlayingState.update {
                                it.copy(
                                    songEntity = songEntity,
                                )
                            }
                            _controlState.update {
                                it.copy(
                                    isLiked = songEntity.liked,
                                )
                            }
                        }
                    }
                if (dataStoreManager.sponsorBlockEnabled.first() == TRUE) {
                    getSkipSegments(videoId)
                }
                if (dataStoreManager.sendBackToGoogle.first() == TRUE) {
                    getFormat(videoId)
                }
            }
    }

    private fun getSkipSegments(videoId: String) {
        _skipSegments.value = null
        coroutineScope.launch {
            streamRepository.getSkipSegments(videoId).collect { response ->
                when (response) {
                    is Resource.Success -> {
                        _skipSegments.value = response.data
                    }

                    is Resource.Error -> {
                        Logger.e(TAG, "getSkipSegments: ${response.message}")
                        _skipSegments.value = null
                    }
                }
            }
        }
    }

    private fun getFormat(mediaId: String?) {
        getFormatJob?.cancel()
        getFormatJob =
            coroutineScope.launch {
                if (mediaId != null) {
                    streamRepository.getFormatFlow(mediaId).cancellable().collectLatest { f ->
                        Logger.w(TAG, "Get format for $mediaId: $f")
                        if (f != null) {
                            _format.emit(f)
                        } else {
                            _format.emit(null)
                        }
                    }
                }
            }
    }

    private fun initPlayback(
        playback: String?,
        atr: String?,
        watchTime: String?,
        cpn: String?,
    ) {
        jobWatchtime?.cancel()
        coroutineScope.launch {
            if (playback != null && atr != null && watchTime != null && cpn != null) {
                watchTimeList = arrayListOf()
                streamRepository
                    .initPlayback(playback, atr, watchTime, cpn, queueData.value.data.playlistId)
                    .collect {
                        if (it.first == 204) {
                            Logger.d("Check initPlayback", "Success")
                            watchTimeList.add(0f)
                            watchTimeList.add(5.54f)
                            watchTimeList.add(it.second)
                            updateWatchTime()
                        }
                    }
            }
        }
    }

    private fun updateWatchTime() {
        coroutineScope.launch {
            jobWatchtime =
                launch {
                    simpleMediaState.collect { state ->
                        if (state is SimpleMediaState.Progress) {
                            val value = state.progress
                            if (value > 0 && watchTimeList.isNotEmpty()) {
                                val second = (value / 1000).toFloat()
                                if (second in watchTimeList.last()..watchTimeList.last() + 1.2f) {
                                    val watchTimeUrl =
                                        _format.value?.playbackTrackingVideostatsWatchtimeUrl
                                    val cpn = _format.value?.cpn
                                    if (second + 20.23f < (player.duration / 1000).toFloat()) {
                                        watchTimeList.add(second + 20.23f)
                                        if (watchTimeUrl != null && cpn != null) {
                                            streamRepository
                                                .updateWatchTime(
                                                    watchTimeUrl,
                                                    watchTimeList,
                                                    cpn,
                                                    queueData.value.data.playlistId,
                                                ).collect { response ->
                                                    if (response == 204) {
                                                        Logger.d("Check updateWatchTime", "Success")
                                                    }
                                                }
                                        }
                                    } else {
                                        watchTimeList.clear()
                                        if (watchTimeUrl != null && cpn != null) {
                                            streamRepository
                                                .updateWatchTimeFull(
                                                    watchTimeUrl,
                                                    cpn,
                                                    queueData.value.data.playlistId,
                                                ).collect { response ->
                                                    if (response == 204) {
                                                        Logger.d("Check updateWatchTimeFull", "Success")
                                                    }
                                                }
                                        }
                                    }
                                    Logger.w("Check updateWatchTime", watchTimeList.toString())
                                }
                            }
                        }
                    }
                }
            jobWatchtime?.join()
        }
    }

    private fun updateNextPreviousTrackAvailability() {
        _controlState.value =
            _controlState.value.copy(
                isNextAvailable = player.hasNextMediaItem(),
                isPreviousAvailable = player.hasPreviousMediaItem(),
            )
        coroutineScope.launch {
            nypc?.setButtonEnabled(
                isPlaying = controlState.value.isPlaying,
                canGoNext = controlState.value.isNextAvailable,
                canGoPrevious = controlState.value.isPreviousAvailable,
            )
        }
        updateMacOSCommandsEnabled()
    }

    private fun addMediaItemNotSet(
        mediaItem: GenericMediaItem,
        index: Int? = null,
    ) {
        index?.let {
            player.addMediaItem(it, mediaItem)
        } ?: player.addMediaItem(mediaItem)
        updateNextPreviousTrackAvailability()
    }

    private fun moveMediaItem(
        fromIndex: Int,
        newIndex: Int,
    ) {
        player.moveMediaItem(fromIndex, newIndex)
        _currentSongIndex.value = player.currentMediaItemIndex
    }

    private fun skipSegment(position: Long) {
        resetPositionSmoothing()
        if (position in 0..player.duration) {
            player.seekTo(position)
        } else if (position > player.duration) {
            player.seekToNext()
        }
        // SponsorBlock skip moves the position without going through onPlayerEvent; refresh presence
        // so Discord's client-side rendered progress bar reflects the new timestamps.
        if (controlState.value.isPlaying) {
            nowPlayingState.value.songEntity?.let { updateDiscordRpc(it) }
        }
    }

    private fun updateNotification() {
        updateNotificationJob?.cancel()
        updateNotificationJob =
            coroutineScope.launch {
                var id = (player.currentMediaItem?.mediaId ?: "")
                if (id.contains("Video")) {
                    id = id.removePrefix("Video")
                }
                val liked =
                    songRepository
                        .getSongById(id)
                        .firstOrNull()
                        ?.liked ?: false
                Logger.w("Check liked", liked.toString())
                _controlState.value = _controlState.value.copy(isLiked = liked)
                onUpdateNotification.invoke(
                    listOf(
                        GenericCommandButton.Like(liked),
                        GenericCommandButton.Repeat(repeatState = _controlState.value.repeatState),
                        GenericCommandButton.Radio,
                        GenericCommandButton.Shuffle(isShuffled = _controlState.value.isShuffle),
                    ),
                )
            }
    }

    // Region: Override functions
    override fun startProgressUpdate() {
        // Cancel any previous loop first: both onIsPlayingChanged(true) and PlayerEvent.PlayPause
        // land here, and VLC re-emits isPlaying=true on rebuffer/next-track, so a leaked loop
        // would otherwise multiply the UI updates and the periodic position writes (#2152).
        progressJob?.cancel()
        progressJob =
            coroutineScope.launch {
                // Persist the playback position to DataStore on this interval so a hard quit
                // or crash while playing still restores the correct position instead of
                // restarting the track from the beginning (#2152, parity with Android). The
                // position is otherwise only saved on pause / track change / release, which
                // misses uninterrupted playback.
                val positionPersistIntervalMs = 5_000L
                // 50 ms, which is only safe BECAUSE the published position is smoothed below.
                //
                // _simpleMediaState is a StateFlow of a data class, so a tick carrying the same
                // value as the previous one is swallowed and the UI gets nothing that round. While
                // this loop published mpv's raw number — a staircase changing three or four times a
                // second — most ticks were duplicates, and which ones survived depended on where
                // the tick happened to land: the clock visibly sped up and slowed down, and ticking
                // faster made it worse. The smoothed value is derived from the wall clock, so it
                // differs on every tick and nothing is swallowed. Rate is now free to choose, and
                // twice as many even steps reads better than half as many.
                val tickIntervalMs = 50L
                var sinceLastPositionSaveMs = 0L
                while (true) {
                    delay(tickIntervalMs)
                    if (!player.isPlaying) continue
                    val pos = player.currentPosition
                    _simpleMediaState.value = SimpleMediaState.Progress(smoothedPosition(pos))
                    sinceLastPositionSaveMs += tickIntervalMs
                    if (sinceLastPositionSaveMs >= positionPersistIntervalMs) {
                        sinceLastPositionSaveMs = 0
                        mayBeSaveRecentPosition()
                        // MPNowPlayingInfoCenter extrapolates elapsed time from playbackRate; updating
                        // every 5s (plus on play/pause/seek) eliminates 30 Hz XPC/ObjC churn on macOS.
                        updateMacOSElapsedTime()
                        // Riding the existing 5s tick instead of adding one: the scrobble point is
                        // half the track or four minutes, so five seconds of granularity is plenty
                        // and the 100ms loop stays as cheap as it was.
                        lastfmScrobbler.onProgress(pos)
                    }
                }
            }
    }

    override fun startBufferedUpdate() {
        // Same reason as startProgressUpdate: this is reached once per track load and once per
        // stall, and stopBufferedUpdate only ever cancels the newest job — so without this every
        // earlier loop survives and keeps pushing Loading every 500 ms, forever. After a handful of
        // tracks those leaked loops drown out the progress updates that clear the loading flag.
        bufferedJob?.cancel()
        bufferedJob =
            coroutineScope.launch {
                while (true) {
                    delay(500)
                    _simpleMediaState.value =
                        SimpleMediaState.Loading(player.bufferedPercentage, player.duration)
                    // Tracks whose catalog metadata carries no duration would otherwise stay at
                    // 0:00 forever on desktop; VLC only knows the real length once the media is
                    // parsed, so backfill it here (parity with Android).
                    val current = nowPlayingState.value.songEntity
                    if (current?.durationSeconds == 0 && player.duration > 0L) {
                        _nowPlayingState.update {
                            it.copy(
                                songEntity =
                                    current.copy(
                                        durationSeconds = (player.duration / 1000).toInt(),
                                    ),
                            )
                        }
                    }
                }
            }
    }

    override fun stopProgressUpdate() {
        progressJob?.cancel()
        Logger.w(TAG, "stopProgressUpdate: ${progressJob?.isActive}")
    }

    override fun stopBufferedUpdate() {
        bufferedJob?.cancel()
        // Deliberately emits nothing. This runs when buffering *ends*, so publishing Loading here
        // said the opposite of what happened — and because it is the last write of
        // onIsLoadingChanged(false), it was the value the UI actually settled on.
    }

    override suspend fun onPlayerEvent(playerEvent: PlayerEvent) {
        when (playerEvent) {
            is PlayerEvent.UpdateVolume -> {
                val targetVol =
                    if (saferVolumeLimitCached && playerEvent.newVolume > 0.75f) {
                        coroutineScope.launch(Dispatchers.Main) {
                            runCatching { showToast(ToastType.SaferVolumeLimitActive) }
                        }
                        0.75f
                    } else {
                        playerEvent.newVolume
                    }
                Logger.w(TAG, "onPlayerEvent: UpdateVolume $targetVol (requested=${playerEvent.newVolume})")
                player.volume = targetVol
            }

            PlayerEvent.Backward -> {
                player.seekBack()
                // A seek moves the position and Discord renders the progress bar client-side from the
                // start/end timestamps (no periodic push), so refresh presence while playing.
                if (player.isPlaying) {
                    nowPlayingState.value.songEntity?.let { updateDiscordRpc(it) }
                }
            }

            PlayerEvent.Forward -> {
                player.seekForward()
                if (player.isPlaying) {
                    nowPlayingState.value.songEntity?.let { updateDiscordRpc(it) }
                }
            }

            PlayerEvent.PlayPause -> {
                val shouldPause = player.isPlaying || _controlState.value.isPlaying
                _controlState.value = _controlState.value.copy(isPlaying = !shouldPause)
                if (shouldPause) {
                    stopProgressUpdate()
                    player.pause()
                } else {
                    consecutivePlayerErrors = 0
                    player.play()
                    startProgressUpdate()
                }
            }

            PlayerEvent.Next -> {
                resetCrossfade()
                val currentIdx = player.currentMediaItemIndex
                val totalItems = player.mediaItemCount
                val tracks = queueData.value.data.listTracks
                val currentTrack = tracks.getOrNull(currentIdx)
                val currentLang = currentTrack?.let { TrackLanguageFilter.detectLanguage(it) } ?: TrackLanguageFilter.LANG_UNKNOWN

                if (totalItems - currentIdx <= 5 || !player.hasNextMediaItem()) {
                    loadMore()
                }

                // If user is listening to a regional language song, skip forward strictly to a same-language song
                if (currentLang != TrackLanguageFilter.LANG_UNKNOWN && currentLang != TrackLanguageFilter.LANG_ENGLISH && tracks.isNotEmpty()) {
                    var targetIdx = currentIdx + 1
                    while (targetIdx < tracks.size && !TrackLanguageFilter.isCompatibleLanguage(tracks[targetIdx], listOfNotNull(currentTrack))) {
                        Logger.d(TAG, "Skipping past incompatible song: ${tracks[targetIdx].title} to stay in $currentLang")
                        targetIdx++
                    }
                    if (targetIdx < tracks.size && targetIdx < player.mediaItemCount) {
                        if (targetIdx == currentIdx + 1) {
                            player.seekToNext()
                        } else {
                            player.seekTo(targetIdx, 0)
                            player.play()
                        }
                        return
                    } else if (targetIdx >= tracks.size) {
                        fetchNextEndlessQueueBatch()
                        if (player.hasNextMediaItem()) {
                            player.seekToNext()
                        }
                        return
                    }
                }

                player.seekToNext()
            }

            PlayerEvent.Previous -> {
                resetCrossfade()
                player.seekToPrevious()
            }

            PlayerEvent.SkipToPrevious -> {
                resetCrossfade()
                player.seekToPreviousMediaItem()
            }

            PlayerEvent.Stop -> {
                stopProgressUpdate()
                player.stop()
                _nowPlayingState.value = NowPlayingTrackState.initial()
            }

            is PlayerEvent.UpdateProgress -> {
                resetPositionSmoothing()
                player.seekTo((player.duration * playerEvent.newProgress / 100).toLong())
                if (player.isPlaying) {
                    nowPlayingState.value.songEntity?.let { updateDiscordRpc(it) }
                }
            }

            PlayerEvent.Shuffle -> {
                if (player.shuffleModeEnabled) {
                    player.shuffleModeEnabled = false
                    _controlState.value = _controlState.value.copy(isShuffle = false)
                } else {
                    player.shuffleModeEnabled = true
                    _controlState.value = _controlState.value.copy(isShuffle = true)
                }
            }

            PlayerEvent.Repeat -> {
                when (player.repeatMode) {
                    PlayerConstants.REPEAT_MODE_OFF -> {
                        player.repeatMode = PlayerConstants.REPEAT_MODE_ALL
                        _controlState.value = _controlState.value.copy(repeatState = RepeatState.All)
                    }

                    PlayerConstants.REPEAT_MODE_ONE -> {
                        player.repeatMode = PlayerConstants.REPEAT_MODE_OFF
                        _controlState.value = _controlState.value.copy(repeatState = RepeatState.None)
                    }

                    PlayerConstants.REPEAT_MODE_ALL -> {
                        player.repeatMode = PlayerConstants.REPEAT_MODE_ONE
                        _controlState.value = _controlState.value.copy(repeatState = RepeatState.One)
                    }

                    else -> {
                        when (controlState.first().repeatState) {
                            RepeatState.None -> {
                                player.repeatMode = PlayerConstants.REPEAT_MODE_ALL
                                _controlState.value = _controlState.value.copy(repeatState = RepeatState.All)
                            }

                            RepeatState.One -> {
                                player.repeatMode = PlayerConstants.REPEAT_MODE_ALL
                                _controlState.value = _controlState.value.copy(repeatState = RepeatState.All)
                            }

                            RepeatState.All -> {
                                player.repeatMode = PlayerConstants.REPEAT_MODE_ONE
                                _controlState.value = _controlState.value.copy(repeatState = RepeatState.One)
                            }
                        }
                    }
                }
            }

            PlayerEvent.ToggleLike -> {
                toggleLike()
            }
        }
    }

    override fun toggleRadio() {
        coroutineScope.launch {
            val currentSong = nowPlayingState.value.songEntity ?: return@launch
            Logger.d(TAG, "toggleRadio: ${currentSong.title}")
            val radioPlaylistId = if (currentSong.videoId.startsWith("saavn:")) {
                "${JioSaavnService.SAAVN_RADIO_PREFIX}${currentSong.videoId}"
            } else {
                "RDAMVM${currentSong.videoId}"
            }
            songRepository
                .getRadioFromEndpoint(
                    YouTubeWatchEndpoint(
                        videoId = currentSong.videoId,
                        playlistId = radioPlaylistId,
                    ),
                ).collectLatest { res ->
                    val data = res.data
                    when (res) {
                        is Resource.Success if (data != null && data.first.isNotEmpty()) -> {
                            setQueueData(
                                QueueData.Data(
                                    listTracks = data.first,
                                    firstPlayedTrack = data.first.first(),
                                    playlistId = radioPlaylistId,
                                    playlistName = "\"${currentSong.title}\" Radio",
                                    playlistType = PlaylistType.RADIO,
                                    continuation = data.second,
                                ),
                            )
                            clearMediaItems()
                            currentSong.durationSeconds.let {
                                songRepository.updateDurationSeconds(it, currentSong.videoId)
                            }
                            addMediaItem(currentSong.toGenericMediaItem(), playWhenReady = true)
                            loadPlaylistOrAlbum(0)
                        }

                        else -> {
                            Logger.e(TAG, "toggleRadio: ${res.message}")
                        }
                    }
                }
        }
    }

    override fun toggleLike() {
        Logger.w(TAG, "toggleLike: ${nowPlayingState.value.mediaItem.mediaId}")
        toggleLikeJob?.cancel()
        toggleLikeJob =
            coroutineScope.launch {
                var id = (player.currentMediaItem?.mediaId ?: "")
                if (id.contains("Video")) {
                    id = id.removePrefix("Video")
                }
                songRepository.updateLikeStatus(
                    id,
                    if (!(controlState.first().isLiked)) 1 else 0,
                )
                delay(200)
            }
    }

    override fun like(liked: Boolean) {
        _controlState.value = _controlState.value.copy(isLiked = liked)
    }

    override fun resetSongAndQueue() {
        player.clearMediaItems()
        _queueData.value = QueueData()
    }

    override fun sleepStart(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerJob =
            coroutineScope.launch(Dispatchers.Main) {
                var stoppedPlayback = false
                try {
                    if (minutes == Int.MAX_VALUE) {
                        // "End of current song" mode: use sentinel -1 to indicate this special state
                        _sleepTimerState.update {
                            it.copy(isDone = false, timeRemaining = -1)
                        }
                        // Poll until player duration is available (may be -1 initially)
                        var duration = player.duration
                        while (duration <= 0L) {
                            delay(500)
                            duration = player.duration
                        }
                        val remaining = (duration - player.currentPosition).coerceAtLeast(0L)
                        // Fade over the tail of the track rather than after it, so the song is
                        // already silent by the time it ends. A track with less time left than the
                        // fade gets a shorter one instead of bleeding into whatever plays next.
                        // Fade and tail together must fit inside what is left, or the timer would
                        // run past the end of the track and pause somewhere inside the next one.
                        val fadeMs = sleepFadeDurationMs.coerceAtMost(remaining)
                        val tailMs = sleepFadeTailMs.coerceAtMost(remaining - fadeMs)
                        delay(remaining - fadeMs - tailMs)
                        fadeOutForSleep(fadeMs)
                        delay(tailMs)
                        player.pause()
                        stoppedPlayback = true
                        _sleepTimerState.update {
                            it.copy(isDone = true, timeRemaining = 0)
                        }
                    } else {
                        _sleepTimerState.update {
                            it.copy(isDone = false, timeRemaining = minutes)
                        }
                        var count = minutes
                        while (count > 0) {
                            // The fade belongs inside the final minute, so shorten that wait by its length.
                            val isFinalMinute = count == 1
                            delay(
                                if (isFinalMinute) 60 * 1000L - sleepFadeDurationMs - sleepFadeTailMs else 60 * 1000L,
                            )
                            if (isFinalMinute) {
                                fadeOutForSleep(sleepFadeDurationMs)
                                delay(sleepFadeTailMs)
                            }
                            count--
                            _sleepTimerState.update {
                                it.copy(isDone = false, timeRemaining = count)
                            }
                        }
                        player.pause()
                        stoppedPlayback = true
                        _sleepTimerState.update {
                            it.copy(isDone = true, timeRemaining = 0)
                        }
                    }
                } finally {
                    // Only the cancelled path clears the attenuation here — sleepStop(), or the
                    // scope going away mid-fade. When the timer runs to completion the adapter
                    // clears it instead, from inside the pause it queued, because pause() is
                    // asynchronous and this coroutine cannot tell when playback actually stopped.
                    // Restoring it from here would lift the volume back over the last of the audio.
                    if (!stoppedPlayback) player.sleepFadeFactor = 1f
                }
            }
    }

    /**
     * Ramps [player]'s sleep-fade attenuation down to silence over [durationMs].
     *
     * Uses the same equal-power (cosine) curve as the crossfade ramp: loudness is perceived
     * logarithmically, so a linear ramp sounds like it drops away early and then lingers near the
     * bottom. Leaves the factor at zero: the caller holds that silence for [sleepFadeTailMs] before
     * pausing, and only restores the factor afterwards.
     */
    private suspend fun fadeOutForSleep(durationMs: Long) {
        if (durationMs <= 0L) return
        // Fewer steps than the nominal 50 for a very short fade, so the ramp cannot outlast the
        // budget it was given: 50 steps at the 1ms floor would take 50ms regardless of duration.
        val steps = sleepFadeSteps.toLong().coerceAtMost(durationMs).toInt()
        val delayPerStep = (durationMs / steps).coerceAtLeast(1L)
        for (step in 1..steps) {
            val progress = step.toFloat() / steps
            player.sleepFadeFactor = cos(progress * PI / 2).toFloat()
            delay(delayPerStep)
        }
    }

    override fun sleepStop() {
        sleepTimerJob?.cancel()
        _sleepTimerState.value = SleepTimerState(false, 0)
    }

    override fun removeMediaItem(position: Int) {
        player.removeMediaItem(position)
        val temp =
            _queueData.value.data.listTracks
                .toMutableList()
        temp.removeAt(position)
        _queueData.update {
            it.copy(
                data =
                    it.data.copy(
                        listTracks = temp,
                    ),
            )
        }
        _currentSongIndex.value = player.currentMediaItemIndex
    }

    override fun addMediaItem(
        mediaItem: GenericMediaItem,
        playWhenReady: Boolean,
    ) {
        player.playWhenReady = playWhenReady
        if (!playWhenReady) {
            player.pause()
        }
        player.clearMediaItems()
        player.playWhenReady = playWhenReady
        player.setMediaItem(mediaItem)
        if (!playWhenReady) {
            player.pause()
        }
    }

    override fun clearMediaItems() {
        player.clearMediaItems()
    }

    override fun addMediaItemList(mediaItemList: List<GenericMediaItem>) {
        for (mediaItem in mediaItemList) {
            addMediaItemNotSet(mediaItem)
        }
    }

    override fun playMediaItemInMediaSource(index: Int) {
        val i = if (player.shuffleModeEnabled) player.getUnshuffledIndex(index) else index
        player.playWhenReady = true
        player.seekTo(i, 0)
    }

    override fun currentSongIndex(): Int = player.currentMediaItemIndex

    override fun currentOrderIndex(): Int =
        if (player.shuffleModeEnabled) {
            queueData.value.data.listTracks.indexOfLast {
                it.videoId == player.currentMediaItem?.mediaId
            }
        } else {
            currentSongIndex()
        }

    override suspend fun swap(
        from: Int,
        to: Int,
    ) {
        if (from < to) {
            for (i in from until to) {
                moveItemDown(i)
            }
        } else {
            for (i in from downTo to + 1) {
                moveItemUp(i)
            }
        }
    }

    override fun resetCrossfade() {
        _controlState.update {
            it.copy(
                isCrossfading = false,
            )
        }
    }

    override fun shufflePlaylist(randomTrackIndex: Int) {
        val playlistId = _queueData.value.data.playlistId ?: return
        val firstPlayedTrack = _queueData.value.data.firstPlayedTrack ?: return
        coroutineScope.launch {
            if (playlistId.startsWith(LOCAL_PLAYLIST_ID)) {
                songRepository.insertSong(firstPlayedTrack.toSongEntity()).collect {
                    Logger.w(TAG, "Inserted song: ${firstPlayedTrack.title}")
                }
                clearMediaItems()
                firstPlayedTrack.durationSeconds?.let {
                    songRepository.updateDurationSeconds(it, firstPlayedTrack.videoId)
                }
                addMediaItem(firstPlayedTrack.toGenericMediaItem(), playWhenReady = true)
                val longId = playlistId.replace(LOCAL_PLAYLIST_ID, "").toLong()
                val localPlaylist = localPlaylistRepository.getLocalPlaylist(longId).firstOrNull()?.data
                if (localPlaylist != null) {
                    Logger.w(TAG, "shufflePlaylist: Local playlist track size ${localPlaylist.tracks?.size}")
                    val trackCount = localPlaylist.tracks?.size ?: return@launch
                    val listPosition =
                        (0 until trackCount).toMutableList().apply {
                            remove(randomTrackIndex)
                        }
                    if (listPosition.isEmpty()) return@launch
                    listPosition.shuffle()
                    _queueData.update {
                        it.copy(
                            // After shuffle prefix is offset and list position
                            data =
                                it.data.copy(
                                    continuation = "SHUFFLE0_${fromListIntToString(listPosition)}",
                                ),
                        )
                    }
                    loadMore()
                }
            }
        }
    }

    override fun loadMore() {
        val now = System.currentTimeMillis()
        val isStuck = (now - lastLoadMoreTimeMs) > 4000L
        if (queueData.value.queueState == QueueData.StateSource.STATE_INITIALIZING && !isStuck) return
        lastLoadMoreTimeMs = now
        // Separate local and remote data
        // Local Add Prefix to PlaylistID to differentiate between local and remote
        // Local: LC-PlaylistID
        val playlistId = _queueData.value.data.playlistId ?: return
        Logger.w("Check loadMore", playlistId.toString())
        val continuation = _queueData.value.data.continuation
        Logger.w("Check loadMore", continuation.toString())
        if (continuation != null) {
            if (playlistId.startsWith(LOCAL_PLAYLIST_ID)) {
                coroutineScope.launch {
                    _queueData.update {
                        it.copy(
                            queueState = QueueData.StateSource.STATE_INITIALIZING,
                        )
                    }
                    val longId =
                        try {
                            playlistId.replace(LOCAL_PLAYLIST_ID, "").toLong()
                        } catch (e: NumberFormatException) {
                            return@launch
                        }
                    Logger.w("Check loadMore", longId.toString())
                    if (continuation.startsWith("SHUFFLE")) {
                        val regex = Regex("(?<=SHUFFLE)\\d+(?=_)")
                        var offset = regex.find(continuation)?.value?.toInt() ?: return@launch
                        val posString = continuation.removePrefix("SHUFFLE${offset}_")
                        val listPosition = fromStringToListInt(posString) ?: return@launch
                        val theLastLoad = 50 * (offset + 1) >= listPosition.size
                        localPlaylistRepository
                            .getPlaylistPairSongByListPosition(
                                longId,
                                listPosition.subList(50 * offset, if (theLastLoad) listPosition.size else 50 * (offset + 1)),
                            ).firstOrNull()
                            ?.let { pair ->
                                Logger.w("Check loadMore response", pair.size.toString())
                                songRepository.getSongsByListVideoId(pair.map { it.songId }).firstOrNull()?.let { songs ->
                                    if (songs.isNotEmpty()) {
                                        delay(300)
                                        loadMoreCatalog(songs.toArrayListTrack())
                                        offset++
                                        _queueData.update {
                                            it.copy(
                                                data =
                                                    it.data.copy(
                                                        continuation =
                                                            if (!theLastLoad) {
                                                                "SHUFFLE${offset}_$posString"
                                                            } else {
                                                                null
                                                            },
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                    } else if (
                        continuation.startsWith(ASC) ||
                        continuation.startsWith(DESC) ||
                        continuation.startsWith(CUSTOM_ORDER) ||
                        continuation.startsWith(TITLE)
                    ) {
                        val filter =
                            if (continuation.startsWith(ASC)) {
                                FilterState.OlderFirst
                            } else if (continuation.startsWith(DESC)) {
                                FilterState.NewerFirst
                            } else if (continuation.startsWith(CUSTOM_ORDER)) {
                                FilterState.CustomOrder
                            } else {
                                FilterState.Title
                            }
                        val converters = Converters()

                        when (filter) {
                            FilterState.NewerFirst, FilterState.OlderFirst -> {
                                val localDateTime =
                                    try {
                                        val timestampString =
                                            if (filter == FilterState.OlderFirst) {
                                                continuation.removePrefix(ASC)
                                            } else {
                                                continuation.removePrefix(DESC)
                                            }
                                        val timestamp = timestampString.toLong()
                                        converters.fromTimestamp(timestamp)
                                            ?: return@launch
                                    } catch (e: Exception) {
                                        Logger.e(TAG, "loadMore: Failed to parse timestamp", e)
                                        return@launch
                                    }
                                localPlaylistRepository
                                    .getPlaylistPairSongByTime(
                                        longId,
                                        filter,
                                        localDateTime,
                                    ).firstOrNull()
                                    ?.let { pair ->
                                        Logger.w("Check loadMore response", pair.size.toString())
                                        songRepository.getSongsByListVideoId(pair.map { it.songId }).firstOrNull().orEmpty().let { songs ->
                                            if (songs.isNotEmpty()) {
                                                delay(300)
                                                loadMoreCatalog(songs.toArrayListTrack())
                                                _queueData.update {
                                                    it.copy(
                                                        data =
                                                            it.data.copy(
                                                                continuation =
                                                                    if (filter ==
                                                                        FilterState.OlderFirst
                                                                    ) {
                                                                        ASC +
                                                                            pair.lastOrNull()?.inPlaylist?.let { inPlaylist ->
                                                                                converters.dateToTimestamp(inPlaylist)
                                                                            }
                                                                    } else {
                                                                        DESC +
                                                                            pair.lastOrNull()?.inPlaylist?.let { inPlaylist ->
                                                                                converters.dateToTimestamp(inPlaylist)
                                                                            }
                                                                    },
                                                            ),
                                                    )
                                                }
                                            } else {
                                                _queueData.update {
                                                    it.copy(
                                                        queueState = QueueData.StateSource.STATE_INITIALIZED,
                                                    )
                                                }
                                                reorderShuffledQueue(player.getCurrentMediaTimeLine())
                                            }
                                        }
                                    }
                            }

                            FilterState.Title, FilterState.CustomOrder -> {
                                val offset =
                                    if (filter == FilterState.CustomOrder) {
                                        continuation.removePrefix(CUSTOM_ORDER).toInt()
                                    } else {
                                        continuation.removePrefix(TITLE).toInt()
                                    }
                                localPlaylistRepository
                                    .getPlaylistPairSongByOffset(
                                        longId,
                                        offset,
                                        filter,
                                    ).firstOrNull()
                                    ?.let { pair ->
                                        Logger.w("Check loadMore response", pair.size.toString())
                                        songRepository.getSongsByListVideoId(pair.map { it.songId }).firstOrNull().orEmpty().let { songs ->
                                            if (songs.isNotEmpty()) {
                                                delay(300)
                                                loadMoreCatalog(songs.toArrayListTrack())
                                                _queueData.update {
                                                    it.copy(
                                                        data =
                                                            it.data.copy(
                                                                continuation =
                                                                    if (filter ==
                                                                        FilterState.CustomOrder
                                                                    ) {
                                                                        CUSTOM_ORDER + (offset + 1)
                                                                    } else {
                                                                        TITLE + (offset + 1).toString()
                                                                    },
                                                            ),
                                                    )
                                                }
                                            } else {
                                                _queueData.update {
                                                    it.copy(
                                                        queueState = QueueData.StateSource.STATE_INITIALIZED,
                                                    )
                                                }
                                                reorderShuffledQueue(player.getCurrentMediaTimeLine())
                                            }
                                        }
                                    }
                            }
                        }
                    }
                }
            } else {
                coroutineScope.launch {
                    _queueData.update {
                        it.copy(
                            queueState = QueueData.StateSource.STATE_INITIALIZING,
                        )
                    }
                    Logger.w(TAG, "Check loadMore continuation $continuation")
                    songRepository
                        .getContinueTrack(playlistId, continuation)
                        .firstOrNull()
                        .let { response ->
                            val list = response?.first
                            if (!list.isNullOrEmpty()) {
                                Logger.w(TAG, "Check loadMore response $response")
                                _queueData.update {
                                    it.copy(
                                        data =
                                            it.data.copy(
                                                continuation = response.second,
                                            ),
                                    )
                                }
                                loadMoreCatalog(list)
                            } else {
                                if (isEndlessQueueCached || queueData.value.isRadio()) {
                                    fetchNextEndlessQueueBatch()
                                } else {
                                    _queueData.update {
                                        it.copy(
                                            data =
                                                it.data.copy(
                                                    continuation = null,
                                                ),
                                            queueState = QueueData.StateSource.STATE_INITIALIZED,
                                        )
                                    }
                                }
                            }
                        }
                }
            }
        } else {
            if (isEndlessQueueCached || queueData.value.isRadio()) {
                fetchNextEndlessQueueBatch()
            }
        }
    }

    private fun fetchNextEndlessQueueBatch() {
        val tracks = queueData.value.data.listTracks
        if (tracks.isEmpty()) return
        val currentIdx = player.currentMediaItemIndex.coerceIn(0, tracks.size - 1)
        val dominantLang = TrackLanguageFilter.getDominantLanguage(tracks)
        val matchingTracks = if (dominantLang != TrackLanguageFilter.LANG_UNKNOWN && dominantLang != TrackLanguageFilter.LANG_ENGLISH) {
            tracks.filter { TrackLanguageFilter.detectLanguage(it) == dominantLang }
        } else {
            tracks
        }
        val pool = if (matchingTracks.isNotEmpty()) matchingTracks else tracks
        val windowTracks = pool.filterIndexed { index, _ -> index >= currentIdx }
        val seedTrack = windowTracks.firstOrNull { it.videoId !in usedRadioSeedVideoIds }
            ?: pool.firstOrNull { it.videoId !in usedRadioSeedVideoIds }
            ?: tracks.getOrNull(currentIdx)
            ?: tracks.lastOrNull()
            ?: return

        usedRadioSeedVideoIds.add(seedTrack.videoId)
        val radioId = if (seedTrack.videoId.startsWith("saavn:")) {
            "${JioSaavnService.SAAVN_RADIO_PREFIX}${seedTrack.videoId}"
        } else {
            "RDAMVM${seedTrack.videoId}"
        }
        _queueData.update {
            it.copy(
                queueState = QueueData.StateSource.STATE_INITIALIZING,
                data = it.data.copy(playlistId = radioId),
            )
        }
        reorderShuffledQueue(player.getCurrentMediaTimeLine())
        Logger.d(TAG, "fetchNextEndlessQueueBatch: seeding from ${seedTrack.title} (${seedTrack.videoId})")
        getRelated(seedTrack.videoId)
    }

    override fun getRelated(videoId: String) {
        coroutineScope.launch {
            songRepository.getRelatedData(videoId).collect { response ->
                when (response) {
                    is Resource.Success -> {
                        val discoveryTracks = response.data?.first ?: emptyList()
                        val nextContinuation = response.data?.second

                        val currentIdx = player.currentMediaItemIndex
                        val refTracks = queueData.value.data.listTracks.let { list ->
                            val start = (currentIdx - 2).coerceAtLeast(0)
                            val end = (currentIdx + 3).coerceAtMost(list.size)
                            if (start < end) list.subList(start, end) else list
                        }

                        val currentQueueIds = queueData.value.data.listTracks.map { it.videoId }.toSet()
                        // 1. Must not already be in current queue
                        val unqueuedTracks = discoveryTracks.filter { it.videoId !in currentQueueIds }
                        // 2. Must not be in sessionSeenVideoIds (never repeat played/skipped songs)
                        val unseenTracks = unqueuedTracks.filter { it.videoId !in sessionSeenVideoIds }
                        val pool =
                            when {
                                unseenTracks.isNotEmpty() -> unseenTracks
                                dontRepeatSessionCached -> emptyList()
                                else -> unqueuedTracks
                            }

                        // 3. Must strictly match the same language as current playing context
                        val languageMatched = pool.filter { TrackLanguageFilter.isCompatibleLanguage(it, refTracks) }
                        val tracksToAdd = languageMatched

                        if (tracksToAdd.isNotEmpty()) {
                            endlessBatchRetryCount = 0
                            tracksToAdd.forEach { sessionSeenVideoIds.add(it.videoId) }
                            _queueData.update {
                                it.copy(
                                    data = it.data.copy(
                                        continuation = nextContinuation,
                                    ),
                                )
                            }
                            loadMoreCatalog(ArrayList(tracksToAdd))
                        } else {
                            endlessBatchRetryCount++
                            _queueData.update {
                                it.copy(
                                    data = it.data.copy(
                                        continuation = nextContinuation,
                                    ),
                                    queueState = QueueData.StateSource.STATE_INITIALIZED,
                                )
                            }
                            if (endlessBatchRetryCount <= 3 && (isEndlessQueueCached || queueData.value.isRadio())) {
                                delay(150)
                                fetchNextEndlessQueueBatch()
                            } else {
                                endlessBatchRetryCount = 0
                            }
                        }
                    }

                    is Resource.Error -> {
                        Logger.d("Check Related", "getRelated: ${response.message}")
                        _queueData.update {
                            it.copy(
                                queueState = QueueData.StateSource.STATE_INITIALIZED,
                                data =
                                    it.data.copy(
                                        continuation = null,
                                    ),
                            )
                        }
                        reorderShuffledQueue(player.getCurrentMediaTimeLine())
                    }
                }
            }
        }
    }

    override fun setQueueData(queueData: QueueData.Data) {
        _queueData.update {
            it.copy(
                data = queueData,
            )
        }
        queueData.listTracks.forEach { sessionSeenVideoIds.add(it.videoId) }
        // Snapshot which tracks came from the album, for the crossfade rule. Taken at load time
        // because endless queue appends to this same queue afterwards, and those additions are not
        // album tracks — that boundary is exactly where crossfade should resume.
        player.albumTrackIds =
            if (queueData.playlistType == PlaylistType.ALBUM) {
                queueData.listTracks.map { it.videoId }.toSet()
            } else {
                emptySet()
            }
        Logger.w(TAG, "setQueueData: $queueData")
    }

    override fun getCurrentMediaItem(): GenericMediaItem? = player.currentMediaItem

    override suspend fun moveItemUp(position: Int) {
        moveMediaItem(position, position - 1)
        queueData.value.data.listTracks.toMutableList().let { list ->
            val temp = list[position]
            list[position] = list[position - 1]
            list[position - 1] = temp
            _queueData.update {
                it.copy(
                    data = it.data.copy(listTracks = list),
                )
            }
        }
        _currentSongIndex.value = player.currentMediaItemIndex
    }

    override suspend fun moveItemDown(position: Int) {
        moveMediaItem(position, position + 1)
        queueData.value.data.listTracks.toMutableList().let { list ->
            val temp = list[position]
            list[position] = list[position + 1]
            list[position + 1] = temp
            _queueData.update {
                it.copy(
                    data = it.data.copy(listTracks = list),
                )
            }
        }
        _currentSongIndex.value = player.currentMediaItemIndex
    }

    override fun addFirstMediaItemToIndex(
        mediaItem: GenericMediaItem?,
        index: Int,
    ) {
        if (mediaItem != null) {
            Logger.d("MusicSource", "addFirstMediaItem: ${mediaItem.mediaId}")
            moveMediaItem(0, index)
        }
    }

    override fun reset() {
        _queueData.value = QueueData()
        usedRadioSeedVideoIds.clear()
        endlessBatchRetryCount = 0
    }

    override suspend fun load(
        downloaded: Int,
        index: Int?,
    ) {
        updateCatalog(downloaded, index).let {
            if (index != 0 && index != null) {
                moveMediaItem(0, index)
            }
            updateNextPreviousTrackAvailability()
            _queueData.update {
                it.copy(
                    queueState = QueueData.StateSource.STATE_INITIALIZED,
                )
            }
            reorderShuffledQueue(player.getCurrentMediaTimeLine())
        }
    }

    override suspend fun loadMoreCatalog(
        listTrack: ArrayList<Track>,
        isAddToQueue: Boolean,
    ) {
        val currentVideoIds = _queueData.value.data.listTracks.map { it.videoId }.toSet()
        val uniqueList = if (!isAddToQueue) listTrack.filter { it.videoId !in currentVideoIds } else listTrack
        if (uniqueList.isEmpty() && listTrack.isNotEmpty() && !isAddToQueue) {
            _queueData.update {
                it.copy(
                    queueState = QueueData.StateSource.STATE_INITIALIZED,
                )
            }
            if (isEndlessQueueCached) {
                fetchNextEndlessQueueBatch()
            }
            return
        }
        val tracksToAdd = if (!isAddToQueue) ArrayList(uniqueList) else listTrack
        tracksToAdd.forEach { sessionSeenVideoIds.add(it.videoId) }

        Logger.d("Queue", tracksToAdd.map { it.title }.toString())
        _queueData.update {
            it.copy(
                queueState = QueueData.StateSource.STATE_INITIALIZING,
            )
        }
        val catalogMetadata: ArrayList<Track> = arrayListOf()
        for (i in 0 until tracksToAdd.size) {
            val track = tracksToAdd[i]
            var thumbUrl =
                track.thumbnails?.lastOrNull()?.url
                    ?: "http://i.ytimg.com/vi/${track.videoId}/maxresdefault.jpg"
            if (thumbUrl.contains("w120")) {
                thumbUrl = Regex("([wh])120").replace(thumbUrl, "$1544")
            }
            val artistName: String = track.artists.toListName().connectArtists()
            val isSong =
                (
                    track.thumbnails?.lastOrNull()?.height != 0 &&
                        track.thumbnails?.lastOrNull()?.height == track.thumbnails?.lastOrNull()?.width &&
                        track.thumbnails?.lastOrNull()?.height != null
                ) &&
                    (
                        !thumbUrl
                            .contains("hq720") &&
                            !thumbUrl
                                .contains("maxresdefault") &&
                            !thumbUrl.contains("sddefault")
                    )
            if (track.artists.isNullOrEmpty()) {
                songRepository
                    .getSongInfo(track.videoId)
                    .firstOrNull()
                    .let { songInfo ->
                        if (songInfo != null) {
                            catalogMetadata.add(
                                track.copy(
                                    artists =
                                        listOf(
                                            Artist(
                                                songInfo.authorId,
                                                songInfo.author ?: "",
                                            ),
                                        ),
                                ),
                            )
                            addMediaItemNotSet(
                                GenericMediaItem(
                                    mediaId = track.videoId,
                                    uri = track.videoId,
                                    metadata =
                                        GenericMediaMetadata(
                                            title = track.title,
                                            artist = songInfo.author ?: "",
                                            albumTitle = track.album?.name,
                                            artworkUri = thumbUrl,
                                            description = if (isSong) MERGING_DATA_TYPE.SONG else MERGING_DATA_TYPE.VIDEO,
                                        ),
                                    customCacheKey = track.videoId,
                                ),
                            )
                        } else {
                            val mediaItem =
                                GenericMediaItem(
                                    mediaId = track.videoId,
                                    uri = track.videoId,
                                    metadata =
                                        GenericMediaMetadata(
                                            title = track.title,
                                            artist = "Various Artists",
                                            albumTitle = track.album?.name,
                                            artworkUri = thumbUrl,
                                            description = if (isSong) MERGING_DATA_TYPE.SONG else MERGING_DATA_TYPE.VIDEO,
                                        ),
                                    customCacheKey = track.videoId,
                                )
                            addMediaItemNotSet(mediaItem)
                            catalogMetadata.add(
                                track.copy(
                                    artists = listOf(Artist("", "Various Artists")),
                                ),
                            )
                        }
                    }
            } else {
                addMediaItemNotSet(
                    GenericMediaItem(
                        mediaId = track.videoId,
                        uri = track.videoId,
                        metadata =
                            GenericMediaMetadata(
                                title = track.title,
                                artist = artistName,
                                albumTitle = track.album?.name,
                                artworkUri = thumbUrl,
                                description = if (isSong) MERGING_DATA_TYPE.SONG else MERGING_DATA_TYPE.VIDEO,
                            ),
                        customCacheKey = track.videoId,
                    ),
                )
                catalogMetadata.add(track)
            }
            Logger.d(
                "MusicSource",
                "updateCatalog: ${track.title}, ${catalogMetadata.size}",
            )
            Logger.d("MusicSource", "updateCatalog: ${track.title}")
        }
        // Intent, not observed: isPlaying is also false while paused OR while the next track
        // is still preparing, so reading it here let a background queue append strip a live
        // play-intent mid-load and the incoming track came up silent.
        if (!player.playWhenReady && isAddToQueue) {
            player.playWhenReady = false
        }
        _queueData.update {
            it
                .copy(
                    queueState = QueueData.StateSource.STATE_INITIALIZED,
                ).addTrackList(catalogMetadata)
        }
        reorderShuffledQueue(player.getCurrentMediaTimeLine())
    }

    override suspend fun updateCatalog(
        downloaded: Int,
        index: Int?,
    ): Boolean {
        _queueData.update {
            it.copy(
                queueState = QueueData.StateSource.STATE_INITIALIZING,
            )
        }
        val tempQueue: ArrayList<Track> = arrayListOf()
        tempQueue.addAll(queueData.value.data.listTracks)
        val chunkedList = tempQueue.chunked(100)
        // Reset queue
        _queueData.update {
            it.copy(
                data =
                    it.data.copy(
                        listTracks = arrayListOf(),
                    ),
            )
        }
        val current = if (index != null) tempQueue.getOrNull(index) else null
        chunkedList.forEach { list ->
            val catalogMetadata: ArrayList<Track> = arrayListOf()
            Logger.w("SimpleMediaServiceHandler", "Catalog size: ${tempQueue.size}")
            Logger.w("SimpleMediaServiceHandler", "Skip index: $index")
            for (i in list.indices) {
                val track = list[i]
                if (track == current) continue
                var thumbUrl =
                    track.thumbnails?.lastOrNull()?.url
                        ?: "http://i.ytimg.com/vi/${track.videoId}/maxresdefault.jpg"
                thumbUrl = Regex("=w\\d+-h\\d+").replace(thumbUrl, "=w544-h544")
                val isSong =
                    (
                        track.thumbnails?.lastOrNull()?.height != 0 &&
                            track.thumbnails?.lastOrNull()?.height == track.thumbnails?.lastOrNull()?.width &&
                            track.thumbnails?.lastOrNull()?.height != null
                    ) &&
                        (
                            !thumbUrl
                                .contains("hq720") &&
                                !thumbUrl
                                    .contains("maxresdefault") &&
                                !thumbUrl.contains("sddefault")
                        )
                val resolvedArtists = if (track.artists.isNullOrEmpty()) {
                    listOf(Artist("", "Various Artists"))
                } else {
                    track.artists
                }
                val artistName: String = resolvedArtists.toListName().connectArtists()
                val mediaItem =
                    GenericMediaItem(
                        mediaId = track.videoId,
                        uri = track.videoId,
                        metadata =
                            GenericMediaMetadata(
                                title = track.title,
                                artist = artistName,
                                albumTitle = track.album?.name,
                                artworkUri = thumbUrl,
                                description = if (isSong) MERGING_DATA_TYPE.SONG else MERGING_DATA_TYPE.VIDEO,
                            ),
                        customCacheKey = track.videoId,
                    )
                addMediaItemNotSet(mediaItem)
                catalogMetadata.add(track.copy(artists = resolvedArtists))
                Logger.d("MusicSource", "updateCatalog: ${track.title}, ${catalogMetadata.size}")
            }
            _queueData.update {
                it.addTrackList(catalogMetadata)
            }
        }
        if (current != null && index != null) {
            _queueData.update {
                it.addToIndex(current, index)
            }
        }
        Logger.w("SimpleMediaServiceHandler", "current queue: ${player.mediaItemCount}")
        return true
    }

    override fun addQueueToPlayer() {
        loadJob?.cancel()
        loadJob =
            coroutineScope.launch {
                load()
            }
    }

    override fun loadPlaylistOrAlbum(index: Int?) {
        loadJob?.cancel()
        loadJob =
            coroutineScope.launch {
                load(index = index)
            }
    }

    override fun setCurrentSongIndex(index: Int) {
        _currentSongIndex.value = index
    }

    override suspend fun playNext(track: Track) {
        _queueData.update {
            it.copy(
                queueState = QueueData.StateSource.STATE_INITIALIZING,
            )
        }
        val catalogMetadata: ArrayList<Track> =
            queueData.value.data.listTracks
                .toCollection(arrayListOf())
        var thumbUrl =
            track.thumbnails?.lastOrNull()?.url
                ?: "http://i.ytimg.com/vi/${track.videoId}/maxresdefault.jpg"
        thumbUrl = Regex("=w\\d+-h\\d+").replace(thumbUrl, "=w544-h544")
        val artistName: String = track.artists.toListName().connectArtists()
        val isSong =
            (
                track.thumbnails?.lastOrNull()?.height != 0 &&
                    track.thumbnails?.lastOrNull()?.height == track.thumbnails?.lastOrNull()?.width &&
                    track.thumbnails?.lastOrNull()?.height != null
            ) &&
                (
                    !thumbUrl
                        .contains("hq720") &&
                        !thumbUrl
                            .contains("maxresdefault") &&
                        !thumbUrl.contains("sddefault")
                )
        if ((player.currentMediaItemIndex + 1 in 0..queueData.value.data.listTracks.size)) {
            if (track.artists.isNullOrEmpty()) {
                songRepository.getSongInfo(track.videoId).cancellable().firstOrNull().let { songInfo ->
                    if (songInfo != null) {
                        catalogMetadata.add(
                            player.currentMediaItemIndex + 1,
                            track.copy(
                                artists =
                                    listOf(
                                        Artist(
                                            songInfo.authorId,
                                            songInfo.author ?: "",
                                        ),
                                    ),
                            ),
                        )
                        addMediaItemNotSet(
                            GenericMediaItem(
                                mediaId = track.videoId,
                                uri = track.videoId,
                                metadata =
                                    GenericMediaMetadata(
                                        title = track.title,
                                        artist = songInfo.author ?: "",
                                        albumTitle = track.album?.name,
                                        artworkUri = thumbUrl,
                                        description = if (isSong) MERGING_DATA_TYPE.SONG else MERGING_DATA_TYPE.VIDEO,
                                    ),
                                customCacheKey = track.videoId,
                            ),
                            player.currentMediaItemIndex + 1,
                        )
                    } else {
                        val mediaItem =
                            GenericMediaItem(
                                mediaId = track.videoId,
                                uri = track.videoId,
                                metadata =
                                    GenericMediaMetadata(
                                        title = track.title,
                                        artist = "Various Artists",
                                        albumTitle = track.album?.name,
                                        artworkUri = thumbUrl,
                                        description = if (isSong) MERGING_DATA_TYPE.SONG else MERGING_DATA_TYPE.VIDEO,
                                    ),
                                customCacheKey = track.videoId,
                            )
                        addMediaItemNotSet(mediaItem, player.currentMediaItemIndex + 1)
                        catalogMetadata.add(
                            player.currentMediaItemIndex + 1,
                            track.copy(
                                artists = listOf(Artist("", "Various Artists")),
                            ),
                        )
                    }
                }
            } else {
                addMediaItemNotSet(
                    GenericMediaItem(
                        mediaId = track.videoId,
                        uri = track.videoId,
                        metadata =
                            GenericMediaMetadata(
                                title = track.title,
                                artist = artistName,
                                albumTitle = track.album?.name,
                                artworkUri = thumbUrl,
                                description = if (isSong) MERGING_DATA_TYPE.SONG else MERGING_DATA_TYPE.VIDEO,
                            ),
                        customCacheKey = track.videoId,
                    ),
                    player.currentMediaItemIndex + 1,
                )
                catalogMetadata.add(player.currentMediaItemIndex + 1, track)
            }
            Logger.d(
                "MusicSource",
                "updateCatalog: ${track.title}, ${catalogMetadata.size}",
            )
            Logger.d("MusicSource", "updateCatalog: ${track.title}")
        }
        _queueData.update {
            it
                .copy(
                    data =
                        it.data.copy(
                            listTracks = catalogMetadata,
                        ),
                    queueState = QueueData.StateSource.STATE_INITIALIZED,
                )
        }
        reorderShuffledQueue(player.getCurrentMediaTimeLine())
    }

    override suspend fun <T> loadMediaItem(
        anyTrack: T,
        type: String,
        index: Int?,
    ) {
        val track =
            when (anyTrack) {
                is Track -> anyTrack
                is SongEntity -> anyTrack.toTrack()
                else -> return
            }
        if (track.isExplicit && !isExplicitContentEnabledCached) {
            showToast(ToastType.ExplicitContent)
            return
        }
        if (track.videoId.startsWith("sp_track:")) {
            SpotifyTrackCache.putAll(listOf(track))
        }
        coroutineScope.launch(Dispatchers.IO) {
            songRepository.insertSong(track.toSongEntity()).firstOrNull()?.let {
                Logger.d(TAG, "Inserted song: ${track.title}")
            }
            track.durationSeconds?.let {
                songRepository.updateDurationSeconds(it, track.videoId)
            }
        }
        clearMediaItems()
        addMediaItem(track.toGenericMediaItem(), playWhenReady = type != RECOVER_TRACK_QUEUE)
        when (type) {
            SONG_CLICK, VIDEO_CLICK, SHARE -> {
                getRelated(track.videoId)
            }

            PLAYLIST_CLICK, ALBUM_CLICK, RADIO_CLICK -> {
                loadPlaylistOrAlbum(index)
            }
        }
    }

    override fun getPlayerDuration(): Long = player.duration

    override fun getProgress(): Long = player.currentPosition

    override fun mayBeSaveRecentSong(runBlocking: Boolean) {
        val unit =
            suspend {
                // Skip while the playing song is unknown or the queue is mid-rebuild:
                // updateCatalog clears listTracks and re-inserts the current track only at
                // the end, so saving in that window persists a queue missing the current
                // track (plus a blank media id), which desyncs the next restore.
                val videoId = nowPlayingState.value.songEntity?.videoId
                if (videoId != null && queueData.value.queueState == QueueData.StateSource.STATE_INITIALIZED) {
                    val pos = player.contentPosition
                    val plName = queueData.value.data.playlistName ?: ""
                    dataStoreManager.saveRecentSong(
                        videoId,
                        pos,
                    )
                    dataStoreManager.setPlaylistFromSaved(plName)
                    Logger.d(
                        "Check saved",
                        player.currentMediaItem
                            ?.metadata
                            ?.title
                            .toString(),
                    )
                    val temp: ArrayList<Track> = ArrayList()
                    temp.clear()
                    temp.addAll(_queueData.value.data.listTracks)
                    Logger.w("Check recover queue", temp.toString())
                    songRepository.recoverQueue(temp)
                }
            }
        if (runBlocking) {
            runBlocking { unit() }
        } else {
            coroutineScope.launch { unit() }
        }
    }

    /**
     * Lightweight periodic persistence of just the playback position (#2152).
     * Unlike [mayBeSaveRecentSong] this does NOT rewrite the whole saved queue, so it is
     * cheap enough to call every few seconds while a track plays uninterrupted. The saved
     * media id + position are what [mayBeRestoreQueue] reads to resume on next launch.
     */
    private fun mayBeSaveRecentPosition() {
        coroutineScope.launch {
            val videoId = nowPlayingState.value.songEntity?.videoId ?: return@launch
            val pos = player.contentPosition
            val plName = queueData.value.data.playlistName ?: ""
            dataStoreManager.saveRecentSong(videoId, pos)
        }
    }

    override fun mayBeNormalizeVolume() {
//        runBlocking {
//            normalizeVolume = dataStoreManager.normalizeVolume.first() == TRUE
//        }
//        if (!normalizeVolume) {
//            // TODO: loudness enhancer
//            volumeNormalizationJob?.cancel()
//            player.volume = 1f
//            return
//        }
//
//        if (loudnessEnhancer == null && player.audioSessionId != PlayerConstants.AUDIO_SESSION_ID_UNSET) {
//            try {
//                loudnessEnhancer = LoudnessEnhancer(player.audioSessionId)
//            } catch (e: Exception) {
//                Logger.e(TAG, "mayBeNormalizeVolume: ${e.message}")
//                e.printStackTrace()
//            }
//        }

//        player.currentMediaItem?.mediaId?.let { songId ->
//            val videoId =
//                if (songId.contains("Video")) {
//                    songId.removePrefix("Video")
//                } else {
//                    songId
//                }
//            volumeNormalizationJob?.cancel()
//            volumeNormalizationJob =
//                coroutineScope.launch(Dispatchers.Main) {
//                    fun Float?.toMb() = ((this ?: 0f) * 100).toInt()
//                    streamRepository
//                        .getFormatFlow(videoId)
//                        .cancellable()
//                        .distinctUntilChanged()
//                        .collectLatest { format ->
//                            if (format != null) {
//                                val loudnessMb =
//                                    format.loudnessDb.toMb().let {
//                                        if (it !in -2000..2000) {
//                                            0
//                                        } else {
//                                            it
//                                        }
//                                    }
//                                Logger.d(TAG, "Loudness: ${format.loudnessDb} db, $loudnessMb")
//                                try {
//                                    loudnessEnhancer?.setTargetGain(0f.toMb() - loudnessMb)
//                                    loudnessEnhancer?.enabled = true
//                                    Logger.w(
//                                        TAG,
//                                        "mayBeNormalizeVolume: ${loudnessEnhancer?.targetGain}",
//                                    )
//                                } catch (e: Exception) {
//                                    Logger.e(TAG, "mayBeNormalizeVolume: ${e.message}")
//                                    e.printStackTrace()
//                                }
//                                try {
//                                    secondLoudnessEnhancer?.setTargetGain(0f.toMb() - loudnessMb)
//                                    secondLoudnessEnhancer?.enabled = true
//                                    Logger.w(
//                                        TAG,
//                                        "mayBeNormalizeVolume: ${secondLoudnessEnhancer?.targetGain}",
//                                    )
//                                } catch (e: Exception) {
//                                    Logger.e(TAG, "mayBeNormalizeVolume: ${e.message}")
//                                    e.printStackTrace()
//                                }
//                            }
//                        }
//                }
//        }
    }

    override fun mayBeSavePlaybackState() {
        coroutineScope.launch {
            if (dataStoreManager.saveStateOfPlayback.first() == TRUE) {
                dataStoreManager.recoverShuffleAndRepeatKey(
                    player.shuffleModeEnabled,
                    player.repeatMode,
                )
            }
        }
    }

    override fun mayBeRestoreQueue() {
        coroutineScope.launch {
            // Let the first Desktop UI frame render before initializing libmpv & restoring queue
            delay(350L)
            restoreSavedQueue(playWhenReady = false)
        }
    }

    override suspend fun restoreQueueAndPlay(): Boolean = restoreSavedQueue(playWhenReady = true)

    /**
     * Loads the persisted queue back into the player.
     *
     * [playWhenReady] separates startup restore (prime the player only) from playback
     * resumption - a `play` from MPRIS, SMTC or NowPlayingCenter while nothing is loaded -
     * which has to end up playing. Serialized so the two callers cannot load the queue twice;
     * see the Android handler for why resumption starts the track before the queue behind it.
     */
    private suspend fun restoreSavedQueue(playWhenReady: Boolean): Boolean =
        restoreQueueMutex.withLock {
            if (!playWhenReady) {
                val restorePref = dataStoreManager.getString(DataStoreManager.RESTORE_QUEUE_ON_STARTUP).firstOrNull()
                if (restorePref == "false") {
                    return@withLock false
                }
                player.playWhenReady = false
                player.pause()
            }
            if (player.mediaItemCount > 0) {
                // Already restored, or the app was running all along.
                if (playWhenReady) player.play()
                return@withLock true
            }
            val currentPlayingTrack =
                songRepository
                    .getSongById(dataStoreManager.recentMediaId.first())
                    .firstOrNull()
                    ?.toTrack() ?: return@withLock false
            // Snapshot the position before touching the player: loading the queue fires
            // onMediaItemTransition -> mayBeSaveRecentSong, which rewrites the stored
            // position before the seek below would otherwise read it.
            val savedPosition = dataStoreManager.recentPosition.first().toLongOrNull() ?: 0L
            val savedTracks =
                songRepository
                    .getSavedQueue()
                    .firstOrNull()
                    ?.firstOrNull()
                    ?.listTrack
                    .orEmpty()
            // The saved queue may not contain the saved track (e.g. persisted while the
            // queue was being rebuilt). Put the track at the front then: updateCatalog
            // skips listTracks[index] as "already in the player", so index must point at
            // the playing track or the UI queue and the player playlist end up shifted
            // against each other.
            var index = savedTracks.indexOfFirst { it.videoId == currentPlayingTrack.videoId }
            val listTracks =
                if (index == -1) {
                    index = 0
                    (listOf(currentPlayingTrack) + savedTracks).toCollection(arrayListOf())
                } else {
                    savedTracks.toCollection(arrayListOf())
                }
            setQueueData(
                QueueData.Data(
                    listTracks = listTracks,
                    firstPlayedTrack = currentPlayingTrack,
                    playlistId = LOCAL_PLAYLIST_ID_SAVED_QUEUE,
                    playlistName = dataStoreManager.playlistFromSaved.first(),
                    playlistType = PlaylistType.PLAYLIST,
                    continuation = null,
                ),
            )
            // playWhenReady is the whole difference: the track starts loading (and so reaches
            // BUFFERING) right here, before the queue behind it, and the seek below then lands
            // it on the saved index and position.
            addMediaItem(currentPlayingTrack.toGenericMediaItem(), playWhenReady = playWhenReady)
            loadPlaylistOrAlbum(index = index)
            loadJob?.join()
            resetCrossfade()
            player.seekTo(index, savedPosition)
            if (!playWhenReady) {
                val restorePref = dataStoreManager.getString(DataStoreManager.RESTORE_QUEUE_ON_STARTUP).firstOrNull()
                if (restorePref == "false") {
                    return@withLock false
                }
                player.playWhenReady = false
                player.pause()
            }
            // Announce the restored position once. Nothing plays after a restore
            // (playWhenReady = false above), and startProgressUpdate only runs while
            // isPlaying — so no state is ever published and the UI sits at 0:00 on a
            // queue the user left half-finished, until they press play.
            _simpleMediaState.value = SimpleMediaState.Progress(savedPosition)
            true
        }

    private fun startListeningHealthTracking() {
        coroutineScope.launch(Dispatchers.IO) {
            var pausedSeconds = 0
            while (isActive) {
                delay(5000L)
                val isPlaying = player.isPlaying
                if (isPlaying) {
                    pausedSeconds = 0
                    continuousPlaybackSeconds += 5
                    val sessionMins = continuousPlaybackSeconds / 60

                    val doseStatus = when {
                        sessionMins > 90 -> HearingSafetyStatus.CAUTION
                        sessionMins > 45 -> HearingSafetyStatus.MODERATE
                        else -> HearingSafetyStatus.SAFE
                    }

                    val actualVolumeRatio = player.volume.coerceIn(0f, 1f)
                    val saferVolEnabled = runCatching { dataStoreManager.saferVolumeLimitEnabled.firstOrNull() }.getOrNull() ?: false
                    saferVolumeLimitCached = saferVolEnabled
                    if (saferVolEnabled && actualVolumeRatio > 0.76f) {
                        withContext(Dispatchers.Main) {
                            player.volume = 0.75f
                            runCatching { showToast(ToastType.SaferVolumeLimitActive) }
                        }
                    }

                    _listeningHealthState.update {
                        it.copy(
                            sessionMinutes = sessionMins,
                            todayMinutes = it.todayMinutes + (if (continuousPlaybackSeconds % 60 == 0) 1 else 0),
                            isHeadphonesActive = true,
                            currentVolumeRatio = if (saferVolEnabled) minOf(actualVolumeRatio, 0.75f) else actualVolumeRatio,
                            hearingSafetyStatus = doseStatus,
                        )
                    }

                    val reminderInterval = runCatching { dataStoreManager.breakReminderMinutes.firstOrNull() }.getOrNull() ?: 60
                    val healthEnabled = runCatching { dataStoreManager.listeningHealthEnabled.firstOrNull() }.getOrNull() ?: true
                    if (healthEnabled && reminderInterval > 0) {
                        if (sessionMins >= reminderInterval && sessionMins > lastReminderSentAtMinute) {
                            lastReminderSentAtMinute = sessionMins
                            withContext(Dispatchers.Main) {
                                runCatching { showToast(ToastType.HearingHealthBreak(sessionMins)) }
                            }
                        }
                    }
                } else {
                    pausedSeconds += 5
                    if (pausedSeconds >= 300) {
                        continuousPlaybackSeconds = 0
                        lastReminderSentAtMinute = 0
                        _listeningHealthState.update { it.copy(sessionMinutes = 0, hearingSafetyStatus = HearingSafetyStatus.SAFE) }
                    }
                }
            }
        }
    }

    override fun shouldReleaseOnTaskRemoved() =
        runBlocking {
            dataStoreManager.killServiceOnExit.first() == TRUE
        }

    override fun release() {
        Logger.w("ServiceHandler", "Starting release process")
        nypc?.removeListener()
        // Release macOS media integration
        clearMacOSNowPlayingInfo()
        macOSMediaIntegration?.release()
        try {
            if (discordRPC?.isRpcRunning() == true) {
                discordRPC?.closeRPC()
            }
            discordRPC = null
            // Save state first
            mayBeSaveRecentSong(true)
            mayBeSavePlaybackState()

            // Stop and release player
            try {
                player.pause()
                player.playWhenReady = false
                player.stop()
                player.removeListener(this)
                player.release()
            } catch (e: Exception) {
                Logger.e("ServiceHandler", "Error releasing player: ${e.message}")
            }

            // Release audio effects
//            try {
//                loudnessEnhancer?.enabled = false
//                loudnessEnhancer?.release()
//                loudnessEnhancer = null
//
//                secondLoudnessEnhancer?.enabled = false
//                secondLoudnessEnhancer?.release()
//                secondLoudnessEnhancer = null
//            } catch (e: Exception) {
//                Logger.e("ServiceHandler", "Error releasing audio effects ${e.message}")
//            }

            // Cancel all jobs
            progressJob?.cancel()
            progressJob = null
            bufferedJob?.cancel()
            bufferedJob = null
            sleepTimerJob?.cancel()
            sleepTimerJob = null
            volumeNormalizationJob?.cancel()
            volumeNormalizationJob = null
            toggleLikeJob?.cancel()
            toggleLikeJob = null
            updateNotificationJob?.cancel()
            updateNotificationJob = null
            loadJob?.cancel()
            loadJob = null
            songEntityJob?.cancel()
            songEntityJob = null
            getSkipSegmentsJob?.cancel()
            getSkipSegmentsJob = null
            getFormatJob?.cancel()
            getFormatJob = null
            jobWatchtime?.cancel()
            jobWatchtime = null
            getDataOfNowPlayingTrackStateJob?.cancel()
            getDataOfNowPlayingTrackStateJob = null
            rpcSenderJob?.cancel()
            rpcSenderJob = null

            // Cancel coroutine scope
            coroutineScope.cancel()
            backgroundScope.cancel()

            Logger.w("ServiceHandler", "Handler released successfully. Scope active: ${coroutineScope.isActive}")
        } catch (e: Exception) {
            Logger.e("ServiceHandler", "Error during release ${e.message}")
        }
    }

    override fun onVolumeChanged(volume: Float) {
        super.onVolumeChanged(volume)
        _controlState.update {
            it.copy(
                volume = volume,
            )
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        val loaded =
            player.bufferedPosition.let {
                if (it > 0) {
                    it
                } else {
                    0
                }
            }
        val current =
            player.currentPosition.let {
                if (it > 0) {
                    it
                } else {
                    0
                }
            }
        when (playbackState) {
            PlayerConstants.STATE_IDLE -> {
                _simpleMediaState.value = SimpleMediaState.Initial
                Logger.d(TAG, "onPlaybackStateChanged: Idle")
            }

            PlayerConstants.STATE_ENDED -> {
                _simpleMediaState.value = SimpleMediaState.Ended
                Logger.d(TAG, "onPlaybackStateChanged: Ended")
                if (!player.hasNextMediaItem() &&
                    (isEndlessQueueCached || queueData.value.isRadio()) &&
                    player.repeatMode == PlayerConstants.REPEAT_MODE_OFF
                ) {
                    loadMore()
                    coroutineScope.launch {
                        repeat(12) {
                            delay(250)
                            if (player.hasNextMediaItem()) {
                                player.seekToNext()
                                player.playWhenReady = true
                                player.play()
                                return@launch
                            }
                        }
                    }
                }
            }

            PlayerConstants.STATE_READY -> {
                Logger.d(TAG, "onPlaybackStateChanged: Ready")
                _simpleMediaState.value = SimpleMediaState.Ready(player.duration)
            }

            else -> {
                if (current >= loaded) {
                    _simpleMediaState.value = SimpleMediaState.Buffering(player.currentPosition)
                    Logger.d(TAG, "onPlaybackStateChanged: Buffering")
                }
            }
        }
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        _controlState.value = _controlState.value.copy(isPlaying = isPlaying)
        if (isPlaying) {
            consecutivePlayerErrors = 0
            startProgressUpdate()
            nowPlayingState.value.songEntity?.let { updateDiscordRpc(it) }
        } else {
            stopProgressUpdate()
            mayBeSaveRecentSong()
            mayBeSavePlaybackState()
            if (discordRPC?.isRpcRunning() == true) {
                discordRPC?.closeRPC()
            }
        }
        updateNextPreviousTrackAvailability()
        updateMacOSPlaybackState(isPlaying)
        updateMacOSElapsedTime()
    }

    override fun onMediaItemTransition(
        mediaItem: GenericMediaItem?,
        reason: Int,
    ) {
        if (reason != PlayerConstants.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
            consecutivePlayerErrors = 0
        }
        endlessBatchRetryCount = 0
        resetPositionSmoothing()
        Logger.w(TAG, "Checking current state before transition ${simpleMediaState.value}")
        val lastPlayed = nowPlayingState.value.songEntity
        val currentState = simpleMediaState.value
        if (currentState is SimpleMediaState.Progress && lastPlayed != null && lastPlayed.durationSeconds > 0) {
            mayBeTrackingListeningLocal(lastPlayed, currentState.progress)
        }
        Logger.w(TAG, "Smooth Switching Transition Current Position: ${player.currentPosition}")
        mayBeNormalizeVolume()
        Logger.w(TAG, "REASON onMediaItemTransition: $reason")
        Logger.d(TAG, "Media Item Transition Media Item: ${mediaItem?.metadata?.title}")
        if (mediaItem?.mediaId != _nowPlaying.value?.mediaId) {
            _nowPlaying.value = mediaItem
        }
        if (mediaItem?.mediaId != nowPlayingState.value.mediaItem.mediaId) {
            Logger.w(TAG, "onMediaItemTransition: ${mediaItem?.mediaId}")
            if (mediaItem != null) {
                getDataOfNowPlayingState(mediaItem)
            } else {
                _nowPlayingState.update {
                    NowPlayingTrackState
                        .initial()
                }
            }
        } else if (mediaItem != null) {
            // Repeat-one replays the same mediaId without reloading now-playing data, so the RPC
            // timestamps would otherwise keep the previous play's start/end. Refresh them so Discord's
            // progress bar restarts with the track.
            nowPlayingState.value.songEntity?.let { updateDiscordRpc(it) }
        }
        queueData.value.data.listTracks.let { list ->
            if (list.size - player.currentMediaItemIndex <= 6 &&
                list.size - player.currentMediaItemIndex >= 0 &&
                queueData.value.queueState == QueueData.StateSource.STATE_INITIALIZED
            ) {
                Logger.d("Check loadMore", "loadMore")
                loadMore()
            }
        }
        updateNextPreviousTrackAvailability()
        updateNotification()
        if (player.currentMediaItemIndex == 0) {
            resetCrossfade()
        }
        mayBeSaveRecentSong()
    }

    private fun mayBeTrackingListeningLocal(
        song: SongEntity,
        currentPositionMillis: Long,
    ) {
        coroutineScope.launch {
            val analyticsEnabled = dataStoreManager.getString(DataStoreManager.ANALYTICS_ENABLED).firstOrNull() != "false"
            if (!analyticsEnabled) {
                return@launch
            }
            val dailyAnalytics = dataStoreManager.dailyAnalyticsEnabled.first()
            if (!dailyAnalytics) {
                return@launch
            }
            val trackingEnabled = dataStoreManager.localTrackingEnabled.first() == TRUE
            if (!trackingEnabled) {
                return@launch
            }
            val percent = (currentPositionMillis / (song.durationSeconds * 1000f))
            Logger.w(TAG, "${song.title} - $currentPositionMillis ms listened, duration: ${song.durationSeconds * 1000} ms, percent: $percent")
            if (percent < 0.2f) {
                Logger.d(TAG, "Not enough listening time for ${song.title}, skipping tracking")
                return@launch
            }
            Logger.d(TAG, "Tracking listening for ${song.title} at position $currentPositionMillis ms")
            analyticsRepository
                .insertPlaybackEvent(
                    videoId = song.videoId,
                    channelIds = song.artistId ?: emptyList(),
                    albumBrowseId = song.albumId,
                    durationSecond = song.durationSeconds.toLong(),
                    listenedSecond =
                        if (percent >= 0.8f) {
                            song.durationSeconds.toLong()
                        } else {
                            (currentPositionMillis / 1000)
                        },
                ).collect {
                    Logger.d(TAG, "Inserted playback event for ${song.title}: $it")
                }
        }
    }

    private fun updateDiscordRpc(song: SongEntity) {
        coroutineScope.launch {
            // Grab the sequence number as the FIRST statement — before any suspension point — so it
            // reflects true event order. A monotonic counter (not wall-clock time) so an NTP/manual
            // clock step backward can't freeze the ordering guard in the sender (Fix A).
            val seq = rpcEventSeq.incrementAndGet()
            val snapshot =
                RpcSnapshot(
                    song = song,
                    progressMs = getProgress(),
                    durationMs = getPlayerDuration(),
                    speed = dataStoreManager.playbackSpeed.first(),
                    seq = seq,
                )
            // Compare-and-keep-newest: the playbackSpeed.first() suspend above means two calls to
            // updateDiscordRpc() can interleave and resolve out of order, so a plain `.value = ...`
            // write could let an older call clobber a newer one. Keep whichever has the higher seq.
            rpcSnapshotFlow.update { cur -> if (cur == null || seq >= cur.seq) snapshot else cur }
        }
    }

    override fun onTracksChanged(tracks: GenericTracks) {
        Logger.d(TAG, "onTracksChanged: ${tracks.groups.size}")
    }

    override fun onPlayerError(error: PlayerError) {
        Logger.e("Player Error", "onPlayerError (${error.errorCode}): ${error.message}")
        pushPlayerError(error)
        consecutivePlayerErrors++

        if (consecutivePlayerErrors >= 4) {
            Logger.w("Player Error", "Stopping playback: consecutive errors=$consecutivePlayerErrors, hasNext=${player.hasNextMediaItem()}")
            consecutivePlayerErrors = 0
            showToast(ToastType.PlayerError(error.errorCodeName))
            player.pause()
        } else if (player.hasNextMediaItem()) {
            Logger.w("Player Error", "Track playback error (${error.errorCodeName}), auto-advancing to next track in queue (attempt $consecutivePlayerErrors/4)")
            resetCrossfade()
            player.seekToNext()
        } else if (isEndlessQueueCached || queueData.value.isRadio()) {
            Logger.w("Player Error", "Track playback error (${error.errorCodeName}), fetching endless batch to continue")
            resetCrossfade()
            fetchNextEndlessQueueBatch()
        } else {
            consecutivePlayerErrors = 0
            showToast(ToastType.PlayerError(error.errorCodeName))
            player.pause()
        }
    }

    override fun onShuffleModeEnabledChanged(
        shuffleModeEnabled: Boolean,
        list: List<GenericMediaItem>,
    ) {
        when (shuffleModeEnabled) {
            true -> {
                _controlState.value = _controlState.value.copy(isShuffle = true)
            }

            false -> {
                _controlState.value = _controlState.value.copy(isShuffle = false)
            }
        }
        reorderShuffledQueue(list)
        updateNextPreviousTrackAvailability()
    }

    override fun onCrossfadeStateChanged(isCrossfading: Boolean) {
        _controlState.update {
            it.copy(isCrossfading = isCrossfading)
        }
    }

    override fun onTimelineChanged(
        list: List<GenericMediaItem>,
        reason: String,
    ) {
        super.onTimelineChanged(list, reason)
        Logger.d(TAG, "onTimelineChanged: $reason, items: ${list.size}")
        reorderShuffledQueue(list)
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        updateNextPreviousTrackAvailability()
        when (repeatMode) {
            PlayerConstants.REPEAT_MODE_OFF -> {
                _controlState.value =
                    _controlState.value.copy(repeatState = RepeatState.None)
            }

            PlayerConstants.REPEAT_MODE_ONE -> {
                _controlState.value =
                    _controlState.value.copy(repeatState = RepeatState.One)
            }

            PlayerConstants.REPEAT_MODE_ALL -> {
                _controlState.value =
                    _controlState.value.copy(repeatState = RepeatState.All)
            }
        }
    }

    /**
     * Publishes exactly one state, and it matches the argument.
     *
     * It used to write three times in a row — Loading unconditionally, then maybe Ready, then
     * Loading again from stopBufferedUpdate. `_simpleMediaState` is a StateFlow collected from
     * another thread, so it conflates those writes and the UI only ever saw the last one: Loading
     * when buffering had just *finished*, Ready when it had just *started*. Both backwards. And
     * since the adapter calls this with `false` immediately after announcing STATE_READY, every
     * track start and every resume ended with the UI stuck showing a spinner.
     *
     * The old escape hatch also compared `bufferedPercentage * duration` (a 0–100 percent times
     * milliseconds) against `currentPosition` (milliseconds) — off by about a hundredfold, so it
     * was true almost always. Comparing the two positions directly is what it meant to say.
     */
    override fun onIsLoadingChanged(isLoading: Boolean) {
        Logger.d(
            TAG,
            "onIsLoadingChanged: $isLoading (buffered=${player.bufferedPosition}ms, " +
                "position=${player.currentPosition}ms, duration=${player.duration}ms)",
        )
        if (isLoading) {
            startBufferedUpdate()
            // Already holding more than the playhead needs: the stall is nominal, so do not put a
            // spinner over playback that is about to continue.
            if (player.bufferedPosition > player.currentPosition) {
                _simpleMediaState.value = SimpleMediaState.Ready(player.duration)
            } else {
                _simpleMediaState.value =
                    SimpleMediaState.Loading(player.bufferedPercentage, player.duration)
            }
        } else {
            stopBufferedUpdate()
            _simpleMediaState.value = SimpleMediaState.Ready(player.duration)
        }
    }

    private fun reorderShuffledQueue(list: List<GenericMediaItem>) {
        val listTrack = queueData.value.data.listTracks
        Logger.d(TAG, "Reordering shuffled queue: SIZE ${list.size}, TITLE ${list.map { it.mediaId }}")
        list
            .mapNotNull {
                listTrack.firstOrNull { track -> track.videoId == it.mediaId }
            }.let { sorted ->
                Logger.d(TAG, "Reordered shuffled queue: SIZE ${sorted.size}, TITLE ${sorted.map { it.title }}")
                Logger.d(TAG, "Original queue: SIZE ${listTrack.size}, TITLE ${listTrack.map { it.title }}")
                if (sorted.size != listTrack.size) return
                _queueData.update {
                    it.copy(
                        data =
                            it.data.copy(
                                listTracks = sorted,
                            ),
                    )
                }
            }
    }

    /**
     * Initialize macOS Now Playing Center and Remote Command Center
     */
    private fun initializeMacOSMediaIntegration() {
        macOSMediaIntegration?.let { integration ->
            if (integration.initialize()) {
                integration.setRemoteCommandListener(
                    object : MacOSRemoteCommandListener {
                        override fun onPlay() {
                            Logger.d(TAG, "macOS Remote: Play")
                            coroutineScope.launch {
                                onPlayerEvent(PlayerEvent.PlayPause)
                            }
                        }

                        override fun onPause() {
                            Logger.d(TAG, "macOS Remote: Pause")
                            coroutineScope.launch {
                                onPlayerEvent(PlayerEvent.PlayPause)
                            }
                        }

                        override fun onTogglePlayPause() {
                            Logger.d(TAG, "macOS Remote: Toggle Play/Pause")
                            coroutineScope.launch {
                                onPlayerEvent(PlayerEvent.PlayPause)
                            }
                        }

                        override fun onStop() {
                            Logger.d(TAG, "macOS Remote: Stop")
                            coroutineScope.launch {
                                onPlayerEvent(PlayerEvent.Stop)
                            }
                        }

                        override fun onNextTrack() {
                            Logger.d(TAG, "macOS Remote: Next Track")
                            coroutineScope.launch {
                                onPlayerEvent(PlayerEvent.Next)
                            }
                        }

                        override fun onPreviousTrack() {
                            Logger.d(TAG, "macOS Remote: Previous Track")
                            coroutineScope.launch {
                                onPlayerEvent(PlayerEvent.Previous)
                            }
                        }

                        override fun onSeekForward() {
                            Logger.d(TAG, "macOS Remote: Seek Forward")
                            coroutineScope.launch {
                                onPlayerEvent(PlayerEvent.Forward)
                            }
                        }

                        override fun onSeekBackward() {
                            Logger.d(TAG, "macOS Remote: Seek Backward")
                            coroutineScope.launch {
                                onPlayerEvent(PlayerEvent.Backward)
                            }
                        }

                        override fun onChangePlaybackPosition(positionSeconds: Double) {
                            Logger.d(TAG, "macOS Remote: Seek to ${positionSeconds}s")
                            coroutineScope.launch {
                                player.seekTo((positionSeconds * 1000).toLong())
                                // Mirrors the Forward/Backward RPC refresh: a scrub moves the
                                // position, so Discord's client-side timestamps need refreshing too.
                                if (controlState.value.isPlaying) {
                                    nowPlayingState.value.songEntity?.let { updateDiscordRpc(it) }
                                }
                            }
                        }
                    },
                )
                Logger.d(TAG, "macOS media integration initialized successfully")
            }
        }
    }
    // ========== macOS Now Playing Integration ==========

    /**
     * Update macOS Now Playing info with current media item
     */
    private fun updateMacOSNowPlayingInfo(songEntity: SongEntity) {
        macOSMediaIntegration?.updateNowPlayingInfo(
            NowPlayingInfo(
                title = songEntity.title,
                artist = songEntity.artistName?.connectArtists() ?: "Unknown Artist",
                album = songEntity.albumName ?: "",
                durationSeconds = getPlayerDuration() / 1000.0,
                elapsedTimeSeconds = player.contentPosition / 1000.0,
                playbackRate = 1.0,
                artworkUrl = songEntity.thumbnails,
                queueIndex = player.currentMediaItemIndex,
                queueCount = queueData.value.data.listTracks.size,
            ),
        )

        // Update remote command buttons enabled state
        updateMacOSCommandsEnabled()

        // Load artwork asynchronously
        val artworkUrl = songEntity.thumbnails
        if (!artworkUrl.isNullOrEmpty()) {
            coroutineScope.launch {
                macOSMediaIntegration?.loadAndSetArtwork(artworkUrl)
            }
        }
    }

    /**
     * Update macOS Now Playing playback state
     */
    private fun updateMacOSPlaybackState(isPlaying: Boolean) {
        macOSMediaIntegration?.updatePlaybackState(isPlaying)
    }

    /**
     * Update macOS remote command buttons enabled state
     */
    private fun updateMacOSCommandsEnabled() {
        val hasNext = _controlState.value.isNextAvailable
        val hasPrevious = _controlState.value.isPreviousAvailable
        val canSeek = getPlayerDuration() > 0
        macOSMediaIntegration?.updateCommandsEnabled(
            hasNext = hasNext,
            hasPrevious = hasPrevious,
            canSeek = canSeek,
        )
    }

    /**
     * Update macOS Now Playing elapsed time (called periodically)
     */
    private fun updateMacOSElapsedTime() {
        val rate = if (_controlState.value.isPlaying) 1.0 else 0.0
        macOSMediaIntegration?.updateElapsedTime(player.currentPosition / 1000.0, rate)
    }

    /**
     * Clear macOS Now Playing info
     */
    private fun clearMacOSNowPlayingInfo() {
        macOSMediaIntegration?.clearNowPlayingInfo()
    }

    override fun optimizeMemory() {
        backgroundScope.launch {
            runCatching { (player as? MpvPlayerAdapter)?.releaseIdlePrecache() }
            runCatching {
                MemoryTrimmer.resetThrottle()
                MemoryTrimmer.trim("settings_manual")
            }
        }
    }
}