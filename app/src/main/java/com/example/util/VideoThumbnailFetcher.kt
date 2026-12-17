package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.os.Build
import android.util.Size
import coil.ImageLoader
import coil.annotation.ExperimentalCoilApi
import coil.decode.DataSource
import coil.disk.DiskCache
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.memory.MemoryCache
import coil.request.Options
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "3gp", "mov", "avi")

/**
 * Lightweight Coil Fetcher for local video frames, bounded by a Semaphore so
 * 3GB-4GB RAM phones never allocate excessive native decoder buffers.
 */
class VideoFrameFetcher(
    private val file: File,
    private val options: Options,
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        return decodeSemaphore.withPermit {
            val bitmap = extractThumbnail(file) ?: return@withPermit null
            DrawableResult(
                drawable = BitmapDrawable(options.context.resources, bitmap),
                isSampled = true,
                dataSource = DataSource.DISK,
            )
        }
    }

    private fun extractThumbnail(file: File): Bitmap? {
        if (!file.exists() || !file.canRead()) return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ThumbnailUtils.createVideoThumbnail(file, Size(256, 256), null)
            } else {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(file.absolutePath)
                    val frame = retriever.getFrameAtTime(
                        1_000_000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    ) ?: retriever.frameAtTime
                    frame?.let { scaleDownIfNeeded(it, 256) }
                } finally {
                    retriever.release()
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun scaleDownIfNeeded(source: Bitmap, maxEdge: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxEdge && height <= maxEdge) return source
        val ratio = minOf(maxEdge.toFloat() / width, maxEdge.toFloat() / height)
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(source, targetW, targetH, true)
        if (scaled !== source) {
            source.recycle()
        }
        return scaled
    }

    class Factory : Fetcher.Factory<File> {
        override fun create(data: File, options: Options, imageLoader: ImageLoader): Fetcher? {
            val ext = data.extension.lowercase(Locale.ROOT)
            return if (ext in VIDEO_EXTENSIONS) {
                VideoFrameFetcher(data, options)
            } else {
                null
            }
        }
    }

    companion object {
        private val decodeSemaphore = Semaphore(permits = 2)
    }
}

object VaultImageLoader {
    private const val PREVIEW_CACHE_DIR = "coil_preview_cache"
    private const val MAX_DISK_CACHE_BYTES = 32L * 1024L * 1024L // 32 MB capped temp cache

    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            instance ?: buildLoader(context.applicationContext).also { instance = it }
        }
    }

    private fun buildLoader(appContext: Context): ImageLoader {
        return ImageLoader.Builder(appContext)
            .components {
                add(VideoFrameFetcher.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(appContext)
                    .maxSizePercent(0.15)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(appContext.cacheDir, PREVIEW_CACHE_DIR))
                    .maxSizeBytes(MAX_DISK_CACHE_BYTES)
                    .build()
            }
            .allowRgb565(true)
            .crossfade(120)
            .build()
    }

    suspend fun clearTemporaryCache(context: Context) {
        val appContext = context.applicationContext
        clearMemoryCache(appContext)
        withContext(Dispatchers.IO) {
            clearDiskAndCacheDir(appContext)
        }
    }

    fun clearMemoryCache(context: Context) {
        runCatching {
            instance?.memoryCache?.clear()
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearDiskAndCacheDir(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            instance?.diskCache?.clear()
        }
        runCatching {
            appContext.cacheDir?.listFiles()?.forEach { child ->
                child.deleteRecursively()
            }
        }
    }
}
