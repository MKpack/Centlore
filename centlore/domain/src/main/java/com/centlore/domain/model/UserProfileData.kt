package com.centlore.domain.model

// DataStore 仅保存单值轻量偏好；集合型数据（快捷模板、自定义事件图标、门店商品等）全部结构化存入 Room 数据库
data class UserProfileData(
    val nickname: String = "",                          // 用户名
    val avatarUri: String? = null,                      // 头像地址
    val defaultEventName: String = "我的日常",           // 默认事件名
    val currencyCode: String = "CNY",                   // 默认货币
    val pendingLiabilityCents: Long = 0L,               // 待处理负债
    val onboardingCompleted: Boolean = false,           // 初始化设置是否完成
    val hideAssetsByDefault: Boolean = true,            // 默认隐藏资产
    val hideMonthlyExpenseByDefault: Boolean = false,   // 默认隐藏月支出
    val backupExportDirUri: String? = null,             // 自定义备份导出目录 SAF Tree URI（空则使用默认 Download/Centlore）
    val backupExportDirLabel: String = "",              // 自定义导出目录可读名称
)
