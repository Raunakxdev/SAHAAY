package com.example.hardware.gateway

import com.example.domain.model.ConnectionStateLabel
import com.example.domain.model.GatewayAdapterDescriptor
import com.example.domain.model.GatewayConfiguration
import com.example.domain.model.TransportKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Common hardware/transport abstraction for LoRa Gateway communication.
 *
 * Architecture:
 * LoRa Sensor/Device -> LoRa Gateway -> Android Interface -> GatewayAdapter
 * -> ValidateAlertPayloadUseCase -> Room Database -> Home/Map/History -> Local Notification
 */
interface GatewayAdapter {
    val transportKind: TransportKind
    val connectionState: StateFlow<ConnectionStateLabel>
    val incomingRawPackets: Flow<String>

    fun describe(config: GatewayConfiguration): GatewayAdapterDescriptor
    suspend fun probeHardware(): GatewayProbeResult
    suspend fun connect(config: GatewayConfiguration): GatewayConnectOutcome
    suspend fun disconnect()
}

data class GatewayProbeResult(
    val interfaceAvailable: Boolean,
    val summary: String,
    val detectedEndpoints: List<String> = emptyList()
)

sealed class GatewayConnectOutcome {
    data class Connected(val gatewayId: String, val summary: String) : GatewayConnectOutcome()
    data class RequiresHardware(val message: String) : GatewayConnectOutcome()
    data class Failed(val reason: String) : GatewayConnectOutcome()
}
