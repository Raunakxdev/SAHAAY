package com.example.hardware.usb

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.usb.UsbManager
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
 * USB-OTG Serial Gateway Adapter (CP2102 / CH340 / FT232 LoRa dongles).
 * Uses Android's UsbManager to enumerate real attached USB serial bridges.
 */
class UsbSerialGatewayAdapter(
    private val context: Context
) : GatewayAdapter {
    override val transportKind: TransportKind = TransportKind.USB_SERIAL

    private val _connectionState = MutableStateFlow(ConnectionStateLabel.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionStateLabel> = _connectionState.asStateFlow()

    private val _incomingPackets = MutableSharedFlow<String>(extraBufferCapacity = 32)
    override val incomingRawPackets: Flow<String> = _incomingPackets.asSharedFlow()

    private val usbManager: UsbManager?
        get() = context.getSystemService(Context.USB_SERVICE) as? UsbManager

    override fun describe(config: GatewayConfiguration): GatewayAdapterDescriptor {
        val usbSupported = context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
        return GatewayAdapterDescriptor(
            transportKind = transportKind,
            title = "USB Serial OTG Bridge",
            description = "Wired offline link to Heltec/RAK/SX1262 LoRa transceivers via USB-OTG UART (${config.usbBaudRate} baud).",
            readiness = if (usbSupported) GatewayOperationalReadiness.INTERFACE_READY else GatewayOperationalReadiness.HARDWARE_REQUIRED,
            connectionState = _connectionState.value,
            endpointSummary = "Baud ${config.usbBaudRate} • 8N1",
            hardwareNotes = "Android UsbManager enumeration active. Attach a LoRa USB-UART transceiver via OTG cable."
        )
    }

    override suspend fun probeHardware(): GatewayProbeResult {
        val usbHost = context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
        if (!usbHost || usbManager == null) {
            return GatewayProbeResult(false, "USB Host (OTG) is not supported on this device.")
        }
        val devices = runCatching { usbManager?.deviceList?.values?.toList().orEmpty() }.getOrDefault(emptyList())
        val labels = devices.map {
            "${it.productName ?: "USB Device"} (VID:${it.vendorId} PID:${it.productId})"
        }
        return GatewayProbeResult(
            interfaceAvailable = devices.isNotEmpty(),
            summary = if (devices.isEmpty()) {
                "USB Host ready. No LoRa USB-OTG gateway attached."
            } else {
                "Detected ${devices.size} USB device(s) on OTG bus."
            },
            detectedEndpoints = labels
        )
    }

    override suspend fun connect(config: GatewayConfiguration): GatewayConnectOutcome {
        val probe = probeHardware()
        _connectionState.value = ConnectionStateLabel.DISCONNECTED
        return if (!probe.interfaceAvailable) {
            GatewayConnectOutcome.RequiresHardware(probe.summary)
        } else {
            GatewayConnectOutcome.RequiresHardware(
                "USB device detected (${probe.detectedEndpoints.firstOrNull()}). Grant USB permission & bind LoRa CDC-ACM driver."
            )
        }
    }

    override suspend fun disconnect() {
        _connectionState.value = ConnectionStateLabel.DISCONNECTED
    }

    suspend fun onSerialLineReceived(rawJsonLine: String) {
        _incomingPackets.emit(rawJsonLine)
    }
}
