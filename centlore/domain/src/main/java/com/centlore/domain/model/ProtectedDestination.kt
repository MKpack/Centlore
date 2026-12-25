package com.centlore.domain.model

// 支持按页面粒度开启数字密码 / 指纹 / 面容解锁的受保护目标
enum class ProtectedDestination(val displayName: String) {
    APP_LAUNCH("启动应用"),
    PROFILE_ACCOUNTS("我与账户"),
    LEDGER("账目"),
    STATISTICS("统计"),
    ALBUM("相册");

    companion object {
        fun fromPersistedName(raw: String): ProtectedDestination? = when (raw) {
            "EVENT_DETAIL" -> ALBUM
            else -> runCatching { valueOf(raw) }.getOrNull()
        }
    }
}
