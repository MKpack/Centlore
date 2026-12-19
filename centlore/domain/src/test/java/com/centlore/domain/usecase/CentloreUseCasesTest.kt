package com.centlore.domain.usecase

import com.centlore.domain.model.AccountRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class CentloreUseCasesTest {
    @Test
    fun computeAssetsSummary_calculatesNetWorthInExactCents() {
        val useCase = ComputeAssetsSummaryUseCase()
        val accounts = listOf(
            AccountRecord(id = "a1", name = "微信", balanceCents = 642_000L),
            AccountRecord(id = "a2", name = "支付宝", balanceCents = 823_000L),
            AccountRecord(id = "a3", name = "招行", balanceCents = 1_450_000L),
            AccountRecord(id = "a4", name = "现金", balanceCents = 50_000L),
            AccountRecord(id = "a5", name = "信用卡", balanceCents = -120_000L, isCreditCard = true),
        )
        val summary = useCase(accounts = accounts)
        assertEquals(2_845_000L, summary.totalAssetsCents)
        assertEquals(120_000L, summary.pendingLiabilityCents)
        assertEquals(2_845_000L, summary.netWorthCents)
    }
}
