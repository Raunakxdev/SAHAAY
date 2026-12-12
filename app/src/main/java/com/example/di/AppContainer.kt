package com.example.di

import android.content.Context
import com.example.data.database.SahaayDatabase
import com.example.data.map.MapLibreOfflineDownloadManager
import com.example.data.preferences.UserPreferencesDataStore
import com.example.data.remote.SahaayBackendClient
import com.example.data.repository.AlertRepositoryImpl
import com.example.data.repository.MapRepositoryImpl
import com.example.data.repository.ProfileRepositoryImpl
import com.example.data.repository.SmsRepositoryImpl
import com.example.data.repository.SyncRepositoryImpl
import com.example.domain.repository.AlertRepository
import com.example.domain.repository.MapRepository
import com.example.domain.repository.ProfileRepository
import com.example.domain.repository.SmsRepository
import com.example.domain.repository.SyncRepository
import com.example.domain.usecase.ExportAlertsJsonUseCase
import com.example.domain.usecase.GenerateDemoAlertUseCase
import com.example.domain.usecase.ProcessIncomingAlertUseCase
import com.example.domain.usecase.ValidateAlertPayloadUseCase
import com.example.hardware.bluetooth.BluetoothGatewayAdapter
import com.example.hardware.gateway.GatewayManager
import com.example.hardware.mqtt.MqttGatewayAdapter
import com.example.hardware.network.LanGatewayAdapter
import com.example.hardware.network.RestGatewayAdapter
import com.example.hardware.usb.UsbSerialGatewayAdapter
import com.example.notifications.SahaayNotificationManager
import com.example.utils.ConnectivityMonitor
import com.example.utils.DeviceLocationProvider
import com.example.utils.SmsEmergencyDispatcher
import kotlinx.coroutines.flow.first

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: SahaayDatabase by lazy { SahaayDatabase.getInstance(appContext) }
    val preferencesDataStore: UserPreferencesDataStore by lazy { UserPreferencesDataStore(appContext) }

    val alertRepository: AlertRepository by lazy { AlertRepositoryImpl(database.alertDao()) }
    val profileRepository: ProfileRepository by lazy {
        ProfileRepositoryImpl(preferencesDataStore, database.emergencyContactDao())
    }
    val mapRepository: MapRepository by lazy { MapRepositoryImpl(database.offlineMapRegionDao()) }
    val smsRepository: SmsRepository by lazy { SmsRepositoryImpl(database.smsDispatchLogDao()) }
    val syncRepository: SyncRepository by lazy { SyncRepositoryImpl(database.syncQueueDao()) }
    val sensorRepository: com.example.domain.repository.SensorRepository by lazy {
        com.example.data.repository.SensorRepositoryImpl(database.sensorReadingDao())
    }

    val connectivityMonitor: ConnectivityMonitor by lazy { ConnectivityMonitor(appContext) }
    val deviceLocationProvider: DeviceLocationProvider by lazy { DeviceLocationProvider(appContext) }
    val notificationManager: SahaayNotificationManager by lazy { SahaayNotificationManager(appContext) }

    val backendClient: SahaayBackendClient by lazy { SahaayBackendClient() }
    val offlineMapDownloadManager: MapLibreOfflineDownloadManager by lazy {
        MapLibreOfflineDownloadManager(appContext, mapRepository, connectivityMonitor)
    }

    val validateAlertPayloadUseCase: ValidateAlertPayloadUseCase by lazy { ValidateAlertPayloadUseCase() }
    val processIncomingAlertUseCase: ProcessIncomingAlertUseCase by lazy {
        ProcessIncomingAlertUseCase(alertRepository, validateAlertPayloadUseCase, syncRepository)
    }
    val generateDemoAlertUseCase: GenerateDemoAlertUseCase by lazy {
        GenerateDemoAlertUseCase(alertRepository)
    }
    val exportAlertsJsonUseCase: ExportAlertsJsonUseCase by lazy {
        ExportAlertsJsonUseCase(alertRepository)
    }

    val bluetoothAdapter by lazy { BluetoothGatewayAdapter(appContext) }
    val usbSerialAdapter by lazy { UsbSerialGatewayAdapter(appContext) }
    val lanAdapter by lazy { LanGatewayAdapter() }
    val mqttAdapter by lazy { MqttGatewayAdapter() }
    val restAdapter by lazy { RestGatewayAdapter() }

    val gatewayManager: GatewayManager by lazy {
        GatewayManager(
            adapters = listOf(
                bluetoothAdapter,
                usbSerialAdapter,
                lanAdapter,
                mqttAdapter,
                restAdapter
            ),
            processIncomingAlertUseCase = processIncomingAlertUseCase,
            notificationManager = notificationManager,
            notificationPrefsProvider = { profileRepository.notificationPreferences.first() },
            sensorRepository = sensorRepository,
            syncRepository = syncRepository
        )
    }

    val smsDispatcher: SmsEmergencyDispatcher by lazy {
        SmsEmergencyDispatcher(appContext, connectivityMonitor, smsRepository)
    }
}
