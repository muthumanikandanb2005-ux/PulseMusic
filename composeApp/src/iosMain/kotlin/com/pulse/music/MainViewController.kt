package com.pulse.music

import com.manikandan.common.AppIdentity
import com.manikandan.data.di.loader.loadAllModules
import com.manikandan.data.mediaservice.IosSharedVideoPlayer
import com.manikandan.domain.data.model.intent.GenericIntent
import com.manikandan.ktorext.getEngine
import com.manikandan.logger.Logger
import com.pulse.music.di.viewModelModule
import com.pulse.music.viewModel.SharedViewModel
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.compose.setSingletonImageLoaderFactory
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.crossfade
import com.eygraber.uri.Uri
import io.ktor.client.HttpClient
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import okio.Path.Companion.toPath
import org.koin.compose.koinInject
import org.koin.core.context.loadKoinModules
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatformTools
import platform.AVFAudio.*
import platform.Foundation.NSBundle
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.UIKit.UIApplication
import platform.UIKit.UIDevice
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.posix.memcpy

private const val TAG = "MainViewController"

/**
 * Bridges incoming iOS URL scheme / Universal Link opens from SwiftUI `onOpenURL`
 * into Pulse Music's shared navigation & playback intent pipeline.
 */
object IosDeepLinkBridge {
    private val _urls = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val urls = _urls.asSharedFlow()

    fun handleUrl(url: String) {
        if (url.isNotBlank()) {
            _urls.tryEmit(url)
        }
    }
}

fun handleIosDeepLink(url: String) = IosDeepLinkBridge.handleUrl(url)

private val iosSharedImageHttpClient by lazy { HttpClient(getEngine()) }

/**
 * Initializes Koin and configures AVAudioSession for background playback on iOS.
 * Safe to call repeatedly from SwiftUI `App.init()` or `MainViewController()`.
 */
@OptIn(ExperimentalForeignApi::class)
fun initIosApp() {
    configureAudioSession()
    if (KoinPlatformTools.defaultContext().getOrNull() != null) return

    val bundle = NSBundle.mainBundle
    val bundleId = bundle.bundleIdentifier ?: "com.pulse.music"
    val versionName =
        (bundle.infoDictionary?.get("CFBundleShortVersionString") as? String)
            ?: BuildKonfig.versionName

    startKoin {
        allowOverride(true)
        loadAllModules(
            AppIdentity(
                applicationId = bundleId,
                versionName = versionName,
                platform = "iOS ${UIDevice.currentDevice.systemVersion}",
            ),
        )
        loadKoinModules(viewModelModule)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun configureAudioSession() {
    runCatching {
        val session = AVAudioSession.sharedInstance()
        session.setCategory(
            category = AVAudioSessionCategoryPlayback,
            mode = AVAudioSessionModeDefault,
            options = 0u,
            error = null,
        )
        session.setActive(true, error = null)
    }.onFailure {
        Logger.w(TAG, "Failed to configure iOS AVAudioSession: ${it.message}")
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun buildIosImageLoader(context: PlatformContext): ImageLoader {
    val cacheDirUrl =
        NSFileManager.defaultManager.URLForDirectory(
            directory = NSCachesDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        )
    val diskCachePath = ((cacheDirUrl?.path ?: "") + "/image_cache").toPath()
    return ImageLoader
        .Builder(context)
        .components {
            add(
                KtorNetworkFetcherFactory(
                    httpClient = { iosSharedImageHttpClient },
                ),
            )
        }
        .memoryCachePolicy(CachePolicy.ENABLED)
        .memoryCache {
            MemoryCache
                .Builder()
                .maxSizePercent(context, 0.25)
                .build()
        }
        .diskCachePolicy(CachePolicy.ENABLED)
        .networkCachePolicy(CachePolicy.ENABLED)
        .diskCache {
            DiskCache
                .Builder()
                .directory(diskCachePath)
                .maxSizeBytes(512L * 1024L * 1024L)
                .build()
        }
        .crossfade(false)
        .build()
}

fun MainViewController(): UIViewController {
    initIosApp()
    return ComposeUIViewController {
        setSingletonImageLoaderFactory { context ->
            buildIosImageLoader(context)
        }
        val sharedViewModel: SharedViewModel = koinInject()
        LaunchedEffect(Unit) {
            IosDeepLinkBridge.urls.collectLatest { rawUrl ->
                runCatching { Uri.parse(rawUrl) }
                    .getOrNull()
                    ?.let { uri ->
                        sharedViewModel.setIntent(GenericIntent(data = uri))
                    }
            }
        }
        App()
    }
}

internal fun topMostViewController(): UIViewController? {
    val scenes = UIApplication.sharedApplication.connectedScenes
    val windowScene = scenes.firstOrNull { it is UIWindowScene } as? UIWindowScene
    val windows = windowScene?.windows.orEmpty()
    val keyWindow =
        @Suppress("DEPRECATION")
        UIApplication.sharedApplication.keyWindow
            ?: (windows.lastOrNull { (it as? UIWindow)?.rootViewController != null } as? UIWindow)
    var top = keyWindow?.rootViewController
    while (top?.presentedViewController != null) {
        top = top.presentedViewController
    }
    return top
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun ByteArray.toNSData(): NSData {
    if (isEmpty()) return NSData()
    return usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
    }
}

@OptIn(ExperimentalForeignApi::class)
internal fun NSData.toByteArray(): ByteArray {
    val len = length.toInt()
    if (len <= 0) return ByteArray(0)
    return ByteArray(len).apply {
        usePinned { pinned ->
            memcpy(pinned.addressOf(0), bytes, length)
        }
    }
}
