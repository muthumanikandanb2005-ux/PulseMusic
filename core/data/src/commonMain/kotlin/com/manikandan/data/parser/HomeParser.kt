package com.manikandan.data.parser

import com.manikandan.domain.data.model.home.Content
import com.manikandan.domain.data.model.home.HomeItem
import com.manikandan.domain.data.model.searchResult.songs.Album
import com.manikandan.domain.data.model.searchResult.songs.Artist
import com.manikandan.kotlinytmusicscraper.models.ArtistItem
import com.manikandan.kotlinytmusicscraper.models.GridRenderer
import com.manikandan.kotlinytmusicscraper.models.MusicCarouselShelfRenderer
import com.manikandan.kotlinytmusicscraper.models.MusicResponsiveListItemRenderer
import com.manikandan.kotlinytmusicscraper.models.MusicShelfRenderer
import com.manikandan.kotlinytmusicscraper.models.MusicTwoRowItemRenderer
import com.manikandan.kotlinytmusicscraper.models.PlaylistItem
import com.manikandan.kotlinytmusicscraper.models.Run
import com.manikandan.kotlinytmusicscraper.models.SectionListRenderer
import com.manikandan.kotlinytmusicscraper.models.SongItem
import com.manikandan.kotlinytmusicscraper.models.Thumbnail
import com.manikandan.kotlinytmusicscraper.models.VideoItem
import com.manikandan.kotlinytmusicscraper.pages.ArtistPage
import com.manikandan.kotlinytmusicscraper.pages.ExplorePage
import com.manikandan.kotlinytmusicscraper.pages.RelatedPage
import com.manikandan.logger.Logger

internal fun parseMixedContent(
    data: List<SectionListRenderer.Content>?,
    viewString: String,
    songString: String,
): List<HomeItem> {
    val list = mutableListOf<HomeItem>()
    if (data != null) {
        fun parseCarouselOrShelf(
            title: String,
            subtitle: String?,
            thumbnail: List<com.manikandan.domain.data.model.searchResult.songs.Thumbnail>?,
            artistChannelId: String?,
            twoRowItems: List<MusicTwoRowItemRenderer>,
            listItems: List<MusicResponsiveListItemRenderer>,
            multiRowItems: List<MusicShelfRenderer.Content.MusicMultiRowListItemRenderer>,
        ) {
            val listContent = mutableListOf<Content?>()
            for (musicTwoRowItemRenderer in twoRowItems) {
                if (musicTwoRowItemRenderer.isSong) {
                    val ytItem =
                        RelatedPage.fromMusicTwoRowItemRenderer(musicTwoRowItemRenderer, songString) as SongItem?
                    val artists =
                        ytItem
                            ?.artists
                            ?.map {
                                Artist(
                                    name = it.name,
                                    id = it.id,
                                )
                            }?.toMutableList()
                    if (artists?.lastOrNull()?.id == null &&
                        artists?.lastOrNull()?.name?.contains(
                            Regex("\\d"),
                        ) == true
                    ) {
                        runCatching { artists.removeAt(artists.lastIndex) }
                    }
                    if (ytItem != null) {
                        listContent.add(
                            Content(
                                album =
                                    ytItem.album?.let {
                                        Album(
                                            name = it.name,
                                            id = it.id,
                                        )
                                    },
                                artists = artists,
                                description = null,
                                isExplicit = ytItem.explicit,
                                playlistId = null,
                                browseId = null,
                                thumbnails =
                                    musicTwoRowItemRenderer.thumbnailRenderer
                                        .musicThumbnailRenderer
                                        ?.thumbnail
                                        ?.thumbnails
                                        ?.toListThumbnail()
                                        ?: listOf(),
                                title = ytItem.title,
                                videoId = ytItem.id,
                                views = null,
                                durationSeconds = ytItem.duration,
                                radio = null,
                                videoType = ytItem.musicVideoType,
                            ),
                        )
                    }
                } else if (musicTwoRowItemRenderer.isVideo) {
                    val ytItem =
                        ArtistPage.fromMusicTwoRowItemRenderer(musicTwoRowItemRenderer) as VideoItem?
                    val artists =
                        ytItem
                            ?.artists
                            ?.map {
                                Artist(
                                    name = it.name,
                                    id = it.id,
                                )
                            }?.toMutableList()
                    if (artists?.lastOrNull()?.id == null &&
                        artists?.lastOrNull()?.name?.contains(
                            Regex("\\d"),
                        ) == true
                    ) {
                        runCatching { artists.removeAt(artists.lastIndex) }
                    }
                    if (ytItem != null) {
                        listContent.add(
                            Content(
                                album =
                                    ytItem.album?.let {
                                        Album(
                                            name = it.name,
                                            id = it.id,
                                        )
                                    },
                                artists = artists,
                                description = null,
                                isExplicit = ytItem.explicit,
                                playlistId = null,
                                browseId = null,
                                thumbnails =
                                    musicTwoRowItemRenderer.thumbnailRenderer
                                        .musicThumbnailRenderer
                                        ?.thumbnail
                                        ?.thumbnails
                                        ?.toListThumbnail()
                                        ?: listOf(),
                                title = ytItem.title,
                                videoId = ytItem.id,
                                views = ytItem.view,
                                durationSeconds = ytItem.duration,
                                radio = null,
                                videoType = ytItem.musicVideoType,
                            ),
                        )
                    }
                } else if (musicTwoRowItemRenderer.isArtist || musicTwoRowItemRenderer.isUserChannel) {
                    val ytItem =
                        RelatedPage.fromMusicTwoRowItemRenderer(musicTwoRowItemRenderer) as ArtistItem?
                    if (ytItem != null) {
                        listContent.add(
                            Content(
                                album = null,
                                artists = listOf(),
                                description = null,
                                isExplicit = null,
                                playlistId = null,
                                browseId = ytItem.id,
                                thumbnails =
                                    musicTwoRowItemRenderer.thumbnailRenderer
                                        .musicThumbnailRenderer
                                        ?.thumbnail
                                        ?.thumbnails
                                        ?.toListThumbnail()
                                        ?: listOf(),
                                title = ytItem.title,
                                videoId = null,
                                views = null,
                                radio = null,
                            ),
                        )
                    }
                } else if (musicTwoRowItemRenderer.isAlbum) {
                    listContent.add(
                        Content(
                            album =
                                Album(
                                    id =
                                        musicTwoRowItemRenderer.navigationEndpoint.browseEndpoint?.browseId
                                            ?: "",
                                    name = title,
                                ),
                            artists =
                                musicTwoRowItemRenderer.subtitle
                                    ?.runs
                                    ?.mapNotNull { run ->
                                        run.navigationEndpoint
                                            ?.browseEndpoint
                                            ?.browseId
                                            ?.let { id -> Artist(id = id, name = run.text) }
                                    } ?: listOf(),
                            description = null,
                            isExplicit = false,
                            playlistId = null,
                            browseId = musicTwoRowItemRenderer.navigationEndpoint.browseEndpoint?.browseId,
                            thumbnails =
                                musicTwoRowItemRenderer.thumbnailRenderer
                                    .musicThumbnailRenderer
                                    ?.thumbnail
                                    ?.thumbnails
                                    ?.toListThumbnail()
                                    ?: listOf(),
                            title =
                                musicTwoRowItemRenderer.title
                                    .runs
                                    ?.firstOrNull()
                                    ?.text
                                    ?: "",
                            videoId = "",
                            views = "",
                        ),
                    )
                } else if (musicTwoRowItemRenderer.isPlaylist ||
                    musicTwoRowItemRenderer.navigationEndpoint.browseEndpoint?.browseId?.let {
                        it.startsWith("VL") || it.startsWith("PL") || it.startsWith("RD")
                    } == true
                ) {
                    val subtitleRuns = musicTwoRowItemRenderer.subtitle?.runs.orEmpty()
                    val description = subtitleRuns.joinToString("") { it.text }
                    val navBrowseId = musicTwoRowItemRenderer.navigationEndpoint.browseEndpoint?.browseId
                    if (navBrowseId?.startsWith("MPRE") == true) {
                        listContent.add(
                            Content(
                                album = Album(id = navBrowseId, name = title),
                                artists = listOf(),
                                description = null,
                                isExplicit = false,
                                playlistId = null,
                                browseId = navBrowseId,
                                thumbnails =
                                    musicTwoRowItemRenderer.thumbnailRenderer
                                        .musicThumbnailRenderer
                                        ?.thumbnail
                                        ?.thumbnails
                                        ?.toListThumbnail()
                                        ?: listOf(),
                                title = musicTwoRowItemRenderer.title.runs?.firstOrNull()?.text ?: "",
                                videoId = "",
                                views = "",
                            ),
                        )
                    } else {
                        val ytItem1 = RelatedPage.fromMusicTwoRowItemRenderer(musicTwoRowItemRenderer) as PlaylistItem?
                        if (ytItem1 != null) {
                            listContent.add(
                                Content(
                                    album = null,
                                    artists =
                                        listOf(
                                            Artist(
                                                id = ytItem1.author?.id ?: "",
                                                name = ytItem1.author?.name ?: "",
                                            ),
                                        ),
                                    description = description,
                                    isExplicit = ytItem1.explicit,
                                    playlistId = ytItem1.id,
                                    browseId = ytItem1.id,
                                    thumbnails =
                                        musicTwoRowItemRenderer.thumbnailRenderer
                                            .musicThumbnailRenderer
                                            ?.thumbnail
                                            ?.thumbnails
                                            ?.toListThumbnail()
                                            ?: listOf(),
                                    title = ytItem1.title,
                                    videoId = null,
                                    views = null,
                                    radio = null,
                                ),
                            )
                        } else if (!navBrowseId.isNullOrBlank()) {
                            listContent.add(
                                Content(
                                    album = null,
                                    artists = listOf(),
                                    description = description,
                                    isExplicit = false,
                                    playlistId = navBrowseId,
                                    browseId = navBrowseId,
                                    thumbnails =
                                        musicTwoRowItemRenderer.thumbnailRenderer
                                            .musicThumbnailRenderer
                                            ?.thumbnail
                                            ?.thumbnails
                                            ?.toListThumbnail()
                                            ?: listOf(),
                                    title = musicTwoRowItemRenderer.title.runs?.firstOrNull()?.text ?: "",
                                    videoId = null,
                                    views = null,
                                    radio = null,
                                ),
                            )
                        }
                    }
                } else if (musicTwoRowItemRenderer.isPodcast) {
                    listContent.add(
                        Content(
                            album = null,
                            artists = listOf(),
                            description =
                                musicTwoRowItemRenderer.subtitle
                                    ?.runs
                                    ?.joinToString("") { it.text },
                            isExplicit = null,
                            playlistId = null,
                            browseId = musicTwoRowItemRenderer.navigationEndpoint.browseEndpoint?.browseId,
                            thumbnails =
                                musicTwoRowItemRenderer.thumbnailRenderer
                                    .musicThumbnailRenderer
                                    ?.thumbnail
                                    ?.thumbnails
                                    ?.toListThumbnail()
                                    ?: listOf(),
                            title =
                                musicTwoRowItemRenderer.title
                                    .runs
                                    ?.firstOrNull()
                                    ?.text
                                    ?: "",
                            videoId = null,
                            views = null,
                            radio = null,
                        ),
                    )
                }
            }
            for (renderer in listItems) {
                val ytItem = RelatedPage.fromMusicResponsiveListItemRenderer(renderer)
                if (ytItem != null) {
                    listContent.add(
                        Content(
                            album = ytItem.album?.let { Album(name = it.name, id = it.id) },
                            artists = parseSongArtistsAt(renderer, findSongColumns(renderer).artistIndex),
                            description = null,
                            isExplicit = ytItem.explicit,
                            playlistId = null,
                            browseId = null,
                            thumbnails =
                                renderer.thumbnail
                                    ?.musicThumbnailRenderer
                                    ?.thumbnail
                                    ?.thumbnails
                                    ?.toListThumbnail()
                                    ?: listOf(),
                            title = ytItem.title,
                            videoId = ytItem.id,
                            views = "",
                            radio = null,
                            videoType = ytItem.musicVideoType,
                        ),
                    )
                } else {
                    parseSongFlat(renderer, viewString)?.takeIf { !it.videoId.isNullOrBlank() }?.let {
                        listContent.add(it)
                    }
                }
            }
            for (multiRow in multiRowItems) {
                listContent.add(
                    Content(
                        description = multiRow.description?.runs?.firstOrNull()?.text,
                        thumbnails =
                            multiRow.thumbnail
                                ?.musicThumbnailRenderer
                                ?.thumbnail
                                ?.thumbnails
                                ?.toListThumbnail()
                                ?: listOf(),
                        title = multiRow.title?.runs?.firstOrNull()?.text ?: "",
                        videoId = multiRow.onTap?.watchEndpoint?.videoId ?: "",
                        album = null,
                        artists = emptyList(),
                        isExplicit = false,
                        playlistId = null,
                        browseId = null,
                        views = null,
                    ),
                )
            }
            if (title.isNotEmpty() && listContent.isNotEmpty()) {
                list.add(
                    HomeItem(
                        contents = listContent,
                        title = title,
                        subtitle = subtitle,
                        thumbnail = thumbnail,
                        channelId = if (artistChannelId?.contains("UC") == true) artistChannelId else null,
                    ),
                )
            }
        }

            fun handleCarousel(results1: MusicCarouselShelfRenderer) {
                val basicHeader = results1.header?.musicCarouselShelfBasicHeaderRenderer
                val title = basicHeader?.title?.runs?.firstOrNull()?.text ?: ""
                val subtitle = basicHeader?.strapline?.runs?.firstOrNull()?.text
                val thumbnail =
                    basicHeader
                        ?.thumbnail
                        ?.musicThumbnailRenderer
                        ?.thumbnail
                        ?.thumbnails
                        ?.toListThumbnail()
                val artistChannelId =
                    basicHeader
                        ?.title
                        ?.runs
                        ?.firstOrNull()
                        ?.navigationEndpoint
                        ?.browseEndpoint
                        ?.browseId
                parseCarouselOrShelf(
                    title = title,
                    subtitle = subtitle,
                    thumbnail = thumbnail,
                    artistChannelId = artistChannelId,
                    twoRowItems = results1.contents.mapNotNull { it.musicTwoRowItemRenderer },
                    listItems = results1.contents.mapNotNull { it.musicResponsiveListItemRenderer },
                    multiRowItems = results1.contents.mapNotNull { it.musicMultiRowListItemRenderer },
                )
            }

            fun handleShelf(shelf: MusicShelfRenderer) {
                val title = shelf.title?.runs?.firstOrNull()?.text ?: ""
                val items = shelf.contents.orEmpty()
                parseCarouselOrShelf(
                    title = title,
                    subtitle = null,
                    thumbnail = null,
                    artistChannelId = null,
                    twoRowItems = emptyList(),
                    listItems = items.mapNotNull { it.musicResponsiveListItemRenderer },
                    multiRowItems = items.mapNotNull { it.musicMultiRowListItemRenderer },
                )
            }

            fun handleGrid(grid: GridRenderer) {
                val title = grid.header?.gridHeaderRenderer?.title?.runs?.firstOrNull()?.text ?: ""
                parseCarouselOrShelf(
                    title = title,
                    subtitle = null,
                    thumbnail = null,
                    artistChannelId = null,
                    twoRowItems = grid.items.mapNotNull { it.musicTwoRowItemRenderer },
                    listItems = emptyList(),
                    multiRowItems = emptyList(),
                )
            }

        fun handleSection(row: SectionListRenderer.Content) {
            val desc = row.musicDescriptionShelfRenderer
            if (desc != null) {
                val title = desc.header?.runs?.firstOrNull()?.text ?: ""
                val content = desc.description.runs?.firstOrNull()?.text ?: ""
                if (title.isNotEmpty()) {
                    list.add(
                        HomeItem(
                            contents =
                                listOf(
                                    Content(
                                        album = null,
                                        artists = listOf(),
                                        description = content,
                                        isExplicit = null,
                                        playlistId = null,
                                        browseId = null,
                                        thumbnails = listOf(),
                                        title = content,
                                        videoId = null,
                                        views = null,
                                    ),
                                ),
                            title = title,
                        ),
                    )
                }
                return
            }

            row.musicCarouselShelfRenderer?.let(::handleCarousel)
            row.musicShelfRenderer?.let(::handleShelf)
            row.gridRenderer?.let(::handleGrid)
        }

        for (row in data) {
            handleSection(row)
            row.itemSectionRenderer?.contents?.forEach { sub ->
                sub.musicCarouselShelfRenderer?.let(::handleCarousel)
                sub.musicShelfRenderer?.let(::handleShelf)
                sub.gridRenderer?.let(::handleGrid)
            }
        }
    }
    return list
}

internal fun parseSongFlat(
    data: MusicResponsiveListItemRenderer?,
    viewString: String,
): Content? {
    if (data?.flexColumns != null) {
        val column =
            mutableListOf<MusicResponsiveListItemRenderer.FlexColumn.MusicResponsiveListItemFlexColumnRenderer?>()
        // `indices`, not `0..size`: the inclusive range ran one past the end on every call.
        for (i in data.flexColumns.indices) {
            column.add(getFlexColumnItem(data, i))
        }
        // Identify the columns from each one's own pageType instead of assuming an order.
        // Column 2 is not always the album: on a row with no album it holds the view count, which
        // has text but no browseEndpoint — and the previous `browseId!!` threw on exactly that.
        val columns = findSongColumns(data)
        return Content(
            album = parseSongAlbumAt(data, columns.albumIndex),
            artists = parseSongArtistsAt(data, columns.artistIndex),
            description = null,
            isExplicit = null,
            playlistId = null,
            browseId = null,
            thumbnails =
                data.thumbnail
                    ?.musicThumbnailRenderer
                    ?.thumbnail
                    ?.thumbnails
                    ?.toListThumbnail()
                    ?: listOf(),
            title =
                column[0]
                    ?.text
                    ?.runs
                    ?.firstOrNull()
                    ?.text ?: "",
            videoId =
                column[0]
                    ?.text
                    ?.runs
                    ?.firstOrNull()
                    ?.navigationEndpoint
                    ?.watchEndpoint
                    ?.videoId
                    ?: "",
            // A row shows either an album or a view count, never both — so a row that resolved an
            // album column reports no views, exactly as before. Only the detection changed: the
            // count is now recognised by its shape rather than by "whatever the last run of
            // column 1 happens to be", which picked up the album name on rows laid out differently.
            views = if (columns.albumIndex != null) null else parseSongViews(data) ?: "",
        )
    } else {
        return null
    }
}

fun getFlexColumnItem(
    data: MusicResponsiveListItemRenderer,
    index: Int,
): MusicResponsiveListItemRenderer.FlexColumn.MusicResponsiveListItemFlexColumnRenderer? =
    if (data.flexColumns.size <= index ||
        data.flexColumns[index].musicResponsiveListItemFlexColumnRenderer.text == null ||
        data.flexColumns[index]
            .musicResponsiveListItemFlexColumnRenderer.text
            ?.runs == null
    ) {
        null
    } else {
        data.flexColumns[index].musicResponsiveListItemFlexColumnRenderer
    }

internal fun parsePlaylist(
    data: MusicTwoRowItemRenderer,
    viewString: String,
): Content {
    val subtitle = data.subtitle
    var description = ""
    var count = ""
    val author: MutableList<Artist> = mutableListOf()
    val thumbnails =
        data.thumbnailRenderer
            ?.musicThumbnailRenderer
            ?.thumbnail
            ?.thumbnails
    if (subtitle != null) {
        if (subtitle.runs != null) {
            for (run in subtitle.runs!!) {
                description += run.text
            }
            if (subtitle.runs!!.size == 3) {
                if (data.subtitle!!
                        .runs
                        ?.get(2)
                        ?.text
                        ?.split(" ")
                        ?.get(0) != null
                ) {
                    count +=
                        data.subtitle!!
                            .runs
                            ?.get(2)
                            ?.text
                            ?.split(" ")
                            ?.get(0)
                }
                author.addAll(parseSongArtistsRuns(subtitle.runs!!.take(1)))
            }
        }
    }
    Logger.w("parse_playlist", description)
    return Content(
        album = null,
        artists = author,
        description = description,
        isExplicit = false,
        playlistId =
            data.title
                ?.runs
                ?.get(0)
                ?.navigationEndpoint
                ?.browseEndpoint
                ?.browseId,
        browseId = null,
        thumbnails = thumbnails?.toListThumbnail() ?: listOf(),
        title =
            data.title
                ?.runs
                ?.get(0)
                ?.text ?: "",
        videoId = null,
        views = null,
    )
}

/**
 * Picks the artists out of a run list, skipping the " • " separators at odd positions.
 *
 * Runs that are really a duration, a release year or a view count are dropped by
 * [classifySongRun], which decides from structure and shape rather than by matching a localised
 * word. The previous approach compared each run against the caller's localised "views" string with
 * its first five characters chopped off — that mismatched on any locale it was not written for and
 * let "1.2M plays" through as an artist name, and it threw outright when the string was shorter
 * than five characters.
 */
internal fun parseSongArtistsRuns(runs: List<Run>): List<Artist> {
    val artists = mutableListOf<Artist>()
    // Step over separators. `indices step 2` also fixes an out-of-bounds read the old
    // `0..(runs.size / 2)` bound produced whenever the list had an even number of runs.
    for (i in runs.indices step 2) {
        val run = runs[i]
        if (classifySongRun(run) != SongRunType.ARTIST) continue
        artists.add(
            Artist(
                name = run.text,
                id = run.navigationEndpoint?.browseEndpoint?.browseId,
            ),
        )
    }
    Logger.d("artists_log", artists.toString())
    return artists
}

fun Thumbnail.toThumbnail(): com.manikandan.domain.data.model.searchResult.songs.Thumbnail =
    com.manikandan.domain.data.model.searchResult.songs.Thumbnail(
        height = this.height ?: 0,
        url = this.url,
        width = this.width ?: 0,
    )

fun List<Thumbnail>.toListThumbnail(): List<com.manikandan.domain.data.model.searchResult.songs.Thumbnail> {
    val list = mutableListOf<com.manikandan.domain.data.model.searchResult.songs.Thumbnail>()
    this.forEach {
        list.add(it.toThumbnail())
    }
    return list
}

internal fun parseNewRelease(
    explore: ExplorePage,
    newReleaseString: String,
    musicVideoString: String,
): ArrayList<HomeItem> {
    val result = arrayListOf<HomeItem>()
    result.add(
        HomeItem(
            title = newReleaseString,
            contents =
                explore.released.map {
                    Content(
                        album = null,
                        artists =
                            it.artists?.map { artist ->
                                Artist(
                                    id = artist.id ?: "",
                                    name = artist.name,
                                )
                            } ?: listOf(),
                        description = it.artists?.firstOrNull()?.name ?: "YouTube Music",
                        isExplicit = it.explicit,
                        playlistId = null,
                        browseId = it.browseId,
                        thumbnails =
                            listOf(
                                com.manikandan.domain.data.model.searchResult.songs.Thumbnail(
                                    522,
                                    it.thumbnail,
                                    522,
                                ),
                            ),
                        title = it.title,
                        videoId = null,
                        views = null,
                        radio = null,
                    )
                },
        ),
    )
    result.add(
        HomeItem(
            title = musicVideoString,
            contents =
                explore.musicVideo.map { videoItem ->
                    val artists =
                        videoItem.artists
                            .map {
                                Artist(
                                    name = it.name,
                                    id = it.id,
                                )
                            }.toMutableList()
                    if (artists.lastOrNull()?.id == null &&
                        artists.lastOrNull()?.name?.contains(
                            Regex("\\d"),
                        ) == true
                    ) {
                        runCatching { artists.removeAt(artists.lastIndex) }
                            .onSuccess {
                                Logger.i("parse_mixed_content", "Removed last artist")
                            }.onFailure {
                                Logger.e("parse_mixed_content", "Failed to remove last artist")
                                it.printStackTrace()
                            }
                    }
                    Content(
                        album =
                            videoItem.album?.let {
                                Album(
                                    name = it.name,
                                    id = it.id,
                                )
                            },
                        artists = artists,
                        description = null,
                        isExplicit = videoItem.explicit,
                        playlistId = null,
                        browseId = null,
                        thumbnails =
                            listOf(
                                com.manikandan.domain.data.model.searchResult.songs.Thumbnail(
                                    522,
                                    videoItem.thumbnail,
                                    1080,
                                ),
                            ),
                        title = videoItem.title,
                        videoId = videoItem.id,
                        views = videoItem.view,
                        durationSeconds = videoItem.duration,
                        radio = null,
                    )
                },
        ),
    )
    return result
}