package com.example.domain.usecase

import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.AlertSource
import com.example.domain.model.AlertType
import com.example.domain.model.EmergencyAlert
import com.example.domain.model.GatewayAlertPayload
import com.example.domain.model.PacketIngestionResult
import com.example.domain.repository.AlertRepository
import com.example.domain.repository.SyncRepository
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant

class ValidateAlertPayloadUseCase(
    private val nowProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parseJson(rawJson: String): Result<GatewayAlertPayload> {
        return runCatching {
            require(rawJson.isNotBlank()) { "Payload cannot be empty" }
            json.decodeFromString(GatewayAlertPayload.serializer(), rawJson)
        }
    }

    fun validate(payload: GatewayAlertPayload): Result<EmergencyAlert> {
        val alertId = payload.alertId?.trim().orEmpty()
        if (alertId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Missing alert_id"))
        }

        val deviceId = payload.deviceId?.trim().orEmpty()
        if (deviceId.isEmpty() || deviceId.length < 3) {
            return Result.failure(IllegalArgumentException("Invalid or missing device_id"))
        }

        val gatewayId = payload.gatewayId?.trim().orEmpty().ifEmpty { "GATEWAY-UNSPECIFIED" }

        val rawType = payload.alertType?.trim().orEmpty()
        if (rawType.isEmpty()) {
            return Result.failure(IllegalArgumentException("Missing alert_type"))
        }
        val alertType = AlertType.fromWire(rawType)

        val message = payload.message?.trim().orEmpty()
        if (message.isEmpty()) {
            return Result.failure(IllegalArgumentException("Missing emergency message"))
        }

        val lat = payload.latitude
        val lon = payload.longitude
        if ((lat != null && lon == null) || (lat == null && lon != null)) {
            return Result.failure(IllegalArgumentException("Incomplete GPS coordinate pair"))
        }
        if (lat != null && (lat < -90.0 || lat > 90.0)) {
            return Result.failure(IllegalArgumentException("Latitude out of bounds: $lat"))
        }
        if (lon != null && (lon < -180.0 || lon > 180.0)) {
            return Result.failure(IllegalArgumentException("Longitude out of bounds: $lon"))
        }

        val nowMs = nowProvider()
        val parsedTimestampMs = parseTimestampMs(payload.timestamp, nowMs)
        val isDelayed = (nowMs - parsedTimestampMs) > DELAYED_THRESHOLD_MS

        val source = AlertSource.fromWire(payload.source ?: "hardware")
        val isDemo = source == AlertSource.DEMO
        val rawStatus = payload.status?.let { AlertDeliveryStatus.fromWire(it) }
            ?: if (isDelayed) AlertDeliveryStatus.DELAYED else AlertDeliveryStatus.RECEIVED

        val region = payload.regionName?.trim().orEmpty().ifEmpty {
            inferHimalayanRegion(lat, lon)
        }

        return Result.success(
            EmergencyAlert(
                alertId = alertId,
                deviceId = deviceId,
                gatewayId = gatewayId,
                alertType = alertType,
                message = message,
                timestampEpochMs = parsedTimestampMs,
                latitude = lat,
                longitude = lon,
                source = source,
                status = rawStatus,
                isDemo = isDemo,
                regionName = region,
                rssiDbm = payload.rssiDbm,
                snrDb = payload.snr,
                isDelayedPacket = isDelayed
            )
        )
    }

    private fun parseTimestampMs(raw: String?, fallbackNowMs: Long): Long {
        if (raw.isNullOrBlank()) return fallbackNowMs
        raw.toLongOrNull()?.let { numeric ->
            return if (numeric < 10_000_000_000L) numeric * 1000L else numeric
        }
        return runCatching { Instant.parse(raw).toEpochMilli() }.getOrElse { fallbackNowMs }
    }

    private fun inferHimalayanRegion(lat: Double?, lon: Double?): String {
        if (lat == null || lon == null) return "Himalayan Mesh Sector (No GPS)"
        return when {
            lon >= 91.0 -> "Arunachal Pradesh Sector"
            lon >= 87.5 -> "Sikkim Sector"
            lat >= 32.8 -> "Ladakh / J&K Sector"
            lon < 79.0 -> "Himachal Pradesh Sector"
            else -> "Uttarakhand Sector"
        }
    }

    companion object {
        private const val DELAYED_THRESHOLD_MS = 5 * 60 * 1000L
    }
}

class ProcessIncomingAlertUseCase(
    private val alertRepository: AlertRepository,
    private val validator: ValidateAlertPayloadUseCase,
    private val syncRepository: SyncRepository? = null
) {
    private val json = Json { encodeDefaults = true }

    suspend fun processPayload(payload: GatewayAlertPayload): PacketIngestionResult {
        val validated = validator.validate(payload).getOrElse { error ->
            return PacketIngestionResult.Rejected(error.message ?: "Invalid packet")
        }
        val inserted = alertRepository.insertIfUnique(validated)
        return if (inserted) {
            // Queue only real hardware records for backend sync; Demo records stay strictly local
            if (!validated.isDemo && syncRepository != null) {
                val serialized = json.encodeToString(
                    GatewayAlertPayload(
                        alertId = validated.alertId,
                        deviceId = validated.deviceId,
                        gatewayId = validated.gatewayId,
                        alertType = validated.alertType.shortCode,
                        message = validated.message,
                        latitude = validated.latitude,
                        longitude = validated.longitude,
                        timestamp = Instant.ofEpochMilli(validated.timestampEpochMs).toString(),
                        source = "hardware",
                        status = validated.status.name,
                        regionName = validated.regionName
                    )
                )
                syncRepository.enqueueSync(
                    entityType = "ALERT",
                    entityId = validated.alertId,
                    operation = "UPSERT",
                    payloadJson = serialized
                )
            }
            PacketIngestionResult.Accepted(validated)
        } else {
            PacketIngestionResult.DuplicateIgnored(validated.alertId)
        }
    }

    suspend fun processRawJson(rawJson: String): PacketIngestionResult {
        val payload = validator.parseJson(rawJson).getOrElse { error ->
            return PacketIngestionResult.Rejected("Malformed JSON payload: ${error.message}")
        }
        return processPayload(payload)
    }
}
