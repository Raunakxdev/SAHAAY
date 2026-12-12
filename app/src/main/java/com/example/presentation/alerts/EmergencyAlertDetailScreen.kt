package com.example.presentation.alerts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.AlertType
import com.example.presentation.components.SahaayCard
import com.example.presentation.components.StatusPillBadge
import com.example.presentation.components.alertTypeVisuals
import com.example.presentation.components.plainAlertGuidance
import com.example.presentation.components.plainAlertStatusLabel
import com.example.presentation.components.plainAlertTitle
import com.example.presentation.map.MapViewModel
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
import com.example.ui.theme.WarningAmberContainer
import com.example.utils.IndiaFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyAlertDetailScreen(
    alertId: String,
    viewModel: MapViewModel,
    onBack: () -> Unit,
    onCenterOnMap: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val alert by viewModel.observeAlertById(alertId).collectAsStateWithLifecycle(initialValue = null)
    var showTechnicalDetails by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = SoftIvory,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = alert?.let { plainAlertTitle(it.alertType) } ?: "Emergency Details",
                        color = MidnightBlack
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("alert_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back to Map",
                            tint = MidnightBlack
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SoftIvory)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SoftIvory),
            contentAlignment = Alignment.TopCenter
        ) {
            val currentAlert = alert
            if (currentAlert == null) {
                SahaayCard(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Alert not found",
                        style = MaterialTheme.typography.titleMedium,
                        color = MidnightBlack
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "This alert may have been cleared from local storage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onBack,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonLime,
                            contentColor = MidnightBlack
                        )
                    ) {
                        Text("Back to Map", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                val (badgeBg, badgeFg, typeIcon) = alertTypeVisuals(currentAlert.alertType)
                val isResolved = currentAlert.status == AlertDeliveryStatus.RESOLVED
                val bannerColor = when {
                    isResolved -> NeonLime.copy(alpha = 0.35f)
                    currentAlert.alertType == AlertType.SOS -> EmergencyRedContainer
                    else -> WarningAmberContainer.copy(alpha = 0.55f)
                }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .testTag("alert_detail_screen"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.detailFeedbackMessage != null) {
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
                                    text = state.detailFeedbackMessage.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OnLimeInk,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = viewModel::clearDetailFeedback) {
                                    Text("OK", color = MidnightBlack, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Severity Header Banner
                    item {
                        SahaayCard(
                            containerColor = bannerColor,
                            borderColor = if (currentAlert.alertType == AlertType.SOS && !isResolved) EmergencyRed else WarmGrey
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(badgeBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = typeIcon,
                                            contentDescription = null,
                                            tint = badgeFg,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = plainAlertTitle(currentAlert.alertType),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MidnightBlack,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = plainAlertStatusLabel(currentAlert.status),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MidnightBlack
                                        )
                                    }
                                }
                                StatusPillBadge(
                                    text = if (currentAlert.isDemo) "Demo Mode" else "Live Alert",
                                    backgroundColor = if (currentAlert.isDemo) MidnightBlack else NeonLime,
                                    contentColor = if (currentAlert.isDemo) PureIvory else OnLimeInk
                                )
                            }

                            if (currentAlert.isDemo) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "This is a test alert saved only on your phone. It does not contact emergency services.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MidnightBlack
                                )
                            }
                        }
                    }

                    // 4-Question Basic Emergency Details Card
                    item {
                        SahaayCard(modifier = Modifier.testTag("alert_detail_summary_card")) {
                            Text(
                                text = "Emergency Summary",
                                style = MaterialTheme.typography.titleMedium,
                                color = MidnightBlack,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(10.dp))
                            DetailRow("What happened?", currentAlert.message.removePrefix("[DEMO]").trim())
                            Spacer(Modifier.height(8.dp))
                            DetailRow("Where?", currentAlert.regionName)
                            Spacer(Modifier.height(8.dp))
                            DetailRow("Location", IndiaFormatters.formatCoordinates(currentAlert.latitude, currentAlert.longitude))
                            Spacer(Modifier.height(8.dp))
                            DetailRow("When?", IndiaFormatters.formatDateTimeIst(currentAlert.timestampEpochMs))
                            Spacer(Modifier.height(8.dp))
                            DetailRow("What to do?", plainAlertGuidance(currentAlert))
                        }
                    }

                    // Response & Map Controls
                    item {
                        SahaayCard(modifier = Modifier.testTag("alert_detail_actions_card")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.updateAlertStatus(currentAlert.alertId, AlertDeliveryStatus.ACKNOWLEDGED)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("detail_acknowledge_button"),
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonLime,
                                        contentColor = MidnightBlack
                                    )
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Got It", fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        viewModel.updateAlertStatus(currentAlert.alertId, AlertDeliveryStatus.RESOLVED)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("detail_resolve_button"),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, MidnightBlack),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MidnightBlack)
                                ) {
                                    Text("Mark Safe", fontWeight = FontWeight.SemiBold)
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onCenterOnMap(currentAlert.alertId) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("detail_center_on_map_button"),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, WarmGrey),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MidnightBlack)
                                ) {
                                    Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Center on Map")
                                }

                                if (!currentAlert.isDemo) {
                                    OutlinedButton(
                                        onClick = { viewModel.dispatchSmsForAlert(currentAlert) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("detail_send_sms_button"),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, EmergencyRed),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmergencyRed)
                                    ) {
                                        Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Send SMS")
                                    }
                                }
                            }

                            if (currentAlert.isDemo) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { viewModel.deleteDemoAlert(currentAlert.alertId, onBack) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("detail_delete_demo_button"),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.5f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = EmergencyRedContainer.copy(alpha = 0.35f),
                                        contentColor = OnEmergencyRedContainer
                                    )
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Delete Test Alert")
                                }
                            }
                        }
                    }

                    // Collapsible Technical Details
                    item {
                        SahaayCard {
                            TextButton(
                                onClick = { showTechnicalDetails = !showTechnicalDetails },
                                modifier = Modifier.testTag("detail_technical_toggle")
                            ) {
                                Text(
                                    text = if (showTechnicalDetails) "Hide Technical Details" else "Show Technical Details",
                                    color = MidnightBlack,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            if (showTechnicalDetails) {
                                Spacer(Modifier.height(6.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(SoftIvory)
                                        .border(1.dp, WarmGrey, RoundedCornerShape(8.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    DetailRow("Alert ID", currentAlert.alertId)
                                    DetailRow("Device ID", currentAlert.deviceId)
                                    DetailRow("Connected Device", currentAlert.gatewayId)
                                    DetailRow("Source Mode", currentAlert.source.label)
                                    if (currentAlert.rssiDbm != null) {
                                        DetailRow("Signal", "${currentAlert.rssiDbm} dBm / ${currentAlert.snrDb ?: "--"} dB")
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
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MutedSlate
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MidnightBlack,
            fontWeight = FontWeight.Medium
        )
    }
}
