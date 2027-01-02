package com.finsure.mobile.feature.spend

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.adaptive.FinAdaptiveLayout
import com.finsure.mobile.core.adaptive.LocalFinAdaptive
import com.finsure.mobile.core.designsystem.BentoCard
import com.finsure.mobile.core.designsystem.CategoryColors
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
import com.finsure.mobile.core.designsystem.TactilePullToRefreshBox
import com.finsure.mobile.core.designsystem.privacyMaskText
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.report.ReportHtml
import com.finsure.mobile.core.report.ReportPrinter
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.core.util.RefreshOnResume
import com.finsure.mobile.data.model.CashflowItemDto
import com.finsure.mobile.data.model.CategorySpendDto
import com.finsure.mobile.data.model.SpendSummaryDto
import com.finsure.mobile.data.model.SpendingVsNormalDto
import com.finsure.mobile.data.model.TransactionDto
import com.finsure.mobile.feature.dashboard.ProportionalSplitBar
import com.finsure.mobile.feature.transactions.TransactionRow
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.finsure.mobile.core.adaptive.AdaptiveSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpendScreen(
    userName: String,
    onOpenSettings: () -> Unit,
    onOpenReports: () -> Unit = {},
    viewModel: SpendViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isMasked by viewModel.isPrivacyMasked.collectAsStateWithLifecycle()
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    val adaptive = LocalFinAdaptive.current
    val context = LocalContext.current
    val summary = state.summary

    RefreshOnResume { viewModel.refresh() }

    TactilePullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier.background(colors.bgCanvas),
    ) {
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
            if (adaptive.useTabletShell) {
                SpendTabletContent(
                    state = state,
                    isMasked = isMasked,
                    adaptive = adaptive,
                    userName = userName,
                    onOpenSettings = onOpenSettings,
                    onOpenReports = onOpenReports,
                    onPrevious = viewModel::previousMonth,
                    onNext = viewModel::nextMonth,
                    onRetry = { viewModel.refresh() },
                    onToggleIncome = { income ->
                        haptics.selection()
                        viewModel.setIncomeView(income)
                    },
                    onOpenCategory = { viewModel.openDrilldown(DrilldownTarget.Category(it)) },
                    onOpenReview = { viewModel.openDrilldown(DrilldownTarget.Review) },
                )
            } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = adaptive.screenPadding,
                    end = adaptive.screenPadding,
                    top = FinSpacing.md,
                    bottom = adaptive.bottomContentPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(FinSpacing.lg),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = adaptive.contentMaxWidth),
            ) {
                item {
                    FinScreenHeader(
                        title = "Spend Analysis",
                        subtitle = "Where your money went",
                        userName = userName,
                        onOpenSettings = onOpenSettings,
                        trailing = {
                            TextButton(onClick = onOpenReports) {
                                Text("Reports", style = FinLabelSmall, color = colors.brandPrimary)
                            }
                            IconButton(onClick = {
                                val html = ReportHtml.build(
                                    month = state.month,
                                    summary = state.summary,
                                    vsNormal = state.vsNormal,
                                    biggestExpenses = state.biggestExpenses,
                                    masked = isMasked,
                                )
                                ReportPrinter.print(context, html)
                            }) {
                                Icon(Icons.Rounded.Print, contentDescription = "Print report", tint = colors.textPrimary)
                            }
                        },
                    )
                }

                item {
                    MonthSwitcher(
                        month = state.month,
                        canGoNext = state.canGoNext,
                        onPrevious = viewModel::previousMonth,
                        onNext = viewModel::nextMonth,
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

                when {
                    state.isInitialLoading && summary == null -> {
                        items(3) { FinSectionSkeleton(height = 110.dp) }
                    }
                    summary != null -> {
                        item {
                            SummaryTiles(summary = summary, isMasked = isMasked)
                        }

                        if (summary.reviewCount > 0) {
                            item {
                                ReviewBanner(
                                    count = summary.reviewCount,
                                    onClick = { viewModel.openDrilldown(DrilldownTarget.Review) },
                                )
                            }
                        }

                        item {
                            ByCategoryCard(
                                categories = state.visibleCategories,
                                isIncomeView = state.isIncomeView,
                                isMasked = isMasked,
                                onToggleIncome = { income ->
                                    haptics.selection()
                                    viewModel.setIncomeView(income)
                                },
                                onClickCategory = { category ->
                                    haptics.softImpact()
                                    viewModel.openDrilldown(DrilldownTarget.Category(category))
                                },
                            )
                        }

                        state.vsNormal?.let { vs ->
                            item { SpendingVsNormalCard(vsNormal = vs, isMasked = isMasked) }
                        }

                        if (state.biggestExpenses.isNotEmpty()) {
                            item { BiggestExpensesCard(items = state.biggestExpenses, isMasked = isMasked) }
                        }

                        item {
                            DailyBurnCard(summary = summary)
                        }

                        val cashflow = state.cashflow
                        if (cashflow != null && cashflow.items.isNotEmpty()) {
                            item {
                                CashflowCard(cashflow = cashflow, isMasked = isMasked)
                            }
                        }
                    }
                    else -> {
                        if (state.errorMessage == null) {
                            item {
                                FinEmptyState(
                                    icon = Icons.Rounded.Inbox,
                                    title = "No spend data",
                                    body = "Pick another month or pull to refresh.",
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }

    val drilldown = state.drilldown
    if (drilldown != null) {
        SpendDrilldownSheet(
            state = drilldown,
            isMasked = isMasked,
            onDismiss = viewModel::closeDrilldown,
            onLoadMore = viewModel::loadMoreDrilldown,
            onRetry = viewModel::retryDrilldown,
        )
    }
}

@Composable
private fun SpendTabletContent(
    state: SpendUiState,
    isMasked: Boolean,
    adaptive: FinAdaptiveLayout,
    userName: String,
    onOpenSettings: () -> Unit,
    onOpenReports: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRetry: () -> Unit,
    onToggleIncome: (Boolean) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenReview: () -> Unit,
) {
    val summary = state.summary
    val context = LocalContext.current
    val colors = FinTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(adaptive.cardGap),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = adaptive.screenPadding, vertical = adaptive.screenPadding.coerceAtMost(24.dp)),
    ) {
        FinScreenHeader(
            title = "Spend Analysis",
            subtitle = "Where your money went",
            userName = userName,
            onOpenSettings = onOpenSettings,
            trailing = {
                TextButton(onClick = onOpenReports) {
                    Text("Reports", style = FinLabelSmall, color = colors.brandPrimary)
                }
                IconButton(onClick = {
                    val html = ReportHtml.build(
                        month = state.month,
                        summary = state.summary,
                        vsNormal = state.vsNormal,
                        biggestExpenses = state.biggestExpenses,
                        masked = isMasked,
                    )
                    ReportPrinter.print(context, html)
                }) {
                    Icon(Icons.Rounded.Print, contentDescription = "Print report", tint = colors.textPrimary)
                }
            },
        )
        MonthSwitcher(
            month = state.month,
            canGoNext = state.canGoNext,
            onPrevious = onPrevious,
            onNext = onNext,
        )
        if (state.errorMessage != null) {
            FinErrorState(message = state.errorMessage!!, onRetry = onRetry)
        }
        when {
            state.isInitialLoading && summary == null -> {
                FinSectionSkeleton(height = 130.dp)
                FinSectionSkeleton(height = 130.dp)
            }
            summary != null -> {
                if (adaptive.isExpandedPlus) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(adaptive.cardGap),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(adaptive.cardGap),
                            modifier = Modifier.weight(1.1f),
                        ) {
                            SummaryTiles(summary = summary, isMasked = isMasked)
                            ByCategoryCard(
                                categories = state.visibleCategories,
                                isIncomeView = state.isIncomeView,
                                isMasked = isMasked,
                                onToggleIncome = onToggleIncome,
                                onClickCategory = onOpenCategory,
                            )
                            state.vsNormal?.let { vs ->
                                SpendingVsNormalCard(vsNormal = vs, isMasked = isMasked)
                            }
                            if (state.biggestExpenses.isNotEmpty()) {
                                BiggestExpensesCard(items = state.biggestExpenses, isMasked = isMasked)
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(adaptive.cardGap),
                            modifier = Modifier.weight(1f),
                        ) {
                            if (summary.reviewCount > 0) {
                                ReviewBanner(count = summary.reviewCount, onClick = onOpenReview)
                            }
                            DailyBurnCard(summary = summary)
                            val cashflow = state.cashflow
                            if (cashflow != null && cashflow.items.isNotEmpty()) {
                                CashflowCard(cashflow = cashflow, isMasked = isMasked)
                            }
                        }
                    }
                } else {
                    SummaryTiles(summary = summary, isMasked = isMasked)
                    if (summary.reviewCount > 0) {
                        ReviewBanner(count = summary.reviewCount, onClick = onOpenReview)
                    }
                    ByCategoryCard(
                        categories = state.visibleCategories,
                        isIncomeView = state.isIncomeView,
                        isMasked = isMasked,
                        onToggleIncome = onToggleIncome,
                        onClickCategory = onOpenCategory,
                    )
                    state.vsNormal?.let { vs ->
                        SpendingVsNormalCard(vsNormal = vs, isMasked = isMasked)
                    }
                    if (state.biggestExpenses.isNotEmpty()) {
                        BiggestExpensesCard(items = state.biggestExpenses, isMasked = isMasked)
                    }
                    DailyBurnCard(summary = summary)
                    val cashflow = state.cashflow
                    if (cashflow != null && cashflow.items.isNotEmpty()) {
                        CashflowCard(cashflow = cashflow, isMasked = isMasked)
                    }
                }
            }
            else -> {
                if (state.errorMessage == null) {
                    FinEmptyState(
                        icon = Icons.Rounded.Inbox,
                        title = "No spend data",
                        body = "Pick another month or pull to refresh.",
                    )
                }
            }
        }
    }
}

@Composable
private fun ByCategoryCard(
    categories: List<CategorySpendDto>,
    isIncomeView: Boolean,
    isMasked: Boolean,
    onToggleIncome: (Boolean) -> Unit,
    onClickCategory: (String) -> Unit,
) {
    val colors = FinTheme.colors
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("BY CATEGORY", style = FinLabelSmall, color = colors.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FinPillChip(
                    label = "Expenses",
                    selected = !isIncomeView,
                    onClick = { onToggleIncome(false) },
                )
                FinPillChip(
                    label = "Income",
                    selected = isIncomeView,
                    onClick = { onToggleIncome(true) },
                )
            }
        }
        Spacer(modifier = Modifier.height(FinSpacing.md))
        if (categories.isEmpty()) {
            Text(
                text = if (isIncomeView) "No income categories this month." else "No spending recorded this month.",
                style = FinBodyMedium,
                color = colors.textSecondary,
            )
        } else {
            categories.forEachIndexed { index, category ->
                CategorySpendRow(
                    category = category,
                    isIncome = isIncomeView,
                    isMasked = isMasked,
                    onClick = { onClickCategory(category.category) },
                )
                if (index < categories.lastIndex) {
                    HorizontalDivider(
                        color = colors.borderSubtle,
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyBurnCard(summary: SpendSummaryDto) {
    val colors = FinTheme.colors
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Text("DAILY BURN", style = FinLabelSmall, color = colors.textSecondary)
        Spacer(modifier = Modifier.height(FinSpacing.md))
        DailyBurnChart(current = summary.dailySpend, previous = summary.prevDailySpend)
    }
}

@Composable
private fun MonthSwitcher(
    month: YearMonth,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = FinTheme.colors
    val label = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
    Surface(
        color = colors.surfacePrimary,
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            IconButton(onClick = onPrevious) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = colors.textPrimary)
            }
            Text(label, style = FinBodyLarge, color = colors.textPrimary)
            IconButton(onClick = onNext, enabled = canGoNext) {
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = "Next month",
                    tint = if (canGoNext) colors.textPrimary else colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun SummaryTiles(summary: SpendSummaryDto, isMasked: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(FinSpacing.md)) {
        Row(horizontalArrangement = Arrangement.spacedBy(FinSpacing.md), modifier = Modifier.fillMaxWidth()) {
            KpiTile(
                label = "SPEND",
                value = summary.totalSpend,
                isMasked = isMasked,
                accent = FinTheme.colors.textPrimary,
                secondary = if (summary.prevTotalSpend > 0.0) {
                    CurrencyFormatter.formatPercent(summary.spendDeltaPct) + " vs last month"
                } else null,
                secondarySensitive = true,
                secondaryColor = if (summary.spendDeltaPct > 0) FinTheme.colors.loss else FinTheme.colors.gain,
                modifier = Modifier.weight(1f),
            )
            KpiTile(
                label = "INCOME",
                value = summary.totalIncome,
                isMasked = isMasked,
                accent = FinTheme.colors.gain,
                // No income last month means the delta is undefined, not a −100% collapse.
                secondary = if (summary.prevTotalIncome > 0.0) {
                    CurrencyFormatter.formatPercent(summary.incomeDeltaPct) + " vs last month"
                } else null,
                secondarySensitive = true,
                secondaryColor = if (summary.incomeDeltaPct >= 0) FinTheme.colors.gain else FinTheme.colors.loss,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FinSpacing.md), modifier = Modifier.fillMaxWidth()) {
            KpiTile(
                label = "NET SAVED",
                value = summary.netSaved,
                isMasked = isMasked,
                // A negative month is a loss regardless of the sign-flip color convention.
                accent = if (summary.netSaved >= 0) FinTheme.colors.textPrimary else FinTheme.colors.loss,
                secondary = if (summary.totalIncome > 0.0) {
                    "Savings rate ${CurrencyFormatter.formatPercent(summary.savingsRatePct, showPlusSign = false)}"
                } else {
                    "No income this month"
                },
                // "No income this month" is not sensitive; the savings-rate percentage is.
                secondarySensitive = summary.totalIncome > 0.0,
                secondaryColor = FinTheme.colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            KpiTile(
                label = "TO REVIEW",
                value = summary.reviewCount.toDouble(),
                isMasked = false,
                accent = if (summary.reviewCount > 0) FinTheme.colors.warning else FinTheme.colors.textPrimary,
                secondary = "${summary.uncategorizedCount} uncategorized",
                secondaryColor = FinTheme.colors.textSecondary,
                formatter = { "${summary.reviewCount}" },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: Double,
    isMasked: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    secondary: String?,
    secondaryColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    secondarySensitive: Boolean = false,
    formatter: ((Double) -> String)? = null,
) {
    val colors = FinTheme.colors
    BentoCard(cornerRadius = 20.dp, modifier = modifier) {
        Text(label, style = FinLabelSmall, color = colors.textSecondary)
        Spacer(modifier = Modifier.height(6.dp))
        if (formatter != null) {
            Text(formatter(value), style = com.finsure.mobile.core.designsystem.FinTitleMedium, color = accent)
        } else {
            FinAmountText(amount = value, isMasked = isMasked, style = com.finsure.mobile.core.designsystem.FinTitleMedium, color = accent)
        }
        if (secondary != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                secondary,
                style = FinBodyMedium,
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (secondarySensitive) {
                    Modifier.privacyMaskText(isMasked, spokenWhenMasked = "Percentage hidden")
                } else {
                    Modifier
                },
            )
        }
    }
}

@Composable
private fun ReviewBanner(count: Int, onClick: () -> Unit) {
    val colors = FinTheme.colors
    Surface(
        color = colors.warning.copy(alpha = 0.14f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(FinSpacing.lg)) {
            Icon(Icons.Rounded.Flag, contentDescription = null, tint = colors.warning, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(FinSpacing.sm))
            Text(
                text = "$count transactions need a category",
                style = FinBodyMedium,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Text("Review", style = FinLabelSmall, color = colors.warning)
        }
    }
}

@Composable
private fun CategorySpendRow(
    category: CategorySpendDto,
    isIncome: Boolean,
    isMasked: Boolean,
    onClick: () -> Unit,
) {
    val colors = FinTheme.colors
    val color = CategoryColors.colorFor(category.category)
    val fraction = (category.pct / 100.0).toFloat().coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(modifier = Modifier.width(FinSpacing.sm))
            Text(
                text = category.category,
                style = FinBodyLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            FinAmountText(
                amount = category.total,
                isMasked = isMasked,
                style = FinBodyLarge,
                color = if (isIncome) colors.gain else colors.textPrimary,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.chartMutedBar),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction)
                        .clip(RoundedCornerShape(999.dp))
                        .background(color),
                )
            }
            Spacer(modifier = Modifier.width(FinSpacing.sm))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${category.txnCount} txns · ",
                    style = FinLabelSmall,
                    color = colors.textMuted,
                )
                Text(
                    text = "${category.pct.toInt()}%",
                    style = FinLabelSmall,
                    color = colors.textMuted,
                    modifier = Modifier.privacyMaskText(isMasked, spokenWhenMasked = "Percentage hidden"),
                )
            }
        }
    }
}

@Composable
private fun CashflowCard(cashflow: com.finsure.mobile.data.model.CashflowSummaryDto, isMasked: Boolean) {
    val colors = FinTheme.colors
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Text("MONEY ALLOCATION", style = FinLabelSmall, color = colors.textSecondary)
        Spacer(modifier = Modifier.height(FinSpacing.md))
        val segments = cashflow.items.map { item -> cashflowColor(item) to item.total }
        ProportionalSplitBar(segments = segments, minSegmentShare = 0.05f)
        Spacer(modifier = Modifier.height(FinSpacing.md))
        cashflow.items.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(cashflowColor(item)),
                )
                Spacer(modifier = Modifier.width(FinSpacing.sm))
                Text(
                    text = item.label,
                    style = FinBodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    // One decimal so a real but small share never rounds down to a bare "0%".
                    text = String.format(Locale.US, "%.1f%%", item.pct),
                    style = FinLabelSmall,
                    color = colors.textMuted,
                    modifier = Modifier
                        .padding(end = FinSpacing.sm)
                        .privacyMaskText(isMasked, spokenWhenMasked = "Percentage hidden"),
                )
                FinAmountText(
                    amount = item.total,
                    isMasked = isMasked,
                    style = FinBodyMedium,
                    color = colors.textPrimary,
                )
            }
        }
        if (cashflow.note != null) {
            Spacer(modifier = Modifier.height(FinSpacing.sm))
            Text(cashflow.note, style = FinBodyMedium, color = colors.textMuted)
        }
    }
}

@Composable
private fun cashflowColor(item: CashflowItemDto): androidx.compose.ui.graphics.Color {
    val colors = FinTheme.colors
    return when (item.type) {
        "expense" -> colors.brandPrimary
        "investment" -> colors.assetRetirement
        "transfer" -> colors.assetFixedDeposit
        "cc_payment" -> colors.warning
        else -> colors.textMuted
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpendDrilldownSheet(
    state: DrilldownState,
    isMasked: Boolean,
    onDismiss: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    val colors = FinTheme.colors
    val listState = rememberLazyListState()

    LaunchedEffect(listState, state.items.size, state.hasMore) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastVisible ->
                if (state.hasMore && lastVisible >= listState.layoutInfo.totalItemsCount - 3) {
                    onLoadMore()
                }
            }
    }

    AdaptiveSheet(
        onDismissRequest = onDismiss,
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = FinSpacing.xl,
                end = FinSpacing.xl,
                top = FinSpacing.xs,
                bottom = FinSpacing.xxl,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.target.title, style = FinBodyLarge, color = colors.textPrimary)
                        Text(
                            text = "${state.total} transactions",
                            style = FinBodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Close", style = FinLabelSmall, color = colors.textSecondary)
                    }
                }
            }

            if (state.errorMessage != null) {
                item {
                    FinErrorState(message = state.errorMessage, onRetry = onRetry)
                }
            }

            if (state.isLoading) {
                items(4) { FinSectionSkeleton(height = 56.dp) }
            } else if (state.items.isEmpty() && state.errorMessage == null) {
                item {
                    FinEmptyState(
                        icon = Icons.Rounded.Inbox,
                        title = "Nothing here",
                        body = "No transactions matched this selection.",
                    )
                }
            } else {
                items(state.items, key = { it.id }) { txn ->
                    Column {
                        TransactionRow(transaction = txn, isMasked = isMasked, showDate = true)
                        HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                    }
                }
            }

            if (state.isLoadingMore) {
                item {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = FinSpacing.md),
                    ) {
                        CircularProgressIndicator(
                            color = colors.brandPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

internal fun vsNormalDeltaLabel(deltaPct: Double?, masked: Boolean): String {
    if (masked) return "\u2022\u2022\u2022\u2022"
    if (deltaPct == null) return "\u2014"
    val sign = if (deltaPct > 0) "+" else ""
    return sign + String.format(Locale.US, "%.0f", deltaPct) + "%"
}

@Composable
private fun SpendingVsNormalCard(vsNormal: SpendingVsNormalDto, isMasked: Boolean) {
    val colors = FinTheme.colors
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("VS NORMAL", style = FinLabelSmall, color = colors.textSecondary)
            Text("${vsNormal.window}-mo average", style = FinLabelSmall, color = colors.textMuted)
        }
        Spacer(modifier = Modifier.height(FinSpacing.md))
        Row(
            horizontalArrangement = Arrangement.spacedBy(FinSpacing.md),
            modifier = Modifier.fillMaxWidth(),
        ) {
            NormalFact("CURRENT", vsNormal.currentTotal, colors.textPrimary, isMasked, Modifier.weight(1f))
            NormalFact("PRIOR", vsNormal.priorTotal, colors.textPrimary, isMasked, Modifier.weight(1f))
            NormalFact("NORMAL", vsNormal.normalTotal, colors.textSecondary, isMasked, Modifier.weight(1f))
        }
        if (vsNormal.categories.isEmpty()) {
            Spacer(modifier = Modifier.height(FinSpacing.md))
            Text(
                "No spending categories this month.",
                style = FinBodyMedium,
                color = colors.textSecondary,
            )
        } else {
            Spacer(modifier = Modifier.height(FinSpacing.md))
            val shown = vsNormal.categories.take(6)
            shown.forEachIndexed { index, cat ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = cat.category,
                        style = FinBodyMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    FinAmountText(
                        amount = cat.current,
                        isMasked = isMasked,
                        style = FinBodyMedium,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val deltaColor = when {
                        isMasked -> colors.textMuted
                        cat.direction == "up" -> colors.loss
                        cat.direction == "down" -> colors.gain
                        else -> colors.textSecondary
                    }
                    Text(
                        text = vsNormalDeltaLabel(cat.deltaVsNormalPct, isMasked),
                        style = FinLabelSmall,
                        color = deltaColor,
                    )
                }
                if (index < shown.lastIndex) {
                    HorizontalDivider(
                        color = colors.borderSubtle,
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
        }
        vsNormal.coverageNote?.let {
            Spacer(modifier = Modifier.height(FinSpacing.sm))
            Text(it, style = FinLabelSmall, color = colors.textMuted)
        }
    }
}

@Composable
private fun NormalFact(
    label: String,
    value: Double,
    color: androidx.compose.ui.graphics.Color,
    isMasked: Boolean,
    modifier: Modifier,
) {
    val colors = FinTheme.colors
    Column(modifier = modifier) {
        Text(label, style = FinLabelSmall, color = colors.textSecondary)
        Spacer(modifier = Modifier.height(2.dp))
        FinAmountText(amount = value, isMasked = isMasked, style = FinBodyLarge, color = color)
    }
}

@Composable
private fun BiggestExpensesCard(items: List<TransactionDto>, isMasked: Boolean) {
    val colors = FinTheme.colors
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Text("BIGGEST EXPENSES", style = FinLabelSmall, color = colors.textSecondary)
        Spacer(modifier = Modifier.height(FinSpacing.md))
        val shown = items.take(10)
        shown.forEachIndexed { index, txn ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = txn.displayName,
                        style = FinBodyMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${CurrencyFormatter.formatShortDate(txn.txnDate)} \u00b7 ${txn.effectiveCategory ?: "Uncategorized"}",
                        style = FinLabelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FinAmountText(
                    amount = txn.amount,
                    isMasked = isMasked,
                    style = FinBodyMedium,
                    color = colors.textPrimary,
                )
            }
            if (index < shown.lastIndex) {
                HorizontalDivider(
                    color = colors.borderSubtle,
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
    }
}
