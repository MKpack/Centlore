package com.centlore.app.feature.onboarding.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.AvatarFrameKind
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreUserAvatar
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.LabeledExpressiveInputField
import com.centlore.app.core.designsystem.component.OnboardingStepTopBar
import com.centlore.app.core.designsystem.component.centloreImeAwareBottomPadding
import com.centlore.app.core.designsystem.component.morphProgressShape
import com.centlore.app.core.designsystem.component.rememberBlobToCookieMorph
import com.centlore.app.core.designsystem.theme.CentloreTheme
import com.centlore.app.core.designsystem.theme.centloreSharedHeroStage

// 02_设置你的信息（对齐最新 PRD 与 02_profile.html + 02a_avatar_crop.html）：
// - 无「第 1 步 · 共 3 步」标签，主标题直接为「设置你的信息」
// - 132dp Cookie8Sided 花盘头像舞台 + 精致相机角标，选图后进入独立「头像裁剪页」确定后再回填头像
// - 昵称默认为空且无法跳过，未填写有效昵称时底部「继续」按钮禁用
@Composable
fun ProfileSetupStandaloneRoute(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: ProfileSetupViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .centloreImeAwareBottomPadding()
                .padding(horizontal = 24.dp),
        ) {
            OnboardingStepTopBar(currentStep = null, onBack = onBack)
            ProfileSetupStepContent(
                uiState = uiState,
                nicknameValue = viewModel.nicknameInput,
                onNicknameChanged = viewModel::onNicknameChanged,
                onAvatarSelected = viewModel::onAvatarSelected,
                onSubmit = {
                    focusManager.clearFocus()
                    if (viewModel.nicknameInput.trim().isNotEmpty()) onSaved()
                },
                modifier = Modifier
                    .weight(1f)
                    .clipToBounds(),
            )
            ExpressivePrimaryPillButton(
                text = stringResource(R.string.common_save_changes),
                enabled = viewModel.nicknameInput.trim().isNotEmpty(),
                onClick = {
                    focusManager.clearFocus()
                    onSaved()
                },
                modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProfileSetupStepContent(
    uiState: ProfileSetupUiState,
    nicknameValue: String = uiState.nickname,
    onNicknameChanged: (String) -> Unit,
    onAvatarSelected: (String?) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }

    var morphedToCookie by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        morphedToCookie = true
    }
    val morph = remember { rememberBlobToCookieMorph() }
    val morphProgress by animateFloatAsState(
        targetValue = if (morphedToCookie) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "blob_to_cookie_morph",
    )
    val morphedAvatarShape = remember(morph, morphProgress) {
        morphProgressShape(morph, morphProgress)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            // 选图后先进入头像裁剪页面，点击「确定」后再将裁剪后的本地头像回填
            pendingCropUri = uri
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.profile_setup_title),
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
            text = stringResource(R.string.profile_setup_subtitle),
            style = TextStyle(
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = cs.onSurfaceVariant,
            ),
        )

        Spacer(Modifier.height(28.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CentloreUserAvatar(
                avatarUri = uiState.avatarUri,
                size = 132.dp,
                frameKind = AvatarFrameKind.COOKIE_FLOWER,
                customShapeOverride = morphedAvatarShape,
                showCameraBadge = true,
                contentDescriptionText = stringResource(R.string.profile_setup_avatar_hint),
                onClick = {
                    focusManager.clearFocus()
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                modifier = Modifier.centloreSharedHeroStage(),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.profile_setup_avatar_hint),
                style = TextStyle(
                    fontSize = 12.5.sp,
                    color = cs.onSurfaceVariant,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }

        Spacer(Modifier.height(28.dp))

        LabeledExpressiveInputField(
            label = stringResource(R.string.profile_setup_nickname_label),
            value = nicknameValue,
            onValueChange = onNicknameChanged,
            placeholder = stringResource(R.string.profile_setup_nickname_placeholder),
            showClearButton = nicknameValue.isNotEmpty(),
            onDone = {
                focusManager.clearFocus()
                onSubmit()
            },
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    if (nicknameValue.trim().isEmpty()) {
                        R.string.profile_setup_nickname_required_hint
                    } else {
                        R.string.profile_setup_nickname_allowed_hint
                    },
                ),
                style = TextStyle(
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant.copy(alpha = 0.8f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            Text(
                text = stringResource(R.string.profile_setup_nickname_counter, nicknameValue.length, MAX_NICKNAME_LENGTH),
                style = TextStyle(
                    fontSize = 11.5.sp,
                    color = if (nicknameValue.length >= MAX_NICKNAME_LENGTH) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.7f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }

    pendingCropUri?.let { uriToCrop ->
        AvatarCropDialog(
            sourceUri = uriToCrop,
            onDismiss = { pendingCropUri = null },
            onRepickImage = {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onCropped = { croppedUri ->
                pendingCropUri = null
                onAvatarSelected(croppedUri)
            },
        )
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun ProfileSetupPreview() {
    CentloreTheme {
        CentloreCanvas {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
            ) {
                OnboardingStepTopBar(currentStep = 0, onBack = {})
                ProfileSetupStepContent(
                    uiState = ProfileSetupUiState(),
                    onNicknameChanged = {},
                    onAvatarSelected = {},
                    onSubmit = {},
                    modifier = Modifier.weight(1f),
                )
                ExpressivePrimaryPillButton(
                    text = stringResource(R.string.common_continue),
                    onClick = {},
                    modifier = Modifier.padding(bottom = 22.dp),
                )
            }
        }
    }
}
