package com.pulse.music.ui.screen.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIApplication
import platform.UIKit.UIDevice
import platform.UIKit.UIInterfaceOrientationMaskLandscape
import platform.UIKit.UIInterfaceOrientationMaskPortrait
import platform.UIKit.UIWindowScene
import platform.UIKit.UIWindowSceneGeometryPreferencesIOS

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun FullScreenRotationImmersive(
    onLaunch: () -> Unit,
    onDispose: () -> Unit,
) {
    DisposableEffect(Unit) {
        onLaunch()
        requestIosOrientationMask(UIInterfaceOrientationMaskLandscape)
        onDispose {
            requestIosOrientationMask(UIInterfaceOrientationMaskPortrait)
            onDispose()
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun requestIosOrientationMask(mask: ULong) {
    val majorVersion =
        UIDevice.currentDevice.systemVersion
            .split('.')
            .firstOrNull()
            ?.toIntOrNull()
            ?: 0
    if (majorVersion < 16) return

    val windowScene =
        UIApplication.sharedApplication.connectedScenes.firstOrNull {
            it is UIWindowScene
        } as? UIWindowScene ?: return

    runCatching {
        val prefs = UIWindowSceneGeometryPreferencesIOS(interfaceOrientations = mask)
        windowScene.requestGeometryUpdateWithPreferences(prefs, errorHandler = null)
    }
}
