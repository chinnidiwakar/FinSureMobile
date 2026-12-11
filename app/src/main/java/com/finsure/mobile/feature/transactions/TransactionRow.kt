package com.finsure.mobile.feature.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.designsystem.CategoryColors
import com.finsure.mobile.core.designsystem.FinAmountText
import com.finsure.mobile.core.designsystem.FinBodyLarge
import com.finsure.mobile.core.designsystem.FinBodyMedium
import com.finsure.mobile.core.designsystem.FinLabelSmall
import com.finsure.mobile.core.designsystem.FinSpacing
import com.finsure.mobile.core.designsystem.FinTheme
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.data.model.TransactionDto

@Composable
fun TransactionRow(
    transaction: TransactionDto,
    isMasked: Boolean,
    modifier: Modifier = Modifier,
    showDate: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = FinTheme.colors
    val txn = transaction
    val isCredit = txn.isCredit
    val excluded = txn.isExcludedFromSpend
    val rowModifier = modifier
        .fillMaxWidth()
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(vertical = 10.dp)

    Row(verticalAlignment = Alignment.CenterVertically, modifier = rowModifier) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.surfaceSecondary),
        ) {
            Icon(
                imageVector = when {
                    excluded -> Icons.Rounded.SwapHoriz
                    isCredit -> Icons.Rounded.ArrowDownward
                    else -> Icons.Rounded.ArrowUpward
                },
                contentDescription = null,
                tint = when {
                    excluded -> colors.textMuted
                    isCredit -> colors.gain
                    else -> colors.textSecondary
                },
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (showDate) {
                    Text(
                        text = CurrencyFormatter.formatShortDate(txn.txnDate),
                        style = FinBodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
                val category = txn.effectiveCategory
                if (!category.isNullOrBlank()) {
                    CategoryDot(color = CategoryColors.colorFor(category))
                    Text(
                        text = category,
                        style = FinBodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                } else if (txn.needsReview) {
                    Text(
                        text = "Needs review",
                        style = FinBodyMedium,
                        color = colors.warning,
                        maxLines = 1,
                    )
                }
                if (excluded) {
                    TransactionBadge(label = txn.txnType.replace("_", " "))
                } else if (txn.isPending) {
                    TransactionBadge(label = "pending")
                }
                if (txn.needsReview) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = "Needs review",
                        tint = colors.warning,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(FinSpacing.sm))
        FinAmountText(
            amount = txn.amount,
            isMasked = isMasked,
            style = FinBodyLarge,
            showPlusSign = isCredit,
            color = when {
                excluded -> colors.textMuted
                isCredit -> colors.gain
                else -> colors.textPrimary
            },
        )
    }
}

@Composable
private fun CategoryDot(color: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
private fun TransactionBadge(label: String) {
    val colors = FinTheme.colors
    Surface(
        color = colors.surfaceSecondary,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = label.uppercase(),
            style = FinLabelSmall,
            color = colors.textMuted,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
}
