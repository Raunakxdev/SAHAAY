package com.example.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AlertType
import com.example.domain.model.ConnectionStateLabel
import com.example.domain.model.EmergencyAlert
import com.example.domain.usecase.CustomDemoAlertRequest
import com.example.presentation.components.AlertCard
import com.example.presentation.components.AlertDetailSheet
import com.example.presentation.components.SahaayCard
import com.example.presentation.components.SahaayLogoMark
import com.example.presentation.components.StatusPillBadge
import com.example.presentation.components.connectionStateColors
import com.example.presentation.onboarding.sahaayFieldColors
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonLime
import com.example.ui.theme.OnLimeInk
import com.example.ui.theme.PureIvory
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.WarmGrey
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenMap: (String?) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenEmergencyInfo: () -> Unit,
    onOpenHardwareSetup: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedAlert by remember { mutableStateOf<EmergencyAlert?>(null) }
    var showCustomDemoSheet by remember { mutableStateOf(false) }
    var showMoreDetails by remember { mutableStateOf(false) }

    val isInternetConnected = state.systemStatus.internetStatus == ConnectionStateLabel.ONLINE
    val isDeviceConnected = state.systemStatus.gatewayStatus == ConnectionStateLabel.CONNECTED
    val latestAlert = state.recentAlerts.firstOrNull()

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
                .testTag("home_lazy_column"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Clear Welcome Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        SahaayLogoMark()
                        Column {
                            Text(
                                text = if (state.userName.isNotBlank()) "Welcome, ${state.userName}" else "Welcome to SAHAAY",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MidnightBlack,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Get or send emergency help, even offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate
                            )
                        }
                    }

                    StatusPillBadge(
                        text = if (isInternetConnected) "Connected" else "Offline",
                        backgroundColor = if (isInternetConnected) NeonLime else SurfaceContainer,
                        contentColor = if (isInternetConnected) OnLimeInk else MidnightBlack,
                        borderColor = if (!isInternetConnected) WarmGrey else null,
                        showDot = true,
                        modifier = Modifier.testTag("home_internet_status_badge")
                    )
                }
            }

            if (state.lastBannerMessage != null) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonLime)
                            .border(1.dp, MidnightBlack.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.lastBannerMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = OnLimeInk,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::dismissBanner) {
                            Text("OK", color = MidnightBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 2. Three Large, Easy-to-Understand Emergency Actions
            item {
                SahaayCard(
                    modifier = Modifier.testTag("home_demo_controls_card"),
                    containerColor = PureIvory,
                    borderColor = MidnightBlack.copy(alpha = 0.2f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Need Help Now?",
                            style = MaterialTheme.typography.titleMedium,
                            color = MidnightBlack,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPillBadge(
                            text = if (state.isDemoMode) "Demo Mode" else "Hardware Mode",
                            backgroundColor = if (state.isDemoMode) MidnightBlack else NeonLime,
                            contentColor = if (state.isDemoMode) PureIvory else OnLimeInk
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.triggerPrimaryEmergencyAction(AlertType.SOS) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .testTag("demo_generate_sos_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmergencyRed,
                            contentColor = PureIvory
                        )
                    ) {
                        Icon(Icons.Filled.Sos, contentDescription = null, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Send SOS",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { viewModel.triggerPrimaryEmergencyAction(AlertType.LANDSLIDE) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .testTag("demo_generate_landslide_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WarningAmber,
                                contentColor = MidnightBlack
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Report Landslide",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { viewModel.triggerPrimaryEmergencyAction(AlertType.MEDICAL) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .testTag("demo_generate_medical_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonLime,
                                contentColor = MidnightBlack
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.LocalHospital, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Request Medical Help",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 3. Simple 3-Row Status Card (Details collapsed by default)
            item {
                SahaayCard(modifier = Modifier.testTag("home_system_status_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "App Status",
                            style = MaterialTheme.typography.titleMedium,
                            color = MidnightBlack
                        )
                        IconButton(
                            onClick = viewModel::refreshTelemetry,
                            modifier = Modifier.testTag("refresh_telemetry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Refresh connection status",
                                tint = MidnightBlack
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SoftIvory)
                            .border(1.dp, WarmGrey, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatusMatrixRow(
                            label = "Internet Connection",
                            customBadgeText = if (isInternetConnected) "Connected" else "Offline",
                            badgeBg = if (isInternetConnected) NeonLime else SurfaceContainer,
                            badgeFg = if (isInternetConnected) OnLimeInk else MidnightBlack,
                            showDot = isInternetConnected
                        )
                        StatusMatrixRow(
                            label = "Device Connection",
                            customBadgeText = if (isDeviceConnected) "Connected" else "Device Not Connected",
                            badgeBg = if (isDeviceConnected) NeonLime else com.example.ui.theme.WarningAmberContainer,
                            badgeFg = if (isDeviceConnected) OnLimeInk else com.example.ui.theme.OnWarningAmberContainer,
                            showDot = isDeviceConnected
                        )
                        StatusMatrixRow(
                            label = "App Mode",
                            customBadgeText = if (state.isDemoMode) "Demo Mode" else "Hardware Mode",
                            badgeBg = if (state.isDemoMode) MidnightBlack else NeonLime,
                            badgeFg = if (state.isDemoMode) PureIvory else OnLimeInk
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showMoreDetails = !showMoreDetails }) {
                            Text(
                                text = if (showMoreDetails) "Hide Details" else "Details & Test Options",
                                color = MidnightBlack,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        TextButton(onClick = onOpenEmergencyInfo) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = MidnightBlack, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Helplines", color = MidnightBlack)
                        }
                    }

                    if (showMoreDetails) {
                        Spacer(Modifier.height(6.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(SoftIvory)
                                .border(1.dp, WarmGrey, RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Use Demo Mode (Safe Testing)", style = MaterialTheme.typography.labelMedium, color = MidnightBlack)
                                    Text("Turn off to send live alerts via device or internet.", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                }
                                Switch(
                                    checked = state.isDemoMode,
                                    onCheckedChange = viewModel::setDemoMode,
                                    colors = SwitchDefaults.colors(checkedThumbColor = MidnightBlack, checkedTrackColor = NeonLime)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Test Without Location", style = MaterialTheme.typography.labelMedium, color = MidnightBlack)
                                    Text("Creates a test alert marked \"Location unavailable\"", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                }
                                Switch(
                                    checked = state.omitGpsInDemo,
                                    onCheckedChange = viewModel::setOmitGpsInDemo,
                                    modifier = Modifier.testTag("demo_missing_gps_switch"),
                                    colors = SwitchDefaults.colors(checkedThumbColor = MidnightBlack, checkedTrackColor = NeonLime)
                                )
                            }

                            OutlinedButton(
                                onClick = { showCustomDemoSheet = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("demo_custom_builder_button"),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, MidnightBlack)
                            ) {
                                Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp), tint = MidnightBlack)
                                Spacer(Modifier.width(6.dp))
                                Text("Custom Test Alert Parameters", color = MidnightBlack)
                            }

                            OutlinedButton(
                                onClick = onOpenHardwareSetup,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("configure_lora_gateway_button"),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, WarmGrey)
                            ) {
                                Icon(Icons.Outlined.Router, contentDescription = null, modifier = Modifier.size(16.dp), tint = MidnightBlack)
                                Spacer(Modifier.width(6.dp))
                                Text("Connect Device (${state.systemStatus.activeTransport.displayName})", color = MidnightBlack)
                            }
                        }
                    }
                }
            }

            // 4. Latest Emergency Alert (or No New Alerts)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Latest Emergency Alert",
                        style = MaterialTheme.typography.titleMedium,
                        color = MidnightBlack
                    )
                    if (state.recentAlerts.size > 1) {
                        TextButton(onClick = onOpenHistory) {
                            Text("View All (${state.recentAlerts.size})", color = MidnightBlack, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (latestAlert == null) {
                item {
                    SahaayCard(modifier = Modifier.testTag("home_empty_alerts_card")) {
                        Text(
                            text = "No New Alerts",
                            style = MaterialTheme.typography.titleMedium,
                            color = MidnightBlack
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Everything is quiet right now. Use Send SOS, Report Landslide, or Request Medical Help above whenever you need assistance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                }
            } else {
                item {
                    AlertCard(
                        alert = latestAlert,
                        onClick = { selectedAlert = latestAlert }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showCustomDemoSheet) {
        CustomDemoAlertSheet(
            onDismiss = { showCustomDemoSheet = false },
            onGenerate = { req, onErr ->
                viewModel.triggerCustomDemoAlert(
                    request = req,
                    onError = onErr,
                    onSuccess = { showCustomDemoSheet = false }
                )
            }
        )
    }

    selectedAlert?.let { alert ->
        AlertDetailSheet(
            alert = alert,
            onDismiss = { selectedAlert = null },
            onUpdateStatus = { newStatus ->
                viewModel.updateAlertStatus(alert.alertId, newStatus)
                selectedAlert = alert.copy(status = newStatus)
            },
            onOpenOnMap = { target -> onOpenMap(target.alertId) },
            onDispatchSms = { target -> viewModel.dispatchSmsForAlert(target) },
            onDeleteDemoAlert = if (alert.isDemo) { id -> viewModel.deleteDemoAlert(id) } else null
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomDemoAlertSheet(
    onDismiss: () -> Unit,
    onGenerate: (CustomDemoAlertRequest, (String) -> Unit) -> Unit
) {
    val istZone = remember { TimeZone.getTimeZone("Asia/Kolkata") }
    val sdf = remember {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("en", "IN")).apply { timeZone = istZone }
    }

    var selectedType by remember { mutableStateOf(AlertType.SOS) }
    var latInput by remember { mutableStateOf("30.4021") }
    var lonInput by remember { mutableStateOf("79.3210") }
    var omitGps by remember { mutableStateOf(false) }
    var messageInput by remember { mutableStateOf("Simulated mountain trail emergency test") }
    var deviceIdInput by remember { mutableStateOf("SAHAAY-DEMO-CUSTOM") }
    var regionInput by remember { mutableStateOf("Chamoli, Uttarakhand") }
    var timestampInput by remember { mutableStateOf(sdf.format(Date())) }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = PureIvory,
        contentColor = MidnightBlack
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Custom Demo Alert",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MidnightBlack
                )
                StatusPillBadge("DEMO ONLY", MidnightBlack, PureIvory)
            }

            Text(
                text = "Stored strictly locally with a DEMO badge. Never affects hardware records or triggers SMS.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )

            Text("Alert Type", style = MaterialTheme.typography.labelLarge, color = MidnightBlack)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AlertType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type.shortCode) },
                        modifier = Modifier.testTag("custom_demo_type_${type.shortCode.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonLime,
                            selectedLabelColor = MidnightBlack,
                            containerColor = SoftIvory,
                            labelColor = MidnightBlack
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Approximate GPS (DEMO)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MidnightBlack
                )
                StatusPillBadge("DEMO GPS", MidnightBlack, PureIvory)
            }

            // Himalayan sector GPS presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple("Chamoli", "30.4021", "79.3210"),
                    Triple("Kinnaur", "31.5407", "78.2742"),
                    Triple("Leh", "34.1526", "77.5771"),
                    Triple("Sikkim", "27.5094", "88.5327"),
                    Triple("Tawang", "27.5861", "91.8647")
                ).forEach { (label, pLat, pLon) ->
                    OutlinedButton(
                        onClick = {
                            omitGps = false
                            latInput = pLat
                            lonInput = pLon
                            regionInput = label
                        },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, WarmGrey),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = MidnightBlack)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(SoftIvory)
                    .border(1.dp, WarmGrey, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Omit GPS (Location unavailable)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MidnightBlack
                )
                Switch(
                    checked = omitGps,
                    onCheckedChange = { omitGps = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MidnightBlack,
                        checkedTrackColor = NeonLime
                    )
                )
            }

            if (!omitGps) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = latInput,
                        onValueChange = { latInput = it; errorText = null },
                        label = { Text("Latitude (DEMO)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_demo_lat_input"),
                        colors = sahaayFieldColors()
                    )
                    OutlinedTextField(
                        value = lonInput,
                        onValueChange = { lonInput = it; errorText = null },
                        label = { Text("Longitude (DEMO)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_demo_lon_input"),
                        colors = sahaayFieldColors()
                    )
                }
            }

            OutlinedTextField(
                value = messageInput,
                onValueChange = { messageInput = it; errorText = null },
                label = { Text("Custom Message") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_demo_message_input"),
                colors = sahaayFieldColors()
            )

            OutlinedTextField(
                value = timestampInput,
                onValueChange = { timestampInput = it; errorText = null },
                label = { Text("Timestamp (DD/MM/YYYY HH:mm IST)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_demo_timestamp_input"),
                colors = sahaayFieldColors()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Now" to 0L, "-15m" to 15 * 60_000L, "-1h" to 3600_000L, "-6h" to 6 * 3600_000L).forEach { (label, offset) ->
                    OutlinedButton(
                        onClick = {
                            timestampInput = sdf.format(Date(System.currentTimeMillis() - offset))
                        },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, WarmGrey),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = MidnightBlack)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = deviceIdInput,
                    onValueChange = { deviceIdInput = it },
                    label = { Text("Device ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = sahaayFieldColors()
                )
                OutlinedTextField(
                    value = regionInput,
                    onValueChange = { regionInput = it },
                    label = { Text("Sector Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = sahaayFieldColors()
                )
            }

            if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = EmergencyRed
                )
            }

            Button(
                onClick = {
                    val parsedTime = runCatching { sdf.parse(timestampInput.trim())?.time }.getOrNull()
                    if (parsedTime == null) {
                        errorText = "Enter timestamp as DD/MM/YYYY HH:mm (e.g. 13/11/2026 09:30)."
                        return@Button
                    }
                    val parsedLat = if (omitGps) null else latInput.trim().toDoubleOrNull()
                    val parsedLon = if (omitGps) null else lonInput.trim().toDoubleOrNull()
                    onGenerate(
                        CustomDemoAlertRequest(
                            alertType = selectedType,
                            customMessage = messageInput,
                            latitude = parsedLat,
                            longitude = parsedLon,
                            omitGps = omitGps,
                            timestampEpochMs = parsedTime,
                            deviceId = deviceIdInput,
                            regionName = regionInput
                        )
                    ) { msg -> errorText = msg }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("custom_demo_submit_button"),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonLime,
                    contentColor = MidnightBlack
                )
            ) {
                Text("Generate Custom DEMO Alert", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StatusMatrixRow(
    label: String,
    state: ConnectionStateLabel? = null,
    customBadgeText: String? = null,
    badgeBg: Color? = null,
    badgeFg: Color? = null,
    showDot: Boolean = false
) {
    val resolvedText = customBadgeText ?: state?.displayLabel.orEmpty()
    val (bg, fg) = if (badgeBg != null && badgeFg != null) {
        badgeBg to badgeFg
    } else if (state != null) {
        connectionStateColors(state)
    } else {
        PureIvory to MidnightBlack
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MidnightBlack
        )
        StatusPillBadge(
            text = resolvedText,
            backgroundColor = bg,
            contentColor = fg,
            borderColor = if (bg == PureIvory || bg == SurfaceContainer) WarmGrey else null,
            showDot = showDot || state == ConnectionStateLabel.ONLINE || state == ConnectionStateLabel.CONNECTED
        )
    }
}
