package com.centlore.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import com.centlore.app.core.data.LedgerRepository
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
        val (initialRoute, onboardingStep) = when (rawRoute) {
            "onboarding/profile" -> CentloreDestinations.ONBOARDING_FLOW to 0
            "onboarding/accounts" -> CentloreDestinations.ONBOARDING_FLOW to 1
            "onboarding/event-name" -> CentloreDestinations.ONBOARDING_FLOW to 2
            null -> CentloreDestinations.WELCOME to (intent?.getIntExtra("onboarding_step", 0) ?: 0)
            else -> rawRoute to (intent?.getIntExtra("onboarding_step", 0) ?: 0)
        }

        setContent {
            val themeSettings by LedgerRepository.themeSettings.collectAsState()
            CentloreTheme(settings = themeSettings) {
                CentloreNavHost(
                    startDestination = initialRoute,
                    initialOnboardingStep = onboardingStep,
                )
            }
        }
    }
}
