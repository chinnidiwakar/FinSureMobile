package com.finsure.mobile

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.NetworkModule
import com.finsure.mobile.core.sms.InboxSms
import com.finsure.mobile.core.sms.SmsIngestClient
import com.finsure.mobile.data.repository.SmsIngestRepository
import com.finsure.mobile.data.repository.TransactionsRepository
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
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

class SmsIngestClientTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: SmsIngestRepository

    private val messages = listOf(
        InboxSms("VM-HDFCBK-S", "Rs 500 debited from a/c XX1234", 1_700_000_000_000L),
        InboxSms("AD-AMZNIN", "Your order shipped", 1_700_000_100_000L),
    )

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
        repository = SmsIngestRepository(api, TransactionsRepository(api))
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun postsOneRequestPerBankSmsWithTheKey() {
        server.enqueue(MockResponse().setBody("""{"senders":[{"pattern":"hdfcbk","provider":"HDFC","kind":"bank"}]}"""))
        server.enqueue(MockResponse().setBody("""{"status":"inserted","id":"e1"}"""))

        val result = runBlocking {
            SmsIngestClient(repository).ingest(messages, apiKey = "k-123")
        }

        assertEquals("/v1/ingest/sms/senders", server.takeRequest().path)
        val post = server.takeRequest()
        assertEquals("POST", post.method)
        assertEquals("/v1/ingest/sms", post.path)
        assertEquals("k-123", post.getHeader("X-API-Key"))
        val body = post.body.readUtf8()
        assertTrue(body.contains("Rs 500 debited"))
        assertTrue(body.contains("\"sender\":\"VM-HDFCBK-S\""))
        assertTrue(body.contains("\"received_at\":"))

        // The non-bank sender is filtered out before it ever leaves the phone.
        assertEquals(1, result.matched)
        assertEquals(1, result.forwarded)
        assertEquals(0, result.failed)
    }

    @Test
    fun noSendersLeavesTheInboxUnread() {
        server.enqueue(MockResponse().setResponseCode(401))
        val result = runBlocking {
            SmsIngestClient(repository).ingest(messages, apiKey = "bad")
        }
        assertEquals(0, result.forwarded)
        assertTrue(result.error != null)
    }

    @Test
    fun aRejectedSmsCountsAsFailed() {
        server.enqueue(MockResponse().setBody("""{"senders":[{"pattern":"hdfcbk","provider":"HDFC","kind":"bank"}]}"""))
        server.enqueue(MockResponse().setResponseCode(500))
        val result = runBlocking {
            SmsIngestClient(repository).ingest(messages, apiKey = "k-123")
        }
        assertEquals(1, result.matched)
        assertEquals(0, result.forwarded)
        assertEquals(1, result.failed)
    }
}
