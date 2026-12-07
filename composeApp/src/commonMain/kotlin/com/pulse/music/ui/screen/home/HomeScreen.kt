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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.platform.LocalUriHandler
import com.manikandan.domain.data.model.update.UpdateData
import com.pulse.music.ui.icon.Close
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
                        )) || liveTopArtists.isNotEmpty()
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
                    LazyColumn(
                        state = scrollState,
                        modifier = Modifier.pixelVerticalOverscroll(),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        if (homeData.isEmpty() && hasSpotifyHome) {
                            item(key = "spotify_standalone_hub") {
                                Box {
                                    Box(
                                        modifier =
                                            Modifier
                                                .matchParentSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(animatedColor, pageBackground),
                                                    ),
                                                ),
                                    )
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
                                        val effectiveUserName = profileName.trim().ifEmpty { accountInfo?.first?.trim().orEmpty() }
                                        PixelHomeGreetingHero(
                                            userName = effectiveUserName,
                                            onOpenMenu = openHomeMenu,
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
                                        Spacer(Modifier.height(14.dp))
                                        if (spotifyRecentlyPlayed.isNotEmpty()) {
                                            SpotifyRecentlyPlayedSection(
                                                tracks = spotifyRecentlyPlayed,
                                                onTrackClick = { viewModel.playSpotifyTrack(it) },
                                            )
                                            Spacer(Modifier.height(14.dp))
                                        }
                                        if (spotifyTrendingTracks.isNotEmpty()) {
                                            SpotifyTrendingSongsSection(
                                                tracks = spotifyTrendingTracks,
                                                onTrackClick = { viewModel.playSpotifyTrack(it) },
                                            )
                                            Spacer(Modifier.height(14.dp))
                                        }
                                        if (spotifyPlaylists.isNotEmpty()) {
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
                                            Spacer(Modifier.height(14.dp))
                                        }
                                        if (spotifyTrending.isNotEmpty()) {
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
                                            Spacer(Modifier.height(14.dp))
                                        }
                                        if (liveTopArtists.isNotEmpty()) {
                                            PixelLiveTopArtistsSection(
                                                artists = liveTopArtists,
                                                sourceLabel = liveTopArtistsSourceLabel,
                                                onArtistClick = { artist ->
                                                    viewModel.resolveAndOpenArtist(artist) { ch ->
                                                        navController.navigate(ArtistDestination(channelId = ch))
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        itemsIndexed(
                            items = homeData,
                            key = { index, item -> "home_sec_${index}_${item.title.orEmpty()}" },
                            contentType = { index, item -> if (index == quickPicksIndex) "quick_picks" else item.title ?: "section" },
                        ) { index, item ->
                            Box {
                                if (index == 0) {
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
                                                    .height(180.dp)
                                                    .align(Alignment.BottomCenter)
                                                    .background(artworkScrimBrush(pageBackground)),
                                        )
                                    }
                                }
                                Column(
                                    modifier =
                                        Modifier
                                            .padding(horizontal = 15.dp),
                                ) {
                                    if (index == 0) {
                                        Spacer(
                                            Modifier.height(
                                                with(LocalDensity.current) { topAppBarHeightPx.toDp() },
                                            ),
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                    } else {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                    availableUpdate?.let { update ->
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
                                        Spacer(Modifier.height(10.dp))
                                    }
                                    val effectiveUserName = profileName.trim().ifEmpty { accountInfo?.first?.trim().orEmpty() }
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
                                    if (index == 0) {
                                        PixelHomeGreetingHero(
                                            userName = effectiveUserName,
                                            onOpenMenu = openHomeMenu,
                                            onJumpToQuickPicks =
                                                if (promotedQuickPicks != null) {
                                                    {
                                                        coroutineScope.launch {
                                                            scrollState.animateScrollToItem(0)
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
                                        Spacer(Modifier.height(16.dp))
                                        if (promotedQuickPicks != null) {
                                            QuickPicks(
                                                homeItem = promotedQuickPicks,
                                                navController = navController,
                                                viewModel = viewModel,
                                            )
                                            Spacer(Modifier.height(14.dp))
                                        }
                                    }
                                    if (index == 0 && isSpotifyLoggedIn) {
                                        if (spotifyRecentlyPlayed.isNotEmpty()) {
                                            SpotifyRecentlyPlayedSection(
                                                tracks = spotifyRecentlyPlayed,
                                                onTrackClick = { viewModel.playSpotifyTrack(it) },
                                            )
                                            Spacer(Modifier.height(14.dp))
                                        }
                                        if (spotifyTrendingTracks.isNotEmpty()) {
                                            SpotifyTrendingSongsSection(
                                                tracks = spotifyTrendingTracks,
                                                onTrackClick = { viewModel.playSpotifyTrack(it) },
                                            )
                                            Spacer(Modifier.height(14.dp))
                                        }
                                        if (spotifyPlaylists.isNotEmpty()) {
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
                                            Spacer(Modifier.height(14.dp))
                                        }
                                        if (spotifyTrending.isNotEmpty()) {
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
                                            Spacer(Modifier.height(14.dp))
                                        }
                                    }
                                    if (index != quickPicksIndex) {
                                        HomeItem(
                                            navController = navController,
                                            data = item,
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            AnimatedVisibility(
                                homeListState == ListState.PAGINATING,
                                enter = expandVertically() + expandVertically(),
                                exit = fadeOut() + shrinkVertically(),
                            ) {
                                CenterLoadingBox(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .height(200.dp),
                                )
                            }
                        }
                        if (homeListState == ListState.PAGINATION_EXHAUST) {
                            itemsIndexed(
                                items = newRelease,
                                key = { index, item -> "nr_${index}_${item.title}" },
                            ) { _, item ->
                                AnimatedVisibility(
                                    visible = newRelease.isNotEmpty(),
                                ) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .padding(horizontal = 15.dp),
                                    ) {
                                        HomeItem(
                                            navController = navController,
                                            data = item,
                                        )
                                    }
                                }
                            }
                            item {
                                AnimatedVisibility(
                                    visible = moodMomentAndGenre != null,
                                ) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .padding(horizontal = 15.dp),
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
                            item {
                                Box(
                                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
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
                                                    Logger.w("HomeScreen", "regionChart: $it")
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
                                                                    CHART_SUPPORTED_COUNTRY.itemsData.indexOf(
                                                                        it,
                                                                    ),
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
                                        ) { loading ->
                                            if (!loading) {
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
                        item {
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

@Composable
fun PixelHomeGreetingHero(
    userName: String,
    onOpenMenu: () -> Unit = {},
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(Res.string.app_name).uppercase() + " • SOUNDSTAGE",
                    style = PixelTypography.eyebrow(),
                    maxLines = 1,
                )
            }
            PixelQuickPillButton(
                text = "Menu",
                icon = PulseIcons.Menu,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconTint = MaterialTheme.colorScheme.primary,
                onClick = onOpenMenu,
            )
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

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "Update Available • ${update.tagName}",
                        style = PixelTypography.cardTitle(MaterialTheme.colorScheme.onSecondaryContainer),
                        maxLines = 1,
                    )
                }
                if (!isDownloading && !isReady) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = PulseIcons.Close,
                            contentDescription = "Dismiss update notice",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "A new version of Pulse Music is available with playback fixes, synced lyrics improvements, and performance tuning.",
                style = PixelTypography.cardSubtitle(MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.86f)),
            )
            Spacer(Modifier.height(16.dp))
            when (downloadState) {
                is SharedViewModel.UpdateDownloadState.Downloading -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LinearProgressIndicator(
                            progress = { downloadState.progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        )
                        val percent = (downloadState.progress * 100).toInt()
                        val mbDown = ((downloadState.downloadedBytes * 10L) / (1024L * 1024L)).toFloat() / 10f
                        val mbTot = ((downloadState.totalBytes * 10L) / (1024L * 1024L)).toFloat() / 10f
                        Text(
                            text =
                                if (downloadState.totalBytes > 0) {
                                    "Downloading update: $percent% ($mbDown MB / $mbTot MB)"
                                } else {
                                    "Downloading update: $mbDown MB..."
                                },
                            style = PixelTypography.cardSubtitle(MaterialTheme.colorScheme.onSecondaryContainer),
                        )
                    }
                }
                is SharedViewModel.UpdateDownloadState.ReadyToInstall -> {
                    Text(
                        text = "Installing update & restarting...",
                        style = PixelTypography.chipLabel(MaterialTheme.colorScheme.primary),
                    )
                }
                else -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = onDownload,
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = if (downloadState is SharedViewModel.UpdateDownloadState.Error) "Retry Update" else "Install Update",
                                style = PixelTypography.chipLabel(MaterialTheme.colorScheme.onPrimary),
                            )
                        }
                        TextButton(
                            onClick = onDismiss,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = "Dismiss Notice",
                                style = PixelTypography.chipLabel(MaterialTheme.colorScheme.onSecondaryContainer),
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
