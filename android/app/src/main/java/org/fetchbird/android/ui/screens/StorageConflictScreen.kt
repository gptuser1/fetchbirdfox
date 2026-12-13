package org.fetchbird.android.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fetchbird.android.R
import org.fetchbird.android.domain.model.ConflictPolicy
import org.fetchbird.android.domain.model.DownloadItem
import org.fetchbird.android.domain.util.FormatUtils
import org.fetchbird.android.storage.saf.SafManager
import org.fetchbird.android.ui.components.ConfirmationDialog
import org.fetchbird.android.ui.components.EmptyState
import org.fetchbird.android.ui.components.FetchBirdCard
import org.fetchbird.android.ui.components.FetchbirdStackTopBar
import org.fetchbird.android.ui.components.PrimaryButton
import org.fetchbird.android.ui.components.SecondaryButton
import org.fetchbird.android.ui.components.SectionHeader
import org.fetchbird.android.ui.components.StatusIndicator
import org.fetchbird.android.ui.theme.FetchBirdDimensions
import org.fetchbird.android.ui.theme.FetchBirdIconSizes
import org.fetchbird.android.ui.theme.FetchBirdShapes
import org.fetchbird.android.ui.theme.FetchBirdSpacing
import org.fetchbird.android.ui.theme.FetchbirdTokens
import org.fetchbird.android.ui.theme.FetchbirdType

@Composable
fun StorageConflictScreen(
    item: DownloadItem?,
    onResolve: (downloadId: String, policy: ConflictPolicy, newTreeUri: Uri?) -> Unit,
    onDiscardCache: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedPolicy by remember { mutableStateOf(ConflictPolicy.AUTO_RENAME) }
    var pickedTreeUri by remember { mutableStateOf<Uri?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val safLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            pickedTreeUri = uri
            selectedPolicy = ConflictPolicy.REPICK_SAF
        }
    }

    Scaffold(
        containerColor = FetchbirdTokens.Background,
        topBar = { FetchbirdStackTopBar(title = stringResource(R.string.status_file_conflict), onBack = onBack) }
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
                    title = stringResource(R.string.conflict_empty_title),
                    description = stringResource(R.string.conflict_empty_desc)
                )
            }
            return@Scaffold
        }

        if (showDiscardDialog) {
            ConfirmationDialog(
                title = stringResource(R.string.conflict_discard_title),
                message = stringResource(R.string.conflict_discard_msg, item.displayName),
                confirmLabel = stringResource(R.string.conflict_discard_confirm),
                isDestructive = true,
                onConfirm = {
                    showDiscardDialog = false
                    onDiscardCache(item.id)
                    onBack()
                },
                onDismiss = { showDiscardDialog = false }
            )
        }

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
            item(key = "conflict_hero", contentType = "hero") {
                FetchBirdCard(contentPadding = PaddingValues(FetchBirdSpacing.Lg)) {
                    Column(verticalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)) {
                        StatusIndicator(
                            text = stringResource(R.string.conflict_exists_badge),
                            textColor = FetchbirdTokens.StatusWarning,
                            containerColor = FetchbirdTokens.StatusWarning.copy(alpha = 0.14f),
                            icon = Icons.Outlined.FolderSpecial
                        )
                        Text(item.displayName, style = FetchbirdType.SectionHeading, color = FetchbirdTokens.OnSurface)
                        Text(
                            text = stringResource(
                                R.string.conflict_hero_desc,
                                FormatUtils.formatBytes(item.downloadedBytes)
                            ),
                            style = FetchbirdType.Body,
                            color = FetchbirdTokens.OnSurfaceVariant
                        )
                        Text(
                            text = item.destinationUri ?: stringResource(R.string.conflict_default_folder),
                            style = FetchbirdType.MonoLog,
                            color = FetchbirdTokens.OnSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            item(key = "conflict_options_hdr", contentType = "header") {
                SectionHeader(title = stringResource(R.string.conflict_options_header))
            }

            item(key = "conflict_options", contentType = "options") {
                val options = listOf(
                    Triple(
                        ConflictPolicy.AUTO_RENAME,
                        stringResource(R.string.conflict_option_keep_both),
                        stringResource(R.string.conflict_option_keep_both_desc)
                    ),
                    Triple(
                        ConflictPolicy.OVERWRITE,
                        stringResource(R.string.conflict_option_replace),
                        stringResource(R.string.conflict_option_replace_desc)
                    ),
                    Triple(
                        ConflictPolicy.DEDUPLICATE,
                        stringResource(R.string.conflict_option_dedupe),
                        stringResource(R.string.conflict_option_dedupe_desc)
                    ),
                    Triple(
                        ConflictPolicy.REPICK_SAF,
                        stringResource(R.string.conflict_option_repick),
                        stringResource(R.string.conflict_option_repick_desc)
                    )
                )
                Column(verticalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)) {
                    options.forEach { (policy, title, desc) ->
                        val selected = selectedPolicy == policy
                        Surface(
                            color = if (selected) FetchbirdTokens.PrimaryContainer else FetchbirdTokens.Surface,
                            shape = FetchBirdShapes.Card,
                            border = BorderStroke(
                                1.dp,
                                if (selected) FetchbirdTokens.Primary else FetchbirdTokens.OutlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.RadioButton) {
                                    if (policy == ConflictPolicy.REPICK_SAF) safLauncher.launch(null)
                                    else selectedPolicy = policy
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(FetchBirdSpacing.Lg),
                                verticalAlignment = Alignment.Top
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = FetchbirdTokens.Primary,
                                        unselectedColor = FetchbirdTokens.OnSurfaceVariant
                                    )
                                )
                                Spacer(modifier = Modifier.width(FetchBirdSpacing.Sm))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = FetchbirdType.ItemTitle,
                                        color = if (selected) FetchbirdTokens.OnPrimaryContainer else FetchbirdTokens.OnSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (policy == ConflictPolicy.REPICK_SAF && pickedTreeUri != null) {
                                            stringResource(
                                                R.string.conflict_selected_folder,
                                                SafManager.describeTreeUri(pickedTreeUri)
                                            )
                                        } else desc,
                                        style = FetchbirdType.Supporting,
                                        color = if (selected) FetchbirdTokens.OnPrimaryContainer.copy(alpha = 0.85f) else FetchbirdTokens.OnSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "conflict_safeguard", contentType = "info") {
                FetchBirdCard(contentPadding = PaddingValues(FetchBirdSpacing.Md)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = FetchbirdTokens.Primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.conflict_safeguard),
                            style = FetchbirdType.Supporting,
                            color = FetchbirdTokens.OnSurfaceVariant
                        )
                    }
                }
            }

            item(key = "conflict_ctas", contentType = "cta") {
                Column(verticalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)) {
                    val needsFolderPick = selectedPolicy == ConflictPolicy.REPICK_SAF && pickedTreeUri == null
                    PrimaryButton(
                        text = if (needsFolderPick) stringResource(R.string.conflict_action_pick_folder) else stringResource(R.string.conflict_action_resolve),
                        onClick = {
                            if (needsFolderPick) {
                                safLauncher.launch(null)
                            } else {
                                onResolve(item.id, selectedPolicy, pickedTreeUri)
                                onBack()
                            }
                        },
                        icon = Icons.AutoMirrored.Outlined.DriveFileMove,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SecondaryButton(
                        text = stringResource(R.string.conflict_action_decide_later),
                        onClick = onBack,
                        icon = Icons.Outlined.HourglassTop,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { showDiscardDialog = true },
                        shape = FetchBirdShapes.Button,
                        border = BorderStroke(1.dp, FetchbirdTokens.OutlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FetchbirdTokens.Error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(FetchBirdDimensions.ButtonHeight)
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(FetchBirdIconSizes.Sm))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.conflict_action_discard), style = FetchbirdType.ButtonLabel)
                    }
                }
            }
        }
    }
}
