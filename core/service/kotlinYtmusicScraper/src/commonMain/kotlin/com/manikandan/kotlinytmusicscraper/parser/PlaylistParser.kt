package com.manikandan.kotlinytmusicscraper.parser

import com.manikandan.kotlinytmusicscraper.models.MusicResponsiveListItemRenderer
import com.manikandan.kotlinytmusicscraper.models.MusicShelfRenderer
import com.manikandan.kotlinytmusicscraper.models.SongItem
import com.manikandan.kotlinytmusicscraper.models.WatchEndpoint
import com.manikandan.kotlinytmusicscraper.models.getContinuation
import com.manikandan.kotlinytmusicscraper.models.response.BrowseResponse
import com.manikandan.kotlinytmusicscraper.models.response.LikeStatus
import com.manikandan.logger.Logger

private fun BrowseResponse.findPlaylistShelfContents(): List<MusicShelfRenderer.Content>? {
    val tabContents =
        (
            this.contents
                ?.singleColumnBrowseResultsRenderer
                ?.tabs
                ?: this.contents?.twoColumnBrowseResultsRenderer?.tabs
        )?.firstOrNull()
            ?.tabRenderer
            ?.content
            ?.sectionListRenderer
            ?.contents
    val secondaryContents =
        this.contents
            ?.twoColumnBrowseResultsRenderer
            ?.secondaryContents
            ?.sectionListRenderer
            ?.contents
    val rootContents = this.contents?.sectionListRenderer?.contents

    for (sectionList in listOfNotNull(secondaryContents, tabContents, rootContents)) {
        for (item in sectionList) {
            item.musicPlaylistShelfRenderer?.contents?.takeIf { it.isNotEmpty() }?.let { return it }
            item.musicShelfRenderer?.contents?.takeIf { it.isNotEmpty() }?.let { return it }
            item.itemSectionRenderer?.contents?.forEach { sub ->
                sub.musicPlaylistShelfRenderer?.contents?.takeIf { it.isNotEmpty() }?.let { return it }
                sub.musicShelfRenderer?.contents?.takeIf { it.isNotEmpty() }?.let { return it }
            }
        }
    }
    return null
}

fun BrowseResponse.fromPlaylistToTrack(): List<SongItem> =
    findPlaylistShelfContents()
        ?.mapNotNull { content ->
            content.toSongItem()
        } ?: emptyList()

fun BrowseResponse.fromPlaylistToTrackWithSetVideoId(): List<Pair<SongItem, String>> =
    findPlaylistShelfContents()
        ?.mapNotNull { content ->
            Pair(
                content.toSongItem() ?: return@mapNotNull null,
                content.toPlaylistItemData()?.playlistSetVideoId ?: return@mapNotNull null,
            )
        } ?: emptyList()

fun BrowseResponse.fromPlaylistContinuationToTracks(): List<SongItem> {
    val fromActions =
        this.onResponseReceivedActions
            ?.firstOrNull()
            ?.appendContinuationItemsAction
            ?.continuationItems
            ?.mapNotNull {
                it.musicResponsiveListItemRenderer?.let { renderer ->
                    MusicShelfRenderer.Content(
                        musicResponsiveListItemRenderer = renderer,
                        musicMultiRowListItemRenderer = null,
                        continuationItemRenderer = null,
                    ).toSongItem()
                }
            }
            ?.takeIf { it.isNotEmpty() }
    if (fromActions != null) return fromActions

    val contents =
        this.continuationContents
            ?.musicPlaylistShelfContinuation
            ?.contents
            ?: this.continuationContents
                ?.musicShelfContinuation
                ?.contents
                ?.mapNotNull { it.musicResponsiveListItemRenderer }
                ?.map {
                    MusicShelfRenderer.Content(
                        musicResponsiveListItemRenderer = it,
                        musicMultiRowListItemRenderer = null,
                        continuationItemRenderer = null,
                    )
                }
            ?: this.continuationContents
                ?.sectionListContinuation
                ?.contents
                ?.firstNotNullOfOrNull {
                    it.musicPlaylistShelfRenderer?.contents
                        ?: it.musicShelfRenderer?.contents
                        ?: it.itemSectionRenderer?.contents?.firstNotNullOfOrNull { sub ->
                            sub.musicPlaylistShelfRenderer?.contents ?: sub.musicShelfRenderer?.contents
                        }
                }
    return contents?.mapNotNull { it.toSongItem() } ?: emptyList()
}

fun BrowseResponse.fromPlaylistContinuationToTrackWithSetVideoId(): List<Pair<SongItem, String>> {
    val fromActions =
        this.onResponseReceivedActions
            ?.firstOrNull()
            ?.appendContinuationItemsAction
            ?.continuationItems
            ?.mapNotNull { item ->
                val renderer = item.musicResponsiveListItemRenderer ?: return@mapNotNull null
                val content =
                    MusicShelfRenderer.Content(
                        musicResponsiveListItemRenderer = renderer,
                        musicMultiRowListItemRenderer = null,
                        continuationItemRenderer = null,
                    )
                val song = content.toSongItem() ?: return@mapNotNull null
                val setVideoId = content.toPlaylistItemData()?.playlistSetVideoId ?: return@mapNotNull null
                song to setVideoId
            }?.takeIf { it.isNotEmpty() }
    if (fromActions != null) return fromActions

    val contents =
        this.continuationContents
            ?.musicPlaylistShelfContinuation
            ?.contents
            ?: this.continuationContents
                ?.sectionListContinuation
                ?.contents
                ?.firstNotNullOfOrNull {
                    it.musicPlaylistShelfRenderer?.contents ?: it.musicShelfRenderer?.contents
                }
    return contents?.mapNotNull { content ->
        Pair(
            content.toSongItem() ?: return@mapNotNull null,
            content.toPlaylistItemData()?.playlistSetVideoId ?: return@mapNotNull null,
        )
    } ?: emptyList()
}

fun BrowseResponse.getPlaylistContinuation(): String? =
    this.onResponseReceivedActions
        ?.firstOrNull()
        ?.appendContinuationItemsAction
        ?.continuationItems
        ?.lastOrNull()
        ?.continuationItemRenderer
        ?.continuationEndpoint
        ?.continuationCommand
        ?.token
        ?: this.contents
            ?.twoColumnBrowseResultsRenderer
            ?.secondaryContents
            ?.sectionListRenderer
            ?.contents
            ?.firstNotNullOfOrNull { section ->
                section.musicPlaylistShelfRenderer?.contents?.lastOrNull()?.continuationItemRenderer?.continuationEndpoint?.continuationCommand?.token
                    ?: section.musicPlaylistShelfRenderer?.continuations?.getContinuation()
                    ?: section.musicShelfRenderer?.contents?.lastOrNull()?.continuationItemRenderer?.continuationEndpoint?.continuationCommand?.token
                    ?: section.musicShelfRenderer?.continuations?.getContinuation()
            }
        ?: this.contents
            ?.singleColumnBrowseResultsRenderer
            ?.tabs
            ?.firstOrNull()
            ?.tabRenderer
            ?.content
            ?.sectionListRenderer
            ?.contents
            ?.firstNotNullOfOrNull { section ->
                section.musicPlaylistShelfRenderer?.contents?.lastOrNull()?.continuationItemRenderer?.continuationEndpoint?.continuationCommand?.token
                    ?: section.musicPlaylistShelfRenderer?.continuations?.getContinuation()
                    ?: section.musicShelfRenderer?.contents?.lastOrNull()?.continuationItemRenderer?.continuationEndpoint?.continuationCommand?.token
                    ?: section.musicShelfRenderer?.continuations?.getContinuation()
            }
        ?: this.contents
            ?.singleColumnBrowseResultsRenderer
            ?.tabs
            ?.firstOrNull()
            ?.tabRenderer
            ?.content
            ?.sectionListRenderer
            ?.continuations
            ?.getContinuation()
        ?: this.contents
            ?.twoColumnBrowseResultsRenderer
            ?.secondaryContents
            ?.sectionListRenderer
            ?.continuations
            ?.getContinuation()
        ?: this.continuationContents
            ?.musicPlaylistShelfContinuation
            ?.continuations
            ?.getContinuation()
        ?: this.continuationContents
            ?.musicShelfContinuation
            ?.continuations
            ?.getContinuation()
        ?: this.continuationContents
            ?.sectionListContinuation
            ?.continuations
            ?.getContinuation()

fun BrowseResponse.getContinuePlaylistContinuation(): String? =
    this.continuationContents
        ?.musicPlaylistShelfContinuation
        ?.continuations
        ?.getContinuation()
        ?: this.continuationContents
            ?.musicShelfContinuation
            ?.continuations
            ?.getContinuation()
        ?: this.continuationContents
            ?.sectionListContinuation
            ?.continuations
            ?.getContinuation()
        ?: this.onResponseReceivedActions
            ?.firstOrNull()
            ?.appendContinuationItemsAction
            ?.continuationItems
            ?.lastOrNull()
            ?.continuationItemRenderer
            ?.continuationEndpoint
            ?.continuationCommand
            ?.token

fun BrowseResponse.getPlaylistRadioEndpoint(): WatchEndpoint? {
    val header =
        this.header?.musicDetailHeaderRenderer
            ?: this.header
                ?.musicEditablePlaylistDetailHeaderRenderer
                ?.header
                ?.musicDetailHeaderRenderer
    if (header != null) {
        return header.menu.menuRenderer.items
            .find {
                it.menuNavigationItemRenderer?.icon?.iconType == "MIX"
            }?.menuNavigationItemRenderer
            ?.navigationEndpoint
            ?.watchPlaylistEndpoint
    } else {
        return this.contents
            ?.twoColumnBrowseResultsRenderer
            ?.tabs
            ?.firstOrNull()
            ?.tabRenderer
            ?.content
            ?.sectionListRenderer
            ?.contents
            ?.firstOrNull()
            ?.musicEditablePlaylistDetailHeaderRenderer
            ?.header
            ?.musicResponsiveHeaderRenderer
            ?.buttons
            ?.lastOrNull()
            ?.menuRenderer
            ?.items
            ?.find {
                it.menuNavigationItemRenderer?.icon?.iconType == "MIX"
            }?.menuNavigationItemRenderer
            ?.navigationEndpoint
            ?.watchPlaylistEndpoint
            ?: this.contents
                ?.twoColumnBrowseResultsRenderer
                ?.tabs
                ?.firstOrNull()
                ?.tabRenderer
                ?.content
                ?.sectionListRenderer
                ?.contents
                ?.firstOrNull()
                ?.musicResponsiveHeaderRenderer
                ?.buttons
                ?.findLast { it.menuRenderer != null }
                ?.menuRenderer
                ?.items
                ?.find {
                    it.menuNavigationItemRenderer?.icon?.iconType == "MIX"
                }?.menuNavigationItemRenderer
                ?.navigationEndpoint
                ?.watchPlaylistEndpoint
    }
}

fun BrowseResponse.getPlaylistShuffleEndpoint(): WatchEndpoint? {
    val header =
        this.header?.musicDetailHeaderRenderer
            ?: this.header
                ?.musicEditablePlaylistDetailHeaderRenderer
                ?.header
                ?.musicDetailHeaderRenderer
    if (header != null) {
        return header.menu.menuRenderer.topLevelButtons
            ?.firstOrNull()
            ?.buttonRenderer
            ?.navigationEndpoint
            ?.watchPlaylistEndpoint
    } else {
        return this.contents
            ?.twoColumnBrowseResultsRenderer
            ?.tabs
            ?.firstOrNull()
            ?.tabRenderer
            ?.content
            ?.sectionListRenderer
            ?.contents
            ?.firstOrNull()
            ?.musicEditablePlaylistDetailHeaderRenderer
            ?.header
            ?.musicResponsiveHeaderRenderer
            ?.buttons
            ?.lastOrNull()
            ?.menuRenderer
            ?.items
            ?.find {
                it.menuNavigationItemRenderer?.icon?.iconType == "MUSIC_SHUFFLE"
            }?.menuNavigationItemRenderer
            ?.navigationEndpoint
            ?.watchPlaylistEndpoint
            ?: this.contents
                ?.twoColumnBrowseResultsRenderer
                ?.tabs
                ?.firstOrNull()
                ?.tabRenderer
                ?.content
                ?.sectionListRenderer
                ?.contents
                ?.firstOrNull()
                ?.musicResponsiveHeaderRenderer
                ?.buttons
                ?.findLast { it.menuRenderer != null }
                ?.menuRenderer
                ?.items
                ?.find {
                    it.menuNavigationItemRenderer?.icon?.iconType == "MUSIC_SHUFFLE"
                }?.menuNavigationItemRenderer
                ?.navigationEndpoint
                ?.watchPlaylistEndpoint
    }
}

fun MusicShelfRenderer.Content.toPlaylistItemData(): MusicResponsiveListItemRenderer.PlaylistItemData? =
    this.musicResponsiveListItemRenderer?.playlistItemData

fun MusicShelfRenderer.Content.toSongItem(): SongItem? {
    val renderer = this.musicResponsiveListItemRenderer ?: return null
    val flexColumns = renderer.flexColumns
    val fixedColumns = renderer.fixedColumns
    val menu = renderer.menu
    val resolvedId =
        renderer.videoId
            ?: renderer.navigationEndpoint?.watchEndpoint?.videoId
            ?: return null
    val resolvedTitle =
        flexColumns
            .firstOrNull()
            ?.musicResponsiveListItemFlexColumnRenderer
            ?.text
            ?.runs
            ?.firstOrNull()
            ?.text
            ?: return null
    val resolvedEndpoint =
        flexColumns
            .firstOrNull()
            ?.musicResponsiveListItemFlexColumnRenderer
            ?.text
            ?.runs
            ?.firstOrNull()
            ?.navigationEndpoint
            ?.watchEndpoint
            ?: renderer.overlay?.musicItemThumbnailOverlayRenderer?.content?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchEndpoint
            ?: renderer.navigationEndpoint?.watchEndpoint
    return SongItem(
        id = resolvedId,
        title = resolvedTitle,
        artists =
            flexColumns
                .filter {
                    it.musicResponsiveListItemFlexColumnRenderer.isArtist()
                }.mapNotNull { it.musicResponsiveListItemFlexColumnRenderer.toArtist() }
                .ifEmpty {
                    // Fallback: when second column has plain text artist run without navigation browseEndpoint
                    flexColumns
                        .getOrNull(1)
                        ?.musicResponsiveListItemFlexColumnRenderer
                        ?.text
                        ?.runs
                        ?.firstOrNull()
                        ?.text
                        ?.takeIf { it.isNotBlank() }
                        ?.let { listOf(com.manikandan.kotlinytmusicscraper.models.Artist(name = it, id = null)) }
                        ?: emptyList()
                },
        album =
            flexColumns
                .find {
                    it.musicResponsiveListItemFlexColumnRenderer.isAlbum()
                }?.musicResponsiveListItemFlexColumnRenderer
                ?.toAlbum(),
        duration =
            fixedColumns
                ?.firstOrNull()
                ?.musicResponsiveListItemFlexColumnRenderer
                ?.text
                ?.runs
                ?.firstOrNull()
                ?.text
                .toDurationSeconds(),
        thumbnail =
            renderer.thumbnail
                ?.musicThumbnailRenderer
                ?.getThumbnailUrl() ?: "",
        endpoint = resolvedEndpoint,
        explicit =
            renderer.badges?.toSongBadges()?.contains(
                SongItem.SongBadges.Explicit,
            ) ?: false,
        thumbnails =
            renderer.thumbnail
                ?.musicThumbnailRenderer
                ?.thumbnail,
        likeStatus =
            menu
                ?.menuRenderer
                ?.topLevelButtons
                ?.firstOrNull()
                ?.likeButtonRenderer
                ?.toLikeStatus()
                ?: LikeStatus.INDIFFERENT,
        badges = renderer.badges?.toSongBadges(),
        musicVideoType = renderer.musicVideoType,
    )
}

/**
 * Check if the browse response has reload params, if true, this has the suggestion tracks
 */
fun BrowseResponse.hasReloadParams(): Boolean =
    this.continuationContents
        ?.sectionListContinuation
        ?.contents
        ?.firstOrNull()
        ?.musicShelfRenderer
        ?.continuations
        ?.firstOrNull()
        ?.reloadContinuationData
        ?.continuation != null

fun BrowseResponse.getReloadParams(): String? =
    this.continuationContents
        ?.sectionListContinuation
        ?.contents
        ?.firstOrNull()
        ?.musicShelfRenderer
        ?.continuations
        ?.firstOrNull()
        ?.reloadContinuationData
        ?.continuation

fun BrowseResponse.getSuggestionSongItems(): List<SongItem> =
    if (hasReloadParams()) {
        this.continuationContents
            ?.sectionListContinuation
            ?.contents
            ?.firstOrNull()
            ?.musicShelfRenderer
            ?.contents
            ?.mapNotNull { content ->
                content.toSongItem()
            } ?: emptyList()
    } else {
        emptyList()
    }