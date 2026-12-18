package com.centlore.app.feature.onboarding.eventname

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.OnboardingStepTopBar
import com.centlore.app.core.designsystem.theme.CentloreTheme
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind

// 04_创建你的默认事件（严格复刻 04_default_event.html）：
// - 步骤 3/3 标签 + 30sp 极粗标题 + 副说明
// - 居中 124dp Cookie8Sided 默认事件星芒花盘徽章（点击可触发弹簧轻转反馈）
// - 带外部标签的 20dp 圆角输入框 + 3 枚推荐胶囊（我的日常 / 生活点滴 / 日常开销）
@Composable
fun NameFirstEventStepContent(
    uiState: NameFirstEventUiState,
    eventNameValue: String = uiState.eventName,
    onEventNameChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = 20.dp),
    ) {
        Text(
            text = "第 3 步 · 共 3 步",
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = cs.primary,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "创建你的默认事件",
            style = TextStyle(
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.9).sp,
                color = cs.onSurface,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "每一笔日常花销都会先归入这里，未来也可以随时新建旅行、健身等独立事件。",
            style = TextStyle(
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = cs.onSurfaceVariant,
            ),
        )

        Spacer(Modifier.height(36.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            FlowerDiscIcon(
                glyph = GlyphKind.SPARKLE_STAR,
                tone = FlowerSemanticTone.PRIMARY_CONTAINER,
                size = 124.dp,
                iconSize = 42.dp,
                onClick = {},
            )
        }

        Spacer(Modifier.height(36.dp))

        LabeledExpressiveInputField(
            label = "默认事件名称",
            value = eventNameValue,
            onValueChange = onEventNameChanged,
            placeholder = "我的日常",
            onDone = {
                focusManager.clearFocus()
                if (eventNameValue.trim().isNotEmpty()) onSubmit()
            },
        )

        Spacer(Modifier.height(18.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            uiState.suggestions.forEach { pill ->
                val active = eventNameValue.trim() == pill
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) cs.primaryContainer else cs.surfaceContainerLow)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = { onEventNameChanged(pill) },
                        )
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = pill,
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun NameFirstEventPreview() {
    CentloreTheme {
        CentloreCanvas {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
            ) {
                OnboardingStepTopBar(currentStep = 2, onBack = {})
                NameFirstEventStepContent(
                    uiState = NameFirstEventUiState(),
                    onEventNameChanged = {},
                    onSubmit = {},
                    modifier = Modifier.weight(1f),
                )
                ExpressivePrimaryPillButton(
                    text = "开始记账",
                    onClick = {},
                    modifier = Modifier.padding(bottom = 22.dp),
                )
            }
        }
    }
}
