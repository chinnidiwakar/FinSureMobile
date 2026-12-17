package com.finsure.mobile.feature.transactions

import com.finsure.mobile.data.model.ManualTransactionRequest
import java.time.LocalDate

enum class QuickAddMode(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    TRANSFER("Transfer"),
}

/** A source/destination the quick-add form can pick: a bank account or a wallet. */
data class QuickAddAccount(
    val id: String,
    val nickname: String,
    val isWallet: Boolean,
)

private const val MAX_DESCRIPTION = 500

/**
 * Pure form state for the quick-add sheet, in the style of `HoldingFormState`:
 * the composable just renders it, every rule lives here and is unit tested.
 */
data class QuickAddState(
    val mode: QuickAddMode = QuickAddMode.EXPENSE,
    val amountInput: String = "",
    val description: String = "",
    val category: String? = null,
    val fromAccountId: String? = null,
    val toAccountId: String? = null,
    val availableAccounts: List<QuickAddAccount> = emptyList(),
) {
    val amount: Double? get() = amountInput.trim().toDoubleOrNull()

    /** First problem with the form, or null when it can be submitted. */
    fun validate(): String? {
        val parsed = amount
        if (parsed == null || parsed <= 0.0) return "Enter an amount"

        val trimmed = description.trim()
        if (trimmed.isEmpty()) return "Add a short description"
        if (trimmed.length > MAX_DESCRIPTION) return "Description is too long"

        if (fromAccountId.isNullOrBlank()) return "Choose an account"

        if (mode == QuickAddMode.TRANSFER) {
            if (toAccountId.isNullOrBlank()) return "Choose where the money goes"
            if (toAccountId == fromAccountId) return "From and To must differ"
        }
        return null
    }

    /**
     * Always a positive amount: the backend takes the sign from [direction], and a
     * transfer is one request carrying `counterAccountId` (the server pairs the legs).
     */
    fun toRequest(today: LocalDate = LocalDate.now()): ManualTransactionRequest = ManualTransactionRequest(
        accountId = fromAccountId.orEmpty(),
        txnDate = today.toString(),
        amount = amount ?: 0.0,
        direction = if (mode == QuickAddMode.INCOME) "credit" else "debit",
        description = description.trim().take(MAX_DESCRIPTION),
        category = category?.trim()?.takeIf { it.isNotEmpty() },
        txnType = if (mode == QuickAddMode.TRANSFER) "transfer" else "standard",
        counterAccountId = if (mode == QuickAddMode.TRANSFER) toAccountId else null,
    )
}
