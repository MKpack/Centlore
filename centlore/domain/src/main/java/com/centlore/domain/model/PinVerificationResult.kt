package com.centlore.domain.model

sealed interface PinVerificationResult {
    data object Success : PinVerificationResult
    data class InvalidPin(val remainingAttempts: Int) : PinVerificationResult
    data class LockedOut(val retryAfterSeconds: Long) : PinVerificationResult
    data object PinNotConfigured : PinVerificationResult
}
