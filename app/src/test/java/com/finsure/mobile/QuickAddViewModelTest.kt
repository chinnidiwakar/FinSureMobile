package com.finsure.mobile

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.NetworkModule
import com.finsure.mobile.data.repository.HoldingsRepository
import com.finsure.mobile.data.repository.TransactionsRepository
import com.finsure.mobile.feature.transactions.QuickAddMode
import com.finsure.mobile.feature.transactions.QuickAddState
import com.finsure.mobile.feature.transactions.QuickAddUiState
import com.finsure.mobile.feature.transactions.QuickAddViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@OptIn(ExperimentalCoroutinesApi::class)
class QuickAddViewModelTest {

    private lateinit var server: MockWebServer
    private lateinit var api: FinosApiService
    private lateinit var viewModel: QuickAddViewModel

    private val holdingsJson =
        """[{"id":"w-cash","nickname":"Cash","holding_type":"wallet"},
           {"id":"a-hdfc","nickname":"HDFC Savings","holding_type":"savings_account"}]"""

    private val createdJson =
        """{"id":"t1","txn_date":"2026-12-17","amount":250.0,"account_id":"a-hdfc","source":"manual"}"""

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(
                NetworkModule.provideJson().asConverterFactory("application/json".toMediaType()),
            )
            .build()
            .create(FinosApiService::class.java)
        viewModel = QuickAddViewModel(TransactionsRepository(api), HoldingsRepository(api))
    }

    @After
    fun tearDown() {
        server.shutdown()
        Dispatchers.resetMain()
    }

    /** The MockWebServer callback resumes off the test scheduler, so wait on state, not virtual time. */
    private fun awaitState(predicate: (QuickAddUiState) -> Boolean): QuickAddUiState = runBlocking {
        withTimeout(5_000) { viewModel.uiState.first(predicate) }
    }

    private fun awaitAccounts(): QuickAddUiState = awaitState { it.accounts.isNotEmpty() || it.errorMessage != null }

    private fun validState() = QuickAddState(
        mode = QuickAddMode.EXPENSE,
        amountInput = "250",
        description = "Auto",
        fromAccountId = "a-hdfc",
        availableAccounts = viewModel.uiState.value.accounts,
    )

    @Test
    fun loadsAccountsMappingWallets() {
        server.enqueue(MockResponse().setBody(holdingsJson))
        val state = awaitAccounts()
        assertEquals(2, state.accounts.size)
        assertTrue(state.accounts.first { it.id == "w-cash" }.isWallet)
        assertFalse(state.accounts.first { it.id == "a-hdfc" }.isWallet)
        // Only real accounts: the backend keeps investments and FDs off this list
        // when accounts_only is set, so the picker can't offer "HDFC Gold" as a source.
        assertEquals("/v1/holdings?accounts_only=true", server.takeRequest().path)
    }

    @Test
    fun invalidFormShowsErrorWithoutNetworkCall() {
        server.enqueue(MockResponse().setBody(holdingsJson))
        awaitAccounts()
        var done = false
        viewModel.submit(validState().copy(amountInput = "")) { done = true }
        assertEquals("Enter an amount", viewModel.uiState.value.errorMessage)
        assertFalse(done)
        assertEquals(1, server.requestCount) // only the holdings request
    }

    @Test
    fun successfulSubmitClosesAndResets() {
        server.enqueue(MockResponse().setBody(holdingsJson))
        awaitAccounts()
        server.enqueue(MockResponse().setBody(createdJson))
        val done = CompletableDeferred<Unit>()
        viewModel.submit(validState()) { done.complete(Unit) }
        runBlocking { withTimeout(5_000) { done.await() } }
        awaitState { !it.isSubmitting }
        assertNull(viewModel.uiState.value.errorMessage)

        server.takeRequest() // holdings
        val create = server.takeRequest()
        assertEquals("POST", create.method)
        assertEquals("/v1/transactions", create.path)
        val body = create.body.readUtf8()
        assertTrue(body.contains("\"direction\":\"debit\""))
        assertTrue(body.contains("\"amount\":250.0"))
        assertTrue(body.contains("\"account_id\":\"a-hdfc\""))
    }

    @Test
    fun doubleSubmitSendsOneRequest() {
        server.enqueue(MockResponse().setBody(holdingsJson))
        awaitAccounts()
        server.enqueue(MockResponse().setBody(createdJson))
        viewModel.submit(validState()) {}
        viewModel.submit(validState()) {} // ignored: the first is still in flight
        awaitState { !it.isSubmitting && server.requestCount >= 2 }
        assertEquals(2, server.requestCount) // holdings + exactly one create
    }

    @Test
    fun backendRejectionShowsErrorAndKeepsSheetOpen() {
        server.enqueue(MockResponse().setBody(holdingsJson))
        awaitAccounts()
        server.enqueue(
            MockResponse().setResponseCode(400).setBody("""{"detail":"amount must be > 0"}"""),
        )
        var done = false
        viewModel.submit(validState()) { done = true }
        val state = awaitState { !it.isSubmitting && it.errorMessage != null }
        assertFalse(done)
        assertTrue(state.errorMessage != null)
    }

    @Test
    fun accountsLoadFailureLeavesListEmptyWithError() {
        server.enqueue(MockResponse().setResponseCode(500))
        val state = awaitAccounts()
        assertTrue(state.accounts.isEmpty())
        assertTrue(state.errorMessage != null)
    }
}
