package com.manikandan.data.mediaservice.mac

import com.manikandan.logger.Logger
import com.sun.jna.Callback
import com.sun.jna.CallbackReference
import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.Pointer
import com.sun.jna.Structure
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Collections
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "MacOSMediaIntegration"

/**
 * MPNowPlayingPlaybackState constants
 */
object MPNowPlayingPlaybackState {
    const val Unknown = 0
    const val Playing = 1
    const val Paused = 2
    const val Stopped = 3
    const val Interrupted = 4
}

/**
 * MPRemoteCommandHandlerStatus constants
 */
object MPRemoteCommandHandlerStatus {
    const val Success = 0
    const val NoSuchContent = 1
    const val NoActionableNowPlayingItem = 2
    const val DeviceNotFound = 3
    const val CommandFailed = 4
}

/**
 * Now Playing info keys - These are the actual string values of the constants
 * Found by inspecting the MediaPlayer framework symbols
 */
object MPMediaItemProperty {
    // These are the actual runtime values of the NSString constants
    const val Title = "title"
    const val Artist = "artist"
    const val Album = "albumTitle"
    const val PlaybackDuration = "playbackDuration"
    const val Artwork = "artwork"
}

object MPNowPlayingInfoProperty {
    // These constants use their full names as values
    const val ElapsedPlaybackTime = "MPNowPlayingInfoPropertyElapsedPlaybackTime"
    const val PlaybackRate = "MPNowPlayingInfoPropertyPlaybackRate"
    const val DefaultPlaybackRate = "MPNowPlayingInfoPropertyDefaultPlaybackRate"
    const val PlaybackQueueIndex = "MPNowPlayingInfoPropertyPlaybackQueueIndex"
    const val PlaybackQueueCount = "MPNowPlayingInfoPropertyPlaybackQueueCount"
    const val MediaType = "MPNowPlayingInfoPropertyMediaType"
}

/**
 * Helper object to get MediaPlayer framework constants
 * The constants are NSString* symbols exported from the framework
 */
object MPConstants {
    private var loaded = false
    private val constants = mutableMapOf<String, Pointer?>()

    private fun ensureLoaded() {
        if (loaded) return
        try {
            // Load MediaPlayer framework to access its exported symbols
            val lib =
                com.sun.jna.NativeLibrary
                    .getInstance("MediaPlayer")

            // Get the actual NSString* constant values from the framework
            val symbolNames =
                listOf(
                    "MPMediaItemPropertyTitle",
                    "MPMediaItemPropertyArtist",
                    "MPMediaItemPropertyAlbumTitle",
                    "MPMediaItemPropertyPlaybackDuration",
                    "MPMediaItemPropertyArtwork",
                    "MPNowPlayingInfoPropertyElapsedPlaybackTime",
                    "MPNowPlayingInfoPropertyPlaybackRate",
                    "MPNowPlayingInfoPropertyDefaultPlaybackRate",
                    "MPNowPlayingInfoPropertyPlaybackQueueIndex",
                    "MPNowPlayingInfoPropertyPlaybackQueueCount",
                    "MPNowPlayingInfoPropertyMediaType",
                )

            for (name in symbolNames) {
                try {
                    val symbolPtr = lib.getGlobalVariableAddress(name)
                    // The symbol is a pointer to NSString*, so we need to dereference it
                    val nsStringPtr = symbolPtr.getPointer(0)
                    constants[name] = nsStringPtr
                    Logger.d(TAG, "Loaded constant $name: $nsStringPtr")
                } catch (e: Exception) {
                    Logger.w(TAG, "Could not load constant $name: ${e.message}")
                }
            }
            loaded = true
        } catch (e: Exception) {
            Logger.e(TAG, "Failed to load MediaPlayer constants: ${e.message}", e)
        }
    }

    fun get(name: String): Pointer? {
        ensureLoaded()
        return constants[name]
    }

    // Convenience methods
    val title: Pointer? get() = get("MPMediaItemPropertyTitle")
    val artist: Pointer? get() = get("MPMediaItemPropertyArtist")
    val album: Pointer? get() = get("MPMediaItemPropertyAlbumTitle")
    val playbackDuration: Pointer? get() = get("MPMediaItemPropertyPlaybackDuration")
    val artwork: Pointer? get() = get("MPMediaItemPropertyArtwork")
    val elapsedPlaybackTime: Pointer? get() = get("MPNowPlayingInfoPropertyElapsedPlaybackTime")
    val playbackRate: Pointer? get() = get("MPNowPlayingInfoPropertyPlaybackRate")
    val defaultPlaybackRate: Pointer? get() = get("MPNowPlayingInfoPropertyDefaultPlaybackRate")
    val playbackQueueIndex: Pointer? get() = get("MPNowPlayingInfoPropertyPlaybackQueueIndex")
    val playbackQueueCount: Pointer? get() = get("MPNowPlayingInfoPropertyPlaybackQueueCount")
    val mediaType: Pointer? get() = get("MPNowPlayingInfoPropertyMediaType")
}

/**
 * Listener interface for remote commands from macOS
 */
interface MacOSRemoteCommandListener {
    fun onPlay()

    fun onPause()

    fun onTogglePlayPause()

    fun onStop()

    fun onNextTrack()

    fun onPreviousTrack()

    fun onSeekForward()

    fun onSeekBackward()

    fun onChangePlaybackPosition(positionSeconds: Double)
}

/**
 * Data class for Now Playing info
 */
data class NowPlayingInfo(
    val title: String,
    val artist: String,
    val album: String = "",
    val durationSeconds: Double,
    val elapsedTimeSeconds: Double = 0.0,
    val playbackRate: Double = 1.0,
    val artworkUrl: String? = null,
    val queueIndex: Int = 0,
    val queueCount: Int = 1,
)

/**
 * Block descriptor structure for Objective-C blocks
 */
@Structure.FieldOrder("reserved", "size", "copy_helper", "dispose_helper", "signature")
class BlockDescriptor : Structure() {
    @JvmField
    var reserved: Long = 0

    @JvmField
    var size: Long = 0

    @JvmField
    var copy_helper: Pointer? = null

    @JvmField
    var dispose_helper: Pointer? = null

    @JvmField
    var signature: Pointer? = null
}

/**
 * Block literal structure for Objective-C blocks
 * This is a simplified version - in production you might need more fields
 */
@Structure.FieldOrder("isa", "flags", "reserved", "invoke", "descriptor")
class BlockLiteral : Structure() {
    @JvmField
    var isa: Pointer? = null

    @JvmField
    var flags: Int = 0

    @JvmField
    var reserved: Int = 0

    @JvmField
    var invoke: Pointer? = null

    @JvmField
    var descriptor: Pointer? = null

    companion object {
        // Block flags
        const val BLOCK_HAS_COPY_DISPOSE = (1 shl 25)
        const val BLOCK_HAS_CTOR = (1 shl 26)
        const val BLOCK_IS_GLOBAL = (1 shl 28)
        const val BLOCK_HAS_STRET = (1 shl 29)
        const val BLOCK_HAS_SIGNATURE = (1 shl 30)
    }
}

/**
 * JNA interface for loading dynamic libraries
 */
private interface DynamicLibrary : Library {
    companion object {
        fun load(name: String): DynamicLibrary? =
            try {
                Native.load(name, DynamicLibrary::class.java)
            } catch (e: Exception) {
                null
            }
    }
}

/**
 * `dispatch_function_t` — kept top-level so JNA can build its trampoline without fighting the
 * accessibility of an enclosing private type.
 */
internal interface DispatchWork : Callback {
    fun invoke(context: Pointer?)
}

/**
 * Runs work on the AppKit main queue.
 *
 * ## Why this is needed
 * Conveyor's launcher keeps thread 0 for the Cocoa event loop (`conveyor::run_cocoa_event_loop`)
 * and starts the JVM on a separate pthread, so in a packaged `.app` neither `main()` nor anything
 * Koin builds with `createdAtStart` runs on the main thread. MediaPlayer.framework does not
 * register its command handlers from there, which is why Now Playing works under `gradle run` —
 * where there is no launcher and `main()` owns thread 0 — but not in the shipped app.
 *
 * The queue is reachable because AWT keeps a CFRunLoop on thread 0, and that run loop drains the
 * main dispatch queue.
 */
private object MainQueue {
    private interface LibC : Library {
        /** Darwin: returns 1 on the initial (main) thread. */
        fun pthread_main_np(): Int
    }

    private interface Dispatch : Library {
        fun dispatch_sync_f(
            queue: Pointer,
            context: Pointer?,
            work: DispatchWork,
        )
    }

    private val libc: LibC? = runCatching { Native.load("c", LibC::class.java) }.getOrNull()
    private val dispatch: Dispatch? = runCatching { Native.load("System", Dispatch::class.java) }.getOrNull()

    /** `dispatch_get_main_queue()` is `&_dispatch_main_q`, so the symbol address is the queue. */
    private val mainQueue: Pointer? =
        runCatching {
            com.sun.jna.NativeLibrary
                .getInstance("System")
                .getGlobalVariableAddress("_dispatch_main_q")
        }.getOrNull()

    fun isMainThread(): Boolean = libc?.pthread_main_np() == 1

    /**
     * Runs [block] on the main queue and waits for it.
     *
     * Returns false when the hop is impossible (symbols unavailable) so the caller can decide;
     * a thrown [block] is rethrown here rather than crossing back into libdispatch, where an
     * escaping exception would abort the process.
     */
    fun runSync(block: () -> Unit): Boolean {
        // dispatch_sync onto the queue we are already on would deadlock.
        if (isMainThread()) {
            block()
            return true
        }
        val d = dispatch ?: return false
        val q = mainQueue ?: return false
        var failure: Throwable? = null
        val work =
            object : DispatchWork {
                override fun invoke(context: Pointer?) {
                    runCatching { block() }.onFailure { failure = it }
                }
            }
        d.dispatch_sync_f(q, null, work)
        failure?.let { throw it }
        return true
    }
}

/**
 * Main class for macOS Media Integration
 * Handles Now Playing Center and Remote Command Center
 */
class MacOSMediaIntegration private constructor() {
    private val initialized = AtomicBoolean(false)
    private var remoteCommandListener: MacOSRemoteCommandListener? = null

    // Keep references to prevent garbage collection
    private val blockCallbacks = Collections.synchronizedList(mutableListOf<Callback>())
    private val blockMemories = Collections.synchronizedList(mutableListOf<Memory>())

    // Bounded LRU cache for MPMediaItemArtwork objects so track artwork doesn't leak native memory
    private val artworkCache =
        object : LinkedHashMap<String, Pointer>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pointer>): Boolean {
                if (size > MAX_ARTWORK_CACHE_ENTRIES) {
                    runCatching { ObjC.release(eldest.value) }
                    return true
                }
                return false
            }
        }
    private val artworkCacheLock = Any()
    private var currentArtworkUrl: String? = null

    companion object {
        private const val MAX_ARTWORK_CACHE_ENTRIES = 12
        private const val MAX_ARTWORK_BYTES = 4 * 1024 * 1024

        @Volatile
        private var instance: MacOSMediaIntegration? = null

        @Volatile
        private var frameworkLoaded = false

        fun getInstance(): MacOSMediaIntegration =
            instance ?: synchronized(this) {
                instance ?: MacOSMediaIntegration().also { instance = it }
            }

        /**
         * Check if running on macOS
         */
        fun isSupported(): Boolean = Platform.isMac()

        /**
         * Load the MediaPlayer framework
         * This must be called before using any MediaPlayer APIs
         */
        private fun loadMediaPlayerFramework(): Boolean {
            if (frameworkLoaded) return true

            return try {
                // Load the MediaPlayer framework
                // On macOS, frameworks are located at /System/Library/Frameworks/
                val frameworkPath = "/System/Library/Frameworks/MediaPlayer.framework/MediaPlayer"
                System.load(frameworkPath)
                frameworkLoaded = true
                Logger.d(TAG, "MediaPlayer framework loaded successfully")
                true
            } catch (e: UnsatisfiedLinkError) {
                // Try alternative approach - just reference the framework classes
                // They may be loaded on-demand by the Objective-C runtime
                Logger.w(TAG, "Could not load MediaPlayer framework directly: ${e.message}")
                // Check if classes are available
                val cls = ObjC.cls("MPNowPlayingInfoCenter")
                if (cls != null) {
                    frameworkLoaded = true
                    Logger.d(TAG, "MediaPlayer classes available via runtime")
                    true
                } else {
                    Logger.e(TAG, "MediaPlayer framework not available")
                    false
                }
            } catch (e: Exception) {
                Logger.e(TAG, "Failed to load MediaPlayer framework: ${e.message}", e)
                false
            }
        }
    }

    /**
     * Initialize the media integration
     * Must be called from the main thread
     */
    fun initialize(): Boolean {
        if (!isSupported()) {
            Logger.w(TAG, "MacOS media integration not supported on this platform")
            return false
        }

        if (initialized.get()) {
            Logger.d(TAG, "Already initialized")
            return true
        }

        // MediaPlayer.framework registers its command handlers against the main thread. In a
        // packaged .app this method runs on the JVM's own pthread, not thread 0 — see [MainQueue].
        var result = false
        val reachedMainQueue =
            runCatching { MainQueue.runSync { result = initializeOnMainThread() } }
                .onFailure { Logger.e(TAG, "Main-queue init threw: ${it.message}", it) }
                .getOrDefault(false)

        if (!reachedMainQueue) {
            Logger.e(TAG, "Could not reach the main queue; media integration stays disabled")
            return false
        }
        return result
    }

    /** Body of [initialize]; must run on the main thread. */
    private fun initializeOnMainThread(): Boolean {
        try {
            // Load MediaPlayer framework first
            if (!loadMediaPlayerFramework()) {
                Logger.e(TAG, "Failed to load MediaPlayer framework")
                return false
            }

            // Get the shared MPRemoteCommandCenter
            val commandCenter = getRemoteCommandCenter()
            if (commandCenter == null) {
                Logger.e(TAG, "Failed to get MPRemoteCommandCenter")
                return false
            }

            // Setup remote commands
            setupRemoteCommands(commandCenter)

            initialized.set(true)
            Logger.d(TAG, "MacOS media integration initialized successfully (main thread)")
            return true
        } catch (e: Exception) {
            Logger.e(TAG, "Failed to initialize MacOS media integration: ${e.message}", e)
            return false
        }
    }

    /**
     * Set the listener for remote commands
     */
    fun setRemoteCommandListener(listener: MacOSRemoteCommandListener?) {
        this.remoteCommandListener = listener
    }

    /**
     * Update Now Playing info
     */
    fun updateNowPlayingInfo(info: NowPlayingInfo) {
        if (!isSupported() || !initialized.get()) {
            Logger.w(TAG, "updateNowPlayingInfo: Not supported or not initialized")
            return
        }

        try {
            ObjC.autoreleasePool {
                val infoCenter = getNowPlayingInfoCenter() ?: return@autoreleasePool
                val dict = ObjC.nsMutableDictionary() ?: return@autoreleasePool
                try {
                    MPConstants.title?.let { key ->
                        val v = ObjC.nsString(info.title)
                        try {
                            if (v != null) ObjC.dictionarySetObject(dict, v, key)
                        } finally {
                            ObjC.cfRelease(v)
                        }
                    }

                    MPConstants.artist?.let { key ->
                        val v = ObjC.nsString(info.artist)
                        try {
                            if (v != null) ObjC.dictionarySetObject(dict, v, key)
                        } finally {
                            ObjC.cfRelease(v)
                        }
                    }

                    if (info.album.isNotEmpty()) {
                        MPConstants.album?.let { key ->
                            val v = ObjC.nsString(info.album)
                            try {
                                if (v != null) ObjC.dictionarySetObject(dict, v, key)
                            } finally {
                                ObjC.cfRelease(v)
                            }
                        }
                    }

                    MPConstants.playbackDuration?.let { key ->
                        ObjC.nsNumber(info.durationSeconds)?.let { ObjC.dictionarySetObject(dict, it, key) }
                    }
                    MPConstants.elapsedPlaybackTime?.let { key ->
                        ObjC.nsNumber(info.elapsedTimeSeconds)?.let { ObjC.dictionarySetObject(dict, it, key) }
                    }
                    MPConstants.playbackRate?.let { key ->
                        ObjC.nsNumber(info.playbackRate)?.let { ObjC.dictionarySetObject(dict, it, key) }
                    }
                    MPConstants.defaultPlaybackRate?.let { key ->
                        ObjC.nsNumber(1.0)?.let { ObjC.dictionarySetObject(dict, it, key) }
                    }
                    MPConstants.playbackQueueIndex?.let { key ->
                        ObjC.nsNumber(info.queueIndex)?.let { ObjC.dictionarySetObject(dict, it, key) }
                    }
                    MPConstants.playbackQueueCount?.let { key ->
                        ObjC.nsNumber(info.queueCount)?.let { ObjC.dictionarySetObject(dict, it, key) }
                    }
                    MPConstants.mediaType?.let { key ->
                        ObjC.nsNumber(1)?.let { ObjC.dictionarySetObject(dict, it, key) }
                    }

                    ObjC.msg(infoCenter, "setNowPlayingInfo:", dict)
                } finally {
                    ObjC.release(dict)
                }
            }
        } catch (e: Exception) {
            Logger.e(TAG, "Failed to update now playing info: ${e.message}", e)
        }
    }

    /**
     * Update playback state
     */
    fun updatePlaybackState(isPlaying: Boolean) {
        if (!isSupported() || !initialized.get()) return

        try {
            val infoCenter = getNowPlayingInfoCenter() ?: return
            val state = if (isPlaying) MPNowPlayingPlaybackState.Playing else MPNowPlayingPlaybackState.Paused
            ObjC.msg(infoCenter, "setPlaybackState:", state)
            Logger.d(TAG, "Updated playback state: ${if (isPlaying) "Playing" else "Paused"}")
        } catch (e: Exception) {
            Logger.e(TAG, "Failed to update playback state: ${e.message}", e)
        }
    }

    /**
     * Update the enabled state of remote command buttons
     * @param hasNext Whether there is a next track available
     * @param hasPrevious Whether there is a previous track available
     * @param canSeek Whether seeking is supported
     */
    fun updateCommandsEnabled(
        hasNext: Boolean,
        hasPrevious: Boolean,
        canSeek: Boolean = true,
    ) {
        if (!isSupported() || !initialized.get()) return

        try {
            val commandCenter = getRemoteCommandCenter() ?: return

            // Note: Objective-C BOOL is actually a signed char (1 byte)
            // We use Byte (1 or 0) instead of Boolean for proper JNA mapping
            val nextEnabled: Byte = if (hasNext) 1 else 0
            val prevEnabled: Byte = if (hasPrevious) 1 else 0
            val seekEnabled: Byte = if (canSeek) 1 else 0

            // Update next track command
            val nextCommand = ObjC.msg(commandCenter, "nextTrackCommand")
            if (nextCommand != null) {
                setCommandEnabled(nextCommand, nextEnabled)
                Logger.d(TAG, "Next command enabled: $hasNext")
            }

            // Update previous track command
            val prevCommand = ObjC.msg(commandCenter, "previousTrackCommand")
            if (prevCommand != null) {
                setCommandEnabled(prevCommand, prevEnabled)
                Logger.d(TAG, "Previous command enabled: $hasPrevious")
            }

            // Update seek commands
            val seekForwardCommand = ObjC.msg(commandCenter, "seekForwardCommand")
            if (seekForwardCommand != null) {
                setCommandEnabled(seekForwardCommand, seekEnabled)
            }

            val seekBackwardCommand = ObjC.msg(commandCenter, "seekBackwardCommand")
            if (seekBackwardCommand != null) {
                setCommandEnabled(seekBackwardCommand, seekEnabled)
            }

            val changePositionCommand = ObjC.msg(commandCenter, "changePlaybackPositionCommand")
            if (changePositionCommand != null) {
                setCommandEnabled(changePositionCommand, seekEnabled)
            }
        } catch (e: Exception) {
            Logger.e(TAG, "Failed to update commands enabled state: ${e.message}", e)
        }
    }

    /**
     * Set enabled state on a command using proper Objective-C BOOL type
     * Note: On ARM64 and x86_64, BOOL is passed as int in objc_msgSend
     */
    private fun setCommandEnabled(
        command: Pointer,
        enabled: Byte,
    ) {
        // Use int for BOOL - on modern macOS/ARM64, BOOL is promoted to int in variadic functions
        val enabledInt = enabled.toInt()
        ObjCRuntime.INSTANCE.objc_msgSend(command, ObjC.sel("setEnabled:"), enabledInt)
    }

    /**
     * Update elapsed time (for seek bar progress)
     */
    fun updateElapsedTime(
        elapsedSeconds: Double,
        playbackRate: Double = 1.0,
    ) {
        if (!isSupported() || !initialized.get()) return

        try {
            ObjC.autoreleasePool {
                val infoCenter = getNowPlayingInfoCenter() ?: return@autoreleasePool
                val currentInfo = ObjC.msg(infoCenter, "nowPlayingInfo") ?: return@autoreleasePool
                val mutableInfo = ObjC.msg(currentInfo, "mutableCopy") ?: return@autoreleasePool
                try {
                    val elapsedKey = MPConstants.elapsedPlaybackTime
                    val elapsedValue = ObjC.nsNumber(elapsedSeconds)
                    if (elapsedKey != null && elapsedValue != null) {
                        ObjC.dictionarySetObject(mutableInfo, elapsedValue, elapsedKey)
                    }

                    val rateKey = MPConstants.playbackRate
                    val rateValue = ObjC.nsNumber(playbackRate)
                    if (rateKey != null && rateValue != null) {
                        ObjC.dictionarySetObject(mutableInfo, rateValue, rateKey)
                    }

                    ObjC.msg(infoCenter, "setNowPlayingInfo:", mutableInfo)
                } finally {
                    ObjC.release(mutableInfo)
                }
            }
        } catch (e: Exception) {
            Logger.e(TAG, "Failed to update elapsed time: ${e.message}", e)
        }
    }

    /**
     * Clear Now Playing info
     */
    fun clearNowPlayingInfo() {
        if (!isSupported() || !initialized.get()) return

        try {
            val infoCenter = getNowPlayingInfoCenter() ?: return
            ObjC.msg(infoCenter, "setNowPlayingInfo:", null as Pointer?)
            ObjC.msg(infoCenter, "setPlaybackState:", MPNowPlayingPlaybackState.Stopped)
            Logger.d(TAG, "Cleared now playing info")
        } catch (e: Exception) {
            Logger.e(TAG, "Failed to clear now playing info: ${e.message}", e)
        }
    }

    /**
     * Release resources
     */
    fun release() {
        if (!isSupported()) return

        try {
            clearNowPlayingInfo()
            disableRemoteCommands()
            remoteCommandListener = null
            synchronized(artworkCacheLock) {
                artworkCache.values.forEach { ptr -> runCatching { ObjC.release(ptr) } }
                artworkCache.clear()
                currentArtworkUrl = null
            }
            blockCallbacks.clear()
            blockMemories.clear()
            initialized.set(false)
            Logger.d(TAG, "Released MacOS media integration")
        } catch (e: Exception) {
            Logger.e(TAG, "Failed to release: ${e.message}", e)
        }
    }

    // ============ Artwork Methods ============

    /**
     * Load artwork from URL and update Now Playing info
     * This should be called from a coroutine
     */
    suspend fun loadAndSetArtwork(artworkUrl: String?) {
        if (artworkUrl.isNullOrEmpty()) {
            return
        }

        // Reuse cached MPMediaItemArtwork without hitting network; still re-attach because
        // updateNowPlayingInfo replaces the metadata dictionary on every track transition.
        val cachedArtwork =
            synchronized(artworkCacheLock) {
                artworkCache[artworkUrl]
            }
        if (cachedArtwork != null) {
            currentArtworkUrl = artworkUrl
            updateNowPlayingArtwork(cachedArtwork)
            return
        }

        try {
            val imageData =
                withContext(Dispatchers.IO) {
                    downloadImageData(artworkUrl)
                } ?: return

            val artwork = createArtwork(imageData)
            if (artwork != null) {
                synchronized(artworkCacheLock) {
                    artworkCache[artworkUrl] = artwork
                    currentArtworkUrl = artworkUrl
                }
                updateNowPlayingArtwork(artwork)
            }
        } catch (e: Exception) {
            Logger.e(TAG, "Error loading artwork: ${e.message}", e)
        }
    }

    /**
     * Download image data from URL with strict timeouts and size ceiling.
     */
    private fun downloadImageData(urlString: String): ByteArray? =
        try {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                requestMethod = "GET"
            }
            try {
                if (conn.responseCode !in 200..299) {
                    null
                } else if (conn.contentLengthLong > MAX_ARTWORK_BYTES) {
                    null
                } else {
                    conn.inputStream.use { input ->
                        val bytes = input.readNBytes(MAX_ARTWORK_BYTES + 1)
                        if (bytes.size > MAX_ARTWORK_BYTES) null else bytes
                    }
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Logger.e(TAG, "Failed to download image: ${e.message}")
            null
        }

    /**
     * Create MPMediaItemArtwork from image data, freeing intermediate Cocoa allocations.
     */
    private fun createArtwork(imageData: ByteArray): Pointer? {
        return try {
            ObjC.autoreleasePool {
                val nsData = createNSData(imageData) ?: return@autoreleasePool null
                val nsImage =
                    try {
                        createNSImage(nsData)
                    } finally {
                        ObjC.release(nsData)
                    } ?: return@autoreleasePool null

                try {
                    val artworkClass = ObjC.cls("MPMediaItemArtwork") ?: return@autoreleasePool null
                    val allocated = ObjC.msg(artworkClass, "alloc") ?: return@autoreleasePool null
                    val artwork = ObjC.msg(allocated, "initWithImage:", nsImage)
                    if (artwork == null) {
                        ObjC.release(allocated)
                        return@autoreleasePool createArtworkWithBounds(nsImage)
                    }
                    artwork
                } finally {
                    ObjC.release(nsImage)
                }
            }
        } catch (e: Exception) {
            Logger.e(TAG, "Failed to create artwork: ${e.message}", e)
            null
        }
    }

    /**
     * Create NSData from byte array. NSData initWithBytes:length: copies bytes internally, so
     * temporary JNA native Memory is garbage-collected right after construction.
     */
    private fun createNSData(bytes: ByteArray): Pointer? {
        if (bytes.isEmpty()) return null
        val nsDataClass = ObjC.cls("NSData") ?: return null
        val nativeMemory = Memory(bytes.size.toLong())
        nativeMemory.write(0, bytes, 0, bytes.size)

        val allocated = ObjC.msg(nsDataClass, "alloc") ?: return null
        val data =
            ObjCRuntime.INSTANCE.objc_msgSend(
                allocated,
                ObjC.sel("initWithBytes:length:"),
                nativeMemory,
                bytes.size.toLong(),
            )
        if (data == null) {
            ObjC.release(allocated)
        }
        return data
    }

    /**
     * Create NSImage from NSData
     */
    private fun createNSImage(nsData: Pointer): Pointer? {
        val nsImageClass = ObjC.cls("NSImage") ?: return null
        val allocated = ObjC.msg(nsImageClass, "alloc") ?: return null
        val image = ObjC.msg(allocated, "initWithData:", nsData)
        if (image == null) {
            ObjC.release(allocated)
        }
        return image
    }

    /**
     * Alternative method to create artwork with bounds
     */
    private fun createArtworkWithBounds(nsImage: Pointer): Pointer? {
        Logger.w(TAG, "createArtworkWithBounds not implemented")
        return null
    }

    /**
     * Update the current now playing info with artwork
     */
    private fun updateNowPlayingArtwork(artwork: Pointer) {
        try {
            ObjC.autoreleasePool {
                val infoCenter = getNowPlayingInfoCenter() ?: return@autoreleasePool
                val currentInfo = ObjC.msg(infoCenter, "nowPlayingInfo") ?: return@autoreleasePool
                val mutableInfo = ObjC.msg(currentInfo, "mutableCopy") ?: return@autoreleasePool
                try {
                    MPConstants.artwork?.let { artworkKey ->
                        ObjC.dictionarySetObject(mutableInfo, artwork, artworkKey)
                    }
                    ObjC.msg(infoCenter, "setNowPlayingInfo:", mutableInfo)
                } finally {
                    ObjC.release(mutableInfo)
                }
            }
        } catch (e: Exception) {
            Logger.e(TAG, "Failed to update artwork: ${e.message}", e)
        }
    }

    // ============ Private helper methods ============

    private fun getNowPlayingInfoCenter(): Pointer? {
        val cls = ObjC.cls("MPNowPlayingInfoCenter") ?: return null
        return ObjC.msg(cls, "defaultCenter")
    }

    private fun getRemoteCommandCenter(): Pointer? {
        val cls = ObjC.cls("MPRemoteCommandCenter") ?: return null
        return ObjC.msg(cls, "sharedCommandCenter")
    }

    /**
     * Create a simple block that calls back to Kotlin
     * This is a simplified implementation - for production, consider using a library like JObjC
     */
    private fun createCommandHandler(handler: (Pointer?) -> Int): Pointer? {
        // Create a callback
        val callback =
            object : Callback {
                @Suppress("unused")
                fun invoke(
                    block: Pointer?,
                    event: Pointer?,
                ): Int {
                    Logger.d(TAG, "Block callback invoked! block=$block, event=$event")
                    return try {
                        handler(event)
                    } catch (e: Exception) {
                        Logger.e(TAG, "Command handler error: ${e.message}", e)
                        MPRemoteCommandHandlerStatus.CommandFailed
                    }
                }
            }

        // Keep reference to prevent GC
        blockCallbacks.add(callback)
        Logger.d(TAG, "Created callback: $callback")

        // Get the callback function pointer using CallbackReference
        val callbackPointer = CallbackReference.getFunctionPointer(callback)

        // Create block descriptor
        val descriptorSize = 40L // Size of BlockDescriptor
        val descriptorMemory = Memory(descriptorSize)
        descriptorMemory.clear()
        descriptorMemory.setLong(0, 0) // reserved
        descriptorMemory.setLong(8, 32) // size of block literal
        blockMemories.add(descriptorMemory)

        // Create block literal
        val blockSize = 32L
        val blockMemory = Memory(blockSize)
        blockMemory.clear()

        // Get NSConcreteStackBlock class (or use global block)
        val nsConcreteGlobalBlock =
            ObjC.cls("__NSGlobalBlock__")
                ?: ObjC.cls("NSBlock")
                ?: return null

        blockMemory.setPointer(0, nsConcreteGlobalBlock) // isa
        blockMemory.setInt(8, BlockLiteral.BLOCK_IS_GLOBAL) // flags
        blockMemory.setInt(12, 0) // reserved
        blockMemory.setPointer(16, callbackPointer) // invoke
        blockMemory.setPointer(24, descriptorMemory) // descriptor

        blockMemories.add(blockMemory)

        return blockMemory
    }

    private fun setupRemoteCommands(commandCenter: Pointer) {
        // Play command
        setupCommand(commandCenter, "playCommand") { _ ->
            remoteCommandListener?.onPlay()
            MPRemoteCommandHandlerStatus.Success
        }

        // Pause command
        setupCommand(commandCenter, "pauseCommand") { _ ->
            remoteCommandListener?.onPause()
            MPRemoteCommandHandlerStatus.Success
        }

        // Toggle play/pause command
        setupCommand(commandCenter, "togglePlayPauseCommand") { _ ->
            remoteCommandListener?.onTogglePlayPause()
            MPRemoteCommandHandlerStatus.Success
        }

        // Stop command
        setupCommand(commandCenter, "stopCommand") { _ ->
            remoteCommandListener?.onStop()
            MPRemoteCommandHandlerStatus.Success
        }

        // Next track command
        setupCommand(commandCenter, "nextTrackCommand") { _ ->
            remoteCommandListener?.onNextTrack()
            MPRemoteCommandHandlerStatus.Success
        }

        // Previous track command
        setupCommand(commandCenter, "previousTrackCommand") { _ ->
            remoteCommandListener?.onPreviousTrack()
            MPRemoteCommandHandlerStatus.Success
        }

        // Seek forward command
        setupCommand(commandCenter, "seekForwardCommand") { _ ->
            remoteCommandListener?.onSeekForward()
            MPRemoteCommandHandlerStatus.Success
        }

        // Seek backward command
        setupCommand(commandCenter, "seekBackwardCommand") { _ ->
            remoteCommandListener?.onSeekBackward()
            MPRemoteCommandHandlerStatus.Success
        }

        // Change playback position command (for seek bar scrubbing)
        setupChangePositionCommand(commandCenter)

        Logger.d(TAG, "Remote commands setup completed")
    }

    private fun setupCommand(
        commandCenter: Pointer,
        commandName: String,
        handler: (Pointer?) -> Int,
    ) {
        try {
            val command = ObjC.msg(commandCenter, commandName) ?: return

            // Enable the command using proper BOOL type (Byte)
            setCommandEnabled(command, 1)

            // Create handler block
            val handlerBlock = createCommandHandler(handler)
            if (handlerBlock != null) {
                ObjC.msg(command, "addTargetWithHandler:", handlerBlock)
            }
            Logger.d(TAG, "Setup command: $commandName")
        } catch (e: Exception) {
            Logger.e(TAG, "Failed to setup command $commandName: ${e.message}", e)
        }
    }

    private fun setupChangePositionCommand(commandCenter: Pointer) {
        try {
            val command = ObjC.msg(commandCenter, "changePlaybackPositionCommand") ?: return

            // Enable the command using proper BOOL type (Byte)
            setCommandEnabled(command, 1)

            // Create handler that extracts position from event
            val handlerBlock =
                createCommandHandler { event ->
                    Logger.d(TAG, "changePlaybackPositionCommand handler invoked! event=$event")
                    if (event != null) {
                        try {
                            // Get positionTime from MPChangePlaybackPositionCommandEvent
                            // Use ObjCRuntimeDouble for double return value (works on both ARM64 and x86_64)
                            val positionTime =
                                ObjCRuntimeDouble.INSTANCE.objc_msgSend(
                                    event,
                                    ObjC.sel("positionTime"),
                                )
                            Logger.d(TAG, "Seek position from system: $positionTime seconds")
                            remoteCommandListener?.onChangePlaybackPosition(positionTime)
                        } catch (e: Exception) {
                            Logger.e(TAG, "Failed to get position time: ${e.message}", e)
                        }
                    } else {
                        Logger.w(TAG, "changePlaybackPositionCommand: event is null!")
                    }
                    MPRemoteCommandHandlerStatus.Success
                }

            if (handlerBlock != null) {
                ObjC.msg(command, "addTargetWithHandler:", handlerBlock)
                Logger.d(TAG, "Setup command: changePlaybackPositionCommand with handler block: $handlerBlock")
            } else {
                Logger.e(TAG, "Failed to create handler block for changePlaybackPositionCommand")
            }
        } catch (e: Exception) {
            Logger.e(TAG, "Failed to setup changePlaybackPositionCommand: ${e.message}", e)
        }
    }

    private fun disableRemoteCommands() {
        try {
            val commandCenter = getRemoteCommandCenter() ?: return

            val commands =
                listOf(
                    "playCommand",
                    "pauseCommand",
                    "togglePlayPauseCommand",
                    "stopCommand",
                    "nextTrackCommand",
                    "previousTrackCommand",
                    "seekForwardCommand",
                    "seekBackwardCommand",
                    "changePlaybackPositionCommand",
                )

            for (commandName in commands) {
                val command = ObjC.msg(commandCenter, commandName)
                if (command != null) {
                    setCommandEnabled(command, 0) // Disable using proper BOOL type
                    ObjC.msg(command, "removeTarget:", null as Pointer?)
                }
            }
        } catch (e: Exception) {
            Logger.e(TAG, "Failed to disable remote commands: ${e.message}", e)
        }
    }
}