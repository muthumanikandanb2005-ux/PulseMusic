package com.manikandan.data.parser

import com.manikandan.domain.data.model.browse.artist.ResultPlaylist
import com.manikandan.domain.data.model.home.chart.Artists
import com.manikandan.domain.data.model.home.chart.Chart
import com.manikandan.domain.data.model.home.chart.ChartItemPlaylist
import com.manikandan.domain.data.model.home.chart.ItemArtist
import com.manikandan.kotlinytmusicscraper.models.MusicCarouselShelfRenderer
import com.manikandan.kotlinytmusicscraper.models.SectionListRenderer

internal fun parseChart(data: SectionListRenderer?): Chart? {
    val content = data?.contents ?: return null
    val listArtistItem: ArrayList<ItemArtist> = arrayListOf()
    val listItemPlaylist: ArrayList<ChartItemPlaylist> = arrayListOf()
    content.forEach {
        val contents = it.musicCarouselShelfRenderer?.contents ?: return@forEach
        val firstBrowseEndpoint =
            contents
                .firstOrNull()
                ?.musicResponsiveListItemRenderer
                ?.navigationEndpoint
                ?.browseEndpoint
        if (firstBrowseEndpoint
                ?.browseEndpointContextSupportedConfigs
                ?.browseEndpointContextMusicConfig
                ?.pageType == "MUSIC_PAGE_TYPE_ARTIST" ||
            firstBrowseEndpoint?.browseId?.startsWith("UC") == true
        ) {
            parseArtistChart(contents)?.let { listArtistItem.addAll(it) }
        } else {
            val mappedPlaylists =
                contents.mapNotNull { contentItem ->
                    val renderer = contentItem.musicTwoRowItemRenderer ?: return@mapNotNull null
                    val id = renderer.navigationEndpoint.browseEndpoint?.browseId ?: return@mapNotNull null
                    ResultPlaylist(
                        id = id,
                        thumbnails =
                            renderer.thumbnailRenderer
                                .musicThumbnailRenderer
                                ?.thumbnail
                                ?.thumbnails
                                ?.toListThumbnail()
                                ?: emptyList(),
                        title = renderer.title.runs?.firstOrNull()?.text ?: "",
                        author =
                            renderer.subtitle
                                ?.runs
                                ?.joinToString(separator = " ") { it.text }
                                ?: "",
                    )
                }
            if (mappedPlaylists.isNotEmpty()) {
                listItemPlaylist.add(
                    ChartItemPlaylist(
                        title =
                            it.musicCarouselShelfRenderer
                                ?.header
                                ?.musicCarouselShelfBasicHeaderRenderer
                                ?.title
                                ?.runs
                                ?.firstOrNull()
                                ?.text ?: "",
                        playlists = mappedPlaylists,
                    ),
                )
            }
        }
    }
    return Chart(
        artists = Artists(itemArtists = listArtistItem, playlist = ""),
        countries = null,
        listChartItem = listItemPlaylist,
    )
}

internal fun parseArtistChart(contents: List<MusicCarouselShelfRenderer.Content>?): ArrayList<ItemArtist>? =
    if (contents != null) {
        val artists: ArrayList<ItemArtist> = arrayListOf()
        for (i in contents.indices) {
            val content = contents[i]
            if (content.musicResponsiveListItemRenderer != null) {
                val renderer = content.musicResponsiveListItemRenderer ?: continue
                val title =
                    renderer.flexColumns
                        .firstOrNull()
                        ?.musicResponsiveListItemFlexColumnRenderer
                        ?.text
                        ?.runs
                        ?.firstOrNull()
                        ?.text
                val subscriber =
                    renderer.flexColumns
                        .getOrNull(1)
                        ?.musicResponsiveListItemFlexColumnRenderer
                        ?.text
                        ?.runs
                        ?.firstOrNull()
                        ?.text
                val thumbnails =
                    renderer.thumbnail
                        ?.musicThumbnailRenderer
                        ?.thumbnail
                        ?.thumbnails
                val artistId =
                    renderer.navigationEndpoint
                        ?.browseEndpoint
                        ?.browseId
                artists.add(
                    ItemArtist(
                        browseId = artistId ?: "",
                        rank = "${i + 1}",
                        subscribers = subscriber ?: "",
                        thumbnails = thumbnails?.toListThumbnail() ?: listOf(),
                        title = title ?: "",
                        trend = "",
                    ),
                )
            }
        }
        artists
    } else {
        null
    }