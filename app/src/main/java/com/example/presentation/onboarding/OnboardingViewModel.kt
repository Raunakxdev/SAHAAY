package com.example.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.EmergencyContact
import com.example.domain.model.UserProfile
import com.example.domain.repository.ProfileRepository
import com.example.utils.IndiaFormatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val fullName: String = "",
    val mobileInput: String = "",
    val photoUri: String? = null,
    val emergencyContactName: String = "",
    val emergencyContactPhoneInput: String = "",
    val validationError: String? = null,
    val isSaving: Boolean = false
)

class OnboardingViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun updateFullName(value: String) {
        _uiState.update { it.copy(fullName = value, validationError = null) }
    }

    fun updateMobileInput(value: String) {
        _uiState.update { it.copy(mobileInput = value, validationError = null) }
    }

    fun updatePhotoUri(uri: String?) {
        _uiState.update { it.copy(photoUri = uri) }
    }

    fun updateEmergencyContactName(value: String) {
        _uiState.update { it.copy(emergencyContactName = value, validationError = null) }
    }

    fun updateEmergencyContactPhone(value: String) {
        _uiState.update { it.copy(emergencyContactPhoneInput = value, validationError = null) }
    }

    fun skipSetup(onComplete: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            profileRepository.markOnboardingCompleted()
            _uiState.update { it.copy(isSaving = false) }
            onComplete()
        }
    }

    fun saveAndContinue(onComplete: () -> Unit) {
        val state = _uiState.value
        val normalizedMobile = if (state.mobileInput.isBlank()) {
            ""
        } else {
            IndiaFormatters.normalizeIndianMobile(state.mobileInput)
                ?: run {
                    _uiState.update {
                        it.copy(validationError = "Enter a valid 10-digit Indian mobile number (+91).")
                    }
                    return
                }
        }

        val normalizedEmergencyPhone = if (state.emergencyContactPhoneInput.isBlank()) {
            ""
        } else {
            IndiaFormatters.normalizeIndianMobile(state.emergencyContactPhoneInput)
                ?: run {
                    _uiState.update {
                        it.copy(validationError = "Enter a valid 10-digit Indian emergency contact number (+91).")
                    }
                    return
                }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, validationError = null) }
            profileRepository.saveProfile(
                UserProfile(
                    fullName = state.fullName.trim(),
                    mobileNumber = normalizedMobile,
                    photoUri = state.photoUri,
                    primaryEmergencyContactName = state.emergencyContactName.trim(),
                    primaryEmergencyContactPhone = normalizedEmergencyPhone,
                    onboardingCompleted = true
                )
            )
            if (normalizedEmergencyPhone.isNotBlank()) {
                profileRepository.addEmergencyContact(
                    EmergencyContact(
                        name = state.emergencyContactName.trim().ifBlank { "Primary Contact" },
                        phoneNumber = normalizedEmergencyPhone,
                        relation = "Primary Emergency Contact",
                        isPrimary = true
                    )
                )
            }
            _uiState.update { it.copy(isSaving = false) }
            onComplete()
        }
    }

    class Factory(private val profileRepository: ProfileRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OnboardingViewModel(profileRepository) as T
        }
    }
}
