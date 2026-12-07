package com.pulse.music.expect.ui

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFRelease
import platform.SystemConfiguration.SCNetworkReachabilityCreateWithName
import platform.SystemConfiguration.SCNetworkReachabilityFlagsVar
import platform.SystemConfiguration.SCNetworkReachabilityGetFlags
import platform.SystemConfiguration.kSCNetworkReachabilityFlagsIsWWAN

@OptIn(ExperimentalForeignApi::class)
actual fun isCellularNetwork(): Boolean =
    runCatching {
        val reachability = SCNetworkReachabilityCreateWithName(null, "8.8.8.8") ?: return false
        try {
            memScoped {
                val flags = alloc<SCNetworkReachabilityFlagsVar>()
                if (SCNetworkReachabilityGetFlags(reachability, flags.ptr)) {
                    (flags.value.toUInt() and kSCNetworkReachabilityFlagsIsWWAN.toUInt()) != 0u
                } else {
                    false
                }
            }
        } finally {
            CFRelease(reachability)
        }
    }.getOrDefault(false)
