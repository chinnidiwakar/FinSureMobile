package com.finsure.mobile.feature.transactions

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.NetworkModule
import com.finsure.mobile.data.model.TransactionDto
import com.finsure.mobile.data.repository.TransactionsRepository
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class LedgerTest {
    private val json = NetworkModule.provideJson()
    private val server = MockWebServer()
    private lateinit var repository: TransactionsRepository
    private val row = """{"id":"t","txn_date":"2027-01-01","merchant_id":"m","amount":"-0.30"}"""

    @Before fun setup() {
        server.start()
        repository = TransactionsRepository(
            Retrofit.Builder().baseUrl(server.url("/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build().create(FinosApiService::class.java),
        )
    }

    @After fun close() = server.shutdown()

    @Test fun ledgerRetainsMatchedMerchant() {
        val transaction = json.decodeFromString<TransactionDto>(row)
        val encoded = json.parseToJsonElement(json.encodeToString(transaction)).jsonObject
        assertEquals("m", encoded["merchant_id"]?.jsonPrimitive?.content)
    }

    @Test fun clearingAccountOmitsUuidQueryParameter() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"items":[],"total":0,"page":1,"page_size":50}"""))
        repository.list(page = 1, accountId = "").getOrThrow()
        assertNull(server.takeRequest().requestUrl!!.queryParameter("account_id"))
    }

    @Test fun quickAddRejectsNonFiniteAmounts() {
        val form = QuickAddState(amountInput = "NaN", description = "Gift", fromAccountId = "cash")
        assertNotNull(form.validate())
    }
}
