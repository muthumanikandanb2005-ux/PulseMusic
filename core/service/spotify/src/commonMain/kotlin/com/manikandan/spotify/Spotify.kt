package com.manikandan.spotify

import com.manikandan.spotify.auth.SpotApiVault
import com.manikandan.spotify.auth.SpotifyAuth
import com.manikandan.spotify.model.response.spotify.CanvasResponse
import com.manikandan.spotify.model.response.spotify.ClientTokenResponse
import com.manikandan.spotify.model.response.spotify.PersonalTokenResponse
import com.manikandan.spotify.model.response.spotify.SpotifyAlbumItem
import com.manikandan.spotify.model.response.spotify.SpotifyArtistItem
import com.manikandan.spotify.model.response.spotify.SpotifyArtistProfileItem
import com.manikandan.spotify.model.response.spotify.SpotifyArtistsSearchResponse
import com.manikandan.spotify.model.response.spotify.SpotifyFeaturedPlaylistsResponse
import com.manikandan.spotify.model.response.spotify.SpotifyFollowedArtistsResponse
import com.manikandan.spotify.model.response.spotify.SpotifyFollowersRef
import com.manikandan.spotify.model.response.spotify.SpotifyImage
import com.manikandan.spotify.model.response.spotify.SpotifyLyricsResponse
import com.manikandan.spotify.model.response.spotify.SpotifyOwner
import com.manikandan.spotify.model.response.spotify.SpotifyPlaylistDetailResponse
import com.manikandan.spotify.model.response.spotify.SpotifyPlaylistItem
import com.manikandan.spotify.model.response.spotify.SpotifyPlaylistTrackEntry
import com.manikandan.spotify.model.response.spotify.SpotifyPlaylistTracksPage
import com.manikandan.spotify.model.response.spotify.SpotifyRecentlyPlayedItem
import com.manikandan.spotify.model.response.spotify.SpotifyRecentlyPlayedResponse
import com.manikandan.spotify.model.response.spotify.SpotifySavedTracksResponse
import com.manikandan.spotify.model.response.spotify.SpotifyTopArtistsResponse
import com.manikandan.spotify.model.response.spotify.SpotifyTopTracksResponse
import com.manikandan.spotify.model.response.spotify.SpotifyTrackItem
import com.manikandan.spotify.model.response.spotify.SpotifyTracksRef
import com.manikandan.spotify.model.response.spotify.SpotifyTracksSearchResponse
import com.manikandan.spotify.model.response.spotify.SpotifyUserPlaylistsResponse
import com.manikandan.spotify.model.response.spotify.SpotifyUserProfileResponse
import com.manikandan.spotify.model.response.spotify.search.SpotifySearchResponse
import io.ktor.client.call.body
import io.ktor.client.engine.ProxyBuilder
import io.ktor.client.engine.http
import io.ktor.client.statement.bodyAsText
import io.ktor.util.date.getTimeMillis
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class Spotify {
    private val spotifyClient = SpotifyClient()
    private val bundleSession = SpotApiBundleSession(spotifyClient)
    private val spotifyAuth = SpotifyAuth(spotifyClient, bundleSession)
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private data class CachedSpotSession(
        val spdc: String,
        val accessToken: String,
        val clientToken: String,
        val clientId: String,
        val clientVersion: String,
        val ttlMs: Long,
        val mark: TimeMark,
    ) {
        fun isFresh(): Boolean = mark.elapsedNow().inWholeMilliseconds < (ttlMs - 60_000L)
    }

    private val tokenMutex = Mutex()
    private var authSession: CachedSpotSession? = null
    private var anonSession: CachedSpotSession? = null

    fun removeProxy() {
        spotifyClient.proxy = null
    }

    fun setProxy(
        isHttp: Boolean,
        host: String,
        port: Int,
    ) {
        val verifiedHost =
            if (!host.contains("http")) {
                "http://$host"
            } else {
                host
            }
        runCatching {
            if (isHttp) ProxyBuilder.http("$verifiedHost:$port") else ProxyBuilder.socks(verifiedHost, port)
        }.onSuccess {
            spotifyClient.proxy = it
        }
    }

    suspend fun getPersonalToken(spdc: String) =
        runCatching {
            spotifyClient.getSpotifyLyricsToken(SpotifyClient.cleanSpdcValue(spdc)).body<PersonalTokenResponse>()
        }

    fun clearAuthSession() {
        authSession = null
    }

    suspend fun getPersonalTokenWithTotp(spdc: String) = spotifyAuth.refreshToken(spdc)

    suspend fun getClientToken() =
        runCatching {
            spotifyClient
                .getSpotifyClientToken(
                    clientId = SpotApiVault.defaultClientId(),
                    clientVersion = bundleSession.currentClientVersion(),
                )
                .body<ClientTokenResponse>()
        }

    suspend fun searchSpotifyTrack(
        query: String,
        authToken: String,
        clientToken: String,
    ) = runCatching {
        val dynamicHash = bundleSession.resolveQueryHash("searchTracks")
        spotifyClient
            .searchSpotifyTrack(query, authToken, clientToken, shaHash = dynamicHash)
            .body<SpotifySearchResponse>()
    }

    suspend fun getSpotifyLyrics(
        trackId: String,
        token: String,
        clientToken: String,
    ) = runCatching {
        spotifyClient
            .getSpotifyLyrics(
                token = token,
                clientToken = clientToken,
                trackId = trackId,
            ).body<SpotifyLyricsResponse>()
    }

    suspend fun getSpotifyCanvas(
        trackId: String,
        token: String,
        clientToken: String,
    ) = runCatching {
        spotifyClient.getSpotifyCanvas(trackId, token, clientToken).body<CanvasResponse>()
    }

    suspend fun getUserProfile(token: String) = runCatching {
        spotifyClient.getSpotifyUserProfile(token).body<SpotifyUserProfileResponse>()
    }

    suspend fun getUserPlaylists(token: String, limit: Int = 50) = runCatching {
        spotifyClient.getSpotifyUserPlaylists(token, limit).body<SpotifyUserPlaylistsResponse>()
    }

    suspend fun getRecentlyPlayed(token: String, limit: Int = 20) = runCatching {
        spotifyClient.getSpotifyRecentlyPlayed(token, limit).body<SpotifyRecentlyPlayedResponse>()
    }

    fun seedSessionFromCache(
        spdc: String,
        accessToken: String,
        clientToken: String,
        expiresAtMs: Long,
    ) {
        val cleanSpdc = SpotifyClient.cleanSpdcValue(spdc)
        if (cleanSpdc.isBlank() || accessToken.isBlank() || clientToken.isBlank()) return
        val remainingMs = expiresAtMs - getTimeMillis()
        if (remainingMs <= 120_000L) return
        val current = authSession
        if (current != null && current.spdc == cleanSpdc && current.isFresh()) return
        authSession = CachedSpotSession(
            spdc = cleanSpdc,
            accessToken = accessToken,
            clientToken = clientToken,
            clientId = SpotApiVault.defaultClientId(),
            clientVersion = bundleSession.currentClientVersion(),
            ttlMs = remainingMs.coerceIn(120_000L, 3_600_000L),
            mark = TimeSource.Monotonic.markNow(),
        )
    }

    private suspend fun getOrCreateSession(
        spdc: String,
        forceRefresh: Boolean = false,
        allowAnonymousFallback: Boolean = false,
    ): CachedSpotSession? = tokenMutex.withLock {
        val cleanSpdc = SpotifyClient.cleanSpdcValue(spdc)
        if (cleanSpdc.isBlank() && !allowAnonymousFallback) return@withLock null

        val cached = if (cleanSpdc.isNotBlank()) authSession else anonSession
        if (!forceRefresh &&
            cached != null &&
            cached.spdc == cleanSpdc &&
            cached.accessToken.isNotBlank() &&
            cached.clientToken.isNotBlank() &&
            cached.isFresh()
        ) {
            return@withLock cached
        }

        val quickHtml = if (!forceRefresh) {
            runCatching { bundleSession.warmHtmlQuick(cleanSpdc, force = false) }.getOrNull()
        } else {
            runCatching { bundleSession.warmIfNeeded(cleanSpdc, force = true) }.getOrNull()
        }
        // Reject an anonymous HTML session token when sp_dc is set so authenticated endpoints
        // don't get poisoned with an anonymous Bearer token.
        val usableQuickEmbeddedToken =
            quickHtml?.embeddedAccessToken?.takeIf {
                it.isNotBlank() && (cleanSpdc.isBlank() || !quickHtml.embeddedIsAnonymous)
            }
        val clientVer = quickHtml?.clientVersion ?: bundleSession.currentClientVersion()

        val (tokenResp, prefetchedClientToken) = coroutineScope {
            val tokenDeferred = if (usableQuickEmbeddedToken != null && !forceRefresh) {
                null
            } else {
                async {
                    var resp = getPersonalTokenWithTotp(cleanSpdc).getOrNull()
                    if (resp == null || resp.accessToken.isBlank() || (cleanSpdc.isNotBlank() && resp.isAnonymous)) {
                        val fallbackResp = getPersonalToken(cleanSpdc).getOrNull()
                        if (fallbackResp != null && fallbackResp.accessToken.isNotBlank()) {
                            resp = fallbackResp
                        }
                    }
                    resp
                }
            }
            val clientDeferred = if (!forceRefresh && !cached?.clientToken.isNullOrBlank()) {
                null
            } else {
                async {
                    val cid = SpotApiVault.defaultClientId()
                    runCatching {
                        spotifyClient.getSpotifyClientToken(
                            clientId = cid,
                            clientVersion = clientVer,
                        ).body<ClientTokenResponse>().grantedToken.token
                    }.getOrNull()
                }
            }
            (tokenDeferred?.await()) to (clientDeferred?.await())
        }

        val authedRespToken =
            tokenResp?.accessToken?.takeIf {
                it.isNotBlank() && (cleanSpdc.isBlank() || !tokenResp.isAnonymous)
            }
        val warmFullResult =
            if (authedRespToken == null && usableQuickEmbeddedToken == null) {
                runCatching { bundleSession.warmIfNeeded(cleanSpdc, force = false) }.getOrNull()
            } else {
                null
            }
        val usableWarmEmbeddedToken =
            warmFullResult?.embeddedAccessToken?.takeIf {
                it.isNotBlank() && (cleanSpdc.isBlank() || !warmFullResult.embeddedIsAnonymous)
            }
        val anonFallbackToken =
            if (allowAnonymousFallback) {
                tokenResp?.accessToken?.takeIf { it.isNotBlank() }
                    ?: quickHtml?.embeddedAccessToken?.takeIf { it.isNotBlank() }
                    ?: warmFullResult?.embeddedAccessToken?.takeIf { it.isNotBlank() }
            } else {
                null
            }

        val isResolvedAnonymous =
            authedRespToken == null && usableQuickEmbeddedToken == null && usableWarmEmbeddedToken == null
        val accessToken =
            authedRespToken
                ?: usableQuickEmbeddedToken
                ?: usableWarmEmbeddedToken
                ?: anonFallbackToken
                ?: return@withLock null

        val clientId = tokenResp?.clientId?.takeIf { it.isNotBlank() } ?: SpotApiVault.defaultClientId()
        val expMs = tokenResp?.accessTokenExpirationTimestampMs ?: 0L
        val ttlMs = if (expMs > 0L) {
            (expMs - getTimeMillis()).coerceIn(120_000L, 3_600_000L)
        } else {
            1_800_000L
        }

        val existingClientToken = cached?.clientToken?.takeIf { !forceRefresh && it.isNotBlank() }
        val clientToken = existingClientToken
            ?: prefetchedClientToken
            ?: runCatching {
                spotifyClient.getSpotifyClientToken(
                    clientId = clientId,
                    clientVersion = clientVer,
                ).body<ClientTokenResponse>().grantedToken.token
            }.getOrNull()
            ?: ""

        val nextSession = CachedSpotSession(
            spdc = if (isResolvedAnonymous) "" else cleanSpdc,
            accessToken = accessToken,
            clientToken = clientToken,
            clientId = clientId,
            clientVersion = clientVer,
            ttlMs = ttlMs,
            mark = TimeSource.Monotonic.markNow(),
        )
        if (!isResolvedAnonymous && cleanSpdc.isNotBlank()) {
            authSession = nextSession
        } else {
            anonSession = nextSession
        }
        nextSession
    }

    suspend fun getValidAccessToken(
        spdc: String,
        forceRefresh: Boolean = false,
        allowAnonymousFallback: Boolean = false,
    ): String? =
        getOrCreateSession(spdc, forceRefresh = forceRefresh, allowAnonymousFallback = allowAnonymousFallback)?.accessToken

    suspend fun getSessionTokens(
        spdc: String = "",
        forceRefresh: Boolean = false,
        allowAnonymousFallback: Boolean = true,
    ): Pair<String, String>? {
        val session = getOrCreateSession(spdc, forceRefresh = forceRefresh, allowAnonymousFallback = allowAnonymousFallback)
            ?: return null
        if (session.accessToken.isBlank() || session.clientToken.isBlank()) return null
        return session.accessToken to session.clientToken
    }

    suspend fun fetchTrackById(
        spdc: String = "",
        trackId: String,
    ): Result<SpotifyTrackItem> = runCatching {
        val cleanId = trackId
            .removePrefix("sp_track:")
            .removePrefix("spotify:track:")
            .substringBefore("?")
            .trim()
        require(cleanId.matches(Regex("^[A-Za-z0-9]{22}$"))) {
            "Invalid Spotify track ID: $trackId"
        }

        val cleanSpdc = spdc.removePrefix("sp_dc=").trim()
        val pfData = executePathfinder(
            spdc = cleanSpdc,
            operationName = "getTrack",
            variables = buildJsonObject { put("uri", "spotify:track:$cleanId") },
            allowAnonymous = true,
        )
        val pfNode = pfData?.obj("trackUnion") ?: pfData?.obj("trackV2") ?: pfData?.obj("track")
        val pfParsed = pfNode?.let { parsePathfinderTrack(it, "spotify:track:$cleanId") }
        if (pfParsed != null && pfParsed.name.isNotBlank()) {
            return@runCatching pfParsed
        }

        val session = getOrCreateSession(cleanSpdc, allowAnonymousFallback = true)
            ?: throw Exception("Failed to obtain Spotify session")
        val restItem = spotifyClient.getSpotifyTrackById(session.accessToken, cleanId).body<SpotifyTrackItem>()
        if (restItem.name.isBlank()) throw Exception("Empty track metadata for $cleanId")
        val upgradedAlbum = restItem.album?.let { alb ->
            alb.copy(
                images = alb.images.map { img ->
                    img.copy(url = upgradeSpotifyCdnUrl(img.url))
                },
            )
        }
        restItem.copy(
            id = restItem.id.ifBlank { cleanId },
            album = upgradedAlbum,
        )
    }

    private suspend fun executePathfinder(
        spdc: String,
        operationName: String,
        variables: JsonObject,
        allowAnonymous: Boolean = true,
    ): JsonObject? {
        val cleanSpdc = spdc.removePrefix("sp_dc=").trim()
        val sha = bundleSession.resolveQueryHash(operationName, cleanSpdc) ?: return null
        val session = getOrCreateSession(
            spdc = cleanSpdc,
            forceRefresh = false,
            allowAnonymousFallback = allowAnonymous,
        ) ?: return null

        var response = runCatching {
            spotifyClient.pathfinderQuery(
                operationName = operationName,
                sha256Hash = sha,
                variables = variables,
                authToken = session.accessToken,
                clientToken = session.clientToken,
                clientVersion = session.clientVersion,
            )
        }.getOrNull() ?: return null

        if (response.status.value == 401) {
            val fresh = getOrCreateSession(
                spdc = cleanSpdc,
                forceRefresh = true,
                allowAnonymousFallback = allowAnonymous,
            ) ?: return null
            response = runCatching {
                spotifyClient.pathfinderQuery(
                    operationName = operationName,
                    sha256Hash = sha,
                    variables = variables,
                    authToken = fresh.accessToken,
                    clientToken = fresh.clientToken,
                    clientVersion = fresh.clientVersion,
                )
            }.getOrNull() ?: return null
        }

        if (response.status.value !in 200..299) {
            val freshHash = bundleSession.resolveQueryHash(operationName, cleanSpdc, forceScan = true)
            if (!freshHash.isNullOrBlank() && freshHash != sha) {
                val activeSession = getOrCreateSession(cleanSpdc, forceRefresh = false, allowAnonymousFallback = allowAnonymous) ?: session
                response = runCatching {
                    spotifyClient.pathfinderQuery(
                        operationName = operationName,
                        sha256Hash = freshHash,
                        variables = variables,
                        authToken = activeSession.accessToken,
                        clientToken = activeSession.clientToken,
                        clientVersion = activeSession.clientVersion,
                    )
                }.getOrNull() ?: return null
            }
        }

        if (response.status.value !in 200..299) return null
        val root = runCatching { json.parseToJsonElement(response.bodyAsText()).jsonObject }.getOrNull()
        val dataObj = root?.get("data") as? JsonObject
        if (dataObj != null) return dataObj

        // Auto-heal rotated query hash once if GraphQL reported PersistedQueryNotFound
        val errorsText = root?.get("errors")?.toString().orEmpty()
        if (errorsText.contains("PersistedQueryNotFound", ignoreCase = true)) {
            val healedHash = bundleSession.resolveQueryHash(operationName, cleanSpdc, forceScan = true)
            if (!healedHash.isNullOrBlank() && healedHash != sha) {
                val healedSession = getOrCreateSession(cleanSpdc, forceRefresh = false, allowAnonymousFallback = allowAnonymous) ?: session
                val retryResp = runCatching {
                    spotifyClient.pathfinderQuery(
                        operationName = operationName,
                        sha256Hash = healedHash,
                        variables = variables,
                        authToken = healedSession.accessToken,
                        clientToken = healedSession.clientToken,
                        clientVersion = healedSession.clientVersion,
                    )
                }.getOrNull()
                if (retryResp != null && retryResp.status.value in 200..299) {
                    return runCatching { json.parseToJsonElement(retryResp.bodyAsText()).jsonObject }
                        .getOrNull()?.get("data") as? JsonObject
                }
            }
        }
        return null
    }

    // ========== User Playlists (SpotAPI libraryV3 + REST /v1/me/playlists) ==========

    suspend fun fetchPlaylistsWithSpdc(spdc: String): Result<List<SpotifyPlaylistItem>> = runCatching {
        val cleanSpdc = spdc.removePrefix("sp_dc=").trim()
        val collected = LinkedHashMap<String, SpotifyPlaylistItem>()

        val session = getOrCreateSession(cleanSpdc, allowAnonymousFallback = false)
            ?: throw Exception("Failed to obtain Spotify session")

        // Run REST /v1/me/playlists and Pathfinder libraryV3 concurrently for minimum startup latency
        val (restPlaylists, pfPlaylists) = coroutineScope {
            val restDeferred = async {
                val list = mutableListOf<SpotifyPlaylistItem>()
                var activeToken = session.accessToken
                var firstPageResp = runCatching {
                    spotifyClient.getSpotifyUserPlaylists(activeToken, limit = 50, offset = 0)
                }.getOrNull()
                if (firstPageResp?.status?.value == 401) {
                    activeToken = getOrCreateSession(cleanSpdc, forceRefresh = true)?.accessToken ?: activeToken
                    firstPageResp = runCatching {
                        spotifyClient.getSpotifyUserPlaylists(activeToken, limit = 50, offset = 0)
                    }.getOrNull()
                }
                val firstParsed = runCatching { firstPageResp?.body<SpotifyUserPlaylistsResponse>() }.getOrNull()
                if (firstParsed != null) {
                    list.addAll(firstParsed.items.filterNotNull().filter { it.id.isNotBlank() && it.name.isNotBlank() })
                    val totalToFetch = minOf(firstParsed.total, 200)
                    if (totalToFetch > 50 && list.size >= 50) {
                        val offsets = (50 until totalToFetch step 50).toList()
                        val extraPages = offsets.map { off ->
                            async {
                                runCatching {
                                    spotifyClient.getSpotifyUserPlaylists(activeToken, limit = 50, offset = off)
                                        .body<SpotifyUserPlaylistsResponse>()
                                        .items.filterNotNull()
                                }.getOrDefault(emptyList())
                            }
                        }.awaitAll()
                        extraPages.forEach { pageItems ->
                            list.addAll(pageItems.filter { it.id.isNotBlank() && it.name.isNotBlank() })
                        }
                    }
                }
                list
            }

            val pfDeferred = async {
                val list = mutableListOf<SpotifyPlaylistItem>()
                var libOffset = 0
                while (libOffset < 200) {
                    val libData = executePathfinder(
                        spdc = cleanSpdc,
                        operationName = "libraryV3",
                        variables = buildJsonObject {
                            put("limit", 100)
                            put("offset", libOffset)
                            putJsonArray("filters") { add(JsonPrimitive("Playlists")) }
                            put("order", null as String?)
                            put("textFilter", "")
                            putJsonArray("features") {}
                            put("folderUri", null as String?)
                            put("flatten", true)
                            putJsonArray("expandedFolders") {}
                            put("includeFoldersWhenFlattening", false)
                        },
                        allowAnonymous = false,
                    ) ?: break

                    val libraryV3 = libData.obj("me")?.obj("libraryV3") ?: break
                    val libItems = libraryV3.arr("items") ?: break
                    if (libItems.isEmpty()) break

                    for (el in libItems) {
                        val wrapper = (el as? JsonObject)?.obj("item") ?: continue
                        val data = wrapper.obj("data") ?: continue
                        val uri = wrapper.str("_uri") ?: data.str("uri") ?: continue
                        if (!uri.startsWith("spotify:playlist:")) continue
                        val plId = uri.removePrefix("spotify:playlist:")
                        val name = data.str("name")?.takeIf { it.isNotBlank() } ?: continue
                        list.add(parsePathfinderPlaylistSummary(plId, name, data))
                    }

                    val totalCount = libraryV3.int("totalCount") ?: 0
                    if (libItems.size < 100 || (totalCount > 0 && libOffset + libItems.size >= totalCount)) break
                    libOffset += 100
                }
                list
            }

            restDeferred.await() to pfDeferred.await()
        }

        restPlaylists.forEach { pl -> collected.putIfAbsentCompat(pl.id, pl) }
        pfPlaylists.forEach { parsedItem ->
            val existing = collected[parsedItem.id]
            if (existing == null) {
                collected[parsedItem.id] = parsedItem
            } else if (existing.images.isEmpty() && parsedItem.images.isNotEmpty()) {
                collected[parsedItem.id] = existing.copy(images = parsedItem.images)
            }
        }

        collected.values.toList()
    }

    // ========== User Liked Songs (SpotAPI fetchLibraryTracks + REST /v1/me/tracks) ==========

    suspend fun fetchLikedTracksWithSpdc(spdc: String, limit: Int = 100): Result<List<SpotifyTrackItem>> = runCatching {
        val cleanSpdc = SpotifyClient.cleanSpdcValue(spdc)
        val collected = LinkedHashMap<String, SpotifyTrackItem>()

        // 1. SpotAPI Pathfinder fetchLibraryTracks
        var offset = 0
        while (collected.size < limit) {
            val pageData = executePathfinder(
                spdc = cleanSpdc,
                operationName = "fetchLibraryTracks",
                variables = buildJsonObject {
                    put("offset", offset)
                    put("limit", minOf(100, limit - collected.size))
                },
                allowAnonymous = false,
            ) ?: break

            val tracksPage = pageData.obj("me")?.obj("library")?.obj("tracks") ?: break
            val items = tracksPage.arr("items") ?: break
            if (items.isEmpty()) break

            for (el in items) {
                val trackWrapper = (el as? JsonObject)?.obj("track") ?: continue
                val data = trackWrapper.obj("data") ?: continue
                val uri = trackWrapper.str("_uri") ?: trackWrapper.str("uri") ?: data.str("uri")
                val parsed = parsePathfinderTrack(data, uri) ?: continue
                collected.putIfAbsentCompat(parsed.id.ifBlank { parsed.name }, parsed)
            }
            val total = tracksPage.int("totalCount") ?: 0
            if (items.size < 50 || (total > 0 && offset + items.size >= total)) break
            offset += items.size
        }

        // 2. Fallback: REST /v1/me/tracks with 401 refresh
        if (collected.isEmpty()) {
            var token = getValidAccessToken(cleanSpdc)
            if (!token.isNullOrBlank()) {
                var restOffset = 0
                while (collected.size < limit) {
                    var resp = runCatching {
                        spotifyClient.getSpotifySavedTracks(token!!, limit = minOf(50, limit - collected.size), offset = restOffset)
                    }.getOrNull() ?: break
                    if (resp.status.value == 401) {
                        token = getValidAccessToken(cleanSpdc, forceRefresh = true) ?: break
                        resp = runCatching {
                            spotifyClient.getSpotifySavedTracks(token, limit = minOf(50, limit - collected.size), offset = restOffset)
                        }.getOrNull() ?: break
                    }
                    if (resp.status.value !in 200..299) break
                    val page = runCatching { resp.body<SpotifySavedTracksResponse>() }.getOrNull() ?: break
                    val pageTracks = page.items.mapNotNull { it?.track }.filter { it.name.isNotBlank() }
                    if (pageTracks.isEmpty()) break
                    pageTracks.forEach { t -> collected.putIfAbsentCompat(t.id.ifBlank { t.name }, t) }
                    if (page.items.size < 50) break
                    restOffset += 50
                }
            }
        }

        collected.values.take(limit)
    }

    // ========== User Listening History (SpotAPI userTopContent/recents + REST fallbacks) ==========

    suspend fun fetchRecentlyPlayedWithSpdc(spdc: String, limit: Int = 20): Result<List<SpotifyRecentlyPlayedItem>> = runCatching {
        val cleanSpdc = spdc.removePrefix("sp_dc=").trim()
        val token = getValidAccessToken(cleanSpdc)

        if (!token.isNullOrBlank()) {
            val recentItems = runCatching {
                spotifyClient.getSpotifyRecentlyPlayed(token, limit).body<SpotifyRecentlyPlayedResponse>().items.filterNotNull()
            }.getOrDefault(emptyList())
            if (recentItems.isNotEmpty()) return@runCatching recentItems

            val topTracks = runCatching {
                spotifyClient.getSpotifyTopTracks(token, limit).body<SpotifyTopTracksResponse>().items.filterNotNull()
            }.getOrDefault(emptyList())
            if (topTracks.isNotEmpty()) {
                return@runCatching topTracks.map { SpotifyRecentlyPlayedItem(track = it, playedAt = null) }
            }
        }

        // SpotAPI Pathfinder userTopContent (SHORT_TERM top tracks)
        val topData = executePathfinder(
            spdc = cleanSpdc,
            operationName = "userTopContent",
            variables = buildJsonObject {
                put("includeTopArtists", false)
                put("includeTopTracks", true)
                putJsonObject("topArtistsInput") {
                    put("offset", 0)
                    put("limit", 10)
                    put("sortBy", "AFFINITY")
                    put("timeRange", "SHORT_TERM")
                }
                putJsonObject("topTracksInput") {
                    put("offset", 0)
                    put("limit", limit)
                    put("sortBy", "AFFINITY")
                    put("timeRange", "SHORT_TERM")
                }
            },
            allowAnonymous = false,
        )
        val pathfinderTop = topData?.obj("me")?.obj("profile")?.obj("topTracks")?.arr("items")
            ?.mapNotNull { el ->
                val data = (el as? JsonObject)?.obj("data") ?: return@mapNotNull null
                parsePathfinderTrack(data, data.str("uri"))
            }.orEmpty()
        if (pathfinderTop.isNotEmpty()) {
            return@runCatching pathfinderTop.map { SpotifyRecentlyPlayedItem(track = it, playedAt = null) }
        }

        // SpotAPI Pathfinder recents + library saved tracks fallback
        val liked = fetchLikedTracksWithSpdc(cleanSpdc, limit = limit).getOrDefault(emptyList())
        if (liked.isNotEmpty()) {
            return@runCatching liked.map { SpotifyRecentlyPlayedItem(track = it, playedAt = null) }
        }

        val recentsData = executePathfinder(
            spdc = cleanSpdc,
            operationName = "recents",
            variables = buildJsonObject {
                putJsonArray("uris") { add(JsonPrimitive("spotify:list:recents:page")) }
                put("limit", limit)
                put("offset", 0)
            },
            allowAnonymous = false,
        )
        val recentsTracks = recentsData?.arr("lists")?.firstOrNull()?.let { it as? JsonObject }
            ?.obj("items")?.arr("items")
            ?.mapNotNull { el ->
                val entity = (el as? JsonObject)?.obj("entity")?.obj("data") ?: return@mapNotNull null
                val uri = entity.str("uri") ?: return@mapNotNull null
                if (!uri.startsWith("spotify:track:")) return@mapNotNull null
                val identity = entity.obj("identityTrait")
                val name = identity?.str("name")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val artists = identity.obj("contributors")?.arr("items")?.mapNotNull { c ->
                    (c as? JsonObject)?.str("name")?.let { SpotifyArtistItem(name = it) }
                }.orEmpty()
                val coverUrl = parseCoverSources(
                    entity.obj("visualIdentityTrait")?.obj("squareCoverImage")
                        ?.obj("image")?.obj("data")?.arr("sources"),
                ).lastOrNull()?.url
                SpotifyTrackItem(
                    id = uri.removePrefix("spotify:track:"),
                    name = name,
                    artists = artists,
                    album = coverUrl?.let { SpotifyAlbumItem(images = listOf(SpotifyImage(url = it, width = 640, height = 640))) },
                )
            }.orEmpty()
        recentsTracks.map { SpotifyRecentlyPlayedItem(track = it, playedAt = null) }
    }

    // ========== Live Top & Trending Artists (REST + SpotAPI Pathfinder) ==========

    suspend fun fetchTopArtistsWithSpdc(spdc: String, limit: Int = 20): Result<List<SpotifyArtistProfileItem>> = runCatching {
        val cleanSpdc = spdc.removePrefix("sp_dc=").trim()
        val collected = LinkedHashMap<String, SpotifyArtistProfileItem>()

        fun addArtist(item: SpotifyArtistProfileItem) {
            if (item.name.isBlank()) return
            val key = item.name.trim().lowercase()
            val existing = collected[key]
            if (existing == null || (existing.images.isEmpty() && item.images.isNotEmpty())) {
                collected[key] = item
            }
        }

        // 1. If authenticated, fetch personal top artists & followed artists concurrently
        if (cleanSpdc.isNotBlank()) {
            val token = getValidAccessToken(cleanSpdc)
            coroutineScope {
                val topDeferred = async {
                    if (token.isNullOrBlank()) emptyList() else runCatching {
                        spotifyClient.getSpotifyTopArtists(token, limit = limit)
                            .body<SpotifyTopArtistsResponse>().items.filterNotNull()
                    }.getOrDefault(emptyList())
                }
                val followedDeferred = async {
                    if (token.isNullOrBlank()) emptyList() else runCatching {
                        spotifyClient.getSpotifyFollowedArtists(token, limit = limit)
                            .body<SpotifyFollowedArtistsResponse>().artists?.items?.filterNotNull().orEmpty()
                    }.getOrDefault(emptyList())
                }
                val pathfinderDeferred = async {
                    val topData = executePathfinder(
                        spdc = cleanSpdc,
                        operationName = "userTopContent",
                        variables = buildJsonObject {
                            put("includeTopArtists", true)
                            put("includeTopTracks", false)
                            putJsonObject("topArtistsInput") {
                                put("offset", 0)
                                put("limit", limit)
                                put("sortBy", "AFFINITY")
                                put("timeRange", "SHORT_TERM")
                            }
                            putJsonObject("topTracksInput") {
                                put("offset", 0)
                                put("limit", 1)
                                put("sortBy", "AFFINITY")
                                put("timeRange", "SHORT_TERM")
                            }
                        },
                        allowAnonymous = false,
                    )
                    val items = topData?.obj("me")?.obj("profile")?.obj("topArtists")?.arr("items").orEmpty()
                    items.mapNotNull { el ->
                        val data = (el as? JsonObject)?.obj("data") ?: (el as? JsonObject) ?: return@mapNotNull null
                        parsePathfinderArtistProfile(data)
                    }
                }
                topDeferred.await().forEach(::addArtist)
                pathfinderDeferred.await().forEach(::addArtist)
                followedDeferred.await().forEach(::addArtist)
            }
        }

        // 2. Top up with live Spotify chart / popular artist searches via public Pathfinder (works with or without sp_dc)
        if (collected.size < limit) {
            val queries = listOf("Top Artists", "Global Top Artists", "Popular Singers")
            val discovered = coroutineScope {
                queries.map { q ->
                    async {
                        val data = executePathfinder(
                            spdc = cleanSpdc,
                            operationName = "searchDesktop",
                            variables = searchDesktopVariables(query = q, limit = limit),
                            allowAnonymous = true,
                        ) ?: return@async emptyList()
                        val searchRoot = data.obj("searchV2") ?: data.obj("search") ?: return@async emptyList()
                        val rawArtists = buildList {
                            searchRoot.obj("artistsV2")?.arr("items")?.let { addAll(it) }
                            searchRoot.obj("artists")?.arr("items")?.let { addAll(it) }
                            searchRoot.obj("topResultsV2")?.arr("itemsV2")?.let { addAll(it) }
                        }
                        rawArtists.mapNotNull { el ->
                            val wrapper = el as? JsonObject ?: return@mapNotNull null
                            val itemNode = wrapper.obj("item")?.obj("data") ?: wrapper.obj("data") ?: wrapper
                            val uri = itemNode.str("uri") ?: wrapper.str("uri") ?: ""
                            if (uri.isNotBlank() && !uri.startsWith("spotify:artist:")) return@mapNotNull null
                            parsePathfinderArtistProfile(itemNode, uri)
                        }
                    }
                }.awaitAll().flatten()
            }
            discovered.forEach(::addArtist)
        }

        // 3. REST /v1/search?type=artist fallback if needed and token exists
        if (collected.size < limit && cleanSpdc.isNotBlank()) {
            val token = getOrCreateSession(cleanSpdc, allowAnonymousFallback = true)?.accessToken
            if (!token.isNullOrBlank()) {
                val restArtists = runCatching {
                    spotifyClient.searchSpotifyArtistsApi(token, "Top Artists Global", limit)
                        .body<SpotifyArtistsSearchResponse>().artists?.items?.filterNotNull().orEmpty()
                }.getOrDefault(emptyList())
                restArtists.forEach(::addArtist)
            }
        }

        collected.values.take(limit)
    }

    private fun parsePathfinderArtistProfile(data: JsonObject, fallbackUri: String? = null): SpotifyArtistProfileItem? {
        val uri = data.str("uri") ?: fallbackUri ?: ""
        val id = data.str("id")?.takeIf { it.isNotBlank() }
            ?: uri.substringAfterLast(":").takeIf { it.isNotBlank() }
            ?: ""
        val name = data.obj("profile")?.str("name")?.takeIf { it.isNotBlank() }
            ?: data.str("name")?.takeIf { it.isNotBlank() }
            ?: return null
        val avatarSources =
            data.obj("visuals")?.obj("avatarImage")?.arr("sources")
                ?: data.obj("avatar")?.arr("sources")
                ?: data.obj("images")?.arr("items")?.firstOrNull()?.let { (it as? JsonObject)?.arr("sources") }
        val images = parseCoverSources(avatarSources)
        val followersCount = data.obj("stats")?.int("followers")
            ?: data.obj("followers")?.int("total")
            ?: 0
        return SpotifyArtistProfileItem(
            id = id,
            name = name,
            images = images,
            followers = if (followersCount > 0) SpotifyFollowersRef(total = followersCount) else null,
        )
    }

    // ========== User Profile ==========

    suspend fun fetchUserProfileWithSpdc(spdc: String): Result<SpotifyUserProfileResponse> = runCatching {
        val cleanSpdc = spdc.removePrefix("sp_dc=").trim()
        val token = getValidAccessToken(cleanSpdc)
        val restProfile = token?.let { runCatching { getUserProfile(it).getOrNull() }.getOrNull() }
        if (restProfile != null && (!restProfile.displayName.isNullOrBlank() || restProfile.id.isNotBlank())) {
            return@runCatching restProfile
        }

        // SpotAPI Pathfinder profileAttributes fallback
        val profileData = executePathfinder(
            spdc = cleanSpdc,
            operationName = "profileAttributes",
            variables = buildJsonObject {},
            allowAnonymous = false,
        )?.obj("me")?.obj("profile")
            ?: throw Exception("Failed to fetch Spotify profile")

        val avatars = profileData.obj("avatar")?.arr("sources")?.mapNotNull { el ->
            val src = el as? JsonObject ?: return@mapNotNull null
            val u = src.str("url") ?: return@mapNotNull null
            SpotifyImage(url = u, width = src.int("width"), height = src.int("height"))
        }.orEmpty()

        SpotifyUserProfileResponse(
            id = profileData.str("username").orEmpty(),
            displayName = profileData.str("name") ?: profileData.str("username"),
            images = avatars,
        )
    }

    // ========== Featured / Trending Playlists (SpotAPI Pathfinder + Charts + REST fallback) ==========

    suspend fun fetchFeaturedPlaylistsWithSpdc(spdc: String, limit: Int = 20): Result<List<SpotifyPlaylistItem>> = runCatching {
        val cleanSpdc = spdc.removePrefix("sp_dc=").trim()
        val collected = LinkedHashMap<String, SpotifyPlaylistItem>()

        // Run searchDesktop viral/chart queries and editorial chart metadata concurrently
        val chartIds = listOf(
            "37i9dQZEVXbLZ52XmnySJg", // Top 50 - India
            "37i9dQZF1DX0XUfTFmNBRM", // Hot Hits Hindi
            "37i9dQZF1DX1i3bwztH5iU", // Hot Hits Tamil
            "37i9dQZF1DX44t7uC33F1s", // Hot Hits Telugu
            "37i9dQZF1DX5cZuAHLNjGz", // Hot Hits Punjabi
            "37i9dQZF1DXdFesNN9TzXT", // Hot Hits Malayalam
            "37i9dQZEVXbMDoHDwVN2tF", // Top 50 - Global
            "37i9dQZEVXbNG2KDcFcKOF", // Top Songs - Global
            "37i9dQZEVXbLiRSasKsNU9", // Viral 50 - Global
            "37i9dQZF1DXcBWIGoYBM5M", // Today's Top Hits
        )

        val (searchResults, chartResults) = coroutineScope {
            val searchDeferred = listOf("Top 50 Viral Hits", "Trending Hits Charts", "Hot Hits").map { query ->
                async {
                    val data = executePathfinder(
                        spdc = cleanSpdc,
                        operationName = "searchDesktop",
                        variables = searchDesktopVariables(query = query, limit = limit),
                        allowAnonymous = true,
                    ) ?: return@async emptyList()
                    val searchRoot = data.obj("searchV2") ?: data.obj("search") ?: return@async emptyList()
                    val items = searchRoot.obj("playlists")?.arr("items") ?: return@async emptyList()
                    items.mapNotNull { el ->
                        val pData = (el as? JsonObject)?.obj("data") ?: return@mapNotNull null
                        val uri = pData.str("uri") ?: return@mapNotNull null
                        if (!uri.startsWith("spotify:playlist:")) return@mapNotNull null
                        val plId = uri.removePrefix("spotify:playlist:")
                        val name = pData.str("name")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        parsePathfinderPlaylistSummary(plId, name, pData)
                    }
                }
            }
            val chartDeferred = chartIds.map { chartId ->
                async {
                    val meta = executePathfinder(
                        spdc = cleanSpdc,
                        operationName = "fetchPlaylistMetadata",
                        variables = buildJsonObject {
                            put("uri", "spotify:playlist:$chartId")
                            put("enableWatchFeedEntrypoint", false)
                        },
                        allowAnonymous = true,
                    )?.obj("playlistV2")
                    if (meta != null) {
                        val name = meta.str("name")?.takeIf { it.isNotBlank() } ?: return@async null
                        return@async parsePathfinderPlaylistSummary(chartId, name, meta)
                    }
                    val detail = fetchPathfinderPlaylist(cleanSpdc, chartId, trackLimit = 1)
                    if (detail != null && detail.name.isNotBlank()) {
                        SpotifyPlaylistItem(
                            id = chartId,
                            name = detail.name,
                            description = detail.description,
                            images = detail.images,
                            tracks = SpotifyTracksRef(total = detail.tracks.total),
                            owner = detail.owner,
                        )
                    } else null
                }
            }
            searchDeferred.awaitAll().flatten() to chartDeferred.awaitAll().filterNotNull()
        }

        searchResults.forEach { pl -> collected.putIfAbsentCompat(pl.id, pl) }
        chartResults.forEach { pl -> collected.putIfAbsentCompat(pl.id, pl) }

        // 3. REST fallbacks if token permits
        val token = getValidAccessToken(cleanSpdc)
        if (collected.isEmpty() && !token.isNullOrBlank()) {
            for (query in listOf("Top 50 Viral Hits", "Trending Songs Charts")) {
                if (collected.size >= limit) break
                runCatching {
                    val searchRes = spotifyClient.searchSpotifyPlaylists(token, query, limit).body<SpotifyFeaturedPlaylistsResponse>()
                    searchRes.playlists.items.filterNotNull().forEach { item ->
                        if (item.id.isNotBlank() && item.name.isNotBlank()) {
                            collected.putIfAbsentCompat(item.id, item)
                        }
                    }
                }
            }
        }

        if (collected.isEmpty() && !token.isNullOrBlank()) {
            runCatching {
                val legacy = spotifyClient.getSpotifyFeaturedPlaylists(token, limit).body<SpotifyFeaturedPlaylistsResponse>()
                legacy.playlists.items.filterNotNull().forEach { item ->
                    if (item.id.isNotBlank()) collected.putIfAbsentCompat(item.id, item)
                }
            }
        }

        collected.values.take(limit)
    }

    /**
     * Searches Spotify playlists across one or many curated (tag, query) pairs using Pathfinder
     * (`allowAnonymous = true`) with REST search fallback when permitted.
     */
    suspend fun fetchPlaylistsByQueriesWithSpdc(
        spdc: String,
        queries: List<Pair<String, String>>,
        perQueryLimit: Int = 4,
    ): Result<List<SpotifyPlaylistItem>> = runCatching {
        val cleanSpdc = spdc.removePrefix("sp_dc=").trim()
        val collected = LinkedHashMap<String, SpotifyPlaylistItem>()

        for (batch in queries.chunked(5)) {
            val batchResults = coroutineScope {
                batch.map { (tag, query) ->
                    async {
                        val data = executePathfinder(
                            spdc = cleanSpdc,
                            operationName = "searchDesktop",
                            variables = searchDesktopVariables(query = query, limit = perQueryLimit),
                            allowAnonymous = true,
                        )
                        val searchRoot = data?.obj("searchV2") ?: data?.obj("search")
                        val pfItems = searchRoot?.obj("playlists")?.arr("items").orEmpty().mapNotNull { el ->
                            val pData = (el as? JsonObject)?.obj("data") ?: return@mapNotNull null
                            val uri = pData.str("uri") ?: return@mapNotNull null
                            if (!uri.startsWith("spotify:playlist:")) return@mapNotNull null
                            val plId = uri.removePrefix("spotify:playlist:")
                            val name = pData.str("name")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                            parsePathfinderPlaylistSummary(plId, name, pData).let { summary ->
                                summary.copy(
                                    description = summary.description?.takeIf { it.isNotBlank() } ?: tag,
                                    owner = summary.owner?.takeIf { !it.displayName.isNullOrBlank() }
                                        ?: SpotifyOwner(displayName = tag),
                                )
                            }
                        }
                        if (pfItems.isNotEmpty()) {
                            return@async pfItems.take(perQueryLimit)
                        }
                        val token = getValidAccessToken(cleanSpdc)
                        if (!token.isNullOrBlank()) {
                            runCatching {
                                spotifyClient.searchSpotifyPlaylists(token, query, perQueryLimit)
                                    .body<SpotifyFeaturedPlaylistsResponse>()
                                    .playlists.items
                                    .filterNotNull()
                                    .filter { it.id.isNotBlank() && it.name.isNotBlank() }
                                    .map { item ->
                                        item.copy(
                                            description = item.description?.takeIf { it.isNotBlank() } ?: tag,
                                            owner = item.owner?.takeIf { !it.displayName.isNullOrBlank() }
                                                ?: SpotifyOwner(displayName = tag),
                                        )
                                    }
                            }.getOrDefault(emptyList())
                        } else {
                            emptyList()
                        }
                    }
                }.awaitAll()
            }
            batchResults.flatten().forEach { pl ->
                collected.putIfAbsentCompat(pl.id, pl)
            }
        }
        collected.values.toList()
    }

    // ========== Trending Songs (SpotAPI Pathfinder Charts & Search + REST fallback) ==========

    suspend fun fetchTrendingTracksWithSpdc(spdc: String, limit: Int = 20): Result<List<SpotifyTrackItem>> = runCatching {
        val cleanSpdc = spdc.removePrefix("sp_dc=").trim()
        val tracks = LinkedHashMap<String, SpotifyTrackItem>()

        // 1. Fetch primary regional & global charts concurrently
        val primaryCharts = coroutineScope {
            listOf(
                "37i9dQZEVXbLZ52XmnySJg", // Top 50 - India
                "37i9dQZEVXbMDoHDwVN2tF", // Top 50 - Global
            ).map { chartId ->
                async {
                    fetchPathfinderPlaylist(cleanSpdc, chartId, trackLimit = limit)
                        ?.tracks?.items?.mapNotNull { it?.track }?.filter { it.name.isNotBlank() }.orEmpty()
                }
            }.awaitAll()
        }
        primaryCharts.forEach { list ->
            list.forEach { t -> tracks.putIfAbsentCompat(t.id.ifBlank { t.name }, t) }
        }

        if (tracks.size < limit) {
            for (chartId in listOf("37i9dQZEVXbNG2KDcFcKOF", "37i9dQZF1DXcBWIGoYBM5M")) {
                val detail = fetchPathfinderPlaylist(cleanSpdc, chartId, trackLimit = limit)
                val list = detail?.tracks?.items?.mapNotNull { it?.track }?.filter { it.name.isNotBlank() }.orEmpty()
                list.forEach { t -> tracks.putIfAbsentCompat(t.id.ifBlank { t.name }, t) }
                if (tracks.size >= limit) break
            }
        }

        // 2. SpotAPI Pathfinder searchDesktop for trending hits
        if (tracks.isEmpty()) {
            val searchData = executePathfinder(
                spdc = cleanSpdc,
                operationName = "searchDesktop",
                variables = searchDesktopVariables(query = "Top 50 Trending Hits", limit = limit),
                allowAnonymous = true,
            )
            val trackItems = (searchData?.obj("searchV2") ?: searchData?.obj("search"))
                ?.obj("tracksV2")?.arr("items")
            trackItems?.forEach { el ->
                val tData = (el as? JsonObject)?.obj("item")?.obj("data") ?: return@forEach
                val parsed = parsePathfinderTrack(tData, tData.str("uri")) ?: return@forEach
                tracks.putIfAbsentCompat(parsed.id.ifBlank { parsed.name }, parsed)
            }
        }

        // 3. REST /v1 fallback
        val token = getValidAccessToken(cleanSpdc)
        if (tracks.isEmpty() && !token.isNullOrBlank()) {
            for (chartId in listOf("37i9dQZEVXbLZ52XmnySJg", "37i9dQZEVXbMDoHDwVN2tF", "37i9dQZF1DXcBWIGoYBM5M")) {
                val res = runCatching {
                    spotifyClient.getSpotifyPlaylistById(token, chartId).body<SpotifyPlaylistDetailResponse>()
                }.getOrNull()
                val list = res?.tracks?.items?.mapNotNull { it?.track }?.filter { it.name.isNotBlank() }.orEmpty()
                if (list.isNotEmpty()) {
                    list.forEach { t -> tracks.putIfAbsentCompat(t.id.ifBlank { t.name }, t) }
                    break
                }
            }
            if (tracks.isEmpty()) {
                val searched = runCatching {
                    spotifyClient.searchSpotifyTracksApi(token, "Trending Hits Top 50", limit).body<SpotifyTracksSearchResponse>()
                }.getOrNull()
                searched?.tracks?.items?.filterNotNull()?.filter { it.name.isNotBlank() }?.forEach { t ->
                    tracks.putIfAbsentCompat(t.id.ifBlank { t.name }, t)
                }
            }
        }

        tracks.values.take(limit)
    }

    // ========== Full Playlist Detail (SpotAPI Pathfinder + REST /v1 fallback) ==========

    suspend fun fetchPlaylistByIdWithSpdc(
        spdc: String,
        playlistId: String,
        trackLimit: Int = 100,
    ): Result<SpotifyPlaylistDetailResponse> = runCatching {
        val cleanSpdc = SpotifyClient.cleanSpdcValue(spdc)
        val cleanId = playlistId
            .substringAfter("playlist/")
            .substringAfterLast("playlist:")
            .removePrefix("spotify:")
            .substringBefore("?")
            .substringBefore("/")
            .substringAfterLast(":")
            .trim()

        // 1. Prefer SpotAPI Pathfinder fetchPlaylist / fetchPlaylistContents (works on private playlists with sp_dc AND editorial charts 37i9dQ...)
        val pfDetail = fetchPathfinderPlaylist(cleanSpdc, cleanId, trackLimit = trackLimit)
        if (pfDetail != null && pfDetail.tracks.items.isNotEmpty()) {
            return@runCatching pfDetail
        }

        // 2. Fallback to REST /v1/playlists/{id}
        var token = getOrCreateSession(cleanSpdc, allowAnonymousFallback = true)?.accessToken
            ?: return@runCatching (pfDetail ?: throw Exception("Failed to obtain Spotify access token"))
        var restResp = runCatching { spotifyClient.getSpotifyPlaylistById(token, cleanId) }.getOrNull()
        if (restResp?.status?.value == 401 && cleanSpdc.isNotBlank()) {
            token = getOrCreateSession(cleanSpdc, forceRefresh = true, allowAnonymousFallback = true)?.accessToken ?: token
            restResp = runCatching { spotifyClient.getSpotifyPlaylistById(token, cleanId) }.getOrNull()
        }
        val restDetail =
            restResp?.takeIf { it.status.value in 200..299 }?.let {
                runCatching { it.body<SpotifyPlaylistDetailResponse>() }.getOrNull()
            }
        if (restDetail != null && (restDetail.tracks.items.isNotEmpty() || pfDetail == null)) {
            return@runCatching restDetail
        }
        if (pfDetail != null && pfDetail.tracks.items.isNotEmpty()) {
            return@runCatching pfDetail
        }

        // 3. Fallback: Spotify public embed __NEXT_DATA__ HTML works reliably without OAuth scopes
        val embedDetail = runCatching { fetchEmbedPlaylist(cleanId) }.getOrNull()
        if (embedDetail != null && embedDetail.tracks.items.isNotEmpty()) {
            return@runCatching embedDetail
        }

        pfDetail ?: restDetail ?: throw Exception("Playlist response empty (HTTP ${restResp?.status?.value ?: -1})")
    }

    private suspend fun fetchEmbedPlaylist(playlistId: String): SpotifyPlaylistDetailResponse? {
        val html = spotifyClient.getPublicText("https://open.spotify.com/embed/playlist/$playlistId")
        val nextDataMatch =
            Regex("""<script id="__NEXT_DATA__"[^>]*>([\s\S]*?)</script>""")
                .find(html)
                ?.groupValues
                ?.getOrNull(1)
                ?: return null
        val root = json.parseToJsonElement(nextDataMatch).jsonObject
        val entity =
            root["props"]?.let { it as? JsonObject }
                ?.get("pageProps")?.let { it as? JsonObject }
                ?.get("state")?.let { it as? JsonObject }
                ?.get("data")?.let { it as? JsonObject }
                ?.get("entity")?.let { it as? JsonObject }
                ?: return null

        val name = entity.str("name")?.takeIf { it.isNotBlank() } ?: entity.str("title") ?: "Spotify Playlist"
        val subtitle = entity.str("subtitle")
        val coverUrl =
            entity.obj("visualIdentity")?.arr("image")?.firstOrNull()?.let { (it as? JsonObject)?.str("url") }
                ?: entity.obj("coverArt")?.arr("sources")?.lastOrNull()?.let { (it as? JsonObject)?.str("url") }
        val images =
            coverUrl?.let { listOf(SpotifyImage(url = upgradeSpotifyCdnUrl(it), width = 640, height = 640)) }.orEmpty()

        val rawTracks = entity.arr("trackList").orEmpty()
        val entries =
            rawTracks.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val title = obj.str("title")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val uri = obj.str("uri") ?: ""
                val trackId = uri.substringAfterLast(":").takeIf { it.isNotBlank() } ?: ""
                val artistStr = obj.str("subtitle").orEmpty()
                val artists =
                    artistStr
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .map { SpotifyArtistItem(name = it) }
                val durationMs = obj.long("duration") ?: 0L
                SpotifyPlaylistTrackEntry(
                    track =
                        SpotifyTrackItem(
                            id = trackId,
                            name = title,
                            durationMs = durationMs,
                            artists = artists,
                            album = images.takeIf { it.isNotEmpty() }?.let { SpotifyAlbumItem(images = it) },
                        ),
                )
            }
        return SpotifyPlaylistDetailResponse(
            id = playlistId,
            name = name,
            description = subtitle,
            images = images,
            owner = SpotifyOwner(displayName = subtitle ?: "Spotify"),
            tracks = SpotifyPlaylistTracksPage(items = entries, total = entries.size),
        )
    }

    suspend fun fetchAlbumByIdWithSpdc(
        spdc: String,
        albumId: String,
    ): Result<SpotifyPlaylistDetailResponse> = runCatching {
        val cleanSpdc = SpotifyClient.cleanSpdcValue(spdc)
        val cleanId = albumId
            .substringAfter("album/")
            .substringAfterLast("album:")
            .removePrefix("spotify:")
            .substringBefore("?")
            .substringBefore("/")
            .substringAfterLast(":")
            .trim()
        val albumUri = "spotify:album:$cleanId"
        val allowAnon = cleanSpdc.isBlank()
        val pfData = executePathfinder(
            spdc = cleanSpdc,
            operationName = "getAlbum",
            variables = buildJsonObject {
                put("uri", albumUri)
                put("locale", "")
                put("offset", 0)
                put("limit", 100)
            },
            allowAnonymous = allowAnon,
        ) ?: if (!allowAnon) {
            executePathfinder(
                spdc = "",
                operationName = "getAlbum",
                variables = buildJsonObject {
                    put("uri", albumUri)
                    put("locale", "")
                    put("offset", 0)
                    put("limit", 100)
                },
                allowAnonymous = true,
            )
        } else {
            null
        }
        val albumUnion = pfData?.obj("albumUnion") ?: throw Exception("Album metadata unavailable")
        val name = albumUnion.str("name").orEmpty()
        val coverArtSources = albumUnion.obj("coverArt")?.arr("sources")
        val images = parseCoverSources(coverArtSources)
        val firstArtist = albumUnion.obj("artists")?.arr("items")?.firstOrNull() as? JsonObject
        val owner = SpotifyOwner(
            displayName = firstArtist?.obj("profile")?.str("name") ?: firstArtist?.str("name") ?: "Spotify",
            id = firstArtist?.str("id") ?: firstArtist?.str("uri")?.substringAfterLast(":"),
        )
        val trackItems =
            (albumUnion.obj("tracksV2") ?: albumUnion.obj("tracks"))
                ?.arr("items")
                .orEmpty()
        val entries = trackItems.mapNotNull { el ->
            val tData = (el as? JsonObject)?.obj("track") ?: (el as? JsonObject) ?: return@mapNotNull null
            val track = parsePathfinderTrack(tData, tData.str("uri")) ?: return@mapNotNull null
            SpotifyPlaylistTrackEntry(
                track = track.copy(
                    album = track.album ?: SpotifyAlbumItem(id = cleanId, name = name, images = images),
                ),
            )
        }
        SpotifyPlaylistDetailResponse(
            id = cleanId,
            name = name,
            description = albumUnion.str("label"),
            images = images,
            owner = owner,
            tracks = SpotifyPlaylistTracksPage(
                items = entries,
                total = entries.size,
            ),
        )
    }

    private suspend fun fetchPathfinderPlaylist(
        cleanSpdc: String,
        playlistId: String,
        trackLimit: Int = 100,
    ): SpotifyPlaylistDetailResponse? {
        val playlistUri = "spotify:playlist:$playlistId"
        val allowAnon = cleanSpdc.isBlank()

        // Prefer authenticated session when sp_dc is set; fall back to anonymous if needed.
        val fullData = executePathfinder(
            spdc = cleanSpdc,
            operationName = "fetchPlaylist",
            variables = buildJsonObject {
                put("uri", playlistUri)
                put("offset", 0)
                put("limit", minOf(100, trackLimit))
                put("enableWatchFeedEntrypoint", false)
            },
            allowAnonymous = allowAnon,
        ) ?: if (!allowAnon) {
            executePathfinder(
                spdc = "",
                operationName = "fetchPlaylist",
                variables = buildJsonObject {
                    put("uri", playlistUri)
                    put("offset", 0)
                    put("limit", minOf(100, trackLimit))
                    put("enableWatchFeedEntrypoint", false)
                },
                allowAnonymous = true,
            )
        } else {
            null
        }
        val playlistV2 = fullData?.obj("playlistV2")

        val metaNode = playlistV2 ?: executePathfinder(
            spdc = cleanSpdc,
            operationName = "fetchPlaylistMetadata",
            variables = buildJsonObject {
                put("uri", playlistUri)
                put("enableWatchFeedEntrypoint", false)
            },
            allowAnonymous = allowAnon,
        )?.obj("playlistV2") ?: if (!allowAnon) {
            executePathfinder(
                spdc = "",
                operationName = "fetchPlaylistMetadata",
                variables = buildJsonObject {
                    put("uri", playlistUri)
                    put("enableWatchFeedEntrypoint", false)
                },
                allowAnonymous = true,
            )?.obj("playlistV2")
        } else {
            null
        } ?: return null

        val name = metaNode.str("name") ?: ""
        val description = metaNode.str("description")
        val images = parsePathfinderImages(metaNode.obj("images"))
        val ownerData = metaNode.obj("ownerV2")?.obj("data")
        val owner = SpotifyOwner(
            displayName = ownerData?.str("name") ?: ownerData?.str("username"),
            id = ownerData?.str("username") ?: ownerData?.str("uri")?.substringAfterLast(":"),
        )

        val entries = mutableListOf<SpotifyPlaylistTrackEntry>()
        var totalCount = metaNode.obj("content")?.int("totalCount") ?: 0

        val initialItems = metaNode.obj("content")?.arr("items")
        if (!initialItems.isNullOrEmpty()) {
            entries.addAll(parsePathfinderPlaylistEntries(initialItems))
        }

        // Paginate further tracks using fetchPlaylistContents if initial page lacked items or stopped before trackLimit
        var offset = entries.size
        while (offset < trackLimit && (totalCount == 0 || offset < minOf(totalCount, trackLimit))) {
            if (initialItems != null && initialItems.isEmpty()) break
            val contentData = executePathfinder(
                spdc = cleanSpdc,
                operationName = "fetchPlaylistContents",
                variables = buildJsonObject {
                    put("uri", playlistUri)
                    put("offset", offset)
                    put("limit", minOf(100, trackLimit - offset))
                    put("enableWatchFeedEntrypoint", false)
                    put("includeEpisodeContentRatingsV2", true)
                },
                allowAnonymous = true,
            )?.obj("playlistV2")?.obj("content") ?: break

            totalCount = contentData.int("totalCount") ?: totalCount
            val pageItems = contentData.arr("items") ?: break
            if (pageItems.isEmpty()) break
            entries.addAll(parsePathfinderPlaylistEntries(pageItems))
            offset += pageItems.size
            if (pageItems.size < 50) break
        }

        return SpotifyPlaylistDetailResponse(
            id = playlistId,
            name = name,
            description = description,
            images = images,
            owner = owner,
            tracks = SpotifyPlaylistTracksPage(
                items = entries,
                total = maxOf(totalCount, entries.size),
            ),
        )
    }

    // ========== Pathfinder JSON Parsers ==========

    private fun searchDesktopVariables(query: String, limit: Int): JsonObject = buildJsonObject {
        put("searchTerm", query)
        put("offset", 0)
        put("limit", limit)
        put("numberOfTopResults", minOf(limit, 5))
        put("includeAudiobooks", false)
        put("includeArtistHasConcertsField", false)
        put("includePreReleases", false)
        put("includeLocalConcertsField", false)
        put("includeAuthors", false)
        put("includeEpisodeContentRatingsV2", false)
        put("isPrefix", null as String?)
        putJsonArray("sectionFilters") { add(JsonPrimitive("GENERIC")) }
    }

    internal fun parsePathfinderPlaylistSummary(id: String, name: String, data: JsonObject): SpotifyPlaylistItem {
        val images = parsePathfinderImages(data.obj("images"))
        val ownerData = data.obj("ownerV2")?.obj("data")
        val owner = SpotifyOwner(
            displayName = ownerData?.str("name") ?: ownerData?.str("username") ?: "Spotify",
            id = ownerData?.str("username") ?: ownerData?.str("uri")?.substringAfterLast(":"),
        )
        val total = data.obj("content")?.int("totalCount") ?: 0
        return SpotifyPlaylistItem(
            id = id,
            name = name,
            description = data.str("description"),
            images = images,
            tracks = SpotifyTracksRef(total = total),
            owner = owner,
        )
    }

    internal fun parsePathfinderPlaylistEntries(items: JsonArray): List<SpotifyPlaylistTrackEntry> =
        items.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val wrapper = obj.obj("itemV2") ?: obj.obj("item")
            val data = wrapper?.obj("data") ?: return@mapNotNull null
            val uri = data.str("uri") ?: wrapper.str("_uri") ?: return@mapNotNull null
            if (!uri.startsWith("spotify:track:")) return@mapNotNull null
            val track = parsePathfinderTrack(data, uri) ?: return@mapNotNull null
            SpotifyPlaylistTrackEntry(track = track)
        }

    internal fun parsePathfinderTrack(data: JsonObject, fallbackUri: String?): SpotifyTrackItem? {
        val name = data.str("name")?.takeIf { it.isNotBlank() } ?: return null
        val uri = data.str("uri") ?: fallbackUri ?: ""
        val id = data.str("id")?.takeIf { it.isNotBlank() } ?: uri.substringAfterLast(":").takeIf { it.isNotBlank() } ?: ""

        val artistElements = buildList {
            data.obj("artists")?.arr("items")?.let { addAll(it) }
            data.obj("firstArtist")?.arr("items")?.let { addAll(it) }
            data.obj("otherArtists")?.arr("items")?.let { addAll(it) }
        }
        val seenArtistKeys = HashSet<String>()
        val artists = artistElements.mapNotNull { aEl ->
            val aObj = aEl as? JsonObject ?: return@mapNotNull null
            val aName = aObj.obj("profile")?.str("name") ?: aObj.str("name") ?: return@mapNotNull null
            val aId = aObj.str("id") ?: aObj.str("uri")?.substringAfterLast(":").orEmpty()
            val dedupeKey = aId.ifBlank { aName.lowercase() }
            if (!seenArtistKeys.add(dedupeKey)) return@mapNotNull null
            SpotifyArtistItem(id = aId, name = aName)
        }

        val albumObj = data.obj("albumOfTrack")
        val albumImages = parseCoverSources(albumObj?.obj("coverArt")?.arr("sources"))
        val album = albumObj?.let {
            SpotifyAlbumItem(
                id = it.str("id") ?: it.str("uri")?.substringAfterLast(":").orEmpty(),
                name = it.str("name").orEmpty(),
                images = albumImages,
            )
        }

        val durationMs = (data.obj("trackDuration") ?: data.obj("duration"))?.long("totalMilliseconds") ?: 0L

        return SpotifyTrackItem(
            id = id,
            name = name,
            durationMs = durationMs,
            artists = artists,
            album = album,
        )
    }

    private fun parsePathfinderImages(imagesObj: JsonObject?): List<SpotifyImage> {
        val items = imagesObj?.arr("items") ?: return emptyList()
        val result = mutableListOf<SpotifyImage>()
        for (itemEl in items) {
            val sources = (itemEl as? JsonObject)?.arr("sources") ?: continue
            result.addAll(parseCoverSources(sources))
        }
        return result
    }

    private fun upgradeSpotifyCdnUrl(url: String): String =
        url
            .replace("ab67616d00004851", "ab67616d0000b273")
            .replace("ab67616d00001e02", "ab67616d0000b273")

    private fun parseCoverSources(sources: JsonArray?): List<SpotifyImage> {
        if (sources == null) return emptyList()
        val parsed = sources.mapNotNull { s ->
            val obj = s as? JsonObject ?: return@mapNotNull null
            val rawUrl = obj.str("url")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val url = upgradeSpotifyCdnUrl(rawUrl)
            val wasUpgraded = url != rawUrl
            SpotifyImage(
                url = url,
                width = if (wasUpgraded) 640 else obj.int("width"),
                height = if (wasUpgraded) 640 else obj.int("height"),
            )
        }
        val best = parsed.maxByOrNull { (it.width ?: 0).toLong() * (it.height ?: 0).toLong() }
        return listOfNotNull(best)
    }

    private fun JsonObject.obj(key: String): JsonObject? = get(key) as? JsonObject
    private fun JsonObject.arr(key: String): JsonArray? = get(key) as? JsonArray
    private fun JsonObject.str(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.int(key: String): Int? = (get(key) as? JsonPrimitive)?.intOrNull
    private fun JsonObject.long(key: String): Long? = (get(key) as? JsonPrimitive)?.longOrNull

    private fun <K, V> MutableMap<K, V>.putIfAbsentCompat(
        key: K,
        value: V,
    ): V? {
        val prev = this[key]
        if (prev == null) this[key] = value
        return prev
    }
}
