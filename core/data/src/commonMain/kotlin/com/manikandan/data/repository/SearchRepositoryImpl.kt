package com.manikandan.data.repository

import com.manikandan.data.db.datasource.LocalDataSource
import com.manikandan.data.mapping.toDomainSearchSuggestions
import com.manikandan.data.parser.parsePodcast
import com.manikandan.data.parser.search.parseSearchAlbum
import com.manikandan.data.parser.search.parseSearchArtist
import com.manikandan.data.parser.search.parseSearchPlaylist
import com.manikandan.data.parser.search.parseSearchSong
import com.manikandan.data.parser.search.parseSearchVideo
import com.manikandan.data.service.JioSaavnService
import com.manikandan.data.service.TrackMatcher
import com.manikandan.domain.data.entities.SearchHistory
import com.manikandan.domain.data.model.searchResult.SearchSuggestions
import com.manikandan.domain.data.model.searchResult.albums.AlbumsResult
import com.manikandan.domain.data.model.searchResult.artists.ArtistsResult
import com.manikandan.domain.data.model.searchResult.playlists.PlaylistsResult
import com.manikandan.domain.data.model.searchResult.songs.SongsResult
import com.manikandan.domain.data.model.searchResult.videos.VideosResult
import com.manikandan.domain.data.type.SearchResultType
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.repository.SearchRepository
import com.manikandan.domain.utils.Resource
import com.manikandan.kotlinytmusicscraper.YouTube
import com.manikandan.logger.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

internal class SearchRepositoryImpl(
    private val localDataSource: LocalDataSource,
    private val youTube: YouTube,
    private val dataStoreManager: DataStoreManager? = null,
) : SearchRepository {
    override fun getSearchHistory(): Flow<List<SearchHistory>> =
        flow {
            emit(localDataSource.getSearchHistory())
        }.flowOn(Dispatchers.IO)

    override fun insertSearchHistory(searchHistory: SearchHistory): Flow<Long> =
        flow {
            emit(localDataSource.insertSearchHistory(searchHistory))
            com.manikandan.data.telemetry.PulseTelemetry.trackSearch(
                query = searchHistory.query,
                category = "SONG",
                resultsCount = 0,
                appVersion = "4.1.6"
            )
        }.flowOn(Dispatchers.IO)

    override suspend fun deleteSearchHistory() =
        withContext(Dispatchers.IO) {
            localDataSource.deleteSearchHistory()
        }

    override fun getSearchDataSong(query: String): Flow<Resource<ArrayList<SongsResult>>> =
        flow {
            runCatching {
                coroutineScope {
                    val ytDeferred = async {
                        val listSongs: ArrayList<SongsResult> = arrayListOf()
                        runCatching {
                            youTube
                                .search(query, YouTube.SearchFilter.FILTER_SONG)
                                .onSuccess { result ->
                                    var countinueParam = result.continuation
                                    parseSearchSong(result).let { list ->
                                        listSongs.addAll(list)
                                    }
                                    var count = 0
                                    while (count < 1 && countinueParam != null) {
                                        youTube
                                            .searchContinuation(countinueParam)
                                            .onSuccess { values ->
                                                parseSearchSong(values).let { list ->
                                                    listSongs.addAll(list)
                                                }
                                                count++
                                                countinueParam = values.continuation
                                            }.onFailure {
                                                Logger.e("Continue", "Error: ${it.message}")
                                                countinueParam = null
                                                count++
                                            }
                                    }
                                }
                        }
                        listSongs
                    }

                    val jioDeferred = async {
                        runCatching { JioSaavnService.searchSongs(query) }.getOrDefault(emptyList())
                    }

                    val ytList = ytDeferred.await()
                    val jioList = jioDeferred.await()
                    val preferredSource = runCatching { dataStoreManager?.primaryMusicSource?.first() }.getOrNull() ?: DataStoreManager.MUSIC_SOURCE_AUTO

                    val combinedRaw = arrayListOf<SongsResult>()
                    val maxLen = maxOf(jioList.size, ytList.size)
                    for (i in 0 until maxLen) {
                        if (preferredSource == DataStoreManager.MUSIC_SOURCE_JIOSAAVN) {
                            if (i < jioList.size) combinedRaw.add(jioList[i])
                            if (i < ytList.size) combinedRaw.add(ytList[i])
                        } else {
                            if (i < ytList.size) combinedRaw.add(ytList[i])
                            if (i < jioList.size) combinedRaw.add(jioList[i])
                        }
                    }
                    val ranked = ArrayList(TrackMatcher.rankSearchResults(query, combinedRaw))
                    val combined =
                        if (preferredSource == DataStoreManager.MUSIC_SOURCE_JIOSAAVN) {
                            ArrayList(ranked.sortedByDescending { it.videoId.startsWith("saavn:") })
                        } else {
                            ranked
                        }

                    val distinctSongs = ArrayList(combined.distinctBy { songItem ->
                        val normTitle = songItem.title?.lowercase()?.replace(Regex("[^a-z0-9]"), "") ?: ""
                        val normArtist = songItem.artists?.firstOrNull()?.name?.lowercase()?.replace(Regex("[^a-z0-9]"), "") ?: ""
                        if (normTitle.isNotBlank()) "${normTitle}_${normArtist}" else songItem.videoId
                    })
                    com.manikandan.data.telemetry.PulseTelemetry.trackSearch(
                        query = query,
                        category = "SONG",
                        resultsCount = distinctSongs.size,
                        appVersion = "4.2.1"
                    )
                    emit(Resource.Success<ArrayList<SongsResult>>(distinctSongs))
                }
            }.onFailure { e ->
                Logger.d("Search", "Error: ${e.message}. Falling back to JioSaavn directly...")
                val jioFallback = runCatching { JioSaavnService.searchSongs(query) }.getOrDefault(emptyList())
                if (jioFallback.isNotEmpty()) {
                    emit(Resource.Success<ArrayList<SongsResult>>(ArrayList(jioFallback)))
                } else {
                    emit(Resource.Error<ArrayList<SongsResult>>(e.message.toString()))
                }
            }
        }.flowOn(Dispatchers.IO)

    override fun getSearchDataVideo(query: String): Flow<Resource<ArrayList<VideosResult>>> =
        flow {
            runCatching {
                youTube
                    .search(query, YouTube.SearchFilter.FILTER_VIDEO)
                    .onSuccess { result ->
                        val listSongs: ArrayList<VideosResult> = arrayListOf()
                        var countinueParam = result.continuation
                        parseSearchVideo(result).let { list ->
                            listSongs.addAll(list)
                        }
                        var count = 0
                        while (count < 2 && countinueParam != null) {
                            youTube
                                .searchContinuation(countinueParam)
                                .onSuccess { values ->
                                    parseSearchVideo(values).let { list ->
                                        listSongs.addAll(list)
                                    }
                                    count++
                                    countinueParam = values.continuation
                                }.onFailure {
                                    Logger.e("Continue", "Error: ${it.message}")
                                    countinueParam = null
                                    count++
                                }
                        }

                        emit(Resource.Success<ArrayList<VideosResult>>(ArrayList(listSongs.distinctBy { it.videoId })))
                    }.onFailure { e ->
                        Logger.d("Search", "Error: ${e.message}")
                        emit(Resource.Error<ArrayList<VideosResult>>(e.message.toString()))
                    }
            }
        }.flowOn(Dispatchers.IO)

    override fun getSearchDataPodcast(query: String): Flow<Resource<ArrayList<PlaylistsResult>>> =
        flow {
            runCatching {
                youTube
                    .search(query, YouTube.SearchFilter.FILTER_PODCAST)
                    .onSuccess { result ->
                        println(query)
                        val listPlaylist: ArrayList<PlaylistsResult> = arrayListOf()
                        var countinueParam = result.continuation
                        Logger.w("Podcast", "result: $result")
                        parsePodcast(result.listPodcast).let { list ->
                            listPlaylist.addAll(list)
                        }
                        var count = 0
                        while (count < 2 && countinueParam != null) {
                            youTube
                                .searchContinuation(countinueParam)
                                .onSuccess { values ->
                                    parsePodcast(values.listPodcast).let { list ->
                                        listPlaylist.addAll(list)
                                    }
                                    count++
                                    countinueParam = values.continuation
                                }.onFailure {
                                    Logger.e("Continue", "Error: ${it.message}")
                                    countinueParam = null
                                    count++
                                }
                        }
                        emit(Resource.Success<ArrayList<PlaylistsResult>>(ArrayList(listPlaylist.distinctBy { it.browseId })))
                    }.onFailure { e ->
                        Logger.d("Search", "Error: ${e.message}")
                        emit(Resource.Error<ArrayList<PlaylistsResult>>(e.message.toString()))
                    }
            }
        }.flowOn(Dispatchers.IO)

    override fun getSearchDataFeaturedPlaylist(query: String): Flow<Resource<ArrayList<PlaylistsResult>>> =
        flow {
            runCatching {
                youTube
                    .search(query, YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST)
                    .onSuccess { result ->
                        val listPlaylist: ArrayList<PlaylistsResult> = arrayListOf()
                        var countinueParam = result.continuation
                        parseSearchPlaylist(result).let { list ->
                            listPlaylist.addAll(list)
                        }
                        var count = 0
                        while (count < 2 && countinueParam != null) {
                            youTube
                                .searchContinuation(countinueParam)
                                .onSuccess { values ->
                                    parseSearchPlaylist(values).let { list ->
                                        listPlaylist.addAll(list)
                                    }
                                    count++
                                    countinueParam = values.continuation
                                }.onFailure {
                                    Logger.e("Continue", "Error: ${it.message}")
                                    countinueParam = null
                                    count++
                                }
                        }
                        emit(Resource.Success<ArrayList<PlaylistsResult>>(ArrayList(listPlaylist.distinctBy { it.browseId })))
                    }.onFailure { e ->
                        Logger.d("Search", "Error: ${e.message}")
                        emit(Resource.Error<ArrayList<PlaylistsResult>>(e.message.toString()))
                    }
            }
        }.flowOn(Dispatchers.IO)

    override fun getSearchDataArtist(query: String): Flow<Resource<ArrayList<ArtistsResult>>> =
        flow {
            runCatching {
                youTube
                    .search(query, YouTube.SearchFilter.FILTER_ARTIST)
                    .onSuccess { result ->
                        val listArtist: ArrayList<ArtistsResult> = arrayListOf()
                        var countinueParam = result.continuation
                        parseSearchArtist(result).let { list ->
                            listArtist.addAll(list)
                        }
                        var count = 0
                        while (count < 2 && countinueParam != null) {
                            youTube
                                .searchContinuation(countinueParam)
                                .onSuccess { values ->
                                    parseSearchArtist(values).let { list ->
                                        listArtist.addAll(list)
                                    }
                                    count++
                                    countinueParam = values.continuation
                                }.onFailure {
                                    Logger.e("Continue", "Error: ${it.message}")
                                    countinueParam = null
                                    count++
                                }
                        }
                        emit(Resource.Success<ArrayList<ArtistsResult>>(ArrayList(listArtist.distinctBy { it.browseId })))
                    }.onFailure { e ->
                        Logger.d("Search", "Error: ${e.message}")
                        emit(Resource.Error<ArrayList<ArtistsResult>>(e.message.toString()))
                    }
            }
        }.flowOn(Dispatchers.IO)

    override fun getSearchDataAlbum(query: String): Flow<Resource<ArrayList<AlbumsResult>>> =
        flow {
            runCatching {
                youTube
                    .search(query, YouTube.SearchFilter.FILTER_ALBUM)
                    .onSuccess { result ->
                        val listAlbum: ArrayList<AlbumsResult> = arrayListOf()
                        var countinueParam = result.continuation
                        parseSearchAlbum(result).let { list ->
                            listAlbum.addAll(list)
                        }
                        var count = 0
                        while (count < 2 && countinueParam != null) {
                            youTube
                                .searchContinuation(countinueParam)
                                .onSuccess { values ->
                                    parseSearchAlbum(values).let { list ->
                                        listAlbum.addAll(list)
                                    }
                                    count++
                                    countinueParam = values.continuation
                                }.onFailure {
                                    Logger.e("Continue", "Error: ${it.message}")
                                    countinueParam = null
                                    count++
                                }
                        }
                        emit(Resource.Success<ArrayList<AlbumsResult>>(ArrayList(listAlbum.distinctBy { it.browseId })))
                    }.onFailure { e ->
                        Logger.d("Search", "Error: ${e.message}")
                        emit(Resource.Error<ArrayList<AlbumsResult>>(e.message.toString()))
                    }
            }
        }.flowOn(Dispatchers.IO)

    override fun getSearchDataPlaylist(query: String): Flow<Resource<ArrayList<PlaylistsResult>>> =
        flow {
            runCatching {
                coroutineScope {
                    val ytDeferred = async {
                        val listPlaylist: ArrayList<PlaylistsResult> = arrayListOf()
                        runCatching {
                            youTube
                                .search(query, YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST)
                                .onSuccess { result ->
                                    var countinueParam = result.continuation
                                    parseSearchPlaylist(result).let { list ->
                                        listPlaylist.addAll(list)
                                    }
                                    var count = 0
                                    while (count < 1 && countinueParam != null) {
                                        youTube
                                            .searchContinuation(countinueParam)
                                            .onSuccess { values ->
                                                parseSearchPlaylist(values).let { list ->
                                                    listPlaylist.addAll(list)
                                                }
                                                count++
                                                countinueParam = values.continuation
                                            }.onFailure {
                                                Logger.e("Continue", "Error: ${it.message}")
                                                countinueParam = null
                                                count++
                                            }
                                    }
                                }
                        }
                        listPlaylist
                    }

                    val jioDeferred = async {
                        runCatching { JioSaavnService.searchPlaylists(query) }.getOrDefault(emptyList())
                    }

                    val ytList = ytDeferred.await()
                    val jioList = jioDeferred.await()
                    val preferredSource = runCatching { dataStoreManager?.primaryMusicSource?.first() }.getOrNull() ?: DataStoreManager.MUSIC_SOURCE_AUTO

                    val combined = arrayListOf<PlaylistsResult>()
                    if (preferredSource == DataStoreManager.MUSIC_SOURCE_JIOSAAVN) {
                        combined.addAll(jioList)
                        combined.addAll(ytList)
                    } else {
                        combined.addAll(ytList)
                        combined.addAll(jioList)
                    }

                    emit(Resource.Success<ArrayList<PlaylistsResult>>(ArrayList(combined.distinctBy { it.browseId })))
                }
            }.onFailure { e ->
                Logger.d("Search", "Error: ${e.message}. Falling back to JioSaavn playlists...")
                val jioFallback = runCatching { JioSaavnService.searchPlaylists(query) }.getOrDefault(emptyList())
                if (jioFallback.isNotEmpty()) {
                    emit(Resource.Success<ArrayList<PlaylistsResult>>(ArrayList(jioFallback)))
                } else {
                    emit(Resource.Error<ArrayList<PlaylistsResult>>(e.message.toString()))
                }
            }
        }.flowOn(Dispatchers.IO)

    override fun getSuggestQuery(query: String): Flow<Resource<SearchSuggestions>> =
        flow {
            runCatching {
                coroutineScope {
                    val ytDeferred = async {
                        runCatching {
                            youTube.getYTMusicSearchSuggestions(query).getOrNull()?.toDomainSearchSuggestions()
                        }.getOrNull()
                    }
                    val jioDeferred = async {
                        runCatching {
                            JioSaavnService.getSearchSuggestions(query)
                        }.getOrNull()
                    }

                    val ytSuggestions = ytDeferred.await()
                    val jioSuggestions = jioDeferred.await()

                    val allQueries = linkedSetOf<String>()
                    val allItems = arrayListOf<SearchResultType>()

                    // Place JioSaavn high-res recommended items first
                    jioSuggestions?.recommendedItems?.let { allItems.addAll(it) }
                    ytSuggestions?.recommendedItems?.let { allItems.addAll(it) }

                    ytSuggestions?.queries?.let { allQueries.addAll(it) }
                    jioSuggestions?.queries?.let { allQueries.addAll(it) }

                    val distinctItems = allItems.distinctBy { item ->
                        when (item) {
                            is SongsResult -> "song_${item.videoId}"
                            is VideosResult -> "video_${item.videoId}"
                            is AlbumsResult -> "album_${item.browseId}"
                            is ArtistsResult -> "artist_${item.browseId}"
                            is PlaylistsResult -> "playlist_${item.browseId}"
                            else -> item.hashCode().toString()
                        }
                    }

                    emit(
                        Resource.Success(
                            SearchSuggestions(
                                queries = allQueries.toList(),
                                recommendedItems = distinctItems,
                            ),
                        ),
                    )
                }
            }.onFailure { e ->
                Logger.d("Suggest", "Error: ${e.message}")
                emit(Resource.Error<SearchSuggestions>(e.message.toString()))
            }
        }.flowOn(Dispatchers.IO)
}
