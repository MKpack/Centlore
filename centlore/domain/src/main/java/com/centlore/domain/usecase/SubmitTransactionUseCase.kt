package com.centlore.domain.usecase

import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.model.TransactionItemRecord
import com.centlore.domain.model.TransactionRecord
import com.centlore.domain.repository.LedgerDataRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

class SubmitTransactionUseCase(
    private val ledgerDataRepository: LedgerDataRepository,
    private val recordTransactionUseCase: RecordTransactionUseCase,
) {
    suspend fun submit(
        kind: DomainTransactionKind,
        isTransfer: Boolean = false,
        amountCents: Long,
        categoryName: String,
        glyphKey: String,
        toneKey: String,
        accountName: String,
        eventId: String,
        note: String,
        categoryId: String = "",
        statsGroup: String = "",
        accountId: String? = null,
        toAccountId: String? = null,
        toAccountName: String? = null,
        items: List<TransactionItemRecord> = emptyList(),
        attachments: List<TransactionAttachmentRecord> = emptyList(),
        stickerKind: String = "GLYPH",
        stickerValue: String = "",
    ): String {
        if (amountCents <= 0L) return ""
        val effectiveIsTransfer = isTransfer || kind == DomainTransactionKind.TRANSFER
        val effectiveKind = if (effectiveIsTransfer) DomainTransactionKind.TRANSFER else kind
        val accounts = ledgerDataRepository.observeAccounts().first()
        val matchedFrom = accountId?.let { id -> accounts.firstOrNull { it.id == id } }
            ?: accounts.firstOrNull { it.name == accountName || it.onboardingName == accountName }
        val matchedTo = toAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
        val resolvedFromId = matchedFrom?.id.orEmpty()
        val resolvedFromDisplay = matchedFrom?.let { acc ->
            if (acc.subtitle.isNotBlank()) "${acc.name} (${acc.subtitle})" else acc.name
        } ?: accountName.ifBlank { "未指定账户" }
        val resolvedAccountLabel = if (effectiveIsTransfer && matchedTo != null) {
            val toDisplay = if (matchedTo.subtitle.isNotBlank()) "${matchedTo.name} (${matchedTo.subtitle})" else matchedTo.name
            "$resolvedFromDisplay → $toDisplay"
        } else if (effectiveIsTransfer && !toAccountName.isNullOrBlank()) {
            "$resolvedFromDisplay → $toAccountName"
        } else {
            resolvedFromDisplay
        }

        val now = LocalDateTime.now()
        val timeLabel = now.format(DateTimeFormatter.ofPattern("HH:mm"))
        val dateGroupLabel = "今天 · ${now.monthValue}月${now.dayOfMonth}日"

        val resolvedCategoryName = if (effectiveIsTransfer) "转账" else categoryName
        val title = note.trim().ifEmpty { resolvedCategoryName }
        val allCats = ledgerDataRepository.observeCategories(includeArchived = false).first()
        val matchedCategory = when {
            effectiveIsTransfer -> null
            categoryId.isNotBlank() -> allCats.firstOrNull { it.id == categoryId }
            else -> null
        } ?: if (!effectiveIsTransfer && stickerKind != "GLYPH" && stickerValue.isNotBlank()) {
            allCats.firstOrNull { !it.isArchived && it.stickerValue == stickerValue }
        } else {
            null
        } ?: if (!effectiveIsTransfer) {
            allCats.firstOrNull { !it.isArchived && it.name == categoryName }
        } else {
            null
        }
        val matchedParentCategory = matchedCategory?.parentId
            ?.takeIf { it.isNotBlank() }
            ?.let { pid -> allCats.firstOrNull { it.id == pid } }

        val resolvedCategoryId = if (effectiveIsTransfer) {
            ""
        } else {
            matchedCategory?.id ?: when {
                categoryId.isNotBlank() -> categoryId
                effectiveKind == DomainTransactionKind.INCOME -> "cat_salary"
                categoryName == "餐饮" -> "cat_dining"
                categoryName in setOf("交通", "通勤") -> "cat_transit"
                categoryName == "购物" -> "cat_shopping"
                categoryName == "娱乐" -> "cat_leisure"
                categoryName in setOf("厨房物品", "厨余物品") -> "cat_kitchen"
                categoryName in setOf("生活用品", "居家") -> "cat_daily_goods"
                categoryName == "生活缴费" -> "cat_utilities"
                categoryName == "医疗" -> "cat_medical"
                categoryName == "人情" -> "cat_social"
                categoryName == "运动" -> "cat_fitness"
                categoryName == "数码" -> "cat_digital"
                else -> "cat_dining"
            }
        }
        val resolvedStatsGroup = if (effectiveIsTransfer) {
            "账户转账"
        } else {
            statsGroup.ifBlank {
                matchedCategory?.statsGroup?.takeIf { it.isNotBlank() }
                    ?: matchedParentCategory?.statsGroup?.takeIf { it.isNotBlank() }
                    ?: when {
                        effectiveKind == DomainTransactionKind.INCOME -> "工资收入"
                        else -> when (categoryName) {
                            "餐饮", "饮品", "零食" -> "餐饮美食"
                            "交通", "通勤", "旅行" -> "交通出行"
                            "厨房物品", "厨余物品" -> "厨房物品"
                            "生活用品", "居家" -> "生活用品"
                            "生活缴费" -> "生活缴费"
                            "娱乐" -> "休闲玩乐"
                            "医疗", "运动" -> "运动健康"
                            "人情" -> "人情往来"
                            else -> "日常购物"
                        }
                    }
            }
        }
        val txId = "tx_new_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
        val boundItems = items.mapIndexed { idx, item ->
            item.copy(
                id = item.id.ifBlank { "item_${UUID.randomUUID()}" },
                transactionId = txId,
                sortOrder = idx,
            )
        }
        val boundAttachments = attachments.mapIndexed { idx, att ->
            att.copy(transactionId = txId, sortOrder = idx)
        }
        val txRecord = TransactionRecord(
            id = txId,
            title = title,
            kind = effectiveKind,
            categoryId = resolvedCategoryId,
            categoryName = resolvedCategoryName,
            statsGroup = resolvedStatsGroup,
            glyphKey = glyphKey,
            toneKey = toneKey,
            accountId = resolvedFromId,
            accountName = resolvedAccountLabel,
            targetAccountId = if (effectiveIsTransfer) matchedTo?.id else null,
            eventId = eventId,
            amountCents = amountCents,
            timeOrDateLabel = timeLabel,
            dateGroupLabel = dateGroupLabel,
            isToday = true,
            inCurrentMonth = true,
            note = note.trim(),
            stickerKind = stickerKind,
            stickerValue = stickerValue,
        )
        if (effectiveIsTransfer && matchedTo != null) {
            ledgerDataRepository.recordTransferWithBalanceUpdate(
                tx = txRecord,
                fromAccountId = resolvedFromId,
                toAccountId = matchedTo.id,
                attachments = boundAttachments,
            )
        } else {
            recordTransactionUseCase(
                tx = txRecord,
                items = boundItems,
                attachments = boundAttachments,
            )
        }
        return txId
    }

    suspend fun replaceTransactionItems(txId: String, items: List<TransactionItemRecord>) {
        if (txId.isBlank()) return
        val bound = items.mapIndexed { idx, item ->
            item.copy(
                id = item.id.ifBlank { "item_${UUID.randomUUID()}" },
                transactionId = txId,
                sortOrder = idx,
            )
        }
        ledgerDataRepository.replaceTransactionItems(txId, bound)
    }

    suspend fun updateTransactionDetails(
        txId: String,
        newAmountCents: Long,
        newNote: String,
        newAttachments: List<TransactionAttachmentRecord> = emptyList(),
    ) {
        if (txId.isBlank() || newAmountCents <= 0L) return
        ledgerDataRepository.updateTransactionDetailsWithBalanceAdjust(
            txId = txId,
            newAmountCents = newAmountCents,
            newNote = newNote,
            newAttachments = newAttachments,
        )
    }

    suspend fun deleteTransaction(txId: String) {
        if (txId.isBlank()) return
        ledgerDataRepository.deleteTransactionWithBalanceRollback(txId)
    }
}
