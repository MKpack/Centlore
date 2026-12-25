package com.centlore.domain.model

// 应用隐私与安全锁配置快照
data class SecurityLockSettings(
    val isPinEnabled: Boolean = false,                  // 是否已开启数字密码锁
    val isFingerprintEnabled: Boolean = false,          // 是否已开启指纹解锁
    val isFaceEnabled: Boolean = false,                 // 是否已开启面容解锁
    val pinLength: Int = 6,                             // 已配置的数字密码位数（4 或 6）
    val protectedDestinations: Set<ProtectedDestination> = setOf(
        ProtectedDestination.PROFILE_ACCOUNTS,
        ProtectedDestination.STATISTICS,
    ),                                                  // 已勾选启用门禁的受保护页面集合
    val autoLockTimeoutSeconds: Int = 60,               // 自动重新验证间隔（0=每次进入，>0=秒数，-1=本次使用内）
    val failedAttemptCount: Int = 0,                    // 当前连续输错密码次数
    val lockedUntilEpochMs: Long = 0L,                  // 输错次数超限后的锁定截止时间戳（毫秒）
) {
    // 是否至少开启了一种生物识别解锁
    val isBiometricEnabled: Boolean
        get() = isFingerprintEnabled || isFaceEnabled

    // 是否已开启任意一种安全锁方式（数字密码 / 指纹 / 面容）
    val isAnyLockEnabled: Boolean
        get() = isPinEnabled || isFingerprintEnabled || isFaceEnabled

    // 判断指定页面是否处于安全锁保护范围
    fun requiresUnlockFor(destination: ProtectedDestination): Boolean {
        return isAnyLockEnabled && destination in protectedDestinations
    }
}
