package com.centlore.app.feature.ledger

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.R
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.TransactionKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class LedgerFilter(@StringRes val labelRes: Int, val targetKind: TransactionKind?) {
    ALL(R.string.tx_kind_all, null),
    EXPENSE(R.string.tx_kind_expense, TransactionKind.EXPENSE),
    INCOME(R.string.tx_kind_income, TransactionKind.INCOME),
    TRANSFER(R.string.tx_kind_transfer, TransactionKind.TRANSFER),
}

data class LedgerDayGroupUi(
    val dateLabel: String,
    val dailySignedNetCents: Long,
    val items: List<Transaction>,
)

data class LedgerUiState(
    val avatarUri: String? = null,
    val activeMonth: Int = 11,
    val selectedFilter: LedgerFilter = LedgerFilter.ALL,
    val searchQuery: String = "",
    val monthlyExpenseCents: Long = 0L,
    val monthlyIncomeCents: Long = 0L,
    val monthlyTxCount: Int = 42,
    val dayGroups: List<LedgerDayGroupUi> = emptyList(),
)

class LedgerViewModel(
    private val repository: LedgerRepository = LedgerRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(LedgerFilter.ALL)
    private val activeMonth = MutableStateFlow(11)
    private val searchQuery = MutableStateFlow("")

    // 同步搜索输入状态，避免经过 Flow.combine 异步回流导致光标回跳
    var searchQueryInput by mutableStateOf("")
        private set

    val uiState: StateFlow<LedgerUiState> = combine(
        repository.snapshot,
        filter,
        activeMonth,
        searchQuery,
    ) { snap, currentFilter, month, query ->
        val trimmedQuery = query.trim()
        val filtered = snap.transactions.filter { tx ->
            val monthMatch = if (month == 11) tx.inCurrentMonth else !tx.inCurrentMonth
            val kindMatch = currentFilter.targetKind == null || tx.kind == currentFilter.targetKind
            val queryMatch = trimmedQuery.isEmpty() ||
                tx.title.contains(trimmedQuery, ignoreCase = true) ||
                tx.categoryName.contains(trimmedQuery, ignoreCase = true)
            monthMatch && kindMatch && queryMatch
        }
        val grouped = LinkedHashMap<String, MutableList<Transaction>>()
        filtered.forEach { tx ->
            grouped.getOrPut(tx.dateGroupLabel) { mutableListOf() }.add(tx)
        }
        val dayGroups = grouped.map { (date, list) ->
            val net = list.sumOf { tx ->
                when (tx.kind) {
                    TransactionKind.INCOME -> tx.amountCents
                    TransactionKind.EXPENSE -> -tx.amountCents
                    TransactionKind.TRANSFER -> 0L
                }
            }
            LedgerDayGroupUi(
                dateLabel = date,
                dailySignedNetCents = net,
                items = list,
            )
        }
        LedgerUiState(
            avatarUri = snap.userProfile.avatarUri,
            activeMonth = month,
            selectedFilter = currentFilter,
            searchQuery = query,
            monthlyExpenseCents = snap.monthlyExpenseCents,
            monthlyIncomeCents = snap.monthlyIncomeCents,
            monthlyTxCount = snap.monthlyTxCount,
            dayGroups = dayGroups,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LedgerUiState(),
    )

    fun onSelectFilter(index: Int) {
        filter.value = LedgerFilter.entries.getOrElse(index) { LedgerFilter.ALL }
    }

    fun cycleMonth() {
        activeMonth.value = if (activeMonth.value == 11) 10 else 11
    }

    fun onSearchQueryChanged(q: String) {
        searchQueryInput = q
        searchQuery.value = q
    }

    fun deleteTransaction(txId: String) {
        repository.deleteTransaction(txId)
    }
}
