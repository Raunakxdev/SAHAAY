package com.example.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.domain.model.EmergencyAlert
import com.example.domain.model.EmergencyContact
import com.example.domain.model.SmsDeliveryState
import com.example.domain.model.SmsDispatchRecord
import com.example.domain.repository.SmsRepository

class SmsEmergencyDispatcher(
    private val context: Context,
    private val connectivityMonitor: ConnectivityMonitor,
    private val smsRepository: SmsRepository
) {
    fun buildEmergencySmsBody(alert: EmergencyAlert): String {
        val coords = IndiaFormatters.formatCoordinates(alert.latitude, alert.longitude)
        val time = IndiaFormatters.formatDateTimeIst(alert.timestampEpochMs)
        return buildString {
            append("SAHAAY ${alert.alertType.shortCode} ALERT\n")
            append("Device: ${alert.deviceId}\n")
            append("Region: ${alert.regionName}\n")
            append("GPS: $coords\n")
            append("Time: $time\n")
            append("Details: ${alert.message}")
        }
    }

    /**
     * Checks cellular preconditions before attempting SMS dispatch.
     * Never sends SMS from Demo Mode. Never claims SMS works in Airplane Mode.
     */
    suspend fun prepareOrDispatchSms(
        alert: EmergencyAlert,
        contacts: List<EmergencyContact>
    ): SmsDispatchResult {
        if (alert.isDemo) {
            return SmsDispatchResult.BlockedDemoMode
        }
        if (contacts.isEmpty()) {
            return SmsDispatchResult.NoContactsConfigured
        }

        val telemetry = connectivityMonitor.readCurrentSnapshot()
        val body = buildEmergencySmsBody(alert)
        val target = contacts.firstOrNull { it.isPrimary } ?: contacts.first()

        if (telemetry.isAirplaneMode) {
            val id = smsRepository.logDispatch(
                SmsDispatchRecord(
                    alertId = alert.alertId,
                    recipientName = target.name,
                    recipientPhone = target.phoneNumber,
                    messageBody = body,
                    state = SmsDeliveryState.BLOCKED_AIRPLANE_MODE,
                    timestampEpochMs = System.currentTimeMillis(),
                    failureReason = "Airplane Mode enabled; cellular radio off"
                )
            )
            return SmsDispatchResult.Failed(id, SmsDeliveryState.BLOCKED_AIRPLANE_MODE, "Airplane Mode is active.")
        }

        if (!telemetry.cellularSimReady) {
            val id = smsRepository.logDispatch(
                SmsDispatchRecord(
                    alertId = alert.alertId,
                    recipientName = target.name,
                    recipientPhone = target.phoneNumber,
                    messageBody = body,
                    state = SmsDeliveryState.FAILED_NO_CELLULAR,
                    timestampEpochMs = System.currentTimeMillis(),
                    failureReason = "No active SIM or cellular network detected"
                )
            )
            return SmsDispatchResult.Failed(id, SmsDeliveryState.FAILED_NO_CELLULAR, "No cellular SIM / signal available.")
        }

        // Launch Android's zero-permission SMS Composer Intent (Google Play compliant)
        val recipientsUri = contacts.joinToString(";") { it.phoneNumber.replace(" ", "") }
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$recipientsUri")
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val launched = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)

        val state = if (launched) SmsDeliveryState.DISPATCHED_TO_SYSTEM_SMS else SmsDeliveryState.PENDING
        val id = smsRepository.logDispatch(
            SmsDispatchRecord(
                alertId = alert.alertId,
                recipientName = target.name,
                recipientPhone = target.phoneNumber,
                messageBody = body,
                state = state,
                timestampEpochMs = System.currentTimeMillis(),
                failureReason = if (launched) null else "No SMS app handler available"
            )
        )
        return if (launched) {
            SmsDispatchResult.HandedOffToSmsApp(id, target.phoneNumber)
        } else {
            SmsDispatchResult.Failed(id, SmsDeliveryState.PENDING, "Queued locally; SMS app unavailable.")
        }
    }
}

sealed class SmsDispatchResult {
    data object BlockedDemoMode : SmsDispatchResult()
    data object NoContactsConfigured : SmsDispatchResult()
    data class HandedOffToSmsApp(val logId: Long, val recipient: String) : SmsDispatchResult()
    data class Failed(val logId: Long, val state: SmsDeliveryState, val message: String) : SmsDispatchResult()
}
