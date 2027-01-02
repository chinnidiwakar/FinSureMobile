package com.finsure.mobile

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChartOutline
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.feature.transactions.QuickAddSheet
import com.finsure.mobile.feature.transactions.QuickAddViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.finsure.mobile.core.adaptive.LocalFinAdaptive
import com.finsure.mobile.core.designsystem.FinMotion
import com.finsure.mobile.core.designsystem.FinNavRail
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FloatingBottomNav
import com.finsure.mobile.core.designsystem.FloatingNavItem
import com.finsure.mobile.core.designsystem.LocalReducedMotion
import com.finsure.mobile.core.sound.LocalSoundEngine
import com.finsure.mobile.feature.accounts.AccountsScreen
import com.finsure.mobile.feature.bills.BillsScreen
import com.finsure.mobile.feature.dashboard.DashboardScreen
import com.finsure.mobile.feature.settings.CategoryRulesScreen
import com.finsure.mobile.feature.settings.ImportCatalogScreen
import com.finsure.mobile.feature.settings.ConnectionsScreen
import com.finsure.mobile.feature.settings.InviteCodesScreen
import com.finsure.mobile.feature.settings.SettingsScreen
import com.finsure.mobile.feature.settings.SmsActivityScreen
import com.finsure.mobile.feature.settings.StatementVaultScreen
import com.finsure.mobile.feature.spend.SpendScreen
import com.finsure.mobile.feature.bills.BillsCalendarScreen
import com.finsure.mobile.feature.reports.ReportsScreen
import com.finsure.mobile.feature.wealth.PortfolioAnalyticsScreen
import com.finsure.mobile.feature.transactions.TransactionsScreen
import com.finsure.mobile.feature.wealth.WealthScreen
import com.finsure.mobile.navigation.Routes

private val BENTO_NAV_ITEMS = listOf(
    FloatingNavItem(
        label = "Activity",
        icon = Icons.Rounded.SwapHoriz,
        selectedIcon = Icons.Rounded.SwapHoriz,
    ),
    FloatingNavItem(
        label = "Spend",
        icon = Icons.Outlined.PieChartOutline,
        selectedIcon = Icons.Rounded.PieChart,
    ),
    FloatingNavItem(
        label = "Home",
        icon = Icons.Outlined.Home,
        selectedIcon = Icons.Rounded.Home,
    ),
    FloatingNavItem(
        label = "Bills",
        icon = Icons.Outlined.EventRepeat,
        selectedIcon = Icons.Rounded.EventRepeat,
    ),
    FloatingNavItem(
        label = "Wealth",
        icon = Icons.AutoMirrored.Outlined.TrendingUp,
        selectedIcon = Icons.AutoMirrored.Rounded.TrendingUp,
    ),
)

@Composable
fun FinSureShell(
    userName: String,
    userEmail: String?,
    userRole: String,
    serverUrl: String,
    isDarkTheme: Boolean,
    themeSwitchingEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    isAmoled: Boolean,
    onToggleAmoled: (Boolean) -> Unit,
    onChangeServer: (String) -> Unit,
    onLoggedOut: () -> Unit,
) {
    val colors = FinTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val sound = LocalSoundEngine.current
    val adaptive = LocalFinAdaptive.current
    val useTabletShell = adaptive.useTabletShell
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val tabIndex = Routes.tabRoutes.indexOf(currentRoute)
    val selectedIndex = tabIndex.takeIf { it >= 0 } ?: 2

    val scope = rememberCoroutineScope()
    var isNavCompact by remember { mutableStateOf(false) }
    var navSettleJob by remember { mutableStateOf<Job?>(null) }
    val hazeState = remember { HazeState() }
    val quickAddViewModel: QuickAddViewModel = hiltViewModel()
    val quickAddState by quickAddViewModel.uiState.collectAsStateWithLifecycle()
    val quickAddSavedVersion by quickAddViewModel.savedVersion.collectAsStateWithLifecycle()
    var showQuickAdd by rememberSaveable { mutableStateOf(false) }

    // This ViewModel is activity-scoped; never carry a previous user's account
    // list across a sign-out/login or server switch.
    LaunchedEffect(userEmail, serverUrl) {
        quickAddViewModel.reset()
    }
    LaunchedEffect(showQuickAdd) {
        if (showQuickAdd) quickAddViewModel.loadAccounts()
    }

    LaunchedEffect(currentRoute) {
        navSettleJob?.cancel()
        isNavCompact = false
    }

    val navScrollConnection = remember(scope) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && abs(available.y) > 8f) {
                    isNavCompact = true
                    navSettleJob?.cancel()
                    navSettleJob = scope.launch {
                        delay(500L)
                        isNavCompact = false
                    }
                }
                return Offset.Zero
            }
        }
    }

    val navigateToRoute: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(Routes.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val openSettings: () -> Unit = {
        navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
    }
    val openAccountSettings: () -> Unit = {
        navController.navigate(Routes.ACCOUNT_SETTINGS) { launchSingleTop = true }
    }
    val selectTab: (Int) -> Unit = { index ->
        val route = Routes.tabRoutes.getOrNull(index)
        if (route != null && route != currentRoute) {
            sound.navTick()
            navigateToRoute(route)
        }
    }
    val showQuickAddAction = currentRoute == Routes.DASHBOARD || currentRoute == Routes.TRANSACTIONS

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas)
            .statusBarsPadding()
            .nestedScroll(navScrollConnection),
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
        if (useTabletShell) {
            FinNavRail(
                items = BENTO_NAV_ITEMS,
                selectedIndex = tabIndex,
                onSelect = selectTab,
                userName = userName,
                onOpenSettings = openSettings,
                onOpenAccount = openAccountSettings,
                showFab = showQuickAddAction,
                onFabClick = {
                    quickAddViewModel.clearError()
                    showQuickAdd = true
                },
                modifier = Modifier
                    .fillMaxHeight()
                    .navigationBarsPadding(),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .then(if (useTabletShell) Modifier.navigationBarsPadding() else Modifier),
        ) {
        NavHost(
            navController = navController,
            startDestination = Routes.DASHBOARD,
            enterTransition = {
                if (reducedMotion) {
                    EnterTransition.None
                } else if (targetState.destination.route !in Routes.tabRoutes) {
                    slideInHorizontally(
                        initialOffsetX = { it / 6 },
                        animationSpec = tween(FinMotion.PAGE_MS, easing = FinMotion.EnterEasing),
                    ) + fadeIn(tween(FinMotion.STANDARD_MS))
                } else {
                    fadeIn(tween(FinMotion.STANDARD_MS, easing = FinMotion.EnterEasing)) +
                        scaleIn(initialScale = 0.985f, animationSpec = tween(FinMotion.STANDARD_MS))
                }
            },
            exitTransition = {
                if (reducedMotion) ExitTransition.None
                else fadeOut(tween(FinMotion.MICRO_MS))
            },
            popEnterTransition = {
                if (reducedMotion) EnterTransition.None
                else fadeIn(tween(FinMotion.STANDARD_MS, easing = FinMotion.EnterEasing))
            },
            popExitTransition = {
                if (reducedMotion) {
                    ExitTransition.None
                } else if (initialState.destination.route !in Routes.tabRoutes) {
                    slideOutHorizontally(
                        targetOffsetX = { it / 6 },
                        animationSpec = tween(FinMotion.PAGE_MS, easing = FinMotion.ExitEasing),
                    ) + fadeOut(tween(FinMotion.MICRO_MS))
                } else {
                    fadeOut(tween(FinMotion.MICRO_MS))
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState),
        ) {
            composable(Routes.TRANSACTIONS) {
                TransactionsScreen(
                    userName = userName,
                    onOpenSettings = openSettings,
                    externalSavedVersion = quickAddSavedVersion,
                )
            }
            composable(Routes.SPEND) {
                SpendScreen(
                    userName = userName,
                    onOpenSettings = openSettings,
                    onOpenReports = { navController.navigate(Routes.REPORTS) },
                )
            }
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    userName = userName,
                    isDarkTheme = isDarkTheme,
                    themeSwitchingEnabled = themeSwitchingEnabled,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onOpenSettings = openSettings,
                    onNavigate = navigateToRoute,
                    onOpenReports = { navController.navigate(Routes.REPORTS) },
                    externalSavedVersion = quickAddSavedVersion,
                )
            }
            composable(Routes.BILLS) {
                BillsScreen(
                    userName = userName,
                    onOpenSettings = openSettings,
                    onOpenCalendar = { navController.navigate(Routes.BILLS_CALENDAR) },
                )
            }
            composable(Routes.BILLS_CALENDAR) {
                BillsCalendarScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.WEALTH) {
                WealthScreen(
                    userName = userName,
                    onOpenSettings = openSettings,
                    onOpenAccounts = { navController.navigate(Routes.ACCOUNTS) },
                    onOpenAnalytics = { navController.navigate(Routes.WEALTH_ANALYTICS) },
                    onOpenReports = { navController.navigate(Routes.REPORTS) },
                )
            }
            composable(Routes.WEALTH_ANALYTICS) {
                PortfolioAnalyticsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.REPORTS) {
                ReportsScreen(
                    userName = userName,
                    onOpenSettings = openSettings,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.ACCOUNTS) {
                AccountsScreen(
                    userName = userName,
                    onOpenSettings = openSettings,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    userName = userName,
                    userEmail = userEmail,
                    userRole = userRole,
                    serverUrl = serverUrl,
                    isDarkTheme = isDarkTheme,
                    themeSwitchingEnabled = themeSwitchingEnabled,
                    isAmoled = isAmoled,
                    onToggleAmoled = onToggleAmoled,
                    onBack = { navController.popBackStack() },
                    onOpenConnections = { navController.navigate(Routes.CONNECTIONS) },
                    onOpenCategoryRules = { navController.navigate(Routes.CATEGORY_RULES) },
                    onOpenImportCatalog = { navController.navigate(Routes.IMPORT_CATALOG) },
                    onOpenStatementVault = { navController.navigate(Routes.STATEMENT_VAULT) },
                    onOpenSmsActivity = { navController.navigate(Routes.SMS_ACTIVITY) },
                    onOpenInviteCodes = { navController.navigate(Routes.INVITE_CODES) },
                    section = "services",
                    onChangeServer = onChangeServer,
                    onLoggedOut = onLoggedOut,
                )
            }
            composable(Routes.ACCOUNT_SETTINGS) {
                SettingsScreen(
                    userName = userName,
                    userEmail = userEmail,
                    userRole = userRole,
                    serverUrl = serverUrl,
                    isDarkTheme = isDarkTheme,
                    themeSwitchingEnabled = themeSwitchingEnabled,
                    isAmoled = isAmoled,
                    onToggleAmoled = onToggleAmoled,
                    onBack = { navController.popBackStack() },
                    onOpenConnections = { navController.navigate(Routes.CONNECTIONS) },
                    onOpenCategoryRules = { navController.navigate(Routes.CATEGORY_RULES) },
                    onOpenImportCatalog = { navController.navigate(Routes.IMPORT_CATALOG) },
                    onOpenStatementVault = { navController.navigate(Routes.STATEMENT_VAULT) },
                    onOpenSmsActivity = { navController.navigate(Routes.SMS_ACTIVITY) },
                    onOpenInviteCodes = { navController.navigate(Routes.INVITE_CODES) },
                    section = "account",
                    onChangeServer = onChangeServer,
                    onLoggedOut = onLoggedOut,
                )
            }
            composable(Routes.CONNECTIONS) {
                ConnectionsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.CATEGORY_RULES) {
                CategoryRulesScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.IMPORT_CATALOG) {
                ImportCatalogScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.STATEMENT_VAULT) {
                StatementVaultScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.SMS_ACTIVITY) {
                SmsActivityScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.INVITE_CODES) {
                InviteCodesScreen(onBack = { navController.popBackStack() })
            }
        }
        }
        }

        if (!useTabletShell && currentRoute in Routes.tabRoutes) {
            FloatingBottomNav(
                items = BENTO_NAV_ITEMS,
                selectedIndex = selectedIndex,
                isCompact = isNavCompact,
                hazeState = hazeState,
                showFab = showQuickAddAction,
                onFabClick = {
                    quickAddViewModel.clearError()
                    showQuickAdd = true
                },
                onOpenAccount = openAccountSettings,
                onExpandRequest = {
                    navSettleJob?.cancel()
                    isNavCompact = false
                },
                onSelect = selectTab,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    if (showQuickAdd) {
        QuickAddSheet(
            accounts = quickAddState.accounts,
            categories = emptyList(),
            isSubmitting = quickAddState.isSubmitting,
            errorMessage = quickAddState.errorMessage,
            onDismiss = { showQuickAdd = false },
            onSubmit = { quickAddViewModel.submit(it) { showQuickAdd = false } },
        )
    }
}
