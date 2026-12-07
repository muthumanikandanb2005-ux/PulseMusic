package com.pulse.music.expect

import com.manikandan.data.db.documentDirectory
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager

@OptIn(ExperimentalForeignApi::class)
actual fun getDownloadFolderPath(): String {
    val path = documentDirectory() + "/Downloads"
    val fm = NSFileManager.defaultManager
    if (!fm.fileExistsAtPath(path)) {
        fm.createDirectoryAtPath(
            path = path,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
    }
    return path
}
