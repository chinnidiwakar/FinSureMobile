package com.finsure.mobile

import com.finsure.mobile.core.network.ApiError
import com.finsure.mobile.core.network.ApiException
import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.ManualTransactionRequest
import com.finsure.mobile.data.repository.TransactionsRepository
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class ApiContractTest {

    private lateinit var server: MockWebServer
    private lateinit var api: FinosApiService

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(FinosApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun unauthenticatedMeReturnsJsonNull() = runBlocking {
        server.enqueue(MockResponse().setBody("null"))
        val element = api.me()
        assertEquals(JsonNull, element)
    }

    @Test
    fun logoutDecodesObjectBody() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"ok":true}"""))
        val element = api.logout()
        assertTrue(element is JsonObject)
    }

    @Test
    fun unauthorizedMapsToApiError() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401))
        val result = safeApiCall { api.getDashboardSummary() }
        assertTrue(result.isFailure)
        val error = (result.exceptionOrNull() as ApiException).error
        assertEquals(ApiError.Unauthorized, error)
    }

    @Test
    fun networkFailureMapsToNetworkError() = runBlocking {
        server.shutdown()
        val result = safeApiCall { api.getDashboardSummary() }
        assertTrue(result.isFailure)
        val error = (result.exceptionOrNull() as ApiException).error
        assertTrue(error is ApiError.Network)
    }

    @Test
    fun createTransactionPostsToTransactions() = runBlocking {
        server.enqueue(
            MockResponse().setBody(
                """{"id":"t1","txn_date":"2026-12-17","amount":250.0,"account_id":"a1","source":"manual"}""",
            ),
        )
        val created = api.createTransaction(
            ManualTransactionRequest(
                accountId = "a1",
                txnDate = "2026-12-17",
                amount = 250.0,
                direction = "debit",
                description = "Chai",
            ),
        )
        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals("/v1/transactions", recorded.path)
        val body = recorded.body.readUtf8()
        assertTrue(body.contains("\"direction\":\"debit\""))
        assertTrue(body.contains("\"amount\":250.0"))
        assertEquals("t1", created.id)
        assertEquals("manual", created.source)
    }

    @Test
    fun deleteTransactionSendsDeleteWithId() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))
        val response = api.deleteTransaction("t1")
        val recorded = server.takeRequest()
        assertEquals("DELETE", recorded.method)
        assertEquals("/v1/transactions/t1", recorded.path)
        assertTrue(response.isSuccessful)
    }

    @Test
    fun deleteTransactionFailureSurfacesAsHttpError() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"detail":"manual only"}"""))
        val repository = TransactionsRepository(api)
        val result = repository.delete("t1")
        assertTrue(result.isFailure)
        val error = (result.exceptionOrNull() as ApiException).error
        assertTrue(error is ApiError.Http && error.code == 403)
    }
}
