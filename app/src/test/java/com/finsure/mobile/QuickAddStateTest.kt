package com.finsure.mobile

import com.finsure.mobile.feature.transactions.QuickAddAccount
import com.finsure.mobile.feature.transactions.QuickAddMode
import com.finsure.mobile.feature.transactions.QuickAddState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class QuickAddStateTest {

    private val cash = QuickAddAccount("w-cash", "Cash", isWallet = true)
    private val hdfc = QuickAddAccount("a-hdfc", "HDFC Savings", isWallet = false)
    private val accounts = listOf(hdfc, cash)

    @Test
    fun expenseIsPositiveDebit() {
        val req = QuickAddState(
            mode = QuickAddMode.EXPENSE,
            amountInput = "250",
            description = "Auto",
            category = "Transport",
            fromAccountId = hdfc.id,
            availableAccounts = accounts,
        ).toRequest(LocalDate.of(2026, 12, 17))
        assertEquals(250.0, req.amount, 0.01)
        assertEquals("debit", req.direction)
        assertEquals("standard", req.txnType)
        assertEquals("a-hdfc", req.accountId)
        assertEquals("2026-12-17", req.txnDate)
        assertEquals("Transport", req.category)
        assertNull(req.counterAccountId)
    }

    @Test
    fun incomeIsCredit() {
        val state = QuickAddState(
            mode = QuickAddMode.INCOME, amountInput = "1000", description = "Gift",
            fromAccountId = cash.id, availableAccounts = listOf(cash),
        )
        assertEquals("credit", state.toRequest().direction)
    }

    @Test
    fun transferPairsFromAndToInOneRequest() {
        val req = QuickAddState(
            mode = QuickAddMode.TRANSFER, amountInput = "500", description = "Top up UPI Lite",
            fromAccountId = hdfc.id, toAccountId = cash.id,
            availableAccounts = accounts,
        ).toRequest()
        assertEquals("debit", req.direction)
        assertEquals("a-hdfc", req.accountId)
        assertEquals("w-cash", req.counterAccountId)
        assertEquals("transfer", req.txnType)
    }

    @Test
    fun validationCatchesBadInput() {
        assertNotNull(QuickAddState(amountInput = "", description = "x", availableAccounts = accounts).validate())
        assertNotNull(QuickAddState(amountInput = "abc", description = "x", availableAccounts = accounts).validate())
        assertNotNull(QuickAddState(amountInput = "0", description = "x", availableAccounts = accounts).validate())
        assertNotNull(QuickAddState(amountInput = "-5", description = "x", availableAccounts = accounts).validate())
        assertNotNull(QuickAddState(amountInput = "10", description = "  ", availableAccounts = accounts).validate())
        assertNotNull(
            QuickAddState(
                amountInput = "10", description = "x".repeat(501),
                fromAccountId = cash.id, availableAccounts = accounts,
            ).validate(),
        )
        assertNotNull(
            QuickAddState(amountInput = "10", description = "x", fromAccountId = null, availableAccounts = accounts).validate(),
        )
        assertNull(
            QuickAddState(amountInput = "10", description = "x", fromAccountId = cash.id, availableAccounts = accounts).validate(),
        )
    }

    @Test
    fun transferValidationRequiresDistinctAccounts() {
        // No destination yet.
        assertNotNull(
            QuickAddState(
                mode = QuickAddMode.TRANSFER, amountInput = "10", description = "x",
                fromAccountId = hdfc.id, toAccountId = null, availableAccounts = accounts,
            ).validate(),
        )
        // From == To (Review Focus #7).
        assertNotNull(
            QuickAddState(
                mode = QuickAddMode.TRANSFER, amountInput = "10", description = "x",
                fromAccountId = cash.id, toAccountId = cash.id, availableAccounts = accounts,
            ).validate(),
        )
        assertNull(
            QuickAddState(
                mode = QuickAddMode.TRANSFER, amountInput = "10", description = "x",
                fromAccountId = hdfc.id, toAccountId = cash.id, availableAccounts = accounts,
            ).validate(),
        )
    }

    @Test
    fun blankCategoryBecomesNull() {
        val req = QuickAddState(
            amountInput = "10", description = "Chai", category = "   ",
            fromAccountId = cash.id, availableAccounts = accounts,
        ).toRequest()
        assertNull(req.category)
        assertEquals("Chai", req.description) // trimmed
    }

    @Test
    fun descriptionIsTrimmedAndKeptUnderLimit() {
        val req = QuickAddState(
            amountInput = "10", description = "  " + "a".repeat(500) + "  ",
            fromAccountId = cash.id, availableAccounts = accounts,
        ).toRequest()
        assertEquals(500, req.description.length)
    }
}
