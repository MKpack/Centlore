package com.centlore.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.designsystem.component.CentloreSplashOverlay
import com.centlore.app.core.designsystem.theme.AppearanceMode
import com.centlore.app.core.designsystem.theme.CentloreTheme
import com.centlore.app.navigation.CentloreDestinations
import com.centlore.app.navigation.CentloreNavHost
import kotlinx.coroutines.delay

// 继承 FragmentActivity 以原生支持 AndroidX BiometricPrompt 生物识别解锁
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        when (intent?.getStringExtra("appearance_mode")?.lowercase()) {
            "dark" -> LedgerRepository.setAppearanceMode(AppearanceMode.DARK)
            "light" -> LedgerRepository.setAppearanceMode(AppearanceMode.LIGHT)
            "system" -> LedgerRepository.setAppearanceMode(AppearanceMode.SYSTEM)
        }

        val rawRoute = intent?.getStringExtra("start_route")
        val onboardingStep = when (rawRoute) {
            "onboarding/profile" -> 0
            "onboarding/accounts" -> 1
            "onboarding/event-name" -> 2
            else -> intent?.getIntExtra("onboarding_step", 0) ?: 0
        }
        val explicitRoute = when (rawRoute) {
            "onboarding/profile",
            "onboarding/accounts",
            "onboarding/event-name",
            -> CentloreDestinations.ONBOARDING_FLOW
            else -> rawRoute
        }

        setContent {
            val themeSettings by LedgerRepository.themeSettings.collectAsState()
            val startupReady by LedgerRepository.startupReady.collectAsState()
            val onboardingCompleted by LedgerRepository.onboardingCompleted.collectAsState()

            CentloreTheme(settings = themeSettings) {
                if (explicitRoute != null) {
                    CentloreNavHost(
                        startDestination = explicitRoute,
                        initialOnboardingStep = onboardingStep,
                    )
                } else {
                    // 冷启动开屏最小展示节拍，让 SQLCipher + DataStore 加载与品牌入场动画无缝衔接，避免白屏闪切
                    var minSplashBeatDone by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        delay(560L)
                        minSplashBeatDone = true
                    }

                    val dataHydrated = startupReady && onboardingCompleted != null
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (dataHydrated) {
                            // 锁定本次会话起始路由，防止首登完成写回 true 时 NavHost 重置起始目的地
                            val resolvedStart = remember {
                                if (onboardingCompleted == true) {
                                    CentloreDestinations.HOME
                                } else {
                                    CentloreDestinations.WELCOME
                                }
                            }
                            CentloreNavHost(
                                startDestination = resolvedStart,
                                initialOnboardingStep = onboardingStep,
                            )
                        }

                        AnimatedVisibility(
                            visible = !dataHydrated || !minSplashBeatDone,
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
