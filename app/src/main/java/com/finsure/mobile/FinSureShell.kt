package com.finsure.mobile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.designsystem.FinAmountText
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.feature.dashboard.DashboardScreen
import com.finsure.mobile.feature.dashboard.DashboardViewModel

private data class NavTab(
    val label: String,
    val icon: ImageVector,
)

private val NAV_TABS = listOf(
    NavTab("Home", Icons.Rounded.Home),
    NavTab("Accounts", Icons.Rounded.AccountBalanceWallet),
    NavTab("Invest", Icons.AutoMirrored.Rounded.ShowChart),
    NavTab("Activity", Icons.AutoMirrored.Rounded.ReceiptLong),
)

@Composable
fun FinSureShell(
    onLoggedOut: () -> Unit,
    dashboardViewModel: DashboardViewModel = hiltViewModel(),
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val colors = FinTheme.colors
    val haptics = LocalHapticFeedback.current
    val dashState by dashboardViewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = colors.bgCanvas,
        bottomBar = {
            Surface(
                color = colors.surfacePrimary,
                border = BorderStroke(1.dp, colors.borderSubtle),
            ) {
                NavigationBar(
                    containerColor = Color.Transparent,
                    tonalElevation = 0.dp,
                    modifier = Modifier.navigationBarsPadding(),
                ) {
                    NAV_TABS.forEachIndexed { index, tab ->
                        val selected = selectedTab == index
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (selectedTab != index) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedTab = index
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, style = FinLabelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.brandPrimary,
                                selectedTextColor = colors.textPrimary,
                                unselectedIconColor = colors.textMuted,
                                unselectedTextColor = colors.textMuted,
                                indicatorColor = colors.surfaceTertiary,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    onLoggedOut = onLoggedOut,
                    onNavigateToTab = { selectedTab = it },
                    viewModel = dashboardViewModel,
                )
                1 -> AccountsTabScreen(
                    accounts = dashState.snapshot?.summary?.accounts.orEmpty(),
                    isMasked = dashState.isPrivacyMasked,
                )
                2 -> InvestmentsTabScreen(
                    byType = dashState.snapshot?.portfolio?.byType.orEmpty(),
                    totalCurrent = dashState.snapshot?.portfolio?.totalCurrent ?: 0.0,
                    isMasked = dashState.isPrivacyMasked,
                )
                3 -> ActivityTabScreen(
                    transactions = dashState.snapshot?.summary?.recentTransactions.orEmpty(),
                    isMasked = dashState.isPrivacyMasked,
                )
            }
        }
    }
}

@Composable
private fun AccountsTabScreen(
    accounts: List<com.finsure.mobile.data.model.HoldingDto>,
    isMasked: Boolean,
) {
    val colors = FinTheme.colors
    LazyColumn(
        contentPadding = PaddingValues(FinSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(FinSpacing.md),
        modifier = Modifier.fillMaxSize().background(colors.bgCanvas),
    ) {
        item {
            Text("Accounts", style = FinTitleLarge, color = colors.textPrimary)
        }
        items(accounts, key = { it.id }) { acct ->
            Surface(
                color = colors.surfacePrimary,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(FinSpacing.lg),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(acct.nickname, style = FinBodyLarge, color = colors.textPrimary)
                        Text(
                            acct.institution ?: acct.holdingType.replace("_", " ").uppercase(),
                            style = FinBodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                    FinAmountText(
                        amount = if (acct.isAsset) acct.latestBalance else -kotlin.math.abs(acct.latestBalance),
                        isMasked = isMasked,
                        style = FinBodyLarge,
                        color = if (acct.isAsset || isMasked) colors.textPrimary else colors.loss,
                    )
                }
            }
        }
    }
}

@Composable
private fun InvestmentsTabScreen(
    byType: List<com.finsure.mobile.data.model.TypeSummaryDto>,
    totalCurrent: Double,
    isMasked: Boolean,
) {
    val colors = FinTheme.colors
    LazyColumn(
        contentPadding = PaddingValues(FinSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(FinSpacing.md),
        modifier = Modifier.fillMaxSize().background(colors.bgCanvas),
    ) {
        item {
            Text("Investments", style = FinTitleLarge, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(FinSpacing.xs))
            FinAmountText(
                amount = totalCurrent,
                isMasked = isMasked,
                style = FinTitleLarge,
                color = colors.textSecondary,
            )
        }
        items(byType, key = { it.holdingType }) { bucket ->
            Surface(
                color = colors.surfacePrimary,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(FinSpacing.lg),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(bucket.label, style = FinBodyLarge, color = colors.textPrimary)
                        Text("${bucket.count} holdings", style = FinBodyMedium, color = colors.textSecondary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        FinAmountText(
                            amount = bucket.current,
                            isMasked = isMasked,
                            style = FinBodyLarge,
                            color = colors.textPrimary,
                        )
                        if (bucket.tracksReturns && bucket.pnlPct != null && !isMasked) {
                            Text(
                                text = CurrencyFormatter.formatPercent(bucket.pnlPct),
                                style = FinLabelSmall,
                                color = if (bucket.pnlPct >= 0.0) colors.gain else colors.loss,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityTabScreen(
    transactions: List<com.finsure.mobile.data.model.TransactionDto>,
    isMasked: Boolean,
) {
    val colors = FinTheme.colors
    LazyColumn(
        contentPadding = PaddingValues(FinSpacing.lg),
        modifier = Modifier.fillMaxSize().background(colors.bgCanvas),
    ) {
        item {
            Text("Recent Activity", style = FinTitleLarge, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(FinSpacing.md))
        }
        items(transactions, key = { it.id }) { txn ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = txn.merchant?.takeIf { it.isNotBlank() } ?: txn.description,
                        style = FinBodyLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(
                            CurrencyFormatter.formatShortDate(txn.txnDate),
                            txn.category,
                        ).joinToString(" \u00B7 "),
                        style = FinBodyMedium,
                        color = colors.textSecondary,
                    )
                }
                FinAmountText(
                    amount = txn.amount,
                    isMasked = isMasked,
                    style = FinBodyLarge,
                    showPlusSign = txn.amount > 0.0,
                    color = when {
                        isMasked -> colors.textPrimary
                        txn.amount > 0.0 -> colors.gain
                        else -> colors.textPrimary
                    },
                )
            }
            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
        }
    }
}
