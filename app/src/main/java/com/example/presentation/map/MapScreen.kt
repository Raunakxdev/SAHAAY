package com.example.presentation.map

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AlertType
import com.example.domain.model.OfflineMapStatus
import com.example.presentation.components.SahaayCard
import com.example.presentation.components.StatusPillBadge
import com.example.presentation.components.plainAlertTitle
import com.example.presentation.onboarding.sahaayFieldColors
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.EmergencyRedContainer
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonLime
import com.example.ui.theme.OnEmergencyRedContainer
import com.example.ui.theme.OnLimeInk
import com.example.ui.theme.OnWarningAmberContainer
import com.example.ui.theme.PureIvory
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmGrey
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.utils.IndiaFormatters

@Composable
fun MapScreen(
    viewModel: MapViewModel,
    initialAlertId: String? = null,
    onOpenMapSettings: () -> Unit = {},
    onOpenAlertDetail: (String) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var zoomLevel by remember { mutableFloatStateOf(1.2f) }
    var customAreaName by remember { mutableStateOf("") }

    LaunchedEffect(initialAlertId) {
        if (initialAlertId != null) {
            viewModel.selectAlert(initialAlertId)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.refreshDeviceLocation()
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
                .fillMaxSize()
                .testTag("map_lazy_column"),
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
                            text = "Emergency Map",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MidnightBlack
                        )
                        Text(
                            text = "Tap any pin for full emergency details",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = viewModel::toggleRegionSelectionMode,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("map_select_area_button"),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, MidnightBlack),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (state.isSelectingDownloadArea) NeonLime else PureIvory,
                                contentColor = MidnightBlack
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Outlined.CropFree, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (state.isSelectingDownloadArea) "Cancel" else "Save Area")
                        }
                        IconButton(
                            onClick = onOpenMapSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(PureIvory)
                                .border(1.dp, MidnightBlack, RoundedCornerShape(999.dp))
                                .testTag("map_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Open Offline Map Settings",
                                tint = MidnightBlack
                            )
                        }
                    }
                }
            }

            // Quick Alert Type Filter Chips (All, SOS, Landslide, Medical)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        null to ("All (${state.mappableAlerts.size + state.missingGpsAlerts.size})" to "map_filter_all"),
                        AlertType.SOS to ("SOS (${state.sosCount})" to "map_filter_sos"),
                        AlertType.LANDSLIDE to ("Landslide (${state.landslideCount})" to "map_filter_landslide"),
                        AlertType.MEDICAL to ("Medical (${state.medicalCount})" to "map_filter_medical")
                    ).forEach { (type, labelAndTag) ->
                        val active = state.selectedTypeFilter == type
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
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonLime,
                                selectedLabelColor = MidnightBlack,
                                containerColor = PureIvory,
                                labelColor = MidnightBlack
                            )
                        )
                    }
                }
            }

            if (state.activeDownloadsCount > 0) {
                item {
                    val active = state.offlineRegions.firstOrNull { it.status == OfflineMapStatus.DOWNLOADING }
                    SahaayCard(containerColor = PureIvory, borderColor = MidnightBlack) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Saving Offline Map: ${active?.name.orEmpty()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MidnightBlack
                            )
                            Text(
                                text = "${active?.downloadProgress ?: 0}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MidnightBlack,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (active?.downloadProgress ?: 0) / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = NeonLime,
                            trackColor = WarmGrey
                        )
                    }
                }
            }

            // Interactive Offline Map Surface (MapLibre Native or Vector Fallback)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .testTag("map_canvas_container")
                ) {
                    HimalayanOfflineMapSurface(
                        alerts = state.filteredMappableAlerts,
                        regions = state.offlineRegions,
                        selectedAlertId = state.selectedAlert?.alertId,
                        centerLat = state.focusedCenterLat,
                        centerLon = state.focusedCenterLon,
                        userLocation = state.userDeviceLocation,
                        useMapLibreNative = state.useMapLibreNative,
                        zoomLevel = zoomLevel,
                        onSelectAlert = { id ->
                            viewModel.selectAlert(id)
                            onOpenAlertDetail(id)
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (state.isSelectingDownloadArea) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(136.dp)
                                .border(2.dp, MidnightBlack, RoundedCornerShape(8.dp))
                                .background(NeonLime.copy(alpha = 0.16f))
                        ) {
                            Text(
                                text = "AREA TO SAVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MidnightBlack,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(NeonLime)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Zoom & Locate controls
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MapControlIconButton(
                            onClick = { zoomLevel = (zoomLevel + 0.4f).coerceAtMost(4.0f) },
                            contentDescription = "Zoom in map",
                            icon = Icons.Outlined.Add,
                            modifier = Modifier.testTag("map_zoom_in_button")
                        )
                        MapControlIconButton(
                            onClick = { zoomLevel = (zoomLevel - 0.4f).coerceAtLeast(0.7f) },
                            contentDescription = "Zoom out map",
                            icon = Icons.Outlined.Remove,
                            modifier = Modifier.testTag("map_zoom_out_button")
                        )
                        MapControlIconButton(
                            onClick = {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            },
                            contentDescription = "Center on my location",
                            icon = Icons.Outlined.MyLocation,
                            modifier = Modifier.testTag("map_locate_button")
                        )
                    }
                }
            }

            if (state.isSelectingDownloadArea) {
                item {
                    val center = state.pendingSelectionCenter ?: (state.focusedCenterLat to state.focusedCenterLon)
                    SahaayCard(borderColor = MidnightBlack) {
                        Text(
                            text = "Save This Map Area for Offline Use",
                            style = MaterialTheme.typography.titleSmall,
                            color = MidnightBlack
                        )
                        Text(
                            text = "Centered near ${IndiaFormatters.formatCoordinates(center.first, center.second)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customAreaName,
                            onValueChange = { customAreaName = it },
                            label = { Text("Area Name (Optional)") },
                            placeholder = { Text("e.g. Kedarnath Trail") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("map_custom_region_name_input"),
                            colors = sahaayFieldColors()
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                viewModel.downloadSelectedMapArea(customAreaName)
                                customAreaName = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("map_download_selected_area_button"),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonLime,
                                contentColor = MidnightBlack
                            )
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download Area for Offline Use", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Simple Legend + Critical Alert Summary + Offline Maps Button
            item {
                SahaayCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            LegendDot("SOS", EmergencyRed)
                            LegendDot("Landslide", WarningAmber)
                            LegendDot("Medical", NeonLime)
                        }
                        StatusPillBadge(
                            text = if (state.criticalCount > 0) "${state.criticalCount} critical" else "${state.filteredMappableAlerts.size} on map",
                            backgroundColor = if (state.criticalCount > 0) EmergencyRedContainer else SoftIvory,
                            contentColor = if (state.criticalCount > 0) OnEmergencyRedContainer else MidnightBlack,
                            borderColor = if (state.criticalCount > 0) EmergencyRed.copy(alpha = 0.4f) else WarmGrey
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenMapSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("map_open_offline_settings_button"),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, WarmGrey),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MidnightBlack)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Offline Map Areas (${state.offlineRegions.size})")
                    }
                }
            }

            // Friendly Location Unavailable Card
            if (state.filteredMissingGpsAlerts.isNotEmpty()) {
                item {
                    SahaayCard(
                        modifier = Modifier.testTag("map_missing_gps_card"),
                        containerColor = WarningAmberContainer.copy(alpha = 0.35f),
                        borderColor = WarningAmber
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOff,
                                contentDescription = null,
                                tint = OnWarningAmberContainer
                            )
                            Text(
                                text = "Location unavailable for ${state.filteredMissingGpsAlerts.size} alert(s)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MidnightBlack
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "These alerts do not include GPS coordinates, so they cannot be pinned on the map. Tap one to view details.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                        Spacer(Modifier.height(6.dp))
                        state.filteredMissingGpsAlerts.forEach { noGps ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable {
                                        viewModel.selectAlert(noGps.alertId)
                                        onOpenAlertDetail(noGps.alertId)
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${plainAlertTitle(noGps.alertType)} • ${noGps.regionName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MidnightBlack
                                )
                                Text(
                                    text = "View details",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnWarningAmberContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Pinned Alerts List (Tap to Open Full-Screen Details)
            if (state.filteredMappableAlerts.isNotEmpty()) {
                item {
                    Text(
                        text = "Pinned Alerts (Tap for Full Details)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MidnightBlack,
                        modifier = Modifier.testTag("map_pinned_alerts_header")
                    )
                }
                items(state.filteredMappableAlerts, key = { it.alertId }) { alert ->
                    SahaayCard(
                        modifier = Modifier.testTag("map_pinned_alert_${alert.alertId}"),
                        onClick = {
                            viewModel.selectAlert(alert.alertId)
                            onOpenAlertDetail(alert.alertId)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = plainAlertTitle(alert.alertType),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MidnightBlack,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${alert.regionName} • ${IndiaFormatters.formatCoordinates(alert.latitude, alert.longitude)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (alert.isDemo) {
                                    StatusPillBadge("DEMO", MidnightBlack, PureIvory)
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = "Open alert details",
                                    tint = MidnightBlack
                                )
                            }
                        }
                    }
                }
            } else if (state.filteredMissingGpsAlerts.isEmpty()) {
                item {
                    SahaayCard {
                        Text(
                            text = "No alerts on the map yet",
                            style = MaterialTheme.typography.titleSmall,
                            color = MidnightBlack
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "When an SOS, landslide, or medical alert has a location, it will appear as a colored marker here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MapControlIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(PureIvory)
            .border(1.dp, WarmGrey, RoundedCornerShape(8.dp))
    ) {
        Icon(icon, contentDescription = contentDescription, tint = MidnightBlack)
    }
}

@Composable
private fun LegendDot(label: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MidnightBlack
        )
    }
}
