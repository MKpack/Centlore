package com.centlore.app.feature.category

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ChevronDownSmallIcon
import com.centlore.app.core.designsystem.component.ChevronLeftIcon
import com.centlore.app.core.designsystem.component.CircleIconButton
import com.centlore.app.core.designsystem.component.ConnectedExpressiveFilterGroup
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.PencilEditIcon
import com.centlore.app.core.designsystem.component.TrashCanIcon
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
    var showAddLevel1Sheet by remember { mutableStateOf(false) }
    var addingSubForParent by remember { mutableStateOf<CategoryRecord?>(null) }
    var editingCategory by remember { mutableStateOf<CategoryRecord?>(null) }

    val activeKind = if (selectedTab == 0) TransactionKind.EXPENSE else TransactionKind.INCOME
    val domainKind = if (selectedTab == 0) DomainTransactionKind.EXPENSE else DomainTransactionKind.INCOME
    val activeOfKind = remember(allCategories, domainKind) {
        allCategories.filter { !it.isArchived && it.kind == domainKind }
    }
    val level1List = remember(activeOfKind) {
        activeOfKind.filter { !it.isSubCategory }
    }
    val subByParent = remember(activeOfKind) {
        activeOfKind.filter { it.isSubCategory }.groupBy { it.parentId.orEmpty() }
    }

    CategoryManagementScreen(
        selectedTab = selectedTab,
        level1Categories = level1List,
        subCategoriesByParent = subByParent,
        onBack = onBack,
        onSelectTab = { selectedTab = it },
        onAddLevel1Click = { showAddLevel1Sheet = true },
        onAddSubClick = { parent -> addingSubForParent = parent },
        onEditCategory = { cat -> editingCategory = cat },
        onDeleteCategory = { LedgerRepository.archiveCategory(it.id) },
    )

    if (showAddLevel1Sheet) {
        AddCustomCategorySheet(
            kind = activeKind,
            onDismiss = { showAddLevel1Sheet = false },
            onConfirm = { name, glyph, tone, stickerKind, stickerValue ->
                LedgerRepository.addCustomCategory(
                    name = name,
                    kind = activeKind,
                    glyph = glyph,
                    tone = tone,
                    parentId = null,
                    stickerKind = stickerKind,
                    stickerValue = stickerValue,
                )
                showAddLevel1Sheet = false
            },
        )
    }

    addingSubForParent?.let { parent ->
        AddCustomCategorySheet(
            kind = activeKind,
            parentName = parent.name,
            onDismiss = { addingSubForParent = null },
            onConfirm = { name, glyph, tone, stickerKind, stickerValue ->
                LedgerRepository.addCustomCategory(
                    name = name,
                    kind = activeKind,
                    glyph = glyph,
                    tone = tone,
                    parentId = parent.id,
                    stickerKind = stickerKind,
                    stickerValue = stickerValue,
                    statsGroupOverride = parent.statsGroup,
                )
                addingSubForParent = null
            },
        )
    }

    editingCategory?.let { target ->
        AddCustomCategorySheet(
            kind = if (target.kind == DomainTransactionKind.INCOME) TransactionKind.INCOME else TransactionKind.EXPENSE,
            editingCategory = target,
            onDismiss = { editingCategory = null },
            onConfirm = { name, glyph, tone, stickerKind, stickerValue ->
                LedgerRepository.updateCategory(
                    categoryId = target.id,
                    name = name,
                    glyph = glyph,
                    tone = tone,
                    stickerKind = stickerKind,
                    stickerValue = stickerValue,
                )
                editingCategory = null
            },
        )
    }
}

@Composable
fun CategoryManagementScreen(
    selectedTab: Int,
    level1Categories: List<CategoryRecord>,
    subCategoriesByParent: Map<String, List<CategoryRecord>>,
    onBack: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onAddLevel1Click: () -> Unit,
    onAddSubClick: (CategoryRecord) -> Unit,
    onEditCategory: (CategoryRecord) -> Unit,
    onDeleteCategory: (CategoryRecord) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var expandedParentIds by remember(selectedTab) {
        mutableStateOf(setOf("cat_drink", "cat_dining"))
    }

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
                text = stringResource(R.string.category_mgmt_count_format, level1Categories.size),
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
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                level1Categories.forEach { cat ->
                    val glyph = runCatching { GlyphKind.valueOf(cat.glyphKey) }.getOrDefault(GlyphKind.MORE_DOTS)
                    val tone = runCatching { FlowerSemanticTone.valueOf(cat.toneKey) }
                        .getOrDefault(FlowerSemanticTone.PRIMARY_CONTAINER)
                    val children = subCategoriesByParent[cat.id].orEmpty()
                    val isExpanded = cat.id in expandedParentIds

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(cs.surfaceContainerLow),
                    ) {
                        // 一级大类主行（点击展开/收起二级细项贴纸）
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        expandedParentIds = if (isExpanded) {
                                            expandedParentIds - cat.id
                                        } else {
                                            expandedParentIds + cat.id
                                        }
                                    },
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CategoryStickerBadge(
                                glyph = glyph,
                                tone = tone,
                                stickerKind = cat.stickerKind,
                                stickerValue = cat.stickerValue,
                                size = 42.dp,
                                iconSize = 19.dp,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (cat.isPreset) cs.surfaceContainer else cs.primaryContainer)
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = if (cat.isPreset) {
                                                stringResource(R.string.category_mgmt_preset_badge)
                                            } else {
                                                stringResource(R.string.category_mgmt_custom_badge)
                                            },
                                            style = TextStyle(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (cat.isPreset) cs.onSurfaceVariant else cs.onPrimaryContainer,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                }
                                Text(
                                    text = if (children.isNotEmpty()) {
                                        "${cat.statsGroup} · ${stringResource(R.string.category_mgmt_sub_count_format, children.size)}"
                                    } else {
                                        cat.statsGroup
                                    },
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        color = cs.onSurfaceVariant,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                )
                            }

                            if (!cat.isPreset) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(cs.surfaceContainer)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Button,
                                            onClick = { onEditCategory(cat) },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    PencilEditIcon(tint = cs.onSurfaceVariant, size = 14.dp)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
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
                                    TrashCanIcon(tint = cs.error, size = 15.dp)
                                }
                            }

                            ChevronDownSmallIcon(tint = cs.onSurfaceVariant, size = 16.dp)
                        }

                        // 展开区域：该大类下的二级细项 / 品牌贴纸列表 + 添加按钮
                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                children.forEach { sub ->
                                    val subGlyph = runCatching { GlyphKind.valueOf(sub.glyphKey) }.getOrDefault(glyph)
                                    val subTone = runCatching { FlowerSemanticTone.valueOf(sub.toneKey) }.getOrDefault(tone)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(cs.surface)
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CategoryStickerBadge(
                                            glyph = subGlyph,
                                            tone = subTone,
                                            stickerKind = sub.stickerKind,
                                            stickerValue = sub.stickerValue,
                                            size = 38.dp,
                                            iconSize = 17.dp,
                                        )
                                        Text(
                                            text = sub.name,
                                            modifier = Modifier.weight(1f),
                                            style = TextStyle(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = cs.onSurface,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(cs.surfaceContainerLow)
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    role = Role.Button,
                                                    onClick = { onEditCategory(sub) },
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            PencilEditIcon(tint = cs.onSurfaceVariant, size = 13.dp)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(cs.errorContainer.copy(alpha = 0.65f))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    role = Role.Button,
                                                    onClick = { onDeleteCategory(sub) },
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            TrashCanIcon(tint = cs.error, size = 14.dp)
                                        }
                                    }
                                }

                                val dashColor = cs.primary.copy(alpha = 0.45f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(cs.primaryContainer.copy(alpha = 0.32f))
                                        .drawBehind {
                                            drawRoundRect(
                                                color = dashColor,
                                                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                                style = Stroke(
                                                    width = 1.2.dp.toPx(),
                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                                                ),
                                            )
                                        }
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Button,
                                            onClick = { onAddSubClick(cat) },
                                        )
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(R.string.category_mgmt_add_sub_btn),
                                        style = TextStyle(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.primary,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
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
                onClick = onAddLevel1Click,
            )
        }
    }
}
