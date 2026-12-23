package com.pulse.music.expect

import com.manikandan.domain.data.model.update.UpdateData
import com.manikandan.domain.notification.DesktopNotificationManager
import com.manikandan.logger.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform.getKoin
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Collections
import kotlin.system.exitProcess

private const val TAG = "AppUpdateJvm"
private val notifiedDesktopUpdateVersions: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

private fun queryLatestDesktopAssetUrl(isMacOS: Boolean): Pair<String, Long>? {
    return try {
        val url = URL("https://api.github.com/repos/muthumanikandanb2005-ux/PulseMusic/releases")
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        conn.setRequestProperty("User-Agent", "PulseMusicApp")
        conn.setRequestProperty("Accept", "application/vnd.github.v3+json")
        conn.connect()
        if (conn.responseCode in 200..299) {
            val jsonText = conn.inputStream.bufferedReader().use { it.readText() }
            val regex =
                if (isMacOS) {
                    val arch = System.getProperty("os.arch", "").lowercase()
                    val isArm = arch.contains("aarch64") || arch.contains("arm64")
                    val armRegex = """"browser_download_url":\s*"([^"]+?(?:arm64|aarch64)[^"]*?\.dmg)"""".toRegex(RegexOption.IGNORE_CASE)
                    val x64Regex = """"browser_download_url":\s*"([^"]+?(?:x86_64|x64|intel|amd64)[^"]*?\.dmg)"""".toRegex(RegexOption.IGNORE_CASE)
                    val anyDmgRegex = """"browser_download_url":\s*"([^"]+?\.dmg)"""".toRegex(RegexOption.IGNORE_CASE)
                    (if (isArm) armRegex.find(jsonText) else x64Regex.find(jsonText)) ?: anyDmgRegex.find(jsonText)
                } else {
                    """"browser_download_url":\s*"([^"]+?\.(?:exe|msi))"""".toRegex(RegexOption.IGNORE_CASE).find(jsonText)
                }
            if (regex != null) regex.groupValues[1] to 0L else null
        } else null
    } catch (e: Exception) {
        Logger.w(TAG, "Failed to query latest releases: ${e.message}")
        null
    }
}

actual suspend fun downloadAndInstallAppUpdate(
    update: UpdateData,
    onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long) -> Unit,
    onReadyToInstall: () -> Unit,
    onError: (String) -> Unit,
) = withContext(Dispatchers.IO) {
    val osName = System.getProperty("os.name", "")
    val isWindows = osName.contains("Windows", ignoreCase = true)
    val isMacOS = osName.contains("Mac", ignoreCase = true)
    val osArch = System.getProperty("os.arch", "")
    val isArm64 = osArch.contains("aarch64", ignoreCase = true) || osArch.contains("arm64", ignoreCase = true)
    val tag = if (update.tagName.isNotBlank()) update.tagName else "v4.2.13"

    try {
        val asset =
            if (isMacOS) {
                update.getMacDmgAsset(osArch)
            } else {
                update.getWindowsSetupAsset()
            }
        var downloadUrl = asset?.downloadUrl
        var totalSize = asset?.size ?: 0L

        if (downloadUrl == null) {
            Logger.i(TAG, "No direct desktop asset in update data, querying GitHub releases API...")
            val latestAsset = queryLatestDesktopAssetUrl(isMacOS = isMacOS)
            if (latestAsset != null) {
                downloadUrl = latestAsset.first
                totalSize = latestAsset.second
            }
        }

        if (!isWindows && !isMacOS) {
            openUrl(downloadUrl ?: "https://github.com/muthumanikandanb2005-ux/PulseMusic/releases/tag/$tag")
            onReadyToInstall()
            return@withContext
        }

        val defaultFileName =
            if (isMacOS) {
                val archSuffix = if (isArm64) "arm64" else "x64"
                "PulseMusic-macOS-$archSuffix.dmg"
            } else {
                "PulseMusic-Windows-x64-Setup.exe"
            }

        if (downloadUrl == null) {
            downloadUrl = "https://github.com/muthumanikandanb2005-ux/PulseMusic/releases/download/$tag/$defaultFileName"
            Logger.i(TAG, "Falling back to dynamic installer URL: $downloadUrl")
        }

        Logger.i(TAG, "Starting desktop update download from: $downloadUrl")
        val tempDir = File(System.getProperty("java.io.tmpdir"), "PulseMusicUpdates")
        if (!tempDir.exists()) tempDir.mkdirs()

        val targetFileName =
            if (isMacOS) {
                "PulseMusic-macOS-$tag-${if (isArm64) "arm64" else "x64"}.dmg"
            } else {
                "PulseMusic-Windows-x64-Setup-$tag.exe"
            }
        val setupFile = File(tempDir, targetFileName)
        val partFile = File(tempDir, "$targetFileName.part")
        if (partFile.exists()) partFile.delete()

        try {
            downloadWithRedirects(downloadUrl, partFile, totalSize, onProgress)
        } catch (downloadEx: Exception) {
            Logger.w(TAG, "Initial download failed: ${downloadEx.message}, attempting fallback...")
            val fallbackUrl = "https://github.com/muthumanikandanb2005-ux/PulseMusic/releases/download/$tag/$defaultFileName"
            if (downloadUrl != fallbackUrl) {
                downloadWithRedirects(fallbackUrl, partFile, 0L, onProgress)
            } else {
                throw downloadEx
            }
        }

        if (!partFile.exists() || partFile.length() < 1024 * 1024) {
            onError("Downloaded update installer file is incomplete.")
            return@withContext
        }

        if (setupFile.exists()) setupFile.delete()
        if (!partFile.renameTo(setupFile)) {
            partFile.copyTo(setupFile, overwrite = true)
            partFile.delete()
        }

        onReadyToInstall()
        delay(1000)

        if (isWindows) {
            Logger.i(TAG, "Preparing detached update runner for Windows installer: ${setupFile.absolutePath}")
            val runnerFile = File(tempDir, "pulse_update_runner.bat")
            val batchScript = buildString {
                appendLine("@echo off")
                appendLine("timeout /t 2 /nobreak >nul")
                appendLine("taskkill /F /IM Pulse.exe >nul 2>&1")
                appendLine("timeout /t 1 /nobreak >nul")
                appendLine("\"${setupFile.absolutePath}\" /SP- /SILENT /FORCECLOSEAPPLICATIONS")
                appendLine("timeout /t 2 /nobreak >nul")
                appendLine("set \"PULSE_EXE=%LOCALAPPDATA%\\Programs\\Pulse Music\\Pulse.exe\"")
                appendLine("if exist \"%PULSE_EXE%\" (")
                appendLine("    start \"\" \"%PULSE_EXE%\"")
                appendLine(")")
                appendLine("exit")
            }
            runnerFile.writeText(batchScript)

            Logger.i(TAG, "Launching Windows update runner detached: ${runnerFile.absolutePath}")
            val pb = ProcessBuilder(
                "cmd.exe",
                "/c",
                "start",
                "\"PulseMusicUpdater\"",
                "/min",
                runnerFile.absolutePath
            )
            pb.directory(tempDir)
            pb.start()
            delay(500)
            exitProcess(0)
        } else {
            // macOS: open mounts the .dmg in Finder so the user can drag Pulse Music to Applications cleanly.
            ProcessBuilder("open", setupFile.absolutePath).start()
        }
    } catch (e: Exception) {
        Logger.e(TAG, "Error downloading update: ${e.message}", e)
        runCatching { openUrl("https://github.com/muthumanikandanb2005-ux/PulseMusic/releases") }
        onError(e.message ?: "Failed to download update. Opened releases page in browser.")
    }
}

private fun downloadWithRedirects(
    urlStr: String,
    destination: File,
    expectedTotal: Long,
    onProgress: (Float, Long, Long) -> Unit,
    maxRedirects: Int = 10,
) {
    var currentUrl = urlStr
    var redirects = 0
    while (redirects < maxRedirects) {
        val url = URL(currentUrl)
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 30000
        conn.readTimeout = 60000
        conn.instanceFollowRedirects = false
        conn.setRequestProperty("User-Agent", "PulseMusicApp/3.2.3")
        conn.connect()

        val status = conn.responseCode
        if (status in 300..399) {
            val location = conn.getHeaderField("Location")
                ?: throw IOException("Redirect without Location header")
            currentUrl = location
            redirects++
            conn.disconnect()
            continue
        } else if (status in 200..299) {
            val contentLength = if (conn.contentLengthLong > 0) conn.contentLengthLong else expectedTotal
            conn.inputStream.use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var bytesRead: Int
                    var downloaded: Long = 0
                    var lastReportTime = 0L

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        downloaded += bytesRead
                        val now = System.currentTimeMillis()
                        if (now - lastReportTime > 100 || (contentLength > 0 && downloaded == contentLength)) {
                            lastReportTime = now
                            val progress = if (contentLength > 0) downloaded.toFloat() / contentLength.toFloat() else 0f
                            onProgress(progress, downloaded, contentLength)
                        }
                    }
                }
            }
            conn.disconnect()
            return
        } else {
            conn.disconnect()
            throw IOException("HTTP error $status while downloading update")
        }
    }
    throw IOException("Too many redirects ($redirects)")
}

actual fun notifyAppUpdateAvailable(update: UpdateData) {
    val cleanVersion = update.cleanVersion()
    if (cleanVersion.isBlank() || !notifiedDesktopUpdateVersions.add(cleanVersion)) {
        return
    }
    runCatching {
        val notificationManager = getKoin().getOrNull<DesktopNotificationManager>() ?: return
        val summary = update.formatNotificationSummary(maxLines = 3)
        notificationManager.post(
            id = "pulse_app_update_$cleanVersion",
            title = "Pulse Music v$cleanVersion Available",
            message = "${update.displayTitle()}\n$summary",
        )
    }.onFailure { e ->
        Logger.w(TAG, "Failed to post desktop update notification: ${e.message}")
    }
}
