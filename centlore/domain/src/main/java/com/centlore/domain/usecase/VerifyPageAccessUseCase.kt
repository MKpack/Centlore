package com.centlore.domain.usecase

import com.centlore.domain.model.PinVerificationResult
import com.centlore.domain.model.ProtectedDestination
import com.centlore.domain.repository.SecurityLockRepository

class VerifyPageAccessUseCase(
    private val securityLockRepository: SecurityLockRepository,
) {
    suspend fun needsUnlock(destination: ProtectedDestination): Boolean {
        return securityLockRepository.isUnlockRequiredNow(destination)
    }

    suspend fun verifyWithPin(
        rawPin: String,
        destination: ProtectedDestination,
    ): PinVerificationResult {
        return securityLockRepository.verifyPin(rawPin, destination)
    }

    suspend fun unlockWithBiometric(destination: ProtectedDestination) {
        securityLockRepository.markUnlockedByBiometric(destination)
    }
}
