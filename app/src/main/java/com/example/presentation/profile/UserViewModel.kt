package com.example.presentation.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.remote.AlertStatusPatchRequest
import com.example.data.remote.AuthLoginRequest
import com.example.data.remote.AuthRegisterRequest
import com.example.data.remote.BackendAlertDto
import com.example.data.remote.SahaayBackendClient
import com.example.data.remote.SyncBatchRequest
import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.AlertSource
import com.example.domain.model.AlertType
import com.example.domain.model.BackendSessionConfig
import com.example.domain.model.ConnectionStateLabel
import com.example.domain.model.EmergencyAlert
import com.example.domain.model.EmergencyContact
import com.example.domain.model.GatewayAdapterDescriptor
import com.example.domain.model.GatewayAlertPayload
import com.example.domain.model.GatewayConfiguration
import com.example.domain.model.NotificationPreferences
import com.example.domain.model.PacketIngestionResult
import com.example.domain.model.SmsDispatchRecord
import com.example.domain.model.SyncQueueItem
import com.example.domain.model.SyncRecordState
import com.example.domain.model.TransportKind
import com.example.domain.model.UserProfile
import com.example.domain.repository.AlertRepository
import com.example.domain.repository.ProfileRepository
import com.example.domain.repository.SmsRepository
import com.example.domain.repository.SyncRepository
import com.example.hardware.gateway.GatewayConnectOutcome
import com.example.notifications.FcmTokenRegistrar
import com.google.firebase.messaging.FirebaseMessaging
import com.example.hardware.gateway.GatewayManager
import com.example.utils.ConnectivityMonitor
import com.example.utils.DeviceTelemetrySnapshot
import com.example.utils.IndiaFormatters
import com.example.workers.BackendSyncWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.time.Instant

data class UserUiState(
    val profile: UserProfile = UserProfile(),
    val contacts: List<EmergencyContact> = emptyList(),
    val notificationPrefs: NotificationPreferences = NotificationPreferences(),
    val gatewayConfig: GatewayConfiguration = GatewayConfiguration(),
    val backendSession: BackendSessionConfig = BackendSessionConfig(),
    val adapterDescriptors: List<GatewayAdapterDescriptor> = emptyList(),
    val gatewayState: ConnectionStateLabel = ConnectionStateLabel.NOT_CONFIGURED,
    val gatewayMessage: String = "",
    val telemetry: DeviceTelemetrySnapshot = DeviceTelemetrySnapshot(),
    val smsLogs: List<SmsDispatchRecord> = emptyList(),
    val totalAlertsStored: Int = 0,
    val pendingSyncCount: Int = 0,
    val syncQueueItems: List<SyncQueueItem> = emptyList(),
    val hardwareStages: List<com.example.hardware.protocol.HardwareStageStatus> = emptyList(),
    val isSyncingOrAuthenticating: Boolean = false,
    val feedbackMessage: String? = null
)

class UserViewModel(
    private val profileRepository: ProfileRepository,
    private val alertRepository: AlertRepository,
    private val smsRepository: SmsRepository,
    private val connectivityMonitor: ConnectivityMonitor,
    private val gatewayManager: GatewayManager,
    private val syncRepository: SyncRepository? = null,
    private val backendClient: SahaayBackendClient = SahaayBackendClient(),
    private val appContext: Context? = null
) : ViewModel() {

    private val _feedback = MutableStateFlow<String?>(null)
    private val _isBusy = MutableStateFlow(false)
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val baseDataFlow = combine(
        profileRepository.userProfile,
        profileRepository.observeEmergencyContacts(),
        profileRepository.notificationPreferences,
        profileRepository.gatewayConfiguration,
        alertRepository.observeAllAlerts()
    ) { profile, contacts, notif, gwConfig, alerts ->
        BaseData(profile, contacts, notif, gwConfig, alerts.size)
    }

    private val syncAndSessionFlow = combine(
        profileRepository.backendSessionConfig,
        syncRepository?.observePendingCount() ?: MutableStateFlow(0),
        syncRepository?.observeSyncQueue() ?: MutableStateFlow(emptyList()),
        _isBusy
    ) { session, pendingCount, queueItems, busy ->
        SyncAndSessionData(session, pendingCount, queueItems, busy)
    }

    private val hardwareAndTelemetryFlow = combine(
        connectivityMonitor.snapshot,
        gatewayManager.activeGatewayState,
        gatewayManager.lastGatewayMessage,
        smsRepository.observeDispatchLogs(),
        _feedback
    ) { telemetry, gwState, gwMsg, smsLogs, feedback ->
        HardwareAndTelemetry(telemetry, gwState, gwMsg, smsLogs, feedback)
    }

    val uiState: StateFlow<UserUiState> = combine(
        baseDataFlow,
        hardwareAndTelemetryFlow,
        syncAndSessionFlow
    ) { base, hw, syncData ->
        UserUiState(
            profile = base.profile,
            contacts = base.contacts,
            notificationPrefs = base.notifPrefs,
            gatewayConfig = base.gwConfig,
            backendSession = syncData.session,
            adapterDescriptors = gatewayManager.getDescriptors(base.gwConfig),
            gatewayState = hw.gatewayState,
            gatewayMessage = hw.gatewayMessage,
            telemetry = hw.telemetry,
            smsLogs = hw.smsLogs,
            totalAlertsStored = base.alertCount,
            pendingSyncCount = syncData.pendingCount,
            syncQueueItems = syncData.queueItems,
            hardwareStages = com.example.hardware.protocol.SahaayHardwareStack.describeArchitectureStages(hw.gatewayState),
            isSyncingOrAuthenticating = syncData.isBusy,
            feedbackMessage = hw.feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserUiState()
    )

    fun saveProfileEdits(name: String, mobileRaw: String, photoUri: String?) {
        val normalizedMobile = if (mobileRaw.isBlank()) {
            ""
        } else {
            IndiaFormatters.normalizeIndianMobile(mobileRaw) ?: run {
                _feedback.value = "Invalid +91 mobile number. Enter 10 digits starting with 6-9."
                return
            }
        }
        viewModelScope.launch {
            val current = uiState.value.profile
            profileRepository.saveProfile(
                current.copy(
                    fullName = name.trim(),
                    mobileNumber = normalizedMobile,
                    photoUri = photoUri,
                    onboardingCompleted = true
                )
            )
            _feedback.value = "Local profile saved offline."
        }
    }

    fun addEmergencyContact(name: String, phoneRaw: String, relation: String, isPrimary: Boolean) {
        val normalized = IndiaFormatters.normalizeIndianMobile(phoneRaw)
        if (name.isBlank() || normalized == null) {
            _feedback.value = "Enter a valid contact name and 10-digit +91 mobile number."
            return
        }
        viewModelScope.launch {
            profileRepository.addEmergencyContact(
                EmergencyContact(
                    name = name.trim(),
                    phoneNumber = normalized,
                    relation = relation.trim().ifBlank { "Emergency Contact" },
                    isPrimary = isPrimary
                )
            )
            _feedback.value = "Emergency contact saved locally."
        }
    }

    fun deleteEmergencyContact(id: Long) {
        viewModelScope.launch {
            profileRepository.deleteEmergencyContact(id)
        }
    }

    fun updateNotificationPrefs(prefs: NotificationPreferences) {
        viewModelScope.launch {
            profileRepository.saveNotificationPreferences(prefs)
        }
    }

    fun setAppLanguage(language: String) {
        viewModelScope.launch {
            profileRepository.saveAppLanguage(language)
            _feedback.value = "Language set to $language."
        }
    }

    fun updateGatewayConfig(config: GatewayConfiguration) {
        viewModelScope.launch {
            profileRepository.saveGatewayConfiguration(config)
            _feedback.value = "Gateway transport settings saved."
        }
    }

    fun probeTransport(kind: TransportKind) {
        viewModelScope.launch {
            val result = gatewayManager.probeTransport(kind)
            val endpoints = if (result.detectedEndpoints.isNotEmpty()) {
                "\nDetected: ${result.detectedEndpoints.joinToString(", ")}"
            } else {
                ""
            }
            _feedback.value = "${result.summary}$endpoints"
        }
    }

    fun connectGateway(config: GatewayConfiguration) {
        viewModelScope.launch {
            profileRepository.saveGatewayConfiguration(config)
            when (val outcome = gatewayManager.attemptConnect(config)) {
                is GatewayConnectOutcome.Connected -> _feedback.value = outcome.summary
                is GatewayConnectOutcome.RequiresHardware -> _feedback.value = outcome.message
                is GatewayConnectOutcome.Failed -> _feedback.value = outcome.reason
            }
        }
    }

    fun disconnectGateway() {
        viewModelScope.launch {
            gatewayManager.disconnectAll(notifyUser = true)
            _feedback.value = "Gateway disconnected."
        }
    }

    fun ingestTestHardwarePayload(rawJson: String) {
        viewModelScope.launch {
            if (rawJson.contains("\"reading_id\"")) {
                when (val res = gatewayManager.ingestRawSensorReading(rawJson)) {
                    is com.example.hardware.protocol.SensorPacketIngestionResult.Accepted ->
                        _feedback.value = "Sensor reading validated & saved: ${res.reading.readingId} (${res.reading.sensorKind.displayLabel})"
                    is com.example.hardware.protocol.SensorPacketIngestionResult.DuplicateIgnored ->
                        _feedback.value = "Duplicate sensor reading ignored: ${res.readingId}"
                    is com.example.hardware.protocol.SensorPacketIngestionResult.Rejected ->
                        _feedback.value = "Invalid sensor payload rejected: ${res.reason}"
                }
            } else {
                when (val res = gatewayManager.ingestRawPacket(rawJson)) {
                    is PacketIngestionResult.Accepted ->
                        _feedback.value = "Packet validated & saved: ${res.alert.alertId} (${res.alert.source.label})"
                    is PacketIngestionResult.DuplicateIgnored ->
                        _feedback.value = "Duplicate alert ignored: ${res.alertId}"
                    is PacketIngestionResult.Rejected ->
                        _feedback.value = "Invalid hardware payload rejected: ${res.reason}"
                }
            }
        }
    }

    fun registerWithBackend(name: String, mobileRaw: String, password: String, serverUrl: String) {
        val normalizedMobile = IndiaFormatters.normalizeIndianMobile(mobileRaw)
        if (name.isBlank() || normalizedMobile == null || password.length < 6) {
            _feedback.value = "Enter full name, valid +91 mobile number, and 6+ char password."
            return
        }
        val api = backendClient.createService(serverUrl).getOrElse { err ->
            _feedback.value = err.message ?: "Invalid backend URL"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val res = api.register(
                    AuthRegisterRequest(
                        name = name.trim(),
                        mobileNumber = normalizedMobile,
                        password = password
                    )
                )
                if (res.isSuccessful && res.body() != null) {
                    val body = res.body()!!
                    profileRepository.saveBackendSessionConfig(
                        uiState.value.backendSession.copy(
                            serverBaseUrl = serverUrl.trim(),
                            authToken = body.token,
                            registeredUserId = body.user.userId,
                            authenticatedMobile = body.user.mobileNumber,
                            autoSyncEnabled = true
                        )
                    )
                    val currentLocal = uiState.value.profile
                    if (currentLocal.fullName.isBlank()) {
                        profileRepository.saveProfile(
                            currentLocal.copy(
                                fullName = body.user.name,
                                mobileNumber = body.user.mobileNumber,
                                onboardingCompleted = true
                            )
                        )
                    }
                    _feedback.value = "Registered with SAHAAY Server (${body.user.mobileNumber}). Offline data remains primary."
                } else {
                    _feedback.value = "Registration failed (HTTP ${res.code()}). Local offline mode unaffected."
                }
            }.onFailure { err ->
                _feedback.value = "Server unreachable (${err.message ?: "Offline"}). Continuing in offline mode."
            }
            _isBusy.value = false
        }
    }

    fun loginWithBackend(mobileRaw: String, password: String, serverUrl: String) {
        val normalizedMobile = IndiaFormatters.normalizeIndianMobile(mobileRaw)
        if (normalizedMobile == null || password.isBlank()) {
            _feedback.value = "Enter valid +91 mobile number and password."
            return
        }
        val api = backendClient.createService(serverUrl).getOrElse { err ->
            _feedback.value = err.message ?: "Invalid backend URL"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val res = api.login(
                    AuthLoginRequest(
                        mobileNumber = normalizedMobile,
                        password = password
                    )
                )
                if (res.isSuccessful && res.body() != null) {
                    val body = res.body()!!
                    profileRepository.saveBackendSessionConfig(
                        uiState.value.backendSession.copy(
                            serverBaseUrl = serverUrl.trim(),
                            authToken = body.token,
                            registeredUserId = body.user.userId,
                            authenticatedMobile = body.user.mobileNumber,
                            autoSyncEnabled = true
                        )
                    )
                    _feedback.value = "Signed in to SAHAAY Server as ${body.user.name}."
                    appContext?.let { context ->
                        FirebaseMessaging.getInstance().token
                            .addOnSuccessListener { fcmToken ->
                                viewModelScope.launch {
                                    runCatching { FcmTokenRegistrar.register(context, fcmToken) }
                                        .onFailure { _feedback.value = "Signed in, but FCM token registration failed: ${it.message}" }
                                }
                            }
                            .addOnFailureListener { _feedback.value = "Signed in; FCM token is not available yet." }
                    }
                } else {
                    _feedback.value = "Login rejected (HTTP ${res.code()}). Offline profile unaffected."
                }
            }.onFailure { err ->
                _feedback.value = "Server unreachable (${err.message ?: "Offline"}). Continuing in offline mode."
            }
            _isBusy.value = false
        }
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            profileRepository.saveBackendSessionConfig(
                uiState.value.backendSession.copy(autoSyncEnabled = enabled)
            )
            if (enabled && appContext != null && uiState.value.backendSession.isAuthenticated) {
                BackendSyncWorker.enqueueWhenConnected(appContext)
            }
        }
    }

    fun syncNow() {
        val session = uiState.value.backendSession
        if (!session.isAuthenticated) {
            _feedback.value = "Connect/login to a SAHAAY server first. Local records remain queued safely."
            return
        }
        if (appContext != null) {
            BackendSyncWorker.enqueueWhenConnected(appContext)
        }
        val api = backendClient.createService(session.serverBaseUrl).getOrElse { err ->
            _feedback.value = err.message ?: "Invalid backend URL"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val repo = syncRepository
            if (repo == null) {
                _isBusy.value = false
                return@launch
            }
            val pending = repo.getPendingItems()
            val bearer = "Bearer ${session.authToken}"
            runCatching {
                var statusSynced = 0
                val alertDtos = mutableListOf<BackendAlertDto>()
                val itemIdsByAlertId = mutableMapOf<String, Long>()
                val sensorDtos = mutableListOf<com.example.data.remote.BackendSensorReadingDto>()
                val itemIdsByReadingId = mutableMapOf<String, Long>()

                for (item in pending) {
                    if (item.entityType == "ALERT" && item.operation == "STATUS_UPDATE") {
                        val patch = api.updateAlertStatus(
                            bearer,
                            item.entityId,
                            AlertStatusPatchRequest(item.payloadJson.trim())
                        )
                        if (patch.isSuccessful) {
                            repo.markItemState(item.id, SyncRecordState.SYNCED, null)
                            statusSynced++
                        }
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

                val response = api.syncBatch(bearer, SyncBatchRequest(alerts = alertDtos, sensorReadings = sensorDtos))
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val syncedSet = (body.acceptedIds + body.duplicateIds).toSet()
                    itemIdsByAlertId.forEach { (alertId, queueId) ->
                        if (alertId in syncedSet || alertDtos.any { it.alertId == alertId }) {
                            repo.markItemState(queueId, SyncRecordState.SYNCED, null)
                        }
                    }
                    val syncedReadings = (body.acceptedReadingIds + body.duplicateReadingIds).toSet()
                    itemIdsByReadingId.forEach { (readingId, queueId) ->
                        if (readingId in syncedReadings || sensorDtos.any { it.readingId == readingId }) {
                            repo.markItemState(queueId, SyncRecordState.SYNCED, null)
                        }
                    }
                    var mergedRemote = 0
                    body.remoteAlerts.forEach { remote ->
                        val parsedMs = runCatching { Instant.parse(remote.timestamp).toEpochMilli() }
                            .getOrDefault(System.currentTimeMillis())
                        val inserted = alertRepository.insertIfUnique(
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
                        if (inserted) mergedRemote++
                    }
                    profileRepository.saveBackendSessionConfig(
                        session.copy(lastSyncEpochMs = System.currentTimeMillis())
                    )
                    _feedback.value = "Sync complete: ${alertDtos.size} alert(s), $statusSynced status update(s) pushed; $mergedRemote new remote alert(s) merged."
                } else {
                    _feedback.value = "Sync deferred (HTTP ${response.code()}). WorkManager will retry automatically when online."
                }
            }.onFailure { err ->
                _feedback.value = "Network unavailable (${err.message ?: "Offline"}). Queued records preserved locally for retry."
            }
            _isBusy.value = false
        }
    }

    fun sendTestPush() {
        val session = uiState.value.backendSession
        if (!session.isAuthenticated) {
            _feedback.value = "Please connect/login to the SAHAAY server first."
            return
        }

        val api = backendClient.createService(session.serverBaseUrl).getOrElse { err ->
            _feedback.value = err.message ?: "Invalid backend URL"
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            try {
                val response = api.sendTestPush("Bearer ${session.authToken}")
                _feedback.value = if (response.isSuccessful) {
                    "Test push request accepted by backend. Check your phone notifications."
                } else {
                    "Test push failed (HTTP ${response.code()})."
                }
            } catch (err: Exception) {
                _feedback.value = "Test push error: ${err.message ?: "Network unavailable"}"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun logoutFromBackend() {
        viewModelScope.launch {
            profileRepository.clearBackendAuth()
            _feedback.value = "Disconnected from backend server. All local offline data remains intact."
        }
    }

    fun resetLocalProfile(onResetComplete: () -> Unit) {
        viewModelScope.launch {
            profileRepository.resetLocalProfile()
            _feedback.value = "Local profile cleared."
            onResetComplete()
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private data class BaseData(
        val profile: UserProfile,
        val contacts: List<EmergencyContact>,
        val notifPrefs: NotificationPreferences,
        val gwConfig: GatewayConfiguration,
        val alertCount: Int
    )

    private data class SyncAndSessionData(
        val session: BackendSessionConfig,
        val pendingCount: Int,
        val queueItems: List<SyncQueueItem>,
        val isBusy: Boolean
    )

    private data class HardwareAndTelemetry(
        val telemetry: DeviceTelemetrySnapshot,
        val gatewayState: ConnectionStateLabel,
        val gatewayMessage: String,
        val smsLogs: List<SmsDispatchRecord>,
        val feedback: String?
    )

    class Factory(
        private val profileRepository: ProfileRepository,
        private val alertRepository: AlertRepository,
        private val smsRepository: SmsRepository,
        private val connectivityMonitor: ConnectivityMonitor,
        private val gatewayManager: GatewayManager,
        private val syncRepository: SyncRepository? = null,
        private val backendClient: SahaayBackendClient = SahaayBackendClient(),
        private val appContext: Context? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return UserViewModel(
                profileRepository = profileRepository,
                alertRepository = alertRepository,
                smsRepository = smsRepository,
                connectivityMonitor = connectivityMonitor,
                gatewayManager = gatewayManager,
                syncRepository = syncRepository,
                backendClient = backendClient,
                appContext = appContext
            ) as T
        }
    }
}
