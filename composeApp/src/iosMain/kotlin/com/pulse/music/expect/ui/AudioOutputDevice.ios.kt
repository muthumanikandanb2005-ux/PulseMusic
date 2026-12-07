package com.pulse.music.expect.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import platform.AVFAudio.*
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue

@Composable
actual fun rememberCurrentAudioOutputDevice(): AudioOutputDevice {
    var device by remember { mutableStateOf(resolveCurrentIosOutputDevice()) }

    DisposableEffect(Unit) {
        val observer =
            NSNotificationCenter.defaultCenter.addObserverForName(
                name = AVAudioSessionRouteChangeNotification,
                `object` = AVAudioSession.sharedInstance(),
                queue = NSOperationQueue.mainQueue,
            ) { _ ->
                device = resolveCurrentIosOutputDevice()
            }
        onDispose {
            NSNotificationCenter.defaultCenter.removeObserver(observer)
        }
    }

    return device
}

private fun resolveCurrentIosOutputDevice(): AudioOutputDevice {
    val outputs = AVAudioSession.sharedInstance().currentRoute.outputs
    val desc = outputs.firstOrNull() as? AVAudioSessionPortDescription
        ?: return AudioOutputDevice(name = "iPhone Speaker", isSpeaker = true)
    val portType = desc.portType
    val portName = desc.portName
    return when (portType) {
        AVAudioSessionPortBluetoothA2DP,
        AVAudioSessionPortBluetoothHFP,
        AVAudioSessionPortBluetoothLE,
        -> AudioOutputDevice(
            name = portName.ifBlank { "Bluetooth Audio" },
            isBluetooth = true,
            isSpeaker = false,
        )

        AVAudioSessionPortHeadphones,
        AVAudioSessionPortUSBAudio,
        AVAudioSessionPortCarAudio,
        AVAudioSessionPortLineOut,
        -> AudioOutputDevice(
            name = portName.ifBlank { "Headphones" },
            isHeadphones = true,
            isSpeaker = false,
        )

        AVAudioSessionPortAirPlay,
        AVAudioSessionPortHDMI,
        -> AudioOutputDevice(
            name = portName.ifBlank { "AirPlay" },
            isSpeaker = true,
        )

        else -> AudioOutputDevice(
            name = portName.ifBlank { "iPhone Speaker" },
            isSpeaker = true,
        )
    }
}
