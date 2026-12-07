package com.pulse.music


actual fun getPlatform(): Platform = Platform.Desktop

actual fun getDesktopOsName(): String = System.getProperty("os.name") ?: "jvm"