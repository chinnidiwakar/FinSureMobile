package com.finsure.mobile

import com.finsure.mobile.core.report.ReportHtml
import com.finsure.mobile.data.model.CategoryVsNormalDto
import com.finsure.mobile.data.model.SpendSummaryDto
import com.finsure.mobile.data.model.SpendingVsNormalDto
import com.finsure.mobile.data.model.TransactionDto
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ReportHtmlTest {

    private val summary = SpendSummaryDto(
        month = "2027-01",
        totalSpend = 1800.0,
        totalIncome = 125000.0,
    )
    private val vsNormal = SpendingVsNormalDto(
        month = "2027-01",
        window = 3,
        currentTotal = 1800.0,
        priorTotal = 800.0,
        normalTotal = 700.0,
        categories = listOf(
            CategoryVsNormalDto(
                category = "Shopping",
                current = 1500.0,
                prior = 800.0,
                normal = 700.0,
                deltaVsPriorPct = 87.5,
                deltaVsNormalPct = 114.3,
                direction = "up",
            )
        ),
    )
    private val biggest = listOf(
        TransactionDto(
            id = "t1",
            txnDate = "2027-01-04",
            amount = -1500.0,
            descriptionRaw = "AMAZON <script>alert(1)</script>",
            category = "Shopping",
        )
    )

    @Test
    fun rendersAmountsWhenNotMaskedAndEscapesMerchantHtml() {
        val html = ReportHtml.build(
            month = YearMonth.of(2027, 1),
            summary = summary,
            vsNormal = vsNormal,
            biggestExpenses = biggest,
            masked = false,
            generatedOn = LocalDate.of(2027, 1, 2),
        )
        assertTrue(html.contains("January 2027"))
        assertTrue(html.contains("2 Jan 2027"))
        assertTrue(html.contains("\u20B91,800"))
        assertTrue(html.contains("+114.3%"))
        assertFalse(html.contains("<script>alert(1)</script>"))
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"))
    }

    @Test
    fun masksAmountsAndDeltasWhenPrivacyIsOn() {
        val html = ReportHtml.build(
            month = YearMonth.of(2027, 1),
            summary = summary,
            vsNormal = vsNormal,
            biggestExpenses = biggest,
            masked = true,
            generatedOn = LocalDate.of(2027, 1, 2),
        )
        assertTrue(html.contains(ReportHtml.MASK))
        assertFalse(html.contains("\u20B91,800"))
        assertFalse(html.contains("\u20B91,500"))
        assertFalse(html.contains("+114.3%"))
        assertTrue(html.contains("Shopping"))
    }
}
