package com.centlore.domain.usecase

import com.centlore.domain.model.AccountRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.TransactionRecord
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

    @Test
    fun transferTransactions_areExcludedFromExpenseAndIncomeTotals() {
        val txs = listOf(
            TransactionRecord(
                id = "t1",
                title = "午餐",
                kind = DomainTransactionKind.EXPENSE,
                categoryId = "cat_dining",
                categoryName = "餐饮",
                statsGroup = "餐饮美食",
                glyphKey = "DINING_BOWL",
                toneKey = "DINING",
                accountId = "a1",
                accountName = "微信",
                eventId = "ev_default",
                amountCents = 3_500L,
                timeOrDateLabel = "12:00",
                dateGroupLabel = "今天",
                isToday = true,
                inCurrentMonth = true,
            ),
            TransactionRecord(
                id = "t2",
                title = "转账",
                kind = DomainTransactionKind.TRANSFER,
                categoryId = "",
                categoryName = "转账",
                statsGroup = "账户转账",
                glyphKey = "BANK_HALL",
                toneKey = "TRANSIT",
                accountId = "a1",
                accountName = "微信 → 招行",
                targetAccountId = "a3",
                eventId = "ev_default",
                amountCents = 50_000L,
                timeOrDateLabel = "12:10",
                dateGroupLabel = "今天",
                isToday = true,
                inCurrentMonth = true,
            ),
            TransactionRecord(
                id = "t3",
                title = "工资",
                kind = DomainTransactionKind.INCOME,
                categoryId = "cat_salary",
                categoryName = "工资",
                statsGroup = "工资收入",
                glyphKey = "DOLLAR_INCOME",
                toneKey = "PRIMARY_CONTAINER",
                accountId = "a3",
                accountName = "招行",
                eventId = "ev_default",
                amountCents = 100_000L,
                timeOrDateLabel = "13:00",
                dateGroupLabel = "今天",
                isToday = true,
                inCurrentMonth = true,
            ),
        )
        val expenseTotal = txs.filter { it.kind == DomainTransactionKind.EXPENSE }.sumOf { it.amountCents }
        val incomeTotal = txs.filter { it.kind == DomainTransactionKind.INCOME }.sumOf { it.amountCents }
        assertEquals(3_500L, expenseTotal)
        assertEquals(100_000L, incomeTotal)
    }
}
