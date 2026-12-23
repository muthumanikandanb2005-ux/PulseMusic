package com.pulse.music.ui.screen
import com.pulse.music.ui.screen.player.content.stripRichSyncTimestamps

import androidx.compose.animation.Animatable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.MarqueeAnimationMode
import com.pulse.music.ui.component.PixelMotion
import com.pulse.music.ui.component.pixelTapScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import com.pulse.music.ui.icon.SkipNext
import com.pulse.music.ui.icon.SkipPrevious
import com.pulse.music.ui.screen.player.content.toAudioCodecLabel
import com.manikandan.domain.data.model.streams.TimeLine
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import com.pulse.music.ui.component.ExpressiveIndeterminateWavyBar
import com.pulse.music.ui.component.ExpressiveWavyProgressBar
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.kmpalette.rememberPaletteState
import com.manikandan.domain.data.entities.SongEntity
import com.manikandan.domain.data.model.metadata.Line
import com.manikandan.domain.extension.upgradeArtworkUrl
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.utils.connectArtists
import com.manikandan.logger.Logger
import com.pulse.music.Platform
import com.pulse.music.expect.toggleMiniPlayer
import com.pulse.music.expect.ui.PlatformBackdrop
import com.pulse.music.expect.ui.toImageBitmap
import com.pulse.music.extension.formatDuration
import com.pulse.music.extension.getColorFromPalette
import com.pulse.music.extension.toResizedBitmap
import com.pulse.music.getPlatform
import com.pulse.music.ui.component.ExplicitBadge
import com.pulse.music.ui.component.HeartCheckBox
import com.pulse.music.ui.component.PlayPauseButton
import com.pulse.music.ui.component.PlayerControlLayout
import com.pulse.music.ui.component.QueueBottomSheet
import com.pulse.music.ui.component.liquidGlass
import com.pulse.music.ui.component.rememberHolderPainter
import com.pulse.music.ui.icon.Close
import com.pulse.music.ui.icon.PictureInPictureAlt
import com.pulse.music.ui.icon.QueueMusic
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.icon.VolumeOff
import com.pulse.music.ui.icon.VolumeUp
import com.pulse.music.ui.theme.LocalHighPerformanceMode
import com.pulse.music.ui.theme.LocalIsDarkTheme
import com.pulse.music.ui.theme.typo
import com.pulse.music.viewModel.SharedViewModel
import com.pulse.music.viewModel.UIEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.crossfading
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.seconds

private const val TAG = "MiniPlayer"

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MiniPlayer(
    modifier: Modifier,
    backdrop: PlatformBackdrop,
    sharedViewModel: SharedViewModel = koinInject(),
    onClose: () -> Unit,
    onClick: () -> Unit,
) {
    val isLiquidGlassEnabled by sharedViewModel.getEnableLiquidGlass().collectAsStateWithLifecycle(DataStoreManager.FALSE)
    val controllerState by sharedViewModel.controllerState.collectAsStateWithLifecycle()
    val timelineFlow = sharedViewModel.timeline

    val layer = rememberGraphicsLayer()
    val luminanceAnimation = remember { Animatable(0f) }

    // The Desktop capsule is always liquid glass, so it needs the glass code paths whatever the
    // setting says — both the luminance sampling loop that drives the glass and the theme-following
    // text colour. Leaving them gated left the capsule with luminance stuck at 0: a 2dp blur and a
    // 0.12 darken, which is why it looked like a smear rather than glass. The setting still governs
    // the Android card below.
    val useGlassSurface = isLiquidGlassEnabled == DataStoreManager.TRUE || getPlatform() == Platform.Desktop
    val isHighPerformanceMode = LocalHighPerformanceMode.current

    val isDarkTheme = LocalIsDarkTheme.current
    val textColor by animateColorAsState(
        // With liquid glass the surface follows the theme (light = frosted white → black text);
        // without it, the surface is the artwork colour, so follow the backdrop luminance.
        targetValue =
            if (useGlassSurface) {
                if (isDarkTheme) Color.White else Color.Black
            } else if (luminanceAnimation.value > 0.6f) {
                Color.Black
            } else {
                Color.White
            },
        label = "MiniPlayerTextColor",
        animationSpec = tween(180),
    )

    LaunchedEffect(layer, useGlassSurface, isHighPerformanceMode, controllerState.isPlaying) {
        if (!useGlassSurface || isHighPerformanceMode || !controllerState.isPlaying) return@LaunchedEffect
        delay(250)
        val buffer = IntArray(25)
        while (isActive) {
            val captured = try {
                withContext(Dispatchers.Main) {
                    if (layer.size.width > 0 && layer.size.height > 0) {
                        val imageBitmap = layer.toImageBitmap()
                        val thumbnail = imageBitmap.toResizedBitmap(5, 5)
                        thumbnail.readPixels(buffer)
                        true
                    } else {
                        false
                    }
                }
            } catch (e: Exception) {
                Logger.e(TAG, "Error getting pixels from layer: ${e.message}")
                false
            }
            if (captured) {
                val averageLuminance =
                    (0 until 25).sumOf { index ->
                        val color = buffer[index]
                        val r = (color shr 16 and 0xFF) / 255f
                        val g = (color shr 8 and 0xFF) / 255f
                        val b = (color and 0xFF) / 255f
                        0.2126 * r + 0.7152 * g + 0.0722 * b
                    } / 25
                luminanceAnimation.animateTo(
                    averageLuminance.coerceIn(0.3, 0.8).toFloat(),
                    tween(500),
                )
            }
            delay(3.seconds)
        }
    }

    val (songEntity, setSongEntity) =
        remember {
            mutableStateOf<SongEntity?>(null)
        }
    val (liked, setLiked) =
        remember {
            mutableStateOf(false)
        }
    val (isPlaying, setIsPlaying) =
        remember {
            mutableStateOf(false)
        }

    val formatState by sharedViewModel.format.collectAsStateWithLifecycle(null)
    val audioQualityLabel = remember(formatState) {
        formatState?.codecs.toAudioCodecLabel(formatState?.bitrate, formatState?.itag, formatState?.mimeType) ?: "HQ"
    }
    val nowPlayingScreenData by sharedViewModel.nowPlayingScreenData.collectAsStateWithLifecycle()
    val lyrics = nowPlayingScreenData.lyricsData?.lyrics
    val lines = lyrics?.lines
    val lyricIndex = remember(lines) { TimedLyricIndex.from(lines) }
    var isIslandExpanded by rememberSaveable { mutableStateOf(false) }
    var showLyricsTicker by rememberSaveable { mutableStateOf(true) }

    val coroutineScope = rememberCoroutineScope()

    // Palette state
    val paletteState = rememberPaletteState()
    val background =
        remember {
            Animatable(Color.DarkGray)
        }

    val offsetX = remember { Animatable(initialValue = 0f) }
    val offsetY = remember { Animatable(0f) }

    var bitmap by remember {
        mutableStateOf<ImageBitmap?>(null)
    }

    LaunchedEffect(bitmap) {
        val bm = bitmap
        if (bm != null) {
            paletteState.generate(bm)
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { paletteState.palette }
            .distinctUntilChanged()
            .collectLatest {
                background.animateTo(it.getColorFromPalette())
            }
    }

    LaunchedEffect(key1 = true) {
        val job1 =
            launch {
                sharedViewModel.nowPlayingState.collect { item ->
                    if (item != null) {
                        setSongEntity(item.songEntity)
                    }
                }
            }
        val job2 =
            launch {
                sharedViewModel.controllerState.collectLatest { state ->
                    setLiked(state.isLiked)
                    setIsPlaying(state.isPlaying)
                }
            }
        job1.join()
        job2.join()
    }

    if (getPlatform() != Platform.Desktop) {
        // One shape for both the Card and the clip below. They must not diverge: the clip wraps
        // the Card's own background draw, so the larger radius wins and silently becomes the
        // visible one.
        val miniPlayerShape =
            if (isLiquidGlassEnabled == DataStoreManager.TRUE) CircleShape else RoundedCornerShape(12.dp)
        val miniInteraction = remember { MutableInteractionSource() }
        val haptic = LocalHapticFeedback.current
        Card(
            shape = miniPlayerShape,
            colors =
                CardDefaults.cardColors(
                    containerColor = if (isLiquidGlassEnabled == DataStoreManager.TRUE) Color.Transparent else background.value,
                    disabledContainerColor = if (isLiquidGlassEnabled == DataStoreManager.TRUE) Color.Transparent else background.value,
                ),
            modifier =
                modifier
                    .pixelTapScale(miniInteraction, pressedScale = 0.97f, hoveredScale = 1.01f)
                    .then(
                        if (isLiquidGlassEnabled == DataStoreManager.TRUE) {
                            Modifier.liquidGlass(backdrop, layer, luminanceAnimation.value, RoundedCornerShape(16.dp))
                        } else {
                            Modifier
                        },
                    ).then(
                        Modifier
                            .clip(miniPlayerShape)
                            .graphicsLayer {
                                val y = offsetY.value
                                translationY = y
                                if (y > 0f) {
                                    alpha = (1f - (y / 140f)).coerceIn(0.45f, 1f)
                                }
                            }
                            .combinedClickable(
                                interactionSource = miniInteraction,
                                indication = LocalIndication.current,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onClick()
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    isIslandExpanded = true
                                },
                            ).pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                    },
                                    onVerticalDrag = { change: PointerInputChange, dragAmount: Float ->
                                        change.consume()
                                        val nextY = (offsetY.value + dragAmount * 1.15f).coerceIn(-96f, 110f)
                                        coroutineScope.launch {
                                            offsetY.snapTo(nextY)
                                        }
                                    },
                                    onDragCancel = {
                                        coroutineScope.launch {
                                            offsetY.animateTo(0f, PixelMotion.SpringSnappy)
                                        }
                                    },
                                    onDragEnd = {
                                        coroutineScope.launch {
                                            val y = offsetY.value
                                            when {
                                                y > 68f -> {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onClose()
                                                }
                                                y < -52f -> {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onClick()
                                                }
                                            }
                                            offsetY.animateTo(0f, PixelMotion.SpringSnappy)
                                        }
                                    },
                                )
                            },
                    ),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isUltraCompact = maxWidth < 252.dp
                val isCompact = maxWidth < 292.dp
                val outerPad = if (isCompact) 6.dp else 8.dp
                val midGap = if (isCompact) 8.dp else 10.dp
                val btnGap = if (isCompact) 6.dp else 15.dp
                val heartSize = if (isCompact) 26 else 30
                val playSize = if (isCompact) 42.dp else 48.dp

                val resolvedTitle =
                    nowPlayingScreenData.nowPlayingTitle.takeIf { it.isNotBlank() }
                        ?: songEntity?.title.orEmpty()
                val resolvedArtist =
                    nowPlayingScreenData.artistName.takeIf { it.isNotBlank() }
                        ?: songEntity?.artistName?.connectArtists().orEmpty()
                val resolvedExplicit = nowPlayingScreenData.isExplicit || (songEntity?.isExplicit == true)
                val metaKey =
                    songEntity?.videoId?.takeIf { it.isNotBlank() }
                        ?: "$resolvedTitle|$resolvedArtist"

                val titleStyle =
                    typo().labelSmall.copy(
                        fontSize = if (isCompact) 13.sp else 14.sp,
                        lineHeight = if (isCompact) 16.sp else 18.sp,
                        lineHeightStyle =
                            LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.Both,
                            ),
                    )
                val subtitleStyle =
                    typo().bodySmall.copy(
                        fontSize = if (isCompact) 10.5.sp else 11.sp,
                        lineHeight = 14.sp,
                        lineHeightStyle =
                            LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.Both,
                            ),
                    )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxSize(),
                ) {
                    Spacer(modifier = Modifier.width(outerPad))
                    Box(modifier = Modifier.weight(1F).fillMaxHeight()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val x = offsetX.value
                                        translationX = x
                                        alpha = (1f - (kotlin.math.abs(x) / 240f)).coerceIn(0.55f, 1f)
                                    }
                                    .pointerInput(Unit) {
                                        detectHorizontalDragGestures(
                                            onDragStart = {
                                            },
                                            onHorizontalDrag = {
                                                change: PointerInputChange,
                                                dragAmount: Float,
                                                ->
                                                change.consume()
                                                val nextX = (offsetX.value + dragAmount * 1.25f).coerceIn(-180f, 180f)
                                                coroutineScope.launch {
                                                    offsetX.snapTo(nextX)
                                                }
                                            },
                                            onDragCancel = {
                                                coroutineScope.launch {
                                                    offsetX.animateTo(0f, PixelMotion.SpringSnappy)
                                                }
                                            },
                                            onDragEnd = {
                                                coroutineScope.launch {
                                                    val x = offsetX.value
                                                    if (x > 105f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        sharedViewModel.onUIEvent(UIEvent.SkipToPrevious)
                                                    } else if (x < -105f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        sharedViewModel.onUIEvent(UIEvent.Next)
                                                    }
                                                    offsetX.animateTo(0f, PixelMotion.SpringSnappy)
                                                }
                                            },
                                        )
                                    },
                        ) {
                            val platformContext = LocalPlatformContext.current
                            val miniThumb =
                                upgradeArtworkUrl(
                                    nowPlayingScreenData.thumbnailURL?.takeIf { it.isNotBlank() }
                                        ?: songEntity?.thumbnails,
                                )
                            val miniThumbRequest =
                                remember(miniThumb, platformContext) {
                                    ImageRequest
                                        .Builder(platformContext)
                                        .data(miniThumb)
                                        .crossfade(false)
                                        .build()
                                }
                            AsyncImage(
                                model = miniThumbRequest,
                                placeholder = rememberHolderPainter(),
                                error = rememberHolderPainter(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                onSuccess = {
                                    bitmap =
                                        it.result.image.toImageBitmap()
                                },
                                modifier =
                                    Modifier
                                        .size(if (isUltraCompact) 36.dp else 40.dp)
                                        .align(Alignment.CenterVertically)
                                        .clip(
                                            RoundedCornerShape(6.dp),
                                        ),
                            )
                            Spacer(modifier = Modifier.width(midGap))
                            AnimatedContent(
                                targetState =
                                    Triple(resolvedTitle, resolvedArtist, resolvedExplicit) to metaKey,
                                contentKey = { it.second },
                                modifier = Modifier.weight(1F).fillMaxHeight(),
                                contentAlignment = Alignment.CenterStart,
                                transitionSpec = {
                                    PixelMotion.trackChangeTransition(forward = true)
                                },
                                label = "miniPlayerTrackMeta",
                            ) { (meta, _) ->
                                val (titleText, artistText, isExplicitTrack) = meta
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = titleText,
                                            style = titleStyle,
                                            color = textColor,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier =
                                                Modifier
                                                    .weight(1f)
                                                    .basicMarquee(
                                                        iterations = Int.MAX_VALUE,
                                                        animationMode = MarqueeAnimationMode.Immediately,
                                                    ),
                                        )
                                        if (!isUltraCompact) {
                                            Spacer(Modifier.width(4.dp))
                                            MiniLiveEqualizer(isPlaying = isPlaying, tint = textColor)
                                        }
                                        if (!isCompact && audioQualityLabel != null) {
                                            Spacer(Modifier.width(4.dp))
                                            QualityBadge(label = audioQualityLabel, tint = textColor)
                                        }
                                    }
                                    MiniPlayerSubtitleTicker(
                                        artistText = artistText,
                                        isExplicit = isExplicitTrack,
                                        showLyricsTicker = showLyricsTicker,
                                        lyricIndex = lyricIndex,
                                        timelineFlow = timelineFlow,
                                        subtitleStyle = subtitleStyle,
                                        textColor = textColor,
                                        isDarkTheme = isDarkTheme,
                                        onToggleLyricsTicker = { showLyricsTicker = !showLyricsTicker },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(btnGap))
                    HeartCheckBox(checked = liked, size = heartSize, tint = textColor) {
                        sharedViewModel.onUIEvent(UIEvent.ToggleLike)
                    }
                    Spacer(modifier = Modifier.width(btnGap))
                    PlayPauseButton(isPlaying = isPlaying, modifier = Modifier.size(playSize), tint = textColor) {
                        sharedViewModel.onUIEvent(UIEvent.PlayPause)
                    }

                    Spacer(modifier = Modifier.width(outerPad))
                }
                Box(
                    modifier =
                        Modifier
                            .wrapContentSize(Alignment.Center)
                            .padding(
                                horizontal = 10.dp,
                            ).align(Alignment.BottomCenter),
                ) {
                    MiniPlayerMobileProgressBar(
                        timelineFlow = timelineFlow,
                        textColor = textColor,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(
                                    color = Color.Transparent,
                                    shape = RoundedCornerShape(4.dp),
                                ),
                    )
                }
            }
        }
    } else {
        // Desktop bottom bar surface follows the theme (haze over content), so text and controls
        // use the theme foreground token instead of the artwork-luminance colour.
        val textColor = MaterialTheme.colorScheme.onBackground

        // Crossfade cue: a label on the artist line, nothing on the bar itself. The Now Playing
        // screen cycles the track through hues for this, which on a 2dp hairline reads as a
        // rendering fault rather than as a transition.
        // Head of the highlight that travels through the "Crossfading" label, 0..1. Runs
        // unconditionally: putting it behind the crossfade check would restart the animation from
        // zero each time the label appears, so the sweep would jump rather than continue.

        val progressColor = textColor

        var isSliding by rememberSaveable {
            mutableStateOf(false)
        }
        var showQueueBottomSheet by rememberSaveable {
            mutableStateOf(false)
        }
        if (showQueueBottomSheet) {
            QueueBottomSheet(
                onDismiss = {
                    showQueueBottomSheet = false
                },
            )
        }
        if (isIslandExpanded) {
            DynamicIslandOverlay(
                songEntity = songEntity,
                fallbackTitle = nowPlayingScreenData.nowPlayingTitle,
                fallbackArtist = nowPlayingScreenData.artistName,
                artworkUrl =
                    upgradeArtworkUrl(
                        nowPlayingScreenData.thumbnailURL?.takeIf { it.isNotBlank() }
                            ?: songEntity?.thumbnails,
                    ),
                isPlaying = isPlaying,
                liked = liked,
                timelineFlow = timelineFlow,
                volume = controllerState.volume,
                audioQualityLabel = audioQualityLabel,
                lyricIndex = lyricIndex,
                sharedViewModel = sharedViewModel,
                onOpenFullPlayer = onClick,
                onDismiss = { isIslandExpanded = false },
            )
        }
        // Apple Music-style floating capsule: transport on the left, the track and its slim
        // progress slider in the middle, the action cluster on the right. Size and placement come
        // from the caller (App.kt), so the capsule keeps a fixed width and floats over content.
        // Always liquid glass, not gated on the setting: the capsule IS the glass shape here, and
        // falling back to a haze blur gives a dark smear instead of a floating pill.
        val capsuleShape = RoundedCornerShape(50)
        val density = LocalDensity.current
        val capsuleInteraction = remember { MutableInteractionSource() }
        val desktopHaptic = LocalHapticFeedback.current
        Box(
            modifier
                .pixelTapScale(capsuleInteraction, pressedScale = 0.975f, hoveredScale = 1.015f)
                .liquidGlass(backdrop, layer, luminanceAnimation.value, capsuleShape, blurScale = 1.2f)
                .clip(capsuleShape)
                .combinedClickable(
                    interactionSource = capsuleInteraction,
                    indication = LocalIndication.current,
                    onClick = {
                        desktopHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                    onLongClick = {
                        desktopHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isIslandExpanded = true
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                Modifier
                    .fillMaxHeight()
                    // No vertical padding: the progress line is bottom-aligned inside its own 16dp
                    // touch box, so the line already floats 8dp above whatever the bottom edge is.
                    // Padding on top of that pushed it back up against the artwork. Everything else
                    // in this row is centred, so losing the inset costs them nothing.
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // PlayerControlLayout is a fillMaxWidth Row with SpaceEvenly and weight(1f) on every
                // button, so it consumes whatever width it is handed. The old layout kept it in check
                // with Column(width = 600.dp); inside a capsule it must be boxed to a fixed width or
                // it spreads across the whole bar and pushes the other two clusters out of view.
                Box(Modifier.width(200.dp)) {
                    PlayerControlLayout(
                        controllerState,
                        isSmallSize = true,
                        plainPlayPause = true,
                        horizontalPadding = 0.dp,
                        // Dark keeps the familiar seed; light needs the darker seed-derived
                        // primary or the active state washes out on the light glass.
                        activeColor = if (isDarkTheme) com.pulse.music.ui.theme.seed else MaterialTheme.colorScheme.primary,
                        contentColor = textColor,
                    ) {
                        sharedViewModel.onUIEvent(it)
                    }
                }
                VerticalDivider(
                    modifier = Modifier.height(28.dp).padding(horizontal = 14.dp),
                    color = textColor.copy(alpha = 0.2f),
                )
                // The whole track cluster is the hover target, not the progress line itself:
                // pointing anywhere near the title thickens the slider and reveals the
                // timestamps, so a 2dp line never has to be hit precisely. Apple hides the
                // times behind a much smaller hover area and it is the single most complained
                // about part of their Tahoe player.
                val trackInteraction = remember { MutableInteractionSource() }
                val isTrackHovered by trackInteraction.collectIsHoveredAsState()
                val showScrubber = isTrackHovered || isSliding
                // A Box, not a Column: the [artwork -> text] content is centred on the capsule's own
                // vertical axis and the progress line hangs off the bottom edge. Stacking them in a
                // Column instead centres the PAIR, which pushes the content above the axis by half
                // the slider's height. Across the 60dp capsule that lands the ~33dp content at 13-46
                // and the line at 52, clear of the content by ~6dp. The old stacked layout could not
                // fit its 56dp of children in a padded 52dp box at all, and overlapped by 4dp.
                Box(
                    modifier =
                        Modifier
                            .width(300.dp)
                            .fillMaxHeight()
                            .hoverable(trackInteraction),
                ) {
                    // Trim.Both + Alignment.Center: the app font carries most of its slack under
                    // the baseline, so glyphs ride low inside their own line box — the box was
                    // centred all along, the DIGITS were not. This centres and hugs the glyphs.
                    val scrubberDigits =
                        typo().bodySmall.copy(
                            lineHeight = 11.sp,
                            lineHeightStyle =
                                LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.Both,
                                ),
                        )
                    // Hovering swaps the WHOLE content block — artwork included — out for the
                    // timestamps, the way Apple's capsule does. The two cross-fade through alpha
                    // rather than AnimatedVisibility, because an alpha of 0 is still MEASURED: the
                    // content keeps donating its height, so nothing around it reflows as the pointer
                    // arrives, and the swap area needs no hardcoded height.
                    val infoAlpha by animateFloatAsState(
                        targetValue = if (showScrubber) 0f else 1f,
                        animationSpec = tween(200),
                        label = "CapsuleInfoAlpha",
                    )
                    Row(
                        modifier =
                            Modifier
                                .align(Alignment.Center)
                                .graphicsLayer { alpha = infoAlpha },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val desktopPlatformContext = LocalPlatformContext.current
                        val desktopThumb =
                            upgradeArtworkUrl(
                                nowPlayingScreenData.thumbnailURL?.takeIf { it.isNotBlank() }
                                    ?: songEntity?.thumbnails,
                            )
                        val desktopThumbRequest =
                            remember(desktopThumb, desktopPlatformContext) {
                                ImageRequest
                                    .Builder(desktopPlatformContext)
                                    .data(desktopThumb)
                                    .crossfade(false)
                                    .build()
                            }
                        AsyncImage(
                            model = desktopThumbRequest,
                            placeholder = rememberHolderPainter(),
                            error = rememberHolderPainter(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                            onSuccess = {
                                bitmap =
                                    it.result.image.toImageBitmap()
                            },
                            // 32dp, not 40: the artwork is the tallest thing in the content row, so it
                            // sets the floor under the capsule's own height once the progress box is
                            // hung below it. At 40 the shortest capsule that still cleared the line
                            // was 72dp, which read as a slab rather than a floating pill.
                            modifier =
                                Modifier
                                    .size(32.dp)
                                    .clip(
                                        RoundedCornerShape(6.dp),
                                    ),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text =
                                        nowPlayingScreenData.nowPlayingTitle.takeIf { it.isNotBlank() }
                                            ?: songEntity?.title.orEmpty(),
                                    style =
                                        typo().labelSmall.copy(
                                            fontSize = 12.sp,
                                            lineHeight = 15.sp,
                                            lineHeightStyle =
                                                LineHeightStyle(
                                                    alignment = LineHeightStyle.Alignment.Center,
                                                    trim = LineHeightStyle.Trim.Both,
                                                ),
                                        ),
                                    color = textColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .basicMarquee(
                                                iterations = Int.MAX_VALUE,
                                                animationMode = MarqueeAnimationMode.Immediately,
                                            ),
                                )
                                Spacer(Modifier.width(6.dp))
                                MiniLiveEqualizer(isPlaying = controllerState.isPlaying, tint = textColor)
                                if (audioQualityLabel != null) {
                                    Spacer(Modifier.width(6.dp))
                                    QualityBadge(label = audioQualityLabel, tint = textColor)
                                }
                            }
                            val desktopSubStyle =
                                typo().bodySmall.copy(
                                    lineHeight = 14.sp,
                                    lineHeightStyle =
                                        LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Center,
                                            trim = LineHeightStyle.Trim.Both,
                                        ),
                                )
                            val desktopArtistText =
                                nowPlayingScreenData.artistName.takeIf { it.isNotBlank() }
                                    ?: songEntity?.artistName?.connectArtists().orEmpty()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                MiniPlayerSubtitleTicker(
                                    artistText = desktopArtistText,
                                    isExplicit = songEntity?.isExplicit == true,
                                    showLyricsTicker = showLyricsTicker,
                                    lyricIndex = lyricIndex,
                                    timelineFlow = timelineFlow,
                                    subtitleStyle = desktopSubStyle,
                                    textColor = textColor,
                                    isDarkTheme = isDarkTheme,
                                    onToggleLyricsTicker = { showLyricsTicker = !showLyricsTicker },
                                    modifier = Modifier.weight(1f),
                                )
                                MiniPlayerCrossfadeStatus(
                                    timelineFlow = timelineFlow,
                                    textColor = textColor,
                                )
                            }
                        }
                    }
                    MiniPlayerDesktopProgressArea(
                        timelineFlow = timelineFlow,
                        infoAlpha = infoAlpha,
                        showScrubber = showScrubber,
                        isSliding = isSliding,
                        onSlidingChange = { isSliding = it },
                        scrubberDigits = scrubberDigits,
                        textColor = textColor,
                        progressColor = progressColor,
                        onSeek = { targetPercent ->
                            sharedViewModel.onUIEvent(UIEvent.UpdateProgress(targetPercent))
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                VerticalDivider(
                    modifier = Modifier.height(28.dp).padding(horizontal = 14.dp),
                    color = textColor.copy(alpha = 0.2f),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 40dp cell to sit on the IconButton grid, and size 32 on purpose:
                    // HeartCheckBox pads 4dp per side internally, so 32 yields the same 24dp
                    // glyph the neighbouring icons draw at — 26 left an 18dp heart that read
                    // as extra padding around a smaller icon.
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        HeartCheckBox(checked = controllerState.isLiked, size = 32) {
                            sharedViewModel.onUIEvent(UIEvent.ToggleLike)
                        }
                    }
                    IconButton(
                        onClick = {
                            showQueueBottomSheet = true
                        },
                    ) {
                        Icon(
                            imageVector = PulseIcons.QueueMusic,
                            tint = textColor,
                            contentDescription = "",
                        )
                    }
                    // Desktop mini player button (JVM only)
                    if (getPlatform() == Platform.Desktop) {
                        IconButton(onClick = { toggleMiniPlayer() }) {
                            Icon(
                                imageVector = PulseIcons.PictureInPictureAlt,
                                tint = textColor,
                                contentDescription = "Mini Player",
                            )
                        }
                    }
                    var isVolumeSliding by rememberSaveable {
                        mutableStateOf(false)
                    }
                    var volumeValue by rememberSaveable {
                        mutableFloatStateOf(0f)
                    }
                    LaunchedEffect(key1 = controllerState, key2 = isVolumeSliding) {
                        if (!isVolumeSliding) {
                            volumeValue = controllerState.volume
                        }
                    }
                    // Remembers the level to come back to when unmuting, so the button restores
                    // what the user was listening at instead of jumping to full volume.
                    // Starting muted leaves nothing to restore, so full volume stays the fallback.
                    var previousVolumeValue by rememberSaveable {
                        mutableFloatStateOf(controllerState.volume.takeIf { it > 0f } ?: 1f)
                    }
                    LaunchedEffect(controllerState.volume) {
                        if (controllerState.volume > 0f) {
                            previousVolumeValue = controllerState.volume
                        }
                    }
                    // Vertical volume popup anchored on the speaker icon, the way a context menu
                    // opens: a Popup draws outside the capsule's bounds, so the capsule keeps its
                    // width instead of expanding sideways as it used to. `hoverable` sits on the
                    // anchor Box AND on the popup body, otherwise the popup closes the moment the
                    // pointer leaves the icon and the slider becomes impossible to reach.
                    val volumeInteraction = remember { MutableInteractionSource() }
                    val isVolumeHovered by volumeInteraction.collectIsHoveredAsState()
                    val popupInteraction = remember { MutableInteractionSource() }
                    val isPopupHovered by popupInteraction.collectIsHoveredAsState()
                    Box(modifier = Modifier.hoverable(volumeInteraction)) {
                        IconButton(
                            onClick = {
                                // Toggle mute/unmute
                                if (controllerState.volume > 0f) {
                                    sharedViewModel.onUIEvent(UIEvent.UpdateVolume(0f))
                                } else {
                                    sharedViewModel.onUIEvent(
                                        UIEvent.UpdateVolume(previousVolumeValue.coerceIn(0.1f, 1f)),
                                    )
                                }
                            },
                        ) {
                            Icon(
                                imageVector =
                                    if (controllerState.volume > 0f) {
                                        PulseIcons.VolumeUp
                                    } else {
                                        PulseIcons.VolumeOff
                                    },
                                tint = textColor,
                                contentDescription = if (controllerState.volume > 0f) "Mute" else "Unmute",
                            )
                        }
                        // Releasing the mouse above the popup — which is what happens when you drag
                        // the thumb to the top — drops the hover and `isVolumeSliding` in the same
                        // frame, so the popup used to vanish right under the user's hand. Hold it
                        // open for a beat instead: moving back in cancels this effect before the
                        // delay elapses, so the popup stays.
                        var isVolumePopupVisible by remember { mutableStateOf(false) }
                        LaunchedEffect(isVolumeHovered, isPopupHovered, isVolumeSliding) {
                            if (isVolumeHovered || isPopupHovered || isVolumeSliding) {
                                isVolumePopupVisible = true
                            } else {
                                delay(400)
                                isVolumePopupVisible = false
                            }
                        }
                        if (isVolumePopupVisible) {
                            Popup(
                                alignment = Alignment.TopCenter,
                                offset = IntOffset(0, with(density) { -(VOLUME_POPUP_HEIGHT + 4.dp).roundToPx() }),
                            ) {
                                Column(
                                    modifier =
                                        Modifier
                                            .hoverable(popupInteraction)
                                            .width(44.dp)
                                            .height(VOLUME_POPUP_HEIGHT)
                                            .clip(RoundedCornerShape(14.dp))
                                            // Theme surface, not `background` — that one animates to the
                                            // artwork's palette colour, which turned the popup olive green
                                            // for one cover and pink for the next.
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f))
                                            .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = (volumeValue * 100).roundToInt().toString(),
                                        style = typo().bodySmall,
                                        color = textColor.copy(alpha = 0.7f),
                                        maxLines = 1,
                                    )
                                    // Weighted box: whatever height is left after the label and the icon, the slider
                                    // centres inside it. A fixed-height popup used to overflow — 96dp of slider plus
                                    // label, icon, spacing and padding came to 164dp in a 148dp popup, so the icon
                                    // was swallowed and the track sat glued to the bottom edge.
                                    Box(
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                                            // A vertical Slider is a horizontal one rotated a quarter
                                            // turn: graphicsLayer rotates the drawing AND the pointer
                                            // input, so drag direction follows the visual.
                                            Slider(
                                                value = volumeValue,
                                                onValueChangeFinished = {
                                                    isVolumeSliding = false
                                                    sharedViewModel.onUIEvent(
                                                        UIEvent.UpdateVolume(volumeValue.coerceIn(0f, 1f)),
                                                    )
                                                },
                                                onValueChange = {
                                                    isVolumeSliding = true
                                                    volumeValue = it
                                                },
                                                valueRange = 0f..1f,
                                                modifier =
                                                    Modifier
                                                        .graphicsLayer {
                                                            // transformOrigin(0, 0) and place(-width, 0) below are
                                                            // a pair — they only work together. Dropping the origin
                                                            // and centring the rotation leaves the slider drawn
                                                            // outside its own node, where the popup's clip() eats
                                                            // it and nothing shows at all.
                                                            rotationZ = 270f
                                                            transformOrigin = TransformOrigin(0f, 0f)
                                                        }.layout { measurable, constraints ->
                                                            val placeable =
                                                                measurable.measure(
                                                                    Constraints(
                                                                        minWidth = constraints.minHeight,
                                                                        maxWidth = constraints.maxHeight,
                                                                        minHeight = constraints.minWidth,
                                                                        maxHeight = constraints.maxWidth,
                                                                    ),
                                                                )
                                                            layout(placeable.height, placeable.width) {
                                                                placeable.place(-placeable.width, 0)
                                                            }
                                                        }.width(VOLUME_SLIDER_LENGTH),
                                                track = { sliderState ->
                                                    SliderDefaults.Track(
                                                        modifier =
                                                            Modifier
                                                                .height(4.dp),
                                                        enabled = true,
                                                        sliderState = sliderState,
                                                        colors =
                                                            SliderDefaults.colors().copy(
                                                                thumbColor = textColor,
                                                                activeTrackColor = textColor,
                                                                inactiveTrackColor = textColor.copy(alpha = 0.3f),
                                                            ),
                                                        thumbTrackGapSize = 0.dp,
                                                        drawTick = { _, _ -> },
                                                        drawStopIndicator = null,
                                                    )
                                                },
                                                thumb = {
                                                    // No thumb: it never sat visually centred on the rotated track, and the
                                                    // slider drags the same without one — the active/inactive split marks the level.
                                                    Spacer(Modifier.size(0.dp))
                                                },
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector =
                                            if (controllerState.volume > 0f) {
                                                PulseIcons.VolumeUp
                                            } else {
                                                PulseIcons.VolumeOff
                                            },
                                        tint = textColor.copy(alpha = 0.7f),
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = { onClose() }) {
                        Icon(PulseIcons.Close, "", tint = textColor)
                    }
                }
            }
        }
    }
}

private val VOLUME_POPUP_HEIGHT = 180.dp
private val VOLUME_SLIDER_LENGTH = 96.dp

/**
 * The capsule player's progress bar: a real [Slider] so it can be dragged, drawn over a
 * buffered-position indicator. [trackHeight] and [thumbSize] are what make it read as a
 * hairline at rest and as a scrubber on hover — pass `thumbSize = 0.dp` to hide the thumb
 * without losing the drag target, which stays the full 16dp row height either way.
 */
@Composable
private fun CapsuleProgress(
    sliderValue: Float,
    loading: Boolean,
    trackHeight: Dp,
    thumbSize: Dp,
    textColor: Color,
    progressColor: Color,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.height(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            // Buffering turns the track into an indeterminate sweep, the same language NowPlaying's
            // scrubber uses. It REPLACES the slider rather than sitting under it: a
            // LinearProgressIndicator underneath was tried here once and removed, because the Slider
            // reserves room for its thumb at both ends while the indicator runs edge to edge, and
            // the two tracks were visibly different lengths. Only one is ever on screen.
            //
            // Nothing here is gated on the platform — CapsuleProgress is only ever built by the
            // Desktop arm of MiniPlayer. The Android arm swaps its play/pause button for a spinner
            // instead, and reads the same `loading` flag to do it.
            Crossfade(targetState = loading, label = "capsuleProgress") { isLoading ->
                // Both branches are boxed to the full height and centred, so the Crossfade's own
                // Box never changes size. Its default alignment is TopStart and it measures to the
                // tallest child currently visible — with a 2dp indicator against a Slider that is
                // taller, the bar pins to the top of the box mid-transition and then drops to the
                // middle when the Slider leaves composition. It reads as the track falling in.
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (isLoading) {
                        ExpressiveIndeterminateWavyBar(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(maxOf(trackHeight, 4.dp)),
                            // The capsule's own colours, not NowPlaying's hardcoded greys: this track
                            // sits on liquid glass whose tone follows the artwork behind it.
                            color = progressColor,
                            trackColor = textColor.copy(alpha = 0.25f),
                        )
                    } else {
                        Slider(
                            // Fraction, not 0..100 — see the note in NowPlayingScreen: material3 alpha25
                            // drops valueRange on its binary-compatibility overload.
                            value = sliderValue / 100f,
                            onValueChange = onValueChange,
                            onValueChangeFinished = onValueChangeFinished,
                            modifier = Modifier.fillMaxWidth(),
                            track = { sliderState ->
                                SliderDefaults.Track(
                                    modifier = Modifier.height(trackHeight),
                                    enabled = true,
                                    sliderState = sliderState,
                                    colors =
                                        SliderDefaults.colors().copy(
                                            thumbColor = progressColor,
                                            activeTrackColor = progressColor,
                                            inactiveTrackColor = textColor.copy(alpha = 0.25f),
                                        ),
                                    thumbTrackGapSize = 0.dp,
                                    drawTick = { _, _ -> },
                                    drawStopIndicator = null,
                                )
                            },
                            thumb = {
                                if (thumbSize > 0.dp) {
                                    SliderDefaults.Thumb(
                                        modifier = Modifier.size(thumbSize),
                                        thumbSize = DpSize(thumbSize, thumbSize),
                                        interactionSource = remember { MutableInteractionSource() },
                                        colors =
                                            SliderDefaults.colors().copy(
                                                thumbColor = progressColor,
                                                activeTrackColor = progressColor,
                                                inactiveTrackColor = textColor.copy(alpha = 0.25f),
                                            ),
                                        enabled = true,
                                    )
                                } else {
                                    Spacer(Modifier.size(0.dp))
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CrossfadingShimmerLabel(
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    if (com.pulse.music.ui.theme.rememberReducedMotion()) {
        Text(
            text = " · " + stringResource(Res.string.crossfading),
            style = typo().bodySmall.copy(color = textColor.copy(alpha = 0.85f)),
            maxLines = 1,
            modifier = modifier,
        )
        return
    }
    val sweepTransition = rememberInfiniteTransition(label = "miniPlayerCrossfadeSweep")
    val crossfadeSweep by sweepTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
        label = "miniPlayerSweepHead",
    )
    val shimmerSpan = 140f
    val shimmerHead = crossfadeSweep * (shimmerSpan * 3f) - shimmerSpan
    Text(
        text = " · " + stringResource(Res.string.crossfading),
        style =
            typo().bodySmall.copy(
                brush =
                    Brush.horizontalGradient(
                        0f to textColor.copy(alpha = 0.45f),
                        0.5f to Color.White,
                        1f to textColor.copy(alpha = 0.45f),
                        startX = shimmerHead,
                        endX = shimmerHead + shimmerSpan,
                        tileMode = TileMode.Clamp,
                    ),
            ),
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
fun MiniLiveEqualizer(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    if (!isPlaying || com.pulse.music.ui.theme.rememberReducedMotion()) {
        Canvas(modifier = modifier.size(13.dp, 13.dp)) {
            val barW = 2.5.dp.toPx()
            val space = 2.dp.toPx()
            val corner = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            val staticH = 3.dp.toPx()
            for (i in 0..2) {
                val x = i * (barW + space)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(x, size.height - staticH),
                    size = Size(barW, staticH),
                    cornerRadius = corner,
                )
            }
        }
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "miniEqualizer")
    val h1 by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(420, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "eqBar1",
    )
    val h2 by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.3f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(330, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "eqBar2",
    )
    val h3 by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(510, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "eqBar3",
    )

    Canvas(modifier = modifier.size(13.dp, 13.dp)) {
        val barW = 2.5.dp.toPx()
        val space = 2.dp.toPx()
        val corner = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        val minH = 3.dp.toPx()
        val heights = floatArrayOf(
            (h1 * size.height).coerceAtLeast(minH),
            (h2 * size.height).coerceAtLeast(minH),
            (h3 * size.height).coerceAtLeast(minH),
        )
        for (i in 0..2) {
            val x = i * (barW + space)
            val barH = heights[i]
            drawRoundRect(
                color = tint,
                topLeft = Offset(x, size.height - barH),
                size = Size(barW, barH),
                cornerRadius = corner,
            )
        }
    }
}

@Composable
fun QualityBadge(
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val isFlac = label.contains("flac", ignoreCase = true)
    val badgeColor = if (isFlac) Color(0xFFFFD700) else tint
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(4.dp))
                .background(if (isFlac) Color(0xFFFFD700).copy(alpha = 0.22f) else tint.copy(alpha = 0.15f))
                .padding(horizontal = 4.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = typo().labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
            color = badgeColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun DynamicIslandOverlay(
    songEntity: SongEntity?,
    fallbackTitle: String,
    fallbackArtist: String,
    artworkUrl: String?,
    isPlaying: Boolean,
    liked: Boolean,
    timelineFlow: StateFlow<TimeLine>,
    volume: Float,
    audioQualityLabel: String?,
    lyricIndex: TimedLyricIndex?,
    sharedViewModel: SharedViewModel,
    onOpenFullPlayer: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        val timelineState by timelineFlow.collectAsStateWithLifecycle()
        val currentLyricText = remember(lyricIndex, timelineState.current) {
            lyricIndex?.lineAt(timelineState.current)
        }
        val isDarkTheme = LocalIsDarkTheme.current
        val cardBg = if (isDarkTheme) Color(0xFF1E1E1E).copy(alpha = 0.96f) else Color(0xFFF7F7F7).copy(alpha = 0.96f)
        val contentColor = if (isDarkTheme) Color.White else Color.Black
        var isIslandSliding by remember { mutableStateOf(false) }
        var islandSliderValue by remember { mutableFloatStateOf(0f) }
        var islandVolumeValue by remember { mutableFloatStateOf(volume) }

        LaunchedEffect(timelineState, isIslandSliding) {
            if (!isIslandSliding) {
                islandSliderValue =
                    if (timelineState.total > 0L) {
                        (timelineState.current.toFloat() * 100f / timelineState.total.toFloat()).coerceIn(0f, 100f)
                    } else {
                        0f
                    }
            }
        }

        LaunchedEffect(volume) {
            islandVolumeValue = volume
        }

        Column(
            modifier =
                Modifier
                    .width(360.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(cardBg)
                    .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Top Island Pill Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MiniLiveEqualizer(isPlaying = isPlaying, tint = if (isDarkTheme) Color(0xFF64B5F6) else MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "DYNAMIC ISLAND",
                        style = typo().labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                        color = contentColor.copy(alpha = 0.8f),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (audioQualityLabel != null) {
                        QualityBadge(label = audioQualityLabel, tint = if (isDarkTheme) Color(0xFF81C784) else Color(0xFF2E7D32))
                        Spacer(Modifier.width(8.dp))
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = PulseIcons.Close,
                            contentDescription = "Close Island",
                            tint = contentColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 2. Artwork & Track Metadata (Tap to open full player)
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onOpenFullPlayer()
                            onDismiss()
                        }.padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model =
                        ImageRequest.Builder(LocalPlatformContext.current)
                            .data(artworkUrl ?: songEntity?.thumbnails)
                            .crossfade(400)
                            .build(),
                    placeholder = rememberHolderPainter(),
                    error = rememberHolderPainter(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(14.dp)),
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = (songEntity?.title?.takeIf { it.isNotBlank() } ?: fallbackTitle),
                        style = typo().titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = contentColor,
                        maxLines = 1,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .basicMarquee(iterations = Int.MAX_VALUE),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = (songEntity?.artistName?.connectArtists()?.takeIf { it.isNotBlank() } ?: fallbackArtist),
                        style = typo().bodyMedium,
                        color = contentColor.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 3. Live Synced Lyrics Ticker Box
            if (!currentLyricText.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(contentColor.copy(alpha = 0.08f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "♫  ",
                            style = typo().bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = currentLyricText,
                            style = typo().bodyMedium.copy(fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold),
                            color = contentColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 4. Progress Scrubber with Timestamps
            Slider(
                value = islandSliderValue / 100f,
                onValueChange = {
                    isIslandSliding = true
                    islandSliderValue = it * 100f
                },
                onValueChangeFinished = {
                    isIslandSliding = false
                    sharedViewModel.onUIEvent(UIEvent.UpdateProgress(islandSliderValue))
                },
                modifier = Modifier.fillMaxWidth().height(20.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDuration((timelineState.total * (islandSliderValue / 100f)).roundToLong()),
                    style = typo().bodySmall,
                    color = contentColor.copy(alpha = 0.6f),
                )
                Text(
                    text = "−" + formatDuration((timelineState.total * (1f - islandSliderValue / 100f)).roundToLong()),
                    style = typo().bodySmall,
                    color = contentColor.copy(alpha = 0.6f),
                )
            }

            Spacer(Modifier.height(12.dp))

            // 5. Interactive Playback Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { sharedViewModel.onUIEvent(UIEvent.Previous) },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = PulseIcons.SkipPrevious,
                        contentDescription = "Previous",
                        tint = contentColor,
                        modifier = Modifier.size(28.dp),
                    )
                }
                PlayPauseButton(
                    isPlaying = isPlaying,
                    modifier = Modifier.size(54.dp),
                    tint = contentColor,
                ) {
                    sharedViewModel.onUIEvent(UIEvent.PlayPause)
                }
                IconButton(
                    onClick = { sharedViewModel.onUIEvent(UIEvent.Next) },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = PulseIcons.SkipNext,
                        contentDescription = "Next",
                        tint = contentColor,
                        modifier = Modifier.size(28.dp),
                    )
                }
                HeartCheckBox(
                    checked = liked,
                    size = 32,
                    tint = contentColor,
                ) {
                    sharedViewModel.onUIEvent(UIEvent.ToggleLike)
                }
            }

            Spacer(Modifier.height(8.dp))

            // 6. Quick Volume Slider
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        val newVol = if (islandVolumeValue > 0f) 0f else 1f
                        islandVolumeValue = newVol
                        sharedViewModel.onUIEvent(UIEvent.UpdateVolume(newVol))
                    },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = if (islandVolumeValue > 0f) PulseIcons.VolumeUp else PulseIcons.VolumeOff,
                        contentDescription = "Volume",
                        tint = contentColor.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Slider(
                    value = islandVolumeValue,
                    onValueChange = {
                        islandVolumeValue = it
                        sharedViewModel.onUIEvent(UIEvent.UpdateVolume(it))
                    },
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                )
                Text(
                    text = "${(islandVolumeValue * 100).roundToInt()}%",
                    style = typo().bodySmall,
                    color = contentColor.copy(alpha = 0.7f),
                )
            }
        }
    }
}

private data class ParsedLyricLine(
    val startMs: Long,
    val endMs: Long,
    val cleanWords: String,
)

private class TimedLyricIndex(
    private val items: List<ParsedLyricLine>,
) {
    val isNotEmpty: Boolean get() = items.isNotEmpty()

    fun lineAt(positionMs: Long): String? {
        if (items.isEmpty()) return null
        var lo = 0
        var hi = items.lastIndex
        var upperBound = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (items[mid].startMs <= positionMs) {
                upperBound = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        if (upperBound < 0) return null
        for (i in upperBound downTo 0) {
            val item = items[i]
            if (positionMs <= item.endMs) {
                return item.cleanWords
            }
            if (positionMs - item.startMs > 30_000L) break
        }
        return items[upperBound].cleanWords
    }

    companion object {
        fun from(lines: List<Line>?): TimedLyricIndex? {
            if (lines.isNullOrEmpty()) return null
            val parsed =
                lines
                    .map { line ->
                        ParsedLyricLine(
                            startMs = line.startTimeMs.toLongOrNull() ?: 0L,
                            endMs = line.endTimeMs.toLongOrNull() ?: Long.MAX_VALUE,
                            cleanWords = line.words.stripRichSyncTimestamps(),
                        )
                    }.sortedBy { it.startMs }
            return TimedLyricIndex(parsed)
        }
    }
}

@Composable
private fun MiniPlayerSubtitleTicker(
    artistText: String,
    isExplicit: Boolean,
    showLyricsTicker: Boolean,
    lyricIndex: TimedLyricIndex?,
    timelineFlow: StateFlow<TimeLine>,
    subtitleStyle: TextStyle,
    textColor: Color,
    isDarkTheme: Boolean,
    onToggleLyricsTicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasSyncedLyrics = lyricIndex?.isNotEmpty == true
    val activeLyric by remember(timelineFlow, lyricIndex, showLyricsTicker) {
        if (showLyricsTicker && lyricIndex != null && lyricIndex.isNotEmpty) {
            timelineFlow
                .map { lyricIndex.lineAt(it.current) }
                .distinctUntilChanged()
        } else {
            kotlinx.coroutines.flow.flowOf(null)
        }
    }.collectAsStateWithLifecycle(initialValue = null)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier.clickable(enabled = hasSyncedLyrics) {
                onToggleLyricsTicker()
            },
    ) {
        AnimatedVisibility(visible = isExplicit) {
            ExplicitBadge(
                modifier =
                    Modifier
                        .size(14.dp)
                        .padding(end = 3.dp),
            )
        }
        val lyric = activeLyric
        if (showLyricsTicker && !lyric.isNullOrBlank()) {
            Text(
                text = "♫ $lyric",
                style = subtitleStyle.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                softWrap = false,
                color = if (isDarkTheme) Color(0xFF64B5F6) else MaterialTheme.colorScheme.primary,
                modifier =
                    Modifier
                        .weight(1f)
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            animationMode = MarqueeAnimationMode.Immediately,
                        ),
            )
        } else {
            Text(
                text = artistText,
                style = subtitleStyle,
                maxLines = 1,
                softWrap = false,
                color = textColor.copy(alpha = 0.78f),
                modifier =
                    Modifier
                        .weight(1f)
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            animationMode = MarqueeAnimationMode.Immediately,
                        ),
            )
        }
    }
}

@Composable
private fun MiniPlayerMobileProgressBar(
    timelineFlow: StateFlow<TimeLine>,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    val rawProgress by remember(timelineFlow) {
        timelineFlow
            .map { tl ->
                if (tl.total > 0L && tl.current >= 0L) {
                    (tl.current.toFloat() / tl.total.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
            }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = 0f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
        label = "miniPlayerMobileProgress",
    )
    ExpressiveWavyProgressBar(
        progress = { animatedProgress },
        modifier = modifier,
        color = textColor,
        trackColor = Color.Transparent,
        waveAmplitude = 0f,
    )
}

@Composable
private fun MiniPlayerCrossfadeStatus(
    timelineFlow: StateFlow<TimeLine>,
    textColor: Color,
) {
    val isCrossfading by remember(timelineFlow) {
        timelineFlow.map { it.isCrossfading }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    AnimatedVisibility(
        visible = isCrossfading,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        CrossfadingShimmerLabel(textColor = textColor)
    }
}

@Composable
private fun MiniPlayerDesktopProgressArea(
    timelineFlow: StateFlow<TimeLine>,
    infoAlpha: Float,
    showScrubber: Boolean,
    isSliding: Boolean,
    onSlidingChange: (Boolean) -> Unit,
    scrubberDigits: TextStyle,
    textColor: Color,
    progressColor: Color,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val timelineState by timelineFlow.collectAsStateWithLifecycle()
    var sliderValue by rememberSaveable { mutableFloatStateOf(0f) }

    LaunchedEffect(timelineFlow, isSliding) {
        if (!isSliding) {
            timelineFlow.collect { tl ->
                sliderValue =
                    if (tl.total > 0L) {
                        (tl.current.toFloat() * 100f / tl.total.toFloat()).coerceIn(0f, 100f)
                    } else {
                        0f
                    }
            }
        }
    }

    Box(modifier = modifier) {
        if (infoAlpha < 0.99f) {
            Row(
                modifier =
                    Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .graphicsLayer { alpha = 1f - infoAlpha },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDuration((timelineState.total * (sliderValue / 100f)).roundToLong()),
                    style = scrubberDigits,
                    color = textColor.copy(alpha = 0.7f),
                    maxLines = 1,
                )
                Text(
                    text =
                        "−" +
                            formatDuration(
                                (timelineState.total * (1f - sliderValue / 100f)).roundToLong(),
                            ),
                    style = scrubberDigits,
                    color = textColor.copy(alpha = 0.7f),
                    maxLines = 1,
                )
            }
        }
        CapsuleProgress(
            sliderValue = sliderValue,
            loading = timelineState.loading,
            trackHeight = if (showScrubber) 4.dp else 2.dp,
            thumbSize = 0.dp,
            textColor = textColor,
            progressColor = progressColor,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
            onValueChange = {
                onSlidingChange(true)
                sliderValue = it * 100f
            },
            onValueChangeFinished = {
                onSlidingChange(false)
                onSeek(sliderValue)
            },
        )
    }
}
