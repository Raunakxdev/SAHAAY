package com.example.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class SensorKind(val wireName: String, val displayLabel: String) {
    FLOOD_NODE("FLOOD_NODE", "Flood Sensor Node"),
    LANDSLIDE_NODE("LANDSLIDE_NODE", "Landslide Tilt Node"),
    WEATHER_NODE("WEATHER_NODE", "Mountain Weather Node"),
    MULTI_SENSOR("MULTI_SENSOR", "Multi-Sensor Node");

    companion object {
        fun fromWire(value: String?): SensorKind {
            val normalized = value?.trim()?.uppercase()
            return entries.firstOrNull { it.wireName == normalized } ?: FLOOD_NODE
        }
    }
}

data class SensorReading(
    val readingId: String,
    val deviceId: String,
    val hillHubId: String? = null,
    val gatewayId: String,
    val sensorKind: SensorKind,
    val waterLevelCm: Double? = null,
    val soilMoisturePct: Double? = null,
    val tiltDeg: Double? = null,
    val rainfallMm: Double? = null,
    val batteryPct: Int? = null,
    val rssiDbm: Int? = null,
    val snrDb: Double? = null,
    val hopChain: String = "Flood Node -> ESP-NOW -> Hill Hub -> LoRa -> Gateway",
    val thresholdBreached: Boolean = false,
    val isDemo: Boolean = false,
    val recordedAtEpochMs: Long
)

@Serializable
data class SensorReadingWirePayload(
    @SerialName("reading_id") val readingId: String? = null,
    @SerialName("device_id") val deviceId: String? = null,
    @SerialName("hill_hub_id") val hillHubId: String? = null,
    @SerialName("gateway_id") val gatewayId: String? = null,
    @SerialName("sensor_kind") val sensorKind: String? = null,
    @SerialName("water_level_cm") val waterLevelCm: Double? = null,
    @SerialName("soil_moisture_pct") val soilMoisturePct: Double? = null,
    @SerialName("tilt_deg") val tiltDeg: Double? = null,
    @SerialName("rainfall_mm") val rainfallMm: Double? = null,
    @SerialName("battery_pct") val batteryPct: Int? = null,
    @SerialName("rssi_dbm") val rssiDbm: Int? = null,
    @SerialName("snr_db") val snrDb: Double? = null,
    @SerialName("hop_chain") val hopChain: String? = null,
    @SerialName("threshold_breached") val thresholdBreached: Boolean? = null,
    val source: String? = "hardware",
    @SerialName("recorded_at") val recordedAt: String? = null,
    val timestamp: String? = null
)
