package com.pulse.music

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import android.content.pm.PackageManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.eygraber.uri.toKmpUriOrNull
import com.manikandan.common.FIRST_TIME_MIGRATION
import com.manikandan.common.SELECTED_LANGUAGE
import com.manikandan.common.STATUS_DONE
import com.manikandan.common.SUPPORTED_LANGUAGE
import com.manikandan.common.SUPPORTED_LOCATION
import com.manikandan.domain.data.model.intent.GenericIntent
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.mediaservice.handler.MediaPlayerHandler
import com.manikandan.domain.mediaservice.handler.ToastType
import com.manikandan.logger.Logger
import com.manikandan.media3.di.setServiceActivitySession
import com.pulse.music.di.viewModelModule
import com.pulse.music.service.update.AppUpdateWorker
import com.pulse.music.service.test.notification.NotificationHandler
import com.pulse.music.service.test.notification.NotifyWork
import com.pulse.music.service.test.notification.TrendingMusicNotificationWorker
import com.pulse.music.utils.ComposeResUtils
import com.pulse.music.utils.VersionManager
import com.pulse.music.viewModel.SharedViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.dsl.module
import org.pulsemusic.crashlytics.pushPlayerError
import pub.devrel.easypermissions.EasyPermissions
import java.util.Locale
import java.util.concurrent.TimeUnit

@Suppress("DEPRECATION")
class PulseMusicActivity : AppCompatActivity(), EasyPermissions.PermissionCallbacks {
    val viewModel: SharedViewModel by inject()
    val mediaPlayerHandler by inject<MediaPlayerHandler>()
    val dataStoreManager: DataStoreManager by inject()

    private var mBound = false
    private var shouldUnbind = false
    private val serviceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(
                name: ComponentName?,
                service: IBinder?,
            ) {
//                mediaPlayerHandler.setActivitySession(this@PulseMusicActivity, PulseMusicActivity::class.java, service)
                setServiceActivitySession(this@PulseMusicActivity, PulseMusicActivity::class.java, service)
                Logger.w("PulseMusicActivity", "onServiceConnected: ")
                mBound = true
                mediaPlayerHandler.ensureSessionActive()
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                Logger.w("PulseMusicActivity", "onServiceDisconnected: ")
                mBound = false
            }

            override fun onBindingDied(name: ComponentName?) {
                Logger.w("PulseMusicActivity", "onBindingDied: rebinding media service")
                mBound = false
                startMusicService()
            }
        }

    override fun onStart() {
        super.onStart()
        if (!mBound) {
            startMusicService()
        } else {
            mediaPlayerHandler.ensureSessionActive()
        }
    }

    override fun onStop() {
        super.onStop()
        // Do not unbind the media service on stop (e.g. screen lock, switching apps).
        // Maintaining the binding preserves process priority across lock/unlock and app switching.
        // The service will be cleanly unbound in onDestroy().
    }

    private fun sanitizeIntentUri(uri: android.net.Uri?): android.net.Uri? {
        if (uri == null) return null
        val scheme = uri.scheme?.lowercase() ?: return null
        return if (scheme in listOf("http", "https", "pulsemusic", "pulsemusic", "vnd.youtube")) {
            uri
        } else {
            Logger.w("PulseMusicActivity", "Rejected untrusted intent URI scheme: $scheme")
            null
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Logger.d("PulseMusicActivity", "onNewIntent: $intent")

        // Snapchat Creative Kit deep-link: pulsemusic://song?videoId=<id>
        // When the user swipes up on the Snap card, Snapchat fires this URI; we translate it to
        // the standard pulsemusic://watch?v=<id> form that SharedViewModel already understands.
        val snapDeepLink = intent.data?.takeIf { (it.scheme == "pulsemusic" || it.scheme == "pulsemusic") && it.host == "song" }
        if (snapDeepLink != null) {
            val videoId = snapDeepLink.getQueryParameter("videoId")
            if (!videoId.isNullOrBlank()) {
                viewModel.setIntent(
                    GenericIntent(
                        action = Intent.ACTION_VIEW,
                        data = "pulsemusic://watch?v=$videoId".toUri().toKmpUriOrNull(),
                        type = null,
                    ),
                )
                return
            }
        }

        val rawData = sanitizeIntentUri(
            intent.data
                ?: intent.getStringExtra(Intent.EXTRA_TEXT)?.toUri()
                ?: intent.getStringExtra("EXTRA_VIDEO_ID")?.let { "pulsemusic://watch?v=$it".toUri() }
        )
        viewModel.setIntent(
            GenericIntent(
                action = intent.action ?: Intent.ACTION_VIEW,
                data = rawData?.toKmpUriOrNull(),
                type = intent.type,
            ),
        )
    }

    @ExperimentalFoundationApi
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching {
            loadKoinModules(
                module {
                    single<AppCompatActivity> { this@PulseMusicActivity }
                },
            )
        }
        VersionManager.initialize()
        if (viewModel.recreateActivity.value || viewModel.isServiceRunning) {
            viewModel.activityRecreateDone()
        } else {
            startMusicService()
        }
        Logger.d("PulseMusicActivity", "onCreate: ")
        val rawData = sanitizeIntentUri(
            intent?.data
                ?: intent?.getStringExtra(Intent.EXTRA_TEXT)?.toUri()
                ?: intent?.getStringExtra("EXTRA_VIDEO_ID")?.let { "pulsemusic://watch?v=$it".toUri() }
        )
        val data = rawData?.toKmpUriOrNull()
        if (data != null) {
            viewModel.setIntent(
                GenericIntent(
                    action = intent.action ?: Intent.ACTION_VIEW,
                    data = data,
                    type = intent.type,
                ),
            )
        }
        Logger.d("Italy", "Key: ${Locale.ITALY.toLanguageTag()}")

        // Perform DataStore migration, locale sync, and location loading off the UI thread
        // so Activity.onCreate reaches first frame immediately.
        lifecycleScope.launch(Dispatchers.IO) {
            if (getString(FIRST_TIME_MIGRATION) != STATUS_DONE) {
                val defaultTag = Locale.getDefault().toLanguageTag()
                Logger.d("Locale Key", "onCreate: $defaultTag")
                if (SUPPORTED_LANGUAGE.codes.contains(defaultTag)) {
                    putString(SELECTED_LANGUAGE, defaultTag)
                    val country = Locale.getDefault().country
                    if (SUPPORTED_LOCATION.items.contains(country) && country != "VN") {
                        putString("location", country)
                    } else {
                        putString("location", "IN")
                    }
                } else {
                    putString(SELECTED_LANGUAGE, "en-US")
                    putString("location", "IN")
                }
                if (getString("location") == null || getString("location") == "VN") {
                    putString("location", "IN")
                }
                val selectedLang = getString(SELECTED_LANGUAGE)
                if (selectedLang != null) {
                    Logger.d("Locale Key", "getString: $selectedLang")
                    withContext(Dispatchers.Main) {
                        val localeList = LocaleListCompat.forLanguageTags(selectedLang)
                        AppCompatDelegate.setApplicationLocales(localeList)
                    }
                    putString(FIRST_TIME_MIGRATION, STATUS_DONE)
                }
            }
            val currentTags = withContext(Dispatchers.Main) {
                AppCompatDelegate.getApplicationLocales().toLanguageTags()
            }
            if (currentTags != getString(SELECTED_LANGUAGE)) {
                Logger.d("Locale Key", "onCreate: $currentTags")
                putString(SELECTED_LANGUAGE, currentTags)
            }
            viewModel.getLocation()
        }

        // Initialize Live Zero-PII App Usage Telemetry session on launch
        runCatching {
            val deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}"
            val osVersion = "Android ${Build.VERSION.RELEASE}"
            val arch = if (Build.SUPPORTED_ABIS.isNotEmpty()) Build.SUPPORTED_ABIS[0] else "arm64-v8a"
            com.manikandan.data.telemetry.PulseTelemetry.trackSession(
                device = deviceModel,
                os = osVersion,
                arch = arch,
                sessionMinutes = 1,
                appVersion = com.manikandan.data.telemetry.PulseTelemetry.APP_VERSION,
            )
        }

        enableEdgeToEdge(
            navigationBarStyle =
                SystemBarStyle.dark(
                    scrim = Color.Transparent.toArgb(),
                ),
            statusBarStyle =
                SystemBarStyle.dark(
                    scrim = Color.Transparent.toArgb(),
                ),
        )
        enableHighestRefreshRate()
        // Update home screen widgets only when widget-visible metadata or transport state actually changes
        lifecycleScope.launch(Dispatchers.Default) {
            launch {
                viewModel.nowPlayingScreenData
                    .map { data ->
                        listOf(data.nowPlayingTitle, data.artistName, data.thumbnailURL, data.isVideo.toString())
                    }
                    .distinctUntilChanged()
                    .collect {
                        com.pulse.music.ui.widget.PulseWidgetUpdater.updateAll(this@PulseMusicActivity)
                    }
            }
            launch {
                viewModel.controllerState
                    .map { cs ->
                        listOf(cs.isPlaying, cs.isLiked, cs.isShuffle, cs.repeatState)
                    }
                    .distinctUntilChanged()
                    .collect {
                        com.pulse.music.ui.widget.PulseWidgetUpdater.updateAll(this@PulseMusicActivity)
                    }
            }
            launch {
                viewModel.availableUpdate
                    .filterNotNull()
                    .distinctUntilChanged { a, b -> a.tagName == b.tagName }
                    .collect { update ->
                        val cleanVersion = update.cleanVersion()
                        if (cleanVersion.isNotBlank() && NotificationHandler.canPostNotification(this@PulseMusicActivity)) {
                            val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull()
                            val downloadUrl = update.getAndroidApkAsset(primaryAbi)?.downloadUrl
                            NotificationHandler.postUpdateAvailableNotification(
                                context = this@PulseMusicActivity,
                                versionName = cleanVersion,
                                downloadUrl = downloadUrl,
                                releaseTitle = update.displayTitle(),
                                releaseNotes = update.formatNotificationSummary(maxLines = 5),
                            )
                        }
                    }
            }
        }

        viewModel.checkIsRestoring()
        // Offload non-critical notification channels & periodic WorkManager scheduling off main thread for fastest app opening speed
        lifecycleScope.launch(Dispatchers.Default) {
            NotificationHandler.createNotificationChannel(this@PulseMusicActivity)
            NotificationHandler.createAppUpdateNotificationChannel(this@PulseMusicActivity)
            NotificationHandler.createTrendingNotificationChannel(this@PulseMusicActivity)

            runCatching {
                val trendingPeriodic =
                    PeriodicWorkRequestBuilder<TrendingMusicNotificationWorker>(
                        4L,
                        TimeUnit.HOURS,
                    ).addTag("Pulse Trending Music Worker")
                        .setConstraints(
                            Constraints.Builder()
                                .setRequiredNetworkType(NetworkType.CONNECTED)
                                .build(),
                        ).build()
                WorkManager.getInstance(this@PulseMusicActivity).enqueueUniquePeriodicWork(
                    "Pulse Trending Music Worker",
                    ExistingPeriodicWorkPolicy.UPDATE,
                    trendingPeriodic,
                )

                val artistRequest =
                    PeriodicWorkRequestBuilder<NotifyWork>(
                        12L,
                        TimeUnit.HOURS,
                    ).addTag("Worker Test")
                        .setConstraints(
                            Constraints
                                .Builder()
                                .setRequiredNetworkType(NetworkType.CONNECTED)
                                .build(),
                        ).build()
                WorkManager.getInstance(this@PulseMusicActivity).enqueueUniquePeriodicWork(
                    "Artist Worker",
                    ExistingPeriodicWorkPolicy.KEEP,
                    artistRequest,
                )
            }.onFailure {
                Logger.w("PulseMusicActivity", "Failed to schedule periodic workers: ${it.message}")
            }
        }

        lifecycleScope.launch {
            runCatching {
                WorkManager.getInstance(this@PulseMusicActivity).cancelUniqueWork("Blog RSS Worker")
            }

            dataStoreManager.autoCheckForUpdates.collect { enabled ->
                if (enabled == DataStoreManager.TRUE) {
                    runCatching {
                        val updateRequest =
                            PeriodicWorkRequestBuilder<AppUpdateWorker>(
                                4L,
                                TimeUnit.HOURS,
                            ).addTag("Pulse App Update Worker")
                                .setConstraints(
                                    Constraints
                                        .Builder()
                                        .setRequiredNetworkType(NetworkType.CONNECTED)
                                        .build(),
                                ).build()
                        WorkManager.getInstance(this@PulseMusicActivity).enqueueUniquePeriodicWork(
                            "Pulse App Update Worker",
                            ExistingPeriodicWorkPolicy.UPDATE,
                            updateRequest,
                        )
                    }
                } else {
                    runCatching {
                        WorkManager.getInstance(this@PulseMusicActivity).cancelUniqueWork("Pulse App Update Worker")
                    }
                }
            }
        }

        // If the user launched the updated app, clear any previous system update notifications
        NotificationHandler.clearUpdateNotifications(this@PulseMusicActivity)

        if (NotificationHandler.canPostNotification(this)) {
            triggerInitialNotifications()
        } else if (!EasyPermissions.hasPermissions(this, Manifest.permission.POST_NOTIFICATIONS)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lifecycleScope.launch(Dispatchers.Default) {
                    val rationale = runCatching {
                        ComposeResUtils.getResString(ComposeResUtils.StringType.NOTIFICATION_REQUEST)
                    }.getOrDefault("This app needs access to notifications to display playback controls.")
                    withContext(Dispatchers.Main) {
                        if (!isFinishing && !isDestroyed) {
                            EasyPermissions.requestPermissions(
                                this@PulseMusicActivity,
                                rationale,
                                1,
                                Manifest.permission.POST_NOTIFICATIONS,
                            )
                        }
                    }
                }
            }
        }

        setContent {
            App(viewModel)
        }
    }

    override fun onDestroy() {
        if (isChangingConfigurations) {
            super.onDestroy()
            return
        }
        val shouldStopMusicService = viewModel.shouldStopMusicService()
        Logger.w("PulseMusicActivity", "onDestroy: Should stop service $shouldStopMusicService")

        if (mBound) {
            try {
                unbindService(serviceConnection)
            } catch (e: Exception) {
                Logger.w("PulseMusicActivity", "Error unbinding service: ${e.message}")
            }
            mBound = false
        }
        if (shouldStopMusicService && isFinishing) {
            viewModel.isServiceRunning = false
        }
        runCatching {
            unloadKoinModules(
                module {
                    single<AppCompatActivity> { this@PulseMusicActivity }
                },
            )
        }
        super.onDestroy()
        Logger.d("PulseMusicActivity", "onDestroy: ")
    }

    override fun onRestart() {
        super.onRestart()
    }

    private fun startMusicService() {
//        mediaPlayerHandler.startMediaService(this, serviceConnection)
        com.manikandan.media3.di
            .startService(this@PulseMusicActivity, serviceConnection)
        mediaPlayerHandler.pushPlayerError = { it ->
            pushPlayerError(it)
        }
        mediaPlayerHandler.showToast = { type ->
            lifecycleScope.launch(Dispatchers.Default) {
                val message = when (type) {
                    is ToastType.ExplicitContent -> {
                        runCatching {
                            ComposeResUtils.getResString(ComposeResUtils.StringType.EXPLICIT_CONTENT_BLOCKED)
                        }.getOrDefault("Explicit content blocked")
                    }

                    is ToastType.PlayerError -> {
                        runCatching {
                            ComposeResUtils.getResString(ComposeResUtils.StringType.TIME_OUT_ERROR, type.error)
                        }.getOrDefault("Playback error: ${type.error}")
                    }

                    is ToastType.HearingHealthBreak -> {
                        "Listening Health: You've been listening for ${type.minutes} minutes. Give your ears a short break."
                    }

                    is ToastType.SaferVolumeLimitActive -> {
                        "Safer Volume Limit active: Volume capped at 75% to protect your hearing."
                    }
                }
                withContext(Dispatchers.Main) {
                    runCatching {
                        viewModel.makeToast(message)
                    }.onFailure {
                        Logger.e("PulseMusicActivity", "Error displaying toast: ${it.message}")
                    }
                }
            }
        }
        viewModel.isServiceRunning = true
        shouldUnbind = true
        Logger.d("Service", "Service started")
    }

    private fun checkForUpdate() {
        viewModel.checkForAppUpdate(silent = true)
    }

    private fun putString(
        key: String,
        value: String,
    ) {
        viewModel.putString(key, value)
    }

    private fun getString(key: String): String? = viewModel.getString(key)

    private fun triggerInitialNotifications() {
        lifecycleScope.launch(Dispatchers.IO) {
            NotificationHandler.createNotificationChannel(this@PulseMusicActivity)
            NotificationHandler.createAppUpdateNotificationChannel(this@PulseMusicActivity)
            NotificationHandler.createTrendingNotificationChannel(this@PulseMusicActivity)

            // Always check for updates in background regardless of notification permission
            viewModel.checkForAppUpdate(silent = true)

            if (!NotificationHandler.canPostNotification(this@PulseMusicActivity)) {
                return@launch
            }

            val lastTrendingNotif = viewModel.getString("last_trending_notif_time")?.toLongOrNull() ?: 0L
            val now = System.currentTimeMillis()
            if (now - lastTrendingNotif > 2 * 60 * 60 * 1000L) {
                val trendingHits = listOf(
                    Triple("Illuminati", "Sushin Shyam", "tOM-nWPcR4U"),
                    Triple("Tauba Tauba", "Karan Aujla", "LK7-_dgAVQE"),
                    Triple("Espresso", "Sabrina Carpenter", "eVli-tstM5E"),
                    Triple("Chuttamalle", "Shilpa Rao & Anirudh Ravichander", "m1qFz4s2qZ8"),
                    Triple("Aasa Kooda", "Sai Abhyankkar", "4y_vA_kQJt8"),
                    Triple("Hukum - Thalaivar Alappara", "Anirudh Ravichander", "1F3HM6353Qc"),
                    Triple("Not Like Us", "Kendrick Lamar", "T6eK-2OQtew"),
                    Triple("Millionaire", "Yo Yo Honey Singh", "XO8wew38VM8"),
                    Triple("Starboy", "The Weeknd ft. Daft Punk", "34Na4j8AVgA"),
                    Triple("Die With A Smile", "Lady Gaga & Bruno Mars", "kPa7bsKwL-8")
                )
                val hit = trendingHits.random()
                NotificationHandler.postTrendingSongNotification(
                    context = this@PulseMusicActivity,
                    title = hit.first,
                    artist = hit.second,
                    videoId = hit.third,
                )
                viewModel.putString("last_trending_notif_time", now.toString())
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        EasyPermissions.onRequestPermissionsResult(requestCode, permissions, grantResults, this)
        if (NotificationHandler.canPostNotification(this)) {
            triggerInitialNotifications()
        }
    }

    override fun onPermissionsGranted(requestCode: Int, perms: List<String>) {
        Logger.i("PulseMusicActivity", "onPermissionsGranted: $perms")
        triggerInitialNotifications()
    }

    override fun onPermissionsDenied(requestCode: Int, perms: List<String>) {
        Logger.w("PulseMusicActivity", "onPermissionsDenied: $perms")
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
    }

    @Suppress("DEPRECATION")
    private fun enableHighestRefreshRate() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        runCatching {
            val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                windowManager?.defaultDisplay
            } ?: return
            val currentMode = activeDisplay.mode ?: return
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: return
            if (bestMode.modeId != currentMode.modeId) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                }
            }
        }
    }
}

// Backward compatibility alias
typealias MainActivity = PulseMusicActivity
