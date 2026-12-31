package com.finsure.mobile.feature.accounts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.designsystem.FinAmountText
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.designsystem.FinTitleMedium
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.SparklinePointDto
import com.finsure.mobile.core.adaptive.AdaptiveSheet

@Composable
fun HoldingActionsSheet(
    holding: HoldingDto,
    isMasked: Boolean,
    isBusy: Boolean,
    sparkline: List<SparklinePointDto> = emptyList(),
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onUpdateBalance: () -> Unit,
    onAutoValue: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit,
) {
    AdaptiveSheet(onDismissRequest = onDismiss) {
        HoldingActionsContent(
            holding = holding,
            isMasked = isMasked,
            isBusy = isBusy,
            sparkline = sparkline,
            onDismiss = onDismiss,
            onEdit = onEdit,
            onUpdateBalance = onUpdateBalance,
            onAutoValue = onAutoValue,
            onToggleActive = onToggleActive,
            onDelete = onDelete,
            modifier = Modifier.navigationBarsPadding(),
        )
    }
}

@Composable
fun HoldingActionsContent(
    holding: HoldingDto,
    isMasked: Boolean,
    isBusy: Boolean,
    sparkline: List<SparklinePointDto> = emptyList(),
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onUpdateBalance: () -> Unit,
    onAutoValue: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    val canAutoValue = (holding.holdingType == "gold" && holding.quantityGrams != null) ||
        holding.holdingType in setOf("stock", "etf", "mutual_fund", "crypto", "nps")

    Column(
        verticalArrangement = Arrangement.spacedBy(FinSpacing.sm),
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FinSpacing.xl)
            .padding(bottom = FinSpacing.xl),
    ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(holding.nickname, style = FinTitleMedium, color = colors.textPrimary)
                    Text(
                        text = listOfNotNull(
                            holding.institution,
                            holding.mask,
                            holding.displayType.uppercase(),
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                        style = FinBodyMedium,
                        color = colors.textSecondary,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.textSecondary)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("BALANCE", style = FinLabelSmall, color = colors.textSecondary)
                    FinAmountText(
                        amount = if (holding.isAsset) holding.balance else -kotlin.math.abs(holding.balance),
                        isMasked = isMasked,
                        style = FinTitleMedium,
                        color = if (holding.isAsset) colors.textPrimary else colors.loss,
                    )
                }
                Text(
                    text = "As of ${CurrencyFormatter.formatShortDate(holding.balanceAsOf).ifBlank { "—" }}",
                    style = FinLabelSmall,
                    color = colors.textMuted,
                )
            }

            if (!holding.isActive) {
                Text("Inactive — hidden from summaries", style = FinLabelSmall, color = colors.warning)
            }

            if (sparkline.size >= 2) {
                Text("90-DAY BALANCE", style = FinLabelSmall, color = colors.textSecondary)
                HoldingSparkline(
                    points = sparkline,
                    color = if (holding.isAsset) colors.brandPrimary else colors.loss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                )
            }

            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

            ActionRow(
                icon = Icons.Rounded.AccountBalanceWallet,
                label = "Update balance",
                tint = colors.textPrimary,
                enabled = !isBusy,
                onClick = onUpdateBalance,
            )
            ActionRow(
                icon = Icons.Rounded.Edit,
                label = "Edit details",
                tint = colors.textPrimary,
                enabled = !isBusy,
                onClick = onEdit,
            )
            if (canAutoValue) {
                ActionRow(
                    icon = Icons.Rounded.Refresh,
                    label = if (holding.holdingType == "gold") "Use today's metal price" else "Refresh live price",
                    tint = colors.textPrimary,
                    enabled = !isBusy,
                    onClick = onAutoValue,
                )
            }
            ActionRow(
                icon = Icons.Rounded.PowerSettingsNew,
                label = if (holding.isActive) "Deactivate holding" else "Reactivate holding",
                tint = colors.textPrimary,
                enabled = !isBusy,
                onClick = onToggleActive,
            )
            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
            ActionRow(
                icon = Icons.Rounded.Delete,
                label = "Delete holding",
                tint = colors.loss,
                enabled = !isBusy,
                onClick = onDelete,
            )
    }
}

@Composable
private fun HoldingSparkline(
    points: List<SparklinePointDto>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val values = points.map { it.value }
    val min = values.minOrNull() ?: 0.0
    val max = values.maxOrNull() ?: 0.0
    val span = (max - min).takeIf { it > 0.0 } ?: 1.0
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val path = Path()
        values.forEachIndexed { index, value ->
            val x = size.width * index / (values.size - 1).toFloat()
            val y = size.height - ((value - min) / span).toFloat() * size.height
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = color, style = Stroke(width = 4f, cap = StrokeCap.Round))
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = FinTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = FinSpacing.sm, vertical = FinSpacing.md),
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) tint else colors.textMuted, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(FinSpacing.md))
        Text(
            text = label,
            style = FinBodyMedium,
            color = if (enabled) tint else colors.textMuted,
        )
    }
}
