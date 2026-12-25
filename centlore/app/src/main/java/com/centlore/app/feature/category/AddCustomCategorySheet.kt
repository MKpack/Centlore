package com.centlore.app.feature.category

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.BuiltInBrandStickers
import com.centlore.app.core.locale.PresetTextLocalizer
import com.centlore.domain.model.CategoryNodeType
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CheckSmallIcon
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.GalleryPhotoIcon
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.centloreImeAwareBottomPadding
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.TransactionKind
import com.centlore.domain.model.CategoryRecord
import kotlinx.coroutines.launch

private val CategoryGlyphChoices = listOf(
    GlyphKind.DINING_BOWL,
    GlyphKind.DRINK_CUP,
    GlyphKind.FRUIT_SNACK,
    GlyphKind.TRANSIT,
    GlyphKind.SHOPPING_BAG,
    GlyphKind.APPAREL_SHIRT,
    GlyphKind.GAMEPAD_PLAY,
    GlyphKind.FITNESS_DUMBBELL,
    GlyphKind.HOUSE_HOME,
    GlyphKind.MONITOR_PC,
    GlyphKind.HEART_MEDICAL,
    GlyphKind.GIFT_SOCIAL,
    GlyphKind.DOLLAR_INCOME,
    GlyphKind.TROPHY_BONUS,
)

private val CategoryToneChoices = listOf(
    FlowerSemanticTone.PRIMARY_CONTAINER,
    FlowerSemanticTone.DINING,
    FlowerSemanticTone.TRANSIT,
    FlowerSemanticTone.SALAD_WECHAT,
    FlowerSemanticTone.SHOPPING_AMBER,
    FlowerSemanticTone.FITNESS_BANK,
)

private val QuickEmojiPicks = listOf("🧋", "☕", "🍋", "🍜", "🍰", "🐱", "🎮", "📚", "✈️", "💊")

private enum class StickerEditorTab(val kindKey: String) {
    BRAND_STICKER("BRAND_STICKER"),
    EMOJI_TEXT("EMOJI_TEXT"),
    LOCAL_IMAGE("LOCAL_IMAGE"),
    GLYPH("GLYPH"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomCategorySheet(
    kind: TransactionKind,
    parentName: String? = null,
    editingCategory: CategoryRecord? = null,
    onPersistStickerImage: suspend (Uri) -> String? = { null },
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        glyph: GlyphKind,
        tone: FlowerSemanticTone,
        stickerKind: String,
        stickerValue: String,
        nodeType: CategoryNodeType,
    ) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    val isSubItemMode = parentName != null || editingCategory?.isSubCategory == true
    var selectedNodeType by remember(editingCategory, isSubItemMode) {
        mutableStateOf(
            when {
                !isSubItemMode -> CategoryNodeType.CATEGORY
                editingCategory != null -> editingCategory.nodeType
                else -> CategoryNodeType.GENERIC
            },
        )
    }
    var nameInput by remember { mutableStateOf(editingCategory?.name.orEmpty()) }
    var selectedGlyph by remember {
        mutableStateOf(
            editingCategory?.glyphKey?.let { runCatching { GlyphKind.valueOf(it) }.getOrNull() }
                ?: if (kind == TransactionKind.INCOME) GlyphKind.DOLLAR_INCOME else GlyphKind.DINING_BOWL,
        )
    }
    var selectedTone by remember {
        mutableStateOf(
            editingCategory?.toneKey?.let { runCatching { FlowerSemanticTone.valueOf(it) }.getOrNull() }
                ?: FlowerSemanticTone.PRIMARY_CONTAINER,
        )
    }
    var activeMode by remember {
        mutableStateOf(
            when (editingCategory?.stickerKind) {
                "BRAND_STICKER" -> StickerEditorTab.BRAND_STICKER
                "EMOJI_TEXT" -> StickerEditorTab.EMOJI_TEXT
                "LOCAL_IMAGE" -> StickerEditorTab.LOCAL_IMAGE
                "GLYPH" -> StickerEditorTab.GLYPH
                else -> if (isSubItemMode) StickerEditorTab.BRAND_STICKER else StickerEditorTab.GLYPH
            },
        )
    }
    var selectedStickerKey by remember {
        mutableStateOf(
            if (editingCategory?.stickerKind == "BRAND_STICKER" && editingCategory.stickerValue.isNotBlank()) {
                editingCategory.stickerValue
            } else {
                BuiltInBrandStickers.first().key
            },
        )
    }
    var emojiInput by remember {
        mutableStateOf(
            if (editingCategory?.stickerKind == "EMOJI_TEXT") editingCategory.stickerValue else "🧋",
        )
    }
    var localImagePath by remember {
        mutableStateOf(
            if (editingCategory?.stickerKind == "LOCAL_IMAGE") editingCategory.stickerValue else "",
        )
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val saved = onPersistStickerImage(uri)
                if (saved != null) {
                    localImagePath = saved
                }
            }
        }
    }

    val effectiveStickerKind = when (activeMode) {
        StickerEditorTab.BRAND_STICKER -> "BRAND_STICKER"
        StickerEditorTab.EMOJI_TEXT -> if (emojiInput.trim().isNotEmpty()) "EMOJI_TEXT" else "GLYPH"
        StickerEditorTab.LOCAL_IMAGE -> if (localImagePath.isNotBlank()) "LOCAL_IMAGE" else "GLYPH"
        StickerEditorTab.GLYPH -> "GLYPH"
    }
    val effectiveStickerValue = when (activeMode) {
        StickerEditorTab.BRAND_STICKER -> selectedStickerKey
        StickerEditorTab.EMOJI_TEXT -> emojiInput.trim().take(2)
        StickerEditorTab.LOCAL_IMAGE -> localImagePath
        StickerEditorTab.GLYPH -> ""
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .centloreClearFocusOnTap()
                .centloreImeAwareBottomPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 顶部实时贴纸预览 + 标题
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CategoryStickerBadge(
                    glyph = selectedGlyph,
                    tone = selectedTone,
                    stickerKind = effectiveStickerKind,
                    stickerValue = effectiveStickerValue,
                    size = 52.dp,
                    iconSize = 22.dp,
                    selected = true,
                )
                val titleText = when {
                    editingCategory != null -> stringResource(R.string.category_sheet_title_edit)
                    parentName != null -> stringResource(R.string.category_sheet_title_sub_format, parentName)
                    kind == TransactionKind.INCOME -> stringResource(R.string.category_sheet_title_income)
                    else -> stringResource(R.string.category_sheet_title_expense)
                }
                Text(
                    text = titleText,
                    style = TextStyle(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }

            LabeledExpressiveInputField(
                label = stringResource(R.string.category_sheet_name_label),
                value = nameInput,
                onValueChange = { nameInput = it.take(12) },
                placeholder = stringResource(R.string.category_sheet_name_placeholder),
            )

            // 二级细项支持明确区分为「品类通称（如粉面、盖饭）」与「门店 / 连锁品牌（如 KFC、瑞幸，可挂载门店商品菜单）」
            if (isSubItemMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLow)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        CategoryNodeType.GENERIC to R.string.category_node_type_generic,
                        CategoryNodeType.MERCHANT to R.string.category_node_type_merchant,
                    ).forEach { (type, lblRes) ->
                        val active = selectedNodeType == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (active) cs.primaryContainer else Color.Transparent)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = { selectedNodeType = type },
                                )
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(lblRes),
                                style = TextStyle(
                                    fontSize = 12.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) cs.primary else cs.onSurfaceVariant,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                }
            }

            // 图标风格切换胶囊：单品贴纸 / 单字Emoji / 相册小图 / 极简线稿
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(cs.surfaceContainerLow)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val tabs = listOf(
                    StickerEditorTab.BRAND_STICKER to R.string.category_sheet_mode_sticker,
                    StickerEditorTab.EMOJI_TEXT to R.string.category_sheet_mode_emoji,
                    StickerEditorTab.LOCAL_IMAGE to R.string.category_sheet_mode_photo,
                    StickerEditorTab.GLYPH to R.string.category_sheet_mode_glyph,
                )
                tabs.forEach { (tab, labelRes) ->
                    val active = tab == activeMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (active) cs.primary else Color.Transparent)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = { activeMode = tab },
                            )
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            maxLines = 1,
                            style = TextStyle(
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) cs.onPrimary else cs.onSurfaceVariant,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                    }
                }
            }

            // 按所选模式展示对应选择器
            when (activeMode) {
                StickerEditorTab.BRAND_STICKER -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BuiltInBrandStickers.chunked(5).forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                rowPresets.forEach { preset ->
                                    val selected = preset.key == selectedStickerKey
                                    val presetDisplayLabel = PresetTextLocalizer.brandStickerLabel(preset.key, preset.label)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        CategoryStickerBadge(
                                            glyph = selectedGlyph,
                                            tone = preset.suggestedTone,
                                            stickerKind = "BRAND_STICKER",
                                            stickerValue = preset.key,
                                            size = 46.dp,
                                            selected = selected,
                                            onClick = {
                                                selectedStickerKey = preset.key
                                                selectedTone = preset.suggestedTone
                                                if (nameInput.isBlank()) {
                                                    nameInput = presetDisplayLabel
                                                }
                                            },
                                        )
                                        Text(
                                            text = presetDisplayLabel,
                                            maxLines = 1,
                                            style = TextStyle(
                                                fontSize = 10.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) cs.primary else cs.onSurfaceVariant,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                }
                                repeat(5 - rowPresets.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                StickerEditorTab.EMOJI_TEXT -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LabeledExpressiveInputField(
                            label = stringResource(R.string.category_sheet_emoji_label),
                            value = emojiInput,
                            onValueChange = { emojiInput = it.take(2) },
                            placeholder = stringResource(R.string.category_sheet_emoji_placeholder),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            QuickEmojiPicks.forEach { emo ->
                                val active = emojiInput == emo
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(if (active) cs.primaryContainer else cs.surfaceContainerLow)
                                        .border(
                                            width = if (active) 1.5.dp else 1.dp,
                                            color = if (active) cs.primary else cs.outlineVariant,
                                            shape = CircleShape,
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { emojiInput = emo },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(text = emo, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                }

                StickerEditorTab.LOCAL_IMAGE -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(cs.surfaceContainerLow)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (localImagePath.isNotBlank()) {
                            CategoryStickerBadge(
                                glyph = selectedGlyph,
                                tone = selectedTone,
                                stickerKind = "LOCAL_IMAGE",
                                stickerValue = localImagePath,
                                size = 48.dp,
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(cs.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                GalleryPhotoIcon(tint = cs.primary, size = 22.dp)
                            }
                        }
                        Text(
                            text = if (localImagePath.isNotBlank()) {
                                stringResource(R.string.category_sheet_photo_change)
                            } else {
                                stringResource(R.string.category_sheet_photo_pick)
                            },
                            style = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary,
                            ),
                        )
                    }
                }

                StickerEditorTab.GLYPH -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CategoryGlyphChoices.chunked(7).forEach { rowGlyphs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                rowGlyphs.forEach { glyph ->
                                    FlowerDiscIcon(
                                        glyph = glyph,
                                        tone = selectedTone,
                                        size = 42.dp,
                                        iconSize = 19.dp,
                                        selected = glyph == selectedGlyph,
                                        onClick = { selectedGlyph = glyph },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 八瓣花盘底色选择
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.category_sheet_color_label),
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurfaceVariant,
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CategoryToneChoices.forEach { tone ->
                        val active = tone == selectedTone
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) cs.primary else cs.outlineVariant,
                                    shape = CircleShape,
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = { selectedTone = tone },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            FlowerDiscIcon(
                                glyph = selectedGlyph,
                                tone = tone,
                                size = 30.dp,
                                iconSize = 14.dp,
                            )
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(cs.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CheckSmallIcon(tint = cs.onPrimary, size = 8.dp)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            ExpressivePrimaryPillButton(
                text = if (editingCategory != null) {
                    stringResource(R.string.category_sheet_save)
                } else {
                    stringResource(R.string.category_sheet_confirm)
                },
                enabled = nameInput.trim().isNotEmpty(),
                heightDp = 54,
                onClick = {
                    val trimmed = nameInput.trim()
                    if (trimmed.isNotEmpty()) {
                        onConfirm(
                            trimmed,
                            selectedGlyph,
                            selectedTone,
                            effectiveStickerKind,
                            effectiveStickerValue,
                            selectedNodeType,
                        )
                    }
                },
            )
        }
    }
}
