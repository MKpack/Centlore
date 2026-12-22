package com.centlore.app.feature.ledger.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.model.Transaction
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.model.TransactionItemRecord
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TransactionDetailUiState(
    val transaction: Transaction? = null,
    val eventName: String = "我的日常",
    val items: List<TransactionItemRecord> = emptyList(),
    val attachments: List<TransactionAttachmentRecord> = emptyList(),
    val categories: List<CategoryRecord> = emptyList(),
    val currencyCode: String = "CNY",
)

class TransactionDetailViewModel(
    private val txId: String,
    private val repository: LedgerRepository = LedgerRepository,
) : ViewModel() {

    private fun composeState(
        snap: com.centlore.app.core.data.LedgerSnapshot,
        items: List<TransactionItemRecord>,
        attachments: List<TransactionAttachmentRecord>,
        cats: List<CategoryRecord>,
        currCode: String,
    ): TransactionDetailUiState {
        val tx = snap.transactions.firstOrNull { it.id == txId }
        val eventName = tx?.let { t ->
            snap.resolvedEvents.firstOrNull { it.id == t.eventId }?.name
        } ?: snap.defaultEventName
        return TransactionDetailUiState(
            transaction = tx,
            eventName = eventName,
            items = items,
            attachments = attachments,
            categories = cats,
            currencyCode = currCode,
        )
    }

    val uiState: StateFlow<TransactionDetailUiState> = combine(
        repository.snapshot,
        repository.observeTransactionItems(txId),
        repository.observeTransactionAttachments(txId),
        repository.categories,
        repository.currencyCode,
    ) { snap, items, attachments, cats, currCode ->
        composeState(snap, items, attachments, cats, currCode)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = run {
            val snap = repository.snapshot.value
            val tx = snap.transactions.firstOrNull { it.id == txId }
            val initialAttachments = repository.allTransactionAttachments.value.filter { it.transactionId == txId }
            composeState(
                snap = snap,
                items = tx?.items.orEmpty(),
                attachments = initialAttachments,
                cats = repository.categories.value,
                currCode = repository.currencyCode.value,
            )
        },
    )

    fun replaceItems(items: List<TransactionItemRecord>) {
        repository.replaceTransactionItems(txId, items)
    }

    fun deleteCurrentTransaction() {
        repository.deleteTransaction(txId)
    }
}
