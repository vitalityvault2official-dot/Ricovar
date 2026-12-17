package com.example

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Size
import com.example.model.MediaFormatters
import com.example.model.MediaOriginTag
import com.example.model.MediaType
import com.example.model.RecoverableMedia
import com.example.model.RecoverySummary
import com.example.ui.theme.AmberTrace
import com.example.ui.theme.AmberTraceContainer
import com.example.ui.theme.EmeraldRecovered
import com.example.ui.theme.ForensicTeal
import com.example.ui.theme.ForensicTealContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SkyVideo
import com.example.ui.theme.SkyVideoContainer
import com.example.util.VaultImageLoader
import java.io.File

@Composable
fun PermissionOnboardingPane(
    isAndroid11Plus: Boolean,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, ObsidianOutline, RoundedCornerShape(20.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.vault_scan_hero_1797508042985),
                    contentDescription = "Forensic offline media vault scanner illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    ObsidianBg.copy(alpha = 0.85f),
                                )
                            )
                        )
                )
                Surface(
                    color = ForensicTealContainer.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, ForensicTeal.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = ForensicTeal,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.permission_offline_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, ObsidianOutline),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            color = ForensicTealContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = ForensicTeal,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.permission_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (isAndroid11Plus) "Android 11+ Deep File Access" else "Local Storage Read/Write",
                                style = MaterialTheme.typography.labelSmall,
                                color = ForensicTeal,
                            )
                        }
                    }

                    Text(
                        text = stringResource(
                            if (isAndroid11Plus) R.string.permission_subtitle_r
                            else R.string.permission_subtitle_legacy
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    val targets = listOf(
                        ".thumbnails & .nomedia hidden caches",
                        ".trash & .recycle deleted remnants",
                        "WhatsApp & Telegram .Sent / .Private",
                        "Internal Storage & Removable SD Card",
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        targets.forEach { target ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = ForensicTeal,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = target,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onRequestPermission,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForensicTeal,
                            contentColor = ObsidianBg,
                        ),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("allow_storage_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.permission_grant_button),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionExplanationDialog(
    isAndroid11Plus: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = ForensicTeal,
            )
        },
        title = {
            Text(
                text = stringResource(R.string.permission_dialog_title),
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.permission_dialog_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ForensicTeal,
                    contentColor = ObsidianBg,
                ),
                modifier = Modifier.testTag("confirm_permission_dialog_button"),
            ) {
                Text(
                    text = stringResource(
                        if (isAndroid11Plus) R.string.permission_dialog_continue
                        else R.string.permission_dialog_allow
                    )
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.permission_dialog_cancel))
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaGridTile(
    item: RecoverableMedia,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    context: Context,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onToggleSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val imageLoader = remember(context) { VaultImageLoader.get(context) }
    val imageRequest = remember(item.path) {
        ImageRequest.Builder(context)
            .data(File(item.path))
            .size(Size(256, 256))
            .precision(Precision.INEXACT)
            .allowRgb565(true)
            .build()
    }

    val borderStroke = if (isSelected) {
        BorderStroke(2.dp, ForensicTeal)
    } else {
        BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.7f))
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianSurface,
        border = borderStroke,
        modifier = modifier
            .aspectRatio(0.86f)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = if (inSelectionMode) onToggleSelect else onTap,
                onLongClick = onLongPress,
            )
            .testTag("media_tile_${item.name}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = imageRequest,
                imageLoader = imageLoader,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            // Bottom gradient scrim for readable size and original date
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                ObsidianBg.copy(alpha = 0.92f),
                            )
                        )
                    )
            )

            // Origin badge for hidden/deleted remnants
            if (item.isHiddenOrRemnant) {
                val badgeBg = when (item.originTag) {
                    MediaOriginTag.TRASH -> AmberTraceContainer
                    MediaOriginTag.WHATSAPP, MediaOriginTag.TELEGRAM -> SkyVideoContainer
                    else -> ForensicTealContainer
                }
                val badgeFg = when (item.originTag) {
                    MediaOriginTag.TRASH -> AmberTrace
                    MediaOriginTag.WHATSAPP, MediaOriginTag.TELEGRAM -> SkyVideo
                    else -> ForensicTeal
                }
                Surface(
                    color = badgeBg.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = item.originTag.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }

            // Video indicator icon in center
            if (item.type == MediaType.VIDEO) {
                Surface(
                    color = ObsidianBg.copy(alpha = 0.72f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Video file",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Selection checkbox with >=48dp minimum touch target
            Box(
                contentAlignment = Alignment.TopEnd,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .minimumInteractiveComponentSize()
                    .combinedClickable(onClick = onToggleSelect)
                    .padding(6.dp)
                    .testTag("select_checkbox_${item.name}"),
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) ForensicTeal else ObsidianBg.copy(alpha = 0.65f),
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = if (isSelected) ForensicTeal else Color.White.copy(alpha = 0.7f),
                    ),
                    modifier = Modifier.size(22.dp),
                ) {
                    if (isSelected) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = ObsidianBg,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }

            // Size & original date metadata
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 5.dp),
            ) {
                Text(
                    text = MediaFormatters.formatSize(item.sizeBytes),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = Color.White,
                    maxLines = 1,
                )
                Text(
                    text = MediaFormatters.formatShortDate(item.lastModifiedMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            AnimatedVisibility(
                visible = isSelected,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ForensicTeal.copy(alpha = 0.14f))
                )
            }
        }
    }
}

@Composable
fun EmptyResultsPane(
    isIdle: Boolean,
    selectedTab: MediaType,
    onStartScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            if (isIdle) {
                Image(
                    painter = painterResource(id = R.drawable.vault_scan_hero_1797508042985),
                    contentDescription = "Deep media scan preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp)),
                )
                Text(
                    text = stringResource(R.string.empty_idle_title),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.empty_idle_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onStartScan,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ForensicTeal,
                        contentColor = ObsidianBg,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                    modifier = Modifier.testTag("start_scan_hero_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.start_scan),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                Surface(
                    color = ObsidianSurfaceElevated,
                    shape = CircleShape,
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (selectedTab == MediaType.PHOTO) {
                                Icons.Rounded.PhotoLibrary
                            } else {
                                Icons.Rounded.VideoLibrary
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.empty_filter_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.empty_filter_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun MediaPreviewDialog(
    item: RecoverableMedia,
    context: Context,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onRecoverSingle: () -> Unit,
    onDismiss: () -> Unit,
) {
    val imageLoader = remember(context) { VaultImageLoader.get(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        title = {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianBg),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(File(item.path))
                            .size(Size(512, 512))
                            .precision(Precision.INEXACT)
                            .build(),
                        imageLoader = imageLoader,
                        contentDescription = item.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${MediaFormatters.formatSize(item.sizeBytes)} • ${MediaFormatters.formatFullDateTime(item.lastModifiedMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ForensicTeal,
                    )
                    Text(
                        text = item.path,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onRecoverSingle,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ForensicTeal,
                    contentColor = ObsidianBg,
                ),
                modifier = Modifier.testTag("preview_download_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Download")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onToggleSelect) {
                    Text(if (isSelected) "Deselect" else "Select")
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.close))
                }
            }
        },
    )
}

@Composable
fun RecoveryProgressDialog(
    processed: Int,
    total: Int,
) {
    val progress = if (total > 0) processed.toFloat() / total.toFloat() else 0f
    AlertDialog(
        onDismissRequest = {},
        containerColor = ObsidianSurfaceElevated,
        title = {
            Text(
                text = stringResource(R.string.downloading_title),
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = ForensicTeal,
                    trackColor = ObsidianBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                )
                Text(
                    text = "$processed / $total files copied & indexed",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {},
    )
}

@Composable
fun RecoveryResultDialog(
    summary: RecoverySummary,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = EmeraldRecovered,
                modifier = Modifier.size(32.dp),
            )
        },
        title = {
            Text(
                text = stringResource(R.string.download_done_title),
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.download_done_body, summary.totalRecovered),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (summary.recoveredPhotosCount > 0) {
                    Text(
                        text = "Photos (${summary.recoveredPhotosCount}): Downloads/RecoveredPhotos",
                        style = MaterialTheme.typography.labelSmall,
                        color = ForensicTeal,
                    )
                }
                if (summary.recoveredVideosCount > 0) {
                    Text(
                        text = "Videos (${summary.recoveredVideosCount}): Downloads/RecoveredVideos",
                        style = MaterialTheme.typography.labelSmall,
                        color = SkyVideo,
                    )
                }
                if (summary.failedCount > 0) {
                    Text(
                        text = "${summary.failedCount} file(s) could not be read or copied.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberTrace,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ForensicTeal,
                    contentColor = ObsidianBg,
                ),
            ) {
                Text(stringResource(R.string.done))
            }
        },
    )
}
