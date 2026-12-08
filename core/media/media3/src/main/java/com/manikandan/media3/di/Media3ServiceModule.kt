package com.manikandan.media3.di

import android.app.Activity
import android.content.Context
import android.content.Context.BIND_AUTO_CREATE
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.DatabaseProvider
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.DefaultAudioTrackBufferSizeProvider
import androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.flac.FlacExtractor
import androidx.media3.extractor.mkv.MatroskaExtractor
import androidx.media3.extractor.mp4.FragmentedMp4Extractor
import androidx.media3.extractor.mp4.Mp4Extractor
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import com.manikandan.common.Config.CANVAS_CACHE
import com.manikandan.common.Config.DOWNLOAD_CACHE
import com.manikandan.common.Config.MAIN_PLAYER
import com.manikandan.common.Config.PLAYER_CACHE
import com.manikandan.common.Config.SERVICE_SCOPE
import com.manikandan.common.MERGING_DATA_TYPE
import com.manikandan.domain.extension.now
import com.manikandan.domain.extension.plusMinutes
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.mediaservice.handler.DownloadHandler
import com.manikandan.domain.mediaservice.handler.MediaPlayerHandler
import com.manikandan.domain.mediaservice.player.MediaPlayerInterface
import com.manikandan.domain.repository.CacheRepository
import com.manikandan.domain.repository.HomeRepository
import com.manikandan.domain.repository.LocalPlaylistRepository
import com.manikandan.domain.repository.PlaylistRepository
import com.manikandan.domain.repository.SearchRepository
import com.manikandan.domain.repository.SongRepository
import com.manikandan.domain.repository.StreamRepository
import com.manikandan.logger.Logger
import com.manikandan.media3.cast.CastHandoffManager
import com.manikandan.media3.cast.CastStreamResolver
import com.manikandan.media3.datasource.YouTubeChunkPlanner
import com.manikandan.media3.datasource.YouTubeChunkedHttpDataSource
import com.manikandan.media3.exoplayer.CrossfadeExoPlayerAdapter
import com.manikandan.media3.extension.isFullyCached
import com.manikandan.media3.repository.CacheRepositoryImpl
import com.manikandan.media3.service.SimpleMediaService
import com.manikandan.media3.service.callback.SimpleMediaSessionCallback
import com.manikandan.media3.service.download.DownloadUtils
import com.manikandan.media3.service.mediasourcefactory.MergingMediaSourceFactory
import com.manikandan.media3.utils.CoilBitmapLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.loadKoinModules
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.pulsemusic.cast.initCast
import org.pulsemusic.cast.wrapWithCastPlayer
import java.net.Proxy
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

/**
 * Required repository first initialization
 */
@UnstableApi
private val mediaServiceModule =
    module {
        // Service
        // CoroutineScope for service
        single<CoroutineScope>(
            createdAtStart = true,
            qualifier = named(SERVICE_SCOPE),
        ) {
            CoroutineScope(Dispatchers.Main + SupervisorJob())
        }
        // Cache
        single<DatabaseProvider>(
            createdAtStart = true,
        ) {
            provideDatabaseProvider(androidContext())
        }
        // Player Cache
        single<SimpleCache>(qualifier = named(PLAYER_CACHE), createdAtStart = true) {
            provideSimpleCache(
                context = androidContext(),
                cacheName = "exoplayer",
                cacheSize =
                    runCatching {
                        runBlocking(Dispatchers.IO) {
                            kotlinx.coroutines.withTimeoutOrNull(150L) {
                                get<DataStoreManager>().maxSongCacheSize.first()
                            }
                        }
                    }.getOrNull() ?: 512,
                databaseProvider = get<DatabaseProvider>(),
            )
        }
        // Download Cache
        single<SimpleCache>(qualifier = named(DOWNLOAD_CACHE), createdAtStart = true) {
            provideSimpleCache(
                context = androidContext(),
                cacheName = "download",
                cacheSize = -1,
                databaseProvider = get<DatabaseProvider>(),
            )
        }
        // Spotify Canvas Cache
        single<SimpleCache>(qualifier = named(CANVAS_CACHE), createdAtStart = true) {
            provideSimpleCache(
                context = androidContext(),
                cacheName = "spotifyCanvas",
                cacheSize = -1,
                databaseProvider = get<DatabaseProvider>(),
            )
        }
        // DownloadUtils
        single<DownloadHandler>(createdAtStart = true) {
            DownloadUtils(
                context = androidContext(),
                playerCache = get(named(PLAYER_CACHE)),
                downloadCache = get(named(DOWNLOAD_CACHE)),
                dataStoreManager = get(),
                databaseProvider = get(),
                streamRepository = get(),
                songRepository = get(),
            )
        }

        // AudioAttributes
        single<AudioAttributes>(createdAtStart = true) {
            provideAudioAttributes()
        }

        single<MergingMediaSourceFactory>(createdAtStart = true) {
            provideMergingMediaSource(
                androidContext(),
                get(named(DOWNLOAD_CACHE)),
                get(named(PLAYER_CACHE)),
                get(),
                get(named(SERVICE_SCOPE)),
                get(),
            )
        }

        single<DefaultRenderersFactory>(createdAtStart = true) {
            provideRendererFactory(androidContext())
        }

        // Player exposed for MediaSession + UI (video rendering via PlayerView/PlayerSurface).
        // The adapter's ForwardingPlayer (delegating to the active ExoPlayer) is wrapped with
        // Cast support in the full build; org.pulsemusic.cast no-ops back to the same instance
        // in the FOSS build, so this stays the stable session-level player either way.
        single<Player>(qualifier = named(MAIN_PLAYER)) {
            val adapter = get<MediaPlayerInterface>() as CrossfadeExoPlayerAdapter
            initCast(androidContext())
            wrapWithCastPlayer(androidContext(), adapter.forwardingPlayer)
        }

        // CoilBitmapLoader
        single<CoilBitmapLoader>(createdAtStart = true) {
            provideCoilBitmapLoader(androidContext(), get(named(SERVICE_SCOPE)))
        }

        single<MediaPlayerInterface>(createdAtStart = true) {
            val playerCache = get<SimpleCache>(named(PLAYER_CACHE))
            CrossfadeExoPlayerAdapter(
                context = androidContext(),
                coroutineScope = get(named(SERVICE_SCOPE)),
                dataStoreManager = get(),
                mediaSourceFactory = get(),
                audioAttributes = get(),
                streamRepository = get(),
                onInvalidateMediaCache = { videoId ->
                    runCatching { playerCache.removeResource(videoId) }
                    runCatching { playerCache.removeResource("${MERGING_DATA_TYPE.VIDEO}$videoId") }
                },
            )
        }

        // Local ↔ Cast receiver handoff. No-op when wrapWithCastPlayer returned the plain
        // ForwardingPlayer (FOSS build or no GMS on the device).
        single<CastHandoffManager>(createdAtStart = true) {
            CastHandoffManager(
                adapter = get<MediaPlayerInterface>() as CrossfadeExoPlayerAdapter,
                sessionPlayer = get(qualifier = named(MAIN_PLAYER)),
                resolver = CastStreamResolver(get(), get()),
                coroutineScope = get(qualifier = named(SERVICE_SCOPE)),
            ).also { it.start() }
        }

        // MediaSession Callback for main player
        single<MediaLibrarySession.Callback>(createdAtStart = true) {
            SimpleMediaSessionCallback(
                androidApplication(),
                get<CoroutineScope>(named(SERVICE_SCOPE)),
                get<MediaPlayerHandler>(),
                get<SearchRepository>(),
                get<SongRepository>(),
                get<LocalPlaylistRepository>(),
                get<PlaylistRepository>(),
                get<HomeRepository>(),
                get<StreamRepository>(),
            )
        }

        single<CacheRepository>(createdAtStart = true) {
            CacheRepositoryImpl(
                playerCache = get(named(PLAYER_CACHE)),
                downloadCache = get(named(DOWNLOAD_CACHE)),
                canvasCache = get(named(CANVAS_CACHE)),
            )
        }
    }

@UnstableApi
private fun provideResolvingDataSourceFactory(
    cacheDataSourceFactory: CacheDataSource.Factory,
    downloadCache: SimpleCache,
    playerCache: SimpleCache,
    dataStoreManager: DataStoreManager,
    streamRepository: StreamRepository,
    coroutineScope: CoroutineScope,
    forceFreshResolveKeys: ConcurrentHashMap<String, Boolean>,
): DataSource.Factory {
    var spCacheMigratedThisProcess = false
    return ResolvingDataSource.Factory(cacheDataSourceFactory) { dataSpec ->
        val mediaId = dataSpec.key ?: error("No media id")
        val forceFresh = forceFreshResolveKeys.remove(mediaId) == true
        Logger.w("Stream", mediaId)
        Logger.w("Stream", mediaId.startsWith(MERGING_DATA_TYPE.VIDEO).toString())
        if (!spCacheMigratedThisProcess && mediaId.contains("sp_track:")) {
            runBlocking(Dispatchers.IO) {
                runCatching {
                    val migrated = dataStoreManager.getString("sp_cache_migrated_v426").firstOrNull() == "true"
                    if (!migrated) {
                        val spKeys = playerCache.keys.filter { it.contains("sp_track:") }
                        spKeys.forEach { key -> runCatching { playerCache.removeResource(key) } }
                        streamRepository.clearLegacySpotifyCaches()
                        dataStoreManager.putString("sp_cache_migrated_v426", "true")
                        Logger.w("Stream", "Purged ${spKeys.size} legacy sp_track playerCache entries & DB caches for v4.2.6")
                    }
                }
                spCacheMigratedThisProcess = true
            }
        }
        if (downloadCache.isFullyCached(mediaId, dataSpec.position)) {
            if (dataSpec.position == 0L) {
                coroutineScope.launch(Dispatchers.IO) {
                    streamRepository.updateFormat(
                        if (mediaId.contains(MERGING_DATA_TYPE.VIDEO)) {
                            mediaId.removePrefix(MERGING_DATA_TYPE.VIDEO)
                        } else {
                            mediaId
                        },
                    )
                }
            }
            Logger.w("Stream", "Downloaded $mediaId")
            return@Factory dataSpec
        }
        if (!forceFresh && playerCache.isFullyCached(mediaId, dataSpec.position)) {
            if (dataSpec.position == 0L) {
                coroutineScope.launch(Dispatchers.IO) {
                    streamRepository.updateFormat(
                        if (mediaId.contains(MERGING_DATA_TYPE.VIDEO)) {
                            mediaId.removePrefix(MERGING_DATA_TYPE.VIDEO)
                        } else {
                            mediaId
                        },
                    )
                }
            }
            Logger.w("Stream", "Cached $mediaId")
            return@Factory dataSpec
        }
        var dataSpecReturn: DataSpec = dataSpec
        var resolved = false
        runBlocking(Dispatchers.IO) {
            if (forceFresh) {
                runCatching { playerCache.removeResource(mediaId) }
                val rawId =
                    if (mediaId.contains(MERGING_DATA_TYPE.VIDEO)) {
                        mediaId.removePrefix(MERGING_DATA_TYPE.VIDEO)
                    } else {
                        mediaId
                    }
                runCatching { streamRepository.invalidateFormat(mediaId) }
                if (rawId != mediaId) {
                    runCatching { streamRepository.invalidateFormat(rawId) }
                }
            }
            if (mediaId.contains(MERGING_DATA_TYPE.VIDEO)) {
                val id = mediaId.removePrefix(MERGING_DATA_TYPE.VIDEO)
                if (!forceFresh) {
                    (streamRepository.getNewFormat(mediaId).firstOrNull()
                        ?: streamRepository.getNewFormat(id).firstOrNull())?.let {
                        val videoUrl = it.videoUrl
                        if (videoUrl != null && it.expiredTime > now().plusMinutes(15)) {
                            Logger.d("Stream", videoUrl)
                            Logger.w("Stream", "Video from format cache (uninterrupted)")
                            val finalUrl = if (it.cpn != null && !videoUrl.contains("&cpn=")) {
                                videoUrl.plus("&cpn=${it.cpn}")
                            } else videoUrl
                            dataSpecReturn = dataSpec.withUri(finalUrl.toUri())
                            resolved = true
                            return@runBlocking
                        }
                    }
                }
                streamRepository
                    .getStream(
                        dataStoreManager,
                        id,
                        isDownloading = false,
                        isVideo = true,
                    ).firstOrNull()
                    ?.let {
                        Logger.d("Stream", it)
                        Logger.w("Stream", "Video resolved freshly")
                        dataSpecReturn = dataSpec.withUri(it.toUri())
                        resolved = true
                    }
            } else {
                if (!forceFresh) {
                    streamRepository.getNewFormat(mediaId).firstOrNull()?.let {
                        val audioUrl = it.audioUrl
                        if (audioUrl != null && it.expiredTime > now().plusMinutes(15)) {
                            Logger.d("Stream", audioUrl)
                            Logger.w("Stream", "Audio from format cache (uninterrupted)")
                            val finalUrl = if (it.cpn != null && !it.cpn!!.startsWith("sp_") && audioUrl.contains("googlevideo.com") && !audioUrl.contains("&cpn=")) {
                                audioUrl.plus("&cpn=${it.cpn}")
                            } else audioUrl
                            dataSpecReturn = dataSpec.withUri(finalUrl.toUri())
                            resolved = true
                            return@runBlocking
                        }
                    }
                }
                streamRepository
                    .getStream(
                        dataStoreManager,
                        mediaId,
                        isDownloading = false,
                        isVideo = false,
                    ).firstOrNull()
                    ?.let {
                        Logger.d("Stream", it)
                        Logger.w("Stream", "Audio resolved freshly")
                        dataSpecReturn = dataSpec.withUri(it.toUri())
                        resolved = true
                    }
            }
        }
        if (!resolved) {
            Logger.w("Stream", "First resolution attempt failed for $mediaId, retrying once...")
            runBlocking(Dispatchers.IO) {
                kotlinx.coroutines.delay(250)
                val isVid = mediaId.contains(MERGING_DATA_TYPE.VIDEO)
                val rawId = if (isVid) mediaId.removePrefix(MERGING_DATA_TYPE.VIDEO) else mediaId
                streamRepository
                    .getStream(
                        dataStoreManager,
                        rawId,
                        isDownloading = false,
                        isVideo = isVid,
                    ).firstOrNull()
                    ?.let {
                        Logger.d("Stream", "Retry resolved stream for $mediaId: $it")
                        dataSpecReturn = dataSpec.withUri(it.toUri())
                        resolved = true
                    }
            }
        }
        if (!resolved) {
            Logger.e("Stream", "Failed to resolve stream URL for $mediaId")
            throw java.io.IOException("Failed to resolve stream URL for $mediaId")
        }
        return@Factory dataSpecReturn
    }
}

@UnstableApi
private fun provideExtractorFactory(): ExtractorsFactory =
    ExtractorsFactory {
        arrayOf(
            FlacExtractor(
                FlacExtractor.FLAG_DISABLE_ID3_METADATA,
            ),
            MatroskaExtractor(
                DefaultSubtitleParserFactory(),
            ),
            FragmentedMp4Extractor(
                DefaultSubtitleParserFactory(),
            ),
            Mp4Extractor(
                DefaultSubtitleParserFactory(),
            ),
        )
    }

@UnstableApi
private fun provideMediaSourceFactory(
    context: Context,
    downloadCache: SimpleCache,
    playerCache: SimpleCache,
    streamRepository: StreamRepository,
    dataStoreManager: DataStoreManager,
    coroutineScope: CoroutineScope,
): DefaultMediaSourceFactory {
    val forceFreshResolveKeys = ConcurrentHashMap<String, Boolean>()
    val onStreamBroken: (String) -> Unit = { mediaKey ->
        forceFreshResolveKeys[mediaKey] = true
        val rawId =
            if (mediaKey.startsWith(MERGING_DATA_TYPE.VIDEO)) {
                mediaKey.removePrefix(MERGING_DATA_TYPE.VIDEO)
            } else {
                mediaKey
            }
        coroutineScope.launch(Dispatchers.IO) {
            runCatching { streamRepository.invalidateFormat(mediaKey) }
            if (rawId != mediaKey) {
                runCatching { streamRepository.invalidateFormat(rawId) }
            }
        }
    }
    return DefaultMediaSourceFactory(
        provideResolvingDataSourceFactory(
            provideCacheDataSource(
                downloadCache,
                playerCache,
                context,
                dataStoreManager.getJVMProxy()?.let {
                    Proxy(
                        when (it.type) {
                            DataStoreManager.ProxyType.PROXY_TYPE_HTTP -> Proxy.Type.HTTP
                            DataStoreManager.ProxyType.PROXY_TYPE_SOCKS -> Proxy.Type.SOCKS
                        },
                        java.net.InetSocketAddress(it.host, it.port),
                    )
                },
                onStreamBroken = onStreamBroken,
            ),
            downloadCache,
            playerCache,
            dataStoreManager,
            streamRepository,
            coroutineScope,
            forceFreshResolveKeys,
        ),
        provideExtractorFactory(),
    ).apply {
        setLoadErrorHandlingPolicy(
            object : DefaultLoadErrorHandlingPolicy(6) {
                override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
                    val superDelay = super.getRetryDelayMsFor(loadErrorInfo)
                    val httpCode = (loadErrorInfo.exception as? HttpDataSource.InvalidResponseCodeException)?.responseCode
                    return YouTubeChunkPlanner.computeRetryDelayMs(
                        defaultDelayMs = superDelay,
                        httpResponseCode = httpCode,
                        errorCount = loadErrorInfo.errorCount,
                        unsetTimeValue = C.TIME_UNSET,
                    )
                }
            },
        )
    }
}

@OptIn(UnstableApi::class)
private fun provideMergingMediaSource(
    context: Context,
    downloadCache: SimpleCache,
    playerCache: SimpleCache,
    streamRepository: StreamRepository,
    coroutineScope: CoroutineScope,
    dataStoreManager: DataStoreManager,
): MergingMediaSourceFactory =
    MergingMediaSourceFactory(
        provideMediaSourceFactory(
            context,
            downloadCache,
            playerCache,
            streamRepository,
            dataStoreManager,
            coroutineScope,
        ),
        dataStoreManager,
        coroutineScope,
    )

@UnstableApi
private fun provideRendererFactory(context: Context): DefaultRenderersFactory =
    object : DefaultRenderersFactory(context) {
        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioTrackPlaybackParams: Boolean,
        ): AudioSink =
            DefaultAudioSink
                .Builder(context)
                .setEnableFloatOutput(false)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioTrackBufferSizeProvider(
                    DefaultAudioTrackBufferSizeProvider.Builder()
                        .setPcmBufferMultiplicationFactor(6)
                        .setMinPcmBufferDurationUs(600_000)
                        .setMaxPcmBufferDurationUs(1_500_000)
                        .build()
                )
                .setAudioProcessorChain(
                    DefaultAudioSink.DefaultAudioProcessorChain(
                        emptyArray(),
                        SilenceSkippingAudioProcessor(),
                        SonicAudioProcessor(),
                    ),
                ).build()
    }

@UnstableApi
private fun provideCacheDataSource(
    downloadCache: SimpleCache,
    playerCache: SimpleCache,
    context: Context,
    proxy: Proxy? = null,
    onStreamBroken: (String) -> Unit = {},
): CacheDataSource.Factory {
    val httpFactory =
        OkHttpDataSource.Factory(
            OkHttpClient
                .Builder()
                .connectTimeout(15.seconds)
                .readTimeout(20.seconds)
                .pingInterval(15.seconds)
                .connectionPool(ConnectionPool(8, 60, TimeUnit.SECONDS))
                .retryOnConnectionFailure(true)
                .proxy(proxy)
                .addInterceptor(
                    HttpLoggingInterceptor()
                        .apply {
                            level = HttpLoggingInterceptor.Level.NONE
                        },
                ).build(),
        ).setUserAgent("Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Mobile Safari/537.36")

    return CacheDataSource
        .Factory()
        .setCache(downloadCache)
        .setUpstreamDataSourceFactory(
            CacheDataSource
                .Factory()
                .setCache(playerCache)
                .setUpstreamDataSourceFactory(
                    DefaultDataSource
                        .Factory(
                            context,
                            YouTubeChunkedHttpDataSource.Factory(
                                upstreamFactory = httpFactory,
                                onStreamBroken = onStreamBroken,
                            ),
                        ),
                ),
        ).setCacheWriteDataSinkFactory(null)
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
}

@UnstableApi
private fun provideLoadControl(): LoadControl =
    DefaultLoadControl
        .Builder()
        .setBufferDurationsMs(
            30_000,
            90_000,
            1_500,
            2_500,
        )
        .setBackBuffer(30_000, true)
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()

@UnstableApi
private fun provideAudioAttributes(): AudioAttributes =
    AudioAttributes
        .Builder()
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .setUsage(C.USAGE_MEDIA)
        // Allow the Android Spatializer to process audio for Dolby Atmos / spatial audio.
        // SPATIALIZATION_BEHAVIOR_AUTO lets the platform decide to spatialize based on headset caps.
        .setSpatializationBehavior(C.SPATIALIZATION_BEHAVIOR_AUTO)
        .build()

@UnstableApi
private fun provideDatabaseProvider(context: Context) = StandaloneDatabaseProvider(context)

@UnstableApi
private fun provideSimpleCache(
    context: Context,
    cacheName: String,
    cacheSize: Int = -1,
    databaseProvider: DatabaseProvider,
) = SimpleCache(
    context.filesDir.resolve(cacheName),
    when (cacheSize) {
        -1 -> NoOpCacheEvictor()
        else -> LeastRecentlyUsedCacheEvictor(cacheSize * 1024 * 1024L)
    },
    databaseProvider,
)

@UnstableApi
private fun provideCoilBitmapLoader(
    context: Context,
    coroutineScope: CoroutineScope,
): CoilBitmapLoader = CoilBitmapLoader(context, coroutineScope)

@OptIn(UnstableApi::class)
fun loadMediaService() {
    loadKoinModules(mediaServiceModule)
}

@OptIn(UnstableApi::class)
fun startService(
    context: Context,
    serviceConnection: ServiceConnection,
) {
    val intent = Intent(context, SimpleMediaService::class.java)
    try {
        context.startService(intent)
    } catch (e: IllegalStateException) {
        // BackgroundServiceStartNotAllowedException (Android 12+)
        ContextCompat.startForegroundService(context, intent)
    }
    context.bindService(intent, serviceConnection, BIND_AUTO_CREATE)
    Logger.d("Service", "Service started")
}

@OptIn(UnstableApi::class)
fun stopService(context: Context) {
    context.stopService(Intent(context, SimpleMediaService::class.java))
}

@OptIn(UnstableApi::class)
fun setServiceActivitySession(
    context: Context,
    cls: Class<out Activity>,
    musicService: IBinder?,
) {
    (musicService as? SimpleMediaService.MusicBinder)?.setActivitySession(context, cls)
}