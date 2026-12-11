package com.finsure.mobile

import com.finsure.mobile.data.model.DashboardSummaryDto
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.NetWorthPointDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class FinosModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun decodesDecimalStringsAndNumbersInDashboardSummary() {
        val payload = """
            {
              "monthly_spend": [{"month": "2026-12", "total": "42500.50", "income": "120000.00", "txn_count": 14}],
              "recent_transactions": [],
              "total_transactions": 14,
              "accounts": [],
              "net_worth": "1850000.00",
              "net_worth_gross": "1900000.00",
              "net_worth_own": "1850000.00",
              "counterparty_receivable": "0",
              "counterparty_payable": "50000",
              "total_investments": "950000.00",
              "net_worth_as_of": "2026-12-09"
            }
        """.trimIndent()

        val dto = json.decodeFromString<DashboardSummaryDto>(payload)
        assertEquals(1850000.0, dto.netWorth, 0.01)
        assertEquals(1850000.0, dto.netWorthOwn ?: 0.0, 0.01)
        assertEquals(950000.0, dto.totalInvestments, 0.01)
        assertEquals(42500.5, dto.monthlySpend.first().total, 0.01)
    }

    @Test
    fun decodesNetWorthHistoryPoints() {
        val payload = """
            [
              {"date": "2026-11-01", "net_worth": 1700000, "net_worth_own": 1680000, "total_assets": 1750000, "total_liabilities": 50000}
            ]
        """.trimIndent()
        val pts = json.decodeFromString<List<NetWorthPointDto>>(payload)
        assertEquals(1, pts.size)
        assertEquals(1750000.0, pts.first().totalAssets, 0.01)
        assertEquals(50000.0, pts.first().totalLiabilities, 0.01)
    }

    @Test
    fun decodesHoldingCurrentBalance() {
        val payload = """
            {"id": "1", "holding_type": "savings", "nickname": "HDFC Savings", "institution": "HDFC", "is_asset": true, "current_balance": "142500.50"}
        """.trimIndent()
        val holding = json.decodeFromString<HoldingDto>(payload)
        assertEquals(142500.5, holding.currentBalance, 0.01)
    }
}
