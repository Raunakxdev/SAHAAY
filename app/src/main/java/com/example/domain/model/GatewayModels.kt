package com.example.domain.model

enum class GatewayOperationalReadiness(val label: String) {
    HARDWARE_REQUIRED("REQUIRES LORA HARDWARE"),
    INTERFACE_READY("LOCAL INTERFACE READY"),
    CONNECTIVITY_REQUIRED("REQUIRES NETWORK / BROKER"),
    ACTIVE("CONNECTED")
}

data class GatewayAdapterDescriptor(
    val transportKind: TransportKind,
    val title: String,
    val description: String,
    val readiness: GatewayOperationalReadiness,
    val connectionState: ConnectionStateLabel,
    val endpointSummary: String,
    val hardwareNotes: String
)

data class GatewayConfiguration(
    val preferredTransport: TransportKind = TransportKind.BLUETOOTH_LE,
    val gatewayId: String = "",
    val bleDeviceMac: String = "",
    val usbBaudRate: Int = 115200,
    val lanHost: String = "192.168.4.1",
    val lanPort: Int = 8080,
    val mqttBrokerUrl: String = "",
    val mqttTopic: String = "sahaay/+/alerts",
    val restEndpointUrl: String = "",
    val remoteSyncEnabled: Boolean = false
)

sealed class PacketIngestionResult {
    data class Accepted(val alert: EmergencyAlert) : PacketIngestionResult()
    data class DuplicateIgnored(val alertId: String) : PacketIngestionResult()
    data class Rejected(val reason: String) : PacketIngestionResult()
}
