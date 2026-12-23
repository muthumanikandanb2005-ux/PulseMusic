package com.pulse.music.ui.screen.player.content

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import com.pulse.music.ui.component.PixelMotion
import com.pulse.music.ui.component.pixelPopOnChange
import com.pulse.music.ui.component.pixelTapScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme
import com.manikandan.domain.mediaservice.handler.RepeatState
import com.pulse.music.Platform
import com.pulse.music.expect.ui.PlatformCastButton
import com.pulse.music.expect.ui.isPlatformCastAvailable
import com.pulse.music.extension.formatDuration
import com.pulse.music.extension.getScreenSizeInfo
import com.pulse.music.extension.isElementVisible
import com.pulse.music.extension.smoothScrimBrush
import com.pulse.music.getPlatform
import com.pulse.music.ui.component.AudioOutputDeviceBadge
import com.pulse.music.ui.component.ExplicitBadge
import com.pulse.music.ui.component.heartBurst
import com.pulse.music.ui.component.rememberHeartBurstState
import com.pulse.music.ui.component.rememberHolderPainter
import com.pulse.music.ui.icon.AddCircleOutline
import com.pulse.music.ui.icon.CheckCircle
import com.pulse.music.ui.icon.Favorite
import com.pulse.music.ui.icon.FavoriteBorder
import com.pulse.music.ui.icon.Info
import com.pulse.music.ui.icon.MoreVert
import com.pulse.music.ui.icon.PlaylistAdd
import com.pulse.music.ui.icon.QueueMusic
import com.pulse.music.ui.icon.Repeat
import com.pulse.music.ui.icon.RepeatOne
import com.pulse.music.ui.icon.Shuffle
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.screen.player.content.expressive.ExpressiveTransportRow
import com.pulse.music.ui.screen.player.content.expressive.WavySeekBar
import com.pulse.music.ui.theme.seed
import com.pulse.music.ui.theme.typo
import com.pulse.music.viewModel.UIEvent
import kotlin.math.roundToLong
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.crossfading
import pulsemusic.composeapp.generated.resources.now_playing_upper

/**
 * The Material 3 Expressive ("Tonal pills") Now Playing style.
 *
 * A full dark tonal scheme is derived from the artwork palette (materialKolor Vibrant) and
 * everything renders through Material color roles — no black gradient, no hardcoded whites
 * on semantic surfaces. Layout skeleton (scroll, artwork pager sync, vertical rhythm,
 * below-the-fold cards, sticky toolbar) mirrors [NowPlayingContentSpotify] one-to-one so
 * both styles behave identically; only the presentation differs.
 *
 * Canvas mode behaves exactly like Classic: when canvas data exists the page goes flat
 * black, the canvas plays fullscreen as the bottom layer of the current pager page and the
 * artwork card hides while keeping its layout slot. The info block fades with
 * [NowPlayingContentState.controlLayoutAlpha], a tap on the page toggles it via
 * [NowPlayingContentActions.onToggleControls], and while hidden
 * ([NowPlayingContentState.showControlLayout] false) the Classic "unfocused" metadata
 * overlay renders over the info area. The shell owns the auto-hide state machine.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingContentM3Expressive(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    NowPlayingExpressiveTheme(state = state) {
        NowPlayingM3ExpressiveLayout(state = state, actions = actions)
    }
}

/**
 * This style's colour system, shared with the fullscreen lyrics landscape layout, which renders
 * this style's track row and playback controls and must colour them the same way.
 */
@Composable
internal fun NowPlayingExpressiveTheme(
    state: NowPlayingContentState,
    content: @Composable () -> Unit,
) {
    // === 1. Color system: full dark scheme derived IMMEDIATELY from the album artwork ===
    // Priority: startColor (if not Black) -> ambientColor (from artwork) -> fallback soft lavender.
    // Never fall back to random colors (e.g. red seed).
    val paletteColor = state.startColor.value
    val seedColor = if (paletteColor.isSpecified && paletteColor != Color.Black && paletteColor != Color.Transparent) {
        paletteColor
    } else if (state.ambientColor.isSpecified && state.ambientColor != Color.Transparent && state.ambientColor != Color.Black) {
        state.ambientColor
    } else {
        Color(0xFF818CF8) // Soft periwinkle fallback instead of hot red seed
    }

    // Fast, snappy transition so the playing screen updates immediately when track changes
    val animatedSeedColor by animateColorAsState(
        targetValue = seedColor,
        animationSpec = tween(durationMillis = 150),
        label = "m3eSeedColor",
    )
    val derivedScheme =
        rememberDynamicColorScheme(
            seedColor = animatedSeedColor,
            isDark = true,
            isAmoled = false,
            style = PaletteStyle.Vibrant,
        )
    MaterialExpressiveTheme(colorScheme = derivedScheme) {
        content()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NowPlayingM3ExpressiveLayout(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    val screenInfo = getScreenSizeInfo()
    val localDensity = LocalDensity.current
    val colorScheme = MaterialTheme.colorScheme

    val isRepeatOne = state.controllerState.repeatState is RepeatState.One

    // Canvas mode fades the info block in and out. The shell's shared 500ms linear alpha exposes
    // a long half-blended phase in which container-backed buttons pick up the bright canvas
    // behind them and read lighter than the header's (which never fades, like Classic) — the
    // "top bar buttons are darker" report. Fading IN fast makes that frame effectively
    // invisible; fading OUT keeps Classic's relaxed 500ms feel. Steady states are untouched.
    val m3eControlsAlpha by animateFloatAsState(
        targetValue = if (state.showControlLayout) 1f else 0f,
        animationSpec =
            tween(
                durationMillis = if (state.showControlLayout) 180 else 500,
                easing = LinearEasing,
            ),
        label = "m3eControlsAlpha",
    )

    // === 2. Vertical rhythm — identical mechanism to NowPlayingContentSpotify ===
    // The pre-fold section fills exactly one screen: measured header/artwork/info heights,
    // and the artwork sits between two equal gaps of `middleLayoutPaddingDp`.
    var topAppBarHeightDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    var middleLayoutHeightDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    var infoLayoutHeightDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    var middleLayoutPaddingDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    val minimumPaddingDp by rememberSaveable {
        mutableIntStateOf(
            30,
        )
    }
    LaunchedEffect(
        topAppBarHeightDp,
        // Unlike Classic, the M3E artwork frame CHANGES height (square ↔ 16:9 while a video
        // plays), so the fold math must re-run when the measured middle height moves too —
        // without this key the gap keeps the previous track's numbers and the layout drifts.
        middleLayoutHeightDp,
        screenInfo,
        infoLayoutHeightDp,
        minimumPaddingDp,
    ) {
        if (topAppBarHeightDp > 0 && middleLayoutHeightDp > 0 && infoLayoutHeightDp > 0 && screenInfo.hDP > 0) {
            val result = (screenInfo.hDP - topAppBarHeightDp - middleLayoutHeightDp - infoLayoutHeightDp - minimumPaddingDp) / 2
            middleLayoutPaddingDp =
                if (result > minimumPaddingDp) {
                    result
                } else {
                    minimumPaddingDp
                }
        }
    }

    // Video overlay controls (fullscreen / ±5s / subtitles) auto-hide after 3s.
    var showHideFullscreenOverlay by rememberSaveable {
        mutableStateOf(false)
    }
    LaunchedEffect(key1 = showHideFullscreenOverlay) {
        if (showHideFullscreenOverlay) {
            delay(3000)
            showHideFullscreenOverlay = false
        }
    }

    val animateAmbient =
        state.ambientModeEnabled &&
            state.showHideMiddleLayout &&
            !com.pulse.music.ui.theme.rememberReducedMotion()
    val ambT1: Float
    val ambT2: Float
    val ambPulseScale: Float
    if (animateAmbient) {
        val ambientTransition = rememberInfiniteTransition(label = "m3eAmbientMovement")
        ambT1 =
            ambientTransition.animateFloat(
                initialValue = 0f,
                targetValue = 2f * kotlin.math.PI.toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 11000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "m3eDriftAngle1",
            ).value
        ambT2 =
            ambientTransition.animateFloat(
                initialValue = 0f,
                targetValue = 2f * kotlin.math.PI.toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 8500, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "m3eDriftAngle2",
            ).value
        ambPulseScale =
            ambientTransition.animateFloat(
                initialValue = 0.88f,
                targetValue = 1.14f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 6500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "m3ePulseScale",
            ).value
    } else {
        ambT1 = 0.6f
        ambT2 = 2.4f
        ambPulseScale = 1.0f
    }

    Box {
        Column(
            Modifier
                .verticalScroll(
                    state.mainScrollState,
                    enabled = state.isExpanded,
                )
                // Tonal design: the page is a plain surface — the artwork card carries the
                // color. While a canvas is active (showHideMiddleLayout is false exactly
                // then) the page goes flat black instead, exactly like Classic.
                .background(if (state.showHideMiddleLayout) colorScheme.surface else Color.Black)
                .then(
                    if (state.ambientModeEnabled && state.showHideMiddleLayout) {
                        Modifier.drawBehind {
                            if (size.width <= 0f || size.height <= 0f) return@drawBehind
                            val primaryAmbient = if (state.ambientColor.isSpecified && state.ambientColor != Color.Transparent && state.ambientColor != Color.Black) {
                                state.ambientColor
                            } else if (state.startColor.value.isSpecified && state.startColor.value != Color.Black) {
                                state.startColor.value
                            } else {
                                Color(0xFF818CF8)
                            }
                            val secondaryAmbient = if (state.ambientSecondaryColor.isSpecified && state.ambientSecondaryColor != Color.Transparent && state.ambientSecondaryColor != Color.Black) {
                                state.ambientSecondaryColor
                            } else {
                                primaryAmbient.copy(alpha = 0.8f)
                            }

                            val w = size.width
                            val h = size.height

                            // Moving Orb 1: Primary vibrant color moving across upper-mid
                            val x1 = w * 0.48f + kotlin.math.cos(ambT1) * (w * 0.25f)
                            val y1 = h * 0.32f + kotlin.math.sin(ambT1) * (h * 0.14f)
                            val r1 = (w * 0.88f) * ambPulseScale

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        primaryAmbient.copy(alpha = 0.48f),
                                        primaryAmbient.copy(alpha = 0.20f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(x1, y1),
                                    radius = r1,
                                ),
                                center = Offset(x1, y1),
                                radius = r1,
                            )

                            // Moving Orb 2: Secondary multi-color ambient light moving across lower-center
                            val x2 = w * 0.52f + kotlin.math.sin(ambT2) * (w * 0.28f)
                            val y2 = h * 0.60f + kotlin.math.cos(ambT2) * (h * 0.16f)
                            val r2 = (w * 0.95f) * (2.02f - ambPulseScale)

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        secondaryAmbient.copy(alpha = 0.42f),
                                        secondaryAmbient.copy(alpha = 0.15f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(x2, y2),
                                    radius = r2,
                                ),
                                center = Offset(x2, y2),
                                radius = r2,
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // === 4. Artwork pager — same state/sync as Classic, card presentation ===
                HorizontalPager(
                    state = state.artworkPagerState,
                    modifier =
                        Modifier
                            .height(screenInfo.hDP.dp)
                            .fillMaxWidth(),
                    beyondViewportPageCount = 1,
                    userScrollEnabled = !isRepeatOne && state.artworkQueue.isNotEmpty(),
                    key = { idx ->
                        val vid = state.artworkQueue.getOrNull(idx)?.videoId.orEmpty()
                        "artwork_${vid}_$idx"
                    },
                ) { page ->
                    ExpressiveArtworkCardPage(
                        state = state,
                        actions = actions,
                        page = page,
                        topAppBarHeightDp = topAppBarHeightDp,
                        middleLayoutPaddingDp = middleLayoutPaddingDp,
                        showHideFullscreenOverlay = showHideFullscreenOverlay,
                        onToggleFullscreenOverlay = {
                            showHideFullscreenOverlay = !showHideFullscreenOverlay
                        },
                    )
                }

                // === 3. Header row ===
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .onGloballyPositioned {
                                topAppBarHeightDp =
                                    with(localDensity) {
                                        it.size.height
                                            .toDp()
                                            .value
                                            .toInt()
                                    }
                            }.padding(
                                top = with(localDensity) { WindowInsets.statusBars.getTop(localDensity).toDp() },
                            ).padding(top = 8.dp, start = 20.dp, end = 20.dp),
                ) {
                    IconButton(
                        onClick = { actions.onDismiss() },
                        shape = CircleShape,
                        colors =
                            IconButtonDefaults.iconButtonColors(
                                containerColor = colorScheme.surfaceContainerHigh,
                                contentColor = colorScheme.onSurface,
                            ),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = state.dismissIcon,
                            contentDescription = "",
                        )
                    }
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = stringResource(Res.string.now_playing_upper),
                            style = typo().bodyMedium,
                            color = Color.White,
                        )
                        Text(
                            text = state.screenData.playlistName,
                            style = typo().labelMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight(align = Alignment.CenterVertically)
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        animationMode = MarqueeAnimationMode.Immediately,
                                    ).focusable(),
                        )
                    }
                    IconButton(
                        onClick = { actions.onShowMoreSheet() },
                        shape = RoundedCornerShape(14.dp),
                        colors =
                            IconButtonDefaults.iconButtonColors(
                                containerColor = colorScheme.surfaceContainerHigh,
                                contentColor = colorScheme.onSurface,
                            ),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = PulseIcons.MoreVert,
                            contentDescription = "",
                        )
                    }
                }

                Column {
                    Spacer(
                        modifier =
                            Modifier.height(
                                topAppBarHeightDp.dp,
                            ),
                    )
                    Column(
                        Modifier
                            .fillMaxWidth(),
                    ) {
                        Spacer(
                            modifier =
                                Modifier
                                    .height(
                                        middleLayoutPaddingDp.dp,
                                    ).fillMaxWidth(),
                        )

                        // The artwork card is rendered by the pager above; reserve the same
                        // vertical space so the info layout keeps its Y position. Spacer has
                        // no pointer input so pager swipes fall through. Its ratio MUST match
                        // the card's (16:9 while a video plays, else square) or the fold math
                        // drifts from what the pager actually draws.
                        Spacer(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .onGloballyPositioned { coords ->
                                        middleLayoutHeightDp =
                                            with(localDensity) {
                                                coords.size.height
                                                    .toDp()
                                                    .value
                                                    .toInt()
                                            }
                                    }.aspectRatio(
                                        if (state.screenData.isVideo && state.shouldShowVideo) 16f / 9 else 1f,
                                    ),
                        )

                        // === 5. Inline current-lyric line, centered in the lower gap ===
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier =
                                Modifier
                                    .height(
                                        middleLayoutPaddingDp.dp,
                                    ).fillMaxWidth(),
                        ) {
                            val inlineLyrics = state.screenData.lyricsData?.lyrics
                            val hasSyncedLyrics =
                                inlineLyrics != null &&
                                    inlineLyrics.syncType != null &&
                                    inlineLyrics.syncType != "UNSYNCED" &&
                                    inlineLyrics.lines != null
                            val currentLyricLineText =
                                if (!hasSyncedLyrics ||
                                    state.screenData.canvasData != null ||
                                    state.currentLyricLineIndex < 0
                                ) {
                                    ""
                                } else {
                                    inlineLyrics
                                        ?.lines
                                        ?.getOrNull(state.currentLyricLineIndex)
                                        ?.words
                                        ?.stripRichSyncTimestamps()
                                        .orEmpty()
                                }
                            Crossfade(
                                targetState = currentLyricLineText,
                                animationSpec = tween(durationMillis = 300),
                                label = "inlineLyricLineExpressive",
                            ) { lineText ->
                                Text(
                                    text = lineText,
                                    style = typo().labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp)
                                            .basicMarquee(
                                                iterations = Int.MAX_VALUE,
                                                animationMode = MarqueeAnimationMode.Immediately,
                                            ).focusable(),
                                )
                            }
                        }

                        // === 6. Info block ===
                        Box {
                            Column(
                                Modifier
                                    .alpha(m3eControlsAlpha)
                                    .onGloballyPositioned {
                                        infoLayoutHeightDp =
                                            with(localDensity) {
                                                it.size.height
                                                    .toDp()
                                                    .value
                                                    .toInt()
                                            }
                                    },
                            ) {
                                ExpressiveTrackInfoRow(state = state, actions = actions)
                                if (getPlatform() != Platform.Desktop) {
                                    ExpressivePlaybackControls(
                                        state = state,
                                        actions = actions,
                                        sliderModifier =
                                            Modifier.isElementVisible {
                                                actions.onToolbarVisibilityChange(!it && state.isExpanded && state.mainScrollState.value > 0)
                                            },
                                    )
                                } else {
                                    Spacer(Modifier.height(16.dp))
                                }
                                Spacer(Modifier.height(12.dp))
                                ExpressiveConnectedGroup(state = state, actions = actions)
                            }
                            // Canvas-unfocused overlay — Classic verbatim: covers the info
                            // area, a tap re-shows the controls, and the metadata row (plus
                            // the current lyric line) sits over a black-fading scrim.
                            this@Column.AnimatedVisibility(
                                visible = !state.showControlLayout,
                                enter = fadeIn(),
                                exit = fadeOut(),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .height(
                                                infoLayoutHeightDp.dp,
                                            ).fillMaxWidth()
                                            .clickable(
                                                onClick = {
                                                    if (state.mainScrollState.value == 0) {
                                                        actions.onToggleControls()
                                                    }
                                                },
                                                indication = null,
                                                interactionSource =
                                                    remember {
                                                        MutableInteractionSource()
                                                    },
                                            ),
                                    contentAlignment = Alignment.BottomStart,
                                ) {
                                    // Gradient backdrop — transparent at top so the canvas
                                    // shows through, fading to dark under the metadata row.
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .background(
                                                    smoothScrimBrush(
                                                        from = Color.Black.copy(alpha = 0f),
                                                        to = Color.Black.copy(alpha = 0.85f),
                                                    ),
                                                ),
                                    )

                                    Column(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth(),
                                    ) {
                                        this@Column.AnimatedVisibility(
                                            visible = state.currentLyricLineIndex > -1,
                                            enter = fadeIn() + expandVertically(),
                                            exit = fadeOut() + shrinkVertically(),
                                        ) {
                                            // Canvas subtitle — lyric line above the metadata
                                            // row. White/yellow kept from Classic: the backdrop
                                            // is black in both styles.
                                            val lineText =
                                                state.screenData.lyricsData
                                                    ?.lyrics
                                                    ?.lines
                                                    ?.getOrNull(state.currentLyricLineIndex)
                                                    ?.words
                                                    ?.stripRichSyncTimestamps()
                                            if (!lineText.isNullOrBlank()) {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Text(
                                                        modifier =
                                                            Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 20.dp)
                                                                .padding(bottom = 4.dp)
                                                                .basicMarquee(
                                                                    iterations = Int.MAX_VALUE,
                                                                    animationMode = MarqueeAnimationMode.Immediately,
                                                                ).focusable(),
                                                        text = lineText,
                                                        style = typo().bodyMedium,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                    )
                                                    val translatedLineText =
                                                        state.screenData.lyricsData
                                                            ?.translatedLyrics
                                                            ?.first
                                                            ?.lines
                                                            ?.getOrNull(state.currentLyricLineIndex)
                                                            ?.words
                                                            ?.stripRichSyncTimestamps()
                                                    if (!translatedLineText.isNullOrBlank()) {
                                                        Text(
                                                            modifier =
                                                                Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 20.dp)
                                                                    .padding(bottom = 8.dp)
                                                                    .basicMarquee(
                                                                        iterations = Int.MAX_VALUE,
                                                                        animationMode = MarqueeAnimationMode.Immediately,
                                                                    ).focusable(),
                                                            text = translatedLineText,
                                                            style = typo().bodyMedium,
                                                            color = Color.Yellow,
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        ExpressiveTrackInfoRow(state = state, actions = actions)
                                    }
                                }
                            }
                        }
                    }
                    // === 7. Below the fold ===
                    ExpressiveBelowTheFold(state = state, actions = actions)
                }
            }
        }
        // === 8. Collapsed sticky toolbar ===
        ExpressiveCollapsedToolbar(state = state, actions = actions)
    }
}

/**
 * Title + artist + the two 48dp tonal circles (YouTube liked, favourite heart).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ExpressiveTrackInfoRow(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    showCanvasThumbnail: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // While a canvas hides the big artwork, a small thumbnail joins the row — Classic
        // verbatim (its shared NowPlayingTrackInfoRow does exactly this). Switched off by the
        // fullscreen lyrics landscape layout, which shows the full artwork right above the row.
        AnimatedVisibility(showCanvasThumbnail && state.screenData.canvasData != null) {
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(state.screenData.thumbnailURL)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(state.screenData.thumbnailURL + "BIGGER")
                        .crossfade(true)
                        .build(),
                placeholder = rememberHolderPainter(),
                error = rememberHolderPainter(),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier =
                    Modifier
                        .heightIn(0.dp, 55.dp)
                        .width(55.dp)
                        .padding(end = 10.dp)
                        .clip(
                            RoundedCornerShape(4.dp),
                        ).align(Alignment.CenterVertically),
            )
        }

        Column(Modifier.weight(1f)) {
            Text(
                text = state.screenData.nowPlayingTitle,
                style = typo().titleMedium,
                color = Color.White,
                maxLines = 1,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(align = Alignment.CenterVertically)
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            animationMode = MarqueeAnimationMode.Immediately,
                        ).focusable(),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(visible = state.screenData.isExplicit) {
                    ExplicitBadge(
                        modifier =
                            Modifier
                                .size(20.dp)
                                .padding(end = 4.dp),
                    )
                }
                Text(
                    text = state.screenData.artistName,
                    style = typo().bodyMedium,
                    maxLines = 1,
                    modifier =
                        Modifier
                            .weight(1f, fill = false)
                            .wrapContentHeight(align = Alignment.CenterVertically)
                            .basicMarquee(
                                iterations = Int.MAX_VALUE,
                                animationMode = MarqueeAnimationMode.Immediately,
                            ).focusable()
                            .clickable {
                                actions.onNavigateToArtist()
                            },
                )
                Spacer(modifier = Modifier.width(8.dp))
                AudioOutputDeviceBadge(
                    softAccent = colorScheme.primary,
                    containerColor = colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                    borderColor = colorScheme.outlineVariant.copy(alpha = 0.4f),
                    contentColor = colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    iconSize = 12.dp,
                )
            }
        }
        if (state.isUserLoggedIn) {
            Spacer(modifier = Modifier.size(12.dp))
            IconButton(
                onClick = { actions.onAddToYouTubeLiked() },
                shape = CircleShape,
                colors =
                    IconButtonDefaults.iconButtonColors(
                        containerColor = colorScheme.surfaceContainerHigh,
                        contentColor = colorScheme.onSurface,
                    ),
                modifier = Modifier.size(48.dp),
            ) {
                Crossfade(targetState = state.likeStatus) { liked ->
                    Icon(
                        imageVector = if (liked) PulseIcons.CheckCircle else PulseIcons.AddCircleOutline,
                        contentDescription = "",
                    )
                }
            }
        }
        Spacer(modifier = Modifier.size(8.dp))
        val likeBurst = rememberHeartBurstState()
        FilledIconToggleButton(
            checked = state.controllerState.isLiked,
            onCheckedChange = {
                // Fire on the TAP that likes, never on the state — see HeartBurstState's doc.
                if (!state.controllerState.isLiked) likeBurst.fire()
                actions.onUIEvent(UIEvent.ToggleLike)
            },
            shape = CircleShape,
            colors =
                IconButtonDefaults.filledIconToggleButtonColors(
                    containerColor = colorScheme.surfaceContainerHigh,
                    contentColor = colorScheme.onSurfaceVariant,
                    checkedContainerColor = colorScheme.primaryContainer,
                    checkedContentColor = colorScheme.onPrimaryContainer,
                ),
            // The burst draws outside the 48dp bounds; the button's own shape clip is internal
            // (on its Surface), so sparks fired from this outer modifier are not trimmed.
            modifier = Modifier.size(48.dp).heartBurst(likeBurst),
        ) {
            Crossfade(targetState = state.controllerState.isLiked) { liked ->
                Icon(
                    imageVector = if (liked) PulseIcons.Favorite else PulseIcons.FavoriteBorder,
                    contentDescription = "",
                )
            }
        }
    }
}

/**
 * Wavy seek bar + time row + transport — the playback half of the info block, shared with the
 * fullscreen lyrics landscape layout. Must be composed inside [NowPlayingExpressiveTheme]. Emits
 * straight into the caller's Column: isElementVisible (passed in through [sliderModifier]) compares
 * the seek bar against its PARENT layout, so a wrapper here would change what it compares against.
 */
@Composable
internal fun ColumnScope.ExpressivePlaybackControls(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    sliderModifier: Modifier = Modifier,
    showShuffleAndRepeat: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    val timeline by state.timelineFlow.collectAsStateWithLifecycle()
    var isSliding by remember { mutableStateOf(false) }
    var dragPercent by remember { mutableFloatStateOf(state.sliderValue) }
    val progressFraction = if (isSliding) {
        (dragPercent / 100f).coerceIn(0f, 1f)
    } else if (timeline.total > 0L) {
        (timeline.current.toFloat() / timeline.total.toFloat()).coerceIn(0f, 1f)
    } else {
        (state.sliderValue / 100f).coerceIn(0f, 1f)
    }
    val currentDisplayMs = if (isSliding && timeline.total > 0L) {
        (timeline.total * (dragPercent / 100f)).roundToLong()
    } else {
        timeline.current
    }

    Box(
        Modifier
            .padding(
                top = 15.dp,
            ).padding(horizontal = 20.dp)
            .then(sliderModifier),
    ) {
        WavySeekBar(
            progressFraction = progressFraction,
            isPlaying = state.controllerState.isPlaying,
            activeColor =
                if (timeline.isCrossfading) {
                    state.sliderTrackColor
                } else {
                    colorScheme.primary
                },
            trackColor = colorScheme.secondaryContainer,
            thumbColor = colorScheme.primary,
            onSliderChange = { pct ->
                isSliding = true
                dragPercent = pct
                actions.onSliderChange(pct)
            },
            onSliderChangeFinished = {
                isSliding = false
                actions.onSliderChangeFinished()
            },
        )
    }
    Row(
        Modifier
            .fillMaxWidth()
            .offset(y = (-8).dp)
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = formatDuration(currentDisplayMs),
            style = typo().bodyMedium,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Left,
        )
        AnimatedVisibility(
            enter = fadeIn(),
            exit = fadeOut(),
            visible = timeline.isCrossfading,
        ) {
            M3ECrossfadingLabel()
        }
        Text(
            text = formatDuration(timeline.total),
            style = typo().bodyMedium,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Right,
        )
    }
    Spacer(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(8.dp),
    )
    ExpressiveTransportRow(
        controllerState = state.controllerState,
        loading = timeline.loading,
        onUIEvent = actions.onUIEvent,
        modifier = Modifier.padding(horizontal = 20.dp),
        showShuffleAndRepeat = showShuffleAndRepeat,
    )
}

/**
 * Connected button group: six 48dp slots with 3dp gaps and rounded end caps —
 * Info | Cast | Shuffle | Repeat | Add-to-playlist | Queue.
 */
@Composable
private fun ExpressiveConnectedGroup(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    val colorScheme = MaterialTheme.colorScheme
    val startCap = RoundedCornerShape(topStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp, bottomStart = 24.dp)
    val endCap = RoundedCornerShape(topStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 6.dp)
    val middle = RoundedCornerShape(6.dp)
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(48.dp),
    ) {
        ExpressiveConnectedSlot(
            shape = startCap,
            onClick = { actions.onShowInfo() },
        ) {
            Icon(
                imageVector = PulseIcons.Info,
                contentDescription = "",
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        // Cast — PlatformCastButton owns its own click and hides itself when Cast is
        // unavailable, but it can't hide this wrapper slot, so the slot is gated too.
        // Active session tints primary, like Classic's cyan.
        if (isPlatformCastAvailable()) {
            ExpressiveConnectedSlot(
                shape = middle,
                onClick = null,
            ) {
                PlatformCastButton(
                    modifier = Modifier.size(24.dp),
                    tint = if (state.castState.isRemote) colorScheme.primary else colorScheme.onSurfaceVariant,
                )
            }
        }
        ExpressiveConnectedSlot(
            shape = middle,
            active = state.controllerState.isShuffle,
            onClick = { actions.onUIEvent(UIEvent.Shuffle) },
        ) {
            AnimatedContent(
                targetState = state.controllerState.isShuffle,
                transitionSpec = { PixelMotion.iconMorphTransition() },
                contentAlignment = Alignment.Center,
                modifier = Modifier.pixelPopOnChange(state.controllerState.isShuffle, peakScale = 1.18f, onlyWhen = state.controllerState.isShuffle),
                label = "expressiveShuffle",
            ) { isShuffle ->
                Icon(
                    imageVector = PulseIcons.Shuffle,
                    contentDescription = "",
                    tint = if (isShuffle) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        ExpressiveConnectedSlot(
            shape = middle,
            active = state.controllerState.repeatState !is RepeatState.None,
            onClick = { actions.onUIEvent(UIEvent.Repeat) },
        ) {
            val isRepeatActive = state.controllerState.repeatState !is RepeatState.None
            AnimatedContent(
                targetState = state.controllerState.repeatState,
                transitionSpec = { PixelMotion.iconMorphTransition() },
                contentAlignment = Alignment.Center,
                modifier = Modifier.pixelPopOnChange(state.controllerState.repeatState, peakScale = 1.18f, onlyWhen = isRepeatActive),
                label = "expressiveRepeat",
            ) { rs ->
                when (rs) {
                    is RepeatState.None -> {
                        Icon(
                            imageVector = PulseIcons.Repeat,
                            contentDescription = "",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    RepeatState.All -> {
                        Icon(
                            imageVector = PulseIcons.Repeat,
                            contentDescription = "",
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    RepeatState.One -> {
                        Icon(
                            imageVector = PulseIcons.RepeatOne,
                            contentDescription = "",
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
        ExpressiveConnectedSlot(
            shape = middle,
            onClick = { actions.onShowAddToPlaylist() },
        ) {
            Icon(
                imageVector = PulseIcons.PlaylistAdd,
                contentDescription = "Add to Playlist",
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        ExpressiveConnectedSlot(
            shape = endCap,
            onClick = { actions.onShowQueue() },
        ) {
            Icon(
                imageVector = PulseIcons.QueueMusic,
                contentDescription = "",
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun RowScope.ExpressiveConnectedSlot(
    shape: Shape,
    onClick: (() -> Unit)?,
    active: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (active) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
        animationSpec = tween(220, easing = PixelMotion.EmphasizedDecelerate),
        label = "connectedSlotColor",
    )
    if (onClick != null) {
        val slotInteraction = remember { MutableInteractionSource() }
        val haptic = LocalHapticFeedback.current
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            interactionSource = slotInteraction,
            shape = shape,
            color = container,
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pixelTapScale(slotInteraction, pressedScale = 0.91f, hoveredScale = 1.03f),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    } else {
        Surface(
            shape = shape,
            color = container,
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    }
}

@Composable
private fun M3ECrossfadingLabel() {
    val labelColor = typo().bodyMedium.color
    if (com.pulse.music.ui.theme.rememberReducedMotion()) {
        Text(
            text = stringResource(Res.string.crossfading),
            style = typo().bodyMedium.copy(color = labelColor.copy(alpha = 0.85f)),
            textAlign = TextAlign.Center,
        )
        return
    }
    val sweepTransition = rememberInfiniteTransition(label = "m3eCrossfadeSweep")
    val crossfadeSweep by sweepTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
        label = "m3eSweepHead",
    )
    val shimmerSpan = 140f
    val shimmerHead = crossfadeSweep * (shimmerSpan * 3f) - shimmerSpan
    Text(
        text = stringResource(Res.string.crossfading),
        style =
            typo().bodyMedium.copy(
                brush =
                    Brush.horizontalGradient(
                        0f to labelColor.copy(alpha = 0.45f),
                        0.5f to Color.White,
                        1f to labelColor.copy(alpha = 0.45f),
                        startX = shimmerHead,
                        endX = shimmerHead + shimmerSpan,
                        tileMode = TileMode.Clamp,
                    ),
            ),
        textAlign = TextAlign.Center,
    )
}

