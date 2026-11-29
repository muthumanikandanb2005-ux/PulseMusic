package com.manikandan.data.parser

import com.manikandan.domain.data.entities.SetVideoIdEntity
import com.manikandan.domain.data.model.browse.album.Track
import com.manikandan.domain.data.model.browse.playlist.Author
import com.manikandan.domain.data.model.browse.playlist.PlaylistBrowse
import com.manikandan.domain.data.model.podcast.PodcastBrowse
import com.manikandan.domain.data.model.searchResult.playlists.PlaylistsResult
import com.manikandan.domain.data.model.searchResult.songs.Album
import com.manikandan.domain.data.model.searchResult.songs.Artist
import com.manikandan.domain.data.model.searchResult.songs.Thumbnail
import com.manikandan.domain.extension.now
import com.manikandan.kotlinytmusicscraper.models.MusicShelfRenderer
import com.manikandan.kotlinytmusicscraper.models.SectionListRenderer
import com.manikandan.kotlinytmusicscraper.models.response.BrowseResponse
import com.manikandan.kotlinytmusicscraper.models.response.SearchResponse
import com.manikandan.kotlinytmusicscraper.pages.PodcastItem
import com.manikandan.logger.Logger
import kotlinx.datetime.LocalDateTime

internal fun parsePlaylistData(
    header: Any?,
    listContent: List<MusicShelfRenderer.Content>,
    playlistId: String,
    viewString: String,
): PlaylistBrowse? {
    val cleanId = playlistId.removePrefix("VL")
    var title = ""
    val listAuthor: ArrayList<Author> = arrayListOf()
    var duration = ""
    var description = ""
    val listThumbnails: ArrayList<Thumbnail> = arrayListOf()
    var year = now().year.toString()
    var trackCount = 0

    fun parseTrackCountInt(raw: String?): Int {
        val token = raw
            ?.split("\\s+".toRegex())
            ?.firstOrNull()
            ?.replace(",", "")
            ?.replace(".", "")
            ?.filter { it.isDigit() }
        return token?.toIntOrNull() ?: 0
    }

    fun parseResponsiveHeader(r: SectionListRenderer.Content.MusicResponsiveHeaderRenderer) {
        title = r.title?.runs?.firstOrNull()?.text.orEmpty()
        Logger.d("PlaylistParser", "title: $title")
        val secondSubtitle = r.secondSubtitle?.runs
        if (!secondSubtitle.isNullOrEmpty()) {
            trackCount =
                if (secondSubtitle.size >= 5) {
                    parseTrackCountInt(secondSubtitle.getOrNull(2)?.text)
                } else {
                    parseTrackCountInt(secondSubtitle.firstOrNull()?.text)
                }
        }
        year = r.subtitle?.runs?.lastOrNull()?.text ?: now().year.toString()
        val firstStrapRun = r.straplineTextOne?.runs?.firstOrNull()
        val author =
            Author(
                id =
                    firstStrapRun?.navigationEndpoint?.browseEndpoint?.browseId
                        ?: r.facepile
                            ?.avatarStackViewModel
                            ?.rendererContext
                            ?.commandContext
                            ?.onTap
                            ?.innertubeCommand
                            ?.browseEndpoint
                            ?.browseId
                        ?: "",
                name =
                    firstStrapRun?.text
                        ?: r.facepile?.avatarStackViewModel?.text?.content
                        ?: "YouTube Music",
            )
        listAuthor.add(author)
        Logger.d("PlaylistParser", "author: $author")
        Logger.w("PlaylistParser", "secondSubtitle: $secondSubtitle")
        if (!secondSubtitle.isNullOrEmpty() && secondSubtitle.size > 4) {
            duration += secondSubtitle.getOrNull(4)?.text.orEmpty()
        } else if (!secondSubtitle.isNullOrEmpty() && secondSubtitle.size == 3) {
            duration += secondSubtitle.getOrNull(2)?.text.orEmpty()
        }
        Logger.d("PlaylistParser", "duration: $duration")
        r.description
            ?.musicDescriptionShelfRenderer
            ?.description
            ?.runs
            ?.forEach { run -> description += run.text }
        r.thumbnail
            ?.musicThumbnailRenderer
            ?.thumbnail
            ?.thumbnails
            ?.toListThumbnail()
            ?.let { listThumbnails.addAll(it) }
    }

    fun parseDetailHeader(d: BrowseResponse.Header.MusicDetailHeaderRenderer) {
        title = d.title.runs?.firstOrNull()?.text.orEmpty()
        Logger.d("PlaylistParser", "title: $title")
        val subtitleRuns = d.subtitle.runs
        if (!subtitleRuns.isNullOrEmpty() && subtitleRuns.size > 2) {
            val authorRun = subtitleRuns.getOrNull(2)
            val author =
                Author(
                    id = authorRun?.navigationEndpoint?.browseEndpoint?.browseId.orEmpty(),
                    name = authorRun?.text.orEmpty(),
                )
            listAuthor.add(author)
            Logger.d("PlaylistParser", "author: $author")
        }
        val secondSubtitle = d.secondSubtitle.runs
        Logger.w("PlaylistParser", "secondSubtitle: $secondSubtitle")
        if (!secondSubtitle.isNullOrEmpty()) {
            trackCount = parseTrackCountInt(secondSubtitle.firstOrNull()?.text)
            if (secondSubtitle.size > 4) {
                duration += secondSubtitle.getOrNull(4)?.text.orEmpty()
            } else if (secondSubtitle.size > 2) {
                duration += secondSubtitle.getOrNull(2)?.text.orEmpty()
            }
        }
        Logger.d("PlaylistParser", "duration: $duration")
        d.description?.runs?.forEach { run -> description += run.text }
        if (!subtitleRuns.isNullOrEmpty() && subtitleRuns.size > 4) {
            year = subtitleRuns.getOrNull(4)?.text ?: now().year.toString()
        }
        d.thumbnail.croppedSquareThumbnailRenderer
            ?.thumbnail
            ?.thumbnails
            ?.toListThumbnail()
            ?.let { listThumbnails.addAll(it) }
    }

    when (header) {
        is BrowseResponse.Header.MusicDetailHeaderRenderer -> {
            parseDetailHeader(header)
        }

        is BrowseResponse.Header.MusicEditablePlaylistDetailHeaderRenderer -> {
            val responsive = header.header.musicResponsiveHeaderRenderer
            val detail = header.header.musicDetailHeaderRenderer
            when {
                responsive != null -> parseResponsiveHeader(responsive)
                detail != null -> parseDetailHeader(detail)
            }
        }

        is SectionListRenderer.Content.MusicResponsiveHeaderRenderer -> {
            parseResponsiveHeader(header)
        }

        is BrowseResponse.Header.MusicImmersiveHeaderRenderer -> {
            title = header.title.runs?.firstOrNull()?.text.orEmpty()
            header.description?.runs?.forEach { description += it.text }
            header.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails?.toListThumbnail()?.let { listThumbnails.addAll(it) }
        }

        is BrowseResponse.Header.MusicHeaderRenderer -> {
            title = header.title.runs?.firstOrNull()?.text.orEmpty()
        }
    }
    Logger.d("PlaylistParser", "description: $description")
    val listTrack: MutableList<Track> = arrayListOf()
    for (content in listContent) {
        val renderer = content.musicResponsiveListItemRenderer
        val columns = renderer?.let { findSongColumns(it) }
        val durationText =
            renderer
                ?.fixedColumns
                ?.firstOrNull()
                ?.musicResponsiveListItemFlexColumnRenderer
                ?.text
                ?.runs
                ?.firstOrNull()
                ?.text
        val track =
            Track(
                album =
                    renderer?.let { parseSongAlbumAt(it, columns?.albumIndex) }
                        ?: renderer
                            ?.menu
                            ?.menuRenderer
                            ?.items
                            ?.find { it.menuNavigationItemRenderer?.icon?.iconType == "ALBUM" }
                            ?.menuNavigationItemRenderer
                            ?.navigationEndpoint
                            ?.browseEndpoint
                            ?.browseId
                            ?.let { Album(id = it, name = "") },
                artists =
                    renderer?.let { parseSongArtistsAt(it, columns?.artistIndex) }
                        ?: listOf(),
                duration = durationText.orEmpty(),
                durationSeconds = parseDurationSeconds(durationText),
                isAvailable = false,
                isExplicit =
                    renderer?.badges?.any {
                        it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                    } == true,
                likeStatus = "INDIFFERENT",
                thumbnails =
                    content.musicResponsiveListItemRenderer
                        ?.thumbnail
                        ?.musicThumbnailRenderer
                        ?.thumbnail
                        ?.thumbnails
                        ?.toListThumbnail()
                        ?: listOf(),
                title =
                    renderer
                        ?.flexColumns
                        ?.getOrNull(columns?.titleIndex ?: 0)
                        ?.musicResponsiveListItemFlexColumnRenderer
                        ?.text
                        ?.runs
                        ?.firstOrNull()
                        ?.text ?: "",
                videoId = renderer?.videoId ?: "",
                videoType = renderer?.musicVideoType,
                category = null,
                feedbackTokens = null,
                resultType = null,
                year = null,
            )
        if (track.videoId != "") {
            listTrack.add(track)
        }
    }
    if (header == null && listTrack.isEmpty()) {
        return null
    }
    if (title.isBlank()) {
        title = cleanId.ifBlank { "YouTube Music Playlist" }
    }
    if (listThumbnails.isEmpty()) {
        listTrack.firstOrNull()?.thumbnails?.let { listThumbnails.addAll(it) }
    }
    Logger.d("PlaylistParser", "description: $description")
    Logger.d("PlaylistParser", "trackCount: $trackCount")
    Logger.d("PlaylistParser", "year: $year")
    return PlaylistBrowse(
        author = listAuthor.firstOrNull() ?: Author("", "YouTube Music"),
        description = description,
        duration = duration,
        durationSeconds = 0,
        id = cleanId.ifBlank { playlistId },
        privacy = "PUBLIC",
        thumbnails = listThumbnails,
        title = title,
        trackCount = if (trackCount == 0) listTrack.size else trackCount,
        tracks = listTrack,
        year = year,
    )
}

internal fun parseSetVideoId(
    playlistId: String,
    listContent: List<MusicShelfRenderer.Content>,
): ArrayList<SetVideoIdEntity> {
    val listSetVideoId: ArrayList<SetVideoIdEntity> = arrayListOf()
    for (content in listContent) {
        val videoId = content.musicResponsiveListItemRenderer?.playlistItemData?.videoId
        val setVideoId =
            content.musicResponsiveListItemRenderer
                ?.menu
                ?.menuRenderer
                ?.items
                ?.find { it.menuServiceItemRenderer?.icon?.iconType == "REMOVE_FROM_PLAYLIST" }
                ?.menuServiceItemRenderer
                ?.serviceEndpoint
                ?.playlistEditEndpoint
                ?.actions
                ?.get(
                    0,
                )?.setVideoId
        if (videoId != null && setVideoId != null) {
            listSetVideoId.add(SetVideoIdEntity(videoId, setVideoId, playlistId))
        } else {
            Logger.d("PlaylistParser", "videoId or setVideoId is null")
        }
    }
    Logger.w("PlaylistParser", "listSetVideoId: $listSetVideoId")
    return listSetVideoId
}

internal fun parsePodcast(list: List<PodcastItem>): ArrayList<PlaylistsResult> {
    val listPlaylist: ArrayList<PlaylistsResult> = arrayListOf()
    for (item in list) {
        listPlaylist.add(
            PlaylistsResult(
                author = item.author.name,
                browseId = item.id,
                category = "podcast",
                itemCount = "",
                resultType = "Podcast",
                thumbnails = item.thumbnail.thumbnails.toListThumbnail(),
                title = item.title,
            ),
        )
    }
    return listPlaylist
}

internal fun parsePodcastData(
    listContent: List<MusicShelfRenderer.Content>?,
    author: Artist?,
): List<PodcastBrowse.EpisodeItem> {
    if (listContent == null || author == null) {
        return emptyList()
    } else {
        val listEpisode: ArrayList<PodcastBrowse.EpisodeItem> = arrayListOf()
        listContent.forEach { content ->
            listEpisode.add(
                PodcastBrowse.EpisodeItem(
                    title =
                        content.musicMultiRowListItemRenderer
                            ?.title
                            ?.runs
                            ?.firstOrNull()
                            ?.text
                            ?: "",
                    author = author,
                    description =
                        content.musicMultiRowListItemRenderer?.description?.runs?.joinToString(
                            separator = "",
                        ) { it.text } ?: "",
                    thumbnail =
                        content.musicMultiRowListItemRenderer
                            ?.thumbnail
                            ?.musicThumbnailRenderer
                            ?.thumbnail
                            ?.thumbnails
                            ?.toListThumbnail()
                            ?: emptyList<Thumbnail>(),
                    createdDay =
                        content.musicMultiRowListItemRenderer
                            ?.subtitle
                            ?.runs
                            ?.firstOrNull()
                            ?.text
                            ?: "",
                    durationString =
                        content.musicMultiRowListItemRenderer
                            ?.playbackProgress
                            ?.musicPlaybackProgressRenderer
                            ?.durationText
                            ?.runs
                            ?.lastOrNull()
                            ?.text ?: "",
                    videoId =
                        content.musicMultiRowListItemRenderer
                            ?.onTap
                            ?.watchEndpoint
                            ?.videoId
                            ?: "",
                ),
            )
        }

        return listEpisode
    }
}

internal fun parsePodcastContinueData(
    listContent: List<SearchResponse.ContinuationContents.MusicShelfContinuation.Content>?,
    author: Artist?,
): List<PodcastBrowse.EpisodeItem> {
    if (listContent == null || author == null) {
        return emptyList()
    } else {
        val listEpisode: ArrayList<PodcastBrowse.EpisodeItem> = arrayListOf()
        listContent.forEach { content ->
            listEpisode.add(
                PodcastBrowse.EpisodeItem(
                    title =
                        content.musicMultiRowListItemRenderer
                            ?.title
                            ?.runs
                            ?.firstOrNull()
                            ?.text
                            ?: "",
                    author = author,
                    description =
                        content.musicMultiRowListItemRenderer?.description?.runs?.joinToString(
                            separator = "",
                        ) { it.text } ?: "",
                    thumbnail =
                        content.musicMultiRowListItemRenderer
                            ?.thumbnail
                            ?.musicThumbnailRenderer
                            ?.thumbnail
                            ?.thumbnails
                            ?.toListThumbnail()
                            ?: emptyList<Thumbnail>(),
                    createdDay =
                        content.musicMultiRowListItemRenderer
                            ?.subtitle
                            ?.runs
                            ?.firstOrNull()
                            ?.text
                            ?: "",
                    durationString =
                        content.musicMultiRowListItemRenderer
                            ?.subtitle
                            ?.runs
                            ?.lastOrNull()
                            ?.text
                            ?: "",
                    videoId =
                        content.musicMultiRowListItemRenderer
                            ?.onTap
                            ?.watchEndpoint
                            ?.videoId
                            ?: "",
                ),
            )
        }

        return listEpisode
    }
}