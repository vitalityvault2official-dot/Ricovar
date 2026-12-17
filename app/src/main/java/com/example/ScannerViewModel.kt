package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.MediaFilter
import com.example.model.MediaOriginTag
import com.example.model.MediaType
import com.example.model.RecoverableMedia
import com.example.model.RecoverySummary
import com.example.model.ScanStatus
import com.example.scanner.MediaScannerEngine
import com.example.util.VaultImageLoader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class ScannerUiState(
    val hasStoragePermission: Boolean = false,
    val showPermissionDialog: Boolean = false,
    val scanStatus: ScanStatus = ScanStatus.IDLE,
    val currentScanningPath: String = "",
    val scannedDirectoriesCount: Int = 0,
    val scanProgress: Float = 0f,
    val selectedTab: MediaType = MediaType.PHOTO,
    val selectedFilter: MediaFilter = MediaFilter.ALL,
    val photos: List<RecoverableMedia> = emptyList(),
    val videos: List<RecoverableMedia> = emptyList(),
    val filteredItems: List<RecoverableMedia> = emptyList(),
    val selectedPaths: Set<String> = emptySet(),
    val storageRoots: List<String> = emptyList(),
    val isDownloading: Boolean = false,
    val downloadProcessed: Int = 0,
    val downloadTotal: Int = 0,
    val downloadSummary: RecoverySummary? = null,
    val previewItem: RecoverableMedia? = null,
    val statusMessage: String? = null,
) {
    val allFilteredSelected: Boolean
        get() = filteredItems.isNotEmpty() && filteredItems.all { it.path in selectedPaths }
}

class ScannerViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = MediaScannerEngine(application.applicationContext)
    private var scanJob: Job? = null
    private var downloadJob: Job? = null

    private val _uiState = MutableStateFlow(
        ScannerUiState(
            hasStoragePermission = checkStoragePermission(application.applicationContext),
        )
    )
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    companion object {
        private const val LARGE_FILE_BYTES = 500L * 1024L
        private const val RECENT_WINDOW_MS = 30L * 24L * 60L * 60L * 1000L
    }

    fun refreshPermissionStatus() {
        val granted = checkStoragePermission(getApplication())
        _uiState.update { state ->
            state.copy(
                hasStoragePermission = granted,
                showPermissionDialog = if (granted) false else state.showPermissionDialog,
            )
        }
    }

    fun openPermissionDialog() {
        _uiState.update { it.copy(showPermissionDialog = true) }
    }

    fun dismissPermissionDialog() {
        _uiState.update { it.copy(showPermissionDialog = false) }
    }

    /**
     * Ephemeral preview-only scan: holds file references strictly in memory StateFlow
     * and never copies or writes media files during scanning.
     */
    fun startScan() {
        if (!checkStoragePermission(getApplication())) {
            openPermissionDialog()
            return
        }
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            val roots = withContext(Dispatchers.IO) {
                engine.discoverStorageRoots()
            }
            if (roots.isEmpty()) {
                _uiState.update {
                    it.copy(
                        scanStatus = ScanStatus.STOPPED,
                        statusMessage = "No readable storage volumes were found.",
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    scanStatus = ScanStatus.SCANNING,
                    currentScanningPath = roots.first().absolutePath,
                    scannedDirectoriesCount = 0,
                    scanProgress = 0.02f,
                    photos = emptyList(),
                    videos = emptyList(),
                    filteredItems = emptyList(),
                    selectedPaths = emptySet(),
                    storageRoots = roots.map { root -> root.absolutePath },
                    statusMessage = null,
                )
            }

            val accumulatedPhotos = ArrayList<RecoverableMedia>(512)
            val accumulatedVideos = ArrayList<RecoverableMedia>(256)

            try {
                engine.scanAllMedia(roots) { update ->
                    if (update.newPhotos.isNotEmpty()) {
                        accumulatedPhotos.addAll(update.newPhotos)
                    }
                    if (update.newVideos.isNotEmpty()) {
                        accumulatedVideos.addAll(update.newVideos)
                    }

                    val photosSnapshot = accumulatedPhotos.sortedWith(mediaSortComparator)
                    val videosSnapshot = accumulatedVideos.sortedWith(mediaSortComparator)

                    _uiState.update { current ->
                        val nextFiltered = applyFilter(
                            items = if (current.selectedTab == MediaType.PHOTO) photosSnapshot else videosSnapshot,
                            filter = current.selectedFilter,
                        )
                        current.copy(
                            currentScanningPath = update.currentPath,
                            scannedDirectoriesCount = update.scannedDirectories,
                            scanProgress = update.estimatedProgress,
                            photos = photosSnapshot,
                            videos = videosSnapshot,
                            filteredItems = nextFiltered,
                        )
                    }
                }

                _uiState.update { current ->
                    current.copy(
                        scanStatus = ScanStatus.COMPLETED,
                        scanProgress = 1f,
                    )
                }
            } catch (_: CancellationException) {
                // Handled by stopScan() or stopAndClear()
            } catch (t: Throwable) {
                _uiState.update { current ->
                    current.copy(
                        scanStatus = ScanStatus.STOPPED,
                        statusMessage = t.localizedMessage ?: "Scan interrupted.",
                    )
                }
            }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        _uiState.update { current ->
            if (current.scanStatus == ScanStatus.SCANNING) {
                current.copy(scanStatus = ScanStatus.STOPPED)
            } else {
                current
            }
        }
    }

    /**
     * Immediately stops any running scan, resets the in-memory preview lists so the UI is clean,
     * and wipes Coil's memory/disk caches plus app cacheDir (never touching Downloads).
     */
    fun stopAndClear() {
        scanJob?.cancel()
        scanJob = null

        _uiState.update { current ->
            current.copy(
                scanStatus = ScanStatus.IDLE,
                currentScanningPath = "",
                scannedDirectoriesCount = 0,
                scanProgress = 0f,
                photos = emptyList(),
                videos = emptyList(),
                filteredItems = emptyList(),
                selectedPaths = emptySet(),
                storageRoots = emptyList(),
                previewItem = null,
                statusMessage = "Scan stopped & preview cache cleared",
            )
        }

        viewModelScope.launch {
            VaultImageLoader.clearTemporaryCache(getApplication())
        }
    }

    fun selectTab(tab: MediaType) {
        _uiState.update { current ->
            val source = if (tab == MediaType.PHOTO) current.photos else current.videos
            current.copy(
                selectedTab = tab,
                filteredItems = applyFilter(source, current.selectedFilter),
            )
        }
    }

    fun selectFilter(filter: MediaFilter) {
        _uiState.update { current ->
            val source = if (current.selectedTab == MediaType.PHOTO) current.photos else current.videos
            current.copy(
                selectedFilter = filter,
                filteredItems = applyFilter(source, filter),
            )
        }
    }

    fun toggleSelection(path: String) {
        _uiState.update { current ->
            val nextSet = current.selectedPaths.toMutableSet()
            if (!nextSet.add(path)) {
                nextSet.remove(path)
            }
            current.copy(selectedPaths = nextSet)
        }
    }

    fun toggleSelectAllFiltered() {
        _uiState.update { current ->
            val visiblePaths = current.filteredItems.map { it.path }
            if (visiblePaths.isEmpty()) return@update current

            val nextSet = current.selectedPaths.toMutableSet()
            if (visiblePaths.all { it in nextSet }) {
                nextSet.removeAll(visiblePaths.toSet())
            } else {
                nextSet.addAll(visiblePaths)
            }
            current.copy(selectedPaths = nextSet)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedPaths = emptySet()) }
    }

    fun openPreview(item: RecoverableMedia) {
        _uiState.update { it.copy(previewItem = item) }
    }

    fun closePreview() {
        _uiState.update { it.copy(previewItem = null) }
    }

    fun downloadSelected() {
        val current = _uiState.value
        if (current.isDownloading || current.selectedPaths.isEmpty()) return
        val selectedMap = HashMap<String, RecoverableMedia>(current.photos.size + current.videos.size)
        current.photos.forEach { selectedMap[it.path] = it }
        current.videos.forEach { selectedMap[it.path] = it }
        val itemsToDownload = current.selectedPaths.mapNotNull { selectedMap[it] }
        if (itemsToDownload.isEmpty()) return
        launchDownload(itemsToDownload, clearSelectionAfter = true)
    }

    fun downloadSingle(item: RecoverableMedia) {
        if (_uiState.value.isDownloading) return
        _uiState.update { it.copy(previewItem = null) }
        launchDownload(listOf(item), clearSelectionAfter = false)
    }

    fun dismissDownloadSummary() {
        _uiState.update { it.copy(downloadSummary = null) }
    }

    fun dismissStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun launchDownload(
        items: List<RecoverableMedia>,
        clearSelectionAfter: Boolean,
    ) {
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloading = true,
                    downloadProcessed = 0,
                    downloadTotal = items.size,
                    downloadSummary = null,
                )
            }

            try {
                val summary = engine.recoverFiles(items) { processed, total ->
                    _uiState.update {
                        it.copy(
                            downloadProcessed = processed,
                            downloadTotal = total,
                        )
                    }
                }
                _uiState.update { current ->
                    current.copy(
                        isDownloading = false,
                        downloadSummary = summary,
                        selectedPaths = if (clearSelectionAfter) {
                            current.selectedPaths - items.map { it.path }.toSet()
                        } else {
                            current.selectedPaths
                        },
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        statusMessage = t.localizedMessage ?: "Failed to download selected files.",
                    )
                }
            }
        }
    }

    private fun applyFilter(
        items: List<RecoverableMedia>,
        filter: MediaFilter,
    ): List<RecoverableMedia> {
        val recentCutoff = System.currentTimeMillis() - RECENT_WINDOW_MS
        return when (filter) {
            MediaFilter.ALL -> items
            MediaFilter.LARGE -> items.filter { it.sizeBytes > LARGE_FILE_BYTES }
            MediaFilter.SMALL_THUMBNAILS -> items.filter {
                it.sizeBytes <= LARGE_FILE_BYTES || it.originTag == MediaOriginTag.THUMBNAIL
            }
            MediaFilter.RECENT -> items.filter { it.lastModifiedMs >= recentCutoff }
        }
    }

    private val mediaSortComparator = Comparator<RecoverableMedia> { a, b ->
        val remnantCompare = b.isHiddenOrRemnant.compareTo(a.isHiddenOrRemnant)
        if (remnantCompare != 0) remnantCompare
        else b.lastModifiedMs.compareTo(a.lastModifiedMs)
    }

    fun checkStoragePermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val readGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
            val writeGranted = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            readGranted && writeGranted
        } else {
            true
        }
    }

    override fun onCleared() {
        super.onCleared()
        scanJob?.cancel()
        val appContext = getApplication<Application>().applicationContext
        VaultImageLoader.clearMemoryCache(appContext)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            VaultImageLoader.clearDiskAndCacheDir(appContext)
        }
    }
}
