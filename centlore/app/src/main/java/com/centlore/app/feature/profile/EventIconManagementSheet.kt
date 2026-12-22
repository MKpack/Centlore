package com.centlore.app.feature.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.designsystem.component.CategoryStickerBadge
import com.centlore.app.core.designsystem.component.CloseCrossIcon
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.GalleryPhotoIcon
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.TrashCanIcon
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.centloreImeAwareBottomPadding
import com.centlore.app.core.model.BuiltInEventIconPresets
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import kotlinx.coroutines.launch

// 设置 → 「事件图标管理」面板：查看内置事件图标，并自由添加自定义 Emoji/单字 或 相册裁切小图 供新建/编辑事件选用
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventIconManagementSheet(
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val customIcons by LedgerRepository.customEventIcons.collectAsState()

    var mode by remember { mutableIntStateOf(0) } // 0 = Emoji/单字, 1 = 相册小图
    var emojiInput by remember { mutableStateOf("") }
    var photoRelPath by remember { mutableStateOf("") }
    var selectedTone by remember { mutableStateOf(FlowerSemanticTone.PRIMARY_CONTAINER) }

    val toneChoices = listOf(
        FlowerSemanticTone.PRIMARY_CONTAINER,
        FlowerSemanticTone.DINING,
        FlowerSemanticTone.TRANSIT,
        FlowerSemanticTone.SALAD_WECHAT,
        FlowerSemanticTone.SHOPPING_AMBER,
        FlowerSemanticTone.FITNESS_BANK,
    )

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val rel = LedgerRepository.persistStickerImage(context, uri)
                if (!rel.isNullOrBlank()) {
                    photoRelPath = rel
                }
            }
        }
    }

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
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.event_icons_mgmt_title),
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLow)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onDismiss,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    CloseCrossIcon(tint = cs.onSurfaceVariant, size = 14.dp, strokeWidthDp = 2.4.dp)
                }
            }

            // 已添加的自定义事件图标
            if (customIcons.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.event_icons_custom_section_format, customIcons.size),
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    customIcons.forEach { item ->
                        Box(modifier = Modifier.size(56.dp)) {
                            CategoryStickerBadge(
                                glyph = GlyphKind.SPARKLE_STAR,
                                tone = item.tone,
                                stickerKind = item.iconKind,
                                stickerValue = item.iconValue,
                                size = 48.dp,
                                iconSize = 22.dp,
                                modifier = Modifier.align(Alignment.BottomStart),
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(cs.errorContainer)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { LedgerRepository.deleteCustomEventIcon(item.id) },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                TrashCanIcon(tint = cs.error, size = 11.dp)
                            }
                        }
                    }
                }
            }

            // 新增自定义事件图标表单
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cs.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.event_icons_add_title),
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.surface)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        listOf(
                            0 to R.string.category_sheet_mode_emoji,
                            1 to R.string.category_sheet_mode_photo,
                        ).forEach { (idx, lblRes) ->
                            val active = mode == idx
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) cs.primaryContainer else Color.Transparent)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { mode = idx },
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = stringResource(lblRes),
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) cs.primary else cs.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                }

                if (mode == 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CategoryStickerBadge(
                            glyph = GlyphKind.SPARKLE_STAR,
                            tone = selectedTone,
                            stickerKind = if (emojiInput.isNotBlank()) "EMOJI_TEXT" else "GLYPH",
                            stickerValue = emojiInput.trim(),
                            size = 48.dp,
                            iconSize = 22.dp,
                        )
                        LabeledExpressiveInputField(
                            label = stringResource(R.string.category_sheet_emoji_label),
                            value = emojiInput,
                            onValueChange = { emojiInput = it.take(4) },
                            placeholder = stringResource(R.string.category_sheet_emoji_placeholder),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // 花盘底色选择
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        toneChoices.forEach { tone ->
                            val active = selectedTone == tone
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (active) 2.dp else 0.dp,
                                        color = if (active) cs.primary else Color.Transparent,
                                        shape = CircleShape,
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { selectedTone = tone },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                CategoryStickerBadge(
                                    glyph = GlyphKind.SPARKLE_STAR,
                                    tone = tone,
                                    size = 28.dp,
                                    iconSize = 12.dp,
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(cs.surface)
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
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (photoRelPath.isNotBlank()) {
                            CategoryStickerBadge(
                                glyph = GlyphKind.SPARKLE_STAR,
                                tone = selectedTone,
                                stickerKind = "LOCAL_IMAGE",
                                stickerValue = photoRelPath,
                                size = 44.dp,
                                iconSize = 20.dp,
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(cs.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                GalleryPhotoIcon(tint = cs.primary, size = 20.dp)
                            }
                        }
                        Text(
                            text = stringResource(
                                if (photoRelPath.isBlank()) R.string.category_sheet_photo_pick else R.string.category_sheet_photo_change,
                            ),
                            style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = cs.primary),
                        )
                    }
                }

                val canAdd = if (mode == 0) emojiInput.trim().isNotEmpty() else photoRelPath.isNotBlank()
                ExpressivePrimaryPillButton(
                    text = stringResource(R.string.event_icons_add_btn),
                    enabled = canAdd,
                    heightDp = 46,
                    onClick = {
                        if (mode == 0) {
                            val clean = emojiInput.trim()
                            LedgerRepository.addCustomEventIcon(
                                label = clean,
                                iconKind = "EMOJI_TEXT",
                                iconValue = clean,
                                tone = selectedTone,
                            )
                            emojiInput = ""
                        } else if (photoRelPath.isNotBlank()) {
                            LedgerRepository.addCustomEventIcon(
                                label = "相册图标",
                                iconKind = "LOCAL_IMAGE",
                                iconValue = photoRelPath,
                                tone = selectedTone,
                            )
                            photoRelPath = ""
                        }
                    },
                )
            }

            // 内置事件图标预览
            Text(
                text = stringResource(R.string.event_icons_builtin_section),
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant),
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BuiltInEventIconPresets.forEach { preset ->
                    CategoryStickerBadge(
                        glyph = preset.glyph,
                        tone = preset.tone,
                        size = 44.dp,
                        iconSize = 20.dp,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}
