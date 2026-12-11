package com.finsure.mobile

import com.finsure.mobile.core.network.ApiError
import com.finsure.mobile.core.network.ApiException
import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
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
        assertEquals(ApiError.Network, error)
    }
}
