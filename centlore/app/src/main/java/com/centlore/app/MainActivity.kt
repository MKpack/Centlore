package com.centlore.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.fragment.app.FragmentActivity
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.theme.AppearanceMode
import com.centlore.app.core.designsystem.theme.CentloreTheme
import com.centlore.app.navigation.CentloreDestinations
import com.centlore.app.navigation.CentloreNavHost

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
                } else if (!startupReady || onboardingCompleted == null) {
                    // 等待 DataStore 首帧读取完成（通常 < 15ms），避免已登录用户冷启动闪现欢迎页
                    CentloreCanvas {}
                } else {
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
            }
        }
    }
}
