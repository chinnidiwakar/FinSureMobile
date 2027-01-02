package com.finsure.mobile.feature.reports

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.adaptive.LocalFinAdaptive
import com.finsure.mobile.core.designsystem.BentoCard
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
import com.finsure.mobile.core.designsystem.maskInsightCopy
import com.finsure.mobile.core.designsystem.privacyMaskText
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.report.ReportHtml
import com.finsure.mobile.core.report.ReportPrinter
import com.finsure.mobile.core.report.SankeyFlowModel
import com.finsure.mobile.core.report.SankeyNodeModel
import com.finsure.mobile.core.report.buildSankeyModel
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.core.util.RefreshOnResume
import com.finsure.mobile.data.model.MonteCarloResponseDto
import com.finsure.mobile.data.model.SpendSummaryDto
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun ReportsScreen(
    userName: String,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    viewModel: ReportsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isMasked by viewModel.isPrivacyMasked.collectAsStateWithLifecycle()
    val colors = FinTheme.colors
    val adaptive = LocalFinAdaptive.current
    val context = LocalContext.current
    val haptics = LocalHapticEngine.current

    var formText by remember { mutableStateOf(state.form.toText()) }
    LaunchedEffect(state.plan) {
        formText = state.form.toText()
    }
    LaunchedEffect(state.netWorthRequestId) {
        state.netWorthValue?.let { value ->
            formText = formText.copy(currentCorpus = value.coerceAtLeast(0.0).roundToLong().toString())
        }
    }

    RefreshOnResume { viewModel.refresh() }

    val refreshing = if (state.section == ReportsSection.CASH_FLOW) {
        state.isSummaryRefreshing
    } else {
        state.isSimulating || state.isPlanLoading
    }

    TactilePullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier.background(colors.bgCanvas),
    ) {
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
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
                        title = "Reports",
                        subtitle = "Cash flow & Monte Carlo",
                        userName = userName,
                        onOpenSettings = onOpenSettings,
                        onBack = onBack,
                        trailing = {
                            IconButton(onClick = {
                                val html = ReportHtml.buildReports(
                                    month = state.month,
                                    summary = state.summary,
                                    monteCarlo = state.result,
                                    masked = isMasked,
                                )
                                ReportPrinter.print(context, html)
                            }) {
                                Icon(
                                    Icons.Rounded.Print,
                                    contentDescription = "Print report",
                                    tint = colors.textPrimary,
                                )
                            }
                        },
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FinPillChip(
                            label = "Cash Flow",
                            selected = state.section == ReportsSection.CASH_FLOW,
                            onClick = {
                                haptics.selection()
                                viewModel.selectSection(ReportsSection.CASH_FLOW)
                            },
                        )
                        FinPillChip(
                            label = "Monte Carlo",
                            selected = state.section == ReportsSection.MONTE_CARLO,
                            onClick = {
                                haptics.selection()
                                viewModel.selectSection(ReportsSection.MONTE_CARLO)
                            },
                        )
                    }
                }

                item {
                    if (state.section == ReportsSection.CASH_FLOW) {
                        CashFlowReportContent(
                            state = state,
                            isMasked = isMasked,
                            onPrevious = viewModel::previousMonth,
                            onNext = viewModel::nextMonth,
                            onRetry = { viewModel.refreshSummary(initial = state.summary == null) },
                        )
                    } else {
                        MonteCarloReportContent(
                            state = state,
                            isMasked = isMasked,
                            formText = formText,
                            onFormChange = { formText = it },
                            onRun = { viewModel.runSimulation(formText.toForm()) },
                            onSave = { viewModel.saveAssumptions(formText.toForm()) },
                            onUseNetWorth = viewModel::useCurrentNetWorth,
                            onRetryPlan = viewModel::loadPlanAndRun,
                            onRetrySimulation = { viewModel.runSimulation(formText.toForm()) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CashFlowReportContent(
    state: ReportsUiState,
    isMasked: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRetry: () -> Unit,
) {
    val colors = FinTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(FinSpacing.lg)) {
        ReportMonthSwitcher(
            month = state.month,
            canGoNext = state.canGoNext,
            onPrevious = onPrevious,
            onNext = onNext,
        )
        state.summaryError?.let {
            FinErrorState(message = it, onRetry = onRetry)
        }
        when {
            state.isSummaryLoading && state.summary == null -> {
                FinSectionSkeleton(height = 110.dp)
                FinSectionSkeleton(height = 190.dp)
            }
            state.summary != null -> {
                val summary = state.summary
                val monthLabel = state.month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
                val model = remember(
                    summary.incomeCategories,
                    summary.categories,
                    summary.totalIncome,
                    summary.totalSpend,
                ) {
                    buildSankeyModel(
                        incomeCategories = summary.incomeCategories,
                        expenseCategories = summary.categories,
                        totalIncome = summary.totalIncome,
                        totalSpend = summary.totalSpend,
                    )
                }
                SpendKpiGrid(summary = summary, isMasked = isMasked)
                SankeyCard(model = model, monthLabel = monthLabel, isMasked = isMasked)
            }
            else -> {
                if (state.summaryError == null) {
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
private fun ReportMonthSwitcher(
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
private fun SpendKpiGrid(summary: SpendSummaryDto, isMasked: Boolean) {
    val colors = FinTheme.colors
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(FinSpacing.md), modifier = Modifier.fillMaxWidth()) {
            AmountFact(
                label = "INCOME",
                amount = summary.totalIncome,
                isMasked = isMasked,
                color = colors.gain,
                modifier = Modifier.weight(1f),
            )
            AmountFact(
                label = "SPEND",
                amount = summary.totalSpend,
                isMasked = isMasked,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(FinSpacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(FinSpacing.md), modifier = Modifier.fillMaxWidth()) {
            AmountFact(
                label = "NET SAVED",
                amount = summary.netSaved,
                isMasked = isMasked,
                color = if (summary.netSaved >= 0.0) colors.textPrimary else colors.loss,
                showPlusSign = true,
                modifier = Modifier.weight(1f),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("SAVINGS RATE", style = FinLabelSmall, color = colors.textSecondary)
                Spacer(Modifier.height(2.dp))
                MaskedPercent(
                    value = summary.savingsRatePct,
                    isMasked = isMasked,
                    style = FinBodyLarge,
                    color = colors.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun AmountFact(
    label: String,
    amount: Double,
    isMasked: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    showPlusSign: Boolean = false,
) {
    val colors = FinTheme.colors
    Column(modifier = modifier) {
        Text(label, style = FinLabelSmall, color = colors.textSecondary)
        Spacer(Modifier.height(2.dp))
        MaskedAmount(
            amount = amount,
            isMasked = isMasked,
            style = FinBodyLarge,
            color = color,
            showPlusSign = showPlusSign,
        )
    }
}

@Composable
private fun MaskedAmount(
    amount: Double,
    isMasked: Boolean,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    showPlusSign: Boolean = false,
) {
    Text(
        text = if (isMasked) ReportHtml.MASK else CurrencyFormatter.formatInr(amount, showPlusSign = showPlusSign),
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.privacyMaskText(isMasked, spokenWhenMasked = "Value hidden"),
    )
}

@Composable
private fun MaskedPercent(
    value: Double,
    isMasked: Boolean,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = if (isMasked) ReportHtml.MASK else String.format(Locale.US, "%.1f%%", value),
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.privacyMaskText(isMasked, spokenWhenMasked = "Value hidden"),
    )
}

@Composable
private fun SankeyCard(model: SankeyFlowModel, monthLabel: String, isMasked: Boolean) {
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    var selectedKey by remember(model) { mutableStateOf<String?>(null) }

    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("WHERE YOUR MONEY FLOWS", style = FinLabelSmall, color = colors.textSecondary)
            Text(monthLabel, style = FinLabelSmall, color = colors.textMuted)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Income sources through your cash pool into spending and savings",
            style = FinLabelSmall,
            color = colors.textMuted,
        )
        Spacer(Modifier.height(FinSpacing.md))
        SankeyFlowDiagram(
            model = model,
            selectedKey = selectedKey,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(FinSpacing.md))
        SankeyLegendGroup(
            title = "INCOME & FUNDING",
            nodes = model.left,
            model = model,
            isMasked = isMasked,
            selectedKey = selectedKey,
            onSelect = { key ->
                haptics.lightTap()
                selectedKey = if (selectedKey == key) null else key
            },
        )
        if (model.left.isNotEmpty() && model.right.isNotEmpty()) {
            Spacer(Modifier.height(FinSpacing.sm))
        }
        SankeyLegendGroup(
            title = "SPENDING & SAVED",
            nodes = model.right,
            model = model,
            isMasked = isMasked,
            selectedKey = selectedKey,
            onSelect = { key ->
                haptics.lightTap()
                selectedKey = if (selectedKey == key) null else key
            },
        )
    }
}

@Composable
private fun SankeyLegendGroup(
    title: String,
    nodes: List<SankeyNodeModel>,
    model: SankeyFlowModel,
    isMasked: Boolean,
    selectedKey: String?,
    onSelect: (String) -> Unit,
) {
    if (nodes.isEmpty()) return
    val colors = FinTheme.colors
    Text(title, style = FinLabelSmall, color = colors.textSecondary)
    Spacer(Modifier.height(2.dp))
    nodes.forEach { node ->
        val selected = selectedKey == node.key
        val dim = selectedKey != null && !selected
        val dotColor = sankeyNodeColorForTest(node.label, node.kind, colors)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onSelect(node.key) }
                .background(if (selected) colors.surfaceSecondary else Color.Transparent)
                .padding(horizontal = 4.dp, vertical = 6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = if (dim) 0.4f else 1f)),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = node.label,
                style = FinBodyMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            MaskedAmount(node.value, isMasked, FinBodyMedium, colors.textPrimary)
            Spacer(Modifier.width(8.dp))
            MaskedPercent(model.sharePct(node.value), isMasked, FinLabelSmall, colors.textSecondary)
        }
    }
}

@Composable
private fun MonteCarloReportContent(
    state: ReportsUiState,
    isMasked: Boolean,
    formText: MonteCarloFormText,
    onFormChange: (MonteCarloFormText) -> Unit,
    onRun: () -> Unit,
    onSave: () -> Unit,
    onUseNetWorth: () -> Unit,
    onRetryPlan: () -> Unit,
    onRetrySimulation: () -> Unit,
) {
    val colors = FinTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(FinSpacing.lg)) {
        state.planError?.let { FinErrorState(message = it, onRetry = onRetryPlan) }
        state.formError?.let { Text(it, style = FinBodyMedium, color = colors.loss) }
        state.formMessage?.let { Text(it, style = FinBodyMedium, color = colors.gain) }

        if (state.isPlanLoading && state.plan == null) {
            FinSectionSkeleton(height = 260.dp)
            FinSectionSkeleton(height = 150.dp)
        } else if (state.plan != null || state.planLoaded) {
            MonteCarloFormCard(
                state = state,
                formText = formText,
                onFormChange = onFormChange,
                onRun = onRun,
                onSave = onSave,
                onUseNetWorth = onUseNetWorth,
            )
            state.resultError?.let { FinErrorState(message = it, onRetry = onRetrySimulation) }
            when {
                state.isSimulating && state.result == null -> {
                    FinSectionSkeleton(height = 150.dp)
                    FinSectionSkeleton(height = 230.dp)
                }
                state.result != null -> {
                    val result = state.result
                    MonteCarloKpiCard(result = result, isMasked = isMasked)
                    MonteCarloChartCard(result = result, isMasked = isMasked)
                }
            }
        }
    }
}

@Composable
private fun MonteCarloFormCard(
    state: ReportsUiState,
    formText: MonteCarloFormText,
    onFormChange: (MonteCarloFormText) -> Unit,
    onRun: () -> Unit,
    onSave: () -> Unit,
    onUseNetWorth: () -> Unit,
) {
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("MONTE CARLO ASSUMPTIONS", style = FinLabelSmall, color = colors.textSecondary)
            TextButton(onClick = onUseNetWorth, enabled = !state.isFetchingNetWorth) {
                Text(
                    text = if (state.isFetchingNetWorth) "Fetching…" else "Use net worth",
                    style = FinLabelSmall,
                    color = colors.flowTransfer,
                )
            }
        }
        Text(
            text = "Simulate accumulation and retirement drawdown with annual return volatility.",
            style = FinLabelSmall,
            color = colors.textMuted,
        )
        Spacer(Modifier.height(FinSpacing.md))
        AssumptionPair(
            leftLabel = "Current age",
            leftValue = formText.currentAge,
            onLeftChange = { onFormChange(formText.copy(currentAge = it)) },
            rightLabel = "Retire age",
            rightValue = formText.retirementAge,
            onRightChange = { onFormChange(formText.copy(retirementAge = it)) },
        )
        AssumptionPair(
            leftLabel = "Life expectancy",
            leftValue = formText.lifeExpectancy,
            onLeftChange = { onFormChange(formText.copy(lifeExpectancy = it)) },
            rightLabel = "Current corpus (₹)",
            rightValue = formText.currentCorpus,
            onRightChange = { onFormChange(formText.copy(currentCorpus = it)) },
        )
        AssumptionPair(
            leftLabel = "Monthly SIP (₹)",
            leftValue = formText.monthlyContribution,
            onLeftChange = { onFormChange(formText.copy(monthlyContribution = it)) },
            rightLabel = "Monthly expense (₹)",
            rightValue = formText.monthlyExpenseToday,
            onRightChange = { onFormChange(formText.copy(monthlyExpenseToday = it)) },
        )
        AssumptionPair(
            leftLabel = "Return (% p.a.)",
            leftValue = formText.expectedReturnPct,
            onLeftChange = { onFormChange(formText.copy(expectedReturnPct = it)) },
            rightLabel = "Volatility (% p.a.)",
            rightValue = formText.returnVolatilityPct,
            onRightChange = { onFormChange(formText.copy(returnVolatilityPct = it)) },
        )
        AssumptionPair(
            leftLabel = "Inflation (% p.a.)",
            leftValue = formText.inflationPct,
            onLeftChange = { onFormChange(formText.copy(inflationPct = it)) },
            rightLabel = "SWR (%)",
            rightValue = formText.safeWithdrawalPct,
            onRightChange = { onFormChange(formText.copy(safeWithdrawalPct = it)) },
        )
        Spacer(Modifier.height(4.dp))
        Text("SIMULATIONS", style = FinLabelSmall, color = colors.textSecondary)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SIMULATION_OPTIONS.forEach { count ->
                FinPillChip(
                    label = String.format(Locale.US, "%,d", count),
                    selected = formText.simulations == count,
                    onClick = {
                        haptics.selection()
                        onFormChange(formText.copy(simulations = count))
                    },
                )
            }
        }
        Spacer(Modifier.height(FinSpacing.md))
        Button(
            onClick = onRun,
            enabled = !state.isSimulating,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.isSimulating) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Running…")
            } else {
                Text("Run simulation")
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onSave,
            enabled = !state.isSavingPlan,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (state.isSavingPlan) "Saving…" else "Save assumptions")
        }
    }
}

@Composable
private fun AssumptionPair(
    leftLabel: String,
    leftValue: String,
    onLeftChange: (String) -> Unit,
    rightLabel: String,
    rightValue: String,
    onRightChange: (String) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(FinSpacing.sm),
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
    ) {
        AssumptionField(
            label = leftLabel,
            value = leftValue,
            onValueChange = onLeftChange,
            modifier = Modifier.weight(1f),
        )
        AssumptionField(
            label = rightLabel,
            value = rightValue,
            onValueChange = onRightChange,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun AssumptionField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = FinLabelSmall) },
        singleLine = true,
        textStyle = FinBodyMedium,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
private fun MonteCarloKpiCard(result: MonteCarloResponseDto, isMasked: Boolean) {
    val colors = FinTheme.colors
    val band = successBandLabel(result.successProbabilityPct)
    val bandColor = when {
        result.successProbabilityPct >= 85.0 -> colors.gain
        result.successProbabilityPct >= 60.0 -> colors.warning
        else -> colors.loss
    }
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Text("RETIREMENT OUTLOOK", style = FinLabelSmall, color = colors.textSecondary)
        Spacer(Modifier.height(FinSpacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(FinSpacing.md), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("SUCCESS PROBABILITY", style = FinLabelSmall, color = colors.textSecondary)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MaskedPercent(
                        value = result.successProbabilityPct,
                        isMasked = isMasked,
                        style = FinBodyLarge,
                        color = colors.textPrimary,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(band, style = FinLabelSmall, color = bandColor)
                }
                Text(
                    "corpus lasts through age ${result.projection.lastOrNull()?.age ?: result.plan.lifeExpectancy}",
                    style = FinLabelSmall,
                    color = colors.textMuted,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("CHANCE OF FIRE TARGET", style = FinLabelSmall, color = colors.textSecondary)
                Spacer(Modifier.height(2.dp))
                MaskedPercent(
                    value = result.probabilityReachingFireTargetPct,
                    isMasked = isMasked,
                    style = FinBodyLarge,
                    color = colors.textPrimary,
                )
                Text(
                    "target ${maskedValueText(result.fireNumber, isMasked)}",
                    style = FinLabelSmall,
                    color = colors.textMuted,
                )
            }
        }
        Spacer(Modifier.height(FinSpacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(FinSpacing.md), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("MEDIAN AT RETIREMENT", style = FinLabelSmall, color = colors.textSecondary)
                Spacer(Modifier.height(2.dp))
                Text(
                    maskedValueText(result.medianCorpusAtRetirement, isMasked),
                    style = FinBodyLarge,
                    color = colors.textPrimary,
                )
                Text(
                    "at age ${result.plan.retirementAge}",
                    style = FinLabelSmall,
                    color = colors.textMuted,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("10TH–90TH PERCENTILE", style = FinLabelSmall, color = colors.textSecondary)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${maskedValueText(result.p10CorpusAtRetirement, isMasked)} – ${maskedValueText(result.p90CorpusAtRetirement, isMasked)}",
                    style = FinBodyMedium,
                    color = colors.textPrimary,
                )
                Text(
                    "at retirement",
                    style = FinLabelSmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun MonteCarloChartCard(result: MonteCarloResponseDto, isMasked: Boolean) {
    val colors = FinTheme.colors
    val lastAge = result.projection.lastOrNull()?.age ?: result.plan.lifeExpectancy
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("PROJECTED RETIREMENT CORPUS", style = FinLabelSmall, color = colors.textSecondary)
            Text("age ${result.plan.currentAge}–$lastAge", style = FinLabelSmall, color = colors.textMuted)
        }
        Spacer(Modifier.height(2.dp))
        Text(
            "${String.format(Locale.US, "%,d", result.simulations)} seeded simulations · percentile bands",
            style = FinLabelSmall,
            color = colors.textMuted,
        )
        Spacer(Modifier.height(FinSpacing.md))
        MonteCarloFanChart(
            response = result,
            isMasked = isMasked,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(FinSpacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChartLegendSwatch(color = colors.flowTransfer.copy(alpha = 0.28f), label = "P10–P90")
            ChartLegendSwatch(color = colors.flowTransfer.copy(alpha = 0.5f), label = "P25–P75")
            ChartLegendSwatch(color = colors.gain, label = "Median", line = true)
            ChartLegendSwatch(color = colors.textMuted, label = "FIRE target", dashed = true)
        }
        if (result.assumptionsNote.isNotBlank()) {
            Spacer(Modifier.height(FinSpacing.sm))
            Text(
                text = maskInsightCopy(result.assumptionsNote, isMasked),
                style = FinLabelSmall,
                color = colors.textMuted,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Median corpus lasts ${result.medianYearsCorpusLasts} retirement year" +
                (if (result.medianYearsCorpusLasts == 1) "" else "s") + " · " +
                if (result.onTrackMedian) "median reaches FIRE target" else "median below FIRE target",
            style = FinLabelSmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun ChartLegendSwatch(
    color: Color,
    label: String,
    line: Boolean = false,
    dashed: Boolean = false,
) {
    val colors = FinTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (line) {
            Box(
                modifier = Modifier
                    .width(12.dp)
                    .height(2.dp)
                    .background(color, RoundedCornerShape(999.dp)),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (dashed) color.copy(alpha = 0.6f) else color),
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(label, style = FinLabelSmall, color = colors.textSecondary)
    }
}
