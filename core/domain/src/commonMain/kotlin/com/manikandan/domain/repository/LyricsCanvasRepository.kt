package com.manikandan.domain.repository

import com.manikandan.domain.data.entities.LyricsEntity
import com.manikandan.domain.data.entities.SongEntity
import com.manikandan.domain.data.entities.TranslatedLyricsEntity
import com.manikandan.domain.data.model.browse.album.Track
import com.manikandan.domain.data.model.browse.artist.ArtistLogo
import com.manikandan.domain.data.model.canvas.CanvasResult
import com.manikandan.domain.data.model.metadata.Lyrics
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.utils.Resource
import kotlinx.coroutines.flow.Flow

interface LyricsCanvasRepository {
    fun getSavedLyrics(videoId: String): Flow<LyricsEntity?>

    suspend fun insertLyrics(lyricsEntity: LyricsEntity)

    suspend fun insertTranslatedLyrics(translatedLyrics: TranslatedLyricsEntity)

    fun getSavedTranslatedLyrics(
        videoId: String,
        language: String,
    ): Flow<TranslatedLyricsEntity?>

    suspend fun removeTranslatedLyrics(
        videoId: String,
        language: String,
    )

    fun getYouTubeCaption(
        preferLang: String,
        videoId: String,
    ): Flow<Resource<Pair<Lyrics, Lyrics?>>>

    fun getCanvas(
        dataStoreManager: DataStoreManager,
        videoId: String,
        duration: Int,
        fallbackSong: SongEntity? = null,
    ): Flow<Resource<CanvasResult>>

    /**
     * Animated album artwork from the hidden AM catalog, returned as the same [CanvasResult] a
     * Spotify canvas produces and stored in the same columns. Needs no login.
     */
    fun getAMAnimatedArtwork(
        videoId: String,
        fallbackSong: SongEntity? = null,
    ): Flow<Resource<CanvasResult>>

    /**
     * Fallback high-resolution video canvas directly from the track's YouTube video/stream,
     * ensuring 100% compulsory full-screen video loop playback across all songs without requiring any login.
     */
    fun getYouTubeVideoCanvas(
        videoId: String,
        fallbackSong: SongEntity? = null,
    ): Flow<Resource<CanvasResult>>

    suspend fun updateCanvasUrl(
        videoId: String,
        canvasUrl: String,
    )

    suspend fun updateCanvasThumbUrl(
        videoId: String,
        canvasThumbUrl: String,
    )

    fun getSpotifyLyrics(
        dataStoreManager: DataStoreManager,
        query: String,
        duration: Int?,
    ): Flow<Resource<Lyrics>>

    fun getLrclibLyricsData(
        sartist: String,
        strack: String,
        duration: Int?,
    ): Flow<Resource<Lyrics>>

    fun getMusixMatchLyricsData(
        sartist: String,
        strack: String,
        duration: Int?,
    ): Flow<Resource<Lyrics>>

    fun getBetterLyrics(
        artist: String,
        track: String,
        duration: Int?,
    ): Flow<Resource<Lyrics>>

    fun getBiniLyrics(
        artist: String,
        track: String,
        duration: Int? = null,
        isrc: String? = null,
    ): Flow<Resource<Lyrics>>

    fun getLyricaLyrics(
        artist: String,
        track: String,
        duration: Int? = null,
        translateLanguage: String? = null,
        romanize: Boolean = false,
        customBaseUrl: String? = null,
    ): Flow<Resource<Lyrics>>

    fun getLyricaTranslatedLyrics(
        artist: String,
        track: String,
        targetLanguage: String,
        customBaseUrl: String? = null,
    ): Flow<Resource<Lyrics>>

    /** Fetch the artist's name-logo image + dominant color from the hidden catalog. */
    fun getArtistLogo(artistName: String): Flow<Resource<ArtistLogo>>

    fun getAITranslationLyrics(
        lyrics: Lyrics,
        targetLanguage: String,
    ): Flow<Resource<Lyrics>>

    fun getPulseMusicLyrics(videoId: String): Flow<Resource<Lyrics>>

    fun getPulseMusicTranslatedLyrics(
        videoId: String,
        language: String,
    ): Flow<Resource<Lyrics>>

    fun votePulseMusicLyrics(
        lyricsId: String,
        upvote: Boolean,
    ): Flow<Resource<String>>

    fun votePulseMusicTranslatedLyrics(
        translatedLyricsId: String,
        upvote: Boolean,
    ): Flow<Resource<String>>

    fun insertPulseMusicLyrics(
        dataStoreManager: DataStoreManager,
        track: Track,
        duration: Int,
        lyrics: Lyrics,
    ): Flow<Resource<String>>

    fun insertPulseMusicTranslatedLyrics(
        dataStoreManager: DataStoreManager,
        track: Track,
        translatedLyrics: Lyrics,
        language: String,
    ): Flow<Resource<String>>
}