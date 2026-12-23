package com.pulse.music.ui.component

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Google Pixel / Material 3 Expressive motion tokens and tactile tap modifiers.
 *
 * All transforms use GPU-backed `graphicsLayer` properties (scale, alpha, translation)
 * so 60/120Hz animations never trigger relayout passes across Android or Desktop.
 */
object PixelMotion {
    // Standard Material 3 & BoardUI motion curves (strong deceleration, zero overshoot, fast exits)
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val BoardEaseOut = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val BoardModalEasing = CubicBezierEasing(0.32f, 0.72f, 0.0f, 1.0f)

    // Pixel Expressive & BoardUI Springs
    val SpringFast = spring<Float>(
        dampingRatio = 0.74f,
        stiffness = 1100f,
    )

    val SpringSnappy = spring<Float>(
        dampingRatio = 0.84f,
        stiffness = 520f,
    )

    val SpringDefault = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = 460f,
    )

    val SpringBouncy = spring<Float>(
        dampingRatio = 0.56f,
        stiffness = 520f,
    )

    val SpringGentle = spring<Float>(
        dampingRatio = 0.86f,
        stiffness = 280f,
    )

    val SpringEffects = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 1400f,
    )

    val SpringOffsetDefault = spring<IntOffset>(
        dampingRatio = 0.80f,
        stiffness = 440f,
    )

    val SpringOffsetFast = spring<IntOffset>(
        dampingRatio = 0.82f,
        stiffness = 820f,
    )

    val SpringSizeDefault = spring<IntSize>(
        dampingRatio = 0.80f,
        stiffness = 440f,
    )

    val SpringSizeFast = spring<IntSize>(
        dampingRatio = 0.82f,
        stiffness = 820f,
    )

    val SpringDpDefault = spring<Dp>(
        dampingRatio = 0.74f,
        stiffness = 480f,
    )

    val SpringDpBouncy = spring<Dp>(
        dampingRatio = 0.58f,
        stiffness = 500f,
    )

    // -------------------------------------------------------------------------
    // Pixel Navigation Screen Transitions
    // -------------------------------------------------------------------------

    /**
     * Pixel predictive-back / BoardUI Shared Axis X forward navigation enter.
     */
    fun sharedAxisForwardEnter(): EnterTransition =
        slideInHorizontally(
            animationSpec = tween(durationMillis = 200, easing = BoardEaseOut),
            initialOffsetX = { fullWidth -> (fullWidth * 0.06f).toInt() },
        ) + fadeIn(
            animationSpec = tween(durationMillis = 140, easing = BoardEaseOut),
        )

    /**
     * Pixel predictive-back / BoardUI Shared Axis X forward navigation exit.
     */
    fun sharedAxisForwardExit(): ExitTransition =
        slideOutHorizontally(
            animationSpec = tween(durationMillis = 140, easing = EmphasizedAccelerate),
            targetOffsetX = { fullWidth -> -(fullWidth * 0.04f).toInt() },
        ) + fadeOut(
            animationSpec = tween(durationMillis = 100, easing = EmphasizedAccelerate),
        )

    /**
     * Pixel predictive-back pop enter (incoming previous screen).
     */
    fun sharedAxisPopEnter(): EnterTransition =
        slideInHorizontally(
            animationSpec = tween(durationMillis = 190, easing = BoardEaseOut),
            initialOffsetX = { fullWidth -> -(fullWidth * 0.05f).toInt() },
        ) + fadeIn(
            animationSpec = tween(durationMillis = 130, easing = BoardEaseOut),
        )

    /**
     * Pixel predictive-back pop exit (leaving top screen slides cleanly right).
     */
    fun sharedAxisPopExit(): ExitTransition =
        slideOutHorizontally(
            animationSpec = tween(durationMillis = 150, easing = EmphasizedAccelerate),
            targetOffsetX = { fullWidth -> (fullWidth * 0.10f).toInt() },
        ) + fadeOut(
            animationSpec = tween(durationMillis = 100, easing = EmphasizedAccelerate),
        )

    /**
     * BoardUI / M3 Fade-Through for top-level bottom navigation & rail tabs.
     */
    fun fadeThroughEnter(): EnterTransition =
        fadeIn(
            animationSpec = tween(durationMillis = 150, easing = BoardEaseOut),
        ) + scaleIn(
            animationSpec = tween(durationMillis = 160, easing = BoardEaseOut),
            initialScale = 0.985f,
        )

    fun fadeThroughExit(): ExitTransition =
        fadeOut(
            animationSpec = tween(durationMillis = 85, easing = EmphasizedAccelerate),
        )

    /**
     * Vertical Shared Axis Y expand (for Fullscreen player, Wrapped, modal sheets).
     */
    fun verticalExpandEnter(): EnterTransition =
        slideInVertically(
            animationSpec = tween(durationMillis = 230, easing = BoardModalEasing),
            initialOffsetY = { fullHeight -> (fullHeight * 0.08f).toInt() },
        ) + scaleIn(
            animationSpec = tween(durationMillis = 230, easing = BoardModalEasing),
            initialScale = 0.96f,
            transformOrigin = TransformOrigin(0.5f, 0.7f),
        ) + fadeIn(
            animationSpec = tween(durationMillis = 150, easing = BoardModalEasing),
        )

    fun verticalExpandExit(): ExitTransition =
        slideOutVertically(
            animationSpec = tween(durationMillis = 165, easing = EmphasizedAccelerate),
            targetOffsetY = { fullHeight -> (fullHeight * 0.08f).toInt() },
        ) + scaleOut(
            animationSpec = tween(durationMillis = 165, easing = EmphasizedAccelerate),
            targetScale = 0.96f,
            transformOrigin = TransformOrigin(0.5f, 0.7f),
        ) + fadeOut(
            animationSpec = tween(durationMillis = 110, easing = EmphasizedAccelerate),
        )

    /**
     * Pixel Expressive icon toggle / morph content transform (Play/Pause, Repeat, Shuffle, Like).
     */
    fun iconMorphTransition(): ContentTransform =
        (
            fadeIn(tween(110, easing = EmphasizedDecelerate)) +
                scaleIn(spring(dampingRatio = 0.68f, stiffness = 1100f), initialScale = 0.72f)
        ).togetherWith(
            fadeOut(tween(80, easing = EmphasizedAccelerate)) +
                scaleOut(tween(85, easing = EmphasizedAccelerate), targetScale = 0.78f),
        )

    /**
     * Pixel Shared Axis Y track-info text transition (snappily slides/fades on song skip without text blur).
     */
    fun trackChangeTransition(forward: Boolean = true): ContentTransform {
        val dir = if (forward) 1 else -1
        return (
            slideInVertically(tween(150, easing = EmphasizedDecelerate)) { dir * (it / 3).coerceAtLeast(12) } +
                fadeIn(tween(130, easing = EmphasizedDecelerate))
        ).togetherWith(
            slideOutVertically(tween(110, easing = EmphasizedAccelerate)) { -dir * (it / 3).coerceAtLeast(12) } +
                fadeOut(tween(90, easing = EmphasizedAccelerate)),
        )
    }

    /**
     * Expressive Fade-Through transform for AnimatedContent containers (Search panes, tabs, states).
     */
    fun fadeThroughContentTransform(): ContentTransform =
        fadeThroughEnter().togetherWith(fadeThroughExit())
}

/**
 * Pixel tactile press & hover scale effect backed by [ModifierNodeElement] and [DrawModifierNode].
 *
 * Uses zero `Modifier.composed` allocations or per-item state subscriptions during scrolling;
 * animation coroutines run only while the individual node is actively touched or hovered.
 */
fun Modifier.pixelTapScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.95f,
    hoveredScale: Float = 1.015f,
    enabled: Boolean = true,
): Modifier =
    this.then(
        PixelTapScaleElement(
            interactionSource = interactionSource,
            pressedScale = pressedScale,
            hoveredScale = hoveredScale,
            enabled = enabled,
        ),
    )

private class PixelTapScaleElement(
    private val interactionSource: MutableInteractionSource,
    private val pressedScale: Float,
    private val hoveredScale: Float,
    private val enabled: Boolean,
) : ModifierNodeElement<PixelTapScaleNode>() {
    override fun create(): PixelTapScaleNode =
        PixelTapScaleNode(
            interactionSource = interactionSource,
            pressedScale = pressedScale,
            hoveredScale = hoveredScale,
            enabled = enabled,
        )

    override fun update(node: PixelTapScaleNode) {
        node.updateParams(interactionSource, pressedScale, hoveredScale, enabled)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "pixelTapScale"
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PixelTapScaleElement) return false
        return interactionSource === other.interactionSource &&
            pressedScale == other.pressedScale &&
            hoveredScale == other.hoveredScale &&
            enabled == other.enabled
    }

    override fun hashCode(): Int {
        var result = interactionSource.hashCode()
        result = 31 * result + pressedScale.hashCode()
        result = 31 * result + hoveredScale.hashCode()
        result = 31 * result + enabled.hashCode()
        return result
    }
}

private class PixelTapScaleNode(
    private var interactionSource: MutableInteractionSource,
    private var pressedScale: Float,
    private var hoveredScale: Float,
    private var enabled: Boolean,
) : Modifier.Node(),
    DrawModifierNode {
    private val scaleAnim = Animatable(1f)
    private var collectJob: Job? = null
    private var animJob: Job? = null

    override fun onAttach() {
        startCollecting()
    }

    override fun onDetach() {
        collectJob?.cancel()
        collectJob = null
        animJob?.cancel()
        animJob = null
    }

    fun updateParams(
        newSource: MutableInteractionSource,
        newPressedScale: Float,
        newHoveredScale: Float,
        newEnabled: Boolean,
    ) {
        val sourceChanged = interactionSource !== newSource
        interactionSource = newSource
        pressedScale = newPressedScale
        hoveredScale = newHoveredScale
        val enabledChanged = enabled != newEnabled
        enabled = newEnabled
        if (sourceChanged || enabledChanged) {
            if (isAttached) {
                startCollecting()
                if (!enabled) {
                    animateToScale(1f)
                }
            }
        }
    }

    private fun startCollecting() {
        collectJob?.cancel()
        collectJob =
            coroutineScope.launch {
                val activePresses = ArrayList<PressInteraction.Press>(2)
                var isHovered = false
                interactionSource.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> activePresses.add(interaction)
                        is PressInteraction.Release -> activePresses.remove(interaction.press)
                        is PressInteraction.Cancel -> activePresses.remove(interaction.press)
                        is HoverInteraction.Enter -> isHovered = true
                        is HoverInteraction.Exit -> isHovered = false
                    }
                    val target =
                        when {
                            !enabled -> 1f
                            activePresses.isNotEmpty() -> pressedScale
                            isHovered -> hoveredScale
                            else -> 1f
                        }
                    animateToScale(target)
                }
            }
    }

    private fun animateToScale(target: Float) {
        if (abs(scaleAnim.targetValue - target) < 0.0005f) return
        animJob?.cancel()
        animJob =
            coroutineScope.launch {
                scaleAnim.animateTo(target, PixelMotion.SpringFast)
            }
    }

    override fun ContentDrawScope.draw() {
        val s = scaleAnim.value
        if (s != 1f) {
            withTransform({
                scale(scaleX = s, scaleY = s, pivot = center)
            }) {
                this@draw.drawContent()
            }
        } else {
            drawContent()
        }
    }
}

/**
 * Standalone spring squish clickable modifier with Pixel micro-haptics, hover lift,
 * spring scale-down on tap, and Material 3 ripple.
 */
fun Modifier.pixelClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.955f,
    hoveredScale: Float = 1.015f,
    hapticOnTap: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    indication: Indication? = null,
    useDefaultIndication: Boolean = true,
    onClick: () -> Unit,
): Modifier =
    composed {
        val interactionSource = remember { MutableInteractionSource() }
        val haptic = LocalHapticFeedback.current
        val resolvedIndication = if (useDefaultIndication) (indication ?: LocalIndication.current) else indication

        this
            .pixelTapScale(
                interactionSource = interactionSource,
                pressedScale = pressedScale,
                hoveredScale = hoveredScale,
                enabled = enabled,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = resolvedIndication,
                enabled = enabled,
                onClickLabel = onClickLabel,
                role = role,
                onClick = {
                    if (hapticOnTap) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                },
            )
    }

/**
 * Combined clickable with Pixel spring squish on press, hover lift, and haptic feedback on click & long-click.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.pixelCombinedClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.955f,
    hoveredScale: Float = 1.015f,
    hapticOnTap: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    indication: Indication? = null,
    useDefaultIndication: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier =
    composed {
        val interactionSource = remember { MutableInteractionSource() }
        val haptic = LocalHapticFeedback.current
        val resolvedIndication = if (useDefaultIndication) (indication ?: LocalIndication.current) else indication

        this
            .pixelTapScale(
                interactionSource = interactionSource,
                pressedScale = pressedScale,
                hoveredScale = hoveredScale,
                enabled = enabled,
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = resolvedIndication,
                enabled = enabled,
                onClickLabel = onClickLabel,
                role = role,
                onLongClick =
                    onLongClick?.let { longClick ->
                        {
                            if (hapticOnTap) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            longClick()
                        }
                    },
                onDoubleClick = onDoubleClick,
                onClick = {
                    if (hapticOnTap) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                },
            )
    }

/**
 * Pixel Expressive corner-radius morphing clip driven by [interactionSource] press state
 * or [isActive] selection state (e.g., pill <-> soft squircle).
 */
fun Modifier.pixelMorphShape(
    interactionSource: MutableInteractionSource,
    defaultRadius: Dp = 16.dp,
    pressedRadius: Dp = 24.dp,
    activeRadius: Dp = pressedRadius,
    isActive: Boolean = false,
): Modifier =
    composed {
        val isPressed by interactionSource.collectIsPressedAsState()
        val targetRadius =
            when {
                isPressed -> pressedRadius
                isActive -> activeRadius
                else -> defaultRadius
            }
        val radius by animateDpAsState(
            targetValue = targetRadius,
            animationSpec = PixelMotion.SpringDpDefault,
            label = "pixelMorphRadius",
        )
        this.clip(RoundedCornerShape(radius))
    }

/**
 * Pixel M3 Expressive spring pop when a state value toggles or changes.
 * Ideal for Play/Pause, Like, Shuffle, Repeat, and Navigation tab icons.
 */
fun Modifier.pixelPopOnChange(
    triggerKey: Any?,
    peakScale: Float = 1.2f,
    onlyWhen: Boolean = true,
): Modifier =
    composed {
        val scale = remember { Animatable(1f) }
        val firstComposition = remember { booleanArrayOf(true) }
        LaunchedEffect(triggerKey) {
            if (firstComposition[0]) {
                firstComposition[0] = false
                return@LaunchedEffect
            }
            if (onlyWhen) {
                scale.snapTo(1f)
                scale.animateTo(
                    targetValue = peakScale,
                    animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing),
                )
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = PixelMotion.SpringBouncy,
                )
            }
        }
        this.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
    }

/**
 * Subtle staggered Pixel entrance animation when items first enter composition.
 * Uses GPU-only alpha, translationY, and micro-scale to stay silky-smooth at 120Hz.
 */
fun Modifier.pixelStaggerEntrance(
    index: Int = 0,
    key: Any? = Unit,
    maxStaggerIndex: Int = 8,
    staggerDelayMs: Int = 24,
    slideOffsetPx: Float = 26f,
    initialScale: Float = 0.96f,
): Modifier =
    composed {
        val alphaAnim = remember(key) { Animatable(0f) }
        val progressAnim = remember(key) { Animatable(0f) }

        LaunchedEffect(key) {
            val clampedIndex = index.coerceIn(0, maxStaggerIndex)
            if (clampedIndex > 0) {
                delay((clampedIndex * staggerDelayMs).toLong())
            }
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = PixelMotion.EmphasizedDecelerate),
            )
        }

        LaunchedEffect(key) {
            val clampedIndex = index.coerceIn(0, maxStaggerIndex)
            if (clampedIndex > 0) {
                delay((clampedIndex * staggerDelayMs).toLong())
            }
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = PixelMotion.SpringDefault,
            )
        }

        this.graphicsLayer {
            val p = progressAnim.value
            alpha = alphaAnim.value
            translationY = (1f - p) * slideOffsetPx
            val s = initialScale + (1f - initialScale) * p
            scaleX = s
            scaleY = s
        }
    }

/**
 * Google Pixel elastic edge-glide overscroll physics for vertical scrollable lists and grids.
 * Updates drag offsets synchronously without spawning per-pixel coroutines, freeing every frame
 * for smooth 60/120Hz scrolling.
 */
fun Modifier.pixelVerticalOverscroll(
    enabled: Boolean = true,
    maxStretchFraction: Float = 0.042f,
    maxTranslationPx: Float = 24f,
): Modifier =
    composed {
        if (!enabled) return@composed this
        var overscrollPx by remember { mutableFloatStateOf(0f) }
        val releaseAnim = remember { Animatable(0f) }
        var releaseJob: Job? by remember { androidx.compose.runtime.mutableStateOf(null) }
        val connection = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val cur = overscrollPx
                    if (source == NestedScrollSource.UserInput && cur != 0f) {
                        if ((cur > 0f && available.y < 0f) || (cur < 0f && available.y > 0f)) {
                            releaseJob?.cancel()
                            val next = cur + available.y * 0.45f
                            val clamped = if ((cur > 0f && next <= 0f) || (cur < 0f && next >= 0f)) 0f else next
                            val consumedY = (clamped - cur) / 0.45f
                            overscrollPx = clamped
                            return Offset(0f, consumedY)
                        }
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (source == NestedScrollSource.UserInput && abs(available.y) > 0.5f) {
                        releaseJob?.cancel()
                        val delta = available.y * 0.25f
                        overscrollPx = (overscrollPx + delta).coerceIn(-100f, 100f)
                    }
                    return Offset.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (overscrollPx != 0f || abs(available.y) > 260f) {
                        val impulse = (available.y * 0.01f).coerceIn(-44f, 44f)
                        val start = if (overscrollPx == 0f) impulse else overscrollPx
                        overscrollPx = start
                        releaseAnim.snapTo(start)
                        releaseAnim.animateTo(0f, PixelMotion.SpringBouncy) {
                            overscrollPx = value
                        }
                    }
                    return Velocity.Zero
                }
            }
        }
        this
            .nestedScroll(connection)
            .graphicsLayer {
                val v = overscrollPx
                if (v != 0f) {
                    translationY = (v / 100f) * maxTranslationPx
                }
            }
    }

/**
 * Zero-overhead passthrough preserved for source compatibility: avoids quadratic `layoutInfo` scans
 * per visible item during high-speed 60/120Hz scrolling.
 */
@Suppress("UNUSED_PARAMETER")
fun Modifier.pixelScrollScale(
    listState: LazyListState,
    key: Any,
    minScale: Float = 0.96f,
    minAlpha: Float = 0.88f,
): Modifier = this

/**
 * Zero-overhead passthrough preserved for source compatibility: avoids quadratic `layoutInfo` scans
 * per visible tile during high-speed grid scrolling.
 */
@Suppress("UNUSED_PARAMETER")
fun Modifier.pixelGridScrollScale(
    gridState: LazyGridState,
    key: Any,
    minScale: Float = 0.95f,
    minAlpha: Float = 0.88f,
): Modifier = this
