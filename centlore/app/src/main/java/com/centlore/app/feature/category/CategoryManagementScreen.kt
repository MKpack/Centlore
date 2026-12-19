package com.centlore.app.feature.category

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.ConnectedExpressiveFilterGroup
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.TrashCanIcon
import com.centlore.app.core.designsystem.component.contiguousGroupItemShape
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.TransactionKind
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.DomainTransactionKind

@Composable
fun CategoryManagementRoute(
    onBack: () -> Unit,
) {
    val allCategories by LedgerRepository.categories.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = 支出, 1 = 收入
    var showAddSheet by remember { mutableStateOf(false) }

    val activeKind = if (selectedTab == 0) TransactionKind.EXPENSE else TransactionKind.INCOME
    val domainKind = if (selectedTab == 0) DomainTransactionKind.EXPENSE else DomainTransactionKind.INCOME
    val filtered = remember(allCategories, domainKind) {
        allCategories.filter { !it.isArchived && it.kind == domainKind }
    }

    CategoryManagementScreen(
        selectedTab = selectedTab,
        categories = filtered,
        onBack = onBack,
        onSelectTab = { selectedTab = it },
        onAddCategoryClick = { showAddSheet = true },
        onDeleteCategory = { LedgerRepository.archiveCategory(it.id) },
    )

    if (showAddSheet) {
        AddCustomCategorySheet(
            kind = activeKind,
            onDismiss = { showAddSheet = false },
            onConfirm = { name, glyph, tone ->
                LedgerRepository.addCustomCategory(
                    name = name,
                    kind = activeKind,
                    glyph = glyph,
                    tone = tone,
                )
                showAddSheet = false
            },
        )
    }
}

@Composable
fun CategoryManagementScreen(
    selectedTab: Int,
    categories: List<CategoryRecord>,
    onBack: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onAddCategoryClick: () -> Unit,
    onDeleteCategory: (CategoryRecord) -> Unit,
) {
    val cs = MaterialTheme.colorScheme

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            // 顶栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CircleIconButton(onClick = onBack, contentDescription = stringResource(R.string.common_back)) {
                    ChevronLeftIcon(tint = cs.onSurface, size = 20.dp)
                }
                Text(
                    text = stringResource(R.string.category_mgmt_title),
                    style = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Spacer(Modifier.size(40.dp))
            }

            ConnectedExpressiveFilterGroup(
                options = listOf(
                    stringResource(R.string.category_mgmt_tab_expense),
                    stringResource(R.string.category_mgmt_tab_income),
                ),
                selectedIndex = selectedTab,
                onSelect = onSelectTab,
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.category_mgmt_count_format, categories.size),
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                style = TextStyle(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurfaceVariant,
                ),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                categories.forEachIndexed { idx, cat ->
                    val glyph = runCatching { GlyphKind.valueOf(cat.glyphKey) }.getOrDefault(GlyphKind.MORE_DOTS)
                    val tone = runCatching { FlowerSemanticTone.valueOf(cat.toneKey) }.getOrDefault(FlowerSemanticTone.PRIMARY_CONTAINER)
                    val shape = contiguousGroupItemShape(idx, categories.size)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(cs.surfaceContainerLow)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FlowerDiscIcon(
                            glyph = glyph,
                            tone = tone,
                            size = 42.dp,
                            iconSize = 19.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = cat.name,
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Text(
                                text = cat.statsGroup,
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    color = cs.onSurfaceVariant,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (cat.isPreset) cs.surfaceContainer else cs.primaryContainer)
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (cat.isPreset) {
                                    stringResource(R.string.category_mgmt_preset_badge)
                                } else {
                                    stringResource(R.string.category_mgmt_custom_badge)
                                },
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (cat.isPreset) cs.onSurfaceVariant else cs.onPrimaryContainer,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }

                        // 允许删除用户自定义分类（以及保留至少 1 个分类的前提下隐藏多余项）
                        if (!cat.isPreset) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(cs.errorContainer.copy(alpha = 0.72f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { onDeleteCategory(cat) },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                TrashCanIcon(tint = cs.error, size = 16.dp)
                            }
                        }
                    }
                }
            }

            ExpressivePrimaryPillButton(
                text = stringResource(R.string.category_mgmt_add_cta),
                leadingPlus = true,
                heightDp = 56,
                modifier = Modifier.padding(top = 8.dp, bottom = 14.dp),
                onClick = onAddCategoryClick,
            )
        }
    }
}
