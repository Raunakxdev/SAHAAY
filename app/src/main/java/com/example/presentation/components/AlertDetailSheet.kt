package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.EmergencyAlert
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
import com.example.utils.IndiaFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertDetailSheet(
    alert: EmergencyAlert,
    onDismiss: () -> Unit,
    onUpdateStatus: (AlertDeliveryStatus) -> Unit,
    onOpenOnMap: (EmergencyAlert) -> Unit,
    onDispatchSms: (EmergencyAlert) -> Unit,
    onDeleteDemoAlert: ((String) -> Unit)? = null
) {
    var showTechnicalDetails by remember { mutableStateOf(false) }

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
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = plainAlertTitle(alert.alertType),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MidnightBlack
                )
                StatusPillBadge(
                    text = if (alert.isDemo) "Demo Mode" else "Live Alert",
                    backgroundColor = if (alert.isDemo) MidnightBlack else NeonLime,
                    contentColor = if (alert.isDemo) PureIvory else OnLimeInk
                )
            }

            if (alert.isDemo) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SoftIvory)
                        .border(1.dp, WarmGrey, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "This is a test alert saved only on your phone. It does not send real SOS messages or SMS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                }
            }

            // Plain 4-question summary
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(SoftIvory)
                    .border(1.dp, WarmGrey, RoundedCornerShape(8.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailRow("What happened?", alert.message.removePrefix("[DEMO]").trim())
                DetailRow("Where?", alert.regionName)
                DetailRow("Location", IndiaFormatters.formatCoordinates(alert.latitude, alert.longitude))
                DetailRow("When?", IndiaFormatters.formatDateTimeIst(alert.timestampEpochMs))
                DetailRow("Current Status", plainAlertStatusLabel(alert.status))
                DetailRow("What to do", plainAlertGuidance(alert))
            }

            // Optional expandable technical details
            TextButton(onClick = { showTechnicalDetails = !showTechnicalDetails }) {
                Text(
                    text = if (showTechnicalDetails) "Hide Technical Details" else "Show Technical Details",
                    color = MidnightBlack,
                    fontWeight = FontWeight.Medium
                )
            }

            if (showTechnicalDetails) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SoftIvory)
                        .border(1.dp, WarmGrey, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DetailRow("Alert ID", alert.alertId)
                    DetailRow("Device ID", alert.deviceId)
                    DetailRow("Connected Device", alert.gatewayId)
                    DetailRow("Source Mode", alert.source.label)
                    if (alert.rssiDbm != null) {
                        DetailRow("Signal", "${alert.rssiDbm} dBm / ${alert.snrDb ?: "--"} dB")
                    }
                }
            }

            // Simple Clear Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onUpdateStatus(AlertDeliveryStatus.ACKNOWLEDGED) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("acknowledge_alert_button"),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonLime,
                        contentColor = MidnightBlack
                    )
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Got It", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = { onUpdateStatus(AlertDeliveryStatus.RESOLVED) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("resolve_alert_button"),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, WarmGrey),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MidnightBlack)
                ) {
                    Text("Mark Safe", fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenOnMap(alert)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("view_alert_on_map_button"),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, MidnightBlack),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MidnightBlack)
                ) {
                    Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("See on Map")
                }

                if (!alert.isDemo) {
                    OutlinedButton(
                        onClick = { onDispatchSms(alert) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dispatch_sms_alert_button"),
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

            if (alert.isDemo && onDeleteDemoAlert != null) {
                OutlinedButton(
                    onClick = {
                        onDeleteDemoAlert(alert.alertId)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("delete_demo_alert_button"),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = EmergencyRedContainer.copy(alpha = 0.4f),
                        contentColor = OnEmergencyRedContainer
                    )
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete Test Alert")
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MutedSlate
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MidnightBlack
        )
    }
}
