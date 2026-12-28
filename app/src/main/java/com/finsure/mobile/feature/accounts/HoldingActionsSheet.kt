package com.finsure.mobile.feature.accounts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.finsure.mobile.core.adaptive.AdaptiveSheet

@Composable
fun HoldingActionsSheet(
    holding: HoldingDto,
    isMasked: Boolean,
    isBusy: Boolean,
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
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onUpdateBalance: () -> Unit,
    onAutoValue: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FinTheme.colors
    val isGold = holding.holdingType == "gold" && holding.quantityGrams != null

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
            if (isGold) {
                ActionRow(
                    icon = Icons.Rounded.Refresh,
                    label = "Use today's metal price",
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
