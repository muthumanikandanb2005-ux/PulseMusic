package com.pulse.music.expect.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import platform.AVKit.AVRoutePickerView
import platform.CoreGraphics.CGRectZero
import platform.UIKit.UIColor

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun PlatformCastButton(
    modifier: Modifier,
    tint: Color,
) {
    UIKitView(
        factory = {
            AVRoutePickerView(frame = CGRectZero.readValue()).apply {
                prioritizesVideoDevices = false
                val uiColor = tint.toUIColor()
                tintColor = uiColor
                activeTintColor = uiColor
            }
        },
        modifier = modifier.size(32.dp),
        update = { picker ->
            val uiColor = tint.toUIColor()
            picker.tintColor = uiColor
            picker.activeTintColor = uiColor
        },
    )
}

actual fun isPlatformCastAvailable(): Boolean = true

private fun Color.toUIColor(): UIColor =
    UIColor.colorWithRed(
        red = red.toDouble(),
        green = green.toDouble(),
        blue = blue.toDouble(),
        alpha = alpha.toDouble(),
    )
