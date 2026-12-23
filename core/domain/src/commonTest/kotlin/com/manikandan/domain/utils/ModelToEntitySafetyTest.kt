package com.manikandan.domain.utils

import com.manikandan.domain.data.model.browse.playlist.Author
import com.manikandan.domain.data.model.browse.playlist.PlaylistBrowse
import com.manikandan.domain.data.model.searchResult.songs.Thumbnail
import kotlin.test.Test
import kotlin.test.assertEquals

class ModelToEntitySafetyTest {
    @Test
    fun `PlaylistBrowse toPlaylistEntity handles empty thumbnails without throwing`() {
        val browse =
            PlaylistBrowse(
                author = Author(id = "sp:user", name = "Test Curator"),
                description = null,
                duration = "0:00",
                durationSeconds = 0,
                id = "spotify:37i9dQZF1DXcBWIGoYBM5M",
                privacy = "PUBLIC",
                thumbnails = emptyList(),
                title = "Empty Cover Playlist",
                trackCount = 0,
                tracks = emptyList(),
                year = "2026",
            )
        val entity = browse.toPlaylistEntity()
        assertEquals("", entity.thumbnails)
        assertEquals("Empty Cover Playlist", entity.title)
    }

    @Test
    fun `PlaylistBrowse toPlaylistEntity selects best thumbnail when present`() {
        val browse =
            PlaylistBrowse(
                author = Author(id = "sp:user", name = "Test Curator"),
                description = "Mix",
                duration = "3:20",
                durationSeconds = 200,
                id = "spotify:123",
                privacy = "PUBLIC",
                thumbnails =
                    listOf(
                        Thumbnail(height = 120, url = "https://img.example/small.jpg", width = 120),
                        Thumbnail(height = 640, url = "https://img.example/large.jpg", width = 640),
                    ),
                title = "Covered Playlist",
                trackCount = 1,
                tracks = emptyList(),
                year = "2026",
            )
        val entity = browse.toPlaylistEntity()
        assertEquals("https://img.example/large.jpg", entity.thumbnails)
    }
}
