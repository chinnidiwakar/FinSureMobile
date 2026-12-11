package com.finsure.mobile

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FloatingBottomNav
import com.finsure.mobile.core.designsystem.FloatingNavItem
import com.finsure.mobile.feature.accounts.AccountsScreen
import com.finsure.mobile.feature.bills.BillsScreen
import com.finsure.mobile.feature.dashboard.DashboardScreen
import com.finsure.mobile.feature.settings.HubSheet
import com.finsure.mobile.feature.spend.SpendScreen
import com.finsure.mobile.feature.transactions.TransactionsScreen
import com.finsure.mobile.feature.wealth.WealthScreen
import com.finsure.mobile.navigation.Routes

private val BENTO_NAV_ITEMS = listOf(
    FloatingNavItem("Txns", Icons.AutoMirrored.Rounded.ReceiptLong),
    FloatingNavItem("Spend", Icons.Rounded.BarChart),
    FloatingNavItem("Dashboard", Icons.Rounded.Home),
    FloatingNavItem("Bills", Icons.Rounded.Receipt),
    FloatingNavItem("Wealth", Icons.AutoMirrored.Rounded.ShowChart),
)

@Composable
fun FinSureShell(
    userName: String,
    serverUrl: String,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onChangeServer: (String) -> Unit,
    onLoggedOut: () -> Unit,
) {
    val colors = FinTheme.colors
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val selectedIndex = Routes.tabRoutes.indexOf(currentRoute).takeIf { it >= 0 } ?: 2
    var showHubSheet by rememberSaveable { mutableStateOf(false) }

    val navigateToRoute: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(Routes.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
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
            enterTransition = { fadeIn(animationSpec = tween(220)) },
            exitTransition = { fadeOut(animationSpec = tween(160)) },
            popEnterTransition = { fadeIn(animationSpec = tween(220)) },
            popExitTransition = { fadeOut(animationSpec = tween(160)) },
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(Routes.TRANSACTIONS) {
                TransactionsScreen(
                    userName = userName,
                    onOpenSettings = { showHubSheet = true },
                )
            }
            composable(Routes.SPEND) {
                SpendScreen(
                    userName = userName,
                    onOpenSettings = { showHubSheet = true },
                )
            }
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    userName = userName,
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onOpenSettings = { showHubSheet = true },
                    onNavigate = navigateToRoute,
                )
            }
            composable(Routes.BILLS) {
                BillsScreen(
                    userName = userName,
                    onOpenSettings = { showHubSheet = true },
                )
            }
            composable(Routes.WEALTH) {
                WealthScreen(
                    userName = userName,
                    onOpenSettings = { showHubSheet = true },
                    onOpenAccounts = { navController.navigate(Routes.ACCOUNTS) },
                )
            }
            composable(Routes.ACCOUNTS) {
                AccountsScreen(
                    userName = userName,
                    onOpenSettings = { showHubSheet = true },
                    onBack = { navController.popBackStack() },
                )
            }
        }

        if (currentRoute in Routes.tabRoutes) {
            FloatingBottomNav(
                items = BENTO_NAV_ITEMS,
                selectedIndex = selectedIndex,
                onSelect = { index ->
                    val route = Routes.tabRoutes.getOrNull(index) ?: return@FloatingBottomNav
                    if (route != currentRoute) navigateToRoute(route)
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    if (showHubSheet) {
        HubSheet(
            userName = userName,
            serverUrl = serverUrl,
            isDarkTheme = isDarkTheme,
            onToggleDarkTheme = onToggleDarkTheme,
            onChangeServer = { url ->
                showHubSheet = false
                onChangeServer(url)
            },
            onLoggedOut = {
                showHubSheet = false
                onLoggedOut()
            },
            onDismiss = { showHubSheet = false },
        )
    }
}
