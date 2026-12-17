package com.finsure.mobile.feature.transactions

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.core.util.RefreshOnResume
import com.finsure.mobile.data.model.TransactionDto

@Composable
fun TransactionsScreen(
    userName: String,
    onOpenSettings: () -> Unit,
    viewModel: TransactionsViewModel = hiltViewModel(),
    quickAddViewModel: QuickAddViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val quickAddState by quickAddViewModel.uiState.collectAsStateWithLifecycle()
    val savedVersion by quickAddViewModel.savedVersion.collectAsStateWithLifecycle()
    val isMasked by viewModel.isPrivacyMasked.collectAsStateWithLifecycle(initialValue = false)
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    val listState = rememberLazyListState()
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var showQuickAdd by rememberSaveable { mutableStateOf(false) }

    val selected = state.items.firstOrNull { it.id == selectedId }

    RefreshOnResume { viewModel.refresh() }

    // A saved manual transaction belongs at the top of the list: reload once.
    LaunchedEffect(savedVersion) {
        if (savedVersion > 0) viewModel.refresh()
    }

    LaunchedEffect(listState, state.items.size, state.hasMore) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastVisible ->
                if (state.hasMore && lastVisible >= listState.layoutInfo.totalItemsCount - 3) {
                    viewModel.loadMore()
                }
            }
    }

    TactilePullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier.background(colors.bgCanvas),
    ) {
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = FinSpacing.lg,
                    end = FinSpacing.lg,
                    top = FinSpacing.lg,
                    bottom = 112.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(FinSpacing.md),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
            ) {
                item {
                    FinScreenHeader(
                        title = "Transactions",
                        subtitle = if (state.total > 0) "${state.total} transactions" else null,
                        userName = userName,
                        onOpenSettings = onOpenSettings,
                    )
                }

                item {
                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surfacePrimary,
                        unfocusedContainerColor = colors.surfacePrimary,
                        focusedBorderColor = colors.brandPrimary,
                        unfocusedBorderColor = colors.borderSubtle,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                    )
                    OutlinedTextField(
                        value = state.search,
                        onValueChange = viewModel::onSearchChange,
                        placeholder = { Text("Search transactions") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.textSecondary,
                            )
                        },
                        trailingIcon = {
                            if (state.search.isNotEmpty()) {
                                IconButton(onClick = viewModel::onClearSearch) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Clear search",
                                        tint = colors.textSecondary,
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TransactionPeriod.entries, key = { it.name }) { period ->
                            FinPillChip(
                                label = period.label,
                                selected = period == state.period,
                                onClick = {
                                    haptics.selection()
                                    viewModel.selectPeriod(period)
                                },
                            )
                        }
                        item {
                            FinPillChip(
                                label = "Review",
                                selected = state.needsReviewOnly,
                                onClick = {
                                    haptics.selection()
                                    viewModel.toggleNeedsReview()
                                },
                                leadingIcon = Icons.Rounded.Flag,
                            )
                        }
                    }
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
                        ActionErrorBanner(
                            message = state.actionError!!,
                            onDismiss = viewModel::clearActionError,
                        )
                    }
                }

                when {
                    state.isInitialLoading -> {
                        items(4) { FinSectionSkeleton(height = 64.dp) }
                    }
                    state.items.isEmpty() && state.errorMessage == null -> {
                        item {
                            FinEmptyState(
                                icon = Icons.Rounded.Inbox,
                                title = "No transactions found",
                                body = if (state.search.isNotBlank() || state.needsReviewOnly) {
                                    "Try a different search or clear the filters."
                                } else {
                                    "Transactions will appear here once they are ingested."
                                },
                            )
                        }
                    }
                    else -> {
                        state.grouped.forEach { (date, dayTransactions) ->
                            item(key = "day_$date") {
                                Text(
                                    text = CurrencyFormatter.formatShortDate(date),
                                    style = FinLabelSmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(top = FinSpacing.sm),
                                )
                            }
                            items(dayTransactions, key = { it.id }) { txn ->
                                Column {
                                    TransactionRow(
                                        transaction = txn,
                                        isMasked = isMasked,
                                        onClick = {
                                            haptics.softImpact()
                                            selectedId = txn.id
                                        },
                                    )
                                    // Only rows the backend marks as a retryable ingest failure.
                                    txn.retryEventId?.let { eventId ->
                                        TextButton(
                                            onClick = {
                                                haptics.selection()
                                                viewModel.retryEvent(txn.id, eventId)
                                            },
                                            enabled = state.savingTxnId != txn.id,
                                        ) {
                                            Text("Retry ingest", style = FinLabelSmall)
                                        }
                                    }
                                    if (txn.id != dayTransactions.last().id) {
                                        HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                                    }
                                }
                            }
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

            FloatingActionButton(
                onClick = {
                    haptics.mediumTap()
                    quickAddViewModel.clearError()
                    showQuickAdd = true
                },
                containerColor = colors.brandPrimary,
                contentColor = colors.brandOnPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 96.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add transaction")
            }
        }
    }

    if (showQuickAdd) {
        QuickAddSheet(
            accounts = quickAddState.accounts,
            categories = state.allCategories,
            isSubmitting = quickAddState.isSubmitting,
            errorMessage = quickAddState.errorMessage,
            onDismiss = { showQuickAdd = false },
            onSubmit = { quickAddViewModel.submit(it) { showQuickAdd = false } },
        )
    }

    if (selected != null) {
        TransactionDetailSheet(
            transaction = selected,
            isMasked = isMasked,
            categories = state.allCategories,
            isSaving = state.savingTxnId == selected.id,
            onDismiss = { selectedId = null },
            onSaveCategory = { category ->
                haptics.success()
                viewModel.setCategory(selected.id, category)
            },
            onSaveNotes = { notes ->
                haptics.success()
                viewModel.setNotes(selected.id, notes)
            },
            // The backend only deletes manual rows; offering it otherwise is a guaranteed 4xx.
            onDelete = if (selected.source == "manual") {
                {
                    haptics.warning()
                    viewModel.deleteManual(selected.id)
                    selectedId = null
                }
            } else {
                null
            },
        )
    }
}

@Composable
private fun ActionErrorBanner(message: String, onDismiss: () -> Unit) {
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
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text("Dismiss", style = FinLabelSmall, color = colors.loss)
            }
        }
    }
}
