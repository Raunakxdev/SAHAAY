package com.example.workers

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.SahaayApplication
import com.example.data.remote.BackendAlertDto
import com.example.data.remote.SyncBatchRequest
import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.AlertSource
import com.example.domain.model.AlertType
import com.example.domain.model.EmergencyAlert
import com.example.domain.model.GatewayAlertPayload
import com.example.domain.model.SmsDeliveryState
import com.example.domain.model.SyncRecordState
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Offline-safe periodic worker that verifies local Room map seed integrity,
 * refreshes hardware telemetry, and updates pending SMS dispatch logs when cellular
 * connectivity returns.
 */
class GatewayHealthWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SahaayApplication ?: return Result.success()
        val container = app.container
        return runCatching {
            container.mapRepository.ensureSeeded()
            container.connectivityMonitor.refresh()
            val snapshot = container.connectivityMonitor.readCurrentSnapshot()
            if (snapshot.cellularSimReady && !snapshot.isAirplaneMode) {
                val pending = container.smsRepository.getPendingLogs()
                for (log in pending) {
                    if (log.state == SmsDeliveryState.BLOCKED_AIRPLANE_MODE ||
                        log.state == SmsDeliveryState.FAILED_NO_CELLULAR
                    ) {
                        container.smsRepository.updateDispatchState(
                            id = log.id,
                            state = SmsDeliveryState.PENDING,
                            reason = "Cellular signal restored — ready for retry"
                        )
                    }
                }
            }
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "sahaay_offline_health_monitor"

        fun schedule(context: Context) {
            runCatching {
                val request = PeriodicWorkRequestBuilder<GatewayHealthWorker>(15, TimeUnit.MINUTES)
                    .build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}

/**
 * Optional Connectivity Layer Worker:
 * Runs only when network connectivity is available AND the user has configured
 * a SAHAAY backend server URL + JWT token. Performs idempotent batch synchronization
 * without ever deleting local emergency records.
 */
class BackendSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    override suspend fun doWork(): Result {
        val app = applicationContext as? SahaayApplication ?: return Result.success()
        val container = app.container
        val session = container.profileRepository.backendSessionConfig.first()
        if (!session.isAuthenticated || !session.autoSyncEnabled) {
            return Result.success()
        }

        val api = container.backendClient.createService(session.serverBaseUrl)
            .getOrElse { return Result.success() }
        val bearer = "Bearer ${session.authToken}"

        val pending = container.syncRepository.getPendingItems()
        val alertDtos = mutableListOf<BackendAlertDto>()
        val itemIdsByAlertId = mutableMapOf<String, Long>()
        val sensorDtos = mutableListOf<com.example.data.remote.BackendSensorReadingDto>()
        val itemIdsByReadingId = mutableMapOf<String, Long>()
        val statusUpdates = mutableListOf<Triple<Long, String, String>>()

        for (item in pending) {
            if (item.entityType == "ALERT" && item.operation == "STATUS_UPDATE") {
                statusUpdates += Triple(item.id, item.entityId, item.payloadJson.trim())
            } else if (item.entityType == "ALERT") {
                val payload = runCatching {
                    json.decodeFromString(GatewayAlertPayload.serializer(), item.payloadJson)
                }.getOrNull()
                if (payload != null && payload.source != "demo") {
                    val alertId = payload.alertId ?: continue
                    alertDtos += BackendAlertDto(
                        alertId = alertId,
                        deviceId = payload.deviceId ?: "SAHAAY-DEVICE",
                        gatewayId = payload.gatewayId ?: "GATEWAY-001",
                        alertType = payload.alertType ?: "GENERAL",
                        message = payload.message ?: "",
                        latitude = payload.latitude,
                        longitude = payload.longitude,
                        timestamp = payload.timestamp ?: Instant.now().toString(),
                        source = "hardware",
                        status = payload.status ?: "RECEIVED",
                        regionName = payload.regionName
                    )
                    itemIdsByAlertId[alertId] = item.id
                }
            } else if (item.entityType == "SENSOR_READING") {
                val payload = runCatching {
                    json.decodeFromString(com.example.domain.model.SensorReadingWirePayload.serializer(), item.payloadJson)
                }.getOrNull()
                val readingId = payload?.readingId
                if (payload != null && !readingId.isNullOrBlank() && payload.source != "demo") {
                    sensorDtos += com.example.data.remote.BackendSensorReadingDto(
                        readingId = readingId,
                        deviceId = payload.deviceId ?: "FLOOD-NODE-01",
                        hillHubId = payload.hillHubId,
                        gatewayId = payload.gatewayId ?: "GATEWAY-001",
                        sensorKind = payload.sensorKind ?: "FLOOD_NODE",
                        waterLevelCm = payload.waterLevelCm,
                        soilMoisturePct = payload.soilMoisturePct,
                        tiltDeg = payload.tiltDeg,
                        rainfallMm = payload.rainfallMm,
                        batteryPct = payload.batteryPct,
                        rssiDbm = payload.rssiDbm,
                        snrDb = payload.snrDb,
                        hopChain = payload.hopChain,
                        thresholdBreached = payload.thresholdBreached == true,
                        recordedAt = payload.recordedAt ?: payload.timestamp ?: Instant.now().toString()
                    )
                    itemIdsByReadingId[readingId] = item.id
                }
            }
        }

        return runCatching {
            statusUpdates.forEach { (queueId, alertId, nextStatus) ->
                val patchRes = api.updateAlertStatus(
                    bearer,
                    alertId,
                    com.example.data.remote.AlertStatusPatchRequest(nextStatus)
                )
                if (patchRes.isSuccessful) {
                    container.syncRepository.markItemState(queueId, SyncRecordState.SYNCED, null)
                }
            }

            val response = api.syncBatch(bearer, SyncBatchRequest(alerts = alertDtos, sensorReadings = sensorDtos))
            if (response.isSuccessful) {
                val body = response.body()
                val syncedSet = ((body?.acceptedIds ?: emptyList()) + (body?.duplicateIds ?: emptyList())).toSet()
                itemIdsByAlertId.forEach { (alertId, queueId) ->
                    if (alertId in syncedSet || alertDtos.any { it.alertId == alertId }) {
                        container.syncRepository.markItemState(queueId, SyncRecordState.SYNCED, null)
                    }
                }
                val syncedReadings = ((body?.acceptedReadingIds ?: emptyList()) + (body?.duplicateReadingIds ?: emptyList())).toSet()
                itemIdsByReadingId.forEach { (readingId, queueId) ->
                    if (readingId in syncedReadings || sensorDtos.any { it.readingId == readingId }) {
                        container.syncRepository.markItemState(queueId, SyncRecordState.SYNCED, null)
                    }
                }
                // Merge remote alerts into local Room DB safely (idempotent duplicate protection)
                body?.remoteAlerts?.forEach { remote ->
                    val parsedMs = runCatching { Instant.parse(remote.timestamp).toEpochMilli() }
                        .getOrDefault(System.currentTimeMillis())
                    container.alertRepository.insertIfUnique(
                        EmergencyAlert(
                            alertId = remote.alertId,
                            deviceId = remote.deviceId,
                            gatewayId = remote.gatewayId,
                            alertType = AlertType.fromWire(remote.alertType),
                            message = remote.message,
                            timestampEpochMs = parsedMs,
                            latitude = remote.latitude,
                            longitude = remote.longitude,
                            source = AlertSource.HARDWARE,
                            status = AlertDeliveryStatus.fromWire(remote.status),
                            isDemo = false,
                            regionName = remote.regionName ?: "Remote Gateway Sector"
                        )
                    )
                }
                container.profileRepository.saveBackendSessionConfig(
                    session.copy(lastSyncEpochMs = System.currentTimeMillis())
                )
                Result.success()
            } else {
                pending.forEach {
                    container.syncRepository.markItemState(
                        it.id,
                        SyncRecordState.FAILED,
                        "HTTP ${response.code()}"
                    )
                }
                Result.retry()
            }
        }.getOrElse { err ->
            pending.forEach {
                container.syncRepository.markItemState(
                    it.id,
                    SyncRecordState.FAILED,
                    err.message ?: "Network unreachable"
                )
            }
            Result.retry()
        }
    }

    companion object {
        private const val SYNC_WORK_NAME = "sahaay_backend_sync_now"

        fun enqueueWhenConnected(context: Context) {
            runCatching {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val request = OneTimeWorkRequestBuilder<BackendSyncWorker>()
                    .setConstraints(constraints)
                    .build()
                WorkManager.getInstance(context).enqueueUniqueWork(
                    SYNC_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }
        }
    }
}
