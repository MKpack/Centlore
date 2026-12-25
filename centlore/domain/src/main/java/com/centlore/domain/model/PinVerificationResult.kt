package com.centlore.domain.model

// 数字密码校验结果状态
sealed interface PinVerificationResult {
    // 校验通过
    data object Success : PinVerificationResult

    // 密码错误（附带剩余可尝试次数）
    data class InvalidPin(
        val remainingAttempts: Int,     // 锁定前剩余可重试次数
    ) : PinVerificationResult

    // 连续错误触发临时锁定（附带冷却倒计时）
    data class LockedOut(
        val retryAfterSeconds: Long,    // 解锁冷却剩余秒数
    ) : PinVerificationResult

    // 尚未配置数字密码
    data object PinNotConfigured : PinVerificationResult
}
