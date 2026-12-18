package com.centlore.domain.model

// 支持按页面粒度开启数字密码 / 生物识别解锁的受保护目标
enum class ProtectedDestination(val displayName: String) {
    APP_LAUNCH("启动应用时"),
    PROFILE_ACCOUNTS("个人与账户"),
    LEDGER("账目明细"),
    STATISTICS("统计报表"),
    EVENT_DETAIL("事件详情"),
}
