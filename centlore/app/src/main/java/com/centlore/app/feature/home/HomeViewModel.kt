package com.centlore.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.model.Account
import com.centlore.app.core.model.CustomEventIconItem
import com.centlore.app.core.model.EventScheduleStatus
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.LedgerSnapshot
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.MemoryStoryItem
import com.centlore.app.core.model.QuickTemplateItem
import com.centlore.app.core.model.StandaloneEventPhoto
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.toUiCustomEventIcons
import com.centlore.app.core.model.observeLocalized
import com.centlore.app.core.model.toUiSnapshot
import com.centlore.app.core.model.toUiStandaloneEventPhotos
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.repository.MediaRepository
import com.centlore.domain.repository.UserPreferencesRepository
import com.centlore.domain.usecase.ManageEventUseCase
import com.centlore.domain.usecase.ManageQuickTemplateUseCase
import com.centlore.domain.usecase.ObserveLedgerDomainSnapshotUseCase
import com.centlore.domain.usecase.SubmitTransactionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class HomeEventCardModel(
    val id: String,
    val name: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
    val iconKind: String = "GLYPH",
    val iconValue: String = "",
    val spendCents: Long,
    val dateRangeShort: String = "长期",
    val txCount: Int = 0,
    val hasDateRange: Boolean = false,
    val scheduleStatus: EventScheduleStatus = EventScheduleStatus.ONGOING,
)

data class HomeUiState(
    val selectedScopeEventId: String? = null,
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
    observeLedgerDomainSnapshot: ObserveLedgerDomainSnapshotUseCase,
    userPreferencesRepository: UserPreferencesRepository,
    private val mediaRepository: MediaRepository,
    private val manageEventUseCase: ManageEventUseCase,
    private val manageQuickTemplateUseCase: ManageQuickTemplateUseCase,
    private val submitTransactionUseCase: SubmitTransactionUseCase,
) : ViewModel() {

    private val initialDomain = observeLedgerDomainSnapshot.currentSnapshotOrDefault()

    val allTransactionAttachments: StateFlow<List<TransactionAttachmentRecord>> =
        observeLedgerDomainSnapshot()
            .map { it.allAttachments }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialDomain.allAttachments)

    val standaloneEventPhotos: StateFlow<Map<String, List<StandaloneEventPhoto>>> =
        mediaRepository.observeStandaloneEventPhotos()
            .map { it.toUiStandaloneEventPhotos() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val customEventIcons: StateFlow<List<CustomEventIconItem>> =
        observeLedgerDomainSnapshot()
            .map { it.customEventIcons.toUiCustomEventIcons() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                initialDomain.customEventIcons.toUiCustomEventIcons(),
            )

    private val selectedScopeEventId = MutableStateFlow<String?>(null)
    private val isAmountMasked = MutableStateFlow(initialDomain.userProfile.hideMonthlyExpenseByDefault)

    init {
        viewModelScope.launch {
            userPreferencesRepository.observeUserProfile()
                .map { it.hideMonthlyExpenseByDefault }
                .drop(1)
                .collect { defaultHidden ->
                    isAmountMasked.value = defaultHidden
                }
        }
    }

    private fun buildHomeState(
        snap: LedgerSnapshot,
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
                .map { ev ->
                    HomeEventCardModel(
                        id = ev.id,
                        name = ev.name,
                        glyph = ev.glyph,
                        tone = ev.tone,
                        iconKind = ev.iconKind,
                        iconValue = ev.iconValue,
                        spendCents = ev.spendCents,
                        dateRangeShort = ev.dateRangeShort,
                        txCount = ev.displayTxCount,
                        hasDateRange = ev.hasDateRange,
                        scheduleStatus = ev.scheduleStatus,
                    )
                },
            quickTemplates = snap.quickTemplates,
            categories = cats,
            accounts = snap.accounts,
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        observeLedgerDomainSnapshot.observeLocalized(),
        selectedScopeEventId,
        isAmountMasked,
    ) { domainSnap, scopeEventId, masked ->
        buildHomeState(domainSnap.toUiSnapshot(), domainSnap.categories, scopeEventId, masked)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = buildHomeState(
            snap = initialDomain.toUiSnapshot(),
            cats = initialDomain.categories,
            scopeEventId = null,
            masked = initialDomain.userProfile.hideMonthlyExpenseByDefault,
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
        viewModelScope.launch {
            val id = manageEventUseCase.createEvent(
                name = name,
                glyphKey = glyph.name,
                toneKey = tone.name,
                iconKind = iconKind,
                iconValue = iconValue,
                startDateIso = startDateIso,
                endDateIso = endDateIso,
            )
            selectedScopeEventId.value = id
        }
    }

    fun addQuickTemplate(
        title: String,
        amountCents: Long,
        categoryName: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        accountName: String,
    ) {
        viewModelScope.launch {
            manageQuickTemplateUseCase.addQuickTemplate(
                title = title,
                amountCents = amountCents,
                categoryName = categoryName,
                glyphKey = glyph.name,
                toneKey = tone.name,
                accountName = accountName,
            )
        }
    }

    fun deleteQuickTemplate(templateId: String) {
        viewModelScope.launch { manageQuickTemplateUseCase.deleteQuickTemplate(templateId) }
    }

    fun deleteStandaloneEventPhoto(eventId: String, photoId: String) {
        viewModelScope.launch { mediaRepository.deleteStandaloneEventPhoto(eventId, photoId) }
    }

    fun deleteTransactionAttachment(attachmentId: String, relativePath: String?) {
        viewModelScope.launch { mediaRepository.deleteTransactionAttachment(attachmentId, relativePath) }
    }

    fun recordQuickTemplate(template: QuickTemplateItem) {
        val targetEventId = selectedScopeEventId.value ?: "ev_default"
        viewModelScope.launch {
            submitTransactionUseCase.submit(
                kind = DomainTransactionKind.EXPENSE,
                amountCents = template.amountCents,
                categoryName = template.categoryName,
                glyphKey = template.glyph.name,
                toneKey = template.tone.name,
                accountName = template.accountName,
                eventId = targetEventId,
                note = template.title,
                stickerKind = template.stickerKind,
                stickerValue = template.stickerValue,
            )
        }
    }
}
