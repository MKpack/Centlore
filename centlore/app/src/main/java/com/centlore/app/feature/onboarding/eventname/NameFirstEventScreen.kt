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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.FlowerDiscIcon
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.OnboardingStepTopBar
import com.centlore.app.core.designsystem.theme.CentloreTheme
import com.centlore.app.core.model.FlowerSemanticTone
import com.centlore.app.core.model.GlyphKind

// 04_创建你的默认事件：
// - 无步骤标签，直接展示 30sp 极粗标题 + 副说明
// - 居中 124dp Cookie8Sided 默认事件日录手账徽章（点击可触发弹簧轻转反馈）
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
            .padding(top = 12.dp, bottom = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.default_event_title),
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
            text = stringResource(R.string.default_event_subtitle),
            style = TextStyle(
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = cs.onSurfaceVariant,
            ),
        )

        Spacer(Modifier.height(28.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            FlowerDiscIcon(
                glyph = GlyphKind.DAILY_JOURNAL,
                tone = FlowerSemanticTone.PRIMARY_CONTAINER,
                size = 124.dp,
                iconSize = 54.dp,
                onClick = {},
            )
        }

        Spacer(Modifier.height(28.dp))

        LabeledExpressiveInputField(
            label = stringResource(R.string.default_event_field_label),
            value = eventNameValue,
            onValueChange = onEventNameChanged,
            placeholder = stringResource(R.string.default_event_default_name),
            onDone = {
                focusManager.clearFocus()
                if (eventNameValue.trim().isNotEmpty()) onSubmit()
            },
        )

        Spacer(Modifier.height(18.dp))

        val suggestionPills = listOf(
            stringResource(R.string.default_event_suggestion_1),
            stringResource(R.string.default_event_suggestion_2),
            stringResource(R.string.default_event_suggestion_3),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            suggestionPills.forEach { pill ->
                val active = eventNameValue.trim() == pill
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) cs.primaryContainer else cs.surfaceContainerLow)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                focusManager.clearFocus()
                                onEventNameChanged(pill)
                            },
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
                    text = stringResource(R.string.onboarding_finish_cta),
                    onClick = {},
                    modifier = Modifier.padding(bottom = 22.dp),
                )
            }
        }
    }
}
