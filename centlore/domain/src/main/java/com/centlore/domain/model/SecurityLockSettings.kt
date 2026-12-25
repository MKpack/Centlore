package com.centlore.domain.model

data class SecurityLockSettings(
    val isPinEnabled: Boolean = false,
    val isFingerprintEnabled: Boolean = false,
    val isFaceEnabled: Boolean = false,
    val pinLength: Int = 6,
    val protectedDestinations: Set<ProtectedDestination> = setOf(
        ProtectedDestination.PROFILE_ACCOUNTS,
        ProtectedDestination.STATISTICS,
    ),
    // 0 = 每次进入均需验证；>0 = 解锁后 N 秒内免重复验证；-1 = 本次使用内免重复验证
    val autoLockTimeoutSeconds: Int = 60,
    val failedAttemptCount: Int = 0,
    val lockedUntilEpochMs: Long = 0L,
) {
    val isBiometricEnabled: Boolean
        get() = isFingerprintEnabled || isFaceEnabled

    val isAnyLockEnabled: Boolean
        get() = isPinEnabled || isFingerprintEnabled || isFaceEnabled

    fun requiresUnlockFor(destination: ProtectedDestination): Boolean {
        return isAnyLockEnabled && destination in protectedDestinations
    }
}
