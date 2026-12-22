package com.centlore.domain.repository

import com.centlore.domain.model.AccountRecord
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.LifeEventRecord
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.model.TransactionDetailAggregate
import com.centlore.domain.model.TransactionItemRecord
import com.centlore.domain.model.TransactionRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface LedgerDataRepository {
    // 表 1：账户余额
    fun observeAccounts(): Flow<List<AccountRecord>>
    suspend fun upsertAccount(account: AccountRecord)
    suspend fun updateAccountBalance(accountId: String, newBalanceCents: Long)
    suspend fun reorderAccounts(orderedIds: List<String>)
    suspend fun deleteAccount(accountId: String)

    // 表 2：用户专属事件
    fun observeEvents(): Flow<List<LifeEventRecord>>
    suspend fun upsertEvent(event: LifeEventRecord)
    suspend fun updateDefaultEventName(name: String)

    // 表 3：预置与自定义分类
    fun observeCategories(includeArchived: Boolean = false): Flow<List<CategoryRecord>>
    suspend fun upsertCategory(category: CategoryRecord)
    suspend fun setCategoryArchived(categoryId: String, archived: Boolean)

    // 表 4 + 表 5 + 表 6：主账单、点单明细与关联图片
    fun observeTransactions(): Flow<List<TransactionRecord>>
    fun observeTransactionsByEvent(eventId: String): Flow<List<TransactionRecord>>
    fun observeTransactionDetail(transactionId: String): Flow<TransactionDetailAggregate?>
    fun observeAllTransactionItems(): Flow<List<TransactionItemRecord>> = flowOf(emptyList())
    fun observeTransactionItems(transactionId: String): Flow<List<TransactionItemRecord>>
    fun observeAllTransactionAttachments(): Flow<List<TransactionAttachmentRecord>> = flowOf(emptyList())
    fun observeTransactionAttachments(transactionId: String): Flow<List<TransactionAttachmentRecord>>

    suspend fun recordTransactionWithBalanceUpdate(
        tx: TransactionRecord,
        items: List<TransactionItemRecord> = emptyList(),
        attachments: List<TransactionAttachmentRecord> = emptyList(),
    )

    suspend fun recordTransferWithBalanceUpdate(
        tx: TransactionRecord,
        fromAccountId: String,
        toAccountId: String,
        attachments: List<TransactionAttachmentRecord> = emptyList(),
    )

    suspend fun replaceTransactionItems(
        transactionId: String,
        items: List<TransactionItemRecord>,
    )

    suspend fun addTransactionAttachment(attachment: TransactionAttachmentRecord)
    suspend fun deleteTransactionAttachment(attachmentId: String)
    suspend fun deleteTransactionWithBalanceRollback(txId: String)

    suspend fun seedInitialDataIfEmpty()
}
