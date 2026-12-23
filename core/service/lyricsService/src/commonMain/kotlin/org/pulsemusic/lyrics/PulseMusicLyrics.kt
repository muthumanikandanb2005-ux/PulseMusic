package org.pulsemusic.lyrics

import com.manikandan.ktorext.curl.CurlLogger
import com.manikandan.ktorext.encoding.brotli
import com.manikandan.ktorext.getEngine
import com.manikandan.logger.Logger
import io.ktor.client.HttpClient
import io.ktor.client.engine.ProxyConfig
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.cache.HttpCache
import io.ktor.client.plugins.compression.ContentEncoding
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.cookies.AcceptAllCookiesStorage
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.headers
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.pulsemusic.lyrics.am.AMTokenManager
import org.pulsemusic.lyrics.models.request.LyricsBody
import org.pulsemusic.lyrics.models.request.TranslatedLyricsBody
import org.pulsemusic.lyrics.models.request.VoteBody

class PulseMusicLyrics {
    private var httpClient = createClient()
    var proxy: ProxyConfig? = null
        set(value) {
            field = value
            httpClient.close()
            httpClient = createClient()
        }

    private val baseUrl = "https://api-lyrics.pulsemusic.org/v1/"

    private val amTokenManager = AMTokenManager()

    private fun createClient() =
        HttpClient(getEngine()) {
            expectSuccess = false
            followRedirects = true
            install(HttpCache)
            install(CurlLogger) {
                logger = { Logger.d("PulseMusicLyrics", it) }
            }
            install(HttpSend) {
                maxSendCount = 100
            }
            install(HttpCookies) {
                storage = AcceptAllCookiesStorage()
            }
            install(ContentNegotiation) {
                json(
                    Json {
                        prettyPrint = true
                        isLenient = true
                        ignoreUnknownKeys = true
                        explicitNulls = false
                        encodeDefaults = true
                    },
                )
            }
            install(ContentEncoding) {
                brotli(1.0F)
                gzip(0.9F)
                deflate(0.8F)
            }
            defaultRequest {
                url("https://api-lyrics.pulsemusic.org/v1")
            }
            if (proxy != null) {
                engine {
                    proxy = this@PulseMusicLyrics.proxy
                }
            }
        }

    private fun HttpRequestBuilder.buildDefaultHeaders(
        timestamp: String? = null,
        hmac: String? = null,
    ) {
        headers {
            header(HttpHeaders.Accept, "application/json")
            header(HttpHeaders.UserAgent, "PulseMusicLyrics/2.0")
            header(HttpHeaders.ContentType, "application/json")
            timestamp?.let {
                header("X-Timestamp", it)
            }
            hmac?.let {
                header("X-HMAC", it)
            }
        }
    }

    private fun HttpRequestBuilder.buildAMHeaders(token: String) {
        headers {
            header("Authorization", "Bearer $token")
            header("Origin", "https://music.apple.com")
            header("Referer", "https://music.apple.com/")
            header(
                HttpHeaders.UserAgent,
                "Mozilla/5.0 (Macintosh; Intel Mac OS X 10.15; rv:152.0) Gecko/20100101 Firefox/152.0",
            )
            header(HttpHeaders.Accept, "application/json")
        }
    }

    suspend fun findLyricsByVideoId(videoId: String) =
        httpClient.get(baseUrl + videoId) {
            buildDefaultHeaders()
        }

    suspend fun findTranslatedLyrics(
        videoId: String,
        language: String,
    ) = httpClient.get(baseUrl + "translated/$videoId/$language") {
        buildDefaultHeaders()
    }

    suspend fun insertLyrics(
        lyricsBody: LyricsBody,
        hmacTimestamp: Pair<String, String>,
    ) = httpClient.post {
        buildDefaultHeaders(
            timestamp = hmacTimestamp.second,
            hmac = hmacTimestamp.first,
        )
        setBody(lyricsBody)
    }

    suspend fun insertTranslatedLyrics(
        translatedLyricsBody: TranslatedLyricsBody,
        hmacTimestamp: Pair<String, String>,
    ) = httpClient.post(baseUrl + "translated") {
        buildDefaultHeaders(
            timestamp = hmacTimestamp.second,
            hmac = hmacTimestamp.first,
        )
        setBody(translatedLyricsBody)
    }

    suspend fun voteLyrics(
        id: String,
        upvote: Boolean,
        hmacTimestamp: Pair<String, String>,
    ) = httpClient.post(baseUrl + "vote") {
        buildDefaultHeaders(
            timestamp = hmacTimestamp.second,
            hmac = hmacTimestamp.first,
        )
        setBody(
            VoteBody(
                id = id,
                vote = if (upvote) 1 else 0, // 1 for upvote, 0 for downvote
            ),
        )
    }

    suspend fun voteTranslatedLyrics(
        id: String,
        upvote: Boolean,
        hmacTimestamp: Pair<String, String>,
    ) = httpClient.post(baseUrl + "translated/vote") {
        buildDefaultHeaders(
            timestamp = hmacTimestamp.second,
            hmac = hmacTimestamp.first,
        )
        setBody(
            VoteBody(
                id = id,
                vote = if (upvote) 1 else 0, // 1 for upvote, 0 for downvote
            ),
        )
    }

    suspend fun getLrclibLyricsExact(
        trackName: String,
        artistName: String,
        duration: Int? = null,
        albumName: String? = null,
        clientId: String = "Q577SzaQFl01aTiReKY9NKgkcENPwiaHVceaOk4p8JQ",
    ) = httpClient.get("https://lrclib.net/api/get") {
        buildDefaultHeaders()
        header("Lrclib-Client", clientId)
        header("X-Client-Id", clientId)
        header("User-Agent", "PulseMusic/3.1.8 ($clientId)")
        parameter("track_name", trackName)
        parameter("artist_name", artistName)
        if (duration != null && duration > 0) {
            parameter("duration", duration)
        }
        albumName?.let { parameter("album_name", it) }
    }

    suspend fun searchLrclibLyrics(
        q_track: String,
        q_artist: String,
        clientId: String = "Q577SzaQFl01aTiReKY9NKgkcENPwiaHVceaOk4p8JQ",
    ) = httpClient.get("https://lrclib.net/api/search") {
        buildDefaultHeaders()
        header("Lrclib-Client", clientId)
        header("X-Client-Id", clientId)
        header("User-Agent", "PulseMusic/3.1.8 ($clientId)")
        if (q_track.isNotBlank()) parameter("track_name", q_track)
        if (q_artist.isNotBlank()) parameter("artist_name", q_artist)
        parameter("q", "$q_artist $q_track".trim())
    }

    suspend fun searchBetterLyrics(
        q_track: String,
        q_artist: String,
        durationSeconds: Int?,
    ) = httpClient.get("https://lyrics-api.boidu.dev/getLyrics") {
        buildDefaultHeaders()
        parameter("s", q_track)
        parameter("a", q_artist)
        durationSeconds?.let {
            parameter("d", it)
        }
    }

    suspend fun searchBiniLyrics(
        track: String,
        artist: String,
        duration: Int? = null,
        isrc: String? = null,
    ): HttpResponse =
        httpClient.get("https://lyrics-api.binimum.org/") {
            buildDefaultHeaders()
            header(HttpHeaders.UserAgent, "PulseMusic/3.2.3")
            if (!isrc.isNullOrBlank()) {
                parameter("isrc", isrc.trim().uppercase().replace("-", ""))
            } else {
                parameter("track", track.trim())
                parameter("artist", artist.trim())
                if (duration != null && duration > 0) {
                    parameter("duration", duration)
                }
            }
        }

    suspend fun fetchRawLyricsFromUrl(url: String): HttpResponse =
        httpClient.get(url) {
            buildDefaultHeaders()
            header(HttpHeaders.UserAgent, "PulseMusic/3.2.3")
        }

    fun lyricaEndpointCandidates(customBaseUrl: String? = null): List<String> {
        val custom = customBaseUrl?.trim()?.trimEnd('/')?.ifBlank { null }
        return if (custom != null) {
            listOf(custom)
        } else {
            // Vercel first (clean UTF-8 + full timed/translated payload), Netlify second as mirror.
            listOf(
                "https://pulsemusic-landing.vercel.app/api/lyrica",
                "https://pulsemusic-75581-main.netlify.app/api/lyrica",
            )
        }
    }

    suspend fun searchLyricaFromEndpoint(
        endpointUrl: String,
        track: String,
        artist: String,
        timestamps: Boolean = true,
        word: Boolean = true,
        translate: Boolean = true,
        romanize: Boolean = false,
        language: String = "en",
    ): HttpResponse =
        httpClient.get(endpointUrl) {
            header(HttpHeaders.Accept, "application/json")
            header(HttpHeaders.UserAgent, "PulseMusic/4.2.13 (Lyrica Integration)")
            parameter("song", track.trim())
            parameter("artist", artist.trim())
            if (timestamps) parameter("timestamps", "true")
            if (word) parameter("word", "true")
            if (translate) parameter("translate", "true")
            if (romanize) parameter("romanize", "true")
            parameter("language", normalizeLyricaLanguage(language))
        }

    suspend fun searchLyricaLyrics(
        track: String,
        artist: String,
        timestamps: Boolean = true,
        word: Boolean = true,
        translate: Boolean = true,
        romanize: Boolean = false,
        language: String = "en",
        customBaseUrl: String? = null,
    ): HttpResponse {
        val candidates = lyricaEndpointCandidates(customBaseUrl)
        var lastResponse: HttpResponse? = null
        var lastError: Throwable? = null
        for (base in candidates) {
            try {
                val res = searchLyricaFromEndpoint(
                    endpointUrl = base,
                    track = track,
                    artist = artist,
                    timestamps = timestamps,
                    word = word,
                    translate = translate,
                    romanize = romanize,
                    language = language,
                )
                if (res.status.value in 200..299) {
                    return res
                }
                lastResponse = res
            } catch (t: Throwable) {
                lastError = t
            }
        }
        return lastResponse ?: throw (lastError ?: IllegalStateException("Lyrica request failed"))
    }

    private fun normalizeLyricaLanguage(raw: String): String =
        when (raw.trim().lowercase()) {
            "", "english" -> "en"
            "spanish" -> "es"
            "french" -> "fr"
            "german" -> "de"
            "hindi" -> "hi"
            "japanese" -> "ja"
            "vietnamese" -> "vi"
            "chinese" -> "zh"
            else -> raw.trim().lowercase().take(2).ifBlank { "en" }
        }

    suspend fun getSpotifyLyricsFromApi(
        endpoint: String,
        trackId: String? = null,
        spotifyUrl: String? = null,
        query: String? = null,
    ): HttpResponse {
        val cleanEndpoint = endpoint.trim().trimEnd('/')
        val url = if (cleanEndpoint.startsWith("http://") || cleanEndpoint.startsWith("https://")) {
            cleanEndpoint
        } else {
            "https://$cleanEndpoint"
        }
        return httpClient.get(url) {
            buildDefaultHeaders()
            trackId?.takeIf { it.isNotBlank() }?.let { parameter("trackid", it) }
            spotifyUrl?.takeIf { it.isNotBlank() }?.let { parameter("url", it) }
            query?.takeIf { it.isNotBlank() }?.let { parameter("q", it) }
        }
    }

    suspend fun searchAMArtist(
        name: String,
        limit: Int,
    ): HttpResponse {
        val response = requestAMSearch(name, limit, amTokenManager.getToken(httpClient))
        // Expired bearer -> refresh the token once and retry on a fresh request.
        if (response.status.value == 401) {
            amTokenManager.clearToken()
            return requestAMSearch(name, limit, amTokenManager.getToken(httpClient))
        }
        return response
    }

    private suspend fun requestAMSearch(
        name: String,
        limit: Int,
        token: String,
    ) = httpClient.get("https://amp-api-edge.music.apple.com/v1/catalog/us/search") {
        parameter("term", name)
        parameter("types", "artists")
        parameter("fields[artists]", "url,name,artwork")
        parameter("art[url]", "f")
        parameter("format[resources]", "map")
        parameter("extend", "artistUrl")
        parameter("l", "en-US")
        parameter("limit", limit)
        parameter("platform", "web")
        buildAMHeaders(token)
    }

    suspend fun getAMArtist(id: String): HttpResponse {
        val response = requestAMArtist(id, amTokenManager.getToken(httpClient))
        // Expired bearer -> refresh the token once and retry on a fresh request.
        if (response.status.value == 401) {
            amTokenManager.clearToken()
            return requestAMArtist(id, amTokenManager.getToken(httpClient))
        }
        return response
    }

    private suspend fun requestAMArtist(
        id: String,
        token: String,
    ) = httpClient.get("https://amp-api.music.apple.com/v1/catalog/us/artists/$id") {
        parameter("art[url]", "c,f")
        parameter("extend", "editorialArtwork,hero,keyColor")
        parameter("format[resources]", "map")
        parameter("l", "en-US")
        parameter("platform", "web")
        buildAMHeaders(token)
    }

    /**
     * Search the AM catalog for an album. `extend=editorialVideo` fills the animated artwork in
     * on the search response itself, so — unlike the artist flow — no per-album follow-up request
     * is needed. Mirrors [searchAMArtist], including the refresh-once-on-401 retry.
     */
    suspend fun searchAMAlbum(
        query: String,
        limit: Int,
    ): HttpResponse {
        val response = requestAMAlbumSearch(query, limit, amTokenManager.getToken(httpClient))
        // Expired bearer -> refresh the token once and retry on a fresh request.
        if (response.status.value == 401) {
            amTokenManager.clearToken()
            return requestAMAlbumSearch(query, limit, amTokenManager.getToken(httpClient))
        }
        return response
    }

    private suspend fun requestAMAlbumSearch(
        query: String,
        limit: Int,
        token: String,
    ) = httpClient.get("https://amp-api-edge.music.apple.com/v1/catalog/us/search") {
        parameter("term", query)
        parameter("types", "albums")
        // Narrowing to the fields actually read drops ~23% off the response without losing
        // editorialVideo, and this runs once per played track.
        parameter("fields[albums]", "name,artistName,url,artwork,editorialVideo")
        parameter("format[resources]", "map")
        parameter("extend", "editorialVideo")
        parameter("l", "en-US")
        parameter("limit", limit)
        parameter("platform", "web")
        buildAMHeaders(token)
    }

    /**
     * Find the album a *track* belongs to, and bring that album's animated artwork back with it.
     *
     * Searching `types=albums` with a track title cannot do this: AM answers with the singles that
     * share the title — "Blinding Lights - Single" rather than "After Hours" — and a single never
     * carries animated artwork, so the search succeeds while the result is always empty. Asking for
     * songs and including their albums returns the parent album itself, already extended.
     */
    suspend fun searchAMSongs(
        query: String,
        limit: Int,
    ): HttpResponse {
        val response = requestAMSongSearch(query, limit, amTokenManager.getToken(httpClient))
        // Expired bearer -> refresh the token once and retry on a fresh request.
        if (response.status.value == 401) {
            amTokenManager.clearToken()
            return requestAMSongSearch(query, limit, amTokenManager.getToken(httpClient))
        }
        return response
    }

    private suspend fun requestAMSongSearch(
        query: String,
        limit: Int,
        token: String,
    ) = httpClient.get("https://amp-api-edge.music.apple.com/v1/catalog/us/search") {
        parameter("term", query)
        parameter("types", "songs")
        parameter("include[songs]", "albums")
        parameter("format[resources]", "map")
        parameter("extend", "editorialVideo")
        parameter("l", "en-US")
        parameter("limit", limit)
        parameter("platform", "web")
        buildAMHeaders(token)
    }

    /**
     * Fetch an animated-artwork playlist off Apple's media CDN. Deliberately without the AM headers:
     * this host takes no bearer, serves no DRM and needs no origin — sending them only invites the
     * edge to treat the request as something it is not.
     */
    suspend fun fetchAMHlsPlaylist(url: String): HttpResponse = httpClient.get(url)

    private var musixMatchToken: String? = null
    private var musixMatchTokenExpiry: kotlin.time.ComparableTimeMark? = null

    suspend fun getMusixMatchToken(): String? {
        val expiry = musixMatchTokenExpiry
        if (musixMatchToken != null && expiry != null && expiry.hasNotPassedNow()) {
            return musixMatchToken
        }
        return try {
            val resp = httpClient.get("https://apic-desktop.musixmatch.com/ws/1.1/token.get?app_id=web-desktop-app-v1.0") {
                header("Cookie", "AWSELBCORS=0; AWSELB=0;")
            }
            if (resp.status.value in 200..299) {
                val jsonText = resp.bodyAsText()
                val jsonObj = Json.parseToJsonElement(jsonText).jsonObject
                val token = jsonObj["message"]?.jsonObject?.get("body")?.jsonObject?.get("user_token")?.jsonPrimitive?.contentOrNull
                if (token != null) {
                    musixMatchToken = token
                    musixMatchTokenExpiry = kotlin.time.TimeSource.Monotonic.markNow() + kotlin.time.Duration.parse("10m")
                }
                token
            } else null
        } catch (e: Exception) {
            Logger.e("MusixMatch", "Failed to get token: ${e.message}")
            null
        }
    }

    suspend fun searchMusixMatchLyrics(
        q_track: String,
        q_artist: String,
        durationSeconds: Int?,
    ): String? {
        val token = getMusixMatchToken() ?: return null
        val query = "$q_track $q_artist"
        try {
            // 1. First try macro.search + track.subtitle.get
            val searchResp = httpClient.get("https://apic-desktop.musixmatch.com/ws/1.1/macro.search") {
                parameter("app_id", "web-desktop-app-v1.0")
                parameter("page_size", "5")
                parameter("page", "1")
                parameter("s_track_rating", "desc")
                parameter("quorum_factor", "1.0")
                parameter("q", query)
                parameter("usertoken", token)
                header("Cookie", "AWSELBCORS=0; AWSELB=0;")
            }
            var trackId: Long? = null
            if (searchResp.status.value in 200..299) {
                val searchJson = Json.parseToJsonElement(searchResp.bodyAsText()).jsonObject
                val trackList = searchJson["message"]?.jsonObject?.get("body")?.jsonObject
                    ?.get("macro_result_list")?.jsonObject?.get("track_list")?.jsonArray
                if (!trackList.isNullOrEmpty()) {
                    for (item in trackList) {
                        val trackObj = item.jsonObject["track"]?.jsonObject
                        val id = trackObj?.get("track_id")?.jsonPrimitive?.longOrNull
                        if (id != null) {
                            trackId = id
                            break
                        }
                    }
                }
            }

            if (trackId != null) {
                val subResp = httpClient.get("https://apic-desktop.musixmatch.com/ws/1.1/track.subtitle.get") {
                    parameter("app_id", "web-desktop-app-v1.0")
                    parameter("subtitle_format", "lrc")
                    parameter("track_id", trackId)
                    parameter("usertoken", token)
                    header("Cookie", "AWSELBCORS=0; AWSELB=0;")
                }
                if (subResp.status.value in 200..299) {
                    val subJson = Json.parseToJsonElement(subResp.bodyAsText()).jsonObject
                    val lrc = subJson["message"]?.jsonObject?.get("body")?.jsonObject
                        ?.get("subtitle")?.jsonObject?.get("subtitle_body")?.jsonPrimitive?.contentOrNull
                    if (!lrc.isNullOrBlank()) {
                        return lrc
                    }
                }

                val lyricsResp = httpClient.get("https://apic-desktop.musixmatch.com/ws/1.1/track.lyrics.get") {
                    parameter("app_id", "web-desktop-app-v1.0")
                    parameter("track_id", trackId)
                    parameter("usertoken", token)
                    header("Cookie", "AWSELBCORS=0; AWSELB=0;")
                }
                if (lyricsResp.status.value in 200..299) {
                    val lyricsJson = Json.parseToJsonElement(lyricsResp.bodyAsText()).jsonObject
                    val body = lyricsJson["message"]?.jsonObject?.get("body")?.jsonObject
                        ?.get("lyrics")?.jsonObject?.get("lyrics_body")?.jsonPrimitive?.contentOrNull
                    if (!body.isNullOrBlank()) {
                        val cleanedBody = body.substringBefore("******* This Lyrics is NOT for Commercial use").trim()
                        return cleanedBody.ifBlank { body }
                    }
                }
            }

            // 2. Alternative method: macro.subtitles.get
            val altResp = httpClient.get("https://apic-desktop.musixmatch.com/ws/1.1/macro.subtitles.get") {
                parameter("format", "json")
                parameter("namespace", "lyrics_richsynched")
                parameter("subtitle_format", "mxm")
                parameter("app_id", "web-desktop-app-v1.0")
                parameter("usertoken", token)
                parameter("q_artist", q_artist)
                parameter("q_track", q_track)
                durationSeconds?.let {
                    parameter("q_duration", it)
                    parameter("f_subtitle_length", it)
                }
                header("Cookie", "AWSELBCORS=0; AWSELB=0;")
            }
            if (altResp.status.value in 200..299) {
                val altJson = Json.parseToJsonElement(altResp.bodyAsText()).jsonObject
                val subList = altJson["message"]?.jsonObject?.get("body")?.jsonObject
                    ?.get("macro_calls")?.jsonObject?.get("track.subtitles.get")?.jsonObject
                    ?.get("message")?.jsonObject?.get("body")?.jsonObject
                    ?.get("subtitle_list")?.jsonArray
                val subBody = subList?.firstOrNull()?.jsonObject?.get("subtitle")?.jsonObject?.get("subtitle_body")?.jsonPrimitive?.contentOrNull
                if (!subBody.isNullOrBlank()) {
                    return subBody
                }
            }
        } catch (e: Exception) {
            Logger.e("MusixMatch", "Error searching MusixMatch: ${e.message}")
        }
        return null
    }
}
