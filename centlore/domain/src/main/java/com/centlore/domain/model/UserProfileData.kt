package com.centlore.domain.model

data class UserProfileData(
    val nickname: String = "",
    val avatarUri: String? = null,
    val recordedDays: Int = 1,
    val defaultEventName: String = "我的日常",
    val currencyCode: String = "CNY",
    val monthlyBudgetCents: Long = 500_000L,
    val pendingLiabilityCents: Long = 0L,
    val onboardingCompleted: Boolean = false,
    val hideAssetsByDefault: Boolean = true,
    val hideMonthlyExpenseByDefault: Boolean = false,
    val quickTemplatesSerialized: String = "",
    val customEventIconsSerialized: String = "",
)
