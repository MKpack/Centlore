package com.centlore.app.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.centlore.app.core.designsystem.component.MainTab
import com.centlore.app.core.designsystem.theme.CentloreMotion
import com.centlore.app.core.designsystem.theme.LocalNavAnimatedVisibilityScope
import com.centlore.app.core.designsystem.theme.LocalSharedTransitionScope
import com.centlore.app.feature.event.detail.EventDetailRoute
import com.centlore.app.feature.home.HomeRoute
import com.centlore.app.feature.ledger.LedgerRoute
import com.centlore.app.feature.memories.MemoriesMode
import com.centlore.app.feature.memories.MemoriesRoute
import com.centlore.app.feature.onboarding.OnboardingFlowRoute
import com.centlore.app.feature.onboarding.accounts.InitialBalanceStandaloneRoute
import com.centlore.app.feature.onboarding.profile.ProfileSetupStandaloneRoute
import com.centlore.app.feature.profile.ProfileRoute
import com.centlore.app.feature.record.AddTransactionRoute
import com.centlore.app.feature.security.ProtectedPageGate
import com.centlore.app.feature.statistics.StatisticsRoute
import com.centlore.app.feature.theme.ThemeSettingsRoute
import com.centlore.app.feature.welcome.WelcomeScreen
import com.centlore.domain.model.ProtectedDestination

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CentloreNavHost(
    startDestination: String = CentloreDestinations.WELCOME,
    initialOnboardingStep: Int = 0,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route.orEmpty()
    val density = LocalDensity.current

    val isParameterizedInitialRoute = startDestination.startsWith("event/detail/") ||
        startDestination.startsWith("modal/add-tx")
    val hostStartDestination = if (isParameterizedInitialRoute) {
        CentloreDestinations.HOME
    } else {
        startDestination
    }

    LaunchedEffect(startDestination) {
        if (isParameterizedInitialRoute) {
            navController.navigate(startDestination) {
                launchSingleTop = true
            }
        }
    }

    fun switchMainTab(tab: MainTab) {
        val target = when (tab) {
            MainTab.HOME -> CentloreDestinations.HOME
            MainTab.LEDGER -> CentloreDestinations.LEDGER
            MainTab.STATS -> CentloreDestinations.STATISTICS
            MainTab.MEMORIES -> CentloreDestinations.MEMORIES
        }
        if (currentRoute == target) return
        navController.navigate(target) {
            popUpTo(CentloreDestinations.HOME) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openProfileAccounts() {
        if (currentRoute == CentloreDestinations.PROFILE_ACCOUNTS) return
        navController.navigate(CentloreDestinations.PROFILE_ACCOUNTS) {
            launchSingleTop = true
        }
    }

    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavHost(
                navController = navController,
                startDestination = hostStartDestination,
                enterTransition = {
                    val from = initialState.destination.route.orEmpty()
                    val to = targetState.destination.route.orEmpty()
                    when {
                        from in CentloreDestinations.MAIN_TABS && to in CentloreDestinations.MAIN_TABS ->
                            CentloreMotion.tabEnter()
                        from == CentloreDestinations.ONBOARDING_FLOW && to == CentloreDestinations.HOME ->
                            CentloreMotion.homeReveal()
                        else -> CentloreMotion.pushEnter()
                    }
                },
                exitTransition = {
                    val from = initialState.destination.route.orEmpty()
                    val to = targetState.destination.route.orEmpty()
                    when {
                        from in CentloreDestinations.MAIN_TABS && to in CentloreDestinations.MAIN_TABS ->
                            CentloreMotion.tabExit()
                        to.startsWith("modal/add-tx") ->
                            CentloreMotion.tabExit()
                        from == CentloreDestinations.ONBOARDING_FLOW && to == CentloreDestinations.HOME ->
                            CentloreMotion.onboardingCompleteExit()
                        else -> CentloreMotion.pushExit()
                    }
                },
                popEnterTransition = {
                    val from = initialState.destination.route.orEmpty()
                    val to = targetState.destination.route.orEmpty()
                    when {
                        from.startsWith("modal/add-tx") -> CentloreMotion.tabEnter()
                        from in CentloreDestinations.MAIN_TABS && to in CentloreDestinations.MAIN_TABS ->
                            CentloreMotion.tabEnter()
                        else -> CentloreMotion.pushPopEnter()
                    }
                },
                popExitTransition = {
                    val from = initialState.destination.route.orEmpty()
                    val to = targetState.destination.route.orEmpty()
                    when {
                        from in CentloreDestinations.MAIN_TABS && to in CentloreDestinations.MAIN_TABS ->
                            CentloreMotion.tabExit()
                        else -> CentloreMotion.pushPopExit()
                    }
                },
            ) {
                composable(
                    route = CentloreDestinations.WELCOME,
                    exitTransition = { CentloreMotion.welcomeExit() },
                    popEnterTransition = { CentloreMotion.welcomePopEnter() },
                ) {
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        WelcomeScreen(
                            onStartRecord = { navController.navigate(CentloreDestinations.ONBOARDING_FLOW) },
                            onRestoreBackup = {
                                navController.navigate(CentloreDestinations.HOME) {
                                    popUpTo(CentloreDestinations.WELCOME) { inclusive = true }
                                }
                            },
                        )
                    }
                }

                composable(
                    route = CentloreDestinations.ONBOARDING_FLOW,
                    enterTransition = { CentloreMotion.fromWelcomeEnter(density) },
                    exitTransition = {
                        if (targetState.destination.route == CentloreDestinations.HOME) {
                            CentloreMotion.onboardingCompleteExit()
                        } else {
                            CentloreMotion.pushExit()
                        }
                    },
                    popExitTransition = { CentloreMotion.toWelcomePopExit(density) },
                ) {
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        OnboardingFlowRoute(
                            initialStep = initialOnboardingStep,
                            onBackToWelcome = { navController.popBackStack() },
                            onCompleteToHome = {
                                navController.navigate(CentloreDestinations.HOME) {
                                    popUpTo(CentloreDestinations.WELCOME) { inclusive = true }
                                }
                            },
                        )
                    }
                }

                composable(CentloreDestinations.HOME) {
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        HomeRoute(
                            onSelectTab = ::switchMainTab,
                            onAddTransactionClick = { evId -> navController.navigate(CentloreDestinations.addTransaction(evId)) },
                            onEventClick = { id -> navController.navigate(CentloreDestinations.eventDetail(id)) },
                            onAvatarClick = ::openProfileAccounts,
                        )
                    }
                }

                composable(CentloreDestinations.HOME_EVENT_VIEW) {
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        HomeRoute(
                            onSelectTab = ::switchMainTab,
                            onAddTransactionClick = { evId -> navController.navigate(CentloreDestinations.addTransaction(evId)) },
                            onEventClick = { id -> navController.navigate(CentloreDestinations.eventDetail(id)) },
                            onAvatarClick = ::openProfileAccounts,
                            initialEventScopeId = "ev_nanjing",
                        )
                    }
                }

                composable(CentloreDestinations.HOME_QUICK_MENU) {
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        HomeRoute(
                            onSelectTab = ::switchMainTab,
                            onAddTransactionClick = { evId -> navController.navigate(CentloreDestinations.addTransaction(evId)) },
                            onEventClick = { id -> navController.navigate(CentloreDestinations.eventDetail(id)) },
                            onAvatarClick = ::openProfileAccounts,
                            initialShowQuickMenu = true,
                        )
                    }
                }

                composable(CentloreDestinations.LEDGER) {
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        LedgerRoute(
                            onSelectTab = ::switchMainTab,
                            onAddTransactionClick = { navController.navigate(CentloreDestinations.addTransaction()) },
                            onEventClick = { id -> navController.navigate(CentloreDestinations.eventDetail(id)) },
                            onAvatarClick = ::openProfileAccounts,
                        )
                    }
                }

                composable(CentloreDestinations.STATISTICS) {
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        StatisticsRoute(
                            onSelectTab = ::switchMainTab,
                            onAddTransactionClick = { navController.navigate(CentloreDestinations.addTransaction()) },
                            onAvatarClick = ::openProfileAccounts,
                        )
                    }
                }

                composable(CentloreDestinations.MEMORIES) {
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        MemoriesRoute(
                            onSelectTab = ::switchMainTab,
                            onAddTransactionClick = { navController.navigate(CentloreDestinations.addTransaction()) },
                            onEventClick = { id -> navController.navigate(CentloreDestinations.eventDetail(id)) },
                            onAvatarClick = ::openProfileAccounts,
                            initialMode = MemoriesMode.BY_EVENT,
                        )
                    }
                }

                composable(CentloreDestinations.MEMORIES_TIMELINE) {
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        MemoriesRoute(
                            onSelectTab = ::switchMainTab,
                            onAddTransactionClick = { navController.navigate(CentloreDestinations.addTransaction()) },
                            onEventClick = { id -> navController.navigate(CentloreDestinations.eventDetail(id)) },
                            onAvatarClick = ::openProfileAccounts,
                            initialMode = MemoriesMode.BY_TIMELINE,
                        )
                    }
                }

                composable(
                    route = CentloreDestinations.EVENT_DETAIL,
                    arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
                    enterTransition = { CentloreMotion.pushEnter() },
                    popExitTransition = { CentloreMotion.pushPopExit() },
                ) { entry ->
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        val eventId = entry.arguments?.getString("eventId") ?: "ev_grad_trip"
                        EventDetailRoute(
                            eventId = eventId,
                            onBack = { navController.popBackStack() },
                            onRecordIntoEvent = { id -> navController.navigate(CentloreDestinations.addTransaction(id)) },
                        )
                    }
                }

                composable(
                    route = CentloreDestinations.RECORD_ROUTE,
                    arguments = listOf(
                        navArgument("eventId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                    enterTransition = { CentloreMotion.recordSheetEnter() },
                    exitTransition = { CentloreMotion.recordSheetExit() },
                    popExitTransition = { CentloreMotion.recordSheetExit() },
                ) { entry ->
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        AddTransactionRoute(
                            preselectedEventId = entry.arguments?.getString("eventId"),
                            onClose = { navController.popBackStack() },
                        )
                    }
                }

                composable(
                    route = CentloreDestinations.PROFILE_ACCOUNTS,
                    enterTransition = { CentloreMotion.pushEnter() },
                    popExitTransition = { CentloreMotion.pushPopExit() },
                ) {
                    ProtectedPageGate(
                        destination = ProtectedDestination.PROFILE_ACCOUNTS,
                        onCancel = { navController.popBackStack() },
                    ) {
                        ProfileRoute(
                            onBack = { navController.popBackStack() },
                            onEditProfile = { navController.navigate(CentloreDestinations.EDIT_PROFILE_STANDALONE) },
                            onEditAccounts = { navController.navigate(CentloreDestinations.EDIT_ACCOUNTS_STANDALONE) },
                            onOpenThemeSettings = { navController.navigate(CentloreDestinations.THEME_SETTINGS) },
                        )
                    }
                }

                composable(
                    route = CentloreDestinations.THEME_SETTINGS,
                    enterTransition = { CentloreMotion.pushEnter() },
                    popExitTransition = { CentloreMotion.pushPopExit() },
                ) {
                    ThemeSettingsRoute(
                        onBack = { navController.popBackStack() },
                        onQuickRecord = { navController.navigate(CentloreDestinations.addTransaction()) },
                    )
                }

                composable(
                    route = CentloreDestinations.EDIT_PROFILE_STANDALONE,
                    enterTransition = { CentloreMotion.pushEnter() },
                    popExitTransition = { CentloreMotion.pushPopExit() },
                ) {
                    ProfileSetupStandaloneRoute(
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() },
                    )
                }

                composable(
                    route = CentloreDestinations.EDIT_ACCOUNTS_STANDALONE,
                    enterTransition = { CentloreMotion.pushEnter() },
                    popExitTransition = { CentloreMotion.pushPopExit() },
                ) {
                    InitialBalanceStandaloneRoute(
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}
