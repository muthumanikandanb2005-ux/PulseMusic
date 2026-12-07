package com.pulse.music.extension

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import com.manikandan.domain.data.model.ui.ScreenSizeInfo
import platform.UIKit.UIApplication
import kotlin.math.roundToInt

@Composable
actual fun getScreenSizeInfo(): ScreenSizeInfo {
    val density = LocalDensity.current
    val window = LocalWindowInfo.current
    return ScreenSizeInfo(
        hDP = with(density) { window.containerSize.height.toDp().value.roundToInt() },
        wDP = with(density) { window.containerSize.width.toDp().value.roundToInt() },
        hPX = window.containerSize.height,
        wPX = window.containerSize.width,
    )
}

@Composable
actual fun KeepScreenOn() {
    DisposableEffect(Unit) {
        val app = UIApplication.sharedApplication
        val previous = app.idleTimerDisabled
        app.idleTimerDisabled = true
        onDispose {
            app.idleTimerDisabled = previous
        }
    }
}

@Composable
actual fun rememberIsInPipMode(): Boolean = false
