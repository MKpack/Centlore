package com.centlore.data.repository

import androidx.room.withTransaction
import com.centlore.data.local.db.CentloreDatabase
import com.centlore.data.local.db.entity.toDomain
import com.centlore.data.local.db.entity.toEntity
import com.centlore.data.local.db.seed.InitialLedgerSeedData
import com.centlore.domain.model.AccountRecord
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.LifeEventRecord
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.model.TransactionDetailAggregate
import com.centlore.domain.model.TransactionItemRecord
import com.centlore.domain.model.TransactionRecord
import com.centlore.domain.repository.LedgerDataRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

internal class RoomLedgerDataRepository(
    private val database: CentloreDatabase,
) : LedgerDataRepository {

    private val accountDao = database.accountDao()
    private val eventDao = database.lifeEventDao()
    private val categoryDao = database.categoryDao()
    private val txDao = database.transactionDao()
    private val itemDao = database.transactionItemDao()
    private val attachmentDao = database.transactionAttachmentDao()

    override fun observeAccounts(): Flow<List<AccountRecord>> =
        accountDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun upsertAccount(account: AccountRecord) {
        accountDao.upsert(account.toEntity())
    }

    override suspend fun updateAccountBalance(accountId: String, newBalanceCents: Long) {
        accountDao.updateBalance(accountId, newBalanceCents)
    }

    override suspend fun reorderAccounts(orderedIds: List<String>) {
        database.withTransaction {
            orderedIds.forEachIndexed { index, accountId ->
                accountDao.updateSortOrder(accountId, index)
            }
        }
    }

    override suspend fun deleteAccount(accountId: String) {
        accountDao.deleteById(accountId)
    }

    override fun observeEvents(): Flow<List<LifeEventRecord>> =
        eventDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun upsertEvent(event: LifeEventRecord) {
        eventDao.upsert(event.toEntity())
    }

    override suspend fun updateDefaultEventName(name: String) {
        val normalized = name.trim().ifEmpty { "我的日常" }
        eventDao.updateDefaultEventName(normalized)
    }

    override fun observeCategories(includeArchived: Boolean): Flow<List<CategoryRecord>> {
        val source = if (includeArchived) categoryDao.observeAll() else categoryDao.observeActive()
        return source.map { list -> list.map { it.toDomain() } }
    }

    override suspend fun upsertCategory(category: CategoryRecord) {
        categoryDao.upsert(category.toEntity())
    }

    override suspend fun setCategoryArchived(categoryId: String, archived: Boolean) {
        categoryDao.setArchived(categoryId, archived)
    }

    override fun observeTransactions(): Flow<List<TransactionRecord>> =
        txDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeTransactionsByEvent(eventId: String): Flow<List<TransactionRecord>> =
        txDao.observeByEvent(eventId).map { list -> list.map { it.toDomain() } }

    override fun observeTransactionDetail(transactionId: String): Flow<TransactionDetailAggregate?> =
        combine(
            txDao.observeAll().map { list -> list.firstOrNull { it.id == transactionId }?.toDomain() },
            observeTransactionItems(transactionId),
            observeTransactionAttachments(transactionId),
        ) { tx, items, attachments ->
            tx?.let { TransactionDetailAggregate(it, items, attachments) }
        }

    override fun observeTransactionItems(transactionId: String): Flow<List<TransactionItemRecord>> =
        itemDao.observeByTransaction(transactionId).map { list -> list.map { it.toDomain() } }

    override fun observeTransactionAttachments(transactionId: String): Flow<List<TransactionAttachmentRecord>> =
        attachmentDao.observeByTransaction(transactionId).map { list -> list.map { it.toDomain() } }

    // 原子事务：同时写入主账单（表4）、点单明细（表5）、关联图片（表6）并更新账户余额（表1）
    override suspend fun recordTransactionWithBalanceUpdate(
        tx: TransactionRecord,
        items: List<TransactionItemRecord>,
        attachments: List<TransactionAttachmentRecord>,
    ) {
        database.withTransaction {
            txDao.insert(tx.toEntity())
            if (items.isNotEmpty()) {
                itemDao.insertAll(items.map { it.toEntity() })
            }
            if (attachments.isNotEmpty()) {
                attachmentDao.insertAll(attachments.map { it.toEntity() })
            }
            if (tx.accountId.isNotBlank()) {
                val delta = when (tx.kind) {
                    DomainTransactionKind.EXPENSE -> -tx.amountCents
                    DomainTransactionKind.INCOME -> tx.amountCents
                }
                accountDao.adjustBalance(tx.accountId, delta)
            }
        }
    }

    // 原子事务：账户间转账（转出扣减 + 转入增加 + 写入主账单与附件）
    override suspend fun recordTransferWithBalanceUpdate(
        tx: TransactionRecord,
        fromAccountId: String,
        toAccountId: String,
        attachments: List<TransactionAttachmentRecord>,
    ) {
        database.withTransaction {
            txDao.insert(tx.toEntity())
            if (attachments.isNotEmpty()) {
                attachmentDao.insertAll(attachments.map { it.toEntity() })
            }
            if (fromAccountId.isNotBlank()) {
                accountDao.adjustBalance(fromAccountId, -tx.amountCents)
            }
            if (toAccountId.isNotBlank() && toAccountId != fromAccountId) {
                accountDao.adjustBalance(toAccountId, tx.amountCents)
            }
        }
    }

    override suspend fun replaceTransactionItems(
        transactionId: String,
        items: List<TransactionItemRecord>,
    ) {
        database.withTransaction {
            itemDao.deleteByTransaction(transactionId)
            if (items.isNotEmpty()) {
                itemDao.insertAll(items.map { it.copy(transactionId = transactionId).toEntity() })
            }
        }
    }

    override suspend fun addTransactionAttachment(attachment: TransactionAttachmentRecord) {
        attachmentDao.insert(attachment.toEntity())
    }

    override suspend fun deleteTransactionAttachment(attachmentId: String) {
        attachmentDao.deleteById(attachmentId)
    }

    // 原子事务：删除主账单（表5/表6外键级联自动删除）并回滚原账户余额（表1）
    override suspend fun deleteTransactionWithBalanceRollback(txId: String) {
        database.withTransaction {
            val existing = txDao.getById(txId) ?: return@withTransaction
            txDao.deleteById(txId)
            val accountId = existing.accountId ?: return@withTransaction
            val rollbackDelta = if (existing.kind == DomainTransactionKind.INCOME.name) {
                -existing.amountCents
            } else {
                existing.amountCents
            }
            accountDao.adjustBalance(accountId, rollbackDelta)
        }
    }

    override suspend fun seedInitialDataIfEmpty() {
        database.withTransaction {
            if (accountDao.count() == 0) {
                accountDao.upsertAll(InitialLedgerSeedData.accounts())
            }
            if (eventDao.count() < 5) {
                eventDao.upsertAll(InitialLedgerSeedData.events())
            }
            val existingCategoryIds = categoryDao.getAllIds().toSet()
            val seedCategories = InitialLedgerSeedData.categories()
            val missingCategories = seedCategories.filterNot { it.id in existingCategoryIds }
            if (missingCategories.isNotEmpty()) {
                categoryDao.upsertAll(missingCategories)
            }
            // 原地无损升级既有预置一级大类的图标与名称（不触发 SQLite REPLACE 外键级联，也不覆盖用户对细项贴纸的编辑/删除状态）
            seedCategories
                .filter { it.parentId == null && it.id in existingCategoryIds }
                .forEach { preset ->
                    categoryDao.syncPresetLevel1Meta(
                        id = preset.id,
                        name = preset.name,
                        statsGroup = preset.statsGroup,
                        glyphKey = preset.glyphKey,
                        toneKey = preset.toneKey,
                        sortOrder = preset.sortOrder,
                    )
                }
            // 归档移除非日常必需或与「生活事件」语义重叠的旧预置项（旅行/休闲/更多）
            listOf("cat_other", "cat_travel", "cat_hobby").forEach { deprecatedId ->
                if (deprecatedId in existingCategoryIds) {
                    categoryDao.setArchived(deprecatedId, archived = true)
                }
            }
            if (txDao.count() < 20) {
                txDao.insertAll(InitialLedgerSeedData.transactions())
            }
            if (itemDao.count() == 0) {
                itemDao.insertAll(InitialLedgerSeedData.transactionItems())
            }
        }
    }
}
