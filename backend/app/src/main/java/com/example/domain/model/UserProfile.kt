package com.example.domain.model

data class UserProfile(
    val fullName: String = "",
    val mobileNumber: String = "",
    val photoUri: String? = null,
    val primaryEmergencyContactName: String = "",
    val primaryEmergencyContactPhone: String = "",
    val appLanguage: String = "English",
    val onboardingCompleted: Boolean = false
) {
    val hasProfileDetails: Boolean
        get() = fullName.isNotBlank() || mobileNumber.isNotBlank() || photoUri != null
}

data class EmergencyContact(
    val id: Long = 0L,
    val name: String,
    val phoneNumber: String,
    val relation: String,
    val isPrimary: Boolean = false
)

data class NotificationPreferences(
    val sosAlertsEnabled: Boolean = true,
    val landslideWarningsEnabled: Boolean = true,
    val floodWarningsEnabled: Boolean = true,
    val fireWarningsEnabled: Boolean = true,
    val medicalAlertsEnabled: Boolean = true,
    val gatewayDisconnectAlertsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true
)
