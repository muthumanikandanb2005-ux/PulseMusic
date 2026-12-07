package com.pulse.music.expect

import com.manikandan.logger.Logger
import com.pulse.music.topMostViewController
import multiplatform.network.cmptoast.showToast
import platform.Foundation.NSURL
import platform.UIKit.*

private const val TAG = "OpenUrl.ios"

actual fun openUrl(url: String) {
    val nsUrl = NSURL.URLWithString(url)
    if (nsUrl == null) {
        Logger.w(TAG, "Invalid URL: $url")
        showToast("Could not open the link")
        return
    }
    UIApplication.sharedApplication.openURL(
        nsUrl,
        options = emptyMap<Any?, Any>(),
        completionHandler = { success ->
            if (!success) {
                Logger.w(TAG, "openURL returned false for $url")
            }
        },
    )
}

actual fun shareUrl(
    title: String,
    url: String,
) {
    val presenter = topMostViewController()
    if (presenter == null) {
        copyToClipboard(title, url)
        showToast("Copied to clipboard")
        return
    }
    val items = listOfNotNull(url.takeIf { it.isNotBlank() })
    val sheet = UIActivityViewController(activityItems = items, applicationActivities = null)
    sheet.popoverPresentationController?.sourceView = presenter.view
    presenter.presentViewController(sheet, animated = true, completion = null)
}
