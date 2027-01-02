package com.finsure.mobile

import com.finsure.mobile.core.report.ReportHtml
import com.finsure.mobile.data.model.CategorySpendDto
import com.finsure.mobile.data.model.CategoryVsNormalDto
import com.finsure.mobile.data.model.MonteCarloPointDto
import com.finsure.mobile.data.model.MonteCarloResponseDto
import com.finsure.mobile.data.model.RetirementPlanDto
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

    private val flowSummary = SpendSummaryDto(
        month = "2027-01",
        totalSpend = 45000.0,
        totalIncome = 120000.0,
        incomeCategories = listOf(CategorySpendDto(category = "Salary", total = 120000.0)),
        categories = listOf(CategorySpendDto(category = "Rent <script>alert(1)</script>", total = 45000.0)),
    )

    private val monteCarlo = MonteCarloResponseDto(
        plan = RetirementPlanDto(currentAge = 30, retirementAge = 55, lifeExpectancy = 85),
        simulations = 2000,
        seed = 42,
        yearsToRetirement = 25,
        fireNumber = 5150000.0,
        successProbabilityPct = 78.4,
        medianCorpusAtRetirement = 4500000.0,
        p10CorpusAtRetirement = 2000000.0,
        p90CorpusAtRetirement = 8000000.0,
        probabilityReachingFireTargetPct = 46.8,
        medianYearsCorpusLasts = 27,
        onTrackMedian = false,
        projection = listOf(
            MonteCarloPointDto(
                age = 30, phase = "accumulation", p10 = 0.0, p50 = 0.0, p90 = 0.0, fireTarget = 1200000.0,
            ),
            MonteCarloPointDto(
                age = 55, phase = "retirement", p10 = 2000000.0, p50 = 4500000.0, p90 = 8000000.0, fireTarget = 5150000.0,
            ),
        ),
        assumptionsNote = "2,000 seeded simulations with 10% return and 6% inflation — <script>alert(1)</script>",
    )

    @Test
    fun reportsHtmlRendersSankeyAndMonteCarloWhenUnmasked() {
        val html = ReportHtml.buildReports(
            month = YearMonth.of(2027, 1),
            summary = flowSummary,
            monteCarlo = monteCarlo,
            masked = false,
            generatedOn = LocalDate.of(2027, 1, 2),
        )
        assertTrue(html.contains("FinSure \u2014 Reports"))
        assertTrue(html.contains("Cash flow"))
        assertTrue(html.contains("Salary"))
        assertTrue(html.contains("Saved"))
        assertTrue(html.contains("Monte Carlo"))
        assertTrue(html.contains("78.4%"))
        assertTrue(html.contains("46.8%"))
        assertTrue(html.contains("\u20B91,20,000"))
        assertTrue(html.contains("\u20B945,00,000"))
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"))
        assertFalse(html.contains("<script>alert(1)</script>"))
    }

    @Test
    fun reportsHtmlMasksAllMonetaryAndPercentageValuesWhenPrivacyIsOn() {
        val html = ReportHtml.buildReports(
            month = YearMonth.of(2027, 1),
            summary = flowSummary,
            monteCarlo = monteCarlo,
            masked = true,
            generatedOn = LocalDate.of(2027, 1, 2),
        )
        assertTrue(html.contains(ReportHtml.MASK))
        assertFalse(html.contains("\u20B9"))
        assertFalse(html.contains("78.4%"))
        assertFalse(html.contains("46.8%"))
        assertFalse(html.contains("1,20,000"))
        assertFalse(html.contains("45,00,000"))
        assertFalse(html.contains("<script>alert(1)</script>"))
        assertTrue(html.contains("Salary"))
    }
}
