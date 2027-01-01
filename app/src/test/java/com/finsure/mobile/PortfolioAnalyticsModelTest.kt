package com.finsure.mobile

import com.finsure.mobile.data.model.HoldingXirrDto
import com.finsure.mobile.data.model.PortfolioAllocationDto
import com.finsure.mobile.data.model.PortfolioPerformanceDto
import com.finsure.mobile.data.model.TargetInputDto
import com.finsure.mobile.feature.wealth.analyticsPercent
import org.junit.Assert.assertEquals
import org.junit.Test

class PortfolioAnalyticsModelTest {

    @Test
    fun formatsNullablePercentages() {
        assertEquals("12.50%", analyticsPercent(12.5))
        assertEquals("—", analyticsPercent(null))
        assertEquals("1.20", analyticsPercent(1.2, ""))
    }

    @Test
    fun decodesAnalyticsModels() {
        val perf = PortfolioPerformanceDto(
            period = "1Y",
            twrPct = 12.4,
            risk = com.finsure.mobile.data.model.PortfolioRiskDto(sharpe = 1.1, observations = 42),
            xirr = listOf(HoldingXirrDto(nickname = "Gold", xirrPct = 11.2, basis = "gold_lots")),
        )
        assertEquals(42, perf.risk.observations)
        assertEquals("gold_lots", perf.xirr.first().basis)
        val alloc = PortfolioAllocationDto(
            totalValue = 100.0,
            buckets = emptyList(),
            targetsSet = true,
        )
        assertEquals(100.0, alloc.totalValue, 0.001)
        val input = TargetInputDto(bucket = "equity", targetPct = 60.0)
        assertEquals("equity", input.bucket)
    }
}
