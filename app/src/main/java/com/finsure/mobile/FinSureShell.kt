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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.finsure.mobile.core.designsystem.FinMotion
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FloatingBottomNav
import com.finsure.mobile.core.designsystem.FloatingNavItem
import com.finsure.mobile.core.designsystem.LocalReducedMotion
import com.finsure.mobile.core.sound.LocalSoundEngine
import com.finsure.mobile.feature.accounts.AccountsScreen
import com.finsure.mobile.feature.bills.BillsScreen
import com.finsure.mobile.feature.dashboard.DashboardScreen
import com.finsure.mobile.feature.settings.CategoryRulesScreen
import com.finsure.mobile.feature.settings.ConnectionsScreen
import com.finsure.mobile.feature.settings.SettingsScreen
import com.finsure.mobile.feature.spend.SpendScreen
import com.finsure.mobile.feature.transactions.TransactionsScreen
import com.finsure.mobile.feature.wealth.WealthScreen
import com.finsure.mobile.navigation.Routes

private val BENTO_NAV_ITEMS = listOf(
    FloatingNavItem("Activity", Icons.AutoMirrored.Rounded.ReceiptLong),
    FloatingNavItem("Spend", Icons.Rounded.BarChart),
    FloatingNavItem("Home", Icons.Rounded.Home),
    FloatingNavItem("Bills", Icons.Rounded.Receipt),
    FloatingNavItem("Wealth", Icons.AutoMirrored.Rounded.ShowChart),
)

@Composable
fun FinSureShell(
    userName: String,
    userEmail: String?,
    userRole: String,
    serverUrl: String,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    isAmoled: Boolean,
    onToggleAmoled: (Boolean) -> Unit,
    onChangeServer: (String) -> Unit,
    onLoggedOut: () -> Unit,
) {
    val colors = FinTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val sound = LocalSoundEngine.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val selectedIndex = Routes.tabRoutes.indexOf(currentRoute).takeIf { it >= 0 } ?: 2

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas)
            .statusBarsPadding(),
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
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(Routes.TRANSACTIONS) {
                TransactionsScreen(
                    userName = userName,
                    onOpenSettings = openSettings,
                )
            }
            composable(Routes.SPEND) {
                SpendScreen(
                    userName = userName,
                    onOpenSettings = openSettings,
                )
            }
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    userName = userName,
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onOpenSettings = openSettings,
                    onNavigate = navigateToRoute,
                )
            }
            composable(Routes.BILLS) {
                BillsScreen(
                    userName = userName,
                    onOpenSettings = openSettings,
                )
            }
            composable(Routes.WEALTH) {
                WealthScreen(
                    userName = userName,
                    onOpenSettings = openSettings,
                    onOpenAccounts = { navController.navigate(Routes.ACCOUNTS) },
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
                    isAmoled = isAmoled,
                    onToggleAmoled = onToggleAmoled,
                    onBack = { navController.popBackStack() },
                    onOpenConnections = { navController.navigate(Routes.CONNECTIONS) },
                    onOpenCategoryRules = { navController.navigate(Routes.CATEGORY_RULES) },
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
        }

        if (currentRoute in Routes.tabRoutes) {
            FloatingBottomNav(
                items = BENTO_NAV_ITEMS,
                selectedIndex = selectedIndex,
                onSelect = { index ->
                    val route = Routes.tabRoutes.getOrNull(index) ?: return@FloatingBottomNav
                    if (route != currentRoute) {
                        sound.navTick()
                        navigateToRoute(route)
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
