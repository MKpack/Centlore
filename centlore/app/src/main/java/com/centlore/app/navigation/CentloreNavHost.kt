package com.centlore.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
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
        // 实时读取 navController 当前路由，避免被手势协程捕获过期路由导致无法滑回首页
        val liveRoute = navController.currentDestination?.route.orEmpty()
        if (liveRoute == target) return
        navController.navigate(target) {
            popUpTo(CentloreDestinations.HOME) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openProfileAccounts() {
        val liveRoute = navController.currentDestination?.route.orEmpty()
        if (liveRoute == CentloreDestinations.PROFILE_ACCOUNTS) return
        navController.navigate(CentloreDestinations.PROFILE_ACCOUNTS) {
            launchSingleTop = true
        }
    }

    val effectiveRoute = currentRoute.ifEmpty { hostStartDestination }
    val activeMainTab = when (effectiveRoute) {
        CentloreDestinations.HOME,
        CentloreDestinations.HOME_EVENT_VIEW,
        CentloreDestinations.HOME_QUICK_MENU,
        -> MainTab.HOME
        CentloreDestinations.LEDGER -> MainTab.LEDGER
        CentloreDestinations.STATISTICS -> MainTab.STATS
        CentloreDestinations.MEMORIES,
        CentloreDestinations.MEMORIES_TIMELINE,
        -> MainTab.MEMORIES
        else -> null
    }
    var activeHomeScopeEventId by remember { mutableStateOf<String?>(null) }
    var showQuickMenu by remember { mutableStateOf(startDestination == CentloreDestinations.HOME_QUICK_MENU) }

    val globalSnapshot by LedgerRepository.snapshot.collectAsState()
    val latestActiveTab by rememberUpdatedState(activeMainTab)
    val latestSwitchTab by rememberUpdatedState(::switchMainTab)

    fun routeTabOrdinal(route: String): Int = when (route) {
        CentloreDestinations.HOME, CentloreDestinations.HOME_EVENT_VIEW, CentloreDestinations.HOME_QUICK_MENU -> 0
        CentloreDestinations.LEDGER -> 1
        CentloreDestinations.STATISTICS -> 2
        CentloreDestinations.MEMORIES, CentloreDestinations.MEMORIES_TIMELINE -> 3
        else -> -1
    }

    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (showQuickMenu) Modifier.blur(14.dp) else Modifier)
                        .pointerInput(Unit) {
                            val thresholdPx = 64.dp.toPx()
                            val touchSlopPx = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val startTab = latestActiveTab ?: return@awaitEachGesture
                                var totalDx = 0f
                                var totalDy = 0f
                                var cancelled = false

                                while (true) {
                                    // 在 Main 阶段读取事件：若子级横向滑动控件（照片条、趋势卡等）已消费事件，则主动让位不抢手势
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                        ?: break
                                    if (!change.pressed) break
                                    if (change.isConsumed) {
                                        cancelled = true
                                        break
                                    }
                                    val delta = change.positionChange()
                                    totalDx += delta.x
                                    totalDy += delta.y
                                    if (abs(totalDy) > touchSlopPx && abs(totalDy) > abs(totalDx) * 1.15f) {
                                        cancelled = true
                                        break
                                    }
                                }

                                if (!cancelled &&
                                    abs(totalDx) >= thresholdPx &&
                                    abs(totalDx) > abs(totalDy) * 1.45f
                                ) {
                                    val tabs = MainTab.entries
                                    val curIdx = startTab.ordinal
                                    if (totalDx < 0f && curIdx < tabs.lastIndex) {
                                        latestSwitchTab(tabs[curIdx + 1])
                                    } else if (totalDx > 0f && curIdx > 0) {
                                        latestSwitchTab(tabs[curIdx - 1])
                                    }
                                }
                            }
                        },
                ) {
                    NavHost(
                navController = navController,
                startDestination = hostStartDestination,
                enterTransition = {
                    val from = initialState.destination.route.orEmpty()
                    val to = targetState.destination.route.orEmpty()
                    val fromIdx = routeTabOrdinal(from)
                    val toIdx = routeTabOrdinal(to)
                    when {
                        fromIdx >= 0 && toIdx >= 0 ->
                            CentloreMotion.tabEnter(forward = toIdx >= fromIdx)
                        from == CentloreDestinations.ONBOARDING_FLOW && to == CentloreDestinations.HOME ->
                            CentloreMotion.homeReveal()
                        else -> CentloreMotion.pushEnter()
                    }
                },
                exitTransition = {
                    val from = initialState.destination.route.orEmpty()
                    val to = targetState.destination.route.orEmpty()
                    val fromIdx = routeTabOrdinal(from)
                    val toIdx = routeTabOrdinal(to)
                    when {
                        fromIdx >= 0 && toIdx >= 0 ->
                            CentloreMotion.tabExit(forward = toIdx >= fromIdx)
                        from == CentloreDestinations.ONBOARDING_FLOW && to == CentloreDestinations.HOME ->
                            CentloreMotion.onboardingCompleteExit()
                        else -> CentloreMotion.pushExit()
                    }
                },
                popEnterTransition = {
                    val from = initialState.destination.route.orEmpty()
                    val to = targetState.destination.route.orEmpty()
                    val fromIdx = routeTabOrdinal(from)
                    val toIdx = routeTabOrdinal(to)
                    when {
                        fromIdx >= 0 && toIdx >= 0 ->
                            CentloreMotion.tabEnter(forward = toIdx >= fromIdx)
                        else -> CentloreMotion.pushPopEnter()
                    }
                },
                popExitTransition = {
                    val from = initialState.destination.route.orEmpty()
                    val to = targetState.destination.route.orEmpty()
                    val fromIdx = routeTabOrdinal(from)
                    val toIdx = routeTabOrdinal(to)
                    when {
                        fromIdx >= 0 && toIdx >= 0 ->
                            CentloreMotion.tabExit(forward = toIdx >= fromIdx)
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

                composable(CentloreDestinations.HOME) {
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        HomeRoute(
                            onSelectTab = ::switchMainTab,
                            onAddTransactionClick = { evId -> navController.navigate(CentloreDestinations.addTransaction(evId)) },
                            onEventClick = { id, tab -> navController.navigate(CentloreDestinations.eventDetail(id, tab)) },
                            onTransactionClick = { txId -> navController.navigate(CentloreDestinations.transactionDetail(txId)) },
                            onAvatarClick = ::openProfileAccounts,
                            onScopeEventChanged = { activeHomeScopeEventId = it },
                            showBottomBar = false,
                            showTopAvatar = false,
                        )
                    }
                }

                composable(CentloreDestinations.HOME_EVENT_VIEW) {
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        HomeRoute(
                            onSelectTab = ::switchMainTab,
                            onAddTransactionClick = { evId -> navController.navigate(CentloreDestinations.addTransaction(evId)) },
                            onEventClick = { id, tab -> navController.navigate(CentloreDestinations.eventDetail(id, tab)) },
                            onTransactionClick = { txId -> navController.navigate(CentloreDestinations.transactionDetail(txId)) },
                            onAvatarClick = ::openProfileAccounts,
                            initialEventScopeId = "ev_nanjing",
                            onScopeEventChanged = { activeHomeScopeEventId = it },
                            showBottomBar = false,
                            showTopAvatar = false,
                        )
                    }
                }

                composable(CentloreDestinations.HOME_QUICK_MENU) {
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        HomeRoute(
                            onSelectTab = ::switchMainTab,
                            onAddTransactionClick = { evId -> navController.navigate(CentloreDestinations.addTransaction(evId)) },
                            onEventClick = { id, tab -> navController.navigate(CentloreDestinations.eventDetail(id, tab)) },
                            onTransactionClick = { txId -> navController.navigate(CentloreDestinations.transactionDetail(txId)) },
                            onAvatarClick = ::openProfileAccounts,
                            initialShowQuickMenu = false,
                            onScopeEventChanged = { activeHomeScopeEventId = it },
                            showBottomBar = false,
                            showTopAvatar = false,
                        )
                    }
                }

                composable(CentloreDestinations.LEDGER) {
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        LedgerRoute(
                            onSelectTab = ::switchMainTab,
                            onAddTransactionClick = { navController.navigate(CentloreDestinations.addTransaction()) },
                            onEventClick = { id -> navController.navigate(CentloreDestinations.eventDetail(id)) },
                            onTransactionClick = { txId -> navController.navigate(CentloreDestinations.transactionDetail(txId)) },
                            onAvatarClick = ::openProfileAccounts,
                            showBottomBar = false,
                            showTopAvatar = false,
                        )
                    }
                }

                composable(CentloreDestinations.STATISTICS) {
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        StatisticsRoute(
                            onSelectTab = ::switchMainTab,
                            onAddTransactionClick = { navController.navigate(CentloreDestinations.addTransaction()) },
                            onTransactionClick = { txId -> navController.navigate(CentloreDestinations.transactionDetail(txId)) },
                            onAvatarClick = ::openProfileAccounts,
                            showBottomBar = false,
                            showTopAvatar = false,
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
                            showBottomBar = false,
                            showTopAvatar = false,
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
                            showBottomBar = false,
                            showTopAvatar = false,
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
                    enterTransition = { CentloreMotion.pushEnter() },
                    exitTransition = { CentloreMotion.pushExit() },
                    popEnterTransition = { CentloreMotion.pushPopEnter() },
                    popExitTransition = { CentloreMotion.pushPopExit() },
                ) { entry ->
                    val txId = entry.arguments?.getString("txId").orEmpty()
                    TransactionDetailRoute(
                        txId = txId,
                        onBack = { navController.popBackStack() },
                        onOpenEvent = { evId -> navController.navigate(CentloreDestinations.eventDetail(evId)) },
                    )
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
                    enterTransition = { CentloreMotion.pushEnter() },
                    exitTransition = { CentloreMotion.pushExit() },
                    popEnterTransition = { CentloreMotion.pushPopEnter() },
                    popExitTransition = { CentloreMotion.pushPopExit() },
                ) { entry ->
                    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                        AddTransactionRoute(
                            preselectedEventId = entry.arguments?.getString("eventId"),
                            onClose = { navController.popBackStack() },
                            onManageCategories = { navController.navigate(CentloreDestinations.CATEGORY_MANAGEMENT) },
                        )
                    }
                }

                composable(
                    route = CentloreDestinations.PROFILE_ACCOUNTS,
                ) {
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

                composable(
                    route = CentloreDestinations.PROFILE_SETTINGS,
                ) {
                    ProfileSettingsRoute(
                        onBack = { navController.popBackStack() },
                        onOpenCategoryManagement = { navController.navigate(CentloreDestinations.CATEGORY_MANAGEMENT) },
                        onOpenThemeSettings = { navController.navigate(CentloreDestinations.THEME_SETTINGS) },
                    )
                }

                composable(
                    route = CentloreDestinations.THEME_SETTINGS,
                ) {
                    ThemeSettingsRoute(
                        onBack = { navController.popBackStack() },
                        onQuickRecord = { navController.navigate(CentloreDestinations.addTransaction()) },
                    )
                }

                composable(
                    route = CentloreDestinations.CATEGORY_MANAGEMENT,
                ) {
                    CategoryManagementRoute(
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(
                    route = CentloreDestinations.EDIT_PROFILE_STANDALONE,
                ) {
                    ProfileSetupStandaloneRoute(
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() },
                    )
                }

                composable(
                    route = CentloreDestinations.EDIT_ACCOUNTS_STANDALONE,
                ) {
                    InitialBalanceStandaloneRoute(
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() },
                    )
                }
            }

            // 接管系统返回手势，禁用 Navigation Compose 默认的预测性返回提前透视；仅在松手确认后播放 M3E 自定义回退动效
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

            // 全局常驻右上角 40dp 头像：4 个主 Tab 切换期间固定不动、零闪烁
            AnimatedVisibility(
                visible = activeMainTab != null,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(100)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 6.dp, end = 20.dp),
            ) {
                CentloreUserAvatar(
                    avatarUri = globalSnapshot.userProfile.avatarUri,
                    size = 40.dp,
                    frameKind = AvatarFrameKind.CIRCLE_TOP_BAR,
                    onClick = ::openProfileAccounts,
                )
            }

            // 单一常驻悬浮底部栏：4 个主 Tab 切换期间永不卸载、永不触发重复 sharedBounds 导致右侧 + 按钮抖动/变形
            AnimatedVisibility(
                visible = activeMainTab != null,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(100)),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                var displayedTab by remember { mutableStateOf(activeMainTab ?: MainTab.HOME) }
                if (activeMainTab != null) {
                    displayedTab = activeMainTab
                }
                CentloreBottomBar(
                    currentTab = displayedTab,
                    onSelectTab = ::switchMainTab,
                    onAddClick = {
                        val eventId = if (displayedTab == MainTab.HOME) activeHomeScopeEventId else null
                        navController.navigate(CentloreDestinations.addTransaction(eventId))
                    },
                    onAddLongPress = { showQuickMenu = true },
                )
            }
                }

                AnimatedVisibility(
                    visible = showQuickMenu,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    val snap by LedgerRepository.snapshot.collectAsState()
                    QuickRecordFabMenuOverlay(
                        templates = snap.quickTemplates,
                        onSelectTemplate = { tpl ->
                            val targetEventId = if (activeMainTab == MainTab.HOME) {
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
                            showQuickMenu = false
                        },
                        onOpenFullRecord = {
                            showQuickMenu = false
                            val eventId = if (activeMainTab == MainTab.HOME) activeHomeScopeEventId else null
                            navController.navigate(CentloreDestinations.addTransaction(eventId))
                        },
                        onDismiss = { showQuickMenu = false },
                    )
                }
            }
        }
    }
}
