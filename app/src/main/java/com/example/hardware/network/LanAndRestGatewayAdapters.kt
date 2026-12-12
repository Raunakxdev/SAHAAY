package com.example.hardware.network

import com.example.domain.model.ConnectionStateLabel
import com.example.domain.model.GatewayAdapterDescriptor
import com.example.domain.model.GatewayAlertPayload
import com.example.domain.model.GatewayConfiguration
import com.example.domain.model.GatewayOperationalReadiness
import com.example.domain.model.TransportKind
import com.example.hardware.gateway.GatewayAdapter
import com.example.hardware.gateway.GatewayConnectOutcome
import com.example.hardware.gateway.GatewayProbeResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

/**
 * Local Wi-Fi / LAN LoRa Gateway Adapter.
 * Communicates with a local Raspberry Pi / ESP32 LoRa Gateway AP without internet access.
 */
class LanGatewayAdapter : GatewayAdapter {
    override val transportKind: TransportKind = TransportKind.LOCAL_LAN

    private val _connectionState = MutableStateFlow(ConnectionStateLabel.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionStateLabel> = _connectionState.asStateFlow()

    private val _incomingPackets = MutableSharedFlow<String>(extraBufferCapacity = 32)
    override val incomingRawPackets: Flow<String> = _incomingPackets.asSharedFlow()

    override fun describe(config: GatewayConfiguration): GatewayAdapterDescriptor =
        GatewayAdapterDescriptor(
            transportKind = transportKind,
            title = "Local Wi-Fi / LAN Gateway",
            description = "TCP/HTTP bridge to an offline field gateway hotspot (no internet required).",
            readiness = if (_connectionState.value == ConnectionStateLabel.CONNECTED) {
                GatewayOperationalReadiness.ACTIVE
            } else {
                GatewayOperationalReadiness.INTERFACE_READY
            },
            connectionState = _connectionState.value,
            endpointSummary = "${config.lanHost}:${config.lanPort}",
            hardwareNotes = "Probes local TCP socket reachability on field Wi-Fi subnet."
        )

    override suspend fun probeHardware(): GatewayProbeResult = GatewayProbeResult(
        interfaceAvailable = true,
        summary = "LAN TCP probe ready. Configure gateway IP & port to test local reachability."
    )

    override suspend fun connect(config: GatewayConfiguration): GatewayConnectOutcome = withContext(Dispatchers.IO) {
        val host = config.lanHost.trim()
        val port = config.lanPort
        if (host.isEmpty() || port <= 0) {
            _connectionState.value = ConnectionStateLabel.NOT_CONFIGURED
            return@withContext GatewayConnectOutcome.RequiresHardware("Enter valid local LAN IP and port.")
        }
        val reachable = runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 1500)
                true
            }
        }.getOrDefault(false)

        if (reachable) {
            _connectionState.value = ConnectionStateLabel.CONNECTED
            GatewayConnectOutcome.Connected(
                gatewayId = config.gatewayId.ifBlank { "LAN-$host" },
                summary = "Connected to local LoRa gateway at $host:$port"
            )
        } else {
            _connectionState.value = ConnectionStateLabel.DISCONNECTED
            GatewayConnectOutcome.Failed("Local gateway unreachable at $host:$port")
        }
    }

    override suspend fun disconnect() {
        _connectionState.value = ConnectionStateLabel.DISCONNECTED
    }
}

interface GatewayRestApi {
    @GET("api/v1/alerts")
    suspend fun fetchRecentAlerts(): List<GatewayAlertPayload>
}

/**
 * Modular HTTP REST Gateway Adapter for optional remote/local REST gateway polling.
 */
class RestGatewayAdapter : GatewayAdapter {
    override val transportKind: TransportKind = TransportKind.HTTP_REST

    private val _connectionState = MutableStateFlow(ConnectionStateLabel.NOT_CONFIGURED)
    override val connectionState: StateFlow<ConnectionStateLabel> = _connectionState.asStateFlow()

    private val _incomingPackets = MutableSharedFlow<String>(extraBufferCapacity = 32)
    override val incomingRawPackets: Flow<String> = _incomingPackets.asSharedFlow()

    override fun describe(config: GatewayConfiguration): GatewayAdapterDescriptor {
        val configured = config.restEndpointUrl.isNotBlank()
        return GatewayAdapterDescriptor(
            transportKind = transportKind,
            title = "HTTP REST Gateway API",
            description = "Optional Retrofit polling adapter for disaster command server or LAN HTTP gateway.",
            readiness = if (configured) GatewayOperationalReadiness.CONNECTIVITY_REQUIRED else GatewayOperationalReadiness.HARDWARE_REQUIRED,
            connectionState = if (!configured) ConnectionStateLabel.NOT_CONFIGURED else _connectionState.value,
            endpointSummary = config.restEndpointUrl.ifBlank { "Not configured" },
            hardwareNotes = "Optional connectivity layer. Never required for offline SAHAAY operation."
        )
    }

    override suspend fun probeHardware(): GatewayProbeResult = GatewayProbeResult(
        interfaceAvailable = false,
        summary = "REST interface requires a configured gateway base URL."
    )

    override suspend fun connect(config: GatewayConfiguration): GatewayConnectOutcome = withContext(Dispatchers.IO) {
        val baseUrl = config.restEndpointUrl.trim()
        if (baseUrl.isEmpty() || (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://"))) {
            _connectionState.value = ConnectionStateLabel.NOT_CONFIGURED
            return@withContext GatewayConnectOutcome.RequiresHardware("Configure a valid http:// or https:// gateway URL.")
        }
        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return@withContext runCatching {
            val client = OkHttpClient.Builder()
                .connectTimeout(2, TimeUnit.SECONDS)
                .readTimeout(2, TimeUnit.SECONDS)
                .build()
            val api = Retrofit.Builder()
                .baseUrl(normalized)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(GatewayRestApi::class.java)
            api.fetchRecentAlerts()
            _connectionState.value = ConnectionStateLabel.CONNECTED
            GatewayConnectOutcome.Connected("REST-GW", "REST gateway reachable at $normalized")
        }.getOrElse { err ->
            _connectionState.value = ConnectionStateLabel.DISCONNECTED
            GatewayConnectOutcome.Failed("REST endpoint unreachable: ${err.message ?: "Connection failed"}")
        }
    }

    override suspend fun disconnect() {
        _connectionState.value = ConnectionStateLabel.DISCONNECTED
    }
}
