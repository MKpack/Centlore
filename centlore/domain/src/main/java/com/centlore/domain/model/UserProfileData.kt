package com.centlore.domain.model

data class UserProfileData(
    val nickname: String = "",                          // 用户名
    val avatarUri: String? = null,                      // 头像地址
    val defaultEventName: String = "我的日常",           // 默认事件名
    val currencyCode: String = "CNY",                   // 默认货币
    val pendingLiabilityCents: Long = 0L,               // 待处理负债
    val onboardingCompleted: Boolean = false,           // 初始化设置是否完成
    val hideAssetsByDefault: Boolean = true,            // 默认隐藏
    val hideMonthlyExpenseByDefault: Boolean = false,   // 默认隐藏月支出
    val quickTemplatesSerialized: String = "",          // 快捷记账模版
    val customEventIconsSerialized: String = "",        // 自定义事件图标
)
