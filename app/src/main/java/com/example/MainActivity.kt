package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.VaultScanTheme
import com.example.util.VaultImageLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ensure fresh cold start begins with 0 KB leftover preview cache
        if (savedInstanceState == null) {
            val appContext = applicationContext
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                VaultImageLoader.clearDiskAndCacheDir(appContext)
            }
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianBg.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ObsidianBg.toArgb()),
        )

        setContent {
            VaultScanTheme {
                val viewModel: ScannerViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                val isAndroid11Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.refreshPermissionStatus()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val manageStorageLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult(),
                ) {
                    viewModel.refreshPermissionStatus()
                }

                val legacyPermissionsLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions(),
                ) {
                    viewModel.refreshPermissionStatus()
                }

                RecoveryScreen(
                    uiState = uiState,
                    isAndroid11Plus = isAndroid11Plus,
                    onOpenPermissionDialog = viewModel::openPermissionDialog,
                    onDismissPermissionDialog = viewModel::dismissPermissionDialog,
                    onConfirmPermissionRequest = {
                        viewModel.dismissPermissionDialog()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            val appSettingsIntent = Intent(
                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                Uri.parse("package:${context.packageName}"),
                            )
                            val fallbackIntent = Intent(
                                Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION,
                            )
                            runCatching {
                                manageStorageLauncher.launch(appSettingsIntent)
                            }.onFailure {
                                runCatching {
                                    manageStorageLauncher.launch(fallbackIntent)
                                }
                            }
                        } else {
                            val permissions = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                                arrayOf(
                                    Manifest.permission.READ_EXTERNAL_STORAGE,
                                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                                )
                            } else {
                                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                            }
                            legacyPermissionsLauncher.launch(permissions)
                        }
                    },
                    onStartScan = viewModel::startScan,
                    onStopScan = viewModel::stopScan,
                    onStopAndClear = viewModel::stopAndClear,
                    onSelectTab = viewModel::selectTab,
                    onSelectFilter = viewModel::selectFilter,
                    onToggleSelect = viewModel::toggleSelection,
                    onToggleSelectAll = viewModel::toggleSelectAllFiltered,
                    onClearSelection = viewModel::clearSelection,
                    onOpenPreview = viewModel::openPreview,
                    onClosePreview = viewModel::closePreview,
                    onDownloadSelected = viewModel::downloadSelected,
                    onDownloadSingle = viewModel::downloadSingle,
                    onDismissDownloadSummary = viewModel::dismissDownloadSummary,
                    onDismissStatusMessage = viewModel::dismissStatusMessage,
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isChangingConfigurations) {
            val appContext = applicationContext
            VaultImageLoader.clearMemoryCache(appContext)
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                VaultImageLoader.clearDiskAndCacheDir(appContext)
            }
        }
    }
}
