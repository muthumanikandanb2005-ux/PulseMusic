package com.manikandan.data.io

import com.manikandan.data.db.documentDirectory
import kotlinx.cinterop.ExperimentalForeignApi
import okio.FileSystem
import platform.Foundation.NSFileManager

actual fun fileSystem(): FileSystem = FileSystem.SYSTEM

@OptIn(ExperimentalForeignApi::class)
actual fun fileDir(): String {
    val dir = documentDirectory() + "/PulseMusic"
    NSFileManager.defaultManager.createDirectoryAtPath(
        path = dir,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    return dir
}
