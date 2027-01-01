package com.finsure.mobile.feature.settings

import com.finsure.mobile.core.network.ApiError
import com.finsure.mobile.core.network.ApiException
import com.finsure.mobile.core.network.NetworkModule
import com.finsure.mobile.data.model.*
import com.finsure.mobile.data.repository.CategoriesRepository
import com.finsure.mobile.data.repository.ImportCatalogRepository
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class ImportCatalogTest {
    private val server = MockWebServer()
    private lateinit var catalog: ImportCatalogRepository
    private lateinit var categories: CategoriesRepository

    @Before fun setUp() {
        server.start()
        val retrofit = NetworkModule.provideRetrofit(okhttp3.OkHttpClient(), NetworkModule.provideJson())
            .newBuilder().baseUrl(server.url("/")).build()
        val api = NetworkModule.provideFinosApiService(retrofit)
        catalog = ImportCatalogRepository(api)
        categories = CategoriesRepository(api)
    }

    @After fun tearDown() = server.shutdown()

    @Test fun csvAiIsOptInAndFallbackStillSupportsMapping() = runBlocking {
        val preview = """{"headers":["When","Memo","Value"],"suggested_mapping":{"date":"When","description":"Memo","amount":"Value","credit":null},"date_format":"DD/MM/YYYY","amount_mode":"signed","row_count":1}"""
        server.enqueue(MockResponse().setBody(preview))
        server.enqueue(MockResponse().setBody(preview.dropLast(1) + ""","ai_used":false,"ai_message":"Unavailable"}"""))
        val csv = "When,Memo,Value\n01/01/2027,Test,-2"
        val local = catalog.preview(csv).getOrThrow()
        assertFalse(local.aiUsed)
        val request = server.takeRequest()
        assertEquals("/v1/imports/preview?use_ai=false", request.path)
        assertTrue(request.body.readUtf8().contains("name=\"file\""))
        val fallback = catalog.preview(csv, true).getOrThrow()
        assertEquals("/v1/imports/preview?use_ai=true", server.takeRequest().path)
        assertEquals("Unavailable", fallback.aiMessage)
        val mapping = CsvMapping.from(fallback)
        assertNull(mapping.error)
        assertNotNull(mapping.copy(mode = "debit_credit").error)
        assertNotNull(mapping.copy(columns = mapping.columns + ("amount" to "Memo")).error)
        val split = mapping.copy(mode = "debit_credit", columns = mapping.columns + ("credit" to "Value"))
        assertEquals(mapOf("date" to "When", "description" to "Memo", "credit" to "Value"), split.active)
    }

    @Test fun reviewOrdersErrorsByLineSkipsThemAndCommitsOnlyEditedFields() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"rows":[{"line":3,"txn_date":"2027-01-01","description":"Before","amount":"5.00"}],"errors":[{"line":2,"error":"bad date","raw":{"D":"bad","M":"Example","A":"-2"}}]}"""))
        val mapping = CsvMapping(mapOf("date" to "D", "description" to "M", "amount" to "A"), "YYYY-MM-DD", "signed")
        val review = catalog.parse("D,M,A\nbad,Example,-2\n2027-01-01,Before,5.00", mapping).getOrThrow().review(mapping)
        assertEquals("/v1/imports/parse", server.takeRequest().path)
        assertEquals(2, review.first().row.line)
        assertEquals("bad date", review.first().parseError)
        assertTrue(review.first().skip)
        assertEquals("Example", review.first().row.description)
        assertEquals("-2", review.first().row.amount)
        assertNotNull(review.first().copy(skip = false).error)
        assertNull(review.first().copy(skip = false, row = review.first().row.copy(date = "2027-01-02")).error)
        val edited = review.last().copy(row = CsvRow("2027-01-03", "-21.30", "After", "Cafe", "Food", "Lunch", 3))
        assertEquals(1, server.requestCount)
        server.enqueue(MockResponse().setBody("""{"inserted":1,"skipped":0}"""))
        assertEquals(1, catalog.commit("a", listOf(review.first(), edited)).getOrThrow().inserted)
        val commit = server.takeRequest()
        assertEquals("/v1/imports/commit", commit.path)
        assertEquals(
            Json.parseToJsonElement("""{"account_id":"a","rows":[{"txn_date":"2027-01-03","amount":"-21.30","description":"After","merchant":"Cafe","category":"Food","notes":"Lunch"}]}"""),
            Json.parseToJsonElement(commit.body.readUtf8()),
        )
    }

    @Test fun debitCreditErrorsPrefillASignedAmountWhenOnlyOneSideHasValue() {
        assertEquals("-12.5", debitCreditAmount("12.50", ""))
        assertEquals("40.3", debitCreditAmount("0.00", "40.30"))
        assertEquals("", debitCreditAmount("12.50", "1.00"))
        val mapping = CsvMapping(mapOf("date" to "D", "description" to "M", "debit" to "Dr", "credit" to "Cr"), "YYYY-MM-DD", "debit_credit")
        val review = CsvParseResultDto(
            errors = listOf(CsvParseErrorDto(2, "bad date", mapOf("D" to "bad", "M" to "Coffee", "Dr" to "12.50", "Cr" to ""))),
        ).review(mapping)
        assertEquals("-12.5", review.single().row.amount)
    }

    @Test fun invalidAndSkippedRowsCannotBeCommitted() {
        val item = CsvReviewRow(CsvRow("2027-02-28", "-0.50", "Test"))
        assertNull(item.error)
        for (amount in listOf("NaN", "Infinity", "", "1e99", "0")) {
            assertNotNull(item.copy(row = item.row.copy(amount = amount)).error)
        }
        assertNotNull(item.copy(row = item.row.copy(date = "2027-02-29")).error)
        assertNotNull(item.copy(row = item.row.copy(description = " ")).error)
        assertNull(commitRequest("a", listOf(item.copy(skip = true))))
        assertNull(commitRequest("a", listOf(item, item.copy(row = item.row.copy(amount = "")))))
        assertNull(commitRequest("", listOf(item)))
    }

    @Test fun clearingMerchantDefaultsAndAliasesDoesNotOmitPatchKeys() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"id":"m","person_id":"p","canonical_name":"Cafe","aliases":["Old"]}"""))
        val input = MerchantWrite("Cafe", emptyList(), null)
        assertEquals(listOf("Old"), catalog.saveMerchant("m", input).getOrThrow().aliases)
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("/v1/merchants/m", patch.path)
        assertEquals(Json.parseToJsonElement("""{"canonical_name":"Cafe","aliases":[],"default_category":null}"""), Json.parseToJsonElement(patch.body.readUtf8()))
        assertEquals(1, server.requestCount)
    }

    @Test fun historyRejectsEmptyOversizedOrUnseenSelectionsAndReportsStaleMatches() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"items":[{"id":"t","txn_date":"2027-01-01","amount":"-12.34"},{"id":"u","txn_date":"2027-01-02"}],"total":102}"""))
        val page = catalog.matches("m", 100).getOrThrow()
        assertEquals("/v1/merchants/m/matches?limit=100&offset=100", server.takeRequest().path)
        assertEquals(-12.34, page.items.first().amount, 0.0)
        assertNull(page.selection(emptySet()))
        assertNull(page.selection(setOf("t", "foreign")))
        val many = (1..201).map { TransactionDto("$it", "2027-01-01") }
        assertNull(MerchantMatches(many, 201).selection(many.map { it.id }.toSet()))
        server.enqueue(MockResponse().setResponseCode(409))
        val result = catalog.applyMatches("m", page.selection(setOf("u"))!!)
        val post = server.takeRequest()
        assertEquals("/v1/merchants/m/apply", post.path)
        assertEquals("""{"ids":["u"]}""", post.body.readUtf8())
        assertEquals(409, ((result.exceptionOrNull() as ApiException).error as ApiError.Http).code)
    }

    @Test fun dateWindowSupportsOpenBoundsAndRejectsImpossibleDates() = runBlocking {
        assertFalse(validWindow("2027-02-29", ""))
        assertFalse(validWindow("2027-01-02", "2027-01-01"))
        assertTrue(validWindow("2027-01-02", "2027-01-02"))
        assertTrue(validWindow("", "2027-01-02"))
        server.enqueue(MockResponse().setBody("""{"total_updated":3}"""))
        assertEquals(3, categories.applyRules(fromDate = "2027-01-01", toDate = "").getOrThrow().totalUpdated)
        assertEquals("/v1/categories/apply?use_llm=false&from_date=2027-01-01", server.takeRequest().path)
    }

    @Test fun previewSendsSameMerchantAndAmountFiltersAsCreate() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"match_count":2,"samples":[]}"""))
        server.enqueue(MockResponse().setBody("""{"id":"r","pattern":"","category":"Food"}"""))
        assertEquals(2, categories.previewRule("", merchantClean = " Cafe ", amountMin = "2.10", amountMax = "12").getOrThrow().matchCount)
        categories.createRule("", "Food", merchantClean = " Cafe ", amountMin = "2.10", amountMax = "12").getOrThrow()
        for (endpoint in listOf("/preview", "")) {
            val req = server.takeRequest()
            assertEquals("/v1/categories/rules$endpoint", req.path)
            val filters = Json.parseToJsonElement(req.body.readUtf8()).jsonObject
            assertEquals("\"Cafe\"", filters["merchant_clean"].toString())
            assertEquals("\"2.10\"", filters["amount_min"].toString())
            assertEquals("\"12\"", filters["amount_max"].toString())
        }
    }

    @Test fun customCategoriesCreateRenameAndDeleteById() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"id":"c","name":"Books"}"""))
        server.enqueue(MockResponse().setBody("""{"id":"c","name":"Reading"}"""))
        server.enqueue(MockResponse().setResponseCode(204))
        val category = categories.saveCustom(null, " Books ").getOrThrow()
        assertEquals("""{"name":"Books"}""", server.takeRequest().body.readUtf8())
        assertEquals("Reading", categories.saveCustom(category.id, "Reading").getOrThrow().name)
        assertEquals("/v1/categories/custom/c", server.takeRequest().path)
        categories.deleteCustom(category.id).getOrThrow()
        assertEquals("DELETE", server.takeRequest().method)
    }
}
