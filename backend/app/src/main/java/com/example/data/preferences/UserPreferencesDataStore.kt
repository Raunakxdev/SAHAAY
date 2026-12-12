package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.BackendSessionConfig
import com.example.domain.model.GatewayConfiguration
import com.example.domain.model.NotificationPreferences
import com.example.domain.model.TransportKind
import com.example.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sahaayDataStore: DataStore<Preferences> by preferencesDataStore(name = "sahaay_preferences")

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val FULL_NAME = stringPreferencesKey("profile_full_name")
        val MOBILE_NUMBER = stringPreferencesKey("profile_mobile_number")
        val PHOTO_URI = stringPreferencesKey("profile_photo_uri")
        val PRIMARY_EC_NAME = stringPreferencesKey("profile_primary_ec_name")
        val PRIMARY_EC_PHONE = stringPreferencesKey("profile_primary_ec_phone")
        val APP_LANGUAGE = stringPreferencesKey("app_language")

        val NOTIF_SOS = booleanPreferencesKey("notif_sos")
        val NOTIF_LANDSLIDE = booleanPreferencesKey("notif_landslide")
        val NOTIF_FLOOD = booleanPreferencesKey("notif_flood")
        val NOTIF_FIRE = booleanPreferencesKey("notif_fire")
        val NOTIF_MEDICAL = booleanPreferencesKey("notif_medical")
        val NOTIF_GATEWAY_DISC = booleanPreferencesKey("notif_gateway_disc")
        val NOTIF_VIBRATION = booleanPreferencesKey("notif_vibration")

        val GW_TRANSPORT = stringPreferencesKey("gw_transport")
        val GW_ID = stringPreferencesKey("gw_id")
        val GW_BLE_MAC = stringPreferencesKey("gw_ble_mac")
        val GW_USB_BAUD = intPreferencesKey("gw_usb_baud")
        val GW_LAN_HOST = stringPreferencesKey("gw_lan_host")
        val GW_LAN_PORT = intPreferencesKey("gw_lan_port")
        val GW_MQTT_URL = stringPreferencesKey("gw_mqtt_url")
        val GW_MQTT_TOPIC = stringPreferencesKey("gw_mqtt_topic")
        val GW_REST_URL = stringPreferencesKey("gw_rest_url")
        val GW_REMOTE_SYNC = booleanPreferencesKey("gw_remote_sync")

        val BACKEND_SERVER_URL = stringPreferencesKey("backend_server_url")
        val BACKEND_JWT_TOKEN = stringPreferencesKey("backend_jwt_token")
        val BACKEND_USER_ID = stringPreferencesKey("backend_user_id")
        val BACKEND_AUTH_MOBILE = stringPreferencesKey("backend_auth_mobile")
        val BACKEND_AUTO_SYNC = booleanPreferencesKey("backend_auto_sync")
        val BACKEND_LAST_SYNC_MS = longPreferencesKey("backend_last_sync_ms")
        val FCM_REGISTRATION_TOKEN = stringPreferencesKey("fcm_registration_token")

        val MAP_TILE_STYLE_URL = stringPreferencesKey("map_tile_style_url")
        val MAP_DOWNLOAD_MAX_ZOOM = intPreferencesKey("map_download_max_zoom")
    }

    val userProfile: Flow<UserProfile> = context.sahaayDataStore.data.map { prefs ->
        UserProfile(
            fullName = prefs[Keys.FULL_NAME] ?: "",
            mobileNumber = prefs[Keys.MOBILE_NUMBER] ?: "",
            photoUri = prefs[Keys.PHOTO_URI]?.takeIf { it.isNotBlank() },
            primaryEmergencyContactName = prefs[Keys.PRIMARY_EC_NAME] ?: "",
            primaryEmergencyContactPhone = prefs[Keys.PRIMARY_EC_PHONE] ?: "",
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "English",
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    val notificationPreferences: Flow<NotificationPreferences> = context.sahaayDataStore.data.map { prefs ->
        NotificationPreferences(
            sosAlertsEnabled = prefs[Keys.NOTIF_SOS] ?: true,
            landslideWarningsEnabled = prefs[Keys.NOTIF_LANDSLIDE] ?: true,
            floodWarningsEnabled = prefs[Keys.NOTIF_FLOOD] ?: true,
            fireWarningsEnabled = prefs[Keys.NOTIF_FIRE] ?: true,
            medicalAlertsEnabled = prefs[Keys.NOTIF_MEDICAL] ?: true,
            gatewayDisconnectAlertsEnabled = prefs[Keys.NOTIF_GATEWAY_DISC] ?: true,
            vibrationEnabled = prefs[Keys.NOTIF_VIBRATION] ?: true
        )
    }

    val gatewayConfiguration: Flow<GatewayConfiguration> = context.sahaayDataStore.data.map { prefs ->
        val transportName = prefs[Keys.GW_TRANSPORT] ?: TransportKind.BLUETOOTH_LE.name
        val transport = runCatching { TransportKind.valueOf(transportName) }
            .getOrDefault(TransportKind.BLUETOOTH_LE)
        GatewayConfiguration(
            preferredTransport = transport,
            gatewayId = prefs[Keys.GW_ID] ?: "",
            bleDeviceMac = prefs[Keys.GW_BLE_MAC] ?: "",
            usbBaudRate = prefs[Keys.GW_USB_BAUD] ?: 115200,
            lanHost = prefs[Keys.GW_LAN_HOST] ?: "192.168.4.1",
            lanPort = prefs[Keys.GW_LAN_PORT] ?: 8080,
            mqttBrokerUrl = prefs[Keys.GW_MQTT_URL] ?: "",
            mqttTopic = prefs[Keys.GW_MQTT_TOPIC] ?: "sahaay/+/alerts",
            restEndpointUrl = prefs[Keys.GW_REST_URL] ?: "",
            remoteSyncEnabled = prefs[Keys.GW_REMOTE_SYNC] ?: false
        )
    }

    val backendSessionConfig: Flow<BackendSessionConfig> = context.sahaayDataStore.data.map { prefs ->
        BackendSessionConfig(
            serverBaseUrl = prefs[Keys.BACKEND_SERVER_URL] ?: "",
            authToken = prefs[Keys.BACKEND_JWT_TOKEN] ?: "",
            registeredUserId = prefs[Keys.BACKEND_USER_ID] ?: "",
            authenticatedMobile = prefs[Keys.BACKEND_AUTH_MOBILE] ?: "",
            autoSyncEnabled = prefs[Keys.BACKEND_AUTO_SYNC] ?: true,
            lastSyncEpochMs = prefs[Keys.BACKEND_LAST_SYNC_MS]
        )
    }

    val mapTileStyleUrl: Flow<String> = context.sahaayDataStore.data.map { prefs ->
        prefs[Keys.MAP_TILE_STYLE_URL] ?: "asset://map/himalaya_style.json"
    }

    val mapDownloadMaxZoom: Flow<Int> = context.sahaayDataStore.data.map { prefs ->
        prefs[Keys.MAP_DOWNLOAD_MAX_ZOOM] ?: 11
    }

    suspend fun saveMapSettings(styleUrl: String, maxZoom: Int) {
        context.sahaayDataStore.edit { prefs ->
            prefs[Keys.MAP_TILE_STYLE_URL] = styleUrl.trim().ifBlank { "asset://map/himalaya_style.json" }
            prefs[Keys.MAP_DOWNLOAD_MAX_ZOOM] = maxZoom.coerceIn(7, 14)
        }
    }

    suspend fun saveProfile(profile: UserProfile) {
        context.sahaayDataStore.edit { prefs ->
            prefs[Keys.FULL_NAME] = profile.fullName.trim()
            prefs[Keys.MOBILE_NUMBER] = profile.mobileNumber.trim()
            prefs[Keys.PHOTO_URI] = profile.photoUri.orEmpty()
            prefs[Keys.PRIMARY_EC_NAME] = profile.primaryEmergencyContactName.trim()
            prefs[Keys.PRIMARY_EC_PHONE] = profile.primaryEmergencyContactPhone.trim()
            prefs[Keys.APP_LANGUAGE] = profile.appLanguage.ifBlank { "English" }
            prefs[Keys.ONBOARDING_COMPLETED] = profile.onboardingCompleted
        }
    }

    suspend fun saveAppLanguage(language: String) {
        context.sahaayDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.ifBlank { "English" }
        }
    }

    suspend fun markOnboardingCompleted() {
        context.sahaayDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun resetLocalProfile() {
        context.sahaayDataStore.edit { prefs ->
            prefs.remove(Keys.FULL_NAME)
            prefs.remove(Keys.MOBILE_NUMBER)
            prefs.remove(Keys.PHOTO_URI)
            prefs.remove(Keys.PRIMARY_EC_NAME)
            prefs.remove(Keys.PRIMARY_EC_PHONE)
            prefs[Keys.ONBOARDING_COMPLETED] = false
        }
    }

    suspend fun saveNotificationPreferences(np: NotificationPreferences) {
        context.sahaayDataStore.edit { prefs ->
            prefs[Keys.NOTIF_SOS] = np.sosAlertsEnabled
            prefs[Keys.NOTIF_LANDSLIDE] = np.landslideWarningsEnabled
            prefs[Keys.NOTIF_FLOOD] = np.floodWarningsEnabled
            prefs[Keys.NOTIF_FIRE] = np.fireWarningsEnabled
            prefs[Keys.NOTIF_MEDICAL] = np.medicalAlertsEnabled
            prefs[Keys.NOTIF_GATEWAY_DISC] = np.gatewayDisconnectAlertsEnabled
            prefs[Keys.NOTIF_VIBRATION] = np.vibrationEnabled
        }
    }

    suspend fun saveGatewayConfiguration(config: GatewayConfiguration) {
        context.sahaayDataStore.edit { prefs ->
            prefs[Keys.GW_TRANSPORT] = config.preferredTransport.name
            prefs[Keys.GW_ID] = config.gatewayId.trim()
            prefs[Keys.GW_BLE_MAC] = config.bleDeviceMac.trim()
            prefs[Keys.GW_USB_BAUD] = config.usbBaudRate
            prefs[Keys.GW_LAN_HOST] = config.lanHost.trim()
            prefs[Keys.GW_LAN_PORT] = config.lanPort
            prefs[Keys.GW_MQTT_URL] = config.mqttBrokerUrl.trim()
            prefs[Keys.GW_MQTT_TOPIC] = config.mqttTopic.trim()
            prefs[Keys.GW_REST_URL] = config.restEndpointUrl.trim()
            prefs[Keys.GW_REMOTE_SYNC] = config.remoteSyncEnabled
        }
    }

    suspend fun saveBackendSessionConfig(config: BackendSessionConfig) {
        context.sahaayDataStore.edit { prefs ->
            prefs[Keys.BACKEND_SERVER_URL] = config.serverBaseUrl.trim()
            prefs[Keys.BACKEND_JWT_TOKEN] = config.authToken.trim()
            prefs[Keys.BACKEND_USER_ID] = config.registeredUserId.trim()
            prefs[Keys.BACKEND_AUTH_MOBILE] = config.authenticatedMobile.trim()
            prefs[Keys.BACKEND_AUTO_SYNC] = config.autoSyncEnabled
            if (config.lastSyncEpochMs != null) {
                prefs[Keys.BACKEND_LAST_SYNC_MS] = config.lastSyncEpochMs
            }
        }
    }

    suspend fun saveFcmToken(token: String) {
        context.sahaayDataStore.edit { prefs -> prefs[Keys.FCM_REGISTRATION_TOKEN] = token.trim() }
    }

    suspend fun getFcmToken(): String {
        return context.sahaayDataStore.data.map { it[Keys.FCM_REGISTRATION_TOKEN] ?: "" }.first()
    }

    suspend fun clearBackendAuth() {
        context.sahaayDataStore.edit { prefs ->
            prefs.remove(Keys.BACKEND_JWT_TOKEN)
            prefs.remove(Keys.BACKEND_USER_ID)
            prefs.remove(Keys.BACKEND_AUTH_MOBILE)
        }
    }
}
