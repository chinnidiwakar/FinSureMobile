package com.finsure.mobile.feature.dashboard

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.adaptive.FinAdaptiveLayout
import com.finsure.mobile.core.adaptive.LocalFinAdaptive
import com.finsure.mobile.core.haptics.LocalHapticEngine
import com.finsure.mobile.core.designsystem.BentoCard
import com.finsure.mobile.core.designsystem.FinAmountText
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinDisplayHero
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinShimmerBox
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.designsystem.GradientHeroCard
import com.finsure.mobile.core.designsystem.ProgressRing
import com.finsure.mobile.core.designsystem.StaggeredEntrance
import com.finsure.mobile.core.designsystem.TactilePullToRefreshBox
import com.finsure.mobile.core.designsystem.TwelveMonthBarChart
import com.finsure.mobile.core.designsystem.WalletSourceCard
import com.finsure.mobile.core.designsystem.maskInsightCopy
import com.finsure.mobile.core.designsystem.privacyBlur
import com.finsure.mobile.core.designsystem.privacyMaskText
import com.finsure.mobile.core.designsystem.tactilePress
import com.finsure.mobile.core.designsystem.txnFlowStyle
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.core.util.NetWorthTimeframe
import com.finsure.mobile.core.util.RefreshOnResume
import com.finsure.mobile.data.model.InsightDto
import com.finsure.mobile.data.model.NetWorthPointDto
import com.finsure.mobile.data.repository.DashboardSnapshot
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.finsure.mobile.feature.transactions.QuickAddSheet
import com.finsure.mobile.feature.transactions.QuickAddViewModel
import com.finsure.mobile.navigation.Routes

@Composable
fun DashboardScreen(
    userName: String,
    isDarkTheme: Boolean,
    themeSwitchingEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onNavigate: (String) -> Unit,
    onOpenReports: () -> Unit = {},
    externalSavedVersion: Int = 0,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinTheme.colors
    val haptics = LocalHapticEngine.current
    val adaptive = LocalFinAdaptive.current
    val animateEntrance = !state.hasPlayedEntrance

    RefreshOnResume { viewModel.refresh() }

    // A saved manual transaction changes balances, spend and net worth: refresh once.
    LaunchedEffect(externalSavedVersion) {
        if (externalSavedVersion > 0) viewModel.refresh(initial = false)
    }

    LaunchedEffect(state.snapshot != null) {
        if (state.snapshot != null && !state.hasPlayedEntrance) {
            kotlinx.coroutines.delay(900)
            viewModel.markEntrancePlayed()
        }
    }

    TactilePullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refresh(initial = false) },
        hasRefreshError = state.errorMessage != null,
        modifier = Modifier.background(colors.bgCanvas),
    ) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (adaptive.useTabletShell) {
                DashboardTabletContent(
                    state = state,
                    adaptive = adaptive,
                    animateEntrance = animateEntrance,
                    userName = userName,
                    isDarkTheme = isDarkTheme,
                    themeSwitchingEnabled = themeSwitchingEnabled,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onOpenSettings = onOpenSettings,
                    onNavigate = onNavigate,
                    onOpenReports = onOpenReports,
                    onToggleGross = {
                        haptics.lightTap()
                        viewModel.toggleGrossNetWorth()
                    },
                    onSelectTimeframe = { tf ->
                        haptics.mediumTap()
                        viewModel.selectTimeframe(tf)
                    },
                    onTogglePrivacy = {
                        haptics.toggle(!state.isPrivacyMasked)
                        viewModel.togglePrivacyMask()
                    },
                    onRetry = { viewModel.refresh(initial = false) },
                    onAckInsight = { id ->
                        haptics.lightTap()
                        viewModel.acknowledgeInsight(id)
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
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = adaptive.contentMaxWidth),
            ) {
                item {
                    DashboardHeader(
                        userName = userName,
                        isRefreshing = state.isRefreshing,
                        lastFetchedAtMillis = state.lastFetchedAtMillis,
                        syncedAt = state.snapshot?.summary?.netWorthSyncedAt,
                        isPrivacyMasked = state.isPrivacyMasked,
                        isDarkTheme = isDarkTheme,
                        showThemeToggle = themeSwitchingEnabled,
                        onOpenSettings = onOpenSettings,
                        onOpenReports = onOpenReports,
                        onToggleTheme = {
                            val next = !isDarkTheme
                            haptics.toggle(next)
                            onToggleDarkTheme(next)
                        },
                        onTogglePrivacy = {
                            haptics.toggle(!state.isPrivacyMasked)
                            viewModel.togglePrivacyMask()
                        },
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

                        // 1. Primary Liquidity Hero Card (Pastel Mesh Gradient)
                        item {
                            StaggeredEntrance(index = 0, animate = animateEntrance) {
                                NetWorthBentoHero(
                                    state = state,
                                    snapshot = snap,
                                    animateOnMount = animateEntrance,
                                    onToggleGross = {
                                        haptics.lightTap()
                                        viewModel.toggleGrossNetWorth()
                                    },
                                    onSelectTimeframe = { tf ->
                                        haptics.mediumTap()
                                        viewModel.selectTimeframe(tf)
                                    },
                                )
                            }
                        }

                        // 2. Horizontal Multi-Card Wallet Strip
                        if (snap.summary.accounts.isNotEmpty()) {
                            item {
                                StaggeredEntrance(index = 1, animate = animateEntrance) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = "CARDS & ACCOUNTS",
                                                style = FinLabelSmall,
                                                color = colors.textSecondary,
                                            )
                                            Text(
                                                text = "Wealth",
                                                style = FinLabelSmall,
                                                color = colors.textPrimary,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable { onNavigate(Routes.WEALTH) }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            items(snap.summary.accounts, key = { it.id }) { acct ->
                                                WalletSourceCard(
                                                    account = acct,
                                                    totalAssets = snap.latestAssets,
                                                    isMasked = state.isPrivacyMasked,
                                                    animateOnMount = animateEntrance,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3. 12-Month Visual Spending Picture
                        item {
                            StaggeredEntrance(index = 2, animate = animateEntrance) {
                                BentoCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "12-MONTH SPENDING",
                                            style = FinLabelSmall,
                                            color = colors.textSecondary,
                                        )
                                        Text(
                                            text = "Analytics",
                                            style = FinLabelSmall,
                                            color = colors.textPrimary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { onNavigate(Routes.SPEND) }
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(FinSpacing.md))
                                    TwelveMonthBarChart(
                                        months = snap.summary.monthlySpend,
                                        isMasked = state.isPrivacyMasked,
                                        animateOnMount = animateEntrance,
                                    )
                                }
                            }
                        }

                        // 4. 2-Column Bento Summary Grid (Assets & Liabilities + Investments)
                        item {
                            StaggeredEntrance(index = 3, animate = animateEntrance) {
                                BentoSummaryGrid(
                                    snapshot = snap,
                                    isMasked = state.isPrivacyMasked,
                                    animateOnMount = animateEntrance,
                                    onOpenAssets = { onNavigate(Routes.WEALTH) },
                                )
                            }
                        }

                        if (snap.insights.isNotEmpty()) {
                            item {
                                StaggeredEntrance(index = 4, animate = animateEntrance) {
                                    InsightsBento(
                                        insights = snap.insights,
                                        isMasked = state.isPrivacyMasked,
                                        onAck = { id ->
                                            haptics.lightTap()
                                            viewModel.acknowledgeInsight(id)
                                        },
                                    )
                                }
                            }
                        }

                        // 5. Recent Activity Preview (Lightweight, borderless list)
                        if (snap.summary.recentTransactions.isNotEmpty()) {
                            item {
                                StaggeredEntrance(index = 4, animate = animateEntrance) {
                                    RecentActivityBento(
                                        snapshot = snap,
                                        isMasked = state.isPrivacyMasked,
                                        onSeeAll = { onNavigate(Routes.TRANSACTIONS) },
                                    )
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

@Composable
private fun DashboardTabletContent(
    state: DashboardUiState,
    adaptive: FinAdaptiveLayout,
    animateEntrance: Boolean,
    userName: String,
    isDarkTheme: Boolean,
    themeSwitchingEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onNavigate: (String) -> Unit,
    onOpenReports: () -> Unit,
    onToggleGross: () -> Unit,
    onSelectTimeframe: (com.finsure.mobile.core.util.NetWorthTimeframe) -> Unit,
    onTogglePrivacy: () -> Unit,
    onRetry: () -> Unit,
    onAckInsight: (String) -> Unit,
) {
    val colors = FinTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(adaptive.cardGap),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = adaptive.screenPadding, vertical = adaptive.screenPadding.coerceAtMost(24.dp)),
    ) {
        DashboardHeader(
            userName = userName,
            isRefreshing = state.isRefreshing,
            lastFetchedAtMillis = state.lastFetchedAtMillis,
            syncedAt = state.snapshot?.summary?.netWorthSyncedAt,
            isPrivacyMasked = state.isPrivacyMasked,
            isDarkTheme = isDarkTheme,
            showThemeToggle = themeSwitchingEnabled,
            onOpenSettings = onOpenSettings,
            onOpenReports = onOpenReports,
            onToggleTheme = { onToggleDarkTheme(!isDarkTheme) },
            onTogglePrivacy = onTogglePrivacy,
        )

        if (state.errorMessage != null) {
            ErrorBanner(message = state.errorMessage!!, onRetry = onRetry)
        }

        when {
            state.isInitialLoading && state.snapshot == null -> DashboardSkeleton()
            state.snapshot != null -> {
                val snap = state.snapshot!!
                if (adaptive.isExpandedPlus) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(adaptive.cardGap),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(adaptive.cardGap),
                            modifier = Modifier.weight(1.45f),
                        ) {
                            StaggeredEntrance(index = 0, animate = animateEntrance) {
                                NetWorthBentoHero(
                                    state = state,
                                    snapshot = snap,
                                    animateOnMount = animateEntrance,
                                    onToggleGross = onToggleGross,
                                    onSelectTimeframe = onSelectTimeframe,
                                )
                            }
                            StaggeredEntrance(index = 2, animate = animateEntrance) {
                                TabletSpendChartCard(
                                    snap = snap,
                                    isMasked = state.isPrivacyMasked,
                                    animateEntrance = animateEntrance,
                                    barHeight = adaptive.chartBarHeight,
                                    onOpenSpend = { onNavigate(Routes.SPEND) },
                                )
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(adaptive.cardGap),
                            modifier = Modifier.weight(1f),
                        ) {
                            if (snap.summary.accounts.isNotEmpty()) {
                                StaggeredEntrance(index = 1, animate = animateEntrance) {
                                    TabletAccountsSection(
                                        snap = snap,
                                        isMasked = state.isPrivacyMasked,
                                        animateEntrance = animateEntrance,
                                        onOpenWealth = { onNavigate(Routes.WEALTH) },
                                    )
                                }
                            }
                            StaggeredEntrance(index = 3, animate = animateEntrance) {
                                BentoSummaryGrid(
                                    snapshot = snap,
                                    isMasked = state.isPrivacyMasked,
                                    animateOnMount = animateEntrance,
                                    onOpenAssets = { onNavigate(Routes.WEALTH) },
                                )
                            }
                            if (snap.insights.isNotEmpty()) {
                                StaggeredEntrance(index = 4, animate = animateEntrance) {
                                    InsightsBento(
                                        insights = snap.insights,
                                        isMasked = state.isPrivacyMasked,
                                        onAck = onAckInsight,
                                    )
                                }
                            }
                            if (snap.summary.recentTransactions.isNotEmpty()) {
                                StaggeredEntrance(index = 5, animate = animateEntrance) {
                                    RecentActivityBento(
                                        snapshot = snap,
                                        isMasked = state.isPrivacyMasked,
                                        onSeeAll = { onNavigate(Routes.TRANSACTIONS) },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    StaggeredEntrance(index = 0, animate = animateEntrance) {
                        NetWorthBentoHero(
                            state = state,
                            snapshot = snap,
                            animateOnMount = animateEntrance,
                            onToggleGross = onToggleGross,
                            onSelectTimeframe = onSelectTimeframe,
                        )
                    }
                    if (snap.summary.accounts.isNotEmpty()) {
                        StaggeredEntrance(index = 1, animate = animateEntrance) {
                            TabletAccountsSection(
                                snap = snap,
                                isMasked = state.isPrivacyMasked,
                                animateEntrance = animateEntrance,
                                onOpenWealth = { onNavigate(Routes.WEALTH) },
                            )
                        }
                    }
                    StaggeredEntrance(index = 2, animate = animateEntrance) {
                        TabletSpendChartCard(
                            snap = snap,
                            isMasked = state.isPrivacyMasked,
                            animateEntrance = animateEntrance,
                            barHeight = adaptive.chartBarHeight,
                            onOpenSpend = { onNavigate(Routes.SPEND) },
                        )
                    }
                    StaggeredEntrance(index = 3, animate = animateEntrance) {
                        BentoSummaryGrid(
                            snapshot = snap,
                            isMasked = state.isPrivacyMasked,
                            animateOnMount = animateEntrance,
                            onOpenAssets = { onNavigate(Routes.WEALTH) },
                        )
                    }
                    if (snap.insights.isNotEmpty()) {
                        StaggeredEntrance(index = 4, animate = animateEntrance) {
                            InsightsBento(
                                insights = snap.insights,
                                isMasked = state.isPrivacyMasked,
                                onAck = onAckInsight,
                            )
                        }
                    }
                    if (snap.summary.recentTransactions.isNotEmpty()) {
                        StaggeredEntrance(index = 5, animate = animateEntrance) {
                            RecentActivityBento(
                                snapshot = snap,
                                isMasked = state.isPrivacyMasked,
                                onSeeAll = { onNavigate(Routes.TRANSACTIONS) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletAccountsSection(
    snap: DashboardSnapshot,
    isMasked: Boolean,
    animateEntrance: Boolean,
    onOpenWealth: () -> Unit,
) {
    val colors = FinTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("CARDS & ACCOUNTS", style = FinLabelSmall, color = colors.textSecondary)
            Text(
                text = "Wealth",
                style = FinLabelSmall,
                color = colors.textPrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenWealth)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        snap.summary.accounts.chunked(2).forEach { rowAccounts ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                rowAccounts.forEach { acct ->
                    WalletSourceCard(
                        account = acct,
                        totalAssets = snap.latestAssets,
                        isMasked = isMasked,
                        animateOnMount = animateEntrance,
                        fillWidth = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowAccounts.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TabletSpendChartCard(
    snap: DashboardSnapshot,
    isMasked: Boolean,
    animateEntrance: Boolean,
    barHeight: androidx.compose.ui.unit.Dp,
    onOpenSpend: () -> Unit,
) {
    val colors = FinTheme.colors
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("12-MONTH SPENDING", style = FinLabelSmall, color = colors.textSecondary)
            Text(
                text = "Analytics",
                style = FinLabelSmall,
                color = colors.textPrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenSpend)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Spacer(modifier = Modifier.height(FinSpacing.md))
        TwelveMonthBarChart(
            months = snap.summary.monthlySpend,
            isMasked = isMasked,
            animateOnMount = animateEntrance,
            barHeight = barHeight,
        )
    }
}

internal fun dashboardHeroLabel(scrubbedDate: String?): String {
    if (scrubbedDate.isNullOrBlank()) return "NET WORTH"
    return "NET WORTH \u00B7 ${CurrencyFormatter.formatShortDate(scrubbedDate)}"
}

internal fun dashboardGreeting(hour: Int, userName: String): String {
    val prefix = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Good night"
    }
    val firstName = userName.trim().substringBefore(" ")
    return if (firstName.isNotBlank()) "$prefix, $firstName" else prefix
}

@Composable
private fun DashboardHeader(
    userName: String,
    isRefreshing: Boolean,
    lastFetchedAtMillis: Long?,
    syncedAt: String?,
    isPrivacyMasked: Boolean,
    isDarkTheme: Boolean,
    showThemeToggle: Boolean,
    onOpenSettings: () -> Unit,
    onOpenReports: () -> Unit,
    onToggleTheme: () -> Unit,
    onTogglePrivacy: () -> Unit,
) {
    val colors = FinTheme.colors
    val (holdingsLabel, isStale) = CurrencyFormatter.formatRelativeSync(syncedAt)
    val hour = remember { LocalTime.now().hour }
    val dateLabel = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
    }
    val statusText = when {
        isRefreshing -> "$dateLabel \u00B7 Refreshing\u2026"
        lastFetchedAtMillis != null && isStale ->
            "$dateLabel \u00B7 Holdings ${holdingsLabel.removePrefix("Synced ").removePrefix("Updated ")}"
        else -> "$dateLabel \u00B7 $holdingsLabel"
    }
    val initial = userName.firstOrNull()?.uppercaseChar()?.toString() ?: "F"
    val greeting = remember(hour, userName) { dashboardGreeting(hour, userName) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = greeting,
                style = FinTitleLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = statusText,
                style = FinLabelSmall,
                color = when {
                    isRefreshing -> colors.brandPrimary
                    isStale -> colors.warning
                    else -> colors.textSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(FinSpacing.sm))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SubtleHeaderIcon(
                icon = Icons.Rounded.BarChart,
                contentDescription = "Reports",
                tint = colors.textSecondary,
                onClick = onOpenReports,
            )
            if (showThemeToggle) {
                SubtleHeaderIcon(
                    icon = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = if (isDarkTheme) "Switch to light mode" else "Switch to dark mode",
                    tint = colors.textSecondary,
                    onClick = onToggleTheme,
                )
            }
            SubtleHeaderIcon(
                icon = if (isPrivacyMasked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = if (isPrivacyMasked) "Show balances" else "Hide balances",
                tint = colors.textSecondary,
                onClick = onTogglePrivacy,
            )
            Surface(
                color = colors.surfacePrimary,
                shape = CircleShape,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenSettings),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(text = initial, style = FinTitleMedium, color = colors.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun SubtleHeaderIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    val colors = FinTheme.colors
    Surface(
        color = colors.surfacePrimary.copy(alpha = 0.72f),
        shape = CircleShape,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun NetWorthBentoHero(
    state: DashboardUiState,
    snapshot: DashboardSnapshot,
    animateOnMount: Boolean,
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
    val targetValue = scrubbedPoint?.let {
        if (state.showGrossNetWorth) it.netWorth else (it.netWorthOwn ?: it.netWorth)
    } ?: baseNetWorth

    var mounted by remember { mutableStateOf(!animateOnMount) }
    LaunchedEffect(Unit) { mounted = true }

    val animatedHeroValue by animateFloatAsState(
        targetValue = if (mounted) targetValue.toFloat() else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "heroCountUp",
    )
    val displayedHero = if (animateOnMount) animatedHeroValue.toDouble() else targetValue

    GradientHeroCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(FinSpacing.sm),
                ) {
                    Text(
                        text = dashboardHeroLabel(scrubbedPoint?.date),
                        style = FinLabelSmall,
                        color = colors.heroInk.copy(alpha = 0.72f),
                    )
                    if (hasCounterparty) {
                        Surface(
                            color = colors.heroInk.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onToggleGross),
                        ) {
                            Text(
                                text = if (state.showGrossNetWorth) "Gross" else "Own",
                                style = FinLabelSmall,
                                color = colors.heroInk,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                if (state.periodDeltaPercent != null) {
                    Surface(
                        color = colors.heroInk.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = CurrencyFormatter.formatPercent(state.periodDeltaPercent!!),
                            style = FinLabelSmall,
                            color = colors.heroInk,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .privacyBlur(state.isPrivacyMasked, blurRadius = 6.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            FinAmountText(
                amount = displayedHero,
                isMasked = state.isPrivacyMasked,
                style = FinDisplayHero,
                color = colors.heroInk,
            )

            if (state.periodDeltaAmount != null) {
                val isUp = state.periodDeltaAmount!! >= 0.0
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isUp) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = if (isUp) colors.gain else colors.loss,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${CurrencyFormatter.formatInr(state.periodDeltaAmount!!, showPlusSign = true)} (${state.selectedTimeframe.label})",
                        style = FinBodyMedium,
                        color = colors.heroInk.copy(alpha = 0.72f),
                        modifier = Modifier.privacyBlur(state.isPrivacyMasked, blurRadius = 7.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(FinSpacing.md))

            val syncedAt = summary.netWorthSyncedAt
            val isStale = remember(syncedAt) {
                CurrencyFormatter.formatRelativeSync(syncedAt).second
            }
            val periodDelta = state.periodDeltaAmount ?: 0.0
            val isFlat = state.periodDeltaAmount == null || kotlin.math.abs(periodDelta) < 0.01
            NetWorthSparkline(
                points = state.filteredHistory,
                useGross = state.showGrossNetWorth,
                isPositive = periodDelta >= 0.0,
                isMasked = state.isPrivacyMasked,
                isStale = isStale || isFlat,
                onScrubPoint = { scrubbedPoint = it },
            )

            Spacer(modifier = Modifier.height(FinSpacing.sm))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.heroInk.copy(alpha = 0.08f))
                    .padding(4.dp),
            ) {
                NetWorthTimeframe.entries.forEach { tf ->
                    val selected = tf == state.selectedTimeframe
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) colors.heroInk else Color.Transparent)
                            .clickable { onSelectTimeframe(tf) },
                    ) {
                        Text(
                            text = tf.label,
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
private fun BentoSummaryGrid(
    snapshot: DashboardSnapshot,
    isMasked: Boolean,
    animateOnMount: Boolean,
    onOpenAssets: () -> Unit,
) {
    val colors = FinTheme.colors
    val assets = snapshot.latestAssets
    val liabilities = snapshot.latestLiabilities
    val assetRatio = if (assets + liabilities > 0.0) {
        (assets / (assets + liabilities)).toFloat()
    } else {
        1f
    }
    val portfolio = snapshot.portfolio
    val investShare = if (assets > 0.0) (portfolio.totalCurrent / assets).toFloat() else 0f

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Left Bento: Assets vs Liabilities
        BentoCard(
            cornerRadius = 22.dp,
            modifier = Modifier
                .weight(1f)
                .tactilePress()
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onOpenAssets),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("ASSETS", style = FinLabelSmall, color = colors.textSecondary)
                ProgressRing(
                    progress = assetRatio,
                    color = colors.gain,
                    trackColor = colors.loss.copy(alpha = 0.35f),
                    size = 34.dp,
                    strokeWidth = 4.dp,
                    animateOnMount = animateOnMount,
                )
            }
            Spacer(modifier = Modifier.height(FinSpacing.md))
            FinAmountText(
                amount = assets,
                isMasked = isMasked,
                style = FinTitleMedium,
                color = colors.textPrimary,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Debt: ${CurrencyFormatter.formatInr(liabilities)}",
                style = FinBodyMedium,
                color = if (liabilities > 0.0) colors.loss else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.privacyBlur(isMasked, blurRadius = 7.dp),
            )
        }

        // Right Bento: Investments
        BentoCard(
            cornerRadius = 22.dp,
            modifier = Modifier
                .weight(1f)
                .tactilePress()
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onOpenAssets),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("INVESTMENTS", style = FinLabelSmall, color = colors.textSecondary)
                ProgressRing(
                    progress = investShare,
                    color = colors.brandPrimary,
                    trackColor = colors.chartMutedBar,
                    size = 34.dp,
                    strokeWidth = 4.dp,
                    animateOnMount = animateOnMount,
                )
            }
            Spacer(modifier = Modifier.height(FinSpacing.md))
            FinAmountText(
                amount = portfolio.totalCurrent,
                isMasked = isMasked,
                style = FinTitleMedium,
                color = colors.textPrimary,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(4.dp))
            val pnlText = if (portfolio.totalInvested > 0.0) {
                "P&L: ${CurrencyFormatter.formatPercent(portfolio.totalPnlPct)}"
            } else {
                "${portfolio.byType.size} asset classes"
            }
            val shouldBlurPnl = isMasked && portfolio.totalInvested > 0.0
            Text(
                text = pnlText,
                style = FinBodyMedium,
                color = when {
                    portfolio.totalInvested <= 0.0 -> colors.textSecondary
                    portfolio.totalPnl >= 0.0 -> colors.gain
                    else -> colors.loss
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.privacyBlur(shouldBlurPnl, blurRadius = 7.dp),
            )
        }
    }
}

@Composable
private fun RecentActivityBento(
    snapshot: DashboardSnapshot,
    isMasked: Boolean,
    onSeeAll: () -> Unit,
) {
    val colors = FinTheme.colors
    val recent = snapshot.summary.recentTransactions.take(4)

    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("RECENT ACTIVITY", style = FinLabelSmall, color = colors.textSecondary)
            Text(
                text = "See all",
                style = FinLabelSmall,
                color = colors.textPrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onSeeAll)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Spacer(modifier = Modifier.height(FinSpacing.sm))

        recent.forEach { txn ->
            val isCredit = txn.amount > 0.0
            val flow = txnFlowStyle(txn.txnType, isCredit)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(flow.tint.copy(alpha = 0.16f)),
                ) {
                    Icon(
                        imageVector = flow.icon,
                        contentDescription = flow.label,
                        tint = flow.tint,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(FinSpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = txn.displayName,
                        style = FinBodyLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(
                            CurrencyFormatter.formatShortDate(txn.txnDate),
                            txn.effectiveCategory,
                        ).joinToString(" \u00B7 "),
                        style = FinBodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                FinAmountText(
                    amount = txn.amount,
                    isMasked = isMasked,
                    style = FinBodyLarge,
                    showPlusSign = isCredit,
                    color = if (txn.isExcludedFromSpend) flow.tint else if (isCredit) colors.gain else colors.loss,
                )
            }
        }
    }
}

@Composable
private fun InsightsBento(
    insights: List<InsightDto>,
    isMasked: Boolean,
    onAck: (String) -> Unit,
) {
    val colors = FinTheme.colors
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Text("INSIGHTS", style = FinLabelSmall, color = colors.textSecondary)
        Spacer(modifier = Modifier.height(FinSpacing.sm))
        insights.take(5).forEach { insight ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        maskInsightCopy(insight.title, isMasked),
                        style = FinBodyLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.privacyMaskText(isMasked, spokenWhenMasked = "Insight hidden"),
                    )
                    Text(
                        maskInsightCopy(insight.body, isMasked),
                        style = FinBodyMedium,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.privacyMaskText(isMasked, spokenWhenMasked = "Insight hidden"),
                    )
                }
                TextButton(onClick = { onAck(insight.id) }) {
                    Text("Ack", style = FinLabelSmall, color = colors.brandPrimary)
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
        shape = RoundedCornerShape(16.dp),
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
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FinShimmerBox(modifier = Modifier.fillMaxWidth().height(230.dp), cornerRadius = 26.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FinShimmerBox(modifier = Modifier.weight(1f).height(126.dp), cornerRadius = 22.dp)
            FinShimmerBox(modifier = Modifier.weight(1f).height(126.dp), cornerRadius = 22.dp)
        }
        FinShimmerBox(modifier = Modifier.fillMaxWidth().height(200.dp), cornerRadius = 24.dp)
    }
}
