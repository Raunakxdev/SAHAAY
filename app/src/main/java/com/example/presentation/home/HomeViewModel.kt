package com.example.presentation.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.AlertType
import com.example.domain.model.ConnectionStateLabel
import com.example.domain.model.EmergencyAlert
import com.example.domain.model.EmergencyContact
import com.example.domain.model.GatewayAlertPayload
import com.example.domain.model.OperatingMode
import com.example.domain.model.PacketIngestionResult
import com.example.domain.model.SystemStatus
import com.example.domain.repository.AlertRepository
import com.example.domain.repository.ProfileRepository
import com.example.domain.usecase.CustomDemoAlertRequest
import com.example.domain.usecase.GenerateDemoAlertUseCase
import com.example.domain.usecase.ProcessIncomingAlertUseCase
import com.example.hardware.gateway.GatewayManager
import com.example.notifications.SahaayNotificationManager
import com.example.utils.ConnectivityMonitor
import com.example.utils.DeviceLocationProvider
import com.example.utils.SmsDispatchResult
import com.example.utils.SmsEmergencyDispatcher
import com.example.workers.BackendSyncWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID

data class HomeUiState(
    val userName: String = "",
    val systemStatus: SystemStatus = SystemStatus(),
    val recentAlerts: List<EmergencyAlert> = emptyList(),
    val activeHardwareCount: Int = 0,
    val activeDemoCount: Int = 0,
    val isDemoMode: Boolean = true,
    val omitGpsInDemo: Boolean = false,
    val lastBannerMessage: String? = null,
    val emergencyContacts: List<EmergencyContact> = emptyList()
)

class HomeViewModel(
    private val alertRepository: AlertRepository,
    private val profileRepository: ProfileRepository,
    private val connectivityMonitor: ConnectivityMonitor,
    private val gatewayManager: GatewayManager,
    private val generateDemoAlertUseCase: GenerateDemoAlertUseCase,
    private val notificationManager: SahaayNotificationManager,
    private val smsDispatcher: SmsEmergencyDispatcher,
    private val processIncomingAlertUseCase: ProcessIncomingAlertUseCase? = null,
    private val deviceLocationProvider: DeviceLocationProvider? = null,
    private val appContext: Context? = null
) : ViewModel() {

    private val _omitGpsInDemo = MutableStateFlow(false)
    private val _isDemoMode = MutableStateFlow(true)
    private val _bannerMessage = MutableStateFlow<String?>(null)

    private val systemStatusFlow = combine(
        connectivityMonitor.snapshot,
        gatewayManager.activeGatewayState,
        gatewayManager.connectedGatewayId,
        profileRepository.gatewayConfiguration
    ) { device, gwState, gwId, gwConfig ->
        val hardwareState = when {
            gwState == ConnectionStateLabel.CONNECTED -> ConnectionStateLabel.CONNECTED
            device.usbDevicesCount > 0 || device.bluetoothEnabled -> ConnectionStateLabel.DISCONNECTED
            else -> ConnectionStateLabel.NOT_CONFIGURED
        }
        val opMode = when {
            gwState == ConnectionStateLabel.CONNECTED -> OperatingMode.HARDWARE_LINKED
            device.isInternetAvailable && !device.isAirplaneMode -> OperatingMode.HYBRID_SYNC
            else -> OperatingMode.OFFLINE_MESH
        }
        SystemStatus(
            internetStatus = device.internetLabel,
            isAirplaneMode = device.isAirplaneMode,
            offlineModeActive = !device.isInternetAvailable || device.isAirplaneMode,
            gatewayStatus = gwState,
            bluetoothStatus = device.bluetoothLabel,
            hardwareConnectionStatus = hardwareState,
            activeTransport = gwConfig.preferredTransport,
            operatingMode = opMode,
            connectedGatewayId = gwId,
            cellularSimReady = device.cellularSimReady,
            bluetoothHardwareAvailable = device.bluetoothHardwarePresent,
            usbDevicesDetected = device.usbDevicesCount
        )
    }

    private val modeAndNameFlow = combine(
        profileRepository.userProfile,
        _isDemoMode,
        _omitGpsInDemo,
        _bannerMessage
    ) { profile, isDemo, omitGps, banner ->
        ModeAndName(profile.fullName, isDemo, omitGps, banner)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        systemStatusFlow,
        alertRepository.observeAllAlerts(),
        modeAndNameFlow,
        profileRepository.observeEmergencyContacts()
    ) { status, alerts, modeAndName, contacts ->
        val effectiveDemo = modeAndName.isDemoMode && status.gatewayStatus != ConnectionStateLabel.CONNECTED
        val finalStatus = if (effectiveDemo) {
            status.copy(operatingMode = OperatingMode.DEMO_SIMULATION)
        } else {
            status
        }
        HomeUiState(
            userName = modeAndName.userName,
            systemStatus = finalStatus,
            recentAlerts = alerts.take(8),
            activeHardwareCount = alerts.count { !it.isDemo && it.status != AlertDeliveryStatus.RESOLVED },
            activeDemoCount = alerts.count { it.isDemo && it.status != AlertDeliveryStatus.RESOLVED },
            isDemoMode = effectiveDemo,
            omitGpsInDemo = modeAndName.omitGps,
            lastBannerMessage = modeAndName.banner,
            emergencyContacts = contacts
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun refreshTelemetry() {
        connectivityMonitor.refresh()
    }

    fun setDemoMode(enabled: Boolean) {
        _isDemoMode.value = enabled
        _bannerMessage.value = if (enabled) {
            "Switched to Demo Mode. Alerts stay only on this phone."
        } else {
            "Switched to Hardware Mode. Alerts will sync when connected."
        }
    }

    fun setOmitGpsInDemo(omit: Boolean) {
        _omitGpsInDemo.value = omit
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun triggerPrimaryEmergencyAction(type: AlertType) {
        if (uiState.value.isDemoMode) {
            triggerDemoAlert(type)
            return
        }
        viewModelScope.launch {
            val coords = deviceLocationProvider?.getLastKnownLocationOrNull()
            val message = when (type) {
                AlertType.SOS -> "Urgent SOS help requested by user."
                AlertType.LANDSLIDE -> "Landslide or road blockage reported."
                AlertType.FLOOD -> "Flood warning reported by SAHAAY sensors."
                AlertType.FIRE -> "Fire warning reported by SAHAAY sensors."
                AlertType.MEDICAL -> "Medical assistance requested."
                AlertType.GENERAL -> "Emergency alert reported."
            }
            val payload = GatewayAlertPayload(
                alertId = "HW-${type.shortCode}-${UUID.randomUUID().toString().take(8).uppercase()}",
                deviceId = "SAHAAY-MOBILE",
                gatewayId = uiState.value.systemStatus.connectedGatewayId ?: "DIRECT-PHONE",
                alertType = type.shortCode,
                message = message,
                latitude = coords?.first,
                longitude = coords?.second,
                timestamp = Instant.now().toString(),
                source = "hardware",
                status = AlertDeliveryStatus.RECEIVED.name
            )
            val result = processIncomingAlertUseCase?.processPayload(payload)
            if (result is PacketIngestionResult.Accepted) {
                val prefs = profileRepository.notificationPreferences.first()
                notificationManager.notifyEmergencyAlert(result.alert, prefs)
                if (appContext != null) {
                    BackendSyncWorker.enqueueWhenConnected(appContext)
                }
                val contacts = uiState.value.emergencyContacts
                if (contacts.isNotEmpty() && !uiState.value.systemStatus.isAirplaneMode && uiState.value.systemStatus.cellularSimReady) {
                    smsDispatcher.prepareOrDispatchSms(result.alert, contacts)
                }
                _bannerMessage.value = "Alert saved and ready to share when connected."
            } else {
                triggerDemoAlert(type)
            }
        }
    }

    fun triggerDemoAlert(type: AlertType) {
        viewModelScope.launch {
            val alert = generateDemoAlertUseCase.generate(
                type = type,
                omitGps = _omitGpsInDemo.value
            )
            val prefs = profileRepository.notificationPreferences.first()
            notificationManager.notifyEmergencyAlert(alert, prefs)
            _bannerMessage.value = "Test ${type.shortCode} alert saved on your phone (Demo Mode)."
        }
    }

    fun triggerCustomDemoAlert(
        request: CustomDemoAlertRequest,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val result = generateDemoAlertUseCase.generateCustom(request)
            result.onSuccess { alert ->
                val prefs = profileRepository.notificationPreferences.first()
                notificationManager.notifyEmergencyAlert(alert, prefs)
                _bannerMessage.value = "Custom test alert saved on your phone (Demo Mode)."
                onSuccess()
            }.onFailure { err ->
                onError(err.message ?: "Please check your alert details.")
            }
        }
    }

    fun updateAlertStatus(alertId: String, status: AlertDeliveryStatus) {
        viewModelScope.launch {
            alertRepository.updateAlertStatus(alertId, status)
        }
    }

    fun deleteDemoAlert(alertId: String) {
        viewModelScope.launch {
            alertRepository.deleteDemoAlertsByIds(listOf(alertId))
        }
    }

    fun dispatchSmsForAlert(alert: EmergencyAlert) {
        viewModelScope.launch {
            val contacts = uiState.value.emergencyContacts
            when (val result = smsDispatcher.prepareOrDispatchSms(alert, contacts)) {
                is SmsDispatchResult.BlockedDemoMode ->
                    _bannerMessage.value = "Test alerts in Demo Mode do not send real SMS."
                is SmsDispatchResult.NoContactsConfigured ->
                    _bannerMessage.value = "Add an emergency contact in Profile first."
                is SmsDispatchResult.HandedOffToSmsApp ->
                    _bannerMessage.value = "SMS ready for ${result.recipient}."
                is SmsDispatchResult.Failed ->
                    _bannerMessage.value = result.message
            }
        }
    }

    private data class ModeAndName(
        val userName: String,
        val isDemoMode: Boolean,
        val omitGps: Boolean,
        val banner: String?
    )

    class Factory(
        private val alertRepository: AlertRepository,
        private val profileRepository: ProfileRepository,
        private val connectivityMonitor: ConnectivityMonitor,
        private val gatewayManager: GatewayManager,
        private val generateDemoAlertUseCase: GenerateDemoAlertUseCase,
        private val notificationManager: SahaayNotificationManager,
        private val smsDispatcher: SmsEmergencyDispatcher,
        private val processIncomingAlertUseCase: ProcessIncomingAlertUseCase? = null,
        private val deviceLocationProvider: DeviceLocationProvider? = null,
        private val appContext: Context? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(
                alertRepository = alertRepository,
                profileRepository = profileRepository,
                connectivityMonitor = connectivityMonitor,
                gatewayManager = gatewayManager,
                generateDemoAlertUseCase = generateDemoAlertUseCase,
                notificationManager = notificationManager,
                smsDispatcher = smsDispatcher,
                processIncomingAlertUseCase = processIncomingAlertUseCase,
                deviceLocationProvider = deviceLocationProvider,
                appContext = appContext
            ) as T
        }
    }
}
