package com.pulse.music.ui.screen.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.music.ui.theme.PixelTypography
import com.manikandan.domain.data.player.DelayEffect
import com.manikandan.domain.data.player.DolbyAtmosProfile
import com.manikandan.domain.data.player.ReverbPreset
import com.pulse.music.ui.component.Chip
import com.pulse.music.ui.component.RippleIconButton
import com.pulse.music.ui.icon.Help
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.theme.typo
import com.pulse.music.viewModel.SettingsViewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.delay_preset_dub
import pulsemusic.composeapp.generated.resources.delay_preset_quarter
import pulsemusic.composeapp.generated.resources.delay_preset_slapback
import pulsemusic.composeapp.generated.resources.effect_feedback
import pulsemusic.composeapp.generated.resources.effect_mix
import pulsemusic.composeapp.generated.resources.effect_time
import pulsemusic.composeapp.generated.resources.ok
import pulsemusic.composeapp.generated.resources.reverb_help_cathedral
import pulsemusic.composeapp.generated.resources.reverb_help_damping
import pulsemusic.composeapp.generated.resources.reverb_help_damping_meaning
import pulsemusic.composeapp.generated.resources.reverb_help_hall
import pulsemusic.composeapp.generated.resources.reverb_help_intro
import pulsemusic.composeapp.generated.resources.reverb_help_mix
import pulsemusic.composeapp.generated.resources.reverb_help_plate
import pulsemusic.composeapp.generated.resources.reverb_help_predelay
import pulsemusic.composeapp.generated.resources.reverb_help_predelay_meaning
import pulsemusic.composeapp.generated.resources.reverb_help_room
import pulsemusic.composeapp.generated.resources.reverb_help_rt60
import pulsemusic.composeapp.generated.resources.reverb_help_rt60_meaning
import pulsemusic.composeapp.generated.resources.reverb_help_title
import pulsemusic.composeapp.generated.resources.reverb_preset_cathedral
import pulsemusic.composeapp.generated.resources.reverb_preset_hall
import pulsemusic.composeapp.generated.resources.reverb_preset_plate
import pulsemusic.composeapp.generated.resources.reverb_preset_room
import pulsemusic.composeapp.generated.resources.cinematic_preset_classic
import pulsemusic.composeapp.generated.resources.cinematic_preset_slow
import pulsemusic.composeapp.generated.resources.cinematic_preset_dynamic
import pulsemusic.composeapp.generated.resources.cinematic_preset_cinema
import pulsemusic.composeapp.generated.resources.effect_rotation_speed
import pulsemusic.composeapp.generated.resources.effect_spatial_depth
import pulsemusic.composeapp.generated.resources.cinematic_rotation_stationary
import pulsemusic.composeapp.generated.resources.dolby_atmos_description
import pulsemusic.composeapp.generated.resources.dolby_profile_dynamic
import pulsemusic.composeapp.generated.resources.dolby_profile_music
import pulsemusic.composeapp.generated.resources.dolby_profile_cinema
import pulsemusic.composeapp.generated.resources.dolby_profile_voice
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Width of the number beside each slider.
 *
 * Wider than the equalizer's own 52dp because the longest string here is `2000 ms`, not `-15 dB`.
 * Fixed rather than wrapped so the readout does not shuffle sideways as the digits change under a
 * finger that is already moving.
 */
private val EFFECT_READOUT_WIDTH = 60.dp

/**
 * Resolution the delay time is stored at.
 *
 * The slider itself stays continuous — a stepped [Slider] draws a tick per stop, and 198 of them
 * across this range is a stipple, not a scale — so the snap is applied to the value as the thumb
 * produces it. Thumb, readout and stored value therefore always agree, which they would not if the
 * rounding happened only on release.
 */
private const val DELAY_TIME_STEP_MS = 10

/** Slack allowed when reading a preset back off stored floats that have been through text. */
private const val PRESET_MATCH_TOLERANCE = 0.001f

/**
 * A named echo, in the three numbers the sliders below hold.
 *
 * Deliberately not stored anywhere: which preset is on is read back off the values, the same way
 * the equalizer names its curve. Drag any slider and the highlight drops by itself; drag it back
 * and the preset re-selects itself, with nothing having to notice.
 */
private data class DelayPresetOption(
    val label: StringResource,
    val timeMs: Int,
    val feedback: Float,
    val mix: Float,
)

/**
 * The three echoes worth offering, shortest first.
 *
 * Slapback is the doubling effect that reads as a room rather than as an echo; Quarter is the
 * musical one, a repeat roughly on the beat at common tempos; Dub is the long, feeding tail the
 * effect is named for in the genre that made it.
 */
private val DELAY_PRESETS: List<DelayPresetOption> =
    listOf(
        DelayPresetOption(label = Res.string.delay_preset_slapback, timeMs = 80, feedback = 0.3f, mix = 0.25f),
        DelayPresetOption(label = Res.string.delay_preset_quarter, timeMs = 400, feedback = 0.45f, mix = 0.3f),
        DelayPresetOption(label = Res.string.delay_preset_dub, timeMs = 600, feedback = 0.7f, mix = 0.4f),
    )

/** The preset these three values sit on, or null once any of them has been dragged off every one. */
private fun delayPresetFor(
    timeMs: Int,
    feedback: Float,
    mix: Float,
): DelayPresetOption? =
    DELAY_PRESETS.firstOrNull {
        it.timeMs == timeMs &&
            abs(it.feedback - feedback) < PRESET_MATCH_TOLERANCE &&
            abs(it.mix - mix) < PRESET_MATCH_TOLERANCE
    }

/**
 * The room's name.
 *
 * A `when` over the enum rather than a label on it: [ReverbPreset] lives in `core/domain`, which
 * has no business holding UI text, and an exhaustive `when` here is what makes a room added there
 * later fail to compile until it has been named.
 */
private fun reverbPresetLabel(preset: ReverbPreset): StringResource =
    when (preset) {
        ReverbPreset.ROOM -> Res.string.reverb_preset_room
        ReverbPreset.HALL -> Res.string.reverb_preset_hall
        ReverbPreset.PLATE -> Res.string.reverb_preset_plate
        ReverbPreset.CATHEDRAL -> Res.string.reverb_preset_cathedral
    }

/**
 * The delay block, embedded in the settings list under its own switch.
 *
 * Presets first, then the three numbers behind them. Most people want a shape they recognise and
 * never touch a slider; the sliders are there for the ones who do, and they read as the *contents*
 * of the preset rather than as a separate control because dragging one drops the highlight.
 */
@Composable
fun DelaySection(viewModel: SettingsViewModel = koinViewModel()) {
    val timeMs by viewModel.delayTimeMs.collectAsStateWithLifecycle()
    val feedback by viewModel.delayFeedback.collectAsStateWithLifecycle()
    val mix by viewModel.delayMix.collectAsStateWithLifecycle()

    // Starts the collectors on THIS view model instance, the same way the equalizer block does.
    // SettingsViewModel.getData() has normally already run by the time this is on screen; the
    // effect stays so the block keeps working if it is ever hosted somewhere else.
    LaunchedEffect(Unit) { viewModel.getAudioEffects() }

    val activePreset = remember(timeMs, feedback, mix) { delayPresetFor(timeMs, feedback, mix) }

    EffectCard {
        EffectPresetRow {
            DELAY_PRESETS.forEach { preset ->
                EffectChip(
                    isSelected = preset == activePreset,
                    text = stringResource(preset.label),
                    onClick = { viewModel.applyDelayPreset(preset.timeMs, preset.feedback, preset.mix) },
                )
            }
        }
        EffectSlider(
            label = stringResource(Res.string.effect_time),
            value = timeMs.toFloat(),
            valueRange = DelayEffect.MIN_TIME_MS.toFloat()..DelayEffect.MAX_TIME_MS.toFloat(),
            snap = { (it / DELAY_TIME_STEP_MS).roundToInt() * DELAY_TIME_STEP_MS.toFloat() },
            readout = { "${it.roundToInt()} ms" },
            onCommit = { viewModel.setDelayTimeMs(it.roundToInt()) },
            modifier = Modifier.padding(top = 12.dp),
        )
        EffectSlider(
            label = stringResource(Res.string.effect_feedback),
            value = feedback,
            // Stops short of 1, where each repeat would come back as loud as the one before it and
            // the tail would never end. The ceiling belongs to the domain type, so the slider and
            // the two backends cannot drift apart on where "too much" is.
            valueRange = 0f..DelayEffect.MAX_FEEDBACK,
            readout = { "${(it * 100).roundToInt()} %" },
            onCommit = { viewModel.setDelayFeedback(it) },
            modifier = Modifier.padding(top = 12.dp),
        )
        EffectSlider(
            label = stringResource(Res.string.effect_mix),
            value = mix,
            valueRange = 0f..1f,
            readout = { "${(it * 100).roundToInt()} %" },
            onCommit = { viewModel.setDelayMix(it) },
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

/**
 * The reverb block: which room, how much of it, and the one-tap preset that uses it.
 *
 * There are no sliders for the room's own shape — length, pre-delay, damping are a recipe the
 * generator owns, and exposing them would mean four numbers to get wrong instead of a name to
 * recognise.
 */
@Composable
fun ReverbSection(viewModel: SettingsViewModel = koinViewModel()) {
    val preset by viewModel.reverbPreset.collectAsStateWithLifecycle()
    val mix by viewModel.reverbMix.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.getAudioEffects() }

    // Dialog-open state lives here rather than in the view model: it is a piece of this screen's
    // scaffolding, not a setting, and nothing else ever needs to know it is open.
    var showHelp by remember { mutableStateOf(false) }

    EffectCard {
        // The help button sits OUTSIDE the scrolling chip row, pinned to the right edge, so it is
        // reachable whichever chips a narrow screen has scrolled away — a button that scrolls with
        // the chips is exactly the one you cannot find when "Cathedral" is off-screen.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f)) {
                EffectPresetRow {
                    ReverbPreset.entries.forEach { option ->
                        EffectChip(
                            isSelected = option == preset,
                            text = stringResource(reverbPresetLabel(option)),
                            onClick = { viewModel.setReverbPreset(option) },
                        )
                    }
                }
            }
            RippleIconButton(
                imageVector = PulseIcons.Help,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = { showHelp = true },
            )
        }
        EffectSlider(
            label = stringResource(Res.string.effect_mix),
            value = mix,
            valueRange = 0f..1f,
            readout = { "${(it * 100).roundToInt()} %" },
            onCommit = { viewModel.setReverbMix(it) },
            modifier = Modifier.padding(top = 12.dp),
        )
    }

    if (showHelp) {
        ReverbHelpDialog(onDismiss = { showHelp = false })
    }
}

private data class CinematicPresetOption(
    val label: StringResource,
    val speedSeconds: Int,
    val depth: Float,
)

private val CINEMATIC_PRESETS: List<CinematicPresetOption> =
    listOf(
        CinematicPresetOption(label = Res.string.cinematic_preset_classic, speedSeconds = 10, depth = 0.75f),
        CinematicPresetOption(label = Res.string.cinematic_preset_slow, speedSeconds = 16, depth = 0.80f),
        CinematicPresetOption(label = Res.string.cinematic_preset_dynamic, speedSeconds = 6, depth = 0.85f),
        CinematicPresetOption(label = Res.string.cinematic_preset_cinema, speedSeconds = 0, depth = 0.65f),
    )

private fun cinematicPresetFor(
    speedSeconds: Int,
    depth: Float,
): CinematicPresetOption? =
    CINEMATIC_PRESETS.firstOrNull {
        it.speedSeconds == speedSeconds &&
            abs(it.depth - depth) < PRESET_MATCH_TOLERANCE
    }

/**
 * The Cinematic & 8D audio control block.
 */
@Composable
fun CinematicAudioSection(viewModel: SettingsViewModel = koinViewModel()) {
    val speedSeconds by viewModel.cinematicAudioSpeed.collectAsStateWithLifecycle()
    val depth by viewModel.cinematicAudioDepth.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.getAudioEffects() }

    val activePreset = remember(speedSeconds, depth) { cinematicPresetFor(speedSeconds, depth) }
    val scheme = MaterialTheme.colorScheme
    val stationaryText = stringResource(Res.string.cinematic_rotation_stationary)
    val stageSummary = if (speedSeconds == 0) {
        "$stationaryText · ${(depth * 100).roundToInt()}% Depth"
    } else {
        "${speedSeconds}s Orbit · ${(depth * 100).roundToInt()}% Depth"
    }

    EffectCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SPATIAL 8D SOUNDSTAGE",
                    style = PixelTypography.eyebrow(scheme.primary),
                    maxLines = 1,
                )
                Text(
                    text = if (activePreset != null) stringResource(activePreset.label) else "Custom Spatial Orbit",
                    style = typo().titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                    maxLines = 1,
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = scheme.secondaryContainer,
            ) {
                Text(
                    text = stageSummary,
                    style = PixelTypography.chipLabel(scheme.onSecondaryContainer).copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
        EffectPresetRow {
            CINEMATIC_PRESETS.forEach { preset ->
                EffectChip(
                    isSelected = preset == activePreset,
                    text = stringResource(preset.label),
                    onClick = { viewModel.applyCinematicPreset(preset.speedSeconds, preset.depth) },
                )
            }
        }
        EffectSlider(
            label = stringResource(Res.string.effect_rotation_speed),
            value = speedSeconds.toFloat(),
            valueRange = 0f..25f,
            snap = { it.roundToInt().toFloat() },
            readout = {
                val sec = it.roundToInt()
                if (sec == 0) stationaryText else "$sec s"
            },
            onCommit = { viewModel.setCinematicAudioSpeed(it.roundToInt()) },
            modifier = Modifier.padding(top = 12.dp),
        )
        EffectSlider(
            label = stringResource(Res.string.effect_spatial_depth),
            value = depth,
            valueRange = 0.1f..1f,
            readout = { "${(it * 100).roundToInt()} %" },
            onCommit = { viewModel.setCinematicAudioDepth(it) },
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            text = "Best experienced with wired or low-latency headphones. Lower rotation seconds produce faster 360° panning.",
            style = typo().bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/**
 * The Dolby Atmos spatial audio virtualization control block.
 */
@Composable
fun DolbyAtmosSection(viewModel: SettingsViewModel = koinViewModel()) {
    val currentProfile by viewModel.dolbyAtmosProfile.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) { viewModel.getAudioEffects() }

    EffectCard {
        Text(
            text = stringResource(Res.string.dolby_atmos_description),
            style = typo().bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        EffectPresetRow {
            DolbyAtmosProfile.entries.forEach { profile ->
                val label = when (profile) {
                    DolbyAtmosProfile.DYNAMIC -> Res.string.dolby_profile_dynamic
                    DolbyAtmosProfile.MUSIC -> Res.string.dolby_profile_music
                    DolbyAtmosProfile.CINEMA -> Res.string.dolby_profile_cinema
                    DolbyAtmosProfile.VOICE -> Res.string.dolby_profile_voice
                }
                EffectChip(
                    isSelected = profile == currentProfile,
                    text = stringResource(label),
                    onClick = { viewModel.setDolbyAtmosProfile(profile) },
                )
            }
        }
        val profileDetail = when (currentProfile) {
            DolbyAtmosProfile.DYNAMIC -> "Dynamic: Automatically balances spatial depth and frequency clarity based on the track."
            DolbyAtmosProfile.MUSIC -> "Music: Multi-dimensional spatial stage tailored for rich vocals and instrument separation."
            DolbyAtmosProfile.CINEMA -> "Cinema: Expansive cinematic virtual soundstage with enhanced surround acoustics."
            DolbyAtmosProfile.VOICE -> "Voice: Crisp vocal isolation and acoustic dialogue enhancement."
        }
        Text(
            text = profileDetail,
            style = typo().bodySmall.copy(fontWeight = FontWeight.Medium),
            color = scheme.primary,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

/**
 * What the four rooms and the mix slider actually do, in the user's language.
 *
 * The three figures under each preset are read off [ReverbPreset] itself rather than typed into
 * the strings, for the same reason the equalizer derives its band labels from the filter's own
 * centre list: a number that lives in two places drifts, and nothing catches a help text that
 * describes a room the generator no longer builds. Only the prose is a resource.
 */
@Composable
private fun ReverbHelpDialog(onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = scheme.surfaceContainerLow,
        titleContentColor = scheme.onSurface,
        textContentColor = scheme.onSurfaceVariant,
        title = {
            Text(
                text = stringResource(Res.string.reverb_help_title),
                style = typo().titleSmall,
                color = scheme.onSurface,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(text = stringResource(Res.string.reverb_help_intro), style = typo().bodySmall, color = scheme.onSurfaceVariant)
                ReverbPreset.entries.forEach { preset ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(reverbPresetLabel(preset)),
                            style = typo().labelMedium,
                            color = scheme.onSurface,
                        )
                        Text(
                            text =
                                stringResource(Res.string.reverb_help_rt60, formatSeconds(preset.rt60Ms)) + " · " +
                                    stringResource(Res.string.reverb_help_predelay, "${preset.preDelayMs} ms") + " · " +
                                    stringResource(Res.string.reverb_help_damping, formatKiloHertz(preset.dampingHz)),
                            style = typo().bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                        Text(text = stringResource(reverbPresetHelp(preset)), style = typo().bodySmall, color = scheme.onSurfaceVariant)
                    }
                }
                Text(text = stringResource(Res.string.reverb_help_rt60_meaning), style = typo().bodySmall, color = scheme.onSurfaceVariant)
                Text(text = stringResource(Res.string.reverb_help_predelay_meaning), style = typo().bodySmall, color = scheme.onSurfaceVariant)
                Text(text = stringResource(Res.string.reverb_help_damping_meaning), style = typo().bodySmall, color = scheme.onSurfaceVariant)
                Text(text = stringResource(Res.string.reverb_help_mix), style = typo().bodySmall, color = scheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.ok), color = scheme.primary)
            }
        },
    )
}

private fun reverbPresetHelp(preset: ReverbPreset): StringResource =
    when (preset) {
        ReverbPreset.ROOM -> Res.string.reverb_help_room
        ReverbPreset.HALL -> Res.string.reverb_help_hall
        ReverbPreset.PLATE -> Res.string.reverb_help_plate
        ReverbPreset.CATHEDRAL -> Res.string.reverb_help_cathedral
    }

/**
 * `600` → `0.6 s`, `2200` → `2.2 s`, `4000` → `4.0 s`.
 *
 * Integer arithmetic on tenths rather than a format string: common code has no `String.format`,
 * and the one-decimal shape is the whole point — `4 s` next to `2.2 s` reads as two different
 * kinds of number.
 */
private fun formatSeconds(ms: Int): String {
    val tenths = (ms + 50) / 100
    return "${tenths / 10}.${tenths % 10} s"
}

/** `6000` → `6 kHz`, `4500` → `4.5 kHz`; the decimal only appears when it carries information. */
private fun formatKiloHertz(hz: Int): String {
    val tenths = (hz + 50) / 100
    return if (tenths % 10 == 0) "${tenths / 10} kHz" else "${tenths / 10}.${tenths % 10} kHz"
}

@Composable
private fun EffectChip(
    isSelected: Boolean,
    text: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) scheme.primary else scheme.surfaceContainerHigh)
            .border(
                width = 1.dp,
                color = if (isSelected) Color.Transparent else scheme.outlineVariant.copy(alpha = 0.35f),
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = typo().labelMedium.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
            color = if (isSelected) scheme.onPrimary else scheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun EffectCard(content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.28f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            content = content,
        )
    }
}

/**
 * A row of preset chips.
 */
@Composable
private fun EffectPresetRow(chips: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        chips()
    }
}

/**
 * One labelled slider with its number beside it.
 */
@Composable
private fun EffectSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    readout: (Float) -> String,
    onCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
    snap: (Float) -> Float = { it },
) {
    val scheme = MaterialTheme.colorScheme
    var draft by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(value) { draft = null }
    val shown = draft ?: value

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = typo().bodySmall.copy(fontWeight = FontWeight.Medium),
            color = scheme.onSurface,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Slider(
                value = shown,
                onValueChange = { draft = snap(it).coerceIn(valueRange.start, valueRange.endInclusive) },
                onValueChangeFinished = { draft?.let(onCommit) },
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = scheme.primary,
                    activeTrackColor = scheme.secondary,
                    inactiveTrackColor = scheme.surfaceContainerHighest,
                ),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = readout(shown),
                style = typo().bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = scheme.primary,
                textAlign = TextAlign.End,
                modifier = Modifier.width(EFFECT_READOUT_WIDTH),
            )
        }
    }
}
