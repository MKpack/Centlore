package com.centlore.app.feature.security

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.data.biometric.CentloreBiometricAuthenticator
import com.centlore.domain.model.BiometricCapabilities
import com.centlore.domain.model.PinVerificationResult
import com.centlore.domain.model.ProtectedDestination
import com.centlore.domain.model.SecurityLockSettings
import com.centlore.domain.repository.SecurityLockRepository
import com.centlore.domain.usecase.ConfigurePinLockUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SecurityLockSettingsViewModel @Inject constructor(
    private val securityLockRepository: SecurityLockRepository,
    private val configurePinLockUseCase: ConfigurePinLockUseCase,
    private val biometricAuthenticator: CentloreBiometricAuthenticator,
) : ViewModel() {

    val settings: StateFlow<SecurityLockSettings> = securityLockRepository
        .observeLockSettings()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = securityLockRepository.currentLockSettings(),
        )

    fun checkBiometricCapabilities(): BiometricCapabilities =
        biometricAuthenticator.checkCapabilities()

    fun confirmBiometricEnrollment(
        activity: FragmentActivity,
        title: String,
        preferStrongOnly: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        biometricAuthenticator.authenticate(
            activity = activity,
            title = title,
            subtitle = "",
            negativeButtonText = "取消",
            preferStrongOnly = preferStrongOnly,
            onSuccess = onSuccess,
            onCanceled = {},
            onError = onError,
        )
    }

    suspend fun enablePin(rawPin: String): Result<Unit> {
        val current = settings.value
        val defaultDestinations = current.protectedDestinations.ifEmpty {
            setOf(ProtectedDestination.PROFILE_ACCOUNTS, ProtectedDestination.STATISTICS)
        }
        return configurePinLockUseCase(
            rawPin = rawPin,
            protectedDestinations = defaultDestinations,
            enableBiometric = null,
        )
    }

    suspend fun verifyOldPinOnly(oldPin: String): PinVerificationResult =
        securityLockRepository.verifyPin(oldPin, targetDestination = null)

    suspend fun changePin(oldPin: String, newPin: String): PinVerificationResult =
        securityLockRepository.changePin(oldPin, newPin)

    suspend fun disablePin(currentPin: String): PinVerificationResult =
        securityLockRepository.disablePin(currentPin)

    fun setFingerprintEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && settings.value.protectedDestinations.isEmpty()) {
                securityLockRepository.setProtectedDestinations(
                    setOf(ProtectedDestination.PROFILE_ACCOUNTS, ProtectedDestination.STATISTICS),
                )
            }
            securityLockRepository.setFingerprintEnabled(enabled)
        }
    }

    fun setFaceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && settings.value.protectedDestinations.isEmpty()) {
                securityLockRepository.setProtectedDestinations(
                    setOf(ProtectedDestination.PROFILE_ACCOUNTS, ProtectedDestination.STATISTICS),
                )
            }
            securityLockRepository.setFaceEnabled(enabled)
        }
    }

    fun toggleDestination(destination: ProtectedDestination, enabled: Boolean) {
        val current = settings.value.protectedDestinations
        val updated = if (enabled) current + destination else current - destination
        viewModelScope.launch {
            securityLockRepository.setProtectedDestinations(updated)
        }
    }

    fun setAutoLockTimeoutSeconds(seconds: Int) {
        viewModelScope.launch {
            securityLockRepository.setAutoLockTimeoutSeconds(seconds)
        }
    }

    fun lockAllNow() {
        securityLockRepository.lockAllSessions()
    }
}
