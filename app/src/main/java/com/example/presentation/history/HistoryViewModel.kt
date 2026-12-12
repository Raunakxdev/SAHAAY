package com.example.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.AlertDeliveryStatus
import com.example.domain.model.AlertType
import com.example.domain.model.EmergencyAlert
import com.example.domain.repository.AlertRepository
import com.example.domain.repository.SyncRepository
import com.example.domain.usecase.ExportAlertsJsonUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SourceFilter(val label: String) {
    ALL("All"),
    HARDWARE("Hardware"),
    DEMO("Demo")
}

enum class DateRangeFilter(val label: String, val windowMs: Long?) {
    ALL("All Dates", null),
    TODAY("24h", 24L * 60 * 60 * 1000),
    SEVEN_DAYS("7 Days", 7L * 24 * 60 * 60 * 1000),
    THIRTY_DAYS("30 Days", 30L * 24 * 60 * 60 * 1000)
}

data class HistoryFilterState(
    val sourceFilter: SourceFilter = SourceFilter.ALL,
    val typeFilter: AlertType? = null,
    val dateFilter: DateRangeFilter = DateRangeFilter.ALL,
    val deviceSearchQuery: String = "",
    val selectionMode: Boolean = false,
    val selectedDemoIds: Set<String> = emptySet()
)

data class HistoryUiState(
    val filteredAlerts: List<EmergencyAlert> = emptyList(),
    val totalHardwareCount: Int = 0,
    val totalDemoCount: Int = 0,
    val filterState: HistoryFilterState = HistoryFilterState(),
    val statusFeedback: String? = null
)

class HistoryViewModel(
    private val alertRepository: AlertRepository,
    private val exportAlertsJsonUseCase: ExportAlertsJsonUseCase,
    private val syncRepository: SyncRepository? = null
) : ViewModel() {

    private val _filterState = MutableStateFlow(HistoryFilterState())
    private val _feedback = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HistoryUiState> = combine(
        alertRepository.observeAllAlerts(),
        _filterState,
        _feedback
    ) { allAlerts, filters, feedback ->
        val now = System.currentTimeMillis()
        val query = filters.deviceSearchQuery.trim()
        val filtered = allAlerts.filter { alert ->
            val matchesSource = when (filters.sourceFilter) {
                SourceFilter.ALL -> true
                SourceFilter.HARDWARE -> !alert.isDemo
                SourceFilter.DEMO -> alert.isDemo
            }
            val matchesType = filters.typeFilter == null || alert.alertType == filters.typeFilter
            val matchesDate = filters.dateFilter.windowMs == null ||
                (now - alert.timestampEpochMs) <= filters.dateFilter.windowMs
            val matchesSearch = query.isEmpty() ||
                alert.deviceId.contains(query, ignoreCase = true) ||
                alert.gatewayId.contains(query, ignoreCase = true) ||
                alert.regionName.contains(query, ignoreCase = true)
            matchesSource && matchesType && matchesDate && matchesSearch
        }

        HistoryUiState(
            filteredAlerts = filtered,
            totalHardwareCount = allAlerts.count { !it.isDemo },
            totalDemoCount = allAlerts.count { it.isDemo },
            filterState = filters,
            statusFeedback = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoryUiState()
    )

    fun setSourceFilter(source: SourceFilter) {
        _filterState.update { it.copy(sourceFilter = source) }
    }

    fun setTypeFilter(type: AlertType?) {
        _filterState.update { it.copy(typeFilter = type) }
    }

    fun setDateFilter(dateFilter: DateRangeFilter) {
        _filterState.update { it.copy(dateFilter = dateFilter) }
    }

    fun updateSearchQuery(query: String) {
        _filterState.update { it.copy(deviceSearchQuery = query) }
    }

    fun toggleSelectionMode() {
        _filterState.update {
            it.copy(
                selectionMode = !it.selectionMode,
                selectedDemoIds = emptySet()
            )
        }
    }

    fun toggleDemoSelection(alertId: String) {
        _filterState.update { state ->
            val next = if (alertId in state.selectedDemoIds) {
                state.selectedDemoIds - alertId
            } else {
                state.selectedDemoIds + alertId
            }
            state.copy(selectedDemoIds = next)
        }
    }

    fun deleteSelectedDemoRecords() {
        val ids = _filterState.value.selectedDemoIds.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            alertRepository.deleteDemoAlertsByIds(ids)
            _filterState.update { it.copy(selectionMode = false, selectedDemoIds = emptySet()) }
            _feedback.value = "Deleted ${ids.size} selected Demo record(s). Hardware records preserved."
        }
    }

    fun deleteSingleDemoRecord(alertId: String) {
        viewModelScope.launch {
            alertRepository.deleteDemoAlertsByIds(listOf(alertId))
            _feedback.value = "Deleted Demo alert $alertId."
        }
    }

    fun resetAllDemoData() {
        viewModelScope.launch {
            alertRepository.resetAllDemoAlerts()
            _filterState.update { it.copy(selectionMode = false, selectedDemoIds = emptySet()) }
            _feedback.value = "All Demo alerts cleared. Hardware alerts remain intact."
        }
    }

    fun updateAlertStatus(alertId: String, status: AlertDeliveryStatus) {
        viewModelScope.launch {
            val target = alertRepository.observeAlertById(alertId).first()
            alertRepository.updateAlertStatus(alertId, status)
            if (target != null && !target.isDemo && syncRepository != null) {
                syncRepository.enqueueSync(
                    entityType = "ALERT",
                    entityId = alertId,
                    operation = "STATUS_UPDATE",
                    payloadJson = status.name
                )
            }
        }
    }

    suspend fun buildBackupJson(): String = exportAlertsJsonUseCase.exportJson()

    fun setFeedback(message: String?) {
        _feedback.value = message
    }

    class Factory(
        private val alertRepository: AlertRepository,
        private val exportAlertsJsonUseCase: ExportAlertsJsonUseCase,
        private val syncRepository: SyncRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(alertRepository, exportAlertsJsonUseCase, syncRepository) as T
        }
    }
}
