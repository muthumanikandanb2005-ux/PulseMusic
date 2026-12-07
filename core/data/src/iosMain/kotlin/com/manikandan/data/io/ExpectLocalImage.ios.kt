package com.manikandan.data.io

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.dataWithContentsOfURL
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
actual suspend fun readLocalImageBytes(uri: String): ByteArray? =
    withContext(Dispatchers.IO) {
        if (uri.isBlank()) return@withContext null
        val nsData: NSData? =
            if (uri.startsWith("file://") || uri.contains("://")) {
                NSURL.URLWithString(uri)?.let { NSData.dataWithContentsOfURL(it) }
            } else {
                NSData.dataWithContentsOfFile(uri)
            }
        val data = nsData ?: return@withContext null
        val length = data.length.toInt()
        if (length <= 0 || length > 16 * 1024 * 1024) return@withContext null
        val bytes = ByteArray(length)
        bytes.usePinned { pinned ->
            data.bytes?.let { src ->
                memcpy(pinned.addressOf(0), src, data.length)
            }
        }
        bytes
    }
