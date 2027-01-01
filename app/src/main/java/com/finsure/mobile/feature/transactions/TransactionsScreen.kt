package com.finsure.mobile.feature.transactions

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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import com.finsure.mobile.core.designsystem.privacyBlur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.adaptive.FinPosture
import com.finsure.mobile.core.adaptive.LocalFinAdaptive
import com.finsure.mobile.core.adaptive.LocalFinHinge
import com.finsure.mobile.core.designsystem.BentoCard
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinEmptyState
import com.finsure.mobile.core.designsystem.FinErrorState
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinPillChip
import com.finsure.mobile.core.designsystem.FinScreenHeader
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.designsystem.FinSectionSkeleton
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.TactilePullToRefreshBox
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.core.util.RefreshOnResume
import com.finsure.mobile.data.model.TransactionDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    userName: String,
    onOpenSettings: () -> Unit,
    externalSavedVersion: Int = 0,
    viewModel: TransactionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isMasked by viewModel.isPrivacyMasked.collectAsStateWithLifecycle()
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    val adaptive = LocalFinAdaptive.current
    val hinge = LocalFinHinge.current
    val tabletopHinge = hinge.isSeparating && hinge.posture == FinPosture.Tabletop
    val isMasterDetail = adaptive.masterDetail && !tabletopHinge
    val listState = rememberLazyListState()
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var swipeHint by remember { mutableStateOf<String?>(null) }
    var selecting by rememberSaveable { mutableStateOf(false) }
    var bulkCategory by rememberSaveable { mutableStateOf("") }
    var bulkMerchant by rememberSaveable { mutableStateOf("") }
    var bulkNotes by rememberSaveable { mutableStateOf("") }
    var bulkTagId by rememberSaveable { mutableStateOf("") }
    var receiptTxnId by rememberSaveable { mutableStateOf<String?>(null) }
    val receiptContext = androidx.compose.ui.platform.LocalContext.current
    val receiptPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent(),
    ) { uri ->
        val txnId = receiptTxnId
        receiptTxnId = null
        if (uri != null && txnId != null) {
            val bytes = receiptContext.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "receipt"
            viewModel.uploadReceipt(txnId, name, receiptContext.contentResolver.getType(uri) ?: "application/octet-stream", bytes)
        }
    }
    androidx.compose.runtime.LaunchedEffect(receiptTxnId) {
        if (receiptTxnId != null) receiptPicker.launch("*/*")
    }

    val selected = state.items.firstOrNull { it.id == selectedId }
    LaunchedEffect(selectedId) {
        selectedId?.let(viewModel::loadDetailExtras)
    }

    BackHandler(enabled = isMasterDetail && selectedId != null) {
        selectedId = null
    }

    RefreshOnResume {
        viewModel.refresh()
        viewModel.loadDuplicates()
        viewModel.loadTransferMatches()
    }

    LaunchedEffect(Unit) {
        viewModel.loadDuplicates()
        viewModel.loadTransferMatches()
    }

    // A saved manual transaction belongs at the top of the list: reload once.
    LaunchedEffect(externalSavedVersion) {
        if (externalSavedVersion > 0) viewModel.refresh()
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
                state = listState,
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
                        item {
                            FinPillChip(
                                label = if (selecting) "Done" else "Select",
                                selected = selecting,
                                onClick = {
                                    selecting = !selecting
                                    if (!selecting) viewModel.clearSelection()
                                },
                            )
                        }
                        item {
                            FinPillChip(
                                label = "Transfers",
                                selected = state.txnType == "transfer",
                                onClick = {
                                    haptics.selection()
                                    viewModel.setTxnType("transfer")
                                },
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = state.merchant,
                        onValueChange = viewModel::setMerchant,
                        placeholder = { Text("Filter by merchant") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (state.accounts.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(state.accounts, key = { it.id }) { account ->
                                FinPillChip(
                                    label = account.nickname,
                                    selected = state.accountId == account.id,
                                    onClick = {
                                        haptics.selection()
                                        viewModel.setAccountId(account.id)
                                    },
                                )
                            }
                        }
                    }
                }

                if (state.allCategories.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(state.allCategories, key = { it }) { category ->
                                FinPillChip(
                                    label = category,
                                    selected = state.category == category,
                                    onClick = {
                                        haptics.selection()
                                        viewModel.setCategory(category)
                                    },
                                )
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = state.amountMin,
                            onValueChange = viewModel::setAmountMin,
                            placeholder = { Text("Min ₹") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = state.amountMax,
                            onValueChange = viewModel::setAmountMax,
                            placeholder = { Text("Max ₹") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = state.customFrom,
                            onValueChange = viewModel::setCustomFrom,
                            placeholder = { Text("From YYYY-MM-DD") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = state.customTo,
                            onValueChange = viewModel::setCustomTo,
                            placeholder = { Text("To YYYY-MM-DD") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (selecting && state.selectedIds.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${state.selectedIds.size} selected", style = FinLabelSmall, color = colors.textSecondary)
                            OutlinedTextField(bulkCategory, { bulkCategory = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(bulkMerchant, { bulkMerchant = it }, label = { Text("Merchant, blank clears") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(bulkNotes, { bulkNotes = it }, label = { Text("Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            if (state.tags.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(state.tags, key = { it.id }) { tag ->
                                        FinPillChip(
                                            label = "#${tag.name}",
                                            selected = bulkTagId == tag.id,
                                            onClick = { bulkTagId = if (bulkTagId == tag.id) "" else tag.id },
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { viewModel.bulkEditSelected(bulkCategory, bulkMerchant, bulkNotes, false, tagIds = bulkTagId.takeIf { it.isNotBlank() }?.let(::listOf)) }) { Text("Apply") }
                                TextButton(onClick = { viewModel.bulkEditSelected("", "", "", false, clearMerchant = true) }) { Text("Clear merchant") }
                                TextButton(onClick = { viewModel.bulkEditSelected("", "", "", true) }) { Text("Clear tags") }
                                TextButton(onClick = viewModel::bulkDeleteSelected, enabled = state.manualDeleteIds.isNotEmpty()) { Text("Delete") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = viewModel::linkSelected, enabled = state.selectedIds.size == 2) { Text("Link transfer") }
                                TextButton(onClick = viewModel::unlinkSelected, enabled = state.selectedIds.size == 1) { Text("Unlink") }
                            }
                        }
                    }
                }

                if (state.tags.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(state.tags, key = { it.id }) { tag ->
                                FinPillChip(
                                    label = "#${tag.name}",
                                    selected = state.tagId == tag.id,
                                    onClick = {
                                        haptics.selection()
                                        viewModel.setTagId(tag.id)
                                    },
                                )
                            }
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

                if (swipeHint != null) {
                    item(key = "swipe_hint") {
                        ActionErrorBanner(
                            message = swipeHint!!,
                            onDismiss = { swipeHint = null },
                        )
                    }
                }

                if (state.duplicates.isNotEmpty()) {
                    item(key = "duplicates_banner") {
                        var expanded by rememberSaveable { mutableStateOf(false) }
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expanded = !expanded },
                            ) {
                                Text(
                                    text = "${state.duplicates.size} possible duplicate(s) to review",
                                    style = FinTitleMedium,
                                    color = colors.warning,
                                )
                                Text(
                                    text = if (expanded) "Hide" else "Review",
                                    style = FinLabelSmall,
                                    color = colors.brandPrimary,
                                )
                            }
                            if (expanded) {
                                Spacer(modifier = Modifier.height(FinSpacing.sm))
                                state.duplicates.forEach { pair ->
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = "${pair.reason} · ${pair.confidence.uppercase()}",
                                            style = FinLabelSmall,
                                            color = colors.textSecondary,
                                        )
                                        Text(
                                            text = "Keep: ${pair.keep.displayName} (${pair.keep.txnDate}, ${CurrencyFormatter.formatInr(pair.keep.amount)})",
                                            style = FinBodyMedium,
                                            color = colors.textPrimary,
                                            modifier = Modifier.privacyBlur(isMasked),
                                        )
                                        Text(
                                            text = "Drop: ${pair.drop.displayName} (${pair.drop.txnDate}, ${CurrencyFormatter.formatInr(pair.drop.amount)})",
                                            style = FinBodyMedium,
                                            color = colors.textSecondary,
                                            modifier = Modifier.privacyBlur(isMasked),
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(
                                                onClick = { viewModel.mergeDuplicate(pair.keep.id, pair.drop.id) },
                                            ) {
                                                Text("Merge", color = colors.brandPrimary)
                                            }
                                            TextButton(
                                                onClick = { viewModel.dismissDuplicate(pair.keep.id, pair.drop.id) },
                                            ) {
                                                Text("Keep both", color = colors.textSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.transferMatches.isNotEmpty()) {
                    item(key = "transfer_matches_banner") {
                        var expanded by rememberSaveable { mutableStateOf(false) }
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.selection()
                                        expanded = !expanded
                                    },
                            ) {
                                Text(
                                    text = "${state.transferMatches.size} possible transfer(s) to confirm",
                                    style = FinTitleMedium,
                                    color = colors.brandPrimary,
                                )
                                Text(
                                    text = if (expanded) "Hide" else "Review",
                                    style = FinLabelSmall,
                                    color = colors.brandPrimary,
                                )
                            }
                            if (expanded) {
                                Spacer(modifier = Modifier.height(FinSpacing.sm))
                                state.transferMatches.forEach { match ->
                                    var kind by rememberSaveable(match.key) {
                                        mutableStateOf(match.suggestedKind)
                                    }
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = "${match.reason} · ${match.confidence.uppercase()}",
                                            style = FinLabelSmall,
                                            color = colors.textSecondary,
                                        )
                                        Text(
                                            text = "Out: ${match.debit.displayName} (${CurrencyFormatter.formatShortDate(match.debit.txnDate)}, ${CurrencyFormatter.formatInr(match.debit.amount)})",
                                            style = FinBodyMedium,
                                            color = colors.textPrimary,
                                            modifier = Modifier.privacyBlur(isMasked),
                                        )
                                        Text(
                                            text = match.debit.accountLabel,
                                            style = FinLabelSmall,
                                            color = colors.textSecondary,
                                        )
                                        Text(
                                            text = "In: ${match.credit.displayName} (${CurrencyFormatter.formatShortDate(match.credit.txnDate)}, ${CurrencyFormatter.formatInr(match.credit.amount)})",
                                            style = FinBodyMedium,
                                            color = colors.textSecondary,
                                            modifier = Modifier.privacyBlur(isMasked),
                                        )
                                        Text(
                                            text = match.credit.accountLabel,
                                            style = FinLabelSmall,
                                            color = colors.textSecondary,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            listOf(
                                                "funds_movement" to "Transfer",
                                                "cc_payment" to "CC pay",
                                                "investment_contribution" to "Invest",
                                                "loan_payment" to "Loan",
                                            ).forEach { (value, label) ->
                                                FinPillChip(
                                                    label = label,
                                                    selected = kind == value,
                                                    onClick = {
                                                        haptics.selection()
                                                        kind = value
                                                    },
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(
                                                onClick = {
                                                    haptics.mediumTap()
                                                    viewModel.confirmTransferMatch(match, kind)
                                                },
                                            ) {
                                                Text("Confirm", color = colors.brandPrimary)
                                            }
                                            TextButton(
                                                onClick = {
                                                    haptics.softImpact()
                                                    viewModel.rejectTransferMatch(match)
                                                },
                                            ) {
                                                Text("Not a transfer", color = colors.textSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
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
                                val dismissState = rememberSwipeToDismissBoxState(
                                    confirmValueChange = { value ->
                                        when (value) {
                                            SwipeToDismissBoxValue.StartToEnd -> {
                                                haptics.softImpact()
                                                selectedId = txn.id
                                            }
                                            SwipeToDismissBoxValue.EndToStart -> {
                                                if (txn.source == "manual") {
                                                    haptics.warning()
                                                    pendingDeleteId = txn.id
                                                } else {
                                                    swipeHint = "Only manually added transactions can be deleted"
                                                }
                                            }
                                            SwipeToDismissBoxValue.Settled -> Unit
                                        }
                                        false
                                    },
                                )
                                Column {
                                    SwipeToDismissBox(
                                        state = dismissState,
                                        backgroundContent = {
                                            val isEdit = dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd
                                            val isDelete = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        when {
                                                            isEdit -> colors.gainSubtle
                                                            isDelete -> colors.lossSubtle
                                                            else -> colors.bgCanvas
                                                        },
                                                    )
                                                    .padding(horizontal = FinSpacing.lg),
                                                contentAlignment = if (isEdit) Alignment.CenterStart else Alignment.CenterEnd,
                                            ) {
                                                if (isEdit) {
                                                    Icon(
                                                        Icons.Rounded.Edit,
                                                        contentDescription = "Edit transaction",
                                                        tint = colors.gain,
                                                    )
                                                } else if (isDelete) {
                                                    Icon(
                                                        Icons.Rounded.Delete,
                                                        contentDescription = "Delete transaction",
                                                        tint = colors.loss,
                                                    )
                                                }
                                            }
                                        },
                                    ) {
                                        Box(modifier = Modifier.background(colors.bgCanvas)) {
                                            TransactionRow(
                                                transaction = txn,
                                                isMasked = isMasked,
                                                onClick = {
                                                    haptics.softImpact()
                                                    if (selecting) viewModel.toggleSelected(txn.id) else selectedId = txn.id
                                                },
                                            )
                                        }
                                    }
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
            if (isMasterDetail) {
                Box(
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight()
                        .padding(top = 16.dp, end = adaptive.screenPadding, bottom = 16.dp, start = 8.dp),
                ) {
                    BentoCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxSize()) {
                        if (selected != null) {
                            TransactionDetailContent(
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
                                tags = state.detailTags,
                                availableTags = state.tags,
                                attachments = state.detailAttachments,
                                splits = state.detailSplits,
                                onClearTags = { viewModel.clearTags(selected.id) },
                                onToggleTag = { tagId -> viewModel.toggleTag(selected.id, tagId) },
                                onSaveSplits = { drafts -> viewModel.saveSplits(selected.id, drafts, selected.amount) },
                                onClearSplits = { viewModel.clearSplits(selected.id) },
                                onUploadReceipt = { receiptTxnId = selected.id },
                                onDeleteReceipt = { attachmentId -> viewModel.deleteReceipt(selected.id, attachmentId) },
                                onDelete = if (selected.source == "manual") {
                                    {
                                        haptics.warning()
                                        viewModel.deleteManual(selected.id)
                                        selectedId = null
                                    }
                                } else {
                                    null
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
                                    title = "Select a transaction",
                                    body = "Choose a row to view its details, category and notes here.",
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }

    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            containerColor = colors.surfacePrimary,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Delete transaction?") },
            text = { Text("This removes the manual transaction (and its paired transfer leg if any).") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = pendingDeleteId
                        pendingDeleteId = null
                        if (id != null) {
                            haptics.warning()
                            viewModel.deleteManual(id)
                        }
                    },
                ) {
                    Text("Delete", color = colors.loss)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
        )
    }

    if (selected != null && !isMasterDetail) {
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
            tags = state.detailTags,
            availableTags = state.tags,
            attachments = state.detailAttachments,
            splits = state.detailSplits,
            onClearTags = { viewModel.clearTags(selected.id) },
            onToggleTag = { tagId -> viewModel.toggleTag(selected.id, tagId) },
            onSaveSplits = { drafts -> viewModel.saveSplits(selected.id, drafts, selected.amount) },
            onClearSplits = { viewModel.clearSplits(selected.id) },
            onUploadReceipt = { receiptTxnId = selected.id },
            onDeleteReceipt = { attachmentId -> viewModel.deleteReceipt(selected.id, attachmentId) },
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
