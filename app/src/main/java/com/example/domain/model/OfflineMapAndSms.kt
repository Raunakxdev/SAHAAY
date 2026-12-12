package com.example.domain.model

enum class OfflineMapStatus(val label: String) {
    BUNDLED("BUNDLED VECTOR"),
    CACHED("OFFLINE CACHED"),
    AVAILABLE("PRE-DOWNLOAD READY"),
    DOWNLOADING("DOWNLOADING"),
    PAUSED("PAUSED"),
    FAILED("DOWNLOAD FAILED")
}

data class OfflineMapRegion(
    val regionId: String,
    val name: String,
    val stateName: String,
    val centerLat: Double,
    val centerLon: Double,
    val minLat: Double = centerLat - 0.45,
    val maxLat: Double = centerLat + 0.45,
    val minLon: Double = centerLon - 0.55,
    val maxLon: Double = centerLon + 0.55,
    val minZoom: Double = 6.0,
    val maxZoom: Double = 11.0,
    val elevationMeters: Int,
    val estimatedSizeMb: Float,
    val status: OfflineMapStatus,
    val downloadProgress: Int = if (status == OfflineMapStatus.BUNDLED || status == OfflineMapStatus.CACHED) 100 else 0,
    val downloadedBytes: Long = 0L,
    val completedTileCount: Long = 0L,
    val requiredTileCount: Long = 0L,
    val mapLibreRegionId: Long? = null,
    val errorMessage: String? = null,
    val isCustomSelection: Boolean = false,
    val lastVerifiedEpochMs: Long?
)

enum class SmsDeliveryState(val label: String) {
    PENDING("PENDING"),
    DISPATCHED_TO_SYSTEM_SMS("HANDED TO SMS APP"),
    SENT("SENT"),
    FAILED_NO_CELLULAR("FAILED — NO CELLULAR"),
    BLOCKED_AIRPLANE_MODE("BLOCKED — AIRPLANE MODE")
}

data class SmsDispatchRecord(
    val id: Long = 0L,
    val alertId: String,
    val recipientName: String,
    val recipientPhone: String,
    val messageBody: String,
    val state: SmsDeliveryState,
    val timestampEpochMs: Long,
    val failureReason: String? = null
)

enum class SyncRecordState(val label: String) {
    PENDING("PENDING SYNC"),
    IN_PROGRESS("SYNCING"),
    SYNCED("SYNCED"),
    FAILED("RETRY QUEUED")
}

data class SyncQueueItem(
    val id: Long = 0L,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String,
    val state: SyncRecordState,
    val attemptCount: Int = 0,
    val lastError: String? = null,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

data class BackendSessionConfig(
    val serverBaseUrl: String = "",
    val authToken: String = "",
    val registeredUserId: String = "",
    val authenticatedMobile: String = "",
    val autoSyncEnabled: Boolean = true,
    val lastSyncEpochMs: Long? = null
) {
    val isConfigured: Boolean
        get() = serverBaseUrl.isNotBlank()
    val isAuthenticated: Boolean
        get() = serverBaseUrl.isNotBlank() && authToken.isNotBlank()
}
