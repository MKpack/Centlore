package com.centlore.domain.repository

import com.centlore.domain.model.PinVerificationResult
import com.centlore.domain.model.ProtectedDestination
import com.centlore.domain.model.SecurityLockSettings
import kotlinx.coroutines.flow.Flow

interface SecurityLockRepository {
    fun currentLockSettings(): SecurityLockSettings
    fun currentUnlockedDestinations(): Set<ProtectedDestination>
    fun isUnlockRequiredSync(destination: ProtectedDestination): Boolean
    fun observeLockSettings(): Flow<SecurityLockSettings>
    fun observeSessionUnlockedDestinations(): Flow<Set<ProtectedDestination>>

    suspend fun isUnlockRequiredNow(destination: ProtectedDestination): Boolean
    suspend fun configurePin(rawPin: String)
    suspend fun changePin(oldPin: String, newPin: String): PinVerificationResult
    suspend fun disablePin(currentPin: String): PinVerificationResult
    suspend fun verifyPin(
        rawPin: String,
        targetDestination: ProtectedDestination? = null,
    ): PinVerificationResult

    suspend fun markUnlockedByBiometric(targetDestination: ProtectedDestination? = null)
    suspend fun setBiometricEnabled(enabled: Boolean)
    suspend fun setFingerprintEnabled(enabled: Boolean)
    suspend fun setFaceEnabled(enabled: Boolean)
    suspend fun setProtectedDestinations(destinations: Set<ProtectedDestination>)
    suspend fun setAutoLockTimeoutSeconds(seconds: Int)
    fun clearUnlockedDestination(destination: ProtectedDestination)
    fun onAppBackgrounded()
    fun onAppForegrounded()
    fun lockAllSessions()
}
