package com.pulse.music.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ElevatedFilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pulse.music.ui.theme.PixelTypography

/**
 * Pixel / Material 3 Expressive filter pill chip with spring-driven corner morphing,
 * tonal surface contrast when unselected, and saturated primary container contrast when active.
 */
@Composable
fun Chip(
    isAnimated: Boolean = false,
    isSelected: Boolean = false,
    text: String,
    leadingIcon: ImageVector? = null,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val cornerRadius by animateDpAsState(
        targetValue = when {
            isPressed -> 10.dp
            isSelected -> 12.dp
            else -> 24.dp
        },
        animationSpec = PixelMotion.SpringDpBouncy,
        label = "chipMorphRadius",
    )
    val chipShape = RoundedCornerShape(cornerRadius)
    val containerColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
        animationSpec = tween(220, easing = PixelMotion.EmphasizedDecelerate),
        label = "chipContainer",
    )
    val selectedColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.primary,
        animationSpec = tween(220, easing = PixelMotion.EmphasizedDecelerate),
        label = "chipSelectedContainer",
    )

    InfiniteBorderAnimationView(
        isAnimated = isAnimated && isSelected,
        brush = Brush.sweepGradient(
            listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
            ),
        ),
        backgroundColor = Color.Transparent,
        contentPadding = 0.dp,
        borderWidth = 1.dp,
        shape = chipShape,
        oneCircleDurationMillis = 2400,
    ) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            ElevatedFilterChip(
                shape = chipShape,
                interactionSource = interactionSource,
                modifier = Modifier.pixelTapScale(interactionSource, pressedScale = 0.92f, hoveredScale = 1.03f),
                elevation = FilterChipDefaults.elevatedFilterChipElevation(elevation = 0.dp),
                colors =
                    FilterChipDefaults.elevatedFilterChipColors(
                        containerColor = containerColor,
                        selectedContainerColor = selectedColor,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick.invoke()
                },
                leadingIcon =
                    if (leadingIcon != null) {
                        {
                            Icon(
                                imageVector = leadingIcon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else {
                        null
                    },
                label = {
                    Text(
                        text = text,
                        maxLines = 1,
                        style =
                            PixelTypography.chipLabel().copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                    )
                },
                border =
                    FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        selectedBorderColor = Color.Transparent,
                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    ),
                selected = isSelected,
            )
        }
    }
}