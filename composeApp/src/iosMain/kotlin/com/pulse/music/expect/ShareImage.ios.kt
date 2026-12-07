package com.pulse.music.expect

import com.manikandan.logger.Logger
import com.pulse.music.toNSData
import com.pulse.music.topMostViewController
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Foundation.*
import platform.UIKit.*

private const val TAG = "ShareImage.ios"

@OptIn(ExperimentalForeignApi::class)
actual suspend fun saveImageToDevice(
    bytes: ByteArray,
    fileName: String,
): Boolean =
    withContext(Dispatchers.Main) {
        runCatching {
            val image = UIImage.imageWithData(bytes.toNSData()) ?: return@runCatching false
            UIImageWriteToSavedPhotosAlbum(image, null, null, null)
            true
        }.getOrElse { error ->
            Logger.e(TAG, "Could not save $fileName to Photos: ${error.message}")
            false
        }
    }

@OptIn(ExperimentalForeignApi::class)
actual suspend fun shareImage(
    bytes: ByteArray,
    fileName: String,
    chooserTitle: String,
): Boolean =
    withContext(Dispatchers.Main) {
        runCatching {
            val sanitizedName = fileName.ifBlank { "pulse_share.png" }
            val tempPath = NSTemporaryDirectory() + sanitizedName
            val written = bytes.toNSData().writeToFile(tempPath, atomically = true)
            if (!written) return@runCatching false

            val presenter = topMostViewController() ?: return@runCatching false
            val fileUrl = NSURL.fileURLWithPath(tempPath)
            val sheet =
                UIActivityViewController(
                    activityItems = listOf(fileUrl),
                    applicationActivities = null,
                )
            sheet.popoverPresentationController?.sourceView = presenter.view
            presenter.presentViewController(sheet, animated = true, completion = null)
            true
        }.getOrElse { error ->
            Logger.e(TAG, "Could not share $fileName: ${error.message}")
            false
        }
    }

actual fun isSnapchatAvailable(): Boolean {
    val snapUrl = NSURL.URLWithString("snapchat://") ?: return false
    return runCatching {
        UIApplication.sharedApplication.canOpenURL(snapUrl)
    }.getOrDefault(false)
}

actual suspend fun shareToSnapchat(
    bytes: ByteArray,
    fileName: String,
    songTitle: String,
    artistName: String,
    deepLinkUrl: String,
    caption: String,
): Boolean {
    val chooserTitle = caption.ifBlank { "$songTitle - $artistName" }
    return shareImage(bytes = bytes, fileName = fileName, chooserTitle = chooserTitle)
}
