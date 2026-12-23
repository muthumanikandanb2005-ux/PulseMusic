@file:OptIn(ExperimentalMaterial3Api::class)

package com.pulse.music.ui.screen.player

import androidx.compose.animation.Animatable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.kmpalette.rememberPaletteState
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.mediaservice.handler.MediaPlayerHandler
import com.manikandan.logger.Logger
import com.pulse.music.Platform
import com.pulse.music.extension.GradientAngle
import com.pulse.music.extension.GradientOffset
import com.pulse.music.extension.KeepScreenOn
import com.pulse.music.extension.formatDuration
import com.pulse.music.extension.getColorFromPalette
import com.pulse.music.extension.getAmbientGlowColor
import com.pulse.music.extension.getAmbientSecondaryColor
import com.pulse.music.ui.component.rememberNowPlayingGlowTint
import androidx.compose.ui.graphics.isSpecified
import com.pulse.music.extension.getScreenSizeInfo
import com.pulse.music.extension.hsvToColor
import com.pulse.music.extension.rememberIsInPipMode
import com.pulse.music.getPlatform
import com.pulse.music.ui.component.AddToPlaylistModalBottomSheet
import com.pulse.music.ui.component.FullscreenLyricsContent
import com.pulse.music.ui.component.FullscreenLyricsSheet
import com.pulse.music.ui.component.InfoPlayerBottomSheet
import com.pulse.music.ui.component.NowPlayingBottomSheet
import com.pulse.music.ui.component.QueueBottomSheet
import com.pulse.music.ui.component.VoteLyricsDialog
import com.pulse.music.ui.component.share.ShareMusicCardSheet
import com.pulse.music.ui.icon.KeyboardArrowDown
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.navigation.destination.list.ArtistDestination
import com.pulse.music.ui.navigation.destination.player.FullscreenDestination
import com.pulse.music.ui.screen.player.content.NowPlayingContentActions
import com.pulse.music.ui.screen.player.content.NowPlayingContentAppleMusic
import com.pulse.music.ui.screen.player.content.NowPlayingContentBitChord
import com.pulse.music.ui.screen.player.content.NowPlayingContentM3Expressive
import com.pulse.music.ui.screen.player.content.NowPlayingContentVibrantExpressive
import com.pulse.music.ui.screen.player.content.NowPlayingContentSpotify
import com.pulse.music.ui.screen.player.content.NowPlayingContentState
import com.pulse.music.ui.screen.player.content.PlayerBackdropColor
import com.pulse.music.ui.screen.player.content.toAudioCodecLabel
import com.pulse.music.viewModel.LyricsProvider
import com.pulse.music.viewModel.NowPlayingBottomSheetUIEvent
import com.pulse.music.viewModel.NowPlayingBottomSheetViewModel
import com.pulse.music.viewModel.SharedViewModel
import com.pulse.music.viewModel.UIEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private const val TAG = "NowPlayingScreen"

// Desktop's fullscreen lyrics page: in a little slower than out, so opening reads as arriving and
// closing gets out of the way.
private const val FULLSCREEN_LYRICS_ENTER_MS = 300
private const val FULLSCREEN_LYRICS_EXIT_MS = 220

@OptIn(ExperimentalFoundationApi::class)
@ExperimentalMaterial3Api
@Composable
fun NowPlayingScreen(
    sharedViewModel: SharedViewModel = koinInject(),
    navController: NavController,
    onDismiss: () -> Unit = {},
) {
    val coroutineScope = rememberCoroutineScope()
    val screenInfo = getScreenSizeInfo()
    val isLandscape = screenInfo.wDP > screenInfo.hDP
    var lastLandscapeState by remember { mutableStateOf(isLandscape) }
    var isOrientationChanging by remember { mutableStateOf(false) }

    LaunchedEffect(isLandscape) {
        if (isLandscape != lastLandscapeState) {
            lastLandscapeState = isLandscape
            isOrientationChanging = true
            delay(800)
            isOrientationChanging = false
        }
    }

    val sheetState =
        rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { true },
        )

    val hideSheet: () -> Unit = {
        coroutineScope.launch {
            runCatching { sheetState.hide() }
            onDismiss()
        }
    }

    ModalBottomSheet(
        modifier =
            Modifier
                .fillMaxHeight(),
        onDismissRequest = {
            if (!isOrientationChanging) {
                onDismiss()
            }
        },
        containerColor = Color.Black,
        dragHandle = {},
        scrimColor = Color.Black.copy(alpha = .5f),
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RectangleShape,
    ) {
        NowPlayingScreenContent(
            sharedViewModel = sharedViewModel,
            navController = navController,
            isExpanded = sheetState.currentValue == SheetValue.Expanded,
            dismissIcon = PulseIcons.KeyboardArrowDown,
            onDismiss = {
                hideSheet()
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreenContent(
    sharedViewModel: SharedViewModel = koinInject(),
    mediaPlayerHandler: MediaPlayerHandler = koinInject(),
    navController: NavController,
    isExpanded: Boolean,
    dismissIcon: ImageVector,
    onDismiss: () -> Unit = {},
) {
    val coroutineScope = rememberCoroutineScope()

    // ViewModel State
    val controllerState by sharedViewModel.controllerState.collectAsStateWithLifecycle()
    val screenDataState by sharedViewModel.nowPlayingScreenData.collectAsStateWithLifecycle()
    val timelineInitial = remember { sharedViewModel.timeline.value }
    val isCrossfading by remember {
        sharedViewModel.timeline.map { it.isCrossfading }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = timelineInitial.isCrossfading)
    val timelineState = remember(timelineInitial, isCrossfading) {
        timelineInitial.copy(isCrossfading = isCrossfading)
    }
    // Audio-delay correction, read here and applied ONLY to the lyric line below. The seek bar and
    // the elapsed-time readout keep the raw position: they report where the player is, while a
    // lyric reports what the ear is hearing, and those two are what the offset separates.
    val lyricsOffsetMs by sharedViewModel.getLyricsOffsetMs().collectAsStateWithLifecycle(0)
    val likeStatus by sharedViewModel.likeStatus.collectAsStateWithLifecycle()
    val castState by sharedViewModel.castState.collectAsStateWithLifecycle()
    // Apple Music style's progress-bar codec badge — see NowPlayingContentState.toAudioCodecLabel.
    val formatState by sharedViewModel.format.collectAsStateWithLifecycle(initialValue = null)

    val shouldShowVideo by sharedViewModel.getVideo.collectAsStateWithLifecycle()
    val translatedVoteState by sharedViewModel.translatedVoteState.collectAsStateWithLifecycle()
    val lyricsVoteState by sharedViewModel.lyricsVoteState.collectAsStateWithLifecycle()
    val isUserLoggedIn by sharedViewModel
        .isUserLoggedInFlow()
        .collectAsStateWithLifecycle(initialValue = false)

    // Which Now Playing style renders the content layer (Settings → Now Playing style).
    val nowPlayingStyle by sharedViewModel
        .getNowPlayingStyle()
        .collectAsStateWithLifecycle(initialValue = DataStoreManager.NOW_PLAYING_STYLE_BITCHORD)
    val ambientModeSetting by sharedViewModel
        .getAmbientMode()
        .collectAsStateWithLifecycle(initialValue = DataStoreManager.TRUE)
    val hideVolumeBarSetting by sharedViewModel
        .getHideVolumeBar()
        .collectAsStateWithLifecycle(initialValue = DataStoreManager.FALSE)
    val hideSongStatusSetting by sharedViewModel
        .getHideSongStatus()
        .collectAsStateWithLifecycle(initialValue = DataStoreManager.FALSE)
    val playNextOnSwipeSetting by sharedViewModel
        .getPlayNextOnSwipe()
        .collectAsStateWithLifecycle(initialValue = "true")
    val legacyMeshSetting by sharedViewModel
        .getLegacyMesh()
        .collectAsStateWithLifecycle(initialValue = DataStoreManager.FALSE)
    val highPerformanceSetting by sharedViewModel
        .getHighPerformanceMode()
        .collectAsStateWithLifecycle(initialValue = "true")

    // Artwork Pager state — Spotify-style horizontal swipe between queue tracks.
    // The pager wraps the Canvas + Thumbnail layers. Controller layout below stays fixed.
    val nowPlayingState by sharedViewModel.nowPlayingState.collectAsStateWithLifecycle()
    val queueDataState by sharedViewModel.getQueueDataState().collectAsStateWithLifecycle()
    val artworkQueue by remember {
        derivedStateOf { queueDataState?.data?.listTracks ?: emptyList() }
    }
    // ⚠️ Use track.videoId (already prefix-stripped at MediaServiceHandlerImpl.kt:386).
    // Do NOT use mediaItem.mediaId — it carries the "Video" prefix for video items.
    val nowPlayingVideoId: String? =
        nowPlayingState?.track?.videoId
            ?: nowPlayingState?.songEntity?.videoId
            ?: nowPlayingState?.mediaItem?.mediaId?.removePrefix(com.manikandan.common.MERGING_DATA_TYPE.VIDEO)?.takeIf { it.isNotEmpty() }
    // currentOrderIndex() is a plain getter over the player, NOT Compose state, so it is read
    // inside this remember block — whose keys (the queue, and the track now playing) are exactly
    // the two things that can move the player's position. nowPlayingState is published FROM the
    // player's own transition callback, so by the time nowPlayingVideoId changes here the player
    // index has already moved; reading it any earlier would sample the outgoing track.
    val currentOrderIndex by remember(artworkQueue, nowPlayingVideoId) {
        derivedStateOf {
            deriveOrderIndex(
                queue = artworkQueue,
                nowPlayingVideoId = nowPlayingVideoId,
                playerOrderIndex = mediaPlayerHandler.currentOrderIndex(),
            )
        }
    }
    // Single PagerState — the unified ArtworkPager renders BOTH the fullscreen canvas
    // background and the centered square thumbnail in each page, so we don't need two
    // pagers + state mirroring.
    val artworkPagerState =
        rememberPagerState(
            initialPage = currentOrderIndex.coerceAtLeast(0),
            pageCount = { artworkQueue.size.coerceAtLeast(1) },
        )
    var isAnimatingFromPlayer by remember { mutableStateOf(false) }
    // Detect physical user touches/drags via the pager's interactionSource.
    // Programmatic animateScrollToPage NEVER emits a DragInteraction, ensuring
    // background song completion never tricks the UI into a re-entrant seek loop.
    val isUserDragging by artworkPagerState.interactionSource.collectIsDraggedAsState()
    var pendingUserSwipe by remember { mutableStateOf(false) }

    LaunchedEffect(isUserDragging) {
        if (isUserDragging) {
            pendingUserSwipe = true
        }
    }

    // ① Player → Pager: animate to new track when player advances.
    //
    // Keyed on the track ALONE. It used to be keyed on the queue SIZE as well, and a changing key
    // cancels the running effect — including the animateScrollToPage in flight. A cancelled scroll
    // simply stops where it is; nothing snaps it to a page afterwards, because snapping belongs to
    // the gesture path, not to a programmatic scroll. Turning on the radio appends to the queue
    // repeatedly, so the size changed again and again and cut the animation short each time,
    // leaving the pager parked between two pages. The size is still read below — just as a value,
    // not as a trigger; ③ handles the case where the queue shrinks under the current page.
    LaunchedEffect(currentOrderIndex) {
        val target = currentOrderIndex
        if (!isUserDragging &&
            artworkQueue.isNotEmpty() &&
            target in 0 until artworkQueue.size &&
            target != artworkPagerState.currentPage
        ) {
            isAnimatingFromPlayer = true
            try {
                artworkPagerState.animateScrollToPage(target)
            } finally {
                isAnimatingFromPlayer = false
            }
        }
    }

    // ② Pager → Player: seek when user settles on a different page.
    // Adjacent (±1) → Next/Previous (preserves crossfade flow on Android).
    // Far skip → playMediaItemInMediaSource (handles unshuffling internally).
    //
    // Keyed on artworkPagerState ALONE — deliberately NOT on currentOrderIndex/queue size, which
    // are read through rememberUpdatedState instead. This effect exists to catch a user SWIPE, and
    // the only thing that moves settledPage is the pager. Re-keying it on the track built a NEW
    // snapshotFlow on every track change, and a new flow's FIRST emission is whatever settledPage
    // happens to hold — distinctUntilChanged has no previous value to suppress it against — so a
    // STALE page was dispatched as though the user had just swiped to it.
    //
    // That is what broke the Apple Music queue: its pager lives inside MAIN, so while QUEUE is on
    // screen the pager is not composed at all and settledPage still points at the previous track.
    // Tapping a row seeked correctly, the track changed, this effect was rebuilt, and it
    // immediately read the stale page — computeSeekAction(previous, current) == Previous — which
    // sent the player straight back to the song that had just been playing.
    // AppleMusicQueueView already uses rememberUpdatedState for exactly this hazard (its offset).
    val latestOrderIndex by rememberUpdatedState(currentOrderIndex)
    val latestQueueSize by rememberUpdatedState(artworkQueue.size)
    LaunchedEffect(artworkPagerState) {
        snapshotFlow { artworkPagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                if (isAnimatingFromPlayer) return@collect
                // The seek is a response to a SWIPE, so there must have been one. This is what
                // stops the Apple Music queue from being overruled: tapping a row seeks correctly,
                // the track changes, and then this effect would otherwise notice the pager sitting
                // on the old page and "correct" it right back.
                if (!pendingUserSwipe) return@collect
                pendingUserSwipe = false
                if (playNextOnSwipeSetting == "false") return@collect
                val queueSize = latestQueueSize
                val orderIndex = latestOrderIndex
                if (queueSize == 0) return@collect
                if (settled !in 0 until queueSize) return@collect
                if (settled == orderIndex) return@collect

                runCatching {
                    when (val action = computeSeekAction(settled, orderIndex)) {
                        ArtworkSeekAction.Next -> {
                            sharedViewModel.onUIEvent(UIEvent.Next)
                        }
                        // Use SkipToPrevious so a swipe always goes to the previous track —
                        // UIEvent.Previous would seek to 0 of the current track once the
                        // playhead has passed the 3-second mark.
                        ArtworkSeekAction.Previous -> {
                            sharedViewModel.onUIEvent(UIEvent.SkipToPrevious)
                        }
                        is ArtworkSeekAction.Skip -> {
                            mediaPlayerHandler.playMediaItemInMediaSource(action.index)
                        }
                        ArtworkSeekAction.NoOp -> {
                            Unit
                        }
                    }
                }.onFailure { error ->
                    Logger.w(TAG, "ArtworkPager seek failed: ${error.message}")
                }
            }
    }

    // ③ Queue mutation guard — when queue shrinks below currentPage, scroll to last index
    // to avoid IndexOutOfBoundsException during recomposition.
    LaunchedEffect(artworkQueue.size) {
        if (artworkQueue.isNotEmpty() && artworkPagerState.currentPage >= artworkQueue.size) {
            runCatching { artworkPagerState.scrollToPage(artworkQueue.lastIndex) }
        }
    }

    // State
    val isInPipMode = rememberIsInPipMode()

    val mainScrollState = rememberScrollState()

    var showHideMiddleLayout by rememberSaveable {
        mutableStateOf(true)
    }

    var showSheet by rememberSaveable {
        mutableStateOf(false)
    }

    var showFullscreenLyrics by rememberSaveable {
        mutableStateOf(false)
    }

    var showQueueBottomSheet by rememberSaveable {
        mutableStateOf(false)
    }

    var showInfoBottomSheet by rememberSaveable {
        mutableStateOf(false)
    }

    var showVoteDialog by rememberSaveable {
        mutableStateOf(false)
    }

    // NEW: Add to Playlist state
    var showAddToPlaylistDirectly by rememberSaveable {
        mutableStateOf(false)
    }

    // Spotify-style Music Card & Snapchat Share Sheet
    var showShareMusicCardSheet by rememberSaveable {
        mutableStateOf(false)
    }

    var shouldShowToolbar by remember {
        mutableStateOf(false)
    }

    // Palette state
    val paletteState = rememberPaletteState()

    val startColor =
        remember {
            Animatable(Color.Black)
        }
    val endColor =
        remember {
            Animatable(Color.Black)
        }
    val gradientOffset by remember {
        mutableStateOf(GradientOffset(GradientAngle.CW135))
    }

    var spotShadowColor by remember {
        mutableStateOf(Color.White)
    }
    val fallbackGlowTint = rememberNowPlayingGlowTint(screenDataState.thumbnailURL)
    var ambientGlowColor by remember {
        mutableStateOf(Color.Unspecified)
    }
    var ambientSecondaryColor by remember {
        mutableStateOf(Color.Unspecified)
    }

    LaunchedEffect(fallbackGlowTint) {
        if (fallbackGlowTint != null && fallbackGlowTint.isSpecified && fallbackGlowTint != Color.Transparent) {
            ambientGlowColor = fallbackGlowTint
            ambientSecondaryColor = fallbackGlowTint
            spotShadowColor = fallbackGlowTint
            // Immediately sync playing screen color from album image without delay or random colors!
            if (startColor.value == Color.Black) {
                startColor.snapTo(fallbackGlowTint)
            } else {
                startColor.animateTo(fallbackGlowTint, animationSpec = tween(120))
            }
        }
    }

    LaunchedEffect(screenDataState) {
        Logger.d(TAG, "ScreenDataState: $screenDataState")
        showHideMiddleLayout = screenDataState.canvasData == null
    }

    // Palette generation lives in its own NEVER-restarting effect. Keyed on screenDataState it
    // was cancelled mid-generate every time ANOTHER field of the data class arrived (canvasData,
    // lyrics, songInfo), and kmpalette parks on Loading when generate() is cancelled — palette
    // stays null, startColor stays black, and the M3E style falls back to the app seed (the
    // "canvas songs are always cyan" bug). Canvas songs hit this deterministically because the
    // canvas fetch always lands after the artwork bitmap.
    LaunchedEffect(Unit) {
        snapshotFlow { screenDataState.bitmap }
            .filterNotNull()
            .distinctUntilChanged()
            .collectLatest {
                paletteState.generate(it)
            }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { paletteState.palette }
            .distinctUntilChanged()
            .collectLatest { pal ->
                val color = pal.getColorFromPalette().takeIf { it != Color.Black }
                    ?: pal.getAmbientGlowColor().takeIf { it.isSpecified && it != Color.Transparent }
                    ?: fallbackGlowTint
                    ?: Color(0xFFC05800)

                val vibrant = pal.getAmbientGlowColor().takeIf { it.isSpecified && it != Color.Transparent }
                    ?: color
                val secondary = pal.getAmbientSecondaryColor().takeIf { it.isSpecified && it != Color.Transparent }
                    ?: fallbackGlowTint
                    ?: color

                spotShadowColor = vibrant
                ambientGlowColor = vibrant
                ambientSecondaryColor = secondary

                // Fast transition (150ms) to the exact album image color
                startColor.animateTo(color, animationSpec = tween(150))
                endColor.animateTo(PlayerBackdropColor, animationSpec = tween(150))
            }
    }

    LaunchedEffect(spotShadowColor) {
        Logger.d(TAG, "spotShadowColor: $spotShadowColor")
    }

    val pendingSliderPercent = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val initialSliderPercent = remember(timelineInitial) {
        if (timelineInitial.total > 0L) {
            (timelineInitial.current.toFloat() * 100f / timelineInitial.total.toFloat()).coerceIn(0f, 100f)
        } else {
            0f
        }
    }

    // Crossfade: warm caramelized gradient cycling ONLY when transitioning between tracks.
    val sliderTrackColor by if (isCrossfading) {
        val infiniteTransition = rememberInfiniteTransition(label = "crossfadeRainbow")
        val rainbowHue by infiniteTransition.animateFloat(
            initialValue = 22f,
            targetValue = 48f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(900, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "rainbowHue",
        )
        animateColorAsState(
            targetValue = hsvToColor(rainbowHue, 0.9f, 0.85f),
            animationSpec = tween(250),
            label = "sliderCrossfadeColor",
        )
    } else {
        remember { mutableStateOf(Color(0xFFFDFBD4)) }
    }

    // Show ControlLayout Or Show Artist Badge
    var showHideControlLayout by rememberSaveable {
        mutableStateOf(true)
    }
    val controlLayoutAlpha: Float by animateFloatAsState(
        targetValue = if (showHideControlLayout) 1f else 0f,
        animationSpec =
            tween(
                durationMillis = 500,
                easing = LinearEasing,
            ),
        label = "ControlLayoutAlpha",
    )

    var showHideJob by remember {
        mutableStateOf(true)
    }

    LaunchedEffect(key1 = showHideJob) {
        if (!showHideJob) {
            delay(5000)
            if (mainScrollState.value == 0) showHideControlLayout = false
            showHideJob = true
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow {
            screenDataState
        }.distinctUntilChangedBy {
            it.canvasData?.url
        }.collectLatest {
            if (it.canvasData != null && mainScrollState.value == 0) {
                showHideJob = false
            } else {
                showHideJob = true
                showHideControlLayout = true
            }
        }
    }

    LaunchedEffect(key1 = showHideControlLayout) {
        if (showHideControlLayout && screenDataState.canvasData != null && mainScrollState.value == 0) {
            showHideJob = false
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { mainScrollState.value }
            .distinctUntilChanged()
            .collect {
                if (it > 0 && !showHideControlLayout && screenDataState.canvasData != null) {
                    showHideJob = true
                    showHideControlLayout = true
                } else if (showHideControlLayout && it == 0 && screenDataState.canvasData != null) {
                    showHideJob = false
                }
            }
    }

    var currentLyricLineIndex by rememberSaveable {
        mutableIntStateOf(-1)
    }

    // Canvas subtitle sync — pre-parse line start timestamps once per track and collect
    // timeline positions continuously instead of restarting LaunchedEffect on every tick.
    val parsedLineStartMs = remember(screenDataState.lyricsData?.lyrics) {
        val lines = screenDataState.lyricsData?.lyrics?.lines
        if (lines.isNullOrEmpty()) null else LongArray(lines.size) { lines[it].startTimeMs.toLongOrNull() ?: 0L }
    }
    LaunchedEffect(screenDataState.lyricsData?.lyrics, parsedLineStartMs, lyricsOffsetMs) {
        val lyrics = screenDataState.lyricsData?.lyrics
        val startTimes = parsedLineStartMs
        if (lyrics == null || lyrics.syncType == "UNSYNCED" || lyrics.syncType == null || startTimes == null || startTimes.isEmpty()) {
            currentLyricLineIndex = -1
            return@LaunchedEffect
        }
        val firstStart = startTimes[0]
        val lastIdx = startTimes.lastIndex
        val lastStart = startTimes[lastIdx]
        sharedViewModel.timeline
            .map { it.current }
            .distinctUntilChanged()
            .collect { rawCurrentMs ->
                // What the ear is hearing right now (+55ms audio output + display pipeline compensation to match LyricsView).
                if (rawCurrentMs <= 0L) {
                    currentLyricLineIndex = -1
                    return@collect
                }
                val nowMs = rawCurrentMs + 55L - lyricsOffsetMs
                if (nowMs <= 0L || nowMs < firstStart) {
                    currentLyricLineIndex = -1
                } else {
                    var lo = 0
                    var hi = lastIdx
                    var ans = -1
                    while (lo <= hi) {
                        val mid = (lo + hi) ushr 1
                        if (startTimes[mid] <= nowMs) {
                            ans = mid
                            lo = mid + 1
                        } else {
                            hi = mid - 1
                        }
                    }
                    currentLyricLineIndex =
                        if (ans == lastIdx) {
                            if (nowMs <= lastStart + 60_000L) ans else -1
                        } else {
                            ans
                        }
                }
            }
    }

    if (screenDataState.lyricsData != null && controllerState.isPlaying) {
        KeepScreenOn()
    }
    val state =
        NowPlayingContentState(
            screenData = screenDataState,
            controllerState = controllerState,
            timelineState = timelineState,
            timelineFlow = sharedViewModel.timeline,
            likeStatus = likeStatus,
            castState = castState,
            shouldShowVideo = shouldShowVideo,
            isUserLoggedIn = isUserLoggedIn,
            artworkQueue = artworkQueue,
            currentOrderIndex = currentOrderIndex,
            artworkPagerState = artworkPagerState,
            startColor = startColor,
            endColor = endColor,
            spotShadowColor = spotShadowColor,
            gradientOffset = gradientOffset,
            sliderTrackColor = sliderTrackColor,
            sliderValue = initialSliderPercent,
            currentLyricLineIndex = currentLyricLineIndex,
            showControlLayout = showHideControlLayout,
            controlLayoutAlpha = controlLayoutAlpha,
            showHideMiddleLayout = showHideMiddleLayout,
            shouldShowToolbar = shouldShowToolbar,
            isInPipMode = isInPipMode,
            mainScrollState = mainScrollState,
            isExpanded = isExpanded,
            dismissIcon = dismissIcon,
            // codecs, NOT mimeType. StreamRepositoryImpl splits YouTube's
            // `audio/webm; codecs="opus"` with a regex and stores the two halves in SEPARATE
            // columns: mimeType keeps "audio/webm", codecs keeps "opus". Asking mimeType for the
            // codec therefore never matched anything and the badge never rendered, on any track.
            audioCodecLabel = formatState?.codecs.toAudioCodecLabel(formatState?.bitrate, formatState?.itag, formatState?.mimeType),
            ambientModeEnabled = ambientModeSetting != DataStoreManager.FALSE,
            ambientColor = if (ambientGlowColor.isSpecified) ambientGlowColor else spotShadowColor,
            ambientSecondaryColor = if (ambientSecondaryColor.isSpecified) ambientSecondaryColor else spotShadowColor,
            hideVolumeBar = hideVolumeBarSetting == "true",
            hideSongStatus = hideSongStatusSetting == "true",
            playNextOnSwipe = playNextOnSwipeSetting != "false",
            legacyMesh = legacyMeshSetting == "true",
            highPerformanceMode = !highPerformanceSetting.equals("false", ignoreCase = true),
        )
    val actions =
        NowPlayingContentActions(
            onUIEvent = { sharedViewModel.onUIEvent(it) },
            onSeekToQueueIndex = { index ->
                mediaPlayerHandler.playMediaItemInMediaSource(index)
            },
            onArtworkBitmap = { sharedViewModel.setBitmap(it) },
            onSliderChange = { newValue ->
                pendingSliderPercent.floatValue = newValue
            },
            onSliderChangeFinished = {
                sharedViewModel.onUIEvent(
                    UIEvent.UpdateProgress(pendingSliderPercent.floatValue),
                )
            },
            onToggleControls = {
                showHideJob = true
                showHideControlLayout = !showHideControlLayout
            },
            onNavigateToArtist = {
                val song = sharedViewModel.nowPlayingState.value?.songEntity
                (
                    song?.artistId?.firstOrNull()?.takeIf { it.isNotEmpty() }
                        ?: screenDataState.songInfoData?.authorId
                )?.let { channelId ->
                    onDismiss()
                    navController.navigate(
                        ArtistDestination(
                            channelId = channelId,
                        ),
                    )
                }
            },
            onAddToYouTubeLiked = { sharedViewModel.addToYouTubeLiked() },
            onShowMoreSheet = { showSheet = true },
            onShowQueue = { showQueueBottomSheet = true },
            onShowInfo = { showInfoBottomSheet = true },
            onShowAddToPlaylist = { showAddToPlaylistDirectly = true },
            onShowFullscreenLyrics = { showFullscreenLyrics = true },
            onShowVoteDialog = { showVoteDialog = true },
            onEnterFullscreenVideo = {
                onDismiss()
                navController.navigate(FullscreenDestination)
            },
            onDismiss = onDismiss,
            onToolbarVisibilityChange = { shouldShowToolbar = it },
            onMoveQueueItem = { from, to ->
                coroutineScope.launch {
                    mediaPlayerHandler.swap(from, to)
                }
            },
            onRemoveQueueItem = { index ->
                mediaPlayerHandler.removeMediaItem(index)
            },
            onShowSnapchatShare = { showShareMusicCardSheet = true },
        )

    // Below `state`/`actions`: the landscape lyrics layout renders the current style's own track row
    // and playback controls, so it takes the same contract the style content does.
    if (showFullscreenLyrics) {
        if (getPlatform() == Platform.Desktop) {
            // Desktop's Now Playing is a side panel, not a sheet, so the page opens as a Popup over
            // the whole window — the custom title bar included. A Popup that stops below the bar
            // leaves the bar outside it, and a focusable Popup dismisses on any press outside
            // itself, so a click on the bar used to close the page.
            val windowSize = LocalWindowInfo.current.containerSize
            val density = LocalDensity.current
            // DesktopApp makes the window transparent and clips its content to 12dp corners exactly
            // when it draws the custom title bar (both gated on !isVM). A Popup is a layer of its own
            // that clip never reaches, so the page rounds itself. getScreenSizeInfo() subtracts that
            // same bar, which makes the height difference the one signal commonMain can read.
            val windowIsRounded = windowSize.height > getScreenSizeInfo().hPX
            val popupPositionProvider =
                remember {
                    object : PopupPositionProvider {
                        override fun calculatePosition(
                            anchorBounds: IntRect,
                            windowSize: IntSize,
                            layoutDirection: LayoutDirection,
                            popupContentSize: IntSize,
                        ): IntOffset = IntOffset.Zero
                    }
                }
            // A Popup appears in a single frame, which reads as a flash over the whole window. The
            // page fades and scales in instead, and a close plays the reverse first: the flag only
            // drops once the exit has finished, or the Popup would leave mid-animation.
            val pageVisibility = remember { MutableTransitionState(false).apply { targetState = true } }
            val closePage = { pageVisibility.targetState = false }
            LaunchedEffect(pageVisibility.currentState, pageVisibility.isIdle) {
                if (pageVisibility.isIdle && !pageVisibility.currentState) {
                    showFullscreenLyrics = false
                }
            }
            Popup(
                popupPositionProvider = popupPositionProvider,
                onDismissRequest = closePage,
                properties = PopupProperties(focusable = true),
            ) {
                AnimatedVisibility(
                    visibleState = pageVisibility,
                    enter =
                        fadeIn(tween(FULLSCREEN_LYRICS_ENTER_MS)) +
                            scaleIn(tween(FULLSCREEN_LYRICS_ENTER_MS, easing = FastOutSlowInEasing), initialScale = 0.96f),
                    exit =
                        fadeOut(tween(FULLSCREEN_LYRICS_EXIT_MS)) +
                            scaleOut(tween(FULLSCREEN_LYRICS_EXIT_MS, easing = FastOutSlowInEasing), targetScale = 0.96f),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(
                                    with(density) { windowSize.width.toDp() },
                                    with(density) { windowSize.height.toDp() },
                                ).then(
                                    if (windowIsRounded) Modifier.clip(RoundedCornerShape(12.dp)) else Modifier,
                                ),
                    ) {
                        FullscreenLyricsContent(
                            sharedViewModel = sharedViewModel,
                            navController = navController,
                            color = startColor.value,
                            state = state,
                            actions = actions,
                            nowPlayingStyle = nowPlayingStyle,
                            onDismiss = closePage,
                        )
                    }
                }
            }
        } else {
            FullscreenLyricsSheet(
                sharedViewModel = sharedViewModel,
                navController = navController,
                color = startColor.value,
                state = state,
                actions = actions,
                nowPlayingStyle = nowPlayingStyle,
            ) {
                showFullscreenLyrics = false
            }
        }
    }

    // Declared AFTER the lyrics host on purpose. A rotation recreates the activity, so every open
    // sheet re-enters composition in one pass and attaches in declaration order: the landscape
    // lyrics page opens these same sheets (more, queue, add to playlist) on top of itself, and
    // declaring them first would bury them under the page after the device is turned.
    if (showSheet) {
        NowPlayingBottomSheet(
            onDismiss = {
                showSheet = false
            },
            navController = navController,
            onNavigateToOtherScreen = {
                onDismiss()
            },
            song = null, // Auto set now playing
            setSleepTimerEnable = true,
            changeMainLyricsProviderEnable = true,
        )
    }

    if (showQueueBottomSheet) {
        QueueBottomSheet(
            onDismiss = {
                showQueueBottomSheet = false
            },
        )
    }

    if (showInfoBottomSheet) {
        InfoPlayerBottomSheet(
            onDismiss = {
                showInfoBottomSheet = false
            },
        )
    }

    // NEW: Add to Playlist Bottom Sheet
    if (showAddToPlaylistDirectly) {
        val viewModel: NowPlayingBottomSheetViewModel = koinViewModel()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            viewModel.resetPlaylists()
            viewModel.setSongEntity(null) // Uses current playing song
        }

        AddToPlaylistModalBottomSheet(
            isBottomSheetVisible = true,
            listLocalPlaylist = uiState.listLocalPlaylist,
            listYouTubePlaylist = uiState.listYouTubePlaylist,
            onDismiss = { showAddToPlaylistDirectly = false },
            onClick = { playlist ->
                viewModel.onUIEvent(NowPlayingBottomSheetUIEvent.AddToPlaylist(playlist.id))
                showAddToPlaylistDirectly = false
            },
            onYTPlaylistClick = { playlist ->
                viewModel.onUIEvent(NowPlayingBottomSheetUIEvent.AddToYouTubePlaylist(playlist.browseId))
                showAddToPlaylistDirectly = false
            },
            videoId = uiState.songUIState.videoId,
        )
    }

    // Vote Dialog
    if (showVoteDialog) {
        val canVoteLyrics =
            screenDataState.lyricsData?.lyricsProvider == LyricsProvider.PULSEMUSIC &&
                screenDataState.lyricsData
                    ?.lyrics
                    ?.pulseMusicLyrics != null
        val canVoteTranslatedLyrics =
            screenDataState.lyricsData?.translatedLyrics?.second == LyricsProvider.PULSEMUSIC &&
                screenDataState.lyricsData
                    ?.translatedLyrics
                    ?.first
                    ?.pulseMusicLyrics != null

        VoteLyricsDialog(
            canVoteLyrics = canVoteLyrics,
            canVoteTranslatedLyrics = canVoteTranslatedLyrics,
            lyricsVoteState = lyricsVoteState,
            translatedLyricsVoteState = translatedVoteState,
            onVoteLyrics = { upvote ->
                sharedViewModel.voteLyrics(upvote)
            },
            onVoteTranslatedLyrics = { upvote ->
                sharedViewModel.voteTranslatedLyrics(upvote)
            },
            onDismiss = {
                showVoteDialog = false
            },
        )
    }

    // ── Spotify-style Music Card & Snapchat Share Sheet ─────────────────────────────────
    if (showShareMusicCardSheet) {
        ShareMusicCardSheet(
            songTitle = screenDataState.nowPlayingTitle,
            artistName = screenDataState.artistName,
            artwork = screenDataState.bitmap,
            seedColor = startColor.value,
            videoId = nowPlayingVideoId.orEmpty(),
            albumName = nowPlayingState?.songEntity?.albumName,
            onDismiss = { showShareMusicCardSheet = false },
        )
    }

    when (nowPlayingStyle) {
        DataStoreManager.NOW_PLAYING_STYLE_BITCHORD ->
            NowPlayingContentBitChord(
                state = state,
                actions = actions,
            )

        DataStoreManager.NOW_PLAYING_STYLE_M3_EXPRESSIVE ->
            NowPlayingContentM3Expressive(
                state = state,
                actions = actions,
            )

        DataStoreManager.NOW_PLAYING_STYLE_APPLE_MUSIC ->
            NowPlayingContentAppleMusic(
                state = state,
                actions = actions,
            )

        DataStoreManager.NOW_PLAYING_STYLE_SPOTIFY ->
            NowPlayingContentSpotify(
                state = state,
                actions = actions,
            )

        DataStoreManager.NOW_PLAYING_STYLE_VIBRANT_EXPRESSIVE ->
            NowPlayingContentVibrantExpressive(
                state = state,
                actions = actions,
            )

        else ->
            NowPlayingContentBitChord(
                state = state,
                actions = actions,
            )
    }

    val abLoopState by sharedViewModel.abLoopState.collectAsStateWithLifecycle()
    val showAbLoopHud = abLoopState.isConfigured &&
        (abLoopState.videoId.isBlank() || abLoopState.videoId == nowPlayingVideoId)
    if (showAbLoopHud) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xE6140C04),
                contentColor = Color(0xFFFDFBD4),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFC05800)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val startLabel = abLoopState.startMs?.let { formatDuration(it) } ?: "--:--"
                    val endLabel = abLoopState.endMs?.let { formatDuration(it) } ?: "Set B"
                    Text(
                        text = if (abLoopState.isActive) "A $startLabel ⇄ B $endLabel" else "Loop A: $startLabel",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFFDFBD4),
                    )
                    if (!abLoopState.isActive) {
                        TextButton(
                            onClick = { sharedViewModel.setAbLoopEnd() },
                            modifier = Modifier.size(width = 62.dp, height = 30.dp),
                        ) {
                            Text("Set B", color = Color(0xFFE08334), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    TextButton(
                        onClick = { sharedViewModel.clearAbLoop() },
                        modifier = Modifier.size(width = 56.dp, height = 30.dp),
                    ) {
                        Text("Clear", color = Color(0xFFD6C7B2), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
