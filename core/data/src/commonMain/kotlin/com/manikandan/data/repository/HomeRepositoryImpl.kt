package com.manikandan.data.repository

import com.manikandan.data.service.JioSaavnService
import com.manikandan.data.parser.parseChart
import com.manikandan.data.parser.parseGenreObject
import com.manikandan.data.parser.parseMixedContent
import com.manikandan.data.parser.parseMoodsMomentObject
import com.manikandan.data.parser.parseNewRelease
import com.manikandan.domain.data.model.browse.album.Track
import com.manikandan.domain.data.model.browse.artist.ResultPlaylist
import com.manikandan.domain.data.model.home.Content
import com.manikandan.domain.data.model.home.HomeItem
import com.manikandan.domain.data.model.home.chart.Artists
import com.manikandan.domain.data.model.home.chart.Chart
import com.manikandan.domain.data.model.home.chart.ChartItemPlaylist
import com.manikandan.domain.data.model.home.chart.ItemArtist
import com.manikandan.domain.data.model.mood.Mood
import com.manikandan.domain.data.model.mood.MoodItem
import com.manikandan.domain.data.model.mood.MoodSection
import com.manikandan.domain.data.model.mood.genre.GenreObject
import com.manikandan.domain.data.model.mood.moodmoments.MoodsMomentObject
import com.manikandan.domain.data.model.searchResult.playlists.PlaylistsResult
import com.manikandan.domain.data.model.searchResult.songs.Album
import com.manikandan.domain.data.model.searchResult.songs.Artist
import com.manikandan.domain.data.model.searchResult.songs.Thumbnail
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.repository.HomeRepository
import com.manikandan.common.SUPPORTED_MUSIC_LANGUAGE
import com.manikandan.domain.utils.Resource
import com.manikandan.kotlinytmusicscraper.YouTube
import com.manikandan.kotlinytmusicscraper.models.YouTubeLocale
import com.manikandan.logger.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

@Serializable
private data class CachedThumbnailDto(
    val height: Int = 0,
    val url: String = "",
    val width: Int = 0,
)

@Serializable
private data class CachedArtistDto(
    val id: String? = null,
    val name: String = "",
)

@Serializable
private data class CachedHomeContentDto(
    val albumId: String? = null,
    val albumName: String? = null,
    val artists: List<CachedArtistDto> = emptyList(),
    val description: String? = null,
    val isExplicit: Boolean? = null,
    val playlistId: String? = null,
    val browseId: String? = null,
    val thumbnails: List<CachedThumbnailDto> = emptyList(),
    val title: String = "",
    val videoId: String? = null,
    val views: String? = null,
    val durationSeconds: Int? = null,
    val radio: String? = null,
    val videoType: String? = null,
)

@Serializable
private data class CachedHomeItemDto(
    val contents: List<CachedHomeContentDto> = emptyList(),
    val title: String = "",
    val subtitle: String? = null,
    val thumbnail: List<CachedThumbnailDto>? = null,
    val channelId: String? = null,
)

@Serializable
private data class CachedHomeFeedDto(
    val continueParam: String? = null,
    val items: List<CachedHomeItemDto> = emptyList(),
)

@Serializable
private data class CachedChartArtistDto(
    val browseId: String = "",
    val rank: String = "",
    val subscribers: String = "",
    val thumbnails: List<CachedThumbnailDto> = emptyList(),
    val title: String = "",
    val trend: String = "",
)

@Serializable
private data class CachedChartPlaylistDto(
    val id: String = "",
    val author: String = "",
    val thumbnails: List<CachedThumbnailDto> = emptyList(),
    val title: String = "",
)

@Serializable
private data class CachedChartSectionDto(
    val title: String = "",
    val playlists: List<CachedChartPlaylistDto> = emptyList(),
)

@Serializable
private data class CachedChartDto(
    val artists: List<CachedChartArtistDto> = emptyList(),
    val sections: List<CachedChartSectionDto> = emptyList(),
)

/**
 * One resolved category cover plus when it was fetched.
 *
 * Kept with a timestamp because the cover is whatever playlist YouTube happened to rank first in
 * that category — it drifts, so a cached copy should expire rather than stick forever.
 */
@Serializable
private data class MoodArtwork(
    val url: String,
    val cachedAt: Long,
) {
    @OptIn(ExperimentalTime::class)
    fun isStale(): Boolean = Clock.System.now().toEpochMilliseconds() - cachedAt > MOOD_ARTWORK_TTL_MILLIS
}

private const val MOOD_ARTWORK_TTL_MILLIS = 7L * 24 * 60 * 60 * 1000

@OptIn(ExperimentalTime::class)
internal class HomeRepositoryImpl(
    private val dataStoreManager: DataStoreManager,
    private val youTube: YouTube,
) : HomeRepository {
    /**
     * Same posture as the Room converters: a cache written by an older build must not crash the
     * app after the model gains a field, so unknown keys are dropped rather than rejected.
     */
    private val moodJson =
        Json {
            ignoreUnknownKeys = true
        }

    private suspend fun ensureYouTubeContextReady() {
        if (youTube.visitorData.isNullOrBlank()) {
            val storedVd = runCatching { dataStoreManager.visitorData.firstOrNull() }.getOrNull().orEmpty()
            youTube.visitorData = storedVd.ifBlank { YouTube.DEFAULT_VISITOR_DATA }
        }
        if (youTube.cookie.isNullOrBlank()) {
            val storedCookie = runCatching { dataStoreManager.cookie.firstOrNull() }.getOrNull().orEmpty()
            if (storedCookie.isNotBlank()) {
                youTube.cookie = storedCookie
                runCatching { dataStoreManager.pageId.firstOrNull() }.getOrNull()?.takeIf { it.isNotBlank() }?.let {
                    youTube.pageId = it
                }
                runCatching { dataStoreManager.authUser.firstOrNull() }.getOrNull()?.let {
                    youTube.authUser = it
                }
            }
        }
        val location = runCatching { dataStoreManager.location.firstOrNull() }.getOrNull().orEmpty()
        val musicLanguage = runCatching { dataStoreManager.musicLanguage.firstOrNull() }.getOrNull().orEmpty()
        val language = runCatching { dataStoreManager.language.firstOrNull() }.getOrNull().orEmpty()
        if (location.isNotBlank() || musicLanguage.isNotBlank() || language.isNotBlank()) {
            val effectiveHl =
                if (musicLanguage.isNotBlank() && musicLanguage != "auto") {
                    musicLanguage
                } else if (language.length >= 2) {
                    language.substring(0..1)
                } else {
                    youTube.locale.hl
                }
            val effectiveGl =
                if (musicLanguage.isNotBlank() && musicLanguage != "auto") {
                    SUPPORTED_MUSIC_LANGUAGE.getDefaultRegionForCode(musicLanguage) ?: location.ifBlank { youTube.locale.gl }
                } else {
                    location.ifBlank { youTube.locale.gl }
                }
            youTube.locale = YouTubeLocale(gl = effectiveGl, hl = effectiveHl)
        }
    }

    private fun CachedThumbnailDto.toDomain() = Thumbnail(height = height, url = url, width = width)
    private fun Thumbnail.toDto() = CachedThumbnailDto(height = height, url = url, width = width)

    private fun CachedHomeItemDto.toDomain(): HomeItem =
        HomeItem(
            contents =
                contents.map { c ->
                    Content(
                        album = if (c.albumId != null || c.albumName != null) Album(id = c.albumId.orEmpty(), name = c.albumName.orEmpty()) else null,
                        artists = c.artists.map { Artist(id = it.id, name = it.name) },
                        description = c.description,
                        isExplicit = c.isExplicit,
                        playlistId = c.playlistId,
                        browseId = c.browseId,
                        thumbnails = c.thumbnails.map { it.toDomain() },
                        title = c.title,
                        videoId = c.videoId,
                        views = c.views,
                        durationSeconds = c.durationSeconds,
                        radio = c.radio,
                        videoType = c.videoType,
                    )
                },
            title = title,
            subtitle = subtitle,
            thumbnail = thumbnail?.map { it.toDomain() },
            channelId = channelId,
        )

    private fun HomeItem.toDto(): CachedHomeItemDto =
        CachedHomeItemDto(
            contents =
                contents.filterNotNull().map { c ->
                    CachedHomeContentDto(
                        albumId = c.album?.id,
                        albumName = c.album?.name,
                        artists = c.artists?.map { CachedArtistDto(id = it.id, name = it.name) } ?: emptyList(),
                        description = c.description,
                        isExplicit = c.isExplicit,
                        playlistId = c.playlistId,
                        browseId = c.browseId,
                        thumbnails = c.thumbnails.map { it.toDto() },
                        title = c.title,
                        videoId = c.videoId,
                        views = c.views,
                        durationSeconds = c.durationSeconds,
                        radio = c.radio,
                        videoType = c.videoType,
                    )
                },
            title = title,
            subtitle = subtitle,
            thumbnail = thumbnail?.map { it.toDto() },
            channelId = channelId,
        )

    private fun CachedChartDto.toDomain(): Chart =
        Chart(
            artists =
                Artists(
                    itemArtists =
                        ArrayList(
                            artists.map { a ->
                                ItemArtist(
                                    browseId = a.browseId,
                                    rank = a.rank,
                                    subscribers = a.subscribers,
                                    thumbnails = a.thumbnails.map { it.toDomain() },
                                    title = a.title,
                                    trend = a.trend,
                                )
                            },
                        ),
                    playlist = "",
                ),
            countries = null,
            listChartItem =
                sections.map { s ->
                    ChartItemPlaylist(
                        title = s.title,
                        playlists =
                            s.playlists.map { p ->
                                ResultPlaylist(
                                    id = p.id,
                                    author = p.author,
                                    thumbnails = p.thumbnails.map { it.toDomain() },
                                    title = p.title,
                                )
                            },
                    )
                },
        )

    private fun Chart.toDto(): CachedChartDto =
        CachedChartDto(
            artists =
                artists.itemArtists.map { a ->
                    CachedChartArtistDto(
                        browseId = a.browseId,
                        rank = a.rank,
                        subscribers = a.subscribers,
                        thumbnails = a.thumbnails.map { it.toDto() },
                        title = a.title,
                        trend = a.trend,
                    )
                },
            sections =
                listChartItem.map { s ->
                    CachedChartSectionDto(
                        title = s.title,
                        playlists =
                            s.playlists.map { p ->
                                CachedChartPlaylistDto(
                                    id = p.id,
                                    author = p.author,
                                    thumbnails = p.thumbnails.map { it.toDto() },
                                    title = p.title,
                                )
                            },
                    )
                },
        )

    override fun getHomeData(
        params: String?,
        viewString: String,
        songString: String,
    ): Flow<Resource<Pair<String?, List<HomeItem>>>> =
        flow {
            val cacheKey = "cache_yt_home_v1_${params ?: "all"}"
            val cached =
                runCatching {
                    dataStoreManager.getString(cacheKey).firstOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?.let { moodJson.decodeFromString<CachedHomeFeedDto>(it) }
                        ?.let { dto -> dto.continueParam to dto.items.map { it.toDomain() } }
                }.getOrNull()
            if (cached != null && cached.second.isNotEmpty()) {
                emit(Resource.Success(cached))
            }

            runCatching {
                ensureYouTubeContextReady()
                dataStoreManager.homeLimit.first()
                var homeResult = youTube.customQuery(browseId = "FEmusic_home", params = params)
                if (homeResult.isFailure && !youTube.cookie.isNullOrBlank()) {
                    // Fallback if stale session cookie breaks Home browse
                    homeResult = youTube.customQuery(browseId = "FEmusic_home", params = params, setLogin = false)
                }
                homeResult
                    .onSuccess { result ->
                        val sectionList =
                            result.contents
                                ?.singleColumnBrowseResultsRenderer
                                ?.tabs
                                ?.firstOrNull()
                                ?.tabRenderer
                                ?.content
                                ?.sectionListRenderer
                                ?: result.contents
                                    ?.twoColumnBrowseResultsRenderer
                                    ?.secondaryContents
                                    ?.sectionListRenderer
                                ?: result.contents?.sectionListRenderer

                        val firstBasicHeader =
                            sectionList
                                ?.contents
                                ?.firstOrNull()
                                ?.musicCarouselShelfRenderer
                                ?.header
                                ?.musicCarouselShelfBasicHeaderRenderer
                        val accountName =
                            firstBasicHeader
                                ?.strapline
                                ?.runs
                                ?.firstOrNull()
                                ?.text
                                .orEmpty()
                        val accountThumbUrl =
                            firstBasicHeader
                                ?.thumbnail
                                ?.musicThumbnailRenderer
                                ?.thumbnail
                                ?.thumbnails
                                ?.firstOrNull()
                                ?.url
                                ?.replace("s88", "s352")
                                .orEmpty()
                        if (accountName.isNotEmpty() && accountThumbUrl.isNotEmpty()) {
                            dataStoreManager.putString("AccountName", accountName)
                            dataStoreManager.putString("AccountThumbUrl", accountThumbUrl)
                        }

                        val continueParam =
                            sectionList
                                ?.continuations
                                ?.firstOrNull()
                                ?.nextContinuationData
                                ?.continuation
                        val parsed = parseMixedContent(sectionList?.contents, viewString, songString)
                        Logger.d("Repository", "List size: ${parsed.size}")
                        if (parsed.isNotEmpty()) {
                            runCatching {
                                dataStoreManager.putString(
                                    cacheKey,
                                    moodJson.encodeToString(CachedHomeFeedDto(continueParam, parsed.map { it.toDto() })),
                                )
                            }
                            if (cached == null || cached.second != parsed || cached.first != continueParam) {
                                emit(Resource.Success(continueParam to parsed))
                            }
                        } else if (cached == null || cached.second.isEmpty()) {
                            emit(Resource.Success(continueParam to parsed))
                        }
                    }.onFailure { error ->
                        if (cached == null || cached.second.isEmpty()) {
                            emit(Resource.Error<Pair<String?, List<HomeItem>>>(error.message.toString()))
                        }
                    }
            }.onFailure { e ->
                if (cached == null || cached.second.isEmpty()) {
                    emit(Resource.Error<Pair<String?, List<HomeItem>>>(e.message ?: "Network error"))
                }
            }
        }.flowOn(Dispatchers.IO)

    override fun getHomeDataContinue(
        continueParam: String,
        viewString: String,
        songString: String
    ): Flow<Resource<Pair<String?, List<HomeItem>>>> = flow {
        runCatching {
            ensureYouTubeContextReady()
            youTube
                .customQuery(browseId = "", continuation = continueParam)
                .onSuccess { response ->
                    val newContinueParam =
                        response.continuationContents
                            ?.sectionListContinuation
                            ?.continuations
                            ?.firstOrNull()
                            ?.nextContinuationData
                            ?.continuation
                    Logger.d("Repository", "continueParam: $continueParam")
                    val dataContinue =
                        response.continuationContents?.sectionListContinuation?.contents
                    val list =
                        parseMixedContent(
                            dataContinue,
                            viewString,
                            songString,
                        )
                    emit(Resource.Success(newContinueParam to list))
                }.onFailure {
                    emit(Resource.Error<Pair<String?, List<HomeItem>>>(it.message.toString()))
                }
        }.onFailure { e ->
            emit(Resource.Error<Pair<String?, List<HomeItem>>>(e.message ?: "Network error"))
        }
    }.flowOn(Dispatchers.IO)

    override fun getNewRelease(
        newReleaseString: String,
        musicVideoString: String,
    ): Flow<Resource<List<HomeItem>>> =
        flow {
            val cacheKey = "cache_yt_new_release_v1"
            val cached =
                runCatching {
                    dataStoreManager.getString(cacheKey).firstOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?.let { moodJson.decodeFromString<List<CachedHomeItemDto>>(it) }
                        ?.map { it.toDomain() }
                }.getOrNull()
            if (!cached.isNullOrEmpty()) {
                emit(Resource.Success(cached))
            }
            runCatching {
                ensureYouTubeContextReady()
                youTube
                    .newRelease()
                    .onSuccess { result ->
                        val parsed = parseNewRelease(result, newReleaseString, musicVideoString)
                        if (parsed.isNotEmpty()) {
                            runCatching {
                                dataStoreManager.putString(
                                    cacheKey,
                                    moodJson.encodeToString(parsed.map { it.toDto() }),
                                )
                            }
                            if (cached != parsed) {
                                emit(Resource.Success<List<HomeItem>>(parsed))
                            }
                        } else if (cached.isNullOrEmpty()) {
                            emit(Resource.Success<List<HomeItem>>(parsed))
                        }
                    }.onFailure { error ->
                        if (cached.isNullOrEmpty()) {
                            emit(Resource.Error<List<HomeItem>>(error.message.toString()))
                        }
                    }
            }.onFailure { e ->
                if (cached.isNullOrEmpty()) {
                    emit(Resource.Error<List<HomeItem>>(e.message ?: "Network error"))
                }
            }
        }.flowOn(Dispatchers.IO)

    override fun getChartData(countryCode: String): Flow<Resource<Chart>> =
        flow {
            val cacheKey = "cache_yt_chart_v1_$countryCode"
            val cached =
                runCatching {
                    dataStoreManager.getString(cacheKey).firstOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?.let { moodJson.decodeFromString<CachedChartDto>(it).toDomain() }
                }.getOrNull()
            if (cached != null && (cached.listChartItem.isNotEmpty() || cached.artists.itemArtists.isNotEmpty())) {
                emit(Resource.Success(cached))
            }
            runCatching {
                ensureYouTubeContextReady()
                val musicLang = runCatching { dataStoreManager.musicLanguage.first() }.getOrDefault("auto")
                val langRegion = SUPPORTED_MUSIC_LANGUAGE.getDefaultRegionForCode(musicLang)
                val effectiveCountry = if (countryCode == "ZZ" || countryCode.isEmpty()) {
                    langRegion ?: runCatching { dataStoreManager.location.first() }.getOrDefault("IN")
                } else {
                    countryCode
                }
                youTube
                    .customQuery("FEmusic_charts", country = effectiveCountry)
                    .onSuccess { result ->
                        val data =
                            result.contents
                                ?.singleColumnBrowseResultsRenderer
                                ?.tabs
                                ?.firstOrNull()
                                ?.tabRenderer
                                ?.content
                                ?.sectionListRenderer
                                ?: result.contents
                                    ?.twoColumnBrowseResultsRenderer
                                    ?.secondaryContents
                                    ?.sectionListRenderer
                                ?: result.contents?.sectionListRenderer
                        val chart = parseChart(data)
                        if (chart != null) {
                            runCatching {
                                dataStoreManager.putString(cacheKey, moodJson.encodeToString(chart.toDto()))
                            }
                            if (cached != chart) {
                                emit(Resource.Success<Chart>(chart))
                            }
                        } else if (cached == null) {
                            emit(Resource.Error<Chart>("Error"))
                        }
                    }.onFailure { error ->
                        if (cached == null) {
                            emit(Resource.Error<Chart>(error.message.toString()))
                        }
                    }
            }.onFailure { e ->
                if (cached == null) {
                    emit(Resource.Error<Chart>(e.message ?: "Network error"))
                }
            }
        }.flowOn(Dispatchers.IO)

    override fun getMoodAndMomentsData(): Flow<Resource<Mood>> =
        flow {
            // Serve the cached copy first so the grid paints instantly; the network result is
            // emitted right after and overwrites it. The category list changes about as often as
            // YouTube ships a new mood, so a stale frame costs nothing while a spinner does.
            val cached =
                dataStoreManager.moodAndGenresCache
                    .first()
                    ?.let { runCatching { moodJson.decodeFromString<Mood>(it) }.getOrNull() }
            if (cached != null) {
                emit(Resource.Success<Mood>(cached))
            }
            runCatching {
                youTube
                    .moodAndGenres()
                    .onSuccess { result ->
                        // Every section is kept, in the order YouTube sent it, under its own
                        // title. Indexing result[0]/result[1] used to break the moment a
                        // signed-in account got an extra "For you" section in front.
                        val sections =
                            result.map { section ->
                                MoodSection(
                                    title = section.title,
                                    items =
                                        section.items.map { item ->
                                            MoodItem(
                                                title = item.title,
                                                params = item.endpoint.params ?: "",
                                                stripeColor = item.stripeColor,
                                            )
                                        },
                                )
                            }
                        val mood = Mood(sections)
                        emit(Resource.Success<Mood>(mood))
                        dataStoreManager.setMoodAndGenresCache(moodJson.encodeToString(mood))
                    }.onFailure { e ->
                        // Already showing the cached copy — surfacing an error over it would
                        // replace working content with an error state.
                        if (cached == null) {
                            emit(Resource.Error<Mood>(e.message.toString()))
                        }
                    }
            }.onFailure { e ->
                if (cached == null) {
                    emit(Resource.Error<Mood>(e.message ?: "Network error"))
                }
            }
        }.flowOn(Dispatchers.IO)

    override fun getMoodCategoryArtwork(params: String): Flow<String?> =
        flow {
            val cache = readMoodArtworkCache()
            val hit = cache[params]
            if (hit != null && !hit.isStale()) {
                emit(hit.url)
                return@flow
            }
            val resolved =
                runCatching {
                    youTube
                        .customQuery(
                            browseId = "FEmusic_moods_and_genres_category",
                            params = params,
                        ).getOrNull()
                        ?.let { parseMoodsMomentObject(it) }
                        ?.items
                        ?.firstNotNullOfOrNull { section ->
                            section.contents
                                .firstNotNullOfOrNull { it.thumbnails?.lastOrNull()?.url }
                        }
                }.getOrNull()
            emit(resolved)
            if (resolved != null) {
                dataStoreManager.setMoodArtworkCache(
                    moodJson.encodeToString(
                        cache + (params to MoodArtwork(resolved, Clock.System.now().toEpochMilliseconds())),
                    ),
                )
            }
        }.flowOn(Dispatchers.IO)

    private suspend fun readMoodArtworkCache(): Map<String, MoodArtwork> =
        dataStoreManager.moodArtworkCache
            .first()
            ?.let { runCatching { moodJson.decodeFromString<Map<String, MoodArtwork>>(it) }.getOrNull() }
            .orEmpty()

    override fun getMoodData(params: String): Flow<Resource<MoodsMomentObject>> =
        flow {
            runCatching {
                youTube
                    .customQuery(
                        browseId = "FEmusic_moods_and_genres_category",
                        params = params,
                    ).onSuccess { result ->
                        val data = parseMoodsMomentObject(result)
                        if (data != null) {
                            emit(Resource.Success<MoodsMomentObject>(data))
                        } else {
                            emit(Resource.Error<MoodsMomentObject>("Error"))
                        }
                    }.onFailure { e ->
                        emit(Resource.Error<MoodsMomentObject>(e.message.toString()))
                    }
            }.onFailure { e ->
                emit(Resource.Error<MoodsMomentObject>(e.message ?: "Network error"))
            }
        }.flowOn(Dispatchers.IO)

    override fun getGenreData(params: String): Flow<Resource<GenreObject>> =
        flow {
            runCatching {
                youTube
                    .customQuery(
                        browseId = "FEmusic_moods_and_genres_category",
                        params = params,
                    ).onSuccess { result ->
                        val data = parseGenreObject(result)
                        if (data != null) {
                            emit(Resource.Success<GenreObject>(data))
                        } else {
                            emit(Resource.Error<GenreObject>("Error"))
                        }
                    }.onFailure { e ->
                        emit(Resource.Error<GenreObject>(e.message.toString()))
                    }
            }.onFailure { e ->
                emit(Resource.Error<GenreObject>(e.message ?: "Network error"))
            }
        }.flowOn(Dispatchers.IO)

    override fun getJioSaavnTrendingFeed(
        languageCode: String,
    ): Flow<Triple<List<Track>, List<PlaylistsResult>, List<ItemArtist>>> =
        flow {
            emit(JioSaavnService.getTrendingLaunchFeed(languageCode))
        }.flowOn(Dispatchers.IO)

    override fun getJioSaavnIndianPlaylists(languageKey: String): Flow<List<PlaylistsResult>> =
        flow {
            emit(JioSaavnService.getIndianLanguagePlaylists(languageKey))
        }.flowOn(Dispatchers.IO)
}