package com.manikandan.data.service

import com.manikandan.data.db.datasource.LocalDataSource
import com.manikandan.data.parser.search.parseSearchSong
import com.manikandan.domain.data.entities.SongEntity
import com.manikandan.domain.data.model.ai.RecommendedTrack
import com.manikandan.domain.data.model.browse.album.Track
import com.manikandan.domain.data.model.searchResult.songs.SongsResult
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.utils.toTrack
import com.manikandan.kotlinytmusicscraper.YouTube
import com.manikandan.logger.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.pulsemusic.aiservice.AiClient
import org.pulsemusic.aiservice.AiSongRecommendation

private const val TAG = "AiRecommendationEngine"
private const val CACHE_TTL_MS = 15 * 60 * 1000L
private const val KEY_LAST_NOTIFIED_IDS = "last_ai_notified_ids"

internal class AiRecommendationEngine(
    private val localDataSource: LocalDataSource,
    private val youTube: YouTube,
    private val aiClient: AiClient,
    private val dataStoreManager: DataStoreManager,
) {
    private val cacheMutex = Mutex()
    private var cachedRecommendations: List<RecommendedTrack> = emptyList()
    private var cachedAtMs: Long = 0L

    suspend fun getRecommendations(
        forceRefresh: Boolean = false,
        limit: Int = 12,
        vibeHint: String? = null,
    ): List<RecommendedTrack> =
        withContext(Dispatchers.IO) {
            val cleanVibe = vibeHint?.trim()?.takeIf { it.isNotEmpty() }
            val enabled = dataStoreManager.getString(DataStoreManager.AI_RECOMMENDATIONS_ENABLED).first()
            if (enabled == DataStoreManager.FALSE && cleanVibe == null) return@withContext emptyList()

            val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
            if (cleanVibe == null) {
                cacheMutex.withLock {
                    if (!forceRefresh && cachedRecommendations.isNotEmpty() && now - cachedAtMs < CACHE_TTL_MS) {
                        return@withContext cachedRecommendations.take(limit)
                    }
                }
            }

            val profile = buildListeningProfile()
            val primarySource = runCatching { dataStoreManager.primaryMusicSource.first() }.getOrDefault(DataStoreManager.MUSIC_SOURCE_AUTO)
            val musicLang = runCatching { dataStoreManager.musicLanguage.first() }.getOrDefault("auto")

            val aiSeeds =
                if (aiClient.hasUsableKey()) {
                    aiClient
                        .recommendSongs(
                            recentTracks = profile.recentLabels,
                            topArtists = profile.topArtists,
                            likedTracks = profile.likedLabels,
                            preferredLanguage = musicLang,
                            excludeTracks = profile.recentLabels,
                            count = (limit + 4).coerceAtMost(18),
                            vibeHint = cleanVibe,
                        ).onFailure { err ->
                            Logger.w(TAG, "Groq/AI recommendation call failed, using smart history fallback: ${err.message}")
                        }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }

            val resolvedFromAi =
                if (aiSeeds.isNotEmpty()) {
                    resolveSeedsToPlayableTracks(
                        seeds = aiSeeds,
                        primarySource = primarySource,
                        excludeVideoIds = profile.recentVideoIds,
                        excludeNormalizedKeys = profile.recentNormalizedKeys,
                    )
                } else {
                    emptyList()
                }

            val combined =
                if (resolvedFromAi.size >= 4) {
                    resolvedFromAi
                } else {
                    val fallback =
                        buildHistoryFallbackTracks(
                            profile = profile,
                            primarySource = primarySource,
                            musicLang = musicLang,
                            needed = limit - resolvedFromAi.size,
                            vibeHint = cleanVibe,
                        )
                    (resolvedFromAi + fallback).distinctBy { it.track.videoId }
                }

            val finalList = combined.take(limit)
            if (finalList.isNotEmpty() && cleanVibe == null) {
                cacheMutex.withLock {
                    cachedRecommendations = finalList
                    cachedAtMs = now
                }
            }
            finalList
        }

    suspend fun pickPersonalizedNotificationTrack(): RecommendedTrack? =
        withContext(Dispatchers.IO) {
            val enabled = dataStoreManager.getString(DataStoreManager.AI_PUSH_NOTIFICATIONS_ENABLED).first()
            if (enabled == DataStoreManager.FALSE) return@withContext null

            val historyIds =
                (dataStoreManager.getString(KEY_LAST_NOTIFIED_IDS).first() ?: "")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toMutableList()
            val alreadyNotified = historyIds.toSet()

            val recommendations = getRecommendations(forceRefresh = false, limit = 12)
            val chosen =
                recommendations.firstOrNull { it.track.videoId !in alreadyNotified }
                    ?: recommendations.firstOrNull()
                    ?: return@withContext null

            historyIds.add(0, chosen.track.videoId)
            val trimmed = historyIds.distinct().take(25).joinToString(",")
            dataStoreManager.putString(KEY_LAST_NOTIFIED_IDS, trimmed)
            chosen
        }

    private suspend fun buildListeningProfile(): ListeningProfile {
        val recent = runCatching { localDataSource.getRecentSongs(25, 0) }.getOrDefault(emptyList())
        val mostPlayed = runCatching { localDataSource.getMostPlayedSongs().firstOrNull().orEmpty().take(20) }.getOrDefault(emptyList())
        val liked = runCatching { localDataSource.getLikedSongs(20, 0) }.getOrDefault(emptyList())

        val combined = (mostPlayed + liked + recent).distinctBy { it.videoId }
        val artistCounts = LinkedHashMap<String, Int>()
        combined.forEach { song ->
            val weight = if (song.liked) 3 else 1 + song.totalPlayTime.coerceAtMost(5L).toInt()
            song.artistName.orEmpty().forEach { artist ->
                val clean = artist.trim()
                if (clean.isNotEmpty() && !clean.equals("Unknown Artist", ignoreCase = true)) {
                    artistCounts[clean] = (artistCounts[clean] ?: 0) + weight
                }
            }
        }
        val topArtists = artistCounts.entries.sortedByDescending { it.value }.map { it.key }.take(12)
        val recentLabels =
            recent.take(15).map { song ->
                val artist = song.artistName?.firstOrNull().orEmpty()
                if (artist.isNotBlank()) "${song.title} - $artist" else song.title
            }
        val likedLabels =
            liked.take(12).map { song ->
                val artist = song.artistName?.firstOrNull().orEmpty()
                if (artist.isNotBlank()) "${song.title} - $artist" else song.title
            }
        val recentVideoIds = recent.map { it.videoId }.toSet()
        val recentNormalizedKeys = recent.map { normalizedKey(it.title, it.artistName?.firstOrNull().orEmpty()) }.toSet()

        return ListeningProfile(
            recentSongs = recent,
            mostPlayedSongs = mostPlayed,
            likedSongs = liked,
            topArtists = topArtists,
            recentLabels = recentLabels,
            likedLabels = likedLabels,
            recentVideoIds = recentVideoIds,
            recentNormalizedKeys = recentNormalizedKeys,
        )
    }

    private suspend fun resolveSeedsToPlayableTracks(
        seeds: List<AiSongRecommendation>,
        primarySource: String,
        excludeVideoIds: Set<String>,
        excludeNormalizedKeys: Set<String>,
    ): List<RecommendedTrack> =
        coroutineScope {
            seeds
                .chunked(6)
                .flatMap { batch ->
                    batch
                        .map { seed ->
                            async {
                                resolveSingleRecommendation(seed, primarySource)
                            }
                        }.awaitAll()
                }.filterNotNull()
                .filter { rec ->
                    val norm = normalizedKey(rec.track.title, rec.track.artists?.firstOrNull()?.name.orEmpty())
                    rec.track.videoId !in excludeVideoIds &&
                        norm !in excludeNormalizedKeys &&
                        isProperStudioTrack(rec.track)
                }.distinctBy { normalizedKey(it.track.title, it.track.artists?.firstOrNull()?.name.orEmpty()) }
        }

    private suspend fun resolveSingleRecommendation(
        seed: AiSongRecommendation,
        primarySource: String,
    ): RecommendedTrack? {
        val query = "${seed.title} ${seed.artist}".trim()
        if (query.isBlank()) return null

        suspend fun searchJio(): Pair<SongsResult, Double>? {
            val hits = runCatching { JioSaavnService.searchSongs(query) }.getOrDefault(emptyList())
            val best =
                hits
                    .filter { isProperStudioResult(it) }
                    .map { cand ->
                        cand to TrackMatcher.scoreCandidate(
                            expectedTitle = seed.title,
                            expectedArtist = seed.artist,
                            candidateTitle = cand.title.orEmpty(),
                            candidateArtists = cand.artists?.joinToString(", ") { it.name },
                            expectedDurationSec = null,
                            candidateDurationSec = cand.durationSeconds,
                        )
                    }.maxByOrNull { it.second }
            return best?.takeIf { TrackMatcher.isAcceptableMatch(it.second) }
        }

        suspend fun searchYt(): Pair<SongsResult, Double>? {
            val hits =
                runCatching {
                    youTube.search(query, YouTube.SearchFilter.FILTER_SONG).getOrNull()?.let { parseSearchSong(it) }
                }.getOrNull().orEmpty()
            val best =
                hits
                    .filter { isProperStudioResult(it) }
                    .map { cand ->
                        cand to TrackMatcher.scoreCandidate(
                            expectedTitle = seed.title,
                            expectedArtist = seed.artist,
                            candidateTitle = cand.title.orEmpty(),
                            candidateArtists = cand.artists?.joinToString(", ") { it.name },
                            expectedDurationSec = null,
                            candidateDurationSec = cand.durationSeconds,
                        )
                    }.maxByOrNull { it.second }
            return best?.takeIf { TrackMatcher.isAcceptableMatch(it.second) }
        }

        return when (primarySource) {
            DataStoreManager.MUSIC_SOURCE_JIOSAAVN -> {
                val jio = searchJio()
                val chosen = jio?.first?.let { it to "AI Mix · JioSaavn" }
                    ?: searchYt()?.first?.let { it to "AI Mix · YouTube" }
                chosen?.let { (res, src) ->
                    RecommendedTrack(
                        track = res.toTrack(),
                        reason = seed.reason.ifBlank { "Tailored to your listening taste" },
                        source = src,
                    )
                }
            }

            DataStoreManager.MUSIC_SOURCE_YOUTUBE -> {
                val yt = searchYt()
                val chosen = yt?.first?.let { it to "AI Mix · YouTube" }
                    ?: searchJio()?.first?.let { it to "AI Mix · JioSaavn" }
                chosen?.let { (res, src) ->
                    RecommendedTrack(
                        track = res.toTrack(),
                        reason = seed.reason.ifBlank { "Tailored to your listening taste" },
                        source = src,
                    )
                }
            }

            else ->
                coroutineScope {
                    val jioDef = async { searchJio() }
                    val ytDef = async { searchYt() }
                    val jio = jioDef.await()
                    val yt = ytDef.await()
                    val pick =
                        when {
                            jio != null && yt != null ->
                                if (jio.second >= yt.second) jio.first to "AI Mix · JioSaavn" else yt.first to "AI Mix · YouTube"
                            jio != null -> jio.first to "AI Mix · JioSaavn"
                            yt != null -> yt.first to "AI Mix · YouTube"
                            else -> null
                        }
                    pick?.let { (res, src) ->
                        RecommendedTrack(
                            track = res.toTrack(),
                            reason = seed.reason.ifBlank { "Tailored to your listening taste" },
                            source = src,
                        )
                    }
                }
        }
    }

    private suspend fun buildHistoryFallbackTracks(
        profile: ListeningProfile,
        primarySource: String,
        musicLang: String,
        needed: Int,
        vibeHint: String? = null,
    ): List<RecommendedTrack> {
        if (needed <= 0) return emptyList()
        val out = ArrayList<RecommendedTrack>()
        val queries =
            if (!vibeHint.isNullOrBlank()) {
                val langPrefix = if (musicLang != "auto" && musicLang.isNotBlank()) "$musicLang " else ""
                val artistLead = profile.topArtists.take(2)
                buildList {
                    add("${langPrefix}$vibeHint songs" to vibeHint)
                    artistLead.forEach { artist ->
                        add("$artist $vibeHint" to "$artist · $vibeHint")
                    }
                    add("$vibeHint top tracks" to vibeHint)
                }
            } else if (profile.topArtists.isNotEmpty()) {
                profile.topArtists.take(4).map { "$it top songs" to "More from $it" }
            } else {
                val langPrefix = if (musicLang != "auto" && musicLang.isNotBlank()) "$musicLang " else ""
                listOf(
                    "${langPrefix}top trending hits" to "Popular right now",
                    "${langPrefix}chill vibes hits" to "Smooth studio picks",
                )
            }

        for ((query, reason) in queries) {
            if (out.size >= needed) break
            val candidates: List<Pair<Track, String>> =
                when (primarySource) {
                    DataStoreManager.MUSIC_SOURCE_YOUTUBE ->
                        runCatching {
                            youTube.search(query, YouTube.SearchFilter.FILTER_SONG).getOrNull()?.let { res ->
                                parseSearchSong(res).filter { isProperStudioResult(it) }.map { it.toTrack() to "YouTube Music" }
                            }
                        }.getOrNull().orEmpty()

                    else ->
                        runCatching {
                            JioSaavnService.searchSongs(query).filter { isProperStudioResult(it) }.map { it.toTrack() to "JioSaavn" }
                        }.getOrDefault(emptyList()).ifEmpty {
                            runCatching {
                                youTube.search(query, YouTube.SearchFilter.FILTER_SONG).getOrNull()?.let { res ->
                                    parseSearchSong(res).filter { isProperStudioResult(it) }.map { it.toTrack() to "YouTube Music" }
                                }
                            }.getOrNull().orEmpty()
                        }
                }

            for ((track, source) in candidates) {
                if (out.size >= needed) break
                val norm = normalizedKey(track.title, track.artists?.firstOrNull()?.name.orEmpty())
                if (track.videoId !in profile.recentVideoIds &&
                    norm !in profile.recentNormalizedKeys &&
                    isProperStudioTrack(track)
                ) {
                    out.add(RecommendedTrack(track = track, reason = reason, source = source))
                }
            }
        }
        return out.distinctBy { it.track.videoId }
    }

    private fun isProperStudioResult(res: SongsResult): Boolean {
        val dur = res.durationSeconds ?: 0
        if (dur in 1..59) return false
        val lower = res.title.orEmpty().lowercase()
        val blocked = listOf("#shorts", "teaser", "trailer", "status video", "whatsapp status", "ringtone")
        return blocked.none { lower.contains(it) }
    }

    private fun isProperStudioTrack(track: Track): Boolean {
        val dur = track.durationSeconds ?: 0
        if (dur in 1..59) return false
        val lower = track.title.lowercase()
        val blocked = listOf("#shorts", "teaser", "trailer", "status video", "whatsapp status", "ringtone")
        return blocked.none { lower.contains(it) }
    }

    private fun normalizedKey(title: String, artist: String): String {
        val t = title.lowercase().replace(Regex("[^a-z0-9]"), "")
        val a = artist.lowercase().replace(Regex("[^a-z0-9]"), "")
        return "${t}_$a"
    }

    private data class ListeningProfile(
        val recentSongs: List<SongEntity>,
        val mostPlayedSongs: List<SongEntity>,
        val likedSongs: List<SongEntity>,
        val topArtists: List<String>,
        val recentLabels: List<String>,
        val likedLabels: List<String>,
        val recentVideoIds: Set<String>,
        val recentNormalizedKeys: Set<String>,
    )
}
