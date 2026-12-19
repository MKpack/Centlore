package com.centlore.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.designsystem.component.AvatarFrameKind
import com.centlore.app.core.designsystem.component.CentloreBottomBar
import com.centlore.app.core.designsystem.component.CentloreUserAvatar
import com.centlore.app.core.designsystem.component.MainTab
import com.centlore.app.core.designsystem.component.QuickRecordFabMenuOverlay
import com.centlore.app.core.designsystem.theme.CentloreMotion
import com.centlore.app.core.designsystem.theme.LocalNavAnimatedVisibilityScope
import com.centlore.app.core.designsystem.theme.LocalSharedTransitionScope
import com.centlore.app.core.model.TransactionKind
import com.centlore.app.feature.category.CategoryManagementRoute
import com.centlore.app.feature.event.detail.EventDetailRoute
import com.centlore.app.feature.home.HomeRoute
import com.centlore.app.feature.ledger.LedgerRoute
import com.centlore.app.feature.ledger.detail.TransactionDetailRoute
import com.centlore.app.feature.memories.MemoriesMode
import com.centlore.app.feature.memories.MemoriesRoute
import com.centlore.app.feature.onboarding.OnboardingFlowRoute
import com.centlore.app.feature.onboarding.accounts.InitialBalanceStandaloneRoute
import com.centlore.app.feature.onboarding.profile.ProfileSetupStandaloneRoute
import com.centlore.app.feature.profile.ProfileRoute
import com.centlore.app.feature.profile.ProfileSettingsRoute
import com.centlore.app.feature.record.AddTransactionRoute
import com.centlore.app.feature.security.ProtectedPageGate
import com.centlore.app.feature.statistics.StatisticsRoute
import com.centlore.app.feature.theme.ThemeSettingsRoute
import com.centlore.app.feature.welcome.WelcomeScreen
import com.centlore.domain.model.ProtectedDestination
import kotlinx.coroutines.launch

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CentloreNavHost(
    startDestination: String = CentloreDestinations.WELCOME,
    initialOnboardingStep: Int = 0,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route.orEmpty()

    val initialTabPage = when (startDestination) {
        CentloreDestinations.LEDGER -> MainTab.LEDGER.ordinal
        CentloreDestinations.STATISTICS -> MainTab.STATS.ordinal
        CentloreDestinations.MEMORIES,
        CentloreDestinations.MEMORIES_TIMELINE,
        -> MainTab.MEMORIES.ordinal
        else -> MainTab.HOME.ordinal
    }
    val initialHomeEventScope = if (startDestination == CentloreDestinations.HOME_EVENT_VIEW) "ev_nanjing" else null
    val initialMemoriesMode = if (startDestination == CentloreDestinations.MEMORIES_TIMELINE) {
        MemoriesMode.BY_TIMELINE
    } else {
        MemoriesMode.BY_EVENT
    }

    val isParameterizedInitialRoute = startDestination.startsWith("event/detail/") ||
        startDestination.startsWith("modal/add-tx")
    val isMainShellAlias = startDestination in setOf(
        CentloreDestinations.HOME,
        CentloreDestinations.HOME_EVENT_VIEW,
        CentloreDestinations.HOME_QUICK_MENU,
        CentloreDestinations.LEDGER,
        CentloreDestinations.STATISTICS,
        CentloreDestinations.MEMORIES,
        CentloreDestinations.MEMORIES_TIMELINE,
    )
    val hostStartDestination = if (isParameterizedInitialRoute || isMainShellAlias) {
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

    fun openProfileAccounts() {
        val liveRoute = navController.currentDestination?.route.orEmpty()
        if (liveRoute == CentloreDestinations.PROFILE_ACCOUNTS) return
        navController.navigate(CentloreDestinations.PROFILE_ACCOUNTS) {
            launchSingleTop = true
        }
    }

    var showQuickMenu by remember { mutableStateOf(startDestination == CentloreDestinations.HOME_QUICK_MENU) }

    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                NavHost(
                    navController = navController,
                    startDestination = hostStartDestination,
                    enterTransition = {
                        val from = initialState.destination.route.orEmpty()
                        val to = targetState.destination.route.orEmpty()
                        when {
                            to.startsWith("modal/add-tx") -> CentloreMotion.recordSheetEnter()
                            from == CentloreDestinations.ONBOARDING_FLOW && to == CentloreDestinations.HOME ->
                                CentloreMotion.homeReveal()
                            else -> CentloreMotion.pushEnter()
                        }
                    },
                    exitTransition = {
                        val from = initialState.destination.route.orEmpty()
                        val to = targetState.destination.route.orEmpty()
                        when {
                            to.startsWith("modal/add-tx") -> CentloreMotion.recordSheetUnderlyingExit()
                            from == CentloreDestinations.ONBOARDING_FLOW && to == CentloreDestinations.HOME ->
                                CentloreMotion.onboardingCompleteExit()
                            else -> CentloreMotion.pushExit()
                        }
                    },
                    popEnterTransition = {
                        val from = initialState.destination.route.orEmpty()
                        when {
                            from.startsWith("modal/add-tx") -> CentloreMotion.recordSheetUnderlyingPopEnter()
                            else -> CentloreMotion.pushPopEnter()
                        }
                    },
                    popExitTransition = {
                        val from = initialState.destination.route.orEmpty()
                        when {
                            from.startsWith("modal/add-tx") -> CentloreMotion.recordSheetExit()
                            else -> CentloreMotion.pushPopExit()
                        }
                    },
                ) {
                    composable(
                        route = CentloreDestinations.WELCOME,
                        exitTransition = { CentloreMotion.pushExit() },
                        popEnterTransition = { CentloreMotion.pushPopEnter() },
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
                        enterTransition = { CentloreMotion.pushEnter() },
                        exitTransition = {
                            if (targetState.destination.route == CentloreDestinations.HOME) {
                                CentloreMotion.onboardingCompleteExit()
                            } else {
                                CentloreMotion.pushExit()
                            }
                        },
                        popEnterTransition = { CentloreMotion.pushPopEnter() },
                        popExitTransition = { CentloreMotion.pushPopExit() },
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

                    // 四大主 Tab 统一承载于原生 HorizontalPager：跟手流畅、自然惯性切换、绝不误触内部点击与纵横滚动
                    composable(CentloreDestinations.HOME) {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            MainTabsPagerShell(
                                initialPage = initialTabPage,
                                initialHomeEventScope = initialHomeEventScope,
                                initialMemoriesMode = initialMemoriesMode,
                                showQuickMenu = showQuickMenu,
                                onShowQuickMenuChange = { showQuickMenu = it },
                                onAddTransactionClick = { evId ->
                                    navController.navigate(CentloreDestinations.addTransaction(evId))
                                },
                                onEventClick = { id, tab ->
                                    navController.navigate(CentloreDestinations.eventDetail(id, tab))
                                },
                                onTransactionClick = { txId ->
                                    navController.navigate(CentloreDestinations.transactionDetail(txId))
                                },
                                onAvatarClick = ::openProfileAccounts,
                            )
                        }
                    }

                    composable(
                        route = CentloreDestinations.EVENT_DETAIL,
                        arguments = listOf(
                            navArgument("eventId") { type = NavType.StringType },
                            navArgument("tab") {
                                type = NavType.IntType
                                defaultValue = 1
                            },
                        ),
                    ) { entry ->
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            val eventId = entry.arguments?.getString("eventId") ?: "ev_grad_trip"
                            val initialTab = entry.arguments?.getInt("tab") ?: 1
                            EventDetailRoute(
                                eventId = eventId,
                                initialSubTab = initialTab,
                                onBack = { navController.popBackStack() },
                                onRecordIntoEvent = { id -> navController.navigate(CentloreDestinations.addTransaction(id)) },
                                onTransactionClick = { txId -> navController.navigate(CentloreDestinations.transactionDetail(txId)) },
                            )
                        }
                    }

                    composable(
                        route = CentloreDestinations.TRANSACTION_DETAIL,
                        arguments = listOf(navArgument("txId") { type = NavType.StringType }),
                    ) { entry ->
                        val txId = entry.arguments?.getString("txId").orEmpty()
                        TransactionDetailRoute(
                            txId = txId,
                            onBack = { navController.popBackStack() },
                            onOpenEvent = { evId -> navController.navigate(CentloreDestinations.eventDetail(evId)) },
                        )
                    }

                    // + 记一笔页面：从下往上展开、从上往下收起，底层页面保持实底不闪烁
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
                        exitTransition = { CentloreMotion.pushExit() },
                        popEnterTransition = { CentloreMotion.pushPopEnter() },
                        popExitTransition = { CentloreMotion.recordSheetExit() },
                    ) { entry ->
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            AddTransactionRoute(
                                preselectedEventId = entry.arguments?.getString("eventId"),
                                onClose = { navController.popBackStack() },
                            )
                        }
                    }

                    composable(route = CentloreDestinations.PROFILE_ACCOUNTS) {
                        ProtectedPageGate(
                            destination = ProtectedDestination.PROFILE_ACCOUNTS,
                            onCancel = { navController.popBackStack() },
                        ) {
                            ProfileRoute(
                                onBack = { navController.popBackStack() },
                                onEditProfile = { navController.navigate(CentloreDestinations.EDIT_PROFILE_STANDALONE) },
                                onEditAccounts = { navController.navigate(CentloreDestinations.EDIT_ACCOUNTS_STANDALONE) },
                                onOpenSettings = { navController.navigate(CentloreDestinations.PROFILE_SETTINGS) },
                                onOpenThemeSettings = { navController.navigate(CentloreDestinations.THEME_SETTINGS) },
                                onOpenCategoryManagement = { navController.navigate(CentloreDestinations.CATEGORY_MANAGEMENT) },
                            )
                        }
                    }

                    composable(route = CentloreDestinations.PROFILE_SETTINGS) {
                        ProfileSettingsRoute(
                            onBack = { navController.popBackStack() },
                            onOpenCategoryManagement = { navController.navigate(CentloreDestinations.CATEGORY_MANAGEMENT) },
                            onOpenThemeSettings = { navController.navigate(CentloreDestinations.THEME_SETTINGS) },
                        )
                    }

                    composable(route = CentloreDestinations.THEME_SETTINGS) {
                        ThemeSettingsRoute(
                            onBack = { navController.popBackStack() },
                            onQuickRecord = { navController.navigate(CentloreDestinations.addTransaction()) },
                        )
                    }

                    composable(route = CentloreDestinations.CATEGORY_MANAGEMENT) {
                        CategoryManagementRoute(
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(route = CentloreDestinations.EDIT_PROFILE_STANDALONE) {
                        ProfileSetupStandaloneRoute(
                            onBack = { navController.popBackStack() },
                            onSaved = { navController.popBackStack() },
                        )
                    }

                    composable(route = CentloreDestinations.EDIT_ACCOUNTS_STANDALONE) {
                        InitialBalanceStandaloneRoute(
                            onBack = { navController.popBackStack() },
                            onSaved = { navController.popBackStack() },
                        )
                    }
                }

                // 接管系统返回手势，禁用默认预测性返回提前透视
                BackHandler(enabled = showQuickMenu) {
                    showQuickMenu = false
                }
                val canPopBack = backStackEntry != null && navController.previousBackStackEntry != null
                BackHandler(
                    enabled = canPopBack &&
                        !showQuickMenu &&
                        currentRoute != CentloreDestinations.ONBOARDING_FLOW,
                ) {
                    navController.popBackStack()
                }
            }
        }
    }
}

@Composable
private fun MainTabsPagerShell(
    initialPage: Int,
    initialHomeEventScope: String?,
    initialMemoriesMode: MemoriesMode,
    showQuickMenu: Boolean,
    onShowQuickMenuChange: (Boolean) -> Unit,
    onAddTransactionClick: (String?) -> Unit,
    onEventClick: (String, Int) -> Unit,
    onTransactionClick: (String) -> Unit,
    onAvatarClick: () -> Unit,
) {
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, MainTab.entries.lastIndex),
        pageCount = { MainTab.entries.size },
    )
    val coroutineScope = rememberCoroutineScope()
    val globalSnapshot by LedgerRepository.snapshot.collectAsState()
    var activeHomeScopeEventId by remember { mutableStateOf(initialHomeEventScope) }

    val activeTab = MainTab.entries[pagerState.currentPage]
    fun selectTab(tab: MainTab) {
        if (pagerState.currentPage == tab.ordinal) return
        coroutineScope.launch {
            pagerState.animateScrollToPage(tab.ordinal)
        }
    }

    BackHandler(enabled = activeTab != MainTab.HOME && !showQuickMenu) {
        selectTab(MainTab.HOME)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (showQuickMenu) Modifier.blur(14.dp) else Modifier),
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                when (page) {
                    MainTab.HOME.ordinal -> HomeRoute(
                        onSelectTab = ::selectTab,
                        onAddTransactionClick = onAddTransactionClick,
                        onEventClick = onEventClick,
                        onTransactionClick = onTransactionClick,
                        onAvatarClick = onAvatarClick,
                        initialEventScopeId = initialHomeEventScope,
                        initialShowQuickMenu = false,
                        onScopeEventChanged = { activeHomeScopeEventId = it },
                        showBottomBar = false,
                        showTopAvatar = false,
                    )

                    MainTab.LEDGER.ordinal -> LedgerRoute(
                        onSelectTab = ::selectTab,
                        onAddTransactionClick = { onAddTransactionClick(null) },
                        onEventClick = { id -> onEventClick(id, 1) },
                        onTransactionClick = onTransactionClick,
                        onAvatarClick = onAvatarClick,
                        showBottomBar = false,
                        showTopAvatar = false,
                    )

                    MainTab.STATS.ordinal -> StatisticsRoute(
                        onSelectTab = ::selectTab,
                        onAddTransactionClick = { onAddTransactionClick(null) },
                        onTransactionClick = onTransactionClick,
                        onAvatarClick = onAvatarClick,
                        showBottomBar = false,
                        showTopAvatar = false,
                    )

                    else -> MemoriesRoute(
                        onSelectTab = ::selectTab,
                        onAddTransactionClick = { onAddTransactionClick(null) },
                        onEventClick = { id -> onEventClick(id, 0) },
                        onAvatarClick = onAvatarClick,
                        initialMode = initialMemoriesMode,
                        showBottomBar = false,
                        showTopAvatar = false,
                    )
                }
            }

            // 常驻右上角 40dp 头像：四页滑动间固定不动零闪烁，记账面板上滑时自然覆盖在其上
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 6.dp, end = 20.dp),
            ) {
                CentloreUserAvatar(
                    avatarUri = globalSnapshot.userProfile.avatarUri,
                    size = 40.dp,
                    frameKind = AvatarFrameKind.CIRCLE_TOP_BAR,
                    onClick = onAvatarClick,
                )
            }

            // 常驻悬浮底部栏：与 HorizontalPager 实时联动
            CentloreBottomBar(
                currentTab = activeTab,
                onSelectTab = ::selectTab,
                onAddClick = {
                    val eventId = if (activeTab == MainTab.HOME) activeHomeScopeEventId else null
                    onAddTransactionClick(eventId)
                },
                onAddLongPress = { onShowQuickMenuChange(true) },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        AnimatedVisibility(
            visible = showQuickMenu,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            QuickRecordFabMenuOverlay(
                templates = globalSnapshot.quickTemplates,
                onSelectTemplate = { tpl ->
                    val targetEventId = if (activeTab == MainTab.HOME) {
                        activeHomeScopeEventId ?: "ev_default"
                    } else {
                        "ev_default"
                    }
                    LedgerRepository.addTransaction(
                        kind = TransactionKind.EXPENSE,
                        amountCents = tpl.amountCents,
                        categoryName = tpl.categoryName,
                        glyph = tpl.glyph,
                        tone = tpl.tone,
                        accountName = tpl.accountName,
                        eventId = targetEventId,
                        note = tpl.title,
                    )
                    onShowQuickMenuChange(false)
                },
                onOpenFullRecord = {
                    onShowQuickMenuChange(false)
                    val eventId = if (activeTab == MainTab.HOME) activeHomeScopeEventId else null
                    onAddTransactionClick(eventId)
                },
                onDismiss = { onShowQuickMenuChange(false) },
            )
        }
    }
}
