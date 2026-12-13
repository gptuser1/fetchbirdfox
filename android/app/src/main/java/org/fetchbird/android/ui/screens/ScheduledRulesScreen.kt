package org.fetchbird.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiLock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fetchbird.android.R
import org.fetchbird.android.domain.model.ScheduleRules
import org.fetchbird.android.domain.util.FormatUtils
import org.fetchbird.android.ui.components.FetchBirdCard
import org.fetchbird.android.ui.components.FetchbirdStackTopBar
import org.fetchbird.android.ui.components.PrimaryButton
import org.fetchbird.android.ui.components.SecondaryButton
import org.fetchbird.android.ui.components.SettingsDivider
import org.fetchbird.android.ui.components.SettingsGroup
import org.fetchbird.android.ui.components.SettingsToggleRow
import org.fetchbird.android.ui.components.StatusIndicator
import org.fetchbird.android.ui.theme.FetchBirdDimensions
import org.fetchbird.android.ui.theme.FetchBirdIconSizes
import org.fetchbird.android.ui.theme.FetchBirdShapes
import org.fetchbird.android.ui.theme.FetchBirdSpacing
import org.fetchbird.android.ui.theme.FetchbirdTokens
import org.fetchbird.android.ui.theme.FetchbirdType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduledRulesScreen(
    initialRules: ScheduleRules,
    onSaveRules: (ScheduleRules) -> Unit,
    onCheckRules: (ScheduleRules) -> String = { "Schedule rules ready" },
    onBack: () -> Unit
) {
    var rules by remember(initialRules) { mutableStateOf(initialRules) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var showAddSsid by remember { mutableStateOf(false) }
    var newSsid by remember { mutableStateOf("") }

    val durationHours = ((rules.endHour - rules.startHour) + 24) % 24
    val effectiveDuration = if (durationHours == 0) 24 else durationHours

    Scaffold(
        containerColor = FetchbirdTokens.Background,
        topBar = { FetchbirdStackTopBar(title = stringResource(R.string.settings_scheduled_title), onBack = onBack) }
    ) { innerPadding ->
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
            item(key = "sched_banner", contentType = "banner") {
                FetchBirdCard(contentPadding = PaddingValues(FetchBirdSpacing.Lg)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm),
                            modifier = Modifier.weight(1f).padding(end = FetchBirdSpacing.Sm)
                        ) {
                            Icon(Icons.Outlined.NightsStay, contentDescription = null, tint = FetchbirdTokens.Primary, modifier = Modifier.size(FetchBirdIconSizes.Md))
                            Column {
                                Text(
                                    text = if (rules.enabled) stringResource(R.string.scheduled_status_active) else stringResource(R.string.scheduled_status_disabled),
                                    style = FetchbirdType.ItemTitle,
                                    color = FetchbirdTokens.OnSurface
                                )
                                Text(
                                    text = stringResource(
                                        R.string.scheduled_starts_at,
                                        FormatUtils.formatHour(rules.startHour),
                                        effectiveDuration
                                    ),
                                    style = FetchbirdType.Supporting,
                                    color = FetchbirdTokens.OnSurfaceVariant
                                )
                            }
                        }
                        StatusIndicator(
                            text = if (rules.enabled) stringResource(R.string.common_status_enabled) else stringResource(R.string.settings_schedule_off),
                            textColor = if (rules.enabled) FetchbirdTokens.Primary else FetchbirdTokens.OnSurfaceVariant,
                            containerColor = if (rules.enabled) FetchbirdTokens.PrimaryContainer else FetchbirdTokens.SurfaceContainer
                        )
                    }
                }
            }

            // Off-Peak Window & Active Days
            item(key = "sched_window", contentType = "group") {
                SettingsGroup(title = stringResource(R.string.scheduled_time_window)) {
                    SettingsToggleRow(
                        title = stringResource(R.string.scheduled_enable_off_peak),
                        subtitle = stringResource(R.string.scheduled_enable_off_peak_desc),
                        icon = Icons.Outlined.NightsStay,
                        checked = rules.enabled,
                        onCheckedChange = { rules = rules.copy(enabled = it) }
                    )
                    SettingsDivider()
                    Column(
                        modifier = Modifier.padding(FetchBirdSpacing.Lg),
                        verticalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Md)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)) {
                            TimeStepperCard(
                                label = stringResource(R.string.scheduled_start_time),
                                hour = rules.startHour,
                                onAdjust = { d -> rules = rules.copy(startHour = (rules.startHour + d + 24) % 24) },
                                modifier = Modifier.weight(1f)
                            )
                            TimeStepperCard(
                                label = stringResource(R.string.scheduled_end_time),
                                hour = rules.endHour,
                                onAdjust = { d -> rules = rules.copy(endHour = (rules.endHour + d + 24) % 24) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(FetchBirdShapes.Chip)
                                .background(FetchbirdTokens.SurfaceContainer)
                                .padding(FetchBirdSpacing.Md),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(stringResource(R.string.scheduled_timeline), style = FetchbirdType.Supporting, color = FetchbirdTokens.OnSurfaceVariant)
                                Text(stringResource(R.string.scheduled_hours_active, effectiveDuration), style = FetchbirdType.MonoMetricSm, color = FetchbirdTokens.Primary)
                            }
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(FetchbirdTokens.SurfaceContainerHigh)
                            ) {
                                val startFrac = rules.startHour / 24f
                                val firstSegFrac = (effectiveDuration / 24f).coerceAtMost(1f - startFrac)
                                val wrapFrac = ((rules.startHour + effectiveDuration) - 24).coerceAtLeast(0) / 24f
                                Box(
                                    modifier = Modifier
                                        .offset(x = maxWidth * startFrac)
                                        .width(maxWidth * firstSegFrac)
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(FetchbirdTokens.Primary)
                                )
                                if (wrapFrac > 0f && effectiveDuration < 24) {
                                    Box(
                                        modifier = Modifier
                                            .width(maxWidth * wrapFrac.coerceAtMost(startFrac))
                                            .height(12.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(FetchbirdTokens.Primary)
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach { t ->
                                    Text(t, style = FetchbirdType.Supporting, color = FetchbirdTokens.OnSurfaceVariant)
                                }
                            }
                        }

                        Text(stringResource(R.string.scheduled_active_days), style = FetchbirdType.Supporting, color = FetchbirdTokens.OnSurfaceVariant)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                stringResource(R.string.scheduled_day_mon),
                                stringResource(R.string.scheduled_day_tue),
                                stringResource(R.string.scheduled_day_wed),
                                stringResource(R.string.scheduled_day_thu),
                                stringResource(R.string.scheduled_day_fri),
                                stringResource(R.string.scheduled_day_sat),
                                stringResource(R.string.scheduled_day_sun)
                            ).forEachIndexed { idx, day ->
                                val bit = 1 shl idx
                                val active = (rules.activeDaysMask and bit) != 0
                                Surface(
                                    color = if (active) FetchbirdTokens.PrimaryContainer else FetchbirdTokens.SurfaceContainer,
                                    shape = FetchBirdShapes.Chip,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) FetchbirdTokens.Primary else FetchbirdTokens.OutlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .clip(FetchBirdShapes.Chip)
                                        .clickable { rules = rules.copy(activeDaysMask = rules.activeDaysMask xor bit) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = day,
                                            style = FetchbirdType.ButtonLabel,
                                            color = if (active) FetchbirdTokens.OnPrimaryContainer else FetchbirdTokens.OnSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Network Conditions
            item(key = "sched_network", contentType = "group") {
                SettingsGroup(title = stringResource(R.string.scheduled_network_conditions)) {
                    SettingsToggleRow(
                        title = stringResource(R.string.scheduled_unmetered_wifi),
                        subtitle = stringResource(R.string.scheduled_unmetered_wifi_desc),
                        icon = Icons.Outlined.WifiLock,
                        checked = rules.unmeteredWifiOnly,
                        onCheckedChange = { rules = rules.copy(unmeteredWifiOnly = it) }
                    )
                    SettingsDivider()
                    Column(
                        modifier = Modifier.padding(FetchBirdSpacing.Lg),
                        verticalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)
                    ) {
                        Text(stringResource(R.string.scheduled_allowed_networks), style = FetchbirdType.Supporting, color = FetchbirdTokens.OnSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm), verticalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)) {
                            rules.ssidWhitelist.forEach { ssid ->
                                Surface(
                                    color = FetchbirdTokens.SurfaceContainer,
                                    shape = FetchBirdShapes.Chip,
                                    border = BorderStroke(1.dp, FetchbirdTokens.OutlineVariant)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                                    ) {
                                        Icon(Icons.Outlined.Wifi, contentDescription = null, tint = FetchbirdTokens.Primary, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(ssid, style = FetchbirdType.Supporting, color = FetchbirdTokens.OnSurface)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.cd_remove_network, ssid),
                                            tint = FetchbirdTokens.OnSurfaceVariant,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { rules = rules.copy(ssidWhitelist = rules.ssidWhitelist - ssid) }
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = FetchbirdTokens.PrimaryContainer,
                                shape = FetchBirdShapes.Chip,
                                modifier = Modifier
                                    .clip(FetchBirdShapes.Chip)
                                    .clickable { showAddSsid = true }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, tint = FetchbirdTokens.OnPrimaryContainer, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.scheduled_add_wifi), style = FetchbirdType.Supporting, fontWeight = FontWeight.Medium, color = FetchbirdTokens.OnPrimaryContainer)
                                }
                            }
                        }
                    }
                    SettingsDivider()
                    SettingsToggleRow(
                        title = stringResource(R.string.scheduled_vpn_protection),
                        subtitle = stringResource(R.string.scheduled_vpn_protection_desc),
                        checked = rules.roamVpnGuard,
                        onCheckedChange = { rules = rules.copy(roamVpnGuard = it) }
                    )
                }
            }

            // Battery & Thermal
            item(key = "sched_power", contentType = "group") {
                SettingsGroup(title = stringResource(R.string.scheduled_battery_thermal)) {
                    SettingsToggleRow(
                        title = stringResource(R.string.scheduled_require_charger),
                        subtitle = stringResource(R.string.scheduled_require_charger_desc),
                        icon = Icons.Outlined.BatteryChargingFull,
                        checked = rules.requireCharging,
                        onCheckedChange = { rules = rules.copy(requireCharging = it) }
                    )
                    SettingsDivider()
                    Column(
                        modifier = Modifier.padding(FetchBirdSpacing.Lg),
                        verticalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.scheduled_min_battery), style = FetchbirdType.ItemTitle, color = FetchbirdTokens.OnSurface)
                            Text("${rules.minBatteryPercent}%", style = FetchbirdType.MonoMetricMd, color = FetchbirdTokens.Primary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)) {
                            Surface(
                                color = FetchbirdTokens.SurfaceContainer,
                                shape = FetchBirdShapes.Chip,
                                border = BorderStroke(1.dp, FetchbirdTokens.OutlineVariant)
                            ) {
                                IconButton(
                                    onClick = { rules = rules.copy(minBatteryPercent = (rules.minBatteryPercent - 5).coerceAtLeast(5)) },
                                    modifier = Modifier.size(FetchBirdDimensions.MinTouchTarget)
                                ) {
                                    Icon(Icons.Outlined.Remove, contentDescription = stringResource(R.string.cd_decrease_min_battery))
                                }
                            }
                            LinearProgressIndicator(
                                progress = { rules.minBatteryPercent / 100f },
                                modifier = Modifier.weight(1f).height(8.dp).clip(CircleShape),
                                color = FetchbirdTokens.Primary,
                                trackColor = FetchbirdTokens.SurfaceContainerHigh,
                                drawStopIndicator = {}
                            )
                            Surface(
                                color = FetchbirdTokens.SurfaceContainer,
                                shape = FetchBirdShapes.Chip,
                                border = BorderStroke(1.dp, FetchbirdTokens.OutlineVariant)
                            ) {
                                IconButton(
                                    onClick = { rules = rules.copy(minBatteryPercent = (rules.minBatteryPercent + 5).coerceAtMost(80)) },
                                    modifier = Modifier.size(FetchBirdDimensions.MinTouchTarget)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.cd_increase_min_battery))
                                }
                            }
                        }
                    }
                    SettingsDivider()
                    SettingsToggleRow(
                        title = stringResource(R.string.scheduled_thermal_protection),
                        subtitle = stringResource(R.string.scheduled_thermal_protection_desc),
                        checked = rules.thermalProtection,
                        onCheckedChange = { rules = rules.copy(thermalProtection = it) }
                    )
                }
            }

            // Save Actions
            item(key = "sched_actions", contentType = "actions") {
                val savedFeedback = stringResource(R.string.scheduled_feedback_saved)
                Column(verticalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)) {
                    FetchBirdCard(contentPadding = PaddingValues(FetchBirdSpacing.Md)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = FetchbirdTokens.OnSurfaceVariant, modifier = Modifier.size(18.dp))
                            Text(
                                stringResource(R.string.scheduled_job_note),
                                style = FetchbirdType.Supporting,
                                color = FetchbirdTokens.OnSurfaceVariant
                            )
                        }
                    }

                    feedback?.let { msg ->
                        StatusIndicator(
                            text = msg,
                            textColor = FetchbirdTokens.StatusSuccess,
                            containerColor = FetchbirdTokens.StatusSuccess.copy(alpha = 0.14f),
                            icon = Icons.Outlined.CheckCircle
                        )
                    }

                    PrimaryButton(
                        text = stringResource(R.string.scheduled_action_save),
                        onClick = {
                            onSaveRules(rules)
                            feedback = savedFeedback
                        },
                        icon = Icons.Outlined.CheckCircle,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SecondaryButton(
                        text = stringResource(R.string.scheduled_action_check),
                        onClick = { feedback = onCheckRules(rules) },
                        icon = Icons.Outlined.PlayArrow,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showAddSsid) {
        AlertDialog(
            onDismissRequest = { showAddSsid = false },
            containerColor = FetchbirdTokens.Surface,
            title = { Text(stringResource(R.string.scheduled_add_wifi_title), style = FetchbirdType.SectionHeading, color = FetchbirdTokens.OnSurface) },
            text = {
                BasicTextField(
                    value = newSsid,
                    onValueChange = { newSsid = it },
                    singleLine = true,
                    textStyle = FetchbirdType.Body.copy(color = FetchbirdTokens.OnSurface),
                    cursorBrush = SolidColor(FetchbirdTokens.Primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clip(FetchBirdShapes.Input)
                        .background(FetchbirdTokens.SurfaceContainer)
                        .padding(FetchBirdSpacing.Md)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = newSsid.trim()
                    if (trimmed.isNotEmpty() && !rules.ssidWhitelist.contains(trimmed)) {
                        rules = rules.copy(ssidWhitelist = rules.ssidWhitelist + trimmed)
                    }
                    newSsid = ""
                    showAddSsid = false
                }) { Text(stringResource(R.string.common_add), style = FetchbirdType.ButtonLabel, color = FetchbirdTokens.Primary) }
            },
            dismissButton = {
                TextButton(onClick = { showAddSsid = false }) {
                    Text(stringResource(R.string.action_cancel), style = FetchbirdType.ButtonLabel, color = FetchbirdTokens.OnSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun TimeStepperCard(label: String, hour: Int, onAdjust: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(FetchBirdShapes.Chip)
            .background(FetchbirdTokens.SurfaceContainer)
            .padding(FetchBirdSpacing.Md),
        verticalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)
    ) {
        Text(label, style = FetchbirdType.Supporting, color = FetchbirdTokens.OnSurfaceVariant)
        Text(FormatUtils.formatHour(hour), style = FetchbirdType.MonoMetricMd, color = FetchbirdTokens.Primary)
        Row(horizontalArrangement = Arrangement.spacedBy(FetchBirdSpacing.Sm)) {
            Surface(
                color = FetchbirdTokens.Surface,
                shape = FetchBirdShapes.Chip,
                border = BorderStroke(1.dp, FetchbirdTokens.OutlineVariant)
            ) {
                IconButton(
                    onClick = { onAdjust(-1) },
                    modifier = Modifier.size(FetchBirdDimensions.MinTouchTarget)
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = stringResource(R.string.cd_earlier_hour), tint = FetchbirdTokens.OnSurface)
                }
            }
            Surface(
                color = FetchbirdTokens.Surface,
                shape = FetchBirdShapes.Chip,
                border = BorderStroke(1.dp, FetchbirdTokens.OutlineVariant)
            ) {
                IconButton(
                    onClick = { onAdjust(1) },
                    modifier = Modifier.size(FetchBirdDimensions.MinTouchTarget)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.cd_later_hour), tint = FetchbirdTokens.OnSurface)
                }
            }
        }
    }
}
