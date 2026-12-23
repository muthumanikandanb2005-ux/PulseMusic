package com.manikandan.data.repository

import com.manikandan.data.db.datasource.LocalDataSource
import com.manikandan.data.extension.getFullDataFromDB
import com.manikandan.data.mapping.toAlbumsResult
import com.manikandan.data.parser.parseAlbumData
import com.manikandan.domain.data.entities.AlbumEntity
import com.manikandan.domain.data.entities.FollowedArtistSingleAndAlbum
import com.manikandan.domain.data.model.browse.album.AlbumBrowse
import com.manikandan.domain.data.model.searchResult.albums.AlbumsResult
import com.manikandan.domain.data.model.searchResult.songs.Album
import com.manikandan.domain.data.model.searchResult.songs.Artist
import com.manikandan.domain.data.model.searchResult.songs.Thumbnail
import com.manikandan.domain.extension.upgradeArtworkUrl
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.repository.AlbumRepository
import com.manikandan.domain.utils.Resource
import com.manikandan.kotlinytmusicscraper.YouTube
import com.manikandan.kotlinytmusicscraper.models.AlbumItem
import com.manikandan.logger.Logger
import com.manikandan.spotify.Spotify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime

private const val TAG = "AlbumRepositoryImpl"

internal class AlbumRepositoryImpl(
    private val localDataSource: LocalDataSource,
    private val youTube: YouTube,
    private val spotify: Spotify = Spotify(),
    private val dataStoreManager: DataStoreManager? = null,
) : AlbumRepository {
    override fun getAllAlbums(limit: Int): Flow<List<AlbumEntity>> =
        flow {
            emit(localDataSource.getAllAlbums(limit))
        }.flowOn(Dispatchers.IO)

    override fun getAlbum(id: String): Flow<AlbumEntity?> =
        flow {
            emit(localDataSource.getAlbum(id))
        }.flowOn(Dispatchers.IO)

    override fun getAlbumAsFlow(id: String) = localDataSource.getAlbumAsFlow(id)

    override fun getLikedAlbums(): Flow<List<AlbumEntity>> =
        flow {
            emit(
                getFullDataFromDB { limit, offset ->
                    localDataSource.getLikedAlbums(
                        limit,
                        offset,
                    )
                },
            )
        }.flowOn(Dispatchers.IO)

    override fun insertAlbum(albumEntity: AlbumEntity) =
        flow {
            emit(localDataSource.insertAlbum(albumEntity))
        }.flowOn(Dispatchers.IO)

    override suspend fun updateAlbumLiked(
        albumId: String,
        likeStatus: Int,
    ) = withContext(Dispatchers.Main) { localDataSource.updateAlbumLiked(likeStatus, albumId) }

    override suspend fun updateAlbumInLibrary(
        inLibrary: LocalDateTime,
        albumId: String,
    ) = withContext(
        Dispatchers.Main,
    ) { localDataSource.updateAlbumInLibrary(inLibrary, albumId) }

    override suspend fun updateAlbumDownloadState(
        albumId: String,
        downloadState: Int,
    ) = withContext(Dispatchers.Main) {
        localDataSource.updateAlbumDownloadState(
            downloadState,
            albumId,
        )
    }

    override suspend fun insertFollowedArtistSingleAndAlbum(followedArtistSingleAndAlbum: FollowedArtistSingleAndAlbum) =
        withContext(Dispatchers.IO) {
            localDataSource.insertFollowedArtistSingleAndAlbum(followedArtistSingleAndAlbum)
        }

    override suspend fun deleteFollowedArtistSingleAndAlbum(channelId: String) =
        withContext(Dispatchers.IO) {
            localDataSource.deleteFollowedArtistSingleAndAlbum(channelId)
        }

    override suspend fun getAllFollowedArtistSingleAndAlbums(): Flow<List<FollowedArtistSingleAndAlbum>?> =
        flow {
            val list =
                getFullDataFromDB { limit, offset ->
                    localDataSource.getAllFollowedArtistSingleAndAlbums(limit, offset)
                }
            emit(list)
        }.flowOn(Dispatchers.IO)

    override suspend fun getFollowedArtistSingleAndAlbum(channelId: String): Flow<FollowedArtistSingleAndAlbum?> =
        flow {
            emit(localDataSource.getFollowedArtistSingleAndAlbum(channelId))
        }.flowOn(Dispatchers.IO)

    override fun getAlbumData(browseId: String): Flow<Resource<AlbumBrowse>> =
        flow {
            runCatching {
                if (browseId.startsWith("spotify:")) {
                    val cleanSpId =
                        browseId
                            .substringAfter("album/")
                            .substringAfterLast("album:")
                            .removePrefix("spotify:")
                            .substringBefore("?")
                            .substringBefore("/")
                            .trim()
                    val spdc = runCatching { dataStoreManager?.spdc?.firstOrNull() }.getOrNull().orEmpty()
                    val spDetail = spotify.fetchAlbumByIdWithSpdc(spdc, cleanSpId).getOrNull()
                    val tracks =
                        spDetail?.tracks?.items?.mapNotNull { entry ->
                            val t = entry?.track ?: return@mapNotNull null
                            if (t.name.isBlank()) return@mapNotNull null
                            val seconds = (t.durationMs / 1000).toInt()
                            val imgUrl =
                                upgradeArtworkUrl(
                                    t.album?.images?.maxByOrNull { (it.width ?: 0).toLong() * (it.height ?: 0).toLong() }?.url
                                        ?: spDetail.images.firstOrNull()?.url,
                                )
                            com.manikandan.domain.data.model.browse.album.Track(
                                album = Album(id = cleanSpId, name = spDetail.name),
                                artists = t.artists.map { Artist(id = it.id, name = it.name) },
                                duration = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}",
                                durationSeconds = seconds,
                                isAvailable = true,
                                isExplicit = false,
                                likeStatus = null,
                                thumbnails = imgUrl?.let { listOf(Thumbnail(640, it, 640)) } ?: emptyList(),
                                title = t.name,
                                videoId = "sp_track:${t.id.ifBlank { t.name.hashCode().toUInt() }}",
                                videoType = "Song",
                                category = "SONG",
                                feedbackTokens = null,
                                resultType = "Song",
                                year = "",
                            )
                        }.orEmpty()
                    if (spDetail != null && tracks.isNotEmpty()) {
                        val coverThumbs =
                            spDetail.images.mapNotNull { img ->
                                upgradeArtworkUrl(img.url)?.let { u ->
                                    Thumbnail(height = img.height ?: 640, width = img.width ?: 640, url = u)
                                }
                            }
                        emit(
                            Resource.Success(
                                AlbumBrowse(
                                    artists = listOf(Artist(id = spDetail.owner?.id ?: "", name = spDetail.owner?.displayName ?: "Spotify")),
                                    audioPlaylistId = spDetail.id.ifBlank { browseId },
                                    description = spDetail.description ?: "",
                                    duration = "",
                                    durationSeconds = tracks.sumOf { it.durationSeconds ?: 0 },
                                    thumbnails = coverThumbs,
                                    title = spDetail.name.ifBlank { "Spotify Album" },
                                    trackCount = tracks.size,
                                    tracks = tracks,
                                    type = "Album",
                                    year = "",
                                    otherVersion = emptyList(),
                                ),
                            ),
                        )
                        return@flow
                    }
                }
                val cleanBrowseId = browseId.removePrefix("VL")
                youTube
                    .album(cleanBrowseId, withSongs = true)
                    .onSuccess { result ->
                        emit(Resource.Success(parseAlbumData(result)))
                    }.onFailure { e ->
                        Logger.d(TAG, "getAlbumData -> error: ${e.message}")
                        emit(Resource.Error(e.message.toString()))
                    }
            }.onFailure { e ->
                Logger.e(TAG, "getAlbumData exception: ${e.message}")
                emit(Resource.Error(e.message ?: "Failed to load album"))
            }
        }.flowOn(Dispatchers.IO)

    override fun getAlbumMore(
        browseId: String,
        params: String,
    ): Flow<Pair<String, List<AlbumsResult>>?> =
        flow {
            runCatching {
                youTube
                    .browse(browseId = browseId, params = params)
                    .onSuccess { data ->
                        Logger.w(TAG, "getAlbumMore -> result: $data")
                        val items =
                            (data.items.firstOrNull()?.items ?: emptyList()).mapNotNull { item ->
                                item as? AlbumItem
                            }
                        emit(
                            (data.title ?: "") to (
                                items.map {
                                    it.toAlbumsResult()
                                }
                            ),
                        )
                    }.onFailure {
                        it.printStackTrace()
                        emit(null)
                    }
            }
        }.flowOn(Dispatchers.IO)
}