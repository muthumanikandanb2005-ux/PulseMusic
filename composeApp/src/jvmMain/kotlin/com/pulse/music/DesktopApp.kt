package com.pulse.music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.pulse.music.ui.component.ExpressiveLoadingSpinner
import com.pulse.music.ui.theme.ChocolateTruffleDarkColorScheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.window.WindowPlacement
import com.pulse.music.viewModel.UIEvent
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.crossfade
import com.kdroid.composetray.tray.api.Tray
import com.kdroid.composetray.utils.SingleInstanceManager
import com.manikandan.common.AppIdentity
import com.manikandan.data.di.loader.loadAllModules
import com.manikandan.domain.data.entities.NotificationEntity
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.mediaservice.handler.MediaPlayerHandler
import com.manikandan.domain.mediaservice.handler.ToastType
import com.manikandan.domain.notification.DesktopNotificationManager
import com.manikandan.domain.repository.CommonRepository
import com.pulse.music.di.viewModelModule
import com.pulse.music.extension.DesktopWindowChrome
import com.pulse.music.ui.component.CustomTitleBar
import com.pulse.music.ui.mini_player.MiniPlayerManager
import com.pulse.music.ui.mini_player.MiniPlayerWindow
import com.pulse.music.ui.theme.isDarkTheme
import com.pulse.music.utils.VersionManager
import com.pulse.music.viewModel.SharedViewModel
import com.pulse.music.viewModel.changeLanguageNative
import io.sentry.Sentry
import io.sentry.SentryLevel
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import multiplatform.network.cmptoast.ToastHost
import multiplatform.network.cmptoast.showToast
import okhttp3.OkHttpClient
import okio.FileSystem
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.core.context.loadKoinModules
import org.koin.core.context.startKoin
import org.koin.java.KoinJavaComponent.inject
import org.koin.mp.KoinPlatform.getKoin
import org.pulsemusic.lastfm.configLastfm
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.app_name
import pulsemusic.composeapp.generated.resources.break_reminder_toast
import pulsemusic.composeapp.generated.resources.safer_volume_limit_toast
import pulsemusic.composeapp.generated.resources.circle_app_icon
import pulsemusic.composeapp.generated.resources.close_miniplayer
import pulsemusic.composeapp.generated.resources.explicit_content_blocked
import pulsemusic.composeapp.generated.resources.open_app
import pulsemusic.composeapp.generated.resources.open_miniplayer
import pulsemusic.composeapp.generated.resources.quit_app
import pulsemusic.composeapp.generated.resources.time_out_check_internet_connection_or_change_piped_instance_in_settings

/**
 * Any `scheme://…` command-line argument. RFC 3986 §3.1 allows ALPHA followed by
 * ALPHA / DIGIT / "+" / "-" / ".".
 */
private data class DesktopAppRuntime(
    val sharedViewModel: SharedViewModel,
    val mediaPlayerHandler: MediaPlayerHandler,
    val desktopNotificationManager: DesktopNotificationManager,
)

private val DEEP_LINK_ARG = Regex("^[A-Za-z][A-Za-z0-9+.\\-]*://.+")

private val sharedDesktopOkHttpClient: OkHttpClient by lazy {
    val httpCacheDir = java.io.File(System.getProperty("java.io.tmpdir"), "pulse_coil_http_cache")
    val httpCache = runCatching { okhttp3.Cache(httpCacheDir, 16L * 1024 * 1024) }.getOrNull()
    val pool = okhttp3.ConnectionPool(5, 3, java.util.concurrent.TimeUnit.MINUTES)
    val dispatcher = okhttp3.Dispatcher().apply {
        maxRequests = 32
        maxRequestsPerHost = 8
    }
    OkHttpClient.Builder()
        .connectionPool(pool)
        .dispatcher(dispatcher)
        .apply { if (httpCache != null) cache(httpCache) }
        .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
        .build()
}

private fun setWindowsAppUserModelId(appId: String = "com.pulse.music") {
    if (!System.getProperty("os.name", "").contains("Windows", ignoreCase = true)) return
    runCatching {
        com.sun.jna.platform.win32.Shell32.INSTANCE.SetCurrentProcessExplicitAppUserModelID(com.sun.jna.WString(appId))
    }.onFailure { e ->
        System.err.println("Failed to set Windows AppUserModelID: ${e.message}")
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
fun runDesktopApp(args: Array<String> = emptyArray()) {
    // Identify process to Windows Shell & SMTC immediately before any UI/audio subsystem touches it
    setWindowsAppUserModelId()
    val isMacOS = System.getProperty("os.name", "").contains("Mac", ignoreCase = true)
    val isWindowsOS = System.getProperty("os.name", "").contains("Windows", ignoreCase = true)

    if (isMacOS) {
        // Set Cocoa/Aqua properties before AWT initializes so macOS menu bar & appearance match native apps.
        System.setProperty("apple.awt.application.name", "Pulse Music")
        System.setProperty("com.apple.mrj.application.apple.menu.about.name", "Pulse Music")
        System.setProperty("apple.awt.application.appearance", "system")
        System.setProperty("apple.laf.useScreenMenuBar", "true")
    }

    // Install crash dialog handler first — catches all uncaught exceptions
    CrashDialog.install()

    // Force AWT to probe the Desktop API now, BEFORE anything can load libmpv.
    //
    // On Linux the bundled libmpv drags in its own libglib-2.0.so.0 (2.72, built on
    // Ubuntu 22.04) through the $ORIGIN/lib rpath. Once that soname is taken, AWT's
    // XDesktopPeer.init() can no longer dlopen the SYSTEM libgio-2.0.so.0 — on a host
    // with newer glib (2.80 on Ubuntu 24.04) it dies with
    // "libgobject-2.0.so.0: undefined symbol: g_dir_unref" — and the JDK then reports
    // the whole Desktop API as unsupported for the rest of the process. Every external
    // link breaks: openUrl() silently does nothing, and Compose's LocalUriHandler
    // throws UnsupportedOperationException out of the click handler and crashes the app.
    //
    // XDesktopPeer caches the result of that probe on the first call, so calling it here
    // — while only the system glib is mapped — pins it to "supported" and lets the system
    // gio/gobject win the soname race. AWT is already initialized at this point anyway
    // (forceLinuxWmClass() in Main.kt touches the toolkit before we get here), so this
    // costs nothing.
    //
    // This is a workaround, not the cure: the real fix is to stop bundling glib in
    // scripts/mpv-linux/stage.sh, which needs the Linux mpv tarball rebuilt and
    // republished. Keep this call until that lands.
    if (!isWindowsOS) {
        java.awt.Desktop.isDesktopSupported()
    }

    System.setProperty("compose.swing.render.on.graphics", "true")
    System.setProperty("compose.interop.blending", "true")
    System.setProperty("compose.layers.type", "COMPONENT")

    // Skiko's vsync wait can park the EDT forever after a display change:
    // macOS waits on a CVDisplayLink-signalled NSConditionLock with no timeout
    // (DisplayLinkThrottler.mm), Linux blocks inside the vsync'd glXSwapBuffers
    // when X11 loses its sync source (CMP-9725 / CMP-10019). Both surface as
    // "UI frozen, audio keeps playing" when the window moves to another
    // monitor. With vsync off, skiko paces frames with its refresh-rate frame
    // limiter (skiko.vsync.framelimit.fallback, on by default) instead.
    // Windows renders via DirectX and shows no such freeze — leave it alone.
    if (!isWindowsOS) {
        System.setProperty("skiko.vsync.enabled", "false")
    }

    // Handle deep link URIs
    // macOS: receives URI via Desktop open URI handler (app already running or launched via scheme)
    // Windows/Linux: receives URI as command-line argument
    if (isMacOS && java.awt.Desktop.isDesktopSupported()) {
        val desktop = java.awt.Desktop.getDesktop()
        try {
            desktop.setOpenURIHandler { event ->
                DesktopDeepLinkHandler.onNewUri(event.uri.toString())
            }
        } catch (_: UnsupportedOperationException) {
            // Shouldn't happen on macOS, but handle gracefully
        }
        // Clicking the Dock icon of a running app arrives as a "reopen" Apple
        // Event — macOS never spawns a second instance, so the
        // SingleInstanceManager restore path can't fire for it. Route it
        // through the same restore signal the tray and second instances use.
        if (desktop.isSupported(java.awt.Desktop.Action.APP_EVENT_REOPENED)) {
            desktop.addAppEventListener(
                java.awt.desktop.AppReopenedListener { DesktopRestoreSignal.request() },
            )
        }
    }
    // Handle URI passed as command-line argument (Windows/Linux, or explicit invocation)
    // Note: macOS does NOT pass URI as args — it uses Apple Events via setOpenURIHandler
    //
    // Matched by shape rather than against a fixed list of schemes. The list used to be
    // pulsemusic:// + http:// + https://, which silently dropped the Last.fm callback
    // (wordbyword://lastfm-auth?token=…): the OS launched us with the token, this filter
    // discarded it, and the app merely came to the foreground while the login sat there
    // waiting forever. Any scheme we register with the OS must survive this line.
    val deepLinkArg = args.firstOrNull()?.takeIf { DEEP_LINK_ARG.matches(it) }
    // Single-instance guard — MUST run before startKoin. The DataStore Koin
    // singleton is `createdAtStart`, so a second Windows instance would touch
    // ~/.pulsemusic/settings.preferences_pb and crash with an "Unable to rename
    // ...tmp" IOException (#2044) before it ever reached the old in-Compose check.
    // Bail out here, before Koin/DataStore initialize.
    val isSingleInstance =
        SingleInstanceManager.isSingleInstance(
            onRestoreRequest = { DesktopRestoreSignal.request() },
        )
    if (!isSingleInstance) {
        // Second instance: forward the deep link (if any) to the running instance,
        // then exit. Nothing has touched the DataStore file yet.
        deepLinkArg?.let { DesktopDeepLinkHandler.writePendingUri(it) }
        return
    }

    // Native file lock guard to guarantee single instance and prevent multiple processes accessing DataStore
    val lockFile = java.io.File(System.getProperty("user.home"), ".pulsemusic/pulse.lock")
    lockFile.parentFile?.mkdirs()
    val lockChannel = runCatching { java.io.RandomAccessFile(lockFile, "rw").channel }.getOrNull()
    val fileLock = runCatching { lockChannel?.tryLock() }.getOrNull()
    if (fileLock == null && lockChannel != null) {
        deepLinkArg?.let { DesktopDeepLinkHandler.writePendingUri(it) }
        DesktopRestoreSignal.request()
        return
    }

    // First instance only: deliver our own deep link (non-macOS passes URI via args).
    if (!isMacOS) {
        deepLinkArg?.let { DesktopDeepLinkHandler.onNewUri(it) }
    }

    // Start Koin, DataStore/Room, libmpv, and SharedViewModel immediately off the EDT so
    // backend initialization runs in parallel with Swing/AWT/Skiko window construction.
    val desktopBootstrapScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val runtimeDeferred = desktopBootstrapScope.async { buildDesktopRuntime(desktopBootstrapScope) }

    application {
        // Open the main Compose window immediately on the first frame without blocking on
        // registry/ProcessBuilder VM detection so Windows startup feels instantaneous.
        val windowState =
            rememberWindowState(
                size = DpSize(1360.dp, 800.dp),
            )
        var isVisible by remember { mutableStateOf(true) }
        var lastVolumeBeforeMute by remember { mutableFloatStateOf(0.7f) }
        var isVM by remember {
            mutableStateOf(
                System.getProperty("compose.window.no-transparent", "false").toBooleanStrictOrNull() == true,
            )
        }
        var runtime by remember {
            mutableStateOf(
                if (runtimeDeferred.isCompleted) {
                    runCatching { runtimeDeferred.getCompleted() }.getOrNull()
                } else {
                    null
                },
            )
        }

        LaunchedEffect(Unit) {
            launch(Dispatchers.IO) {
                val detectedVm = detectDesktopVirtualMachine()
                if (detectedVm && !isVM) {
                    isVM = true
                }
            }
            val initializedRuntime = runtime ?: runtimeDeferred.await()
            runtime = initializedRuntime

            launch(Dispatchers.IO) {
                runCatching {
                    val language = getKoin().get<DataStoreManager>().language.first().substring(0..1)
                    changeLanguageNative(language)
                }
                runCatching { VersionManager.initialize() }
                runCatching { configLastfm(BuildKonfig.lastfmApiKey, BuildKonfig.lastfmSecret) }
                if (BuildKonfig.sentryDsn.isNotEmpty()) {
                    runCatching {
                        Sentry.init { options ->
                            options.dsn = BuildKonfig.sentryDsn
                            options.release = "pulsemusic-desktop@${VersionManager.getVersionName()}"
                            options.setDiagnosticLevel(SentryLevel.ERROR)
                        }
                    }
                }
                if (isWindowsOS) {
                    runCatching { WindowsProtocolRegistrar.register() }
                    runCatching { WindowsShortcutManager.ensureShortcutsCreated() }
                }
                runCatching {
                    if (initializedRuntime.sharedViewModel.shouldCheckForUpdate()) {
                        initializedRuntime.sharedViewModel.checkForUpdate()
                    }
                }
            }
        }

        // The single-instance guard now runs before startKoin (top of
        // runDesktopApp). Here we only react to a restore request raised when a
        // second instance launches: bring the window back to the foreground and
        // consume any deep link the second instance forwarded.
        LaunchedEffect(Unit) {
            DesktopRestoreSignal.requests.collect {
                isVisible = true
                windowState.isMinimized = false
                DesktopDeepLinkHandler.consumePendingUri()
            }
        }

        val currentRuntime = runtime
        val openAppString = stringResource(Res.string.open_app)
        val quitAppString = stringResource(Res.string.quit_app)
        val openMiniPlayer = stringResource(Res.string.open_miniplayer)
        val closeMiniPlayer = stringResource(Res.string.close_miniplayer)
        val appName = stringResource(Res.string.app_name)

        if (currentRuntime != null) {
            DesktopTrayHost(
                runtime = currentRuntime,
                isVisible = isVisible,
                appName = appName,
                openAppString = openAppString,
                quitAppString = quitAppString,
                openMiniPlayer = openMiniPlayer,
                closeMiniPlayer = closeMiniPlayer,
            )
        }
        // Publish whether the custom title bar will be mounted so getScreenSizeInfo() can
        // subtract the 40dp strip it occupies above the content (see DesktopWindowChrome).
        LaunchedEffect(isVM) {
            DesktopWindowChrome.customTitleBarVisible = !isVM
        }
        Window(
            onCloseRequest = {
                isVisible = false
            },
            title = stringResource(Res.string.app_name),
            icon = painterResource(Res.drawable.circle_app_icon),
            undecorated = !isVM,
            transparent = !isVM && !isWindowsOS,
            state = windowState,
            visible = isVisible,
            onKeyEvent = { keyEvent ->
                val activeVm = currentRuntime?.sharedViewModel ?: return@Window false
                val controllerVolume = activeVm.controllerState.value.volume
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.key) {
                        Key.F11 -> {
                            windowState.placement =
                                if (windowState.placement == WindowPlacement.Fullscreen) {
                                    WindowPlacement.Floating
                                } else {
                                    WindowPlacement.Fullscreen
                                }
                            true
                        }
                        Key.Spacebar -> {
                            activeVm.onUIEvent(UIEvent.PlayPause)
                            true
                        }
                        Key.MediaPlayPause -> {
                            activeVm.onUIEvent(UIEvent.PlayPause)
                            true
                        }
                        Key.MediaNext -> {
                            activeVm.onUIEvent(UIEvent.Next)
                            true
                        }
                        Key.MediaPrevious -> {
                            activeVm.onUIEvent(UIEvent.Previous)
                            true
                        }
                        Key.DirectionRight -> {
                            val modifierPressed = if (isMacOS) (keyEvent.isMetaPressed || keyEvent.isCtrlPressed) else keyEvent.isCtrlPressed
                            if (modifierPressed) {
                                activeVm.onUIEvent(UIEvent.Next)
                            } else {
                                activeVm.onUIEvent(UIEvent.Forward)
                            }
                            true
                        }
                        Key.DirectionLeft -> {
                            val modifierPressed = if (isMacOS) (keyEvent.isMetaPressed || keyEvent.isCtrlPressed) else keyEvent.isCtrlPressed
                            if (modifierPressed) {
                                activeVm.onUIEvent(UIEvent.Previous)
                            } else {
                                activeVm.onUIEvent(UIEvent.Backward)
                            }
                            true
                        }
                        Key.DirectionUp -> {
                            activeVm.onUIEvent(
                                UIEvent.UpdateVolume((controllerVolume + 0.05f).coerceAtMost(1f))
                            )
                            true
                        }
                        Key.DirectionDown -> {
                            activeVm.onUIEvent(
                                UIEvent.UpdateVolume((controllerVolume - 0.05f).coerceAtLeast(0f))
                            )
                            true
                        }
                        Key.M -> {
                            val modifierPressed = if (isMacOS) (keyEvent.isMetaPressed || keyEvent.isCtrlPressed) else keyEvent.isCtrlPressed
                            if (modifierPressed) {
                                MiniPlayerManager.isOpen = !MiniPlayerManager.isOpen
                            } else {
                                if (controllerVolume > 0f) {
                                    lastVolumeBeforeMute = controllerVolume
                                    activeVm.onUIEvent(UIEvent.UpdateVolume(0f))
                                } else {
                                    activeVm.onUIEvent(
                                        UIEvent.UpdateVolume(lastVolumeBeforeMute.coerceIn(0.1f, 1f))
                                    )
                                }
                            }
                            true
                        }
                        Key.P -> {
                            val modifierPressed = if (isMacOS) (keyEvent.isMetaPressed || keyEvent.isCtrlPressed) else keyEvent.isCtrlPressed
                            if (modifierPressed) {
                                MiniPlayerManager.isOpen = !MiniPlayerManager.isOpen
                                true
                            } else false
                        }
                        Key.Escape -> {
                            if (windowState.placement == WindowPlacement.Fullscreen) {
                                windowState.placement = WindowPlacement.Floating
                                true
                            } else false
                        }
                        else -> false
                    }
                } else false
            },
        ) {
            // Returning from macOS System Settings is the only reliable time to learn whether the
            // user enabled notifications after denying the one-shot system prompt.
            DisposableEffect(window, currentRuntime) {
                val listener =
                    object : WindowAdapter() {
                        override fun windowGainedFocus(event: WindowEvent) {
                            currentRuntime?.desktopNotificationManager?.refreshPermission()
                        }
                    }
                window.addWindowFocusListener(listener)
                onDispose {
                    window.removeWindowFocusListener(listener)
                }
            }
            // Restore requests (Dock reopen, tray, second instance) also need a
            // z-order raise; visibility/minimized are reset by the
            // application-level collector, but toFront needs the AWT window.
            LaunchedEffect(Unit) {
                DesktopRestoreSignal.requests.collect {
                    window.toFront()
                }
            }
            val context = LocalPlatformContext.current
            remember(context) {
                SingletonImageLoader.setSafe {
                    ImageLoader
                        .Builder(context)
                        .components {
                            add(
                                OkHttpNetworkFetcherFactory(
                                    callFactory = {
                                        sharedDesktopOkHttpClient
                                    },
                                ),
                            )
                        }
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .memoryCache {
                            MemoryCache.Builder()
                                .maxSizePercent(context, 0.06)
                                .build()
                        }
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .networkCachePolicy(CachePolicy.ENABLED)
                        .diskCache(
                            DiskCache
                                .Builder()
                                .directory(FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "image_cache")
                                .maxSizeBytes(96L * 1024 * 1024)
                                .build(),
                        )
                        .crossfade(false)
                        .build()
                }
            }
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .then(
                            if (!isVM && !isWindowsOS) {
                                Modifier.clip(RoundedCornerShape(12.dp))
                            } else {
                                Modifier
                            },
                        ),
            ) {
                val themeMode =
                    currentRuntime?.sharedViewModel
                        ?.getThemeMode()
                        ?.collectAsState(DataStoreManager.THEME_MODE_LIGHT)
                        ?.value
                        ?: DataStoreManager.THEME_MODE_DARK
                val isDark = isDarkTheme(themeMode)
                if (!isVM) {
                    CustomTitleBar(
                        title = stringResource(Res.string.app_name),
                        windowState = windowState,
                        window = window,
                        onCloseRequest = {
                            isVisible = false
                        },
                        containerColor = if (isDark) Color.Black else Color.White,
                        titleColor = if (isDark) Color.White else Color.Black,
                        isDark = isDark,
                    )
                }

                if (currentRuntime != null) {
                    val showNotificationPermissionDialog by
                        currentRuntime.desktopNotificationManager.shouldShowPermissionDialog.collectAsState()
                    App(
                        showDesktopNotificationPermissionDialog = showNotificationPermissionDialog,
                        onDismissDesktopNotificationPermissionDialog =
                            currentRuntime.desktopNotificationManager::dismissPermissionDialog,
                        onOpenDesktopNotificationSettings =
                            currentRuntime.desktopNotificationManager::openNotificationSettings,
                    )
                    ToastHost()
                } else {
                    MaterialExpressiveTheme(colorScheme = ChocolateTruffleDarkColorScheme) {
                        Box(
                            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                ExpressiveLoadingSpinner(
                                    modifier = Modifier.size(52.dp),
                                    contained = true,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                )
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = "Pulse Music",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Mini Player Window (separate window)
        if (currentRuntime != null && MiniPlayerManager.isOpen) {
            MiniPlayerWindow(
                sharedViewModel = currentRuntime.sharedViewModel,
                onCloseRequest = {
                    MiniPlayerManager.isOpen = false
                },
            )
        }
    }
}

/**
 * Bridges a restore request from the single-instance guard (which runs outside
 * Compose, at the top of [runDesktopApp]) into the running window's composition.
 * The guard calls [request] when a second instance launches; the window collects
 * [requests] to bring itself back to the foreground and pick up any deep link.
 */
private fun detectDesktopVirtualMachine(): Boolean {
    val osName = System.getProperty("os.name", "")
    if (!osName.contains("Windows", ignoreCase = true)) {
        return false
    }
    if (System.getProperty("compose.window.no-transparent", "false").toBooleanStrictOrNull() == true) {
        return true
    }
    val vmTokens = listOf("Parallels", "VirtualBox", "VMware", "QEMU", "KVM", "Xen", "Hyper-V", "Virtual")

    val fromRegistry = runCatching {
        val biosKey = "HARDWARE\\DESCRIPTION\\System\\BIOS"
        val manufacturer = com.sun.jna.platform.win32.Advapi32Util.registryGetStringValue(
            com.sun.jna.platform.win32.WinReg.HKEY_LOCAL_MACHINE,
            biosKey,
            "SystemManufacturer",
        )
        val product = com.sun.jna.platform.win32.Advapi32Util.registryGetStringValue(
            com.sun.jna.platform.win32.WinReg.HKEY_LOCAL_MACHINE,
            biosKey,
            "SystemProductName",
        )
        "$manufacturer $product"
    }.getOrNull()

    if (!fromRegistry.isNullOrBlank()) {
        return vmTokens.any { fromRegistry.contains(it, ignoreCase = true) }
    }

    val sysInfo = runCatching {
        val p = ProcessBuilder("reg", "query", "HKLM\\HARDWARE\\DESCRIPTION\\System\\BIOS")
            .redirectErrorStream(true)
            .start()
        val out = p.inputStream.bufferedReader().readText()
        if (p.waitFor() == 0) out else ""
    }.getOrDefault("")

    return vmTokens.any { sysInfo.contains(it, ignoreCase = true) }
}

private fun buildDesktopRuntime(toastScope: CoroutineScope): DesktopAppRuntime {
    if (org.koin.core.context.GlobalContext.getOrNull() == null) {
        startKoin {
            loadAllModules(
                AppIdentity(
                    applicationId = "com.pulse.music",
                    versionName = BuildKonfig.versionName,
                    platform = "${System.getProperty("os.name")} ${System.getProperty("os.version")}",
                ),
            )
            loadKoinModules(viewModelModule)
        }
    }

    val mediaPlayerHandler = getKoin().get<MediaPlayerHandler>()
    mediaPlayerHandler.showToast = { type ->
        toastScope.launch {
            val message =
                when (type) {
                    ToastType.ExplicitContent -> {
                        getString(Res.string.explicit_content_blocked)
                    }

                    is ToastType.PlayerError -> {
                        getString(
                            Res.string.time_out_check_internet_connection_or_change_piped_instance_in_settings,
                            type.error,
                        )
                    }

                    is ToastType.HearingHealthBreak -> {
                        getString(Res.string.break_reminder_toast, type.minutes)
                    }

                    ToastType.SaferVolumeLimitActive -> {
                        getString(Res.string.safer_volume_limit_toast)
                    }
                }
            showToast(message)
        }
    }
    mediaPlayerHandler.pushPlayerError = { error ->
        Sentry.withScope {
            Sentry.captureMessage("Player Error: ${error.message}, code: ${error.errorCode}, code name: ${error.errorCodeName}")
        }
    }

    val desktopNotificationManager = getKoin().get<DesktopNotificationManager>()
    CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
        runCatching { desktopNotificationManager.initialize() }
    }

    val dataStoreManager = getKoin().get<DataStoreManager>()
    val commonRepository = getKoin().get<CommonRepository>()
    CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
        kotlinx.coroutines.delay(10_000L)
        runCatching {
            val pushEnabled = dataStoreManager.getString(DataStoreManager.AI_PUSH_NOTIFICATIONS_ENABLED).first()
            if (pushEnabled == DataStoreManager.FALSE) return@runCatching
            val nowMs = System.currentTimeMillis()
            val lastCheck = dataStoreManager.getString("last_trending_notif_time").first()?.toLongOrNull() ?: 0L
            if (nowMs - lastCheck < 3 * 60 * 60 * 1000L) return@runCatching

            val rec = commonRepository.pickPersonalizedNotificationTrack() ?: return@runCatching
            val track = rec.track
            val artist = track.artists?.joinToString(", ") { it.name }.orEmpty().ifBlank { rec.source }
            val thumb =
                track.thumbnails?.maxByOrNull { it.width.toLong() * it.height.toLong() }?.url
                    ?: track.thumbnails?.lastOrNull()?.url

            desktopNotificationManager.post(
                id = "ai_rec_${track.videoId}",
                title = "Recommended For You: ${track.title}",
                message = "$artist • ${rec.reason}",
            )
            commonRepository.insertNotification(
                NotificationEntity(
                    channelId = track.videoId,
                    thumbnail = thumb,
                    name = track.title,
                    type = NotificationEntity.TYPE_RECOMMENDATION,
                    link = "pulsemusic://watch?v=${track.videoId}",
                    description = "$artist • ${rec.reason}",
                ),
            )
            dataStoreManager.putString("last_trending_notif_time", nowMs.toString())
        }
    }

    val sharedViewModel = getKoin().get<SharedViewModel>()
    DesktopDeepLinkHandler.listener = { intent ->
        sharedViewModel.setIntent(intent)
    }

    return DesktopAppRuntime(
        sharedViewModel = sharedViewModel,
        mediaPlayerHandler = mediaPlayerHandler,
        desktopNotificationManager = desktopNotificationManager,
    )
}

@androidx.compose.runtime.Composable
private fun androidx.compose.ui.window.ApplicationScope.DesktopTrayHost(
    runtime: DesktopAppRuntime,
    isVisible: Boolean,
    appName: String,
    openAppString: String,
    quitAppString: String,
    openMiniPlayer: String,
    closeMiniPlayer: String,
) {
    val nowPlayingData by runtime.sharedViewModel.nowPlayingScreenData.collectAsState()
    val nowPlayingTitle = nowPlayingData.nowPlayingTitle
    val nowPlayingArtist = nowPlayingData.artistName
    val hasTrack = nowPlayingTitle.isNotBlank()
    val trayLabel: (String) -> String = { if (it.length > 40) it.take(39).trimEnd() + "…" else it }
    Tray(
        icon = painterResource(Res.drawable.circle_app_icon),
        tooltip =
            when {
                hasTrack && nowPlayingArtist.isNotBlank() -> "$nowPlayingTitle — $nowPlayingArtist"
                hasTrack -> nowPlayingTitle
                else -> appName
            },
        primaryAction = {
            DesktopRestoreSignal.request()
        },
    ) {
        if (hasTrack) {
            Item(trayLabel(nowPlayingTitle), isEnabled = false)
            if (nowPlayingArtist.isNotBlank()) {
                Item(trayLabel(nowPlayingArtist), isEnabled = false)
            }
            Divider()
        }
        if (!isVisible) {
            Item(openAppString) {
                DesktopRestoreSignal.request()
            }
        }
        if (MiniPlayerManager.isOpen) {
            Item(closeMiniPlayer) {
                MiniPlayerManager.isOpen = false
            }
        } else {
            Item(openMiniPlayer) {
                MiniPlayerManager.isOpen = true
            }
        }
        Divider()
        Item(quitAppString) {
            runtime.mediaPlayerHandler.release()
            exitApplication()
        }
    }
}

private object DesktopRestoreSignal {
    private val _requests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val requests: SharedFlow<Unit> = _requests.asSharedFlow()

    fun request() {
        _requests.tryEmit(Unit)
    }
}
