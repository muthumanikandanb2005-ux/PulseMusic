package com.pulse.music.ui.screen.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import com.pulse.music.ui.icon.AutoGraph
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.platform.LocalUriHandler
import com.manikandan.domain.data.model.update.UpdateData
import com.pulse.music.ui.component.ExpressiveIndeterminateWavyBar
import com.pulse.music.ui.component.ExpressiveLoadingSpinner
import com.pulse.music.ui.component.ExpressiveWavyProgressBar
import com.pulse.music.ui.icon.Close
import com.pulse.music.ui.icon.Update
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.manikandan.domain.extension.upgradeArtworkUrl
import coil3.request.crossfade
import com.kmpalette.loader.rememberNetworkLoader
import com.kmpalette.rememberDominantColorState
import com.manikandan.common.CHART_SUPPORTED_COUNTRY
import com.manikandan.common.Config
import com.manikandan.domain.data.model.ai.RecommendedTrack
import com.manikandan.domain.data.model.browse.album.Track
import com.manikandan.domain.data.model.home.HomeItem
import com.manikandan.domain.data.model.home.chart.Chart
import com.manikandan.domain.data.model.home.chart.ItemArtist
import com.manikandan.domain.data.model.mood.Mood
import com.manikandan.domain.extension.now
import com.manikandan.domain.mediaservice.handler.PlaylistType
import com.manikandan.domain.mediaservice.handler.QueueData
import com.manikandan.domain.utils.toSongEntity
import com.manikandan.domain.utils.toTrack
import com.manikandan.logger.Logger
import com.pulse.music.Platform
import com.pulse.music.extension.angledGradientBackground
import com.pulse.music.extension.artworkScrimBrush
import com.pulse.music.extension.isScrollingUp
import com.pulse.music.extension.rgbFactor
import com.pulse.music.getPlatform
import com.pulse.music.ui.component.CenterLoadingBox
import com.pulse.music.ui.component.Chip
import com.pulse.music.ui.component.DropdownButton
import com.pulse.music.ui.component.EndOfPage
import com.pulse.music.ui.component.HomeItem
import com.pulse.music.ui.component.HomeItemContentPlaylist
import com.pulse.music.ui.component.HomeShimmer
import com.pulse.music.ui.component.ItemArtistChart
import com.pulse.music.ui.component.ListenTogetherBadgeButton
import com.pulse.music.ui.component.ListenTogetherIconButton
import com.pulse.music.ui.component.PixelExpressiveSurfaceCard
import com.pulse.music.ui.component.PixelMotion
import com.pulse.music.ui.component.PixelQuickPillButton
import com.pulse.music.ui.component.PixelSectionHeader
import com.pulse.music.ui.component.PixelTonalIconButton
import com.pulse.music.ui.component.pixelClickable
import com.pulse.music.ui.component.pixelScrollScale
import com.pulse.music.ui.component.pixelTapScale
import com.pulse.music.ui.component.pixelVerticalOverscroll
import com.pulse.music.ui.component.MoodMomentAndGenreHomeItem
import com.pulse.music.ui.component.NowPlayingBottomSheet
import com.pulse.music.ui.component.OfflineErrorState
import com.pulse.music.ui.component.QuickPicksItem
import com.pulse.music.ui.component.RippleIconButton
import com.pulse.music.ui.component.ShareSavedLyricsDialog
import com.pulse.music.ui.component.rememberHolderPainter
import com.pulse.music.ui.icon.ArrowForwardIos
import com.pulse.music.ui.icon.DownloadForOffline
import com.pulse.music.ui.icon.Favorite
import com.pulse.music.ui.icon.Groups
import com.pulse.music.ui.icon.History
import com.pulse.music.ui.icon.Info
import com.pulse.music.ui.icon.Insights
import com.pulse.music.ui.icon.Menu
import com.pulse.music.ui.icon.Notifications
import com.pulse.music.ui.icon.Settings
import com.pulse.music.ui.icon.TrendingUp
import com.pulse.music.ui.icon.Tune
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.icon.PlayArrow
import com.pulse.music.ui.navigation.destination.home.AnalyticsDestination
import com.pulse.music.ui.navigation.destination.home.CreditDestination
import com.pulse.music.ui.navigation.destination.home.HomeDestination
import com.pulse.music.ui.navigation.destination.home.ListenTogetherDestination
import com.pulse.music.ui.navigation.destination.home.ListenTogetherSettingsDestination
import com.pulse.music.ui.navigation.destination.home.MoodDestination
import com.pulse.music.ui.navigation.destination.home.NotificationDestination
import com.pulse.music.ui.navigation.destination.home.RecentlySongsDestination
import com.pulse.music.ui.navigation.destination.home.SettingsDestination
import com.pulse.music.utils.VersionManager
import com.pulse.music.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.pulse.music.ui.navigation.destination.list.ArtistDestination
import com.pulse.music.ui.navigation.destination.list.PlaylistDestination
import com.pulse.music.ui.navigation.destination.list.LocalPlaylistDestination
import com.manikandan.domain.data.model.home.IndianLanguagesCatalog
import com.manikandan.domain.data.model.searchResult.playlists.PlaylistsResult
import com.manikandan.domain.data.model.spotify.SpotifyRecentTrack
import com.pulse.music.ui.screen.library.LibraryDynamicPlaylistType
import com.pulse.music.ui.theme.LocalHighPerformanceMode
import com.pulse.music.ui.theme.PixelTypography
import com.pulse.music.ui.theme.desktopPanelDark
import com.pulse.music.ui.theme.typo
import com.pulse.music.viewModel.FOOTGUNS_STAR_KEY
import com.pulse.music.viewModel.HomeViewModel
import com.pulse.music.viewModel.ListState
import com.pulse.music.viewModel.SharedViewModel
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import dev.chrisbanes.haze.rememberHazeState
import io.ktor.http.Url
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.manikandan.domain.manager.DataStoreManager
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.app_name
import pulsemusic.composeapp.generated.resources.cancel
import pulsemusic.composeapp.generated.resources.chart
import pulsemusic.composeapp.generated.resources.do_not_show_again
import pulsemusic.composeapp.generated.resources.go_to_log_in_page
import pulsemusic.composeapp.generated.resources.good_afternoon
import pulsemusic.composeapp.generated.resources.good_evening
import pulsemusic.composeapp.generated.resources.good_morning
import pulsemusic.composeapp.generated.resources.good_night
import pulsemusic.composeapp.generated.resources.let_s_pick_a_playlist_for_you
import pulsemusic.composeapp.generated.resources.let_s_start_with_a_radio
import pulsemusic.composeapp.generated.resources.listen_together
import pulsemusic.composeapp.generated.resources.listening_history
import pulsemusic.composeapp.generated.resources.log_in_warning
import pulsemusic.composeapp.generated.resources.quick_picks
import pulsemusic.composeapp.generated.resources.top_artists
import pulsemusic.composeapp.generated.resources.warning
import pulsemusic.composeapp.generated.resources.welcome_back
import pulsemusic.composeapp.generated.resources.what_is_best_choice_today

@OptIn(ExperimentalMaterial3Api::class, ExperimentalHazeMaterialsApi::class)
@ExperimentalFoundationApi
@Composable
fun HomeScreen(
    onScrolling: (onTop: Boolean) -> Unit = {},
    viewModel: HomeViewModel =
        koinViewModel(),
    sharedViewModel: SharedViewModel =
        koinInject(),
    navController: NavController,
) {
    val coroutineScope = rememberCoroutineScope()
    val dataStoreManager: DataStoreManager = koinInject()
    val profileName by dataStoreManager.profileName.collectAsStateWithLifecycle(initialValue = "")
    val scrollState = rememberLazyListState()
    val isScrollingUp by scrollState.isScrollingUp()
    val accountInfo by viewModel.accountInfo.collectAsStateWithLifecycle()
    val homeData by viewModel.homeItemList.collectAsStateWithLifecycle()
    val newRelease by viewModel.newRelease.collectAsStateWithLifecycle()
    val chart by viewModel.chart.collectAsStateWithLifecycle()
    val moodMomentAndGenre by viewModel.exploreMoodItem.collectAsStateWithLifecycle()
    val chartLoading by viewModel.loadingChart.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    var accountShow by rememberSaveable {
        mutableStateOf(false)
    }
    val regionChart by viewModel.regionCodeChart.collectAsStateWithLifecycle()
    val reloadDestination by sharedViewModel.reloadDestination.collectAsStateWithLifecycle()
    val pullToRefreshState = rememberPullToRefreshState()
    var isRefreshing by remember { mutableStateOf(false) }
    val params by viewModel.params.collectAsStateWithLifecycle()
    val homeListState by viewModel.homeListState.collectAsStateWithLifecycle()
    val continuation by viewModel.continuation.collectAsStateWithLifecycle()
    val isSpotifyLoggedIn by viewModel.isSpotifyLoggedIn.collectAsStateWithLifecycle()
    val spotifyRecentlyPlayed by viewModel.spotifyRecentlyPlayed.collectAsStateWithLifecycle()
    val spotifyPlaylists by viewModel.spotifyPlaylists.collectAsStateWithLifecycle()
    val spotifyTrending by viewModel.spotifyTrending.collectAsStateWithLifecycle()
    val spotifyTrendingTracks by viewModel.spotifyTrendingTracks.collectAsStateWithLifecycle()
    val liveTopArtists by viewModel.liveTopArtists.collectAsStateWithLifecycle()
    val liveTopArtistsSourceLabel by viewModel.liveTopArtistsSourceLabel.collectAsStateWithLifecycle()
    val aiRecommendedTracks by viewModel.aiRecommendedTracks.collectAsStateWithLifecycle()
    val loadingAiRecommendations by viewModel.loadingAiRecommendations.collectAsStateWithLifecycle()
    val activeVibePrompt by viewModel.activeVibePrompt.collectAsStateWithLifecycle()
    val loadingVibeMix by viewModel.loadingVibeMix.collectAsStateWithLifecycle()
    val primaryMusicSource by viewModel.primaryMusicSource.collectAsStateWithLifecycle()
    val spotifyIndianPlaylists by viewModel.spotifyIndianPlaylists.collectAsStateWithLifecycle()
    val selectedSpotifyIndianLanguage by viewModel.selectedSpotifyIndianLanguage.collectAsStateWithLifecycle()
    val loadingSpotifyIndianPlaylists by viewModel.loadingSpotifyIndianPlaylists.collectAsStateWithLifecycle()
    val jioSaavnTrendingTracks by viewModel.jioSaavnTrendingTracks.collectAsStateWithLifecycle()
    val jioSaavnPlaylists by viewModel.jioSaavnPlaylists.collectAsStateWithLifecycle()
    val jioSaavnIndianPlaylists by viewModel.jioSaavnIndianPlaylists.collectAsStateWithLifecycle()
    val selectedJioSaavnIndianLanguage by viewModel.selectedJioSaavnIndianLanguage.collectAsStateWithLifecycle()
    val loadingJioSaavnIndianPlaylists by viewModel.loadingJioSaavnIndianPlaylists.collectAsStateWithLifecycle()
    var selectedFeedFilter by rememberSaveable { mutableStateOf(HomeFeedFilter.ALL) }

    val openAppTime by sharedViewModel.openAppTime.collectAsStateWithLifecycle()
    val shareLyricsPermissions by sharedViewModel.shareSavedLyrics.collectAsStateWithLifecycle()
    val availableUpdate by sharedViewModel.availableUpdate.collectAsStateWithLifecycle()
    val updateDownloadState by sharedViewModel.updateDownloadState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    val backgroundColor = MaterialTheme.colorScheme.background
    val isLightTheme = backgroundColor.luminance() > 0.5f
    // What is ACTUALLY painted behind this screen. The desktop shell wraps content in a rounded
    // panel (App.kt: surfaceContainer on light, desktopPanelDark on dark) — deliberately not
    // colorScheme.background — so a gradient tail aimed at colorScheme.background ends on the
    // wrong colour and draws a seam where the first item stops. Same light check as App.kt's
    // isLightScheme.
    val pageBackground =
        if (getPlatform() == Platform.Desktop) {
            if (isLightTheme) MaterialTheme.colorScheme.surfaceContainer else desktopPanelDark
        } else {
            backgroundColor
        }
    var topHeaderColor by remember {
        mutableStateOf(backgroundColor)
    }
    val animatedColor by animateColorAsState(topHeaderColor, tween(500))
    val mainHomeThumbnail by viewModel.mainHomeThumbnail.collectAsStateWithLifecycle()
    val networkLoader = rememberNetworkLoader(com.pulse.music.ui.component.SharedPaletteHttpClient.client)
    val dominantColorState =
        rememberDominantColorState(
            defaultColor = backgroundColor,
            defaultOnColor = backgroundColor,
            loader = networkLoader,
        )

    LaunchedEffect(mainHomeThumbnail) {
        mainHomeThumbnail?.let {
            dominantColorState.updateFrom(Url(it))
        }
    }

    val pixelPrimaryContainer = MaterialTheme.colorScheme.primaryContainer
    LaunchedEffect(dominantColorState, isLightTheme, pixelPrimaryContainer) {
        snapshotFlow { dominantColorState.color }.collect { dom ->
            val artTone = if (isLightTheme) lerp(dom, Color.White, 0.88f) else dom.rgbFactor(0.24f)
            val pixelTint =
                if (isLightTheme) {
                    pixelPrimaryContainer.copy(alpha = 0.75f)
                } else {
                    pixelPrimaryContainer.rgbFactor(0.32f)
                }
            topHeaderColor = lerp(artTone, pixelTint, 0.55f)
        }
    }

    var showRequestShareLyricsPermissions by rememberSaveable {
        mutableStateOf(false)
    }

    var topAppBarHeightPx by rememberSaveable {
        mutableIntStateOf(0)
    }

    val enableHeaderBlur = com.pulse.music.getPlatform() != com.pulse.music.Platform.Android && !LocalHighPerformanceMode.current
    val hazeState =
        rememberHazeState(
            blurEnabled = enableHeaderBlur,
        )

    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect {
                if (it <= 1) {
                    onScrolling.invoke(true)
                } else {
                    onScrolling.invoke(isScrollingUp)
                }
            }
    }

    val onRefresh: () -> Unit = {
        isRefreshing = true
        viewModel.getHomeItemList(params, forceRefreshSpotify = true)
        Logger.w("HomeScreen", "onRefresh")
    }
    LaunchedEffect(key1 = reloadDestination) {
        if (reloadDestination == HomeDestination::class) {
            if (scrollState.firstVisibleItemIndex > 1) {
                Logger.w("HomeScreen", "scrollState.firstVisibleItemIndex: ${scrollState.firstVisibleItemIndex}")
                scrollState.animateScrollToItem(0)
                sharedViewModel.reloadDestinationDone()
            } else {
                Logger.w("HomeScreen", "scrollState.firstVisibleItemIndex: ${scrollState.firstVisibleItemIndex}")
                onRefresh.invoke()
            }
        }
    }
    LaunchedEffect(key1 = loading) {
        if (!loading) {
            isRefreshing = false
            sharedViewModel.reloadDestinationDone()
            coroutineScope.launch {
                pullToRefreshState.animateToHidden()
            }
        }
    }
    LaunchedEffect(key1 = homeData) {
        accountShow = homeData.find { it.subtitle == accountInfo?.first } == null
    }
    LaunchedEffect(openAppTime, shareLyricsPermissions) {
        if ((openAppTime == 1 || openAppTime % 15 == 0) && openAppTime <= 60 && !shareLyricsPermissions) {
            showRequestShareLyricsPermissions = true
        } else {
            showRequestShareLyricsPermissions = false
        }
    }

    val shouldStartPaginate =
        remember {
            derivedStateOf {
                val layoutInfo = scrollState.layoutInfo
                homeListState != ListState.PAGINATION_EXHAUST &&
                    layoutInfo.totalItemsCount > 0 &&
                    (
                        layoutInfo.visibleItemsInfo
                            .lastOrNull()
                            ?.index ?: -9
                    ) >= (layoutInfo.totalItemsCount - 1)
            }
        }

    LaunchedEffect(key1 = shouldStartPaginate.value) {
        Logger.d("HomeScreen", "shouldStartPaginate: ${shouldStartPaginate.value}")
        Logger.d("HomeScreen", "homeListState: $homeListState")
        Logger.d("HomeScreen", "Continuation: $continuation")
        if (shouldStartPaginate.value && homeListState == ListState.IDLE) {
            viewModel.getContinueHomeItem(
                continuation,
            )
        }
    }

//    if (shouldShowGetDataSyncIdBottomSheet) {
//        GetDataSyncIdBottomSheet(
//            cookie = youTubeCookie,
//            onDismissRequest = {
//                shouldShowGetDataSyncIdBottomSheet = false
//            },
//        )
//    }




    if (showRequestShareLyricsPermissions) {
        ShareSavedLyricsDialog(
            onDismissRequest = {
                showRequestShareLyricsPermissions = false
                sharedViewModel.onDoneReview(
                    isDismissOnly = true,
                )
            },
            onConfirm = { contributor ->
                sharedViewModel.onDoneRequestingShareLyrics(
                    contributor,
                )
            },
        )
    }

    LaunchedEffect(Unit) {
        sharedViewModel.checkForAppUpdate(silent = true)
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val effectiveHeroUserName = profileName.trim().ifEmpty { accountInfo?.first?.trim().orEmpty() }
    val openHomeMenu: () -> Unit = { coroutineScope.launch { drawerState.open() } }
    val navigateFromMenu: (Any) -> Unit = { destination ->
        coroutineScope.launch {
            drawerState.close()
            navController.navigate(destination)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                drawerContentColor = MaterialTheme.colorScheme.onSurface,
                drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                windowInsets = WindowInsets(0, 0, 0, 0),
                modifier = Modifier.widthIn(max = 336.dp).fillMaxWidth(0.84f),
            ) {
                HomeMenuDrawerContent(
                    userName = effectiveHeroUserName,
                    isYouTubeConnected = !accountInfo?.first.isNullOrBlank(),
                    isSpotifyConnected = isSpotifyLoggedIn,
                    versionName = VersionManager.getVersionName(),
                    onOpenListenTogether = { navigateFromMenu(ListenTogetherDestination) },
                    onOpenListenTogetherSettings = { navigateFromMenu(ListenTogetherSettingsDestination) },
                    onOpenHistory = { navigateFromMenu(RecentlySongsDestination) },
                    onOpenAnalytics = { navigateFromMenu(AnalyticsDestination) },
                    onOpenNotifications = { navigateFromMenu(NotificationDestination) },
                    onOpenFavorites = {
                        navigateFromMenu(
                            LibraryDynamicPlaylistDestination(
                                type = LibraryDynamicPlaylistType.Favorite.toStringParams(),
                            ),
                        )
                    },
                    onOpenDownloads = {
                        navigateFromMenu(
                            LibraryDynamicPlaylistDestination(
                                type = LibraryDynamicPlaylistType.Downloaded.toStringParams(),
                            ),
                        )
                    },
                    onOpenSettings = { navigateFromMenu(SettingsDestination) },
                    onOpenCredits = { navigateFromMenu(CreditDestination) },
                    onClose = { coroutineScope.launch { drawerState.close() } },
                )
            }
        },
    ) {
        Box {
        PullToRefreshBox(
            modifier =
                if (enableHeaderBlur) {
                    Modifier.hazeSource(hazeState)
                } else {
                    Modifier
                },
            state = pullToRefreshState,
            onRefresh = onRefresh,
            isRefreshing = isRefreshing,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = isRefreshing,
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(
                                top =
                                    with(LocalDensity.current) {
                                        topAppBarHeightPx.toDp()
                                    },
                            ),
                    containerColor = PullToRefreshDefaults.indicatorContainerColor,
                    color = PullToRefreshDefaults.indicatorColor,
                    maxDistance = PullToRefreshDefaults.PositionalThreshold,
                )
            },
        ) {
            Crossfade(targetState = loading, label = "Home Shimmer") { loading ->
                if (!loading) {
                    val hasSpotifyHome = (isSpotifyLoggedIn && (
                        spotifyRecentlyPlayed.isNotEmpty() ||
                            spotifyTrendingTracks.isNotEmpty() ||
                            spotifyPlaylists.isNotEmpty() ||
                            spotifyTrending.isNotEmpty()
                        )) ||
                        spotifyTrending.isNotEmpty() ||
                        spotifyIndianPlaylists.isNotEmpty() ||
                        liveTopArtists.isNotEmpty() ||
                        aiRecommendedTracks.isNotEmpty() ||
                        jioSaavnTrendingTracks.isNotEmpty() ||
                        jioSaavnPlaylists.isNotEmpty() ||
                        jioSaavnIndianPlaylists.isNotEmpty()
                    if (homeData.isEmpty() && !hasSpotifyHome) {
                        OfflineErrorState(
                            onRetry = onRefresh,
                            onOpenDownloaded = {
                                navController.navigate(
                                    LibraryDynamicPlaylistDestination(
                                        type = LibraryDynamicPlaylistType.Downloaded.toStringParams(),
                                    ),
                                )
                            },
                        )
                        return@Crossfade
                    }
                    val quickPicksLabel = stringResource(Res.string.quick_picks)
                    val quickPicksIndex =
                        remember(homeData, quickPicksLabel) {
                            homeData.indexOfFirst { sec ->
                                val lower = sec.title.lowercase().trim()
                                lower == quickPicksLabel.lowercase().trim() ||
                                    lower in setOf("quick picks", "top picks", "song mixes", "விரைவுத் தேர்வுகள்", "गानों के मिक्स") ||
                                    lower.contains("quick pick") ||
                                    lower.contains("top pick")
                            }.takeIf { it >= 0 }
                                ?: homeData.indexOfFirst { sec ->
                                    sec.contents.count { it?.videoId?.isNotBlank() == true } >= 4 &&
                                        sec.contents.none { it?.playlistId != null }
                                }
                        }
                    val effectiveUserName = remember(profileName, accountInfo) {
                        profileName.trim().ifEmpty { accountInfo?.first?.trim().orEmpty() }
                    }
                    val promotedQuickPicks =
                        remember(homeData, quickPicksIndex) {
                            val qpItem = homeData.getOrNull(quickPicksIndex) ?: return@remember null
                            qpItem.copy(
                                contents =
                                    qpItem.contents.mapNotNull { ct ->
                                        ct?.copy(
                                            artists =
                                                ct.artists?.let { art ->
                                                    val tail = art.lastOrNull()
                                                    if (art.size > 1 && tail?.id == null && tail?.name?.any { it.isDigit() } == true) {
                                                        art.dropLast(1)
                                                    } else {
                                                        art
                                                    }
                                                },
                                        )
                                    },
                            )
                        }
                    val sourcePillLabel =
                        remember(primaryMusicSource, isSpotifyLoggedIn) {
                            when (primaryMusicSource) {
                                DataStoreManager.MUSIC_SOURCE_JIOSAAVN -> "JIOSAAVN PRIORITY"
                                DataStoreManager.MUSIC_SOURCE_SPOTIFY -> "SPOTIFY PRIORITY"
                                DataStoreManager.MUSIC_SOURCE_YOUTUBE -> "YOUTUBE MUSIC"
                                else ->
                                    if (isSpotifyLoggedIn) "YT + SPOTIFY + JIOSAAVN" else "YOUTUBE + JIOSAAVN"
                            }
                        }

                    LazyColumn(
                        state = scrollState,
                        modifier = Modifier.pixelVerticalOverscroll(),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        item(key = "home_hero_header", contentType = "hero") {
                            Box {
                                Box(
                                    modifier =
                                        Modifier
                                            .matchParentSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(animatedColor, animatedColor.copy(alpha = 0.55f), pageBackground),
                                                ),
                                            ),
                                ) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .height(140.dp)
                                                .align(Alignment.BottomCenter)
                                                .background(artworkScrimBrush(pageBackground)),
                                    )
                                }
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 15.dp),
                                ) {
                                    Spacer(
                                        Modifier.height(
                                            with(LocalDensity.current) { topAppBarHeightPx.toDp() } + 8.dp,
                                        ),
                                    )
                                    PixelHomeGreetingHero(
                                        userName = effectiveUserName,
                                        sourceBadgeText = sourcePillLabel,
                                        onSourceClick = { navController.navigate(SettingsDestination) },
                                        onJumpToQuickPicks =
                                            if (promotedQuickPicks != null) {
                                                {
                                                    selectedFeedFilter = HomeFeedFilter.QUICK_PICKS
                                                    coroutineScope.launch {
                                                        scrollState.animateScrollToItem(1)
                                                    }
                                                }
                                            } else {
                                                {
                                                    navController.navigate(
                                                        LibraryDynamicPlaylistDestination(
                                                            type = LibraryDynamicPlaylistType.Favorite.toStringParams(),
                                                        ),
                                                    )
                                                }
                                            },
                                        onOpenListenTogether = { navController.navigate(ListenTogetherDestination) },
                                        onOpenHistory = { navController.navigate(RecentlySongsDestination) },
                                        onOpenDownloads = {
                                            navController.navigate(
                                                LibraryDynamicPlaylistDestination(
                                                    type = LibraryDynamicPlaylistType.Downloaded.toStringParams(),
                                                ),
                                            )
                                        },
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    BoardFeedFilterStrip(
                                        selected = selectedFeedFilter,
                                        hasSpotify = isSpotifyLoggedIn || spotifyTrending.isNotEmpty() || spotifyIndianPlaylists.isNotEmpty() || spotifyTrendingTracks.isNotEmpty(),
                                        hasJioSaavn = jioSaavnTrendingTracks.isNotEmpty() || jioSaavnPlaylists.isNotEmpty() || jioSaavnIndianPlaylists.isNotEmpty(),
                                        onSelect = { selectedFeedFilter = it },
                                    )
                                }
                            }
                        }

                        availableUpdate?.let { update ->
                            item(key = "home_update_card", contentType = "update_card") {
                                Box(modifier = Modifier.padding(horizontal = 15.dp)) {
                                    HomeUpdateNotificationCard(
                                        update = update,
                                        downloadState = updateDownloadState,
                                        onDownload = {
                                            sharedViewModel.downloadAndInstallUpdate(update)
                                        },
                                        onDismiss = {
                                            sharedViewModel.dismissUpdate()
                                        },
                                    )
                                }
                            }
                        }

                        if (promotedQuickPicks != null &&
                            (selectedFeedFilter == HomeFeedFilter.ALL || selectedFeedFilter == HomeFeedFilter.QUICK_PICKS)
                        ) {
                            item(key = "home_quick_picks", contentType = "quick_picks") {
                                Box(modifier = Modifier.padding(horizontal = 15.dp)) {
                                    QuickPicks(
                                        homeItem = promotedQuickPicks,
                                        navController = navController,
                                        viewModel = viewModel,
                                    )
                                }
                            }
                        }

                        if (selectedFeedFilter == HomeFeedFilter.ALL || selectedFeedFilter == HomeFeedFilter.AI_STUDIO) {
                            item(key = "home_ai_vibe_studio", contentType = "ai_studio") {
                                Box(modifier = Modifier.padding(horizontal = 15.dp)) {
                                    AiRecommendedSongsSection(
                                        tracks = aiRecommendedTracks,
                                        isLoading = loadingAiRecommendations || loadingVibeMix,
                                        activeVibePrompt = activeVibePrompt,
                                        onTrackClick = { viewModel.playRecommendedTrack(it) },
                                        onRefresh = { viewModel.loadAiRecommendations(forceRefresh = true) },
                                        onGenerateVibe = { prompt, playNow ->
                                            viewModel.generateVibeMix(prompt, playImmediately = playNow)
                                        },
                                    )
                                }
                            }
                        }

                        val showSpotifySection =
                            (selectedFeedFilter == HomeFeedFilter.ALL || selectedFeedFilter == HomeFeedFilter.SPOTIFY) &&
                                (isSpotifyLoggedIn || spotifyTrendingTracks.isNotEmpty() || spotifyTrending.isNotEmpty() || spotifyIndianPlaylists.isNotEmpty())
                        if (showSpotifySection) {
                            if (isSpotifyLoggedIn && spotifyRecentlyPlayed.isNotEmpty()) {
                                item(key = "sp_recent_shelf", contentType = "spotify_tracks") {
                                    Box(modifier = Modifier.padding(horizontal = 15.dp)) {
                                        SpotifyRecentlyPlayedSection(
                                            tracks = spotifyRecentlyPlayed,
                                            onTrackClick = { viewModel.playSpotifyTrack(it) },
                                        )
                                    }
                                }
                            }
                            if (spotifyTrendingTracks.isNotEmpty()) {
                                item(key = "sp_trending_tracks_shelf", contentType = "spotify_tracks") {
                                    Box(modifier = Modifier.padding(horizontal = 15.dp)) {
                                        SpotifyTrendingSongsSection(
                                            tracks = spotifyTrendingTracks,
                                            onTrackClick = { viewModel.playSpotifyTrack(it) },
                                        )
                                    }
                                }
                            }
                            if (isSpotifyLoggedIn && spotifyPlaylists.isNotEmpty()) {
                                item(key = "sp_playlists_shelf", contentType = "spotify_playlists") {
                                    Box(modifier = Modifier.padding(horizontal = 15.dp)) {
                                        SpotifyPlaylistsSection(
                                            playlists = spotifyPlaylists,
                                            onPlaylistClick = { pl ->
                                                navController.navigate(
                                                    PlaylistDestination(
                                                        playlistId = pl.browseId,
                                                        isYourYouTubePlaylist = false,
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                            if (spotifyTrending.isNotEmpty()) {
                                item(key = "sp_trending_shelf", contentType = "spotify_playlists") {
                                    Box(modifier = Modifier.padding(horizontal = 15.dp)) {
                                        SpotifyTrendingSection(
                                            trending = spotifyTrending,
                                            onPlaylistClick = { pl ->
                                                navController.navigate(
                                                    PlaylistDestination(
                                                        playlistId = pl.browseId,
                                                        isYourYouTubePlaylist = false,
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                            if (spotifyIndianPlaylists.isNotEmpty() || loadingSpotifyIndianPlaylists) {
                                item(key = "sp_indian_lang_shelf", contentType = "spotify_playlists") {
                                    Box(modifier = Modifier.padding(horizontal = 15.dp)) {
                                        SpotifyIndianPlaylistsSection(
                                            playlists = spotifyIndianPlaylists,
                                            selectedLanguage = selectedSpotifyIndianLanguage,
                                            isLoadingLanguage = loadingSpotifyIndianPlaylists,
                                            onSelectLanguage = { viewModel.selectSpotifyIndianLanguage(it) },
                                            onPlaylistClick = { pl ->
                                                navController.navigate(
                                                    PlaylistDestination(
                                                        playlistId = pl.browseId,
                                                        isYourYouTubePlaylist = false,
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedFeedFilter == HomeFeedFilter.ALL || selectedFeedFilter == HomeFeedFilter.JIOSAAVN) {
                            if (jioSaavnTrendingTracks.isNotEmpty()) {
                                item(key = "jio_trending_shelf", contentType = "jiosaavn_tracks") {
                                    Box(modifier = Modifier.padding(horizontal = 15.dp)) {
                                        JioSaavnTrendingSongsSection(
                                            tracks = jioSaavnTrendingTracks,
                                            onTrackClick = { viewModel.playJioSaavnTrack(it) },
                                        )
                                    }
                                }
                            }
                            if (jioSaavnPlaylists.isNotEmpty()) {
                                item(key = "jio_playlists_shelf", contentType = "jiosaavn_playlists") {
                                    Box(modifier = Modifier.padding(horizontal = 15.dp)) {
                                        JioSaavnPlaylistsSection(
                                            playlists = jioSaavnPlaylists,
                                            onPlaylistClick = { pl ->
                                                navController.navigate(
                                                    PlaylistDestination(
                                                        playlistId = pl.browseId,
                                                        isYourYouTubePlaylist = false,
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                            if (jioSaavnIndianPlaylists.isNotEmpty() || loadingJioSaavnIndianPlaylists) {
                                item(key = "jio_indian_lang_shelf", contentType = "jiosaavn_playlists") {
                                    Box(modifier = Modifier.padding(horizontal = 15.dp)) {
                                        JioSaavnIndianPlaylistsSection(
                                            playlists = jioSaavnIndianPlaylists,
                                            selectedLanguage = selectedJioSaavnIndianLanguage,
                                            isLoadingLanguage = loadingJioSaavnIndianPlaylists,
                                            onSelectLanguage = { viewModel.selectJioSaavnIndianLanguage(it) },
                                            onPlaylistClick = { pl ->
                                                navController.navigate(
                                                    PlaylistDestination(
                                                        playlistId = pl.browseId,
                                                        isYourYouTubePlaylist = false,
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedFeedFilter == HomeFeedFilter.ALL) {
                            itemsIndexed(
                                items = homeData,
                                key = { index, item -> "home_sec_${index}_${item.title.orEmpty()}" },
                                contentType = { _, item -> item.title ?: "section" },
                            ) { index, item ->
                                if (index != quickPicksIndex) {
                                    Box(modifier = Modifier.padding(horizontal = 15.dp)) {
                                        HomeItem(
                                            navController = navController,
                                            data = item,
                                        )
                                    }
                                }
                            }
                            item(key = "home_paginating", contentType = "loading") {
                                AnimatedVisibility(
                                    homeListState == ListState.PAGINATING,
                                    enter = expandVertically() + fadeIn(tween(150, easing = PixelMotion.EmphasizedDecelerate)),
                                    exit = fadeOut(tween(110)) + shrinkVertically(),
                                ) {
                                    CenterLoadingBox(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .height(200.dp),
                                    )
                                }
                            }
                        }

                        if (homeListState == ListState.PAGINATION_EXHAUST && selectedFeedFilter == HomeFeedFilter.ALL) {
                            itemsIndexed(
                                items = newRelease,
                                key = { index, item -> "nr_${index}_${item.title}" },
                                contentType = { _, _ -> "new_release" },
                            ) { _, item ->
                                Box(
                                    modifier = Modifier.padding(horizontal = 15.dp),
                                ) {
                                    HomeItem(
                                        navController = navController,
                                        data = item,
                                    )
                                }
                            }
                            if (moodMomentAndGenre != null) {
                                item(key = "home_mood_genre", contentType = "moods") {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 15.dp),
                                    ) {
                                        moodMomentAndGenre?.let {
                                            MoodMomentAndGenre(
                                                mood = it,
                                                navController = navController,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (selectedFeedFilter == HomeFeedFilter.ALL || selectedFeedFilter == HomeFeedFilter.CHARTS) {
                            if (homeListState == ListState.PAGINATION_EXHAUST || homeData.isEmpty() || selectedFeedFilter == HomeFeedFilter.CHARTS) {
                                item(key = "home_charts_card", contentType = "charts") {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 4.dp),
                                    ) {
                                        PixelExpressiveSurfaceCard(
                                            cornerRadius = 28.dp,
                                            contentPadding = PaddingValues(vertical = 18.dp, horizontal = 14.dp),
                                        ) {
                                            PixelSectionHeader(
                                                eyebrow = stringResource(Res.string.what_is_best_choice_today),
                                                title = stringResource(Res.string.chart),
                                                modifier = Modifier.padding(horizontal = 4.dp),
                                                action = {
                                                    Crossfade(targetState = regionChart) {
                                                        if (it != null) {
                                                            DropdownButton(
                                                                items = CHART_SUPPORTED_COUNTRY.itemsData.toList(),
                                                                defaultSelected =
                                                                    CHART_SUPPORTED_COUNTRY.itemsData.getOrNull(
                                                                        CHART_SUPPORTED_COUNTRY.items.indexOf(it),
                                                                    )
                                                                        ?: CHART_SUPPORTED_COUNTRY.itemsData[1],
                                                            ) {
                                                                viewModel.exploreChart(
                                                                    CHART_SUPPORTED_COUNTRY.items[
                                                                        CHART_SUPPORTED_COUNTRY.itemsData.indexOf(it),
                                                                    ],
                                                                )
                                                            }
                                                        }
                                                    }
                                                },
                                            )
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Crossfade(
                                                targetState = chartLoading,
                                                label = "Chart",
                                            ) { isLoadingChart ->
                                                if (!isLoadingChart) {
                                                    val resolvedChart = chart
                                                    if (resolvedChart != null) {
                                                        ChartData(
                                                            chart = resolvedChart,
                                                            artistsOverride = liveTopArtists,
                                                            sourceLabel = liveTopArtistsSourceLabel,
                                                            navController = navController,
                                                            onArtistClick = { artist ->
                                                                viewModel.resolveAndOpenArtist(artist) { ch ->
                                                                    navController.navigate(ArtistDestination(channelId = ch))
                                                                }
                                                            },
                                                        )
                                                    } else if (liveTopArtists.isNotEmpty()) {
                                                        PixelLiveTopArtistsGrid(
                                                            artists = liveTopArtists,
                                                            sourceLabel = liveTopArtistsSourceLabel,
                                                            onArtistClick = { artist ->
                                                                viewModel.resolveAndOpenArtist(artist) { ch ->
                                                                    navController.navigate(ArtistDestination(channelId = ch))
                                                                }
                                                            },
                                                        )
                                                    }
                                                } else if (liveTopArtists.isNotEmpty()) {
                                                    PixelLiveTopArtistsGrid(
                                                        artists = liveTopArtists,
                                                        sourceLabel = liveTopArtistsSourceLabel,
                                                        onArtistClick = { artist ->
                                                            viewModel.resolveAndOpenArtist(artist) { ch ->
                                                                navController.navigate(ArtistDestination(channelId = ch))
                                                            }
                                                        },
                                                    )
                                                } else {
                                                    CenterLoadingBox(
                                                        modifier =
                                                            Modifier
                                                                .fillMaxWidth()
                                                                .height(340.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "home_end_of_page", contentType = "footer") {
                            EndOfPage()
                        }
                    }
                } else {
                    Column {
                        Spacer(
                            Modifier.height(
                                with(LocalDensity.current) {
                                    topAppBarHeightPx.toDp()
                                },
                            ),
                        )
                        HomeShimmer()
                    }
                }
            }
        }
        val isAtTop by remember {
            derivedStateOf {
                scrollState.firstVisibleItemIndex == 0 && scrollState.firstVisibleItemScrollOffset <= 20
            }
        }
        Column(
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .then(
                        if (isAtTop) {
                            Modifier.background(Color.Transparent)
                        } else {
                            Modifier
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainer.copy(
                                        alpha = if (enableHeaderBlur) 0.72f else 0.95f,
                                    ),
                                ).then(
                                    if (enableHeaderBlur) {
                                        Modifier.hazeEffect(hazeState, style = HazeMaterials.ultraThin()) {
                                            blurEnabled = true
                                            blurRadius = 10.dp
                                        }
                                    } else {
                                        Modifier
                                    },
                                )
                        },
                    ).onGloballyPositioned { coordinates ->
                        if (topAppBarHeightPx == 0) {
                            topAppBarHeightPx = coordinates.size.height
                        }
                    },
        ) {
            AnimatedVisibility(
                visible = isScrollingUp,
                enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(150)),
            ) {
                HomeTopAppBar(
                    navController = navController,
                    onOpenMenu = openHomeMenu,
                )
            }
            AnimatedVisibility(
                visible = !isScrollingUp,
                enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(150)),
            ) {
                Spacer(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.statusBars,
                            ),
                )
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTopAppBar(
    navController: NavController,
    onOpenMenu: () -> Unit = {},
) {
    HomeTopAppBarContent(
        onOpenMenu = onOpenMenu,
        onOpenNotifications = { navController.navigate(NotificationDestination) },
        onOpenListenTogether = { navController.navigate(ListenTogetherDestination) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTopAppBarContent(
    onOpenMenu: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenListenTogether: () -> Unit,
    isListenTogetherLive: Boolean? = null,
) {
    val hour =
        remember {
            val date = now().time
            date.hour
        }
    val (greetingText, greetingIcon) =
        when (hour) {
            in 5..11 -> stringResource(Res.string.good_morning) to "☀️"
            in 12..16 -> stringResource(Res.string.good_afternoon) to "🌤️"
            in 17..21 -> stringResource(Res.string.good_evening) to "🌅"
            else -> stringResource(Res.string.good_night) to "🌙"
        }

    TopAppBar(
        windowInsets =
            TopAppBarDefaults.windowInsets.exclude(
                TopAppBarDefaults.windowInsets.only(WindowInsetsSides.Start),
            ),
        navigationIcon = {
            Box(modifier = Modifier.padding(start = 10.dp, end = 6.dp)) {
                PixelTonalIconButton(
                    icon = PulseIcons.Menu,
                    contentDescription = "Open navigation menu",
                    onClick = onOpenMenu,
                )
            }
        },
        title = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = greetingIcon,
                        style = PixelTypography.chipLabel(),
                    )
                    Text(
                        text = greetingText,
                        style = PixelTypography.chipLabel(MaterialTheme.colorScheme.onSurface).copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        actions = {
            Row(
                modifier = Modifier.padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isListenTogetherLive != null) {
                    ListenTogetherBadgeButton(
                        inRoom = isListenTogetherLive,
                        useTonalContainer = true,
                        onClick = onOpenListenTogether,
                    )
                } else {
                    ListenTogetherIconButton(useTonalContainer = true) {
                        onOpenListenTogether()
                    }
                }
                PixelTonalIconButton(
                    icon = PulseIcons.Notifications,
                    contentDescription = "Notifications",
                    onClick = onOpenNotifications,
                )
            }
        },
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
            ),
    )
}

private enum class HomeFeedFilter(
    val label: String,
) {
    ALL("All"),
    AI_STUDIO("AI Studio"),
    QUICK_PICKS("Quick Picks"),
    SPOTIFY("Spotify"),
    JIOSAAVN("JioSaavn"),
    CHARTS("Charts"),
}

@Composable
private fun BoardFeedFilterStrip(
    selected: HomeFeedFilter,
    hasSpotify: Boolean,
    hasJioSaavn: Boolean,
    onSelect: (HomeFeedFilter) -> Unit,
) {
    val visibleFilters =
        remember(hasSpotify, hasJioSaavn) {
            HomeFeedFilter.entries.filter { filter ->
                when (filter) {
                    HomeFeedFilter.SPOTIFY -> hasSpotify
                    HomeFeedFilter.JIOSAAVN -> hasJioSaavn
                    else -> true
                }
            }
        }
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(visibleFilters, key = { it.name }) { filter ->
            val isSelected = selected == filter
            val bgColor by animateColorAsState(
                targetValue =
                    if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.9f)
                    },
                animationSpec = tween(150, easing = PixelMotion.BoardEaseOut),
                label = "filterBg_${filter.name}",
            )
            val txtColor by animateColorAsState(
                targetValue =
                    if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                animationSpec = tween(150, easing = PixelMotion.BoardEaseOut),
                label = "filterTxt_${filter.name}",
            )
            Surface(
                shape = CircleShape,
                color = bgColor,
                contentColor = txtColor,
                border =
                    BorderStroke(
                        1.dp,
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        },
                    ),
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .pixelClickable(pressedScale = 0.95f, hoveredScale = 1.02f) { onSelect(filter) },
            ) {
                Text(
                    text = filter.label,
                    style =
                        PixelTypography.chipLabel(txtColor).copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun PixelHomeGreetingHero(
    userName: String,
    @Suppress("UNUSED_PARAMETER")
    onOpenMenu: () -> Unit = {},
    sourceBadgeText: String = "YT + JIOSAAVN",
    onSourceClick: () -> Unit = {},
    onJumpToQuickPicks: (() -> Unit)? = null,
    onOpenListenTogether: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
) {
    val welcomePrefix = stringResource(Res.string.welcome_back).trim().trimEnd(',')
    val headline =
        if (userName.isNotBlank()) {
            "$welcomePrefix, $userName"
        } else {
            stringResource(Res.string.what_is_best_choice_today)
        }
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.app_name).uppercase() + " • SOUNDSTAGE",
                style = PixelTypography.eyebrow(),
                maxLines = 1,
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .pixelClickable(pressedScale = 0.95f, hoveredScale = 1.02f, onClick = onSourceClick),
            ) {
                Text(
                    text = sourceBadgeText,
                    style =
                        PixelTypography.chipLabel(MaterialTheme.colorScheme.primary).copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    maxLines = 1,
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = headline,
            style = PixelTypography.heroTitle(),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Jump straight into quick mixes, shared rooms, or offline tracks",
            style = typo().bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(14.dp))
        val quickPicksLabel = stringResource(Res.string.quick_picks)
        val listenTogetherLabel = stringResource(Res.string.listen_together)
        val historyLabel = stringResource(Res.string.listening_history)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 600.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PixelHomeBentoTile(
                        title = quickPicksLabel,
                        subtitle = "Instant radio mix",
                        icon = PulseIcons.PlayArrow,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        iconBgColor = MaterialTheme.colorScheme.primary,
                        iconTint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = onJumpToQuickPicks ?: onOpenHistory,
                    )
                    PixelHomeBentoTile(
                        title = listenTogetherLabel,
                        subtitle = "Sync live rooms",
                        icon = PulseIcons.Groups,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        iconBgColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        iconTint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenListenTogether,
                    )
                    PixelHomeBentoTile(
                        title = historyLabel,
                        subtitle = "Recent activity",
                        icon = PulseIcons.History,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        iconBgColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenHistory,
                    )
                    PixelHomeBentoTile(
                        title = "Downloads",
                        subtitle = "Offline library",
                        icon = PulseIcons.DownloadForOffline,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        iconBgColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenDownloads,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PixelHomeBentoTile(
                            title = quickPicksLabel,
                            subtitle = "Instant radio mix",
                            icon = PulseIcons.PlayArrow,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            iconBgColor = MaterialTheme.colorScheme.primary,
                            iconTint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.weight(1f),
                            onClick = onJumpToQuickPicks ?: onOpenHistory,
                        )
                        PixelHomeBentoTile(
                            title = listenTogetherLabel,
                            subtitle = "Sync live rooms",
                            icon = PulseIcons.Groups,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            iconBgColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            iconTint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenListenTogether,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PixelHomeBentoTile(
                            title = historyLabel,
                            subtitle = "Recent activity",
                            icon = PulseIcons.History,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            iconBgColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            iconTint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenHistory,
                        )
                        PixelHomeBentoTile(
                            title = "Downloads",
                            subtitle = "Offline library",
                            icon = PulseIcons.DownloadForOffline,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            iconBgColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            iconTint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenDownloads,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PixelHomeBentoTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    iconBgColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier =
            modifier
                .clip(RoundedCornerShape(22.dp))
                .pixelClickable(pressedScale = 0.96f, hoveredScale = 1.02f, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBgColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = PixelTypography.cardTitle(contentColor).copy(fontSize = 14.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = PixelTypography.cardSubtitle(contentColor.copy(alpha = 0.75f)).copy(fontSize = 11.5.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun HomeMenuDrawerContent(
    userName: String,
    isYouTubeConnected: Boolean,
    isSpotifyConnected: Boolean,
    versionName: String,
    onOpenListenTogether: () -> Unit,
    onOpenListenTogetherSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCredits: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "PULSE NAVIGATION",
                    style = PixelTypography.eyebrow(),
                )
            }
            PixelTonalIconButton(
                icon = PulseIcons.Close,
                contentDescription = "Close navigation menu",
                onClick = onClose,
            )
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
            onClick = onOpenSettings,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val avatarChar = userName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"
                Box(
                    modifier =
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = avatarChar,
                        style = PixelTypography.sectionTitle(MaterialTheme.colorScheme.onPrimary),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userName.ifBlank { "Pulse Listener" },
                        style = PixelTypography.cardTitle(MaterialTheme.colorScheme.onPrimaryContainer),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val connectionSummary =
                        buildList {
                            if (isYouTubeConnected) add("YouTube")
                            if (isSpotifyConnected) add("Spotify")
                        }.joinToString(" • ").ifEmpty { "Tap to sign in or configure" }
                    Text(
                        text = connectionSummary,
                        style = PixelTypography.cardSubtitle(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = PulseIcons.ArrowForwardIos,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        Text(
            text = "SOCIAL & ROOMS",
            style = PixelTypography.eyebrow().copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            modifier = Modifier.padding(start = 6.dp, top = 4.dp),
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                HomeDrawerNavItem(
                    title = "Listen Together",
                    subtitle = "Sync real-time music rooms with friends",
                    icon = PulseIcons.Groups,
                    badge = "LIVE",
                    highlight = true,
                    onClick = onOpenListenTogether,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                )
                HomeDrawerNavItem(
                    title = "Listen Together Settings",
                    subtitle = "Server URL, auto-approve joins & blocklist",
                    icon = PulseIcons.Tune,
                    onClick = onOpenListenTogetherSettings,
                )
            }
        }

        Text(
            text = "ACTIVITY & LIBRARY",
            style = PixelTypography.eyebrow().copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            modifier = Modifier.padding(start = 6.dp, top = 4.dp),
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                HomeDrawerNavItem(
                    title = "Listening History",
                    subtitle = "Recently played songs and radios",
                    icon = PulseIcons.History,
                    onClick = onOpenHistory,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                )
                HomeDrawerNavItem(
                    title = "Replay & Analytics",
                    subtitle = "Top artists, genres and minutes streamed",
                    icon = PulseIcons.Insights,
                    onClick = onOpenAnalytics,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                )
                HomeDrawerNavItem(
                    title = "Notifications",
                    subtitle = "Artist drops and room alerts",
                    icon = PulseIcons.Notifications,
                    onClick = onOpenNotifications,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                )
                HomeDrawerNavItem(
                    title = "Favorites",
                    subtitle = "Your liked collection",
                    icon = PulseIcons.Favorite,
                    onClick = onOpenFavorites,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                )
                HomeDrawerNavItem(
                    title = "Downloaded Music",
                    subtitle = "Offline playable tracks",
                    icon = PulseIcons.DownloadForOffline,
                    onClick = onOpenDownloads,
                )
            }
        }

        Text(
            text = "SYSTEM",
            style = PixelTypography.eyebrow().copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            modifier = Modifier.padding(start = 6.dp, top = 4.dp),
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                HomeDrawerNavItem(
                    title = "Settings",
                    subtitle = "Audio DSP, themes, lyrics & storage",
                    icon = PulseIcons.Settings,
                    onClick = onOpenSettings,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                )
                HomeDrawerNavItem(
                    title = "About & Credits",
                    subtitle = "Version $versionName • Open-source licenses",
                    icon = PulseIcons.Info,
                    onClick = onOpenCredits,
                )
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }
}

@Composable
private fun HomeDrawerNavItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    badge: String? = null,
    highlight: Boolean = false,
) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .pixelClickable(pressedScale = 0.97f, hoveredScale = 1.01f, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (highlight) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f) else Color.Transparent,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (highlight) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (highlight) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        style = PixelTypography.cardTitle(MaterialTheme.colorScheme.onSurface).copy(fontSize = 14.5.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (badge != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = badge,
                                style = typo().labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = PixelTypography.cardSubtitle(MaterialTheme.colorScheme.onSurfaceVariant).copy(fontSize = 12.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = PulseIcons.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

@Composable
fun AccountLayout(
    accountName: String,
    url: String,
) {
    val welcomePrefix = stringResource(Res.string.welcome_back).trim().trimEnd(',')
    Column(
        modifier = Modifier.padding(vertical = 4.dp),
    ) {
        Text(
            text = if (accountName.isNotBlank()) "$welcomePrefix, $accountName" else stringResource(Res.string.welcome_back),
            style = PixelTypography.heroTitle(),
        )
    }
}

@ExperimentalFoundationApi
@Composable
fun QuickPicks(
    homeItem: HomeItem,
    navController: NavController,
    viewModel: HomeViewModel = koinViewModel(),
    sharedViewModel: SharedViewModel = koinInject(),
) {
    val lazyListState = rememberLazyGridState()
    val snapperFlingBehavior = rememberSnapFlingBehavior(SnapLayoutInfoProvider(lazyGridState = lazyListState, snapPosition = SnapPosition.Start))
    var bottomSheetShow by remember { mutableStateOf(false) }
    var track by remember { mutableStateOf<Track?>(null) }

    if (bottomSheetShow) {
        NowPlayingBottomSheet(
            onDismiss = { bottomSheetShow = false },
            song = track?.toSongEntity(),
            navController = navController,
        )
    }

    val discoveryRatio by sharedViewModel.discoveryRatio.collectAsStateWithLifecycle()
    val discoveryPercent = (discoveryRatio * 100).toInt()
    val discoverInteraction = remember { MutableInteractionSource() }

    PixelExpressiveSurfaceCard(
        modifier = Modifier.padding(vertical = 6.dp),
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(top = 18.dp, bottom = 14.dp, start = 12.dp, end = 12.dp),
    ) {
        PixelSectionHeader(
            eyebrow = stringResource(Res.string.let_s_start_with_a_radio),
            title = stringResource(Res.string.quick_picks),
            modifier = Modifier.padding(horizontal = 6.dp),
            action = {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    onClick = {
                        val nextRatio = when {
                            discoveryRatio < 0.35f -> 0.50f
                            discoveryRatio < 0.75f -> 1.0f
                            else -> 0.20f
                        }
                        sharedViewModel.setDiscoveryRatio(nextRatio)
                    },
                    interactionSource = discoverInteraction,
                    modifier = Modifier.pixelTapScale(discoverInteraction, pressedScale = 0.92f, hoveredScale = 1.03f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = PulseIcons.Tune,
                            contentDescription = "Song Discovery Mix",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "$discoveryPercent% Discover",
                            style = PixelTypography.chipLabel(MaterialTheme.colorScheme.onPrimaryContainer).copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            },
        )
        Spacer(modifier = Modifier.height(12.dp))
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
        ) {
            val widthDp = maxWidth
            LazyHorizontalGrid(
                rows = GridCells.Fixed(4),
                modifier = Modifier.height(256.dp),
                state = lazyListState,
                flingBehavior = snapperFlingBehavior,
            ) {
                gridItemsIndexed(
                    items = homeItem.contents,
                    key = { idx, item -> "qp_${idx}_${item?.videoId ?: item?.playlistId ?: item?.browseId ?: ""}" },
                ) { _, item ->
                    if (item != null) {
                        QuickPicksItem(
                            onClick = {
                                val firstQueue: Track = item.toTrack()
                                viewModel.setQueueData(
                                    QueueData.Data(
                                        listTracks = arrayListOf(firstQueue),
                                        firstPlayedTrack = firstQueue,
                                        playlistId = "RDAMVM${item.videoId}",
                                        playlistName = "\"${item.title}\" Radio",
                                        playlistType = PlaylistType.RADIO,
                                        continuation = null,
                                    ),
                                )
                                viewModel.loadMediaItem(
                                    firstQueue,
                                    type = Config.SONG_CLICK,
                                )
                            },
                            onLongClick = {
                                track = item.toTrack()
                                bottomSheetShow = true
                            },
                            data = item,
                            widthDp = widthDp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MoodMomentAndGenre(
    mood: Mood,
    navController: NavController,
) {
    PixelExpressiveSurfaceCard(
        modifier = Modifier.padding(vertical = 8.dp),
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(vertical = 18.dp),
    ) {
        mood.sections.forEachIndexed { idx, section ->
            val gridState = rememberLazyGridState()
            val flingBehavior = rememberSnapFlingBehavior(SnapLayoutInfoProvider(lazyGridState = gridState))
            if (idx > 0) {
                Spacer(modifier = Modifier.height(16.dp))
            }
            PixelSectionHeader(
                eyebrow = if (idx == 0) stringResource(Res.string.let_s_pick_a_playlist_for_you) else null,
                title = section.title,
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 10.dp),
            )
            LazyHorizontalGrid(
                rows = GridCells.Fixed(3),
                modifier = Modifier.height(210.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                state = gridState,
                flingBehavior = flingBehavior,
            ) {
                gridItemsIndexed(
                    items = section.items,
                    key = { idxItem, item -> "mood_${idxItem}_${item.params}" },
                ) { _, item ->
                    MoodMomentAndGenreHomeItem(
                        title = item.title,
                        stripeColor = item.stripeColor,
                    ) {
                        navController.navigate(
                            MoodDestination(
                                item.params,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChartTitle() {
    PixelSectionHeader(
        eyebrow = stringResource(Res.string.what_is_best_choice_today),
        title = stringResource(Res.string.chart),
    )
}

@Composable
fun ChartData(
    chart: Chart,
    navController: NavController,
    artistsOverride: List<ItemArtist> = emptyList(),
    sourceLabel: String = "",
    onArtistClick: ((ItemArtist) -> Unit)? = null,
) {
    val displayArtists = if (artistsOverride.isNotEmpty()) artistsOverride else chart.artists.itemArtists

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gridWidthDp = maxWidth
        Column(modifier = Modifier.fillMaxWidth()) {
            chart.listChartItem.forEach { item ->
                Text(
                    text = item.title,
                    style = PixelTypography.sectionTitle().copy(fontSize = 18.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                )
                val lazyListState = rememberLazyListState()
                val snapperFlingBehavior = rememberSnapFlingBehavior(SnapLayoutInfoProvider(lazyListState = lazyListState))
                LazyRow(flingBehavior = snapperFlingBehavior) {
                    items(item.playlists.size, key = { index ->
                        val data = item.playlists[index]
                        data.id + data.title + index
                    }) {
                        HomeItemContentPlaylist(
                            onClick = {
                                navController.navigate(
                                    PlaylistDestination(
                                        playlistId = item.playlists[it].id,
                                        isYourYouTubePlaylist = false,
                                    ),
                                )
                            },
                            data = item.playlists[it],
                        )
                    }
                }
            }
            if (displayArtists.isNotEmpty()) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(Res.string.top_artists),
                        style = PixelTypography.sectionTitle().copy(fontSize = 18.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (sourceLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = sourceLabel,
                                style = PixelTypography.chipLabel(MaterialTheme.colorScheme.onSecondaryContainer),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                PixelLiveTopArtistsGridContent(
                    artists = displayArtists,
                    widthDp = gridWidthDp,
                    onArtistClick = { data ->
                        if (onArtistClick != null) {
                            onArtistClick(data)
                        } else {
                            navController.navigate(ArtistDestination(channelId = data.browseId))
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun PixelLiveTopArtistsSection(
    artists: List<ItemArtist>,
    sourceLabel: String,
    onArtistClick: (ItemArtist) -> Unit,
) {
    PixelExpressiveSurfaceCard(
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(vertical = 18.dp, horizontal = 14.dp),
    ) {
        PixelLiveTopArtistsGrid(
            artists = artists,
            sourceLabel = sourceLabel,
            onArtistClick = onArtistClick,
        )
    }
}

@Composable
private fun PixelLiveTopArtistsGrid(
    artists: List<ItemArtist>,
    sourceLabel: String,
    onArtistClick: (ItemArtist) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gridWidthDp = maxWidth
        Column(modifier = Modifier.fillMaxWidth()) {
            PixelSectionHeader(
                eyebrow = sourceLabel.ifBlank { "LIVE CHARTS" }.uppercase(),
                title = stringResource(Res.string.top_artists),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            )
            PixelLiveTopArtistsGridContent(
                artists = artists,
                widthDp = gridWidthDp,
                onArtistClick = onArtistClick,
            )
        }
    }
}

@Composable
private fun PixelLiveTopArtistsGridContent(
    artists: List<ItemArtist>,
    widthDp: androidx.compose.ui.unit.Dp,
    onArtistClick: (ItemArtist) -> Unit,
) {
    val lazyListState = rememberLazyGridState()
    val snapperFlingBehavior = rememberSnapFlingBehavior(SnapLayoutInfoProvider(lazyGridState = lazyListState))
    LazyHorizontalGrid(
        rows = GridCells.Fixed(3),
        modifier = Modifier.height(252.dp),
        state = lazyListState,
        flingBehavior = snapperFlingBehavior,
    ) {
        items(artists.size, key = { index ->
            val item = artists[index]
            item.title + item.browseId + index
        }) { idx ->
            val data = artists[idx]
            ItemArtistChart(
                onClick = { onArtistClick(data) },
                data = data,
                widthDp = widthDp,
            )
        }
    }
}

@Composable
fun HomeUpdateNotificationCard(
    update: UpdateData,
    downloadState: SharedViewModel.UpdateDownloadState = SharedViewModel.UpdateDownloadState.Idle,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDownloading = downloadState is SharedViewModel.UpdateDownloadState.Downloading
    val isReady = downloadState is SharedViewModel.UpdateDownloadState.ReadyToInstall
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val shapes = MaterialTheme.shapes

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shapes.extraLarge,
        color = colors.secondaryContainer,
        contentColor = colors.onSecondaryContainer,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = shapes.large,
                    color = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = PulseIcons.Update,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Update Available",
                        style = typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSecondaryContainer,
                        maxLines = 1,
                    )
                    Surface(
                        shape = CircleShape,
                        color = colors.tertiaryContainer,
                        contentColor = colors.onTertiaryContainer,
                    ) {
                        Text(
                            text = update.tagName,
                            style = typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                        )
                    }
                }
                if (!isDownloading && !isReady) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = PulseIcons.Close,
                            contentDescription = "Dismiss update notice",
                            tint = colors.onSecondaryContainer.copy(alpha = 0.78f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Text(
                text = update.displayTitle(),
                style = typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSecondaryContainer,
            )

            val highlights = remember(update.tagName, update.changelog, update.body) { update.summaryLines(maxLines = 3) }
            Surface(
                shape = shapes.large,
                color = colors.surfaceContainerLow,
                contentColor = colors.onSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = "What's new",
                        style = typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                    )
                    if (highlights.isNotEmpty()) {
                        highlights.forEach { line ->
                            Text(
                                text = "• $line",
                                style = typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Text(
                            text = "• Playback fixes, synced lyrics improvements, canvas video smoothness & UI polish.",
                            style = typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }

            when (downloadState) {
                is SharedViewModel.UpdateDownloadState.Downloading -> {
                    val percent = (downloadState.progress * 100).toInt().coerceIn(0, 100)
                    val mbDown = ((downloadState.downloadedBytes * 10L) / (1024L * 1024L)).toFloat() / 10f
                    val mbTot = ((downloadState.totalBytes * 10L) / (1024L * 1024L)).toFloat() / 10f

                    Surface(
                        shape = shapes.large,
                        color = colors.surfaceContainerLow,
                        contentColor = colors.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (downloadState.totalBytes > 0L || downloadState.progress > 0f) {
                                ExpressiveWavyProgressBar(
                                    progress = { downloadState.progress },
                                    modifier = Modifier.fillMaxWidth().height(10.dp),
                                    color = colors.primary,
                                    trackColor = colors.surfaceContainerHighest,
                                )
                            } else {
                                ExpressiveIndeterminateWavyBar(
                                    modifier = Modifier.fillMaxWidth().height(10.dp),
                                    color = colors.primary,
                                    trackColor = colors.surfaceContainerHighest,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text =
                                        if (downloadState.totalBytes > 0) {
                                            "Downloading: $mbDown MB / $mbTot MB"
                                        } else {
                                            "Downloading: $mbDown MB..."
                                        },
                                    style = typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = colors.primaryContainer,
                                    contentColor = colors.onPrimaryContainer,
                                ) {
                                    Text(
                                        text = "$percent%",
                                        style = typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                is SharedViewModel.UpdateDownloadState.ReadyToInstall -> {
                    Surface(
                        shape = shapes.large,
                        color = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ExpressiveLoadingSpinner(
                                modifier = Modifier.size(26.dp),
                                contained = false,
                                indicatorColor = colors.onPrimaryContainer,
                            )
                            Text(
                                text = "Installing update & restarting...",
                                style = typography.labelLarge,
                                color = colors.onPrimaryContainer,
                            )
                        }
                    }
                }
                else -> {
                    if (downloadState is SharedViewModel.UpdateDownloadState.Error) {
                        Surface(
                            shape = shapes.medium,
                            color = colors.errorContainer,
                            contentColor = colors.onErrorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = downloadState.message,
                                style = typography.bodySmall,
                                color = colors.onErrorContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = onDownload,
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary,
                                ),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp),
                        ) {
                            Text(
                                text = if (downloadState is SharedViewModel.UpdateDownloadState.Error) "Retry Update" else "Install Update",
                                style = typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        TextButton(
                            onClick = onDismiss,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = "Dismiss Notice",
                                style = typography.labelLarge,
                                color = colors.onSecondaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun spotifyAccentColor(): Color = MaterialTheme.colorScheme.secondary

@Composable
private fun PixelSpotifyTrackShelf(
    eyebrow: String,
    title: String,
    subtitle: String,
    tracks: List<SpotifyRecentTrack>,
    keyPrefix: String,
    onTrackClick: (SpotifyRecentTrack) -> Unit,
) {
    PixelExpressiveSurfaceCard(
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(vertical = 18.dp, horizontal = 14.dp),
    ) {
        PixelSectionHeader(
            eyebrow = eyebrow,
            title = title,
            subtitle = subtitle,
            accentColor = spotifyAccentColor(),
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
        ) {
            itemsIndexed(tracks, key = { idx, it -> "${keyPrefix}_${idx}_${it.id}_${it.playedAt ?: it.title}" }) { _, track ->
                val thumbUrl = upgradeArtworkUrl(track.thumbnail)
                Column(
                    modifier =
                        Modifier
                            .width(134.dp)
                            .animateItem()
                            .clip(RoundedCornerShape(18.dp))
                            .pixelClickable(pressedScale = 0.94f, hoveredScale = 1.03f) { onTrackClick(track) },
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(134.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                    RoundedCornerShape(20.dp),
                                ).background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        AsyncImage(
                            model =
                                ImageRequest
                                    .Builder(LocalPlatformContext.current)
                                    .data(thumbUrl)
                                    .size(360, 360)
                                    .crossfade(false)
                                    .build(),
                            contentDescription = track.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                            placeholder = rememberHolderPainter(),
                            error = rememberHolderPainter(),
                        )
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = PulseIcons.PlayArrow,
                                contentDescription = "Play",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = track.title,
                        style = PixelTypography.cardTitle(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        style = PixelTypography.cardSubtitle(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun PixelSpotifyPlaylistShelf(
    eyebrow: String,
    title: String,
    subtitle: String,
    playlists: List<PlaylistsResult>,
    keyPrefix: String,
    useAuthorFallback: Boolean,
    onPlaylistClick: (PlaylistsResult) -> Unit,
    languageOptions: List<String> = emptyList(),
    selectedLanguage: String = IndianLanguagesCatalog.ALL_KEY,
    onSelectLanguage: ((String) -> Unit)? = null,
    isLoadingLanguage: Boolean = false,
) {
    PixelExpressiveSurfaceCard(
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(vertical = 18.dp, horizontal = 14.dp),
    ) {
        PixelSectionHeader(
            eyebrow = eyebrow,
            title = title,
            subtitle = subtitle,
            accentColor = spotifyAccentColor(),
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        if (languageOptions.isNotEmpty() && onSelectLanguage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
                items(languageOptions, key = { "${keyPrefix}_lang_$it" }) { lang ->
                    val isSelected = lang == selectedLanguage
                    Surface(
                        shape = CircleShape,
                        color =
                            if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                            },
                        contentColor =
                            if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        border =
                            BorderStroke(
                                1.dp,
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                                },
                            ),
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .pixelClickable(pressedScale = 0.94f, hoveredScale = 1.03f) {
                                    onSelectLanguage(lang)
                                },
                    ) {
                        Text(
                            text = if (lang == IndianLanguagesCatalog.ALL_KEY) "All India" else lang,
                            style =
                                typo().labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (isLoadingLanguage && playlists.isEmpty()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                contentAlignment = Alignment.Center,
            ) {
                ExpressiveLoadingSpinner(modifier = Modifier.size(32.dp))
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
                itemsIndexed(playlists, key = { idx, it -> "${keyPrefix}_${idx}_${it.browseId}" }) { _, pl ->
                    val thumbUrl =
                        upgradeArtworkUrl(
                            pl.thumbnails?.maxByOrNull { it.width.toLong() * it.height.toLong() }?.url
                                ?: pl.thumbnails?.firstOrNull()?.url,
                        )
                    Column(
                        modifier =
                            Modifier
                                .width(142.dp)
                                .animateItem()
                                .clip(RoundedCornerShape(18.dp))
                                .pixelClickable(pressedScale = 0.94f, hoveredScale = 1.03f) { onPlaylistClick(pl) },
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(142.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                        RoundedCornerShape(20.dp),
                                    ).background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            AsyncImage(
                                model =
                                    ImageRequest
                                        .Builder(LocalPlatformContext.current)
                                        .data(thumbUrl)
                                        .size(360, 360)
                                        .crossfade(false)
                                        .build(),
                                contentDescription = pl.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                                placeholder = rememberHolderPainter(),
                                error = rememberHolderPainter(),
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = pl.title,
                            style = PixelTypography.cardTitle(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val count = pl.itemCount
                        val secondaryText =
                            when {
                                !count.isNullOrEmpty() && count != "0" -> "$count tracks"
                                useAuthorFallback -> pl.author
                                else -> "Spotify Playlist"
                            }
                        Text(
                            text = secondaryText,
                            style = PixelTypography.cardSubtitle(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SpotifyIndianPlaylistsSection(
    playlists: List<PlaylistsResult>,
    selectedLanguage: String,
    isLoadingLanguage: Boolean,
    onSelectLanguage: (String) -> Unit,
    onPlaylistClick: (PlaylistsResult) -> Unit,
) = PixelSpotifyPlaylistShelf(
    eyebrow = "SPOTIFY INDIA · ALL LANGUAGES",
    title = "Spotify • All Indian Languages",
    subtitle = "Hindi, Tamil, Telugu, Punjabi, Malayalam, Kannada, Marathi, Bengali & regional hits",
    playlists = playlists,
    keyPrefix = "sp_ind_pl",
    useAuthorFallback = true,
    onPlaylistClick = onPlaylistClick,
    languageOptions = IndianLanguagesCatalog.filterLabels(),
    selectedLanguage = selectedLanguage,
    onSelectLanguage = onSelectLanguage,
    isLoadingLanguage = isLoadingLanguage,
)

@Composable
fun SpotifyRecentlyPlayedSection(
    tracks: List<SpotifyRecentTrack>,
    onTrackClick: (SpotifyRecentTrack) -> Unit,
) = PixelSpotifyTrackShelf(
    eyebrow = "SPOTIFY",
    title = "Last Played on Spotify",
    subtitle = "Jump back into your recent tracks",
    tracks = tracks,
    keyPrefix = "sp_rp",
    onTrackClick = onTrackClick,
)

@Composable
fun SpotifyTrendingSongsSection(
    tracks: List<SpotifyRecentTrack>,
    onTrackClick: (SpotifyRecentTrack) -> Unit,
) = PixelSpotifyTrackShelf(
    eyebrow = "SPOTIFY TRENDING SONGS",
    title = "Trending Songs on Spotify",
    subtitle = "Popular tracks climbing Spotify charts right now",
    tracks = tracks,
    keyPrefix = "sp_tr",
    onTrackClick = onTrackClick,
)

@Composable
fun SpotifyPlaylistsSection(
    playlists: List<PlaylistsResult>,
    onPlaylistClick: (PlaylistsResult) -> Unit,
) = PixelSpotifyPlaylistShelf(
    eyebrow = "SPOTIFY LIBRARY",
    title = "Your Spotify Playlists & Folders",
    subtitle = "Playlists and folders from your Spotify account",
    playlists = playlists,
    keyPrefix = "sp_pl",
    useAuthorFallback = false,
    onPlaylistClick = onPlaylistClick,
)

@Composable
fun SpotifyTrendingSection(
    trending: List<PlaylistsResult>,
    onPlaylistClick: (PlaylistsResult) -> Unit,
) = PixelSpotifyPlaylistShelf(
    eyebrow = "SPOTIFY TRENDING",
    title = "Trending on Spotify",
    subtitle = "Featured playlists and viral charts right now",
    playlists = trending,
    keyPrefix = "sp_tr_pl",
    useAuthorFallback = true,
    onPlaylistClick = onPlaylistClick,
)

@Composable
fun AiRecommendedSongsSection(
    tracks: List<RecommendedTrack>,
    isLoading: Boolean,
    activeVibePrompt: String? = null,
    onTrackClick: (RecommendedTrack) -> Unit,
    onRefresh: () -> Unit,
    onGenerateVibe: (prompt: String, playNow: Boolean) -> Unit = { _, _ -> },
) {
    var vibeQuery by rememberSaveable { mutableStateOf("") }
    val presetVibes =
        remember {
            listOf(
                "Late Night Drive",
                "Deep Focus",
                "Workout Boost",
                "Rainy Acoustic",
                "Chill Vibes",
            )
        }

    PixelExpressiveSurfaceCard(
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(vertical = 18.dp, horizontal = 14.dp),
    ) {
        PixelSectionHeader(
            eyebrow =
                if (!activeVibePrompt.isNullOrBlank()) {
                    "GROQ AI VIBE STUDIO · ${activeVibePrompt.uppercase()}"
                } else {
                    "GROQ AI · LISTENING HISTORY"
                },
            title = if (!activeVibePrompt.isNullOrBlank()) activeVibePrompt else "Picked For You",
            subtitle = "Real playable studio songs tuned by Groq AI to your listening history",
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
            action = {
                TextButton(onClick = onRefresh, enabled = !isLoading) {
                    Text(
                        text = if (isLoading) "Updating..." else "For You",
                        style = typo().labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
        )
        Spacer(modifier = Modifier.height(10.dp))
        // Interactive Groq AI Vibe & Activity Radio bar
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = PulseIcons.AutoGraph,
                contentDescription = "AI Vibe Radio",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            BasicTextField(
                value = vibeQuery,
                onValueChange = { vibeQuery = it },
                singleLine = true,
                textStyle = typo().bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions =
                    KeyboardActions(
                        onGo = {
                            if (vibeQuery.isNotBlank()) {
                                onGenerateVibe(vibeQuery, true)
                            }
                        },
                    ),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (vibeQuery.isEmpty()) {
                            Text(
                                text = "Ask AI for any vibe or mood (e.g. Sunset synth)...",
                                style = typo().bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                },
            )
            Surface(
                onClick = {
                    val target = vibeQuery.trim().ifEmpty { activeVibePrompt.orEmpty().ifEmpty { "Fresh Energetic Mix" } }
                    onGenerateVibe(target, true)
                },
                enabled = !isLoading,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Text(
                    text = if (isLoading) "Mixing..." else "Play Mix",
                    style = PixelTypography.chipLabel(MaterialTheme.colorScheme.onPrimary).copy(fontSize = 11.5.sp),
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
        ) {
            items(presetVibes, key = { it }) { vibe ->
                val isSelected = activeVibePrompt.equals(vibe, ignoreCase = true)
                Surface(
                    shape = CircleShape,
                    color =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                        },
                    contentColor =
                        if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    border =
                        BorderStroke(
                            1.dp,
                            if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                            },
                        ),
                    modifier =
                        Modifier
                            .clip(CircleShape)
                            .pixelClickable(pressedScale = 0.94f, hoveredScale = 1.03f) {
                                vibeQuery = vibe
                                onGenerateVibe(vibe, false)
                            },
                ) {
                    Text(
                        text = vibe,
                        style = typo().labelSmall.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (tracks.isEmpty()) {
            Text(
                text = "Curating personalized tracks from your listening history...",
                style = typo().bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
            )
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
                itemsIndexed(tracks, key = { idx, it -> "ai_rec_${idx}_${it.track.videoId}" }) { _, rec ->
                    val rawThumb =
                        rec.track.thumbnails?.maxByOrNull { it.width.toLong() * it.height.toLong() }?.url
                            ?: rec.track.thumbnails?.lastOrNull()?.url
                    val thumbUrl = upgradeArtworkUrl(rawThumb)
                    val artistLabel = rec.track.artists?.joinToString(", ") { it.name }.orEmpty().ifBlank { rec.source }
                    Column(
                        modifier =
                            Modifier
                                .width(142.dp)
                                .animateItem()
                                .clip(RoundedCornerShape(18.dp))
                                .pixelClickable(pressedScale = 0.94f, hoveredScale = 1.03f) { onTrackClick(rec) },
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(142.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                        RoundedCornerShape(20.dp),
                                    ).background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            AsyncImage(
                                model =
                                    ImageRequest
                                        .Builder(LocalPlatformContext.current)
                                        .data(thumbUrl)
                                        .size(360, 360)
                                        .crossfade(false)
                                        .build(),
                                contentDescription = rec.track.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                                placeholder = rememberHolderPainter(),
                                error = rememberHolderPainter(),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = PulseIcons.PlayArrow,
                                    contentDescription = "Play",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = rec.track.title,
                            style = PixelTypography.cardTitle(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = artistLabel,
                            style = PixelTypography.cardSubtitle(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (rec.reason.isNotBlank()) {
                            Text(
                                text = rec.reason,
                                style = typo().labelSmall.copy(color = MaterialTheme.colorScheme.primary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JioSaavnTrendingSongsSection(
    tracks: List<Track>,
    onTrackClick: (Track) -> Unit,
) {
    val mapped =
        remember(tracks) {
            tracks.map { t ->
                SpotifyRecentTrack(
                    id = t.videoId,
                    title = t.title,
                    artist = t.artists?.joinToString(", ") { it.name }.orEmpty().ifBlank { "JioSaavn" },
                    thumbnail = t.thumbnails?.maxByOrNull { it.width.toLong() * it.height.toLong() }?.url ?: t.thumbnails?.lastOrNull()?.url,
                    albumName = t.album?.name,
                    albumId = t.album?.id,
                    durationSeconds = t.durationSeconds ?: 0,
                )
            }
        }
    PixelSpotifyTrackShelf(
        eyebrow = "JIOSAAVN · 320KBPS AAC",
        title = "Trending on JioSaavn",
        subtitle = "High-resolution chart hits & regional favorites",
        tracks = mapped,
        keyPrefix = "jio_tr",
        onTrackClick = { item ->
            tracks.firstOrNull { it.videoId == item.id }?.let(onTrackClick)
        },
    )
}

@Composable
fun JioSaavnPlaylistsSection(
    playlists: List<PlaylistsResult>,
    onPlaylistClick: (PlaylistsResult) -> Unit,
) = PixelSpotifyPlaylistShelf(
    eyebrow = "JIOSAAVN CHARTS",
    title = "JioSaavn Playlists & Charts",
    subtitle = "Top playlists & curated charts from JioSaavn",
    playlists = playlists,
    keyPrefix = "jio_pl",
    useAuthorFallback = true,
    onPlaylistClick = onPlaylistClick,
)

@Composable
fun JioSaavnIndianPlaylistsSection(
    playlists: List<PlaylistsResult>,
    selectedLanguage: String,
    isLoadingLanguage: Boolean,
    onSelectLanguage: (String) -> Unit,
    onPlaylistClick: (PlaylistsResult) -> Unit,
) = PixelSpotifyPlaylistShelf(
    eyebrow = "JIOSAAVN REGIONAL · 320KBPS",
    title = "JioSaavn • All Indian Languages",
    subtitle = "Hindi, Tamil, Telugu, Punjabi, Malayalam, Kannada, Marathi, Bengali, Gujarati, Bhojpuri & more",
    playlists = playlists,
    keyPrefix = "jio_ind_pl",
    useAuthorFallback = true,
    onPlaylistClick = onPlaylistClick,
    languageOptions = IndianLanguagesCatalog.filterLabels(),
    selectedLanguage = selectedLanguage,
    onSelectLanguage = onSelectLanguage,
    isLoadingLanguage = isLoadingLanguage,
)
