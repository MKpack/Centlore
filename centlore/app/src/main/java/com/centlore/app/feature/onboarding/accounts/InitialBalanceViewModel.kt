package com.centlore.app.feature.onboarding.accounts

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.R
import com.centlore.app.core.model.Account
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.toUiSnapshot
import com.centlore.domain.repository.UserPreferencesRepository
import com.centlore.domain.usecase.ManageAccountUseCase
import com.centlore.domain.usecase.ObserveLedgerDomainSnapshotUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CurrencyDisplayOption(
    val code: String,
    val symbol: String,
    @StringRes val labelRes: Int,
)

val SupportedCurrencyOptions = listOf(
    CurrencyDisplayOption("CNY", "¥", R.string.currency_cny),
    CurrencyDisplayOption("USD", "$", R.string.currency_usd),
    CurrencyDisplayOption("HKD", "HK$", R.string.currency_hkd),
    CurrencyDisplayOption("EUR", "€", R.string.currency_eur),
    CurrencyDisplayOption("GBP", "£", R.string.currency_gbp),
    CurrencyDisplayOption("JPY", "¥", R.string.currency_jpy),
    CurrencyDisplayOption("NONE", "", R.string.currency_none),
)

data class InitialBalanceUiState(
    val accounts: List<Account> = emptyList(),
    val totalBalanceCents: Long = 0L,
    val currencyCode: String = "CNY",
    val currencySymbol: String = "¥",
    val activeAccountId: String? = null,
    val editingAccountId: String? = null,
    val isAddDialogVisible: Boolean = false,
    val draftAccountName: String = "",
    val draftInitialBalance: String = "",
)

@HiltViewModel
class InitialBalanceViewModel @Inject constructor(
    observeLedgerDomainSnapshot: ObserveLedgerDomainSnapshotUseCase,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val manageAccountUseCase: ManageAccountUseCase,
) : ViewModel() {

    // 页面私有草稿：不再泄漏到全局单例
    private val inputDrafts = MutableStateFlow<Map<String, String>>(emptyMap())
    private val activeId = MutableStateFlow<String?>(null)
    private val editingId = MutableStateFlow<String?>(null)
    private val addDialogVisible = MutableStateFlow(false)
    private val draftName = MutableStateFlow("")
    private val draftBalance = MutableStateFlow("")

    val uiState: StateFlow<InitialBalanceUiState> = combine(
        observeLedgerDomainSnapshot(),
        inputDrafts,
        combine(activeId, editingId, addDialogVisible) { a, e, d -> Triple(a, e, d) },
        combine(draftName, draftBalance) { n, b -> n to b },
    ) { domainSnap, drafts, (active, editing, dialogOpen), (dName, dBal) ->
        val snap = domainSnap.toUiSnapshot(drafts = drafts)
        val onboardingList = snap.accounts.filter { it.showInOnboarding }
        val currencyOpt = SupportedCurrencyOptions.firstOrNull { it.code == domainSnap.userProfile.currencyCode }
            ?: SupportedCurrencyOptions.first()
        InitialBalanceUiState(
            accounts = onboardingList,
            totalBalanceCents = snap.onboardingTotalCents,
            currencyCode = currencyOpt.code,
            currencySymbol = currencyOpt.symbol,
            activeAccountId = active,
            editingAccountId = editing,
            isAddDialogVisible = dialogOpen,
            draftAccountName = dName,
            draftInitialBalance = dBal,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InitialBalanceUiState(),
    )

    fun addAccountFull(
        name: String,
        initialRawBalance: String,
        subtitle: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        isCreditCard: Boolean,
    ) {
        viewModelScope.launch {
            val cleaned = initialRawBalance.filter { it.isDigit() || it == '.' || it == '-' }.take(14)
            val newId = manageAccountUseCase.addAccount(
                name = name,
                initialRawBalance = cleaned,
                subtitle = subtitle,
                glyphKey = glyph.name,
                toneKey = tone.name,
                isCreditCard = isCreditCard,
            )
            if (newId != null) {
                val cents = ManageAccountUseCase.parseDecimalToCents(cleaned)
                val draftValue = if (isCreditCard && cents != 0L) "-${cleaned.removePrefix("-")}" else cleaned.removePrefix("-")
                inputDrafts.update { it + (newId to draftValue) }
            }
        }
    }

    fun updateAccountFull(
        accountId: String,
        name: String,
        initialRawBalance: String,
        subtitle: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        isCreditCard: Boolean,
    ) {
        val cleaned = initialRawBalance.filter { it.isDigit() || it == '.' || it == '-' }.take(14)
        val cents = ManageAccountUseCase.parseDecimalToCents(cleaned)
        val draftValue = if (isCreditCard && cents != 0L) "-${cleaned.removePrefix("-")}" else cleaned.removePrefix("-")
        inputDrafts.update { it + (accountId to draftValue) }
        viewModelScope.launch {
            manageAccountUseCase.updateAccount(
                accountId = accountId,
                name = name,
                initialRawBalance = cleaned,
                subtitle = subtitle,
                glyphKey = glyph.name,
                toneKey = tone.name,
                isCreditCard = isCreditCard,
            )
        }
    }

    fun reorderAccounts(orderedIds: List<String>) {
        viewModelScope.launch { manageAccountUseCase.reorderAccounts(orderedIds) }
    }

    fun deleteAccount(accountId: String) {
        if (activeId.value == accountId) activeId.value = null
        if (editingId.value == accountId) editingId.value = null
        inputDrafts.update { it - accountId }
        viewModelScope.launch { manageAccountUseCase.deleteAccount(accountId) }
    }

    fun selectCurrency(code: String) {
        viewModelScope.launch { userPreferencesRepository.updateCurrencyCode(code) }
    }

    fun onRowFocusChanged(accountId: String, focused: Boolean) {
        if (focused) {
            activeId.value = accountId
            editingId.value = accountId
        } else if (editingId.value == accountId) {
            editingId.value = null
        }
    }

    fun onBalanceInputChanged(accountId: String, raw: String) {
        val filtered = raw.filter { it.isDigit() || it == '.' || it == '-' }.take(14)
        inputDrafts.update { it + (accountId to filtered) }
        viewModelScope.launch { manageAccountUseCase.updateBalanceFromRawInput(accountId, filtered) }
    }

    fun openAddAccountDialog() {
        draftName.value = ""
        draftBalance.value = ""
        addDialogVisible.value = true
    }

    fun dismissAddAccountDialog() {
        addDialogVisible.value = false
    }

    fun onDraftAccountNameChanged(value: String) {
        draftName.value = value.take(16)
    }

    fun onDraftBalanceChanged(value: String) {
        draftBalance.value = value.take(12)
    }

    fun confirmAddAccount() {
        val name = draftName.value.trim()
        val bal = draftBalance.value.trim()
        if (name.isEmpty() || bal.isEmpty() || bal == ".") return
        addDialogVisible.value = false
        draftName.value = ""
        draftBalance.value = ""
        viewModelScope.launch {
            manageAccountUseCase.addAccount(name = name, initialRawBalance = bal)
        }
    }
}
