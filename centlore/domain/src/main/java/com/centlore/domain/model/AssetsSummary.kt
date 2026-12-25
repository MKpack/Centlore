package com.centlore.domain.model

// 资产汇总指标（金额单位均为分）
data class AssetsSummary(
    val totalAssetsCents: Long,         // 总资产（已扣减信用卡负余额）
    val pendingLiabilityCents: Long,    // 待还信用卡负债总额（正数表示）
    val netWorthCents: Long,            // 净资产总额
)
