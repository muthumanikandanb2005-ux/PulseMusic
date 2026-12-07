package com.pulse.music.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.manikandan.domain.data.entities.AlbumEntity
import com.manikandan.domain.data.entities.LocalPlaylistEntity
import com.manikandan.domain.data.entities.PlaylistEntity
import com.manikandan.domain.data.entities.PodcastsEntity
import com.manikandan.domain.data.model.browse.album.Track
import com.manikandan.domain.data.model.browse.artist.ResultAlbum
import com.manikandan.domain.data.model.browse.artist.ResultPlaylist
import com.manikandan.domain.data.model.browse.artist.ResultSingle
import com.manikandan.domain.data.model.home.Content
import com.manikandan.domain.data.model.home.HomeItem
import com.manikandan.domain.data.model.home.chart.ItemArtist
import com.manikandan.domain.data.model.home.chart.ItemVideo
import com.manikandan.domain.data.model.mood.genre.ItemsPlaylist
import com.manikandan.domain.data.model.mood.moodmoments.Item
import com.manikandan.domain.data.model.searchResult.albums.AlbumsResult
import com.manikandan.domain.data.model.searchResult.playlists.PlaylistsResult
import com.manikandan.domain.data.model.searchResult.songs.Artist
import com.manikandan.domain.data.type.ChartItem
import com.manikandan.domain.data.type.HomeContentType
import com.manikandan.domain.data.type.MonthlyRecapItem
import com.manikandan.domain.mediaservice.handler.PlaylistType
import com.manikandan.domain.mediaservice.handler.QueueData
import com.manikandan.domain.utils.connectArtists
import com.manikandan.domain.utils.toListName
import com.manikandan.domain.utils.toSongEntity
import com.manikandan.domain.utils.toTrack
import com.manikandan.logger.Logger
import com.pulse.music.Platform
import com.pulse.music.expect.ui.HorizontalScrollBar
import com.pulse.music.getPlatform
import com.pulse.music.ui.icon.ArrowForwardIos
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.navigation.destination.list.AlbumDestination
import com.pulse.music.ui.navigation.destination.list.ArtistDestination
import com.pulse.music.ui.navigation.destination.list.PlaylistDestination
import com.pulse.music.ui.navigation.destination.list.PodcastDestination
import com.pulse.music.ui.theme.LocalForceDarkText
import com.pulse.music.ui.theme.PixelTypography
import com.pulse.music.ui.theme.typo
import com.pulse.music.viewModel.HomeViewModel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.album
import pulsemusic.composeapp.generated.resources.app_name
import pulsemusic.composeapp.generated.resources.description
import pulsemusic.composeapp.generated.resources.playlist
import pulsemusic.composeapp.generated.resources.subscribers
import pulsemusic.composeapp.generated.resources.wrapped_recap_subtitle
import pulsemusic.composeapp.generated.resources.you

@Composable
fun HomeItem(
    homeViewModel: HomeViewModel = koinViewModel(),
    dataStoreManager: com.manikandan.domain.manager.DataStoreManager = org.koin.compose.koinInject(),
    navController: NavController,
    data: HomeItem,
) {
    val watchVideo by dataStoreManager.watchVideoInsteadOfPlayingAudio.collectAsStateWithLifecycle(initialValue = com.manikandan.domain.manager.DataStoreManager.FALSE)
    val isVideoEnabled = watchVideo == com.manikandan.domain.manager.DataStoreManager.TRUE
    var bottomSheetShow by remember { mutableStateOf(false) }

    val lazyListState = rememberLazyListState()
    val snapperFlingBehavior = rememberSnapFlingBehavior(SnapLayoutInfoProvider(lazyListState = lazyListState))

    var track by remember { mutableStateOf<Track?>(null) }

    if (bottomSheetShow) {
        NowPlayingBottomSheet(
            onDismiss = { bottomSheetShow = false },
            song = track?.toSongEntity(),
            navController = navController,
        )
    }

    val channelId = data.channelId
    Column {
        Row(
            modifier =
                (
                    if (channelId != null) {
                        Modifier
                            .focusable(true)
                            .clip(RoundedCornerShape(16.dp))
                            .pixelClickable(pressedScale = 0.96f, hoveredScale = 1.02f) {
                                navController.navigate(
                                    ArtistDestination(
                                        channelId = channelId,
                                    ),
                                )
                            }
                    } else {
                        Modifier
                    }
                ).fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(
                visible = (data.thumbnail?.lastOrNull() != null),
                modifier = Modifier.align(Alignment.CenterVertically),
            ) {
                AsyncImage(
                    model =
                        ImageRequest
                            .Builder(LocalPlatformContext.current)
                            .data(data.thumbnail?.lastOrNull()?.url)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .diskCacheKey(data.thumbnail?.lastOrNull()?.url)
                            .crossfade(false)
                            .build(),
                    contentDescription = "",
                    placeholder = rememberHolderPainter(),
                    error = rememberHolderPainter(),
                    modifier =
                        Modifier
                            .padding(end = 10.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(
                                1.5.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                CircleShape,
                            ),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                AnimatedVisibility(visible = !data.subtitle.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 2.dp),
                    ) {
                        Text(
                            text = (data.subtitle ?: "").uppercase(),
                            style = PixelTypography.eyebrow(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = data.title,
                    style = PixelTypography.sectionTitle(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (channelId != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                ) {
                    Icon(
                        imageVector = PulseIcons.ArrowForwardIos,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(7.dp).size(12.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        LazyRow(
            state = lazyListState,
            flingBehavior = snapperFlingBehavior,
        ) {
            itemsIndexed(
                items = data.contents,
                key = { idx, temp ->
                    val baseId = temp?.videoId?.ifBlank { null }
                        ?: temp?.browseId?.ifBlank { null }
                        ?: temp?.playlistId?.ifBlank { null }
                        ?: temp.hashCode().toString()
                    "hi_${idx}_$baseId"
                },
                contentType = { _, temp ->
                    if (temp?.playlistId != null) "playlist" else if (temp?.videoId != null) "video" else "artist"
                },
            ) { _, temp ->
                if (temp != null) {
                    val browseId = temp.browseId
                    val playlistId = temp.playlistId
                    if ((playlistId != null && temp.videoId == null) || (playlistId != null && temp.videoId == "")) {
                        if (playlistId.startsWith("UC")) {
                            HomeItemArtist(onClick = {
                                navController.navigate(
                                    ArtistDestination(
                                        channelId = playlistId,
                                    ),
                                )
                            }, data = temp)
                        } else if (playlistId.startsWith("OLAK") || playlistId.startsWith("VLOLAK")) {
                            HomeItemContentPlaylist(onClick = {
                                navController.navigate(
                                    AlbumDestination(
                                        browseId = playlistId.removePrefix("VL"),
                                    ),
                                )
                            }, data = temp)
                        } else {
                            HomeItemContentPlaylist(onClick = {
                                navController.navigate(
                                    PlaylistDestination(
                                        playlistId = playlistId,
                                    ),
                                )
                            }, data = temp)
                        }
                    } else if ((browseId != null && temp.videoId == null) || (browseId != null && temp.videoId == "")) {
                        if (browseId.startsWith("UC")) {
                            HomeItemArtist(onClick = {
                                navController.navigate(
                                    ArtistDestination(
                                        channelId = browseId,
                                    ),
                                )
                            }, data = temp)
                        } else if (browseId.startsWith("MPSP")) {
                            HomeItemContentPlaylist(onClick = {
                                navController.navigate(
                                    PodcastDestination(
                                        podcastId = browseId,
                                    ),
                                )
                            }, data = temp)
                        } else if (browseId.startsWith("VL") || browseId.startsWith("PL") || browseId.startsWith("RD")) {
                            HomeItemContentPlaylist(onClick = {
                                navController.navigate(
                                    PlaylistDestination(
                                        playlistId = browseId,
                                    ),
                                )
                            }, data = temp)
                        } else {
                            HomeItemContentPlaylist(onClick = {
                                navController.navigate(
                                    AlbumDestination(
                                        browseId = browseId.removePrefix("VL"),
                                    ),
                                )
                            }, data = temp)
                        }
                    } else if (isVideoEnabled && temp.thumbnails.firstOrNull()?.width != temp.thumbnails.firstOrNull()?.height) {
                        HomeItemVideo(
                            onClick = {
                                val firstQueue: Track = temp.toTrack()
                                homeViewModel.setQueueData(
                                    QueueData.Data(
                                        listTracks = arrayListOf(firstQueue),
                                        firstPlayedTrack = firstQueue,
                                        playlistId = "RDAMVM${temp.videoId}",
                                        playlistName = temp.title,
                                        playlistType = PlaylistType.RADIO,
                                        continuation = null,
                                    ),
                                )
                                homeViewModel.loadMediaItem(
                                    firstQueue,
                                    Config.SONG_CLICK,
                                )
                            },
                            onLongClick = {
                                track = temp.toTrack()
                                bottomSheetShow = true
                            },
                            data = temp,
                        )
                    } else {
                        HomeItemSong(
                            onClick = {
                                val firstQueue: Track = temp.toTrack()
                                homeViewModel.setQueueData(
                                    QueueData.Data(
                                        listTracks = arrayListOf(firstQueue),
                                        firstPlayedTrack = firstQueue,
                                        playlistId = "RDAMVM${temp.videoId}",
                                        playlistName = temp.title,
                                        playlistType = PlaylistType.RADIO,
                                        continuation = null,
                                    ),
                                )
                                homeViewModel.loadMediaItem(
                                    firstQueue,
                                    Config.SONG_CLICK,
                                )
                            },
                            onLongClick = {
                                track = temp.toTrack()
                                bottomSheetShow = true
                            },
                            data = temp,
                        )
                    }
                }
            }
        }
        if (getPlatform() == Platform.Desktop) {
            HorizontalScrollBar(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                scrollState = lazyListState,
            )
        }
    }
}

@Composable
fun HomeItemContentPlaylist(
    onClick: () -> Unit,
    data: HomeContentType,
    thumbSize: Dp = 160.dp,
    forceDark: Boolean = LocalForceDarkText.current,
) {
    val titleColor = if (forceDark) Color.White else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (forceDark) Color(0xFFA8A8A8) else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        Modifier
            .wrapContentSize()
            .focusable(true)
            .clip(RoundedCornerShape(18.dp))
            .pixelClickable(pressedScale = 0.94f, hoveredScale = 1.025f) {
                onClick()
            },
    ) {
        Column(
            modifier =
                Modifier
                    .padding(10.dp)
                    .heightIn(min = thumbSize + 76.dp),
        ) {
            val thumb =
                when (data) {
                    is Content -> data.thumbnails.lastOrNull()?.url
                    is com.manikandan.domain.data.model.mood.genre.Content -> data.thumbnail?.lastOrNull()?.url
                    is com.manikandan.domain.data.model.mood.moodmoments.Content -> data.thumbnails?.lastOrNull()?.url
                    is LocalPlaylistEntity -> data.thumbnail
                    is ChartItem -> null
                    is PlaylistsResult -> data.thumbnails.lastOrNull()?.url
                    is AlbumEntity -> data.thumbnails
                    is PlaylistEntity -> data.thumbnails
                    is ResultSingle -> data.thumbnails.lastOrNull()?.url
                    is ResultAlbum -> data.thumbnails.lastOrNull()?.url
                    is ResultPlaylist -> data.thumbnails.lastOrNull()?.url
                    is PodcastsEntity -> data.thumbnail
                    is AlbumsResult -> data.thumbnails.lastOrNull()?.url
                    // A recap owns no artwork; it borrows the month's own top song's, resolved
                    // where the recap itself is (LibraryViewModel.getMonthlyRecaps).
                    // Deliberately null: a recap has no artwork of its own, so it falls to
                    // the title placeholder below — the same tile a local playlist without
                    // a thumbnail gets. Same reason ChartItem above is null.
                    is MonthlyRecapItem -> null
                    else -> null
                }
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(thumb)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(thumb)
                        .crossfade(false)
                        .build(),
                placeholder =
                    when (data) {
                        is LocalPlaylistEntity -> {
                            painterPlaylistThumbnail(
                                data.title,
                                style = typo().bodySmall,
                                thumbSize * 0.9f to thumbSize * 0.9f,
                            )
                        }

                        is ChartItem -> {
                            painterPlaylistThumbnail(
                                data.name,
                                style = typo().bodySmall,
                                thumbSize * 0.9f to thumbSize * 0.9f,
                            )
                        }

                        // A month whose top song has no artwork still has a name, and the
                        // deterministic title tile reads as a playlist where the grey holder
                        // reads as a failed load.
                        is MonthlyRecapItem -> {
                            painterPlaylistThumbnail(
                                data.title,
                                style = typo().bodySmall,
                                thumbSize * 0.9f to thumbSize * 0.9f,
                            )
                        }

                        else -> {
                            rememberHolderPainter()
                        }
                    },
                error =
                    when (data) {
                        is LocalPlaylistEntity -> {
                            painterPlaylistThumbnail(
                                data.title,
                                style = typo().bodySmall,
                                thumbSize * 0.9f to thumbSize * 0.9f,
                            )
                        }

                        is ChartItem -> {
                            painterPlaylistThumbnail(
                                data.name,
                                style = typo().bodySmall,
                                thumbSize * 0.9f to thumbSize * 0.9f,
                            )
                        }

                        // A month whose top song has no artwork still has a name, and the
                        // deterministic title tile reads as a playlist where the grey holder
                        // reads as a failed load.
                        is MonthlyRecapItem -> {
                            painterPlaylistThumbnail(
                                data.title,
                                style = typo().bodySmall,
                                thumbSize * 0.9f to thumbSize * 0.9f,
                            )
                        }

                        else -> {
                            rememberHolderPainter()
                        }
                    },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .size(thumbSize)
                        .aspectRatio(1f)
                        .clip(
                            RoundedCornerShape(20.dp),
                        ).border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                            RoundedCornerShape(20.dp),
                        ),
            )
            Text(
                text =
                    when (data) {
                        is Content -> data.title
                        is com.manikandan.domain.data.model.mood.genre.Content -> data.title.title
                        is com.manikandan.domain.data.model.mood.moodmoments.Content -> data.title
                        is LocalPlaylistEntity -> data.title
                        is ChartItem -> data.name
                        is PlaylistsResult -> data.title
                        is AlbumEntity -> data.title
                        is PlaylistEntity -> data.title
                        is ResultSingle -> data.title
                        is ResultAlbum -> data.title
                        is ResultPlaylist -> data.title
                        is PodcastsEntity -> data.title
                        is AlbumsResult -> data.title
                        is MonthlyRecapItem -> data.title
                        else -> ""
                    },
                style = PixelTypography.cardTitle(titleColor),
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .width(thumbSize)
                        .wrapContentHeight(align = Alignment.CenterVertically)
                        .padding(top = 8.dp),
            )
            Text(
                text =
                    when (data) {
                        is Content -> {
                            data.description
                                ?: if (data.playlistId == null) {
                                    (
                                        if (!data.artists.isNullOrEmpty()) {
                                            data.artists
                                                .toListName()
                                                .connectArtists()
                                        } else {
                                            stringResource(Res.string.album)
                                        }
                                    )
                                } else {
                                    stringResource(Res.string.playlist)
                                }
                        }

                        is com.manikandan.domain.data.model.mood.genre.Content -> {
                            data.title.subtitle
                        }

                        is com.manikandan.domain.data.model.mood.moodmoments.Content -> {
                            data.subtitle
                        }

                        is LocalPlaylistEntity -> {
                            stringResource(Res.string.you)
                        }

                        is ChartItem -> {
                            stringResource(Res.string.app_name)
                        }

                        is PlaylistsResult -> {
                            data.author
                        }

                        is AlbumEntity -> {
                            data.artistName?.connectArtists() ?: stringResource(Res.string.album)
                        }

                        is PlaylistEntity -> {
                            data.author ?: stringResource(Res.string.playlist)
                        }

                        is ResultSingle -> {
                            data.year
                        }

                        is ResultAlbum -> {
                            data.year
                        }

                        is ResultPlaylist -> {
                            data.author
                        }

                        is PodcastsEntity -> {
                            data.authorName
                        }

                        is MonthlyRecapItem -> {
                            stringResource(Res.string.wrapped_recap_subtitle)
                        }

                        is AlbumsResult -> {
                            data.year
                        }

                        else -> {
                            ""
                        }
                    },
                style = PixelTypography.cardSubtitle(subtitleColor),
                minLines = 1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .width(thumbSize)
                        .wrapContentHeight(align = Alignment.CenterVertically)
                        .padding(top = 2.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickPicksItem(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    widthDp: Dp,
    data: Content,
) {
    val rowWidth = (widthDp - 16.dp).coerceAtLeast(180.dp)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)),
        modifier =
            Modifier
                .width(rowWidth)
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .focusable(true)
                .clip(RoundedCornerShape(16.dp))
                .pixelCombinedClickable(
                    pressedScale = 0.96f,
                    hoveredScale = 1.015f,
                    onClick = onClick,
                    onLongClick = onLongClick,
                ),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val cardThumb = com.manikandan.domain.extension.upgradeArtworkUrl(
                data.thumbnails.maxByOrNull { it.width.toLong() * it.height.toLong() }?.url
                    ?: data.thumbnails.lastOrNull()?.url,
            )
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(cardThumb)
                        .crossfade(false)
                        .diskCacheKey(cardThumb)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .build(),
                placeholder = rememberHolderPainter(),
                contentDescription = stringResource(Res.string.description),
                contentScale = ContentScale.Crop,
                filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                modifier =
                    Modifier
                        .align(Alignment.CenterVertically)
                        .size(46.dp)
                        .clip(
                            RoundedCornerShape(12.dp),
                        ).border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
                            RoundedCornerShape(12.dp),
                        ),
            )
            Column(
                Modifier
                    .padding(start = 12.dp)
                    .weight(1f)
                    .align(Alignment.CenterVertically),
                verticalArrangement = Arrangement.Center,
            ) {
                // One line + ellipsis: parent LazyHorizontalGrid uses GridCells.Fixed(4) over
                // fixed 256.dp, keeping every cell 64.dp tall.
                Text(
                    text = data.title,
                    style = PixelTypography.cardTitle(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(align = Alignment.CenterVertically)
                            .padding(bottom = 2.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.animation.AnimatedVisibility(visible = data.isExplicit == true) {
                        ExplicitBadge(
                            modifier =
                                Modifier
                                    .size(18.dp)
                                    .padding(end = 4.dp),
                        )
                    }
                    Text(
                        text = data.artists.toListName().connectArtists(),
                        style = PixelTypography.cardSubtitle(),
                        minLines = 1,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(align = Alignment.CenterVertically),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeItemSong(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    data: Content,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .focusable(true)
                .clip(RoundedCornerShape(18.dp))
                .pixelCombinedClickable(
                    pressedScale = 0.94f,
                    hoveredScale = 1.025f,
                    onClick = onClick,
                    onLongClick = onLongClick,
                ),
    ) {
        Column(
            modifier =
                Modifier
                    .padding(10.dp)
                    .heightIn(min = 236.dp),
        ) {
            val thumb =
                data.thumbnails.lastOrNull()?.url?.let {
                    if (it.contains("w120")) {
                        Regex("([wh])120").replace(it, "$1544")
                    } else {
                        it
                    }
                }
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(thumb)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(thumb)
                        .crossfade(false)
                        .build(),
                placeholder = rememberHolderPainter(),
                error = rememberHolderPainter(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(160.dp)
                        .clip(
                            RoundedCornerShape(20.dp),
                        ).border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                            RoundedCornerShape(20.dp),
                        ),
            )
            Text(
                text = data.title,
                style = PixelTypography.cardTitle(),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .width(160.dp)
                        .wrapContentHeight(align = Alignment.CenterVertically)
                        .padding(top = 8.dp),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedVisibility(visible = data.isExplicit == true) {
                    ExplicitBadge(
                        modifier =
                            Modifier
                                .size(20.dp)
                                .padding(end = 4.dp)
                                .weight(1f),
                    )
                }
                Text(
                    text =
                        listOfNotNull(
                            data.artists
                                .toListName()
                                .connectArtists()
                                .takeIf { it.isNotBlank() },
                            data.album?.name?.takeIf { it.isNotBlank() },
                        ).joinToString(" • "),
                    style = PixelTypography.cardSubtitle(),
                    minLines = 1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .width(160.dp)
                            .wrapContentHeight(align = Alignment.CenterVertically)
                            .padding(vertical = 3.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeItemVideo(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    data: Content,
    forceDark: Boolean = LocalForceDarkText.current,
) {
    val titleColor = if (forceDark) Color.White else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (forceDark) Color(0xFFA8A8A8) else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        Modifier
            .fillMaxSize()
            .focusable(true)
            .clip(RoundedCornerShape(18.dp))
            .pixelCombinedClickable(
                pressedScale = 0.94f,
                hoveredScale = 1.025f,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Column(
            modifier =
                Modifier
                    .padding(10.dp)
                    .heightIn(min = 236.dp),
        ) {
            val thumb = data.thumbnails.lastOrNull()?.url
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(thumb)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(thumb)
                        .crossfade(false)
                        .build(),
                placeholder = rememberHolderPainter(isVideo = true),
                error = rememberHolderPainter(isVideo = true),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .height(160.dp)
                        .aspectRatio(16f / 9f)
                        .clip(
                            RoundedCornerShape(18.dp),
                        ).border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                            RoundedCornerShape(18.dp),
                        ),
            )
            Text(
                text = data.title,
                style = PixelTypography.cardTitle(titleColor),
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .width(284.5.dp)
                        .wrapContentHeight(align = Alignment.CenterVertically)
                        .padding(top = 8.dp),
            )
            Text(
                text =
                    listOfNotNull(
                        data.artists
                            .toListName()
                            .connectArtists()
                            .takeIf { it.isNotBlank() },
                        data.views?.takeIf { it.isNotBlank() },
                    ).joinToString(" • "),
                style = PixelTypography.cardSubtitle(subtitleColor),
                minLines = 1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .width(284.5.dp)
                        .wrapContentHeight(align = Alignment.CenterVertically)
                        .padding(vertical = 2.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeItemArtist(
    onClick: () -> Unit,
    data: Content,
    forceDark: Boolean = LocalForceDarkText.current,
) {
    val titleColor = if (forceDark) Color.White else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (forceDark) Color(0xFFA8A8A8) else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        Modifier
            .fillMaxSize()
            .focusable(true)
            .clip(RoundedCornerShape(18.dp))
            .pixelClickable(pressedScale = 0.94f, hoveredScale = 1.025f) {
                onClick()
            },
    ) {
        Column(
            modifier =
                Modifier
                    .padding(10.dp)
                    .heightIn(min = 236.dp),
        ) {
            val thumb = data.thumbnails.lastOrNull()?.url
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(thumb)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(thumb)
                        .crossfade(false)
                        .build(),
                placeholder = rememberHolderPainter(),
                error = rememberHolderPainter(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(160.dp)
                        .clip(CircleShape)
                        .border(
                            1.5.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            CircleShape,
                        ),
            )
            Text(
                text = data.title,
                style = PixelTypography.cardTitle(titleColor),
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .width(160.dp)
                        .wrapContentHeight(align = Alignment.CenterVertically)
                        .padding(top = 8.dp),
            )
            Text(
                text = data.description?.takeIf { it.isNotBlank() }.orEmpty(),
                style = PixelTypography.cardSubtitle(subtitleColor),
                minLines = 1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .width(160.dp)
                        .wrapContentHeight(align = Alignment.CenterVertically),
            )
        }
    }
}

@Composable
fun MoodMomentAndGenreHomeItem(
    title: String,
    stripeColor: Long,
    onClick: () -> Unit,
) {
    val accent = Color(stripeColor)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 26.dp else 18.dp,
        animationSpec = PixelMotion.SpringDpBouncy,
        label = "homeGenreMorph",
    )
    val tileShape = RoundedCornerShape(cornerRadius)
    val containerColor =
        accent
            .copy(alpha = 0.14f)
            .compositeOver(MaterialTheme.colorScheme.surfaceContainerHigh)

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = tileShape,
        color = containerColor,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier =
            Modifier
                .width(188.dp)
                .height(66.dp)
                .padding(horizontal = 5.dp, vertical = 4.dp)
                .pixelTapScale(interactionSource, pressedScale = 0.94f, hoveredScale = 1.025f),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .width(7.dp)
                        .height(26.dp)
                        .clip(CircleShape)
                        .background(accent),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = PixelTypography.cardTitle().copy(fontSize = 13.sp, lineHeight = 16.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier =
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PulseIcons.ArrowForwardIos,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(10.dp),
                )
            }
        }
    }
}

@Composable
fun ItemVideoChart(
    onClick: () -> Unit,
    data: ItemVideo,
    position: Int,
) {
    Box(
        Modifier
            .wrapContentSize()
            .focusable(true)
            .clip(RoundedCornerShape(10.dp))
            .pixelClickable(pressedScale = 0.94f, hoveredScale = 1.025f) {
                onClick()
            },
    ) {
        Column(
            modifier =
                Modifier
                    .padding(10.dp),
        ) {
            val thumb = data.thumbnails.lastOrNull()?.url
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(thumb)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(thumb)
                        .crossfade(false)
                        .build(),
                placeholder = rememberHolderPainter(isVideo = true),
                error = rememberHolderPainter(isVideo = true),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(280.dp)
                        .height(160.dp)
                        .clip(
                            RoundedCornerShape(10),
                        ),
            )
            Row {
                Text(
                    text = position.toString(),
                    style = typo().titleLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier =
                        Modifier
                            .width(40.dp)
                            .wrapContentHeight(align = Alignment.CenterVertically)
                            .align(Alignment.CenterVertically),
                )
                Column(Modifier.padding(start = 10.dp)) {
                    Text(
                        text = data.title,
                        style = typo().titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier =
                            Modifier
                                .width(210.dp)
                                .wrapContentHeight(align = Alignment.CenterVertically)
                                .padding(top = 10.dp),
                    )
                    Text(
                        text =
                            listOfNotNull(
                                data.artists
                                    .toListName()
                                    .connectArtists()
                                    .takeIf { it.isNotBlank() },
                                data.views.takeIf { it.isNotBlank() },
                            ).joinToString(" • "),
                        style = typo().bodyMedium,
                        minLines = 1,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier
                                .width(210.dp)
                                .wrapContentHeight(align = Alignment.CenterVertically)
                                .padding(vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ItemArtistChart(
    onClick: () -> Unit,
    data: ItemArtist,
    widthDp: Dp,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)),
        modifier =
            Modifier
                .width((widthDp - 8.dp).coerceAtLeast(220.dp))
                .padding(vertical = 3.dp, horizontal = 4.dp)
                .focusable(true)
                .clip(RoundedCornerShape(16.dp))
                .pixelClickable(pressedScale = 0.96f, hoveredScale = 1.015f) {
                    onClick()
                },
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val rankInt = data.rank.toIntOrNull()
            if (rankInt != null) {
                PixelRankPill(
                    rank = rankInt,
                    modifier = Modifier.padding(end = 12.dp),
                )
            } else {
                Text(
                    text = data.rank,
                    style = PixelTypography.cardTitle(MaterialTheme.colorScheme.primary),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.padding(end = 12.dp),
                )
            }
            val thumb = data.thumbnails.lastOrNull()?.url
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(thumb)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(thumb)
                        .crossfade(false)
                        .build(),
                placeholder = rememberHolderPainter(),
                error = rememberHolderPainter(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .align(Alignment.CenterVertically)
                        .size(54.dp)
                        .clip(CircleShape)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            CircleShape,
                        ),
            )
            Column(
                Modifier
                    .padding(start = 12.dp)
                    .weight(1f)
                    .align(Alignment.CenterVertically),
            ) {
                Text(
                    text = data.title,
                    style = PixelTypography.cardTitle(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        if (data.subscribers.contains(
                                stringResource(Res.string.subscribers).replace("%1\$s ", ""),
                            )
                        ) {
                            data.subscribers
                        } else {
                            stringResource(
                                Res.string.subscribers,
                                data.subscribers,
                            )
                        },
                    style = PixelTypography.cardSubtitle(),
                    minLines = 1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun ItemTrackChart(
    onClick: () -> Unit,
    data: Track,
    position: Int?,
    widthDp: Dp,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)),
        modifier =
            Modifier
                .width((widthDp - 8.dp).coerceAtLeast(220.dp))
                .padding(vertical = 3.dp, horizontal = 4.dp)
                .focusable(true)
                .clip(RoundedCornerShape(16.dp))
                .pixelClickable(pressedScale = 0.96f, hoveredScale = 1.015f) {
                    onClick()
                },
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (position != null) {
                PixelRankPill(
                    rank = position,
                    modifier = Modifier.padding(end = 10.dp),
                )
            }
            val thumb = data.thumbnails?.lastOrNull()?.url
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(thumb)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(thumb)
                        .crossfade(false)
                        .build(),
                placeholder = rememberHolderPainter(),
                error = rememberHolderPainter(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .align(Alignment.CenterVertically)
                        .size(48.dp)
                        .clip(
                            RoundedCornerShape(12.dp),
                        ).border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                            RoundedCornerShape(12.dp),
                        ),
            )
            Column(
                Modifier
                    .padding(start = 12.dp)
                    .weight(1f)
                    .align(Alignment.CenterVertically),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = data.title,
                    style = PixelTypography.cardTitle(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(align = Alignment.CenterVertically)
                            .padding(bottom = 2.dp),
                )

                Text(
                    text = data.artists.toListName().connectArtists(),
                    style = PixelTypography.cardSubtitle(),
                    minLines = 1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(align = Alignment.CenterVertically),
                )
            }
        }
    }
}

@Composable
fun MoodAndGenresContentItem(
    data: Any?,
    navController: NavController,
    homeViewModel: HomeViewModel = koinViewModel(),
) {
    val header =
        when (data) {
            is ItemsPlaylist -> data.header
            is Item -> data.header
            else -> ""
        }
    PixelExpressiveSurfaceCard(
        modifier = Modifier.padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 10.dp),
    ) {
        if (header.isNotBlank()) {
            PixelSectionHeader(
                title = header,
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 6.dp),
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 6.dp),
        ) {
            val itemList =
                when (data) {
                    is ItemsPlaylist -> (data).contents
                    is Item -> (data).contents
                    else -> listOf()
                }
            itemsIndexed(
                items = itemList,
                key = { idx, item -> "mi_${idx}_${item.hashCode()}" },
                contentType = { _, _ -> "mood_item" },
            ) { _, item ->
                HomeItemContentPlaylist(onClick = {
                    // The "Songs" shelf mixes tracks into a list that is otherwise all playlists,
                    // so route by videoId: a track starts its radio, everything else opens a page.
                    val moodSong = item as? com.manikandan.domain.data.model.mood.moodmoments.Content
                    val songVideoId = moodSong?.videoId
                    if (moodSong != null && songVideoId != null) {
                        val track =
                            Track(
                                album = null,
                                artists = listOf(Artist(id = null, name = moodSong.subtitle)),
                                duration = null,
                                durationSeconds = null,
                                isAvailable = true,
                                isExplicit = false,
                                likeStatus = null,
                                thumbnails = moodSong.thumbnails,
                                title = moodSong.title,
                                videoId = songVideoId,
                                videoType = null,
                                category = null,
                                feedbackTokens = null,
                                resultType = null,
                            )
                        homeViewModel.setQueueData(
                            QueueData.Data(
                                listTracks = arrayListOf(track),
                                firstPlayedTrack = track,
                                playlistId = "RDAMVM$songVideoId",
                                playlistName = "\"${moodSong.title}\" Radio",
                                playlistType = PlaylistType.RADIO,
                                continuation = null,
                            ),
                        )
                        homeViewModel.loadMediaItem(track, type = Config.SONG_CLICK)
                    } else {
                        navController.navigate(
                            PlaylistDestination(
                                playlistId =
                                    if (item is com.manikandan.domain.data.model.mood.genre.Content) {
                                        item.playlistBrowseId
                                    } else {
                                        (item as com.manikandan.domain.data.model.mood.moodmoments.Content).playlistBrowseId
                                    },
                            ),
                        )
                    }
                }, data = item)
            }
        }
    }
}