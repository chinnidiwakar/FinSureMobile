package com.finsure.mobile.core.demo

import com.finsure.mobile.data.model.BillsSummaryDto
import com.finsure.mobile.data.model.DashboardSummaryDto
import com.finsure.mobile.data.model.PaginatedTransactionsDto
import com.finsure.mobile.data.model.PersonInfo
import com.finsure.mobile.data.model.InsightDto
import com.finsure.mobile.data.model.LoansSummaryDto
import com.finsure.mobile.data.model.PortfolioSummaryDto
import com.finsure.mobile.data.model.SpendSummaryDto
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class DemoModeInterceptorTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @After
    fun tearDown() {
        DemoSessionState.disable()
    }

    @Test
    fun servesValidDtosWhenDemoModeIsActive() {
        val store = DemoDataStore()
        DemoSessionState.enable()
        val client = OkHttpClient.Builder()
            .addInterceptor(DemoModeInterceptor(store))
            .build()

        fun get(path: String): String {
            val req = Request.Builder().url("https://demo.invalid$path").build()
            client.newCall(req).execute().use { res ->
                assertEquals(200, res.code)
                return res.body!!.string()
            }
        }

        val me = json.decodeFromString<PersonInfo>(get("/v1/auth/me"))
        assertEquals(DemoSessionState.demoPerson.id, me.id)

        val dash = json.decodeFromString<DashboardSummaryDto>(get("/v1/dashboard/summary"))
        assertTrue(dash.accounts.isNotEmpty())
        assertTrue(dash.monthlySpend.size == 6)

        val txns = json.decodeFromString<PaginatedTransactionsDto>(get("/v1/transactions"))
        assertTrue(txns.total > 0)

        val ym = YearMonth.now().toString()
        val spend = json.decodeFromString<SpendSummaryDto>(get("/v1/spend/summary?month=$ym"))
        assertEquals(ym, spend.month)
        assertTrue(spend.categories.isNotEmpty())

        val bills = json.decodeFromString<BillsSummaryDto>(get("/v1/bills/summary"))
        assertTrue(bills.openCount > 0)

        val portfolio = json.decodeFromString<PortfolioSummaryDto>(get("/v1/investments/portfolio"))
        assertTrue(portfolio.holdings.isNotEmpty())
        assertTrue(portfolio.byType.any { it.holdingType == "crypto" })

        val insights = json.decodeFromString<List<InsightDto>>(get("/v1/insights"))
        assertTrue(insights.isNotEmpty())

        val loans = json.decodeFromString<LoansSummaryDto>(get("/v1/loans"))
        assertTrue(loans.loans.isNotEmpty())
    }

    @Test
    fun supportsCreatingManualTransactionInMemory() {
        val store = DemoDataStore()
        DemoSessionState.enable()
        val client = OkHttpClient.Builder()
            .addInterceptor(DemoModeInterceptor(store))
            .build()

        val payload = """{"account_id":"acc-hdfc","txn_date":"2026-12-23","amount":450.0,"direction":"debit","description":"Coffee Shop","category":"Dining"}"""
        val postReq = Request.Builder()
            .url("https://demo.invalid/v1/transactions")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(postReq).execute().use { res ->
            assertEquals(200, res.code)
        }

        val searchReq = Request.Builder()
            .url("https://demo.invalid/v1/transactions?search=Coffee")
            .build()
        client.newCall(searchReq).execute().use { res ->
            val result = json.decodeFromString<PaginatedTransactionsDto>(res.body!!.string())
            assertEquals(1, result.total)
            assertEquals("Coffee Shop", result.items.first().displayName)
        }
    }
}
