package com.centlore.app.feature.ledger.detail

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.model.LedgerSnapshot
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.observeLocalized
import com.centlore.app.core.model.toUiSnapshot
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.MediaPersistInput
import com.centlore.domain.model.MerchantProductRecord
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.model.TransactionItemRecord
import com.centlore.domain.repository.LedgerDataRepository
import com.centlore.domain.repository.MediaRepository
import com.centlore.domain.usecase.ManageCategoryAndProductUseCase
import com.centlore.domain.usecase.ObserveLedgerDomainSnapshotUseCase
import com.centlore.domain.usecase.SubmitTransactionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TransactionDetailUiState(
    val transaction: Transaction? = null,
    val eventName: String = "我的日常",
    val items: List<TransactionItemRecord> = emptyList(),
    val attachments: List<TransactionAttachmentRecord> = emptyList(),
    val categories: List<CategoryRecord> = emptyList(),
    val merchantProducts: List<MerchantProductRecord> = emptyList(),
    val currencyCode: String = "CNY",
)

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeLedgerDomainSnapshot: ObserveLedgerDomainSnapshotUseCase,
    ledgerDataRepository: LedgerDataRepository,
    private val mediaRepository: MediaRepository,
    private val submitTransactionUseCase: SubmitTransactionUseCase,
    private val manageCategoryAndProductUseCase: ManageCategoryAndProductUseCase,
) : ViewModel() {

    private val txId: String = savedStateHandle["txId"] ?: ""
    private val initialDomain = observeLedgerDomainSnapshot.currentSnapshotOrDefault()

    private fun composeState(
        snap: LedgerSnapshot,
        items: List<TransactionItemRecord>,
        attachments: List<TransactionAttachmentRecord>,
        cats: List<CategoryRecord>,
        allMerchantProducts: List<MerchantProductRecord>,
        currCode: String,
    ): TransactionDetailUiState {
        val tx = snap.transactions.firstOrNull { it.id == txId }
        val eventName = tx?.let { t ->
            snap.resolvedEvents.firstOrNull { it.id == t.eventId }?.name
        } ?: snap.defaultEventName
        val scopedMerchantProducts = tx?.categoryId?.takeIf { it.isNotBlank() }?.let { cid ->
            allMerchantProducts.filter { !it.isArchived && it.merchantCategoryId == cid }
        }.orEmpty()
        return TransactionDetailUiState(
            transaction = tx,
            eventName = eventName,
            items = items,
            attachments = attachments,
            categories = cats,
            merchantProducts = scopedMerchantProducts,
            currencyCode = currCode,
        )
    }

    val uiState: StateFlow<TransactionDetailUiState> = combine(
        observeLedgerDomainSnapshot.observeLocalized(),
        ledgerDataRepository.observeTransactionItems(txId),
        ledgerDataRepository.observeTransactionAttachments(txId),
    ) { domainSnap, items, attachments ->
        composeState(
            snap = domainSnap.toUiSnapshot(),
            items = items,
            attachments = attachments,
            cats = domainSnap.categories,
            allMerchantProducts = domainSnap.merchantProducts,
            currCode = domainSnap.userProfile.currencyCode,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = run {
            val snap = initialDomain.toUiSnapshot()
            val tx = snap.transactions.firstOrNull { it.id == txId }
            val initialAttachments = initialDomain.allAttachments.filter { it.transactionId == txId }
            composeState(
                snap = snap,
                items = tx?.items.orEmpty(),
                attachments = initialAttachments,
                cats = initialDomain.categories,
                allMerchantProducts = initialDomain.merchantProducts,
                currCode = initialDomain.userProfile.currencyCode,
            )
        },
    )

    fun createPrivateCameraCaptureUri(): Uri? =
        mediaRepository.createPrivateCameraCaptureTarget()?.let { Uri.parse(it.contentUriString) }

    suspend fun extractCaptureEpochMs(uri: Uri, isVideo: Boolean): Long =
        mediaRepository.extractCaptureEpochMs(uri.toString(), isVideo)

    fun saveTransactionEdits(
        newAmountCents: Long,
        newNote: String,
        updatedItems: List<TransactionItemRecord>?,
        addedMediaInputs: List<MediaPersistInput>,
        pendingMenuProducts: List<Triple<String, String, Long?>>,
    ) {
        viewModelScope.launch {
            val persistedAttachments = if (addedMediaInputs.isNotEmpty()) {
                mediaRepository.persistMediaAttachments(addedMediaInputs)
            } else {
                emptyList()
            }
            submitTransactionUseCase.updateTransactionDetails(
                txId = txId,
                newAmountCents = newAmountCents,
                newNote = newNote,
                newAttachments = persistedAttachments,
            )
            if (updatedItems != null) {
                submitTransactionUseCase.replaceTransactionItems(txId, updatedItems)
            }
            pendingMenuProducts.forEach { (catId, prodName, price) ->
                manageCategoryAndProductUseCase.addMerchantProduct(
                    merchantCategoryId = catId,
                    name = prodName,
                    defaultPriceCents = price,
                )
            }
        }
    }

    fun replaceItems(items: List<TransactionItemRecord>) {
        viewModelScope.launch { submitTransactionUseCase.replaceTransactionItems(txId, items) }
    }

    suspend fun replaceItemsSuspend(items: List<TransactionItemRecord>) {
        submitTransactionUseCase.replaceTransactionItems(txId, items)
    }

    fun addMerchantProductToMenu(
        merchantCategoryId: String,
        name: String,
        defaultPriceCents: Long?,
    ) {
        viewModelScope.launch {
            manageCategoryAndProductUseCase.addMerchantProduct(
                merchantCategoryId = merchantCategoryId,
                name = name,
                defaultPriceCents = defaultPriceCents,
            )
        }
    }

    fun deleteTransactionAttachment(attachmentId: String, relativePath: String?) {
        viewModelScope.launch { mediaRepository.deleteTransactionAttachment(attachmentId, relativePath) }
    }

    fun deleteCurrentTransaction() {
        viewModelScope.launch { submitTransactionUseCase.deleteTransaction(txId) }
    }
}
