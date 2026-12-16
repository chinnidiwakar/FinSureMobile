package com.finsure.mobile.feature.wealth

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.designsystem.AssetColors
import com.finsure.mobile.core.designsystem.BentoCard
import com.finsure.mobile.core.designsystem.FinAmountText
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinEmptyState
import com.finsure.mobile.core.designsystem.FinErrorState
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinPillChip
import com.finsure.mobile.core.designsystem.FinScreenHeader
import com.finsure.mobile.core.designsystem.FinSectionSkeleton
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.GradientHeroCard
import com.finsure.mobile.core.designsystem.TactilePullToRefreshBox
import com.finsure.mobile.core.designsystem.privacyBlur
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.core.util.NetWorthTimeframe
import com.finsure.mobile.core.util.RefreshOnResume
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.InvestmentHoldingDto
import com.finsure.mobile.data.model.NetWorthPointDto
import com.finsure.mobile.data.model.TypeSummaryDto
import com.finsure.mobile.feature.dashboard.NetWorthSparkline
import com.finsure.mobile.feature.dashboard.ProportionalSplitBar

@Composable
fun WealthScreen(
    userName: String,
    onOpenSettings: () -> Unit,
    onOpenAccounts: () -> Unit,
    viewModel: WealthViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isMasked by viewModel.isPrivacyMasked.collectAsStateWithLifecycle(initialValue = false)
    val colors = FinTheme.colors
    var selectedInvestmentId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedAccountId by rememberSaveable { mutableStateOf<String?>(null) }

    RefreshOnResume { viewModel.refresh() }

    val selectedInvestment = state.portfolio?.holdings?.firstOrNull { it.id == selectedInvestmentId }
    val selectedAccount = state.accounts.firstOrNull { it.id == selectedAccountId }

    TactilePullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier.background(colors.bgCanvas),
    ) {
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = FinSpacing.lg,
                    end = FinSpacing.lg,
                    top = FinSpacing.lg,
                    bottom = 112.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(FinSpacing.lg),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
            ) {
                item {
                    FinScreenHeader(
                        title = "Wealth",
                        subtitle = "Net worth, investments & accounts",
                        userName = userName,
                        onOpenSettings = onOpenSettings,
                        trailing = {
                            TextButton(onClick = onOpenAccounts) {
                                Text("Accounts", style = FinLabelSmall, color = colors.brandPrimary)
                            }
                        },
                    )
                }

                if (state.errorMessage != null) {
                    item {
                        FinErrorState(
                            message = state.errorMessage!!,
                            onRetry = { viewModel.refresh() },
                        )
                    }
                }

                if (state.isInitialLoading) {
                    items(3) { FinSectionSkeleton(height = 130.dp) }
                } else if (state.portfolio != null) {
                    item {
                        NetWorthHero(
                            state = state,
                            isMasked = isMasked,
                            onSelectTimeframe = viewModel::selectTimeframe,
                        )
                    }

                    val byType = state.portfolio?.byType.orEmpty()
                    if (byType.isNotEmpty()) {
                        item {
                            AllocationCard(
                                byType = byType,
                                selectedType = state.selectedType,
                                isMasked = isMasked,
                                onSelectType = viewModel::selectType,
                            )
                        }
                    }

                    item {
                        PortfolioCard(
                            invested = state.portfolio?.totalInvested ?: 0.0,
                            current = state.portfolio?.totalCurrent ?: 0.0,
                            pnl = state.portfolio?.totalPnl ?: 0.0,
                            pnlPct = state.portfolio?.totalPnlPct ?: 0.0,
                            isMasked = isMasked,
                        )
                    }

                    item {
                        HoldingsCard(
                            byType = byType,
                            holdings = state.filteredHoldings,
                            selectedType = state.selectedType,
                            isMasked = isMasked,
                            onSelectType = viewModel::selectType,
                            onSelectHolding = { selectedInvestmentId = it.id },
                        )
                    }

                    if (state.accounts.isNotEmpty()) {
                        item {
                            AccountsCard(
                                accounts = state.accounts,
                                isMasked = isMasked,
                                onSelectAccount = { selectedAccountId = it.id },
                                onManage = onOpenAccounts,
                            )
                        }
                    } else {
                        item {
                            BentoCard(modifier = Modifier.fillMaxWidth()) {
                                FinEmptyState(
                                    icon = Icons.Rounded.Inbox,
                                    title = "No balances yet",
                                    body = "Add an account or holding to track its balance.",
                                )
                                TextButton(
                                    onClick = onOpenAccounts,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Manage accounts", color = colors.brandPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedInvestment != null) {
        InvestmentHoldingSheet(
            holding = selectedInvestment,
            isMasked = isMasked,
            onDismiss = { selectedInvestmentId = null },
        )
    }
    if (selectedAccount != null) {
        AccountDetailSheet(
            holding = selectedAccount,
            isMasked = isMasked,
            onDismiss = { selectedAccountId = null },
        )
    }
}

@Composable
private fun NetWorthHero(
    state: WealthUiState,
    isMasked: Boolean,
    onSelectTimeframe: (NetWorthTimeframe) -> Unit,
) {
    val colors = FinTheme.colors
    var scrubbed by remember { mutableStateOf<NetWorthPointDto?>(null) }
    val displayed = scrubbed?.let { it.netWorthOwn ?: it.netWorth } ?: state.latestNetWorth
    val deltaPositive = (state.periodDeltaAmount ?: 0.0) >= 0.0
    val points = state.filteredHistory

    GradientHeroCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = scrubbed?.let { "NET WORTH · ${CurrencyFormatter.formatShortDate(it.date)}" }
                        ?: "NET WORTH",
                    style = FinLabelSmall,
                    color = colors.heroInk.copy(alpha = 0.72f),
                )
                if (state.periodDeltaPercent != null) {
                    Text(
                        text = CurrencyFormatter.formatPercent(state.periodDeltaPercent!!),
                        style = FinLabelSmall,
                        color = colors.heroInk,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.heroInk.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .privacyBlur(isMasked, blurRadius = 6.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            FinAmountText(
                amount = displayed,
                isMasked = isMasked,
                style = com.finsure.mobile.core.designsystem.FinDisplayHero,
                color = colors.heroInk,
            )
            if (state.periodDeltaAmount != null) {
                Text(
                    text = "${CurrencyFormatter.formatInr(state.periodDeltaAmount!!, showPlusSign = true)} (${state.timeframe.label})",
                    style = FinBodyMedium,
                    color = colors.heroInk.copy(alpha = 0.75f),
                    modifier = Modifier.privacyBlur(isMasked, blurRadius = 7.dp),
                )
            }
            Spacer(modifier = Modifier.height(FinSpacing.md))
            NetWorthSparkline(
                points = points,
                useGross = false,
                isPositive = deltaPositive,
                isMasked = isMasked,
                onScrubPoint = { scrubbed = it },
                strokeColorOverride = colors.heroInk,
            )
            if (points.size >= 2) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = CurrencyFormatter.formatShortDate(points.first().date),
                        style = FinLabelSmall,
                        color = colors.heroInk.copy(alpha = 0.6f),
                    )
                    Text(
                        text = CurrencyFormatter.formatShortDate(points.last().date),
                        style = FinLabelSmall,
                        color = colors.heroInk.copy(alpha = 0.6f),
                    )
                }
            }
            Spacer(modifier = Modifier.height(FinSpacing.sm))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.heroInk.copy(alpha = 0.08f))
                    .padding(4.dp),
            ) {
                NetWorthTimeframe.entries.forEach { timeframe ->
                    val selected = timeframe == state.timeframe
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) colors.heroInk else Color.Transparent)
                            .clickable { onSelectTimeframe(timeframe) },
                    ) {
                        Text(
                            text = timeframe.label,
                            style = FinLabelSmall,
                            color = if (selected) {
                                // The pill is always heroInk (cream), so its label is always dark ink.
                                Color(0xFF16110D)
                            } else {
                                colors.heroInk.copy(alpha = 0.78f)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AllocationCard(
    byType: List<TypeSummaryDto>,
    selectedType: String?,
    isMasked: Boolean,
    onSelectType: (String) -> Unit,
) {
    val colors = FinTheme.colors
    val segments = byType.map { AssetColors.colorFor(it.holdingType) to it.current }
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Text("ASSET ALLOCATION", style = FinLabelSmall, color = colors.textSecondary)
        Spacer(modifier = Modifier.height(FinSpacing.md))
        ProportionalSplitBar(segments = segments)
        Spacer(modifier = Modifier.height(FinSpacing.md))
        byType.forEach { bucket ->
            val selected = bucket.holdingType == selectedType
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectType(bucket.holdingType) }
                    .background(if (selected) colors.surfaceSecondary else Color.Transparent)
                    .padding(vertical = 6.dp, horizontal = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(AssetColors.colorFor(bucket.holdingType)),
                )
                Spacer(modifier = Modifier.width(FinSpacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(bucket.label, style = FinBodyLarge, color = colors.textPrimary, maxLines = 1)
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

@Composable
private fun PortfolioCard(
    invested: Double,
    current: Double,
    pnl: Double,
    pnlPct: Double,
    isMasked: Boolean,
) {
    val colors = FinTheme.colors
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Text("PORTFOLIO", style = FinLabelSmall, color = colors.textSecondary)
        Spacer(modifier = Modifier.height(FinSpacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(FinSpacing.lg)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Invested", style = FinBodyMedium, color = colors.textSecondary)
                FinAmountText(
                    amount = invested,
                    isMasked = isMasked,
                    style = FinBodyLarge,
                    color = colors.textPrimary,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Current", style = FinBodyMedium, color = colors.textSecondary)
                FinAmountText(
                    amount = current,
                    isMasked = isMasked,
                    style = FinBodyLarge,
                    color = colors.textPrimary,
                )
            }
        }
        Spacer(modifier = Modifier.height(FinSpacing.md))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (invested > 0.0) {
                    "P&L ${CurrencyFormatter.formatInr(pnl, showPlusSign = true)}"
                } else {
                    "Balance-only holdings"
                },
                style = FinBodyMedium,
                color = if (pnl >= 0.0) colors.gain else colors.loss,
                modifier = Modifier.privacyBlur(isMasked && invested > 0.0, blurRadius = 7.dp),
            )
            Spacer(modifier = Modifier.weight(1f))
            if (invested > 0.0) {
                Text(
                    text = CurrencyFormatter.formatPercent(pnlPct),
                    style = FinLabelSmall,
                    color = if (pnl >= 0.0) colors.gain else colors.loss,
                    modifier = Modifier.privacyBlur(isMasked, blurRadius = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun HoldingsCard(
    byType: List<TypeSummaryDto>,
    holdings: List<InvestmentHoldingDto>,
    selectedType: String?,
    isMasked: Boolean,
    onSelectType: (String) -> Unit,
    onSelectHolding: (InvestmentHoldingDto) -> Unit,
) {
    val colors = FinTheme.colors
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "HOLDINGS",
                style = FinLabelSmall,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            Text("${holdings.size}", style = FinLabelSmall, color = colors.textMuted)
        }
        Spacer(modifier = Modifier.height(FinSpacing.sm))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FinPillChip(
                    label = "All",
                    selected = selectedType == null,
                    onClick = { if (selectedType != null) onSelectType(selectedType) },
                )
            }
            items(byType, key = { it.holdingType }) { bucket ->
                FinPillChip(
                    label = bucket.label,
                    selected = selectedType == bucket.holdingType,
                    onClick = { onSelectType(bucket.holdingType) },
                )
            }
        }
        Spacer(modifier = Modifier.height(FinSpacing.sm))
        if (holdings.isEmpty()) {
            Text(
                text = "No holdings in this bucket.",
                style = FinBodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(vertical = FinSpacing.md),
            )
        } else {
            holdings.forEachIndexed { index, holding ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectHolding(holding) }
                        .padding(vertical = 8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = holding.tradingSymbol?.takeIf { it.isNotBlank() } ?: holding.nickname,
                            style = FinBodyLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = listOfNotNull(
                                holding.subtype,
                                holding.broker,
                                formatQuantity(holding.quantity),
                            ).joinToString(" · "),
                            style = FinBodyMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        FinAmountText(
                            amount = holding.currentValue ?: holding.investedValue,
                            isMasked = isMasked,
                            style = FinBodyLarge,
                            color = colors.textPrimary,
                        )
                        if (holding.pnlPct != null && holding.currentValue != null) {
                            Text(
                                text = CurrencyFormatter.formatPercent(holding.pnlPct),
                                style = FinLabelSmall,
                                color = if (holding.pnlPct >= 0.0) colors.gain else colors.loss,
                                modifier = Modifier.privacyBlur(isMasked, blurRadius = 6.dp),
                            )
                        }
                    }
                }
                if (index < holdings.lastIndex) {
                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                }
            }
        }
    }
}

@Composable
private fun AccountsCard(
    accounts: List<HoldingDto>,
    isMasked: Boolean,
    onSelectAccount: (HoldingDto) -> Unit,
    onManage: () -> Unit,
) {
    val colors = FinTheme.colors
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "ACCOUNTS & CARDS",
                style = FinLabelSmall,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onManage) {
                Text("Manage", style = FinLabelSmall, color = colors.brandPrimary)
            }
        }
        Spacer(modifier = Modifier.height(FinSpacing.sm))
        accounts.forEachIndexed { index, account ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectAccount(account) }
                    .padding(vertical = 8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.nickname,
                        style = FinBodyLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(
                            account.institution,
                            account.mask,
                            account.displayType.uppercase(),
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                        style = FinBodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    FinAmountText(
                        amount = if (account.isAsset) account.balance else -kotlin.math.abs(account.balance),
                        isMasked = isMasked,
                        style = FinBodyLarge,
                        color = if (account.isAsset) colors.textPrimary else colors.loss,
                    )
                    Text(
                        text = CurrencyFormatter.formatShortDate(account.balanceAsOf),
                        style = FinLabelSmall,
                        color = colors.textMuted,
                    )
                }
            }
            if (index < accounts.lastIndex) {
                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
            }
        }
    }
}

private fun formatQuantity(quantity: Double): String =
    if (quantity == quantity.toLong().toDouble()) quantity.toLong().toString()
    else String.format(java.util.Locale.US, "%.2f", quantity)
