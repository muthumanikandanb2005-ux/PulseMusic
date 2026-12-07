package com.pulse.music.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import com.pulse.music.expect.ui.WindowsTitleBarTrustSeal
import com.pulse.music.extension.DesktopWindowChrome
import com.pulse.music.ui.icon.Close
import com.pulse.music.ui.icon.Remove
import com.pulse.music.ui.icon.PulseIcons
import com.pulse.music.ui.icon.UnfoldLess
import com.pulse.music.ui.icon.UnfoldMore
import com.pulse.music.ui.theme.typo
import com.pulse.music.ui.theme.windowCloseButton
import com.pulse.music.ui.theme.windowCloseButtonHover
import com.pulse.music.ui.theme.windowMaximiseButton
import com.pulse.music.ui.theme.windowMaximiseButtonHover
import com.pulse.music.ui.theme.windowMinimiseButton
import com.pulse.music.ui.theme.windowMinimiseButtonHover
import java.awt.MouseInfo
import java.awt.Window

/**
 * Custom title bar for JVM desktop application
 * Provides minimize, maximize/restore, and close buttons with drag-to-move functionality
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CustomTitleBar(
    title: String,
    windowState: WindowState,
    window: Window,
    onCloseRequest: () -> Unit,
    modifier: Modifier = Modifier,
    // Passed in rather than read from MaterialTheme: this bar is drawn outside AppTheme, so
    // MaterialTheme here would hand back the default light scheme no matter what the user picked.
    containerColor: Color = Color.Black,
    titleColor: Color = Color.White,
    isDark: Boolean = true,
) {
    var isMaximized by remember { mutableStateOf(windowState.placement == WindowPlacement.Maximized) }

    // Track drag start position
    var dragStartX by remember { mutableStateOf(0) }
    var dragStartY by remember { mutableStateOf(0) }

    // Update isMaximized when window state changes
    LaunchedEffect(windowState.placement) {
        isMaximized = windowState.placement == WindowPlacement.Maximized
    }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(DesktopWindowChrome.TITLE_BAR_HEIGHT_DP.dp)
                .background(containerColor)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            // Double-click to maximize/restore
                            if (windowState.placement == WindowPlacement.Maximized) {
                                windowState.placement = WindowPlacement.Floating
                            } else {
                                windowState.placement = WindowPlacement.Maximized
                            }
                        },
                    )
                }.pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            val mouseLocation = MouseInfo.getPointerInfo()?.location ?: return@detectDragGestures
                            dragStartX = mouseLocation.x - window.x
                            dragStartY = mouseLocation.y - window.y
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val mouseLocation = MouseInfo.getPointerInfo()?.location ?: return@detectDragGestures
                            // If maximized, restore before moving
                            if (windowState.placement == WindowPlacement.Maximized) {
                                windowState.placement = WindowPlacement.Floating
                                // Recalculate drag offset after restore
                                dragStartX = (windowState.size.width.value / 2).toInt()
                                dragStartY = 20
                            }
                            window.setLocation(
                                mouseLocation.x - dragStartX,
                                mouseLocation.y - dragStartY,
                            )
                        },
                    )
                },
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Window control buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Close button
                WindowControlButton(
                    onClick = onCloseRequest,
                    backgroundColor = windowCloseButton,
                    hoverColor = windowCloseButtonHover,
                    icon = WindowControlIcon.Close,
                )
                
                Spacer(modifier = Modifier.width(8.dp))

                // Minimize button
                WindowControlButton(
                    onClick = {
                        windowState.isMinimized = true
                    },
                    backgroundColor = windowMinimiseButton,
                    hoverColor = windowMinimiseButtonHover,
                    icon = WindowControlIcon.Minimize,
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Maximize/Restore button
                WindowControlButton(
                    onClick = {
                        if (windowState.placement == WindowPlacement.Maximized) {
                            windowState.placement = WindowPlacement.Floating
                        } else {
                            windowState.placement = WindowPlacement.Maximized
                        }
                    },
                    backgroundColor = windowMaximiseButton,
                    hoverColor = windowMaximiseButtonHover,
                    icon = if (isMaximized) WindowControlIcon.Restore else WindowControlIcon.Maximize,
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            // Title text (optional)
            Text(
                text = title,
                style = typo().labelSmall,
                color = titleColor,
            )
            Spacer(modifier = Modifier.weight(1f))
            WindowsTitleBarTrustSeal(
                isDark = isDark,
                tint = titleColor,
            )
        }
    }
}

private enum class WindowControlIcon {
    Minimize,
    Maximize,
    Restore,
    Close,
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun WindowControlButton(
    onClick: () -> Unit,
    backgroundColor: Color,
    hoverColor: Color,
    icon: WindowControlIcon,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val animatedBg by animateColorAsState(
        targetValue = if (isHovered) hoverColor else backgroundColor,
        animationSpec = tween(120),
        label = "windowControlBg",
    )
    val animatedScale by animateFloatAsState(
        targetValue = if (isHovered) 1.12f else 1f,
        animationSpec = tween(120),
        label = "windowControlScale",
    )

    Box(
        modifier =
            Modifier
                .size(14.dp)
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                }
                .clip(CircleShape)
                .background(animatedBg)
                .hoverable(interactionSource)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onClick() },
                    )
                },
        contentAlignment = Alignment.Center,
    ) {
        // Show icons on hover for better UX
        if (isHovered) {
            Box(modifier = Modifier.padding(1.dp)) {
                when (icon) {
                    WindowControlIcon.Minimize -> {
                        Icon(PulseIcons.Remove, tint = Color.DarkGray, contentDescription = "Minimize")
                    }

                    WindowControlIcon.Maximize -> {
                        Icon(
                            modifier = Modifier.rotate(45f),
                            imageVector = PulseIcons.UnfoldMore,
                            tint = Color.DarkGray,
                            contentDescription = "Minimize",
                        )
                    }

                    WindowControlIcon.Restore -> {
                        Icon(
                            modifier = Modifier.rotate(45f),
                            imageVector = PulseIcons.UnfoldLess,
                            tint = Color.DarkGray,
                            contentDescription = "Minimize",
                        )
                    }

                    WindowControlIcon.Close -> {
                        Icon(
                            imageVector = PulseIcons.Close,
                            tint = Color.DarkGray,
                            contentDescription = "Close",
                        )
                    }
                }
            }
        }
    }
}