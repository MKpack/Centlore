package com.centlore.app.feature.statistics

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.TransactionRowItem
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.designsystem.util.TABULAR_NUMS
import com.centlore.app.core.designsystem.util.formatCentsGrouped
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.Transaction
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.core.model.observeLocalized
import com.centlore.app.core.model.toUiSnapshot
import com.centlore.domain.usecase.ObserveLedgerDomainSnapshotUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth
import javax.inject.Inject

data class SubItemTransactionsUiState(
    val parentSliceName: String = "",
    val subItemName: String = "",
    val period: StatsPeriodTab = StatsPeriodTab.MONTH,
    val year: Int = YearMonth.now().year,
    val month: Int = YearMonth.now().monthValue,
    val amountCents: Long = 0L,
    val percentInSlice: Int = 0,
    val glyph: GlyphKind = GlyphKind.DINING_BOWL,
    val tone: FlowerSemanticTone = FlowerSemanticTone.PRIMARY_CONTAINER,
    val stickerKind: String = "GLYPH",
    val stickerValue: String = "",
    val transactions: List<Transaction> = emptyList(),
)

@HiltViewModel
class SubItemTransactionsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeLedgerDomainSnapshot: ObserveLedgerDomainSnapshotUseCase,
) : ViewModel() {

    private val kind: StatsKindTab = runCatching {
        StatsKindTab.valueOf(savedStateHandle["kind"] ?: StatsKindTab.EXPENSE.name)
    }.getOrDefault(StatsKindTab.EXPENSE)

    private val period: StatsPeriodTab = runCatching {
        StatsPeriodTab.valueOf(savedStateHandle["period"] ?: StatsPeriodTab.MONTH.name)
    }.getOrDefault(StatsPeriodTab.MONTH)

    private val dimension: StatsDimensionTab = runCatching {
        StatsDimensionTab.valueOf(savedStateHandle["dimension"] ?: StatsDimensionTab.BY_CATEGORY.name)
    }.getOrDefault(StatsDimensionTab.BY_CATEGORY)

    private val year: Int = savedStateHandle["year"] ?: YearMonth.now().year
    private val month: Int = (savedStateHandle["month"] ?: YearMonth.now().monthValue).coerceIn(1, 12)
    private val sliceName: String = Uri.decode(savedStateHandle["sliceName"] ?: "")
    private val subItemName: String = Uri.decode(savedStateHandle["subItemName"] ?: "")
    private val initialDomain = observeLedgerDomainSnapshot.currentSnapshotOrDefault()

    private fun composeState(snap: com.centlore.app.core.model.LedgerSnapshot): SubItemTransactionsUiState {
        val anchorYm = YearMonth.of(year, month)
        val scopedTxs = StatsAggregationEngine.scopedTransactions(snap, period, kind, anchorYm)
        val slices = StatsAggregationEngine.buildSlices(snap, scopedTxs, kind, dimension)
        val targetSlice = slices.firstOrNull { it.name == sliceName }
        val entry = targetSlice?.subItemRanking?.firstOrNull { it.name == subItemName }
        return SubItemTransactionsUiState(
            parentSliceName = targetSlice?.name ?: sliceName,
            subItemName = entry?.name ?: subItemName,
            period = period,
            year = year,
            month = month,
            amountCents = entry?.amountCents ?: 0L,
            percentInSlice = entry?.percent ?: 0,
            glyph = entry?.glyph ?: targetSlice?.glyph ?: GlyphKind.DINING_BOWL,
            tone = entry?.tone ?: targetSlice?.tone ?: FlowerSemanticTone.PRIMARY_CONTAINER,
            stickerKind = entry?.stickerKind ?: "GLYPH",
            stickerValue = entry?.stickerValue.orEmpty(),
            transactions = entry?.transactions.orEmpty(),
        )
    }

    val uiState: StateFlow<SubItemTransactionsUiState> =
        observeLedgerDomainSnapshot.observeLocalized()
            .map { composeState(it.toUiSnapshot()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = composeState(initialDomain.toUiSnapshot()),
            )
}

@Composable
fun SubItemTransactionsRoute(
    onBack: () -> Unit,
    onTransactionClick: (String) -> Unit,
    viewModel: SubItemTransactionsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    SubItemTransactionsScreen(
        uiState = uiState,
        onBack = onBack,
        onTransactionClick = onTransactionClick,
    )
}

@Composable
fun SubItemTransactionsScreen(
    uiState: SubItemTransactionsUiState,
    onBack: () -> Unit,
    onTransactionClick: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val periodBadge = if (uiState.period == StatsPeriodTab.MONTH) {
        stringResource(R.string.ledger_calendar_year_month_format, uiState.year, uiState.month)
    } else {
        stringResource(R.string.stats_year_only_format, uiState.year)
    }

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 14.dp),
            ) {
                CircleIconButton(
                    onClick = onBack,
                    contentDescription = stringResource(R.string.common_back),
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                }

                Text(
                    text = uiState.subItemName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 56.dp),
                    style = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLow)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = periodBadge,
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurfaceVariant,
                            fontFeatureSettings = TABULAR_NUMS,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                item(key = "subitem_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(cs.primaryContainer)
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CategoryStickerBadge(
                            glyph = uiState.glyph,
                            tone = uiState.tone,
                            stickerKind = uiState.stickerKind,
                            stickerValue = uiState.stickerValue,
                            size = 48.dp,
                            iconSize = 21.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "${uiState.parentSliceName} · ${uiState.percentInSlice}%",
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.78f),
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Text(
                                text = "¥ ${formatCentsGrouped(uiState.amountCents)}",
                                style = TextStyle(
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-0.8).sp,
                                    color = cs.onPrimaryContainer,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = stringResource(R.string.stats_drilldown_recent_title),
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                        style = TextStyle(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                        ),
                    )
                }

                if (uiState.transactions.isEmpty()) {
                    item(key = "subitem_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(cs.surfaceContainerLow)
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.stats_drilldown_empty),
                                style = TextStyle(fontSize = 13.5.sp, color = cs.onSurfaceVariant),
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = uiState.transactions,
                        key = { _, tx -> tx.id },
                    ) { idx, tx ->
                        Column {
                            TransactionRowItem(
                                transaction = tx,
                                shape = contiguousGroupItemShape(idx, uiState.transactions.size),
                                showEventBadge = true,
                                showDateWithTime = true,
                                onClick = { onTransactionClick(tx.id) },
                            )
                            if (idx < uiState.transactions.lastIndex) {
                                Spacer(Modifier.height(3.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "SubItem Bills Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "SubItem Bills Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun SubItemTransactionsPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        SubItemTransactionsScreen(
            uiState = SubItemTransactionsUiState(
                parentSliceName = "餐饮美食",
                subItemName = "肯德基",
                amountCents = 7_600L,
                percentInSlice = 40,
                transactions = listOf(
                    Transaction(
                        id = "tx_s1",
                        title = "疯狂星期四",
                        kind = TransactionKind.EXPENSE,
                        categoryName = "肯德基",
                        parentCategoryName = "餐饮",
                        statsGroup = "餐饮美食",
                        glyph = GlyphKind.DINING_BOWL,
                        tone = FlowerSemanticTone.DINING,
                        accountName = "微信支付",
                        amountCents = 3_800L,
                        timeOrDateLabel = "12:30",
                        dateGroupLabel = "今天",
                    ),
                    Transaction(
                        id = "tx_s2",
                        title = "周末套餐",
                        kind = TransactionKind.EXPENSE,
                        categoryName = "肯德基",
                        parentCategoryName = "餐饮",
                        statsGroup = "餐饮美食",
                        glyph = GlyphKind.DINING_BOWL,
                        tone = FlowerSemanticTone.DINING,
                        accountName = "支付宝",
                        amountCents = 3_800L,
                        timeOrDateLabel = "18:10",
                        dateGroupLabel = "12月20日",
                    ),
                ),
            ),
            onBack = {},
            onTransactionClick = {},
        )
    }
}
