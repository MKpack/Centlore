package com.centlore.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.centlore.app.core.designsystem.component.AvatarFrameKind
import com.centlore.app.core.designsystem.component.CentloreBottomBar
import com.centlore.app.core.designsystem.component.CentloreCanvas
import com.centlore.app.core.designsystem.component.CentloreUserAvatar
import com.centlore.app.core.designsystem.component.MainTab
import com.centlore.app.core.designsystem.component.QuickRecordFabMenuOverlay
import com.centlore.app.core.designsystem.theme.CentloreMotion
import com.centlore.app.core.designsystem.theme.LocalNavAnimatedVisibilityScope
import com.centlore.app.core.designsystem.theme.LocalSharedTransitionScope
import com.centlore.app.feature.backup.BackupExportFlowRoute
import com.centlore.app.feature.backup.BackupImportFlowRoute
import com.centlore.app.feature.backup.BackupRestoreRoute
import com.centlore.app.feature.category.CategoryManagementRoute
import com.centlore.app.feature.event.detail.EventDetailRoute
import com.centlore.app.feature.home.HomeRoute
import com.centlore.app.feature.home.components.QuickTemplateSettingsSheet
import com.centlore.app.feature.ledger.LedgerRoute
import com.centlore.app.feature.ledger.detail.ShoppingListRoute
import com.centlore.app.feature.ledger.detail.TransactionDetailRoute
import com.centlore.app.feature.memories.MemoriesMode
import com.centlore.app.feature.memories.MemoriesRoute
import com.centlore.app.feature.onboarding.OnboardingFlowRoute
import com.centlore.app.feature.onboarding.accounts.InitialBalanceStandaloneRoute
import com.centlore.app.feature.onboarding.profile.ProfileSetupStandaloneRoute
import com.centlore.app.feature.profile.ProfileRoute
import com.centlore.app.feature.profile.ProfileSettingsRoute
import com.centlore.app.feature.record.AddTransactionRoute
import com.centlore.app.feature.security.PinSetupMode
import com.centlore.app.feature.security.PinSetupRoute
import com.centlore.app.feature.security.ProtectedLockOverlay
import com.centlore.app.feature.security.ProtectedPageGate
import com.centlore.app.feature.security.SecurityGateViewModel
import com.centlore.app.feature.security.SecurityLockSettingsRoute
import com.centlore.app.feature.statistics.CategoryStatsDetailRoute
import com.centlore.app.feature.statistics.StatisticsRoute
import com.centlore.app.feature.statistics.StatsDimensionTab
import com.centlore.app.feature.statistics.StatsKindTab
import com.centlore.app.feature.statistics.StatsPeriodTab
import com.centlore.app.feature.statistics.SubItemTransactionsRoute
import com.centlore.app.feature.theme.ThemeSettingsRoute
import com.centlore.app.feature.welcome.WelcomeScreen
import com.centlore.domain.model.ProtectedDestination
import kotlinx.coroutines.launch

private data class RecordSheetSession(
    val id: Int,
    val eventId: String?,
)

private val SheetEmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
private val SheetEmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CentloreNavHost(
    startDestination: String = CentloreDestinations.WELCOME,
    initialOnboardingStep: Int = 0,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route.orEmpty()
    val rootScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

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

    val startsWithRecordModal = startDestination.startsWith("modal/add-tx")
    val initialModalEventId = if (startsWithRecordModal && startDestination.contains("eventId=")) {
        startDestination.substringAfter("eventId=").takeIf { it.isNotBlank() && it != "{eventId}" }
    } else {
        null
    }

    val isEventDetailInitialRoute = startDestination.startsWith("event/detail/")
    val isMainShellAlias = startDestination in setOf(
        CentloreDestinations.HOME,
        CentloreDestinations.HOME_EVENT_VIEW,
        CentloreDestinations.HOME_QUICK_MENU,
        CentloreDestinations.LEDGER,
        CentloreDestinations.STATISTICS,
        CentloreDestinations.MEMORIES,
        CentloreDestinations.MEMORIES_TIMELINE,
    )
    val hostStartDestination = if (isEventDetailInitialRoute || startsWithRecordModal || isMainShellAlias) {
        CentloreDestinations.HOME
    } else {
        startDestination
    }

    LaunchedEffect(startDestination) {
        if (isEventDetailInitialRoute) {
            navController.navigate(startDestination) {
                launchSingleTop = true
            }
        }
    }

    // 记一笔活体浮层会话状态：直接叠在实时渲染的 NavHost 之上，下拉时底层 Tab 页真实可见且 1:1 跟手回弹，绝无空白割裂
    var nextRecordSessionId by remember { mutableIntStateOf(if (startsWithRecordModal) 2 else 1) }
    var activeRecordSheet by remember {
        mutableStateOf(
            if (startsWithRecordModal) RecordSheetSession(1, initialModalEventId) else null,
        )
    }
    var isClosingRecordSheet by remember { mutableStateOf(false) }
    val recordOpenProgress = remember { Animatable(0f) }

    fun openRecordSheet(eventId: String? = null) {
        if (activeRecordSheet != null && !isClosingRecordSheet) return
        isClosingRecordSheet = false
        activeRecordSheet = RecordSheetSession(id = nextRecordSessionId++, eventId = eventId)
    }

    fun dismissRecordSheetAnimated() {
        if (activeRecordSheet == null || isClosingRecordSheet) return
        isClosingRecordSheet = true
        keyboardController?.hide()
        rootScope.launch {
            recordOpenProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 250, easing = SheetEmphasizedAccelerate),
            )
            activeRecordSheet = null
            isClosingRecordSheet = false
        }
    }

    LaunchedEffect(activeRecordSheet?.id) {
        if (activeRecordSheet != null) {
            recordOpenProgress.snapTo(0f)
            recordOpenProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 380, easing = SheetEmphasizedDecelerate),
            )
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
    // 提升主 Tab 页码与首页事件视角至 ProtectedPageGate 之外并持久化：
    // 即使后台恢复触发 APP_LAUNCH 安全锁短暂遮蔽主内容，解锁后仍精准回到原 Tab 与原视角，不会重置回首页
    var persistedMainTabOrdinal by rememberSaveable { mutableIntStateOf(initialTabPage) }
    var persistedHomeScopeEventId by rememberSaveable { mutableStateOf(initialHomeEventScope) }

    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                val density = LocalDensity.current
                val containerHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

                // 底层实时主导航树：记一笔浮层展开/下拉期间始终保持挂载不销毁，随 openProgress 实时联动缩放与圆角
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = recordOpenProgress.value.coerceIn(0f, 1f)
                            val scale = 1f - 0.055f * p
                            scaleX = scale
                            scaleY = scale
                            if (p > 0.001f) {
                                clip = true
                                shape = RoundedCornerShape((24f * p).dp)
                            }
                        }
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = hostStartDestination,
                        enterTransition = {
                            val from = initialState.destination.route.orEmpty()
                            val to = targetState.destination.route.orEmpty()
                            when {
                                from == CentloreDestinations.ONBOARDING_FLOW && to == CentloreDestinations.HOME ->
                                    CentloreMotion.homeReveal()
                                else -> CentloreMotion.pushEnter()
                            }
                        },
                        exitTransition = {
                            val from = initialState.destination.route.orEmpty()
                            val to = targetState.destination.route.orEmpty()
                            when {
                                from == CentloreDestinations.ONBOARDING_FLOW && to == CentloreDestinations.HOME ->
                                    CentloreMotion.onboardingCompleteExit()
                                else -> CentloreMotion.pushExit()
                            }
                        },
                        popEnterTransition = { CentloreMotion.pushPopEnter() },
                        popExitTransition = { CentloreMotion.pushPopExit() },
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
                                        navController.navigate(CentloreDestinations.backupImport(fromWelcome = true))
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

                        // 四大主 Tab 统一承载于原生 HorizontalPager：跟手流畅、自然惯性切换；并受 APP_LAUNCH 安全锁保护
                        composable(CentloreDestinations.HOME) {
                            ProtectedPageGate(
                                destination = ProtectedDestination.APP_LAUNCH,
                                onCancel = null,
                            ) {
                                CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                                    MainTabsPagerShell(
                                        initialPage = persistedMainTabOrdinal,
                                        onSettledPageChanged = { persistedMainTabOrdinal = it },
                                        initialHomeEventScope = persistedHomeScopeEventId,
                                        onHomeScopeChanged = { persistedHomeScopeEventId = it },
                                        initialMemoriesMode = initialMemoriesMode,
                                        showQuickMenu = showQuickMenu,
                                        isRecordSheetOpen = activeRecordSheet != null,
                                        onShowQuickMenuChange = { showQuickMenu = it },
                                        onAddTransactionClick = { evId -> openRecordSheet(evId) },
                                        onEventClick = { id, tab ->
                                            navController.navigate(CentloreDestinations.eventDetail(id, tab))
                                        },
                                        onTransactionClick = { txId ->
                                            navController.navigate(CentloreDestinations.transactionDetail(txId))
                                        },
                                        onOpenStatsCategoryDetail = { kind, period, dimension, year, month, sliceName ->
                                            navController.navigate(
                                                CentloreDestinations.statisticsCategoryDetail(
                                                    kind = kind.name,
                                                    period = period.name,
                                                    dimension = dimension.name,
                                                    year = year,
                                                    month = month,
                                                    sliceName = sliceName,
                                                ),
                                            )
                                        },
                                        onAvatarClick = ::openProfileAccounts,
                                    )
                                }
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
                            ProtectedPageGate(
                                destination = ProtectedDestination.ALBUM,
                                onCancel = { navController.popBackStack() },
                            ) {
                                CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                                    val eventId = entry.arguments?.getString("eventId") ?: "ev_grad_trip"
                                    val initialTab = entry.arguments?.getInt("tab") ?: 1
                                    EventDetailRoute(
                                        eventId = eventId,
                                        initialSubTab = initialTab,
                                        onBack = { navController.popBackStack() },
                                        onRecordIntoEvent = { id -> openRecordSheet(id) },
                                        onTransactionClick = { txId -> navController.navigate(CentloreDestinations.transactionDetail(txId)) },
                                    )
                                }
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
                                onOpenShoppingList = { id -> navController.navigate(CentloreDestinations.shoppingList(id)) },
                            )
                        }

                        composable(
                            route = CentloreDestinations.SHOPPING_LIST,
                            arguments = listOf(navArgument("txId") { type = NavType.StringType }),
                        ) { entry ->
                            val txId = entry.arguments?.getString("txId").orEmpty()
                            ShoppingListRoute(
                                txId = txId,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(
                            route = CentloreDestinations.STATISTICS_CATEGORY_DETAIL,
                            arguments = listOf(
                                navArgument("kind") { type = NavType.StringType },
                                navArgument("period") { type = NavType.StringType },
                                navArgument("dimension") { type = NavType.StringType },
                                navArgument("year") { type = NavType.IntType },
                                navArgument("month") { type = NavType.IntType },
                                navArgument("sliceName") { type = NavType.StringType },
                            ),
                        ) {
                            CategoryStatsDetailRoute(
                                onBack = { navController.popBackStack() },
                                onOpenSubItemBills = { kind, period, dimension, year, month, sliceName, subItemName ->
                                    navController.navigate(
                                        CentloreDestinations.statisticsSubItemBills(
                                            kind = kind.name,
                                            period = period.name,
                                            dimension = dimension.name,
                                            year = year,
                                            month = month,
                                            sliceName = sliceName,
                                            subItemName = subItemName,
                                        ),
                                    )
                                },
                            )
                        }

                        composable(
                            route = CentloreDestinations.STATISTICS_SUBITEM_BILLS,
                            arguments = listOf(
                                navArgument("kind") { type = NavType.StringType },
                                navArgument("period") { type = NavType.StringType },
                                navArgument("dimension") { type = NavType.StringType },
                                navArgument("year") { type = NavType.IntType },
                                navArgument("month") { type = NavType.IntType },
                                navArgument("sliceName") { type = NavType.StringType },
                                navArgument("subItemName") { type = NavType.StringType },
                            ),
                        ) {
                            SubItemTransactionsRoute(
                                onBack = { navController.popBackStack() },
                                onTransactionClick = { txId ->
                                    navController.navigate(CentloreDestinations.transactionDetail(txId))
                                },
                            )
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
                                    onOpenSecurityLock = { navController.navigate(CentloreDestinations.SECURITY_LOCK_SETTINGS) },
                                    onOpenBackupRestore = { navController.navigate(CentloreDestinations.BACKUP_RESTORE) },
                                    onOpenThemeSettings = { navController.navigate(CentloreDestinations.THEME_SETTINGS) },
                                    onOpenCategoryManagement = { navController.navigate(CentloreDestinations.CATEGORY_MANAGEMENT) },
                                )
                            }
                        }

                        composable(route = CentloreDestinations.SECURITY_LOCK_SETTINGS) {
                            SecurityLockSettingsRoute(
                                onBack = { navController.popBackStack() },
                                onOpenPinSetup = { mode ->
                                    navController.navigate(CentloreDestinations.securityPinSetup(mode.name))
                                },
                            )
                        }

                        composable(
                            route = CentloreDestinations.SECURITY_PIN_SETUP,
                            arguments = listOf(navArgument("mode") { type = NavType.StringType }),
                        ) { entry ->
                            val rawMode = entry.arguments?.getString("mode").orEmpty()
                            val mode = runCatching { PinSetupMode.valueOf(rawMode) }.getOrDefault(PinSetupMode.ENABLE)
                            PinSetupRoute(
                                mode = mode,
                                onBack = { navController.popBackStack() },
                                onCompleted = { navController.popBackStack() },
                            )
                        }

                        composable(route = CentloreDestinations.BACKUP_RESTORE) {
                            BackupRestoreRoute(
                                onBack = { navController.popBackStack() },
                                onOpenExportFlow = { navController.navigate(CentloreDestinations.BACKUP_EXPORT) },
                                onOpenImportFlow = {
                                    navController.navigate(CentloreDestinations.backupImport(fromWelcome = false))
                                },
                            )
                        }

                        composable(route = CentloreDestinations.BACKUP_EXPORT) {
                            BackupExportFlowRoute(
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(
                            route = CentloreDestinations.BACKUP_IMPORT,
                            arguments = listOf(
                                navArgument("fromWelcome") {
                                    type = NavType.BoolType
                                    defaultValue = false
                                },
                            ),
                        ) { entry ->
                            val fromWelcome = entry.arguments?.getBoolean("fromWelcome") ?: false
                            BackupImportFlowRoute(
                                fromWelcome = fromWelcome,
                                onBack = { navController.popBackStack() },
                                onEnterApp = {
                                    navController.navigate(CentloreDestinations.HOME) {
                                        popUpTo(0) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                            )
                        }

                        composable(route = CentloreDestinations.PROFILE_SETTINGS) {
                            ProfileSettingsRoute(
                                onBack = { navController.popBackStack() },
                                onOpenSecurityLock = { navController.navigate(CentloreDestinations.SECURITY_LOCK_SETTINGS) },
                                onOpenBackupRestore = { navController.navigate(CentloreDestinations.BACKUP_RESTORE) },
                                onOpenCategoryManagement = { navController.navigate(CentloreDestinations.CATEGORY_MANAGEMENT) },
                                onOpenThemeSettings = { navController.navigate(CentloreDestinations.THEME_SETTINGS) },
                            )
                        }

                        composable(route = CentloreDestinations.THEME_SETTINGS) {
                            ThemeSettingsRoute(
                                onBack = { navController.popBackStack() },
                                onQuickRecord = { openRecordSheet(null) },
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
                }

                // 记一笔活体抽屉浮层（暗色景深遮罩 + 1:1 跟手下拉收起 + 速度惯性判定）
                activeRecordSheet?.let { session ->
                    // 景深半透明遮罩：实时随下拉进度淡出，露出下方真实活体 Tab 页
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = recordOpenProgress.value.coerceIn(0f, 1f)
                            }
                            .background(Color.Black.copy(alpha = 0.36f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = ::dismissRecordSheetAnimated,
                            ),
                    )

                    val dismissVelocityPx = with(density) { 820.dp.toPx() }
                    val headerDragModifier = Modifier.pointerInput(session.id, containerHeightPx) {
                        val velocityTracker = VelocityTracker()
                        var cumulativeDragY = 0f
                        detectVerticalDragGestures(
                            onDragStart = {
                                velocityTracker.resetTracking()
                                cumulativeDragY = 0f
                                keyboardController?.hide()
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                cumulativeDragY += dragAmount
                                velocityTracker.addPosition(change.uptimeMillis, Offset(0f, cumulativeDragY))
                                val deltaProgress = dragAmount / containerHeightPx
                                val next = (recordOpenProgress.value - deltaProgress).coerceIn(0f, 1f)
                                rootScope.launch {
                                    recordOpenProgress.snapTo(next)
                                }
                            },
                            onDragEnd = {
                                val velocityY = velocityTracker.calculateVelocity().y
                                val shouldDismiss = recordOpenProgress.value < 0.80f || velocityY > dismissVelocityPx
                                if (shouldDismiss) {
                                    dismissRecordSheetAnimated()
                                } else {
                                    rootScope.launch {
                                        recordOpenProgress.animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(
                                                dampingRatio = 0.82f,
                                                stiffness = Spring.StiffnessMediumLow,
                                            ),
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                rootScope.launch {
                                    recordOpenProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = 0.82f,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    )
                                }
                            },
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = recordOpenProgress.value.coerceIn(0f, 1f)
                                translationY = containerHeightPx * (1f - p)
                            },
                    ) {
                        AddTransactionRoute(
                            preselectedEventId = session.eventId,
                            sessionKey = "session_${session.id}",
                            headerDragModifier = headerDragModifier,
                            onClose = ::dismissRecordSheetAnimated,
                        )
                    }
                }

                // 返回键层级优先级：记一笔浮层 > 长按快捷菜单 > 二级页面栈
                BackHandler(enabled = activeRecordSheet != null) {
                    dismissRecordSheetAnimated()
                }
                BackHandler(enabled = showQuickMenu && activeRecordSheet == null) {
                    showQuickMenu = false
                }
                val canPopBack = backStackEntry != null && navController.previousBackStackEntry != null
                BackHandler(
                    enabled = canPopBack &&
                        !showQuickMenu &&
                        activeRecordSheet == null &&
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
    onSettledPageChanged: (Int) -> Unit,
    initialHomeEventScope: String?,
    onHomeScopeChanged: (String?) -> Unit,
    initialMemoriesMode: MemoriesMode,
    showQuickMenu: Boolean,
    isRecordSheetOpen: Boolean,
    onShowQuickMenuChange: (Boolean) -> Unit,
    onAddTransactionClick: (String?) -> Unit,
    onEventClick: (String, Int) -> Unit,
    onTransactionClick: (String) -> Unit,
    onOpenStatsCategoryDetail: (
        kind: StatsKindTab,
        period: StatsPeriodTab,
        dimension: StatsDimensionTab,
        year: Int,
        month: Int,
        sliceName: String,
    ) -> Unit,
    onAvatarClick: () -> Unit,
    tabsViewModel: MainTabsViewModel = hiltViewModel(),
    securityGateViewModel: SecurityGateViewModel = hiltViewModel(),
) {
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, MainTab.entries.lastIndex),
        pageCount = { MainTab.entries.size },
    )
    val coroutineScope = rememberCoroutineScope()
    val globalSnapshot by tabsViewModel.snapshot.collectAsState()
    var activeHomeScopeEventId by rememberSaveable { mutableStateOf(initialHomeEventScope) }

    LaunchedEffect(pagerState.settledPage) {
        onSettledPageChanged(pagerState.settledPage)
    }

    val initialLockSettings = remember { securityGateViewModel.currentSettings() }
    val initialUnlocked = remember { securityGateViewModel.currentUnlockedDestinations() }
    val lockSettings by securityGateViewModel.lockSettings.collectAsState(initial = initialLockSettings)
    val unlockedDestinations by securityGateViewModel.unlockedDestinations.collectAsState(initial = initialUnlocked)

    val activeTab = MainTab.entries[pagerState.currentPage]
    // 关键修复：安全锁仅基于已落定的 settledPage 判定，防止从首页点相册时动画扫过中间受保护 Tab（如统计）误弹 PIN
    val settledTab = MainTab.entries[pagerState.settledPage]
    val activeTabDestination = when (settledTab) {
        MainTab.LEDGER -> ProtectedDestination.LEDGER
        MainTab.STATS -> ProtectedDestination.STATISTICS
        MainTab.MEMORIES -> ProtectedDestination.ALBUM
        MainTab.HOME -> null
    }

    var previousTabDestination by remember { mutableStateOf<ProtectedDestination?>(null) }
    var activeTabLocked by remember(activeTabDestination, lockSettings, unlockedDestinations) {
        mutableStateOf(
            activeTabDestination != null && securityGateViewModel.isUnlockRequiredSync(activeTabDestination),
        )
    }

    LaunchedEffect(activeTabDestination, lockSettings, unlockedDestinations) {
        val prev = previousTabDestination
        if (prev != null && prev != activeTabDestination) {
            securityGateViewModel.clearDestinationOnExitIfImmediate(prev)
        }
        previousTabDestination = activeTabDestination
        activeTabLocked = if (activeTabDestination != null) {
            securityGateViewModel.needsUnlock(activeTabDestination)
        } else {
            false
        }
    }

    fun selectTab(tab: MainTab) {
        if (pagerState.currentPage == tab.ordinal && pagerState.settledPage == tab.ordinal) return
        coroutineScope.launch {
            // 跨 Tab 点击（如首页直达相册）直接切页，不扫过中间受保护 Tab，避免误触发中间页门禁与闪屏
            if (kotlin.math.abs(tab.ordinal - pagerState.currentPage) > 1) {
                pagerState.scrollToPage(tab.ordinal)
            } else {
                pagerState.animateScrollToPage(tab.ordinal)
            }
        }
    }

    BackHandler(enabled = activeTab != MainTab.HOME && !showQuickMenu && !isRecordSheetOpen) {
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
                userScrollEnabled = !activeTabLocked,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                when (page) {
                    MainTab.HOME.ordinal -> HomeRoute(
                        onSelectTab = ::selectTab,
                        onAddTransactionClick = onAddTransactionClick,
                        onEventClick = onEventClick,
                        onTransactionClick = onTransactionClick,
                        onAvatarClick = onAvatarClick,
                        initialEventScopeId = activeHomeScopeEventId,
                        initialShowQuickMenu = false,
                        onScopeEventChanged = {
                            activeHomeScopeEventId = it
                            onHomeScopeChanged(it)
                        },
                        showBottomBar = false,
                        showTopAvatar = false,
                    )

                    MainTab.LEDGER.ordinal -> {
                        val isLedgerLocked = lockSettings.requiresUnlockFor(ProtectedDestination.LEDGER) &&
                            ProtectedDestination.LEDGER !in unlockedDestinations
                        if (isLedgerLocked) {
                            CentloreCanvas {}
                        } else {
                            LedgerRoute(
                                onSelectTab = ::selectTab,
                                onAddTransactionClick = { onAddTransactionClick(null) },
                                onAddTransactionForEvent = { evId -> onAddTransactionClick(evId) },
                                onEventClick = { id -> onEventClick(id, 1) },
                                onTransactionClick = onTransactionClick,
                                onAvatarClick = onAvatarClick,
                                showBottomBar = false,
                                showTopAvatar = false,
                            )
                        }
                    }

                    MainTab.STATS.ordinal -> {
                        val isStatsLocked = lockSettings.requiresUnlockFor(ProtectedDestination.STATISTICS) &&
                            ProtectedDestination.STATISTICS !in unlockedDestinations
                        if (isStatsLocked) {
                            CentloreCanvas {}
                        } else {
                            StatisticsRoute(
                                onSelectTab = ::selectTab,
                                onAddTransactionClick = { onAddTransactionClick(null) },
                                onOpenCategoryDetail = onOpenStatsCategoryDetail,
                                onTransactionClick = onTransactionClick,
                                onAvatarClick = onAvatarClick,
                                showBottomBar = false,
                                showTopAvatar = false,
                            )
                        }
                    }

                    else -> {
                        val isAlbumLocked = lockSettings.requiresUnlockFor(ProtectedDestination.ALBUM) &&
                            ProtectedDestination.ALBUM !in unlockedDestinations
                        if (isAlbumLocked) {
                            CentloreCanvas {}
                        } else {
                            MemoriesRoute(
                                onSelectTab = ::selectTab,
                                onAddTransactionClick = { onAddTransactionClick(null) },
                                onEventClick = { id -> onEventClick(id, 0) },
                                onTransactionClick = onTransactionClick,
                                onAvatarClick = onAvatarClick,
                                initialMode = initialMemoriesMode,
                                showBottomBar = false,
                                showTopAvatar = false,
                            )
                        }
                    }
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

            // 顶层全屏安全锁遮罩：严格覆盖在底部 Tab 栏与右上角头像之上，杜绝键盘与底部栏重合及离屏抢弹指纹
            if (activeTabLocked && activeTabDestination != null) {
                ProtectedLockOverlay(
                    destination = activeTabDestination,
                    settings = lockSettings,
                    onUnlocked = { activeTabLocked = false },
                    onCancel = { selectTab(MainTab.HOME) },
                    viewModel = securityGateViewModel,
                )
            }
        }

        var showQuickTemplateSheet by remember { mutableStateOf(false) }
        val allCategories by tabsViewModel.categories.collectAsState()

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
                    tabsViewModel.applyQuickTemplate(tpl, eventIdOverride = targetEventId)
                    onShowQuickMenuChange(false)
                },
                onOpenFullRecord = {
                    onShowQuickMenuChange(false)
                    val eventId = if (activeTab == MainTab.HOME) activeHomeScopeEventId else null
                    onAddTransactionClick(eventId)
                },
                onManageTemplates = {
                    onShowQuickMenuChange(false)
                    showQuickTemplateSheet = true
                },
                onDismiss = { onShowQuickMenuChange(false) },
            )
        }

        if (showQuickTemplateSheet) {
            QuickTemplateSettingsSheet(
                templates = globalSnapshot.quickTemplates,
                categories = allCategories,
                accounts = globalSnapshot.accounts,
                onAddTemplate = { title, cents, catName, glyph, tone, accName, sKind, sVal ->
                    tabsViewModel.addQuickTemplate(title, cents, catName, glyph, tone, accName, sKind, sVal)
                },
                onDeleteTemplate = tabsViewModel::deleteQuickTemplate,
                onDismiss = { showQuickTemplateSheet = false },
            )
        }
    }
}
