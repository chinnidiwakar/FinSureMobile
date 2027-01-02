package com.finsure.mobile

import com.finsure.mobile.data.model.BillDto
import com.finsure.mobile.data.model.DashboardSummaryDto
import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.data.model.MonteCarloResponseDto
import com.finsure.mobile.data.model.NetWorthPointDto
import com.finsure.mobile.data.model.PaginatedTransactionsDto
import com.finsure.mobile.data.model.PortfolioSummaryDto
import com.finsure.mobile.data.model.RecurringListDto
import com.finsure.mobile.data.model.RetirementProjectionDto
import com.finsure.mobile.data.model.SpendSummaryDto
import com.finsure.mobile.data.model.TransactionDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun decodesHoldingBalanceMetadataAndMask() {
        val payload = """
            {
              "id": "1",
              "holding_type": "savings_account",
              "nickname": "HDFC Savings",
              "institution": "HDFC",
              "currency": "INR",
              "is_asset": true,
              "is_active": true,
              "metadata": {"last4": "7733", "ifsc_code": "HDFC0001", "statement_day": 18},
              "current_balance": "142500.50",
              "balance_as_of": "2026-12-09",
              "reconciled": null
            }
        """.trimIndent()
        val holding = json.decodeFromString<HoldingDto>(payload)
        assertEquals(142500.5, holding.balance, 0.01)
        assertEquals("••7733", holding.mask)
        assertEquals("HDFC0001", holding.ifscCode)
        assertEquals(18, holding.statementDay)
        assertEquals("Bank", holding.accountGroup)
    }

    @Test
    fun keepsUnknownMetadataKeys() {
        val payload = """
            {
              "id": "3",
              "holding_type": "nps",
              "nickname": "NPS Scheme E",
              "is_asset": true,
              "metadata": {"scheme_code": "SM008018", "asset_class": "E", "purchases": [{"grams": 1}], "last4": "1111"},
              "current_balance": "50000.00"
            }
        """.trimIndent()
        val holding = json.decodeFromString<HoldingDto>(payload)
        assertEquals("E", holding.metadata?.get("asset_class")?.let { (it as kotlinx.serialization.json.JsonPrimitive).content })
        assertEquals(true, holding.metadata?.containsKey("purchases"))
        assertEquals("1111", holding.last4)
    }

    @Test
    fun decodesHoldingWithNullBalance() {
        val payload = """
            {"id": "2", "holding_type": "credit_card", "nickname": "Amex", "current_balance": null}
        """.trimIndent()
        val holding = json.decodeFromString<HoldingDto>(payload)
        assertNull(holding.currentBalance)
        assertEquals(0.0, holding.balance, 0.01)
    }

    @Test
    fun decodesTransactionRawFieldsAndHelpers() {
        val payload = """
            {
              "id": "t1",
              "txn_date": "2026-12-10",
              "txn_time": "10:34:59",
              "amount": "-649.00",
              "txn_type": "standard",
              "description_raw": "UPI/NETFLIX MUMBAI",
              "merchant_clean": "Netflix",
              "txn_ref": null,
              "category": "Entertainment",
              "user_category": "Subscription",
              "notes": null,
              "nature": null,
              "counterparty_id": null,
              "account_id": "a1",
              "source": "sms",
              "confidence": "confirmed",
              "is_pending": false,
              "observation_count": 2,
              "needs_review": true
            }
        """.trimIndent()

        val txn = json.decodeFromString<TransactionDto>(payload)
        assertEquals("Netflix", txn.displayName)
        assertEquals("Subscription", txn.effectiveCategory)
        assertTrue(txn.needsReview)
        assertFalse(txn.isCredit)
        assertFalse(txn.isExcludedFromSpend)
        assertEquals(2, txn.observationCount)
        assertEquals(649.0, -txn.amount, 0.01)
    }

    @Test
    fun fallsBackToRawDescriptionWhenMerchantIsBlank() {
        val payload = """
            {"id": "t2", "txn_date": "2026-12-10", "amount": "100", "description_raw": "CASH DEPOSIT", "merchant_clean": null}
        """.trimIndent()
        val txn = json.decodeFromString<TransactionDto>(payload)
        assertEquals("CASH DEPOSIT", txn.displayName)
        assertTrue(txn.isCredit)
    }

    @Test
    fun decodesPaginatedTransactions() {
        val payload = """
            {
              "items": [{"id": "t1", "txn_date": "2026-12-10", "amount": "-100", "description_raw": "Test"}],
              "total": 120,
              "page": 2,
              "page_size": 50
            }
        """.trimIndent()
        val page = json.decodeFromString<PaginatedTransactionsDto>(payload)
        assertEquals(1, page.items.size)
        assertEquals(120, page.total)
        assertEquals(2, page.page)
        assertEquals(50, page.pageSize)
    }

    @Test
    fun decodesSpendSummaryWithDeltas() {
        val payload = """
            {
              "month": "2026-12",
              "total_spend": "6000.00",
              "total_income": "10000.00",
              "prev_total_spend": "5000.00",
              "prev_total_income": "10000.00",
              "daily_spend": [{"day": "2026-12-01", "total": "500.00"}],
              "prev_daily_spend": [],
              "provisional_count": 0,
              "provisional_spend": "0",
              "uncategorized_count": 1,
              "auto_cat_count": 10,
              "user_cat_count": 4,
              "review_count": 3,
              "categories": [{"category": "Food & Dining", "total": "2000.00", "txn_count": 4, "user_set_count": 1, "pct": 33.3, "prev_total": "1500.00"}],
              "income_categories": []
            }
        """.trimIndent()
        val summary = json.decodeFromString<SpendSummaryDto>(payload)
        assertEquals(6000.0, summary.totalSpend, 0.01)
        assertEquals(4000.0, summary.netSaved, 0.01)
        assertEquals(20.0, summary.spendDeltaPct, 0.01)
        assertEquals(3, summary.reviewCount)
        assertEquals("Food & Dining", summary.categories.first().category)
    }

    @Test
    fun decodesPortfolioHoldings() {
        val payload = """
            {
              "total_invested": 100000,
              "total_current": 125000,
              "total_pnl": 25000,
              "total_pnl_pct": 25.0,
              "by_type": [{"holding_type": "stock", "label": "Stocks", "count": 1, "invested": 100000, "current": 125000, "pnl": 25000, "pnl_pct": 25.0, "tracks_returns": true}],
              "holdings": [{"id": "h1", "holding_type": "stock", "nickname": "Zerodha Equity", "trading_symbol": "INFY", "quantity": 10, "average_price": 1000, "invested_value": 10000, "current_value": null, "pnl": null, "pnl_pct": null, "broker": "Zerodha"}]
            }
        """.trimIndent()
        val portfolio = json.decodeFromString<PortfolioSummaryDto>(payload)
        assertEquals(125000.0, portfolio.totalCurrent, 0.01)
        assertEquals(1, portfolio.holdings.size)
        assertEquals("INFY", portfolio.holdings.first().tradingSymbol)
        assertNull(portfolio.holdings.first().currentValue)
        assertEquals(10.0, portfolio.holdings.first().quantity, 0.01)
    }

    @Test
    fun decodesBillStatusAndMinimumDue() {
        val payload = """
            {
              "id": "b1",
              "kind": "cc_statement",
              "category": "credit_card",
              "biller": "HDFC Bank ••7733",
              "amount_due": "15680.00",
              "min_due": "790.00",
              "due_date": "2026-08-09",
              "status": "open",
              "display_status": "overdue",
              "days_until_due": -4,
              "source": "sms",
              "updated_at": "2026-08-10T06:00:00Z"
            }
        """.trimIndent()
        val bill = json.decodeFromString<BillDto>(payload)
        assertEquals(15680.0, bill.amountDue, 0.01)
        assertEquals(790.0, bill.minDue ?: 0.0, 0.01)
        assertTrue(bill.isOpen)
        assertEquals(-4, bill.daysUntilDue)
    }

    @Test
    fun decodesRetirementPlanWithVolatilityAndMonteCarloResponse() {
        val projectionPayload = """
            {
              "plan": {
                "current_age": 31,
                "retirement_age": 56,
                "life_expectancy": 86,
                "current_corpus": "2500000.00",
                "monthly_contribution": "30000.00",
                "monthly_expense_today": "50000.00",
                "expected_return_pct": "10.0",
                "return_volatility_pct": "12.5",
                "inflation_pct": "6.0",
                "safe_withdrawal_pct": "4.0"
              },
              "years_to_retirement": 25,
              "fire_number": "5150000.00",
              "projected_corpus_at_retirement": "4500000.00",
              "surplus_or_shortfall": "-650000.00",
              "years_corpus_lasts": 27,
              "on_track": false
            }
        """.trimIndent()
        val projection = json.decodeFromString<RetirementProjectionDto>(projectionPayload)
        assertEquals(12.5, projection.plan.returnVolatilityPct, 0.01)
        assertEquals(31, projection.plan.currentAge)
        assertEquals(5150000.0, projection.fireNumber, 0.01)

        val monteCarloPayload = """
            {
              "plan": {"return_volatility_pct": "14.0", "current_age": 30},
              "simulations": 2000,
              "seed": 42,
              "years_to_retirement": 25,
              "fire_number": "5150000",
              "success_probability_pct": "78.4",
              "median_corpus_at_retirement": 4500000.0,
              "p10_corpus_at_retirement": "2000000.00",
              "p90_corpus_at_retirement": "8000000.00",
              "probability_reaching_fire_target_pct": 46.8,
              "median_years_corpus_lasts": 27,
              "on_track_median": false,
              "projection": [
                {
                  "age": 55,
                  "year": 2052,
                  "phase": "retirement",
                  "p10": "2000000",
                  "p25": 3000000,
                  "p50": "4500000",
                  "p75": "6000000",
                  "p90": "8000000",
                  "fire_target": "5150000",
                  "annual_contribution": "0",
                  "annual_expense_nominal": "2580000"
                }
              ],
              "assumptions_note": "seeded simulation"
            }
        """.trimIndent()
        val mc = json.decodeFromString<MonteCarloResponseDto>(monteCarloPayload)
        assertEquals(14.0, mc.plan.returnVolatilityPct, 0.01)
        assertEquals(78.4, mc.successProbabilityPct, 0.01)
        assertEquals(4500000.0, mc.medianCorpusAtRetirement, 0.01)
        assertEquals(1, mc.projection.size)
        assertEquals(55, mc.projection.first().age)
        assertEquals(8000000.0, mc.projection.first().p90, 0.01)
    }

    @Test
    fun decodesRecurringSeriesDirectionAndDefaults() {
        val payload = """
            {
              "active": [
                {"id": "s1", "merchant_label": "IDBI Bank credit ••6953", "direction": "income",
                 "cadence": "monthly", "typical_amount": "84800.00", "occurrences": 3, "months_seen": 3},
                {"id": "s2", "merchant_label": "Netflix", "cadence": "monthly",
                 "typical_amount": "649.00", "occurrences": 12, "months_seen": 12}
              ],
              "candidates": []
            }
        """.trimIndent()
        val list = json.decodeFromString<RecurringListDto>(payload)
        assertEquals(2, list.active.size)
        assertEquals("income", list.active[0].direction)
        assertEquals(84800.0, list.active[0].typicalAmount, 0.01)
        assertEquals("expense", list.active[1].direction)
    }
}
