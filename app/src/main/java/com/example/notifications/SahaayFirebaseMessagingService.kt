
package com.example.notifications

import android.util.Log
import com.example.SahaayApplication
import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.AlertSource
import com.example.domain.model.AlertType
import com.example.domain.model.EmergencyAlert
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SahaayFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)

        serviceScope.launch {
            runCatching { FcmTokenRegistrar.register(applicationContext, token) }
                .onFailure { Log.e("SAHAAY_FCM", "Token registration attempt failed", it) }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val data = message.data

        val title = message.notification?.title
            ?: data["title"]
            ?: "SAHAAY Emergency Alert"

        val body = message.notification?.body
            ?: data["message"]
            ?: "A new emergency alert has been received."

        serviceScope.launch {
            try {
                val app = application as SahaayApplication
                val container = app.container

                val preferences =
                    container.preferencesDataStore
                        .notificationPreferences.first()

                val alertType = AlertType.fromWire(
                    data["alert_type"] ?: "GENERAL"
                )

                val source = AlertSource.fromWire(
                    data["source"] ?: "hardware"
                )

                val timestamp = data["timestamp"]?.toLongOrNull()
                    ?: System.currentTimeMillis()

                val alert = EmergencyAlert(
                    alertId = data["alert_id"]
                        ?: "FCM-${System.currentTimeMillis()}",
                    deviceId = data["device_id"] ?: "CLOUD-GATEWAY",
                    gatewayId = data["gateway_id"] ?: "CLOUD",
                    alertType = alertType,
                    message = body,
                    timestampEpochMs = timestamp,
                    latitude = data["latitude"]?.toDoubleOrNull(),
                    longitude = data["longitude"]?.toDoubleOrNull(),
                    source = source,
                    status = AlertDeliveryStatus.RECEIVED,
                    isDemo = source == AlertSource.DEMO,
                    regionName = data["region_name"] ?: "Unknown Region"
                )

                container.alertRepository.insertIfUnique(alert)

                container.notificationManager.notifyEmergencyAlert(
                    alert,
                    preferences
                )

                Log.d(
                    "SAHAAY_FCM",
                    "Alert notification processed: ${alert.alertId}"
                )

            } catch (e: Exception) {
                Log.e(
                    "SAHAAY_FCM",
                    "Failed to process notification",
                    e
                )
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
