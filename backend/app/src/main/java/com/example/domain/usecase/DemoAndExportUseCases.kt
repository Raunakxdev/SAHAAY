package com.example.domain.usecase

import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.AlertSource
import com.example.domain.model.AlertType
import com.example.domain.model.EmergencyAlert
import com.example.domain.model.GatewayAlertPayload
import com.example.domain.repository.AlertRepository
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

data class CustomDemoAlertRequest(
    val alertType: AlertType,
    val customMessage: String,
    val latitude: Double?,
    val longitude: Double?,
    val omitGps: Boolean = false,
    val timestampEpochMs: Long = System.currentTimeMillis(),
    val deviceId: String = "",
    val regionName: String = ""
)

class GenerateDemoAlertUseCase(
    private val alertRepository: AlertRepository
) {
    private val sequence = AtomicInteger(1)

    private data class DemoPreset(
        val deviceId: String,
        val gatewayId: String,
        val regionName: String,
        val lat: Double?,
        val lon: Double?,
        val sosMessage: String,
        val landslideMessage: String,
        val medicalMessage: String
    )

    private val presets = listOf(
        DemoPreset(
            deviceId = "SAHAAY-DEMO-001",
            gatewayId = "GATEWAY-DEMO-01",
            regionName = "Chamoli, Uttarakhand (DEMO)",
            lat = 30.4021,
            lon = 79.3210,
            sosMessage = "[DEMO] Distress beacon triggered near Chamoli ridge trail.",
            landslideMessage = "[DEMO] Slope displacement & rockfall warning along NH-7 corridor.",
            medicalMessage = "[DEMO] High-altitude medical assistance requested at forward post."
        ),
        DemoPreset(
            deviceId = "SAHAAY-DEMO-002",
            gatewayId = "GATEWAY-DEMO-01",
            regionName = "Joshimath, Uttarakhand (DEMO)",
            lat = 30.5506,
            lon = 79.5660,
            sosMessage = "[DEMO] Emergency shelter SOS beacon from Joshimath valley.",
            landslideMessage = "[DEMO] Heavy rainfall slope instability alert above Marwari bridge.",
            medicalMessage = "[DEMO] Trauma evacuation support requested near Joshimath."
        ),
        DemoPreset(
            deviceId = "SAHAAY-DEMO-003",
            gatewayId = "GATEWAY-DEMO-02",
            regionName = "Kinnaur, Himachal Pradesh (DEMO)",
            lat = 31.5407,
            lon = 78.2742,
            sosMessage = "[DEMO] Stranded traveller SOS on Reckong Peo mountain link.",
            landslideMessage = "[DEMO] Mudslide hazard warning near Nigulsari NH-5.",
            medicalMessage = "[DEMO] Oxygen & cold-injury medical assistance required."
        ),
        DemoPreset(
            deviceId = "SAHAAY-DEMO-004",
            gatewayId = "GATEWAY-DEMO-03",
            regionName = "Leh Sector, Ladakh (DEMO)",
            lat = 34.1526,
            lon = 77.5771,
            sosMessage = "[DEMO] Convoy SOS beacon near Khardung approach.",
            landslideMessage = "[DEMO] Glacier meltwater debris alert on high pass road.",
            medicalMessage = "[DEMO] Acute mountain sickness assistance requested."
        ),
        DemoPreset(
            deviceId = "SAHAAY-DEMO-005",
            gatewayId = "GATEWAY-DEMO-04",
            regionName = "Mangan, Sikkim (DEMO)",
            lat = 27.5094,
            lon = 88.5327,
            sosMessage = "[DEMO] Village cut-off SOS beacon in North Sikkim.",
            landslideMessage = "[DEMO] Teesta valley landslide alert on hillside feeder road.",
            medicalMessage = "[DEMO] Urgent medical supply relay requested."
        )
    )

    suspend fun generate(
        type: AlertType,
        omitGps: Boolean = false
    ): EmergencyAlert {
        val idx = (sequence.getAndIncrement() - 1) % presets.size
        val preset = presets[idx]
        val message = when (type) {
            AlertType.SOS -> preset.sosMessage
            AlertType.LANDSLIDE -> preset.landslideMessage
            AlertType.FLOOD -> "[DEMO] Flood risk detected near ${preset.regionName}."
            AlertType.FIRE -> "[DEMO] Fire or smoke warning reported near ${preset.regionName}."
            AlertType.MEDICAL -> preset.medicalMessage
            AlertType.GENERAL -> "[DEMO] General emergency alert in ${preset.regionName}."
        }
        val alert = EmergencyAlert(
            alertId = "DEMO-${type.shortCode}-${UUID.randomUUID().toString().take(8).uppercase()}",
            deviceId = preset.deviceId,
            gatewayId = preset.gatewayId,
            alertType = type,
            message = message,
            timestampEpochMs = System.currentTimeMillis(),
            latitude = if (omitGps) null else preset.lat,
            longitude = if (omitGps) null else preset.lon,
            source = AlertSource.DEMO,
            status = AlertDeliveryStatus.RECEIVED,
            isDemo = true,
            regionName = if (omitGps) "Himalayan Demo Sector (GPS Unavailable)" else preset.regionName,
            rssiDbm = -84 - (idx * 3),
            snrDb = 7.5 - idx
        )
        alertRepository.insertIfUnique(alert)
        return alert
    }

    suspend fun generateCustom(request: CustomDemoAlertRequest): Result<EmergencyAlert> {
        val lat = if (request.omitGps) null else request.latitude
        val lon = if (request.omitGps) null else request.longitude

        if (!request.omitGps) {
            if (lat == null || lon == null) {
                return Result.failure(IllegalArgumentException("Provide both Latitude and Longitude or enable 'Omit GPS'."))
            }
            if (lat < -90.0 || lat > 90.0 || lon < -180.0 || lon > 180.0) {
                return Result.failure(IllegalArgumentException("Coordinates out of valid bounds (-90..90, -180..180)."))
            }
        }

        val cleanMessage = request.customMessage.trim()
        if (cleanMessage.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a custom alert message."))
        }
        val formattedMessage = if (cleanMessage.startsWith("[DEMO]", ignoreCase = true)) {
            cleanMessage
        } else {
            "[DEMO] $cleanMessage"
        }

        val cleanDeviceId = request.deviceId.trim().ifBlank { "SAHAAY-DEMO-CUSTOM" }
        val cleanRegion = request.regionName.trim().ifBlank {
            if (request.omitGps) {
                "Custom Demo Sector (GPS Unavailable)"
            } else {
                "Custom Himalayan Demo Sector (DEMO)"
            }
        }

        val alert = EmergencyAlert(
            alertId = "DEMO-${request.alertType.shortCode}-${UUID.randomUUID().toString().take(8).uppercase()}",
            deviceId = cleanDeviceId,
            gatewayId = "GATEWAY-DEMO-CUSTOM",
            alertType = request.alertType,
            message = formattedMessage,
            timestampEpochMs = request.timestampEpochMs,
            latitude = lat,
            longitude = lon,
            source = AlertSource.DEMO,
            status = AlertDeliveryStatus.RECEIVED,
            isDemo = true,
            regionName = if (cleanRegion.contains("DEMO", ignoreCase = true)) cleanRegion else "$cleanRegion (DEMO)",
            rssiDbm = -86,
            snrDb = 6.5
        )
        alertRepository.insertIfUnique(alert)
        return Result.success(alert)
    }
}

class ExportAlertsJsonUseCase(
    private val alertRepository: AlertRepository
) {
    private val json = Json { prettyPrint = true }

    suspend fun exportJson(): String {
        val alerts = alertRepository.getAllAlertsSnapshot()
        val exportPayload = alerts.map {
            GatewayAlertPayload(
                alertId = it.alertId,
                deviceId = it.deviceId,
                gatewayId = it.gatewayId,
                alertType = it.alertType.shortCode,
                message = it.message,
                latitude = it.latitude,
                longitude = it.longitude,
                timestamp = it.timestampEpochMs.toString(),
                source = if (it.isDemo) "demo" else "hardware",
                status = it.status.name,
                rssiDbm = it.rssiDbm,
                snr = it.snrDb,
                regionName = it.regionName
            )
        }
        return json.encodeToString(exportPayload)
    }
}
