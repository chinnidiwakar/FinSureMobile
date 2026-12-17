package com.finsure.mobile.feature.accounts

import com.finsure.mobile.core.network.userMessage
import com.finsure.mobile.data.model.ManualTransactionRequest
import com.finsure.mobile.data.repository.HoldingsRepository
import com.finsure.mobile.data.repository.TransactionsRepository
import java.math.BigDecimal
import java.math.RoundingMode

/** The unlogged movement between the recorded wallet balance and the real one. */
data class ReconcileResult(
    val delta: Double,
    val direction: String,
    val description: String,
) {
    /** Positive magnitude for the transaction API, which takes the sign from [direction]. */
    val amount: Double get() = kotlin.math.abs(delta)
}

/**
 * Diffs the recorded wallet balance against the balance the user just entered.
 * Null when they match to the rupee: there is nothing worth logging, and a ₹0
 * transaction would be rejected by the backend anyway.
 */
fun reconcile(currentBalance: Double, enteredBalance: Double): ReconcileResult? {
    // Paise, not floats: 449.99999 must post as 450.00, exactly what the user typed.
    val delta = BigDecimal.valueOf(enteredBalance)
        .subtract(BigDecimal.valueOf(currentBalance))
        .setScale(2, RoundingMode.HALF_UP)
    if (delta.abs() < BigDecimal.ONE) return null
    val signed = delta.toDouble()
    return ReconcileResult(
        delta = signed,
        direction = if (signed < 0) "debit" else "credit",
        description = if (signed < 0) "Unlogged Cash/UPI Lite Spend" else "Unlogged Cash/UPI Lite Income",
    )
}

/** What happened when a wallet balance was reconciled: each part can fail on its own. */
data class ReconcileOutcome(
    val loggedDelta: Double? = null,
    val logError: String? = null,
    val saveError: String? = null,
)

/**
 * Logs the unlogged difference (if asked) and then pins the wallet balance to [enteredBalance].
 *
 * Order matters: `POST /v1/transactions` already moves a wallet by the transaction amount
 * on the backend, so logging first and pinning second leaves the wallet exactly at the
 * entered balance. Pinning first would have the transaction move it away again.
 *
 * A failed log never loses the balance: it is reported in [ReconcileOutcome.logError]
 * while the pin still runs.
 */
suspend fun reconcileWalletBalance(
    transactions: TransactionsRepository,
    holdings: HoldingsRepository,
    accountId: String,
    currentBalance: Double,
    enteredBalance: Double,
    asOfDate: String,
    logDifference: Boolean,
    latestBalanceDate: String? = null,
): ReconcileOutcome {
    val difference = if (logDifference) reconcile(currentBalance, enteredBalance) else null
    var logError: String? = null
    var loggedDelta: Double? = null
    if (difference != null) {
        transactions.create(
            ManualTransactionRequest(
                accountId = accountId,
                txnDate = asOfDate,
                amount = difference.amount,
                direction = difference.direction,
                description = difference.description,
            ),
        ).fold(
            onSuccess = { loggedDelta = difference.delta },
            onFailure = { logError = it.userMessage() },
        )
    }
    // A pin dated before the wallet's latest balance never becomes current, so the
    // correction would be lost: pin on the later of the two dates.
    val pinDate = listOfNotNull(asOfDate, latestBalanceDate).max()
    val saveError = holdings.addValuation(accountId, enteredBalance, pinDate)
        .exceptionOrNull()?.userMessage()
    return ReconcileOutcome(loggedDelta = loggedDelta, logError = logError, saveError = saveError)
}
