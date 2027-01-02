package com.finsure.mobile.feature.wealth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.finsure.mobile.core.adaptive.FinPosture
import com.finsure.mobile.core.adaptive.LocalFinAdaptive
import com.finsure.mobile.core.adaptive.LocalFinHinge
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
import com.finsure.mobile.core.designsystem.privacyMaskText
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.core.util.NetWorthTimeframe
import com.finsure.mobile.core.util.RefreshOnResume
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.InvestmentHoldingDto
import com.finsure.mobile.data.model.TypeSummaryDto
import com.finsure.mobile.feature.dashboard.ProportionalSplitBar

@Composable
fun WealthScreen(
    userName: String,
    onOpenSettings: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenAnalytics: () -> Unit = {},
    onOpenReports: () -> Unit = {},
    viewModel: WealthViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isMasked by viewModel.isPrivacyMasked.collectAsStateWithLifecycle()
    val colors = FinTheme.colors
    val adaptive = LocalFinAdaptive.current
    val hinge = LocalFinHinge.current
    val tabletopHinge = hinge.isSeparating && hinge.posture == FinPosture.Tabletop
    val isMasterDetail = adaptive.masterDetail && !tabletopHinge
    var selectedInvestmentId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedAccountId by rememberSaveable { mutableStateOf<String?>(null) }

    RefreshOnResume { viewModel.refresh() }

    val selectedInvestment = state.portfolio?.holdings?.firstOrNull { it.id == selectedInvestmentId }
    val selectedAccount = state.accounts.firstOrNull { it.id == selectedAccountId }

    BackHandler(enabled = isMasterDetail && selectedInvestmentId != null) {
        selectedInvestmentId = null
    }

    TactilePullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier.background(colors.bgCanvas),
    ) {
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
            if (isMasterDetail) {
                WealthTabletContent(
                    state = state,
                    isMasked = isMasked,
                    adaptive = adaptive,
                    userName = userName,
                    onOpenSettings = onOpenSettings,
                    onOpenAccounts = onOpenAccounts,
                    onOpenAnalytics = onOpenAnalytics,
                    onOpenReports = onOpenReports,
                    onSelectTimeframe = viewModel::selectTimeframe,
                    onSelectType = viewModel::selectType,
                    selectedInvestment = selectedInvestment,
                    onSelectHolding = { selectedInvestmentId = it.id },
                    onDismissInvestment = { selectedInvestmentId = null },
                    onSelectAccount = { selectedAccountId = it.id },
                    onRetry = { viewModel.refresh() },
                )
            } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = adaptive.screenPadding,
                    end = adaptive.screenPadding,
                    top = adaptive.screenPadding.coerceAtMost(24.dp),
                    bottom = adaptive.bottomContentPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(FinSpacing.lg),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = adaptive.contentMaxWidth),
            ) {
                item {
                    FinScreenHeader(
                        title = "Wealth",
                        subtitle = "Net worth, investments & accounts",
                        userName = userName,
                        onOpenSettings = onOpenSettings,
                        trailing = {
                            TextButton(onClick = onOpenAnalytics) {
                                Text("Analytics", style = FinLabelSmall, color = colors.brandPrimary)
                            }
                            TextButton(onClick = onOpenReports) {
                                Text("Reports", style = FinLabelSmall, color = colors.brandPrimary)
                            }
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
    }

    if (selectedInvestment != null && !isMasterDetail) {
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
private fun WealthTabletContent(
    state: WealthUiState,
    isMasked: Boolean,
    adaptive: com.finsure.mobile.core.adaptive.FinAdaptiveLayout,
    userName: String,
    onOpenSettings: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenReports: () -> Unit,
    onSelectTimeframe: (NetWorthTimeframe) -> Unit,
    onSelectType: (String) -> Unit,
    selectedInvestment: InvestmentHoldingDto?,
    onSelectHolding: (InvestmentHoldingDto) -> Unit,
    onDismissInvestment: () -> Unit,
    onSelectAccount: (HoldingDto) -> Unit,
    onRetry: () -> Unit,
) {
    val colors = FinTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = adaptive.screenPadding, vertical = adaptive.screenPadding.coerceAtMost(24.dp)),
    ) {
        FinScreenHeader(
            title = "Wealth",
            subtitle = "Net worth, investments & accounts",
            userName = userName,
            onOpenSettings = onOpenSettings,
            trailing = {
                TextButton(onClick = onOpenAnalytics) {
                    Text("Analytics", style = FinLabelSmall, color = colors.brandPrimary)
                }
                TextButton(onClick = onOpenReports) {
                    Text("Reports", style = FinLabelSmall, color = colors.brandPrimary)
                }
                TextButton(onClick = onOpenAccounts) {
                    Text("Accounts", style = FinLabelSmall, color = colors.brandPrimary)
                }
            },
        )

        if (state.errorMessage != null) {
            FinErrorState(
                message = state.errorMessage!!,
                onRetry = onRetry,
            )
        }

        if (state.isInitialLoading) {
            FinSectionSkeleton(height = 150.dp)
            FinSectionSkeleton(height = 150.dp)
        } else if (state.portfolio != null) {
            val byType = state.portfolio.byType.orEmpty()
            Row(
                horizontalArrangement = Arrangement.spacedBy(adaptive.cardGap),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1.2f),
                ) {
                    NetWorthHero(
                        state = state,
                        isMasked = isMasked,
                        onSelectTimeframe = onSelectTimeframe,
                    )
                    if (byType.isNotEmpty()) {
                        AllocationCard(
                            byType = byType,
                            selectedType = state.selectedType,
                            isMasked = isMasked,
                            onSelectType = onSelectType,
                        )
                    }
                    PortfolioCard(
                        invested = state.portfolio.totalInvested,
                        current = state.portfolio.totalCurrent,
                        pnl = state.portfolio.totalPnl,
                        pnlPct = state.portfolio.totalPnlPct,
                        isMasked = isMasked,
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (selectedInvestment != null) {
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            InvestmentHoldingContent(
                                holding = selectedInvestment,
                                isMasked = isMasked,
                                onDismiss = onDismissInvestment,
                            )
                        }
                    } else {
                        HoldingsCard(
                            byType = byType,
                            holdings = state.filteredHoldings,
                            selectedType = state.selectedType,
                            isMasked = isMasked,
                            onSelectType = onSelectType,
                            onSelectHolding = onSelectHolding,
                        )
                        if (state.accounts.isNotEmpty()) {
                            AccountsCard(
                                accounts = state.accounts,
                                isMasked = isMasked,
                                onSelectAccount = onSelectAccount,
                                onManage = onOpenAccounts,
                            )
                        } else {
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
}

@Composable
private fun NetWorthHero(
    state: WealthUiState,
    isMasked: Boolean,
    onSelectTimeframe: (NetWorthTimeframe) -> Unit,
) {
    val colors = FinTheme.colors
    val displayed = state.latestNetWorth
    val deltaPositive = (state.periodDeltaAmount ?: 0.0) >= 0.0
    val points = state.filteredHistory

    // The ledger split: what is deployed in markets vs what it has gained on paper.
    val invested = state.portfolio?.totalInvested ?: 0.0
    val unrealized = (state.portfolio?.totalPnl ?: 0.0).takeIf { invested > 0.0 }
    val bestDay = points.maxOfOrNull { it.netWorthOwn ?: it.netWorth }
    val worstDay = points.minOfOrNull { it.netWorthOwn ?: it.netWorth }

    GradientHeroCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "NET WORTH",
                    style = FinLabelSmall,
                    color = colors.heroInk.copy(alpha = 0.72f),
                )
                if (state.periodDeltaPercent != null) {
                    Text(
                        text = CurrencyFormatter.formatPercent(state.periodDeltaPercent!!),
                        style = FinLabelSmall,
                        color = if (deltaPositive) colors.gain else colors.loss,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.heroInk.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .privacyMaskText(
                                isMasked,
                                spokenWhenMasked = "Percentage hidden",
                                blurRadius = 6.dp,
                            ),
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
                    color = colors.heroInk.copy(alpha = 0.72f),
                    modifier = Modifier.privacyMaskText(
                        isMasked,
                        spokenWhenMasked = "Balance hidden",
                        blurRadius = 7.dp,
                    ),
                )
            }

            Spacer(modifier = Modifier.height(FinSpacing.lg))

            // Ledger split instead of a sparkline: Home owns the trend line, Wealth owns the books.
            if (unrealized != null) {
                val total = invested + unrealized.coerceAtLeast(0.0)
                val investedShare = if (total > 0) (invested / total).toFloat() else 1f
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(investedShare.coerceAtLeast(0.05f))
                            .fillMaxHeight()
                            .background(colors.heroInk.copy(alpha = 0.55f)),
                    )
                    Box(
                        modifier = Modifier
                            .weight((1f - investedShare).coerceAtLeast(0.05f))
                            .fillMaxHeight()
                            .background(if (unrealized >= 0) colors.gain else colors.loss),
                    )
                }
                Spacer(modifier = Modifier.height(FinSpacing.sm))
                Row(modifier = Modifier.fillMaxWidth()) {
                    LedgerKey(
                        label = "Invested",
                        value = invested,
                        dot = colors.heroInk.copy(alpha = 0.55f),
                        isMasked = isMasked,
                        modifier = Modifier.weight(1f),
                    )
                    LedgerKey(
                        label = "Unrealized",
                        value = unrealized,
                        dot = if (unrealized >= 0) colors.gain else colors.loss,
                        isMasked = isMasked,
                        showPlus = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(FinSpacing.md))

            // A facts strip: these are dates and counts, not a tappable timeframe.
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.heroInk.copy(alpha = 0.06f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                MiniFact("DOM", "${points.size}")
                MiniFact(
                    label = "DOWN",
                    value = if (bestDay != null && worstDay != null && bestDay > 0) {
                        "${((worstDay / bestDay - 1.0) * 100).toInt()}%"
                    } else "0%",
                    isMasked = isMasked,
                )
                MiniFact("MONTHS", "${state.history.map { it.date.take(7) }.distinct().size}")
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
                                // Invert against the heroInk pill so contrast stays crisp in both light and dark modes.
                                if (colors.isDark) Color(0xFF16110D) else colors.surfaceSecondary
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
private fun LedgerKey(
    label: String,
    value: Double,
    dot: Color,
    isMasked: Boolean,
    modifier: Modifier = Modifier,
    showPlus: Boolean = false,
) {
    val colors = FinTheme.colors
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dot),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = FinBodyMedium, color = colors.heroInk.copy(alpha = 0.65f))
        }
        FinAmountText(
            amount = value,
            isMasked = isMasked,
            style = FinBodyLarge,
            color = colors.heroInk,
            showPlusSign = showPlus,
        )
    }
}

@Composable
private fun MiniFact(label: String, value: String, isMasked: Boolean = false) {
    val colors = FinTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = FinLabelSmall, color = colors.heroInk.copy(alpha = 0.55f))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            value,
            style = FinLabelSmall,
            color = colors.heroInk,
            modifier = Modifier.privacyMaskText(isMasked, spokenWhenMasked = "Percentage hidden"),
        )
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
                            modifier = Modifier.privacyMaskText(
                                isMasked,
                                spokenWhenMasked = "Percentage hidden",
                                blurRadius = 6.dp,
                            ),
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
                modifier = Modifier.privacyMaskText(
                    isMasked && invested > 0.0,
                    spokenWhenMasked = "Balance hidden",
                    blurRadius = 7.dp,
                ),
            )
            Spacer(modifier = Modifier.weight(1f))
            if (invested > 0.0) {
                Text(
                    text = CurrencyFormatter.formatPercent(pnlPct),
                    style = FinLabelSmall,
                    color = if (pnl >= 0.0) colors.gain else colors.loss,
                    modifier = Modifier.privacyMaskText(
                        isMasked,
                        spokenWhenMasked = "Percentage hidden",
                        blurRadius = 6.dp,
                    ),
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
                                modifier = Modifier.privacyMaskText(
                                    isMasked,
                                    spokenWhenMasked = "Percentage hidden",
                                    blurRadius = 6.dp,
                                ),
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
