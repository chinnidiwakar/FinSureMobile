package com.finsure.mobile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.designsystem.BentoCard
import com.finsure.mobile.core.designsystem.FinAmountText
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.core.designsystem.FloatingBottomNav
import com.finsure.mobile.core.designsystem.FloatingNavItem
import com.finsure.mobile.core.designsystem.TwelveMonthBarChart
import com.finsure.mobile.core.designsystem.privacyBlur
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.feature.dashboard.DashboardScreen
import com.finsure.mobile.feature.dashboard.DashboardViewModel

private val BENTO_NAV_ITEMS = listOf(
    FloatingNavItem("Overview", Icons.Rounded.Home),
    FloatingNavItem("Cards", Icons.Rounded.AccountBalanceWallet),
    FloatingNavItem("Analytics", Icons.Rounded.BarChart),
    FloatingNavItem("Assets", Icons.AutoMirrored.Rounded.ShowChart),
)

@Composable
fun FinSureShell(
    onLoggedOut: () -> Unit,
    dashboardViewModel: DashboardViewModel = hiltViewModel(),
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val colors = FinTheme.colors
    val dashState by dashboardViewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas)
            .statusBarsPadding(),
    ) {
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                fadeIn(animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) togetherWith
                    fadeOut(animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
            },
            label = "tabTransition",
            modifier = Modifier.fillMaxSize(),
        ) { tab ->
            when (tab) {
                0 -> DashboardScreen(
                    onLoggedOut = onLoggedOut,
                    onNavigateToTab = { selectedTab = it },
                    viewModel = dashboardViewModel,
                )
                1 -> CardsTabScreen(
                    accounts = dashState.snapshot?.summary?.accounts.orEmpty(),
                    isMasked = dashState.isPrivacyMasked,
                )
                2 -> AnalyticsTabScreen(
                    months = dashState.snapshot?.summary?.monthlySpend.orEmpty(),
                    transactions = dashState.snapshot?.summary?.recentTransactions.orEmpty(),
                    isMasked = dashState.isPrivacyMasked,
                )
                3 -> AssetsTabScreen(
                    byType = dashState.snapshot?.portfolio?.byType.orEmpty(),
                    totalCurrent = dashState.snapshot?.portfolio?.totalCurrent ?: 0.0,
                    isMasked = dashState.isPrivacyMasked,
                )
            }
        }

        FloatingBottomNav(
            items = BENTO_NAV_ITEMS,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun CardsTabScreen(
    accounts: List<com.finsure.mobile.data.model.HoldingDto>,
    isMasked: Boolean,
) {
    val colors = FinTheme.colors
    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = FinSpacing.lg, end = FinSpacing.lg, top = FinSpacing.lg, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(FinSpacing.md),
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
        ) {
            item {
                Text("Cards & Accounts", style = FinTitleLarge, color = colors.textPrimary)
            }
            items(accounts, key = { it.id }) { acct ->
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acct.nickname, style = FinBodyLarge, color = colors.textPrimary)
                            Text(
                                acct.institution ?: acct.holdingType.replace("_", " ").uppercase(),
                                style = FinBodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                        FinAmountText(
                            amount = if (acct.isAsset) acct.currentBalance else -kotlin.math.abs(acct.currentBalance),
                            isMasked = isMasked,
                            style = FinBodyLarge,
                            color = if (acct.isAsset) colors.textPrimary else colors.loss,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsTabScreen(
    months: List<com.finsure.mobile.data.model.MonthlySpendDto>,
    transactions: List<com.finsure.mobile.data.model.TransactionDto>,
    isMasked: Boolean,
) {
    val colors = FinTheme.colors
    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = FinSpacing.lg, end = FinSpacing.lg, top = FinSpacing.lg, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
        ) {
            item {
                Text("12-Month Analytics", style = FinTitleLarge, color = colors.textPrimary)
            }
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    TwelveMonthBarChart(
                        months = months,
                        isMasked = isMasked,
                        animateOnMount = false,
                    )
                }
            }
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text("RECENT TRANSACTIONS", style = FinLabelSmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(FinSpacing.sm))
                    transactions.forEachIndexed { idx, txn ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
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
                                color = if (!isMasked && txn.amount > 0.0) colors.gain else colors.textPrimary,
                            )
                        }
                        if (idx < transactions.lastIndex) {
                            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssetsTabScreen(
    byType: List<com.finsure.mobile.data.model.TypeSummaryDto>,
    totalCurrent: Double,
    isMasked: Boolean,
) {
    val colors = FinTheme.colors
    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = FinSpacing.lg, end = FinSpacing.lg, top = FinSpacing.lg, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(FinSpacing.md),
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
        ) {
            item {
                Text("Goals & Assets", style = FinTitleLarge, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(FinSpacing.xs))
                FinAmountText(
                    amount = totalCurrent,
                    isMasked = isMasked,
                    style = FinTitleLarge,
                    color = colors.textSecondary,
                )
            }
            items(byType, key = { it.holdingType }) { bucket ->
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                            if (bucket.tracksReturns && bucket.pnlPct != null) {
                                Text(
                                    text = CurrencyFormatter.formatPercent(bucket.pnlPct),
                                    style = FinLabelSmall,
                                    color = if (bucket.pnlPct >= 0.0) colors.gain else colors.loss,
                                    modifier = Modifier.privacyBlur(isMasked, blurRadius = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
