package com.pulse.music.expect.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun openEqResult(audioSessionId: Int): OpenEqLauncher =
    remember {
        object : OpenEqLauncher {
            override fun launch() {
                // iOS handles equalizer in-app via Audio Effects Settings.
            }
        }
    }
