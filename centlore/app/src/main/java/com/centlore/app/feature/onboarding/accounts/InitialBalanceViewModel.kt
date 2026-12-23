package com.centlore.app.feature.onboarding.accounts

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.R
import com.centlore.app.core.data.CentloreLedgerStore
import com.centlore.app.core.model.Account
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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
    private val store: CentloreLedgerStore,
) : ViewModel() {

    private val activeId = MutableStateFlow<String?>(null)
    private val editingId = MutableStateFlow<String?>(null)
    private val addDialogVisible = MutableStateFlow(false)
    private val draftName = MutableStateFlow("")
    private val draftBalance = MutableStateFlow("")

    val uiState: StateFlow<InitialBalanceUiState> = combine(
        store.snapshot,
        store.currencyCode,
        combine(activeId, editingId, addDialogVisible) { a, e, d -> Triple(a, e, d) },
        combine(draftName, draftBalance) { n, b -> n to b },
    ) { snap, currCode, (active, editing, dialogOpen), (dName, dBal) ->
        val onboardingList = snap.accounts.filter { it.showInOnboarding }
        val currencyOpt = SupportedCurrencyOptions.firstOrNull { it.code == currCode }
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
        store.addAccount(
            name = name,
            initialRawBalance = initialRawBalance,
            subtitle = subtitle,
            glyph = glyph,
            tone = tone,
            isCreditCard = isCreditCard,
        )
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
        store.updateAccount(
            accountId = accountId,
            name = name,
            initialRawBalance = initialRawBalance,
            subtitle = subtitle,
            glyph = glyph,
            tone = tone,
            isCreditCard = isCreditCard,
        )
    }

    fun reorderAccounts(orderedIds: List<String>) {
        store.reorderAccounts(orderedIds)
    }

    fun deleteAccount(accountId: String) {
        if (activeId.value == accountId) activeId.value = null
        if (editingId.value == accountId) editingId.value = null
        store.deleteAccount(accountId)
    }

    fun selectCurrency(code: String) {
        store.setCurrencyCode(code)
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
        store.updateAccountBalance(accountId, raw)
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
        store.addAccount(name = name, initialRawBalance = bal)
    }
}
