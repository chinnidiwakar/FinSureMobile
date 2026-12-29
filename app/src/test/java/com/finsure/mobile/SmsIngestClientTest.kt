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
        repository = SmsIngestRepository(api)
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
    fun otpsAndSecretsNeverLeaveThePhone() {
        server.enqueue(MockResponse().setBody("""{"senders":[{"pattern":"hdfcbk","provider":"HDFC","kind":"bank"}]}"""))
        server.enqueue(MockResponse().setBody("""{"status":"inserted","id":"e1"}"""))
        val inbox = listOf(
            InboxSms("VM-HDFCBK-S", "Rs 500 debited from a/c XX1234", 1_700_000_000_000L),
            InboxSms("VM-HDFCBK-S", "123456 is your OTP for txn. Do not share.", 1_700_000_050_000L),
            InboxSms("VM-HDFCBK-S", "Your verification code is 998877", 1_700_000_060_000L),
        )

        val result = runBlocking {
            SmsIngestClient(repository).ingest(inbox, apiKey = "k-123")
        }

        assertEquals(1, result.matched) // only the debit
        assertEquals(1, result.forwarded)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun aFailedSenderFetchUsesTheDeviceFallback() {
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setBody("""{"status":"inserted","id":"e1"}"""))
        val result = runBlocking {
            SmsIngestClient(repository).ingest(messages, apiKey = "bad")
        }
        // hdfcbk is in the fallback list, so the HDFC SMS still goes; the other one never does.
        assertEquals(1, result.matched)
        assertEquals(1, result.forwarded)
        assertEquals(0, result.failed)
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

    @Test
    fun aBlankPatternNeverMatchesEverything() {
        server.enqueue(
            MockResponse().setBody(
                """{"senders":[{"pattern":"","provider":"x","kind":"bank"},{"pattern":"hdfcbk","provider":"HDFC","kind":"bank"}]}""",
            ),
        )
        server.enqueue(MockResponse().setBody("""{"status":"inserted","id":"e1"}"""))

        val result = runBlocking {
            SmsIngestClient(repository).ingest(messages, apiKey = "k-123")
        }

        // Only the one HDFC SMS leaves the phone; the "order shipped" one does not.
        assertEquals(1, result.matched)
        assertEquals(1, result.forwarded)
        assertEquals(2, server.requestCount) // senders fetch + one post
    }

    @Test
    fun anEmptyServerListSendsNothing() {
        // The server answered, and it has no sender rules: that is a "no", not a "use the device list".
        server.enqueue(MockResponse().setBody("""{"senders":[]}"""))

        val result = runBlocking {
            SmsIngestClient(repository).ingest(messages, apiKey = "k-123")
        }

        assertEquals(0, result.matched)
        assertEquals(0, result.forwarded)
        assertEquals(1, server.requestCount) // only the senders fetch
    }

    @Test
    fun serverErrorStatusCountsAsFailedNotSkipped() {
        server.enqueue(MockResponse().setBody("""{"senders":[{"pattern":"hdfcbk","provider":"HDFC","kind":"bank"}]}"""))
        server.enqueue(MockResponse().setBody("""{"status":"error","id":"e1"}"""))
        val inbox = listOf(InboxSms("VM-HDFCBK-S", "Rs 500 debited from a/c XX1234", 1_700_000_000_000L))

        val result = runBlocking {
            SmsIngestClient(repository).ingest(inbox, apiKey = "k-123")
        }

        assertEquals(1, result.matched)
        assertEquals(0, result.forwarded)
        assertEquals(1, result.failed)
        assertEquals(0, result.skipped)
    }

    @Test
    fun skippedAndUnresolvedStatusesCountAsSkippedFailures() {
        server.enqueue(MockResponse().setBody("""{"senders":[{"pattern":"hdfcbk","provider":"HDFC","kind":"bank"}]}"""))
        server.enqueue(MockResponse().setBody("""{"status":"skipped","id":"e1"}"""))
        server.enqueue(MockResponse().setBody("""{"status":"unresolved_account","id":"e2"}"""))
        val inbox = listOf(
            InboxSms("VM-HDFCBK-S", "Rs 500 debited from a/c XX1234", 1_700_000_000_000L),
            InboxSms("VM-HDFCBK-S", "Rs 900 debited from a/c XX1234", 1_700_000_100_000L),
        )

        val result = runBlocking {
            SmsIngestClient(repository).ingest(inbox, apiKey = "k-123")
        }

        assertEquals(2, result.matched)
        assertEquals(0, result.forwarded)
        assertEquals(2, result.failed)
        assertEquals(2, result.skipped)
    }

    @Test
    fun duplicatesAndMergedStatusesCountAsForwarded() {
        server.enqueue(MockResponse().setBody("""{"senders":[{"pattern":"hdfcbk","provider":"HDFC","kind":"bank"}]}"""))
        server.enqueue(MockResponse().setBody("""{"status":"duplicate","id":"e1"}"""))
        server.enqueue(MockResponse().setBody("""{"status":"merged","id":"e2"}"""))
        val inbox = listOf(
            InboxSms("VM-HDFCBK-S", "Rs 500 debited from a/c XX1234", 1_700_000_000_000L),
            InboxSms("VM-HDFCBK-S", "Rs 900 debited from a/c XX1234", 1_700_000_100_000L),
        )

        val result = runBlocking {
            SmsIngestClient(repository).ingest(inbox, apiKey = "k-123")
        }

        assertEquals(2, result.matched)
        assertEquals(2, result.forwarded)
        assertEquals(0, result.failed)
        assertEquals(0, result.skipped)
    }
}
