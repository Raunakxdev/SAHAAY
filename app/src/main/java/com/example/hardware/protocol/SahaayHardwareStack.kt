package com.example.hardware.protocol

import com.example.domain.model.ConnectionStateLabel
import com.example.domain.model.SensorKind
import com.example.domain.model.SensorReading
import com.example.domain.model.SensorReadingWirePayload
import kotlinx.serialization.json.Json
import java.time.Instant

enum class HardwareNodeRole(val displayTitle: String, val protocolBadge: String) {
    FLOOD_NODE("Flood Node (ESP32)", "ESP-NOW 2.4 GHz"),
    HILL_HUB("Hill Hub Relay (ESP32 + SX1262)", "ESP-NOW -> LoRa 868 MHz"),
    GATEWAY("Base Gateway", "LoRa -> BLE / USB / LAN / MQTT"),
    SIM7600_BACKHAUL("SIM7600 Cellular / SMS Backhaul", "4G LTE + AT+CMGS SMS")
}

data class HardwareStageStatus(
    val role: HardwareNodeRole,
    val summary: String,
    val connectionState: ConnectionStateLabel
)

sealed class SensorPacketIngestionResult {
    data class Accepted(val reading: SensorReading) : SensorPacketIngestionResult()
    data class DuplicateIgnored(val readingId: String) : SensorPacketIngestionResult()
    data class Rejected(val reason: String) : SensorPacketIngestionResult()
}

object SahaayHardwareStack {
    const val PIPELINE_CHAIN = "Flood Node (ESP32) -> ESP-NOW -> Hill Hub -> LoRa -> Gateway -> SAHAAY App"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun describeArchitectureStages(gatewayState: ConnectionStateLabel): List<HardwareStageStatus> {
        val relayState = if (gatewayState == ConnectionStateLabel.CONNECTED) {
            ConnectionStateLabel.CONNECTED
        } else {
            ConnectionStateLabel.DISCONNECTED
        }
        return listOf(
            HardwareStageStatus(
                role = HardwareNodeRole.FLOOD_NODE,
                summary = "Ultrasonic river gauge, soil moisture & tilt sensors broadcast via ESP-NOW.",
                connectionState = relayState
            ),
            HardwareStageStatus(
                role = HardwareNodeRole.HILL_HUB,
                summary = "Solar hill relay bridges ESP-NOW frames onto long-range LoRa packets.",
                connectionState = relayState
            ),
            HardwareStageStatus(
                role = HardwareNodeRole.GATEWAY,
                summary = "Delivers validated alerts & sensor readings over BLE, USB-OTG, LAN, or MQTT.",
                connectionState = gatewayState
            ),
            HardwareStageStatus(
                role = HardwareNodeRole.SIM7600_BACKHAUL,
                summary = "Optional AT-command 4G/SMS uplink at gateway when cellular carrier is reachable.",
                connectionState = ConnectionStateLabel.NOT_CONFIGURED
            )
        )
    }

    fun parseSensorReadingJson(rawJson: String): Result<SensorReading> {
        val payload = runCatching {
            json.decodeFromString(SensorReadingWirePayload.serializer(), rawJson)
        }.getOrElse { err ->
            return Result.failure(IllegalArgumentException("Malformed sensor JSON: ${err.message ?: "parse error"}"))
        }

        val readingId = payload.readingId?.trim().orEmpty()
        val deviceId = payload.deviceId?.trim().orEmpty()
        val gatewayId = payload.gatewayId?.trim()?.ifBlank { "GATEWAY-UNSPECIFIED" } ?: "GATEWAY-UNSPECIFIED"

        if (readingId.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing reading_id"))
        }
        if (deviceId.length < 3) {
            return Result.failure(IllegalArgumentException("Invalid or missing device_id"))
        }
        if (payload.source?.trim()?.lowercase() == "demo") {
            return Result.failure(IllegalArgumentException("Demo payloads cannot be ingested as hardware sensor telemetry"))
        }
        if (payload.soilMoisturePct != null && (payload.soilMoisturePct < 0.0 || payload.soilMoisturePct > 100.0)) {
            return Result.failure(IllegalArgumentException("soil_moisture_pct out of bounds (0..100)"))
        }
        if (payload.batteryPct != null && (payload.batteryPct < 0 || payload.batteryPct > 100)) {
            return Result.failure(IllegalArgumentException("battery_pct out of bounds (0..100)"))
        }
        if (payload.waterLevelCm != null && payload.waterLevelCm < 0.0) {
            return Result.failure(IllegalArgumentException("water_level_cm cannot be negative"))
        }

        val recordedMs = runCatching {
            val rawTs = payload.recordedAt ?: payload.timestamp
            if (rawTs.isNullOrBlank()) System.currentTimeMillis() else Instant.parse(rawTs).toEpochMilli()
        }.getOrElse { System.currentTimeMillis() }

        val breached = payload.thresholdBreached == true ||
            (payload.waterLevelCm != null && payload.waterLevelCm >= 250.0) ||
            (payload.tiltDeg != null && kotlin.math.abs(payload.tiltDeg) >= 12.0)

        return Result.success(
            SensorReading(
                readingId = readingId,
                deviceId = deviceId,
                hillHubId = payload.hillHubId?.trim()?.ifBlank { null },
                gatewayId = gatewayId,
                sensorKind = SensorKind.fromWire(payload.sensorKind),
                waterLevelCm = payload.waterLevelCm,
                soilMoisturePct = payload.soilMoisturePct,
                tiltDeg = payload.tiltDeg,
                rainfallMm = payload.rainfallMm,
                batteryPct = payload.batteryPct,
                rssiDbm = payload.rssiDbm,
                snrDb = payload.snrDb,
                hopChain = payload.hopChain?.trim()?.ifBlank { null } ?: PIPELINE_CHAIN,
                thresholdBreached = breached,
                isDemo = false,
                recordedAtEpochMs = recordedMs
            )
        )
    }
}
