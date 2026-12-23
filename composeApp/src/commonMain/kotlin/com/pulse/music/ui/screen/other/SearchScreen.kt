package com.pulse.music.ui.screen.other

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.manikandan.common.Config
import com.manikandan.domain.data.entities.SongEntity
import com.manikandan.domain.data.model.browse.album.Track
import com.manikandan.domain.data.model.intent.GenericIntent
import com.manikandan.domain.data.model.searchResult.albums.AlbumsResult
import com.manikandan.domain.data.model.searchResult.artists.ArtistsResult
import com.manikandan.domain.data.model.searchResult.playlists.PlaylistsResult
import com.manikandan.domain.data.model.searchResult.songs.SongsResult
import com.manikandan.domain.data.model.searchResult.videos.VideosResult
import com.manikandan.domain.data.type.SearchResultType
import com.manikandan.domain.mediaservice.handler.PlaylistType
import com.manikandan.domain.mediaservice.handler.QueueData
import com.manikandan.domain.utils.connectArtists
import com.manikandan.domain.utils.toSongEntity
import com.manikandan.domain.utils.toTrack
import com.pulse.music.Platform
import com.pulse.music.extension.getScreenSizeInfo
import com.pulse.music.getPlatform
import com.pulse.music.ui.component.AddToPlaylistModalBottomSheet
import com.pulse.music.ui.component.CenterLoadingBox
import com.pulse.music.ui.component.MoodCategoryCard
import com.pulse.music.ui.component.rememberHolderPainter
import com.pulse.music.extension.toAppDeepLinkOrNull
import com.pulse.music.ui.component.ArtistFullWidthItems
import com.pulse.music.ui.component.Chip
import com.pulse.music.ui.component.EndOfPage
import com.pulse.music.ui.component.NowPlayingBottomSheet
import com.pulse.music.ui.component.PixelExpressiveSurfaceCard
import com.pulse.music.ui.component.PixelMotion
import com.pulse.music.ui.component.PixelQuickPillButton
import com.pulse.music.ui.component.PixelSectionHeader
import com.pulse.music.ui.component.pixelClickable
import com.pulse.music.ui.component.pixelGridScrollScale
import com.pulse.music.ui.component.pixelTapScale
import com.pulse.music.ui.component.pixelVerticalOverscroll
import com.pulse.music.ui.component.PlaylistFullWidthItems
import com.pulse.music.ui.component.ShimmerSearchItem
import com.pulse.music.ui.component.SongFullWidthItems
import com.pulse.music.ui.component.selection.SelectedSongsBottomSheet
import com.pulse.music.ui.component.selection.SongSelectionTopAppBar
import com.pulse.music.ui.component.selection.rememberSongSelectionState
import com.pulse.music.ui.icon.Album
import com.pulse.music.ui.icon.ArrowOutward
import com.pulse.music.ui.icon.Close
import com.pulse.music.ui.icon.Error
import com.pulse.music.ui.icon.GraphicEq
import com.pulse.music.ui.icon.Groups
import com.pulse.music.ui.icon.History
import com.pulse.music.ui.icon.LibraryMusic
import com.pulse.music.ui.icon.PlayCircle
import com.pulse.music.ui.icon.RssFeed
import com.pulse.music.ui.icon.Search
import com.pulse.music.ui.icon.TrendingUp
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.navigation.destination.home.MoodDestination
import com.pulse.music.ui.navigation.destination.list.AlbumDestination
import com.pulse.music.ui.navigation.destination.list.ArtistDestination
import com.pulse.music.ui.navigation.destination.list.PlaylistDestination
import com.pulse.music.ui.navigation.destination.list.PodcastDestination
import com.pulse.music.ui.navigation.destination.search.SearchDestination
import com.pulse.music.ui.theme.PixelTypography
import com.pulse.music.ui.theme.typo
import com.pulse.music.viewModel.SearchScreenUIState
import com.pulse.music.viewModel.SearchType
import com.pulse.music.viewModel.SearchViewModel
import com.pulse.music.viewModel.SharedViewModel
import com.pulse.music.viewModel.SongSelectionViewModel
import com.pulse.music.viewModel.toStringRes
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.albums
import pulsemusic.composeapp.generated.resources.artists
import pulsemusic.composeapp.generated.resources.clear_search_history
import pulsemusic.composeapp.generated.resources.error_occurred
import pulsemusic.composeapp.generated.resources.everything_you_need
import pulsemusic.composeapp.generated.resources.in_search
import pulsemusic.composeapp.generated.resources.no_results_found
import pulsemusic.composeapp.generated.resources.playlists
import pulsemusic.composeapp.generated.resources.podcasts
import pulsemusic.composeapp.generated.resources.retry
import pulsemusic.composeapp.generated.resources.search_for
import pulsemusic.composeapp.generated.resources.search_for_songs_artists_albums_playlists_and_more
import pulsemusic.composeapp.generated.resources.song
import pulsemusic.composeapp.generated.resources.videos
import pulsemusic.composeapp.generated.resources.what_do_you_want_to_listen_to

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    searchViewModel: SearchViewModel = koinInject(),
    sharedViewModel: SharedViewModel = koinInject(),
    navController: NavController,
) {
    val uriHandler = LocalUriHandler.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchScreenState by searchViewModel.searchScreenState.collectAsStateWithLifecycle()
    val uiState by searchViewModel.searchScreenUIState.collectAsStateWithLifecycle()
    val searchHistory by searchViewModel.searchHistory.collectAsStateWithLifecycle()
    val moodAndGenres by searchViewModel.moodAndGenres.collectAsStateWithLifecycle()
    val moodArtwork by searchViewModel.moodArtwork.collectAsStateWithLifecycle()

    var searchUIType by rememberSaveable { mutableStateOf(SearchUIType.EMPTY) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = searchText, selection = TextRange(searchText.length)))
    }
    LaunchedEffect(searchText) {
        if (textFieldValue.text != searchText) {
            textFieldValue = TextFieldValue(text = searchText, selection = TextRange(searchText.length))
        }
    }
    var isSearchSubmitted by rememberSaveable { mutableStateOf(false) }
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }

    var isFocused by rememberSaveable { mutableStateOf(false) }

    val screenInfo = getScreenSizeInfo()
    val isMobilePortrait = getPlatform() != Platform.Desktop && screenInfo.wDP < screenInfo.hDP
    val moodGridColumns = if (isMobilePortrait) 2 else 4

    val suggestionsState = rememberLazyListState()
    val historyState = rememberLazyListState()
    val moodGridState = rememberLazyGridState()
    val resultsState = rememberLazyListState()

    val searchForString = stringResource(Res.string.search_for)
    val songString = stringResource(Res.string.song).lowercase()
    val artistString = stringResource(Res.string.artists).lowercase()
    val albumString = stringResource(Res.string.albums).lowercase()
    val playlistString = stringResource(Res.string.playlists).lowercase()
    val videoString = stringResource(Res.string.videos).lowercase()
    val podcastString = stringResource(Res.string.podcasts).lowercase()
    val inSearchLabel = stringResource(Res.string.in_search)

    val runSearch: (String, SearchType) -> Unit = { query, type ->
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            when (type) {
                SearchType.ALL -> searchViewModel.searchAll(trimmed)
                SearchType.SONGS -> searchViewModel.searchSongs(trimmed)
                SearchType.VIDEOS -> searchViewModel.searchVideos(trimmed)
                SearchType.ALBUMS -> searchViewModel.searchAlbums(trimmed)
                SearchType.ARTISTS -> searchViewModel.searchArtists(trimmed)
                SearchType.PLAYLISTS -> searchViewModel.searchPlaylists(trimmed)
                SearchType.FEATURED_PLAYLISTS -> searchViewModel.searchFeaturedPlaylist(trimmed)
                SearchType.PODCASTS -> searchViewModel.searchPodcast(trimmed)
            }
        }
    }

    // Animated Placeholder
    val placeholderTexts =
        remember {
            listOf(
                "$searchForString $songString...",
                "$searchForString $artistString...",
                "$searchForString $albumString...",
                "$searchForString $playlistString...",
                "$searchForString $videoString...",
                "$searchForString $podcastString...",
            )
        }

    var currentPlaceholderIndex by remember { mutableIntStateOf(0) }

    // Animate placeholder - pause when focused
    LaunchedEffect(isFocused) {
        while (!isFocused) {
            delay(3000) // Change every 3 seconds
            currentPlaceholderIndex = (currentPlaceholderIndex + 1) % placeholderTexts.size
        }
    }

    var sheetSong by remember { mutableStateOf<SongEntity?>(null) }
    var showBottomSheet by remember { mutableStateOf(false) }

    val selectionState = rememberSongSelectionState()
    val selectionViewModel: SongSelectionViewModel = koinViewModel()
    var showSelectionSheet by rememberSaveable { mutableStateOf(false) }
    var showSelectionAddToPlaylist by rememberSaveable { mutableStateOf(false) }
    val currentVideoId by searchViewModel.nowPlayingVideoId.collectAsStateWithLifecycle()
    val chipRowState = rememberScrollState()
    val pullToRefreshState = rememberPullToRefreshState()

    val onMoreClick: (SongEntity) -> Unit = { song ->
        sheetSong = song
        showBottomSheet = true
    }

    LaunchedEffect(searchText) {
        if (isFocused) {
            isSearchSubmitted = false
            isExpanded = true
        }
        if (searchText.isNotEmpty() && isFocused) {
            searchViewModel.suggestQuery(searchText)
        }
    }

    LaunchedEffect(isSearchSubmitted) {
        if (isSearchSubmitted) {
            isExpanded = false
        }
    }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            isExpanded = true
        }
    }

    LaunchedEffect(isExpanded, searchText, isFocused) {
        searchUIType =
            if (searchText.isNotEmpty() && isExpanded) {
                SearchUIType.SEARCH_SUGGESTIONS
            } else if (isFocused && isExpanded) {
                SearchUIType.SEARCH_HISTORY
            } else if (searchText.isEmpty()) {
                SearchUIType.EMPTY
            } else {
                SearchUIType.SEARCH_RESULTS
            }
    }

    //On search icon click while on search screen, open keyboard. Mobile-only feature
    if (getPlatform() != Platform.Desktop) {
        val reloadDestination by sharedViewModel.reloadDestination.collectAsStateWithLifecycle()
        LaunchedEffect(reloadDestination) {
            if (reloadDestination == SearchDestination::class) {
                if (!selectionState.isActive && searchUIType == SearchUIType.EMPTY) {
                    isExpanded = true
                    focusRequester.requestFocus()
                    keyboardController?.show()
                }
                sharedViewModel.reloadDestinationDone()
            }
        }
    }

    if (showSelectionSheet) {
        val selectedIds = selectionState.selected.toList()
        SelectedSongsBottomSheet(
            count = selectedIds.size,
            onDismiss = { showSelectionSheet = false },
            onPlayNext = {
                selectionViewModel.playNext(selectedIds)
                selectionState.exit()
            },
            onAddToQueue = {
                selectionViewModel.addToQueue(selectedIds)
                selectionState.exit()
            },
            onAddToPlaylist = { showSelectionAddToPlaylist = true },
            onDownload = {
                selectionViewModel.download(selectedIds)
                selectionState.exit()
            },
            onAddToFavorite = {
                selectionViewModel.addToFavorite(selectedIds)
                selectionState.exit()
            },
        )
    }
    if (showSelectionAddToPlaylist) {
        val selectedIds = selectionState.selected.toList()
        val localPlaylists by selectionViewModel.listLocalPlaylist.collectAsStateWithLifecycle()
        AddToPlaylistModalBottomSheet(
            isBottomSheetVisible = true,
            listLocalPlaylist = localPlaylists,
            listYouTubePlaylist = emptyList(),
            onDismiss = { showSelectionAddToPlaylist = false },
            onClick = { playlist ->
                selectionViewModel.addToPlaylist(playlist.id, selectedIds)
                selectionState.exit()
            },
            onYTPlaylistClick = {},
        )
    }
    if (showBottomSheet) {
        NowPlayingBottomSheet(
            onDismiss = {
                showBottomSheet = false
                sheetSong = null
            },
            navController = navController,
            song = sheetSong,
        )
    }

    val submitQuery: (String) -> Unit = { rawQuery ->
        val trimmed = rawQuery.trim()
        val deepLink = trimmed.toAppDeepLinkOrNull()
        if (deepLink != null) {
            focusManager.clearFocus()
            keyboardController?.hide()
            sharedViewModel.setIntent(GenericIntent(data = deepLink))
        } else if (trimmed.isNotEmpty()) {
            isSearchSubmitted = true
            isExpanded = false
            focusManager.clearFocus()
            keyboardController?.hide()
            searchViewModel.insertSearchHistory(trimmed)
            runSearch(trimmed, searchScreenState.searchType)
        }
    }

    // Structural BoardUI Column layout: the pinned Search header sits strictly ABOVE the content
    // viewport so the search pill and filter chips never overlay song results, suggestions, or history.
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 10.dp, bottom = 10.dp),
            ) {
                AnimatedVisibility(
                    visible = selectionState.isActive,
                    enter = expandVertically(tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(150)),
                    exit = shrinkVertically(tween(140)) + fadeOut(tween(100)),
                ) {
                    SongSelectionTopAppBar(
                        state = selectionState,
                        onSelectAll = {
                            val visible =
                                when (searchScreenState.searchType) {
                                    SearchType.SONGS -> searchScreenState.searchSongsResult.map { it.videoId }
                                    SearchType.VIDEOS -> searchScreenState.searchVideosResult.map { it.videoId }
                                    SearchType.ALL ->
                                        searchScreenState.searchAllResult.mapNotNull {
                                            (it as? SongsResult)?.videoId ?: (it as? VideosResult)?.videoId
                                        }
                                    else -> emptyList()
                                }
                            selectionState.toggleSelectAll(visible)
                        },
                        onOpenActions = { showSelectionSheet = true },
                        containerColor = Color.Transparent,
                        windowInsets = WindowInsets(0),
                    )
                }

                // BoardUI-styled Cursor-Preserving Pill Search Bar
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border =
                        BorderStroke(
                            width = 1.dp,
                            color =
                                if (isFocused) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                },
                        ),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .heightIn(min = 50.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                focusRequester.requestFocus()
                                keyboardController?.show()
                            },
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = PulseIcons.Search,
                            contentDescription = "Search",
                            tint = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (textFieldValue.text.isEmpty()) {
                                AnimatedContent(
                                    targetState = currentPlaceholderIndex,
                                    transitionSpec = {
                                        fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                                    },
                                    label = "placeholder_animation",
                                ) { index ->
                                    Text(
                                        text = placeholderTexts[index],
                                        style =
                                            PixelTypography.chipLabel(MaterialTheme.colorScheme.onSurfaceVariant).copy(
                                                fontSize = 15.sp,
                                                lineHeight = 20.sp,
                                            ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            BasicTextField(
                                value = textFieldValue,
                                onValueChange = { updated ->
                                    textFieldValue = updated
                                    if (searchText != updated.text) {
                                        searchText = updated.text
                                    }
                                },
                                singleLine = true,
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                textStyle =
                                    PixelTypography.chipLabel(MaterialTheme.colorScheme.onSurface).copy(
                                        fontSize = 15.sp,
                                        lineHeight = 20.sp,
                                    ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { submitQuery(textFieldValue.text) }),
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                        .onFocusChanged {
                                            isFocused = it.isFocused || it.hasFocus
                                        },
                            )
                        }
                        if (searchText.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                onClick = { submitQuery(searchText) },
                                modifier = Modifier.clip(CircleShape),
                            ) {
                                Text(
                                    text = "Go",
                                    style =
                                        PixelTypography.chipLabel(MaterialTheme.colorScheme.onPrimaryContainer).copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            val clearInteraction = remember { MutableInteractionSource() }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                onClick = {
                                    searchText = ""
                                    textFieldValue = TextFieldValue("")
                                    isSearchSubmitted = false
                                    focusRequester.requestFocus()
                                },
                                interactionSource = clearInteraction,
                                modifier =
                                    Modifier
                                        .size(30.dp)
                                        .pixelTapScale(clearInteraction, pressedScale = 0.86f),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = PulseIcons.Close,
                                        contentDescription = "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = searchUIType == SearchUIType.SEARCH_RESULTS || (searchText.isNotEmpty() && isFocused),
                    enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(150)),
                    exit = shrinkVertically(tween(140)) + fadeOut(tween(100)),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .horizontalScroll(chipRowState)
                                .padding(top = 10.dp)
                                .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SearchType.entries.forEach { id ->
                            val isSelected = id == searchScreenState.searchType
                            val icon =
                                when (id) {
                                    SearchType.ALL -> PulseIcons.Search
                                    SearchType.SONGS -> PulseIcons.GraphicEq
                                    SearchType.VIDEOS -> PulseIcons.PlayCircle
                                    SearchType.ALBUMS -> PulseIcons.Album
                                    SearchType.ARTISTS -> PulseIcons.Groups
                                    SearchType.PLAYLISTS -> PulseIcons.LibraryMusic
                                    SearchType.FEATURED_PLAYLISTS -> PulseIcons.TrendingUp
                                    SearchType.PODCASTS -> PulseIcons.RssFeed
                                }
                            Chip(
                                isAnimated = uiState is SearchScreenUIState.Loading,
                                isSelected = isSelected,
                                text = stringResource(id.toStringRes()),
                                leadingIcon = icon,
                            ) {
                                if (id != searchScreenState.searchType) {
                                    searchViewModel.setSearchType(id)
                                    val query = searchText.trim()
                                    if (query.isNotEmpty()) {
                                        isSearchSubmitted = true
                                        runSearch(query, id)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
        )

        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color.Transparent),
        ) {
            AnimatedContent(
                targetState = searchUIType,
                transitionSpec = { PixelMotion.fadeThroughContentTransform() },
                modifier = Modifier.fillMaxSize(),
                label = "searchUiTypeTransition",
            ) {
                when (it) {
                    SearchUIType.SEARCH_SUGGESTIONS -> {
                        LazyColumn(
                            Modifier
                                .padding(horizontal = 16.dp)
                                .pixelVerticalOverscroll(),
                            state = suggestionsState,
                            contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                        itemsIndexed(
                            items = searchScreenState.suggestYTItems,
                            key = { index, item ->
                                val prefix = when (item) {
                                    is SongsResult -> "yt_song_${item.videoId}"
                                    is VideosResult -> "yt_video_${item.videoId}"
                                    is AlbumsResult -> "yt_album_${item.browseId}"
                                    is ArtistsResult -> "yt_artist_${item.browseId}"
                                    is PlaylistsResult -> "yt_playlist_${item.browseId}"
                                    else -> item.hashCode().toString()
                                }
                                "${prefix}_$index"
                            },
                            contentType = { _, item -> item::class.simpleName },
                        ) { _, item ->
                            SuggestItemRow(
                                searchResult = item,
                                onItemClick = { clicked ->
                                    focusManager.clearFocus()
                                    when (clicked) {
                                        is SongsResult, is VideosResult -> {
                                            val firstTrack: Track = (clicked as? SongsResult)?.toTrack() ?: (clicked as VideosResult).toTrack()
                                            val isJio = firstTrack.videoId.startsWith("saavn:")
                                            searchViewModel.setQueueData(
                                                QueueData.Data(
                                                    listTracks = arrayListOf(firstTrack),
                                                    firstPlayedTrack = firstTrack,
                                                    playlistId = if (isJio) "saavn_radio:${firstTrack.videoId}" else "RDAMVM${firstTrack.videoId}",
                                                    playlistName = "\"${searchText}\" $inSearchLabel",
                                                    playlistType = PlaylistType.RADIO,
                                                    continuation = null,
                                                ),
                                            )
                                            searchViewModel.loadMediaItem(firstTrack, type = Config.SONG_CLICK)
                                        }

                                        is ArtistsResult -> {
                                            navController.navigate(
                                                ArtistDestination(clicked.browseId),
                                            )
                                        }

                                        is AlbumsResult -> {
                                            navController.navigate(
                                                AlbumDestination(clicked.browseId),
                                            )
                                        }

                                        is PlaylistsResult -> {
                                            navController.navigate(
                                                PlaylistDestination(
                                                    clicked.browseId,
                                                ),
                                            )
                                        }
                                    }
                                },
                            )
                        }
                        itemsIndexed(
                            items = searchScreenState.suggestQueries,
                            key = { index, q -> "query_${index}_$q" },
                        ) { _, suggestion ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)),
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .pixelClickable(pressedScale = 0.98f, hoveredScale = 1.008f) {
                                            searchText = suggestion
                                            focusManager.clearFocus()
                                            isSearchSubmitted = true
                                            searchViewModel.insertSearchHistory(suggestion)
                                            runSearch(suggestion, searchScreenState.searchType)
                                        },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = PulseIcons.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = suggestion,
                                        style = PixelTypography.cardTitle(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = {
                                            searchText = suggestion
                                            focusRequester.requestFocus()
                                        },
                                    ) {
                                        Icon(
                                            imageVector = PulseIcons.ArrowOutward,
                                            contentDescription = "Search suggestion",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            EndOfPage(
                                withoutCredit = true,
                            )
                        }
                    }
                }

                SearchUIType.SEARCH_HISTORY -> {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                    ) {
                        LazyColumn(
                            state = historyState,
                            modifier = Modifier.pixelVerticalOverscroll(),
                            contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item(key = "recent_searches_header") {
                                Crossfade(
                                    targetState = searchHistory.isNotEmpty(),
                                ) { hasHistory ->
                                    if (hasHistory) {
                                        Row(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "RECENT SEARCHES",
                                                style = PixelTypography.eyebrow(),
                                                modifier = Modifier.padding(start = 4.dp),
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                onClick = { searchViewModel.deleteSearchHistory() },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = PulseIcons.Close,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Text(
                                                        text = stringResource(Res.string.clear_search_history),
                                                        style = PixelTypography.chipLabel(MaterialTheme.colorScheme.onSecondaryContainer).copy(
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                        ),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            itemsIndexed(
                                items = searchHistory,
                                key = { index, h -> "history_${index}_$h" },
                            ) { _, historyItem ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)),
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .animateItem()
                                            .clip(RoundedCornerShape(18.dp))
                                            .pixelClickable(pressedScale = 0.98f, hoveredScale = 1.008f) {
                                                searchText = historyItem
                                                focusManager.clearFocus()
                                                isSearchSubmitted = true
                                                searchViewModel.insertSearchHistory(historyItem)
                                                runSearch(historyItem, searchScreenState.searchType)
                                            },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier =
                                                Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = PulseIcons.History,
                                                contentDescription = "Search history",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = historyItem,
                                            style = PixelTypography.cardTitle(),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = {
                                                searchText = historyItem
                                                focusRequester.requestFocus()
                                            },
                                        ) {
                                            Icon(
                                                imageVector = PulseIcons.ArrowOutward,
                                                contentDescription = "Search suggestion",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                EndOfPage(
                                    withoutCredit = true,
                                )
                            }
                        }
                    }
                }

                SearchUIType.EMPTY -> {
                    val mood = moodAndGenres
                    if (mood == null) {
                        CenterLoadingBox(Modifier.fillMaxSize())
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(moodGridColumns),
                                modifier =
                                    Modifier
                                        .fillMaxHeight()
                                        .widthIn(max = 1100.dp)
                                        .padding(horizontal = 16.dp)
                                        .pixelVerticalOverscroll(),
                                state = moodGridState,
                                contentPadding = PaddingValues(top = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    PixelExpressiveSurfaceCard(
                                        modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
                                        cornerRadius = 28.dp,
                                        contentPadding = PaddingValues(vertical = 18.dp, horizontal = 16.dp),
                                    ) {
                                        PixelSectionHeader(
                                            eyebrow = "EXPLORE CATALOG",
                                            title = stringResource(Res.string.everything_you_need),
                                            subtitle = stringResource(Res.string.search_for_songs_artists_albums_playlists_and_more),
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        val quickScopes =
                                            listOf(
                                                SearchType.SONGS to PulseIcons.GraphicEq,
                                                SearchType.VIDEOS to PulseIcons.PlayCircle,
                                                SearchType.ALBUMS to PulseIcons.Album,
                                                SearchType.PLAYLISTS to PulseIcons.LibraryMusic,
                                                SearchType.ARTISTS to PulseIcons.Groups,
                                                SearchType.PODCASTS to PulseIcons.RssFeed,
                                            )
                                        Row(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            quickScopes.forEach { (scopeType, scopeIcon) ->
                                                PixelQuickPillButton(
                                                    text = stringResource(scopeType.toStringRes()),
                                                    icon = scopeIcon,
                                                    containerColor =
                                                        if (searchScreenState.searchType == scopeType) {
                                                            MaterialTheme.colorScheme.primaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                                        },
                                                    contentColor =
                                                        if (searchScreenState.searchType == scopeType) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                    iconTint =
                                                        if (searchScreenState.searchType == scopeType) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.primary
                                                        },
                                                    onClick = {
                                                        searchViewModel.setSearchType(scopeType)
                                                        focusRequester.requestFocus()
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                                mood.sections.forEachIndexed { index, section ->
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        PixelSectionHeader(
                                            eyebrow = if (index == 0) "MOODS & GENRES" else null,
                                            title = section.title,
                                            modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
                                            action = {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                ) {
                                                    Text(
                                                        text = "${section.items.size}",
                                                        style = PixelTypography.chipLabel(MaterialTheme.colorScheme.onSurfaceVariant).copy(
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                        ),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    )
                                                }
                                            },
                                        )
                                    }
                                    itemsIndexed(section.items, key = { idx, item -> "${section.title}/${idx}/${item.params}" }) { idx, item ->
                                        LaunchedEffect(item.params) {
                                            searchViewModel.loadMoodArtwork(item.params)
                                        }
                                        Box(
                                            modifier =
                                                Modifier
                                                    .animateItem()
                                                    .pixelGridScrollScale(
                                                        gridState = moodGridState,
                                                        key = "${section.title}/${idx}/${item.params}",
                                                        minScale = 0.94f,
                                                        minAlpha = 0.88f,
                                                    ),
                                        ) {
                                            MoodCategoryCard(
                                                title = item.title,
                                                artworkUrl = moodArtwork[item.params],
                                            ) {
                                                navController.navigate(MoodDestination(item.params))
                                            }
                                        }
                                    }
                                }
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    EndOfPage()
                                }
                            }
                        }
                    }
                }

                SearchUIType.SEARCH_RESULTS -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        PullToRefreshBox(
                            modifier = Modifier.fillMaxSize(),
                            state = pullToRefreshState,
                            onRefresh = {
                                val query = searchText.trim()
                                if (query.isNotEmpty()) {
                                    isSearchSubmitted = true
                                    searchViewModel.insertSearchHistory(query)
                                    runSearch(query, searchScreenState.searchType)
                                }
                            },
                            isRefreshing = uiState is SearchScreenUIState.Loading,
                            indicator = {
                                PullToRefreshDefaults.Indicator(
                                    state = pullToRefreshState,
                                    isRefreshing = uiState is SearchScreenUIState.Loading,
                                    modifier = Modifier.align(Alignment.TopCenter),
                                    containerColor = PullToRefreshDefaults.indicatorContainerColor,
                                    color = PullToRefreshDefaults.indicatorColor,
                                    maxDistance = PullToRefreshDefaults.PositionalThreshold - 5.dp,
                                )
                            },
                        ) {
                            AnimatedContent(
                                targetState = uiState,
                                transitionSpec = { PixelMotion.fadeThroughContentTransform() },
                                label = "searchResultStateTransition",
                            ) { uiState ->
                                when (uiState) {
                                    is SearchScreenUIState.Loading -> {
                                        LazyColumn(
                                            contentPadding =
                                                PaddingValues(
                                                    top = 12.dp,
                                                    bottom = 120.dp,
                                                ),
                                        ) {
                                            items(10) {
                                                ShimmerSearchItem()
                                            }
                                        }
                                    }

                                    is SearchScreenUIState.Success -> {
                                        // Auto-clear search focus when results arrive so single-tap immediately plays songs
                                        LaunchedEffect(Unit) {
                                            focusManager.clearFocus()
                                        }
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            // Search Results List
                                            val currentResults =
                                                when (searchScreenState.searchType) {
                                                    SearchType.ALL -> searchScreenState.searchAllResult
                                                    SearchType.SONGS -> searchScreenState.searchSongsResult
                                                    SearchType.VIDEOS -> searchScreenState.searchVideosResult
                                                    SearchType.ALBUMS -> searchScreenState.searchAlbumsResult
                                                    SearchType.ARTISTS -> searchScreenState.searchArtistsResult
                                                    SearchType.PLAYLISTS -> searchScreenState.searchPlaylistsResult
                                                    SearchType.FEATURED_PLAYLISTS -> searchScreenState.searchFeaturedPlaylistsResult
                                                    SearchType.PODCASTS -> searchScreenState.searchPodcastsResult
                                                }

                                            AnimatedContent(
                                                targetState = currentResults.isNotEmpty(),
                                                transitionSpec = { PixelMotion.fadeThroughContentTransform() },
                                                label = "searchResultsEmptyTransition",
                                            ) {
                                                if (it) {
                                                    LazyColumn(
                                                        modifier = Modifier.pixelVerticalOverscroll(),
                                                        contentPadding =
                                                            PaddingValues(
                                                                start = 4.dp,
                                                                end = 4.dp,
                                                                top = 10.dp,
                                                                bottom = 10.dp,
                                                            ),
                                                        state = resultsState,
                                                    ) {
                                                        itemsIndexed(
                                                            items = currentResults,
                                                            key = { index, result ->
                                                                val prefix = when (result) {
                                                                    is SongsResult -> "res_song_${result.videoId}"
                                                                    is VideosResult -> "res_video_${result.videoId}"
                                                                    is AlbumsResult -> "res_album_${result.browseId}"
                                                                    is ArtistsResult -> "res_artist_${result.browseId}"
                                                                    is PlaylistsResult -> "res_playlist_${result.browseId}"
                                                                    else -> result.hashCode().toString()
                                                                }
                                                                "${prefix}_$index"
                                                            },
                                                            contentType = { _, result -> result::class.simpleName },
                                                        ) { _, result ->
                                                            when (result) {
                                                                is SongsResult -> {
                                                                    SongFullWidthItems(
                                                                        track = result.toTrack(),
                                                                        isPlaying = result.videoId == currentVideoId,
                                                                        modifier = Modifier,
                                                                        onMoreClickListener = {
                                                                            onMoreClick(result.toTrack().toSongEntity())
                                                                        },
                                                                        onClickListener = {
                                                                            focusManager.clearFocus()
                                                                            val firstTrack = result.toTrack()
                                                                            val isJio = result.videoId.startsWith("saavn:")
                                                                            searchViewModel.setQueueData(
                                                                                QueueData.Data(
                                                                                    listTracks = arrayListOf(firstTrack),
                                                                                    firstPlayedTrack = firstTrack,
                                                                                    playlistId = if (isJio) "saavn_radio:${result.videoId}" else "RDAMVM${result.videoId}",
                                                                                    playlistName = "\"${searchText}\" $inSearchLabel",
                                                                                    playlistType = PlaylistType.RADIO,
                                                                                    continuation = null,
                                                                                ),
                                                                            )
                                                                            searchViewModel.loadMediaItem(firstTrack, Config.SONG_CLICK)
                                                                        },
                                                                        onAddToQueue = {
                                                                            sharedViewModel.addListToQueue(
                                                                                arrayListOf(result.toTrack()),
                                                                            )
                                                                        },
                                                                        selectionMode = selectionState.isActive,
                                                                        isSelected = selectionState.isSelected(result.videoId),
                                                                        onLongClick = { selectionState.start(it) },
                                                                        onSelectToggle = { selectionState.toggle(it) },
                                                                    )
                                                                }

                                                                is VideosResult -> {
                                                                    SongFullWidthItems(
                                                                        track = result.toTrack(),
                                                                        isPlaying = result.videoId == currentVideoId,
                                                                        modifier = Modifier,
                                                                        onMoreClickListener = {
                                                                            onMoreClick(result.toTrack().toSongEntity())
                                                                        },
                                                                        onClickListener = {
                                                                            focusManager.clearFocus()
                                                                            val firstTrack = result.toTrack()
                                                                            searchViewModel.setQueueData(
                                                                                QueueData.Data(
                                                                                    listTracks = arrayListOf(firstTrack),
                                                                                    firstPlayedTrack = firstTrack,
                                                                                    playlistId = "RDAMVM${result.videoId}",
                                                                                    playlistName = "\"${searchText}\" $inSearchLabel",
                                                                                    playlistType = PlaylistType.RADIO,
                                                                                    continuation = null,
                                                                                ),
                                                                            )
                                                                            searchViewModel.loadMediaItem(firstTrack, Config.VIDEO_CLICK)
                                                                        },
                                                                        onAddToQueue = {
                                                                            sharedViewModel.addListToQueue(
                                                                                arrayListOf(result.toTrack()),
                                                                            )
                                                                        },
                                                                        selectionMode = selectionState.isActive,
                                                                        isSelected = selectionState.isSelected(result.videoId),
                                                                        onLongClick = { selectionState.start(it) },
                                                                        onSelectToggle = { selectionState.toggle(it) },
                                                                    )
                                                                }

                                                                is AlbumsResult -> {
                                                                    PlaylistFullWidthItems(
                                                                        data = result,
                                                                        onClickListener = {
                                                                            navController.navigate(
                                                                                AlbumDestination(
                                                                                    result.browseId.removePrefix("VL"),
                                                                                ),
                                                                            )
                                                                        },
                                                                    )
                                                                }

                                                                is ArtistsResult -> {
                                                                    ArtistFullWidthItems(
                                                                        data = result,
                                                                        onClickListener = {
                                                                            navController.navigate(
                                                                                ArtistDestination(
                                                                                    result.browseId,
                                                                                ),
                                                                            )
                                                                        },
                                                                    )
                                                                }

                                                                is PlaylistsResult -> {
                                                                    PlaylistFullWidthItems(
                                                                        data = result,
                                                                        onClickListener = {
                                                                            if (result.resultType == "Podcast") {
                                                                                navController.navigate(
                                                                                    PodcastDestination(
                                                                                        result.browseId,
                                                                                    ),
                                                                                )
                                                                            } else {
                                                                                navController.navigate(
                                                                                    PlaylistDestination(
                                                                                        result.browseId,
                                                                                    ),
                                                                                )
                                                                            }
                                                                        },
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        // Space at bottom to account for bottom navigation and mini player
                                                        item { Spacer(modifier = Modifier.height(150.dp)) }
                                                    }
                                                } else {
                                                    PixelSearchStateCard(
                                                        icon = PulseIcons.Search,
                                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        title = stringResource(Res.string.no_results_found),
                                                        subtitle = stringResource(Res.string.search_for_songs_artists_albums_playlists_and_more),
                                                        actionLabel = stringResource(Res.string.what_do_you_want_to_listen_to),
                                                        modifier = Modifier.fillMaxSize().padding(top = 16.dp, bottom = 120.dp, start = 24.dp, end = 24.dp),
                                                        onAction = {
                                                            searchText = ""
                                                            isSearchSubmitted = false
                                                            searchUIType = SearchUIType.EMPTY
                                                            focusRequester.requestFocus()
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    is SearchScreenUIState.Error -> {
                                        PixelSearchStateCard(
                                            icon = PulseIcons.Error,
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                            title = stringResource(Res.string.error_occurred),
                                            actionLabel = stringResource(Res.string.retry),
                                            modifier = Modifier.fillMaxSize().padding(top = 16.dp, bottom = 120.dp, start = 24.dp, end = 24.dp),
                                            onAction = {
                                                if (searchText.isNotEmpty()) {
                                                    runSearch(searchText, searchScreenState.searchType)
                                                }
                                            },
                                        )
                                    }

                                    SearchScreenUIState.Empty -> {
                                        PixelSearchStateCard(
                                            icon = PulseIcons.Search,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            title = stringResource(Res.string.no_results_found),
                                            subtitle = stringResource(Res.string.search_for_songs_artists_albums_playlists_and_more),
                                            actionLabel = stringResource(Res.string.what_do_you_want_to_listen_to),
                                            modifier = Modifier.fillMaxSize().padding(top = 16.dp, bottom = 120.dp, start = 24.dp, end = 24.dp),
                                            onAction = {
                                                searchText = ""
                                                isSearchSubmitted = false
                                                searchUIType = SearchUIType.EMPTY
                                                focusRequester.requestFocus()
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
fun SuggestItemRow(
    searchResult: SearchResultType,
    onItemClick: (SearchResultType) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .pixelClickable(pressedScale = 0.98f, hoveredScale = 1.01f) { onItemClick(searchResult) },
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val url =
                when (searchResult) {
                    is SongsResult -> searchResult.thumbnails?.lastOrNull()?.url
                    is AlbumsResult -> searchResult.thumbnails.lastOrNull()?.url
                    is ArtistsResult -> searchResult.thumbnails.lastOrNull()?.url
                    is PlaylistsResult -> searchResult.thumbnails.lastOrNull()?.url
                    is VideosResult -> searchResult.thumbnails?.lastOrNull()?.url
                    else -> null
                }
            val thumbShape = if (searchResult is ArtistsResult) CircleShape else RoundedCornerShape(12.dp)

            Box(
                modifier =
                    Modifier
                        .size(44.dp)
                        .clip(thumbShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), thumbShape),
            ) {
                AsyncImage(
                    model =
                        ImageRequest
                            .Builder(LocalPlatformContext.current)
                            .data(url)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .diskCacheKey(url)
                            .crossfade(true)
                            .build(),
                    placeholder = rememberHolderPainter(),
                    error = rememberHolderPainter(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(thumbShape),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                val title =
                    when (searchResult) {
                        is SongsResult -> searchResult.title
                        is AlbumsResult -> searchResult.title
                        is ArtistsResult -> searchResult.artist
                        is PlaylistsResult -> searchResult.title
                        is VideosResult -> searchResult.title
                        else -> null
                    } ?: "Unknown"

                Text(
                    text = title,
                    style = PixelTypography.cardTitle(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))

                val subtitle =
                    when (searchResult) {
                        is SongsResult -> searchResult.artists?.map { it.name }?.connectArtists()
                        is AlbumsResult -> searchResult.artists.map { it.name }.connectArtists()
                        is PlaylistsResult -> searchResult.author.ifEmpty { "YouTube Music" }
                        is ArtistsResult -> stringResource(Res.string.artists)
                        is VideosResult -> searchResult.artists?.map { it.name }?.connectArtists()
                        else -> null
                    } ?: "Unknown"

                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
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
private fun PixelSearchStateCard(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    modifier: Modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
    onAction: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier.verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) {
        PixelExpressiveSurfaceCard(cornerRadius = 28.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(containerColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = title,
                    style = PixelTypography.sectionTitle(),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = subtitle,
                        style = PixelTypography.sectionSubtitle(),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (!actionLabel.isNullOrBlank() && onAction != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        shape = CircleShape,
                        onClick = onAction,
                    ) {
                        Text(
                            text = actionLabel,
                            style = PixelTypography.chipLabel(),
                        )
                    }
                }
            }
        }
    }
}

enum class SearchUIType {
    EMPTY,
    SEARCH_HISTORY,
    SEARCH_SUGGESTIONS,
    SEARCH_RESULTS,
}