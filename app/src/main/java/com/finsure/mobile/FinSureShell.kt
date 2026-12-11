package com.finsure.mobile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.designsystem.FloatingBottomNav
import com.finsure.mobile.core.designsystem.FloatingNavItem
import com.finsure.mobile.core.designsystem.TwelveMonthBarChart
import com.finsure.mobile.core.designsystem.privacyBlur
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.data.model.BillDto
import com.finsure.mobile.data.model.RecurringSeriesDto
import com.finsure.mobile.feature.dashboard.DashboardScreen
import com.finsure.mobile.feature.dashboard.DashboardViewModel

private val BENTO_NAV_ITEMS = listOf(
    FloatingNavItem("Cards", Icons.Rounded.AccountBalanceWallet),
    FloatingNavItem("Analytics", Icons.Rounded.BarChart),
    FloatingNavItem("Dashboard", Icons.Rounded.Home),
    FloatingNavItem("Assets", Icons.AutoMirrored.Rounded.ShowChart),
    FloatingNavItem("More", Icons.Rounded.GridView),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinSureShell(
    onLoggedOut: () -> Unit,
    dashboardViewModel: DashboardViewModel = hiltViewModel(),
) {
    // Center index 2 ("Dashboard") is default selected
    var selectedTab by rememberSaveable { mutableIntStateOf(2) }
    var showSettingsSheet by remember { mutableStateOf(false) }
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
                0 -> CardsTabScreen(
                    accounts = dashState.snapshot?.summary?.accounts.orEmpty(),
                    isMasked = dashState.isPrivacyMasked,
                )
                1 -> AnalyticsTabScreen(
                    months = dashState.snapshot?.summary?.monthlySpend.orEmpty(),
                    transactions = dashState.snapshot?.summary?.recentTransactions.orEmpty(),
                    isMasked = dashState.isPrivacyMasked,
                )
                2 -> DashboardScreen(
                    onOpenSettings = { showSettingsSheet = true },
                    onNavigateToTab = { selectedTab = it },
                    viewModel = dashboardViewModel,
                )
                3 -> AssetsTabScreen(
                    byType = dashState.snapshot?.portfolio?.byType.orEmpty(),
                    totalCurrent = dashState.snapshot?.portfolio?.totalCurrent ?: 0.0,
                    isMasked = dashState.isPrivacyMasked,
                )
                4 -> MoreTabScreen(
                    bills = dashState.snapshot?.bills.orEmpty(),
                    recurring = dashState.snapshot?.recurring?.active.orEmpty(),
                    isMasked = dashState.isPrivacyMasked,
                    onOpenSettings = { showSettingsSheet = true },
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

    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            containerColor = colors.surfacePrimary,
            contentColor = colors.textPrimary,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(FinSpacing.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FinSpacing.xl, vertical = FinSpacing.md),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val initial = dashState.userName.firstOrNull()?.uppercaseChar()?.toString() ?: "F"
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceSecondary),
                    ) {
                        Text(initial, style = FinTitleMedium, color = colors.textPrimary)
                    }
                    Spacer(modifier = Modifier.width(FinSpacing.md))
                    Column {
                        Text(
                            text = dashState.userName.ifBlank { "FinOS Account" },
                            style = FinTitleMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Connected to FinOS",
                            style = FinBodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                }

                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text("Dark Mode", style = FinBodyLarge, color = colors.textPrimary)
                        Text("Obsidian Bento palette", style = FinBodyMedium, color = colors.textSecondary)
                    }
                    Switch(
                        checked = colors.isDark,
                        onCheckedChange = { dashboardViewModel.setDarkTheme(it) },
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text("Privacy Blur", style = FinBodyLarge, color = colors.textPrimary)
                        Text("Blur sensitive balances", style = FinBodyMedium, color = colors.textSecondary)
                    }
                    Switch(
                        checked = dashState.isPrivacyMasked,
                        onCheckedChange = { dashboardViewModel.togglePrivacyMask() },
                    )
                }

                Spacer(modifier = Modifier.height(FinSpacing.sm))

                Button(
                    onClick = {
                        showSettingsSheet = false
                        dashboardViewModel.logout(onLoggedOut)
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.lossSubtle,
                        contentColor = colors.loss,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", style = FinBodyLarge)
                }

                Spacer(modifier = Modifier.height(FinSpacing.lg))
            }
        }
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

@Composable
private fun MoreTabScreen(
    bills: List<BillDto>,
    recurring: List<RecurringSeriesDto>,
    isMasked: Boolean,
    onOpenSettings: () -> Unit,
) {
    val colors = FinTheme.colors
    val openBills = bills.filter { it.displayStatus != "paid" && it.displayStatus != "dismissed" }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = FinSpacing.lg, end = FinSpacing.lg, top = FinSpacing.lg, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
        ) {
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("FinOS Modules", style = FinTitleLarge, color = colors.textPrimary)
                    Surface(
                        color = colors.surfacePrimary,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenSettings),
                    ) {
                        Text(
                            text = "Settings",
                            style = FinLabelSmall,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Receipt,
                            contentDescription = null,
                            tint = colors.brandPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("UPCOMING BILLS", style = FinLabelSmall, color = colors.textSecondary)
                    }
                    Spacer(modifier = Modifier.height(FinSpacing.sm))
                    if (openBills.isEmpty()) {
                        Text("No open bills due.", style = FinBodyMedium, color = colors.textSecondary)
                    } else {
                        openBills.take(5).forEachIndexed { idx, bill ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bill.biller, style = FinBodyLarge, color = colors.textPrimary)
                                    Text(
                                        text = "Due ${CurrencyFormatter.formatShortDate(bill.dueDate)} \u00B7 ${bill.displayStatus.replace("_", " ")}",
                                        style = FinBodyMedium,
                                        color = if (bill.displayStatus == "overdue") colors.loss else colors.textSecondary,
                                    )
                                }
                                FinAmountText(
                                    amount = bill.amountDue,
                                    isMasked = isMasked,
                                    style = FinBodyLarge,
                                    color = colors.textPrimary,
                                )
                            }
                            if (idx < openBills.take(5).lastIndex) {
                                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                            }
                        }
                    }
                }
            }

            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Autorenew,
                            contentDescription = null,
                            tint = colors.brandPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("RECURRING & SUBSCRIPTIONS", style = FinLabelSmall, color = colors.textSecondary)
                    }
                    Spacer(modifier = Modifier.height(FinSpacing.sm))
                    if (recurring.isEmpty()) {
                        Text("No active recurring series.", style = FinBodyMedium, color = colors.textSecondary)
                    } else {
                        recurring.take(6).forEachIndexed { idx, item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.merchantLabel, style = FinBodyLarge, color = colors.textPrimary)
                                    Text(
                                        text = "${item.cadence} \u00B7 ${item.kind}",
                                        style = FinBodyMedium,
                                        color = colors.textSecondary,
                                    )
                                }
                                FinAmountText(
                                    amount = item.typicalAmount,
                                    isMasked = isMasked,
                                    style = FinBodyLarge,
                                    color = colors.textPrimary,
                                )
                            }
                            if (idx < recurring.take(6).lastIndex) {
                                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
