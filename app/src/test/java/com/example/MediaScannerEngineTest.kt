package com.example

import com.example.model.MediaOriginTag
import com.example.model.MediaType
import com.example.model.RecoverableMedia
import com.example.scanner.MediaScannerEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MediaScannerEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun scanAllMedia_discoversHiddenTrashAndMessengerRemnants_andExcludesRecoveredMedia() = runTest {
        val engine = MediaScannerEngine(context = null)

        val storageRoot = tempFolder.newFolder("emulated_0")
        val thumbDir = File(storageRoot, "DCIM/.thumbnails").apply { mkdirs() }
        val trashDir = File(storageRoot, ".trash").apply { mkdirs() }
        val noMediaDir = File(storageRoot, "VaultHidden").apply { mkdirs() }
        File(noMediaDir, ".nomedia").writeText("")
        val waSentDir = File(storageRoot, "WhatsApp/Media/.Sent").apply { mkdirs() }
        val recoveredPhotosDir = File(storageRoot, "Downloads/RecoveredPhotos").apply { mkdirs() }
        val recoveredVideosDir = File(storageRoot, "Downloads/RecoveredVideos").apply { mkdirs() }

        File(thumbDir, "thumb_01.jpg").writeBytes(byteArrayOf(1, 2, 3, 4))
        File(trashDir, ".trashed-1700000-clip.mp4").writeBytes(byteArrayOf(5, 6, 7, 8, 9))
        File(noMediaDir, "secret.webp").writeBytes(byteArrayOf(10, 11, 12))
        File(waSentDir, "sent_vid.mkv").writeBytes(byteArrayOf(13, 14, 15))
        File(recoveredPhotosDir, "already_restored.png").writeBytes(byteArrayOf(16, 17))
        File(recoveredVideosDir, "already_restored.mp4").writeBytes(byteArrayOf(18, 19))
        File(storageRoot, "ignore_doc.txt").writeText("not media")

        val photos = mutableListOf<RecoverableMedia>()
        val videos = mutableListOf<RecoverableMedia>()

        engine.scanAllMedia(listOf(storageRoot)) { update ->
            photos.addAll(update.newPhotos)
            videos.addAll(update.newVideos)
        }

        assertEquals(2, photos.size)
        assertEquals(2, videos.size)

        val photoNames = photos.map { it.name }.toSet()
        assertTrue(photoNames.contains("thumb_01.jpg"))
        assertTrue(photoNames.contains("secret.webp"))
        assertFalse(photoNames.contains("already_restored.png"))

        val videoByName = videos.associateBy { it.name }
        assertEquals(MediaOriginTag.TRASH, videoByName[".trashed-1700000-clip.mp4"]?.originTag)
        assertEquals(MediaOriginTag.WHATSAPP, videoByName["sent_vid.mkv"]?.originTag)
        assertEquals(MediaType.VIDEO, videoByName["sent_vid.mkv"]?.type)
    }
}
