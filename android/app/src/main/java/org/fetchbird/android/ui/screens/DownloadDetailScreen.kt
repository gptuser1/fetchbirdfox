package org.fetchbird.android.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Http
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fetchbird.android.R
import org.fetchbird.android.domain.model.DownloadItem
import org.fetchbird.android.domain.model.DownloadStatus
import org.fetchbird.android.domain.model.SegmentState
import org.fetchbird.android.domain.util.FormatUtils
import org.fetchbird.android.engine.LiveTaskTelemetry
import org.fetchbird.android.storage.ArchiveInspector
import org.fetchbird.android.ui.components.ArchiveInspectorDialog
import org.fetchbird.android.ui.components.EmptyState
import org.fetchbird.android.ui.components.FetchBirdCard
import org.fetchbird.android.ui.components.FetchbirdStackTopBar
import org.fetchbird.android.ui.components.MetricCard
import org.fetchbird.android.ui.components.PrimaryButton
import org.fetchbird.android.ui.components.RefreshLinkDialog
import org.fetchbird.android.ui.components.SecondaryButton
import org.fetchbird.android.ui.components.SectionHeader
import org.fetchbird.android.ui.components.SettingsDivider
import org.fetchbird.android.ui.components.SettingsGroup
import org.fetchbird.android.ui.components.SettingsRow
import org.fetchbird.android.ui.components.SpeedSparklineCanvas
import org.fetchbird.android.ui.components.StatusIndicator
import org.fetchbird.android.ui.theme.FetchBirdDimensions
import org.fetchbird.android.ui.theme.FetchBirdIconSizes
import org.fetchbird.android.ui.theme.FetchBirdShapes
import org.fetchbird.android.ui.theme.FetchBirdSpacing
import org.fetchbird.android.ui.theme.FetchbirdTokens
import org.fetchbird.android.ui.theme.FetchbirdType
import org.fetchbird.android.ui.util.FileIntentHelper

@Composable
fun DownloadDetailScreen(
    item: DownloadItem?,
    segments: List<SegmentState>,
    telemetry: LiveTaskTelemetry,
    onBack: () -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onRefreshLink: (String, String) -> Unit = { _, _ -> },
    safTreeUri: String? = null,
    onCancel: (String, Boolean) -> Unit,
    onOpenIntegrity: (String) -> Unit,
    onOpenAuthVault: (String, String) -> Unit,
    onOpenBearerHeaders: (String, String) -> Unit,
    onOpenConflict: (String) -> Unit,
    isEmbeddedPane: Boolean = false
) {
    val context = LocalContext.current
    var showCancelDialog by remember { mutableStateOf(false) }
    var showRefreshDialog by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var segmentsExpanded by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = FetchbirdTokens.Background,
        topBar = {
            if (isEmbeddedPane) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(start = FetchBirdSpacing.Lg, end = FetchBirdSpacing.Xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.screen_download_details),
                        style = FetchbirdType.SectionHeading,
                        color = FetchbirdTokens.OnSurface
                    )
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(FetchBirdDimensions.MinTouchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_close_details),
                            tint = FetchbirdTokens.OnSurfaceVariant
                        )
                    }
                }
            } else {
                FetchbirdStackTopBar(
                    title = stringResource(R.string.screen_download_details),
                    onBack = onBack
                )
            }
        }
    ) { innerPadding ->
        if (item == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(FetchBirdSpacing.ScreenHorizontal),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    title = stringResource(R.string.common_download_not_found),
                    description = stringResource(R.string.detail_not_found_desc)
                )
            }
            return@Scaffold
        }

        val isRunning = item.status == DownloadStatus.RUNNING || item.status == DownloadStatus.PROBING
        val isCompleted = item.status == DownloadStatus.COMPLETED
        val host = FormatUtils.extractHost(item.sourceUrl)
        val hasRealTelemetry = telemetry.speedHistory.any { it > 0L }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                horizontal = FetchBirdSpacing.ScreenHorizontal,
                vertical = FetchBirdSpacing.Md
            ),
            verticalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Md)
        ) {
            // Hero Progress & Speed Card
            item(key = "detail_hero", contentType = "hero") {
                FetchBirdCard(contentPadding = PaddingValues(FetchBirdSpacing.Lg)) {
                    Column(verticalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Md)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = FetchBirdSpacing.Sm)
                            ) {
                                Text(
                                    text = item.displayName,
                                    style = FetchbirdType.SectionHeading,
                                    color = FetchbirdTokens.OnSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                StatusIndicator(
                                    text = readableStatus(item.status),
                                    textColor = if (isRunning) FetchbirdTokens.Primary else FetchbirdTokens.OnSurfaceVariant,
                                    containerColor = if (isRunning) FetchbirdTokens.PrimaryContainer else FetchbirdTokens.SurfaceContainer
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${item.progressPercent}%",
                                    style = FetchbirdType.LargeTitle,
                                    color = if (isCompleted) FetchbirdTokens.StatusSuccess else FetchbirdTokens.Primary
                                )
                                val completedDuration = item.completedDurationMs
                                if (isRunning && item.etaSeconds != null) {
                                    Text(
                                        text = stringResource(R.string.meta_eta_left, FormatUtils.formatEta(item.etaSeconds)),
                                        style = FetchbirdType.Supporting,
                                        color = FetchbirdTokens.OnSurfaceVariant
                                    )
                                } else if (isCompleted && completedDuration != null) {
                                    Text(
                                        text = stringResource(R.string.meta_took_duration, FormatUtils.formatDuration(completedDuration)),
                                        style = FetchbirdType.Supporting,
                                        color = FetchbirdTokens.StatusSuccess
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { item.progressFraction.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (isCompleted) FetchbirdTokens.StatusSuccess else FetchbirdTokens.Primary,
                            trackColor = FetchbirdTokens.SurfaceContainer,
                            drawStopIndicator = {}
                        )

                        Text(
                            text = stringResource(
                                R.string.detail_bytes_of,
                                FormatUtils.formatBytes(item.downloadedBytes),
                                FormatUtils.formatBytes(item.totalBytes)
                            ),
                            style = FetchbirdType.MonoMetricSm,
                            color = FetchbirdTokens.OnSurfaceVariant
                        )

                        if ((item.status == DownloadStatus.FAILED || item.status == DownloadStatus.RETRY_WAIT) &&
                            !item.errorMessage.isNullOrBlank()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(FetchBirdShapes.Chip)
                                    .background(FetchbirdTokens.ErrorContainer.copy(alpha = 0.45f))
                                    .padding(horizontal = FetchBirdSpacing.Md, vertical = FetchBirdSpacing.Sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = FetchbirdTokens.Error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = item.errorMessage,
                                    style = FetchbirdType.Supporting,
                                    color = FetchbirdTokens.OnErrorContainer
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)
                        ) {
                            MetricCard(
                                label = stringResource(R.string.detail_metric_speed),
                                value = FormatUtils.formatSpeed(item.speedBytesPerSec),
                                valueColor = if (isRunning) FetchbirdTokens.Primary else FetchbirdTokens.OnSurface,
                                modifier = Modifier.weight(1f)
                            )
                            MetricCard(
                                label = stringResource(R.string.detail_metric_peak),
                                value = if (telemetry.peakSpeedBytesPerSec > 0L) FormatUtils.formatSpeed(telemetry.peakSpeedBytesPerSec) else "—",
                                modifier = Modifier.weight(1f)
                            )
                            MetricCard(
                                label = stringResource(R.string.detail_metric_connections),
                                value = "${item.workerCount}",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (hasRealTelemetry) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .clip(FetchBirdShapes.Chip)
                                    .background(FetchbirdTokens.SurfaceContainer)
                                    .padding(FetchBirdSpacing.Sm)
                            ) {
                                SpeedSparklineCanvas(
                                    samples = telemetry.speedHistory,
                                    lineColor = FetchbirdTokens.Primary,
                                    fillTopColor = FetchbirdTokens.Primary.copy(alpha = 0.25f),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }

            // Transfer Controls
            if (isCompleted && !item.finalFileUri.isNullOrBlank()) {
                item(key = "detail_open_share", contentType = "controls") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)
                    ) {
                        PrimaryButton(
                            text = stringResource(R.string.cd_open_file),
                            onClick = {
                                FileIntentHelper.openDownloadedFile(context, item.finalFileUri, item.displayName, item.contentType)
                            },
                            icon = Icons.AutoMirrored.Outlined.OpenInNew,
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryButton(
                            text = stringResource(R.string.menu_share),
                            onClick = {
                                FileIntentHelper.shareDownloadedFile(context, item.finalFileUri, item.displayName, item.contentType)
                            },
                            icon = Icons.Outlined.Share,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else if (!isCompleted && item.status != DownloadStatus.CANCELED) {
                item(key = "detail_controls", contentType = "controls") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)
                    ) {
                        PrimaryButton(
                            text = if (isRunning) stringResource(R.string.common_pause) else stringResource(R.string.common_resume),
                            onClick = { if (isRunning) onPause(item.id) else onResume(item.id) },
                            icon = if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = { showCancelDialog = true },
                            icon = Icons.Outlined.Cancel,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Tools & Troubleshooting Actions
            item(key = "detail_tools", contentType = "tools") {
                SettingsGroup(title = stringResource(R.string.detail_tools_group)) {
                    if (isCompleted && !item.finalFileUri.isNullOrBlank() && ArchiveInspector.isInspectableArchive(item.displayName)) {
                        SettingsRow(
                            title = stringResource(R.string.detail_tool_inspect_archive),
                            subtitle = stringResource(R.string.detail_tool_inspect_archive_desc),
                            icon = Icons.Outlined.FolderZip,
                            iconTint = FetchbirdTokens.Primary,
                            onClick = { showArchiveDialog = true }
                        )
                        SettingsDivider()
                    }
                    if (!isCompleted && !isRunning) {
                        SettingsRow(
                            title = stringResource(R.string.detail_tool_refresh_link),
                            subtitle = stringResource(R.string.detail_tool_refresh_link_desc),
                            icon = Icons.Outlined.Link,
                            iconTint = FetchbirdTokens.Primary,
                            onClick = { showRefreshDialog = true }
                        )
                        SettingsDivider()
                    }
                    if (item.status == DownloadStatus.CONFLICT) {
                        SettingsRow(
                            title = stringResource(R.string.detail_tool_resolve_conflict),
                            subtitle = stringResource(R.string.detail_tool_resolve_conflict_desc),
                            icon = Icons.Outlined.FolderSpecial,
                            iconTint = FetchbirdTokens.StatusWarning,
                            onClick = { onOpenConflict(item.id) }
                        )
                        SettingsDivider()
                    }
                    SettingsRow(
                        title = stringResource(R.string.detail_tool_integrity),
                        subtitle = if (!item.checksumComputed.isNullOrBlank()) stringResource(R.string.detail_tool_integrity_recorded) else stringResource(R.string.detail_tool_integrity_desc),
                        icon = Icons.Outlined.Verified,
                        onClick = { onOpenIntegrity(item.id) }
                    )
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_saved_logins_title),
                        subtitle = stringResource(R.string.detail_tool_logins_desc, host),
                        icon = Icons.Outlined.Key,
                        onClick = { onOpenAuthVault(host, item.id) }
                    )
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.custom_headers_title),
                        subtitle = stringResource(R.string.detail_tool_custom_headers_desc, host),
                        icon = Icons.Outlined.Http,
                        onClick = { onOpenBearerHeaders(host, item.id) }
                    )
                }
            }

            // Source & Storage Details
            item(key = "detail_info", contentType = "info") {
                SettingsGroup(title = stringResource(R.string.detail_info_group)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(FetchBirdSpacing.Lg),
                        verticalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Md)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = FetchBirdSpacing.Sm)) {
                                Text(stringResource(R.string.detail_source_link), style = FetchbirdType.Supporting, color = FetchbirdTokens.OnSurfaceVariant)
                                Text(
                                    text = item.sourceUrl,
                                    style = FetchbirdType.MonoLog,
                                    color = FetchbirdTokens.OnSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Source URL", item.sourceUrl))
                                    Toast.makeText(context, context.getString(R.string.toast_link_copied), Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(FetchBirdDimensions.MinTouchTarget)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.menu_copy_link), tint = FetchbirdTokens.Primary)
                            }
                        }
                        SettingsDivider()
                        DetailInfoRow(stringResource(R.string.detail_info_save_location), item.finalFileUri ?: item.destinationUri ?: stringResource(R.string.integrity_app_private_storage))
                        DetailInfoRow(stringResource(R.string.detail_info_content_type), item.contentType ?: "application/octet-stream")
                        item.etag?.let { DetailInfoRow("ETag", it) }
                    }
                }
            }

            // Collapsible Segment Breakdown
            item(key = "detail_segments", contentType = "segments") {
                FetchBirdCard(contentPadding = PaddingValues(0.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable(role = Role.Button) { segmentsExpanded = !segmentsExpanded }
                            .padding(horizontal = FetchBirdSpacing.Lg, vertical = FetchBirdSpacing.Md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.detail_segments_title, segments.size), style = FetchbirdType.ItemTitle, color = FetchbirdTokens.OnSurface)
                            Text(stringResource(R.string.detail_segments_desc), style = FetchbirdType.Supporting, color = FetchbirdTokens.OnSurfaceVariant)
                        }
                        Icon(
                            imageVector = if (segmentsExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                            contentDescription = if (segmentsExpanded) stringResource(R.string.cd_hide_segments) else stringResource(R.string.cd_show_segments),
                            tint = FetchbirdTokens.OnSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = segmentsExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = FetchBirdSpacing.Lg, end = FetchBirdSpacing.Lg, bottom = FetchBirdSpacing.Lg),
                            verticalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)
                        ) {
                            if (segments.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.detail_segments_empty),
                                    style = FetchbirdType.Supporting,
                                    color = FetchbirdTokens.OnSurfaceVariant
                                )
                            } else {
                                segments.forEach { seg ->
                                    val pct = (seg.progressFraction * 100).toInt()
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(FetchBirdShapes.Chip)
                                            .background(FetchbirdTokens.SurfaceContainer)
                                            .padding(FetchBirdSpacing.Md),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    R.string.detail_segment_part,
                                                    seg.index + 1,
                                                    FormatUtils.formatBytes(seg.startByte),
                                                    FormatUtils.formatBytes(seg.endByte)
                                                ),
                                                style = FetchbirdType.MonoLog,
                                                color = FetchbirdTokens.OnSurface
                                            )
                                            Text(
                                                text = if (seg.status == "VERIFIED") stringResource(R.string.meta_verified) else "$pct%",
                                                style = FetchbirdType.MonoMetricSm,
                                                color = if (seg.status == "VERIFIED") FetchbirdTokens.StatusSuccess else FetchbirdTokens.Primary
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { seg.progressFraction.coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                            color = if (seg.status == "VERIFIED") FetchbirdTokens.StatusSuccess else FetchbirdTokens.Primary,
                                            trackColor = FetchbirdTokens.SurfaceContainerHigh,
                                            drawStopIndicator = {}
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRefreshDialog && item != null) {
        RefreshLinkDialog(
            item = item,
            onDismiss = { showRefreshDialog = false },
            onSubmitNewUrl = { freshUrl -> onRefreshLink(item.id, freshUrl) }
        )
    }

    if (showArchiveDialog && item != null) {
        ArchiveInspectorDialog(
            item = item,
            safTreeUri = safTreeUri,
            onDismiss = { showArchiveDialog = false }
        )
    }

    if (showCancelDialog && item != null) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            containerColor = FetchbirdTokens.Surface,
            title = { Text(stringResource(R.string.detail_cancel_dialog_title), style = FetchbirdType.SectionHeading, color = FetchbirdTokens.OnSurface) },
            text = {
                Text(
                    stringResource(R.string.detail_cancel_dialog_msg),
                    style = FetchbirdType.Body,
                    color = FetchbirdTokens.OnSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelDialog = false
                        onCancel(item.id, true)
                        onBack()
                    }
                ) {
                    Text(stringResource(R.string.detail_cancel_and_delete), style = FetchbirdType.ButtonLabel, color = FetchbirdTokens.Error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCancelDialog = false
                        onCancel(item.id, false)
                        onBack()
                    }
                ) {
                    Text(stringResource(R.string.detail_keep_partial), style = FetchbirdType.ButtonLabel, color = FetchbirdTokens.Primary)
                }
            }
        )
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = FetchbirdType.Supporting, color = FetchbirdTokens.OnSurfaceVariant)
        Text(
            text = value,
            style = FetchbirdType.MonoLog,
            color = FetchbirdTokens.OnSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun readableStatus(status: DownloadStatus): String = when (status) {
    DownloadStatus.RUNNING -> "Downloading"
    DownloadStatus.PROBING -> "Preparing"
    DownloadStatus.QUEUED -> "Queued"
    DownloadStatus.PAUSING -> "Pausing"
    DownloadStatus.PAUSED -> "Paused"
    DownloadStatus.RETRY_WAIT -> "Waiting to retry"
    DownloadStatus.VERIFYING -> "Verifying"
    DownloadStatus.COMMITTING -> "Saving file"
    DownloadStatus.CONFLICT -> "File conflict"
    DownloadStatus.COMPLETED -> "Completed"
    DownloadStatus.FAILED -> "Failed"
    DownloadStatus.CANCELED -> "Canceled"
    DownloadStatus.DRAFT -> "Draft"
}
