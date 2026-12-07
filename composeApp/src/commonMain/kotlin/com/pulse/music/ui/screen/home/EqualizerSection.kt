package com.pulse.music.ui.screen.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.music.ui.icon.Check
import com.pulse.music.ui.icon.KeyboardArrowDown
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.theme.PixelTypography
import com.pulse.music.ui.theme.typo
import com.pulse.music.viewModel.EQUALIZER_BAND_LABELS
import com.pulse.music.viewModel.SettingsViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.equalizer_autoeq
import pulsemusic.composeapp.generated.resources.equalizer_preamp
import pulsemusic.composeapp.generated.resources.equalizer_preset_custom
import pulsemusic.composeapp.generated.resources.equalizer_presets
import pulsemusic.composeapp.generated.resources.equalizer_reset
import kotlin.math.abs
import kotlin.math.roundToInt

/** Gain limits, in dB. Past this it stops being tone shaping and starts being distortion. */
private const val BAND_RANGE_DB = 12f

private const val PREAMP_MIN_DB = -15f

private val CURVE_HEIGHT = 200.dp

private val LABEL_COLUMN_WIDTH = 74.dp

private val QUICK_FEATURED_PRESET_NAMES = listOf(
    "Flat Studio",
    "Sub-Bass Boost",
    "Vocal Presence",
    "Modern Pop",
    "Rock Arena",
    "Jazz Lounge",
)

@Composable
fun EqualizerSection(viewModel: SettingsViewModel = koinViewModel()) {
    val bands by viewModel.equalizerBands.collectAsStateWithLifecycle()
    val preamp by viewModel.equalizerPreamp.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    val curveColor = scheme.primary
    val secondaryFill = scheme.secondary
    val gridColor = scheme.outlineVariant.copy(alpha = 0.35f)
    val thumbColor = scheme.secondary
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(Unit) { viewModel.getEqualizer() }

    var draftPreamp by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(preamp) { draftPreamp = null }

    var selectedBandIndex by remember { mutableIntStateOf(2) }
    var draftBandGain by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(bands, selectedBandIndex) { draftBandGain = null }

    var presetMenuOpen by remember { mutableStateOf(false) }
    val activePreset = remember(bands) { equalizerPresetFor(bands) }
    val autoEqProfile by viewModel.equalizerAutoEqProfile.collectAsStateWithLifecycle()
    val autoEqLabel = remember(bands, autoEqProfile) { autoEqLabelFor(autoEqProfile, bands) }

    val quickPresets = remember {
        EQUALIZER_PRESETS.filter { it.name in QUICK_FEATURED_PRESET_NAMES }
    }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        shape = RoundedCornerShape(22.dp),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.28f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Studio EQ Header + Active Profile Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STUDIO PARAMETRIC EQ",
                        style = PixelTypography.eyebrow(scheme.primary),
                        maxLines = 1,
                    )
                    Text(
                        text = activePreset?.name ?: autoEqLabel ?: stringResource(Res.string.equalizer_preset_custom),
                        style = typo().titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = scheme.primaryContainer,
                ) {
                    Text(
                        text = "10 BANDS · ISO",
                        style = PixelTypography.chipLabel(scheme.onPrimaryContainer).copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            // One-tap Studio Preset Chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                quickPresets.forEach { preset ->
                    val isSelected = preset.name == activePreset?.name
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) scheme.primary else scheme.surfaceContainerHigh,
                        contentColor = if (isSelected) scheme.onPrimary else scheme.onSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) Color.Transparent else scheme.outlineVariant.copy(alpha = 0.35f),
                        ),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.applyEqualizerPreset(preset.bandsDb, preset.preampDb)
                        },
                    ) {
                        Text(
                            text = preset.name,
                            style = PixelTypography.chipLabel(
                                if (isSelected) scheme.onPrimary else scheme.onSurface,
                            ).copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            // Full Preset Picker & AutoEq Headphone Profile Selectors
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.equalizer_presets),
                        style = typo().bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.width(LABEL_COLUMN_WIDTH),
                    )
                    Box {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = scheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.25f)),
                            onClick = { presetMenuOpen = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = activePreset?.name ?: stringResource(Res.string.equalizer_preset_custom),
                                    style = typo().bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = PulseIcons.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        DropdownMenu(expanded = presetMenuOpen, onDismissRequest = { presetMenuOpen = false }) {
                            EQUALIZER_PRESETS.forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text(text = preset.name, style = typo().bodyMedium, color = scheme.onSurface) },
                                    onClick = {
                                        viewModel.applyEqualizerPreset(preset.bandsDb, preset.preampDb)
                                        presetMenuOpen = false
                                    },
                                    leadingIcon = {
                                        if (preset.name == activePreset?.name) {
                                            Icon(
                                                imageVector = PulseIcons.Check,
                                                contentDescription = null,
                                                tint = scheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        } else {
                                            Box(modifier = Modifier.size(18.dp))
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.equalizer_autoeq),
                        style = typo().bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.width(LABEL_COLUMN_WIDTH),
                    )
                    AutoEqPicker(label = autoEqLabel)
                }
            }

            // Preamp Gain Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.equalizer_preamp),
                        style = typo().bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = scheme.onSurface,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = scheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = "${(draftPreamp ?: preamp).roundToInt()} dB",
                            style = typo().labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = scheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Slider(
                    value = draftPreamp ?: preamp,
                    onValueChange = { draftPreamp = it },
                    onValueChangeFinished = { draftPreamp?.let(viewModel::setEqualizerPreamp) },
                    valueRange = PREAMP_MIN_DB..0f,
                    colors = SliderDefaults.colors(
                        thumbColor = scheme.primary,
                        activeTrackColor = scheme.secondary,
                        inactiveTrackColor = scheme.surfaceContainerHighest,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Interactive Parametric Frequency Response Curve
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = scheme.surfaceContainer,
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.25f)),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.width(40.dp).height(CURVE_HEIGHT).padding(vertical = 6.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.End,
                        ) {
                            Text(
                                text = "+${BAND_RANGE_DB.roundToInt()}",
                                style = typo().labelSmall,
                                color = scheme.onSurfaceVariant,
                            )
                            Text(
                                text = "0 dB",
                                style = typo().labelSmall,
                                color = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                            Text(
                                text = "-${BAND_RANGE_DB.roundToInt()}",
                                style = typo().labelSmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        EqualizerCurve(
                            bands = bands,
                            selectedBandIndex = selectedBandIndex,
                            curveColor = curveColor,
                            secondaryFillColor = secondaryFill,
                            handleColor = thumbColor,
                            gridColor = gridColor,
                            onBandTouched = { idx -> selectedBandIndex = idx },
                            onBandsChange = { viewModel.setEqualizerBands(it) },
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .height(CURVE_HEIGHT)
                                    .padding(start = 8.dp, top = 6.dp, bottom = 6.dp),
                        )
                    }
                }
            }

            // Interactive 10-Band Frequency Strips & Visual Level Bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                EQUALIZER_BAND_LABELS.forEachIndexed { idx, freqLabel ->
                    val bandValue = bands.getOrElse(idx) { 0f }
                    val selected = idx == selectedBandIndex
                    val displayGain = if (selected && draftBandGain != null) draftBandGain!! else bandValue
                    val roundedTenths = (displayGain * 10f).roundToInt() / 10f
                    val gainLabel = when {
                        roundedTenths > 0f -> "+$roundedTenths"
                        else -> "$roundedTenths"
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) scheme.primaryContainer else scheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (selected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.22f),
                        ),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedBandIndex = idx
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = gainLabel,
                                style = typo().labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = if (selected || abs(displayGain) > 0.05f) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (selected) scheme.onPrimaryContainer else if (abs(displayGain) > 0.05f) scheme.primary else scheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                            val fillFrac = ((displayGain + BAND_RANGE_DB) / (2f * BAND_RANGE_DB)).coerceIn(0.08f, 1f)
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(scheme.surfaceContainerHighest),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((28f * fillFrac).dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (selected) scheme.primary else scheme.secondary),
                                )
                            }
                            Text(
                                text = freqLabel,
                                style = typo().labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Dedicated Precision Scrubber for Selected Frequency Band
            val activeBandFreq = EQUALIZER_BAND_LABELS.getOrElse(selectedBandIndex) { "125" }
            val activeBandUnit = if (activeBandFreq.endsWith("k", ignoreCase = true)) "Hz" else " Hz"
            val currentSelectedVal = draftBandGain ?: bands.getOrElse(selectedBandIndex) { 0f }
            val formattedSelectedGain = ((currentSelectedVal * 10f).roundToInt() / 10f).let { g ->
                if (g > 0f) "+$g dB" else "$g dB"
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = scheme.surfaceContainer,
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.25f)),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Fine-tune Band · $activeBandFreq$activeBandUnit",
                            style = typo().bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = scheme.onSurface,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = scheme.secondaryContainer,
                            ) {
                                Text(
                                    text = formattedSelectedGain,
                                    style = typo().labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = scheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = scheme.surfaceContainerHigh,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val updated = List(EQUALIZER_BAND_LABELS.size) { i ->
                                        if (i == selectedBandIndex) 0f else bands.getOrElse(i) { 0f }
                                    }
                                    draftBandGain = null
                                    viewModel.setEqualizerBands(updated)
                                },
                            ) {
                                Text(
                                    text = "Zero",
                                    style = typo().labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                    Slider(
                        value = currentSelectedVal,
                        onValueChange = { newVal ->
                            val snapped = (newVal * 2f).roundToInt() / 2f
                            draftBandGain = snapped
                        },
                        onValueChangeFinished = {
                            val finalGain = draftBandGain ?: currentSelectedVal
                            val updated = List(EQUALIZER_BAND_LABELS.size) { i ->
                                if (i == selectedBandIndex) finalGain else bands.getOrElse(i) { 0f }
                            }
                            viewModel.setEqualizerBands(updated)
                        },
                        valueRange = -BAND_RANGE_DB..BAND_RANGE_DB,
                        colors = SliderDefaults.colors(
                            thumbColor = scheme.primary,
                            activeTrackColor = scheme.primary,
                            inactiveTrackColor = scheme.surfaceContainerHighest,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(
                    onClick = { viewModel.resetEqualizer() },
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.equalizer_reset),
                        style = typo().labelMedium,
                        color = scheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun EqualizerCurve(
    bands: List<Float>,
    selectedBandIndex: Int,
    curveColor: Color,
    secondaryFillColor: Color,
    handleColor: Color,
    gridColor: Color,
    onBandTouched: (Int) -> Unit,
    onBandsChange: (List<Float>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = EQUALIZER_BAND_LABELS.size
    var draft by remember { mutableStateOf<List<Float>?>(null) }
    val shown = draft ?: bands
    val currentBands by rememberUpdatedState(bands)
    val commit by rememberUpdatedState(onBandsChange)
    val bandSelect by rememberUpdatedState(onBandTouched)

    LaunchedEffect(bands) { draft = null }

    Box(
        modifier =
            modifier.pointerInput(count) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val idx = bandIndexAt(down.position, size.width, count)
                    bandSelect(idx)
                    var working = currentBands.withBandAt(down.position, size.width, size.height, count)
                    draft = working
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        bandSelect(bandIndexAt(change.position, size.width, count))
                        working = working.withBandAt(change.position, size.width, size.height, count)
                        draft = working
                        change.consume()
                    }
                    commit(working)
                }
            }.drawBehind {
                val step = size.width / (count - 1)
                val midY = size.height / 2f

                drawLine(gridColor, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1.2f)
                repeat(count) { i ->
                    val x = step * i
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                }

                val points = List(count) { i -> Offset(step * i, gainToY(shown.getOrElse(i) { 0f }, size.height)) }
                val line = smoothPath(points)

                val area = Path().apply {
                    addPath(line)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(
                    area,
                    Brush.verticalGradient(
                        listOf(curveColor.copy(alpha = 0.28f), secondaryFillColor.copy(alpha = 0.02f)),
                    ),
                )
                drawPath(line, curveColor, style = Stroke(width = 3.5f, cap = StrokeCap.Round))

                // Rounded vertical capsule handles on every frequency point (zero circular dots)
                points.forEachIndexed { idx, pt ->
                    val isSel = idx == selectedBandIndex
                    val handleW = if (isSel) 8f else 5.5f
                    val handleH = if (isSel) 20f else 14f
                    drawRoundRect(
                        color = if (isSel) handleColor else curveColor,
                        topLeft = Offset(pt.x - handleW / 2f, pt.y - handleH / 2f),
                        size = Size(handleW, handleH),
                        cornerRadius = CornerRadius(handleW / 2f, handleW / 2f),
                    )
                }
            },
    )
}

private fun bandIndexAt(
    position: Offset,
    width: Int,
    count: Int,
): Int {
    if (width <= 0 || count <= 1) return 0
    val step = width.toFloat() / (count - 1)
    return (position.x / step).roundToInt().coerceIn(0, count - 1)
}

private fun gainToY(
    gainDb: Float,
    height: Float,
): Float = height / 2f - (gainDb / BAND_RANGE_DB) * (height / 2f)

private fun yToGain(
    y: Float,
    height: Float,
): Float = (((height / 2f - y) / (height / 2f)) * BAND_RANGE_DB).coerceIn(-BAND_RANGE_DB, BAND_RANGE_DB)

private fun List<Float>.withBandAt(
    position: Offset,
    width: Int,
    height: Int,
    count: Int,
): List<Float> {
    if (width <= 0 || height <= 0) return this
    val index = bandIndexAt(position, width, count)
    val gain = yToGain(position.y, height.toFloat())
    return List(count) { i -> if (i == index) gain else getOrElse(i) { 0f } }
}

private fun smoothPath(points: List<Offset>): Path =
    Path().apply {
        if (points.isEmpty()) return@apply
        moveTo(points.first().x, points.first().y)
        for (i in 0 until points.size - 1) {
            val p0 = points[(i - 1).coerceAtLeast(0)]
            val p1 = points[i]
            val p2 = points[i + 1]
            val p3 = points[(i + 2).coerceAtMost(points.size - 1)]
            val lo = minOf(p1.y, p2.y)
            val hi = maxOf(p1.y, p2.y)
            cubicTo(
                p1.x + (p2.x - p0.x) / 6f,
                (p1.y + (p2.y - p0.y) / 6f).coerceIn(lo, hi),
                p2.x - (p3.x - p1.x) / 6f,
                (p2.y - (p3.y - p1.y) / 6f).coerceIn(lo, hi),
                p2.x,
                p2.y,
            )
        }
    }
