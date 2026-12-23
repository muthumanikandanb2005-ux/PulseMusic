package com.pulse.music.expect

import com.manikandan.domain.data.model.update.UpdateData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual suspend fun downloadAndInstallAppUpdate(
    update: UpdateData,
    onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long) -> Unit,
    onReadyToInstall: () -> Unit,
    onError: (String) -> Unit,
) {
    // Sandboxed iOS apps cannot sideload arbitrary binaries directly; open the release page so
    // the user can install/update the signed IPA via TestFlight/AltStore/App Store.
    val releaseUrl =
        update.assets
            .firstOrNull { it.name.endsWith(".ipa", ignoreCase = true) }
            ?.downloadUrl
            ?: "https://github.com/muthumanikandanb2005-ux/PulseMusic/releases/tag/${update.tagName}"
    onProgress(1f, 0L, 0L)
    withContext(Dispatchers.Main) {
        openUrl(releaseUrl)
    }
    onReadyToInstall()
}

actual fun notifyAppUpdateAvailable(update: UpdateData) {
    // No-op on iOS (App Store / AltStore / TestFlight handles OS update banners).
}
