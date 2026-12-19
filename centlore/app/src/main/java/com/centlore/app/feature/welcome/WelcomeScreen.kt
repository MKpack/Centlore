package com.centlore.app.feature.welcome

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.WelcomeEchoBlobShape
import com.centlore.app.core.designsystem.component.WelcomeOrganicStageShape
import com.centlore.app.core.designsystem.theme.CentloreTheme
import com.centlore.app.core.designsystem.theme.centloreSharedHeroStage

// 01_欢迎页（纯静态无状态 Composable，不挂载冗余 ViewModel，严格复刻 01_welcome.html）：
// - 中心单一巨型有机流体舞台 WelcomeOrganicStageShape + cent. × lore 叠层标志
// - 竖排《庄子》「日计不足 / 岁计有余 / — 庄子」
// - 点击「开始记录」触发中心有机舞台向 02_个人资料花盘头像平滑共享收缩过渡
@Composable
fun WelcomeScreen(
    onStartRecord: () -> Unit,
    onRestoreBackup: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    CentloreCanvas {
        // 右上角微色相有机呼应斑块
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 68.dp, y = (-72).dp)
                .size(width = 210.dp, height = 190.dp)
                .clip(WelcomeEchoBlobShape)
                .background(cs.surfaceContainerLow),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))

            // 中心巨型有机流体舞台 + 竖排引言
            Column(
                modifier = Modifier.offset(y = (-8).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(34.dp),
            ) {
                Box(
                    modifier = Modifier
                        .centloreSharedHeroStage()
                        .size(width = 316.dp, height = 254.dp)
                        .clip(WelcomeOrganicStageShape)
                        .background(cs.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier.size(width = 260.dp, height = 112.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "lore",
                            modifier = Modifier.offset(x = 26.dp, y = 20.dp),
                            style = TextStyle(
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Normal,
                                fontSize = 86.sp,
                                letterSpacing = 3.sp,
                                color = cs.primary.copy(alpha = 0.26f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        )
                        Row(
                            modifier = Modifier.offset(x = (-24).dp, y = (-12).dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Text(
                                text = "cent",
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 62.sp,
                                    letterSpacing = (-2.2).sp,
                                    color = cs.onPrimaryContainer,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                            Box(
                                modifier = Modifier
                                    .padding(start = 3.dp, bottom = 10.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(cs.primary),
                            )
                        }
                    }
                }

                // 竖排《庄子》（从右至左：日计不足 / 岁计有余 / — 庄子）
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.padding(top = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(14.dp)
                                .background(cs.primary.copy(alpha = 0.55f)),
                        )
                        VerticalSerifColumn(
                            text = stringResource(R.string.welcome_quote_author),
                            fontSizeSp = 13f,
                            gapDp = 4,
                            color = cs.onSurfaceVariant,
                            fontWeight = FontWeight.Normal,
                        )
                    }
                    VerticalSerifColumn(
                        text = stringResource(R.string.welcome_quote_line_2),
                        fontSizeSp = 18f,
                        gapDp = 7,
                        color = cs.onSurface,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 22.dp),
                    )
                    VerticalSerifColumn(
                        text = stringResource(R.string.welcome_quote_line_1),
                        fontSizeSp = 18f,
                        gapDp = 7,
                        color = cs.onSurface,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ExpressivePrimaryPillButton(
                    text = stringResource(R.string.welcome_start_cta),
                    onClick = onStartRecord,
                    heightDp = 60,
                    trailingArrowCircle = true,
                )
                Text(
                    text = stringResource(R.string.welcome_restore_backup),
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onRestoreBackup,
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = cs.onSurfaceVariant,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )
            }
        }
    }
}

@Composable
private fun VerticalSerifColumn(
    text: String,
    fontSizeSp: Float,
    gapDp: Int,
    color: Color,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gapDp.dp),
    ) {
        text.forEach { ch ->
            Text(
                text = ch.toString(),
                style = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontSize = fontSizeSp.sp,
                    fontWeight = fontWeight,
                    color = color,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }
}

@Preview(name = "Light", widthDp = 390, heightDp = 844, showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", widthDp = 390, heightDp = 844, showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WelcomeScreenPreview() {
    CentloreTheme {
        WelcomeScreen(onStartRecord = {})
    }
}
