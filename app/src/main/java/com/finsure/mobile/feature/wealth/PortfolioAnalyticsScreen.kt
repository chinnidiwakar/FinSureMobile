package com.finsure.mobile.feature.wealth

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsure.mobile.core.adaptive.LocalFinAdaptive
import com.finsure.mobile.core.designsystem.BentoCard
import com.finsure.mobile.core.designsystem.FinAmountText
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.core.designsystem.privacyBlur
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.core.util.RefreshOnResume

private val ANALYTICS_PERIODS = listOf("1M", "3M", "6M", "1Y", "3Y", "ALL")

internal fun analyticsPercent(value: Double?, suffix: String = "%"): String =
    value?.let { String.format(java.util.Locale.US, "%.2f%s", it, suffix) } ?: "—"

@Composable
fun PortfolioAnalyticsScreen(
    onBack: () -> Unit,
    viewModel: PortfolioAnalyticsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isMasked by viewModel.isPrivacyMasked.collectAsStateWithLifecycle()
    val colors = FinTheme.colors
    val adaptive = LocalFinAdaptive.current
    val allocation = state.allocation
    val targetInputs = remember(allocation) {
        mutableStateMapOf<String, String>().apply {
            allocation?.buckets?.forEach { bucket ->
                put(bucket.bucket, bucket.targetPct?.let { analyticsPercent(it, "") } ?: "")
            }
        }
    }

    RefreshOnResume { viewModel.refresh() }

    Box(
        modifier = Modifier.fillMaxSize().background(colors.bgCanvas),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            contentPadding = PaddingValues(adaptive.screenPadding, FinSpacing.md, adaptive.screenPadding, 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().widthIn(max = adaptive.formMaxWidth).navigationBarsPadding(),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                    }
                    Text("Portfolio Analytics", style = FinTitleLarge, color = colors.textPrimary)
                }
            }
            state.error?.let { item { Text(it, color = colors.loss, style = FinBodyMedium) } }
            state.message?.let { item { Text(it, color = colors.gain, style = FinBodyMedium) } }

            state.performance?.let { perf ->
                item {
                    BentoCard(Modifier.fillMaxWidth()) {
                        Text("PERFORMANCE", style = FinLabelSmall, color = colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ANALYTICS_PERIODS.forEach { p ->
                                FilterChip(
                                    selected = state.period == p,
                                    onClick = { viewModel.setPeriod(p) },
                                    label = { Text(p) },
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(FinSpacing.md)) {
                            Column(Modifier.weight(1f)) {
                                Text("TWR", style = FinLabelSmall, color = colors.textSecondary)
                                Text(analyticsPercent(perf.twrPct), style = FinBodyMedium, color = colors.textPrimary)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("VOLATILITY", style = FinLabelSmall, color = colors.textSecondary)
                                Text(analyticsPercent(perf.risk.volatilityPct), style = FinBodyMedium, color = colors.textPrimary)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("MAX DD", style = FinLabelSmall, color = colors.textSecondary)
                                Text(analyticsPercent(perf.risk.maxDrawdownPct), style = FinBodyMedium, color = colors.textPrimary)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Sharpe ${analyticsPercent(perf.risk.sharpe, "")} · Sortino ${analyticsPercent(perf.risk.sortino, "")} · ${perf.risk.observations} snapshots",
                            style = FinLabelSmall,
                            color = colors.textSecondary,
                        )
                        perf.coverage.notes.forEach { note ->
                            Text(note, style = FinLabelSmall, color = colors.textMuted)
                        }
                        if (perf.xirr.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text("XIRR BY HOLDING", style = FinLabelSmall, color = colors.textSecondary)
                            perf.xirr.forEach { row ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(row.nickname, style = FinBodyMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            row.reason ?: when (row.basis) {
                                                "gold_lots" -> "computed from purchase lots"
                                                "nps_reported" -> "reported by statement"
                                                else -> ""
                                            },
                                            style = FinLabelSmall,
                                            color = colors.textSecondary,
                                        )
                                    }
                                    Text(
                                        row.xirrPct?.let { analyticsPercent(it) } ?: "—",
                                        style = FinBodyMedium,
                                        color = colors.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            state.xray?.let { xray ->
                item {
                    BentoCard(Modifier.fillMaxWidth()) {
                        Text("X-RAY", style = FinLabelSmall, color = colors.textSecondary)
                        xray.checks.forEach { check ->
                            Column(Modifier.padding(vertical = 4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(check.title, style = FinBodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    Text(
                                        check.status.uppercase(),
                                        style = FinLabelSmall,
                                        color = when (check.status) {
                                            "ok" -> colors.gain
                                            "warn" -> colors.warning
                                            else -> colors.loss
                                        },
                                    )
                                }
                                Text(check.value, style = FinLabelSmall, color = colors.textPrimary)
                                Text(check.detail, style = FinLabelSmall, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }

            allocation?.let { alloc ->
                item {
                    BentoCard(Modifier.fillMaxWidth()) {
                        Text("ALLOCATION & DRIFT", style = FinLabelSmall, color = colors.textSecondary)
                        Spacer(Modifier.height(4.dp))
                        FinAmountText(
                            amount = alloc.totalValue,
                            isMasked = isMasked,
                            style = FinBodyMedium,
                            color = colors.textPrimary,
                        )
                        alloc.buckets.forEach { bucket ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.weight(1f)) {
                                    Text(bucket.label, style = FinBodyMedium, color = colors.textPrimary)
                                    Text(
                                        "${analyticsPercent(bucket.currentPct)} · target ${bucket.targetPct?.let { analyticsPercent(it) } ?: "—"} · ${bucket.status.replace('_', ' ')}",
                                        style = FinLabelSmall,
                                        color = colors.textSecondary,
                                    )
                                }
                                OutlinedTextField(
                                    targetInputs[bucket.bucket].orEmpty(),
                                    { targetInputs[bucket.bucket] = it },
                                    label = { Text("Target %") },
                                    singleLine = true,
                                    modifier = Modifier.widthIn(max = 96.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                viewModel.saveTargets(targetInputs.mapValues { it.value.toDoubleOrNull() })
                            },
                            enabled = !state.busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Save targets") }
                        if (alloc.targetsSet && alloc.rebalancePlan.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text("REBALANCE PLAN", style = FinLabelSmall, color = colors.textSecondary)
                            alloc.rebalancePlan.forEach { action ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(action.bucket, style = FinBodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    Text(
                                        if (action.action == "hold") "hold" else "${action.action} ${CurrencyFormatter.formatInr(action.amountInr)}",
                                        style = FinBodyMedium,
                                        color = if (action.action == "buy") colors.gain else if (action.action == "sell") colors.loss else colors.textSecondary,
                                        modifier = Modifier.privacyBlur(isMasked),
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
