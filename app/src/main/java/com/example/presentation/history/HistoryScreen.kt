package com.example.presentation.history

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AlertType
import com.example.domain.model.EmergencyAlert
import com.example.presentation.components.AlertCard
import com.example.presentation.components.AlertDetailSheet
import com.example.presentation.components.SahaayCard
import com.example.presentation.components.StatusPillBadge
import com.example.presentation.onboarding.sahaayFieldColors
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.EmergencyRedContainer
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonLime
import com.example.ui.theme.OnEmergencyRedContainer
import com.example.ui.theme.OnLimeInk
import com.example.ui.theme.PureIvory
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmGrey
import kotlinx.coroutines.launch

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onOpenOnMap: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedAlert by remember { mutableStateOf<EmergencyAlert?>(null) }
    var showAdvancedOptions by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val jsonText = viewModel.buildBackupJson()
                val ok = runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonText.toByteArray())
                    }
                    true
                }.getOrDefault(false)
                viewModel.setFeedback(
                    if (ok) "Saved alert backup to your phone." else "Could not save backup file."
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftIvory),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Previous Alerts",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MidnightBlack
                        )
                        Text(
                            text = "Saved safely on this phone",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                    IconButton(
                        onClick = { exportLauncher.launch("sahaay_alerts_backup.json") },
                        modifier = Modifier.testTag("history_export_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = "Save backup copy",
                            tint = MidnightBlack
                        )
                    }
                }
            }

            if (state.statusFeedback != null) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonLime)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.statusFeedback.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = OnLimeInk,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.setFeedback(null) }) {
                            Text("OK", color = MidnightBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Primary Type Filter Pills: All, SOS, Landslide, Medical
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val primaryTabs = listOf(
                        null to ("All" to "history_filter_all"),
                        AlertType.SOS to ("SOS" to "history_filter_sos"),
                        AlertType.LANDSLIDE to ("Landslide" to "history_filter_landslide"),
                        AlertType.MEDICAL to ("Medical" to "history_filter_medical")
                    )
                    primaryTabs.forEach { (type, labelAndTag) ->
                        val active = state.filterState.typeFilter == type
                        FilterChip(
                            selected = active,
                            onClick = { viewModel.setTypeFilter(type) },
                            label = {
                                Text(
                                    text = labelAndTag.first,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag(labelAndTag.second),
                            colors = sahaayFilterChipColors()
                        )
                    }
                }
            }

            // Simple Search Bar
            item {
                OutlinedTextField(
                    value = state.filterState.deviceSearchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    placeholder = { Text("Search by place or message...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input"),
                    colors = sahaayFieldColors()
                )
            }

            // Optional More Filters & Test Alert Management (kept collapsed by default for simplicity)
            item {
                SahaayCard(containerColor = PureIvory) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.Tune, contentDescription = null, tint = MidnightBlack, modifier = Modifier.size(18.dp))
                            Text(
                                text = "More Filters & Test Alerts",
                                style = MaterialTheme.typography.labelLarge,
                                color = MidnightBlack
                            )
                        }
                        TextButton(
                            onClick = { showAdvancedOptions = !showAdvancedOptions },
                            modifier = Modifier.testTag("history_more_options_toggle")
                        ) {
                            Text(
                                text = if (showAdvancedOptions) "Hide" else "Show",
                                color = MidnightBlack,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (showAdvancedOptions) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SourceFilter.entries.forEach { source ->
                                val active = state.filterState.sourceFilter == source
                                Button(
                                    onClick = { viewModel.setSourceFilter(source) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .testTag("history_source_${source.name.lowercase()}"),
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (active) MidnightBlack else PureIvory,
                                        contentColor = if (active) NeonLime else MidnightBlack
                                    ),
                                    border = BorderStroke(1.dp, if (active) MidnightBlack else WarmGrey),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = when (source) {
                                            SourceFilter.ALL -> "All"
                                            SourceFilter.HARDWARE -> "Real"
                                            SourceFilter.DEMO -> "Demo"
                                        },
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DateRangeFilter.entries.forEach { dateRange ->
                                FilterChip(
                                    selected = state.filterState.dateFilter == dateRange,
                                    onClick = { viewModel.setDateFilter(dateRange) },
                                    label = { Text(dateRange.label) },
                                    colors = sahaayFilterChipColors()
                                )
                            }
                        }

                        if (state.totalDemoCount > 0) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Demo Alerts (${state.totalDemoCount})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MidnightBlack
                                )
                                StatusPillBadge(
                                    text = "TEST DATA",
                                    backgroundColor = MidnightBlack,
                                    contentColor = PureIvory
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = viewModel::toggleSelectionMode,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("history_select_demo_button"),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, WarmGrey),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MidnightBlack)
                                ) {
                                    Text(
                                        if (state.filterState.selectionMode) "Cancel" else "Select"
                                    )
                                }

                                if (state.filterState.selectionMode && state.filterState.selectedDemoIds.isNotEmpty()) {
                                    Button(
                                        onClick = viewModel::deleteSelectedDemoRecords,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 44.dp)
                                            .testTag("history_delete_selected_demo_button"),
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmergencyRed,
                                            contentColor = PureIvory
                                        )
                                    ) {
                                        Text("Delete (${state.filterState.selectedDemoIds.size})")
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = viewModel::resetAllDemoData,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 44.dp)
                                            .testTag("history_reset_demo_button"),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.45f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = EmergencyRedContainer.copy(alpha = 0.3f),
                                            contentColor = OnEmergencyRedContainer
                                        )
                                    ) {
                                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Clear Demo")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.filteredAlerts.isEmpty()) {
                item {
                    SahaayCard(modifier = Modifier.testTag("history_empty_card")) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = MutedSlate,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No previous alerts found",
                                style = MaterialTheme.typography.titleSmall,
                                color = MidnightBlack
                            )
                            Text(
                                text = "Try choosing All above, or send a test alert from the Home tab.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate
                            )
                        }
                    }
                }
            } else {
                items(state.filteredAlerts, key = { it.alertId }) { alert ->
                    val isSelected = alert.alertId in state.filterState.selectedDemoIds
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.filterState.selectionMode && alert.isDemo) {
                            IconButton(
                                onClick = { viewModel.toggleDemoSelection(alert.alertId) },
                                modifier = Modifier.testTag("select_demo_checkbox_${alert.alertId}")
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                    contentDescription = "Select test alert",
                                    tint = MidnightBlack
                                )
                            }
                        }
                        AlertCard(
                            alert = alert,
                            selectionMode = state.filterState.selectionMode && alert.isDemo,
                            isSelected = isSelected,
                            onClick = {
                                if (state.filterState.selectionMode && alert.isDemo) {
                                    viewModel.toggleDemoSelection(alert.alertId)
                                } else {
                                    selectedAlert = alert
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    selectedAlert?.let { alert ->
        AlertDetailSheet(
            alert = alert,
            onDismiss = { selectedAlert = null },
            onUpdateStatus = { newStatus ->
                viewModel.updateAlertStatus(alert.alertId, newStatus)
                selectedAlert = alert.copy(status = newStatus)
            },
            onOpenOnMap = { target -> onOpenOnMap(target.alertId) },
            onDispatchSms = { /* Handled from Home or Emergency Contacts */ },
            onDeleteDemoAlert = if (alert.isDemo) { id -> viewModel.deleteSingleDemoRecord(id) } else null
        )
    }
}

@Composable
private fun sahaayFilterChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = NeonLime,
    selectedLabelColor = MidnightBlack,
    containerColor = PureIvory,
    labelColor = MidnightBlack
)
