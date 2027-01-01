package com.finsure.mobile.feature.transactions

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.NetworkModule
import com.finsure.mobile.data.model.BulkEditRequest
import com.finsure.mobile.data.model.TransactionDto
import com.finsure.mobile.data.repository.TransactionsRepository
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.time.LocalDate

class LedgerActionsTest {
    private val server = MockWebServer()
    private val json = NetworkModule.provideJson()
    private lateinit var repo: TransactionsRepository
    private val manual = TransactionDto("t", "2027-01-01", source = "manual", amount = -0.30)

    @Before fun setup() {
        server.start()
        repo = TransactionsRepository(
            Retrofit.Builder().baseUrl(server.url("/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build().create(FinosApiService::class.java),
        )
    }

    @After fun close() = server.shutdown()

    @Test fun selectionRejectsHiddenAndNonManualDeletesAndDeduplicatesTransferLegs() {
        val leg = manual.copy(txnRef = "manual_xfer:x")
        val rows = listOf(leg, leg.copy(id = "u"), manual.copy(id = "v", source = "statement"))
        val state = TransactionsUiState(items = rows, selectedIds = setOf("t", "u"))
        assertEquals(listOf("t"), state.manualDeleteIds)
        assertTrue(state.copy(selectedIds = setOf("t", "v")).manualDeleteIds.isEmpty())
        assertTrue(state.copy(selectedIds = setOf("t", "missing")).manualDeleteIds.isEmpty())
        assertTrue(state.copy(selectedIds = emptySet()).manualDeleteIds.isEmpty())
        assertFalse(leg.canLink)
        assertFalse(manual.copy(transferPairId = "pair").canLink)
        assertTrue(manual.canLink)
    }

    @Test fun accountCategoryTypeAndCustomDatesSurvivePagination() = runBlocking {
        val state = TransactionsUiState(accountId = "wallet", category = "Travel", txnType = "loan_payment",
            merchant = " Store ", customFrom = "2026-12-01", customTo = "2027-01-01", tagId = "trip")
        for (page in 1..2) {
            server.enqueue(MockResponse().setBody("""{"items":[],"total":0}"""))
            state.fetchPage(repo, page).getOrThrow()
            val url = server.takeRequest().requestUrl!!
            assertEquals("$page", url.queryParameter("page"))
            assertEquals("wallet", url.queryParameter("account_id"))
            assertEquals("Travel", url.queryParameter("categories"))
            assertEquals("loan_payment", url.queryParameter("txn_type"))
            assertEquals("Store", url.queryParameter("merchant"))
            assertEquals("2026-12-01", url.queryParameter("from_date"))
            assertEquals("2027-01-01", url.queryParameter("to_date"))
            assertEquals("trip", url.queryParameter("tag_id"))
        }
    }

    @Test fun quickAddUsesSelectedDateAndTrimsOptionalFields() {
        val form = QuickAddState(amountInput = "9", description = "Ride", fromAccountId = "cash",
            date = "2026-12-10", merchant = " Taxi ", notes = " Airport ")
        val request = form.toRequest(LocalDate.of(2027, 1, 1))
        assertEquals("2026-12-10", request.txnDate)
        assertEquals("Taxi", request.merchant)
        assertEquals("Airport", request.notes)
        assertNotNull(form.copy(date = "2026-02-30").validate())
    }

    @Test fun omittedTagsAreUnchangedButExplicitEmptyListClearsThem() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"updated":1}"""))
        repo.bulkEdit(BulkEditRequest(listOf("t"), merchant = "")).getOrThrow()
        val change = server.takeRequest()
        assertEquals("/v1/transactions/bulk", change.path)
        assertEquals(json.parseToJsonElement("""{"ids":["t"],"merchant":""}"""),
            json.parseToJsonElement(change.body.readUtf8()))
        server.enqueue(MockResponse().setBody("""{"updated":2}"""))
        repo.bulkEdit(BulkEditRequest(listOf("t", "u"), "Food", "Lunch", tagIds = emptyList())).getOrThrow()
        val body = json.parseToJsonElement(server.takeRequest().body.readUtf8()).jsonObject
        assertEquals(json.parseToJsonElement("""{"ids":["t","u"],"user_category":"Food","notes":"Lunch","tag_ids":[]}"""), body)
        server.enqueue(MockResponse().setBody("""{"deleted":2}"""))
        repo.bulkDelete(listOf("t")).getOrThrow()
        assertEquals("/v1/transactions/bulk-delete", server.takeRequest().path)
    }

    @Test fun transferCandidatesAndPairActionsUseTransactionIds() = runBlocking {
        val other = """{"id":"u","txn_date":"2027-01-02","amount":"0.30"}"""
        server.enqueue(MockResponse().setBody("[$other]"))
        assertEquals("u", repo.transferCandidates("t").getOrThrow().single().id)
        assertEquals("/v1/transactions/t/transfer-candidates", server.takeRequest().path)
        server.enqueue(MockResponse().setBody("""{"id":"t","txn_date":"2027-01-01","transfer_pair_id":"pair"}"""))
        assertEquals("pair", repo.link("t", "u").getOrThrow().transferPairId)
        val link = server.takeRequest()
        assertEquals("/v1/transactions/link-transfer", link.path)
        assertEquals("""{"txn_id":"t","counter_txn_id":"u"}""", link.body.readUtf8())
        server.enqueue(MockResponse().setBody("""{"id":"t","txn_date":"2027-01-01"}"""))
        assertNull(repo.unlink("t").getOrThrow().transferPairId)
        val unlink = server.takeRequest()
        assertEquals("/v1/transactions/unlink-transfer", unlink.path)
        assertEquals("""{"txn_id":"t"}""", unlink.body.readUtf8())
    }

    @Test fun splitsRequireTwoPositiveAmountsWithExactTotalAndPreserveMetadata() = runBlocking {
        val a = SplitDraft("0.10", "Food", "Lunch", "Cafe")
        val b = SplitDraft("0.20", "Travel")
        assertNull(listOf(a).splitRequest(-0.10))
        assertNull(listOf(a, b).splitRequest(-0.31))
        assertNull(listOf(a.copy(amount = "0"), b).splitRequest(-0.20))
        assertNull(listOf(a.copy(category = " "), b).splitRequest(-0.30))
        val request = listOf(a, b).splitRequest(-0.30)!!
        server.enqueue(MockResponse().setBody("""[{"amount":"0.10","category":"Food"},{"amount":"0.20","category":"Travel"}]"""))
        assertEquals(0.10, repo.replaceSplits("t", request).getOrThrow().first().amount, 0.0)
        val put = server.takeRequest()
        assertEquals("PUT", put.method)
        assertEquals("/v1/transactions/t/splits", put.path)
        val body = put.body.readUtf8()
        assertTrue(body.contains("\"notes\":\"Lunch\""))
        assertTrue(body.contains("\"subcategory\":\"Cafe\""))
        server.enqueue(MockResponse().setResponseCode(204))
        repo.clearSplits("t").getOrThrow()
        assertEquals("DELETE", server.takeRequest().method)
    }

    @Test fun tagsAndReceiptActionsStayScopedToSelectedTransaction() = runBlocking {
        server.enqueue(MockResponse().setBody("[]"))
        repo.setTags("t", emptyList()).getOrThrow()
        val tags = server.takeRequest()
        assertEquals("/v1/tags/transactions/t", tags.path)
        assertEquals("""{"tag_ids":[]}""", tags.body.readUtf8())
        server.enqueue(MockResponse().setBody("""{"id":"a","filename":"note.txt"}"""))
        repo.uploadReceipt("t", "note.txt", "text/plain", "hello".byteInputStream()).getOrThrow()
        val post = server.takeRequest()
        assertEquals("/v1/transactions/t/attachments", post.path)
        assertTrue(post.body.readUtf8().contains("name=\"file\"; filename=\"note.txt\""))
        server.enqueue(MockResponse().setBody("hello"))
        assertEquals("hello", repo.downloadReceipt("t", "a").getOrThrow().decodeToString())
        assertEquals("/v1/transactions/t/attachments/a/download", server.takeRequest().path)
        server.enqueue(MockResponse().setResponseCode(404))
        assertTrue(repo.deleteReceipt("t", "a").isFailure)
        assertEquals("/v1/transactions/t/attachments/a", server.takeRequest().path)
    }
}
