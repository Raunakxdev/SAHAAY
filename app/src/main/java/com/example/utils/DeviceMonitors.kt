package com.example.utils

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbManager
import android.location.Location
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.domain.model.ConnectionStateLabel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DeviceTelemetrySnapshot(
    val isInternetAvailable: Boolean = false,
    val isAirplaneMode: Boolean = false,
    val bluetoothHardwarePresent: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val bluetoothPermissionGranted: Boolean = false,
    val usbDevicesCount: Int = 0,
    val cellularSimReady: Boolean = false
) {
    val internetLabel: ConnectionStateLabel
        get() = if (isInternetAvailable && !isAirplaneMode) {
            ConnectionStateLabel.ONLINE
        } else {
            ConnectionStateLabel.OFFLINE
        }

    val bluetoothLabel: ConnectionStateLabel
        get() = when {
            !bluetoothHardwarePresent -> ConnectionStateLabel.NOT_CONFIGURED
            bluetoothEnabled -> ConnectionStateLabel.DISCONNECTED // Enabled, awaiting gateway bond
            else -> ConnectionStateLabel.DISCONNECTED
        }
}

class ConnectivityMonitor(private val context: Context) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _snapshot = MutableStateFlow(readCurrentSnapshot())
    val snapshot: StateFlow<DeviceTelemetrySnapshot> = _snapshot.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refresh()
        override fun onLost(network: Network) = refresh()
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) = refresh()
    }

    private var registered = false

    fun startMonitoring() {
        if (registered) return
        registered = true
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager?.registerNetworkCallback(request, networkCallback)
        }
        runCatching {
            val filter = IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            context.registerReceiver(airplaneReceiver, filter)
        }
        refresh()
    }

    private val airplaneReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refresh()
        }
    }

    fun refresh() {
        _snapshot.value = readCurrentSnapshot()
    }

    fun readCurrentSnapshot(): DeviceTelemetrySnapshot {
        val airplaneMode = Settings.Global.getInt(
            context.contentResolver,
            Settings.Global.AIRPLANE_MODE_ON,
            0
        ) != 0

        val hasInternet = if (airplaneMode) {
            false
        } else {
            runCatching {
                val active = connectivityManager?.activeNetwork
                val caps = connectivityManager?.getNetworkCapabilities(active)
                caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }.getOrDefault(false)
        }

        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val btAdapter = btManager?.adapter
        val btPresent = context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE) && btAdapter != null
        val btEnabled = runCatching { btAdapter?.isEnabled == true }.getOrDefault(false)

        val btPermGranted = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
        val usbCount = runCatching { usbManager?.deviceList?.size ?: 0 }.getOrDefault(0)

        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val simReady = !airplaneMode && runCatching {
            telephony?.simState == TelephonyManager.SIM_STATE_READY
        }.getOrDefault(false)

        return DeviceTelemetrySnapshot(
            isInternetAvailable = hasInternet,
            isAirplaneMode = airplaneMode,
            bluetoothHardwarePresent = btPresent,
            bluetoothEnabled = btEnabled,
            bluetoothPermissionGranted = btPermGranted,
            usbDevicesCount = usbCount,
            cellularSimReady = simReady
        )
    }
}

class DeviceLocationProvider(private val context: Context) {
    @SuppressLint("MissingPermission")
    fun getLastKnownLocationOrNull(): Pair<Double, Double>? {
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCoarse) return null

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = runCatching { lm.getProviders(true) }.getOrDefault(emptyList())
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || loc.accuracy < best.accuracy) {
                best = loc
            }
        }
        return best?.let { it.latitude to it.longitude }
    }
}
