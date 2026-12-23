package com.centlore.app.feature.ledger.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.data.CentloreLedgerStore
import com.centlore.app.core.data.CentloreLocalMediaStore
import com.centlore.app.core.data.LedgerSnapshot
import com.centlore.app.core.model.Transaction
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.model.TransactionItemRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class TransactionDetailUiState(
    val transaction: Transaction? = null,
    val eventName: String = "我的日常",
    val items: List<TransactionItemRecord> = emptyList(),
    val attachments: List<TransactionAttachmentRecord> = emptyList(),
    val categories: List<CategoryRecord> = emptyList(),
    val currencyCode: String = "CNY",
)

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val store: CentloreLedgerStore,
    private val mediaStore: CentloreLocalMediaStore,
) : ViewModel() {

    private val txId: String = savedStateHandle["txId"] ?: ""

    private fun composeState(
        snap: LedgerSnapshot,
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
        store.snapshot,
        store.observeTransactionItems(txId),
        store.observeTransactionAttachments(txId),
        store.categories,
        store.currencyCode,
    ) { snap, items, attachments, cats, currCode ->
        composeState(snap, items, attachments, cats, currCode)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = run {
            val snap = store.snapshot.value
            val tx = snap.transactions.firstOrNull { it.id == txId }
            val initialAttachments = store.allTransactionAttachments.value.filter { it.transactionId == txId }
            composeState(
                snap = snap,
                items = tx?.items.orEmpty(),
                attachments = initialAttachments,
                cats = store.categories.value,
                currCode = store.currencyCode.value,
            )
        },
    )

    fun replaceItems(items: List<TransactionItemRecord>) {
        store.replaceTransactionItems(txId, items)
    }

    suspend fun replaceItemsSuspend(items: List<TransactionItemRecord>) {
        store.replaceTransactionItemsSuspend(txId, items)
    }

    fun deleteTransactionAttachment(attachmentId: String, relativePath: String?) {
        mediaStore.deleteTransactionAttachment(attachmentId, relativePath)
    }

    fun deleteCurrentTransaction() {
        store.deleteTransaction(txId)
    }
}
