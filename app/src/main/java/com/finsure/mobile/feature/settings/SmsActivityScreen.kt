package com.finsure.mobile.feature.settings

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.designsystem.BentoCard
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.designsystem.TactilePullToRefreshBox
import com.finsure.mobile.data.model.IngestEventDto

private enum class SmsActivityFilter(val label: String) {
    ALL("All"),
    PARSED("Parsed"),
    SKIPPED("Skipped"),
    ERRORS("Errors"),
}

@Composable
fun SmsActivityScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val colors = FinTheme.colors
    val adaptive = com.finsure.mobile.core.adaptive.LocalFinAdaptive.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(SmsActivityFilter.ALL) }
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadSmsActivity()
    }

    val events = state.smsEvents
    val parsedCount = events.count { it.status in listOf("parsed", "ok", "inserted", "merged", "duplicate") }
    val skippedCount = events.count { it.status == "skipped" }
    val errorCount = events.count { it.status in listOf("error", "unresolved_account") }

    val filtered = when (filter) {
        SmsActivityFilter.ALL -> events
        SmsActivityFilter.PARSED -> events.filter { it.status in listOf("parsed", "ok", "inserted", "merged", "duplicate") }
        SmsActivityFilter.SKIPPED -> events.filter { it.status == "skipped" }
        SmsActivityFilter.ERRORS -> events.filter { it.status in listOf("error", "unresolved_account") }
    }

    TactilePullToRefreshBox(
        isRefreshing = state.isLoadingSmsActivity,
        onRefresh = { viewModel.loadSmsActivity() },
        modifier = Modifier.background(colors.bgCanvas),
    ) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgCanvas),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = adaptive.screenPadding,
                    end = adaptive.screenPadding,
                    top = FinSpacing.md,
                    bottom = adaptive.bottomContentPadding.coerceAtLeast(32.dp),
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = adaptive.formMaxWidth)
                    .navigationBarsPadding(),
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.textPrimary,
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SMS Activity Log", style = FinTitleLarge, color = colors.textPrimary)
                            Text(
                                "Tap any row to inspect the full message",
                                style = FinLabelSmall,
                                color = colors.textSecondary,
                            )
                        }
                        if (state.isLoadingSmsActivity) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .size(20.dp),
                            )
                        } else {
                            IconButton(onClick = { viewModel.loadSmsActivity() }) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh",
                                    tint = colors.textPrimary,
                                )
                            }
                        }
                    }
                }

                if (state.feedbackMessage != null || state.errorMessage != null) {
                    item {
                        val isError = state.errorMessage != null
                        Surface(
                            color = if (isError) colors.lossSubtle else colors.gainSubtle,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = FinSpacing.md, vertical = FinSpacing.sm),
                            ) {
                                Text(
                                    text = state.errorMessage ?: state.feedbackMessage.orEmpty(),
                                    style = FinBodyMedium,
                                    color = if (isError) colors.loss else colors.gain,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = viewModel::clearFeedback) {
                                    Text("Dismiss", style = FinLabelSmall)
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StatMiniCard("Total", events.size.toString(), colors.textPrimary, Modifier.weight(1f))
                        StatMiniCard("Parsed", parsedCount.toString(), colors.gain, Modifier.weight(1f))
                        StatMiniCard("Skipped", skippedCount.toString(), colors.textSecondary, Modifier.weight(1f))
                        StatMiniCard("Errors", errorCount.toString(), if (errorCount > 0) colors.loss else colors.textMuted, Modifier.weight(1f))
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SmsActivityFilter.entries) { f ->
                            val selected = filter == f
                            Surface(
                                color = if (selected) colors.textPrimary else colors.surfacePrimary,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { filter = f },
                            ) {
                                Text(
                                    text = f.label,
                                    style = FinLabelSmall,
                                    color = if (selected) colors.bgCanvas else colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty() && !state.isLoadingSmsActivity) {
                    item {
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = FinSpacing.lg),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sms,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(32.dp),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (events.isEmpty()) "No SMS ingest events yet." else "No events match this filter.",
                                    style = FinBodyMedium,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { ev ->
                        SmsActivityEventCard(
                            event = ev,
                            expanded = expandedId == ev.id,
                            onToggle = { expandedId = if (expandedId == ev.id) null else ev.id },
                            onRetry = { viewModel.retrySmsEvent(ev.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    Surface(
        color = colors.surfacePrimary,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, style = FinLabelSmall, color = colors.textMuted)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, style = FinTitleMedium, color = valueColor)
        }
    }
}

@Composable
private fun SmsActivityEventCard(
    event: IngestEventDto,
    expanded: Boolean,
    onToggle: () -> Unit,
    onRetry: () -> Unit,
) {
    val colors = FinTheme.colors
    val statusColor = when (event.status) {
        "parsed", "ok", "inserted", "merged", "duplicate" -> colors.gain
        "error", "unresolved_account" -> colors.loss
        else -> colors.textSecondary
    }
    val canRetry = event.status in listOf("skipped", "unresolved_account", "error")

    BentoCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = event.sender.ifBlank { "SMS" },
                style = FinBodyLarge,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Surface(
                color = statusColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = event.status.ifBlank { "unknown" },
                    style = FinLabelSmall,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        if (!event.receivedAt.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = event.receivedAt.replace('T', ' ').take(19),
                style = FinLabelSmall,
                color = colors.textMuted,
            )
        }

        if (!event.reason.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = event.reason,
                style = FinBodyMedium,
                color = if (event.status in listOf("error", "unresolved_account")) colors.loss else colors.textSecondary,
            )
        }

        val bodyText = event.rawBody.orEmpty().trim()
        if (bodyText.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = colors.bgCanvas,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (expanded) bodyText else bodyText.take(140) + if (bodyText.length > 140) "…" else "",
                    style = FinBodyMedium.copy(fontFamily = FontFamily.Monospace),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }

        if (canRetry || bodyText.length > 140) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (bodyText.length > 140) {
                    Text(
                        text = if (expanded) "Show less" else "Show full message",
                        style = FinLabelSmall,
                        color = colors.textMuted,
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                if (canRetry) {
                    TextButton(onClick = onRetry) {
                        Text("Retry", style = FinLabelSmall, color = colors.textPrimary)
                    }
                }
            }
        }
    }
}
