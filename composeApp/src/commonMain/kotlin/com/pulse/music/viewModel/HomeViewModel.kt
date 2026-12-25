package com.pulse.music.viewModel

import androidx.lifecycle.viewModelScope
import com.manikandan.common.SELECTED_LANGUAGE
import com.manikandan.common.SUPPORTED_LANGUAGE
import com.manikandan.common.SUPPORTED_MUSIC_LANGUAGE
import com.manikandan.domain.data.entities.SongEntity
import com.manikandan.domain.data.model.home.HomeDataCombine
import com.manikandan.domain.data.model.home.HomeItem
import com.manikandan.domain.data.model.home.chart.Chart
import com.manikandan.domain.data.model.home.chart.ItemArtist
import com.manikandan.domain.data.model.mood.Mood
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.manager.DataStoreManager.Values.TRUE
import com.manikandan.domain.repository.HomeRepository
import com.manikandan.domain.utils.Resource
import com.manikandan.logger.Logger
import com.pulse.music.viewModel.base.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.music_video
import pulsemusic.composeapp.generated.resources.new_release
import pulsemusic.composeapp.generated.resources.song
import pulsemusic.composeapp.generated.resources.view_count
import com.manikandan.common.Config
import com.manikandan.domain.data.entities.LocalPlaylistEntity
import com.manikandan.domain.data.model.ai.RecommendedTrack
import com.manikandan.domain.data.model.browse.album.Track
import com.manikandan.domain.data.model.searchResult.playlists.PlaylistsResult
import com.manikandan.domain.data.model.spotify.SpotifyRecentTrack
import com.manikandan.domain.mediaservice.handler.PlaylistType
import com.manikandan.domain.mediaservice.handler.QueueData
import com.manikandan.domain.repository.CommonRepository
import com.manikandan.domain.repository.LocalPlaylistRepository
import com.manikandan.domain.repository.PlaylistRepository
import com.manikandan.domain.repository.SearchRepository
import com.manikandan.domain.utils.toTrack
import com.manikandan.domain.extension.upgradeArtworkUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class HomeViewModel(
    private val dataStoreManager: DataStoreManager,
    private val homeRepository: HomeRepository,
    private val searchRepository: SearchRepository,
    private val playlistRepository: PlaylistRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
    private val commonRepository: CommonRepository,
) : BaseViewModel() {
    private val _aiRecommendedTracks: MutableStateFlow<List<RecommendedTrack>> = MutableStateFlow(emptyList())
    val aiRecommendedTracks: StateFlow<List<RecommendedTrack>> = _aiRecommendedTracks.asStateFlow()

    private val _loadingAiRecommendations: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val loadingAiRecommendations: StateFlow<Boolean> = _loadingAiRecommendations.asStateFlow()

    private val _activeVibePrompt: MutableStateFlow<String?> = MutableStateFlow(null)
    val activeVibePrompt: StateFlow<String?> = _activeVibePrompt.asStateFlow()

    private val _loadingVibeMix: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val loadingVibeMix: StateFlow<Boolean> = _loadingVibeMix.asStateFlow()

    private val _jioSaavnTrendingTracks: MutableStateFlow<List<Track>> = MutableStateFlow(emptyList())
    val jioSaavnTrendingTracks: StateFlow<List<Track>> = _jioSaavnTrendingTracks.asStateFlow()

    private val _jioSaavnPlaylists: MutableStateFlow<List<PlaylistsResult>> = MutableStateFlow(emptyList())
    val jioSaavnPlaylists: StateFlow<List<PlaylistsResult>> = _jioSaavnPlaylists.asStateFlow()

    private val _jioSaavnIndianPlaylists: MutableStateFlow<List<PlaylistsResult>> = MutableStateFlow(emptyList())
    val jioSaavnIndianPlaylists: StateFlow<List<PlaylistsResult>> = _jioSaavnIndianPlaylists.asStateFlow()

    private val _selectedJioSaavnIndianLanguage: MutableStateFlow<String> = MutableStateFlow("All")
    val selectedJioSaavnIndianLanguage: StateFlow<String> = _selectedJioSaavnIndianLanguage.asStateFlow()

    private val _loadingJioSaavnIndianPlaylists: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val loadingJioSaavnIndianPlaylists: StateFlow<Boolean> = _loadingJioSaavnIndianPlaylists.asStateFlow()

    private val _jioSaavnArtists: MutableStateFlow<List<ItemArtist>> = MutableStateFlow(emptyList())

    private val _spotifyRecentlyPlayed: MutableStateFlow<List<SpotifyRecentTrack>> = MutableStateFlow(emptyList())
    val spotifyRecentlyPlayed: StateFlow<List<SpotifyRecentTrack>> = _spotifyRecentlyPlayed.asStateFlow()

    private val _spotifyPlaylists: MutableStateFlow<List<PlaylistsResult>> = MutableStateFlow(emptyList())
    val spotifyPlaylists: StateFlow<List<PlaylistsResult>> = _spotifyPlaylists.asStateFlow()

    private val _spotifyTrending: MutableStateFlow<List<PlaylistsResult>> = MutableStateFlow(emptyList())
    val spotifyTrending: StateFlow<List<PlaylistsResult>> = _spotifyTrending.asStateFlow()

    private val _spotifyIndianPlaylists: MutableStateFlow<List<PlaylistsResult>> = MutableStateFlow(emptyList())
    val spotifyIndianPlaylists: StateFlow<List<PlaylistsResult>> = _spotifyIndianPlaylists.asStateFlow()

    private val _selectedSpotifyIndianLanguage: MutableStateFlow<String> = MutableStateFlow("All")
    val selectedSpotifyIndianLanguage: StateFlow<String> = _selectedSpotifyIndianLanguage.asStateFlow()

    private val _loadingSpotifyIndianPlaylists: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val loadingSpotifyIndianPlaylists: StateFlow<Boolean> = _loadingSpotifyIndianPlaylists.asStateFlow()

    private val _spotifyTrendingTracks: MutableStateFlow<List<SpotifyRecentTrack>> = MutableStateFlow(emptyList())
    val spotifyTrendingTracks: StateFlow<List<SpotifyRecentTrack>> = _spotifyTrendingTracks.asStateFlow()

    private val _spotifyTopArtists: MutableStateFlow<List<ItemArtist>> = MutableStateFlow(emptyList())

    val primaryMusicSource: StateFlow<String> =
        dataStoreManager
            .primaryMusicSource
            .stateIn(viewModelScope, SharingStarted.Eagerly, DataStoreManager.MUSIC_SOURCE_AUTO)

    val isSpotifyLoggedIn: StateFlow<Boolean> =
        dataStoreManager
            .spdc
            .map { it.isNotBlank() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    private val _homeItemList: MutableStateFlow<List<HomeItem>> =
        MutableStateFlow(arrayListOf())
    val homeItemList: StateFlow<List<HomeItem>> = _homeItemList

    private var _homeListState = MutableStateFlow<ListState>(ListState.IDLE)
    val homeListState: StateFlow<ListState> = _homeListState

    private var _continuation = MutableStateFlow<String?>(null)
    val continuation: StateFlow<String?> = _continuation

    private val _exploreMoodItem: MutableStateFlow<Mood?> = MutableStateFlow(null)
    val exploreMoodItem: StateFlow<Mood?> = _exploreMoodItem
    private val _accountInfo: MutableStateFlow<Pair<String?, String?>?> = MutableStateFlow(null)
    val accountInfo: StateFlow<Pair<String?, String?>?> = _accountInfo

    private var homeJob: Job? = null
    private var spotifyLoadJob: Job? = null
    private var spotifyIndianJob: Job? = null
    private var topArtistsJob: Job? = null
    private var jioSaavnLoadJob: Job? = null
    private var jioSaavnIndianJob: Job? = null
    private var aiRecommendJob: Job? = null

    val showSnackBarErrorState = MutableSharedFlow<String>()

    private val _chart: MutableStateFlow<Chart?> = MutableStateFlow(null)
    val chart: StateFlow<Chart?> = _chart

    val liveTopArtists: StateFlow<List<ItemArtist>> =
        combine(
            _chart,
            _spotifyTopArtists,
            _jioSaavnArtists,
            primaryMusicSource,
            isSpotifyLoggedIn,
        ) { ytChart, spArtists, jioArtists, source, spLoggedIn ->
            mergeLiveTopArtists(
                ytArtists = ytChart?.artists?.itemArtists.orEmpty(),
                spArtists = spArtists,
                jioArtists = jioArtists,
                source = source,
                isSpotifyLoggedIn = spLoggedIn,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val liveTopArtistsSourceLabel: StateFlow<String> =
        combine(
            _chart,
            _spotifyTopArtists,
            _jioSaavnArtists,
            primaryMusicSource,
            isSpotifyLoggedIn,
        ) { ytChart, spArtists, jioArtists, source, spLoggedIn ->
            val hasYt = ytChart?.artists?.itemArtists?.isNotEmpty() == true
            val hasSp = spArtists.isNotEmpty()
            val hasJio = jioArtists.isNotEmpty()
            when (source) {
                DataStoreManager.MUSIC_SOURCE_SPOTIFY ->
                    when {
                        hasSp && spLoggedIn -> "Live Your Spotify Top Artists"
                        hasSp -> "Live Spotify Global Charts"
                        hasYt -> "YouTube Music Fallback"
                        hasJio -> "JioSaavn Fallback"
                        else -> "Live Spotify Artists"
                    }
                DataStoreManager.MUSIC_SOURCE_YOUTUBE ->
                    when {
                        hasYt -> "Live YouTube Music Charts"
                        hasSp -> "Live Spotify Fallback"
                        hasJio -> "Live JioSaavn Fallback"
                        else -> "Live YouTube Music"
                    }
                DataStoreManager.MUSIC_SOURCE_JIOSAAVN ->
                    when {
                        hasJio -> "Live JioSaavn Top Artists"
                        hasYt -> "YouTube Music Fallback"
                        hasSp -> "Live Spotify Fallback"
                        else -> "Live JioSaavn Artists"
                    }
                else -> {
                    val active = buildList {
                        if (hasYt) add("YT")
                        if (hasSp) add("Spotify")
                        if (hasJio) add("JioSaavn")
                    }
                    if (active.isNotEmpty()) "Live ${active.joinToString(" + ")}" else "Live Global Charts"
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "Live Global Charts")
    private val _newRelease: MutableStateFlow<List<HomeItem>> = MutableStateFlow(arrayListOf())
    val newRelease: StateFlow<List<HomeItem>> = _newRelease
    var regionCodeChart: MutableStateFlow<String?> = MutableStateFlow(null)

    val loading = MutableStateFlow<Boolean>(true)
    val loadingChart = MutableStateFlow<Boolean>(true)
    private var regionCode: String = ""
    private var language: String = ""
    private var musicStreamingLanguage: String = "auto"

    private val _songEntity: MutableStateFlow<SongEntity?> = MutableStateFlow(null)
    val songEntity: StateFlow<SongEntity?> = _songEntity

    private var _params: MutableStateFlow<String?> = MutableStateFlow(null)
    val params: StateFlow<String?> = _params

    // For showing alert that should log in to YouTube
    private val _showLogInAlert: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val showLogInAlert: StateFlow<Boolean> = _showLogInAlert

    val dataSyncId =
        dataStoreManager
            .dataSyncId
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    private val _mainHomeThumbnail: MutableStateFlow<String?> = MutableStateFlow(null)
    val mainHomeThumbnail: StateFlow<String?> = _mainHomeThumbnail

    init {
        homeJob = Job()
        viewModelScope.launch {
            dataStoreManager.spdc.distinctUntilChanged().collectLatest { spdc ->
                loadSpotifyTopArtists(forceRefresh = true)
                if (spdc.isNotBlank()) {
                    loadSpotifyHomeData(forceRefresh = true)
                } else {
                    _spotifyRecentlyPlayed.value = emptyList()
                    _spotifyPlaylists.value = emptyList()
                    loadSpotifyHomeData(forceRefresh = false)
                }
            }
        }
        viewModelScope.launch {
            dataStoreManager.primaryMusicSource.distinctUntilChanged().collectLatest { source ->
                if (source != DataStoreManager.MUSIC_SOURCE_YOUTUBE && source != DataStoreManager.MUSIC_SOURCE_JIOSAAVN) {
                    loadSpotifyTopArtists(forceRefresh = false)
                }
                if (source == DataStoreManager.MUSIC_SOURCE_AUTO || source == DataStoreManager.MUSIC_SOURCE_JIOSAAVN) {
                    loadJioSaavnTrending(forceRefresh = false)
                }
                loadAiRecommendations(forceRefresh = false)
            }
        }
        viewModelScope.launch {
            regionCodeChart.value = dataStoreManager.chartKey.first()
            val chartRegion = regionCodeChart.value.let { if (it == null || it == "VN") "ZZ" else it }
            exploreChart(chartRegion)
            language = dataStoreManager.getString(SELECTED_LANGUAGE).first()
                ?: SUPPORTED_LANGUAGE.codes.first()
            // Single coordinated startup + settings collector: prevents 5x duplicate getHomeItemList()
            // calls and forced 1s cookie shimmer stalls on startup.
            var lastMusicLang: String? = null
            var lastCookie: String? = null
            val jobHome =
                launch {
                    combine(
                        dataStoreManager.location.distinctUntilChanged(),
                        dataStoreManager.language.distinctUntilChanged(),
                        dataStoreManager.musicLanguage.distinctUntilChanged(),
                        dataStoreManager.cookie.distinctUntilChanged(),
                        params,
                    ) { loc, lang, musicLang, cookieVal, paramVal ->
                        HomeTriggerState(loc, lang, musicLang, cookieVal, paramVal)
                    }.distinctUntilChanged().collectLatest { trigger ->
                        regionCode = trigger.location
                        language = trigger.language
                        musicStreamingLanguage = trigger.musicLanguage
                        if (trigger.musicLanguage != lastMusicLang) {
                            lastMusicLang = trigger.musicLanguage
                            val langRegion = SUPPORTED_MUSIC_LANGUAGE.getDefaultRegionForCode(trigger.musicLanguage)
                            if (langRegion != null) {
                                exploreChart(langRegion)
                            }
                        }
                        if (trigger.cookie != lastCookie) {
                            lastCookie = trigger.cookie
                            _accountInfo.emit(
                                Pair(
                                    dataStoreManager.getString("AccountName").first(),
                                    dataStoreManager.getString("AccountThumbUrl").first(),
                                ),
                            )
                        }
                        getHomeItemList(trigger.params)
                    }
                }
            val job6 =
                launch {
                    homeItemList.collectLatest { list ->
                        _mainHomeThumbnail.value =
                            upgradeArtworkUrl(
                                list
                                    .firstOrNull()
                                    ?.contents
                                    ?.firstOrNull()
                                    ?.thumbnails
                                    ?.maxByOrNull { it.width.toLong() * it.height.toLong() }
                                    ?.url
                                    ?: list.firstOrNull()?.contents?.firstOrNull()?.thumbnails?.lastOrNull()?.url,
                            )
                    }
                }
            jobHome.join()
            job6.join()
        }
    }

    private fun hasAnySpotifyHomeData(): Boolean =
        _spotifyPlaylists.value.isNotEmpty() ||
            _spotifyRecentlyPlayed.value.isNotEmpty() ||
            _spotifyTrending.value.isNotEmpty() ||
            _spotifyTrendingTracks.value.isNotEmpty()

    fun loadSpotifyTopArtists(forceRefresh: Boolean = false) {
        if (!forceRefresh && topArtistsJob?.isActive == true) return
        topArtistsJob?.cancel()
        topArtistsJob = viewModelScope.launch {
            playlistRepository.getSpotifyTopArtists().collect { list ->
                if (list.isNotEmpty()) {
                    _spotifyTopArtists.value = list
                }
            }
        }
    }

    private fun mergeLiveTopArtists(
        ytArtists: List<ItemArtist>,
        spArtists: List<ItemArtist>,
        jioArtists: List<ItemArtist>,
        source: String,
        isSpotifyLoggedIn: Boolean,
    ): List<ItemArtist> {
        val orderedLists: List<List<ItemArtist>> =
            when (source) {
                DataStoreManager.MUSIC_SOURCE_SPOTIFY -> listOf(spArtists, ytArtists, jioArtists)
                DataStoreManager.MUSIC_SOURCE_YOUTUBE -> listOf(ytArtists, spArtists, jioArtists)
                DataStoreManager.MUSIC_SOURCE_JIOSAAVN -> listOf(jioArtists, ytArtists, spArtists)
                else ->
                    if (isSpotifyLoggedIn && spArtists.isNotEmpty()) {
                        listOf(spArtists, ytArtists, jioArtists)
                    } else {
                        listOf(ytArtists, spArtists, jioArtists)
                    }
            }
        val combined = ArrayList<ItemArtist>()
        if (source == DataStoreManager.MUSIC_SOURCE_AUTO) {
            val maxLen = orderedLists.maxOfOrNull { it.size } ?: 0
            for (i in 0 until maxLen) {
                for (list in orderedLists) {
                    list.getOrNull(i)?.let { combined.add(it) }
                }
            }
        } else {
            orderedLists.forEach { combined.addAll(it) }
        }
        val seen = HashSet<String>()
        val merged = ArrayList<ItemArtist>()
        combined.forEach { artist ->
            val key = artist.title.trim().lowercase()
            if (key.isNotEmpty() && seen.add(key)) {
                merged.add(artist)
            }
        }
        return merged.take(24).mapIndexed { index, item ->
            item.copy(rank = "${index + 1}")
        }
    }

    fun loadJioSaavnTrending(forceRefresh: Boolean = false) {
        if (!forceRefresh && jioSaavnLoadJob?.isActive == true) return
        if (!forceRefresh && _jioSaavnTrendingTracks.value.isNotEmpty() && _jioSaavnIndianPlaylists.value.isNotEmpty()) return
        jioSaavnLoadJob?.cancel()
        jioSaavnLoadJob =
            viewModelScope.launch {
                val lang = runCatching { dataStoreManager.musicLanguage.first() }.getOrDefault("auto")
                launch {
                    homeRepository.getJioSaavnTrendingFeed(lang).collect { (tracks, playlists, artists) ->
                        if (tracks.isNotEmpty()) _jioSaavnTrendingTracks.value = tracks
                        if (playlists.isNotEmpty()) _jioSaavnPlaylists.value = playlists
                        if (artists.isNotEmpty()) _jioSaavnArtists.value = artists
                    }
                }
                launch {
                    loadJioSaavnIndianPlaylists(_selectedJioSaavnIndianLanguage.value)
                }
            }
    }

    fun selectJioSaavnIndianLanguage(language: String) {
        if (_selectedJioSaavnIndianLanguage.value == language && _jioSaavnIndianPlaylists.value.isNotEmpty()) return
        _selectedJioSaavnIndianLanguage.value = language
        loadJioSaavnIndianPlaylists(language)
    }

    private fun loadJioSaavnIndianPlaylists(language: String) {
        jioSaavnIndianJob?.cancel()
        jioSaavnIndianJob =
            viewModelScope.launch {
                _loadingJioSaavnIndianPlaylists.value = true
                runCatching {
                    homeRepository.getJioSaavnIndianPlaylists(language).collect { list ->
                        if (list.isNotEmpty() || _jioSaavnIndianPlaylists.value.isEmpty()) {
                            _jioSaavnIndianPlaylists.value = list
                        }
                    }
                }
                _loadingJioSaavnIndianPlaylists.value = false
            }
    }

    fun loadAiRecommendations(forceRefresh: Boolean = false) {
        if (!forceRefresh && aiRecommendJob?.isActive == true) return
        if (!forceRefresh && _aiRecommendedTracks.value.isNotEmpty()) return
        aiRecommendJob?.cancel()
        aiRecommendJob =
            viewModelScope.launch {
                _loadingAiRecommendations.value = true
                _activeVibePrompt.value = null
                runCatching {
                    commonRepository.getAiRecommendedTracks(forceRefresh = forceRefresh, limit = 12)
                }.onSuccess { recs ->
                    if (recs.isNotEmpty() || forceRefresh) {
                        _aiRecommendedTracks.value = recs
                    }
                }.onFailure { err ->
                    Logger.w("HomeViewModel", "loadAiRecommendations failed: ${err.message}")
                }
                _loadingAiRecommendations.value = false
            }
    }

    fun generateVibeMix(
        vibePrompt: String,
        playImmediately: Boolean = true,
    ) {
        val cleanVibe = vibePrompt.trim()
        if (cleanVibe.isEmpty()) {
            loadAiRecommendations(forceRefresh = true)
            return
        }
        aiRecommendJob?.cancel()
        aiRecommendJob =
            viewModelScope.launch {
                _loadingVibeMix.value = true
                _loadingAiRecommendations.value = true
                _activeVibePrompt.value = cleanVibe
                runCatching {
                    commonRepository.getAiRecommendedTracks(
                        forceRefresh = true,
                        limit = 12,
                        vibeHint = cleanVibe,
                    )
                }.onSuccess { recs ->
                    if (recs.isNotEmpty()) {
                        _aiRecommendedTracks.value = recs
                        if (playImmediately) {
                            val firstRec = recs.first()
                            val allTracks = ArrayList(recs.map { it.track })
                            setQueueData(
                                QueueData.Data(
                                    listTracks = allTracks,
                                    firstPlayedTrack = firstRec.track,
                                    playlistId = "ai:vibe:${cleanVibe.lowercase().replace(" ", "_")}",
                                    playlistName = "AI Vibe: $cleanVibe",
                                    playlistType = PlaylistType.RADIO,
                                    continuation = null,
                                ),
                            )
                            loadMediaItem(firstRec.track, type = Config.SONG_CLICK, index = 0)
                        }
                    } else {
                        showSnackBarErrorState.emit("Could not build \"$cleanVibe\" mix right now")
                    }
                }.onFailure { err ->
                    Logger.w("HomeViewModel", "generateVibeMix failed: ${err.message}")
                    showSnackBarErrorState.emit("Could not build AI vibe mix")
                }
                _loadingVibeMix.value = false
                _loadingAiRecommendations.value = false
            }
    }

    fun playRecommendedTrack(rec: RecommendedTrack) {
        viewModelScope.launch {
            val allTracks = ArrayList(_aiRecommendedTracks.value.map { it.track }.ifEmpty { listOf(rec.track) })
            val startIdx = allTracks.indexOfFirst { it.videoId == rec.track.videoId }.coerceAtLeast(0)
            setQueueData(
                QueueData.Data(
                    listTracks = allTracks,
                    firstPlayedTrack = rec.track,
                    playlistId = "ai:recommended",
                    playlistName = "AI Recommended For You",
                    playlistType = PlaylistType.RADIO,
                    continuation = null,
                ),
            )
            loadMediaItem(rec.track, type = Config.SONG_CLICK, index = startIdx)
        }
    }

    fun playJioSaavnTrack(track: Track) {
        viewModelScope.launch {
            val allTracks = ArrayList(_jioSaavnTrendingTracks.value.ifEmpty { listOf(track) })
            val startIdx = allTracks.indexOfFirst { it.videoId == track.videoId }.coerceAtLeast(0)
            setQueueData(
                QueueData.Data(
                    listTracks = allTracks,
                    firstPlayedTrack = track,
                    playlistId = "saavn:trending",
                    playlistName = "JioSaavn Trending",
                    playlistType = PlaylistType.RADIO,
                    continuation = null,
                ),
            )
            loadMediaItem(track, type = Config.SONG_CLICK, index = startIdx)
        }
    }

    fun resolveAndOpenArtist(
        artist: ItemArtist,
        onResolved: (String) -> Unit,
    ) {
        val rawId = artist.browseId.trim()
        if (rawId.isNotEmpty() && !rawId.startsWith("sp_artist") && !rawId.startsWith("saavn_artist")) {
            onResolved(rawId)
            return
        }
        viewModelScope.launch {
            val foundChannelId =
                withContext(Dispatchers.IO) {
                    val res =
                        runCatching {
                            searchRepository
                                .getSearchDataArtist(artist.title)
                                .firstOrNull { it is Resource.Success || it is Resource.Error }
                        }.getOrNull()
                    if (res is Resource.Success) {
                        val candidates = res.data.orEmpty()
                        candidates
                            .firstOrNull { it.artist.equals(artist.title, ignoreCase = true) && it.browseId.isNotBlank() }
                            ?.browseId
                            ?: candidates.firstOrNull { it.browseId.isNotBlank() }?.browseId
                    } else {
                        null
                    }
                }
            if (!foundChannelId.isNullOrBlank()) {
                onResolved(foundChannelId)
            } else {
                showSnackBarErrorState.emit("Could not open artist page for ${artist.title}")
            }
        }
    }

    fun loadSpotifyHomeData(forceRefresh: Boolean = false) {
        if (!forceRefresh && spotifyLoadJob?.isActive == true) return
        spotifyLoadJob?.cancel()
        spotifyLoadJob = viewModelScope.launch {
            val spdc = dataStoreManager.spdc.first()
            if (spdc.isBlank()) {
                _spotifyRecentlyPlayed.value = emptyList()
                _spotifyPlaylists.value = emptyList()
            } else {
                // Personal user shelves require authentication
                launch {
                    playlistRepository.getSpotifyPlaylists().collect { list ->
                        if (list != null) {
                            _spotifyPlaylists.value = list
                            if (list.isNotEmpty()) loading.value = false
                        }
                    }
                }
                launch {
                    playlistRepository.getSpotifyRecentlyPlayed().collect { list ->
                        if (list != null) {
                            _spotifyRecentlyPlayed.value = list
                            if (list.isNotEmpty()) loading.value = false
                        }
                    }
                }
            }
            // Public editorial charts & all-Indian-language playlists work both logged-in and anonymously
            launch {
                playlistRepository.getSpotifyTrendingPlaylists().collect { list ->
                    if (list != null) {
                        _spotifyTrending.value = list
                        if (list.isNotEmpty()) loading.value = false
                    }
                }
            }
            launch {
                playlistRepository.getSpotifyTrendingTracks().collect { list ->
                    if (list != null) {
                        _spotifyTrendingTracks.value = list
                        if (list.isNotEmpty()) loading.value = false
                    }
                }
            }
            launch {
                loadSpotifyIndianPlaylists(_selectedSpotifyIndianLanguage.value)
            }
        }
    }

    fun selectSpotifyIndianLanguage(language: String) {
        if (_selectedSpotifyIndianLanguage.value == language && _spotifyIndianPlaylists.value.isNotEmpty()) return
        _selectedSpotifyIndianLanguage.value = language
        loadSpotifyIndianPlaylists(language)
    }

    private fun loadSpotifyIndianPlaylists(language: String) {
        spotifyIndianJob?.cancel()
        spotifyIndianJob =
            viewModelScope.launch {
                _loadingSpotifyIndianPlaylists.value = true
                runCatching {
                    playlistRepository.getSpotifyIndianPlaylists(language).collect { list ->
                        if (list != null && (list.isNotEmpty() || _spotifyIndianPlaylists.value.isEmpty())) {
                            _spotifyIndianPlaylists.value = list
                        }
                    }
                }
                _loadingSpotifyIndianPlaylists.value = false
            }
    }

    private data class HomeTriggerState(
        val location: String,
        val language: String,
        val musicLanguage: String,
        val cookie: String,
        val params: String?,
    )

    private fun SpotifyRecentTrack.toPlayableTrack(): com.manikandan.domain.data.model.browse.album.Track {
        val cleanId = id.removePrefix("sp_track:")
        val crispThumb = upgradeArtworkUrl(thumbnail)
        val parsedArtists = artist
            .split(",")
            .mapNotNull { part ->
                val trimmed = part.trim()
                if (trimmed.isNotEmpty()) com.manikandan.domain.data.model.searchResult.songs.Artist(id = "", name = trimmed) else null
            }
            .ifEmpty { listOf(com.manikandan.domain.data.model.searchResult.songs.Artist(id = "", name = "Spotify")) }
        val durationFmt = if (durationSeconds > 0) {
            "${durationSeconds / 60}:${(durationSeconds % 60).toString().padStart(2, '0')}"
        } else ""
        return com.manikandan.domain.data.model.browse.album.Track(
            album = com.manikandan.domain.data.model.searchResult.songs.Album(
                id = albumId.orEmpty(),
                name = albumName.orEmpty(),
            ),
            artists = parsedArtists,
            duration = durationFmt,
            durationSeconds = durationSeconds,
            isAvailable = true,
            isExplicit = false,
            likeStatus = null,
            thumbnails = crispThumb?.let { listOf(com.manikandan.domain.data.model.searchResult.songs.Thumbnail(height = 640, url = it, width = 640)) } ?: emptyList(),
            title = title,
            videoId = "sp_track:$cleanId",
            videoType = "Song",
            category = "SONG",
            feedbackTokens = null,
            resultType = "Song",
            year = "",
        )
    }

    fun playSpotifyTrack(track: SpotifyRecentTrack) {
        viewModelScope.launch {
            val sourceList =
                when {
                    spotifyTrendingTracks.value.any { it.id == track.id && it.title == track.title } ->
                        spotifyTrendingTracks.value
                    spotifyRecentlyPlayed.value.any { it.id == track.id && it.title == track.title } ->
                        spotifyRecentlyPlayed.value
                    else -> listOf(track)
                }
            val queueTracks = ArrayList(sourceList.map { it.toPlayableTrack() })
            val targetTrack =
                queueTracks.find { it.videoId == "sp_track:${track.id.removePrefix("sp_track:")}" }
                    ?: track.toPlayableTrack().also { queueTracks.add(0, it) }
            val startIndex = queueTracks.indexOf(targetTrack).coerceAtLeast(0)
            setQueueData(
                QueueData.Data(
                    listTracks = queueTracks,
                    firstPlayedTrack = targetTrack,
                    playlistId = "spotify:home",
                    playlistName = "Spotify",
                    playlistType = PlaylistType.RADIO,
                    continuation = null,
                ),
            )
            loadMediaItem(
                targetTrack,
                type = Config.SONG_CLICK,
                index = startIndex,
            )
        }
    }

    fun openSpotifyPlaylist(
        playlist: PlaylistsResult,
        onNavigateLocal: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val spotifyId = playlist.browseId
            val allLocal = localPlaylistRepository.getAllLocalPlaylists().firstOrNull()
            val existing = allLocal?.find { it.youtubePlaylistId == spotifyId }
            if (existing != null) {
                onNavigateLocal(existing.id)
            } else {
                localPlaylistRepository.insertLocalPlaylist(
                    LocalPlaylistEntity(
                        title = playlist.title,
                        thumbnail = upgradeArtworkUrl(
                            playlist.thumbnails?.maxByOrNull { it.width.toLong() * it.height.toLong() }?.url
                                ?: playlist.thumbnails?.firstOrNull()?.url,
                        ),
                        youtubePlaylistId = spotifyId,
                    ),
                    "Created playlist",
                ).collect {
                    val updated = localPlaylistRepository.getAllLocalPlaylists().firstOrNull()?.find {
                        it.youtubePlaylistId == spotifyId
                    }
                    if (updated != null) {
                        onNavigateLocal(updated.id)
                    }
                }
            }
        }
    }

    fun doneShowLogInAlert(neverShowAgain: Boolean = false) {
        viewModelScope.launch {
            _showLogInAlert.update { false }
            if (neverShowAgain) {
                dataStoreManager.setShouldShowLogInRequiredAlert(false)
            }
        }
    }

    fun getHomeItemList(
        params: String? = null,
        forceRefreshSpotify: Boolean = false,
    ) {
        if (_homeItemList.value.isEmpty() && !hasAnySpotifyHomeData()) {
            loading.value = true
        }
        _homeListState.value = ListState.LOADING
        loadSpotifyHomeData(forceRefresh = forceRefreshSpotify)
        viewModelScope.launch {
            delay(350L)
            loadSpotifyTopArtists(forceRefresh = forceRefreshSpotify)
        }
        viewModelScope.launch {
            delay(600L)
            loadJioSaavnTrending(forceRefresh = forceRefreshSpotify)
        }
        viewModelScope.launch {
            delay(850L)
            loadAiRecommendations(forceRefresh = forceRefreshSpotify)
        }
        homeJob?.cancel()
        homeJob =
            viewModelScope.launch {
                language =
                    dataStoreManager.getString(SELECTED_LANGUAGE).first()
                        ?: SUPPORTED_LANGUAGE.codes.first()
                musicStreamingLanguage =
                    runCatching { dataStoreManager.musicLanguage.first() }.getOrDefault("auto")
                regionCode = dataStoreManager.location.first()
                val viewCountStr = getString(Res.string.view_count)
                val songStr = getString(Res.string.song)
                val newReleaseStr = getString(Res.string.new_release)
                val musicVideoStr = getString(Res.string.music_video)
                val chartKeyVal = dataStoreManager.chartKey.first()

                // Launch Home, Mood, Chart, and NewRelease in parallel without blocking Home behind slower secondary feeds
                launch {
                    homeRepository.getHomeData(params, viewCountStr, songStr)
                        .catch { e ->
                            Logger.e("HomeViewModel", "getHomeData failed: ${e.message}")
                            loading.value = false
                            _homeListState.value = ListState.IDLE
                            showSnackBarErrorState.emit(e.message ?: "Network error")
                        }
                        .collect { home ->
                            Logger.d("home size", "${home.data?.second?.size}")
                            when (home) {
                                is Resource.Success -> {
                                    _continuation.value = home.data?.first
                                    _homeItemList.value = filterCleanHomeItems(home.data?.second ?: listOf())
                                }

                                else -> {
                                    _continuation.value = null
                                    if (_homeItemList.value.isEmpty()) {
                                        _homeItemList.value = listOf()
                                    }
                                    home.message?.let { showSnackBarErrorState.emit(it) }
                                }
                            }
                            _homeListState.value =
                                if (continuation.value.isNullOrEmpty()) ListState.PAGINATION_EXHAUST else ListState.IDLE
                            regionCodeChart.value = dataStoreManager.chartKey.first()
                            dataStoreManager.cookie.first().let {
                                if (it != "") {
                                    _accountInfo.emit(
                                        Pair(
                                            dataStoreManager.getString("AccountName").first(),
                                            dataStoreManager.getString("AccountThumbUrl").first(),
                                        ),
                                    )
                                }
                            }
                            loading.value = false
                        }
                }
                launch {
                    homeRepository.getMoodAndMomentsData()
                        .catch { e -> Logger.w("Error", "getMoodAndMomentsData: ${e.message}") }
                        .collect { exploreMoodItem ->
                            _exploreMoodItem.value =
                                if (exploreMoodItem is Resource.Success) exploreMoodItem.data else null
                        }
                }
                launch {
                    homeRepository.getChartData(chartKeyVal)
                        .catch { e -> Logger.w("Error", "getChartData: ${e.message}") }
                        .collect { chart ->
                            _chart.value =
                                if (chart is Resource.Success) filterCleanChart(chart.data) else null
                        }
                }
                launch {
                    homeRepository.getNewRelease(newReleaseStr, musicVideoStr)
                        .catch { e -> Logger.w("Error", "getNewRelease: ${e.message}") }
                        .collect { newRelease ->
                            _newRelease.value =
                                if (newRelease is Resource.Success) {
                                    filterCleanHomeItems(newRelease.data ?: arrayListOf())
                                } else {
                                    arrayListOf()
                                }
                        }
                }
            }
    }

    fun getContinueHomeItem(continuation: String?) {
        viewModelScope.launch {
            if (continuation.isNullOrEmpty()) {
                _homeListState.value = ListState.PAGINATION_EXHAUST
                return@launch
            } else {
                log("Get more home item with continuation: $continuation")
                _homeListState.value = ListState.PAGINATING
                homeRepository
                    .getHomeDataContinue(
                        continuation,
                        getString(Res.string.view_count),
                        getString(Res.string.song),
                    ).collect { home ->
                        when (home) {
                            is Resource.Success -> {
                                _continuation.value = home.data?.first
                                val newItems = filterCleanHomeItems(home.data?.second ?: listOf())
                                _homeItemList.update { it + newItems }
                                if (home.data?.first.isNullOrEmpty()) {
                                    _homeListState.value = ListState.PAGINATION_EXHAUST
                                } else {
                                    _homeListState.value = ListState.IDLE
                                }
                            }

                            is Resource.Error -> {
                                _continuation.value = null
                                Logger.w(tag, "getContinueHomeItem: ${home.message}")
                                showSnackBarErrorState.emit(home.message ?: "Unknown error")
                                _homeListState.value = ListState.PAGINATION_EXHAUST
                            }
                        }
                    }
            }
        }
    }

    fun exploreChart(region: String) {
        viewModelScope.launch {
            loadingChart.value = true
            homeRepository
                .getChartData(
                    region,
                ).catch { e ->
                    Logger.e("HomeViewModel", "exploreChart failed: ${e.message}")
                    loadingChart.value = false
                }.collect { values ->
                    regionCodeChart.value = region
                    dataStoreManager.setChartKey(region)
                    when (values) {
                        is Resource.Success -> {
                            _chart.value = filterCleanChart(values.data)
                        }

                        else -> {
                            _chart.value = null
                        }
                    }
                    loadingChart.value = false
                }
        }
    }

    private fun isBollywoodOrVideo(content: com.manikandan.domain.data.model.home.Content?, musicLang: String = musicStreamingLanguage): Boolean {
        if (content == null) return false
        val title = content.title.lowercase()
        val desc = content.description?.lowercase().orEmpty()
        val album = content.album?.name?.lowercase().orEmpty()
        val videoType = content.videoType?.lowercase().orEmpty()

        // Filter Bollywood content only when user hasn't explicitly selected Hindi
        if (musicLang != "hi") {
            if (title.contains("bollywood") || desc.contains("bollywood") || album.contains("bollywood")) {
                return true
            }
            if (content.artists?.any { it.name.lowercase().contains("bollywood") } == true) {
                return true
            }
        }

        // Filter video songs (YouTube Music classifies standard audio tracks as ATV - Audio Track Video)
        if (videoType.isNotEmpty() && !videoType.contains("atv") && (videoType.contains("omv") || videoType.contains("ugc") || videoType.contains("video"))) {
            return true
        }

        // Filter video songs by title patterns
        val videoPatterns = listOf(
            "official video",
            "official music video",
            "music video",
            "video song",
            "full video",
            "visualizer",
            "lyric video",
            "performance video",
            "(video)",
            "[video]",
            "(mv)",
            "[mv]"
        )
        return videoPatterns.any { title.contains(it) }
    }

    private fun isBollywoodOrVideoShelf(shelfTitle: String, musicLang: String = musicStreamingLanguage): Boolean {
        val lower = shelfTitle.lowercase()
        val hasBollywood = if (musicLang != "auto" && musicLang != "hi") lower.contains("bollywood") else false
        return hasBollywood || lower.contains("music video") || lower == "videos"
    }

    private fun isQuickPicksHomeShelf(item: HomeItem): Boolean {
        val lower = item.title.lowercase().trim()
        if (lower in setOf("quick picks", "top picks", "song mixes", "விரைவுத் தேர்வுகள்", "गानों के मिक्स") ||
            lower.contains("quick pick") ||
            lower.contains("top pick")
        ) {
            return true
        }
        val tracksCount = item.contents.count { it?.videoId?.isNotBlank() == true }
        val playlistsCount = item.contents.count { it?.playlistId != null }
        return tracksCount >= 4 && playlistsCount == 0
    }

    private fun filterCleanHomeItems(items: List<HomeItem>): List<HomeItem> {
        return items.mapNotNull { item ->
            if (isQuickPicksHomeShelf(item)) {
                val valid = item.contents.filterNotNull().filter { it.title.isNotBlank() }
                if (valid.isEmpty()) null else item.copy(contents = valid)
            } else if (isBollywoodOrVideoShelf(item.title)) {
                null
            } else {
                val filteredContents = item.contents.filterNotNull().filter { content ->
                    !isBollywoodOrVideo(content)
                }
                if (filteredContents.isEmpty()) {
                    item.contents.filterNotNull().takeIf { it.isNotEmpty() }?.let { item.copy(contents = it) }
                } else {
                    item.copy(contents = filteredContents)
                }
            }
        }
    }

    private fun filterCleanChart(chart: Chart?): Chart? {
        if (chart == null) return null
        val filteredPlaylists = chart.listChartItem.mapNotNull { item ->
            val cleanPlaylists =
                if (musicStreamingLanguage != "auto" && musicStreamingLanguage != "hi") {
                    item.playlists.filterNotNull().filterNot { it.title.lowercase().contains("bollywood") }
                } else {
                    item.playlists
                }
            if (cleanPlaylists.isEmpty()) null else item.copy(playlists = cleanPlaylists)
        }
        return chart.copy(listChartItem = filteredPlaylists)
    }

    fun setParams(params: String?) {
        _params.value = params
    }

    override fun onCleared() {
        super.onCleared()
        homeJob?.cancel()
    }

    companion object {
        // Home params
        const val HOME_PARAMS_RELAX = "ggM8SgQIBxADSgQIBRABSgQICRABSgQIChABSgQIDRABSgQICBABSgQIBBABSgQIDhABSgQIAxABSgQIBhAB"
        const val HOME_PARAMS_SLEEP = "ggM8SgQIBxABSgQIBRADSgQICRABSgQIChABSgQIDRABSgQICBABSgQIBBABSgQIDhABSgQIAxABSgQIBhAB"
        const val HOME_PARAMS_ENERGIZE = "ggM8SgQIBxABSgQIBRABSgQICRADSgQIChABSgQIDRABSgQICBABSgQIBBABSgQIDhABSgQIAxABSgQIBhAB"
        const val HOME_PARAMS_SAD = "ggM8SgQIBxABSgQIBRABSgQICRABSgQIChADSgQIDRABSgQICBABSgQIBBABSgQIDhABSgQIAxABSgQIBhAB"
        const val HOME_PARAMS_ROMANCE = "ggM8SgQIBxABSgQIBRABSgQICRABSgQIChABSgQIDRADSgQICBABSgQIBBABSgQIDhABSgQIAxABSgQIBhAB"
        const val HOME_PARAMS_FEEL_GOOD = "ggM8SgQIBxABSgQIBRABSgQICRABSgQIChABSgQIDRABSgQICBADSgQIBBABSgQIDhABSgQIAxABSgQIBhAB"
        const val HOME_PARAMS_WORKOUT = "ggM8SgQIBxABSgQIBRABSgQICRABSgQIChABSgQIDRABSgQICBABSgQIBBADSgQIDhABSgQIAxABSgQIBhAB"
        const val HOME_PARAMS_PARTY = "ggM8SgQIBxABSgQIBRABSgQICRABSgQIChABSgQIDRABSgQICBABSgQIBBABSgQIDhADSgQIAxABSgQIBhAB"
        const val HOME_PARAMS_COMMUTE = "ggM8SgQIBxABSgQIBRABSgQICRABSgQIChABSgQIDRABSgQICBABSgQIBBABSgQIDhABSgQIAxADSgQIBhAB"
        const val HOME_PARAMS_FOCUS = "ggM8SgQIBxABSgQIBRABSgQICRABSgQIChABSgQIDRABSgQICBABSgQIBBABSgQIDhABSgQIAxABSgQIBhAD"
    }
}