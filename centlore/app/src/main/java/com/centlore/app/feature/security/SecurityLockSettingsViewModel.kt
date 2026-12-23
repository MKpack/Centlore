package com.centlore.app.feature.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.data.biometric.CentloreBiometricAuthenticator
import com.centlore.domain.model.BiometricAvailability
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
            initialValue = SecurityLockSettings(),
        )

    fun checkBiometricAvailability(): BiometricAvailability = biometricAuthenticator.checkAvailability()

    suspend fun enablePin(rawPin: String): Result<Unit> {
        val current = settings.value
        val defaultDestinations = current.protectedDestinations.ifEmpty {
            setOf(ProtectedDestination.PROFILE_ACCOUNTS, ProtectedDestination.STATISTICS)
        }
        return configurePinLockUseCase(
            rawPin = rawPin,
            protectedDestinations = defaultDestinations,
            enableBiometric = current.isBiometricEnabled,
        )
    }

    suspend fun changePin(oldPin: String, newPin: String): PinVerificationResult =
        securityLockRepository.changePin(oldPin, newPin)

    suspend fun disablePin(currentPin: String): PinVerificationResult =
        securityLockRepository.disablePin(currentPin)

    fun toggleBiometric(enabled: Boolean) {
        viewModelScope.launch {
            securityLockRepository.setBiometricEnabled(enabled)
        }
    }

    fun toggleDestination(destination: ProtectedDestination, enabled: Boolean) {
        val current = settings.value.protectedDestinations
        val updated = if (enabled) current + destination else current - destination
        viewModelScope.launch {
            securityLockRepository.setProtectedDestinations(updated)
        }
    }

    fun lockAllNow() {
        securityLockRepository.lockAllSessions()
    }
}
