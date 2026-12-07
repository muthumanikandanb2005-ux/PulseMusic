package com.pulse.music.expect.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import platform.AVFAudio.*
import platform.CoreGraphics.CGRectZero
import platform.MediaPlayer.MPVolumeView
import platform.UIKit.UISlider

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberDeviceVolumeController(): DeviceVolumeController? {
    val audioSession = remember { AVAudioSession.sharedInstance() }
    val hiddenVolumeView = remember { MPVolumeView(frame = CGRectZero.readValue()).apply { alpha = 0.0 } }
    var fraction by remember { mutableFloatStateOf(audioSession.outputVolume.coerceIn(0f, 1f)) }

    LaunchedEffect(audioSession) {
        while (isActive) {
            val current = audioSession.outputVolume.coerceIn(0f, 1f)
            if (current != fraction) {
                fraction = current
            }
            delay(250L)
        }
    }

    return remember {
        object : DeviceVolumeController {
            override val volumeFraction: Float
                get() = fraction

            override fun setVolumeFraction(fraction: Float) {
                val clamped = fraction.coerceIn(0f, 1f)
                fractionStateUpdate(clamped)
                runCatching {
                    val slider = hiddenVolumeView.subviews.firstOrNull { it is UISlider } as? UISlider
                    slider?.setValue(clamped, animated = false)
                }
            }

            private fun fractionStateUpdate(value: Float) {
                fraction = value
            }
        }
    }
}
