package com.centlore.domain.model

data class LedgerDomainSnapshot(
    val accounts: List<AccountRecord> = emptyList(),
    val events: List<LifeEventRecord> = emptyList(),
    val transactions: List<TransactionRecord> = emptyList(),
    val allItems: List<TransactionItemRecord> = emptyList(),
    val allAttachments: List<TransactionAttachmentRecord> = emptyList(),
    val categories: List<CategoryRecord> = emptyList(),
    val merchantProducts: List<MerchantProductRecord> = emptyList(),
    val quickTemplates: List<QuickTemplateRecord> = emptyList(),
    val customEventIcons: List<CustomEventIconRecord> = emptyList(),
    val userProfile: UserProfileData = UserProfileData(),
    val themeConfig: ThemeConfigData = ThemeConfigData(),
)
