package com.example.model

import androidx.compose.runtime.Immutable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MediaType {
    PHOTO,
    VIDEO,
}

enum class MediaFilter(val label: String) {
    ALL("All"),
    LARGE("Large Files (>500KB)"),
    SMALL_THUMBNAILS("Small/Thumbnails"),
    RECENT("Recent"),
}

enum class MediaOriginTag(val badge: String) {
    TRASH("TRASH"),
    THUMBNAIL("THUMB"),
    NOMEDIA("HIDDEN"),
    WHATSAPP("WA"),
    TELEGRAM("TG"),
    APP_CACHE("CACHE"),
    HIDDEN("DOT"),
    STORAGE("DISK"),
}

enum class ScanStatus {
    IDLE,
    SCANNING,
    COMPLETED,
    STOPPED,
}

@Immutable
data class RecoverableMedia(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val type: MediaType,
    val originTag: MediaOriginTag,
    val extension: String,
    val isHiddenOrRemnant: Boolean,
    val mimeType: String,
)

@Immutable
data class RecoverySummary(
    val recoveredPhotosCount: Int,
    val recoveredVideosCount: Int,
    val failedCount: Int,
    val photosDestination: String,
    val videosDestination: String,
) {
    val totalRecovered: Int
        get() = recoveredPhotosCount + recoveredVideosCount
}

object MediaFormatters {
    private const val KB = 1024L
    private const val MB = KB * 1024L
    private const val GB = MB * 1024L

    fun formatSize(bytes: Long): String {
        return when {
            bytes >= GB -> String.format(Locale.US, "%.1f GB", bytes.toDouble() / GB)
            bytes >= MB -> String.format(Locale.US, "%.1f MB", bytes.toDouble() / MB)
            bytes >= KB -> String.format(Locale.US, "%d KB", (bytes / KB).coerceAtLeast(1L))
            else -> "$bytes B"
        }
    }

    fun formatShortDate(millis: Long): String {
        if (millis <= 0L) return "Unknown"
        val formatter = SimpleDateFormat("MMM dd, yy", Locale.getDefault())
        return formatter.format(Date(millis))
    }

    fun formatFullDateTime(millis: Long): String {
        if (millis <= 0L) return "Unknown"
        val formatter = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault())
        return formatter.format(Date(millis))
    }
}
