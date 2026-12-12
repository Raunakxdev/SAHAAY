package com.example.presentation.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.map.MapLibreOfflineDownloadManager
import com.example.data.preferences.UserPreferencesDataStore
import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.AlertType
import com.example.domain.model.EmergencyAlert
import com.example.domain.model.OfflineMapRegion
import com.example.domain.model.OfflineMapStatus
import com.example.domain.repository.AlertRepository
import com.example.domain.repository.MapRepository
import com.example.domain.repository.ProfileRepository
import com.example.domain.repository.SyncRepository
import com.example.utils.DeviceLocationProvider
import com.example.utils.SmsDispatchResult
import com.example.utils.SmsEmergencyDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class MapUiState(
    val mappableAlerts: List<EmergencyAlert> = emptyList(),
    val missingGpsAlerts: List<EmergencyAlert> = emptyList(),
    val selectedTypeFilter: AlertType? = null,
    val sosCount: Int = 0,
    val landslideCount: Int = 0,
    val medicalCount: Int = 0,
    val selectedAlert: EmergencyAlert? = null,
    val offlineRegions: List<OfflineMapRegion> = emptyList(),
    val focusedCenterLat: Double = 30.8,
    val focusedCenterLon: Double = 79.0,
    val userDeviceLocation: Pair<Double, Double>? = null,
    val useMapLibreNative: Boolean = false,
    val isSelectingDownloadArea: Boolean = false,
    val pendingSelectionCenter: Pair<Double, Double>? = null,
    val mapTileStyleUrl: String = "asset://map/himalaya_style.json",
    val mapDownloadMaxZoom: Int = 11,
    val detailFeedbackMessage: String? = null
) {
    val activeDownloadsCount: Int
        get() = offlineRegions.count { it.status == OfflineMapStatus.DOWNLOADING }

    val criticalCount: Int
        get() = sosCount + landslideCount

    val filteredMappableAlerts: List<EmergencyAlert>
        get() = if (selectedTypeFilter == null) {
            mappableAlerts
        } else {
            mappableAlerts.filter { it.alertType == selectedTypeFilter }
        }

    val filteredMissingGpsAlerts: List<EmergencyAlert>
        get() = if (selectedTypeFilter == null) {
            missingGpsAlerts
        } else {
            missingGpsAlerts.filter { it.alertType == selectedTypeFilter }
        }
}

class MapViewModel(
    private val alertRepository: AlertRepository,
    private val mapRepository: MapRepository,
    private val deviceLocationProvider: DeviceLocationProvider,
    private val offlineDownloadManager: MapLibreOfflineDownloadManager,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val profileRepository: ProfileRepository? = null,
    private val smsDispatcher: SmsEmergencyDispatcher? = null,
    private val syncRepository: SyncRepository? = null
) : ViewModel() {

    private val _selectedAlertId = MutableStateFlow<String?>(null)
    private val _selectedTypeFilter = MutableStateFlow<AlertType?>(null)
    private val _focusedCenter = MutableStateFlow(30.8 to 79.0)
    private val _userLocation = MutableStateFlow<Pair<Double, Double>?>(null)
    private val _useMapLibreNative = MutableStateFlow(false)
    private val _isSelectingArea = MutableStateFlow(false)
    private val _pendingSelection = MutableStateFlow<Pair<Double, Double>?>(null)
    private val _detailFeedback = MutableStateFlow<String?>(null)

    private val mapBaseFlow = combine(
        alertRepository.observeAllAlerts(),
        mapRepository.observeMapRegions(),
        _selectedAlertId,
        _selectedTypeFilter,
        _focusedCenter
    ) { alerts, regions, selectedId, typeFilter, center ->
        MapBaseData(alerts, regions, selectedId, typeFilter, center)
    }

    private val mapConfigFlow = combine(
        _userLocation,
        _useMapLibreNative,
        _isSelectingArea,
        _pendingSelection,
        combine(
            preferencesDataStore.mapTileStyleUrl,
            preferencesDataStore.mapDownloadMaxZoom,
            _detailFeedback
        ) { url, zoom, feedback -> Triple(url, zoom, feedback) }
    ) { loc, native, selecting, pending, extra ->
        MapConfigData(loc, native, selecting, pending, extra.first, extra.second, extra.third)
    }

    val uiState: StateFlow<MapUiState> = combine(mapBaseFlow, mapConfigFlow) { base, cfg ->
        val mappable = base.alerts.filter { it.hasCoordinates }
        val missingGps = base.alerts.filter { !it.hasCoordinates }
        val selected = base.alerts.firstOrNull { it.alertId == base.selectedAlertId }
        MapUiState(
            mappableAlerts = mappable,
            missingGpsAlerts = missingGps,
            selectedTypeFilter = base.typeFilter,
            sosCount = base.alerts.count { it.alertType == AlertType.SOS },
            landslideCount = base.alerts.count { it.alertType == AlertType.LANDSLIDE },
            medicalCount = base.alerts.count { it.alertType == AlertType.MEDICAL },
            selectedAlert = selected,
            offlineRegions = base.regions,
            focusedCenterLat = selected?.latitude ?: base.center.first,
            focusedCenterLon = selected?.longitude ?: base.center.second,
            userDeviceLocation = cfg.userLocation,
            useMapLibreNative = cfg.useMapLibreNative,
            isSelectingDownloadArea = cfg.isSelectingArea,
            pendingSelectionCenter = cfg.pendingSelection,
            mapTileStyleUrl = cfg.styleUrl,
            mapDownloadMaxZoom = cfg.maxZoom,
            detailFeedbackMessage = cfg.detailFeedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MapUiState()
    )

    fun observeAlertById(alertId: String): Flow<EmergencyAlert?> =
        alertRepository.observeAlertById(alertId)

    fun setTypeFilter(type: AlertType?) {
        _selectedTypeFilter.value = type
    }

    fun selectAlert(alertId: String?) {
        _selectedAlertId.value = alertId
    }

    fun focusRegion(region: OfflineMapRegion) {
        _selectedAlertId.value = null
        _focusedCenter.value = region.centerLat to region.centerLon
    }

    fun updateAlertStatus(alertId: String, status: AlertDeliveryStatus) {
        viewModelScope.launch {
            alertRepository.updateAlertStatus(alertId, status)
            val alert = alertRepository.observeAlertById(alertId).first()
            if (alert != null && !alert.isDemo) {
                syncRepository?.enqueueSync(
                    entityType = "ALERT",
                    entityId = alertId,
                    operation = "STATUS_UPDATE",
                    payloadJson = status.name
                )
            }
            _detailFeedback.value = if (status == AlertDeliveryStatus.RESOLVED) {
                "Marked safe and saved locally."
            } else {
                "Alert acknowledged and saved locally."
            }
        }
    }

    fun deleteDemoAlert(alertId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            alertRepository.deleteDemoAlertsByIds(listOf(alertId))
            if (_selectedAlertId.value == alertId) {
                _selectedAlertId.value = null
            }
            onDeleted()
        }
    }

    fun dispatchSmsForAlert(alert: EmergencyAlert) {
        val dispatcher = smsDispatcher
        val profRepo = profileRepository
        if (dispatcher == null || profRepo == null) {
            _detailFeedback.value = "SMS dispatch unavailable in this view."
            return
        }
        viewModelScope.launch {
            val contacts = profRepo.observeEmergencyContacts().first()
            when (val res = dispatcher.prepareOrDispatchSms(alert, contacts)) {
                SmsDispatchResult.BlockedDemoMode ->
                    _detailFeedback.value = "Test alerts never send real emergency SMS messages."
                SmsDispatchResult.NoContactsConfigured ->
                    _detailFeedback.value = "Add at least one emergency contact in Profile to send SMS."
                is SmsDispatchResult.HandedOffToSmsApp ->
                    _detailFeedback.value = "SMS ready for ${res.recipient}."
                is SmsDispatchResult.Failed ->
                    _detailFeedback.value = res.message
            }
        }
    }

    fun clearDetailFeedback() {
        _detailFeedback.value = null
    }

    fun toggleRegionSelectionMode() {
        val next = !_isSelectingArea.value
        _isSelectingArea.value = next
        if (next && _pendingSelection.value == null) {
            _pendingSelection.value = uiState.value.focusedCenterLat to uiState.value.focusedCenterLon
        }
    }

    fun setSelectionCenter(lat: Double, lon: Double) {
        _pendingSelection.value = lat.coerceIn(26.5, 36.0) to lon.coerceIn(73.5, 96.5)
    }

    fun downloadSelectedMapArea(customName: String) {
        val center = _pendingSelection.value ?: (uiState.value.focusedCenterLat to uiState.value.focusedCenterLon)
        val cleanName = customName.trim().ifBlank {
            "Selected Sector (${String.format("%.2f", center.first)}°N, ${String.format("%.2f", center.second)}°E)"
        }
        val regionId = "custom_${UUID.randomUUID().toString().take(8)}"
        val customRegion = OfflineMapRegion(
            regionId = regionId,
            name = cleanName,
            stateName = "Custom MapLibre Area",
            centerLat = center.first,
            centerLon = center.second,
            minLat = center.first - 0.35,
            maxLat = center.first + 0.35,
            minLon = center.second - 0.45,
            maxLon = center.second + 0.45,
            minZoom = 6.0,
            maxZoom = uiState.value.mapDownloadMaxZoom.toDouble(),
            elevationMeters = 2400,
            estimatedSizeMb = 12.5f,
            status = OfflineMapStatus.AVAILABLE,
            downloadProgress = 0,
            isCustomSelection = true,
            lastVerifiedEpochMs = null
        )
        viewModelScope.launch {
            mapRepository.upsertCustomRegion(customRegion)
            _isSelectingArea.value = false
            offlineDownloadManager.startRegionDownload(
                region = customRegion,
                styleUrl = uiState.value.mapTileStyleUrl,
                maxZoomOverride = uiState.value.mapDownloadMaxZoom
            )
        }
    }

    fun downloadRegion(region: OfflineMapRegion) {
        offlineDownloadManager.startRegionDownload(
            region = region,
            styleUrl = uiState.value.mapTileStyleUrl,
            maxZoomOverride = uiState.value.mapDownloadMaxZoom
        )
    }

    fun pauseRegionDownload(regionId: String) {
        offlineDownloadManager.pauseDownload(regionId)
    }

    fun deleteRegionTiles(region: OfflineMapRegion) {
        offlineDownloadManager.deleteDownloadedRegion(region)
    }

    fun saveMapSettings(styleUrl: String, maxZoom: Int) {
        viewModelScope.launch {
            preferencesDataStore.saveMapSettings(styleUrl, maxZoom)
        }
    }

    fun refreshDeviceLocation() {
        _userLocation.value = deviceLocationProvider.getLastKnownLocationOrNull()
    }

    fun setUseMapLibreNative(enabled: Boolean) {
        _useMapLibreNative.value = enabled
    }

    private data class MapBaseData(
        val alerts: List<EmergencyAlert>,
        val regions: List<OfflineMapRegion>,
        val selectedAlertId: String?,
        val typeFilter: AlertType?,
        val center: Pair<Double, Double>
    )

    private data class MapConfigData(
        val userLocation: Pair<Double, Double>?,
        val useMapLibreNative: Boolean,
        val isSelectingArea: Boolean,
        val pendingSelection: Pair<Double, Double>?,
        val styleUrl: String,
        val maxZoom: Int,
        val detailFeedback: String?
    )

    class Factory(
        private val alertRepository: AlertRepository,
        private val mapRepository: MapRepository,
        private val deviceLocationProvider: DeviceLocationProvider,
        private val offlineDownloadManager: MapLibreOfflineDownloadManager,
        private val preferencesDataStore: UserPreferencesDataStore,
        private val profileRepository: ProfileRepository? = null,
        private val smsDispatcher: SmsEmergencyDispatcher? = null,
        private val syncRepository: SyncRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MapViewModel(
                alertRepository = alertRepository,
                mapRepository = mapRepository,
                deviceLocationProvider = deviceLocationProvider,
                offlineDownloadManager = offlineDownloadManager,
                preferencesDataStore = preferencesDataStore,
                profileRepository = profileRepository,
                smsDispatcher = smsDispatcher,
                syncRepository = syncRepository
            ) as T
        }
    }
}
