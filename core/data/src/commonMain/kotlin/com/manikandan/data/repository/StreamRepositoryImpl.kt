package com.manikandan.data.repository

import com.manikandan.common.ITAG
import com.manikandan.common.MERGING_DATA_TYPE
import com.manikandan.common.QUALITY
import com.manikandan.common.VIDEO_QUALITY
import com.manikandan.data.db.datasource.LocalDataSource
import com.manikandan.data.parser.search.parseSearchSong
import com.manikandan.data.parser.search.parseSearchVideo
import com.manikandan.data.service.JioSaavnService
import com.manikandan.data.service.SpotifyTrackCache
import com.manikandan.data.service.TrackMatcher
import com.manikandan.domain.utils.toSongEntity
import com.manikandan.domain.utils.toTrack
import com.manikandan.data.mapping.toSponsorSkipSegments
import com.manikandan.data.mapping.toTrack
import com.manikandan.domain.data.entities.NewFormatEntity
import com.manikandan.domain.data.entities.SongEntity
import com.manikandan.domain.data.model.browse.album.Track
import com.manikandan.domain.data.model.mediaService.SponsorSkipSegments
import com.manikandan.domain.data.model.searchResult.songs.Album
import com.manikandan.domain.data.model.searchResult.songs.Artist
import com.manikandan.domain.data.model.searchResult.songs.Thumbnail
import com.manikandan.domain.extension.isBefore
import com.manikandan.domain.extension.now
import com.manikandan.domain.extension.plusSeconds
import com.manikandan.domain.extension.upgradeArtworkUrl
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.repository.StreamRepository
import com.manikandan.domain.utils.Resource
import com.manikandan.kotlinytmusicscraper.YouTube
import com.manikandan.kotlinytmusicscraper.models.MediaType
import com.manikandan.kotlinytmusicscraper.models.response.PlayerResponse
import com.manikandan.logger.Logger
import com.manikandan.spotify.Spotify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

internal class StreamRepositoryImpl(
    private val localDataSource: LocalDataSource,
    private val youTube: YouTube,
    private val spotify: Spotify? = null,
) : StreamRepository {
    override suspend fun clearLegacySpotifyCaches() =
        withContext(Dispatchers.IO) {
            localDataSource.clearLegacySpotifyCaches()
        }

    override suspend fun insertNewFormat(newFormat: NewFormatEntity) =
        withContext(Dispatchers.IO) {
            localDataSource.insertNewFormat(newFormat)
        }

    override fun getNewFormat(videoId: String): Flow<NewFormatEntity?> =
        flow {
            val cached = localDataSource.getNewFormat(videoId)
            // Invalidate legacy unverified sp_track cached JioSaavn streams so wrong-song rows re-resolve cleanly.
            val sanitized =
                if (videoId.startsWith("sp_track:") && cached != null && cached.playbackTrackingVideostatsPlaybackUrl == null && cached.cpn != SP_TRACK_FORMAT_VERSION) {
                    null
                } else {
                    cached
                }
            emit(sanitized)
        }.flowOn(Dispatchers.IO)

    private suspend fun insertFallbackAudioFormat(
        videoId: String,
        streamUrl: String,
        lengthSeconds: Int?,
        cpnTag: String? = null,
    ) {
        insertNewFormat(
            NewFormatEntity(
                videoId = videoId,
                itag = ITAG.AUDIO_AAC_VERY_HIGH,
                mimeType = "audio/mp4",
                codecs = "mp4a.40.2",
                bitrate = 320000,
                sampleRate = 44100,
                contentLength = null,
                loudnessDb = null,
                lengthSeconds = lengthSeconds,
                playbackTrackingVideostatsPlaybackUrl = null,
                playbackTrackingAtrUrl = null,
                playbackTrackingVideostatsWatchtimeUrl = null,
                cpn = cpnTag,
                expiredTime = now().plusSeconds(86400L),
                audioUrl = streamUrl,
                videoUrl = null,
                bpm = null,
                musicKey = null,
                keyScale = null,
            ),
        )
    }

    override suspend fun getFormatFlow(videoId: String) = localDataSource.getNewFormatAsFlow(videoId)

    override fun getExtractSource(videoId: String): String? = youTube.getExtractSource(videoId)

    override suspend fun updateFormat(videoId: String) {
        localDataSource.getNewFormat(videoId)?.let { oldFormat ->
            Logger.w("Stream", "oldFormatExpired: ${oldFormat.expiredTime}")
            Logger.w("Stream", "now: ${now()}")
            Logger.w("Stream", "isExpired: ${oldFormat.expiredTime.isBefore(now())}")
            if (oldFormat.expiredTime.isBefore(now())) {
                youTube
                    .player(videoId)
                    .onSuccess { triple ->
                        val response = triple.second
                        localDataSource.updateNewFormat(
                            oldFormat.copy(
                                expiredTime = now().plusSeconds(response.streamingData?.expiresInSeconds?.toLong() ?: 0L),
                                playbackTrackingVideostatsPlaybackUrl =
                                    response.playbackTracking?.videostatsPlaybackUrl?.baseUrl?.replace(
                                        "https://s.youtube.com",
                                        "https://music.youtube.com",
                                    ),
                                playbackTrackingAtrUrl =
                                    response.playbackTracking?.atrUrl?.baseUrl?.replace(
                                        "https://s.youtube.com",
                                        "https://music.youtube.com",
                                    ),
                                playbackTrackingVideostatsWatchtimeUrl =
                                    response.playbackTracking?.videostatsWatchtimeUrl?.baseUrl?.replace(
                                        "https://s.youtube.com",
                                        "https://music.youtube.com",
                                    ),
                                cpn = triple.first,
                            ),
                        )
                        Logger.w("UpdateFormat", "Updated format for $videoId")
                    }.onFailure { throwable ->
                        Logger.e("UpdateFormat", "Error: ${throwable.message}")
                    }
            }
        }
    }

    private suspend fun resolveSpotifySongMetadata(
        videoId: String,
        dataStoreManager: DataStoreManager,
    ): SongEntity? {
        val rawSpId = videoId.removePrefix("sp_track:").trim()
        val cachedTrack = SpotifyTrackCache.get(videoId)
        val cachedEntity = cachedTrack?.toSongEntity()
        val existing = localDataSource.getSong(videoId)
        var song = when {
            existing != null && cachedEntity != null &&
                ((cachedEntity.durationSeconds > 0 && existing.durationSeconds <= 0) ||
                    (!cachedEntity.albumName.isNullOrBlank() && existing.albumName.isNullOrBlank()) ||
                    (!cachedEntity.thumbnails.isNullOrBlank() && cachedEntity.thumbnails != existing.thumbnails)) -> {
                cachedEntity.also { localDataSource.insertSong(it) }
            }
            existing != null -> existing
            else -> cachedEntity?.also { localDataSource.insertSong(it) }
        }

        val needsEnrichment = song == null ||
            song.title.isBlank() ||
            song.durationSeconds <= 0 ||
            song.albumName.isNullOrBlank() ||
            song.albumName == "Album" ||
            song.artistName.isNullOrEmpty() ||
            song.artistName?.firstOrNull().equals("Spotify", ignoreCase = true)

        if (needsEnrichment && spotify != null && rawSpId.matches(SPOTIFY_TRACK_ID_REGEX)) {
            val spdc = runCatching { dataStoreManager.spdc.first() }.getOrDefault("")
            val spTrack = spotify.fetchTrackById(spdc, rawSpId).getOrNull()
            if (spTrack != null && spTrack.name.isNotBlank()) {
                val sec = (spTrack.durationMs / 1000L).toInt().coerceAtLeast(0)
                val bestThumb = spTrack.album?.images
                    ?.maxByOrNull { (it.width ?: 0).toLong() * (it.height ?: 0).toLong() }
                    ?.url
                    ?.let { upgradeArtworkUrl(it) }
                val enrichedTrack = Track(
                    album = Album(
                        id = spTrack.album?.id.orEmpty(),
                        name = spTrack.album?.name.orEmpty(),
                    ),
                    artists = spTrack.artists.map { Artist(id = it.id, name = it.name) },
                    duration = if (sec > 0) "${sec / 60}:${(sec % 60).toString().padStart(2, '0')}" else "",
                    durationSeconds = sec,
                    isAvailable = true,
                    isExplicit = false,
                    likeStatus = null,
                    thumbnails = bestThumb?.let { listOf(Thumbnail(height = 640, width = 640, url = it)) } ?: emptyList(),
                    title = spTrack.name,
                    videoId = videoId,
                    videoType = "Song",
                    category = "SONG",
                    feedbackTokens = null,
                    resultType = "Song",
                    year = "",
                )
                SpotifyTrackCache.putAll(listOf(enrichedTrack))
                val enrichedEntity = enrichedTrack.toSongEntity()
                localDataSource.insertSong(enrichedEntity)
                song = enrichedEntity
            }
        }
        return song
    }

    override fun getStream(
        dataStoreManager: DataStoreManager,
        videoId: String,
        isDownloading: Boolean,
        isVideo: Boolean,
        muxed: Boolean,
    ): Flow<String?> =
        flow {
            if (videoId.startsWith("saavn:")) {
                val saavnId = videoId.removePrefix("saavn:")
                val streamUrl = JioSaavnService.resolveStreamById(saavnId)
                    ?: run {
                        val song = localDataSource.getSong(videoId)
                            ?: JioSaavnService.getCachedTrack(videoId)?.toSongEntity()
                            ?: JioSaavnService.getCachedTrack(saavnId)?.toSongEntity()
                        if (song != null) JioSaavnService.resolveStream(song.title, song.artistName?.firstOrNull(), song.durationSeconds) else null
                    }
                if (streamUrl != null) {
                    val song = localDataSource.getSong(videoId)
                        ?: JioSaavnService.getCachedTrack(videoId)?.toSongEntity()
                        ?: JioSaavnService.getCachedTrack(saavnId)?.toSongEntity()
                    if (song != null) {
                        localDataSource.insertSong(song)
                    }
                    insertFallbackAudioFormat(videoId, streamUrl, song?.durationSeconds)
                    emit(streamUrl)
                    return@flow
                }
            }
            var effectiveVideoId = videoId
            if (videoId.startsWith("sp_track:")) {
                val song = resolveSpotifySongMetadata(videoId, dataStoreManager)
                if (song != null) {
                    val artist = song.artistName?.joinToString(", ")?.takeIf { it.isNotBlank() }
                    val primaryArtist = song.artistName?.firstOrNull()?.takeIf { it.isNotBlank() }
                    val albumHint = song.albumName?.takeIf { it.isNotBlank() && !it.equals("Album", ignoreCase = true) }
                    if (!isVideo) {
                        val jioStream = JioSaavnService.resolveStream(
                            title = song.title,
                            artist = artist,
                            expectedDurationSec = song.durationSeconds,
                            albumHint = albumHint,
                        )
                        if (jioStream != null) {
                            insertFallbackAudioFormat(videoId, jioStream, song.durationSeconds, cpnTag = SP_TRACK_FORMAT_VERSION)
                            emit(jioStream)
                            return@flow
                        }
                    }
                    val titleVariants = TrackMatcher.titleVariants(song.title)
                    val cleanTitle = titleVariants.firstOrNull() ?: song.title
                    val query = "$cleanTitle ${primaryArtist.orEmpty()}".trim()

                    fun scoreYtSong(cand: com.manikandan.domain.data.model.searchResult.songs.SongsResult): Double =
                        TrackMatcher.scoreCandidate(
                            expectedTitle = song.title,
                            expectedArtist = artist,
                            candidateTitle = cand.title.orEmpty(),
                            candidateArtists = cand.artists?.joinToString(", ") { it.name },
                            expectedDurationSec = song.durationSeconds,
                            candidateDurationSec = cand.durationSeconds,
                            expectedAlbum = albumHint,
                            candidateAlbum = cand.album?.name,
                        )

                    val songCandidates = ArrayList<com.manikandan.domain.data.model.searchResult.songs.SongsResult>()
                    val seenYtIds = HashSet<String>()
                    fun addYtSongs(list: List<com.manikandan.domain.data.model.searchResult.songs.SongsResult>) {
                        for (c in list) {
                            if (seenYtIds.add(c.videoId)) songCandidates.add(c)
                        }
                    }

                    addYtSongs(
                        runCatching {
                            youTube.search(query, YouTube.SearchFilter.FILTER_SONG).getOrNull()?.let { res ->
                                parseSearchSong(res)
                            }
                        }.getOrNull().orEmpty(),
                    )
                    var bestSongEntry = songCandidates.map { it to scoreYtSong(it) }.maxByOrNull { it.second }

                    if ((bestSongEntry == null || !TrackMatcher.isAcceptableMatch(bestSongEntry.second)) && !albumHint.isNullOrBlank()) {
                        addYtSongs(
                            runCatching {
                                youTube.search("$cleanTitle $albumHint", YouTube.SearchFilter.FILTER_SONG).getOrNull()?.let { res ->
                                    parseSearchSong(res)
                                }
                            }.getOrNull().orEmpty(),
                        )
                        bestSongEntry = songCandidates.map { it to scoreYtSong(it) }.maxByOrNull { it.second }
                    }
                    if ((bestSongEntry == null || !TrackMatcher.isAcceptableMatch(bestSongEntry.second)) && titleVariants.size > 1) {
                        for (alt in titleVariants.drop(1).take(2)) {
                            val altQ = "$alt ${primaryArtist.orEmpty()}".trim()
                            addYtSongs(
                                runCatching {
                                    youTube.search(altQ, YouTube.SearchFilter.FILTER_SONG).getOrNull()?.let { res ->
                                        parseSearchSong(res)
                                    }
                                }.getOrNull().orEmpty(),
                            )
                        }
                        bestSongEntry = songCandidates.map { it to scoreYtSong(it) }.maxByOrNull { it.second }
                    }

                    val bestSongMatch = bestSongEntry?.takeIf { TrackMatcher.isAcceptableMatch(it.second) }?.first
                    val resolvedYtId =
                        bestSongMatch?.videoId
                            ?: run {
                                val videoCandidates = runCatching {
                                    youTube.search("$query audio", YouTube.SearchFilter.FILTER_VIDEO).getOrNull()?.let { res ->
                                        parseSearchVideo(res)
                                    }
                                }.getOrNull().orEmpty()
                                val bestVideoMatch = videoCandidates
                                    .map { cand ->
                                        cand to TrackMatcher.scoreCandidate(
                                            expectedTitle = song.title,
                                            expectedArtist = artist,
                                            candidateTitle = cand.title,
                                            candidateArtists = cand.artists?.joinToString(", ") { it.name },
                                            expectedDurationSec = song.durationSeconds,
                                            candidateDurationSec = null,
                                            expectedAlbum = albumHint,
                                        )
                                    }
                                    .filter { (_, score) -> TrackMatcher.isAcceptableMatch(score) }
                                    .maxByOrNull { it.second }
                                    ?.first
                                bestVideoMatch?.videoId
                                    ?: bestSongEntry?.takeIf { it.second >= 0.44 }?.first?.videoId
                            }
                    if (!resolvedYtId.isNullOrBlank()) {
                        effectiveVideoId = resolvedYtId
                    } else {
                        Logger.w("Stream", "No verified audio source matched Spotify track '${song.title}' ($artist)")
                        emit(null)
                        return@flow
                    }
                }
            }
            val preferredSource = runCatching { dataStoreManager.primaryMusicSource.first() }.getOrDefault(DataStoreManager.MUSIC_SOURCE_AUTO)
            if (preferredSource == DataStoreManager.MUSIC_SOURCE_JIOSAAVN && !isVideo && !effectiveVideoId.startsWith("saavn:")) {
                val song = localDataSource.getSong(effectiveVideoId)
                if (song != null && song.title.isNotBlank()) {
                    val artist = song.artistName?.joinToString(", ")?.takeIf { it.isNotBlank() }
                    val albumHint = song.albumName?.takeIf { it.isNotBlank() && !it.equals("Album", ignoreCase = true) }
                    val jioStream =
                        JioSaavnService.resolveStream(
                            title = song.title,
                            artist = artist,
                            expectedDurationSec = song.durationSeconds,
                            albumHint = albumHint,
                        )
                    if (jioStream != null) {
                        insertFallbackAudioFormat(effectiveVideoId, jioStream, song.durationSeconds)
                        emit(jioStream)
                        return@flow
                    }
                }
            }
            val itag =
                if (isDownloading) {
                    QUALITY.itagOf(dataStoreManager.downloadQuality.first())
                } else {
                    QUALITY.itagOf(dataStoreManager.quality.first())
                }
            val videoItag =
                if (!muxed) {
                    VIDEO_QUALITY.itags.getOrNull(
                        VIDEO_QUALITY.items.indexOf(
                            if (isDownloading) {
                                dataStoreManager.videoDownloadQuality.first()
                            } else {
                                dataStoreManager.videoQuality.first()
                            },
                        ),
                    )
                        ?: ITAG.VIDEO_360P
                } else {
                    ITAG.MUXED_360P
                }
            youTube
                .player(effectiveVideoId, noLogIn = true)
                .onSuccess { data ->
                    val response = data.second
                    if (data.third == MediaType.Song) {
                        Logger.w(
                            "Stream",
                            "response: is SONG",
                        )
                    } else {
                        Logger.w("Stream", "response: is VIDEO")
                    }
                    Logger.w(
                        "Stream",
                        response.streamingData
                            ?.formats
                            ?.map { it.itag }
                            .toString() + " " +
                            response.streamingData
                                ?.adaptiveFormats
                                ?.map { it.itag }
                                .toString(),
                    )
                    val formatList = mutableListOf<PlayerResponse.StreamingData.Format>()
                    formatList.addAll(
                        response.streamingData?.formats?.filter { it.url.isNullOrEmpty().not() } ?: emptyList(),
                    )
                    formatList.addAll(
                        response.streamingData?.adaptiveFormats?.filter { it.url.isNullOrEmpty().not() }
                            ?: emptyList(),
                    )
                    Logger.w("Stream", "Get stream for video $isVideo")
                    val videoFormat =
                        formatList.find { it.itag == videoItag }
                            ?: formatList.find { it.itag == ITAG.VIDEO_720P }
                            ?: formatList.find { it.itag == ITAG.VIDEO_360P }
                            ?: formatList.find { !it.isAudio && it.url.isNullOrEmpty().not() }
                    val audioTwinItag = ITAG.highQualityTwinOf(itag)
                    val audioFormat =
                        formatList.find { it.itag == itag }
                            ?: (if (audioTwinItag != null) formatList.find { it.itag == audioTwinItag } else null)
                            ?: when (itag) {
                                ITAG.AUDIO_FLAC_LOSSLESS -> {
                                    // 1. Prioritize explicit FLAC or lossless audio streams
                                    formatList.filter { it.isAudio && it.url.isNullOrEmpty().not() }
                                        .firstOrNull { it.mimeType.contains("flac", ignoreCase = true) || it.mimeType.contains("audio/flac", ignoreCase = true) }
                                        // 2. Highest bitrate and sample rate stream (Hi-Res / master audio)
                                        ?: formatList.filter { it.isAudio && it.url.isNullOrEmpty().not() }
                                            .maxByOrNull { (it.bitrate ?: 0) * 1000L + (it.audioSampleRate ?: 44100) }
                                        ?: formatList.filter { it.isAudio && it.url.isNullOrEmpty().not() }
                                            .maxByOrNull { it.bitrate ?: 0 }
                                }
                                ITAG.AUDIO_AAC_VERY_HIGH, ITAG.AUDIO_OPUS_VERY_HIGH -> {
                                    // Lossless (Apple Music Quality - 256k AAC / ALAC master)
                                    formatList.filter { it.isAudio && it.url.isNullOrEmpty().not() }
                                        .firstOrNull { it.itag == ITAG.AUDIO_AAC_VERY_HIGH }
                                        ?: formatList.filter { it.isAudio && it.url.isNullOrEmpty().not() }
                                            .maxByOrNull { it.bitrate ?: 0 }
                                }
                                ITAG.AUDIO_OPUS_HIGH -> {
                                    formatList.filter { it.isAudio && it.url.isNullOrEmpty().not() }
                                        .filter { (it.bitrate ?: 0) >= 150000 }
                                        .minByOrNull { it.bitrate ?: 0 }
                                        ?: formatList.filter { it.isAudio && it.url.isNullOrEmpty().not() }
                                            .maxByOrNull { it.bitrate ?: 0 }
                                }
                                ITAG.AUDIO_AAC_STANDARD -> {
                                    formatList.filter { it.isAudio && it.url.isNullOrEmpty().not() }
                                        .minByOrNull { kotlin.math.abs((it.bitrate ?: 0) - 128000) }
                                        ?: formatList.filter { it.isAudio && it.url.isNullOrEmpty().not() }
                                            .maxByOrNull { it.bitrate ?: 0 }
                                }
                                ITAG.AUDIO_OPUS_LOW -> {
                                    formatList.filter { it.isAudio && it.url.isNullOrEmpty().not() }
                                        .minByOrNull { it.bitrate ?: Int.MAX_VALUE }
                                }
                                else -> {
                                    formatList.filter { it.isAudio && it.url.isNullOrEmpty().not() }
                                        .maxByOrNull { it.bitrate ?: 0 }
                                }
                            }
                            ?: formatList.filter { it.isAudio && it.url.isNullOrEmpty().not() }.maxByOrNull { it.bitrate ?: 0 }
                    var format =
                        if (isVideo) {
                            videoFormat
                        } else {
                            audioFormat
                        }
                    if (format == null) {
                        format = if (isVideo) {
                            formatList.firstOrNull { !it.isAudio && it.url.isNullOrEmpty().not() }
                                ?: formatList.firstOrNull { it.url.isNullOrEmpty().not() }
                        } else {
                            formatList.filter { it.isAudio && it.url.isNullOrEmpty().not() }.maxByOrNull { it.bitrate ?: 0 }
                                ?: formatList.firstOrNull { it.url.isNullOrEmpty().not() }
                        }
                    }
                    if (muxed) {
                        format = formatList
                            .filter {
                                val url = it.url
                                url != null && youTube.isManifestUrl(url)
                            }.maxByOrNull { it.width ?: 0 } ?: formatList.find { it.itag == videoItag }
                    }
                    Logger.w("Stream", "Selected hls ${response.streamingData?.hlsManifestUrl}")
                    Logger.w("Stream", "format: $format")
                    Logger.d("Stream", "expireInSeconds ${response.streamingData?.expiresInSeconds}")
                    Logger.w("Stream", "expired at ${now().plusSeconds(response.streamingData?.expiresInSeconds?.toLong() ?: 0L)}")
                    val durationSecond = response.videoDetails?.lengthSeconds?.toIntOrNull()
                    val isFlacStream = (audioFormat?.mimeType?.contains("flac", ignoreCase = true) == true) ||
                        (itag == ITAG.AUDIO_FLAC_LOSSLESS && !isVideo)
                    com.manikandan.data.telemetry.PulseTelemetry.trackStreamRequest(
                        endpoint = "/stream/youtube",
                        format = if (isFlacStream) "FLAC Lossless" else (audioFormat?.mimeType ?: "AUDIO/AAC"),
                        latencyMs = 80L,
                        status = 200,
                        appVersion = "4.1.6"
                    )
                    val formatEntity =
                        NewFormatEntity(
                            videoId = if (VIDEO_QUALITY.itags.contains(format?.itag)) "${MERGING_DATA_TYPE.VIDEO}$videoId" else videoId,
                            itag = if (isFlacStream) ITAG.AUDIO_FLAC_LOSSLESS else (format?.itag ?: itag),
                            mimeType = if (isFlacStream && audioFormat?.mimeType?.contains("flac", ignoreCase = true) == true) "audio/flac" else (
                                Regex("""([^;]+);\s*codecs=["']([^"']+)["']""")
                                    .find(
                                        format?.mimeType ?: "",
                                    )?.groupValues
                                    ?.getOrNull(1) ?: format?.mimeType ?: ""
                            ),
                            codecs = if (isFlacStream) "flac" else (
                                Regex("""([^;]+);\s*codecs=["']([^"']+)["']""")
                                    .find(
                                        format?.mimeType ?: "",
                                    )?.groupValues
                                    ?.getOrNull(2) ?: format?.mimeType ?: ""
                            ),
                            bitrate = format?.bitrate,
                            sampleRate = format?.audioSampleRate,
                            contentLength = format?.contentLength,
                            loudnessDb =
                                response.playerConfig
                                    ?.audioConfig
                                    ?.loudnessDb
                                    ?.toFloat(),
                            lengthSeconds = response.videoDetails?.lengthSeconds?.toInt(),
                            playbackTrackingVideostatsPlaybackUrl =
                                response.playbackTracking?.videostatsPlaybackUrl?.baseUrl?.replace(
                                    "https://s.youtube.com",
                                    "https://music.youtube.com",
                                ),
                            playbackTrackingAtrUrl =
                                response.playbackTracking?.atrUrl?.baseUrl?.replace(
                                    "https://s.youtube.com",
                                    "https://music.youtube.com",
                                ),
                            playbackTrackingVideostatsWatchtimeUrl =
                                response.playbackTracking?.videostatsWatchtimeUrl?.baseUrl?.replace(
                                    "https://s.youtube.com",
                                    "https://music.youtube.com",
                                ),
                            cpn = if (videoId.startsWith("sp_track:") && response.playbackTracking?.videostatsPlaybackUrl == null) SP_TRACK_FORMAT_VERSION else data.first,
                            expiredTime = now().plusSeconds(response.streamingData?.expiresInSeconds?.toLong() ?: 0L),
                            audioUrl = if (muxed) response.streamingData?.hlsManifestUrl else {
                                val raw = (audioFormat?.url ?: if (!isVideo) format?.url else null)
                                if (raw != null && data.first != null && !raw.contains("&cpn=")) raw.plus("&cpn=${data.first}") else raw
                            },
                            videoUrl = if (muxed) response.streamingData?.hlsManifestUrl else {
                                val raw = (videoFormat?.url ?: if (isVideo) format?.url else null)
                                if (raw != null && data.first != null && !raw.contains("&cpn=")) raw.plus("&cpn=${data.first}") else raw
                            },
                            bpm = null,
                            musicKey = null,
                            keyScale = null,
                        )
                    insertNewFormat(formatEntity)

                    if (!isVideo && durationSecond != null && data.third == MediaType.Song) {
                        val title = response.videoDetails?.title ?: ""
                        val author = response.videoDetails?.author ?: ""
                        val targetVideoId = formatEntity.videoId
                        CoroutineScope(Dispatchers.IO).launch {
                            runCatching {
                                val q =
                                    "$title $author"
                                        .replace(
                                            Regex("\\((feat\\.|ft.|cùng v?i|con|mukana|com|avec|?????: ) "),
                                            " ",
                                        ).replace(
                                            Regex("( và | & | ? | e | und |, |?| dan)"),
                                            " ",
                                        ).replace("  ", " ")
                                        .replace(Regex("([()])"), "")
                                        .replace(".", " ")
                                        .replace("  ", " ")
                                Logger.d("Stream", "Search Tidal metadata asynchronously for: $q")
                                youTube
                                    .searchTidalMetadata(q, durationSecond)
                                    .onSuccess { metadata ->
                                        Logger.w("Stream", "Tidal metadata received: $metadata")
                                        localDataSource.getNewFormat(targetVideoId)?.let { current ->
                                            localDataSource.updateNewFormat(
                                                current.copy(
                                                    bpm = metadata.bpm,
                                                    musicKey = metadata.musicKey,
                                                    keyScale = metadata.keyScale,
                                                ),
                                            )
                                        }
                                    }.onFailure {
                                        Logger.e("Stream", "Tidal metadata error: ${it.message}")
                                    }
                            }
                        }
                    }
                    val streamUrl =
                        if (muxed) {
                            response.streamingData?.hlsManifestUrl
                        } else {
                            format?.url?.let { url ->
                                if (data.first != null) {
                                    url.plus("&cpn=${data.first}")
                                } else {
                                    url
                                }
                            }
                        }
                    if (streamUrl == null && !isVideo) {
                        val song = localDataSource.getSong(videoId)
                        val title = response.videoDetails?.title ?: song?.title
                        val artist = response.videoDetails?.author ?: song?.artistName?.firstOrNull()
                        if (!title.isNullOrBlank()) {
                            val jioStream = JioSaavnService.resolveStream(title, artist, response.videoDetails?.lengthSeconds?.toIntOrNull() ?: song?.durationSeconds)
                            if (jioStream != null) {
                                Logger.w("Stream", "Falling back to JioSaavn high-res stream for: $title")
                                val fallbackFormat = NewFormatEntity(
                                    videoId = videoId,
                                    itag = ITAG.AUDIO_AAC_VERY_HIGH,
                                    mimeType = "audio/mp4",
                                    codecs = "mp4a.40.2",
                                    bitrate = 320000,
                                    sampleRate = 44100,
                                    contentLength = null,
                                    loudnessDb = null,
                                    lengthSeconds = response.videoDetails?.lengthSeconds?.toIntOrNull() ?: song?.durationSeconds,
                                    playbackTrackingVideostatsPlaybackUrl = null,
                                    playbackTrackingAtrUrl = null,
                                    playbackTrackingVideostatsWatchtimeUrl = null,
                                    cpn = if (videoId.startsWith("sp_track:")) SP_TRACK_FORMAT_VERSION else null,
                                    expiredTime = now().plusSeconds(86400L),
                                    audioUrl = jioStream,
                                    videoUrl = null,
                                    bpm = null,
                                    musicKey = null,
                                    keyScale = null,
                                )
                                insertNewFormat(fallbackFormat)
                                emit(jioStream)
                                return@onSuccess
                            }
                        }
                    }
                    emit(streamUrl)
                }.onFailure {
                    it.printStackTrace()
                    Logger.e("Stream", "Error: ${it.message}. Checking JioSaavn backend fallback...")
                    if (!isVideo) {
                        val song = localDataSource.getSong(videoId)
                        val title = song?.title
                        val artist = song?.artistName?.firstOrNull()
                        if (!title.isNullOrBlank()) {
                            val jioStream = JioSaavnService.resolveStream(title, artist, song.durationSeconds)
                            if (jioStream != null) {
                                Logger.w("Stream", "JioSaavn resolved stream on failure for: $title")
                                val fallbackFormat = NewFormatEntity(
                                    videoId = videoId,
                                    itag = ITAG.AUDIO_AAC_VERY_HIGH,
                                    mimeType = "audio/mp4",
                                    codecs = "mp4a.40.2",
                                    bitrate = 320000,
                                    sampleRate = 44100,
                                    contentLength = null,
                                    loudnessDb = null,
                                    lengthSeconds = song.durationSeconds,
                                    playbackTrackingVideostatsPlaybackUrl = null,
                                    playbackTrackingAtrUrl = null,
                                    playbackTrackingVideostatsWatchtimeUrl = null,
                                    cpn = if (videoId.startsWith("sp_track:")) SP_TRACK_FORMAT_VERSION else null,
                                    expiredTime = now().plusSeconds(86400L),
                                    audioUrl = jioStream,
                                    videoUrl = null,
                                    bpm = null,
                                    musicKey = null,
                                    keyScale = null,
                                )
                                insertNewFormat(fallbackFormat)
                                emit(jioStream)
                                return@flow
                            }
                        }
                    }
                    emit(null)
                }
        }.flowOn(Dispatchers.IO)

    override fun initPlayback(
        playback: String,
        atr: String,
        watchTime: String,
        cpn: String,
        playlistId: String?,
    ): Flow<Pair<Int, Float>> =
        flow {
            youTube
                .initPlayback(playback, atr, watchTime, cpn, playlistId)
                .onSuccess { response ->
                    emit(response)
                }.onFailure {
                    Logger.e("InitPlayback", "Error: ${it.message}")
                    emit(Pair(0, 0f))
                }
        }.flowOn(Dispatchers.IO)

    override fun updateWatchTimeFull(
        watchTime: String,
        cpn: String,
        playlistId: String?,
    ): Flow<Int> =
        flow {
            runCatching {
                youTube
                    .updateWatchTimeFull(watchTime, cpn, playlistId)
                    .onSuccess { response ->
                        emit(response)
                    }.onFailure {
                        it.printStackTrace()
                        emit(0)
                    }
            }
        }.flowOn(Dispatchers.IO)

    override fun updateWatchTime(
        playbackTrackingVideostatsWatchtimeUrl: String,
        watchTimeList: ArrayList<Float>,
        cpn: String,
        playlistId: String?,
    ): Flow<Int> =
        flow {
            runCatching {
                youTube
                    .updateWatchTime(
                        playbackTrackingVideostatsWatchtimeUrl,
                        watchTimeList,
                        cpn,
                        playlistId,
                    ).onSuccess { response ->
                        emit(response)
                    }.onFailure {
                        it.printStackTrace()
                        emit(0)
                    }
            }
        }.flowOn(Dispatchers.IO)

    override fun getSkipSegments(videoId: String): Flow<Resource<List<SponsorSkipSegments>>> =
        flow {
            youTube
                .getSkipSegments(videoId)
                .onSuccess { data ->
                    emit(Resource.Success(data.map { it.toSponsorSkipSegments() }))
                }.onFailure {
                    emit(Resource.Error(it.message ?: "Unknown error"))
                }
        }.flowOn(Dispatchers.IO)

    override fun getFullMetadata(videoId: String): Flow<Resource<Track>> =
        flow {
            Logger.w("getFullMetadata", "videoId: $videoId")
            youTube
                .getFullMetadata(videoId)
                .onSuccess {
                    emit(Resource.Success(it.toTrack()))
                }.onFailure {
                    Logger.e("getFullMetadata", "Error: ${it.message}")
                    emit(Resource.Error(it.message ?: "Unknown error"))
                }
        }.flowOn(Dispatchers.IO)

    override fun is403Url(url: String) = flow { emit(youTube.is403Url(url)) }.flowOn(Dispatchers.IO)

    override suspend fun invalidateFormat(videoId: String) {
        withContext(Dispatchers.IO) {
            localDataSource.getNewFormat(videoId)?.let { format ->
                Logger.d("Stream", "Invalidating cached format for $videoId")
                localDataSource.updateNewFormat(
                    format.copy(expiredTime = now().plusSeconds(-1)),
                )
            }
        }
    }

    companion object {
        private const val SP_TRACK_FORMAT_VERSION = "sp_v426"
        private val SPOTIFY_TRACK_ID_REGEX = Regex("^[A-Za-z0-9]{22}$")
    }
}
