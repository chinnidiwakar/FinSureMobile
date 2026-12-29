package com.finsure.mobile

import org.junit.Assert.assertEquals
import org.junit.Test

class PrivacyAndCacheTest {

    @Test
    fun settledFxLabelDoesNotDuplicateCurrencyCode() {
        assertEquals("USD 25.00", com.finsure.mobile.core.util.CurrencyFormatter.formatFxSecondary("USD 25.00", "USD"))
        assertEquals("usd 25.00", com.finsure.mobile.core.util.CurrencyFormatter.formatFxSecondary("usd 25.00", "usd"))
        assertEquals("$25.00 USD", com.finsure.mobile.core.util.CurrencyFormatter.formatFxSecondary("$25.00", "USD"))
        assertEquals("25.00", com.finsure.mobile.core.util.CurrencyFormatter.formatFxSecondary("25.00", ""))
    }

    @Test
    fun serverUrlCacheSnapshotIsNonBlockingAndUpdatedExplicitly() {
        val cache = com.finsure.mobile.core.network.ServerUrlCache()
        assertEquals("", cache.snapshot())
        cache.update("https://finsure.example.com")
        assertEquals("https://finsure.example.com", cache.snapshot())
        cache.update("https://other.example.com")
        assertEquals("https://other.example.com", cache.snapshot())
    }
}
