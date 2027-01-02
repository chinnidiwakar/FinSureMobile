package com.finsure.mobile.feature.bills

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.finsure.mobile.core.designsystem.privacyBlur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.adaptive.FinAdaptiveLayout
import com.finsure.mobile.core.adaptive.LocalFinAdaptive
import com.finsure.mobile.core.designsystem.BentoCard
import com.finsure.mobile.core.designsystem.FinAmountText
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinEmptyState
import com.finsure.mobile.core.designsystem.FinErrorState
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinPillChip
import com.finsure.mobile.core.designsystem.FinScreenHeader
import com.finsure.mobile.core.designsystem.FinSectionSkeleton
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.TactilePullToRefreshBox
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.core.util.RefreshOnResume
import com.finsure.mobile.data.model.BillDto
import com.finsure.mobile.data.model.BillsSummaryDto
import com.finsure.mobile.data.model.RecurringSeriesDto
import java.time.LocalDate
import com.finsure.mobile.core.adaptive.AdaptiveSheet

private data class BillCategoryOption(val value: String, val label: String)

private val BILL_CATEGORIES = listOf(
    BillCategoryOption("credit_card", "Credit card"),
    BillCategoryOption("electricity", "Electricity"),
    BillCategoryOption("gas", "Gas"),
    BillCategoryOption("wifi", "Wi-Fi"),
    BillCategoryOption("mobile", "Mobile"),
    BillCategoryOption("rent", "Rent"),
    BillCategoryOption("subscription", "Subscription"),
    BillCategoryOption("other", "Other"),
)

@Composable
fun BillsScreen(
    userName: String,
    onOpenSettings: () -> Unit,
    onOpenCalendar: () -> Unit = {},
    viewModel: BillsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isMasked by viewModel.isPrivacyMasked.collectAsStateWithLifecycle()
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    val adaptive = LocalFinAdaptive.current
    var showAddBill by rememberSaveable { mutableStateOf(false) }
    var showSettled by rememberSaveable { mutableStateOf(false) }
    val onSnooze: (String) -> Unit = { id ->
        haptics.mediumTap()
        viewModel.snooze(id)
    }

    RefreshOnResume { viewModel.refresh() }

    TactilePullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier.background(colors.bgCanvas),
    ) {
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
            if (adaptive.useTabletShell) {
                BillsTabletContent(
                    state = state,
                    isMasked = isMasked,
                    adaptive = adaptive,
                    userName = userName,
                    showSettled = showSettled,
                    onToggleSettled = { showSettled = !showSettled },
                    onOpenSettings = onOpenSettings,
                    onOpenCalendar = onOpenCalendar,
                    onSnooze = { id -> haptics.mediumTap(); viewModel.snooze(id) },
                    onAddBill = { showAddBill = true },
                    onRetry = { viewModel.refresh() },
                    onDismissError = viewModel::clearActionError,
                    onStatus = { id, status ->
                        if (status == "paid") haptics.transactionConfirmed() else haptics.mediumTap()
                        viewModel.setStatus(id, status)
                    },
                    onRecurringVerdict = { id, verdict ->
                        if (verdict == "confirmed") haptics.success() else haptics.mediumTap()
                        viewModel.setRecurringStatus(id, verdict)
                    },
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
                        title = "Bills & Recurring",
                        subtitle = "Never miss a due date",
                        userName = userName,
                        onOpenSettings = onOpenSettings,
                        trailing = {
                            TextButton(onClick = onOpenCalendar) {
                                Text("Calendar", style = FinLabelSmall, color = colors.brandPrimary)
                            }
                            TextButton(onClick = { showAddBill = true }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add", style = FinLabelSmall, color = colors.brandPrimary)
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

                if (state.actionError != null) {
                    item {
                        ActionBanner(
                            message = state.actionError!!,
                            onDismiss = viewModel::clearActionError,
                        )
                    }
                }

                if (state.isInitialLoading) {
                    items(3) { FinSectionSkeleton(height = 90.dp) }
                } else {
                    val summary = state.summary
                    if (summary != null) {
                        item {
                            BillsSummaryStrip(
                                summary = summary,
                                // "Open" is everything still unsettled; total it here because the
                                // summary payload only carries the overdue and due-soon amounts.
                                openTotal = (state.overdueBills + state.dueSoonBills + state.upcomingBills)
                                    .sumOf { it.amountDue },
                                isMasked = isMasked,
                            )
                        }
                    }

                    if (state.openBills.isEmpty() && state.errorMessage == null) {
                        item {
                            BentoCard(modifier = Modifier.fillMaxWidth()) {
                                FinEmptyState(
                                    icon = Icons.Rounded.Check,
                                    title = "You're all caught up",
                                    body = "No open bills right now. New statements and reminders will show up here.",
                                )
                            }
                        }
                    } else {
                        if (state.overdueBills.isNotEmpty()) {
                            item {
                                BillSection(
                                    title = "OVERDUE",
                                    accent = colors.loss,
                                    bills = state.overdueBills,
                                    isMasked = isMasked,
                                    pendingIds = state.pendingIds,
                                    onStatus = { id, status ->
                                        if (status == "paid") haptics.transactionConfirmed() else haptics.mediumTap()
                                        viewModel.setStatus(id, status)
                                    },
                                )
                            }
                        }
                        if (state.dueSoonBills.isNotEmpty()) {
                            item {
                                BillSection(
                                    title = "DUE SOON",
                                    accent = colors.warning,
                                    bills = state.dueSoonBills,
                                    isMasked = isMasked,
                                    pendingIds = state.pendingIds,
                                    onStatus = { id, status ->
                                        if (status == "paid") haptics.transactionConfirmed() else haptics.mediumTap()
                                        viewModel.setStatus(id, status)
                                    },
                                )
                            }
                        }
                        if (state.upcomingBills.isNotEmpty()) {
                            item {
                                BillSection(
                                    title = "UPCOMING",
                                    accent = colors.textSecondary,
                                    bills = state.upcomingBills,
                                    isMasked = isMasked,
                                    pendingIds = state.pendingIds,
                                    onStatus = { id, status ->
                                        if (status == "paid") haptics.transactionConfirmed() else haptics.mediumTap()
                                        viewModel.setStatus(id, status)
                                    },
                                )
                            }
                        }
                    }

                    if (state.recurring.active.isNotEmpty() || state.recurring.candidates.isNotEmpty()) {
                        item {
                            RecurringCard(
                                active = state.recurring.active,
                                candidates = state.recurring.candidates,
                                isMasked = isMasked,
                                pendingIds = state.pendingIds,
                                onVerdict = { id, verdict ->
                                    if (verdict == "confirmed") haptics.success() else haptics.mediumTap()
                                    viewModel.setRecurringStatus(id, verdict)
                                },
                            )
                        }
                    }

                    if (state.settledBills.isNotEmpty()) {
                        item {
                            BentoCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showSettled = !showSettled },
                                ) {
                                    Text(
                                        text = "SETTLED",
                                        style = FinLabelSmall,
                                        color = colors.textSecondary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = if (showSettled) "Hide" else "${state.settledBills.size} bill${if (state.settledBills.size == 1) "" else "s"}",
                                        style = FinLabelSmall,
                                        color = colors.textMuted,
                                    )
                                }
                                if (showSettled) {
                                    Spacer(modifier = Modifier.height(FinSpacing.sm))
                                    state.settledBills.forEachIndexed { index, bill ->
                                        SettledBillRow(
                                            bill = bill,
                                            isMasked = isMasked,
                                            pending = bill.id in state.pendingIds,
                                            onUndo = {
                                                haptics.mediumTap()
                                                viewModel.setStatus(bill.id, "open")
                                            },
                                        )
                                        if (index < state.settledBills.lastIndex) {
                                            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    if (showAddBill) {
        AddBillSheet(
            isAdding = state.isAdding,
            onDismiss = { showAddBill = false },
            onSubmit = { biller, amount, dueDate, category ->
                haptics.success()
                viewModel.addBill(biller, amount, dueDate, category)
                showAddBill = false
            },
        )
    }
}

@Composable
private fun BillsTabletContent(
    state: BillsUiState,
    isMasked: Boolean,
    adaptive: FinAdaptiveLayout,
    userName: String,
    showSettled: Boolean,
    onToggleSettled: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalendar: () -> Unit,
    onSnooze: (String) -> Unit,
    onAddBill: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    onStatus: (String, String) -> Unit,
    onRecurringVerdict: (String, String) -> Unit,
) {
    val colors = FinTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(adaptive.cardGap),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = adaptive.screenPadding, vertical = adaptive.screenPadding.coerceAtMost(24.dp)),
    ) {
        FinScreenHeader(
            title = "Bills & Recurring",
            subtitle = "Never miss a due date",
            userName = userName,
            onOpenSettings = onOpenSettings,
            trailing = {
                TextButton(onClick = onOpenCalendar) {
                    Text("Calendar", style = FinLabelSmall, color = colors.brandPrimary)
                }
                TextButton(onClick = onAddBill) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", style = FinLabelSmall, color = colors.brandPrimary)
                }
            },
        )

        if (state.errorMessage != null) {
            FinErrorState(message = state.errorMessage!!, onRetry = onRetry)
        }
        if (state.actionError != null) {
            ActionBanner(message = state.actionError!!, onDismiss = onDismissError)
        }

        if (state.isInitialLoading) {
            FinSectionSkeleton(height = 90.dp)
            FinSectionSkeleton(height = 90.dp)
        } else {
            val summary = state.summary
            if (summary != null) {
                BillsSummaryStrip(
                    summary = summary,
                    openTotal = (state.overdueBills + state.dueSoonBills + state.upcomingBills)
                        .sumOf { it.amountDue },
                    isMasked = isMasked,
                )
            }

            if (state.openBills.isEmpty() && state.errorMessage == null) {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    FinEmptyState(
                        icon = Icons.Rounded.Check,
                        title = "You're all caught up",
                        body = "No open bills right now. New statements and reminders will show up here.",
                    )
                }
            } else if (adaptive.isExpandedPlus) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(adaptive.cardGap),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(adaptive.cardGap),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (state.overdueBills.isNotEmpty()) {
                            BillSection(
                                title = "OVERDUE",
                                accent = colors.loss,
                                bills = state.overdueBills,
                                isMasked = isMasked,
                                pendingIds = state.pendingIds,
                                onStatus = onStatus,
                                    onSnooze = onSnooze,
                            )
                        }
                        if (state.dueSoonBills.isNotEmpty()) {
                            BillSection(
                                title = "DUE SOON",
                                accent = colors.warning,
                                bills = state.dueSoonBills,
                                isMasked = isMasked,
                                pendingIds = state.pendingIds,
                                onStatus = onStatus,
                                    onSnooze = onSnooze,
                            )
                        }
                        if (state.upcomingBills.isNotEmpty()) {
                            BillSection(
                                title = "UPCOMING",
                                accent = colors.textSecondary,
                                bills = state.upcomingBills,
                                isMasked = isMasked,
                                pendingIds = state.pendingIds,
                                onStatus = onStatus,
                                    onSnooze = onSnooze,
                            )
                        }
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(adaptive.cardGap),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (state.recurring.active.isNotEmpty() || state.recurring.candidates.isNotEmpty()) {
                            RecurringCard(
                                active = state.recurring.active,
                                candidates = state.recurring.candidates,
                                isMasked = isMasked,
                                pendingIds = state.pendingIds,
                                onVerdict = onRecurringVerdict,
                            )
                        }
                        if (state.settledBills.isNotEmpty()) {
                            SettledBillsCard(
                                bills = state.settledBills,
                                isMasked = isMasked,
                                pendingIds = state.pendingIds,
                                expanded = showSettled,
                                onToggle = onToggleSettled,
                                onUndo = { bill -> onStatus(bill.id, "open") },
                            )
                        }
                    }
                }
            } else {
                if (state.overdueBills.isNotEmpty()) {
                    BillSection(
                        title = "OVERDUE",
                        accent = colors.loss,
                        bills = state.overdueBills,
                        isMasked = isMasked,
                        pendingIds = state.pendingIds,
                        onStatus = onStatus,
                                    onSnooze = onSnooze,
                    )
                }
                if (state.dueSoonBills.isNotEmpty()) {
                    BillSection(
                        title = "DUE SOON",
                        accent = colors.warning,
                        bills = state.dueSoonBills,
                        isMasked = isMasked,
                        pendingIds = state.pendingIds,
                        onStatus = onStatus,
                                    onSnooze = onSnooze,
                    )
                }
                if (state.upcomingBills.isNotEmpty()) {
                    BillSection(
                        title = "UPCOMING",
                        accent = colors.textSecondary,
                        bills = state.upcomingBills,
                        isMasked = isMasked,
                        pendingIds = state.pendingIds,
                        onStatus = onStatus,
                                    onSnooze = onSnooze,
                    )
                }
                if (state.recurring.active.isNotEmpty() || state.recurring.candidates.isNotEmpty()) {
                    RecurringCard(
                        active = state.recurring.active,
                        candidates = state.recurring.candidates,
                        isMasked = isMasked,
                        pendingIds = state.pendingIds,
                        onVerdict = onRecurringVerdict,
                    )
                }
                if (state.settledBills.isNotEmpty()) {
                    SettledBillsCard(
                        bills = state.settledBills,
                        isMasked = isMasked,
                        pendingIds = state.pendingIds,
                        expanded = showSettled,
                        onToggle = onToggleSettled,
                        onUndo = { bill -> onStatus(bill.id, "open") },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettledBillsCard(
    bills: List<BillDto>,
    isMasked: Boolean,
    pendingIds: Set<String>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onUndo: (BillDto) -> Unit,
) {
    val colors = FinTheme.colors
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle),
        ) {
            Text(
                text = "SETTLED",
                style = FinLabelSmall,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (expanded) "Hide" else "${bills.size} bill${if (bills.size == 1) "" else "s"}",
                style = FinLabelSmall,
                color = colors.textMuted,
            )
        }
        if (expanded) {
            Spacer(modifier = Modifier.height(FinSpacing.sm))
            bills.forEachIndexed { index, bill ->
                SettledBillRow(
                    bill = bill,
                    isMasked = isMasked,
                    pending = bill.id in pendingIds,
                    onUndo = { onUndo(bill) },
                )
                if (index < bills.lastIndex) {
                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                }
            }
        }
    }
}

@Composable
private fun BillsSummaryStrip(
    summary: BillsSummaryDto,
    openTotal: Double,
    isMasked: Boolean,
) {
    val colors = FinTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(FinSpacing.md), modifier = Modifier.fillMaxWidth()) {
        SummaryTile(
            label = "OVERDUE",
            count = summary.overdueCount,
            amount = summary.overdueTotal,
            isMasked = isMasked,
            color = colors.loss,
            modifier = Modifier.weight(1f),
        )
        SummaryTile(
            label = "DUE SOON",
            count = summary.dueSoonCount,
            amount = summary.dueSoonTotal,
            isMasked = isMasked,
            color = colors.warning,
            modifier = Modifier.weight(1f),
        )
        SummaryTile(
            label = "OPEN",
            count = summary.openCount,
            // Open bills still owe money: show the same total the other tiles show, so the
            // three cards share one shape instead of the third being a short orphan.
            amount = openTotal,
            isMasked = isMasked,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SummaryTile(
    label: String,
    count: Int,
    amount: Double,
    isMasked: Boolean,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    BentoCard(cornerRadius = 18.dp, modifier = modifier) {
        Text(label, style = FinLabelSmall, color = colors.textSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Text("$count", style = FinBodyLarge, color = color)
        Spacer(modifier = Modifier.height(2.dp))
        FinAmountText(
            amount = amount,
            isMasked = isMasked,
            style = FinBodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun BillSection(
    title: String,
    accent: androidx.compose.ui.graphics.Color,
    bills: List<BillDto>,
    isMasked: Boolean,
    pendingIds: Set<String>,
    onStatus: (String, String) -> Unit,
    onSnooze: (String) -> Unit = {},
) {
    val colors = FinTheme.colors
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(title, style = FinLabelSmall, color = colors.textSecondary)
        }
        Spacer(modifier = Modifier.height(FinSpacing.xs))
        bills.forEachIndexed { index, bill ->
            OpenBillRow(
                bill = bill,
                isMasked = isMasked,
                pending = bill.id in pendingIds,
                onStatus = onStatus,
                onSnooze = { onSnooze(bill.id) },
            )
            if (index < bills.lastIndex) {
                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
            }
        }
    }
}

@Composable
private fun OpenBillRow(
    bill: BillDto,
    isMasked: Boolean,
    pending: Boolean,
    onStatus: (String, String) -> Unit,
    onSnooze: () -> Unit = {},
) {
    val colors = FinTheme.colors
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bill.biller,
                    style = FinBodyLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        bill.category?.replace("_", " "),
                        dueLabel(bill),
                        bill.snoozedUntil?.let { "snoozed until $it" },
                        bill.installmentTotal?.let { "installment ${bill.installmentNo ?: 1}/$it" },
                    ).joinToString(" · "),
                    style = FinBodyMedium,
                    color = if (bill.displayStatus == "overdue") colors.loss else colors.textSecondary,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                FinAmountText(
                    amount = bill.amountDue,
                    isMasked = isMasked,
                    style = FinBodyLarge,
                    color = colors.textPrimary,
                )
                val minDue = bill.minDue
                if (minDue != null && minDue > 0.0) {
                    Text(
                        text = "min ${CurrencyFormatter.formatInr(minDue)}",
                        style = FinLabelSmall,
                        color = colors.textMuted,
                        modifier = Modifier.privacyBlur(isMasked),
                    )
                }
            }
        }
        if (pending) {
            LinearProgress()
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(FinSpacing.xs)) {
                TextButton(onClick = onSnooze) {
                    Text("Snooze 7d", style = FinLabelSmall, color = colors.textSecondary)
                }
                TextButton(onClick = { onStatus(bill.id, "paid") }) {
                    Text("Paid", style = FinLabelSmall, color = colors.gain)
                }
                TextButton(onClick = { onStatus(bill.id, "skipped") }) {
                    Text("Skip", style = FinLabelSmall, color = colors.textMuted)
                }
                TextButton(onClick = { onStatus(bill.id, "dismissed") }) {
                    Text("Dismiss", style = FinLabelSmall, color = colors.textMuted)
                }
            }
        }
    }
}

@Composable
private fun SettledBillRow(
    bill: BillDto,
    isMasked: Boolean,
    pending: Boolean,
    onUndo: () -> Unit,
) {
    val colors = FinTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(bill.biller, style = FinBodyMedium, color = colors.textPrimary, maxLines = 1)
            Text(
                text = bill.displayStatus.replace("_", " "),
                style = FinLabelSmall,
                color = colors.textMuted,
            )
        }
        FinAmountText(
            amount = bill.amountDue,
            isMasked = isMasked,
            style = FinBodyMedium,
            color = colors.textSecondary,
        )
        if (!pending) {
            TextButton(onClick = onUndo) {
                Text("Undo", style = FinLabelSmall, color = colors.textSecondary)
            }
        }
    }
}

@Composable
private fun RecurringCard(
    active: List<RecurringSeriesDto>,
    candidates: List<RecurringSeriesDto>,
    isMasked: Boolean,
    pendingIds: Set<String>,
    onVerdict: (String, String) -> Unit,
) {
    val colors = FinTheme.colors
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Autorenew,
                contentDescription = null,
                tint = colors.brandPrimary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("RECURRING", style = FinLabelSmall, color = colors.textSecondary)
        }

        if (candidates.isNotEmpty()) {
            Spacer(modifier = Modifier.height(FinSpacing.md))
            Text("NEEDS REVIEW", style = FinLabelSmall, color = colors.warning)
            candidates.forEach { series ->
                RecurringRow(
                    series = series,
                    isMasked = isMasked,
                    pending = series.id in pendingIds,
                    actions = {
                        TextButton(onClick = { onVerdict(series.id, "confirmed") }) {
                            Text("Yes", style = FinLabelSmall, color = colors.gain)
                        }
                        TextButton(onClick = { onVerdict(series.id, "rejected") }) {
                            Text("No", style = FinLabelSmall, color = colors.textMuted)
                        }
                    },
                )
            }
        }

        if (active.isNotEmpty()) {
            if (candidates.isNotEmpty()) {
                Spacer(modifier = Modifier.height(FinSpacing.md))
            }
            Text("TRACKED", style = FinLabelSmall, color = colors.textSecondary)
            active.forEach { series ->
                RecurringRow(
                    series = series,
                    isMasked = isMasked,
                    pending = series.id in pendingIds,
                    actions = {
                        TextButton(onClick = { onVerdict(series.id, "dismissed") }) {
                            Text("Hide", style = FinLabelSmall, color = colors.textMuted)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun RecurringRow(
    series: RecurringSeriesDto,
    isMasked: Boolean,
    pending: Boolean,
    actions: @Composable () -> Unit,
) {
    val colors = FinTheme.colors
    val isIncome = series.direction == "income"
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = series.merchantLabel,
                style = FinBodyLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listOfNotNull(
                    series.cadence,
                    if (isIncome) "income" else null,
                    series.nextExpected?.let { "next ${CurrencyFormatter.formatShortDate(it)}" },
                ).joinToString(" · "),
                style = FinBodyMedium,
                color = colors.textSecondary,
            )
        }
        FinAmountText(
            amount = series.typicalAmount,
            isMasked = isMasked,
            style = FinBodyMedium,
            color = if (isIncome) colors.gain else colors.textPrimary,
        )
        if (pending) {
            CircularProgressIndicator(
                color = colors.brandPrimary,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .padding(start = FinSpacing.sm)
                    .size(14.dp),
            )
        } else {
            actions()
        }
    }
}

@Composable
private fun LinearProgress() {
    CircularProgressIndicator(
        color = FinTheme.colors.brandPrimary,
        strokeWidth = 2.dp,
        modifier = Modifier
            .padding(top = FinSpacing.xs)
            .size(14.dp),
    )
}

@Composable
private fun ActionBanner(message: String, onDismiss: () -> Unit) {
    val colors = FinTheme.colors
    Surface(
        color = colors.lossSubtle,
        shape = RoundedCornerShape(14.dp),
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
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text("Dismiss", style = FinLabelSmall, color = colors.loss)
            }
        }
    }
}

private fun dueLabel(bill: BillDto): String = when {
    bill.displayStatus == "paid" -> "Paid"
    bill.displayStatus == "dismissed" -> "Dismissed"
    bill.daysUntilDue < 0 -> "${-bill.daysUntilDue}d overdue · ${CurrencyFormatter.formatShortDate(bill.dueDate)}"
    bill.daysUntilDue == 0 -> "Due today"
    else -> "Due in ${bill.daysUntilDue}d · ${CurrencyFormatter.formatShortDate(bill.dueDate)}"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddBillSheet(
    isAdding: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, Double, String, String?) -> Unit,
) {
    val colors = FinTheme.colors
    var biller by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var dueDate by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(7).toString()) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    AdaptiveSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(FinSpacing.md),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = FinSpacing.xl)
                .padding(bottom = FinSpacing.xl),
        ) {
            Text("Add a bill", style = FinBodyLarge, color = colors.textPrimary)

            OutlinedTextField(
                value = biller,
                onValueChange = { biller = it; error = null },
                label = { Text("Biller") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' }; error = null },
                label = { Text("Amount due (₹)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = dueDate,
                onValueChange = { dueDate = it; error = null },
                label = { Text("Due date (YYYY-MM-DD)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Text("CATEGORY", style = FinLabelSmall, color = colors.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BILL_CATEGORIES.forEach { option ->
                    FinPillChip(
                        label = option.label,
                        selected = category == option.value,
                        onClick = { category = if (category == option.value) null else option.value },
                    )
                }
            }

            if (error != null) {
                Text(error!!, style = FinBodyMedium, color = colors.loss)
            }

            Button(
                onClick = {
                    val parsedAmount = amount.toDoubleOrNull()
                    val parsedDate = runCatching { LocalDate.parse(dueDate.trim()) }.getOrNull()
                    when {
                        biller.isBlank() -> error = "Enter the biller name"
                        parsedAmount == null || parsedAmount <= 0.0 -> error = "Enter a valid amount"
                        parsedDate == null -> error = "Enter the due date as YYYY-MM-DD"
                        else -> onSubmit(biller.trim(), parsedAmount, parsedDate.toString(), category)
                    }
                },
                enabled = !isAdding,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.brandPrimary,
                    contentColor = colors.brandOnPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                if (isAdding) {
                    CircularProgressIndicator(
                        color = colors.brandOnPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Text("Add bill", style = FinBodyLarge)
                }
            }
        }
    }
}
