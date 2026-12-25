package com.centlore.domain.model

// 领域层全量账本聚合快照（汇总 9 张 Room 核心表 + DataStore 用户与主题配置）
data class LedgerDomainSnapshot(
    val accounts: List<AccountRecord> = emptyList(),                        // 全部账户列表
    val events: List<LifeEventRecord> = emptyList(),                        // 全部生活事件列表
    val transactions: List<TransactionRecord> = emptyList(),                // 全部主账单记录
    val allItems: List<TransactionItemRecord> = emptyList(),                // 全部账单内部明细/拆账项
    val allAttachments: List<TransactionAttachmentRecord> = emptyList(),    // 全部账单关联媒体附件
    val categories: List<CategoryRecord> = emptyList(),                     // 全部一级与二级分类
    val merchantProducts: List<MerchantProductRecord> = emptyList(),        // 全部门店商品菜单项
    val quickTemplates: List<QuickTemplateRecord> = emptyList(),            // 全部快捷记账预设模板
    val customEventIcons: List<CustomEventIconRecord> = emptyList(),        // 全部用户自定义事件图标
    val userProfile: UserProfileData = UserProfileData(),                   // 用户个人资料与轻量偏好
    val themeConfig: ThemeConfigData = ThemeConfigData(),                   // 应用主题与配色配置
)
