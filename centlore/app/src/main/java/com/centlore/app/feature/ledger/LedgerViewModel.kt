package com.centlore.app.feature.ledger

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.R
import com.centlore.app.core.model.LedgerSnapshot
import com.centlore.app.core.model.LifeEvent
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.core.model.observeLocalized
import com.centlore.app.core.model.toUiSnapshot
import com.centlore.app.core.locale.PresetTextLocalizer
import com.centlore.domain.usecase.ObserveLedgerDomainSnapshotUseCase
import com.centlore.domain.usecase.SubmitTransactionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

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
    val minYearMonth: YearMonth = YearMonth.now(),
    val maxSelectableYearMonth: YearMonth = YearMonth.now(),
    val selectedFilter: LedgerFilter = LedgerFilter.ALL,
    val searchQuery: String = "",
    val monthlyExpenseCents: Long = 0L,
    val monthlyIncomeCents: Long = 0L,
    val monthlyTxCount: Int = 0,
    val dailyActivityByMonth: Map<YearMonth, Map<Int, Long>> = emptyMap(),
    val occupiedEventsByDate: Map<LocalDate, List<LifeEvent>> = emptyMap(),
    val activeOccupiedEvents: List<LifeEvent> = emptyList(),
    val dayGroups: List<LedgerDayGroupUi> = emptyList(),
)

private val MONTH_DAY_REGEX = Regex("(\\d{1,2})月(\\d{1,2})日")

internal fun resolveTransactionLocalDate(tx: Transaction): LocalDate {
    if (tx.timestampEpochMs > 0L) {
        return runCatching {
            Instant.ofEpochMilli(tx.timestampEpochMs).atZone(ZoneId.systemDefault()).toLocalDate()
        }.getOrElse { LocalDate.now() }
    }
    val today = LocalDate.now()
    val match = MONTH_DAY_REGEX.find(tx.dateGroupLabel)
    val m = match?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 12) ?: today.monthValue
    val maxDay = YearMonth.of(today.year, m).lengthOfMonth()
    val d = match?.groupValues?.get(2)?.toIntOrNull()?.coerceIn(1, maxDay) ?: today.dayOfMonth
    return LocalDate.of(today.year, m, d)
}

@HiltViewModel
class LedgerViewModel @Inject constructor(
    observeLedgerDomainSnapshot: ObserveLedgerDomainSnapshotUseCase,
    private val submitTransactionUseCase: SubmitTransactionUseCase,
) : ViewModel() {

    private val initialUiSnap = observeLedgerDomainSnapshot.currentSnapshotOrDefault().toUiSnapshot()

    private val filter = MutableStateFlow(LedgerFilter.ALL)
    private val activeYearMonth = MutableStateFlow(YearMonth.now())
    private val selectedDay = MutableStateFlow<Int?>(null)
    private val searchQuery = MutableStateFlow("")

    // 同步搜索输入状态，避免经过 Flow.combine 异步回流导致光标回跳
    var searchQueryInput by mutableStateOf("")
        private set

    private fun buildLedgerState(
        snap: LedgerSnapshot,
        currentFilter: LedgerFilter,
        rawYm: YearMonth,
        pickedDay: Int?,
        query: String,
    ): LedgerUiState {
        val currentYm = YearMonth.now()
        val parsedList = snap.transactions.map { tx ->
            val date = resolveTransactionLocalDate(tx)
            tx to date
        }

        // 仅当事件设置了起止日期区间（非长期事件）时，在账目日历与列表生成日程预占用
        val datedEvents = snap.resolvedEvents.filter { !it.isDefault && it.hasDateRange }
        val occupiedEventsByDate = LinkedHashMap<LocalDate, MutableList<LifeEvent>>()
        datedEvents.forEach { ev ->
            val start = ev.startLocalDate ?: return@forEach
            val end = ev.endLocalDate ?: return@forEach
            var cursor = start
            var guard = 0
            while (!cursor.isAfter(end) && guard < 366) {
                occupiedEventsByDate.getOrPut(cursor) { mutableListOf() }.add(ev)
                cursor = cursor.plusDays(1)
                guard++
            }
        }

        // 有记录时最旧只能到最旧记录或最早日程事件所在月；无记录且无更早日程时止于当前月
        val oldestTxYm = parsedList
            .minOfOrNull { (_, d) -> YearMonth.of(d.year, d.monthValue) }
        val oldestEventYm = datedEvents
            .mapNotNull { it.startLocalDate }
            .minOfOrNull { YearMonth.of(it.year, it.monthValue) }
        val oldestYm = listOfNotNull(oldestTxYm, oldestEventYm, currentYm).min()

        // 若有设定在未来月份的日期区间事件，允许浏览并点击对应预占用月份
        val latestEventYm = datedEvents
            .mapNotNull { it.endLocalDate }
            .maxOfOrNull { YearMonth.of(it.year, it.monthValue) }
        val maxSelectableYm = if (latestEventYm != null && latestEventYm.isAfter(currentYm)) {
            latestEventYm
        } else {
            currentYm
        }

        val effectiveYm = when {
            rawYm.isBefore(oldestYm) -> oldestYm
            rawYm.isAfter(maxSelectableYm) -> maxSelectableYm
            else -> rawYm
        }

        val activeOccupiedEvents = if (pickedDay != null) {
            val safeDay = pickedDay.coerceIn(1, effectiveYm.lengthOfMonth())
            occupiedEventsByDate[effectiveYm.atDay(safeDay)].orEmpty()
        } else {
            val monthStart = effectiveYm.atDay(1)
            val monthEnd = effectiveYm.atEndOfMonth()
            datedEvents.filter { ev ->
                val s = ev.startLocalDate
                val e = ev.endLocalDate
                s != null && e != null && !s.isAfter(monthEnd) && !e.isBefore(monthStart)
            }
        }

        // 汇总全部有记录月份的「支出+收入+转账」统一每日热力值，支持日历左右滑动即时渲染
        val activityByMonth = mutableMapOf<YearMonth, MutableMap<Int, Long>>()
        parsedList.forEach { (tx, d) ->
            val ymKey = YearMonth.of(d.year, d.monthValue)
            val dayMap = activityByMonth.getOrPut(ymKey) { mutableMapOf() }
            dayMap[d.dayOfMonth] = (dayMap[d.dayOfMonth] ?: 0L) + tx.amountCents.coerceAtLeast(1L)
        }

        val monthItems = parsedList.filter { (_, d) ->
            d.year == effectiveYm.year && d.monthValue == effectiveYm.monthValue
        }

        val today = LocalDate.now()
        val trimmedQuery = query.trim()
        val filteredWithDate = monthItems.filter { (tx, d) ->
            val dayMatch = pickedDay == null || d.dayOfMonth == pickedDay
            val kindMatch = currentFilter.targetKind == null || tx.kind == currentFilter.targetKind
            val queryMatch = trimmedQuery.isEmpty() ||
                tx.title.contains(trimmedQuery, ignoreCase = true) ||
                tx.categoryName.contains(trimmedQuery, ignoreCase = true) ||
                tx.parentCategoryName.contains(trimmedQuery, ignoreCase = true) ||
                tx.note.contains(trimmedQuery, ignoreCase = true)
            dayMatch && kindMatch && queryMatch
        }

        val grouped = LinkedHashMap<LocalDate, MutableList<Transaction>>()
        filteredWithDate.forEach { (tx, d) ->
            grouped.getOrPut(d) { mutableListOf() }.add(tx)
        }
        val dayGroups = grouped.map { (date, list) ->
            val dateHeaderLabel = when {
                date == today -> PresetTextLocalizer.dateGroupLabel("今天")
                date.year == today.year -> PresetTextLocalizer.dateGroupLabel("${date.monthValue}月${date.dayOfMonth}日")
                else -> if (PresetTextLocalizer.isEnglish()) {
                    "${date.year}-${String.format(java.util.Locale.US, "%02d-%02d", date.monthValue, date.dayOfMonth)}"
                } else {
                    "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
                }
            }
            val net = list.sumOf { tx ->
                when (tx.kind) {
                    TransactionKind.INCOME -> tx.amountCents
                    TransactionKind.EXPENSE -> -tx.amountCents
                    TransactionKind.TRANSFER -> 0L
                }
            }
            LedgerDayGroupUi(
                dateLabel = dateHeaderLabel,
                dailySignedNetCents = net,
                items = list,
            )
        }

        val scopedForSummary = if (pickedDay == null) {
            monthItems.map { it.first }
        } else {
            monthItems.filter { (_, d) -> d.dayOfMonth == pickedDay }.map { it.first }
        }
        val summaryExpense = scopedForSummary.filter { it.kind == TransactionKind.EXPENSE }.sumOf { it.amountCents }
        val summaryIncome = scopedForSummary.filter { it.kind == TransactionKind.INCOME }.sumOf { it.amountCents }

        return LedgerUiState(
            avatarUri = snap.userProfile.avatarUri,
            activeYear = effectiveYm.year,
            activeMonth = effectiveYm.monthValue,
            selectedDay = pickedDay,
            minYearMonth = oldestYm,
            maxSelectableYearMonth = maxSelectableYm,
            selectedFilter = currentFilter,
            searchQuery = query,
            monthlyExpenseCents = summaryExpense,
            monthlyIncomeCents = summaryIncome,
            monthlyTxCount = scopedForSummary.size,
            dailyActivityByMonth = activityByMonth,
            occupiedEventsByDate = occupiedEventsByDate,
            activeOccupiedEvents = activeOccupiedEvents,
            dayGroups = dayGroups,
        )
    }

    val uiState: StateFlow<LedgerUiState> = combine(
        observeLedgerDomainSnapshot.observeLocalized(),
        filter,
        activeYearMonth,
        selectedDay,
        searchQuery,
    ) { domainSnap, currentFilter, rawYm, pickedDay, query ->
        buildLedgerState(domainSnap.toUiSnapshot(), currentFilter, rawYm, pickedDay, query)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = buildLedgerState(
            snap = initialUiSnap,
            currentFilter = LedgerFilter.ALL,
            rawYm = YearMonth.now(),
            pickedDay = null,
            query = "",
        ),
    )

    fun onSelectFilter(index: Int) {
        filter.value = LedgerFilter.entries.getOrElse(index) { LedgerFilter.ALL }
    }

    fun onSelectYearMonthAndDay(year: Int, month: Int, day: Int?) {
        val state = uiState.value
        val target = YearMonth.of(year, month.coerceIn(1, 12))
        if (target.isBefore(state.minYearMonth) || target.isAfter(state.maxSelectableYearMonth)) return
        activeYearMonth.value = target
        selectedDay.value = day
    }

    fun onSearchQueryChanged(q: String) {
        searchQueryInput = q
        searchQuery.value = q
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch { submitTransactionUseCase.deleteTransaction(txId) }
    }
}
