package com.pulse.music.expect

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.UIKit.UIApplication
import platform.UIKit.UIDevice
import platform.UIKit.UIDeviceOrientation
import platform.UIKit.UIInterfaceOrientationLandscapeLeft
import platform.UIKit.UIInterfaceOrientationLandscapeRight
import platform.UIKit.UIInterfaceOrientationPortrait
import platform.UIKit.UIInterfaceOrientationPortraitUpsideDown
import platform.UIKit.UIScreen
import platform.UIKit.UIWindowScene

@OptIn(ExperimentalForeignApi::class)
actual fun currentOrientation(): Orientation {
    val windowScene =
        UIApplication.sharedApplication.connectedScenes.firstOrNull {
            it is UIWindowScene
        } as? UIWindowScene
    if (windowScene != null) {
        when (windowScene.interfaceOrientation) {
            UIInterfaceOrientationLandscapeLeft,
            UIInterfaceOrientationLandscapeRight,
            -> return Orientation.LANDSCAPE
            UIInterfaceOrientationPortrait,
            UIInterfaceOrientationPortraitUpsideDown,
            -> return Orientation.PORTRAIT
        }
    }
    return when (UIDevice.currentDevice.orientation) {
        UIDeviceOrientation.UIDeviceOrientationLandscapeLeft,
        UIDeviceOrientation.UIDeviceOrientationLandscapeRight,
        -> Orientation.LANDSCAPE
        UIDeviceOrientation.UIDeviceOrientationPortrait,
        UIDeviceOrientation.UIDeviceOrientationPortraitUpsideDown,
        -> Orientation.PORTRAIT
        else -> {
            val isWide =
                UIScreen.mainScreen.bounds.useContents {
                    size.width > size.height
                }
            if (isWide) Orientation.LANDSCAPE else Orientation.PORTRAIT
        }
    }
}
