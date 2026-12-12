package com.example.domain.repository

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
import kotlinx.coroutines.flow.Flow

interface AlertRepository {
    fun observeAllAlerts(): Flow<List<EmergencyAlert>>
    fun observeAlertById(alertId: String): Flow<EmergencyAlert?>
    suspend fun existsById(alertId: String): Boolean
    suspend fun insertIfUnique(alert: EmergencyAlert): Boolean
    suspend fun updateAlertStatus(alertId: String, status: AlertDeliveryStatus)
    suspend fun deleteDemoAlertsByIds(alertIds: List<String>)
    suspend fun resetAllDemoAlerts()
    suspend fun clearAllHardwareAlerts()
    suspend fun getAllAlertsSnapshot(): List<EmergencyAlert>
}

interface ProfileRepository {
    val userProfile: Flow<UserProfile>
    val notificationPreferences: Flow<NotificationPreferences>
    val gatewayConfiguration: Flow<GatewayConfiguration>
    val backendSessionConfig: Flow<BackendSessionConfig>
    fun observeEmergencyContacts(): Flow<List<EmergencyContact>>
    suspend fun saveProfile(profile: UserProfile)
    suspend fun saveAppLanguage(language: String)
    suspend fun markOnboardingCompleted()
    suspend fun resetLocalProfile()
    suspend fun saveNotificationPreferences(prefs: NotificationPreferences)
    suspend fun saveGatewayConfiguration(config: GatewayConfiguration)
    suspend fun saveBackendSessionConfig(config: BackendSessionConfig)
    suspend fun clearBackendAuth()
    suspend fun addEmergencyContact(contact: EmergencyContact)
    suspend fun deleteEmergencyContact(contactId: Long)
}

interface MapRepository {
    fun observeMapRegions(): Flow<List<OfflineMapRegion>>
    suspend fun ensureSeeded()
    suspend fun toggleRegionOfflineCache(regionId: String)
    suspend fun upsertCustomRegion(region: OfflineMapRegion)
    suspend fun updateRegionDownloadProgress(
        regionId: String,
        status: OfflineMapStatus,
        progress: Int,
        downloadedBytes: Long,
        completedTiles: Long,
        requiredTiles: Long,
        mapLibreRegionId: Long?,
        errorMessage: String?
    )
    suspend fun deleteCustomOrCachedRegion(regionId: String)
}

interface SmsRepository {
    fun observeDispatchLogs(): Flow<List<SmsDispatchRecord>>
    suspend fun logDispatch(record: SmsDispatchRecord): Long
    suspend fun updateDispatchState(id: Long, state: SmsDeliveryState, reason: String?)
    suspend fun getPendingLogs(): List<SmsDispatchRecord>
}

interface SyncRepository {
    fun observeSyncQueue(): Flow<List<SyncQueueItem>>
    fun observePendingCount(): Flow<Int>
    suspend fun enqueueSync(entityType: String, entityId: String, operation: String, payloadJson: String)
    suspend fun getPendingItems(): List<SyncQueueItem>
    suspend fun markItemState(id: Long, state: SyncRecordState, error: String?)
    suspend fun clearSyncedItems()
}

interface SensorRepository {
    fun observeRecentReadings(limit: Int = 100): Flow<List<com.example.domain.model.SensorReading>>
    suspend fun existsById(readingId: String): Boolean
    suspend fun insertIfUnique(reading: com.example.domain.model.SensorReading): Boolean
}

