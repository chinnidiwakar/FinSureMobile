package com.finsure.mobile

import com.finsure.mobile.core.network.NetworkModule
import com.finsure.mobile.data.model.ManualTransactionRequest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ManualTransactionRequestTest {

    // The exact Json instance Retrofit uses, so this pins what goes on the wire.
    private val json = NetworkModule.provideJson()

    @Test
    fun serializesDirectionAndPositiveAmount() {
        val req = ManualTransactionRequest(
            accountId = "a1",
            txnDate = "2026-12-17",
            amount = 500.0,
            direction = "debit",
            description = "Chai",
            category = "Food & Dining",
        )
        val encoded = json.encodeToString(ManualTransactionRequest.serializer(), req)
        assertTrue(encoded.contains("\"direction\":\"debit\""))
        assertTrue(encoded.contains("\"amount\":500.0"))
        assertTrue(encoded.contains("\"account_id\":\"a1\""))
        assertTrue(encoded.contains("\"txn_date\":\"2026-12-17\""))
        assertTrue(encoded.contains("\"description\":\"Chai\""))
        assertTrue(encoded.contains("\"category\":\"Food & Dining\""))
        // Defaulted nulls are omitted, so the backend sees no counter account.
        assertFalse(encoded.contains("counter_account_id"))
        assertFalse(encoded.contains("merchant"))
        assertFalse(encoded.contains("notes"))
    }

    @Test
    fun transferCarriesCounterAccountAndType() {
        val req = ManualTransactionRequest(
            accountId = "a1",
            txnDate = "2026-12-17",
            amount = 500.0,
            direction = "debit",
            description = "Top up",
            txnType = "transfer",
            counterAccountId = "w1",
        )
        val encoded = json.encodeToString(ManualTransactionRequest.serializer(), req)
        assertTrue(encoded.contains("\"counter_account_id\":\"w1\""))
        assertTrue(encoded.contains("\"txn_type\":\"transfer\""))
        assertFalse(encoded.contains("\"txn_type\":\"standard\""))
    }
}
