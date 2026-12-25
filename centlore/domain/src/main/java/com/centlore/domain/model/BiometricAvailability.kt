package com.centlore.domain.model

enum class BiometricAvailability {
    AVAILABLE,
    NOT_ENROLLED,
    NO_HARDWARE,
    LOCKSCREEN_ONLY,
    UNAVAILABLE,
}

data class BiometricCapabilities(
    val fingerprint: BiometricAvailability = BiometricAvailability.UNAVAILABLE,
    val face: BiometricAvailability = BiometricAvailability.UNAVAILABLE,
) {
    val fingerprintAvailable: Boolean get() = fingerprint == BiometricAvailability.AVAILABLE
    val faceAvailable: Boolean get() = face == BiometricAvailability.AVAILABLE
    val anyAvailable: Boolean get() = fingerprintAvailable || faceAvailable
}
