package com.finsure.mobile

import com.finsure.mobile.core.util.CurrencyFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyFormatterTest {

    @Test
    fun formatsIndianLakhsAndCrores() {
        assertEquals("\u20B91,24,500", CurrencyFormatter.formatInr(124500.0))
        assertEquals("\u20B91,24,50,678", CurrencyFormatter.formatInr(12450678.0))
    }

    @Test
    fun formatsNegativeWithTrueMinus() {
        assertEquals("\u2212\u20B94,250", CurrencyFormatter.formatInr(-4250.0))
    }

    @Test
    fun formatsPercentWithExplicitSign() {
        assertEquals("+4.2%", CurrencyFormatter.formatPercent(4.2))
        assertEquals("\u22121.1%", CurrencyFormatter.formatPercent(-1.1))
    }
}
