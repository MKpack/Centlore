package com.centlore.domain.usecase

import com.centlore.domain.model.AccountRecord
import com.centlore.domain.model.AssetsSummary

class ComputeAssetsSummaryUseCase {
    operator fun invoke(
        accounts: List<AccountRecord>,
        pendingLiabilityCents: Long,
    ): AssetsSummary {
        val total = accounts.sumOf { it.balanceCents }
        return AssetsSummary(
            totalAssetsCents = total,
            pendingLiabilityCents = pendingLiabilityCents,
            netWorthCents = total - pendingLiabilityCents,
        )
    }
}
