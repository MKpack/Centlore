package com.centlore.app.feature.category

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.centlore.app.core.designsystem.component.CheckSmallIcon
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.centloreClearFocusOnTap
import com.centlore.app.core.designsystem.component.centloreImeAwareBottomPadding
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind
import com.centlore.app.core.model.TransactionKind

private val CategoryGlyphChoices = listOf(
    GlyphKind.COFFEE,
    GlyphKind.SALAD_BASKET,
    GlyphKind.TRANSIT,
    GlyphKind.SHOPPING_BAG,
    GlyphKind.PLAY_CIRCLE,
    GlyphKind.HOUSE_HOME,
    GlyphKind.HEART_MEDICAL,
    GlyphKind.GIFT_SOCIAL,
    GlyphKind.FITNESS_DUMBBELL,
    GlyphKind.MONITOR_PC,
    GlyphKind.PLANE,
    GlyphKind.CLOCK_LEISURE,
    GlyphKind.DOLLAR_INCOME,
    GlyphKind.SPARKLE_STAR,
)

private val CategoryToneChoices = listOf(
    FlowerSemanticTone.PRIMARY_CONTAINER,
    FlowerSemanticTone.DINING,
    FlowerSemanticTone.TRANSIT,
    FlowerSemanticTone.SALAD_WECHAT,
    FlowerSemanticTone.SHOPPING_AMBER,
    FlowerSemanticTone.FITNESS_BANK,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomCategorySheet(
    kind: TransactionKind,
    onDismiss: () -> Unit,
    onConfirm: (name: String, glyph: GlyphKind, tone: FlowerSemanticTone) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var nameInput by remember { mutableStateOf("") }
    var selectedGlyph by remember {
        mutableStateOf(if (kind == TransactionKind.INCOME) GlyphKind.DOLLAR_INCOME else GlyphKind.SPARKLE_STAR)
    }
    var selectedTone by remember { mutableStateOf(FlowerSemanticTone.PRIMARY_CONTAINER) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .centloreClearFocusOnTap()
                .centloreImeAwareBottomPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlowerDiscIcon(
                    glyph = selectedGlyph,
                    tone = selectedTone,
                    size = 48.dp,
                    iconSize = 22.dp,
                    selected = true,
                )
                Text(
                    text = if (kind == TransactionKind.INCOME) {
                        stringResource(R.string.category_sheet_title_income)
                    } else {
                        stringResource(R.string.category_sheet_title_expense)
                    },
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = cs.onSurface,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }

            LabeledExpressiveInputField(
                label = stringResource(R.string.category_sheet_name_label),
                value = nameInput,
                onValueChange = { nameInput = it.take(8) },
                placeholder = stringResource(R.string.category_sheet_name_placeholder),
            )

            // 图标选择网格
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.category_sheet_icon_label),
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurfaceVariant,
                    ),
                )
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

            // 语义色系选择
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                text = stringResource(R.string.category_sheet_confirm),
                enabled = nameInput.trim().isNotEmpty(),
                heightDp = 54,
                onClick = {
                    val trimmed = nameInput.trim()
                    if (trimmed.isNotEmpty()) {
                        onConfirm(trimmed, selectedGlyph, selectedTone)
                    }
                },
            )
        }
    }
}
