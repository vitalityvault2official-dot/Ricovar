package com.example

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MediaFilter
import com.example.model.MediaType
import com.example.model.RecoverableMedia
import com.example.model.ScanStatus
import com.example.ui.theme.AmberTrace
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralAlertContainer
import com.example.ui.theme.EmeraldRecovered
import com.example.ui.theme.ForensicTeal
import com.example.ui.theme.ForensicTealContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SkyVideo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecoveryScreen(
    uiState: ScannerUiState,
    isAndroid11Plus: Boolean,
    onOpenPermissionDialog: () -> Unit,
    onDismissPermissionDialog: () -> Unit,
    onConfirmPermissionRequest: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onStopAndClear: () -> Unit,
    onSelectTab: (MediaType) -> Unit,
    onSelectFilter: (MediaFilter) -> Unit,
    onToggleSelect: (String) -> Unit,
    onToggleSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onOpenPreview: (RecoverableMedia) -> Unit,
    onClosePreview: () -> Unit,
    onDownloadSelected: () -> Unit,
    onDownloadSingle: (RecoverableMedia) -> Unit,
    onDismissDownloadSummary: () -> Unit,
    onDismissStatusMessage: () -> Unit,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            onDismissStatusMessage()
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBg,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            color = ForensicTealContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ForensicTeal.copy(alpha = 0.4f)),
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Radar,
                                    contentDescription = null,
                                    tint = ForensicTeal,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.app_tagline),
                                style = MaterialTheme.typography.labelSmall,
                                color = ForensicTeal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                actions = {
                    if (uiState.hasStoragePermission) {
                        Button(
                            onClick = onStopAndClear,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralAlertContainer,
                                contentColor = CoralAlert,
                            ),
                            border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .testTag("stop_and_clear_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.stop_and_clear),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    } else {
                        Surface(
                            color = ObsidianSurfaceElevated,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier.padding(end = 12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Offline mode active",
                                    tint = EmeraldRecovered,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "OFFLINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldRecovered,
                                )
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = uiState.hasStoragePermission && uiState.selectedPaths.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                ExtendedFloatingActionButton(
                    onClick = onDownloadSelected,
                    containerColor = ForensicTeal,
                    contentColor = ObsidianBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("download_selected_fab"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.download_selected, uiState.selectedPaths.size),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        },
    ) { innerPadding ->
        if (!uiState.hasStoragePermission) {
            PermissionOnboardingPane(
                isAndroid11Plus = isAndroid11Plus,
                onRequestPermission = onOpenPermissionDialog,
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            ScannerWorkspace(
                uiState = uiState,
                context = context,
                onStartScan = onStartScan,
                onStopScan = onStopScan,
                onSelectTab = onSelectTab,
                onSelectFilter = onSelectFilter,
                onToggleSelect = onToggleSelect,
                onToggleSelectAll = onToggleSelectAll,
                onClearSelection = onClearSelection,
                onOpenPreview = onOpenPreview,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }

    if (uiState.showPermissionDialog) {
        PermissionExplanationDialog(
            isAndroid11Plus = isAndroid11Plus,
            onConfirm = onConfirmPermissionRequest,
            onDismiss = onDismissPermissionDialog,
        )
    }

    uiState.previewItem?.let { item ->
        MediaPreviewDialog(
            item = item,
            context = context,
            isSelected = item.path in uiState.selectedPaths,
            onToggleSelect = { onToggleSelect(item.path) },
            onRecoverSingle = { onDownloadSingle(item) },
            onDismiss = onClosePreview,
        )
    }

    if (uiState.isDownloading) {
        RecoveryProgressDialog(
            processed = uiState.downloadProcessed,
            total = uiState.downloadTotal,
        )
    }

    uiState.downloadSummary?.let { summary ->
        RecoveryResultDialog(
            summary = summary,
            onDismiss = onDismissDownloadSummary,
        )
    }
}

@Composable
private fun ScannerWorkspace(
    uiState: ScannerUiState,
    context: Context,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onSelectTab: (MediaType) -> Unit,
    onSelectFilter: (MediaFilter) -> Unit,
    onToggleSelect: (String) -> Unit,
    onToggleSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onOpenPreview: (RecoverableMedia) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        ScanTelemetryCard(
            uiState = uiState,
            onStartScan = onStartScan,
            onStopScan = onStopScan,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )

        TabRow(
            selectedTabIndex = if (uiState.selectedTab == MediaType.PHOTO) 0 else 1,
            containerColor = ObsidianBg,
            contentColor = ForensicTeal,
            indicator = { tabPositions ->
                val index = if (uiState.selectedTab == MediaType.PHOTO) 0 else 1
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[index]),
                    color = ForensicTeal,
                    height = 3.dp,
                )
            },
            divider = {
                HorizontalDivider(color = ObsidianOutline)
            },
        ) {
            Tab(
                selected = uiState.selectedTab == MediaType.PHOTO,
                onClick = { onSelectTab(MediaType.PHOTO) },
                modifier = Modifier.testTag("tab_photos"),
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${stringResource(R.string.tab_photos)} (${uiState.photos.size})",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                },
            )
            Tab(
                selected = uiState.selectedTab == MediaType.VIDEO,
                onClick = { onSelectTab(MediaType.VIDEO) },
                modifier = Modifier.testTag("tab_videos"),
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${stringResource(R.string.tab_videos)} (${uiState.videos.size})",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaFilter.entries.forEach { filter ->
                val selected = uiState.selectedFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { onSelectFilter(filter) },
                    label = {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = ObsidianSurface,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = ForensicTealContainer,
                        selectedLabelColor = ForensicTeal,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = ObsidianOutline,
                        selectedBorderColor = ForensicTeal,
                    ),
                    modifier = Modifier.testTag("filter_chip_${filter.name}"),
                )
            }
        }

        if (uiState.filteredItems.isNotEmpty() || uiState.selectedPaths.isNotEmpty()) {
            SelectionToolbar(
                filteredCount = uiState.filteredItems.size,
                selectedCount = uiState.selectedPaths.size,
                allFilteredSelected = uiState.allFilteredSelected,
                onToggleSelectAll = onToggleSelectAll,
                onClearSelection = onClearSelection,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
            )
        }

        if (uiState.filteredItems.isEmpty()) {
            val isIdle = uiState.scanStatus == ScanStatus.IDLE &&
                uiState.photos.isEmpty() &&
                uiState.videos.isEmpty()
            EmptyResultsPane(
                isIdle = isIdle,
                selectedTab = uiState.selectedTab,
                onStartScan = onStartScan,
                modifier = Modifier.weight(1f),
            )
        } else {
            val inSelectionMode = uiState.selectedPaths.isNotEmpty()
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 110.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = if (inSelectionMode) 96.dp else 24.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("media_results_grid"),
            ) {
                items(
                    items = uiState.filteredItems,
                    key = { it.path },
                    contentType = { it.type },
                ) { item ->
                    MediaGridTile(
                        item = item,
                        isSelected = item.path in uiState.selectedPaths,
                        inSelectionMode = inSelectionMode,
                        context = context,
                        onTap = { onOpenPreview(item) },
                        onLongPress = { onToggleSelect(item.path) },
                        onToggleSelect = { onToggleSelect(item.path) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ScanTelemetryCard(
    uiState: ScannerUiState,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isScanning = uiState.scanStatus == ScanStatus.SCANNING

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isScanning) ForensicTeal.copy(alpha = 0.5f) else ObsidianOutline,
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val statusText = when (uiState.scanStatus) {
                        ScanStatus.IDLE -> "Ephemeral Preview Ready"
                        ScanStatus.SCANNING -> stringResource(R.string.scanning_status)
                        ScanStatus.COMPLETED -> stringResource(R.string.scan_complete_status)
                        ScanStatus.STOPPED -> stringResource(R.string.scan_stopped_status)
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isScanning) ForensicTeal else MaterialTheme.colorScheme.onSurface,
                    )
                    val volumeCount = uiState.storageRoots.size
                    val subtitle = if (uiState.scanStatus == ScanStatus.IDLE) {
                        "Preview-only • Zero files saved until Download"
                    } else {
                        "${uiState.scannedDirectoriesCount} folders scanned" +
                            if (volumeCount > 1) " • $volumeCount volumes" else ""
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (isScanning) {
                    Button(
                        onClick = onStopScan,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberTrace.copy(alpha = 0.18f),
                            contentColor = AmberTrace,
                        ),
                        border = BorderStroke(1.dp, AmberTrace.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("stop_scan_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.stop_scan),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                } else {
                    Button(
                        onClick = onStartScan,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForensicTeal,
                            contentColor = ObsidianBg,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("scan_action_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Radar,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.scanStatus == ScanStatus.IDLE) {
                                stringResource(R.string.start_scan)
                            } else {
                                stringResource(R.string.rescan)
                            },
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            if (isScanning || uiState.scanStatus == ScanStatus.COMPLETED || uiState.scanStatus == ScanStatus.STOPPED) {
                LinearProgressIndicator(
                    progress = { uiState.scanProgress.coerceIn(0f, 1f) },
                    color = ForensicTeal,
                    trackColor = ObsidianBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SdStorage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = uiState.currentScanningPath.ifBlank { "/storage/emulated/0" },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${uiState.photos.size} IMG",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = ForensicTeal,
                        )
                        Text(
                            text = "${uiState.videos.size} VID",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = SkyVideo,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionToolbar(
    filteredCount: Int,
    selectedCount: Int,
    allFilteredSelected: Boolean,
    onToggleSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (selectedCount > 0) {
                "$selectedCount selected • $filteredCount shown"
            } else {
                "$filteredCount preview items"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selectedCount > 0) {
                IconButton(
                    onClick = onClearSelection,
                    modifier = Modifier.testTag("clear_selection_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.clear_selection),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            TextButton(
                onClick = onToggleSelectAll,
                modifier = Modifier.testTag("select_all_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DoneAll,
                    contentDescription = null,
                    tint = ForensicTeal,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (allFilteredSelected) "Deselect All" else stringResource(R.string.select_all),
                    color = ForensicTeal,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
