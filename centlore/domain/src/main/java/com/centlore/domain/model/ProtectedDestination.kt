package com.centlore.domain.model

// 支持按页面粒度开启数字密码 / 指纹 / 面容解锁的受保护目标
enum class ProtectedDestination(
    val displayName: String,    // 页面中文展示名称
) {
    APP_LAUNCH("启动应用"),      // 冷启动或从后台恢复进入应用时
    PROFILE_ACCOUNTS("我与账户"),// 个人中心与账户总资产页
    LEDGER("账目"),              // 账目明细与热力日历页
    STATISTICS("统计"),          // 收支统计与分类下钻页
    ALBUM("相册");               // 相册 Tab 与生活事件详情页

    companion object {
        // 兼容旧版持久化键值（EVENT_DETAIL 自动映射至 ALBUM）
        fun fromPersistedName(raw: String): ProtectedDestination? = when (raw) {
            "EVENT_DETAIL" -> ALBUM
            else -> runCatching { valueOf(raw) }.getOrNull()
        }
    }
}
