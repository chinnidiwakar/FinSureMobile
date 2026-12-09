package com.finsure.mobile.feature.dashboard

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.designsystem.DeltaPill
import com.finsure.mobile.core.designsystem.FinAmountText
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinColors
import com.finsure.mobile.core.designsystem.FinDisplayHero
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinShimmerBox
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.designsystem.TactilePullToRefreshBox
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.data.model.NetWorthPointDto
import com.finsure.mobile.data.repository.DashboardSnapshot

@Composable
fun DashboardScreen(
    onLoggedOut: () -> Unit,
    onNavigateToTab: (Int) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinTheme.colors
    val haptics = LocalHapticFeedback.current

    TactilePullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refresh(initial = false) },
        modifier = Modifier.background(colors.bgCanvas),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = FinSpacing.lg,
                end = FinSpacing.lg,
                top = FinSpacing.md,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                DashboardHeader(
                    userName = state.userName,
                    syncedAt = state.snapshot?.summary?.netWorthSyncedAt,
                    isPrivacyMasked = state.isPrivacyMasked,
                    onTogglePrivacy = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.togglePrivacyMask()
                    },
                    onLogout = { viewModel.logout(onLoggedOut) },
                )
            }

            if (state.errorMessage != null) {
                item {
                    ErrorBanner(
                        message = state.errorMessage!!,
                        onRetry = { viewModel.refresh(initial = false) },
                    )
                }
            }

            when {
                state.isInitialLoading && state.snapshot == null -> {
                    item { DashboardSkeleton() }
                }
                state.snapshot != null -> {
                    val snap = state.snapshot!!
                    item {
                        NetWorthHeroSection(
                            state = state,
                            snapshot = snap,
                            onToggleGross = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleGrossNetWorth()
                            },
                            onSelectTimeframe = { tf ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.selectTimeframe(tf)
                            },
                        )
                    }

                    item {
                        AssetsLiabilitiesSection(
                            assets = snap.latestAssets,
                            liabilities = snap.latestLiabilities,
                            isMasked = state.isPrivacyMasked,
                        )
                    }

                    item {
                        InvestmentsSnapshotSection(
                            snapshot = snap,
                            isMasked = state.isPrivacyMasked,
                            onSeeAll = { onNavigateToTab(2) },
                        )
                    }

                    item {
                        CashAndPulseSection(
                            snapshot = snap,
                            isMasked = state.isPrivacyMasked,
                            onSeeAccounts = { onNavigateToTab(1) },
                            onSeeActivity = { onNavigateToTab(3) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    userName: String,
    syncedAt: String?,
    isPrivacyMasked: Boolean,
    onTogglePrivacy: () -> Unit,
    onLogout: () -> Unit,
) {
    val colors = FinTheme.colors
    val (syncLabel, isStale) = CurrencyFormatter.formatRelativeSync(syncedAt)
    val initial = userName.firstOrNull()?.uppercaseChar()?.toString() ?: "F"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.surfaceSecondary),
        ) {
            Text(text = initial, style = FinTitleMedium, color = colors.brandPrimary)
        }
        Spacer(modifier = Modifier.width(FinSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = "Wealth", style = FinTitleLarge, color = colors.textPrimary)
            Text(
                text = syncLabel,
                style = FinLabelSmall,
                color = if (isStale) colors.warning else colors.textSecondary,
            )
        }
        IconButton(onClick = onTogglePrivacy) {
            Icon(
                imageVector = if (isPrivacyMasked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = if (isPrivacyMasked) "Show balances" else "Hide balances",
                tint = colors.textSecondary,
            )
        }
        IconButton(onClick = onLogout) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = "Sign out",
                tint = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun NetWorthHeroSection(
    state: DashboardUiState,
    snapshot: DashboardSnapshot,
    onToggleGross: () -> Unit,
    onSelectTimeframe: (NetWorthTimeframe) -> Unit,
) {
    val colors = FinTheme.colors
    val summary = snapshot.summary
    val hasCounterparty = summary.counterpartyReceivable != 0.0 || summary.counterpartyPayable != 0.0
    var scrubbedPoint by remember { mutableStateOf<NetWorthPointDto?>(null) }

    val baseNetWorth = if (state.showGrossNetWorth) {
        summary.netWorthGross ?: summary.netWorth
    } else {
        summary.netWorthOwn ?: summary.netWorth
    }
    val displayedValue = scrubbedPoint?.let {
        if (state.showGrossNetWorth) it.netWorth else (it.netWorthOwn ?: it.netWorth)
    } ?: baseNetWorth

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FinSpacing.sm),
        ) {
            Text(
                text = scrubbedPoint?.let { "NET WORTH \u00B7 ${CurrencyFormatter.formatShortDate(it.date)}" }
                    ?: "NET WORTH",
                style = FinLabelSmall,
                color = colors.textSecondary,
            )
            if (hasCounterparty) {
                Surface(
                    color = colors.surfaceSecondary,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleGross),
                ) {
                    Text(
                        text = if (state.showGrossNetWorth) "Gross" else "Own",
                        style = FinLabelSmall,
                        color = colors.brandPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(FinSpacing.xs))

        FinAmountText(
            amount = displayedValue,
            isMasked = state.isPrivacyMasked,
            style = FinDisplayHero,
            color = colors.textPrimary,
        )

        Spacer(modifier = Modifier.height(FinSpacing.sm))

        if (state.periodDeltaAmount != null || state.periodDeltaPercent != null) {
            DeltaPill(
                deltaAmount = state.periodDeltaAmount,
                deltaPercent = state.periodDeltaPercent,
                isMasked = state.isPrivacyMasked,
            )
        }

        Spacer(modifier = Modifier.height(FinSpacing.md))

        NetWorthSparkline(
            points = state.filteredHistory,
            useGross = state.showGrossNetWorth,
            isPositive = (state.periodDeltaAmount ?: 0.0) >= 0.0,
            isMasked = state.isPrivacyMasked,
            onScrubPoint = { scrubbedPoint = it },
        )

        Spacer(modifier = Modifier.height(FinSpacing.sm))

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(colors.surfacePrimary)
                .padding(4.dp),
        ) {
            NetWorthTimeframe.entries.forEach { tf ->
                val selected = tf == state.selectedTimeframe
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) colors.surfaceTertiary else Color.Transparent)
                        .clickable { onSelectTimeframe(tf) },
                ) {
                    Text(
                        text = tf.label,
                        style = FinLabelSmall,
                        color = if (selected) colors.textPrimary else colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AssetsLiabilitiesSection(
    assets: Double,
    liabilities: Double,
    isMasked: Boolean,
) {
    val colors = FinTheme.colors
    Surface(
        color = colors.surfacePrimary,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(FinSpacing.lg)) {
            Text(
                text = "ASSETS & LIABILITIES",
                style = FinLabelSmall,
                color = colors.textSecondary,
            )
            Spacer(modifier = Modifier.height(FinSpacing.md))
            ProportionalSplitBar(
                segments = listOf(
                    colors.gain to assets,
                    colors.loss to liabilities,
                ),
            )
            Spacer(modifier = Modifier.height(FinSpacing.md))
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Total Assets", style = FinBodyMedium, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(2.dp))
                    FinAmountText(
                        amount = assets,
                        isMasked = isMasked,
                        style = FinTitleMedium,
                        color = colors.textPrimary,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Total Liabilities", style = FinBodyMedium, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(2.dp))
                    FinAmountText(
                        amount = liabilities,
                        isMasked = isMasked,
                        style = FinTitleMedium,
                        color = if (liabilities > 0.0 && !isMasked) colors.loss else colors.textPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun InvestmentsSnapshotSection(
    snapshot: DashboardSnapshot,
    isMasked: Boolean,
    onSeeAll: () -> Unit,
) {
    val colors = FinTheme.colors
    val portfolio = snapshot.portfolio

    Surface(
        color = colors.surfacePrimary,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(FinSpacing.lg)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("INVESTMENTS", style = FinLabelSmall, color = colors.textSecondary)
                TextButton(
                    onClick = onSeeAll,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Text("Details", style = FinLabelSmall, color = colors.brandPrimary)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                FinAmountText(
                    amount = portfolio.totalCurrent,
                    isMasked = isMasked,
                    style = FinTitleLarge,
                    color = colors.textPrimary,
                )
                if (portfolio.totalInvested > 0.0) {
                    DeltaPill(
                        deltaAmount = portfolio.totalPnl,
                        deltaPercent = portfolio.totalPnlPct,
                        isMasked = isMasked,
                    )
                }
            }

            if (portfolio.byType.isNotEmpty()) {
                Spacer(modifier = Modifier.height(FinSpacing.md))
                ProportionalSplitBar(
                    segments = portfolio.byType.map { assetColor(it.holdingType, colors) to it.current },
                )
                Spacer(modifier = Modifier.height(FinSpacing.md))

                val topBuckets = portfolio.byType.sortedByDescending { it.current }.take(4)
                topBuckets.forEachIndexed { idx, bucket ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(assetColor(bucket.holdingType, colors)),
                        )
                        Spacer(modifier = Modifier.width(FinSpacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bucket.label, style = FinBodyLarge, color = colors.textPrimary)
                            Text(
                                text = "${bucket.count} holdings",
                                style = FinBodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            FinAmountText(
                                amount = bucket.current,
                                isMasked = isMasked,
                                style = FinBodyLarge,
                                color = colors.textPrimary,
                            )
                            val subText = when {
                                isMasked -> "\u2022\u2022\u2022%"
                                !bucket.tracksReturns -> "Balance only"
                                bucket.pnlPct != null -> CurrencyFormatter.formatPercent(bucket.pnlPct)
                                else -> ""
                            }
                            val subColor = when {
                                isMasked || !bucket.tracksReturns -> colors.textMuted
                                (bucket.pnlPct ?: 0.0) >= 0.0 -> colors.gain
                                else -> colors.loss
                            }
                            if (subText.isNotEmpty()) {
                                Text(subText, style = FinLabelSmall, color = subColor)
                            }
                        }
                    }
                    if (idx < topBuckets.lastIndex) {
                        HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(FinSpacing.sm))
                Text(
                    text = "No investment holdings tracked yet.",
                    style = FinBodyMedium,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun CashAndPulseSection(
    snapshot: DashboardSnapshot,
    isMasked: Boolean,
    onSeeAccounts: () -> Unit,
    onSeeActivity: () -> Unit,
) {
    val colors = FinTheme.colors
    val accounts = snapshot.summary.accounts.take(4)
    val currentMonth = snapshot.summary.monthlySpend.lastOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        if (currentMonth != null) {
            Surface(
                color = colors.surfacePrimary,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(FinSpacing.lg)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("MONTHLY CASH FLOW", style = FinLabelSmall, color = colors.textSecondary)
                        TextButton(
                            onClick = onSeeActivity,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        ) {
                            Text("Activity", style = FinLabelSmall, color = colors.brandPrimary)
                        }
                    }
                    Spacer(modifier = Modifier.height(FinSpacing.sm))
                    MonthlyCashFlowBar(
                        income = currentMonth.income,
                        spend = currentMonth.total,
                        isMasked = isMasked,
                    )
                }
            }
        }

        if (accounts.isNotEmpty()) {
            Surface(
                color = colors.surfacePrimary,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(FinSpacing.lg)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("CASH & CARDS", style = FinLabelSmall, color = colors.textSecondary)
                        TextButton(
                            onClick = onSeeAccounts,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        ) {
                            Text("All accounts", style = FinLabelSmall, color = colors.brandPrimary)
                        }
                    }

                    accounts.forEachIndexed { idx, acct ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceSecondary),
                            ) {
                                Icon(
                                    imageVector = if (acct.isAsset) Icons.Rounded.AccountBalance else Icons.Rounded.CreditCard,
                                    contentDescription = null,
                                    tint = if (acct.isAsset) colors.textPrimary else colors.loss,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(FinSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = acct.nickname,
                                    style = FinBodyLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = acct.institution ?: acct.holdingType.replace("_", " ").uppercase(),
                                    style = FinBodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                            FinAmountText(
                                amount = if (acct.isAsset) acct.latestBalance else -kotlin.math.abs(acct.latestBalance),
                                isMasked = isMasked,
                                style = FinBodyLarge,
                                color = if (acct.isAsset || isMasked) colors.textPrimary else colors.loss,
                            )
                        }
                        if (idx < accounts.lastIndex) {
                            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    onRetry: () -> Unit,
) {
    val colors = FinTheme.colors
    Surface(
        color = colors.lossSubtle,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = FinSpacing.lg, vertical = FinSpacing.sm),
        ) {
            Text(
                text = message,
                style = FinBodyMedium,
                color = colors.loss,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry) {
                Text("Retry", style = FinLabelSmall, color = colors.loss)
            }
        }
    }
}

@Composable
private fun DashboardSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column {
            FinShimmerBox(modifier = Modifier.width(96.dp).height(14.dp), cornerRadius = 6.dp)
            Spacer(modifier = Modifier.height(10.dp))
            FinShimmerBox(modifier = Modifier.width(220.dp).height(40.dp), cornerRadius = 10.dp)
            Spacer(modifier = Modifier.height(14.dp))
            FinShimmerBox(modifier = Modifier.fillMaxWidth().height(84.dp), cornerRadius = 12.dp)
        }
        FinShimmerBox(modifier = Modifier.fillMaxWidth().height(118.dp), cornerRadius = 16.dp)
        FinShimmerBox(modifier = Modifier.fillMaxWidth().height(210.dp), cornerRadius = 16.dp)
        FinShimmerBox(modifier = Modifier.fillMaxWidth().height(160.dp), cornerRadius = 16.dp)
    }
}

private fun assetColor(holdingType: String, colors: FinColors): Color = when (holdingType) {
    "stock", "etf" -> colors.assetStocks
    "mutual_fund" -> colors.assetMutualFunds
    "us_stock" -> colors.assetUsStocks
    "nps", "ppf", "epf" -> colors.assetRetirement
    "gold" -> colors.assetGold
    else -> colors.assetFixedDeposit
}
