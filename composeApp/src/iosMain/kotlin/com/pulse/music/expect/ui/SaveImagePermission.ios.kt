package com.pulse.music.expect.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import platform.Photos.PHAccessLevelAddOnly
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHAuthorizationStatusNotDetermined
import platform.Photos.PHPhotoLibrary

@Composable
actual fun rememberSaveImagePermission(onResult: (granted: Boolean) -> Unit): SaveImagePermissionRequester {
    val currentOnResult by rememberUpdatedState(onResult)
    val scope = rememberCoroutineScope()

    return remember(scope) {
        object : SaveImagePermissionRequester {
            override fun requestIfNeeded() {
                when (PHPhotoLibrary.authorizationStatusForAccessLevel(PHAccessLevelAddOnly)) {
                    PHAuthorizationStatusAuthorized,
                    PHAuthorizationStatusLimited,
                    -> currentOnResult(true)

                    PHAuthorizationStatusNotDetermined -> {
                        PHPhotoLibrary.requestAuthorizationForAccessLevel(PHAccessLevelAddOnly) { status ->
                            val granted =
                                status == PHAuthorizationStatusAuthorized ||
                                    status == PHAuthorizationStatusLimited
                            scope.launch(Dispatchers.Main) {
                                currentOnResult(granted)
                            }
                        }
                    }

                    else -> currentOnResult(false)
                }
            }
        }
    }
}
