package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.AlertSource
import com.example.domain.model.AlertType
import com.example.domain.model.EmergencyAlert
import com.example.domain.model.EmergencyContact
import com.example.domain.model.OfflineMapRegion
import com.example.domain.model.OfflineMapStatus
import com.example.domain.model.SmsDeliveryState
import com.example.domain.model.SmsDispatchRecord
import com.example.domain.model.SyncQueueItem
import com.example.domain.model.SyncRecordState

@Entity(
    tableName = "alerts",
    indices = [
        Index(value = ["deviceId"]),
        Index(value = ["isDemo"]),
        Index(value = ["timestampEpochMs"])
    ]
)
data class AlertEntity(
    @PrimaryKey val alertId: String,
    val deviceId: String,
    val gatewayId: String,
    val alertType: String,
    val message: String,
    val timestampEpochMs: Long,
    val latitude: Double?,
    val longitude: Double?,
    val source: String,
    val status: String,
    val isDemo: Boolean,
    val regionName: String,
    val rssiDbm: Int?,
    val snrDb: Double?,
    val isDelayedPacket: Boolean
) {
    fun toDomain(): EmergencyAlert = EmergencyAlert(
        alertId = alertId,
        deviceId = deviceId,
        gatewayId = gatewayId,
        alertType = AlertType.valueOf(alertType),
        message = message,
        timestampEpochMs = timestampEpochMs,
        latitude = latitude,
        longitude = longitude,
        source = AlertSource.valueOf(source),
        status = AlertDeliveryStatus.valueOf(status),
        isDemo = isDemo,
        regionName = regionName,
        rssiDbm = rssiDbm,
        snrDb = snrDb,
        isDelayedPacket = isDelayedPacket
    )

    companion object {
        fun fromDomain(alert: EmergencyAlert): AlertEntity = AlertEntity(
            alertId = alert.alertId,
            deviceId = alert.deviceId,
            gatewayId = alert.gatewayId,
            alertType = alert.alertType.name,
            message = alert.message,
            timestampEpochMs = alert.timestampEpochMs,
            latitude = alert.latitude,
            longitude = alert.longitude,
            source = alert.source.name,
            status = alert.status.name,
            isDemo = alert.isDemo,
            regionName = alert.regionName,
            rssiDbm = alert.rssiDbm,
            snrDb = alert.snrDb,
            isDelayedPacket = alert.isDelayedPacket
        )
    }
}

@Entity(tableName = "emergency_contacts")
data class EmergencyContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phoneNumber: String,
    val relation: String,
    val isPrimary: Boolean
) {
    fun toDomain(): EmergencyContact = EmergencyContact(
        id = id,
        name = name,
        phoneNumber = phoneNumber,
        relation = relation,
        isPrimary = isPrimary
    )

    companion object {
        fun fromDomain(contact: EmergencyContact): EmergencyContactEntity = EmergencyContactEntity(
            id = contact.id,
            name = contact.name,
            phoneNumber = contact.phoneNumber,
            relation = contact.relation,
            isPrimary = contact.isPrimary
        )
    }
}

@Entity(tableName = "offline_map_regions")
data class OfflineMapRegionEntity(
    @PrimaryKey val regionId: String,
    val name: String,
    val stateName: String,
    val centerLat: Double,
    val centerLon: Double,
    val minLat: Double,
    val maxLat: Double,
    val minLon: Double,
    val maxLon: Double,
    val minZoom: Double,
    val maxZoom: Double,
    val elevationMeters: Int,
    val estimatedSizeMb: Float,
    val status: String,
    val downloadProgress: Int,
    val downloadedBytes: Long,
    val completedTileCount: Long,
    val requiredTileCount: Long,
    val mapLibreRegionId: Long?,
    val errorMessage: String?,
    val isCustomSelection: Boolean,
    val lastVerifiedEpochMs: Long?
) {
    fun toDomain(): OfflineMapRegion = OfflineMapRegion(
        regionId = regionId,
        name = name,
        stateName = stateName,
        centerLat = centerLat,
        centerLon = centerLon,
        minLat = minLat,
        maxLat = maxLat,
        minLon = minLon,
        maxLon = maxLon,
        minZoom = minZoom,
        maxZoom = maxZoom,
        elevationMeters = elevationMeters,
        estimatedSizeMb = estimatedSizeMb,
        status = runCatching { OfflineMapStatus.valueOf(status) }.getOrDefault(OfflineMapStatus.AVAILABLE),
        downloadProgress = downloadProgress,
        downloadedBytes = downloadedBytes,
        completedTileCount = completedTileCount,
        requiredTileCount = requiredTileCount,
        mapLibreRegionId = mapLibreRegionId,
        errorMessage = errorMessage,
        isCustomSelection = isCustomSelection,
        lastVerifiedEpochMs = lastVerifiedEpochMs
    )

    companion object {
        fun fromDomain(r: OfflineMapRegion): OfflineMapRegionEntity = OfflineMapRegionEntity(
            regionId = r.regionId,
            name = r.name,
            stateName = r.stateName,
            centerLat = r.centerLat,
            centerLon = r.centerLon,
            minLat = r.minLat,
            maxLat = r.maxLat,
            minLon = r.minLon,
            maxLon = r.maxLon,
            minZoom = r.minZoom,
            maxZoom = r.maxZoom,
            elevationMeters = r.elevationMeters,
            estimatedSizeMb = r.estimatedSizeMb,
            status = r.status.name,
            downloadProgress = r.downloadProgress,
            downloadedBytes = r.downloadedBytes,
            completedTileCount = r.completedTileCount,
            requiredTileCount = r.requiredTileCount,
            mapLibreRegionId = r.mapLibreRegionId,
            errorMessage = r.errorMessage,
            isCustomSelection = r.isCustomSelection,
            lastVerifiedEpochMs = r.lastVerifiedEpochMs
        )
    }
}

@Entity(tableName = "sms_dispatch_logs")
data class SmsDispatchLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val alertId: String,
    val recipientName: String,
    val recipientPhone: String,
    val messageBody: String,
    val state: String,
    val timestampEpochMs: Long,
    val failureReason: String?
) {
    fun toDomain(): SmsDispatchRecord = SmsDispatchRecord(
        id = id,
        alertId = alertId,
        recipientName = recipientName,
        recipientPhone = recipientPhone,
        messageBody = messageBody,
        state = SmsDeliveryState.valueOf(state),
        timestampEpochMs = timestampEpochMs,
        failureReason = failureReason
    )

    companion object {
        fun fromDomain(record: SmsDispatchRecord): SmsDispatchLogEntity = SmsDispatchLogEntity(
            id = record.id,
            alertId = record.alertId,
            recipientName = record.recipientName,
            recipientPhone = record.recipientPhone,
            messageBody = record.messageBody,
            state = record.state.name,
            timestampEpochMs = record.timestampEpochMs,
            failureReason = record.failureReason
        )
    }
}

@Entity(
    tableName = "sync_queue",
    indices = [Index(value = ["state"]), Index(value = ["entityId"])]
)
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String,
    val state: String,
    val attemptCount: Int,
    val lastError: String?,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
) {
    fun toDomain(): SyncQueueItem = SyncQueueItem(
        id = id,
        entityType = entityType,
        entityId = entityId,
        operation = operation,
        payloadJson = payloadJson,
        state = runCatching { SyncRecordState.valueOf(state) }.getOrDefault(SyncRecordState.PENDING),
        attemptCount = attemptCount,
        lastError = lastError,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs
    )
}

@Entity(
    tableName = "sensor_readings",
    indices = [
        Index(value = ["deviceId"]),
        Index(value = ["recordedAtEpochMs"])
    ]
)
data class SensorReadingEntity(
    @PrimaryKey val readingId: String,
    val deviceId: String,
    val hillHubId: String?,
    val gatewayId: String,
    val sensorKind: String,
    val waterLevelCm: Double?,
    val soilMoisturePct: Double?,
    val tiltDeg: Double?,
    val rainfallMm: Double?,
    val batteryPct: Int?,
    val rssiDbm: Int?,
    val snrDb: Double?,
    val hopChain: String,
    val thresholdBreached: Boolean,
    val isDemo: Boolean,
    val recordedAtEpochMs: Long
) {
    fun toDomain(): com.example.domain.model.SensorReading = com.example.domain.model.SensorReading(
        readingId = readingId,
        deviceId = deviceId,
        hillHubId = hillHubId,
        gatewayId = gatewayId,
        sensorKind = com.example.domain.model.SensorKind.fromWire(sensorKind),
        waterLevelCm = waterLevelCm,
        soilMoisturePct = soilMoisturePct,
        tiltDeg = tiltDeg,
        rainfallMm = rainfallMm,
        batteryPct = batteryPct,
        rssiDbm = rssiDbm,
        snrDb = snrDb,
        hopChain = hopChain,
        thresholdBreached = thresholdBreached,
        isDemo = isDemo,
        recordedAtEpochMs = recordedAtEpochMs
    )

    companion object {
        fun fromDomain(r: com.example.domain.model.SensorReading): SensorReadingEntity = SensorReadingEntity(
            readingId = r.readingId,
            deviceId = r.deviceId,
            hillHubId = r.hillHubId,
            gatewayId = r.gatewayId,
            sensorKind = r.sensorKind.wireName,
            waterLevelCm = r.waterLevelCm,
            soilMoisturePct = r.soilMoisturePct,
            tiltDeg = r.tiltDeg,
            rainfallMm = r.rainfallMm,
            batteryPct = r.batteryPct,
            rssiDbm = r.rssiDbm,
            snrDb = r.snrDb,
            hopChain = r.hopChain,
            thresholdBreached = r.thresholdBreached,
            isDemo = r.isDemo,
            recordedAtEpochMs = r.recordedAtEpochMs
        )
    }
}

