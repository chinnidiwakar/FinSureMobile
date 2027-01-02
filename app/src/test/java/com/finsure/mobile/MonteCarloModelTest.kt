package com.finsure.mobile

import com.finsure.mobile.core.report.ReportHtml
import com.finsure.mobile.data.model.MonteCarloResponseDto
import com.finsure.mobile.data.model.RetirementPlanDto
import com.finsure.mobile.feature.reports.MonteCarloForm
import com.finsure.mobile.feature.reports.MonteCarloFormText
import com.finsure.mobile.feature.reports.compactInr
import com.finsure.mobile.feature.reports.formFromPlan
import com.finsure.mobile.feature.reports.maskedValueText
import com.finsure.mobile.feature.reports.monteCarloChartPoints
import com.finsure.mobile.feature.reports.successBandLabel
import com.finsure.mobile.feature.reports.toText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MonteCarloModelTest {

    @Test
    fun convertsPlanToFormAndBackWithVolatility() {
        val plan = RetirementPlanDto(
            currentAge = 31,
            retirementAge = 58,
            lifeExpectancy = 88,
            currentCorpus = 1500000.0,
            monthlyContribution = 42000.0,
            monthlyExpenseToday = 65000.0,
            expectedReturnPct = 11.5,
            returnVolatilityPct = 15.0,
            inflationPct = 5.5,
            safeWithdrawalPct = 3.5,
        )
        val form = formFromPlan(plan, simulations = 500)
        assertEquals(15.0, form.returnVolatilityPct, 0.001)
        assertEquals(500, form.simulations)
        assertEquals(plan, form.toPlanDto())
    }

    @Test
    fun parsesEditableFormText() {
        val text = MonteCarloFormText(
            currentAge = "32",
            retirementAge = "57",
            lifeExpectancy = "86",
            currentCorpus = "2500000",
            monthlyContribution = "30000",
            monthlyExpenseToday = "50000",
            expectedReturnPct = "10.5",
            returnVolatilityPct = "12",
            inflationPct = "6",
            safeWithdrawalPct = "4",
            simulations = 2000,
        )
        val form = text.toForm()
        assertEquals(32, form.currentAge)
        assertEquals(10.5, form.expectedReturnPct, 0.001)
        assertEquals(2000, form.simulations)
        assertEquals(text, form.toText())

        val fallback = MonteCarloFormText(currentAge = "", currentCorpus = "bad").toForm()
        assertEquals(0, fallback.currentAge)
        assertEquals(0.0, fallback.currentCorpus, 0.001)
    }

    @Test
    fun mapsSuccessProbabilityToRiskBand() {
        assertEquals("Strong", successBandLabel(92.0))
        assertEquals("Moderate", successBandLabel(70.0))
        assertEquals("At risk", successBandLabel(41.0))
    }

    @Test
    fun mapsChartPointsAndFormatsCompactValues() {
        val response = MonteCarloResponseDto(
            projection = listOf(
                com.finsure.mobile.data.model.MonteCarloPointDto(
                    age = 55,
                    phase = "retirement",
                    p10 = 2000000.0,
                    p25 = -1.0,
                    p50 = 4500000.0,
                    p75 = 6000000.0,
                    p90 = 8000000.0,
                    fireTarget = 5000000.0,
                )
            )
        )
        val points = monteCarloChartPoints(response)
        assertEquals(1, points.size)
        assertEquals(55, points.first().age)
        assertEquals(0.0, points.first().p25, 0.001)
        assertEquals(8000000.0, points.first().p90, 0.0001)

        assertEquals("₹45.00L", compactInr(4500000.0))
        assertEquals("₹1.20Cr", compactInr(12000000.0))
        assertEquals("₹2.0k", compactInr(2000.0))
        assertEquals(ReportHtml.MASK, maskedValueText(4500000.0, masked = true))
        assertEquals("₹45.00L", maskedValueText(4500000.0, masked = false))
        assertTrue((MonteCarloForm().toPlanDto().returnVolatilityPct == 12.0))
    }
}
