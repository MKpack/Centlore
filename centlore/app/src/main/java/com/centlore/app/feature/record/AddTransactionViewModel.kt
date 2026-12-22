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
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.TransactionItemRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class RecordCategoryOption(
    val id: String,
    val name: String,
    val statsGroup: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val isPreset: Boolean = true,
    val parentId: String? = null,
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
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
    val categories: List<RecordCategoryOption> = emptyList(), // 仅一级大类（默认极简）
    val allCategoryRecords: List<CategoryRecord> = emptyList(),
    val selectedCategoryId: String = "",
    val subCategories: List<RecordCategoryOption> = emptyList(), // 当前一级大类下的二级细项/品牌贴纸
    val selectedSubCategoryId: String? = null,
    val shoppingItems: List<TransactionItemRecord> = emptyList(),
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

    val selectedSubCategory: RecordCategoryOption?
        get() = selectedSubCategoryId?.let { subId -> subCategories.firstOrNull { it.id == subId } }

    // 最终生效的分类：若用户点选了二级贴纸，则以细项入账；否则直接以一级大类入账（不增加步骤）
    val effectiveCategory: RecordCategoryOption?
        get() = selectedSubCategory ?: selectedCategory

    val isShoppingCategory: Boolean
        get() = kind == TransactionKind.EXPENSE && selectedCategoryId == "cat_shopping"
}

private data class RecordFormMeta(
    val selectedCategoryId: String,
    val selectedSubCategoryId: String?,
    val selectedAccountId: String?,
    val selectedToAccountId: String?,
    val selectedEventId: String,
    val pickedMedia: List<PickedMediaItem>,
    val shoppingItems: List<TransactionItemRecord>,
    @StringRes val validationErrorRes: Int?,
    val isSaving: Boolean,
)

class AddTransactionViewModel(
    initialEventId: String? = null,
    private val repository: LedgerRepository = LedgerRepository,
) : ViewModel() {

    private val sanitizedInitialEventId = initialEventId
        ?.takeIf { it.isNotBlank() && it != "{eventId}" }
        ?: repository.snapshot.value.resolvedEvents
            .firstOrNull { !it.isDefault && it.hasDateRange && it.containsDate(LocalDate.now()) }
            ?.id
        ?: "ev_default"

    private val kind = MutableStateFlow(TransactionKind.EXPENSE)
    private val selectedCategoryId = MutableStateFlow("")
    private val selectedSubCategoryId = MutableStateFlow<String?>(null)
    private val selectedAccountId = MutableStateFlow<String?>(null)
    private val selectedToAccountId = MutableStateFlow<String?>(null)
    private val selectedEventId = MutableStateFlow(sanitizedInitialEventId)
    private val pickedMedia = MutableStateFlow<List<PickedMediaItem>>(emptyList())
    private val shoppingItems = MutableStateFlow<List<TransactionItemRecord>>(emptyList())
    private val validationErrorRes = MutableStateFlow<Int?>(null)
    private val isSaving = MutableStateFlow(false)

    // 同步输入状态，彻底避免经由 Flow.combine 异步回流导致光标回跳
    var amountInput by mutableStateOf("")
        private set

    var noteInput by mutableStateOf("")
        private set

    private val currentTimeText = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

    private val formMetaFlow = combine(
        combine(selectedCategoryId, selectedSubCategoryId, selectedAccountId, selectedToAccountId) { c, sub, a, to ->
            Quad(c, sub, a, to)
        },
        combine(selectedEventId, pickedMedia, shoppingItems, validationErrorRes, isSaving) { ev, media, items, err, saving ->
            Quint(ev, media, items, err, saving)
        },
    ) { (catId, subId, accId, toAccId), (evId, media, items, err, saving) ->
        RecordFormMeta(
            selectedCategoryId = catId,
            selectedSubCategoryId = subId,
            selectedAccountId = accId,
            selectedToAccountId = toAccId,
            selectedEventId = evId,
            pickedMedia = media,
            shoppingItems = items,
            validationErrorRes = err,
            isSaving = saving,
        )
    }

    private fun composeUiState(
        snap: com.centlore.app.core.data.LedgerSnapshot,
        allCategories: List<com.centlore.domain.model.CategoryRecord>,
        currCode: String,
        k: TransactionKind,
        meta: RecordFormMeta,
    ): AddTransactionUiState {
        val evOptions = snap.resolvedEvents.map { RecordEventOption(it.id, it.name) }
        val resolvedEv = evOptions.firstOrNull { it.id == meta.selectedEventId } ?: evOptions.firstOrNull()

        val targetDomainKind = if (k == TransactionKind.INCOME) {
            DomainTransactionKind.INCOME
        } else {
            DomainTransactionKind.EXPENSE
        }
        val activeForKind = allCategories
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
                    parentId = rec.parentId,
                    stickerKind = rec.stickerKind,
                    stickerValue = rec.stickerValue,
                )
            }

        val level1Categories = activeForKind.filter { it.parentId.isNullOrBlank() }
        val resolvedCatId = if (level1Categories.any { it.id == meta.selectedCategoryId }) {
            meta.selectedCategoryId
        } else {
            level1Categories.firstOrNull()?.id.orEmpty()
        }
        val subCategories = activeForKind.filter { it.parentId == resolvedCatId }
        val resolvedSubId = meta.selectedSubCategoryId?.takeIf { id -> subCategories.any { it.id == id } }

        val accounts = snap.accounts
        val resolvedFromId = meta.selectedAccountId?.takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull()?.id
        val resolvedToId = meta.selectedToAccountId?.takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull { it.id != resolvedFromId }?.id
            ?: accounts.firstOrNull()?.id

        return AddTransactionUiState(
            kind = k,
            currencyCode = currCode,
            timeText = currentTimeText,
            categories = level1Categories,
            allCategoryRecords = allCategories,
            selectedCategoryId = resolvedCatId,
            subCategories = subCategories,
            selectedSubCategoryId = resolvedSubId,
            shoppingItems = meta.shoppingItems,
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
    }

    val uiState: StateFlow<AddTransactionUiState> = combine(
        repository.snapshot,
        repository.categories,
        repository.currencyCode,
        kind,
        formMetaFlow,
    ) { snap, allCategories, currCode, k, meta ->
        composeUiState(snap, allCategories, currCode, k, meta)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        // 首帧同步注入内存中已就绪的分类、细项贴纸与账户数据，彻底消除打开时的二次布局跳变/抖动
        initialValue = composeUiState(
            snap = repository.snapshot.value,
            allCategories = repository.categories.value,
            currCode = repository.currencyCode.value,
            k = kind.value,
            meta = RecordFormMeta(
                selectedCategoryId = selectedCategoryId.value,
                selectedSubCategoryId = selectedSubCategoryId.value,
                selectedAccountId = selectedAccountId.value,
                selectedToAccountId = selectedToAccountId.value,
                selectedEventId = selectedEventId.value,
                pickedMedia = emptyList(),
                shoppingItems = emptyList(),
                validationErrorRes = null,
                isSaving = false,
            ),
        ),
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
        selectedSubCategoryId.value = null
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
        if (selectedCategoryId.value != categoryId) {
            selectedCategoryId.value = categoryId
            selectedSubCategoryId.value = null
        }
    }

    // 点选二级细项/贴纸（再次点击可取消，回到仅选一级大类）
    fun onToggleSubCategory(subCategoryId: String) {
        selectedSubCategoryId.value = if (selectedSubCategoryId.value == subCategoryId) {
            null
        } else {
            subCategoryId
        }
    }

    fun onAddCustomCategory(
        name: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        parentId: String? = null,
        stickerKind: String = "GLYPH",
        stickerValue: String = "",
    ) {
        val parentCat = parentId?.let { pid -> uiState.value.categories.firstOrNull { it.id == pid } }
        val newId = repository.addCustomCategory(
            name = name,
            kind = kind.value,
            glyph = glyph,
            tone = tone,
            parentId = parentId,
            stickerKind = stickerKind,
            stickerValue = stickerValue,
            statsGroupOverride = parentCat?.statsGroup,
        )
        if (newId != null) {
            if (parentId.isNullOrBlank()) {
                selectedCategoryId.value = newId
                selectedSubCategoryId.value = null
            } else {
                selectedCategoryId.value = parentId
                selectedSubCategoryId.value = newId
            }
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
            selectedSubCategoryId.value = null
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

    fun onUpdateShoppingItems(items: List<TransactionItemRecord>) {
        shoppingItems.value = items
        if (amountInput.isBlank() && items.isNotEmpty()) {
            val totalCents = items.sumOf { it.subtotalCents }
            if (totalCents > 0L) {
                val whole = totalCents / 100L
                val frac = totalCents % 100L
                amountInput = if (frac == 0L) whole.toString() else "$whole.${frac.toString().padStart(2, '0')}"
                validationErrorRes.value = null
            }
        }
    }

    fun currentAmountCentsOrZero(): Long = parseAmountToCents(amountInput) ?: 0L

    // 在点击「完成记账」时统一校验金额与转账账户合法性，通过后异步拷贝照片/视频并落库
    fun onSubmit(
        context: Context,
        onValidationFailed: () -> Unit,
        onSaved: (savedTxId: String, isShopping: Boolean, amountCents: Long, categoryLabel: String) -> Unit,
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
        val chosenCat = state.effectiveCategory
        val remarkSnapshot = noteInput.trim()
        val isShopping = state.isShoppingCategory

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

            val savedTxId = repository.addTransaction(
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
                items = emptyList(),
                attachments = savedAttachments,
                stickerKind = if (state.kind == TransactionKind.TRANSFER) "GLYPH" else chosenCat?.stickerKind ?: "GLYPH",
                stickerValue = if (state.kind == TransactionKind.TRANSFER) "" else chosenCat?.stickerValue.orEmpty(),
            )
            isSaving.value = false
            onSaved(savedTxId, isShopping, cents, catName)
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

private data class Quint<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E,
)
