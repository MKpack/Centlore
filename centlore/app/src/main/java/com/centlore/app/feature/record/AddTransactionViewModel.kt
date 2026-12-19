package com.centlore.app.feature.record

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.R
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.model.Account
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.TransactionKind
import com.centlore.domain.model.DomainTransactionKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class RecordCategoryOption(
    val id: String,
    val name: String,
    val statsGroup: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val isPreset: Boolean = true,
)

data class RecordEventOption(
    val id: String,
    val name: String,
)

data class PickedMediaItem(
    val uri: Uri,
    val isVideo: Boolean,
)

data class AddTransactionUiState(
    val kind: TransactionKind = TransactionKind.EXPENSE,
    val currencyCode: String = "CNY",
    val timeText: String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
    val categories: List<RecordCategoryOption> = emptyList(),
    val selectedCategoryId: String = "",
    val accountOptions: List<Account> = emptyList(),
    val selectedAccountId: String? = null,
    val selectedToAccountId: String? = null,
    val eventOptions: List<RecordEventOption> = emptyList(),
    val selectedEventId: String = "ev_default",
    val selectedEventName: String = "我的日常",
    val pickedMedia: List<PickedMediaItem> = emptyList(),
    @StringRes val validationErrorRes: Int? = null,
    val isSaving: Boolean = false,
) {
    val selectedAccount: Account?
        get() = accountOptions.firstOrNull { it.id == selectedAccountId } ?: accountOptions.firstOrNull()

    val selectedToAccount: Account?
        get() = accountOptions.firstOrNull { it.id == selectedToAccountId }
            ?: accountOptions.firstOrNull { it.id != selectedAccount?.id }
            ?: accountOptions.firstOrNull()

    val selectedCategory: RecordCategoryOption?
        get() = categories.firstOrNull { it.id == selectedCategoryId } ?: categories.firstOrNull()
}

private data class RecordFormMeta(
    val selectedCategoryId: String,
    val selectedAccountId: String?,
    val selectedToAccountId: String?,
    val selectedEventId: String,
    val pickedMedia: List<PickedMediaItem>,
    @StringRes val validationErrorRes: Int?,
    val isSaving: Boolean,
)

class AddTransactionViewModel(
    private val repository: LedgerRepository = LedgerRepository,
) : ViewModel() {

    private val kind = MutableStateFlow(TransactionKind.EXPENSE)
    private val selectedCategoryId = MutableStateFlow("")
    private val selectedAccountId = MutableStateFlow<String?>(null)
    private val selectedToAccountId = MutableStateFlow<String?>(null)
    private val selectedEventId = MutableStateFlow("ev_default")
    private val pickedMedia = MutableStateFlow<List<PickedMediaItem>>(emptyList())
    private val validationErrorRes = MutableStateFlow<Int?>(null)
    private val isSaving = MutableStateFlow(false)

    // 同步输入状态，彻底避免经由 Flow.combine 异步回流导致光标回跳
    var amountInput by mutableStateOf("")
        private set

    var noteInput by mutableStateOf("")
        private set

    private val currentTimeText = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

    private val formMetaFlow = combine(
        combine(selectedCategoryId, selectedAccountId, selectedToAccountId) { c, a, to -> Triple(c, a, to) },
        combine(selectedEventId, pickedMedia, validationErrorRes, isSaving) { ev, media, err, saving ->
            Quad(ev, media, err, saving)
        },
    ) { (catId, accId, toAccId), (evId, media, err, saving) ->
        RecordFormMeta(
            selectedCategoryId = catId,
            selectedAccountId = accId,
            selectedToAccountId = toAccId,
            selectedEventId = evId,
            pickedMedia = media,
            validationErrorRes = err,
            isSaving = saving,
        )
    }

    val uiState: StateFlow<AddTransactionUiState> = combine(
        repository.snapshot,
        repository.categories,
        repository.currencyCode,
        kind,
        formMetaFlow,
    ) { snap, allCategories, currCode, k, meta ->
        val evOptions = snap.resolvedEvents.map { RecordEventOption(it.id, it.name) }
        val resolvedEv = evOptions.firstOrNull { it.id == meta.selectedEventId } ?: evOptions.firstOrNull()

        val targetDomainKind = if (k == TransactionKind.INCOME) {
            DomainTransactionKind.INCOME
        } else {
            DomainTransactionKind.EXPENSE
        }
        val filteredCategories = allCategories
            .filter { !it.isArchived && it.kind == targetDomainKind }
            .map { rec ->
                RecordCategoryOption(
                    id = rec.id,
                    name = rec.name,
                    statsGroup = rec.statsGroup,
                    glyph = runCatching { GlyphKind.valueOf(rec.glyphKey) }.getOrDefault(GlyphKind.MORE_DOTS),
                    tone = runCatching { FlowerSemanticTone.valueOf(rec.toneKey) }
                        .getOrDefault(FlowerSemanticTone.PRIMARY_CONTAINER),
                    isPreset = rec.isPreset,
                )
            }

        val resolvedCatId = if (filteredCategories.any { it.id == meta.selectedCategoryId }) {
            meta.selectedCategoryId
        } else {
            filteredCategories.firstOrNull()?.id.orEmpty()
        }

        val accounts = snap.accounts
        val resolvedFromId = meta.selectedAccountId?.takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull()?.id
        val resolvedToId = meta.selectedToAccountId?.takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull { it.id != resolvedFromId }?.id
            ?: accounts.firstOrNull()?.id

        AddTransactionUiState(
            kind = k,
            currencyCode = currCode,
            timeText = currentTimeText,
            categories = filteredCategories,
            selectedCategoryId = resolvedCatId,
            accountOptions = accounts,
            selectedAccountId = resolvedFromId,
            selectedToAccountId = resolvedToId,
            eventOptions = evOptions,
            selectedEventId = resolvedEv?.id ?: "ev_default",
            selectedEventName = resolvedEv?.name ?: "我的日常",
            pickedMedia = meta.pickedMedia,
            validationErrorRes = meta.validationErrorRes,
            isSaving = meta.isSaving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AddTransactionUiState(),
    )

    fun bindPreselectedEvent(eventId: String?) {
        if (!eventId.isNullOrBlank() && eventId != "{eventId}") {
            selectedEventId.value = eventId
        }
    }

    fun onSelectKind(next: TransactionKind) {
        if (kind.value == next) return
        kind.value = next
        selectedCategoryId.value = ""
        validationErrorRes.value = null
    }

    fun onAmountChanged(raw: String) {
        val sanitized = sanitizeDecimalInput(raw)
        if (sanitized != null) {
            amountInput = sanitized
            if (validationErrorRes.value != null) {
                validationErrorRes.value = null
            }
        }
    }

    fun onSelectCategory(categoryId: String) {
        selectedCategoryId.value = categoryId
    }

    fun onAddCustomCategory(
        name: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
    ) {
        val newId = repository.addCustomCategory(
            name = name,
            kind = kind.value,
            glyph = glyph,
            tone = tone,
        )
        if (newId != null) {
            selectedCategoryId.value = newId
        }
    }

    fun onNoteChanged(value: String) {
        noteInput = value.take(50)
    }

    fun onSelectAccount(accountId: String) {
        selectedAccountId.value = accountId
        if (validationErrorRes.value == R.string.record_transfer_same_account_error) {
            validationErrorRes.value = null
        }
    }

    fun onSelectToAccount(accountId: String) {
        selectedToAccountId.value = accountId
        if (validationErrorRes.value == R.string.record_transfer_same_account_error) {
            validationErrorRes.value = null
        }
    }

    fun onSwapTransferAccounts() {
        val state = uiState.value
        val from = state.selectedAccount?.id ?: return
        val to = state.selectedToAccount?.id ?: return
        selectedAccountId.value = to
        selectedToAccountId.value = from
    }

    fun onSelectEvent(eventId: String) {
        selectedEventId.value = eventId
    }

    fun onApplyQuickTemplate(amountText: String, targetCategoryNames: Set<String>, remark: String) {
        amountInput = amountText
        noteInput = remark.take(50)
        validationErrorRes.value = null
        val matched = uiState.value.categories.firstOrNull { it.name in targetCategoryNames }
        if (matched != null) {
            selectedCategoryId.value = matched.id
        }
    }

    fun onAddPickedMedia(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val resolver = context.applicationContext.contentResolver
        val existing = pickedMedia.value
        val existingSet = existing.map { it.uri }.toSet()
        val added = uris
            .filterNot { it in existingSet }
            .take((MAX_MEDIA_COUNT - existing.size).coerceAtLeast(0))
            .map { uri ->
                val mime = resolver.getType(uri).orEmpty()
                PickedMediaItem(uri = uri, isVideo = mime.startsWith("video/"))
            }
        if (added.isNotEmpty()) {
            pickedMedia.value = existing + added
        }
    }

    fun onRemoveMedia(uri: Uri) {
        pickedMedia.value = pickedMedia.value.filterNot { it.uri == uri }
    }

    // 在点击「完成记账」时统一校验金额与转账账户合法性，通过后异步拷贝照片/视频并落库
    fun onSubmit(
        context: Context,
        onValidationFailed: () -> Unit,
        onSavedAndClose: () -> Unit,
    ) {
        if (isSaving.value) return
        val state = uiState.value
        val cents = parseAmountToCents(amountInput)
        if (cents == null || cents <= 0L) {
            validationErrorRes.value = R.string.record_amount_error_invalid
            onValidationFailed()
            return
        }
        val fromAcc = state.selectedAccount
        val toAcc = state.selectedToAccount
        if (state.kind == TransactionKind.TRANSFER &&
            fromAcc != null &&
            toAcc != null &&
            fromAcc.id == toAcc.id &&
            state.accountOptions.size >= 2
        ) {
            validationErrorRes.value = R.string.record_transfer_same_account_error
            onValidationFailed()
            return
        }

        validationErrorRes.value = null
        isSaving.value = true
        val mediaSnapshot = state.pickedMedia.map { it.uri to it.isVideo }
        val chosenCat = state.selectedCategory
        val remarkSnapshot = noteInput.trim()

        viewModelScope.launch {
            val savedAttachments = if (mediaSnapshot.isNotEmpty()) {
                repository.persistMediaAttachments(context, mediaSnapshot)
            } else {
                emptyList()
            }

            val catName = when (state.kind) {
                TransactionKind.TRANSFER -> "转账"
                else -> chosenCat?.name ?: if (state.kind == TransactionKind.INCOME) "工资" else "餐饮"
            }
            val catGlyph = when (state.kind) {
                TransactionKind.TRANSFER -> GlyphKind.BANK_HALL
                else -> chosenCat?.glyph ?: if (state.kind == TransactionKind.INCOME) {
                    GlyphKind.DOLLAR_INCOME
                } else {
                    GlyphKind.COFFEE
                }
            }
            val catTone = when (state.kind) {
                TransactionKind.TRANSFER -> FlowerSemanticTone.TRANSIT
                else -> chosenCat?.tone ?: FlowerSemanticTone.PRIMARY_CONTAINER
            }

            repository.addTransaction(
                kind = state.kind,
                amountCents = cents,
                categoryName = catName,
                glyph = catGlyph,
                tone = catTone,
                accountName = fromAcc?.profileName ?: "未指定账户",
                eventId = state.selectedEventId,
                note = remarkSnapshot,
                categoryId = chosenCat?.id.orEmpty(),
                statsGroup = chosenCat?.statsGroup.orEmpty(),
                accountId = fromAcc?.id,
                toAccountId = if (state.kind == TransactionKind.TRANSFER) toAcc?.id else null,
                toAccountName = if (state.kind == TransactionKind.TRANSFER) toAcc?.profileName else null,
                attachments = savedAttachments,
            )
            isSaving.value = false
            onSavedAndClose()
        }
    }

    private fun sanitizeDecimalInput(raw: String): String? {
        val cleaned = raw.replace("，", "").replace(",", "").replace("。", ".").trim()
        if (cleaned.isEmpty()) return ""
        var dotSeen = false
        val out = StringBuilder()
        for (ch in cleaned) {
            when {
                ch.isDigit() -> out.append(ch)
                ch == '.' && !dotSeen -> {
                    dotSeen = true
                    if (out.isEmpty()) out.append('0')
                    out.append('.')
                }
                else -> return null
            }
        }
        val str = out.toString()
        val whole = str.substringBefore('.')
        val frac = str.substringAfter('.', "")
        if (whole.length > 9 || frac.length > 2) return null
        return str
    }

    private fun parseAmountToCents(raw: String): Long? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == ".") return null
        val bd = trimmed.toBigDecimalOrNull() ?: return null
        if (bd <= BigDecimal.ZERO) return null
        return bd.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
    }

    companion object {
        const val MAX_MEDIA_COUNT = 6
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)
