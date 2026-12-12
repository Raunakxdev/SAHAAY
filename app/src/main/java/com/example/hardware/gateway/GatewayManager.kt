package com.example.hardware.gateway

import com.example.domain.model.ConnectionStateLabel
import com.example.domain.model.GatewayAdapterDescriptor
import com.example.domain.model.GatewayConfiguration
import com.example.domain.model.NotificationPreferences
import com.example.domain.model.PacketIngestionResult
import com.example.domain.model.TransportKind
import com.example.domain.usecase.ProcessIncomingAlertUseCase
import com.example.notifications.SahaayNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

class GatewayManager(
    private val adapters: List<GatewayAdapter>,
    private val processIncomingAlertUseCase: ProcessIncomingAlertUseCase,
    private val notificationManager: SahaayNotificationManager,
    private val notificationPrefsProvider: suspend () -> NotificationPreferences,
    private val sensorRepository: com.example.domain.repository.SensorRepository? = null,
    private val syncRepository: com.example.domain.repository.SyncRepository? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _activeGatewayState = MutableStateFlow(ConnectionStateLabel.NOT_CONFIGURED)
    val activeGatewayState: StateFlow<ConnectionStateLabel> = _activeGatewayState.asStateFlow()

    private val _lastGatewayMessage = MutableStateFlow("No LoRa gateway linked. Offline-first local mode active.")
    val lastGatewayMessage: StateFlow<String> = _lastGatewayMessage.asStateFlow()

    private val _connectedGatewayId = MutableStateFlow<String?>(null)
    val connectedGatewayId: StateFlow<String?> = _connectedGatewayId.asStateFlow()

    private var listeningStarted = false

    fun startListening() {
        if (listeningStarted) return
        listeningStarted = true
        scope.launch {
            adapters.map { it.incomingRawPackets }.merge().collect { rawJson ->
                if (rawJson.contains("\"reading_id\"")) {
                    ingestRawSensorReading(rawJson)
                } else {
                    ingestRawPacket(rawJson)
                }
            }
        }
    }

    fun getDescriptors(config: GatewayConfiguration): List<GatewayAdapterDescriptor> =
        adapters.map { it.describe(config) }

    suspend fun probeTransport(kind: TransportKind): GatewayProbeResult {
        val adapter = adapters.firstOrNull { it.transportKind == kind }
            ?: return GatewayProbeResult(false, "Adapter unavailable")
        return adapter.probeHardware()
    }

    suspend fun attemptConnect(config: GatewayConfiguration): GatewayConnectOutcome {
        val adapter = adapters.firstOrNull { it.transportKind == config.preferredTransport }
            ?: return GatewayConnectOutcome.Failed("Unsupported transport")

        val wasConnected = _activeGatewayState.value == ConnectionStateLabel.CONNECTED
        val outcome = adapter.connect(config)
        when (outcome) {
            is GatewayConnectOutcome.Connected -> {
                _activeGatewayState.value = ConnectionStateLabel.CONNECTED
                _connectedGatewayId.value = outcome.gatewayId
                _lastGatewayMessage.value = outcome.summary
            }
            is GatewayConnectOutcome.RequiresHardware -> {
                _activeGatewayState.value = adapter.connectionState.value
                _connectedGatewayId.value = null
                _lastGatewayMessage.value = outcome.message
                if (wasConnected) {
                    val prefs = notificationPrefsProvider()
                    notificationManager.notifyGatewayStatusChange(
                        "SAHAAY Gateway Disconnected",
                        outcome.message,
                        prefs
                    )
                }
            }
            is GatewayConnectOutcome.Failed -> {
                _activeGatewayState.value = ConnectionStateLabel.DISCONNECTED
                _connectedGatewayId.value = null
                _lastGatewayMessage.value = outcome.reason
                if (wasConnected) {
                    val prefs = notificationPrefsProvider()
                    notificationManager.notifyGatewayStatusChange(
                        "SAHAAY Gateway Link Lost",
                        outcome.reason,
                        prefs
                    )
                }
            }
        }
        return outcome
    }

    suspend fun disconnectAll(notifyUser: Boolean = true) {
        val wasConnected = _activeGatewayState.value == ConnectionStateLabel.CONNECTED
        adapters.forEach { it.disconnect() }
        _activeGatewayState.value = ConnectionStateLabel.DISCONNECTED
        _connectedGatewayId.value = null
        _lastGatewayMessage.value = "Gateway disconnected by operator."
        if (wasConnected && notifyUser) {
            val prefs = notificationPrefsProvider()
            notificationManager.notifyGatewayStatusChange(
                "LoRa Gateway Disconnected",
                "Local offline storage remains active. Reconnect gateway when ready.",
                prefs
            )
        }
    }

    suspend fun ingestRawPacket(rawJson: String): PacketIngestionResult {
        val result = processIncomingAlertUseCase.processRawJson(rawJson)
        if (result is PacketIngestionResult.Accepted) {
            val prefs = notificationPrefsProvider()
            notificationManager.notifyEmergencyAlert(result.alert, prefs)
        }
        return result
    }

    suspend fun ingestRawSensorReading(rawJson: String): com.example.hardware.protocol.SensorPacketIngestionResult {
        val parsed = com.example.hardware.protocol.SahaayHardwareStack.parseSensorReadingJson(rawJson)
        val reading = parsed.getOrElse { err ->
            return com.example.hardware.protocol.SensorPacketIngestionResult.Rejected(
                err.message ?: "Invalid sensor reading payload"
            )
        }
        val repo = sensorRepository
            ?: return com.example.hardware.protocol.SensorPacketIngestionResult.Rejected("Sensor storage unavailable")
        val inserted = repo.insertIfUnique(reading)
        if (!inserted) {
            return com.example.hardware.protocol.SensorPacketIngestionResult.DuplicateIgnored(reading.readingId)
        }
        if (!reading.isDemo) {
            syncRepository?.enqueueSync(
                entityType = "SENSOR_READING",
                entityId = reading.readingId,
                operation = "UPSERT",
                payloadJson = rawJson
            )
        }
        return com.example.hardware.protocol.SensorPacketIngestionResult.Accepted(reading)
    }
}
