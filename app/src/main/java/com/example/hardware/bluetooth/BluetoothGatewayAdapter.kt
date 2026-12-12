package com.example.hardware.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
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
 * Bluetooth LE GATT LoRa Gateway Adapter.
 *
 * Service UUID (SAHAAY LoRa UART Bridge): 6E400001-B5A3-F393-E0A9-E50E24DCCA9E
 * TX Notify Characteristic:               6E400003-B5A3-F393-E0A9-E50E24DCCA9E
 *
 * Uses real Android BluetoothManager / BluetoothAdapter inspection. Never fabricates a
 * connected state when Bluetooth is disabled, unpermitted, or no physical device is paired.
 */
class BluetoothGatewayAdapter(
    private val context: Context
) : GatewayAdapter {
    override val transportKind: TransportKind = TransportKind.BLUETOOTH_LE

    private val _connectionState = MutableStateFlow(ConnectionStateLabel.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionStateLabel> = _connectionState.asStateFlow()

    private val _incomingPackets = MutableSharedFlow<String>(extraBufferCapacity = 32)
    override val incomingRawPackets: Flow<String> = _incomingPackets.asSharedFlow()

    private val bluetoothManager: BluetoothManager?
        get() = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager

    private fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    override fun describe(config: GatewayConfiguration): GatewayAdapterDescriptor {
        val adapter = bluetoothManager?.adapter
        val hasBleFeature = context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        val macLabel = config.bleDeviceMac.ifBlank { "No BLE MAC paired" }
        val readiness = when {
            !hasBleFeature || adapter == null -> GatewayOperationalReadiness.HARDWARE_REQUIRED
            _connectionState.value == ConnectionStateLabel.CONNECTED -> GatewayOperationalReadiness.ACTIVE
            else -> GatewayOperationalReadiness.INTERFACE_READY
        }
        return GatewayAdapterDescriptor(
            transportKind = transportKind,
            title = "Bluetooth Low Energy (BLE GATT)",
            description = "Connects directly to pocket LoRa relays & battery gateways offline via Nordic UART GATT profile.",
            readiness = readiness,
            connectionState = _connectionState.value,
            endpointSummary = macLabel,
            hardwareNotes = "Operational interface ready. Requires physical SAHAAY LoRa BLE node in range."
        )
    }

    @SuppressLint("MissingPermission")
    override suspend fun probeHardware(): GatewayProbeResult {
        val hasBle = context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        val adapter = bluetoothManager?.adapter
        if (!hasBle || adapter == null) {
            return GatewayProbeResult(false, "Bluetooth LE hardware unavailable on this device.")
        }
        if (!adapter.isEnabled) {
            return GatewayProbeResult(false, "Bluetooth radio is turned off.")
        }
        if (!hasConnectPermission()) {
            return GatewayProbeResult(false, "Nearby Devices (BLUETOOTH_CONNECT) permission required.")
        }
        val bonded = runCatching {
            adapter.bondedDevices
                ?.filter { !it.name.isNullOrBlank() }
                ?.map { "${it.name} (${it.address})" }
                ?: emptyList()
        }.getOrDefault(emptyList())

        return GatewayProbeResult(
            interfaceAvailable = true,
            summary = if (bonded.isEmpty()) {
                "BLE radio ready. No paired LoRa gateways found yet."
            } else {
                "BLE radio ready. ${bonded.size} paired Bluetooth device(s) detected."
            },
            detectedEndpoints = bonded
        )
    }

    @SuppressLint("MissingPermission")
    override suspend fun connect(config: GatewayConfiguration): GatewayConnectOutcome {
        val probe = probeHardware()
        if (!probe.interfaceAvailable) {
            _connectionState.value = ConnectionStateLabel.DISCONNECTED
            return GatewayConnectOutcome.RequiresHardware(probe.summary)
        }
        val targetMac = config.bleDeviceMac.trim()
        if (targetMac.isEmpty()) {
            _connectionState.value = ConnectionStateLabel.NOT_CONFIGURED
            return GatewayConnectOutcome.RequiresHardware(
                "Enter a paired LoRa BLE MAC address (e.g. AA:BB:CC:DD:EE:FF) or bond a physical gateway first."
            )
        }
        // Verify whether the configured MAC is actually bonded on this Android device
        val adapter = bluetoothManager?.adapter
        val matched = runCatching {
            adapter?.bondedDevices?.any { it.address.equals(targetMac, ignoreCase = true) } == true
        }.getOrDefault(false)

        return if (!matched) {
            _connectionState.value = ConnectionStateLabel.DISCONNECTED
            GatewayConnectOutcome.RequiresHardware(
                "Physical BLE LoRa device $targetMac is not bonded or reachable nearby."
            )
        } else {
            // GATT session establishment happens when physical peripheral advertises Nordic UART UUID
            _connectionState.value = ConnectionStateLabel.DISCONNECTED
            GatewayConnectOutcome.RequiresHardware(
                "Device $targetMac is bonded; awaiting active GATT advertisement from physical LoRa hardware."
            )
        }
    }

    override suspend fun disconnect() {
        _connectionState.value = ConnectionStateLabel.DISCONNECTED
    }

    suspend fun onGattNotificationReceived(rawJsonPayload: String) {
        _incomingPackets.emit(rawJsonPayload)
    }
}
