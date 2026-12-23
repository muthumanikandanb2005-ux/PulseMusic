package com.manikandan.data.repository

import com.manikandan.data.db.datasource.LocalDataSource
import com.manikandan.data.parser.OnlinePlaylistFetcher
import com.manikandan.data.service.JioSaavnService
import com.manikandan.data.service.SpotifyTrackCache
import com.manikandan.domain.extension.upgradeArtworkUrl
import com.manikandan.domain.utils.toSongEntity
import com.manikandan.spotify.model.response.spotify.SpotifyImage
import com.manikandan.spotify.model.response.spotify.SpotifyTrackItem
import com.manikandan.data.extension.getFullDataFromDB
import com.manikandan.data.mapping.toListTrack
import com.manikandan.data.mapping.toTrack
import com.manikandan.data.mapping.toYouTubeWatchEndpoint
import com.manikandan.data.parser.parseLibraryPlaylist
import com.manikandan.data.parser.parseNextLibraryPlaylist
import com.manikandan.data.parser.parsePlaylistData
import com.manikandan.data.parser.parseShelfLibraryPlaylist
import com.manikandan.kotlinytmusicscraper.models.SectionListRenderer
import com.manikandan.kotlinytmusicscraper.models.getContinuation
import com.manikandan.kotlinytmusicscraper.models.response.BrowseResponse
import com.manikandan.kotlinytmusicscraper.parser.fromPlaylistContinuationToTracks
import com.manikandan.kotlinytmusicscraper.parser.getContinuePlaylistContinuation
import com.manikandan.domain.data.entities.ArtistEntity
import com.manikandan.domain.data.entities.LocalPlaylistEntity
import com.manikandan.domain.data.entities.PlaylistEntity
import com.manikandan.domain.data.entities.SetVideoIdEntity
import com.manikandan.domain.data.entities.SongEntity
import com.manikandan.domain.data.entities.YourYouTubePlaylistList
import com.manikandan.spotify.Spotify
import com.manikandan.domain.data.model.browse.album.Track
import com.manikandan.domain.data.model.browse.playlist.Author
import com.manikandan.domain.data.model.browse.playlist.PlaylistBrowse
import com.manikandan.domain.data.model.home.IndianLanguagesCatalog
import com.manikandan.domain.data.model.home.chart.ItemArtist
import com.manikandan.domain.data.model.searchResult.playlists.PlaylistsResult
import com.manikandan.domain.data.model.searchResult.songs.Thumbnail
import com.manikandan.domain.data.type.ChartItem
import com.manikandan.domain.data.type.PlaylistType
import com.manikandan.domain.extension.now
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.repository.PlaylistRepository
import com.manikandan.domain.utils.Resource
import com.manikandan.domain.utils.isRadioMix
import com.manikandan.domain.utils.toTrack
import com.manikandan.kotlinytmusicscraper.YouTube
import com.manikandan.kotlinytmusicscraper.models.MusicShelfRenderer
import com.manikandan.kotlinytmusicscraper.models.SongItem
import com.manikandan.kotlinytmusicscraper.models.WatchEndpoint
import com.manikandan.kotlinytmusicscraper.pages.NextPage
import com.manikandan.kotlinytmusicscraper.parser.getPlaylistContinuation
import com.manikandan.kotlinytmusicscraper.parser.getPlaylistRadioEndpoint
import com.manikandan.kotlinytmusicscraper.parser.getPlaylistShuffleEndpoint
import com.manikandan.logger.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class CachedPlaylistItemDto(
    val author: String = "",
    val browseId: String = "",
    val category: String = "",
    val itemCount: String = "",
    val resultType: String = "Playlist",
    val thumbUrl: String? = null,
    val thumbWidth: Int = 640,
    val thumbHeight: Int = 640,
    val title: String = "",
)

@Serializable
private data class CachedRecentTrackDto(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val thumbnail: String? = null,
    val playedAt: String? = null,
    val albumName: String? = null,
    val albumId: String? = null,
    val durationSeconds: Int = 0,
)

@Serializable
private data class CachedWatchEndpointDto(
    val videoId: String? = null,
    val playlistId: String? = null,
    val params: String? = null,
)

@Serializable
private data class CachedPlaylistBrowseDto(
    val authorId: String = "",
    val authorName: String = "",
    val description: String? = null,
    val duration: String = "",
    val durationSeconds: Int = 0,
    val id: String = "",
    val privacy: String = "PUBLIC",
    val thumbnails: List<CachedThumbnailItemDto> = emptyList(),
    val title: String = "",
    val trackCount: Int = 0,
    val tracks: List<Track> = emptyList(),
    val year: String = "",
    val shuffleEndpoint: CachedWatchEndpointDto? = null,
    val radioEndpoint: CachedWatchEndpointDto? = null,
    val continuation: String? = null,
)

@Serializable
private data class CachedThumbnailItemDto(
    val height: Int = 0,
    val width: Int = 0,
    val url: String = "",
)

@Serializable
private data class CachedTopArtistDto(
    val browseId: String = "",
    val rank: String = "",
    val subscribers: String = "",
    val thumbUrl: String? = null,
    val title: String = "",
    val trend: String = "",
)

internal class PlaylistRepositoryImpl(
    private val dataStoreManager: DataStoreManager,
    private val localDataSource: LocalDataSource,
    private val youTube: YouTube,
    private val spotify: Spotify = Spotify(),
) : PlaylistRepository {
    private val cacheJson = Json { ignoreUnknownKeys = true }

    private suspend fun seedSpotifySessionFromDataStore(spdc: String) {
        if (spdc.isBlank()) return
        val personal = runCatching { dataStoreManager.spotifyPersonalToken.first() }.getOrDefault("")
        val client = runCatching { dataStoreManager.spotifyClientToken.first() }.getOrDefault("")
        val exp = runCatching { dataStoreManager.spotifyPersonalTokenExpires.first() }.getOrDefault(0L)
        if (personal.isNotBlank() && client.isNotBlank() && exp > 0L) {
            spotify.seedSessionFromCache(spdc, personal, client, exp)
        }
    }

    private suspend fun loadCachedPlaylists(key: String): List<PlaylistsResult>? =
        runCatching {
            val raw = dataStoreManager.getString(key).firstOrNull()?.takeIf { it.isNotBlank() } ?: return@runCatching null
            cacheJson.decodeFromString<List<CachedPlaylistItemDto>>(raw).map { dto ->
                PlaylistsResult(
                    author = dto.author,
                    browseId = dto.browseId,
                    category = dto.category,
                    itemCount = dto.itemCount,
                    resultType = dto.resultType,
                    thumbnails = dto.thumbUrl?.let {
                        listOf(Thumbnail(width = dto.thumbWidth, height = dto.thumbHeight, url = upgradeArtworkUrl(it) ?: it))
                    } ?: emptyList(),
                    title = dto.title,
                )
            }.takeIf { it.isNotEmpty() }
        }.getOrNull()

    private suspend fun saveCachedPlaylists(key: String, list: List<PlaylistsResult>) {
        if (list.isEmpty()) return
        runCatching {
            val dtos = list.map { item ->
                val bestThumb = item.thumbnails.maxByOrNull { it.width.toLong() * it.height.toLong() } ?: item.thumbnails.firstOrNull()
                CachedPlaylistItemDto(
                    author = item.author,
                    browseId = item.browseId,
                    category = item.category,
                    itemCount = item.itemCount,
                    resultType = item.resultType,
                    thumbUrl = bestThumb?.url,
                    thumbWidth = bestThumb?.width ?: 640,
                    thumbHeight = bestThumb?.height ?: 640,
                    title = item.title,
                )
            }
            dataStoreManager.putString(key, cacheJson.encodeToString(dtos))
        }
    }

    private suspend fun loadCachedRecentTracks(key: String): List<com.manikandan.domain.data.model.spotify.SpotifyRecentTrack>? =
        runCatching {
            val raw = dataStoreManager.getString(key).firstOrNull()?.takeIf { it.isNotBlank() } ?: return@runCatching null
            cacheJson.decodeFromString<List<CachedRecentTrackDto>>(raw).map { dto ->
                com.manikandan.domain.data.model.spotify.SpotifyRecentTrack(
                    id = dto.id,
                    title = dto.title,
                    artist = dto.artist,
                    thumbnail = upgradeArtworkUrl(dto.thumbnail),
                    playedAt = dto.playedAt,
                    albumName = dto.albumName,
                    albumId = dto.albumId,
                    durationSeconds = dto.durationSeconds,
                )
            }.takeIf { it.isNotEmpty() }
        }.getOrNull()

    private suspend fun saveCachedRecentTracks(key: String, list: List<com.manikandan.domain.data.model.spotify.SpotifyRecentTrack>) {
        if (list.isEmpty()) return
        runCatching {
            val dtos = list.map { t ->
                CachedRecentTrackDto(
                    id = t.id,
                    title = t.title,
                    artist = t.artist,
                    thumbnail = t.thumbnail,
                    playedAt = t.playedAt,
                    albumName = t.albumName,
                    albumId = t.albumId,
                    durationSeconds = t.durationSeconds,
                )
            }
            dataStoreManager.putString(key, cacheJson.encodeToString(dtos))
        }
    }

    private suspend fun warmTrackCacheFromRecent(tracks: List<com.manikandan.domain.data.model.spotify.SpotifyRecentTrack>) {
        val mapped = tracks.filter { it.id.isNotBlank() && it.title.isNotBlank() }.map { r ->
            val cleanId = r.id.removePrefix("sp_track:")
            val artists = r.artist.split(",").mapNotNull { part ->
                part.trim().takeIf { it.isNotEmpty() }?.let {
                    com.manikandan.domain.data.model.searchResult.songs.Artist(id = "", name = it)
                }
            }
            Track(
                album = com.manikandan.domain.data.model.searchResult.songs.Album(
                    id = r.albumId.orEmpty(),
                    name = r.albumName.orEmpty(),
                ),
                artists = artists,
                duration = if (r.durationSeconds > 0) "${r.durationSeconds / 60}:${(r.durationSeconds % 60).toString().padStart(2, '0')}" else "",
                durationSeconds = r.durationSeconds,
                isAvailable = true,
                isExplicit = false,
                likeStatus = null,
                thumbnails = r.thumbnail?.let { listOf(Thumbnail(height = 640, width = 640, url = it)) } ?: emptyList(),
                title = r.title,
                videoId = "sp_track:$cleanId",
                videoType = "Song",
                category = "SONG",
                feedbackTokens = null,
                resultType = "Song",
                year = "",
            )
        }
        if (mapped.isNotEmpty()) SpotifyTrackCache.putAll(mapped)
    }
    override fun getAllPlaylists(limit: Int): Flow<List<PlaylistEntity>> =
        flow {
            emit(localDataSource.getAllPlaylists(limit))
        }.flowOn(Dispatchers.IO)

    override fun getPlaylist(id: String): Flow<PlaylistEntity?> =
        flow {
            emit(localDataSource.getPlaylist(id))
        }.flowOn(Dispatchers.IO)

    override fun getLikedPlaylists(): Flow<List<PlaylistEntity>> =
        flow {
            emit(
                getFullDataFromDB { limit, offset ->
                    localDataSource.getLikedPlaylists(limit, offset)
                },
            )
        }.flowOn(Dispatchers.IO)

    override suspend fun insertPlaylist(playlistEntity: PlaylistEntity) =
        withContext(Dispatchers.IO) { localDataSource.insertPlaylist(playlistEntity) }

    override suspend fun insertAndReplacePlaylist(playlistEntity: PlaylistEntity) =
        withContext(Dispatchers.IO) {
            val oldPlaylist = getPlaylist(playlistEntity.id).firstOrNull()
            if (oldPlaylist != null) {
                localDataSource.insertAndReplacePlaylist(
                    playlistEntity.copy(
                        downloadState = oldPlaylist.downloadState,
                        liked = oldPlaylist.liked,
                    ),
                )
            } else {
                localDataSource.insertAndReplacePlaylist(playlistEntity)
            }
        }

    override suspend fun insertRadioPlaylist(playlistEntity: PlaylistEntity) =
        withContext(Dispatchers.IO) { localDataSource.insertRadioPlaylist(playlistEntity) }

    override suspend fun updatePlaylistLiked(
        playlistId: String,
        likeStatus: Int,
    ) = withContext(Dispatchers.Main) {
        localDataSource.updatePlaylistLiked(
            likeStatus,
            playlistId,
        )
    }

    override suspend fun updatePlaylistInLibrary(
        inLibrary: LocalDateTime,
        playlistId: String,
    ) = withContext(Dispatchers.Main) {
        localDataSource.updatePlaylistInLibrary(
            inLibrary,
            playlistId,
        )
    }

    override suspend fun updatePlaylistDownloadState(
        playlistId: String,
        downloadState: Int,
    ) = withContext(Dispatchers.Main) {
        localDataSource.updatePlaylistDownloadState(
            downloadState,
            playlistId,
        )
    }

    override fun getAllDownloadedPlaylist(): Flow<List<PlaylistType>> =
        flow { emit(localDataSource.getAllDownloadedPlaylist()) }.flowOn(Dispatchers.IO)

    override fun getAllDownloadingPlaylist(): Flow<List<PlaylistType>> =
        flow { emit(localDataSource.getAllDownloadingPlaylist()) }.flowOn(Dispatchers.IO)

    private suspend fun insertSetVideoId(setVideoId: SetVideoIdEntity) = withContext(Dispatchers.IO) { localDataSource.insertSetVideoId(setVideoId) }

    override fun getRadio(
        radioId: String,
        defaultDescription: String,
        radioString: String,
        viewString: String,
        originalTrack: SongEntity?,
        artist: ArtistEntity?,
    ): Flow<Resource<Pair<PlaylistBrowse, String?>>> =
        if (radioId.isRadioMix()) {
            getRDATRadioData(radioId, viewString)
        } else {
            flow {
                runCatching {
                    youTube
                        .next(endpoint = WatchEndpoint(playlistId = radioId))
                        .onSuccess { next ->
                            Logger.w("Radio", "Title: ${next.title}")
                            val data: ArrayList<SongItem> = arrayListOf()
                            data.addAll(next.items)
                            var continuation = next.continuation
                            Logger.w("Radio", "data: ${data.size}")
                            var count = 0
                            while (continuation != null && count < 3) {
                                youTube
                                    .next(
                                        endpoint = WatchEndpoint(playlistId = radioId),
                                        continuation = continuation,
                                    ).onSuccess { nextContinue ->
                                        data.addAll(nextContinue.items)
                                        continuation = nextContinue.continuation
                                        if (data.size >= 50) {
                                            count = 3
                                        }
                                        Logger.w("Radio", "data: ${data.size}")
                                        count++
                                    }.onFailure {
                                        count = 3
                                    }
                            }
                            val listTrackResult = data.toListTrack()
                            if (originalTrack != null) {
                                listTrackResult.add(0, originalTrack.toTrack())
                            }
                            Logger.w("Repository", "data: ${data.size}")
                            val playlistBrowse =
                                PlaylistBrowse(
                                    author = Author(id = "", name = "YouTube Music"),
                                    description =
                                    defaultDescription,
                                    duration = "",
                                    durationSeconds = 0,
                                    id = radioId,
                                    privacy = "PRIVATE",
                                    thumbnails =
                                        listOf(
                                            Thumbnail(
                                                544,
                                                originalTrack?.thumbnails ?: artist?.thumbnails ?: "",
                                                544,
                                            ),
                                        ),
                                    title = "${originalTrack?.title ?: artist?.name} $radioString",
                                    trackCount = listTrackResult.size,
                                    tracks = listTrackResult,
                                    year = now().year.toString(),
                                )
                            Logger.w("Repository", "playlistBrowse: $playlistBrowse")
                            emit(Resource.Success<Pair<PlaylistBrowse, String?>>(Pair(playlistBrowse, continuation)))
                        }.onFailure { exception ->
                            exception.printStackTrace()
                            emit(Resource.Error<Pair<PlaylistBrowse, String?>>(exception.message.toString()))
                        }
                }
            }.flowOn(Dispatchers.IO)
        }

    private suspend fun ensureYouTubeAuthHydrated() {
        if (youTube.visitorData.isNullOrBlank()) {
            val storedVd = runCatching { dataStoreManager.visitorData.firstOrNull() }.getOrNull().orEmpty()
            youTube.visitorData = storedVd.ifBlank { YouTube.DEFAULT_VISITOR_DATA }
        }
        if (!youTube.cookie.isNullOrBlank()) return
        val storedCookie = runCatching { dataStoreManager.cookie.first() }.getOrDefault("")
        if (storedCookie.isNotBlank()) {
            youTube.cookie = storedCookie
            runCatching { dataStoreManager.pageId.first() }.getOrNull()?.takeIf { it.isNotBlank() }?.let {
                youTube.pageId = it
            }
            runCatching { dataStoreManager.authUser.first() }.getOrNull()?.let {
                youTube.authUser = it
            }
        } else {
            runCatching { localDataSource.getUsedGoogleAccount() }.getOrNull()?.let { acc ->
                val cache = acc.cache
                if (!cache.isNullOrBlank()) {
                    youTube.cookie = cache
                    youTube.pageId = acc.pageId
                    youTube.authUser = acc.authUser
                }
            }
        }
    }

    private suspend fun queryPlaylistWithFallback(browseId: String): Result<BrowseResponse> {
        val authed = youTube.customQuery(browseId = browseId, setLogin = true)
        val authedBody = authed.getOrNull()
        val hasAuthedTracks = authedBody != null && !extractPlaylistShelfContents(authedBody).isNullOrEmpty()
        if (hasAuthedTracks) return authed

        if (!browseId.startsWith("FEmusic") && !youTube.cookie.isNullOrBlank()) {
            val anon = youTube.customQuery(browseId = browseId, setLogin = false)
            val anonBody = anon.getOrNull()
            if (anonBody != null && !extractPlaylistShelfContents(anonBody).isNullOrEmpty()) {
                return anon
            }
            if (authed.isFailure && anon.isSuccess) return anon
        }
        return authed
    }

    private fun cachePlaylistKey(playlistId: String): String =
        playlistId.removePrefix("VL").replace(":", "_")

    private suspend fun loadCachedPlaylistBrowse(playlistId: String): Pair<PlaylistBrowse, String?>? =
        runCatching {
            val cleanId = playlistId.removePrefix("VL")
            val cacheKeyId = cachePlaylistKey(playlistId)
            val raw =
                (
                    dataStoreManager.getString("${CACHE_YT_PLAYLIST_BROWSE_PREFIX}$cacheKeyId").firstOrNull()
                        ?: dataStoreManager.getString("${CACHE_YT_PLAYLIST_BROWSE_PREFIX}$cleanId").firstOrNull()
                    )
                    ?.takeIf { it.isNotBlank() }
                    ?: return@runCatching null
            val dto = cacheJson.decodeFromString<CachedPlaylistBrowseDto>(raw)
            if (dto.tracks.isEmpty() && dto.title.isBlank()) return@runCatching null
            val browse =
                PlaylistBrowse(
                    author = Author(id = dto.authorId, name = dto.authorName),
                    description = dto.description,
                    duration = dto.duration,
                    durationSeconds = dto.durationSeconds,
                    id = dto.id.ifBlank { cleanId },
                    privacy = dto.privacy,
                    thumbnails =
                        dto.thumbnails.map {
                            Thumbnail(
                                height = it.height,
                                width = it.width,
                                url = upgradeArtworkUrl(it.url) ?: it.url,
                            )
                        },
                    title = dto.title,
                    trackCount = dto.trackCount,
                    tracks = dto.tracks,
                    year = dto.year,
                    shuffleEndpoint =
                        dto.shuffleEndpoint?.let {
                            com.manikandan.domain.data.model.streams.YouTubeWatchEndpoint(
                                videoId = it.videoId,
                                playlistId = it.playlistId,
                                params = it.params,
                            )
                        },
                    radioEndpoint =
                        dto.radioEndpoint?.let {
                            com.manikandan.domain.data.model.streams.YouTubeWatchEndpoint(
                                videoId = it.videoId,
                                playlistId = it.playlistId,
                                params = it.params,
                            )
                        },
                )
            browse to dto.continuation
        }.getOrNull()

    private suspend fun saveCachedPlaylistBrowse(
        playlistId: String,
        browse: PlaylistBrowse,
        continuation: String?,
    ) {
        if (browse.tracks.isEmpty()) return
        runCatching {
            val cleanId = cachePlaylistKey(playlistId)
            val dto =
                CachedPlaylistBrowseDto(
                    authorId = browse.author.id,
                    authorName = browse.author.name,
                    description = browse.description,
                    duration = browse.duration,
                    durationSeconds = browse.durationSeconds,
                    id = browse.id.ifBlank { cleanId },
                    privacy = browse.privacy,
                    thumbnails = browse.thumbnails.map { CachedThumbnailItemDto(it.height, it.width, it.url) },
                    title = browse.title,
                    trackCount = browse.trackCount,
                    tracks = browse.tracks.take(150),
                    year = browse.year,
                    shuffleEndpoint =
                        browse.shuffleEndpoint?.let {
                            CachedWatchEndpointDto(it.videoId, it.playlistId, it.params)
                        },
                    radioEndpoint =
                        browse.radioEndpoint?.let {
                            CachedWatchEndpointDto(it.videoId, it.playlistId, it.params)
                        },
                    continuation = continuation,
                )
            dataStoreManager.putString("${CACHE_YT_PLAYLIST_BROWSE_PREFIX}$cleanId", cacheJson.encodeToString(dto))
            val lruRaw = dataStoreManager.getString(CACHE_YT_PLAYLIST_LRU_KEY).firstOrNull()?.takeIf { it.isNotBlank() }
            val currentLru =
                lruRaw?.let { runCatching { cacheJson.decodeFromString<List<String>>(it) }.getOrNull() }.orEmpty()
            val updatedLru = (listOf(cleanId) + currentLru.filterNot { it == cleanId })
            updatedLru.drop(20).forEach { evicted ->
                dataStoreManager.putString("${CACHE_YT_PLAYLIST_BROWSE_PREFIX}$evicted", "")
            }
            dataStoreManager.putString(CACHE_YT_PLAYLIST_LRU_KEY, cacheJson.encodeToString(updatedLru.take(20)))
        }
    }

    private fun extractPlaylistShelfContents(result: BrowseResponse): List<MusicShelfRenderer.Content>? {
        val secondaryContents =
            result.contents
                ?.twoColumnBrowseResultsRenderer
                ?.secondaryContents
                ?.sectionListRenderer
                ?.contents
        val singleTabContents =
            result.contents
                ?.singleColumnBrowseResultsRenderer
                ?.tabs
                ?.firstOrNull()
                ?.tabRenderer
                ?.content
                ?.sectionListRenderer
                ?.contents
        val twoColTabContents =
            result.contents
                ?.twoColumnBrowseResultsRenderer
                ?.tabs
                ?.firstOrNull()
                ?.tabRenderer
                ?.content
                ?.sectionListRenderer
                ?.contents
        val rootContents = result.contents?.sectionListRenderer?.contents

        for (sections in listOfNotNull(secondaryContents, singleTabContents, twoColTabContents, rootContents)) {
            for (section in sections) {
                section.musicPlaylistShelfRenderer?.contents?.takeIf { it.isNotEmpty() }?.let { return it }
                section.musicShelfRenderer?.contents?.takeIf { it.isNotEmpty() }?.let { return it }
                section.itemSectionRenderer?.contents?.forEach { sub ->
                    sub.musicPlaylistShelfRenderer?.contents?.takeIf { it.isNotEmpty() }?.let { return it }
                    sub.musicShelfRenderer?.contents?.takeIf { it.isNotEmpty() }?.let { return it }
                }
            }
        }
        return null
    }

    private fun extractPlaylistHeader(result: BrowseResponse): Any? =
        result.header?.musicDetailHeaderRenderer
            ?: result.header?.musicEditablePlaylistDetailHeaderRenderer
            ?: result.contents
                ?.twoColumnBrowseResultsRenderer
                ?.tabs
                ?.firstOrNull()
                ?.tabRenderer
                ?.content
                ?.sectionListRenderer
                ?.contents
                ?.firstNotNullOfOrNull {
                    it.musicResponsiveHeaderRenderer
                        ?: it.musicEditablePlaylistDetailHeaderRenderer
                }
            ?: result.contents
                ?.singleColumnBrowseResultsRenderer
                ?.tabs
                ?.firstOrNull()
                ?.tabRenderer
                ?.content
                ?.sectionListRenderer
                ?.contents
                ?.firstNotNullOfOrNull {
                    it.musicResponsiveHeaderRenderer
                        ?: it.musicEditablePlaylistDetailHeaderRenderer
                }
            ?: result.header?.musicImmersiveHeaderRenderer
            ?: result.header?.musicHeaderRenderer

    private fun extractSectionListPlaylists(
        sections: List<SectionListRenderer.Content>?,
        out: MutableList<PlaylistsResult>,
    ): String? {
        if (sections.isNullOrEmpty()) return null
        var continuation: String? = null
        for (section in sections) {
            section.gridRenderer?.let { grid ->
                out.addAll(parseLibraryPlaylist(grid.items))
                if (continuation == null) continuation = grid.continuations?.getContinuation()
            }
            section.musicCarouselShelfRenderer?.let { carousel ->
                out.addAll(parseNextLibraryPlaylist(carousel.contents.mapNotNull { it.musicTwoRowItemRenderer }))
            }
            section.musicShelfRenderer?.let { shelf ->
                shelf.contents?.mapNotNull { it.musicResponsiveListItemRenderer }?.takeIf { it.isNotEmpty() }?.let {
                    out.addAll(parseShelfLibraryPlaylist(it))
                }
                if (continuation == null) continuation = shelf.continuations?.getContinuation()
            }
            section.itemSectionRenderer?.contents?.forEach { sub ->
                sub.gridRenderer?.let { grid ->
                    out.addAll(parseLibraryPlaylist(grid.items))
                    if (continuation == null) continuation = grid.continuations?.getContinuation()
                }
                sub.musicCarouselShelfRenderer?.let { carousel ->
                    out.addAll(parseNextLibraryPlaylist(carousel.contents.mapNotNull { it.musicTwoRowItemRenderer }))
                }
                sub.musicShelfRenderer?.let { shelf ->
                    shelf.contents?.mapNotNull { it.musicResponsiveListItemRenderer }?.takeIf { it.isNotEmpty() }?.let {
                        out.addAll(parseShelfLibraryPlaylist(it))
                    }
                    if (continuation == null) continuation = shelf.continuations?.getContinuation()
                }
                sub.musicTwoRowItemRenderer?.let { item ->
                    out.addAll(parseNextLibraryPlaylist(listOf(item)))
                }
                sub.musicResponsiveListItemRenderer?.let { item ->
                    out.addAll(parseShelfLibraryPlaylist(listOf(item)))
                }
            }
        }
        return continuation
    }

    override fun getRDATRadioData(
        radioId: String,
        viewString: String,
    ): Flow<Resource<Pair<PlaylistBrowse, String?>>> =
        flow<Resource<Pair<PlaylistBrowse, String?>>> {
            runCatching {
                ensureYouTubeAuthHydrated()
                val id =
                    if (radioId.startsWith("VL")) {
                        radioId
                    } else {
                        "VL$radioId"
                    }
                queryPlaylistWithFallback(id)
                    .onSuccess { result ->
                        val listContent: ArrayList<MusicShelfRenderer.Content> = arrayListOf()
                        val data: List<MusicShelfRenderer.Content>? = extractPlaylistShelfContents(result)
                        if (data != null) {
                            listContent.addAll(data)
                        }
                        val header = extractPlaylistHeader(result)
                        val finalContinueParam =
                            result.getPlaylistContinuation()
                        Logger.d("Repository", "radio playlist data: ${listContent.size}, cont=${finalContinueParam != null}")
                        if (finalContinueParam != null || listContent.isNotEmpty()) {
                            parsePlaylistData(header, listContent, radioId, viewString)?.let { playlist ->
                                emit(
                                    Resource.Success(
                                        Pair(
                                            playlist.copy(
                                                author = Author("", "YouTube Music"),
                                            ),
                                            finalContinueParam,
                                        ),
                                    ),
                                )
                            } ?: emit(Resource.Error("Can't parse data"))
                        } else {
                            emit(Resource.Error("Continue param is null"))
                        }
                    }.onFailure { e ->
                        Logger.e("Playlist Data", e.message ?: "Error")
                        emit(Resource.Error(e.message.toString()))
                    }
            }.onFailure { e ->
                Logger.e("Playlist Data", e.message ?: "Error")
                emit(Resource.Error(e.message ?: "Error"))
            }
        }.flowOn(Dispatchers.IO)

    override fun getFullPlaylistData(
        playlistId: String,
        viewString: String,
    ): Flow<Resource<PlaylistBrowse>> =
        flow {
            if (playlistId.startsWith("saavn_pl:")) {
                val jioBrowse = JioSaavnService.getPlaylistBrowse(playlistId)
                if (jioBrowse != null) {
                    emit(Resource.Success(jioBrowse))
                    return@flow
                }
            }
            if (playlistId.startsWith("spotify:")) {
                val spotifyBrowse = fetchSpotifyPlaylistBrowse(playlistId)
                if (spotifyBrowse != null) {
                    emit(Resource.Success(spotifyBrowse))
                } else {
                    emit(Resource.Error("Unable to load Spotify playlist"))
                }
                return@flow
            }
            runCatching {
                ensureYouTubeAuthHydrated()
                val id =
                    if (!playlistId.startsWith("VL") && !playlistId.startsWith("FEmusic") && !playlistId.startsWith("MPRE")) {
                        "VL$playlistId"
                    } else {
                        playlistId
                    }
                Logger.d("getPlaylistData", "playlist id: $id")
                queryPlaylistWithFallback(id)
                    .onSuccess { result ->
                        val listContent: ArrayList<Track> = arrayListOf()
                        val data: List<MusicShelfRenderer.Content>? = extractPlaylistShelfContents(result)
                        if (data != null) {
                            Logger.d("getPlaylistData", "data size: ${data.size}")
                        }
                        val header = extractPlaylistHeader(result)
                        var continueParam = result.getPlaylistContinuation()
                        while (continueParam != null) {
                            youTube
                                .customQuery(
                                    browseId = null,
                                    continuation = continueParam,
                                    setLogin = true,
                                ).onSuccess { values ->
                                    Logger.d("getPlaylistData", "continue: $continueParam")
                                    val actionMore: List<SongItem> =
                                        values.onResponseReceivedActions
                                            ?.firstOrNull()
                                            ?.appendContinuationItemsAction
                                            ?.continuationItems
                                            ?.mapNotNull {
                                                NextPage.fromMusicResponsiveListItemRenderer(
                                                    it.musicResponsiveListItemRenderer ?: return@mapNotNull null,
                                                )
                                            } ?: emptyList()
                                    val dataMore: List<SongItem> =
                                        actionMore.ifEmpty {
                                            values.fromPlaylistContinuationToTracks()
                                        }
                                    listContent.addAll(dataMore.map { it.toTrack() })
                                    continueParam =
                                        values.getContinuePlaylistContinuation() ?: values.getPlaylistContinuation()
                                }.onFailure {
                                    Logger.e("getPlaylistData", "Error: ${it.message}")
                                    continueParam = null
                                }
                        }
                        Logger.d("getPlaylistData", "playlist final data: ${listContent.size}")
                        parsePlaylistData(header, data ?: emptyList(), playlistId, viewString)?.let { playlist ->
                            emit(
                                Resource.Success<PlaylistBrowse>(
                                    playlist.copy(
                                        tracks =
                                            playlist.tracks.toMutableList().apply {
                                                addAll(listContent)
                                            },
                                        trackCount = maxOf(playlist.trackCount, playlist.tracks.size + listContent.size),
                                    ),
                                ),
                            )
                        } ?: emit(Resource.Error<PlaylistBrowse>("Error"))
                    }.onFailure { e ->
                        Logger.e("getPlaylistData", e.message ?: "Error")
                        emit(Resource.Error<PlaylistBrowse>(e.message.toString()))
                    }
            }.onFailure { e ->
                Logger.e("getPlaylistData", e.message ?: "Error")
                emit(Resource.Error<PlaylistBrowse>(e.message ?: "Error"))
            }
        }.flowOn(Dispatchers.IO)

    override fun getPlaylistData(
        playlistId: String,
        viewString: String,
    ): Flow<Resource<Pair<PlaylistBrowse, String?>>> =
        flow {
            if (playlistId.startsWith("saavn_pl:")) {
                val jioBrowse = JioSaavnService.getPlaylistBrowse(playlistId)
                if (jioBrowse != null) {
                    emit(Resource.Success<Pair<PlaylistBrowse, String?>>(Pair(jioBrowse, null)))
                    return@flow
                }
            }
            if (playlistId.startsWith("spotify:")) {
                val cachedSpotify = loadCachedPlaylistBrowse(playlistId)
                if (cachedSpotify != null) {
                    emit(Resource.Success(cachedSpotify))
                }
                val spotifyBrowse = fetchSpotifyPlaylistBrowse(playlistId)
                if (spotifyBrowse != null) {
                    saveCachedPlaylistBrowse(playlistId, spotifyBrowse, null)
                    if (cachedSpotify == null || cachedSpotify.first != spotifyBrowse) {
                        emit(Resource.Success<Pair<PlaylistBrowse, String?>>(Pair(spotifyBrowse, null)))
                    }
                } else if (cachedSpotify == null) {
                    emit(Resource.Error("Unable to load Spotify playlist"))
                }
                return@flow
            }
            val cachedBrowse = loadCachedPlaylistBrowse(playlistId)
            if (cachedBrowse != null) {
                emit(Resource.Success(cachedBrowse))
            }
            runCatching {
                ensureYouTubeAuthHydrated()
                val id =
                    if (!playlistId.startsWith("VL") && !playlistId.startsWith("FEmusic") && !playlistId.startsWith("MPRE")) {
                        "VL$playlistId"
                    } else {
                        playlistId
                    }
                Logger.d("getPlaylistData", "playlist id: $id")
                queryPlaylistWithFallback(id)
                    .onSuccess { result ->
                        val data: List<MusicShelfRenderer.Content>? = extractPlaylistShelfContents(result)
                        if (data != null) {
                            Logger.d("getPlaylistData", "data size: ${data.size}")
                        }
                        val header = extractPlaylistHeader(result)
                        val continueParam = result.getPlaylistContinuation()
                        val radioEndpoint = result.getPlaylistRadioEndpoint()
                        val shuffleEndpoint = result.getPlaylistShuffleEndpoint()
                        try {
                            val parsed = parsePlaylistData(header, data ?: emptyList(), playlistId, viewString)
                            if (parsed != null) {
                                val enriched =
                                    parsed.copy(
                                        trackCount = maxOf(parsed.trackCount, parsed.tracks.size),
                                        shuffleEndpoint = shuffleEndpoint?.toYouTubeWatchEndpoint(),
                                        radioEndpoint = radioEndpoint?.toYouTubeWatchEndpoint(),
                                    )
                                saveCachedPlaylistBrowse(playlistId, enriched, continueParam)
                                if (cachedBrowse == null || cachedBrowse.first != enriched || cachedBrowse.second != continueParam) {
                                    emit(Resource.Success(Pair(enriched, continueParam)))
                                }
                            } else if (cachedBrowse == null) {
                                emit(
                                    Resource.Error<
                                        Pair<PlaylistBrowse, String?>,
                                    >("Unable to load playlist"),
                                )
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            if (cachedBrowse == null) {
                                emit(
                                    Resource.Error<
                                        Pair<PlaylistBrowse, String?>,
                                    >(e.message.toString()),
                                )
                            }
                        }
                    }.onFailure { e ->
                        Logger.e("getPlaylistData", e.message ?: "Error")
                        if (cachedBrowse == null) {
                            emit(
                                Resource.Error<
                                    Pair<PlaylistBrowse, String?>,
                                >(e.message.toString()),
                            )
                        }
                    }
            }.onFailure { e ->
                Logger.e("getPlaylistData", e.message ?: "Error")
                if (cachedBrowse == null) {
                    emit(
                        Resource.Error<
                            Pair<PlaylistBrowse, String?>,
                        >(e.message ?: "Error"),
                    )
                }
            }
        }.flowOn(Dispatchers.IO)

    override fun getLibraryPlaylist(): Flow<List<PlaylistsResult>?> =
        flow {
            val cached = loadCachedPlaylists(CACHE_YT_LIBRARY_PLAYLISTS)
            if (!cached.isNullOrEmpty()) {
                emit(cached)
            }
            ensureYouTubeAuthHydrated()
            youTube
                .getLibraryPlaylists()
                .onSuccess { data ->
                    val sectionList =
                        data.contents
                            ?.singleColumnBrowseResultsRenderer
                            ?.tabs
                            ?.firstOrNull()
                            ?.tabRenderer
                            ?.content
                            ?.sectionListRenderer
                            ?: data.contents
                                ?.twoColumnBrowseResultsRenderer
                                ?.secondaryContents
                                ?.sectionListRenderer
                            ?: data.contents
                                ?.twoColumnBrowseResultsRenderer
                                ?.tabs
                                ?.firstOrNull()
                                ?.tabRenderer
                                ?.content
                                ?.sectionListRenderer
                            ?: data.contents?.sectionListRenderer
                    val listItem = mutableListOf<PlaylistsResult>()
                    val itemContinuation = extractSectionListPlaylists(sectionList?.contents, listItem)
                    var continuation =
                        itemContinuation
                            ?: sectionList?.continuations?.getContinuation()
                    if (listItem.isEmpty() && continuation == null) {
                        Logger.w("Library", "No playlists found")
                        if (cached.isNullOrEmpty()) emit(emptyList())
                        return@onSuccess
                    }
                    // Emit page 1 immediately so playlists show without waiting for all continuation round-trips
                    val initialDeduped = listItem.distinctBy { it.browseId }
                    if (initialDeduped.isNotEmpty() && continuation != null && initialDeduped != cached) {
                        saveCachedPlaylists(CACHE_YT_LIBRARY_PLAYLISTS, initialDeduped)
                        emit(initialDeduped)
                    }
                    while (continuation != null) {
                        youTube
                            .nextYouTubePlaylists(continuation)
                            .onSuccess { nextData ->
                                continuation = nextData.second
                                val nextInput = nextData.first
                                listItem.addAll(
                                    parseNextLibraryPlaylist(nextInput),
                                )
                            }.onFailure { exception ->
                                exception.printStackTrace()
                                Logger.e("Library", "Error: ${exception.message}")
                                continuation = null
                            }
                    }
                    val deduped = listItem.distinctBy { it.browseId }
                    if (deduped.isNotEmpty()) {
                        saveCachedPlaylists(CACHE_YT_LIBRARY_PLAYLISTS, deduped)
                        if (deduped != cached && deduped != initialDeduped) emit(deduped)
                        val account = localDataSource.getUsedGoogleAccount()
                        val isNeeded =
                            dataStoreManager.keepYouTubePlaylistOffline.first() == DataStoreManager.TRUE &&
                                dataStoreManager.loggedIn.first() == DataStoreManager.TRUE && account != null
                        if (isNeeded) {
                            insertYourYouTubePlaylist(
                                YourYouTubePlaylistList(
                                    emailPageId = "${account.email}_${account.pageId ?: ""}",
                                    listBrowseIds = deduped.map { it.browseId },
                                ),
                            )
                        }
                    } else if (cached.isNullOrEmpty()) {
                        emit(emptyList())
                    }
                }.onFailure { e ->
                    Logger.e("Library", "Error: ${e.message}")
                    e.printStackTrace()
                    val account = localDataSource.getUsedGoogleAccount()
                    val isNeeded =
                        dataStoreManager.keepYouTubePlaylistOffline.first() == DataStoreManager.TRUE &&
                            dataStoreManager.loggedIn.first() == DataStoreManager.TRUE && account != null
                    if (cached.isNullOrEmpty()) {
                        if (isNeeded) {
                            val list =
                                getYourYouTubePlaylistList("${account.email}_${account.pageId ?: ""}")
                                    .lastOrNull()
                            if (list != null) {
                                emit(
                                    list.listBrowseIds.mapNotNull { id ->
                                        getPlaylist(id).lastOrNull()?.let {
                                            PlaylistsResult(
                                                author = it.author ?: "",
                                                browseId = it.id,
                                                category = "",
                                                itemCount = "${ it.trackCount }",
                                                resultType = "",
                                                thumbnails =
                                                    listOf(
                                                        Thumbnail(
                                                            width = 544,
                                                            url = it.thumbnails,
                                                            height = 544,
                                                        ),
                                                    ),
                                                title = it.title,
                                            )
                                        }
                                    },
                                )
                            } else {
                                emit(emptyList())
                            }
                        } else {
                            emit(emptyList())
                        }
                    }
                }
        }.flowOn(Dispatchers.IO)

    override fun getMixedForYou(): Flow<List<PlaylistsResult>?> =
        flow {
            val cached = loadCachedPlaylists(CACHE_YT_MIXED_PLAYLISTS)
            if (!cached.isNullOrEmpty()) {
                emit(cached)
            }
            ensureYouTubeAuthHydrated()
            youTube
                .getMixedForYou()
                .onSuccess { data ->
                    val sectionList =
                        data.contents
                            ?.singleColumnBrowseResultsRenderer
                            ?.tabs
                            ?.firstOrNull()
                            ?.tabRenderer
                            ?.content
                            ?.sectionListRenderer
                            ?: data.contents
                                ?.twoColumnBrowseResultsRenderer
                                ?.secondaryContents
                                ?.sectionListRenderer
                            ?: data.contents
                                ?.twoColumnBrowseResultsRenderer
                                ?.tabs
                                ?.firstOrNull()
                                ?.tabRenderer
                                ?.content
                                ?.sectionListRenderer
                            ?: data.contents?.sectionListRenderer
                    val listItem = mutableListOf<PlaylistsResult>()
                    val itemContinuation = extractSectionListPlaylists(sectionList?.contents, listItem)
                    var continuation =
                        itemContinuation
                            ?: sectionList?.continuations?.getContinuation()
                    if (listItem.isEmpty() && continuation == null) {
                        Logger.w("Mixed For You", "No playlists found")
                        if (cached.isNullOrEmpty()) emit(emptyList())
                        return@onSuccess
                    }
                    val initialDeduped = listItem.distinctBy { it.browseId }
                    if (initialDeduped.isNotEmpty() && continuation != null && initialDeduped != cached) {
                        saveCachedPlaylists(CACHE_YT_MIXED_PLAYLISTS, initialDeduped)
                        emit(initialDeduped)
                    }
                    while (continuation != null) {
                        youTube
                            .nextYouTubePlaylists(continuation)
                            .onSuccess { nextData ->
                                continuation = nextData.second
                                val nextInput = nextData.first
                                listItem.addAll(
                                    parseNextLibraryPlaylist(nextInput),
                                )
                            }.onFailure { exception ->
                                exception.printStackTrace()
                                Logger.e("Mixed For You", "Error: ${exception.message}")
                                continuation = null
                            }
                    }
                    val deduped = listItem.distinctBy { it.browseId }
                    if (deduped.isNotEmpty()) {
                        saveCachedPlaylists(CACHE_YT_MIXED_PLAYLISTS, deduped)
                        if (deduped != cached && deduped != initialDeduped) emit(deduped)
                    } else if (cached.isNullOrEmpty()) {
                        emit(emptyList())
                    }
                }.onFailure { e ->
                    Logger.e("Mixed For You", "Error: ${e.message}")
                    if (cached.isNullOrEmpty()) emit(emptyList())
                }
        }.flowOn(Dispatchers.IO)

    override fun updateYourYouTubePlaylistTitle(
        playlistId: String,
        newTitle: String,
    ): Flow<Resource<String>> =
        flow {
            youTube
                .editPlaylist(playlistId, newTitle)
                .onSuccess {
                    emit(Resource.Success(it.toString()))
                }.onFailure {
                    emit(Resource.Error<String>(it.message ?: "Unknown error"))
                }
        }.flowOn(Dispatchers.IO)

    override suspend fun insertYourYouTubePlaylist(yourYouTubePlaylist: YourYouTubePlaylistList) =
        withContext(Dispatchers.IO) {
            localDataSource.insertYourYouTubePlaylist(yourYouTubePlaylist)
        }

    override suspend fun deleteAllYourYouTubePlaylist() =
        withContext(Dispatchers.IO) {
            localDataSource.deleteAllYourYouTubePlaylist()
        }

    override fun getYourYouTubePlaylistList(emailPageId: String): Flow<YourYouTubePlaylistList?> =
        flow {
            emit(localDataSource.getYourYouTubePlaylistList(emailPageId))
        }.flowOn(Dispatchers.IO)

    override fun getChartPlaylist(): Flow<Resource<List<ChartItem>>> =
        flow {
            youTube
                .getPulseMusicChart()
                .onSuccess { response ->
                    val data = response.data?.filterNotNull() ?: emptyList()
                    val result =
                        data.mapNotNull {
                            ChartItem(
                                name = it.name ?: return@mapNotNull null,
                                ytPlaylistId = it.youtubePlaylistId ?: return@mapNotNull null,
                            )
                        }
                    emit(Resource.Success(result))
                }.onFailure { exception ->
                    exception.printStackTrace()
                    emit(Resource.Error<List<ChartItem>>(exception.message ?: "Unknown error"))
                }
        }.flowOn(Dispatchers.IO)

    private fun bestSpotifyImagesToThumbnails(images: List<SpotifyImage>?): List<Thumbnail> {
        if (images.isNullOrEmpty()) return emptyList()
        val best = images.maxByOrNull { (it.width ?: 0).toLong() * (it.height ?: 0).toLong() } ?: images.firstOrNull()
        val upgradedUrl = upgradeArtworkUrl(best?.url) ?: return emptyList()
        val w = (best?.width ?: 640).coerceAtLeast(640)
        val h = (best?.height ?: 640).coerceAtLeast(640)
        return listOf(Thumbnail(height = h, width = w, url = upgradedUrl))
    }

    private fun bestSpotifyImageUrl(images: List<SpotifyImage>?): String? =
        bestSpotifyImagesToThumbnails(images).lastOrNull()?.url

    private fun isLowResThumbnail(url: String?): Boolean {
        if (url.isNullOrBlank()) return true
        return url.contains("ab67616d00004851") ||
            url.contains("ab67616d00001e02") ||
            url.contains("w60-") ||
            url.contains("w120-") ||
            url.contains("-50x50.") ||
            url.contains("-150x150.")
    }

    private suspend fun mapSpotifyTracksToBrowseTracks(items: List<SpotifyTrackItem>): List<Track> {
        val tracks = items.filter { it.name.isNotBlank() }.mapIndexed { index, spTrack ->
            val stableId = spTrack.id.takeIf { it.isNotBlank() }
                ?: "gen_${index}_${spTrack.name.hashCode().toUInt()}"
            val seconds = (spTrack.durationMs / 1000).toInt()
            Track(
                album = com.manikandan.domain.data.model.searchResult.songs.Album(
                    id = spTrack.album?.id.orEmpty(),
                    name = spTrack.album?.name.orEmpty(),
                ),
                artists = spTrack.artists.map {
                    com.manikandan.domain.data.model.searchResult.songs.Artist(
                        id = it.id,
                        name = it.name,
                    )
                },
                duration = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}",
                durationSeconds = seconds,
                isAvailable = true,
                isExplicit = false,
                likeStatus = null,
                thumbnails = bestSpotifyImagesToThumbnails(spTrack.album?.images),
                title = spTrack.name,
                videoId = "sp_track:$stableId",
                videoType = "Song",
                category = "SONG",
                feedbackTokens = null,
                resultType = "Song",
                year = "",
            )
        }
        SpotifyTrackCache.putAll(tracks)
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { localDataSource.insertSongs(tracks.map { it.toSongEntity() }) }
        }
        return tracks
    }

    private suspend fun fetchSpotifyPlaylistBrowse(playlistId: String): PlaylistBrowse? {
        val cleanSpotifyId = playlistId
            .substringAfter("playlist/")
            .substringAfterLast("playlist:")
            .removePrefix("spotify:")
            .substringBefore("?")
            .substringBefore("/")
            .substringAfterLast(":")
            .trim()
        val spdc = dataStoreManager.spdc.first()
        seedSpotifySessionFromDataStore(spdc)

        if (cleanSpotifyId.equals("liked", ignoreCase = true)) {
            if (spdc.isBlank()) return null
            val likedItems = spotify.fetchLikedTracksWithSpdc(spdc, limit = 100).getOrNull().orEmpty()
            val tracks = mapSpotifyTracksToBrowseTracks(likedItems)
            if (tracks.isEmpty()) return null
            return PlaylistBrowse(
                author = Author(id = "spotify", name = "Spotify"),
                description = "Your Liked Songs on Spotify",
                duration = "",
                durationSeconds = tracks.sumOf { it.durationSeconds ?: 0 },
                id = "spotify:liked",
                privacy = "PRIVATE",
                thumbnails = listOf(
                    Thumbnail(
                        height = 640,
                        width = 640,
                        url = SPOTIFY_LIKED_THUMB_URL,
                    ),
                ),
                title = "Spotify Liked Songs",
                trackCount = tracks.size,
                tracks = tracks,
                year = "",
            )
        }

        val detail = spotify.fetchPlaylistByIdWithSpdc(spdc, cleanSpotifyId, trackLimit = 100).getOrNull()
        val rawItems = detail?.tracks?.items?.mapNotNull { it?.track }?.filter { it.name.isNotBlank() }.orEmpty()
        if (detail != null && rawItems.isNotEmpty()) {
            val resolvedTracks = mapSpotifyTracksToBrowseTracks(rawItems)
            return PlaylistBrowse(
                author = Author(
                    id = detail.owner?.id ?: "",
                    name = detail.owner?.displayName ?: "Spotify",
                ),
                description = detail.description,
                duration = "",
                durationSeconds = resolvedTracks.sumOf { it.durationSeconds ?: 0 },
                id = playlistId,
                privacy = "PUBLIC",
                thumbnails = bestSpotifyImagesToThumbnails(detail.images),
                title = detail.name.ifBlank { "Spotify Playlist" },
                trackCount = detail.tracks.total.takeIf { it > 0 } ?: resolvedTracks.size,
                tracks = resolvedTracks,
                year = "",
            )
        }

        val parsed = runCatching {
            OnlinePlaylistFetcher.fetch("https://open.spotify.com/playlist/$cleanSpotifyId", youTube)
        }.getOrNull()
        if (parsed != null && parsed.tracks.isNotEmpty()) {
            val resolvedTracks = coroutineScope {
                parsed.tracks.take(40).chunked(8).flatMap { batch ->
                    batch.mapIndexed { idx, pt ->
                        async {
                            val rawTitle = pt.title?.takeIf { it.isNotBlank() } ?: pt.query
                            val rawArtist = pt.artist?.takeIf { it.isNotBlank() } ?: ""
                            JioSaavnService.findBestSongMatch(rawTitle, rawArtist.ifBlank { null }) ?: Track(
                                album = com.manikandan.domain.data.model.searchResult.songs.Album(id = "", name = ""),
                                artists = listOf(
                                    com.manikandan.domain.data.model.searchResult.songs.Artist(
                                        id = "",
                                        name = rawArtist.ifBlank { "Spotify" },
                                    ),
                                ),
                                duration = "",
                                durationSeconds = 0,
                                isAvailable = true,
                                isExplicit = false,
                                likeStatus = null,
                                thumbnails = emptyList(),
                                title = rawTitle,
                                videoId = "sp_track:raw_${idx}_${pt.query.hashCode().toUInt()}",
                                videoType = "Song",
                                category = "SONG",
                                feedbackTokens = null,
                                resultType = "Song",
                                year = "",
                            )
                        }
                    }.awaitAll()
                }
            }
            SpotifyTrackCache.putAll(resolvedTracks)
            runCatching { localDataSource.insertSongs(resolvedTracks.map { it.toSongEntity() }) }
            return PlaylistBrowse(
                author = Author(id = "", name = "Spotify"),
                description = null,
                duration = "",
                durationSeconds = resolvedTracks.sumOf { it.durationSeconds ?: 0 },
                id = playlistId,
                privacy = "PUBLIC",
                thumbnails = emptyList(),
                title = parsed.title.ifBlank { "Spotify Playlist" },
                trackCount = resolvedTracks.size,
                tracks = resolvedTracks,
                year = "",
            )
        }
        return null
    }

    override fun getSpotifyPlaylists(): Flow<List<PlaylistsResult>?> =
        flow {
            val spdc = dataStoreManager.spdc.first()
            if (spdc.isBlank()) {
                emit(emptyList())
                return@flow
            }
            seedSpotifySessionFromDataStore(spdc)
            val cacheKey = "${CACHE_SP_PLAYLISTS_PREFIX}${spdc.hashCode()}"
            val cached = loadCachedPlaylists(cacheKey)
            if (!cached.isNullOrEmpty()) {
                emit(cached)
            }

            val (playlistsRes, likedRes) = coroutineScope {
                val plDeferred = async { spotify.fetchPlaylistsWithSpdc(spdc) }
                val likedDeferred = async { runCatching { spotify.fetchLikedTracksWithSpdc(spdc, limit = 1) }.getOrNull() }
                plDeferred.await() to likedDeferred.await()
            }
            val results = mutableListOf<PlaylistsResult>()
            val likedItems = likedRes?.getOrNull().orEmpty()
            if (likedItems.isNotEmpty()) {
                results.add(
                    PlaylistsResult(
                        author = "Spotify",
                        browseId = "spotify:liked",
                        category = "Spotify Playlist",
                        itemCount = if (likedItems.isNotEmpty()) "${likedItems.size}+" else "0",
                        resultType = "Playlist",
                        thumbnails = listOf(
                            Thumbnail(
                                height = 640,
                                width = 640,
                                url = SPOTIFY_LIKED_THUMB_URL,
                            ),
                        ),
                        title = "Spotify Liked Songs",
                    ),
                )
            }
            if (playlistsRes.isSuccess) {
                val items = playlistsRes.getOrNull() ?: emptyList()
                items.forEach { item ->
                    results.add(
                        PlaylistsResult(
                            author = item.owner?.displayName ?: "Spotify",
                            browseId = "spotify:${item.id}",
                            category = "Spotify Playlist",
                            itemCount = "${item.tracks?.total ?: 0}",
                            resultType = "Playlist",
                            thumbnails = bestSpotifyImagesToThumbnails(item.images),
                            title = item.name,
                        ),
                    )
                }
            }
            if (results.isNotEmpty()) {
                saveCachedPlaylists(cacheKey, results)
                if (results != cached) emit(results)
            } else if (cached.isNullOrEmpty()) {
                emit(emptyList())
            }
        }.flowOn(Dispatchers.IO)

    override fun getSpotifyTrendingPlaylists(): Flow<List<PlaylistsResult>?> =
        flow {
            val cached = loadCachedPlaylists(CACHE_SP_TRENDING_PLAYLISTS)
            if (!cached.isNullOrEmpty()) {
                emit(cached)
            }
            val spdc = dataStoreManager.spdc.first()
            seedSpotifySessionFromDataStore(spdc)
            val trendingRes = spotify.fetchFeaturedPlaylistsWithSpdc(spdc, limit = 20)
            if (trendingRes.isSuccess) {
                val items = trendingRes.getOrNull() ?: emptyList()
                val results = items.map { item ->
                    PlaylistsResult(
                        author = item.owner?.displayName ?: "Spotify",
                        browseId = "spotify:${item.id}",
                        category = "Trending on Spotify",
                        itemCount = "${item.tracks?.total ?: 0}",
                        resultType = "Playlist",
                        thumbnails = bestSpotifyImagesToThumbnails(item.images),
                        title = item.name,
                    )
                }
                if (results.isNotEmpty()) {
                    saveCachedPlaylists(CACHE_SP_TRENDING_PLAYLISTS, results)
                    if (results != cached) emit(results)
                } else if (cached.isNullOrEmpty()) {
                    emit(emptyList())
                }
            } else {
                Logger.w("Spotify", "getSpotifyTrendingPlaylists failed: ${trendingRes.exceptionOrNull()?.message}")
                if (cached.isNullOrEmpty()) emit(emptyList())
            }
        }.flowOn(Dispatchers.IO)

    override fun getSpotifyIndianPlaylists(languageKey: String): Flow<List<PlaylistsResult>?> =
        flow {
            val selectedLang = IndianLanguagesCatalog.findByKey(languageKey)
            val cacheSuffix = selectedLang?.code ?: IndianLanguagesCatalog.ALL_KEY.lowercase()
            val cacheKey = "${CACHE_SP_INDIAN_PLAYLISTS_PREFIX}$cacheSuffix"
            val cached = loadCachedPlaylists(cacheKey)
            if (!cached.isNullOrEmpty()) {
                emit(cached)
            }
            val spdc = dataStoreManager.spdc.first()
            seedSpotifySessionFromDataStore(spdc)

            val queryPairs =
                if (selectedLang != null) {
                    selectedLang.spotifyQueries.map { q -> selectedLang.displayName to q }
                } else {
                    IndianLanguagesCatalog.LANGUAGES.map { lang ->
                        lang.displayName to lang.spotifyQueries.first()
                    }
                }
            val perQueryLimit = if (selectedLang != null) 6 else 2

            val res = spotify.fetchPlaylistsByQueriesWithSpdc(spdc, queryPairs, perQueryLimit = perQueryLimit)
            if (res.isSuccess) {
                val mapped =
                    res.getOrNull().orEmpty().map { item ->
                        val langLabel = item.owner?.displayName ?: item.description ?: "India"
                        PlaylistsResult(
                            author = if (langLabel.isNotBlank()) "Spotify · $langLabel" else "Spotify",
                            browseId = "spotify:${item.id}",
                            category = langLabel,
                            itemCount = "${item.tracks?.total ?: 0}",
                            resultType = "Playlist",
                            thumbnails = bestSpotifyImagesToThumbnails(item.images),
                            title = item.name,
                        )
                    }
                if (mapped.isNotEmpty()) {
                    saveCachedPlaylists(cacheKey, mapped)
                    if (mapped != cached) emit(mapped)
                } else if (cached.isNullOrEmpty()) {
                    emit(emptyList())
                }
            } else {
                Logger.w("Spotify", "getSpotifyIndianPlaylists($languageKey) failed: ${res.exceptionOrNull()?.message}")
                if (cached.isNullOrEmpty()) emit(emptyList())
            }
        }.flowOn(Dispatchers.IO)

    override fun getSpotifyTrendingTracks(): Flow<List<com.manikandan.domain.data.model.spotify.SpotifyRecentTrack>?> =
        flow {
            val cached = loadCachedRecentTracks(CACHE_SP_TRENDING_TRACKS)
            if (!cached.isNullOrEmpty()) {
                warmTrackCacheFromRecent(cached)
                emit(cached)
            }
            val spdc = dataStoreManager.spdc.first()
            seedSpotifySessionFromDataStore(spdc)
            val tracksRes = spotify.fetchTrendingTracksWithSpdc(spdc, limit = 20)
            if (tracksRes.isSuccess) {
                val items = tracksRes.getOrNull().orEmpty()
                val validItems = items.filter { it.name.isNotBlank() }
                if (validItems.isNotEmpty()) {
                    mapSpotifyTracksToBrowseTracks(validItems)
                }
                val mapped = validItems.map { track ->
                    com.manikandan.domain.data.model.spotify.SpotifyRecentTrack(
                        id = track.id,
                        title = track.name,
                        artist = track.artists.joinToString(", ") { it.name },
                        thumbnail = bestSpotifyImageUrl(track.album?.images),
                        playedAt = null,
                        albumName = track.album?.name?.takeIf { it.isNotBlank() },
                        albumId = track.album?.id?.takeIf { it.isNotBlank() },
                        durationSeconds = (track.durationMs / 1000).toInt(),
                    )
                }
                if (mapped.isNotEmpty()) {
                    saveCachedRecentTracks(CACHE_SP_TRENDING_TRACKS, mapped)
                    if (mapped != cached) emit(mapped)
                    return@flow
                }
            } else {
                Logger.w("Spotify", "getSpotifyTrendingTracks failed: ${tracksRes.exceptionOrNull()?.message}")
            }

            // Fallback via Spotify public Top 50 embed page
            val fallbackParsed = runCatching {
                OnlinePlaylistFetcher.fetch("https://open.spotify.com/playlist/37i9dQZEVXbLZ52XmnySJg", youTube)
                    ?: OnlinePlaylistFetcher.fetch("https://open.spotify.com/playlist/37i9dQZEVXbMDoHDwVN2tF", youTube)
            }.getOrNull()
            val embedTracks = fallbackParsed?.tracks?.take(20)?.mapIndexed { idx, t ->
                val resolvedTitle = t.title ?: t.query
                com.manikandan.domain.data.model.spotify.SpotifyRecentTrack(
                    id = "trending_${idx}_${resolvedTitle.hashCode()}",
                    title = resolvedTitle,
                    artist = t.artist ?: "",
                    thumbnail = null,
                    playedAt = null,
                )
            } ?: emptyList()
            if (embedTracks.isNotEmpty()) {
                saveCachedRecentTracks(CACHE_SP_TRENDING_TRACKS, embedTracks)
                if (embedTracks != cached) emit(embedTracks)
            } else if (cached.isNullOrEmpty()) {
                emit(emptyList())
            }
        }.flowOn(Dispatchers.IO)

    override fun getSpotifyRecentlyPlayed(): Flow<List<com.manikandan.domain.data.model.spotify.SpotifyRecentTrack>?> =
        flow {
            val spdc = dataStoreManager.spdc.first()
            if (spdc.isBlank()) {
                emit(emptyList())
                return@flow
            }
            seedSpotifySessionFromDataStore(spdc)
            val cacheKey = "${CACHE_SP_RECENT_TRACKS_PREFIX}${spdc.hashCode()}"
            val cached = loadCachedRecentTracks(cacheKey)
            if (!cached.isNullOrEmpty()) {
                warmTrackCacheFromRecent(cached)
                emit(cached)
            }
            val recentlyRes = spotify.fetchRecentlyPlayedWithSpdc(spdc, limit = 20)
            if (recentlyRes.isSuccess) {
                val items = recentlyRes.getOrNull() ?: emptyList()
                val validTracks = items.mapNotNull { it.track }.filter { it.name.isNotBlank() }
                if (validTracks.isNotEmpty()) {
                    mapSpotifyTracksToBrowseTracks(validTracks)
                }
                val results = items.mapNotNull { item ->
                    val track = item.track?.takeIf { it.name.isNotBlank() } ?: return@mapNotNull null
                    com.manikandan.domain.data.model.spotify.SpotifyRecentTrack(
                        id = track.id,
                        title = track.name,
                        artist = track.artists.joinToString(", ") { it.name },
                        thumbnail = bestSpotifyImageUrl(track.album?.images),
                        playedAt = item.playedAt,
                        albumName = track.album?.name?.takeIf { it.isNotBlank() },
                        albumId = track.album?.id?.takeIf { it.isNotBlank() },
                        durationSeconds = (track.durationMs / 1000).toInt(),
                    )
                }
                if (results.isNotEmpty()) {
                    saveCachedRecentTracks(cacheKey, results)
                    if (results != cached) emit(results)
                } else if (cached.isNullOrEmpty()) {
                    emit(emptyList())
                }
            } else {
                Logger.w("Spotify", "getSpotifyRecentlyPlayed failed: ${recentlyRes.exceptionOrNull()?.message}")
                if (cached.isNullOrEmpty()) emit(emptyList())
            }
        }.flowOn(Dispatchers.IO)

    override fun getSpotifyTopArtists(): Flow<List<ItemArtist>> =
        flow {
            val cached = runCatching {
                val raw = dataStoreManager.getString(CACHE_SP_TOP_ARTISTS).firstOrNull()?.takeIf { it.isNotBlank() }
                    ?: return@runCatching emptyList()
                cacheJson.decodeFromString<List<CachedTopArtistDto>>(raw).map { dto ->
                    ItemArtist(
                        browseId = dto.browseId,
                        rank = dto.rank,
                        subscribers = dto.subscribers,
                        thumbnails = dto.thumbUrl?.let {
                            listOf(Thumbnail(width = 640, height = 640, url = upgradeArtworkUrl(it) ?: it))
                        } ?: emptyList(),
                        title = dto.title,
                        trend = dto.trend,
                    )
                }
            }.getOrDefault(emptyList())
            if (cached.isNotEmpty()) {
                emit(cached)
            }

            val spdc = dataStoreManager.spdc.first()
            seedSpotifySessionFromDataStore(spdc)
            val artistsRes = spotify.fetchTopArtistsWithSpdc(spdc, limit = 18)
            val liveItems = artistsRes.getOrNull().orEmpty()
            val mapped = liveItems.mapIndexed { idx, artist ->
                val followerCount = artist.followers?.total ?: 0
                val followerLabel = when {
                    followerCount >= 1_000_000 -> "${(followerCount / 100_000) / 10.0}M • Spotify"
                    followerCount >= 1_000 -> "${followerCount / 1_000}K • Spotify"
                    else -> "Live on Spotify"
                }
                ItemArtist(
                    browseId = if (artist.id.isNotBlank()) "sp_artist:${artist.id}" else "sp_artist_name:${artist.name}",
                    rank = "#${idx + 1}",
                    subscribers = followerLabel,
                    thumbnails = bestSpotifyImagesToThumbnails(artist.images),
                    title = artist.name,
                    trend = "Spotify",
                )
            }
            if (mapped.isNotEmpty()) {
                runCatching {
                    val dtos = mapped.map { a ->
                        CachedTopArtistDto(
                            browseId = a.browseId,
                            rank = a.rank,
                            subscribers = a.subscribers,
                            thumbUrl = a.thumbnails.lastOrNull()?.url,
                            title = a.title,
                            trend = a.trend,
                        )
                    }
                    dataStoreManager.putString(CACHE_SP_TOP_ARTISTS, cacheJson.encodeToString(dtos))
                }
                if (mapped != cached) emit(mapped)
            } else if (cached.isEmpty()) {
                emit(emptyList())
            }
        }.flowOn(Dispatchers.IO)

    override suspend fun syncSpotifyPlaylists(spdc: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (spdc.isBlank()) return@runCatching 0

                // 1. Sync User Profile (display name & avatar)
                val profileRes = spotify.fetchUserProfileWithSpdc(spdc)
                if (profileRes.isSuccess) {
                    val profile = profileRes.getOrNull()
                    if (profile != null) {
                        profile.displayName?.let { name ->
                            dataStoreManager.setSpotifyAccountName(name)
                        }
                        bestSpotifyImageUrl(profile.images)?.let { thumb ->
                            dataStoreManager.setSpotifyAccountThumbUrl(thumb)
                        }
                    }
                }

                // 2. Fetch User Playlists
                val playlistsRes = spotify.fetchPlaylistsWithSpdc(spdc)
                val playlists = playlistsRes.getOrThrow()
                var insertedCount = 0

                for (pl in playlists) {
                    val spotifyId = "spotify:${pl.id}"
                    val existing = localDataSource.getLocalPlaylistByYoutubePlaylistId(spotifyId)
                    val thumbUrl = bestSpotifyImageUrl(pl.images)
                    if (existing == null) {
                        localDataSource.insertLocalPlaylist(
                            LocalPlaylistEntity(
                                title = pl.name,
                                thumbnail = thumbUrl,
                                youtubePlaylistId = spotifyId,
                            ),
                        )
                        insertedCount++
                    } else if (thumbUrl != null && isLowResThumbnail(existing.thumbnail)) {
                        localDataSource.updateLocalPlaylistThumbnail(thumbUrl, existing.id)
                    }
                }
                insertedCount
            }
        }

    companion object {
        private const val SPOTIFY_LIKED_THUMB_URL = "https://misc.scdn.co/liked-songs/liked-songs-640.png"
        private const val CACHE_SP_PLAYLISTS_PREFIX = "cache_sp_playlists_v1_"
        private const val CACHE_SP_INDIAN_PLAYLISTS_PREFIX = "cache_sp_indian_playlists_v1_"
        private const val CACHE_SP_TRENDING_PLAYLISTS = "cache_sp_trending_playlists_v1"
        private const val CACHE_SP_TRENDING_TRACKS = "cache_sp_trending_tracks_v1"
        private const val CACHE_SP_TOP_ARTISTS = "cache_sp_top_artists_v1"
        private const val CACHE_SP_RECENT_TRACKS_PREFIX = "cache_sp_recent_tracks_v1_"
        private const val CACHE_YT_LIBRARY_PLAYLISTS = "cache_yt_library_playlists_v1"
        private const val CACHE_YT_MIXED_PLAYLISTS = "cache_yt_mixed_playlists_v1"
        private const val CACHE_YT_PLAYLIST_BROWSE_PREFIX = "cache_yt_playlist_v1_"
        private const val CACHE_YT_PLAYLIST_LRU_KEY = "cache_yt_playlist_lru_v1"
    }
}