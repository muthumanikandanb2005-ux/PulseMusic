package com.manikandan.data.parser

import com.manikandan.domain.data.model.searchResult.playlists.PlaylistsResult
import com.manikandan.kotlinytmusicscraper.models.GridRenderer
import com.manikandan.kotlinytmusicscraper.models.MusicResponsiveListItemRenderer
import com.manikandan.kotlinytmusicscraper.models.MusicTwoRowItemRenderer

internal fun parseLibraryPlaylist(input: List<GridRenderer.Item>): List<PlaylistsResult> =
    parseNextLibraryPlaylist(input.mapNotNull { it.musicTwoRowItemRenderer })

internal fun parseNextLibraryPlaylist(input: List<MusicTwoRowItemRenderer>): List<PlaylistsResult> =
    input.mapNotNull { item ->
        val browseId = item.navigationEndpoint?.browseEndpoint?.browseId?.takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        val title = item.title?.runs?.firstOrNull()?.text.orEmpty()
        if (title.isBlank()) return@mapNotNull null
        PlaylistsResult(
            author = item.subtitle?.runs?.firstOrNull()?.text.orEmpty(),
            browseId = browseId,
            category = "",
            itemCount = "",
            resultType = "",
            thumbnails =
                item.thumbnailRenderer
                    ?.musicThumbnailRenderer
                    ?.thumbnail
                    ?.thumbnails
                    ?.toListThumbnail()
                    ?: emptyList(),
            title = title,
        )
    }

internal fun parseShelfLibraryPlaylist(input: List<MusicResponsiveListItemRenderer>): List<PlaylistsResult> =
    input.mapNotNull { item ->
        val browseId = item.navigationEndpoint?.browseEndpoint?.browseId?.takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        val title =
            item.flexColumns
                .firstOrNull()
                ?.musicResponsiveListItemFlexColumnRenderer
                ?.text
                ?.runs
                ?.firstOrNull()
                ?.text
                ?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
        val subtitle =
            item.flexColumns
                .getOrNull(1)
                ?.musicResponsiveListItemFlexColumnRenderer
                ?.text
                ?.runs
                ?.joinToString("") { it.text }
                .orEmpty()
        PlaylistsResult(
            author = subtitle,
            browseId = browseId,
            category = "",
            itemCount = "",
            resultType = "",
            thumbnails =
                item.thumbnail
                    ?.musicThumbnailRenderer
                    ?.thumbnail
                    ?.thumbnails
                    ?.toListThumbnail()
                    ?: emptyList(),
            title = title,
        )
    }