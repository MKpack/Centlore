package com.centlore.data.repository

import androidx.room.withTransaction
import com.centlore.data.local.db.CentloreDatabase
import com.centlore.data.local.db.entity.toDomain
import com.centlore.data.local.db.entity.toEntity
import com.centlore.data.local.db.seed.InitialLedgerSeedData
import com.centlore.domain.model.AccountRecord
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.CustomEventIconRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.LifeEventRecord
import com.centlore.domain.model.MerchantProductRecord
import com.centlore.domain.model.QuickTemplateRecord
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.model.TransactionDetailAggregate
import com.centlore.domain.model.TransactionItemRecord
import com.centlore.domain.model.TransactionRecord
import com.centlore.domain.repository.LedgerDataRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

internal class RoomLedgerDataRepository(
    private val database: CentloreDatabase,
) : LedgerDataRepository {

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val accountDao = database.accountDao()
    private val eventDao = database.lifeEventDao()
    private val categoryDao = database.categoryDao()
    private val txDao = database.transactionDao()
    private val itemDao = database.transactionItemDao()
    private val attachmentDao = database.transactionAttachmentDao()
    private val productDao = database.merchantProductDao()
    private val templateDao = database.quickTemplateDao()
    private val eventIconDao = database.customEventIconDao()

    private val _accountsLoaded = MutableStateFlow(false)
    private val _eventsLoaded = MutableStateFlow(false)
    private val _transactionsLoaded = MutableStateFlow(false)

    // :data 层内部维护 9 张核心表的热 StateFlow 缓存，对外暴露标准 :domain Flow 接口，同时消除页面切换首帧闪空态
    private val accountsState: StateFlow<List<AccountRecord>> =
        accountDao.observeAll().map { list ->
            list.map { it.toDomain() }.also { _accountsLoaded.value = true }
        }.stateIn(repoScope, SharingStarted.Eagerly, emptyList())

    private val eventsState: StateFlow<List<LifeEventRecord>> =
        eventDao.observeAll().map { list ->
            list.map { it.toDomain() }.also { _eventsLoaded.value = true }
        }.stateIn(repoScope, SharingStarted.Eagerly, emptyList())

    private val activeCategoriesState: StateFlow<List<CategoryRecord>> =
        categoryDao.observeActive().map { list -> list.map { it.toDomain() } }
            .stateIn(repoScope, SharingStarted.Eagerly, emptyList())

    private val allCategoriesState: StateFlow<List<CategoryRecord>> =
        categoryDao.observeAll().map { list -> list.map { it.toDomain() } }
            .stateIn(repoScope, SharingStarted.Eagerly, emptyList())

    private val transactionsState: StateFlow<List<TransactionRecord>> =
        txDao.observeAll().map { list ->
            list.map { it.toDomain() }.also { _transactionsLoaded.value = true }
        }.stateIn(repoScope, SharingStarted.Eagerly, emptyList())

    private val allItemsState: StateFlow<List<TransactionItemRecord>> =
        itemDao.observeAll().map { list -> list.map { it.toDomain() } }
            .stateIn(repoScope, SharingStarted.Eagerly, emptyList())

    private val allAttachmentsState: StateFlow<List<TransactionAttachmentRecord>> =
        attachmentDao.observeAll().map { list -> list.map { it.toDomain() } }
            .stateIn(repoScope, SharingStarted.Eagerly, emptyList())

    private val activeProductsState: StateFlow<List<MerchantProductRecord>> =
        productDao.observeAllActive().map { list -> list.map { it.toDomain() } }
            .stateIn(repoScope, SharingStarted.Eagerly, emptyList())

    private val allProductsState: StateFlow<List<MerchantProductRecord>> =
        productDao.observeAll().map { list -> list.map { it.toDomain() } }
            .stateIn(repoScope, SharingStarted.Eagerly, emptyList())

    private val quickTemplatesState: StateFlow<List<QuickTemplateRecord>> =
        templateDao.observeAll().map { list -> list.map { it.toDomain() } }
            .stateIn(repoScope, SharingStarted.Eagerly, emptyList())

    private val customEventIconsState: StateFlow<List<CustomEventIconRecord>> =
        eventIconDao.observeAll().map { list -> list.map { it.toDomain() } }
            .stateIn(repoScope, SharingStarted.Eagerly, emptyList())

    override fun observeDatabaseLoaded(): Flow<Boolean> =
        combine(_accountsLoaded, _eventsLoaded, _transactionsLoaded) { a, e, t -> a && e && t }

    override fun observeAccounts(): Flow<List<AccountRecord>> = accountsState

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

    override fun observeEvents(): Flow<List<LifeEventRecord>> = eventsState

    override suspend fun upsertEvent(event: LifeEventRecord) {
        eventDao.upsert(event.toEntity())
    }

    override suspend fun updateDefaultEventName(name: String) {
        val normalized = name.trim().ifEmpty { "我的日常" }
        eventDao.updateDefaultEventName(normalized)
    }

    override fun observeCategories(includeArchived: Boolean): Flow<List<CategoryRecord>> =
        if (includeArchived) allCategoriesState else activeCategoriesState

    override suspend fun upsertCategory(category: CategoryRecord) {
        categoryDao.upsert(category.toEntity())
    }

    override suspend fun setCategoryArchived(categoryId: String, archived: Boolean) {
        categoryDao.setArchived(categoryId, archived)
    }

    override fun observeTransactions(): Flow<List<TransactionRecord>> = transactionsState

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

    override fun observeAllTransactionItems(): Flow<List<TransactionItemRecord>> = allItemsState

    override fun observeTransactionItems(transactionId: String): Flow<List<TransactionItemRecord>> =
        itemDao.observeByTransaction(transactionId).map { list -> list.map { it.toDomain() } }

    override fun observeAllTransactionAttachments(): Flow<List<TransactionAttachmentRecord>> = allAttachmentsState

    override fun observeTransactionAttachments(transactionId: String): Flow<List<TransactionAttachmentRecord>> =
        attachmentDao.observeByTransaction(transactionId).map { list -> list.map { it.toDomain() } }

    // 表 7：门店商品 / 个人常点菜单库
    override fun observeAllMerchantProducts(includeArchived: Boolean): Flow<List<MerchantProductRecord>> =
        if (includeArchived) allProductsState else activeProductsState

    override fun observeMerchantProducts(merchantCategoryId: String): Flow<List<MerchantProductRecord>> =
        productDao.observeByMerchant(merchantCategoryId).map { list -> list.map { it.toDomain() } }

    override suspend fun upsertMerchantProduct(product: MerchantProductRecord) {
        productDao.upsert(product.toEntity())
    }

    override suspend fun incrementMerchantProductUsage(productIds: List<String>, usedAtEpochMs: Long) {
        val distinct = productIds.filter { it.isNotBlank() }.distinct()
        if (distinct.isEmpty()) return
        database.withTransaction {
            distinct.forEach { pid ->
                productDao.incrementUsage(pid, usedAtEpochMs)
            }
        }
    }

    override suspend fun setMerchantProductArchived(productId: String, archived: Boolean) {
        productDao.setArchived(productId, archived)
    }

    override suspend fun deleteMerchantProduct(productId: String) {
        productDao.deleteById(productId)
    }

    // 表 8：快捷记账模板
    override fun observeQuickTemplates(): Flow<List<QuickTemplateRecord>> = quickTemplatesState

    override suspend fun upsertQuickTemplate(template: QuickTemplateRecord) {
        templateDao.upsert(template.toEntity())
    }

    override suspend fun deleteQuickTemplate(templateId: String) {
        templateDao.deleteById(templateId)
    }

    // 表 9：自定义事件图标
    override fun observeCustomEventIcons(): Flow<List<CustomEventIconRecord>> = customEventIconsState

    override suspend fun upsertCustomEventIcon(icon: CustomEventIconRecord) {
        eventIconDao.upsert(icon.toEntity())
    }

    override suspend fun deleteCustomEventIcon(iconId: String) {
        eventIconDao.deleteById(iconId)
    }

    // 原子事务：同时写入主账单（表4）、点单/购物明细（表5）、关联图片（表6），递增门店商品点单频次并更新账户余额（表1）
    override suspend fun recordTransactionWithBalanceUpdate(
        tx: TransactionRecord,
        items: List<TransactionItemRecord>,
        attachments: List<TransactionAttachmentRecord>,
    ) {
        database.withTransaction {
            txDao.insert(tx.toEntity())
            if (items.isNotEmpty()) {
                itemDao.insertAll(items.map { it.toEntity() })
                val usedProductIds = items.mapNotNull { it.productId?.takeIf { id -> id.isNotBlank() } }.distinct()
                val usedAt = tx.timestampEpochMs.takeIf { it > 0L } ?: System.currentTimeMillis()
                usedProductIds.forEach { pid ->
                    productDao.incrementUsage(pid, usedAt)
                }
            }
            if (attachments.isNotEmpty()) {
                attachmentDao.insertAll(attachments.map { it.toEntity() })
            }
            if (tx.accountId.isNotBlank()) {
                val delta = when (tx.kind) {
                    DomainTransactionKind.EXPENSE -> -tx.amountCents
                    DomainTransactionKind.INCOME -> tx.amountCents
                    DomainTransactionKind.TRANSFER -> 0L
                }
                if (delta != 0L) {
                    accountDao.adjustBalance(tx.accountId, delta)
                }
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

    override suspend fun updateTransactionDetailsWithBalanceAdjust(
        txId: String,
        newAmountCents: Long,
        newNote: String,
        newAttachments: List<TransactionAttachmentRecord>,
    ) {
        if (txId.isBlank() || newAmountCents <= 0L) return
        database.withTransaction {
            val existing = txDao.getById(txId) ?: return@withTransaction
            val cleanedNote = newNote.trim()
            val newTitle = cleanedNote.ifEmpty { existing.categoryName }
            txDao.updateAmountAndNote(
                txId = txId,
                amountCents = newAmountCents,
                note = cleanedNote,
                title = newTitle,
            )

            val amountDiff = newAmountCents - existing.amountCents
            if (amountDiff != 0L) {
                val isTransfer = existing.kind == DomainTransactionKind.TRANSFER.name ||
                    existing.categoryName == "转账" ||
                    existing.statsGroup == "账户转账" ||
                    !existing.targetAccountId.isNullOrBlank()
                if (isTransfer) {
                    existing.accountId?.takeIf { it.isNotBlank() }?.let { fromId ->
                        accountDao.adjustBalance(fromId, -amountDiff)
                    }
                    existing.targetAccountId?.takeIf { it.isNotBlank() && it != existing.accountId }?.let { toId ->
                        accountDao.adjustBalance(toId, amountDiff)
                    }
                } else {
                    existing.accountId?.takeIf { it.isNotBlank() }?.let { accId ->
                        val delta = if (existing.kind == DomainTransactionKind.INCOME.name) {
                            amountDiff
                        } else {
                            -amountDiff
                        }
                        if (delta != 0L) {
                            accountDao.adjustBalance(accId, delta)
                        }
                    }
                }
            }

            if (newAttachments.isNotEmpty()) {
                val existingCount = allAttachmentsState.value.count { it.transactionId == txId }
                val entities = newAttachments.mapIndexed { idx, att ->
                    att.copy(
                        transactionId = txId,
                        sortOrder = existingCount + idx,
                    ).toEntity()
                }
                attachmentDao.insertAll(entities)
            }
        }
    }

    override suspend fun addTransactionAttachment(attachment: TransactionAttachmentRecord) {
        attachmentDao.insert(attachment.toEntity())
    }

    override suspend fun deleteTransactionAttachment(attachmentId: String) {
        attachmentDao.deleteById(attachmentId)
    }

    // 原子事务：删除主账单（表5/表6外键级联自动删除）并回滚原账户余额（表1）；转账同步回滚转出与转入双方余额
    override suspend fun deleteTransactionWithBalanceRollback(txId: String) {
        database.withTransaction {
            val existing = txDao.getById(txId) ?: return@withTransaction
            txDao.deleteById(txId)
            val isTransfer = existing.kind == DomainTransactionKind.TRANSFER.name ||
                existing.categoryName == "转账" ||
                existing.statsGroup == "账户转账" ||
                !existing.targetAccountId.isNullOrBlank()
            if (isTransfer) {
                existing.accountId?.takeIf { it.isNotBlank() }?.let { fromId ->
                    accountDao.adjustBalance(fromId, existing.amountCents)
                }
                existing.targetAccountId?.takeIf { it.isNotBlank() && it != existing.accountId }?.let { toId ->
                    accountDao.adjustBalance(toId, -existing.amountCents)
                }
            } else {
                val accountId = existing.accountId ?: return@withTransaction
                val rollbackDelta = if (existing.kind == DomainTransactionKind.INCOME.name) {
                    -existing.amountCents
                } else {
                    existing.amountCents
                }
                accountDao.adjustBalance(accountId, rollbackDelta)
            }
        }
    }

    override suspend fun seedInitialDataIfEmpty() {
        database.withTransaction {
            // 仅在尚未登录的首次初始化阶段执行一次预置分类与预置门店招牌商品写入；
            // 不预先插入默认日常事件（由用户在首登引导完成时创建），已登录后绝不覆盖或重新补插
            if (categoryDao.getAllIds().isEmpty()) {
                categoryDao.upsertAll(InitialLedgerSeedData.categories())
                if (productDao.count() == 0) {
                    productDao.upsertAll(InitialLedgerSeedData.merchantProducts())
                }
            }
        }
    }
}
