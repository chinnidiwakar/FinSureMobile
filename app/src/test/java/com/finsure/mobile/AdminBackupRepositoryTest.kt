package com.finsure.mobile

import com.finsure.mobile.core.network.ApiError
import com.finsure.mobile.core.network.ApiException
import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.NetworkModule
import com.finsure.mobile.core.util.BackupTooLargeException
import com.finsure.mobile.data.repository.AdminBackupRepository
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.Executors

class AdminBackupRepositoryTest {

    private lateinit var server: MockWebServer
    private var trackingBody: TrackingBody? = null

    private class TrackingBody(private val delegate: ResponseBody) : ResponseBody() {
        var closed = false
        val readThreads = mutableListOf<String>()

        override fun contentType() = delegate.contentType()
        override fun contentLength() = delegate.contentLength()

        override fun source(): BufferedSource {
            val trackingSource = object : ForwardingSource(delegate.source()) {
                override fun read(sink: Buffer, byteCount: Long): Long {
                    readThreads += Thread.currentThread().name
                    return super.read(sink, byteCount)
                }
            }
            return trackingSource.buffer()
        }

        override fun close() {
            closed = true
            delegate.close()
        }
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun repository(
        ioDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Unconfined,
        maxDownloadBytes: Long = 1024 * 1024,
    ): AdminBackupRepository {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val response = chain.proceed(chain.request())
                val original = response.body ?: return@addInterceptor response
                val tracking = TrackingBody(original)
                trackingBody = tracking
                response.newBuilder().body(tracking).build()
            }
            .build()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(client)
            .addConverterFactory(
                NetworkModule.provideJson().asConverterFactory("application/json".toMediaType()),
            )
            .build()
            .create(FinosApiService::class.java)
        return AdminBackupRepository(api, ioDispatcher, maxDownloadBytes)
    }

    @Test
    fun downloadsBytesFromSuccessfulResponse() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("PK\u0003\u0004backup-bytes"),
        )
        val result = repository().downloadBackupZip()
        assertTrue(result.isSuccess)
        assertEquals("PK\u0003\u0004backup-bytes", result.getOrThrow().toString(Charsets.ISO_8859_1))
        assertEquals("/v1/export/zip", server.takeRequest().path)
    }

    @Test
    fun non2xxResponseMapsToHttpFailure() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"detail":"nope"}"""))
        val result = repository().downloadBackupZip()
        assertTrue(result.isFailure)
        val error = (result.exceptionOrNull() as ApiException).error
        assertTrue(error is ApiError.Http && error.code == 500)
    }

    @Test
    fun unauthorizedResponseMapsToUnauthorized() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401))
        val result = repository().downloadBackupZip()
        assertTrue(result.isFailure)
        val error = (result.exceptionOrNull() as ApiException).error
        assertEquals(ApiError.Unauthorized, error)
    }

    @Test
    fun rejectsPayloadsAboveTheSizeCapAndClosesBody() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("0123456789"))
        val result = repository(maxDownloadBytes = 4).downloadBackupZip()
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is BackupTooLargeException)
        assertTrue(trackingBody?.closed == true)
    }

    @Test
    fun closesResponseBodyAfterSuccessfulRead() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("PK-data"))
        val result = repository().downloadBackupZip()
        assertTrue(result.isSuccess)
        assertTrue(trackingBody?.closed == true)
    }

    @Test
    fun readsBodyOnTheInjectedIoDispatcher() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("PK-dispatched"))
        val executor = Executors.newSingleThreadExecutor { r -> Thread(r, "backup-io-test") }
        val delegate = executor.asCoroutineDispatcher()
        val recording = RecordingDispatcher(delegate)
        try {
            val result = repository(ioDispatcher = recording).downloadBackupZip()
            assertTrue(result.isSuccess)
            assertTrue("expected the repository to dispatch I/O", recording.dispatches > 0)
            val threads = trackingBody?.readThreads.orEmpty()
            assertTrue("expected body reads, got $threads", threads.isNotEmpty())
        } finally {
            recording.close()
            executor.shutdownNow()
        }
    }

    /** Verifies the repository really switches onto the injected dispatcher for I/O. */
    private class RecordingDispatcher(
        private val delegate: kotlinx.coroutines.ExecutorCoroutineDispatcher,
    ) : kotlinx.coroutines.CoroutineDispatcher() {
        var dispatches = 0

        override fun dispatch(context: kotlin.coroutines.CoroutineContext, block: Runnable) {
            dispatches++
            delegate.dispatch(context, block)
        }

        fun close() = delegate.close()
    }

    @Test
    fun uploadsMultipartBackupFile() = runBlocking {
        server.enqueue(
            MockResponse().setBody(
                """{"accounts_imported":1,"transactions_imported":2,"bills_imported":3,"rules_imported":4}""",
            ),
        )
        val result = repository().importBackupZip("zip-bytes".toByteArray(), "backup.zip")
        assertTrue(result.isSuccess)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/export/import", request.path)
        assertTrue(request.getHeader("Content-Type")?.startsWith("multipart/form-data") == true)
        assertTrue(request.body.readUtf8().contains("zip-bytes"))
    }
}
