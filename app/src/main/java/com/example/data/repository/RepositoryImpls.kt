package com.example.data.repository

import com.example.data.dao.AlertDao
import com.example.data.dao.EmergencyContactDao
import com.example.data.dao.OfflineMapRegionDao
import com.example.data.dao.SmsDispatchLogDao
import com.example.data.dao.SyncQueueDao
import com.example.data.local.AlertEntity
import com.example.data.local.EmergencyContactEntity
import com.example.data.local.OfflineMapRegionEntity
import com.example.data.local.SmsDispatchLogEntity
import com.example.data.local.SyncQueueEntity
import com.example.data.preferences.UserPreferencesDataStore
import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.BackendSessionConfig
import com.example.domain.model.EmergencyAlert
import com.example.domain.model.EmergencyContact
import com.example.domain.model.GatewayConfiguration
import com.example.domain.model.NotificationPreferences
import com.example.domain.model.OfflineMapRegion
import com.example.domain.model.OfflineMapStatus
import com.example.domain.model.SmsDeliveryState
import com.example.domain.model.SmsDispatchRecord
import com.example.domain.model.SyncQueueItem
import com.example.domain.model.SyncRecordState
import com.example.domain.model.UserProfile
import com.example.domain.repository.AlertRepository
import com.example.domain.repository.MapRepository
import com.example.domain.repository.ProfileRepository
import com.example.domain.repository.SmsRepository
import com.example.domain.repository.SyncRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AlertRepositoryImpl(
    private val alertDao: AlertDao
) : AlertRepository {
    override fun observeAllAlerts(): Flow<List<EmergencyAlert>> =
        alertDao.observeAllAlerts().map { list -> list.map { it.toDomain() } }

    override fun observeAlertById(alertId: String): Flow<EmergencyAlert?> =
        alertDao.observeAlertById(alertId).map { it?.toDomain() }

    override suspend fun existsById(alertId: String): Boolean = alertDao.existsById(alertId)

    override suspend fun insertIfUnique(alert: EmergencyAlert): Boolean {
        val rowId = alertDao.insertAlertIgnoreDuplicate(AlertEntity.fromDomain(alert))
        return rowId != -1L
    }

    override suspend fun updateAlertStatus(alertId: String, status: AlertDeliveryStatus) {
        alertDao.updateStatus(alertId, status.name)
    }

    override suspend fun deleteDemoAlertsByIds(alertIds: List<String>) {
        if (alertIds.isNotEmpty()) {
            alertDao.deleteDemoAlertsByIds(alertIds)
        }
    }

    override suspend fun resetAllDemoAlerts() {
        alertDao.deleteAllDemoAlerts()
    }

    override suspend fun clearAllHardwareAlerts() {
        alertDao.deleteAllHardwareAlerts()
    }

    override suspend fun getAllAlertsSnapshot(): List<EmergencyAlert> =
        alertDao.getAllAlertsSnapshot().map { it.toDomain() }
}

class ProfileRepositoryImpl(
    private val dataStore: UserPreferencesDataStore,
    private val contactDao: EmergencyContactDao
) : ProfileRepository {
    override val userProfile: Flow<UserProfile> = dataStore.userProfile
    override val notificationPreferences: Flow<NotificationPreferences> = dataStore.notificationPreferences
    override val gatewayConfiguration: Flow<GatewayConfiguration> = dataStore.gatewayConfiguration
    override val backendSessionConfig: Flow<BackendSessionConfig> = dataStore.backendSessionConfig

    override fun observeEmergencyContacts(): Flow<List<EmergencyContact>> =
        contactDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun saveProfile(profile: UserProfile) {
        dataStore.saveProfile(profile)
    }

    override suspend fun saveAppLanguage(language: String) {
        dataStore.saveAppLanguage(language)
    }

    override suspend fun markOnboardingCompleted() {
        dataStore.markOnboardingCompleted()
    }

    override suspend fun resetLocalProfile() {
        dataStore.resetLocalProfile()
    }

    override suspend fun saveNotificationPreferences(prefs: NotificationPreferences) {
        dataStore.saveNotificationPreferences(prefs)
    }

    override suspend fun saveGatewayConfiguration(config: GatewayConfiguration) {
        dataStore.saveGatewayConfiguration(config)
    }

    override suspend fun saveBackendSessionConfig(config: BackendSessionConfig) {
        dataStore.saveBackendSessionConfig(config)
    }

    override suspend fun clearBackendAuth() {
        dataStore.clearBackendAuth()
    }

    override suspend fun addEmergencyContact(contact: EmergencyContact) {
        contactDao.insert(EmergencyContactEntity.fromDomain(contact))
    }

    override suspend fun deleteEmergencyContact(contactId: Long) {
        contactDao.deleteById(contactId)
    }
}

class MapRepositoryImpl(
    private val regionDao: OfflineMapRegionDao
) : MapRepository {
    override fun observeMapRegions(): Flow<List<OfflineMapRegion>> =
        regionDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun ensureSeeded() {
        if (regionDao.count() > 0) return
        val now = System.currentTimeMillis()
        val seeds = listOf(
            seedRegion("uttarakhand_chamoli", "Chamoli & Joshimath NH-7", "Uttarakhand", 30.4021, 79.3210, 1875, 14.2f, OfflineMapStatus.BUNDLED, now),
            seedRegion("himachal_kinnaur", "Kinnaur & Reckong Peo NH-5", "Himachal Pradesh", 31.5407, 78.2742, 2290, 18.6f, OfflineMapStatus.BUNDLED, now),
            seedRegion("ladakh_leh", "Leh & Khardung High Pass", "Ladakh", 34.1526, 77.5771, 3500, 22.4f, OfflineMapStatus.BUNDLED, now),
            seedRegion("jk_anantnag", "Anantnag & Zojila Approach", "Jammu & Kashmir", 34.2735, 75.4697, 3528, 19.8f, OfflineMapStatus.AVAILABLE, null),
            seedRegion("sikkim_mangan", "Mangan & North Teesta Basin", "Sikkim", 27.5094, 88.5327, 1200, 11.5f, OfflineMapStatus.BUNDLED, now),
            seedRegion("arunachal_tawang", "Tawang & Sela Ridge Sector", "Arunachal Pradesh", 27.5861, 91.8647, 3048, 16.9f, OfflineMapStatus.AVAILABLE, null)
        )
        regionDao.insertAll(seeds)
    }

    private fun seedRegion(
        id: String,
        name: String,
        state: String,
        lat: Double,
        lon: Double,
        elevation: Int,
        sizeMb: Float,
        status: OfflineMapStatus,
        verifiedAt: Long?
    ): OfflineMapRegionEntity = OfflineMapRegionEntity(
        regionId = id,
        name = name,
        stateName = state,
        centerLat = lat,
        centerLon = lon,
        minLat = lat - 0.45,
        maxLat = lat + 0.45,
        minLon = lon - 0.55,
        maxLon = lon + 0.55,
        minZoom = 6.0,
        maxZoom = 11.0,
        elevationMeters = elevation,
        estimatedSizeMb = sizeMb,
        status = status.name,
        downloadProgress = if (status == OfflineMapStatus.BUNDLED) 100 else 0,
        downloadedBytes = 0L,
        completedTileCount = 0L,
        requiredTileCount = 0L,
        mapLibreRegionId = null,
        errorMessage = null,
        isCustomSelection = false,
        lastVerifiedEpochMs = verifiedAt
    )

    override suspend fun toggleRegionOfflineCache(regionId: String) {
        val existing = regionDao.getById(regionId) ?: return
        if (existing.status == OfflineMapStatus.BUNDLED.name) return
        val next = if (existing.status == OfflineMapStatus.CACHED.name) {
            OfflineMapStatus.AVAILABLE
        } else {
            OfflineMapStatus.CACHED
        }
        val ts = if (next == OfflineMapStatus.CACHED) System.currentTimeMillis() else null
        regionDao.updateDownloadProgress(
            regionId = regionId,
            status = next.name,
            progress = if (next == OfflineMapStatus.CACHED) 100 else 0,
            downloadedBytes = existing.downloadedBytes,
            completedTiles = existing.completedTileCount,
            requiredTiles = existing.requiredTileCount,
            mapLibreRegionId = existing.mapLibreRegionId,
            errorMessage = null,
            verifiedAt = ts
        )
    }

    override suspend fun upsertCustomRegion(region: OfflineMapRegion) {
        regionDao.upsert(OfflineMapRegionEntity.fromDomain(region))
    }

    override suspend fun updateRegionDownloadProgress(
        regionId: String,
        status: OfflineMapStatus,
        progress: Int,
        downloadedBytes: Long,
        completedTiles: Long,
        requiredTiles: Long,
        mapLibreRegionId: Long?,
        errorMessage: String?
    ) {
        val verifiedAt = if (status == OfflineMapStatus.CACHED) System.currentTimeMillis() else null
        regionDao.updateDownloadProgress(
            regionId = regionId,
            status = status.name,
            progress = progress.coerceIn(0, 100),
            downloadedBytes = downloadedBytes,
            completedTiles = completedTiles,
            requiredTiles = requiredTiles,
            mapLibreRegionId = mapLibreRegionId,
            errorMessage = errorMessage,
            verifiedAt = verifiedAt
        )
    }

    override suspend fun deleteCustomOrCachedRegion(regionId: String) {
        val existing = regionDao.getById(regionId) ?: return
        if (existing.isCustomSelection) {
            regionDao.deleteById(regionId)
        } else if (existing.status != OfflineMapStatus.BUNDLED.name) {
            regionDao.updateDownloadProgress(
                regionId = regionId,
                status = OfflineMapStatus.AVAILABLE.name,
                progress = 0,
                downloadedBytes = 0L,
                completedTiles = 0L,
                requiredTiles = 0L,
                mapLibreRegionId = null,
                errorMessage = null,
                verifiedAt = null
            )
        }
    }
}

class SmsRepositoryImpl(
    private val dao: SmsDispatchLogDao
) : SmsRepository {
    override fun observeDispatchLogs(): Flow<List<SmsDispatchRecord>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun logDispatch(record: SmsDispatchRecord): Long =
        dao.insert(SmsDispatchLogEntity.fromDomain(record))

    override suspend fun updateDispatchState(
        id: Long,
        state: SmsDeliveryState,
        reason: String?
    ) {
        dao.updateState(id, state.name, reason)
    }

    override suspend fun getPendingLogs(): List<SmsDispatchRecord> =
        dao.getPendingLogs().map { it.toDomain() }
}

class SyncRepositoryImpl(
    private val dao: SyncQueueDao
) : SyncRepository {
    override fun observeSyncQueue(): Flow<List<SyncQueueItem>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observePendingCount(): Flow<Int> = dao.observePendingCount()

    override suspend fun enqueueSync(
        entityType: String,
        entityId: String,
        operation: String,
        payloadJson: String
    ) {
        val now = System.currentTimeMillis()
        dao.insert(
            SyncQueueEntity(
                entityType = entityType,
                entityId = entityId,
                operation = operation,
                payloadJson = payloadJson,
                state = SyncRecordState.PENDING.name,
                attemptCount = 0,
                lastError = null,
                createdAtEpochMs = now,
                updatedAtEpochMs = now
            )
        )
    }

    override suspend fun getPendingItems(): List<SyncQueueItem> =
        dao.getPendingItems().map { it.toDomain() }

    override suspend fun markItemState(id: Long, state: SyncRecordState, error: String?) {
        dao.updateItemState(id, state.name, error, System.currentTimeMillis())
    }

    override suspend fun clearSyncedItems() {
        dao.deleteSynced()
    }
}

class SensorRepositoryImpl(
    private val dao: com.example.data.dao.SensorReadingDao
) : com.example.domain.repository.SensorRepository {
    override fun observeRecentReadings(limit: Int): Flow<List<com.example.domain.model.SensorReading>> =
        dao.observeRecent(limit).map { list -> list.map { it.toDomain() } }

    override suspend fun existsById(readingId: String): Boolean = dao.existsById(readingId)

    override suspend fun insertIfUnique(reading: com.example.domain.model.SensorReading): Boolean {
        val rowId = dao.insertIgnoreDuplicate(com.example.data.local.SensorReadingEntity.fromDomain(reading))
        return rowId != -1L
    }
}

