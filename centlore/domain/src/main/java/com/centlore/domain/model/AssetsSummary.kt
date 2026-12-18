package com.centlore.domain.model

data class AssetsSummary(
    val totalAssetsCents: Long,
    val pendingLiabilityCents: Long,
    val netWorthCents: Long,
)
