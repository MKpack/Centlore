package com.centlore.domain.usecase

import com.centlore.domain.model.AccountRecord
import com.centlore.domain.repository.LedgerDataRepository
import kotlinx.coroutines.flow.first
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

class ManageAccountUseCase(
    private val ledgerDataRepository: LedgerDataRepository,
) {
    suspend fun addAccount(
        name: String,
        initialRawBalance: String,
        subtitle: String = "自定义账户",
        glyphKey: String = "BANK_HALL",
        toneKey: String = "PRIMARY_CONTAINER",
        isCreditCard: Boolean = false,
    ): String? {
        val trimmed = name.trim().take(16)
        if (trimmed.isEmpty()) return null
        val cleaned = initialRawBalance.filter { it.isDigit() || it == '.' || it == '-' }.take(14)
        val rawCents = parseDecimalToCents(cleaned)
        val cents = if (isCreditCard) -abs(rawCents) else abs(rawCents)
        val newId = "acc_${System.currentTimeMillis()}"
        val sortIdx = ledgerDataRepository.observeAccounts().first().size
        ledgerDataRepository.upsertAccount(
            AccountRecord(
                id = newId,
                name = trimmed,
                onboardingName = trimmed,
                subtitle = subtitle.trim().ifEmpty { "自定义账户" },
                glyphKey = glyphKey,
                toneKey = toneKey,
                balanceCents = cents,
                onboardingBalanceCents = cents,
                isCreditCard = isCreditCard,
                showInOnboarding = true,
                sortOrder = sortIdx,
            ),
        )
        return newId
    }

    suspend fun updateAccount(
        accountId: String,
        name: String,
        initialRawBalance: String,
        subtitle: String,
        glyphKey: String,
        toneKey: String,
        isCreditCard: Boolean = false,
    ) {
        val trimmed = name.trim().take(16)
        if (trimmed.isEmpty()) return
        val cleaned = initialRawBalance.filter { it.isDigit() || it == '.' || it == '-' }.take(14)
        val rawCents = parseDecimalToCents(cleaned)
        val cents = if (isCreditCard) -abs(rawCents) else abs(rawCents)
        val existingIdx = ledgerDataRepository.observeAccounts().first()
            .indexOfFirst { it.id == accountId }
            .coerceAtLeast(0)
        ledgerDataRepository.upsertAccount(
            AccountRecord(
                id = accountId,
                name = trimmed,
                onboardingName = trimmed,
                subtitle = subtitle.trim().ifEmpty { "自定义账户" },
                glyphKey = glyphKey,
                toneKey = toneKey,
                balanceCents = cents,
                onboardingBalanceCents = cents,
                isCreditCard = isCreditCard,
                showInOnboarding = true,
                sortOrder = existingIdx,
            ),
        )
    }

    suspend fun updateBalanceFromRawInput(accountId: String, rawInput: String) {
        val filtered = rawInput.filter { it.isDigit() || it == '.' || it == '-' }.take(14)
        ledgerDataRepository.updateAccountBalance(accountId, parseDecimalToCents(filtered))
    }

    suspend fun reorderAccounts(orderedIds: List<String>) {
        if (orderedIds.size <= 1) return
        ledgerDataRepository.reorderAccounts(orderedIds)
    }

    suspend fun deleteAccount(accountId: String) {
        ledgerDataRepository.deleteAccount(accountId)
    }

    companion object {
        fun parseDecimalToCents(raw: String): Long {
            val cleaned = raw.trim().replace(",", "")
            if (cleaned.isEmpty() || cleaned == "." || cleaned == "-" || cleaned == "-.") return 0L
            return runCatching {
                BigDecimal(cleaned).movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
            }.getOrDefault(0L)
        }
    }
}
