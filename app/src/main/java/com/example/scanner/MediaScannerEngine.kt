package com.example.scanner

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import com.example.model.MediaOriginTag
import com.example.model.MediaType
import com.example.model.RecoverableMedia
import com.example.model.RecoverySummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Collections
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume

data class ScanProgressUpdate(
    val currentPath: String,
    val scannedDirectories: Int,
    val estimatedProgress: Float,
    val newPhotos: List<RecoverableMedia>,
    val newVideos: List<RecoverableMedia>,
)

class MediaScannerEngine(private val context: Context?) {

    companion object {
        val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif")
        val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "3gp", "mov", "avi")

        const val RECOVERED_PHOTOS_SUBFOLDER = "RecoveredPhotos"
        const val RECOVERED_VIDEOS_SUBFOLDER = "RecoveredVideos"
        const val LEGACY_RECOVERED_FOLDER = "RecoveredMedia"

        private val TRASH_PREFIX_REGEX = Regex("^\\.trashed-\\d+-", RegexOption.IGNORE_CASE)
        private const val WORKER_COUNT = 4
        private const val THROTTLE_MS = 90L

        private val PRIORITY_RELATIVE_PATHS = listOf(
            ".thumbnails",
            ".trash",
            ".Trash",
            ".recycle",
            ".RecycleBin",
            "RecycleBin",
            "DCIM/.thumbnails",
            "Pictures/.thumbnails",
            "Movies/.thumbnails",
            "WhatsApp/Media/.Sent",
            "WhatsApp/Media/.Private",
            "WhatsApp/Media/.Statuses",
            "WhatsApp/Media/.Links",
            "Android/media/com.whatsapp/WhatsApp/Media/.Sent",
            "Android/media/com.whatsapp/WhatsApp/Media/.Private",
            "Android/media/com.whatsapp/WhatsApp/Media/.Statuses",
            "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/Sent",
            "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/Sent",
            "Telegram/Telegram Images",
            "Telegram/Telegram Video",
            "Telegram/.Private",
            "Android/data/org.telegram.messenger/cache",
            "Android/data/org.telegram.messenger/files",
            "Android/data/com.whatsapp/cache",
            "Android/data",
        )
    }

    /**
     * Discovers internal storage and any removable SD card / OTG storage volumes.
     */
    fun discoverStorageRoots(): List<File> {
        val seenCanonical = LinkedHashSet<String>()
        val roots = mutableListOf<File>()

        fun addIfValid(dir: File?) {
            if (dir == null || !dir.exists() || !dir.isDirectory || !dir.canRead()) return
            val canonical = try {
                dir.canonicalPath
            } catch (_: Throwable) {
                dir.absolutePath
            }
            if (seenCanonical.add(canonical)) {
                roots.add(dir)
            }
        }

        // 1. Primary internal shared storage
        addIfValid(Environment.getExternalStorageDirectory())

        // 2. StorageManager volumes (API 30+ exposes volume.directory)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val storageManager =
                    context?.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
                storageManager?.storageVolumes?.forEach { volume ->
                    addIfValid(volume.directory)
                }
            } catch (_: Throwable) {
                // Ignore if restricted
            }
        }

        // 3. Derive SD card / secondary volume roots via getExternalFilesDirs(null)
        try {
            context?.getExternalFilesDirs(null)?.forEach { appDir ->
                if (appDir != null) {
                    var current: File? = appDir
                    while (current != null) {
                        val parent = current.parentFile
                        if (current.name == "Android" && parent != null) {
                            addIfValid(parent)
                            break
                        }
                        current = parent
                    }
                }
            }
        } catch (_: Throwable) {
            // Ignore
        }

        // 4. Fallback scan of /storage for mounted SD card UUID folders
        try {
            val storageDir = File("/storage")
            storageDir.listFiles()?.forEach { child ->
                val name = child.name
                if (name != "emulated" && name != "self" && child.isDirectory && child.canRead()) {
                    addIfValid(child)
                }
            }
        } catch (_: Throwable) {
            // Ignore
        }

        return roots
    }

    /**
     * Multi-threaded IO scan targeting hidden/deleted remnants first, then recursively
     * scanning internal storage and SD cards.
     */
    suspend fun scanAllMedia(
        roots: List<File>,
        onProgress: (ScanProgressUpdate) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val visitedDirs = ConcurrentHashMap.newKeySet<String>()
        val discoveredFilePaths = ConcurrentHashMap.newKeySet<String>()
        val queue = ConcurrentLinkedQueue<File>()
        val pendingDirCount = AtomicInteger(0)
        val scannedDirCount = AtomicInteger(0)
        val lastEmitMs = AtomicLong(0L)

        val photoBatch = Collections.synchronizedList(mutableListOf<RecoverableMedia>())
        val videoBatch = Collections.synchronizedList(mutableListOf<RecoverableMedia>())
        val emitMutex = Mutex()

        fun enqueueDir(dir: File) {
            if (!dir.exists() || !dir.isDirectory || !dir.canRead()) return
            if (isExcludedOutputDir(dir)) return
            val canonical = safeCanonicalPath(dir)
            if (visitedDirs.add(canonical)) {
                pendingDirCount.incrementAndGet()
                queue.offer(dir)
            }
        }

        // Seed priority hidden/remnant paths first so users see recoverable files rapidly
        for (root in roots) {
            for (rel in PRIORITY_RELATIVE_PATHS) {
                enqueueDir(File(root, rel))
            }
        }
        // Seed storage roots for full recursive traversal
        for (root in roots) {
            enqueueDir(root)
        }

        val initialSeedCount = pendingDirCount.get().coerceAtLeast(1)

        suspend fun flushProgress(currentPath: String, force: Boolean = false) {
            val now = System.currentTimeMillis()
            if (!force && now - lastEmitMs.get() < THROTTLE_MS) return
            emitMutex.withLock {
                val nowLocked = System.currentTimeMillis()
                if (!force && nowLocked - lastEmitMs.get() < THROTTLE_MS) return
                lastEmitMs.set(nowLocked)

                val photosOut = synchronized(photoBatch) {
                    if (photoBatch.isEmpty()) emptyList()
                    else photoBatch.toList().also { photoBatch.clear() }
                }
                val videosOut = synchronized(videoBatch) {
                    if (videoBatch.isEmpty()) emptyList()
                    else videoBatch.toList().also { videoBatch.clear() }
                }

                val scanned = scannedDirCount.get()
                val remaining = pendingDirCount.get().coerceAtLeast(0)
                val denominator = (scanned + remaining).coerceAtLeast(initialSeedCount)
                val rawProgress = if (denominator == 0) 0f else scanned.toFloat() / denominator.toFloat()
                val boundedProgress = if (force && remaining == 0) 1f else rawProgress.coerceIn(0.03f, 0.98f)

                onProgress(
                    ScanProgressUpdate(
                        currentPath = currentPath,
                        scannedDirectories = scanned,
                        estimatedProgress = boundedProgress,
                        newPhotos = photosOut,
                        newVideos = videosOut,
                    )
                )
            }
        }

        coroutineScope {
            val workers = (0 until WORKER_COUNT).map {
                async(Dispatchers.IO) {
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val dir = queue.poll()
                        if (dir == null) {
                            if (pendingDirCount.get() <= 0) break
                            kotlinx.coroutines.delay(15L)
                            continue
                        }

                        try {
                            processDirectory(
                                dir = dir,
                                enqueueSubdir = ::enqueueDir,
                                discoveredFilePaths = discoveredFilePaths,
                                photoBatch = photoBatch,
                                videoBatch = videoBatch,
                            )
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: SecurityException) {
                            // Gracefully skip OS-protected Android/data subdirectories
                        } catch (_: Throwable) {
                            // Skip unreadable directory without interrupting scan
                        } finally {
                            scannedDirCount.incrementAndGet()
                            pendingDirCount.decrementAndGet()
                            flushProgress(dir.absolutePath, force = false)
                        }
                    }
                }
            }
            workers.awaitAll()
        }

        flushProgress(
            currentPath = roots.firstOrNull()?.absolutePath ?: "",
            force = true,
        )
    }

    private fun processDirectory(
        dir: File,
        enqueueSubdir: (File) -> Unit,
        discoveredFilePaths: MutableSet<String>,
        photoBatch: MutableList<RecoverableMedia>,
        videoBatch: MutableList<RecoverableMedia>,
    ) {
        val children = dir.listFiles() ?: return
        var hasNoMedia = false
        for (child in children) {
            if (child.name.equals(".nomedia", ignoreCase = true)) {
                hasNoMedia = true
                break
            }
        }

        for (child in children) {
            if (child.isDirectory) {
                enqueueSubdir(child)
            } else if (child.isFile) {
                val length = child.length()
                if (length <= 0L) continue

                val ext = resolveMediaExtension(child.name) ?: continue
                val canonical = safeCanonicalPath(child)
                if (!discoveredFilePaths.add(canonical)) continue

                val mediaType = when {
                    ext in IMAGE_EXTENSIONS -> MediaType.PHOTO
                    ext in VIDEO_EXTENSIONS -> MediaType.VIDEO
                    else -> continue
                }

                val originTag = classifyOrigin(child.absolutePath, child.name, hasNoMedia)
                val isHiddenOrRemnant = originTag != MediaOriginTag.STORAGE

                val item = RecoverableMedia(
                    path = child.absolutePath,
                    name = child.name,
                    sizeBytes = length,
                    lastModifiedMs = child.lastModified(),
                    type = mediaType,
                    originTag = originTag,
                    extension = ext,
                    isHiddenOrRemnant = isHiddenOrRemnant,
                    mimeType = mimeTypeFor(ext, mediaType),
                )

                if (mediaType == MediaType.PHOTO) {
                    synchronized(photoBatch) { photoBatch.add(item) }
                } else {
                    synchronized(videoBatch) { videoBatch.add(item) }
                }
            }
        }
    }

    /**
     * Copies selected files into /Internal Storage/RecoveredMedia/Photos or /Videos
     * using a 64KB reusable buffer and triggers MediaScannerConnection.scanFile().
     */
    suspend fun recoverFiles(
        items: List<RecoverableMedia>,
        onItemProcessed: (processed: Int, total: Int) -> Unit,
    ): RecoverySummary = withContext(Dispatchers.IO) {
        val downloadsRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val photosDir = File(downloadsRoot, RECOVERED_PHOTOS_SUBFOLDER).apply { mkdirs() }
        val videosDir = File(downloadsRoot, RECOVERED_VIDEOS_SUBFOLDER).apply { mkdirs() }

        val buffer = ByteArray(64 * 1024)
        var recoveredPhotos = 0
        var recoveredVideos = 0
        var failed = 0
        val pathsToScan = mutableListOf<String>()
        val mimeTypesToScan = mutableListOf<String>()

        items.forEachIndexed { index, item ->
            currentCoroutineContext().ensureActive()
            val source = File(item.path)
            val targetDir = if (item.type == MediaType.PHOTO) photosDir else videosDir
            val cleanName = sanitizeRecoveredFileName(item.name, item.extension)
            val destination = resolveUniqueDestination(targetDir, cleanName)

            val copied = try {
                if (!source.exists() || !source.canRead()) {
                    false
                } else {
                    FileInputStream(source).use { input ->
                        FileOutputStream(destination).use { output ->
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                            }
                            output.fd.sync()
                        }
                    }
                    true
                }
            } catch (_: Throwable) {
                destination.delete()
                false
            }

            if (copied) {
                if (item.type == MediaType.PHOTO) recoveredPhotos++ else recoveredVideos++
                pathsToScan.add(destination.absolutePath)
                mimeTypesToScan.add(item.mimeType)
            } else {
                failed++
            }
            onItemProcessed(index + 1, items.size)
        }

        if (pathsToScan.isNotEmpty()) {
            scanMediaFilesIntoGallery(pathsToScan, mimeTypesToScan)
        }

        RecoverySummary(
            recoveredPhotosCount = recoveredPhotos,
            recoveredVideosCount = recoveredVideos,
            failedCount = failed,
            photosDestination = photosDir.absolutePath,
            videosDestination = videosDir.absolutePath,
        )
    }

    private suspend fun scanMediaFilesIntoGallery(
        paths: List<String>,
        mimeTypes: List<String>,
    ) = suspendCancellableCoroutine { continuation ->
        val appCtx = context?.applicationContext
        if (appCtx == null) {
            if (continuation.isActive) continuation.resume(Unit)
            return@suspendCancellableCoroutine
        }
        val remaining = AtomicInteger(paths.size)
        try {
            MediaScannerConnection.scanFile(
                appCtx,
                paths.toTypedArray(),
                mimeTypes.toTypedArray(),
            ) { _, _ ->
                if (remaining.decrementAndGet() <= 0 && continuation.isActive) {
                    continuation.resume(Unit)
                }
            }
        } catch (_: Throwable) {
            if (continuation.isActive) {
                continuation.resume(Unit)
            }
        }
    }

    private fun isExcludedOutputDir(dir: File): Boolean {
        val path = dir.absolutePath
        val name = dir.name
        return name.equals(RECOVERED_PHOTOS_SUBFOLDER, ignoreCase = true) ||
            name.equals(RECOVERED_VIDEOS_SUBFOLDER, ignoreCase = true) ||
            name.equals(LEGACY_RECOVERED_FOLDER, ignoreCase = true) ||
            path.contains("/$RECOVERED_PHOTOS_SUBFOLDER", ignoreCase = true) ||
            path.contains("/$RECOVERED_VIDEOS_SUBFOLDER", ignoreCase = true) ||
            path.contains("/$LEGACY_RECOVERED_FOLDER", ignoreCase = true)
    }

    private fun safeCanonicalPath(file: File): String {
        return try {
            file.canonicalPath
        } catch (_: Throwable) {
            file.absolutePath
        }
    }

    private fun resolveMediaExtension(fileName: String): String? {
        val lower = fileName.lowercase(Locale.ROOT)
        val dotIndex = lower.lastIndexOf('.')
        if (dotIndex <= 0 || dotIndex == lower.lastIndex) return null
        val ext = lower.substring(dotIndex + 1)
        return if (ext in IMAGE_EXTENSIONS || ext in VIDEO_EXTENSIONS) ext else null
    }

    private fun classifyOrigin(
        fullPath: String,
        fileName: String,
        dirHasNoMedia: Boolean,
    ): MediaOriginTag {
        val lowerPath = fullPath.lowercase(Locale.ROOT)
        val lowerName = fileName.lowercase(Locale.ROOT)
        return when {
            lowerName.startsWith(".trashed-") ||
                lowerPath.contains("/.trash") ||
                lowerPath.contains("/.recycle") ||
                lowerPath.contains("/recyclebin") -> MediaOriginTag.TRASH
            lowerPath.contains("/.thumbnails") -> MediaOriginTag.THUMBNAIL
            lowerPath.contains("whatsapp") &&
                (lowerPath.contains("/.sent") ||
                    lowerPath.contains("/.private") ||
                    lowerPath.contains("/.statuses") ||
                    lowerPath.contains("/.links") ||
                    lowerPath.contains("/sent")) -> MediaOriginTag.WHATSAPP
            lowerPath.contains("telegram") -> MediaOriginTag.TELEGRAM
            lowerPath.contains("/android/data/") -> MediaOriginTag.APP_CACHE
            dirHasNoMedia || lowerPath.contains("/.") -> MediaOriginTag.NOMEDIA
            else -> MediaOriginTag.STORAGE
        }
    }

    private fun sanitizeRecoveredFileName(originalName: String, fallbackExt: String): String {
        var cleaned = originalName.replace(TRASH_PREFIX_REGEX, "")
        if (cleaned.startsWith(".")) {
            cleaned = cleaned.trimStart('.')
        }
        if (cleaned.isBlank()) {
            cleaned = "recovered_${System.currentTimeMillis()}.$fallbackExt"
        }
        return cleaned
    }

    private fun resolveUniqueDestination(dir: File, fileName: String): File {
        var candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate

        val dotIndex = fileName.lastIndexOf('.')
        val base = if (dotIndex > 0) fileName.substring(0, dotIndex) else fileName
        val ext = if (dotIndex > 0) fileName.substring(dotIndex) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(dir, "${base}_$counter$ext")
            counter++
        }
        return candidate
    }

    private fun mimeTypeFor(ext: String, type: MediaType): String {
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "mp4" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "3gp" -> "video/3gpp"
            "mov" -> "video/quicktime"
            "avi" -> "video/x-msvideo"
            else -> if (type == MediaType.PHOTO) "image/*" else "video/*"
        }
    }
}
