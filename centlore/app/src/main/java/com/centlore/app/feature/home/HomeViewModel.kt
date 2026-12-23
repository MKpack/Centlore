package com.centlore.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.data.CentloreLedgerStore
import com.centlore.app.core.data.CentloreLocalMediaStore
import com.centlore.app.core.data.StandaloneEventPhoto
import com.centlore.app.core.model.Account
import com.centlore.app.core.model.CustomEventIconItem
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.MemoryStoryItem
import com.centlore.app.core.model.QuickTemplateItem
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.TransactionKind
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.TransactionAttachmentRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class HomeEventCardModel(
    val id: String,
    val name: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val iconKind: String = "GLYPH",
    val iconValue: String = "",
    val spendCents: Long,
)

data class HomeUiState(
    val selectedScopeEventId: String? = null, // null = 默认常驻事件（我的日常），非空 = 05c 阶段性事件视角
    val defaultEventName: String = "我的日常",
    val activeEvent: LifeEvent? = null,
    val allEvents: List<LifeEvent> = emptyList(),
    val avatarUri: String? = null,
    val isAmountMasked: Boolean = false,
    val monthlyExpenseCents: Long = 0L,
    val monthlyIncomeCents: Long = 0L,
    val monthlyBalanceCents: Long = 0L,
    val monthDayElapsed: Int = LocalDate.now().dayOfMonth,
    val monthDayTotal: Int = YearMonth.now().lengthOfMonth(),
    val monthlyTxCount: Int = 0,
    val todayExpenseCents: Long = 0L,
    val recentTransactions: List<Transaction> = emptyList(),
    val allTransactions: List<Transaction> = emptyList(),
    val dailyPhotoStories: List<MemoryStoryItem> = emptyList(),
    val recentEvents: List<HomeEventCardModel> = emptyList(),
    val quickTemplates: List<QuickTemplateItem> = emptyList(),
    val categories: List<CategoryRecord> = emptyList(),
    val accounts: List<Account> = emptyList(),
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val store: CentloreLedgerStore,
    private val mediaStore: CentloreLocalMediaStore,
) : ViewModel() {

    val allTransactionAttachments: StateFlow<List<TransactionAttachmentRecord>> = store.allTransactionAttachments
    val standaloneEventPhotos: StateFlow<Map<String, List<StandaloneEventPhoto>>> = mediaStore.standaloneEventPhotos
    val customEventIcons: StateFlow<List<CustomEventIconItem>> = store.customEventIcons

    private val selectedScopeEventId = MutableStateFlow<String?>(null)
    private val isAmountMasked = MutableStateFlow(store.hideMonthlyExpenseByDefault.value)

    init {
        viewModelScope.launch {
            store.hideMonthlyExpenseByDefault.drop(1).collect { defaultHidden ->
                isAmountMasked.value = defaultHidden
            }
        }
    }

    private fun buildHomeState(
        snap: com.centlore.app.core.data.LedgerSnapshot,
        cats: List<CategoryRecord>,
        scopeEventId: String?,
        masked: Boolean,
    ): HomeUiState {
        val events = snap.resolvedEvents
        val normalizedScopeId = scopeEventId?.takeIf { it != "ev_default" }
        val activeEv = normalizedScopeId?.let { id -> events.firstOrNull { it.id == id } }
        val defaultEv = events.firstOrNull { it.isDefault }
        return HomeUiState(
            selectedScopeEventId = normalizedScopeId,
            defaultEventName = snap.defaultEventName.trim().ifEmpty { "我的日常" },
            activeEvent = activeEv,
            allEvents = events,
            avatarUri = snap.userProfile.avatarUri,
            isAmountMasked = masked,
            monthlyExpenseCents = snap.monthlyExpenseCents,
            monthlyIncomeCents = snap.monthlyIncomeCents,
            monthlyBalanceCents = snap.monthlyBalanceCents,
            monthDayElapsed = defaultEv?.elapsedDays ?: LocalDate.now().dayOfMonth,
            monthDayTotal = (defaultEv?.durationDays ?: YearMonth.now().lengthOfMonth()).coerceAtLeast(1),
            monthlyTxCount = snap.monthlyTxCount,
            todayExpenseCents = snap.todayExpenseCents,
            recentTransactions = snap.transactions.take(5),
            allTransactions = snap.transactions,
            dailyPhotoStories = snap.memoryStories,
            recentEvents = events
                .filter { !it.isDefault }
                .take(3)
                .map { ev ->
                    HomeEventCardModel(
                        id = ev.id,
                        name = ev.name,
                        glyph = ev.glyph,
                        tone = ev.tone,
                        iconKind = ev.iconKind,
                        iconValue = ev.iconValue,
                        spendCents = ev.spendCents,
                    )
                },
            quickTemplates = snap.quickTemplates,
            categories = cats,
            accounts = snap.accounts,
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        store.snapshot,
        store.categories,
        selectedScopeEventId,
        isAmountMasked,
    ) { snap, cats, scopeEventId, masked ->
        buildHomeState(snap, cats, scopeEventId, masked)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = buildHomeState(
            snap = store.snapshot.value,
            cats = store.categories.value,
            scopeEventId = null,
            masked = store.hideMonthlyExpenseByDefault.value,
        ),
    )

    fun selectScopeEvent(eventId: String?) {
        selectedScopeEventId.value = eventId?.takeIf { it != "ev_default" }
    }

    fun toggleAmountMask() {
        isAmountMasked.update { !it }
    }

    fun createEventAndSelect(
        name: String,
        glyph: GlyphKind = GlyphKind.SPARKLE_STAR,
        tone: FlowerSemanticTone = FlowerSemanticTone.PRIMARY_CONTAINER,
        iconKind: String = "GLYPH",
        iconValue: String = "",
        startDateIso: String? = null,
        endDateIso: String? = null,
    ) {
        val id = store.createEvent(
            name = name,
            glyph = glyph,
            tone = tone,
            iconKind = iconKind,
            iconValue = iconValue,
            startDateIso = startDateIso,
            endDateIso = endDateIso,
        )
        selectedScopeEventId.value = id
    }

    fun addQuickTemplate(
        title: String,
        amountCents: Long,
        categoryName: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        accountName: String,
    ) {
        store.addQuickTemplate(
            title = title,
            amountCents = amountCents,
            categoryName = categoryName,
            glyph = glyph,
            tone = tone,
            accountName = accountName,
        )
    }

    fun deleteQuickTemplate(templateId: String) {
        store.deleteQuickTemplate(templateId)
    }

    fun deleteStandaloneEventPhoto(eventId: String, photoId: String) {
        mediaStore.deleteStandaloneEventPhoto(eventId, photoId)
    }

    fun deleteTransactionAttachment(attachmentId: String, relativePath: String?) {
        mediaStore.deleteTransactionAttachment(attachmentId, relativePath)
    }

    fun recordQuickTemplate(template: QuickTemplateItem) {
        val targetEventId = selectedScopeEventId.value ?: "ev_default"
        store.addTransactionAsync(
            kind = TransactionKind.EXPENSE,
            amountCents = template.amountCents,
            categoryName = template.categoryName,
            glyph = template.glyph,
            tone = template.tone,
            accountName = template.accountName,
            eventId = targetEventId,
            note = template.title,
            stickerKind = template.stickerKind,
            stickerValue = template.stickerValue,
        )
    }
}
