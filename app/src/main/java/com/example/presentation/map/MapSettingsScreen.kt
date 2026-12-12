package com.example.presentation.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.OfflineMapStatus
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
import com.example.ui.theme.OnWarningAmberContainer
import com.example.ui.theme.PureIvory
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmGrey
import com.example.ui.theme.WarningAmberContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapSettingsScreen(
    viewModel: MapViewModel,
    onBack: () -> Unit,
    onFocusRegionOnMap: () -> Unit
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var styleUrlInput by remember(state.mapTileStyleUrl) { mutableStateOf(state.mapTileStyleUrl) }
    var maxZoomSlider by remember(state.mapDownloadMaxZoom) { mutableFloatStateOf(state.mapDownloadMaxZoom.toFloat()) }

    val cachedCount = state.offlineRegions.count {
        it.status == OfflineMapStatus.BUNDLED || it.status == OfflineMapStatus.CACHED
    }

    Scaffold(
        containerColor = SoftIvory,
        topBar = {
            TopAppBar(
                title = { Text("Map Settings & Offline Tiles", color = MidnightBlack) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("map_settings_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = MidnightBlack)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SoftIvory)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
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
                    SahaayCard(modifier = Modifier.testTag("map_settings_summary_card")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MapLibre Offline Storage",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MidnightBlack
                                )
                                Text(
                                    text = "$cachedCount of ${state.offlineRegions.size} Himalayan regions ready offline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate
                                )
                            }
                            StatusPillBadge(
                                text = "OFFLINE READY",
                                backgroundColor = NeonLime,
                                contentColor = OnLimeInk,
                                showDot = true
                            )
                        }
                    }
                }

                // Tile Style, Engine & Zoom Configuration
                item {
                    SahaayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MapLibre Native Offline Engine",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MidnightBlack
                                )
                                Text(
                                    text = "Uses bundled asset://map/himalaya_style.json & downloaded tiles",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate
                                )
                            }
                            Switch(
                                checked = state.useMapLibreNative,
                                onCheckedChange = viewModel::setUseMapLibreNative,
                                modifier = Modifier.testTag("map_engine_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MidnightBlack,
                                    checkedTrackColor = NeonLime,
                                    uncheckedThumbColor = MidnightBlack,
                                    uncheckedTrackColor = WarmGrey
                                )
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "MapLibre Tile Source & Zoom",
                            style = MaterialTheme.typography.titleSmall,
                            color = MidnightBlack
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = styleUrlInput,
                            onValueChange = { styleUrlInput = it },
                            label = { Text("MapLibre Style JSON URI") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = sahaayFieldColors()
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Download Max Zoom: ${maxZoomSlider.toInt()} (Min Zoom: 6)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MidnightBlack
                        )
                        Slider(
                            value = maxZoomSlider,
                            onValueChange = { maxZoomSlider = it },
                            valueRange = 7f..14f,
                            steps = 6,
                            colors = SliderDefaults.colors(
                                thumbColor = MidnightBlack,
                                activeTrackColor = NeonLime
                            )
                        )
                        Button(
                            onClick = { viewModel.saveMapSettings(styleUrlInput, maxZoomSlider.toInt()) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MidnightBlack,
                                contentColor = NeonLime
                            )
                        ) {
                            Text("Save Map Tile Settings", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                item {
                    Text(
                        text = "Downloadable Himalayan & Custom Regions",
                        style = MaterialTheme.typography.titleMedium,
                        color = MidnightBlack
                    )
                }

                items(state.offlineRegions, key = { it.regionId }) { region ->
                    SahaayCard(
                        modifier = Modifier.testTag("map_region_card_${region.regionId}"),
                        onClick = {
                            viewModel.focusRegion(region)
                            onFocusRegionOnMap()
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = region.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MidnightBlack
                                )
                                Text(
                                    text = "${region.stateName} • Elev ${region.elevationMeters}m • ~${region.estimatedSizeMb} MB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate
                                )
                            }
                            val (bg, fg) = when (region.status) {
                                OfflineMapStatus.BUNDLED, OfflineMapStatus.CACHED -> NeonLime to OnLimeInk
                                OfflineMapStatus.DOWNLOADING -> MidnightBlack to NeonLime
                                OfflineMapStatus.PAUSED -> WarningAmberContainer to OnWarningAmberContainer
                                OfflineMapStatus.FAILED -> EmergencyRedContainer to OnEmergencyRedContainer
                                OfflineMapStatus.AVAILABLE -> PureIvory to MidnightBlack
                            }
                            StatusPillBadge(
                                text = region.status.label,
                                backgroundColor = bg,
                                contentColor = fg,
                                borderColor = WarmGrey
                            )
                        }

                        if (region.status == OfflineMapStatus.DOWNLOADING || region.downloadProgress in 1..99) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { region.downloadProgress / 100f },
                                modifier = Modifier.fillMaxWidth(),
                                color = NeonLime,
                                trackColor = WarmGrey
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Progress: ${region.downloadProgress}% • Tiles ${region.completedTileCount}/${region.requiredTileCount} • ${region.downloadedBytes / 1024} KB",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate
                            )
                        }

                        if (!region.errorMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = region.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = EmergencyRed
                            )
                        }

                        if (region.status != OfflineMapStatus.BUNDLED) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (region.status == OfflineMapStatus.DOWNLOADING) {
                                    OutlinedButton(
                                        onClick = { viewModel.pauseRegionDownload(region.regionId) },
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, MidnightBlack)
                                    ) {
                                        Icon(Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Pause", color = MidnightBlack)
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.downloadRegion(region) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 44.dp)
                                            .testTag("download_region_${region.regionId}"),
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NeonLime,
                                            contentColor = MidnightBlack
                                        )
                                    ) {
                                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (region.status == OfflineMapStatus.CACHED) "Re-Download" else "Download",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                if (region.status == OfflineMapStatus.CACHED || region.isCustomSelection) {
                                    OutlinedButton(
                                        onClick = { viewModel.deleteRegionTiles(region) },
                                        modifier = Modifier.heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.5f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmergencyRed)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete offline tiles", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
