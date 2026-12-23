package com.pulse.music.ui.component

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.manikandan.domain.data.entities.AlbumEntity
import com.manikandan.domain.data.entities.LocalPlaylistEntity
import com.manikandan.domain.data.entities.PlaylistEntity
import com.manikandan.domain.data.entities.PodcastsEntity
import com.manikandan.domain.data.model.searchResult.playlists.PlaylistsResult
import com.manikandan.domain.data.type.ChartItem
import com.manikandan.domain.data.type.MonthlyRecapItem
import com.manikandan.domain.data.type.PlaylistType
import com.manikandan.domain.utils.LocalResource
import com.manikandan.logger.Logger
import com.pulse.music.extension.angledGradientBackground
import com.pulse.music.extension.isScrollingUp
import com.pulse.music.ui.icon.Add
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.navigation.destination.list.AlbumDestination
import com.pulse.music.ui.navigation.destination.list.LocalPlaylistDestination
import com.pulse.music.ui.navigation.destination.list.PlaylistDestination
import com.pulse.music.ui.navigation.destination.list.PodcastDestination
import com.pulse.music.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.pulse.music.ui.screen.library.LibraryDynamicPlaylistType
import com.pulse.music.ui.theme.seed
import com.pulse.music.ui.theme.typo
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.create

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal inline fun <reified T> GridLibraryPlaylist(
    navController: NavController,
    contentPadding: PaddingValues,
    data: LocalResource<List<T>>,
    emptyText: StringResource,
    // Hoisted so a caller can read the scroll position itself — Mix for you derives its
    // top-bar frost from `index == 0 && offset == 0`, which the coarse onScrolling below
    // cannot say.
    state: LazyGridState = rememberLazyGridState(),
    noinline onScrolling: (onTop: Boolean) -> Unit = { _ -> },
    // A full-width block above the tiles, as a real grid item spanning every column — the same
    // mechanism the create tile and the chart button below already use. A caller drawing it in a
    // Box over the grid instead has to reserve its height in contentPadding and translate it by
    // the scroll offset by hand, which is what left a screen-tall hole above the Wrapped tab.
    noinline header: (@Composable () -> Unit)? = null,
    noinline createNewPlaylist: (() -> Unit)? = null,
    noinline onReload: () -> Unit,
) {
    Logger.w("GridLibraryPlaylist", "Generic Type: ${T::class.simpleName}")
    val isScrollingUp by state.isScrollingUp()

    LaunchedEffect(state) {
        snapshotFlow { state.firstVisibleItemIndex }
            .collect {
                if (it <= 1) {
                    onScrolling.invoke(true)
                } else {
                    onScrolling.invoke(isScrollingUp)
                }
            }
    }
    val pullToRefreshState = rememberPullToRefreshState()
    PullToRefreshBox(
        modifier = Modifier.fillMaxSize(),
        state = pullToRefreshState,
        onRefresh = onReload,
        isRefreshing = data is LocalResource.Loading,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullToRefreshState,
                isRefreshing = data is LocalResource.Loading,
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(
                            top = contentPadding.calculateTopPadding(),
                        ),
                containerColor = PullToRefreshDefaults.indicatorContainerColor,
                color = PullToRefreshDefaults.indicatorColor,
                maxDistance = PullToRefreshDefaults.PositionalThreshold,
            )
        },
    ) {
        Crossfade(targetState = data) { data ->
            val list = (data as? LocalResource.Success)?.data ?: emptyList()
            // A header counts as content: a tab whose list is empty but whose header is the
            // point of the tab must not fall through to the empty text and hide it.
            if ((data is LocalResource.Success && list.isNotEmpty()) || createNewPlaylist != null || header != null) {
                LazyVerticalGrid(
                    columns = GridCells.FixedSize(size = 132.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    contentPadding = contentPadding,
                    state = state,
                    modifier = Modifier.pixelVerticalOverscroll(),
                ) {
                    if (header != null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            header()
                        }
                    }
                    if (createNewPlaylist != null) {
                        item {
                            Box(
                                modifier =
                                    Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .pixelClickable(pressedScale = 0.94f, hoveredScale = 1.025f) {
                                            createNewPlaylist()
                                        },
                            ) {
                                Column(
                                    modifier =
                                        Modifier
                                            .padding(10.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .size(132.dp)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .angledGradientBackground(
                                                colors =
                                                    listOf(
                                                        seed,
                                                        Color.White.copy(alpha = 0.8f),
                                                    ),
                                                degrees = 45f,
                                            ),
                                        Alignment.Center,
                                    ) {
                                        Icon(
                                            modifier = Modifier.size(84.dp),
                                            imageVector = PulseIcons.Add,
                                            tint = Color.White,
                                            contentDescription = null,
                                        )
                                    }
                                    Text(
                                        text = stringResource(Res.string.create),
                                        style = typo().titleSmall,
                                        // Sits on the page background, not on the tile, so it has
                                        // to follow the theme — hard-coded white vanished in light
                                        // theme while every other tile label stayed readable.
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        modifier =
                                            Modifier
                                                .width(132.dp)
                                                .wrapContentHeight(align = Alignment.CenterVertically)
                                                .padding(top = 8.dp)
                                                .basicMarquee(
                                                    iterations = Int.MAX_VALUE,
                                                    animationMode = MarqueeAnimationMode.Immediately,
                                                ).focusable(),
                                    )
                                }
                            }
                        }
                    }
                    itemsIndexed(
                        items = list,
                        key = { idx, item ->
                            val base = when (item) {
                                is ChartItem -> "chart_${item.ytPlaylistId}"
                                is LocalPlaylistEntity -> "local_${item.id}"
                                is PlaylistsResult -> "yt_${item.browseId}"
                                is AlbumEntity -> "album_${item.browseId}"
                                is PlaylistEntity -> "playlist_${item.id}"
                                else -> item.hashCode().toString()
                            }
                            "${idx}_$base"
                        },
                    ) { idx, item ->
                        if (item !is PlaylistType) {
                            return@itemsIndexed
                        }
                        val gridKey = "${idx}_" + when (item) {
                            is ChartItem -> "chart_${item.ytPlaylistId}"
                            is LocalPlaylistEntity -> "local_${item.id}"
                            is PlaylistsResult -> "yt_${item.browseId}"
                            is AlbumEntity -> "album_${item.browseId}"
                            is PlaylistEntity -> "playlist_${item.id}"
                            else -> item.hashCode().toString()
                        }
                        Box(
                            modifier = Modifier
                                .animateItem()
                                .pixelGridScrollScale(state, key = gridKey, minScale = 0.94f, minAlpha = 0.88f),
                        ) {
                            HomeItemContentPlaylist(
                            onClick = {
                                when (item) {
                                    is ChartItem -> {
                                        navController.navigate(
                                            PlaylistDestination(
                                                playlistId = item.ytPlaylistId,
                                                isYourYouTubePlaylist = false,
                                            ),
                                        )
                                    }

                                    is LocalPlaylistEntity -> {
                                        if (item.youtubePlaylistId?.startsWith("spotify:") == true && item.tracks.isNullOrEmpty()) {
                                            navController.navigate(
                                                PlaylistDestination(
                                                    item.youtubePlaylistId!!,
                                                    isYourYouTubePlaylist = false,
                                                ),
                                            )
                                        } else {
                                            navController.navigate(
                                                LocalPlaylistDestination(
                                                    item.id,
                                                ),
                                            )
                                        }
                                    }

                                    is PlaylistsResult -> {
                                        navController.navigate(
                                            PlaylistDestination(
                                                item.browseId,
                                                isYourYouTubePlaylist = !item.browseId.startsWith("spotify:"),
                                            ),
                                        )
                                    }

                                    is AlbumEntity -> {
                                        navController.navigate(
                                            AlbumDestination(
                                                item.browseId,
                                            ),
                                        )
                                    }

                                    is PlaylistEntity -> {
                                        navController.navigate(
                                            PlaylistDestination(
                                                item.id,
                                            ),
                                        )
                                    }

                                    is PodcastsEntity -> {
                                        navController.navigate(
                                            PodcastDestination(
                                                podcastId = item.podcastId,
                                            ),
                                        )
                                    }

                                    // The recap is not a stored playlist — it is a query over
                                    // `playback_event` — so it opens the dynamic playlist screen,
                                    // which rebuilds it from the year and month carried here.
                                    is MonthlyRecapItem -> {
                                        navController.navigate(
                                            LibraryDynamicPlaylistDestination(
                                                type =
                                                    LibraryDynamicPlaylistType
                                                        .MonthlyRecap(
                                                            year = item.year,
                                                            month = item.month,
                                                        ).toStringParams(),
                                            ),
                                        )
                                    }
                                }
                            },
                            data = item,
                            thumbSize = 132.dp,
                        )
                        }
                    }



                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EndOfPage()
                    }
                }
            } else if (data is LocalResource.Loading) {
                CenterLoadingBox(
                    Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(emptyText),
                        style = typo().bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}