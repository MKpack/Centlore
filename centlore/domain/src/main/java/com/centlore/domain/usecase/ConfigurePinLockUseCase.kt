package com.centlore.domain.usecase

import com.centlore.domain.model.ProtectedDestination
import com.centlore.domain.repository.SecurityLockRepository

class ConfigurePinLockUseCase(
    private val securityLockRepository: SecurityLockRepository,
) {
    suspend operator fun invoke(
        rawPin: String,
        protectedDestinations: Set<ProtectedDestination>? = null,
        enableBiometric: Boolean? = null,
    ): Result<Unit> {
        if (!rawPin.matches(Regex("^\\d{4,6}$"))) {
            return Result.failure(IllegalArgumentException("数字密码需为 4 至 6 位纯数字"))
        }
        securityLockRepository.configurePin(rawPin)
        if (protectedDestinations != null) {
            securityLockRepository.setProtectedDestinations(protectedDestinations)
        }
        if (enableBiometric != null) {
            securityLockRepository.setBiometricEnabled(enableBiometric)
        }
        return Result.success(Unit)
    }
}
