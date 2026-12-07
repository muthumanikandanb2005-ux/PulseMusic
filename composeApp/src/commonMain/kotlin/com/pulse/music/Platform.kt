package com.pulse.music

sealed class Platform {
    object Android : Platform()
    object iOS : Platform()
    object Desktop : Platform()

    fun osName(): String = when (this) {
        Android -> "android"
        iOS -> "iOS"
        Desktop -> getDesktopOsName()
    }
}

expect fun getPlatform(): Platform

expect fun getDesktopOsName(): String