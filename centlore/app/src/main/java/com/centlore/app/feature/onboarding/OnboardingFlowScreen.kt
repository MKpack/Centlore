package com.centlore.app.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.centlore.app.R
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.ExpressivePrimaryPillButton
import com.centlore.app.core.designsystem.component.OnboardingStepTopBar
import com.centlore.app.core.designsystem.component.centloreImeAwareBottomPadding
import com.centlore.app.core.designsystem.theme.CentloreMotion.onboardingStepTransform
import com.centlore.app.feature.onboarding.accounts.InitialBalanceStepContent
import com.centlore.app.feature.onboarding.accounts.InitialBalanceViewModel
import com.centlore.app.feature.onboarding.eventname.NameFirstEventStepContent
import com.centlore.app.feature.onboarding.eventname.NameFirstEventViewModel
import com.centlore.app.feature.onboarding.profile.ProfileSetupStepContent
import com.centlore.app.feature.onboarding.profile.ProfileSetupViewModel

// M3 Expressive 首登三步连贯共享框架（02 ↔ 03 ↔ 04）：
// - 顶部 3 段进度条弹性伸缩（32dp ↔ 44dp）+ 底部满宽胶囊按钮位置恒定，零闪跳
// - 主体内容区执行 32dp 水平弹簧位移 + 透明度交叉过渡
@Composable
fun OnboardingFlowRoute(
    initialStep: Int = 0,
    onBackToWelcome: () -> Unit,
    onCompleteToHome: () -> Unit,
    profileViewModel: ProfileSetupViewModel = hiltViewModel(),
    accountsViewModel: InitialBalanceViewModel = hiltViewModel(),
    eventNameViewModel: NameFirstEventViewModel = hiltViewModel(),
) {
    var currentStep by rememberSaveable(initialStep) {
        mutableIntStateOf(initialStep.coerceIn(0, 2))
    }

    val profileState by profileViewModel.uiState.collectAsState()
    val accountsState by accountsViewModel.uiState.collectAsState()
    val eventState by eventNameViewModel.uiState.collectAsState()

    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current

    fun handleBack() {
        focusManager.clearFocus()
        if (currentStep > 0) {
            currentStep -= 1
        } else {
            onBackToWelcome()
        }
    }

    fun handleAdvance() {
        focusManager.clearFocus()
        when (currentStep) {
            0 -> if (profileViewModel.nicknameInput.trim().isNotEmpty()) currentStep = 1
            1 -> if (accountsState.accounts.isNotEmpty()) currentStep = 2
            else -> {
                val finalEventName = eventNameViewModel.eventNameInput.trim()
                if (finalEventName.isNotEmpty()) {
                    eventNameViewModel.completeOnboarding(finalEventName)
                    onCompleteToHome()
                }
            }
        }
    }

    BackHandler(enabled = true) {
        handleBack()
    }

    val canAdvance = when (currentStep) {
        0 -> profileViewModel.nicknameInput.trim().isNotEmpty()
        1 -> accountsState.accounts.isNotEmpty()
        else -> eventNameViewModel.eventNameInput.trim().isNotEmpty()
    }

    CentloreCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .centloreImeAwareBottomPadding()
                .padding(horizontal = 24.dp),
        ) {
            OnboardingStepTopBar(
                currentStep = currentStep,
                onBack = ::handleBack,
            )

            AnimatedContent(
                targetState = currentStep,
                modifier = Modifier
                    .weight(1f)
                    .clipToBounds(),
                transitionSpec = { onboardingStepTransform(density) },
                label = "m3e_onboarding_step_content",
            ) { step ->
                when (step) {
                    0 -> ProfileSetupStepContent(
                        uiState = profileState,
                        nicknameValue = profileViewModel.nicknameInput,
                        onNicknameChanged = profileViewModel::onNicknameChanged,
                        onAvatarSelected = profileViewModel::onAvatarSelected,
                        onSubmit = ::handleAdvance,
                        modifier = Modifier.fillMaxSize(),
                    )

                    1 -> InitialBalanceStepContent(
                        uiState = accountsState,
                        onSelectCurrency = accountsViewModel::selectCurrency,
                        onRowFocusChanged = accountsViewModel::onRowFocusChanged,
                        onBalanceInputChanged = accountsViewModel::onBalanceInputChanged,
                        onReorderAccounts = accountsViewModel::reorderAccounts,
                        onDeleteAccount = accountsViewModel::deleteAccount,
                        onAddAccountFull = accountsViewModel::addAccountFull,
                        onUpdateAccountFull = accountsViewModel::updateAccountFull,
                        onOpenAddDialog = accountsViewModel::openAddAccountDialog,
                        onDismissAddDialog = accountsViewModel::dismissAddAccountDialog,
                        onDraftNameChanged = accountsViewModel::onDraftAccountNameChanged,
                        onDraftBalanceChanged = accountsViewModel::onDraftBalanceChanged,
                        onConfirmAddAccount = accountsViewModel::confirmAddAccount,
                        modifier = Modifier.fillMaxSize(),
                    )

                    else -> NameFirstEventStepContent(
                        uiState = eventState,
                        eventNameValue = eventNameViewModel.eventNameInput,
                        onEventNameChanged = eventNameViewModel::onEventNameChanged,
                        onSubmit = ::handleAdvance,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            ExpressivePrimaryPillButton(
                text = stringResource(
                    if (currentStep < 2) R.string.common_continue else R.string.onboarding_finish_cta,
                ),
                enabled = canAdvance,
                onClick = ::handleAdvance,
                modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "OnboardingFlow Light",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO,
)
@androidx.compose.ui.tooling.preview.Preview(
    name = "OnboardingFlow Dark",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun OnboardingFlowPreview() {
    com.centlore.app.core.designsystem.theme.CentloreTheme {
        CentloreCanvas {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
            ) {
                OnboardingStepTopBar(currentStep = 0, onBack = {})
                ProfileSetupStepContent(
                    uiState = com.centlore.app.feature.onboarding.profile.ProfileSetupUiState(nickname = "潘"),
                    nicknameValue = "潘",
                    onNicknameChanged = {},
                    onAvatarSelected = {},
                    onSubmit = {},
                    modifier = Modifier.weight(1f),
                )
                ExpressivePrimaryPillButton(
                    text = stringResource(R.string.common_continue),
                    enabled = true,
                    onClick = {},
                    modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
                )
            }
        }
    }
}
