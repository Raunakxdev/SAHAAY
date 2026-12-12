package com.example.domain.model

enum class ConnectionStateLabel(val displayLabel: String) {
    ONLINE("ONLINE"),
    OFFLINE("OFFLINE"),
    CONNECTED("CONNECTED"),
    DISCONNECTED("DISCONNECTED"),
    SIMULATED("SIMULATED"),
    NOT_CONFIGURED("NOT CONFIGURED")
}

enum class OperatingMode(val displayLabel: String) {
    OFFLINE_MESH("OFFLINE-FIRST LOCAL"),
    DEMO_SIMULATION("DEMO SIMULATION"),
    HARDWARE_LINKED("LORA GATEWAY ACTIVE"),
    HYBRID_SYNC("OFFLINE + NETWORK AVAILABLE")
}

enum class TransportKind(val displayName: String, val isOfflineCapable: Boolean) {
    BLUETOOTH_LE("Bluetooth LE", true),
    USB_SERIAL("USB Serial (OTG)", true),
    LOCAL_LAN("Local Wi-Fi / LAN", true),
    MQTT("MQTT Broker", false),
    HTTP_REST("HTTP REST API", false)
}

data class SystemStatus(
    val internetStatus: ConnectionStateLabel = ConnectionStateLabel.OFFLINE,
    val isAirplaneMode: Boolean = false,
    val offlineModeActive: Boolean = true,
    val gatewayStatus: ConnectionStateLabel = ConnectionStateLabel.NOT_CONFIGURED,
    val bluetoothStatus: ConnectionStateLabel = ConnectionStateLabel.DISCONNECTED,
    val hardwareConnectionStatus: ConnectionStateLabel = ConnectionStateLabel.NOT_CONFIGURED,
    val activeTransport: TransportKind = TransportKind.BLUETOOTH_LE,
    val operatingMode: OperatingMode = OperatingMode.OFFLINE_MESH,
    val connectedGatewayId: String? = null,
    val cellularSimReady: Boolean = false,
    val bluetoothHardwareAvailable: Boolean = false,
    val usbDevicesDetected: Int = 0
)
