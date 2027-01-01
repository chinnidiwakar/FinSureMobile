package com.finsure.mobile.feature.accounts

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.adaptive.FinPosture
import com.finsure.mobile.core.adaptive.LocalFinAdaptive
import com.finsure.mobile.core.adaptive.LocalFinHinge
import com.finsure.mobile.core.designsystem.BentoCard
import com.finsure.mobile.core.designsystem.FinAmountText
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinEmptyState
import com.finsure.mobile.core.designsystem.FinErrorState
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinScreenHeader
import com.finsure.mobile.core.designsystem.FinSectionSkeleton
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.TactilePullToRefreshBox
import com.finsure.mobile.core.designsystem.privacyMaskText
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.core.util.RefreshOnResume
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.LoanDto

@Composable
fun AccountsScreen(
    userName: String,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    viewModel: AccountsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isMasked by viewModel.isPrivacyMasked.collectAsStateWithLifecycle()
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    val adaptive = LocalFinAdaptive.current
    val hinge = LocalFinHinge.current
    val tabletopHinge = hinge.isSeparating && hinge.posture == FinPosture.Tabletop
    val isMasterDetail = adaptive.masterDetail && !tabletopHinge

    var showForm by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var balanceId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }

    val selected = state.find(selectedId)
    val editing = state.find(editingId)
    val balanceHolding = state.find(balanceId)
    val deleting = state.find(deleteId)

    BackHandler(enabled = isMasterDetail && selectedId != null) {
        selectedId = null
    }

    RefreshOnResume { viewModel.refresh() }

    TactilePullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier.background(colors.bgCanvas),
    ) {
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(
                    if (isMasterDetail && hinge.isSeparating && hinge.isVertical && hinge.widthDp > 0) {
                        hinge.widthDp.dp
                    } else {
                        0.dp
                    },
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = adaptive.contentMaxWidth),
            ) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = adaptive.screenPadding,
                    end = if (isMasterDetail) 8.dp else adaptive.screenPadding,
                    top = adaptive.screenPadding.coerceAtMost(24.dp),
                    bottom = adaptive.bottomContentPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(FinSpacing.md),
                modifier = if (isMasterDetail) {
                    Modifier
                        .weight(0.44f)
                        .fillMaxHeight()
                } else {
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = adaptive.contentMaxWidth)
                },
            ) {
                item {
                    FinScreenHeader(
                        title = "Accounts",
                        subtitle = "${state.holdings.size} holdings",
                        userName = userName,
                        onOpenSettings = onOpenSettings,
                        onBack = onBack,
                        trailing = {
                            TextButton(
                                onClick = {
                                    editingId = null
                                    viewModel.clearActionError()
                                    showForm = true
                                },
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = colors.brandPrimary,
                                )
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

                if (state.notice != null) {
                    item {
                        NoticeBanner(
                            message = state.notice!!,
                            onDismiss = viewModel::clearActionError,
                        )
                    }
                }

                if (state.isInitialLoading) {
                    items(3) { FinSectionSkeleton(height = 96.dp) }
                } else if (state.holdings.isEmpty() && state.loans.isEmpty() && state.errorMessage == null) {
                    item {
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            FinEmptyState(
                                icon = Icons.Rounded.Inbox,
                                title = "No accounts yet",
                                body = "Add a bank account, card, deposit or manual asset to track its balance.",
                            )
                            TextButton(
                                onClick = {
                                    editingId = null
                                    viewModel.clearActionError()
                                    showForm = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Add your first holding", color = colors.brandPrimary)
                            }
                        }
                    }
                } else {
                    state.groups.forEach { (group, holdings) ->
                        item(key = "group_$group") {
                            SectionHeader(group, holdings.size)
                        }
                        items(holdings, key = { it.id }) { holding ->
                            HoldingRow(
                                holding = holding,
                                isMasked = isMasked,
                                onClick = { selectedId = holding.id },
                            )
                            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                        }
                    }
                    if (state.loans.isNotEmpty()) {
                        item(key = "group_loans") {
                            SectionHeader("Loans", state.loans.size)
                        }
                        items(state.loans, key = { "loan_${it.id}" }) { loan ->
                            LoanRow(loan = loan, isMasked = isMasked)
                            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                        }
                    }
                }
            }
            if (isMasterDetail) {
                Box(
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight()
                        .padding(top = 16.dp, end = adaptive.screenPadding, bottom = 16.dp, start = 8.dp),
                ) {
                    BentoCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxSize()) {
                        if (selected != null) {
                            HoldingActionsContent(
                                holding = selected,
                                isMasked = isMasked,
                                isBusy = state.isSaving,
                                sparkline = state.sparklines[selected.id].orEmpty(),
                                onDismiss = { selectedId = null },
                                onEdit = {
                                    editingId = selected.id
                                    selectedId = null
                                    viewModel.clearActionError()
                                    showForm = true
                                },
                                onUpdateBalance = {
                                    balanceId = selected.id
                                    selectedId = null
                                    viewModel.clearActionError()
                                },
                                onAutoValue = {
                                    viewModel.autoValue(selected.id) {
                                        haptics.success()
                                        selectedId = null
                                    }
                                },
                                onToggleActive = {
                                    haptics.toggle(!selected.isActive)
                                    viewModel.setActive(selected.id, !selected.isActive)
                                    selectedId = null
                                },
                                onDelete = {
                                    haptics.warning()
                                    deleteId = selected.id
                                    selectedId = null
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                            ) {
                                FinEmptyState(
                                    icon = Icons.Rounded.Inbox,
                                    title = "Select a holding",
                                    body = "Choose an account or holding to update its balance, edit details or manage it.",
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }

    if (showForm) {
        HoldingFormSheet(
            mode = editing?.let { HoldingFormMode.Edit(it) } ?: HoldingFormMode.Add,
            isSaving = state.isSaving,
            errorMessage = state.actionError,
            onDismiss = {
                showForm = false
                editingId = null
                viewModel.clearActionError()
            },
            onSave = { form ->
                val original = editing
                if (original != null) {
                    viewModel.update(original, form) {
                        haptics.success()
                        showForm = false
                        editingId = null
                        selectedId = null
                    }
                } else {
                    viewModel.create(form) {
                        haptics.success()
                        showForm = false
                    }
                }
            },
        )
    }

    if (selected != null && !isMasterDetail) {
        HoldingActionsSheet(
            holding = selected,
            isMasked = isMasked,
            isBusy = state.isSaving,
            sparkline = state.sparklines[selected.id].orEmpty(),
            onDismiss = { selectedId = null },
            onEdit = {
                editingId = selected.id
                selectedId = null
                viewModel.clearActionError()
                showForm = true
            },
            onUpdateBalance = {
                balanceId = selected.id
                selectedId = null
                viewModel.clearActionError()
            },
            onAutoValue = {
                viewModel.autoValue(selected.id) {
                    haptics.success()
                    selectedId = null
                }
            },
            onToggleActive = {
                haptics.toggle(!selected.isActive)
                viewModel.setActive(selected.id, !selected.isActive)
                selectedId = null
            },
            onDelete = {
                haptics.warning()
                deleteId = selected.id
                selectedId = null
            },
        )
    }

    if (balanceHolding != null) {
        UpdateBalanceSheet(
            holding = balanceHolding,
            isSaving = state.isSaving,
            isPrivacyMasked = isMasked,
            errorMessage = state.actionError,
            onDismiss = {
                balanceId = null
                viewModel.clearActionError()
            },
            onSave = { value, asOf, logDifference ->
                viewModel.updateBalance(balanceHolding.id, value, asOf, logDifference) {
                    haptics.success()
                    balanceId = null
                }
            },
            onAutoValue = {
                viewModel.autoValue(balanceHolding.id) {
                    haptics.success()
                    balanceId = null
                }
            },
        )
    }

    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { deleteId = null },
            containerColor = colors.surfacePrimary,
            title = { Text("Delete \"${deleting.nickname}\"?") },
            text = {
                Text(
                    "This removes the holding and its balance history. If transactions are linked, deactivate it instead.",
                    style = FinBodyMedium,
                    color = colors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(deleting.id) {
                            deleteId = null
                        }
                    },
                    enabled = !state.isDeleting,
                ) {
                    Text("Delete", color = colors.loss)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteId = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String, count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = FinSpacing.sm),
    ) {
        Text(
            text = title.uppercase(),
            style = FinLabelSmall,
            color = FinTheme.colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
        Text("$count", style = FinLabelSmall, color = FinTheme.colors.textMuted)
    }
}

@Composable
private fun HoldingRow(
    holding: HoldingDto,
    isMasked: Boolean,
    onClick: () -> Unit,
) {
    val colors = FinTheme.colors
    val icon = iconFor(holding)
    val tint = if (holding.isActive) colors.brandPrimary else colors.textMuted

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.surfaceSecondary),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(FinSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = holding.nickname,
                    style = FinBodyLarge,
                    color = if (holding.isActive) colors.textPrimary else colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!holding.isActive) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("INACTIVE", style = FinLabelSmall, color = colors.textMuted)
                }
            }
            Text(
                text = listOfNotNull(
                    holding.institution,
                    holding.mask,
                    holding.displayType,
                    holding.currency.takeIf { it != "INR" },
                ).filter { it.isNotBlank() }.joinToString(" · "),
                style = FinBodyMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(FinSpacing.sm))
        Column(horizontalAlignment = Alignment.End) {
            FinAmountText(
                amount = if (holding.isAsset) holding.balance else -kotlin.math.abs(holding.balance),
                isMasked = isMasked,
                style = FinBodyLarge,
                color = when {
                    !holding.isActive -> colors.textMuted
                    holding.isAsset -> colors.textPrimary
                    else -> colors.loss
                },
            )
            Text(
                text = CurrencyFormatter.formatShortDate(holding.balanceAsOf).ifBlank { "No balance yet" },
                style = FinLabelSmall,
                color = colors.textMuted,
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            Icons.Rounded.MoreHoriz,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(16.dp),
        )
    }
}

private fun iconFor(holding: HoldingDto): ImageVector = when (holding.holdingType) {
    "credit_card" -> Icons.Rounded.CreditCard
    "wallet" -> Icons.Rounded.AccountBalanceWallet
    "fd" -> Icons.Rounded.Savings
    "savings_account", "current_account" -> Icons.Rounded.AccountBalance
    "stock", "etf", "mutual_fund", "us_stock", "ppf", "nps", "epf", "gold", "crypto" -> Icons.AutoMirrored.Rounded.ShowChart
    else -> Icons.Rounded.AccountBalanceWallet
}

@Composable
private fun LoanRow(
    loan: LoanDto,
    isMasked: Boolean,
) {
    val colors = FinTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.surfaceSecondary),
        ) {
            Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = colors.loss, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(FinSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(loan.name, style = FinBodyLarge, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = listOfNotNull(loan.lender, loan.loanType.replace("_", " ")).filter { it.isNotBlank() }.joinToString(" · "),
                style = FinBodyMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(FinSpacing.sm))
        Column(horizontalAlignment = Alignment.End) {
            FinAmountText(
                amount = -kotlin.math.abs(loan.outstandingBalance),
                isMasked = isMasked,
                style = FinBodyLarge,
                color = colors.loss,
            )
            Text(
                text = "EMI ${CurrencyFormatter.formatInr(loan.emiAmount)}",
                style = FinLabelSmall,
                color = colors.textMuted,
                modifier = Modifier.privacyMaskText(isMasked, spokenWhenMasked = "Balance hidden"),
            )
        }
    }
}

@Composable
private fun NoticeBanner(message: String, onDismiss: () -> Unit) {
    val colors = FinTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.gainSubtle)
            .padding(horizontal = FinSpacing.md, vertical = FinSpacing.sm),
    ) {
        Text(
            text = message,
            style = FinBodyMedium,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onDismiss) {
            Text("Dismiss", style = FinLabelSmall, color = colors.textSecondary)
        }
    }
}

@Composable
private fun ActionBanner(message: String, onDismiss: () -> Unit) {
    val colors = FinTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.lossSubtle)
            .padding(horizontal = FinSpacing.md, vertical = FinSpacing.sm),
    ) {
        Text(
            text = message,
            style = FinBodyMedium,
            color = colors.loss,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onDismiss) {
            Text("Dismiss", style = FinLabelSmall, color = colors.loss)
        }
    }
}
