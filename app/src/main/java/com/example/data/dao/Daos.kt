package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.AlertEntity
import com.example.data.local.EmergencyContactEntity
import com.example.data.local.OfflineMapRegionEntity
import com.example.data.local.SmsDispatchLogEntity
import com.example.data.local.SyncQueueEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AlertDao {
    @Query("SELECT * FROM alerts ORDER BY timestampEpochMs DESC")
    fun observeAllAlerts(): Flow<List<AlertEntity>>

    @Query("SELECT * FROM alerts ORDER BY timestampEpochMs DESC")
    suspend fun getAllAlertsSnapshot(): List<AlertEntity>

    @Query("SELECT * FROM alerts WHERE alertId = :alertId LIMIT 1")
    fun observeAlertById(alertId: String): Flow<AlertEntity?>

    @Query("SELECT EXISTS(SELECT 1 FROM alerts WHERE alertId = :alertId)")
    suspend fun existsById(alertId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlertIgnoreDuplicate(entity: AlertEntity): Long

    @Query("UPDATE alerts SET status = :status WHERE alertId = :alertId")
    suspend fun updateStatus(alertId: String, status: String)

    @Query("DELETE FROM alerts WHERE isDemo = 1 AND alertId IN (:alertIds)")
    suspend fun deleteDemoAlertsByIds(alertIds: List<String>)

    @Query("DELETE FROM alerts WHERE isDemo = 1")
    suspend fun deleteAllDemoAlerts()

    @Query("DELETE FROM alerts WHERE isDemo = 0")
    suspend fun deleteAllHardwareAlerts()
}

@Dao
interface EmergencyContactDao {
    @Query("SELECT * FROM emergency_contacts ORDER BY isPrimary DESC, id ASC")
    fun observeAll(): Flow<List<EmergencyContactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: EmergencyContactEntity): Long

    @Query("DELETE FROM emergency_contacts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface OfflineMapRegionDao {
    @Query("SELECT * FROM offline_map_regions ORDER BY isCustomSelection DESC, stateName ASC, name ASC")
    fun observeAll(): Flow<List<OfflineMapRegionEntity>>

    @Query("SELECT COUNT(*) FROM offline_map_regions")
    suspend fun count(): Int

    @Query("SELECT * FROM offline_map_regions WHERE regionId = :regionId LIMIT 1")
    suspend fun getById(regionId: String): OfflineMapRegionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<OfflineMapRegionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: OfflineMapRegionEntity)

    @Query("UPDATE offline_map_regions SET status = :status, lastVerifiedEpochMs = :verifiedAt WHERE regionId = :regionId")
    suspend fun updateStatus(regionId: String, status: String, verifiedAt: Long?)

    @Query(
        """
        UPDATE offline_map_regions
        SET status = :status,
            downloadProgress = :progress,
            downloadedBytes = :downloadedBytes,
            completedTileCount = :completedTiles,
            requiredTileCount = :requiredTiles,
            mapLibreRegionId = :mapLibreRegionId,
            errorMessage = :errorMessage,
            lastVerifiedEpochMs = :verifiedAt
        WHERE regionId = :regionId
        """
    )
    suspend fun updateDownloadProgress(
        regionId: String,
        status: String,
        progress: Int,
        downloadedBytes: Long,
        completedTiles: Long,
        requiredTiles: Long,
        mapLibreRegionId: Long?,
        errorMessage: String?,
        verifiedAt: Long?
    )

    @Query("DELETE FROM offline_map_regions WHERE regionId = :regionId")
    suspend fun deleteById(regionId: String)
}

@Dao
interface SmsDispatchLogDao {
    @Query("SELECT * FROM sms_dispatch_logs ORDER BY timestampEpochMs DESC")
    fun observeAll(): Flow<List<SmsDispatchLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SmsDispatchLogEntity): Long

    @Query("UPDATE sms_dispatch_logs SET state = :state, failureReason = :reason WHERE id = :id")
    suspend fun updateState(id: Long, state: String, reason: String?)

    @Query("SELECT * FROM sms_dispatch_logs WHERE state IN ('PENDING', 'FAILED_NO_CELLULAR', 'BLOCKED_AIRPLANE_MODE')")
    suspend fun getPendingLogs(): List<SmsDispatchLogEntity>
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<SyncQueueEntity>>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE state IN ('PENDING', 'FAILED', 'IN_PROGRESS')")
    fun observePendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SyncQueueEntity): Long

    @Query("SELECT * FROM sync_queue WHERE state IN ('PENDING', 'FAILED') ORDER BY createdAtEpochMs ASC")
    suspend fun getPendingItems(): List<SyncQueueEntity>

    @Query(
        """
        UPDATE sync_queue
        SET state = :state,
            attemptCount = attemptCount + 1,
            lastError = :error,
            updatedAtEpochMs = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateItemState(id: Long, state: String, error: String?, updatedAt: Long)

    @Query("DELETE FROM sync_queue WHERE state = 'SYNCED'")
    suspend fun deleteSynced()
}

@Dao
interface SensorReadingDao {
    @Query("SELECT * FROM sensor_readings ORDER BY recordedAtEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<com.example.data.local.SensorReadingEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM sensor_readings WHERE readingId = :readingId)")
    suspend fun existsById(readingId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreDuplicate(entity: com.example.data.local.SensorReadingEntity): Long
}

