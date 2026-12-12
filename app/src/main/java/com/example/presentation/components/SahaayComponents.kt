package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AlertType
import com.example.domain.model.ConnectionStateLabel
import com.example.domain.model.EmergencyAlert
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
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.WarmGrey
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.utils.IndiaFormatters

@Composable
fun SahaayCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PureIvory,
    borderColor: Color = WarmGrey,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun SahaayLogoMark(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MidnightBlack),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(26.dp)) {
            val w = size.width
            val h = size.height
            // Mountain peak silhouette
            val mountain = Path().apply {
                moveTo(w * 0.1f, h * 0.85f)
                lineTo(w * 0.45f, h * 0.28f)
                lineTo(w * 0.62f, h * 0.56f)
                lineTo(w * 0.74f, h * 0.40f)
                lineTo(w * 0.92f, h * 0.85f)
                close()
            }
            drawPath(path = mountain, color = PureIvory)

            // Radiating LoRa beacon arcs in Neon Lime
            drawArc(
                color = NeonLime,
                startAngle = 215f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(w * 0.25f, h * 0.04f),
                size = androidx.compose.ui.geometry.Size(w * 0.40f, h * 0.40f),
                style = Stroke(width = 2.4f, cap = StrokeCap.Round)
            )
            drawCircle(
                color = NeonLime,
                radius = 2.6f,
                center = Offset(w * 0.45f, h * 0.22f)
            )
        }
    }
}

@Composable
fun StatusPillBadge(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    showDot: Boolean = false
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(backgroundColor)
            .then(
                if (borderColor != null) {
                    Modifier.border(1.dp, borderColor, RoundedCornerShape(999.dp))
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(contentColor)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun connectionStateColors(state: ConnectionStateLabel): Pair<Color, Color> = when (state) {
    ConnectionStateLabel.ONLINE, ConnectionStateLabel.CONNECTED -> NeonLime to OnLimeInk
    ConnectionStateLabel.OFFLINE -> SurfaceContainer to MidnightBlack
    ConnectionStateLabel.SIMULATED -> MidnightBlack to PureIvory
    ConnectionStateLabel.DISCONNECTED -> WarningAmberContainer to OnWarningAmberContainer
    ConnectionStateLabel.NOT_CONFIGURED -> WarningAmberContainer to OnWarningAmberContainer
}

fun alertTypeVisuals(type: AlertType): Triple<Color, Color, ImageVector> = when (type) {
    AlertType.SOS -> Triple(EmergencyRed, PureIvory, Icons.Filled.Sos)
    AlertType.LANDSLIDE -> Triple(WarningAmber, MidnightBlack, Icons.Filled.Warning)
    AlertType.FLOOD -> Triple(Color(0xFF2196F3), PureIvory, Icons.Filled.Warning)
    AlertType.FIRE -> Triple(EmergencyRed, PureIvory, Icons.Filled.Warning)
    AlertType.MEDICAL -> Triple(NeonLime, MidnightBlack, Icons.Filled.LocalHospital)
    AlertType.GENERAL -> Triple(SurfaceContainer, MidnightBlack, Icons.Filled.NotificationsActive)
}

fun plainAlertTitle(type: AlertType): String = when (type) {
    AlertType.SOS -> "SOS Emergency"
    AlertType.LANDSLIDE -> "Landslide Warning"
    AlertType.FLOOD -> "Flood Warning"
    AlertType.FIRE -> "Fire Warning"
    AlertType.MEDICAL -> "Medical Help Needed"
    AlertType.GENERAL -> "Emergency Alert"
}

fun plainAlertGuidance(alert: EmergencyAlert): String = when {
    alert.status == com.example.domain.model.AlertDeliveryStatus.RESOLVED ->
        "Marked safe and resolved. No further action needed."
    alert.alertType == AlertType.SOS ->
        "Check the map location and contact local rescue or dial 112 if you have signal."
    alert.alertType == AlertType.LANDSLIDE ->
        "Stay away from steep slopes and blocked roads. Move to safe higher ground."
    alert.alertType == AlertType.FLOOD ->
        "Move away from rising water and avoid crossing flooded roads or streams."
    alert.alertType == AlertType.FIRE ->
        "Move away from smoke and flames; follow local emergency instructions."
    alert.alertType == AlertType.MEDICAL ->
        "Provide first aid if nearby, or call 108 ambulance when mobile signal is available."
    else ->
        "Read the alert details and stay careful in this area."
}

fun plainAlertStatusLabel(status: com.example.domain.model.AlertDeliveryStatus): String = when (status) {
    com.example.domain.model.AlertDeliveryStatus.RESOLVED -> "Safe / Resolved"
    com.example.domain.model.AlertDeliveryStatus.ACKNOWLEDGED -> "Help On The Way"
    com.example.domain.model.AlertDeliveryStatus.DELAYED -> "Delayed"
    com.example.domain.model.AlertDeliveryStatus.PENDING_SYNC -> "Saved Offline"
    com.example.domain.model.AlertDeliveryStatus.RECEIVED -> "Active Alert"
}

@Composable
fun AlertCard(
    alert: EmergencyAlert,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectionMode: Boolean = false,
    isSelected: Boolean = false
) {
    val (badgeBg, badgeFg, icon) = alertTypeVisuals(alert.alertType)
    val isResolved = alert.status == com.example.domain.model.AlertDeliveryStatus.RESOLVED
    val borderColor = when {
        isSelected -> MidnightBlack
        isResolved -> NeonLime
        alert.alertType == AlertType.SOS -> EmergencyRed.copy(alpha = 0.55f)
        alert.alertType == AlertType.LANDSLIDE -> WarningAmber.copy(alpha = 0.65f)
        else -> WarmGrey
    }

    val statusBg = when {
        isResolved -> NeonLime
        alert.alertType == AlertType.SOS -> EmergencyRedContainer
        else -> WarningAmberContainer
    }
    val statusFg = when {
        isResolved -> OnLimeInk
        alert.alertType == AlertType.SOS -> OnEmergencyRedContainer
        else -> OnWarningAmberContainer
    }

    SahaayCard(
        modifier = modifier.testTag("alert_card_${alert.alertId}"),
        containerColor = if (isSelected) SurfaceContainer else PureIvory,
        borderColor = borderColor,
        onClick = onClick
    ) {
        // Header row: Clear Icon + Plain Title + Status + Demo tag if applicable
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
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isResolved) NeonLime else badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = plainAlertTitle(alert.alertType),
                        tint = if (isResolved) OnLimeInk else badgeFg,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = plainAlertTitle(alert.alertType),
                        style = MaterialTheme.typography.titleMedium,
                        color = MidnightBlack,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (alert.isDemo) {
                        Text(
                            text = "Test Alert (Demo Mode)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                    }
                }
            }

            StatusPillBadge(
                text = plainAlertStatusLabel(alert.status),
                backgroundColor = statusBg,
                contentColor = statusFg
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 4 Simple Beginner-Friendly Answers: What / Where / When / What to do
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(SoftIvory)
                .border(1.dp, WarmGrey, RoundedCornerShape(8.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "What happened: ${alert.message.removePrefix("[DEMO]").trim()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MidnightBlack,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (alert.hasCoordinates) Icons.Outlined.LocationOn else Icons.Outlined.LocationOff,
                    contentDescription = "Location",
                    tint = if (alert.hasCoordinates) MidnightBlack else WarningAmber,
                    modifier = Modifier.size(15.dp)
                )
                val whereText = if (alert.hasCoordinates) {
                    "${alert.regionName} (${IndiaFormatters.formatCoordinates(alert.latitude, alert.longitude)})"
                } else {
                    "${alert.regionName} • Location unavailable"
                }
                Text(
                    text = "Where: $whereText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MidnightBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = "When",
                    tint = MutedSlate,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "When: ${IndiaFormatters.formatDateTimeIst(alert.timestampEpochMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
            }

            Text(
                text = "What to do: ${plainAlertGuidance(alert)}",
                style = MaterialTheme.typography.bodySmall,
                color = MidnightBlack,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
