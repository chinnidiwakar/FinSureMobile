package com.finsure.mobile

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.NetworkModule
import com.finsure.mobile.data.repository.HoldingsRepository
import com.finsure.mobile.data.repository.TransactionsRepository
import com.finsure.mobile.feature.accounts.reconcileWalletBalance
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class ReconcileSaveTest {

    private lateinit var server: MockWebServer
    private lateinit var transactions: TransactionsRepository
    private lateinit var holdings: HoldingsRepository

    private val createdTxn = """{"id":"t1","txn_date":"2026-12-17","amount":-1550.0,"source":"manual"}"""
    private val wallet = """{"id":"w-cash","nickname":"Cash","holding_type":"wallet","current_balance":"450.00"}"""

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(
                NetworkModule.provideJson().asConverterFactory("application/json".toMediaType()),
            )
            .build()
            .create(FinosApiService::class.java)
        transactions = TransactionsRepository(api)
        holdings = HoldingsRepository(api)
    }

    @After
    fun tearDown() = server.shutdown()

    private fun save(entered: String, logDifference: Boolean) = runBlocking {
        reconcileWalletBalance(
            transactions = transactions,
            holdings = holdings,
            accountId = "w-cash",
            currentBalance = 2000.0,
            enteredBalance = entered.toDouble(),
            asOfDate = "2026-12-17",
            logDifference = logDifference,
        )
    }

    @Test
    fun logsTheDifferenceBeforePinningTheBalance() {
        server.enqueue(MockResponse().setBody(createdTxn))
        server.enqueue(MockResponse().setBody(wallet))

        val outcome = save("450", logDifference = true)

        // The log must land first: the backend moves the wallet by the txn amount,
        // and the pin then upserts the date to exactly what the user typed.
        val create = server.takeRequest()
        assertEquals("POST", create.method)
        assertEquals("/v1/transactions", create.path)
        val body = create.body.readUtf8()
        assertTrue(body.contains("\"direction\":\"debit\""))
        assertTrue(body.contains("\"amount\":1550.0")) // magnitude, not the signed delta
        assertTrue(body.contains("\"account_id\":\"w-cash\""))

        assertEquals("/v1/holdings/w-cash/valuations", server.takeRequest().path)

        assertEquals(-1550.0, outcome.loggedDelta!!, 0.01)
        assertNull(outcome.logError)
        assertNull(outcome.saveError)
    }

    @Test
    fun upwardDifferenceLogsIncome() {
        server.enqueue(MockResponse().setBody(createdTxn))
        server.enqueue(MockResponse().setBody(wallet))

        save("2300", logDifference = true)

        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("\"direction\":\"credit\""))
        assertTrue(body.contains("\"amount\":300.0"))
        server.takeRequest()
    }

    @Test
    fun noToggleMeansNoTransaction() {
        server.enqueue(MockResponse().setBody(wallet))

        val outcome = save("450", logDifference = false)

        assertEquals("/v1/holdings/w-cash/valuations", server.takeRequest().path)
        assertNull(outcome.loggedDelta)
    }

    @Test
    fun matchingBalanceLogsNothing() {
        server.enqueue(MockResponse().setBody(wallet))

        val outcome = save("2000", logDifference = true)

        assertEquals("/v1/holdings/w-cash/valuations", server.takeRequest().path) // never a ₹0 transaction
        assertNull(outcome.loggedDelta)
    }

    @Test
    fun failedLogStillSavesTheBalance() {
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"detail":"amount must be > 0"}"""))
        server.enqueue(MockResponse().setBody(wallet))

        val outcome = save("450", logDifference = true)

        server.takeRequest() // the failed create
        assertEquals("/v1/holdings/w-cash/valuations", server.takeRequest().path) // balance still saved
        assertNotNull(outcome.logError)
        assertNull(outcome.saveError)
        assertNull(outcome.loggedDelta)
    }

    @Test
    fun failedSaveReportsTheSaveError() {
        server.enqueue(MockResponse().setBody(createdTxn))
        server.enqueue(MockResponse().setResponseCode(500))

        val outcome = save("450", logDifference = true)

        assertNotNull(outcome.saveError)
    }

    @Test
    fun backdatedReconcileStillBecomesTheCurrentBalance() {
        // The wallet's latest balance is 2026-12-17. A pin at an older date would never
        // show up as the current balance, so the correction would be silently lost.
        server.enqueue(MockResponse().setBody(createdTxn))
        server.enqueue(MockResponse().setBody(wallet))

        val outcome = runBlocking {
            reconcileWalletBalance(
                transactions = transactions,
                holdings = holdings,
                accountId = "w-cash",
                currentBalance = 2000.0,
                enteredBalance = 450.0,
                asOfDate = "2026-12-10",
                latestBalanceDate = "2026-12-17",
                logDifference = true,
            )
        }

        server.takeRequest() // the log
        val pin = server.takeRequest()
        assertEquals("/v1/holdings/w-cash/valuations", pin.path)
        assertTrue(pin.body.readUtf8().contains("2026-12-17")) // not the older date
        assertNull(outcome.saveError)
    }
}
