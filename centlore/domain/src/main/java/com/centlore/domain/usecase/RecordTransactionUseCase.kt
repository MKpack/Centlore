package com.centlore.domain.usecase

import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.model.TransactionItemRecord
import com.centlore.domain.model.TransactionRecord
import com.centlore.domain.repository.LedgerDataRepository

class RecordTransactionUseCase(
    private val ledgerRepository: LedgerDataRepository,
) {
    suspend operator fun invoke(
        tx: TransactionRecord,
        items: List<TransactionItemRecord> = emptyList(),
        attachments: List<TransactionAttachmentRecord> = emptyList(),
    ): Result<Unit> {
        if (tx.amountCents <= 0L) {
            return Result.failure(IllegalArgumentException("金额必须大于 0"))
        }
        val normalizedTitle = tx.title.trim().ifEmpty { tx.categoryName }
        val normalizedGroup = tx.statsGroup.ifBlank {
            when {
                tx.kind == DomainTransactionKind.TRANSFER -> "账户转账"
                tx.kind == DomainTransactionKind.INCOME -> "工资收入"
                tx.categoryName == "餐饮" -> "餐饮美食"
                tx.categoryName in setOf("购物", "娱乐", "人情", "更多") -> "日常购物"
                tx.categoryName in setOf("交通", "通勤") -> "交通出行"
                else -> "居住生活"
            }
        }
        val normalizedItems = items
            .filter { it.name.isNotBlank() && it.quantity > 0 && it.unitPriceCents >= 0L }
            .mapIndexed { idx, item ->
                item.copy(
                    transactionId = tx.id,
                    name = item.name.trim(),
                    subtotalCents = if (item.subtotalCents > 0L) {
                        item.subtotalCents
                    } else {
                        item.unitPriceCents * item.quantity
                    },
                    sortOrder = idx,
                )
            }
        val normalizedAttachments = attachments
            .filter { it.relativePath.isNotBlank() }
            .mapIndexed { idx, att ->
                att.copy(
                    transactionId = tx.id,
                    relativePath = att.relativePath.trim(),
                    caption = att.caption.trim(),
                    sortOrder = idx,
                )
            }

        ledgerRepository.recordTransactionWithBalanceUpdate(
            tx = tx.copy(
                title = normalizedTitle,
                statsGroup = normalizedGroup,
                note = tx.note.trim(),
            ),
            items = normalizedItems,
            attachments = normalizedAttachments,
        )
        return Result.success(Unit)
    }
}
