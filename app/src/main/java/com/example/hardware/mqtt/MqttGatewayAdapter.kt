package com.example.hardware.mqtt

import com.example.domain.model.ConnectionStateLabel
import com.example.domain.model.GatewayAdapterDescriptor
import com.example.domain.model.GatewayConfiguration
import com.example.domain.model.GatewayOperationalReadiness
import com.example.domain.model.TransportKind
import com.example.hardware.gateway.GatewayAdapter
import com.example.hardware.gateway.GatewayConnectOutcome
import com.example.hardware.gateway.GatewayProbeResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Modular MQTT Broker Gateway Adapter for future Meshtastic/ChirpStack/custom LoRa brokers.
 * Kept cleanly decoupled in the Optional Connectivity / Local Broker Layer.
 */
class MqttGatewayAdapter : GatewayAdapter {
    override val transportKind: TransportKind = TransportKind.MQTT

    private val _connectionState = MutableStateFlow(ConnectionStateLabel.NOT_CONFIGURED)
    override val connectionState: StateFlow<ConnectionStateLabel> = _connectionState.asStateFlow()

    private val _incomingPackets = MutableSharedFlow<String>(extraBufferCapacity = 32)
    override val incomingRawPackets: Flow<String> = _incomingPackets.asSharedFlow()

    override fun describe(config: GatewayConfiguration): GatewayAdapterDescriptor {
        val url = config.mqttBrokerUrl.trim()
        return GatewayAdapterDescriptor(
            transportKind = transportKind,
            title = "MQTT LoRa Broker",
            description = "Subscribes to ChirpStack/Meshtastic JSON alert topics (${config.mqttTopic}).",
            readiness = GatewayOperationalReadiness.CONNECTIVITY_REQUIRED,
            connectionState = if (url.isBlank()) ConnectionStateLabel.NOT_CONFIGURED else _connectionState.value,
            endpointSummary = if (url.isBlank()) "No broker configured" else "$url • ${config.mqttTopic}",
            hardwareNotes = "Modular MQTT interface ready. Requires reachable local Mosquitto or cloud MQTT broker."
        )
    }

    override suspend fun probeHardware(): GatewayProbeResult = GatewayProbeResult(
        interfaceAvailable = false,
        summary = "MQTT broker URL must be configured before subscribing to LoRa gateway topics."
    )

    override suspend fun connect(config: GatewayConfiguration): GatewayConnectOutcome {
        if (config.mqttBrokerUrl.isBlank()) {
            _connectionState.value = ConnectionStateLabel.NOT_CONFIGURED
            return GatewayConnectOutcome.RequiresHardware("Enter an MQTT broker URI (e.g. tcp://192.168.4.1:1883).")
        }
        _connectionState.value = ConnectionStateLabel.DISCONNECTED
        return GatewayConnectOutcome.RequiresHardware(
            "MQTT adapter configured for ${config.mqttBrokerUrl} (${config.mqttTopic}). Connect physical gateway broker on field LAN or internet."
        )
    }

    override suspend fun disconnect() {
        _connectionState.value = ConnectionStateLabel.DISCONNECTED
    }
}
