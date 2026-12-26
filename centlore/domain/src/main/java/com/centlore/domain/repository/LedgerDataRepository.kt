package com.centlore.domain.repository

import com.centlore.domain.model.AccountRecord
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.CustomEventIconRecord
import com.centlore.domain.model.LifeEventRecord
import com.centlore.domain.model.MerchantProductRecord
import com.centlore.domain.model.QuickTemplateRecord
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.model.TransactionDetailAggregate
import com.centlore.domain.model.TransactionItemRecord
import com.centlore.domain.model.TransactionRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface LedgerDataRepository {
    fun observeDatabaseLoaded(): Flow<Boolean> = flowOf(true)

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

    // 表 3：预置与自定义分类（含一级大类、二级通称与二级门店/品牌）
    fun observeCategories(includeArchived: Boolean = false): Flow<List<CategoryRecord>>
    suspend fun upsertCategory(category: CategoryRecord)
    suspend fun setCategoryArchived(categoryId: String, archived: Boolean)

    // 表 4 + 表 5 + 表 6：主账单、点单/购物明细与关联图片
    fun observeTransactions(): Flow<List<TransactionRecord>>
    fun observeTransactionsByEvent(eventId: String): Flow<List<TransactionRecord>>
    fun observeTransactionDetail(transactionId: String): Flow<TransactionDetailAggregate?>
    fun observeAllTransactionItems(): Flow<List<TransactionItemRecord>> = flowOf(emptyList())
    fun observeTransactionItems(transactionId: String): Flow<List<TransactionItemRecord>>
    fun observeAllTransactionAttachments(): Flow<List<TransactionAttachmentRecord>> = flowOf(emptyList())
    fun observeTransactionAttachments(transactionId: String): Flow<List<TransactionAttachmentRecord>>

    // 表 7：门店商品 / 个人常点菜单库
    fun observeAllMerchantProducts(includeArchived: Boolean = false): Flow<List<MerchantProductRecord>> = flowOf(emptyList())
    fun observeMerchantProducts(merchantCategoryId: String): Flow<List<MerchantProductRecord>> = flowOf(emptyList())
    suspend fun upsertMerchantProduct(product: MerchantProductRecord) {}
    suspend fun incrementMerchantProductUsage(productIds: List<String>, usedAtEpochMs: Long) {}
    suspend fun setMerchantProductArchived(productId: String, archived: Boolean) {}
    suspend fun deleteMerchantProduct(productId: String) {}

    // 表 8：快捷记账模板
    fun observeQuickTemplates(): Flow<List<QuickTemplateRecord>> = flowOf(emptyList())
    suspend fun upsertQuickTemplate(template: QuickTemplateRecord) {}
    suspend fun deleteQuickTemplate(templateId: String) {}

    // 表 9：自定义事件图标
    fun observeCustomEventIcons(): Flow<List<CustomEventIconRecord>> = flowOf(emptyList())
    suspend fun upsertCustomEventIcon(icon: CustomEventIconRecord) {}
    suspend fun deleteCustomEventIcon(iconId: String) {}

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

    suspend fun updateTransactionDetailsWithBalanceAdjust(
        txId: String,
        newAmountCents: Long,
        newNote: String,
        newAttachments: List<TransactionAttachmentRecord> = emptyList(),
    )

    suspend fun addTransactionAttachment(attachment: TransactionAttachmentRecord)
    suspend fun deleteTransactionAttachment(attachmentId: String)
    suspend fun deleteTransactionWithBalanceRollback(txId: String)

    suspend fun seedInitialDataIfEmpty()
}
