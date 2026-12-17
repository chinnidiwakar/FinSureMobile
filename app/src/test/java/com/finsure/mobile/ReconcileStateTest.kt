package com.finsure.mobile

import com.finsure.mobile.feature.accounts.reconcile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReconcileStateTest {

    @Test
    fun spendIsDebit() {
        val r = reconcile(currentBalance = 2000.0, enteredBalance = 450.0)!!
        assertEquals(-1550.0, r.delta, 0.01)
        assertEquals("debit", r.direction)
    }

    @Test
    fun surplusIsCredit() { // Review Focus #4: a higher balance is unlogged income, not a negative expense
        val r = reconcile(currentBalance = 500.0, enteredBalance = 800.0)!!
        assertEquals(300.0, r.delta, 0.01)
        assertEquals("credit", r.direction)
    }

    @Test
    fun noDifferenceIsNull() { // Review Focus #3: never a ₹0 transaction
        assertNull(reconcile(2000.0, 2000.0))
        assertNull(reconcile(2000.0, 2000.4)) // under ₹1
    }

    @Test
    fun deltaIsRoundedToPaise() {
        val r = reconcile(currentBalance = 1000.0, enteredBalance = 449.99999)!!
        assertEquals(-550.0, r.delta, 1e-9)
        assertEquals(550.0, r.amount, 1e-9) // what gets posted: positive magnitude
    }

    @Test
    fun descriptionsNameTheDirection() {
        assertEquals("Unlogged Cash/UPI Lite Spend", reconcile(2000.0, 450.0)!!.description)
        assertEquals("Unlogged Cash/UPI Lite Income", reconcile(500.0, 800.0)!!.description)
    }
}
