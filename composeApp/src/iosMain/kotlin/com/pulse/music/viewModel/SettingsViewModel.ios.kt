package com.pulse.music.viewModel

import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import com.eygraber.uri.Uri
import com.manikandan.common.Config
import com.manikandan.common.DB_NAME
import com.manikandan.common.SETTINGS_FILENAME
import com.manikandan.data.db.documentDirectory
import com.manikandan.domain.repository.CacheRepository
import com.manikandan.domain.repository.CommonRepository
import com.manikandan.logger.Logger
import com.pulse.music.extension.PulseZipCodec
import com.pulse.music.extension.bytesToMB
import com.pulse.music.toByteArray
import com.pulse.music.toNSData
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import multiplatform.network.cmptoast.ToastGravity
import multiplatform.network.cmptoast.showToast
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import org.jetbrains.compose.resources.getString
import platform.Foundation.*
import pulsemusic.composeapp.generated.resources.Res
import pulsemusic.composeapp.generated.resources.restore_success

private const val TAG = "SettingsViewModel.ios"

@OptIn(ExperimentalCoilApi::class, ExperimentalForeignApi::class)
actual suspend fun calculateDataFraction(cacheRepository: CacheRepository): SettingsStorageSectionFraction? =
    withContext(Dispatchers.Default) {
        val docDir = documentDirectory()
        val playerCache = cacheRepository.getCacheSize(Config.PLAYER_CACHE)
        val downloadCache = cacheRepository.getCacheSize(Config.DOWNLOAD_CACHE)
        val canvasCache = cacheRepository.getCacheSize(Config.CANVAS_CACHE)
        val thumbSize = (SingletonImageLoader.get(PlatformContext.INSTANCE).diskCache?.size ?: 0L).bytesToMB()
        val fsAttrs = NSFileManager.defaultManager.attributesOfFileSystemForPath(docDir, null)
        val totalBytes = (fsAttrs?.get(NSFileSystemSize) as? NSNumber)?.longLongValue ?: 0L
        val freeBytes = (fsAttrs?.get(NSFileSystemFreeSize) as? NSNumber)?.longLongValue ?: 0L
        if (totalBytes <= 0L) return@withContext null

        val totalMb = totalBytes.bytesToMB().toFloat()
        val freeMb = freeBytes.bytesToMB().toFloat()
        val docsMb = directorySizeBytes(docDir.toPath()).bytesToMB().toFloat()
        val cacheTotalMb =
            (playerCache.bytesToMB() + downloadCache.bytesToMB() + canvasCache.bytesToMB()).toFloat()
        val dbMb = (docsMb - cacheTotalMb).coerceAtLeast(0f)
        val usedMb = (totalMb - freeMb).coerceAtLeast(0f)
        val otherMb = (usedMb - docsMb - thumbSize.toFloat()).coerceAtLeast(0f)

        SettingsStorageSectionFraction(
            otherApp = otherMb / totalMb,
            downloadCache = downloadCache.bytesToMB().toFloat() / totalMb,
            playerCache = playerCache.bytesToMB().toFloat() / totalMb,
            canvasCache = canvasCache.bytesToMB().toFloat() / totalMb,
            thumbCache = thumbSize.toFloat() / totalMb,
            appDatabase = dbMb / totalMb,
            freeSpace = freeMb / totalMb,
        )
    }

@OptIn(ExperimentalForeignApi::class)
actual suspend fun restoreNative(
    commonRepository: CommonRepository,
    uri: Uri,
    getData: () -> Unit,
) {
    withContext(Dispatchers.IO) {
        val nsUrl = resolveIosUrl(uri.toString()) ?: return@withContext
        val scoped = nsUrl.startAccessingSecurityScopedResource()
        try {
            val zipData = NSData.dataWithContentsOfURL(nsUrl) ?: return@withContext
            val entries = PulseZipCodec.readZipEntries(zipData.toByteArray())
            val docDir = documentDirectory()
            val dsFile = "$SETTINGS_FILENAME.preferences_pb"
            entries[dsFile]?.let { bytes ->
                FileSystem.SYSTEM.write("$docDir/$dsFile".toPath()) {
                    write(bytes)
                }
            }
            entries[DB_NAME]?.let { bytes ->
                commonRepository.databaseDaoCheckpoint()
                commonRepository.closeDatabase()
                val dbPath = (commonRepository.getDatabasePath() ?: "$docDir/$DB_NAME").toPath()
                FileSystem.SYSTEM.write(dbPath) {
                    write(bytes)
                }
            }
            entries.forEach { (name, bytes) ->
                if (name.startsWith("Downloads/")) {
                    val target = "$docDir/$name".toPath()
                    target.parent?.let { FileSystem.SYSTEM.createDirectories(it, mustCreate = false) }
                    FileSystem.SYSTEM.write(target) {
                        write(bytes)
                    }
                }
            }
            withContext(Dispatchers.Main) {
                showToast(getString(Res.string.restore_success), ToastGravity.Bottom)
                getData()
            }
        } catch (e: Exception) {
            Logger.e(TAG, "iOS restore failed: ${e.message}")
        } finally {
            if (scoped) {
                nsUrl.stopAccessingSecurityScopedResource()
            }
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
actual suspend fun backupNative(
    commonRepository: CommonRepository,
    uri: Uri,
    backupDownloaded: Boolean,
) {
    withContext(Dispatchers.IO) {
        val targetUrl = resolveIosUrl(uri.toString()) ?: return@withContext
        val parentScoped = targetUrl.URLByDeletingLastPathComponent?.startAccessingSecurityScopedResource() ?: false
        val fileScoped = targetUrl.startAccessingSecurityScopedResource()
        try {
            val docDir = documentDirectory()
            val entries = LinkedHashMap<String, ByteArray>()

            val dsPath = "$docDir/$SETTINGS_FILENAME.preferences_pb".toPath()
            if (FileSystem.SYSTEM.exists(dsPath)) {
                entries["$SETTINGS_FILENAME.preferences_pb"] = FileSystem.SYSTEM.read(dsPath) { readByteArray() }
            }

            commonRepository.databaseDaoCheckpoint()
            val dbPath = (commonRepository.getDatabasePath() ?: "$docDir/$DB_NAME").toPath()
            if (FileSystem.SYSTEM.exists(dbPath)) {
                entries[DB_NAME] = FileSystem.SYSTEM.read(dbPath) { readByteArray() }
            }

            if (backupDownloaded) {
                val downloadsRoot = "$docDir/Downloads".toPath()
                if (FileSystem.SYSTEM.exists(downloadsRoot)) {
                    collectFilesRecursive(downloadsRoot, "Downloads", entries)
                }
            }

            val zipBytes = PulseZipCodec.writeStoredZip(entries)
            zipBytes.toNSData().writeToURL(targetUrl, atomically = true)
        } catch (e: Exception) {
            Logger.e(TAG, "iOS backup failed: ${e.message}")
        } finally {
            if (fileScoped) targetUrl.stopAccessingSecurityScopedResource()
            if (parentScoped) targetUrl.URLByDeletingLastPathComponent?.stopAccessingSecurityScopedResource()
        }
    }
}

actual fun getPackageName(): String = NSBundle.mainBundle.bundleIdentifier ?: "com.pulse.music"

actual fun getFileDir(): String = documentDirectory()

actual fun changeLanguageNative(code: String) {
    val normalized = if (code == "id-ID") "in-ID" else code
    val defaults = NSUserDefaults.standardUserDefaults
    defaults.setObject(listOf(normalized), forKey = "AppleLanguages")
    defaults.synchronize()
}

private fun resolveIosUrl(raw: String): NSURL? =
    if (raw.startsWith("file://") || raw.contains("://")) {
        NSURL.URLWithString(raw)
    } else {
        NSURL.fileURLWithPath(raw)
    }

private fun directorySizeBytes(dir: Path): Long {
    if (!FileSystem.SYSTEM.exists(dir)) return 0L
    var total = 0L
    FileSystem.SYSTEM.listOrNull(dir).orEmpty().forEach { child ->
        val meta = FileSystem.SYSTEM.metadataOrNull(child) ?: return@forEach
        total +=
            if (meta.isDirectory) {
                directorySizeBytes(child)
            } else {
                meta.size ?: 0L
            }
    }
    return total
}

private fun collectFilesRecursive(
    dir: Path,
    prefix: String,
    out: MutableMap<String, ByteArray>,
) {
    FileSystem.SYSTEM.listOrNull(dir).orEmpty().forEach { child ->
        val meta = FileSystem.SYSTEM.metadataOrNull(child) ?: return@forEach
        val entryName = "$prefix/${child.name}"
        if (meta.isDirectory) {
            collectFilesRecursive(child, entryName, out)
        } else {
            out[entryName] = FileSystem.SYSTEM.read(child) { readByteArray() }
        }
    }
}

actual suspend fun releaseIdlePlayerAndTrimMemory(platformContext: PlatformContext) {
    withContext(Dispatchers.Main) {
        runCatching { SingletonImageLoader.get(platformContext).memoryCache?.clear() }
    }
}
