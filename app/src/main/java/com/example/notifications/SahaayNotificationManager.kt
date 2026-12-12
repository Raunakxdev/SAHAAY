package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.AlertType
import com.example.domain.model.EmergencyAlert
import com.example.domain.model.NotificationPreferences
import com.example.utils.IndiaFormatters

class SahaayNotificationManager(private val context: Context) {

    companion object {
        const val CHANNEL_SOS = "sahaay_sos_alerts"
        const val CHANNEL_HAZARDS = "sahaay_hazard_warnings"
        const val CHANNEL_SYSTEM = "sahaay_gateway_system"
        private const val GATEWAY_NOTIFICATION_ID = 9001
    }

    fun ensureChannelsCreated() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val sosChannel = NotificationChannel(
            CHANNEL_SOS,
            "SOS Emergency Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Critical offline & LoRa SOS distress beacons"
            enableVibration(true)
            enableLights(true)
        }

        val hazardChannel = NotificationChannel(
            CHANNEL_HAZARDS,
            "Landslide, Flood, Fire & Medical Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Mountain landslide warnings and medical assistance dispatches"
            enableVibration(true)
        }

        val systemChannel = NotificationChannel(
            CHANNEL_SYSTEM,
            "Gateway & System Status",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "LoRa gateway disconnection and operating mode notifications"
        }

        manager.createNotificationChannels(listOf(sosChannel, hazardChannel, systemChannel))
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyEmergencyAlert(alert: EmergencyAlert, prefs: NotificationPreferences) {
        ensureChannelsCreated()
        if (!hasNotificationPermission()) return

        val enabled = when (alert.alertType) {
            AlertType.SOS -> prefs.sosAlertsEnabled
            AlertType.LANDSLIDE -> prefs.landslideWarningsEnabled
            AlertType.FLOOD -> prefs.floodWarningsEnabled
            AlertType.FIRE -> prefs.fireWarningsEnabled
            AlertType.MEDICAL -> prefs.medicalAlertsEnabled
            AlertType.GENERAL -> true
        }
        if (!enabled) return

        val channelId = if (alert.alertType == AlertType.SOS) CHANNEL_SOS else CHANNEL_HAZARDS
        val prefix = if (alert.isDemo) "[DEMO] " else ""
        val title = "$prefix${alert.alertType.displayName} • ${alert.deviceId}"
        val coords = IndiaFormatters.formatCoordinates(alert.latitude, alert.longitude)
        val body = "${alert.regionName} ($coords)\n${alert.message}"

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("alert_id", alert.alertId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.alertId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (!prefs.vibrationEnabled) {
            builder.setSilent(true)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(alert.alertId.hashCode(), builder.build())
        }
    }

    fun notifyGatewayStatusChange(
        title: String,
        message: String,
        prefs: NotificationPreferences
    ) {
        ensureChannelsCreated()
        if (!prefs.gatewayDisconnectAlertsEnabled || !hasNotificationPermission()) return

        val builder = NotificationCompat.Builder(context, CHANNEL_SYSTEM)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)

        runCatching {
            NotificationManagerCompat.from(context).notify(GATEWAY_NOTIFICATION_ID, builder.build())
        }
    }
}
