package com.pulse.music.ui.screen.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.pulse.music.ui.component.ExpressiveIndeterminateWavyBar
import com.pulse.music.ui.component.ExpressiveLoadingSpinner
import com.pulse.music.ui.component.ExpressiveWavyProgressBar
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.vector.ImageVector
import com.pulse.music.ui.navigation.destination.home.ListenTogetherDestination
import com.pulse.music.ui.navigation.destination.home.ListenTogetherSettingsDestination
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.eygraber.uri.toKmpUri
import com.manikandan.common.LIMIT_CACHE_SIZE
import com.manikandan.common.QUALITY
import com.manikandan.common.SponsorBlockType
import com.manikandan.common.SUPPORTED_LANGUAGE
import com.manikandan.common.SUPPORTED_LOCATION
import com.manikandan.common.SUPPORTED_MUSIC_LANGUAGE
import com.manikandan.common.VIDEO_QUALITY
import com.manikandan.domain.extension.now
import com.manikandan.domain.data.model.lyrics.RomanizationDictionaryState
import com.manikandan.domain.data.model.lyrics.RomanizationLanguage
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.manager.DataStoreManager.Values.TRUE
import com.manikandan.domain.mediaservice.handler.HearingSafetyStatus
import com.manikandan.domain.repository.ImportProgress
import com.manikandan.domain.utils.LocalResource
import com.manikandan.logger.Logger
import com.pulse.music.Platform
import com.pulse.music.expect.ui.fileSaverResult
import com.pulse.music.expect.ui.isLyricsBlurSupported
import com.pulse.music.expect.ui.isWallpaperDynamicColorSupported
import com.pulse.music.expect.ui.openEqResult
import com.pulse.music.expect.ui.rememberIsDolbyAtmosSupported
import com.pulse.music.expect.ui.WindowsTrustSealSettingsRow
import com.pulse.music.extension.bytesToMB
import com.pulse.music.extension.displayString
import com.pulse.music.extension.isTwoLetterCode
import com.pulse.music.extension.isValidProxyHost
import com.pulse.music.getPlatform
import com.pulse.music.ui.component.ActionButton
import com.pulse.music.ui.component.AmbientThemeGlow
import com.pulse.music.ui.component.pixelVerticalOverscroll
import com.pulse.music.ui.component.CenterLoadingBox
import com.pulse.music.ui.component.DevLogInBottomSheet
import com.pulse.music.ui.component.DevLogInType
import com.pulse.music.ui.component.DiscoveryMixSlider
import com.pulse.music.ui.component.EndOfPage
import com.pulse.music.ui.component.ImportLinkDialog
import com.pulse.music.ui.component.ImportProgressDialog
import com.pulse.music.ui.component.LoadingDialog
import com.pulse.music.ui.component.PixelTonalIconButton
import com.pulse.music.ui.component.PulseSegmentedControl
import com.pulse.music.ui.component.PulseSettingDivider
import com.pulse.music.ui.component.PulseSettingRow
import com.pulse.music.ui.component.PulseSettingsBadge
import com.pulse.music.ui.component.PulseSettingsCard
import com.pulse.music.ui.component.PulseSettingsCategoryStrip
import com.pulse.music.ui.component.PulseSettingsHeader
import com.pulse.music.ui.component.PulseSettingsHeroSummary
import com.pulse.music.ui.component.PulseSettingsSearchBar
import com.pulse.music.ui.component.RippleIconButton
import com.pulse.music.ui.component.getSettingsThemeColors
import com.pulse.music.ui.component.rememberNowPlayingGlowTint
import com.pulse.music.ui.icon.Album
import com.pulse.music.ui.icon.ArrowBackIosNew
import com.pulse.music.ui.icon.ArrowForwardIos
import com.pulse.music.ui.icon.ArrowOutward
import com.pulse.music.ui.icon.AutoGraph
import com.pulse.music.ui.icon.Close
import com.pulse.music.ui.icon.Delete
import com.pulse.music.ui.icon.Download
import com.pulse.music.ui.icon.Edit
import com.pulse.music.ui.icon.Error
import com.pulse.music.ui.icon.FastForward
import com.pulse.music.ui.icon.Fullscreen
import com.pulse.music.ui.icon.GraphicEq
import com.pulse.music.ui.icon.Groups
import com.pulse.music.ui.icon.Headphones
import com.pulse.music.ui.icon.Help
import com.pulse.music.ui.icon.History
import com.pulse.music.ui.icon.Info
import com.pulse.music.ui.icon.Insights
import com.pulse.music.ui.icon.LibraryMusic
import com.pulse.music.ui.icon.LogoDev
import com.pulse.music.ui.icon.Lyrics
import com.pulse.music.ui.icon.Notifications
import com.pulse.music.ui.icon.PauseCircle
import com.pulse.music.ui.icon.PeopleAlt
import com.pulse.music.ui.icon.PersonAdd
import com.pulse.music.ui.icon.PlayArrow
import com.pulse.music.ui.icon.PlayCircle
import com.pulse.music.ui.icon.PlaylistAdd
import com.pulse.music.ui.icon.PushPin
import com.pulse.music.ui.icon.QueueMusic
import com.pulse.music.ui.icon.Search
import com.pulse.music.ui.icon.Sensors
import com.pulse.music.ui.icon.Settings
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.icon.Sort
import com.pulse.music.ui.icon.Speed
import com.pulse.music.ui.icon.Subtitles
import com.pulse.music.ui.icon.SubtitlesOff
import com.pulse.music.ui.icon.Sync
import com.pulse.music.ui.icon.TipsAndUpdates
import com.pulse.music.ui.icon.Tune
import com.pulse.music.ui.icon.Update
import com.pulse.music.ui.icon.VolumeOff
import com.pulse.music.ui.icon.VolumeUp
import com.pulse.music.ui.navigation.destination.home.AnalyticsDestination
import com.pulse.music.ui.navigation.destination.home.CreditDestination
import com.pulse.music.ui.navigation.destination.login.DiscordLoginDestination
import com.pulse.music.ui.navigation.destination.login.LastfmLoginDestination
import com.pulse.music.ui.navigation.destination.login.LoginDestination
import com.pulse.music.ui.navigation.destination.login.SpotifyLoginDestination
import com.pulse.music.ui.theme.PixelTypography
import com.pulse.music.ui.theme.md_theme_dark_primary
import com.pulse.music.ui.theme.parseThemeColorHex
import com.pulse.music.ui.theme.typo
import com.pulse.music.utils.VersionManager
import com.pulse.music.viewModel.ImportViewModel
import com.pulse.music.viewModel.SettingAlertState
import com.pulse.music.viewModel.SettingBasicAlertState
import com.pulse.music.viewModel.SettingsViewModel
import com.pulse.music.viewModel.SharedViewModel
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.ui.compose.ChipColors
import com.mikepenz.aboutlibraries.ui.compose.LibraryDefaults
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.m3.libraryColors
import com.mikepenz.aboutlibraries.ui.compose.produceLibraries
import com.mohamedrejeb.calf.core.ExperimentalCalfApi
import com.mohamedrejeb.calf.io.getPath
import com.mohamedrejeb.calf.picker.FilePickerFileType
import com.mohamedrejeb.calf.picker.FilePickerSelectionMode
import com.mohamedrejeb.calf.picker.rememberFilePickerLauncher
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.rememberHazeState
import com.manikandan.domain.extension.epochMillisToLocalDateTime
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.about_us
import pulsemusic.composeapp.generated.resources.app_name
import pulsemusic.composeapp.generated.resources.audio_delay
import pulsemusic.composeapp.generated.resources.audio_delay_description
import pulsemusic.composeapp.generated.resources.audio_reverb
import pulsemusic.composeapp.generated.resources.audio_reverb_description
import pulsemusic.composeapp.generated.resources.auto_backup
import pulsemusic.composeapp.generated.resources.auto_backup_description
import pulsemusic.composeapp.generated.resources.auto_check_for_update
import pulsemusic.composeapp.generated.resources.auto_check_for_update_description
import pulsemusic.composeapp.generated.resources.cancel
import pulsemusic.composeapp.generated.resources.categories_sponsor_block
import pulsemusic.composeapp.generated.resources.change
import pulsemusic.composeapp.generated.resources.change_language_warning
import pulsemusic.composeapp.generated.resources.checking
import pulsemusic.composeapp.generated.resources.cinematic_audio
import pulsemusic.composeapp.generated.resources.cinematic_audio_description
import pulsemusic.composeapp.generated.resources.clear
import pulsemusic.composeapp.generated.resources.clear_player_cache
import pulsemusic.composeapp.generated.resources.clear_thumbnail_cache
import pulsemusic.composeapp.generated.resources.content_country
import pulsemusic.composeapp.generated.resources.custom_color
import pulsemusic.composeapp.generated.resources.description_and_licenses
import pulsemusic.composeapp.generated.resources.discord_integration
import pulsemusic.composeapp.generated.resources.dolby_atmos
import pulsemusic.composeapp.generated.resources.dolby_atmos_description
import pulsemusic.composeapp.generated.resources.dolby_atmos_unsupported
import pulsemusic.composeapp.generated.resources.download_quality
import pulsemusic.composeapp.generated.resources.enable_sponsor_block
import pulsemusic.composeapp.generated.resources.endless_queue
import pulsemusic.composeapp.generated.resources.equalizer
import pulsemusic.composeapp.generated.resources.github
import pulsemusic.composeapp.generated.resources.intro_login_to_lastfm
import pulsemusic.composeapp.generated.resources.language
import pulsemusic.composeapp.generated.resources.last_checked_at
import pulsemusic.composeapp.generated.resources.lastfm_integration
import pulsemusic.composeapp.generated.resources.limit_player_cache
import pulsemusic.composeapp.generated.resources.log_in_to_discord
import pulsemusic.composeapp.generated.resources.log_in_to_lastfm
import pulsemusic.composeapp.generated.resources.log_out
import pulsemusic.composeapp.generated.resources.log_out_from_discord
import pulsemusic.composeapp.generated.resources.log_out_from_lastfm
import pulsemusic.composeapp.generated.resources.lyrics_romanization
import pulsemusic.composeapp.generated.resources.lyrics_romanization_description
import pulsemusic.composeapp.generated.resources.lyrics_style
import pulsemusic.composeapp.generated.resources.lyrics_style_apple_music
import pulsemusic.composeapp.generated.resources.lyrics_style_classic
import pulsemusic.composeapp.generated.resources.now_playing_style
import pulsemusic.composeapp.generated.resources.now_playing_style_apple_music
import pulsemusic.composeapp.generated.resources.now_playing_style_m3_expressive
import pulsemusic.composeapp.generated.resources.now_playing_style_spotify
import pulsemusic.composeapp.generated.resources.play_explicit_content
import pulsemusic.composeapp.generated.resources.play_explicit_content_description
import pulsemusic.composeapp.generated.resources.quality
import pulsemusic.composeapp.generated.resources.requires_android_12
import pulsemusic.composeapp.generated.resources.rich_presence_info
import pulsemusic.composeapp.generated.resources.skip_silent
import pulsemusic.composeapp.generated.resources.sponsorBlock
import pulsemusic.composeapp.generated.resources.update_channel
import pulsemusic.composeapp.generated.resources.romanization_belarusian
import pulsemusic.composeapp.generated.resources.romanization_bulgarian
import pulsemusic.composeapp.generated.resources.romanization_chinese
import pulsemusic.composeapp.generated.resources.romanization_hindi
import pulsemusic.composeapp.generated.resources.romanization_japanese
import pulsemusic.composeapp.generated.resources.romanization_japanese_dict_downloading
import pulsemusic.composeapp.generated.resources.romanization_japanese_dict_failed
import pulsemusic.composeapp.generated.resources.romanization_korean
import pulsemusic.composeapp.generated.resources.romanization_kyrgyz
import pulsemusic.composeapp.generated.resources.romanization_macedonian
import pulsemusic.composeapp.generated.resources.romanization_punjabi
import pulsemusic.composeapp.generated.resources.romanization_russian
import pulsemusic.composeapp.generated.resources.romanization_serbian
import pulsemusic.composeapp.generated.resources.romanization_ukrainian
import pulsemusic.composeapp.generated.resources.save
import pulsemusic.composeapp.generated.resources.settings
import pulsemusic.composeapp.generated.resources.theme
import pulsemusic.composeapp.generated.resources.theme_mode_dark
import pulsemusic.composeapp.generated.resources.theme_mode_light
import pulsemusic.composeapp.generated.resources.theme_mode_system
import pulsemusic.composeapp.generated.resources.third_party_libraries
import pulsemusic.composeapp.generated.resources.warning
import pulsemusic.composeapp.generated.resources.youtube_account

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalCoilApi::class,
    ExperimentalHazeMaterialsApi::class,
    FormatStringsInDatetimeFormats::class,
    ExperimentalCalfApi::class,
)
@Composable
fun SettingScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    viewModel: SettingsViewModel = koinViewModel(),
    sharedViewModel: SharedViewModel = koinInject(),
) {
    val platformContext = LocalPlatformContext.current
    val pl = com.mohamedrejeb.calf.core.LocalPlatformContext.current
    val localDensity = LocalDensity.current
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()

    // Backup and restore
    val formatter = LocalDateTime.Format {
        byUnicodePattern("yyyyMMddHHmmss")
    }
    val appName = stringResource(Res.string.app_name)

    val backupLauncher =
        fileSaverResult(
            "${appName}_${now().format(formatter)}.backup",
            "application/octet-stream",
        ) { uri ->
            uri?.let { viewModel.backup(it.toKmpUri()) }
        }

    val restoreLauncher =
        rememberFilePickerLauncher(
            type = FilePickerFileType.All,
            selectionMode = FilePickerSelectionMode.Single,
        ) { file ->
            file.firstOrNull()?.getPath(pl)?.toKmpUri()?.let {
                viewModel.restore(it)
            }
        }

    val importViewModel: ImportViewModel = koinViewModel()
    val importState by importViewModel.importState.collectAsStateWithLifecycle()
    var showImportLinkDialog by remember { mutableStateOf(false) }

    // Equalizer
    val resultLauncher = openEqResult(viewModel.getAudioSessionId())

    // Core States from ViewModels
    val language by viewModel.language.collectAsStateWithLifecycle()
    val location by viewModel.location.collectAsStateWithLifecycle()
    val musicLanguage by viewModel.musicLanguage.collectAsStateWithLifecycle()
    val quality by viewModel.quality.collectAsStateWithLifecycle()
    val downloadQuality by viewModel.downloadQuality.collectAsStateWithLifecycle()
    val autoDownloadLikedSongs by viewModel.autoDownloadLikedSongs.collectAsStateWithLifecycle()
    val playVideo by remember { viewModel.playVideoInsteadOfAudio.map { it == TRUE } }.collectAsStateWithLifecycle(initialValue = false)
    val normalizeVolume by remember { viewModel.normalizeVolume.map { it == TRUE } }.collectAsStateWithLifecycle(initialValue = false)
    val skipSilent by remember { viewModel.skipSilent.map { it == TRUE } }.collectAsStateWithLifecycle(initialValue = false)
    val killServiceOnExit by remember { viewModel.killServiceOnExit.map { it == TRUE } }.collectAsStateWithLifecycle(initialValue = true)
    val mainLyricsProvider by viewModel.mainLyricsProvider.collectAsStateWithLifecycle()
    val spotifyLoggedIn by viewModel.spotifyLogIn.collectAsStateWithLifecycle()
    val spotifyAccountName by viewModel.spotifyAccountName.collectAsStateWithLifecycle(initialValue = "")
    val spotifyCanvas by viewModel.spotifyCanvas.collectAsStateWithLifecycle()
    val amAnimatedArtwork by viewModel.amAnimatedArtwork.collectAsStateWithLifecycle()
    val playerCache by viewModel.cacheSize.collectAsStateWithLifecycle()
    val thumbnailCache by viewModel.thumbCacheSize.collectAsStateWithLifecycle()
    val limitPlayerCache by viewModel.playerCacheLimit.collectAsStateWithLifecycle()
    val fraction by viewModel.fraction.collectAsStateWithLifecycle()
    val lastCheckUpdate by viewModel.lastCheckForUpdate.collectAsStateWithLifecycle()
    val enableLiquidGlass by viewModel.enableLiquidGlass.collectAsStateWithLifecycle()
    val themeMode by sharedViewModel.getThemeMode().collectAsStateWithLifecycle(DataStoreManager.THEME_MODE_LIGHT)
    val themeColorSource by sharedViewModel.getThemeColorSource().collectAsStateWithLifecycle(DataStoreManager.THEME_COLOR_DEFAULT)
    val customThemeColorHex by sharedViewModel.getCustomThemeColor().collectAsStateWithLifecycle(DataStoreManager.DEFAULT_THEME_COLOR_HEX)
    val nowPlayingStyle by sharedViewModel.getNowPlayingStyle().collectAsStateWithLifecycle(DataStoreManager.NOW_PLAYING_STYLE_VIBRANT_EXPRESSIVE)
    val ambientModeSetting by sharedViewModel.getAmbientMode().collectAsStateWithLifecycle(DataStoreManager.TRUE)
    val lyricsStyle by sharedViewModel.getLyricsStyle().collectAsStateWithLifecycle(DataStoreManager.LYRICS_STYLE_CLASSIC)
    val romanizationStored by sharedViewModel.getRomanizationLanguages().collectAsStateWithLifecycle("")
    val japaneseDictionaryState by viewModel.japaneseDictionaryState.collectAsStateWithLifecycle()
    val cinematicAudioEnabled by viewModel.cinematicAudioEnabled.collectAsStateWithLifecycle()
    val dolbyAtmosEnabled by viewModel.dolbyAtmosEnabled.collectAsStateWithLifecycle()
    val isDolbyAtmosSupported = rememberIsDolbyAtmosSupported()
    val lastfmLoggedIn by viewModel.lastfmLoggedIn.collectAsStateWithLifecycle()
    val lastfmUsername by viewModel.lastfmUsername.collectAsStateWithLifecycle()
    val lastfmScrobbleEnabled by viewModel.lastfmScrobbleEnabled.collectAsStateWithLifecycle()
    val discordLoggedIn by viewModel.discordLoggedIn.collectAsStateWithLifecycle()
    val richPresenceEnabled by viewModel.richPresenceEnabled.collectAsStateWithLifecycle()
    val crossfadeEnabled by viewModel.crossfadeEnabled.collectAsStateWithLifecycle()
    val crossfadeDuration by viewModel.crossfadeDuration.collectAsStateWithLifecycle()
    val crossfadeDjMode by viewModel.crossfadeDjMode.collectAsStateWithLifecycle()
    val crossfadeSkipAlbum by viewModel.crossfadeSkipAlbum.collectAsStateWithLifecycle()
    val endlessQueue by viewModel.endlessQueue.collectAsStateWithLifecycle()
    val explicitContentEnabled by viewModel.explicitContentEnabled.collectAsStateWithLifecycle()
    val sponsorBlockEnabled by viewModel.sponsorBlockEnabled.collectAsStateWithLifecycle()
    val sponsorBlockCategories by viewModel.sponsorBlockCategories.collectAsStateWithLifecycle()
    val delayEnabled by viewModel.delayEnabled.collectAsStateWithLifecycle()
    val reverbEnabled by viewModel.reverbEnabled.collectAsStateWithLifecycle()
    val autoBackupEnabled by viewModel.autoBackupEnabled.collectAsStateWithLifecycle()
    val autoBackupFrequency by viewModel.autoBackupFrequency.collectAsStateWithLifecycle()
    val autoCheckUpdate by viewModel.autoCheckUpdate.collectAsStateWithLifecycle()
    val updateChannel by viewModel.updateChannel.collectAsStateWithLifecycle()
    val backupDownloaded by viewModel.backupDownloaded.collectAsStateWithLifecycle()
    val translationLanguage by viewModel.translationLanguage.collectAsStateWithLifecycle()
    val loggedInState by viewModel.loggedIn.collectAsStateWithLifecycle()

    val listeningHealthEnabled by viewModel.listeningHealthEnabled.collectAsStateWithLifecycle()
    val saferVolumeLimitEnabled by viewModel.saferVolumeLimitEnabled.collectAsStateWithLifecycle()
    val breakReminderMinutes by viewModel.breakReminderMinutes.collectAsStateWithLifecycle()
    val healthState by viewModel.listeningHealthState.collectAsStateWithLifecycle()
    val discoveryRatio by viewModel.discoveryRatio.collectAsStateWithLifecycle()
    val aiProvider by viewModel.aiProvider.collectAsStateWithLifecycle()
    val aiRecommendationsEnabled by viewModel.aiRecommendationsEnabled.collectAsStateWithLifecycle()
    val aiPushNotificationsEnabled by viewModel.aiPushNotificationsEnabled.collectAsStateWithLifecycle()

    val isCheckingUpdate by sharedViewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val availableUpdate by sharedViewModel.availableUpdate.collectAsStateWithLifecycle()
    val updateDownloadState by sharedViewModel.updateDownloadState.collectAsStateWithLifecycle()
    val dataStoreManager: DataStoreManager = koinInject()
    val ytAccountName by remember { dataStoreManager.getString("AccountName") }.collectAsStateWithLifecycle(initialValue = null)
    val ytCookie by remember { dataStoreManager.cookie }.collectAsStateWithLifecycle(initialValue = "")
    val profileName by dataStoreManager.profileName.collectAsStateWithLifecycle(initialValue = "")

    val isYouTubeSignedIn = (loggedInState == DataStoreManager.TRUE || !ytAccountName.isNullOrBlank() || ytCookie.isNotEmpty())

    // Local UI States (Screenshot Parity)
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val outputPrecision by viewModel.outputPrecision.collectAsStateWithLifecycle()
    val preferUsbDac by viewModel.preferUsbDac.collectAsStateWithLifecycle()
    val legacyMesh by viewModel.legacyMesh.collectAsStateWithLifecycle()
    val playAnimOverCellular by viewModel.playAnimOverCellular.collectAsStateWithLifecycle()
    val blurLyricsPref by remember { dataStoreManager.getString("blur_lyrics") }.collectAsStateWithLifecycle(initialValue = "true")
    val blurLyricsEnabled = blurLyricsPref != "false"
    val primaryMusicSource by remember { dataStoreManager.primaryMusicSource }.collectAsStateWithLifecycle(initialValue = DataStoreManager.MUSIC_SOURCE_AUTO)
    val highPerformanceMode by viewModel.highPerformanceMode.collectAsStateWithLifecycle()
    val skipStartupSplash by viewModel.skipStartupSplash.collectAsStateWithLifecycle()
    val memorySaverMode by viewModel.memorySaverMode.collectAsStateWithLifecycle()
    val reduceAnimations by viewModel.reduceAnimations.collectAsStateWithLifecycle()
    val restoreQueueOnStartup by viewModel.restoreQueueOnStartup.collectAsStateWithLifecycle()
    var filterNonMusicAudio by rememberSaveable { mutableStateOf(true) }
    val playNextOnSwipe by viewModel.playNextOnSwipe.collectAsStateWithLifecycle()
    val dontRepeatSongsSession by viewModel.dontRepeatSongsSession.collectAsStateWithLifecycle()
    val stopOnCloseRecents by viewModel.stopOnCloseRecents.collectAsStateWithLifecycle()
    val hideVolumeBar by viewModel.hideVolumeBar.collectAsStateWithLifecycle()
    val hideSongStatus by viewModel.hideSongStatus.collectAsStateWithLifecycle()
    val analyticsEnabled by viewModel.analyticsEnabled.collectAsStateWithLifecycle()
    val dailyAnalyticsEnabled by viewModel.dailyAnalyticsEnabled.collectAsStateWithLifecycle()
    var showImportPlaylistDialog by rememberSaveable { mutableStateOf(false) }

    var showYouTubeAccountDialog by rememberSaveable { mutableStateOf(false) }
    var showSpotifyAccountDialog by rememberSaveable { mutableStateOf(false) }
    var showDevLoginSheet by rememberSaveable { mutableStateOf(false) }
    var showColorPickerDialog by rememberSaveable { mutableStateOf(false) }
    var showThirdPartyLibraries by rememberSaveable { mutableStateOf(false) }
    var showAudioSourcesDialog by rememberSaveable { mutableStateOf(false) }
    var showLocalFolderDialog by rememberSaveable { mutableStateOf(false) }
    var showSoundEffectsDialog by rememberSaveable { mutableStateOf(false) }

    val strChange = stringResource(Res.string.change)
    val strCancel = stringResource(Res.string.cancel)
    val strQuality = stringResource(Res.string.quality)
    val strDownloadQuality = stringResource(Res.string.download_quality)
    val strTheme = stringResource(Res.string.theme)
    val strNowPlayingStyle = stringResource(Res.string.now_playing_style)
    val strLyricsStyle = stringResource(Res.string.lyrics_style)
    val strLimitPlayerCache = stringResource(Res.string.limit_player_cache)
    val strLanguage = stringResource(Res.string.language)
    val strWarning = stringResource(Res.string.warning)
    val strChangeLanguageWarning = stringResource(Res.string.change_language_warning)
    val strContentCountry = stringResource(Res.string.content_country)

    LaunchedEffect(true) {
        viewModel.getData()
        viewModel.getAllGoogleAccount()
        viewModel.getThumbCacheSize(platformContext)
    }

    val checkingString = stringResource(Res.string.checking)
    val lastCheckedTemplate = stringResource(Res.string.last_checked_at)
    val lastCheckLong = remember(lastCheckUpdate) { lastCheckUpdate?.toLongOrNull() ?: 0L }
    val lastCheckFormatter = remember {
        LocalDateTime.Format {
            byUnicodePattern("yyyy-MM-dd HH:mm:ss")
        }
    }
    val formattedDate = remember(lastCheckLong) {
        if (lastCheckLong > 0L) {
            try {
                epochMillisToLocalDateTime(lastCheckLong).format(lastCheckFormatter)
            } catch (e: Exception) {
                ""
            }
        } else {
            ""
        }
    }

    val checkForUpdateSubtitle = remember(isCheckingUpdate, formattedDate, checkingString, lastCheckedTemplate) {
        if (isCheckingUpdate) {
            checkingString
        } else if (formattedDate.isNotEmpty()) {
            try {
                lastCheckedTemplate.replace("%1" + "$" + "s", formattedDate)
            } catch (e: Exception) {
                "Last checked: $formattedDate"
            }
        } else {
            "Version ${VersionManager.getVersionName()} Build ${VersionManager.getVersionCode()} · Owned and developed by Manikandan"
        }
    }

    val requiresAndroid12 = " (" + stringResource(Res.string.requires_android_12) + ")"
    val themeModeLabels = listOf(
        DataStoreManager.THEME_MODE_SYSTEM to stringResource(Res.string.theme_mode_system),
        DataStoreManager.THEME_MODE_DARK to "Dark (AMOLED)",
        DataStoreManager.THEME_MODE_LIGHT to "Light (Pure White)",
    )
    val currentThemeSubtitle = when (themeMode) {
        DataStoreManager.THEME_MODE_LIGHT -> "100% Pure White · Chocolate Truffle accents"
        DataStoreManager.THEME_MODE_SYSTEM -> stringResource(Res.string.theme_mode_system)
        else -> "True AMOLED Black (#000000) · Chocolate Truffle accents"
    }
    val currentThemeTrailing = when (themeMode) {
        DataStoreManager.THEME_MODE_LIGHT -> "White"
        DataStoreManager.THEME_MODE_SYSTEM -> "System"
        else -> "AMOLED"
    }
    val nowPlayingStyleLabels = listOf(
        DataStoreManager.NOW_PLAYING_STYLE_BITCHORD to "Pulse Dynamic Neon (Ultra-Smooth)",
        DataStoreManager.NOW_PLAYING_STYLE_VIBRANT_EXPRESSIVE to "Vibrant Expressive (Moving Ambient Light)",
        DataStoreManager.NOW_PLAYING_STYLE_M3_EXPRESSIVE to stringResource(Res.string.now_playing_style_m3_expressive),
        DataStoreManager.NOW_PLAYING_STYLE_SPOTIFY to stringResource(Res.string.now_playing_style_spotify),
        DataStoreManager.NOW_PLAYING_STYLE_APPLE_MUSIC to stringResource(Res.string.now_playing_style_apple_music) + requiresAndroid12,
    )
    val lyricsStyleLabels = listOf(
        DataStoreManager.LYRICS_STYLE_CLASSIC to stringResource(Res.string.lyrics_style_classic),
        DataStoreManager.LYRICS_STYLE_PULSE_NEON to "Pulse Modern (Instant Line Sync)",
        DataStoreManager.LYRICS_STYLE_APPLE_MUSIC to stringResource(Res.string.lyrics_style_apple_music) + requiresAndroid12,
    )

    fun matchesSearch(vararg texts: String?): Boolean {
        if (searchQuery.isBlank()) return true
        val q = searchQuery.trim().lowercase()
        return texts.any { it?.lowercase()?.contains(q) == true }
    }

    val settingsColors = getSettingsThemeColors()
    var selectedCategory by rememberSaveable { mutableStateOf(SettingCategory.ALL) }
    val settingListState = rememberLazyListState()
    val isSearching = searchQuery.isNotBlank()

    fun shouldShowCategory(category: SettingCategory): Boolean =
        isSearching || selectedCategory == SettingCategory.ALL || selectedCategory == category

    val matchAccounts = matchesSearch("YouTube", "Sign in", "Login", "Logout", "Sign out", "Account & integrations", "Listen together", "Room Settings", "Spotify", "Last.fm", "Discord", "Rich Presence", "Scrobble", profileName, ytAccountName, spotifyAccountName, lastfmUsername)
    val matchAudioQuality = matchesSearch("Sources", "JioSaavn", "Streaming quality", "Audio quality", "Dolby Atmos", "Studio EQ", "Equalizer", "Parametric", "Spatial 8D", "Cinematic", "Delay", "Echo", "Reverb", "Output precision", "USB DAC", quality)
    val matchListenHealthy = matchesSearch("Listen Healthy", "Hearing Safety", "Ear Care", "Volume Limit", "Break Reminder", "Safe", "Health")
    val matchPlayback = matchesSearch("Prefer music-only version", "Loudness normalization", "Crossfade", "Automix", "Album", "Endless queue", "Skip silent", "Explicit", "SponsorBlock", "Playback")
    val matchDiscovery = matchesSearch("Discovery", "Song Discovery", "Explore", "Familiar", "Radio", "Smart Mix", "Discover", "AI", "Groq", "Gemini", "OpenAI", "Recommendations", "Push notifications", "Listening history")
    val matchMisc = matchesSearch("Miscellaneous", "Behavior", "Play next on swipe", "Don't repeat songs in current session", "Restore queue", "Startup", "Stop music on close from recents", "Hide volume bar", "Hide Song Status", "Analytics")
    val matchAppearance = matchesSearch("Appearance", "Now playing style", "Liquid Glass", "Legacy mesh gradient", "Animated cover art", "Spotify Canvas", "Theme", "Ambient", "AMOLED", "White", "Accent")
    val matchLyrics = matchesSearch("Lyrics", "Blur unfocused lyrics", "Lyrics sources", "Translation language", "Romanization", "YouTube Captions", "Better Lyrics", "BiniLyrics", "LRCLIB")
    val matchPerformance = matchesSearch("High performance mode", "Performance", "Smoothness", "Instant launch", "Startup splash", "Memory saver", "Low RAM", "Reduce animations", "Motion")
    val matchDownloads = matchesSearch("Download quality", "Auto-download liked songs", "Export compatible downloads", "Downloads")
    val matchLocalMusic = matchesSearch("Local music", "Local music folder", "Filter non-music audio")
    val matchStorage = matchesSearch("Storage", "Song cache limit", "Clear song cache", "Clear image cache", "Optimize RAM", "Free memory", "Trim")
    val matchData = matchesSearch("Your Data", "Replay", "Daily Analytics", "Import playlist", "Auto backup", "Export data", "Import data", "Analytics", "Crash")
    val matchLanguage = matchesSearch("Language", "App language", "Content country", language, location)
    val matchAdvanced = matchesSearch("Advanced", "Equalizer", "Cinematic Audio", "About Pulse Music", "Check for updates", "Automatic check", "Update channel", "Licenses", "Privacy")

    val hasVisibleMatch =
        (shouldShowCategory(SettingCategory.ACCOUNTS) && matchAccounts) ||
            (shouldShowCategory(SettingCategory.AUDIO) && (matchAudioQuality || matchListenHealthy)) ||
            (shouldShowCategory(SettingCategory.PLAYBACK) && (matchPlayback || matchDiscovery || matchMisc)) ||
            (shouldShowCategory(SettingCategory.APPEARANCE) && (matchAppearance || matchLyrics || matchPerformance)) ||
            (shouldShowCategory(SettingCategory.STORAGE) && (matchDownloads || matchLocalMusic || matchStorage)) ||
            (shouldShowCategory(SettingCategory.DATA) && matchData) ||
            (shouldShowCategory(SettingCategory.SYSTEM) && (matchLanguage || matchAdvanced))

    LaunchedEffect(selectedCategory) {
        if (!isSearching) {
            settingListState.scrollToItem(0)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(settingsColors.screenBackground),
    ) {
        val isWide = maxWidth >= 880.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // BOARDUI SIDEBAR RAIL ON WIDE SCREENS (Tablet / Desktop)
            if (isWide) {
                Column(
                    modifier = Modifier
                        .width(284.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(
                            top = innerPadding.calculateTopPadding() + 14.dp,
                            bottom = innerPadding.calculateBottomPadding() + 18.dp,
                            start = 16.dp,
                            end = 16.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PixelTonalIconButton(
                            icon = PulseIcons.ArrowBackIosNew,
                            contentDescription = "Back",
                            onClick = { navController.navigateUp() },
                        )
                        Column {
                            Text(
                                text = "PULSE CONTROL",
                                style = PixelTypography.eyebrow(),
                            )
                            Text(
                                text = stringResource(Res.string.settings),
                                style = PixelTypography.sectionTitle().copy(fontSize = 22.sp),
                            )
                        }
                    }

                    PulseSettingsSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        SettingCategory.entries.forEach { category ->
                            val selected = !isSearching && category == selectedCategory
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                onClick = {
                                    searchQuery = ""
                                    selectedCategory = category
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = category.icon,
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = category.label,
                                            style = typo().titleSmall.copy(
                                                fontSize = 14.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = category.subtitle,
                                            style = typo().bodySmall.copy(
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(settingsColors.cardBorder),
                )
            }

            // MAIN SETTINGS WORKSPACE (SINGLE PARAMETERIZED LAZYCOLUMN)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    state = settingListState,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        bottom = innerPadding.calculateBottomPadding() + 40.dp,
                    ),
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 800.dp)
                        .fillMaxWidth()
                        .pixelVerticalOverscroll(),
                ) {
                    if (!isWide) {
                        // COMPACT HEADER: Back, Settings Hero Headline, Search Bar & Interactive Category Pills
                        item(key = "compact_header_section") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        PixelTonalIconButton(
                                            icon = PulseIcons.ArrowBackIosNew,
                                            contentDescription = "Back",
                                            onClick = { navController.navigateUp() },
                                        )
                                        Column {
                                            Text(
                                                text = "PREFERENCES",
                                                style = PixelTypography.eyebrow(),
                                            )
                                            Text(
                                                text = stringResource(Res.string.settings),
                                                style = PixelTypography.heroTitle().copy(fontSize = 28.sp),
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        border = BorderStroke(1.dp, settingsColors.cardBorder),
                                        onClick = { navController.navigate(ListenTogetherSettingsDestination) },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = PulseIcons.Tune,
                                                contentDescription = "Room Settings",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "Rooms",
                                                style = typo().labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            )
                                        }
                                    }
                                }

                                PulseSettingsSearchBar(
                                    query = searchQuery,
                                    onQueryChange = { searchQuery = it },
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                PulseSettingsCategoryStrip(
                                    categories = SettingCategory.entries,
                                    selectedCategory = if (isSearching) SettingCategory.ALL else selectedCategory,
                                    labelOf = { it.label },
                                    iconOf = { it.icon },
                                    onSelect = {
                                        searchQuery = ""
                                        selectedCategory = it
                                    },
                                )
                            }
                        }
                    } else {
                        // WIDE CATEGORY HEADER
                        item(key = "wide_category_banner") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = if (isSearching) "SEARCH RESULTS" else selectedCategory.label.uppercase(),
                                    style = PixelTypography.eyebrow(),
                                )
                                Text(
                                    text = if (isSearching) "Matching \"$searchQuery\"" else selectedCategory.subtitle,
                                    style = PixelTypography.sectionTitle().copy(fontSize = 22.sp),
                                )
                            }
                        }
                    }

                    // BOARDUI SUMMARY HERO (Shown on All / Accounts when not actively searching)
                    if (!isSearching && (selectedCategory == SettingCategory.ALL || selectedCategory == SettingCategory.ACCOUNTS)) {
                        item(key = "settings_hero_summary") {
                            Spacer(Modifier.height(14.dp))
                            PulseSettingsHeroSummary(
                                displayName = profileName.trim().ifEmpty { ytAccountName?.trim().orEmpty() },
                                isYouTubeConnected = isYouTubeSignedIn,
                                isSpotifyConnected = spotifyLoggedIn,
                                qualityLabel = quality ?: "Lossless",
                                themeLabel = currentThemeTrailing,
                                cacheSummary = "${playerCache.bytesToMB()} MB",
                                onOpenListenTogether = { navController.navigate(ListenTogetherDestination) },
                                onOpenListenTogetherSettings = { navController.navigate(ListenTogetherSettingsDestination) },
                            )
                        }
                    }

                    if (isSearching && !hasVisibleMatch) {
                        item(key = "no_search_results") {
                            Spacer(Modifier.height(20.dp))
                            PulseSettingsCard {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = PulseIcons.Search,
                                        contentDescription = null,
                                        tint = settingsColors.iconTint,
                                        modifier = Modifier.size(32.dp),
                                    )
                                    Text(
                                        text = "No matching preferences",
                                        style = PixelTypography.sectionTitle(),
                                    )
                                    Text(
                                        text = "Nothing matched \"$searchQuery\". Try searching for Audio, EQ, Lyrics, Theme, or Backup.",
                                        style = typo().bodySmall.copy(color = settingsColors.subtitleText),
                                        textAlign = TextAlign.Center,
                                    )
                                    TextButton(onClick = { searchQuery = "" }) {
                                        Text("Clear Search")
                                    }
                                }
                            }
                        }
                    }

                    // 1. ACCOUNTS & LISTEN TOGETHER
                    if (shouldShowCategory(SettingCategory.ACCOUNTS) && matchAccounts) {
                        item(key = "card_account") {
                            PulseSettingsHeader(title = "ACCOUNTS & SOCIAL ROOMS")
                            PulseSettingsCard {
                                if (!isYouTubeSignedIn) {
                                    PulseSettingRow(
                                        title = "YouTube Login",
                                        subtitle = "Sign in to YouTube Music to access your playlists, liked music, and subscriptions",
                                        leadingIcon = PulseIcons.PlayArrow,
                                        trailingText = "Log In",
                                        showChevron = true,
                                        onClick = { navController.navigate(LoginDestination) },
                                    )
                                } else {
                                    PulseSettingRow(
                                        title = if (!ytAccountName.isNullOrBlank()) "YouTube: $ytAccountName" else "YouTube Account",
                                        subtitle = "Connected to YouTube Music • Tap to switch account",
                                        leadingIcon = PulseIcons.PlayArrow,
                                        badgeText = "ACTIVE",
                                        showChevron = true,
                                        onClick = { showYouTubeAccountDialog = true },
                                    )
                                    PulseSettingDivider()
                                    PulseSettingRow(
                                        title = "YouTube Logout",
                                        subtitle = "Sign out of your connected YouTube Music account",
                                        leadingIcon = PulseIcons.Close,
                                        badgeText = "Log Out",
                                        badgeBg = Color(0x22EF4444),
                                        badgeTextColor = Color(0xFFEF4444),
                                        iconContainerColor = Color(0x1AEF4444),
                                        iconTintOverride = Color(0xFFEF4444),
                                        onClick = {
                                            viewModel.confirmLogOut("YouTube Logout") {
                                                viewModel.logOutAllYouTube()
                                                sharedViewModel.makeToast("Signed out from YouTube")
                                            }
                                        },
                                    )
                                }
                                PulseSettingDivider()
                                if (!spotifyLoggedIn) {
                                    PulseSettingRow(
                                        title = "Spotify Login",
                                        subtitle = "Connect your Spotify account for playlists, trending songs, listening history, and Canvas",
                                        leadingIcon = PulseIcons.GraphicEq,
                                        trailingText = "Log In",
                                        showChevron = true,
                                        onClick = { navController.navigate(SpotifyLoginDestination) },
                                    )
                                } else {
                                    PulseSettingRow(
                                        title = if (spotifyAccountName.isNotBlank()) "Spotify: $spotifyAccountName" else "Spotify Account",
                                        subtitle = "Connected to Spotify • Playlists, history & Canvas active",
                                        leadingIcon = PulseIcons.GraphicEq,
                                        badgeText = "ACTIVE",
                                        showChevron = true,
                                        onClick = { showSpotifyAccountDialog = true },
                                    )
                                    PulseSettingDivider()
                                    PulseSettingRow(
                                        title = "Spotify Logout",
                                        subtitle = "Sign out of Spotify and clear synced session data",
                                        leadingIcon = PulseIcons.Close,
                                        badgeText = "Log Out",
                                        badgeBg = Color(0x22EF4444),
                                        badgeTextColor = Color(0xFFEF4444),
                                        iconContainerColor = Color(0x1AEF4444),
                                        iconTintOverride = Color(0xFFEF4444),
                                        onClick = {
                                            viewModel.confirmLogOut("Spotify Logout") {
                                                viewModel.setSpotifyLogIn(false)
                                                sharedViewModel.makeToast("Signed out from Spotify")
                                            }
                                        },
                                    )
                                }
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Account & integrations",
                                    subtitle = if (isYouTubeSignedIn) "YouTube Music connected • Tap for cookie login" else "Manage YouTube and external streaming sources",
                                    leadingIcon = PulseIcons.PersonAdd,
                                    showChevron = true,
                                    onClick = { showDevLoginSheet = true },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Listen Together",
                                    subtitle = "Share a room code and stream in real-time sync with friends",
                                    leadingIcon = PulseIcons.Groups,
                                    badgeText = "LIVE",
                                    showChevron = true,
                                    onClick = { navController.navigate(ListenTogetherDestination) },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Listen Together Settings",
                                    subtitle = "Custom sync server URL, auto-approve joins & name blocklist",
                                    leadingIcon = PulseIcons.Tune,
                                    showChevron = true,
                                    onClick = { navController.navigate(ListenTogetherSettingsDestination) },
                                )
                                PulseSettingDivider()
                                if (!discordLoggedIn) {
                                    PulseSettingRow(
                                        title = stringResource(Res.string.discord_integration),
                                        subtitle = stringResource(Res.string.rich_presence_info),
                                        leadingIcon = PulseIcons.Sensors,
                                        trailingText = stringResource(Res.string.log_in_to_discord),
                                        showChevron = true,
                                        onClick = { navController.navigate(DiscordLoginDestination) },
                                    )
                                } else {
                                    PulseSettingRow(
                                        title = stringResource(Res.string.discord_integration),
                                        subtitle = stringResource(Res.string.rich_presence_info),
                                        leadingIcon = PulseIcons.Sensors,
                                        switchState = (richPresenceEnabled to { viewModel.setDiscordRichPresenceEnabled(it) }),
                                    )
                                    PulseSettingDivider()
                                    PulseSettingRow(
                                        title = stringResource(Res.string.log_out_from_discord),
                                        subtitle = "Clear your stored Discord RPC token",
                                        leadingIcon = PulseIcons.Close,
                                        iconContainerColor = Color(0x1AEF4444),
                                        iconTintOverride = Color(0xFFEF4444),
                                        onClick = {
                                            viewModel.confirmLogOut("Discord Logout") {
                                                viewModel.logOutDiscord()
                                            }
                                        },
                                    )
                                }
                                if (viewModel.lastfmAvailable) {
                                    PulseSettingDivider()
                                    if (!lastfmLoggedIn) {
                                        PulseSettingRow(
                                            title = stringResource(Res.string.lastfm_integration),
                                            subtitle = stringResource(Res.string.intro_login_to_lastfm),
                                            leadingIcon = PulseIcons.GraphicEq,
                                            trailingText = stringResource(Res.string.log_in_to_lastfm),
                                            showChevron = true,
                                            onClick = { navController.navigate(LastfmLoginDestination) },
                                        )
                                    } else {
                                        PulseSettingRow(
                                            title = if (lastfmUsername.isNotBlank()) "Last.fm: $lastfmUsername" else stringResource(Res.string.lastfm_integration),
                                            subtitle = stringResource(Res.string.intro_login_to_lastfm),
                                            leadingIcon = PulseIcons.GraphicEq,
                                            switchState = (lastfmScrobbleEnabled to { viewModel.setLastfmScrobbleEnabled(it) }),
                                        )
                                        PulseSettingDivider()
                                        PulseSettingRow(
                                            title = stringResource(Res.string.log_out_from_lastfm),
                                            subtitle = "Disconnect your Last.fm scrobbling session",
                                            leadingIcon = PulseIcons.Close,
                                            iconContainerColor = Color(0x1AEF4444),
                                            iconTintOverride = Color(0xFFEF4444),
                                            onClick = {
                                                viewModel.confirmLogOut("Last.fm Logout") {
                                                    viewModel.logOutLastfm()
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. AUDIO & EQ
                    if (shouldShowCategory(SettingCategory.AUDIO) && matchAudioQuality) {
                        item(key = "card_audio_quality") {
                            PulseSettingsHeader(title = "AUDIO ENGINE & STREAMING")
                            PulseSettingsCard {
                                PulseSettingRow(
                                    title = "Sources",
                                    subtitle = when (primaryMusicSource) {
                                        DataStoreManager.MUSIC_SOURCE_SPOTIFY -> "Priority: Live Spotify & Local • YouTube + JioSaavn fallback"
                                        DataStoreManager.MUSIC_SOURCE_YOUTUBE -> "Priority: YouTube Music HQ & Local • Spotify metadata"
                                        DataStoreManager.MUSIC_SOURCE_JIOSAAVN -> "Priority: JioSaavn 320kbps AAC charts & streams • YT fallback"
                                        else -> "Auto: YouTube + Spotify + JioSaavn + Local"
                                    },
                                    leadingIcon = PulseIcons.LogoDev,
                                    trailingText = when (primaryMusicSource) {
                                        DataStoreManager.MUSIC_SOURCE_SPOTIFY -> "Spotify"
                                        DataStoreManager.MUSIC_SOURCE_YOUTUBE -> "YouTube"
                                        DataStoreManager.MUSIC_SOURCE_JIOSAAVN -> "JioSaavn"
                                        else -> "YT+SP+Jio"
                                    },
                                    showChevron = true,
                                    onClick = { showAudioSourcesDialog = true },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Streaming audio quality",
                                    subtitle = if (getPlatform() == Platform.Desktop) {
                                        "Maximum resolution & bitrate used on Desktop playback"
                                    } else {
                                        "Preferred streaming audio tier across Wi-Fi & mobile connections"
                                    },
                                    badgeText = "ACTIVE",
                                    leadingIcon = PulseIcons.Tune,
                                    trailingText = quality ?: "Lossless",
                                    showChevron = true,
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = strQuality,
                                                selectOne = SettingAlertState.SelectData(
                                                    listSelect = QUALITY.items.map { (it.toString() == quality) to it.toString() },
                                                ),
                                                confirm = strChange to { state ->
                                                    viewModel.changeQuality(state.selectOne?.getSelected())
                                                },
                                                dismiss = strCancel,
                                            ),
                                        )
                                    },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Output precision",
                                    subtitle = "AudioTrack · 48.0 kHz · ${if (outputPrecision == "32") "32-bit float" else "16-bit PCM"}",
                                    leadingIcon = PulseIcons.GraphicEq,
                                    bottomContent = {
                                        PulseSegmentedControl(
                                            options = listOf("16-bit PCM", "32-bit float"),
                                            selectedIndex = if (outputPrecision == "32") 1 else 0,
                                            onOptionSelected = {
                                                viewModel.setOutputPrecision(if (it == 0) "16" else "32")
                                            },
                                        )
                                    },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Prefer USB DAC",
                                    subtitle = "Prioritize external USB DAC / audio interface when connected",
                                    leadingIcon = PulseIcons.Headphones,
                                    switchState = (preferUsbDac to { viewModel.setPreferUsbDac(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Studio EQ & Spatial Audio",
                                    subtitle = "Parametric 10-band EQ, 8D rotation orbit & Dolby Atmos",
                                    leadingIcon = PulseIcons.Tune,
                                    showChevron = true,
                                    onClick = { showSoundEffectsDialog = true },
                                )
                                PulseSettingDivider()
                                val equalizerEnabled by viewModel.equalizerEnabled.collectAsStateWithLifecycle()
                                PulseSettingRow(
                                    title = "Parametric 10-Band EQ",
                                    subtitle = if (equalizerEnabled) "Studio peaking biquad EQ active (31Hz - 16kHz)" else "Shape 10 frequency bands, AutoEq & preamp",
                                    leadingIcon = PulseIcons.GraphicEq,
                                    switchState = (equalizerEnabled to { viewModel.setEqualizerEnabled(it) }),
                                )
                                AnimatedVisibility(visible = equalizerEnabled) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                                        EqualizerSection(viewModel)
                                    }
                                }
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Spatial 8D & Cinematic Audio",
                                    subtitle = stringResource(Res.string.cinematic_audio_description),
                                    leadingIcon = PulseIcons.Headphones,
                                    switchState = (cinematicAudioEnabled to { viewModel.setCinematicAudioEnabled(it) }),
                                )
                                AnimatedVisibility(visible = cinematicAudioEnabled) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                                        CinematicAudioSection(viewModel)
                                    }
                                }
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Dolby Atmos",
                                    subtitle = if (isDolbyAtmosSupported) {
                                        stringResource(Res.string.dolby_atmos_description)
                                    } else {
                                        stringResource(Res.string.dolby_atmos_unsupported)
                                    },
                                    badgeText = if (!isDolbyAtmosSupported) "UNSUPPORTED" else null,
                                    badgeBg = if (!isDolbyAtmosSupported) Color(0x229CA3AF) else null,
                                    badgeTextColor = if (!isDolbyAtmosSupported) settingsColors.subtitleText else null,
                                    leadingIcon = PulseIcons.GraphicEq,
                                    switchState = ((isDolbyAtmosSupported && dolbyAtmosEnabled) to {
                                        if (isDolbyAtmosSupported) {
                                            viewModel.setDolbyAtmosEnabled(it)
                                        } else {
                                            sharedViewModel.makeToast("Dolby Audio requires a device with native Dolby Atmos or Spatial Audio support")
                                        }
                                    }),
                                    enabled = isDolbyAtmosSupported,
                                )
                                AnimatedVisibility(visible = isDolbyAtmosSupported && dolbyAtmosEnabled) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                                        PulseSettingDivider()
                                        DolbyAtmosSection(viewModel)
                                    }
                                }
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = stringResource(Res.string.audio_delay),
                                    subtitle = stringResource(Res.string.audio_delay_description),
                                    leadingIcon = PulseIcons.Tune,
                                    switchState = (delayEnabled to { viewModel.setDelayEnabled(it) }),
                                )
                                AnimatedVisibility(visible = delayEnabled) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                                        DelaySection(viewModel)
                                    }
                                }
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = stringResource(Res.string.audio_reverb),
                                    subtitle = stringResource(Res.string.audio_reverb_description),
                                    leadingIcon = PulseIcons.Tune,
                                    switchState = (reverbEnabled to { viewModel.setReverbEnabled(it) }),
                                )
                                AnimatedVisibility(visible = reverbEnabled) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                                        ReverbSection(viewModel)
                                    }
                                }
                            }
                        }
                    }

                    if (shouldShowCategory(SettingCategory.AUDIO) && matchListenHealthy) {
                        item(key = "card_listen_healthy") {
                            PulseSettingsHeader(title = "LISTEN HEALTHY & EAR CARE")
                            PulseSettingsCard {
                                val safetyBadgeText = when (healthState.hearingSafetyStatus) {
                                    HearingSafetyStatus.SAFE -> "SAFE"
                                    HearingSafetyStatus.MODERATE -> "MODERATE"
                                    HearingSafetyStatus.CAUTION -> "BREAK NEEDED"
                                }
                                val safetyBadgeColor = when (healthState.hearingSafetyStatus) {
                                    HearingSafetyStatus.SAFE -> Color(0xFFC05800).copy(alpha = 0.22f)
                                    HearingSafetyStatus.MODERATE -> Color(0xFFF59E0B).copy(alpha = 0.22f)
                                    HearingSafetyStatus.CAUTION -> Color(0xFFEF4444).copy(alpha = 0.22f)
                                }
                                val safetyBadgeTextColor = when (healthState.hearingSafetyStatus) {
                                    HearingSafetyStatus.SAFE -> Color(0xFFE08334)
                                    HearingSafetyStatus.MODERATE -> Color(0xFFF59E0B)
                                    HearingSafetyStatus.CAUTION -> Color(0xFFEF4444)
                                }
                                PulseSettingRow(
                                    title = "Listen Healthy Monitor",
                                    subtitle = if (listeningHealthEnabled) "Actively monitoring continuous headphone exposure" else "Track headphone duration and prevent ear fatigue",
                                    leadingIcon = PulseIcons.Headphones,
                                    badgeText = if (listeningHealthEnabled) safetyBadgeText else null,
                                    badgeBg = safetyBadgeColor,
                                    badgeTextColor = safetyBadgeTextColor,
                                    switchState = (listeningHealthEnabled to { viewModel.setListeningHealthEnabled(it) }),
                                )
                                if (listeningHealthEnabled) {
                                    PulseSettingDivider()
                                    PulseSettingRow(
                                        title = "Safe Volume Limiter (85dB Cap)",
                                        subtitle = "Automatically caps headphone volume at 75% according to WHO hearing safety standards",
                                        leadingIcon = PulseIcons.VolumeUp,
                                        badgeText = if (saferVolumeLimitEnabled) "ACTIVE" else null,
                                        switchState = (saferVolumeLimitEnabled to { viewModel.setSaferVolumeLimitEnabled(it) }),
                                    )
                                    PulseSettingDivider()
                                    val reminderLabels = listOf(
                                        0 to "Off",
                                        30 to "Every 30 mins",
                                        45 to "Every 45 mins",
                                        60 to "Every 60 mins (Recommended)",
                                        90 to "Every 90 mins",
                                        120 to "Every 2 hours",
                                    )
                                    PulseSettingRow(
                                        title = "Ear Fatigue Break Reminder",
                                        subtitle = reminderLabels.firstOrNull { it.first == breakReminderMinutes }?.second ?: "${breakReminderMinutes} mins",
                                        leadingIcon = PulseIcons.TipsAndUpdates,
                                        trailingText = if (breakReminderMinutes > 0) "${breakReminderMinutes}m" else "Off",
                                        showChevron = true,
                                        onClick = {
                                            viewModel.setAlertData(
                                                SettingAlertState(
                                                    title = "Ear Fatigue Break Reminder",
                                                    selectOne = SettingAlertState.SelectData(
                                                        listSelect = reminderLabels.map { (it.first == breakReminderMinutes) to it.second },
                                                    ),
                                                    confirm = strChange to { state ->
                                                        val selected = state.selectOne?.getSelected()
                                                        val selectedMin = reminderLabels.firstOrNull { it.second == selected }?.first ?: 60
                                                        viewModel.setBreakReminderMinutes(selectedMin)
                                                    },
                                                    dismiss = strCancel,
                                                ),
                                            )
                                        },
                                    )
                                    PulseSettingDivider()
                                    PulseSettingRow(
                                        title = "Session Listening Duration",
                                        subtitle = if (healthState.isHeadphonesActive) {
                                            "Headphones active • Session: ${healthState.sessionMinutes} mins • Volume: ${(healthState.currentVolumeRatio * 100).toInt()}%"
                                        } else {
                                            "Speaker output • Session: ${healthState.sessionMinutes} mins"
                                        },
                                        leadingIcon = PulseIcons.AutoGraph,
                                        trailingText = "${healthState.sessionMinutes}m",
                                    )
                                }
                            }
                        }
                    }

                    // 3. PLAYBACK, SMART RADIO & BEHAVIOR
                    if (shouldShowCategory(SettingCategory.PLAYBACK) && matchPlayback) {
                        item(key = "card_playback") {
                            PulseSettingsHeader(title = "PLAYBACK & MIXING")
                            PulseSettingsCard {
                                PulseSettingRow(
                                    title = "Prefer music-only version",
                                    subtitle = "For music videos, show video details while finding and loading catalogue audio",
                                    leadingIcon = PulseIcons.PlayArrow,
                                    switchState = ((!playVideo) to { viewModel.setPlayVideoInsteadOfAudio(!it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Loudness normalization",
                                    subtitle = "Levels every track to the same loudness",
                                    leadingIcon = PulseIcons.VolumeUp,
                                    switchState = (normalizeVolume to { viewModel.setNormalizeVolume(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Crossfade",
                                    subtitle = "Blends one track smoothly into the next",
                                    leadingIcon = PulseIcons.Tune,
                                    trailingText = if (crossfadeEnabled) "${crossfadeDuration / 1000}s" else "Off",
                                    bottomContent = {
                                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                                            Slider(
                                                value = if (crossfadeEnabled) (crossfadeDuration / 1000f) else 0f,
                                                onValueChange = { sec ->
                                                    if (sec > 0f) {
                                                        viewModel.setCrossfadeEnabled(true)
                                                        viewModel.setCrossfadeDuration((sec * 1000).toInt())
                                                    } else {
                                                        viewModel.setCrossfadeEnabled(false)
                                                    }
                                                },
                                                valueRange = 0f..12f,
                                                steps = 11,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = MaterialTheme.colorScheme.primary,
                                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                ),
                                            )
                                        }
                                    },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Automix",
                                    badgeText = "BETA",
                                    subtitle = "Times and blends transitions automatically without a slider",
                                    leadingIcon = PulseIcons.TipsAndUpdates,
                                    switchState = (crossfadeDjMode to { viewModel.setCrossfadeDjMode(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Avoid crossfade inside albums",
                                    subtitle = "Preserves gapless track transitions when listening to full albums",
                                    leadingIcon = PulseIcons.Album,
                                    switchState = (crossfadeSkipAlbum to { viewModel.setCrossfadeSkipAlbum(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = stringResource(Res.string.endless_queue),
                                    subtitle = "Automatically queue related tracks when reaching the end of playback",
                                    leadingIcon = PulseIcons.QueueMusic,
                                    switchState = (endlessQueue to { viewModel.setEndlessQueue(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = stringResource(Res.string.skip_silent),
                                    subtitle = "Fast-forward past extended silence segments",
                                    leadingIcon = PulseIcons.FastForward,
                                    switchState = (skipSilent to { viewModel.setSkipSilent(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = stringResource(Res.string.play_explicit_content),
                                    subtitle = stringResource(Res.string.play_explicit_content_description),
                                    leadingIcon = PulseIcons.Error,
                                    switchState = (explicitContentEnabled to { viewModel.setExplicitContentEnabled(it) }),
                                )
                                PulseSettingDivider()
                                val isSponsorBlockOn = sponsorBlockEnabled == TRUE
                                PulseSettingRow(
                                    title = stringResource(Res.string.enable_sponsor_block),
                                    subtitle = "Automatically skip non-music intros, sponsors and promos on YouTube tracks",
                                    leadingIcon = PulseIcons.FastForward,
                                    switchState = (isSponsorBlockOn to { viewModel.setSponsorBlockEnabled(it) }),
                                )
                                if (isSponsorBlockOn) {
                                    PulseSettingDivider()
                                    val selectedSb = sponsorBlockCategories?.toSet() ?: emptySet()
                                    PulseSettingRow(
                                        title = stringResource(Res.string.sponsorBlock),
                                        subtitle = stringResource(Res.string.categories_sponsor_block),
                                        leadingIcon = PulseIcons.Tune,
                                        trailingText = "${selectedSb.size} active",
                                        showChevron = true,
                                        onClick = {
                                            val allTypes = SponsorBlockType.toList()
                                            viewModel.setAlertData(
                                                SettingAlertState(
                                                    title = "SponsorBlock Categories",
                                                    multipleSelect = SettingAlertState.SelectData(
                                                        listSelect = allTypes.map { type ->
                                                            selectedSb.contains(type.value) to type.value
                                                        },
                                                    ),
                                                    confirm = strChange to { state ->
                                                        val picked = ArrayList(state.multipleSelect?.getListSelected().orEmpty())
                                                        viewModel.setSponsorBlockCategories(picked)
                                                    },
                                                    dismiss = strCancel,
                                                ),
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (shouldShowCategory(SettingCategory.PLAYBACK) && matchDiscovery) {
                        item(key = "card_discovery") {
                            PulseSettingsHeader(title = "SONG DISCOVERY & SMART RADIO")
                            PulseSettingsCard {
                                val discoveryPercentage = (discoveryRatio * 100).toInt()
                                PulseSettingRow(
                                    title = "Smart Mix Ratio",
                                    subtitle = "Balance familiar favorites vs. brand-new music discoveries during autoplay",
                                    leadingIcon = PulseIcons.Insights,
                                    trailingText = "$discoveryPercentage% Discover",
                                    bottomContent = {
                                        DiscoveryMixSlider(
                                            ratio = discoveryRatio,
                                            onRatioChange = { viewModel.setDiscoveryRatio(it) },
                                            containerColor = Color.Transparent,
                                            modifier = Modifier.padding(top = 4.dp),
                                        )
                                    },
                                )
                            }
                        }

                        item(key = "card_ai_recommendations") {
                            PulseSettingsHeader(title = "AI ENGINE & RECOMMENDATIONS")
                            PulseSettingsCard {
                                val aiProviders = listOf(
                                    DataStoreManager.AI_PROVIDER_GROQ to "Groq AI (Built-in Fast)",
                                    DataStoreManager.AI_PROVIDER_GEMINI to "Google Gemini",
                                    DataStoreManager.AI_PROVIDER_OPENAI to "OpenAI",
                                    DataStoreManager.AI_PROVIDER_CUSTOM_OPENAI to "Custom OpenAI Endpoint",
                                )
                                val currentProviderLabel =
                                    aiProviders.firstOrNull { it.first == aiProvider }?.second
                                        ?: "Groq AI (Built-in Fast)"
                                PulseSettingRow(
                                    title = "AI Provider",
                                    subtitle = "Powers personalized song curation & lyrics translation ($currentProviderLabel)",
                                    badgeText = if (aiProvider == DataStoreManager.AI_PROVIDER_GROQ) "ACTIVE" else null,
                                    leadingIcon = PulseIcons.AutoGraph,
                                    trailingText = when (aiProvider) {
                                        DataStoreManager.AI_PROVIDER_GEMINI -> "Gemini"
                                        DataStoreManager.AI_PROVIDER_OPENAI -> "OpenAI"
                                        DataStoreManager.AI_PROVIDER_CUSTOM_OPENAI -> "Custom"
                                        else -> "Groq"
                                    },
                                    showChevron = true,
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = "Select AI Provider",
                                                selectOne = SettingAlertState.SelectData(
                                                    listSelect = aiProviders.map { (k, label) -> (k == aiProvider) to label },
                                                ),
                                                confirm = strChange to { state ->
                                                    val pickedLabel = state.selectOne?.getSelected() ?: ""
                                                    val pickedKey = aiProviders.firstOrNull { it.second == pickedLabel }?.first
                                                        ?: DataStoreManager.AI_PROVIDER_GROQ
                                                    viewModel.setAIProvider(pickedKey)
                                                },
                                                dismiss = strCancel,
                                            ),
                                        )
                                    },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Custom AI API key",
                                    subtitle = "Optional override key (leave blank to use the built-in Groq AI key)",
                                    leadingIcon = PulseIcons.Tune,
                                    showChevron = true,
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = "Custom AI API Key",
                                                message = "Enter a personal API key or clear it to use the built-in Groq key.",
                                                textField = SettingAlertState.TextFieldData(
                                                    label = "API Key (optional)",
                                                    value = "",
                                                ),
                                                confirm = strChange to { state ->
                                                    viewModel.setAIApiKey(state.textField?.value?.trim().orEmpty())
                                                },
                                                dismiss = strCancel,
                                            ),
                                        )
                                    },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "AI song recommendations",
                                    subtitle = "Curate playable studio tracks on Home based on your listening history",
                                    leadingIcon = PulseIcons.LibraryMusic,
                                    switchState = (aiRecommendationsEnabled to { viewModel.setAiRecommendationsEnabled(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Listening history push notifications",
                                    subtitle = "Send smart song recommendation alerts matched to what you listen to",
                                    leadingIcon = PulseIcons.Notifications,
                                    switchState = (aiPushNotificationsEnabled to { viewModel.setAiPushNotificationsEnabled(it) }),
                                )
                            }
                        }
                    }

                    if (shouldShowCategory(SettingCategory.PLAYBACK) && matchMisc) {
                        item(key = "card_miscellaneous") {
                            PulseSettingsHeader(title = "QUEUE & PLAYER CONTROLS")
                            PulseSettingsCard {
                                PulseSettingRow(
                                    title = "Play next on swipe",
                                    subtitle = "When disabled, swiping adds the song to the end of the queue",
                                    leadingIcon = PulseIcons.PlaylistAdd,
                                    switchState = (playNextOnSwipe to { viewModel.setPlayNextOnSwipe(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Don't repeat songs in current session",
                                    subtitle = "AutoPlay won't suggest a song already played this session",
                                    leadingIcon = PulseIcons.History,
                                    switchState = (dontRepeatSongsSession to { viewModel.setDontRepeatSongsSession(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Restore queue on startup",
                                    subtitle = "Resume your last queue & track position when relaunching the app",
                                    leadingIcon = PulseIcons.QueueMusic,
                                    switchState = (restoreQueueOnStartup to { viewModel.setRestoreQueueOnStartup(it) }),
                                )
                                if (getPlatform() != Platform.Desktop) {
                                    PulseSettingDivider()
                                    PulseSettingRow(
                                        title = "Stop music on close from recents",
                                        subtitle = "Stops playback when swiped away from recent apps",
                                        leadingIcon = PulseIcons.PauseCircle,
                                        switchState = (stopOnCloseRecents to { viewModel.setStopOnCloseRecents(it) }),
                                    )
                                }
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Hide volume bar",
                                    subtitle = "Removes the volume slider from the main player",
                                    leadingIcon = PulseIcons.VolumeOff,
                                    switchState = (hideVolumeBar to { viewModel.setHideVolumeBar(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Hide Song Status",
                                    subtitle = "Hides \"Playing from\" or \"Played by\" text in the main player",
                                    leadingIcon = PulseIcons.SubtitlesOff,
                                    switchState = (hideSongStatus to { viewModel.setHideSongStatus(it) }),
                                )
                            }
                        }
                    }

                    // 4. APPEARANCE & LYRICS
                    if (shouldShowCategory(SettingCategory.APPEARANCE) && matchAppearance) {
                        item(key = "card_appearance") {
                            PulseSettingsHeader(title = "APPEARANCE & PLAYER")
                            PulseSettingsCard {
                                PulseSettingRow(
                                    title = stringResource(Res.string.theme),
                                    subtitle = currentThemeSubtitle,
                                    leadingIcon = PulseIcons.Album,
                                    trailingText = currentThemeTrailing,
                                    showChevron = true,
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = strTheme,
                                                selectOne = SettingAlertState.SelectData(
                                                    listSelect = themeModeLabels.map { (it.first == themeMode) to it.second },
                                                ),
                                                confirm = strChange to { state ->
                                                    val selected = state.selectOne?.getSelected()
                                                    val selectedKey = themeModeLabels.firstOrNull { it.second == selected }?.first
                                                    if (selectedKey != null) {
                                                        sharedViewModel.setThemeMode(selectedKey)
                                                    }
                                                },
                                                dismiss = strCancel,
                                            ),
                                        )
                                    },
                                )
                                PulseSettingDivider()
                                val themeColorSourceLabels = listOf(
                                    DataStoreManager.THEME_COLOR_DEFAULT to "Chocolate Truffle (Default)",
                                    DataStoreManager.THEME_COLOR_WALLPAPER to "Dynamic Wallpaper (Material You)",
                                    DataStoreManager.THEME_COLOR_CUSTOM to "Custom Accent Color",
                                )
                                PulseSettingRow(
                                    title = "Accent Color",
                                    subtitle = themeColorSourceLabels.firstOrNull { it.first == themeColorSource }?.second ?: "Chocolate Truffle",
                                    leadingIcon = PulseIcons.Tune,
                                    trailingText = if (themeColorSource == DataStoreManager.THEME_COLOR_CUSTOM) "#${customThemeColorHex.takeLast(6).uppercase()}" else null,
                                    showChevron = true,
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = "Accent Color",
                                                selectOne = SettingAlertState.SelectData(
                                                    listSelect = themeColorSourceLabels.map { (it.first == themeColorSource) to it.second },
                                                ),
                                                confirm = strChange to { state ->
                                                    val selected = state.selectOne?.getSelected()
                                                    themeColorSourceLabels.firstOrNull { it.second == selected }?.first?.let { source ->
                                                        sharedViewModel.setThemeColorSource(source)
                                                        if (source == DataStoreManager.THEME_COLOR_CUSTOM) {
                                                            showColorPickerDialog = true
                                                        }
                                                    }
                                                },
                                                dismiss = strCancel,
                                            ),
                                        )
                                    },
                                )
                                if (themeColorSource == DataStoreManager.THEME_COLOR_CUSTOM) {
                                    PulseSettingDivider()
                                    PulseSettingRow(
                                        title = "Customize Accent Color",
                                        subtitle = "Current: #${customThemeColorHex.takeLast(6).uppercase()}",
                                        leadingIcon = PulseIcons.Tune,
                                        trailingText = "Pick Color",
                                        showChevron = true,
                                        onClick = { showColorPickerDialog = true },
                                    )
                                }
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = stringResource(Res.string.now_playing_style),
                                    subtitle = nowPlayingStyleLabels.firstOrNull { it.first == nowPlayingStyle }?.second ?: "Pulse Dynamic Neon",
                                    leadingIcon = PulseIcons.LibraryMusic,
                                    showChevron = true,
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = strNowPlayingStyle,
                                                selectOne = SettingAlertState.SelectData(
                                                    listSelect = nowPlayingStyleLabels.map { (it.first == nowPlayingStyle) to it.second },
                                                ),
                                                confirm = strChange to { state ->
                                                    val selected = state.selectOne?.getSelected()
                                                    nowPlayingStyleLabels.firstOrNull { it.second == selected }?.first?.let {
                                                        sharedViewModel.setNowPlayingStyle(it)
                                                    }
                                                },
                                                dismiss = strCancel,
                                            ),
                                        )
                                    },
                                )
                                if (getPlatform() != Platform.Desktop) {
                                    PulseSettingDivider()
                                    PulseSettingRow(
                                        title = "Liquid Glass",
                                        subtitle = "Real refracting glass on the floating nav bar (requires High Performance Mode off)",
                                        leadingIcon = PulseIcons.TipsAndUpdates,
                                        switchState = (enableLiquidGlass to { viewModel.setEnableLiquidGlass(it) }),
                                    )
                                }
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Legacy mesh gradient",
                                    subtitle = "Brings back drifting color blobs behind the player",
                                    leadingIcon = PulseIcons.Tune,
                                    switchState = (legacyMesh to { viewModel.setLegacyMesh(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Animated cover art & video canvas",
                                    subtitle = "Plays looping artwork and video canvas across all players without Spotify login",
                                    leadingIcon = PulseIcons.PlayCircle,
                                    switchState = (amAnimatedArtwork to { viewModel.setAMAnimatedArtwork(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Play animated cover over cellular",
                                    subtitle = "Stream canvas video loops when connected to mobile data",
                                    leadingIcon = PulseIcons.Sensors,
                                    switchState = (playAnimOverCellular to { viewModel.setPlayAnimOverCellular(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Set up Spotify Canvas (Optional)",
                                    subtitle = if (spotifyCanvas) "Optional Spotify vertical canvas loop enabled (plays Apple & YouTube video canvas automatically without login)" else "Optional: connect Spotify for creator canvas loops",
                                    leadingIcon = PulseIcons.GraphicEq,
                                    showChevron = true,
                                    onClick = { navController.navigate(SpotifyLoginDestination) },
                                )
                            }
                        }
                    }

                    if (shouldShowCategory(SettingCategory.APPEARANCE) && matchPerformance) {
                        item(key = "card_performance") {
                            PulseSettingsHeader(title = "PERFORMANCE & SMOOTHNESS")
                            PulseSettingsCard {
                                PulseSettingRow(
                                    title = "High performance mode",
                                    subtitle = "On by default for silky frame pacing and zero blur frame drops",
                                    leadingIcon = PulseIcons.Speed,
                                    switchState = (highPerformanceMode to { viewModel.setHighPerformanceMode(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Instant launch (Skip startup splash)",
                                    subtitle = "Opens straight to your music library with zero startup delay",
                                    leadingIcon = PulseIcons.FastForward,
                                    switchState = (skipStartupSplash to { viewModel.setSkipStartupSplash(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Memory saver mode",
                                    subtitle = "Disables next-track player precaching and aggressively trims native RAM",
                                    leadingIcon = PulseIcons.AutoGraph,
                                    switchState = (memorySaverMode to { viewModel.setMemorySaverMode(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Reduce animations & motion",
                                    subtitle = "Pauses background shimmers, glowing blurs and ambient transitions",
                                    leadingIcon = PulseIcons.Tune,
                                    switchState = (reduceAnimations to { viewModel.setReduceAnimations(it) }),
                                )
                            }
                        }
                    }

                    if (shouldShowCategory(SettingCategory.APPEARANCE) && matchLyrics) {
                        item(key = "card_lyrics") {
                            PulseSettingsHeader(title = "LYRICS ENGINE")
                            PulseSettingsCard {
                                PulseSettingRow(
                                    title = stringResource(Res.string.lyrics_style),
                                    subtitle = lyricsStyleLabels.firstOrNull { it.first == lyricsStyle }?.second ?: "Pulse Moving Light",
                                    leadingIcon = PulseIcons.Lyrics,
                                    showChevron = true,
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = strLyricsStyle,
                                                selectOne = SettingAlertState.SelectData(
                                                    listSelect = lyricsStyleLabels.map { (it.first == lyricsStyle) to it.second },
                                                ),
                                                confirm = strChange to { state ->
                                                    val selected = state.selectOne?.getSelected()
                                                    lyricsStyleLabels.firstOrNull { it.second == selected }?.first?.let {
                                                        sharedViewModel.setLyricsStyle(it)
                                                    }
                                                },
                                                dismiss = strCancel,
                                            ),
                                        )
                                    },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Blur unfocused lyrics",
                                    subtitle = "Keeps the spotlight centered on the active lyric line",
                                    leadingIcon = PulseIcons.Tune,
                                    switchState = (blurLyricsEnabled to {
                                        coroutineScope.launch {
                                            dataStoreManager.putString("blur_lyrics", if (it) "true" else "false")
                                        }
                                    }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Lyrics sources",
                                    subtitle = when (mainLyricsProvider) {
                                        DataStoreManager.BINI_LYRICS -> "BiniLyrics (Rich Synced)"
                                        DataStoreManager.LRCLIB -> "LRCLIB"
                                        DataStoreManager.YOUTUBE -> "YouTube Captions"
                                        DataStoreManager.BETTER_LYRICS -> "Better Lyrics"
                                        else -> "Lyrica (Multi-Provider AI Synced)"
                                    },
                                    leadingIcon = PulseIcons.Help,
                                    showChevron = true,
                                    onClick = {
                                        val providers = listOf(
                                            DataStoreManager.LYRICA to "Lyrica (Multi-Provider AI Synced)",
                                            DataStoreManager.BINI_LYRICS to "BiniLyrics (Rich Synced)",
                                            DataStoreManager.LRCLIB to "LRCLIB",
                                            DataStoreManager.YOUTUBE to "YouTube Captions",
                                            DataStoreManager.BETTER_LYRICS to "Better Lyrics",
                                        )
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = "Main Lyrics Provider",
                                                selectOne = SettingAlertState.SelectData(
                                                    listSelect = providers.map { (key, label) ->
                                                        val isSelected =
                                                            key == mainLyricsProvider ||
                                                                (key == DataStoreManager.LYRICA &&
                                                                    providers.none { it.first == mainLyricsProvider })
                                                        isSelected to label
                                                    },
                                                ),
                                                confirm = strChange to { state ->
                                                    val selectedLabel = state.selectOne?.getSelected() ?: ""
                                                    val chosen =
                                                        providers.firstOrNull { it.second == selectedLabel }?.first
                                                            ?: DataStoreManager.LYRICA
                                                    viewModel.setLyricsProvider(chosen)
                                                },
                                                dismiss = strCancel,
                                            ),
                                        )
                                    },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Translation language",
                                    subtitle = when (translationLanguage?.trim()?.lowercase()) {
                                        null, "", "en", "english" -> "English"
                                        "es", "spanish" -> "Spanish"
                                        "fr", "french" -> "French"
                                        "de", "german" -> "German"
                                        "hi", "hindi" -> "Hindi"
                                        "ja", "japanese" -> "Japanese"
                                        "vi", "vietnamese" -> "Vietnamese"
                                        "zh", "chinese" -> "Chinese"
                                        else -> translationLanguage
                                    },
                                    leadingIcon = PulseIcons.Subtitles,
                                    showChevron = true,
                                    onClick = {
                                        val langs = listOf(
                                            "en" to "English",
                                            "es" to "Spanish",
                                            "fr" to "French",
                                            "de" to "German",
                                            "hi" to "Hindi",
                                            "ja" to "Japanese",
                                            "vi" to "Vietnamese",
                                            "zh" to "Chinese",
                                        )
                                        val curTranslationLang = translationLanguage
                                        val normalizedCur =
                                            when (curTranslationLang?.trim()?.lowercase()) {
                                                null, "", "english" -> "en"
                                                "spanish" -> "es"
                                                "french" -> "fr"
                                                "german" -> "de"
                                                "hindi" -> "hi"
                                                "japanese" -> "ja"
                                                "vietnamese" -> "vi"
                                                "chinese" -> "zh"
                                                else -> curTranslationLang.trim().lowercase()
                                            }
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = "Lyrics Translation Language",
                                                selectOne = SettingAlertState.SelectData(
                                                    listSelect = langs.map { (code, label) -> (code == normalizedCur) to label },
                                                ),
                                                confirm = strChange to { state ->
                                                    val chosenLabel = state.selectOne?.getSelected()
                                                    val chosenCode = langs.firstOrNull { it.second == chosenLabel }?.first
                                                    if (chosenCode != null) {
                                                        viewModel.setTranslationLanguage(chosenCode)
                                                    }
                                                },
                                                dismiss = strCancel,
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                    }

                    // 5. STORAGE, DOWNLOADS & LOCAL MUSIC
                    if (shouldShowCategory(SettingCategory.STORAGE) && matchDownloads) {
                        item(key = "card_downloads") {
                            PulseSettingsHeader(title = "DOWNLOADS")
                            PulseSettingsCard {
                                PulseSettingRow(
                                    title = "Download quality",
                                    subtitle = "~35 MB per lossless track, whatever the connection",
                                    leadingIcon = PulseIcons.Download,
                                    trailingText = downloadQuality ?: "Lossless",
                                    showChevron = true,
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = strDownloadQuality,
                                                selectOne = SettingAlertState.SelectData(
                                                    listSelect = QUALITY.items.map { (it.toString() == downloadQuality) to it.toString() },
                                                ),
                                                confirm = strChange to { state ->
                                                    state.selectOne?.getSelected()?.let { viewModel.setDownloadQuality(it) }
                                                },
                                                dismiss = strCancel,
                                            ),
                                        )
                                    },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Auto-download liked songs",
                                    subtitle = "Automatically queues liked songs for offline download",
                                    leadingIcon = PulseIcons.Download,
                                    switchState = (autoDownloadLikedSongs to { viewModel.setAutoDownloadLikedSongs(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Export compatible downloads",
                                    leadingIcon = PulseIcons.ArrowOutward,
                                    switchState = (backupDownloaded to { viewModel.setBackupDownloaded(it) }),
                                )
                            }
                        }
                    }

                    if (shouldShowCategory(SettingCategory.STORAGE) && matchLocalMusic) {
                        item(key = "card_local_music") {
                            PulseSettingsHeader(title = "LOCAL MUSIC")
                            PulseSettingsCard {
                                PulseSettingRow(
                                    title = "Local music folder",
                                    subtitle = "All indexed audio folders on device",
                                    leadingIcon = PulseIcons.LibraryMusic,
                                    showChevron = true,
                                    onClick = { showLocalFolderDialog = true },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Filter non-music audio",
                                    subtitle = "Hides clips under 30 seconds, WAV voice notes and system sounds",
                                    leadingIcon = PulseIcons.Sort,
                                    switchState = (filterNonMusicAudio to {
                                        filterNonMusicAudio = it
                                        coroutineScope.launch {
                                            dataStoreManager.putString("filter_non_music", if (it) "true" else "false")
                                        }
                                    }),
                                )
                            }
                        }
                    }

                    if (shouldShowCategory(SettingCategory.STORAGE) && matchStorage) {
                        item(key = "card_storage") {
                            PulseSettingsHeader(title = "STORAGE & CACHE")
                            PulseSettingsCard {
                                val limitCacheSize = listOf(0, 256, 512, 1024, 2048, 4096)
                                PulseSettingRow(
                                    title = "Song cache limit",
                                    subtitle = "Keeps downloaded audio on disk for instant seeking and replays",
                                    leadingIcon = PulseIcons.QueueMusic,
                                    trailingText = limitPlayerCache?.let { if (it == 0) "Unlimited" else "$it MB" } ?: "512 MB",
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = strLimitPlayerCache,
                                                selectOne = SettingAlertState.SelectData(
                                                    listSelect = limitCacheSize.map { (it == limitPlayerCache) to if (it == 0) "Unlimited" else "$it MB" },
                                                ),
                                                confirm = strChange to { state ->
                                                    val selected = state.selectOne?.getSelected()
                                                    limitCacheSize.firstOrNull { (if (it == 0) "Unlimited" else "$it MB") == selected }?.let {
                                                        viewModel.setPlayerCacheLimit(it)
                                                    }
                                                },
                                                dismiss = strCancel,
                                            ),
                                        )
                                    },
                                    bottomContent = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(fraction = (fraction.playerCache).coerceIn(0.05f, 1f))
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary),
                                            )
                                        }
                                    },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Clear song cache",
                                    subtitle = "Frees space used by cached audio (${playerCache.bytesToMB()})",
                                    leadingIcon = PulseIcons.Delete,
                                    showChevron = true,
                                    onClick = {
                                        viewModel.clearPlayerCache()
                                        sharedViewModel.makeToast("Song cache cleared")
                                    },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Clear image cache",
                                    subtitle = "Frees space used by album artwork (${thumbnailCache?.bytesToMB() ?: "0 MB"})",
                                    leadingIcon = PulseIcons.Delete,
                                    showChevron = true,
                                    onClick = {
                                        viewModel.clearThumbnailCache(platformContext)
                                        sharedViewModel.makeToast("Image cache cleared")
                                    },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Optimize RAM now",
                                    subtitle = "Releases idle precached audio buffers, artwork bitmap memory & allocator pages",
                                    leadingIcon = PulseIcons.Speed,
                                    showChevron = true,
                                    onClick = { viewModel.optimizeRamNow(platformContext) },
                                )
                            }
                        }
                    }

                    // 6. DATA & PRIVACY
                    if (shouldShowCategory(SettingCategory.DATA) && matchData) {
                        item(key = "card_your_data") {
                            PulseSettingsHeader(title = "YOUR DATA & BACKUPS")
                            PulseSettingsCard {
                                PulseSettingRow(
                                    title = "Replay & Stats",
                                    subtitle = "Your top songs, artists, albums and genres",
                                    leadingIcon = PulseIcons.Insights,
                                    showChevron = true,
                                    onClick = { navController.navigate(AnalyticsDestination) },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Daily Song Analytics & Play Data",
                                    subtitle = if (dailyAnalyticsEnabled) "Tracking daily plays and song stats" else "Tracking disabled to save storage",
                                    leadingIcon = PulseIcons.GraphicEq,
                                    switchState = (dailyAnalyticsEnabled to { viewModel.setDailyAnalyticsEnabled(it) }),
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Clear Analytics & Play History",
                                    subtitle = "Delete all stored playback history events to reclaim storage",
                                    leadingIcon = PulseIcons.Delete,
                                    iconContainerColor = Color(0x1AEF4444),
                                    iconTintOverride = Color(0xFFEF4444),
                                    showChevron = true,
                                    onClick = {
                                        viewModel.clearAllAnalyticsData {
                                            sharedViewModel.makeToast("Analytics and play data deleted from storage")
                                        }
                                    },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Import playlist from other streaming apps",
                                    subtitle = "Import playlists from Spotify, Apple Music, YouTube Music, or M3U",
                                    leadingIcon = PulseIcons.Download,
                                    showChevron = true,
                                    onClick = { showImportLinkDialog = true },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = stringResource(Res.string.auto_backup),
                                    subtitle = stringResource(Res.string.auto_backup_description),
                                    leadingIcon = PulseIcons.Sync,
                                    switchState = (autoBackupEnabled to { viewModel.setAutoBackupEnabled(it) }),
                                )
                                if (autoBackupEnabled) {
                                    PulseSettingDivider()
                                    val frequencies = listOf(
                                        DataStoreManager.AUTO_BACKUP_FREQUENCY_DAILY to "Daily",
                                        DataStoreManager.AUTO_BACKUP_FREQUENCY_WEEKLY to "Weekly",
                                        DataStoreManager.AUTO_BACKUP_FREQUENCY_MONTHLY to "Monthly",
                                    )
                                    PulseSettingRow(
                                        title = "Backup frequency",
                                        subtitle = "How often automatic backups are saved",
                                        leadingIcon = PulseIcons.History,
                                        trailingText = frequencies.firstOrNull { it.first == autoBackupFrequency }?.second ?: "Daily",
                                        showChevron = true,
                                        onClick = {
                                            viewModel.setAlertData(
                                                SettingAlertState(
                                                    title = "Auto Backup Frequency",
                                                    selectOne = SettingAlertState.SelectData(
                                                        listSelect = frequencies.map { (key, label) -> (key == autoBackupFrequency) to label },
                                                    ),
                                                    confirm = strChange to { state ->
                                                        val picked = state.selectOne?.getSelected()
                                                        frequencies.firstOrNull { it.second == picked }?.first?.let {
                                                            viewModel.setAutoBackupFrequency(it)
                                                        }
                                                    },
                                                    dismiss = strCancel,
                                                ),
                                            )
                                        },
                                    )
                                }
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Export data",
                                    subtitle = "Settings and listening history as one backup file",
                                    leadingIcon = PulseIcons.ArrowOutward,
                                    showChevron = true,
                                    onClick = { backupLauncher.launch() },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Import data",
                                    subtitle = "Restores settings and history onto this device",
                                    leadingIcon = PulseIcons.Download,
                                    showChevron = true,
                                    onClick = { restoreLauncher.launch() },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "Anonymous analytics & crash reports",
                                    subtitle = "Share anonymous diagnostics to improve stability",
                                    leadingIcon = PulseIcons.Insights,
                                    switchState = (analyticsEnabled to { viewModel.setAnalyticsEnabled(it) }),
                                )
                            }
                        }
                    }

                    // 7. SYSTEM, LANGUAGE & ABOUT
                    if (shouldShowCategory(SettingCategory.SYSTEM) && matchLanguage) {
                        item(key = "card_language") {
                            PulseSettingsHeader(title = "LANGUAGE & REGION")
                            PulseSettingsCard {
                                PulseSettingRow(
                                    title = "App language",
                                    subtitle = SUPPORTED_LANGUAGE.getLanguageFromCode(language ?: "en-US"),
                                    leadingIcon = PulseIcons.Help,
                                    showChevron = true,
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = strLanguage,
                                                selectOne = SettingAlertState.SelectData(
                                                    listSelect = SUPPORTED_LANGUAGE.items.map {
                                                        (it.toString() == SUPPORTED_LANGUAGE.getLanguageFromCode(language ?: "en-US")) to it.toString()
                                                    },
                                                ),
                                                confirm = strChange to { state ->
                                                    val code = SUPPORTED_LANGUAGE.getCodeFromLanguage(state.selectOne?.getSelected() ?: "English")
                                                    viewModel.setBasicAlertData(
                                                        SettingBasicAlertState(
                                                            title = strWarning,
                                                            message = strChangeLanguageWarning,
                                                            confirm = strChange to {
                                                                sharedViewModel.activityRecreate()
                                                                viewModel.setBasicAlertData(null)
                                                                viewModel.changeLanguage(code)
                                                            },
                                                            dismiss = strCancel,
                                                        ),
                                                    )
                                                },
                                                dismiss = strCancel,
                                            ),
                                        )
                                    },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = stringResource(Res.string.content_country),
                                    subtitle = location ?: "Default",
                                    leadingIcon = PulseIcons.TipsAndUpdates,
                                    showChevron = true,
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = strContentCountry,
                                                selectOne = SettingAlertState.SelectData(
                                                    listSelect = SUPPORTED_LOCATION.items.map { item ->
                                                        (item.toString() == location) to item.toString()
                                                    },
                                                ),
                                                confirm = strChange to { state ->
                                                    viewModel.changeLocation(state.selectOne?.getSelected() ?: "US")
                                                },
                                                dismiss = strCancel,
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                    }

                    if (shouldShowCategory(SettingCategory.SYSTEM) && matchAdvanced) {
                        item(key = "card_advanced") {
                            PulseSettingsHeader(title = "ABOUT & SYSTEM")
                            PulseSettingsCard {
                                PulseSettingRow(
                                    title = "Check for updates",
                                    subtitle = checkForUpdateSubtitle,
                                    leadingIcon = PulseIcons.Update,
                                    trailingText = when {
                                        isCheckingUpdate -> "Checking"
                                        availableUpdate != null -> availableUpdate?.tagName
                                        else -> null
                                    },
                                    showChevron = !isCheckingUpdate,
                                    onClick = {
                                        val pending = availableUpdate
                                        if (pending != null) {
                                            sharedViewModel.setShowUpdateDialog(true)
                                        } else {
                                            coroutineScope.launch {
                                                sharedViewModel.makeToast("Checking for updates...")
                                                sharedViewModel.checkForAppUpdate(silent = false)
                                            }
                                        }
                                    },
                                    bottomContent =
                                        when {
                                            isCheckingUpdate -> {
                                                {
                                                    ExpressiveIndeterminateWavyBar(
                                                        modifier = Modifier.fillMaxWidth().height(8.dp),
                                                    )
                                                }
                                            }
                                            updateDownloadState is SharedViewModel.UpdateDownloadState.Downloading -> {
                                                val dl = updateDownloadState as SharedViewModel.UpdateDownloadState.Downloading
                                                {
                                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        if (dl.totalBytes > 0L || dl.progress > 0f) {
                                                            ExpressiveWavyProgressBar(
                                                                progress = { dl.progress },
                                                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                                            )
                                                        } else {
                                                            ExpressiveIndeterminateWavyBar(
                                                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                                            )
                                                        }
                                                        Text(
                                                            text = "Downloading update ${(dl.progress * 100).toInt().coerceIn(0, 100)}%",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                            updateDownloadState is SharedViewModel.UpdateDownloadState.ReadyToInstall -> {
                                                {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        ExpressiveLoadingSpinner(
                                                            modifier = Modifier.size(22.dp),
                                                            contained = false,
                                                        )
                                                        Text(
                                                            text = "Installing update & restarting...",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.primary,
                                                        )
                                                    }
                                                }
                                            }
                                            else -> null
                                        },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = stringResource(Res.string.auto_check_for_update),
                                    subtitle = stringResource(Res.string.auto_check_for_update_description),
                                    leadingIcon = PulseIcons.Sync,
                                    switchState = (autoCheckUpdate to { viewModel.setAutoCheckUpdate(it) }),
                                )
                                PulseSettingDivider()
                                val channels = listOf(
                                    DataStoreManager.GITHUB to stringResource(Res.string.github),
                                    DataStoreManager.GITHUB_FOSS_NIGHTLY to "GitHub Nightly",
                                )
                                PulseSettingRow(
                                    title = stringResource(Res.string.update_channel),
                                    subtitle = channels.firstOrNull { it.first == updateChannel }?.second ?: "GitHub Release",
                                    leadingIcon = PulseIcons.Update,
                                    trailingText = if (updateChannel == DataStoreManager.GITHUB_FOSS_NIGHTLY) "Nightly" else "Stable",
                                    showChevron = true,
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = "Update Channel",
                                                selectOne = SettingAlertState.SelectData(
                                                    listSelect = channels.map { (key, label) -> (key == updateChannel) to label },
                                                ),
                                                confirm = strChange to { state ->
                                                    val picked = state.selectOne?.getSelected()
                                                    channels.firstOrNull { it.second == picked }?.first?.let {
                                                        viewModel.setUpdateChannel(it)
                                                    }
                                                },
                                                dismiss = strCancel,
                                            ),
                                        )
                                    },
                                )
                                WindowsTrustSealSettingsRow(
                                    isDark = com.pulse.music.ui.theme.isDarkTheme(themeMode),
                                    titleColor = settingsColors.titleText,
                                    subtitleColor = settingsColors.subtitleText,
                                    cardBackground = settingsColors.cardBackground,
                                    divider = { PulseSettingDivider() },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = "About Pulse Music",
                                    subtitle = "Version ${VersionManager.getVersionName()} (Build ${VersionManager.getVersionCode()}) • Owned and developed by Manikandan",
                                    leadingIcon = PulseIcons.Info,
                                    showChevron = true,
                                    onClick = { navController.navigate(CreditDestination) },
                                )
                                PulseSettingDivider()
                                PulseSettingRow(
                                    title = stringResource(Res.string.third_party_libraries),
                                    subtitle = stringResource(Res.string.description_and_licenses),
                                    leadingIcon = PulseIcons.LibraryMusic,
                                    showChevron = true,
                                    onClick = { showThirdPartyLibraries = true },
                                )
                            }
                        }
                    }

                    item(key = "end_padding") {
                        Spacer(Modifier.height(28.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "Designed & Developed by Manikandan",
                                style = typo().bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = settingsColors.iconTint,
                                    letterSpacing = 0.2.sp,
                                ),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Owned and developed by Manikandan • Version ${VersionManager.getVersionName()} (Build ${VersionManager.getVersionCode()})",
                                style = typo().bodySmall.copy(
                                    color = settingsColors.subtitleText,
                                ),
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        EndOfPage(withoutCredit = true)
                    }
                }
            }
        }
    }

    // YOUTUBE ACCOUNT MANAGEMENT DIALOG
    if (showYouTubeAccountDialog) {
        AlertDialog(
            onDismissRequest = { showYouTubeAccountDialog = false },
            containerColor = settingsColors.cardBackground,
            titleContentColor = settingsColors.titleText,
            textContentColor = settingsColors.subtitleText,
            title = {
                Text(
                    text = "YouTube Account",
                    style = typo().titleMedium,
                    color = settingsColors.titleText,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Signed in as: ${if (!ytAccountName.isNullOrBlank()) ytAccountName else "Connected YouTube Account"}",
                        style = typo().bodyMedium,
                        color = settingsColors.titleText,
                    )
                    Text(
                        text = "Your playlists, liked songs, subscriptions, and history are synchronized with YouTube Music.",
                        style = typo().bodySmall,
                        color = settingsColors.subtitleText,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showYouTubeAccountDialog = false
                        navController.navigate(LoginDestination)
                    },
                ) {
                    Text(text = "Switch Account", color = settingsColors.titleText)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.logOutAllYouTube()
                        showYouTubeAccountDialog = false
                        sharedViewModel.makeToast("Signed out from YouTube")
                    },
                ) {
                    Text(text = "YouTube Logout", color = Color(0xFFEF4444))
                }
            },
        )
    }

    // SPOTIFY ACCOUNT MANAGEMENT DIALOG
    if (showSpotifyAccountDialog) {
        AlertDialog(
            onDismissRequest = { showSpotifyAccountDialog = false },
            containerColor = settingsColors.cardBackground,
            title = {
                Text(
                    text = "Spotify Account",
                    style = typo().titleMedium,
                    color = settingsColors.titleText,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Signed in as: ${if (spotifyAccountName.isNotBlank()) spotifyAccountName else "Connected Spotify Account"}",
                        style = typo().bodyMedium,
                        color = settingsColors.titleText,
                    )
                    Text(
                        text = "Your Spotify playlists are synced to your library and Canvas videos are enabled.",
                        style = typo().bodySmall,
                        color = settingsColors.subtitleText,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSpotifyAccountDialog = false
                        navController.navigate(SpotifyLoginDestination)
                    },
                ) {
                    Text(text = "Switch Account", color = settingsColors.titleText)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.setSpotifyLogIn(false)
                        showSpotifyAccountDialog = false
                        sharedViewModel.makeToast("Signed out from Spotify")
                    },
                ) {
                    Text(text = "Spotify Logout", color = Color(0xFFEF4444))
                }
            },
        )
    }

    // DEV LOGIN / COOKIE IMPORT BOTTOM SHEET
    if (showDevLoginSheet) {
        DevLogInBottomSheet(
            onDismiss = { showDevLoginSheet = false },
            onDone = { cookie ->
                coroutineScope.launch {
                    val success = viewModel.addAccount(cookie)
                    if (success) {
                        sharedViewModel.makeToast("YouTube account connected successfully")
                        showDevLoginSheet = false
                    } else {
                        sharedViewModel.makeToast("Failed to connect YouTube account")
                    }
                }
            },
            type = DevLogInType.YouTube,
        )
    }

    if (showColorPickerDialog) {
        val presetColors =
            listOf(
                "FFC05800",
                "FF713600",
                "FF38240D",
                "FFE08334",
                "FFF3B574",
                "FFD97724",
                "FFA45A28",
                "FF8B4513",
                "FFFFCA28",
                "FFFDFBD4",
            )
        var pendingHex by rememberSaveable { mutableStateOf(customThemeColorHex.takeLast(6)) }
        val parsedColor = parseThemeColorHex(pendingHex)
        AlertDialog(
            onDismissRequest = { showColorPickerDialog = false },
            containerColor = settingsColors.cardBackground,
            titleContentColor = settingsColors.titleText,
            textContentColor = settingsColors.subtitleText,
            title = { Text(text = "Accent Color", style = typo().titleSmall, color = settingsColors.titleText) },
            text = {
                Column {
                    presetColors.chunked(5).forEach { rowColors ->
                        Row(modifier = Modifier.padding(vertical = 4.dp)) {
                            rowColors.forEach { hex ->
                                val color = parseThemeColorHex(hex) ?: Color.Gray
                                val isSelected = pendingHex.equals(hex.takeLast(6), ignoreCase = true)
                                Box(
                                    modifier =
                                        Modifier
                                            .padding(4.dp)
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(color)
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                shape = RoundedCornerShape(10.dp),
                                            ).clickable { pendingHex = hex.takeLast(6) },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextField(
                        value = pendingHex,
                        onValueChange = { pendingHex = it.take(8) },
                        label = { Text("Hex Color Code") },
                        singleLine = true,
                        isError = parsedColor == null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = parsedColor != null,
                    onClick = {
                        parsedColor?.let {
                            val argb = "FF${pendingHex.takeLast(6).uppercase()}"
                            sharedViewModel.setCustomThemeColor(argb)
                            sharedViewModel.setThemeColorSource(DataStoreManager.THEME_COLOR_CUSTOM)
                        }
                        showColorPickerDialog = false
                    },
                ) { Text(text = stringResource(Res.string.change)) }
            },
            dismissButton = {
                TextButton(onClick = { showColorPickerDialog = false }) {
                    Text(text = stringResource(Res.string.cancel))
                }
            },
        )
    }

    // DIALOGS & OVERLAYS
    if (showImportLinkDialog) {
        ImportLinkDialog(
            onDismiss = { showImportLinkDialog = false },
            onImportUrl = { url ->
                importViewModel.importFromUrl(url)
            },
        )
    }

    importState?.let { progress ->
        ImportProgressDialog(
            progress = progress,
            onDismiss = importViewModel::dismiss,
        )
    }

    val showLoadingDialog by viewModel.showLoadingDialog.collectAsStateWithLifecycle()
    if (showLoadingDialog.first) {
        LoadingDialog(true, showLoadingDialog.second)
    }

    val basisAlertData by viewModel.basicAlertData.collectAsStateWithLifecycle()
    if (basisAlertData != null) {
        val alertBasicState = basisAlertData ?: return
        AlertDialog(
            onDismissRequest = { viewModel.setBasicAlertData(null) },
            containerColor = settingsColors.cardBackground,
            titleContentColor = settingsColors.titleText,
            textContentColor = settingsColors.subtitleText,
            title = { Text(text = alertBasicState.title, style = typo().titleSmall, color = settingsColors.titleText) },
            text = {
                if (alertBasicState.message != null) {
                    Text(text = alertBasicState.message)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        alertBasicState.confirm.second.invoke()
                        viewModel.setBasicAlertData(null)
                    },
                ) {
                    Text(text = alertBasicState.confirm.first)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setBasicAlertData(null) }) {
                    Text(text = alertBasicState.dismiss)
                }
            },
        )
    }

    val alertData by viewModel.alertData.collectAsStateWithLifecycle()
    if (alertData != null) {
        val alertState = alertData ?: return
        AlertDialog(
            onDismissRequest = { viewModel.setAlertData(null) },
            containerColor = settingsColors.cardBackground,
            titleContentColor = settingsColors.titleText,
            textContentColor = settingsColors.subtitleText,
            title = { Text(text = alertState.title, style = typo().titleSmall, color = settingsColors.titleText) },
            text = {
                if (alertState.message != null) {
                    Column {
                        Text(text = alertState.message)
                        if (alertState.textField != null) {
                            val verify = alertState.textField.verifyCodeBlock?.invoke(alertState.textField.value) ?: (true to null)
                            TextField(
                                value = alertState.textField.value,
                                onValueChange = {
                                    viewModel.setAlertData(
                                        alertState.copy(
                                            textField = alertState.textField.copy(value = it),
                                        ),
                                    )
                                },
                                isError = !verify.first,
                                label = { Text(text = alertState.textField.label) },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            )
                        }
                    }
                } else if (alertState.selectOne != null) {
                    LazyColumn(
                        Modifier.padding(vertical = 6.dp).heightIn(0.dp, 500.dp),
                    ) {
                        items(
                            items = alertState.selectOne.listSelect,
                            key = { it.second },
                            contentType = { "select_one_row" },
                        ) { item ->
                            val onSelect = {
                                viewModel.setAlertData(
                                    alertState.copy(
                                        selectOne = alertState.selectOne.copy(
                                            listSelect = alertState.selectOne.listSelect.map {
                                                (it == item) to it.second
                                            },
                                        ),
                                    ),
                                )
                            }
                            Row(
                                Modifier
                                    .padding(vertical = 4.dp)
                                    .clickable { onSelect.invoke() }
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = item.first,
                                    onClick = { onSelect.invoke() },
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = item.second,
                                    style = typo().bodyMedium,
                                    maxLines = 1,
                                    modifier = Modifier.fillMaxWidth().basicMarquee(),
                                )
                            }
                        }
                    }
                } else if (alertState.multipleSelect != null) {
                    LazyColumn(Modifier.padding(vertical = 6.dp)) {
                        items(
                            items = alertState.multipleSelect.listSelect,
                            key = { it.second },
                            contentType = { "multi_select_row" },
                        ) { item ->
                            val onCheck = {
                                viewModel.setAlertData(
                                    alertState.copy(
                                        multipleSelect = alertState.multipleSelect.copy(
                                            listSelect = alertState.multipleSelect.listSelect.map {
                                                if (it == item) (!it.first to it.second) else it
                                            },
                                        ),
                                    ),
                                )
                            }
                            Row(
                                Modifier
                                    .padding(vertical = 4.dp)
                                    .clickable { onCheck.invoke() }
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = item.first,
                                    onCheckedChange = { onCheck.invoke() },
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(text = item.second, style = typo().bodyMedium, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        alertState.confirm.second.invoke(alertState)
                        viewModel.setAlertData(null)
                    },
                ) {
                    Text(text = alertState.confirm.first)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setAlertData(null) }) {
                    Text(text = alertState.dismiss)
                }
            },
        )
    }

    if (showThirdPartyLibraries) {
        val libraries by produceLibraries {
            Res.readBytes("files/aboutlibraries.json").decodeToString()
        }
        val lazyListState = rememberLazyListState()
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            modifier = Modifier.fillMaxHeight(),
            onDismissRequest = { showThirdPartyLibraries = false },
            containerColor = settingsColors.cardBackground,
            scrimColor = Color.Black.copy(alpha = .7f),
            sheetState = sheetState,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
            shape = RectangleShape,
        ) {
            val surfaceContainerHighestColor = MaterialTheme.colorScheme.surfaceContainerHighest
            val onSurfaceColor = MaterialTheme.colorScheme.onSurface
            LibrariesContainer(
                libraries?.copy(
                    libraries = libraries?.libraries?.distinctBy { it.name }?.toImmutableList() ?: emptyList<Library>().toImmutableList(),
                ),
                Modifier.fillMaxSize(),
                lazyListState = lazyListState,
                contentPadding = innerPadding,
                colors = LibraryDefaults.libraryColors(
                    licenseChipColors = object : ChipColors {
                        override val containerColor: Color get() = surfaceContainerHighestColor
                        override val contentColor: Color get() = onSurfaceColor
                    },
                ),
                header = {
                    item {
                        TopAppBar(
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            title = {
                                Text(
                                    text = stringResource(Res.string.third_party_libraries),
                                    style = typo().titleMedium,
                                    color = settingsColors.titleText,
                                )
                            },
                            navigationIcon = {
                                Box(Modifier.padding(horizontal = 5.dp)) {
                                    RippleIconButton(
                                        PulseIcons.ArrowBackIosNew,
                                        Modifier.size(32.dp),
                                        true,
                                        tint = settingsColors.titleText,
                                    ) {
                                        coroutineScope.launch {
                                            sheetState.hide()
                                            showThirdPartyLibraries = false
                                        }
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                        )
                    }
                },
            )
        }
    }

    // AUDIO SOURCES DIALOG
    if (showAudioSourcesDialog) {
        val sourceOptions = listOf(
            Triple(
                DataStoreManager.MUSIC_SOURCE_AUTO,
                "Auto (YouTube + Spotify + JioSaavn)",
                "Blends live top artists, charts, AI picks & streams across all 3 sources",
            ),
            Triple(
                DataStoreManager.MUSIC_SOURCE_JIOSAAVN,
                "JioSaavn Priority",
                "Prioritizes JioSaavn 320kbps AAC streams, top charts, playlists & artists",
            ),
            Triple(
                DataStoreManager.MUSIC_SOURCE_YOUTUBE,
                "YouTube Music Priority",
                "Prioritizes YouTube Music regional charts, top artists & OPUS streams",
            ),
            Triple(
                DataStoreManager.MUSIC_SOURCE_SPOTIFY,
                "Spotify Priority",
                "Prioritizes your live Spotify top artists, personalized charts & playlists",
            ),
        )
        AlertDialog(
            onDismissRequest = { showAudioSourcesDialog = false },
            containerColor = settingsColors.cardBackground,
            titleContentColor = settingsColors.titleText,
            textContentColor = settingsColors.subtitleText,
            title = {
                Text(
                    text = "Music Sources & Top Artists",
                    style = typo().titleMedium,
                    color = settingsColors.titleText,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose how Pulse Music ranks live Top Artists and resolves streams on Home:",
                        style = typo().bodySmall,
                        color = settingsColors.subtitleText,
                    )
                    sourceOptions.forEach { (key, title, desc) ->
                        val selected = primaryMusicSource == key
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            ),
                            onClick = {
                                coroutineScope.launch {
                                    dataStoreManager.setPrimaryMusicSource(key)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = typo().bodyMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else settingsColors.titleText,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = desc,
                                        style = typo().bodySmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else settingsColors.subtitleText,
                                    )
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(PulseIcons.LibraryMusic, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Offline device MP3 / FLAC / M4A files always remain available.",
                            style = typo().bodySmall,
                            color = settingsColors.subtitleText,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAudioSourcesDialog = false }) {
                    Text("Done", color = settingsColors.titleText)
                }
            },
        )
    }

    // LOCAL FOLDER SELECTION DIALOG
    if (showLocalFolderDialog) {
        AlertDialog(
            onDismissRequest = { showLocalFolderDialog = false },
            containerColor = settingsColors.cardBackground,
            titleContentColor = settingsColors.titleText,
            textContentColor = settingsColors.subtitleText,
            title = {
                Text(
                    text = "Local Music Folders",
                    style = typo().titleMedium,
                    color = settingsColors.titleText,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pulse Music automatically indexes all supported audio formats (.flac, .mp3, .m4a, .wav, .opus) across your storage folders:",
                        style = typo().bodySmall,
                        color = settingsColors.subtitleText,
                    )
                    Text("• /Music", style = typo().bodyMedium, color = settingsColors.titleText)
                    Text("• /Download", style = typo().bodyMedium, color = settingsColors.titleText)
                    Text("• /Audio & Podcasts", style = typo().bodyMedium, color = settingsColors.titleText)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLocalFolderDialog = false
                        sharedViewModel.makeToast("Scanning device storage for local tracks...")
                    },
                ) {
                    Text("Rescan Storage", color = settingsColors.titleText)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocalFolderDialog = false }) {
                    Text("Close", color = settingsColors.subtitleText)
                }
            },
        )
    }

    // EQUALIZER & SOUND EFFECTS DIALOG
    if (showSoundEffectsDialog) {
        val eqEnabled by viewModel.equalizerEnabled.collectAsStateWithLifecycle()
        AlertDialog(
            onDismissRequest = { showSoundEffectsDialog = false },
            containerColor = settingsColors.cardBackground,
            titleContentColor = settingsColors.titleText,
            textContentColor = settingsColors.subtitleText,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Studio EQ & Spatial Audio",
                        style = typo().titleMedium,
                        color = settingsColors.titleText,
                    )
                    IconButton(onClick = { showSoundEffectsDialog = false }) {
                        Icon(PulseIcons.Close, contentDescription = "Close", tint = settingsColors.titleText)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PulseSettingsCard {
                        PulseSettingRow(
                            title = "Parametric 10-Band EQ",
                            subtitle = if (eqEnabled) "Peaking biquad EQ active (31Hz - 16kHz)" else "Tap switch to shape frequency curve",
                            leadingIcon = PulseIcons.GraphicEq,
                            switchState = (eqEnabled to { viewModel.setEqualizerEnabled(it) }),
                        )
                        if (eqEnabled) {
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                                EqualizerSection(viewModel)
                            }
                        }
                    }

                    PulseSettingsCard {
                        PulseSettingRow(
                            title = "Device Hardware DSP",
                            subtitle = "Launch device vendor equalizer (SoundAlive, Dolby, Dirac)",
                            leadingIcon = PulseIcons.Tune,
                            showChevron = true,
                            onClick = {
                                resultLauncher.launch()
                            },
                        )
                    }

                    PulseSettingsCard {
                        PulseSettingRow(
                            title = "Spatial 8D & Cinematic Audio",
                            subtitle = stringResource(Res.string.cinematic_audio_description),
                            leadingIcon = PulseIcons.Headphones,
                            switchState = (cinematicAudioEnabled to { viewModel.setCinematicAudioEnabled(it) }),
                        )
                        AnimatedVisibility(visible = cinematicAudioEnabled) {
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                                CinematicAudioSection(viewModel)
                            }
                        }
                        PulseSettingDivider()
                        PulseSettingRow(
                            title = "Dolby Atmos",
                            subtitle = if (isDolbyAtmosSupported) {
                                stringResource(Res.string.dolby_atmos_description)
                            } else {
                                stringResource(Res.string.dolby_atmos_unsupported)
                            },
                            badgeText = if (!isDolbyAtmosSupported) "UNSUPPORTED" else null,
                            badgeBg = if (!isDolbyAtmosSupported) Color(0x229CA3AF) else null,
                            badgeTextColor = if (!isDolbyAtmosSupported) settingsColors.subtitleText else null,
                            leadingIcon = PulseIcons.GraphicEq,
                            switchState = ((isDolbyAtmosSupported && dolbyAtmosEnabled) to {
                                if (isDolbyAtmosSupported) {
                                    viewModel.setDolbyAtmosEnabled(it)
                                } else {
                                    sharedViewModel.makeToast("Dolby Audio requires a device with native Dolby Atmos or Spatial Audio support")
                                }
                            }),
                            enabled = isDolbyAtmosSupported,
                        )
                        AnimatedVisibility(visible = isDolbyAtmosSupported && dolbyAtmosEnabled) {
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                                PulseSettingDivider()
                                DolbyAtmosSection(viewModel)
                            }
                        }
                        PulseSettingDivider()
                        PulseSettingRow(
                            title = stringResource(Res.string.audio_delay),
                            subtitle = stringResource(Res.string.audio_delay_description),
                            leadingIcon = PulseIcons.Tune,
                            switchState = (delayEnabled to { viewModel.setDelayEnabled(it) }),
                        )
                        AnimatedVisibility(visible = delayEnabled) {
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                                DelaySection(viewModel)
                            }
                        }
                        PulseSettingDivider()
                        PulseSettingRow(
                            title = stringResource(Res.string.audio_reverb),
                            subtitle = stringResource(Res.string.audio_reverb_description),
                            leadingIcon = PulseIcons.Tune,
                            switchState = (reverbEnabled to { viewModel.setReverbEnabled(it) }),
                        )
                        AnimatedVisibility(visible = reverbEnabled) {
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                                ReverbSection(viewModel)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSoundEffectsDialog = false }) {
                    Text("Done", color = settingsColors.titleText)
                }
            },
        )
    }
}

private enum class SettingCategory(
    val label: String,
    val icon: ImageVector,
    val subtitle: String,
) {
    ALL("All", PulseIcons.Settings, "Every setting in one clean feed"),
    ACCOUNTS("Accounts", PulseIcons.PeopleAlt, "YouTube, Spotify & Listen Together rooms"),
    AUDIO("Audio & EQ", PulseIcons.GraphicEq, "Hi-Res stream, USB DAC, EQ & ear safety"),
    PLAYBACK("Playback", PulseIcons.PlayCircle, "Crossfade, Automix, Discovery & queue"),
    APPEARANCE("Look & Lyrics", PulseIcons.Lyrics, "Themes, accent colors & synced lyrics"),
    STORAGE("Storage", PulseIcons.LibraryMusic, "Downloads, local folders & caches"),
    DATA("Data", PulseIcons.Insights, "Replay stats, backups & privacy"),
    SYSTEM("System", PulseIcons.Info, "Language, diagnostics & about Pulse"),
}
