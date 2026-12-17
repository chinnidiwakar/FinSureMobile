package com.finsure.mobile.feature.accounts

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
