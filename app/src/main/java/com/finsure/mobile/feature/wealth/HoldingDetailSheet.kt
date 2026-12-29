package com.finsure.mobile.feature.wealth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.designsystem.FinAmountText
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleLarge
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.designsystem.privacyBlur
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.InvestmentHoldingDto
import com.finsure.mobile.core.adaptive.AdaptiveSheet

@Composable
fun InvestmentHoldingSheet(
    holding: InvestmentHoldingDto,
    isMasked: Boolean,
    onDismiss: () -> Unit,
) {
    AdaptiveSheet(onDismissRequest = onDismiss) {
        InvestmentHoldingContent(
            holding = holding,
            isMasked = isMasked,
            onDismiss = onDismiss,
            modifier = Modifier.navigationBarsPadding(),
        )
    }
}

@Composable
fun InvestmentHoldingContent(
    holding: InvestmentHoldingDto,
    isMasked: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(FinSpacing.sm),
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FinSpacing.xl)
            .padding(bottom = FinSpacing.xl),
    ) {
            SheetHeader(
                title = holding.tradingSymbol?.takeIf { it.isNotBlank() } ?: holding.nickname,
                subtitle = listOfNotNull(
                    holding.nickname,
                    holding.subtype,
                    holding.broker,
                ).filter { it.isNotBlank() }.distinct().joinToString(" · "),
                onDismiss = onDismiss,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("CURRENT VALUE", style = FinLabelSmall, color = colors.textSecondary)
                    FinAmountText(
                        amount = holding.currentValue ?: holding.investedValue,
                        isMasked = isMasked,
                        style = FinTitleMedium,
                        color = colors.textPrimary,
                    )
                }
                if (holding.pnl != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("P&L", style = FinLabelSmall, color = colors.textSecondary)
                        Text(
                            text = CurrencyFormatter.formatPercent(holding.pnlPct ?: 0.0),
                            style = FinTitleMedium,
                            color = if (holding.pnl >= 0.0) colors.gain else colors.loss,
                            modifier = Modifier.privacyBlur(isMasked),
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

            DetailRow("Quantity", formatQty(holding.quantity))
            DetailRow(
                "Avg price",
                CurrencyFormatter.formatInr(holding.averagePrice, showDecimals = true),
                isMasked = isMasked,
            )
            DetailRow(
                "Invested",
                CurrencyFormatter.formatInr(holding.investedValue, showDecimals = true),
                isMasked = isMasked,
            )
            holding.currentValue?.let {
                DetailRow("Value", CurrencyFormatter.formatInr(it, showDecimals = true), isMasked = isMasked)
            }
            holding.pnl?.let {
                DetailRow(
                    "P&L",
                    CurrencyFormatter.formatInr(it, showDecimals = true, showPlusSign = true),
                    isMasked = isMasked,
                )
            }
            holding.isin?.takeIf { it.isNotBlank() }?.let { DetailRow("ISIN", it) }
            DetailRow("As of", CurrencyFormatter.formatShortDate(holding.balanceAsOf))
    }
}

@Composable
fun AccountDetailSheet(
    holding: HoldingDto,
    isMasked: Boolean,
    onDismiss: () -> Unit,
) {
    AdaptiveSheet(onDismissRequest = onDismiss) {
        AccountDetailContent(
            holding = holding,
            isMasked = isMasked,
            onDismiss = onDismiss,
            modifier = Modifier.navigationBarsPadding(),
        )
    }
}

@Composable
fun AccountDetailContent(
    holding: HoldingDto,
    isMasked: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(FinSpacing.sm),
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FinSpacing.xl)
            .padding(bottom = FinSpacing.xl),
    ) {
            SheetHeader(
                title = holding.nickname,
                subtitle = listOfNotNull(holding.institution, holding.displayType.uppercase())
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                onDismiss = onDismiss,
            )

            Text("BALANCE", style = FinLabelSmall, color = colors.textSecondary)
            FinAmountText(
                amount = if (holding.isAsset) holding.balance else -kotlin.math.abs(holding.balance),
                isMasked = isMasked,
                style = FinTitleLarge,
                color = if (holding.isAsset) colors.textPrimary else colors.loss,
            )
            Text(
                text = "As of ${CurrencyFormatter.formatShortDate(holding.balanceAsOf).ifBlank { "—" }}",
                style = FinBodyMedium,
                color = colors.textSecondary,
            )

            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

            DetailRow("Type", holding.displayType.replaceFirstChar { it.uppercase() })
            holding.institution?.let { DetailRow("Institution", it) }
            holding.mask?.let { DetailRow("Account", it) }
            holding.ifscCode?.takeIf { it.isNotBlank() }?.let { DetailRow("IFSC", it) }
            holding.creditLimit?.let {
                DetailRow("Credit limit", CurrencyFormatter.formatInr(it), isMasked = isMasked)
            }
            holding.statementDay?.let { DetailRow("Statement day", "$it") }
            holding.dueDaysAfterStatement?.let { DetailRow("Due after statement", "$it days") }
            holding.investedValue?.let {
                DetailRow("Invested", CurrencyFormatter.formatInr(it, showDecimals = true), isMasked = isMasked)
            }
            holding.currency.takeIf { it != "INR" }?.let { DetailRow("Currency", it) }
    }
}

@Composable
private fun SheetHeader(title: String, subtitle: String, onDismiss: () -> Unit) {
    val colors = FinTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = FinTitleLarge,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = FinBodyMedium, color = colors.textSecondary)
            }
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.textSecondary)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, isMasked: Boolean = false) {
    val colors = FinTheme.colors
    if (value.isBlank()) return
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = FinBodyMedium, color = colors.textSecondary, modifier = Modifier.width(130.dp))
        Text(
            value,
            style = FinBodyMedium,
            color = colors.textPrimary,
            modifier = Modifier
                .weight(1f)
                .then(
                    if (isMasked) {
                        Modifier
                            .privacyBlur(true)
                            .clearAndSetSemantics { contentDescription = "Amount hidden" }
                    } else {
                        Modifier
                    }
                ),
        )
    }
}

private fun formatQty(quantity: Double): String =
    if (quantity == quantity.toLong().toDouble()) quantity.toLong().toString()
    else String.format(java.util.Locale.US, "%.4f", quantity)
