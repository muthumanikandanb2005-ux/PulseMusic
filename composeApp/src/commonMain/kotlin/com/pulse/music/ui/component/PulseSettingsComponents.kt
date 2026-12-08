package com.pulse.music.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.music.ui.icon.ArrowForwardIos
import com.pulse.music.ui.icon.Close
import com.pulse.music.ui.icon.Groups
import com.pulse.music.ui.icon.Search
import com.pulse.music.ui.icon.Tune
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.theme.LocalHighPerformanceMode
import com.pulse.music.ui.theme.PixelTypography
import com.pulse.music.ui.theme.typo
import kotlin.math.roundToInt

@Immutable
data class SettingsThemeColors(
    val screenBackground: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val searchBackground: Color,
    val searchBorder: Color,
    val titleText: Color,
    val subtitleText: Color,
    val iconTint: Color,
    val divider: Color,
    val headerText: Color,
    val chevronTint: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val switchTrackChecked: Color,
    val switchThumbChecked: Color,
    val switchTrackUnchecked: Color,
    val switchThumbUnchecked: Color,
)

@Composable
fun getSettingsThemeColors(): SettingsThemeColors {
    val scheme = MaterialTheme.colorScheme
    return SettingsThemeColors(
        screenBackground = scheme.surface,
        cardBackground = scheme.surfaceContainerLow,
        cardBorder = scheme.outlineVariant.copy(alpha = 0.28f),
        searchBackground = scheme.surfaceContainerHigh,
        searchBorder = scheme.outlineVariant.copy(alpha = 0.35f),
        titleText = scheme.onSurface,
        subtitleText = scheme.onSurfaceVariant,
        iconTint = scheme.primary,
        divider = scheme.outlineVariant.copy(alpha = 0.24f),
        headerText = scheme.primary,
        chevronTint = scheme.onSurfaceVariant.copy(alpha = 0.7f),
        badgeBg = scheme.secondaryContainer,
        badgeText = scheme.onSecondaryContainer,
        switchTrackChecked = scheme.primary,
        switchThumbChecked = scheme.onPrimary,
        switchTrackUnchecked = scheme.surfaceContainerHighest,
        switchThumbUnchecked = scheme.onSurfaceVariant,
    )
}

/**
 * BoardUI-styled Settings Card Container using Material 3 semantic tokens and 24.dp curvature.
 */
@Composable
fun PulseSettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = getSettingsThemeColors()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.cardBackground,
        contentColor = colors.titleText,
        border = BorderStroke(1.dp, colors.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            content = content,
        )
    }
}

/**
 * Category header with accent dot, bold uppercase eyebrow typography, and optional subtitle/action.
 */
@Composable
fun PulseSettingsHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    val colors = getSettingsThemeColors()
    Text(
        text = title.uppercase(),
        style = PixelTypography.eyebrow(colors.headerText),
        modifier = modifier.padding(start = 10.dp, end = 10.dp, top = 18.dp, bottom = 8.dp),
    )
}

/**
 * Small pill badge next to setting titles (e.g. "ACTIVE", "IN USE", "BETA").
 */
@Composable
fun PulseSettingsBadge(
    text: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    textColor: Color? = null,
) {
    val colors = getSettingsThemeColors()
    val bg = backgroundColor ?: colors.badgeBg
    val fg = textColor ?: colors.badgeText
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text.uppercase(),
            style = typo().labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = fg,
                letterSpacing = 0.5.sp,
            ),
        )
    }
}

/**
 * Material 3 Expressive semantic Switch without outer container squeeze distortion.
 */
@Composable
fun PulseSettingSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = getSettingsThemeColors()
    val highPerf = LocalHighPerformanceMode.current
    val trackWidth = 52.dp
    val trackHeight = 32.dp
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val thumbHeight by animateDpAsState(
        targetValue = when {
            isPressed -> 24.dp
            checked -> 22.dp
            else -> 16.dp
        },
        animationSpec = if (highPerf) tween(0) else PixelMotion.SpringDpBouncy,
        label = "switchThumbH",
    )
    val thumbWidth by animateDpAsState(
        targetValue = when {
            isPressed -> 26.dp
            checked -> 22.dp
            else -> 16.dp
        },
        animationSpec = if (highPerf) tween(0) else PixelMotion.SpringDpBouncy,
        label = "switchThumbW",
    )

    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.switchTrackChecked else colors.switchTrackUnchecked,
        animationSpec = tween(durationMillis = if (highPerf) 0 else 200, easing = PixelMotion.EmphasizedDecelerate),
        label = "switchTrack",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colors.switchThumbChecked else colors.switchThumbUnchecked,
        animationSpec = tween(durationMillis = if (highPerf) 0 else 200, easing = PixelMotion.EmphasizedDecelerate),
        label = "switchThumb",
    )
    val thumbOffsetPercent by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (highPerf) tween(0) else PixelMotion.SpringBouncy,
        label = "switchThumbOffset",
    )

    val density = androidx.compose.ui.platform.LocalDensity.current
    val maxTravelPx = with(density) { (trackWidth - 10.dp - thumbWidth).coerceAtLeast(0.dp).toPx() }

    Box(
        modifier = modifier
            .size(width = trackWidth, height = trackHeight)
            .clip(CircleShape)
            .background(trackColor)
            .border(
                width = if (checked) 0.dp else 1.2.dp,
                color = if (checked) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                shape = CircleShape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (thumbOffsetPercent * maxTravelPx).roundToInt(),
                        y = 0,
                    )
                }
                .size(width = thumbWidth, height = thumbHeight)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}

/**
 * Segmented Pill Button Control (e.g. [16-bit PCM] | [32-bit float]).
 */
@Composable
fun PulseSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = getSettingsThemeColors()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, title ->
            val isSelected = index == selectedIndex
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                animationSpec = tween(200, easing = PixelMotion.EmphasizedDecelerate),
                label = "segmentBg_$index",
            )
            val txtColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else colors.subtitleText,
                animationSpec = tween(200, easing = PixelMotion.EmphasizedDecelerate),
                label = "segmentTxt_$index",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .pixelClickable(pressedScale = 0.95f, hoveredScale = 1.02f, role = Role.Tab) {
                        onOptionSelected(index)
                    }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = title,
                    style = typo().labelMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = txtColor,
                    ),
                )
            }
        }
    }
}

/**
 * BoardUI-styled Settings Row with soft 38.dp leading tonal icon tile and clean hierarchy.
 */
@Composable
fun PulseSettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeText: String? = null,
    badgeBg: Color? = null,
    badgeTextColor: Color? = null,
    leadingIcon: ImageVector? = null,
    iconContainerColor: Color? = null,
    iconTintOverride: Color? = null,
    trailingText: String? = null,
    showChevron: Boolean = false,
    switchState: Pair<Boolean, (Boolean) -> Unit>? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    bottomContent: (@Composable () -> Unit)? = null,
) {
    val colors = getSettingsThemeColors()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null && enabled) {
                    Modifier.pixelClickable(pressedScale = 0.988f, hoveredScale = 1.006f) { onClick() }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Box(
                    modifier =
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                iconContainerColor
                                    ?: if (enabled) {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)
                                    },
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = iconTintOverride ?: if (enabled) colors.iconTint else colors.chevronTint.copy(alpha = 0.5f),
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = typo().titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (enabled) colors.titleText else colors.subtitleText.copy(alpha = 0.6f),
                        ),
                    )
                    if (badgeText != null) {
                        PulseSettingsBadge(
                            text = badgeText,
                            backgroundColor = badgeBg,
                            textColor = badgeTextColor,
                        )
                    }
                }

                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = subtitle,
                        style = typo().bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 16.5.sp,
                            color = if (enabled) colors.subtitleText else colors.subtitleText.copy(alpha = 0.5f),
                        ),
                    )
                }
            }

            if (switchState != null) {
                Spacer(Modifier.width(12.dp))
                PulseSettingSwitch(
                    checked = switchState.first,
                    onCheckedChange = switchState.second,
                    enabled = enabled,
                )
            } else if (showChevron || trailingText != null) {
                Spacer(Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (trailingText != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = trailingText,
                                style = typo().labelMedium.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.titleText,
                                ),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                    if (showChevron) {
                        Icon(
                            imageVector = PulseIcons.ArrowForwardIos,
                            contentDescription = null,
                            tint = colors.chevronTint,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }

        if (bottomContent != null) {
            Spacer(Modifier.height(10.dp))
            bottomContent()
        }
    }
}

/**
 * Divider separating items inside the card, indented cleanly past the 38dp icon box.
 */
@Composable
fun PulseSettingDivider(
    hasLeadingIcon: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val colors = getSettingsThemeColors()
    HorizontalDivider(
        modifier = modifier.padding(
            start = if (hasLeadingIcon) 68.dp else 16.dp,
            end = 16.dp,
        ),
        thickness = 0.7.dp,
        color = colors.divider,
    )
}

/**
 * Search box with BoardUI pill geometry and semantic contrast.
 */
@Composable
fun PulseSettingsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search audio, lyrics, theme, storage...",
) {
    val colors = getSettingsThemeColors()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val boxInteraction = remember { MutableInteractionSource() }

    // Keep TextFieldValue in local state so cursor selection & IME composition stay pinned at
    // the exact user-placed offset even as SettingScreen dynamically filters sections on each edit.
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = query, selection = TextRange(query.length)))
    }
    if (query != textFieldValue.text) {
        textFieldValue =
            textFieldValue.copy(
                text = query,
                selection = TextRange(query.length),
                composition = null,
            )
    }

    val baseFieldStyle =
        typo().bodyMedium.copy(
            fontSize = 14.5.sp,
            lineHeight = 20.sp,
        )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.searchBackground)
            .border(1.dp, colors.searchBorder, RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = boxInteraction,
                indication = null,
            ) {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = PulseIcons.Search,
                contentDescription = null,
                tint = colors.iconTint,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = textFieldValue,
                onValueChange = { updated ->
                    textFieldValue = updated
                    if (updated.text != query) {
                        onQueryChange(updated.text)
                    }
                },
                singleLine = true,
                textStyle = baseFieldStyle.copy(
                    color = colors.titleText,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(colors.iconTint),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 24.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (textFieldValue.text.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = baseFieldStyle.copy(
                                    color = colors.subtitleText,
                                    fontWeight = FontWeight.Normal,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (textFieldValue.text.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = PulseIcons.Close,
                    contentDescription = "Clear search",
                    tint = colors.subtitleText,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .clickable {
                            textFieldValue = TextFieldValue(text = "", selection = TextRange.Zero)
                            onQueryChange("")
                        },
                )
            }
        }
    }
}

/**
 * BoardUI Settings Summary Hero card showing connected services, DSP status, and quick Listen Together Settings shortcut.
 */
@Composable
fun PulseSettingsHeroSummary(
    displayName: String,
    isYouTubeConnected: Boolean,
    isSpotifyConnected: Boolean,
    qualityLabel: String,
    themeLabel: String,
    cacheSummary: String,
    onOpenListenTogether: () -> Unit,
    onOpenListenTogetherSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.22f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"
                Box(
                    modifier =
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(scheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = initial,
                        style = PixelTypography.sectionTitle(scheme.onPrimary),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName.ifBlank { "Pulse Control Center" },
                        style = PixelTypography.sectionTitle(scheme.onPrimaryContainer).copy(fontSize = 19.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val servicesStatus =
                        buildList {
                            if (isYouTubeConnected) add("YouTube Active")
                            if (isSpotifyConnected) add("Spotify Active")
                        }.joinToString(" • ").ifEmpty { "Local & Streaming Ready" }
                    Text(
                        text = servicesStatus,
                        style = typo().bodySmall.copy(color = scheme.onPrimaryContainer.copy(alpha = 0.8f)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Quick status KPI chips row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettingsSummaryPill(
                    label = "QUALITY",
                    value = qualityLabel,
                    modifier = Modifier.weight(1f),
                )
                SettingsSummaryPill(
                    label = "THEME",
                    value = themeLabel,
                    modifier = Modifier.weight(1f),
                )
                SettingsSummaryPill(
                    label = "CACHE",
                    value = cacheSummary,
                    modifier = Modifier.weight(1f),
                )
            }

            // Direct shortcuts to Listen Together & Listen Together Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = scheme.primary,
                    contentColor = scheme.onPrimary,
                    onClick = onOpenListenTogether,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = PulseIcons.Groups,
                            contentDescription = null,
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Listen Together",
                            color = scheme.onPrimary,
                            style = typo().labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onPrimary,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = scheme.surfaceContainerLow,
                    contentColor = scheme.onSurface,
                    onClick = onOpenListenTogetherSettings,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = PulseIcons.Tune,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Room Settings",
                            color = scheme.onSurface,
                            style = typo().labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSummaryPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = typo().labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 0.6.sp,
                ),
                maxLines = 1,
            )
            Text(
                text = value,
                color = MaterialTheme.colorScheme.onSurface,
                style = typo().labelMedium.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Horizontal Category Filter Strip for Settings navigation on compact viewports.
 */
@Composable
fun <T> PulseSettingsCategoryStrip(
    categories: List<T>,
    selectedCategory: T,
    labelOf: (T) -> String,
    iconOf: (T) -> ImageVector?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
    ) {
        items(categories) { category ->
            val selected = category == selectedCategory
            val icon = iconOf(category)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                border =
                    BorderStroke(
                        1.dp,
                        if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    ),
                onClick = { onSelect(category) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = labelOf(category),
                        style = typo().labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                    )
                }
            }
        }
    }
}
