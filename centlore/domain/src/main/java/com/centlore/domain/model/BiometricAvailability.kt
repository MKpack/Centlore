package com.centlore.domain.model

// 系统生物识别模态可用性状态
enum class BiometricAvailability {
    AVAILABLE,          // 可用且已录入，支持应用调用
    NOT_ENROLLED,       // 硬件支持但系统尚未录入
    NO_HARDWARE,        // 设备无对应硬件传感器
    LOCKSCREEN_ONLY,    // 仅系统锁屏支持（如 2D 人脸），未向第三方应用开放
    UNAVAILABLE,        // 当前不可用
}

// 设备指纹与面容各自独立的硬件能力检测结果
data class BiometricCapabilities(
    val fingerprint: BiometricAvailability = BiometricAvailability.UNAVAILABLE, // 指纹识别可用状态
    val face: BiometricAvailability = BiometricAvailability.UNAVAILABLE,        // 面容识别可用状态
) {
    val fingerprintAvailable: Boolean get() = fingerprint == BiometricAvailability.AVAILABLE    // 指纹是否可用于应用解锁
    val faceAvailable: Boolean get() = face == BiometricAvailability.AVAILABLE                  // 面容是否可用于应用解锁
    val anyAvailable: Boolean get() = fingerprintAvailable || faceAvailable                     // 是否至少有一种生物识别可用
}
