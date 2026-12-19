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
import java.time.LocalDate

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
    val activeYear: Int = LocalDate.now().year,
    val activeMonth: Int = LocalDate.now().monthValue,
    val selectedDay: Int? = null,
    val selectedFilter: LedgerFilter = LedgerFilter.ALL,
    val searchQuery: String = "",
    val monthlyExpenseCents: Long = 0L,
    val monthlyIncomeCents: Long = 0L,
    val monthlyTxCount: Int = 0,
    val dailyExpenseMap: Map<Int, Long> = emptyMap(),
    val dailyIncomeMap: Map<Int, Long> = emptyMap(),
    val dayGroups: List<LedgerDayGroupUi> = emptyList(),
)

private val MONTH_DAY_REGEX = Regex("(\\d{1,2})月(\\d{1,2})日")

class LedgerViewModel(
    private val repository: LedgerRepository = LedgerRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(LedgerFilter.ALL)
    private val activeYearMonth = MutableStateFlow(LocalDate.now().let { it.year to it.monthValue })
    private val selectedDay = MutableStateFlow<Int?>(null)
    private val searchQuery = MutableStateFlow("")

    // 同步搜索输入状态，避免经过 Flow.combine 异步回流导致光标回跳
    var searchQueryInput by mutableStateOf("")
        private set

    val uiState: StateFlow<LedgerUiState> = combine(
        repository.snapshot,
        filter,
        activeYearMonth,
        selectedDay,
        searchQuery,
    ) { snap, currentFilter, (year, month), pickedDay, query ->
        val today = LocalDate.now()
        val parsedList = snap.transactions.map { tx ->
            val match = MONTH_DAY_REGEX.find(tx.dateGroupLabel)
            val txMonth = match?.groupValues?.get(1)?.toIntOrNull()
                ?: today.monthValue
            val txDay = match?.groupValues?.get(2)?.toIntOrNull()
                ?: today.dayOfMonth
            Triple(tx, txMonth, txDay)
        }

        // 当月每日热力图聚合数据（供日历深浅色块使用）
        val monthItems = parsedList.filter { (_, m, _) -> m == month }
        val dailyExpense = mutableMapOf<Int, Long>()
        val dailyIncome = mutableMapOf<Int, Long>()
        monthItems.forEach { (tx, _, d) ->
            when (tx.kind) {
                TransactionKind.EXPENSE -> dailyExpense[d] = (dailyExpense[d] ?: 0L) + tx.amountCents
                TransactionKind.INCOME -> dailyIncome[d] = (dailyIncome[d] ?: 0L) + tx.amountCents
                TransactionKind.TRANSFER -> Unit
            }
        }

        val trimmedQuery = query.trim()
        val filtered = monthItems.filter { (tx, _, d) ->
            val dayMatch = pickedDay == null || d == pickedDay
            val kindMatch = currentFilter.targetKind == null || tx.kind == currentFilter.targetKind
            val queryMatch = trimmedQuery.isEmpty() ||
                tx.title.contains(trimmedQuery, ignoreCase = true) ||
                tx.categoryName.contains(trimmedQuery, ignoreCase = true)
            dayMatch && kindMatch && queryMatch
        }.map { it.first }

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

        val scopedForSummary = if (pickedDay == null) {
            monthItems.map { it.first }
        } else {
            monthItems.filter { (_, _, d) -> d == pickedDay }.map { it.first }
        }
        val summaryExpense = scopedForSummary.filter { it.kind == TransactionKind.EXPENSE }.sumOf { it.amountCents }
        val summaryIncome = scopedForSummary.filter { it.kind == TransactionKind.INCOME }.sumOf { it.amountCents }

        LedgerUiState(
            avatarUri = snap.userProfile.avatarUri,
            activeYear = year,
            activeMonth = month,
            selectedDay = pickedDay,
            selectedFilter = currentFilter,
            searchQuery = query,
            monthlyExpenseCents = summaryExpense,
            monthlyIncomeCents = summaryIncome,
            monthlyTxCount = scopedForSummary.size,
            dailyExpenseMap = dailyExpense,
            dailyIncomeMap = dailyIncome,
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

    fun onChangeYearMonth(year: Int, month: Int) {
        activeYearMonth.value = year to month.coerceIn(1, 12)
        selectedDay.value = null
    }

    fun onSelectDay(day: Int?) {
        selectedDay.value = day
    }

    fun onSearchQueryChanged(q: String) {
        searchQueryInput = q
        searchQuery.value = q
    }

    fun deleteTransaction(txId: String) {
        repository.deleteTransaction(txId)
    }
}
