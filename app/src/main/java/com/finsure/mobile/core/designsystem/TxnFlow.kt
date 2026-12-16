package com.finsure.mobile.core.designsystem

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * How one transaction should look in a list row: the icon that describes what moved,
 * and the color that says which way. Shared by Activity and Home so the same
 * transaction never reads differently in two places.
 */
data class TxnFlowStyle(
    val icon: ImageVector,
    val tint: Color,
    val label: String,
)

@Composable
fun txnFlowStyle(txnType: String, isCredit: Boolean): TxnFlowStyle {
    val colors = FinTheme.colors
    return when {
        // Non-spending flows first: they are neither income nor ordinary spend.
        txnType == "transfer" -> TxnFlowStyle(
            icon = Icons.Rounded.SwapHoriz,
            tint = colors.flowTransfer,
            label = "Transfer",
        )
        txnType == "cc_payment" || txnType == "loan_payment" -> TxnFlowStyle(
            icon = Icons.Rounded.CreditCard,
            tint = colors.flowCardPayment,
            label = if (txnType == "cc_payment") "Card payment" else "Loan payment",
        )
        txnType == "investment" -> TxnFlowStyle(
            icon = Icons.Rounded.Savings,
            tint = colors.flowInvestment,
            label = "Investment",
        )
        isCredit -> TxnFlowStyle(
            icon = Icons.Rounded.ArrowDownward,
            tint = colors.gain,
            label = "Money in",
        )
        else -> TxnFlowStyle(
            icon = Icons.Rounded.ArrowUpward,
            tint = colors.loss,
            label = "Money out",
        )
    }
}
