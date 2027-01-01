package com.finsure.mobile.feature.bills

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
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
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.designsystem.privacyBlur
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.core.util.RefreshOnResume
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun BillsCalendarScreen(
    onBack: () -> Unit,
    viewModel: BillsCalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isMasked by viewModel.isPrivacyMasked.collectAsStateWithLifecycle()
    val colors = FinTheme.colors
    val adaptive = LocalFinAdaptive.current
    val clipboard = LocalClipboardManager.current

    var label by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var cadence by remember { mutableStateOf("monthly") }
    var nextDate by remember { mutableStateOf("") }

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
                    Text("Bills Calendar", style = FinTitleLarge, color = colors.textPrimary)
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(onClick = viewModel::previousMonth) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = colors.textPrimary)
                    }
                    Text(
                        state.month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)),
                        style = FinBodyMedium,
                        color = colors.textPrimary,
                    )
                    IconButton(onClick = viewModel::nextMonth, enabled = state.canGoNext) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month", tint = colors.textPrimary)
                    }
                }
            }

            state.error?.let { item { Text(it, color = colors.loss, style = FinBodyMedium) } }
            state.message?.let { item { Text(it, color = colors.gain, style = FinBodyMedium) } }

            item {
                BentoCard(Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(FinSpacing.md)) {
                        Column(Modifier.weight(1f)) {
                            Text("BILLS DUE", style = FinLabelSmall, color = colors.textSecondary)
                            FinAmountText(
                                amount = state.billTotal,
                                isMasked = isMasked,
                                style = FinBodyMedium,
                                color = colors.textPrimary,
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text("PAYCHECKS", style = FinLabelSmall, color = colors.textSecondary)
                            FinAmountText(
                                amount = state.incomeTotal,
                                isMasked = isMasked,
                                style = FinBodyMedium,
                                color = colors.gain,
                            )
                        }
                    }
                }
            }

            if (state.grouped.isEmpty() && !state.isLoading) {
                item {
                    Text(
                        "Nothing scheduled this month.",
                        style = FinBodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = FinSpacing.md),
                    )
                }
            }

            state.grouped.forEach { (date, events) ->
                item(key = "day_$date") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            CurrencyFormatter.formatShortDate(date),
                            style = FinLabelSmall,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        events.forEach { ev ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.surfacePrimary, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = if (ev.type == "paycheck") "+ ${ev.title}" else ev.title,
                                        style = FinBodyMedium,
                                        color = if (ev.type == "paycheck") colors.gain else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            ev.status.replace('_', ' '),
                                            ev.installmentTotal?.let { "installment ${ev.installmentNo ?: 1}/$it" },
                                        ).joinToString(" · "),
                                        style = FinLabelSmall,
                                        color = colors.textSecondary,
                                    )
                                }
                                Text(
                                    CurrencyFormatter.formatInr(ev.amount),
                                    style = FinBodyMedium,
                                    color = if (ev.type == "paycheck") colors.gain else colors.textPrimary,
                                    modifier = Modifier.privacyBlur(isMasked),
                                )
                            }
                        }
                    }
                }
            }

            item {
                BentoCard(Modifier.fillMaxWidth()) {
                    Text("PAYCHECK SCHEDULES", style = FinLabelSmall, color = colors.textSecondary)
                    Spacer(Modifier.height(4.dp))
                    state.paychecks.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.label, style = FinBodyMedium, color = colors.textPrimary)
                                Text(
                                    "${p.cadence} · next ${p.nextDate}",
                                    style = FinLabelSmall,
                                    color = colors.textSecondary,
                                )
                            }
                            Text(CurrencyFormatter.formatInr(p.amount), style = FinBodyMedium, color = colors.textPrimary)
                            TextButton(onClick = { viewModel.deletePaycheck(p.id) }, enabled = !state.busy) {
                                Text("Remove", color = colors.loss)
                            }
                        }
                    }
                    OutlinedTextField(
                        label,
                        { label = it },
                        label = { Text("Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        amount,
                        { amount = it },
                        label = { Text("Amount (₹)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("monthly" to "Monthly", "biweekly" to "Biweekly", "weekly" to "Weekly").forEach { (v, l) ->
                            FilterChip(
                                selected = cadence == v,
                                onClick = { cadence = v },
                                label = { Text(l) },
                            )
                        }
                    }
                    OutlinedTextField(
                        nextDate,
                        { nextDate = it },
                        label = { Text("Next date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            viewModel.addPaycheck(label, amount.toDoubleOrNull() ?: 0.0, cadence, nextDate)
                            label = ""
                            amount = ""
                            nextDate = ""
                        },
                        enabled = label.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0 &&
                            nextDate.isNotBlank() && !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Add paycheck") }
                }
            }

            item {
                BentoCard(Modifier.fillMaxWidth()) {
                    Text("CALENDAR FEED (ICS)", style = FinLabelSmall, color = colors.textSecondary)
                    Spacer(Modifier.height(4.dp))
                    val url = state.feed?.url
                    if (url.isNullOrBlank()) {
                        Text("No active calendar feed yet.", style = FinLabelSmall, color = colors.textSecondary)
                    } else {
                        Text(url, style = FinBodyMedium, color = colors.textPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = viewModel::rotateFeed, enabled = !state.busy) {
                            Text(if (url.isNullOrBlank()) "Create feed" else "Rotate URL")
                        }
                        if (!url.isNullOrBlank()) {
                            TextButton(onClick = {
                                clipboard.setText(AnnotatedString(url))
                                viewModel.noteMessage("Calendar URL copied")
                            }) { Text("Copy") }
                            TextButton(onClick = viewModel::revokeFeed, enabled = !state.busy) {
                                Text("Revoke", color = colors.loss)
                            }
                        }
                    }
                }
            }
        }
    }
}
