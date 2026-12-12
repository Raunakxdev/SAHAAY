package com.example.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class AlertType(val displayName: String, val shortCode: String) {
    SOS("SOS Emergency", "SOS"),
    LANDSLIDE("Landslide Warning", "LANDSLIDE"),
    FLOOD("Flood Warning", "FLOOD"),
    FIRE("Fire Warning", "FIRE"),
    MEDICAL("Medical Assistance", "MEDICAL"),
    GENERAL("General Emergency", "GENERAL");

    companion object {
        fun fromWire(value: String): AlertType {
            return when (value.trim().uppercase()) {
                "SOS", "SOS_EMERGENCY", "DISTRESS" -> SOS
                "LANDSLIDE", "LANDSLIDE_WARNING", "HAZARD" -> LANDSLIDE
                "FLOOD", "FLOOD_WARNING" -> FLOOD
                "FIRE", "FIRE_WARNING" -> FIRE
                "MEDICAL", "MEDICAL_ASSISTANCE", "MEDEVAC" -> MEDICAL
                else -> GENERAL
            }
        }
    }
}

enum class AlertSource(val label: String) {
    HARDWARE("HARDWARE"),
    DEMO("DEMO");

    companion object {
        fun fromWire(value: String): AlertSource {
            return when (value.trim().lowercase()) {
                "hardware", "lora", "gateway", "ble", "usb", "lan", "mqtt", "rest" -> HARDWARE
                else -> DEMO
            }
        }
    }
}

enum class AlertDeliveryStatus(val label: String) {
    RECEIVED("RECEIVED"),
    ACKNOWLEDGED("ACKNOWLEDGED"),
    RESOLVED("RESOLVED"),
    DELAYED("DELAYED"),
    PENDING_SYNC("PENDING SYNC");

    companion object {
        fun fromWire(value: String): AlertDeliveryStatus {
            return when (value.trim().uppercase()) {
                "ACKNOWLEDGED", "ACK" -> ACKNOWLEDGED
                "RESOLVED", "CLOSED" -> RESOLVED
                "DELAYED" -> DELAYED
                "PENDING_SYNC", "PENDING" -> PENDING_SYNC
                else -> RECEIVED
            }
        }
    }
}

@Serializable
data class GatewayAlertPayload(
    @SerialName("alert_id") val alertId: String? = null,
    @SerialName("device_id") val deviceId: String? = null,
    @SerialName("gateway_id") val gatewayId: String? = null,
    @SerialName("alert_type") val alertType: String? = null,
    val message: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timestamp: String? = null,
    val source: String? = null,
    val status: String? = null,
    @SerialName("rssi_dbm") val rssiDbm: Int? = null,
    val snr: Double? = null,
    @SerialName("region_name") val regionName: String? = null
)

data class EmergencyAlert(
    val alertId: String,
    val deviceId: String,
    val gatewayId: String,
    val alertType: AlertType,
    val message: String,
    val timestampEpochMs: Long,
    val latitude: Double?,
    val longitude: Double?,
    val source: AlertSource,
    val status: AlertDeliveryStatus,
    val isDemo: Boolean,
    val regionName: String,
    val rssiDbm: Int? = null,
    val snrDb: Double? = null,
    val isDelayedPacket: Boolean = false
) {
    val hasCoordinates: Boolean
        get() = latitude != null && longitude != null
}
