package com.centlore.app.feature.record

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.TransactionKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.math.BigDecimal
import java.math.RoundingMode

data class RecordCategoryOption(
    val name: String,
    val glyph: GlyphKind,
    val tone: FlowerSemanticTone,
)

data class RecordEventOption(
    val id: String,
    val name: String,
)

data class AddTransactionUiState(
    val kind: TransactionKind = TransactionKind.EXPENSE,
    val expression: String = "38.00",
    val dateLabel: String = "今天 12:30",
    val categories: List<RecordCategoryOption> = defaultExpenseCategories(),
    val selectedCategoryIndex: Int = 0,
    val note: String = "牛肉面加煎蛋",
    val accountOptions: List<String> = listOf("微信支付", "支付宝", "招商银行储蓄卡", "现金钱包"),
    val selectedAccount: String = "微信支付",
    val eventOptions: List<RecordEventOption> = emptyList(),
    val selectedEventId: String = "ev_default",
    val selectedEventName: String = "我的日常",
) {
    val hasPendingOperator: Boolean
        get() = expression.drop(1).any { it == '+' || it == '-' }
}

private fun defaultExpenseCategories(): List<RecordCategoryOption> = listOf(
    RecordCategoryOption("餐饮", GlyphKind.COFFEE, FlowerSemanticTone.DINING),
    RecordCategoryOption("交通", GlyphKind.TRANSIT, FlowerSemanticTone.TRANSIT),
    RecordCategoryOption("购物", GlyphKind.SHOPPING_BAG, FlowerSemanticTone.SHOPPING_AMBER),
    RecordCategoryOption("娱乐", GlyphKind.PLAY_CIRCLE, FlowerSemanticTone.SALAD_WECHAT),
    RecordCategoryOption("居家", GlyphKind.HOUSE_HOME, FlowerSemanticTone.PRIMARY_CONTAINER),
    RecordCategoryOption("医疗", GlyphKind.HEART_MEDICAL, FlowerSemanticTone.FITNESS_BANK),
    RecordCategoryOption("人情", GlyphKind.GIFT_SOCIAL, FlowerSemanticTone.NEUTRAL),
    RecordCategoryOption("更多", GlyphKind.MORE_DOTS, FlowerSemanticTone.NEUTRAL),
)

class AddTransactionViewModel(
    private val repository: LedgerRepository = LedgerRepository,
) : ViewModel() {

    private val kind = MutableStateFlow(TransactionKind.EXPENSE)
    private val expression = MutableStateFlow("38.00")
    private val categoryIdx = MutableStateFlow(0)
    private val note = MutableStateFlow("牛肉面加煎蛋")
    private val selectedAccount = MutableStateFlow("微信支付")
    private val selectedEventId = MutableStateFlow("ev_default")

    // 同步备注输入状态，避免经由 Flow.combine 异步回流导致光标回跳
    var noteInput by mutableStateOf("牛肉面加煎蛋")
        private set

    val uiState: StateFlow<AddTransactionUiState> = combine(
        repository.snapshot,
        kind,
        expression,
        categoryIdx,
        combine(note, selectedAccount, selectedEventId) { n, a, e -> Triple(n, a, e) },
    ) { snap, k, expr, catIndex, (remark, acc, evId) ->
        val evOptions = snap.resolvedEvents.map { RecordEventOption(it.id, it.name) }
        val resolvedEv = evOptions.firstOrNull { it.id == evId } ?: evOptions.first()
        val accounts = snap.accounts.map { it.profileName }
        AddTransactionUiState(
            kind = k,
            expression = expr.ifEmpty { "0" },
            categories = defaultExpenseCategories(),
            selectedCategoryIndex = catIndex,
            note = remark,
            accountOptions = accounts,
            selectedAccount = if (acc in accounts) acc else accounts.firstOrNull() ?: "微信支付",
            eventOptions = evOptions,
            selectedEventId = resolvedEv.id,
            selectedEventName = resolvedEv.name,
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
        kind.value = next
    }

    fun onSelectCategory(index: Int) {
        categoryIdx.value = index
    }

    fun onNoteChanged(value: String) {
        val limited = value.take(30)
        noteInput = limited
        note.value = limited
    }

    fun onSelectAccount(accountName: String) {
        selectedAccount.value = accountName
    }

    fun onSelectEvent(eventId: String) {
        selectedEventId.value = eventId
    }

    fun onApplyQuickTemplate(amountText: String, categoryIndex: Int, remark: String) {
        val limited = remark.take(30)
        expression.value = amountText
        categoryIdx.value = categoryIndex
        noteInput = limited
        note.value = limited
    }

    fun onKeyToken(token: String) {
        val cur = expression.value
        when (token) {
            "+", "-" -> {
                if (cur.isEmpty()) return
                val last = cur.last()
                expression.value = if (last == '+' || last == '-') {
                    cur.dropLast(1) + token
                } else {
                    cur + token
                }
            }
            "." -> {
                val tail = cur.split('+', '-').lastOrNull().orEmpty()
                if (!tail.contains('.')) {
                    expression.value = if (tail.isEmpty()) "${cur}0." else "$cur."
                }
            }
            else -> {
                val next = if (cur == "0") token else cur + token
                val tail = next.split('+', '-').lastOrNull().orEmpty()
                val decPart = tail.substringAfter('.', "")
                if (decPart.length <= 2 && tail.substringBefore('.').length <= 7) {
                    expression.value = next
                }
            }
        }
    }

    fun onBackspace() {
        val cur = expression.value
        expression.value = if (cur.length <= 1) "0" else cur.dropLast(1)
    }

    fun onDoneOrEquals(onSavedAndClose: () -> Unit) {
        val state = uiState.value
        val evaluated = evaluateExpressionToBigDecimal(state.expression)
        if (state.hasPendingOperator) {
            expression.value = evaluated.setScale(2, RoundingMode.HALF_UP).toPlainString()
            return
        }
        val cents = evaluated.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
        if (cents > 0L) {
            val cat = state.categories[state.selectedCategoryIndex]
            repository.addTransaction(
                kind = state.kind,
                amountCents = cents,
                categoryName = cat.name,
                glyph = cat.glyph,
                tone = cat.tone,
                accountName = state.selectedAccount,
                eventId = state.selectedEventId,
                note = state.note,
            )
        }
        onSavedAndClose()
    }

    private fun evaluateExpressionToBigDecimal(expr: String): BigDecimal {
        val cleaned = expr.trimEnd('+', '-', '.')
        if (cleaned.isEmpty()) return BigDecimal.ZERO
        var acc = BigDecimal.ZERO
        var op = '+'
        var buf = StringBuilder()
        for (i in cleaned.indices) {
            val c = cleaned[i]
            if ((c == '+' || c == '-') && i > 0) {
                val term = buf.toString().toBigDecimalOrNull() ?: BigDecimal.ZERO
                acc = if (op == '+') acc.add(term) else acc.subtract(term)
                op = c
                buf = StringBuilder()
            } else {
                buf.append(c)
            }
        }
        val lastTerm = buf.toString().toBigDecimalOrNull() ?: BigDecimal.ZERO
        acc = if (op == '+') acc.add(lastTerm) else acc.subtract(lastTerm)
        return acc.max(BigDecimal.ZERO)
    }
}
