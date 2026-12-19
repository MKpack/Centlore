package com.centlore.domain.usecase

import com.centlore.domain.model.AccountRecord
import com.centlore.domain.model.AssetsSummary
import kotlin.math.abs

class ComputeAssetsSummaryUseCase {
    operator fun invoke(
        accounts: List<AccountRecord>,
        pendingLiabilityCents: Long = 0L,
    ): AssetsSummary {
        val positiveSum = accounts.filter { it.balanceCents > 0L }.sumOf { it.balanceCents }
        val negativeDebt = accounts.filter { it.balanceCents < 0L }.sumOf { abs(it.balanceCents) }
        val totalLiability = negativeDebt + pendingLiabilityCents
        val netTotal = positiveSum - totalLiability
        return AssetsSummary(
            totalAssetsCents = netTotal,
            pendingLiabilityCents = totalLiability,
            netWorthCents = netTotal,
        )
    }
}
