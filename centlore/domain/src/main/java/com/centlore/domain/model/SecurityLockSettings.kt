package com.centlore.domain.model

data class SecurityLockSettings(
    val isPinEnabled: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val pinLength: Int = 6,
    val protectedDestinations: Set<ProtectedDestination> = setOf(
        ProtectedDestination.PROFILE_ACCOUNTS,
        ProtectedDestination.STATISTICS,
    ),
    val autoLockTimeoutSeconds: Int = 60,
    val failedAttemptCount: Int = 0,
    val lockedUntilEpochMs: Long = 0L,
) {
    fun requiresUnlockFor(destination: ProtectedDestination): Boolean {
        return isPinEnabled && destination in protectedDestinations
    }
}
