package com.centlore.app.feature.record

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.R
import com.centlore.app.core.data.CentloreLedgerStore
import com.centlore.app.core.data.CentloreLocalMediaStore
import com.centlore.app.core.data.LedgerSnapshot
import com.centlore.app.core.data.MediaPersistRequest
import com.centlore.app.core.model.Account
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.TransactionKind
import com.centlore.domain.model.CategoryNodeType
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.MerchantProductRecord
import com.centlore.domain.model.TransactionItemRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject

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
    val nodeType: CategoryNodeType = CategoryNodeType.CATEGORY,
) {
    val isMerchant: Boolean
        get() = nodeType == CategoryNodeType.MERCHANT
}

data class RecordEventOption(
    val id: String,
    val name: String,
)

data class PickedMediaItem(
    val uri: Uri,
    val isVideo: Boolean,
    val capturedAtEpochMs: Long = System.currentTimeMillis(),
)

data class AddTransactionUiState(
    val kind: TransactionKind = TransactionKind.EXPENSE,
    val currencyCode: String = "CNY",
    val timeText: String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
    val categories: List<RecordCategoryOption> = emptyList(), // 一级大类
    val allCategoryRecords: List<CategoryRecord> = emptyList(),
    val selectedCategoryId: String = "",
    val subCategories: List<RecordCategoryOption> = emptyList(), // 全部二级项
    val genericSubCategories: List<RecordCategoryOption> = emptyList(), // 二级：品类通称（粉面、盖饭…）
    val merchantSubCategories: List<RecordCategoryOption> = emptyList(), // 二级：门店/品牌（KFC、瑞幸…）
    val selectedSubCategoryId: String? = null,
    val merchantProducts: List<MerchantProductRecord> = emptyList(), // 三级：当前选中门店的商品菜单
    val selectedProductQuantities: Map<String, Int> = emptyMap(), // productId -> 数量
    val shoppingItems: List<TransactionItemRecord> = emptyList(),
    val accountOptions: List<Account> = emptyList(),
    val selectedAccountId: String? = null,
    val selectedToAccountId: String? = null,
    val allEvents: List<LifeEvent> = emptyList(),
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

    // 最终生效的分类：若点选了二级通称/门店，则以细项入账；否则以一级大类入账
    val effectiveCategory: RecordCategoryOption?
        get() = selectedSubCategory ?: selectedCategory

    val isSelectedSubMerchant: Boolean
        get() = selectedSubCategory?.isMerchant == true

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
    val selectedProductQuantities: Map<String, Int>,
    @StringRes val validationErrorRes: Int?,
    val isSaving: Boolean,
)

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val store: CentloreLedgerStore,
    private val mediaStore: CentloreLocalMediaStore,
) : ViewModel() {

    private val initialEventArg: String? = savedStateHandle["eventId"]

    private val sanitizedInitialEventId = initialEventArg
        ?.takeIf { it.isNotBlank() && it != "{eventId}" }
        ?: store.snapshot.value.resolvedEvents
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
    private val selectedProductQuantities = MutableStateFlow<Map<String, Int>>(emptyMap())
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
        combine(selectedEventId, pickedMedia, shoppingItems, selectedProductQuantities) { ev, media, items, prods ->
            Quad(ev, media, items, prods)
        },
        combine(validationErrorRes, isSaving) { err, saving -> err to saving },
    ) { (catId, subId, accId, toAccId), (evId, media, items, prods), (err, saving) ->
        RecordFormMeta(
            selectedCategoryId = catId,
            selectedSubCategoryId = subId,
            selectedAccountId = accId,
            selectedToAccountId = toAccId,
            selectedEventId = evId,
            pickedMedia = media,
            shoppingItems = items,
            selectedProductQuantities = prods,
            validationErrorRes = err,
            isSaving = saving,
        )
    }

    private fun composeUiState(
        snap: LedgerSnapshot,
        allCategories: List<CategoryRecord>,
        allMerchantProducts: List<MerchantProductRecord>,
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
                    nodeType = rec.nodeType,
                )
            }

        val level1Categories = activeForKind.filter { it.parentId.isNullOrBlank() }
        val resolvedCatId = if (level1Categories.any { it.id == meta.selectedCategoryId }) {
            meta.selectedCategoryId
        } else {
            level1Categories.firstOrNull()?.id.orEmpty()
        }
        val subCategories = activeForKind.filter { it.parentId == resolvedCatId }
        val genericSubs = subCategories.filter { it.nodeType != CategoryNodeType.MERCHANT }
        val merchantSubs = subCategories.filter { it.nodeType == CategoryNodeType.MERCHANT }
        val resolvedSubId = meta.selectedSubCategoryId?.takeIf { id -> subCategories.any { it.id == id } }
        val selectedSubObj = resolvedSubId?.let { id -> subCategories.firstOrNull { it.id == id } }

        val productsForMerchant = if (selectedSubObj?.isMerchant == true) {
            allMerchantProducts
                .filter { !it.isArchived && it.merchantCategoryId == selectedSubObj.id }
                .sortedWith(
                    compareByDescending<MerchantProductRecord> { it.usageCount }
                        .thenByDescending { it.lastUsedAtEpochMs }
                        .thenBy { it.name },
                )
        } else {
            emptyList()
        }

        val validProductIds = productsForMerchant.map { it.id }.toSet()
        val filteredProductQty = meta.selectedProductQuantities.filterKeys { it in validProductIds }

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
            genericSubCategories = genericSubs,
            merchantSubCategories = merchantSubs,
            selectedSubCategoryId = resolvedSubId,
            merchantProducts = productsForMerchant,
            selectedProductQuantities = filteredProductQty,
            shoppingItems = meta.shoppingItems,
            accountOptions = accounts,
            selectedAccountId = resolvedFromId,
            selectedToAccountId = resolvedToId,
            allEvents = snap.resolvedEvents,
            eventOptions = evOptions,
            selectedEventId = resolvedEv?.id ?: "ev_default",
            selectedEventName = resolvedEv?.name ?: "我的日常",
            pickedMedia = meta.pickedMedia,
            validationErrorRes = meta.validationErrorRes,
            isSaving = meta.isSaving,
        )
    }

    val uiState: StateFlow<AddTransactionUiState> = combine(
        combine(store.snapshot, store.categories, store.merchantProducts, store.currencyCode) { s, c, p, cur ->
            Quad(s, c, p, cur)
        },
        kind,
        formMetaFlow,
    ) { (snap, allCategories, allProducts, currCode), k, meta ->
        composeUiState(snap, allCategories, allProducts, currCode, k, meta)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = composeUiState(
            snap = store.snapshot.value,
            allCategories = store.categories.value,
            allMerchantProducts = store.merchantProducts.value,
            currCode = store.currencyCode.value,
            k = kind.value,
            meta = RecordFormMeta(
                selectedCategoryId = selectedCategoryId.value,
                selectedSubCategoryId = selectedSubCategoryId.value,
                selectedAccountId = selectedAccountId.value,
                selectedToAccountId = selectedToAccountId.value,
                selectedEventId = selectedEventId.value,
                pickedMedia = emptyList(),
                shoppingItems = emptyList(),
                selectedProductQuantities = emptyMap(),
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
        selectedProductQuantities.value = emptyMap()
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
            selectedProductQuantities.value = emptyMap()
        }
    }

    fun onToggleSubCategory(subCategoryId: String) {
        val next = if (selectedSubCategoryId.value == subCategoryId) null else subCategoryId
        selectedSubCategoryId.value = next
        selectedProductQuantities.value = emptyMap()
    }

    // 点选门店商品（0->1，再次点击可累加或通过减号移除）
    fun onToggleMerchantProduct(productId: String) {
        selectedProductQuantities.update { cur ->
            val currentQty = cur[productId] ?: 0
            if (currentQty <= 0) {
                cur + (productId to 1)
            } else {
                cur - productId
            }
        }
        autoFillAmountFromSelectedProductsIfBlank()
    }

    fun onIncrementMerchantProduct(productId: String) {
        selectedProductQuantities.update { cur ->
            val currentQty = cur[productId] ?: 0
            cur + (productId to (currentQty + 1).coerceAtMost(99))
        }
        autoFillAmountFromSelectedProductsIfBlank()
    }

    fun onDecrementMerchantProduct(productId: String) {
        selectedProductQuantities.update { cur ->
            val currentQty = cur[productId] ?: 0
            if (currentQty <= 1) cur - productId else cur + (productId to (currentQty - 1))
        }
    }

    fun onQuickAddMerchantProduct(
        merchantCategoryId: String,
        name: String,
        rawPrice: String,
    ) {
        val cleanName = name.trim().take(20)
        if (merchantCategoryId.isBlank() || cleanName.isEmpty()) return
        val priceCents = parseAmountToCents(rawPrice)
        viewModelScope.launch {
            val created = store.addMerchantProduct(
                merchantCategoryId = merchantCategoryId,
                name = cleanName,
                defaultPriceCents = priceCents,
            )
            if (created != null) {
                selectedProductQuantities.update { it + (created.id to 1) }
                autoFillAmountFromSelectedProductsIfBlank()
            }
        }
    }

    private fun autoFillAmountFromSelectedProductsIfBlank() {
        if (amountInput.isNotBlank()) return
        val productsById = store.merchantProducts.value.associateBy { it.id }
        val total = selectedProductQuantities.value.entries.sumOf { (pid, qty) ->
            (productsById[pid]?.defaultPriceCents ?: 0L) * qty
        }
        if (total > 0L) {
            val whole = total / 100L
            val frac = total % 100L
            amountInput = if (frac == 0L) whole.toString() else "$whole.${frac.toString().padStart(2, '0')}"
            validationErrorRes.value = null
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

    fun onAddPickedMedia(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val resolver = context.applicationContext.contentResolver
        val existing = pickedMedia.value
        val existingSet = existing.map { it.uri }.toSet()
        val candidates = uris
            .filterNot { it in existingSet }
            .take((MAX_MEDIA_COUNT - existing.size).coerceAtLeast(0))
        if (candidates.isEmpty()) return
        viewModelScope.launch {
            val added = candidates.map { uri ->
                val mime = resolver.getType(uri).orEmpty()
                val isVideo = mime.startsWith("video/")
                val capturedMs = mediaStore.extractCaptureEpochMs(uri, isVideo)
                PickedMediaItem(uri = uri, isVideo = isVideo, capturedAtEpochMs = capturedMs)
            }
            pickedMedia.update { cur ->
                val curSet = cur.map { it.uri }.toSet()
                val fresh = added.filterNot { it.uri in curSet }
                (cur + fresh).take(MAX_MEDIA_COUNT)
            }
        }
    }

    fun onAddCapturedPhoto(uri: Uri) {
        val nowMs = System.currentTimeMillis()
        pickedMedia.update { cur ->
            if (cur.size >= MAX_MEDIA_COUNT || cur.any { it.uri == uri }) {
                cur
            } else {
                cur + PickedMediaItem(uri = uri, isVideo = false, capturedAtEpochMs = nowMs)
            }
        }
    }

    fun onReplaceMediaUri(oldUri: Uri, newUri: Uri) {
        pickedMedia.update { cur ->
            cur.map { item ->
                if (item.uri == oldUri) item.copy(uri = newUri) else item
            }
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

    // 同步保存购物清单到刚落库的账单（彻底消除异步外键竞态 Bug）
    suspend fun saveShoppingItemsSuspend(txId: String, items: List<TransactionItemRecord>) {
        if (txId.isBlank()) return
        store.replaceTransactionItemsSuspend(txId, items)
    }

    fun currentAmountCentsOrZero(): Long = parseAmountToCents(amountInput) ?: 0L

    fun onSubmit(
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
        val mediaSnapshot = state.pickedMedia.map {
            MediaPersistRequest(
                uri = it.uri,
                isVideo = it.isVideo,
                capturedAtEpochMs = it.capturedAtEpochMs,
            )
        }
        val chosenCat = state.effectiveCategory
        val remarkSnapshot = noteInput.trim()
        val isShopping = state.isShoppingCategory

        // 将选中的门店商品转成标准 TransactionItemRecord（带 productId）
        val merchantItems = if (state.isSelectedSubMerchant && state.selectedProductQuantities.isNotEmpty()) {
            val productMap = state.merchantProducts.associateBy { it.id }
            state.selectedProductQuantities.entries.mapIndexedNotNull { idx, (pid, qty) ->
                val prod = productMap[pid] ?: return@mapIndexedNotNull null
                if (qty <= 0) return@mapIndexedNotNull null
                val unitPrice = prod.defaultPriceCents ?: 0L
                TransactionItemRecord(
                    id = "item_${UUID.randomUUID()}",
                    transactionId = "",
                    name = prod.name,
                    quantity = qty,
                    unitPriceCents = unitPrice,
                    subtotalCents = unitPrice * qty,
                    sortOrder = idx,
                    categoryId = chosenCat?.id.orEmpty(),
                    categoryName = chosenCat?.name.orEmpty(),
                    statsGroup = chosenCat?.statsGroup.orEmpty(),
                    glyphKey = chosenCat?.glyph?.name ?: GlyphKind.DINING_BOWL.name,
                    toneKey = chosenCat?.tone?.name ?: FlowerSemanticTone.DINING.name,
                    stickerKind = prod.stickerKind,
                    stickerValue = prod.stickerValue,
                    productId = prod.id,
                )
            }
        } else {
            emptyList()
        }

        viewModelScope.launch {
            val savedAttachments = if (mediaSnapshot.isNotEmpty()) {
                mediaStore.persistMediaAttachments(mediaSnapshot)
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

            // 等待 Room 事务真正提交完成，再回调进入购物清单页或关闭弹窗
            val savedTxId = store.recordTransactionSuspend(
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
                items = merchantItems,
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
