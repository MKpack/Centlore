package com.centlore.app

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import com.centlore.app.core.designsystem.component.CentloreSplashOverlay
import com.centlore.app.core.designsystem.theme.CentloreTheme
import com.centlore.app.core.locale.CentloreLocaleManager
import com.centlore.app.core.locale.LocalCentloreLanguageMode
import com.centlore.app.navigation.CentloreDestinations
import com.centlore.app.navigation.CentloreNavHost
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

// 继承 FragmentActivity 以原生支持 AndroidX BiometricPrompt 生物识别解锁
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(CentloreLocaleManager.wrapContext(newBase))
    }

    override fun onStart() {
        super.onStart()
        mainViewModel.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        mainViewModel.onAppBackgrounded()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // 防止通过安装器/调试打开后切后台再点桌面图标时系统叠起第二个 MainActivity 导致“回到首页”
        if (!isTaskRoot &&
            intent?.hasCategory(Intent.CATEGORY_LAUNCHER) == true &&
            intent?.action == Intent.ACTION_MAIN
        ) {
            finish()
            return
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        CentloreLocaleManager.ensureInitialized(this)
        val isRestoringFromBackground = savedInstanceState != null

        // 调试用
        val onboardingStep: Int
        val explicitRoute: String?
        if (BuildConfig.DEBUG) {
            mainViewModel.applyIntentAppearanceMode(intent?.getStringExtra("appearance_mode"))
            val rawRoute = intent?.getStringExtra("start_route")
            onboardingStep = when (rawRoute) {
                "onboarding/profile" -> 0
                "onboarding/accounts" -> 1
                "onboarding/event-name" -> 2
                else -> intent?.getIntExtra("onboarding_step", 0) ?: 0
            }
            explicitRoute = when (rawRoute) {
                "onboarding/profile",
                "onboarding/accounts",
                "onboarding/event-name",
                    -> CentloreDestinations.ONBOARDING_FLOW
                else -> rawRoute
            }
        } else {
            explicitRoute = null
            onboardingStep = 0
        }

        setContent {
            val uiState by mainViewModel.uiState.collectAsState()
            val languageMode by CentloreLocaleManager.languageMode.collectAsState()
            val localizedContext = remember(languageMode) {
                CentloreLocaleManager.createLocalizedContext(this@MainActivity, languageMode)
            }
            val localizedConfig = remember(localizedContext) {
                localizedContext.resources.configuration
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfig,
                LocalCentloreLanguageMode provides languageMode,
            ) {
            CentloreTheme(settings = uiState.themeSettings) {
                if (explicitRoute != null) {
                    CentloreNavHost(
                        startDestination = explicitRoute,
                        initialOnboardingStep = onboardingStep,
                    )
                } else {
                    // 冷启动开屏最小展示节拍；若是后台被系统回收后的恢复重建，则跳过开屏并首帧直挂 NavHost 以完整恢复原页面栈
                    var minSplashBeatDone by rememberSaveable { mutableStateOf(isRestoringFromBackground) }
                    LaunchedEffect(Unit) {
                        if (!minSplashBeatDone) {
                            delay(0.56.seconds)
                            minSplashBeatDone = true
                        }
                    }

                    val dataHydrated = uiState.dataHydrated
                    // 使用 rememberSaveable 持久化起始路由：进程回收后首帧即有值，保证 rememberNavController() 同步还原后台前所在页面与 Tab
                    var savedStartRoute by rememberSaveable { mutableStateOf<String?>(null) }
                    if (savedStartRoute == null && dataHydrated) {
                        savedStartRoute = if (uiState.onboardingCompleted == true) {
                            CentloreDestinations.HOME
                        } else {
                            CentloreDestinations.WELCOME
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        savedStartRoute?.let { resolvedStart ->
                            CentloreNavHost(
                                startDestination = resolvedStart,
                                initialOnboardingStep = onboardingStep,
                            )
                        }

                        AnimatedVisibility(
                            visible = savedStartRoute == null || (!isRestoringFromBackground && (!dataHydrated || !minSplashBeatDone)),
                            exit = fadeOut(tween(300, easing = FastOutSlowInEasing)) +
                                scaleOut(
                                    targetScale = 1.04f,
                                    animationSpec = tween(300, easing = FastOutSlowInEasing),
                                ),
                        ) {
                            CentloreSplashOverlay()
                        }
                    }
                }
            }
            }
        }
    }
}
