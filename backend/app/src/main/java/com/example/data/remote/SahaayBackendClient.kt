package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class AuthRegisterRequest(
    val name: String,
    @Json(name = "mobile_number") val mobileNumber: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class AuthLoginRequest(
    @Json(name = "mobile_number") val mobileNumber: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val token: String,
    val user: BackendUserDto
)

@JsonClass(generateAdapter = true)
data class BackendUserDto(
    @Json(name = "user_id") val userId: String,
    val name: String,
    @Json(name = "mobile_number") val mobileNumber: String,
    @Json(name = "profile_image") val profileImage: String? = null
)

@JsonClass(generateAdapter = true)
data class BackendAlertDto(
    @Json(name = "alert_id") val alertId: String,
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "gateway_id") val gatewayId: String,
    @Json(name = "alert_type") val alertType: String,
    val message: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timestamp: String,
    val source: String,
    val status: String,
    @Json(name = "region_name") val regionName: String? = null
)

@JsonClass(generateAdapter = true)
data class BackendSensorReadingDto(
    @Json(name = "reading_id") val readingId: String,
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "hill_hub_id") val hillHubId: String? = null,
    @Json(name = "gateway_id") val gatewayId: String,
    @Json(name = "sensor_kind") val sensorKind: String,
    @Json(name = "water_level_cm") val waterLevelCm: Double? = null,
    @Json(name = "soil_moisture_pct") val soilMoisturePct: Double? = null,
    @Json(name = "tilt_deg") val tiltDeg: Double? = null,
    @Json(name = "rainfall_mm") val rainfallMm: Double? = null,
    @Json(name = "mq135_raw_adc") val mq135RawAdc: Int? = null,
    @Json(name = "mq135_voltage") val mq135Voltage: Double? = null,
    @Json(name = "mq135_digital_alarm") val mq135DigitalAlarm: Boolean? = null,
    @Json(name = "air_quality_status") val airQualityStatus: String? = "UNCALIBRATED",
    @Json(name = "air_quality_calibrated") val airQualityCalibrated: Boolean = false,
    @Json(name = "battery_pct") val batteryPct: Int? = null,
    @Json(name = "rssi_dbm") val rssiDbm: Int? = null,
    @Json(name = "snr_db") val snrDb: Double? = null,
    @Json(name = "hop_chain") val hopChain: String? = null,
    @Json(name = "threshold_breached") val thresholdBreached: Boolean = false,
    @Json(name = "recorded_at") val recordedAt: String
)

@JsonClass(generateAdapter = true)
data class GatewayStatusDto(
    @Json(name = "gateway_id") val gatewayId: String,
    val name: String,
    @Json(name = "transport_kind") val transportKind: String,
    @Json(name = "region_name") val regionName: String,
    @Json(name = "live_status") val liveStatus: String,
    @Json(name = "last_heartbeat") val lastHeartbeat: String? = null
)

@JsonClass(generateAdapter = true)
data class DeviceStatusDto(
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "gateway_id") val gatewayId: String? = null,
    @Json(name = "battery_pct") val batteryPct: Int? = null,
    @Json(name = "node_role") val nodeRole: String? = null,
    @Json(name = "transport_protocol") val transportProtocol: String? = null,
    @Json(name = "signal_dbm") val signalDbm: Int? = null,
    @Json(name = "live_status") val liveStatus: String
)

@JsonClass(generateAdapter = true)
data class SyncBatchRequest(
    val alerts: List<BackendAlertDto>,
    @Json(name = "sensor_readings") val sensorReadings: List<BackendSensorReadingDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SyncBatchResponse(
    @Json(name = "accepted_ids") val acceptedIds: List<String> = emptyList(),
    @Json(name = "duplicate_ids") val duplicateIds: List<String> = emptyList(),
    @Json(name = "accepted_reading_ids") val acceptedReadingIds: List<String> = emptyList(),
    @Json(name = "duplicate_reading_ids") val duplicateReadingIds: List<String> = emptyList(),
    @Json(name = "remote_alerts") val remoteAlerts: List<BackendAlertDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class FcmTokenRequest(
    val token: String,
    val platform: String = "ANDROID"
)

@JsonClass(generateAdapter = true)
data class AlertStatusPatchRequest(
    val status: String
)

interface SahaayBackendApi {
    @POST("api/v1/auth/register")
    suspend fun register(@Body request: AuthRegisterRequest): Response<AuthResponse>

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: AuthLoginRequest): Response<AuthResponse>

    @GET("api/v1/profile")
    suspend fun getProfile(@Header("Authorization") bearerToken: String): Response<BackendUserDto>

    @POST("api/v1/sync/batch")
    suspend fun syncBatch(
        @Header("Authorization") bearerToken: String,
        @Body request: SyncBatchRequest
    ): Response<SyncBatchResponse>

    @GET("api/v1/alerts")
    suspend fun fetchAlerts(@Header("Authorization") bearerToken: String): Response<List<BackendAlertDto>>

    @PATCH("api/v1/alerts/{alertId}/status")
    suspend fun updateAlertStatus(
        @Header("Authorization") bearerToken: String,
        @Path("alertId") alertId: String,
        @Body body: AlertStatusPatchRequest
    ): Response<Unit>

    @POST("api/v1/notifications/fcm-token")
    suspend fun registerFcmToken(
        @Header("Authorization") bearerToken: String,
        @Body request: FcmTokenRequest
    ): Response<Map<String, Any>>

    @POST("api/v1/notifications/test-push")
    suspend fun sendTestPush(
        @Header("Authorization") bearerToken: String
    ): Response<Map<String, Any>>

    @POST("api/v1/sensors/readings")
    suspend fun postSensorReading(
        @Header("Authorization") bearerToken: String,
        @Body request: BackendSensorReadingDto
    ): Response<Unit>

    @GET("api/v1/sensors/readings")
    suspend fun fetchSensorReadings(
        @Header("Authorization") bearerToken: String
    ): Response<List<BackendSensorReadingDto>>

    @GET("api/v1/gateways/status")
    suspend fun fetchGatewayStatuses(
        @Header("Authorization") bearerToken: String
    ): Response<List<GatewayStatusDto>>

    @GET("api/v1/devices/status")
    suspend fun fetchDeviceStatuses(
        @Header("Authorization") bearerToken: String
    ): Response<List<DeviceStatusDto>>
}

class SahaayBackendClient {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()

    fun createService(baseUrl: String): Result<SahaayBackendApi> {
        val trimmed = baseUrl.trim()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            return Result.failure(IllegalArgumentException("Server URL must start with http:// or https://"))
        }
        val normalized = if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        return runCatching {
            Retrofit.Builder()
                .baseUrl(normalized)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(SahaayBackendApi::class.java)
        }
    }
}
