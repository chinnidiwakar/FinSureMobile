package com.finsure.mobile

import com.finsure.mobile.core.network.ApiError
import com.finsure.mobile.core.network.ApiException
import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.NetworkModule
import com.finsure.mobile.core.sms.SmsIngestOutcome
import com.finsure.mobile.data.repository.SmsIngestRepository
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class SmsIngestRepositoryOutcomeTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: SmsIngestRepository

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
        repository = SmsIngestRepository(api)
    }

    @After
    fun tearDown() = server.shutdown()

    private fun ingestOnce(body: String): SmsIngestOutcome {
        server.enqueue(MockResponse().setBody(body))
        val result = runBlocking {
            repository.ingest("k-123", "VM-HDFCBK-S", "Rs 500 debited", 1_700_000_000_000L)
        }
        assertTrue(result.isSuccess)
        return result.getOrThrow()
    }

    @Test
    fun statusMatrixMapsToOutcomes() {
        for (status in listOf("parsed", "ok", "inserted", "merged", "duplicate")) {
            assertEquals(status, SmsIngestOutcome.ACCEPTED, ingestOnce("""{"status":"$status","id":"e1"}"""))
        }
        assertEquals(SmsIngestOutcome.RETRYABLE, ingestOnce("""{"status":"error","id":"e1"}"""))
        assertEquals(SmsIngestOutcome.NON_RETRYABLE, ingestOnce("""{"status":"skipped","id":"e1"}"""))
        assertEquals(SmsIngestOutcome.NON_RETRYABLE, ingestOnce("""{"status":"unresolved_account","id":"e1"}"""))
        assertEquals(SmsIngestOutcome.UNKNOWN, ingestOnce("""{"status":"","id":"e1"}"""))
        assertEquals(SmsIngestOutcome.UNKNOWN, ingestOnce("""{"status":"brand_new","id":"e1"}"""))
    }

    @Test
    fun ingestPostsKeyAndBody() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"status":"inserted","id":"e1"}"""))
        repository.ingest("k-123", "VM-HDFCBK-S", "Rs 500 debited", 1_700_000_000_000L)
        val post = server.takeRequest()
        assertEquals("POST", post.method)
        assertEquals("/v1/ingest/sms", post.path)
        assertEquals("k-123", post.getHeader("X-API-Key"))
        val body = post.body.readUtf8()
        assertTrue(body.contains("Rs 500 debited"))
        assertTrue(body.contains("\"sender\":\"VM-HDFCBK-S\""))
    }

    @Test
    fun http401MapsToUnauthorizedFailure() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401))
        val result = repository.ingest("bad", "VM-HDFCBK-S", "Rs 500 debited", 1_700_000_000_000L)
        assertTrue(result.isFailure)
        val error = (result.exceptionOrNull() as ApiException).error
        assertEquals(ApiError.Unauthorized, error)
    }

    @Test
    fun http500MapsToRetryableHttpFailure() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(500))
        val result = repository.ingest("k-123", "VM-HDFCBK-S", "Rs 500 debited", 1_700_000_000_000L)
        assertTrue(result.isFailure)
        val error = (result.exceptionOrNull() as ApiException).error
        assertTrue(error is ApiError.Http && error.code == 500)
    }
}
